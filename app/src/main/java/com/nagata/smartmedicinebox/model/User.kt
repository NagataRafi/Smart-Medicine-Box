package com.nagata.smartmedicinebox.model

data class User(
    val name: String = "",
    val email: String = "",
    val passwordHash: String = "",
    val salt: String = "",
    val deviceId: String = ""
)
