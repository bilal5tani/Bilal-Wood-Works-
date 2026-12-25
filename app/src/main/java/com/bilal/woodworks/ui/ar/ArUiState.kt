package com.bilal.woodworks.ui.ar

import com.bilal.woodworks.domain.ar.ArMeasureTab
import com.bilal.woodworks.domain.ar.ArSpace
import com.bilal.woodworks.domain.ar.ArUnits

/**
 * Sealed navigation steps inside the single AR workspace route.
 * Future phases (AssemblyGuide, JointXRay) can extend this interface without rewriting the host.
 */
sealed interface ArStep {
    data object Entry : ArStep
    data object Scanning : ArStep
    data object Placing : ArStep
    data object Measuring : ArStep
    data object FitCheck : ArStep
    data object Capture : ArStep

    fun toRouteKey(): String = when (this) {
        Entry -> KEY_ENTRY
        Scanning -> KEY_SCANNING
        Placing -> KEY_PLACING
        Measuring -> KEY_MEASURING
        FitCheck -> KEY_FIT_CHECK
        Capture -> KEY_CAPTURE
    }

    companion object {
        const val KEY_ENTRY = "entry"
        const val KEY_SCANNING = "scanning"
        const val KEY_PLACING = "placing"
        const val KEY_MEASURING = "measuring"
        const val KEY_FIT_CHECK = "fit_check"
        const val KEY_CAPTURE = "capture"

        fun fromRouteKey(key: String?): ArStep = when (key) {
            KEY_SCANNING -> Scanning
            KEY_PLACING -> Placing
            KEY_MEASURING -> Measuring
            KEY_FIT_CHECK -> FitCheck
            KEY_CAPTURE -> Capture
            else -> Entry
        }
    }
}

enum class ArAvailabilityStatus {
    CHECKING,
    SUPPORTED_INSTALLED,
    SUPPORTED_NEEDS_INSTALL,
    UNSUPPORTED_DEVICE,
    UNKNOWN_ERROR
}

enum class ArCameraPermissionState {
    NOT_REQUESTED,
    GRANTED,
    DENIED_CAN_RETRY,
    PERMANENTLY_DENIED
}

enum class ArPlacementTool {
    MOVE,
    ROTATE,
    SNAP_WALL,
    DOORS,
    WOOD
}

enum class ArSessionError {
    NONE,
    CAMERA_IN_USE,
    ARCORE_MISSING,
    TRACKING_LOST,
    LOW_LIGHT,
    SESSION_FAILED
}

data class ArPointMm(
    val xM: Float,
    val yM: Float,
    val zM: Float
)

data class ArUiState(
    val step: ArStep = ArStep.Entry,
    val availability: ArAvailabilityStatus = ArAvailabilityStatus.CHECKING,
    val cameraPermission: ArCameraPermissionState = ArCameraPermissionState.NOT_REQUESTED,
    val isInstallingArCore: Boolean = false,
    val installErrorMessage: String? = null,
    val sessionError: ArSessionError = ArSessionError.NONE,
    val scanProgress: Float = 0f,
    val hasValidFloorPlane: Boolean = false,
    val hasVerticalWallPlane: Boolean = false,
    val isModelPlaced: Boolean = false,
    val isModelSelected: Boolean = true,
    val activeTool: ArPlacementTool = ArPlacementTool.MOVE,
    val wallGapMm: Double = ArUnits.DEFAULT_WALL_GAP_MM,
    val doorsOpenInAr: Boolean = false,
    val activeMeasureTab: ArMeasureTab = ArMeasureTab.WIDTH,
    val activeMeasurePoints: List<ArPointMm> = emptyList(),
    val liveDistanceMm: Double? = null,
    val arSpace: ArSpace = ArSpace(),
    val showDimensionsWatermark: Boolean = true,
    val isLowTrackingQuality: Boolean = false,
    val isRecordingVideo: Boolean = false,
    val statusMessage: String? = null,
    // Extension hooks for Part 2 optional features (no rewrite needed later):
    val jointXRayEnabled: Boolean = false,
    val arAssemblyStepIndex: Int? = null,
    val doorCollisionCheckEnabled: Boolean = false,
    val lightEstimationEnabled: Boolean = true
) {
    val canStartAr: Boolean
        get() = availability == ArAvailabilityStatus.SUPPORTED_INSTALLED ||
            availability == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL
}
