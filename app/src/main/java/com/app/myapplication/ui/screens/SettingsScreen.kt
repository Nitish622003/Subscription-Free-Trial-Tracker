package com.app.myapplication.ui.screens

import android.text.format.DateFormat as AndroidDateFormat
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.myapplication.R
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.LocalBackupStore
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.ingest.NotificationAccess
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.security.BiometricAvailability
import com.app.myapplication.security.PinHasher
import com.app.myapplication.security.biometricAvailability
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppChip
import com.app.myapplication.ui.design.components.AppDialog
import com.app.myapplication.ui.design.components.AppListRow
import com.app.myapplication.ui.design.components.AppSearchField
import com.app.myapplication.ui.design.components.AppSegmentedControl
import com.app.myapplication.ui.design.components.AppTextField
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.components.LeadDaysPicker
import com.app.myapplication.ui.design.components.SwitchRow
import com.app.myapplication.ui.design.components.categoryLabel
import com.app.myapplication.ui.design.components.recurrenceLabel
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AccentId
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeId
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.SurfaceEffectId
import com.app.myapplication.ui.design.theme.ThemeRegistry
import com.app.myapplication.ui.design.theme.ThemeTokens
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Settings hub destinations; each opens a focused, compact sub-page. */
private enum class SettingsPage(@StringRes val titleRes: Int) {
    HUB(R.string.settings_title),
    ACCOUNT(R.string.account_section),
    PREMIUM(R.string.premium_section),
    SECURITY(R.string.security_section),
    APPEARANCE(R.string.appearance_label),
    DEFAULTS(R.string.defaults_section),
    NOTIFICATIONS(R.string.notifications_section),
    BACKUP(R.string.backup_section)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onSignIn: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenBilling: () -> Unit,
    hazeState: HazeState? = null
) {
    val currency by vm.settings.currencyCode.collectAsState(initial = "USD")
    val monthlyBudgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
    val lead by vm.settings.defaultLeadDays.collectAsState(initial = 2)
    val themeMode by vm.settings.themeMode.collectAsState(initial = SettingsRepository.THEME_SYSTEM)
    val appThemeKey by vm.settings.appThemeKey.collectAsState(initial = AppThemeId.SAGE.key)
    val accentKey by vm.settings.accentKey.collectAsState(initial = AccentId.DEFAULT.key)
    val surfaceEffectKey by vm.settings.surfaceEffectKey.collectAsState(initial = SurfaceEffectId.GLASS.key)
    val selectedTheme = AppThemeId.fromKey(appThemeKey)
    val selectedAccent = AccentId.fromKey(accentKey)
    val selectedEffect = SurfaceEffectId.fromKey(surfaceEffectKey)
    val items by vm.items.collectAsState()
    val authUser by vm.authUser.collectAsState()
    val draftCount by vm.pendingDraftCount.collectAsState()
    val isPremium by vm.billing.isPremium.collectAsState()
    val appLockOn by vm.appLockEnabled.collectAsState()
    val pinHash by vm.pinHash.collectAsState()
    val customTemplates by vm.templates.collectAsState()
    val scheduledBackupEnabled by vm.settings.scheduledBackupEnabled.collectAsState(initial = false)
    val backupIntervalDays by vm.settings.backupIntervalDays.collectAsState(initial = 7)
    val backupLastMs by vm.settings.backupLastEpochMs.collectAsState(initial = 0L)

    val tokens = AppTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val backupConfiguration = LocalConfiguration.current
    val backupLocale = remember(backupConfiguration) {
        ConfigurationCompat.getLocales(backupConfiguration).get(0) ?: Locale.ROOT
    }
    val backupIs24Hour = remember { AndroidDateFormat.is24HourFormat(context) }
    val formatPaymentTime = rememberPaymentTimestampFormatter()
    var pendingImport by remember { mutableStateOf<AppViewModel.ImportPreview?>(null) }

    var pageName by rememberSaveable { mutableStateOf(SettingsPage.HUB.name) }
    val page = runCatching { SettingsPage.valueOf(pageName) }.getOrDefault(SettingsPage.HUB)

    var leadStatus by remember { mutableStateOf<String?>(null) }
    var budgetStatus by remember { mutableStateOf<String?>(null) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var permissionStatus by remember { mutableStateOf<String?>(null) }
    var securityStatus by remember { mutableStateOf<String?>(null) }

    var budgetDraft by remember(monthlyBudgetMinor) {
        mutableStateOf(if (monthlyBudgetMinor > 0L) MoneyUtils.minorToText(monthlyBudgetMinor) else "")
    }
    var budgetError by remember { mutableStateOf(false) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinErrorRes by remember { mutableStateOf<Int?>(null) }

    var showCurrencyPicker by remember { mutableStateOf(false) }
    var currencyQuery by remember { mutableStateOf("") }

    var notifGranted by remember { mutableStateOf(true) }
    var detectionGranted by remember { mutableStateOf(false) }
    fun refreshPermissions() {
        notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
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

    val backupExportedMsg = stringResource(R.string.status_backup_exported, items.size)
    val csvExportedMsg = stringResource(R.string.status_csv_exported, items.size)
    val excelExportedMsg = stringResource(R.string.msg_excel_exported)
    val importCompleteMsg = stringResource(R.string.status_import_complete)
    val exportFailedMsg = stringResource(R.string.status_export_failed)
    val importFailedMsg = stringResource(R.string.status_import_failed)
    val fileEmptyMsg = stringResource(R.string.status_file_empty)
    val localBackupSavedMsg = stringResource(R.string.status_local_backup_saved)
    val leadSavedMsg = stringResource(R.string.status_lead_saved)
    val budgetSavedMsg = stringResource(R.string.budget_saved)
    val budgetInvalidMsg = stringResource(R.string.budget_invalid)
    val appLockOnMsg = stringResource(R.string.status_app_lock_on)

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val json = vm.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(json.toByteArray()) }
                backupStatus = backupExportedMsg
            }.onFailure { backupStatus = exportFailedMsg }
        }
    }
    val createCsvDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val csv = vm.exportCsv()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(csv.toByteArray()) }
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

    BackHandler(enabled = page != SettingsPage.HUB) { pageName = SettingsPage.HUB.name }

    Box(modifier = Modifier.fillMaxSize()) {
        key(page) {
            when (page) {
                SettingsPage.HUB -> SettingsHubScaffold(hazeState = hazeState) {
                    val user = authUser
                    val leadSummary = if (lead == 0) {
                        stringResource(R.string.lead_on_day)
                    } else {
                        pluralStringResource(R.plurals.days_count, lead, lead)
                    }
                    val appearanceSummary = listOf(
                        stringResource(selectedTheme.nameRes),
                        stringResource(selectedAccent.labelRes),
                        stringResource(selectedEffect.nameRes)
                    ).joinToString(" · ")
                    val notificationsSummary = listOf(
                        stringResource(if (notifGranted) R.string.allowed_label else R.string.denied_label),
                        stringResource(R.string.detection_section),
                        stringResource(if (detectionGranted) R.string.state_on else R.string.state_off)
                    ).joinToString(" · ")

                    SettingsGroupCard(hazeState) {
                        AppListRow(
                            title = stringResource(R.string.account_section),
                            subtitle = user?.email ?: stringResource(R.string.not_signed_in),
                            icon = AppIcons.User,
                            showChevron = true,
                            onClick = { pageName = SettingsPage.ACCOUNT.name }
                        )
                        SettingsDivider()
                        AppListRow(
                            title = stringResource(R.string.premium_section),
                            subtitle = if (isPremium) {
                                stringResource(R.string.premium_settings_active)
                            } else {
                                stringResource(R.string.premium_footer_free, FreePremiumManager.FREE_ITEM_LIMIT)
                            },
                            icon = AppIcons.Crown,
                            iconContainer = tokens.tertiaryContainer.toColor(),
                            iconContent = tokens.onTertiaryContainer.toColor(),
                            showChevron = true,
                            onClick = { pageName = SettingsPage.PREMIUM.name }
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    SettingsGroupCard(hazeState) {
                        AppListRow(
                            title = stringResource(R.string.security_section),
                            subtitle = stringResource(if (appLockOn) R.string.lock_settings_on else R.string.lock_settings_off),
                            icon = AppIcons.Lock,
                            iconContainer = tokens.surfaceHigh.toColor(),
                            iconContent = tokens.onSurface.toColor(),
                            showChevron = true,
                            onClick = { pageName = SettingsPage.SECURITY.name }
                        )
                        SettingsDivider()
                        AppListRow(
                            title = stringResource(R.string.appearance_label),
                            subtitle = appearanceSummary,
                            icon = AppIcons.Palette,
                            showChevron = true,
                            onClick = { pageName = SettingsPage.APPEARANCE.name }
                        )
                        SettingsDivider()
                        AppListRow(
                            title = stringResource(R.string.defaults_section),
                            subtitle = "$currency · $leadSummary",
                            icon = AppIcons.Wallet,
                            iconContainer = tokens.tertiaryContainer.toColor(),
                            iconContent = tokens.onTertiaryContainer.toColor(),
                            showChevron = true,
                            onClick = { pageName = SettingsPage.DEFAULTS.name }
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    SettingsGroupCard(hazeState) {
                        AppListRow(
                            title = stringResource(R.string.notifications_section),
                            subtitle = notificationsSummary,
                            icon = AppIcons.Bell,
                            showChevron = true,
                            onClick = { pageName = SettingsPage.NOTIFICATIONS.name }
                        )
                        SettingsDivider()
                        AppListRow(
                            title = stringResource(R.string.backup_section),
                            subtitle = stringResource(R.string.backup_hub_body),
                            icon = AppIcons.Download,
                            iconContainer = tokens.surfaceHigh.toColor(),
                            iconContent = tokens.onSurface.toColor(),
                            showChevron = true,
                            onClick = { pageName = SettingsPage.BACKUP.name }
                        )
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    InfoBanner(
                        text = stringResource(R.string.privacy_settings_body),
                        icon = AppIcons.Shield,
                        container = tokens.surfaceHigh.toColor(),
                        content = tokens.muted.toColor()
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        text = if (isPremium) {
                            stringResource(R.string.premium_footer_active)
                        } else {
                            stringResource(R.string.premium_footer_free, FreePremiumManager.FREE_ITEM_LIMIT)
                        },
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }

                SettingsPage.ACCOUNT -> SettingsSubScaffold(
                    title = stringResource(R.string.account_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        val user = authUser
                        if (user == null) {
                            Text(
                                text = stringResource(R.string.not_signed_in),
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor()
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(R.string.guest_hint),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor()
                            )
                            Spacer(Modifier.height(Spacing.sm))
                            AppButton(
                                label = stringResource(R.string.auth_signin),
                                onClick = onSignIn,
                                style = AppButtonStyle.TONAL,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = user.email ?: stringResource(R.string.signed_in_label),
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor()
                            )
                            if (vm.isStubAuth) {
                                Text(
                                    text = stringResource(R.string.demo_local_only),
                                    style = AppTheme.type.bodySmall,
                                    color = tokens.muted.toColor()
                                )
                            }
                            Spacer(Modifier.height(Spacing.sm))
                            AppButton(
                                label = stringResource(R.string.sign_out),
                                onClick = { vm.signOut() },
                                style = AppButtonStyle.OUTLINE,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                SettingsPage.PREMIUM -> SettingsSubScaffold(
                    title = stringResource(R.string.premium_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = if (isPremium) {
                                stringResource(R.string.premium_settings_active)
                            } else {
                                stringResource(R.string.premium_settings_free)
                            },
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = if (isPremium) {
                                stringResource(R.string.premium_settings_active_body)
                            } else {
                                stringResource(R.string.premium_settings_free_body, FreePremiumManager.FREE_ITEM_LIMIT)
                            },
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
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

                SettingsPage.SECURITY -> SettingsSubScaffold(
                    title = stringResource(R.string.security_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        SwitchRow(
                            title = stringResource(R.string.lock_settings_title),
                            subtitle = if (appLockOn) {
                                stringResource(R.string.lock_settings_on)
                            } else {
                                stringResource(R.string.lock_settings_off)
                            },
                            checked = appLockOn,
                            onCheckedChange = { on ->
                                if (on) {
                                    pin = ""
                                    pinConfirm = ""
                                    pinErrorRes = null
                                    showPinDialog = true
                                } else {
                                    vm.setAppLockWithPin(false, null)
                                }
                            },
                            icon = AppIcons.Lock
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = when (remember(context) { biometricAvailability(context) }) {
                                BiometricAvailability.AVAILABLE -> stringResource(R.string.lock_bio_available)
                                BiometricAvailability.NO_HARDWARE -> stringResource(R.string.lock_bio_no_hw)
                                BiometricAvailability.NONE_ENROLLED -> stringResource(R.string.lock_bio_none)
                                else -> stringResource(R.string.lock_bio_unavailable)
                            },
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        if (appLockOn && pinHash.isNotBlank()) {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(R.string.lock_pinned_fallback),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor()
                            )
                        }
                        securityStatus?.let { text ->
                            Spacer(Modifier.height(8.dp))
                            Text(text = text, style = AppTheme.type.bodySmall, color = tokens.primary.toColor())
                        }
                    }
                }

                SettingsPage.APPEARANCE -> SettingsSubScaffold(
                    title = stringResource(R.string.appearance_label),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.appearance_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.theme_settings_body),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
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
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.theme_palette_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.theme_palette_body),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(selectedTheme.blurbRes),
                            style = AppTheme.type.bodySmall,
                            color = tokens.primary.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        val pairs = AppThemeId.entries.chunked(2)
                        pairs.forEachIndexed { index, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { theme ->
                                    ThemeChoiceCard(
                                        theme = theme,
                                        selected = theme == selectedTheme,
                                        accent = selectedAccent,
                                        onClick = { scope.launch { vm.settings.setAppThemeKey(theme.key) } },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                            if (index != pairs.lastIndex) Spacer(Modifier.height(12.dp))
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.accent_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.accent_body),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AccentId.entries.forEach { accent ->
                                AccentSwatch(
                                    accent = accent,
                                    theme = selectedTheme,
                                    selected = accent == selectedAccent,
                                    onClick = { scope.launch { vm.settings.setAccentKey(accent.key) } }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.surface_effect_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.surface_effect_body),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(selectedEffect.blurbRes),
                            style = AppTheme.type.bodySmall,
                            color = tokens.primary.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        val pairs = SurfaceEffectId.entries.chunked(2)
                        pairs.forEachIndexed { index, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { effect ->
                                    SurfaceEffectChoiceCard(
                                        effect = effect,
                                        selected = effect == selectedEffect,
                                        onClick = {
                                            scope.launch { vm.settings.setSurfaceEffectKey(effect.key) }
                                        },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                            if (index != pairs.lastIndex) Spacer(Modifier.height(12.dp))
                        }
                    }
                }

                SettingsPage.DEFAULTS -> SettingsSubScaffold(
                    title = stringResource(R.string.defaults_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.default_currency_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.currency_hint),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        AppListRow(
                            title = currency,
                            icon = AppIcons.Wallet,
                            showChevron = true,
                            onClick = { showCurrencyPicker = true }
                        )
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.default_reminder_label),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.lead_picker_hint),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        LeadDaysPicker(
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
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        leadStatus?.let { text ->
                            Spacer(Modifier.height(Spacing.xs))
                            Text(text = text, style = AppTheme.type.bodySmall, color = tokens.primary.toColor())
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.budget_section),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.budget_hint),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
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
                            Text(text = text, style = AppTheme.type.bodySmall, color = tokens.primary.toColor())
                        }
                    }
                }

                SettingsPage.NOTIFICATIONS -> SettingsSubScaffold(
                    title = stringResource(R.string.notifications_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (notifGranted) AppIcons.Bell else AppIcons.BellOff,
                                contentDescription = null,
                                tint = tokens.primary.toColor(),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(if (notifGranted) R.string.allowed_label else R.string.denied_label),
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor(),
                                modifier = Modifier.weight(1f)
                            )
                            if (notifGranted) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = tokens.primary.toColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(if (notifGranted) R.string.reminders_9am_body else R.string.banners_only_body),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            Text(text = text, style = AppTheme.type.bodySmall, color = tokens.muted.toColor())
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Scan,
                                contentDescription = null,
                                tint = tokens.primary.toColor(),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(if (detectionGranted) R.string.allowed_label else R.string.paused_label),
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor(),
                                modifier = Modifier.weight(1f)
                            )
                            if (detectionGranted) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = tokens.primary.toColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(if (detectionGranted) R.string.detection_on_body else R.string.detection_off_body),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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

                SettingsPage.BACKUP -> SettingsSubScaffold(
                    title = stringResource(R.string.backup_section),
                    hazeState = hazeState,
                    onBack = { pageName = SettingsPage.HUB.name }
                ) {
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.backup_hint),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.muted.toColor()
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
                            Text(text = text, style = AppTheme.type.bodyMedium, color = tokens.onSurface.toColor())
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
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
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor()
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                listOf(1, 3, 7, 14, 30).forEach { days ->
                                    AppChip(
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
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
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
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                    }
                    Spacer(Modifier.height(Spacing.md))
                    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
                        Text(
                            text = stringResource(R.string.custom_templates_title),
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.custom_templates_hint),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        if (customTemplates.isEmpty()) {
                            Text(
                                text = stringResource(R.string.custom_templates_empty),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor()
                            )
                        } else {
                            customTemplates.forEachIndexed { index, template ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = Spacing.xs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = template.name,
                                            style = AppTheme.type.titleSmall,
                                            color = tokens.onSurface.toColor()
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val costPart = if (template.costMinor > 0L) {
                                            MoneyUtils.format(template.costMinor, template.currencyCode)
                                        } else {
                                            null
                                        }
                                        Text(
                                            text = listOfNotNull(
                                                categoryLabel(template.category),
                                                recurrenceLabel(template.recurrence),
                                                costPart,
                                                ReminderPlan.formatTime(
                                                    template.reminderTimeMinutes,
                                                    backupIs24Hour,
                                                    backupLocale
                                                )
                                            ).joinToString(" \u00B7 "),
                                            style = AppTheme.type.bodySmall,
                                            color = tokens.muted.toColor()
                                        )
                                    }
                                    Spacer(Modifier.width(Spacing.sm))
                                    AppButton(
                                        label = stringResource(R.string.delete_label),
                                        onClick = { vm.deleteTemplate(template.id) },
                                        style = AppButtonStyle.TEXT,
                                        compact = true
                                    )
                                }
                                if (index != customTemplates.lastIndex) {
                                    HorizontalDivider(color = tokens.outlineSoft.toColor())
                                }
                            }
                        }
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    summaryLines.forEach { line ->
                        Text(
                            text = line,
                            style = AppTheme.type.bodyMedium,
                            color = tokens.onSurface.toColor()
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.import_replace_action),
                    onClick = { applyImport(true) },
                    style = AppButtonStyle.DANGER,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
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
            icon = AppIcons.Fingerprint,
            extraContent = {
                AppTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                    label = stringResource(R.string.lock_pin_label),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(Spacing.sm))
                AppTextField(
                    value = pinConfirm,
                    onValueChange = { pinConfirm = it.filter { c -> c.isDigit() }.take(8) },
                    label = stringResource(R.string.lock_pin_confirm),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                pinErrorRes?.let { res ->
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(res),
                        style = AppTheme.type.bodySmall,
                        color = tokens.error.toColor()
                    )
                }
            }
        )
    }

    if (showCurrencyPicker) {
        AppDialog(
            title = stringResource(R.string.default_currency_label),
            body = stringResource(R.string.currency_hint),
            confirmLabel = stringResource(R.string.cancel_label),
            onConfirm = { showCurrencyPicker = false },
            onDismiss = { showCurrencyPicker = false },
            icon = AppIcons.Wallet,
            extraContent = {
                AppSearchField(
                    value = currencyQuery,
                    onValueChange = { currencyQuery = it },
                    placeholder = stringResource(R.string.search_services_hint),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.xs))
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    CURRENCIES
                        .filter { currencyQuery.isBlank() || it.contains(currencyQuery.trim(), ignoreCase = true) }
                        .forEach { code ->
                            AppListRow(
                                title = code,
                                icon = AppIcons.Wallet,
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
private fun SettingsHubScaffold(
    hazeState: HazeState?,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.lg,
                bottom = dockClearanceWithInsets()
            )
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = AppTheme.type.displaySmall,
            color = tokens.onBackground.toColor()
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(R.string.settings_summary_body),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
        Spacer(Modifier.height(Spacing.lg))
        content()
    }
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    hazeState: HazeState?,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.lg,
                bottom = dockClearanceWithInsets()
            )
    ) {
        GlassTopBar(
            hazeState = hazeState,
            title = title,
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label)
        )
        Spacer(Modifier.height(Spacing.lg))
        content()
    }
}

@Composable
private fun SettingsGroupCard(
    hazeState: HazeState?,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(
        hazeState = hazeState,
        shape = AppTheme.shapes.xlShape,
        contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.xxs)
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .height(1.dp)
            .background(AppTheme.tokens.outlineSoft.toColor().copy(alpha = 0.65f))
    )
}

@Composable
private fun ThemeChoiceCard(
    theme: AppThemeId,
    selected: Boolean,
    accent: AccentId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val light = remember(theme, accent) { ThemeRegistry.tokens(theme.key, accent.key, false) }
    val dark = remember(theme, accent) { ThemeRegistry.tokens(theme.key, accent.key, true) }
    val shape = AppTheme.shapes.lgShape
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) tokens.surfaceHigh.toColor() else tokens.surface.toColor())
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) tokens.primary.toColor() else tokens.outlineSoft.toColor(),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(AppTheme.shapes.smShape)
        ) {
            ThemePreviewHalf(light, Modifier.weight(1f))
            ThemePreviewHalf(dark, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(theme.nameRes),
                style = AppTheme.type.labelMedium,
                color = tokens.onSurface.toColor(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.5.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp
                ),
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = tokens.primary.toColor(),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (selected) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(theme.blurbRes),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
        }
    }
}

@Composable
private fun ThemePreviewHalf(tokens: ThemeTokens, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background.toColor())
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(tokens.primary.toColor())
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(5.dp)
                    .clip(AppTheme.shapes.pill)
                    .background(tokens.primaryContainer.toColor())
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(4.dp)
                    .clip(AppTheme.shapes.pill)
                    .background(tokens.muted.toColor().copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    accent: AccentId,
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = AppTheme.tokens
    val swatch = remember(accent, theme) { ThemeRegistry.swatchArgb(theme, accent) }
    val color = swatch.toColor()
    val checkTint = if (color.luminance() > 0.55f) Color.Black else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) tokens.onSurface.toColor() else tokens.outlineSoft.toColor(),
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
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(accent.labelRes),
            style = AppTheme.type.labelSmall,
            color = if (selected) tokens.onSurface.toColor() else tokens.muted.toColor(),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 8.5.sp,
                maxFontSize = 12.sp,
                stepSize = 0.5.sp
            )
        )
    }
}

