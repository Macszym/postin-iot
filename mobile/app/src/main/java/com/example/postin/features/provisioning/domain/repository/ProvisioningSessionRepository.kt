package com.example.postin.features.provisioning.domain.repository

import com.espressif.provisioning.ESPDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.domain.model.WifiCredentials
import kotlinx.coroutines.flow.StateFlow

interface ProvisioningSessionRepository {
    val selectedDevice: StateFlow<ProvisioningDevice?>
    val connectedEspDevice: StateFlow<ESPDevice?>
    val wifiCredentials: StateFlow<WifiCredentials?>
    val deviceMacAddress: StateFlow<String?>

    fun setSelectedDevice(device: ProvisioningDevice)
    fun setConnectedEspDevice(device: ESPDevice)
    fun setWifiCredentials(ssid: String, password: String)
    fun setDeviceMacAddress(mac: String)
    fun clear()
}
