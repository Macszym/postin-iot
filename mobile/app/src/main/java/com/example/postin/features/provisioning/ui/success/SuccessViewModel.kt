package com.example.postin.features.provisioning.ui.success

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.R
import com.example.postin.core.common.Result
import com.example.postin.core.common.UiText
import com.example.postin.core.domain.repository.MailboxRepository
import com.example.postin.core.model.common.CommonError
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SuccessViewModel(
    private val mailboxRepository: MailboxRepository,
    private val sessionRepository: ProvisioningSessionRepository,
) : ViewModel() {

    private val _successState = MutableStateFlow(SuccessState())
    val successState = _successState.asStateFlow()

    private val _uiEvents = Channel<SuccessScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    init {
        createMailbox()
    }

    private fun createMailbox() {
        val macAddress = sessionRepository.deviceMacAddress.value
        if (macAddress == null) {
            Log.e("SuccessViewModel", "No MAC address found in session")
            _uiEvents.trySend(
                SuccessScreenEffect.ShowSnackbar(
                    UiText.StringResource(R.string.mailbox_creation_failed)
                )
            )
            return
        }

        _successState.update { it.copy(isCreatingMailbox = true) }

        viewModelScope.launch {
            when (val result = mailboxRepository.createMailbox(macAddress)) {
                is Result.Success -> {
                    Log.d("SuccessViewModel", "Mailbox created: ${result.data.id}")
                    _successState.update {
                        it.copy(isCreatingMailbox = false, mailboxCreated = true)
                    }
                }
                is Result.Error -> {
                    Log.e("SuccessViewModel", "Failed to create mailbox: ${result.error}")
                    _successState.update { it.copy(isCreatingMailbox = false) }
                    val message = when (result.error) {
                        CommonError.MailboxLimitReached -> UiText.DynamicString(
                            "You can have at most 10 mailboxes. Remove a device before adding a new one."
                        )
                        else -> UiText.StringResource(R.string.mailbox_creation_failed)
                    }
                    _uiEvents.send(SuccessScreenEffect.ShowSnackbar(message))
                }
            }
        }
    }
}
