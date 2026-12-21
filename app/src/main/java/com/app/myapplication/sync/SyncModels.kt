package com.app.myapplication.sync

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import kotlinx.serialization.Serializable

/** Wire/domain models shared by local sync logic and any future remote store. */
@Serializable
data class SyncRecord(
    val clientId: String,
    val updatedAtEpochMs: Long,
    val deleted: Boolean = false,
    val item: RenewalItemRecord? = null
)

@Serializable
data class RenewalItemRecord(
    val name: String,
    val category: String,
    val costMinor: Long,
    val currencyCode: String,
    val startEpochDay: Long,
    val nextRenewalEpochDay: Long,
    val recurrence: String,
    val customDays: Int? = null,
    val reminderLeadDays: Int = 2,
    val isActive: Boolean = true,
    val notes: String? = null,
    val templateKey: String? = null,
    // v1.3: cancellation state travels with each record so cancelled items stay
    // distinct from paused ones after a sync round-trip.
    val isCancelled: Boolean = false,
    val cancelledAtEpochDay: Long? = null,
    val cancelReason: String? = null
) {
    fun toItem(id: Long = 0L, clientIdFallback: String = "", updatedAtEpochMs: Long = 0L): RenewalItem = RenewalItem(
        id = id,
        name = name,
        category = runCatching { RenewalCategory.valueOf(category) }.getOrElse { RenewalCategory.OTHER },
        costMinor = costMinor,
        currencyCode = currencyCode,
        startEpochDay = startEpochDay,
        nextRenewalEpochDay = nextRenewalEpochDay,
        recurrence = runCatching { Recurrence.valueOf(recurrence) }.getOrElse { Recurrence.ONE_TIME },
        customDays = customDays,
        reminderLeadDays = reminderLeadDays,
        isActive = if (isCancelled || cancelledAtEpochDay != null) false else isActive,
        notes = notes,
        templateKey = templateKey,
        clientId = clientIdFallback,
        updatedAtEpochMs = updatedAtEpochMs,
        cancelledAtEpochDay = cancelledAtEpochDay,
        cancelReason = cancelReason
    )

    companion object {
        fun from(item: RenewalItem): RenewalItemRecord = RenewalItemRecord(
            name = item.name,
            category = item.category.name,
            costMinor = item.costMinor,
            currencyCode = item.currencyCode,
            startEpochDay = item.startEpochDay,
            nextRenewalEpochDay = item.nextRenewalEpochDay,
            recurrence = item.recurrence.name,
            customDays = item.customDays,
            reminderLeadDays = item.reminderLeadDays,
            isActive = item.isActive,
            notes = item.notes,
            templateKey = item.templateKey,
            isCancelled = item.isCancelled,
            cancelledAtEpochDay = item.cancelledAtEpochDay,
            cancelReason = item.cancelReason
        )
    }
}
