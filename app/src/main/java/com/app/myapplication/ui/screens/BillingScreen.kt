package com.app.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.localizedBillingEvent
import dev.chrisbanes.haze.HazeState

@Composable
fun BillingScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenPaywall: () -> Unit,
    hazeState: HazeState? = null
) {
    val isPremium by vm.billing.isPremium.collectAsState()
    val busy by vm.billing.busy.collectAsState()
    val products by vm.billing.products.collectAsState()
    val event by vm.billing.event.collectAsState()
    val tokens = AppTheme.tokens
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
            title = stringResource(R.string.billing_section),
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label)
        )
        Spacer(Modifier.height(Spacing.lg))
        Text(
            text = stringResource(R.string.billing_section),
            style = AppTheme.type.displaySmall,
            color = tokens.onBackground.toColor()
        )
        Spacer(Modifier.height(Spacing.md))
        GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = if (isPremium) AppIcons.CheckCircle else AppIcons.Crown,
                    container = if (isPremium) tokens.successContainer.toColor() else tokens.surfaceHigh.toColor(),
                    content = if (isPremium) tokens.onSuccessContainer.toColor() else tokens.onSurface.toColor(),
                    size = 40
                )
                Spacer(Modifier.width(Spacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isPremium) stringResource(R.string.billing_premium_active) else stringResource(R.string.billing_premium_inactive),
                        style = AppTheme.type.titleSmall,
                        color = tokens.onSurface.toColor()
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = if (isPremium) stringResource(R.string.paywall_active_body) else stringResource(R.string.billing_status_unknown),
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
            }
            if (products.isEmpty() && !isPremium) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.paywall_preparing_title),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            }
            Spacer(Modifier.height(Spacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AppButton(
                    label = stringResource(R.string.billing_restore),
                    onClick = { vm.billing.restore() },
                    enabled = !busy,
                    loading = busy,
                    style = AppButtonStyle.TONAL,
                    modifier = Modifier.weight(1f)
                )
                if (!isPremium) {
                    AppButton(
                        label = stringResource(R.string.billing_open_plans),
                        onClick = onOpenPaywall,
                        style = AppButtonStyle.OUTLINE,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        val shownEvent = lastEventText
        if (shownEvent != null) {
            Spacer(Modifier.height(Spacing.md))
            InfoBanner(text = shownEvent, icon = AppIcons.Info)
        }
        Spacer(Modifier.height(Spacing.md))
        InfoBanner(
            text = stringResource(R.string.paywall_trust_line),
            icon = AppIcons.Shield,
            container = tokens.surfaceHigh.toColor(),
            content = tokens.onSurface.toColor()
        )
        Spacer(Modifier.height(Spacing.xl))
    }
}
