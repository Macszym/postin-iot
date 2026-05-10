package com.example.postin.features.mailbox.di

import com.example.postin.features.mailbox.ui.MailboxViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val mailboxModule = module {
    viewModelOf(::MailboxViewModel)
}