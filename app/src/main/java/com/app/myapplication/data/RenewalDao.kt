package com.app.myapplication.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RenewalDao {
    @Query("SELECT * FROM renewal_items ORDER BY nextRenewalEpochDay ASC")
    fun observeAll(): Flow<List<RenewalItem>>

    @Query("SELECT * FROM renewal_items WHERE id = :id")
    fun observeById(id: Long): Flow<RenewalItem?>

    @Query("SELECT * FROM renewal_items WHERE id = :id")
    suspend fun getById(id: Long): RenewalItem?

    @Query("SELECT * FROM renewal_items WHERE isActive = 1")
    suspend fun getActive(): List<RenewalItem>

    @Query("SELECT * FROM renewal_items")
    suspend fun getAllOnce(): List<RenewalItem>

    @Insert
    suspend fun insert(item: RenewalItem): Long

    /** Re-inserts a row keeping its original id, used by undo after delete. */
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertWithId(item: RenewalItem): Long

    @Update
    suspend fun update(item: RenewalItem)

    @Delete
    suspend fun delete(item: RenewalItem)

    @Query("DELETE FROM renewal_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM renewal_items")
    suspend fun deleteAll()
}
