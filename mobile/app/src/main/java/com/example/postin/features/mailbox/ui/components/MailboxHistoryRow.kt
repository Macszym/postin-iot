package com.example.postin.features.mailbox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.features.mailbox.ui.model.MailboxHistoryItemUiModel
import com.example.postin.features.mailbox.ui.model.mockMailboxHistory

@Composable
fun MailboxHistoryRow(
    item: MailboxHistoryItemUiModel,
    modifier: Modifier = Modifier
) {
    val iconColor = when {
        item.isHighlight -> MaterialTheme.colorScheme.primary
        item.isError -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val iconBgColor = when {
        item.isHighlight -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        item.isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                vertical = Spacing.md,
                horizontal = Spacing.lg,
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(IconSize.extraLarge)
                .background(iconBgColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(IconSize.medium)
            )
        }

        Spacer(modifier = Modifier.width(Spacing.lg))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.title.asString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (item.isHighlight) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    item.isError -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            if (item.description != null) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(Spacing.md))

        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistoryRowPreview() {
    PostInTheme {
        MailboxHistoryRow(
            item = mockMailboxHistory.first(),
        )
    }
}



