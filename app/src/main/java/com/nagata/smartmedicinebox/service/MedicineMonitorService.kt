package com.nagata.smartmedicinebox.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.nagata.smartmedicinebox.MainActivity
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.model.AppNotification
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.model.Medication
import com.nagata.smartmedicinebox.util.SessionManager
import com.nagata.smartmedicinebox.util.SlotHelper
import com.nagata.smartmedicinebox.util.TimeUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedicineMonitorService : Service() {

    private lateinit var session: SessionManager
    private var historyRef: DatabaseReference? = null
    private var medsRef: DatabaseReference? = null
    private var historyListener: ChildEventListener? = null
    private var medsListener: ValueEventListener? = null
    private val activeMeds = mutableListOf<Medication>()
    private var lastTriggeredMinute: String = ""
    private var initialLoadDone = false

    private val handler = Handler(Looper.getMainLooper())
    private val scheduleCheckRunnable = object : Runnable {
        override fun run() {
            checkMedicationSchedules()
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        session = SessionManager(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                FOREGROUND_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(FOREGROUND_ID, notif)
        }

        attachListeners()
        handler.removeCallbacks(scheduleCheckRunnable)
        handler.post(scheduleCheckRunnable)

        return START_STICKY
    }

    private fun attachListeners() {
        detachListeners()
        val deviceId = session.getDeviceId()
        if (deviceId.isBlank()) return

        val boxRef = FirebaseDatabase.getInstance().reference.child("boxes").child(deviceId)
        historyRef = boxRef.child("history")
        medsRef = boxRef.child("meds")
        initialLoadDone = false

        // Mark existing items as seen on initial connect, then notify on newly added items
        historyRef?.get()?.addOnSuccessListener { snapshot ->
            for (child in snapshot.children) {
                child.key?.let { session.addSeenHistoryId(it) }
            }
            initialLoadDone = true
        }?.addOnFailureListener {
            initialLoadDone = true
        }

        val cListener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val key = snapshot.key ?: return
                if (!initialLoadDone || session.getSeenHistoryIds().contains(key)) return
                session.addSeenHistoryId(key)

                val entry = snapshot.getValue(HistoryEntry::class.java) ?: return
                handleNewHistoryEntry(key, entry)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        }
        historyListener = cListener
        historyRef?.addChildEventListener(cListener)

        val mListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                activeMeds.clear()
                for (child in snapshot.children) {
                    val med = child.getValue(Medication::class.java) ?: continue
                    if (med.alarm) activeMeds.add(med)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        medsListener = mListener
        medsRef?.addValueEventListener(mListener)
    }

    private fun handleNewHistoryEntry(key: String, entry: HistoryEntry) {
        val style = SlotHelper.getStyle(entry.slot)
        val isTaken = entry.status == "taken"
        val title = if (isTaken) "Obat sudah diambil" else "Obat belum diambil"
        val medLabel = entry.medName.ifBlank { style.defaultMedName }
        val timeHour = TimeUtils.formatEpochToHour(entry.timestamp)
        val timeText = if (isTaken) "Diambil pukul $timeHour" else "Jadwal minum: pukul $timeHour"
        val body = "$medLabel • Sekat ${entry.slot} (${style.colorName}) — $timeText"

        session.addNotification(
            AppNotification(
                id = key,
                title = title,
                medName = medLabel,
                slot = entry.slot,
                status = entry.status,
                timeText = timeText,
                timestamp = entry.timestamp,
                photo = entry.photo
            )
        )
        showAlertNotification(title, body, key.hashCode())
    }

    private fun checkMedicationSchedules() {
        val nowHhMm = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        if (nowHhMm == lastTriggeredMinute) return
        lastTriggeredMinute = nowHhMm

        for (med in activeMeds) {
            if (med.time == nowHhMm) {
                val style = SlotHelper.getStyle(med.slot)
                val title = "Waktunya minum obat"
                val body = "${med.name} • Sekat ${med.slot} (${style.colorName})"
                showAlertNotification(title, body, med.slot + 5000)
            }
        }
    }

    private fun showAlertNotification(title: String, body: String, notifId: Int) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_lonceng)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notification)
    }

    private fun buildForegroundNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_lonceng)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Memantau kotak obat ${session.getDeviceId()}")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            "Pemantauan Kotak Obat",
            NotificationManager.IMPORTANCE_LOW
        )
        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Pengingat & Status Obat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi saat obat diambil atau belum diambil"
        }
        nm.createNotificationChannel(monitorChannel)
        nm.createNotificationChannel(alertChannel)
    }

    private fun detachListeners() {
        historyListener?.let { historyRef?.removeEventListener(it) }
        medsListener?.let { medsRef?.removeEventListener(it) }
        historyListener = null
        medsListener = null
    }

    override fun onDestroy() {
        handler.removeCallbacks(scheduleCheckRunnable)
        detachListeners()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_MONITOR = "smart_box_monitor"
        const val CHANNEL_ALERTS = "smart_box_alerts"
        const val FOREGROUND_ID = 1001
        const val ACTION_STOP = "com.nagata.smartmedicinebox.STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, MedicineMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MedicineMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
