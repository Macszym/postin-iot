package com.example.postin.features.auth.domain.usecase

import com.example.postin.core.app.state.AppStateHolder
import com.example.postin.core.common.Result
import com.example.postin.core.domain.repository.AuthRepository
import com.example.postin.core.domain.repository.UserRepository
import com.example.postin.core.model.auth.LoginError

class LoginUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val appStateHolder: AppStateHolder,
) {

    suspend operator fun invoke(email: String, password: String): Result<Unit, LoginError> {
        val loginResult = authRepository.login(email, password)
        if (loginResult is Result.Error) {
            return Result.Error(loginResult.error)
        }

        return when (val userResult = userRepository.refreshUser()) {
            is Result.Success -> {
                appStateHolder.setUser(userResult.data)
                Result.Success(Unit)
            }
            is Result.Error -> {
                authRepository.logout()
                Result.Error(LoginError.Common(userResult.error))
            }
        }
    }

}