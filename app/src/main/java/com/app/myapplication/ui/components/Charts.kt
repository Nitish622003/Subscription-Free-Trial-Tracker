package com.app.myapplication.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.LocalReducedMotion
import com.app.myapplication.ui.theme.Motion
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.StitchType
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

/**
 * Drives the shared chart reveal animation. Returns the state so callers read it
 * only in Layout or Draw phase instead of recomposing on every animation frame.
 */
@Composable
internal fun rememberChartReveal(): State<Float> {
    val reduced = LocalReducedMotion.current
    var appeared by remember { mutableStateOf(reduced) }
    LaunchedEffect(reduced) { appeared = true }
    val progress = animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = if (reduced) Motion.quick() else Motion.emphasized(),
        label = "chartReveal"
    )
    return if (reduced) remember { mutableStateOf(1f) } else progress
}

/** Layout-phase width fraction so animated bars do not recompose each frame. */
private fun Modifier.fractionalWidth(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) {
        (constraints.maxWidth * fraction().coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(constraints.minWidth, constraints.maxWidth)
    } else {
        constraints.minWidth
    }
    val placeable = measurable.measure(
        constraints.copy(minWidth = width, maxWidth = width)
    )
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}

/** Places a tooltip centered at a horizontal fraction of the available width, clamped in bounds. */
private fun Modifier.centerAtFraction(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val x = (fraction().coerceIn(0f, 1f) * constraints.maxWidth - placeable.width / 2f)
        .roundToInt()
        .coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(x, 0) }
}

