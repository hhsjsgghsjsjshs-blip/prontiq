package com.example.data

import com.example.data.firebase.ProntiqRepository
import com.example.data.local.LocalProntiqStore
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitLog
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProntiqDataSource {
    fun observeProfile(uid: String): Flow<UserProfile?>
    fun observeHabits(uid: String): Flow<List<Habit>>
    fun observeHabitLogs(uid: String): Flow<List<HabitLog>>
    fun observeRoutines(uid: String): Flow<List<RoutineItem>>
    fun observeFocusSessions(uid: String): Flow<List<FocusSession>>
    fun observeSleepLogs(uid: String): Flow<List<SleepLog>>
    fun observeScreenTimeLogs(uid: String): Flow<List<ScreenTimeLog>>

    suspend fun ensureUserProfile(defaultName: String): Result<Unit>
    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit>
    suspend fun saveHabit(habit: Habit): Result<Unit>
    suspend fun toggleHabitPaused(habitId: String, paused: Boolean): Result<Unit>
    suspend fun deleteHabit(habitId: String): Result<Unit>
    suspend fun setHabitCompletion(habit: Habit, dateKey: String, completed: Boolean): Result<Unit>
    suspend fun saveRoutineItem(item: RoutineItem): Result<Unit>
    suspend fun toggleRoutineCompleted(itemId: String, completed: Boolean): Result<Unit>
    suspend fun deleteRoutineItem(itemId: String): Result<Unit>
    suspend fun addFocusSession(level: String, activityType: String, durationMinutes: Long, completed: Boolean, dateKey: String, notes: String = ""): Result<Unit>
    suspend fun addSleepLog(log: SleepLog): Result<Unit>
    suspend fun deleteSleepLog(logId: String): Result<Unit>
    suspend fun addScreenTimeLog(dateKey: String, totalMinutes: Long, studyTimeMinutes: Long, phoneFreeMinutes: Long, entryType: String, notes: String = ""): Result<Unit>
    suspend fun clearAllUserRecords(): Result<Unit>
}

class FirestoreDataSource(private val repo: ProntiqRepository) : ProntiqDataSource {
    override fun observeProfile(uid: String) = repo.observeProfile(uid)
    override fun observeHabits(uid: String) = repo.observeHabits(uid)
    override fun observeHabitLogs(uid: String) = repo.observeHabitLogs(uid)
    override fun observeRoutines(uid: String) = repo.observeRoutines(uid)
    override fun observeFocusSessions(uid: String) = repo.observeFocusSessions(uid)
    override fun observeSleepLogs(uid: String) = repo.observeSleepLogs(uid)
    override fun observeScreenTimeLogs(uid: String) = repo.observeScreenTimeLogs(uid)

    override suspend fun ensureUserProfile(defaultName: String) = repo.ensureUserProfile(defaultName)
    override suspend fun updateProfileFields(fields: Map<String, Any?>) = repo.updateProfileFields(fields)
    override suspend fun saveHabit(habit: Habit) = repo.saveHabit(habit)
    override suspend fun toggleHabitPaused(habitId: String, paused: Boolean) = repo.toggleHabitPaused(habitId, paused)
    override suspend fun deleteHabit(habitId: String) = repo.deleteHabit(habitId)
    override suspend fun setHabitCompletion(habit: Habit, dateKey: String, completed: Boolean) = repo.setHabitCompletion(habit, dateKey, completed)
    override suspend fun saveRoutineItem(item: RoutineItem) = repo.saveRoutineItem(item)
    override suspend fun toggleRoutineCompleted(itemId: String, completed: Boolean) = repo.toggleRoutineCompleted(itemId, completed)
    override suspend fun deleteRoutineItem(itemId: String) = repo.deleteRoutineItem(itemId)
    override suspend fun addFocusSession(level: String, activityType: String, durationMinutes: Long, completed: Boolean, dateKey: String, notes: String) =
        repo.addFocusSession(level, activityType, durationMinutes, completed, dateKey, notes)
    override suspend fun addSleepLog(log: SleepLog) = repo.addSleepLog(log)
    override suspend fun deleteSleepLog(logId: String) = repo.deleteSleepLog(logId)
    override suspend fun addScreenTimeLog(dateKey: String, totalMinutes: Long, studyTimeMinutes: Long, phoneFreeMinutes: Long, entryType: String, notes: String) =
        repo.addScreenTimeLog(dateKey, totalMinutes, studyTimeMinutes, phoneFreeMinutes, entryType, notes)
    override suspend fun clearAllUserRecords() = repo.clearAllUserRecords()
}

class LocalDataSource(private val store: LocalProntiqStore) : ProntiqDataSource {
    override fun observeProfile(uid: String) = store.observeProfile()
    override fun observeHabits(uid: String) = store.observeHabits()
    override fun observeHabitLogs(uid: String) = store.observeHabitLogs()
    override fun observeRoutines(uid: String) = store.observeRoutines()
    override fun observeFocusSessions(uid: String) = store.observeFocusSessions()
    override fun observeSleepLogs(uid: String) = store.observeSleepLogs()
    override fun observeScreenTimeLogs(uid: String) = store.observeScreenTimeLogs()

    override suspend fun ensureUserProfile(defaultName: String) = store.ensureProfile(defaultName)
    override suspend fun updateProfileFields(fields: Map<String, Any?>) = store.updateProfileFields(fields)
    override suspend fun saveHabit(habit: Habit) = store.saveHabit(habit)
    override suspend fun toggleHabitPaused(habitId: String, paused: Boolean) = store.toggleHabitPaused(habitId, paused)
    override suspend fun deleteHabit(habitId: String) = store.deleteHabit(habitId)
    override suspend fun setHabitCompletion(habit: Habit, dateKey: String, completed: Boolean) = store.setHabitCompletion(habit, dateKey, completed)
    override suspend fun saveRoutineItem(item: RoutineItem) = store.saveRoutineItem(item)
    override suspend fun toggleRoutineCompleted(itemId: String, completed: Boolean) = store.toggleRoutineCompleted(itemId, completed)
    override suspend fun deleteRoutineItem(itemId: String) = store.deleteRoutineItem(itemId)
    override suspend fun addFocusSession(level: String, activityType: String, durationMinutes: Long, completed: Boolean, dateKey: String, notes: String) =
        store.addFocusSession(level, activityType, durationMinutes, completed, dateKey, notes)
    override suspend fun addSleepLog(log: SleepLog) = store.addSleepLog(log)
    override suspend fun deleteSleepLog(logId: String) = store.deleteSleepLog(logId)
    override suspend fun addScreenTimeLog(dateKey: String, totalMinutes: Long, studyTimeMinutes: Long, phoneFreeMinutes: Long, entryType: String, notes: String) =
        store.addScreenTimeLog(dateKey, totalMinutes, studyTimeMinutes, phoneFreeMinutes, entryType, notes)
    override suspend fun clearAllUserRecords() = store.clearAllUserRecords()
}
