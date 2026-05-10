package com.example.postin.features.provisioning.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

fun EntryProviderScope<NavKey>.provisioningGraph(
    onProvisioningComplete: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    entry<ProvisioningRoute.Root> {
        ProvisioningNavigation(
            onProvisioningComplete = onProvisioningComplete,
            onNavigateBack = onNavigateBack,
        )
    }
}
