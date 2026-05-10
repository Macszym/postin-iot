package com.example.postin.core.app.state

sealed interface RootState {
    data object Loading : RootState
    data class Ready(val isAuthenticated: Boolean) : RootState
}