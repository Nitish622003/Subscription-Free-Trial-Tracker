package com.app.myapplication.ui.design.theme

import kotlin.math.roundToInt

/** ARGB helpers used by the pure palette layer (also consumed by widget + notifications). */
fun blendArgb(base: Long, overlay: Long, fraction: Float): Long {
    val f = fraction.coerceIn(0f, 1f)
    fun channel(shift: Int): Long {
        val a = (base ushr shift) and 0xFF
        val b = (overlay ushr shift) and 0xFF
        return (a + (b - a) * f).roundToInt().toLong().coerceIn(0, 255)
    }
    return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

fun argbLuminance(argb: Long): Float {
    fun lin(c: Float): Float = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val r = lin(((argb ushr 16) and 0xFF) / 255f)
    val g = lin(((argb ushr 8) and 0xFF) / 255f)
    val b = lin((argb and 0xFF) / 255f)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

/** WCAG contrast ratio between two opaque ARGB colors (1f..21f). */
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
 * Used so curated palettes stay readable even after accent tinting.
 */
fun ensureContrast(foreground: Long, background: Long, minRatio: Float): Long {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    val black = 0xFF000000
    val white = 0xFFFFFFFF
    val target = if (contrastRatio(black, background) >= contrastRatio(white, background)) black else white
    var low = 0f
    var high = 1f
    var best = target
    repeat(16) {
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
fun readableOn(argb: Long): Long = if (argbLuminance(argb) > 0.42f) 0xFF0B0F14 else 0xFFFFFFFF

/** Sequential chart ramp helper: pads with the theme's own tones if a seed supplies fewer. */
internal fun rampColors(primary: Long, secondary: Long, tertiary: Long, provided: List<Long>): List<Long> =
    (provided + listOf(primary, secondary, tertiary, 0xFFD59A2B, 0xFFE0607F)).distinct().take(5)
