package com.example.postin.core.designsystem.components.buttons

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.core.designsystem.theme.CornerRadius
import com.example.postin.core.ui.preview.PostInPreview

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PostInButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val size = ButtonDefaults.MediumContainerHeight
    val hapticFeedback = LocalHapticFeedback.current

    Button(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onClick()
        },
        shape = RoundedCornerShape(CornerRadius.pill),
        enabled = enabled,
        modifier = modifier
            .heightIn(size),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
    ) {
        Text(
            text = text,
            style = ButtonDefaults.textStyleFor(size)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PostInButtonPreview() {
    PostInPreview {
        PostInButton(
            text = "",
            onClick = {}
        )
    }
}

