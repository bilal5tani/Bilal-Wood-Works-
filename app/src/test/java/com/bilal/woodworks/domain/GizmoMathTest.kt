package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.GizmoAxisSigns
import com.bilal.woodworks.domain.calc.GizmoMath
import com.bilal.woodworks.domain.calc.GizmoScreenPt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GizmoMathTest {

    @Test
    fun computeDynamicSigns_flipsToCameraFacingOctant() {
        // Camera looking from (-2, -1, -3) toward origin (0, 0, 0) -> all 3 axes should flip to -1!
        val signs = GizmoMath.computeDynamicSigns(
            originX = 0f, originY = 0f, originZ = 0f,
            eyeX = -2f, eyeY = -1f, eyeZ = -3f,
            posXTip = GizmoScreenPt(600f, 500f),
            negXTip = GizmoScreenPt(400f, 500f),
            posYTip = GizmoScreenPt(500f, 400f),
            negYTip = GizmoScreenPt(500f, 600f),
            posZTip = GizmoScreenPt(450f, 450f),
            negZTip = GizmoScreenPt(550f, 550f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prev = GizmoAxisSigns(1f, 1f, 1f)
        )
        assertEquals(-1f, signs.x, 0.001f)
        assertEquals(-1f, signs.y, 0.001f)
        assertEquals(-1f, signs.z, 0.001f)
    }

    @Test
    fun computeDynamicSigns_flipsAxisWhenTipClipsOffScreen() {
        // Camera is on +X side so +X is preferred, BUT +X tip projects outside right screen edge (1040 > 960).
        // -X tip is safely inside at 760 -> must flip X to -1!
        val signs = GizmoMath.computeDynamicSigns(
            originX = 0f, originY = 0f, originZ = 0f,
            eyeX = 2f, eyeY = 2f, eyeZ = 2f,
            posXTip = GizmoScreenPt(1040f, 500f),
            negXTip = GizmoScreenPt(760f, 500f),
            posYTip = GizmoScreenPt(900f, 200f),
            negYTip = GizmoScreenPt(900f, 700f),
            posZTip = GizmoScreenPt(820f, 420f),
            negZTip = GizmoScreenPt(940f, 580f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prev = GizmoAxisSigns(1f, 1f, 1f)
        )
        assertEquals(-1f, signs.x, 0.001f)
        assertEquals(1f, signs.y, 0.001f)
        assertEquals(1f, signs.z, 0.001f)
    }

    @Test
    fun computeDynamicSigns_flipsWhenBehindCameraNullProjection() {
        val signs = GizmoMath.computeDynamicSigns(
            originX = 0f, originY = 0f, originZ = 0f,
            eyeX = 1f, eyeY = 1f, eyeZ = 2f,
            posXTip = GizmoScreenPt(600f, 500f),
            negXTip = GizmoScreenPt(400f, 500f),
            posYTip = GizmoScreenPt(500f, 350f),
            negYTip = GizmoScreenPt(500f, 650f),
            posZTip = null, // behind camera
            negZTip = GizmoScreenPt(500f, 520f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prev = GizmoAxisSigns(1f, 1f, 1f)
        )
        assertEquals(-1f, signs.z, 0.001f)
    }

    @Test
    fun computeDynamicSigns_holdsPreviousSignInsideDeadzoneHysteresis() {
        // Camera nearly perpendicular to X (dot ~ 0.02 inside ±0.10 deadzone) keeps prevSign=-1
        val signs = GizmoMath.computeDynamicSigns(
            originX = 0f, originY = 0f, originZ = 0f,
            eyeX = 0.04f, eyeY = 1.0f, eyeZ = 2.0f,
            posXTip = GizmoScreenPt(600f, 500f),
            negXTip = GizmoScreenPt(400f, 500f),
            posYTip = GizmoScreenPt(500f, 350f),
            negYTip = GizmoScreenPt(500f, 650f),
            posZTip = GizmoScreenPt(520f, 460f),
            negZTip = GizmoScreenPt(480f, 540f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prev = GizmoAxisSigns(-1f, 1f, 1f)
        )
        assertEquals(-1f, signs.x, 0.001f)
        assertEquals(1f, signs.y, 0.001f)
        assertEquals(1f, signs.z, 0.001f)
    }

    @Test
    fun computeRotateDistanceSpeedScale_slowsDownFarFromOrigin() {
        val baseR = 80f
        val atRing = GizmoMath.computeRotateDistanceSpeedScale(baseR, 80f)
        val doubleDist = GizmoMath.computeRotateDistanceSpeedScale(baseR, 160f)
        val quadDist = GizmoMath.computeRotateDistanceSpeedScale(baseR, 320f)
        val veryFar = GizmoMath.computeRotateDistanceSpeedScale(baseR, 2000f)

        assertEquals(1.0f, atRing, 0.01f)
        assertTrue("2x dist should be slower than ring: $doubleDist", doubleDist < 0.5f)
        assertTrue("4x dist should be slower than 2x dist: $quadDist < $doubleDist", quadDist < doubleDist)
        assertEquals(0.08f, veryFar, 0.001f) // clamped minimum speed
    }

    @Test
    fun computeRotationStepDeg_scalesIncrementProportionallyToDistance() {
        val stepNear = GizmoMath.computeRotationStepDeg(
            dx = 20f, dy = 0f, tangentX = 1f, tangentY = 0f,
            baseRadiusPx = 80f, curDistFromOriginPx = 80f, baseDegPerPx = 0.5f
        )
        val stepFar = GizmoMath.computeRotationStepDeg(
            dx = 20f, dy = 0f, tangentX = 1f, tangentY = 0f,
            baseRadiusPx = 80f, curDistFromOriginPx = 320f, baseDegPerPx = 0.5f
        )
        assertEquals(10.0, stepNear, 0.01)
        assertTrue("Far step should be much finer than near step", abs(stepFar) < abs(stepNear) * 0.25)
    }

    @Test
    fun formatDegreeLabel_formatsWholeAndDecimalProperly() {
        assertEquals("+45°", GizmoMath.formatDegreeLabel(45.0, showDecimal = false))
        assertEquals("-30°", GizmoMath.formatDegreeLabel(-30.0, showDecimal = false))
        assertEquals("0°", GizmoMath.formatDegreeLabel(0.0, showDecimal = false))
        assertEquals("+12.4°", GizmoMath.formatDegreeLabel(12.42, showDecimal = true))
        assertEquals("-7.5°", GizmoMath.formatDegreeLabel(-7.5, showDecimal = true))
    }

    @Test
    fun gizmoSize_multipliersOrderedSmallMediumLarge() {
        val small = com.bilal.woodworks.domain.calc.GizmoSize.SMALL.scaleMultiplier
        val medium = com.bilal.woodworks.domain.calc.GizmoSize.MEDIUM.scaleMultiplier
        val large = com.bilal.woodworks.domain.calc.GizmoSize.LARGE.scaleMultiplier
        assertTrue("Expected SMALL < MEDIUM < LARGE", small < medium && medium < large)
        assertEquals(1.0f, medium, 0.001f)
    }

    @Test
    fun flipSensitivity_adjustsDeadzoneAndEdgeMargin() {
        val lowDeadzone = GizmoMath.effectiveFlipDeadzone(0.5f)
        val medDeadzone = GizmoMath.effectiveFlipDeadzone(1.0f)
        val highDeadzone = GizmoMath.effectiveFlipDeadzone(2.0f)
        assertTrue("Lower flip sensitivity should widen deadzone", lowDeadzone > medDeadzone && medDeadzone > highDeadzone)

        val lowMargin = GizmoMath.effectiveFlipMarginPx(40f, 0.5f)
        val highMargin = GizmoMath.effectiveFlipMarginPx(40f, 2.0f)
        assertTrue("Higher flip sensitivity should trigger edge flip earlier", highMargin > lowMargin)

        // dot = +0.08 holds prev=-1 at low sensitivity (0.5x), flips to +1 at high sensitivity (2.0x)
        val lowSign = GizmoMath.resolveAxisSign(
            axisDotToEye = 0.08f,
            posTip = GizmoScreenPt(600f, 500f),
            negTip = GizmoScreenPt(400f, 500f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prevSign = -1f, flipSensitivity = 0.5f
        )
        val highSign = GizmoMath.resolveAxisSign(
            axisDotToEye = 0.08f,
            posTip = GizmoScreenPt(600f, 500f),
            negTip = GizmoScreenPt(400f, 500f),
            vpW = 1000f, vpH = 1000f, marginPx = 40f,
            prevSign = -1f, flipSensitivity = 2.0f
        )
        assertEquals(-1f, lowSign, 0.001f)
        assertEquals(1f, highSign, 0.001f)
    }

    @Test
    fun rotationAndScalingSensitivity_scaleAndClampProperly() {
        val rotSlow = GizmoMath.computeRotationStepDeg(
            dx = 20f, dy = 0f, tangentX = 1f, tangentY = 0f,
            baseRadiusPx = 80f, curDistFromOriginPx = 80f, baseDegPerPx = 0.5f,
            rotationSensitivity = 0.5f
        )
        val rotFast = GizmoMath.computeRotationStepDeg(
            dx = 20f, dy = 0f, tangentX = 1f, tangentY = 0f,
            baseRadiusPx = 80f, curDistFromOriginPx = 80f, baseDegPerPx = 0.5f,
            rotationSensitivity = 2.0f
        )
        assertEquals(5.0, rotSlow, 0.01)
        assertEquals(20.0, rotFast, 0.01)

        assertEquals(0.05f, GizmoMath.applyScalingSensitivity(0.10f, 0.5f), 0.001f)
        assertEquals(0.10f, GizmoMath.applyScalingSensitivity(0.10f, 1.0f), 0.001f)
        assertEquals(0.25f, GizmoMath.applyScalingSensitivity(0.10f, 5.0f), 0.001f) // clamped to 2.5x
        assertEquals(0.03f, GizmoMath.applyScalingSensitivity(0.10f, 0.01f), 0.001f) // clamped to 0.3x
    }

    @Test
    fun normalizeAngle360_wrapsNegativeAndOverflowAngles() {
        assertEquals(0.0, GizmoMath.normalizeAngle360(0.0), 0.001)
        assertEquals(0.0, GizmoMath.normalizeAngle360(360.0), 0.001)
        assertEquals(343.0, GizmoMath.normalizeAngle360(-17.0), 0.001)
        assertEquals(90.0, GizmoMath.normalizeAngle360(450.0), 0.001)
        assertEquals(270.0, GizmoMath.normalizeAngle360(-90.0), 0.001)
    }

    @Test
    fun snapWorldRotationAngle_snapsFromArbitraryStartAngleToGrid() {
        val alignHV = com.bilal.woodworks.domain.calc.RotationAlignKind.HORIZONTAL_VERTICAL
        val alignDiag = com.bilal.woodworks.domain.calc.RotationAlignKind.DIAGONAL_45
        val alignNone = com.bilal.woodworks.domain.calc.RotationAlignKind.NONE

        // Starting at 17°: dragging -16.5° reaches 0.5° -> snaps to world 0°
        val toZero = GizmoMath.snapWorldRotationAngle(startAngleDeg = 17.0, rawDeltaDeg = -16.5)
        assertTrue(toZero.didSnap)
        assertEquals(alignHV, toZero.alignKind)
        assertEquals(0.0, toZero.snappedWorldAngleDeg ?: -1.0, 0.001)
        assertEquals(-17.0, toZero.snappedDeltaDeg, 0.001)

        // Starting at 17°: dragging +28.4° reaches 45.4° -> snaps to world 45°
        val to45 = GizmoMath.snapWorldRotationAngle(startAngleDeg = 17.0, rawDeltaDeg = 28.4)
        assertTrue(to45.didSnap)
        assertEquals(alignDiag, to45.alignKind)
        assertEquals(45.0, to45.snappedWorldAngleDeg ?: -1.0, 0.001)
        assertEquals(28.0, to45.snappedDeltaDeg, 0.001)

        // Starting at 17°: dragging +74.0° reaches 91.0° -> snaps to world 90°
        val to90 = GizmoMath.snapWorldRotationAngle(startAngleDeg = 17.0, rawDeltaDeg = 74.0)
        assertTrue(to90.didSnap)
        assertEquals(alignHV, to90.alignKind)
        assertEquals(90.0, to90.snappedWorldAngleDeg ?: -1.0, 0.001)
        assertEquals(73.0, to90.snappedDeltaDeg, 0.001)

        // Starting at 17°: dragging +10.0° reaches 27.0° -> no snap
        val freeAngle = GizmoMath.snapWorldRotationAngle(startAngleDeg = 17.0, rawDeltaDeg = 10.0)
        assertTrue(!freeAngle.didSnap)
        assertEquals(alignNone, freeAngle.alignKind)
        assertEquals(10.0, freeAngle.snappedDeltaDeg, 0.001)
        assertEquals(27.0, freeAngle.effectiveWorldAngleDeg, 0.001)

        // Starting at 17°: dragging +79.0° reaches 96.0° (past ±4.5° magnet) -> breaks free cleanly
        val breakout = GizmoMath.snapWorldRotationAngle(startAngleDeg = 17.0, rawDeltaDeg = 79.0)
        assertTrue(!breakout.didSnap)
        assertEquals(alignNone, breakout.alignKind)
        assertEquals(79.0, breakout.snappedDeltaDeg, 0.001)
    }

    @Test
    fun snapWorldRotationAngle_handlesNegativeStartAndFullTurns() {
        val alignHV = com.bilal.woodworks.domain.calc.RotationAlignKind.HORIZONTAL_VERTICAL
        val alignDiag = com.bilal.woodworks.domain.calc.RotationAlignKind.DIAGONAL_45

        // Starting at -23°: dragging -20.5° reaches -43.5° (316.5°) -> snaps to 315°
        val negToDiag = GizmoMath.snapWorldRotationAngle(startAngleDeg = -23.0, rawDeltaDeg = -20.5)
        assertTrue(negToDiag.didSnap)
        assertEquals(alignDiag, negToDiag.alignKind)
        assertEquals(315.0, negToDiag.snappedWorldAngleDeg ?: -1.0, 0.001)
        assertEquals(-22.0, negToDiag.snappedDeltaDeg, 0.001)

        // Starting at 0°: dragging +182.0° snaps to 180°
        val to180 = GizmoMath.snapWorldRotationAngle(startAngleDeg = 0.0, rawDeltaDeg = 182.0)
        assertTrue(to180.didSnap)
        assertEquals(alignHV, to180.alignKind)
        assertEquals(180.0, to180.snappedWorldAngleDeg ?: -1.0, 0.001)
    }

    @Test
    fun resolveGroupStartAngleDeg_returnsDominantWorldAngleAndHandlesWrapAround() {
        assertEquals(0.0, GizmoMath.resolveGroupStartAngleDeg(emptyList()), 0.001)
        assertEquals(17.0, GizmoMath.resolveGroupStartAngleDeg(listOf(17.0, 17.0)), 0.001)

        // Two parts at 17° and one part at 0° -> dominant group angle is 17°
        assertEquals(17.0, GizmoMath.resolveGroupStartAngleDeg(listOf(0.0, 17.0, 17.2)), 0.3)

        // Wrap-around near 0°/360° clusters together
        val wrapped = GizmoMath.resolveGroupStartAngleDeg(listOf(359.6, 0.2, 45.0))
        assertTrue("Expected wrap-around cluster near 0/360, got $wrapped", wrapped > 358.5 || wrapped < 1.5)

        // Tie breaks to first selected part's angle
        assertEquals(30.0, GizmoMath.resolveGroupStartAngleDeg(listOf(30.0, 60.0)), 0.001)

        // End-to-end: rotating a 17° pre-rotated multi-selection by +28.4° snaps to world 45°!
        val groupStart = GizmoMath.resolveGroupStartAngleDeg(listOf(17.0, 17.0))
        val snapped = GizmoMath.snapWorldRotationAngle(startAngleDeg = groupStart, rawDeltaDeg = 28.4)
        assertTrue(snapped.didSnap)
        assertEquals(45.0, snapped.snappedWorldAngleDeg ?: -1.0, 0.001)
    }
}
