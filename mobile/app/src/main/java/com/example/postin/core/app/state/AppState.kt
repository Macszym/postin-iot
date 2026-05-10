package com.example.postin.core.app.state

import com.example.postin.core.model.common.PostInUser

data class AppState(
    val isLoading: Boolean = true,
    val user: PostInUser? = null,
)