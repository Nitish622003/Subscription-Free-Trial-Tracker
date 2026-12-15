package com.app.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.app.myapplication.R

val AppFontFamily: FontFamily by lazy {
    FontFamily(
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_variable, weight = FontWeight.Normal, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_variable, weight = FontWeight.Medium, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_variable, weight = FontWeight.SemiBold, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_variable, weight = FontWeight.Bold, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_variable, weight = FontWeight.ExtraBold, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_italic_variable, weight = FontWeight.Normal, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_italic_variable, weight = FontWeight.Medium, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_italic_variable, weight = FontWeight.SemiBold, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_italic_variable, weight = FontWeight.Bold, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.plusjakarta_italic_variable, weight = FontWeight.ExtraBold, style = FontStyle.Italic)
    )
}

private fun textStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

val Typography = Typography(
    displaySmall = textStyle(34, 38, FontWeight.SemiBold, -0.3f),
    headlineLarge = textStyle(30, 36, FontWeight.SemiBold, -0.3f),
    headlineMedium = textStyle(26, 32, FontWeight.Bold, -0.3f),
    headlineSmall = textStyle(22, 28, FontWeight.SemiBold, -0.2f),
    titleLarge = textStyle(20, 26, FontWeight.SemiBold, -0.2f),
    titleMedium = textStyle(16, 22, FontWeight.SemiBold),
    titleSmall = textStyle(14, 20, FontWeight.SemiBold),
    bodyLarge = textStyle(16, 24),
    bodyMedium = textStyle(14, 21),
    bodySmall = textStyle(13, 18),
    labelLarge = textStyle(14, 20, FontWeight.SemiBold),
    labelMedium = textStyle(12, 16, FontWeight.Medium, 0.4f),
    labelSmall = textStyle(11, 16, FontWeight.Medium, 0.6f)
)
