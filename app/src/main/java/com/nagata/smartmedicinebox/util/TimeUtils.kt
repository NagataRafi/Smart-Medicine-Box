package com.nagata.smartmedicinebox.util

import com.nagata.smartmedicinebox.model.Medication
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeUtils {
    private val indoLocale = Locale.forLanguageTag("id-ID")
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy • HH.mm", indoLocale)
    private val hourDotFormat = SimpleDateFormat("HH.mm", indoLocale)

    fun formatDisplayTime(hhMm: String): String {
        return hhMm.replace(":", ".")
    }

    fun formatEpochToDisplay(epochMs: Long): String {
        if (epochMs <= 0L) return "-"
        return dateTimeFormat.format(Date(epochMs))
    }

    fun formatEpochToHour(epochMs: Long): String {
        if (epochMs <= 0L) return "-"
        return hourDotFormat.format(Date(epochMs))
    }

    fun getGreeting(name: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val prefix = when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
        val shortName = name.trim().ifEmpty { "Pengguna" }
        return "$prefix,\n$shortName"
    }

    fun getNextMedication(meds: List<Medication>): Medication? {
        val active = meds.filter { it.alarm && it.time.contains(":") }
        if (active.isEmpty()) return null
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return active.minByOrNull { med ->
            val parts = med.time.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val medMinutes = h * 60 + m
            if (medMinutes >= nowMinutes) medMinutes - nowMinutes else (medMinutes + 1440) - nowMinutes
        }
    }

    fun isToday(epochMs: Long): Boolean {
        if (epochMs <= 0L) return false
        val cal1 = Calendar.getInstance().apply { timeInMillis = epochMs }
        val cal2 = Calendar.getInstance()
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
