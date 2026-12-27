package com.app.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow

/**
 * Layer 1 colour foundation — Renewals "Flagship" design language.
 *
 * Canvas #F0F2F5, white cards with hairline inset borders, obsidian ink #111318,
 * slate #5A6270, emerald #059669 / emerald-ink #047857 / emerald-pill #ECFDF5,
 * cobalt, amber and crimson accents. The persisted theme/accent/effect keys and the
 * [RenewalColors] semantic token surface stay intact so widgets, notifications,
 * backups and every existing consumer resolve the same palette.
 */

const val ARGB_BLACK: Long = 0xFF000000L
const val ARGB_WHITE: Long = 0xFFFFFFFFL

/** Flagship canvas tokens. */
const val RENEWAL_LIGHT_CANVAS: Long = 0xFFF0F2F5L

/** Dark-mode canvas: deep neutral charcoal with lighter elevated cards. */
const val RENEWAL_DARK_CANVAS: Long = 0xFF0E1013L
const val RENEWAL_DARK_SURFACE: Long = 0xFF16191EL
const val STITCH_SCRIM: Long = 0x73111318L
const val STITCH_METAL_TOP: Long = 0xFF232934L
const val STITCH_METAL_END: Long = 0xFF0E1015L
const val STITCH_METAL_GLOW: Long = 0x3327D17AL
const val STITCH_METAL_SHADOW: Long = 0x55111318L
const val STITCH_DIALOG_SHADOW: Long = 0x66111318L
const val STITCH_PALETTE_AMBER_INK: Long = 0xFFB45309L
const val STITCH_PALETTE_VIOLET: Long = 0xFF7C3AEDL

// Flagship primitives (light mode).
const val STITCH_EMERALD: Long = 0xFF059669L
const val STITCH_EMERALD_INK: Long = 0xFF047857L
const val STITCH_EMERALD_PILL: Long = 0xFFECFDF5L
const val STITCH_COBALT: Long = 0xFF2563EBL
const val STITCH_COBALT_PILL: Long = 0xFFEFF6FFL
const val STITCH_AMBER: Long = 0xFFD97706L
const val STITCH_AMBER_PILL: Long = 0xFFFFFBEEL
const val STITCH_CRIMSON: Long = 0xFFDC2626L
const val STITCH_CRIMSON_INK: Long = 0xFFB91C1CL
const val STITCH_CRIMSON_PILL: Long = 0xFFFEF2F2L
const val STITCH_INK: Long = 0xFF111318L
const val STITCH_SLATE: Long = 0xFF5A6270L
const val STITCH_TRACK: Long = 0xFFE6E9EFL
const val STITCH_OBSIDIAN: Long = 0xFF14171DL

// Brand monogram fills.
const val BRAND_NETFLIX: Long = 0xFF141414L
const val BRAND_ICLOUD: Long = 0xFF2563EBL
const val BRAND_FIGMA: Long = 0xFF18181BL
const val BRAND_ONEPASS: Long = 0xFF0F172AL
const val BRAND_SPOTIFY: Long = 0xFF1DB954L
const val BRAND_ADOBE: Long = 0xFFFA0F00L
const val BRAND_NOTION: Long = 0xFF111318L
const val BRAND_YOUTUBE: Long = 0xFFFF0000L
const val BRAND_GOOGLE_ONE: Long = 0xFF2563EBL
const val BRAND_CLAUDE: Long = 0xFFD97757L

// ---------------------------------------------------------------------------
// WCAG 2.x colour math (sRGB ARGB packed in Long)
// ---------------------------------------------------------------------------

