package com.app.myapplication.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.RenewalCategory

private fun strokeIcon(
    name: String,
    autoMirror: Boolean = false,
    strokeWidth: Float = 1.8f,
    block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathFillType = PathFillType.NonZero,
        pathBuilder = block
    )
}.build()

private fun strokeFillIcon(
    name: String,
    strokeWidth: Float = 1.8f,
    block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathFillType = PathFillType.NonZero,
        pathBuilder = block
    )
}.build()

/** Round-rect sub-path helper (cubic-free quadratic corners). */
private fun PathBuilder.roundRect(x0: Float, y0: Float, x1: Float, y1: Float, r: Float) {
    moveTo(x0 + r, y0)
    lineTo(x1 - r, y0)
    quadTo(x1, y0, x1, y0 + r)
    lineTo(x1, y1 - r)
    quadTo(x1, y1, x1 - r, y1)
    lineTo(x0 + r, y1)
    quadTo(x0, y1, x0, y1 - r)
    lineTo(x0, y0 + r)
    quadTo(x0, y0, x0 + r, y0)
    close()
}

/** Circle sub-path using four cubic bezier segments. */
private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    val k = r * 0.5523f
    moveTo(cx, cy - r)
    curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
    curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
    curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
    curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
    close()
}

private fun PathBuilder.sparkle(cx: Float, cy: Float, r: Float) {
    val pinch = r * 0.16f
    moveTo(cx, cy - r)
    quadTo(cx + pinch, cy - pinch, cx + r, cy)
    quadTo(cx + pinch, cy + pinch, cx, cy + r)
    quadTo(cx - pinch, cy + pinch, cx - r, cy)
    quadTo(cx - pinch, cy - pinch, cx, cy - r)
    close()
}

/**
 * Hand-built stroke icon set (Lucide-style geometry) so the app does not depend on the
 * heavyweight extended Material Icons artifact and every glyph shares the same optical weight.
 */
