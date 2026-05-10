package com.example.postin.core.model.common

import kotlinx.serialization.Serializable

@Serializable
enum class MailboxEventType {
    Delivery,
    Collection,
    Emptied,
    BatteryLow,
    Paired,
    NameChanged,
    IntervalChanged,
    LedChanged,
    Error
}