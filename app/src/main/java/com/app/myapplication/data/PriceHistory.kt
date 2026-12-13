package com.app.myapplication.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One recorded cost for a renewal item. A new row is written when an item is
 * created and whenever its cost (or currency) changes, so price increases can
 * be detected / shown later without overloading [RenewalItem].
 */
@Entity(
    tableName = "price_history",
    indices = [Index(value = ["itemId"])]
)
data class PriceHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val costMinor: Long,
    val currencyCode: String,
    val recordedAtEpochMs: Long
)