object AppIcons {
    // --- Navigation & chrome ---
    val Back: ImageVector = strokeIcon("Back", autoMirror = true) {
        moveTo(19f, 12f); lineTo(5f, 12f)
        moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
    }
    val Forward: ImageVector = strokeIcon("Forward", autoMirror = true) {
        moveTo(5f, 12f); lineTo(19f, 12f)
        moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
    }
    val ChevronRight: ImageVector = strokeIcon("ChevronRight", autoMirror = true) {
        moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
    }
    val ChevronLeft: ImageVector = strokeIcon("ChevronLeft", autoMirror = true) {
        moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
    }
    val ChevronDown: ImageVector = strokeIcon("ChevronDown") {
        moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
    }
    val Close: ImageVector = strokeIcon("Close") {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }
    val Check: ImageVector = strokeIcon("Check", strokeWidth = 2.1f) {
        moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
    }
    val Plus: ImageVector = strokeIcon("Plus", strokeWidth = 2.1f) {
        moveTo(12f, 5f); lineTo(12f, 19f)
        moveTo(5f, 12f); lineTo(19f, 12f)
    }
    val Search: ImageVector = strokeIcon("Search") {
        circle(11f, 11f, 7f)
        moveTo(16.3f, 16.3f); lineTo(20.5f, 20.5f)
    }
    val Filter: ImageVector = strokeIcon("Filter") {
        moveTo(4f, 7f); lineTo(10f, 7f)
        moveTo(14f, 7f); lineTo(20f, 7f)
        circle(12f, 7f, 2f)
        moveTo(4f, 17f); lineTo(14f, 17f)
        moveTo(18f, 17f); lineTo(20f, 17f)
        circle(16f, 17f, 2f)
    }
    val Sort: ImageVector = strokeIcon("Sort") {
        moveTo(8f, 4f); lineTo(8f, 20f)
        moveTo(4f, 8f); lineTo(8f, 4f); lineTo(12f, 8f)
        moveTo(16f, 20f); lineTo(16f, 4f)
        moveTo(12f, 16f); lineTo(16f, 20f); lineTo(20f, 16f)
    }
    val Share: ImageVector = strokeIcon("Share") {
        circle(18f, 5f, 2.4f)
        circle(6f, 12f, 2.4f)
        circle(18f, 19f, 2.4f)
        moveTo(8.1f, 10.9f); lineTo(15.9f, 6.2f)
        moveTo(8.1f, 13.1f); lineTo(15.9f, 17.8f)
    }
    val More: ImageVector = strokeIcon("More", strokeWidth = 2f) {
        circle(5f, 12f, 1.3f); circle(12f, 12f, 1.3f); circle(19f, 12f, 1.3f)
    }
    val MoreVertical: ImageVector = strokeIcon("MoreVertical", strokeWidth = 2f) {
        circle(12f, 5f, 1.3f); circle(12f, 12f, 1.3f); circle(12f, 19f, 1.3f)
    }
    val ArrowUpRight: ImageVector = strokeIcon("ArrowUpRight") {
        moveTo(7f, 17f); lineTo(17f, 7f)
        moveTo(8f, 7f); lineTo(17f, 7f); lineTo(17f, 16f)
    }
    val ArrowDownRight: ImageVector = strokeIcon("ArrowDownRight") {
        moveTo(7f, 7f); lineTo(17f, 17f)
        moveTo(17f, 8f); lineTo(17f, 17f); lineTo(8f, 17f)
    }
    val Undo: ImageVector = strokeIcon("Undo", autoMirror = true) {
        moveTo(8f, 9f); lineTo(3f, 9f); lineTo(3f, 4f)
        moveTo(3f, 9f)
        curveTo(5f, 5.4f, 8.5f, 3f, 12.5f, 3f)
        curveTo(17.5f, 3f, 21.5f, 7f, 21.5f, 12f)
        curveTo(21.5f, 17f, 17.5f, 21f, 12.5f, 21f)
        curveTo(9.5f, 21f, 7f, 19.5f, 5.5f, 17f)
    }
    val Refresh: ImageVector = strokeIcon("Refresh") {
        moveTo(20f, 11f)
        curveTo(19.4f, 6.8f, 15.9f, 3.5f, 11.6f, 3.5f)
        curveTo(8.4f, 3.5f, 5.6f, 5.1f, 4f, 7.5f)
        moveTo(4f, 3f); lineTo(4f, 7.5f); lineTo(8.5f, 7.5f)
        moveTo(4f, 13f)
        curveTo(4.6f, 17.2f, 8.1f, 20.5f, 12.4f, 20.5f)
        curveTo(15.6f, 20.5f, 18.4f, 18.9f, 20f, 16.5f)
        moveTo(20f, 21f); lineTo(20f, 16.5f); lineTo(15.5f, 16.5f)
    }

    // --- Tabs & core destinations ---
    val Home: ImageVector = strokeIcon("Home") {
        moveTo(4f, 10.5f); lineTo(12f, 4f); lineTo(20f, 10.5f)
        moveTo(6f, 9.5f); lineTo(6f, 20f); lineTo(18f, 20f); lineTo(18f, 9.5f)
        moveTo(10f, 20f); lineTo(10f, 14.5f); lineTo(14f, 14.5f); lineTo(14f, 20f)
    }
    val Calendar: ImageVector = strokeIcon("Calendar") {
        roundRect(4f, 5f, 20f, 21f, 2.5f)
        moveTo(4f, 10f); lineTo(20f, 10f)
        moveTo(8f, 3f); lineTo(8f, 7f)
        moveTo(16f, 3f); lineTo(16f, 7f)
    }
    val PieChart: ImageVector = strokeIcon("PieChart") {
        circle(12f, 12f, 9f)
        moveTo(12f, 12f); lineTo(12f, 3.2f)
        moveTo(12f, 12f); lineTo(19.8f, 16.4f)
    }
    val Settings: ImageVector = strokeIcon("Settings") {
        moveTo(4f, 6f); lineTo(13f, 6f)
        moveTo(17f, 6f); lineTo(20f, 6f)
        circle(15f, 6f, 2f)
        moveTo(4f, 12f); lineTo(6f, 12f)
        moveTo(10f, 12f); lineTo(20f, 12f)
        circle(8f, 12f, 2f)
        moveTo(4f, 18f); lineTo(14f, 18f)
        moveTo(18f, 18f); lineTo(20f, 18f)
        circle(16f, 18f, 2f)
    }

