package com.example.postin.features.mailbox.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.R
import com.example.postin.core.common.Result
import com.example.postin.core.common.UiText
import com.example.postin.core.domain.repository.MailboxRepository
import com.example.postin.core.model.common.Mailbox
import com.example.postin.features.mailbox.ui.mapper.toDetailsUiModel
import com.example.postin.features.mailbox.ui.mapper.toHistoryUiModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MailboxViewModel(
    private val mailboxId: String,
    initialMailbox: Mailbox,
    private val mailboxRepository: MailboxRepository,
) : ViewModel() {

    private val _mailboxState = MutableStateFlow(
        MailboxState(mailbox = initialMailbox.toDetailsUiModel())
    )
    val mailboxState = _mailboxState.asStateFlow()

    private val _uiEvents = Channel<MailboxScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    init {
        observeMailbox()
        observeHistory()
    }

    fun onMailboxScreenAction(action: MailboxScreenAction) {
        when (action) {
            is MailboxScreenAction.NavigateBack -> Unit
            is MailboxScreenAction.Refresh -> Unit // Firestore handles real-time updates
            is MailboxScreenAction.RetryLoadHistory -> retryLoadHistory()
            is MailboxScreenAction.OpenSettingsClicked -> Unit

            // Edit name
            is MailboxScreenAction.EditNameClicked -> {
                _mailboxState.update { state ->
                    state.copy(
                        editNameDialogState = EditNameDialogState(
                            currentName = state.mailbox.mailboxName
                        )
                    )
                }
            }
            is MailboxScreenAction.SaveName -> saveName(action.newName)
            is MailboxScreenAction.DismissEditNameDialog -> {
                _mailboxState.update { it.copy(editNameDialogState = null) }
            }

            // Edit interval
            is MailboxScreenAction.EditIntervalClicked -> {
                _mailboxState.update { state ->
                    state.copy(
                        editIntervalDialogState = EditIntervalDialogState(
                            currentIntervalSeconds = state.mailbox.intervalSeconds
                        )
                    )
                }
            }
            is MailboxScreenAction.SaveInterval -> saveInterval(action.newIntervalSeconds)
            is MailboxScreenAction.DismissEditIntervalDialog -> {
                _mailboxState.update { it.copy(editIntervalDialogState = null) }
            }

            // Toggle LED
            is MailboxScreenAction.ToggleLed -> toggleLed()
        }
    }

    private fun saveName(newName: String) {
        if (newName.isBlank()) return

        viewModelScope.launch {
            _mailboxState.update { it.copy(isSaving = true) }

            when (mailboxRepository.updateMailboxName(mailboxId, newName.trim())) {
                is Result.Success -> {
                    _mailboxState.update {
                        it.copy(isSaving = false, editNameDialogState = null)
                    }
                }
                is Result.Error -> {
                    _mailboxState.update { it.copy(isSaving = false) }
                    _uiEvents.send(
                        MailboxScreenEffect.ShowSnackbar(
                            UiText.StringResource(R.string.error_update_failed)
                        )
                    )
                }
            }
        }
    }

    private fun saveInterval(newIntervalSeconds: Int) {
        if (newIntervalSeconds <= 0) return

        viewModelScope.launch {
            _mailboxState.update { it.copy(isSaving = true) }

            when (mailboxRepository.updateMailboxConfig(mailboxId, interval = newIntervalSeconds, led = null)) {
                is Result.Success -> {
                    _mailboxState.update {
                        it.copy(isSaving = false, editIntervalDialogState = null)
                    }
                }
                is Result.Error -> {
                    _mailboxState.update { it.copy(isSaving = false) }
                    _uiEvents.send(
                        MailboxScreenEffect.ShowSnackbar(
                            UiText.StringResource(R.string.error_update_failed)
                        )
                    )
                }
            }
        }
    }

    private fun toggleLed() {
        val currentLed = _mailboxState.value.mailbox.ledEnabled

        viewModelScope.launch {
            when (mailboxRepository.updateMailboxConfig(mailboxId, interval = null, led = !currentLed)) {
                is Result.Success -> {
                    // Real-time listener will update the UI
                }
                is Result.Error -> {
                    _uiEvents.send(
                        MailboxScreenEffect.ShowSnackbar(
                            UiText.StringResource(R.string.error_update_failed)
                        )
                    )
                }
            }
        }
    }

    private fun observeMailbox() {
        viewModelScope.launch {
            mailboxRepository.observeMailbox(mailboxId)
                .catch { /* Handle error if needed */ }
                .collect { mailbox ->
                    if (mailbox != null) {
                        _mailboxState.update { state ->
                            state.copy(mailbox = mailbox.toDetailsUiModel())
                        }
                    }
                }
        }
    }

    private fun observeHistory() {
        _mailboxState.update { it.copy(isHistoryLoading = true) }

        viewModelScope.launch {
            mailboxRepository.observeMailboxHistory(mailboxId)
                .catch {
                    _mailboxState.update { state ->
                        state.copy(isHistoryLoading = false, isHistoryError = true)
                    }
                }
                .collect { events ->
                    _mailboxState.update { state ->
                        state.copy(
                            history = events.map { it.toHistoryUiModel() },
                            isHistoryLoading = false,
                            isHistoryError = false,
                        )
                    }
                }
        }
    }

    private fun retryLoadHistory() {
        _mailboxState.update { it.copy(isHistoryError = false) }
        observeHistory()
    }
}
