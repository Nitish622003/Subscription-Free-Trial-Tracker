package com.app.myapplication.ui.theme

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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
private fun interFont(resId: Int, weight: FontWeight): Font = Font(
    resId = resId,
    weight = weight,
    style = FontStyle.Normal
)

private fun manropeFont(resId: Int, weight: FontWeight): Font = Font(
    resId = resId,
    weight = weight,
    style = FontStyle.Normal
)

/** Inter body/label stack (static weights 400–700). */
val InterFamily: FontFamily = FontFamily(
    interFont(R.font.inter_regular, FontWeight.Normal),
    interFont(R.font.inter_medium, FontWeight.Medium),
    interFont(R.font.inter_semibold, FontWeight.SemiBold),
    interFont(R.font.inter_bold, FontWeight.Bold)
)

/** Manrope display stack (static weights 400–800). */
val ManropeFamily: FontFamily = FontFamily(
    manropeFont(R.font.manrope_regular, FontWeight.Normal),
    manropeFont(R.font.manrope_medium, FontWeight.Medium),
    manropeFont(R.font.manrope_semibold, FontWeight.SemiBold),
    manropeFont(R.font.manrope_bold, FontWeight.Bold),
    manropeFont(R.font.manrope_extrabold, FontWeight.ExtraBold)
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

private fun roleDisplay(
    size: TextUnit,
    line: TextUnit,
    weight: FontWeight,
    tracking: TextUnit = 0.sp,
    tabular: Boolean = false
): TextStyle = TextStyle(
    fontFamily = ManropeFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = line,
    letterSpacing = tracking,
    fontFeatureSettings = if (tabular) "tnum" else null
)

private fun roleBody(
    size: TextUnit,
    line: TextUnit,
    weight: FontWeight,
    tracking: TextUnit = 0.sp,
    tabular: Boolean = false
): TextStyle = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = line,
    letterSpacing = tracking,
    fontFeatureSettings = if (tabular) "tnum" else null
)

