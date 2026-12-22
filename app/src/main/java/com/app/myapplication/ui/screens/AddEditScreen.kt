package com.app.myapplication.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import android.text.format.DateFormat as AndroidDateFormat
import com.app.myapplication.R
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.CustomTemplate
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.TEMPLATES
import com.app.myapplication.data.Template
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import com.app.myapplication.ocr.BitmapLoader
import com.app.myapplication.ocr.MlKitTextRecognizer
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.UiMessage
import com.app.myapplication.ui.ValidationMessages
import com.app.myapplication.ui.localizedValidationMessage
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppChip
import com.app.myapplication.ui.design.components.AppDialog
import com.app.myapplication.ui.design.components.AppDatePickerDialog
import com.app.myapplication.ui.design.components.AppSearchField
import com.app.myapplication.ui.design.components.AppTextField
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.components.LeadDaysPicker
import com.app.myapplication.ui.design.components.MultiLeadDaysPicker
import com.app.myapplication.ui.design.components.Overline
import com.app.myapplication.ui.design.components.SectionTitle
import com.app.myapplication.ui.design.components.SwitchRow
import com.app.myapplication.ui.design.components.categoryColorPair
import com.app.myapplication.ui.design.components.categoryLabel
import com.app.myapplication.ui.design.components.formatDate
import com.app.myapplication.ui.design.components.recurrenceLabel
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassSheet
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.effects.HeroSurface
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.icons.categoryIcon
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.DenseCardPadding
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import java.time.LocalDate
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Add / edit flow rebuilt on the glass design system.
 *
 * All legacy fields are preserved (templates, OCR, free toggle, custom recurrence,
 * reminder lead, notes) and the free-limit bug is fixed: hitting the free cap on a new
 * item never reports an invalid cost anymore.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditScreen(
    vm: AppViewModel,
    existing: RenewalItem?,
    onDone: () -> Unit,
    onBack: () -> Unit,
    hazeState: HazeState? = null
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val stackQuickAdd = LocalDensity.current.fontScale >= 1.2f
    val locale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.getDefault()
    }
    val defaultCurrency by vm.settings.currencyCode.collectAsState(initial = MoneyUtils.defaultCurrencyCode())
    val defaultLead by vm.settings.defaultLeadDays.collectAsState(initial = 2)
    val items by vm.items.collectAsState()
    val customTemplates by vm.templates.collectAsState()
    val isPremium by vm.isPremium.collectAsState()
    val canAdd = remember(items, isPremium) { vm.canAdd() }
    val is24Hour = remember { AndroidDateFormat.is24HourFormat(context) }

    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var categoryKey by rememberSaveable(existing?.id) {
        mutableStateOf((existing?.category ?: RenewalCategory.SUBSCRIPTION).name)
    }
    var recurrenceKey by rememberSaveable(existing?.id) {
        mutableStateOf((existing?.recurrence ?: Recurrence.MONTHLY).name)
    }
    var costText by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.let { MoneyUtils.minorToText(it.costMinor) } ?: "")
    }
    var currency by rememberSaveable(existing?.id, defaultCurrency) {
        mutableStateOf(existing?.currencyCode ?: defaultCurrency)
    }
    var pickedEpochDay by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(7).toEpochDay())
    }
    var lead by rememberSaveable(existing?.id, defaultLead) {
        mutableStateOf(existing?.reminderLeadDays ?: defaultLead)
    }
    var customDaysText by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.customDays?.toString() ?: "30")
    }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var templateKey by rememberSaveable(existing?.id) { mutableStateOf(existing?.templateKey) }
    var reminderTime by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.reminderTimeMinutes ?: ReminderPlan.DEFAULT_TIME_MINUTES)
    }
    var extraLeadCsv by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.extraReminderLeadDays ?: "")
    }
    var isFree by rememberSaveable(existing?.id) {
        mutableStateOf(existing != null && existing.costMinor == 0L)
    }
    var showTemplates by rememberSaveable(existing?.id) { mutableStateOf(existing == null) }
    var query by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showSaveTemplate by remember { mutableStateOf(false) }
    var templateName by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var costError by remember { mutableStateOf<String?>(null) }
    var customError by remember { mutableStateOf<String?>(null) }
    var notesError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var ocrNotice by remember { mutableStateOf<String?>(null) }
    var ocrSucceeded by remember { mutableStateOf(true) }
    var scanning by remember { mutableStateOf(false) }

    // ---- Automatic form draft -------------------------------------------------
    // The in-progress form is persisted while typing (debounced) and on leave/dispose, then
    // restored the next time Add/Edit opens for the same item. Saving clears it.
    var draftReady by remember(existing?.id) { mutableStateOf(false) }
    var draftRestored by remember(existing?.id) { mutableStateOf(false) }
    var formFinished by remember { mutableStateOf(false) }

    fun buildDraft(): FormDraft = FormDraft(
        itemId = existing?.id ?: 0L,
        name = name,
        categoryKey = categoryKey,
        recurrenceKey = recurrenceKey,
        costText = costText,
        currency = currency,
        pickedEpochDay = pickedEpochDay,
        lead = lead,
        customDaysText = customDaysText,
        notes = notes,
        templateKey = templateKey,
        isFree = isFree,
        reminderTimeMinutes = reminderTime,
        extraLeadsCsv = extraLeadCsv,
        savedAtEpochMs = System.currentTimeMillis()
    )

    fun hasUnsavedInput(): Boolean {
        val baseName = existing?.name ?: ""
        val baseCost = existing?.let { MoneyUtils.minorToText(it.costMinor) } ?: ""
        val baseNotes = existing?.notes ?: ""
        val basePicked = existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(7).toEpochDay()
        val baseLead = existing?.reminderLeadDays ?: defaultLead
        val baseCategory = (existing?.category ?: RenewalCategory.SUBSCRIPTION).name
        val baseRecurrence = (existing?.recurrence ?: Recurrence.MONTHLY).name
        val baseCurrency = existing?.currencyCode ?: defaultCurrency
        val baseReminderTime = existing?.reminderTimeMinutes ?: ReminderPlan.DEFAULT_TIME_MINUTES
        val baseExtraLeads = existing?.extraReminderLeadDays ?: ""
        return name != baseName || costText != baseCost || notes != baseNotes ||
            pickedEpochDay != basePicked || lead != baseLead || categoryKey != baseCategory ||
            recurrenceKey != baseRecurrence || currency != baseCurrency ||
            templateKey != existing?.templateKey ||
            reminderTime != baseReminderTime || extraLeadCsv != baseExtraLeads
    }

    fun resetToDefaults() {
        name = existing?.name ?: ""
        categoryKey = (existing?.category ?: RenewalCategory.SUBSCRIPTION).name
        recurrenceKey = (existing?.recurrence ?: Recurrence.MONTHLY).name
        costText = existing?.let { MoneyUtils.minorToText(it.costMinor) } ?: ""
        currency = existing?.currencyCode ?: defaultCurrency
        pickedEpochDay = existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(7).toEpochDay()
        lead = existing?.reminderLeadDays ?: defaultLead
        reminderTime = existing?.reminderTimeMinutes ?: ReminderPlan.DEFAULT_TIME_MINUTES
        extraLeadCsv = existing?.extraReminderLeadDays ?: ""
        customDaysText = existing?.customDays?.toString() ?: "30"
        notes = existing?.notes ?: ""
        templateKey = existing?.templateKey
        isFree = existing != null && existing.costMinor == 0L
        showTemplates = existing == null
        nameError = null
        costError = null
        customError = null
        notesError = null
        formError = null
    }

    LaunchedEffect(existing?.id) {
        val draft = vm.loadFormDraft()
        if (draft != null && draft.itemId == (existing?.id ?: 0L)) {
            draft.name.takeIf { it.isNotBlank() }?.let { name = it }
            draft.categoryKey.takeIf { it.isNotBlank() }?.let { categoryKey = it }
            draft.recurrenceKey.takeIf { it.isNotBlank() }?.let { recurrenceKey = it }
            draft.costText.takeIf { it.isNotBlank() }?.let { costText = it }
            draft.currency.takeIf { it.isNotBlank() }?.let { currency = it }
            draft.pickedEpochDay?.let { pickedEpochDay = it }
            draft.lead?.let { lead = it }
            draft.customDaysText.takeIf { it.isNotBlank() }?.let { customDaysText = it }
            draft.notes.takeIf { it.isNotBlank() }?.let { notes = it }
            draft.templateKey?.let { templateKey = it }
            draft.reminderTimeMinutes?.let { reminderTime = it }
            draft.extraLeadsCsv?.let { extraLeadCsv = it }
            isFree = draft.isFree
            showTemplates = false
            draftRestored = true
        }
        draftReady = true
    }

    LaunchedEffect(
        draftReady, formFinished, name, categoryKey, recurrenceKey, costText, currency, pickedEpochDay,
        lead, customDaysText, notes, templateKey, isFree, reminderTime, extraLeadCsv
    ) {
        if (!draftReady || formFinished || !hasUnsavedInput()) return@LaunchedEffect
        delay(500)
        vm.saveFormDraft(buildDraft())
    }

    DisposableEffect(existing?.id) {
        onDispose {
            // Read the live state at dispose time: after a successful save `formFinished` is
            // already true, so the just-cleared draft is never resurrected.
            if (!formFinished && draftReady && hasUnsavedInput()) vm.saveFormDraft(buildDraft())
        }
    }

    // Scan feedback is transient: it clears itself instead of sticking around forever.
    LaunchedEffect(ocrNotice) {
        if (ocrNotice != null) {
            delay(7000)
            ocrNotice = null
        }
    }

    val category = remember(categoryKey) {
        runCatching { RenewalCategory.valueOf(categoryKey) }.getOrDefault(RenewalCategory.SUBSCRIPTION)
    }
    val recurrence = remember(recurrenceKey) {
        runCatching { Recurrence.valueOf(recurrenceKey) }.getOrDefault(Recurrence.MONTHLY)
    }
    val selectedLeads = remember(lead, extraLeadCsv) {
        (listOf(lead) + ReminderPlan.parseExtraCsv(extraLeadCsv)).distinct().sorted().toSet()
    }
    val pickerTemplates = remember(customTemplates) {
        customTemplates.map {
            Template(
                key = "custom_${it.id}",
                name = it.name,
                category = it.category,
                recurrence = it.recurrence,
                typicalCostMinor = it.costMinor.takeIf { c -> c > 0 },
                trialDays = null
            )
        } + TEMPLATES
    }

    val nameErrorText = localizedValidationMessage(nameError)
    val costErrorText = localizedValidationMessage(costError)
    val customErrorText = localizedValidationMessage(customError)
    val notesErrorText = localizedValidationMessage(notesError)
    val receiptReviewMsg = stringResource(R.string.receipt_review_msg)
    val receiptFailedMsg = stringResource(R.string.receipt_failed_msg)
    val checkFieldsMsg = stringResource(R.string.check_fields_error)
    val backLabel = stringResource(R.string.back_label)
    val scanReceiptLabel = stringResource(R.string.scan_receipt)
    val scanningReceiptLabel = stringResource(R.string.scanning_receipt)

    val ocrScope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scanning = true
            ocrNotice = null
            ocrScope.launch {
                val result = runCatching {
                    val bitmap = BitmapLoader.load(context, uri) ?: error("bitmap")
                    try {
                        MlKitTextRecognizer().recognize(bitmap)
                    } finally {
                        bitmap.recycle()
                    }
                }
                scanning = false
                result.fold(
                    onSuccess = { ocr ->
                        ocr.name?.takeIf { it.isNotBlank() }?.let {
                            name = it.take(Validation.MAX_NAME_LEN)
                            nameError = null
                        }
                        ocr.costMinor?.let {
                            costText = MoneyUtils.minorToText(it)
                            costError = null
                            isFree = false
                        }
                        ocr.currencyCode?.takeIf { it.isNotBlank() }?.let { currency = it }
                        ocr.dateEpochDay?.let { pickedEpochDay = it }
                        showTemplates = false
                        ocrSucceeded = true
                        ocrNotice = receiptReviewMsg
                    },
                    onFailure = {
                        ocrSucceeded = false
                        ocrNotice = receiptFailedMsg
                    }
                )
            }
        }
    }

    fun applyTemplate(template: Template) {
        name = template.name
        categoryKey = template.category.name
        recurrenceKey = if (template.category == RenewalCategory.TRIAL) {
            Recurrence.ONE_TIME.name
        } else {
            template.recurrence.name
        }
        templateKey = template.key
        if (template.typicalCostMinor != null) {
            costText = MoneyUtils.minorToText(template.typicalCostMinor)
            isFree = false
        } else {
            costText = ""
            isFree = true
        }
        if (template.trialDays != null) {
            pickedEpochDay = LocalDate.now().plusDays(template.trialDays.toLong()).toEpochDay()
        }
        nameError = null
        costError = null
        customError = null
        formError = null
        showTemplates = false
    }

    fun applyCustomTemplate(template: CustomTemplate) {
        name = template.name
        categoryKey = template.category.name
        recurrenceKey = template.recurrence.name
        templateKey = "custom_${template.id}"
        costText = if (template.costMinor > 0) MoneyUtils.minorToText(template.costMinor) else ""
        isFree = template.costMinor == 0L
        currency = template.currencyCode
        lead = template.reminderLeadDays.coerceIn(0, 30)
        extraLeadCsv = ""
        reminderTime = template.reminderTimeMinutes.coerceIn(0, 1439)
        template.customDays?.let { customDaysText = it.toString() }
        template.notes?.let { notes = it }
        nameError = null
        costError = null
        customError = null
        formError = null
        showTemplates = false
    }

    fun saveItem() {
        nameError = Validation.validateName(name)
        costError = if (isFree) null else Validation.validateCostText(costText)
        val customParsed = if (recurrence == Recurrence.CUSTOM_DAYS) {
            customDaysText.toIntOrNull() ?: 30
        } else {
            null
        }
        customError = if (recurrence == Recurrence.CUSTOM_DAYS) {
            Validation.validateCustomDays(customParsed)
        } else {
            null
        }
        notesError = Validation.validateNotes(notes)
        val currencyError = Validation.validateCurrencyCode(currency)
        val leadError = Validation.validateReminderLeadDays(lead.coerceIn(0, 30))
        val cost = if (isFree) 0L else MoneyUtils.parseToMinor(costText.ifBlank { "0" })
        val mergedLeads = (listOf(lead) + ReminderPlan.parseExtraCsv(extraLeadCsv)).distinct().sorted()
        val (saveLead, saveExtraCsv) = ReminderPlan.encodeLeads(mergedLeads, lead)

        val firstError = nameError ?: costError ?: customError ?: notesError ?: currencyError ?: leadError
        when {
            firstError != null -> {
                formError = ValidationMessages.localizeKey(firstError, context) ?: checkFieldsMsg
            }
            cost == null -> {
                costError = Validation.KEY_AMOUNT_INVALID
                formError = ValidationMessages.localizeKey(Validation.KEY_AMOUNT_INVALID, context)
                    ?: checkFieldsMsg
            }
            existing == null && !vm.canAdd() -> {
                // The free cap is not a validation problem: never flag the cost field.
                vm.message.value = UiMessage.FreeLimit
                formError = null
            }
            else -> {
                formError = null
                val item = RenewalItem(
                    id = existing?.id ?: 0L,
                    name = Validation.cleanName(name),
                    category = category,
                    costMinor = cost,
                    currencyCode = Validation.cleanCurrencyCode(currency),
                    startEpochDay = existing?.startEpochDay ?: LocalDate.now().toEpochDay(),
                    nextRenewalEpochDay = pickedEpochDay,
                    recurrence = recurrence,
                    customDays = customParsed,
                    reminderLeadDays = saveLead.coerceIn(
                        Validation.MIN_REMINDER_LEAD_DAYS,
                        Validation.MAX_REMINDER_LEAD_DAYS
                    ),
                    isActive = existing?.isActive ?: true,
                    notes = Validation.cleanNotes(notes),
                    templateKey = templateKey,
                    clientId = existing?.clientId ?: "",
                    updatedAtEpochMs = existing?.updatedAtEpochMs ?: 0L,
                    cancelledAtEpochDay = existing?.cancelledAtEpochDay,
                    cancelReason = existing?.cancelReason,
                    reminderTimeMinutes = ReminderPlan.sanitizeTimeMinutes(reminderTime),
                    extraReminderLeadDays = saveExtraCsv
                )
                if (existing == null) vm.save(item) else vm.update(item)
                formFinished = true
                vm.discardFormDraft()
                onDone()
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                hazeState = hazeState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                title = stringResource(
                    if (existing == null) R.string.add_item_title else R.string.edit_item_title
                ),
                onBack = {
                    if (!formFinished && draftReady && hasUnsavedInput()) vm.saveFormDraft(buildDraft())
                    onBack()
                },
                backContentDescription = backLabel
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.xs,
                    bottom = dockClearanceWithInsets()
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                if (existing == null && !canAdd) {
                    item {
                        InfoBanner(
                            text = stringResource(R.string.free_limit_banner),
                            icon = AppIcons.Lock,
                            container = AppTheme.tokens.warningContainer.toColor(),
                            content = AppTheme.tokens.onWarningContainer.toColor()
                        )
                    }
                }
                if (draftRestored) {
                    item {
                        InfoBanner(
                            text = stringResource(R.string.draft_restored),
                            icon = AppIcons.Refresh,
                            actionLabel = stringResource(R.string.draft_discard),
                            onAction = {
                                resetToDefaults()
                                vm.discardFormDraft()
                                draftRestored = false
                            }
                        )
                    }
                }
                ocrNotice?.let { notice ->
                    item {
                        InfoBanner(
                            text = notice,
                            icon = if (ocrSucceeded) AppIcons.CheckCircle else AppIcons.AlertTriangle,
                            actionLabel = stringResource(R.string.dismiss_action),
                            onAction = { ocrNotice = null },
                            container = if (ocrSucceeded) {
                                AppTheme.tokens.successContainer.toColor()
                            } else {
                                AppTheme.tokens.errorContainer.toColor()
                            },
                            content = if (ocrSucceeded) {
                                AppTheme.tokens.onSuccessContainer.toColor()
                            } else {
                                AppTheme.tokens.onErrorContainer.toColor()
                            }
                        )
                    }
                }

                if (existing == null) {
                    item {
                        HeroSurface(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.lg)) {
                                Overline(
                                    text = stringResource(R.string.quick_add_label),
                                    color = AppTheme.tokens.onHeroMuted.toColor()
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = stringResource(R.string.service_label),
                                    style = AppTheme.type.headlineSmall,
                                    color = AppTheme.tokens.onHero.toColor()
                                )
                                Spacer(Modifier.height(Spacing.md))
                                val quickAddButtons: @Composable (Modifier) -> Unit = { buttonModifier ->
                                    AppButton(
                                        label = if (scanning) scanningReceiptLabel else scanReceiptLabel,
                                        onClick = { photoPicker.launch("image/*") },
                                        modifier = buttonModifier,
                                        style = AppButtonStyle.TONAL,
                                        icon = AppIcons.Scan,
                                        enabled = !scanning,
                                        loading = scanning,
                                        compact = true
                                    )
                                    if (showTemplates) {
                                        AppButton(
                                            label = stringResource(R.string.custom_entry_action),
                                            onClick = { showTemplates = false },
                                            modifier = buttonModifier,
                                            style = AppButtonStyle.OUTLINE,
                                            icon = AppIcons.Edit,
                                            compact = true
                                        )
                                    } else {
                                        AppButton(
                                            label = stringResource(R.string.quick_add_label),
                                            onClick = { showTemplates = true },
                                            modifier = buttonModifier,
                                            style = AppButtonStyle.OUTLINE,
                                            icon = AppIcons.Sparkles,
                                            compact = true
                                        )
                                    }
                                }
                                if (stackQuickAdd) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        quickAddButtons(Modifier.fillMaxWidth())
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        quickAddButtons(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (existing == null && showTemplates) {
                    item {
                        SectionTitle(
                            title = stringResource(R.string.service_label),
                            overline = stringResource(R.string.quick_add_label),
                            actionLabel = stringResource(R.string.custom_entry_action),
                            onAction = { showTemplates = false }
                        )
                    }
                    item {
                        AppSearchField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = stringResource(R.string.search_services_hint)
                        )
                    }
                    val filtered = pickerTemplates.filter {
                        query.isBlank() ||
                            it.name.contains(query, ignoreCase = true) ||
                            it.key.contains(query, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            GlassCard(hazeState = hazeState) {
                                Text(
                                    text = stringResource(R.string.no_matching_items),
                                    style = AppTheme.type.bodyMedium,
                                    color = AppTheme.tokens.muted.toColor()
                                )
                            }
                        }
                    } else {
                        items(
                            items = filtered.chunked(2),
                            key = { row -> row.joinToString("|") { it.key } }
                        ) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                row.forEach { template ->
                                    TemplateCard(
                                        template = template,
                                        selected = templateKey == template.key && name == template.name,
                                        hazeState = hazeState,
                                        onClick = {
                                            val custom = customTemplates.firstOrNull { "custom_${it.id}" == template.key }
                                            if (custom != null) applyCustomTemplate(custom) else applyTemplate(template)
                                        },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    GlassCard(hazeState = hazeState) {
                        FormSectionLabel(stringResource(R.string.service_label))
                        Spacer(Modifier.height(Spacing.sm))
                        AppTextField(
                            value = name,
                            onValueChange = {
                                name = it.take(Validation.MAX_NAME_LEN)
                                nameError = null
                            },
                            label = stringResource(R.string.name_label),
                            placeholder = stringResource(R.string.name_hint),
                            isError = nameError != null,
                            supportingText = nameErrorText,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            )
                        )
                        Spacer(Modifier.height(Spacing.md))
                        Text(
                            text = stringResource(R.string.category_label),
                            style = AppTheme.type.labelMedium,
                            color = AppTheme.tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            RenewalCategory.entries.forEach { option ->
                                AppChip(
                                    label = categoryLabel(option),
                                    selected = category == option,
                                    onClick = {
                                        categoryKey = option.name
                                        if (option == RenewalCategory.TRIAL) {
                                            recurrenceKey = Recurrence.ONE_TIME.name
                                        }
                                    },
                                    leadingIcon = categoryIcon(option),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard(hazeState = hazeState) {
                        FormSectionLabel(stringResource(R.string.billing_label))
                        Spacer(Modifier.height(Spacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Recurrence.entries.forEach { option ->
                                AppChip(
                                    label = recurrenceLabel(option),
                                    selected = recurrence == option,
                                    onClick = { recurrenceKey = option.name },
                                    modifier = Modifier.heightIn(min = 40.dp)
                                )
                            }
                        }
                        if (recurrence == Recurrence.CUSTOM_DAYS) {
                            Spacer(Modifier.height(Spacing.sm))
                            AppTextField(
                                value = customDaysText,
                                onValueChange = {
                                    customDaysText = it.filter { ch -> ch.isDigit() }.take(4)
                                    customError = null
                                },
                                label = stringResource(R.string.every_n_days_label),
                                isError = customError != null,
                                supportingText = customErrorText,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                )
                            )
                        }
                        Spacer(Modifier.height(Spacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalAlignment = Alignment.Top
                        ) {
                            AppTextField(
                                value = costText,
                                onValueChange = { value ->
                                    costText = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12)
                                    costError = null
                                },
                                label = stringResource(R.string.cost_label),
                                placeholder = MoneyUtils.minorToText(0L),
                                isError = costError != null,
                                supportingText = costErrorText,
                                enabled = !isFree,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            PickerField(
                                label = stringResource(R.string.currency_label),
                                value = currency,
                                onClick = { showCurrencyPicker = true },
                                leadingIcon = AppIcons.Wallet,
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        SwitchRow(
                            title = stringResource(R.string.free_label),
                            subtitle = stringResource(R.string.cost_free_hint),
                            checked = isFree,
                            onCheckedChange = { checked ->
                                isFree = checked
                                if (checked) {
                                    costText = ""
                                    costError = null
                                }
                            }
                        )
                    }
                }

                item {
                    GlassCard(hazeState = hazeState) {
                        FormSectionLabel(stringResource(R.string.date_section_label))
                        Spacer(Modifier.height(Spacing.sm))
                        PickerField(
                            label = stringResource(
                                if (category == RenewalCategory.TRIAL) {
                                    R.string.trial_end_date_label
                                } else {
                                    R.string.next_renewal_date_label
                                }
                            ),
                            value = formatDate(pickedEpochDay),
                            onClick = { showDatePicker = true },
                            leadingIcon = AppIcons.Calendar,
                            onClickLabel = stringResource(R.string.pick_date_desc)
                        )
                        Spacer(Modifier.height(Spacing.lg))
                        FormSectionLabel(stringResource(R.string.reminder_section_label))
                        Spacer(Modifier.height(Spacing.sm))
                        PickerField(
                            label = stringResource(R.string.reminder_time_label),
                            value = ReminderPlan.formatTime(reminderTime, is24Hour, locale),
                            onClick = { showTimePicker = true },
                            leadingIcon = AppIcons.Clock
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = stringResource(R.string.reminder_leads_title),
                            style = AppTheme.type.titleSmall,
                            color = AppTheme.tokens.onSurface.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = stringResource(R.string.reminder_leads_hint),
                            style = AppTheme.type.bodySmall,
                            color = AppTheme.tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        MultiLeadDaysPicker(
                            selected = selectedLeads,
                            onSelectionChange = { newLeads ->
                                val (newPrimary, newExtras) = ReminderPlan.encodeLeads(newLeads, lead)
                                lead = newPrimary
                                extraLeadCsv = newExtras
                            }
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        val leadLabels = selectedLeads.sorted().map { days ->
                            if (days == 0) stringResource(R.string.lead_on_day)
                            else pluralStringResource(R.plurals.days_count, days, days)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppTheme.shapes.mdShape)
                                .background(AppTheme.tokens.surfaceHigh.toColor().copy(alpha = 0.55f))
                                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Bell,
                                contentDescription = null,
                                tint = AppTheme.tokens.primary.toColor(),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = stringResource(
                                    R.string.reminder_preview_line,
                                    ReminderPlan.formatTime(reminderTime, is24Hour, locale),
                                    leadLabels.joinToString(" \u00B7 ")
                                ),
                                style = AppTheme.type.bodySmall,
                                color = AppTheme.tokens.muted.toColor()
                            )
                        }
                    }
                }

                item {
                    GlassCard(hazeState = hazeState) {
                        FormSectionLabel(stringResource(R.string.template_label))
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.save_template_dialog_body),
                            style = AppTheme.type.bodySmall,
                            color = AppTheme.tokens.muted.toColor()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        AppButton(
                            label = stringResource(R.string.save_as_template_action),
                            onClick = {
                                templateName = name
                                showSaveTemplate = true
                            },
                            style = AppButtonStyle.OUTLINE,
                            icon = AppIcons.Copy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    GlassCard(hazeState = hazeState) {
                        FormSectionLabel(stringResource(R.string.notes_section_label))
                        Spacer(Modifier.height(Spacing.sm))
                        AppTextField(
                            value = notes,
                            onValueChange = {
                                notes = it.take(Validation.MAX_NOTES_LEN)
                                notesError = null
                            },
                            label = stringResource(R.string.notes_label),
                            placeholder = stringResource(R.string.notes_hint),
                            singleLine = false,
                            minLines = 4,
                            isError = notesError != null,
                            supportingText = notesErrorText,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done
                            )
                        )
                        Text(
                            text = "${notes.length}/${Validation.MAX_NOTES_LEN}",
                            style = AppTheme.type.bodySmall,
                            color = AppTheme.tokens.muted.toColor(),
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = Spacing.xxs)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
        ) {
            GlassCard(
                hazeState = hazeState,
                modifier = Modifier.fillMaxWidth(),
                shape = AppTheme.shapes.pill,
                contentPadding = PaddingValues(Spacing.xxs),
                elevation = 12.dp
            ) {
                if (formError != null) {
                    Text(
                        text = formError.orEmpty(),
                        style = AppTheme.type.bodySmall,
                        color = AppTheme.tokens.error.toColor(),
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xxs)
                    )
                }
                AppButton(
                    label = stringResource(
                        if (existing == null) R.string.save_reminder else R.string.save_changes
                    ),
                    onClick = { saveItem() },
                    modifier = Modifier.fillMaxWidth(),
                    icon = AppIcons.Check
                )
            }
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialEpochDay = pickedEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = { epochDay ->
                pickedEpochDay = epochDay
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = reminderTime / 60,
            initialMinute = reminderTime % 60,
            is24Hour = is24Hour
        )
        AppDialog(
            title = stringResource(R.string.reminder_time_picker_title),
            body = stringResource(R.string.reminder_time_picker_body),
            confirmLabel = stringResource(R.string.dialog_confirm),
            onConfirm = {
                reminderTime = ReminderPlan.sanitizeTimeMinutes(timeState.hour * 60 + timeState.minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
            dismissLabel = stringResource(R.string.cancel_label),
            icon = AppIcons.Clock,
            extraContent = { TimeInput(state = timeState) }
        )
    }

    if (showSaveTemplate) {
        AppDialog(
            title = stringResource(R.string.save_template_dialog_title),
            body = stringResource(R.string.save_template_dialog_body),
            confirmLabel = stringResource(R.string.save_as_template_action),
            onConfirm = {
                val cleaned = Validation.cleanName(templateName.ifBlank { name })
                if (cleaned.isNotBlank() && Validation.validateName(cleaned) == null) {
                    val cost = if (isFree) 0L else MoneyUtils.parseToMinor(costText.ifBlank { "0" }) ?: 0L
                    val customParsed = if (recurrence == Recurrence.CUSTOM_DAYS) customDaysText.toIntOrNull() else null
                    vm.saveCustomTemplate(
                        CustomTemplate(
                            name = cleaned,
                            category = category,
                            recurrence = recurrence,
                            costMinor = cost,
                            currencyCode = Validation.cleanCurrencyCode(currency),
                            reminderLeadDays = lead.coerceIn(0, 30),
                            customDays = customParsed?.takeIf { Validation.validateCustomDays(it) == null },
                            notes = Validation.cleanNotes(notes),
                            reminderTimeMinutes = ReminderPlan.sanitizeTimeMinutes(reminderTime)
                        ),
                        onSaved = { id -> templateKey = "custom_$id" }
                    )
                    showSaveTemplate = false
                }
            },
            onDismiss = { showSaveTemplate = false },
            dismissLabel = stringResource(R.string.cancel_label),
            icon = AppIcons.Copy,
            extraContent = {
                AppTextField(
                    value = templateName,
                    onValueChange = { templateName = it.take(Validation.MAX_NAME_LEN) },
                    label = stringResource(R.string.template_name_label),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showCurrencyPicker) {
        GlassSheet(
            hazeState = hazeState,
            onDismissRequest = { showCurrencyPicker = false }
        ) {
            Text(
                text = stringResource(R.string.currency_picker_title),
                style = AppTheme.type.headlineSmall,
                color = AppTheme.tokens.onSurface.toColor()
            )
            Spacer(Modifier.height(Spacing.sm))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(items = CURRENCIES, key = { it }) { code ->
                    val displayName = remember(code, locale) {
                        runCatching { Currency.getInstance(code).getDisplayName(locale) }
                            .getOrDefault(code)
                    }
                    CurrencyRow(
                        code = code,
                        displayName = displayName,
                        selected = code == currency,
                        onClick = {
                            currency = code
                            showCurrencyPicker = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: Template,
    selected: Boolean,
    hazeState: HazeState?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (container, content) = categoryColorPair(template.category)
    GlassCard(
        hazeState = hazeState,
        modifier = modifier.heightIn(min = 108.dp),
        shape = AppTheme.shapes.card,
        contentPadding = DenseCardPadding,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = categoryIcon(template.category),
                container = container,
                content = content,
                size = 36
            )
            Spacer(Modifier.weight(1f))
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = AppTheme.tokens.primary.toColor(),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = template.name,
            style = AppTheme.type.titleSmall,
            color = AppTheme.tokens.onSurface.toColor(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(
                R.string.template_meta,
                categoryLabel(template.category),
                recurrenceLabel(template.recurrence)
            ),
            style = AppTheme.type.bodySmall,
            color = AppTheme.tokens.muted.toColor(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    onClickLabel: String? = null
) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .glassSurface(hazeState = null, shape = shapes.control)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tokens.primary.toColor()),
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = tokens.muted.toColor(),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Spacing.sm))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = AppTheme.type.labelMedium,
                color = tokens.muted.toColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = AppTheme.type.titleMedium,
                color = tokens.onSurface.toColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = AppIcons.ChevronDown,
            contentDescription = null,
            tint = tokens.muted.toColor(),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CurrencyRow(
    code: String,
    displayName: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.smShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tokens.primary.toColor()),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = code,
                style = AppTheme.type.titleMedium,
                color = tokens.onSurface.toColor()
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = displayName,
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = tokens.primary.toColor(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Form group header: one step above field labels, below the screen title. */
@Composable
private fun FormSectionLabel(text: String) {
    Text(
        text = text,
        style = AppTheme.type.titleSmall,
        color = AppTheme.tokens.onSurface.toColor()
    )
}
