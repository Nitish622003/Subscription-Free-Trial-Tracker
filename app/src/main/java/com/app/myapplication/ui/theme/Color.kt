package com.app.myapplication.ui.theme

import kotlin.math.roundToInt

/**
 * Layer 1 colour foundation: primitive palette seeds -> semantic token roles -> Material 3.
 *
 * Pure Kotlin (no Android or Compose runtime dependencies) so widgets, notification
 * workers and JVM tests resolve exactly the same ARGB palette as the UI. Compose maps
 * these packed ARGB [Long] values to [androidx.compose.ui.graphics.Color] and Material 3
 * roles at the theme boundary in Theme.kt.
 */

const val ARGB_BLACK: Long = 0xFF000000L
const val ARGB_WHITE: Long = 0xFFFFFFFFL
private const val DARK_INK: Long = 0xFF0B0F14L
private const val STATUS_MIN_CONTRAST: Float = 4.65f
private const val CONTAINER_MIN_CONTRAST: Float = 4.70f
private const val INK_MIN_CONTRAST: Float = 7.2f
private const val MUTED_MIN_CONTRAST: Float = 4.7f
private const val HERO_MAX_LUMINANCE: Float = 0.16f

// ---------------------------------------------------------------------------
// WCAG 2.x colour math (sRGB ARGB packed in Long)
// ---------------------------------------------------------------------------

