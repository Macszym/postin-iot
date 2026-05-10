package com.example.postin.features.mailbox.ui

sealed interface MailboxScreenAction {

    data object NavigateBack : MailboxScreenAction

    data object OpenSettingsClicked : MailboxScreenAction

    data object Refresh : MailboxScreenAction

    data object RetryLoadHistory : MailboxScreenAction

    // Edit actions
    data object EditNameClicked : MailboxScreenAction
    data class SaveName(val newName: String) : MailboxScreenAction
    data object DismissEditNameDialog : MailboxScreenAction

    data object EditIntervalClicked : MailboxScreenAction
    data class SaveInterval(val newIntervalSeconds: Int) : MailboxScreenAction
    data object DismissEditIntervalDialog : MailboxScreenAction

    data object ToggleLed : MailboxScreenAction

}