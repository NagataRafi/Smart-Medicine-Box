package com.nagata.smartmedicinebox.model

data class Medication(
    val name: String = "",
    val type: String = "Obat Hipertensi",
    val dosage: String = "1 kali sehari",
    val time: String = "07:00",
    val stock: Int = 0,
    val alarm: Boolean = true,
    val slot: Int = 1
)
