package com.app.myapplication.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.myapplication.domain.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class BackupSettings(
    val currencyCode: String,
    val defaultLeadDays: Int,
    val themeMode: String,
    val appThemeKey: String,
    val monthlyBudgetMinor: Long,
    val accentKey: String = "default",
    val surfaceEffectKey: String = SurfaceEffectDefaults.DEFAULT
)

class SettingsRepository(private val context: Context) {
    private val store = context.dataStore
    val currencyCode: Flow<String> = store.data.map { it[KEY_CURRENCY] ?: MoneyUtils.defaultCurrencyCode() }
    val defaultLeadDays: Flow<Int> = store.data.map { it[KEY_LEAD] ?: 2 }
    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDED] ?: false }
    /** True once the first-run showcase ledger has been seeded for this install. */
    val showcaseSeeded: Flow<Boolean> = store.data.map { it[KEY_SHOWCASE_SEEDED] ?: false }
    /** Epoch day the account was created on this install (_drives "Member since"). */
    val memberSinceEpochDay: Flow<Long> = store.data.map { it[KEY_MEMBER_SINCE] ?: 0L }
    /** Optional display name captured during onboarding (empty = fall back to account/email). */
    val displayName: Flow<String> = store.data.map { it[KEY_DISPLAY_NAME] ?: "" }
    // v1.1: cloud sync is opt-in; default off keeps the app fully offline/offline-first.
    val syncEnabled: Flow<Boolean> = store.data.map { it[KEY_SYNC_ENABLED] ?: false }
    val signedInEmail: Flow<String?> = store.data.map { it[KEY_SIGNED_IN_EMAIL] }
    val notificationAccessEnabled: Flow<Boolean> = store.data.map { it[KEY_NOTIFICATION_ACCESS] ?: false }
    // v1.2 foundation: app lock. PIN stored as salted SHA-256 (never plaintext); empty = no PIN.
    val appLockEnabled: Flow<Boolean> = store.data.map { it[KEY_APP_LOCK] ?: false }
    val pinHash: Flow<String> = store.data.map { it[KEY_PIN_HASH] ?: "" }
    val premiumCached: Flow<Boolean> = store.data.map { it[KEY_PREMIUM_CACHED] ?: false }
    val themeMode: Flow<String> = store.data.map { it[KEY_THEME_MODE] ?: THEME_SYSTEM }
    val appThemeKey: Flow<String> = store.data.map { it[KEY_APP_THEME] ?: "sage" }
    val accentKey: Flow<String> = store.data.map { it[KEY_ACCENT] ?: AccentDefaults.DEFAULT }
    val surfaceEffectKey: Flow<String> = store.data.map { it[KEY_SURFACE_EFFECT] ?: SurfaceEffectDefaults.DEFAULT }
    // v2.5: opt-in Material You accent overlay (Android 12+). Not part of backup settings.
    val dynamicColorEnabled: Flow<Boolean> = store.data.map { it[KEY_DYNAMIC_COLOR] ?: false }
    val monthlyBudgetMinor: Flow<Long> = store.data.map { it[KEY_MONTHLY_BUDGET_MINOR] ?: 0L }
    /** Raw JSON of the in-progress Add/Edit form, or null when there is no draft. */
    val formDraftJson: Flow<String?> = store.data.map { it[KEY_FORM_DRAFT] }
    val scheduledBackupEnabled: Flow<Boolean> = store.data.map { it[KEY_BACKUP_ENABLED] ?: false }
    val backupIntervalDays: Flow<Int> = store.data.map { it[KEY_BACKUP_INTERVAL_DAYS] ?: 7 }
    val backupLastEpochMs: Flow<Long> = store.data.map { it[KEY_BACKUP_LAST_MS] ?: 0L }
    val trialCountdownEnabled: Flow<Boolean> = store.data.map { it[KEY_TRIAL_COUNTDOWN] ?: true }
    val capWarningPercent: Flow<Int> = store.data.map { it[KEY_CAP_WARNING_PERCENT] ?: 80 }
    val autoSaveDraftsEnabled: Flow<Boolean> = store.data.map { it[KEY_AUTO_SAVE_DRAFTS] ?: true }
    val unusedCheckPromptEnabled: Flow<Boolean> = store.data.map { it[KEY_UNUSED_CHECK_PROMPT] ?: true }
    val unusedCheckDays: Flow<Int> = store.data.map { it[KEY_UNUSED_CHECK_DAYS] ?: 30 }
    val crashDiagnosticsEnabled: Flow<Boolean> = store.data.map { it[KEY_CRASH_DIAGNOSTICS] ?: false }
    val weekStartMonday: Flow<Boolean> = store.data.map { it[KEY_WEEK_START_MONDAY] ?: false }
    val compactRowsEnabled: Flow<Boolean> = store.data.map { it[KEY_COMPACT_ROWS] ?: false }
    val weeklyDigestEnabled: Flow<Boolean> = store.data.map { it[KEY_WEEKLY_DIGEST] ?: false }
    val quietHoursEnabled: Flow<Boolean> = store.data.map { it[KEY_QUIET_HOURS] ?: true }
    val soundMode: Flow<String> = store.data.map { it[KEY_SOUND_MODE] ?: SOUND_CHIME_VIBRATE }
    val lockTimeoutMinutes: Flow<Int> = store.data.map { it[KEY_LOCK_TIMEOUT_MINUTES] ?: 0 }
    val hideTotalsRecents: Flow<Boolean> = store.data.map { it[KEY_HIDE_TOTALS_RECENTS] ?: false }
    val backupIncludeDrafts: Flow<Boolean> = store.data.map { it[KEY_BACKUP_INCLUDE_DRAFTS] ?: true }
    suspend fun setScheduledBackupEnabled(enabled: Boolean) { store.edit { it[KEY_BACKUP_ENABLED] = enabled } }
    suspend fun setBackupIntervalDays(days: Int) { store.edit { it[KEY_BACKUP_INTERVAL_DAYS] = days.coerceIn(1, 30) } }
    suspend fun setBackupLastEpochMs(ms: Long) { store.edit { it[KEY_BACKUP_LAST_MS] = ms.coerceAtLeast(0L) } }
    suspend fun setTrialCountdownEnabled(enabled: Boolean) { store.edit { it[KEY_TRIAL_COUNTDOWN] = enabled } }
    suspend fun setCapWarningPercent(percent: Int) { store.edit { it[KEY_CAP_WARNING_PERCENT] = percent.coerceIn(50, 100) } }
    suspend fun setAutoSaveDraftsEnabled(enabled: Boolean) { store.edit { it[KEY_AUTO_SAVE_DRAFTS] = enabled } }
    suspend fun setUnusedCheckPromptEnabled(enabled: Boolean) { store.edit { it[KEY_UNUSED_CHECK_PROMPT] = enabled } }
    suspend fun setUnusedCheckDays(days: Int) { store.edit { it[KEY_UNUSED_CHECK_DAYS] = days.coerceIn(7, 90) } }
    suspend fun setCrashDiagnosticsEnabled(enabled: Boolean) { store.edit { it[KEY_CRASH_DIAGNOSTICS] = enabled } }
    suspend fun setWeekStartMonday(monday: Boolean) { store.edit { it[KEY_WEEK_START_MONDAY] = monday } }
    suspend fun setCompactRowsEnabled(enabled: Boolean) { store.edit { it[KEY_COMPACT_ROWS] = enabled } }
    suspend fun setWeeklyDigestEnabled(enabled: Boolean) { store.edit { it[KEY_WEEKLY_DIGEST] = enabled } }
    suspend fun setQuietHoursEnabled(enabled: Boolean) { store.edit { it[KEY_QUIET_HOURS] = enabled } }
    suspend fun setSoundMode(mode: String) { store.edit { it[KEY_SOUND_MODE] = mode } }
    suspend fun setLockTimeoutMinutes(minutes: Int) { store.edit { it[KEY_LOCK_TIMEOUT_MINUTES] = minutes.coerceIn(0, 60) } }
    suspend fun setHideTotalsRecents(hide: Boolean) { store.edit { it[KEY_HIDE_TOTALS_RECENTS] = hide } }
    suspend fun setBackupIncludeDrafts(include: Boolean) { store.edit { it[KEY_BACKUP_INCLUDE_DRAFTS] = include } }
    suspend fun setCurrency(code: String) { store.edit { it[KEY_CURRENCY] = code } }
    suspend fun setDefaultLeadDays(days: Int) { store.edit { it[KEY_LEAD] = days.coerceIn(0, 30) } }
    suspend fun setOnboardingDone(done: Boolean) { store.edit { it[KEY_ONBOARDED] = done } }
    suspend fun setShowcaseSeeded(seeded: Boolean) { store.edit { it[KEY_SHOWCASE_SEEDED] = seeded } }
    suspend fun setMemberSinceEpochDay(epochDay: Long) {
        store.edit { prefs ->
            if (epochDay > 0L) prefs[KEY_MEMBER_SINCE] = epochDay else prefs.remove(KEY_MEMBER_SINCE)
        }
    }
    suspend fun setDisplayName(name: String) {
        store.edit { prefs ->
            val clean = name.trim()
            if (clean.isBlank()) prefs.remove(KEY_DISPLAY_NAME) else prefs[KEY_DISPLAY_NAME] = clean
        }
    }
    suspend fun setSyncEnabled(enabled: Boolean) { store.edit { it[KEY_SYNC_ENABLED] = enabled } }
    suspend fun setNotificationAccessEnabled(enabled: Boolean) { store.edit { it[KEY_NOTIFICATION_ACCESS] = enabled } }
    suspend fun setAppLock(enabled: Boolean, pinHashValue: String = "") {
        store.edit { prefs ->
            prefs[KEY_APP_LOCK] = enabled
            if (pinHashValue.isBlank()) prefs.remove(KEY_PIN_HASH) else prefs[KEY_PIN_HASH] = pinHashValue
        }
    }
    suspend fun setPremiumCached(premium: Boolean) { store.edit { it[KEY_PREMIUM_CACHED] = premium } }
    suspend fun setThemeMode(mode: String) { store.edit { it[KEY_THEME_MODE] = mode.takeIf { m -> m in THEME_MODES } ?: THEME_SYSTEM } }
    suspend fun setAppThemeKey(key: String) {
        val safe = key.takeIf { it in APP_THEME_KEYS } ?: "sage"
        store.edit { it[KEY_APP_THEME] = safe }
    }
    suspend fun setAccentKey(key: String) {
        val safe = key.takeIf { it in ACCENT_KEYS } ?: AccentDefaults.DEFAULT
        store.edit { it[KEY_ACCENT] = safe }
    }
    suspend fun setSurfaceEffectKey(key: String) {
        val safe = key.takeIf { it in SURFACE_EFFECT_KEYS } ?: SurfaceEffectDefaults.DEFAULT
        store.edit { it[KEY_SURFACE_EFFECT] = safe }
    }
    suspend fun setDynamicColorEnabled(enabled: Boolean) { store.edit { it[KEY_DYNAMIC_COLOR] = enabled } }
    suspend fun setMonthlyBudgetMinor(minor: Long) {
        val safe = minor.coerceIn(0L, MAX_MONTHLY_BUDGET_MINOR)
        store.edit { prefs -> if (safe <= 0L) prefs.remove(KEY_MONTHLY_BUDGET_MINOR) else prefs[KEY_MONTHLY_BUDGET_MINOR] = safe }
    }
    suspend fun setSignedInEmail(email: String?) {
        store.edit { prefs -> if (email.isNullOrBlank()) prefs.remove(KEY_SIGNED_IN_EMAIL) else prefs[KEY_SIGNED_IN_EMAIL] = email }
    }
    suspend fun setFormDraftJson(json: String?) {
        store.edit { prefs -> if (json.isNullOrBlank()) prefs.remove(KEY_FORM_DRAFT) else prefs[KEY_FORM_DRAFT] = json }
    }
    suspend fun applyBackupSettings(settings: BackupSettings) {
        store.edit { prefs ->
            prefs[KEY_CURRENCY] = settings.currencyCode
            prefs[KEY_LEAD] = settings.defaultLeadDays
            prefs[KEY_THEME_MODE] = settings.themeMode
            prefs[KEY_APP_THEME] = settings.appThemeKey
            prefs[KEY_ACCENT] = settings.accentKey.takeIf { it in ACCENT_KEYS } ?: AccentDefaults.DEFAULT
            prefs[KEY_SURFACE_EFFECT] = SurfaceEffectDefaults.sanitize(settings.surfaceEffectKey)
            if (settings.monthlyBudgetMinor > 0L) prefs[KEY_MONTHLY_BUDGET_MINOR] = settings.monthlyBudgetMinor else prefs.remove(KEY_MONTHLY_BUDGET_MINOR)
        }
    }
    suspend fun currentBackupSettings(): BackupSettings = BackupSettings(
        currencyCode = currencyCode.firstValue(),
        defaultLeadDays = defaultLeadDays.firstValue(),
        themeMode = themeMode.firstValue(),
        appThemeKey = appThemeKey.firstValue(),
        monthlyBudgetMinor = monthlyBudgetMinor.firstValue(),
        accentKey = accentKey.firstValue(),
        surfaceEffectKey = surfaceEffectKey.firstValue()
    )
    private suspend fun <T> Flow<T>.firstValue(): T = this.first()
    companion object {
        private val KEY_CURRENCY = stringPreferencesKey("currency_code")
        private val KEY_LEAD = intPreferencesKey("default_lead_days")
        private val KEY_ONBOARDED = booleanPreferencesKey("onboarding_done")
        private val KEY_SHOWCASE_SEEDED = booleanPreferencesKey("showcase_seeded")
        private val KEY_MEMBER_SINCE = longPreferencesKey("member_since_epoch_day")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        private val KEY_SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
        private val KEY_NOTIFICATION_ACCESS = booleanPreferencesKey("notification_access_enabled")
        private val KEY_APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        private val KEY_PREMIUM_CACHED = booleanPreferencesKey("premium_cached")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_APP_THEME = stringPreferencesKey("app_theme_key")
        private val KEY_ACCENT = stringPreferencesKey("accent_key")
        private val KEY_SURFACE_EFFECT = stringPreferencesKey("ui_effect")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        private val KEY_MONTHLY_BUDGET_MINOR = longPreferencesKey("monthly_budget_minor")
        private val KEY_FORM_DRAFT = stringPreferencesKey("form_draft_json")
        private val KEY_BACKUP_ENABLED = booleanPreferencesKey("scheduled_backup_enabled")
        private val KEY_BACKUP_INTERVAL_DAYS = intPreferencesKey("scheduled_backup_interval_days")
        private val KEY_BACKUP_LAST_MS = longPreferencesKey("scheduled_backup_last_ms")
        private val KEY_TRIAL_COUNTDOWN = booleanPreferencesKey("trial_countdown_enabled")
        private val KEY_CAP_WARNING_PERCENT = intPreferencesKey("cap_warning_percent")
        private val KEY_AUTO_SAVE_DRAFTS = booleanPreferencesKey("auto_save_drafts_enabled")
        private val KEY_UNUSED_CHECK_PROMPT = booleanPreferencesKey("unused_check_prompt_enabled")
        private val KEY_UNUSED_CHECK_DAYS = intPreferencesKey("unused_check_days")
        private val KEY_CRASH_DIAGNOSTICS = booleanPreferencesKey("crash_diagnostics_enabled")
        private val KEY_WEEK_START_MONDAY = booleanPreferencesKey("week_start_monday")
        private val KEY_COMPACT_ROWS = booleanPreferencesKey("compact_rows_enabled")
        private val KEY_WEEKLY_DIGEST = booleanPreferencesKey("weekly_digest_enabled")
        private val KEY_QUIET_HOURS = booleanPreferencesKey("quiet_hours_enabled")
        private val KEY_SOUND_MODE = stringPreferencesKey("sound_mode")
        private val KEY_LOCK_TIMEOUT_MINUTES = intPreferencesKey("lock_timeout_minutes")
        private val KEY_HIDE_TOTALS_RECENTS = booleanPreferencesKey("hide_totals_recents")
        private val KEY_BACKUP_INCLUDE_DRAFTS = booleanPreferencesKey("backup_include_drafts")
        const val SOUND_CHIME_VIBRATE = "chime_vibrate"
        const val SOUND_VIBRATE_ONLY = "vibrate_only"
        const val SOUND_SILENT = "silent"
        const val MAX_MONTHLY_BUDGET_MINOR = 999_999_999L
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        val THEME_MODES = setOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)
        val APP_THEME_KEYS = setOf("sage", "ocean", "clay", "forest", "sand", "midnight", "rose", "mono", "cupertino")
        val ACCENT_KEYS = setOf("default", "mint", "cyan", "cobalt", "violet", "magenta", "rose", "coral", "amber", "lime", "mono")
        val SURFACE_EFFECT_KEYS = setOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")
    }
}

/** Pure key constants shared with backup/widget code without touching Android resources. */
object AccentDefaults {
    const val DEFAULT = "default"
    val KEYS = setOf("default", "mint", "cyan", "cobalt", "violet", "magenta", "rose", "coral", "amber", "lime", "mono")
    fun sanitize(key: String?): String = key?.takeIf { it in KEYS } ?: DEFAULT
}

/** Pure key constants for the surface-effect axis (independent of palette theme). */
object SurfaceEffectDefaults {
    const val DEFAULT = "glass"
    val KEYS = setOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")
    fun sanitize(key: String?): String = key?.takeIf { it in KEYS } ?: DEFAULT
}
