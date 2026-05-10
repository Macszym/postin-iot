package com.example.postin.core.designsystem.components.inputs

import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PostInTextFieldDefaults {

    @Composable
    fun colors(
    ): TextFieldColors {
        return TextFieldDefaults.colors(
            unfocusedContainerColor = colorScheme.surfaceContainerHigh,
            focusedContainerColor = colorScheme.surfaceContainerHigh,

            focusedTextColor = colorScheme.onSurface,
            unfocusedTextColor = colorScheme.onSurfaceVariant,

            cursorColor = colorScheme.primary,

            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
//            unfocusedContainerColor = colors.background,
//            focusedContainerColor = colors.background,
//            disabledContainerColor = colors.background,
//            errorContainerColor = colors.background,
//            focusedIndicatorColor = colors.primary,
//            unfocusedIndicatorColor = colors.textVariant,
//            disabledIndicatorColor = colors.textVariant,
//            errorIndicatorColor = colors.error,
//            unfocusedTextColor = colors.text,
//            focusedTextColor = colors.text,
//            disabledTextColor = colors.text,
//            errorTextColor = colors.error,
//            disabledPlaceholderColor = colors.textVariant,
//            focusedPlaceholderColor = colors.textVariant,
//            unfocusedPlaceholderColor = colors.textVariant,
//            errorPlaceholderColor = colors.error,
//            cursorColor = colors.primary,
//            errorCursorColor = colors.error,
//            selectionColors = TextSelectionColors(
//                handleColor = colors.primary,
//                backgroundColor = colors.primary,
//            ),
        )
    }
}