package com.example.postin.features.mailbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview

@Composable
fun EditNameDialog(
    currentName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(currentName) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(CornerRadius.xl),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl)
            ) {
                Text(
                    text = stringResource(R.string.edit_name_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Text(
                    text = stringResource(R.string.edit_name_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.edit_name_label)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(CornerRadius.md),
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    PostInButton(
                        text = stringResource(R.string.save),
                        onClick = { onSave(name) },
                        enabled = !isSaving && name.isNotBlank() && name != currentName,
                    )
                }
            }
        }
    }
}

@Composable
fun EditIntervalDialog(
    currentIntervalSeconds: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var intervalText by remember { mutableStateOf(currentIntervalSeconds.toString()) }
    val intervalValue = intervalText.toIntOrNull() ?: 0
    val isValid = intervalValue > 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(CornerRadius.xl),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl)
            ) {
                Text(
                    text = stringResource(R.string.edit_interval_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Text(
                    text = stringResource(R.string.edit_interval_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty() || newValue.all { it.isDigit() }) {
                            intervalText = newValue
                        }
                    },
                    label = { Text(stringResource(R.string.edit_interval_label)) },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(CornerRadius.md),
                    supportingText = {
                        if (isValid) {
                            Text(
                                text = formatIntervalHelper(intervalValue),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    PostInButton(
                        text = stringResource(R.string.save),
                        onClick = { onSave(intervalValue) },
                        enabled = !isSaving && isValid && intervalValue != currentIntervalSeconds,
                    )
                }
            }
        }
    }
}

private fun formatIntervalHelper(seconds: Int): String {
    return when {
        seconds < 60 -> "= $seconds seconds"
        seconds < 3600 -> "= %.1f minutes".format(seconds / 60.0)
        else -> "= %.1f hours".format(seconds / 3600.0)
    }
}

@Preview
@Composable
private fun EditNameDialogPreview() {
    PostInPreview {
        EditNameDialog(
            currentName = "Home Mailbox",
            isSaving = false,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview
@Composable
private fun EditIntervalDialogPreview() {
    PostInPreview {
        EditIntervalDialog(
            currentIntervalSeconds = 300,
            isSaving = false,
            onDismiss = {},
            onSave = {},
        )
    }
}
