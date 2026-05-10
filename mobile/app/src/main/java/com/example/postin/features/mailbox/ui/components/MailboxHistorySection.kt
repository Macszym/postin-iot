package com.example.postin.features.mailbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.features.mailbox.ui.model.MailboxHistoryItemUiModel
import com.example.postin.features.mailbox.ui.model.mockMailboxHistory

fun LazyListScope.mailboxHistorySection(
    history: List<MailboxHistoryItemUiModel>,
    isLoading: Boolean,
    isError: Boolean,
    onRetry: () -> Unit,
) {
    item {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_history),
                contentDescription = null,
                modifier = Modifier.size(IconSize.large),
            )
            Text(
                text = stringResource(R.string.history_section_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    when {
        isLoading -> {
            items(3) {
                MailboxHistoryRowSkeleton()
            }
        }
        isError -> {
            item {
                HistoryErrorState(onRetry = onRetry)
            }
        }
        history.isEmpty() -> {
            item {
                HistoryEmptyState()
            }
        }
        else -> {
            items(
                items = history,
                key = { it.id },
            ) { historyItem ->
                MailboxHistoryRow(
                    item = historyItem
                )
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.history_section_no_events),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.history_section_no_events_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.history_section_error),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.lg))
        PostInButton(
            text = stringResource(R.string.retry),
            onClick = onRetry,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistorySectionPreview() {
    PostInPreview {
        LazyColumn {
            mailboxHistorySection(
                history = mockMailboxHistory,
                isLoading = false,
                isError = false,
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistorySectionLoadingPreview() {
    PostInPreview {
        LazyColumn {
            mailboxHistorySection(
                history = emptyList(),
                isLoading = true,
                isError = false,
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistorySectionErrorPreview() {
    PostInPreview {
        LazyColumn {
            mailboxHistorySection(
                history = emptyList(),
                isLoading = false,
                isError = true,
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistorySectionEmptyPreview() {
    PostInPreview {
        LazyColumn {
            mailboxHistorySection(
                history = emptyList(),
                isLoading = false,
                isError = false,
                onRetry = {},
            )
        }
    }
}
