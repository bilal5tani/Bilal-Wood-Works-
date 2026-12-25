package com.bilal.woodworks.ui.ar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.bilal.woodworks.domain.ar.ArFitCheckResult
import com.bilal.woodworks.domain.ar.ArMeasureTab
import com.bilal.woodworks.domain.ar.ArSpace
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.model.DesignModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single ViewModel for the AR customer preview workflow.
 * Reads the active [DesignModel] directly from [EditorViewModel] in the UI layer — never duplicates it.
 *
 * Uses [SavedStateHandle] so step, room measurements, active tool, and preferences survive
 * configuration changes and process death cleanly.
 */
class ArViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<ArUiState> = _state.asStateFlow()

    private fun restoreState(): ArUiState {
        val step = ArStep.fromRouteKey(savedStateHandle.get<String>(KEY_STEP))
        val widthMm = savedStateHandle.get<Double>(KEY_SPACE_W)
        val heightMm = savedStateHandle.get<Double>(KEY_SPACE_H)
        val depthMm = savedStateHandle.get<Double>(KEY_SPACE_D)
        val toolName = savedStateHandle.get<String>(KEY_ACTIVE_TOOL)
        val tool = runCatching {
            toolName?.let { ArPlacementTool.valueOf(it) }
        }.getOrNull() ?: ArPlacementTool.MOVE
        val measureTabName = savedStateHandle.get<String>(KEY_MEASURE_TAB)
        val measureTab = runCatching {
            measureTabName?.let { ArMeasureTab.valueOf(it) }
        }.getOrNull() ?: ArMeasureTab.WIDTH
        val showWatermarkDims = savedStateHandle.get<Boolean>(KEY_WATERMARK_DIMS) ?: true
        val wallGapMm = savedStateHandle.get<Double>(KEY_WALL_GAP_MM) ?: ArUnits.DEFAULT_WALL_GAP_MM

        return ArUiState(
            step = step,
            activeTool = tool,
            activeMeasureTab = measureTab,
            arSpace = ArSpace(widthMm = widthMm, heightMm = heightMm, depthMm = depthMm),
            showDimensionsWatermark = showWatermarkDims,
            wallGapMm = wallGapMm
        )
    }

    private fun persistStep(step: ArStep) {
        savedStateHandle[KEY_STEP] = step.toRouteKey()
    }

    private fun persistSpace(space: ArSpace) {
        savedStateHandle[KEY_SPACE_W] = space.widthMm
        savedStateHandle[KEY_SPACE_H] = space.heightMm
        savedStateHandle[KEY_SPACE_D] = space.depthMm
    }

    fun setAvailability(status: ArAvailabilityStatus) {
        _state.update {
            it.copy(
                availability = status,
                installErrorMessage = if (status == ArAvailabilityStatus.SUPPORTED_INSTALLED) null else it.installErrorMessage
            )
        }
    }

    fun setCameraPermissionState(permissionState: ArCameraPermissionState) {
        _state.update { it.copy(cameraPermission = permissionState) }
    }

    fun setInstallingArCore(installing: Boolean, errorMessage: String? = null) {
        _state.update {
            it.copy(
                isInstallingArCore = installing,
                installErrorMessage = errorMessage
            )
        }
    }

    fun setSessionError(error: ArSessionError) {
        _state.update {
            it.copy(
                sessionError = error,
                isLowTrackingQuality = error == ArSessionError.TRACKING_LOST || error == ArSessionError.LOW_LIGHT
            )
        }
    }

    fun updateScanProgress(
        progress: Float,
        hasFloorPlane: Boolean,
        hasWallPlane: Boolean
    ) {
        _state.update {
            it.copy(
                scanProgress = progress.coerceIn(0f, 1f),
                hasValidFloorPlane = hasFloorPlane,
                hasVerticalWallPlane = hasWallPlane
            )
        }
    }

    fun setLowTrackingQuality(isLow: Boolean) {
        _state.update { it.copy(isLowTrackingQuality = isLow) }
    }

    /** Explicit state transitions between [ArStep] states. */
    fun moveToStep(target: ArStep) {
        _state.update { current ->
            val allowed = when (target) {
                ArStep.Entry -> true
                ArStep.Scanning -> current.cameraPermission == ArCameraPermissionState.GRANTED &&
                    current.availability == ArAvailabilityStatus.SUPPORTED_INSTALLED
                ArStep.Placing -> current.cameraPermission == ArCameraPermissionState.GRANTED &&
                    (current.hasValidFloorPlane || current.isModelPlaced)
                ArStep.Measuring -> current.cameraPermission == ArCameraPermissionState.GRANTED
                ArStep.FitCheck -> current.arSpace.hasAnyMeasurement || current.isModelPlaced
                ArStep.Capture -> current.isModelPlaced
            }
            if (!allowed) return@update current
            persistStep(target)
            current.copy(
                step = target,
                activeMeasurePoints = if (target != ArStep.Measuring) emptyList() else current.activeMeasurePoints,
                liveDistanceMm = if (target != ArStep.Measuring) null else current.liveDistanceMm
            )
        }
    }

    /** Force-enter scanning after permission & ARCore check succeed directly from Entry sheet. */
    fun startScanningAfterReady() {
        persistStep(ArStep.Scanning)
        _state.update {
            it.copy(
                step = ArStep.Scanning,
                cameraPermission = ArCameraPermissionState.GRANTED,
                availability = ArAvailabilityStatus.SUPPORTED_INSTALLED,
                sessionError = ArSessionError.NONE,
                installErrorMessage = null
            )
        }
    }

    fun onModelPlaced(placed: Boolean = true) {
        persistStep(if (placed) ArStep.Placing else ArStep.Scanning)
        _state.update {
            it.copy(
                isModelPlaced = placed,
                isModelSelected = placed,
                step = if (placed) ArStep.Placing else ArStep.Scanning
            )
        }
    }

    fun selectTool(tool: ArPlacementTool) {
        savedStateHandle[KEY_ACTIVE_TOOL] = tool.name
        _state.update { current ->
            val nextDoors = if (tool == ArPlacementTool.DOORS) !current.doorsOpenInAr else current.doorsOpenInAr
            current.copy(activeTool = tool, doorsOpenInAr = nextDoors)
        }
    }

    fun setModelSelected(selected: Boolean) {
        _state.update { it.copy(isModelSelected = selected) }
    }

    fun setDoorsOpen(open: Boolean) {
        _state.update { it.copy(doorsOpenInAr = open) }
    }

    fun setWallGapMm(gapMm: Double) {
        val clamped = gapMm.coerceIn(0.0, 200.0)
        savedStateHandle[KEY_WALL_GAP_MM] = clamped
        _state.update { it.copy(wallGapMm = clamped) }
    }

    fun selectMeasureTab(tab: ArMeasureTab) {
        savedStateHandle[KEY_MEASURE_TAB] = tab.name
        _state.update {
            it.copy(
                activeMeasureTab = tab,
                activeMeasurePoints = emptyList(),
                liveDistanceMm = null
            )
        }
    }

    fun addMeasurePoint(point: ArPointMm) {
        _state.update { current ->
            val updatedPoints = if (current.activeMeasurePoints.size >= 2) {
                listOf(point)
            } else {
                current.activeMeasurePoints + point
            }
            if (updatedPoints.size == 2) {
                val a = updatedPoints[0]
                val b = updatedPoints[1]
                val mm = ArUnits.distanceMm(a.xM, a.yM, a.zM, b.xM, b.yM, b.zM)
                val updatedSpace = current.arSpace.withMeasurement(current.activeMeasureTab, mm)
                persistSpace(updatedSpace)
                current.copy(
                    activeMeasurePoints = updatedPoints,
                    liveDistanceMm = mm,
                    arSpace = updatedSpace
                )
            } else {
                current.copy(
                    activeMeasurePoints = updatedPoints,
                    liveDistanceMm = null
                )
            }
        }
    }

    fun undoLastMeasurePoint() {
        _state.update { current ->
            if (current.activeMeasurePoints.isEmpty()) {
                val clearedSpace = current.arSpace.clear(current.activeMeasureTab)
                persistSpace(clearedSpace)
                current.copy(arSpace = clearedSpace, liveDistanceMm = null)
            } else {
                current.copy(
                    activeMeasurePoints = current.activeMeasurePoints.dropLast(1),
                    liveDistanceMm = null
                )
            }
        }
    }

    fun updateLiveDistancePreview(mm: Double?) {
        _state.update { it.copy(liveDistanceMm = mm) }
    }

    fun setShowDimensionsWatermark(show: Boolean) {
        savedStateHandle[KEY_WATERMARK_DIMS] = show
        _state.update { it.copy(showDimensionsWatermark = show) }
    }

    fun setRecordingVideo(recording: Boolean) {
        _state.update { it.copy(isRecordingVideo = recording) }
    }

    fun setStatusMessage(message: String?) {
        _state.update { it.copy(statusMessage = message) }
    }

    fun computeFitCheck(design: DesignModel?): ArFitCheckResult? {
        if (design == null) return null
        val spec = design.spec
        return ArFitCheckResult.evaluate(
            designWidthMm = spec.overallWidthMm,
            designHeightMm = spec.overallHeightMm,
            designDepthMm = spec.overallDepthMm,
            space = _state.value.arSpace,
            clearanceMm = ArUnits.DEFAULT_CLEARANCE_MM
        )
    }

    /** Handles Android Back button / Top-left close cleanly inside the AR flow. Returns true if consumed. */
    fun onBackPressed(): Boolean {
        val current = _state.value
        return when (current.step) {
            ArStep.FitCheck, ArStep.Capture -> {
                moveToStep(if (current.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                true
            }
            ArStep.Measuring -> {
                if (current.activeMeasurePoints.isNotEmpty()) {
                    undoLastMeasurePoint()
                } else {
                    moveToStep(if (current.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                }
                true
            }
            ArStep.Placing -> {
                moveToStep(ArStep.Scanning)
                true
            }
            ArStep.Scanning, ArStep.Entry -> false
        }
    }

    /** Releases transient session flags when closing AR completely. */
    fun resetSession() {
        persistStep(ArStep.Entry)
        _state.update {
            it.copy(
                step = ArStep.Entry,
                scanProgress = 0f,
                hasValidFloorPlane = false,
                hasVerticalWallPlane = false,
                isModelPlaced = false,
                activeMeasurePoints = emptyList(),
                liveDistanceMm = null,
                sessionError = ArSessionError.NONE,
                isRecordingVideo = false,
                statusMessage = null
            )
        }
    }

    companion object {
        private const val KEY_STEP = "ar_step"
        private const val KEY_SPACE_W = "ar_space_w"
        private const val KEY_SPACE_H = "ar_space_h"
        private const val KEY_SPACE_D = "ar_space_d"
        private const val KEY_ACTIVE_TOOL = "ar_active_tool"
        private const val KEY_MEASURE_TAB = "ar_measure_tab"
        private const val KEY_WATERMARK_DIMS = "ar_watermark_dims"
        private const val KEY_WALL_GAP_MM = "ar_wall_gap_mm"

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return ArViewModel(extras.createSavedStateHandle()) as T
            }
        }
    }
}
