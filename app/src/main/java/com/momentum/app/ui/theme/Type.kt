package com.momentum.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.momentum.app.R

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: FontWeight) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/**
 * Plus Jakarta Sans (SIL OFL 1.1): one family for everything. Its open, slightly rounded
 * letterforms stay legible at small sizes and look confident at large ones.
 */
val MomentumFontFamily = FontFamily(
    jakarta(FontWeight.Normal),
    jakarta(FontWeight.Medium),
    jakarta(FontWeight.SemiBold),
    jakarta(FontWeight.Bold),
    jakarta(FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = MomentumFontFamily,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
)

/**
 * App-wide type scale. Hierarchy comes from weight and size, with tighter tracking as type
 * gets larger; body text is never lighter than Normal or smaller than 13sp.
 */
val MomentumTypography = Typography(
    displayLarge = style(44, FontWeight.ExtraBold, 50, -1.2),
    displayMedium = style(36, FontWeight.ExtraBold, 42, -1.0),
    displaySmall = style(30, FontWeight.ExtraBold, 36, -0.8),
    headlineLarge = style(28, FontWeight.ExtraBold, 34, -0.7),
    headlineMedium = style(22, FontWeight.Bold, 28, -0.4),
    headlineSmall = style(20, FontWeight.Bold, 26, -0.3),
    titleLarge = style(18, FontWeight.Bold, 24, -0.2),
    titleMedium = style(16, FontWeight.SemiBold, 22, -0.1),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 21),
    bodySmall = style(13, FontWeight.Normal, 18),
    labelLarge = style(14, FontWeight.SemiBold, 20),
    labelMedium = style(13, FontWeight.Medium, 18),
    labelSmall = style(12, FontWeight.Medium, 16, 0.1),
)
