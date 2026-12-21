package com.app.myapplication.ui.design.effects

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.LocalReducedMotion
import com.app.myapplication.ui.design.theme.SurfaceEffectId
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * AGSL aurora shader used on API 33+. Blob centers move along periodic paths so the
 * loop is seamless. All colors are uniforms supplied from the active theme tokens.
 */
private const val AURORA_AGSL = """
uniform float2 uSize;
uniform float uTime;
uniform float4 uBase;
uniform float4 uA;
uniform float4 uB;
uniform float4 uC;
uniform float4 uD;
uniform float4 uE;
uniform float4 uF;
uniform float uIntensity;

float4 softBlob(float2 p, float2 center, float radius, float4 color) {
    float d = distance(p, center) / radius;
    float falloff = smoothstep(1.0, 0.0, d);
    falloff = falloff * falloff;
    return float4(color.rgb, falloff);
}

half4 main(float2 fragCoord) {
    float2 p = fragCoord / uSize;
    float t = uTime;
    // Slow, wide drift: the backdrop breathes gently behind content instead of
    // waving saturated orbs across the screen.
    float2 c1 = float2(0.18 + 0.06 * sin(t), 0.16 + 0.045 * cos(t));
    float2 c2 = float2(0.86 + 0.045 * cos(t), 0.22 + 0.05 * sin(t));
    float2 c3 = float2(0.12 + 0.05 * sin(t + 1.3), 0.84 + 0.04 * cos(t));
    float2 c4 = float2(0.90 + 0.04 * cos(t + 2.1), 0.82 + 0.045 * sin(t));
    float2 c5 = float2(0.30 + 0.12 * sin(0.7 * t + 0.5), 0.56 + 0.09 * cos(0.9 * t));
    float2 c6 = float2(0.72 + 0.11 * cos(0.8 * t + 1.2), 0.64 + 0.10 * sin(0.7 * t));
    float3 col = uBase.rgb;
    col = mix(col, uA.rgb, softBlob(p, c1, 0.82, uA).a * uIntensity);
    col = mix(col, uB.rgb, softBlob(p, c2, 0.78, uB).a * uIntensity);
    col = mix(col, uC.rgb, softBlob(p, c3, 0.80, uC).a * uIntensity);
    col = mix(col, uD.rgb, softBlob(p, c4, 0.70, uD).a * uIntensity);
    // Broad, low-alpha accent glows add depth for blur-based glass without sharp hotspots.
    col = mix(col, uE.rgb, softBlob(p, c5, 0.44, uE).a * uIntensity * 0.52);
    col = mix(col, uF.rgb, softBlob(p, c6, 0.40, uF).a * uIntensity * 0.52);
    return half4(col.r, col.g, col.b, 1.0);
}
"""

private class RuntimeShaderBrush(private val shader: Shader) : ShaderBrush() {
    override fun createShader(size: androidx.compose.ui.geometry.Size): Shader = shader
    override fun equals(other: Any?): Boolean = other is RuntimeShaderBrush && other.shader === shader
    override fun hashCode(): Int = System.identityHashCode(shader)
}

/**
 * Full-screen app backdrop: theme-colored aurora mesh + subtle film grain.
 * Place once at the root; register a [HazeState] so floating glass chrome can blur it.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    animated: Boolean = true,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    val reduced = LocalReducedMotion.current
    Box(modifier.fillMaxSize().background(tokens.background.toColor())) {
        val sourceModifier = if (hazeState != null) {
            Modifier.matchParentSize().hazeSource(hazeState)
        } else {
            Modifier.matchParentSize()
        }
        AuroraCanvas(
            modifier = sourceModifier,
            animated = animated && !reduced,
            intensity = intensity
        )
        NoiseOverlay(Modifier.matchParentSize())
        content()
    }
}

/**
 * Draws the animated aurora mesh. Uses a hardware AGSL [RuntimeShader] on API 33+ and
 * falls back to layered radial gradients on older devices / shader failure.
 */
