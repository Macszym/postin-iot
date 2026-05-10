package com.example.postin.features.auth.ui.register

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.components.spacing.LargeSpacer
import com.example.postin.core.designsystem.components.spacing.XLargeSpacer
import com.example.postin.core.designsystem.components.spacing.XXLargeSpacer
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.auth.ui.common.components.AuthHeaderImage
import com.example.postin.features.auth.ui.common.components.AuthScreenTitle
import com.example.postin.features.auth.ui.common.components.PostInEmailTextField
import com.example.postin.features.auth.ui.common.components.PostInPasswordTextField
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RegisterRoot(
    navigateToLoginScreen: () -> Unit,
    onRegisterSuccess: () -> Unit,
    registerViewModel: RegisterViewModel = koinViewModel(),
) {
    val registerState by registerViewModel.registerState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(registerViewModel.uiEvents) { event ->
        when (event) {
            is RegisterScreenEffect.RegisterSuccess -> onRegisterSuccess()
            is RegisterScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    RegisterScreen(
        registerState = registerState,
        emailState = registerViewModel.emailState,
        passwordState = registerViewModel.passwordState,
        snackbarHostState = snackbarHostState,
        onRegisterScreenAction = { action ->
            when (action) {
                RegisterScreenAction.NavigateToLogin -> navigateToLoginScreen()
                else -> Unit
            }
            registerViewModel.onRegisterScreenAction(action)
        }
    )
}

@Composable
private fun RegisterScreen(
    registerState: RegisterState,
    emailState: TextFieldState,
    passwordState: TextFieldState,
    snackbarHostState: SnackbarHostState,
    onRegisterScreenAction: (RegisterScreenAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var hasEmailFieldBeenFocused by remember { mutableStateOf(false) }
    var hasPasswordFieldBeenFocused by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        focusManager.clearFocus()
                    }
                )
            }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            AuthHeaderImage()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(Spacing.xl)
            ) {
                AuthScreenTitle(
                    title = stringResource(R.string.register_screen_title),
                    description = stringResource(R.string.register_screen_description)
                )
                XXLargeSpacer()
                PostInEmailTextField(
                    state = emailState,
                    imeAction = ImeAction.Next,
                    error = registerState.emailError,
                    enabled = !registerState.isRegistering,
                    onKeyboardAction = {
                        focusManager.moveFocus(FocusDirection.Next)
                    },
                    modifier = Modifier.onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            hasEmailFieldBeenFocused = true
                        }
                        if (!focusState.isFocused && hasEmailFieldBeenFocused) {
                            onRegisterScreenAction(RegisterScreenAction.ValidateEmailOnBlur)
                        }
                    }
                )
                LargeSpacer()
                PostInPasswordTextField(
                    state = passwordState,
                    imeAction = ImeAction.Done,
                    error = registerState.passwordError,
                    enabled = !registerState.isRegistering,
                    onKeyboardAction = {
                        onRegisterScreenAction(RegisterScreenAction.SignUpClicked)
                        keyboardController?.hide()
                    },
                    modifier = Modifier.onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            hasPasswordFieldBeenFocused = true
                        }
                        if (!focusState.isFocused && hasPasswordFieldBeenFocused) {
                            onRegisterScreenAction(RegisterScreenAction.ValidatePasswordOnBlur)
                        }
                    }
                )
                LargeSpacer()
                PostInButton(
                    text = stringResource(R.string.button_label_sign_up),
                    onClick = {
                        onRegisterScreenAction(RegisterScreenAction.SignUpClicked)
                    },
                    enabled = !registerState.isRegistering
                            && emailState.text.isNotBlank()
                            && passwordState.text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                LargeSpacer()
                TextButton(
                    onClick = {
                        onRegisterScreenAction(RegisterScreenAction.NavigateToLogin)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.register_footer_text),
                    )
                }
                XLargeSpacer()
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    PostInPreview {
        RegisterScreen(
            registerState = RegisterState(),
            emailState = rememberTextFieldState(),
            passwordState = rememberTextFieldState(),
            snackbarHostState = remember { SnackbarHostState() },
            onRegisterScreenAction = {}
        )
    }
}