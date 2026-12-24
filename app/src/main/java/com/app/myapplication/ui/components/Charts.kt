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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.LocalReducedMotion
import com.app.myapplication.ui.theme.Motion
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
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
// Forecast area chart
// ---------------------------------------------------------------------------

/** Smooth area + line forecast chart with gradient fill, reveal animation and tap/drag inspection. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastChart(
    buckets: List<ForecastBucket>,
    modifier: Modifier = Modifier,
    height: Dp = 148.dp,
    contentDescription: String? = null,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueFormatter: (Long) -> String = { it.toString() },
    series: List<ForecastSeries> = emptyList(),
    markerBackground: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    val colors = MaterialTheme.colorScheme
    val haptics = RenewalTheme.haptics
    val reveal = rememberChartReveal()
    val gridColor = colors.outlineVariant.copy(alpha = 0.55f)
    val maxValue = buckets.maxOfOrNull { it.amountMinor } ?: 0L
    val safeMax = if (maxValue <= 0L) 1f else maxValue.toFloat()
    val dateFmt = rememberDateFormatter("d MMM")
    var selectedIndex by remember(buckets) { mutableIntStateOf(-1) }
    val activeIndex = selectedIndex.takeIf { it in buckets.indices }
    fun selectAt(x: Float, width: Float) {
        if (buckets.isEmpty() || width <= 0f) return
        val next = ((x / width) * (buckets.size - 1)).roundToInt().coerceIn(0, buckets.lastIndex)
        if (next != selectedIndex) {
            selectedIndex = next
            haptics.perform(HapticSemantic.ScrubTick)
        }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(buckets) {
                    detectTapGestures { offset -> selectAt(offset.x, size.width.toFloat()) }
                }
                .pointerInput(buckets) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> selectAt(offset.x, size.width.toFloat()) },
                        onHorizontalDrag = { change, _ -> selectAt(change.position.x, size.width.toFloat()) }
                    )
                }
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
        ) {
            val w = size.width
            val h = size.height
            val bottomPad = 6.dp.toPx()
            val topPad = 8.dp.toPx()
            val graphH = (h - bottomPad - topPad).coerceAtLeast(1f)
            val n = buckets.size
            // Horizontal guide lines
            for (i in 0..2) {
                val y = topPad + graphH * i / 2f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (n == 0) return@Canvas

            fun pointAtValue(index: Int, amountMinor: Long): Offset {
                val x = if (n == 1) w / 2f else w * index / (n - 1).toFloat()
                val fraction = (amountMinor / safeMax).coerceIn(0f, 1f)
                val y = topPad + graphH * (1f - fraction)
                return Offset(x, y)
            }

            fun pointAt(index: Int): Offset = pointAtValue(index, buckets[index].amountMinor)

            if (n == 1) {
                val p = pointAt(0)
                drawCircle(color = lineColor, radius = 5.dp.toPx(), center = p)
                series.forEach { s ->
                    val value = s.values.getOrNull(0) ?: 0L
                    if (value > 0L) drawCircle(color = s.color, radius = 3.5.dp.toPx(), center = pointAtValue(0, value))
                }
                return@Canvas
            }

            val linePath = Path().apply {
                val first = pointAt(0)
                moveTo(first.x, first.y)
                for (i in 1 until n) {
                    val prev = pointAt(i - 1)
                    val cur = pointAt(i)
                    val midX = (prev.x + cur.x) / 2f
                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                val last = pointAt(n - 1)
                lineTo(last.x, h)
                lineTo(0f, h)
                close()
            }
            clipRect(right = w * reveal.value.coerceIn(0f, 1f)) {
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillColor.copy(alpha = 0.38f), fillColor.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = h
                    )
                )
                if (series.isEmpty()) {
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    // One colored line per subscription type, sharing the total's scale.
                    series.forEach { s ->
                        if (s.values.size != n || s.values.all { it <= 0L }) return@forEach
                        val path = Path().apply {
                            val first = pointAtValue(0, s.values[0])
                            moveTo(first.x, first.y)
                            for (i in 1 until n) {
                                val prev = pointAtValue(i - 1, s.values[i - 1])
                                val cur = pointAtValue(i, s.values[i])
                                val midX = (prev.x + cur.x) / 2f
                                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = s.color,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
                // Emphasize the peak bucket
                val peakIndex = buckets.indices.maxByOrNull { buckets[it].amountMinor } ?: 0
                if (buckets[peakIndex].amountMinor > 0L) {
                    val peak = pointAt(peakIndex)
                    drawCircle(color = markerBackground, radius = 5.5.dp.toPx(), center = peak)
                    drawCircle(color = lineColor, radius = 3.6.dp.toPx(), center = peak)
                }
            }
            if (activeIndex != null) {
                val point = pointAt(activeIndex)
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(point.x, topPad),
                    end = Offset(point.x, h - bottomPad),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
                drawCircle(color = markerBackground, radius = 6.5.dp.toPx(), center = point)
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = point)
            }
        }
        if (buckets.isNotEmpty()) {
            val active = activeIndex?.let { buckets[it] }
            if (active != null) {
                val rangeText = stringResource(
                    R.string.forecast_range_pair,
                    active.start.format(dateFmt),
                    active.end.format(dateFmt)
                )
                val valueText = valueFormatter(active.amountMinor)
                val selectionLabel = stringResource(R.string.a11y_chart_selected, rangeText, valueText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xs)
                        .clearAndSetSemantics {
                            this.contentDescription = selectionLabel
                            liveRegion = LiveRegionMode.Polite
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rangeText,
                        style = RenewalTheme.typography.labelMedium,
                        color = labelColor,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = valueText,
                        style = RenewalTheme.typography.money,
                        color = labelColor,
                        textAlign = TextAlign.End
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xxs)
                ) {
                    val mid = buckets[buckets.size / 2]
                    Text(
                        text = buckets.first().start.format(dateFmt),
                        style = RenewalTheme.typography.labelSmall,
                        color = labelColor,
                        modifier = Modifier.weight(1f)
                    )
                    if (buckets.size > 2) {
                        Text(
                            text = mid.start.format(dateFmt),
                            style = RenewalTheme.typography.labelSmall,
                            color = labelColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = buckets.last().end.format(dateFmt),
                        style = RenewalTheme.typography.labelSmall,
                        color = labelColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (series.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                series.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(Spacing.xs)
                                .clip(CircleShape)
                                .background(s.color)
                        )
                        Spacer(Modifier.width(Spacing.xxs))
                        Text(
                            text = s.label,
                            style = RenewalTheme.typography.labelSmall,
                            color = labelColor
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
                            width = if (isSelected) strokePx * 1.28f else strokePx,
                            cap = StrokeCap.Round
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
    accent: Color = MaterialTheme.colorScheme.primary,
    accentEnd: Color = MaterialTheme.colorScheme.secondary,
    valueFormatter: (Long) -> String = { it.toString() },
    onBarSelected: ((Int) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val haptics = RenewalTheme.haptics
    val reveal = rememberChartReveal()
    val maxValue = bars.maxOfOrNull { it.amountMinor } ?: 0L
    val safeMax = if (maxValue <= 0L) 1f else maxValue.toFloat()
    var selectedIndex by remember(bars.size) { mutableIntStateOf(-1) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        bars.forEachIndexed { index, bar ->
            val fraction = (bar.amountMinor / safeMax).coerceIn(0f, 1f)
            val isSelected = index == selectedIndex
            val valueText = valueFormatter(bar.amountMinor)
            val selectionLabel = stringResource(R.string.a11y_chart_selected, bar.label, valueText)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Layout.touchTarget)
                    .clickable(role = Role.Button) {
                        // Host-driven charts keep one bar selected while the host reacts;
                        // standalone charts toggle off on a second tap.
                        val next = if (isSelected && onBarSelected == null) -1 else index
                        haptics.perform(HapticSemantic.Selection)
                        selectedIndex = next
                        onBarSelected?.invoke(next)
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.66f)
                            .fractionalHeight {
                                if (bar.amountMinor <= 0L) 0f
                                else (fraction * reveal.value).coerceAtLeast(0.03f)
                            }
                            .clip(RenewalTheme.shapes.shape)
                            .background(
                                if (bar.highlight || isSelected) {
                                    Brush.verticalGradient(listOf(accent, accentEnd))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            accent.copy(alpha = 0.55f),
                                            accent.copy(alpha = 0.28f)
                                        )
                                    )
                                }
                            )
                    )
                }
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = if (isSelected) valueText else bar.label,
                    style = RenewalTheme.typography.labelSmall,
                    color = if (bar.highlight || isSelected) colors.onSurface else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSelected) {
                                Modifier.clearAndSetSemantics {
                                    this.contentDescription = selectionLabel
                                    liveRegion = LiveRegionMode.Polite
                                }
                            } else {
                                Modifier
                            }
                        )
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
