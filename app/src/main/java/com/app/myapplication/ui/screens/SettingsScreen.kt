package com.app.myapplication.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.BuildConfig
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.LocalBackupStore
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ingest.NotificationAccess
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.security.BiometricAvailability
import com.app.myapplication.security.PinHasher
import com.app.myapplication.security.biometricAvailability
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppFilterChip
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppSegmentedControl
import com.app.myapplication.ui.components.AppTextField
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.IconMonogram
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Monogram
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBody
import com.app.myapplication.ui.components.StitchDialog
import com.app.myapplication.ui.components.StitchSettingRow
import com.app.myapplication.ui.theme.StitchType
import com.app.myapplication.ui.components.WhitePill
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.SearchField
import com.app.myapplication.ui.components.SwitchRow
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalColors
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.SurfaceTreatment
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.resolveRenewalColors
import com.app.myapplication.ui.theme.surfaceTreatmentFor
import com.app.myapplication.ui.theme.toColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val EFFECT_GLASS_KEY = "glass"
private const val EFFECT_STANDARD_KEY = "solid"
private val SETTINGS_EFFECT_KEYS = listOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")

@StringRes
private fun themeNameRes(key: ThemeKey): Int = when (key) {
    ThemeKey.SAGE -> R.string.app_theme_sage
    ThemeKey.OCEAN -> R.string.app_theme_ocean
    ThemeKey.CLAY -> R.string.app_theme_clay
    ThemeKey.FOREST -> R.string.app_theme_forest
    ThemeKey.SAND -> R.string.app_theme_sand
    ThemeKey.MIDNIGHT -> R.string.app_theme_midnight
    ThemeKey.ROSE -> R.string.app_theme_rose
    ThemeKey.MONO -> R.string.app_theme_mono
    ThemeKey.CUPERTINO -> R.string.app_theme_cupertino
}

@StringRes
private fun themeHintRes(key: ThemeKey): Int = when (key) {
    ThemeKey.SAGE -> R.string.app_theme_sage_hint
    ThemeKey.OCEAN -> R.string.app_theme_ocean_hint
    ThemeKey.CLAY -> R.string.app_theme_clay_hint
    ThemeKey.FOREST -> R.string.app_theme_forest_hint
    ThemeKey.SAND -> R.string.app_theme_sand_hint
    ThemeKey.MIDNIGHT -> R.string.app_theme_midnight_hint
    ThemeKey.ROSE -> R.string.app_theme_rose_hint
    ThemeKey.MONO -> R.string.app_theme_mono_hint
    ThemeKey.CUPERTINO -> R.string.app_theme_cupertino_hint
}

@StringRes
private fun accentNameRes(key: AccentKey): Int = when (key) {
    AccentKey.DEFAULT -> R.string.accent_default
    AccentKey.MINT -> R.string.accent_mint
    AccentKey.CYAN -> R.string.accent_cyan
    AccentKey.COBALT -> R.string.accent_cobalt
    AccentKey.VIOLET -> R.string.accent_violet
    AccentKey.MAGENTA -> R.string.accent_magenta
    AccentKey.ROSE -> R.string.accent_rose
    AccentKey.CORAL -> R.string.accent_coral
    AccentKey.AMBER -> R.string.accent_amber
    AccentKey.LIME -> R.string.accent_lime
    AccentKey.MONO -> R.string.accent_mono
}

@StringRes
private fun effectNameRes(key: String): Int = when (key) {
    "solid" -> R.string.surface_effect_solid
    "soft" -> R.string.surface_effect_soft
    "tinted" -> R.string.surface_effect_tinted
    "neumorphic" -> R.string.surface_effect_neumorphic
    "outline" -> R.string.surface_effect_outline
    else -> R.string.surface_effect_glass
}

@StringRes
private fun effectHintRes(key: String): Int = when (key) {
    "solid" -> R.string.surface_effect_solid_hint
    "soft" -> R.string.surface_effect_soft_hint
    "tinted" -> R.string.surface_effect_tinted_hint
    "neumorphic" -> R.string.surface_effect_neumorphic_hint
    "outline" -> R.string.surface_effect_outline_hint
    else -> R.string.surface_effect_glass_hint
}

private fun normalizedEffectKey(key: String): String =
    if (key in SETTINGS_EFFECT_KEYS) key else EFFECT_GLASS_KEY

