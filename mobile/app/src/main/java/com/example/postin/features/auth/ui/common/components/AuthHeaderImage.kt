package com.example.postin.features.auth.ui.common.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.example.postin.R
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.transition.LocalSharedTransitionScope
import com.example.postin.core.ui.transition.SharedTransitionKey

@Composable
fun AuthHeaderImage(
    modifier: Modifier = Modifier
) {
    with (LocalSharedTransitionScope.current) {
        Image(
            painter = painterResource(R.drawable.img_auth_header),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = modifier
                .fillMaxWidth()
                .sharedElement(
                    sharedContentState = rememberSharedContentState(key = SharedTransitionKey.AUTH_HEADER),
                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthHeaderImagePreview() {
    PostInPreview {
        AuthHeaderImage()
    }
}
