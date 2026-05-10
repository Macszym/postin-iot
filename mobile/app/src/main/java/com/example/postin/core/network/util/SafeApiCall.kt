package com.example.postin.core.network.util

import com.example.postin.core.common.Error
import com.example.postin.core.common.Result
import com.example.postin.core.model.common.CommonError
import io.ktor.client.statement.HttpResponse
import kotlinx.serialization.SerializationException
import java.nio.channels.UnresolvedAddressException

suspend fun <T, E : Error> safeApiCall(
    call: suspend () -> HttpResponse,
    successBodyParser: suspend (HttpResponse) -> T,
    customErrorMappers: Map<Int, suspend (HttpResponse) -> E?> = emptyMap(),
    wrapCommon: (CommonError) -> E
): Result<T, E> {
    val response = try {
        call()
    } catch (e: UnresolvedAddressException) {
        return Result.Error(wrapCommon(CommonError.NoInternet))
    } catch (e: SerializationException) {
        return Result.Error(wrapCommon(CommonError.Serialization))
    } catch (e: Exception) {
        return Result.Error(wrapCommon(CommonError.Unknown))
    }

    return when (response.status.value) {
        in 200..299 -> {
            Result.Success(successBodyParser(response))
        }
        in 500..599 -> {
            Result.Error(error = wrapCommon(CommonError.ServerError))
        }
        else -> {
            val mapper = customErrorMappers[response.status.value]
            val custom = mapper?.invoke(response)

            if (custom != null) {
                Result.Error(error = custom)
            } else {
                val commonError = when (response.status.value) {
                    401 -> CommonError.Unauthorized
                    408 -> CommonError.RequestTimeout
                    429 -> CommonError.TooManyRequests
                    else -> CommonError.Unknown
                }
                Result.Error(error = wrapCommon(commonError))
            }
        }
    }
}