    // --- Domain ---
    val Bell: ImageVector = strokeIcon("Bell") {
        moveTo(18f, 8f)
        curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f)
        curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f)
        curveTo(6f, 15f, 3f, 17f, 3f, 17f)
        lineTo(21f, 17f)
        curveTo(21f, 17f, 18f, 15f, 18f, 8f)
        close()
        moveTo(13.7f, 21f)
        curveTo(13f, 21.8f, 12.5f, 22f, 12f, 22f)
        curveTo(11.5f, 22f, 11f, 21.8f, 10.3f, 21f)
    }
    val BellOff: ImageVector = strokeIcon("BellOff") {
        moveTo(18f, 8f)
        curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f)
        curveTo(10.8f, 2f, 9.7f, 2.4f, 8.8f, 3f)
        moveTo(6f, 8f)
        curveTo(6f, 15f, 3f, 17f, 3f, 17f)
        lineTo(17f, 17f)
        moveTo(10.3f, 21f)
        curveTo(11f, 21.8f, 11.5f, 22f, 12f, 22f)
        curveTo(12.5f, 22f, 13f, 21.8f, 13.7f, 21f)
        moveTo(3f, 3f); lineTo(21f, 21f)
    }
    val Clock: ImageVector = strokeIcon("Clock") {
        circle(12f, 12f, 9f)
        moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
    }
    val Alarm: ImageVector = strokeIcon("Alarm") {
        circle(12f, 13f, 8f)
        moveTo(12f, 9f); lineTo(12f, 13f); lineTo(15f, 15f)
        moveTo(5f, 3f); lineTo(2f, 6f)
        moveTo(19f, 3f); lineTo(22f, 6f)
    }
    val Repeat: ImageVector = strokeIcon("Repeat") {
        moveTo(17f, 2f); lineTo(21f, 6f); lineTo(17f, 10f)
        moveTo(3f, 11f); lineTo(3f, 9f)
        curveTo(3f, 6.8f, 4.8f, 5f, 7f, 5f)
        lineTo(21f, 5f)
        moveTo(7f, 22f); lineTo(3f, 18f); lineTo(7f, 14f)
        moveTo(21f, 13f); lineTo(21f, 15f)
        curveTo(21f, 17.2f, 19.2f, 19f, 17f, 19f)
        lineTo(3f, 19f)
    }
    val Pause: ImageVector = strokeIcon("Pause") {
        moveTo(8f, 5f); lineTo(8f, 19f)
        moveTo(16f, 5f); lineTo(16f, 19f)
    }
    val Play: ImageVector = strokeIcon("Play") {
        moveTo(7f, 4.5f); lineTo(19f, 12f); lineTo(7f, 19.5f); close()
    }
    val Trash: ImageVector = strokeIcon("Trash") {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
        moveTo(6f, 7f); lineTo(6.8f, 19.5f)
        curveTo(6.9f, 20.3f, 7.5f, 21f, 8.3f, 21f)
        lineTo(15.7f, 21f)
        curveTo(16.5f, 21f, 17.1f, 20.3f, 17.2f, 19.5f)
        lineTo(18f, 7f)
        moveTo(10f, 11f); lineTo(10f, 17f)
        moveTo(14f, 11f); lineTo(14f, 17f)
    }
    val Copy: ImageVector = strokeIcon("Copy") {
        roundRect(8f, 8f, 20f, 20f, 2.5f)
        moveTo(4f, 16f)
        curveTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
        lineTo(2f, 4f)
        curveTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
        lineTo(14f, 2f)
        curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
    }
    val Edit: ImageVector = strokeIcon("Edit") {
        moveTo(4f, 20f); lineTo(4.6f, 16.4f); lineTo(16.9f, 4.1f)
        curveTo(17.7f, 3.3f, 19f, 3.3f, 19.8f, 4.1f)
        lineTo(19.9f, 4.2f)
        curveTo(20.7f, 5f, 20.7f, 6.3f, 19.9f, 7.1f)
        lineTo(7.6f, 19.4f)
        close()
        moveTo(14.5f, 6.5f); lineTo(17.5f, 9.5f)
    }
    val Sparkles: ImageVector = strokeIcon("Sparkles") {
        sparkle(10f, 10f, 7f)
        sparkle(18f, 5f, 3f)
        sparkle(18f, 17f, 3f)
    }
    val Receipt: ImageVector = strokeIcon("Receipt") {
        moveTo(6f, 3f); lineTo(18f, 3f); lineTo(18f, 21f)
        lineTo(15f, 18.5f); lineTo(12f, 21f); lineTo(9f, 18.5f); lineTo(6f, 21f); close()
        moveTo(9f, 8f); lineTo(15f, 8f)
        moveTo(9f, 12f); lineTo(15f, 12f)
    }
    val Scan: ImageVector = strokeIcon("Scan") {
        moveTo(4f, 8f); lineTo(4f, 6f); quadTo(4f, 4f, 6f, 4f); lineTo(8f, 4f)
        moveTo(16f, 4f); lineTo(18f, 4f); quadTo(20f, 4f, 20f, 6f); lineTo(20f, 8f)
        moveTo(20f, 16f); lineTo(20f, 18f); quadTo(20f, 20f, 18f, 20f); lineTo(16f, 20f)
        moveTo(8f, 20f); lineTo(6f, 20f); quadTo(4f, 20f, 4f, 18f); lineTo(4f, 16f)
        moveTo(7f, 12f); lineTo(17f, 12f)
    }
    val Zap: ImageVector = strokeIcon("Zap") {
        moveTo(13f, 2f); lineTo(4f, 14f); lineTo(11f, 14f); lineTo(10f, 22f)
        lineTo(20f, 10f); lineTo(13f, 10f); close()
    }
    val TrendingUp: ImageVector = strokeIcon("TrendingUp") {
        moveTo(3f, 17f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(21f, 7f)
        moveTo(15f, 7f); lineTo(21f, 7f); lineTo(21f, 13f)
    }
    val TrendingDown: ImageVector = strokeIcon("TrendingDown") {
        moveTo(3f, 7f); lineTo(9f, 13f); lineTo(13f, 9f); lineTo(21f, 17f)
        moveTo(15f, 17f); lineTo(21f, 17f); lineTo(21f, 11f)
    }
    val Crown: ImageVector = strokeIcon("Crown") {
        moveTo(3f, 7f); lineTo(8f, 11f); lineTo(12f, 5f); lineTo(16f, 11f); lineTo(21f, 7f)
        lineTo(19f, 18f); lineTo(5f, 18f); close()
        moveTo(5f, 21f); lineTo(19f, 21f)
    }
    val Lock: ImageVector = strokeIcon("Lock") {
        roundRect(5f, 11f, 19f, 21f, 2.5f)
        moveTo(8f, 11f); lineTo(8f, 7f)
        curveTo(8f, 4.8f, 9.8f, 3f, 12f, 3f)
        curveTo(14.2f, 3f, 16f, 4.8f, 16f, 7f)
        lineTo(16f, 11f)
        moveTo(12f, 15f); lineTo(12f, 17.5f)
    }
    val Shield: ImageVector = strokeIcon("Shield") {
        moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11f)
        curveTo(19f, 16f, 16f, 20f, 12f, 21.5f)
        curveTo(8f, 20f, 5f, 16f, 5f, 11f)
        lineTo(5f, 6f); close()
        moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.5f, 9.5f)
    }
    val Fingerprint: ImageVector = strokeIcon("Fingerprint") {
        moveTo(7f, 18f)
        curveTo(8.5f, 15.5f, 8.5f, 13f, 8.5f, 12.5f)
        curveTo(8.5f, 10.5f, 10f, 9f, 12f, 9f)
        curveTo(14f, 9f, 15.5f, 10.5f, 15.5f, 12.5f)
        curveTo(15.5f, 15f, 15.2f, 17.5f, 14f, 20f)
        moveTo(10f, 21f)
        curveTo(11.5f, 18.5f, 11.8f, 16f, 11.8f, 13f)
        curveTo(11.8f, 12.4f, 12.4f, 12.2f, 12.8f, 12.7f)
        curveTo(13f, 13.2f, 13f, 13.8f, 13f, 14.2f)
        curveTo(13f, 16.5f, 12.4f, 18.8f, 11.4f, 21f)
        moveTo(5f, 16f)
        curveTo(5.5f, 14.5f, 5.6f, 13f, 5.6f, 11.5f)
        curveTo(5.6f, 7.8f, 8.4f, 4.8f, 12f, 4.8f)
        curveTo(15.6f, 4.8f, 18.4f, 7.8f, 18.4f, 11.5f)
        curveTo(18.4f, 13.5f, 18.2f, 15.5f, 17.5f, 17.5f)
    }
    val Key: ImageVector = strokeIcon("Key") {
        circle(8f, 15f, 4.5f)
        moveTo(11.2f, 11.8f); lineTo(20f, 3f)
        moveTo(16f, 7f); lineTo(19f, 10f)
        moveTo(13.5f, 9.5f); lineTo(16f, 12f)
    }
    val Sun: ImageVector = strokeIcon("Sun") {
        circle(12f, 12f, 4.5f)
        moveTo(12f, 2.5f); lineTo(12f, 5f)
        moveTo(12f, 19f); lineTo(12f, 21.5f)
        moveTo(2.5f, 12f); lineTo(5f, 12f)
        moveTo(19f, 12f); lineTo(21.5f, 12f)
        moveTo(5f, 5f); lineTo(6.8f, 6.8f)
        moveTo(17.2f, 17.2f); lineTo(19f, 19f)
        moveTo(19f, 5f); lineTo(17.2f, 6.8f)
        moveTo(6.8f, 17.2f); lineTo(5f, 19f)
    }
    val Moon: ImageVector = strokeIcon("Moon") {
        moveTo(20.5f, 13.2f)
        curveTo(19.2f, 17.8f, 15f, 21f, 10.2f, 20.2f)
        curveTo(5.2f, 19.4f, 1.8f, 14.4f, 2.6f, 9.4f)
        curveTo(3.2f, 5.6f, 6.2f, 2.6f, 10f, 2.2f)
        curveTo(8.8f, 4.2f, 8.4f, 6.8f, 9.2f, 9.2f)
        curveTo(10.4f, 12.8f, 14f, 15f, 17.8f, 14.4f)
        curveTo(18.8f, 14.2f, 19.7f, 13.8f, 20.5f, 13.2f)
        close()
    }
    val Monitor: ImageVector = strokeIcon("Monitor") {
        roundRect(3f, 4f, 21f, 16f, 2f)
        moveTo(8f, 21f); lineTo(16f, 21f)
        moveTo(12f, 16f); lineTo(12f, 21f)
    }
    val Palette: ImageVector = strokeIcon("Palette") {
        moveTo(12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f)
        curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        curveTo(13.7f, 21f, 14.5f, 19.8f, 14f, 18.5f)
        curveTo(13.4f, 17f, 14.4f, 15.5f, 16f, 15.5f)
        lineTo(18.5f, 15.5f)
        curveTo(20.4f, 15.5f, 21.8f, 14f, 21.5f, 12.2f)
        curveTo(21f, 7f, 17f, 3f, 12f, 3f)
        close()
        circle(8f, 10f, 1.1f); circle(10.5f, 6.8f, 1.1f)
        circle(14.5f, 6.8f, 1.1f); circle(17f, 10.2f, 1.1f)
    }
    val Droplet: ImageVector = strokeIcon("Droplet") {
        moveTo(12f, 3f)
        curveTo(12f, 3f, 5f, 10f, 5f, 14.5f)
        curveTo(5f, 18.4f, 8.1f, 21.5f, 12f, 21.5f)
        curveTo(15.9f, 21.5f, 19f, 18.4f, 19f, 14.5f)
        curveTo(19f, 10f, 12f, 3f, 12f, 3f)
        close()
    }
    val Wallet: ImageVector = strokeIcon("Wallet") {
        roundRect(3f, 6f, 21f, 20f, 3f)
        moveTo(3f, 10f); lineTo(21f, 10f)
        moveTo(7f, 15f); lineTo(11f, 15f)
    }
    val Coins: ImageVector = strokeIcon("Coins") {
        circle(8f, 8f, 5.5f)
        moveTo(15.5f, 6.5f)
        curveTo(18.3f, 7.4f, 20.5f, 10f, 20.5f, 13f)
        curveTo(20.5f, 17f, 17.2f, 20.3f, 13.2f, 20.3f)
        curveTo(11f, 20.3f, 9f, 19.2f, 7.7f, 17.6f)
        moveTo(8f, 5.5f); lineTo(8f, 10.5f)
        moveTo(5.5f, 8f); lineTo(10.5f, 8f)
    }
    val Download: ImageVector = strokeIcon("Download") {
        moveTo(12f, 3f); lineTo(12f, 15f)
        moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
        moveTo(4f, 19f); lineTo(4f, 20f); quadTo(4f, 21f, 5f, 21f)
        lineTo(19f, 21f); quadTo(20f, 21f, 20f, 20f); lineTo(20f, 19f)
    }
    val Upload: ImageVector = strokeIcon("Upload") {
        moveTo(12f, 16f); lineTo(12f, 4f)
        moveTo(7f, 9f); lineTo(12f, 4f); lineTo(17f, 9f)
        moveTo(4f, 19f); lineTo(4f, 20f); quadTo(4f, 21f, 5f, 21f)
        lineTo(19f, 21f); quadTo(20f, 21f, 20f, 20f); lineTo(20f, 19f)
    }
    val FileText: ImageVector = strokeIcon("FileText") {
        moveTo(14f, 3f); lineTo(6f, 3f)
        curveTo(4.9f, 3f, 4f, 3.9f, 4f, 5f)
        lineTo(4f, 19f)
        curveTo(4f, 20.1f, 4.9f, 21f, 6f, 21f)
        lineTo(18f, 21f)
        curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
        lineTo(20f, 9f); close()
        moveTo(14f, 3f); lineTo(14f, 9f); lineTo(20f, 9f)
        moveTo(8f, 13f); lineTo(16f, 13f)
        moveTo(8f, 17f); lineTo(13f, 17f)
    }
    val FileSpreadsheet: ImageVector = strokeIcon("FileSpreadsheet") {
        moveTo(14f, 3f); lineTo(6f, 3f)
        curveTo(4.9f, 3f, 4f, 3.9f, 4f, 5f)
        lineTo(4f, 19f)
        curveTo(4f, 20.1f, 4.9f, 21f, 6f, 21f)
        lineTo(18f, 21f)
        curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
        lineTo(20f, 9f); close()
        moveTo(14f, 3f); lineTo(14f, 9f); lineTo(20f, 9f)
        moveTo(8f, 13f); lineTo(16f, 13f)
        moveTo(8f, 17f); lineTo(16f, 17f)
        moveTo(12f, 13f); lineTo(12f, 17f)
    }
    val User: ImageVector = strokeIcon("User") {
        circle(12f, 8f, 4f)
        moveTo(4f, 21f)
        curveTo(4f, 16.6f, 7.6f, 14f, 12f, 14f)
        curveTo(16.4f, 14f, 20f, 16.6f, 20f, 21f)
    }
    val LogOut: ImageVector = strokeIcon("LogOut") {
        moveTo(9f, 21f); lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 5f)
        curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
        lineTo(9f, 3f)
        moveTo(16f, 17f); lineTo(21f, 12f); lineTo(16f, 7f)
        moveTo(21f, 12f); lineTo(9f, 12f)
    }
    val AlertTriangle: ImageVector = strokeIcon("AlertTriangle") {
        moveTo(10.3f, 4f)
        curveTo(11.1f, 2.6f, 12.9f, 2.6f, 13.7f, 4f)
        lineTo(21.3f, 17.5f)
        curveTo(22.1f, 18.9f, 21.1f, 20.5f, 19.5f, 20.5f)
        lineTo(4.5f, 20.5f)
        curveTo(2.9f, 20.5f, 1.9f, 18.9f, 2.7f, 17.5f)
        close()
        moveTo(12f, 9f); lineTo(12f, 13.5f)
        moveTo(12f, 17f); lineTo(12.01f, 17f)
    }
    val Info: ImageVector = strokeIcon("Info") {
        circle(12f, 12f, 9f)
        moveTo(12f, 11f); lineTo(12f, 16.5f)
        moveTo(12f, 7.5f); lineTo(12.01f, 7.5f)
    }
    val CheckCircle: ImageVector = strokeIcon("CheckCircle") {
        circle(12f, 12f, 9f)
        moveTo(8f, 12.3f); lineTo(10.8f, 15f); lineTo(16f, 9.5f)
    }
    val Circle: ImageVector = strokeIcon("Circle") {
        circle(12f, 12f, 9f)
    }
    val Tag: ImageVector = strokeIcon("Tag") {
        moveTo(20.5f, 13.3f); lineTo(13.3f, 20.5f)
        curveTo(12.5f, 21.3f, 11.5f, 21.3f, 10.7f, 20.5f)
        lineTo(3.5f, 13.3f)
        curveTo(3.2f, 13f, 3f, 12.6f, 3f, 12.2f)
        lineTo(3f, 4.5f)
        curveTo(3f, 3.7f, 3.7f, 3f, 4.5f, 3f)
        lineTo(12.2f, 3f)
        curveTo(12.6f, 3f, 13f, 3.2f, 13.3f, 3.5f)
        lineTo(20.5f, 10.7f)
        curveTo(21.3f, 11.5f, 21.3f, 12.5f, 20.5f, 13.3f)
        close()
        circle(7.5f, 7.5f, 1.2f)
    }
    val Gift: ImageVector = strokeIcon("Gift") {
        roundRect(3f, 8f, 21f, 21f, 1.5f)
        moveTo(3f, 12f); lineTo(21f, 12f)
        moveTo(12f, 8f); lineTo(12f, 21f)
        moveTo(12f, 8f)
        curveTo(10f, 8f, 7.5f, 7f, 7.5f, 5f)
        curveTo(7.5f, 3.3f, 9f, 3f, 10f, 3.6f)
        curveTo(11.3f, 4.4f, 12f, 6.5f, 12f, 8f)
        close()
        moveTo(12f, 8f)
        curveTo(14f, 8f, 16.5f, 7f, 16.5f, 5f)
        curveTo(16.5f, 3.3f, 15f, 3f, 14f, 3.6f)
        curveTo(12.7f, 4.4f, 12f, 6.5f, 12f, 8f)
        close()
    }
    val Target: ImageVector = strokeIcon("Target") {
        circle(12f, 12f, 9f)
        circle(12f, 12f, 5f)
        circle(12f, 12f, 1.4f)
    }
    val Globe: ImageVector = strokeIcon("Globe") {
        circle(12f, 12f, 9f)
        moveTo(3f, 12f); lineTo(21f, 12f)
        moveTo(12f, 3f)
        curveTo(9f, 6f, 9f, 18f, 12f, 21f)
        moveTo(12f, 3f)
        curveTo(15f, 6f, 15f, 18f, 12f, 21f)
    }
    val Eye: ImageVector = strokeIcon("Eye") {
        moveTo(2f, 12f)
        curveTo(5f, 6.5f, 8.5f, 4f, 12f, 4f)
        curveTo(15.5f, 4f, 19f, 6.5f, 22f, 12f)
        curveTo(19f, 17.5f, 15.5f, 20f, 12f, 20f)
        curveTo(8.5f, 20f, 5f, 17.5f, 2f, 12f)
        close()
        circle(12f, 12f, 3f)
    }
    val Hourglass: ImageVector = strokeIcon("Hourglass") {
        moveTo(5f, 22f); lineTo(19f, 22f)
        moveTo(5f, 2f); lineTo(19f, 2f)
        moveTo(17f, 22f); lineTo(17f, 17.8f)
        curveTo(17f, 17f, 16.7f, 16.2f, 16.1f, 15.6f)
        lineTo(12f, 11.5f)
        lineTo(7.9f, 15.6f)
        curveTo(7.3f, 16.2f, 7f, 17f, 7f, 17.8f)
        lineTo(7f, 22f)
        moveTo(7f, 2f); lineTo(7f, 6.2f)
        curveTo(7f, 7f, 7.3f, 7.8f, 7.9f, 8.4f)
        lineTo(12f, 12.5f)
        lineTo(16.1f, 8.4f)
        curveTo(16.7f, 7.8f, 17f, 7f, 17f, 6.2f)
        lineTo(17f, 2f)
    }
    val Umbrella: ImageVector = strokeIcon("Umbrella") {
        moveTo(3f, 12f)
        curveTo(3f, 7f, 7f, 3f, 12f, 3f)
        curveTo(17f, 3f, 21f, 7f, 21f, 12f)
        lineTo(3f, 12f); close()
        moveTo(12f, 3f); lineTo(12f, 18f)
        curveTo(12f, 20f, 13.5f, 21f, 15f, 21f)
        curveTo(16.7f, 21f, 18f, 19.7f, 18f, 18f)
    }
    val Logo: ImageVector = strokeFillIcon("Logo") {
        // Circular renewal mark: outer ring with arrow head + check tick.
        moveTo(20.5f, 12f)
        curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
        curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
        curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
        curveTo(15.3f, 20.5f, 18.2f, 18.7f, 19.6f, 16f)
        moveTo(20.5f, 7f); lineTo(20.5f, 12f); lineTo(15.5f, 12f)
        moveTo(8.5f, 12.3f); lineTo(11f, 14.8f); lineTo(15.5f, 10f)
    }
}

