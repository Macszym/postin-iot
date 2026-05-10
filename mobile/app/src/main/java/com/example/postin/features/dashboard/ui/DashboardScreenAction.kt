package com.example.postin.features.dashboard.ui

sealed interface DashboardScreenAction {

    data object PairNewDeviceClicked : DashboardScreenAction

    data object RefreshMailboxes : DashboardScreenAction

    data class MailboxClicked(val mailboxId: String) : DashboardScreenAction

    data object OpenSettingsClicked : DashboardScreenAction

    data object ToggleFabMenu : DashboardScreenAction

    data object PairByMacClicked : DashboardScreenAction

    data class SubmitMacAddress(val macAddress: String) : DashboardScreenAction

    data object DismissPairByMacDialog : DashboardScreenAction

}