package com.example.postin.features.dashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.ImageSize
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.features.dashboard.ui.model.MailboxSummaryUiModel
import com.example.postin.features.dashboard.ui.model.mockMailboxSummary

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MailboxCard(
    mailbox: MailboxSummaryUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (mailbox.isHighlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = backgroundColor,
        shape = RoundedCornerShape(CornerRadius.pill),
    ) {
        Row(
            modifier = Modifier
                .padding(
                    horizontal = Spacing.xxl,
                    vertical = Spacing.lg,
                )
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(mailbox.icon),
                contentDescription = null,
                modifier = Modifier.size(ImageSize.small)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.lg)
            ) {
                Text(
                    text = mailbox.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                Text(
                    text = mailbox.statusText.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (mailbox.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = mailbox.timeAgoText,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                )
                Icon(
                    painter = painterResource(mailbox.batteryIcon),
                    contentDescription = "Battery level",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun MailboxCardPreview() {
    PostInPreview {
        MailboxCard(
            mailbox = mockMailboxSummary.first(),
            onClick = {}
        )
    }
}