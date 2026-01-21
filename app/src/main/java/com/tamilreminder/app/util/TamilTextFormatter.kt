package com.tamilreminder.app.util

import com.tamilreminder.app.data.Reminder
import java.text.SimpleDateFormat
import java.util.*

/**
 * Tamil Text Formatter
 * 
 * This class provides "AI-like" text formatting to convert reminder messages
 * into natural, polite Tamil spoken text.
 * 
 * Features:
 * - Converts reminder titles and descriptions to spoken Tamil
 * - Adds polite greetings and phrases
 * - Formats dates and times in Tamil
 * - Personalizes messages with user's name
 */
object TamilTextFormatter {
    
    // Tamil number words for natural speech
    private val tamilNumbers = mapOf(
        0 to "பூஜ்யம்", 1 to "ஒன்று", 2 to "இரண்டு", 3 to "மூன்று", 4 to "நான்கு",
        5 to "ஐந்து", 6 to "ஆறு", 7 to "ஏழு", 8 to "எட்டு", 9 to "ஒன்பது",
        10 to "பத்து", 11 to "பதினொன்று", 12 to "பன்னிரண்டு", 13 to "பதிமூன்று",
        14 to "பதினான்கு", 15 to "பதினைந்து", 16 to "பதினாறு", 17 to "பதினேழு",
        18 to "பதினெட்டு", 19 to "பத்தொன்பது", 20 to "இருபது", 21 to "இருபத்தொன்று",
        22 to "இருபத்திரண்டு", 23 to "இருபத்திமூன்று", 24 to "இருபத்திநான்கு", 25 to "இருபத்தைந்து",
        26 to "இருபத்திஆறு", 27 to "இருபத்திஏழு", 28 to "இருபத்திஎட்டு", 29 to "இருபத்தொன்பது",
        30 to "முப்பது", 31 to "முப்பத்தொன்று", 32 to "முப்பத்திரண்டு", 33 to "முப்பத்திமூன்று",
        34 to "முப்பத்திநான்கு", 35 to "முப்பத்தைந்து", 36 to "முப்பத்திஆறு", 37 to "முப்பத்திஏழு",
        38 to "முப்பத்திஎட்டு", 39 to "முப்பத்தொன்பது", 40 to "நாற்பது", 41 to "நாற்பத்தொன்று",
        42 to "நாற்பத்திரண்டு", 43 to "நாற்பத்திமூன்று", 44 to "நாற்பத்திநான்கு", 45 to "நாற்பத்தைந்து",
        46 to "நாற்பத்திஆறு", 47 to "நாற்பத்திஏழு", 48 to "நாற்பத்திஎட்டு", 49 to "நாற்பத்தொன்பது",
        50 to "ஐம்பது", 51 to "ஐம்பத்தொன்று", 52 to "ஐம்பத்திரண்டு", 53 to "ஐம்பத்திமூன்று",
        54 to "ஐம்பத்திநான்கு", 55 to "ஐம்பத்தைந்து", 56 to "ஐம்பத்திஆறு", 57 to "ஐம்பத்திஏழு",
        58 to "ஐம்பத்திஎட்டு", 59 to "ஐம்பத்தொன்பது", 60 to "அறுபது"
    )
    
    // Tamil day names
    private val tamilDays = mapOf(
        Calendar.SUNDAY to "ஞாயிற்றுக்கிழமை",
        Calendar.MONDAY to "திங்கட்கிழமை",
        Calendar.TUESDAY to "செவ்வாய்க்கிழமை",
        Calendar.WEDNESDAY to "புதன்கிழமை",
        Calendar.THURSDAY to "வியாழக்கிழமை",
        Calendar.FRIDAY to "வெள்ளிக்கிழமை",
        Calendar.SATURDAY to "சனிக்கிழமை"
    )
    
