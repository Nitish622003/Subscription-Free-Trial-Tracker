package com.app.myapplication.data

import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import java.time.LocalDate

object Backup {
    /** v7 adds persisted Surface Effect key; v1-v6 files still import unchanged (defaults to glass). */
    const val VERSION = 7
    const val MAX_IMPORT_CHARS = 5_000_000
    const val MAX_IMPORT_ITEMS = 5000
    private const val MAX_NAME_CHARS = 120
    private const val MAX_TEMPLATE_CHARS = 80
    const val MIN_EPOCH_DAY = 0L
    val MAX_EPOCH_DAY: Long = LocalDate.of(9999, 12, 31).toEpochDay()
    const val MAX_UPDATED_AT_MS = 32_503_680_000_000L // year 3000 guard for merge timestamps

    private val THEME_KEYS = setOf("sage", "ocean", "clay", "forest", "sand", "midnight", "rose", "mono", "cupertino")
    internal val SURFACE_EFFECT_KEYS = setOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")
    private val THEME_MODES = setOf("system", "light", "dark")

    private fun esc(s: String): String = buildString {
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\")
            '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c.code < 0x20) append(String.format("\\u%04x", c.code)) else append(c)
        }
    }

    internal fun isValidEpochDay(day: Long): Boolean = day in MIN_EPOCH_DAY..MAX_EPOCH_DAY

    fun exportJson(items: List<RenewalItem>, settings: BackupSettings? = null): String = buildString {
        append("{\"version\":").append(VERSION)
        if (settings != null) {
            append(",\"settings\":{")
            append("\"currencyCode\":\"").append(esc(settings.currencyCode)).append("\",")
            append("\"defaultLeadDays\":").append(settings.defaultLeadDays.coerceIn(0, 30)).append(",")
            append("\"themeMode\":\"").append(esc(settings.themeMode.takeIf { it in THEME_MODES } ?: "system")).append("\",")
            append("\"appThemeKey\":\"").append(esc(settings.appThemeKey.takeIf { it in THEME_KEYS } ?: "sage")).append("\",")
            append("\"accentKey\":\"").append(esc(AccentDefaults.sanitize(settings.accentKey))).append("\",")
            append("\"surfaceEffectKey\":\"").append(esc(SurfaceEffectDefaults.sanitize(settings.surfaceEffectKey))).append("\",")
            append("\"monthlyBudgetMinor\":").append(settings.monthlyBudgetMinor.coerceIn(0L, SettingsRepository.MAX_MONTHLY_BUDGET_MINOR))
            append("}")
        }
        append(",\"items\":[")
        items.forEachIndexed { idx, it ->
            if (idx > 0) append(",")
            append("{")
            append("\"name\":\"").append(esc(it.name)).append("\",")
            append("\"category\":\"").append(it.category.name).append("\",")
            append("\"costMinor\":").append(it.costMinor).append(",")
            append("\"currencyCode\":\"").append(esc(it.currencyCode)).append("\",")
            append("\"startEpochDay\":").append(it.startEpochDay).append(",")
            append("\"nextRenewalEpochDay\":").append(it.nextRenewalEpochDay).append(",")
            append("\"recurrence\":\"").append(it.recurrence.name).append("\"")
            if (it.customDays != null) append(",\"customDays\":").append(it.customDays)
            append(",\"reminderLeadDays\":").append(it.reminderLeadDays).append(",\"isActive\":").append(it.isActive)
            if (it.notes != null) append(",\"notes\":\"").append(esc(it.notes)).append("\"")
            if (it.templateKey != null) append(",\"templateKey\":\"").append(esc(it.templateKey)).append("\"")
            // v2 additions (optional on import, so v1 backups still load)
            if (it.clientId.isNotEmpty()) append(",\"clientId\":\"").append(esc(it.clientId)).append("\"")
            if (it.updatedAtEpochMs != 0L) append(",\"updatedAtEpochMs\":").append(it.updatedAtEpochMs)
            // v5 additions (optional on import, so v1-v4 backups still load)
            if (it.cancelledAtEpochDay != null) append(",\"cancelledAtEpochDay\":").append(it.cancelledAtEpochDay)
            if (it.cancelReason != null) append(",\"cancelReason\":\"").append(esc(it.cancelReason)).append("\"")
            append(",\"exportedAtEpochMs\":").append(System.currentTimeMillis())
            append("}")
        }
        append("]}")
    }

    /**
     * Result of a hardened import: accepted items plus how many rows were skipped
     * (invalid/hostile/duplicate). v1-v5 files import unchanged (new fields optional).
     */
    data class ImportResult(val items: List<RenewalItem>, val skipped: Int, val settings: BackupSettings? = null) {
        val importedCount: Int get() = items.size
    }

    fun importJsonDetailed(text: String): ImportResult {
        if (text.isBlank()) error("Invalid backup: empty file")
        if (text.length > MAX_IMPORT_CHARS) error("Backup file is too large")
        val ver = Regex("\"version\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        require(ver in 1..VERSION) { "Unsupported backup version $ver" }
        // Escape both brackets/braces: Android's ICU regex engine rejects bare `]`/`}` outside classes.
        val itemsArr = Regex("\"items\"\\s*:\\s*\\[(.*)\\]\\s*\\}", RegexOption.DOT_MATCHES_ALL).find(text)?.groupValues?.get(1)
            ?: error("Invalid backup: missing items")
        val out = mutableListOf<RenewalItem>()
        var skipped = 0
        val seenKeys = HashSet<String>()
        var i = 0
        while (i < itemsArr.length) {
            if (itemsArr[i] == '{') {
                var depth = 0; var j = i; var inStr = false; var escNext = false
                while (j < itemsArr.length) {
                    val c = itemsArr[j]
                    if (escNext) escNext = false else if (c == '\\' && inStr) escNext = true else if (c == '"') inStr = !inStr else if (!inStr && c == '{') depth++ else if (!inStr && c == '}') { depth--; if (depth == 0) break }
                    j++
                }
                if (depth != 0) { skipped++; break }
                val obj = itemsArr.substring(i, j + 1)
                fun str(key: String): String? = Regex("\"" + key + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(obj)?.groupValues?.get(1)?.let { unesc(it) }
                fun num(key: String): Long? = Regex("\"" + key + "\"\\s*:\\s*(-?\\d+)").find(obj)?.groupValues?.get(1)?.toLongOrNull()
                fun bool(key: String, def: Boolean): Boolean = Regex("\"" + key + "\"\\s*:\\s*(true|false)").find(obj)?.groupValues?.get(1)?.let { it == "true" } ?: def
                val rawName = str("name")
                if (rawName == null || rawName.length > MAX_NAME_CHARS) { skipped++; i = j + 1; continue }
                val name = Validation.cleanName(rawName)
                if (Validation.validateName(name) != null) { skipped++; i = j + 1; continue }
                val nextRaw = num("nextRenewalEpochDay")
                val startRaw = num("startEpochDay") ?: nextRaw
                val costRaw = num("costMinor") ?: 0L
                if (nextRaw == null || startRaw == null || !isValidEpochDay(nextRaw) || !isValidEpochDay(startRaw) ||
                    costRaw !in 0L..Validation.MAX_COST_MINOR
                ) { skipped++; i = j + 1; continue }
                val curRaw = Validation.cleanCurrencyCode(str("currencyCode") ?: "USD")
                val cur = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
                val customRaw = num("customDays")?.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }?.toInt()
                val custom = if (Validation.validateCustomDays(customRaw) == null) customRaw else null
                val lead = (num("reminderLeadDays") ?: 2L).coerceIn(0L, 30L).toInt()
                val rawNotes = str("notes")?.take(Validation.MAX_NOTES_LEN)
                val notes = Validation.cleanNotes(rawNotes)
                val tpl = str("templateKey")?.takeIf { it.isNotBlank() && it.length <= MAX_TEMPLATE_CHARS && it.none(Char::isISOControl) }
                val updatedRaw = num("updatedAtEpochMs") ?: 0L
                val updated = updatedRaw.takeIf { it in 0L..MAX_UPDATED_AT_MS } ?: 0L
                val cancelledRaw = num("cancelledAtEpochDay")
                val cancelledAt = cancelledRaw?.takeIf { isValidEpochDay(it) }
                val reasonRaw = str("cancelReason")
                val cancelReason = if (cancelledAt != null) reasonRaw?.takeIf { it in com.app.myapplication.domain.CancellationSavings.ALL_REASONS } else null
                val dupKey = name.lowercase() + "|" + costRaw + "|" + nextRaw + "|" + cur
                if (!seenKeys.add(dupKey)) { skipped++; i = j + 1; continue }
                if (out.size >= MAX_IMPORT_ITEMS) { skipped++; i = j + 1; continue }
                out.add(
                    RenewalItem(
                        name = name,
                        category = runCatching { RenewalCategory.valueOf(str("category") ?: "OTHER") }.getOrElse { RenewalCategory.OTHER },
                        costMinor = costRaw,
                        currencyCode = cur,
                        startEpochDay = startRaw,
                        nextRenewalEpochDay = nextRaw,
                        recurrence = runCatching { Recurrence.valueOf(str("recurrence") ?: "ONE_TIME") }.getOrElse { Recurrence.ONE_TIME },
                        customDays = custom,
                        reminderLeadDays = lead,
                        isActive = if (cancelledAt != null) false else bool("isActive", true),
                        notes = notes,
                        templateKey = tpl,
                        clientId = (str("clientId") ?: "").filter { !it.isISOControl() }.take(128),
                        updatedAtEpochMs = updated,
                        cancelledAtEpochDay = cancelledAt,
                        cancelReason = cancelReason
                    )
                )
                i = j + 1
            } else i++
        }
        val settingsObj = Regex("\"settings\"\\s*:\\s*\\{([^}]*)\\}").find(text)?.groupValues?.get(1)
        val importedSettings = settingsObj?.let { obj ->
            fun s(key: String): String? = Regex("\"" + key + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(obj)?.groupValues?.get(1)?.let { unesc(it) }
            fun n(key: String): Long? = Regex("\"" + key + "\"\\s*:\\s*(-?\\d+)").find(obj)?.groupValues?.get(1)?.toLongOrNull()
            val curRaw = Validation.cleanCurrencyCode(s("currencyCode") ?: "USD")
            val currency = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
            val modeRaw = s("themeMode") ?: "system"
            val mode = modeRaw.takeIf { it in THEME_MODES } ?: "system"
            val themeRaw = s("appThemeKey") ?: "sage"
            val theme = themeRaw.takeIf { it in THEME_KEYS } ?: "sage"
            val accent = AccentDefaults.sanitize(s("accentKey"))
            val effectRaw = s("surfaceEffectKey") ?: SurfaceEffectDefaults.DEFAULT
            val effect = effectRaw.takeIf { it in SURFACE_EFFECT_KEYS } ?: SurfaceEffectDefaults.DEFAULT
            BackupSettings(
                currencyCode = currency,
                defaultLeadDays = (n("defaultLeadDays") ?: 2L).coerceIn(0L, 30L).toInt(),
                themeMode = mode,
                appThemeKey = theme,
                monthlyBudgetMinor = (n("monthlyBudgetMinor") ?: 0L).coerceIn(0L, SettingsRepository.MAX_MONTHLY_BUDGET_MINOR),
                accentKey = accent,
                surfaceEffectKey = effect
            )
        }
        return ImportResult(out, skipped, importedSettings)
    }

    /** Legacy signature kept for existing callers/tests. Prefer [importJsonDetailed]. */
    fun importJson(text: String): List<RenewalItem> = importJsonDetailed(text).items

    private fun unesc(s: String): String = buildString {
        var k = 0
        while (k < s.length) {
            if (s[k] == '\\' && k + 1 < s.length) {
                when (s[k + 1]) {
                    'n' -> append('\n'); 'r' -> append('\r'); 't' -> append('\t')
                    'u' -> {
                        if (k + 5 < s.length) {
                            append(s.substring(k + 2, k + 6).toIntOrNull(16)?.toChar() ?: '?')
                            k += 4
                        }
                    }
                    else -> append(s[k + 1])
                }
                k += 2
            } else {
                append(s[k]); k++
            }
        }
    }
}
