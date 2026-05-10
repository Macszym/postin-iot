package com.example.postin.features.auth.ui.login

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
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
fun LoginRoot(
    navigateToRegisterScreen: () -> Unit,
    onLoginSuccess: () -> Unit,
    loginViewModel: LoginViewModel = koinViewModel(),
) {
    val loginState by loginViewModel.loginState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(loginViewModel.uiEvents) { event ->
        when (event) {
            is LoginScreenEffect.LoginSuccess -> onLoginSuccess()
            is LoginScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    LoginScreen(
        loginState = loginState,
        emailState = loginViewModel.emailState,
        passwordState = loginViewModel.passwordState,
        snackbarHostState = snackbarHostState,
        onLoginScreenAction = { action ->
            when (action) {
                is LoginScreenAction.NavigateToRegister -> navigateToRegisterScreen()
                else -> Unit
            }
            loginViewModel.onLoginScreenAction(action)
        }
    )
}

@Composable
private fun LoginScreen(
    loginState: LoginState,
    emailState: TextFieldState,
    passwordState: TextFieldState,
    snackbarHostState: SnackbarHostState,
    onLoginScreenAction: (LoginScreenAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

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
                    title = stringResource(R.string.login_screen_title),
                    description = stringResource(R.string.login_screen_description)
                )
                XXLargeSpacer()
                PostInEmailTextField(
                    state = emailState,
                    imeAction = ImeAction.Next,
                    enabled = !loginState.isLoggingIn,
                    onKeyboardAction = {
                        focusManager.moveFocus(FocusDirection.Next)
                    },
                )
                LargeSpacer()
                PostInPasswordTextField(
                    state = passwordState,
                    imeAction = ImeAction.Done,
                    enabled = !loginState.isLoggingIn,
                    onKeyboardAction = {
                        onLoginScreenAction(LoginScreenAction.SignInClicked)
                        keyboardController?.hide()
                    },
                )
                LargeSpacer()
                PostInButton(
                    text = stringResource(R.string.button_label_sign_in),
                    onClick = {
                        onLoginScreenAction(LoginScreenAction.SignInClicked)
                    },
                    enabled = !loginState.isLoggingIn && emailState.text.isNotBlank() && passwordState.text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                LargeSpacer()
                TextButton(
                    onClick = {
                        onLoginScreenAction(LoginScreenAction.NavigateToRegister)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.login_footer_text),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoginScreenPreview() {
    PostInPreview {
        LoginScreen(
            loginState = LoginState(),
            emailState = rememberTextFieldState(),
            passwordState = rememberTextFieldState(),
            snackbarHostState = remember { SnackbarHostState() },
            onLoginScreenAction = {}
        )
    }
}
