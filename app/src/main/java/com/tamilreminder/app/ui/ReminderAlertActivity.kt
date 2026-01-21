package com.tamilreminder.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.tamilreminder.app.databinding.ActivityReminderAlertBinding
import com.tamilreminder.app.receiver.AlarmReceiver
import com.tamilreminder.app.service.ReminderAlarmService
import com.tamilreminder.app.util.TamilTextFormatter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Reminder Alert Activity - Simplified for Voice Only
 */
class ReminderAlertActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityReminderAlertBinding
    
    private var reminderId: Long = -1
    private var title: String = ""
    private var description: String = ""
    private var userName: String = ""
    private var reminderTime: Long = 0
    private var isMedicine: Boolean = false
    private var medPreset: String? = null
    private var speechSpeed: Float = 1.0f
    private var caregiverContact: String = ""
    private var isConfirmRequired: Boolean = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupWindowFlags()
        binding = ActivityReminderAlertBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        extractIntentData()
        setupUI()
        setupButtons()
    }
    
    private fun setupWindowFlags() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
    }
    
    private fun extractIntentData() {
        reminderId = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_ID, -1)
        title = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_TITLE) ?: ""
        description = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_DESCRIPTION) ?: ""
        userName = intent.getStringExtra(AlarmReceiver.EXTRA_REMINDER_USER_NAME) ?: ""
        reminderTime = intent.getLongExtra(AlarmReceiver.EXTRA_REMINDER_TIME, 0)
        isMedicine = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_MEDICINE, false)
        medPreset = intent.getStringExtra(AlarmReceiver.EXTRA_MED_PRESET)
        speechSpeed = intent.getFloatExtra(AlarmReceiver.EXTRA_SPEECH_SPEED, 1.0f)
        caregiverContact = intent.getStringExtra(AlarmReceiver.EXTRA_CAREGIVER_CONTACT) ?: ""
        isConfirmRequired = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_CONFIRM_REQUIRED, false)
    }
    
    private fun setupUI() {
        binding.textTitle.text = title
        binding.textDescription.text = description
        
        val tamilMessage = TamilTextFormatter.formatReminderForSpeech(
            title = title,
            description = description,
            userName = userName
        )
        binding.textTamilMessage.text = tamilMessage
        
        val dateFormat = SimpleDateFormat("hh:mm a", Locale("ta", "IN"))
        binding.textTime.text = dateFormat.format(if (reminderTime > 0) Date(reminderTime) else Date())
        
        // Hide Snooze button as per user request
        binding.buttonSnooze.visibility = View.GONE
        
        if (isMedicine) {
            binding.buttonStop.text = getString(R.string.btn_taken)
            val message = getString(R.string.press_ok_after_taking)
            binding.textTamilMessage.text = "${binding.textTamilMessage.text}\n\n$message"
        } else {
            binding.buttonStop.text = "சரி"
        }

        // Elder Mode / Slow Voice Adjustments
        if (speechSpeed < 1.0f) {
            applyElderModeUI()
        }
        
        if (caregiverContact.isBlank()) {
            binding.buttonEmergency.visibility = View.GONE
        }
        
        startPulseAnimation()
    }

    private fun applyElderModeUI() {
        binding.textTitle.textSize = 28f
        binding.textDescription.textSize = 24f
        binding.textTamilMessage.textSize = 18f
        binding.textTime.textSize = 56f
    }
    
    private fun startPulseAnimation() {
        val animation = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.pulse)
        binding.iconAlarm.startAnimation(animation)
    }
    
    private fun setupButtons() {
        binding.buttonStop.setOnClickListener { stopAlarm() }
        binding.buttonEmergency.setOnClickListener { makeEmergencyCall() }
    }

    private fun makeEmergencyCall() {
        if (caregiverContact.isNotBlank()) {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = android.net.Uri.parse("tel:$caregiverContact")
            }
            startActivity(intent)
        }
    }
    
    private fun stopAlarm() {
        val intent = Intent(this, ReminderAlarmService::class.java).apply {
            action = ReminderAlarmService.ACTION_STOP_ALARM
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        startService(intent)
        finish()
    }
    
    override fun onBackPressed() {
        // Do nothing
    }
}
