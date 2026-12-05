package com.nagata.smartmedicinebox.ui.main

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
import com.nagata.smartmedicinebox.databinding.FragmentEditMedicationBinding
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import java.util.Locale

class EditMedicationFragment : Fragment() {
    private var _binding: FragmentEditMedicationBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MedicineViewModel by activityViewModels()

    private var selectedHour = 7
    private var selectedMinute = 0
    private var currentMed: Medication? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditMedicationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnCancel.setOnClickListener { findNavController().popBackStack() }

        viewModel.selectedMedication.observe(viewLifecycleOwner) { med ->
            if (med == null) return@observe
            currentMed = med
            binding.etName.setText(med.name)
            binding.etDosage.setText(med.dosage)
            binding.etStock.setText(med.stock.toString())

            val parts = med.time.split(":")
            selectedHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            selectedMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            binding.tvTimeSelect.text = String.format(Locale.US, "%02d.%02d", selectedHour, selectedMinute)
        }

        binding.tvTimeSelect.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText("Pilih Waktu Minum")
                .build()
            picker.addOnPositiveButtonClickListener {
                selectedHour = picker.hour
                selectedMinute = picker.minute
                binding.tvTimeSelect.text = String.format(Locale.US, "%02d.%02d", selectedHour, selectedMinute)
            }
            picker.show(parentFragmentManager, "edit_time_picker")
        }

        binding.btnOk.setOnClickListener {
            val med = currentMed ?: return@setOnClickListener
            val name = binding.etName.text.toString().trim()
            val dosage = binding.etDosage.text.toString().trim()
            val stock = binding.etStock.text.toString().toIntOrNull()

            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "Nama obat harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (dosage.isEmpty()) {
                Toast.makeText(requireContext(), "Dosis harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (stock == null || stock < 0) {
                Toast.makeText(requireContext(), "Stok harus berupa angka", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updated = med.copy(
                name = name,
                dosage = dosage,
                time = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                stock = stock
            )
            binding.btnOk.isEnabled = false
            viewModel.saveMedication(updated) { ok, err ->
                binding.btnOk.isEnabled = true
                if (ok) {
                    Toast.makeText(requireContext(), "Data obat diperbarui", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                } else {
                    Toast.makeText(requireContext(), err ?: "Gagal menyimpan", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
