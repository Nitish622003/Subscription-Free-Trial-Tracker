package com.app.myapplication

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.theme.CardContentPadding
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.LocalReducedMotion
import com.app.myapplication.ui.theme.Motion
import com.app.myapplication.ui.theme.PlusJakartaFamily
import com.app.myapplication.ui.theme.RenewalBaseRadius
import com.app.myapplication.ui.theme.RenewalHaptics
import com.app.myapplication.ui.theme.RenewalShapes
import com.app.myapplication.ui.theme.RenewalSheetTopRadius
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.modalEnter
import com.app.myapplication.ui.theme.modalExit
import com.app.myapplication.ui.theme.platformType
import com.app.myapplication.ui.theme.renewalTypography
import com.app.myapplication.ui.theme.spatialEnter
import com.app.myapplication.ui.theme.spatialExit
import com.app.myapplication.ui.theme.toMaterialTypography
import com.app.myapplication.ui.theme.withTnum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Step 1 Layer 1 token contracts: typography, shapes, spacing, motion and haptics. */
class LayerOneTokensTest {

    @Test
    fun typographyMapsAllFifteenMaterialRolesToPlusJakartaSansWithTabularMoney() {
        val typography = renewalTypography()
        val material = typography.toMaterialTypography()

        val expected = listOf(
            "displayLarge" to (material.displayLarge to typography.displayXl),
            "displayMedium" to (material.displayMedium to typography.displayLarge),
            "displaySmall" to (material.displaySmall to typography.displayMedium),
            "headlineLarge" to (material.headlineLarge to typography.headlineLarge),
            "headlineMedium" to (material.headlineMedium to typography.headlineMedium),
            "headlineSmall" to (material.headlineSmall to typography.headlineSmall),
            "titleLarge" to (material.titleLarge to typography.titleLarge),
            "titleMedium" to (material.titleMedium to typography.titleMedium),
            "titleSmall" to (material.titleSmall to typography.titleSmall),
            "bodyLarge" to (material.bodyLarge to typography.bodyLarge),
            "bodyMedium" to (material.bodyMedium to typography.bodyMedium),
            "bodySmall" to (material.bodySmall to typography.bodySmall),
            "labelLarge" to (material.labelLarge to typography.labelLarge),
            "labelMedium" to (material.labelMedium to typography.labelMedium),
            "labelSmall" to (material.labelSmall to typography.labelSmall)
        )
        assertEquals(15, expected.size)
        expected.forEach { (name, pair) ->
            val (actual, source) = pair
            assertEquals("$name source style", source, actual)
            assertEquals("$name font family", PlusJakartaFamily, actual.fontFamily)
        }

        // Money roles pin tabular figures so live amounts do not jitter.
        listOf(typography.money, typography.moneyLarge, typography.moneyHero).forEachIndexed { index, style ->
            assertEquals("money role $index tnum", "tnum", style.fontFeatureSettings)
            assertEquals("money role $index family", PlusJakartaFamily, style.fontFamily)
        }
        assertEquals(16.sp, typography.money.fontSize)
        assertEquals(24.sp, typography.moneyLarge.fontSize)
        assertEquals(38.sp, typography.moneyHero.fontSize)
        assertEquals(FontWeight.ExtraBold, typography.moneyHero.fontWeight)
        assertEquals(14.sp, typography.bodyMedium.fontSize)
        assertEquals(44.sp, typography.displayXl.fontSize)
        assertEquals("tnum", typography.bodyLarge.withTnum().fontFeatureSettings)
        assertNotEquals("tnum", typography.bodyLarge.fontFeatureSettings)
    }

    @Test
    fun shapesUseUnifiedTenDpRadiusAndTopOnlySheetCorners() {
        assertEquals(10.dp, RenewalBaseRadius)
        assertEquals(14.dp, RenewalSheetTopRadius)

        val shapes = RenewalShapes()
        assertEquals(RenewalBaseRadius, shapes.base)
        assertEquals(RenewalSheetTopRadius, shapes.sheetTop)
        val square = RoundedCornerShape(10.dp)
        val sheet = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
        assertEquals(square, shapes.shape)
        assertEquals(sheet, shapes.sheetShape)
        assertEquals(RoundedCornerShape(percent = 50), shapes.pillShape)

        val material = shapes.toMaterialShapes()
        listOf(
            material.extraSmall, material.small, material.medium,
            material.large, material.extraLarge
        ).forEach { shape -> assertEquals(square, shape) }
    }

