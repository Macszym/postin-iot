package com.example.postin.features.provisioning.domain.repository

import com.espressif.provisioning.ESPDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningStatus
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import kotlinx.coroutines.flow.Flow

interface ProvisioningRepository {
    fun isBluetoothEnabled(): Boolean
    fun scanDevices(): Flow<List<ProvisioningDevice>>
    suspend fun connectToDevice(device: ProvisioningDevice): Flow<ProvisioningStatus>
    suspend fun scanAvailableWifi(): Flow<List<WifiNetwork>>
    suspend fun initSession(proofOfPossession: String?): Flow<ProvisioningStatus>
    suspend fun provision(ssid: String, password: String): Flow<ProvisioningStatus>
    fun disconnectCurrentDevice()
    fun getCurrentEspDevice(): ESPDevice?
}