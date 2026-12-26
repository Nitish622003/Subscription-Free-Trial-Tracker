package com.app.myapplication.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.DynamicMaterialExpressiveTheme
import com.materialkolor.material3.DynamicMaterialThemeState
import com.materialkolor.material3.rememberDynamicColorScheme
import com.materialkolor.material3.rememberDynamicMaterialThemeState

/** Packed ARGB Long -> Compose Color. */
fun Long.toColor(): Color = Color(this.toInt())

private fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

/** Resolved Layer 1 colours for the current theme + accent + mode. */
val LocalRenewalColors = staticCompositionLocalOf<RenewalColors> {
    error("RenewalColors not provided - wrap content in RenewalsTheme")
}

/** Collapsed effect treatment for the active persisted effect key. */
val LocalSurfaceTreatment = staticCompositionLocalOf { SurfaceTreatment.GLASS_CHROME }

/** Convenience accessors for Layer 1 tokens and theme hosts. */
object RenewalTheme {
    val colors: RenewalColors
        @Composable @ReadOnlyComposable get() = LocalRenewalColors.current
    val typography: RenewalTypography
        @Composable @ReadOnlyComposable get() = LocalRenewalTypography.current
    val shapes: RenewalShapes
        @Composable @ReadOnlyComposable get() = LocalRenewalShapes.current
    val treatment: SurfaceTreatment
        @Composable @ReadOnlyComposable get() = LocalSurfaceTreatment.current
    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
    val haptics: RenewalHaptics
        @Composable @ReadOnlyComposable get() = LocalRenewalHaptics.current
            ?: error("RenewalHaptics not provided - wrap content in RenewalsTheme")
}

/** Converts Layer 1 semantic tokens into a complete Material 3 ColorScheme. */
fun RenewalColors.toColorScheme(): ColorScheme =
    toColorScheme(if (isDark) darkColorScheme() else lightColorScheme())

/** Overlays curated Layer 1 tokens onto a generated MaterialKolor base scheme. */
fun RenewalColors.toColorScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        primary = primary.toColor(),
        onPrimary = onPrimary.toColor(),
        primaryContainer = primaryContainer.toColor(),
        onPrimaryContainer = onPrimaryContainer.toColor(),
        inversePrimary = inversePrimary.toColor(),
        secondary = secondary.toColor(),
        onSecondary = onSecondary.toColor(),
        secondaryContainer = secondaryContainer.toColor(),
        onSecondaryContainer = onSecondaryContainer.toColor(),
        tertiary = tertiary.toColor(),
        onTertiary = onTertiary.toColor(),
        tertiaryContainer = tertiaryContainer.toColor(),
        onTertiaryContainer = onTertiaryContainer.toColor(),
        background = background.toColor(),
        onBackground = onBackground.toColor(),
        surface = surface.toColor(),
        onSurface = onSurface.toColor(),
        surfaceVariant = surfaceVariant.toColor(),
        onSurfaceVariant = onSurfaceVariant.toColor(),
        surfaceTint = surfaceTint.toColor(),
        inverseSurface = inverseSurface.toColor(),
        inverseOnSurface = inverseOnSurface.toColor(),
        error = error.toColor(),
        onError = onError.toColor(),
        errorContainer = errorContainer.toColor(),
        onErrorContainer = onErrorContainer.toColor(),
        outline = outline.toColor(),
        outlineVariant = outlineVariant.toColor(),
        scrim = scrim.toColor(),
        surfaceBright = surfaceBright.toColor(),
        surfaceDim = surfaceDim.toColor(),
        surfaceContainerLowest = surfaceContainerLowest.toColor(),
        surfaceContainerLow = surfaceContainerLow.toColor(),
        surfaceContainer = surfaceContainer.toColor(),
        surfaceContainerHigh = surfaceContainerHigh.toColor(),
        surfaceContainerHighest = surfaceContainerHighest.toColor()
    )
}

private fun ColorScheme.toDynamicAccentArgb(): DynamicAccentArgb = DynamicAccentArgb(
    primary = primary.toArgbLong(),
    onPrimary = onPrimary.toArgbLong(),
    primaryContainer = primaryContainer.toArgbLong(),
    onPrimaryContainer = onPrimaryContainer.toArgbLong(),
    inversePrimary = inversePrimary.toArgbLong(),
    secondary = secondary.toArgbLong(),
    onSecondary = onSecondary.toArgbLong(),
    secondaryContainer = secondaryContainer.toArgbLong(),
    onSecondaryContainer = onSecondaryContainer.toArgbLong(),
    tertiary = tertiary.toArgbLong(),
    onTertiary = onTertiary.toArgbLong(),
    tertiaryContainer = tertiaryContainer.toArgbLong(),
    onTertiaryContainer = onTertiaryContainer.toArgbLong(),
    outline = outline.toArgbLong(),
    outlineVariant = outlineVariant.toArgbLong()
)

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun rememberDynamicAccent(dark: Boolean): DynamicAccentArgb {
    val context = LocalContext.current
    val scheme = remember(context, dark) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    return remember(scheme) { scheme.toDynamicAccentArgb() }
}

