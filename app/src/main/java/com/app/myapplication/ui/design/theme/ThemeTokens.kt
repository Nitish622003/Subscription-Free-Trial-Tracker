package com.app.myapplication.ui.design.theme

/**
 * Complete semantic token set for one theme + accent + light/dark mode.
 * Every color is ARGB packed in a Long so widget and notification code can read the
 * same palette without Compose runtime dependencies.
 */
data class ThemeTokens(
    val isDark: Boolean,
    val background: Long,
    val surface: Long,
    val surfaceHigh: Long,
    val inset: Long,
    val onBackground: Long,
    val onSurface: Long,
    val muted: Long,
    val outline: Long,
    val outlineSoft: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val success: Long,
    val onSuccess: Long,
    val successContainer: Long,
    val onSuccessContainer: Long,
    val warning: Long,
    val onWarning: Long,
    val warningContainer: Long,
    val onWarningContainer: Long,
    val error: Long,
    val onError: Long,
    val errorContainer: Long,
    val onErrorContainer: Long,
    val auroraA: Long,
    val auroraB: Long,
    val auroraC: Long,
    val auroraD: Long,
    val heroStart: Long,
    val heroEnd: Long,
    val onHero: Long,
    val onHeroMuted: Long,
    val glowPrimary: Long,
    val glowSecondary: Long,
    val glassTint: Long,
    val glassBorder: Long,
    val glassHighlight: Long,
    val glassAlpha: Float,
    val glassBlurDp: Float,
    val auroraIntensity: Float,
    val scrim: Long,
    val shadowTint: Long,
    val catSubscription: Long,
    val catTrial: Long,
    val catWarranty: Long,
    val catInsurance: Long,
    val catOther: Long,
    val chart: List<Long>
) {
    fun chartAt(index: Int): Long = chart[((index % chart.size) + chart.size) % chart.size]

    fun categoryColor(categoryKey: String): Long = when (categoryKey) {
        "TRIAL" -> catTrial
        "WARRANTY" -> catWarranty
        "INSURANCE" -> catInsurance
        "SUBSCRIPTION" -> catSubscription
        else -> catOther
    }
}

/** Curated palette seed for one mode of a theme. */
internal data class ThemeSpec(
    val background: Long,
    val surface: Long,
    val surfaceHigh: Long,
    val inset: Long,
    val ink: Long,
    val muted: Long,
    val outline: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val tertiary: Long,
    val heroStart: Long,
    val heroEnd: Long,
    val onHero: Long,
    val onHeroMuted: Long,
    val auroraA: Long,
    val auroraB: Long,
    val auroraC: Long,
    val auroraD: Long,
    val catTrial: Long,
    val catWarranty: Long,
    val catInsurance: Long,
    val catOther: Long,
    val chart: List<Long>,
    val glassTint: Long,
    val glassAlpha: Float,
    val glassBorder: Long,
    val glassHighlight: Long,
    val auroraIntensity: Float = if (argbLuminance(background) < 0.4f) 0.55f else 0.5f
)

internal fun ThemeSpec.toTokens(dark: Boolean): ThemeTokens {
    val success = if (dark) 0xFF6FD9A6 else 0xFF157A52
    val warning = if (dark) 0xFFF2C15C else 0xFF9A6400
    val error = if (dark) 0xFFF2B8B5 else 0xFFB3261E
    val secondaryContainer = blendArgb(surface, secondary, if (dark) 0.24f else 0.14f)
    val tertiaryContainer = blendArgb(if (dark) surfaceHigh else background, tertiary, if (dark) 0.26f else 0.16f)
    // Small helper text must stay readable on every opaque surface of the theme.
    val mutedSafe = ensureContrastAll(muted, listOf(background, surface, surfaceHigh), 4.6f)
    val heroMutedSafe = ensureContrastAll(onHeroMuted, listOf(heroStart, heroEnd), 4.6f)
    // Keep the backdrop calm: aurora stops are pulled toward the canvas colour so the
    // animated mesh reads as a soft wash behind content instead of neon blobs.
    val calmMix = if (dark) 0.30f else 0.36f
    val calmA = blendArgb(auroraA, background, calmMix)
    val calmB = blendArgb(auroraB, background, calmMix)
    val calmC = blendArgb(auroraC, background, calmMix)
    val calmD = blendArgb(auroraD, background, calmMix)
    val calmIntensity = (auroraIntensity * 0.78f).coerceIn(0.10f, 0.46f)
    return ThemeTokens(
        isDark = dark,
        background = background,
        surface = surface,
        surfaceHigh = surfaceHigh,
        inset = inset,
        onBackground = ink,
        onSurface = ink,
        muted = mutedSafe,
        outline = outline,
        outlineSoft = blendArgb(outline, background, 0.55f),
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = if (dark) ink else blendArgb(ink, surface, 0.15f),
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = if (dark) ink else blendArgb(ink, tertiary, 0.12f),
        success = success,
        onSuccess = readableOn(success),
        successContainer = blendArgb(background, success, if (dark) 0.26f else 0.15f),
        onSuccessContainer = if (dark) ink else blendArgb(ink, success, 0.1f),
        warning = warning,
        onWarning = readableOn(warning),
        warningContainer = blendArgb(background, warning, if (dark) 0.26f else 0.16f),
        onWarningContainer = if (dark) ink else blendArgb(ink, warning, 0.1f),
        error = error,
        onError = readableOn(error),
        errorContainer = blendArgb(background, error, if (dark) 0.28f else 0.14f),
        onErrorContainer = if (dark) blendArgb(error, 0xFFFFFFFF, 0.72f) else blendArgb(error, 0xFF000000, 0.25f),
        auroraA = calmA,
        auroraB = calmB,
        auroraC = calmC,
        auroraD = calmD,
        heroStart = heroStart,
        heroEnd = heroEnd,
        onHero = onHero,
        onHeroMuted = heroMutedSafe,
        glowPrimary = primary,
        glowSecondary = auroraB,
        glassTint = glassTint,
        glassBorder = glassBorder,
        glassHighlight = glassHighlight,
        glassAlpha = glassAlpha,
        glassBlurDp = if (dark) 26f else 22f,
        auroraIntensity = calmIntensity,
        scrim = if (dark) 0xB3050710 else 0x8A140F17,
        shadowTint = blendArgb(if (dark) 0xFF000000 else primary, 0xFF000000, 0.5f),
        catSubscription = primary,
        catTrial = catTrial,
        catWarranty = catWarranty,
        catInsurance = catInsurance,
        catOther = catOther,
        chart = rampColors(primary, secondary, tertiary, chart)
    )
}

