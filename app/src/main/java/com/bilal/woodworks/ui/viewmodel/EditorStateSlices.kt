package com.bilal.woodworks.ui.viewmodel

import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.CostBreakdown
import com.bilal.woodworks.domain.calc.CuttingOptimizationResult
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.TapeAnchor
import com.bilal.woodworks.domain.calc.TapeMeasurement
import com.bilal.woodworks.domain.calc.TapePointMode
import com.bilal.woodworks.domain.calc.TouchJoinCandidate
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.ResizeBlockedReason
import com.bilal.woodworks.domain.model.ShopRuleSuggestion
import com.bilal.woodworks.domain.model.WorkshopTool
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.GlassTintPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Projected slice of [EditorUiState] holding document, pricing, cutting, and client/order data.
 * Derived without behavior change so composables can observe narrow updates independently.
 */
data class DesignState(
    val isLoading: Boolean = true,
    val designEntity: DesignEntity? = null,
    val design: DesignModel? = null,
    val cuttingResult: CuttingOptimizationResult = CuttingOptimizationResult(emptyList()),
    val costBreakdown: CostBreakdown? = null,
    val costDelta: Double = 0.0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val suggestions: List<ShopRuleSuggestion> = emptyList(),
    val blockedReason: ResizeBlockedReason? = null,
    val linkedClient: ClientEntity? = null,
    val linkedOrder: OrderEntity? = null,
    val advancePaid: Double = 0.0,
    val revisionNoticeNumber: Int? = null,
    val activeUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR
)

/**
 * Projected slice of [EditorUiState] holding joinery mode, tool capabilities, and active overlays.
 */
data class JoineryState(
    val joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    val defaultJointType: JointType? = null,
    val jointContactToleranceMm: Float = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM.toFloat(),
    val showJointsInViewer: Boolean = false,
    val showAdvancedJoints: Boolean = false,
    val myWorkshopTools: Set<WorkshopTool> = WorkshopTool.defaultAll,
    val pendingChoolAttachPair: TouchJoinCandidate? = null,
    val previewGhostJoint: FrameChoolJoint? = null,
    val focusJointRequest: FrameChoolJoint? = null,
    val showJointListSheet: Boolean = false
)

/**
 * Projected slice of [EditorUiState] holding active part/compartment selection and tool modes.
 */
data class SelectionState(
    val selectedPartId: String? = null,
    val selectedPartIds: Set<String> = emptySet(),
    val selectedCompartmentId: String? = null,
    val isMultiSelectMode: Boolean = false,
    val isEdgeEditMode: Boolean = false,
    val isMovePartMode: Boolean = false,
    val isRotatePartMode: Boolean = false,
    val isScalePartMode: Boolean = false,
    val isPanMode: Boolean = false,
    val isTransformGizmoMode: Boolean = true,
    val isTapeMeasureMode: Boolean = false,
    val tapeMeasureAnchorA: TapeAnchor? = null,
    val tapeMeasureActive: TapeMeasurement? = null,
    val tapeMeasurePointMode: TapePointMode = TapePointMode.FACE_CLEARANCE,
    val pinnedTapeMeasurements: List<TapeMeasurement> = emptyList()
)

/**
 * Projected slice of [EditorUiState] holding camera, lighting, grid, gizmo, and glass styling state.
 */
data class ViewerState(
    val doorsOpen: Boolean = false,
    val explodedFactor: Float = 0f,
    val showDimensions: Boolean = true,
    val showAllPartsDimensions: Boolean = true,
    val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
    val focusPartTrigger: Int = 0,
    val resetCameraTrigger: Int = 0,
    val cameraPresetTrigger: Int = 0,
    val isWireframeMode: Boolean = false,
    val viewerShowGrid: Boolean = true,
    val viewerGridSpacingMm: Int = 150,
    val viewerShowAxes: Boolean = true,
    val viewerTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    val viewerLightingBrightness: Float = 1.0f,
    val viewerLightingPreset: LightingPreset = LightingPreset.STUDIO,
    val viewerShadowsEnabled: Boolean = true,
    val viewerLightAzimuthDeg: Float = 38f,
    val viewerLightElevationDeg: Float = 52f,
    val viewerShadowIntensity: Float = 0.65f,
    val viewerCameraSensitivity: Float = 1.0f,
    val viewerSmartGuidesEnabled: Boolean = true,
    val viewerGizmoSize: GizmoSize = GizmoSize.MEDIUM,
    val viewerGizmoToolMode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    val viewerGizmoFlipSensitivity: Float = 1.0f,
    val viewerGizmoRotationSensitivity: Float = 1.0f,
    val viewerGizmoScalingSensitivity: Float = 1.0f,
    val solidWoodStockLengthFt: Int = 0,
    val isSimpleCarpenterMode: Boolean = true,
    val tapeStepMm: Double = 25.4,
    val glassmorphismEnabled: Boolean = true,
    val glassOpacity: Float = DEFAULT_GLASS_OPACITY,
    val glassBlurRadiusDp: Float = DEFAULT_GLASS_BLUR_DP,
    val glassTintPreset: GlassTintPreset = GlassTintPreset.WARM_CREAM,
    val glassBorderEnabled: Boolean = true,
    val glassShadowEnabled: Boolean = true
)

