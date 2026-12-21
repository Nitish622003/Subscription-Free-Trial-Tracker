package com.app.myapplication.ui.design.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.core.view.WindowCompat

/** Packed ARGB Long -> Compose Color. */
fun Long.toColor(): Color = Color(this.toInt())

/** Resolved token set for the current theme + accent + light/dark mode. */
val LocalAppTokens = staticCompositionLocalOf<ThemeTokens> {
    error("ThemeTokens not provided — wrap content in RenewalsTheme")
}

val LocalAppTheme = staticCompositionLocalOf { AppThemeId.SAGE }
val LocalAccentId = staticCompositionLocalOf { AccentId.DEFAULT }
val LocalSurfaceEffect = staticCompositionLocalOf { SurfaceEffectId.GLASS }
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Convenience accessors used across screens instead of per-file CompositionLocal lookups. */
object AppTheme {
    val tokens: ThemeTokens
        @Composable @ReadOnlyComposable get() = LocalAppTokens.current
    val shapes: AppShapes
        @Composable @ReadOnlyComposable get() = LocalAppShapes.current
    val type: AppTypography
        @Composable @ReadOnlyComposable get() = LocalAppTypography.current
    val theme: AppThemeId
        @Composable @ReadOnlyComposable get() = LocalAppTheme.current
    val accent: AccentId
        @Composable @ReadOnlyComposable get() = LocalAccentId.current
    val effect: SurfaceEffectId
        @Composable @ReadOnlyComposable get() = LocalSurfaceEffect.current
    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
    val dark: Boolean
        @Composable @ReadOnlyComposable get() = tokens.isDark
}

/** Converts a token palette into a complete Material 3 ColorScheme (no dynamic color). */
fun ThemeTokens.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary.toColor(),
        onPrimary = onPrimary.toColor(),
        primaryContainer = primaryContainer.toColor(),
        onPrimaryContainer = onPrimaryContainer.toColor(),
        inversePrimary = if (isDark) primary.toColor() else tertiary.toColor(),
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
        surfaceVariant = surfaceHigh.toColor(),
        onSurfaceVariant = muted.toColor(),
        surfaceTint = primary.toColor(),
        inverseSurface = onBackground.toColor(),
        inverseOnSurface = background.toColor(),
        error = error.toColor(),
        onError = onError.toColor(),
        errorContainer = errorContainer.toColor(),
        onErrorContainer = onErrorContainer.toColor(),
        outline = outline.toColor(),
        outlineVariant = outlineSoft.toColor(),
        scrim = scrim.toColor(),
        surfaceBright = surfaceHigh.toColor(),
        surfaceDim = background.toColor(),
        surfaceContainerLowest = background.toColor(),
        surfaceContainerLow = surface.toColor(),
        surfaceContainer = surface.toColor(),
        surfaceContainerHigh = surfaceHigh.toColor(),
        surfaceContainerHighest = surfaceHigh.toColor()
    )
}

/** Material 3 typography derived from the extended [AppTypography] scale. */
fun AppTypography.toMaterialTypography(): Typography = Typography(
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Root theme for the rebuilt UI. Replaces every color, shape and type role with
 * the token-driven system so Material components automatically inherit the
 * selected palette personality (Aurora Glass, Electric Cobalt, Porcelain
 * Editorial, Editorial Glass, Editorial Mono).
 */
@Composable
fun RenewalsTheme(
    themeKey: String = AppThemeId.SAGE.key,
    accentKey: String = AccentId.DEFAULT.key,
    effectKey: String = SurfaceEffectId.GLASS.key,
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberReducedMotion(),
    content: @Composable () -> Unit
) {
    val theme = remember(themeKey) { AppThemeId.fromKey(themeKey) }
    val accent = remember(accentKey) { AccentId.fromKey(accentKey) }
    val effect = remember(effectKey) { SurfaceEffectId.fromKey(effectKey) }
    val tokens = remember(theme, accent, darkTheme) { ThemeRegistry.tokens(theme.key, accent.key, darkTheme) }
    val colorScheme = remember(tokens) { tokens.toColorScheme() }
    val shapes = remember(theme.family) { appShapes(theme.family.cornerScale) }
    val typography = remember { appTypographyFor(theme.family) }
    val materialTypography = remember(typography) { typography.toMaterialTypography() }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !tokens.isDark
            controller.isAppearanceLightNavigationBars = !tokens.isDark
        }
    }

    CompositionLocalProvider(
        LocalAppTokens provides tokens,
        LocalAppTheme provides theme,
        LocalAccentId provides accent,
        LocalSurfaceEffect provides effect,
        LocalAppShapes provides shapes,
        LocalAppTypography provides typography,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes.toMaterialShapes(),
            typography = materialTypography,
            content = content
        )
    }
}

/** Accent-tinted text style helper for the hero amounts. */
internal fun TextStyle.withTnum(): TextStyle = copy(fontFeatureSettings = "tnum")
