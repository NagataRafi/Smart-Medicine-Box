package com.nagata.smartmedicinebox.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.model.User
import com.nagata.smartmedicinebox.util.PasswordHasher
import com.nagata.smartmedicinebox.util.SampleDataGenerator
import com.nagata.smartmedicinebox.util.SlotHelper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    private val db = FirebaseDatabase.getInstance().reference

    fun emailToKey(email: String): String =
        email.trim().lowercase().replace(".", ",")

    suspend fun registerUser(name: String, email: String, password: String): Result<User> {
        return try {
            val key = emailToKey(email)
            val snapshot = db.child("users").child(key).get().await()
            if (snapshot.exists()) {
                return Result.failure(IllegalStateException("Email sudah terdaftar"))
            }
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(password, salt)
            val user = User(
                name = name.trim(),
                email = email.trim().lowercase(),
                passwordHash = hash,
                salt = salt,
                deviceId = ""
            )
            db.child("users").child(key).setValue(user).await()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginUser(email: String, password: String): Result<User> {
        return try {
            val key = emailToKey(email)
            val snapshot = db.child("users").child(key).get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("Email belum terdaftar"))
            }
            val user = snapshot.getValue(User::class.java)
                ?: return Result.failure(IllegalStateException("Data akun tidak valid"))
            val valid = PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)
            if (!valid) {
                return Result.failure(IllegalArgumentException("Password salah"))
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDeviceId(emailKey: String, deviceId: String): Result<Unit> {
        return try {
            db.child("users").child(emailKey).child("deviceId").setValue(deviceId.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeMedications(deviceId: String): Flow<List<Medication>> = callbackFlow {
        if (deviceId.isBlank()) {
            trySend(defaultMedications())
            close()
            return@callbackFlow
        }
        val ref = db.child("boxes").child(deviceId).child("meds")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<Int, Medication>()
                for (child in snapshot.children) {
                    val med = child.getValue(Medication::class.java) ?: continue
                    val slotNum = if (med.slot in 1..6) med.slot else {
                        child.key?.removePrefix("slot")?.toIntOrNull() ?: 1
                    }
                    map[slotNum] = med.copy(slot = slotNum)
                }
                val result = (1..6).map { slot ->
                    map[slot] ?: Medication(
                        name = SlotHelper.getStyle(slot).defaultMedName,
                        type = "Obat Hipertensi",
                        dosage = "1 kali sehari",
                        time = "07:00",
                        stock = 0,
                        alarm = false,
                        slot = slot
                    )
                }
                trySend(result)
            }

            override fun onCancelled(error: DatabaseError) {
                // Keep stream alive or emit defaults on error
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun saveMedication(deviceId: String, medication: Medication): Result<Unit> {
        return try {
            val slotKey = "slot${medication.slot.coerceIn(1, 6)}"
            db.child("boxes").child(deviceId).child("meds").child(slotKey)
                .setValue(medication)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeHistory(deviceId: String): Flow<List<HistoryEntry>> = callbackFlow {
        if (deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = db.child("boxes").child(deviceId).child("history")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<HistoryEntry>()
                for (child in snapshot.children) {
                    val entry = child.getValue(HistoryEntry::class.java) ?: continue
                    list.add(entry.copy(id = child.key ?: entry.id))
                }
                list.sortByDescending { it.timestamp }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun seedSampleData(deviceId: String): Result<Unit> {
        return try {
            val boxRef = db.child("boxes").child(deviceId)
            val medsMap = SampleDataGenerator.sampleMedications().associateBy { "slot${it.slot}" }
            boxRef.child("meds").setValue(medsMap).await()

            val historyRef = boxRef.child("history")
            for (entry in SampleDataGenerator.sampleHistory()) {
                val pushRef = historyRef.push()
                val key = pushRef.key ?: continue
                pushRef.setValue(entry.copy(id = key)).await()
            }

            boxRef.child("status").setValue(
                mapOf("online" to true, "lastSeen" to System.currentTimeMillis())
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun defaultMedications(): List<Medication> = (1..6).map { slot ->
        Medication(
            name = SlotHelper.getStyle(slot).defaultMedName,
            type = "Obat Hipertensi",
            dosage = "1 kali sehari",
            time = "07:00",
            stock = 0,
            alarm = false,
            slot = slot
        )
    }

    companion object {
        @Volatile
        private var instance: FirebaseRepository? = null

        fun getInstance(): FirebaseRepository =
            instance ?: synchronized(this) {
                instance ?: FirebaseRepository().also { instance = it }
            }
    }
}
