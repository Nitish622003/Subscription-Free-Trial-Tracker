package com.app.myapplication

import com.app.myapplication.data.AccentDefaults
import com.app.myapplication.data.Backup
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.data.SurfaceEffectDefaults
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.RenewalColorResolver
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.resolveRenewalColors
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guardrails for persisted appearance keys. The M3 rework may change how these keys
 * render, but saved preferences and older backups must always resolve safely.
 */
class ThemeGuardrailTest {

    private val themeKeys = listOf("sage", "ocean", "clay", "forest", "sand", "midnight", "rose", "mono", "cupertino")
    private val accentKeys = listOf("default", "mint", "cyan", "cobalt", "violet", "magenta", "rose", "coral", "amber", "lime", "mono")
    private val effectKeys = listOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")

    private fun settingsJson(
        appThemeKey: String? = null,
        accentKey: String? = null,
        surfaceEffectKey: String? = null
    ): String = buildString {
        append("""{"version":7,"settings":{"currencyCode":"USD","defaultLeadDays":2,"themeMode":"system","monthlyBudgetMinor":0""")
        if (appThemeKey != null) append(",\"appThemeKey\":\"$appThemeKey\"")
        if (accentKey != null) append(",\"accentKey\":\"$accentKey\"")
        if (surfaceEffectKey != null) append(",\"surfaceEffectKey\":\"$surfaceEffectKey\"")
        append("},\"items\":[]}")
    }

    @Test
    fun persistedThemeKeysResolveAcrossEnumSettingsAndBackup() {
        assertEquals(themeKeys.toSet(), ThemeKey.entries.map { it.key }.toSet())
        assertEquals(themeKeys.toSet(), SettingsRepository.APP_THEME_KEYS)
        themeKeys.forEach { key ->
            assertEquals(key, ThemeKey.fromKey(key).key)
            val imported = Backup.importJsonDetailed(settingsJson(appThemeKey = key)).settings
            assertEquals("backup theme $key", key, imported?.appThemeKey)
        }
        listOf(null, "", "SAGE", "sage ", "not-a-theme").forEach { bad ->
            assertEquals(ThemeKey.SAGE, ThemeKey.fromKey(bad))
        }
        assertEquals("sage", Backup.importJsonDetailed(settingsJson(appThemeKey = "unknown")).settings?.appThemeKey)
    }

    @Test
    fun persistedAccentKeysResolveAcrossEnumSettingsAndBackup() {
        assertEquals(accentKeys.toSet(), AccentKey.entries.map { it.key }.toSet())
        assertEquals(accentKeys.toSet(), AccentDefaults.KEYS)
        assertEquals(accentKeys.toSet(), SettingsRepository.ACCENT_KEYS)
        accentKeys.forEach { key ->
            assertEquals(key, AccentKey.fromKey(key).key)
            assertEquals(key, AccentDefaults.sanitize(key))
            val imported = Backup.importJsonDetailed(settingsJson(accentKey = key)).settings
            assertEquals("backup accent $key", key, imported?.accentKey)
        }
        listOf(null, "", "MINT", "mint ", "not-an-accent", "<script>").forEach { bad ->
            assertEquals(AccentKey.DEFAULT, AccentKey.fromKey(bad))
            assertEquals(AccentDefaults.DEFAULT, AccentDefaults.sanitize(bad))
        }
        assertEquals("default", Backup.importJsonDetailed(settingsJson(accentKey = "unknown")).settings?.accentKey)
    }

    @Test
    fun persistedEffectKeysResolveAcrossEnumSettingsAndBackup() {
        assertEquals(effectKeys.toSet(), SurfaceEffectDefaults.KEYS)
        assertEquals(effectKeys.toSet(), SettingsRepository.SURFACE_EFFECT_KEYS)
        assertEquals(effectKeys.toSet(), Backup.SURFACE_EFFECT_KEYS)
        effectKeys.forEach { key ->
            assertEquals(key, SurfaceEffectDefaults.sanitize(key))
            val imported = Backup.importJsonDetailed(settingsJson(surfaceEffectKey = key)).settings
            assertEquals("backup effect $key", key, imported?.surfaceEffectKey)
        }
        listOf(null, "", "GLASS", "glass ", "not-an-effect", "<script>").forEach { bad ->
            assertEquals(SurfaceEffectDefaults.DEFAULT, SurfaceEffectDefaults.sanitize(bad))
        }
        assertEquals("glass", Backup.importJsonDetailed(settingsJson(surfaceEffectKey = "unknown")).settings?.surfaceEffectKey)
    }

    @Test
    fun olderBackupsWithoutAppearanceKeysUseDefaults() {
        val settings = Backup.importJsonDetailed(
            """{"version":4,"settings":{"currencyCode":"EUR"},"items":[]}"""
        ).settings
        assertEquals("sage", settings?.appThemeKey)
        assertEquals("default", settings?.accentKey)
        assertEquals("glass", settings?.surfaceEffectKey)
    }

    @Test
    fun everyThemeAccentPairResolvesInBothModes() {
        ThemeKey.entries.forEach { theme ->
            AccentKey.entries.forEach { accent ->
                listOf(false, true).forEach { dark ->
                    val colors = resolveRenewalColors(theme, accent, dark)
                    listOf(
                        colors.background,
                        colors.surface,
                        colors.surfaceContainerHigh,
                        colors.onBackground,
                        colors.onSurface,
                        colors.primary,
                        colors.onPrimary,
                        colors.onSurfaceVariant
                    ).forEach { argb ->
                        assertEquals(
                            "opaque token for ${theme.key}/${accent.key}/dark=$dark",
                            0xFFL,
                            (argb ushr 24) and 0xFFL
                        )
                    }
                    assertEquals(
                        colors.primary.toInt(),
                        RenewalColorResolver.primaryArgb(theme.key, accent.key, dark)
                    )
                }
            }
        }
        assertEquals("sage", Backup.importJsonDetailed(settingsJson()).settings?.appThemeKey)
    }
}
