@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.EmeraldPill
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBody
import com.app.myapplication.ui.components.StitchEmptyCard
import com.app.myapplication.ui.components.StitchHeader
import com.app.myapplication.ui.components.StitchMoney
import com.app.myapplication.ui.components.StitchTitle
import com.app.myapplication.ui.components.TrackPill
import com.app.myapplication.ui.components.formatDate
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType

/**
 * Stitch "Cancelled" archive: metal-pass savings hero plus the grouped
 * cancelled-history list with per-item reason and monthly savings.
 */
@Composable
fun CancelledScreen(
    vm: AppViewModel,
    onBack: () -> Unit
) {
    val itemsState by vm.repo.items.collectAsStateWithLifecycle<List<RenewalItem>?>(initialValue = null)
    val items = itemsState.orEmpty()
    val currencyCode by vm.settings.currencyCode.collectAsStateWithLifecycle(
        initialValue = MoneyUtils.defaultCurrencyCode()
    )

    val cancelled = rememberCancelled(items)
    val currency = currencyCode
    val monthlySavedMinor = cancelled
        .filter { it.currencyCode == currency || cancelled.none { c -> c.currencyCode == currency } }
        .sumOf { SpendCalculator.monthlyEquivalent(it.copy(isActive = true)) }
    val annualSavedMinor = CancellationSavings.summarize(items).annualizedSavedByCurrency[currency]
        ?: (monthlySavedMinor * 12L)
    val savedPillText = if (monthlySavedMinor > 0L) {
        stringResource(R.string.cancelled_saved_pill_amount, MoneyUtils.format(monthlySavedMinor, currency))
    } else {
        stringResource(R.string.cancelled_saved_pill)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 412.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                StitchHeader(
                    title = stringResource(R.string.cancelled_title),
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.back_label),
                    trailing = {
                        TrackPill(text = cancelled.size.toString())
                        EmeraldPill(
                            text = savedPillText,
                            icon = Ms.Savings
                        )
                    }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MetalPassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StitchBody(
                                text = stringResource(R.string.cancelled_total_saved_title),
                                size = 12.sp,
                                color = Stitch.card.copy(alpha = 0.70f),
                                weight = FontWeight.Medium
                            )
                            StitchBody(
                                text = stringResource(R.string.cancelled_plans_count, cancelled.size),
                                size = 12.sp,
                                color = Stitch.emeraldPill,
                                weight = FontWeight.SemiBold,
                                tabular = true
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StitchMoney(
                                text = MoneyUtils.format(monthlySavedMinor, currency),
                                size = 36.sp,
                                color = Stitch.card,
                                weight = FontWeight.ExtraBold
                            )
                            StitchBody(
                                text = stringResource(R.string.cancelled_monthly_suffix),
                                size = 14.sp,
                                color = Stitch.card.copy(alpha = 0.70f),
                                weight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Stitch.card.copy(alpha = 0.10f))
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StitchBody(
                                text = stringResource(R.string.cancelled_annualized),
                                size = 13.sp,
                                color = Stitch.card.copy(alpha = 0.75f)
                            )
                            Text(
                                text = stringResource(
                                    R.string.cancelled_annualized_value,
                                    MoneyUtils.format(annualSavedMinor, currency)
                                ),
                                style = StitchType.sans(13.sp, FontWeight.Bold, lineHeight = 18.sp, tabular = true),
                                color = Stitch.emeraldPill
                            )
                        }
                    }

                    if (cancelled.isEmpty()) {
                        StitchEmptyCard(
                            title = stringResource(R.string.cancelled_empty_title),
                            body = stringResource(R.string.cancelled_empty_body),
                            icon = Ms.Savings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.cancelled_history_title),
                                style = StitchType.display(13.sp, FontWeight.Bold, lineHeight = 17.sp),
                                color = Stitch.ink
                            )
                            StitchBody(
                                text = stringResource(R.string.cancelled_history_subtitle),
                                size = 12.sp
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            cancelled.forEachIndexed { index, item ->
                                CancelledHistoryRow(
                                    item = item,
                                    shape = RenewalTheme.shapes.rowShape(index, cancelled.size)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberCancelled(items: List<RenewalItem>): List<RenewalItem> =
    androidx.compose.runtime.remember(items) {
        items.filter { it.isCancelled }
            .sortedWith(
                compareByDescending<RenewalItem> { it.cancelledAtEpochDay ?: 0L }
                    .thenByDescending { it.updatedAtEpochMs }
            )
    }

@Composable
private fun CancelledHistoryRow(
    item: RenewalItem,
    shape: androidx.compose.ui.graphics.Shape
) {
    val cancelledDate = item.cancelledAtEpochDay?.let { formatDate(it) }
        ?: formatDate(item.updatedAtEpochMs / 86_400_000L)
    val reasonKey = item.cancelReason
    val reasonLabel = if (reasonKey != null) cancelledReasonLabel(reasonKey) else null
    val subtitle = if (reasonLabel != null) {
        stringResource(R.string.cancelled_on_reason, cancelledDate, reasonLabel)
    } else {
        stringResource(R.string.cancelled_on_date, cancelledDate)
    }
    val savedMinor = SpendCalculator.monthlyEquivalent(item.copy(isActive = true))
    val monthlyEquivalent = item.currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(Stitch.card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ServiceMonogram(name = item.name, size = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = StitchType.display(15.sp, FontWeight.Bold, lineHeight = 20.sp, tracking = (-0.1).sp),
                color = Stitch.ink,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            StitchBody(
                text = subtitle,
                size = 12.sp,
                tabular = true,
                maxLines = 1
            )
        }
        if (savedMinor > 0L) {
            Text(
                text = stringResource(
                    R.string.cancelled_saved_per_month,
                    MoneyUtils.format(savedMinor, monthlyEquivalent)
                ),
                style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp, tabular = true),
                color = Stitch.emeraldInk
            )
        }
    }
}

@Composable
private fun cancelledReasonLabel(key: String): String = stringResource(
    when (key) {
        CancellationSavings.REASON_TOO_EXPENSIVE -> R.string.cancel_reason_too_expensive
        CancellationSavings.REASON_NOT_USED -> R.string.cancel_reason_not_used
        CancellationSavings.REASON_TRIAL_ENDED -> R.string.cancel_reason_trial_ended
        CancellationSavings.REASON_SWITCHED -> R.string.cancel_reason_switched
        else -> R.string.cancel_reason_other
    }
)