/** Mixes two opaque ARGB colours, keeping the alpha byte fully opaque. */
fun blendArgb(base: Long, overlay: Long, fraction: Float): Long {
    val f = fraction.coerceIn(0f, 1f)
    fun channel(shift: Int): Long {
        val a = (base ushr shift) and 0xFFL
        val b = (overlay ushr shift) and 0xFFL
        return (a + (b - a) * f).roundToInt().toLong().coerceIn(0L, 255L)
    }
    return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

fun argbLuminance(argb: Long): Float {
    fun lin(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val r = lin(((argb ushr 16) and 0xFFL) / 255f)
    val g = lin(((argb ushr 8) and 0xFFL) / 255f)
    val b = lin((argb and 0xFFL) / 255f)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

/** WCAG contrast ratio between two opaque ARGB colours (1f..21f). */
fun contrastRatio(foreground: Long, background: Long): Float {
    val a = argbLuminance(foreground)
    val b = argbLuminance(background)
    val lighter = kotlin.math.max(a, b)
    val darker = kotlin.math.min(a, b)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Moves [foreground] toward the far end of the lightness scale (black or white,
 * whichever contrasts more with [background]) just far enough to reach [minRatio].
 */
fun ensureContrast(foreground: Long, background: Long, minRatio: Float): Long {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    val target = if (contrastRatio(ARGB_BLACK, background) >= contrastRatio(ARGB_WHITE, background)) {
        ARGB_BLACK
    } else {
        ARGB_WHITE
    }
    var low = 0f
    var high = 1f
    var best = target
    repeat(20) {
        val mid = (low + high) / 2f
        val candidate = blendArgb(foreground, target, mid)
        if (contrastRatio(candidate, background) >= minRatio) {
            best = candidate
            high = mid
        } else {
            low = mid
        }
    }
    return best
}

/** Ensures [foreground] keeps [minRatio] against every supplied background. */
fun ensureContrastAll(foreground: Long, backgrounds: List<Long>, minRatio: Float): Long {
    var result = foreground
    backgrounds.forEach { bg -> result = ensureContrast(result, bg, minRatio) }
    return result
}

/** Picks a high-contrast foreground (near-black or white) for an arbitrary fill. */
fun readableOn(argb: Long): Long =
    if (contrastRatio(ARGB_WHITE, argb) >= contrastRatio(DARK_INK, argb)) ARGB_WHITE else DARK_INK

/**
 * Curated fill + ink pair. Light mode prefers white ink and darkens the fill slightly
 * until AA passes; dark mode prefers dark ink on bright tonal fills. The binary search
 * moves only as far as needed to guarantee [minRatio], preserving the curated hue.
 */
private fun accessiblePair(
    fillSeed: Long,
    preferLightInk: Boolean,
    minRatio: Float = STATUS_MIN_CONTRAST
): Pair<Long, Long> {
    val ink = if (preferLightInk) ARGB_WHITE else DARK_INK
    if (contrastRatio(fillSeed, ink) >= minRatio) return fillSeed to ink
    val target = if (preferLightInk) ARGB_BLACK else ARGB_WHITE
    var low = 0f
    var high = 1f
    var best = target
    repeat(20) {
        val mid = (low + high) / 2f
        val candidate = blendArgb(fillSeed, target, mid)
        if (contrastRatio(candidate, ink) >= minRatio) {
            best = candidate
            high = mid
        } else {
            low = mid
        }
    }
    if (contrastRatio(best, ink) < minRatio) {
        return fillSeed to (if (preferLightInk) DARK_INK else ARGB_WHITE)
    }
    return best to ink
}

/** Caps a hero gradient stop's luminance so light hero text can reach AA on both ends. */
private fun capLuminance(argb: Long, maxLuminance: Float = HERO_MAX_LUMINANCE): Long {
    if (argbLuminance(argb) <= maxLuminance) return argb
    var low = 0f
    var high = 1f
    var best = ARGB_BLACK
    repeat(20) {
        val mid = (low + high) / 2f
        val candidate = blendArgb(argb, ARGB_BLACK, mid)
        if (argbLuminance(candidate) <= maxLuminance) {
            best = candidate
            high = mid
        } else {
            low = mid
        }
    }
    return best
}

/** Sequential chart ramp helper: pads with the theme's own tones if a seed supplies fewer. */
internal fun rampColors(primary: Long, secondary: Long, tertiary: Long, provided: List<Long>): List<Long> {
    val out = ArrayList<Long>(5)
    for (c in provided + listOf(primary, secondary, tertiary, 0xFFD59A2BL, 0xFFE0607FL)) {
        if (out.none { it == c }) out.add(c)
        if (out.size == 5) break
    }
    return out
}

// ---------------------------------------------------------------------------
// Persisted key enums + effect treatment collapse
// ---------------------------------------------------------------------------

/** The 9 persisted theme keys. Unknown/blank keys fall back to SAGE. */
enum class ThemeKey(val key: String) {
    SAGE("sage"),
    OCEAN("ocean"),
    CLAY("clay"),
    FOREST("forest"),
    SAND("sand"),
    MIDNIGHT("midnight"),
    ROSE("rose"),
    MONO("mono"),
    CUPERTINO("cupertino");

    companion object {
        fun fromKey(key: String?): ThemeKey = entries.firstOrNull { it.key == key } ?: SAGE
    }
}

/** The 11 persisted accent keys. Unknown/blank keys fall back to DEFAULT. */
enum class AccentKey(val key: String) {
    DEFAULT("default"),
    MINT("mint"),
    CYAN("cyan"),
    COBALT("cobalt"),
    VIOLET("violet"),
    MAGENTA("magenta"),
    ROSE("rose"),
    CORAL("coral"),
    AMBER("amber"),
    LIME("lime"),
    MONO("mono");

    companion object {
        fun fromKey(key: String?): AccentKey = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/**
 * Rendering treatments collapsed from the 6 legacy persisted effect keys:
 *  - GLASS_CHROME: translucent tint over the backdrop for floating chrome only
 *    (top bar, navigation chrome, snackbar, sheets); cards/rows are Standard.
 *  - STANDARD: opaque tonal surface + hairline outline.
 */
enum class SurfaceTreatment(val key: String) {
    STANDARD("standard"),
    GLASS_CHROME("glass_chrome")
}

/**
 * Maps every legacy effect key safely without changing persisted storage:
 * `glass` (and the legacy default fallback for unknown values) -> GLASS_CHROME;
 * `solid`, `soft`, `tinted`, `neumorphic`, `outline` -> STANDARD.
 */
fun surfaceTreatmentFor(effectKey: String?): SurfaceTreatment = when (effectKey) {
    "solid", "soft", "tinted", "neumorphic", "outline" -> SurfaceTreatment.STANDARD
    else -> SurfaceTreatment.GLASS_CHROME
}

// ---------------------------------------------------------------------------
// Semantic token model
// ---------------------------------------------------------------------------

/**
 * Optional Material You accent overlay (Android 12+). Surfaces, true-black canvas,
 * semantic status colours, hero and category/chart tokens stay on the curated theme.
 */
data class DynamicAccentArgb(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val inversePrimary: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val outline: Long,
    val outlineVariant: Long
)

/**
 * Complete semantic token set for one theme + accent + light/dark mode.
 * Exposed as packed ARGB [Long] values for widget/notification consumers and tests.
 */
data class RenewalColors(
    val isDark: Boolean,
    val themeKey: ThemeKey,
    val accentKey: AccentKey,
    val background: Long,
    val onBackground: Long,
    val surface: Long,
    val onSurface: Long,
    val surfaceDim: Long,
    val surfaceBright: Long,
    val surfaceContainerLowest: Long,
    val surfaceContainerLow: Long,
    val surfaceContainer: Long,
    val surfaceContainerHigh: Long,
    val surfaceContainerHighest: Long,
    val surfaceVariant: Long,
    val onSurfaceVariant: Long,
    val surfaceTint: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val inversePrimary: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val error: Long,
    val onError: Long,
    val errorContainer: Long,
    val onErrorContainer: Long,
    val success: Long,
    val onSuccess: Long,
    val successContainer: Long,
    val onSuccessContainer: Long,
    val warning: Long,
    val onWarning: Long,
    val warningContainer: Long,
    val onWarningContainer: Long,
    val inverseSurface: Long,
    val inverseOnSurface: Long,
    val scrim: Long,
    val outline: Long,
    val outlineVariant: Long,
    val heroStart: Long,
    val heroEnd: Long,
    val onHero: Long,
    val onHeroMuted: Long,
    val inset: Long,
    val auroraA: Long,
    val auroraB: Long,
    val auroraC: Long,
    val auroraD: Long,
    val glowPrimary: Long,
    val glowSecondary: Long,
    val glassTint: Long,
    val glassBorder: Long,
    val glassHighlight: Long,
    val glassAlpha: Float,
    val glassBlurDp: Float,
    val auroraIntensity: Float,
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

    /**
     * Overlays a Material You dynamic accent while keeping the true-black dark
     * canvas, themed surface ramp, semantic status colours, hero and charts intact.
     */
    fun withDynamicAccent(dynamic: DynamicAccentArgb): RenewalColors = copy(
        primary = dynamic.primary,
        onPrimary = dynamic.onPrimary,
        primaryContainer = dynamic.primaryContainer,
        onPrimaryContainer = dynamic.onPrimaryContainer,
        inversePrimary = dynamic.inversePrimary,
        secondary = dynamic.secondary,
        onSecondary = dynamic.onSecondary,
        secondaryContainer = dynamic.secondaryContainer,
        onSecondaryContainer = dynamic.onSecondaryContainer,
        tertiary = dynamic.tertiary,
        onTertiary = dynamic.onTertiary,
        tertiaryContainer = dynamic.tertiaryContainer,
        onTertiaryContainer = dynamic.onTertiaryContainer,
        outline = dynamic.outline,
        outlineVariant = dynamic.outlineVariant,
        surfaceTint = dynamic.primary,
        glowPrimary = dynamic.primary
    )
}

// ---------------------------------------------------------------------------
// Primitive palette seeds (one independently art-directed set per mode)
// ---------------------------------------------------------------------------

private data class ThemeSeed(
    val background: Long, val surface: Long, val surfaceHigh: Long, val inset: Long,
    val ink: Long, val muted: Long, val outline: Long,
    val primary: Long, val onPrimary: Long, val primaryContainer: Long, val onPrimaryContainer: Long,
    val secondary: Long, val tertiary: Long,
    val heroStart: Long, val heroEnd: Long, val onHero: Long, val onHeroMuted: Long,
    val auroraA: Long, val auroraB: Long, val auroraC: Long, val auroraD: Long,
    val catTrial: Long, val catWarranty: Long, val catInsurance: Long, val catOther: Long,
    val chart: List<Long>,
    val glassTint: Long, val glassAlpha: Float, val glassBorder: Long, val glassHighlight: Long,
    val auroraIntensity: Float
)

private val SAGE_LIGHT = ThemeSeed(
    background = 0xFFF3F7F3L, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFE9F2ECL, inset = 0xFFE2EDE6L,
    ink = 0xFF0B1A14L, muted = 0xFF53695FL, outline = 0xFFC3D5CAL,
    primary = 0xFF0E8F6EL, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFC6F2E0L, onPrimaryContainer = 0xFF03382AL,
    secondary = 0xFF2C9C8FL, tertiary = 0xFF4C7AFFL, heroStart = 0xFF0A3D32L,
    heroEnd = 0xFF0F8A6CL, onHero = 0xFFF1FFFAL, onHeroMuted = 0xFFB6DDD0L,
    auroraA = 0xFF6EE7C8L, auroraB = 0xFF38BDF8L, auroraC = 0xFFA7F3D0L, auroraD = 0xFFC4B5FDL,
    catTrial = 0xFFD98200L, catWarranty = 0xFF3B7FE8L, catInsurance = 0xFF8B5CF6L, catOther = 0xFF64748BL,
    chart = listOf(0xFF0E8F6EL, 0xFF2C9C8FL, 0xFF4C7AFFL, 0xFFE09A2BL, 0xFFD95C7AL),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.50f
)

private val SAGE_DARK = ThemeSeed(
    background = 0xFF06110DL, surface = 0xFF0D1C16L, surfaceHigh = 0xFF13271FL, inset = 0xFF0A1712L,
    ink = 0xFFE9F5EFL, muted = 0xFF92ADA1L, outline = 0xFF233C33L,
    primary = 0xFF4BE3B8L, onPrimary = 0xFF04241BL, primaryContainer = 0xFF104838L, onPrimaryContainer = 0xFFB8F5DFL,
    secondary = 0xFF5CD6E8L, tertiary = 0xFFA5B4FCL, heroStart = 0xFF0A2C24L,
    heroEnd = 0xFF115F4DL, onHero = 0xFFECFFF8L, onHeroMuted = 0xFF9CCDBDL,
    auroraA = 0xFF2DD4BFL, auroraB = 0xFF22D3EEL, auroraC = 0xFF34D399L, auroraD = 0xFF818CF8L,
    catTrial = 0xFFF2B24CL, catWarranty = 0xFF7AB0FFL, catInsurance = 0xFFB79CFFL, catOther = 0xFF9AA8A0L,
    chart = listOf(0xFF4BE3B8L, 0xFF5CD6E8L, 0xFFA5B4FCL, 0xFFF2B24CL, 0xFFF58BA5L),
    glassTint = 0xFF0E1F19L, glassAlpha = 0.46f, glassBorder = 0xFF9AF5DCL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.62f
)

private val OCEAN_LIGHT = ThemeSeed(
    background = 0xFFF1F5FFL, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFE6EDFFL, inset = 0xFFDBE5FBL,
    ink = 0xFF08142EL, muted = 0xFF4C5E82L, outline = 0xFFC0CFECL,
    primary = 0xFF1D4ED8L, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFD2E0FFL, onPrimaryContainer = 0xFF0A1F5CL,
    secondary = 0xFF0891B2L, tertiary = 0xFF7C3AEDL, heroStart = 0xFF0A1F5CL,
    heroEnd = 0xFF1D4ED8L, onHero = 0xFFF5F8FFL, onHeroMuted = 0xFFB7C8F5L,
    auroraA = 0xFF38BDF8L, auroraB = 0xFF6366F1L, auroraC = 0xFF22D3EEL, auroraD = 0xFFA78BFAL,
    catTrial = 0xFFD97706L, catWarranty = 0xFF2563EBL, catInsurance = 0xFF7C3AEDL, catOther = 0xFF64748BL,
    chart = listOf(0xFF1D4ED8L, 0xFF0891B2L, 0xFF7C3AEDL, 0xFF06B6D4L, 0xFFE08A1EL),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.58f
)

private val OCEAN_DARK = ThemeSeed(
    background = 0xFF040A1BL, surface = 0xFF0A1630L, surfaceHigh = 0xFF112247L, inset = 0xFF071125L,
    ink = 0xFFE6EEFFL, muted = 0xFF8DA4CFL, outline = 0xFF21355FL,
    primary = 0xFF6D9BFFL, onPrimary = 0xFF04102EL, primaryContainer = 0xFF17357AL, onPrimaryContainer = 0xFFCFE0FFL,
    secondary = 0xFF38D3F0L, tertiary = 0xFFA78BFAL, heroStart = 0xFF0D2366L,
    heroEnd = 0xFF1E52E0L, onHero = 0xFFF2F6FFL, onHeroMuted = 0xFFA9C0F5L,
    auroraA = 0xFF2563EBL, auroraB = 0xFF06B6D4L, auroraC = 0xFF7C3AEDL, auroraD = 0xFF38BDF8L,
    catTrial = 0xFFF2B24CL, catWarranty = 0xFF6D9BFFL, catInsurance = 0xFFB79CFFL, catOther = 0xFF95A6C6L,
    chart = listOf(0xFF6D9BFFL, 0xFF38D3F0L, 0xFFA78BFAL, 0xFF22D3EEL, 0xFFF2B24CL),
    glassTint = 0xFF0B1630L, glassAlpha = 0.46f, glassBorder = 0xFF7FA5FFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.70f
)

private val CLAY_LIGHT = ThemeSeed(
    background = 0xFFFAF5EEL, surface = 0xFFFFFDF9L, surfaceHigh = 0xFFF3EADFL, inset = 0xFFEFE4D6L,
    ink = 0xFF221A15L, muted = 0xFF6C5C50L, outline = 0xFFD7C8B8L,
    primary = 0xFFB4492AL, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFF7D8CBL, onPrimaryContainer = 0xFF4A1608L,
    secondary = 0xFF8A6B4FL, tertiary = 0xFF3F6B57L, heroStart = 0xFF3A1D12L,
    heroEnd = 0xFFAE4728L, onHero = 0xFFFFF7F1L, onHeroMuted = 0xFFEBC8B9L,
    auroraA = 0xFFE9A178L, auroraB = 0xFFD97757L, auroraC = 0xFFF2C9A8L, auroraD = 0xFFB7C4A3L,
    catTrial = 0xFFC2751AL, catWarranty = 0xFF4D6E8FL, catInsurance = 0xFF7A5C8EL, catOther = 0xFF7A6A5EL,
    chart = listOf(0xFFB4492AL, 0xFF3F6B57L, 0xFFC68A2EL, 0xFF7A5C8EL, 0xFF4D6E8FL),
    glassTint = 0xFFFFFDF9L, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.34f
)

private val CLAY_DARK = ThemeSeed(
    background = 0xFF1A110CL, surface = 0xFF261812L, surfaceHigh = 0xFF322117L, inset = 0xFF21150FL,
    ink = 0xFFF7ECE2L, muted = 0xFFBBA08FL, outline = 0xFF4A3325L,
    primary = 0xFFEE8B62L, onPrimary = 0xFF3A1508L, primaryContainer = 0xFF5C2A17L, onPrimaryContainer = 0xFFFFD9C9L,
    secondary = 0xFFD9B08CL, tertiary = 0xFFA8C3A0L, heroStart = 0xFF2A1810L,
    heroEnd = 0xFF7C3721L, onHero = 0xFFFFF4ECL, onHeroMuted = 0xFFD6AE9AL,
    auroraA = 0xFFC2683FL, auroraB = 0xFF8E4A2EL, auroraC = 0xFFD9A16BL, auroraD = 0xFF6E8B74L,
    catTrial = 0xFFE8A85AL, catWarranty = 0xFF8FB2D6L, catInsurance = 0xFFC6A2DDL, catOther = 0xFFB8A292L,
    chart = listOf(0xFFEE8B62L, 0xFFA8C3A0L, 0xFFE0B25CL, 0xFFC6A2DDL, 0xFF8FB2D6L),
    glassTint = 0xFF261812L, glassAlpha = 0.52f, glassBorder = 0xFFF2B594L, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.42f
)

private val FOREST_LIGHT = ThemeSeed(
    background = 0xFFF1F6F1L, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFE4EEE5L, inset = 0xFFDCE9DEL,
    ink = 0xFF0F1E16L, muted = 0xFF50655AL, outline = 0xFFBCCFC2L,
    primary = 0xFF1F6B4AL, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFCCEAD7L, onPrimaryContainer = 0xFF092E1FL,
    secondary = 0xFF5E8C6AL, tertiary = 0xFFA57A2EL, heroStart = 0xFF113326L,
    heroEnd = 0xFF2A7A57L, onHero = 0xFFF2FBF5L, onHeroMuted = 0xFFB6D8C3L,
    auroraA = 0xFF7ED9A7L, auroraB = 0xFF4FB3A8L, auroraC = 0xFFC8E6B8L, auroraD = 0xFFE3C07AL,
    catTrial = 0xFFB87714L, catWarranty = 0xFF3B7EA1L, catInsurance = 0xFF7B61A8L, catOther = 0xFF5F7268L,
    chart = listOf(0xFF1F6B4AL, 0xFF5E8C6AL, 0xFFA57A2EL, 0xFF2F8A86L, 0xFF7B61A8L),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.46f
)

private val FOREST_DARK = ThemeSeed(
    background = 0xFF07130EL, surface = 0xFF0D1F17L, surfaceHigh = 0xFF142B20L, inset = 0xFF0A1913L,
    ink = 0xFFE6F3EAL, muted = 0xFF8EAA99L, outline = 0xFF213D2FL,
    primary = 0xFF6BD3A3L, onPrimary = 0xFF05251AL, primaryContainer = 0xFF1A4A37L, onPrimaryContainer = 0xFFC4F2DBL,
    secondary = 0xFF9BC4A6L, tertiary = 0xFFDFB86AL, heroStart = 0xFF0C2A1EL,
    heroEnd = 0xFF1C6045L, onHero = 0xFFEEFBF3L, onHeroMuted = 0xFF9CC7B1L,
    auroraA = 0xFF2FA373L, auroraB = 0xFF3E8E8AL, auroraC = 0xFF6FBF8EL, auroraD = 0xFFC9A45CL,
    catTrial = 0xFFF0BE6AL, catWarranty = 0xFF7FB8DAL, catInsurance = 0xFFB8A2E4L, catOther = 0xFF9DB3A5L,
    chart = listOf(0xFF6BD3A3L, 0xFF9BC4A6L, 0xFFDFB86AL, 0xFF54B8B4L, 0xFFB8A2E4L),
    glassTint = 0xFF0D1F17L, glassAlpha = 0.46f, glassBorder = 0xFF8FE0BEL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.52f
)

private val SAND_LIGHT = ThemeSeed(
    background = 0xFFFBF6E9L, surface = 0xFFFFFDF6L, surfaceHigh = 0xFFF4ECD8L, inset = 0xFFEFE5CCL,
    ink = 0xFF221D0DL, muted = 0xFF6C6145L, outline = 0xFFD9CBA7L,
    primary = 0xFFAE7810L, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFF8E2B3L, onPrimaryContainer = 0xFF3D2A02L,
    secondary = 0xFF6B7A3AL, tertiary = 0xFF9A4A2EL, heroStart = 0xFF392B0BL,
    heroEnd = 0xFFA76F12L, onHero = 0xFFFFF9E8L, onHeroMuted = 0xFFE6CF9EL,
    auroraA = 0xFFF2C14EL, auroraB = 0xFFE89B4CL, auroraC = 0xFFD9D48AL, auroraD = 0xFFC97B5AL,
    catTrial = 0xFFC47A10L, catWarranty = 0xFF4E7A8AL, catInsurance = 0xFF8D5C7AL, catOther = 0xFF7C7058L,
    chart = listOf(0xFFAE7810L, 0xFF6B7A3AL, 0xFF9A4A2EL, 0xFF4E7A8AL, 0xFF8D5C7AL),
    glassTint = 0xFFFFFDF6L, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.34f
)

private val SAND_DARK = ThemeSeed(
    background = 0xFF1A150AL, surface = 0xFF251E10L, surfaceHigh = 0xFF322816L, inset = 0xFF20190CL,
    ink = 0xFFF7EED9L, muted = 0xFFBCAA84L, outline = 0xFF4A3D23L,
    primary = 0xFFF0B743L, onPrimary = 0xFF3A2800L, primaryContainer = 0xFF5C4514L, onPrimaryContainer = 0xFFFFE0A3L,
    secondary = 0xFFB9C17AL, tertiary = 0xFFE08B66L, heroStart = 0xFF2C220CL,
    heroEnd = 0xFF7C5A16L, onHero = 0xFFFFF9EAL, onHeroMuted = 0xFFD8C296L,
    auroraA = 0xFFC9963AL, auroraB = 0xFFA86A2EL, auroraC = 0xFF9AA062L, auroraD = 0xFFB56B4EL,
    catTrial = 0xFFF0B743L, catWarranty = 0xFF88B3CCL, catInsurance = 0xFFC99BB8L, catOther = 0xFFB8A98BL,
    chart = listOf(0xFFF0B743L, 0xFFB9C17AL, 0xFFE08B66L, 0xFF88B3CCL, 0xFFC99BB8L),
    glassTint = 0xFF251E10L, glassAlpha = 0.52f, glassBorder = 0xFFEBC980L, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.42f
)

private val MIDNIGHT_LIGHT = ThemeSeed(
    background = 0xFFF5F2FDL, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFECE6FAL, inset = 0xFFE3DAF7L,
    ink = 0xFF1A0F33L, muted = 0xFF5B4E80L, outline = 0xFFCBBDEAL,
    primary = 0xFF6D28D9L, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFE3D3FFL, onPrimaryContainer = 0xFF260A5EL,
    secondary = 0xFFC026D3L, tertiary = 0xFF2563EBL, heroStart = 0xFF2A0E63L,
    heroEnd = 0xFF6D28D9L, onHero = 0xFFF8F4FFL, onHeroMuted = 0xFFCDB8F5L,
    auroraA = 0xFFA855F7L, auroraB = 0xFFEC4899L, auroraC = 0xFF818CF8L, auroraD = 0xFF22D3EEL,
    catTrial = 0xFFD97706L, catWarranty = 0xFF3B82F6L, catInsurance = 0xFFA855F7L, catOther = 0xFF6B6480L,
    chart = listOf(0xFF6D28D9L, 0xFFC026D3L, 0xFF4F46E5L, 0xFF0891B2L, 0xFFE08A1EL),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.58f
)

private val MIDNIGHT_DARK = ThemeSeed(
    background = 0xFF0A0615L, surface = 0xFF140D28L, surfaceHigh = 0xFF1E143AL, inset = 0xFF100920L,
    ink = 0xFFEFE7FFL, muted = 0xFFA292C9L, outline = 0xFF34245EL,
    primary = 0xFFB794FFL, onPrimary = 0xFF230A55L, primaryContainer = 0xFF3E2387L, onPrimaryContainer = 0xFFE4D4FFL,
    secondary = 0xFFF472D0L, tertiary = 0xFF7EA6FFL, heroStart = 0xFF1F0E4FL,
    heroEnd = 0xFF5B21B6L, onHero = 0xFFF8F4FFL, onHeroMuted = 0xFFBFA8F0L,
    auroraA = 0xFF7C3AEDL, auroraB = 0xFFDB2777L, auroraC = 0xFF4F46E5L, auroraD = 0xFF06B6D4L,
    catTrial = 0xFFF2B24CL, catWarranty = 0xFF7EA6FFL, catInsurance = 0xFFC28BFFL, catOther = 0xFFA79BCBL,
    chart = listOf(0xFFB794FFL, 0xFFF472D0L, 0xFF7EA6FFL, 0xFF38D3F0L, 0xFFF2B24CL),
    glassTint = 0xFF140D28L, glassAlpha = 0.46f, glassBorder = 0xFFC4A8FFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.70f
)

private val ROSE_LIGHT = ThemeSeed(
    background = 0xFFFBF2F4L, surface = 0xFFFFFCFDL, surfaceHigh = 0xFFF7E6EBL, inset = 0xFFF2DCE3L,
    ink = 0xFF2A1620L, muted = 0xFF745965L, outline = 0xFFDEC1CCL,
    primary = 0xFFB23A6BL, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFF9D2E0L, onPrimaryContainer = 0xFF4E0F2BL,
    secondary = 0xFF8A4F86L, tertiary = 0xFFC88A6EL, heroStart = 0xFF3D1630L,
    heroEnd = 0xFFB23A6BL, onHero = 0xFFFFF6FAL, onHeroMuted = 0xFFEBC2D3L,
    auroraA = 0xFFF4A6C1L, auroraB = 0xFFD18BC9L, auroraC = 0xFFF7C9B8L, auroraD = 0xFFC9B6F0L,
    catTrial = 0xFFC97A3AL, catWarranty = 0xFF6B7FC4L, catInsurance = 0xFFA45BA8L, catOther = 0xFF7C6570L,
    chart = listOf(0xFFB23A6BL, 0xFF8A4F86L, 0xFFC88A6EL, 0xFF6B7FC4L, 0xFF6E9A7AL),
    glassTint = 0xFFFFFCFDL, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.40f
)

private val ROSE_DARK = ThemeSeed(
    background = 0xFF190D14L, surface = 0xFF25131DL, surfaceHigh = 0xFF331B28L, inset = 0xFF1F1019L,
    ink = 0xFFFAE9F1L, muted = 0xFFC2A0B0L, outline = 0xFF4B2A3AL,
    primary = 0xFFF58BB4L, onPrimary = 0xFF431026L, primaryContainer = 0xFF5F2140L, onPrimaryContainer = 0xFFFFD4E3L,
    secondary = 0xFFD3A0CFL, tertiary = 0xFFF0B598L, heroStart = 0xFF2E1324L,
    heroEnd = 0xFF7D2C50L, onHero = 0xFFFFF5FAL, onHeroMuted = 0xFFDDB6C8L,
    auroraA = 0xFFC75B93L, auroraB = 0xFF8B5CA8L, auroraC = 0xFFD99480L, auroraD = 0xFF8E7DD6L,
    catTrial = 0xFFF0B07AL, catWarranty = 0xFF9EB0F0L, catInsurance = 0xFFD99BE0L, catOther = 0xFFBAA0AEL,
    chart = listOf(0xFFF58BB4L, 0xFFD3A0CFL, 0xFFF0B598L, 0xFF9EB0F0L, 0xFFA8D3B5L),
    glassTint = 0xFF25131DL, glassAlpha = 0.52f, glassBorder = 0xFFF7B3CEL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.50f
)

private val MONO_LIGHT = ThemeSeed(
    background = 0xFFF6F6F4L, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFEDEDEAL, inset = 0xFFE6E6E2L,
    ink = 0xFF111111L, muted = 0xFF5B5B57L, outline = 0xFFCCCCC7L,
    primary = 0xFF111111L, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFE2E2DEL, onPrimaryContainer = 0xFF111111L,
    secondary = 0xFF4A4A47L, tertiary = 0xFFFF5A36L, heroStart = 0xFF0E0E0EL,
    heroEnd = 0xFF2C2C2CL, onHero = 0xFFFAFAF8L, onHeroMuted = 0xFFB4B4AEL,
    auroraA = 0xFFD9D9D4L, auroraB = 0xFFFFFFFFL, auroraC = 0xFFBDBDB6L, auroraD = 0xFFE8E8E4L,
    catTrial = 0xFFB45309L, catWarranty = 0xFF3F3F46L, catInsurance = 0xFF71717AL, catOther = 0xFF52525BL,
    chart = listOf(0xFF111111L, 0xFF52525BL, 0xFFA1A1AAL, 0xFFD4D4D8L, 0xFFFF5A36L),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.64f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.18f
)

private val MONO_DARK = ThemeSeed(
    background = 0xFF0A0A0AL, surface = 0xFF141414L, surfaceHigh = 0xFF1E1E1EL, inset = 0xFF101010L,
    ink = 0xFFF5F5F3L, muted = 0xFFA3A39DL, outline = 0xFF333330L,
    primary = 0xFFF5F5F3L, onPrimary = 0xFF0A0A0AL, primaryContainer = 0xFF2C2C2AL, onPrimaryContainer = 0xFFF5F5F3L,
    secondary = 0xFFB8B8B2L, tertiary = 0xFFFF7A5AL, heroStart = 0xFF0F0F0FL,
    heroEnd = 0xFF2A2A2AL, onHero = 0xFFFAFAF8L, onHeroMuted = 0xFFA8A8A2L,
    auroraA = 0xFF3A3A38L, auroraB = 0xFF55554FL, auroraC = 0xFF262624L, auroraD = 0xFF6E6E66L,
    catTrial = 0xFFE0A35AL, catWarranty = 0xFFA0A0AAL, catInsurance = 0xFFC0C0C8L, catOther = 0xFF8A8A84L,
    chart = listOf(0xFFF5F5F3L, 0xFFB8B8B2L, 0xFF7A7A74L, 0xFF4A4A46L, 0xFFFF7A5AL),
    glassTint = 0xFF141414L, glassAlpha = 0.55f, glassBorder = 0xFF8C8C85L, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.22f
)

private val CUPERTINO_LIGHT = ThemeSeed(
    background = 0xFFF5F8FFL, surface = 0xFFFFFFFFL, surfaceHigh = 0xFFE7EEFAL, inset = 0xFFDFE8F5L,
    ink = 0xFF101827L, muted = 0xFF4E5B70L, outline = 0xFFC3CEE0L,
    primary = 0xFF155FC4L, onPrimary = 0xFFFFFFFFL, primaryContainer = 0xFFD7E3FFL, onPrimaryContainer = 0xFF001B3FL,
    secondary = 0xFF4F5B70L, tertiary = 0xFF6B5778L, heroStart = 0xFF0B2E59L,
    heroEnd = 0xFF155FC4L, onHero = 0xFFF7FAFFL, onHeroMuted = 0xFFC4D5F0L,
    auroraA = 0xFF6FA8FFL, auroraB = 0xFF8FC7FFL, auroraC = 0xFFB4C7FFL, auroraD = 0xFFC9B8FFL,
    catTrial = 0xFFB26A00L, catWarranty = 0xFF1D6FD0L, catInsurance = 0xFF7A5AA6L, catOther = 0xFF5F6B7AL,
    chart = listOf(0xFF155FC4L, 0xFF006A6AL, 0xFF6B5778L, 0xFFB26A00L, 0xFFB3435AL),
    glassTint = 0xFFFFFFFFL, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.28f
)

private val CUPERTINO_DARK = ThemeSeed(
    background = 0xFF000000L, surface = 0xFF0F1724L, surfaceHigh = 0xFF172335L, inset = 0xFF0C121CL,
    ink = 0xFFE7EDF7L, muted = 0xFF9FB0C9L, outline = 0xFF2C3A4FL,
    primary = 0xFFA8C7FAL, onPrimary = 0xFF082E62L, primaryContainer = 0xFF204A87L, onPrimaryContainer = 0xFFD3E3FFL,
    secondary = 0xFFBCC7DCL, tertiary = 0xFFD9B8E0L, heroStart = 0xFF0A2344L,
    heroEnd = 0xFF154A96L, onHero = 0xFFF2F7FFL, onHeroMuted = 0xFFBBD2F2L,
    auroraA = 0xFF3F7AE0L, auroraB = 0xFF2F9BD6L, auroraC = 0xFF5A6FE0L, auroraD = 0xFF7E6AD6L,
    catTrial = 0xFFF0B26AL, catWarranty = 0xFF8FB8F0L, catInsurance = 0xFFC7A6E8L, catOther = 0xFFA8B4C4L,
    chart = listOf(0xFFA8C7FAL, 0xFF7FD6D6L, 0xFFD9B8E0L, 0xFFF0B26AL, 0xFFF08FA4L),
    glassTint = 0xFF111827L, glassAlpha = 0.52f, glassBorder = 0xFF9EC0FFL, glassHighlight = 0xFFFFFFFFL,
    auroraIntensity = 0.38f
)

private data class AccentSeedMode(
    val primary: Long, val onPrimary: Long, val container: Long, val onContainer: Long,
    val secondary: Long, val tertiary: Long, val heroStart: Long, val heroEnd: Long,
    val onHero: Long, val glow: Long
)

private data class AccentSeedPair(val light: AccentSeedMode, val dark: AccentSeedMode)

private val ACCENT_MINT = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF0E8F6EL, onPrimary = 0xFFFFFFFFL, container = 0xFFC6F2E0L, onContainer = 0xFF03382AL,
        secondary = 0xFF2C9C8FL, tertiary = 0xFF4C7AFFL, heroStart = 0xFF0A3D32L, heroEnd = 0xFF0F8A6CL,
        onHero = 0xFFF1FFFAL, glow = 0xFF5CF0C5L,
    ),
    dark = AccentSeedMode(
        primary = 0xFF52E5BCL, onPrimary = 0xFF04241BL, container = 0xFF104838L, onContainer = 0xFFB8F5DFL,
        secondary = 0xFF5CD6E8L, tertiary = 0xFFA5B4FCL, heroStart = 0xFF0A2C24L, heroEnd = 0xFF115F4DL,
        onHero = 0xFFECFFF8L, glow = 0xFF34D399L,
    )
)

private val ACCENT_CYAN = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF0A7E9EL, onPrimary = 0xFFFFFFFFL, container = 0xFFC4ECF8L, onContainer = 0xFF03313FL,
        secondary = 0xFF0E93A8L, tertiary = 0xFF5B6CFFL, heroStart = 0xFF083C4FL, heroEnd = 0xFF0A7E9EL,
        onHero = 0xFFF0FCFFL, glow = 0xFF22D3EEL,
    ),
    dark = AccentSeedMode(
        primary = 0xFF45D8F2L, onPrimary = 0xFF032530L, container = 0xFF0E4A5EL, onContainer = 0xFFB9EFFBL,
        secondary = 0xFF5AD0E6L, tertiary = 0xFF9AB0FFL, heroStart = 0xFF082F40L, heroEnd = 0xFF0E5A70L,
        onHero = 0xFFEBFCFFL, glow = 0xFF06B6D4L,
    )
)

private val ACCENT_COBALT = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF1D4ED8L, onPrimary = 0xFFFFFFFFL, container = 0xFFD2E0FFL, onContainer = 0xFF0A1F5CL,
        secondary = 0xFF0891B2L, tertiary = 0xFF7C3AEDL, heroStart = 0xFF0A1F5CL, heroEnd = 0xFF1D4ED8L,
        onHero = 0xFFF5F8FFL, glow = 0xFF60A5FAL,
    ),
    dark = AccentSeedMode(
        primary = 0xFF6D9BFFL, onPrimary = 0xFF04102EL, container = 0xFF17357AL, onContainer = 0xFFCFE0FFL,
        secondary = 0xFF38D3F0L, tertiary = 0xFFA78BFAL, heroStart = 0xFF0D2366L, heroEnd = 0xFF1E52E0L,
        onHero = 0xFFF2F6FFL, glow = 0xFF38BDF8L,
    )
)

