package com.app.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import java.time.LocalDate

@Entity(tableName = "renewal_items")
data class RenewalItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: RenewalCategory,
    val costMinor: Long,
    val currencyCode: String,
    val startEpochDay: Long,
    val nextRenewalEpochDay: Long,
    val recurrence: Recurrence,
    val customDays: Int? = null,
    val reminderLeadDays: Int = 2,
    val isActive: Boolean = true,
    val notes: String? = null,
    val templateKey: String? = null,
    // v1.1: stable identity for sync + optimistic-concurrency timestamp. Defaulted so
    // all existing call sites / backup v1 imports keep compiling unchanged.
    val clientId: String = "",
    val updatedAtEpochMs: Long = 0L,
    // v1.2 cancellation tracking (nullable so all existing call sites & v1-v4 backups stay valid).
    val cancelledAtEpochDay: Long? = null,
    val cancelReason: String? = null,
    // v1.3 per-item reminder time (minutes from midnight) and extra lead days (CSV, sorted unique).
    val reminderTimeMinutes: Int = 540,
    val extraReminderLeadDays: String = "",
    // v1.4 payment method label shown on Detail/Add (e.g. "Apple Pay ··4821").
    val paymentMethod: String = ""
) {
    val startDate: LocalDate get() = LocalDate.ofEpochDay(startEpochDay)
    val nextRenewalDate: LocalDate get() = LocalDate.ofEpochDay(nextRenewalEpochDay)
    val isCancelled: Boolean get() = cancelledAtEpochDay != null
    val reminderLeads: List<Int> get() = com.app.myapplication.domain.ReminderPlan.allLeadDays(reminderLeadDays, extraReminderLeadDays)
}

