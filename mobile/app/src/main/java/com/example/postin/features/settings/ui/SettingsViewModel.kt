package com.example.postin.features.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postin.core.app.state.AppStateHolder
import com.example.postin.core.domain.repository.AuthRepository
import com.example.postin.core.domain.repository.AuthStateProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val appStateHolder: AppStateHolder,
    private val authStateProvider: AuthStateProvider,
) : ViewModel() {

    private val _settingsState = MutableStateFlow(SettingsState())
    val settingsState = _settingsState.asStateFlow()

    private val _uiEvents = Channel<SettingsScreenEffect>()
    val uiEvents = _uiEvents.receiveAsFlow()

    init {
        loadUserInfo()
    }

    private fun loadUserInfo() {
        _settingsState.update {
            it.copy(
                userEmail = authStateProvider.currentUserEmail ?: "",
            )
        }
    }

    fun onSettingsScreenAction(action: SettingsScreenAction) {
        when (action) {
            is SettingsScreenAction.Dismiss -> Unit
            is SettingsScreenAction.ToggleNotifications -> toggleNotifications()
            is SettingsScreenAction.Logout -> logout()
        }
    }

    private fun toggleNotifications() {
        _settingsState.update {
            it.copy(notificationsEnabled = !it.notificationsEnabled)
        }
    }

    private fun logout() {
        _settingsState.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch {
            authRepository.logout()
            appStateHolder.setUser(null)
            _uiEvents.send(SettingsScreenEffect.LogoutSuccess)
        }
    }

}
