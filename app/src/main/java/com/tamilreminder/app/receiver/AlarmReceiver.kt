package com.tamilreminder.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.tamilreminder.app.service.ReminderAlarmService

/**
 * Alarm Receiver
 * 
 * BroadcastReceiver that receives alarm triggers from AlarmManager.
 * Starts the ReminderAlarmService to handle the alarm.
 */
class AlarmReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "AlarmReceiver"
        
        const val ACTION_ALARM_TRIGGERED = "com.tamilreminder.app.ACTION_ALARM_TRIGGERED"
        const val ACTION_STOP_ALARM = "com.tamilreminder.app.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.tamilreminder.app.ACTION_SNOOZE_ALARM"
        
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
        const val EXTRA_REMINDER_DESCRIPTION = "extra_reminder_description"
        const val EXTRA_REMINDER_USER_NAME = "extra_reminder_user_name"
        const val EXTRA_REMINDER_TIME = "extra_reminder_time"
        const val EXTRA_IS_MEDICINE = "extra_is_medicine"
        const val EXTRA_SPEECH_SPEED = "extra_speech_speed"
        const val EXTRA_MED_PRESET = "extra_med_preset"
        const val EXTRA_IS_CONFIRM_REQUIRED = "extra_is_confirm_required"
        const val EXTRA_REPEAT_INTERVAL = "extra_repeat_interval"
        const val EXTRA_NOTIFY_CAREGIVER = "extra_notify_caregiver"
        const val EXTRA_CAREGIVER_CONTACT = "extra_caregiver_contact"
        const val EXTRA_FOOD_RELATION = "extra_food_relation"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Alarm received: ${intent.action}")
        
        when (intent.action) {
            ACTION_ALARM_TRIGGERED -> {
                handleAlarmTriggered(context, intent)
            }
            ACTION_STOP_ALARM -> {
                val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
                stopAlarmService(context, reminderId)
            }
            ACTION_SNOOZE_ALARM -> {
                handleSnooze(context, intent)
            }
        }
    }
    
    private fun handleAlarmTriggered(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: ""
        val description = intent.getStringExtra(EXTRA_REMINDER_DESCRIPTION) ?: ""
        val userName = intent.getStringExtra(EXTRA_REMINDER_USER_NAME) ?: ""
        val reminderTime = intent.getLongExtra(EXTRA_REMINDER_TIME, 0)
        
        if (reminderId == -1L) {
            Log.e(TAG, "Invalid reminder ID received")
            return
        }
        
        Log.i(TAG, "Triggering alarm for reminder: $reminderId - $title")
        
        // Start the foreground service to handle the alarm
        val serviceIntent = Intent(context, ReminderAlarmService::class.java).apply {
            action = ReminderAlarmService.ACTION_START_ALARM
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_REMINDER_TITLE, title)
            putExtra(EXTRA_REMINDER_DESCRIPTION, description)
            putExtra(EXTRA_REMINDER_USER_NAME, userName)
            putExtra(EXTRA_REMINDER_TIME, reminderTime)
            putExtra(EXTRA_IS_MEDICINE, intent.getBooleanExtra(EXTRA_IS_MEDICINE, false))
            putExtra(EXTRA_SPEECH_SPEED, intent.getFloatExtra(EXTRA_SPEECH_SPEED, 1.0f))
            putExtra(EXTRA_MED_PRESET, intent.getStringExtra(EXTRA_MED_PRESET))
            putExtra(EXTRA_IS_CONFIRM_REQUIRED, intent.getBooleanExtra(EXTRA_IS_CONFIRM_REQUIRED, false))
            putExtra(EXTRA_REPEAT_INTERVAL, intent.getIntExtra(EXTRA_REPEAT_INTERVAL, 10))
            putExtra(EXTRA_NOTIFY_CAREGIVER, intent.getBooleanExtra(EXTRA_NOTIFY_CAREGIVER, false))
            putExtra(EXTRA_CAREGIVER_CONTACT, intent.getStringExtra(EXTRA_CAREGIVER_CONTACT))
            putExtra(EXTRA_FOOD_RELATION, intent.getStringExtra(EXTRA_FOOD_RELATION))
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
    
    private fun stopAlarmService(context: Context, reminderId: Long = -1) {
        val serviceIntent = Intent(context, ReminderAlarmService::class.java).apply {
            action = ReminderAlarmService.ACTION_STOP_ALARM
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        context.startService(serviceIntent)
    }
    
    private fun handleSnooze(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
        
        val serviceIntent = Intent(context, ReminderAlarmService::class.java).apply {
            action = ReminderAlarmService.ACTION_SNOOZE_ALARM
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        context.startService(serviceIntent)
    }
}
