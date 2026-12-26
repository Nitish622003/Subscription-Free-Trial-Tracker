package com.app.myapplication.ui.theme

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Centralized motion tokens: physics springs for spatial/press feedback, standard curves
 * for fades and route transitions. Every animation is disabled or reduced when
 * [LocalReducedMotion] is true.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object Motion {
    // Spatial + interaction springs (dampingRatio 0.65-0.8, medium stiffness).
    val spatialSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )
    val bouncySpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow
    )
    val effectsSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val pressSpring = spring<Float>(
        dampingRatio = 0.65f,
        stiffness = Spring.StiffnessMedium
    )
    val selectionSpring = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )
    val toggleSpring = spring<Float>(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMedium
    )
    val sheetSpring = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )

    // Material 3 Expressive motion scheme (public in material3 1.5.0) drives spatial
    // and effect specs everywhere; the constants above stay as the stable fallback.
    private val expressiveScheme: MotionScheme = MotionScheme.expressive()

    fun expressiveSpatial(): FiniteAnimationSpec<IntOffset> = expressiveScheme.defaultSpatialSpec()
    fun expressiveSpatialInt(): FiniteAnimationSpec<Int> = expressiveScheme.defaultSpatialSpec()
    fun expressiveEffects(): FiniteAnimationSpec<Float> = expressiveScheme.defaultEffectsSpec()
    fun expressiveSpatialSize(): FiniteAnimationSpec<IntSize> = expressiveScheme.defaultSpatialSpec()
    fun expressiveFastEffects(): FiniteAnimationSpec<Float> = expressiveScheme.fastEffectsSpec()

    val enterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val exitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    const val quickMs = 140
    const val standardMs = 240
    const val emphasizedMs = 420

    fun <T> quick(): FiniteAnimationSpec<T> = tween(quickMs, easing = enterEasing)
    fun <T> standard(): FiniteAnimationSpec<T> = tween(standardMs, easing = enterEasing)
    fun <T> emphasized(): FiniteAnimationSpec<T> = tween(emphasizedMs, easing = enterEasing)
}

/** True when the system animator scale is zero (reduce-motion accessibility setting). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

val LocalReducedMotion = staticCompositionLocalOf { false }

// ---------------------------------------------------------------------------
// Semantic haptics
// ---------------------------------------------------------------------------

/** Meaningful feedback moments. Call sites request intent, never raw platform IDs. */
enum class HapticSemantic {
    Selection,
    ScrubTick,
    ToggleOn,
    ToggleOff,
    Confirm,
    Destructive,
    LongPress,
    Threshold,
    ContextClick,
    GestureEnd
}

fun HapticSemantic.platformType(): HapticFeedbackType = when (this) {
    HapticSemantic.Selection -> HapticFeedbackType.SegmentTick
    HapticSemantic.ScrubTick -> HapticFeedbackType.SegmentFrequentTick
    HapticSemantic.ToggleOn -> HapticFeedbackType.ToggleOn
    HapticSemantic.ToggleOff -> HapticFeedbackType.ToggleOff
    HapticSemantic.Confirm -> HapticFeedbackType.Confirm
    HapticSemantic.Destructive -> HapticFeedbackType.Reject
    HapticSemantic.LongPress -> HapticFeedbackType.LongPress
    HapticSemantic.Threshold -> HapticFeedbackType.GestureThresholdActivate
    HapticSemantic.ContextClick -> HapticFeedbackType.ContextClick
    HapticSemantic.GestureEnd -> HapticFeedbackType.GestureEnd
}

/** Thin semantic wrapper over Compose haptics; disable when the host requests silence. */
class RenewalHaptics internal constructor(
    private val feedback: HapticFeedback,
    private val enabled: Boolean = true
) {
    fun perform(semantic: HapticSemantic) {
        if (enabled) feedback.performHapticFeedback(semantic.platformType())
    }

    fun toggle(checked: Boolean) {
        perform(if (checked) HapticSemantic.ToggleOn else HapticSemantic.ToggleOff)
    }
}

@Composable
fun rememberRenewalHaptics(enabled: Boolean = true): RenewalHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback, enabled) { RenewalHaptics(feedback, enabled) }
}

val LocalRenewalHaptics = staticCompositionLocalOf<RenewalHaptics?> { null }

// ---------------------------------------------------------------------------
// Route + modal transitions
// ---------------------------------------------------------------------------

/** Root-level enter transition; direction is +1 forward, -1 back. */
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
