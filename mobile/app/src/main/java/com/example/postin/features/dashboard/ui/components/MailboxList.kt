package com.example.postin.features.dashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.example.postin.R
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.transition.LocalSharedTransitionScope
import com.example.postin.core.ui.transition.SharedTransitionKey
import com.example.postin.features.dashboard.ui.model.MailboxSummaryUiModel
import com.example.postin.features.dashboard.ui.model.mockMailboxSummary

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MailboxList(
    mailboxes: List<MailboxSummaryUiModel>,
    onMailboxClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = Spacing.lg,
            vertical = Spacing.sm,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        item {
            Text(
                text = stringResource(R.string.label_my_mailboxes),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        items(
            items = mailboxes,
            key = { it.id },
        ) { mailbox ->
            with (LocalSharedTransitionScope.current) {
                MailboxCard(
                    mailbox = mailbox,
                    onClick = { onMailboxClick(mailbox.id) },
                    modifier = Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(
                            key = SharedTransitionKey.mailboxHero(mailbox.id)
                        ),
                        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                    )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxListPreview() {
    PostInPreview {
        MailboxList(
            mailboxes = mockMailboxSummary,
            onMailboxClick = {}
        )
    }
}
