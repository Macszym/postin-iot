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
import com.example.postin.core.designsystem.components.inputs.PostInSecureTextField
import com.example.postin.core.ui.preview.PostInPreview

@Composable
fun PostInPasswordTextField(
    state: TextFieldState,
    imeAction: ImeAction,
    onKeyboardAction: () -> Unit,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    enabled: Boolean = true,
) {
    PostInSecureTextField(
        state = state,
        label = stringResource(R.string.label_password),
        placeholder = stringResource(R.string.label_password),
        error = error?.asString(),
        keyboardOptions = KeyboardOptions(
            imeAction = imeAction,
        ),
        enabled = enabled,
        onKeyboardAction = onKeyboardAction,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentType = ContentType.Password
            }
    )
}

@Preview(showBackground = true)
@Composable
private fun PostInPasswordTextFieldPreview() {
    PostInPreview {
        PostInPasswordTextField(
            state = TextFieldState(),
            imeAction = ImeAction.Done,
            onKeyboardAction = {}
        )
    }
}