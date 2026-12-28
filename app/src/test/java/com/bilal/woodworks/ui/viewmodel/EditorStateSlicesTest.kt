package com.bilal.woodworks.ui.viewmodel

import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.TapePointMode
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.GlassTintPreset
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateSlicesTest {

    private fun populatedState(): EditorUiState = EditorUiState(
        isLoading = false,
        costDelta = 1250.5,
        canUndo = true,
        canRedo = false,
        selectedPartId = "part-left-panel",
        selectedPartIds = setOf("part-left-panel", "part-shelf-1"),
        selectedCompartmentId = "comp-a",
        doorsOpen = true,
        explodedFactor = 0.45f,
        showDimensions = false,
        showAllPartsDimensions = false,
        cameraPreset = CameraPreset.FRONT,
        advancePaid = 5000.0,
        revisionNoticeNumber = 3,
        activeUnit = UnitSystem.MM,
        isWireframeMode = true,
        isTransformGizmoMode = false,
        isEdgeEditMode = true,
        isMovePartMode = true,
        isRotatePartMode = false,
        isScalePartMode = true,
        isPanMode = true,
        isMultiSelectMode = true,
        isTapeMeasureMode = true,
        tapeMeasurePointMode = TapePointMode.CENTER_TO_CENTER,
        focusPartTrigger = 2,
        resetCameraTrigger = 4,
        cameraPresetTrigger = 6,
        viewerShowGrid = false,
        viewerGridSpacingMm = 100,
        viewerShowAxes = false,
        viewerTheme = ViewportTheme.DARK_STUDIO,
        viewerLightingBrightness = 1.3f,
        viewerLightingPreset = LightingPreset.WORKSHOP,
        viewerShadowsEnabled = false,
        viewerLightAzimuthDeg = 72f,
        viewerLightElevationDeg = 40f,
        viewerShadowIntensity = 0.8f,
        viewerCameraSensitivity = 1.4f,
        viewerSmartGuidesEnabled = false,
        viewerGizmoSize = GizmoSize.LARGE,
        viewerGizmoToolMode = GizmoToolMode.MOVE_ONLY,
        viewerGizmoFlipSensitivity = 1.2f,
        viewerGizmoRotationSensitivity = 0.8f,
        viewerGizmoScalingSensitivity = 1.1f,
        solidWoodStockLengthFt = 8,
        isSimpleCarpenterMode = false,
        tapeStepMm = 10.0,
        joineryConnectMode = JoineryConnectMode.MANUAL,
        defaultJointType = JointType.MORTISE_TENON,
        jointContactToleranceMm = 2.5f,
        showJointsInViewer = true,
        showAdvancedJoints = true,
        glassmorphismEnabled = false,
        glassOpacity = 0.72f,
        glassBlurRadiusDp = 16f,
        glassTintPreset = GlassTintPreset.SMOKED_SLATE,
        glassBorderEnabled = false,
        glassShadowEnabled = false,
        showJointListSheet = true
    )

    @Test
    fun toDesignState_preservesAllDocumentAndPricingFields() {
        val src = populatedState()
        val slice = src.toDesignState()

        assertFalse(slice.isLoading)
        assertEquals(1250.5, slice.costDelta, 0.0001)
        assertTrue(slice.canUndo)
        assertFalse(slice.canRedo)
        assertEquals(5000.0, slice.advancePaid, 0.0001)
        assertEquals(3, slice.revisionNoticeNumber)
        assertEquals(UnitSystem.MM, slice.activeUnit)
    }

    @Test
    fun toJoineryState_preservesAllJoineryFields() {
        val src = populatedState()
        val slice = src.toJoineryState()

        assertEquals(JoineryConnectMode.MANUAL, slice.joineryConnectMode)
        assertEquals(JointType.MORTISE_TENON, slice.defaultJointType)
        assertEquals(2.5f, slice.jointContactToleranceMm, 0.0001f)
        assertTrue(slice.showJointsInViewer)
        assertTrue(slice.showAdvancedJoints)
        assertTrue(slice.showJointListSheet)
    }

    @Test
    fun toSelectionState_preservesAllSelectionAndToolModeFields() {
        val src = populatedState()
        val slice = src.toSelectionState()

        assertEquals("part-left-panel", slice.selectedPartId)
        assertEquals(setOf("part-left-panel", "part-shelf-1"), slice.selectedPartIds)
        assertEquals("comp-a", slice.selectedCompartmentId)
        assertTrue(slice.isMultiSelectMode)
        assertTrue(slice.isEdgeEditMode)
        assertTrue(slice.isMovePartMode)
        assertFalse(slice.isRotatePartMode)
        assertTrue(slice.isScalePartMode)
        assertTrue(slice.isPanMode)
        assertFalse(slice.isTransformGizmoMode)
        assertTrue(slice.isTapeMeasureMode)
        assertEquals(TapePointMode.CENTER_TO_CENTER, slice.tapeMeasurePointMode)
    }

    @Test
    fun toViewerState_preservesAllCameraLightingAndGlassFields() {
        val src = populatedState()
        val slice = src.toViewerState()

        assertTrue(slice.doorsOpen)
        assertEquals(0.45f, slice.explodedFactor, 0.0001f)
        assertFalse(slice.showDimensions)
        assertFalse(slice.showAllPartsDimensions)
        assertEquals(CameraPreset.FRONT, slice.cameraPreset)
        assertEquals(2, slice.focusPartTrigger)
        assertEquals(4, slice.resetCameraTrigger)
        assertEquals(6, slice.cameraPresetTrigger)
        assertTrue(slice.isWireframeMode)
        assertFalse(slice.viewerShowGrid)
        assertEquals(100, slice.viewerGridSpacingMm)
        assertFalse(slice.viewerShowAxes)
        assertEquals(ViewportTheme.DARK_STUDIO, slice.viewerTheme)
        assertEquals(1.3f, slice.viewerLightingBrightness, 0.0001f)
        assertEquals(LightingPreset.WORKSHOP, slice.viewerLightingPreset)
        assertFalse(slice.viewerShadowsEnabled)
        assertEquals(72f, slice.viewerLightAzimuthDeg, 0.0001f)
        assertEquals(40f, slice.viewerLightElevationDeg, 0.0001f)
        assertEquals(0.8f, slice.viewerShadowIntensity, 0.0001f)
        assertEquals(1.4f, slice.viewerCameraSensitivity, 0.0001f)
        assertFalse(slice.viewerSmartGuidesEnabled)
        assertEquals(GizmoSize.LARGE, slice.viewerGizmoSize)
        assertEquals(GizmoToolMode.MOVE_ONLY, slice.viewerGizmoToolMode)
        assertEquals(1.2f, slice.viewerGizmoFlipSensitivity, 0.0001f)
        assertEquals(0.8f, slice.viewerGizmoRotationSensitivity, 0.0001f)
        assertEquals(1.1f, slice.viewerGizmoScalingSensitivity, 0.0001f)
        assertEquals(8, slice.solidWoodStockLengthFt)
        assertFalse(slice.isSimpleCarpenterMode)
        assertEquals(10.0, slice.tapeStepMm, 0.0001)
        assertFalse(slice.glassmorphismEnabled)
        assertEquals(0.72f, slice.glassOpacity, 0.0001f)
        assertEquals(16f, slice.glassBlurRadiusDp, 0.0001f)
        assertEquals(GlassTintPreset.SMOKED_SLATE, slice.glassTintPreset)
        assertFalse(slice.glassBorderEnabled)
        assertFalse(slice.glassShadowEnabled)
    }

    @Test
    fun defaultStateMappers_matchEditorUiStateDefaults() {
        val defaults = EditorUiState()
        assertEquals(DesignState(), defaults.toDesignState())
        assertEquals(JoineryState(), defaults.toJoineryState())
        assertEquals(SelectionState(), defaults.toSelectionState())
        assertEquals(ViewerState(), defaults.toViewerState())
    }

    private fun withCollectedSlices(
        block: suspend (
            source: MutableStateFlow<EditorUiState>,
            design: MutableList<DesignState>,
            joinery: MutableList<JoineryState>,
            selection: MutableList<SelectionState>,
            viewer: MutableList<ViewerState>
        ) -> Unit
    ) = runBlocking {
        val source = MutableStateFlow(EditorUiState())
        val design = mutableListOf<DesignState>()
        val joinery = mutableListOf<JoineryState>()
        val selection = mutableListOf<SelectionState>()
        val viewer = mutableListOf<ViewerState>()

        val j1 = launch(start = CoroutineStart.UNDISPATCHED) { source.designSlice().collect { design.add(it) } }
        val j2 = launch(start = CoroutineStart.UNDISPATCHED) { source.joinerySlice().collect { joinery.add(it) } }
        val j3 = launch(start = CoroutineStart.UNDISPATCHED) { source.selectionSlice().collect { selection.add(it) } }
        val j4 = launch(start = CoroutineStart.UNDISPATCHED) { source.viewerSlice().collect { viewer.add(it) } }

        try {
            yield()
            assertEquals(1, design.size)
            assertEquals(1, joinery.size)
            assertEquals(1, selection.size)
            assertEquals(1, viewer.size)
            block(source, design, joinery, selection, viewer)
        } finally {
            j1.cancel()
            j2.cancel()
            j3.cancel()
            j4.cancel()
        }
    }

    @Test
    fun viewerOnlyMutation_emitsOnlyViewerSlice() = withCollectedSlices { source, design, joinery, selection, viewer ->
        source.value = source.value.copy(
            explodedFactor = 0.6f,
            viewerTheme = ViewportTheme.DARK_STUDIO,
            isWireframeMode = true
        )
        yield()

        assertEquals(2, viewer.size)
        assertEquals(0.6f, viewer.last().explodedFactor, 0.0001f)
        assertEquals(ViewportTheme.DARK_STUDIO, viewer.last().viewerTheme)
        assertTrue(viewer.last().isWireframeMode)

        assertEquals(1, design.size)
        assertEquals(1, joinery.size)
        assertEquals(1, selection.size)
    }

    @Test
    fun joineryOnlyMutation_emitsOnlyJoinerySlice() = withCollectedSlices { source, design, joinery, selection, viewer ->
        source.value = source.value.copy(
            showJointsInViewer = true,
            defaultJointType = JointType.MORTISE_TENON
        )
        yield()

        assertEquals(2, joinery.size)
        assertTrue(joinery.last().showJointsInViewer)
        assertEquals(JointType.MORTISE_TENON, joinery.last().defaultJointType)

        assertEquals(1, design.size)
        assertEquals(1, selection.size)
        assertEquals(1, viewer.size)
    }

    @Test
    fun selectionOnlyMutation_emitsOnlySelectionSlice() = withCollectedSlices { source, design, joinery, selection, viewer ->
        source.value = source.value.copy(
            selectedPartId = "part-top",
            isPanMode = true
        )
        yield()

        assertEquals(2, selection.size)
        assertEquals("part-top", selection.last().selectedPartId)
        assertTrue(selection.last().isPanMode)

        assertEquals(1, design.size)
        assertEquals(1, joinery.size)
        assertEquals(1, viewer.size)
    }

    @Test
    fun designOnlyMutation_emitsOnlyDesignSlice() = withCollectedSlices { source, design, joinery, selection, viewer ->
        source.value = source.value.copy(
            canUndo = true,
            costDelta = 420.0,
            activeUnit = UnitSystem.MM
        )
        yield()

        assertEquals(2, design.size)
        assertTrue(design.last().canUndo)
        assertEquals(420.0, design.last().costDelta, 0.0001)
        assertEquals(UnitSystem.MM, design.last().activeUnit)

        assertEquals(1, joinery.size)
        assertEquals(1, selection.size)
        assertEquals(1, viewer.size)
    }
}
