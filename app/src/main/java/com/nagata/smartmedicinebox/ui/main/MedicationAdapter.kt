package com.nagata.smartmedicinebox.ui.main

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nagata.smartmedicinebox.databinding.ItemMedicationBinding
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.util.SlotHelper
import com.nagata.smartmedicinebox.util.TimeUtils

class MedicationAdapter(
    private val onItemClick: (Medication) -> Unit
) : RecyclerView.Adapter<MedicationAdapter.MedViewHolder>() {

    private var items: List<Medication> = emptyList()

    fun submitList(list: List<Medication>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedViewHolder {
        val binding = ItemMedicationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MedViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MedViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class MedViewHolder(private val binding: ItemMedicationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(med: Medication) {
            val ctx = binding.root.context
            val style = SlotHelper.getStyle(med.slot)
            val mainColor = SlotHelper.getMainColor(ctx, med.slot)
            val textColor = SlotHelper.getTextColor(ctx, med.slot)

            binding.viewSlotBar.backgroundTintList = ColorStateList.valueOf(mainColor)
            binding.tvMedName.text = med.name.ifBlank { style.defaultMedName }
            binding.tvSlotInfo.text = "Sekat ${med.slot} • ${style.colorName}"
            binding.tvSlotInfo.setTextColor(textColor)
            binding.tvMedTime.text = TimeUtils.formatDisplayTime(med.time)
            binding.tvMedStock.text = "Stok: ${med.stock}"

            binding.root.setOnClickListener { onItemClick(med) }
        }
    }
}
