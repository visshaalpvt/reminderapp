package com.tamilreminder.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.tamilreminder.app.TamilReminderApp
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.data.ReminderRepository
import com.tamilreminder.app.util.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * ViewModel for Reminder operations
 * Manages reminder data and communicates with the repository
 */
class ReminderViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: ReminderRepository
    private val alarmScheduler: AlarmScheduler
    
    // All reminders as a StateFlow
    val allReminders: StateFlow<List<Reminder>>
    
    // Upcoming reminders (active and future)
    val upcomingReminders: StateFlow<List<Reminder>>
    
    // Loading state
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading
    
    // Error state
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    
    // Selected reminder for editing
    private val _selectedReminder = MutableLiveData<Reminder?>()
    val selectedReminder: LiveData<Reminder?> = _selectedReminder
    
    // Medicine history for today
    private val _medicineHistory = MutableStateFlow<List<Reminder>>(emptyList())
    val medicineHistory: StateFlow<List<Reminder>> = _medicineHistory

    // Missed count for today
    private val _missedCount = MutableLiveData<Int>(0)
    val missedCount: LiveData<Int> = _missedCount
    
    init {
        val app = application as TamilReminderApp
        repository = app.repository
        alarmScheduler = AlarmScheduler(application)
        
        // Convert Flows to StateFlows for easier observation
        allReminders = repository.allReminders
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        
        upcomingReminders = repository.upcomingReminders
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
            
        loadTodayData()
    }

    fun loadTodayData() {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfDay = calendar.timeInMillis
        
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.timeInMillis

        viewModelScope.launch {
            repository.getMedicineHistoryToday(startOfDay, endOfDay).collect {
                _medicineHistory.value = it
            }
        }

        viewModelScope.launch {
            _missedCount.value = repository.getMissedTodayCount(startOfDay, endOfDay)
        }
    }
    
    /**
     * Insert a new reminder and schedule its alarm
     */
    fun insertReminder(reminder: Reminder, onComplete: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val id = repository.insert(reminder)
                
                // Get the inserted reminder with the generated ID
                val insertedReminder = reminder.copy(id = id)
                
                // Schedule the alarm
                if (insertedReminder.isEnabled && !insertedReminder.isPast()) {
                    alarmScheduler.scheduleAlarm(insertedReminder)
                }
                
                onComplete?.invoke(id)
            } catch (e: Exception) {
                _error.value = "நினைவூட்டலைச் சேர்ப்பதில் பிழை: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Update an existing reminder and reschedule its alarm
     */
    fun updateReminder(reminder: Reminder, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                
                // Cancel old alarm
                alarmScheduler.cancelAlarm(reminder.id)
                
                // Update in database
                repository.update(reminder)
                
                // Schedule new alarm if enabled
                if (reminder.isEnabled && !reminder.isPast()) {
                    alarmScheduler.scheduleAlarm(reminder)
                }
                
                onComplete?.invoke()
            } catch (e: Exception) {
                _error.value = "நினைவூட்டலைப் புதுப்பிப்பதில் பிழை: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Delete a reminder and cancel its alarm
     */
    fun deleteReminder(reminder: Reminder, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                
                // Cancel alarm
                alarmScheduler.cancelAlarm(reminder.id)
                
                // Delete from database
                repository.delete(reminder)
                
                onComplete?.invoke()
            } catch (e: Exception) {
                _error.value = "நினைவூட்டலை நீக்குவதில் பிழை: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Toggle reminder enabled state
     */
    fun toggleReminderEnabled(reminder: Reminder) {
        val updated = reminder.copy(isEnabled = !reminder.isEnabled)
        updateReminder(updated)
    }
    
    /**
     * Mark reminder as completed
     */
    fun markReminderCompleted(reminderId: Long) {
        viewModelScope.launch {
            try {
                repository.markCompleted(reminderId)
                alarmScheduler.cancelAlarm(reminderId)
            } catch (e: Exception) {
                _error.value = "Error completing reminder: ${e.message}"
            }
        }
    }
    
    /**
     * Get a reminder by ID
     */
    fun getReminderById(id: Long) {
        viewModelScope.launch {
            try {
                _selectedReminder.value = repository.getReminderById(id)
            } catch (e: Exception) {
                _error.value = "Error fetching reminder: ${e.message}"
            }
        }
    }
    
    /**
     * Clear error state
     */
    fun clearError() {
        _error.value = null
    }
    
    /**
     * Clear selected reminder
     */
    fun clearSelectedReminder() {
        _selectedReminder.value = null
    }
}
