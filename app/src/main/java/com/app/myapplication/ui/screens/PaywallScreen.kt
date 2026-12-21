package com.app.myapplication.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.app.myapplication.R
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.premium.BillingManager
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AccentPill
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.CardContentPadding
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.localizedBillingEvent
import dev.chrisbanes.haze.HazeState

@Composable
fun PaywallScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    hazeState: HazeState? = null
) {
    val products by vm.billing.products.collectAsState()
    val busy by vm.billing.busy.collectAsState()
    val isPremium by vm.billing.isPremium.collectAsState()
    val event by vm.billing.event.collectAsState()
    val items by vm.items.collectAsState()
    val tokens = AppTheme.tokens
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val activeCount = items.count { it.isActive }
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    val monthlySelectedDesc = stringResource(R.string.a11y_paywall_monthly_selected)
    val yearlySelectedDesc = stringResource(R.string.a11y_paywall_yearly_selected)
    val eventText = event?.let { localizedBillingEvent(it) }
    var lastEventText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(eventText) {
        if (eventText != null) {
            lastEventText = eventText
            vm.billing.clearEvent()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.sm,
                bottom = Spacing.xxl
            )
    ) {
        GlassTopBar(
            hazeState = hazeState,
            title = stringResource(R.string.paywall_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label)
        )
        Spacer(Modifier.height(Spacing.lg))
        Text(
            text = stringResource(R.string.paywall_headline),
            style = AppTheme.type.displayLarge,
            color = tokens.onBackground.toColor()
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.paywall_body, FreePremiumManager.FREE_ITEM_LIMIT),
            style = AppTheme.type.bodyMedium,
            color = tokens.muted.toColor()
        )
        Spacer(Modifier.height(Spacing.lg))
        listOf(
            R.string.paywall_benefit_unlimited,
            R.string.paywall_benefit_private,
            R.string.paywall_benefit_cancel
        ).forEach { lineRes ->
            Row(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(
                    icon = AppIcons.Check,
                    container = tokens.successContainer.toColor(),
                    content = tokens.onSuccessContainer.toColor(),
                    size = 26
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(lineRes),
                    style = AppTheme.type.bodyMedium,
                    color = tokens.onSurface.toColor()
                )
            }
        }
        Spacer(Modifier.height(Spacing.lg))

        if (isPremium) {
            GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        icon = AppIcons.Crown,
                        container = tokens.primaryContainer.toColor(),
                        content = tokens.onPrimaryContainer.toColor()
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.paywall_active_title),
                            style = AppTheme.type.titleMedium,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.paywall_active_body),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.muted.toColor()
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.md))
            AppButton(
                label = stringResource(R.string.paywall_done),
                onClick = onBack,
                style = AppButtonStyle.OUTLINE,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (products.isEmpty()) {
            GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                Text(
                    text = stringResource(R.string.paywall_preparing_title),
                    style = AppTheme.type.titleMedium,
                    color = tokens.onSurface.toColor()
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.paywall_preparing_body, activeCount, FreePremiumManager.FREE_ITEM_LIMIT),
                    style = AppTheme.type.bodyMedium,
                    color = tokens.muted.toColor()
                )
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.paywall_restore),
                    onClick = { vm.billing.restore() },
                    enabled = !busy,
                    loading = busy,
                    style = AppButtonStyle.TONAL
                )
            }
        } else {
            val monthly = products.firstOrNull { it.productId == BillingManager.PRODUCT_MONTHLY }
            val yearly = products.firstOrNull { it.productId == BillingManager.PRODUCT_YEARLY }
            val monthlyPrice = monthly?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
            val yearlyPrice = yearly?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
            val yearlyMonthlyEquiv = if (yearlyPrice != null && monthlyPrice != null && monthlyPrice.priceAmountMicros > 0L) {
                val yearlyMicros = yearlyPrice.priceAmountMicros
                val monthlyMicros = monthlyPrice.priceAmountMicros
                if (yearlyMicros in 1 until monthlyMicros * 12) {
                    stringResource(
                        R.string.paywall_monthly_equiv,
                        MoneyUtils.format((yearlyMicros / 12L).coerceAtLeast(1L) / 10000L, yearlyPrice.priceCurrencyCode)
                    )
                } else {
                    null
                }
            } else {
                null
            }
            val yearlySavings = if (yearlyPrice != null && monthlyPrice != null && yearlyPrice.priceCurrencyCode == monthlyPrice.priceCurrencyCode) {
                val savedMicros = monthlyPrice.priceAmountMicros * 12L - yearlyPrice.priceAmountMicros
                if (savedMicros > 0L) {
                    stringResource(
                        R.string.paywall_save_vs_monthly,
                        MoneyUtils.format(savedMicros.coerceAtLeast(1L) / 10000L, yearlyPrice.priceCurrencyCode)
                    )
                } else {
                    null
                }
            } else {
                null
            }
            val defaultProductId = yearly?.productId ?: monthly?.productId
            if (selectedProductId == null) selectedProductId = defaultProductId
            products.sortedBy { it.productId }.forEach { product ->
                PlanCard(
                    hazeState = hazeState,
                    product = product,
                    busy = busy,
                    selected = product.productId == selectedProductId,
                    yearlyMonthlyEquiv = if (product.productId == BillingManager.PRODUCT_YEARLY) yearlyMonthlyEquiv else null,
                    yearlySavings = if (product.productId == BillingManager.PRODUCT_YEARLY) yearlySavings else null,
                    monthlySelectedDesc = monthlySelectedDesc,
                    yearlySelectedDesc = yearlySelectedDesc,
                    onSelect = { selectedProductId = product.productId },
                    onBuy = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedProductId = product.productId
                        if (activity != null) {
                            vm.billing.launchPurchase(activity, product)
                        }
                    }
                )
                Spacer(Modifier.height(Spacing.sm))
            }
            AppButton(
                label = stringResource(R.string.paywall_restore),
                onClick = { vm.billing.restore() },
                enabled = !busy,
                style = AppButtonStyle.TEXT,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val shownEvent = lastEventText
        if (shownEvent != null) {
            Spacer(Modifier.height(Spacing.sm))
            InfoBanner(text = shownEvent, icon = AppIcons.Info)
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(R.string.paywall_secure_note),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.paywall_trust_line),
            style = AppTheme.type.bodySmall,
            color = tokens.onSurface.toColor()
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.paywall_terms),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
    }
}

