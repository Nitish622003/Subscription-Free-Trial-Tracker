package com.app.myapplication

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.data.Backup
import com.app.myapplication.data.BackupSettings
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class V23RobolectricMigrationAndRepoTest {

    @Test fun roomMigrations1To4PreserveDataAndAddColumns() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v4.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Exact v1 schema
                db.execSQL(
                    "CREATE TABLE renewal_items (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "category TEXT NOT NULL, " +
                        "costMinor INTEGER NOT NULL, " +
                        "currencyCode TEXT NOT NULL, " +
                        "startEpochDay INTEGER NOT NULL, " +
                        "nextRenewalEpochDay INTEGER NOT NULL, " +
                        "recurrence TEXT NOT NULL, " +
                        "customDays INTEGER, " +
                        "reminderLeadDays INTEGER NOT NULL, " +
                        "isActive INTEGER NOT NULL, " +
                        "notes TEXT, " +
                        "templateKey TEXT)"
                )
                db.execSQL(
                    "INSERT INTO renewal_items " +
                        "(name, category, costMinor, currencyCode, startEpochDay, nextRenewalEpochDay, recurrence, customDays, reminderLeadDays, isActive, notes, templateKey) " +
                        "VALUES ('Music Stream', 'SUBSCRIPTION', 1199, 'USD', 20000, 20030, 'MONTHLY', NULL, 2, 1, NULL, 'spotify')"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        try {
            val db = helper.writableDatabase
            AppDatabase.MIGRATION_1_2.migrate(db)
            AppDatabase.MIGRATION_2_3.migrate(db)
            AppDatabase.MIGRATION_3_4.migrate(db)

            // Verify existing item survived with default values for new columns
            db.query(
                "SELECT name, costMinor, clientId, cancelledAtEpochDay, cancelReason FROM renewal_items"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Music Stream", cursor.getString(0))
                assertEquals(1199L, cursor.getLong(1))
                assertEquals("", cursor.getString(2))
                assertTrue(cursor.isNull(3))
                assertTrue(cursor.isNull(4))
            }

            // Verify v2 price_history backfill
            db.query("SELECT itemId, costMinor, currencyCode FROM price_history").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
                assertEquals(1199L, cursor.getLong(1))
                assertEquals("USD", cursor.getString(2))
            }

            // Verify v3 detected_drafts table exists
            db.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='detected_drafts'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test fun renewalDaoCancelResumeAndRestoreWithId() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.renewalDao()
            val today = LocalDate.of(2026, 7, 27)
            val id = dao.insert(
                RenewalItem(
                    name = "Cloud Plan",
                    category = RenewalCategory.SUBSCRIPTION,
                    costMinor = 999L,
                    currencyCode = "USD",
                    startEpochDay = today.minusMonths(1).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(10).toEpochDay(),
                    recurrence = Recurrence.MONTHLY
                )
            )
            val inserted = dao.getById(id)!!
            assertTrue(inserted.isActive)
            assertFalse(inserted.isCancelled)

            // Cancel
            val cancelled = inserted.copy(
                isActive = false,
                cancelledAtEpochDay = today.toEpochDay(),
                cancelReason = CancellationSavings.REASON_TOO_EXPENSIVE
            )
            dao.update(cancelled)
            val afterCancel = dao.getById(id)!!
            assertFalse(afterCancel.isActive)
            assertTrue(afterCancel.isCancelled)
            assertEquals(CancellationSavings.REASON_TOO_EXPENSIVE, afterCancel.cancelReason)

            // Delete & undo via insertWithId preserves exact row id
            dao.delete(afterCancel)
            assertNull(dao.getById(id))
            dao.insertWithId(afterCancel)
            val restored = dao.getById(id)!!
            assertEquals(id, restored.id)
            assertEquals("Cloud Plan", restored.name)
            assertEquals(CancellationSavings.REASON_TOO_EXPENSIVE, restored.cancelReason)
        } finally {
            db.close()
        }
    }

    @Test fun backupV5SettingsAndItemsRoundTrip() {
        val settings = BackupSettings(
            currencyCode = "EUR",
            defaultLeadDays = 5,
            themeMode = "dark",
            appThemeKey = "midnight",
            monthlyBudgetMinor = 5000L
        )
        val item = RenewalItem(
            name = "Gym",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 4000L,
            currencyCode = "EUR",
            startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
            recurrence = Recurrence.MONTHLY,
            isActive = false,
            cancelledAtEpochDay = LocalDate.of(2026, 7, 1).toEpochDay(),
            cancelReason = CancellationSavings.REASON_NOT_USED
        )
        val json = Backup.exportJson(listOf(item), settings)
        val result = Backup.importJsonDetailed(json)
        assertEquals(1, result.items.size)
        assertEquals(0, result.skipped)
        assertEquals(settings, result.settings)
        assertEquals(CancellationSavings.REASON_NOT_USED, result.items.single().cancelReason)
    }
}
