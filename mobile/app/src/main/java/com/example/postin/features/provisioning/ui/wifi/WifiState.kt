package com.example.postin.features.provisioning.ui.wifi

import com.example.postin.features.provisioning.domain.model.WifiNetwork

data class WifiState(
    val wifiNetworks: List<WifiNetwork> = emptyList(),
    val isScanning: Boolean = false,
    val selectedWifi: WifiNetwork? = null,
    val isProvisioning: Boolean = false,
    val wifiConfigSent: Boolean = false,
    val wifiConfigApplied: Boolean = false,
)
