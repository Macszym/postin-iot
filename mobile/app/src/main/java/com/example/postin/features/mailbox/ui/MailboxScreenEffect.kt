package com.example.postin.features.mailbox.ui

import com.example.postin.core.common.UiText

sealed interface MailboxScreenEffect {

    data class ShowSnackbar(val message: UiText) : MailboxScreenEffect

}