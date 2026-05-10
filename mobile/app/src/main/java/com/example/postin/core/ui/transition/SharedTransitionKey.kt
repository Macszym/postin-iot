package com.example.postin.core.ui.transition

object SharedTransitionKey {
    const val AUTH_HEADER = "auth_header"

    fun mailboxHero(mailboxId: String) = "mailbox_hero_$mailboxId"
}