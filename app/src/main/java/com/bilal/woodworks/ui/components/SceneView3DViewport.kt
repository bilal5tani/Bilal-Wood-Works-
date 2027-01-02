package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.view.ViewConfiguration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.IsolateMode
import com.bilal.woodworks.domain.calc.IsolateScope
import com.bilal.woodworks.domain.calc.computeIsolatedPartIds
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.SmartGuidesEngine
import com.bilal.woodworks.domain.calc.SmartGuidesResult
import com.bilal.woodworks.domain.calc.SpatialBvh
import com.bilal.woodworks.domain.calc.TapeAnchor
import com.bilal.woodworks.domain.calc.TapeMeasurement
import com.bilal.woodworks.domain.calc.Vec3Mm
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.viewport.ActiveViewportTouchMode
import com.bilal.woodworks.ui.components.viewport.BoxMeters
import com.bilal.woodworks.ui.components.viewport.ChoolNodeBinding
import com.bilal.woodworks.ui.components.viewport.MarqueeSelectionOverlay
import com.bilal.woodworks.ui.components.viewport.MortiseNodeBinding
import com.bilal.woodworks.ui.components.viewport.MoveAxisHandle
import com.bilal.woodworks.ui.components.viewport.PartNodeBinding
import com.bilal.woodworks.ui.components.viewport.ViewportCadDimensionsSection
import com.bilal.woodworks.ui.components.viewport.ViewportEdgeResizerOverlay
import com.bilal.woodworks.ui.components.viewport.ViewportJointMarkersOverlay
import com.bilal.woodworks.ui.components.viewport.ViewportLegacyMoveOverlay
import com.bilal.woodworks.ui.components.viewport.ViewportLegacyRotateOverlay
import com.bilal.woodworks.ui.components.viewport.ViewportTouchEnv
import com.bilal.woodworks.ui.components.viewport.ViewportTouchState
import com.bilal.woodworks.ui.components.viewport.ViewportUniversalGizmoOverlay
import com.bilal.woodworks.ui.components.viewport.ViewportWireframeOverlay
import com.bilal.woodworks.ui.components.viewport.WireframeMaterialSet
import com.bilal.woodworks.ui.components.viewport.WoodCraftCameraManipulator
import com.bilal.woodworks.ui.components.viewport.applyCameraProjectionFov
import com.bilal.woodworks.ui.components.viewport.applyLiveTransformsSnapshot
import com.bilal.woodworks.ui.components.viewport.applyViewportLightingRig
import com.bilal.woodworks.ui.components.viewport.applyViewportSelectionHighlight
import com.bilal.woodworks.ui.components.viewport.bindingToBoundsMm
import com.bilal.woodworks.ui.components.viewport.captureViewportSnapshot
import com.bilal.woodworks.ui.components.viewport.collectViewportMarqueePartIndices
import com.bilal.woodworks.ui.components.viewport.computeViewportFitDistance
import com.bilal.woodworks.ui.components.viewport.computeViewportProductBoundsM
import com.bilal.woodworks.ui.components.viewport.applyOfflineRenderQuality
import com.bilal.woodworks.ui.components.viewport.applyPhotorealisticViewportQuality
import com.bilal.woodworks.ui.components.viewport.buildStudioStageNodes
import com.bilal.woodworks.ui.components.viewport.createViewportStudioEnvironment
import com.bilal.woodworks.ui.components.viewport.restoreInteractiveViewportQuality
import com.bilal.woodworks.ui.components.viewport.handleViewportDoubleTap
import com.bilal.woodworks.ui.components.viewport.handleViewportLongPress
import com.bilal.woodworks.ui.components.viewport.handleViewportSingleTapConfirmed
import com.bilal.woodworks.ui.components.viewport.handleViewportTouchEvent
import com.bilal.woodworks.ui.components.viewport.poseForCameraPreset
import com.bilal.woodworks.ui.components.viewport.rebuildViewportFloorGridAndAxes
import com.bilal.woodworks.ui.components.viewport.rebuildViewportSceneNodes
import com.bilal.woodworks.ui.components.viewport.reblurCachedGlassBackdrop
import com.bilal.woodworks.ui.components.viewport.runLiveGlassBackdropLoop
import com.bilal.woodworks.ui.components.viewport.ensureViewportGhostNodes
import com.bilal.woodworks.ui.components.viewport.syncViewportExplodedAndAssemblyTransforms
import com.bilal.woodworks.ui.components.viewport.syncViewportShadowFlags
import com.bilal.woodworks.ui.components.viewport.SnapshotAnglePreset
import com.bilal.woodworks.ui.components.viewport.SnapshotFrameConfig
import com.bilal.woodworks.ui.components.viewport.computeSnapshotFrameFit
import com.bilal.woodworks.ui.components.viewport.computeSnapshotFrameRect
import com.bilal.woodworks.ui.components.viewport.cropBitmapToNormalizedRect
import com.bilal.woodworks.ui.components.viewport.wireframeThemePalette
import com.bilal.woodworks.ui.theme.LocalGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.google.android.filament.Engine
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.utils.TextureType
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.Scene
import io.github.sceneview.node.LightNode
import io.github.sceneview.node.Node
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.rememberRenderer
import io.github.sceneview.rememberScene
import io.github.sceneview.rememberView
import io.github.sceneview.texture.ImageTexture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.tan

/**
 * Interactive Filament/SceneView 3D viewport rendering every WoodPart from the shared DesignModel.
 * Supports 1-finger orbit, 2-finger pan + pinch zoom, double-tap / button zoom-to-part,
 * Wireframe CAD view, Desktop-style window-edge resize handles, and snapshot capture.
 */
