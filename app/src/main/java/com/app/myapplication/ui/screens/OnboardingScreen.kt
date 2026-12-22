package com.app.myapplication.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.BrandMark
import com.app.myapplication.ui.design.components.CategoryBadge
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.Overline
import com.app.myapplication.ui.design.components.StatusPill
import com.app.myapplication.ui.design.components.UrgencyPill
import com.app.myapplication.ui.design.components.categoryColorPair
import com.app.myapplication.ui.design.components.categoryLabel
import com.app.myapplication.ui.design.components.formatDate
import com.app.myapplication.ui.design.components.recurrenceLabel
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.HeroSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.icons.categoryIcon
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.DenseCardPadding
import com.app.myapplication.ui.design.theme.Motion
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import kotlinx.coroutines.launch
import java.time.LocalDate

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

private fun onboardingSample(page: Int, name: String): RenewalItem {
    val today = LocalDate.now()
    return when (page) {
        0 -> RenewalItem(
            id = -1L,
            name = name,
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 1199L,
            currencyCode = "USD",
            startEpochDay = today.minusMonths(1).toEpochDay(),
            nextRenewalEpochDay = today.plusDays(2).toEpochDay(),
            recurrence = Recurrence.MONTHLY,
            reminderLeadDays = 2,
            isActive = true
        )
        1 -> RenewalItem(
            id = -2L,
            name = name,
            category = RenewalCategory.TRIAL,
            costMinor = 0L,
            currencyCode = "USD",
            startEpochDay = today.toEpochDay(),
            nextRenewalEpochDay = today.plusDays(5).toEpochDay(),
            recurrence = Recurrence.ONE_TIME,
            reminderLeadDays = 2,
            isActive = true
        )
        else -> RenewalItem(
            id = -3L,
            name = name,
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 4000L,
            currencyCode = "USD",
            startEpochDay = today.minusMonths(3).toEpochDay(),
            nextRenewalEpochDay = today.plusDays(19).toEpochDay(),
            recurrence = Recurrence.MONTHLY,
            reminderLeadDays = 2,
            isActive = false
        )
    }
}

