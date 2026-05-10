package com.example.postin.features.mailbox.navigation

import androidx.navigation3.runtime.NavKey
import com.example.postin.core.model.common.Mailbox
import kotlinx.serialization.Serializable

@Serializable
data class MailboxRoute(
    val mailboxId: String,
    val initialMailbox: Mailbox,
) : NavKey
