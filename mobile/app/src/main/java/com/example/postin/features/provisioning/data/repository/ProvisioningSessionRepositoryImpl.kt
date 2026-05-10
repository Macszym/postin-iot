package com.example.postin.features.provisioning.data.repository

import com.espressif.provisioning.ESPDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.domain.model.WifiCredentials
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProvisioningSessionRepositoryImpl : ProvisioningSessionRepository {

    private val _selectedDevice = MutableStateFlow<ProvisioningDevice?>(null)
    override val selectedDevice: StateFlow<ProvisioningDevice?> = _selectedDevice.asStateFlow()

    private val _connectedEspDevice = MutableStateFlow<ESPDevice?>(null)
    override val connectedEspDevice: StateFlow<ESPDevice?> = _connectedEspDevice.asStateFlow()

    private val _wifiCredentials = MutableStateFlow<WifiCredentials?>(null)
    override val wifiCredentials: StateFlow<WifiCredentials?> = _wifiCredentials.asStateFlow()

    private val _deviceMacAddress = MutableStateFlow<String?>(null)
    override val deviceMacAddress: StateFlow<String?> = _deviceMacAddress.asStateFlow()

    override fun setSelectedDevice(device: ProvisioningDevice) {
        _selectedDevice.value = device
        // Use Bluetooth MAC address directly, removing colons for cleaner Firestore document ID
        _deviceMacAddress.value = device.address.replace(":", "")
    }

    override fun setConnectedEspDevice(device: ESPDevice) {
        _connectedEspDevice.value = device
    }

    override fun setWifiCredentials(ssid: String, password: String) {
        _wifiCredentials.value = WifiCredentials(ssid, password)
    }

    override fun setDeviceMacAddress(mac: String) {
        _deviceMacAddress.value = mac
    }

    override fun clear() {
        _selectedDevice.value = null
        _connectedEspDevice.value = null
        _wifiCredentials.value = null
        _deviceMacAddress.value = null
    }
}
