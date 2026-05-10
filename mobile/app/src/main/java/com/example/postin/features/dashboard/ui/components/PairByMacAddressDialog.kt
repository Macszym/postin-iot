package com.example.postin.features.dashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.designsystem.theme.success
import com.example.postin.core.model.common.PairDeviceResult
import com.example.postin.features.dashboard.ui.PairByMacState
import kotlinx.coroutines.delay

@Composable
fun PairByMacAddressDialog(
    state: PairByMacState,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var macAddress by remember { mutableStateOf("") }

    // Auto-dismiss after successful pairing (except already_owned)
    LaunchedEffect(state.result) {
        if (state.result != null && state.result != PairDeviceResult.AlreadyOwned) {
            delay(1500L)
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(CornerRadius.xl),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl)
            ) {
                Text(
                    text = "Pair New Device",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Text(
                    text = "Enter the MAC address of your smart mailbox to pair it with your account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                if (state.result != null) {
                    PairResultContent(result = state.result)
                } else {
                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { newValue ->
                            val filtered = newValue.uppercase().filter { it in "0123456789ABCDEF" }
                            if (filtered.length <= 12) {
                                macAddress = filtered
                            }
                        },
                        label = { Text("MAC Address") },
                        placeholder = { Text("A842E34C5510") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(CornerRadius.md),
                        supportingText = {
                            Column {
                                Text(
                                    text = "Find this on the sticker on your mailbox device",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                state.macError?.let {
                                    Text(
                                        text = it,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                state.generalError?.let {
                                    Text(
                                        text = it,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        },
                    )

                    Spacer(modifier = Modifier.height(Spacing.xl))

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !state.isSubmitting,
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        PostInButton(
                            text = if (state.isSubmitting) "Pairing..." else "Pair Device",
                            onClick = { onSubmit(macAddress) },
                            enabled = !state.isSubmitting && macAddress.isNotEmpty(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PairResultContent(result: PairDeviceResult) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xl),
    ) {
        val (icon, message, color) = when (result) {
            PairDeviceResult.PairedNew -> Triple(
                R.drawable.ic_check,
                "Device paired successfully!",
                success,
            )
            PairDeviceResult.PairedTransferred -> Triple(
                R.drawable.ic_bluetooth_connect,
                "Ownership transferred!",
                MaterialTheme.colorScheme.primary,
            )
            PairDeviceResult.AlreadyOwned -> Triple(
                R.drawable.ic_mailbox_fill,
                "This device is already yours!",
                MaterialTheme.colorScheme.tertiary,
            )
        }

        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(Spacing.lg))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