/**
 * Settings hub. Account, Premium, Security, Appearance, Defaults, Notifications and
 * Backup are real typed navigation destinations in the shell; each opens its own
 * full-screen page with a stock Material 3 top app bar and back stack handling.
 */
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onSignIn: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenBilling: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenDefaults: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAlerts: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenCancelled: () -> Unit = {}
) {
    val currency by vm.settings.currencyCode.collectAsStateWithLifecycle(
        initialValue = MoneyUtils.defaultCurrencyCode()
    )
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val appThemeKey by vm.settings.appThemeKey.collectAsStateWithLifecycle(initialValue = ThemeKey.SAGE.key)
    val themeMode by vm.settings.themeMode.collectAsStateWithLifecycle(
        initialValue = SettingsRepository.THEME_SYSTEM
    )
    val trialCountdown by vm.settings.trialCountdownEnabled.collectAsStateWithLifecycle(initialValue = true)
    val autoSaveDrafts by vm.settings.autoSaveDraftsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val unusedPrompt by vm.settings.unusedCheckPromptEnabled.collectAsStateWithLifecycle(initialValue = true)
    val backupLastMs by vm.settings.backupLastEpochMs.collectAsStateWithLifecycle(initialValue = 0L)
    val authUser by vm.authUser.collectAsStateWithLifecycle()
    val isPremium by vm.billing.isPremium.collectAsStateWithLifecycle()
    val appLockOn by vm.appLockEnabled.collectAsStateWithLifecycle()
    val draftCount by vm.pendingDraftCount.collectAsStateWithLifecycle()
    val items by vm.repo.items.collectAsStateWithLifecycle<List<RenewalItem>?>(initialValue = null)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
    }
    DisposableEffect(lifecycleOwner) {
        fun refreshPermission() {
            notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
        refreshPermission()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermission()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val email = authUser?.email
    val profileName = email?.substringBefore("@")
        ?.replace(Regex("[._-]+"), " ")
        ?.split(" ")
        ?.filter { it.isNotBlank() }
        ?.let { parts ->
            buildString {
                parts.forEachIndexed { index, part ->
                    if (index > 0) append(' ')
                    append(part.replaceFirstChar { it.uppercase() })
                }
            }
        }
        ?.takeIf { it.isNotBlank() }
    val profileInitials = profileName
        ?.split(" ")
        ?.take(2)
        ?.mapNotNull { it.firstOrNull()?.uppercase() }
        ?.let { parts ->
            buildString {
                parts.forEach { part ->
                    part.firstOrNull()?.uppercase()?.let { append(it) }
                }
            }
        }
        ?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.account_section).take(1)

    val appearanceValue = when (themeMode) {
        SettingsRepository.THEME_LIGHT -> stringResource(R.string.theme_light)
        SettingsRepository.THEME_DARK -> stringResource(R.string.theme_dark)
        else -> stringResource(R.string.theme_system)
    }
    val timestampFormatter = rememberPaymentTimestampFormatter()
    val backupValue = if (backupLastMs > 0L) {
        timestampFormatter(backupLastMs)
    } else {
        stringResource(R.string.hub_backup_never)
    }
    val preferencesValue = if (budgetMinor > 0L) {
        stringResource(R.string.meta_pair, currency, MoneyUtils.format(budgetMinor, currency))
    } else {
        currency
    }
    val notificationsValue = stringResource(if (notifGranted) R.string.state_on else R.string.state_off)
    val alertsValue = stringResource(
        R.string.alerts_active_count,
        listOf(notifGranted, trialCountdown, autoSaveDrafts, unusedPrompt).count { it }
    )
    val securityValue = stringResource(
        if (appLockOn) R.string.security_biometric_value else R.string.state_off
    )
    val privacyValue = stringResource(R.string.privacy_encrypted_value)
    val cancelledMonthlyMinor = items.orEmpty()
        .filter { it.isCancelled && it.currencyCode == currency }
        .sumOf { SpendCalculator.monthlyEquivalent(it.copy(isActive = true)) }
    val cancelledValue = if (cancelledMonthlyMinor > 0L) {
        stringResource(
            R.string.cancelled_saved_pill_amount,
            MoneyUtils.format(cancelledMonthlyMinor, currency)
        )
    } else {
        stringResource(R.string.state_off)
    }
    val proBadge = stringResource(if (isPremium) R.string.pro_badge_active else R.string.pro_badge_free)
    val proBody = if (isPremium) {
        stringResource(R.string.premium_settings_active_body)
    } else {
        stringResource(R.string.premium_settings_free_body, FreePremiumManager.FREE_ITEM_LIMIT)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Layout.edge,
                end = Layout.edge,
                top = Spacing.sm,
                bottom = Spacing.xxl
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = StitchType.display(
                    size = 26.sp,
                    weight = FontWeight.ExtraBold,
                    lineHeight = 32.sp,
                    tracking = (-0.5).sp
                ),
                color = Stitch.ink
            )
            WhitePill(text = "v" + BuildConfig.VERSION_NAME, content = Stitch.slate)
        }

        ListRow(
            title = profileName ?: stringResource(R.string.account_section),
            subtitle = email ?: stringResource(R.string.not_signed_in),
            leadingContent = {
                if (email != null) {
                    Monogram(
                        text = profileInitials,
                        size = 44.dp,
                        container = Stitch.obsidian,
                        content = Stitch.card,
                        radius = 22.dp
                    )
                } else {
                    IconMonogram(
                        icon = AppIcons.User,
                        size = 44.dp,
                        container = Stitch.obsidian,
                        content = Stitch.slate,
                        iconSize = 20.dp
                    )
                }
            },
            showChevron = true,
            minHeight = 68.dp,
            onClick = onOpenAccount
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RenewalTheme.shapes.shape)
                .clickable(onClick = onOpenPremium)
        ) {
            MetalPassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconMonogram(
                        icon = Ms.Star,
                        size = 40.dp,
                        container = Stitch.card.copy(alpha = 0.10f),
                        content = Stitch.emeraldPill,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.renewals_pro_title),
                                style = StitchType.display(
                                    size = 15.sp,
                                    weight = FontWeight.Bold,
                                    lineHeight = 20.sp,
                                    tracking = (-0.1).sp
                                ),
                                color = Stitch.card
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Stitch.emeraldInk)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = proBadge.uppercase(),
                                    maxLines = 1,
                                    style = StitchType.sans(
                                        size = 10.sp,
                                        weight = FontWeight.Bold,
                                        lineHeight = 13.sp,
                                        tracking = 0.5.sp
                                    ),
                                    color = Stitch.card
                                )
                            }
                        }
                        
                        StitchBody(
                            modifier = Modifier.padding(top = 2.dp),
                            text = proBody,
                            size = 12.sp,
                            color = Stitch.card.copy(alpha = 0.70f),
                            tabular = true,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Ms.ChevronRight,
                        contentDescription = null,
                        tint = Stitch.card.copy(alpha = 0.70f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        SettingsGroupCard {
            ListRow(
                title = stringResource(R.string.settings_preferences_title),
                trailingText = preferencesValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.Tune,
                        container = Stitch.emeraldPill,
                        content = Stitch.emeraldInk,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenDefaults
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.notifications_section),
                trailingText = notificationsValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.Notifications,
                        container = Stitch.cobaltPill,
                        content = Stitch.cobaltInk,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenNotifications
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.settings_alerts_title),
                trailingText = alertsValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.Bolt,
                        container = Stitch.amberPill,
                        content = Stitch.amberInk,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenAlerts
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.appearance_label),
                trailingText = appearanceValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.Palette,
                        container = Stitch.canvas,
                        content = Stitch.ink,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenAppearance
            )
        }

        SettingsGroupCard {
            ListRow(
                title = stringResource(R.string.security_section),
                trailingText = securityValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.Fingerprint,
                        container = Stitch.canvas,
                        content = Stitch.ink,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenSecurity
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.backup_section),
                trailingText = backupValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.CloudDone,
                        container = Stitch.emeraldPill,
                        content = Stitch.emeraldInk,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenBackup
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.settings_privacy_title),
                trailingText = privacyValue,
                leadingContent = {
                    IconTile(
                        icon = Ms.ShieldLock,
                        container = Stitch.canvas,
                        content = Stitch.ink,
                        size = 36.dp
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenPrivacy
            )
        }

        SettingsGroupCard {
            ListRow(
                title = stringResource(R.string.saved_drafts_label),
                trailingText = draftCount.toString(),
                leadingContent = {
                    Icon(
                        imageVector = Ms.Drafts,
                        contentDescription = null,
                        tint = Stitch.slate,
                        modifier = Modifier.size(19.dp)
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenDrafts
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.home_cancelled_saved_title),
                trailingContent = {
                    Text(
                        text = cancelledValue,
                        style = StitchType.sans(
                            size = 12.sp,
                            weight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            tabular = true
                        ),
                        color = Stitch.emeraldInk
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Ms.Savings,
                        contentDescription = null,
                        tint = Stitch.emeraldInk,
                        modifier = Modifier.size(19.dp)
                    )
                },
                showChevron = true,
                titleMaxLines = 1,
                onClick = onOpenCancelled
            )
        }

        InfoBanner(
            text = stringResource(R.string.privacy_settings_body),
            icon = Ms.ShieldLock,
            modifier = Modifier.padding(top = Spacing.xs)
        )
        Text(
            text = if (isPremium) {
                stringResource(R.string.premium_footer_active)
            } else {
                stringResource(R.string.premium_footer_free, FreePremiumManager.FREE_ITEM_LIMIT)
            },
            style = RenewalTheme.typography.bodySmall,
            color = Stitch.slate,
            modifier = Modifier.padding(top = Spacing.xxs)
        )
    }
}

