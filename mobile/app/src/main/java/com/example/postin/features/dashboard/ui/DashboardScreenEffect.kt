package com.example.postin.features.dashboard.ui

import com.example.postin.core.common.UiText
import com.example.postin.core.model.common.Mailbox

sealed interface DashboardScreenEffect {

    data class ShowSnackbar(val message: UiText) : DashboardScreenEffect

    data class NavigateToMailbox(val mailbox: Mailbox) : DashboardScreenEffect

}