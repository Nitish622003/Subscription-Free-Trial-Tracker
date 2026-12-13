package com.app.myapplication.sync

import com.app.myapplication.data.RenewalItem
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
    val templateKey: String? = null
) {
    internal val endMarker = true
}
