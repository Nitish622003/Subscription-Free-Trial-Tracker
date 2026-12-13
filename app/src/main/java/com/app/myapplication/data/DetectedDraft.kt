package com.app.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "detected_drafts")
data class DetectedDraft(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val text: String,
    val sourcePackage: String,
    val parsedName: String?,
    val parsedCostMinor: Long?,
    val parsedCurrencyCode: String?,
    val parsedEpochDay: Long?,
    val createdAtEpochMs: Long,
    val status: String = "pending"
)
