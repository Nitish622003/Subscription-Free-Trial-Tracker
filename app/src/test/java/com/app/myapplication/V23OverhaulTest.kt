package com.app.myapplication

import com.app.myapplication.auth.AuthErrorCodes
import com.app.myapplication.data.AccentDefaults
import com.app.myapplication.data.Backup
import com.app.myapplication.data.BackupSettings
import com.app.myapplication.data.CURRENCIES
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.data.SurfaceEffectDefaults
import com.app.myapplication.data.TEMPLATES
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import com.app.myapplication.notifications.ReminderWorker
import com.app.myapplication.premium.BillingEvent
import com.app.myapplication.sync.RenewalItemRecord
import com.app.myapplication.ui.UiMessage
import com.app.myapplication.ui.UiTextKeys
import com.app.myapplication.ui.components.buildForecastBuckets
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.RenewalColorResolver
import com.app.myapplication.ui.theme.SurfaceTreatment
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.resolveRenewalColors
import com.app.myapplication.ui.theme.surfaceTreatmentFor
import com.app.myapplication.ui.uiMessageStringRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Covers the UI overhaul's pure layers: accent swap, backup v6, event mapping, notification identity. */
class V23OverhaulTest {

    private fun item(name: String = "Music", cost: Long = 1199L, next: LocalDate = LocalDate.of(2026, 8, 1)) = RenewalItem(
        name = name,
        category = RenewalCategory.SUBSCRIPTION,
        costMinor = cost,
        currencyCode = "USD",
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
        nextRenewalEpochDay = next.toEpochDay(),
        recurrence = Recurrence.MONTHLY,
        reminderLeadDays = 3
    )

    @Test fun themeKeysStayInSyncAcrossLayers() {
        val designKeys = ThemeKey.entries.map { it.key }.toSet()
        assertTrue("cupertino" in designKeys)
        assertEquals(designKeys, SettingsRepository.APP_THEME_KEYS)
        // Every persisted theme resolves; unknown keys fall back instead of crashing.
        designKeys.forEach { assertEquals(it, ThemeKey.fromKey(it).key) }
        assertEquals(ThemeKey.SAGE, ThemeKey.fromKey("not-a-theme"))
    }

    @Test fun nativeThemeSurvivesBackupRoundTrip() {
        val settings = BackupSettings(
            currencyCode = "USD",
            defaultLeadDays = 2,
            themeMode = "light",
            appThemeKey = "cupertino",
            monthlyBudgetMinor = 0L,
            accentKey = "default",
            surfaceEffectKey = "glass"
        )
        val json = Backup.exportJson(listOf(item()), settings)
        val imported = Backup.importJsonDetailed(json).settings
        assertEquals("cupertino", imported?.appThemeKey)
        assertEquals("glass", imported?.surfaceEffectKey)
    }

    @Test fun surfaceEffectKeysStayInSyncAcrossLayers() {
        val designKeys = setOf("glass", "solid", "soft", "tinted", "neumorphic", "outline")
        assertEquals(6, designKeys.size)
        assertTrue("glass" in designKeys)
        assertEquals(designKeys, SurfaceEffectDefaults.KEYS.toSet())
        assertEquals(designKeys, SettingsRepository.SURFACE_EFFECT_KEYS.toSet())
        assertEquals(designKeys, Backup.SURFACE_EFFECT_KEYS.toSet())
        designKeys.forEach { key ->
            assertEquals(
                if (key == "glass") SurfaceTreatment.GLASS_CHROME else SurfaceTreatment.STANDARD,
                surfaceTreatmentFor(key)
            )
        }
        assertEquals(SurfaceTreatment.GLASS_CHROME, surfaceTreatmentFor("not-an-effect"))
        assertEquals(SurfaceTreatment.GLASS_CHROME, surfaceTreatmentFor(null))
        assertEquals("glass", SurfaceEffectDefaults.DEFAULT)
        assertEquals("glass", SurfaceEffectDefaults.sanitize("<script>"))
        assertEquals("neumorphic", SurfaceEffectDefaults.sanitize("neumorphic"))
    }

