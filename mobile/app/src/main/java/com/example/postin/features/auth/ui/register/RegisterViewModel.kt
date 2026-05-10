package com.example.postin.features.auth.ui.register

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.core.common.Error
import com.example.postin.core.common.Result
import com.example.postin.core.common.UiText
import com.example.postin.core.model.auth.RegisterError
import com.example.postin.features.auth.domain.usecase.RegisterUseCase
import com.example.postin.features.auth.domain.usecase.ValidateEmailUseCase
import com.example.postin.features.auth.domain.usecase.ValidatePasswordUseCase
import com.example.postin.features.auth.ui.register.mapper.asUiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val validateEmailUseCase: ValidateEmailUseCase,
    private val validatePasswordUseCase: ValidatePasswordUseCase,
    private val registerUseCase: RegisterUseCase,
) : ViewModel() {

    private val _registerState = MutableStateFlow(RegisterState())
    val registerState = _registerState.asStateFlow()

    private val _uiEvents = Channel<RegisterScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    val firstNameState = TextFieldState("Adam")
    val emailState = TextFieldState("adam@szlosarczyk.com")
    val passwordState = TextFieldState("adam12345")

    init {
        observeEmail()
        observePassword()
    }

    private fun observeEmail() {
        viewModelScope.launch {
            snapshotFlow { emailState.text }
                .collect {
                    if (_registerState.value.emailIsDirty) {
                        validateEmail()
                    }
                }
        }
    }

    private fun observePassword() {
        viewModelScope.launch {
            snapshotFlow { passwordState.text }
                .collect {
                    if (_registerState.value.passwordIsDirty) {
                        validatePassword()
                    }
                }
        }
    }

    fun onRegisterScreenAction(action: RegisterScreenAction) {
        when (action) {
            is RegisterScreenAction.SignUpClicked -> register()
            is RegisterScreenAction.ValidateEmail -> validateEmail()
            is RegisterScreenAction.ValidatePassword -> validatePassword()
            is RegisterScreenAction.ValidateEmailOnBlur -> onEmailBlur()
            is RegisterScreenAction.ValidatePasswordOnBlur -> onPasswordBlur()
            is RegisterScreenAction.NavigateToLogin -> return
        }
    }

    private fun validateForm() {
        validateEmail()
        validatePassword()
        _registerState.update {
            it.copy(
                emailIsDirty = it.emailError != null,
                passwordIsDirty = it.passwordError != null,
            )
        }
    }

    private fun register() {
        validateForm()
        if (_registerState.value.hasAnyErrors) {
            return
        }

        _registerState.update {
            it.copy(isRegistering = true)
        }
        viewModelScope.launch {
            val firstName = firstNameState.text.toString()
            val email = emailState.text.toString()
            val password = passwordState.text.toString()
            when (val registerResult = registerUseCase(email, password)) {
                is com.example.postin.core.common.Result.Success -> {
                    _uiEvents.send(RegisterScreenEffect.RegisterSuccess)
                }
                is Result.Error -> {
                    when (registerResult.error) {
                        RegisterError.EmailAlreadyUsed -> {
                            _registerState.update {
                                it.copy(
                                    emailError = registerResult.error.asUiText(),
                                    emailIsDirty = true,
                                )
                            }
                        }
                        else -> _uiEvents.send(RegisterScreenEffect.ShowSnackbar(registerResult.error.asUiText()))
                    }
                }
            }
            _registerState.update {
                it.copy(isRegistering = false)
            }
        }
    }

    private fun validateEmail() {
        validate(
            validation = { validateEmailUseCase(emailState.text.toString()) },
            errorMapper = { it.asUiText() },
            stateUpdate = { state, error -> state.copy(emailError = error) }
        )
    }

    private fun validatePassword() {
        validate(
            validation = { validatePasswordUseCase(passwordState.text.toString()) },
            errorMapper = { it.asUiText() },
            stateUpdate = { state, error -> state.copy(passwordError = error) }
        )
    }

    private fun onEmailBlur() {
        validateEmail()
        _registerState.update { state ->
            state.copy(
                emailIsDirty = state.emailError != null
            )
        }
    }

    private fun onPasswordBlur() {
        validatePassword()
        _registerState.update { state ->
            state.copy(
                passwordIsDirty = state.passwordError != null
            )
        }
    }

    private fun <E : Error> validate(
        validation: () -> Result<Unit, E>,
        errorMapper: (E) -> UiText,
        stateUpdate: (RegisterState, UiText?) -> RegisterState
    ) {
        val result = validation()
        val error = when (result) {
            is Result.Success -> null
            is Result.Error -> errorMapper(result.error)
        }
        _registerState.value = stateUpdate(_registerState.value, error)
    }
}