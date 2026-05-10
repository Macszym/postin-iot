package com.example.postin.features.mailbox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.components.skeleton.SkeletonBox
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.designsystem.theme.Spacing

@Composable
fun MailboxHistoryRowSkeleton(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                vertical = Spacing.md,
                horizontal = Spacing.xxl,
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBox(
            modifier = Modifier.size(IconSize.extraLarge),
            shape = CircleShape,
        )

        Spacer(modifier = Modifier.width(Spacing.lg))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(20.dp),
                shape = RoundedCornerShape(CornerRadius.sm),
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(14.dp),
                shape = RoundedCornerShape(CornerRadius.sm),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MailboxHistoryRowSkeletonPreview() {
    PostInTheme {
        Column {
            MailboxHistoryRowSkeleton()
            MailboxHistoryRowSkeleton()
            MailboxHistoryRowSkeleton()
        }
    }
}
