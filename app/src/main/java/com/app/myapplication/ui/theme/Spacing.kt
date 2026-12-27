package com.app.myapplication.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Layer 1 4dp rhythm scale: 4 / 8 / 12 / 16 / 20 / 24 / 32 / 40dp. */
object Spacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 40.dp

    /** Ordered scale for tests and spacing audits. */
    val scale: List<Dp> = listOf(xxs, xs, sm, md, lg, xl, xxl, xxxl)
}

/**
 * Stitch layout constants: phone column max 412dp, page horizontal edge 16dp,
 * card padding 20dp, grouped-row gap 3dp, header vertical rhythm 8/12dp.
 */
object StitchSpacing {
    val phoneMaxWidth: Dp = 412.dp
    val pageEdge: Dp = 16.dp
    val cardPad: Dp = 20.dp
    val segGap: Dp = 3.dp
    val headerTop: Dp = 8.dp
    val headerBottom: Dp = 12.dp
    val iconButton: Dp = 36.dp
    val monogram: Dp = 40.dp
    val fab: Dp = 56.dp
    val fabBottom: Dp = 80.dp
    val navBarHeight: Dp = 62.dp
    val stickyBarHeight: Dp = 68.dp
    val rowMinHeight: Dp = 76.dp
    val touchTarget: Dp = 48.dp
}

/** Layout constants shared by the shell and screens. */
object Layout {
    val edge: Dp = 16.dp
    val touchTarget: Dp = 48.dp
    val rowHeight: Dp = 64.dp
    val primaryControl: Dp = 52.dp
    val dockHeight: Dp = 62.dp
    val dockClearance: Dp = 112.dp
    val topBarHeight: Dp = 56.dp
    val hairline: Dp = 1.dp
    val iconMedium: Dp = 20.dp
    val iconSmall: Dp = 16.dp
    val monogramCompact: Dp = 24.dp
}

/** Uniform card insets: text and icons never sit against a rounded border. */
val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)

/** Compact inset for small nested panels and preview tiles. */
val DenseCardPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
