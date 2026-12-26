package com.app.myapplication.data

import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import java.time.LocalDate

object Backup {
    /**
     * v8 adds payment history, custom templates and per-item reminder time / multiple leads.
     * v1-v7 files still import unchanged: all new fields are optional with safe defaults.
     */
    const val VERSION = 8
    const val MAX_IMPORT_CHARS = 5_000_000
    const val MAX_IMPORT_ITEMS = 5000
    const val MAX_IMPORT_PAYMENTS = 20000
    const val MAX_IMPORT_TEMPLATES = 200
    private const val MAX_NAME_CHARS = 120
    private const val MAX_TEMPLATE_CHARS = 80
    const val MIN_EPOCH_DAY = 0L
    val MAX_EPOCH_DAY: Long = LocalDate.of(9999, 12, 31).toEpochDay()
    const val MAX_UPDATED_AT_MS = 32_503_680_000_000L // year 3000 guard for merge timestamps

    private val THEME_KEYS = setOf("sage", "ocean", "clay", "forest", "sand", "midnight", "rose", "mono", "cupertino")
    internal val SURFACE_EFFECT_KEYS = setOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")
    private val THEME_MODES = setOf("system", "light", "dark")

    fun esc(s: String): String = buildString {
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\")
            '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c.code < 0x20) append(String.format("\\u%04x", c.code)) else append(c)
        }
    }

    internal fun isValidEpochDay(day: Long): Boolean = day in MIN_EPOCH_DAY..MAX_EPOCH_DAY

    /** Stable identity for merge de-duplication (case-insensitive name + price + due date + currency). */
    fun duplicateKey(item: RenewalItem): String =
        item.name.lowercase() + "|" + item.costMinor + "|" + item.nextRenewalEpochDay + "|" + item.currencyCode

    fun exportJson(
        items: List<RenewalItem>,
        settings: BackupSettings? = null,
        payments: List<PaymentRecord> = emptyList(),
        templates: List<CustomTemplate> = emptyList()
    ): String = buildString {
        val nowMs = System.currentTimeMillis()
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
            // v8 additions (optional on import, so v1-v7 backups still load)
            append(",\"reminderTimeMinutes\":").append(ReminderPlan.sanitizeTimeMinutes(it.reminderTimeMinutes))
            if (it.paymentMethod.isNotBlank()) append(",\"paymentMethod\":\"").append(esc(it.paymentMethod.take(40))).append("\"")
            if (it.extraReminderLeadDays.isNotBlank()) {
                append(",\"extraReminderLeadDays\":\"").append(esc(it.extraReminderLeadDays)).append("\"")
            }
            append(",\"exportedAtEpochMs\":").append(nowMs)
            append("}")
        }
        append("]")
        if (payments.isNotEmpty()) {
            append(",\"payments\":[")
            payments.forEachIndexed { idx, p ->
                if (idx > 0) append(",")
                append("{")
                append("\"itemClientId\":\"").append(esc(p.itemClientId)).append("\",")
                append("\"itemName\":\"").append(esc(p.itemName)).append("\",")
                append("\"amountMinor\":").append(p.amountMinor).append(",")
                append("\"currencyCode\":\"").append(esc(p.currencyCode)).append("\",")
                append("\"paidAtEpochMs\":").append(p.paidAtEpochMs).append(",")
                append("\"dueEpochDay\":").append(p.dueEpochDay)
                append("}")
            }
            append("]")
        }
        if (templates.isNotEmpty()) {
            append(",\"templates\":[")
            templates.forEachIndexed { idx, t ->
                if (idx > 0) append(",")
                append("{")
                append("\"name\":\"").append(esc(t.name)).append("\",")
                append("\"category\":\"").append(t.category.name).append("\",")
                append("\"recurrence\":\"").append(t.recurrence.name).append("\",")
                append("\"costMinor\":").append(t.costMinor).append(",")
                append("\"currencyCode\":\"").append(esc(t.currencyCode)).append("\",")
                append("\"reminderLeadDays\":").append(t.reminderLeadDays.coerceIn(0, 30)).append(",")
                if (t.customDays != null) append("\"customDays\":").append(t.customDays).append(",")
                if (t.notes != null) append("\"notes\":\"").append(esc(t.notes)).append("\",")
                append("\"reminderTimeMinutes\":").append(ReminderPlan.sanitizeTimeMinutes(t.reminderTimeMinutes)).append(",")
                append("\"createdAtEpochMs\":").append(t.createdAtEpochMs)
                append("}")
            }
            append("]")
        }
        append("}")
    }

    /**
     * Result of a hardened import: accepted items plus how many rows were skipped
     * (invalid/hostile/duplicate). v1-v7 files import unchanged (new fields optional).
     */
    data class ImportResult(
        val items: List<RenewalItem>,
        val skipped: Int,
        val settings: BackupSettings? = null,
        val payments: List<PaymentRecord> = emptyList(),
        val templates: List<CustomTemplate> = emptyList(),
        val version: Int = VERSION
    ) {
        val importedCount: Int get() = items.size
    }

    /** Extracts the body of a top-level JSON array by key using balanced-bracket scanning. */
    private fun extractArray(text: String, key: String): String? {
        val match = Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*\\[").find(text) ?: return null
        val start = match.range.last + 1
        var depth = 1
        var inStr = false
        var escNext = false
        var i = start
        while (i < text.length) {
            val c = text[i]
            if (inStr) {
                if (escNext) escNext = false
                else if (c == '\\') escNext = true
                else if (c == '"') inStr = false
            } else when (c) {
                '"' -> inStr = true
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) return text.substring(start, i)
                }
            }
            i++
        }
        return null
    }

    /** Yields each balanced top-level `{...}` object inside [arrayBody]. */
    private fun forEachObject(arrayBody: String, onMalformed: () -> Unit, block: (String) -> Unit) {
        var i = 0
        while (i < arrayBody.length) {
            if (arrayBody[i] == '{') {
                var depth = 0; var j = i; var inStr = false; var escNext = false
                while (j < arrayBody.length) {
                    val c = arrayBody[j]
                    if (escNext) escNext = false
                    else if (c == '\\' && inStr) escNext = true
                    else if (c == '"') inStr = !inStr
                    else if (!inStr && c == '{') depth++
                    else if (!inStr && c == '}') {
                        depth--
                        if (depth == 0) break
                    }
                    j++
                }
                if (depth != 0) { onMalformed(); return }
                block(arrayBody.substring(i, j + 1))
                i = j + 1
            } else i++
        }
    }

    private fun strField(obj: String, key: String): String? =
        Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(obj)
            ?.groupValues?.get(1)?.let { unesc(it) }

    private fun numField(obj: String, key: String): Long? =
        Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*(-?\\d+)").find(obj)
            ?.groupValues?.get(1)?.toLongOrNull()

    private fun boolField(obj: String, key: String, def: Boolean): Boolean =
        Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*(true|false)").find(obj)
            ?.groupValues?.get(1)?.let { it == "true" } ?: def

    fun importJsonDetailed(text: String): ImportResult {
        if (text.isBlank()) error("Invalid backup: empty file")
        if (text.length > MAX_IMPORT_CHARS) error("Backup file is too large")
        val ver = Regex("\"version\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        require(ver in 1..VERSION) { "Unsupported backup version $ver" }
        val itemsArr = extractArray(text, "items") ?: error("Invalid backup: missing items")
        val out = mutableListOf<RenewalItem>()
        var skipped = 0
        val seenKeys = HashSet<String>()
        forEachObject(itemsArr, onMalformed = { skipped++ }) { obj ->
            if (out.size >= MAX_IMPORT_ITEMS) { skipped++; return@forEachObject }
            val rawName = strField(obj, "name")
            if (rawName == null || rawName.length > MAX_NAME_CHARS) { skipped++; return@forEachObject }
            val name = Validation.cleanName(rawName)
            if (Validation.validateName(name) != null) { skipped++; return@forEachObject }
            val nextRaw = numField(obj, "nextRenewalEpochDay")
            val startRaw = numField(obj, "startEpochDay") ?: nextRaw
            val costRaw = numField(obj, "costMinor") ?: 0L
            if (nextRaw == null || startRaw == null || !isValidEpochDay(nextRaw) || !isValidEpochDay(startRaw) ||
                costRaw !in 0L..Validation.MAX_COST_MINOR
            ) { skipped++; return@forEachObject }
            val curRaw = Validation.cleanCurrencyCode(strField(obj, "currencyCode") ?: "USD")
            val cur = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
            val customRaw = numField(obj, "customDays")?.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }?.toInt()
            val custom = if (Validation.validateCustomDays(customRaw) == null) customRaw else null
            val lead = (numField(obj, "reminderLeadDays") ?: 2L).coerceIn(0L, 30L).toInt()
            val extraRaw = ReminderPlan.parseExtraCsv(strField(obj, "extraReminderLeadDays")?.take(400))
            val (safeLead, extraCsv) = ReminderPlan.encodeLeads(listOf(lead) + extraRaw, lead)
            val timeMinutes = (numField(obj, "reminderTimeMinutes") ?: ReminderPlan.DEFAULT_TIME_MINUTES.toLong())
                .coerceIn(0L, 1439L).toInt()
            val rawNotes = strField(obj, "notes")?.take(Validation.MAX_NOTES_LEN)
            val notes = Validation.cleanNotes(rawNotes)
            val tpl = strField(obj, "templateKey")?.takeIf { it.isNotBlank() && it.length <= MAX_TEMPLATE_CHARS && it.none(Char::isISOControl) }
            val updatedRaw = numField(obj, "updatedAtEpochMs") ?: 0L
            val updated = updatedRaw.takeIf { it in 0L..MAX_UPDATED_AT_MS } ?: 0L
            val cancelledRaw = numField(obj, "cancelledAtEpochDay")
            val cancelledAt = cancelledRaw?.takeIf { isValidEpochDay(it) }
            val reasonRaw = strField(obj, "cancelReason")
            val cancelReason = if (cancelledAt != null) reasonRaw?.takeIf { it in com.app.myapplication.domain.CancellationSavings.ALL_REASONS } else null
            val item = RenewalItem(
                name = name,
                category = runCatching { RenewalCategory.valueOf(strField(obj, "category") ?: "OTHER") }.getOrElse { RenewalCategory.OTHER },
                costMinor = costRaw,
                currencyCode = cur,
                startEpochDay = startRaw,
                nextRenewalEpochDay = nextRaw,
                recurrence = runCatching { Recurrence.valueOf(strField(obj, "recurrence") ?: "ONE_TIME") }.getOrElse { Recurrence.ONE_TIME },
                customDays = custom,
                reminderLeadDays = safeLead,
                isActive = if (cancelledAt != null) false else boolField(obj, "isActive", true),
                notes = notes,
                templateKey = tpl,
                clientId = (strField(obj, "clientId") ?: "").filter { !it.isISOControl() }.take(128),
                updatedAtEpochMs = updated,
                cancelledAtEpochDay = cancelledAt,
                cancelReason = cancelReason,
                reminderTimeMinutes = timeMinutes,
                extraReminderLeadDays = extraCsv,
                paymentMethod = (strField(obj, "paymentMethod") ?: "").filter { !it.isISOControl() }.take(40)
            )
            if (!seenKeys.add(duplicateKey(item))) { skipped++; return@forEachObject }
            out.add(item)
        }

        val payments = mutableListOf<PaymentRecord>()
        val seenPayments = HashSet<String>()
        extractArray(text, "payments")?.let { body ->
            forEachObject(body, onMalformed = {}) { obj ->
                if (payments.size >= MAX_IMPORT_PAYMENTS) return@forEachObject
                val rawName = strField(obj, "itemName")?.take(MAX_NAME_CHARS) ?: return@forEachObject
                val pName = Validation.cleanName(rawName)
                if (Validation.validateName(pName) != null) return@forEachObject
                val amount = numField(obj, "amountMinor") ?: return@forEachObject
                if (amount !in 0L..Validation.MAX_COST_MINOR) return@forEachObject
                val curRaw = Validation.cleanCurrencyCode(strField(obj, "currencyCode") ?: "USD")
                val cur = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
                val paidAt = numField(obj, "paidAtEpochMs")?.takeIf { it in 1L..MAX_UPDATED_AT_MS } ?: return@forEachObject
                val due = numField(obj, "dueEpochDay")?.takeIf { isValidEpochDay(it) } ?: return@forEachObject
                val itemClientId = (strField(obj, "itemClientId") ?: "").filter { !it.isISOControl() }.take(128)
                val key = itemClientId + "|" + paidAt + "|" + amount + "|" + cur
                if (!seenPayments.add(key)) return@forEachObject
                payments.add(
                    PaymentRecord(
                        itemId = 0L,
                        itemClientId = itemClientId,
                        itemName = pName,
                        amountMinor = amount,
                        currencyCode = cur,
                        paidAtEpochMs = paidAt,
                        dueEpochDay = due
                    )
                )
            }
        }

        val templates = mutableListOf<CustomTemplate>()
        val seenTemplates = HashSet<String>()
        extractArray(text, "templates")?.let { body ->
            forEachObject(body, onMalformed = {}) { obj ->
                if (templates.size >= MAX_IMPORT_TEMPLATES) return@forEachObject
                val rawName = strField(obj, "name")?.take(MAX_NAME_CHARS) ?: return@forEachObject
                val tName = Validation.cleanName(rawName)
                if (Validation.validateName(tName) != null) return@forEachObject
                val cost = (numField(obj, "costMinor") ?: 0L).takeIf { it in 0L..Validation.MAX_COST_MINOR } ?: 0L
                val curRaw = Validation.cleanCurrencyCode(strField(obj, "currencyCode") ?: "USD")
                val cur = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
                val customRaw = numField(obj, "customDays")?.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }?.toInt()
                val custom = if (Validation.validateCustomDays(customRaw) == null) customRaw else null
                val tKey = tName.lowercase() + "|" + cost + "|" + cur
                if (!seenTemplates.add(tKey)) return@forEachObject
                templates.add(
                    CustomTemplate(
                        name = tName,
                        category = runCatching { RenewalCategory.valueOf(strField(obj, "category") ?: "OTHER") }.getOrElse { RenewalCategory.OTHER },
                        recurrence = runCatching { Recurrence.valueOf(strField(obj, "recurrence") ?: "ONE_TIME") }.getOrElse { Recurrence.ONE_TIME },
                        costMinor = cost,
                        currencyCode = cur,
                        reminderLeadDays = (numField(obj, "reminderLeadDays") ?: 2L).coerceIn(0L, 30L).toInt(),
                        customDays = custom,
                        notes = Validation.cleanNotes(strField(obj, "notes")?.take(Validation.MAX_NOTES_LEN)),
                        reminderTimeMinutes = (numField(obj, "reminderTimeMinutes") ?: ReminderPlan.DEFAULT_TIME_MINUTES.toLong())
                            .coerceIn(0L, 1439L).toInt(),
                        createdAtEpochMs = (numField(obj, "createdAtEpochMs") ?: 0L).coerceIn(0L, MAX_UPDATED_AT_MS)
                    )
                )
            }
        }

        val settingsObj = Regex("\"settings\"\\s*:\\s*\\{([^}]*)\\}").find(text)?.groupValues?.get(1)
        val importedSettings = settingsObj?.let { obj ->
            val curRaw = Validation.cleanCurrencyCode(strField(obj, "currencyCode") ?: "USD")
            val currency = if (Validation.validateCurrencyCode(curRaw) == null) curRaw else "USD"
            val modeRaw = strField(obj, "themeMode") ?: "system"
            val mode = modeRaw.takeIf { it in THEME_MODES } ?: "system"
            val themeRaw = strField(obj, "appThemeKey") ?: "sage"
            val theme = themeRaw.takeIf { it in THEME_KEYS } ?: "sage"
            val accent = AccentDefaults.sanitize(strField(obj, "accentKey"))
            val effectRaw = strField(obj, "surfaceEffectKey") ?: SurfaceEffectDefaults.DEFAULT
            val effect = effectRaw.takeIf { it in SURFACE_EFFECT_KEYS } ?: SurfaceEffectDefaults.DEFAULT
            BackupSettings(
                currencyCode = currency,
                defaultLeadDays = (numField(obj, "defaultLeadDays") ?: 2L).coerceIn(0L, 30L).toInt(),
                themeMode = mode,
                appThemeKey = theme,
                monthlyBudgetMinor = (numField(obj, "monthlyBudgetMinor") ?: 0L).coerceIn(0L, SettingsRepository.MAX_MONTHLY_BUDGET_MINOR),
                accentKey = accent,
                surfaceEffectKey = effect
            )
        }
        return ImportResult(out, skipped, importedSettings, payments, templates, ver)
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
