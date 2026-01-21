package com.tamilreminder.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import android.widget.EditText
import android.text.InputType
import android.net.Uri
import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.tamilreminder.app.R
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.databinding.ActivityMainBinding
import com.tamilreminder.app.ui.adapter.ReminderAdapter
import com.tamilreminder.app.ui.viewmodel.ReminderViewModel
import kotlinx.coroutines.launch

/**
 * Main Activity - Displays list of reminders
 * 
 * Features:
 * - Shows all reminders in a RecyclerView
 * - FAB to add new reminders
 * - Swipe to delete functionality
 * - Toggle enable/disable reminders
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private val viewModel: ReminderViewModel by viewModels()
    private lateinit var adapter: ReminderAdapter
    private lateinit var historyAdapter: com.tamilreminder.app.ui.adapter.HistoryAdapter
    
    // Permission launcher for notifications (Android 13+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            showPermissionDeniedMessage()
        }
    }
    
    // Alarm permission launcher (Android 12+)
    private val alarmPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* Check handled in onResume */ }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        setupEmergencyButtons()
        setupFab()
        observeViewModel()
        checkPermissions()
    }
    
    override fun onResume() {
        super.onResume()
        viewModel.loadTodayData()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = getString(R.string.app_name)
    }
    
    private fun setupRecyclerView() {
        adapter = ReminderAdapter(
            onItemClick = { reminder ->
                // Open edit activity
                openEditReminder(reminder)
            },
            onToggleEnabled = { reminder ->
                viewModel.toggleReminderEnabled(reminder)
            },
            onDeleteClick = { reminder ->
                showDeleteConfirmation(reminder)
            }
        )
        
        binding.recyclerViewReminders.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
            setHasFixedSize(true)
        }

        historyAdapter = com.tamilreminder.app.ui.adapter.HistoryAdapter()
        binding.recyclerViewHistory.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = historyAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupEmergencyButtons() {
        binding.buttonCallSon.setOnClickListener { makeCall("son") }
        binding.buttonCallCaretaker.setOnClickListener { makeCall("caretaker") }
        
        binding.buttonCallSon.setOnLongClickListener { setPhoneNumber("son"); true }
        binding.buttonCallCaretaker.setOnLongClickListener { setPhoneNumber("caretaker"); true }
    }

    private fun makeCall(type: String) {
        val prefs = getSharedPreferences("emergency_contacts", Context.MODE_PRIVATE)
        val number = prefs.getString(type, "")
        if (number.isNullOrEmpty()) {
            setPhoneNumber(type)
        } else {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            startActivity(intent)
        }
    }

    private fun setPhoneNumber(type: String) {
        val prefs = getSharedPreferences("emergency_contacts", Context.MODE_PRIVATE)
        val current = prefs.getString(type, "")
        
        val input = EditText(this)
        input.setText(current)
        input.inputType = InputType.TYPE_CLASS_PHONE
        
        val title = if (type == "son") getString(R.string.call_son) else getString(R.string.call_caretaker)
        
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(getString(R.string.set_emergency_contact_message))
            .setView(input)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val newNumber = input.text.toString().trim()
                prefs.edit().putString(type, newNumber).apply()
                Toast.makeText(this, "எண் சேமிக்கப்பட்டது", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }
    
    private fun setupFab() {
        binding.fabAddReminder.setOnClickListener {
            val intent = Intent(this, AddReminderActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.upcomingReminders.collect { reminders ->
                    updateUI(reminders)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.medicineHistory.collect { history ->
                    historyAdapter.submitList(history)
                    binding.textHistoryTitle.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
                    binding.recyclerViewHistory.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
                }
            }
        }
        
        viewModel.missedCount.observe(this) { count ->
            if (count > 0) {
                binding.cardSummary.visibility = View.VISIBLE
                binding.textMissedSummary.text = getString(R.string.missed_summary, count)
            } else {
                binding.cardSummary.visibility = View.GONE
            }
        }
        
        viewModel.error.observe(this) { error ->
            error?.let {
                Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }
    
    private fun updateUI(reminders: List<Reminder>) {
        adapter.submitList(reminders)
        
        // Show/hide empty state
        if (reminders.isEmpty()) {
            binding.emptyStateLayout.visibility = View.VISIBLE
            binding.recyclerViewReminders.visibility = View.GONE
        } else {
            binding.emptyStateLayout.visibility = View.GONE
            binding.recyclerViewReminders.visibility = View.VISIBLE
        }
    }
    
    private fun openEditReminder(reminder: Reminder) {
        val intent = Intent(this, AddReminderActivity::class.java).apply {
            putExtra(AddReminderActivity.EXTRA_REMINDER_ID, reminder.id)
        }
        startActivity(intent)
    }
    
    private fun showDeleteConfirmation(reminder: Reminder) {
        AlertDialog.Builder(this)
            .setTitle("நினைவூட்டலை நீக்கு") // "Delete Reminder"
            .setMessage("இந்த நினைவூட்டலை நீக்க விரும்புகிறீர்களா?\n\n${reminder.title}")
            .setPositiveButton("நீக்கு") { _, _ -> // "Delete"
                viewModel.deleteReminder(reminder) {
                    Toast.makeText(this, "நினைவூட்டல் நீக்கப்பட்டது", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("ரத்து", null) // "Cancel"
            .show()
    }
    
    private fun checkPermissions() {
        // Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        // Check exact alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(android.app.AlarmManager::class.java)
            if (!alarmManager.canScheduleExactAlarms()) {
                showAlarmPermissionDialog()
            }
        }
    }
    
    private fun showAlarmPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("அலாரம் அனுமதி தேவை") // "Alarm Permission Required"
            .setMessage("நினைவூட்டல்களைச் சரியான நேரத்தில் அனுப்ப, தயவுசெய்து அலாரம் அனுமதி வழங்கவும்.")
            .setPositiveButton("அமைப்புகளுக்குச் செல்") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    alarmPermissionLauncher.launch(intent)
                }
            }
            .setNegativeButton("பின்னர்", null)
            .show()
    }
    
    private fun showPermissionDeniedMessage() {
        Snackbar.make(
            binding.root,
            "அறிவிப்பு அனுமதி இல்லாமல் நினைவூட்டல்கள் காட்டப்படாது",
            Snackbar.LENGTH_LONG
        ).show()
    }
}
