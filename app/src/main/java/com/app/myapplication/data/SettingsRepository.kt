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
    val monthlyBudgetMinor: Long
)

class SettingsRepository(private val context: Context) {
    private val store = context.dataStore
    val currencyCode: Flow<String> = store.data.map { it[KEY_CURRENCY] ?: MoneyUtils.defaultCurrencyCode() }
    val defaultLeadDays: Flow<Int> = store.data.map { it[KEY_LEAD] ?: 2 }
    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDED] ?: false }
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
    val monthlyBudgetMinor: Flow<Long> = store.data.map { it[KEY_MONTHLY_BUDGET_MINOR] ?: 0L }
    suspend fun setCurrency(code: String) { store.edit { it[KEY_CURRENCY] = code } }
    suspend fun setDefaultLeadDays(days: Int) { store.edit { it[KEY_LEAD] = days.coerceIn(0, 30) } }
    suspend fun setOnboardingDone(done: Boolean) { store.edit { it[KEY_ONBOARDED] = done } }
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
    suspend fun setMonthlyBudgetMinor(minor: Long) {
        val safe = minor.coerceIn(0L, MAX_MONTHLY_BUDGET_MINOR)
        store.edit { prefs -> if (safe <= 0L) prefs.remove(KEY_MONTHLY_BUDGET_MINOR) else prefs[KEY_MONTHLY_BUDGET_MINOR] = safe }
    }
    suspend fun setSignedInEmail(email: String?) {
        store.edit { prefs -> if (email.isNullOrBlank()) prefs.remove(KEY_SIGNED_IN_EMAIL) else prefs[KEY_SIGNED_IN_EMAIL] = email }
    }
    suspend fun applyBackupSettings(settings: BackupSettings) {
        store.edit { prefs ->
            prefs[KEY_CURRENCY] = settings.currencyCode
            prefs[KEY_LEAD] = settings.defaultLeadDays
            prefs[KEY_THEME_MODE] = settings.themeMode
            prefs[KEY_APP_THEME] = settings.appThemeKey
            if (settings.monthlyBudgetMinor > 0L) prefs[KEY_MONTHLY_BUDGET_MINOR] = settings.monthlyBudgetMinor else prefs.remove(KEY_MONTHLY_BUDGET_MINOR)
        }
    }
    suspend fun currentBackupSettings(): BackupSettings = BackupSettings(
        currencyCode = currencyCode.firstValue(),
        defaultLeadDays = defaultLeadDays.firstValue(),
        themeMode = themeMode.firstValue(),
        appThemeKey = appThemeKey.firstValue(),
        monthlyBudgetMinor = monthlyBudgetMinor.firstValue()
    )
    private suspend fun <T> Flow<T>.firstValue(): T = this.first()
    companion object {
        private val KEY_CURRENCY = stringPreferencesKey("currency_code")
        private val KEY_LEAD = intPreferencesKey("default_lead_days")
        private val KEY_ONBOARDED = booleanPreferencesKey("onboarding_done")
        private val KEY_SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        private val KEY_SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
        private val KEY_NOTIFICATION_ACCESS = booleanPreferencesKey("notification_access_enabled")
        private val KEY_APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        private val KEY_PREMIUM_CACHED = booleanPreferencesKey("premium_cached")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_APP_THEME = stringPreferencesKey("app_theme_key")
        private val KEY_MONTHLY_BUDGET_MINOR = longPreferencesKey("monthly_budget_minor")
        const val MAX_MONTHLY_BUDGET_MINOR = 999_999_999L
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        val THEME_MODES = setOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)
        val APP_THEME_KEYS = setOf("sage", "ocean", "clay", "forest", "sand", "midnight", "rose", "mono")
    }
}