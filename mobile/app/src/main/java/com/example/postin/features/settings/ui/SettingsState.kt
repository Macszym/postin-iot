package com.example.postin.features.settings.ui

data class SettingsState(
    val userEmail: String = "",
    val userName: String = "",
    val notificationsEnabled: Boolean = true,
    val isLoggingOut: Boolean = false,
)
