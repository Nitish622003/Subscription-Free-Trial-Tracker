package com.app.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Unified corner radius: every card, control, field and stock Material 3 shape uses 10dp. */
val RenewalBaseRadius: Dp = 10.dp

/** Bottom sheets use a 14dp top-only radius, never a full rounded rectangle. */
val RenewalSheetTopRadius: Dp = 14.dp

@Immutable
data class RenewalShapes(
    val base: Dp = RenewalBaseRadius,
    val sheetTop: Dp = RenewalSheetTopRadius
) {
    val shape: RoundedCornerShape get() = RoundedCornerShape(base)
    val sheetShape: RoundedCornerShape get() = RoundedCornerShape(topStart = sheetTop, topEnd = sheetTop)
    val pillShape: RoundedCornerShape get() = RoundedCornerShape(percent = 50)

    /** All five stock M3 shape roles share the single 10dp radius. */
    fun toMaterialShapes(): Shapes = Shapes(
        extraSmall = shape,
        small = shape,
        medium = shape,
        large = shape,
        extraLarge = shape
    )
}

val LocalRenewalShapes = staticCompositionLocalOf { RenewalShapes() }

/** Concise shape names used by shared components alongside [RenewalBaseRadius]. */
val RenewalShapes.card: Shape get() = shape
val RenewalShapes.control: Shape get() = shape
val RenewalShapes.field: Shape get() = shape
val RenewalShapes.hero: Shape get() = shape
val RenewalShapes.sheet: Shape get() = sheetShape
val RenewalShapes.pill: Shape get() = pillShape