/**
 * Extended type scale layered over Material 3 typography. All sizes are fixed tokens;
 * screens and components use the semantic roles on [RenewalTypography] and
 * [AutoSizePresets] for bounded scaling.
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
    val figure: TextStyle,
    // Named semantic roles mapped from the Stitch flagship mockups (R1).
    val screenTitle: TextStyle,
    val subScreenTitle: TextStyle,
    val heroFigureWhole: TextStyle,
    val heroFigureDecimal: TextStyle,
    val amountInput: TextStyle,
    val sectionHeading: TextStyle,
    val rowTitle: TextStyle,
    val rowSubtitle: TextStyle,
    val rowAmount: TextStyle,
    val rowMetaBadge: TextStyle,
    val pillText: TextStyle,
    val microBadge: TextStyle,
    val compactCardTitle: TextStyle,
    val compactCardAmount: TextStyle,
    val compactCardMeta: TextStyle,
    val navLabel: TextStyle,
    val fieldLabel: TextStyle,
    val fieldValue: TextStyle,
    val modalTitle: TextStyle,
    val modalBody: TextStyle,
    val buttonLabel: TextStyle
)

val LocalRenewalTypography = staticCompositionLocalOf<RenewalTypography> {
    error("RenewalTypography not provided - wrap content in RenewalsTheme")
}

private fun flagshipTypography(): RenewalTypography = RenewalTypography(
    displayXl = displayStyle(44, 52, FontWeight.Bold, -0.8),
    displayLarge = displayStyle(34, 42, FontWeight.Bold, -0.6),
    displayMedium = displayStyle(28, 36, FontWeight.Bold, -0.45),
    displaySmall = displayStyle(23, 30, FontWeight.SemiBold, -0.3),
    displayItalic = displayStyle(23, 30, FontWeight.SemiBold, -0.3, italic = true),
    headlineLarge = displayStyle(22, 29, FontWeight.SemiBold, -0.3),
    headlineMedium = displayStyle(20, 27, FontWeight.SemiBold, -0.2),
    headlineSmall = displayStyle(17, 23, FontWeight.SemiBold, -0.15),
    titleLarge = displayStyle(16, 22, FontWeight.SemiBold, -0.1),
    titleMedium = displayStyle(15, 20, FontWeight.SemiBold, -0.05),
    titleSmall = displayStyle(14, 19, FontWeight.SemiBold, 0.0),
    bodyLarge = bodyStyle(15, 22, FontWeight.Normal, 0.0),
    bodyMedium = bodyStyle(14, 20, FontWeight.Normal, 0.0),
    bodySmall = bodyStyle(13, 18, FontWeight.Normal, 0.0),
    labelLarge = bodyStyle(14, 20, FontWeight.SemiBold, 0.0),
    labelMedium = bodyStyle(13, 18, FontWeight.SemiBold, 0.0),
    labelSmall = bodyStyle(12, 16, FontWeight.Medium, 0.0),
    overline = bodyStyle(11, 15, FontWeight.SemiBold, 0.5),
    money = displayStyle(15, 20, FontWeight.SemiBold, -0.1, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    moneyLarge = displayStyle(24, 30, FontWeight.Bold, -0.35, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    moneyHero = displayStyle(38, 42, FontWeight.ExtraBold, -0.6, family = ManropeFamily)
        .copy(fontFeatureSettings = "tnum"),
    caption = bodyStyle(11, 15, FontWeight.Medium, 0.0),
    figure = bodyStyle(13, 18, FontWeight.Medium, 0.0).copy(fontFeatureSettings = "tnum"),
    screenTitle = roleDisplay(24.sp, 28.sp, FontWeight.Bold, (-0.6).sp),
    subScreenTitle = roleDisplay(20.sp, 24.sp, FontWeight.SemiBold, (-0.4).sp),
    heroFigureWhole = roleDisplay(38.sp, 40.sp, FontWeight.ExtraBold, (-1.4).sp, tabular = true),
    heroFigureDecimal = roleDisplay(24.sp, 28.sp, FontWeight.Bold, (-0.6).sp, tabular = true),
    amountInput = roleDisplay(32.sp, 36.sp, FontWeight.Bold, (-0.8).sp, tabular = true),
    sectionHeading = roleDisplay(13.sp, 18.sp, FontWeight.SemiBold, 0.2.sp),
    rowTitle = roleBody(15.sp, 20.sp, FontWeight.SemiBold, (-0.1).sp),
    rowSubtitle = roleBody(13.sp, 17.sp, FontWeight.Normal, 0.sp),
    rowAmount = roleDisplay(15.sp, 20.sp, FontWeight.SemiBold, (-0.2).sp, tabular = true),
    rowMetaBadge = roleBody(12.sp, 16.sp, FontWeight.Medium, 0.sp, tabular = true),
    pillText = roleBody(12.sp, 15.sp, FontWeight.SemiBold, 0.sp),
    microBadge = roleBody(10.5.sp, 13.sp, FontWeight.SemiBold, 0.1.sp, tabular = true),
    compactCardTitle = roleDisplay(13.sp, 16.sp, FontWeight.SemiBold, (-0.2).sp),
    compactCardAmount = roleDisplay(14.sp, 17.sp, FontWeight.Bold, (-0.3).sp, tabular = true),
    compactCardMeta = roleBody(11.sp, 14.sp, FontWeight.Medium, 0.sp, tabular = true),
    navLabel = roleBody(11.sp, 14.sp, FontWeight.Medium, 0.1.sp),
    fieldLabel = roleBody(12.sp, 16.sp, FontWeight.SemiBold, 0.1.sp),
    fieldValue = roleBody(15.sp, 20.sp, FontWeight.Medium, 0.sp),
    modalTitle = roleDisplay(18.sp, 23.sp, FontWeight.SemiBold, (-0.3).sp),
    modalBody = roleBody(14.sp, 20.sp, FontWeight.Normal, 0.sp),
    buttonLabel = roleBody(14.sp, 18.sp, FontWeight.SemiBold, 0.sp)
)

/** Centralized bounded TextAutoSize presets so screens never duplicate inline sp bounds. */
object AutoSizePresets {
    val compactTitle: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 10.sp,
        maxFontSize = 13.sp,
        stepSize = 0.5.sp
    )
    val compactAmount: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 10.5.sp,
        maxFontSize = 14.sp,
        stepSize = 0.5.sp
    )
    val microBadge: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 8.sp,
        maxFontSize = 10.5.sp,
        stepSize = 0.5.sp
    )
    val screenTitle: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 14.sp,
        maxFontSize = 24.sp,
        stepSize = 0.5.sp
    )
    val subScreenTitle: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 13.sp,
        maxFontSize = 20.sp,
        stepSize = 0.5.sp
    )
    val pill: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 9.sp,
        maxFontSize = 12.sp,
        stepSize = 0.5.sp
    )
    val navLabel: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 9.sp,
        maxFontSize = 11.sp,
        stepSize = 0.5.sp
    )
    val chartAxis: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 8.5.sp,
        maxFontSize = 12.sp,
        stepSize = 0.5.sp
    )
    val rowTitle: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 11.sp,
        maxFontSize = 15.sp,
        stepSize = 0.5.sp
    )
    val rowTrailing: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 10.sp,
        maxFontSize = 13.sp,
        stepSize = 0.5.sp
    )
    val modalHighlight: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 16.sp,
        maxFontSize = 22.sp,
        stepSize = 0.5.sp
    )
    val button: TextAutoSize = TextAutoSize.StepBased(
        minFontSize = 10.5.sp,
        maxFontSize = 14.sp,
        stepSize = 0.5.sp
    )
}

/** Canonical Inter/Manrope scale for the whole app. */
fun renewalTypography(): RenewalTypography = flagshipTypography()

/** Tabular-figure helper for one-off money styles that are not part of the scale. */
fun TextStyle.withTnum(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Legacy ad-hoc Stitch type helpers. Retained solely for compile compatibility while
 * screens migrate to [RenewalTheme.typography] semantic roles.
 */
object StitchType {
    /** Manrope display style. Sizes are sp tokens mirroring Stitch px values. */
    @Deprecated("Use RenewalTheme.typography semantic roles instead")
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
    @Deprecated("Use RenewalTheme.typography semantic roles instead")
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
