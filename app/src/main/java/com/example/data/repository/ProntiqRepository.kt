package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.RoutineBlock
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
import org.json.JSONArray
import org.json.JSONObject

class ProntiqRepository(
    private val db: FirebaseFirestore,
    private val expectedUid: String
) {
    constructor(context: Context, expectedUid: String) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        expectedUid
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val current = auth.currentUser?.uid
        if (current.isNullOrBlank()) {
            throw IllegalStateException("Usuário precisa estar autenticado para acessar os dados.")
        }
        return current
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- Profile ---

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureProfileInitialized(displayName: String, email: String, photoUrl: String): Result<Unit> {
        var path = "users/$expectedUid"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = userDocRef(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Usuário" }.take(80)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "darkMode" to true,
                    "accentColor" to "VIOLET",
                    "fontScale" to 1.0,
                    "notificationsEnabled" to true,
                    "habitRemindersEnabled" to true,
                    "studyRemindersEnabled" to true,
                    "workoutRemindersEnabled" to true,
                    "sleepRemindersEnabled" to true,
                    "goalAlertsEnabled" to true,
                    "defaultFocusMinutes" to 25L,
                    "defaultBreakMinutes" to 5L,
                    "focusLevel" to "INICIANTE",
                    "focusSoundEnabled" to true,
                    "focusStrictMode" to false,
                    "sleepGoalMinutes" to 480L,
                    "sleepTargetBedtime" to "23:00",
                    "sleepTargetWakeTime" to "07:00",
                    "screenTimeGoalMinutes" to 180L,
                    "defaultReportPeriod" to "MONTH",
                    "dashboardShowSleep" to true,
                    "dashboardShowScreenTime" to true,
                    "dashboardShowFocus" to true,
                    "goalStudy" to 20L,
                    "goalWorkout" to 16L,
                    "goalReading" to 15L,
                    "goalSleep" to 25L,
                    "goalFocus" to 20L,
                    "goalRelationships" to 12L,
                    "goalScreenControl" to 20L,
                    "goalGeneral" to 30L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (email.isNotBlank()) payload["email"] = email.take(120)
                if (photoUrl.isNotBlank()) payload["photoUrl"] = photoUrl.take(500)
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users/$expectedUid"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val sanitized = fields.toMutableMap()
            sanitized.remove("id")
            sanitized.remove("userId")
            sanitized.remove("createdAt")
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            userDocRef(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Habits ---

    fun observeHabits(): Flow<List<Habit>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/habits"
        emitAll(
            userDocRef(uid).collection("habits")
                .snapshots()
                .map { snap -> snap.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveHabit(habit: Habit): Result<Unit> {
        var path = "users/$expectedUid/habits"
        return try {
            val uid = requireUserId()
            val col = userDocRef(uid).collection("habits")
            val isNew = habit.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(habit.id)
            path = docRef.path

            val safeName = habit.name.trim().take(80)
            require(safeName.isNotEmpty()) { "O nome do hábito é obrigatório." }

            if (isNew) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "name" to safeName,
                    "description" to habit.description.trim().take(300),
                    "category" to habit.categoryEnum().name,
                    "scheduledTime" to habit.scheduledTime.trim().take(10),
                    "frequency" to habit.frequencyEnum().name,
                    "daysOfWeek" to habit.daysOfWeek.distinct().sorted().take(7),
                    "goalTarget" to habit.goalTarget.coerceIn(1L, 500L),
                    "reminderEnabled" to habit.reminderEnabled,
                    "paused" to habit.paused,
                    "completedDates" to habit.completedDates.distinct().sorted().takeLast(366),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "name" to safeName,
                    "description" to habit.description.trim().take(300),
                    "category" to habit.categoryEnum().name,
                    "scheduledTime" to habit.scheduledTime.trim().take(10),
                    "frequency" to habit.frequencyEnum().name,
                    "daysOfWeek" to habit.daysOfWeek.distinct().sorted().take(7),
                    "goalTarget" to habit.goalTarget.coerceIn(1L, 500L),
                    "reminderEnabled" to habit.reminderEnabled,
                    "paused" to habit.paused,
                    "completedDates" to habit.completedDates.distinct().sorted().takeLast(366),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitCompletion(habit: Habit, dateIso: String): Result<Unit> {
        val current = habit.completedDates.toMutableList()
        if (current.contains(dateIso)) {
            current.remove(dateIso)
        } else {
            current.add(dateIso)
        }
        return updateHabitField(
            habit.id,
            mapOf("completedDates" to current.distinct().sorted().takeLast(366))
        )
    }

    suspend fun setHabitPaused(habitId: String, paused: Boolean): Result<Unit> {
        return updateHabitField(habitId, mapOf("paused" to paused))
    }

    private suspend fun updateHabitField(habitId: String, fields: Map<String, Any>): Result<Unit> {
        var path = "users/$expectedUid/habits/$habitId"
        return try {
            val uid = requireUserId()
            require(habitId.isNotBlank())
            val docRef = userDocRef(uid).collection("habits").document(habitId)
            path = docRef.path
            val data = fields.toMutableMap()
            data["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> {
        var path = "users/$expectedUid/habits/$habitId"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("habits").document(habitId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Routine Blocks ---

    fun observeRoutineBlocks(): Flow<List<RoutineBlock>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/routineBlocks"
        emitAll(
            userDocRef(uid).collection("routineBlocks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoutineBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.startTime }, { it.sortOrder }))
                }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveRoutineBlock(block: RoutineBlock): Result<Unit> {
        var path = "users/$expectedUid/routineBlocks"
        return try {
            val uid = requireUserId()
            val col = userDocRef(uid).collection("routineBlocks")
            val isNew = block.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(block.id)
            path = docRef.path

            val safeTitle = block.title.trim().take(80)
            require(safeTitle.isNotEmpty()) { "O título da atividade é obrigatório." }

            if (isNew) {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "title" to safeTitle,
                    "category" to block.category.trim().take(40).ifBlank { "ORGANIZACAO" },
                    "date" to block.date.trim().take(15),
                    "startTime" to block.startTime.trim().take(10),
                    "endTime" to block.endTime.trim().take(10),
                    "notes" to block.notes.trim().take(300),
                    "completed" to block.completed,
                    "reminderEnabled" to block.reminderEnabled,
                    "sortOrder" to block.sortOrder.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "title" to safeTitle,
                    "category" to block.category.trim().take(40).ifBlank { "ORGANIZACAO" },
                    "date" to block.date.trim().take(15),
                    "startTime" to block.startTime.trim().take(10),
                    "endTime" to block.endTime.trim().take(10),
                    "notes" to block.notes.trim().take(300),
                    "completed" to block.completed,
                    "reminderEnabled" to block.reminderEnabled,
                    "sortOrder" to block.sortOrder.coerceIn(0L, 1000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineComplete(blockId: String, completed: Boolean): Result<Unit> {
        var path = "users/$expectedUid/routineBlocks/$blockId"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("routineBlocks").document(blockId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineBlock(blockId: String): Result<Unit> {
        var path = "users/$expectedUid/routineBlocks/$blockId"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("routineBlocks").document(blockId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Focus Sessions ---

    fun observeFocusSessions(): Flow<List<FocusSession>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/focusSessions"
        emitAll(
            userDocRef(uid).collection("focusSessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completedAtEpoch }
                }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addFocusSession(session: FocusSession): Result<Unit> {
        var path = "users/$expectedUid/focusSessions"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("focusSessions").document()
            path = docRef.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "activityType" to session.activityEnum().name,
                "label" to session.label.trim().take(100),
                "level" to session.level.ifBlank { "PERSONALIZADO" },
                "durationMinutes" to session.durationMinutes.coerceIn(1L, 240L),
                "breakMinutes" to session.breakMinutes.coerceIn(0L, 60L),
                "date" to session.date.trim().take(15),
                "completedAtEpoch" to session.completedAtEpoch.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFocusSession(sessionId: String): Result<Unit> {
        var path = "users/$expectedUid/focusSessions/$sessionId"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("focusSessions").document(sessionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Sleep Logs ---

    fun observeSleepLogs(): Flow<List<SleepLog>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/sleepLogs"
        emitAll(
            userDocRef(uid).collection("sleepLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SleepLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.date }
                }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveSleepLog(log: SleepLog): Result<Unit> {
        var path = "users/$expectedUid/sleepLogs/${log.date}"
        return try {
            val uid = requireUserId()
            val docId = log.date.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            require(docId.isNotBlank())
            val docRef = userDocRef(uid).collection("sleepLogs").document(docId)
            path = docRef.path
            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "date" to log.date.trim().take(15),
                    "bedtime" to log.bedtime.trim().take(10),
                    "wakeTime" to log.wakeTime.trim().take(10),
                    "fallAsleepMinutes" to log.fallAsleepMinutes.coerceIn(0L, 180L),
                    "durationMinutes" to log.durationMinutes.coerceIn(0L, 960L),
                    "quality" to log.quality.coerceIn(1L, 5L),
                    "awakenings" to log.awakenings.coerceIn(0L, 30L),
                    "notes" to log.notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "bedtime" to log.bedtime.trim().take(10),
                    "wakeTime" to log.wakeTime.trim().take(10),
                    "fallAsleepMinutes" to log.fallAsleepMinutes.coerceIn(0L, 180L),
                    "durationMinutes" to log.durationMinutes.coerceIn(0L, 960L),
                    "quality" to log.quality.coerceIn(1L, 5L),
                    "awakenings" to log.awakenings.coerceIn(0L, 30L),
                    "notes" to log.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSleepLog(logId: String): Result<Unit> {
        var path = "users/$expectedUid/sleepLogs/$logId"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid).collection("sleepLogs").document(logId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Screen Time Logs ---

    fun observeScreenTimeLogs(): Flow<List<ScreenTimeLog>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/screenTimeLogs"
        emitAll(
            userDocRef(uid).collection("screenTimeLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScreenTimeLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.date }
                }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveScreenTimeLog(log: ScreenTimeLog): Result<Unit> {
        var path = "users/$expectedUid/screenTimeLogs/${log.date}"
        return try {
            val uid = requireUserId()
            val docId = log.date.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            require(docId.isNotBlank())
            val docRef = userDocRef(uid).collection("screenTimeLogs").document(docId)
            path = docRef.path
            val exists = docRef.get().await().exists()
            val source = if (log.source == "USAGE_STATS") "USAGE_STATS" else "MANUAL"
            if (!exists) {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "date" to log.date.trim().take(15),
                    "totalMinutes" to log.totalMinutes.coerceIn(0L, 1440L),
                    "studyTimeMinutes" to log.studyTimeMinutes.coerceIn(0L, 1440L),
                    "phoneFreeMinutes" to log.phoneFreeMinutes.coerceIn(0L, 1440L),
                    "source" to source,
                    "notes" to log.notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "totalMinutes" to log.totalMinutes.coerceIn(0L, 1440L),
                    "studyTimeMinutes" to log.studyTimeMinutes.coerceIn(0L, 1440L),
                    "phoneFreeMinutes" to log.phoneFreeMinutes.coerceIn(0L, 1440L),
                    "source" to source,
                    "notes" to log.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Privacy: Export & Wipe ---

    suspend fun exportAllDataJson(
        profile: UserProfile,
        habits: List<Habit>,
        routineBlocks: List<RoutineBlock>,
        focusSessions: List<FocusSession>,
        sleepLogs: List<SleepLog>,
        screenTimeLogs: List<ScreenTimeLog>
    ): String {
        val root = JSONObject()
        root.put("app", "PRONTIQ")
        root.put("displayName", profile.displayName)
        root.put("habitsCount", habits.size)
        root.put("habits", JSONArray(habits.map { h ->
            JSONObject().apply {
                put("name", h.name)
                put("category", h.category)
                put("completedDates", JSONArray(h.completedDates))
            }
        }))
        root.put("routineBlocks", JSONArray(routineBlocks.map { b ->
            JSONObject().apply {
                put("title", b.title)
                put("date", b.date)
                put("startTime", b.startTime)
                put("completed", b.completed)
            }
        }))
        root.put("focusSessions", JSONArray(focusSessions.map { s ->
            JSONObject().apply {
                put("date", s.date)
                put("activityType", s.activityType)
                put("durationMinutes", s.durationMinutes)
            }
        }))
        root.put("sleepLogs", JSONArray(sleepLogs.map { l ->
            JSONObject().apply {
                put("date", l.date)
                put("durationMinutes", l.durationMinutes)
                put("quality", l.quality)
            }
        }))
        root.put("screenTimeLogs", JSONArray(screenTimeLogs.map { l ->
            JSONObject().apply {
                put("date", l.date)
                put("totalMinutes", l.totalMinutes)
                put("phoneFreeMinutes", l.phoneFreeMinutes)
            }
        }))
        return root.toString(2)
    }

    suspend fun deleteAllUserRecords(): Result<Unit> {
        var path = "users/$expectedUid"
        return try {
            val uid = requireUserId()
            val collections = listOf("habits", "routineBlocks", "focusSessions", "sleepLogs", "screenTimeLogs")
            for (colName in collections) {
                val colRef = userDocRef(uid).collection(colName)
                path = colRef.path
                val snap = colRef.get().await()
                val batch = db.batch()
                for (doc in snap.documents) {
                    batch.delete(doc.reference)
                }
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
