package com.app.myapplication.ui.shell

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Width breakpoints for the adaptive shell (no material3-adaptive dependency). */
object ShellBreakpoints {
    val Medium: Dp = 600.dp
    val Expanded: Dp = 840.dp
}

/** Medium and expanded windows use the navigation rail. Compact phones never do. */
fun useNavigationRail(width: Dp): Boolean = width >= ShellBreakpoints.Medium

/** Expanded windows keep the list/detail two-pane layout. */
fun useTwoPane(width: Dp): Boolean = width >= ShellBreakpoints.Expanded

/** The bottom navigation bar is compact-only and only on top-level destinations. */
fun showBottomNavigation(width: Dp, topLevel: Boolean): Boolean =
    topLevel && !useNavigationRail(width)

/** Width of the two-pane detail column: 46% of the space left of a 96dp rail, clamped. */
fun detailPaneWidth(width: Dp): Dp = ((width - 96.dp) * 0.46f).coerceIn(360.dp, 520.dp)

/**
 * Four destinations on a 360dp phone stay readable up to 1.5x font scale with all
 * labels visible (tab labels auto-size down cleanly at 1.3x); beyond that only the
 * active label is shown so labels never clip.
 */
fun alwaysShowNavigationLabels(fontScale: Float): Boolean = fontScale <= 1.5f
