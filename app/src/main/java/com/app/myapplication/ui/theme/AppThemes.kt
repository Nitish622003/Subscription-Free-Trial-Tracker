package com.app.myapplication.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.app.myapplication.R

enum class AppThemeId(val key: String) {
    SAGE("sage"),
    OCEAN("ocean"),
    CLAY("clay"),
    FOREST("forest"),
    SAND("sand"),
    MIDNIGHT("midnight"),
    ROSE("rose"),
    MONO("mono");

    companion object {
        fun fromKey(key: String?): AppThemeId =
            entries.firstOrNull { it.key == key } ?: SAGE
    }
}

@Composable
fun AppThemeId.label(): String = stringResource(
    when (this) {
        AppThemeId.SAGE -> R.string.app_theme_sage
        AppThemeId.OCEAN -> R.string.app_theme_ocean
        AppThemeId.CLAY -> R.string.app_theme_clay
        AppThemeId.FOREST -> R.string.app_theme_forest
        AppThemeId.SAND -> R.string.app_theme_sand
        AppThemeId.MIDNIGHT -> R.string.app_theme_midnight
        AppThemeId.ROSE -> R.string.app_theme_rose
        AppThemeId.MONO -> R.string.app_theme_mono
    }
)

@Composable
fun AppThemeId.blurb(): String = stringResource(
    when (this) {
        AppThemeId.SAGE -> R.string.app_theme_sage_hint
        AppThemeId.OCEAN -> R.string.app_theme_ocean_hint
        AppThemeId.CLAY -> R.string.app_theme_clay_hint
        AppThemeId.FOREST -> R.string.app_theme_forest_hint
        AppThemeId.SAND -> R.string.app_theme_sand_hint
        AppThemeId.MIDNIGHT -> R.string.app_theme_midnight_hint
        AppThemeId.ROSE -> R.string.app_theme_rose_hint
        AppThemeId.MONO -> R.string.app_theme_mono_hint
    }
)

data class ThemeSwatches(val primary: Color, val container: Color, val tertiary: Color)

fun AppThemeId.swatches(): ThemeSwatches = when (this) {
    AppThemeId.SAGE -> ThemeSwatches(Color(0xFF1F6B4F), Color(0xFFDFEEE4), Color(0xFF9A6A1B))
    AppThemeId.OCEAN -> ThemeSwatches(Color(0xFF1565A6), Color(0xFFDCEFFA), Color(0xFF0E7C86))
    AppThemeId.CLAY -> ThemeSwatches(Color(0xFFB3541E), Color(0xFFFBE3D3), Color(0xFF9A6A1B))
    AppThemeId.FOREST -> ThemeSwatches(Color(0xFF2E5E3A), Color(0xFFDDEBDC), Color(0xFF8A7A3C))
    AppThemeId.SAND -> ThemeSwatches(Color(0xFF8A6D2F), Color(0xFFF7ECD2), Color(0xFF7A4A2B))
    AppThemeId.MIDNIGHT -> ThemeSwatches(Color(0xFF5B7FB8), Color(0xFFD9E4F5), Color(0xFF9A6A1B))
    AppThemeId.ROSE -> ThemeSwatches(Color(0xFFA83A5B), Color(0xFFF9DEE6), Color(0xFF9A6A1B))
    AppThemeId.MONO -> ThemeSwatches(Color(0xFF2B2B2B), Color(0xFFE9E9E9), Color(0xFF777777))
}

