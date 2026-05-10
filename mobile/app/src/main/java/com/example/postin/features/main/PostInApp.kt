package com.example.postin.features.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.core.app.RootViewModel
import com.example.postin.core.app.state.RootState
import com.example.postin.core.designsystem.components.state.PostInLoadingState
import com.example.postin.core.ui.transition.LocalSharedTransitionScope
import com.example.postin.features.auth.navigation.AuthRoute
import com.example.postin.features.dashboard.navigation.DashboardRoute
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PostInApp(
    modifier: Modifier = Modifier,
    rootViewModel: RootViewModel = koinViewModel(),
) {
    val rootState by rootViewModel.rootState.collectAsStateWithLifecycle()

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            Crossfade(
                targetState = rootState,
                modifier = modifier,
            ) { currentState ->
                when (currentState) {
                    is RootState.Loading -> PostInLoadingState()
                    is RootState.Ready -> RootNavigation(
                        startDestination = if (currentState.isAuthenticated) DashboardRoute else AuthRoute.Root
                    )
                }
            }
        }
    }
}