fun EditorUiState.toDesignState(): DesignState = DesignState(
    isLoading = isLoading,
    designEntity = designEntity,
    design = design,
    cuttingResult = cuttingResult,
    costBreakdown = costBreakdown,
    costDelta = costDelta,
    canUndo = canUndo,
    canRedo = canRedo,
    suggestions = suggestions,
    blockedReason = blockedReason,
    linkedClient = linkedClient,
    linkedOrder = linkedOrder,
    advancePaid = advancePaid,
    revisionNoticeNumber = revisionNoticeNumber,
    activeUnit = activeUnit
)

fun EditorUiState.toJoineryState(): JoineryState = JoineryState(
    joineryConnectMode = joineryConnectMode,
    defaultJointType = defaultJointType,
    jointContactToleranceMm = jointContactToleranceMm,
    showJointsInViewer = showJointsInViewer,
    showAdvancedJoints = showAdvancedJoints,
    myWorkshopTools = myWorkshopTools,
    pendingChoolAttachPair = pendingChoolAttachPair,
    previewGhostJoint = previewGhostJoint,
    focusJointRequest = focusJointRequest,
    showJointListSheet = showJointListSheet
)

fun EditorUiState.toSelectionState(): SelectionState = SelectionState(
    selectedPartId = selectedPartId,
    selectedPartIds = selectedPartIds,
    selectedCompartmentId = selectedCompartmentId,
    isMultiSelectMode = isMultiSelectMode,
    isEdgeEditMode = isEdgeEditMode,
    isMovePartMode = isMovePartMode,
    isRotatePartMode = isRotatePartMode,
    isScalePartMode = isScalePartMode,
    isPanMode = isPanMode,
    isTransformGizmoMode = isTransformGizmoMode,
    isTapeMeasureMode = isTapeMeasureMode,
    tapeMeasureAnchorA = tapeMeasureAnchorA,
    tapeMeasureActive = tapeMeasureActive,
    tapeMeasurePointMode = tapeMeasurePointMode,
    pinnedTapeMeasurements = pinnedTapeMeasurements
)

fun EditorUiState.toViewerState(): ViewerState = ViewerState(
    doorsOpen = doorsOpen,
    explodedFactor = explodedFactor,
    showDimensions = showDimensions,
    showAllPartsDimensions = showAllPartsDimensions,
    cameraPreset = cameraPreset,
    focusPartTrigger = focusPartTrigger,
    resetCameraTrigger = resetCameraTrigger,
    cameraPresetTrigger = cameraPresetTrigger,
    isWireframeMode = isWireframeMode,
    viewerShowGrid = viewerShowGrid,
    viewerGridSpacingMm = viewerGridSpacingMm,
    viewerShowAxes = viewerShowAxes,
    viewerTheme = viewerTheme,
    viewerLightingBrightness = viewerLightingBrightness,
    viewerLightingPreset = viewerLightingPreset,
    viewerShadowsEnabled = viewerShadowsEnabled,
    viewerLightAzimuthDeg = viewerLightAzimuthDeg,
    viewerLightElevationDeg = viewerLightElevationDeg,
    viewerShadowIntensity = viewerShadowIntensity,
    viewerCameraSensitivity = viewerCameraSensitivity,
    viewerSmartGuidesEnabled = viewerSmartGuidesEnabled,
    viewerGizmoSize = viewerGizmoSize,
    viewerGizmoToolMode = viewerGizmoToolMode,
    viewerGizmoFlipSensitivity = viewerGizmoFlipSensitivity,
    viewerGizmoRotationSensitivity = viewerGizmoRotationSensitivity,
    viewerGizmoScalingSensitivity = viewerGizmoScalingSensitivity,
    solidWoodStockLengthFt = solidWoodStockLengthFt,
    isSimpleCarpenterMode = isSimpleCarpenterMode,
    tapeStepMm = tapeStepMm,
    glassmorphismEnabled = glassmorphismEnabled,
    glassOpacity = glassOpacity,
    glassBlurRadiusDp = glassBlurRadiusDp,
    glassTintPreset = glassTintPreset,
    glassBorderEnabled = glassBorderEnabled,
    glassShadowEnabled = glassShadowEnabled
)

/** Emits only when [DesignState] changes. */
fun Flow<EditorUiState>.designSlice(): Flow<DesignState> =
    map { it.toDesignState() }.distinctUntilChanged()

/** Emits only when [JoineryState] changes. */
fun Flow<EditorUiState>.joinerySlice(): Flow<JoineryState> =
    map { it.toJoineryState() }.distinctUntilChanged()

/** Emits only when [SelectionState] changes. */
fun Flow<EditorUiState>.selectionSlice(): Flow<SelectionState> =
    map { it.toSelectionState() }.distinctUntilChanged()

/** Emits only when [ViewerState] changes. */
fun Flow<EditorUiState>.viewerSlice(): Flow<ViewerState> =
    map { it.toViewerState() }.distinctUntilChanged()
