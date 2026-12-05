package com.nagata.smartmedicinebox.ui.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.nagata.smartmedicinebox.data.repository.FirebaseRepository
import com.nagata.smartmedicinebox.model.User
import com.nagata.smartmedicinebox.util.NetworkUtils
import com.nagata.smartmedicinebox.util.SessionManager
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val user: User) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = FirebaseRepository.getInstance()
    private val session = SessionManager(application)

    private val _authState = MutableLiveData<AuthState>(AuthState.Idle)
    val authState: LiveData<AuthState> = _authState

    fun resetState() {
        _authState.value = AuthState.Idle
    }

    fun register(name: String, email: String, password: String, confirmPassword: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isEmpty()) {
            _authState.value = AuthState.Error("Nama lengkap harus diisi")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _authState.value = AuthState.Error("Format email tidak valid")
            return
        }
        if (password.length < 6) {
            _authState.value = AuthState.Error("Password minimal 6 karakter")
            return
        }
        if (password != confirmPassword) {
            _authState.value = AuthState.Error("Konfirmasi password tidak cocok")
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            _authState.value = AuthState.Error("Tidak ada internet")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = repo.registerUser(cleanName, cleanEmail, password)
            result.fold(
                onSuccess = { user ->
                    val key = repo.emailToKey(user.email)
                    session.saveSession(key, user.name, user.email, user.deviceId)
                    _authState.value = AuthState.Success(user)
                },
                onFailure = { err ->
                    _authState.value = AuthState.Error(err.message ?: "Gagal mendaftar")
                }
            )
        }
    }

    fun login(email: String, password: String) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _authState.value = AuthState.Error("Format email tidak valid")
            return
        }
        if (password.isEmpty()) {
            _authState.value = AuthState.Error("Password harus diisi")
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            _authState.value = AuthState.Error("Tidak ada internet")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = repo.loginUser(cleanEmail, password)
            result.fold(
                onSuccess = { user ->
                    val key = repo.emailToKey(user.email)
                    session.saveSession(key, user.name, user.email, user.deviceId)
                    _authState.value = AuthState.Success(user)
                },
                onFailure = { err ->
                    _authState.value = AuthState.Error(err.message ?: "Gagal masuk")
                }
            )
        }
    }

    fun saveDeviceId(deviceId: String, onDone: (Boolean, String?) -> Unit) {
        val cleanId = deviceId.trim().uppercase()
        if (cleanId.isEmpty()) {
            onDone(false, "Device ID harus diisi, contoh: BOX001")
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            onDone(false, "Tidak ada internet")
            return
        }
        val emailKey = session.getEmailKey()
        viewModelScope.launch {
            val res = repo.updateDeviceId(emailKey, cleanId)
            res.fold(
                onSuccess = {
                    session.saveDeviceId(cleanId)
                    onDone(true, null)
                },
                onFailure = { err ->
                    onDone(false, err.message ?: "Gagal menyimpan Device ID")
                }
            )
        }
    }
}
