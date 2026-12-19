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

val DisplayFontFamily: FontFamily by lazy {
    FontFamily(
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_variable, weight = FontWeight.Normal, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_variable, weight = FontWeight.Medium, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_variable, weight = FontWeight.SemiBold, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_variable, weight = FontWeight.Bold, style = FontStyle.Normal),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_italic_variable, weight = FontWeight.Normal, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_italic_variable, weight = FontWeight.Medium, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_italic_variable, weight = FontWeight.SemiBold, style = FontStyle.Italic),
        androidx.compose.ui.text.font.Font(resId = R.font.fraunces_italic_variable, weight = FontWeight.Bold, style = FontStyle.Italic)
    )
}

private fun textStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Float = 0f,
    family: FontFamily = AppFontFamily
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

/** Tabular-numeral styles for aligned currency figures across cards and hero summaries. */
val MoneyTextStyle: TextStyle = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.4).sp,
    fontFeatureSettings = "tnum"
)

val HeroMoneyTextStyle: TextStyle = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 38.sp,
    lineHeight = 44.sp,
    letterSpacing = (-0.8).sp,
    fontFeatureSettings = "tnum"
)

val Typography = Typography(
    displaySmall = textStyle(34, 40, FontWeight.SemiBold, -0.4f, DisplayFontFamily),
    headlineLarge = textStyle(30, 38, FontWeight.SemiBold, -0.35f, DisplayFontFamily),
    headlineMedium = textStyle(26, 34, FontWeight.Bold, -0.3f, DisplayFontFamily),
    headlineSmall = textStyle(22, 29, FontWeight.SemiBold, -0.2f, DisplayFontFamily),
    titleLarge = textStyle(18, 24, FontWeight.SemiBold, -0.2f, AppFontFamily),
    titleMedium = textStyle(16, 22, FontWeight.SemiBold, -0.1f, AppFontFamily),
    titleSmall = textStyle(14, 20, FontWeight.SemiBold),
    bodyLarge = textStyle(16, 24),
    bodyMedium = textStyle(14, 21),
    bodySmall = textStyle(13, 18),
    labelLarge = textStyle(14, 20, FontWeight.SemiBold),
    labelMedium = textStyle(12, 16, FontWeight.Medium, 0.3f),
    labelSmall = textStyle(11, 15, FontWeight.Medium, 0.5f)
)