/** Category glyph used on tiles, pills and pickers. */
fun categoryIcon(category: RenewalCategory): ImageVector = when (category) {
    RenewalCategory.SUBSCRIPTION -> AppIcons.Repeat
    RenewalCategory.TRIAL -> AppIcons.Hourglass
    RenewalCategory.WARRANTY -> AppIcons.Shield
    RenewalCategory.INSURANCE -> AppIcons.Umbrella
    RenewalCategory.OTHER -> AppIcons.Tag
    RenewalCategory.ENTERTAINMENT -> AppIcons.Play
    RenewalCategory.PRODUCTIVITY -> AppIcons.Tag
    RenewalCategory.PRODUCTIVITY_AI -> AppIcons.Sparkles
    RenewalCategory.AI_ASSISTANT -> AppIcons.Sparkles
    RenewalCategory.CLOUD_STORAGE -> AppIcons.Tag
    RenewalCategory.UTILITIES -> AppIcons.Tag
    RenewalCategory.SECURITY -> AppIcons.Lock
    RenewalCategory.PHOTOGRAPHY -> AppIcons.Palette
    RenewalCategory.HEALTH -> AppIcons.Tag
}

fun categoryIcon(categoryKey: String): ImageVector = when (categoryKey) {
    "SUBSCRIPTION" -> AppIcons.Repeat
    "TRIAL" -> AppIcons.Hourglass
    "WARRANTY" -> AppIcons.Shield
    "INSURANCE" -> AppIcons.Umbrella
    else -> AppIcons.Tag
}

