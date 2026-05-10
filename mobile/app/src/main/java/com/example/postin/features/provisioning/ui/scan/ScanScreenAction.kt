package com.example.postin.features.provisioning.ui.scan

import com.example.postin.features.provisioning.domain.model.ProvisioningDevice

sealed interface ScanScreenAction {
    data object StartScanning : ScanScreenAction
    data object StopScanning : ScanScreenAction
    data class ConnectToDevice(val device: ProvisioningDevice) : ScanScreenAction
    data object PermissionsDenied : ScanScreenAction
    data object BluetoothDisabled : ScanScreenAction
}
