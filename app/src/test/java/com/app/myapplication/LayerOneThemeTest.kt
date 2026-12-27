package com.app.myapplication

import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.ui.theme.ARGB_WHITE
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.DynamicAccentArgb
import com.app.myapplication.ui.theme.RENEWAL_DARK_CANVAS
import com.app.myapplication.ui.theme.RENEWAL_DARK_SURFACE
import com.app.myapplication.ui.theme.RENEWAL_LIGHT_CANVAS
import com.app.myapplication.ui.theme.RenewalColorResolver
import com.app.myapplication.ui.theme.SurfaceTreatment
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.argbLuminance
import com.app.myapplication.ui.theme.contrastRatio
import com.app.myapplication.ui.theme.resolveRenewalColors
import com.app.myapplication.ui.theme.surfaceTreatmentFor
import com.app.myapplication.ui.theme.toColor
import com.app.myapplication.ui.theme.toColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Step 1 Layer 1 colour foundation contracts:
 *  - all 9 themes x 11 accents x light/dark resolve to opaque semantic tokens;
 *  - canvases are neutral (porcelain light / charcoal dark) with a strictly stepped ramp;
 *  - expanded Material 3 role-pair contrast (including the six baseline gaps) is >= 4.5;
 *  - Material You dynamic accent overlay is opt-in and preserves canvas/status/surfaces;
 *  - persisted effect keys collapse to Standard + Glass chrome;\r?\n *  - ARGB entry points share the same palette.
 */
class LayerOneThemeTest {

    private fun combos(): List<Pair<ThemeKey, AccentKey>> =
        ThemeKey.entries.flatMap { theme -> AccentKey.entries.map { theme to it } }

