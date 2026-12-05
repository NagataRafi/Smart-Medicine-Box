package com.nagata.smartmedicinebox.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Base64
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.model.Medication
import java.io.ByteArrayOutputStream

object SampleDataGenerator {

    fun sampleMedications(): List<Medication> = listOf(
        Medication("Amlodipine", "Obat Hipertensi", "1 kali sehari", "07:00", 10, true, 1),
        Medication("Captopril", "Obat Hipertensi", "2 kali sehari", "12:00", 14, true, 2),
        Medication("Lisinopril", "Obat Hipertensi", "1 kali sehari", "18:00", 8, true, 3),
        Medication("Valsartan", "Obat Hipertensi", "1 kali sehari", "20:00", 12, false, 4),
        Medication("Bisoprolol", "Obat Hipertensi", "1 kali sehari", "07:00", 15, false, 5),
        Medication("Hydrochlorothiazide", "Obat Hipertensi", "1 kali sehari", "08:00", 6, false, 6)
    )

    fun sampleHistory(): List<HistoryEntry> {
        val now = System.currentTimeMillis()
        val hour = 3600_000L
        return listOf(
            HistoryEntry("", "Amlodipine", 1, "taken", now - 1 * hour, createSamplePhotoBase64("Amlodipine", "#D32F2F")),
            HistoryEntry("", "Captopril", 2, "taken", now - 3 * hour, createSamplePhotoBase64("Captopril", "#1565C0")),
            HistoryEntry("", "Lisinopril", 3, "missed", now - 5 * hour, ""),
            HistoryEntry("", "Valsartan", 4, "taken", now - 20 * hour, createSamplePhotoBase64("Valsartan", "#6A1B9A")),
            HistoryEntry("", "Bisoprolol", 5, "taken", now - 26 * hour, createSamplePhotoBase64("Bisoprolol", "#1B7F46"))
        )
    }

    private fun createSamplePhotoBase64(label: String, colorHex: String): String {
        val bmp = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#E6F7F5"))

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(20f, 20f, 220f, 160f, 20f, 20f, boxPaint)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(colorHex)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(120f, 75f, 28f, pillPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D2B2A")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(label, 120f, 132f, textPaint)

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 75, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
