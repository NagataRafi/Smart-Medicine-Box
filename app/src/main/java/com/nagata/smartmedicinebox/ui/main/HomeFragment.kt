package com.nagata.smartmedicinebox.ui.main

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.nagata.smartmedicinebox.MainActivity
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.FragmentHomeBinding
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import com.nagata.smartmedicinebox.util.SessionManager
import com.nagata.smartmedicinebox.util.SlotHelper
import com.nagata.smartmedicinebox.util.TimeUtils

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val session = SessionManager(requireContext())
        binding.tvGreeting.text = TimeUtils.getGreeting(session.getUserName())
        binding.viewNotifDot.visibility =
            if (session.hasUnreadNotifications()) View.VISIBLE else View.GONE

        binding.btnNotifications.setOnClickListener {
            findNavController().navigate(R.id.notificationsFragment)
        }

        binding.btnViewAllMeds.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.medicationsFragment)
        }

        viewModel.startObservingIfNeeded()

        viewModel.medications.observe(viewLifecycleOwner) { meds ->
            val next = TimeUtils.getNextMedication(meds)
            if (next != null) {
                val style = SlotHelper.getStyle(next.slot)
                val mainColor = SlotHelper.getMainColor(requireContext(), next.slot)
                val bgColor = SlotHelper.getBgColor(requireContext(), next.slot)
                val textColor = SlotHelper.getTextColor(requireContext(), next.slot)

                binding.viewNextTopStrip.setBackgroundColor(mainColor)
                binding.tvNextMedName.text = next.name
                binding.badgeNextSlot.visibility = View.VISIBLE
                binding.badgeNextSlot.backgroundTintList = ColorStateList.valueOf(bgColor)
                binding.viewNextSlotDot.backgroundTintList = ColorStateList.valueOf(mainColor)
                binding.tvNextSlotLabel.text = "Sekat ${next.slot} • ${style.colorName}"
                binding.tvNextSlotLabel.setTextColor(textColor)
                binding.layoutNextTime.visibility = View.VISIBLE
                binding.tvNextTime.text = TimeUtils.formatDisplayTime(next.time)
                binding.tvNextDosage.visibility = View.VISIBLE
                binding.tvNextDosage.text = next.dosage
            } else {
                binding.viewNextTopStrip.setBackgroundColor(requireContext().getColor(R.color.primary_teal))
                binding.tvNextMedName.text = "Belum ada jadwal aktif"
                binding.badgeNextSlot.visibility = View.GONE
                binding.layoutNextTime.visibility = View.GONE
                binding.tvNextDosage.visibility = View.GONE
            }
            updateTodaySummary()
        }

        viewModel.history.observe(viewLifecycleOwner) {
            updateTodaySummary()
        }
    }

    override fun onResume() {
        super.onResume()
        val session = SessionManager(requireContext())
        binding.viewNotifDot.visibility =
            if (session.hasUnreadNotifications()) View.VISIBLE else View.GONE
    }

    private fun updateTodaySummary() {
        val meds = viewModel.medications.value.orEmpty()
        val history = viewModel.history.value.orEmpty()
        val totalScheduled = meds.count { it.alarm }
        val takenToday = history.count { it.status == "taken" && TimeUtils.isToday(it.timestamp) }

        binding.tvTodaySummary.text = "$takenToday dari $totalScheduled obat sudah diambil"
        val percent = if (totalScheduled > 0) {
            ((takenToday.toFloat() / totalScheduled) * 100).toInt().coerceIn(0, 100)
        } else 0
        binding.progressToday.progress = percent

        val allDone = totalScheduled > 0 && takenToday >= totalScheduled
        if (allDone || takenToday > 0) {
            binding.badgeTodayStatus.setBackgroundResource(R.drawable.bg_status_taken)
            binding.ivTodayStatus.setImageResource(R.drawable.ic_status_taken)
            binding.tvTodayStatus.text = getString(R.string.status_taken)
            binding.tvTodayStatus.setTextColor(requireContext().getColor(R.color.status_taken_text))
        } else {
            binding.badgeTodayStatus.setBackgroundResource(R.drawable.bg_status_missed)
            binding.ivTodayStatus.setImageResource(R.drawable.ic_status_missed)
            binding.tvTodayStatus.text = getString(R.string.status_missed)
            binding.tvTodayStatus.setTextColor(requireContext().getColor(R.color.status_missed_text))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
