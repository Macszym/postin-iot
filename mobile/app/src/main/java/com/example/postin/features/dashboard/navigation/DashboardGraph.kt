package com.example.postin.features.dashboard.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.postin.core.model.common.Mailbox
import com.example.postin.features.dashboard.ui.DashboardRoot

fun EntryProviderScope<NavKey>.dashboardGraph(
    navigateToMailbox: (Mailbox) -> Unit,
    navigateToPairing: () -> Unit,
    openSettings: () -> Unit,
) {
    entry<DashboardRoute> {
        DashboardRoot(
            navigateToMailbox = navigateToMailbox,
            navigateToPairing = navigateToPairing,
            openSettings = openSettings,
        )
    }
}