@Composable
fun AuroraCanvas(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    intensity: Float = 1f
) {
    val tokens = AppTheme.tokens
    val effect = AppTheme.effect
    val transition = rememberInfiniteTransition(label = "aurora")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 44000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraTime"
    )
    val accentE = blendArgb(blendArgb(tokens.primary, tokens.auroraA, 0.6f), tokens.background, 0.32f).toColor()
    val accentF = blendArgb(blendArgb(tokens.tertiary, tokens.auroraB, 0.6f), tokens.background, 0.32f).toColor()
    val shader = remember(tokens.auroraA, tokens.auroraB, tokens.auroraC, tokens.auroraD, accentE, accentF) {
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { RuntimeShader(AURORA_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val brush = remember(shader) {
        if (Build.VERSION.SDK_INT >= 33 && shader != null) runtimeShaderBrush(shader) else null
    }
    // The backdrop intensity adapts to the chosen surface effect: glass gets a slightly
    // richer field behind it so blur stays visible; flat effects stay very calm. The
    // ceiling keeps the mesh a whisper behind text and cards rather than a neon show.
    val effectBoost = when (effect) {
        SurfaceEffectId.GLASS -> 1.12f
        SurfaceEffectId.TINTED -> 0.82f
        SurfaceEffectId.SOFT -> 0.78f
        SurfaceEffectId.SOLID -> 0.62f
        SurfaceEffectId.OUTLINE -> 0.52f
        SurfaceEffectId.NEUMORPHIC -> 0.45f
    }
    val glassLift = if (effect == SurfaceEffectId.GLASS) 0.05f else 0f
    val effective = (tokens.auroraIntensity * intensity * effectBoost + glassLift).coerceIn(0.04f, 0.62f)
    val base = tokens.background.toColor()
    val a = tokens.auroraA.toColor()
    val b = tokens.auroraB.toColor()
    val c = tokens.auroraC.toColor()
    val d = tokens.auroraD.toColor()
    val t = if (animated) time else 0.8f

    val drawModifier = if (Build.VERSION.SDK_INT >= 33 && shader != null && brush != null) {
        Modifier.drawBehind {
            drawAuroraShader(shader, brush, t, effective, base, a, b, c, d, accentE, accentF)
        }
    } else {
        Modifier.drawBehind {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            drawRect(base)
            val baseRadius = min(w, h)
            fun blob(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
                val center = Offset(cx * w, cy * h)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.38f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
            val alpha = (effective * if (effect == SurfaceEffectId.GLASS) 0.74f else 0.62f).coerceIn(0f, 0.6f)
            blob(a, 0.18f + 0.06f * sin(t), 0.16f + 0.045f * cos(t), baseRadius * 0.98f, alpha)
            blob(b, 0.86f + 0.045f * cos(t), 0.22f + 0.05f * sin(t), baseRadius * 0.94f, alpha)
            blob(c, 0.12f + 0.05f * sin(t + 1.3f), 0.84f + 0.04f * cos(t), baseRadius * 0.96f, alpha)
            blob(d, 0.90f + 0.04f * cos(t + 2.1f), 0.82f + 0.045f * sin(t), baseRadius * 0.86f, alpha)
            blob(accentE, 0.30f + 0.12f * sin(0.7f * t + 0.5f), 0.56f + 0.09f * cos(0.9f * t), baseRadius * 0.50f, alpha * 0.48f)
            blob(accentF, 0.72f + 0.11f * cos(0.8f * t + 1.2f), 0.64f + 0.10f * sin(0.7f * t), baseRadius * 0.46f, alpha * 0.48f)
        }
    }
    Box(modifier.then(drawModifier))
}

private const val NOISE_TILE = 128

private fun createNoiseBitmap(): ImageBitmap {
    val rnd = Random(20260214)
    val pixels = IntArray(NOISE_TILE * NOISE_TILE)
    for (i in pixels.indices) {
        val v = if (rnd.nextBoolean()) 255 else 0
        val alpha = 30 + rnd.nextInt(150)
        pixels[i] = (alpha shl 24) or (v shl 16) or (v shl 8) or v
    }
    val bitmap = Bitmap.createBitmap(pixels, NOISE_TILE, NOISE_TILE, Bitmap.Config.ARGB_8888)
    return bitmap.asImageBitmap()
}

/** Static film-grain layer that keeps flat gradients and glass from banding. */
@Composable
fun NoiseOverlay(modifier: Modifier = Modifier, alpha: Float = 0.035f) {
    val noise = remember { createNoiseBitmap() }
    Box(
        modifier.drawWithCache {
            val tile = noise.width
            onDrawBehind {
                var y = 0
                while (y < size.height.toInt()) {
                    var x = 0
                    while (x < size.width.toInt()) {
                        drawImage(
                            image = noise,
                            topLeft = Offset(x.toFloat(), y.toFloat()),
                            alpha = alpha
                        )
                        x += tile
                    }
                    y += tile
                }
            }
        }
    )
}

/**
 * Rich hero surface: diagonal gradient in theme hero colors, aurora glows and a subtle
 * specular border. Used for the monthly outflow card, paywall crown, onboarding stages, etc.
 */
@Composable
fun HeroSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = AppTheme.shapes.hero,
    heroStart: Color = AppTheme.tokens.heroStart.toColor(),
    heroEnd: Color = AppTheme.tokens.heroEnd.toColor(),
    glowA: Color = AppTheme.tokens.auroraA.toColor(),
    glowB: Color = AppTheme.tokens.glowSecondary.toColor(),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    val sheenWhite = Color.White
    val borderBrush = remember(heroStart, heroEnd) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    }
    Box(
        modifier
            .clip(shape)
            .border(1.dp, borderBrush, shape)
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val gradient = Brush.linearGradient(
                    colors = listOf(heroStart, heroEnd),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
                val glowBrushA = Brush.radialGradient(
                    colors = listOf(glowA.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.94f, h * 0.04f),
                    radius = w * 0.86f
                )
                val glowBrushB = Brush.radialGradient(
                    colors = listOf(glowB.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.04f, h * 1.02f),
                    radius = w * 0.76f
                )
                onDrawBehind {
                    drawRect(gradient)
                    drawRect(glowBrushA)
                    drawRect(glowBrushB)
                    // Decorative orbital arcs for a crafted, dimensional feel.
                    val stroke = Stroke(width = 1.2.dp.toPx())
                    drawCircle(
                        color = sheenWhite.copy(alpha = 0.09f),
                        radius = w * 0.46f,
                        center = Offset(w * 0.98f, h * 0.02f),
                        style = stroke
                    )
                    drawCircle(
                        color = sheenWhite.copy(alpha = 0.06f),
                        radius = w * 0.66f,
                        center = Offset(w * 0.98f, h * 0.02f),
                        style = stroke
                    )
                    drawCircle(
                        color = tokens.onHero.toColor().copy(alpha = 0.05f),
                        radius = w * 0.34f,
                        center = Offset(w * 0.02f, h * 1.04f),
                        style = stroke
                    )
                }
            },
        content = content
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun runtimeShaderBrush(shader: RuntimeShader): ShaderBrush = RuntimeShaderBrush(shader)

/** All AGSL shader calls live behind this API 33 helper so older devices never touch them. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawAuroraShader(
    shader: RuntimeShader,
    brush: ShaderBrush,
    time: Float,
    intensity: Float,
    base: Color,
    a: Color,
    b: Color,
    c: Color,
    d: Color,
    e: Color,
    f: Color
) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    shader.setFloatUniform("uSize", w, h)
    shader.setFloatUniform("uTime", time)
    shader.setFloatUniform("uBase", base.red, base.green, base.blue, 1f)
    shader.setFloatUniform("uA", a.red, a.green, a.blue, 1f)
    shader.setFloatUniform("uB", b.red, b.green, b.blue, 1f)
    shader.setFloatUniform("uC", c.red, c.green, c.blue, 1f)
    shader.setFloatUniform("uD", d.red, d.green, d.blue, 1f)
    shader.setFloatUniform("uE", e.red, e.green, e.blue, 1f)
    shader.setFloatUniform("uF", f.red, f.green, f.blue, 1f)
    shader.setFloatUniform("uIntensity", intensity)
    drawRect(brush = brush)
}