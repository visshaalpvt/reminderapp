package com.tamilreminder.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.tamilreminder.app.R
import com.tamilreminder.app.TamilReminderApp
import com.tamilreminder.app.receiver.AlarmReceiver
import com.tamilreminder.app.ui.ReminderAlertActivity
import com.tamilreminder.app.util.TamilTTSHelper
import com.tamilreminder.app.util.TamilTextFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reminder Alarm Service
 * 
 * Modified: NO ALARM SOUND. Only Tamil Voice Reminder.
 */
class ReminderAlarmService : Service() {
    
    companion object {
        private const val TAG = "ReminderAlarmService"
        private const val NOTIFICATION_ID = 1001
        
        const val ACTION_START_ALARM = "com.tamilreminder.app.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.tamilreminder.app.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.tamilreminder.app.ACTION_SNOOZE_ALARM"
        
        private const val MAX_ALARM_DURATION_MS = 180000L // 3 minutes max
        private const val TTS_REPEAT_INTERVAL_MS = 5000L // Repeat TTS every 5 seconds
    }
    
    private var vibrator: Vibrator? = null
    private var ttsHelper: TamilTTSHelper? = null
    private var isAlarmPlaying = false

    private val serviceScope = CoroutineScope(Dispatchers.Main)
    
    override fun onCreate() {
        super.onCreate()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        
        ttsHelper = TamilTTSHelper(this)
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val reminderId = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_ID, -1)
                val title = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_TITLE) ?: ""
                val description = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_DESCRIPTION) ?: ""
                val userName = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_USER_NAME) ?: ""
                val reminderTime = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_TIME, 0)
                val isMedicine = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_MEDICINE, false)
                val speechSpeed = intent.getFloatExtra(AlarmReceiver.EXTRA_SPEECH_SPEED, 1.0f)
                val medPreset = intent.getStringExtra(AlarmReceiver.EXTRA_MED_PRESET)
                val isConfirmRequired = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_CONFIRM_REQUIRED, false)
                val notifyCaregiver = intent.getBooleanExtra(AlarmReceiver.EXTRA_NOTIFY_CAREGIVER, false)
                val caregiverContact = intent.getStringExtra(AlarmReceiver.EXTRA_CAREGIVER_CONTACT) ?: ""
                
                startAlarm(reminderId, title, description, userName, reminderTime, isMedicine, speechSpeed, medPreset, isConfirmRequired, notifyCaregiver, caregiverContact)
            }
            ACTION_STOP_ALARM -> {
                val reminderId = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_ID, -1)
                stopAlarm(reminderId, false)
            }
            ACTION_SNOOZE_ALARM -> {
                val reminderId = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_ID, -1)
                stopAlarm(reminderId, false) 
            }
        }
        return START_NOT_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun startAlarm(
        reminderId: Long,
        title: String,
        description: String,
        userName: String,
        reminderTime: Long,
        isMedicine: Boolean,
        speechSpeed: Float,
        medPreset: String?,
        isConfirmRequired: Boolean,
        notifyCaregiver: Boolean,
        caregiverContact: String
    ) {
        isAlarmPlaying = true
        
        val notification = createAlarmNotification(reminderId, title, description)
        startForeground(NOTIFICATION_ID, notification)
        
        launchAlertActivity(reminderId, title, description, userName, reminderTime, isMedicine, speechSpeed, medPreset)
        
        startVibration()
        
        serviceScope.launch {
            var tamilMessage = TamilTextFormatter.formatReminderForSpeech(
                title = title,
                description = description,
                userName = userName
            )
            
            if (isMedicine) {
                medPreset?.let {
                    val cleanPreset = it.split("(")[0].trim() // Remove English in parenthesis
                    tamilMessage = "சரியான நேரத்திற்கு மருந்து எடுக்கும் நேரம் வந்துவிட்டது. $cleanPreset. $tamilMessage"
                }
                tamilMessage += ". " + getString(R.string.press_ok_after_taking)
            }
            
            delay(1000)

            while (isAlarmPlaying) {
                if (ttsHelper?.isReady() == true) {
                    ttsHelper?.speakWithRate(tamilMessage, speechSpeed)
                }
                delay(TTS_REPEAT_INTERVAL_MS + 5000) // Wait for speech + gap
            }
        }
        
        serviceScope.launch {
            while (isAlarmPlaying) {
                if (ttsReady && !ttsHelper.isSpeaking()) {
                    ttsHelper.speak(tamilMessage, TextToSpeech.QUEUE_ADD)
                }
                
                // Repeat voice every 30 seconds for urgency
                delay(30000)
                
                // Check if we reached the max duration to notify family
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= MAX_ALARM_DURATION_MS && isConfirmRequired && notifyCaregiver) {
                    sendCaregiverNotification(title, caregiverContact)
                    // Only notify once
                    break 
                }
                
                if (!isConfirmRequired && elapsed >= MAX_ALARM_DURATION_MS) {
                    stopAlarm(reminderId, true)
                    break
                }
            }
        }
    }

    private val startTime = System.currentTimeMillis()
    
    private fun sendCaregiverNotification(title: String, contact: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val caregiverNotification = NotificationCompat.Builder(this, TamilReminderApp.CHANNEL_ID_REMINDER)
            .setContentTitle("⚠️ குடும்பத்தினருக்கு தகவல்")
            .setContentText("மருந்து எடுக்கவில்லை: $title")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIFICATION_ID + 1, caregiverNotification)
        Log.i(TAG, "Caregiver notification sent for $title")
    }
    
    private fun createAlarmNotification(reminderId: Long, title: String, description: String): Notification {
        val fullScreenIntent = Intent(this, ReminderAlertActivity::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_REMINDER_DESCRIPTION, description)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, reminderId.toInt(), fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val stopIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_STOP_ALARM
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            this, reminderId.toInt() + 1000, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, TamilReminderApp.CHANNEL_ID_REMINDER)
            .setContentTitle("🔔 தமிழ் நினைவூட்டல்")
            .setContentText(title)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .addAction(R.drawable.ic_stop, "சரி", stopPendingIntent)
            .build()
    }
    
    private fun launchAlertActivity(
        reminderId: Long, 
        title: String, 
        description: String, 
        userName: String, 
        reminderTime: Long,
        isMedicine: Boolean,
        speechSpeed: Float,
        medPreset: String?
    ) {
        val intent = Intent(this, ReminderAlertActivity::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_REMINDER_DESCRIPTION, description)
            putExtra(AlarmReceiver.EXTRA_REMINDER_USER_NAME, userName)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmReceiver.EXTRA_IS_MEDICINE, isMedicine)
            putExtra(AlarmReceiver.EXTRA_SPEECH_SPEED, speechSpeed)
            putExtra(AlarmReceiver.EXTRA_MED_PRESET, medPreset)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
    }
    
    private fun startVibration() {
        val pattern = longArrayOf(0, 300, 300)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }
    
    private fun stopAlarm(reminderId: Long = -1, timedOut: Boolean = false) {
        isAlarmPlaying = false
        vibrator?.cancel()
        ttsHelper?.stop()
        
        if (reminderId != -1L) {
            val repository = (application as TamilReminderApp).repository
            serviceScope.launch(Dispatchers.IO) {
                val reminder = repository.getReminderByIdSync(reminderId)
                reminder?.let {
                    val updated = if (timedOut) {
                        it.copy(isMissed = true, isCompleted = true)
                    } else {
                        it.copy(isCompleted = true, acknowledgedAt = System.currentTimeMillis())
                    }
                    repository.update(updated)
                    Log.i(TAG, "Reminder updated: id=$reminderId, missed=$timedOut")
                }
            }
        }
        
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    
    override fun onDestroy() {
        stopAlarm()
        ttsHelper?.shutdown()
        super.onDestroy()
    }
}
