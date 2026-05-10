package com.example.postin.core.data.mailbox.repository.model

import com.example.postin.core.model.common.MailboxEvent
import com.example.postin.core.model.common.MailboxEventDetails
import com.example.postin.core.model.common.MailboxEventType
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant

fun DocumentSnapshot.toMailboxEvent(): MailboxEvent? {
    return try {
        val typeString = getString("type") ?: return null
        val type = when (typeString.uppercase()) {
            "DELIVERY" -> MailboxEventType.Delivery
            "COLLECTION" -> MailboxEventType.Collection
            "EMPTIED" -> MailboxEventType.Emptied
            "PAIRED" -> MailboxEventType.Paired
            "BATTERY_LOW" -> MailboxEventType.BatteryLow
            "NAME_CHANGED" -> MailboxEventType.NameChanged
            "INTERVAL_CHANGED" -> MailboxEventType.IntervalChanged
            "LED_CHANGED" -> MailboxEventType.LedChanged
            "ERROR" -> MailboxEventType.Error
            else -> return null
        }

        val timestamp = getTimestamp("timestamp")
        val instant = timestamp?.let {
            Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong())
        } ?: Instant.now()

        // Parse details if present
        @Suppress("UNCHECKED_CAST")
        val detailsMap = get("details") as? Map<String, Any?>
        val details = detailsMap?.let {
            MailboxEventDetails(
                previousValue = it["previousValue"],
                newValue = it["newValue"],
            )
        }

        MailboxEvent(
            id = id,
            type = type,
            timestamp = instant,
            details = details,
        )
    } catch (e: Exception) {
        null
    }
}
