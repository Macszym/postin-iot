package com.example.postin.features.settings.ui

sealed interface SettingsScreenAction {

    data object Dismiss : SettingsScreenAction

    data object ToggleNotifications : SettingsScreenAction

    data object Logout : SettingsScreenAction

}
