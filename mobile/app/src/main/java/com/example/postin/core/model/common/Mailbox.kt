package com.example.postin.core.model.common

import kotlinx.serialization.Serializable

@Serializable
data class Mailbox(
    val id: String,
    val name: String,
    val ownerId: String,
    val config: MailboxConfig,
    val status: MailboxStatus,
)