    @Test fun accentKeysStayInSyncAcrossLayers() {
        val designKeys = AccentKey.entries.map { it.key }.toSet()
        assertEquals(11, AccentKey.entries.size)
        assertEquals(designKeys, SettingsRepository.ACCENT_KEYS)
        assertEquals(designKeys, AccentDefaults.KEYS)
        assertEquals("default", AccentDefaults.DEFAULT)
        assertEquals(AccentKey.MINT, AccentKey.fromKey("mint"))
        assertEquals(AccentKey.DEFAULT, AccentKey.fromKey("not-a-real-accent"))
        assertEquals("default", AccentDefaults.sanitize("<script>"))
        assertEquals("violet", AccentDefaults.sanitize("violet"))
    }

    @Test fun accentSwapRecolorsAccentButKeepsSurfacesOpaque() {
        ThemeKey.entries.forEach { theme ->
            val base = resolveRenewalColors(theme.key, AccentKey.DEFAULT.key, false)
            assertEquals(base, resolveRenewalColors(theme.key, AccentKey.DEFAULT.key, false))
            AccentKey.entries.forEach { accent ->
                listOf(false, true).forEach { dark ->
                    val tokens = resolveRenewalColors(theme.key, accent.key, dark)
                    // Every surface stays fully opaque (ARGB alpha byte set).
                    listOf(tokens.background, tokens.surface, tokens.primary, tokens.onPrimary, tokens.heroStart)
                        .forEach { argb -> assertEquals(0xFFL, (argb ushr 24) and 0xFFL) }
                    if (accent != AccentKey.DEFAULT && !dark) {
                        // Accent swap never changes the theme's background, only its accents.
                        assertEquals(base.background, tokens.background)
                        assertEquals(base.surface, tokens.surface)
                    }
                    assertEquals(tokens.primary.toInt(), RenewalColorResolver.primaryArgb(theme.key, accent.key, dark))
                }
            }
        }
        val primaries = AccentKey.entries.map { resolveRenewalColors("sage", it.key, false).primary }.distinct()
        assertTrue("accent swap should produce visibly different primaries", primaries.size >= 3)
    }

    @Test fun backupV7RoundTripsSettingsAccentAndEffect() {
        val settings = BackupSettings(
            currencyCode = "EUR",
            defaultLeadDays = 4,
            themeMode = "dark",
            appThemeKey = "ocean",
            monthlyBudgetMinor = 2500L,
            accentKey = "violet",
            surfaceEffectKey = "neumorphic"
        )
        val json = Backup.exportJson(listOf(item()), settings)
        assertTrue(json.contains("\"version\":" + Backup.VERSION))
        assertTrue(json.contains("\"surfaceEffectKey\":\"neumorphic\""))
        val result = Backup.importJsonDetailed(json)
        assertEquals(1, result.items.size)
        val imported = result.settings
        assertNotNull(imported)
        assertEquals("EUR", imported!!.currencyCode)
        assertEquals(4, imported.defaultLeadDays)
        assertEquals("dark", imported.themeMode)
        assertEquals("ocean", imported.appThemeKey)
        assertEquals(2500L, imported.monthlyBudgetMinor)
        assertEquals("violet", imported.accentKey)
        assertEquals("neumorphic", imported.surfaceEffectKey)
        // Invalid effect keys sanitize to the default rather than persisting raw input.
        val dirty = Backup.exportJson(
            emptyList(),
            settings.copy(surfaceEffectKey = "glitter\"; drop table")
        )
        assertEquals("glass", Backup.importJsonDetailed(dirty).settings?.surfaceEffectKey)
    }

