package com.app.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectedDraftDao {
    @Query("SELECT * FROM detected_drafts WHERE status = 'pending' ORDER BY createdAtEpochMs DESC")
    fun observePending(): Flow<List<DetectedDraft>>

    @Query("SELECT COUNT(*) FROM detected_drafts WHERE status = 'pending'")
    fun observePendingCount(): Flow<Int>

    @Insert
    suspend fun insert(draft: DetectedDraft): Long

    @Query("UPDATE detected_drafts SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("DELETE FROM detected_drafts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM detected_drafts WHERE title = :title AND text = :text AND status = 'pending' AND createdAtEpochMs >= :sinceMs")
    suspend fun existsSimilar(title: String, text: String, sinceMs: Long): Int
}