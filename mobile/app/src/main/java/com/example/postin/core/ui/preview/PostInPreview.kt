package com.example.postin.core.ui.preview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.ui.transition.LocalSharedTransitionScope

@Composable
fun PostInPreview(
    content: @Composable () -> Unit,
) {
    PostInTheme {
        SharedTransitionLayout {
            AnimatedContent(targetState = true) { state ->
                CompositionLocalProvider(
                    LocalSharedTransitionScope provides this@SharedTransitionLayout,
                    LocalNavAnimatedContentScope provides this@AnimatedContent,
                ) {
                    if (state) {
                        content()
                    }
                }
            }
        }
    }
}