@Composable
fun SettingsAccountScreen(
    vm: AppViewModel,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
) {
    val authUser by vm.authUser.collectAsStateWithLifecycle()
    SettingsSubScaffold(
        title = stringResource(R.string.account_section),
        onBack = onBack
    ) {
        AppCard {
            var showLogout by remember { mutableStateOf(false) }
            val user = authUser
            if (user == null) {
                Text(
                    text = stringResource(R.string.not_signed_in),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.guest_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.auth_signin),
                    onClick = onSignIn,
                    style = AppButtonStyle.TONAL,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val profileName = user.email?.substringBefore("@")
                    ?.replace(Regex("[._-]+"), " ")
                    ?.split(" ")
                    ?.filter { it.isNotBlank() }
                    ?.let { parts ->
                        buildString {
                            parts.forEachIndexed { index, part ->
                                if (index > 0) append(' ')
                                append(part.replaceFirstChar { it.uppercase() })
                            }
                        }
                    }
                    ?.takeIf { it.isNotBlank() }
                val profileInitials = profileName
                    ?.split(" ")
                    ?.take(2)
                    ?.let { parts ->
                        buildString {
                            parts.forEach { part ->
                                part.firstOrNull()?.uppercase()?.let { append(it) }
                            }
                        }
                    }
                    ?.takeIf { it.isNotBlank() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Monogram(
                        text = profileInitials ?: stringResource(R.string.account_section).take(1),
                        size = 44.dp,
                        container = Stitch.obsidian,
                        content = Stitch.card,
                        radius = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profileName ?: stringResource(R.string.signed_in_label),
                            style = RenewalTheme.typography.titleSmall,
                            color = Stitch.ink,
                            maxLines = 1
                        )
                        Text(
                            text = user.email ?: stringResource(R.string.signed_in_label),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.slate,
                            maxLines = 1
                        )
                    }
                }
                if (vm.isStubAuth) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(R.string.demo_local_only),
                        style = RenewalTheme.typography.bodySmall,
                        color = Stitch.slate
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.sign_out),
                    onClick = { showLogout = true },
                    style = AppButtonStyle.OUTLINE,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showLogout) {
                    LogoutConfirmCard(
                        displayName = profileName ?: stringResource(R.string.account_section),
                        email = user.email ?: "",
                        onConfirm = {
                            showLogout = false
                            vm.signOut()
                        },
                        onDismiss = { showLogout = false }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsPremiumScreen(
    vm: AppViewModel,
    onOpenPaywall: () -> Unit,
    onOpenBilling: () -> Unit,
    onBack: () -> Unit,
) {
    val isPremium by vm.billing.isPremium.collectAsStateWithLifecycle()
    SettingsSubScaffold(
        title = stringResource(R.string.premium_section),
        onBack = onBack
    ) {
        MetalPassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Stitch.emeraldInk)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isPremium) R.string.pro_badge_active else R.string.pro_badge_free
                        ).uppercase(),
                        style = StitchType.sans(10.5.sp, FontWeight.Bold, lineHeight = 14.sp, tracking = 0.5.sp),
                        color = Stitch.card
                    )
                }
                Text(
                    text = stringResource(R.string.paywall_google_play_label),
                    style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 16.sp, tabular = true),
                    color = Stitch.card.copy(alpha = 0.70f)
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = if (isPremium) {
                    stringResource(R.string.premium_settings_active)
                } else {
                    stringResource(R.string.premium_settings_free)
                },
                style = StitchType.display(24.sp, FontWeight.ExtraBold, lineHeight = 30.sp, tracking = (-0.3).sp),
                color = Stitch.white
            )
            Spacer(Modifier.height(Spacing.xxs))
            StitchBody(
                text = if (isPremium) {
                    stringResource(R.string.premium_settings_active_body)
                } else {
                    stringResource(R.string.premium_settings_free_body, FreePremiumManager.FREE_ITEM_LIMIT)
                },
                size = 12.5.sp,
                color = Stitch.card.copy(alpha = 0.70f)
            )
        }
        AppCard {
            Text(
                text = if (isPremium) {
                    stringResource(R.string.premium_settings_active)
                } else {
                    stringResource(R.string.premium_settings_free)
                },
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = if (isPremium) {
                    stringResource(R.string.premium_settings_active_body)
                } else {
                    stringResource(R.string.premium_settings_free_body, FreePremiumManager.FREE_ITEM_LIMIT)
                },
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            AppButton(
                label = if (isPremium) {
                    stringResource(R.string.billing_section)
                } else {
                    stringResource(R.string.billing_open_plans)
                },
                onClick = { if (isPremium) onOpenBilling() else onOpenPaywall() },
                style = if (isPremium) AppButtonStyle.OUTLINE else AppButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SettingsSecurityScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val appLockOn by vm.appLockEnabled.collectAsStateWithLifecycle()
    val pinHash by vm.pinHash.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val biometric = remember(context) { biometricAvailability(context) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinErrorRes by remember { mutableStateOf<Int?>(null) }
    var securityStatus by remember { mutableStateOf<String?>(null) }
    val appLockOnMsg = stringResource(R.string.status_app_lock_on)

    SettingsSubScaffold(
        title = stringResource(R.string.security_section),
        onBack = onBack
    ) {
        AppCard {
            SwitchRow(
                title = stringResource(R.string.lock_settings_title),
                subtitle = if (appLockOn) {
                    stringResource(R.string.lock_settings_on)
                } else {
                    stringResource(R.string.lock_settings_off)
                },
                checked = appLockOn,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        pin = ""
                        pinConfirm = ""
                        pinErrorRes = null
                        showPinDialog = true
                    } else {
                        vm.setAppLockWithPin(false, null)
                    }
                },
                icon = Ms.Lock
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = when (biometric) {
                    BiometricAvailability.AVAILABLE -> stringResource(R.string.lock_bio_available)
                    BiometricAvailability.NO_HARDWARE -> stringResource(R.string.lock_bio_no_hw)
                    BiometricAvailability.NONE_ENROLLED -> stringResource(R.string.lock_bio_none)
                    else -> stringResource(R.string.lock_bio_unavailable)
                },
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            if (appLockOn && pinHash.isNotBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.lock_pinned_fallback),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
            securityStatus?.let { text ->
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = text,
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.emeraldInk
                )
            }
        }
    }

    if (showPinDialog) {
        AppDialog(
            title = stringResource(R.string.lock_pin_dialog_title),
            body = stringResource(R.string.lock_pin_dialog_body),
            confirmLabel = stringResource(R.string.lock_turn_on),
            onConfirm = {
                when {
                    !PinHasher.isValidPinFormat(pin) -> pinErrorRes = R.string.lock_pin_invalid
                    pin != pinConfirm -> pinErrorRes = R.string.lock_pin_mismatch
                    else -> {
                        vm.setAppLockWithPin(true, pin)
                        showPinDialog = false
                        securityStatus = appLockOnMsg
                    }
                }
            },
            onDismiss = { showPinDialog = false },
            dismissLabel = stringResource(R.string.lock_cancel),
            icon = Ms.Fingerprint,
            extraContent = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AppTextField(
                        value = pin,
                        onValueChange = { value -> pin = value.filter { it.isDigit() }.take(8) },
                        label = stringResource(R.string.lock_pin_label),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    AppTextField(
                        value = pinConfirm,
                        onValueChange = { value -> pinConfirm = value.filter { it.isDigit() }.take(8) },
                        label = stringResource(R.string.lock_pin_confirm),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    pinErrorRes?.let { res ->
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(res),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.crimsonInk
                        )
                    }
                }
            }
        )
    }
}

