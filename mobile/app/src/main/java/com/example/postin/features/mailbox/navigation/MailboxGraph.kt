package com.example.postin.features.mailbox.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.postin.features.mailbox.ui.MailboxRoot

fun EntryProviderScope<NavKey>.mailboxGraph(
    navigateBack: () -> Unit,
    openSettings: () -> Unit,
) {
    entry<MailboxRoute> { key ->
        MailboxRoot(
            mailboxId = key.mailboxId,
            initialMailbox = key.initialMailbox,
            navigateBack = navigateBack,
            openSettings = openSettings,
        )
    }
}
