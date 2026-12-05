package com.nagata.smartmedicinebox.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.nagata.smartmedicinebox.MainActivity
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.FragmentSplashBinding
import com.nagata.smartmedicinebox.ui.viewmodel.AuthViewModel
import com.nagata.smartmedicinebox.util.SessionManager

class SplashFragment : Fragment() {
    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val session = SessionManager(requireContext())
        if (session.isLoggedIn()) {
            if (session.getDeviceId().isBlank()) {
                DeviceIdDialogHelper.show(requireContext(), authViewModel, cancellable = false) {
                    (activity as? MainActivity)?.onUserAuthenticated()
                    findNavController().navigate(R.id.homeFragment)
                }
            } else {
                (activity as? MainActivity)?.onUserAuthenticated()
                findNavController().navigate(R.id.homeFragment)
                return
            }
        }

        binding.btnMulai.setOnClickListener {
            findNavController().navigate(R.id.registerFragment)
        }
        binding.tvMasukLink.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
