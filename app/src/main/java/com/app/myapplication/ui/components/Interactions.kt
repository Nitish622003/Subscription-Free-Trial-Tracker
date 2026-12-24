package com.app.myapplication.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.app.myapplication.ui.theme.LocalReducedMotion
import com.app.myapplication.ui.theme.Motion

/**
 * Tactile press feedback using the Layer 1 press spring. The animated scale is read
 * inside `graphicsLayer {}` so the value is consumed in the draw phase instead of
 * recomposing the whole component on every frame.
 */
@Composable
fun Modifier.renewalPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier {
    val reduced = LocalReducedMotion.current
    if (reduced) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = Motion.pressSpring,
        label = "renewalPressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
