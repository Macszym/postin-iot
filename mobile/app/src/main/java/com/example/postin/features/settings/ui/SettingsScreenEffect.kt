package com.example.postin.features.settings.ui

sealed interface SettingsScreenEffect {

    data object LogoutSuccess : SettingsScreenEffect

}
