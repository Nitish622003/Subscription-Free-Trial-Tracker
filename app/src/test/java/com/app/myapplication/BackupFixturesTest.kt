package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks in the v1..v8 backup import contract with checked-in JSON fixtures.
 * The backup codec must keep accepting every version as the UI rework proceeds.
 */
class BackupFixturesTest {

    private val expectedNames = mapOf(
        1 to "V1 Legacy",
        2 to "V2 Sync",
        3 to "V3 Dedupe",
        4 to "V4 Settings",
        5 to "V5 Cancelled",
        6 to "V6 Accent",
        7 to "V7 Effect",
        8 to "V8 Complete"
    )

    private fun fixture(version: Int): String {
        val path = "backup-fixtures/v$version.json"
        val stream = javaClass.classLoader?.getResourceAsStream(path)
            ?: error("Missing test fixture $path")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Test
    fun everyVersionedBackupFixtureImportsCleanly() {
        for (version in 1..8) {
            val result = Backup.importJsonDetailed(fixture(version))
            assertEquals("v$version parsed version", version, result.version)
            assertEquals("v$version skipped count", 0, result.skipped)
            assertEquals("v$version item count", 1, result.items.size)
            val item = result.items.single()
            assertEquals("v$version item name", expectedNames.getValue(version), item.name)
            assertEquals("v$version category", RenewalCategory.SUBSCRIPTION, item.category)
            assertTrue("v$version cost", item.costMinor > 0L)
            assertTrue("v$version next due", item.nextRenewalEpochDay > item.startEpochDay)
            if (version < 4) {
                assertNull("v$version has no settings block", result.settings)
            } else {
                assertNotNull("v$version settings block", result.settings)
            }
        }
    }

    @Test
    fun legacyFixturesFillMissingFieldsWithSafeDefaults() {
        val v1 = Backup.importJsonDetailed(fixture(1))
        val v1Item = v1.items.single()
        assertEquals("", v1Item.clientId)
        assertEquals(0L, v1Item.updatedAtEpochMs)
        assertNull(v1Item.cancelledAtEpochDay)
        assertNull(v1Item.cancelReason)
        assertEquals(540, v1Item.reminderTimeMinutes)
        assertEquals("", v1Item.extraReminderLeadDays)
        assertEquals(listOf(2), v1Item.reminderLeads)
        assertTrue(v1.payments.isEmpty())
        assertTrue(v1.templates.isEmpty())

        val v2 = Backup.importJsonDetailed(fixture(2)).items.single()
        assertEquals("v2-client", v2.clientId)
        assertEquals(1_700_000_000_000L, v2.updatedAtEpochMs)

        val v3 = Backup.importJsonDetailed(fixture(3)).items.single()
        assertEquals(Recurrence.YEARLY, v3.recurrence)
        assertEquals(7, v3.reminderLeadDays)
        assertEquals("version 3 note", v3.notes)
        assertEquals("spotify", v3.templateKey)

        val v4 = Backup.importJsonDetailed(fixture(4))
        val v4Settings = v4.settings!!
        assertEquals("EUR", v4Settings.currencyCode)
        assertEquals(3, v4Settings.defaultLeadDays)
        assertEquals("dark", v4Settings.themeMode)
        assertEquals("ocean", v4Settings.appThemeKey)
        assertEquals(2500L, v4Settings.monthlyBudgetMinor)
        assertEquals("default", v4Settings.accentKey)
        assertEquals("glass", v4Settings.surfaceEffectKey)
        assertTrue(v4.payments.isEmpty())
        assertTrue(v4.templates.isEmpty())

        val v6Settings = Backup.importJsonDetailed(fixture(6)).settings!!
        assertEquals("violet", v6Settings.accentKey)
        assertEquals("glass", v6Settings.surfaceEffectKey)

        val v7Settings = Backup.importJsonDetailed(fixture(7)).settings!!
        assertEquals("cupertino", v7Settings.appThemeKey)
        assertEquals("amber", v7Settings.accentKey)
        assertEquals("neumorphic", v7Settings.surfaceEffectKey)
    }

    @Test
    fun v5CancellationStateSurvivesImport() {
        val item = Backup.importJsonDetailed(fixture(5)).items.single()
        assertFalse(item.isActive)
        assertTrue(item.isCancelled)
        assertEquals(20150L, item.cancelledAtEpochDay)
        assertEquals("TOO_EXPENSIVE", item.cancelReason)
    }

    @Test
    fun v8RichFieldsPaymentsAndTemplatesImport() {
        val result = Backup.importJsonDetailed(fixture(8))
        assertEquals(8, result.version)
        val item = result.items.single()
        assertEquals("v8-client", item.clientId)
        assertEquals(1_767_000_000_000L, item.updatedAtEpochMs)
        assertEquals("bring towel", item.notes)
        assertEquals(1230, item.reminderTimeMinutes)
        assertEquals("0,7", item.extraReminderLeadDays)
        assertEquals(listOf(0, 3, 7), item.reminderLeads)

        val settings = result.settings!!
        assertEquals("GBP", settings.currencyCode)
        assertEquals(3, settings.defaultLeadDays)
        assertEquals("system", settings.themeMode)
        assertEquals("ocean", settings.appThemeKey)
        assertEquals("mint", settings.accentKey)
        assertEquals("glass", settings.surfaceEffectKey)
        assertEquals(5000L, settings.monthlyBudgetMinor)

        val payment = result.payments.single()
        assertEquals("v8-client", payment.itemClientId)
        assertEquals("V8 Complete", payment.itemName)
        assertEquals(1234L, payment.amountMinor)
        assertEquals("GBP", payment.currencyCode)
        assertEquals(1_767_225_600_000L, payment.paidAtEpochMs)
        assertEquals(20170L, payment.dueEpochDay)

        val template = result.templates.single()
        assertEquals("Gym membership", template.name)
        assertEquals(Recurrence.MONTHLY, template.recurrence)
        assertEquals(2500L, template.costMinor)
        assertEquals("GBP", template.currencyCode)
        assertEquals(2, template.reminderLeadDays)
        assertEquals("bring towel", template.notes)
        assertEquals(465, template.reminderTimeMinutes)
        assertEquals(1_767_000_000_000L, template.createdAtEpochMs)
    }

    @Test
    fun unsupportedFutureVersionIsRejected() {
        val error = runCatching {
            Backup.importJsonDetailed("""{"version":9,"items":[]}""")
        }.exceptionOrNull()
        assertTrue("Expected IllegalArgumentException, got $error", error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("Unsupported backup version 9"))
    }
}
