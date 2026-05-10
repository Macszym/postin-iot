package com.example.postin.core.model.common

import java.time.Instant

data class MailboxEventDetails(
    val previousValue: Any? = null,
    val newValue: Any? = null,
)

data class MailboxEvent(
    val id: String,
    val type: MailboxEventType,
    val timestamp: Instant,
    val details: MailboxEventDetails? = null,
)
