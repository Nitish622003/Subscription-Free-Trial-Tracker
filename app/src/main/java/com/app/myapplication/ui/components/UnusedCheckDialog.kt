package com.app.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Interactive Unused Subscriptions modal matching `html/UnusedCheckCard.html`.
 * Allows toggling individual idle subscriptions between Cancel and Keep while
 * previewing cumulative 3M / 6M / 1Y savings before committing bulk cancellation.
 */
@Composable
fun UnusedCheckDialog(
    idleItems: List<RenewalItem>,
    idleDaysThreshold: Int,
    totalMonthlyMinor: Long,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSnooze30d: () -> Unit,
    onCancelSelected: (List<RenewalItem>) -> Unit
) {
    if (idleItems.isEmpty()) return
    val haptics = RenewalTheme.haptics
    val shapes = RenewalTheme.shapes
    val today = remember { LocalDate.now() }
    val nowMs = remember { System.currentTimeMillis() }
    var selectedCancelIds by remember(idleItems) {
        mutableStateOf(idleItems.map { it.id }.toSet())
    }
    var monthsCount by remember { mutableIntStateOf(12) }
    var focusedMonth by remember(monthsCount) { mutableIntStateOf(monthsCount) }

    val selectedItems = idleItems.filter { it.id in selectedCancelIds }
    val savedMonthlyMinor = selectedItems.sumOf { SpendCalculator.monthlyEquivalent(it) }
    val baselineMonthly = totalMonthlyMinor.coerceAtLeast(
        idleItems.sumOf { SpendCalculator.monthlyEquivalent(it) }
    )
    val afterMonthlyMinor = (baselineMonthly - savedMonthlyMinor).coerceAtLeast(0L)
    val yearlySavedMinor = savedMonthlyMinor * 12L
    val cutPercent = if (baselineMonthly > 0L) {
        ((savedMonthlyMinor * 100f) / baselineMonthly).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    StitchDialog(onDismiss = onDismiss, maxWidth = 388.dp) {
        // Header row: title + idle pill + savings pill + close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.unused_section_title),
                        style = StitchType.display(16.5.sp, FontWeight.SemiBold, lineHeight = 21.sp, tracking = (-0.2).sp),
                        color = Stitch.ink,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    AmberPill(text = stringResource(R.string.unused_idle_count, idleItems.size))
                }
                Text(
                    text = stringResource(R.string.unused_subtitle, idleDaysThreshold),
                    style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp),
                    color = Stitch.slate
                )
            }
            if (cutPercent > 0) {
                EmeraldPill(text = "-$cutPercent%")
            }
            CircleIconButton(
                icon = Ms.Close,
                contentDescription = stringResource(R.string.cancel_label),
                onClick = onDismiss,
                size = 32.dp,
                iconSize = 18.dp,
                container = Stitch.canvas,
                bordered = false
            )
        }

        // Obsidian impact strip
        MetalPassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.unused_monthly_bill),
                        style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                        color = Stitch.white.copy(alpha = 0.68f)
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = MoneyUtils.format(baselineMonthly, currencyCode),
                            style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 16.sp, tabular = true).copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = Stitch.white.copy(alpha = 0.45f)
                        )
                        Text(
                            text = "→",
                            style = StitchType.sans(12.sp, FontWeight.Normal),
                            color = Stitch.white.copy(alpha = 0.55f)
                        )
                        Text(
                            text = MoneyUtils.format(afterMonthlyMinor, currencyCode),
                            style = StitchType.display(22.sp, FontWeight.Bold, lineHeight = 26.sp, tabular = true),
                            color = Stitch.white,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 22.sp, stepSize = 0.5.sp)
                        )
                        Text(
                            text = stringResource(R.string.stats_per_month_short),
                            style = StitchType.sans(11.5.sp, FontWeight.Normal, lineHeight = 15.sp),
                            color = Stitch.white.copy(alpha = 0.68f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.unused_you_save),
                        style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                        color = Stitch.white.copy(alpha = 0.68f)
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "+${MoneyUtils.format(yearlySavedMinor, currencyCode)}",
                            style = StitchType.display(16.5.sp, FontWeight.SemiBold, lineHeight = 20.sp, tabular = true),
                            color = Stitch.white,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.unused_per_year),
                            style = StitchType.sans(11.sp, FontWeight.Medium),
                            color = Stitch.white.copy(alpha = 0.68f)
                        )
                    }
                }
            }
        }

        // Selectable idle subscriptions (up to 4 visible directly without cramping)
        val shown = idleItems.take(4)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            shown.forEachIndexed { index, item ->
                val isCancel = item.id in selectedCancelIds
                val monthly = SpendCalculator.monthlyEquivalent(item)
                val idleFor = ((nowMs - item.updatedAtEpochMs).coerceAtLeast(0L) / 86_400_000L).toInt()
                val renewsIn = DateUtils.daysUntil(item.nextRenewalDate, today).toInt()
                val metaText = if (renewsIn < 0) {
                    stringResource(R.string.unused_renews_overdue, idleFor)
                } else {
                    stringResource(R.string.unused_renews_in_days, idleFor, renewsIn)
                }
                val rowShape = shapes.rowShape(index, shown.size)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(Stitch.canvas)
                        .clickable(role = Role.Switch) {
                            haptics.perform(HapticSemantic.Selection)
                            selectedCancelIds = if (isCancel) selectedCancelIds - item.id else selectedCancelIds + item.id
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceMonogram(name = item.name, size = 36.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = StitchType.display(14.sp, FontWeight.SemiBold, lineHeight = 18.sp),
                                color = Stitch.ink,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1
                            )
                            Text(
                                text = "${MoneyUtils.format(monthly, currencyCode)}${stringResource(R.string.stats_per_month_short)}",
                                style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp, tabular = true),
                                color = Stitch.slate
                            )
                        }
                        Text(
                            text = metaText,
                            style = StitchType.sans(11.5.sp, FontWeight.Normal, lineHeight = 15.sp, tabular = true),
                            color = Stitch.slate,
                            maxLines = 2
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isCancel) Stitch.crimsonPill else Stitch.card)
                            .then(
                                if (isCancel) Modifier else Modifier.border(1.dp, Stitch.hairline, CircleShape)
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(if (isCancel) R.string.unused_cancel_action else R.string.unused_keep_action),
                            style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 15.sp),
                            color = if (isCancel) Stitch.crimsonInk else Stitch.slate,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Cumulative 3M / 6M / 1Y savings comparison box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Stitch.canvas)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val horizons = listOf(
                        3 to stringResource(R.string.unused_horizon_3m),
                        6 to stringResource(R.string.unused_horizon_6m),
                        12 to stringResource(R.string.unused_horizon_1y)
                    )
                    horizons.forEach { (months, label) ->
                        val active = monthsCount == months
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Stitch.obsidian else Stitch.card)
                                .then(if (active) Modifier else Modifier.border(1.dp, Stitch.hairline, CircleShape))
                                .clickable(role = Role.Tab) {
                                    haptics.perform(HapticSemantic.Selection)
                                    monthsCount = months
                                    focusedMonth = months
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
                                color = if (active) Stitch.onObsidian else Stitch.slate
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Stitch.track)
                                .border(1.dp, Stitch.slate.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = stringResource(R.string.unused_keep_action),
                            style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                            color = Stitch.slate
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Stitch.emerald)
                        )
                        Text(
                            text = stringResource(R.string.unused_cancel_action),
                            style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
                            color = Stitch.emeraldInk
                        )
                    }
                }
            }

            val m = focusedMonth.coerceIn(1, monthsCount)
            val keepCum = baselineMonthly * m
            val cancelCum = afterMonthlyMinor * m
            val deltaCum = (keepCum - cancelCum).coerceAtLeast(0L)

            @OptIn(ExperimentalLayoutApi::class)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Stitch.card)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.unused_month_label, m),
                        style = StitchType.display(12.sp, FontWeight.SemiBold, lineHeight = 15.sp),
                        color = Stitch.ink,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.unused_keep_amount, MoneyUtils.format(keepCum, currencyCode)),
                        style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp, tabular = true),
                        color = Stitch.slate,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.unused_cancel_amount, MoneyUtils.format(cancelCum, currencyCode)),
                        style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp, tabular = true),
                        color = Stitch.emeraldInk,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(6.dp))
                EmeraldPill(text = "+${MoneyUtils.format(deltaCum, currencyCode)}")
            }

            // Interactive comparative bars
            val maxCum = (baselineMonthly * monthsCount).coerceAtLeast(1L).toFloat()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 1..monthsCount) {
                    val keepFrac = ((baselineMonthly * col) / maxCum).coerceIn(0.08f, 1f)
                    val cancelFrac = ((afterMonthlyMinor * col) / maxCum).coerceIn(0f, 1f)
                    val active = col == m
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(role = Role.Button) {
                                haptics.perform(HapticSemantic.Selection)
                                focusedMonth = col
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Row(
                                modifier = Modifier.fillMaxHeight(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (monthsCount <= 6) 10.dp else 5.dp)
                                        .fillMaxHeight(keepFrac)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(if (active) Stitch.slate.copy(alpha = 0.22f) else Stitch.track)
                                        .border(
                                            1.dp,
                                            Stitch.slate.copy(alpha = if (active) 0.55f else 0.30f),
                                            RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .width(if (monthsCount <= 6) 10.dp else 5.dp)
                                        .fillMaxHeight(cancelFrac.coerceAtLeast(0.05f))
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(if (active) Stitch.emeraldInk else Stitch.emerald)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "M$col",
                            style = StitchType.sans(9.sp, if (active) FontWeight.Bold else FontWeight.Medium, lineHeight = 11.sp, tabular = true),
                            color = if (active) Stitch.ink else Stitch.slate,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Bottom actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StitchButton(
                label = stringResource(R.string.unused_snooze_30d),
                onClick = onSnooze30d,
                kind = StitchButtonKind.CANVAS,
                modifier = Modifier.weight(1f),
                height = 46.dp
            )
            Box(
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 46.dp)
                    .clip(CircleShape)
                    .background(if (selectedItems.isNotEmpty()) Stitch.crimsonSolid else Stitch.track)
                    .then(
                        if (selectedItems.isNotEmpty()) {
                            Modifier.clickable(role = Role.Button) { onCancelSelected(selectedItems) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.unused_cancel_selected, selectedItems.size),
                    style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                    color = if (selectedItems.isNotEmpty()) Stitch.onCrimsonSolid else Stitch.slate,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.5.sp, maxFontSize = 13.sp, stepSize = 0.5.sp)
                )
            }
        }
    }
}
