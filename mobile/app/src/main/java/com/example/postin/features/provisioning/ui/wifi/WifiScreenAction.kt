package com.example.postin.features.provisioning.ui.wifi

import com.example.postin.features.provisioning.domain.model.WifiNetwork

sealed interface WifiScreenAction {
    data object StartWifiScan : WifiScreenAction
    data class SelectWifiNetwork(val network: WifiNetwork) : WifiScreenAction
    data class ConfirmProvisioning(val ssid: String, val password: String) : WifiScreenAction
    data object Reset : WifiScreenAction
}
