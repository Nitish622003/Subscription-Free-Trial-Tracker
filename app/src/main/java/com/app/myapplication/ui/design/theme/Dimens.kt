package com.app.myapplication.ui.design.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Fixed spacing scale: 4 / 8 / 12 / 16 / 20 / 24 / 32 / 40dp. */
object Spacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 40.dp
}

/** Uniform card insets: text and icons never sit against a rounded border. */
val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)

/** Compact inset for small nested panels and preview tiles. */
val DenseCardPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/** Minimum interactive target from Material accessibility guidance. */
object Layout {
    val touchTarget: Dp = 48.dp
    val primaryControl: Dp = 56.dp
    val dockHeight: Dp = 68.dp
    val dockClearance: Dp = 118.dp
    val topBarHeight: Dp = 56.dp
    val hairline: Dp = 1.dp
}

/** Content inset that clears the floating dock *and* the system navigation bar (gesture or 3-button). */
@Composable
fun dockClearanceWithInsets(extra: Dp = 0.dp): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return Layout.dockClearance + navBottom + extra
}

@Immutable
data class ScreenMetrics(val horizontal: Dp, val top: Dp, val bottom: Dp)

/** Window width buckets used for adaptive layout (compact phone / medium / expanded). */
enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }

fun screenMetrics(widthClass: WindowWidthClass): ScreenMetrics = when (widthClass) {
    WindowWidthClass.COMPACT -> ScreenMetrics(horizontal = 20.dp, top = 16.dp, bottom = Layout.dockClearance)
    WindowWidthClass.MEDIUM -> ScreenMetrics(horizontal = 28.dp, top = 24.dp, bottom = 104.dp)
    WindowWidthClass.EXPANDED -> ScreenMetrics(horizontal = 32.dp, top = 28.dp, bottom = 112.dp)
}
