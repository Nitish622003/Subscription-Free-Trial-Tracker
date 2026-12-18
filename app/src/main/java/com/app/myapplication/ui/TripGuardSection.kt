package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.AppSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TrialGuardSection(vm: AppViewModel, onOpenItem: (Long) -> Unit, withinDays: Int = 7) {
    val items by vm.items.collectAsState()
    val warnings = TrialGuard.trialsEndingSoon(items, withinDays)
    val exposure = TrialGuard.exposureByCurrency(warnings)
    val haptics = LocalHapticFeedback.current

    Column(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.trial_guard_title))
        Spacer(Modifier.height(10.dp))
        if (warnings.isEmpty()) {
            Card(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.card),
                shape = AppCardShapes.card,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    stringResource(R.string.trial_guard_empty, withinDays),
                    Modifier.padding(AppSpacing.lg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }
        Card(
            Modifier.fillMaxWidth().clayHero(),
            shape = AppCardShapes.hero,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
        ) {
            Column(Modifier.padding(16.dp)) {
                val exposureText = compactCurrencyTotals(exposure)
                if (exposureText.isNotBlank()) {
                    Text(
                        stringResource(R.string.trial_guard_total, exposureText),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(10.dp))
                }
                warnings.forEach { warning ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                warning.item.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                stringResource(
                                    R.string.trial_guard_body,
                                    if (warning.convertsToMinor > 0L) {
                                        MoneyUtils.format(warning.convertsToMinor, warning.item.currencyCode)
                                    } else {
                                        stringResource(R.string.free_label)
                                    },
                                    localizedDaysLabel(warning.daysLeft.toInt())
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenItem(warning.item.id)
                            }
                        ) {
                            Text(stringResource(R.string.open_label), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun PriceRisesSection(vm: AppViewModel, onOpenItem: (Long) -> Unit) {
    val items by vm.items.collectAsState()
    val summaries by produceState(initialValue = emptyList<PriceChange.Summary>(), items) {
        value = withContext(Dispatchers.IO) {
            items.mapNotNull { item -> runCatching { vm.loadPriceSummary(item.id) }.getOrNull() }
        }
    }
    val rises = TrialGuard.priceRises(items, summaries)
    val haptics = LocalHapticFeedback.current

    Column(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.price_rises_title))
        Spacer(Modifier.height(10.dp))
        Card(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.card),
            shape = AppCardShapes.card,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                if (rises.isEmpty()) {
                    Text(
                        stringResource(R.string.price_rises_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val totalText = compactCurrencyTotals(TrialGuard.totalRiseByCurrency(rises))
                    if (totalText.isNotBlank()) {
                        Text(
                            stringResource(R.string.price_rises_total, totalText),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    rises.forEach { rise ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    rise.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Text(
                                    stringResource(
                                        R.string.price_rises_row,
                                        MoneyUtils.format(rise.deltaMinor, rise.currencyCode),
                                        rise.percent?.let { String.format(java.util.Locale.US, "%.0f%%", it) } ?: ""
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenItem(rise.itemId)
                                }
                            ) {
                                Text(stringResource(R.string.open_label), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun localizedCancelReasonLabel(reasonKey: String): String = stringResource(
    when (reasonKey) {
        com.app.myapplication.domain.CancellationSavings.REASON_TOO_EXPENSIVE -> R.string.cancel_reason_too_expensive
        com.app.myapplication.domain.CancellationSavings.REASON_NOT_USED -> R.string.cancel_reason_not_used
        com.app.myapplication.domain.CancellationSavings.REASON_TRIAL_ENDED -> R.string.cancel_reason_trial_ended
        com.app.myapplication.domain.CancellationSavings.REASON_SWITCHED -> R.string.cancel_reason_switched
        else -> R.string.cancel_reason_other
    }
)

@Composable
fun CancellationSavingsSection(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    val summary = com.app.myapplication.domain.CancellationSavings.summarize(items)

    Column(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.cancelled_savings_title))
        Spacer(Modifier.height(10.dp))
        Card(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.card),
            shape = AppCardShapes.card,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                if (summary.cancelledCount == 0) {
                    Text(
                        stringResource(R.string.cancelled_savings_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val annualText = compactCurrencyTotals(summary.annualizedSavedByCurrency)
                    if (annualText.isNotBlank()) {
                        Text(
                            stringResource(R.string.cancelled_savings_annual, annualText),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        androidx.compose.ui.res.pluralStringResource(R.plurals.cancelled_count, summary.cancelledCount, summary.cancelledCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val sinceText = compactCurrencyTotals(summary.savedSinceCancelByCurrency)
                    if (sinceText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.cancelled_savings_since, sinceText),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (summary.byReason.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        summary.byReason.entries.sortedByDescending { it.value }.forEach { (key, count) ->
                            Text(
                                "${localizedCancelReasonLabel(key)} · $count",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
