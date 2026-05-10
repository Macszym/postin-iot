package com.example.postin.core.model.common

import kotlinx.serialization.Serializable

@Serializable
data class MailboxConfig(
    val interval: Int,
    val led: Boolean,
)