@Composable
fun SceneView3DViewport(
    design: DesignModel,
    engine: Engine,
    rates: Map<String, MaterialRateInfo>,
    selectedPartId: String?,
    selectedPartIds: Set<String> = emptySet(),
    selectedCompartmentId: String?,
    doorsOpen: Boolean,
    explodedFactor: Float,
    assemblyVisiblePartIds: Set<String>? = null,
    assemblyHighlightPartIds: Set<String> = emptySet(),
    showDimensions: Boolean,
    showAllPartsDimensions: Boolean = true,
    cameraPreset: CameraPreset,
    unitSystem: UnitSystem,
    onPartTapped: (String?) -> Unit,
    onEmptySpaceTapped: () -> Unit = {},
    onPartLongPressed: (String) -> Unit = {},
    onEmptySpaceLongPressed: () -> Unit = {},
    onSnapshotReady: ((() -> Unit) -> Unit)? = null,
    onBitmapCaptured: (Bitmap) -> Unit = {},
    isFullScreen: Boolean = false,
    onToggleFullScreen: (() -> Unit)? = null,
    isWireframeMode: Boolean = false,
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJointType: JointType? = null,
    jointContactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    previewGhostJoint: FrameChoolJoint? = null,
    showJointsInViewer: Boolean = false,
    onJointClick: (FrameChoolJoint) -> Unit = {},
    isTransformGizmoMode: Boolean = false,
    isEdgeEditMode: Boolean = false,
    isMovePartMode: Boolean = false,
    isRotatePartMode: Boolean = false,
    isScalePartMode: Boolean = false,
    isPanMode: Boolean = false,
    isMultiSelectMode: Boolean = false,
    isAdditiveMarquee: Boolean = false,
    isTapeMeasureMode: Boolean = false,
    tapeMeasureAnchorA: TapeAnchor? = null,
    tapeMeasureActive: TapeMeasurement? = null,
    pinnedTapeMeasurements: List<TapeMeasurement> = emptyList(),
    onTapeMeasurePartTapped: (partId: String, partName: String, boundsMm: PartBoundsMm, hitWorldMm: Vec3Mm) -> Unit = { _, _, _, _ -> },
    showGrid: Boolean = true,
    gridSpacingMm: Int = 150,
    showAxes: Boolean = true,
    viewportTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    lightingBrightness: Float = 1.0f,
    lightingPreset: LightingPreset = LightingPreset.STUDIO,
    shadowsEnabled: Boolean = true,
    lightAzimuthDeg: Float = 38f,
    lightElevationDeg: Float = 52f,
    shadowIntensity: Float = 0.65f,
    cameraSensitivity: Float = 1.0f,
    smartGuidesEnabled: Boolean = true,
    gizmoSize: GizmoSize = GizmoSize.MEDIUM,
    gizmoFlipSensitivity: Float = 1.0f,
    gizmoRotationSensitivity: Float = 1.0f,
    gizmoScalingSensitivity: Float = 1.0f,
    liveReadoutBottomOffset: Dp = 64.dp,
    viewCubeTopPadding: Dp = 90.dp,
    showViewCubeFull: Boolean = true,
    isolateMode: IsolateMode = IsolateMode.OFF,
    isolateScope: IsolateScope = IsolateScope.SELECTED_AND_CONNECTED,
    focusPartTrigger: Int = 0,
    resetCameraTrigger: Int = 0,
    cameraPresetTrigger: Int = 0,
    onMarqueeSelected: (partIds: Set<String>, additive: Boolean) -> Unit = { _, _ -> },
    onCommitEdgeResize: (
        partId: String?,
        newBoxWidthXMm: Double,
        newBoxHeightYMm: Double,
        newBoxDepthZMm: Double,
        newCenterXMm: Double,
        newCenterYMm: Double,
        newCenterZMm: Double
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCommitUniversalScale: (
        partId: String?,
        newBoxWidthXMm: Double,
        newBoxHeightYMm: Double,
        newBoxDepthZMm: Double,
        newCenterXMm: Double,
        newCenterYMm: Double,
        newCenterZMm: Double
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCommitPartMove: (
        partId: String,
        xMm: Double,
        yMm: Double,
        zMm: Double
    ) -> Unit = { _, _, _, _ -> },
    onCommitPartRotate: (
        partId: String,
        rxDeg: Double,
        ryDeg: Double,
        rzDeg: Double
    ) -> Unit = { _, _, _, _ -> },
    onCommitGroupMove: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit = { _, _, _ -> },
    onCommitGroupRotate: (axis: StudioArrayAxis, deltaDeg: Double, pivotXMm: Double, pivotYMm: Double, pivotZMm: Double) -> Unit = { _, _, _, _, _ -> },
    onCommitGroupScale: (
        oldCenterXMm: Double,
        oldCenterYMm: Double,
        oldCenterZMm: Double,
        oldWidthXMm: Double,
        oldHeightYMm: Double,
        oldDepthZMm: Double,
        newCenterXMm: Double,
        newCenterYMm: Double,
        newCenterZMm: Double,
        newWidthXMm: Double,
        newHeightYMm: Double,
        newDepthZMm: Double
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    isSnapshotSetupMode: Boolean = false,
    snapshotFrameConfig: SnapshotFrameConfig? = null,
    snapshotFitTrigger: Int = 0,
    snapshotZoomTrigger: Int = 0,
    snapshotAnglePreset: SnapshotAnglePreset? = null,
    snapshotAngleTrigger: Int = 0,
    modifier: Modifier = Modifier,
    overlayContent: @Composable BoxScope.() -> Unit = {}
) {
    val openProgress by animateFloatAsState(
        targetValue = if (doorsOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "door_open_anim"
    )

    val modelView = rememberView(engine)
    val studioColorGrading = remember(engine, modelView) {
        applyPhotorealisticViewportQuality(
            engine = engine,
            filamentView = modelView,
            shadowsEnabled = true
        )
    }
    DisposableEffect(engine, studioColorGrading) {
        onDispose {
            studioColorGrading?.let { cg ->
                runCatching { engine.destroyColorGrading(cg) }
            }
        }
    }
    LaunchedEffect(modelView, shadowsEnabled) {
        runCatching {
            modelView.setShadowType(com.google.android.filament.View.ShadowType.PCF)
        }
    }
    val renderer = rememberRenderer(engine)
    val scene = rememberScene(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val mainLightNode = rememberMainLightNode(engine) {
        intensity = 95_000.0f
        lightDirection = resolveKeyLightDirection(38f, 52f)
        isShadowCaster = true
    }
    val fillLightNode = remember(engine) {
        LightNode(engine = engine, type = LightManager.Type.DIRECTIONAL) {
            direction(0.65f, -0.25f, -0.60f)
            color(0.92f, 0.96f, 1.0f)
            intensity(42_000.0f)
            castShadows(false)
        }
    }
    val backLightNode = remember(engine) {
        LightNode(engine = engine, type = LightManager.Type.DIRECTIONAL) {
            direction(0.15f, -0.40f, 0.85f)
            color(1.0f, 0.95f, 0.88f)
            intensity(38_000.0f)
            castShadows(false)
        }
    }

    val maxDimM = remember(design.spec) {
        (maxOf(
            design.spec.overallWidthMm,
            design.spec.overallHeightMm,
            design.spec.overallDepthMm
        ).toFloat() / 1000f).coerceAtLeast(0.3f)
    }

    LaunchedEffect(
        lightingBrightness,
        lightingPreset,
        shadowsEnabled,
        lightAzimuthDeg,
        lightElevationDeg,
        shadowIntensity,
        isWireframeMode,
        maxDimM
    ) {
        applyViewportLightingRig(
            engine = engine,
            mainLightNode = mainLightNode,
            fillLightNode = fillLightNode,
            backLightNode = backLightNode,
            lightingBrightness = lightingBrightness,
            lightingPreset = lightingPreset,
            shadowsEnabled = shadowsEnabled,
            lightAzimuthDeg = lightAzimuthDeg,
            lightElevationDeg = lightElevationDeg,
            shadowIntensity = shadowIntensity,
            isWireframeMode = isWireframeMode
        )
    }

    val studioEnvironment = remember(
        environmentLoader,
        engine,
        viewportTheme,
        lightingBrightness,
        lightingPreset,
        shadowIntensity
    ) {
        createViewportStudioEnvironment(
            environmentLoader = environmentLoader,
            engine = engine,
            viewportTheme = viewportTheme,
            lightingBrightness = lightingBrightness,
            lightingPreset = lightingPreset,
            shadowIntensity = shadowIntensity
        )
    }

    val actualBoundsMm = remember(design.parts) {
        if (design.parts.isEmpty()) null
        else FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)
    }
    val centerTarget = remember(actualBoundsMm, design.spec.overallHeightMm, design.parts.isEmpty()) {
        if (actualBoundsMm != null) {
            val (c, _) = actualBoundsMm
            Float3((c.x / 1000.0).toFloat(), (c.y / 1000.0).toFloat(), (c.z / 1000.0).toFloat())
        } else {
            Float3(0f, if (design.parts.isEmpty()) 0.35f else (design.spec.overallHeightMm / 2000.0).toFloat(), 0f)
        }
    }
    val centerY = centerTarget.y
    val framingMaxDimM = remember(actualBoundsMm, maxDimM) {
        if (actualBoundsMm != null) {
            val (_, dims) = actualBoundsMm
            (maxOf(dims.widthX, dims.heightY, dims.depthZ).toFloat() / 1000f).coerceAtLeast(0.28f)
        } else {
            maxDimM
        }
    }

    val partBindingsRef = remember { arrayOf<List<PartNodeBinding>>(emptyList()) }

    val cameraManipulator = remember {
        WoodCraftCameraManipulator(centerY, framingMaxDimM).apply {
            target = centerTarget
        }
    }

    LaunchedEffect(cameraSensitivity) {
        cameraManipulator.sensitivity = cameraSensitivity.coerceIn(0.5f, 1.8f)
    }

    LaunchedEffect(isPanMode) {
        cameraManipulator.forcePanMode = isPanMode
    }

    val cameraNode = rememberCameraNode(engine) {
        transform = cameraManipulator.getTransform()
    }

    fun isOrtho2dPreset(preset: CameraPreset): Boolean =
        preset == CameraPreset.FRONT ||
            preset == CameraPreset.BACK ||
            preset == CameraPreset.TOP ||
            preset == CameraPreset.BOTTOM ||
            preset == CameraPreset.LEFT ||
            preset == CameraPreset.RIGHT

    var projectedTick by remember { mutableLongStateOf(0L) }
    var usePerspectiveFov by remember {
        mutableStateOf(cameraPreset == CameraPreset.PERSPECTIVE)
    }
    var useTrueOrtho2d by remember {
        mutableStateOf(isOrtho2dPreset(cameraPreset))
    }
    var activeFovDeg by remember {
        mutableDoubleStateOf(
            when {
                cameraPreset == CameraPreset.PERSPECTIVE -> 52.0
                isOrtho2dPreset(cameraPreset) -> 8.0
                else -> 22.0
            }
        )
    }
    LaunchedEffect(cameraPreset) {
        usePerspectiveFov = cameraPreset == CameraPreset.PERSPECTIVE
        useTrueOrtho2d = isOrtho2dPreset(cameraPreset)
        activeFovDeg = when {
            cameraPreset == CameraPreset.PERSPECTIVE -> 52.0
            isOrtho2dPreset(cameraPreset) -> 8.0
            else -> 22.0
        }
    }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    val snapScope = rememberCoroutineScope()
    var snapAnimJob by remember { mutableStateOf<Job?>(null) }
    var fovAnimJob by remember { mutableStateOf<Job?>(null) }

    fun applyProjectionFov(
        fovDeg: Double,
        vpW: Int,
        vpH: Int,
        ortho2d: Boolean = useTrueOrtho2d
    ) {
        applyCameraProjectionFov(cameraManipulator, cameraNode, fovDeg, vpW, vpH, ortho2d)
    }

    fun toggleFovSmoothly(nextPersp: Boolean) {
        fovAnimJob?.cancel()
        useTrueOrtho2d = false
        usePerspectiveFov = nextPersp
        val startFov = activeFovDeg
        val targetFov = if (nextPersp) 52.0 else 22.0
        val startDist = cameraManipulator.distance
        val startHalfTan = tan(Math.toRadians(startFov * 0.5))
        fovAnimJob = snapScope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) {
                val curFov = startFov + (targetFov - startFov) * value.toDouble()
                activeFovDeg = curFov
                val curHalfTan = tan(Math.toRadians(curFov * 0.5)).coerceAtLeast(1e-3)
                cameraManipulator.distance = (startDist * (startHalfTan / curHalfTan).toFloat())
                    .coerceIn(cameraManipulator.minDist, cameraManipulator.maxDist)
                cameraNode.transform = cameraManipulator.getTransform()
                applyProjectionFov(curFov, viewportSize.width, viewportSize.height, ortho2d = false)
                projectedTick++
            }
        }
    }

    fun snapCameraSmooth(
        targetPose: ViewCubeCameraPose,
        resetTargetAndDist: Boolean = false
    ) {
        snapAnimJob?.cancel()
        val startYaw = cameraManipulator.yawRad
        val startPitch = cameraManipulator.pitchRad
        val startRoll = cameraManipulator.rollRad
        val startTarget = cameraManipulator.target
        val startDist = cameraManipulator.distance
        val (goalTarget, goalHalfExtents) = computeViewportProductBoundsM(
            partBindings = partBindingsRef[0],
            actualBoundsMm = actualBoundsMm,
            framingMaxDimM = framingMaxDimM,
            centerTarget = centerTarget
        )
        val goalDist = computeViewportFitDistance(
            cameraManipulator = cameraManipulator,
            pose = targetPose,
            halfExtents = goalHalfExtents,
            fovDeg = activeFovDeg,
            isOrtho2d = useTrueOrtho2d,
            vpWidth = viewportSize.width,
            vpHeight = viewportSize.height,
            fillFraction = if (isFullScreen) 0.66f else 0.58f
        )
        snapAnimJob = snapScope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) {
                val t = value
                cameraManipulator.yawRad = ViewCubeMath.lerpAngle(startYaw, targetPose.yawRad, t)
                cameraManipulator.pitchRad = startPitch + (targetPose.pitchRad - startPitch) * t
                cameraManipulator.rollRad = ViewCubeMath.lerpAngle(startRoll, targetPose.rollRad, t)
                if (resetTargetAndDist) {
                    cameraManipulator.target = Float3(
                        startTarget.x + (goalTarget.x - startTarget.x) * t,
                        startTarget.y + (goalTarget.y - startTarget.y) * t,
                        startTarget.z + (goalTarget.z - startTarget.z) * t
                    )
                    cameraManipulator.distance = startDist + (goalDist - startDist) * t
                }
                cameraNode.transform = cameraManipulator.getTransform()
                projectedTick++
            }
        }
    }

    fun snapToCameraView(
        targetPose: ViewCubeCameraPose,
        targetPerspectiveFov: Boolean,
        resetTargetAndDist: Boolean = true,
        durationMs: Int = 240,
        targetFovOverride: Double? = null,
        targetOrtho2d: Boolean = false
    ) {
        snapAnimJob?.cancel()
        fovAnimJob?.cancel()
        val startYaw = cameraManipulator.yawRad
        val startPitch = cameraManipulator.pitchRad
        val startRoll = cameraManipulator.rollRad
        val startTarget = cameraManipulator.target
        val startDist = cameraManipulator.distance
        val startFov = activeFovDeg
        val targetFov = targetFovOverride ?: if (targetPerspectiveFov) 52.0 else 22.0
        usePerspectiveFov = targetPerspectiveFov
        useTrueOrtho2d = targetOrtho2d

        val (goalTarget, goalHalfExtents) = computeViewportProductBoundsM(
            partBindings = partBindingsRef[0],
            actualBoundsMm = actualBoundsMm,
            framingMaxDimM = framingMaxDimM,
            centerTarget = centerTarget
        )
        val goalDist = if (resetTargetAndDist) {
            computeViewportFitDistance(
                cameraManipulator = cameraManipulator,
                pose = targetPose,
                halfExtents = goalHalfExtents,
                fovDeg = targetFov,
                isOrtho2d = targetOrtho2d,
                vpWidth = viewportSize.width,
                vpHeight = viewportSize.height,
                fillFraction = if (isFullScreen) 0.66f else 0.58f
            )
        } else {
            val startHalfTan = tan(Math.toRadians(startFov * 0.5))
            val targetHalfTan = tan(Math.toRadians(targetFov * 0.5)).coerceAtLeast(1e-3)
            (startDist * (startHalfTan / targetHalfTan).toFloat())
                .coerceIn(cameraManipulator.minDist, cameraManipulator.maxDist)
        }

        snapAnimJob = snapScope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
            ) {
                val t = value
                val curFov = startFov + (targetFov - startFov) * t.toDouble()
                activeFovDeg = curFov
                cameraManipulator.yawRad = ViewCubeMath.lerpAngle(startYaw, targetPose.yawRad, t)
                cameraManipulator.pitchRad = startPitch + (targetPose.pitchRad - startPitch) * t
                cameraManipulator.rollRad = ViewCubeMath.lerpAngle(startRoll, targetPose.rollRad, t)
                if (resetTargetAndDist) {
                    cameraManipulator.target = Float3(
                        startTarget.x + (goalTarget.x - startTarget.x) * t,
                        startTarget.y + (goalTarget.y - startTarget.y) * t,
                        startTarget.z + (goalTarget.z - startTarget.z) * t
                    )
                }
                cameraManipulator.distance = startDist + (goalDist - startDist) * t
                cameraNode.transform = cameraManipulator.getTransform()
                applyProjectionFov(
                    fovDeg = curFov,
                    vpW = viewportSize.width,
                    vpH = viewportSize.height,
                    ortho2d = targetOrtho2d
                )
                projectedTick++
            }
        }
    }

    var lastLoadedDesignId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cameraPreset, cameraPresetTrigger, resetCameraTrigger, design.id) {
        val is2dOrthoView = isOrtho2dPreset(cameraPreset)
        if (lastLoadedDesignId != design.id) {
            snapAnimJob?.cancel()
            fovAnimJob?.cancel()
            cameraManipulator.resetToPreset(cameraPreset, framingMaxDimM, centerTarget, use2dOrtho = is2dOrthoView)
            useTrueOrtho2d = is2dOrthoView
            activeFovDeg = when {
                is2dOrthoView -> 8.0
                cameraPreset == CameraPreset.PERSPECTIVE -> 52.0
                else -> 22.0
            }
            val fitFill = if (isFullScreen) 0.66f else 0.58f
            if (viewportSize.width > 10 && viewportSize.height > 10) {
                val (goalTarget, goalHalfExtents) = computeViewportProductBoundsM(
                    partBindings = partBindingsRef[0],
                    actualBoundsMm = actualBoundsMm,
                    framingMaxDimM = framingMaxDimM,
                    centerTarget = centerTarget
                )
                cameraManipulator.target = goalTarget
                cameraManipulator.distance = computeViewportFitDistance(
                    cameraManipulator = cameraManipulator,
                    pose = poseForCameraPreset(cameraPreset),
                    halfExtents = goalHalfExtents,
                    fovDeg = activeFovDeg,
                    isOrtho2d = is2dOrthoView,
                    vpWidth = viewportSize.width,
                    vpHeight = viewportSize.height,
                    fillFraction = fitFill
                )
            }
            applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = is2dOrthoView)
            cameraNode.transform = cameraManipulator.getTransform()
            projectedTick++
            lastLoadedDesignId = design.id
        } else {
            snapToCameraView(
                targetPose = poseForCameraPreset(cameraPreset),
                targetPerspectiveFov = (cameraPreset == CameraPreset.PERSPECTIVE),
                resetTargetAndDist = true,
                durationMs = 320,
                targetFovOverride = if (is2dOrthoView) 8.0 else null,
                targetOrtho2d = is2dOrthoView
            )
        }
    }

    val effectiveSelectedIds = remember(selectedPartId, selectedPartIds) {
        if (selectedPartIds.isNotEmpty()) selectedPartIds else setOfNotNull(selectedPartId)
    }

    LaunchedEffect(focusPartTrigger) {
        if (focusPartTrigger > 0 && effectiveSelectedIds.isNotEmpty()) {
            val targets = design.parts.filter { it.id in effectiveSelectedIds }
            if (targets.size > 1) {
                FreeDesignEngine.computeGroupBoundingBoxMm(targets)?.let { (gCenter, gDims) ->
                    cameraManipulator.focusOnBox(
                        Float3((gCenter.x / 1000.0).toFloat(), (gCenter.y / 1000.0).toFloat(), (gCenter.z / 1000.0).toFloat()),
                        maxOf((gDims.widthX / 1000.0).toFloat(), (gDims.heightY / 1000.0).toFloat(), (gDims.depthZ / 1000.0).toFloat()).coerceAtLeast(0.24f)
                    )
                    cameraNode.transform = cameraManipulator.getTransform()
                    applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = useTrueOrtho2d)
                    projectedTick++
                }
            } else {
                val part = targets.firstOrNull()
                if (part != null) {
                    val bbox = FreeDesignEngine.resolveBoundingDimsMm(part)
                    val bw = (bbox.widthX / 1000.0).toFloat()
                    val bh = (bbox.heightY / 1000.0).toFloat()
                    val bd = (bbox.depthZ / 1000.0).toFloat()
                    val center = Float3(
                        (part.positionMm.x / 1000.0).toFloat(),
                        (part.positionMm.y / 1000.0).toFloat(),
                        (part.positionMm.z / 1000.0).toFloat()
                    )
                    cameraManipulator.focusOnBox(center, maxOf(bw, bh, bd).coerceAtLeast(0.18f))
                    cameraNode.transform = cameraManipulator.getTransform()
                    applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = useTrueOrtho2d)
                    projectedTick++
                }
            }
        }
    }

    val currentOnPartTapped by rememberUpdatedState(onPartTapped)
    val currentOnEmptySpaceTapped by rememberUpdatedState(onEmptySpaceTapped)
    val currentOnPartLongPressed by rememberUpdatedState(onPartLongPressed)
    val currentOnEmptySpaceLongPressed by rememberUpdatedState(onEmptySpaceLongPressed)
    val hapticFeedback = LocalHapticFeedback.current
    val currentOnSnapshotReady by rememberUpdatedState(onSnapshotReady)
    val currentOnBitmapCaptured by rememberUpdatedState(onBitmapCaptured)
    val currentIsSnapshotSetupMode by rememberUpdatedState(isSnapshotSetupMode)
    val currentSnapshotFrameConfig by rememberUpdatedState(snapshotFrameConfig)
    val currentSnapViewportSize by rememberUpdatedState(viewportSize)
    val currentOnMarqueeSelected by rememberUpdatedState(onMarqueeSelected)
    val currentOnCommitEdgeResize by rememberUpdatedState(onCommitEdgeResize)
    val currentOnCommitUniversalScale by rememberUpdatedState(onCommitUniversalScale)
    val currentOnCommitPartMove by rememberUpdatedState(onCommitPartMove)
    val currentOnCommitPartRotate by rememberUpdatedState(onCommitPartRotate)
    val currentOnCommitGroupMove by rememberUpdatedState(onCommitGroupMove)
    val currentOnCommitGroupRotate by rememberUpdatedState(onCommitGroupRotate)
    val currentOnCommitGroupScale by rememberUpdatedState(onCommitGroupScale)

    val childNodes = rememberNodes {
        add(fillLightNode)
        add(backLightNode)
    }

    val wirePalette = remember(viewportTheme) { wireframeThemePalette(viewportTheme) }
    val wireMatsByTheme = remember(materialLoader) { mutableMapOf<ViewportTheme, WireframeMaterialSet>() }
    val wireMats = remember(materialLoader, viewportTheme) {
        wireMatsByTheme.getOrPut(viewportTheme) {
            val p = wireframeThemePalette(viewportTheme)
            WireframeMaterialSet(
                selected = materialLoader.createColorInstance(p.selectedEdge, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                comp = materialLoader.createColorInstance(p.compEdge, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                default = materialLoader.createColorInstance(p.defaultEdge, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolSelected = materialLoader.createColorInstance(p.choolSelected, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolMortise = materialLoader.createColorInstance(p.choolMortise, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolHalfLap = materialLoader.createColorInstance(p.choolHalfLap, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolDovetail = materialLoader.createColorInstance(p.choolDovetail, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolDado = materialLoader.createColorInstance(p.choolDado, metallic = 0f, roughness = 0.9f, reflectance = 0.1f),
                choolShoulder = materialLoader.createColorInstance(p.choolShoulder, metallic = 0f, roughness = 0.9f, reflectance = 0.1f)
            )
        }
    }
    val axisXMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFFEF4444), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val axisYMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF16A34A), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val axisZMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF2563EB), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val tenonEdgeMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF4A2E1B), metallic = 0f, roughness = 0.9f, reflectance = 0.05f)
    }
    val mortisePocketMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF1F120A), metallic = 0f, roughness = 0.96f, reflectance = 0.0f)
    }
    val mortiseRimMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF9A653A), metallic = 0f, roughness = 0.85f, reflectance = 0.1f)
    }

    val selectionGlowPair = remember(engine, materialLoader) {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            eraseColor(0xFFF59E0B.toInt())
        }
        val tex = runCatching {
            ImageTexture.Builder()
                .bitmap(bmp, TextureType.COLOR)
                .build(engine)
        }.getOrNull()
        bmp.recycle()
        val mat = if (tex != null) materialLoader.createImageInstance(tex) else wireMats.selected
        tex to mat
    }
    val selectionHighlightMat = selectionGlowPair.second

    val gridNodes = remember { mutableListOf<Node>() }
    val partNodesMap = remember { mutableMapOf<Node, String>() }
    val extraPartNodes = remember { mutableListOf<Node>() }
    val activePartMaterials = remember { mutableListOf<MaterialInstance>() }
    val cachedFinishTextures = remember { mutableMapOf<String, Texture>() }
    val activeDecalNodes = remember { mutableListOf<Node>() }
    val activeDecalTextures = remember { mutableListOf<Texture>() }
    val activeDecalMaterials = remember { mutableListOf<MaterialInstance>() }
    var partBindings by remember { mutableStateOf<List<PartNodeBinding>>(emptyList()) }
    var partBvh by remember { mutableStateOf<SpatialBvh?>(null) }
    var choolBindings by remember { mutableStateOf<List<ChoolNodeBinding>>(emptyList()) }
    var mortiseBindings by remember { mutableStateOf<List<MortiseNodeBinding>>(emptyList()) }
    var hardwareBindings by remember { mutableStateOf<List<HardwareNodeBinding>>(emptyList()) }
    var leafBoundsState by remember { mutableStateOf<Map<String, Pair<Float, Float>>>(emptyMap()) }

    val choolJoints by produceState<List<FrameChoolJoint>>(
        initialValue = emptyList(),
        design.parts,
        design.choolJointAssignments,
        design.spec is ProductSpec.CustomSpec,
        joineryConnectMode,
        defaultJointType,
        jointContactToleranceMm,
        previewGhostJoint
    ) {
        val base = withContext(Dispatchers.Default) {
            FrameJoineryEngine.extractFrameJoints(
                design = design,
                connectMode = joineryConnectMode,
                defaultJointType = defaultJointType,
                contactToleranceMm = jointContactToleranceMm
            )
        }
        value = if (previewGhostJoint != null) base + previewGhostJoint else base
    }

    var activeFloorShadow by remember { mutableStateOf<ProjectedFloorShadow?>(null) }

    DisposableEffect(engine, materialLoader) {
        onDispose {
            activeFloorShadow?.let { sh ->
                runCatching { sh.node.destroy() }
                runCatching { materialLoader.destroyMaterialInstance(sh.material) }
                runCatching { engine.destroyTexture(sh.texture) }
            }
            activeFloorShadow = null
            activePartMaterials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
            activePartMaterials.clear()
            cachedFinishTextures.values.forEach { t -> runCatching { engine.destroyTexture(t) } }
            cachedFinishTextures.clear()
            activeDecalNodes.forEach { n -> runCatching { n.destroy() } }
            activeDecalNodes.clear()
            activeDecalMaterials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
            activeDecalMaterials.clear()
            activeDecalTextures.forEach { t -> runCatching { engine.destroyTexture(t) } }
            activeDecalTextures.clear()
            selectionGlowPair.first?.let { tex ->
                runCatching { materialLoader.destroyMaterialInstance(selectionGlowPair.second) }
                runCatching { engine.destroyTexture(tex) }
            }
            wireMatsByTheme.values.forEach { set ->
                set.all().forEach { mat -> runCatching { materialLoader.destroyMaterialInstance(mat) } }
            }
            wireMatsByTheme.clear()
        }
    }

    LaunchedEffect(
        design.parts,
        shadowsEnabled,
        lightAzimuthDeg,
        lightElevationDeg,
        shadowIntensity,
        lightingPreset,
        viewportTheme,
        isWireframeMode
    ) {
        activeFloorShadow?.let { prev ->
            childNodes.remove(prev.node)
            runCatching { prev.node.destroy() }
            runCatching { materialLoader.destroyMaterialInstance(prev.material) }
            runCatching { engine.destroyTexture(prev.texture) }
        }
        activeFloorShadow = null

        if (shadowsEnabled && !isWireframeMode && design.parts.isNotEmpty()) {
            val built = buildProjectedFloorShadow(
                engine = engine,
                materialLoader = materialLoader,
                parts = design.parts,
                azimuthDeg = lightAzimuthDeg,
                elevationDeg = lightElevationDeg,
                shadowIntensity = shadowIntensity,
                preset = lightingPreset,
                viewportTheme = viewportTheme
            )
            if (built != null) {
                activeFloorShadow = built
                childNodes.add(built.node)
            }
        }
    }

    LaunchedEffect(partBindings, shadowsEnabled, isWireframeMode) {
        syncViewportShadowFlags(engine, partBindings, shadowsEnabled, isWireframeMode)
    }

    LaunchedEffect(showGrid, gridSpacingMm, showAxes, viewportTheme, maxDimM, isWireframeMode) {
        rebuildViewportFloorGridAndAxes(
            engine = engine,
            materialLoader = materialLoader,
            childNodes = childNodes,
            gridNodes = gridNodes,
            showGrid = showGrid,
            gridSpacingMm = gridSpacingMm,
            showAxes = showAxes,
            viewportTheme = viewportTheme,
            maxDimM = maxDimM,
            isWireframeMode = isWireframeMode,
            wirePalette = wirePalette,
            axisXMat = axisXMat,
            axisYMat = axisYMat,
            axisZMat = axisZMat
        )
    }

    LaunchedEffect(design.parts, design.hardwareAttachments, rates, isWireframeMode, choolJoints, viewportTheme) {
        val result = rebuildViewportSceneNodes(
            engine = engine,
            materialLoader = materialLoader,
            design = design,
            rates = rates,
            isWireframeMode = isWireframeMode,
            choolJoints = choolJoints,
            centerY = centerY,
            openProgress = openProgress,
            explodedFactor = explodedFactor,
            childNodes = childNodes,
            partNodesMap = partNodesMap,
            extraPartNodes = extraPartNodes,
            activePartMaterials = activePartMaterials,
            cachedFinishTextures = cachedFinishTextures,
            wireMats = wireMats,
            tenonEdgeMat = tenonEdgeMat,
            mortisePocketMat = mortisePocketMat,
            mortiseRimMat = mortiseRimMat
        )
        leafBoundsState = result.leafBounds
        partBindingsRef[0] = result.partBindings
        partBindings = result.partBindings
        partBvh = result.partBvh
        choolBindings = result.choolBindings
        mortiseBindings = result.mortiseBindings
        hardwareBindings = result.hardwareBindings
    }

    LaunchedEffect(partBindings, choolBindings, mortiseBindings, effectiveSelectedIds, selectedCompartmentId, isWireframeMode, viewportTheme) {
        applyViewportSelectionHighlight(
            engine = engine,
            partBindings = partBindings,
            choolBindings = choolBindings,
            mortiseBindings = mortiseBindings,
            effectiveSelectedIds = effectiveSelectedIds,
            selectedCompartmentId = selectedCompartmentId,
            isWireframeMode = isWireframeMode,
            childNodes = childNodes,
            partNodesMap = partNodesMap,
            extraPartNodes = extraPartNodes,
            selectionHighlightMat = selectionHighlightMat,
            wireMats = wireMats,
            tenonEdgeMat = tenonEdgeMat,
            mortiseRimMat = mortiseRimMat
        )
    }

    LaunchedEffect(partBindings) {
        if (activeDecalNodes.isNotEmpty()) {
            childNodes.removeAll(activeDecalNodes.toSet())
            activeDecalNodes.forEach { n ->
                partNodesMap.remove(n)
                runCatching { n.destroy() }
            }
            activeDecalNodes.clear()
        }
        if (activeDecalMaterials.isNotEmpty()) {
            activeDecalMaterials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
            activeDecalMaterials.clear()
        }
        if (activeDecalTextures.isNotEmpty()) {
            activeDecalTextures.forEach { t -> runCatching { engine.destroyTexture(t) } }
            activeDecalTextures.clear()
        }
        partBindings.forEach { it.decalNodes = emptyList() }
    }

    val isolatedPartIds = remember(isolateMode, isolateScope, effectiveSelectedIds, design.parts, choolJoints) {
        computeIsolatedPartIds(
            isolateMode = isolateMode,
            isolateScope = isolateScope,
            selectedIds = effectiveSelectedIds,
            parts = design.parts,
            choolJoints = choolJoints
        )
    }

    LaunchedEffect(
        partBindings,
        choolBindings,
        mortiseBindings,
        hardwareBindings,
        leafBoundsState,
        openProgress,
        explodedFactor,
        assemblyVisiblePartIds,
        assemblyHighlightPartIds,
        isolateMode,
        isolatedPartIds,
        isWireframeMode,
        centerY
    ) {
        if (isolateMode == IsolateMode.GHOST_OTHERS && partBindings.isNotEmpty()) {
            ensureViewportGhostNodes(
                engine = engine,
                partBindings = partBindings,
                childNodes = childNodes,
                extraPartNodes = extraPartNodes,
                wireDefaultMat = wireMats.default
            )
        }
        syncViewportExplodedAndAssemblyTransforms(
            partBindings = partBindings,
            choolBindings = choolBindings,
            mortiseBindings = mortiseBindings,
            hardwareBindings = hardwareBindings,
            leafBoundsState = leafBoundsState,
            openProgress = openProgress,
            explodedFactor = explodedFactor,
            assemblyVisiblePartIds = assemblyVisiblePartIds,
            assemblyHighlightPartIds = assemblyHighlightPartIds,
            isWireframeMode = isWireframeMode,
            centerY = centerY,
            partBvh = partBvh,
            isolateMode = isolateMode,
            isolatedPartIds = isolatedPartIds
        )
        if (isWireframeMode) {
            projectedTick++
        }
    }

    val rootView = LocalView.current

    // Live framing & centering inside the active Snapshot Setup viewfinder rectangle
    LaunchedEffect(
        isSnapshotSetupMode,
        snapshotFitTrigger,
        snapshotAngleTrigger,
        snapshotFrameConfig?.aspectRatio
    ) {
        val cfg = snapshotFrameConfig ?: return@LaunchedEffect
        if (!isSnapshotSetupMode) return@LaunchedEffect
        if (viewportSize.width <= 10 || viewportSize.height <= 10) return@LaunchedEffect

        snapAnimJob?.cancel()
        fovAnimJob?.cancel()

        val targetPose = if (snapshotAnglePreset != null && snapshotAngleTrigger > 0) {
            poseForCameraPreset(snapshotAnglePreset.cameraPreset)
        } else {
            ViewCubeCameraPose(cameraManipulator.yawRad, cameraManipulator.pitchRad, 0f)
        }
        val targetOrtho2d = if (snapshotAnglePreset != null && snapshotAngleTrigger > 0) {
            snapshotAnglePreset.isOrtho2d
        } else {
            useTrueOrtho2d
        }
        val targetFov = if (snapshotAnglePreset != null && snapshotAngleTrigger > 0) {
            when {
                snapshotAnglePreset.isOrtho2d -> 8.0
                snapshotAnglePreset.cameraPreset == CameraPreset.PERSPECTIVE -> 52.0
                else -> 22.0
            }
        } else {
            activeFovDeg
        }
        if (snapshotAnglePreset != null && snapshotAngleTrigger > 0) {
            usePerspectiveFov = snapshotAnglePreset.cameraPreset == CameraPreset.PERSPECTIVE
            useTrueOrtho2d = targetOrtho2d
        }

        val (prodCenter, prodHalfExtents) = computeViewportProductBoundsM(
            partBindings = partBindingsRef[0],
            actualBoundsMm = actualBoundsMm,
            framingMaxDimM = framingMaxDimM,
            centerTarget = centerTarget
        )
        val frameRect = computeSnapshotFrameRect(
            vpW = viewportSize.width.toFloat(),
            vpH = viewportSize.height.toFloat(),
            aspectRatio = cfg.aspectRatio,
            insetTopPx = cfg.insetTopPx,
            insetBottomPx = cfg.insetBottomPx,
            insetSidePx = cfg.insetSidePx
        )
        val fit = computeSnapshotFrameFit(
            pose = targetPose,
            productCenterM = prodCenter,
            halfExtentsM = prodHalfExtents,
            fovDeg = targetFov,
            isOrtho2d = targetOrtho2d,
            vpW = viewportSize.width.toFloat(),
            vpH = viewportSize.height.toFloat(),
            frameRect = frameRect,
            fillFraction = cfg.fillFraction,
            maxDistM = cameraManipulator.maxDist
        )
        cameraManipulator.maxDist = maxOf(cameraManipulator.maxDist, fit.distanceM * 1.25f)

        val startYaw = cameraManipulator.yawRad
        val startPitch = cameraManipulator.pitchRad
        val startTarget = cameraManipulator.target
        val startDist = cameraManipulator.distance
        val startFov = activeFovDeg
        val steps = 10
        for (i in 1..steps) {
            val rawT = i.toFloat() / steps.toFloat()
            val t = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
            cameraManipulator.yawRad = ViewCubeMath.lerpAngle(startYaw, targetPose.yawRad, t)
            cameraManipulator.pitchRad = startPitch + (targetPose.pitchRad - startPitch) * t
            cameraManipulator.rollRad = 0f
            cameraManipulator.target = Float3(
                startTarget.x + (fit.targetM.x - startTarget.x) * t,
                startTarget.y + (fit.targetM.y - startTarget.y) * t,
                startTarget.z + (fit.targetM.z - startTarget.z) * t
            )
            cameraManipulator.distance = startDist + (fit.distanceM - startDist) * t
            activeFovDeg = startFov + (targetFov - startFov) * t.toDouble()
            applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = targetOrtho2d)
            cameraNode.transform = cameraManipulator.getTransform()
            projectedTick++
            kotlinx.coroutines.delay(16L)
        }
    }

    // Immediate zero-lag distance update while dragging the Frame Fill slider
    LaunchedEffect(snapshotZoomTrigger) {
        val cfg = currentSnapshotFrameConfig ?: return@LaunchedEffect
        if (!currentIsSnapshotSetupMode || snapshotZoomTrigger <= 0) return@LaunchedEffect
        if (viewportSize.width <= 10 || viewportSize.height <= 10) return@LaunchedEffect
        snapAnimJob?.cancel()
        val (prodCenter, prodHalfExtents) = computeViewportProductBoundsM(
            partBindings = partBindingsRef[0],
            actualBoundsMm = actualBoundsMm,
            framingMaxDimM = framingMaxDimM,
            centerTarget = centerTarget
        )
        val frameRect = computeSnapshotFrameRect(
            vpW = viewportSize.width.toFloat(),
            vpH = viewportSize.height.toFloat(),
            aspectRatio = cfg.aspectRatio,
            insetTopPx = cfg.insetTopPx,
            insetBottomPx = cfg.insetBottomPx,
            insetSidePx = cfg.insetSidePx
        )
        val currentPose = ViewCubeCameraPose(cameraManipulator.yawRad, cameraManipulator.pitchRad, 0f)
        val fit = computeSnapshotFrameFit(
            pose = currentPose,
            productCenterM = prodCenter,
            halfExtentsM = prodHalfExtents,
            fovDeg = activeFovDeg,
            isOrtho2d = useTrueOrtho2d,
            vpW = viewportSize.width.toFloat(),
            vpH = viewportSize.height.toFloat(),
            frameRect = frameRect,
            fillFraction = cfg.fillFraction,
            maxDistM = cameraManipulator.maxDist
        )
        cameraManipulator.maxDist = maxOf(cameraManipulator.maxDist, fit.distanceM * 1.25f)
        cameraManipulator.distance = fit.distanceM
        cameraManipulator.target = fit.targetM
        applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = useTrueOrtho2d)
        cameraNode.transform = cameraManipulator.getTransform()
        projectedTick++
    }

    LaunchedEffect(design, rates, viewportTheme, maxDimM, isWireframeMode, shadowsEnabled, actualBoundsMm) {
        currentOnSnapshotReady?.invoke {
            snapScope.launch {
                val activeCropNorm = if (currentIsSnapshotSetupMode && currentSnapshotFrameConfig != null) {
                    val cfg = currentSnapshotFrameConfig!!
                    val vp = currentSnapViewportSize
                    if (vp.width > 10 && vp.height > 10) {
                        computeSnapshotFrameRect(
                            vpW = vp.width.toFloat(),
                            vpH = vp.height.toFloat(),
                            aspectRatio = cfg.aspectRatio,
                            insetTopPx = cfg.insetTopPx,
                            insetBottomPx = cfg.insetBottomPx,
                            insetSidePx = cfg.insetSidePx
                        ).toNormalized(vp.width.toFloat(), vp.height.toFloat())
                    } else null
                } else null
                val savedGridNodes = gridNodes.toList()
                val stageBounds = actualBoundsMm
                val stageCenterX = stageBounds?.let { (it.first.x / 1000.0).toFloat() } ?: 0f
                val stageCenterZ = stageBounds?.let { (it.first.z / 1000.0).toFloat() } ?: 0f
                val stageMinZ = stageBounds?.let { ((it.first.z - it.second.depthZ * 0.5) / 1000.0).toFloat() } ?: (-maxDimM * 0.4f)
                val stageMinY = stageBounds?.let { ((it.first.y - it.second.heightY * 0.5) / 1000.0).toFloat() } ?: 0f
                val keepFloorGridInShot = currentIsSnapshotSetupMode && currentSnapshotFrameConfig?.showFloorGrid == true
                val tempStage = if (!isWireframeMode && !keepFloorGridInShot) {
                    runCatching {
                        buildStudioStageNodes(
                            engine = engine,
                            materialLoader = materialLoader,
                            viewportTheme = viewportTheme,
                            maxDimM = maxDimM,
                            centerX = stageCenterX,
                            centerZ = stageCenterZ,
                            minZ = stageMinZ,
                            minY = stageMinY.coerceAtMost(0f)
                        )
                    }.getOrNull()
                } else {
                    null
                }
                if (!keepFloorGridInShot && savedGridNodes.isNotEmpty()) {
                    childNodes.removeAll(savedGridNodes.toSet())
                }
                if (tempStage != null) {
                    childNodes.addAll(tempStage.nodes)
                    applyOfflineRenderQuality(modelView, shadowsEnabled)
                }
                kotlinx.coroutines.delay(200L)
                var restored = false
                fun restoreViewportHelpers() {
                    if (restored) return
                    restored = true
                    if (tempStage != null) {
                        restoreInteractiveViewportQuality(modelView, shadowsEnabled)
                        childNodes.removeAll(tempStage.nodes.toSet())
                        tempStage.destroy(engine, materialLoader)
                    }
                    if (!keepFloorGridInShot && savedGridNodes.isNotEmpty()) {
                        savedGridNodes.forEach { n ->
                            if (n in gridNodes && n !in childNodes) {
                                childNodes.add(n)
                            }
                        }
                    }
                }
                try {
                    captureViewportSnapshot(rootView, design, rates) { bmp ->
                        restoreViewportHelpers()
                        val cropped = cropBitmapToNormalizedRect(bmp, activeCropNorm)
                        currentOnBitmapCaptured(cropped)
                    }
                } catch (t: Throwable) {
                    restoreViewportHelpers()
                    throw t
                }
            }
        }
    }

    val liveGlassBackdrop = LocalGlassBackdropState.current

    // 3D viewer overlays now use a crisp static translucent frosted tint instead of live PixelCopy blur
    // so there is zero frame lag and lower battery drain.
    LaunchedEffect(liveGlassBackdrop) {
        liveGlassBackdrop?.clear()
    }

    val isCustomDesign = design.spec is ProductSpec.CustomSpec
    val selectedPartsList = remember(design.parts, effectiveSelectedIds) {
        design.parts.filter { it.id in effectiveSelectedIds }
    }
    val selectedSinglePart = remember(selectedPartsList) {
        if (selectedPartsList.size == 1) selectedPartsList.first() else null
    }
    val selectedPartForResize = remember(design, selectedPartsList, isCustomDesign) {
        if (isCustomDesign && selectedPartsList.size == 1) selectedPartsList.first() else null
    }
    val activeGizmoMode = when {
        isTransformGizmoMode -> GizmoToolMode.ALL_IN_ONE
        isMovePartMode -> GizmoToolMode.MOVE_ONLY
        isRotatePartMode -> GizmoToolMode.ROTATE_ONLY
        isScalePartMode -> GizmoToolMode.SCALE_ONLY
        else -> null
    }
    val singleTargetForBox = if (activeGizmoMode != null || isEdgeEditMode) {
        selectedSinglePart
    } else {
        selectedPartForResize
    }

    val baseEditBox = remember(design.spec, selectedPartsList, singleTargetForBox) {
        when {
            selectedPartsList.size > 1 -> {
                val gb = FreeDesignEngine.computeGroupBoundingBoxMm(selectedPartsList)
                if (gb != null) {
                    val (c, d) = gb
                    val cx = (c.x / 1000.0).toFloat()
                    val cy = (c.y / 1000.0).toFloat()
                    val cz = (c.z / 1000.0).toFloat()
                    val bw = (d.widthX / 1000.0).toFloat()
                    val bh = (d.heightY / 1000.0).toFloat()
                    val bd = (d.depthZ / 1000.0).toFloat()
                    BoxMeters(cx - bw / 2f, cx + bw / 2f, cy - bh / 2f, cy + bh / 2f, cz - bd / 2f, cz + bd / 2f)
                } else {
                    val hw = (design.spec.overallWidthMm / 2000.0).toFloat()
                    val h = (design.spec.overallHeightMm / 1000.0).toFloat()
                    val hd = (design.spec.overallDepthMm / 2000.0).toFloat()
                    BoxMeters(-hw, hw, 0f, h, -hd, hd)
                }
            }
            singleTargetForBox != null -> {
                val bbox = FreeDesignEngine.resolveBoundingDimsMm(singleTargetForBox)
                val bw = (bbox.widthX / 1000.0).toFloat()
                val bh = (bbox.heightY / 1000.0).toFloat()
                val bd = (bbox.depthZ / 1000.0).toFloat()
                val cx = (singleTargetForBox.positionMm.x / 1000.0).toFloat()
                val cy = (singleTargetForBox.positionMm.y / 1000.0).toFloat()
                val cz = (singleTargetForBox.positionMm.z / 1000.0).toFloat()
                BoxMeters(
                    minX = cx - bw / 2f, maxX = cx + bw / 2f,
                    minY = cy - bh / 2f, maxY = cy + bh / 2f,
                    minZ = cz - bd / 2f, maxZ = cz + bd / 2f
                )
            }
            else -> {
                val hw = (design.spec.overallWidthMm / 2000.0).toFloat()
                val h = (design.spec.overallHeightMm / 1000.0).toFloat()
                val hd = (design.spec.overallDepthMm / 2000.0).toFloat()
                BoxMeters(-hw, hw, 0f, h, -hd, hd)
            }
        }
    }

    // Stable MutableState holders: touchEnv is remembered once, so keying remember(...) here would
    // orphan the delegates captured by touchEnv setters whenever selection or baseEditBox changes.
    var activeResizerHandle by remember { mutableStateOf<BoundingBoxResizerHandle?>(null) }
    var uniformResizerCorner by remember { mutableStateOf(true) }
    var previewBox by remember { mutableStateOf(baseEditBox) }
    var activeSmartGuides by remember { mutableStateOf<SmartGuidesResult?>(null) }
    var lastSmartGuideHapticSig by remember { mutableStateOf("") }
    var activeMoveHandle by remember { mutableStateOf<MoveAxisHandle?>(null) }
    var activeUniversalHandle by remember { mutableStateOf<UniversalGizmoHandle?>(null) }
    var movePreviewOffsetM by remember { mutableStateOf(Float3(0f, 0f, 0f)) }
    var activeRotAxis by remember { mutableStateOf<StudioArrayAxis?>(null) }
    var rotatePreviewTilt by remember { mutableStateOf<RotationDeg?>(null) }
    var groupRotatePreview by remember { mutableStateOf<Pair<StudioArrayAxis, Double>?>(null) }
    var activeRotateProtractor by remember { mutableStateOf<RotateProtractorState?>(null) }
    LaunchedEffect(baseEditBox, isEdgeEditMode, activeGizmoMode) {
        previewBox = baseEditBox
    }
    LaunchedEffect(baseEditBox, activeGizmoMode) {
        movePreviewOffsetM = Float3(0f, 0f, 0f)
    }
    LaunchedEffect(effectiveSelectedIds, isEdgeEditMode, activeGizmoMode) {
        activeSmartGuides = null
    }
    LaunchedEffect(effectiveSelectedIds, isMovePartMode) {
        activeMoveHandle = null
    }
    LaunchedEffect(effectiveSelectedIds, activeGizmoMode) {
        activeUniversalHandle = null
        groupRotatePreview = null
        activeRotateProtractor = null
    }
    LaunchedEffect(effectiveSelectedIds, isRotatePartMode) {
        activeRotAxis = null
    }
    LaunchedEffect(selectedSinglePart?.id, selectedSinglePart?.tiltRotationDeg, activeGizmoMode) {
        rotatePreviewTilt = null
    }
    val marqueeStartState = remember { mutableStateOf<Offset?>(null) }
    val marqueeEndState = remember { mutableStateOf<Offset?>(null) }

    var lastFittedFullScreen by remember { mutableStateOf<Boolean?>(null) }
    var lastFittedDesignId by remember { mutableStateOf<String?>(null) }
    var lastFittedVpW by remember { mutableStateOf(0) }
    var lastFittedVpH by remember { mutableStateOf(0) }
    LaunchedEffect(viewportSize.width, viewportSize.height, isFullScreen, design.id) {
        applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = useTrueOrtho2d)
        val hasValidSize = viewportSize.width > 10 && viewportSize.height > 10
        val sizeChangedMeaningfully = kotlin.math.abs(viewportSize.width - lastFittedVpW) > 40 ||
            kotlin.math.abs(viewportSize.height - lastFittedVpH) > 40
        if (hasValidSize && (lastFittedDesignId != design.id || lastFittedFullScreen != isFullScreen || sizeChangedMeaningfully)) {
            val (goalTarget, goalHalfExtents) = computeViewportProductBoundsM(
                partBindings = partBindingsRef[0],
                actualBoundsMm = actualBoundsMm,
                framingMaxDimM = framingMaxDimM,
                centerTarget = centerTarget
            )
            val currentPose = ViewCubeCameraPose(
                yawRad = cameraManipulator.yawRad,
                pitchRad = cameraManipulator.pitchRad,
                rollRad = cameraManipulator.rollRad
            )
            cameraManipulator.target = goalTarget
            cameraManipulator.distance = computeViewportFitDistance(
                cameraManipulator = cameraManipulator,
                pose = currentPose,
                halfExtents = goalHalfExtents,
                fovDeg = activeFovDeg,
                isOrtho2d = useTrueOrtho2d,
                vpWidth = viewportSize.width,
                vpHeight = viewportSize.height,
                fillFraction = if (isFullScreen) 0.66f else 0.58f
            )
            cameraNode.transform = cameraManipulator.getTransform()
            applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = useTrueOrtho2d)
            projectedTick++
            lastFittedDesignId = design.id
            lastFittedFullScreen = isFullScreen
            lastFittedVpW = viewportSize.width
            lastFittedVpH = viewportSize.height
        }
    }

    val currentChoolBindings by rememberUpdatedState(choolBindings)
    val currentMortiseBindings by rememberUpdatedState(mortiseBindings)
    val currentHardwareBindings by rememberUpdatedState(hardwareBindings)
    val currentLeafBounds by rememberUpdatedState(leafBoundsState)
    val currentOpenProgress by rememberUpdatedState(openProgress)
    val currentExplodedFactor by rememberUpdatedState(explodedFactor)
    val currentEffectiveSelectedIds by rememberUpdatedState(effectiveSelectedIds)

    LaunchedEffect(
        partBindings,
        choolBindings,
        mortiseBindings,
        hardwareBindings,
        effectiveSelectedIds,
        selectedPartsList,
        movePreviewOffsetM,
        rotatePreviewTilt,
        groupRotatePreview,
        isEdgeEditMode,
        activeGizmoMode,
        activeResizerHandle,
        activeUniversalHandle,
        previewBox,
        baseEditBox,
        leafBoundsState,
        openProgress,
        explodedFactor,
        isWireframeMode,
        centerY
    ) {
        val isScalingLive = (isEdgeEditMode && activeResizerHandle != null) ||
            (activeGizmoMode != null && activeUniversalHandle?.isScale == true && selectedPartsList.isNotEmpty())
        applyLiveTransformsSnapshot(
            bindings = partBindings,
            cBindings = choolBindings,
            mBindings = mortiseBindings,
            selIds = effectiveSelectedIds,
            selPartsCount = selectedPartsList.size,
            baseBox = baseEditBox,
            livePreviewBox = previewBox,
            liveMoveOffset = movePreviewOffsetM,
            liveRotateTilt = rotatePreviewTilt,
            liveGroupRotate = groupRotatePreview,
            isScalingLive = isScalingLive,
            centerYVal = centerY,
            openProg = openProgress,
            explodedFac = explodedFactor,
            leafBoundsVal = leafBoundsState,
            wireframe = isWireframeMode,
            hBindings = hardwareBindings,
            partBvh = partBvh
        )
        if (isWireframeMode || showDimensions) {
            projectedTick++
        }
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val touchSlopPx = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(10f) }
    val edgeHitRadiusPx = with(density) { 30.dp.toPx() }
    val moveHitRadiusPx = with(density) { 32.dp.toPx() }
    val rotRingHitRadiusPx = with(density) { 22.dp.toPx() }
    val gizmoMarginPx = with(density) { 42.dp.toPx() }
    val jointHitRadiusPx = with(density) { 28.dp.toPx() }

    val stationaryBoundsMm = remember(design.parts, effectiveSelectedIds) {
        SmartGuidesEngine.buildStationaryBounds(design.parts, effectiveSelectedIds)
    }
    val currentStationaryBoundsMm by rememberUpdatedState(stationaryBoundsMm)
    val currentSmartGuidesEnabled by rememberUpdatedState(smartGuidesEnabled)
    val customSpecForSnap = design.spec as? ProductSpec.CustomSpec
    val currentSnapGridMm by rememberUpdatedState(
        if (customSpecForSnap?.snapEnabled == true) customSpecForSnap.snapGridMm else 0.0
    )
    val currentGizmoSize by rememberUpdatedState(gizmoSize)
    val currentGizmoFlipSensitivity by rememberUpdatedState(gizmoFlipSensitivity)
    val currentGizmoRotationSensitivity by rememberUpdatedState(gizmoRotationSensitivity)
    val currentGizmoScalingSensitivity by rememberUpdatedState(gizmoScalingSensitivity)
    val currentUniformResizerCorner by rememberUpdatedState(uniformResizerCorner)
    val currentIsTransformGizmoMode by rememberUpdatedState(isTransformGizmoMode)
    val currentIsEdgeEditMode by rememberUpdatedState(isEdgeEditMode)
    val currentIsMovePartMode by rememberUpdatedState(isMovePartMode)
    val currentIsRotatePartMode by rememberUpdatedState(isRotatePartMode)
    val currentIsScalePartMode by rememberUpdatedState(isScalePartMode)
    val currentIsPanMode by rememberUpdatedState(isPanMode)
    val currentIsMultiSelectMode by rememberUpdatedState(isMultiSelectMode)
    val currentIsAdditiveMarquee by rememberUpdatedState(isAdditiveMarquee)
    val currentIsTapeMeasureMode by rememberUpdatedState(isTapeMeasureMode)
    val currentPinnedTapeMeasurements by rememberUpdatedState(pinnedTapeMeasurements)
    val currentOnTapeMeasurePartTapped by rememberUpdatedState(onTapeMeasurePartTapped)
    val currentIsWireframeMode by rememberUpdatedState(isWireframeMode)
    val currentShowJointsInViewer by rememberUpdatedState(showJointsInViewer)
    val currentOnJointClick by rememberUpdatedState(onJointClick)
    val currentShowDimensions by rememberUpdatedState(showDimensions)
    val currentSelectedPart by rememberUpdatedState(singleTargetForBox)
    val currentSelectedPartsList by rememberUpdatedState(selectedPartsList)
    val currentBaseEditBox by rememberUpdatedState(baseEditBox)
    val currentPreviewBox by rememberUpdatedState(previewBox)
    val currentMoveOffset by rememberUpdatedState(movePreviewOffsetM)
    val currentRotatePreviewTilt by rememberUpdatedState(rotatePreviewTilt)
    val currentGroupRotatePreview by rememberUpdatedState(groupRotatePreview)
    val currentViewportSize by rememberUpdatedState(viewportSize)
    val currentPartBindings by rememberUpdatedState(partBindings)
    val currentPartBvh by rememberUpdatedState(partBvh)
    val currentActiveFovDeg by rememberUpdatedState(activeFovDeg)
    val currentUseTrueOrtho2d by rememberUpdatedState(useTrueOrtho2d)
    val currentCenterY by rememberUpdatedState(centerY)

    val touchState = remember { ViewportTouchState() }
    LaunchedEffect(isMultiSelectMode) {
        if (!isMultiSelectMode && touchState.mode != ActiveViewportTouchMode.MARQUEE_BOX) {
            marqueeStartState.value = null
            marqueeEndState.value = null
        }
    }

    fun projectWorldToPx(worldPos: Float3): Offset? {
        val vpW = currentViewportSize.width.toFloat()
        val vpH = currentViewportSize.height.toFloat()
        if (vpW <= 10f || vpH <= 10f) return null
        return try {
            val uv = cameraNode.worldToView(worldPos)
            val sx = uv.x * vpW
            val sy = (1f - uv.y) * vpH
            if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
        } catch (_: Throwable) {
            null
        }
    }

    fun collectMarqueePartIndices(pA: Offset, pB: Offset): List<Int> =
        collectViewportMarqueePartIndices(
            pA = pA,
            pB = pB,
            bindings = currentPartBindings,
            partBvh = currentPartBvh,
            cameraNode = cameraNode,
            vpW = currentViewportSize.width.toFloat(),
            vpH = currentViewportSize.height.toFloat(),
            projectWorldToPx = ::projectWorldToPx
        )

    val touchEnv = remember(cameraManipulator, cameraNode, hapticFeedback) {
        ViewportTouchEnv(
            touchState = touchState,
            cameraManipulator = cameraManipulator,
            cameraNode = cameraNode,
            hapticFeedback = hapticFeedback,
            touchSlopPx = touchSlopPx,
            edgeHitRadiusPx = edgeHitRadiusPx,
            moveHitRadiusPx = moveHitRadiusPx,
            rotRingHitRadiusPx = rotRingHitRadiusPx,
            gizmoMarginPx = gizmoMarginPx,
            jointHitRadiusPx = jointHitRadiusPx,
            marqueeStartState = marqueeStartState,
            marqueeEndState = marqueeEndState,
            getViewportSize = { currentViewportSize },
            getSelectedPart = { currentSelectedPart },
            getSelectedPartsList = { currentSelectedPartsList },
            getBaseEditBox = { currentBaseEditBox },
            getPreviewBox = { previewBox },
            getMoveOffset = { movePreviewOffsetM },
            getRotatePreviewTilt = { rotatePreviewTilt },
            getGroupRotatePreview = { groupRotatePreview },
            getGizmoSize = { currentGizmoSize },
            getGizmoFlipSensitivity = { currentGizmoFlipSensitivity },
            getGizmoRotationSensitivity = { currentGizmoRotationSensitivity },
            getGizmoScalingSensitivity = { currentGizmoScalingSensitivity },
            getUniformResizerCorner = { currentUniformResizerCorner },
            getActiveFovDeg = { activeFovDeg },
            getUseTrueOrtho2d = { useTrueOrtho2d },
            getSmartGuidesEnabled = { currentSmartGuidesEnabled },
            getStationaryBoundsMm = { currentStationaryBoundsMm },
            getSnapGridMm = { currentSnapGridMm },
            getIsTransformGizmoMode = { currentIsTransformGizmoMode },
            getIsEdgeEditMode = { currentIsEdgeEditMode },
            getIsMovePartMode = { currentIsMovePartMode },
            getIsRotatePartMode = { currentIsRotatePartMode },
            getIsScalePartMode = { currentIsScalePartMode },
            getIsPanMode = { currentIsPanMode },
            getIsMultiSelectMode = { currentIsMultiSelectMode },
            getIsAdditiveMarquee = { currentIsAdditiveMarquee },
            getIsTapeMeasureMode = { currentIsTapeMeasureMode },
            getIsWireframeMode = { currentIsWireframeMode },
            getShowJointsInViewer = { currentShowJointsInViewer },
            getPartBindings = { currentPartBindings },
            getPartBvh = { currentPartBvh },
            getChoolBindings = { currentChoolBindings },
            getMortiseBindings = { currentMortiseBindings },
            getHardwareBindings = { currentHardwareBindings },
            getEffectiveSelectedIds = { currentEffectiveSelectedIds },
            getCenterY = { currentCenterY },
            getOpenProgress = { currentOpenProgress },
            getExplodedFactor = { currentExplodedFactor },
            getLeafBounds = { currentLeafBounds },
            getLastSmartGuideHapticSig = { lastSmartGuideHapticSig },
            setLastSmartGuideHapticSig = { lastSmartGuideHapticSig = it },
            setActiveResizerHandle = { activeResizerHandle = it },
            setActiveSmartGuides = { activeSmartGuides = it },
            setActiveMoveHandle = { activeMoveHandle = it },
            setActiveUniversalHandle = { activeUniversalHandle = it },
            setActiveRotAxis = { activeRotAxis = it },
            setActiveRotateProtractor = { activeRotateProtractor = it },
            setPreviewBox = { previewBox = it },
            setMovePreviewOffsetM = { movePreviewOffsetM = it },
            setRotatePreviewTilt = { rotatePreviewTilt = it },
            setGroupRotatePreview = { groupRotatePreview = it },
            cancelSnapAnim = { snapAnimJob?.cancel() },
            bumpProjectedTick = { projectedTick++ },
            projectWorldToPx = ::projectWorldToPx,
            collectMarqueePartIndices = ::collectMarqueePartIndices,
            applyProjectionFov = { fov, w, h, ortho -> applyProjectionFov(fov, w, h, ortho) },
            snapCameraSmooth = { pose, reset -> snapCameraSmooth(pose, reset) },
            onPartTapped = { currentOnPartTapped(it) },
            onEmptySpaceTapped = { currentOnEmptySpaceTapped() },
            onPartLongPressed = { currentOnPartLongPressed(it) },
            onEmptySpaceLongPressed = { currentOnEmptySpaceLongPressed() },
            onTapeMeasurePartTapped = { id, name, bounds, hit -> currentOnTapeMeasurePartTapped(id, name, bounds, hit) },
            onJointClick = { currentOnJointClick(it) },
            onMarqueeSelected = { ids, additive -> currentOnMarqueeSelected(ids, additive) },
            onCommitEdgeResize = { id, w, h, d, cx, cy, cz -> currentOnCommitEdgeResize(id, w, h, d, cx, cy, cz) },
            onCommitUniversalScale = { id, w, h, d, cx, cy, cz -> currentOnCommitUniversalScale(id, w, h, d, cx, cy, cz) },
            onCommitPartMove = { id, x, y, z -> currentOnCommitPartMove(id, x, y, z) },
            onCommitPartRotate = { id, rx, ry, rz -> currentOnCommitPartRotate(id, rx, ry, rz) },
            onCommitGroupMove = { dx, dy, dz -> currentOnCommitGroupMove(dx, dy, dz) },
            onCommitGroupRotate = { axis, deg, px, py, pz -> currentOnCommitGroupRotate(axis, deg, px, py, pz) },
            onCommitGroupScale = { ocx, ocy, ocz, ow, oh, od, ncx, ncy, ncz, nw, nh, nd ->
                currentOnCommitGroupScale(ocx, ocy, ocz, ow, oh, od, ncx, ncy, ncz, nw, nh, nd)
            }
        )
    }

    val cornerShape = if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { viewportSize = it }
            .clip(cornerShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (isFullScreen) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), cornerShape)
            )
    ) {
        Scene(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInRoot()
                    if (liveGlassBackdrop != null && rect != liveGlassBackdrop.surfaceBoundsInRoot) {
                        liveGlassBackdrop.surfaceBoundsInRoot = rect
                    }
                },
            engine = engine,
            materialLoader = materialLoader,
            environmentLoader = environmentLoader,
            view = modelView,
            renderer = renderer,
            scene = scene,
            mainLightNode = mainLightNode,
            cameraNode = cameraNode,
            cameraManipulator = cameraManipulator,
            environment = studioEnvironment,
            childNodes = childNodes,
            onFrame = { _ ->
                if (currentShowDimensions || currentIsTransformGizmoMode || currentIsEdgeEditMode || currentIsWireframeMode || currentIsMovePartMode || currentIsRotatePartMode || currentIsTapeMeasureMode || currentPinnedTapeMeasurements.isNotEmpty()) {
                    val t = cameraManipulator.target
                    val d = cameraManipulator.distance
                    val yaw = cameraManipulator.yawRad
                    val pitch = cameraManipulator.pitchRad
                    val op = currentOpenProgress
                    val changed = touchState.lastFrameCamTargetX != t.x ||
                        touchState.lastFrameCamTargetY != t.y ||
                        touchState.lastFrameCamTargetZ != t.z ||
                        touchState.lastFrameCamDist != d ||
                        touchState.lastFrameCamYaw != yaw ||
                        touchState.lastFrameCamPitch != pitch ||
                        abs(touchState.lastFrameOpenProg - op) > 0.001f
                    if (changed) {
                        touchState.lastFrameCamTargetX = t.x
                        touchState.lastFrameCamTargetY = t.y
                        touchState.lastFrameCamTargetZ = t.z
                        touchState.lastFrameCamDist = d
                        touchState.lastFrameCamYaw = yaw
                        touchState.lastFrameCamPitch = pitch
                        touchState.lastFrameOpenProg = op
                        projectedTick++
                    }
                }
            },
            onTouchEvent = { event, _ -> handleViewportTouchEvent(event, touchEnv) },
            onGestureListener = rememberOnGestureListener(
                onLongPress = { motionEvent, _ ->
                    if (!currentIsSnapshotSetupMode) handleViewportLongPress(motionEvent, touchEnv)
                },
                onSingleTapConfirmed = { motionEvent, _ ->
                    if (!currentIsSnapshotSetupMode) handleViewportSingleTapConfirmed(motionEvent, touchEnv)
                },
                onDoubleTap = { motionEvent, _ ->
                    if (!currentIsSnapshotSetupMode) handleViewportDoubleTap(motionEvent, touchEnv)
                }
            )
        )

        if (showDimensions && partBindings.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportCadDimensionsSection(
                design = design,
                selectedPartsList = selectedPartsList,
                partBindings = partBindings,
                effectiveSelectedIds = effectiveSelectedIds,
                previewBox = previewBox,
                baseEditBox = baseEditBox,
                movePreviewOffsetM = movePreviewOffsetM,
                activeResizerHandle = activeResizerHandle,
                activeUniversalHandle = activeUniversalHandle,
                isEdgeEditMode = isEdgeEditMode,
                activeGizmoMode = activeGizmoMode,
                showDimensions = showDimensions,
                showAllPartsDimensions = showAllPartsDimensions,
                isOrtho2d = useTrueOrtho2d,
                cameraViewDir = cameraManipulator.basis().forwardToEye.let {
                    Float3(it.x, it.y, it.z)
                },
                viewportSize = viewportSize,
                projectedTick = projectedTick,
                unitSystem = unitSystem,
                viewportTheme = viewportTheme,
                projectWorldToPx = ::projectWorldToPx
            )
        }

        if (isEdgeEditMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportEdgeResizerOverlay(
                activeResizerHandle = activeResizerHandle,
                previewBox = previewBox,
                baseEditBox = baseEditBox,
                projectedTick = projectedTick,
                cameraManipulator = cameraManipulator,
                selectedPartsList = selectedPartsList,
                unitSystem = unitSystem,
                uniformResizerCorner = uniformResizerCorner,
                onToggleUniformResizerCorner = { uniformResizerCorner = !uniformResizerCorner },
                liveReadoutBottomOffset = liveReadoutBottomOffset,
                projectWorldToPx = ::projectWorldToPx
            )
        } else if (false && isMovePartMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportLegacyMoveOverlay(
                viewportSize = viewportSize,
                baseEditBox = baseEditBox,
                movePreviewOffsetM = movePreviewOffsetM,
                cameraManipulator = cameraManipulator,
                gizmoSize = gizmoSize,
                gizmoFlipSensitivity = gizmoFlipSensitivity,
                gizmoMarginPx = gizmoMarginPx,
                activeFovDeg = activeFovDeg,
                projectedTick = projectedTick,
                touchState = touchState,
                activeMoveHandle = activeMoveHandle,
                selectedPartsList = selectedPartsList,
                unitSystem = unitSystem,
                liveReadoutBottomOffset = liveReadoutBottomOffset,
                projectWorldToPx = ::projectWorldToPx
            )
        } else if (false && isRotatePartMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportLegacyRotateOverlay(
                baseEditBox = baseEditBox,
                gizmoSize = gizmoSize,
                projectedTick = projectedTick,
                selectedPartsList = selectedPartsList,
                selectedPartForResize = selectedPartForResize,
                rotatePreviewTilt = rotatePreviewTilt,
                groupRotatePreview = groupRotatePreview,
                activeRotAxis = activeRotAxis,
                activeRotateProtractor = activeRotateProtractor,
                liveReadoutBottomOffset = liveReadoutBottomOffset,
                projectWorldToPx = ::projectWorldToPx
            )
        } else if (activeGizmoMode != null && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportUniversalGizmoOverlay(
                activeGizmoMode = activeGizmoMode,
                activeUniversalHandle = activeUniversalHandle,
                previewBox = previewBox,
                baseEditBox = baseEditBox,
                movePreviewOffsetM = movePreviewOffsetM,
                cameraManipulator = cameraManipulator,
                viewportSize = viewportSize,
                gizmoSize = gizmoSize,
                activeFovDeg = activeFovDeg,
                projectedTick = projectedTick,
                gizmoMarginPx = gizmoMarginPx,
                gizmoFlipSensitivity = gizmoFlipSensitivity,
                touchState = touchState,
                activeRotateProtractor = activeRotateProtractor,
                selectedPartsList = selectedPartsList,
                unitSystem = unitSystem,
                rotatePreviewTilt = rotatePreviewTilt,
                groupRotatePreview = groupRotatePreview,
                liveReadoutBottomOffset = liveReadoutBottomOffset,
                projectWorldToPx = ::projectWorldToPx
            )
        }

        if (smartGuidesEnabled) {
            SmartGuidesOverlay(
                guidesResult = activeSmartGuides,
                unitSystem = unitSystem,
                viewportSize = viewportSize,
                frameTick = projectedTick,
                project = ::projectWorldToPx
            )
        }

        if (isTapeMeasureMode || pinnedTapeMeasurements.isNotEmpty()) {
            val liveBoundsById = remember(partBindings) {
                partBindings.associate { it.part.id to bindingToBoundsMm(it) }
            }
            val liveNamesById = remember(partBindings) {
                partBindings.associate { it.part.id to it.part.name }
            }
            TapeMeasureCanvasOverlay(
                isTapeMeasureMode = isTapeMeasureMode,
                anchorA = tapeMeasureAnchorA,
                activeMeasurement = tapeMeasureActive,
                pinnedMeasurements = pinnedTapeMeasurements,
                boundsByPartId = liveBoundsById,
                namesByPartId = liveNamesById,
                unitSystem = unitSystem,
                viewportSize = viewportSize,
                frameTick = projectedTick,
                project = ::projectWorldToPx
            )
        }

        MarqueeSelectionOverlay(
            isMultiSelectMode = isMultiSelectMode || marqueeStartState.value != null,
            startState = marqueeStartState,
            endState = marqueeEndState,
            bindings = partBindings,
            liveReadoutBottomOffset = liveReadoutBottomOffset,
            project = ::projectWorldToPx,
            collectHitIndices = ::collectMarqueePartIndices
        )

        if (isWireframeMode && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportWireframeOverlay(
                viewportSize = viewportSize,
                projectedTick = projectedTick,
                cameraNode = cameraNode,
                partBindings = partBindings,
                choolBindings = choolBindings,
                mortiseBindings = mortiseBindings,
                selectedPartId = selectedPartId,
                effectiveSelectedIds = effectiveSelectedIds,
                selectedCompartmentId = selectedCompartmentId,
                wirePalette = wirePalette,
                unitSystem = unitSystem
            )
        }

        if (showJointsInViewer && choolBindings.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            ViewportJointMarkersOverlay(
                viewportSize = viewportSize,
                projectedTick = projectedTick,
                cameraNode = cameraNode,
                choolBindings = choolBindings,
                effectiveSelectedIds = effectiveSelectedIds,
                viewportTheme = viewportTheme,
                isWireframeMode = isWireframeMode,
                wirePalette = wirePalette
            )
        }

        if (!isSnapshotSetupMode && viewportSize.width > 10 && viewportSize.height > 10) {
            @Suppress("UNUSED_VARIABLE")
            val tickRead = projectedTick
            val isCompactViewCube = with(density) { viewportSize.height.toDp() < 360.dp }
            ViewCubeOverlay(
                yawRad = cameraManipulator.yawRad,
                pitchRad = cameraManipulator.pitchRad,
                rollRad = cameraManipulator.rollRad,
                isPerspectiveFov = usePerspectiveFov,
                viewportTheme = viewportTheme,
                compactMode = isCompactViewCube,
                showOnlyHomeButton = !showViewCubeFull,
                onSnapPose = { targetPose ->
                    snapCameraSmooth(targetPose, resetTargetAndDist = false)
                },
                onResetHome = {
                    snapToCameraView(
                        targetPose = ViewCubeCameraPose(
                            ViewCubeMath.HOME_YAW_RAD,
                            ViewCubeMath.HOME_PITCH_RAD,
                            ViewCubeMath.HOME_ROLL_RAD
                        ),
                        targetPerspectiveFov = usePerspectiveFov,
                        resetTargetAndDist = true,
                        targetOrtho2d = false
                    )
                },
                onOrbitDelta = { dx, dy ->
                    snapAnimJob?.cancel()
                    if (useTrueOrtho2d) {
                        useTrueOrtho2d = false
                        applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = false)
                    }
                    cameraManipulator.orbitByScreenDelta(dx, dy)
                    cameraNode.transform = cameraManipulator.getTransform()
                    projectedTick++
                },
                onTogglePerspectiveFov = {
                    toggleFovSmoothly(!usePerspectiveFov)
                },
                onSelectCameraFace = { face ->
                    snapToCameraView(
                        targetPose = ViewCubeMath.poseForFace(face),
                        targetPerspectiveFov = false,
                        resetTargetAndDist = true,
                        targetFovOverride = 8.0,
                        targetOrtho2d = true
                    )
                },
                onSelectProjectionMode = { wantPersp ->
                    val aligned = ViewCubeMath.detectAlignedFace(
                        ViewCubeCameraPose(
                            cameraManipulator.yawRad,
                            cameraManipulator.pitchRad,
                            cameraManipulator.rollRad
                        )
                    )
                    if (wantPersp && aligned != null) {
                        snapToCameraView(
                            targetPose = ViewCubeCameraPose(
                                ViewCubeMath.HOME_YAW_RAD,
                                ViewCubeMath.HOME_PITCH_RAD,
                                ViewCubeMath.HOME_ROLL_RAD
                            ),
                            targetPerspectiveFov = true,
                            resetTargetAndDist = true
                        )
                    } else if (!wantPersp && aligned != null) {
                        snapToCameraView(
                            targetPose = ViewCubeCameraPose(
                                ViewCubeMath.HOME_YAW_RAD,
                                ViewCubeMath.HOME_PITCH_RAD,
                                ViewCubeMath.HOME_ROLL_RAD
                            ),
                            targetPerspectiveFov = false,
                            resetTargetAndDist = true
                        )
                    } else {
                        toggleFovSmoothly(wantPersp)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = viewCubeTopPadding, end = 6.dp)
            )
        }

        overlayContent()
    }
}
