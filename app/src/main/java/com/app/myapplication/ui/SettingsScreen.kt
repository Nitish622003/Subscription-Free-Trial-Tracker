package com.app.myapplication.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.blurb
import com.app.myapplication.ui.theme.darkScheme
import com.app.myapplication.ui.theme.label
import com.app.myapplication.ui.theme.lightScheme
import com.app.myapplication.ui.theme.swatches
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, onSignIn: () -> Unit = {}, onOpenDrafts: () -> Unit = {}, onOpenPaywall: () -> Unit = {}, onOpenBilling: () -> Unit = {}) {
    val currency by vm.settings.currencyCode.collectAsState(initial = "USD")
    val monthlyBudgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
    val lead by vm.settings.defaultLeadDays.collectAsState(initial = 2)
    val themeMode by vm.settings.themeMode.collectAsState(initial = com.app.myapplication.data.SettingsRepository.THEME_SYSTEM)
    val appThemeKey by vm.settings.appThemeKey.collectAsState(initial = "sage")
    val selectedAppTheme = com.app.myapplication.ui.theme.AppThemeId.fromKey(appThemeKey)
    val items by vm.items.collectAsState()
    val authUser by vm.authUser.collectAsState()
    val draftCount by vm.pendingDraftCount.collectAsState()
    val isPremium by vm.billing.isPremium.collectAsState()
    val appLockOn by vm.appLockEnabled.collectAsState()
    val pinHash by vm.pinHash.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var leadDraft by remember(lead) { mutableStateOf(lead.toFloat()) }
    var budgetDraft by remember(monthlyBudgetMinor) { mutableStateOf(if (monthlyBudgetMinor > 0L) com.app.myapplication.domain.MoneyUtils.minorToText(monthlyBudgetMinor) else "") }
    var budgetError by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    val backupExportedMsg = stringResource(com.app.myapplication.R.string.status_backup_exported, items.size)
    val csvExportedMsg = stringResource(com.app.myapplication.R.string.status_csv_exported, items.size)
    val importCompleteMsg = stringResource(com.app.myapplication.R.string.status_import_complete)
    val notifAllowedMsg = stringResource(com.app.myapplication.R.string.status_notif_allowed)
    val notifDeniedMsg = stringResource(com.app.myapplication.R.string.status_notif_denied)
    val leadSavedMsg = stringResource(com.app.myapplication.R.string.status_lead_saved)
    val appLockOnMsg = stringResource(com.app.myapplication.R.string.status_app_lock_on)
    val budgetSavedMsg = stringResource(com.app.myapplication.R.string.budget_saved)
    val budgetInvalidMsg = stringResource(com.app.myapplication.R.string.budget_invalid)
    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val json = vm.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(json.toByteArray()) }
                status = backupExportedMsg
            }.onFailure { status = "Export failed: ${it.message}" }
        }
    }
    val createCsvDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val csv = vm.exportCsv()
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(csv.toByteArray()) }
                status = csvExportedMsg
            }.onFailure { status = "CSV export failed: ${it.message}" }
        }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: error("Empty file")
                vm.importFromJson(text); status = importCompleteMsg
            }.onFailure { status = "Import failed: ${it.message}" }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) notifAllowedMsg else notifDeniedMsg
    }
    var notifGranted by remember { mutableStateOf(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) }
    var detectionGranted by remember { mutableStateOf(com.app.myapplication.ingest.NotificationAccess.isEnabled(context)) }
    androidx.compose.runtime.LaunchedEffect(Unit) { detectionGranted = com.app.myapplication.ingest.NotificationAccess.isEnabled(context) }
    val scrollState = rememberScrollState()
    val sectionOffsets = remember { mutableStateMapOf<String, Int>() }
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 20.dp)) {
        Text(stringResource(com.app.myapplication.R.string.settings_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().clayHero(),
            shape = AppCardShapes.hero,
            color = androidx.compose.ui.graphics.Color.Transparent
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(com.app.myapplication.R.string.settings_summary_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(com.app.myapplication.R.string.settings_summary_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        stringResource(com.app.myapplication.R.string.account_section) to "account",
                        stringResource(com.app.myapplication.R.string.premium_section) to "premium",
                        stringResource(com.app.myapplication.R.string.security_section) to "security",
                        stringResource(com.app.myapplication.R.string.defaults_section) to "defaults",
                        stringResource(com.app.myapplication.R.string.notifications_section) to "notifications",
                        stringResource(com.app.myapplication.R.string.backup_section) to "backup"
                    ).forEach { (label, key) ->
                        Surface(
                            onClick = { val y = sectionOffsets[key] ?: 0; scope.launch { scrollState.animateScrollTo(maxOf(0, y)) } },
                            shape = AppCardShapes.pill,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["account"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.account_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                if (authUser == null) {
                    Text(stringResource(com.app.myapplication.R.string.not_signed_in), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(com.app.myapplication.R.string.guest_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.auth_signin), style = MaterialTheme.typography.labelLarge) }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(authUser?.email ?: stringResource(com.app.myapplication.R.string.signed_in_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (vm.isStubAuth) Text(stringResource(com.app.myapplication.R.string.demo_local_only), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.sign_out), style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["premium"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.premium_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = if (isPremium) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text(if (isPremium) stringResource(com.app.myapplication.R.string.premium_settings_active) else stringResource(com.app.myapplication.R.string.premium_settings_free), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (isPremium) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(if (isPremium) stringResource(com.app.myapplication.R.string.premium_settings_active_body) else stringResource(com.app.myapplication.R.string.premium_settings_free_body, com.app.myapplication.premium.FreePremiumManager.FREE_ITEM_LIMIT), style = MaterialTheme.typography.bodySmall, color = if (isPremium) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (!isPremium) FilledTonalButton(onClick = onOpenBilling, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.billing_open_plans), style = MaterialTheme.typography.labelLarge) }
                else OutlinedButton(onClick = onOpenBilling, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.billing_section), style = MaterialTheme.typography.labelLarge) }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["security"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.security_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(com.app.myapplication.R.string.lock_settings_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(if (appLockOn) stringResource(com.app.myapplication.R.string.lock_settings_on) else stringResource(com.app.myapplication.R.string.lock_settings_off), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(checked = appLockOn, onCheckedChange = { on ->
                        if (on) { pinError = ""; showPinDialog = true } else vm.setAppLockWithPin(false, null)
                    }, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = MaterialTheme.colorScheme.onPrimary))
                }
                Spacer(Modifier.height(10.dp))
                Text(when (com.app.myapplication.security.biometricAvailability(context)) {
                    com.app.myapplication.security.BiometricAvailability.AVAILABLE -> stringResource(com.app.myapplication.R.string.lock_bio_available)
                    com.app.myapplication.security.BiometricAvailability.NO_HARDWARE -> stringResource(com.app.myapplication.R.string.lock_bio_no_hw)
                    com.app.myapplication.security.BiometricAvailability.NONE_ENROLLED -> stringResource(com.app.myapplication.R.string.lock_bio_none)
                    else -> stringResource(com.app.myapplication.R.string.lock_bio_unavailable)
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (appLockOn && pinHash.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(com.app.myapplication.R.string.lock_pinned_fallback), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["defaults"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.defaults_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
        Text(stringResource(com.app.myapplication.R.string.appearance_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(com.app.myapplication.R.string.theme_settings_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                com.app.myapplication.data.SettingsRepository.THEME_SYSTEM to com.app.myapplication.R.string.theme_system,
                com.app.myapplication.data.SettingsRepository.THEME_LIGHT to com.app.myapplication.R.string.theme_light,
                com.app.myapplication.data.SettingsRepository.THEME_DARK to com.app.myapplication.R.string.theme_dark
            ).forEach { (value, labelRes) ->
                androidx.compose.material3.FilterChip(
                    selected = themeMode == value,
                    onClick = { scope.launch { vm.settings.setThemeMode(value) } },
                    label = { Text(stringResource(labelRes)) },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(com.app.myapplication.R.string.theme_palette_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(com.app.myapplication.R.string.theme_palette_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(selectedAppTheme.blurb(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            com.app.myapplication.ui.theme.AppThemeId.entries.forEach { theme ->
                val selected = theme == selectedAppTheme
                val sw = theme.swatches()
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
                    Surface(
                        onClick = { scope.launch { vm.settings.setAppThemeKey(theme.key) } },
                        modifier = Modifier.size(56.dp).border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                        shape = RoundedCornerShape(999.dp),
                        color = sw.container
                    ) {
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.layout.Box(Modifier.size(30.dp).background(sw.primary, RoundedCornerShape(999.dp)), contentAlignment = Alignment.Center) {
                                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(theme.label(), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        // Live side-by-side light & dark preview cards in the selected palette
        run {
            val light = selectedAppTheme.lightScheme()
            val dark = selectedAppTheme.darkScheme()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    stringResource(com.app.myapplication.R.string.theme_preview_light) to light,
                    stringResource(com.app.myapplication.R.string.theme_preview_dark) to dark
                ).forEach { (modeLabel, previewScheme) ->
                    Surface(
                        modifier = Modifier.weight(1f).border(1.dp, previewScheme.outlineVariant, AppCardShapes.card),
                        shape = AppCardShapes.card,
                        color = previewScheme.background
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(28.dp).background(previewScheme.primaryContainer, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(14.dp).background(previewScheme.primary, RoundedCornerShape(999.dp)))
                                }
                                Spacer(Modifier.size(8.dp))
                                Text(modeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = previewScheme.onBackground, maxLines = 1)
                            }
                            Spacer(Modifier.height(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = previewScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp)) {
                                    Text(selectedAppTheme.label(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = previewScheme.onSurface, maxLines = 1)
                                    Spacer(Modifier.height(4.dp))
                                    Box(Modifier.size(width = 40.dp, height = 6.dp).background(previewScheme.tertiary, RoundedCornerShape(999.dp)))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(com.app.myapplication.R.string.default_currency_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(com.app.myapplication.R.string.currency_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        CurrencyDropdown(currency, Modifier.fillMaxWidth()) { c -> scope.launch { vm.settings.setCurrency(c) } }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(com.app.myapplication.R.string.default_reminder_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(stringResource(com.app.myapplication.R.string.days_before_label, leadDraft.roundToInt()), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = leadDraft, onValueChange = { leadDraft = it }, valueRange = 0f..30f, steps = 29, colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary))
        FilledTonalButton(onClick = { scope.launch { vm.settings.setDefaultLeadDays(leadDraft.roundToInt()); status = leadSavedMsg } }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.save_default_lead), style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(com.app.myapplication.R.string.budget_section), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(com.app.myapplication.R.string.budget_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.OutlinedTextField(
            budgetDraft,
            { budgetDraft = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12); budgetError = null },
            label = { Text(stringResource(com.app.myapplication.R.string.budget_amount_label)) },
            placeholder = { Text("0.00") },
            isError = budgetError != null,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
        )
        Text(stringResource(com.app.myapplication.R.string.budget_amount_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        if (budgetError != null) { Spacer(Modifier.height(4.dp)); Text(budgetError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                val parsed = if (budgetDraft.isBlank()) 0L else com.app.myapplication.domain.MoneyUtils.parseToMinor(budgetDraft)
                if (parsed == null || parsed < 0L || parsed > com.app.myapplication.data.SettingsRepository.MAX_MONTHLY_BUDGET_MINOR) {
                    budgetError = budgetInvalidMsg
                } else {
                    budgetError = null
                    scope.launch { vm.settings.setMonthlyBudgetMinor(parsed); status = budgetSavedMsg }
                }
            }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.budget_save), style = MaterialTheme.typography.labelLarge) }
            OutlinedButton(onClick = { budgetDraft = ""; budgetError = null; scope.launch { vm.settings.setMonthlyBudgetMinor(0L); status = budgetSavedMsg } }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(com.app.myapplication.R.string.budget_clear), style = MaterialTheme.typography.labelLarge) }
        }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["notifications"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.notifications_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(if (notifGranted) stringResource(com.app.myapplication.R.string.allowed_label) else stringResource(com.app.myapplication.R.string.denied_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Check, contentDescription = null, tint = if (notifGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(if (notifGranted) stringResource(com.app.myapplication.R.string.reminders_9am_body) else stringResource(com.app.myapplication.R.string.banners_only_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row {
                    FilledTonalButton(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text(stringResource(com.app.myapplication.R.string.allow_notifications)) }
                    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) }) { Text(stringResource(com.app.myapplication.R.string.open_settings_action)) }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        SectionHeader(stringResource(com.app.myapplication.R.string.detection_section))
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(if (detectionGranted) stringResource(com.app.myapplication.R.string.allowed_label) else stringResource(com.app.myapplication.R.string.paused_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Check, contentDescription = null, tint = if (detectionGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (detectionGranted) stringResource(com.app.myapplication.R.string.detection_on_body)
                    else stringResource(com.app.myapplication.R.string.detection_off_body),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row {
                    FilledTonalButton(onClick = {
                        try { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        catch (e: Exception) { try { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {} }
                    }) { Text(stringResource(com.app.myapplication.R.string.allow_detection)) }
                    TextButton(onClick = { detectionGranted = com.app.myapplication.ingest.NotificationAccess.isEnabled(context) }) { Text(stringResource(com.app.myapplication.R.string.check_again)) }
                }
                if (draftCount > 0) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onOpenDrafts, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                        Text(androidx.compose.ui.res.pluralStringResource(com.app.myapplication.R.plurals.subscriptions_detected_count, draftCount, draftCount), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["backup"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.backup_section))
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
        Text(stringResource(com.app.myapplication.R.string.backup_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row {
            FilledTonalButton(onClick = { createDoc.launch("renewal-tracker-backup.json") }) { Text(stringResource(com.app.myapplication.R.string.export_backup)) }
            Spacer(Modifier.size(10.dp))
            OutlinedButton(onClick = { openDoc.launch(arrayOf("application/json", "text/plain")) }) { Text(stringResource(com.app.myapplication.R.string.import_backup)) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { createCsvDoc.launch("renewals.csv") }) { Text(stringResource(com.app.myapplication.R.string.csv_export_action)) }
        if (status.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Text(status, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        Spacer(Modifier.height(28.dp))
        androidx.compose.foundation.layout.Box(Modifier.onGloballyPositioned { sectionOffsets["diagnostics"] = it.positionInParent().y.toInt() }) {
            SectionHeader(stringResource(com.app.myapplication.R.string.diagnostics_section))
        }
        Spacer(Modifier.height(10.dp))
        val crashStore = remember(context) { com.app.myapplication.crash.CrashStore(context) }
        var crashEntry by remember { mutableStateOf(crashStore.latest()) }
        val crashSubject = stringResource(com.app.myapplication.R.string.crash_share_subject)
        val crashChooser = stringResource(com.app.myapplication.R.string.crash_share_chooser)
        Card(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card), shape = AppCardShapes.card, elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(if (crashEntry == null) com.app.myapplication.R.string.crash_none_title else com.app.myapplication.R.string.crash_found_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(if (crashEntry == null) com.app.myapplication.R.string.crash_none_body else com.app.myapplication.R.string.crash_found_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val entry = crashEntry
                if (entry != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${entry.throwableType}${entry.message?.let { ": " + it.take(120) } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 3
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val body = com.app.myapplication.crash.CrashFormat.render(entry)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, crashSubject)
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            context.startActivity(Intent.createChooser(intent, crashChooser))
                        }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(com.app.myapplication.R.string.crash_share_action), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(onClick = {
                            crashStore.clear()
                            crashEntry = null
                        }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(com.app.myapplication.R.string.crash_clear_action), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        val msg by vm.message.collectAsState()
        if (msg != null) Text(msg ?: "", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(28.dp))
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(stringResource(com.app.myapplication.R.string.privacy_settings_body), Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        Text(if (isPremium) stringResource(com.app.myapplication.R.string.premium_footer_active) else stringResource(com.app.myapplication.R.string.premium_footer_free, com.app.myapplication.premium.FreePremiumManager.FREE_ITEM_LIMIT), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
    }
    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        val invalidMsg = stringResource(com.app.myapplication.R.string.lock_pin_invalid)
        val mismatchMsg = stringResource(com.app.myapplication.R.string.lock_pin_mismatch)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(stringResource(com.app.myapplication.R.string.lock_pin_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(com.app.myapplication.R.string.lock_pin_dialog_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.OutlinedTextField(pin, { pin = it.filter { c -> c.isDigit() }.take(8) }, label = { Text(stringResource(com.app.myapplication.R.string.lock_pin_label)) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.OutlinedTextField(pin2, { pin2 = it.filter { c -> c.isDigit() }.take(8) }, label = { Text(stringResource(com.app.myapplication.R.string.lock_pin_confirm)) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword), shape = RoundedCornerShape(12.dp))
                    if (pinError.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(pinError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !com.app.myapplication.security.PinHasher.isValidPinFormat(pin) -> pinError = invalidMsg
                        pin != pin2 -> pinError = mismatchMsg
                        else -> { vm.setAppLockWithPin(true, pin); showPinDialog = false; status = appLockOnMsg }
                    }
                }) { Text(stringResource(com.app.myapplication.R.string.lock_turn_on)) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(stringResource(com.app.myapplication.R.string.lock_cancel)) } }
        )
    }
}