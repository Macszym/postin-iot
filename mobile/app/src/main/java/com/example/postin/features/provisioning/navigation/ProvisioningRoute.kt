package com.example.postin.features.provisioning.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface ProvisioningRoute {
    @Serializable
    data object Root : ProvisioningRoute, NavKey

    @Serializable
    data object Scan : ProvisioningRoute, NavKey

    @Serializable
    data object Proof : ProvisioningRoute, NavKey

    @Serializable
    data object Wifi : ProvisioningRoute, NavKey

    @Serializable
    data object Success : ProvisioningRoute, NavKey
}