/** Mixes two opaque ARGB colours, keeping the alpha byte fully opaque. */
fun blendArgb(base: Long, overlay: Long, fraction: Float): Long {
    val f = fraction.coerceIn(0f, 1f)
    fun channel(shift: Int): Long {
        val a = (base ushr shift) and 0xFFL
        val b = (overlay ushr shift) and 0xFFL
        return kotlin.math.round(a + (b - a) * f).toLong().coerceIn(0L, 255L)
    }
    return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

fun argbLuminance(argb: Long): Float {
    fun lin(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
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
    if (contrastRatio(ARGB_WHITE, argb) >= contrastRatio(STITCH_INK, argb)) ARGB_WHITE else STITCH_INK

/** Sequential chart ramp helper: pads with the theme's own tones if a seed supplies fewer. */
internal fun rampColors(primary: Long, secondary: Long, tertiary: Long, provided: List<Long>): List<Long> {
    val out = ArrayList<Long>(5)
    for (c in provided + listOf(primary, secondary, tertiary, STITCH_EMERALD_INK, STITCH_COBALT)) {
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
 *  - GLASS_CHROME: translucent tint over the backdrop for floating chrome only.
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

/** Optional Material You accent overlay (Android 12+). */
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

    // ---- Flagship (Stitch) named aliases -----------------------------------

    /** Page canvas (#F0F2F5 light / deep charcoal dark). */
    val canvas: Long get() = background

    /** Raised card fill (#FFFFFF light / elevated charcoal dark). */
    val card: Long get() = surface

    /** Recessed track / chip / inner row fill (#E6E9EF light). */
    val track: Long get() = surfaceVariant

    /** Primary ink (#111318 light). */
    val ink: Long get() = onBackground

    /** Secondary slate ink (#5A6270 light). */
    val slate: Long get() = onSurfaceVariant

    /** Obsidian fill for dark buttons, avatars and selected chips. */
    val obsidian: Long get() = if (isDark) 0xFFF2F4F7L else STITCH_OBSIDIAN
    val onObsidian: Long get() = if (isDark) STITCH_OBSIDIAN else ARGB_WHITE

    val emerald: Long get() = if (isDark) 0xFF10B981L else STITCH_EMERALD
    val emeraldInk: Long get() = if (isDark) onSuccessContainer else success
    val emeraldSolid: Long get() = STITCH_EMERALD_INK
    val onEmeraldSolid: Long get() = ARGB_WHITE
    val emeraldPill: Long get() = successContainer
    val onEmeraldPill: Long get() = onSuccessContainer

    val crimson: Long get() = if (isDark) 0xFFF87171L else STITCH_CRIMSON
    val crimsonInk: Long get() = onErrorContainer
    val crimsonSolid: Long get() = STITCH_CRIMSON
    val onCrimsonSolid: Long get() = ARGB_WHITE
    val crimsonPill: Long get() = errorContainer

    val cobalt: Long get() = if (isDark) 0xFF60A5FAL else STITCH_COBALT
    val cobaltInk: Long get() = if (isDark) 0xFF93C5FDL else 0xFF1D4ED8L
    val cobaltPill: Long get() = secondaryContainer
    val onCobaltPill: Long get() = onSecondaryContainer

    val amber: Long get() = if (isDark) 0xFFFBBF24L else STITCH_AMBER
    val amberInk: Long get() = onWarningContainer
    val amberPill: Long get() = warningContainer
    val onAmberPill: Long get() = onWarningContainer

    val violet: Long get() = if (isDark) 0xFFA78BFAL else 0xFF7C3AEDL
    val violetPill: Long get() = if (isDark) 0xFF2E1065L else 0xFFF5F3FFL
    val onVioletPill: Long get() = if (isDark) 0xFFDDD6FEL else 0xFF5B21B6L

    /** Hairline dividers / card outline. */
    val hairline: Long get() = if (isDark) 0xFF242932L else 0x14000000L

    // Brand monogram fills (constant across modes so logos stay recognizable).
    val brandNetflix: Long get() = BRAND_NETFLIX
    val brandIcloud: Long get() = BRAND_ICLOUD
    val brandFigma: Long get() = BRAND_FIGMA
    val brandOnePass: Long get() = BRAND_ONEPASS
    val brandSpotify: Long get() = BRAND_SPOTIFY
    val brandAdobe: Long get() = BRAND_ADOBE

    /** Overlays a Material You dynamic accent while keeping curated roles intact. */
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
// Resolver
// ---------------------------------------------------------------------------

private data class AccentSeed(
    val lightPrimary: Long,
    val lightContainer: Long,
    val lightOnContainer: Long,
    val darkPrimary: Long,
    val darkContainer: Long,
    val darkOnContainer: Long,
    val darkOnPrimary: Long = STITCH_OBSIDIAN
)

private val ACCENTS: Map<AccentKey, AccentSeed> = mapOf(
    AccentKey.DEFAULT to AccentSeed(
        lightPrimary = STITCH_EMERALD_INK, lightContainer = STITCH_EMERALD_PILL, lightOnContainer = STITCH_EMERALD_INK,
        darkPrimary = 0xFF34D399L, darkContainer = 0xFF063A2BL, darkOnContainer = 0xFF6EE7B7L
    ),
    AccentKey.COBALT to AccentSeed(
        lightPrimary = STITCH_COBALT, lightContainer = STITCH_COBALT_PILL, lightOnContainer = 0xFF1D4ED8L,
        darkPrimary = 0xFF60A5FAL, darkContainer = 0xFF172554L, darkOnContainer = 0xFFBFDBFEL
    ),
    AccentKey.MONO to AccentSeed(
        lightPrimary = STITCH_OBSIDIAN, lightContainer = STITCH_TRACK, lightOnContainer = STITCH_OBSIDIAN,
        darkPrimary = 0xFFF2F4F7L, darkContainer = 0xFF262B33L, darkOnContainer = 0xFFE5E7EBL
    ),
    AccentKey.MINT to AccentSeed(
        lightPrimary = 0xFF0F766EL, lightContainer = 0xFFCCFBF1L, lightOnContainer = 0xFF115E59L,
        darkPrimary = 0xFF5EEAD4L, darkContainer = 0xFF134E4AL, darkOnContainer = 0xFF99F6E4L
    ),
    AccentKey.CYAN to AccentSeed(
        lightPrimary = 0xFF0E7490L, lightContainer = 0xFFCFFAFEL, lightOnContainer = 0xFF155E75L,
        darkPrimary = 0xFF67E8F9L, darkContainer = 0xFF164E63L, darkOnContainer = 0xFFA5F3FCL
    ),
    AccentKey.VIOLET to AccentSeed(
        lightPrimary = 0xFF6D28D9L, lightContainer = 0xFFEDE9FEL, lightOnContainer = 0xFF5B21B6L,
        darkPrimary = 0xFFC4B5FDL, darkContainer = 0xFF4C1D95L, darkOnContainer = 0xFFDDD6FEL
    ),
    AccentKey.MAGENTA to AccentSeed(
        lightPrimary = 0xFFA21CAFL, lightContainer = 0xFFFAE8FFL, lightOnContainer = 0xFF86198FL,
        darkPrimary = 0xFFF0ABFCL, darkContainer = 0xFF701A75L, darkOnContainer = 0xFFFAE8FFL
    ),
    AccentKey.ROSE to AccentSeed(
        lightPrimary = 0xFFBE123CL, lightContainer = 0xFFFFE4E6L, lightOnContainer = 0xFF9F1239L,
        darkPrimary = 0xFFFDA4AFL, darkContainer = 0xFF881337L, darkOnContainer = 0xFFFFE4E6L
    ),
    AccentKey.CORAL to AccentSeed(
        lightPrimary = 0xFFC2410CL, lightContainer = 0xFFFFEDD5L, lightOnContainer = 0xFF9A3412L,
        darkPrimary = 0xFFFDBA74L, darkContainer = 0xFF7C2D12L, darkOnContainer = 0xFFFFEDD5L
    ),
    AccentKey.AMBER to AccentSeed(
        lightPrimary = 0xFFB45309L, lightContainer = STITCH_AMBER_PILL, lightOnContainer = 0xFF92400EL,
        darkPrimary = 0xFFFCD34DL, darkContainer = 0xFF78350FL, darkOnContainer = 0xFFFEF3C7L
    ),
    AccentKey.LIME to AccentSeed(
        lightPrimary = 0xFF4D7C0FL, lightContainer = 0xFFECFCCBL, lightOnContainer = 0xFF3F6212L,
        darkPrimary = 0xFFBEF264L, darkContainer = 0xFF365314L, darkOnContainer = 0xFFECFCCBL
    )
)

private val resolvedPaletteCache = java.util.concurrent.ConcurrentHashMap<Triple<ThemeKey, AccentKey, Boolean>, RenewalColors>()

private fun Color.argbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

/** Resolves the complete Layer 1 palette for a persisted theme key, accent key and mode. */
fun resolveRenewalColors(themeKey: String?, accentKey: String?, dark: Boolean): RenewalColors {
    val theme = ThemeKey.fromKey(themeKey)
    val accent = AccentKey.fromKey(accentKey)
    return resolveRenewalColors(theme, accent, dark)
}

/** Typed overload of [resolveRenewalColors] for callers that already hold enum keys. */
fun resolveRenewalColors(theme: ThemeKey, accent: AccentKey, dark: Boolean): RenewalColors =
    resolvedPaletteCache.getOrPut(Triple(theme, accent, dark)) {
        resolveRenewalColorsUncached(theme, accent, dark)
    }

private fun resolveRenewalColorsUncached(theme: ThemeKey, accent: AccentKey, dark: Boolean): RenewalColors {
    val seed = ACCENTS.getValue(accent)
    val primaryRaw = if (dark) seed.darkPrimary else seed.lightPrimary
    val onPrimaryRaw = if (dark) seed.darkOnPrimary else ARGB_WHITE
    val primary = if (dark) primaryRaw else ensureContrast(primaryRaw, ARGB_WHITE, 4.6f)
    val onPrimary = if (dark) ensureContrast(onPrimaryRaw, primary, 4.6f) else ARGB_WHITE
    val primaryContainerRaw = if (dark) seed.darkContainer else seed.lightContainer
    val onPrimaryContainerRaw = if (dark) seed.darkOnContainer else seed.lightOnContainer
    val primaryContainer = primaryContainerRaw
    val onPrimaryContainer = ensureContrast(onPrimaryContainerRaw, primaryContainer, 4.6f)

    // Neutral ramps: porcelain light with crisp white cards; charcoal dark with elevated cards.
    val background = if (dark) RENEWAL_DARK_CANVAS else RENEWAL_LIGHT_CANVAS
    val surface: Long
    val containerLowest: Long
    val containerLow: Long
    val container: Long
    val containerHigh: Long
    val containerHighest: Long
    val surfaceBright: Long
    val surfaceDim: Long
    val surfaceVariant: Long
    val inset: Long
    val inkRaw: Long
    val mutedRaw: Long
    val outline: Long
    if (dark) {
        surface = 0xFF16191EL
        containerLowest = background
        containerLow = 0xFF13161AL
        container = 0xFF191C22L
        containerHigh = 0xFF1F232AL
        containerHighest = 0xFF262B33L
        surfaceBright = 0xFF2D323BL
        surfaceDim = background
        surfaceVariant = 0xFF242932L
        inset = 0xFF12151AL
        inkRaw = 0xFFF4F6F8L
        mutedRaw = 0xFFA3ACB9L
        outline = 0xFF3A414DL
    } else {
        surface = ARGB_WHITE
        containerLowest = ARGB_WHITE
        containerLow = 0xFFF7F8FAL
        container = 0xFFEFF1F4L
        containerHigh = 0xFFE6E9EFL
        containerHighest = 0xFFDDE1E8L
        surfaceBright = ARGB_WHITE
        surfaceDim = background
        surfaceVariant = STITCH_TRACK
        inset = 0xFFF0F2F5L
        inkRaw = STITCH_INK
        mutedRaw = STITCH_SLATE
        outline = 0xFFD5DAE2L
    }
    val outlineVariant = if (dark) 0xFF2A2F38L else 0xFFE6E9EFL
    val surfaces = listOf(
        background, surface, surfaceDim, surfaceBright, containerLowest, containerLow,
        container, containerHigh, containerHighest, surfaceVariant, inset
    ).distinct()
    val ink = ensureContrastAll(inkRaw, surfaces, 7.2f)
    val muted = ensureContrastAll(mutedRaw, surfaces, 4.6f)

    // Status families — emerald / amber / crimson.
    val successFill = if (dark) 0xFF10B981L else STITCH_EMERALD_INK
    val success = if (dark) successFill else ensureContrast(successFill, ARGB_WHITE, 4.6f)
    val onSuccess = if (dark) ensureContrast(STITCH_OBSIDIAN, success, 4.6f) else ARGB_WHITE
    val successContainer = if (dark) 0xFF063A2BL else STITCH_EMERALD_PILL
    val onSuccessContainer = ensureContrast(if (dark) 0xFF6EE7B7L else STITCH_EMERALD_INK, successContainer, 4.7f)

    val warning = if (dark) 0xFFF59E0BL else 0xFFB45309L
    val onWarning = if (dark) ensureContrast(STITCH_OBSIDIAN, warning, 4.6f) else ARGB_WHITE
    val warningContainer = if (dark) 0xFF3B2506L else STITCH_AMBER_PILL
    val onWarningContainer = ensureContrast(if (dark) 0xFFFCD34DL else 0xFF92400EL, warningContainer, 4.7f)

    val error = if (dark) 0xFFF87171L else STITCH_CRIMSON
    val onError = if (dark) ensureContrast(STITCH_OBSIDIAN, error, 4.6f) else ARGB_WHITE
    val errorContainer = if (dark) 0xFF3B0D0DL else STITCH_CRIMSON_PILL
    val onErrorContainer = ensureContrast(if (dark) 0xFFFCA5A5L else STITCH_CRIMSON_INK, errorContainer, 4.7f)

    // Secondary = cobalt, tertiary = amber. Emphasize calm secondary reading roles.
    val secondary = if (dark) 0xFF60A5FAL else STITCH_COBALT
    val onSecondary = if (dark) ensureContrast(STITCH_OBSIDIAN, secondary, 4.6f) else ARGB_WHITE
    val secondaryContainer = if (dark) 0xFF172554L else STITCH_COBALT_PILL
    val onSecondaryContainer = ensureContrast(if (dark) 0xFFBFDBFEL else 0xFF1D4ED8L, secondaryContainer, 4.7f)

    val tertiary = if (dark) 0xFFFBBF24L else 0xFFB45309L
    val onTertiary = if (dark) ensureContrast(STITCH_OBSIDIAN, tertiary, 4.6f) else ARGB_WHITE
    val tertiaryContainer = if (dark) 0xFF3B2506L else STITCH_AMBER_PILL
    val onTertiaryContainer = ensureContrast(if (dark) 0xFFFDE68AL else 0xFF92400EL, tertiaryContainer, 4.7f)

    // Hero (metal pass): obsidian radial gradient with white ink and soft muted white.
    val heroStart = if (dark) 0xFF232833L else 0xFF232934L
    val heroEnd = if (dark) 0xFF0B0D11L else 0xFF0E1015L
    val onHero = ARGB_WHITE
    val onHeroMuted = ensureContrastAll(0xFFC7CCD6L, listOf(heroStart, heroEnd), 4.7f)

    val inverseSurface = ink
    val inverseOnSurface = if (dark) STITCH_OBSIDIAN else ARGB_WHITE

    // Chart ramp anchored on the resolved accent primary.
    val emeraldChart = if (dark) 0xFF34D399L else STITCH_EMERALD_INK
    val cobaltChart = if (dark) 0xFF60A5FAL else STITCH_COBALT
    val amberChart = if (dark) 0xFFFBBF24L else STITCH_AMBER
    val crimsonChart = if (dark) 0xFFF87171L else STITCH_CRIMSON
    val violetChart = if (dark) 0xFFA78BFAL else 0xFF7C3AEDL
    val chartBase = if (accent == AccentKey.DEFAULT) {
        listOf(primary, cobaltChart, amberChart, crimsonChart, violetChart)
    } else {
        listOf(primary, emeraldChart, cobaltChart, amberChart, crimsonChart)
    }
    // Accent anchors can collide with a ramp entry (e.g. cobalt accent vs the
    // cobalt chart slice); nudge duplicates so all five slices stay distinct.
    val chart = chartBase.mapIndexed { index, color ->
        if (index > 0 && chartBase.subList(0, index).contains(color)) {
            ensureContrast(color, primary, 1.6f)
        } else {
            color
        }
    }

    return RenewalColors(
        isDark = dark,
        themeKey = theme,
        accentKey = accent,
        background = background,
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
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        success = success,
        onSuccess = onSuccess,
        successContainer = successContainer,
        onSuccessContainer = onSuccessContainer,
        warning = warning,
        onWarning = onWarning,
        warningContainer = warningContainer,
        onWarningContainer = onWarningContainer,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        scrim = if (dark) 0xCC000000L else 0x66111318L,
        outline = outline,
        outlineVariant = outlineVariant,
        heroStart = heroStart,
        heroEnd = heroEnd,
        onHero = onHero,
        onHeroMuted = onHeroMuted,
        inset = inset,
        auroraA = emeraldChart,
        auroraB = cobaltChart,
        auroraC = amberChart,
        auroraD = violetChart,
        glowPrimary = primary,
        glowSecondary = emeraldChart,
        glassTint = surface,
        glassBorder = outlineVariant,
        glassHighlight = ARGB_WHITE,
        glassAlpha = if (dark) 0.72f else 0.86f,
        glassBlurDp = 18f,
        auroraIntensity = 0.22f,
        shadowTint = if (dark) ARGB_BLACK else 0x29111318L,
        catSubscription = emeraldChart,
        catTrial = crimsonChart,
        catWarranty = cobaltChart,
        catInsurance = violetChart,
        catOther = amberChart,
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
