package com.tamilreminder.app.data

import androidx.lifecycle.LiveData
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Reminder operations
 * Provides all database operations for reminders
 */
@Dao
interface ReminderDao {
    
    /**
     * Insert a new reminder
     * @return The ID of the newly inserted reminder
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: Reminder): Long
    
    /**
     * Update an existing reminder
     */
    @Update
    suspend fun update(reminder: Reminder)
    
    /**
     * Delete a reminder
     */
    @Delete
    suspend fun delete(reminder: Reminder)
    
    /**
     * Delete a reminder by ID
     */
    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
    
    /**
     * Get a reminder by ID
     */
    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getReminderById(id: Long): Reminder?
    
    /**
     * Get a reminder by ID as LiveData
     */
    @Query("SELECT * FROM reminders WHERE id = :id")
    fun getReminderByIdLive(id: Long): LiveData<Reminder?>
    
    /**
     * Get all reminders ordered by date/time
     */
    @Query("SELECT * FROM reminders ORDER BY dateTimeMillis ASC")
    fun getAllReminders(): Flow<List<Reminder>>
    
    /**
     * Get all enabled reminders that haven't been completed
     */
    @Query("SELECT * FROM reminders WHERE isEnabled = 1 AND isCompleted = 0 ORDER BY dateTimeMillis ASC")
    fun getActiveReminders(): Flow<List<Reminder>>
    
    /**
     * Get all upcoming reminders (alarm time in the future)
     */
    @Query("SELECT * FROM reminders WHERE isEnabled = 1 AND isCompleted = 0 AND (dateTimeMillis - offsetMinutes * 60000) > :currentTimeMillis ORDER BY dateTimeMillis ASC")
    fun getUpcomingReminders(currentTimeMillis: Long = System.currentTimeMillis()): Flow<List<Reminder>>
    
    /**
     * Get all enabled reminders for rescheduling (e.g., after boot)
     */
    @Query("SELECT * FROM reminders WHERE isEnabled = 1 AND isCompleted = 0")
    suspend fun getAllEnabledRemindersSync(): List<Reminder>
    
    /**
     * Mark a reminder as completed
     */
    @Query("UPDATE reminders SET isCompleted = 1 WHERE id = :id")
    suspend fun markAsCompleted(id: Long)
    
    /**
     * Toggle reminder enabled status
     */
    @Query("UPDATE reminders SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setEnabled(id: Long, isEnabled: Boolean)
    
    /**
     * Get completed reminders
     */
    @Query("SELECT * FROM reminders WHERE isCompleted = 1 ORDER BY dateTimeMillis DESC")
    fun getCompletedReminders(): Flow<List<Reminder>>
    
    /**
     * Delete all completed reminders
     */
    @Query("DELETE FROM reminders WHERE isCompleted = 1")
    suspend fun deleteAllCompleted()
    
    /**
     * Get reminder count
     */
    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun getReminderCount(): Int
    
    /**
     * Get upcoming reminder count
     */
    @Query("SELECT COUNT(*) FROM reminders WHERE isEnabled = 1 AND isCompleted = 0 AND (dateTimeMillis - offsetMinutes * 60000) > :currentTimeMillis")
    suspend fun getUpcomingReminderCount(currentTimeMillis: Long = System.currentTimeMillis()): Int

    /**
     * Get missed reminders for today
     */
    @Query("SELECT COUNT(*) FROM reminders WHERE isMissed = 1 AND dateTimeMillis >= :startOfDay AND dateTimeMillis <= :endOfDay")
    suspend fun getMissedTodayCount(startOfDay: Long, endOfDay: Long): Int

    /**
     * Get medicine history for today (both taken and missed)
     */
    @Query("SELECT * FROM reminders WHERE isMedicine = 1 AND dateTimeMillis >= :startOfDay AND dateTimeMillis <= :endOfDay ORDER BY dateTimeMillis ASC")
    fun getMedicineHistoryToday(startOfDay: Long, endOfDay: Long): Flow<List<Reminder>>
}
