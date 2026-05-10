package com.example.postin.core.data.mailbox.repository

import com.example.postin.core.common.Result
import com.example.postin.core.data.mailbox.repository.model.toMailbox
import com.example.postin.core.data.mailbox.repository.model.toMailboxEvent
import com.example.postin.core.domain.repository.AuthStateProvider
import com.example.postin.core.domain.repository.MailboxRepository
import com.example.postin.core.model.common.CommonError
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.model.common.MailboxEvent
import com.example.postin.core.model.common.PairDeviceResult
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreMailboxRepository(
    private val firestore: FirebaseFirestore,
    private val authStateProvider: AuthStateProvider,
) : MailboxRepository {

    companion object {
        private const val COLLECTION_MAILBOXES = "mailboxes"
        private const val COLLECTION_HISTORY = "history"
        private const val FIELD_OWNER_ID = "ownerId"
        private const val FIELD_NAME = "name"
        private const val FIELD_TIMESTAMP = "timestamp"
        private const val FIELD_CONFIG_INTERVAL = "config.interval"
        private const val FIELD_CONFIG_LED = "config.led"
        private const val DEFAULT_NAME = "My Mailbox"
        private const val DEFAULT_INTERVAL = 300
        private const val DEFAULT_LED = true
        private const val MAX_MAILBOXES = 10
    }

    override suspend fun getMailbox(id: String): Result<Mailbox, CommonError> {
        return try {
            val document = firestore.collection(COLLECTION_MAILBOXES)
                .document(id)
                .get()
                .await()

            val mailbox = document.toMailbox()
            if (mailbox != null) {
                Result.Success(mailbox)
            } else {
                Result.Error(CommonError.Unknown)
            }
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun createMailbox(macAddress: String, name: String): Result<Mailbox, CommonError> {
        val userId = authStateProvider.currentUserId
            ?: return Result.Error(CommonError.Unauthorized)

        if (getUserMailboxCount(userId) >= MAX_MAILBOXES) {
            return Result.Error(CommonError.MailboxLimitReached)
        }

        return try {
            val mailboxData = hashMapOf(
                FIELD_NAME to name,
                FIELD_OWNER_ID to userId,
                "config" to hashMapOf(
                    "interval" to DEFAULT_INTERVAL,
                    "led" to DEFAULT_LED
                ),
                "status" to hashMapOf(
                    "humidity" to 0.0,
                    "isBatteryLow" to false,
                    "isBoxFull" to false,
                    "lastSeen" to com.google.firebase.Timestamp.now(),
                    "temperature" to 0.0
                )
            )

            firestore.collection(COLLECTION_MAILBOXES)
                .document(macAddress)
                .set(mailboxData)
                .await()

            val document = firestore.collection(COLLECTION_MAILBOXES)
                .document(macAddress)
                .get()
                .await()

            val mailbox = document.toMailbox()
            if (mailbox != null) {
                Result.Success(mailbox)
            } else {
                Result.Error(CommonError.Unknown)
            }
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun getMailboxHistory(id: String): Result<List<MailboxEvent>, CommonError> {
        return try {
            val snapshot = firestore.collection(COLLECTION_MAILBOXES)
                .document(id)
                .collection(COLLECTION_HISTORY)
                .orderBy(FIELD_TIMESTAMP, Query.Direction.DESCENDING)
                .get()
                .await()

            val events = snapshot.documents.mapNotNull { it.toMailboxEvent() }
            Result.Success(events)
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun updateMailboxName(id: String, name: String): Result<Unit, CommonError> {
        return try {
            firestore.collection(COLLECTION_MAILBOXES)
                .document(id)
                .update(FIELD_NAME, name)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun updateMailboxConfig(
        id: String,
        interval: Int?,
        led: Boolean?
    ): Result<Unit, CommonError> {
        return try {
            val updates = mutableMapOf<String, Any>()
            interval?.let { updates[FIELD_CONFIG_INTERVAL] = it }
            led?.let { updates[FIELD_CONFIG_LED] = it }

            if (updates.isNotEmpty()) {
                firestore.collection(COLLECTION_MAILBOXES)
                    .document(id)
                    .update(updates)
                    .await()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun pairMailbox(mailboxId: String): Result<Mailbox, CommonError> {
        val userId = authStateProvider.currentUserId
            ?: return Result.Error(CommonError.Unauthorized)

        if (getUserMailboxCount(userId) >= MAX_MAILBOXES) {
            return Result.Error(CommonError.MailboxLimitReached)
        }

        return try {
            val mailboxRef = firestore.collection(COLLECTION_MAILBOXES).document(mailboxId)

            // Reset name and config together with ownerId in a single write so
            // the Cloud Function can detect the ownership change and skip
            // logging config change events (avoids leaking the previous
            // owner's custom name to the new owner).
            mailboxRef.update(
                mapOf(
                    FIELD_OWNER_ID to userId,
                    FIELD_NAME to DEFAULT_NAME,
                    FIELD_CONFIG_INTERVAL to DEFAULT_INTERVAL,
                    FIELD_CONFIG_LED to DEFAULT_LED,
                )
            ).await()

            // Clear previous owner's history
            val historySnapshot = mailboxRef
                .collection(COLLECTION_HISTORY)
                .get()
                .await()
            for (doc in historySnapshot.documents) {
                doc.reference.delete().await()
            }

            val document = mailboxRef.get().await()
            val mailbox = document.toMailbox()
            if (mailbox != null) {
                Result.Success(mailbox)
            } else {
                Result.Error(CommonError.Unknown)
            }
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun pairDeviceByMac(macAddress: String): Result<PairDeviceResult, CommonError> {
        val userId = authStateProvider.currentUserId
            ?: return Result.Error(CommonError.Unauthorized)

        return try {
            val normalized = macAddress.uppercase().replace(Regex("[^A-F0-9]"), "")
            val mailboxRef = firestore.collection(COLLECTION_MAILBOXES).document(normalized)
            val snapshot = mailboxRef.get().await()

            if (snapshot.exists()) {
                val ownerId = snapshot.getString(FIELD_OWNER_ID)
                if (ownerId == userId) {
                    return Result.Success(PairDeviceResult.AlreadyOwned)
                }

                if (getUserMailboxCount(userId) >= MAX_MAILBOXES) {
                    return Result.Error(CommonError.MailboxLimitReached)
                }

                // Transfer ownership: reset config and clear history
                mailboxRef.update(
                    mapOf(
                        FIELD_OWNER_ID to userId,
                        FIELD_NAME to DEFAULT_NAME,
                        FIELD_CONFIG_INTERVAL to DEFAULT_INTERVAL,
                        FIELD_CONFIG_LED to DEFAULT_LED,
                    )
                ).await()

                // Clear previous owner's history using batch
                val historySnap = mailboxRef.collection(COLLECTION_HISTORY).get().await()
                if (historySnap.documents.isNotEmpty()) {
                    val batch = firestore.batch()
                    historySnap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }

                // Add PAIRED event
                mailboxRef.collection(COLLECTION_HISTORY).add(
                    hashMapOf(
                        "type" to "PAIRED",
                        "timestamp" to FieldValue.serverTimestamp(),
                    )
                ).await()

                Result.Success(PairDeviceResult.PairedTransferred)
            } else {
                if (getUserMailboxCount(userId) >= MAX_MAILBOXES) {
                    return Result.Error(CommonError.MailboxLimitReached)
                }

                // Create new mailbox
                val mailboxData = hashMapOf(
                    FIELD_NAME to DEFAULT_NAME,
                    FIELD_OWNER_ID to userId,
                    "config" to hashMapOf(
                        "interval" to DEFAULT_INTERVAL,
                        "led" to DEFAULT_LED,
                    ),
                    "status" to hashMapOf(
                        "humidity" to 0.0,
                        "isBatteryLow" to false,
                        "isBoxFull" to false,
                        "lastSeen" to Timestamp.now(),
                        "temperature" to 0.0,
                    ),
                )
                mailboxRef.set(mailboxData).await()

                // Add PAIRED event
                mailboxRef.collection(COLLECTION_HISTORY).add(
                    hashMapOf(
                        "type" to "PAIRED",
                        "timestamp" to FieldValue.serverTimestamp(),
                    )
                ).await()

                Result.Success(PairDeviceResult.PairedNew)
            }
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override suspend fun unpairMailbox(id: String): Result<Unit, CommonError> {
        return try {
            firestore.collection(COLLECTION_MAILBOXES)
                .document(id)
                .update(FIELD_OWNER_ID, FieldValue.delete())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toCommonError())
        }
    }

    override fun observeUserMailboxes(): Flow<List<Mailbox>> = callbackFlow {
        val userId = authStateProvider.currentUserId
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection(COLLECTION_MAILBOXES)
            .whereEqualTo(FIELD_OWNER_ID, userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val mailboxes = snapshot?.documents?.mapNotNull { it.toMailbox() } ?: emptyList()
                trySend(mailboxes)
            }

        awaitClose { listener.remove() }
    }

    override fun observeMailbox(id: String): Flow<Mailbox?> = callbackFlow {
        val listener = firestore.collection(COLLECTION_MAILBOXES)
            .document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val mailbox = snapshot?.toMailbox()
                trySend(mailbox)
            }

        awaitClose { listener.remove() }
    }

    override fun observeMailboxHistory(id: String): Flow<List<MailboxEvent>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_MAILBOXES)
            .document(id)
            .collection(COLLECTION_HISTORY)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val events = snapshot?.documents?.mapNotNull { it.toMailboxEvent() } ?: emptyList()
                trySend(events)
            }

        awaitClose { listener.remove() }
    }

    private suspend fun getUserMailboxCount(userId: String): Int {
        val snapshot = firestore.collection(COLLECTION_MAILBOXES)
            .whereEqualTo(FIELD_OWNER_ID, userId)
            .get()
            .await()
        return snapshot.size()
    }

    private fun Exception.toCommonError(): CommonError {
        return when {
            message?.contains("PERMISSION_DENIED", ignoreCase = true) == true -> CommonError.Unauthorized
            message?.contains("network", ignoreCase = true) == true -> CommonError.NoInternet
            message?.contains("timeout", ignoreCase = true) == true -> CommonError.RequestTimeout
            message?.contains("not found", ignoreCase = true) == true -> CommonError.Unknown
            else -> CommonError.Unknown
        }
    }
}
