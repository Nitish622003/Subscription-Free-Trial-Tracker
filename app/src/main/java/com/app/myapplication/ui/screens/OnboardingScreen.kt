package com.app.myapplication.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.myapplication.R
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.BrandMark
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.Overline
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val titleRes: Int,
    val bodyRes: Int,
    val bulletRes: Int,
    val icon: ImageVector
)

private fun onboardingPages(): List<OnboardingPage> = listOf(
    OnboardingPage(
        titleRes = R.string.ob1_title,
        bodyRes = R.string.ob1_body,
        bulletRes = R.string.ob_bullet_1,
        icon = AppIcons.Bell
    ),
    OnboardingPage(
        titleRes = R.string.ob2_title,
        bodyRes = R.string.ob2_body,
        bulletRes = R.string.ob_bullet_2,
        icon = AppIcons.Sparkles
    ),
    OnboardingPage(
        titleRes = R.string.ob3_title,
        bodyRes = R.string.ob3_body,
        bulletRes = R.string.ob_bullet_3,
        icon = AppIcons.Shield
    )
)

/**
 * Calm three-step onboarding: each page states one factual benefit, with a plain
 * step label instead of animated dots or decorative indicators and no fabricated
 * sample prices. The notification opt-in stays on the last step.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun OnboardingScreen(
    vm: AppViewModel,
    onDone: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pages = onboardingPages()
    val colors = MaterialTheme.colorScheme

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }

    val finish: () -> Unit = {
        if (!finishing) {
            finishing = true
            scope.launch {
                vm.settings.setOnboardingDone(true)
                onDone()
            }
        }
    }

    val safePage = page.coerceIn(0, pages.lastIndex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Layout.edge, vertical = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMark(size = 40)
                    Spacer(Modifier.width(Spacing.sm))
                    Overline(
                        text = stringResource(R.string.ob_eyebrow),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = stringResource(R.string.ob_step_label, safePage + 1, pages.size),
                        style = RenewalTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(Spacing.md))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    OnboardingStepCard(page = pages[safePage])

                    if (safePage == pages.lastIndex && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OnboardingNotificationCard(
                            granted = notifGranted,
                            onAllow = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.sm))

                if (safePage != pages.lastIndex) {
                    AppButton(
                        label = stringResource(R.string.ob_next),
                        onClick = { page = (safePage + 1).coerceAtMost(pages.lastIndex) },
                        modifier = Modifier.fillMaxWidth(),
                        icon = AppIcons.Forward,
                        enabled = !finishing
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    AppButton(
                        label = stringResource(R.string.ob_skip),
                        onClick = finish,
                        modifier = Modifier.fillMaxWidth(),
                        style = AppButtonStyle.TEXT,
                        enabled = !finishing
                    )
                } else {
                    AppButton(
                        label = stringResource(R.string.ob_start),
                        onClick = finish,
                        modifier = Modifier.fillMaxWidth(),
                        icon = AppIcons.Check,
                        enabled = !finishing,
                        loading = finishing
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(page: OnboardingPage, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    AppCard(modifier = modifier.fillMaxWidth()) {
        IconTile(
            icon = page.icon,
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            size = Layout.touchTarget
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(page.titleRes),
            style = RenewalTheme.typography.headlineLarge,
            color = colors.onSurface
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(page.bodyRes),
            style = RenewalTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.md))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(Spacing.lg)
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = stringResource(page.bulletRes),
                style = RenewalTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OnboardingNotificationCard(
    granted: Boolean,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val renewal = RenewalTheme.colors
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = if (granted) AppIcons.CheckCircle else AppIcons.Bell,
                container = if (granted) renewal.successContainer.toColor() else colors.primaryContainer,
                content = if (granted) renewal.onSuccessContainer.toColor() else colors.onPrimaryContainer,
                size = Layout.touchTarget
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (granted) R.string.ob_notif_allowed else R.string.ob_notif_title
                    ),
                    style = RenewalTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                if (!granted) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = stringResource(R.string.ob_notif_body),
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
        if (!granted) {
            Spacer(Modifier.height(Spacing.md))
            AppButton(
                label = stringResource(R.string.allow_notifications),
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.TONAL,
                icon = AppIcons.Bell
            )
        }
    }
}
