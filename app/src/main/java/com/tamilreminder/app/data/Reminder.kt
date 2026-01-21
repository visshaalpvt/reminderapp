package com.tamilreminder.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Reminder Entity - Database model for reminders
 * 
 * Database Schema:
 * ┌──────────────────────────────────────────────────────────────────────────┐
 * │ reminders                                                                 │
 * ├──────────────────────────────────────────────────────────────────────────┤
 * │ id           │ INTEGER PRIMARY KEY AUTOINCREMENT                         │
 * │ title        │ TEXT NOT NULL (Reminder title)                            │
 * │ description  │ TEXT NOT NULL (Detailed description)                      │
 * │ dateTimeMillis│ INTEGER NOT NULL (Scheduled time in milliseconds)        │
 * │ offsetMinutes│ INTEGER NOT NULL DEFAULT 0 (Minutes before to remind)     │
 * │ isEnabled    │ INTEGER NOT NULL DEFAULT 1 (0 = disabled, 1 = enabled)    │
 * │ isCompleted  │ INTEGER NOT NULL DEFAULT 0 (0 = pending, 1 = completed)   │
 * │ repeatType   │ TEXT NOT NULL DEFAULT "NONE" (NONE, DAILY, WEEKLY)        │
 * │ createdAt    │ INTEGER NOT NULL (Creation timestamp)                     │
 * │ userName     │ TEXT (Optional user name for personalized message)        │
 * └──────────────────────────────────────────────────────────────────────────┘
 */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    val title: String,
    
    val description: String,
    
    // The actual date/time when the event occurs (not the reminder time)
    val dateTimeMillis: Long,
    
    // How many minutes before the event to send the reminder
    val offsetMinutes: Int = 0,
    
    // Whether the reminder is active
    val isEnabled: Boolean = true,
    
    // Whether the reminder has been acknowledged
    val isCompleted: Boolean = false,
    
    // Repeat type: NONE, DAILY, WEEKLY, MONTHLY
    val repeatType: RepeatType = RepeatType.NONE,
    
    // Creation timestamp
    val createdAt: Long = System.currentTimeMillis(),
    
    // User's name for personalized Tamil message
    val userName: String = "",

    // NEW FIELDS FOR MEDICINE REMINDERS
    val isMedicine: Boolean = false,
    
    // Preset like "Morning", "Afternoon", "Night"
    val medPreset: String? = null,
    
    // Speech speed: 1.0 = normal, 0.7 = slow
    val speechSpeed: Float = 1.0f,
    
    // Whether the reminder was missed (timed out without acknowledgment)
    val isMissed: Boolean = false,
    
    // When it was acknowledged
    val acknowledgedAt: Long? = null,

    // Whether manual confirmation "Taken" is required to stop repeating
    val isConfirmRequired: Boolean = false,
    
    // Minutes between repeats if not confirmed
    val repeatIntervalMinutes: Int = 10,
    
    // Notify caregiver if missed
    val notifyCaregiver: Boolean = false,
    
    // Caregiver contact
    val caregiverContact: String = "",
    
    // Relation to food: "Before food", "After food", or null
    val foodRelation: String? = null
) {
    /**
     * Calculate the actual alarm trigger time
     * (Event time - offset)
     */
    fun getAlarmTimeMillis(): Long {
        return dateTimeMillis - (offsetMinutes * 60 * 1000L)
    }
    
    /**
     * Check if the reminder is in the past
     */
    fun isPast(): Boolean {
        return getAlarmTimeMillis() < System.currentTimeMillis()
    }
}

/**
 * Repeat type enum for recurring reminders
 */
enum class RepeatType {
    NONE,       // One-time reminder
    DAILY,      // Repeat every day
    WEEKLY,     // Repeat every week
    MONTHLY     // Repeat every month
}

/**
 * Offset presets for common reminder timings
 */
object OffsetPresets {
    const val AT_TIME = 0           // Exact time
    const val MINUTES_5 = 5         // 5 minutes before
    const val MINUTES_15 = 15       // 15 minutes before
    const val MINUTES_30 = 30       // 30 minutes before
    const val HOUR_1 = 60           // 1 hour before
    const val HOURS_2 = 120         // 2 hours before
    const val DAY_1 = 1440          // 1 day before
    const val DAYS_2 = 2880         // 2 days before
    const val WEEK_1 = 10080        // 1 week before
    
    fun getLabel(offsetMinutes: Int): String {
        return when (offsetMinutes) {
            AT_TIME -> "நேரத்தில்" // "At time"
            MINUTES_5 -> "5 நிமிடங்கள் முன்பு"
            MINUTES_15 -> "15 நிமிடங்கள் முன்பு"
            MINUTES_30 -> "30 நிமிடங்கள் முன்பு"
            HOUR_1 -> "1 மணி நேரம் முன்பு"
            HOURS_2 -> "2 மணி நேரம் முன்பு"
            DAY_1 -> "1 நாள் முன்பு"
            DAYS_2 -> "2 நாட்கள் முன்பு"
            WEEK_1 -> "1 வாரம் முன்பு"
            else -> "$offsetMinutes நிமிடங்கள் முன்பு"
        }
    }
    
    fun getAll(): List<Pair<Int, String>> {
        return listOf(
            AT_TIME to getLabel(AT_TIME),
            MINUTES_5 to getLabel(MINUTES_5),
            MINUTES_15 to getLabel(MINUTES_15),
            MINUTES_30 to getLabel(MINUTES_30),
            HOUR_1 to getLabel(HOUR_1),
            HOURS_2 to getLabel(HOURS_2),
            DAY_1 to getLabel(DAY_1),
            DAYS_2 to getLabel(DAYS_2),
            WEEK_1 to getLabel(WEEK_1)
        )
    }
}
