package com.example.postin.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.postin.R

val PoppinsFontFamily @Composable get() = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_italic, FontWeight.Normal, FontStyle.Italic)
)

val InterFontFamily @Composable get() = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_italic, FontWeight.Normal, FontStyle.Italic),
)

val baseline = Typography()

val AppTypography: Typography @Composable get() = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = PoppinsFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = PoppinsFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = PoppinsFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = PoppinsFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = PoppinsFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = PoppinsFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = PoppinsFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = PoppinsFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = PoppinsFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = InterFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = InterFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = InterFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = InterFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = InterFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = InterFontFamily),
)