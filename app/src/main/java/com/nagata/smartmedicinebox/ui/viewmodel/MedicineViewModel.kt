package com.nagata.smartmedicinebox.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.nagata.smartmedicinebox.data.repository.FirebaseRepository
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.util.NetworkUtils
import com.nagata.smartmedicinebox.util.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MedicineViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = FirebaseRepository.getInstance()
    private val session = SessionManager(application)

    private val _medications = MutableLiveData<List<Medication>>(emptyList())
    val medications: LiveData<List<Medication>> = _medications

    private val _history = MutableLiveData<List<HistoryEntry>>(emptyList())
    val history: LiveData<List<HistoryEntry>> = _history

    private val _selectedMedication = MutableLiveData<Medication?>()
    val selectedMedication: LiveData<Medication?> = _selectedMedication

    private val _statusMessage = MutableLiveData<String?>()
    val statusMessage: LiveData<String?> = _statusMessage

    private var medsJob: Job? = null
    private var historyJob: Job? = null
    private var observingDeviceId: String? = null

    fun startObservingIfNeeded() {
        val deviceId = session.getDeviceId()
        if (deviceId.isBlank() || deviceId == observingDeviceId) return
        observingDeviceId = deviceId

        medsJob?.cancel()
        medsJob = viewModelScope.launch {
            repo.observeMedications(deviceId).collect { list ->
                _medications.value = list
                val current = _selectedMedication.value
                if (current != null) {
                    _selectedMedication.value = list.find { it.slot == current.slot } ?: current
                }
            }
        }

        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repo.observeHistory(deviceId).collect { list ->
                _history.value = list
            }
        }
    }

    fun resetObservation() {
        medsJob?.cancel()
        historyJob?.cancel()
        observingDeviceId = null
        _medications.value = emptyList()
        _history.value = emptyList()
        _selectedMedication.value = null
    }

    fun selectMedication(medication: Medication) {
        _selectedMedication.value = medication
    }

    fun saveMedication(medication: Medication, onResult: (Boolean, String?) -> Unit) {
        val deviceId = session.getDeviceId()
        if (deviceId.isBlank()) {
            onResult(false, "Device ID belum diatur")
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            onResult(false, "Tidak ada internet")
            return
        }
        viewModelScope.launch {
            val res = repo.saveMedication(deviceId, medication)
            res.fold(
                onSuccess = {
                    _selectedMedication.value = medication
                    onResult(true, null)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Gagal menyimpan jadwal")
                }
            )
        }
    }

    fun seedSampleData(onResult: (Boolean, String) -> Unit) {
        val deviceId = session.getDeviceId()
        if (deviceId.isBlank()) {
            onResult(false, "Device ID belum diatur")
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            onResult(false, "Tidak ada internet")
            return
        }
        viewModelScope.launch {
            val res = repo.seedSampleData(deviceId)
            res.fold(
                onSuccess = { onResult(true, "Data contoh berhasil diisi ke database") },
                onFailure = { err -> onResult(false, err.message ?: "Gagal mengisi data contoh") }
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
