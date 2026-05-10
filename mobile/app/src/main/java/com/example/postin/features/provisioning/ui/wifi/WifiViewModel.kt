package com.example.postin.features.provisioning.ui.wifi

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.provisioning.domain.model.ProvisioningStatus
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WifiViewModel(
    private val provisioningRepository: ProvisioningRepository,
    private val sessionRepository: ProvisioningSessionRepository,
) : ViewModel() {

    private val _wifiState = MutableStateFlow(WifiState())
    val wifiState = _wifiState.asStateFlow()

    private val _uiEvents = Channel<WifiScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    private var wifiScanJob: Job? = null
    private var provisioningJob: Job? = null

    fun onAction(action: WifiScreenAction) {
        when (action) {
            WifiScreenAction.StartWifiScan -> startWifiScan()
            is WifiScreenAction.SelectWifiNetwork -> selectWifiNetwork(action.network)
            is WifiScreenAction.ConfirmProvisioning -> confirmProvisioning(action.ssid, action.password)
            WifiScreenAction.Reset -> {
                // Reset is handled by ProvisioningNavigation
            }
        }
    }

    private fun startWifiScan() {
        wifiScanJob?.cancel()
        _wifiState.update { it.copy(isScanning = true) }

        wifiScanJob = viewModelScope.launch {
            provisioningRepository.scanAvailableWifi().collect { list ->
                _wifiState.update {
                    it.copy(wifiNetworks = list, isScanning = false)
                }
            }
        }
    }

    private fun selectWifiNetwork(network: WifiNetwork) {
        _wifiState.update { it.copy(selectedWifi = network) }
    }

    private fun confirmProvisioning(ssid: String, password: String) {
        provisioningJob?.cancel()

        // Store credentials in session repository
        sessionRepository.setWifiCredentials(ssid, password)

        provisioningJob = viewModelScope.launch {
            provisioningRepository.provision(ssid, password).collect { status ->
                when (status) {
                    ProvisioningStatus.Provisioning -> {
                        _wifiState.update { it.copy(isProvisioning = true) }
                    }

                    ProvisioningStatus.WifiConfigSent -> {
                        Log.d("WifiViewModel", "wifi config sent")
                        _wifiState.update { it.copy(wifiConfigSent = true) }
                    }

                    ProvisioningStatus.WifiConfigApplied -> {
                        Log.d("WifiViewModel", "wifi config applied")
                        _wifiState.update { it.copy(wifiConfigApplied = true) }
                    }

                    ProvisioningStatus.Success -> {
                        Log.d("WifiViewModel", "provisioning success")
                        _uiEvents.send(WifiScreenEffect.ProvisioningSuccess)
                    }

                    is ProvisioningStatus.Failed -> {
                        Log.d("WifiViewModel", "provisioning failed")
                        _wifiState.update {
                            it.copy(
                                isProvisioning = false,
                                wifiConfigSent = false,
                                wifiConfigApplied = false
                            )
                        }
                        _uiEvents.send(
                            WifiScreenEffect.ShowSnackbar(
                                UiText.StringResource(R.string.provisioning_failed)
                            )
                        )
                    }

                    else -> Unit
                }
            }
        }
    }
}