private val ACCENT_VIOLET = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF6D28D9L, onPrimary = 0xFFFFFFFFL, container = 0xFFE3D3FFL, onContainer = 0xFF260A5EL,
        secondary = 0xFFA21CAFL, tertiary = 0xFF2563EBL, heroStart = 0xFF2A0E63L, heroEnd = 0xFF6D28D9L,
        onHero = 0xFFF8F4FFL, glow = 0xFFA855F7L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFB794FFL, onPrimary = 0xFF230A55L, container = 0xFF3E2387L, onContainer = 0xFFE4D4FFL,
        secondary = 0xFFE879E8L, tertiary = 0xFF7EA6FFL, heroStart = 0xFF1F0E4FL, heroEnd = 0xFF5B21B6L,
        onHero = 0xFFF8F4FFL, glow = 0xFFC084FCL,
    )
)

private val ACCENT_MAGENTA = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFFA61E78L, onPrimary = 0xFFFFFFFFL, container = 0xFFFBCFE9L, onContainer = 0xFF43072FL,
        secondary = 0xFF7E3AA8L, tertiary = 0xFFD4502EL, heroStart = 0xFF450B31L, heroEnd = 0xFFA61E78L,
        onHero = 0xFFFFF3FAL, glow = 0xFFF472B6L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFF472B6L, onPrimary = 0xFF450B31L, container = 0xFF5E1650L, onContainer = 0xFFFFD3ECL,
        secondary = 0xFFD99BFFL, tertiary = 0xFFFF9A80L, heroStart = 0xFF3D0D2DL, heroEnd = 0xFF861657L,
        onHero = 0xFFFFF3FAL, glow = 0xFFEC4899L,
    )
)

