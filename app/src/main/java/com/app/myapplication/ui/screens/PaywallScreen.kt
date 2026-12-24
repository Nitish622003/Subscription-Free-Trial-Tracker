package com.app.myapplication.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.billingclient.api.ProductDetails
import com.app.myapplication.R
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.premium.BillingConnection
import com.app.myapplication.premium.BillingEvent
import com.app.myapplication.premium.BillingManager
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.StatusPill
import com.app.myapplication.ui.localizedBillingEvent
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor

private val BENEFIT_STRINGS = listOf(
    R.string.paywall_benefit_unlimited,
    R.string.paywall_benefit_private,
    R.string.paywall_benefit_cancel
)

@Composable
fun PaywallScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val products by vm.billing.products.collectAsStateWithLifecycle()
    val busy by vm.billing.busy.collectAsStateWithLifecycle()
    val isPremium by vm.billing.isPremium.collectAsStateWithLifecycle()
    val connection by vm.billing.connection.collectAsStateWithLifecycle()
    val event by vm.billing.event.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val haptics = RenewalTheme.haptics
    val colors = MaterialTheme.colorScheme
    val activeCount = items.count { it.isActive }
    val connecting = connection == BillingConnection.CONNECTING
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }
    var purchasingProductId by remember { mutableStateOf<String?>(null) }
    var lastEvent by remember { mutableStateOf<BillingEvent?>(null) }
    val monthlySelectedDesc = stringResource(R.string.a11y_paywall_monthly_selected)
    val yearlySelectedDesc = stringResource(R.string.a11y_paywall_yearly_selected)

    LaunchedEffect(event) {
        val next = event
        if (next != null) {
            lastEvent = next
            purchasingProductId = null
            vm.billing.clearEvent()
        }
    }
    LaunchedEffect(busy) {
        if (!busy) purchasingProductId = null
    }

    val monthly = products.firstOrNull { it.productId == BillingManager.PRODUCT_MONTHLY }
    val yearly = products.firstOrNull { it.productId == BillingManager.PRODUCT_YEARLY }
    val defaultProductId = yearly?.productId ?: monthly?.productId
    val resolvedSelectedId = selectedProductId
        ?.takeIf { id -> products.any { it.productId == id } }
        ?: defaultProductId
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        AppTopBar(
            title = stringResource(R.string.paywall_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(
                        start = Layout.edge,
                        end = Layout.edge,
                        top = Spacing.sm,
                        bottom = Spacing.xxl
                    ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(
                    text = stringResource(
                        R.string.paywall_headline,
                        FreePremiumManager.FREE_ITEM_LIMIT
                    ),
                    style = RenewalTheme.typography.headlineMedium,
                    color = colors.onBackground
                )
                Text(
                    text = stringResource(
                        R.string.paywall_body,
                        FreePremiumManager.FREE_ITEM_LIMIT
                    ),
                    style = RenewalTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )

                AppCard(contentPadding = PaddingValues(vertical = Spacing.xxs)) {
                    BENEFIT_STRINGS.forEach { lineRes ->
                        ListRow(
                            title = stringResource(lineRes),
                            leadingIcon = AppIcons.Check,
                            titleStyle = RenewalTheme.typography.bodyMedium,
                            titleMaxLines = 6,
                            minHeight = Layout.touchTarget
                        )
                    }
                }

                if (isPremium) {
                    AppCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            IconTile(
                                icon = AppIcons.Crown,
                                container = colors.primaryContainer,
                                content = colors.onPrimaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.paywall_active_title),
                                    style = RenewalTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = stringResource(R.string.paywall_active_body),
                                    style = RenewalTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    AppButton(
                        label = stringResource(R.string.paywall_done),
                        onClick = onBack,
                        style = AppButtonStyle.OUTLINE,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (products.isEmpty()) {
                    AppCard {
                        Text(
                            text = stringResource(R.string.paywall_preparing_title),
                            style = RenewalTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(
                                R.string.paywall_preparing_body,
                                activeCount,
                                FreePremiumManager.FREE_ITEM_LIMIT
                            ),
                            style = RenewalTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        if (connecting) {
                            Spacer(Modifier.height(Spacing.sm))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(Spacing.xl),
                                    color = colors.primary,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.loading_label),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(Spacing.sm))
                        AppButton(
                            label = stringResource(R.string.paywall_restore),
                            onClick = { vm.billing.restore() },
                            enabled = !busy,
                            loading = busy,
                            style = AppButtonStyle.TONAL,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    products.sortedBy { it.productId }.forEach { product ->
                        val isYearly = product.productId == BillingManager.PRODUCT_YEARLY
                        PlanCard(
                            product = product,
                            busy = busy,
                            selected = product.productId == resolvedSelectedId,
                            loading = busy && purchasingProductId == product.productId,
                            yearlyMonthlyEquiv = if (isYearly) yearlyMonthlyEquiv else null,
                            yearlySavings = if (isYearly) yearlySavings else null,
                            selectedDesc = if (isYearly) yearlySelectedDesc else monthlySelectedDesc,
                            onSelect = {
                                if (!busy) {
                                    haptics.perform(HapticSemantic.Selection)
                                    selectedProductId = product.productId
                                }
                            },
                            onBuy = {
                                if (!busy) {
                                    haptics.perform(HapticSemantic.Confirm)
                                    selectedProductId = product.productId
                                    val host = activity
                                    if (host != null) {
                                        purchasingProductId = product.productId
                                        vm.billing.launchPurchase(host, product)
                                    }
                                }
                            }
                        )
                    }
                    AppButton(
                        label = stringResource(R.string.paywall_restore),
                        onClick = { vm.billing.restore() },
                        enabled = !busy,
                        loading = busy && purchasingProductId == null,
                        style = AppButtonStyle.TEXT,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val eventText = lastEvent?.let { localizedBillingEvent(it) }
                if (eventText != null) {
                    InfoBanner(text = eventText, icon = AppIcons.Info)
                }

                Text(
                    text = stringResource(R.string.paywall_secure_note),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.paywall_trust_line,
                        FreePremiumManager.FREE_ITEM_LIMIT
                    ),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.paywall_terms),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlanCard(
    product: ProductDetails,
    busy: Boolean,
    selected: Boolean,
    loading: Boolean,
    yearlyMonthlyEquiv: String?,
    yearlySavings: String?,
    selectedDesc: String,
    onSelect: () -> Unit,
    onBuy: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isYearly = product.productId == BillingManager.PRODUCT_YEARLY
    val title = stringResource(if (isYearly) R.string.paywall_yearly else R.string.paywall_monthly)
    val cadence = stringResource(
        if (isYearly) R.string.paywall_plan_yearly_note else R.string.paywall_plan_monthly_note
    )
    val pricing = product.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
    val priceText = pricing?.formattedPrice ?: ""
    val interaction = remember { MutableInteractionSource() }
    val primaryColor = if (selected) colors.onPrimaryContainer else colors.onSurface
    val secondaryColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = primaryColor,
        border = BorderStroke(Layout.hairline, if (selected) colors.primary else colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected,
                    enabled = !busy,
                    role = Role.RadioButton,
                    interactionSource = interaction,
                    indication = ripple(color = colors.primary),
                    onClick = onSelect
                )
                .semantics {
                    if (selected) stateDescription = selectedDesc
                }
                .padding(vertical = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = RenewalTheme.typography.titleMedium,
                    color = primaryColor
                )
                if (isYearly) {
                    Spacer(Modifier.height(Spacing.xxs))
                    StatusPill(
                        text = stringResource(R.string.paywall_best_value),
                        container = colors.tertiaryContainer,
                        content = colors.onTertiaryContainer
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = priceText,
                    style = RenewalTheme.typography.titleLarge,
                    color = if (selected) colors.onPrimaryContainer else colors.primary
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = cadence,
                    style = RenewalTheme.typography.bodySmall,
                    color = secondaryColor
                )
                if (yearlyMonthlyEquiv != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = yearlyMonthlyEquiv,
                        style = RenewalTheme.typography.bodySmall,
                        color = secondaryColor
                    )
                }
                if (yearlySavings != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = yearlySavings,
                        style = RenewalTheme.typography.bodySmall,
                        color = if (selected) colors.onPrimaryContainer else RenewalTheme.colors.success.toColor()
                    )
                }
            }
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = !busy,
                colors = RadioButtonDefaults.colors(
                    selectedColor = if (selected) colors.onPrimaryContainer else colors.primary,
                    unselectedColor = if (selected) colors.onPrimaryContainer else colors.outline,
                    disabledSelectedColor = secondaryColor,
                    disabledUnselectedColor = secondaryColor
                )
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        AppButton(
            label = stringResource(R.string.paywall_subscribe),
            onClick = onBuy,
            enabled = !busy,
            loading = loading,
            style = if (selected) AppButtonStyle.PRIMARY else AppButtonStyle.OUTLINE,
            modifier = Modifier.fillMaxWidth()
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
