package com.example.postin.features.provisioning.data.repository

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import com.espressif.provisioning.DeviceConnectionEvent
import com.espressif.provisioning.ESPConstants
import com.espressif.provisioning.ESPDevice
import com.espressif.provisioning.ESPProvisionManager
import com.espressif.provisioning.WiFiAccessPoint
import com.espressif.provisioning.listeners.BleScanListener
import com.espressif.provisioning.listeners.ProvisionListener
import com.espressif.provisioning.listeners.ResponseListener
import com.espressif.provisioning.listeners.WiFiScanListener
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningStatus
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class ProvisioningRepositoryImpl(
    private val context: Context,
    private val bluetoothAdapter: BluetoothAdapter,
): ProvisioningRepository {

    private val manager = ESPProvisionManager.getInstance(context)
    private var currentDevice: ESPDevice? = null
    private val scannedDevices = mutableMapOf<String, BluetoothDevice>()

    override fun isBluetoothEnabled(): Boolean = bluetoothAdapter.isEnabled

    @SuppressLint("MissingPermission")
    override fun scanDevices(): Flow<List<ProvisioningDevice>> = callbackFlow {
        val devices = mutableListOf<ProvisioningDevice>()

        manager.searchBleEspDevices(object : BleScanListener {
            override fun scanStartFailed() {
                close(IllegalStateException("BLE scan failed to start"))
            }

            override fun onPeripheralFound(device: BluetoothDevice?, scanResult: ScanResult?) {
                if (device != null && devices.none { it.address == device.address }) {
                    val uuid = scanResult
                        ?.scanRecord
                        ?.serviceUuids
                        ?.firstOrNull()
                        ?.toString()

                    val newDevice = ProvisioningDevice(
                        name = device.name ?: "Unknown",
                        address = device.address,
                        uuid = uuid
                    )
                    scannedDevices[device.address] = device
                    devices.add(newDevice)
                    trySend(devices.toList())
                }
            }

            override fun scanCompleted() {
                trySend(devices.toList())
                close()
            }

            override fun onFailure(e: Exception?) {
                close(e)
            }
        })

        awaitClose {
            manager.stopBleScan()
        }
    }

    override suspend fun connectToDevice(device: ProvisioningDevice): Flow<ProvisioningStatus> = callbackFlow {
        val bluetoothDevice = scannedDevices[device.address]
            ?: run {
                close(IllegalStateException("Device not found in cache"))
                return@callbackFlow
            }

        val espDevice = manager.createESPDevice(
            ESPConstants.TransportType.TRANSPORT_BLE,
            ESPConstants.SecurityType.SECURITY_1
        )
        currentDevice = espDevice

        val listener = object {
            @Subscribe(threadMode = ThreadMode.MAIN)
            fun onEvent(event: DeviceConnectionEvent) {
                when (event.eventType) {
                    ESPConstants.EVENT_DEVICE_CONNECTED -> {
                        trySend(ProvisioningStatus.Connected)
                    }
                    ESPConstants.EVENT_DEVICE_CONNECTION_FAILED -> {
                        trySend(ProvisioningStatus.Failed)
                        close()
                    }
                    ESPConstants.EVENT_DEVICE_DISCONNECTED -> {
                        trySend(ProvisioningStatus.Disconnected)
                        close()
                    }
                }
            }
        }

        EventBus.getDefault().register(listener)

        espDevice.connectBLEDevice(
            bluetoothDevice,
            device.uuid
        )

        awaitClose {
            EventBus.getDefault().unregister(listener)
        }
    }

    override suspend fun scanAvailableWifi(): Flow<List<WifiNetwork>> = callbackFlow {
        val espDevice = manager.espDevice
        if (espDevice == null) {
            close(IllegalStateException("ESPDevice not connected"))
            return@callbackFlow
        }

        espDevice.scanNetworks(object : WiFiScanListener {
            override fun onWifiListReceived(wifiList: ArrayList<WiFiAccessPoint>) {
                val mapped = wifiList.map {
                    WifiNetwork(
                        ssid = it.wifiName ?: "Unknown",
                        rssi = it.rssi,
                        security = it.security
                    )
                }
                trySend(mapped)
                close()
            }

            override fun onWiFiScanFailed(e: Exception) {
                trySend(emptyList())
                close(e)
            }
        })

        awaitClose {}
    }


    override suspend fun initSession(proofOfPossession: String?): Flow<ProvisioningStatus> = callbackFlow {
        val device = manager.espDevice
        if (device == null) {
            trySend(ProvisioningStatus.Failed)
            close()
            return@callbackFlow
        }

        trySend(ProvisioningStatus.InitializingSession)

        device.proofOfPossession = proofOfPossession

        device.initSession(object : ResponseListener {
            override fun onSuccess(returnData: ByteArray?) {
                trySend(ProvisioningStatus.SessionEstablished)
                close()
            }

            override fun onFailure(e: Exception) {
                trySend(ProvisioningStatus.Failed)
                close()
            }
        })

        awaitClose { /* nic do cleanupu */ }
    }

    override suspend fun provision(ssid: String, password: String): Flow<ProvisioningStatus> = callbackFlow {
        val device = manager.espDevice
        if (device == null) {
            close(IllegalStateException("ESPDevice not connected"))
            return@callbackFlow
        }

        trySend(ProvisioningStatus.Provisioning)

        val listener = object : ProvisionListener {
            override fun createSessionFailed(e: Exception) {
                trySend(ProvisioningStatus.Failed)
                close(e)
            }

            override fun wifiConfigSent() {
                trySend(ProvisioningStatus.WifiConfigSent)
            }

            override fun wifiConfigFailed(e: Exception) {
                trySend(ProvisioningStatus.Failed)
            }

            override fun wifiConfigApplied() {
                trySend(ProvisioningStatus.WifiConfigApplied)
            }

            override fun wifiConfigApplyFailed(e: Exception) {
                trySend(ProvisioningStatus.Failed)
            }

            override fun provisioningFailedFromDevice(reason: ESPConstants.ProvisionFailureReason) {
                trySend(ProvisioningStatus.Failed)
            }

            override fun deviceProvisioningSuccess() {
                trySend(ProvisioningStatus.Success)
                close()
            }

            override fun onProvisioningFailed(e: Exception) {
                trySend(ProvisioningStatus.Failed)
                close()
            }
        }

        device.provision(ssid, password, listener)

        awaitClose { /* nic do cleanupu */ }
    }

    override fun disconnectCurrentDevice() {
        currentDevice?.disconnectDevice().also {
            currentDevice = null
        }
    }

    override fun getCurrentEspDevice(): ESPDevice? = currentDevice

}