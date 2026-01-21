package com.tamilreminder.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.tamilreminder.app.R
import com.tamilreminder.app.data.OffsetPresets
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.data.RepeatType
import com.tamilreminder.app.databinding.ActivityAddReminderBinding
import com.tamilreminder.app.ui.viewmodel.ReminderViewModel
import java.text.SimpleDateFormat
import java.util.*

/**
 * Add/Edit Reminder Activity
 */
class AddReminderActivity : AppCompatActivity() {
    
    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
    
    private lateinit var binding: ActivityAddReminderBinding
    private val viewModel: ReminderViewModel by viewModels()
    
    private var reminderId: Long = 0
    private var isEditMode = false
    private var selectedDateTime = Calendar.getInstance()
    private var selectedOffsetMinutes = 0
    private var selectedRepeatType = RepeatType.NONE
    
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("ta", "IN"))
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale("ta", "IN"))
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddReminderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupOffsetSpinner()
        setupRepeatSpinner()
        setupMedPresetSpinner()
        setupSpeechSpeedSpinner()
        setupDateTimePickers()
        setupMedicineToggle()
        setupSimpleModeButton()
        setupCaregiverToggle()
        setupSaveButton()
        
        reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0)
        if (reminderId > 0) {
            isEditMode = true
            loadReminder()
        } else {
            selectedDateTime.add(Calendar.HOUR_OF_DAY, 1)
            selectedDateTime.set(Calendar.MINUTE, 0)
            selectedDateTime.set(Calendar.SECOND, 0)
            updateDateTimeDisplay()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = if (isEditMode) {
            getString(R.string.edit_reminder)
        } else {
            getString(R.string.add_reminder)
        }
    }
    
    private fun setupOffsetSpinner() {
        val offsets = OffsetPresets.getAll()
        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            offsets.map { it.second }
        )
        // Using custom dropdown item to fix visibility
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        binding.spinnerOffset.adapter = adapter
    }
    
    private fun setupRepeatSpinner() {
        val repeatLabels = listOf(
            "ஒரு முறை மட்டும்",
            "தினமும்",
            "வாரந்தோறும்",
            "மாதந்தோறும்"
        )
        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            repeatLabels
        )
        // Using custom dropdown item to fix visibility
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        binding.spinnerRepeat.adapter = adapter
    }
    
    private fun setupMedPresetSpinner() {
        val presets = listOf(
            getString(R.string.med_preset_morning),
            getString(R.string.med_preset_afternoon),
            getString(R.string.med_preset_night),
            getString(R.string.med_before_food),
            getString(R.string.med_after_food)
        )
        val adapter = ArrayAdapter(this, R.layout.spinner_item, presets)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        binding.spinnerMedPreset.adapter = adapter
    }

    private fun setupSpeechSpeedSpinner() {
        val speeds = listOf(
            getString(R.string.speed_normal),
            getString(R.string.speed_slow)
        )
        val adapter = ArrayAdapter(this, R.layout.spinner_item, speeds)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        binding.spinnerSpeechSpeed.adapter = adapter
    }

    private fun setupMedicineToggle() {
        binding.switchIsMedicine.setOnCheckedChangeListener { _, isChecked ->
            binding.layoutMedicineDetails.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
            // Simple mode is usually for medicine
            binding.btnSimpleMode.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private fun setupSimpleModeButton() {
        binding.btnSimpleMode.setOnClickListener {
            // Pick common times
            val presets = arrayOf(
                "காலை", 
                "மதியம்", 
                "இரவு",
                "சாப்பாட்டுக்கு முன்",
                "சாப்பாட்டுக்கு பின்"
            )
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.simple_timing_mode))
                .setItems(presets) { _, which ->
                    when (which) {
                        0 -> { // Morning
                            selectedDateTime.set(Calendar.HOUR_OF_DAY, 8)
                            selectedDateTime.set(Calendar.MINUTE, 0)
                        }
                        1 -> { // Afternoon
                            selectedDateTime.set(Calendar.HOUR_OF_DAY, 13)
                            selectedDateTime.set(Calendar.MINUTE, 0)
                        }
                        2 -> { // Night
                            selectedDateTime.set(Calendar.HOUR_OF_DAY, 20)
                            selectedDateTime.set(Calendar.MINUTE, 0)
                        }
                        3 -> { // Before Food (Breakfast)
                            selectedDateTime.set(Calendar.HOUR_OF_DAY, 7)
                            selectedDateTime.set(Calendar.MINUTE, 30)
                        }
                        4 -> { // After Food (Breakfast)
                            selectedDateTime.set(Calendar.HOUR_OF_DAY, 9)
                            selectedDateTime.set(Calendar.MINUTE, 0)
                        }
                    }
                    updateDateTimeDisplay()
                }
                .show()
        }
    }

    private fun setupCaregiverToggle() {
        binding.switchNotifyFamily.setOnCheckedChangeListener { _, isChecked ->
            binding.layoutCaregiverContact.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }
    }
    
    private fun setupDateTimePickers() {
        binding.buttonSelectDate.setOnClickListener { showDatePicker() }
        binding.buttonSelectTime.setOnClickListener { showTimePicker() }
        binding.textDate.setOnClickListener { showDatePicker() }
        binding.textTime.setOnClickListener { showTimePicker() }
    }
    
    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDateTime.set(Calendar.YEAR, year)
                selectedDateTime.set(Calendar.MONTH, month)
                selectedDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                updateDateTimeDisplay()
            },
            selectedDateTime.get(Calendar.YEAR),
            selectedDateTime.get(Calendar.MONTH),
            selectedDateTime.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
            show()
        }
    }
    
    private fun showTimePicker() {
        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedDateTime.set(Calendar.MINUTE, minute)
                updateDateTimeDisplay()
            },
            selectedDateTime.get(Calendar.HOUR_OF_DAY),
            selectedDateTime.get(Calendar.MINUTE),
            false
        ).show()
    }
    
    private fun updateDateTimeDisplay() {
        binding.textDate.text = dateFormat.format(selectedDateTime.time)
        binding.textTime.text = timeFormat.format(selectedDateTime.time)
    }
    
    private fun setupSaveButton() {
        binding.buttonSave.setOnClickListener { saveReminder() }
    }
    
    private fun loadReminder() {
        viewModel.getReminderById(reminderId)
        viewModel.selectedReminder.observe(this) { reminder ->
            reminder?.let { populateFields(it) }
        }
    }
    
    private fun populateFields(reminder: Reminder) {
        binding.editTextTitle.setText(reminder.title)
        binding.editTextDescription.setText(reminder.description)
        binding.editTextUserName.setText(reminder.userName)
        
        selectedDateTime.timeInMillis = reminder.dateTimeMillis
        updateDateTimeDisplay()
        
        val offsets = OffsetPresets.getAll()
        val offsetIndex = offsets.indexOfFirst { it.first == reminder.offsetMinutes }
        if (offsetIndex >= 0) binding.spinnerOffset.setSelection(offsetIndex)
        binding.spinnerRepeat.setSelection(reminder.repeatType.ordinal)

        binding.switchIsMedicine.isChecked = reminder.isMedicine
        if (reminder.isMedicine) {
            binding.layoutMedicineDetails.visibility = android.view.View.VISIBLE
            val medPresets = listOf(
                getString(R.string.med_preset_morning),
                getString(R.string.med_preset_afternoon),
                getString(R.string.med_preset_night),
                getString(R.string.med_before_food),
                getString(R.string.med_after_food)
            )
            val presetIndex = medPresets.indexOf(reminder.medPreset)
            if (presetIndex >= 0) binding.spinnerMedPreset.setSelection(presetIndex)
            
            binding.spinnerSpeechSpeed.setSelection(if (reminder.speechSpeed < 1.0f) 1 else 0)
            
            binding.switchConfirmAfterTaking.isChecked = reminder.isConfirmRequired
            binding.switchNotifyFamily.isChecked = reminder.notifyCaregiver
            binding.editTextCaregiverContact.setText(reminder.caregiverContact)
        }
    }
    
    private fun saveReminder() {
        val title = binding.editTextTitle.text.toString().trim()
        val description = binding.editTextDescription.text.toString().trim()
        val userName = binding.editTextUserName.text.toString().trim()
        
        if (title.isEmpty()) {
            binding.editTextTitle.error = "தலைப்பு தேவை"
            binding.editTextTitle.requestFocus()
            return
        }
        
        val offsets = OffsetPresets.getAll()
        selectedOffsetMinutes = offsets[binding.spinnerOffset.selectedItemPosition].first
        selectedRepeatType = RepeatType.values()[binding.spinnerRepeat.selectedItemPosition]

        val isMedicine = binding.switchIsMedicine.isChecked
        val medPreset = if (isMedicine) binding.spinnerMedPreset.selectedItem.toString() else null
        val speechSpeed = if (isMedicine && binding.spinnerSpeechSpeed.selectedItemPosition == 1) 0.7f else 1.0f

        val reminder = Reminder(
            id = reminderId,
            title = title,
            description = description,
            dateTimeMillis = selectedDateTime.timeInMillis,
            offsetMinutes = selectedOffsetMinutes,
            repeatType = selectedRepeatType,
            userName = userName,
            isEnabled = true,
            isCompleted = false,
            createdAt = if (isEditMode) {
                viewModel.selectedReminder.value?.createdAt ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            },
            isMedicine = isMedicine,
            medPreset = medPreset,
            speechSpeed = speechSpeed,
            isConfirmRequired = if (isMedicine) binding.switchConfirmAfterTaking.isChecked else false,
            notifyCaregiver = if (isMedicine) binding.switchNotifyFamily.isChecked else false,
            caregiverContact = if (isMedicine) binding.editTextCaregiverContact.text.toString() else "",
            foodRelation = if (isMedicine) {
                if (medPreset?.contains("முன்") == true) "BEFORE" 
                else if (medPreset?.contains("பின்") == true) "AFTER"
                else null
            } else null
        )
        
        if (isEditMode) {
            viewModel.updateReminder(reminder) {
                Toast.makeText(this, "நினைவூட்டல் புதுப்பிக்கப்பட்டது", Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            viewModel.insertReminder(reminder) {
                Toast.makeText(this, "நினைவூட்டல் சேர்க்கப்பட்டது", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