private val ACCENT_ROSE = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFFB8325FL, onPrimary = 0xFFFFFFFFL, container = 0xFFFAD3DFL, onContainer = 0xFF4C0D24L,
        secondary = 0xFFA14C88L, tertiary = 0xFFC77B5CL, heroStart = 0xFF431427L, heroEnd = 0xFFB8325FL,
        onHero = 0xFFFFF5F8L, glow = 0xFFFB7185L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFFB8FB0L, onPrimary = 0xFF4A1028L, container = 0xFF641F3EL, onContainer = 0xFFFFD6E2L,
        secondary = 0xFFE2A4D4L, tertiary = 0xFFF0B598L, heroStart = 0xFF3A1124L, heroEnd = 0xFF7E2547L,
        onHero = 0xFFFFF5F8L, glow = 0xFFF472B6L,
    )
)

private val ACCENT_CORAL = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFFC2412DL, onPrimary = 0xFFFFFFFFL, container = 0xFFFFD9CFL, onContainer = 0xFF4D0F05L,
        secondary = 0xFFD4652FL, tertiary = 0xFF2F7D7AL, heroStart = 0xFF4A140BL, heroEnd = 0xFFC2412DL,
        onHero = 0xFFFFF6F2L, glow = 0xFFFF8A65L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFFF8F73L, onPrimary = 0xFF4A140BL, container = 0xFF6B2214L, onContainer = 0xFFFFD9CFL,
        secondary = 0xFFF2A36BL, tertiary = 0xFF6FC7C1L, heroStart = 0xFF3D110AL, heroEnd = 0xFF8E2C1EL,
        onHero = 0xFFFFF6F2L, glow = 0xFFFF7A59L,
    )
)

