package com.tamilreminder.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.receiver.AlarmReceiver

/**
 * Alarm Scheduler
 * 
 * Handles scheduling and canceling alarms for reminders using AlarmManager.
 * Uses exact alarms to ensure reminders trigger at the correct time.
 * 
 * Key Features:
 * - Exact alarm scheduling for precise timing
 * - Supports API 21+ (handles different alarm APIs)
 * - Handles wake locks automatically
 * - Can reschedule all alarms after device boot
 */
class AlarmScheduler(private val context: Context) {
    
    companion object {
        private const val TAG = "AlarmScheduler"
    }
    
    /**
     * Schedule an alarm for a reminder
     * 
     * @param reminder The reminder to schedule
     */
    fun scheduleAlarm(reminder: Reminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val alarmTimeMillis = reminder.getAlarmTimeMillis()
        
        // Don't schedule if the alarm time is in the past
        if (alarmTimeMillis <= System.currentTimeMillis()) {
            Log.w(TAG, "Alarm time is in the past for reminder ${reminder.id}, skipping")
            return
        }
        
        val intent = createAlarmIntent(reminder)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            // Use exact alarm for precise timing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12+ requires checking exact alarm permission
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(alarmTimeMillis, pendingIntent),
                        pendingIntent
                    )
                } else {
                    // Fall back to inexact alarm if permission not granted
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmTimeMillis,
                        pendingIntent
                    )
                    Log.w(TAG, "Exact alarm permission not granted, using inexact alarm")
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Android 6.0+ with Doze mode
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(alarmTimeMillis, pendingIntent),
                    pendingIntent
                )
            } else {
                // Older Android versions
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    alarmTimeMillis,
                    pendingIntent
                )
            }
            
            Log.i(TAG, "Alarm scheduled for reminder ${reminder.id} at $alarmTimeMillis")
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to schedule exact alarm: ${e.message}")
            // Fall back to inexact alarm
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                alarmTimeMillis,
                pendingIntent
            )
        }
    }
    
    /**
     * Cancel a scheduled alarm for a reminder
     * 
     * @param reminderId The ID of the reminder to cancel
     */
    fun cancelAlarm(reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGERED
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        
        Log.i(TAG, "Alarm cancelled for reminder $reminderId")
    }
    
    /**
     * Create the intent for the alarm broadcast
     */
    private fun createAlarmIntent(reminder: Reminder): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGERED
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(AlarmReceiver.EXTRA_REMINDER_DESCRIPTION, reminder.description)
            putExtra(AlarmReceiver.EXTRA_REMINDER_USER_NAME, reminder.userName)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TIME, reminder.dateTimeMillis)
            putExtra(AlarmReceiver.EXTRA_IS_MEDICINE, reminder.isMedicine)
            putExtra(AlarmReceiver.EXTRA_SPEECH_SPEED, reminder.speechSpeed)
            putExtra(AlarmReceiver.EXTRA_MED_PRESET, reminder.medPreset)
            putExtra(AlarmReceiver.EXTRA_IS_CONFIRM_REQUIRED, reminder.isConfirmRequired)
            putExtra(AlarmReceiver.EXTRA_REPEAT_INTERVAL, reminder.repeatIntervalMinutes)
            putExtra(AlarmReceiver.EXTRA_NOTIFY_CAREGIVER, reminder.notifyCaregiver)
            putExtra(AlarmReceiver.EXTRA_CAREGIVER_CONTACT, reminder.caregiverContact)
            putExtra(AlarmReceiver.EXTRA_FOOD_RELATION, reminder.foodRelation)
        }
    }
    
    /**
     * Reschedule all active alarms
     * Called after device boot or app update
     * 
     * @param reminders List of reminders to reschedule
     */
    fun rescheduleAllAlarms(reminders: List<Reminder>) {
        Log.i(TAG, "Rescheduling ${reminders.size} alarms")
        
        for (reminder in reminders) {
            if (reminder.isEnabled && !reminder.isCompleted) {
                val alarmTime = reminder.getAlarmTimeMillis()
                if (alarmTime > System.currentTimeMillis()) {
                    scheduleAlarm(reminder)
                }
            }
        }
    }
    
    /**
     * Check if exact alarms can be scheduled
     */
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}
