package com.example.postin.core.designsystem.components.skeleton

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.ui.util.shimmerEffect

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(CornerRadius.sm),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .shimmerEffect(
                baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                highlightColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
    )
}

@Preview(showBackground = true)
@Composable
private fun SkeletonBoxPreview() {
    PostInTheme {
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}
