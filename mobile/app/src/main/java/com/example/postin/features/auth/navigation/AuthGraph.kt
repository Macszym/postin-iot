package com.example.postin.features.auth.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

fun EntryProviderScope<NavKey>.authGraph(
    onAuthSuccess: () -> Unit,
) {
    entry<AuthRoute.Root> {
        AuthNavigation(
            onAuthSuccess = onAuthSuccess,
        )
    }
}