package com.example.postin.core.model.auth

import com.example.postin.core.common.Error
import com.example.postin.core.model.common.CommonError

sealed interface LoginError: Error {
    data class Common(val error: CommonError): LoginError
    data object InvalidCredentials: LoginError
}
