package com.example.postin.core.model.auth

import com.example.postin.core.model.common.PostInUser

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(val user: PostInUser): AuthState
}