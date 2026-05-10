package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.ui.preview.PostInPreview

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToggleScanButton(
    isEnabled: Boolean,
    isScanning: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val size = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = if (isScanning) onStopScan else onStartScan,
        enabled = isEnabled,
        shape = ButtonDefaults.squareShape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(size),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
    ) {
        Text(
            text = stringResource(if (isScanning) R.string.stop_scanning else R.string.start_scanning),
            style = ButtonDefaults.textStyleFor(size)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ToggleScanButtonPreview() {
    PostInPreview {
        ToggleScanButton(
            isScanning = false,
            isEnabled = true,
            onStartScan = {},
            onStopScan = {}
        )
    }
}

