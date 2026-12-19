package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.AppSpacing
import com.app.myapplication.ui.theme.HeroMoneyTextStyle
import java.time.format.DateTimeFormatter

private val forecastWindows = listOf(30 to R.string.forecast_next_30, 90 to R.string.forecast_next_90, 180 to R.string.forecast_next_180, 365 to R.string.forecast_next_365)

@Composable
fun InsightsScreen(vm: AppViewModel, onBack: () -> Unit, onOpenItem: (Long) -> Unit = {}) {
    val items by vm.items.collectAsState()
    var days by rememberSaveable { mutableStateOf(90) }
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
            Text(stringResource(R.string.insights_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.insights_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.forecast_title), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            forecastWindows.forEach { (value, labelRes) ->
                FilterChip(
                    selected = days == value,
                    onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); days = value },
                    label = { Text(stringResource(labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        val forecast = BudgetGuardrail.forecast(items, days = days)
        if (forecast == null || forecast.eventCount == 0) {
            Surface(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card),
                shape = AppCardShapes.card,
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(stringResource(R.string.forecast_empty_window), Modifier.padding(AppSpacing.lg), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Surface(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), AppCardShapes.hero),
                shape = AppCardShapes.hero,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = AppSpacing.lg)) {
                    Box(Modifier.size(width = 34.dp, height = 4.dp).clip(AppCardShapes.pill).background(MaterialTheme.colorScheme.primary))
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.forecast_due, MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)), style = HeroMoneyTextStyle.copy(fontSize = 32.sp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(localizedChargesLabel(forecast.eventCount), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f))
                    if (forecast.firstName != null && forecast.firstDate != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.forecast_first_charge, forecast.firstName, forecast.firstDate.format(DateFmt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f))
                    }
                    if (forecast.largestName != null && forecast.largestDate != null && forecast.largestMinor > 0L) {
                        Spacer(Modifier.height(3.dp))
                        Text(stringResource(R.string.forecast_largest, forecast.largestName, MoneyUtils.format(forecast.largestMinor, forecast.currencyCode) + " · " + forecast.largestDate.format(DateFmt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f))
                    }
                    if (forecast.heaviestMonthStart != null && forecast.heaviestMonthMinor > 0L) {
                        Spacer(Modifier.height(3.dp))
                        val locale = LocalLocale.current.platformLocale
                        Text(stringResource(R.string.forecast_heaviest_month, forecast.heaviestMonthStart.format(DateTimeFormatter.ofPattern("MMM yyyy", locale)), MoneyUtils.format(forecast.heaviestMonthMinor, forecast.currencyCode)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f))
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        TrialGuardSection(vm, onOpenItem = onOpenItem)
        Spacer(Modifier.height(20.dp))
        PriceRisesSection(vm, onOpenItem = onOpenItem)
        Spacer(Modifier.height(20.dp))
        CancellationSavingsSection(vm)
        Spacer(Modifier.height(20.dp))
        StatsSection(vm)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun BillingScreen(vm: AppViewModel, onBack: () -> Unit, onOpenPaywall: () -> Unit = {}) {
    val isPremium by vm.billing.isPremium.collectAsState()
    val busy by vm.billing.busy.collectAsState()
    val message by vm.billing.message.collectAsState()
    val products by vm.billing.products.collectAsState()
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
            Text(stringResource(R.string.billing_section), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.billing_section), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Card(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card),
            shape = AppCardShapes.card,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = if (isPremium) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(999.dp)).background(if (isPremium) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPremium) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (isPremium) stringResource(R.string.billing_premium_active) else stringResource(R.string.billing_premium_inactive),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPremium) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (isPremium) stringResource(R.string.paywall_active_body) else stringResource(R.string.billing_status_unknown),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPremium) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (products.isEmpty() && !isPremium) {
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.paywall_preparing_title), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.billing.restore() },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        else Text(stringResource(R.string.billing_restore), style = MaterialTheme.typography.labelLarge)
                    }
                    if (!isPremium) {
                        OutlinedButton(onClick = onOpenPaywall, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(R.string.billing_open_plans), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                if (message != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(message!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(stringResource(R.string.paywall_trust_line), Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
    }
}
