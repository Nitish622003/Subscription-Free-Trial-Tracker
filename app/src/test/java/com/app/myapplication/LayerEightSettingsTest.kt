package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.ui.shell.PaneBehavior
import com.app.myapplication.ui.shell.SettingsAccountRoute
import com.app.myapplication.ui.shell.SettingsAppearanceRoute
import com.app.myapplication.ui.shell.SettingsBackupRoute
import com.app.myapplication.ui.shell.SettingsDefaultsRoute
import com.app.myapplication.ui.shell.SettingsNotificationsRoute
import com.app.myapplication.ui.shell.SettingsPremiumRoute
import com.app.myapplication.ui.shell.SettingsRoute
import com.app.myapplication.ui.shell.SettingsSecurityRoute
import com.app.myapplication.ui.shell.destinationSpec
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.SurfaceTreatment
import com.app.myapplication.ui.theme.ThemeKey
import com.app.myapplication.ui.theme.surfaceTreatmentFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Step 8 (Settings + Backup flow) contracts: Settings is a hub plus seven real typed
 * destinations, uses only Layer 1 tokens and stock Material 3 components, keeps every
 * account/premium/security/defaults/notifications/backup flow and callback, renders
 * live appearance previews for 9 themes, 11 accents and the collapsed Standard/Glass
 * treatments, gates opt-in dynamic colour on API 31+, and keeps backup/preferences
 * compatibility unchanged across all four locales.
 */
class LayerEightSettingsTest {

    private val settings = "app/src/main/java/com/app/myapplication/ui/screens/SettingsScreen.kt"
    private val repository = "app/src/main/java/com/app/myapplication/data/SettingsRepository.kt"
    private val routes = "app/src/main/java/com/app/myapplication/ui/shell/Routes.kt"
    private val shell = "app/src/main/java/com/app/myapplication/ui/shell/RenewalShell.kt"
    private val main = "app/src/main/java/com/app/myapplication/MainActivity.kt"
    private val backup = "app/src/main/java/com/app/myapplication/data/Backup.kt"
    private val locales = listOf("values", "values-es", "values-hi", "values-pt-rBR")

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(path: String): String = File(repositoryRoot(), path).readText()

    @Test
    fun settingsUsesLayerOneTokensAndComponentsOnly() {
        val text = source(settings)
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme",
            "ui.design.charts"
        ).forEach { legacy ->
            assertFalse("Settings still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        assertTrue("Settings must consume ui.theme", text.contains("import com.app.myapplication.ui.theme."))
        assertTrue("Settings must consume ui.components", text.contains("import com.app.myapplication.ui.components."))

        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Settings", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in Settings", Regex("Color\\(0x").containsMatchIn(text))
        listOf(
            "\" \u00B7 \"",
            "\" \\u00B7 \"",
            "\"USD\"",
            "TextOverflow.Ellipsis",
            "String.format(",
            " + \"%\"",
            "joinToString("
        ).forEach { forbidden ->
            assertFalse("Settings still contains $forbidden", text.contains(forbidden))
        }

        listOf(
            "AppCard(",
            "ListRow(",
            "SwitchRow(",
            "AppFilterChip(",
            "AppSegmentedControl(",
            "AppDialog(",
            "AppTopBar(",
            "AppTextField(",
            "SearchField(",
            "AppButton(",
            "IconTile(",
            "InfoBanner(",
            "RenewalTheme.",
            "MaterialTheme.",
            "Spacing.",
            "Layout.",
            "collectAsStateWithLifecycle",
            "MoneyUtils.defaultCurrencyCode()"
        ).forEach { required ->
            assertTrue("Settings is missing $required", text.contains(required))
        }
    }

