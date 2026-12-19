package com.app.myapplication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.EmptyState
import com.app.myapplication.ui.RenewalCard
import com.app.myapplication.ui.theme.AppThemeId
import com.app.myapplication.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Robolectric + Roborazzi Compose screenshot tests.
 *
 * Record goldens:  `./gradlew :app:testDebugUnitTest --tests "*.V24ComposeScreenshotTest" -Droborazzi.test.record=true`
 * Verify goldens:  `./gradlew :app:testDebugUnitTest --tests "*.V24ComposeScreenshotTest" -Droborazzi.test.verify=true`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class V24ComposeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleItem(
        id: Long,
        name: String,
        category: RenewalCategory,
        recurrence: Recurrence,
        costMinor: Long,
        daysFromNow: Long,
        active: Boolean = true,
        cancelled: Boolean = false
    ) = RenewalItem(
        id = id,
        name = name,
        category = category,
        costMinor = costMinor,
        currencyCode = "USD",
        startEpochDay = LocalDate.of(2026, 5, 1).toEpochDay(),
        nextRenewalEpochDay = LocalDate.now().plusDays(daysFromNow).toEpochDay(),
        recurrence = recurrence,
        isActive = active,
        cancelledAtEpochDay = if (cancelled) LocalDate.now().minusDays(2).toEpochDay() else null,
        cancelReason = if (cancelled) CancellationSavings.REASON_TOO_EXPENSIVE else null
    )

    @Test fun renewalCardsSageLight() {
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false, appTheme = AppThemeId.SAGE) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RenewalCard(sampleItem(1, "Music Stream", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 1199, 2), onClick = {}, onMarkPaid = {})
                    RenewalCard(sampleItem(2, "Design Trial", RenewalCategory.TRIAL, Recurrence.ONE_TIME, 0, 5), onClick = {}, onMarkPaid = {})
                    RenewalCard(sampleItem(3, "Cloud Storage", RenewalCategory.SUBSCRIPTION, Recurrence.YEARLY, 9900, 24), onClick = {}, onMarkPaid = {})
                    RenewalCard(sampleItem(4, "Old Cable", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 4900, 12, active = false, cancelled = true), onClick = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/renewal_cards_sage_light.png")
    }

    @Test fun renewalCardsMidnightDark() {
        composeRule.setContent {
            MyApplicationTheme(darkTheme = true, appTheme = AppThemeId.MIDNIGHT) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RenewalCard(sampleItem(1, "Music Stream", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 1199, 1), onClick = {}, onMarkPaid = {})
                    RenewalCard(sampleItem(2, "Home Insurance", RenewalCategory.INSURANCE, Recurrence.YEARLY, 30000, 30), onClick = {}, onMarkPaid = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/renewal_cards_midnight_dark.png")
    }

    @Test fun emptyStateSageLight() {
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false, appTheme = AppThemeId.SAGE) {
                EmptyState(
                    title = "No renewals yet",
                    body = "Add a trial or subscription to get reminded before you get charged.",
                    actionLabel = "Add your first renewal",
                    onAction = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/empty_state_sage_light.png")
    }
}