    @Test
    fun spacingScaleFollowsFourDpRhythmAndTwentyDpEdges() {
        val expected = listOf(4, 8, 12, 16, 20, 24, 32, 40).map { it.dp }
        assertEquals(expected, Spacing.scale)
        assertEquals(
            expected,
            listOf(
                Spacing.xxs, Spacing.xs, Spacing.sm, Spacing.md,
                Spacing.lg, Spacing.xl, Spacing.xxl, Spacing.xxxl
            )
        )
        assertEquals(20.dp, Layout.edge)
        assertEquals(48.dp, Layout.touchTarget)
        assertEquals(56.dp, Layout.primaryControl)
        assertEquals(68.dp, Layout.dockHeight)
        assertEquals(118.dp, Layout.dockClearance)
        assertEquals(56.dp, Layout.topBarHeight)
        assertEquals(1.dp, Layout.hairline)

        assertEquals(20.dp, CardContentPadding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(20.dp, CardContentPadding.calculateRightPadding(LayoutDirection.Ltr))
        assertEquals(18.dp, CardContentPadding.calculateTopPadding())
        assertEquals(18.dp, CardContentPadding.calculateBottomPadding())
        assertEquals(16.dp, DenseCardPadding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(14.dp, DenseCardPadding.calculateTopPadding())
    }

    @Test
    fun motionAndSemanticHapticsAreCentralized() {
        assertEquals(Spring.DampingRatioNoBouncy, Motion.spatialSpring.dampingRatio, 0.0001f)
        assertEquals(Spring.StiffnessMediumLow, Motion.spatialSpring.stiffness, 0.01f)
        assertEquals(0.72f, Motion.bouncySpring.dampingRatio, 0.0001f)
        assertEquals(Spring.DampingRatioNoBouncy, Motion.effectsSpring.dampingRatio, 0.0001f)
        assertEquals(0.65f, Motion.pressSpring.dampingRatio, 0.0001f)
        assertEquals(0.8f, Motion.selectionSpring.dampingRatio, 0.0001f)
        assertEquals(0.7f, Motion.toggleSpring.dampingRatio, 0.0001f)
        assertEquals(0.8f, Motion.sheetSpring.dampingRatio, 0.0001f)
        assertEquals(140, Motion.quickMs)
        assertEquals(240, Motion.standardMs)
        assertEquals(420, Motion.emphasizedMs)
        assertNotEquals(Motion.enterEasing, Motion.exitEasing)
        assertNotNull(Motion.quick<Float>())
        assertNotNull(Motion.standard<Float>())
        assertNotNull(Motion.emphasized<Float>())

        listOf(true, false).forEach { reduced ->
            assertNotNull(spatialEnter(direction = 1, reduced = reduced))
            assertNotNull(spatialExit(direction = -1, reduced = reduced))
            assertNotNull(modalEnter(reduced))
            assertNotNull(modalExit(reduced))
        }

        val expectedTypes = listOf(
            HapticSemantic.Selection to HapticFeedbackType.SegmentTick,
            HapticSemantic.ScrubTick to HapticFeedbackType.SegmentFrequentTick,
            HapticSemantic.ToggleOn to HapticFeedbackType.ToggleOn,
            HapticSemantic.ToggleOff to HapticFeedbackType.ToggleOff,
            HapticSemantic.Confirm to HapticFeedbackType.Confirm,
            HapticSemantic.Destructive to HapticFeedbackType.Reject,
            HapticSemantic.LongPress to HapticFeedbackType.LongPress,
            HapticSemantic.Threshold to HapticFeedbackType.GestureThresholdActivate,
            HapticSemantic.ContextClick to HapticFeedbackType.ContextClick,
            HapticSemantic.GestureEnd to HapticFeedbackType.GestureEnd
        )
        assertEquals(HapticSemantic.entries.size, expectedTypes.size)
        expectedTypes.forEach { (semantic, platform) ->
            assertEquals(semantic.name, platform, semantic.platformType())
        }

        val recorded = mutableListOf<HapticFeedbackType>()
        val feedback = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recorded += hapticFeedbackType
            }
        }
        val enabled = RenewalHaptics(feedback, enabled = true)
        enabled.perform(HapticSemantic.Selection)
        enabled.perform(HapticSemantic.Confirm)
        enabled.toggle(checked = true)
        enabled.toggle(checked = false)
        assertEquals(
            listOf(
                HapticFeedbackType.SegmentTick,
                HapticFeedbackType.Confirm,
                HapticFeedbackType.ToggleOn,
                HapticFeedbackType.ToggleOff
            ),
            recorded
        )
        val disabled = RenewalHaptics(feedback, enabled = false)
        disabled.perform(HapticSemantic.Destructive)
        disabled.toggle(checked = true)
        assertEquals("disabled haptics must stay silent", 4, recorded.size)
    }
}
