package com.nagata.smartmedicinebox.ui.auth

import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.ui.viewmodel.AuthViewModel

object DeviceIdDialogHelper {
    fun show(
        context: Context,
        authViewModel: AuthViewModel,
        currentDeviceId: String = "",
        cancellable: Boolean = false,
        onSaved: (String) -> Unit
    ) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 36, 56, 16)
        }

        val info = TextView(context).apply {
            text = "Masukkan kode kotak obat Anda (contoh: BOX001):"
            textSize = 18f
            setTextColor(context.getColor(R.color.text_primary))
        }
        container.addView(info)

        val input = EditText(context).apply {
            hint = "BOX001"
            setText(currentDeviceId)
            textSize = 20f
            setTextColor(context.getColor(R.color.text_primary))
            setBackgroundResource(R.drawable.bg_input_field)
            setPadding(32, 28, 32, 28)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 28
            }
            layoutParams = lp
        }
        container.addView(input)

        val dialog = AlertDialog.Builder(context)
            .setTitle("ID Kotak Obat")
            .setView(container)
            .setCancelable(cancellable)
            .setPositiveButton("Simpan", null)
            .apply {
                if (cancellable) {
                    setNegativeButton("Batal", null)
                }
            }
            .create()

        dialog.setOnShowListener {
            val btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btn.textSize = 18f
            btn.setOnClickListener {
                val id = input.text.toString().trim().uppercase()
                if (id.isEmpty()) {
                    Toast.makeText(context, "Device ID wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                btn.isEnabled = false
                authViewModel.saveDeviceId(id) { ok, err ->
                    btn.isEnabled = true
                    if (ok) {
                        dialog.dismiss()
                        onSaved(id)
                    } else {
                        Toast.makeText(context, err ?: "Gagal menyimpan", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }
}