private val ACCENT_AMBER = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFFA6690AL, onPrimary = 0xFFFFFFFFL, container = 0xFFFCE3AEL, onContainer = 0xFF3A2500L,
        secondary = 0xFFB5851AL, tertiary = 0xFF3D7A5AL, heroStart = 0xFF3E2804L, heroEnd = 0xFFA6690AL,
        onHero = 0xFFFFF8E8L, glow = 0xFFFBBF24L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFF5B942L, onPrimary = 0xFF3A2500L, container = 0xFF5A3B08L, onContainer = 0xFFFFE2A8L,
        secondary = 0xFFE0B356L, tertiary = 0xFF7CC7A0L, heroStart = 0xFF332105L, heroEnd = 0xFF7A5210L,
        onHero = 0xFFFFF8E8L, glow = 0xFFF59E0BL,
    )
)

private val ACCENT_LIME = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF4A7C12L, onPrimary = 0xFFFFFFFFL, container = 0xFFDCEFB8L, onContainer = 0xFF1A2E03L,
        secondary = 0xFF6E9A1EL, tertiary = 0xFF0E8F86L, heroStart = 0xFF223A06L, heroEnd = 0xFF4A7C12L,
        onHero = 0xFFF7FFE9L, glow = 0xFFA3E635L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFB4E85AL, onPrimary = 0xFF1A2E03L, container = 0xFF34520FL, onContainer = 0xFFE2F7BEL,
        secondary = 0xFF9ED05AL, tertiary = 0xFF4FE0D0L, heroStart = 0xFF1B2E08L, heroEnd = 0xFF436F14L,
        onHero = 0xFFF7FFE9L, glow = 0xFFA3E635L,
    )
)

