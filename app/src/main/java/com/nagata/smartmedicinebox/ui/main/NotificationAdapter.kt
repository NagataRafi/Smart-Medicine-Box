package com.nagata.smartmedicinebox.ui.main

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.ItemNotificationBinding
import com.nagata.smartmedicinebox.model.AppNotification
import com.nagata.smartmedicinebox.util.SlotHelper

class NotificationAdapter : RecyclerView.Adapter<NotificationAdapter.NotifViewHolder>() {

    private var items: List<AppNotification> = emptyList()

    fun submitList(list: List<AppNotification>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotifViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class NotifViewHolder(private val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AppNotification) {
            val ctx = binding.root.context
            val style = SlotHelper.getStyle(item.slot)
            val isTaken = item.status == "taken"

            if (isTaken) {
                binding.viewNotifBar.backgroundTintList =
                    ColorStateList.valueOf(ctx.getColor(R.color.slot_5_green))
                binding.badgeStatus.setBackgroundResource(R.drawable.bg_status_taken)
                binding.ivStatus.setImageResource(R.drawable.ic_status_taken)
                binding.tvStatus.text = ctx.getString(R.string.status_taken)
                binding.tvStatus.setTextColor(ctx.getColor(R.color.status_taken_text))
            } else {
                binding.viewNotifBar.backgroundTintList =
                    ColorStateList.valueOf(ctx.getColor(R.color.status_missed_border))
                binding.badgeStatus.setBackgroundResource(R.drawable.bg_status_missed)
                binding.ivStatus.setImageResource(R.drawable.ic_status_missed)
                binding.tvStatus.text = ctx.getString(R.string.status_missed)
                binding.tvStatus.setTextColor(ctx.getColor(R.color.status_missed_text))
            }

            binding.tvNotifTitle.text = item.title
            binding.tvMedSlot.text = "${item.medName} • Sekat ${item.slot} (${style.colorName})"
            binding.tvMedSlot.setTextColor(SlotHelper.getTextColor(ctx, item.slot))
            binding.tvTimeInfo.text = item.timeText
        }
    }
}
