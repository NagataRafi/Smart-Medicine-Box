package com.nagata.smartmedicinebox.ui.main

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.FragmentMedicationDetailBinding
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import com.nagata.smartmedicinebox.util.SlotHelper
import java.util.Locale

class MedicationDetailFragment : Fragment() {
    private var _binding: FragmentMedicationDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MedicineViewModel by activityViewModels()

    private var currentHour = 7
    private var currentMinute = 0
    private var currentMed: Medication? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicationDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnCancel.setOnClickListener { findNavController().popBackStack() }

        viewModel.selectedMedication.observe(viewLifecycleOwner) { med ->
            if (med == null) return@observe
            currentMed = med
            val style = SlotHelper.getStyle(med.slot)
            val mainColor = SlotHelper.getMainColor(requireContext(), med.slot)
            val textColor = SlotHelper.getTextColor(requireContext(), med.slot)

            binding.viewSlotBar.backgroundTintList = ColorStateList.valueOf(mainColor)
            binding.tvMedName.text = med.name
            binding.tvSlotInfo.text = "${med.type} • Sekat ${med.slot} (${style.colorName})"
            binding.tvSlotInfo.setTextColor(textColor)
            binding.tvDosage.text = "Dosis: ${med.dosage}"
            binding.tvStock.text = "Sisa stok: ${med.stock} tablet"

            val parts = med.time.split(":")
            currentHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            currentMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            updateTimeDisplay()

            binding.switchAlarm.isChecked = med.alarm
            binding.tvAlarmState.text = if (med.alarm) "Aktif" else "Nonaktif"
        }

        binding.switchAlarm.setOnCheckedChangeListener { _, isChecked ->
            binding.tvAlarmState.text = if (isChecked) "Aktif" else "Nonaktif"
        }

        binding.btnTimeMinus.setOnClickListener { adjustMinutes(-15) }
        binding.btnTimePlus.setOnClickListener { adjustMinutes(15) }
        binding.tvTimePicker.setOnClickListener { openTimePicker() }

        binding.btnEditDetails.setOnClickListener {
            findNavController().navigate(R.id.editMedicationFragment)
        }

        binding.btnSave.setOnClickListener {
            val med = currentMed ?: return@setOnClickListener
            val formattedTime = String.format(Locale.US, "%02d:%02d", currentHour, currentMinute)
            val updated = med.copy(
                time = formattedTime,
                alarm = binding.switchAlarm.isChecked
            )
            binding.btnSave.isEnabled = false
            viewModel.saveMedication(updated) { ok, err ->
                binding.btnSave.isEnabled = true
                if (ok) {
                    Toast.makeText(requireContext(), "Jadwal obat disimpan", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                } else {
                    Toast.makeText(requireContext(), err ?: "Gagal menyimpan", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun adjustMinutes(delta: Int) {
        var total = currentHour * 60 + currentMinute + delta
        if (total < 0) total += 1440
        if (total >= 1440) total -= 1440
        currentHour = total / 60
        currentMinute = total % 60
        updateTimeDisplay()
    }

    private fun openTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(currentHour)
            .setMinute(currentMinute)
            .setTitleText("Pilih Waktu Minum")
            .build()
        picker.addOnPositiveButtonClickListener {
            currentHour = picker.hour
            currentMinute = picker.minute
            updateTimeDisplay()
        }
        picker.show(parentFragmentManager, "time_picker")
    }

    private fun updateTimeDisplay() {
        binding.tvTimePicker.text = String.format(Locale.US, "%02d : %02d", currentHour, currentMinute)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
