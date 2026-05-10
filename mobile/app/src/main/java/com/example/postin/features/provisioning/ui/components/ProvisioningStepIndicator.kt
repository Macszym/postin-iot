package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.features.provisioning.domain.model.ProvisioningStep

@Composable
fun ProvisioningStepIndicator(
    step: ProvisioningStep,
    modifier: Modifier = Modifier,
    indicatorWidth: Dp = 40.dp,
    indicatorHeight: Dp = 2.dp,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until ProvisioningStep.entries.size) {
            val color = if (i <= step.ordinal) {
                colorScheme.primary
            } else {
                colorScheme.surfaceVariant
            }
            Box(
                modifier = Modifier
                    .width(indicatorWidth)
                    .height(indicatorHeight)
                    .background(color)
            )
        }
    }
}

@Preview
@PreviewLightDark
@Composable
private fun Preview() {
    PostInPreview {
        ProvisioningStepIndicator(step = ProvisioningStep.Scan)
    }
}
