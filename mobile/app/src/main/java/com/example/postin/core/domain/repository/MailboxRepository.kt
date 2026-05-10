package com.example.postin.core.domain.repository

import com.example.postin.core.common.Result
import com.example.postin.core.model.common.CommonError
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.model.common.MailboxEvent
import com.example.postin.core.model.common.PairDeviceResult
import kotlinx.coroutines.flow.Flow

interface MailboxRepository {
    // One-shot operations
    suspend fun getMailbox(id: String): Result<Mailbox, CommonError>
    suspend fun getMailboxHistory(id: String): Result<List<MailboxEvent>, CommonError>

    // Mutations
    suspend fun createMailbox(macAddress: String, name: String = "My Mailbox"): Result<Mailbox, CommonError>
    suspend fun updateMailboxName(id: String, name: String): Result<Unit, CommonError>
    suspend fun updateMailboxConfig(id: String, interval: Int?, led: Boolean?): Result<Unit, CommonError>
    suspend fun pairMailbox(mailboxId: String): Result<Mailbox, CommonError>
    suspend fun pairDeviceByMac(macAddress: String): Result<PairDeviceResult, CommonError>
    suspend fun unpairMailbox(id: String): Result<Unit, CommonError>

    // Real-time (Firestore snapshot listeners)
    fun observeUserMailboxes(): Flow<List<Mailbox>>
    fun observeMailbox(id: String): Flow<Mailbox?>
    fun observeMailboxHistory(id: String): Flow<List<MailboxEvent>>
}