    @Test fun olderBackupsStillImport() {
        // v5 payload: settings without accentKey or surfaceEffectKey.
        val v5 = "{\"version\":5,\"settings\":{\"currencyCode\":\"INR\",\"defaultLeadDays\":2,\"themeMode\":\"light\",\"appThemeKey\":\"clay\",\"monthlyBudgetMinor\":100},\"items\":[{\"name\":\"Old\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":1,\"nextRenewalEpochDay\":2,\"recurrence\":\"ONE_TIME\",\"reminderLeadDays\":2,\"isActive\":true}]}"
        val fromV5 = Backup.importJsonDetailed(v5)
        assertEquals("default", fromV5.settings?.accentKey)
        assertEquals("glass", fromV5.settings?.surfaceEffectKey)
        assertEquals("INR", fromV5.settings?.currencyCode)
        // v1 payload: no settings block at all.
        val v1 = "{\"version\":1,\"items\":[{\"name\":\"Legacy\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":1,\"nextRenewalEpochDay\":2,\"recurrence\":\"ONE_TIME\",\"reminderLeadDays\":2,\"isActive\":true}]}"
        val fromV1 = Backup.importJsonDetailed(v1)
        assertEquals(1, fromV1.items.size)
        assertNull(fromV1.settings)
        // Hostile accent/effect values are sanitized rather than persisted.
        val hostile = "{\"version\":7,\"settings\":{\"accentKey\":\"evil\\\" injected\",\"surfaceEffectKey\":\"evil\\\" injected\"},\"items\":[]}"
        assertEquals("default", Backup.importJsonDetailed(hostile).settings?.accentKey)
        assertEquals("glass", Backup.importJsonDetailed(hostile).settings?.surfaceEffectKey)
    }

    @Test fun everyUiMessageMapsToAStringResource() {
        val messages = listOf(
            UiMessage.Added("Spotify"),
            UiMessage.Saved,
            UiMessage.FreeLimit,
            UiMessage.Duplicated("Netflix"),
            UiMessage.ImportComplete(3, 0),
            UiMessage.ImportComplete(3, 2),
            UiMessage.ImportFailed,
            UiMessage.ExcelExported,
            UiMessage.ExportFailed
        )
        messages.forEach { assertNotEquals(0, uiMessageStringRes(it)) }
        assertEquals(R.string.msg_import_complete_skipped, uiMessageStringRes(UiMessage.ImportComplete(3, 2)))
        assertEquals(R.string.msg_import_complete, uiMessageStringRes(UiMessage.ImportComplete(3, 0)))
    }

    @Test fun authFailuresNeverLeakRawEnglish() {
        assertNull(UiTextKeys.authFailureRes(null))
        assertEquals(R.string.auth_err_credentials, UiTextKeys.authFailureRes(AuthErrorCodes.CREDENTIALS))
        assertEquals(R.string.auth_err_exists, UiTextKeys.authFailureRes(AuthErrorCodes.EXISTS))
        assertEquals(R.string.auth_err_google_interrupted, UiTextKeys.authFailureRes(AuthErrorCodes.GOOGLE_INTERRUPTED))
        assertEquals(R.string.auth_err_biometric, UiTextKeys.authFailureRes(AuthErrorCodes.BIOMETRIC_FAILED))
        assertEquals(R.string.auth_err_generic, UiTextKeys.authFailureRes("some unexpected repository text"))
        // Raw English is never pattern-matched into a specific auth error.
        assertEquals(R.string.auth_err_generic, UiTextKeys.authFailureRes("Email or password is incorrect"))
        // Validation keys are routed through ValidationMessages instead.
        assertNull(UiTextKeys.authFailureRes(Validation.KEY_NAME_REQUIRED))
    }

    @Test fun everyBillingEventMapsToAStringResource() {
        val events = listOf(
            BillingEvent.PurchaseActivated,
            BillingEvent.PurchaseCancelled,
            BillingEvent.PurchaseFailed(3),
            BillingEvent.RestoreSuccess,
            BillingEvent.RestoreNone,
            BillingEvent.RestoreFailed,
            BillingEvent.NotReady,
            BillingEvent.PlanUnavailable,
            BillingEvent.LaunchFailed(5),
            BillingEvent.Disconnected
        )
        assertEquals(10, events.size)
        events.forEach { assertNotEquals(0, UiTextKeys.billingEventRes(it)) }
    }

