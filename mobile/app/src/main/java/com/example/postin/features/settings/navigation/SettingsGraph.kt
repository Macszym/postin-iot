package com.example.postin.features.settings.navigation

import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.example.postin.features.settings.ui.SettingsDialog

fun EntryProviderScope<NavKey>.settingsGraph(
    navigateBack: () -> Unit,
    onLogout: () -> Unit,
) {
    entry<SettingsRoute>(
        metadata = DialogSceneStrategy.dialog(
            DialogProperties(windowTitle = "Settings")
        )
    ) {
        SettingsDialog(
            navigateBack = navigateBack,
            onLogout = onLogout,
        )
    }
}
