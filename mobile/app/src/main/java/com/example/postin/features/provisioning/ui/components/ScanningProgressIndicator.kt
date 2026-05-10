package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.core.ui.preview.PostInPreview
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScanningProgressIndicator(
    isScanning: Boolean,
    modifier: Modifier = Modifier,
    totalDurationMillis: Long = 5_000L,
) {
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            progress = 0f
            val steps = 100
            val stepDelay = totalDurationMillis / steps
            repeat(steps) {
                progress += 1f / steps
                delay(stepDelay)
            }
            progress = 1f
        } else {
            progress = 0f
        }
    }

    LinearWavyProgressIndicator(
        progress = { progress },
        modifier = modifier
            .fillMaxWidth(),
    )
}

@Preview(showBackground = true)
@Composable
private fun ScanningProgressIndicatorPreview() {
    PostInPreview {
        ScanningProgressIndicator(
            isScanning = true,
        )
    }
}