@Composable
fun SettingsAppearanceScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val themeMode by vm.settings.themeMode.collectAsStateWithLifecycle(
        initialValue = SettingsRepository.THEME_SYSTEM
    )
    val appThemeKey by vm.settings.appThemeKey.collectAsStateWithLifecycle(initialValue = ThemeKey.SAGE.key)
    val accentKey by vm.settings.accentKey.collectAsStateWithLifecycle(initialValue = AccentKey.DEFAULT.key)
    val surfaceEffectKey by vm.settings.surfaceEffectKey.collectAsStateWithLifecycle(initialValue = EFFECT_GLASS_KEY)
    val dynamicColorEnabled by vm.settings.dynamicColorEnabled.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()

    val selectedTheme = remember(appThemeKey) { ThemeKey.fromKey(appThemeKey) }
    val selectedAccent = remember(accentKey) { AccentKey.fromKey(accentKey) }
    val selectedEffectKey = remember(surfaceEffectKey) { normalizedEffectKey(surfaceEffectKey) }
    val treatment = surfaceTreatmentFor(selectedEffectKey)
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    SettingsSubScaffold(
        title = stringResource(R.string.appearance_label),
        onBack = onBack
    ) {
        AppCard {
            Text(
                text = stringResource(R.string.appearance_label),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.theme_settings_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            val modes = listOf(
                SettingsRepository.THEME_SYSTEM,
                SettingsRepository.THEME_LIGHT,
                SettingsRepository.THEME_DARK
            )
            AppSegmentedControl(
                options = listOf(
                    stringResource(R.string.theme_system),
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark)
                ),
                selectedIndex = modes.indexOf(themeMode).coerceAtLeast(0),
                onSelect = { index -> scope.launch { vm.settings.setThemeMode(modes[index]) } },
                modifier = Modifier.fillMaxWidth()
            )
        }

        AppCard {
            SwitchRow(
                title = stringResource(R.string.dynamic_color_title),
                subtitle = stringResource(
                    if (dynamicColorSupported) R.string.dynamic_color_hint else R.string.dynamic_color_unavailable
                ),
                checked = dynamicColorEnabled && dynamicColorSupported,
                onCheckedChange = { enabled ->
                    if (dynamicColorSupported) {
                        scope.launch { vm.settings.setDynamicColorEnabled(enabled) }
                    }
                },
                icon = AppIcons.Palette,
                enabled = dynamicColorSupported
            )
        }

        AppCard {
            Text(
                text = stringResource(R.string.theme_palette_label),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.theme_palette_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(themeHintRes(selectedTheme)),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.emeraldInk
            )
            Spacer(Modifier.height(Spacing.sm))
            val pairs = ThemeKey.entries.chunked(2)
            pairs.forEachIndexed { index, pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    pair.forEach { theme ->
                        ThemeChoiceCard(
                            theme = theme,
                            selected = theme == selectedTheme,
                            accent = selectedAccent,
                            onClick = { scope.launch { vm.settings.setAppThemeKey(theme.key) } },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                if (index != pairs.lastIndex) Spacer(Modifier.height(Spacing.sm))
            }
        }

        AppCard {
            Text(
                text = stringResource(R.string.accent_label),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.accent_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                AccentKey.entries.forEach { accent ->
                    AccentSwatch(
                        accent = accent,
                        theme = selectedTheme,
                        selected = accent == selectedAccent,
                        onClick = { scope.launch { vm.settings.setAccentKey(accent.key) } }
                    )
                }
            }
        }

        AppCard {
            Text(
                text = stringResource(R.string.surface_treatment_label),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.surface_treatment_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            AppSegmentedControl(
                options = listOf(
                    stringResource(R.string.surface_treatment_standard),
                    stringResource(R.string.surface_treatment_glass)
                ),
                selectedIndex = if (treatment == SurfaceTreatment.STANDARD) 0 else 1,
                onSelect = { index ->
                    val targetTreatment = if (index == 0) SurfaceTreatment.STANDARD else SurfaceTreatment.GLASS_CHROME
                    if (targetTreatment != treatment) {
                        val targetKey = if (targetTreatment == SurfaceTreatment.STANDARD) {
                            EFFECT_STANDARD_KEY
                        } else {
                            EFFECT_GLASS_KEY
                        }
                        scope.launch { vm.settings.setSurfaceEffectKey(targetKey) }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(
                    if (treatment == SurfaceTreatment.STANDARD) {
                        R.string.surface_treatment_standard_hint
                    } else {
                        R.string.surface_treatment_glass_hint
                    }
                ),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.emeraldInk
            )
        }

        AppCard {
            Text(
                text = stringResource(R.string.surface_effect_label),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.surface_effect_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(effectHintRes(selectedEffectKey)),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.emeraldInk
            )
            Spacer(Modifier.height(Spacing.sm))
            val pairs = SETTINGS_EFFECT_KEYS.chunked(2)
            pairs.forEachIndexed { index, pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    pair.forEach { effectKey ->
                        SurfaceEffectChoiceCard(
                            effectKey = effectKey,
                            selected = effectKey == selectedEffectKey,
                            onClick = { scope.launch { vm.settings.setSurfaceEffectKey(effectKey) } },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                if (index != pairs.lastIndex) Spacer(Modifier.height(Spacing.sm))
            }
        }
    }
}

@Composable
fun SettingsDefaultsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val currency by vm.settings.currencyCode.collectAsStateWithLifecycle(
        initialValue = MoneyUtils.defaultCurrencyCode()
    )
    val monthlyBudgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val lead by vm.settings.defaultLeadDays.collectAsStateWithLifecycle(initialValue = 2)
    val unusedDays by vm.settings.unusedCheckDays.collectAsStateWithLifecycle(initialValue = 30)
    val weekStartMonday by vm.settings.weekStartMonday.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()

    var leadStatus by remember { mutableStateOf<String?>(null) }
    var budgetStatus by remember { mutableStateOf<String?>(null) }
    var budgetDraft by remember(monthlyBudgetMinor) {
        mutableStateOf(if (monthlyBudgetMinor > 0L) MoneyUtils.minorToText(monthlyBudgetMinor) else "")
    }
    var budgetError by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var currencyQuery by remember { mutableStateOf("") }

    val leadSavedMsg = stringResource(R.string.status_lead_saved)
    val budgetSavedMsg = stringResource(R.string.budget_saved)
    val budgetInvalidMsg = stringResource(R.string.budget_invalid)
    val unusedOptions = listOf(30, 45, 60)

    SettingsSubScaffold(
        title = stringResource(R.string.settings_preferences_title),
        onBack = onBack
    ) {
        SettingsSectionHeader(text = stringResource(R.string.settings_currency_budget_header))
        SettingsGroupCard {
            ListRow(
                title = stringResource(R.string.default_currency_label),
                subtitle = stringResource(R.string.currency_hint),
                trailingText = currency,
                leadingContent = {
                    IconTile(
                        icon = Ms.CreditCard,
                        container = Stitch.emeraldPill,
                        content = Stitch.emeraldInk,
                        size = 36.dp
                    )
                },
                showChevron = true,
                onClick = { showCurrencyPicker = true }
            )
            SettingsDivider()
            Column(
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.budget_section),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.budget_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
                Spacer(Modifier.height(Spacing.xs))
                AppTextField(
                    value = budgetDraft,
                    onValueChange = { text ->
                        budgetDraft = text.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12)
                        budgetError = false
                    },
                    label = stringResource(R.string.budget_amount_label),
                    placeholder = "0.00",
                    isError = budgetError,
                    supportingText = if (budgetError) {
                        budgetInvalidMsg
                    } else {
                        stringResource(R.string.budget_amount_hint)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.xs))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    AppButton(
                        label = stringResource(R.string.budget_save),
                        onClick = {
                            val parsed = if (budgetDraft.isBlank()) 0L else MoneyUtils.parseToMinor(budgetDraft)
                            if (parsed == null || parsed < 0L || parsed > SettingsRepository.MAX_MONTHLY_BUDGET_MINOR) {
                                budgetError = true
                            } else {
                                budgetError = false
                                scope.launch {
                                    vm.settings.setMonthlyBudgetMinor(parsed)
                                    budgetStatus = budgetSavedMsg
                                }
                            }
                        },
                        style = AppButtonStyle.TONAL,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AppButton(
                        label = stringResource(R.string.budget_clear),
                        onClick = {
                            budgetDraft = ""
                            budgetError = false
                            scope.launch {
                                vm.settings.setMonthlyBudgetMinor(0L)
                                budgetStatus = budgetSavedMsg
                            }
                        },
                        style = AppButtonStyle.OUTLINE,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                budgetStatus?.let { text ->
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = text,
                        style = RenewalTheme.typography.bodySmall,
                        color = Stitch.emeraldInk
                    )
                }
            }
        }

        SettingsSectionHeader(text = stringResource(R.string.settings_tracking_defaults_header))
        SettingsGroupCard {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.default_reminder_label),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.lead_picker_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
                Spacer(Modifier.height(Spacing.sm))
                SingleLeadDaysPicker(
                    value = lead,
                    onValueChange = { days ->
                        scope.launch {
                            vm.settings.setDefaultLeadDays(days)
                            leadStatus = leadSavedMsg
                        }
                    }
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = if (lead == 0) {
                        stringResource(R.string.lead_preview_today)
                    } else {
                        pluralStringResource(R.plurals.lead_preview_days, lead, lead)
                    },
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
                leadStatus?.let { text ->
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = text,
                        style = RenewalTheme.typography.bodySmall,
                        color = Stitch.emeraldInk
                    )
                }
            }
            SettingsDivider()
            SettingsSelectRow(
                title = stringResource(R.string.settings_unused_checks_label),
                value = pluralStringResource(R.plurals.days_count, unusedDays, unusedDays),
                onClick = {
                    val next = unusedOptions[
                        (unusedOptions.indexOf(unusedDays).coerceAtLeast(0) + 1) % unusedOptions.size
                    ]
                    scope.launch { vm.settings.setUnusedCheckDays(next) }
                }
            )
            SettingsDivider()
            SettingsSelectRow(
                title = stringResource(R.string.settings_week_start_label),
                value = stringResource(
                    if (weekStartMonday) R.string.settings_week_start_monday
                    else R.string.settings_week_start_sunday
                ),
                onClick = {
                    scope.launch { vm.settings.setWeekStartMonday(!weekStartMonday) }
                }
            )
        }
    }

    if (showCurrencyPicker) {
        AppDialog(
            title = stringResource(R.string.default_currency_label),
            body = stringResource(R.string.currency_hint),
            confirmLabel = stringResource(R.string.cancel_label),
            onConfirm = { showCurrencyPicker = false },
            onDismiss = { showCurrencyPicker = false },
            icon = Ms.CreditCard,
            extraContent = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SearchField(
                        value = currencyQuery,
                        onValueChange = { currencyQuery = it },
                        placeholder = stringResource(R.string.search_services_hint),
                        modifier = Modifier.fillMaxWidth(),
                        clearDescription = stringResource(R.string.bulk_clear_selection)
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    CURRENCIES
                        .filter { currencyQuery.isBlank() || it.contains(currencyQuery.trim(), ignoreCase = true) }
                        .forEach { code ->
                            ListRow(
                                title = code,
                                leadingIcon = Ms.CreditCard,
                                showChevron = code == currency,
                                onClick = {
                                    scope.launch { vm.settings.setCurrency(code) }
                                    showCurrencyPicker = false
                                }
                            )
                        }
                }
            }
        )
    }
}

@Composable
fun SettingsNotificationsScreen(
    vm: AppViewModel,
    onOpenDrafts: () -> Unit,
    onBack: () -> Unit,
) {
    val draftCount by vm.pendingDraftCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
    }
    var detectionGranted by remember { mutableStateOf(false) }
    var permissionStatus by remember { mutableStateOf<String?>(null) }

    fun refreshPermissions() {
        notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        detectionGranted = NotificationAccess.isEnabled(context)
    }

    DisposableEffect(lifecycleOwner) {
        refreshPermissions()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifAllowedMsg = stringResource(R.string.status_notif_allowed)
    val notifDeniedMsg = stringResource(R.string.status_notif_denied)
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
        permissionStatus = if (granted) notifAllowedMsg else notifDeniedMsg
    }

    SettingsSubScaffold(
        title = stringResource(R.string.notifications_section),
        onBack = onBack
    ) {
        AppCard {
            ListRow(
                title = stringResource(if (notifGranted) R.string.allowed_label else R.string.denied_label),
                subtitle = stringResource(
                    if (notifGranted) R.string.reminders_9am_body else R.string.banners_only_body
                ),
                leadingIcon = if (notifGranted) Ms.Notifications else Ms.NotificationsOff,
                trailingContent = if (notifGranted) {
                    { GrantedCheck() }
                } else {
                    null
                }
            )
            Spacer(Modifier.height(Spacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                AppButton(
                    label = stringResource(R.string.allow_notifications),
                    onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    style = AppButtonStyle.TONAL,
                    compact = true
                )
                AppButton(
                    label = stringResource(R.string.open_settings_action),
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                        )
                    },
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
            }
            permissionStatus?.let { text ->
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = text,
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
            Spacer(Modifier.height(Spacing.lg))
            ListRow(
                title = stringResource(if (detectionGranted) R.string.allowed_label else R.string.paused_label),
                subtitle = stringResource(
                    if (detectionGranted) R.string.detection_on_body else R.string.detection_off_body
                ),
                leadingIcon = AppIcons.Scan,
                trailingContent = if (detectionGranted) {
                    { GrantedCheck() }
                } else {
                    null
                }
            )
            Spacer(Modifier.height(Spacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                AppButton(
                    label = stringResource(R.string.allow_detection),
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        } catch (_: Exception) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            } catch (_: Exception) {
                                // No settings surface available on this device.
                            }
                        }
                    },
                    style = AppButtonStyle.TONAL,
                    compact = true
                )
                AppButton(
                    label = stringResource(R.string.check_again),
                    onClick = { detectionGranted = NotificationAccess.isEnabled(context) },
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
            }
            if (draftCount > 0) {
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = pluralStringResource(R.plurals.subscriptions_detected_count, draftCount, draftCount),
                    onClick = onOpenDrafts,
                    style = AppButtonStyle.OUTLINE,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun SettingsBackupScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val customTemplates by vm.templates.collectAsStateWithLifecycle()
    val scheduledBackupEnabled by vm.settings.scheduledBackupEnabled.collectAsStateWithLifecycle(initialValue = false)
    val backupIntervalDays by vm.settings.backupIntervalDays.collectAsStateWithLifecycle(initialValue = 7)
    val backupLastMs by vm.settings.backupLastEpochMs.collectAsStateWithLifecycle(initialValue = 0L)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backupConfiguration = LocalConfiguration.current
    val backupLocale = remember(backupConfiguration) {
        ConfigurationCompat.getLocales(backupConfiguration).get(0) ?: Locale.ROOT
    }
    val backupIs24Hour = remember { AndroidDateFormat.is24HourFormat(context) }
    val formatPaymentTime = rememberPaymentTimestampFormatter()
    var pendingImport by remember { mutableStateOf<AppViewModel.ImportPreview?>(null) }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    val backupExportedMsg = stringResource(R.string.status_backup_exported, items.size)
    val csvExportedMsg = stringResource(R.string.status_csv_exported, items.size)
    val excelExportedMsg = stringResource(R.string.msg_excel_exported)
    val importCompleteMsg = stringResource(R.string.status_import_complete)
    val exportFailedMsg = stringResource(R.string.status_export_failed)
    val importFailedMsg = stringResource(R.string.status_import_failed)
    val fileEmptyMsg = stringResource(R.string.status_file_empty)
    val localBackupSavedMsg = stringResource(R.string.status_local_backup_saved)

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val json = vm.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(json.toByteArray()) }
                    ?: error("Cannot open output stream")
                backupStatus = backupExportedMsg
            }.onFailure { backupStatus = exportFailedMsg }
        }
    }
    val createCsvDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val csv = vm.exportCsv()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(csv.toByteArray()) }
                    ?: error("Cannot open output stream")
                backupStatus = csvExportedMsg
            }.onFailure { backupStatus = exportFailedMsg }
        }
    }
    val createExcelDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(com.app.myapplication.domain.ExcelExport.MIME_TYPE)
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val bytes = vm.exportExcel()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                    ?: error("Cannot open output stream")
                backupStatus = excelExportedMsg
            }.onFailure { backupStatus = exportFailedMsg }
        }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                if (text.isNullOrBlank()) {
                    backupStatus = fileEmptyMsg
                } else {
                    vm.buildImportPreview(text).fold(
                        onSuccess = { preview -> pendingImport = preview },
                        onFailure = { backupStatus = importFailedMsg }
                    )
                }
            }.onFailure { backupStatus = importFailedMsg }
        }
    }

    SettingsSubScaffold(
        title = stringResource(R.string.backup_section),
        onBack = onBack
    ) {
        AppCard {
            Text(
                text = stringResource(R.string.backup_hint),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                AppButton(
                    label = stringResource(R.string.export_backup),
                    onClick = { createDoc.launch("renewal-tracker-backup.json") },
                    style = AppButtonStyle.TONAL,
                    modifier = Modifier.fillMaxWidth()
                )
                AppButton(
                    label = stringResource(R.string.import_backup),
                    onClick = { openDoc.launch(arrayOf("application/json", "text/plain")) },
                    style = AppButtonStyle.OUTLINE,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                AppButton(
                    label = stringResource(R.string.csv_export_action),
                    onClick = { createCsvDoc.launch("renewals.csv") },
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.FileSpreadsheet,
                    modifier = Modifier.fillMaxWidth()
                )
                AppButton(
                    label = stringResource(R.string.excel_export_action),
                    onClick = { createExcelDoc.launch("renewals-report.xlsx") },
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.FileSpreadsheet,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            backupStatus?.let { text ->
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = text,
                    style = RenewalTheme.typography.bodyMedium,
                    color = Stitch.ink
                )
            }
        }

        AppCard {
            SwitchRow(
                title = stringResource(R.string.scheduled_backup_title),
                subtitle = stringResource(R.string.scheduled_backup_subtitle),
                checked = scheduledBackupEnabled,
                onCheckedChange = { vm.setScheduledBackup(it) },
                icon = AppIcons.Shield
            )
            if (scheduledBackupEnabled) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.backup_interval_label),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink
                )
                Spacer(Modifier.height(Spacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    listOf(1, 3, 7, 14, 30).forEach { days ->
                        AppFilterChip(
                            label = when (days) {
                                1 -> stringResource(R.string.backup_interval_daily)
                                7 -> stringResource(R.string.backup_interval_weekly)
                                30 -> stringResource(R.string.backup_interval_monthly)
                                else -> pluralStringResource(R.plurals.backup_interval_days, days, days)
                            },
                            selected = backupIntervalDays == days,
                            onClick = { vm.setBackupIntervalDays(days) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = if (backupLastMs > 0L) {
                    stringResource(R.string.backup_last_run, formatPaymentTime(backupLastMs))
                } else {
                    stringResource(R.string.backup_never_run)
                },
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.xs))
            AppButton(
                label = stringResource(R.string.backup_now_action),
                onClick = {
                    vm.backupNowLocal { ok ->
                        backupStatus = if (ok) localBackupSavedMsg else exportFailedMsg
                    }
                },
                style = AppButtonStyle.TONAL,
                icon = AppIcons.Download,
                modifier = Modifier.fillMaxWidth()
            )
            if (backupLastMs > 0L) {
                Spacer(Modifier.height(Spacing.xs))
                AppButton(
                    label = stringResource(R.string.restore_local_action),
                    onClick = {
                        scope.launch {
                            val latestJson = withContext(Dispatchers.IO) {
                                LocalBackupStore.list(context).firstOrNull()?.let { latest ->
                                    runCatching { LocalBackupStore.readText(latest.file) }.getOrNull()
                                }
                            }
                            if (latestJson == null) {
                                backupStatus = importFailedMsg
                            } else {
                                vm.buildImportPreview(latestJson).fold(
                                    onSuccess = { preview -> pendingImport = preview },
                                    onFailure = { backupStatus = importFailedMsg }
                                )
                            }
                        }
                    },
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.Undo,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.backup_local_hint),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
        }

        AppCard {
            Text(
                text = stringResource(R.string.custom_templates_title),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.custom_templates_hint),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.sm))
            if (customTemplates.isEmpty()) {
                Text(
                    text = stringResource(R.string.custom_templates_empty),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            } else {
                customTemplates.forEachIndexed { index, template ->
                    val costPart = if (template.costMinor > 0L) {
                        MoneyUtils.format(template.costMinor, template.currencyCode)
                    } else {
                        null
                    }
                    val meta = joinedMeta(
                        listOfNotNull(
                            categoryLabel(template.category),
                            recurrenceLabel(template.recurrence),
                            costPart,
                            ReminderPlan.formatTime(
                                template.reminderTimeMinutes,
                                backupIs24Hour,
                                backupLocale
                            )
                        )
                    )
                    ListRow(
                        title = template.name,
                        subtitle = meta,
                        titleMaxLines = Int.MAX_VALUE,
                        subtitleMaxLines = Int.MAX_VALUE,
                        trailingContent = {
                            AppButton(
                                label = stringResource(R.string.delete_label),
                                onClick = { vm.deleteTemplate(template.id) },
                                style = AppButtonStyle.TEXT,
                                compact = true
                            )
                        }
                    )
                    if (index != customTemplates.lastIndex) {
                        HorizontalDivider(
                            thickness = Layout.hairline,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }

    pendingImport?.let { preview ->
        val parsed = preview.parsed
        val summaryLines = buildList {
            add(stringResource(R.string.import_preview_new, preview.newCount))
            add(stringResource(R.string.import_preview_duplicates, preview.duplicateCount))
            add(stringResource(R.string.import_preview_payments, parsed.payments.size))
            add(stringResource(R.string.import_preview_templates, parsed.templates.size))
            if (parsed.skipped > 0) add(stringResource(R.string.import_preview_skipped, parsed.skipped))
            if (parsed.settings != null) add(stringResource(R.string.import_preview_settings))
        }
        fun applyImport(replace: Boolean) {
            vm.applyImport(preview, replace) { ok ->
                backupStatus = if (ok) importCompleteMsg else importFailedMsg
                pendingImport = null
            }
        }
        AppDialog(
            title = stringResource(R.string.import_preview_title),
            body = stringResource(R.string.import_preview_hint),
            confirmLabel = stringResource(R.string.import_merge_action),
            onConfirm = { applyImport(false) },
            onDismiss = { pendingImport = null },
            dismissLabel = stringResource(R.string.cancel_label),
            icon = AppIcons.Upload,
            extraContent = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
                ) {
                    summaryLines.forEach { line ->
                        Text(
                            text = line,
                            style = RenewalTheme.typography.bodyMedium,
                            color = Stitch.ink
                        )
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    AppButton(
                        label = stringResource(R.string.import_replace_action),
                        onClick = { applyImport(true) },
                        style = AppButtonStyle.DANGER,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }
}

@Composable
fun SettingsAlertsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }
    DisposableEffect(lifecycleOwner) {
        fun refresh() {
            notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val trialCountdown by vm.settings.trialCountdownEnabled.collectAsStateWithLifecycle(initialValue = true)
    val autoSaveDrafts by vm.settings.autoSaveDraftsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val unusedPrompt by vm.settings.unusedCheckPromptEnabled.collectAsStateWithLifecycle(initialValue = true)
    val capWarning by vm.settings.capWarningPercent.collectAsStateWithLifecycle(initialValue = 80)
    val capOptions = listOf(80, 90, 100)

    SettingsSubScaffold(
        title = stringResource(R.string.settings_alerts_title),
        onBack = onBack
    ) {
        SettingsSectionHeader(text = stringResource(R.string.settings_alerts_reminders_header))
        SettingsGroupCard {
            SwitchRow(
                title = stringResource(R.string.settings_alerts_renewal_reminders),
                subtitle = null,
                checked = notifGranted,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                        )
                    }
                }
            )
            SettingsDivider()
            SwitchRow(
                title = stringResource(R.string.settings_alerts_trial_countdown),
                subtitle = stringResource(R.string.settings_alerts_trial_countdown_hint),
                checked = trialCountdown,
                onCheckedChange = { enabled ->
                    scope.launch { vm.settings.setTrialCountdownEnabled(enabled) }
                }
            )
            SettingsDivider()
            SettingsSelectRow(
                title = stringResource(R.string.settings_alerts_cap_warning),
                value = stringResource(R.string.settings_alerts_cap_at, capWarning),
                onClick = {
                    val next = capOptions[(capOptions.indexOf(capWarning).coerceAtLeast(0) + 1) % capOptions.size]
                    scope.launch { vm.settings.setCapWarningPercent(next) }
                }
            )
        }
        SettingsSectionHeader(text = stringResource(R.string.settings_alerts_automation_header))
        SettingsGroupCard {
            SwitchRow(
                title = stringResource(R.string.settings_alerts_auto_save_drafts),
                subtitle = null,
                checked = autoSaveDrafts,
                onCheckedChange = { enabled ->
                    scope.launch { vm.settings.setAutoSaveDraftsEnabled(enabled) }
                }
            )
            SettingsDivider()
            SwitchRow(
                title = stringResource(R.string.settings_alerts_unused_prompt),
                subtitle = null,
                checked = unusedPrompt,
                onCheckedChange = { enabled ->
                    scope.launch { vm.settings.setUnusedCheckPromptEnabled(enabled) }
                }
            )
        }
    }
}

@Composable
fun SettingsPrivacyScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val crashDiagnostics by vm.settings.crashDiagnosticsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val items by vm.items.collectAsStateWithLifecycle()
    var showEraseDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val jsonExportedMsg = stringResource(R.string.status_backup_exported, items.size)
    val csvExportedMsg = stringResource(R.string.status_csv_exported, items.size)
    val exportFailedMsg = stringResource(R.string.status_export_failed)
    val erasedMsg = stringResource(R.string.status_local_data_erased)

    val createJsonDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val json = vm.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(json.toByteArray()) }
                    ?: error("Cannot open output stream")
                statusMessage = jsonExportedMsg
            }.onFailure { statusMessage = exportFailedMsg }
        }
    }
    val createCsvDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val csv = vm.exportCsv()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(csv.toByteArray()) }
                    ?: error("Cannot open output stream")
                statusMessage = csvExportedMsg
            }.onFailure { statusMessage = exportFailedMsg }
        }
    }

    SettingsSubScaffold(
        title = stringResource(R.string.settings_privacy_title),
        onBack = onBack
    ) {
        SettingsGroupCard {
            SettingsValueRow(
                title = stringResource(R.string.settings_privacy_encryption),
                value = stringResource(R.string.settings_privacy_encryption_value),
                valueColor = Stitch.emeraldInk
            )
            SettingsDivider()
            SwitchRow(
                title = stringResource(R.string.settings_privacy_crash),
                subtitle = stringResource(R.string.settings_privacy_crash_hint),
                checked = crashDiagnostics,
                onCheckedChange = { enabled ->
                    scope.launch { vm.settings.setCrashDiagnosticsEnabled(enabled) }
                }
            )
        }
        SettingsSectionHeader(text = stringResource(R.string.settings_privacy_data_header))
        SettingsGroupCard {
            ListRow(
                title = stringResource(R.string.settings_privacy_export_json),
                onClick = { createJsonDoc.launch("renewals-data.json") }
            )
            SettingsDivider()
            ListRow(
                title = stringResource(R.string.settings_privacy_export_csv),
                onClick = { createCsvDoc.launch("renewals-ledger.csv") }
            )
            SettingsDivider()
            StitchSettingRow(
                title = stringResource(R.string.settings_privacy_erase),
                titleColor = Stitch.crimsonInk,
                container = androidx.compose.ui.graphics.Color.Transparent,
                shape = RenewalTheme.shapes.rowShape(2, 3),
                horizontalPadding = 16.dp,
                verticalPadding = 14.dp,
                onClick = { showEraseDialog = true }
            )
        }
        statusMessage?.let { message ->
            InfoBanner(
                text = message,
                icon = Ms.CheckCircle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showEraseDialog) {
        AppDialog(
            title = stringResource(R.string.settings_privacy_erase_title),
            body = stringResource(R.string.settings_privacy_erase_body),
            confirmLabel = stringResource(R.string.settings_privacy_erase_confirm),
            onConfirm = {
                showEraseDialog = false
                scope.launch {
                    runCatching { vm.repo.eraseAllLocalData() }
                        .onSuccess { statusMessage = erasedMsg }
                        .onFailure { statusMessage = exportFailedMsg }
                }
            },
            onDismiss = { showEraseDialog = false },
            dismissLabel = stringResource(R.string.cancel_label),
            icon = Ms.Delete
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp, tracking = 0.8.sp),
        color = Stitch.slate,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsSelectRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Layout.primaryControl)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = StitchType.display(14.sp, FontWeight.Bold, lineHeight = 18.sp, tracking = (-0.1).sp),
            color = Stitch.ink,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Stitch.canvas)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = value,
                style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp, tabular = true),
                color = Stitch.ink,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = Stitch.slate
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Layout.primaryControl)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = StitchType.display(14.sp, FontWeight.Bold, lineHeight = 18.sp, tracking = (-0.1).sp),
            color = Stitch.ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp, tabular = true),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppTopBar(
            title = title,
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label)
        )
        Column(
            modifier = Modifier
                .widthIn(max = 412.dp)
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Layout.edge,
                    end = Layout.edge,
                    top = Spacing.xs,
                    bottom = Spacing.xxl
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            content = content
        )
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    AppCard(
        contentPadding = PaddingValues(vertical = Spacing.xxs),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = Spacing.md),
        thickness = Layout.hairline,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SingleLeadDaysPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = (listOf(0, 1, 2, 3, 5, 7, 14, 30) + value.coerceIn(0, 30)).distinct().sorted()
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        presets.forEach { days ->
            AppFilterChip(
                label = if (days == 0) {
                    stringResource(R.string.lead_on_day)
                } else {
                    pluralStringResource(R.plurals.days_count, days, days)
                },
                selected = days == value,
                onClick = { onValueChange(days) }
            )
        }
    }
}