@Composable
private fun SurfaceEffectChoiceCard(
    effect: SurfaceEffectId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val shape = AppTheme.shapes.lgShape
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) tokens.surfaceHigh.toColor() else tokens.surface.toColor().copy(alpha = 0.92f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) tokens.primary.toColor() else tokens.outlineSoft.toColor(),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        SurfaceEffectPreview(effect)
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(effect.nameRes),
                style = AppTheme.type.labelMedium,
                color = tokens.onSurface.toColor(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.5.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp
                ),
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = tokens.primary.toColor(),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(effect.blurbRes),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
    }
}

@Composable
private fun SurfaceEffectPreview(effect: SurfaceEffectId, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    val isDark = tokens.isDark
    val shape = AppTheme.shapes.smShape
    val surface = tokens.surface.toColor()
    val primary = tokens.primary.toColor()
    val outlineSoft = tokens.outlineSoft.toColor()
    val ink = tokens.onSurface.toColor()
    val shadow = tokens.shadowTint.toColor()
    val neuBaseArgb = blendArgb(tokens.surface, tokens.background, 0.52f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        tokens.auroraA.toColor(),
                        tokens.auroraB.toColor(),
                        tokens.tertiary.toColor()
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when (effect) {
            SurfaceEffectId.GLASS -> Box(
                Modifier
                    .fillMaxWidth(0.8f)
                    .height(24.dp)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.20f else 0.55f),
                                surface.copy(alpha = if (isDark) 0.10f else 0.22f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.95f),
                                outlineSoft.copy(alpha = 0.25f)
                            )
                        ),
                        shape
                    )
            )
            SurfaceEffectId.SOLID -> Box(
                Modifier
                    .fillMaxWidth(0.8f)
                    .height(24.dp)
                    .clip(shape)
                    .background(surface)
                    .border(1.dp, outlineSoft, shape)
            )
            SurfaceEffectId.SOFT -> Box(
                Modifier
                    .fillMaxWidth(0.8f)
                    .height(24.dp)
                    .shadow(6.dp, shape, clip = false, ambientColor = shadow, spotColor = shadow)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                blendArgb(tokens.surface, 0xFFFFFFFF, if (isDark) 0.06f else 0.45f).toColor(),
                                surface
                            )
                        )
                    )
                    .border(1.dp, outlineSoft.copy(alpha = 0.5f), shape)
            )
            SurfaceEffectId.TINTED -> Box(
                Modifier
                    .fillMaxWidth(0.8f)
                    .height(24.dp)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                blendArgb(tokens.surface, tokens.primaryContainer, if (isDark) 0.62f else 0.48f).toColor(),
                                blendArgb(tokens.surface, tokens.primaryContainer, if (isDark) 0.30f else 0.20f).toColor()
                            )
                        )
                    )
                    .border(1.dp, primary.copy(alpha = 0.55f), shape)
            )
            SurfaceEffectId.NEUMORPHIC -> Box(
                Modifier.fillMaxWidth(0.8f).height(24.dp)
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(shape)
                        .background(if (isDark) Color.Black.copy(alpha = 0.55f) else shadow.copy(alpha = 0.28f))
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .offset(x = (-2).dp, y = (-2).dp)
                        .clip(shape)
                        .background(Color.White.copy(alpha = if (isDark) 0.10f else 0.85f))
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    blendArgb(neuBaseArgb, 0xFFFFFFFF, if (isDark) 0.06f else 0.5f).toColor(),
                                    neuBaseArgb.toColor(),
                                    blendArgb(neuBaseArgb, 0xFF000000, if (isDark) 0.26f else 0.07f).toColor()
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.24f else 0.85f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
                                )
                            ),
                            shape
                        )
                )
            }
            SurfaceEffectId.OUTLINE -> Box(
                Modifier.fillMaxWidth(0.8f).height(24.dp)
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(shape)
                        .background(ink.copy(alpha = if (isDark) 0.55f else 0.85f))
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(surface)
                        .border(1.5.dp, ink.copy(alpha = if (isDark) 0.8f else 0.9f), shape)
                )
            }
        }
    }
}
