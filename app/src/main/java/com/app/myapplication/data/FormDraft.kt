package com.app.myapplication.data

import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * In-progress Add/Edit form state, persisted while the user types so closing the screen or the
 * app never loses their setup. This is separate from [DetectedDraft], which holds subscription
 * guesses from billing notifications.
 *
 * Nullable [pickedEpochDay] and [lead] mean "untouched": the screen keeps its own defaults for
 * those, so a pristine form is never mistaken for a resumable draft.
 */
@Serializable
data class FormDraft(
    val itemId: Long = 0L,
    val name: String = "",
    val categoryKey: String = "",
    val recurrenceKey: String = "",
    val costText: String = "",
    val currency: String = "",
    val pickedEpochDay: Long? = null,
    val lead: Int? = null,
    val customDaysText: String = "",
    val notes: String = "",
    val paymentMethod: String = "",
    val templateKey: String? = null,
    val isFree: Boolean = false,
    val reminderTimeMinutes: Int? = null,
    val extraLeadsCsv: String? = null,
    val savedAtEpochMs: Long = 0L
)

/** JSON codec for [FormDraft]; hostile or stale stored values are sanitized on the way in. */
object FormDraftCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(draft: FormDraft): String = json.encodeToString(FormDraft.serializer(), draft.sanitized())

    fun decode(raw: String?): FormDraft? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(FormDraft.serializer(), raw) }
            .getOrNull()
            ?.sanitized()
    }

    fun FormDraft.sanitized(): FormDraft {
        val category = runCatching { RenewalCategory.valueOf(categoryKey) }.getOrNull()
        val recurrence = runCatching { Recurrence.valueOf(recurrenceKey) }.getOrNull()
        val safeDate = pickedEpochDay?.takeIf { runCatching { LocalDate.ofEpochDay(it) }.isSuccess }
        val safeCurrency = currency.uppercase()
            .takeIf { Validation.validateCurrencyCode(it) == null }
            .orEmpty()
        return copy(
            itemId = itemId.coerceAtLeast(0L),
            name = name.take(Validation.MAX_NAME_LEN),
            categoryKey = category?.name.orEmpty(),
            recurrenceKey = recurrence?.name.orEmpty(),
            costText = costText.filter { it.isDigit() || it == '.' || it == ',' }.take(12),
            currency = safeCurrency,
            pickedEpochDay = safeDate,
            lead = lead?.coerceIn(Validation.MIN_REMINDER_LEAD_DAYS, Validation.MAX_REMINDER_LEAD_DAYS),
            customDaysText = customDaysText.filter { it.isDigit() }.take(4),
            notes = notes.take(Validation.MAX_NOTES_LEN),
            paymentMethod = paymentMethod.trim().take(60),
            templateKey = templateKey?.take(40),
            reminderTimeMinutes = reminderTimeMinutes?.coerceIn(0, 1439),
            extraLeadsCsv = extraLeadsCsv?.let {
                com.app.myapplication.domain.ReminderPlan.parseExtraCsv(it).joinToString(",")
            },
            savedAtEpochMs = savedAtEpochMs.coerceAtLeast(0L)
        )
    }
}