/** Layout-phase height fraction so animated bars do not recompose each frame. */
private fun Modifier.fractionalHeight(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val height = if (constraints.hasBoundedHeight) {
        (constraints.maxHeight * fraction().coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(constraints.minHeight, constraints.maxHeight)
    } else {
        constraints.minHeight
    }
    val placeable = measurable.measure(
        constraints.copy(minHeight = height, maxHeight = height)
    )
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}

// ---------------------------------------------------------------------------
// Forecast series (pure)
// ---------------------------------------------------------------------------

data class ForecastBucket(val start: LocalDate, val end: LocalDate, val amountMinor: Long)

/** One colored line in the forecast chart (e.g. a subscription type), aligned to the buckets. */
data class ForecastSeries(val label: String, val color: Color, val values: List<Long>)

/**
 * Groups upcoming renewals for one currency and window into evenly sized buckets,
 * used by the forecast area chart. Pure so it can be unit-tested.
 */
fun buildForecastBuckets(
    items: List<RenewalItem>,
    currencyCode: String,
    days: Int,
    today: LocalDate = LocalDate.now()
): List<ForecastBucket> {
    val windowDays = days.coerceIn(1, 366)
    val bucketCount = 28
    val bucketDays = max(1, (windowDays + bucketCount - 1) / bucketCount)
    val totals = LongArray(windowDays + 1)
    items.filter { it.isActive && it.currencyCode == currencyCode && it.costMinor > 0L }.forEach { item ->
        var date = LocalDate.ofEpochDay(item.nextRenewalEpochDay)
        var guard = 0
        val end = today.plusDays(windowDays.toLong())
        while (!date.isAfter(end) && guard < 400) {
            val offset = date.toEpochDay() - today.toEpochDay()
            if (offset in 0..windowDays) totals[offset.toInt()] += item.costMinor
            val next = RenewalAnchor.advance(item, date) ?: break
            date = next
            guard++
        }
    }
    val buckets = mutableListOf<ForecastBucket>()
    var startOffset = 0
    while (startOffset <= windowDays) {
        val endOffset = minOf(startOffset + bucketDays - 1, windowDays)
        var sum = 0L
        for (i in startOffset..endOffset) sum += totals[i]
        buckets += ForecastBucket(
            start = today.plusDays(startOffset.toLong()),
            end = today.plusDays(endOffset.toLong()),
            amountMinor = sum
        )
        startOffset += bucketDays
    }
    return buckets
}

// ---------------------------------------------------------------------------
// Forecast area chart (interactive scrubbable spend trend)
// ---------------------------------------------------------------------------

/** One scrubbable point on the recurring spend trend line, in 320 x 116 SVG coordinates. */
data class TrendPoint(
    val key: String,
    val short: String,
    val full: String,
    val amountMinor: Long,
    val delta: String,
    val x: Float,
    val y: Float
)

/**
 * Mock-matched interactive line/area chart: emerald curve with faded area fill,
 * dashed $60 cap reference line, crosshair, halo, floating tooltip pill and an
 * x-axis selector row. Tap or drag horizontally to scrub between points.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastChart(
    buckets: List<ForecastBucket>,
    modifier: Modifier = Modifier,
    height: Dp = 116.dp,
    contentDescription: String? = null,
    lineColor: Color = Stitch.emerald,
    fillColor: Color = Stitch.emerald,
    labelColor: Color = Stitch.slate,
    valueFormatter: (Long) -> String = { it.toString() },
    series: List<ForecastSeries> = emptyList(),
    markerBackground: Color = Stitch.card,
    capMinor: Long = 6000L,
    points: List<TrendPoint> = emptyList(),
    selectedIndex: Int = 0,
    onSelect: (Int) -> Unit = {},
    hintText: String = "",
    capLabel: String = ""
) {
    val haptics = RenewalTheme.haptics
    val reveal = rememberChartReveal()
    val ink = Stitch.ink
    val slate = Stitch.slate
    val emerald = lineColor
    val card = markerBackground
    val active = points.getOrNull(selectedIndex) ?: points.lastOrNull()
    val rangeFmt = rememberDateFormatter("d MMM")
    val bucketRange = buckets.firstOrNull()?.let { first ->
        buckets.lastOrNull()?.let { last ->
            stringResource(R.string.forecast_range_pair, first.start.format(rangeFmt), last.end.format(rangeFmt))
        }
    }.orEmpty()
    val chartA11y = contentDescription ?: stringResource(
        R.string.a11y_chart_selected,
        bucketRange,
        active?.let { valueFormatter(it.amountMinor) }.orEmpty()
    )
    fun selectAt(x: Float, width: Float) {
        if (points.isEmpty() || width <= 0f) return
        val svgX = x / width * 320f
        val next = points.indices.minByOrNull { kotlin.math.abs(points[it].x - svgX) } ?: return
        if (next != selectedIndex) {
            onSelect(next)
            haptics.perform(HapticSemantic.ScrubTick)
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Floating tooltip pill (mock: absolute top-0, clamped 12%..88%, obsidian background)
        if (active != null) {
            Box(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                Box(
                    modifier = Modifier
                        .centerAtFraction { (active.x / 320f).coerceIn(0.12f, 0.84f) }
                        .clip(CircleShape)
                        .background(Stitch.obsidian)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.insights_trend_tooltip,
                            active.key,
                            valueFormatter(active.amountMinor)
                        ),
                        style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
                        color = card,
                        maxLines = 1
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = hintText.ifBlank { stringResource(R.string.insights_trend_drag_hint) },
                style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                color = slate
            )
            Text(
                text = capLabel.ifBlank { stringResource(R.string.insights_cap_short) },
                style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                color = slate
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(points) {
                    detectTapGestures { offset -> selectAt(offset.x, size.width.toFloat()) }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> selectAt(offset.x, size.width.toFloat()) },
                        onHorizontalDrag = { change, _ -> selectAt(change.position.x, size.width.toFloat()) }
                    )
                }
                .semantics { this.contentDescription = chartA11y }
        ) {
            val w = size.width
            val h = size.height
            val sx = w / 320f
            val sy = h / 116f
            fun px(x: Float) = x * sx
            fun py(y: Float) = y * sy
            // Dashed $60 cap line & subtle baseline
            drawLine(
                color = ink.copy(alpha = 0.14f),
                start = Offset(px(8f), py(16f)),
                end = Offset(px(312f), py(16f)),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )
            drawLine(
                color = ink.copy(alpha = 0.06f),
                start = Offset(px(8f), py(104f)),
                end = Offset(px(312f), py(104f)),
                strokeWidth = 1.dp.toPx()
            )
            if (points.isEmpty()) return@Canvas
            val linePath = Path().apply {
                val first = points.first()
                moveTo(px(first.x), py(first.y))
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val cur = points[i]
                    val midX = (prev.x + cur.x) / 2f
                    cubicTo(px(midX), py(prev.y), px(midX), py(cur.y), px(cur.x), py(cur.y))
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                val last = points.last()
                lineTo(px(last.x), py(104f))
                lineTo(px(points.first().x), py(104f))
                close()
            }
            clipRect(right = w * reveal.value.coerceIn(0f, 1f)) {
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillColor.copy(alpha = 0.20f), fillColor.copy(alpha = 0f)),
                        startY = py(16f),
                        endY = py(104f)
                    )
                )
                drawPath(
                    path = linePath,
                    color = emerald,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            if (active != null) {
                drawLine(
                    color = emerald.copy(alpha = 0.35f),
                    start = Offset(px(active.x), py(active.y)),
                    end = Offset(px(active.x), py(104f)),
                    strokeWidth = 1.25.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)
                )
                drawCircle(
                    color = emerald.copy(alpha = 0.16f),
                    radius = 9.dp.toPx(),
                    center = Offset(px(active.x), py(active.y))
                )
            }
            val nodeRadius = if (points.size > 6) 2.8.dp.toPx() else 3.5.dp.toPx()
            points.forEachIndexed { index, point ->
                val isActive = index == selectedIndex
                val center = Offset(px(point.x), py(point.y))
                drawCircle(
                    color = if (isActive) emerald else card,
                    radius = if (isActive) 4.5.dp.toPx() else nodeRadius,
                    center = center
                )
                drawCircle(
                    color = if (isActive) card else slate,
                    radius = if (isActive) 4.5.dp.toPx() else nodeRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        // Interactive x-axis selector row (mock: grid of 4 / 6 / 12 pills)
        if (points.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { index, point ->
                    val isActive = index == selectedIndex
                    val selectionLabel = stringResource(
                        R.string.a11y_chart_selected,
                        point.full,
                        valueFormatter(point.amountMinor)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isActive) Stitch.canvas else Color.Transparent)
                            .clickable { onSelect(index); haptics.perform(HapticSemantic.ScrubTick) }
                            .clearAndSetSemantics {
                                this.contentDescription = selectionLabel
                                if (isActive) liveRegion = LiveRegionMode.Polite
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = point.short,
                            style = StitchType.sans(
                                12.sp,
                                if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = 16.sp
                            ),
                            color = if (isActive) ink else slate,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 8.5.sp,
                                maxFontSize = 12.sp,
                                stepSize = 0.5.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Category donut
// ---------------------------------------------------------------------------

data class DonutSlice(val label: String, val value: Long, val color: Color)

/**
 * Animated donut chart with a center slot for the headline figure. Tapping a slice selects it:
 * the tapped arc thickens, the rest dim, and the center swaps to that slice's label and share
 * until it is tapped again.
 */
@Composable
fun CategoryDonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 18.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentDescription: String? = null,
    center: @Composable BoxScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val haptics = RenewalTheme.haptics
    val reveal = rememberChartReveal()
    val positive = slices.filter { it.value > 0L }
    val total = positive.sumOf { it.value }.coerceAtLeast(1L)
    var selectedIndex by remember(slices) { mutableIntStateOf(-1) }
    val selected = positive.getOrNull(selectedIndex)
    val strokePxForHit = with(LocalDensity.current) { strokeWidth.toPx() }
    fun selectAt(offset: Offset, size: Size) {
        if (positive.isEmpty()) return
        val centerPoint = Offset(size.width / 2f, size.height / 2f)
        val dx = offset.x - centerPoint.x
        val dy = offset.y - centerPoint.y
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
        val radius = size.minDimension / 2f
        if (distance < radius - strokePxForHit || distance > radius + strokePxForHit) return
        var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
        if (angle < 0f) angle += 360f
        var cursor = 0f
        var hit = -1
        positive.forEachIndexed { index, slice ->
            val sweep = 360f * slice.value / total
            if (angle in cursor..(cursor + sweep)) hit = index
            cursor += sweep
        }
        val next = if (hit == selectedIndex) -1 else hit
        if (next != selectedIndex) {
            selectedIndex = next
            haptics.perform(HapticSemantic.Selection)
        }
    }
    Box(
        modifier = modifier
            .pointerInput(positive) {
                detectTapGestures { offset ->
                    selectAt(offset, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            if (positive.isEmpty()) return@Canvas
            val gap = if (positive.size > 1) 3.2f else 0f
            var startAngle = -90f
            positive.forEachIndexed { index, slice ->
                val fullSweep = 360f * slice.value / total
                val sweep = ((fullSweep - gap) * reveal.value).coerceAtLeast(0f)
                val isSelected = index == selectedIndex
                val dimmed = selectedIndex >= 0 && !isSelected
                if (sweep > 0f) {
                    drawArc(
                        color = if (dimmed) slice.color.copy(alpha = 0.32f) else slice.color,
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) strokePx * 1.24f else strokePx,
                            cap = StrokeCap.Butt
                        )
                    )
                }
                startAngle += fullSweep
            }
        }
        if (selected != null) {
            val shareText = stringResource(R.string.percent_value, (selected.value * 100 / total).toInt())
            val selectionLabel = stringResource(R.string.a11y_chart_selected, selected.label, shareText)
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .clearAndSetSemantics {
                        this.contentDescription = selectionLabel
                        liveRegion = LiveRegionMode.Polite
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = selected.label,
                    style = RenewalTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = shareText,
                    style = RenewalTheme.typography.titleMedium,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            center()
        }
    }
}

// ---------------------------------------------------------------------------
// Monthly bars
// ---------------------------------------------------------------------------

data class BarDatum(val label: String, val amountMinor: Long, val highlight: Boolean = false)

/** Animated vertical bar chart with rounded caps and a highlighted peak. */
@Composable
fun MonthlyBarsChart(
    bars: List<BarDatum>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    contentDescription: String? = null,
    accent: Color = Stitch.emerald,
    accentEnd: Color = Stitch.emerald,
    valueFormatter: (Long) -> String = { it.toString() },
    onBarSelected: ((Int) -> Unit)? = null,
    capMinor: Long = 0L,
    capLabel: String = ""
) {
    val colors = MaterialTheme.colorScheme
    val haptics = RenewalTheme.haptics
    val reveal = rememberChartReveal()
    val maxBarValue = bars.maxOfOrNull { it.amountMinor } ?: 0L
    val ceilingMinor = maxOf(maxBarValue, capMinor)
    val safeMax = if (ceilingMinor <= 0L) 1f else ceilingMinor.toFloat()
    val capFraction = if (capMinor > 0L && safeMax > 0f) (capMinor / safeMax).coerceIn(0.05f, 0.96f) else 0f
    var selectedIndex by remember(bars.size) { mutableIntStateOf(-1) }
    val plotHeight = (height - 26.dp).coerceAtLeast(64.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight)
        ) {
            if (capMinor > 0L && capLabel.isNotEmpty()) {
                val capTop = plotHeight * (1f - capFraction)
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = capTop)
                        .height(1.dp)
                ) {
                    drawLine(
                        color = colors.onSurface.copy(alpha = 0.16f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                }
                Text(
                    text = capLabel,
                    style = RenewalTheme.typography.labelSmall,
                    color = Stitch.slate,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (capTop - 16.dp).coerceAtLeast(0.dp))
                        .background(Stitch.card)
                        .padding(horizontal = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                bars.forEachIndexed { index, bar ->
                    val fraction = (bar.amountMinor / safeMax).coerceIn(0f, 1f)
                    val isSelected = if (selectedIndex >= 0) index == selectedIndex else bar.highlight
                    val valueText = valueFormatter(bar.amountMinor)
                    val selectionLabel = stringResource(R.string.a11y_chart_selected, bar.label, valueText)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = Layout.touchTarget)
                            .clickable(role = Role.Button) {
                                val next = index
                                haptics.perform(HapticSemantic.Selection)
                                selectedIndex = next
                                onBarSelected?.invoke(next)
                            }
                            .semantics { this.contentDescription = selectionLabel },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 36.dp)
                                .fillMaxWidth()
                                .fractionalHeight {
                                    if (bar.amountMinor <= 0L) 0f
                                    else (fraction * reveal.value).coerceAtLeast(0.04f)
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else Stitch.track)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            bars.forEachIndexed { index, bar ->
                val isSelected = if (selectedIndex >= 0) index == selectedIndex else bar.highlight
                Text(
                    text = bar.label,
                    style = RenewalTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) Stitch.ink else Stitch.slate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Budget gauge
// ---------------------------------------------------------------------------

/** Open-ring gauge (270°) with animated progress and center content. */
@Composable
fun BudgetGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 16.dp,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    progressColorEnd: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reveal = rememberChartReveal()
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val sweep = 270f * clamped * reveal.value
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(progressColor, progressColorEnd),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f)
                    ),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

// ---------------------------------------------------------------------------
// Price sparkline
// ---------------------------------------------------------------------------

/** Compact price history sparkline with gradient fill and end-point dot. */
@Composable
fun PriceSparkline(
    points: List<Long>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String? = null
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val reveal = rememberChartReveal()
    Canvas(
        modifier = modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        if (points.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()
        val minV = points.minOrNull() ?: 0L
        val maxV = points.maxOrNull() ?: 0L
        val range = (maxV - minV).toFloat()
        fun pointAt(index: Int): Offset {
            val x = if (points.size == 1) w / 2f else pad + (w - pad * 2f) * index / (points.size - 1).toFloat()
            val fraction = if (range <= 0f) 0.5f else (points[index] - minV) / range
            val y = pad + (h - pad * 2f) * (1f - fraction)
            return Offset(x, y)
        }
        if (points.size == 1) {
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pointAt(0))
            return@Canvas
        }
        val line = Path().apply {
            val first = pointAt(0)
            moveTo(first.x, first.y)
            for (i in 1 until points.size) {
                val prev = pointAt(i - 1)
                val cur = pointAt(i)
                val midX = (prev.x + cur.x) / 2f
                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
        }
        val area = Path().apply {
            addPath(line)
            val last = pointAt(points.lastIndex)
            lineTo(last.x, h)
            lineTo(0f, h)
            close()
        }
        clipRect(right = w * reveal.value.coerceIn(0f, 1f)) {
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val last = pointAt(points.lastIndex)
            drawCircle(color = surfaceColor, radius = 4.5.dp.toPx(), center = last)
            drawCircle(color = lineColor, radius = 2.8.dp.toPx(), center = last)
        }
    }
}

// ---------------------------------------------------------------------------
// Horizontal category row
// ---------------------------------------------------------------------------

/** Animated horizontal progress row used in category spend breakdowns. */
@Composable
private fun rememberSpendBarFraction(
    fraction: Float,
    reveal: State<Float>,
    reduced: Boolean
): State<Float> {
    val target = fraction.coerceIn(0f, 1f)
    val progress = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(reduced, target, reveal) {
        if (reduced) {
            progress.snapTo(target)
            return@LaunchedEffect
        }
        snapshotFlow { target * reveal.value }.collectLatest { value ->
            progress.animateTo(value, Motion.standard())
        }
    }
    return progress.asState()
}

@Composable
fun CategorySpendRow(
    label: String,
    amountText: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    val colors = MaterialTheme.colorScheme
    val reveal = rememberChartReveal()
    val reduced = LocalReducedMotion.current
    val animatedFraction = rememberSpendBarFraction(fraction, reveal, reduced)
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = RenewalTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (!supporting.isNullOrEmpty()) {
                Text(
                    text = supporting,
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.xs)
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = amountText,
                style = RenewalTheme.typography.money,
                color = colors.onSurface,
                textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.xs)
                .clip(RenewalTheme.shapes.pillShape)
                .background(colors.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fractionalWidth {
                        if (reduced) fraction.coerceIn(0f, 1f) else animatedFraction.value
                    }
                    .clip(RenewalTheme.shapes.pillShape)
                    .background(color)
            )
        }
    }
}