/** One accent's curated tones for a single mode (guaranteed contrast, no runtime guessing). */
internal data class AccentMode(
    val primary: Long,
    val onPrimary: Long,
    val container: Long,
    val onContainer: Long,
    val secondary: Long,
    val tertiary: Long,
    val heroStart: Long,
    val heroEnd: Long,
    val onHero: Long,
    val glow: Long
)

internal data class AccentTones(val light: AccentMode, val dark: AccentMode)

internal fun ThemeTokens.withAccent(accent: AccentId): ThemeTokens {
    if (accent == AccentId.DEFAULT) return this
    val tone = accentTones(accent) ?: return this
    val mode = if (isDark) tone.dark else tone.light
    val secondaryContainer = blendArgb(surface, mode.secondary, if (isDark) 0.24f else 0.14f)
    val tertiaryContainer = blendArgb(if (isDark) surfaceHigh else background, mode.tertiary, if (isDark) 0.26f else 0.16f)
    // Accent swap must also re-tint the surfaces and text families so the whole UI
    // harmonises with the chosen color combination, not just buttons and badges.
    val tintedSurfaceHigh = blendArgb(surfaceHigh, mode.container, if (isDark) 0.24f else 0.18f)
    val tintedInset = blendArgb(inset, mode.container, if (isDark) 0.22f else 0.16f)
    val tintedInk = ensureContrastAll(
        blendArgb(onBackground, mode.primary, if (isDark) 0.18f else 0.15f),
        listOf(background, surface, tintedSurfaceHigh),
        7.0f
    )
    val tintedMuted = ensureContrastAll(
        blendArgb(muted, mode.primary, if (isDark) 0.26f else 0.22f),
        listOf(background, surface, tintedSurfaceHigh),
        4.6f
    )
    val tintedOutline = blendArgb(outline, mode.primary, 0.34f)
    val heroMutedSafe = ensureContrastAll(
        blendArgb(mode.onHero, mode.heroStart, 0.22f),
        listOf(mode.heroStart, mode.heroEnd),
        4.6f
    )
    val auroraTint = if (isDark) 0.34f else 0.30f
    val auroraCalm = if (isDark) 0.18f else 0.24f
    return copy(
        surfaceHigh = tintedSurfaceHigh,
        inset = tintedInset,
        onBackground = tintedInk,
        onSurface = tintedInk,
        muted = tintedMuted,
        outline = tintedOutline,
        outlineSoft = blendArgb(tintedOutline, background, 0.55f),
        primary = mode.primary,
        onPrimary = mode.onPrimary,
        primaryContainer = mode.container,
        onPrimaryContainer = mode.onContainer,
        secondary = mode.secondary,
        onSecondary = readableOn(mode.secondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = if (isDark) tintedInk else blendArgb(tintedInk, surface, 0.15f),
        tertiary = mode.tertiary,
        onTertiary = readableOn(mode.tertiary),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = if (isDark) tintedInk else blendArgb(tintedInk, mode.tertiary, 0.12f),
        heroStart = mode.heroStart,
        heroEnd = mode.heroEnd,
        onHero = mode.onHero,
        onHeroMuted = heroMutedSafe,
        glowPrimary = mode.primary,
        glowSecondary = mode.glow,
        auroraA = blendArgb(blendArgb(auroraA, mode.primary, auroraTint), background, auroraCalm),
        auroraB = blendArgb(blendArgb(auroraB, mode.glow, auroraTint), background, auroraCalm),
        auroraC = blendArgb(blendArgb(auroraC, mode.container, 0.28f), background, auroraCalm),
        auroraD = blendArgb(blendArgb(auroraD, mode.tertiary, 0.28f), background, auroraCalm),
        glassBorder = blendArgb(glassBorder, mode.glow, 0.45f),
        shadowTint = blendArgb(shadowTint, mode.primary, 0.30f),
        catSubscription = mode.primary,
        chart = rampColors(mode.primary, mode.secondary, mode.tertiary, listOf(mode.primary, mode.tertiary) + chart.drop(2))
    )
}

/** Pure registry entry point (no Compose dependencies): used by widget, worker and theme composable. */
object ThemeRegistry {
    fun tokens(themeKey: String?, accentKey: String?, dark: Boolean): ThemeTokens {
        val theme = AppThemeId.fromKey(themeKey)
        val accent = AccentId.fromKey(accentKey)
        return paletteFor(theme, dark).withAccent(accent)
    }

    fun primaryArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int =
        tokens(themeKey, accentKey, dark).primary.toInt()

    /** The canonical swatch shown in Theme Studio/pickers: light primary of the theme. */
    fun swatchArgb(theme: AppThemeId, accent: AccentId = AccentId.DEFAULT): Long =
        paletteFor(theme, dark = false).withAccent(accent).primary
}
