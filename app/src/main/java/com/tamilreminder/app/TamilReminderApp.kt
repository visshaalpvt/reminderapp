package com.tamilreminder.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.tamilreminder.app.data.ReminderDatabase
import com.tamilreminder.app.data.ReminderRepository

/**
 * Application class for Tamil AI Voice Reminder
 * Initializes database and notification channels
 */
class TamilReminderApp : Application() {

    // Lazy initialization of database and repository
    val database: ReminderDatabase by lazy { ReminderDatabase.getDatabase(this) }
    val repository: ReminderRepository by lazy { ReminderRepository(database.reminderDao()) }

    companion object {
        const val CHANNEL_ID_REMINDER = "tamil_reminder_channel"
        const val CHANNEL_ID_SERVICE = "tamil_reminder_service_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Main reminder notification channel - High priority for alarm-like notifications
            val reminderChannel = NotificationChannel(
                CHANNEL_ID_REMINDER,
                "நினைவூட்டல் அறிவிப்புகள்", // "Reminder Notifications" in Tamil
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "முக்கியமான நினைவூட்டல் அறிவிப்புகள்" // "Important reminder notifications"
                enableLights(true)
                enableVibration(true)
                setBypassDnd(true) // Bypass Do Not Disturb
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            // Service notification channel - Lower priority
            val serviceChannel = NotificationChannel(
                CHANNEL_ID_SERVICE,
                "சேவை அறிவிப்புகள்", // "Service Notifications"
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "பின்னணி சேவை அறிவிப்புகள்" // "Background service notifications"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(reminderChannel)
            notificationManager.createNotificationChannel(serviceChannel)
        }
    }
}
