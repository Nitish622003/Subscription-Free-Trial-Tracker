package com.app.myapplication.ui.screens

import android.net.Uri
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.YearMonth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.CustomTemplate
import com.app.myapplication.data.DetectedDraft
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
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.HeroRingDecoration
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppDropdownField
import com.app.myapplication.ui.components.AppFilterChip
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppPickerField
import com.app.myapplication.ui.components.AppSegmentedControl
import com.app.myapplication.ui.components.AppSheet
import com.app.myapplication.ui.components.AppTextField
import com.app.myapplication.ui.components.AppTimePicker
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.EmeraldPill
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchChoiceChip
import com.app.myapplication.ui.components.StitchSegmented
import com.app.myapplication.ui.components.StitchSwitch
import com.app.myapplication.ui.components.TrackPill
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.MultiLeadDaysPicker
import com.app.myapplication.ui.components.Overline
import com.app.myapplication.ui.components.SearchField
import com.app.myapplication.ui.components.SectionTitle
import com.app.myapplication.ui.components.SwitchRow
import com.app.myapplication.ui.components.categoryIcon
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.formatDate
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.rememberAppTimePickerState
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.localizedValidationMessage
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor
import com.app.myapplication.ui.theme.withTnum
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Add / edit flow built on the renewal design system tokens and shared components.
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
    onOpenDrafts: () -> Unit = {},
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val stackQuickAdd = LocalDensity.current.fontScale >= 1.2f
    val locale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.getDefault()
    }
    val defaultCurrency by vm.settings.currencyCode.collectAsStateWithLifecycle(
        initialValue = MoneyUtils.defaultCurrencyCode()
    )
    val defaultLead by vm.settings.defaultLeadDays.collectAsStateWithLifecycle(initialValue = 2)
    val items by vm.items.collectAsStateWithLifecycle()
    val pendingDrafts by vm.pendingDrafts.collectAsStateWithLifecycle()
    val customTemplates by vm.templates.collectAsStateWithLifecycle()
    val isPremium by vm.isPremium.collectAsStateWithLifecycle()
    val canAdd = remember(items, isPremium) { vm.canAdd() }
    val is24Hour = remember { AndroidDateFormat.is24HourFormat(context) }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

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
    var currency by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.currencyCode ?: defaultCurrency)
    }
    var pickedEpochDay by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(3).toEpochDay())
    }
    var paymentMethod by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.paymentMethod.orEmpty())
    }
    var lead by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.reminderLeadDays ?: defaultLead)
    }
    var currencyTouched by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var leadTouched by rememberSaveable(existing?.id) { mutableStateOf(false) }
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
    var showTemplates by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showReminderDetails by rememberSaveable { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var loadedDraftName by rememberSaveable { mutableStateOf("") }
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
        paymentMethod = paymentMethod,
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
        val basePicked = existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(3).toEpochDay()
        val baseLead = existing?.reminderLeadDays ?: defaultLead
        val baseCategory = (existing?.category ?: RenewalCategory.SUBSCRIPTION).name
        val baseRecurrence = (existing?.recurrence ?: Recurrence.MONTHLY).name
        val baseCurrency = existing?.currencyCode ?: defaultCurrency
        val baseReminderTime = existing?.reminderTimeMinutes ?: ReminderPlan.DEFAULT_TIME_MINUTES
        val baseExtraLeads = existing?.extraReminderLeadDays ?: ""
        val basePayment = existing?.paymentMethod.orEmpty()
        val baseIsFree = existing != null && existing.costMinor == 0L
        val baseCustomDays = existing?.customDays?.toString() ?: "30"
        return name != baseName || costText != baseCost || notes != baseNotes ||
            pickedEpochDay != basePicked || lead != baseLead || categoryKey != baseCategory ||
            recurrenceKey != baseRecurrence || currency != baseCurrency ||
            templateKey != existing?.templateKey || paymentMethod != basePayment ||
            reminderTime != baseReminderTime || extraLeadCsv != baseExtraLeads ||
            isFree != baseIsFree || customDaysText != baseCustomDays
    }

    fun resetToDefaults() {
        name = existing?.name ?: ""
        categoryKey = (existing?.category ?: RenewalCategory.SUBSCRIPTION).name
        recurrenceKey = (existing?.recurrence ?: Recurrence.MONTHLY).name
        costText = existing?.let { MoneyUtils.minorToText(it.costMinor) } ?: ""
        currency = existing?.currencyCode ?: defaultCurrency
        pickedEpochDay = existing?.nextRenewalEpochDay ?: LocalDate.now().plusDays(3).toEpochDay()
        paymentMethod = existing?.paymentMethod.orEmpty()
        lead = existing?.reminderLeadDays ?: defaultLead
        currencyTouched = false
        leadTouched = false
        reminderTime = existing?.reminderTimeMinutes ?: ReminderPlan.DEFAULT_TIME_MINUTES
        extraLeadCsv = existing?.extraReminderLeadDays ?: ""
        customDaysText = existing?.customDays?.toString() ?: "30"
        notes = existing?.notes ?: ""
        templateKey = existing?.templateKey
        isFree = existing != null && existing.costMinor == 0L
        showTemplates = false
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
            notes = draft.notes
            paymentMethod = draft.paymentMethod
            draft.templateKey?.let { templateKey = it }
            draft.reminderTimeMinutes?.let { reminderTime = it }
            draft.extraLeadsCsv?.let { extraLeadCsv = it }
            isFree = draft.isFree
            showTemplates = false
            draftRestored = true
        }
        draftReady = true
    }

    LaunchedEffect(existing?.id, draftReady, draftRestored, defaultCurrency) {
        if (existing == null && draftReady && !draftRestored && !currencyTouched) {
            currency = defaultCurrency
        }
    }

    LaunchedEffect(existing?.id, draftReady, draftRestored, defaultLead) {
        if (existing == null && draftReady && !draftRestored && !leadTouched) {
            lead = defaultLead
        }
    }

    LaunchedEffect(
        draftReady, formFinished, name, categoryKey, recurrenceKey, costText, currency, pickedEpochDay,
        lead, customDaysText, notes, paymentMethod, templateKey, isFree, reminderTime, extraLeadCsv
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
                        ocr.currencyCode?.takeIf { it.isNotBlank() }?.let {
                            currency = it
                            currencyTouched = true
                        }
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
        currencyTouched = true
        leadTouched = true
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

    fun applyDraftToForm(draft: DetectedDraft) {
        val draftName = draft.parsedName?.takeIf { it.isNotBlank() } ?: draft.title
        name = draftName.take(Validation.MAX_NAME_LEN)
        draft.parsedCostMinor?.let { minor ->
            costText = MoneyUtils.minorToText(minor)
            isFree = minor == 0L
        }
        draft.parsedCurrencyCode?.takeIf { it.isNotBlank() }?.let {
            currency = it
            currencyTouched = true
        }
        draft.parsedEpochDay?.let { pickedEpochDay = it }
        val combined = draft.title + " " + draft.text + " " + draftName
        if (combined.contains("trial", ignoreCase = true)) {
            categoryKey = RenewalCategory.TRIAL.name
            recurrenceKey = Recurrence.ONE_TIME.name
        } else {
            categoryKey = RenewalCategory.PRODUCTIVITY_AI.name
            recurrenceKey = Recurrence.MONTHLY.name
        }
        loadedDraftName = draftName
        nameError = null
        costError = null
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
                    extraReminderLeadDays = saveExtraCsv,
                    paymentMethod = paymentMethod.take(40)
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
            .background(Stitch.canvas)
            .imePadding()
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppTopBar(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(
                    if (existing == null) R.string.add_item_title else R.string.edit_item_title
                ),
                onBack = {
                    if (!formFinished && draftReady && hasUnsavedInput()) vm.saveFormDraft(buildDraft())
                    onBack()
                },
                backContentDescription = backLabel,
                actions = {
                    EmeraldPill(
                        text = stringResource(
                            if (category == RenewalCategory.TRIAL) R.string.cat_trial else R.string.cat_subscription
                        )
                    )
                }
            )
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 412.dp)
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = Layout.edge,
                    end = Layout.edge,
                    top = Spacing.xs,
                    bottom = Spacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                if (existing == null) {
                    item(key = "type-toggle", contentType = "type_toggle") {
                        StitchSegmented(
                            options = listOf(
                                stringResource(R.string.cat_subscription),
                                stringResource(R.string.cat_trial)
                            ),
                            selectedIndex = if (category == RenewalCategory.TRIAL) 1 else 0,
                            onSelect = { index ->
                                if (index == 1) {
                                    categoryKey = RenewalCategory.TRIAL.name
                                    recurrenceKey = Recurrence.ONE_TIME.name
                                } else {
                                    categoryKey = RenewalCategory.SUBSCRIPTION.name
                                }
                            },
                            height = 36.dp,
                            style = RenewalTheme.typography.pillText,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (existing == null) {
                    item(key = "saved-drafts", contentType = "saved_drafts") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.add_saved_drafts),
                                        style = RenewalTheme.typography.sectionHeading,
                                        color = Stitch.ink
                                    )
                                    TrackPill(text = pendingDrafts.size.toString())
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (loadedDraftName.isNotBlank()) {
                                            stringResource(R.string.add_loaded_draft, loadedDraftName)
                                        } else {
                                            stringResource(R.string.add_auto_saved_offline)
                                        },
                                        style = RenewalTheme.typography.rowMetaBadge,
                                        color = Stitch.emeraldInk,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(R.string.add_manage_all),
                                        style = RenewalTheme.typography.pillText,
                                        color = Stitch.ink,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenDrafts)
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (pendingDrafts.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.add_no_drafts_yet),
                                    style = RenewalTheme.typography.rowMetaBadge,
                                    color = Stitch.slate,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                )
                            } else {
                                val nowMs = remember { System.currentTimeMillis() }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(items = pendingDrafts, key = { "strip-" + it.id }) { draft ->
                                        DraftStripCard(
                                            draft = draft,
                                            nowMs = nowMs,
                                            onReuse = { applyDraftToForm(draft) },
                                            onRemove = { vm.dismissDraft(draft) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (existing == null && !canAdd) {
                    item(key = "free-limit-banner", contentType = "banner") {
                        InfoBanner(
                            text = stringResource(R.string.free_limit_banner),
                            icon = Ms.Lock,
                            container = Stitch.amberPill,
                            content = Stitch.amberInk
                        )
                    }
                }
                if (draftRestored) {
                    item(key = "draft-restored-banner", contentType = "banner") {
                        InfoBanner(
                            text = stringResource(R.string.draft_restored),
                            icon = Ms.Sync,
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
                    item(key = "ocr-notice-banner", contentType = "banner") {
                        InfoBanner(
                            text = notice,
                            icon = if (ocrSucceeded) Ms.CheckCircle else Ms.Error,
                            actionLabel = stringResource(R.string.dismiss_action),
                            onAction = { ocrNotice = null },
                            container = if (ocrSucceeded) Stitch.emeraldPill else Stitch.crimsonPill,
                            content = if (ocrSucceeded) Stitch.emeraldInk else Stitch.crimsonInk
                        )
                    }
                }

                if (existing == null) {
                    item(key = "quick-fill", contentType = "quick_fill") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.add_quick_fill),
                                    style = RenewalTheme.typography.sectionHeading,
                                    color = Stitch.ink
                                )
                                Text(
                                    text = stringResource(R.string.add_tap_to_prefill),
                                    style = RenewalTheme.typography.rowMetaBadge,
                                    color = Stitch.slate
                                )
                            }
                            val presets = listOf("claude", "notion", "youtube_premium", "google_one")
                                .mapNotNull { key -> pickerTemplates.firstOrNull { it.key == key } }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(items = presets, key = { "preset-" + it.key }) { preset ->
                                    QuickFillPresetPill(
                                        name = preset.name,
                                        category = preset.category,
                                        onClick = { applyTemplate(preset) }
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Stitch.emeraldPill)
                                        .clickable(enabled = !scanning, role = androidx.compose.ui.semantics.Role.Button) {
                                            photoPicker.launch("image/*")
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Scan,
                                        contentDescription = null,
                                        tint = Stitch.emeraldInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (scanning) scanningReceiptLabel else scanReceiptLabel,
                                        style = RenewalTheme.typography.pillText,
                                        color = Stitch.emeraldInk,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Stitch.card)
                                        .border(1.dp, Stitch.hairline, CircleShape)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                            showTemplates = !showTemplates
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showTemplates) AppIcons.Edit else AppIcons.Sparkles,
                                        contentDescription = null,
                                        tint = Stitch.ink,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (showTemplates) R.string.custom_entry_action else R.string.quick_add_label
                                        ),
                                        style = RenewalTheme.typography.pillText.copy(fontWeight = FontWeight.Medium),
                                        color = Stitch.ink,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (existing == null && showTemplates) {
                    item(key = "templates-header", contentType = "section_header") {
                        SectionTitle(
                            title = stringResource(R.string.service_label),
                            overline = stringResource(R.string.quick_add_label),
                            actionLabel = stringResource(R.string.custom_entry_action),
                            onAction = { showTemplates = false }
                        )
                    }
                    item(key = "templates-card", contentType = "search_field") {
                        val filtered = pickerTemplates.filter {
                            query.isBlank() ||
                                it.name.contains(query, ignoreCase = true) ||
                                it.key.contains(query, ignoreCase = true)
                        }
                        AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                            SearchField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = stringResource(R.string.search_services_hint)
                            )
                            Spacer(Modifier.height(10.dp))
                            if (filtered.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.no_matching_items),
                                    style = RenewalTheme.typography.bodyMedium,
                                    color = Stitch.slate
                                )
                            } else {
                                val selectedIndex = filtered.indexOfFirst {
                                    it.key == templateKey && it.name == name
                                }
                                AppDropdownField(
                                    label = stringResource(R.string.service_label),
                                    value = filtered.getOrNull(selectedIndex)?.name
                                        ?: stringResource(R.string.choose_service_hint),
                                    options = filtered.map { it.name },
                                    selectedIndex = selectedIndex,
                                    onSelect = { index ->
                                        filtered.getOrNull(index)?.let { template ->
                                            val custom = customTemplates.firstOrNull { "custom_${it.id}" == template.key }
                                            if (custom != null) applyCustomTemplate(custom) else applyTemplate(template)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(key = "form-service-billing", contentType = "form_card") {
                    val currencySymbol = remember(currency) {
                        runCatching { Currency.getInstance(currency).symbol }.getOrDefault(currency)
                    }
                    AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = stringResource(R.string.add_service_name),
                            style = RenewalTheme.typography.fieldLabel,
                            color = Stitch.slate
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Stitch.canvas)
                                .then(
                                    if (nameError != null) {
                                        Modifier.border(1.dp, Stitch.crimson, RoundedCornerShape(12.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (name.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.name_hint),
                                    style = RenewalTheme.typography.fieldValue,
                                    color = Stitch.slate.copy(alpha = 0.60f)
                                )
                            }
                            BasicTextField(
                                value = name,
                                onValueChange = {
                                    name = it.take(Validation.MAX_NAME_LEN)
                                    nameError = null
                                },
                                singleLine = true,
                                textStyle = RenewalTheme.typography.fieldValue.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = Stitch.ink
                                ),
                                cursorBrush = SolidColor(Stitch.emerald),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (nameErrorText != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = nameErrorText,
                                style = RenewalTheme.typography.fieldLabel,
                                color = Stitch.crimsonInk
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(Layout.hairline)
                                .background(Stitch.track)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.add_billing_amount),
                                style = RenewalTheme.typography.fieldLabel,
                                color = Stitch.slate
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Stitch.canvas)
                                    .clickable(role = androidx.compose.ui.semantics.Role.Button) { showCurrencyPicker = true }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$currency ($currencySymbol)",
                                    style = RenewalTheme.typography.pillText.withTnum(),
                                    color = Stitch.ink,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Ms.ExpandMore,
                                    contentDescription = stringResource(R.string.currency_label),
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = currencySymbol,
                                style = RenewalTheme.typography.heroFigureDecimal,
                                color = if (isFree) Stitch.slate.copy(alpha = 0.45f) else Stitch.ink.copy(alpha = 0.70f)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (costText.isEmpty()) {
                                    Text(
                                        text = MoneyUtils.minorToText(0L),
                                        style = RenewalTheme.typography.amountInput,
                                        color = Stitch.slate.copy(alpha = if (isFree) 0.30f else 0.45f),
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = if (isFree) "" else costText,
                                    onValueChange = { value ->
                                        costText = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12)
                                        costError = null
                                    },
                                    enabled = !isFree,
                                    singleLine = true,
                                    textStyle = RenewalTheme.typography.amountInput.copy(color = Stitch.ink),
                                    cursorBrush = SolidColor(Stitch.emerald),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (costErrorText != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = costErrorText,
                                style = RenewalTheme.typography.fieldLabel,
                                color = Stitch.crimsonInk
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SwitchRow(
                            title = stringResource(R.string.free_label),
                            subtitle = stringResource(R.string.cost_free_hint),
                            checked = isFree,
                            horizontalPadding = 0.dp,
                            onCheckedChange = { checked ->
                                isFree = checked
                                if (checked) {
                                    costText = ""
                                    costError = null
                                }
                            }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.add_billing_cycle),
                            style = RenewalTheme.typography.fieldLabel,
                            color = Stitch.slate
                        )
                        Spacer(Modifier.height(8.dp))
                        val primaryCycles = listOf(Recurrence.WEEKLY, Recurrence.MONTHLY, Recurrence.YEARLY)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            primaryCycles.forEach { option ->
                                StitchChoiceChip(
                                    label = recurrenceLabel(option),
                                    selected = recurrence == option,
                                    onClick = { recurrenceKey = option.name },
                                    modifier = Modifier.weight(1f),
                                    height = 42.dp
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(Recurrence.CUSTOM_DAYS, Recurrence.ONE_TIME).forEach { option ->
                                AppFilterChip(
                                    label = recurrenceLabel(option),
                                    selected = recurrence == option,
                                    onClick = { recurrenceKey = option.name }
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
                    }
                }

                item(key = "form-schedule", contentType = "form_card") {
                    val pickedDateFormatter = rememberDateFormatter("MMM d, yyyy")
                    val pickedText = LocalDate.ofEpochDay(pickedEpochDay).format(pickedDateFormatter)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.add_schedule_details),
                                style = RenewalTheme.typography.sectionHeading,
                                color = Stitch.ink
                            )
                            Text(
                                text = stringResource(R.string.add_offline_first),
                                style = RenewalTheme.typography.rowMetaBadge,
                                color = Stitch.slate
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val shapes = RenewalTheme.shapes
                            // Row 0: Next billing date
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.rowShape(0, 4))
                                    .background(Stitch.card)
                                    .border(1.dp, Stitch.hairline, shapes.rowShape(0, 4))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Ms.Event,
                                    contentDescription = null,
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (category == RenewalCategory.TRIAL) {
                                            R.string.trial_end_date_label
                                        } else {
                                            R.string.add_next_billing_date
                                        }
                                    ),
                                    style = RenewalTheme.typography.fieldValue,
                                    color = Stitch.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Stitch.canvas)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { showDatePicker = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = pickedText,
                                        style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.SemiBold).withTnum(),
                                        color = Stitch.ink,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Ms.ExpandMore,
                                        contentDescription = null,
                                        tint = Stitch.slate,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            // Row 1: Category
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.rowShape(1, 4))
                                    .background(Stitch.card)
                                    .border(1.dp, Stitch.hairline, shapes.rowShape(1, 4))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Ms.Category,
                                    contentDescription = null,
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.category_label),
                                    style = RenewalTheme.typography.fieldValue,
                                    color = Stitch.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Stitch.canvas)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { showCategorySheet = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = categoryLabel(category),
                                        style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                                        color = Stitch.ink,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Ms.ExpandMore,
                                        contentDescription = null,
                                        tint = Stitch.slate,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            // Row 2: Payment method
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.rowShape(2, 4))
                                    .background(Stitch.card)
                                    .border(1.dp, Stitch.hairline, shapes.rowShape(2, 4))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Ms.CreditCard,
                                    contentDescription = null,
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.add_payment_method),
                                    style = RenewalTheme.typography.fieldValue,
                                    color = Stitch.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Stitch.canvas)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { showPaymentSheet = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = paymentMethod.ifBlank { stringResource(R.string.detail_payment_not_set) },
                                        style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.SemiBold).withTnum(),
                                        color = if (paymentMethod.isBlank()) Stitch.slate else Stitch.ink,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Ms.ExpandMore,
                                        contentDescription = null,
                                        tint = Stitch.slate,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            // Row 3: Renewal alert
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.rowShape(3, 4))
                                    .background(Stitch.card)
                                    .border(1.dp, Stitch.hairline, shapes.rowShape(3, 4))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Ms.NotificationsActive,
                                    contentDescription = null,
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.add_renewal_alert),
                                        style = RenewalTheme.typography.fieldValue,
                                        color = Stitch.ink,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = when {
                                            lead <= 0 -> stringResource(R.string.add_notify_today)
                                            lead == 1 -> stringResource(R.string.add_notify_1day)
                                            else -> stringResource(R.string.add_notify_before, lead)
                                        },
                                        style = RenewalTheme.typography.rowMetaBadge,
                                        color = Stitch.slate,
                                        maxLines = 2
                                    )
                                }
                                StitchSwitch(
                                    checked = lead > 0,
                                    onCheckedChange = { enabled ->
                                        lead = if (enabled) defaultLead.coerceAtLeast(1) else 0
                                        leadTouched = true
                                    }
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.add_reminder_details),
                            style = RenewalTheme.typography.pillText,
                            color = Stitch.emeraldInk,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                    showReminderDetails = !showReminderDetails
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        if (showReminderDetails) {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                FormSectionLabel(stringResource(R.string.reminder_section_label))
                                Spacer(Modifier.height(Spacing.sm))
                                AppPickerField(
                                    label = stringResource(R.string.reminder_time_label),
                                    value = ReminderPlan.formatTime(reminderTime, is24Hour, locale),
                                    onClick = { showTimePicker = true },
                                    leadingIcon = Ms.Timer
                                )
                                Spacer(Modifier.height(Spacing.sm))
                                Text(
                                    text = stringResource(R.string.reminder_leads_title),
                                    style = RenewalTheme.typography.titleSmall,
                                    color = Stitch.ink
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = stringResource(R.string.reminder_leads_hint),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = Stitch.slate
                                )
                                Spacer(Modifier.height(Spacing.xs))
                                MultiLeadDaysPicker(
                                    selected = selectedLeads,
                                    onSelectionChange = { newLeads ->
                                        val (newPrimary, newExtras) = ReminderPlan.encodeLeads(newLeads, lead)
                                        lead = newPrimary
                                        leadTouched = true
                                        extraLeadCsv = newExtras
                                    }
                                )
                                Spacer(Modifier.height(Spacing.xs))
                                val leadLabels = selectedLeads.sorted().map { days ->
                                    if (days == 0) stringResource(R.string.lead_on_day)
                                    else pluralStringResource(R.plurals.days_count, days, days)
                                }
                                val leadTemplate = stringResource(R.string.meta_pair)
                                val leadsText = leadLabels.drop(1).fold(leadLabels.firstOrNull().orEmpty()) { acc, label ->
                                    String.format(locale, leadTemplate, acc, label)
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RenewalTheme.shapes.shape,
                                    color = Stitch.canvas
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Ms.Notifications,
                                            contentDescription = null,
                                            tint = Stitch.emeraldInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(Spacing.xs))
                                        Text(
                                            text = stringResource(
                                                R.string.reminder_preview_line,
                                                ReminderPlan.formatTime(reminderTime, is24Hour, locale),
                                                leadsText
                                            ),
                                            style = RenewalTheme.typography.bodySmall,
                                            color = Stitch.slate
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "form-template", contentType = "form_card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        FormSectionLabel(stringResource(R.string.template_label))
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.save_template_dialog_body),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.slate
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

                item(key = "form-notes", contentType = "form_card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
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
                            text = stringResource(R.string.notes_counter, notes.length, Validation.MAX_NOTES_LEN),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.slate,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = Spacing.xxs)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Stitch.card)
                    // The root already handles the IME; only add the navigation-bar inset while
                    // the keyboard is closed so the bar never floats twice above the keyboard.
                    .then(if (imeVisible) Modifier else Modifier.navigationBarsPadding())
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(Layout.hairline)
                        .background(Stitch.hairline)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 412.dp)
                        .fillMaxWidth()
                ) {
                    if (formError != null) {
                        Text(
                            text = formError.orEmpty(),
                            style = RenewalTheme.typography.modalBody,
                            color = Stitch.crimsonInk,
                            modifier = Modifier.padding(horizontal = Layout.edge, vertical = Spacing.xxs)
                        )
                    }
                    Layout(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = Spacing.sm),
                        content = {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(CircleShape)
                                    .background(Stitch.canvas)
                                    .clickable {
                                        if (!formFinished && draftReady && hasUnsavedInput()) vm.saveFormDraft(buildDraft())
                                        onBack()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.cancel_label),
                                    style = RenewalTheme.typography.buttonLabel,
                                    color = Stitch.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = AutoSizePresets.button
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(CircleShape)
                                    .background(Stitch.canvas)
                                    .clickable {
                                        vm.saveFormDraft(buildDraft())
                                        onBack()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Ms.BookmarkAdd,
                                    contentDescription = null,
                                    tint = Stitch.ink,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.add_save_draft_action),
                                    style = RenewalTheme.typography.buttonLabel,
                                    color = Stitch.ink,
                                    modifier = Modifier.padding(start = 4.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = AutoSizePresets.button
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(CircleShape)
                                    .background(Stitch.emeraldSolid)
                                    .clickable { saveItem() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (existing == null) R.string.add_save_subscription else R.string.save_changes
                                    ),
                                    style = RenewalTheme.typography.buttonLabel,
                                    color = Stitch.onEmeraldSolid,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = AutoSizePresets.button
                                )
                            }
                        }
                    ) { measurables, constraints ->
                        val gap = 8.dp.roundToPx()
                        val maxW = constraints.maxWidth
                        val cancelM = measurables[0]
                        val draftM = measurables[1]
                        val saveM = measurables[2]
                        val cancelPref = cancelM.maxIntrinsicWidth(Constraints.Infinity)
                        val draftPref = draftM.maxIntrinsicWidth(Constraints.Infinity)
                        val savePref = saveM.maxIntrinsicWidth(Constraints.Infinity)

                        if (cancelPref + draftPref + savePref + gap * 2 <= maxW) {
                            val saveW = (maxW - cancelPref - draftPref - gap * 2).coerceAtLeast(savePref)
                            val cancelP = cancelM.measure(Constraints(minWidth = cancelPref, maxWidth = cancelPref))
                            val draftP = draftM.measure(Constraints(minWidth = draftPref, maxWidth = draftPref))
                            val saveP = saveM.measure(Constraints(minWidth = saveW, maxWidth = saveW))
                            val rowH = maxOf(cancelP.height, draftP.height, saveP.height)
                            layout(maxW, rowH) {
                                var x = 0
                                cancelP.placeRelative(x, (rowH - cancelP.height) / 2)
                                x += cancelP.width + gap
                                draftP.placeRelative(x, (rowH - draftP.height) / 2)
                                x += draftP.width + gap
                                saveP.placeRelative(x, (rowH - saveP.height) / 2)
                            }
                        } else {
                            val rowGap = 8.dp.roundToPx()
                            val cancelW: Int
                            val draftW: Int
                            if (cancelPref + draftPref + gap <= maxW) {
                                val extra = maxW - gap - cancelPref - draftPref
                                cancelW = cancelPref + extra / 3
                                draftW = maxW - gap - cancelW
                            } else {
                                cancelW = (maxW - gap) / 2
                                draftW = maxW - gap - cancelW
                            }
                            val cancelP = cancelM.measure(Constraints(minWidth = cancelW, maxWidth = cancelW))
                            val draftP = draftM.measure(Constraints(minWidth = draftW, maxWidth = draftW))
                            val row1H = maxOf(cancelP.height, draftP.height)
                            val saveP = saveM.measure(Constraints(minWidth = maxW, maxWidth = maxW))
                            val totalH = row1H + rowGap + saveP.height
                            layout(maxW, totalH) {
                                cancelP.placeRelative(0, (row1H - cancelP.height) / 2)
                                draftP.placeRelative(cancelW + gap, (row1H - draftP.height) / 2)
                                saveP.placeRelative(0, row1H + rowGap)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        StitchDatePickerDialog(
            initialEpochDay = pickedEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = { epochDay ->
                pickedEpochDay = epochDay
                showDatePicker = false
            }
        )
    }

    if (showCategorySheet) {
        AppSheet(onDismissRequest = { showCategorySheet = false }) {
            Text(
                text = stringResource(R.string.category_label),
                style = RenewalTheme.typography.modalTitle,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                RenewalCategory.entries.forEach { option ->
                    AppFilterChip(
                        label = categoryLabel(option),
                        selected = category == option,
                        onClick = {
                            categoryKey = option.name
                            if (option == RenewalCategory.TRIAL) {
                                recurrenceKey = Recurrence.ONE_TIME.name
                            }
                            showCategorySheet = false
                        },
                        leadingIcon = categoryIcon(option)
                    )
                }
            }
        }
    }

    if (showPaymentSheet) {
        val defaultPaymentPresets = remember {
            listOf("Apple Pay", "Credit Card", "Debit Card", "PayPal")
        }
        val paymentOptions = remember(items) {
            val persisted = items.mapNotNull { it.paymentMethod.trim().takeIf(String::isNotBlank) }
            (persisted + defaultPaymentPresets).distinct()
        }
        var customPayment by remember(showPaymentSheet) {
            mutableStateOf(
                if (paymentMethod.isNotBlank() && paymentMethod !in paymentOptions) paymentMethod else ""
            )
        }
        AppSheet(onDismissRequest = { showPaymentSheet = false }) {
            Text(
                text = stringResource(R.string.add_payment_method),
                style = RenewalTheme.typography.modalTitle,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                paymentOptions.forEach { option ->
                    val selected = paymentMethod == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (selected) Stitch.emeraldPill else Stitch.canvas)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                paymentMethod = option
                                showPaymentSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option,
                            style = RenewalTheme.typography.rowTitle.withTnum(),
                            color = Stitch.ink,
                            maxLines = 1
                        )
                        if (selected) {
                            Icon(
                                imageVector = Ms.Check,
                                contentDescription = null,
                                tint = Stitch.emeraldInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (paymentMethod.isBlank()) Stitch.emeraldPill else Stitch.canvas)
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                            paymentMethod = ""
                            showPaymentSheet = false
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.detail_payment_not_set),
                        style = RenewalTheme.typography.rowTitle,
                        color = Stitch.slate,
                        maxLines = 1
                    )
                    if (paymentMethod.isBlank()) {
                        Icon(
                            imageVector = Ms.Check,
                            contentDescription = null,
                            tint = Stitch.emeraldInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    AppTextField(
                        value = customPayment,
                        onValueChange = { customPayment = it.take(40) },
                        label = stringResource(R.string.custom_entry_action),
                        placeholder = stringResource(R.string.add_payment_method),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        label = stringResource(R.string.dialog_confirm),
                        onClick = {
                            val trimmed = customPayment.trim().take(40)
                            if (trimmed.isNotEmpty()) {
                                paymentMethod = trimmed
                                showPaymentSheet = false
                            }
                        },
                        enabled = customPayment.isNotBlank(),
                        compact = true
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberAppTimePickerState(
            initialHour = reminderTime / 60,
            initialMinute = reminderTime % 60,
            is24Hour = is24Hour
        )
        AppSheet(onDismissRequest = { showTimePicker = false }) {
            Text(
                text = stringResource(R.string.reminder_time_picker_title),
                style = RenewalTheme.typography.modalTitle,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = stringResource(R.string.reminder_time_picker_body),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.md))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppTimePicker(state = timeState)
            }
            Spacer(Modifier.height(Spacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AppButton(
                    label = stringResource(R.string.cancel_label),
                    onClick = { showTimePicker = false },
                    style = AppButtonStyle.OUTLINE,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    label = stringResource(R.string.dialog_confirm),
                    onClick = {
                        reminderTime = ReminderPlan.sanitizeTimeMinutes(timeState.hour * 60 + timeState.minute)
                        showTimePicker = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
        AppSheet(onDismissRequest = { showCurrencyPicker = false }) {
            Text(
                text = stringResource(R.string.currency_picker_title),
                style = RenewalTheme.typography.modalTitle,
                color = Stitch.ink
            )
            Spacer(Modifier.height(Spacing.sm))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(items = CURRENCIES, key = { it }, contentType = { "currency_row" }) { code ->
                    val displayName = remember(code, locale) {
                        runCatching { Currency.getInstance(code).getDisplayName(locale) }
                            .getOrDefault(code)
                    }
                    ListRow(
                        title = code,
                        subtitle = displayName,
                        trailingContent = if (code == currency) {
                            {
                                Icon(
                                    imageVector = Ms.Check,
                                    contentDescription = null,
                                    tint = Stitch.emeraldInk
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            currency = code
                            currencyTouched = true
                            showCurrencyPicker = false
                        }
                    )
                }
            }
        }
    }
}

/** Saved-draft strip card from the mock Add screen (216dp, reuse + remove). */
@Composable
private fun DraftStripCard(
    draft: DetectedDraft,
    nowMs: Long,
    onReuse: () -> Unit,
    onRemove: () -> Unit
) {
    val draftName = draft.parsedName?.takeIf { it.isNotBlank() }
        ?: draft.title.trim().ifBlank { stringResource(R.string.drafts_untitled) }
    val amount = MoneyUtils.format(
        draft.parsedCostMinor ?: 0L,
        draft.parsedCurrencyCode?.takeIf { it.isNotBlank() } ?: MoneyUtils.defaultCurrencyCode()
    )
    val cycle = draft.text.substringBefore("\u00b7").trim().takeIf { it.isNotBlank() }
        ?: stringResource(R.string.rec_monthly)
    val tag = if (draft.sourcePackage.isBlank()) {
        stringResource(R.string.add_saved_template_tag)
    } else {
        val minutes = (((nowMs - draft.createdAtEpochMs) / 60_000L).coerceAtLeast(1L)).toInt()
        stringResource(R.string.add_auto_saved_ago, minutes)
    }
    val removeLabel = stringResource(R.string.add_remove_draft, draftName)
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .width(216.dp)
            .clip(shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onReuse),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = draftName,
                    style = RenewalTheme.typography.compactCardTitle,
                    color = Stitch.ink,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.meta_pair, amount, cycle),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.ink,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Ms.Close,
                    contentDescription = removeLabel,
                    tint = Stitch.slate,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(Layout.hairline)
                .background(Stitch.track)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = tag,
                style = RenewalTheme.typography.compactCardMeta,
                color = Stitch.slate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = AutoSizePresets.navLabel,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.add_reuse),
                style = RenewalTheme.typography.compactCardMeta.copy(fontWeight = FontWeight.SemiBold),
                color = Stitch.emeraldInk,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onReuse)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

/** Quick-fill preset pill from the mock Add screen (monogram tile + service name). */
@Composable
private fun QuickFillPresetPill(
    name: String,
    category: RenewalCategory,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ServiceMonogram(name = name, category = category, size = 20.dp, radius = 6.dp)
        Text(
            text = name,
            style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.Medium),
            color = Stitch.ink,
            maxLines = 1
        )
    }
}

/** Form group header: one step above field labels, below the screen title. */
@Composable
private fun FormSectionLabel(text: String) {
    Text(
        text = text,
        style = RenewalTheme.typography.sectionHeading,
        color = Stitch.ink
    )
}

// ---------------------------------------------------------------------------
// Custom Stitch date picker (mock `DatePickerCard`): squircle dialog with
// billing-date headline, quick chips, month grid and canvas/60 footer.
// ---------------------------------------------------------------------------

@Composable
private fun StitchDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var pickedEpochDay by rememberSaveable { mutableStateOf(initialEpochDay) }
    var monthStartEpochDay by rememberSaveable {
        mutableStateOf(LocalDate.ofEpochDay(initialEpochDay).withDayOfMonth(1).toEpochDay())
    }
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.getDefault()
    }
    val weekdayLabels = remember(locale) {
        listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        ).map { it.getDisplayName(java.time.format.TextStyle.NARROW, locale) }
    }
    val today = remember { LocalDate.now() }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthStartEpochDay))
    val picked = LocalDate.ofEpochDay(pickedEpochDay)
    val headlineFormatter = rememberDateFormatter("EEE, MMM d")
    val monthFormatter = rememberDateFormatter("MMMM yyyy")
    val yearFormatter = rememberDateFormatter("yyyy")
    val quickChips = listOf(
        stringResource(R.string.calendar_today) to today,
        stringResource(R.string.dp_plus_days, 3) to today.plusDays(3),
        stringResource(R.string.dp_end_of_month) to today.withDayOfMonth(today.lengthOfMonth())
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Stitch.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = Layout.edge),
            contentAlignment = Alignment.Center
        ) {
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 376.dp)
                    .shadow(20.dp, cardShape)
                    .clip(cardShape)
                    .background(Stitch.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // Header: "Select billing date" + year, headline + calendar icon, quick chips.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.dp_select_billing_date).uppercase(),
                            style = RenewalTheme.typography.overline,
                            color = Stitch.slate
                        )
                        Text(
                            text = month.format(yearFormatter),
                            style = RenewalTheme.typography.rowMetaBadge,
                            color = Stitch.slate
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = picked.format(headlineFormatter),
                            style = RenewalTheme.typography.subScreenTitle.withTnum(),
                            color = Stitch.ink,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = AutoSizePresets.subScreenTitle,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Stitch.canvas),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Ms.CalendarToday,
                                contentDescription = null,
                                tint = Stitch.slate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickChips.forEach { (label, date) ->
                            val active = picked == date
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) Stitch.emeraldPill else Stitch.canvas)
                                    .clickable { pickedEpochDay = date.toEpochDay() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = RenewalTheme.typography.compactCardMeta.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) Stitch.emeraldInk else Stitch.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(Layout.hairline)
                        .background(Stitch.track)
                )
                // Month header + weekday letters + day grid.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = month.format(monthFormatter),
                            style = RenewalTheme.typography.buttonLabel,
                            color = Stitch.ink
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        monthStartEpochDay = month.minusMonths(1)
                                            .atDay(1).toEpochDay()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Ms.ChevronLeft,
                                    contentDescription = stringResource(R.string.calendar_prev_month),
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        monthStartEpochDay = month.plusMonths(1)
                                            .atDay(1).toEpochDay()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Ms.ChevronRight,
                                    contentDescription = stringResource(R.string.calendar_next_month),
                                    tint = Stitch.slate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        weekdayLabels.forEach { letter ->
                            Text(
                                text = letter,
                                style = RenewalTheme.typography.compactCardMeta.copy(fontWeight = FontWeight.SemiBold),
                                color = Stitch.slate,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    val leadingBlanks = month.atDay(1).dayOfWeek.value % 7
                    val cells = leadingBlanks + month.lengthOfMonth()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (0 until cells).chunked(7).forEach { weekCells ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                weekCells.forEach { index ->
                                    val day = index - leadingBlanks + 1
                                    if (day < 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val date = month.atDay(day)
                                        DatePickerDayCell(
                                            date = date,
                                            today = today,
                                            picked = picked,
                                            onClick = { pickedEpochDay = date.toEpochDay() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // Footer: Cancel / Confirm date on canvas/60.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Stitch.canvas.copy(alpha = 0.60f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = stringResource(R.string.cancel_label),
                        style = RenewalTheme.typography.pillText,
                        color = Stitch.slate,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Stitch.emeraldSolid)
                            .clickable { onConfirm(pickedEpochDay) }
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dp_confirm),
                            style = RenewalTheme.typography.pillText,
                            color = Stitch.onEmeraldSolid,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DatePickerDayCell(
    date: LocalDate,
    today: LocalDate,
    picked: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelected = date == picked
    val isToday = date == today && !isSelected
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    if (isToday) {
                        Modifier.border(1.dp, Stitch.emerald, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isSelected) {
                        Modifier.background(Stitch.emeraldSolid)
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = RenewalTheme.typography.rowSubtitle.withTnum().copy(
                    fontWeight = when {
                        isSelected -> FontWeight.SemiBold
                        isToday -> FontWeight.SemiBold
                        else -> FontWeight.Medium
                    }
                ),
                color = when {
                    isSelected -> Stitch.onEmeraldSolid
                    isToday -> Stitch.emeraldInk
                    else -> Stitch.ink
                },
                maxLines = 1
            )
        }
    }
}
