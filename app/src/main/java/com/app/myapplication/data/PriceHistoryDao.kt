package com.app.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

typealias PriceHistoryFlow = Flow<PriceHistoryItem>
typealias PriceHistoryList = List<PriceHistoryItem>

@Dao
interface PriceHistoryDao {
    @Query("SELECT * FROM price_history WHERE itemId = :itemId ORDER BY recordedAtEpochMs ASC")
    fun observeForItem(itemId: Long): PriceHistoryFlow

    @Query("SELECT * FROM price_history ORDER BY recordedAtEpochMs ASC")
    fun observeAll(): PriceHistoryFlow

    @Query("SELECT * FROM price_history WHERE itemId = :itemId ORDER BY recordedAtEpochMs ASC")
    suspend fun getForItem(itemId: Long): PriceHistoryList

    @Query("SELECT * FROM price_history ORDER BY recordedAtEpochMs ASC")
    suspend fun getAll(): PriceHistoryList

    @Insert
    suspend fun insert(history: PriceHistoryItem): Long

    @Query("DELETE FROM price_history WHERE itemId = :itemId")
    suspend fun deleteForItem(itemId: Long)

    @Query("DELETE FROM price_history")
    suspend fun deleteAll()
}

internal val priceHistoryDaoEndMarker = 1
