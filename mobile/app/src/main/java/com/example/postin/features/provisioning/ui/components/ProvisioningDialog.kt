package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.postin.core.ui.preview.PostInPreview

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProvisioningDialog() {
    Dialog(
        onDismissRequest = { /* nic – nie da się zamknąć kliknięciem w tło */ },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = false,
        )
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ContainedLoadingIndicator()

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Configuring your device...",
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    PostInPreview {
        ProvisioningDialog()
    }
}