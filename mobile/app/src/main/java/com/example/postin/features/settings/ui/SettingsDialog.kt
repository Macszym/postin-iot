package com.example.postin.features.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.settings.ui.components.LogoutSection
import com.example.postin.features.settings.ui.components.SettingsHeader
import com.example.postin.features.settings.ui.components.SettingsSwitchRow
import com.example.postin.features.settings.ui.components.UserInfoSection
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsDialog(
    navigateBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.settingsState.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.uiEvents) { effect ->
        when (effect) {
            is SettingsScreenEffect.LogoutSuccess -> onLogout()
        }
    }

    SettingsDialogContent(
        state = state,
        onAction = { action ->
            when (action) {
                SettingsScreenAction.Dismiss -> navigateBack()
                else -> Unit
            }
            viewModel.onSettingsScreenAction(action)
        },
        modifier = modifier,
    )
}

@Composable
private fun SettingsDialogContent(
    state: SettingsState,
    onAction: (SettingsScreenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = { onAction(SettingsScreenAction.Dismiss) },
    ) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column {
                SettingsHeader(
                    onClose = { onAction(SettingsScreenAction.Dismiss) },
                )

                HorizontalDivider()

                UserInfoSection(
                    email = state.userEmail,
                    name = state.userName,
                )

                HorizontalDivider()

                SettingsSwitchRow(
                    icon = R.drawable.ic_notifications_fill,
                    label = stringResource(R.string.settings_notifications),
                    checked = state.notificationsEnabled,
                    onCheckedChange = { onAction(SettingsScreenAction.ToggleNotifications) },
                )

                HorizontalDivider()

                LogoutSection(
                    isLoggingOut = state.isLoggingOut,
                    onLogout = { onAction(SettingsScreenAction.Logout) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsDialogPreview() {
    PostInTheme {
        SettingsDialogContent(
            state = SettingsState(
                userEmail = "john.doe@example.com",
                userName = "John",
                notificationsEnabled = true,
            ),
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsDialogLoggingOutPreview() {
    PostInTheme {
        SettingsDialogContent(
            state = SettingsState(
                userEmail = "john.doe@example.com",
                userName = "John",
                notificationsEnabled = true,
                isLoggingOut = true,
            ),
            onAction = {},
        )
    }
}
