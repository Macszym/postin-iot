package com.example.postin.core.designsystem.components.inputs

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.designsystem.theme.Spacing

@Composable
fun PostInTextField(
    state: TextFieldState,
    label: String,
    @DrawableRes focusedIcon: Int,
    @DrawableRes unfocusedIcon: Int,
    modifier: Modifier = Modifier,
    error: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = modifier,
    ) {
        Text(
            text = label,
        )
        OutlinedTextField(
            state = state,
            shape = RoundedCornerShape(CornerRadius.pill),
            leadingIcon = {
                Icon(
                    painter = painterResource(
                        if (isFocused) {
                            focusedIcon
                        } else {
                            unfocusedIcon
                        }
                    ),
                    contentDescription = null,
                )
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
            lineLimits = lineLimits,
            interactionSource = interaction,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = { onKeyboardAction?.invoke() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PostInTextFieldPreview() {
    PostInTheme {
        PostInTextField(
            state = TextFieldState(),
            focusedIcon = R.drawable.ic_mail_fill,
            unfocusedIcon = R.drawable.ic_mail_outline,
            label = "Email Address",
            error = "Password must be have at least 8 characters"
        )
    }
}