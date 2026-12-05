package com.nagata.smartmedicinebox.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.nagata.smartmedicinebox.MainActivity
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.FragmentRegisterBinding
import com.nagata.smartmedicinebox.ui.viewmodel.AuthState
import com.nagata.smartmedicinebox.ui.viewmodel.AuthViewModel

class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        authViewModel.resetState()

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.tvMasukLink.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }

        binding.btnDaftar.setOnClickListener {
            authViewModel.register(
                name = binding.etName.text.toString(),
                email = binding.etEmail.text.toString(),
                password = binding.etPassword.text.toString(),
                confirmPassword = binding.etConfirmPassword.text.toString()
            )
        }

        authViewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is AuthState.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnDaftar.isEnabled = false
                }
                is AuthState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnDaftar.isEnabled = true
                    authViewModel.resetState()
                    if (state.user.deviceId.isBlank()) {
                        DeviceIdDialogHelper.show(requireContext(), authViewModel, cancellable = false) {
                            (activity as? MainActivity)?.onUserAuthenticated()
                            findNavController().navigate(R.id.homeFragment)
                        }
                    } else {
                        (activity as? MainActivity)?.onUserAuthenticated()
                        findNavController().navigate(R.id.homeFragment)
                    }
                }
                is AuthState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnDaftar.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                    authViewModel.resetState()
                }
                is AuthState.Idle -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnDaftar.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