private val ACCENT_MONO = AccentSeedPair(
    light = AccentSeedMode(
        primary = 0xFF1A1A1AL, onPrimary = 0xFFFFFFFFL, container = 0xFFE5E5E2L, onContainer = 0xFF111111L,
        secondary = 0xFF4A4A46L, tertiary = 0xFFFF5A36L, heroStart = 0xFF111111L, heroEnd = 0xFF333333L,
        onHero = 0xFFFAFAF8L, glow = 0xFFD4D4D0L,
    ),
    dark = AccentSeedMode(
        primary = 0xFFF2F2EEL, onPrimary = 0xFF111111L, container = 0xFF30302DL, onContainer = 0xFFF2F2EEL,
        secondary = 0xFFB8B8B2L, tertiary = 0xFFFF7A5AL, heroStart = 0xFF141414L, heroEnd = 0xFF3A3A38L,
        onHero = 0xFFFAFAF8L, glow = 0xFFA3A39DL,
    )
)

private data class StatusSeed(val success: Long, val warning: Long, val error: Long)
private val STATUS_LIGHT = StatusSeed(0xFF157A52L, 0xFF9A6400L, 0xFFB3261EL)
private val STATUS_DARK = StatusSeed(0xFF6FD9A6L, 0xFFF2C15CL, 0xFFF2B8B5L)