fun AppThemeId.lightScheme(): ColorScheme = when (this) {
    AppThemeId.SAGE -> LightColorScheme
    AppThemeId.OCEAN -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFF1565A6), onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEFFA), onPrimaryContainer = Color(0xFF0B3D63),
        secondary = Color(0xFF5B7B8C), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE3EEF3), onSecondaryContainer = Color(0xFF25404E),
        tertiary = Color(0xFF0E7C86), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD3F0F0), onTertiaryContainer = Color(0xFF06484F),
        background = Color(0xFFF5F8FA), onBackground = Color(0xFF16232C),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF16232C),
        surfaceVariant = Color(0xFFE9F0F4), onSurfaceVariant = Color(0xFF4D6472),
        outline = Color(0xFFC3D2DB), outlineVariant = Color(0xFFDFE9EF),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.CLAY -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFFB3541E), onPrimary = Color.White,
        primaryContainer = Color(0xFFFBE3D3), onPrimaryContainer = Color(0xFF6B2E0D),
        secondary = Color(0xFF8C6E5A), onSecondary = Color.White,
        secondaryContainer = Color(0xFFF3E5DA), onSecondaryContainer = Color(0xFF4E3524),
        tertiary = Brass, onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF3E6C8), onTertiaryContainer = Color(0xFF5C4310),
        background = Color(0xFFFBF6F1), onBackground = Color(0xFF2C1D14),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF2C1D14),
        surfaceVariant = Color(0xFFF5E9DD), onSurfaceVariant = Color(0xFF77604E),
        outline = Color(0xFFE0CDBB), outlineVariant = Color(0xFFF0E2D3),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.FOREST -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFF2E5E3A), onPrimary = Color.White,
        primaryContainer = Color(0xFFDDEBDC), onPrimaryContainer = Color(0xFF16301C),
        secondary = Color(0xFF61755F), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE7EEE2), onSecondaryContainer = Color(0xFF2B3D2C),
        tertiary = Color(0xFF8A7A3C), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEFE8C8), onTertiaryContainer = Color(0xFF554A14),
        background = Color(0xFFF4F7F0), onBackground = Color(0xFF1B2A1D),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1B2A1D),
        surfaceVariant = Color(0xFFE8EEE0), onSurfaceVariant = Color(0xFF55664F),
        outline = Color(0xFFC7D2BC), outlineVariant = Color(0xFFDEE7D4),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.SAND -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFF8A6D2F), onPrimary = Color.White,
        primaryContainer = Color(0xFFF7ECD2), onPrimaryContainer = Color(0xFF54400F),
        secondary = Color(0xFF8A7A5E), onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1E8D4), onSecondaryContainer = Color(0xFF4E4230),
        tertiary = Color(0xFF7A4A2B), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0DCC8), onTertiaryContainer = Color(0xFF4A2B12),
        background = Color(0xFFFBF7EE), onBackground = Color(0xFF2E2618),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF2E2618),
        surfaceVariant = Color(0xFFF3ECDA), onSurfaceVariant = Color(0xFF75664A),
        outline = Color(0xFFDECFAC), outlineVariant = Color(0xFFEEE3C8),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.MIDNIGHT -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFF5B7FB8), onPrimary = Color.White,
        primaryContainer = Color(0xFFD9E4F5), onPrimaryContainer = Color(0xFF1E3355),
        secondary = Color(0xFF6B7E9E), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE4EAF4), onSecondaryContainer = Color(0xFF2E3E59),
        tertiary = Brass, onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF3E6C8), onTertiaryContainer = Color(0xFF5C4310),
        background = Color(0xFFF4F7FB), onBackground = Color(0xFF182334),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF182334),
        surfaceVariant = Color(0xFFE8EEF6), onSurfaceVariant = Color(0xFF54647D),
        outline = Color(0xFFC2CFE2), outlineVariant = Color(0xFFDFE8F2),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.ROSE -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFFA83A5B), onPrimary = Color.White,
        primaryContainer = Color(0xFFF9DEE6), onPrimaryContainer = Color(0xFF621E35),
        secondary = Color(0xFF8C6270), onSecondary = Color.White,
        secondaryContainer = Color(0xFFF6E4E9), onSecondaryContainer = Color(0xFF4E2A36),
        tertiary = Brass, onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF3E6C8), onTertiaryContainer = Color(0xFF5C4310),
        background = Color(0xFFFBF4F6), onBackground = Color(0xFF2E1820),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF2E1820),
        surfaceVariant = Color(0xFFF6E6EB), onSurfaceVariant = Color(0xFF75606A),
        outline = Color(0xFFE3C4CF), outlineVariant = Color(0xFFF1DCE3),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
    AppThemeId.MONO -> androidx.compose.material3.lightColorScheme(
        primary = Color(0xFF2B2B2B), onPrimary = Color.White,
        primaryContainer = Color(0xFFE9E9E9), onPrimaryContainer = Color(0xFF171717),
        secondary = Color(0xFF6E6E6E), onSecondary = Color.White,
        secondaryContainer = Color(0xFFEEEEEE), onSecondaryContainer = Color(0xFF333333),
        tertiary = Color(0xFF777777), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0CF9F), onTertiaryContainer = Color(0xFF5C4310),
        background = Color(0xFFF7F7F7), onBackground = Color(0xFF1A1A1A),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1A1A1A),
        surfaceVariant = Color(0xFFEFEFEF), onSurfaceVariant = Color(0xFF5F5F5F),
        outline = Color(0xFFD4D4D4), outlineVariant = Color(0xFFE6E6E6),
        error = ErrorLight, onError = Color.White,
        errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight
    )
}

