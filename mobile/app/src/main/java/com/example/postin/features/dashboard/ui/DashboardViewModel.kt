package com.example.postin.features.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.core.common.Result
import com.example.postin.core.common.UiText
import com.example.postin.core.domain.repository.MailboxRepository
import com.example.postin.core.model.common.CommonError
import com.example.postin.core.model.common.Mailbox
import com.example.postin.features.dashboard.ui.mapper.toSummaryUiModel
import com.example.postin.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val mailboxRepository: MailboxRepository,
) : ViewModel() {

    private val _dashboardState = MutableStateFlow(DashboardState())
    val dashboardState = _dashboardState.asStateFlow()

    private val _uiEvents = Channel<DashboardScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    private var mailboxesCache: MutableMap<String, Mailbox> = mutableMapOf()

    init {
        observeMailboxes()
    }

    private fun observeMailboxes() {
        _dashboardState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            mailboxRepository.observeUserMailboxes()
                .catch { e ->
                    _dashboardState.update { state ->
                        state.copy(isLoading = false, isError = true)
                    }
                }
                .collect { mailboxes ->
                    mailboxesCache = mailboxes.associateBy { it.id }.toMutableMap()
                    _dashboardState.update { state ->
                        state.copy(
                            mailboxes = mailboxes.map { it.toSummaryUiModel() },
                            isLoading = false,
                            isError = false,
                        )
                    }
                }
        }
    }

    fun onDashboardScreenAction(action: DashboardScreenAction) {
        when (action) {
            is DashboardScreenAction.RefreshMailboxes -> Unit
            is DashboardScreenAction.MailboxClicked -> onMailboxClicked(action.mailboxId)
            is DashboardScreenAction.PairNewDeviceClicked -> {
                _dashboardState.update { it.copy(isFabMenuExpanded = false) }
            }
            is DashboardScreenAction.OpenSettingsClicked -> Unit
            is DashboardScreenAction.ToggleFabMenu -> {
                _dashboardState.update { it.copy(isFabMenuExpanded = !it.isFabMenuExpanded) }
            }
            is DashboardScreenAction.PairByMacClicked -> {
                _dashboardState.update {
                    it.copy(
                        isFabMenuExpanded = false,
                        pairByMacState = PairByMacState(),
                    )
                }
            }
            is DashboardScreenAction.SubmitMacAddress -> submitMacAddress(action.macAddress)
            is DashboardScreenAction.DismissPairByMacDialog -> {
                _dashboardState.update { it.copy(pairByMacState = null) }
            }
        }
    }

    private fun onMailboxClicked(mailboxId: String) {
        viewModelScope.launch {
            val mailbox = mailboxesCache[mailboxId] ?: return@launch
            _uiEvents.send(DashboardScreenEffect.NavigateToMailbox(mailbox))
        }
    }

    private fun submitMacAddress(macAddress: String) {
        val normalized = macAddress.uppercase().replace(Regex("[^A-F0-9]"), "")

        if (normalized.length != 12) {
            _dashboardState.update {
                it.copy(
                    pairByMacState = it.pairByMacState?.copy(
                        macError = "MAC address must be 12 hexadecimal characters"
                    )
                )
            }
            return
        }

        if (!Regex("^[A-F0-9]{12}$").matches(normalized)) {
            _dashboardState.update {
                it.copy(
                    pairByMacState = it.pairByMacState?.copy(
                        macError = "MAC address must contain only hexadecimal characters (0-9, A-F)"
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    pairByMacState = it.pairByMacState?.copy(
                        isSubmitting = true,
                        macError = null,
                        generalError = null,
                    )
                )
            }

            when (val result = mailboxRepository.pairDeviceByMac(normalized)) {
                is Result.Success -> {
                    _dashboardState.update {
                        it.copy(
                            pairByMacState = it.pairByMacState?.copy(
                                isSubmitting = false,
                                result = result.data,
                            )
                        )
                    }
                }
                is Result.Error -> {
                    val errorMessage = when (result.error) {
                        CommonError.MailboxLimitReached -> "You can have at most 10 mailboxes. Remove a device before adding a new one."
                        else -> "Failed to pair device. Please try again."
                    }
                    _dashboardState.update {
                        it.copy(
                            pairByMacState = it.pairByMacState?.copy(
                                isSubmitting = false,
                                generalError = errorMessage,
                            )
                        )
                    }
                }
            }
        }
    }
}