@Composable
private fun GrantedCheck() {
    Icon(
        imageVector = AppIcons.Check,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp)
    )
}

@Composable
private fun joinedMeta(parts: List<String>): String = when (parts.size) {
    0 -> ""
    1 -> parts[0]
    2 -> stringResource(R.string.meta_pair, parts[0], parts[1])
    3 -> stringResource(
        R.string.meta_pair,
        stringResource(R.string.meta_pair, parts[0], parts[1]),
        parts[2]
    )
    else -> stringResource(
        R.string.meta_pair,
        stringResource(R.string.meta_pair, parts[0], parts[1]),
        stringResource(R.string.meta_pair, parts[2], parts[3])
    )
}

@Composable
private fun ThemeChoiceCard(
    theme: ThemeKey,
    selected: Boolean,
    accent: AccentKey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val light = remember(theme, accent) { resolveRenewalColors(theme, accent, false) }
    val dark = remember(theme, accent) { resolveRenewalColors(theme, accent, true) }
    AppCard(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        containerColor = if (selected) colors.surfaceContainerHigh else colors.surface,
        contentPadding = PaddingValues(Spacing.sm),
        border = BorderStroke(
            width = if (selected) Layout.hairline * 2f else Layout.hairline,
            color = if (selected) colors.primary else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
        ) {
            ThemePreviewHalf(light, Modifier.weight(1f))
            ThemePreviewHalf(dark, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(themeNameRes(theme)),
                style = RenewalTheme.typography.labelMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (selected) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = stringResource(themeHintRes(theme)),
                style = RenewalTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ThemePreviewHalf(colors: RenewalColors, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Layout.primaryControl)
            .clip(RenewalTheme.shapes.shape)
            .background(colors.background.toColor())
            .padding(Spacing.xs)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.primary.toColor())
            )
            Spacer(Modifier.height(Spacing.xxs))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(Spacing.xxs)
                    .clip(RenewalTheme.shapes.pillShape)
                    .background(colors.primaryContainer.toColor())
            )
            Spacer(Modifier.height(Spacing.xxs))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(Spacing.xxs)
                    .clip(RenewalTheme.shapes.pillShape)
                    .background(colors.onSurfaceVariant.toColor().copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    accent: AccentKey,
    theme: ThemeKey,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val resolved = remember(theme, accent) { resolveRenewalColors(theme, accent, false) }
    val swatch = resolved.primary.toColor()
    val checkTint = resolved.onPrimary.toColor()
    val haptics = RenewalTheme.haptics
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clip(RenewalTheme.shapes.shape)
            .semantics { this.selected = selected }
            .clickable {
                haptics.perform(HapticSemantic.Selection)
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.size(Layout.touchTarget),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                        width = if (selected) Layout.hairline * 2f else Layout.hairline,
                        color = if (selected) colors.onSurface else colors.outlineVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = checkTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Text(
            text = stringResource(accentNameRes(accent)),
            style = RenewalTheme.typography.labelSmall,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SurfaceEffectChoiceCard(
    effectKey: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    AppCard(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        containerColor = if (selected) colors.surfaceContainerHigh else colors.surface,
        contentPadding = PaddingValues(Spacing.sm),
        border = BorderStroke(
            width = if (selected) Layout.hairline * 2f else Layout.hairline,
            color = if (selected) colors.primary else colors.outlineVariant
        )
    ) {
        SurfaceEffectPreview(effectKey)
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(effectNameRes(effectKey)),
                style = RenewalTheme.typography.labelMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(effectHintRes(effectKey)),
            style = RenewalTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun SurfaceEffectPreview(effectKey: String, modifier: Modifier = Modifier) {
    val colors = RenewalTheme.colors
    val shape = RenewalTheme.shapes.shape
    val treatment = surfaceTreatmentFor(effectKey)
    val standardFill = (if (colors.isDark) colors.surfaceContainer else colors.surface).toColor()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Layout.touchTarget)
            .clip(shape)
            .background(colors.surfaceContainerHigh.toColor())
            .padding(Spacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .heightIn(min = Spacing.md)
                .clip(RenewalTheme.shapes.pillShape)
                .background(colors.primaryContainer.toColor())
        )
        when (treatment) {
            SurfaceTreatment.GLASS_CHROME -> Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .heightIn(min = Spacing.xxl)
                    .clip(shape)
                    .background(
                        colors.glassTint.toColor().copy(alpha = colors.glassAlpha.coerceIn(0f, 1f))
                    )
                    .border(Layout.hairline, colors.glassBorder.toColor(), shape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.xs)
                        .heightIn(min = Spacing.xxs)
                        .clip(RenewalTheme.shapes.pillShape)
                        .background(colors.glassHighlight.toColor().copy(alpha = 0.45f))
                )
            }
            SurfaceTreatment.STANDARD -> Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .heightIn(min = Spacing.xxl)
                    .clip(shape)
                    .background(standardFill)
                    .border(
                        width = Layout.hairline,
                        color = colors.outlineVariant.toColor()
                            .copy(alpha = if (colors.isDark) 0.85f else 0.80f),
                        shape = shape
                    )
            )
        }
    }
}

@Composable
private fun LogoutConfirmCard(
    displayName: String,
    email: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstLetters = displayName.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }
    val initials = if (firstLetters.isNotEmpty()) firstLetters.fold("") { acc, c -> acc + (c ?: "") } else displayName.take(1).uppercase()
    StitchDialog(onDismiss = onDismiss, maxWidth = 356.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Stitch.crimsonPill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Ms.Logout,
                        contentDescription = null,
                        tint = Stitch.crimsonInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.logout_confirm_title),
                        style = StitchType.display(17.sp, FontWeight.ExtraBold, lineHeight = 22.sp, tracking = (-0.2).sp),
                        color = Stitch.ink
                    )
                    Text(
                        text = stringResource(R.string.logout_confirm_body),
                        style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 19.sp),
                        color = Stitch.slate
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Ms.Close,
                    contentDescription = stringResource(R.string.cancel_label),
                    tint = Stitch.slate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Stitch.canvas)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Stitch.obsidian),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = StitchType.sans(11.sp, FontWeight.Bold, lineHeight = 13.sp),
                    color = Stitch.card
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp),
                    color = Stitch.ink,
                    maxLines = 1
                )
                Text(
                    text = email,
                    style = StitchType.sans(11.5.sp, FontWeight.Normal, lineHeight = 15.sp),
                    color = Stitch.slate,
                    maxLines = 1
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.cancel_label),
                    style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp),
                    color = Stitch.ink
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(Stitch.crimson)
                    .clickable(role = Role.Button, onClick = onConfirm)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.sign_out),
                    style = StitchType.display(13.sp, FontWeight.Bold, lineHeight = 18.sp),
                    color = Stitch.card
                )
            }
        }
    }
}
