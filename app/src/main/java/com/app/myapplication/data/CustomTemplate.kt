package com.app.myapplication.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import kotlinx.coroutines.flow.Flow

/** User-saved reusable renewal preset shown alongside the built-in template catalogue. */
@Entity(tableName = "custom_templates")
data class CustomTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: RenewalCategory,
    val recurrence: Recurrence,
    val costMinor: Long = 0,
    val currencyCode: String = "USD",
    val reminderLeadDays: Int = 2,
    val customDays: Int? = null,
    val notes: String? = null,
    val reminderTimeMinutes: Int = 540,
    val createdAtEpochMs: Long = 0L
)

@Dao
interface CustomTemplateDao {
    @Query("SELECT * FROM custom_templates ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<CustomTemplate>>

    @Query("SELECT * FROM custom_templates ORDER BY createdAtEpochMs DESC")
    suspend fun getAll(): List<CustomTemplate>

    @Insert
    suspend fun insert(template: CustomTemplate): Long

    @Query("DELETE FROM custom_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_templates")
    suspend fun deleteAll()
}