    @Test fun notificationIdentityIsUniquePerItem() {
        assertEquals("renewal_reminder_42", ReminderWorker.tag(42L))
        assertNotEquals(ReminderWorker.tag(1L), ReminderWorker.tag(2L))
        // No Long->Int truncation collisions: ids differing only above 32 bits stay distinct.
        assertNotEquals(ReminderWorker.tag(1L), ReminderWorker.tag(1L + (1L shl 32)))
        val codes = (1L..200L).map { ReminderWorker.requestCode(it, 0) }
        assertEquals(200, codes.distinct().size)
        assertNotEquals(ReminderWorker.requestCode(7L, 0), ReminderWorker.requestCode(7L, 1))
    }

    @Test fun forecastBucketsCoverTheWindowExactly() {
        val today = LocalDate.of(2026, 7, 27)
        val music = item(cost = 1199L, next = today.plusDays(10))
        val buckets = buildForecastBuckets(listOf(music), "USD", days = 30, today = today)
        assertTrue(buckets.isNotEmpty())
        assertEquals(today, buckets.first().start)
        assertEquals(today.plusDays(30), buckets.last().end)
        assertEquals(1199L, buckets.sumOf { it.amountMinor })
        assertTrue(buckets.all { !it.end.isBefore(it.start) })
        // Buckets tile the window without gaps or overlaps.
        buckets.zipWithNext().forEach { (a, b) -> assertEquals(a.end.plusDays(1), b.start) }
        assertEquals(0L, buildForecastBuckets(listOf(music), "EUR", days = 30, today = today).sumOf { it.amountMinor })
        assertEquals(0L, buildForecastBuckets(emptyList(), "USD", days = 30, today = today).sumOf { it.amountMinor })
    }

    @Test fun syncRecordsKeepCancellationState() {
        val cancelled = item().copy(
            isActive = false,
            cancelledAtEpochDay = 20_000L,
            cancelReason = "too_expensive"
        )
        val record = RenewalItemRecord.from(cancelled)
        assertTrue(record.isCancelled)
        assertEquals(20_000L, record.cancelledAtEpochDay)
        assertEquals("too_expensive", record.cancelReason)
        val back = record.toItem(id = 3L)
        assertEquals(3L, back.id)
        assertTrue(back.isCancelled)
        assertEquals(false, back.isActive)
        assertEquals("too_expensive", back.cancelReason)
    }

    @Test fun templatesAndCurrenciesAreConsistent() {
        assertEquals(TEMPLATES.size, TEMPLATES.map { it.key }.distinct().size)
        assertTrue(TEMPLATES.isNotEmpty())
        TEMPLATES.forEach { template ->
            assertNull(Validation.validateName(template.name))
            template.typicalCostMinor?.let { assertTrue(it in 0L..Validation.MAX_COST_MINOR) }
        }
        assertEquals(CURRENCIES.size, CURRENCIES.distinct().size)
        assertTrue("USD" in CURRENCIES)
        CURRENCIES.forEach { assertNull(Validation.validateCurrencyCode(it)) }
    }

    @Test fun homeQueryFiltersAndGroups() {
        val today = LocalDate.of(2026, 7, 27)
        val list = listOf(
            item("Music").copy(nextRenewalEpochDay = today.plusDays(2).toEpochDay()),
            item("Cloud").copy(nextRenewalEpochDay = today.plusDays(20).toEpochDay()),
            item("Old", cost = 500L).copy(isActive = false, nextRenewalEpochDay = today.minusDays(3).toEpochDay())
        )
        val filtered = HomeAgenda.apply(list, HomeQuery(text = "mu", status = HomeStatusFilter.ACTIVE))
        assertEquals(listOf("Music"), filtered.map { it.name })
        val byName = HomeAgenda.apply(list, HomeQuery(sort = HomeSort.NAME))
        assertEquals(listOf("Cloud", "Music", "Old"), byName.map { it.name })
        val groups = HomeAgenda.group(list, today)
        assertTrue(groups.isNotEmpty())
        assertTrue(groups.any { it.section.title.isNotBlank() })
        assertEquals(list.size, groups.sumOf { it.items.size })
    }
}
