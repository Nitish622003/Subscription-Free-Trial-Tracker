package com.app.myapplication.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory

class Converters {
    @TypeConverter fun recurrenceFromString(v: String): Recurrence = runCatching { Recurrence.valueOf(v) }.getOrElse { Recurrence.MONTHLY }
    @TypeConverter fun recurrenceToString(v: Recurrence): String = v.name
    @TypeConverter fun categoryFromString(v: String): RenewalCategory = runCatching { RenewalCategory.valueOf(v) }.getOrElse { RenewalCategory.OTHER }
    @TypeConverter fun categoryToString(v: RenewalCategory): String = v.name
}

@Database(entities = [RenewalItem::class, PriceHistoryItem::class, DetectedDraft::class], version = 4, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun renewalDao(): RenewalDao
    abstract fun priceHistoryDao(): PriceHistoryDao
    abstract fun detectedDraftDao(): DetectedDraftDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        /** v1 -> v2: sync columns on renewal_items + new price_history table. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE renewal_items ADD COLUMN clientId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE renewal_items ADD COLUMN updatedAtEpochMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS price_history (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "itemId INTEGER NOT NULL, " +
                        "costMinor INTEGER NOT NULL, " +
                        "currencyCode TEXT NOT NULL, " +
                        "recordedAtEpochMs INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_price_history_itemId ON price_history(itemId)")
                // Backfill one history row per existing item so price-change has a baseline.
                db.execSQL(
                    "INSERT INTO price_history (itemId, costMinor, currencyCode, recordedAtEpochMs) " +
                        "SELECT id, costMinor, currencyCode, updatedAtEpochMs FROM renewal_items"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS detected_drafts (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "text TEXT NOT NULL, " +
                        "sourcePackage TEXT NOT NULL, " +
                        "parsedName TEXT, " +
                        "parsedCostMinor INTEGER, " +
                        "parsedCurrencyCode TEXT, " +
                        "parsedEpochDay INTEGER, " +
                        "createdAtEpochMs INTEGER NOT NULL, " +
                        "status TEXT NOT NULL)"
                )
            }
        }

        /** v3 -> v4: cancellation date and reason key on renewal_items. */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE renewal_items ADD COLUMN cancelledAtEpochDay INTEGER")
                db.execSQL("ALTER TABLE renewal_items ADD COLUMN cancelReason TEXT")
            }
        }

        /** Every migration path is explicit. There is intentionally no destructive fallback: an unmigrated schema fails loudly instead of erasing user data. */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "renewal_tracker.db"
                ).addMigrations(*ALL_MIGRATIONS).build()
                    .also { INSTANCE = it }
            }
    }
}

