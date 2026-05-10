package com.example.postin.features.provisioning.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.domain.model.ProvisioningStatus
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class ScanViewModel(
    private val provisioningRepository: ProvisioningRepository,
    private val sessionRepository: ProvisioningSessionRepository,
) : ViewModel() {

    private val _scanState = MutableStateFlow(ScanState())
    val scanState = _scanState.asStateFlow()

    private val _uiEvents = Channel<ScanScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    private var scanJob: Job? = null

    fun onAction(action: ScanScreenAction) {
        when (action) {
            ScanScreenAction.StartScanning -> startScanning()
            ScanScreenAction.StopScanning -> stopScanning()
            is ScanScreenAction.ConnectToDevice -> connectToDevice(action.device)
            ScanScreenAction.PermissionsDenied -> {
                _uiEvents.trySend(
                    ScanScreenEffect.ShowSnackbar(
                        UiText.StringResource(R.string.ble_permissions_denied)
                    )
                )
            }
            ScanScreenAction.BluetoothDisabled -> {
                _uiEvents.trySend(
                    ScanScreenEffect.ShowSnackbar(
                        UiText.StringResource(R.string.bluetooth_disabled)
                    )
                )
            }
        }
    }

    private fun startScanning() {
        if (!provisioningRepository.isBluetoothEnabled()) {
            _uiEvents.trySend(ScanScreenEffect.AskForEnablingBluetooth)
            return
        }

        _scanState.update { it.copy(isScanning = true, devices = emptyList()) }
        scanJob?.cancel()

        scanJob = viewModelScope.launch {
            withTimeoutOrNull(SCAN_TIMEOUT) {
                provisioningRepository.scanDevices().collect { devices ->
                    _scanState.update { it.copy(devices = devices) }
                }
            }
            _scanState.update { it.copy(isScanning = false) }
        }
    }

    private fun stopScanning() {
        scanJob?.cancel()
        _scanState.update { it.copy(isScanning = false) }
    }

    private fun connectToDevice(device: ProvisioningDevice) {
        stopScanning()

        _scanState.update { it.copy(connectingDevice = device) }
        sessionRepository.setSelectedDevice(device)

        viewModelScope.launch {
            val state = withTimeoutOrNull(CONNECT_TIMEOUT) {
                provisioningRepository
                    .connectToDevice(device)
                    .first { it is ProvisioningStatus.Connected || it is ProvisioningStatus.Failed }
            }

            when (state) {
                is ProvisioningStatus.Connected -> {
                    val espDevice = provisioningRepository.getCurrentEspDevice()
                    if (espDevice != null) {
                        sessionRepository.setConnectedEspDevice(espDevice)
                    }
                    _uiEvents.send(ScanScreenEffect.DeviceConnected)
                }
                else -> {
                    handleConnectionFailure()
                }
            }
        }
    }

    private fun handleConnectionFailure() {
        _uiEvents.trySend(
            ScanScreenEffect.ShowSnackbar(UiText.StringResource(R.string.device_connection_failed))
        )
        _scanState.update { it.copy(connectingDevice = null) }
    }

    companion object {
        private const val SCAN_TIMEOUT = 5_000L
        private const val CONNECT_TIMEOUT = 5_000L
    }
}
