package com.example.postin.core.model.auth

import com.example.postin.core.common.Error
import com.example.postin.core.model.common.CommonError

sealed interface RegisterError: Error {
    data class Common(val error: CommonError): RegisterError
    data object EmailAlreadyUsed: RegisterError
}