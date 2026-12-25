package com.bilal.woodworks.ui.ar

import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.ui.components.BuiltFurnitureModel
import com.bilal.woodworks.ui.components.FurnitureModelBuilder
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.LightEstimate
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.SphereNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import androidx.compose.ui.graphics.Color
import com.google.android.filament.MaterialInstance
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Controller exposed to [ArScreen] so UI buttons ("Place design here", "Snap to wall", rotate step buttons)
 * can act on the active AR session & anchor without leaking ARCore types into the ViewModel.
 */
class ArSceneController internal constructor() {
    internal var placeAtCenterAction: (() -> Boolean)? = null
    internal var snapToWallAction: ((Double) -> Boolean)? = null
    internal var rotateByDeltaAction: ((Float) -> Unit)? = null
    internal var measureTapAtCenterAction: (() -> ArPointMm?)? = null

    fun placeAtCenter(): Boolean = placeAtCenterAction?.invoke() ?: false
    fun snapToNearestWall(gapMm: Double): Boolean = snapToWallAction?.invoke(gapMm) ?: false
    fun rotateByDelta(deltaDeg: Float) {
        rotateByDeltaAction?.invoke(deltaDeg)
    }
    fun hitTestCenterPoint(): ArPointMm? = measureTapAtCenterAction?.invoke()
}

@Composable
fun rememberArSceneController(): ArSceneController = remember { ArSceneController() }

/**
 * Live ARSceneView powered by SceneView 2.3.0 + ARCore.
 * - Detects horizontal (floor) and vertical (wall) planes.
 * - Places [design] at exact 1:1 physical scale using [FurnitureModelBuilder] (NO pinch-to-scale!).
 * - Supports 1-finger drag on floor plane, 2-finger twist Y rotation, and tap to select/deselect.
 * - Never rebuilds furniture nodes per frame; animates doors/drawers in place.
 */
