package com.example.postin.core.model.common

import com.example.postin.core.common.Error

enum class CommonError : Error {
    RequestTimeout,
    Unauthorized,
    Conflict,
    TooManyRequests,
    NoInternet,
    PayloadTooLarge,
    ServerError,
    Serialization,
    MailboxLimitReached,
    Unknown
}