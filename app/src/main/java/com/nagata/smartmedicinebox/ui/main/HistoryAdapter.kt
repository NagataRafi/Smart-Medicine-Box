package com.nagata.smartmedicinebox.ui.main

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.ItemHistoryBinding
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.util.SlotHelper
import com.nagata.smartmedicinebox.util.TimeUtils

class HistoryAdapter(
    private val onPhotoClick: (HistoryEntry, Bitmap?) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private var items: List<HistoryEntry> = emptyList()

    fun submitList(list: List<HistoryEntry>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class HistoryViewHolder(private val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: HistoryEntry) {
            val ctx = binding.root.context
            val style = SlotHelper.getStyle(entry.slot)
            val mainColor = SlotHelper.getMainColor(ctx, entry.slot)

            binding.viewSlotBar.backgroundTintList = ColorStateList.valueOf(mainColor)
            binding.tvMedName.text = entry.medName.ifBlank { style.defaultMedName }
            binding.tvSlotInfo.text = "Sekat ${entry.slot} • ${style.colorName}"

            val isTaken = entry.status == "taken"
            if (isTaken) {
                binding.badgeStatus.setBackgroundResource(R.drawable.bg_status_taken)
                binding.ivStatus.setImageResource(R.drawable.ic_status_taken)
                binding.tvStatus.text = ctx.getString(R.string.status_taken)
                binding.tvStatus.setTextColor(ctx.getColor(R.color.status_taken_text))
            } else {
                binding.badgeStatus.setBackgroundResource(R.drawable.bg_status_missed)
                binding.ivStatus.setImageResource(R.drawable.ic_status_missed)
                binding.tvStatus.text = ctx.getString(R.string.status_missed)
                binding.tvStatus.setTextColor(ctx.getColor(R.color.status_missed_text))
            }

            binding.tvTimestamp.text = TimeUtils.formatEpochToDisplay(entry.timestamp)

            val bitmap = decodeBase64(entry.photo)
            if (bitmap != null) {
                binding.ivPhotoThumb.visibility = View.VISIBLE
                binding.ivPhotoThumb.setImageBitmap(bitmap)
                binding.ivCameraIcon.visibility = View.GONE
                binding.framePhotoBg.setBackgroundResource(R.drawable.bg_photo_thumb)
                binding.tvPhotoLabel.text = "Foto"
                binding.tvPhotoLabel.setTextColor(ctx.getColor(R.color.primary_teal))
                binding.layoutPhoto.setOnClickListener { onPhotoClick(entry, bitmap) }
            } else {
                binding.ivPhotoThumb.visibility = View.GONE
                binding.ivCameraIcon.visibility = View.VISIBLE
                binding.ivCameraIcon.setImageResource(R.drawable.ic_kamera_kosong)
                binding.framePhotoBg.setBackgroundResource(R.drawable.bg_status_missed)
                binding.tvPhotoLabel.text = "Belum"
                binding.tvPhotoLabel.setTextColor(ctx.getColor(R.color.status_missed_text))
                binding.layoutPhoto.setOnClickListener(null)
            }
        }

        private fun decodeBase64(base64Str: String): Bitmap? {
            if (base64Str.isBlank()) return null
            return try {
                val clean = base64Str.substringAfter("base64,", base64Str)
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        }
    }
}
