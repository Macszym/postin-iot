package com.example.postin.core.ui.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.common.CommonError

fun CommonError.asUiText(): UiText = when (this) {
    CommonError.NoInternet -> UiText.StringResource(R.string.error_no_internet)
    CommonError.RequestTimeout -> UiText.StringResource(R.string.error_request_timeout)
    CommonError.TooManyRequests -> UiText.StringResource(R.string.error_too_many_requests)
    CommonError.ServerError -> UiText.StringResource(R.string.error_server)

    CommonError.Conflict,
    CommonError.PayloadTooLarge,
    CommonError.Serialization -> UiText.StringResource(R.string.error_unknown)

    CommonError.Unauthorized -> UiText.StringResource(R.string.error_unknown)

    CommonError.MailboxLimitReached -> UiText.DynamicString(
        "You can have at most 10 mailboxes. Remove a device before adding a new one."
    )

    CommonError.Unknown -> UiText.StringResource(R.string.error_unknown)
}