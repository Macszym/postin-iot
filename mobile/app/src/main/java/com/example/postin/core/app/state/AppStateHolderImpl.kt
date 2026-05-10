package com.example.postin.core.app.state

import com.example.postin.core.model.common.PostInUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class AppStateHolderImpl(): AppStateHolder {

    private val _appState = MutableStateFlow(AppState())
    override val appState: StateFlow<AppState> = _appState

    override fun setIsLoading(isLoading: Boolean) {
        _appState.update {
            it.copy(isLoading = isLoading)
        }
    }

    override fun setUser(user: PostInUser?) {
        _appState.update {
            it.copy(user = user)
        }
    }

}