package com.tamilreminder.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tamilreminder.app.R
import com.tamilreminder.app.data.Reminder
import com.tamilreminder.app.databinding.ItemMedicineHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class HistoryAdapter : ListAdapter<Reminder, HistoryAdapter.ViewHolder>(HistoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMedicineHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemMedicineHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val timeFormat = SimpleDateFormat("hh:mm a", Locale("ta", "IN"))

        fun bind(reminder: Reminder) {
            binding.textTitle.text = reminder.title
            val timeStr = reminder.medPreset ?: timeFormat.format(Date(reminder.dateTimeMillis))
            binding.textTime.text = timeStr

            if (reminder.isMissed) {
                binding.imageStatus.setImageResource(R.drawable.ic_close_circle)
                binding.imageStatus.imageTintList = ContextCompat.getColorStateList(binding.root.context, R.color.error)
                binding.textStatus.text = "தவறியது"
                binding.textStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.error))
            } else if (reminder.isCompleted) {
                binding.imageStatus.setImageResource(R.drawable.ic_check_circle)
                binding.imageStatus.imageTintList = ContextCompat.getColorStateList(binding.root.context, R.color.success)
                binding.textStatus.text = "எடுக்கப்பட்டது"
                binding.textStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.success))
            }
        }
    }

    class HistoryDiffCallback : DiffUtil.ItemCallback<Reminder>() {
        override fun areItemsTheSame(oldItem: Reminder, newItem: Reminder): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Reminder, newItem: Reminder): Boolean {
            return oldItem == newItem
        }
    }
}
