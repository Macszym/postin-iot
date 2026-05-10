package com.example.postin.features.provisioning.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.ImageSize
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProofOfPossessionStep(
    isProcessing: Boolean,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val popTextState = rememberTextFieldState("123456")
    val transition = rememberInfiniteTransition(label = "pop_key_anim")
    val rotation by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "key_rotation"
    )
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "key_scale"
    )
    val iconModifier = Modifier
        .size(ImageSize.large)
        .graphicsLayer {
            if (isProcessing) {
                rotationZ = rotation
                scaleX = scale
                scaleY = scale
            }
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier
                .imePadding()
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_key),
                tint = colorScheme.primary,
                contentDescription = null,
                modifier = iconModifier,
            )
            OutlinedTextField(
                state = popTextState,
                label = {
                    Text(
                        text = "Proof of possession",
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            PostInButton(
                text = "Submit",
                enabled = !isProcessing,
                onClick = {
                    onSubmit(popTextState.text.toString())
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

class IsProcessingParameterProvider: PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean>
        get() = sequenceOf(true, false)
}
        
@Preview(showBackground = true)
@Composable
private fun ProofOfPosessionStepPreview(
    @PreviewParameter(IsProcessingParameterProvider::class) isProcessing: Boolean
) {
    PostInPreview {
        ProofOfPossessionStep(
            isProcessing = isProcessing,
            onSubmit = {}
        )
    }
}
