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

/** Layout constants shared by the shell and screens. */
object Layout {
    val edge: Dp = 20.dp
    val touchTarget: Dp = 48.dp
    val primaryControl: Dp = 56.dp
    val dockHeight: Dp = 68.dp
    val dockClearance: Dp = 118.dp
    val topBarHeight: Dp = 56.dp
    val hairline: Dp = 1.dp
}

/** Uniform card insets: text and icons never sit against a rounded border. */
val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)

/** Compact inset for small nested panels and preview tiles. */
val DenseCardPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
