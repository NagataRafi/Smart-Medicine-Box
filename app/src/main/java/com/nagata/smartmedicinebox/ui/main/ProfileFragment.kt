package com.nagata.smartmedicinebox.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.nagata.smartmedicinebox.MainActivity
import com.nagata.smartmedicinebox.databinding.FragmentProfileBinding
import com.nagata.smartmedicinebox.ui.auth.DeviceIdDialogHelper
import com.nagata.smartmedicinebox.ui.viewmodel.AuthViewModel
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import com.nagata.smartmedicinebox.util.SessionManager

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val medicineViewModel: MedicineViewModel by activityViewModels()
    private val authViewModel: AuthViewModel by activityViewModels()

    private var titleTapCount = 0
    private var lastTapMs = 0L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val session = SessionManager(requireContext())

        binding.tvUserName.text = session.getUserName().ifBlank { "Pengguna" }
        binding.tvUserEmail.text = session.getUserEmail()
        binding.tvDeviceIdPill.text = "Kotak Obat: ${session.getDeviceId().ifBlank { "-" }}"

        binding.tvDeviceIdPill.setOnClickListener {
            DeviceIdDialogHelper.show(
                context = requireContext(),
                authViewModel = authViewModel,
                currentDeviceId = session.getDeviceId(),
                cancellable = true
            ) { newId ->
                binding.tvDeviceIdPill.text = "Kotak Obat: $newId"
                medicineViewModel.resetObservation()
                medicineViewModel.startObservingIfNeeded()
                (activity as? MainActivity)?.restartMonitorService()
            }
        }

        // Hidden sample data mode: tap "Profil" title 5 times
        binding.tvProfileTitle.setOnClickListener {
            val now = System.currentTimeMillis()
            if (now - lastTapMs > 2500L) {
                titleTapCount = 0
            }
            lastTapMs = now
            titleTapCount++
            if (titleTapCount >= 5) {
                titleTapCount = 0
                Toast.makeText(requireContext(), "Mengisi data contoh...", Toast.LENGTH_SHORT).show()
                medicineViewModel.seedSampleData { _, msg ->
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.btnLogout.setOnClickListener {
            (activity as? MainActivity)?.logoutUser()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
