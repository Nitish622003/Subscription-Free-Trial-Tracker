package com.app.myapplication

import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.RenewalColors
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.blendArgb
import com.app.myapplication.ui.theme.contrastRatio
import com.app.myapplication.ui.theme.ensureContrast
import com.app.myapplication.ui.theme.resolveRenewalColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Contrast guardrails for the three persisted axes (theme x accent x light/dark)
 * across the complete Material 3 role set.
 */
class ThemeContrastTest {

    private fun assertMinimum(label: String, fg: Long, bg: Long, minimum: Float) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            String.format(Locale.US, "%s contrast %.2f is below %.2f", label, ratio, minimum),
            ratio + 0.0001f >= minimum
        )
    }

    @Test
    fun readableRolesKeepBaselineContrastAcrossEveryCombination() {
        ThemeKey.entries.forEach { theme ->
            AccentKey.entries.forEach { accent ->
                listOf(false, true).forEach { dark ->
                    val tokens: RenewalColors = resolveRenewalColors(theme, accent, dark)
                    val surface = if (dark) tokens.surfaceContainer else tokens.surface
                    val surfaceHigh = tokens.surfaceContainerHigh
                    val context = "${theme.key}/${accent.key}/${if (dark) "dark" else "light"}"

                    // Primary reading text stays high contrast on every opaque surface.
                    assertMinimum("$context onBackground/background", tokens.onBackground, tokens.background, 7.0f)
                    assertMinimum("$context onBackground/surface", tokens.onBackground, surface, 7.0f)
                    assertMinimum("$context onBackground/surfaceHigh", tokens.onBackground, surfaceHigh, 7.0f)
                    assertMinimum("$context onSurface/surface", tokens.onSurface, surface, 7.0f)

                    // Secondary/meta text remains legible (WCAG AA normal text).
                    assertMinimum("$context muted/background", tokens.onSurfaceVariant, tokens.background, 4.5f)
                    assertMinimum("$context muted/surface", tokens.onSurfaceVariant, surface, 4.5f)
                    assertMinimum("$context muted/surfaceHigh", tokens.onSurfaceVariant, surfaceHigh, 4.5f)

                    // Container content pairs.
                    assertMinimum("$context onPrimaryContainer/primaryContainer", tokens.onPrimaryContainer, tokens.primaryContainer, 4.5f)
                    assertMinimum("$context onSecondaryContainer/secondaryContainer", tokens.onSecondaryContainer, tokens.secondaryContainer, 4.5f)
                    assertMinimum("$context onTertiaryContainer/tertiaryContainer", tokens.onTertiaryContainer, tokens.tertiaryContainer, 4.5f)

                    // Hero and semantic status text used on the current surfaces.
                    assertMinimum("$context onHero/heroStart", tokens.onHero, tokens.heroStart, 4.5f)
                    assertMinimum("$context onHeroMuted/heroEnd", tokens.onHeroMuted, tokens.heroEnd, 4.5f)
                    assertMinimum("$context onSuccess/success", tokens.onSuccess, tokens.success, 4.5f)
                    assertMinimum("$context onWarning/warning", tokens.onWarning, tokens.warning, 4.5f)
                }
            }
        }
    }

    @Test
    fun colorMathMatchesWcagEndpointsAndRepairsLowContrast() {
        val black = 0xFF000000L
        val white = 0xFFFFFFFFL
        val grey = 0xFF777777L
        assertEquals(21.0, contrastRatio(white, black).toDouble(), 0.01)
        assertEquals(1.0, contrastRatio(grey, grey).toDouble(), 0.0001)
        assertTrue("grey on white is below AA", contrastRatio(grey, white) < 4.5f)

        val repairedOnWhite = ensureContrast(grey, white, 4.5f)
        val repairedOnBlack = ensureContrast(grey, black, 4.5f)
        assertTrue(contrastRatio(repairedOnWhite, white) >= 4.5f)
        assertTrue(contrastRatio(repairedOnBlack, black) >= 4.5f)

        val blended = blendArgb(black, white, 0.5f)
        assertEquals(0xFF808080L, blended)
        assertEquals(0xFFL, (blended ushr 24) and 0xFFL)
    }
}
