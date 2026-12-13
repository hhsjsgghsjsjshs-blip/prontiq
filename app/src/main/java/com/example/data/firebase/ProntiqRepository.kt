package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitLog
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProntiqRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuário precisa estar autenticado para acessar os dados.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // ---- Observations ----

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeHabits(uid: String): Flow<List<Habit>> = flow {
        val path = "users/$uid/habits"
        emitAll(
            userDoc(uid).collection("habits").snapshots()
                .map { it.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeHabitLogs(uid: String): Flow<List<HabitLog>> = flow {
        val path = "users/$uid/habitLogs"
        emitAll(
            userDoc(uid).collection("habitLogs").snapshots()
                .map { it.toObjects(HabitLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeRoutines(uid: String): Flow<List<RoutineItem>> = flow {
        val path = "users/$uid/routines"
        emitAll(
            userDoc(uid).collection("routines").snapshots()
                .map { it.toObjects(RoutineItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeFocusSessions(uid: String): Flow<List<FocusSession>> = flow {
        val path = "users/$uid/focusSessions"
        emitAll(
            userDoc(uid).collection("focusSessions").snapshots()
                .map { it.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeSleepLogs(uid: String): Flow<List<SleepLog>> = flow {
        val path = "users/$uid/sleepLogs"
        emitAll(
            userDoc(uid).collection("sleepLogs").snapshots()
                .map { it.toObjects(SleepLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeScreenTimeLogs(uid: String): Flow<List<ScreenTimeLog>> = flow {
        val path = "users/$uid/screenTimeLogs"
        emitAll(
            userDoc(uid).collection("screenTimeLogs").snapshots()
                .map { it.toObjects(ScreenTimeLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    // ---- Profile & Settings ----

    suspend fun ensureUserProfile(defaultName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = defaultName.trim().take(80).ifEmpty { "Você" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bio" to "",
                    "darkMode" to false,
                    "accentKey" to "LAVENDER",
                    "fontScale" to 1.0,
                    "notificationsEnabled" to true,
                    "habitRemindersEnabled" to true,
                    "studyRemindersEnabled" to true,
                    "workoutRemindersEnabled" to true,
                    "sleepRemindersEnabled" to true,
                    "goalAlertsEnabled" to true,
                    "focusDefaultLevel" to "BEGINNER",
                    "focusDefaultMinutes" to 25L,
                    "focusBreakMinutes" to 5L,
                    "focusSoundEnabled" to false,
                    "sleepGoalMinutes" to 480L,
                    "desiredBedtime" to "23:00",
                    "desiredWakeTime" to "07:00",
                    "screenTimeLimitMinutes" to 150L,
                    "goalStudies" to 20L,
                    "goalExercise" to 16L,
                    "goalSleep" to 25L,
                    "goalReading" to 15L,
                    "goalFocus" to 20L,
                    "goalRelationships" to 12L,
                    "goalScreenTime" to 20L,
                    "goalOrganization" to 18L,
                    "goalGeneral" to 30L,
                    "statsDefaultPeriod" to "MONTH",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val sanitized = fields
                .filterValues { it != null }
                .toMutableMap()
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Habits ----

    suspend fun saveHabit(habit: Habit): Result<Unit> {
        var path = "users/habits"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("habits")
            val isNew = habit.id.isBlank()
            val ref = if (isNew) col.document() else col.document(habit.id)
            path = ref.path
            val safeName = habit.name.trim().take(80)
            require(safeName.isNotEmpty()) { "Informe um nome para o hábito." }
            val safeDesc = habit.description.trim().take(300)
            val safeGoal = habit.goal.trim().take(80)
            val safeDays = habit.daysOfWeek.distinct().filter { it in 1L..7L }.take(7)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "description" to safeDesc,
                    "category" to habit.category,
                    "frequency" to habit.frequency,
                    "daysOfWeek" to safeDays,
                    "time" to habit.time.take(5),
                    "goal" to safeGoal,
                    "reminderEnabled" to habit.reminderEnabled,
                    "paused" to habit.paused,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to safeName,
                    "description" to safeDesc,
                    "category" to habit.category,
                    "frequency" to habit.frequency,
                    "daysOfWeek" to safeDays,
                    "time" to habit.time.take(5),
                    "goal" to safeGoal,
                    "reminderEnabled" to habit.reminderEnabled,
                    "paused" to habit.paused,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitPaused(habitId: String, paused: Boolean): Result<Unit> {
        var path = "users/habits/$habitId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habits").document(habitId)
            path = ref.path
            ref.update(mapOf("paused" to paused, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> {
        var path = "users/habits/$habitId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habits").document(habitId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setHabitCompletion(habit: Habit, dateKey: String, completed: Boolean): Result<Unit> {
        var path = "users/habitLogs"
        return try {
            val uid = requireUserId()
            val docId = "${habit.id}_$dateKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val ref = userDoc(uid).collection("habitLogs").document(docId)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "habitId" to habit.id,
                    "category" to habit.category,
                    "dateKey" to dateKey,
                    "completed" to completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "completed" to completed,
                        "category" to habit.category,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Routine ----

    suspend fun saveRoutineItem(item: RoutineItem): Result<Unit> {
        var path = "users/routines"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("routines")
            val isNew = item.id.isBlank()
            val ref = if (isNew) col.document() else col.document(item.id)
            path = ref.path
            val safeTitle = item.title.trim().take(80)
            require(safeTitle.isNotEmpty()) { "Informe um nome para a atividade." }
            val safeDuration = item.durationMinutes.coerceIn(1L, 1440L)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "description" to item.description.trim().take(300),
                    "category" to item.category,
                    "dateKey" to item.dateKey,
                    "startTime" to item.startTime.take(5),
                    "endTime" to item.endTime.take(5),
                    "durationMinutes" to safeDuration,
                    "reminderEnabled" to item.reminderEnabled,
                    "completed" to item.completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "title" to safeTitle,
                    "description" to item.description.trim().take(300),
                    "category" to item.category,
                    "dateKey" to item.dateKey,
                    "startTime" to item.startTime.take(5),
                    "endTime" to item.endTime.take(5),
                    "durationMinutes" to safeDuration,
                    "reminderEnabled" to item.reminderEnabled,
                    "completed" to item.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineCompleted(itemId: String, completed: Boolean): Result<Unit> {
        var path = "users/routines/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("routines").document(itemId)
            path = ref.path
            ref.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineItem(itemId: String): Result<Unit> {
        var path = "users/routines/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("routines").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Focus Sessions ----

    suspend fun addFocusSession(
        level: String,
        activityType: String,
        durationMinutes: Long,
        completed: Boolean,
        dateKey: String,
        notes: String = ""
    ): Result<Unit> {
        var path = "users/focusSessions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("focusSessions").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "level" to level,
                "activityType" to activityType,
                "durationMinutes" to durationMinutes.coerceIn(1L, 360L),
                "completed" to completed,
                "dateKey" to dateKey,
                "notes" to notes.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Sleep Logs ----

    suspend fun addSleepLog(log: SleepLog): Result<Unit> {
        var path = "users/sleepLogs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("sleepLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to log.dateKey,
                "bedtime" to log.bedtime.take(5),
                "wakeTime" to log.wakeTime.take(5),
                "fallAsleepMinutes" to log.fallAsleepMinutes.coerceIn(0L, 300L),
                "totalMinutes" to log.totalMinutes.coerceIn(1L, 1440L),
                "quality" to log.quality.coerceIn(1L, 5L),
                "awakenings" to log.awakenings.coerceIn(0L, 30L),
                "notes" to log.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSleepLog(logId: String): Result<Unit> {
        var path = "users/sleepLogs/$logId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("sleepLogs").document(logId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Screen Time & Phone-Free Sessions ----

    suspend fun addScreenTimeLog(
        dateKey: String,
        totalMinutes: Long,
        studyTimeMinutes: Long,
        phoneFreeMinutes: Long,
        entryType: String,
        notes: String = ""
    ): Result<Unit> {
        var path = "users/screenTimeLogs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("screenTimeLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "totalMinutes" to totalMinutes.coerceIn(0L, 1440L),
                "studyTimeMinutes" to studyTimeMinutes.coerceIn(0L, 1440L),
                "phoneFreeMinutes" to phoneFreeMinutes.coerceIn(0L, 1440L),
                "entryType" to entryType,
                "notes" to notes.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllUserRecords(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val collections = listOf("habits", "habitLogs", "routines", "focusSessions", "sleepLogs", "screenTimeLogs")
            for (name in collections) {
                val colRef = userDoc(uid).collection(name)
                path = colRef.path
                val snap = colRef.get().await()
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                if (!snap.isEmpty) batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
