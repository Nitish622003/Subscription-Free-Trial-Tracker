package com.app.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sv.lib.squircleshape.CornerSmoothing
import sv.lib.squircleshape.SquircleShape

/**
 * Flagship radii extracted from the Stitch HTML:
 *  - squircle cards 20dp, dialog/onboarding card 24dp (rounded-3xl)
 *  - inner grouped rows 5dp, sheets 24dp top-only
 *  - FAB 16dp, monogram 12dp, icon tiles 8dp (rounded-lg), chips 12dp (rounded-xl)
 */
val RenewalBaseRadius: Dp = 20.dp
val RenewalSheetTopRadius: Dp = 24.dp
val RenewalDialogRadius: Dp = 24.dp

/** Card + grouped-row radii. */
val RenewalPassRadius: Dp = 20.dp
val RenewalSummaryRadius: Dp = 20.dp
val RenewalRowRadius: Dp = 20.dp
val RenewalRowInnerRadius: Dp = 5.dp
val RenewalBadgeRadius: Dp = 12.dp

/** Deck / bento / FAB. */
val RenewalDeckRadius: Dp = 20.dp
val RenewalGroupRadius: Dp = 20.dp
val RenewalTileInnerRadius: Dp = 5.dp
val RenewalBentoRadius: Dp = 20.dp
val RenewalFabRadius: Dp = 16.dp

/** Small nested radii (Tailwind defaults used by the reference). */
val RenewalMonogramRadius: Dp = 12.dp
val RenewalIconTileRadius: Dp = 8.dp
val RenewalChipRadius: Dp = 12.dp
val RenewalFieldRadius: Dp = 12.dp

@Immutable
data class RenewalShapes(
    val base: Dp = RenewalBaseRadius,
    val sheetTop: Dp = RenewalSheetTopRadius
) {
    /** Base tactile squircle shared by cards, controls and Material 3 roles. */
    val shape: SquircleShape get() = SquircleShape(base, CornerSmoothing.Medium)

    /** Top-only squircle for modal sheets. */
    val sheetShape: SquircleShape get() = SquircleShape(
        topStart = sheetTop,
        topEnd = sheetTop,
        bottomStart = 0.dp,
        bottomEnd = 0.dp,
        smoothing = CornerSmoothing.Medium
    )

    val pillShape: RoundedCornerShape get() = RoundedCornerShape(percent = 50)
    val dialogShape: SquircleShape get() = SquircleShape(RenewalDialogRadius, CornerSmoothing.Medium)

    val passShape: SquircleShape get() = SquircleShape(RenewalPassRadius, CornerSmoothing.Medium)
    val summaryShape: SquircleShape get() = SquircleShape(RenewalSummaryRadius, CornerSmoothing.Medium)
    val badgeShape: SquircleShape get() = SquircleShape(RenewalBadgeRadius, CornerSmoothing.Medium)
    val fabShape: SquircleShape get() = SquircleShape(RenewalFabRadius, CornerSmoothing.Medium)
    val deckShape: SquircleShape get() = SquircleShape(RenewalDeckRadius, CornerSmoothing.Medium)
    val bentoShape: SquircleShape get() = SquircleShape(RenewalBentoRadius, CornerSmoothing.Medium)

    /** Position-aware grouped rows: 20dp outer corners, 5dp inner corners. */
    val rowSingleShape: SquircleShape get() = SquircleShape(RenewalRowRadius, CornerSmoothing.Medium)
    val rowFirstShape: SquircleShape get() = SquircleShape(
        topStart = RenewalRowRadius,
        topEnd = RenewalRowRadius,
        bottomStart = RenewalRowInnerRadius,
        bottomEnd = RenewalRowInnerRadius,
        smoothing = CornerSmoothing.Medium
    )
    val rowMiddleShape: SquircleShape get() = SquircleShape(RenewalRowInnerRadius, CornerSmoothing.Medium)
    val rowLastShape: SquircleShape get() = SquircleShape(
        topStart = RenewalRowInnerRadius,
        topEnd = RenewalRowInnerRadius,
        bottomStart = RenewalRowRadius,
        bottomEnd = RenewalRowRadius,
        smoothing = CornerSmoothing.Medium
    )

    /** Legacy segmented tile aliases kept in sync with grouped-row squircles. */
    val tileTopShape: SquircleShape get() = rowFirstShape
    val tileMiddleShape: SquircleShape get() = rowMiddleShape
    val tileBottomShape: SquircleShape get() = rowLastShape
    val tileSingleShape: SquircleShape get() = rowSingleShape

    /** Stock M3 roles share the base squircle language. */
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
