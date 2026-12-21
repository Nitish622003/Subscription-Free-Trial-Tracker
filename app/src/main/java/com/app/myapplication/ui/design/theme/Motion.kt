package com.app.myapplication.ui.design.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.provider.Settings
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

/** Motion tokens: physics springs for spatial changes, fast tween for effects. */
object Motion {
    val spatialSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )
    val bouncySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val effectsSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val enterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val exitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    const val quickMs = 140
    const val standardMs = 240
    const val emphasizedMs = 420

    fun <T> quick(): FiniteAnimationSpec<T> = tween(quickMs, easing = enterEasing)
    fun <T> standard(): FiniteAnimationSpec<T> = tween(standardMs, easing = enterEasing)
    fun <T> emphasized(): FiniteAnimationSpec<T> = tween(emphasizedMs, easing = enterEasing)
}

/** True when the system animator scale is zero (reduce motion accessibility setting). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Root-level enter/exit transitions. Direction is determined by the navigation handler
 * (+1 forward, -1 back) so spatial motion stays consistent.
 */
fun spatialEnter(direction: Int, reduced: Boolean): EnterTransition =
    if (reduced) fadeIn(tween(Motion.quickMs))
    else fadeIn(tween(Motion.standardMs, easing = Motion.enterEasing)) +
        slideInHorizontally(tween(Motion.standardMs, easing = Motion.enterEasing)) { full -> direction * full / 7 } +
        scaleIn(tween(Motion.standardMs, easing = Motion.enterEasing), initialScale = 0.985f)

fun spatialExit(direction: Int, reduced: Boolean): ExitTransition =
    if (reduced) fadeOut(tween(Motion.quickMs))
    else fadeOut(tween(Motion.quickMs, easing = Motion.exitEasing)) +
        slideOutHorizontally(tween(Motion.standardMs, easing = Motion.exitEasing)) { full -> -direction * full / 10 } +
        scaleOut(tween(Motion.standardMs, easing = Motion.exitEasing), targetScale = 0.985f)

fun modalEnter(reduced: Boolean): EnterTransition =
    if (reduced) fadeIn(tween(Motion.quickMs))
    else fadeIn(tween(Motion.standardMs)) +
        slideInVertically(tween(Motion.emphasizedMs, easing = Motion.enterEasing), initialOffsetY = { it / 8 })

fun modalExit(reduced: Boolean): ExitTransition =
    if (reduced) fadeOut(tween(Motion.quickMs))
    else fadeOut(tween(Motion.quickMs)) +
        slideOutVertically(tween(Motion.standardMs, easing = Motion.exitEasing), targetOffsetY = { it / 10 })
