package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.postin.R
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.ui.preview.PostInPreview

@Composable
fun SuccessAnimation(
    modifier: Modifier = Modifier,
    size: Dp = IconSize.medium,
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.success)
    )
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = 1,
        speed = 0.5f
    )

    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier
            .size(size)
    )
}

@Preview(showBackground = true)
@Composable
private fun SuccessAnimationPreview() {
    PostInPreview {
        SuccessAnimation()
    }
}

