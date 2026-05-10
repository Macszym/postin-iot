package com.example.postin.core.data.mailbox.di

import com.example.postin.core.data.mailbox.repository.FirestoreMailboxRepository
import com.example.postin.core.domain.repository.MailboxRepository
import org.koin.dsl.module

val mailboxDataRepository = module {
    single<MailboxRepository> {
        FirestoreMailboxRepository(get(), get())
    }
}
