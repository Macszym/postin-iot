package com.example.postin.features.mailbox.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.example.postin.R
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.ImageSize
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.designsystem.theme.batteryWarning
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.rememberPulseScaleAnimation
import com.example.postin.features.mailbox.ui.model.MailboxDetailsUiModel
import com.example.postin.features.mailbox.ui.model.mockMailboxDetailsEmpty
import com.example.postin.features.mailbox.ui.model.mockMailboxDetailsFull

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MailboxHero(
    details: MailboxDetailsUiModel,
    onEditNameClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (details.isBoxFull) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val currentScale = rememberPulseScaleAnimation(isAnimating = details.isBoxFull)
    val defaultColor = contentColorFor(backgroundColor)
    val batteryColor = when {
        details.isBatteryLow && details.isBoxFull -> batteryWarning
        details.isBatteryLow -> MaterialTheme.colorScheme.error
        else -> defaultColor
    }

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(CornerRadius.xl),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Icon(
                painter = painterResource(details.icon),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 50.dp, y = 30.dp)
                    .size(280.dp)
                    .alpha(0.1f),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
                modifier = Modifier
                    .padding(Spacing.lg)
                    .align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.clickable(onClick = onEditNameClick)
                ) {
                    Text(
                        text = details.mailboxName,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = "Edit name",
                        modifier = Modifier.size(IconSize.medium),
                    )
                }
                Icon(
                    painter = painterResource(details.icon),
                    contentDescription = null,
                    modifier = Modifier
                        .size(ImageSize.extraLarge)
                        .scale(currentScale),
                )
                Text(
                    text = details.statusText.asString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    HeroMetaCapsule(
                        icon = R.drawable.ic_schedule,
                        text = details.lastUpdateText,
                        contentColor = defaultColor
                    )

                    HeroMetaCapsule(
                        icon = details.batteryIcon,
                        text = if (details.isBatteryLow) "Low" else "OK",
                        contentColor = batteryColor
                    )

                    HeroMetaCapsule(
                        icon = R.drawable.ic_temperature,
                        text = "%.1f°C".format(details.temperature),
                        contentColor = defaultColor
                    )

                    HeroMetaCapsule(
                        icon = R.drawable.ic_humidity,
                        text = "%.0f%%".format(details.humidity),
                        contentColor = defaultColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetaCapsule(
    @DrawableRes icon: Int,
    text: String,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = contentColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.2f)),
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = Spacing.md,
                vertical = Spacing.sm,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(IconSize.small)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

class MailboxDetailsParameterProvider: PreviewParameterProvider<MailboxDetailsUiModel> {
    override val values: Sequence<MailboxDetailsUiModel>
        get() = sequenceOf(mockMailboxDetailsFull, mockMailboxDetailsEmpty)
}

@Preview(showBackground = true)
@Composable
private fun MailboxHeroPreview(
    @PreviewParameter(MailboxDetailsParameterProvider::class) mailboxDetails: MailboxDetailsUiModel
) {
    PostInPreview {
        MailboxHero(
            details = mailboxDetails,
            onEditNameClick = {},
        )
    }
}
