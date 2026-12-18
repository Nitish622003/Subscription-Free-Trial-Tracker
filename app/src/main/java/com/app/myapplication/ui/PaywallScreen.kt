package com.app.myapplication.ui

import android.app.Activity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.app.myapplication.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.app.myapplication.premium.FreePremiumManager

@Composable
fun PaywallScreen(vm: AppViewModel, onBack: () -> Unit) {
    val products by vm.billing.products.collectAsState()
    val busy by vm.billing.busy.collectAsState()
    val isPremium by vm.billing.isPremium.collectAsState()
    val message by vm.billing.message.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val activeCount = vm.items.collectAsState().value.count { it.isActive }
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }
    val monthlySelectedDesc = stringResource(R.string.a11y_paywall_monthly_selected)
    val yearlySelectedDesc = stringResource(R.string.a11y_paywall_yearly_selected)
    val haptics = LocalHapticFeedback.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
            Text(stringResource(R.string.paywall_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.paywall_headline), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.paywall_body, FreePremiumManager.FREE_ITEM_LIMIT),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        listOf(
            stringResource(R.string.paywall_benefit_unlimited),
            stringResource(R.string.paywall_benefit_private),
            stringResource(R.string.paywall_benefit_cancel)
        ).forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(18.dp))

        if (isPremium) {
            Card(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, com.app.myapplication.ui.theme.AppCardShapes.card),
                shape = com.app.myapplication.ui.theme.AppCardShapes.card,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.paywall_active_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.paywall_active_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                Text(stringResource(R.string.paywall_done), style = MaterialTheme.typography.labelLarge)
            }
        } else if (products.isEmpty()) {
            Card(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, com.app.myapplication.ui.theme.AppCardShapes.card),
                shape = com.app.myapplication.ui.theme.AppCardShapes.card,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.paywall_preparing_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.paywall_preparing_body, activeCount, FreePremiumManager.FREE_ITEM_LIMIT),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { vm.billing.restore() },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.paywall_restore), style = MaterialTheme.typography.labelLarge) }
                }
            }
        } else {
            val monthly = products.firstOrNull { it.productId == com.app.myapplication.premium.BillingManager.PRODUCT_MONTHLY }
            val yearly = products.firstOrNull { it.productId == com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY }
            val monthlyPrice = monthly?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
            val yearlyPrice = yearly?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
            val yearlyMonthlyEquiv = if (yearlyPrice != null && monthlyPrice != null && monthlyPrice.priceAmountMicros > 0L) {
                val yearlyMicros = yearlyPrice.priceAmountMicros
                val monthlyMicros = monthlyPrice.priceAmountMicros
                if (yearlyMicros in 1 until monthlyMicros * 12) stringResource(R.string.paywall_monthly_equiv, com.app.myapplication.domain.MoneyUtils.format((yearlyMicros / 12L).coerceAtLeast(1L) / 10000L, yearlyPrice.priceCurrencyCode)) else null
            } else null
            val yearlySavings = if (yearlyPrice != null && monthlyPrice != null && yearlyPrice.priceCurrencyCode == monthlyPrice.priceCurrencyCode) {
                val savedMicros = monthlyPrice.priceAmountMicros * 12L - yearlyPrice.priceAmountMicros
                if (savedMicros > 0L) stringResource(R.string.paywall_save_vs_monthly, com.app.myapplication.domain.MoneyUtils.format(savedMicros.coerceAtLeast(1L) / 10000L, yearlyPrice.priceCurrencyCode)) else null
            } else null
            val defaultProductId = yearly?.productId ?: monthly?.productId
            if (selectedProductId == null) selectedProductId = defaultProductId
            products.sortedBy { it.productId }.forEach { product ->
                PlanCard(product, busy, selected = product.productId == selectedProductId, yearlyMonthlyEquiv = if (product.productId == com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY) yearlyMonthlyEquiv else null, yearlySavings = if (product.productId == com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY) yearlySavings else null, onBuy = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    selectedProductId = product.productId
                    if (activity != null) vm.billing.launchPurchase(activity, product)
                    else vm.billing.clearMessage()
                })
                Spacer(Modifier.height(12.dp))
            }
            TextButton(
                onClick = { vm.billing.restore() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.paywall_restore)) }
        }

        if (message != null) {
            Spacer(Modifier.height(14.dp))
            Text(message!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.paywall_secure_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.paywall_trust_line), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.paywall_terms),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PlanCard(product: ProductDetails, busy: Boolean, selected: Boolean = false, yearlyMonthlyEquiv: String? = null, yearlySavings: String? = null, onBuy: () -> Unit) {
    val offer = product.subscriptionOfferDetails?.firstOrNull()
    val pricing = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()
    val priceText = pricing?.formattedPrice ?: "—"
    val period = pricing?.billingPeriod ?: ""
    val monthlySelectedDesc = stringResource(R.string.a11y_paywall_monthly_selected)
    val yearlySelectedDesc = stringResource(R.string.a11y_paywall_yearly_selected)
    val title = when (product.productId) {
        com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY -> androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.paywall_yearly)
        else -> androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.paywall_monthly)
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.dp else 1.dp
    val containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
    Card(
        Modifier.fillMaxWidth().border(borderWidth, borderColor, com.app.myapplication.ui.theme.AppCardShapes.card),
        shape = com.app.myapplication.ui.theme.AppCardShapes.card,
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 2.dp else 0.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (product.productId == com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY) {
                            Spacer(Modifier.size(8.dp))
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(stringResource(R.string.paywall_best_value), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    Text(if (period.isBlank()) priceText else "$priceText / $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (yearlyMonthlyEquiv != null) Text(yearlyMonthlyEquiv, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (yearlySavings != null) Text(yearlySavings, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Text(priceText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBuy, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = if (product.productId == com.app.myapplication.premium.BillingManager.PRODUCT_YEARLY) yearlySelectedDesc else monthlySelectedDesc }, shape = RoundedCornerShape(14.dp)) {
                if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                else Text(androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.paywall_subscribe), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
