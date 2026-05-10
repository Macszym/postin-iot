package com.example.postin.features.dashboard.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.designsystem.components.state.PostInErrorState
import com.example.postin.core.designsystem.components.state.PostInLoadingState
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.dashboard.ui.components.DashboardEmptyState
import com.example.postin.features.dashboard.ui.components.MailboxList
import com.example.postin.features.dashboard.ui.components.PairByMacAddressDialog
import com.example.postin.features.dashboard.ui.model.mockMailboxSummary
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardRoot(
    dashboardViewModel: DashboardViewModel = koinViewModel<DashboardViewModel>(),
    navigateToMailbox: (Mailbox) -> Unit,
    navigateToPairing: () -> Unit,
    openSettings: () -> Unit,
) {
    val dashboardState by dashboardViewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(dashboardViewModel.uiEvents) { event ->
        when (event) {
            is DashboardScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
            is DashboardScreenEffect.NavigateToMailbox -> {
                navigateToMailbox(event.mailbox)
            }
        }
    }

    DashboardScreen(
        dashboardState = dashboardState,
        snackbarHostState = snackbarHostState,
        onDashboardScreenAction = { action ->
            when (action) {
                is DashboardScreenAction.PairNewDeviceClicked -> navigateToPairing()
                is DashboardScreenAction.OpenSettingsClicked -> openSettings()
                else -> Unit
            }
            dashboardViewModel.onDashboardScreenAction(action)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DashboardScreen(
    dashboardState: DashboardState,
    snackbarHostState: SnackbarHostState,
    onDashboardScreenAction: (DashboardScreenAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val screenType = when {
        dashboardState.mailboxes.isNotEmpty() -> DashboardScreenType.Content
        dashboardState.isLoading -> DashboardScreenType.Loading
        dashboardState.isError -> DashboardScreenType.Error
        else -> DashboardScreenType.EmptyState
    }

    // Pair by MAC address dialog
    dashboardState.pairByMacState?.let { state ->
        PairByMacAddressDialog(
            state = state,
            onSubmit = { mac ->
                onDashboardScreenAction(DashboardScreenAction.SubmitMacAddress(mac))
            },
            onDismiss = {
                onDashboardScreenAction(DashboardScreenAction.DismissPairByMacDialog)
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {},
                actions = {
                    IconButton(
                        onClick = {
                            onDashboardScreenAction(DashboardScreenAction.OpenSettingsClicked)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            PairDeviceFabMenu(
                expanded = dashboardState.isFabMenuExpanded,
                onToggle = {
                    onDashboardScreenAction(DashboardScreenAction.ToggleFabMenu)
                },
                onBlePairingClick = {
                    onDashboardScreenAction(DashboardScreenAction.PairNewDeviceClicked)
                },
                onMacPairingClick = {
                    onDashboardScreenAction(DashboardScreenAction.PairByMacClicked)
                },
            )
        },
    ) { paddingValues ->
        Crossfade(
            targetState = screenType,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) { state ->
            when (state) {
                DashboardScreenType.Content -> {
                    PullToRefreshBox(
                        isRefreshing = dashboardState.isLoading,
                        onRefresh = {
                            onDashboardScreenAction(DashboardScreenAction.RefreshMailboxes)
                        }
                    ) {
                        MailboxList(
                            mailboxes = dashboardState.mailboxes,
                            onMailboxClick = {
                                onDashboardScreenAction(DashboardScreenAction.MailboxClicked(it))
                            },
                        )
                    }
                }
                DashboardScreenType.Loading -> PostInLoadingState(
                    text = stringResource(R.string.loading_state_title)
                )
                DashboardScreenType.Error -> PostInErrorState(
                    onRetry = {
                        onDashboardScreenAction(DashboardScreenAction.RefreshMailboxes)
                    }
                )
                DashboardScreenType.EmptyState -> {
                    DashboardEmptyState()
                }
            }
        }
    }
}

private enum class DashboardScreenType {
    Content,
    Loading,
    Error,
    EmptyState
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PairDeviceFabMenu(
    expanded: Boolean,
    onToggle: () -> Unit,
    onBlePairingClick: () -> Unit,
    onMacPairingClick: () -> Unit,
) {
    FloatingActionButtonMenu(
        expanded = expanded,
        button = {
            ToggleFloatingActionButton(
                modifier = Modifier
                    .semantics {
                        traversalIndex = -1f
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                        contentDescription = "Toggle menu"
                    }
                    .animateFloatingActionButton(
                        visible = true,
                        alignment = Alignment.BottomEnd,
                    ),
                checked = expanded,
                containerSize = { progress ->
                    (80 - (24 * progress)).dp
                },
                onCheckedChange = { onToggle() },
            ) {
                val iconRes by remember {
                    derivedStateOf {
                        if (checkedProgress > 0.5f) R.drawable.ic_close else R.drawable.ic_add
                    }
                }
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .animateIcon({ checkedProgress }),
                )
            }
        }
    ) {
        FloatingActionButtonMenuItem(
            onClick = onBlePairingClick,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_bluetooth_connect),
                    contentDescription = null
                )
            },
            text = { Text("Scan via Bluetooth") },
        )
        FloatingActionButtonMenuItem(
            onClick = onMacPairingClick,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = null
                )
            },
            text = { Text("Enter MAC Address") },
        )
    }
}

@Preview
@Composable
private fun Preview() {
    PostInPreview {
        DashboardScreen(
            dashboardState = DashboardState(
                mailboxes = mockMailboxSummary
            ),
            snackbarHostState = SnackbarHostState(),
            onDashboardScreenAction = {}
        )
    }
}
