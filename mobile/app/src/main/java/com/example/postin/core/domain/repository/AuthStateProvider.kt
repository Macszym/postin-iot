package com.example.postin.core.domain.repository

import kotlinx.coroutines.flow.StateFlow

sealed interface AuthState {
    data object Loading : AuthState
    data object Authenticated : AuthState
    data object Unauthenticated : AuthState
}

interface AuthStateProvider {
    val authState: StateFlow<AuthState>
    val currentUserId: String?
    val currentUserEmail: String?
}
