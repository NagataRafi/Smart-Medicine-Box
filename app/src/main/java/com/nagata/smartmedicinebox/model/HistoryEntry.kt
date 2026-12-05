package com.nagata.smartmedicinebox.model

data class HistoryEntry(
    val id: String = "",
    val medName: String = "",
    val slot: Int = 1,
    val status: String = "taken",
    val timestamp: Long = 0L,
    val photo: String = ""
)
