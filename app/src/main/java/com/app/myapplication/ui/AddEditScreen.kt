package com.app.myapplication.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.TEMPLATES
import com.app.myapplication.data.Template
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditScreen(vm: AppViewModel, existing: RenewalItem?, onDone: () -> Unit, onBack: () -> Unit) {
    val defaultCurrency by vm.settings.currencyCode.collectAsState(initial = MoneyUtils.defaultCurrencyCode())
    val defaultLead by vm.settings.defaultLeadDays.collectAsState(initial = 2)
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var categoryName by rememberSaveable(existing?.id) { mutableStateOf((existing?.category ?: RenewalCategory.SUBSCRIPTION).name) }
    var category = runCatching { RenewalCategory.valueOf(categoryName) }.getOrDefault(RenewalCategory.SUBSCRIPTION)
    var recurrenceName by rememberSaveable(existing?.id) { mutableStateOf((existing?.recurrence ?: Recurrence.MONTHLY).name) }
    var recurrence = runCatching { Recurrence.valueOf(recurrenceName) }.getOrDefault(Recurrence.MONTHLY)
    var costText by rememberSaveable(existing?.id) { mutableStateOf(existing?.let { MoneyUtils.minorToText(it.costMinor) } ?: "") }
    var currency by rememberSaveable(existing?.id, defaultCurrency) { mutableStateOf(existing?.currencyCode ?: defaultCurrency) }
    var pickedEpochDay by rememberSaveable(existing?.id) { mutableStateOf((existing?.nextRenewalDate ?: LocalDate.now().plusDays(7)).toEpochDay()) }
    var pickedDate by remember(existing?.id, pickedEpochDay) { mutableStateOf(LocalDate.ofEpochDay(pickedEpochDay)) }
    var dateText by rememberSaveable(existing?.id) { mutableStateOf(pickedDate.toString()) }
    var lead by rememberSaveable(existing?.id, defaultLead) { mutableStateOf((existing?.reminderLeadDays ?: defaultLead).toFloat()) }
    var customDaysText by rememberSaveable(existing?.id) { mutableStateOf(existing?.customDays?.toString() ?: "30") }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var templateKey by rememberSaveable(existing?.id) { mutableStateOf(existing?.templateKey) }
    var error by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var costError by remember { mutableStateOf<String?>(null) }
    var customError by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(existing == null) }
    val ocrScope = androidx.compose.runtime.rememberCoroutineScope()
    val localContext = androidx.compose.ui.platform.LocalContext.current
    val receiptReviewMsg = stringResource(R.string.receipt_review_msg)
    val receiptFailedMsg = stringResource(R.string.receipt_failed_msg)
    val checkFieldsMsg = stringResource(R.string.check_fields_error)
    val invalidCostMsg = stringResource(R.string.invalid_cost_error)
    val nameErrorText = localizedValidationMessage(nameError)
    val costErrorText = localizedValidationMessage(costError)
    val customErrorText = localizedValidationMessage(customError)
    val backDesc = stringResource(R.string.back_label)
    val pickDateDesc = stringResource(R.string.pick_date_desc)
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        if (uri != null) {
            scanning = true
            ocrScope.launch {
                val result: Result<com.app.myapplication.domain.OcrResult> = runCatching {
                    val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        localContext.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                    } ?: error("Could not read image")
                    com.app.myapplication.ocr.MlKitTextRecognizer().recognize(bmp)
                }
                scanning = false
                result.fold(
                    onSuccess = { ocr ->
                        ocr.name?.let { if (it.isNotBlank()) name = it.take(com.app.myapplication.domain.Validation.MAX_NAME_LEN) }
                        ocr.costMinor?.let { costText = MoneyUtils.minorToText(it) }
                        ocr.currencyCode?.let { if (it.isNotBlank()) currency = it }
                        ocr.dateEpochDay?.let { pickedEpochDay = it; dateText = LocalDate.ofEpochDay(it).toString() }
                        showTemplates = false
                        error = receiptReviewMsg
                    },
                    onFailure = { error = receiptFailedMsg }
                )
            }
        }
    }
    var query by remember { mutableStateOf("") }
    val showPicker = remember { mutableStateOf(false) }
    fun applyTemplate(t: Template) {
        name = t.name; categoryName = t.category.name; recurrenceName = t.recurrence.name; templateKey = t.key
        if (t.typicalCostMinor != null) costText = MoneyUtils.minorToText(t.typicalCostMinor)
        if (t.trialDays != null) { pickedEpochDay = LocalDate.now().plusDays(t.trialDays.toLong()).toEpochDay(); dateText = LocalDate.ofEpochDay(pickedEpochDay).toString() }
        if (t.category == RenewalCategory.TRIAL) recurrenceName = Recurrence.ONE_TIME.name
    }
    val fieldShape = RoundedCornerShape(14.dp)
    fun saveItem() {
        val v = com.app.myapplication.domain.Validation
        nameError = v.validateName(name)
        costError = v.validateCostText(costText)
        val customParsed = if (recurrence == Recurrence.CUSTOM_DAYS) customDaysText.toIntOrNull() ?: 30 else null
        customError = if (recurrence == Recurrence.CUSTOM_DAYS) v.validateCustomDays(customParsed) else null
        val currencyErr = v.validateCurrencyCode(currency)
        val cost = MoneyUtils.parseToMinor(costText.ifBlank { "0" })
        when {
            nameError != null || costError != null || customError != null || currencyErr != null -> {
                val firstErr = nameError ?: costError ?: customError ?: currencyErr
                error = ValidationMessages.localizeKey(firstErr, localContext) ?: checkFieldsMsg
            }
            cost == null -> { costError = invalidCostMsg; error = invalidCostMsg }
            else -> {
                val item = RenewalItem(id = existing?.id ?: 0, name = v.cleanName(name), category = category, costMinor = cost, currencyCode = v.cleanCurrencyCode(currency), startEpochDay = existing?.startEpochDay ?: LocalDate.now().toEpochDay(), nextRenewalEpochDay = LocalDate.ofEpochDay(pickedEpochDay).toEpochDay(), recurrence = recurrence, customDays = customParsed, reminderLeadDays = lead.roundToInt().coerceIn(0, 30), isActive = existing?.isActive ?: true, notes = v.cleanNotes(notes), templateKey = templateKey)
                if (existing == null) { if (!vm.canAdd()) { error = invalidCostMsg; return }; vm.save(item) } else vm.update(item)
                onDone()
            }
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc) }
            Text(if (existing == null) stringResource(R.string.add_item_title) else stringResource(R.string.edit_item_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
            if (!vm.canAdd() && existing == null) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(stringResource(R.string.free_limit_banner), Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            if (showTemplates) {
                item {
                    if (existing == null) {
                        SectionHeader(stringResource(R.string.quick_add_label))
                        Spacer(Modifier.height(10.dp))
                        androidx.compose.material3.OutlinedButton(
                            onClick = { photoPicker.launch("image/*") },
                            enabled = !scanning,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(stringResource(if (scanning) R.string.scanning_receipt else R.string.scan_receipt)) }
                        Spacer(Modifier.height(16.dp))
                    }
                    SectionHeader(stringResource(R.string.service_label))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text(stringResource(R.string.search_services_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.outline)
                    )
                    Spacer(Modifier.height(12.dp))
                }
                val filtered = TEMPLATES.filter { query.isBlank() || it.name.contains(query, true) || it.key.contains(query, true) }
                items(filtered.chunked(2)) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { t ->
                            val selected = templateKey == t.key && name == t.name
                            Card(
                                onClick = { applyTemplate(t); showTemplates = false },
                                modifier = Modifier.weight(1f).border(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(t.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Spacer(Modifier.height(2.dp))
                                    Text(stringResource(R.string.template_meta, t.category.localizedLabel(), t.recurrence.localizedLabel()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                item { TextButton(onClick = { showTemplates = false }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(stringResource(R.string.custom_entry_action)) }; Spacer(Modifier.height(8.dp)) }
            }
            item {
                SectionHeader(stringResource(R.string.service_label))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(name, { name = it.take(com.app.myapplication.domain.Validation.MAX_NAME_LEN); nameError = null }, label = { Text(stringResource(R.string.name_label)) }, placeholder = { Text(stringResource(R.string.name_hint)) }, isError = nameError != null, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = androidx.compose.ui.text.input.ImeAction.Next), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
                if (nameError != null) { Spacer(Modifier.height(4.dp)); Text(nameErrorText ?: nameError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(22.dp))
                SectionHeader(stringResource(R.string.category_label))
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RenewalCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { categoryName = c.name; if (c == RenewalCategory.TRIAL) recurrenceName = Recurrence.ONE_TIME.name }, label = { Text(c.localizedLabel()) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer))
                    }
                }
                Spacer(Modifier.height(22.dp))
                SectionHeader(stringResource(R.string.billing_label))
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Recurrence.entries.forEach { r ->
                        FilterChip(selected = recurrence == r, onClick = { recurrenceName = r.name }, label = { Text(r.localizedLabel()) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer))
                    }
                }
                if (recurrence == Recurrence.CUSTOM_DAYS) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(customDaysText, { customDaysText = it.filter { ch -> ch.isDigit() }.take(4); customError = null }, label = { Text(stringResource(R.string.every_n_days_label)) }, isError = customError != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = androidx.compose.ui.text.input.ImeAction.Next), modifier = Modifier.fillMaxWidth(), shape = fieldShape, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
                    if (customError != null) { Spacer(Modifier.height(4.dp)); Text(customErrorText ?: customError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    OutlinedTextField(costText, { v -> costText = v.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12); costError = null }, label = { Text(stringResource(R.string.cost_label)) }, placeholder = { Text("0.00") }, isError = costError != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = androidx.compose.ui.text.input.ImeAction.Next), modifier = Modifier.weight(1f), singleLine = true, shape = fieldShape, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
                    CurrencyDropdown(currency, Modifier.weight(0.85f)) { currency = it }
                }
                Text(stringResource(R.string.cost_free_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                if (costError != null) { Spacer(Modifier.height(4.dp)); Text(costErrorText ?: costError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(22.dp))
                SectionHeader(stringResource(R.string.date_section_label))
                Spacer(Modifier.height(10.dp))
                Text(if (category == RenewalCategory.TRIAL) stringResource(R.string.trial_end_date_label) else stringResource(R.string.next_renewal_date_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = pickedDate.format(DateFmt), onValueChange = {},
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = pickDateDesc, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth().clickable { showPicker.value = true },
                    singleLine = true, shape = fieldShape,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.outline, disabledBorderColor = MaterialTheme.colorScheme.outline, disabledTextColor = MaterialTheme.colorScheme.onSurface, disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(Modifier.height(22.dp))
                SectionHeader(stringResource(R.string.reminder_section_label))
                Spacer(Modifier.height(8.dp))
                Row {
                    Text(stringResource(R.string.remind_me_prefix) + " ", style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.reminder_lead_value, lead.roundToInt()), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(" " + stringResource(R.string.remind_before_suffix), style = MaterialTheme.typography.bodyMedium)
                }
                Slider(value = lead, onValueChange = { lead = it }, valueRange = 0f..30f, steps = 29, colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary))
                Spacer(Modifier.height(10.dp))
                SectionHeader(stringResource(R.string.notes_section_label))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(notes, { notes = it.take(com.app.myapplication.domain.Validation.MAX_NOTES_LEN) }, placeholder = { Text(stringResource(R.string.notes_hint)) }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = fieldShape, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = androidx.compose.ui.text.input.ImeAction.Done), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
                Text("${notes.length}/${com.app.myapplication.domain.Validation.MAX_NOTES_LEN}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                if (error.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Button(onClick = { saveItem() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) { Text(if (existing == null) stringResource(R.string.save_reminder) else stringResource(R.string.save_changes), style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
    if (showPicker.value) {
        DatePickerDialog(initial = pickedDate, onDismiss = { showPicker.value = false }, onPick = { pickedEpochDay = it.toEpochDay(); dateText = it.toString(); showPicker.value = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyDropdown(value: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value, {}, readOnly = true, label = { Text(stringResource(R.string.currency_label)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = modifier.menuAnchor(), singleLine = true, shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CURRENCIES.forEach { code -> DropdownMenuItem(text = { Text(code) }, onClick = { onPick(code); expanded = false }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli())
    androidx.compose.material3.DatePickerDialog(onDismissRequest = onDismiss, confirmButton = {
        TextButton(onClick = { val ms = state.selectedDateMillis; if (ms != null) onPick(java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate()) else onDismiss() }) { Text(stringResource(R.string.ok_label)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_label)) } }) { androidx.compose.material3.DatePicker(state = state) }
}
