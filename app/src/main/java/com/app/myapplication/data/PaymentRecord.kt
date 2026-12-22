package com.app.myapplication.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Immutable record of a payment marked by the user. Amount and currency are snapshotted at
 * charge time so later edits to the renewal never rewrite history. [itemClientId] keeps the
 * record linkable across backup import (where row ids are reassigned) and item deletion.
 */
@Entity(tableName = "payment_records", indices = [Index("itemId")])
data class PaymentRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val itemClientId: String = "",
    val itemName: String,
    val amountMinor: Long,
    val currencyCode: String,
    val paidAtEpochMs: Long,
    val dueEpochDay: Long
)

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payment_records ORDER BY paidAtEpochMs DESC")
    fun observeAll(): Flow<List<PaymentRecord>>

    @Query("SELECT * FROM payment_records WHERE itemId = :itemId ORDER BY paidAtEpochMs DESC")
    fun observeForItem(itemId: Long): Flow<List<PaymentRecord>>

    @Query("SELECT * FROM payment_records ORDER BY paidAtEpochMs DESC")
    suspend fun getAll(): List<PaymentRecord>

    @Insert
    suspend fun insert(record: PaymentRecord): Long

    @Insert
    suspend fun insertAll(records: List<PaymentRecord>)

    @Query("DELETE FROM payment_records WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM payment_records")
    suspend fun deleteAll()
}
