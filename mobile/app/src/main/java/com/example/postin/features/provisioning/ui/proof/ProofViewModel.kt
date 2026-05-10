package com.example.postin.features.provisioning.ui.proof

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.provisioning.domain.model.ProvisioningStatus
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class ProofViewModel(
    private val provisioningRepository: ProvisioningRepository,
    private val sessionRepository: ProvisioningSessionRepository,
) : ViewModel() {

    private val _proofState = MutableStateFlow(ProofState())
    val proofState = _proofState.asStateFlow()

    private val _uiEvents = Channel<ProofScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    fun onAction(action: ProofScreenAction) {
        when (action) {
            is ProofScreenAction.SubmitProof -> submitProof(action.proof)
            ProofScreenAction.Reset -> {
                // Reset is handled by ProvisioningNavigation
            }
        }
    }

    private fun submitProof(pop: String?) {
        val device = sessionRepository.selectedDevice.value
        if (device == null) {
            _uiEvents.trySend(
                ProofScreenEffect.ShowSnackbar(
                    UiText.StringResource(R.string.no_device_selected)
                )
            )
            return
        }

        viewModelScope.launch {
            var failureHandled = false

            val result = withTimeoutOrNull(SESSION_TIMEOUT) {
                provisioningRepository.initSession(proofOfPossession = pop)
                    .collect { status ->
                        when (status) {
                            ProvisioningStatus.InitializingSession -> {
                                Log.d("ProofViewModel", "initializing session")
                                _proofState.update { it.copy(isSubmitting = true) }
                            }

                            ProvisioningStatus.SessionEstablished -> {
                                Log.d("ProofViewModel", "session established")
                                _proofState.update { it.copy(isSubmitting = false) }
                                _uiEvents.send(ProofScreenEffect.SessionEstablished)
                            }

                            is ProvisioningStatus.Failed -> {
                                Log.d("ProofViewModel", "failed (from ESP)")
                                failureHandled = true
                                _uiEvents.send(
                                    ProofScreenEffect.ShowSnackbar(
                                        UiText.StringResource(R.string.failed_to_establish_session)
                                    )
                                )
                                _proofState.update { it.copy(isSubmitting = false) }
                            }

                            else -> Unit
                        }
                    }
                true
            }

            // Timeout - but only if failure was not already handled
            if (result == null && !failureHandled) {
                Log.d("ProofViewModel", "failed (timeout)")
                _uiEvents.send(
                    ProofScreenEffect.ShowSnackbar(
                        UiText.StringResource(R.string.failed_to_establish_session)
                    )
                )
                _proofState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    companion object {
        private const val SESSION_TIMEOUT = 5_000L
    }
}
