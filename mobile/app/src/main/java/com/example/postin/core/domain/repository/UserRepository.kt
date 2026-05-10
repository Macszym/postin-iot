package com.example.postin.core.domain.repository

import com.example.postin.core.common.Result
import com.example.postin.core.model.common.CommonError
import com.example.postin.core.model.common.PostInUser

interface UserRepository {
    suspend fun refreshUser(): Result<PostInUser, CommonError>
}