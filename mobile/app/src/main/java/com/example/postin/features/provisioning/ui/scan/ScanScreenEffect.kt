package com.example.postin.features.provisioning.ui.scan

import com.example.postin.core.common.UiText

sealed interface ScanScreenEffect {
    data class ShowSnackbar(val message: UiText) : ScanScreenEffect
    data object AskForEnablingBluetooth : ScanScreenEffect
    data object DeviceConnected : ScanScreenEffect
}
