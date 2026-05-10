package com.example.postin.features.mailbox.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.example.postin.R
import com.example.postin.core.designsystem.components.spacing.LargeSpacer
import com.example.postin.core.designsystem.components.spacing.XLargeSpacer
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.transition.LocalSharedTransitionScope
import com.example.postin.core.ui.transition.SharedTransitionKey
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.core.ui.util.formatRelativeTime
import com.example.postin.features.mailbox.ui.components.EditIntervalDialog
import com.example.postin.features.mailbox.ui.components.EditNameDialog
import com.example.postin.features.mailbox.ui.components.MailboxConfigSection
import com.example.postin.features.mailbox.ui.components.MailboxHero
import com.example.postin.features.mailbox.ui.components.mailboxHistorySection
import com.example.postin.features.mailbox.ui.model.MailboxDetailsUiModel
import com.example.postin.features.mailbox.ui.model.mockMailboxDetailsEmpty
import com.example.postin.features.mailbox.ui.model.mockMailboxDetailsFull
import com.example.postin.features.mailbox.ui.model.mockMailboxHistory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MailboxRoot(
    mailboxId: String,
    initialMailbox: Mailbox,
    navigateBack: () -> Unit,
    openSettings: () -> Unit,
) {
    val mailboxViewModel = koinViewModel<MailboxViewModel>(
        parameters = { parametersOf(mailboxId, initialMailbox) }
    )
    val mailboxState by mailboxViewModel.mailboxState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(mailboxViewModel.uiEvents) { event ->
        when (event) {
            is MailboxScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    MailboxScreen(
        mailboxState = mailboxState,
        snackbarHostState = snackbarHostState,
        onMailboxScreenAction = { action ->
            when (action) {
                MailboxScreenAction.NavigateBack -> navigateBack()
                MailboxScreenAction.OpenSettingsClicked -> openSettings()
                else -> Unit
            }
            mailboxViewModel.onMailboxScreenAction(action)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MailboxScreen(
    mailboxState: MailboxState,
    snackbarHostState: SnackbarHostState,
    onMailboxScreenAction: (MailboxScreenAction) -> Unit,
    modifier: Modifier = Modifier
) {
    // Auto-refresh "Last seen" every 60 seconds
    var refreshTrigger by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L) // 60 seconds
            refreshTrigger = System.currentTimeMillis()
        }
    }

    // Compute fresh relative time based on trigger
    val lastUpdateText = remember(mailboxState.mailbox.lastSeenInstant, refreshTrigger) {
        formatRelativeTime(mailboxState.mailbox.lastSeenInstant)
    }

    // Edit name dialog
    mailboxState.editNameDialogState?.let { dialogState ->
        EditNameDialog(
            currentName = dialogState.currentName,
            isSaving = mailboxState.isSaving,
            onDismiss = { onMailboxScreenAction(MailboxScreenAction.DismissEditNameDialog) },
            onSave = { newName -> onMailboxScreenAction(MailboxScreenAction.SaveName(newName)) },
        )
    }

    // Edit interval dialog
    mailboxState.editIntervalDialogState?.let { dialogState ->
        EditIntervalDialog(
            currentIntervalSeconds = dialogState.currentIntervalSeconds,
            isSaving = mailboxState.isSaving,
            onDismiss = { onMailboxScreenAction(MailboxScreenAction.DismissEditIntervalDialog) },
            onSave = { newInterval -> onMailboxScreenAction(MailboxScreenAction.SaveInterval(newInterval)) },
        )
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onMailboxScreenAction(MailboxScreenAction.NavigateBack)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = "Go back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onMailboxScreenAction(MailboxScreenAction.OpenSettingsClicked)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null
                        )
                    }
                },
                title = {}
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = mailboxState.isRefreshing,
            onRefresh = {
                onMailboxScreenAction(MailboxScreenAction.Refresh)
            },
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    horizontal = Spacing.lg,
                    vertical = Spacing.sm,
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    with(LocalSharedTransitionScope.current) {
                        MailboxHero(
                            details = mailboxState.mailbox.copy(lastUpdateText = lastUpdateText),
                            onEditNameClick = {
                                onMailboxScreenAction(MailboxScreenAction.EditNameClicked)
                            },
                            modifier = Modifier
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(
                                        key = SharedTransitionKey.mailboxHero(mailboxState.mailbox.id)
                                    ),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                )
                                .padding(horizontal = Spacing.lg)
                                .fillMaxWidth()
                        )
                    }
                }
                item {
                    LargeSpacer()
                }
                item {
                    MailboxConfigSection(
                        intervalSeconds = mailboxState.mailbox.intervalSeconds,
                        ledEnabled = mailboxState.mailbox.ledEnabled,
                        onIntervalClick = {
                            onMailboxScreenAction(MailboxScreenAction.EditIntervalClicked)
                        },
                        onLedToggle = {
                            onMailboxScreenAction(MailboxScreenAction.ToggleLed)
                        },
                        modifier = Modifier.padding(horizontal = Spacing.lg)
                    )
                }
                item {
                    XLargeSpacer()
                }
                mailboxHistorySection(
                    history = mailboxState.history,
                    isLoading = mailboxState.isHistoryLoading,
                    isError = mailboxState.isHistoryError,
                    onRetry = {
                        onMailboxScreenAction(MailboxScreenAction.RetryLoadHistory)
                    },
                )
                item {
                    XLargeSpacer()
                }
            }
        }
    }
}

class MailboxDetailsParameterProvider: PreviewParameterProvider<MailboxDetailsUiModel> {
    override val values: Sequence<MailboxDetailsUiModel>
        get() = sequenceOf(mockMailboxDetailsFull, mockMailboxDetailsEmpty)
}

@Preview(showBackground = true)
@Composable
private fun MailboxScreenPreview(
    @PreviewParameter(MailboxDetailsParameterProvider::class) mailboxDetails: MailboxDetailsUiModel
) {
    PostInPreview {
        MailboxScreen(
            mailboxState = MailboxState(
                mailbox = mailboxDetails,
                history = mockMailboxHistory,
                isHistoryLoading = false,
            ),
            snackbarHostState = SnackbarHostState(),
            onMailboxScreenAction = {}
        )
    }
}