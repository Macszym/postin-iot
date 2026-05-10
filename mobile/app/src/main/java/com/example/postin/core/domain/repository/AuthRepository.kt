package com.example.postin.core.domain.repository

import com.example.postin.core.common.Result
import com.example.postin.core.model.auth.LoginError
import com.example.postin.core.model.auth.RegisterError

interface AuthRepository {

    suspend fun login(email: String, password: String): Result<Unit, LoginError>

    suspend fun register(email: String, password: String): Result<Unit, RegisterError>

    suspend fun logout()

}