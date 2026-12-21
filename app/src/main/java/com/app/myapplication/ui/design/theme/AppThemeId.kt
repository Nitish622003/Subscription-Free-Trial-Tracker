package com.app.myapplication.ui.design.theme

import androidx.annotation.StringRes
import com.app.myapplication.R

/**
 * Visual families control corner personality and structural layout variants (for example
 * the native grouped chrome used by SYSTEM_GLASS). Typography is universal across all
 * families, and surface treatment is chosen independently via [SurfaceEffectId].
 */
enum class AppThemeFamily(val cornerScale: Float) {
    AURORA_GLASS(cornerScale = 1.0f),
    ELECTRIC_COBALT(cornerScale = 1.12f),
    PORCELAIN_EDITORIAL(cornerScale = 0.72f),
    EDITORIAL_GLASS(cornerScale = 0.94f),
    EDITORIAL_MONO(cornerScale = 0.42f),

    /**
     * Platform-native family: crisp grouped-list corners and native structural variants
     * (tab bar, alert, switch) when the active theme uses this family.
     */
    SYSTEM_GLASS(cornerScale = 0.66f)
}

/** The 8 persisted theme keys stay unchanged; each maps to a new visual identity. */
enum class AppThemeId(
    val key: String,
    val family: AppThemeFamily,
    @StringRes val nameRes: Int,
    @StringRes val blurbRes: Int
) {
    SAGE("sage", AppThemeFamily.AURORA_GLASS, R.string.app_theme_sage, R.string.app_theme_sage_hint),
    OCEAN("ocean", AppThemeFamily.ELECTRIC_COBALT, R.string.app_theme_ocean, R.string.app_theme_ocean_hint),
    CLAY("clay", AppThemeFamily.PORCELAIN_EDITORIAL, R.string.app_theme_clay, R.string.app_theme_clay_hint),
    FOREST("forest", AppThemeFamily.AURORA_GLASS, R.string.app_theme_forest, R.string.app_theme_forest_hint),
    SAND("sand", AppThemeFamily.PORCELAIN_EDITORIAL, R.string.app_theme_sand, R.string.app_theme_sand_hint),
    MIDNIGHT("midnight", AppThemeFamily.ELECTRIC_COBALT, R.string.app_theme_midnight, R.string.app_theme_midnight_hint),
    ROSE("rose", AppThemeFamily.EDITORIAL_GLASS, R.string.app_theme_rose, R.string.app_theme_rose_hint),
    MONO("mono", AppThemeFamily.EDITORIAL_MONO, R.string.app_theme_mono, R.string.app_theme_mono_hint),

    /** Native-system style: grouped surfaces, hairline separators, one clear blue. */
    CUPERTINO("cupertino", AppThemeFamily.SYSTEM_GLASS, R.string.app_theme_cupertino, R.string.app_theme_cupertino_hint);

    companion object {
        fun fromKey(key: String?): AppThemeId = entries.firstOrNull { it.key == key } ?: SAGE
    }
}

/** Accent Swap choices. `default` keeps the selected theme's native accent. */
enum class AccentId(val key: String, @StringRes val labelRes: Int) {
    DEFAULT("default", R.string.accent_default),
    MINT("mint", R.string.accent_mint),
    CYAN("cyan", R.string.accent_cyan),
    COBALT("cobalt", R.string.accent_cobalt),
    VIOLET("violet", R.string.accent_violet),
    MAGENTA("magenta", R.string.accent_magenta),
    ROSE("rose", R.string.accent_rose),
    CORAL("coral", R.string.accent_coral),
    AMBER("amber", R.string.accent_amber),
    LIME("lime", R.string.accent_lime),
    MONO("mono", R.string.accent_mono);

    companion object {
        fun fromKey(key: String?): AccentId = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/**
 * Surface Effect axis: independent from the palette theme and accent. Controls how cards,
 * floating chrome, sheets, rows and the backdrop itself render. Persisted separately so
 * any effect can be paired with any of the 9 themes.
 */
enum class SurfaceEffectId(
    val key: String,
    @StringRes val nameRes: Int,
    @StringRes val blurbRes: Int
) {
    GLASS("glass", R.string.surface_effect_glass, R.string.surface_effect_glass_hint),
    SOLID("solid", R.string.surface_effect_solid, R.string.surface_effect_solid_hint),
    SOFT("soft", R.string.surface_effect_soft, R.string.surface_effect_soft_hint),
    TINTED("tinted", R.string.surface_effect_tinted, R.string.surface_effect_tinted_hint),
    NEUMORPHIC("neumorphic", R.string.surface_effect_neumorphic, R.string.surface_effect_neumorphic_hint),
    OUTLINE("outline", R.string.surface_effect_outline, R.string.surface_effect_outline_hint);

    companion object {
        fun fromKey(key: String?): SurfaceEffectId = entries.firstOrNull { it.key == key } ?: GLASS
    }
}
