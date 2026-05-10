package com.example.postin.features.mailbox.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.designsystem.theme.success
import com.example.postin.core.ui.preview.PostInPreview

@Composable
fun MailboxConfigSection(
    intervalSeconds: Int,
    ledEnabled: Boolean,
    onIntervalClick: () -> Unit,
    onLedToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = modifier.fillMaxWidth()
    ) {
        ConfigCard(
            icon = R.drawable.ic_schedule,
            title = stringResource(R.string.config_interval_title),
            value = formatInterval(intervalSeconds),
            onClick = onIntervalClick,
            modifier = Modifier.weight(1f)
        )
        ConfigCard(
            icon = R.drawable.ic_light,
            title = stringResource(R.string.config_led_title),
            value = if (ledEnabled) {
                stringResource(R.string.config_led_on)
            } else {
                stringResource(R.string.config_led_off)
            },
            valueColor = if (ledEnabled) success else null,
            onClick = onLedToggle,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ConfigCard(
    @DrawableRes icon: Int,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
) {
    Surface(
        shape = RoundedCornerShape(CornerRadius.lg),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.small)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Spacing.sm)
            )
        }
    }
}

private fun formatInterval(seconds: Int): String {
    return "${seconds}s"
}

@Preview
@Composable
private fun MailboxConfigSectionPreview() {
    PostInPreview {
        MailboxConfigSection(
            intervalSeconds = 300,
            ledEnabled = true,
            onIntervalClick = {},
            onLedToggle = {},
        )
    }
}

@Preview
@Composable
private fun ConfigCardPreview() {
    PostInPreview {
        ConfigCard(
            icon = R.drawable.ic_schedule,
            title = "Status Update Interval",
            value = "300s",
            onClick = {},
        )
    }
}
