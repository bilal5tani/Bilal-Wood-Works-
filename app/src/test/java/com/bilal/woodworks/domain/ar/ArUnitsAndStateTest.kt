package com.bilal.woodworks.domain.ar

import androidx.lifecycle.SavedStateHandle
import com.bilal.woodworks.ui.ar.ArAvailabilityStatus
import com.bilal.woodworks.ui.ar.ArCameraPermissionState
import com.bilal.woodworks.ui.ar.ArPlacementTool
import com.bilal.woodworks.ui.ar.ArPointMm
import com.bilal.woodworks.ui.ar.ArStep
import com.bilal.woodworks.ui.ar.ArViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArUnitsAndStateTest {

    // ---- ArUnits conversion & formatting ----

    @Test
    fun `mmToM and mToMm round-trip at 1-to-1 scale`() {
        assertEquals(1.8f, ArUnits.mmToM(1800.0), 1e-6f)
        assertEquals(0.6f, ArUnits.mmToM(600f), 1e-6f)
        assertEquals(2400.0, ArUnits.mToMm(2.4f), 1e-3)
        assertEquals(1250.0, ArUnits.mToMm(ArUnits.mmToM(1250.0).toDouble()), 1e-3)
    }

    @Test
    fun `distanceMm computes 3D Euclidean distance in millimeters`() {
        // Classic 3-4-5 right triangle in meters -> 5000 mm
        val dist = ArUnits.distanceMm(0f, 0f, 0f, 3f, 0f, 4f)
        assertEquals(5000.0, dist, 1e-3)

        // Vertical height 2.15 m -> 2150 mm
        val height = ArUnits.distanceMm(1f, 0f, -2f, 1f, 2.15f, -2f)
        assertEquals(2150.0, height, 0.5)
    }

    @Test
    fun `formatMm and formatFeetInches format expected carpenter labels`() {
        assertEquals("1829 mm", ArUnits.formatMm(1828.8))
        assertEquals("6' 0\"", ArUnits.formatFeetInches(1828.8))
        assertEquals("2' 6.5\"", ArUnits.formatFeetInches(774.7))
        // Rounding near 12 inches should carry into the next foot cleanly
        assertEquals("3' 0\"", ArUnits.formatFeetInches(914.0))
        // Negative input safely clamps to 0
        assertEquals("0' 0\"", ArUnits.formatFeetInches(-25.0))
        assertEquals("1829 mm (6' 0\")", ArUnits.formatMmAndFtIn(1828.8))
        assertEquals("W 1829mm · 6' 0\"", ArUnits.formatChip("W", 1828.8))
    }

    // ---- ArSpace ----

    @Test
    fun `ArSpace tracks, clamps, and clears measurements per axis`() {
        val empty = ArSpace()
        assertFalse(empty.hasAnyMeasurement)
        assertFalse(empty.isComplete)

        val clampedLow = empty.withMeasurement(ArMeasureTab.DEPTH, 10.0)
        assertEquals(ArUnits.MIN_VALID_DIMENSION_MM, clampedLow.depthMm ?: -1.0, 1e-3)
        assertTrue(clampedLow.hasAnyMeasurement)
        assertFalse(clampedLow.isComplete)

        val clampedHigh = clampedLow.withMeasurement(ArMeasureTab.WIDTH, 99_000.0)
        assertEquals(ArUnits.MAX_VALID_DIMENSION_MM, clampedHigh.widthMm ?: -1.0, 1e-3)

        val full = clampedHigh.withMeasurement(ArMeasureTab.HEIGHT, 2400.0)
        assertTrue(full.isComplete)
        assertEquals(2400.0, full.valueFor(ArMeasureTab.HEIGHT) ?: -1.0, 1e-3)

        val cleared = full.clear(ArMeasureTab.WIDTH)
        assertNull(cleared.widthMm)
        assertFalse(cleared.isComplete)
        assertTrue(cleared.hasAnyMeasurement)
    }

    // ---- ArFitCheckResult & clearance math ----

    @Test
    fun `fit check returns NO_MEASUREMENT when room space is empty`() {
        val result = ArFitCheckResult.evaluate(
            designWidthMm = 1800.0,
            designHeightMm = 2100.0,
            designDepthMm = 600.0,
            space = ArSpace()
        )
        assertEquals(ArFitStatus.NO_MEASUREMENT, result.status)
        assertFalse(result.hasAnyResizeSuggestion)
        assertEquals(1800.0, result.suggestedWidthMm, 1e-3)
        assertEquals(2100.0, result.suggestedHeightMm, 1e-3)
        assertEquals(600.0, result.suggestedDepthMm, 1e-3)
    }

    @Test
    fun `fit check returns FITS when all measured axes accommodate design`() {
        val space = ArSpace(widthMm = 2000.0, heightMm = 2100.0, depthMm = null)
        val result = ArFitCheckResult.evaluate(
            designWidthMm = 1800.0,
            designHeightMm = 2100.0,
            designDepthMm = 600.0,
            space = space
        )
        assertEquals(ArFitStatus.FITS, result.status)
        assertFalse(result.hasAnyResizeSuggestion)
        assertEquals(200.0, result.widthFit.diffMm ?: -1.0, 1e-3)
        assertEquals(0.0, result.heightFit.diffMm ?: -1.0, 1e-3)
        assertNull(result.depthFit.diffMm)
    }

    @Test
    fun `fit check flags TOO_LARGE and suggests resized dimensions with 20mm clearance`() {
        val space = ArSpace(widthMm = 1750.0, heightMm = 2400.0, depthMm = 560.0)
        val result = ArFitCheckResult.evaluate(
            designWidthMm = 1800.0,
            designHeightMm = 2100.0,
            designDepthMm = 600.0,
            space = space,
            clearanceMm = 20.0
        )
        assertEquals(ArFitStatus.TOO_LARGE, result.status)
        assertTrue(result.hasAnyResizeSuggestion)
        assertTrue(result.widthFit.needsResize)
        assertFalse(result.heightFit.needsResize)
        assertTrue(result.depthFit.needsResize)

        assertEquals(-50.0, result.widthFit.diffMm ?: 0.0, 1e-3)
        assertEquals(1730.0, result.suggestedWidthMm, 1e-3)
        assertEquals(2100.0, result.suggestedHeightMm, 1e-3) // untouched since height fits
        assertEquals(540.0, result.suggestedDepthMm, 1e-3)
    }

    @Test
    fun `fit check clamps suggested dimension to minimum 100mm for tiny spaces`() {
        val space = ArSpace(depthMm = 90.0)
        val result = ArFitCheckResult.evaluate(
            designWidthMm = 1200.0,
            designHeightMm = 2000.0,
            designDepthMm = 500.0,
            space = space,
            clearanceMm = 20.0
        )
        assertEquals(ArFitStatus.TOO_LARGE, result.status)
        assertEquals(100.0, result.suggestedDepthMm, 1e-3)
    }

    // ---- ArViewModel state transitions & SavedStateHandle ----

    @Test
    fun `moveToStep enforces prerequisite guards cleanly`() {
        val vm = ArViewModel(SavedStateHandle())
        assertEquals(ArStep.Entry, vm.state.value.step)

        // Cannot jump to Scanning/Placing/Measuring/Capture before permission & ARCore ready
        vm.moveToStep(ArStep.Scanning)
        assertEquals(ArStep.Entry, vm.state.value.step)
        vm.moveToStep(ArStep.Placing)
        assertEquals(ArStep.Entry, vm.state.value.step)
        vm.moveToStep(ArStep.Capture)
        assertEquals(ArStep.Entry, vm.state.value.step)

        vm.startScanningAfterReady()
        assertEquals(ArStep.Scanning, vm.state.value.step)
        assertEquals(ArCameraPermissionState.GRANTED, vm.state.value.cameraPermission)
        assertEquals(ArAvailabilityStatus.SUPPORTED_INSTALLED, vm.state.value.availability)

        // Placing requires a valid floor plane or already-placed model
        vm.moveToStep(ArStep.Placing)
        assertEquals(ArStep.Scanning, vm.state.value.step)

        vm.updateScanProgress(0.8f, hasFloorPlane = true, hasWallPlane = true)
        vm.moveToStep(ArStep.Placing)
        assertEquals(ArStep.Placing, vm.state.value.step)

        // Capture requires a placed model
        vm.moveToStep(ArStep.Capture)
        assertEquals(ArStep.Placing, vm.state.value.step)

        vm.onModelPlaced(true)
        vm.moveToStep(ArStep.Capture)
        assertEquals(ArStep.Capture, vm.state.value.step)
    }

    @Test
    fun `measurement points compute ArSpace, restart on third tap, and undo cleanly`() {
        val vm = ArViewModel(SavedStateHandle())
        vm.startScanningAfterReady()
        vm.moveToStep(ArStep.Measuring)

        vm.addMeasurePoint(ArPointMm(0f, 0f, 0f))
        assertEquals(1, vm.state.value.activeMeasurePoints.size)
        assertNull(vm.state.value.arSpace.widthMm)

        vm.addMeasurePoint(ArPointMm(1.5f, 0f, 0f))
        assertEquals(2, vm.state.value.activeMeasurePoints.size)
        assertEquals(1500.0, vm.state.value.arSpace.widthMm ?: -1.0, 0.5)

        // Third point starts a new pair
        vm.addMeasurePoint(ArPointMm(0f, 0f, 0f))
        assertEquals(1, vm.state.value.activeMeasurePoints.size)
        // Undo removes the pending point first
        vm.undoLastMeasurePoint()
        assertEquals(0, vm.state.value.activeMeasurePoints.size)
        assertEquals(1500.0, vm.state.value.arSpace.widthMm ?: -1.0, 0.5)
        // Undo again with no pending points clears the saved measurement for the active tab
        vm.undoLastMeasurePoint()
        assertNull(vm.state.value.arSpace.widthMm)
    }

    @Test
    fun `onBackPressed unwinds steps in order and resets cleanly`() {
        val vm = ArViewModel(SavedStateHandle())
        vm.startScanningAfterReady()
        assertFalse(vm.onBackPressed()) // Scanning hands back to navigator

        vm.onModelPlaced(true)
        vm.moveToStep(ArStep.Capture)
        assertTrue(vm.onBackPressed())
        assertEquals(ArStep.Placing, vm.state.value.step)

        vm.moveToStep(ArStep.Measuring)
        vm.addMeasurePoint(ArPointMm(0f, 0f, 0f))
        assertTrue(vm.onBackPressed()) // pops pending point first
        assertEquals(ArStep.Measuring, vm.state.value.step)
        assertEquals(0, vm.state.value.activeMeasurePoints.size)

        assertTrue(vm.onBackPressed()) // returns to Placing
        assertEquals(ArStep.Placing, vm.state.value.step)

        assertTrue(vm.onBackPressed()) // returns to Scanning
        assertEquals(ArStep.Scanning, vm.state.value.step)

        vm.selectTool(ArPlacementTool.DOORS)
        assertTrue(vm.state.value.doorsOpenInAr)
        vm.setWallGapMm(500.0)
        assertEquals(200.0, vm.state.value.wallGapMm, 1e-3)

        vm.resetSession()
        assertEquals(ArStep.Entry, vm.state.value.step)
        assertFalse(vm.state.value.isModelPlaced)
        assertEquals(0f, vm.state.value.scanProgress, 1e-6f)
    }

    @Test
    fun `SavedStateHandle restores step, space, tool, tab, watermark toggle, and wall gap`() {
        val handle = SavedStateHandle()
        val firstVm = ArViewModel(handle)
        firstVm.startScanningAfterReady()
        firstVm.onModelPlaced(true)
        firstVm.selectTool(ArPlacementTool.ROTATE)
        firstVm.setWallGapMm(35.0)
        firstVm.setShowDimensionsWatermark(false)
        firstVm.selectMeasureTab(ArMeasureTab.HEIGHT)
        firstVm.addMeasurePoint(ArPointMm(0f, 0f, 0f))
        firstVm.addMeasurePoint(ArPointMm(0f, 2.2f, 0f))
        firstVm.moveToStep(ArStep.FitCheck)

        val restoredVm = ArViewModel(handle)
        assertEquals(ArStep.FitCheck, restoredVm.state.value.step)
        assertEquals(ArPlacementTool.ROTATE, restoredVm.state.value.activeTool)
        assertEquals(35.0, restoredVm.state.value.wallGapMm, 1e-3)
        assertFalse(restoredVm.state.value.showDimensionsWatermark)
        assertEquals(ArMeasureTab.HEIGHT, restoredVm.state.value.activeMeasureTab)
        assertEquals(2200.0, restoredVm.state.value.arSpace.heightMm ?: -1.0, 0.5)
    }
}