@Composable
private fun PlanCard(
    hazeState: HazeState?,
    product: ProductDetails,
    busy: Boolean,
    selected: Boolean,
    yearlyMonthlyEquiv: String?,
    yearlySavings: String?,
    monthlySelectedDesc: String,
    yearlySelectedDesc: String,
    onSelect: () -> Unit,
    onBuy: () -> Unit
) {
    val tokens = AppTheme.tokens
    val shape = AppTheme.shapes.xlShape
    val pricing = product.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
    val priceText = pricing?.formattedPrice ?: ""
    val isYearly = product.productId == BillingManager.PRODUCT_YEARLY
    val title = if (isYearly) stringResource(R.string.paywall_yearly) else stringResource(R.string.paywall_monthly)
    val base = Modifier
        .fillMaxWidth()
        .glassSurface(
            hazeState = hazeState,
            shape = shape,
            elevation = if (selected) 2.dp else 0.dp
        )
    val selectedModifier = if (selected) {
        base.border(2.dp, tokens.primary.toColor(), shape)
    } else {
        base
    }
    Column(
        modifier = selectedModifier
            .clickable(onClick = onSelect)
            .padding(CardContentPadding)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = AppTheme.type.titleMedium,
                        color = tokens.onSurface.toColor()
                    )
                    if (isYearly) {
                        Spacer(Modifier.width(Spacing.xs))
                        AccentPill(text = stringResource(R.string.paywall_best_value))
                    }
                }
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = priceText,
                    style = AppTheme.type.titleLarge,
                    color = tokens.primary.toColor()
                )
                if (yearlyMonthlyEquiv != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = yearlyMonthlyEquiv,
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
                if (yearlySavings != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = yearlySavings,
                        style = AppTheme.type.bodySmall,
                        color = tokens.success.toColor()
                    )
                }
            }
            Spacer(Modifier.width(Spacing.sm))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .border(2.dp, if (selected) tokens.primary.toColor() else tokens.outline.toColor(), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(tokens.primary.toColor())
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        AppButton(
            label = stringResource(R.string.paywall_subscribe),
            onClick = onBuy,
            enabled = !busy,
            loading = busy,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = if (isYearly) yearlySelectedDesc else monthlySelectedDesc
                }
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
