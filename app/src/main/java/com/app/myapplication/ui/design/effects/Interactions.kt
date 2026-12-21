package com.app.myapplication.ui.design.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.toColor
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Tactile press feedback: the target springs down slightly while pressed.
 * Disabled automatically when the system reduce-motion setting is on.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier {
    val reduced = AppTheme.reducedMotion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    return if (reduced) this else graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Money amount that animates toward a new value (respects reduce motion). */
@Composable
fun AnimatedAmount(
    minor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTheme.type.moneyHero,
    color: Color = AppTheme.tokens.onHero.toColor(),
    animate: Boolean = true
) {
    val reduced = AppTheme.reducedMotion
    val value by animateFloatAsState(
        targetValue = minor.toFloat(),
        animationSpec = tween(
            durationMillis = if (reduced || !animate) 0 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "animatedAmount"
    )
    val shown = if (animate && !reduced) value.roundToLong() else minor
    Text(
        text = MoneyUtils.format(shown, currencyCode),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Small radial spark burst for confirmations (mark paid, save, purchase restored).
 * Draws once when [visible] becomes true.
 */
@Composable
fun SuccessBurst(
    visible: Boolean,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.tokens.primary.toColor(),
    secondary: Color = AppTheme.tokens.success.toColor(),
    onFinished: () -> Unit = {}
) {
    val reduced = AppTheme.reducedMotion
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            if (reduced) {
                onFinished()
            } else {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 720, easing = LinearOutSlowInEasing))
                onFinished()
            }
        }
    }
    if (!visible) return
    Canvas(modifier) {
        val p = progress.value
        if (reduced) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.48f
        val fade = (1f - p).coerceIn(0f, 1f)
        // Expanding ring
        drawCircle(
            color = color.copy(alpha = fade * 0.55f),
            radius = maxR * (0.25f + 0.75f * p),
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
        // Radial sparks
        val count = 10
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count).toFloat() + 0.25f
            val distance = maxR * (0.35f + 0.65f * p)
            val len = maxR * 0.14f * fade
            val dir = Offset(cos(angle), sin(angle))
            val start = center + dir * distance
            val end = start + dir * len
            drawLine(
                color = if (i % 2 == 0) color.copy(alpha = fade) else secondary.copy(alpha = fade),
                start = start,
                end = end,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/** Shimmering placeholder block used in skeletons. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    base: Color = AppTheme.tokens.surfaceHigh.toColor()
) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.View)
    androidx.compose.foundation.layout.Box(
        modifier
            .shimmer(shimmer)
            .background(base, shape)
    )
}
