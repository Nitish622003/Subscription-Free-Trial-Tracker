package com.app.myapplication

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.theme.CardContentPadding
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.LocalReducedMotion
import com.app.myapplication.ui.theme.InterFamily
import com.app.myapplication.ui.theme.ManropeFamily
import com.app.myapplication.ui.theme.Motion
import com.app.myapplication.ui.theme.RenewalBaseRadius
import com.app.myapplication.ui.theme.RenewalHaptics
import com.app.myapplication.ui.theme.RenewalPassRadius
import com.app.myapplication.ui.theme.RenewalRowInnerRadius
import com.app.myapplication.ui.theme.RenewalRowRadius
import com.app.myapplication.ui.theme.RenewalShapes
import com.app.myapplication.ui.theme.RenewalSheetTopRadius
import com.app.myapplication.ui.theme.RenewalSummaryRadius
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
import sv.lib.squircleshape.CornerSmoothing
import sv.lib.squircleshape.SquircleShape

/** Step 1 Layer 1 token contracts: typography, shapes, spacing, motion and haptics. */
class LayerOneTokensTest {

    @Test
    fun typographyMapsAllFifteenMaterialRolesToInterAndManropeWithTabularMoney() {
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
            assertTrue(
                "$name font family must be Inter or Manrope",
                actual.fontFamily == InterFamily || actual.fontFamily == ManropeFamily
            )
        }
        // Display roles are Manrope; body/label roles are Inter.
        assertEquals(ManropeFamily, typography.displayXl.fontFamily)
        assertEquals(ManropeFamily, typography.headlineLarge.fontFamily)
        assertEquals(InterFamily, typography.bodyMedium.fontFamily)
        assertEquals(InterFamily, typography.labelSmall.fontFamily)

        // Money roles pin tabular figures so live amounts do not jitter.
        listOf(typography.money, typography.moneyLarge, typography.moneyHero).forEachIndexed { index, style ->
            assertEquals("money role $index tnum", "tnum", style.fontFeatureSettings)
            assertEquals("money role $index family", ManropeFamily, style.fontFamily)
        }
        assertEquals(15.sp, typography.money.fontSize)
        assertEquals(24.sp, typography.moneyLarge.fontSize)
        assertEquals(38.sp, typography.moneyHero.fontSize)
        assertEquals(FontWeight.ExtraBold, typography.moneyHero.fontWeight)
        assertEquals(14.sp, typography.bodyMedium.fontSize)
        assertEquals(44.sp, typography.displayXl.fontSize)
        assertEquals("tnum", typography.bodyLarge.withTnum().fontFeatureSettings)
        assertNotEquals("tnum", typography.bodyLarge.fontFeatureSettings)
    }

    private fun CornerSize.radiusPx(): Float = toPx(Size(400f, 400f), Density(1f))

    @Test
    fun shapesUseStitchTwentyDpCardsAndFiveDpInnerRows() {
        assertEquals(20.dp, RenewalBaseRadius)
        assertEquals(24.dp, RenewalSheetTopRadius)
        assertEquals(20.dp, RenewalPassRadius)
        assertEquals(20.dp, RenewalSummaryRadius)
        assertEquals(20.dp, RenewalRowRadius)
        assertEquals(5.dp, RenewalRowInnerRadius)

        val shapes = RenewalShapes()
        assertEquals(RenewalBaseRadius, shapes.base)
        assertEquals(RenewalSheetTopRadius, shapes.sheetTop)

        val square = shapes.shape as SquircleShape
        assertEquals(20f, square.topStart.radiusPx(), 0.01f)
        assertEquals(20f, square.topEnd.radiusPx(), 0.01f)
        assertEquals(20f, square.bottomStart.radiusPx(), 0.01f)
        assertEquals(20f, square.bottomEnd.radiusPx(), 0.01f)
        assertEquals(CornerSmoothing.Medium, square.smoothing)

        val sheet = shapes.sheetShape as SquircleShape
        assertEquals(24f, sheet.topStart.radiusPx(), 0.01f)
        assertEquals(24f, sheet.topEnd.radiusPx(), 0.01f)
        assertEquals(0f, sheet.bottomStart.radiusPx(), 0.01f)
        assertEquals(0f, sheet.bottomEnd.radiusPx(), 0.01f)
        assertEquals(RoundedCornerShape(percent = 50), shapes.pillShape)

        val pass = shapes.passShape as SquircleShape
        assertEquals(20f, pass.topStart.radiusPx(), 0.01f)
        val summary = shapes.summaryShape as SquircleShape
        assertEquals(20f, summary.topStart.radiusPx(), 0.01f)
        val rowFirst = shapes.rowFirstShape as SquircleShape
        assertEquals(20f, rowFirst.topStart.radiusPx(), 0.01f)
        assertEquals(5f, rowFirst.bottomStart.radiusPx(), 0.01f)
        val rowLast = shapes.rowLastShape as SquircleShape
        assertEquals(5f, rowLast.topStart.radiusPx(), 0.01f)
        assertEquals(20f, rowLast.bottomStart.radiusPx(), 0.01f)
        val rowMiddle = shapes.rowMiddleShape as SquircleShape
        assertEquals(5f, rowMiddle.topStart.radiusPx(), 0.01f)

        val material = shapes.toMaterialShapes()
        listOf(
            material.extraSmall, material.small, material.medium,
            material.large, material.extraLarge
        ).forEach { shape ->
            val squircle = shape as SquircleShape
            assertEquals(20f, squircle.topStart.radiusPx(), 0.01f)
            assertEquals(20f, squircle.bottomEnd.radiusPx(), 0.01f)
            assertEquals(CornerSmoothing.Medium, squircle.smoothing)
        }
    }

    @Test
    fun spacingScaleFollowsFourDpRhythmAndStitchLayoutTokens() {
        val expected = listOf(4, 8, 12, 16, 20, 24, 32, 40).map { it.dp }
        assertEquals(expected, Spacing.scale)
        assertEquals(
            expected,
            listOf(
                Spacing.xxs, Spacing.xs, Spacing.sm, Spacing.md,
                Spacing.lg, Spacing.xl, Spacing.xxl, Spacing.xxxl
            )
        )
        assertEquals(16.dp, Layout.edge)
        assertEquals(48.dp, Layout.touchTarget)
        assertEquals(52.dp, Layout.primaryControl)
        assertEquals(62.dp, Layout.dockHeight)
        assertEquals(112.dp, Layout.dockClearance)
        assertEquals(56.dp, Layout.topBarHeight)
        assertEquals(1.dp, Layout.hairline)

        assertEquals(20.dp, CardContentPadding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(20.dp, CardContentPadding.calculateRightPadding(LayoutDirection.Ltr))
        assertEquals(20.dp, CardContentPadding.calculateTopPadding())
        assertEquals(20.dp, CardContentPadding.calculateBottomPadding())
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