    @Test
    fun settingsHasNoLegacyControlsOrAdHocMotion() {
        val text = source(settings)
        listOf(
            "AppTheme.",
            "AppThemeFamily",
            "SYSTEM_GLASS",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "HeroSurface(",
            "AppChip(",
            "AppSearchField(",
            "AppListRow(",
            "RenewalListCard(",
            "Ios",
            "ui.window.Dialog",
            "LocalHapticFeedback",
            "HapticFeedbackType",
            "animateFloatAsState",
            "graphicsLayer",
            "collectAsState()",
            "BackHandler",
            "SettingsPage",
            "rememberSaveable(pageName",
            "key(page",
            "Brush.",
            "linearGradient",
            "Color.White",
            "Color.Black"
        ).forEach { forbidden ->
            assertFalse("Settings still contains $forbidden", text.contains(forbidden))
        }
        assertFalse("ad-hoc spring in Settings", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween in Settings", Regex("tween\\(").containsMatchIn(text))
    }

    @Test
    fun settingsRegistersHubAndSevenTypedDestinations() {
        val routeText = source(routes)
        val shellText = source(shell)
        val settingsText = source(settings)

        val expected = listOf(
            "SettingsAccountRoute" to "SettingsAccountScreen",
            "SettingsPremiumRoute" to "SettingsPremiumScreen",
            "SettingsSecurityRoute" to "SettingsSecurityScreen",
            "SettingsAppearanceRoute" to "SettingsAppearanceScreen",
            "SettingsDefaultsRoute" to "SettingsDefaultsScreen",
            "SettingsNotificationsRoute" to "SettingsNotificationsScreen",
            "SettingsBackupRoute" to "SettingsBackupScreen"
        )
        assertTrue("SettingsRoute registration missing", shellText.contains("composable<SettingsRoute>"))
        expected.forEach { (route, screen) ->
            assertTrue("$route missing from Routes.kt", routeText.contains("@Serializable data object $route"))
            assertTrue("$route not registered in shell", shellText.contains("composable<$route>"))
            assertTrue("$route missing from resolveRoute", shellText.contains("destination.hasRoute<$route>() -> $route"))
            assertTrue("$screen composable missing", settingsText.contains("fun $screen("))
        }

        val hubStart = settingsText.indexOf("fun SettingsScreen(")
        val hubEnd = settingsText.indexOf("fun SettingsAccountScreen(", hubStart)
        assertTrue("Settings hub missing", hubStart >= 0 && hubEnd > hubStart)
        val hub = settingsText.substring(hubStart, hubEnd)
        listOf(
            "vm: AppViewModel",
            "onSignIn: () -> Unit",
            "onOpenDrafts: () -> Unit",
            "onOpenPaywall: () -> Unit",
            "onOpenBilling: () -> Unit",
            "onOpenAccount: () -> Unit = {}",
            "onOpenPremium: () -> Unit = {}",
            "onOpenSecurity: () -> Unit = {}",
            "onOpenAppearance: () -> Unit = {}",
            "onOpenDefaults: () -> Unit = {}",
            "onOpenNotifications: () -> Unit = {}",
            "onOpenBackup: () -> Unit = {}",
            "onClick = onOpenAccount",
            "onClick = onOpenPremium",
            "onClick = onOpenSecurity",
            "onClick = onOpenAppearance",
            "onClick = onOpenDefaults",
            "onClick = onOpenNotifications",
            "onClick = onOpenBackup"
        ).forEach { required ->
            assertTrue("Settings hub signature/wiring lost $required", hub.contains(required))
        }

        assertFalse(
            "Settings must not carry legacy haze plumbing",
            settingsText.contains("hazeState")
        )

        val shellSettings = shellText.substring(
            shellText.indexOf("composable<SettingsRoute>"),
            shellText.indexOf("composable<DetailRoute>")
        )
        expected.forEach { (route, _) ->
            assertTrue("shell missing navigate($route)", shellSettings.contains("nav.navigate($route)"))
        }
        assertTrue("subpages must pop the back stack", shellSettings.contains("nav.popBackStack()"))
        assertFalse("shell must not carry legacy haze plumbing", shellText.contains("hazeState"))
    }

    @Test
    fun settingsDestinationsUseFullScreenChromeWithoutDockOrAdd() {
        val hubSpec = SettingsRoute.destinationSpec()
        assertTrue(hubSpec.topLevel)
        assertFalse(hubSpec.hidesDock)
        assertFalse(hubSpec.showsAddAction)
        assertEquals(PaneBehavior.FULL_SCREEN, hubSpec.paneBehavior)

        // Mock chrome: Settings sub-screens keep the bottom dock visible with the
        // Settings tab active, so they behave like top-level chrome without a FAB.
        listOf(
            SettingsAccountRoute,
            SettingsPremiumRoute,
            SettingsSecurityRoute,
            SettingsAppearanceRoute,
            SettingsDefaultsRoute,
            SettingsNotificationsRoute,
            SettingsBackupRoute
        ).forEach { route ->
            val spec = route.destinationSpec()
            val label = route.javaClass.simpleName
            assertTrue("$label must keep the dock", !spec.hidesDock)
            assertFalse("$label must hide the FAB", spec.showsAddAction)
            assertEquals(PaneBehavior.FULL_SCREEN, spec.paneBehavior)
        }
    }

    @Test
    fun settingsPreservesAccountPremiumSecurityDefaultsNotificationsAndBackupFlows() {
        val text = source(settings)
        listOf(
            "vm.isStubAuth",
            "vm.signOut()",
            "onOpenBilling()",
            "onOpenPaywall()",
            "PinHasher.isValidPinFormat(pin)",
            "vm.setAppLockWithPin(true, pin)",
            "vm.setAppLockWithPin(false, null)",
            "it.isDigit() }.take(8)",
            "biometricAvailability(context)",
            "vm.settings.setCurrency(code)",
            "vm.settings.setDefaultLeadDays(days)",
            "MoneyUtils.parseToMinor(budgetDraft)",
            "SettingsRepository.MAX_MONTHLY_BUDGET_MINOR",
            "vm.settings.setMonthlyBudgetMinor(parsed)",
            "vm.settings.setMonthlyBudgetMinor(0L)",
            "Manifest.permission.POST_NOTIFICATIONS",
            "NotificationAccess.isEnabled(context)",
            "ACTION_APPLICATION_DETAILS_SETTINGS",
            "ACTION_NOTIFICATION_LISTENER_SETTINGS",
            "vm.setScheduledBackup(it)",
            "listOf(1, 3, 7, 14, 30)",
            "vm.setBackupIntervalDays(days)",
            "vm.backupNowLocal",
            "LocalBackupStore.list(context)",
            "LocalBackupStore.readText(latest.file)",
            "vm.exportJson()",
            "vm.exportCsv()",
            "vm.exportExcel()",
            "vm.buildImportPreview(text)",
            "vm.applyImport(preview, replace)",
            "vm.deleteTemplate(template.id)",
            "rememberPaymentTimestampFormatter()",
            "CURRENCIES",
            "R.string.meta_pair"
        ).forEach { required ->
            assertTrue("Settings lost flow $required", text.contains(required))
        }
    }

    @Test
    fun appearanceUsesLayerOneThemesAccentsAndCollapsedTreatments() {
        val text = source(settings)
        listOf(
            "ThemeKey.entries",
            "AccentKey.entries",
            "resolveRenewalColors(theme, accent, false)",
            "resolveRenewalColors(theme, accent, true)",
            "surfaceTreatmentFor(effectKey)",
            "SurfaceTreatment.STANDARD",
            "SurfaceTreatment.GLASS_CHROME",
            "colors.glassTint",
            "colors.glassBorder",
            "colors.glassHighlight",
            "colors.glassAlpha",
            "glassHighlight",
            "colors.background",
            "colors.primaryContainer",
            "colors.outlineVariant",
            "colors.surfaceContainerHigh",
            "listOf(\"glass\", \"solid\", \"soft\", \"tinted\", \"neumorphic\", \"outline\")",
            "SettingsRepository.THEME_SYSTEM",
            "SettingsRepository.THEME_LIGHT",
            "SettingsRepository.THEME_DARK",
            "Build.VERSION_CODES.S",
            "dynamic_color_title",
            "dynamic_color_hint",
            "dynamic_color_unavailable",
            "vm.settings.setDynamicColorEnabled(enabled)",
            "surface_treatment_label",
            "surface_treatment_body",
            "surface_treatment_standard",
            "surface_treatment_glass",
            "surface_treatment_standard_hint",
            "surface_treatment_glass_hint",
            "EFFECT_STANDARD_KEY",
            "EFFECT_GLASS_KEY"
        ).forEach { required ->
            assertTrue("Appearance is missing $required", text.contains(required))
        }

        ThemeKey.entries.forEach { theme ->
            val suffix = theme.key
            assertTrue("Theme name mapping missing $suffix", text.contains("R.string.app_theme_$suffix"))
            assertTrue("Theme hint mapping missing $suffix", text.contains("R.string.app_theme_${suffix}_hint"))
        }
        AccentKey.entries.forEach { accent ->
            assertTrue("Accent mapping missing ${accent.key}", text.contains("R.string.accent_${accent.key}"))
        }
        assertEquals(9, ThemeKey.entries.size)
        assertEquals(11, AccentKey.entries.size)

        assertEquals(setOf(SurfaceTreatment.STANDARD, SurfaceTreatment.GLASS_CHROME), SurfaceTreatment.entries.toSet())
        listOf("glass", "solid", "soft", "tinted", "neumorphic", "outline").forEach { key ->
            val expected = if (key == "glass") SurfaceTreatment.GLASS_CHROME else SurfaceTreatment.STANDARD
            assertEquals("$key must collapse to $expected", expected, surfaceTreatmentFor(key))
        }
        listOf(null, "", "unknown", "GLASS").forEach { legacy ->
            assertEquals("unknown effect must fall back to glass chrome", SurfaceTreatment.GLASS_CHROME, surfaceTreatmentFor(legacy))
        }
    }

    @Test
    fun dynamicColorPreferenceKeepsExistingKeysAndBackupShape() {
        val repoText = source(repository)
        assertTrue("dynamic colour preference key missing", repoText.contains("booleanPreferencesKey(\"dynamic_color_enabled\")"))
        assertTrue("dynamicColorEnabled flow missing", repoText.contains("val dynamicColorEnabled: Flow<Boolean> = store.data.map { it[KEY_DYNAMIC_COLOR] ?: false }"))
        assertTrue("setDynamicColorEnabled missing", repoText.contains("suspend fun setDynamicColorEnabled(enabled: Boolean)"))

        val applyBackupStart = repoText.indexOf("suspend fun applyBackupSettings(")
        val applyBackupEnd = repoText.indexOf("suspend fun currentBackupSettings(", applyBackupStart)
        assertTrue("applyBackupSettings missing", applyBackupStart >= 0 && applyBackupEnd > applyBackupStart)
        val applyBackupBlock = repoText.substring(applyBackupStart, applyBackupEnd)
        assertFalse("Backup settings must not write dynamic color", applyBackupBlock.contains("DYNAMIC", ignoreCase = true))
        listOf(
            "\"currency_code\"",
            "\"default_lead_days\"",
            "\"theme_mode\"",
            "\"app_theme_key\"",
            "\"accent_key\"",
            "\"ui_effect\"",
            "\"monthly_budget_minor\"",
            "\"scheduled_backup_enabled\"",
            "\"scheduled_backup_interval_days\"",
            "\"scheduled_backup_last_ms\""
        ).forEach { key ->
            assertTrue("SettingsRepository lost persisted key $key", repoText.contains(key))
        }

        val backupText = source(backup)
        assertEquals(8, Backup.VERSION)
        assertTrue("Backup version 8 marker missing", backupText.contains("const val VERSION = 8"))
        assertFalse("Backup shape must not include dynamic colour", backupText.contains("dynamicColor", ignoreCase = true))

        val mainText = source(main)
        assertTrue("MainActivity must collect dynamicColorEnabled", mainText.contains("vm.settings.dynamicColorEnabled.collectAsStateWithLifecycle(initialValue = false)"))
        assertTrue("MainActivity must pass dynamicColorEnabled to theme", mainText.contains("dynamicColorEnabled = dynamicColorEnabled"))
        assertFalse("MainActivity must not use collectAsState()", mainText.contains("collectAsState("))
        assertTrue("MainActivity must collect lifecycle-aware", mainText.contains("collectAsStateWithLifecycle"))
        assertTrue("MainActivity must use the Layer 1 theme host", mainText.contains("RenewalsTheme("))
    }

    @Test
    fun settingsStepEightStringsExistInEveryLocale() {
        val root = repositoryRoot()
        val requiredStrings = listOf(
            "dynamic_color_title",
            "dynamic_color_hint",
            "dynamic_color_unavailable",
            "surface_treatment_label",
            "surface_treatment_body",
            "surface_treatment_standard",
            "surface_treatment_glass",
            "surface_treatment_standard_hint",
            "surface_treatment_glass_hint",
            "theme_palette_label",
            "theme_palette_body",
            "theme_system",
            "theme_light",
            "theme_dark",
            "meta_pair"
        )
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            requiredStrings.forEach { name ->
                val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
                    .find(xml)
                assertTrue("$locale is missing $name", match != null)
                assertTrue("$locale has blank $name", match!!.groupValues[1].isNotBlank())
            }
        }
    }

    @Test
    fun settingsAvoidsClippingAtLargeFontScale() {
        val text = source(settings)
        assertFalse("Settings must not use aspect ratio tiles", text.contains("aspectRatio("))
        assertFalse(
            "Settings must not use fixed numeric heights",
            Regex("\\.height\\([0-9]").containsMatchIn(text)
        )
        assertTrue(
            "All bulky dialogs must scroll within a bounded max height",
            Regex("heightIn\\(max = 360\\.dp\\)").findAll(text).count() >= 3
        )
        assertTrue(
            "Dialog content must scroll at large font scale",
            Regex("verticalScroll\\(rememberScrollState\\(\\)\\)").findAll(text).count() >= 3
        )
        assertTrue("Accent swatches must keep 48dp targets", text.contains("size(Layout.touchTarget)"))
        assertTrue("Surface preview must keep 48dp preview minimum", text.contains("heightIn(min = Layout.touchTarget)"))
        assertTrue("Custom templates must allow wrapped titles", text.contains("titleMaxLines = Int.MAX_VALUE"))
        assertTrue("Custom templates must allow wrapped meta", text.contains("subtitleMaxLines = Int.MAX_VALUE"))
    }
}
