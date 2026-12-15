package com.app.myapplication.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.MoneyUtils

/** Donut of yearly spend by category + legend. Pure Compose Canvas, no chart library. */
@Composable
fun AnnualChart(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    val currency = AnnualReport.primaryCurrency(items) ?: return
    val report = AnnualReport.build(items, currency)
    if (report.slices.isEmpty() || report.yearlyTotalMinor == 0L) return

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.outline
    )

    val chartDescription = stringResource(R.string.a11y_chart_summary, MoneyUtils.format(report.yearlyTotalMinor, currency))
    val chartProgress by animateFloatAsState(targetValue = 1f, animationSpec = tween(durationMillis = 750), label = "annualChart")

    Column(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.stats_yearly_by_category))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Canvas(Modifier.size(118.dp).semantics { contentDescription = chartDescription }) {
                var start = -90f
                val total = report.yearlyTotalMinor.toFloat()
                val strokeWidth = 26.dp.toPx()
                report.slices.forEachIndexed { idx, slice ->
                    val sweep = (slice.yearlyMinor.toFloat() / total) * 360f * chartProgress
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = start,
                        sweepAngle = sweep.coerceAtMost(358f),
                        useCenter = false,
                        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        style = Stroke(width = strokeWidth)
                    )
                    start += sweep
                }
            }
            Spacer(Modifier.size(16.dp))
            Column(Modifier.weight(1f).padding(end = 4.dp)) {
                report.slices.forEachIndexed { idx, slice ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Canvas(Modifier.size(10.dp)) {
                            drawCircle(color = palette[idx % palette.size])
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(
                            slice.category.localizedLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Text(
                            MoneyUtils.format(slice.yearlyMinor, currency),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.stats_per_year, MoneyUtils.format(report.yearlyTotalMinor, currency)) +
                (report.topItemName?.let { " · " + stringResource(R.string.stats_biggest, it) } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