@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tokens = AppTheme.tokens
    val reduced = AppTheme.reducedMotion
    val pages = onboardingPages()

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

    val progressTarget = (page + 1f) / pages.size
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = if (reduced) tween(0) else tween(Motion.emphasizedMs, easing = Motion.enterEasing),
        label = "onboardingProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.xl, vertical = Spacing.xs)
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { index ->
                    val selected = index == page
                    val width by animateDpAsState(
                        targetValue = if (selected) 22.dp else 8.dp,
                        animationSpec = if (reduced) tween(0) else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "onboardingDot"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = width, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) tokens.primary.toColor()
                                else tokens.outline.toColor().copy(alpha = 0.5f)
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(AppTheme.shapes.pill)
                .background(tokens.surfaceHigh.toColor().copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(AppTheme.shapes.pill)
                    .background(
                        Brush.horizontalGradient(
                            listOf(tokens.primary.toColor(), tokens.secondary.toColor())
                        )
                    )
            )
        }

        Spacer(Modifier.height(Spacing.md))

        AnimatedContent(
            targetState = page,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(Motion.standardMs)) +
                        slideInHorizontally(
                            animationSpec = tween(Motion.standardMs, easing = Motion.enterEasing),
                            initialOffsetX = { full -> full / 6 }
                        )) togetherWith
                        (fadeOut(tween(Motion.quickMs)) +
                            slideOutHorizontally(
                                animationSpec = tween(Motion.quickMs, easing = Motion.exitEasing),
                                targetOffsetX = { full -> -full / 8 }
                            ))
                }
            },
            label = "onboardingPage"
        ) { targetPage ->
            val spec = pages[targetPage]
            val sampleName = stringResource(
                when (targetPage) {
                    0 -> R.string.ob_sample_music
                    1 -> R.string.ob_sample_design
                    else -> R.string.ob_sample_gym
                }
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                HeroSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppTheme.shapes.hero
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(AppTheme.shapes.smShape)
                                .background(tokens.onHero.toColor().copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = tokens.onHero.toColor(),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        Text(
                            text = stringResource(spec.titleRes),
                            style = AppTheme.type.displayMedium,
                            color = tokens.onHero.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = stringResource(spec.bodyRes),
                            style = AppTheme.type.bodyLarge,
                            color = tokens.onHeroMuted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.lg))
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(tokens.onHero.toColor().copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = tokens.onHero.toColor(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = stringResource(spec.bulletRes),
                                style = AppTheme.type.bodyMedium,
                                color = tokens.onHero.toColor(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (targetPage == 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        CategoryBadge(RenewalCategory.SUBSCRIPTION)
                        CategoryBadge(RenewalCategory.TRIAL)
                        CategoryBadge(RenewalCategory.WARRANTY)
                        CategoryBadge(RenewalCategory.INSURANCE)
                    }
                }

                if (targetPage == 2) {
                    GlassCard(
                        hazeState = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = DenseCardPadding
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconTile(
                                icon = AppIcons.Lock,
                                container = tokens.primaryContainer.toColor(),
                                content = tokens.onPrimaryContainer.toColor(),
                                size = 46
                            )
                            IconTile(
                                icon = AppIcons.Shield,
                                container = tokens.tertiaryContainer.toColor(),
                                content = tokens.onTertiaryContainer.toColor(),
                                size = 46
                            )
                            IconTile(
                                icon = AppIcons.Zap,
                                container = tokens.successContainer.toColor(),
                                content = tokens.onSuccessContainer.toColor(),
                                size = 46
                            )
                            IconTile(
                                icon = AppIcons.Eye,
                                container = tokens.secondaryContainer.toColor(),
                                content = tokens.onSecondaryContainer.toColor(),
                                size = 46
                            )
                        }
                    }
                }

                OnboardingSampleCard(item = onboardingSample(targetPage, sampleName))

                if (targetPage == 0) {
                    OnboardingStoryCard()
                }

                if (targetPage == pages.lastIndex && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OnboardingNotificationCard(
                        granted = notifGranted,
                        onAllow = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        if (page != pages.lastIndex) {
            AppButton(
                label = stringResource(R.string.ob_next),
                onClick = { page++ },
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Forward,
                enabled = !finishing
            )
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

@Composable
private fun OnboardingSampleCard(item: RenewalItem, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    val (tileContainer, tileContent) = categoryColorPair(item.category)
    GlassCard(
        hazeState = null,
        modifier = modifier.fillMaxWidth(),
        contentPadding = DenseCardPadding
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = categoryIcon(item.category),
                container = tileContainer,
                content = tileContent,
                size = 46
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = AppTheme.type.titleMedium,
                    color = tokens.onSurface.toColor(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = stringResource(
                        R.string.template_meta,
                        recurrenceLabel(item.recurrence),
                        categoryLabel(item.category)
                    ),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            if (item.costMinor > 0) {
                Text(
                    text = MoneyUtils.format(item.costMinor, item.currencyCode),
                    style = AppTheme.type.money,
                    color = if (item.isActive) tokens.primary.toColor() else tokens.muted.toColor(),
                    maxLines = 1
                )
            } else {
                Text(
                    text = stringResource(R.string.free_label),
                    style = AppTheme.type.labelMedium,
                    color = tokens.muted.toColor(),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UrgencyPill(item)
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = AppIcons.Calendar,
                contentDescription = null,
                tint = tokens.muted.toColor(),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = formatDate(item.nextRenewalEpochDay),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor(),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OnboardingStoryCard(modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    HeroSurface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.lgShape,
        heroStart = tokens.primaryContainer.toColor(),
        heroEnd = tokens.primaryContainer.toColor(),
        glowA = tokens.primary.toColor(),
        glowB = tokens.tertiary.toColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = AppIcons.Sparkles,
                    container = tokens.primary.toColor(),
                    content = tokens.onPrimary.toColor(),
                    size = 36
                )
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(
                        R.string.ob_story_title,
                        MoneyUtils.format(1199L, "USD")
                    ),
                    style = AppTheme.type.titleSmall,
                    color = tokens.onPrimaryContainer.toColor(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.ob_story_body),
                style = AppTheme.type.bodySmall,
                color = tokens.onPrimaryContainer.toColor()
            )
            Spacer(Modifier.height(Spacing.sm))
            StatusPill(
                text = stringResource(R.string.ob_story_chip),
                container = tokens.errorContainer.toColor(),
                content = tokens.onErrorContainer.toColor(),
                icon = AppIcons.Alarm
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
    val tokens = AppTheme.tokens
    GlassCard(
        hazeState = null,
        modifier = modifier.fillMaxWidth(),
        contentPadding = DenseCardPadding
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = if (granted) AppIcons.CheckCircle else AppIcons.Bell,
                container = if (granted) tokens.successContainer.toColor() else tokens.primaryContainer.toColor(),
                content = if (granted) tokens.onSuccessContainer.toColor() else tokens.onPrimaryContainer.toColor(),
                size = 42
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (granted) R.string.ob_notif_allowed else R.string.ob_notif_title
                    ),
                    style = AppTheme.type.titleSmall,
                    color = tokens.onSurface.toColor()
                )
                if (!granted) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = stringResource(R.string.ob_notif_body),
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
            }
            if (granted) {
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    tint = tokens.success.toColor(),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (!granted) {
            Spacer(Modifier.height(Spacing.sm))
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
