package com.example.postin.core.data.mailbox.repository.model

import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.model.common.MailboxConfig
import com.example.postin.core.model.common.MailboxStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant

data class MailboxDocument(
    val name: String = "",
    val ownerId: String = "",
    val config: ConfigDocument = ConfigDocument(),
    val status: StatusDocument = StatusDocument(),
)

data class ConfigDocument(
    val interval: Int = 300,
    val led: Boolean = true,
)

data class StatusDocument(
    val humidity: Double = 0.0,
    val isBatteryLow: Boolean = false,
    val isBoxFull: Boolean = false,
    val lastSeen: Timestamp = Timestamp.now(),
    val temperature: Double = 0.0,
)

fun DocumentSnapshot.toMailbox(): Mailbox? {
    return try {
        val name = getString("name") ?: return null
        val ownerId = getString("ownerId") ?: return null

        val configMap = get("config") as? Map<*, *>
        val config = MailboxConfig(
            interval = (configMap?.get("interval") as? Long)?.toInt() ?: 300,
            led = configMap?.get("led") as? Boolean ?: true,
        )

        val statusMap = get("status") as? Map<*, *>
        val lastSeenTimestamp = statusMap?.get("lastSeen") as? Timestamp
        val status = MailboxStatus(
            humidity = (statusMap?.get("humidity") as? Number)?.toDouble() ?: 0.0,
            isBatteryLow = statusMap?.get("isBatteryLow") as? Boolean ?: false,
            isBoxFull = statusMap?.get("isBoxFull") as? Boolean ?: false,
            lastSeen = lastSeenTimestamp?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) } ?: Instant.now(),
            temperature = (statusMap?.get("temperature") as? Number)?.toDouble() ?: 0.0,
        )

        Mailbox(
            id = id,
            name = name,
            ownerId = ownerId,
            config = config,
            status = status,
        )
    } catch (e: Exception) {
        null
    }
}