fun AppThemeId.darkScheme(): ColorScheme = when (this) {
    AppThemeId.SAGE -> DarkColorScheme
    AppThemeId.OCEAN -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFF7AB8E8), onPrimary = Color(0xFF082A44),
        primaryContainer = Color(0xFF1D4E74), onPrimaryContainer = Color(0xFFC8E6FA),
        secondary = Color(0xFFA9C2D4), onSecondary = Color(0xFF12242F),
        secondaryContainer = Color(0xFF22363F), onSecondaryContainer = Color(0xFFCFE2EE),
        tertiary = Color(0xFF6FC7C9), onTertiary = Color(0xFF06393E),
        tertiaryContainer = Color(0xFF173F42), onTertiaryContainer = Color(0xFFBFE9E9),
        background = Color(0xFF0D1419), onBackground = Color(0xFFE6EFF5),
        surface = Color(0xFF182229), onSurface = Color(0xFFE6EFF5),
        surfaceVariant = Color(0xFF222E36), onSurfaceVariant = Color(0xFFA9BCC7),
        outline = Color(0xFF3A4C58), outlineVariant = Color(0xFF2B3A44),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.CLAY -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFE8A678), onPrimary = Color(0xFF4A2410),
        primaryContainer = Color(0xFF6E3A1E), onPrimaryContainer = Color(0xFFF9DCC8),
        secondary = Color(0xFFD0B4A0), onSecondary = Color(0xFF2E2018),
        secondaryContainer = Color(0xFF3A2C22), onSecondaryContainer = Color(0xFFF0DDCE),
        tertiary = BrassDark, onTertiary = BackgroundDark,
        tertiaryContainer = Color(0xFF4A3A18), onTertiaryContainer = Color(0xFFE8CFA0),
        background = Color(0xFF171110), onBackground = Color(0xFFF3E9E0),
        surface = Color(0xFF211916), onSurface = Color(0xFFF3E9E0),
        surfaceVariant = Color(0xFF2E241F), onSurfaceVariant = Color(0xFFC7B3A3),
        outline = Color(0xFF4D3D33), outlineVariant = Color(0xFF3A2E27),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.FOREST -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFF8FCB9B), onPrimary = Color(0xFF0F2E16),
        primaryContainer = Color(0xFF24492E), onPrimaryContainer = Color(0xFFCDEBD3),
        secondary = Color(0xFFB7C9B2), onSecondary = Color(0xFF18251A),
        secondaryContainer = Color(0xFF2B382B), onSecondaryContainer = Color(0xFFD8E8D2),
        tertiary = Color(0xFFD3C47A), onTertiary = Color(0xFF37300A),
        tertiaryContainer = Color(0xFF45401C), onTertiaryContainer = Color(0xFFEEE3B0),
        background = Color(0xFF0E1510), onBackground = Color(0xFFE7EFE4),
        surface = Color(0xFF182118), onSurface = Color(0xFFE7EFE4),
        surfaceVariant = Color(0xFF232E23), onSurfaceVariant = Color(0xFFACBCAB),
        outline = Color(0xFF3A4A38), outlineVariant = Color(0xFF2C392B),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.SAND -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFDCC07E), onPrimary = Color(0xFF3D2E0A),
        primaryContainer = Color(0xFF5C4A22), onPrimaryContainer = Color(0xFFF3E5C0),
        secondary = Color(0xFFCFC0A2), onSecondary = Color(0xFF2E2617),
        secondaryContainer = Color(0xFF38311F), onSecondaryContainer = Color(0xFFEBDFC4),
        tertiary = Color(0xFFE0A878), onTertiary = Color(0xFF4A2410),
        tertiaryContainer = Color(0xFF5A3A20), onTertiaryContainer = Color(0xFFF9D0AA),
        background = Color(0xFF161310), onBackground = Color(0xFFF1EAD9),
        surface = Color(0xFF201C16), onSurface = Color(0xFFF1EAD9),
        surfaceVariant = Color(0xFF2D2820), onSurfaceVariant = Color(0xFFC2B69F),
        outline = Color(0xFF4D4634), outlineVariant = Color(0xFF3B3628),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.MIDNIGHT -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFF9DBEE8), onPrimary = Color(0xFF12263F),
        primaryContainer = Color(0xFF2C4A75), onPrimaryContainer = Color(0xFFD2E3FA),
        secondary = Color(0xFFB4C4DC), onSecondary = Color(0xFF1A2638),
        secondaryContainer = Color(0xFF2B3648), onSecondaryContainer = Color(0xFFDCE7F5),
        tertiary = BrassDark, onTertiary = BackgroundDark,
        tertiaryContainer = Color(0xFF4A3A18), onTertiaryContainer = Color(0xFFE8CFA0),
        background = Color(0xFF0D1219), onBackground = Color(0xFFE6EEF8),
        surface = Color(0xFF171F2B), onSurface = Color(0xFFE6EEF8),
        surfaceVariant = Color(0xFF222C3C), onSurfaceVariant = Color(0xFFABBAD1),
        outline = Color(0xFF3A4C66), outlineVariant = Color(0xFF2B3A50),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.ROSE -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFE79FB3), onPrimary = Color(0xFF4A1428),
        primaryContainer = Color(0xFF6E2A42), onPrimaryContainer = Color(0xFFFADCE4),
        secondary = Color(0xFFD4A9B6), onSecondary = Color(0xFF331A24),
        secondaryContainer = Color(0xFF3E272F), onSecondaryContainer = Color(0xFFF3DCE3),
        tertiary = BrassDark, onTertiary = BackgroundDark,
        tertiaryContainer = Color(0xFF4A3A18), onTertiaryContainer = Color(0xFFE8CFA0),
        background = Color(0xFF160F12), onBackground = Color(0xFFF7E8EC),
        surface = Color(0xFF20181C), onSurface = Color(0xFFF7E8EC),
        surfaceVariant = Color(0xFF2E2228), onSurfaceVariant = Color(0xFFC9AEB8),
        outline = Color(0xFF4D3640), outlineVariant = Color(0xFF3B2A31),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
    AppThemeId.MONO -> androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFD8D8D8), onPrimary = Color(0xFF1A1A1A),
        primaryContainer = Color(0xFF3A3A3A), onPrimaryContainer = Color(0xFFF0F0F0),
        secondary = Color(0xFFB8B8B8), onSecondary = Color(0xFF222222),
        secondaryContainer = Color(0xFF2C2C2C), onSecondaryContainer = Color(0xFFF0F0F0),
        tertiary = Color(0xFFF0CF9F), onTertiary = Color(0xFF3D2E0A),
        tertiaryContainer = Color(0xFF4A3A18), onTertiaryContainer = Color(0xFFE8CFA0),
        background = Color(0xFF0F0F0F), onBackground = Color(0xFFECECEC),
        surface = Color(0xFF1B1B1B), onSurface = Color(0xFFECECEC),
        surfaceVariant = Color(0xFF282828), onSurfaceVariant = Color(0xFFB0B0B0),
        outline = Color(0xFF454545), outlineVariant = Color(0xFF333333),
        error = ErrorDark, onError = BackgroundDark,
        errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark
    )
}
