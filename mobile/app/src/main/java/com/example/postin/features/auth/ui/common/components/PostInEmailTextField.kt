package com.example.postin.features.auth.ui.common.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.designsystem.components.inputs.PostInTextField
import com.example.postin.core.ui.preview.PostInPreview

@Composable
fun PostInEmailTextField(
    state: TextFieldState,
    imeAction: ImeAction,
    onKeyboardAction: () -> Unit,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    enabled: Boolean = true,
) {
    PostInTextField(
        state = state,
        focusedIcon = R.drawable.ic_mail_fill,
        unfocusedIcon = R.drawable.ic_mail_outline,
        label = stringResource(R.string.label_email_address),
        placeholder = stringResource(R.string.label_email_address),
        error = error?.asString(),
        keyboardOptions = KeyboardOptions(
            imeAction = imeAction,
        ),
        enabled = enabled,
        onKeyboardAction = onKeyboardAction,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentType = ContentType.EmailAddress
            },
    )
}

@Preview(showBackground = true)
@Composable
private fun PostInEmailTextFieldPreview() {
    PostInPreview {
        PostInEmailTextField(
            state = TextFieldState(),
            imeAction = ImeAction.Next,
            onKeyboardAction = {}
        )
    }
}