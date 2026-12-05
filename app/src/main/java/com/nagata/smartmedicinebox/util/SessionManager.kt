package com.nagata.smartmedicinebox.util

import android.content.Context
import android.content.SharedPreferences
import com.nagata.smartmedicinebox.model.AppNotification
import org.json.JSONArray
import org.json.JSONObject

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("smart_medicine_box_prefs", Context.MODE_PRIVATE)

    fun saveSession(emailKey: String, name: String, email: String, deviceId: String) {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_EMAIL_KEY, emailKey)
            .putString(KEY_NAME, name)
            .putString(KEY_EMAIL, email)
            .putString(KEY_DEVICE_ID, deviceId)
            .apply()
    }

    fun saveDeviceId(deviceId: String) {
        prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_LOGGED_IN, false)
    fun getEmailKey(): String = prefs.getString(KEY_EMAIL_KEY, "") ?: ""
    fun getUserName(): String = prefs.getString(KEY_NAME, "") ?: ""
    fun getUserEmail(): String = prefs.getString(KEY_EMAIL, "") ?: ""
    fun getDeviceId(): String = prefs.getString(KEY_DEVICE_ID, "") ?: ""

    fun clearSession() {
        prefs.edit()
            .remove(KEY_LOGGED_IN)
            .remove(KEY_EMAIL_KEY)
            .remove(KEY_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_DEVICE_ID)
            .remove(KEY_NOTIFICATIONS)
            .remove(KEY_SEEN_HISTORY_IDS)
            .apply()
    }

    fun getSeenHistoryIds(): Set<String> {
        return prefs.getStringSet(KEY_SEEN_HISTORY_IDS, emptySet()) ?: emptySet()
    }

    fun addSeenHistoryId(id: String) {
        val current = getSeenHistoryIds().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet(KEY_SEEN_HISTORY_IDS, current).apply()
    }

    fun addNotification(notification: AppNotification) {
        val list = getNotifications().toMutableList()
        if (list.any { it.id == notification.id }) return
        list.add(0, notification)
        val trimmed = list.take(50)
        val arr = JSONArray()
        for (item in trimmed) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("title", item.title)
            obj.put("medName", item.medName)
            obj.put("slot", item.slot)
            obj.put("status", item.status)
            obj.put("timeText", item.timeText)
            obj.put("timestamp", item.timestamp)
            obj.put("photo", item.photo)
            arr.put(obj)
        }
        prefs.edit()
            .putString(KEY_NOTIFICATIONS, arr.toString())
            .putBoolean(KEY_HAS_UNREAD_NOTIF, true)
            .apply()
    }

    fun getNotifications(): List<AppNotification> {
        val raw = prefs.getString(KEY_NOTIFICATIONS, null) ?: return emptyList()
        val result = mutableListOf<AppNotification>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    AppNotification(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        medName = obj.optString("medName"),
                        slot = obj.optInt("slot", 1),
                        status = obj.optString("status", "taken"),
                        timeText = obj.optString("timeText"),
                        timestamp = obj.optLong("timestamp", 0L),
                        photo = obj.optString("photo", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun hasUnreadNotifications(): Boolean = prefs.getBoolean(KEY_HAS_UNREAD_NOTIF, false)

    fun markNotificationsRead() {
        prefs.edit().putBoolean(KEY_HAS_UNREAD_NOTIF, false).apply()
    }

    companion object {
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_EMAIL_KEY = "email_key"
        private const val KEY_NAME = "user_name"
        private const val KEY_EMAIL = "user_email"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_NOTIFICATIONS = "notifications_json"
        private const val KEY_SEEN_HISTORY_IDS = "seen_history_ids"
        private const val KEY_HAS_UNREAD_NOTIF = "has_unread_notif"
    }
}
