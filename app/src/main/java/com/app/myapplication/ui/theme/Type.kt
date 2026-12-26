package com.app.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.app.myapplication.R

/**
 * Layer 1 typography for the Flagship design language:
 *  - Inter (400/500/600/700) for body, labels and numbers.
 *  - Manrope (600/700/800) for display titles, service names and money.
 * Money roles pin tabular figures (`tnum`) so live amounts never jitter.
 */
@OptIn(ExperimentalTextApi::class)
private fun interFont(weight: FontWeight, italic: Boolean = false): Font {
    val settings = buildList {
        add(FontVariation.weight(weight.weight))
        if (italic) add(FontVariation.italic(1f))
    }.toTypedArray()
    return Font(
        resId = R.font.inter_variable,
        weight = weight,
        style = if (italic) FontStyle.Italic else FontStyle.Normal,
        variationSettings = FontVariation.Settings(*settings)
    )
}

@OptIn(ExperimentalTextApi::class)
private fun manropeFont(weight: FontWeight): Font = Font(
    resId = R.font.manrope_variable,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

/** Inter body/label stack (roman + italic, weights 400–800). */
val InterFamily: FontFamily = FontFamily(
    interFont(FontWeight.Normal),
    interFont(FontWeight.Medium),
    interFont(FontWeight.SemiBold),
    interFont(FontWeight.Bold),
    interFont(FontWeight.ExtraBold),
    interFont(FontWeight.Normal, italic = true),
    interFont(FontWeight.Medium, italic = true),
    interFont(FontWeight.SemiBold, italic = true),
    interFont(FontWeight.Bold, italic = true)
)

/** Manrope display stack (weights 400–800). */
val ManropeFamily: FontFamily = FontFamily(
    manropeFont(FontWeight.Normal),
    manropeFont(FontWeight.Medium),
    manropeFont(FontWeight.SemiBold),
    manropeFont(FontWeight.Bold),
    manropeFont(FontWeight.ExtraBold)
)

private fun displayStyle(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: Double = 0.0,
    italic: Boolean = false,
    family: FontFamily = ManropeFamily
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

private fun bodyStyle(
    size: Int,
    line: Int,
    weight: FontWeight = FontWeight.Normal,
    tracking: Double = 0.0
): TextStyle = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

/**
 * Extended type scale layered over Material 3 typography. All sizes are fixed tokens;
 * screens use these roles or [StitchType] for one-off Stitch sizes.
 */
@Immutable
data class RenewalTypography(
    val displayXl: TextStyle,
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val displaySmall: TextStyle,
    val displayItalic: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
    val overline: TextStyle,
    val money: TextStyle,
    val moneyLarge: TextStyle,
    val moneyHero: TextStyle,
    val caption: TextStyle,
    val figure: TextStyle
)

val LocalRenewalTypography = staticCompositionLocalOf<RenewalTypography> {
    error("RenewalTypography not provided - wrap content in RenewalsTheme")
}

private fun flagshipTypography(): RenewalTypography = RenewalTypography(
    displayXl = displayStyle(44, 52, FontWeight.ExtraBold, -1.4),
    displayLarge = displayStyle(38, 46, FontWeight.ExtraBold, -1.1),
    displayMedium = displayStyle(32, 40, FontWeight.ExtraBold, -0.8),
    displaySmall = displayStyle(26, 34, FontWeight.ExtraBold, -0.5),
    displayItalic = displayStyle(26, 34, FontWeight.Bold, -0.5, italic = true),
    headlineLarge = displayStyle(24, 32, FontWeight.Bold, -0.4),
    headlineMedium = displayStyle(22, 29, FontWeight.ExtraBold, -0.3),
    headlineSmall = displayStyle(18, 24, FontWeight.Bold, -0.2),
    titleLarge = displayStyle(16, 22, FontWeight.Bold, -0.1),
    titleMedium = displayStyle(15, 20, FontWeight.Bold, -0.05),
    titleSmall = displayStyle(14, 19, FontWeight.Bold, 0.0),
    bodyLarge = bodyStyle(15, 22, FontWeight.Normal, 0.0),
    bodyMedium = bodyStyle(14, 21, FontWeight.Normal, 0.0),
    bodySmall = bodyStyle(13, 19, FontWeight.Normal, 0.0),
    labelLarge = bodyStyle(14, 20, FontWeight.SemiBold, 0.0),
    labelMedium = bodyStyle(13, 18, FontWeight.SemiBold, 0.0),
    labelSmall = bodyStyle(12, 16, FontWeight.SemiBold, 0.0),
    overline = bodyStyle(11, 15, FontWeight.Bold, 0.8),
    money = displayStyle(15, 20, FontWeight.Bold, -0.1, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    moneyLarge = displayStyle(24, 30, FontWeight.ExtraBold, -0.5, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    moneyHero = displayStyle(38, 42, FontWeight.ExtraBold, -1.1, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    caption = bodyStyle(11, 15, FontWeight.Medium, 0.0),
    figure = bodyStyle(13, 18, FontWeight.Medium, 0.0).copy(fontFeatureSettings = "tnum")
)

/** Canonical Inter/Manrope scale for the whole app. */
fun renewalTypography(): RenewalTypography = flagshipTypography()

/** Tabular-figure helper for one-off money styles that are not part of the scale. */
fun TextStyle.withTnum(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * One-off Stitch type helpers. The reference HTML uses arbitrary px sizes
 * (11/11.5/12/12.5/13/13.5/14/14.5/15/17/18/20/24/26/28/30/36/38). These factories keep
 * those sizes consistent with the two-family system so screens never hand-roll fonts.
 */
object StitchType {
    /** Manrope display style. Sizes are sp tokens mirroring Stitch px values. */
    fun display(
        size: TextUnit,
        weight: FontWeight = FontWeight.Bold,
        lineHeight: TextUnit = (size.value * 1.32f).sp,
        tracking: TextUnit = (-0.15).sp,
        tabular: Boolean = false
    ): TextStyle = TextStyle(
        fontFamily = ManropeFamily,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        fontFeatureSettings = if (tabular) "tnum" else null
    )

    /** Inter body/label style. */
    fun sans(
        size: TextUnit,
        weight: FontWeight = FontWeight.Normal,
        lineHeight: TextUnit = (size.value * 1.42f).sp,
        tracking: TextUnit = 0.sp,
        tabular: Boolean = false
    ): TextStyle = TextStyle(
        fontFamily = InterFamily,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        fontFeatureSettings = if (tabular) "tnum" else null
    )
}

/** Maps all 15 Material 3 Typography roles onto the Flagship scale. */
fun RenewalTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = displayXl,
    displayMedium = displayLarge,
    displaySmall = displayMedium,
    headlineLarge = headlineLarge,
    headlineMedium = headlineMedium,
    headlineSmall = headlineSmall,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall
)