private fun seedFor(theme: ThemeKey, dark: Boolean): ThemeSeed = when (theme) {
    ThemeKey.SAGE -> if (dark) SAGE_DARK else SAGE_LIGHT
    ThemeKey.OCEAN -> if (dark) OCEAN_DARK else OCEAN_LIGHT
    ThemeKey.CLAY -> if (dark) CLAY_DARK else CLAY_LIGHT
    ThemeKey.FOREST -> if (dark) FOREST_DARK else FOREST_LIGHT
    ThemeKey.SAND -> if (dark) SAND_DARK else SAND_LIGHT
    ThemeKey.MIDNIGHT -> if (dark) MIDNIGHT_DARK else MIDNIGHT_LIGHT
    ThemeKey.ROSE -> if (dark) ROSE_DARK else ROSE_LIGHT
    ThemeKey.MONO -> if (dark) MONO_DARK else MONO_LIGHT
    ThemeKey.CUPERTINO -> if (dark) CUPERTINO_DARK else CUPERTINO_LIGHT
}

private fun accentSeedFor(accent: AccentKey): AccentSeedPair? = when (accent) {
    AccentKey.MINT -> ACCENT_MINT
    AccentKey.CYAN -> ACCENT_CYAN
    AccentKey.COBALT -> ACCENT_COBALT
    AccentKey.VIOLET -> ACCENT_VIOLET
    AccentKey.MAGENTA -> ACCENT_MAGENTA
    AccentKey.ROSE -> ACCENT_ROSE
    AccentKey.CORAL -> ACCENT_CORAL
    AccentKey.AMBER -> ACCENT_AMBER
    AccentKey.LIME -> ACCENT_LIME
    AccentKey.MONO -> ACCENT_MONO
    AccentKey.DEFAULT -> null
}

// ---------------------------------------------------------------------------
// Resolver: seeds -> semantic roles -> packed ARGB
// ---------------------------------------------------------------------------

private data class StatusRole(
    val fill: Long,
    val on: Long,
    val container: Long,
    val onContainer: Long
)

private fun resolveStatus(seedColor: Long, dark: Boolean, canvas: Long): StatusRole {
    val (fill, inkOn) = accessiblePair(seedColor, preferLightInk = !dark)
    val container = blendArgb(if (dark) ARGB_BLACK else canvas, fill, if (dark) 0.26f else 0.14f)
    val rawOnContainer = if (dark) blendArgb(fill, ARGB_WHITE, 0.72f) else blendArgb(fill, ARGB_BLACK, 0.25f)
    val onContainer = ensureContrast(rawOnContainer, container, CONTAINER_MIN_CONTRAST)
    return StatusRole(fill, inkOn, container, onContainer)
}

/**
 * Resolves the complete Layer 1 palette for a persisted theme key, accent key and mode.
 * Pure Kotlin: the UI theme, widgets and notification worker all call this
 * same function so there is one source of truth for every ARGB role.
 */
fun resolveRenewalColors(themeKey: String?, accentKey: String?, dark: Boolean): RenewalColors {
    val theme = ThemeKey.fromKey(themeKey)
    val accent = AccentKey.fromKey(accentKey)
    return resolveRenewalColors(theme, accent, dark)
}

