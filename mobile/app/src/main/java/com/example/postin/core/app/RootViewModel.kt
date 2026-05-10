package com.example.postin.core.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.core.app.state.RootState
import com.example.postin.core.domain.repository.AuthState
import com.example.postin.core.domain.repository.AuthStateProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RootViewModel(
    private val authStateProvider: AuthStateProvider,
) : ViewModel() {

    private val _rootState = MutableStateFlow<RootState>(RootState.Loading)
    val rootState = _rootState.asStateFlow()

    init {
        observeAuthState()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            authStateProvider.authState.collect { authState ->
                _rootState.value = when (authState) {
                    is AuthState.Loading -> RootState.Loading
                    is AuthState.Authenticated -> RootState.Ready(isAuthenticated = true)
                    is AuthState.Unauthenticated -> RootState.Ready(isAuthenticated = false)
                }
            }
        }
    }
}
