package com.example.postin.core.app.state

import com.example.postin.core.model.common.PostInUser
import kotlinx.coroutines.flow.StateFlow

interface AppStateHolder {

    val appState: StateFlow<AppState>

    fun setUser(user: PostInUser?)

    fun setIsLoading(isLoading: Boolean)

}