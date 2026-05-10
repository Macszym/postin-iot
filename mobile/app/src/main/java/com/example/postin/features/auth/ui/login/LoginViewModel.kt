package com.example.postin.features.auth.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.core.common.Result
import com.example.postin.features.auth.domain.usecase.LoginUseCase
import com.example.postin.features.auth.ui.login.mapper.asUiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginState())
    val loginState = _loginState.asStateFlow()

    private val _uiEvents = Channel<LoginScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    val emailState = TextFieldState("adam@szlosarczyk.com")
    val passwordState = TextFieldState("adam12345")

    fun onLoginScreenAction(action: LoginScreenAction) {
        when (action) {
            is LoginScreenAction.SignInClicked -> login()
            else -> Unit
        }
    }

    private fun login() {
        _loginState.update {
            it.copy(isLoggingIn = true)
        }
        viewModelScope.launch {
            when (val loginResult =
                loginUseCase(emailState.text.toString(), passwordState.text.toString())) {
                is Result.Success -> {
                    _uiEvents.send(LoginScreenEffect.LoginSuccess)
                }

                is Result.Error -> {
                    _uiEvents.send(LoginScreenEffect.ShowSnackbar(loginResult.error.asUiText()))
                }
            }
            _loginState.update {
                it.copy(isLoggingIn = false)
            }
        }
    }
}