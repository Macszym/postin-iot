package com.example.postin.core.data.auth.repository

import com.example.postin.core.common.Result
import com.example.postin.core.domain.repository.AuthRepository
import com.example.postin.core.model.auth.LoginError
import com.example.postin.core.model.auth.RegisterError
import com.example.postin.core.model.common.CommonError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val auth: FirebaseAuth
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<Unit, LoginError> {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            Result.Success(Unit)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.Error(LoginError.InvalidCredentials)
        } catch (e: Exception) {
            Result.Error(LoginError.Common(e.toCommonError()))
        }
    }

    override suspend fun register(email: String, password: String): Result<Unit, RegisterError> {
        return try {
            auth.createUserWithEmailAndPassword(email, password).await()
            Result.Success(Unit)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.Error(RegisterError.EmailAlreadyUsed)
        } catch (e: Exception) {
            Result.Error(RegisterError.Common(e.toCommonError()))
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }

    private fun Exception.toCommonError(): CommonError {
        return when {
            message?.contains("network", ignoreCase = true) == true -> CommonError.NoInternet
            message?.contains("timeout", ignoreCase = true) == true -> CommonError.RequestTimeout
            else -> CommonError.Unknown
        }
    }
}