@Composable
fun ArSceneViewport(
    design: DesignModel,
    ratesMap: Map<String, MaterialRateInfo>,
    arState: ArUiState,
    controller: ArSceneController,
    onScanUpdated: (progress: Float, hasFloor: Boolean, hasWall: Boolean) -> Unit,
    onTrackingError: (ArSessionError) -> Unit,
    onModelPlaced: () -> Unit,
    onToggleModelSelected: () -> Unit,
    onMeasurePointTapped: (ArPointMm) -> Unit = {},
    onLiveDistancePreview: (Double?) -> Unit = {},
    onStatusToast: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = rememberEngine()
    val materialLoader = rememberMaterialLoader(engine)
    val modelLoader = rememberModelLoader(engine)
    val cameraNode = rememberARCameraNode(engine)
    val childNodes = rememberNodes()

    var currentSession by remember { mutableStateOf<Session?>(null) }
    var currentFrame by remember { mutableStateOf<Frame?>(null) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var anchorNode by remember { mutableStateOf<AnchorNode?>(null) }
    var builtModel by remember { mutableStateOf<BuiltFurnitureModel?>(null) }
    var modelYawDeg by remember { mutableFloatStateOf(0f) }
    var localOffsetX by remember { mutableFloatStateOf(0f) }
    var localOffsetZ by remember { mutableFloatStateOf(0f) }

    val openProgress by animateFloatAsState(
        targetValue = if (arState.doorsOpenInAr) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "ar_doors_open"
    )

    val latestState by rememberUpdatedState(arState)
    val latestOnScanUpdated by rememberUpdatedState(onScanUpdated)
    val latestOnTrackingError by rememberUpdatedState(onTrackingError)
    val latestOnModelPlaced by rememberUpdatedState(onModelPlaced)
    val latestOnMeasurePointTapped by rememberUpdatedState(onMeasurePointTapped)
    val latestOnLiveDistancePreview by rememberUpdatedState(onLiveDistancePreview)

    // 3D measurement markers & line nodes anchored in world space
    val measureRootNode = remember { Node(engine) }
    val measureMarkerMat = remember {
        materialLoader.createColorInstance(
            color = Color(0xFFE8A33DL),
            metallic = 0.2f,
            roughness = 0.35f,
            reflectance = 0.5f
        )
    }
    var measureVisualNodes by remember { mutableStateOf<List<Node>>(emptyList()) }
    LaunchedEffect(Unit) {
        childNodes.add(measureRootNode)
    }
    LaunchedEffect(arState.activeMeasurePoints, arState.step) {
        measureVisualNodes.forEach { n ->
            measureRootNode.removeChildNode(n)
            runCatching { n.destroy() }
        }
        val pts = if (arState.step == ArStep.Measuring) arState.activeMeasurePoints else emptyList()
        val created = mutableListOf<Node>()
        pts.forEach { pt ->
            val sphere = SphereNode(
                engine = engine,
                radius = 0.016f,
                materialInstance = measureMarkerMat
            ).apply {
                position = Position(pt.xM, pt.yM, pt.zM)
            }
            measureRootNode.addChildNode(sphere)
            created.add(sphere)
        }
        if (pts.size == 2) {
            val a = pts[0]
            val b = pts[1]
            val dx = b.xM - a.xM
            val dy = b.yM - a.yM
            val dz = b.zM - a.zM
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist > 0.01f) {
                val line = CubeNode(
                    engine = engine,
                    size = Size(0.006f, 0.006f, dist),
                    materialInstance = measureMarkerMat
                ).apply {
                    position = Position((a.xM + b.xM) * 0.5f, (a.yM + b.yM) * 0.5f, (a.zM + b.zM) * 0.5f)
                    val dirX = dx / dist
                    val dirY = dy / dist
                    val dirZ = dz / dist
                    val yaw = Math.toDegrees(atan2(dirX.toDouble(), dirZ.toDouble())).toFloat()
                    val pitch = -Math.toDegrees(kotlin.math.asin(dirY.toDouble().coerceIn(-1.0, 1.0))).toFloat()
                    rotation = Rotation(pitch, yaw, 0f)
                }
                measureRootNode.addChildNode(line)
                created.add(line)
            }
        }
        measureVisualNodes = created
    }

    // Keep track of last reported scan values to avoid flooding Compose state every frame
    val lastReport = remember { floatArrayOf(-1f, -1f, -1f) }
    val lastError = remember { arrayOf(ArSessionError.NONE) }

    // Helper: create/replace the AR anchor + attach the 1:1 furniture model
    fun replaceAnchor(newAnchor: Anchor, yawDeg: Float = modelYawDeg) {
        val prevAnchor = anchorNode
        if (prevAnchor != null) {
            builtModel?.rootNode?.let { prevAnchor.removeChildNode(it) }
            childNodes.remove(prevAnchor)
            runCatching { prevAnchor.anchor.detach() }
            runCatching { prevAnchor.destroy() }
        }
        val nextAnchorNode = AnchorNode(engine = engine, anchor = newAnchor)
        val model = builtModel ?: FurnitureModelBuilder.buildForAr(
            engine = engine,
            materialLoader = materialLoader,
            design = design,
            rates = ratesMap,
            openProgress = openProgress,
            selected = latestState.isModelSelected
        ).also { builtModel = it }

        localOffsetX = 0f
        localOffsetZ = 0f
        modelYawDeg = yawDeg
        model.rootNode.position = Position(0f, 0f, 0f)
        model.rootNode.rotation = Rotation(0f, yawDeg, 0f)
        nextAnchorNode.addChildNode(model.rootNode)
        childNodes.add(nextAnchorNode)
        anchorNode = nextAnchorNode
        latestOnModelPlaced()
    }

    // Rebuild furniture model ONLY when design parts, finishes/rates, or hardware change (never per frame)
    LaunchedEffect(design.parts, design.hardwareAttachments, ratesMap) {
        val activeAnchor = anchorNode ?: return@LaunchedEffect
        val oldModel = builtModel
        val freshModel = FurnitureModelBuilder.buildForAr(
            engine = engine,
            materialLoader = materialLoader,
            design = design,
            rates = ratesMap,
            openProgress = openProgress,
            selected = latestState.isModelSelected
        )
        freshModel.rootNode.position = Position(localOffsetX, 0f, localOffsetZ)
        freshModel.rootNode.rotation = Rotation(0f, modelYawDeg, 0f)
        if (oldModel != null) {
            activeAnchor.removeChildNode(oldModel.rootNode)
            oldModel.destroy(engine, materialLoader)
        }
        activeAnchor.addChildNode(freshModel.rootNode)
        builtModel = freshModel
    }

    // Animate doors/drawers in place without reallocating any nodes
    LaunchedEffect(openProgress, builtModel) {
        builtModel?.updateAnimations(openProgress = openProgress)
    }

    // Toggle selection visuals (dashed ring + rotate handle)
    LaunchedEffect(arState.isModelSelected, builtModel) {
        builtModel?.setSelected(arState.isModelSelected)
    }

    // Wire controller callbacks for UI buttons
    DisposableEffect(controller, currentSession, currentFrame, viewportSize) {
        controller.placeAtCenterAction = {
            val frame = currentFrame
            if (frame != null && viewportSize.width > 0 && viewportSize.height > 0) {
                val cx = viewportSize.width / 2f
                val cy = viewportSize.height / 2f
                val hit = frame.hitTest(cx, cy).firstOrNull { hr ->
                    val trackable = hr.trackable
                    trackable is Plane &&
                        trackable.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                        trackable.isPoseInPolygon(hr.hitPose)
                }
                if (hit != null) {
                    replaceAnchor(hit.createAnchor(), yawDeg = computeFacingCameraYaw(hit.hitPose, frame))
                    true
                } else {
                    false
                }
            } else {
                false
            }
        }

        controller.rotateByDeltaAction = { delta ->
            modelYawDeg = (modelYawDeg + delta) % 360f
            builtModel?.rootNode?.rotation = Rotation(0f, modelYawDeg, 0f)
        }

        controller.snapToWallAction = { gapMm ->
            val session = currentSession
            val model = builtModel
            val currentNode = anchorNode
            if (session != null && model != null && currentNode != null) {
                val worldPos = currentNode.worldPosition
                val walls = session.getAllTrackables(Plane::class.java).filter {
                    it.trackingState == TrackingState.TRACKING &&
                        it.type == Plane.Type.VERTICAL &&
                        it.extentX > 0.25f &&
                        it.extentZ > 0.25f
                }
                val bestWall = walls.minByOrNull { plane ->
                    val p = plane.centerPose.translation
                    val dx = worldPos.x - p[0]
                    val dz = worldPos.z - p[2]
                    dx * dx + dz * dz
                }
                if (bestWall != null) {
                    val pose = bestWall.centerPose
                    // ARCore plane normal points along local +Y axis of the plane pose
                    val yAxis = pose.yAxis
                    var nx = yAxis[0]
                    var nz = yAxis[2]
                    val len = sqrt(nx * nx + nz * nz).coerceAtLeast(0.0001f)
                    nx /= len
                    nz /= len

                    val px = pose.translation[0]
                    val pz = pose.translation[2]
                    val offsetFromWallM = model.modelDepthM * 0.5f + ArUnits.mmToM(gapMm)
                    val targetX = px + nx * offsetFromWallM
                    val targetZ = pz + nz * offsetFromWallM
                    val targetY = currentNode.anchor.pose.translation[1]
                    val yawDeg = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()

                    val snapPose = Pose.makeTranslation(targetX, targetY, targetZ)
                    val snapAnchor = session.createAnchor(snapPose)
                    replaceAnchor(snapAnchor, yawDeg = yawDeg)
                    true
                } else {
                    false
                }
            } else {
                false
            }
        }

        controller.measureTapAtCenterAction = {
            val frame = currentFrame
            if (frame != null && viewportSize.width > 0 && viewportSize.height > 0) {
                val cx = viewportSize.width / 2f
                val cy = viewportSize.height / 2f
                val hit = frame.hitTest(cx, cy).firstOrNull { hr ->
                    val t = hr.trackable
                    t is Plane || hr.distance in 0.2f..8.0f
                }
                hit?.hitPose?.translation?.let { tr ->
                    ArPointMm(tr[0], tr[1], tr[2])
                }
            } else {
                null
            }
        }

        onDispose {
            controller.placeAtCenterAction = null
            controller.snapToWallAction = null
            controller.rotateByDeltaAction = null
            controller.measureTapAtCenterAction = null
        }
    }

    // Release all owned Filament resources & ARCore anchors cleanly on exit
    DisposableEffect(Unit) {
        onDispose {
            measureVisualNodes.forEach { n -> runCatching { n.destroy() } }
            runCatching { measureRootNode.destroy() }
            runCatching { materialLoader.destroyMaterialInstance(measureMarkerMat) }
            anchorNode?.let { an ->
                runCatching { an.anchor.detach() }
                runCatching { an.destroy() }
            }
            anchorNode = null
            builtModel?.destroy(engine, materialLoader)
            builtModel = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
    ) {
        ARScene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materialLoader,
            cameraNode = cameraNode,
            childNodes = childNodes,
            planeRenderer = arState.step == ArStep.Scanning || arState.step == ArStep.Measuring,
            sessionConfiguration = { session, config ->
                currentSession = session
                config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                config.lightEstimationMode = if (arState.lightEstimationEnabled) {
                    Config.LightEstimationMode.ENVIRONMENTAL_HDR
                } else {
                    Config.LightEstimationMode.DISABLED
                }
                config.depthMode = if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                    Config.DepthMode.AUTOMATIC
                } else {
                    Config.DepthMode.DISABLED
                }
                config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            },
            onSessionFailed = { _ ->
                latestOnTrackingError(ArSessionError.SESSION_FAILED)
            },
            onSessionUpdated = { session, frame ->
                currentSession = session
                currentFrame = frame

                // Check tracking failures & low light
                val camera = frame.camera
                val mappedError = when {
                    camera.trackingFailureReason == TrackingFailureReason.INSUFFICIENT_LIGHT ->
                        ArSessionError.LOW_LIGHT
                    camera.trackingFailureReason == TrackingFailureReason.CAMERA_UNAVAILABLE ->
                        ArSessionError.CAMERA_IN_USE
                    camera.trackingState == TrackingState.PAUSED && latestState.isModelPlaced ->
                        ArSessionError.TRACKING_LOST
                    arState.lightEstimationEnabled &&
                        frame.lightEstimate.state == LightEstimate.State.VALID &&
                        frame.lightEstimate.pixelIntensity < 0.12f ->
                        ArSessionError.LOW_LIGHT
                    else -> ArSessionError.NONE
                }
                if (lastError[0] != mappedError) {
                    lastError[0] = mappedError
                    latestOnTrackingError(mappedError)
                }

                // Scan progress & horizontal/vertical plane summary
                val planes = session.getAllTrackables(Plane::class.java)
                val hasFloor = planes.any {
                    it.trackingState == TrackingState.TRACKING &&
                        it.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                        it.extentX >= 0.35f &&
                        it.extentZ >= 0.35f
                }
                val hasWall = planes.any {
                    it.trackingState == TrackingState.TRACKING &&
                        it.type == Plane.Type.VERTICAL &&
                        it.extentX >= 0.35f &&
                        it.extentZ >= 0.35f
                }
                val maxFloorExtent = planes
                    .filter { it.trackingState == TrackingState.TRACKING && it.type == Plane.Type.HORIZONTAL_UPWARD_FACING }
                    .maxOfOrNull { it.extentX * it.extentZ } ?: 0f
                val progress = (maxFloorExtent / 0.65f).coerceIn(0f, 1f)

                val floorF = if (hasFloor) 1f else 0f
                val wallF = if (hasWall) 1f else 0f
                if (abs(lastReport[0] - progress) > 0.04f || lastReport[1] != floorF || lastReport[2] != wallF) {
                    lastReport[0] = progress
                    lastReport[1] = floorF
                    lastReport[2] = wallF
                    latestOnScanUpdated(progress, hasFloor, hasWall)
                }

                // Live crosshair distance preview while setting Point 2 in Measure step
                if (latestState.step == ArStep.Measuring && latestState.activeMeasurePoints.size == 1 &&
                    viewportSize.width > 0 && viewportSize.height > 0
                ) {
                    val hit = frame.hitTest(viewportSize.width / 2f, viewportSize.height / 2f)
                        .firstOrNull { hr -> hr.trackable is Plane || hr.distance in 0.2f..8.0f }
                    if (hit != null) {
                        val a = latestState.activeMeasurePoints[0]
                        val tr = hit.hitPose.translation
                        latestOnLiveDistancePreview(
                            ArUnits.distanceMm(a.xM, a.yM, a.zM, tr[0], tr[1], tr[2])
                        )
                    }
                }
            }
        )

        // Strict gesture layer: 1-finger drag moves on floor plane, 2-finger twist rotates around Y,
        // tap places/selects. Scale/zoom is intentionally ignored (real size 1:1 locked!).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(arState.step, arState.isModelPlaced, arState.activeTool) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var dragged = false
                        var rotated = false
                        var totalMove = 0f

                        do {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.count { it.pressed }
                            if (activePointers >= 2 && latestState.isModelPlaced) {
                                // Two-finger twist = rotate around vertical Y axis (NO pinch scaling!)
                                val rotDeltaDeg = event.calculateRotation()
                                if (abs(rotDeltaDeg) > 0.15f) {
                                    rotated = true
                                    modelYawDeg = (modelYawDeg + rotDeltaDeg) % 360f
                                    builtModel?.rootNode?.rotation = Rotation(0f, modelYawDeg, 0f)
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (activePointers == 1 && latestState.isModelPlaced) {
                                val pan = event.calculatePan()
                                totalMove += abs(pan.x) + abs(pan.y)
                                if (totalMove > 14f) {
                                    dragged = true
                                    if (latestState.activeTool == ArPlacementTool.ROTATE) {
                                        modelYawDeg = (modelYawDeg + pan.x * 0.45f) % 360f
                                        builtModel?.rootNode?.rotation = Rotation(0f, modelYawDeg, 0f)
                                    } else {
                                        // Drag on floor plane relative to screen touch
                                        val frame = currentFrame
                                        val centroid = event.calculateCentroid(useCurrent = true)
                                        val hit = frame?.hitTest(centroid.x, centroid.y)?.firstOrNull { hr ->
                                            val t = hr.trackable
                                            t is Plane &&
                                                t.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                                                t.isPoseInPolygon(hr.hitPose)
                                        }
                                        val activeAnchor = anchorNode
                                        val model = builtModel
                                        if (hit != null && activeAnchor != null && model != null) {
                                            val anchorPos = activeAnchor.anchor.pose.translation
                                            localOffsetX = hit.hitPose.translation[0] - anchorPos[0]
                                            localOffsetZ = hit.hitPose.translation[2] - anchorPos[2]
                                            model.rootNode.position = Position(localOffsetX, 0f, localOffsetZ)
                                        }
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (!dragged && !rotated && firstDown.pressed.not()) {
                            // Handled below
                        }
                        if (!dragged && !rotated) {
                            val tapX = firstDown.position.x
                            val tapY = firstDown.position.y
                            if (latestState.step == ArStep.Measuring) {
                                val frame = currentFrame
                                val hit = frame?.hitTest(tapX, tapY)?.firstOrNull { hr ->
                                    hr.trackable is Plane || hr.distance in 0.2f..8.0f
                                }
                                hit?.hitPose?.translation?.let { tr ->
                                    latestOnMeasurePointTapped(ArPointMm(tr[0], tr[1], tr[2]))
                                }
                            } else if (!latestState.isModelPlaced && latestState.hasValidFloorPlane) {
                                val frame = currentFrame
                                val hit = frame?.hitTest(tapX, tapY)?.firstOrNull { hr ->
                                    val t = hr.trackable
                                    t is Plane &&
                                        t.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                                        t.isPoseInPolygon(hr.hitPose)
                                }
                                if (hit != null) {
                                    replaceAnchor(hit.createAnchor(), yawDeg = computeFacingCameraYaw(hit.hitPose, frame))
                                }
                            } else if (latestState.isModelPlaced) {
                                onToggleModelSelected()
                            }
                        }
                    }
                }
        )
    }
}

private fun computeFacingCameraYaw(hitPose: Pose, frame: Frame): Float {
    val cam = frame.camera.pose.translation
    val obj = hitPose.translation
    val dx = (cam[0] - obj[0]).toDouble()
    val dz = (cam[2] - obj[2]).toDouble()
    return Math.toDegrees(atan2(dx, dz)).toFloat()
}