    // Tamil month names
    private val tamilMonths = mapOf(
        Calendar.JANUARY to "ஜனவரி",
        Calendar.FEBRUARY to "பிப்ரவரி",
        Calendar.MARCH to "மார்ச்",
        Calendar.APRIL to "ஏப்ரல்",
        Calendar.MAY to "மே",
        Calendar.JUNE to "ஜூன்",
        Calendar.JULY to "ஜூலை",
        Calendar.AUGUST to "ஆகஸ்ட்",
        Calendar.SEPTEMBER to "செப்டம்பர்",
        Calendar.OCTOBER to "அக்டோபர்",
        Calendar.NOVEMBER to "நவம்பர்",
        Calendar.DECEMBER to "டிசம்பர்"
    )
    
    // Time period names
    private val timePeriods = mapOf(
        "morning" to "காலை",
        "afternoon" to "மதியம்",
        "evening" to "மாலை",
        "night" to "இரவு"
    )
    
    // Polite greetings
    private val greetings = listOf(
        "வணக்கம்.",
        "நல்ல நாள்.",
        ""
    )
    
    // Polite closings with more natural phrasing
    private val closings = listOf(
        "தயவுசெய்து இதை கவனத்தில் கொள்ளுங்கள்.",
        "மறக்காமல் இதைச் செய்யுங்கள் கனிவுடன் கேட்டுக்கொள்கிறேன்.",
        "சரியான நேரத்தில் இதைச் செய்வது நல்லது.",
        "உடல் நலத்தில் அக்கறை கொள்ளுங்கள்.",
        "நன்றி."
    )
    
    /**
     * Format a reminder into natural Tamil spoken text
     * 
     * Example output:
     * "விஷால், இது உங்கள் நினைவூட்டல். நாளை காலை 9 மணிக்கு உங்கள் architecture practical உள்ளது. தயவுசெய்து தயாராக இருங்கள்."
     */
    fun formatReminderForSpeech(reminder: Reminder): String {
        val builder = StringBuilder()
        
        // Add greeting if user name is provided
        if (reminder.userName.isNotBlank()) {
            builder.append("${reminder.userName}, ")
        }
        
        builder.append("இது உங்கள் நினைவூட்டல். ")
        
        // Format the time description
        val timeDescription = formatRelativeTime(reminder.dateTimeMillis)
        
        // Build the main message
        builder.append("$timeDescription ${reminder.title}")
        
        // Add description if not empty
        if (reminder.description.isNotBlank()) {
            builder.append(". இதில் நீங்கள் ${reminder.description} என்று குறிப்பிட்டுள்ளீர்கள்.")
        }
        
        // Add a polite closing
        builder.append(". ")
        builder.append(closings.random())
        
        return builder.toString()
    }
    
    /**
     * Format a reminder for speech with individual parameters
     * (Overloaded version for service use)
     */
    fun formatReminderForSpeech(
        title: String,
        description: String,
        userName: String = ""
    ): String {
        val builder = StringBuilder()
        
        // Add greeting if user name is provided
        if (userName.isNotBlank()) {
            builder.append("$userName, ")
        }
        
        builder.append("இது உங்கள் நினைவூட்டல். ")
        
        // Build the main message
        builder.append(title)
        
        // Add description if not empty
        if (description.isNotBlank()) {
            builder.append(". $description")
        }
        
        // Add a polite closing
        builder.append(". ")
        builder.append(closings.random())
        
        return builder.toString()
    }
    
    /**
     * Format time relative to now (Today, Tomorrow, etc.)
     */
    fun formatRelativeTime(timeMillis: Long): String {
        val reminderCal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
        }
        
        val now = Calendar.getInstance()
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        
        val dayOfWeek = tamilDays[reminderCal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val timeString = formatTimeInTamil(reminderCal)
        
        return when {
            isSameDay(reminderCal, now) -> {
                "இன்று $timeString"
            }
            isSameDay(reminderCal, tomorrow) -> {
                "நாளை $timeString"
            }
            isWithinWeek(reminderCal) -> {
                "$dayOfWeek $timeString"
            }
            else -> {
                val date = formatDateInTamil(reminderCal)
                "$date $timeString"
            }
        }
    }
    
