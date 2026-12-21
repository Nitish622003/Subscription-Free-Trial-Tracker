package com.app.myapplication.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.myapplication.auth.AuthFactory
import com.app.myapplication.auth.AuthRepository
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.auth.AuthUser
import com.app.myapplication.data.Backup
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.RenewalRepository
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.domain.CsvExport
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.Validation
import com.app.myapplication.premium.BillingManager
import com.app.myapplication.security.PinHasher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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

    /** One-shot localized feedback. UI resolves through [UiMessage.localized]. */
    val message = MutableStateFlow<UiMessage?>(null)
    fun clearMessage() { message.value = null }

    /** One-shot undo prompt. UI resolves the localized text and calls [undo] or [dismissUndo]. */
    enum class UndoKind { DELETED, MARKED_PAID, CANCELLED }
    data class UndoPrompt(val kind: UndoKind, val name: String, val restore: RenewalItem)
    val undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    fun dismissUndo() { undoPrompt.value = null }
    fun undo() {
        val prompt = undoPrompt.value ?: return
        undoPrompt.value = null
        viewModelScope.launch {
            repo.restore(prompt.restore, recordPriceHistory = prompt.kind == UndoKind.DELETED)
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
            repo.markPaid(item)
            undoPrompt.value = UndoPrompt(UndoKind.MARKED_PAID, item.name, item)
        }
    }
    fun toggleActive(item: RenewalItem) { viewModelScope.launch { repo.setActive(item, !item.isActive) } }
    fun cancel(item: RenewalItem, reasonKey: String? = null) {
        viewModelScope.launch {
            repo.cancel(item, reasonKey)
            undoPrompt.value = UndoPrompt(UndoKind.CANCELLED, item.name, item)
        }
    }
    fun snooze(item: RenewalItem, days: Int) { viewModelScope.launch { repo.snooze(item, days) } }

    fun importFromJson(text: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { Backup.importJsonDetailed(text) }
                .onSuccess { result ->
                    result.settings?.let { settings.applyBackupSettings(it) }
                    repo.importAll(result.items)
                    message.value = UiMessage.ImportComplete(result.items.size, result.skipped)
                    onComplete(true)
                }
                .onFailure {
                    message.value = UiMessage.ImportFailed
                    onComplete(false)
                }
        }
    }

    suspend fun exportJson(): String = Backup.exportJson(repo.exportAll(), settings.currentBackupSettings())
    suspend fun exportCsv(): String = CsvExport.export(repo.exportAll())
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
                onFailure = { e -> AuthResult.Failure(e.message ?: "Google sign-in failed. Please try again.") }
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
        viewModelScope.launch {
            billing.setPremiumCacheListener { p -> launch { settings.setPremiumCached(p) } }
            val cached = settings.premiumCached.first()
            billing.start(cached)
        }
    }
}
