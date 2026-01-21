package com.tamilreminder.app.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tamilreminder.app.R
import com.tamilreminder.app.data.OffsetPresets
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.data.RepeatType
import java.text.SimpleDateFormat
import java.util.*

/**
 * RecyclerView Adapter for displaying reminders
 * Uses ListAdapter with DiffUtil for efficient updates
 */
class ReminderAdapter(
    private val onItemClick: (Reminder) -> Unit,
    private val onToggleEnabled: (Reminder) -> Unit,
    private val onDeleteClick: (Reminder) -> Unit
) : ListAdapter<Reminder, ReminderAdapter.ReminderViewHolder>(ReminderDiffCallback()) {
    
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("ta", "IN"))
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale("ta", "IN"))
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reminder, parent, false)
        return ReminderViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ReminderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ReminderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textTitle: TextView = itemView.findViewById(R.id.textTitle)
        private val textDescription: TextView = itemView.findViewById(R.id.textDescription)
        private val textDateTime: TextView = itemView.findViewById(R.id.textDateTime)
        private val textOffset: TextView = itemView.findViewById(R.id.textOffset)
        private val textRepeat: TextView = itemView.findViewById(R.id.textRepeat)
        private val textMedicine: TextView = itemView.findViewById(R.id.textMedicine)
        private val switchEnabled: Switch = itemView.findViewById(R.id.switchEnabled)
        private val buttonDelete: ImageButton = itemView.findViewById(R.id.buttonDelete)
        
        fun bind(reminder: Reminder) {
            textTitle.text = reminder.title
            textDescription.text = reminder.description
            
            // Format date and time
            textDateTime.text = dateTimeFormat.format(Date(reminder.dateTimeMillis))
            
            // Show offset info
            if (reminder.offsetMinutes > 0) {
                textOffset.visibility = View.VISIBLE
                textOffset.text = "⏰ ${OffsetPresets.getLabel(reminder.offsetMinutes)}"
            } else {
                textOffset.visibility = View.GONE
            }
            
            // Show repeat info
            if (reminder.repeatType != RepeatType.NONE) {
                textRepeat.visibility = View.VISIBLE
                textRepeat.text = "🔁 ${getRepeatLabel(reminder.repeatType)}"
            } else {
                textRepeat.visibility = View.GONE
            }

            // Show medicine tag
            if (reminder.isMedicine) {
                textMedicine.visibility = View.VISIBLE
                textMedicine.text = "💊 " + (reminder.medPreset ?: "மருந்து")
            } else {
                textMedicine.visibility = View.GONE
            }
            
            // Set enabled state
            switchEnabled.isChecked = reminder.isEnabled
            
            // Apply disabled appearance
            val alpha = if (reminder.isEnabled) 1.0f else 0.5f
            textTitle.alpha = alpha
            textDescription.alpha = alpha
            textDateTime.alpha = alpha
            
            // Click listeners
            itemView.setOnClickListener { onItemClick(reminder) }
            
            switchEnabled.setOnCheckedChangeListener { _, _ ->
                onToggleEnabled(reminder)
            }
            
            buttonDelete.setOnClickListener { onDeleteClick(reminder) }
        }
        
        private fun getRepeatLabel(repeatType: RepeatType): String {
            return when (repeatType) {
                RepeatType.NONE -> ""
                RepeatType.DAILY -> "தினமும்"
                RepeatType.WEEKLY -> "வாரந்தோறும்"
                RepeatType.MONTHLY -> "மாதந்தோறும்"
            }
        }
    }
    
    class ReminderDiffCallback : DiffUtil.ItemCallback<Reminder>() {
        override fun areItemsTheSame(oldItem: Reminder, newItem: Reminder): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Reminder, newItem: Reminder): Boolean {
            return oldItem == newItem
        }
    }
}