/** Vector drawable resource covering all 14 [RenewalCategory] entries for [ServiceMonogram] fallbacks. */
@DrawableRes
fun categoryDrawableRes(category: RenewalCategory?): Int = when (category) {
    RenewalCategory.SUBSCRIPTION, RenewalCategory.OTHER, null -> R.drawable.ic_cat_subscription
    RenewalCategory.TRIAL -> R.drawable.ic_cat_trial
    RenewalCategory.WARRANTY -> R.drawable.ic_cat_warranty
    RenewalCategory.INSURANCE -> R.drawable.ic_cat_insurance
    RenewalCategory.ENTERTAINMENT -> R.drawable.ic_cat_entertainment
    RenewalCategory.PRODUCTIVITY -> R.drawable.ic_cat_productivity
    RenewalCategory.PRODUCTIVITY_AI, RenewalCategory.AI_ASSISTANT -> R.drawable.ic_cat_ai
    RenewalCategory.CLOUD_STORAGE -> R.drawable.ic_cat_cloud
    RenewalCategory.UTILITIES -> R.drawable.ic_cat_utilities
    RenewalCategory.SECURITY -> R.drawable.ic_cat_security
    RenewalCategory.PHOTOGRAPHY -> R.drawable.ic_cat_photography
    RenewalCategory.HEALTH -> R.drawable.ic_cat_health
}
