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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.premium.BillingConnection
import com.app.myapplication.premium.BillingEvent
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.localizedBillingEvent
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing

@Composable
fun BillingScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val isPremium by vm.billing.isPremium.collectAsStateWithLifecycle()
    val busy by vm.billing.busy.collectAsStateWithLifecycle()
    val products by vm.billing.products.collectAsStateWithLifecycle()
    val connection by vm.billing.connection.collectAsStateWithLifecycle()
    val event by vm.billing.event.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val connecting = connection == BillingConnection.CONNECTING
    var lastEvent by remember { mutableStateOf<BillingEvent?>(null) }

    LaunchedEffect(event) {
        val next = event
        if (next != null) {
            lastEvent = next
            vm.billing.clearEvent()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .navigationBarsPadding()
    ) {
        AppTopBar(
            title = stringResource(R.string.billing_section),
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
                    .widthIn(max = 412.dp)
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
                AppCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        IconTile(
                            icon = if (isPremium) Ms.CheckCircle else Ms.Star,
                            container = if (isPremium) Stitch.emeraldPill else Stitch.canvas,
                            content = if (isPremium) Stitch.emeraldInk else Stitch.ink
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (isPremium) R.string.billing_premium_active
                                    else R.string.billing_premium_inactive
                                ),
                                style = RenewalTheme.typography.rowTitle,
                                color = Stitch.ink
                            )
                            Spacer(Modifier.height(Spacing.xxs))
                            Text(
                                text = stringResource(
                                    if (isPremium) R.string.paywall_active_body
                                    else R.string.billing_status_unknown
                                ),
                                style = RenewalTheme.typography.rowSubtitle,
                                color = Stitch.slate
                            )
                        }
                    }
                    if (connecting && !isPremium) {
                        Spacer(Modifier.height(Spacing.sm))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(Spacing.xl),
                                color = Stitch.emerald,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = stringResource(R.string.loading_label),
                                style = RenewalTheme.typography.rowSubtitle,
                                color = Stitch.slate
                            )
                        }
                    }
                    if (products.isEmpty() && !isPremium && !connecting) {
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = stringResource(R.string.paywall_preparing_title),
                            style = RenewalTheme.typography.rowSubtitle,
                            color = Stitch.slate
                        )
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    if (!isPremium) {
                        AppButton(
                            label = stringResource(R.string.billing_open_plans),
                            onClick = onOpenPaywall,
                            enabled = !busy,
                            style = AppButtonStyle.PRIMARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                    }
                    AppButton(
                        label = stringResource(R.string.billing_restore),
                        onClick = { vm.billing.restore() },
                        enabled = !busy,
                        loading = busy,
                        style = AppButtonStyle.TONAL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val eventText = lastEvent?.let { localizedBillingEvent(it) }
                if (eventText != null) {
                    InfoBanner(text = eventText, icon = Ms.Info)
                }

                InfoBanner(
                    text = stringResource(
                        R.string.paywall_trust_line,
                        FreePremiumManager.FREE_ITEM_LIMIT
                    ),
                    icon = Ms.ShieldLock,
                    container = Stitch.canvas,
                    content = Stitch.ink
                )
            }
        }
    }
}