    private fun assertMinimum(label: String, fg: Long, bg: Long, minimum: Float) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            String.format(Locale.US, "%s contrast %.3f is below %.2f", label, ratio, minimum),
            ratio + 0.0005f >= minimum
        )
    }

    @Test
    fun everyThemeAccentModeResolvesOpaqueSemanticTokens() {
        combos().forEach { (theme, accent) ->
            listOf(false, true).forEach { dark ->
                val c = resolveRenewalColors(theme, accent, dark)
                val label = "${theme.key}/${accent.key}/${if (dark) "dark" else "light"}"
                assertEquals(theme, c.themeKey)
                assertEquals(accent, c.accentKey)
                assertEquals(dark, c.isDark)

                val opaque = listOf(
                    c.background, c.onBackground, c.surface, c.onSurface,
                    c.surfaceDim, c.surfaceBright,
                    c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer,
                    c.surfaceContainerHigh, c.surfaceContainerHighest, c.surfaceVariant,
                    c.onSurfaceVariant, c.surfaceTint,
                    c.primary, c.onPrimary, c.primaryContainer, c.onPrimaryContainer,
                    c.inversePrimary, c.secondary, c.onSecondary, c.secondaryContainer,
                    c.onSecondaryContainer, c.tertiary, c.onTertiary, c.tertiaryContainer,
                    c.onTertiaryContainer, c.error, c.onError, c.errorContainer,
                    c.onErrorContainer, c.success, c.onSuccess, c.successContainer,
                    c.onSuccessContainer, c.warning, c.onWarning, c.warningContainer,
                    c.onWarningContainer, c.inverseSurface, c.inverseOnSurface,
                    c.outline, c.outlineVariant, c.heroStart, c.heroEnd,
                    c.onHero, c.onHeroMuted, c.inset,
                    c.auroraA, c.auroraB, c.auroraC, c.auroraD,
                    c.glowPrimary, c.glowSecondary, c.glassTint, c.glassBorder,
                    c.glassHighlight,
                    c.catSubscription, c.catTrial, c.catWarranty, c.catInsurance, c.catOther
                ) + c.chart
                opaque.forEach { argb ->
                    assertEquals(
                        "$label expected opaque token but got ${java.lang.Long.toHexString(argb)}",
                        0xFFL,
                        (argb ushr 24) and 0xFFL
                    )
                }
                assertEquals(
                    "$label shadowTint alpha",
                    if (dark) 0xFFL else 0x29L,
                    (c.shadowTint ushr 24) and 0xFFL
                )
                assertEquals(5, c.chart.size)
                assertEquals(5, c.chart.distinct().size)
                if (c.accentKey != AccentKey.DEFAULT) {
                    // Accent swaps re-anchor the chart ramp on the resolved accent primary.
                    assertEquals(label, c.primary, c.chartAt(0))
                }
                assertEquals(c.chart.last(), c.chartAt(-1))
                assertEquals(c.chart.first(), c.chartAt(5))
                assertEquals(c.catTrial, c.categoryColor("TRIAL"))
                assertEquals(c.catWarranty, c.categoryColor("WARRANTY"))
                assertEquals(c.catInsurance, c.categoryColor("INSURANCE"))
                assertEquals(c.catSubscription, c.categoryColor("SUBSCRIPTION"))
                assertEquals(c.catOther, c.categoryColor("OTHER"))
                assertEquals(c.catOther, c.categoryColor("anything-else"))
                assertEquals(
                    if (dark) 0xCCL else 0x66L,
                    (c.scrim ushr 24) and 0xFFL
                )
                if (dark) {
                    assertEquals(label, RENEWAL_DARK_CANVAS, c.background)
                    assertEquals(label, RENEWAL_DARK_SURFACE, c.surface)
                } else {
                    assertEquals(label, RENEWAL_LIGHT_CANVAS, c.background)
                    assertEquals(label, ARGB_WHITE, c.surface)
                    assertEquals(label, c.surface, c.surfaceContainerLowest)
                }

                val ramp = listOf(
                    c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer,
                    c.surfaceContainerHigh, c.surfaceContainerHighest
                )
                assertEquals("$label light container ramp should step", 5, ramp.distinct().size)
            }
        }
    }

    @Test
    fun darkCanvasIsNeutralCharcoalAndContainersStepUpInLuminance() {
        combos().forEach { (theme, accent) ->
            val c = resolveRenewalColors(theme, accent, true)
            val label = "${theme.key}/${accent.key}/dark"
            assertEquals("$label background", RENEWAL_DARK_CANVAS, c.background)
            assertEquals("$label surface", RENEWAL_DARK_SURFACE, c.surface)
            assertEquals("$label surfaceDim", RENEWAL_DARK_CANVAS, c.surfaceDim)
            assertEquals("$label surfaceContainerLowest", RENEWAL_DARK_CANVAS, c.surfaceContainerLowest)
            assertEquals("$label onBackground", c.onBackground, c.onSurface)
            assertTrue(
                "$label inset must sit below container low",
                argbLuminance(c.inset) < argbLuminance(c.surfaceContainerLow)
            )

            val ramp = listOf(
                c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer,
                c.surfaceContainerHigh, c.surfaceContainerHighest, c.surfaceBright
            )
            assertEquals(
                "$label lowest must be the charcoal canvas",
                argbLuminance(RENEWAL_DARK_CANVAS),
                argbLuminance(ramp.first()),
                0.00001f
            )
            ramp.zipWithNext().forEachIndexed { index, (lower, higher) ->
                assertTrue(
                    "$label dark container step ${index + 1} must rise: " +
                        "${java.lang.Long.toHexString(lower)} -> ${java.lang.Long.toHexString(higher)}",
                    argbLuminance(higher) > argbLuminance(lower)
                )
            }
        }
    }

    @Test
    fun expandedRolePairsMeetAaContrastAcrossAllCombinations() {
        combos().forEach { (theme, accent) ->
            listOf(false, true).forEach { dark ->
                val c = resolveRenewalColors(theme, accent, dark)
                val context = "${theme.key}/${accent.key}/${if (dark) "dark" else "light"}"
                val surfaces = listOf(
                    c.background, c.surface, c.surfaceDim, c.surfaceBright,
                    c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer,
                    c.surfaceContainerHigh, c.surfaceContainerHighest, c.surfaceVariant,
                    c.inset
                ).distinct()

                // Primary reading text stays >= 7:1 across every opaque surface.
                surfaces.forEach { bg ->
                    assertMinimum("$context onBackground/${hex(bg)}", c.onBackground, bg, 7.0f)
                    assertMinimum("$context onSurface/${hex(bg)}", c.onSurface, bg, 7.0f)
                    assertMinimum("$context muted/${hex(bg)}", c.onSurfaceVariant, bg, 4.5f)
                }

                // Filled roles and their containers (includes all six baseline gaps).
                val pairs = listOf(
                    Triple("onPrimary/primary", c.onPrimary, c.primary),
                    Triple("onSecondary/secondary", c.onSecondary, c.secondary),
                    Triple("onTertiary/tertiary", c.onTertiary, c.tertiary),
                    Triple("onError/error", c.onError, c.error),
                    Triple("onSuccess/success", c.onSuccess, c.success),
                    Triple("onWarning/warning", c.onWarning, c.warning),
                    Triple("onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer),
                    Triple("onSecondaryContainer/secondaryContainer", c.onSecondaryContainer, c.secondaryContainer),
                    Triple("onTertiaryContainer/tertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer),
                    Triple("onErrorContainer/errorContainer", c.onErrorContainer, c.errorContainer),
                    Triple("onSuccessContainer/successContainer", c.onSuccessContainer, c.successContainer),
                    Triple("onWarningContainer/warningContainer", c.onWarningContainer, c.warningContainer),
                    Triple("onHero/heroStart", c.onHero, c.heroStart),
                    Triple("onHero/heroEnd", c.onHero, c.heroEnd),
                    Triple("onHeroMuted/heroStart", c.onHeroMuted, c.heroStart),
                    Triple("onHeroMuted/heroEnd", c.onHeroMuted, c.heroEnd),
                    Triple("inverseOnSurface/inverseSurface", c.inverseOnSurface, c.inverseSurface),
                    Triple("onEmeraldSolid/emeraldSolid", c.onEmeraldSolid, c.emeraldSolid),
                    Triple("onCrimsonSolid/crimsonSolid", c.onCrimsonSolid, c.crimsonSolid)
                )
                pairs.forEach { (name, fg, bg) ->
                    assertMinimum("$context $name", fg, bg, 4.5f)
                }
            }
        }
    }

    @Test
    fun resolverFallsBackSafelyAndExposesArgbForWidgetsAndNotifications() {
        val fallbackLight = resolveRenewalColors(ThemeKey.SAGE, AccentKey.DEFAULT, false)
        val fallbackDark = resolveRenewalColors(ThemeKey.SAGE, AccentKey.DEFAULT, true)
        listOf(null, "", "SAGE", "sage ", "not-a-theme", "<script>").forEach { badTheme ->
            assertEquals(fallbackLight, resolveRenewalColors(badTheme, null, false))
            assertEquals(fallbackDark, resolveRenewalColors(badTheme, "", true))
        }
        listOf(null, "", "MINT", "mint ", "not-an-accent", "<script>").forEach { badAccent ->
            val expected = resolveRenewalColors(ThemeKey.OCEAN, AccentKey.DEFAULT, false)
            assertEquals(expected, resolveRenewalColors("ocean", badAccent, false))
        }
        assertEquals("cupertino", resolveRenewalColors("cupertino", null, false).themeKey.key)

        combos().forEach { (theme, accent) ->
            listOf(false, true).forEach { dark ->
                val c = resolveRenewalColors(theme.key, accent.key, dark)
                assertEquals(c, RenewalColorResolver.colors(theme.key, accent.key, dark))
                assertEquals(c.primary.toInt(), RenewalColorResolver.primaryArgb(theme.key, accent.key, dark))
                assertEquals(c.background.toInt(), RenewalColorResolver.backgroundArgb(theme.key, accent.key, dark))
                assertEquals(c.surface.toInt(), RenewalColorResolver.surfaceArgb(theme.key, accent.key, dark))
                assertEquals(c.onSurface.toInt(), RenewalColorResolver.onSurfaceArgb(theme.key, accent.key, dark))
            }
        }
        assertEquals(
            RENEWAL_DARK_CANVAS.toInt(),
            RenewalColorResolver.backgroundArgb("sage", "default", dark = true)
        )
        assertEquals(
            RENEWAL_LIGHT_CANVAS.toInt(),
            RenewalColorResolver.backgroundArgb("sage", "default", dark = false)
        )
    }

    @Test
    fun materialColorSchemeMirrorsLayerOnePalette() {
        combos().forEach { (theme, accent) ->
            listOf(false, true).forEach { dark ->
                val c = resolveRenewalColors(theme, accent, dark)
                val scheme = c.toColorScheme()
                val label = "${theme.key}/${accent.key}/${if (dark) "dark" else "light"}"

                fun check(name: String, argb: Long, actual: androidx.compose.ui.graphics.Color) {
                    assertEquals("$label $name", argb.toColor(), actual)
                }
                check("primary", c.primary, scheme.primary)
                check("onPrimary", c.onPrimary, scheme.onPrimary)
                check("primaryContainer", c.primaryContainer, scheme.primaryContainer)
                check("onPrimaryContainer", c.onPrimaryContainer, scheme.onPrimaryContainer)
                check("inversePrimary", c.inversePrimary, scheme.inversePrimary)
                check("secondary", c.secondary, scheme.secondary)
                check("onSecondary", c.onSecondary, scheme.onSecondary)
                check("secondaryContainer", c.secondaryContainer, scheme.secondaryContainer)
                check("onSecondaryContainer", c.onSecondaryContainer, scheme.onSecondaryContainer)
                check("tertiary", c.tertiary, scheme.tertiary)
                check("onTertiary", c.onTertiary, scheme.onTertiary)
                check("tertiaryContainer", c.tertiaryContainer, scheme.tertiaryContainer)
                check("onTertiaryContainer", c.onTertiaryContainer, scheme.onTertiaryContainer)
                check("background", c.background, scheme.background)
                check("onBackground", c.onBackground, scheme.onBackground)
                check("surface", c.surface, scheme.surface)
                check("onSurface", c.onSurface, scheme.onSurface)
                check("surfaceVariant", c.surfaceVariant, scheme.surfaceVariant)
                check("onSurfaceVariant", c.onSurfaceVariant, scheme.onSurfaceVariant)
                check("surfaceTint", c.surfaceTint, scheme.surfaceTint)
                check("inverseSurface", c.inverseSurface, scheme.inverseSurface)
                check("inverseOnSurface", c.inverseOnSurface, scheme.inverseOnSurface)
                check("error", c.error, scheme.error)
                check("onError", c.onError, scheme.onError)
                check("errorContainer", c.errorContainer, scheme.errorContainer)
                check("onErrorContainer", c.onErrorContainer, scheme.onErrorContainer)
                check("outline", c.outline, scheme.outline)
                check("outlineVariant", c.outlineVariant, scheme.outlineVariant)
                check("scrim", c.scrim, scheme.scrim)
                check("surfaceBright", c.surfaceBright, scheme.surfaceBright)
                check("surfaceDim", c.surfaceDim, scheme.surfaceDim)
                check("surfaceContainerLowest", c.surfaceContainerLowest, scheme.surfaceContainerLowest)
                check("surfaceContainerLow", c.surfaceContainerLow, scheme.surfaceContainerLow)
                check("surfaceContainer", c.surfaceContainer, scheme.surfaceContainer)
                check("surfaceContainerHigh", c.surfaceContainerHigh, scheme.surfaceContainerHigh)
                check("surfaceContainerHighest", c.surfaceContainerHighest, scheme.surfaceContainerHighest)
            }
        }
    }

    @Test
    fun dynamicAccentOverlayPreservesCanvasSurfacesStatusHeroAndCharts() {
        val dynamic = DynamicAccentArgb(
            primary = 0xFF3C5A99L,
            onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFD9E2FFL,
            onPrimaryContainer = 0xFF001A44L,
            inversePrimary = 0xFFA8C0FFL,
            secondary = 0xFF565E71L,
            onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFD9E2F9L,
            onSecondaryContainer = 0xFF121C2BL,
            tertiary = 0xFF705574L,
            onTertiary = 0xFFFFFFFFL,
            tertiaryContainer = 0xFFFAD8FDL,
            onTertiaryContainer = 0xFF28132EL,
            outline = 0xFF737784L,
            outlineVariant = 0xFFC3C6D4L
        )
        combos().forEach { (theme, accent) ->
            listOf(false, true).forEach { dark ->
                val base = resolveRenewalColors(theme, accent, dark)
                val patched = base.withDynamicAccent(dynamic)
                val label = "${theme.key}/${accent.key}/${if (dark) "dark" else "light"}"

                // Accent + outline roles come from Material You.
                assertEquals(label, dynamic.primary, patched.primary)
                assertEquals(label, dynamic.onPrimary, patched.onPrimary)
                assertEquals(label, dynamic.primaryContainer, patched.primaryContainer)
                assertEquals(label, dynamic.onPrimaryContainer, patched.onPrimaryContainer)
                assertEquals(label, dynamic.inversePrimary, patched.inversePrimary)
                assertEquals(label, dynamic.secondary, patched.secondary)
                assertEquals(label, dynamic.onSecondary, patched.onSecondary)
                assertEquals(label, dynamic.secondaryContainer, patched.secondaryContainer)
                assertEquals(label, dynamic.onSecondaryContainer, patched.onSecondaryContainer)
                assertEquals(label, dynamic.tertiary, patched.tertiary)
                assertEquals(label, dynamic.onTertiary, patched.onTertiary)
                assertEquals(label, dynamic.tertiaryContainer, patched.tertiaryContainer)
                assertEquals(label, dynamic.onTertiaryContainer, patched.onTertiaryContainer)
                assertEquals(label, dynamic.outline, patched.outline)
                assertEquals(label, dynamic.outlineVariant, patched.outlineVariant)
                assertEquals(label, dynamic.primary, patched.surfaceTint)
                assertEquals(label, dynamic.primary, patched.glowPrimary)

                // Curated things stay locked: neutral canvas, surfaces, status, hero, charts.
                val preserved = listOf(
                    "background" to base.background, "onBackground" to base.onBackground,
                    "surface" to base.surface, "onSurface" to base.onSurface,
                    "surfaceDim" to base.surfaceDim, "surfaceBright" to base.surfaceBright,
                    "containerLowest" to base.surfaceContainerLowest,
                    "containerLow" to base.surfaceContainerLow,
                    "container" to base.surfaceContainer,
                    "containerHigh" to base.surfaceContainerHigh,
                    "containerHighest" to base.surfaceContainerHighest,
                    "surfaceVariant" to base.surfaceVariant,
                    "onSurfaceVariant" to base.onSurfaceVariant,
                    "inset" to base.inset,
                    "success" to base.success, "onSuccess" to base.onSuccess,
                    "successContainer" to base.successContainer,
                    "onSuccessContainer" to base.onSuccessContainer,
                    "warning" to base.warning, "onWarning" to base.onWarning,
                    "warningContainer" to base.warningContainer,
                    "onWarningContainer" to base.onWarningContainer,
                    "error" to base.error, "onError" to base.onError,
                    "errorContainer" to base.errorContainer,
                    "onErrorContainer" to base.onErrorContainer,
                    "heroStart" to base.heroStart, "heroEnd" to base.heroEnd,
                    "onHero" to base.onHero, "onHeroMuted" to base.onHeroMuted,
                    "auroraA" to base.auroraA, "auroraB" to base.auroraB,
                    "auroraC" to base.auroraC, "auroraD" to base.auroraD,
                    "glowSecondary" to base.glowSecondary,
                    "glassTint" to base.glassTint, "glassBorder" to base.glassBorder,
                    "glassHighlight" to base.glassHighlight,
                    "shadowTint" to base.shadowTint, "scrim" to base.scrim,
                    "catSubscription" to base.catSubscription,
                    "catTrial" to base.catTrial, "catWarranty" to base.catWarranty,
                    "catInsurance" to base.catInsurance, "catOther" to base.catOther
                )
                preserved.forEach { (name, expected) ->
                    val actual = when (name) {
                        "background" -> patched.background
                        "onBackground" -> patched.onBackground
                        "surface" -> patched.surface
                        "onSurface" -> patched.onSurface
                        "surfaceDim" -> patched.surfaceDim
                        "surfaceBright" -> patched.surfaceBright
                        "containerLowest" -> patched.surfaceContainerLowest
                        "containerLow" -> patched.surfaceContainerLow
                        "container" -> patched.surfaceContainer
                        "containerHigh" -> patched.surfaceContainerHigh
                        "containerHighest" -> patched.surfaceContainerHighest
                        "surfaceVariant" -> patched.surfaceVariant
                        "onSurfaceVariant" -> patched.onSurfaceVariant
                        "inset" -> patched.inset
                        "success" -> patched.success
                        "onSuccess" -> patched.onSuccess
                        "successContainer" -> patched.successContainer
                        "onSuccessContainer" -> patched.onSuccessContainer
                        "warning" -> patched.warning
                        "onWarning" -> patched.onWarning
                        "warningContainer" -> patched.warningContainer
                        "onWarningContainer" -> patched.onWarningContainer
                        "error" -> patched.error
                        "onError" -> patched.onError
                        "errorContainer" -> patched.errorContainer
                        "onErrorContainer" -> patched.onErrorContainer
                        "heroStart" -> patched.heroStart
                        "heroEnd" -> patched.heroEnd
                        "onHero" -> patched.onHero
                        "onHeroMuted" -> patched.onHeroMuted
                        "auroraA" -> patched.auroraA
                        "auroraB" -> patched.auroraB
                        "auroraC" -> patched.auroraC
                        "auroraD" -> patched.auroraD
                        "glowSecondary" -> patched.glowSecondary
                        "glassTint" -> patched.glassTint
                        "glassBorder" -> patched.glassBorder
                        "glassHighlight" -> patched.glassHighlight
                        "shadowTint" -> patched.shadowTint
                        "scrim" -> patched.scrim
                        "catSubscription" -> patched.catSubscription
                        "catTrial" -> patched.catTrial
                        "catWarranty" -> patched.catWarranty
                        "catInsurance" -> patched.catInsurance
                        "catOther" -> patched.catOther
                        else -> error("unhandled $name")
                    }
                    assertEquals("$label dynamic must preserve $name", expected, actual)
                }
                assertEquals("$label chart preserved", base.chart, patched.chart)
                assertEquals("$label glassAlpha preserved", base.glassAlpha, patched.glassAlpha, 0f)
                assertEquals("$label glassBlurDp preserved", base.glassBlurDp, patched.glassBlurDp, 0f)
                assertEquals("$label auroraIntensity preserved", base.auroraIntensity, patched.auroraIntensity, 0f)
                if (dark) assertEquals("$label neutral dark canvas preserved", RENEWAL_DARK_CANVAS, patched.background)
                if (!dark) assertEquals("$label neutral light canvas preserved", RENEWAL_LIGHT_CANVAS, patched.background)
            }
        }
    }

    @Test
    fun legacyEffectKeysCollapseToStandardAndGlassChrome() {
        assertEquals(
            setOf("standard", "glass_chrome"),
            SurfaceTreatment.entries.map { it.key }.toSet()
        )
        assertEquals(SurfaceTreatment.GLASS_CHROME, surfaceTreatmentFor("glass"))
        listOf("solid", "soft", "tinted", "neumorphic", "outline").forEach { key ->
            assertEquals("legacy $key", SurfaceTreatment.STANDARD, surfaceTreatmentFor(key))
        }
        listOf(null, "", "unknown", "GLASS", "glass ", "glassy").forEach { key ->
            assertEquals("fallback for $key", SurfaceTreatment.GLASS_CHROME, surfaceTreatmentFor(key))
        }
        // Persisted keys stay intact while rendering collapses; every one maps safely.
        assertEquals(
            listOf("glass", "solid", "soft", "tinted", "neumorphic", "outline"),
            SettingsRepository.SURFACE_EFFECT_KEYS.toList()
        )
        SettingsRepository.SURFACE_EFFECT_KEYS.forEach { effect ->
            assertEquals(
                if (effect == "glass") SurfaceTreatment.GLASS_CHROME
                else SurfaceTreatment.STANDARD,
                surfaceTreatmentFor(effect)
            )
        }
    }

    private fun hex(argb: Long): String =
        "#" + (argb and 0xFFFFFFFFL).toString(16).padStart(8, '0')
}
