package com.app.myapplication

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.components.AppFab
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.screens.HomeCallbacks
import com.app.myapplication.ui.screens.HomeContent
import com.app.myapplication.ui.screens.HomeQuickView
import com.app.myapplication.ui.screens.HomeUiState
import com.app.myapplication.ui.screens.buildHomeUiState
import com.app.myapplication.ui.shell.AppNavigationBar
import com.app.myapplication.ui.shell.TopTab
import com.app.myapplication.ui.theme.RenewalsTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Full-screen JVM screenshot tests for the Pass 3 [HomeContent] rendered on the
 * real phone chrome: M3 Scaffold + compact pinned TopAppBar, the shared four-tab
 * NavigationBar and the compact FAB, via Roborazzi + Robolectric native graphics.
 * Record with `./gradlew recordRoborazziDebug`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HomeScreenSnapshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    @Test
    fun homeLight() {
        captureHome(
            state = populatedState(),
            dark = false,
            filePath = "build/outputs/roborazzi/home_light.png"
        )
    }

    @Test
    fun homeDark() {
        captureHome(
            state = populatedState(),
            dark = true,
            filePath = "build/outputs/roborazzi/home_dark.png"
        )
    }

    @Test
    fun homeFontScale13() {
        captureHome(
            state = populatedState(),
            dark = false,
            filePath = "build/outputs/roborazzi/home_fontscale13.png",
            fontScale = 1.3f
        )
    }

    @Test
    fun homeEmptyCalm() {
        captureHome(
            state = buildHomeUiState(
                items = emptyList(),
                itemsLoaded = true,
                totals = emptyList(),
                budgetMinor = 0L,
                draftCount = 0,
                permissionGranted = true,
                query = "",
                quickView = HomeQuickView.ALL,
                status = HomeStatusFilter.ALL,
                category = null,
                sort = HomeSort.DATE,
                selectedCurrency = "USD",
                selectedIds = emptySet(),
                selectionMode = false,
                today = today
            ),
            dark = false,
            filePath = "build/outputs/roborazzi/home_empty.png"
        )
    }

    private fun populatedState(): HomeUiState {
        fun item(
            id: Long,
            name: String,
            category: RenewalCategory,
            costMinor: Long,
            currency: String,
            recurrence: Recurrence,
            daysFromToday: Long,
            active: Boolean = true
        ): RenewalItem = RenewalItem(
            id = id,
            name = name,
            category = category,
            costMinor = costMinor,
            currencyCode = currency,
            startEpochDay = today.minusDays(30).toEpochDay(),
            nextRenewalEpochDay = today.plusDays(daysFromToday).toEpochDay(),
            recurrence = recurrence,
            isActive = active
        )

        val items = listOf(
            item(1, "Spotify", RenewalCategory.TRIAL, 1199, "USD", Recurrence.MONTHLY, 2),
            item(2, "Vehicle warranty", RenewalCategory.WARRANTY, 25000, "USD", Recurrence.YEARLY, -2),
            item(3, "Netflix", RenewalCategory.SUBSCRIPTION, 1549, "USD", Recurrence.MONTHLY, 0),
            item(4, "iCloud", RenewalCategory.SUBSCRIPTION, 299, "EUR", Recurrence.MONTHLY, 12),
            item(5, "Gym", RenewalCategory.SUBSCRIPTION, 4500, "USD", Recurrence.MONTHLY, 3, active = false),
            item(6, "Home insurance", RenewalCategory.INSURANCE, 8999, "USD", Recurrence.YEARLY, 40)
        )
        val totals = SpendCalculator.totals(items, today)
        return buildHomeUiState(
            items = items,
            itemsLoaded = true,
            totals = totals,
            budgetMinor = 6000,
            draftCount = 2,
            permissionGranted = true,
            query = "",
            quickView = HomeQuickView.ALL,
            status = HomeStatusFilter.ALL,
            category = null,
            sort = HomeSort.DATE,
            selectedCurrency = "USD",
            selectedIds = emptySet(),
            selectionMode = false,
            today = today
        )
    }

    private fun captureHome(
        state: HomeUiState,
        dark: Boolean,
        filePath: String,
        fontScale: Float = 1f
    ) {
        val addDescription = composeRule.activity.getString(R.string.add_item_desc)
        val content: @Composable () -> Unit = {
            RenewalsTheme(themeKey = "sage", accentKey = "default", darkTheme = dark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    HomeContent(
                        state = state,
                        callbacks = HomeCallbacks(),
                        bottomBar = {
                            AppNavigationBar(current = TopTab.HOME, onSelect = {})
                        },
                        floatingActionButton = {
                            AppFab(
                                onClick = {},
                                icon = AppIcons.Plus,
                                contentDescription = addDescription,
                                compact = true
                            )
                        }
                    )
                }
            }
        }
        if (fontScale == 1f) {
            composeRule.setContent(content)
        } else {
            val density = composeRule.activity.resources.displayMetrics.density
            composeRule.setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = density, fontScale = fontScale)
                ) {
                    content()
                }
            }
        }
        val gateText = if (state.isEmpty) {
            composeRule.activity.getString(R.string.empty_home_title)
        } else {
            composeRule.activity.getString(R.string.triage_trials_count, state.trialsCount)
        }
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText(gateText).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath)
    }
}
