package com.app.myapplication

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.screens.AddEditScreen
import com.app.myapplication.ui.screens.CalendarScreen
import com.app.myapplication.ui.screens.DetailScreen
import com.app.myapplication.ui.screens.InsightsScreen
import com.app.myapplication.ui.screens.SettingsScreen
import com.app.myapplication.ui.screens.SignInScreen
import com.app.myapplication.ui.shell.AppNavigationBar
import com.app.myapplication.ui.shell.TopTab
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.RenewalsTheme
import com.app.myapplication.ui.theme.ThemeKey
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class FlagshipScreensSnapshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun prepareSeededViewModel(): AppViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        runBlocking(Dispatchers.IO) {
            vm.repo.seedShowcaseDataIfEmpty()
            vm.settings.setDisplayName("Nitish Rao")
            vm.settings.setCurrency("USD")
            vm.settings.setMonthlyBudgetMinor(6000L)
            vm.settings.setDefaultLeadDays(2)
            vm.settings.setSignedInEmail("nitish.rao@gmail.com")
            vm.settings.setMemberSinceEpochDay(LocalDate.of(2025, 10, 1).toEpochDay())
            vm.settings.setShowcaseSeeded(true)
            withTimeout(15_000L) {
                vm.repo.items.first { it.isNotEmpty() }
            }
        }
        return vm
    }

    private fun renderScreen(
        filePath: String,
        waitForItems: AppViewModel? = null,
        fontScale: Float = 1f,
        dark: Boolean = false,
        content: @Composable () -> Unit
    ) {
        composeRule.setContent {
            if (waitForItems != null) {
                waitForItems.items.collectAsState()
            }
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = fontScale)
            ) {
                RenewalsTheme(
                    themeKey = ThemeKey.SAGE.key,
                    accentKey = AccentKey.DEFAULT.key,
                    darkTheme = dark
                ) {
                    content()
                }
            }
        }
        if (waitForItems != null) {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                waitForItems.items.value.isNotEmpty()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath)
    }

    @Test
    fun insightsLight() {
        val vm = prepareSeededViewModel()
        renderScreen("build/outputs/roborazzi/insights_light.png", waitForItems = vm) {
            Scaffold(
                containerColor = Stitch.canvas,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { AppNavigationBar(current = TopTab.INSIGHTS, onSelect = {}) }
            ) { inner ->
                Box(Modifier.fillMaxSize().padding(inner)) {
                    InsightsScreen(vm = vm, onOpenItem = {})
                }
            }
        }
    }

    @Test
    fun calendarLight() {
        val vm = prepareSeededViewModel()
        renderScreen("build/outputs/roborazzi/calendar_light.png", waitForItems = vm) {
            Scaffold(
                containerColor = Stitch.canvas,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { AppNavigationBar(current = TopTab.CALENDAR, onSelect = {}) }
            ) { inner ->
                Box(Modifier.fillMaxSize().padding(inner)) {
                    CalendarScreen(vm = vm, onOpenItem = {}, onOpenInsights = {}, onAdd = {})
                }
            }
        }
    }

    @Test
    fun detailLight() {
        val vm = prepareSeededViewModel()
        renderScreen("build/outputs/roborazzi/detail_light.png", waitForItems = vm) {
            val items by vm.items.collectAsState()
            val id = items.firstOrNull { it.isActive }?.id ?: 1L
            DetailScreen(
                vm = vm,
                itemId = id,
                onBack = {},
                onEdit = {},
                onOpenDuplicate = {},
                onOpenCancelled = {}
            )
        }
    }

    @Test
    fun addLight() {
        val vm = prepareSeededViewModel()
        renderScreen("build/outputs/roborazzi/add_light.png", waitForItems = vm) {
            AddEditScreen(vm = vm, existing = null, onDone = {}, onBack = {}, onOpenDrafts = {})
        }
    }

    @Test
    fun settingsLight() {
        val vm = prepareSeededViewModel()
        renderScreen("build/outputs/roborazzi/settings_light.png", waitForItems = vm) {
            Scaffold(
                containerColor = Stitch.canvas,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { AppNavigationBar(current = TopTab.SETTINGS, onSelect = {}) }
            ) { inner ->
                Box(Modifier.fillMaxSize().padding(inner)) {
                    SettingsScreen(
                        vm = vm,
                        onSignIn = {},
                        onOpenDrafts = {},
                        onOpenPaywall = {},
                        onOpenBilling = {}
                    )
                }
            }
        }
    }

    @Test
    fun signInLight() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        renderScreen("build/outputs/roborazzi/sign_in_light.png") {
            SignInScreen(vm = vm, onSignUp = {}, onForgot = {}, onDone = {})
        }
    }
}
