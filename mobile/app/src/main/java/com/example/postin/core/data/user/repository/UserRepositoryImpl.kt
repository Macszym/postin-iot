package com.example.postin.core.data.user.repository

import com.example.postin.core.common.Result
import com.example.postin.core.domain.repository.UserRepository
import com.example.postin.core.model.common.CommonError
import com.example.postin.core.model.common.PostInUser

class UserRepositoryImpl: UserRepository {

    override suspend fun refreshUser(): Result<PostInUser, CommonError> {
        return Result.Success(
            PostInUser(
                id = 1,
                email = "john.mckinley@examplepetstore.com",
                firstName = "Adam"
            )
        )
    }

}