/** Typed overload of [resolveRenewalColors] for callers that already hold enum keys. */
fun resolveRenewalColors(theme: ThemeKey, accent: AccentKey, dark: Boolean): RenewalColors {
    val seed = seedFor(theme, dark)
    val accentSeed = accentSeedFor(accent)
    val mode = accentSeed?.let { if (dark) it.dark else it.light }

    // Canvas + stepped surface container ramp. Dark canvas is always true black and
    // every higher container gains a little more curated tint / luminance.
    val canvas = if (dark) ARGB_BLACK else seed.background
    val surface: Long
    val surfaceDim: Long
    val surfaceBright: Long
    val containerLowest: Long
    val containerLow: Long
    val container: Long
    val containerHigh: Long
    val containerHighest: Long
    val surfaceVariant: Long
    val legacyInset: Long
    if (dark) {
        containerLowest = ARGB_BLACK
        containerLow = blendArgb(ARGB_BLACK, seed.surface, 0.70f)
        container = seed.surface
        containerHigh = seed.surfaceHigh
        containerHighest = blendArgb(containerHigh, seed.primary, 0.14f)
        surfaceBright = blendArgb(containerHighest, ARGB_WHITE, 0.08f)
        surface = ARGB_BLACK
        surfaceDim = ARGB_BLACK
        surfaceVariant = containerHigh
        legacyInset = containerLow
    } else {
        surface = seed.surface
        containerLowest = surface
        containerLow = blendArgb(surface, seed.surfaceHigh, 0.40f)
        container = blendArgb(surface, seed.surfaceHigh, 0.72f)
        containerHigh = seed.surfaceHigh
        containerHighest = seed.inset
        surfaceBright = surface
        surfaceDim = canvas
        surfaceVariant = containerHigh
        legacyInset = containerHighest
    }

    val allSurfaces = listOf(
        canvas, surface, containerLowest, containerLow, container,
        containerHigh, containerHighest, surfaceBright, surfaceDim, surfaceVariant
    )
    val ink = ensureContrastAll(seed.ink, allSurfaces, INK_MIN_CONTRAST)
    val muted = ensureContrastAll(seed.muted, allSurfaces, MUTED_MIN_CONTRAST)
    val outline = seed.outline
    val outlineVariant = blendArgb(outline, canvas, 0.55f)

    // Accent seeds (theme default falls back to the curated theme's own roles).
    val primarySeed = if (mode != null) mode.primary else seed.primary
    val primaryContainer = if (mode != null) mode.container else seed.primaryContainer
    val onPrimaryContainerSeed = if (mode != null) mode.onContainer else seed.onPrimaryContainer
    val secondarySeed = if (mode != null) mode.secondary else seed.secondary
    val tertiarySeed = if (mode != null) mode.tertiary else seed.tertiary
    var heroStart = if (mode != null) mode.heroStart else seed.heroStart
    var heroEnd = if (mode != null) mode.heroEnd else seed.heroEnd
    val onHeroSeed = if (mode != null) mode.onHero else seed.onHero
    val onHeroMutedSeed = if (mode != null) {
        blendArgb(mode.onHero, mode.heroStart, 0.22f)
    } else {
        seed.onHeroMuted
    }
    val glowSecondary = if (mode != null) mode.glow else seed.auroraB

    val (primary, onPrimary) = accessiblePair(primarySeed, preferLightInk = !dark)
    val (secondary, onSecondary) = accessiblePair(secondarySeed, preferLightInk = !dark)
    val (tertiary, onTertiary) = accessiblePair(tertiarySeed, preferLightInk = !dark)
    val onPrimaryContainer = ensureContrast(onPrimaryContainerSeed, primaryContainer, CONTAINER_MIN_CONTRAST)

    val secondaryBase = if (dark) container else surface
    val secondaryContainer = blendArgb(secondaryBase, secondary, if (dark) 0.24f else 0.14f)
    val onSecondaryContainer = ensureContrast(
        if (dark) ink else blendArgb(ink, surface, 0.15f),
        secondaryContainer,
        CONTAINER_MIN_CONTRAST
    )
    val tertiaryContainer = blendArgb(
        if (dark) container else canvas,
        tertiary,
        if (dark) 0.26f else 0.16f
    )
    val onTertiaryContainer = ensureContrast(
        if (dark) ink else blendArgb(ink, tertiary, 0.12f),
        tertiaryContainer,
        CONTAINER_MIN_CONTRAST
    )

    // Hero gradients are capped so both stops hold AA for onHero / onHeroMuted.
    heroStart = capLuminance(heroStart)
    heroEnd = capLuminance(heroEnd)
    val onHero = ensureContrastAll(onHeroSeed, listOf(heroStart, heroEnd), CONTAINER_MIN_CONTRAST)
    val onHeroMuted = ensureContrastAll(onHeroMutedSeed, listOf(heroStart, heroEnd), CONTAINER_MIN_CONTRAST)

    // Semantic status families stay independent from theme/accent swaps.
    val statusSeed = if (dark) STATUS_DARK else STATUS_LIGHT
    val success = resolveStatus(statusSeed.success, dark, canvas)
    val warning = resolveStatus(statusSeed.warning, dark, canvas)
    val error = resolveStatus(statusSeed.error, dark, canvas)

    // Calm aurora wash stops and glass chrome parameters.
    val calmMix = if (dark) 0.30f else 0.36f
    val baseAurora = listOf(
        blendArgb(seed.auroraA, canvas, calmMix),
        blendArgb(seed.auroraB, canvas, calmMix),
        blendArgb(seed.auroraC, canvas, calmMix),
        blendArgb(seed.auroraD, canvas, calmMix)
    )
    val aurora: List<Long>
    val glassBorder: Long
    if (mode == null) {
        aurora = baseAurora
        glassBorder = seed.glassBorder
    } else {
        val tint = if (dark) 0.34f else 0.30f
        val calmAfterAccent = if (dark) 0.18f else 0.24f
        aurora = listOf(
            blendArgb(blendArgb(baseAurora[0], primary, tint), canvas, calmAfterAccent),
            blendArgb(blendArgb(baseAurora[1], mode.glow, tint), canvas, calmAfterAccent),
            blendArgb(blendArgb(baseAurora[2], primaryContainer, 0.28f), canvas, calmAfterAccent),
            blendArgb(blendArgb(baseAurora[3], tertiary, 0.28f), canvas, calmAfterAccent)
        )
        glassBorder = blendArgb(seed.glassBorder, mode.glow, 0.45f)
    }
    val auroraIntensity = (seed.auroraIntensity * 0.78f).coerceIn(0.10f, 0.46f)
    val chart = if (mode == null) {
        rampColors(primary, secondary, tertiary, seed.chart)
    } else {
        rampColors(primary, secondary, tertiary, listOf(primary, tertiary) + seed.chart.drop(2))
    }
    var shadowTint = blendArgb(if (dark) ARGB_BLACK else primary, ARGB_BLACK, 0.5f)
    if (mode != null) shadowTint = blendArgb(shadowTint, primary, 0.30f)

    return RenewalColors(
        isDark = dark,
        themeKey = theme,
        accentKey = accent,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceDim = surfaceDim,
        surfaceBright = surfaceBright,
        surfaceContainerLowest = containerLowest,
        surfaceContainerLow = containerLow,
        surfaceContainer = container,
        surfaceContainerHigh = containerHigh,
        surfaceContainerHighest = containerHighest,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = muted,
        surfaceTint = primary,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        error = error.fill,
        onError = error.on,
        errorContainer = error.container,
        onErrorContainer = error.onContainer,
        success = success.fill,
        onSuccess = success.on,
        successContainer = success.container,
        onSuccessContainer = success.onContainer,
        warning = warning.fill,
        onWarning = warning.on,
        warningContainer = warning.container,
        onWarningContainer = warning.onContainer,
        inverseSurface = ink,
        inverseOnSurface = if (dark) ARGB_BLACK else seed.surface,
        scrim = if (dark) 0xB3000000L else 0x8A000000L,
        outline = outline,
        outlineVariant = outlineVariant,
        heroStart = heroStart,
        heroEnd = heroEnd,
        onHero = onHero,
        onHeroMuted = onHeroMuted,
        inset = legacyInset,
        auroraA = aurora[0],
        auroraB = aurora[1],
        auroraC = aurora[2],
        auroraD = aurora[3],
        glowPrimary = primary,
        glowSecondary = glowSecondary,
        glassTint = seed.glassTint,
        glassBorder = glassBorder,
        glassHighlight = seed.glassHighlight,
        glassAlpha = seed.glassAlpha,
        glassBlurDp = if (dark) 26f else 22f,
        auroraIntensity = auroraIntensity,
        shadowTint = shadowTint,
        catSubscription = primary,
        catTrial = seed.catTrial,
        catWarranty = seed.catWarranty,
        catInsurance = seed.catInsurance,
        catOther = seed.catOther,
        chart = chart
    )
}

/** ARGB entry points for widget, notifications and other non-Compose consumers. */
object RenewalColorResolver {
    @JvmStatic
    fun colors(themeKey: String?, accentKey: String?, dark: Boolean): RenewalColors =
        resolveRenewalColors(themeKey, accentKey, dark)

    @JvmStatic
    fun primaryArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int =
        resolveRenewalColors(themeKey, accentKey, dark).primary.toInt()

    @JvmStatic
    fun backgroundArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int =
        resolveRenewalColors(themeKey, accentKey, dark).background.toInt()

    @JvmStatic
    fun surfaceArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int =
        resolveRenewalColors(themeKey, accentKey, dark).surface.toInt()

    @JvmStatic
    fun onSurfaceArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int =
        resolveRenewalColors(themeKey, accentKey, dark).onSurface.toInt()
}