    /**
     * Format time in Tamil (e.g., "காலை 9 மணிக்கு")
     */
    fun formatTimeInTamil(calendar: Calendar): String {
        val hour = calendar.get(Calendar.HOUR)
        val minute = calendar.get(Calendar.MINUTE)
        val amPm = calendar.get(Calendar.AM_PM)
        
        val period = when {
            amPm == Calendar.AM && hour < 5 -> "இரவு"
            amPm == Calendar.AM -> "காலை"
            hour < 4 -> "மதியம்"
            hour < 7 -> "மாலை"
            else -> "இரவு"
        }
        
        val hourDisplay = if (hour == 0) 12 else hour
        val hourWord = tamilNumbers[hourDisplay] ?: hourDisplay.toString()
        val minuteWord = if (minute > 0) tamilNumbers[minute] ?: minute.toString() else ""
        
        return if (minute == 0) {
            "$period $hourWord மணிக்கு"
        } else if (minute == 30) {
            "$period $hourWord மணி முப்பது நிமிடத்திற்கு"
        } else {
            "$period $hourWord மணி $minuteWord நிமிடத்திற்கு"
        }
    }
    
    /**
     * Format date in Tamil (e.g., "ஜனவரி 15 ஆம் தேதி")
     */
    fun formatDateInTamil(calendar: Calendar): String {
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = tamilMonths[calendar.get(Calendar.MONTH)] ?: ""
        val dayOfWeek = tamilDays[calendar.get(Calendar.DAY_OF_WEEK)] ?: ""
        
        return "$month $day ஆம் தேதி $dayOfWeek"
    }
    
    /**
     * Check if two calendars represent the same day
     */
    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
    
    /**
     * Check if the calendar is within the next 7 days
     */
    private fun isWithinWeek(calendar: Calendar): Boolean {
        val now = Calendar.getInstance()
        val weekLater = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        return calendar.after(now) && calendar.before(weekLater)
    }
    
    /**
     * Format reminder offset in Tamil
     */
    fun formatOffsetInTamil(offsetMinutes: Int): String {
        return when {
            offsetMinutes == 0 -> "நேரத்தில்"
            offsetMinutes < 60 -> "$offsetMinutes நிமிடங்கள் முன்பு"
            offsetMinutes < 1440 -> {
                val hours = offsetMinutes / 60
                "$hours மணி நேரம் முன்பு"
            }
            offsetMinutes < 10080 -> {
                val days = offsetMinutes / 1440
                "$days நாள் முன்பு"
            }
            else -> {
                val weeks = offsetMinutes / 10080
                "$weeks வாரம் முன்பு"
            }
        }
    }
    
    /**
     * Get current time greeting in Tamil
     */
    fun getTimeBasedGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "காலை வணக்கம்"
            hour < 17 -> "மதிய வணக்கம்"
            hour < 21 -> "மாலை வணக்கம்"
            else -> "இரவு வணக்கம்"
        }
    }
    
    /**
     * Format a simple announcement
     */
    fun formatAnnouncement(title: String, description: String, userName: String = ""): String {
        val greeting = if (userName.isNotBlank()) "$userName, " else ""
        val desc = if (description.isNotBlank()) " $description" else ""
        return "${greeting}கவனியுங்கள். $title.$desc"
    }
    
    /**
     * Format a warning/urgent reminder
     */
    fun formatUrgentReminder(reminder: Reminder): String {
        val name = if (reminder.userName.isNotBlank()) "${reminder.userName}, " else ""
        return "${name}முக்கியம்! உடனடியாக கவனிக்கவும். ${reminder.title}. ${reminder.description}"
    }
}
