package com.tamilreminder.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.tamilreminder.app.TamilReminderApp
import com.tamilreminder.app.util.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Boot Receiver
 * 
 * Reschedules all active reminders after device reboot.
 * Android clears all alarms when the device is rebooted,
 * so we need to reschedule them.
 */
class BootReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "BootReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            
            Log.i(TAG, "Device booted - rescheduling all reminders")
            
            val pendingResult = goAsync()
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rescheduleAllReminders(context)
                } catch (e: Exception) {
                    Log.e(TAG, "Error rescheduling reminders", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
    
    private suspend fun rescheduleAllReminders(context: Context) {
        val app = context.applicationContext as TamilReminderApp
        val repository = app.repository
        val alarmScheduler = AlarmScheduler(context)
        
        // Get all active (enabled and not completed) reminders
        val reminders = repository.getActiveRemindersSync()
        
        Log.i(TAG, "Found ${reminders.size} active reminders to reschedule")
        
        for (reminder in reminders) {
            // Only schedule if the reminder is in the future
            if (!reminder.isPast()) {
                alarmScheduler.scheduleAlarm(reminder)
                Log.d(TAG, "Rescheduled reminder: ${reminder.id} - ${reminder.title}")
            } else {
                Log.d(TAG, "Skipped past reminder: ${reminder.id} - ${reminder.title}")
            }
        }
        
        Log.i(TAG, "Finished rescheduling reminders")
    }
}
