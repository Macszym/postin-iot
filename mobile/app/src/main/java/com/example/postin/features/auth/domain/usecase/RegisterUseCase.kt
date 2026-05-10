package com.example.postin.features.auth.domain.usecase

import com.example.postin.core.app.state.AppStateHolder
import com.example.postin.core.common.Result
import com.example.postin.core.domain.repository.AuthRepository
import com.example.postin.core.domain.repository.UserRepository
import com.example.postin.core.model.auth.RegisterError

class RegisterUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val appStateHolder: AppStateHolder,
) {

    suspend operator fun invoke(email: String, password: String): Result<Unit, RegisterError> {
        val registerResult = authRepository.register(email, password)
        if (registerResult is Result.Error) {
            return Result.Error(registerResult.error)
        }

        return when (val userResult = userRepository.refreshUser()) {
            is Result.Success -> {
                appStateHolder.setUser(userResult.data)
                Result.Success(Unit)
            }
            is Result.Error -> {
                authRepository.logout()
                Result.Error(RegisterError.Common(userResult.error))
            }
        }
    }
}