package com.app.myapplication.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.myapplication.auth.AuthErrorCodes
import com.app.myapplication.auth.AuthFactory
import com.app.myapplication.auth.AuthFailureException
import com.app.myapplication.auth.AuthRepository
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.auth.AuthUser
import com.app.myapplication.data.Backup
import com.app.myapplication.data.BackupManager
import com.app.myapplication.data.CustomTemplate
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.RenewalRepository
import com.app.myapplication.data.ScheduledBackupScheduler
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.domain.CsvExport
import com.app.myapplication.domain.ExcelExport
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.Validation
import com.app.myapplication.premium.BillingManager
import com.app.myapplication.security.PinHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = RenewalRepository(app)
    val settings = SettingsRepository(app)
    val billing = BillingManager(app)
    val auth: AuthRepository = AuthFactory.create(app)

    val authUser: StateFlow<AuthUser?> =
        auth.authState.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), auth.currentUser)
    val isStubAuth: Boolean get() = auth.isStub

    val items: StateFlow<List<RenewalItem>> = repo.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val totals = items.combine(MutableStateFlow(Unit)) { list, _ -> SpendCalculator.totals(list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingDrafts: StateFlow<List<DetectedDraft>> =
        repo.observePendingDrafts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingDraftCount: StateFlow<Int> =
        repo.observePendingDraftCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val payments: StateFlow<List<PaymentRecord>> =
        repo.payments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val templates: StateFlow<List<CustomTemplate>> =
        repo.templates.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun paymentHistoryFor(itemId: Long) = repo.paymentHistoryFor(itemId)

    init {
        // First run only: seed the flagship showcase ledger and profile defaults so a
        // fresh install opens on the same ledger the Stitch mocks present. Guarded by
        // the showcaseSeeded pref (never re-seeds after erase-all) and by an empty
        // ledger check inside the repository (existing installs are untouched).
        viewModelScope.launch {
            if (!settings.showcaseSeeded.first()) {
                val seeded = runCatching { repo.seedShowcaseDataIfEmpty() }.getOrDefault(false)
                if (seeded) {
                    settings.setDisplayName("Nitish Rao")
                    settings.setCurrency("USD")
                    settings.setMonthlyBudgetMinor(6000L)
                    settings.setDefaultLeadDays(2)
                    settings.setMemberSinceEpochDay(LocalDate.of(2025, 10, 1).toEpochDay())
                    settings.setSignedInEmail("nitish.rao@gmail.com")
                }
                settings.setShowcaseSeeded(true)
            }
        }
    }

    /** One-shot localized feedback. UI resolves through [UiMessage.localized]. */
    val message = MutableStateFlow<UiMessage?>(null)
    fun clearMessage() { message.value = null }

    /** One-shot undo prompt. UI resolves the localized text and calls [undo] or [dismissUndo]. */
    enum class UndoKind { DELETED, MARKED_PAID, CANCELLED, PAUSED }
    data class UndoPrompt(
        val kind: UndoKind,
        val name: String,
        val restore: RenewalItem,
        val extraRestores: List<RenewalItem> = emptyList(),
        val paymentRecordIds: List<Long> = emptyList()
    ) {
        val allRestores: List<RenewalItem> get() = listOf(restore) + extraRestores
        val count: Int get() = 1 + extraRestores.size
    }
    val undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    fun dismissUndo() { undoPrompt.value = null }
    fun undo() {
        val prompt = undoPrompt.value ?: return
        undoPrompt.value = null
        viewModelScope.launch {
            repo.restoreAll(
                items = prompt.allRestores,
                recordPriceHistory = prompt.kind == UndoKind.DELETED,
                deletePaymentIds = if (prompt.kind == UndoKind.MARKED_PAID) prompt.paymentRecordIds else emptyList()
            )
            message.value = null
        }
    }

    fun save(item: RenewalItem) { viewModelScope.launch { repo.add(item); message.value = UiMessage.Added(item.name) } }
    fun update(item: RenewalItem) { viewModelScope.launch { repo.update(item); message.value = UiMessage.Saved } }
    fun delete(item: RenewalItem) {
        viewModelScope.launch {
            repo.delete(item)
            undoPrompt.value = UndoPrompt(UndoKind.DELETED, item.name, item)
        }
    }
    fun duplicate(item: RenewalItem, onAdded: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            if (!canAdd()) { message.value = UiMessage.FreeLimit; return@launch }
            val id = repo.duplicate(item)
            message.value = UiMessage.Duplicated(item.name)
            onAdded?.invoke(id)
        }
    }
    fun markPaid(item: RenewalItem) {
        viewModelScope.launch {
            val paymentId = repo.markPaid(item)
            undoPrompt.value = UndoPrompt(UndoKind.MARKED_PAID, item.name, item, paymentRecordIds = listOf(paymentId))
        }
    }
    fun toggleActive(item: RenewalItem) {
        viewModelScope.launch {
            if (item.isActive) {
                repo.setActive(item, false)
                undoPrompt.value = UndoPrompt(UndoKind.PAUSED, item.name, item)
            } else {
                repo.setActive(item, true)
            }
        }
    }
    fun cancel(item: RenewalItem, reasonKey: String? = null) {
        viewModelScope.launch {
            repo.cancel(item, reasonKey)
            undoPrompt.value = UndoPrompt(UndoKind.CANCELLED, item.name, item)
        }
    }
    fun snooze(item: RenewalItem, days: Int) { viewModelScope.launch { repo.snooze(item, days) } }

    // ---- Bulk actions (each is undoable via the shared prompt) ----
    fun markPaidMany(items: List<RenewalItem>) {
        val targets = items.filter { it.isActive && !it.isCancelled }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val ids = repo.markPaidMany(targets)
            undoPrompt.value = UndoPrompt(UndoKind.MARKED_PAID, targets.first().name, targets.first(), targets.drop(1), ids)
        }
    }
    fun pauseMany(items: List<RenewalItem>) {
        val targets = items.filter { it.isActive && !it.isCancelled }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            repo.pauseMany(targets)
            undoPrompt.value = UndoPrompt(UndoKind.PAUSED, targets.first().name, targets.first(), targets.drop(1))
        }
    }
    fun cancelMany(items: List<RenewalItem>) {
        val targets = items.filter { !it.isCancelled }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            repo.cancelMany(targets)
            undoPrompt.value = UndoPrompt(UndoKind.CANCELLED, targets.first().name, targets.first(), targets.drop(1))
        }
    }
    fun deleteMany(items: List<RenewalItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repo.deleteMany(items)
            undoPrompt.value = UndoPrompt(UndoKind.DELETED, items.first().name, items.first(), items.drop(1))
        }
    }

    data class ImportPreview(
        val parsed: Backup.ImportResult,
        val duplicateCount: Int,
        val newCount: Int
    )

    /** Parses a backup file and compares it against current data for the preview dialog. */
    fun buildImportPreview(text: String): Result<ImportPreview> = runCatching {
        val parsed = Backup.importJsonDetailed(text)
        val existing = items.value
        val keys = existing.map { Backup.duplicateKey(it) }.toSet()
        val clientIds = existing.map { it.clientId }.filter { it.isNotBlank() }.toSet()
        val dup = parsed.items.count { imp ->
            (imp.clientId.isNotBlank() && imp.clientId in clientIds) || Backup.duplicateKey(imp) in keys
        }
        ImportPreview(parsed, dup, parsed.items.size - dup)
    }

    /** Applies a previewed backup either by merging or by replacing all current data. */
    fun applyImport(preview: ImportPreview, replace: Boolean, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val parsed = preview.parsed
                val (count, skipped) = if (replace) {
                    repo.replaceAll(parsed.items, parsed.payments, parsed.templates)
                    parsed.items.size to parsed.skipped
                } else {
                    val stats = repo.mergeAll(parsed.items, parsed.payments, parsed.templates)
                    (stats.added + stats.updated) to (parsed.skipped + stats.skipped)
                }
                parsed.settings?.let { settings.applyBackupSettings(it) }
                count to skipped
            }.fold(
                onSuccess = { (count, skipped) ->
                    message.value = UiMessage.ImportComplete(count, skipped)
                    onComplete(true)
                },
                onFailure = {
                    message.value = UiMessage.ImportFailed
                    onComplete(false)
                }
            )
        }
    }

    /** Legacy entry point: previews and merges the backup. */
    fun importFromJson(text: String, onComplete: (Boolean) -> Unit = {}) {
        buildImportPreview(text).fold(
            onSuccess = { preview -> applyImport(preview, replace = false, onComplete = onComplete) },
            onFailure = {
                message.value = UiMessage.ImportFailed
                onComplete(false)
            }
        )
    }

    suspend fun exportJson(): String = Backup.exportJson(
        items = repo.exportAll(),
        settings = settings.currentBackupSettings(),
        payments = repo.exportAllPayments(),
        templates = repo.exportAllTemplates()
    )
    suspend fun exportCsv(): String = CsvExport.export(repo.exportAll())
    suspend fun exportExcel(): ByteArray = ExcelExport.build(repo.exportAll(), repo.exportAllPriceHistory())

    // ---- Custom templates ----
    fun saveCustomTemplate(template: CustomTemplate, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val clean = Validation.cleanName(template.name)
            if (clean.isBlank()) return@launch
            val id = repo.addTemplate(template.copy(name = clean))
            message.value = UiMessage.TemplateSaved
            onSaved?.invoke(id)
        }
    }
    fun deleteTemplate(id: Long) {
        viewModelScope.launch {
            repo.deleteTemplate(id)
            message.value = UiMessage.TemplateDeleted
        }
    }

    // ---- Scheduled encrypted local backups ----
    fun setScheduledBackup(enabled: Boolean) {
        viewModelScope.launch {
            settings.setScheduledBackupEnabled(enabled)
            val days = settings.backupIntervalDays.first()
            ScheduledBackupScheduler.apply(getApplication(), enabled, days)
        }
    }
    fun setBackupIntervalDays(days: Int) {
        viewModelScope.launch {
            settings.setBackupIntervalDays(days)
            if (settings.scheduledBackupEnabled.first()) {
                ScheduledBackupScheduler.apply(getApplication(), true, days)
            }
        }
    }
    fun backupNowLocal(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { BackupManager.createLocalBackup(getApplication()) }
                settings.setBackupLastEpochMs(System.currentTimeMillis())
                true
            }.getOrDefault(false)
            onDone(ok)
        }
    }

    /** Posts a one-shot snackbar message from UI callbacks (export success/failure, etc.). */
    fun postMessage(msg: UiMessage) { message.value = msg }
    fun canAdd(): Boolean = billing.canAdd(items.value.count { it.isActive })

    val isPremium: StateFlow<Boolean> = billing.isPremium

    fun signIn(email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch {
            val r = auth.signIn(email, password)
            if (r is AuthResult.Success) settings.setSignedInEmail(r.user.email)
            onResult(r)
        }
    }

    fun signUp(email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch {
            val r = auth.signUp(email, password)
            if (r is AuthResult.Success) settings.setSignedInEmail(r.user.email)
            onResult(r)
        }
    }

    fun sendPasswordReset(email: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch { onResult(auth.sendPasswordReset(email)) }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut(); settings.setSignedInEmail(null) }
    }

    /** True only when real Firebase + a web client id exist (Google button visibility). */
    val canUseGoogle: Boolean get() = com.app.myapplication.auth.GoogleSignIn.isAvailable(getApplication())

    fun signInWithGoogle(onResult: (AuthResult) -> Unit) {
        viewModelScope.launch {
            val tokenResult = com.app.myapplication.auth.GoogleSignIn.getIdToken(getApplication())
            val r = tokenResult.fold(
                onSuccess = { token -> auth.signInWithGoogle(token) },
                onFailure = { e ->
                    val code = (e as? AuthFailureException)?.code ?: AuthErrorCodes.GOOGLE_FAILED
                    AuthResult.Failure(code)
                }
            )
            if (r is AuthResult.Success) settings.setSignedInEmail(r.user.email)
            onResult(r)
        }
    }

    fun confirmDraft(draft: DetectedDraft) {
        viewModelScope.launch {
            if (!canAdd()) { message.value = UiMessage.FreeLimit; return@launch }
            val lead = settings.defaultLeadDays.first()
            val rawName = draft.parsedName?.trim().takeIf { !it.isNullOrBlank() } ?: "Subscription"
            val name = Validation.cleanName(rawName).take(Validation.MAX_NAME_LEN).ifBlank { "Subscription" }
            val cost = (draft.parsedCostMinor ?: 0L).coerceIn(0L, Validation.MAX_COST_MINOR)
            val curRaw = draft.parsedCurrencyCode?.let { Validation.cleanCurrencyCode(it) }
            val currency = if (curRaw != null && Validation.validateCurrencyCode(curRaw) == null) curRaw else MoneyUtils.defaultCurrencyCode()
            val epoch = draft.parsedEpochDay?.takeIf { it in LocalDate.of(2000, 1, 1).toEpochDay()..LocalDate.now().plusDays(3650).toEpochDay() }
                ?: LocalDate.now().plusDays(30).toEpochDay()
            val combined = (draft.title + " " + draft.text).lowercase()
            val isTrial = "trial" in combined || "free trial" in combined
            val item = RenewalItem(
                name = name,
                category = if (isTrial) RenewalCategory.TRIAL else RenewalCategory.SUBSCRIPTION,
                costMinor = cost,
                currencyCode = currency,
                startEpochDay = LocalDate.now().toEpochDay(),
                nextRenewalEpochDay = epoch,
                recurrence = if (isTrial) Recurrence.ONE_TIME else Recurrence.MONTHLY,
                reminderLeadDays = lead.coerceIn(0, 30),
                isActive = true,
                notes = Validation.cleanNotes(draft.text.take(Validation.MAX_NOTES_LEN))
            )
            repo.add(item)
            repo.setDraftStatus(draft.id, "confirmed")
            message.value = UiMessage.Added(name)
        }
    }

    fun dismissDraft(draft: DetectedDraft) {
        viewModelScope.launch { repo.setDraftStatus(draft.id, "dismissed") }
    }

    suspend fun loadPriceSummary(itemId: Long): PriceChange.Summary =
        PriceChange.summarize(itemId, repo.priceHistoryFor(itemId))

    val appLockEnabled: StateFlow<Boolean> = settings.appLockEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val pinHash: StateFlow<String> = settings.pinHash.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setAppLockWithPin(enabled: Boolean, pin: String?) {
        viewModelScope.launch {
            settings.setAppLock(enabled, if (enabled && !pin.isNullOrBlank()) PinHasher.hashPin(pin) else "")
        }
    }

    fun verifyPin(pin: String): Boolean {
        val stored = pinHash.value
        val ok = PinHasher.verify(pin, stored)
        if (ok && PinHasher.needsUpgrade(stored)) {
            // Transparently strengthen a legacy SHA-256 PIN after a successful unlock.
            viewModelScope.launch { settings.setAppLock(true, PinHasher.hashPin(pin)) }
        }
        return ok
    }

    // Convenience setters used by the Theme Studio and settings sections.
    fun setThemeMode(mode: String) { viewModelScope.launch { settings.setThemeMode(mode); com.app.myapplication.widget.updateAllWidgets(getApplication()) } }
    fun setAppThemeKey(key: String) { viewModelScope.launch { settings.setAppThemeKey(key); com.app.myapplication.widget.updateAllWidgets(getApplication()) } }
    fun setAccentKey(key: String) { viewModelScope.launch { settings.setAccentKey(key); com.app.myapplication.widget.updateAllWidgets(getApplication()) } }
    fun setSurfaceEffectKey(key: String) { viewModelScope.launch { settings.setSurfaceEffectKey(key) } }

    // In-progress Add/Edit form drafts. Writes happen in viewModelScope so a draft still lands
    // when the screen leaves composition (back press, tab switch or the app being closed).
    fun saveFormDraft(draft: FormDraft) {
        viewModelScope.launch { settings.setFormDraftJson(FormDraftCodec.encode(draft)) }
    }

    fun discardFormDraft() {
        viewModelScope.launch { settings.setFormDraftJson(null) }
    }

    suspend fun loadFormDraft(): FormDraft? = FormDraftCodec.decode(settings.formDraftJson.first())

    init {
        viewModelScope.launch { repo.rescheduleAll() }
        viewModelScope.launch { runCatching { ScheduledBackupScheduler.syncFromSettings(getApplication()) } }
        viewModelScope.launch {
            billing.setPremiumCacheListener { p -> launch { settings.setPremiumCached(p) } }
            val cached = settings.premiumCached.first()
            billing.start(cached)
        }
    }
}
