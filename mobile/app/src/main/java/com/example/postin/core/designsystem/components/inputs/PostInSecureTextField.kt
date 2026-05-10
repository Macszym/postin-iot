package com.example.postin.core.designsystem.components.inputs

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.designsystem.theme.Spacing

@Composable
fun PostInSecureTextField(
    label: String,
    modifier: Modifier = Modifier,
    state: TextFieldState = rememberTextFieldState(),
    error: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    var isHidden by remember { mutableStateOf(true) }
    val hapticFeedback = LocalHapticFeedback.current

    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = modifier,
    ) {
        Text(
            text = label,
        )
        OutlinedSecureTextField(
            state = state,
            shape = RoundedCornerShape(CornerRadius.pill),
            textObfuscationMode =
                if (isHidden) TextObfuscationMode.RevealLastTyped
                else TextObfuscationMode.Visible,
            leadingIcon = {
                Icon(
                    painter = painterResource(
                        if (isFocused) {
                            R.drawable.ic_lock_fill
                        } else {
                            R.drawable.ic_lock_outline
                        }
                    ),
                    contentDescription = null,
                )
            },
            trailingIcon = {
                val (iconRes, descRes) = if (isHidden) {
                    R.drawable.ic_visibility_on to R.string.show_password
                } else {
                    R.drawable.ic_visibility_off to R.string.hide_password
                }
                IconButton(
                    onClick = {
                        if (isHidden) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        } else {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                        }
                        isHidden = !isHidden
                    }
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = stringResource(descRes),
                    )
                }
            },
            supportingText = {
                Text(
                    text = error ?: "",
                )
            },
            enabled = enabled,
            isError = error != null,
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                    )
                }
            },
            interactionSource = interaction,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = { onKeyboardAction?.invoke() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview
@Composable
private fun PostInPasswordTextFieldPreview() {
    PostInTheme {
        PostInSecureTextField(
            state = TextFieldState(),
            label = "Password",
        )
    }
}