// ---------------------------------------------------------------------------
// Edge-to-edge + system-bar host
// ---------------------------------------------------------------------------

private const val LIGHT_NAV_BAR_SCRIM = 0xE6FFFFFF.toInt()
private const val DARK_NAV_BAR_SCRIM = 0x801B1B1B.toInt()

/**
 * Single entry point for enabling edge-to-edge in activities. Call in onCreate before
 * setContent; [RenewalsTheme] keeps the bar icons and transparency in sync with the
 * resolved appearance (which can differ from the system dark-mode setting). Uses the
 * platform edge-to-edge scrims on API < 29 so legacy navigation bars keep contrast.
 */
fun ComponentActivity.enableRenewalEdgeToEdge() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(
            lightScrim = android.graphics.Color.TRANSPARENT,
            darkScrim = android.graphics.Color.TRANSPARENT
        ),
        navigationBarStyle = SystemBarStyle.auto(
            lightScrim = LIGHT_NAV_BAR_SCRIM,
            darkScrim = DARK_NAV_BAR_SCRIM
        )
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Applies transparent system bars and matching light/dark icons for the active theme. */
private fun configureRenewalSystemBars(view: View, dark: Boolean) {
    val window = view.context.findActivity()?.window ?: return
    WindowCompat.setDecorFitsSystemWindows(window, false)
    @Suppress("DEPRECATION")
    run {
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
    val controller = WindowCompat.getInsetsController(window, view)
    controller.isAppearanceLightStatusBars = !dark
    controller.isAppearanceLightNavigationBars = !dark
}

/**
 * Root Material 3 theme host.
 *
 * @param dynamicColorEnabled opt-in Material You accent overlay (Android 12+). Defaults to
 * false; when enabled it only replaces accent/outline roles. The dark canvas stays true
 * black, the surface ramp, status colours, hero and charts stay curated.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RenewalsTheme(
    themeKey: String = ThemeKey.SAGE.key,
    accentKey: String = AccentKey.DEFAULT.key,
    effectKey: String = "glass",
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberReducedMotion(),
    dynamicColorEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseColors = remember(themeKey, accentKey, darkTheme) {
        resolveRenewalColors(themeKey, accentKey, darkTheme)
    }
    val inPreview = LocalInspectionMode.current
    val dynamicAccent: DynamicAccentArgb? = if (
        dynamicColorEnabled && !inPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        rememberDynamicAccent(darkTheme)
    } else {
        null
    }
    val colors = remember(baseColors, dynamicAccent) {
        if (dynamicAccent != null) baseColors.withDynamicAccent(dynamicAccent) else baseColors
    }
    val typography = remember { renewalTypography() }
    val materialTypography = remember(typography) { typography.toMaterialTypography() }
    val shapes = remember { RenewalShapes() }
    val materialShapes = remember(shapes) { shapes.toMaterialShapes() }
    val treatment = remember(effectKey) { surfaceTreatmentFor(effectKey) }
    val haptics = rememberRenewalHaptics()

    // MaterialKolor TonalSpot (SPEC_2025) generates the clean tonal base; curated Layer 1
    // tokens then overlay it so the neutral canvases, status and charts stay locked.
    val seedColor = colors.primary.toColor()
    val tonalBase = rememberDynamicColorScheme(
        seedColor = seedColor,
        isDark = colors.isDark,
        isAmoled = colors.isDark,
        style = PaletteStyle.TonalSpot,
        specVersion = ColorSpec.SpecVersion.SPEC_2025
    )
    val curatedScheme = remember(colors, tonalBase) {
        colors.toColorScheme(tonalBase)
    }
    val modifyColorScheme = remember(curatedScheme) {
        val modifier: DynamicMaterialThemeState.(ColorScheme) -> ColorScheme = { _ -> curatedScheme }
        modifier
    }
    val expressiveState = rememberDynamicMaterialThemeState(
        seedColor = seedColor,
        isDark = colors.isDark,
        isAmoled = colors.isDark,
        style = PaletteStyle.TonalSpot,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        modifyColorScheme = modifyColorScheme
    )
    val motionScheme = remember { MotionScheme.expressive() }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect { configureRenewalSystemBars(view, colors.isDark) }
    }

    CompositionLocalProvider(
        LocalRenewalColors provides colors,
        LocalRenewalTypography provides typography,
        LocalRenewalShapes provides shapes,
        LocalSurfaceTreatment provides treatment,
        LocalReducedMotion provides reducedMotion,
        LocalRenewalHaptics provides haptics
    ) {
        DynamicMaterialExpressiveTheme(
            state = expressiveState,
            motionScheme = motionScheme,
            shapes = materialShapes,
            typography = materialTypography,
            content = content
        )
    }
}
