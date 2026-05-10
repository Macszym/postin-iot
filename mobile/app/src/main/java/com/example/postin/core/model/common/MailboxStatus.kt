package com.example.postin.core.model.common

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class MailboxStatus(
    val humidity: Double,
    val isBatteryLow: Boolean,
    val isBoxFull: Boolean,
    @Serializable(with = InstantSerializer::class)
    val lastSeen: Instant,
    val temperature: Double,
)
