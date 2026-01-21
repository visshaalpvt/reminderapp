package com.tamilreminder.app.data

import androidx.annotation.WorkerThread
import kotlinx.coroutines.flow.Flow

/**
 * Repository for Reminder data operations
 * Acts as a single source of truth for reminder data
 */
class ReminderRepository(private val reminderDao: ReminderDao) {
    
    // Get all reminders as a Flow
    val allReminders: Flow<List<Reminder>> = reminderDao.getAllReminders()
    
    // Get active (enabled and not completed) reminders
    val activeReminders: Flow<List<Reminder>> = reminderDao.getActiveReminders()
    
    // Get completed reminders
    val completedReminders: Flow<List<Reminder>> = reminderDao.getCompletedReminders()
    
    // Upcoming reminders as a property (for ViewModel)
    val upcomingReminders: Flow<List<Reminder>>
        get() = reminderDao.getUpcomingReminders(System.currentTimeMillis())
    
    /**
     * Insert a new reminder
     * @return The ID of the inserted reminder
     */
    @WorkerThread
    suspend fun insert(reminder: Reminder): Long {
        return reminderDao.insert(reminder)
    }
    
    /**
     * Update an existing reminder
     */
    @WorkerThread
    suspend fun update(reminder: Reminder) {
        reminderDao.update(reminder)
    }
    
    /**
     * Delete a reminder
     */
    @WorkerThread
    suspend fun delete(reminder: Reminder) {
        reminderDao.delete(reminder)
    }
    
    /**
     * Delete a reminder by ID
     */
    @WorkerThread
    suspend fun deleteById(id: Long) {
        reminderDao.deleteById(id)
    }
    
    /**
     * Get a reminder by ID
     */
    @WorkerThread
    suspend fun getReminderById(id: Long): Reminder? {
        return reminderDao.getReminderById(id)
    }
    
    /**
     * Get all enabled reminders synchronously (for rescheduling after boot)
     */
    @WorkerThread
    suspend fun getAllEnabledRemindersSync(): List<Reminder> {
        return reminderDao.getAllEnabledRemindersSync()
    }
    
    /**
     * Get all active reminders synchronously (alias for getAllEnabledRemindersSync)
     */
    @WorkerThread
    suspend fun getActiveRemindersSync(): List<Reminder> {
        return reminderDao.getAllEnabledRemindersSync()
    }
    
    /**
     * Mark a reminder as completed
     */
    @WorkerThread
    suspend fun markAsCompleted(id: Long) {
        reminderDao.markAsCompleted(id)
    }
    
    /**
     * Mark a reminder as completed (alias for markAsCompleted)
     */
    @WorkerThread
    suspend fun markCompleted(id: Long) {
        markAsCompleted(id)
    }
    
    /**
     * Toggle reminder enabled status
     */
    @WorkerThread
    suspend fun setEnabled(id: Long, isEnabled: Boolean) {
        reminderDao.setEnabled(id, isEnabled)
    }
    
    /**
     * Delete all completed reminders
     */
    @WorkerThread
    suspend fun deleteAllCompleted() {
        reminderDao.deleteAllCompleted()
    }
    
    /**
     * Get reminder count
     */
    @WorkerThread
    suspend fun getReminderCount(): Int {
        return reminderDao.getReminderCount()
    }
    
    /**
     * Get upcoming reminder count
     */
    @WorkerThread
    suspend fun getUpcomingReminderCount(): Int {
        return reminderDao.getUpcomingReminderCount(System.currentTimeMillis())
    }

    /**
     * Alias for getReminderById for easier use in Service
     */
    suspend fun getReminderByIdSync(id: Long): Reminder? {
        return reminderDao.getReminderById(id)
    }

    /**
     * Get missed reminders count for today
     */
    suspend fun getMissedTodayCount(startOfDay: Long, endOfDay: Long): Int {
        return reminderDao.getMissedTodayCount(startOfDay, endOfDay)
    }

    /**
     * Get medicine history for today
     */
    fun getMedicineHistoryToday(startOfDay: Long, endOfDay: Long): Flow<List<Reminder>> {
        return reminderDao.getMedicineHistoryToday(startOfDay, endOfDay)
    }
}
