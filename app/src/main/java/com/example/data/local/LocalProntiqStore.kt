package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitLog
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.prontiqLocalDataStore by preferencesDataStore(name = "prontiq_local_data")

class LocalProntiqStore(private val context: Context) {

    private object Keys {
        val USE_LOCAL_MODE = booleanPreferencesKey("use_local_mode")
        val PROFILE = stringPreferencesKey("local_profile")
        val HABITS = stringPreferencesKey("local_habits")
        val HABIT_LOGS = stringPreferencesKey("local_habit_logs")
        val ROUTINES = stringPreferencesKey("local_routines")
        val FOCUS_SESSIONS = stringPreferencesKey("local_focus_sessions")
        val SLEEP_LOGS = stringPreferencesKey("local_sleep_logs")
        val SCREEN_TIME_LOGS = stringPreferencesKey("local_screen_time_logs")
    }

    val useLocalMode: Flow<Boolean> = context.prontiqLocalDataStore.data.map {
        it[Keys.USE_LOCAL_MODE] ?: false
    }

    suspend fun setUseLocalMode(enabled: Boolean) {
        context.prontiqLocalDataStore.edit { it[Keys.USE_LOCAL_MODE] = enabled }
    }

    fun observeProfile(): Flow<UserProfile?> = context.prontiqLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.PROFILE] ?: return@map null
        try {
            jsonToProfile(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    suspend fun ensureProfile(defaultName: String): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            if (prefs[Keys.PROFILE] == null) {
                val profile = UserProfile(
                    userId = "local",
                    displayName = defaultName.trim().take(80).ifEmpty { "Você" },
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                prefs[Keys.PROFILE] = profileToJson(profile).toString()
            }
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val current = prefs[Keys.PROFILE]?.let {
                try { jsonToProfile(JSONObject(it)) } catch (_: Exception) { UserProfile(userId = "local") }
            } ?: UserProfile(userId = "local", createdAt = Timestamp.now())
            val obj = profileToJson(current)
            fields.forEach { (k, v) -> if (v != null) obj.put(k, v) }
            obj.put("updatedAtSec", System.currentTimeMillis() / 1000L)
            prefs[Keys.PROFILE] = obj.toString()
        }
    }

    // ---- Habits ----

    fun observeHabits(): Flow<List<Habit>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.HABITS]) { jsonToHabit(it) }
    }

    suspend fun saveHabit(habit: Habit): Result<Unit> = runCatching {
        val safeName = habit.name.trim().take(80)
        require(safeName.isNotEmpty()) { "Informe um nome para o hábito." }
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.HABITS]) { jsonToHabit(it) }.toMutableList()
            val id = habit.id.ifBlank { UUID.randomUUID().toString() }
            val updated = habit.copy(
                id = id,
                userId = "local",
                name = safeName,
                description = habit.description.trim().take(300),
                goal = habit.goal.trim().take(80),
                time = habit.time.take(5),
                daysOfWeek = habit.daysOfWeek.distinct().filter { it in 1L..7L }.take(7),
                createdAt = habit.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = updated else list.add(updated)
            prefs[Keys.HABITS] = toJsonArray(list, ::habitToJson).toString()
        }
    }

    suspend fun toggleHabitPaused(habitId: String, paused: Boolean): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.HABITS]) { jsonToHabit(it) }.map {
                if (it.id == habitId) it.copy(paused = paused, updatedAt = Timestamp.now()) else it
            }
            prefs[Keys.HABITS] = toJsonArray(list, ::habitToJson).toString()
        }
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.HABITS]) { jsonToHabit(it) }.filterNot { it.id == habitId }
            prefs[Keys.HABITS] = toJsonArray(list, ::habitToJson).toString()
        }
    }

    // ---- Habit Logs ----

    fun observeHabitLogs(): Flow<List<HabitLog>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.HABIT_LOGS]) { jsonToHabitLog(it) }
    }

    suspend fun setHabitCompletion(habit: Habit, dateKey: String, completed: Boolean): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.HABIT_LOGS]) { jsonToHabitLog(it) }.toMutableList()
            val id = "${habit.id}_$dateKey"
            val updated = HabitLog(
                id = id,
                userId = "local",
                habitId = habit.id,
                category = habit.category,
                dateKey = dateKey,
                completed = completed,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = updated else list.add(updated)
            prefs[Keys.HABIT_LOGS] = toJsonArray(list, ::habitLogToJson).toString()
        }
    }

    // ---- Routines ----

    fun observeRoutines(): Flow<List<RoutineItem>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.ROUTINES]) { jsonToRoutine(it) }
    }

    suspend fun saveRoutineItem(item: RoutineItem): Result<Unit> = runCatching {
        val safeTitle = item.title.trim().take(80)
        require(safeTitle.isNotEmpty()) { "Informe um nome para a atividade." }
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.ROUTINES]) { jsonToRoutine(it) }.toMutableList()
            val id = item.id.ifBlank { UUID.randomUUID().toString() }
            val updated = item.copy(
                id = id,
                userId = "local",
                title = safeTitle,
                description = item.description.trim().take(300),
                durationMinutes = item.durationMinutes.coerceIn(1L, 1440L),
                createdAt = item.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = updated else list.add(updated)
            prefs[Keys.ROUTINES] = toJsonArray(list, ::routineToJson).toString()
        }
    }

    suspend fun toggleRoutineCompleted(itemId: String, completed: Boolean): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.ROUTINES]) { jsonToRoutine(it) }.map {
                if (it.id == itemId) it.copy(completed = completed, updatedAt = Timestamp.now()) else it
            }
            prefs[Keys.ROUTINES] = toJsonArray(list, ::routineToJson).toString()
        }
    }

    suspend fun deleteRoutineItem(itemId: String): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.ROUTINES]) { jsonToRoutine(it) }.filterNot { it.id == itemId }
            prefs[Keys.ROUTINES] = toJsonArray(list, ::routineToJson).toString()
        }
    }

    // ---- Focus Sessions ----

    fun observeFocusSessions(): Flow<List<FocusSession>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.FOCUS_SESSIONS]) { jsonToFocus(it) }
    }

    suspend fun addFocusSession(
        level: String,
        activityType: String,
        durationMinutes: Long,
        completed: Boolean,
        dateKey: String,
        notes: String
    ): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.FOCUS_SESSIONS]) { jsonToFocus(it) }.toMutableList()
            list.add(
                FocusSession(
                    id = UUID.randomUUID().toString(),
                    userId = "local",
                    level = level,
                    activityType = activityType,
                    durationMinutes = durationMinutes.coerceIn(1L, 360L),
                    completed = completed,
                    dateKey = dateKey,
                    notes = notes.trim().take(200),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            prefs[Keys.FOCUS_SESSIONS] = toJsonArray(list, ::focusToJson).toString()
        }
    }

    // ---- Sleep Logs ----

    fun observeSleepLogs(): Flow<List<SleepLog>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.SLEEP_LOGS]) { jsonToSleep(it) }
    }

    suspend fun addSleepLog(log: SleepLog): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.SLEEP_LOGS]) { jsonToSleep(it) }.toMutableList()
            list.add(
                log.copy(
                    id = UUID.randomUUID().toString(),
                    userId = "local",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            prefs[Keys.SLEEP_LOGS] = toJsonArray(list, ::sleepToJson).toString()
        }
    }

    suspend fun deleteSleepLog(logId: String): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.SLEEP_LOGS]) { jsonToSleep(it) }.filterNot { it.id == logId }
            prefs[Keys.SLEEP_LOGS] = toJsonArray(list, ::sleepToJson).toString()
        }
    }

    // ---- Screen Time Logs ----

    fun observeScreenTimeLogs(): Flow<List<ScreenTimeLog>> = context.prontiqLocalDataStore.data.map { prefs ->
        parseArray(prefs[Keys.SCREEN_TIME_LOGS]) { jsonToScreenTime(it) }
    }

    suspend fun addScreenTimeLog(
        dateKey: String,
        totalMinutes: Long,
        studyTimeMinutes: Long,
        phoneFreeMinutes: Long,
        entryType: String,
        notes: String
    ): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            val list = parseArray(prefs[Keys.SCREEN_TIME_LOGS]) { jsonToScreenTime(it) }.toMutableList()
            list.add(
                ScreenTimeLog(
                    id = UUID.randomUUID().toString(),
                    userId = "local",
                    dateKey = dateKey,
                    totalMinutes = totalMinutes.coerceIn(0L, 1440L),
                    studyTimeMinutes = studyTimeMinutes.coerceIn(0L, 1440L),
                    phoneFreeMinutes = phoneFreeMinutes.coerceIn(0L, 1440L),
                    entryType = entryType,
                    notes = notes.trim().take(200),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            prefs[Keys.SCREEN_TIME_LOGS] = toJsonArray(list, ::screenTimeToJson).toString()
        }
    }

    suspend fun clearAllUserRecords(): Result<Unit> = runCatching {
        context.prontiqLocalDataStore.edit { prefs ->
            prefs.remove(Keys.HABITS)
            prefs.remove(Keys.HABIT_LOGS)
            prefs.remove(Keys.ROUTINES)
            prefs.remove(Keys.FOCUS_SESSIONS)
            prefs.remove(Keys.SLEEP_LOGS)
            prefs.remove(Keys.SCREEN_TIME_LOGS)
        }
    }

    // ---- JSON Helpers ----

    private fun <T> parseArray(raw: String?, mapper: (JSONObject) -> T): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { mapper(arr.getJSONObject(it)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun <T> toJsonArray(list: List<T>, mapper: (T) -> JSONObject): JSONArray =
        JSONArray().apply { list.forEach { put(mapper(it)) } }

    private fun profileToJson(p: UserProfile) = JSONObject().apply {
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("bio", p.bio)
        put("darkMode", p.darkMode)
        put("accentKey", p.accentKey)
        put("fontScale", p.fontScale)
        put("notificationsEnabled", p.notificationsEnabled)
        put("habitRemindersEnabled", p.habitRemindersEnabled)
        put("studyRemindersEnabled", p.studyRemindersEnabled)
        put("workoutRemindersEnabled", p.workoutRemindersEnabled)
        put("sleepRemindersEnabled", p.sleepRemindersEnabled)
        put("goalAlertsEnabled", p.goalAlertsEnabled)
        put("focusDefaultLevel", p.focusDefaultLevel)
        put("focusDefaultMinutes", p.focusDefaultMinutes)
        put("focusBreakMinutes", p.focusBreakMinutes)
        put("focusSoundEnabled", p.focusSoundEnabled)
        put("sleepGoalMinutes", p.sleepGoalMinutes)
        put("desiredBedtime", p.desiredBedtime)
        put("desiredWakeTime", p.desiredWakeTime)
        put("screenTimeLimitMinutes", p.screenTimeLimitMinutes)
        put("goalStudies", p.goalStudies)
        put("goalExercise", p.goalExercise)
        put("goalSleep", p.goalSleep)
        put("goalReading", p.goalReading)
        put("goalFocus", p.goalFocus)
        put("goalRelationships", p.goalRelationships)
        put("goalScreenTime", p.goalScreenTime)
        put("goalOrganization", p.goalOrganization)
        put("goalGeneral", p.goalGeneral)
        put("statsDefaultPeriod", p.statsDefaultPeriod)
        put("createdAtSec", p.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
        put("updatedAtSec", p.updatedAt?.seconds ?: (System.currentTimeMillis() / 1000L))
    }

    private fun jsonToProfile(o: JSONObject) = UserProfile(
        id = "local",
        userId = o.optString("userId", "local"),
        displayName = o.optString("displayName", "Você"),
        bio = o.optString("bio", ""),
        darkMode = o.optBoolean("darkMode", false),
        accentKey = o.optString("accentKey", "LAVENDER"),
        fontScale = o.optDouble("fontScale", 1.0),
        notificationsEnabled = o.optBoolean("notificationsEnabled", true),
        habitRemindersEnabled = o.optBoolean("habitRemindersEnabled", true),
        studyRemindersEnabled = o.optBoolean("studyRemindersEnabled", true),
        workoutRemindersEnabled = o.optBoolean("workoutRemindersEnabled", true),
        sleepRemindersEnabled = o.optBoolean("sleepRemindersEnabled", true),
        goalAlertsEnabled = o.optBoolean("goalAlertsEnabled", true),
        focusDefaultLevel = o.optString("focusDefaultLevel", "BEGINNER"),
        focusDefaultMinutes = o.optLong("focusDefaultMinutes", 25L),
        focusBreakMinutes = o.optLong("focusBreakMinutes", 5L),
        focusSoundEnabled = o.optBoolean("focusSoundEnabled", false),
        sleepGoalMinutes = o.optLong("sleepGoalMinutes", 480L),
        desiredBedtime = o.optString("desiredBedtime", "23:00"),
        desiredWakeTime = o.optString("desiredWakeTime", "07:00"),
        screenTimeLimitMinutes = o.optLong("screenTimeLimitMinutes", 150L),
        goalStudies = o.optLong("goalStudies", 20L),
        goalExercise = o.optLong("goalExercise", 16L),
        goalSleep = o.optLong("goalSleep", 25L),
        goalReading = o.optLong("goalReading", 15L),
        goalFocus = o.optLong("goalFocus", 20L),
        goalRelationships = o.optLong("goalRelationships", 12L),
        goalScreenTime = o.optLong("goalScreenTime", 20L),
        goalOrganization = o.optLong("goalOrganization", 18L),
        goalGeneral = o.optLong("goalGeneral", 30L),
        statsDefaultPeriod = o.optString("statsDefaultPeriod", "MONTH"),
        createdAt = Timestamp(o.optLong("createdAtSec", System.currentTimeMillis() / 1000L), 0),
        updatedAt = Timestamp(o.optLong("updatedAtSec", System.currentTimeMillis() / 1000L), 0)
    )

    private fun habitToJson(h: Habit) = JSONObject().apply {
        put("id", h.id)
        put("userId", h.userId)
        put("name", h.name)
        put("description", h.description)
        put("category", h.category)
        put("frequency", h.frequency)
        put("daysOfWeek", JSONArray().apply { h.daysOfWeek.forEach { put(it) } })
        put("time", h.time)
        put("goal", h.goal)
        put("reminderEnabled", h.reminderEnabled)
        put("paused", h.paused)
        put("createdAtSec", h.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
    }

    private fun jsonToHabit(o: JSONObject): Habit {
        val daysArr = o.optJSONArray("daysOfWeek")
        val days = if (daysArr != null) (0 until daysArr.length()).map { daysArr.getLong(it) }
        else listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)
        return Habit(
            id = o.optString("id"),
            userId = o.optString("userId", "local"),
            name = o.optString("name"),
            description = o.optString("description"),
            category = o.optString("category", "OTHER"),
            frequency = o.optString("frequency", "DAILY"),
            daysOfWeek = days,
            time = o.optString("time"),
            goal = o.optString("goal"),
            reminderEnabled = o.optBoolean("reminderEnabled", false),
            paused = o.optBoolean("paused", false),
            createdAt = Timestamp(o.optLong("createdAtSec", System.currentTimeMillis() / 1000L), 0)
        )
    }

    private fun habitLogToJson(l: HabitLog) = JSONObject().apply {
        put("id", l.id)
        put("habitId", l.habitId)
        put("category", l.category)
        put("dateKey", l.dateKey)
        put("completed", l.completed)
    }

    private fun jsonToHabitLog(o: JSONObject) = HabitLog(
        id = o.optString("id"),
        userId = "local",
        habitId = o.optString("habitId"),
        category = o.optString("category", "OTHER"),
        dateKey = o.optString("dateKey"),
        completed = o.optBoolean("completed", false)
    )

    private fun routineToJson(r: RoutineItem) = JSONObject().apply {
        put("id", r.id)
        put("title", r.title)
        put("description", r.description)
        put("category", r.category)
        put("dateKey", r.dateKey)
        put("startTime", r.startTime)
        put("endTime", r.endTime)
        put("durationMinutes", r.durationMinutes)
        put("reminderEnabled", r.reminderEnabled)
        put("completed", r.completed)
    }

    private fun jsonToRoutine(o: JSONObject) = RoutineItem(
        id = o.optString("id"),
        userId = "local",
        title = o.optString("title"),
        description = o.optString("description"),
        category = o.optString("category", "ORGANIZATION"),
        dateKey = o.optString("dateKey"),
        startTime = o.optString("startTime", "08:00"),
        endTime = o.optString("endTime", "09:00"),
        durationMinutes = o.optLong("durationMinutes", 60L),
        reminderEnabled = o.optBoolean("reminderEnabled", false),
        completed = o.optBoolean("completed", false)
    )

    private fun focusToJson(f: FocusSession) = JSONObject().apply {
        put("id", f.id)
        put("level", f.level)
        put("activityType", f.activityType)
        put("durationMinutes", f.durationMinutes)
        put("completed", f.completed)
        put("dateKey", f.dateKey)
        put("notes", f.notes)
        put("createdAtSec", f.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
    }

    private fun jsonToFocus(o: JSONObject) = FocusSession(
        id = o.optString("id"),
        userId = "local",
        level = o.optString("level", "BEGINNER"),
        activityType = o.optString("activityType", "STUDY"),
        durationMinutes = o.optLong("durationMinutes", 25L),
        completed = o.optBoolean("completed", true),
        dateKey = o.optString("dateKey"),
        notes = o.optString("notes"),
        createdAt = Timestamp(o.optLong("createdAtSec", System.currentTimeMillis() / 1000L), 0)
    )

    private fun sleepToJson(s: SleepLog) = JSONObject().apply {
        put("id", s.id)
        put("dateKey", s.dateKey)
        put("bedtime", s.bedtime)
        put("wakeTime", s.wakeTime)
        put("fallAsleepMinutes", s.fallAsleepMinutes)
        put("totalMinutes", s.totalMinutes)
        put("quality", s.quality)
        put("awakenings", s.awakenings)
        put("notes", s.notes)
    }

    private fun jsonToSleep(o: JSONObject) = SleepLog(
        id = o.optString("id"),
        userId = "local",
        dateKey = o.optString("dateKey"),
        bedtime = o.optString("bedtime", "23:00"),
        wakeTime = o.optString("wakeTime", "07:00"),
        fallAsleepMinutes = o.optLong("fallAsleepMinutes", 15L),
        totalMinutes = o.optLong("totalMinutes", 465L),
        quality = o.optLong("quality", 4L),
        awakenings = o.optLong("awakenings", 0L),
        notes = o.optString("notes")
    )

    private fun screenTimeToJson(s: ScreenTimeLog) = JSONObject().apply {
        put("id", s.id)
        put("dateKey", s.dateKey)
        put("totalMinutes", s.totalMinutes)
        put("studyTimeMinutes", s.studyTimeMinutes)
        put("phoneFreeMinutes", s.phoneFreeMinutes)
        put("entryType", s.entryType)
        put("notes", s.notes)
    }

    private fun jsonToScreenTime(o: JSONObject) = ScreenTimeLog(
        id = o.optString("id"),
        userId = "local",
        dateKey = o.optString("dateKey"),
        totalMinutes = o.optLong("totalMinutes", 0L),
        studyTimeMinutes = o.optLong("studyTimeMinutes", 0L),
        phoneFreeMinutes = o.optLong("phoneFreeMinutes", 0L),
        entryType = o.optString("entryType", "DAILY_MANUAL"),
        notes = o.optString("notes")
    )
}
