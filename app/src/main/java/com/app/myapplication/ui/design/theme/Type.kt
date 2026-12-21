package com.app.myapplication.ui.design.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.app.myapplication.R

/**
 * One bundled universal typeface for the whole app: Plus Jakarta Sans (variable, roman + italic).
 * Every theme and surface effect shares the same family so hierarchy is expressed only through
 * size, weight and tracking. Line-heights are intentionally roomy (~1.35-1.5x) so multi-line
 * copy, labels and amounts never feel cramped.
 */
@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: FontWeight, italic: Boolean = false): Font {
    val settings = buildList {
        add(FontVariation.weight(weight.weight))
        if (italic) add(FontVariation.italic(1f))
    }.toTypedArray()
    return Font(
        resId = if (italic) R.font.plusjakarta_italic_variable else R.font.plusjakarta_variable,
        weight = weight,
        style = if (italic) FontStyle.Italic else FontStyle.Normal,
        variationSettings = FontVariation.Settings(*settings)
    )
}

/** Shared Plus Jakarta Sans stack (roman + italic, all weights used by the scale). */
val PlusJakartaFamily: FontFamily = FontFamily(
    jakarta(FontWeight.Light),
    jakarta(FontWeight.Normal),
    jakarta(FontWeight.Medium),
    jakarta(FontWeight.SemiBold),
    jakarta(FontWeight.Bold),
    jakarta(FontWeight.ExtraBold),
    jakarta(FontWeight.Light, italic = true),
    jakarta(FontWeight.Normal, italic = true),
    jakarta(FontWeight.Medium, italic = true),
    jakarta(FontWeight.SemiBold, italic = true),
    jakarta(FontWeight.Bold, italic = true),
    jakarta(FontWeight.ExtraBold, italic = true)
)

private fun jakartaStyle(
    size: Int,
    line: Int,
    weight: FontWeight = FontWeight.Normal,
    tracking: Double = 0.0,
    italic: Boolean = false
): TextStyle = TextStyle(
    fontFamily = PlusJakartaFamily,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

private fun jakartaTypography(): AppTypography = AppTypography(
    displayXl = jakartaStyle(44, 54, FontWeight.ExtraBold, -1.2),
    displayLarge = jakartaStyle(38, 48, FontWeight.Bold, -1.0),
    displayMedium = jakartaStyle(32, 42, FontWeight.Bold, -0.8),
    displaySmall = jakartaStyle(27, 36, FontWeight.Bold, -0.5),
    displayItalic = jakartaStyle(27, 36, FontWeight.Bold, -0.5, italic = true),
    headlineLarge = jakartaStyle(23, 32, FontWeight.SemiBold, -0.35),
    headlineMedium = jakartaStyle(20, 29, FontWeight.SemiBold, -0.25),
    headlineSmall = jakartaStyle(18, 27, FontWeight.SemiBold, -0.15),
    titleLarge = jakartaStyle(18, 27, FontWeight.SemiBold, -0.2),
    titleMedium = jakartaStyle(16, 25, FontWeight.SemiBold, -0.1),
    titleSmall = jakartaStyle(15, 23, FontWeight.SemiBold, 0.0),
    bodyLarge = jakartaStyle(16, 25, FontWeight.Medium, 0.0),
    bodyMedium = jakartaStyle(14, 22, FontWeight.Medium, 0.05),
    bodySmall = jakartaStyle(13, 21, FontWeight.Medium, 0.08),
    labelLarge = jakartaStyle(15, 22, FontWeight.Bold, 0.05),
    labelMedium = jakartaStyle(13, 20, FontWeight.Bold, 0.1),
    labelSmall = jakartaStyle(12, 18, FontWeight.SemiBold, 0.2),
    overline = jakartaStyle(11, 17, FontWeight.Bold, 1.1),
    money = jakartaStyle(16, 23, FontWeight.Bold, -0.1).copy(fontFeatureSettings = "tnum"),
    moneyLarge = jakartaStyle(24, 32, FontWeight.Bold, -0.4).copy(fontFeatureSettings = "tnum"),
    moneyHero = jakartaStyle(38, 46, FontWeight.ExtraBold, -1.0).copy(fontFeatureSettings = "tnum"),
    caption = jakartaStyle(12, 19, FontWeight.SemiBold, 0.1)
)

/** Every theme shares the same Plus Jakarta Sans scale; [family] is kept for call-site stability. */
@Suppress("UNUSED_PARAMETER")
fun appTypographyFor(family: AppThemeFamily): AppTypography = jakartaTypography()
