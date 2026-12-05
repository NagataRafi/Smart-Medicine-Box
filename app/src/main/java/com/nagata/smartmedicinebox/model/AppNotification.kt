package com.nagata.smartmedicinebox.model

data class AppNotification(
    val id: String,
    val title: String,
    val medName: String,
    val slot: Int,
    val status: String,
    val timeText: String,
    val timestamp: Long,
    val photo: String = ""
)
