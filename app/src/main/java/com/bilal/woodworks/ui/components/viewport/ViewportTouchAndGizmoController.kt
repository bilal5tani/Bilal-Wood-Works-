package com.bilal.woodworks.ui.components.viewport

import android.view.MotionEvent
import androidx.compose.runtime.MutableState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.IntSize
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.GizmoMath
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.RotationAlignKind
import com.bilal.woodworks.domain.calc.SmartGuideAxis
import com.bilal.woodworks.domain.calc.SmartGuidesEngine
import com.bilal.woodworks.domain.calc.SmartGuidesResult
import com.bilal.woodworks.domain.calc.SpatialBvh
import com.bilal.woodworks.domain.calc.Vec3Mm
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.components.BoundingBoxResizerHandle
import com.bilal.woodworks.ui.components.HardwareNodeBinding
import com.bilal.woodworks.ui.components.ROTATE_ONLY_ARC_MID_FRAC
import com.bilal.woodworks.ui.components.ResizerHandleKind
import com.bilal.woodworks.ui.components.RotateProtractorState
import com.bilal.woodworks.ui.components.UNIVERSAL_ARC_MID_FRAC
import com.bilal.woodworks.ui.components.UniversalGizmoHandle
import com.bilal.woodworks.ui.components.applyBoundingBoxResizerDeltaM
import com.bilal.woodworks.ui.components.computeBoundingBoxResizerDeltaM
import com.bilal.woodworks.ui.components.computeViewportGizmoSigns
import com.bilal.woodworks.ui.components.hitTestBoundingBoxResizer
import com.bilal.woodworks.ui.components.hitTestUniversalGizmo
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.node.CameraNode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Runtime accessor bundle allowing viewport touch and gesture handlers to read fresh Compose state
 * and dispatch commits/previews without capturing stale closures inside `Scene(...)`.
 */
internal class ViewportTouchEnv(
    val touchState: ViewportTouchState,
    val cameraManipulator: WoodCraftCameraManipulator,
    val cameraNode: CameraNode,
    val hapticFeedback: HapticFeedback,
    val touchSlopPx: Float,
    val edgeHitRadiusPx: Float,
    val moveHitRadiusPx: Float,
    val rotRingHitRadiusPx: Float,
    val gizmoMarginPx: Float,
    val jointHitRadiusPx: Float,
    val marqueeStartState: MutableState<Offset?>,
    val marqueeEndState: MutableState<Offset?>,
    val getViewportSize: () -> IntSize,
    val getSelectedPart: () -> WoodPart?,
    val getSelectedPartsList: () -> List<WoodPart>,
    val getBaseEditBox: () -> BoxMeters,
    val getPreviewBox: () -> BoxMeters,
    val getMoveOffset: () -> Float3,
    val getRotatePreviewTilt: () -> RotationDeg?,
    val getGroupRotatePreview: () -> Pair<StudioArrayAxis, Double>?,
    val getGizmoSize: () -> GizmoSize,
    val getGizmoFlipSensitivity: () -> Float,
    val getGizmoRotationSensitivity: () -> Float,
    val getGizmoScalingSensitivity: () -> Float,
    val getUniformResizerCorner: () -> Boolean,
    val getActiveFovDeg: () -> Double,
    val getUseTrueOrtho2d: () -> Boolean,
    val getSmartGuidesEnabled: () -> Boolean,
    val getStationaryBoundsMm: () -> List<PartBoundsMm>,
    val getSnapGridMm: () -> Double,
    val getIsTransformGizmoMode: () -> Boolean,
    val getIsEdgeEditMode: () -> Boolean,
    val getIsMovePartMode: () -> Boolean,
    val getIsRotatePartMode: () -> Boolean,
    val getIsScalePartMode: () -> Boolean,
    val getIsPanMode: () -> Boolean,
    val getIsMultiSelectMode: () -> Boolean,
    val getIsAdditiveMarquee: () -> Boolean,
    val getIsTapeMeasureMode: () -> Boolean,
    val getIsWireframeMode: () -> Boolean,
    val getShowJointsInViewer: () -> Boolean,
    val getPartBindings: () -> List<PartNodeBinding>,
    val getPartBvh: () -> SpatialBvh?,
    val getChoolBindings: () -> List<ChoolNodeBinding>,
    val getMortiseBindings: () -> List<MortiseNodeBinding>,
    val getHardwareBindings: () -> List<HardwareNodeBinding>,
    val getEffectiveSelectedIds: () -> Set<String>,
    val getCenterY: () -> Float,
    val getOpenProgress: () -> Float,
    val getExplodedFactor: () -> Float,
    val getLeafBounds: () -> Map<String, Pair<Float, Float>>,
    val getLastSmartGuideHapticSig: () -> String,
    val setLastSmartGuideHapticSig: (String) -> Unit,
    val setActiveResizerHandle: (BoundingBoxResizerHandle?) -> Unit,
    val setActiveSmartGuides: (SmartGuidesResult?) -> Unit,
    val setActiveMoveHandle: (MoveAxisHandle?) -> Unit,
    val setActiveUniversalHandle: (UniversalGizmoHandle?) -> Unit,
    val setActiveRotAxis: (StudioArrayAxis?) -> Unit,
    val setActiveRotateProtractor: (RotateProtractorState?) -> Unit,
    val setPreviewBox: (BoxMeters) -> Unit,
    val setMovePreviewOffsetM: (Float3) -> Unit,
    val setRotatePreviewTilt: (RotationDeg?) -> Unit,
    val setGroupRotatePreview: (Pair<StudioArrayAxis, Double>?) -> Unit,
    val cancelSnapAnim: () -> Unit,
    val bumpProjectedTick: () -> Unit,
    val projectWorldToPx: (Float3) -> Offset?,
    val collectMarqueePartIndices: (Offset, Offset) -> List<Int>,
    val applyProjectionFov: (fovDeg: Double, vpW: Int, vpH: Int, ortho2d: Boolean) -> Unit,
    val snapCameraSmooth: (targetPose: ViewCubeCameraPose, resetTargetAndDist: Boolean) -> Unit,
    val onPartTapped: (String?) -> Unit,
    val onEmptySpaceTapped: () -> Unit,
    val onPartLongPressed: (String) -> Unit,
    val onEmptySpaceLongPressed: () -> Unit,
    val onTapeMeasurePartTapped: (String, String, PartBoundsMm, Vec3Mm) -> Unit,
    val onJointClick: (FrameChoolJoint) -> Unit,
    val onMarqueeSelected: (Set<String>, Boolean) -> Unit,
    val onCommitEdgeResize: (String?, Double, Double, Double, Double, Double, Double) -> Unit,
    val onCommitUniversalScale: (String?, Double, Double, Double, Double, Double, Double) -> Unit,
    val onCommitPartMove: (String, Double, Double, Double) -> Unit,
    val onCommitPartRotate: (String, Double, Double, Double) -> Unit,
    val onCommitGroupMove: (Double, Double, Double) -> Unit,
    val onCommitGroupRotate: (StudioArrayAxis, Double, Double, Double, Double) -> Unit,
    val onCommitGroupScale: (Double, Double, Double, Double, Double, Double, Double, Double, Double, Double, Double, Double) -> Unit
)

internal fun handleViewportTouchEvent(
    event: MotionEvent,
    env: ViewportTouchEnv
): Boolean {
    val touchState = env.touchState
    val cameraManipulator = env.cameraManipulator
    val cameraNode = env.cameraNode
    val hapticFeedback = env.hapticFeedback

    fun applyLive(
        livePreviewBox: BoxMeters = env.getPreviewBox(),
        liveMoveOffset: Float3 = env.getMoveOffset(),
        liveRotateTilt: RotationDeg? = env.getRotatePreviewTilt(),
        liveGroupRotate: Pair<StudioArrayAxis, Double>? = env.getGroupRotatePreview(),
        isScalingLive: Boolean
    ) {
        applyLiveTransformsSnapshot(
            bindings = env.getPartBindings(),
            cBindings = env.getChoolBindings(),
            mBindings = env.getMortiseBindings(),
            selIds = env.getEffectiveSelectedIds(),
            selPartsCount = env.getSelectedPartsList().size,
            baseBox = env.getBaseEditBox(),
            livePreviewBox = livePreviewBox,
            liveMoveOffset = liveMoveOffset,
            liveRotateTilt = liveRotateTilt,
            liveGroupRotate = liveGroupRotate,
            isScalingLive = isScalingLive,
            centerYVal = env.getCenterY(),
            openProg = env.getOpenProgress(),
            explodedFac = env.getExplodedFactor(),
            leafBoundsVal = env.getLeafBounds(),
            wireframe = env.getIsWireframeMode(),
            hBindings = env.getHardwareBindings(),
            partBvh = env.getPartBvh()
        )
    }

    return when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            touchState.mode = ActiveViewportTouchMode.NONE
            touchState.twoFingerUsed = false
            touchState.longPressTriggered = false
            touchState.downX = event.x
            touchState.downY = event.y
            touchState.prevX = event.x
            touchState.prevY = event.y

            val vpW = env.getViewportSize().width
            val vpH = env.getViewportSize().height
            val selParts = env.getSelectedPartsList()
            val curBox = env.getBaseEditBox()

            // 1. Check active Gizmo Handles first (3ds Max: grab handle = manipulate; grab elsewhere = orbit/pan/marquee/tap)
            if (env.getIsEdgeEditMode() && selParts.isNotEmpty() && vpW > 10 && vpH > 10) {
                val box = env.getPreviewBox()
                val hitHandle = hitTestBoundingBoxResizer(
                    touchX = event.x,
                    touchY = event.y,
                    minX = box.minX,
                    maxX = box.maxX,
                    minY = box.minY,
                    maxY = box.maxY,
                    minZ = box.minZ,
                    maxZ = box.maxZ,
                    cameraEye = cameraManipulator.eyeWorldPos(),
                    hitRadiusPx = env.edgeHitRadiusPx,
                    project = env.projectWorldToPx
                )
                if (hitHandle != null) {
                    val hWorld = hitHandle.worldPosition(
                        box.minX, box.maxX,
                        box.minY, box.maxY,
                        box.minZ, box.maxZ
                    )
                    touchState.mode = ActiveViewportTouchMode.EDGE_GIZMO
                    touchState.draggedResizerHandle = hitHandle
                    touchState.startBox = box
                    touchState.dragTotalDx = 0f
                    touchState.dragTotalDy = 0f
                    touchState.resizerP0 = env.projectWorldToPx(hWorld)
                    touchState.resizerPxEnd = env.projectWorldToPx(hWorld + Float3(0.25f, 0f, 0f))
                    touchState.resizerPyEnd = env.projectWorldToPx(hWorld + Float3(0f, 0.25f, 0f))
                    touchState.resizerPzEnd = env.projectWorldToPx(hWorld + Float3(0f, 0f, 0.25f))
                    env.setActiveResizerHandle(hitHandle)
                    env.setActiveSmartGuides(null)
                    env.setLastSmartGuideHapticSig("")
                    return true
                }
            } else if ((env.getIsTransformGizmoMode() || env.getIsMovePartMode() || env.getIsRotatePartMode() || env.getIsScalePartMode()) && selParts.isNotEmpty() && vpW > 10 && vpH > 10) {
                val curGizmoMode = when {
                    env.getIsTransformGizmoMode() -> GizmoToolMode.ALL_IN_ONE
                    env.getIsMovePartMode() -> GizmoToolMode.MOVE_ONLY
                    env.getIsRotatePartMode() -> GizmoToolMode.ROTATE_ONLY
                    else -> GizmoToolMode.SCALE_ONLY
                }
                val curOff = env.getMoveOffset()
                val curOrigin = Float3(curBox.centerX + curOff.x, curBox.centerY + curOff.y, curBox.centerZ + curOff.z)
                val curScaleMul = env.getGizmoSize().scaleMultiplier
                val curArmM = computeViewportConstantGizmoArmM(
                    cameraManipulator = cameraManipulator,
                    gizmoOrigin = curOrigin,
                    vpW = vpW,
                    vpH = vpH,
                    sizeScale = curScaleMul,
                    targetFraction = 0.29f,
                    fovDeg = env.getActiveFovDeg()
                )
                val dynSigns = computeViewportGizmoSigns(
                    origin = curOrigin,
                    cameraEye = cameraManipulator.eyeWorldPos(),
                    armM = curArmM,
                    tipFrac = when (curGizmoMode) {
                        GizmoToolMode.SCALE_ONLY -> 1.15f
                        GizmoToolMode.ROTATE_ONLY -> 0.88f
                        else -> 1.34f
                    },
                    vpW = vpW.toFloat(),
                    vpH = vpH.toFloat(),
                    marginPx = env.gizmoMarginPx,
                    prev = touchState.lastGizmoSigns,
                    flipSensitivity = env.getGizmoFlipSensitivity(),
                    project = env.projectWorldToPx
                )
                touchState.lastGizmoSigns = dynSigns
                val hitScale = curScaleMul.coerceIn(0.82f, 1.30f)
                val hit = hitTestUniversalGizmo(
                    touchX = event.x,
                    touchY = event.y,
                    origin = curOrigin,
                    armM = curArmM,
                    signs = dynSigns,
                    coneHitRadiusPx = env.moveHitRadiusPx * 0.82f * hitScale,
                    sphereHitRadiusPx = env.moveHitRadiusPx * 0.95f * hitScale,
                    arcHitRadiusPx = env.rotRingHitRadiusPx * (if (curGizmoMode == GizmoToolMode.ROTATE_ONLY) 1.05f else 0.90f) * hitScale,
                    planeEdgeTolerancePx = env.rotRingHitRadiusPx * 0.75f * hitScale,
                    mode = curGizmoMode,
                    project = env.projectWorldToPx
                )
                if (hit != null) {
                    val handle = hit.handle
                    touchState.mode = ActiveViewportTouchMode.UNIVERSAL_GIZMO
                    touchState.draggedUniversalHandle = handle
                    touchState.lockedGizmoSigns = dynSigns
                    touchState.dragTotalDx = 0f
                    touchState.dragTotalDy = 0f
                    env.setActiveUniversalHandle(handle)
                    when {
                        handle.isMove -> {
                            touchState.startMoveOffset = curOff
                            touchState.moveP0 = env.projectWorldToPx(curOrigin)
                            touchState.movePxEnd = env.projectWorldToPx(curOrigin + Float3(0.25f, 0f, 0f))
                            touchState.movePyEnd = env.projectWorldToPx(curOrigin + Float3(0f, 0.25f, 0f))
                            touchState.movePzEnd = env.projectWorldToPx(curOrigin + Float3(0f, 0f, 0.25f))
                        }
                        handle.isScale -> {
                            val sBox = env.getPreviewBox()
                            touchState.startBox = sBox
                            touchState.moveP0 = env.projectWorldToPx(curOrigin)
                            touchState.movePxEnd = env.projectWorldToPx(curOrigin + Float3(0.25f, 0f, 0f))
                            touchState.movePyEnd = env.projectWorldToPx(curOrigin + Float3(0f, 0.25f, 0f))
                            touchState.movePzEnd = env.projectWorldToPx(curOrigin + Float3(0f, 0f, 0.25f))
                        }
                        handle.isRotate -> {
                            val selSingle = if (selParts.size == 1) selParts.first() else null
                            val curTilt = if (selSingle != null) {
                                env.getRotatePreviewTilt() ?: selSingle.tiltRotationDeg
                            } else {
                                val gp = env.getGroupRotatePreview()
                                if (gp != null) {
                                    when (gp.first) {
                                        StudioArrayAxis.X -> RotationDeg(rx = gp.second)
                                        StudioArrayAxis.Y -> RotationDeg(ry = gp.second)
                                        StudioArrayAxis.Z -> RotationDeg(rz = gp.second)
                                    }
                                } else RotationDeg()
                            }
                            val rotAxis = handle.axis ?: StudioArrayAxis.Y
                            val startAngleDeg = if (selSingle != null) {
                                when (rotAxis) {
                                    StudioArrayAxis.X -> curTilt.rx
                                    StudioArrayAxis.Y -> curTilt.ry
                                    StudioArrayAxis.Z -> curTilt.rz
                                }
                            } else {
                                GizmoMath.resolveGroupStartAngleDeg(
                                    selParts.map { p ->
                                        when (rotAxis) {
                                            StudioArrayAxis.X -> p.tiltRotationDeg.rx
                                            StudioArrayAxis.Y -> p.tiltRotationDeg.ry
                                            StudioArrayAxis.Z -> p.tiltRotationDeg.rz
                                        }
                                    }
                                )
                            }
                            val originPx = env.projectWorldToPx(curOrigin)
                            val arcMidFrac = if (curGizmoMode == GizmoToolMode.ROTATE_ONLY) {
                                ROTATE_ONLY_ARC_MID_FRAC
                            } else {
                                UNIVERSAL_ARC_MID_FRAC
                            }
                            val arcRadiusM = curArmM * arcMidFrac
                            val baseRadiusPx = originPx?.let { hypot(event.x - it.x, event.y - it.y) }?.coerceAtLeast(36f) ?: 80f
                            touchState.rotTangentX = hit.tangentX
                            touchState.rotTangentY = hit.tangentY
                            touchState.rotOriginPx = originPx
                            touchState.rotBaseRadiusPx = baseRadiusPx
                            touchState.rotStartRadial = hit.startRadial
                            touchState.rotAccumDeltaDeg = 0.0
                            touchState.rotRawAccumDeltaDeg = 0.0
                            touchState.rotStartAngleDeg = startAngleDeg
                            touchState.lastRotSnapSig = ""
                            touchState.rotSpeedScale = 1f
                            touchState.rotFingerPx = Offset(event.x, event.y)
                            touchState.rotRingRadiusM = arcRadiusM
                            touchState.rotGizmoOrigin = curOrigin
                            touchState.startTilt = curTilt
                            val initNormAngle = GizmoMath.normalizeAngle360(startAngleDeg)
                            env.setActiveRotateProtractor(
                                RotateProtractorState(
                                    axis = rotAxis,
                                    origin = curOrigin,
                                    radiusM = arcRadiusM,
                                    startRadial = hit.startRadial,
                                    deltaDeg = 0.0,
                                    fingerPx = Offset(event.x, event.y),
                                    baseRadiusPx = baseRadiusPx,
                                    speedScale = 1f,
                                    color = handle.color,
                                    worldAngleDeg = initNormAngle,
                                    startAngleDeg = initNormAngle,
                                    alignKind = RotationAlignKind.NONE,
                                    snappedWorldAngleDeg = null
                                )
                            )
                            if (selParts.size == 1) {
                                env.setRotatePreviewTilt(curTilt)
                            } else {
                                env.setGroupRotatePreview(rotAxis to 0.0)
                            }
                        }
                    }
                    return true
                }
            }
            // No gizmo handle grabbed -> pass DOWN to GestureDetector so taps & double-taps work cleanly
            false
        }
        MotionEvent.ACTION_POINTER_DOWN -> {
            val isGizmoActive = touchState.mode == ActiveViewportTouchMode.EDGE_GIZMO ||
                touchState.mode == ActiveViewportTouchMode.MOVE_GIZMO ||
                touchState.mode == ActiveViewportTouchMode.ROTATE_GIZMO ||
                touchState.mode == ActiveViewportTouchMode.UNIVERSAL_GIZMO
            if (!isGizmoActive && event.pointerCount >= 2) {
                env.marqueeStartState.value = null
                env.marqueeEndState.value = null
                touchState.mode = ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM
                touchState.twoFingerUsed = true
                val x0 = event.getX(0)
                val y0 = event.getY(0)
                val x1 = event.getX(1)
                val y1 = event.getY(1)
                touchState.prevMidX = (x0 + x1) * 0.5f
                touchState.prevMidY = (y0 + y1) * 0.5f
                touchState.prevSpan = hypot(x1 - x0, y1 - y0)
                true
            } else false
        }
        MotionEvent.ACTION_MOVE -> {
            when {
                touchState.mode == ActiveViewportTouchMode.EDGE_GIZMO -> {
                    val handle = touchState.draggedResizerHandle ?: return false
                    val sBox = touchState.startBox ?: return false
                    val dx = event.x - touchState.prevX
                    val dy = event.y - touchState.prevY
                    touchState.prevX = event.x
                    touchState.prevY = event.y
                    touchState.dragTotalDx += dx
                    touchState.dragTotalDy += dy
                    val rawDeltaM = computeBoundingBoxResizerDeltaM(
                        handle = handle,
                        totalDx = touchState.dragTotalDx,
                        totalDy = touchState.dragTotalDy,
                        p0 = touchState.resizerP0,
                        pxEnd = touchState.resizerPxEnd,
                        pyEnd = touchState.resizerPyEnd,
                        pzEnd = touchState.resizerPzEnd,
                        stepWorld = 0.25f,
                        uniformProportional = env.getUniformResizerCorner()
                    )
                    val deltaM = Float3(
                        GizmoMath.applyScalingSensitivity(rawDeltaM.x, env.getGizmoScalingSensitivity()),
                        GizmoMath.applyScalingSensitivity(rawDeltaM.y, env.getGizmoScalingSensitivity()),
                        GizmoMath.applyScalingSensitivity(rawDeltaM.z, env.getGizmoScalingSensitivity())
                    )
                    val minDimM = if (env.getSelectedPartsList().isNotEmpty()) 0.02f else 0.15f
                    val rawCoords = applyBoundingBoxResizerDeltaM(
                        startMinX = sBox.minX,
                        startMaxX = sBox.maxX,
                        startMinY = sBox.minY,
                        startMaxY = sBox.maxY,
                        startMinZ = sBox.minZ,
                        startMaxZ = sBox.maxZ,
                        handle = handle,
                        deltaM = deltaM,
                        minSizeM = minDimM,
                        uniformProportional = env.getUniformResizerCorner()
                    )
                    var nextBox = BoxMeters(
                        rawCoords[0], rawCoords[1],
                        rawCoords[2], rawCoords[3],
                        rawCoords[4], rawCoords[5]
                    )
                    if (env.getSmartGuidesEnabled()) {
                        val snapThresh = (cameraManipulator.distance * 10.0).coerceIn(8.0, 22.0)
                        val startMm = PartBoundsMm(
                            "start", "Selection",
                            sBox.minX * 1000.0, sBox.maxX * 1000.0,
                            sBox.minY * 1000.0, sBox.maxY * 1000.0,
                            sBox.minZ * 1000.0, sBox.maxZ * 1000.0
                        )
                        val rawMm = PartBoundsMm(
                            "raw", "Selection",
                            nextBox.minX * 1000.0, nextBox.maxX * 1000.0,
                            nextBox.minY * 1000.0, nextBox.maxY * 1000.0,
                            nextBox.minZ * 1000.0, nextBox.maxZ * 1000.0
                        )
                        val guideRes = SmartGuidesEngine.computeResizeSmartGuides(
                            stationaryParts = env.getStationaryBoundsMm(),
                            startBoxMm = startMm,
                            rawBoxMm = rawMm,
                            draggedMinX = handle.sx < 0,
                            draggedMaxX = handle.sx > 0,
                            draggedMinY = handle.sy < 0,
                            draggedMaxY = handle.sy > 0,
                            draggedMinZ = handle.sz < 0,
                            draggedMaxZ = handle.sz > 0,
                            minDimMm = minDimM * 1000.0,
                            uniformProportional = env.getUniformResizerCorner() && handle.kind == ResizerHandleKind.CORNER,
                            snapThresholdMm = snapThresh,
                            gridStepMm = env.getSnapGridMm()
                        )
                        nextBox = BoxMeters(
                            (guideRes.snappedBoxMm.minX / 1000.0).toFloat(),
                            (guideRes.snappedBoxMm.maxX / 1000.0).toFloat(),
                            (guideRes.snappedBoxMm.minY / 1000.0).toFloat(),
                            (guideRes.snappedBoxMm.maxY / 1000.0).toFloat(),
                            (guideRes.snappedBoxMm.minZ / 1000.0).toFloat(),
                            (guideRes.snappedBoxMm.maxZ / 1000.0).toFloat()
                        )
                        env.setActiveSmartGuides(guideRes)
                        val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                        if (guideRes.didSnap && sig != env.getLastSmartGuideHapticSig() && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                            env.setLastSmartGuideHapticSig(sig)
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    } else {
                        env.setActiveSmartGuides(null)
                    }
                    env.setPreviewBox(nextBox)
                    applyLive(livePreviewBox = nextBox, isScalingLive = true)
                    env.bumpProjectedTick()
                    true
                }
                touchState.mode == ActiveViewportTouchMode.MOVE_GIZMO -> {
                    val handle = touchState.draggedMoveHandle ?: return false
                    val dx = event.x - touchState.prevX
                    val dy = event.y - touchState.prevY
                    touchState.prevX = event.x
                    touchState.prevY = event.y
                    touchState.dragTotalDx += dx
                    touchState.dragTotalDy += dy
                    val stepWorld = 0.25f
                    val p0 = touchState.moveP0
                    val pxEnd = touchState.movePxEnd
                    val pyEnd = touchState.movePyEnd
                    val pzEnd = touchState.movePzEnd
                    val totalDx = touchState.dragTotalDx
                    val totalDy = touchState.dragTotalDy
                    val worldDelta: Float3 = when (handle) {
                        MoveAxisHandle.X -> {
                            val d = if (p0 != null && pxEnd != null) {
                                val ax = pxEnd.x - p0.x; val ay = pxEnd.y - p0.y
                                val len = hypot(ax, ay)
                                if (len > 4f) ((totalDx * (ax / len) + totalDy * (ay / len)) / len) * stepWorld else 0f
                            } else 0f
                            Float3(d, 0f, 0f)
                        }
                        MoveAxisHandle.Y -> {
                            val d = if (p0 != null && pyEnd != null) {
                                val ax = pyEnd.x - p0.x; val ay = pyEnd.y - p0.y
                                val len = hypot(ax, ay)
                                if (len > 4f) ((totalDx * (ax / len) + totalDy * (ay / len)) / len) * stepWorld else 0f
                            } else 0f
                            Float3(0f, d, 0f)
                        }
                        MoveAxisHandle.Z -> {
                            val d = if (p0 != null && pzEnd != null) {
                                val ax = pzEnd.x - p0.x; val ay = pzEnd.y - p0.y
                                val len = hypot(ax, ay)
                                if (len > 4f) ((totalDx * (ax / len) + totalDy * (ay / len)) / len) * stepWorld else 0f
                            } else 0f
                            Float3(0f, 0f, d)
                        }
                        MoveAxisHandle.FREE_XZ -> {
                            if (p0 != null && pxEnd != null && pzEnd != null) {
                                val axX = pxEnd.x - p0.x; val axY = pxEnd.y - p0.y
                                val azX = pzEnd.x - p0.x; val azY = pzEnd.y - p0.y
                                val det = axX * azY - axY * azX
                                if (abs(det) > 25f) {
                                    val dxM = ((totalDx * azY - totalDy * azX) / det) * stepWorld
                                    val dzM = ((axX * totalDy - axY * totalDx) / det) * stepWorld
                                    Float3(dxM, 0f, dzM)
                                } else {
                                    val lenX = hypot(axX, axY).coerceAtLeast(4f)
                                    val lenZ = hypot(azX, azY).coerceAtLeast(4f)
                                    val dxM = ((totalDx * (axX / lenX) + totalDy * (axY / lenX)) / lenX) * stepWorld
                                    val dzM = ((totalDx * (azX / lenZ) + totalDy * (azY / lenZ)) / lenZ) * stepWorld
                                    Float3(dxM, 0f, dzM)
                                }
                            } else Float3(0f, 0f, 0f)
                        }
                    }
                    val sOff = touchState.startMoveOffset
                    val nextOff = if (env.getSmartGuidesEnabled()) {
                        val b = env.getBaseEditBox()
                        val activeAxes = when (handle) {
                            MoveAxisHandle.X -> setOf(SmartGuideAxis.X)
                            MoveAxisHandle.Y -> setOf(SmartGuideAxis.Y)
                            MoveAxisHandle.Z -> setOf(SmartGuideAxis.Z)
                            MoveAxisHandle.FREE_XZ -> setOf(SmartGuideAxis.X, SmartGuideAxis.Z)
                        }
                        val snapThresh = (cameraManipulator.distance * 10.0).coerceIn(8.0, 22.0)
                        val startBoxMm = PartBoundsMm(
                            "move", "Selection",
                            b.minX * 1000.0, b.maxX * 1000.0,
                            b.minY * 1000.0, b.maxY * 1000.0,
                            b.minZ * 1000.0, b.maxZ * 1000.0
                        )
                        val guideRes = SmartGuidesEngine.computeMoveSmartGuides(
                            stationaryParts = env.getStationaryBoundsMm(),
                            movingStartBoxMm = startBoxMm,
                            rawDeltaXMm = (sOff.x + worldDelta.x) * 1000.0,
                            rawDeltaYMm = (sOff.y + worldDelta.y) * 1000.0,
                            rawDeltaZMm = (sOff.z + worldDelta.z) * 1000.0,
                            activeAxes = activeAxes,
                            snapThresholdMm = snapThresh,
                            gridStepMm = env.getSnapGridMm()
                        )
                        env.setActiveSmartGuides(guideRes)
                        val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                        if (guideRes.didSnap && sig != env.getLastSmartGuideHapticSig() && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                            env.setLastSmartGuideHapticSig(sig)
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        Float3(
                            (guideRes.snappedDeltaXMm / 1000.0).toFloat(),
                            (guideRes.snappedDeltaYMm / 1000.0).toFloat(),
                            (guideRes.snappedDeltaZMm / 1000.0).toFloat()
                        )
                    } else {
                        env.setActiveSmartGuides(null)
                        val minCenterY = env.getBaseEditBox().heightY * 0.5f
                        val nextY = (env.getBaseEditBox().centerY + sOff.y + worldDelta.y)
                            .coerceAtLeast(minCenterY) - env.getBaseEditBox().centerY
                        Float3(sOff.x + worldDelta.x, nextY, sOff.z + worldDelta.z)
                    }
                    env.setMovePreviewOffsetM(nextOff)
                    applyLive(liveMoveOffset = nextOff, isScalingLive = false)
                    env.bumpProjectedTick()
                    true
                }
                touchState.mode == ActiveViewportTouchMode.ROTATE_GIZMO -> {
                    val axis = touchState.draggedRotAxis ?: return false
                    val dx = event.x - touchState.prevX
                    val dy = event.y - touchState.prevY
                    touchState.prevX = event.x
                    touchState.prevY = event.y
                    touchState.dragTotalDx += dx
                    touchState.dragTotalDy += dy
                    val originPx = touchState.rotOriginPx ?: env.projectWorldToPx(touchState.rotGizmoOrigin)
                    val curDistPx = originPx?.let { hypot(event.x - it.x, event.y - it.y) } ?: touchState.rotBaseRadiusPx
                    val speedScale = GizmoMath.computeRotateDistanceSpeedScale(touchState.rotBaseRadiusPx, curDistPx)
                    val stepDeg = GizmoMath.computeRotationStepDeg(
                        dx = dx,
                        dy = dy,
                        tangentX = touchState.rotTangentX,
                        tangentY = touchState.rotTangentY,
                        baseRadiusPx = touchState.rotBaseRadiusPx,
                        curDistFromOriginPx = curDistPx,
                        baseDegPerPx = 0.58f,
                        rotationSensitivity = env.getGizmoRotationSensitivity()
                    )
                    val deltaDeg = (touchState.rotAccumDeltaDeg + stepDeg).coerceIn(-360.0, 360.0)
                    touchState.rotAccumDeltaDeg = deltaDeg
                    touchState.rotSpeedScale = speedScale
                    touchState.rotFingerPx = Offset(event.x, event.y)
                    val axisColor = when (axis) {
                        StudioArrayAxis.X -> Color(0xFFEF4444)
                        StudioArrayAxis.Y -> Color(0xFF16A34A)
                        StudioArrayAxis.Z -> Color(0xFF2563EB)
                    }
                    env.setActiveRotateProtractor(
                        RotateProtractorState(
                            axis = axis,
                            origin = touchState.rotGizmoOrigin,
                            radiusM = touchState.rotRingRadiusM,
                            startRadial = touchState.rotStartRadial,
                            deltaDeg = deltaDeg,
                            fingerPx = Offset(event.x, event.y),
                            baseRadiusPx = touchState.rotBaseRadiusPx,
                            speedScale = speedScale,
                            color = axisColor
                        )
                    )
                    var nextTilt = env.getRotatePreviewTilt()
                    var nextGrpRot = env.getGroupRotatePreview()
                    if (env.getSelectedPartsList().size > 1) {
                        nextGrpRot = axis to deltaDeg
                        env.setGroupRotatePreview(nextGrpRot)
                    } else {
                        val st = touchState.startTilt
                        val qStart = FreeDesignEngine.eulerDegToQuat(st.rx, st.ry, st.rz)
                        val qDelta = FreeDesignEngine.axisAngleQuat(axis, deltaDeg)
                        nextTilt = FreeDesignEngine.quatToEulerDeg(FreeDesignEngine.mulQuat(qDelta, qStart))
                        env.setRotatePreviewTilt(nextTilt)
                    }
                    applyLive(liveRotateTilt = nextTilt, liveGroupRotate = nextGrpRot, isScalingLive = false)
                    env.bumpProjectedTick()
                    true
                }
                touchState.mode == ActiveViewportTouchMode.UNIVERSAL_GIZMO -> {
                    val handle = touchState.draggedUniversalHandle ?: return false
                    val dx = event.x - touchState.prevX
                    val dy = event.y - touchState.prevY
                    touchState.prevX = event.x
                    touchState.prevY = event.y
                    touchState.dragTotalDx += dx
                    touchState.dragTotalDy += dy
                    val stepWorld = 0.25f
                    val p0 = touchState.moveP0
                    val pxEnd = touchState.movePxEnd
                    val pyEnd = touchState.movePyEnd
                    val pzEnd = touchState.movePzEnd
                    val totalDx = touchState.dragTotalDx
                    val totalDy = touchState.dragTotalDy

                    fun axisScreenDelta(pEnd: Offset?): Float {
                        if (p0 == null || pEnd == null) return 0f
                        val ax = pEnd.x - p0.x
                        val ay = pEnd.y - p0.y
                        val len = hypot(ax, ay)
                        return if (len > 4f) ((totalDx * (ax / len) + totalDy * (ay / len)) / len) * stepWorld else 0f
                    }

                    fun planeScreenDelta(pU: Offset?, pV: Offset?): Pair<Float, Float> {
                        if (p0 == null || pU == null || pV == null) return 0f to 0f
                        val ux = pU.x - p0.x; val uy = pU.y - p0.y
                        val vx = pV.x - p0.x; val vy = pV.y - p0.y
                        val det = ux * vy - uy * vx
                        return if (abs(det) > 25f) {
                            val du = ((totalDx * vy - totalDy * vx) / det) * stepWorld
                            val dv = ((ux * totalDy - uy * totalDx) / det) * stepWorld
                            du to dv
                        } else {
                            val lenU = hypot(ux, uy).coerceAtLeast(4f)
                            val lenV = hypot(vx, vy).coerceAtLeast(4f)
                            val du = ((totalDx * (ux / lenU) + totalDy * (uy / lenU)) / lenU) * stepWorld
                            val dv = ((totalDx * (vx / lenV) + totalDy * (vy / lenV)) / lenV) * stepWorld
                            du to dv
                        }
                    }

                    var nextOff = env.getMoveOffset()
                    var nextBox = env.getPreviewBox()
                    var nextTilt = env.getRotatePreviewTilt()
                    var nextGrpRot = env.getGroupRotatePreview()

                    when {
                        handle.isMove -> {
                            val worldDelta = when (handle) {
                                UniversalGizmoHandle.MOVE_X -> Float3(axisScreenDelta(pxEnd), 0f, 0f)
                                UniversalGizmoHandle.MOVE_Y -> Float3(0f, axisScreenDelta(pyEnd), 0f)
                                UniversalGizmoHandle.MOVE_Z -> Float3(0f, 0f, axisScreenDelta(pzEnd))
                                UniversalGizmoHandle.PLANE_XZ -> {
                                    val (du, dv) = planeScreenDelta(pxEnd, pzEnd)
                                    Float3(du, 0f, dv)
                                }
                                UniversalGizmoHandle.PLANE_XY -> {
                                    val (du, dv) = planeScreenDelta(pxEnd, pyEnd)
                                    Float3(du, dv, 0f)
                                }
                                UniversalGizmoHandle.PLANE_YZ -> {
                                    val (du, dv) = planeScreenDelta(pyEnd, pzEnd)
                                    Float3(0f, du, dv)
                                }
                                else -> Float3(0f, 0f, 0f)
                            }
                            val sOff = touchState.startMoveOffset
                            nextOff = if (env.getSmartGuidesEnabled()) {
                                val b = env.getBaseEditBox()
                                val activeAxes = when (handle) {
                                    UniversalGizmoHandle.MOVE_X -> setOf(SmartGuideAxis.X)
                                    UniversalGizmoHandle.MOVE_Y -> setOf(SmartGuideAxis.Y)
                                    UniversalGizmoHandle.MOVE_Z -> setOf(SmartGuideAxis.Z)
                                    UniversalGizmoHandle.PLANE_XZ -> setOf(SmartGuideAxis.X, SmartGuideAxis.Z)
                                    UniversalGizmoHandle.PLANE_XY -> setOf(SmartGuideAxis.X, SmartGuideAxis.Y)
                                    UniversalGizmoHandle.PLANE_YZ -> setOf(SmartGuideAxis.Y, SmartGuideAxis.Z)
                                    else -> emptySet()
                                }
                                val snapThresh = (cameraManipulator.distance * 10.0).coerceIn(8.0, 22.0)
                                val startBoxMm = PartBoundsMm(
                                    "move", "Selection",
                                    b.minX * 1000.0, b.maxX * 1000.0,
                                    b.minY * 1000.0, b.maxY * 1000.0,
                                    b.minZ * 1000.0, b.maxZ * 1000.0
                                )
                                val guideRes = SmartGuidesEngine.computeMoveSmartGuides(
                                    stationaryParts = env.getStationaryBoundsMm(),
                                    movingStartBoxMm = startBoxMm,
                                    rawDeltaXMm = (sOff.x + worldDelta.x) * 1000.0,
                                    rawDeltaYMm = (sOff.y + worldDelta.y) * 1000.0,
                                    rawDeltaZMm = (sOff.z + worldDelta.z) * 1000.0,
                                    activeAxes = activeAxes,
                                    snapThresholdMm = snapThresh,
                                    gridStepMm = env.getSnapGridMm()
                                )
                                env.setActiveSmartGuides(guideRes)
                                val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                                if (guideRes.didSnap && sig != env.getLastSmartGuideHapticSig() && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                                    env.setLastSmartGuideHapticSig(sig)
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                Float3(
                                    (guideRes.snappedDeltaXMm / 1000.0).toFloat(),
                                    (guideRes.snappedDeltaYMm / 1000.0).toFloat(),
                                    (guideRes.snappedDeltaZMm / 1000.0).toFloat()
                                )
                            } else {
                                env.setActiveSmartGuides(null)
                                val minCenterY = env.getBaseEditBox().heightY * 0.5f
                                val nextY = (env.getBaseEditBox().centerY + sOff.y + worldDelta.y)
                                    .coerceAtLeast(minCenterY) - env.getBaseEditBox().centerY
                                Float3(sOff.x + worldDelta.x, nextY, sOff.z + worldDelta.z)
                            }
                            env.setMovePreviewOffsetM(nextOff)
                        }
                        handle.isScale -> {
                            val sBox = touchState.startBox ?: return false
                            val minDimM = 0.02f
                            val scaleSens = env.getGizmoScalingSensitivity()
                            var candidateBox = when (handle) {
                                UniversalGizmoHandle.SCALE_X -> {
                                    val d = GizmoMath.applyScalingSensitivity(axisScreenDelta(pxEnd), scaleSens)
                                    val nextW = (sBox.widthX + d * 2f).coerceAtLeast(minDimM)
                                    val half = nextW * 0.5f
                                    sBox.copy(minX = sBox.centerX - half, maxX = sBox.centerX + half)
                                }
                                UniversalGizmoHandle.SCALE_Y -> {
                                    val d = GizmoMath.applyScalingSensitivity(axisScreenDelta(pyEnd), scaleSens)
                                    val nextH = (sBox.heightY + d * 2f).coerceAtLeast(minDimM)
                                    val nextMinY = if (sBox.minY <= 0.002f) 0f else (sBox.centerY - nextH * 0.5f).coerceAtLeast(0f)
                                    sBox.copy(minY = nextMinY, maxY = nextMinY + nextH)
                                }
                                UniversalGizmoHandle.SCALE_Z -> {
                                    val d = GizmoMath.applyScalingSensitivity(axisScreenDelta(pzEnd), scaleSens)
                                    val nextD = (sBox.depthZ + d * 2f).coerceAtLeast(minDimM)
                                    val half = nextD * 0.5f
                                    sBox.copy(minZ = sBox.centerZ - half, maxZ = sBox.centerZ + half)
                                }
                                else -> sBox
                            }
                            if (env.getSmartGuidesEnabled()) {
                                val snapThresh = (cameraManipulator.distance * 10.0).coerceIn(8.0, 22.0)
                                val startMm = PartBoundsMm(
                                    "start", "Selection",
                                    sBox.minX * 1000.0, sBox.maxX * 1000.0,
                                    sBox.minY * 1000.0, sBox.maxY * 1000.0,
                                    sBox.minZ * 1000.0, sBox.maxZ * 1000.0
                                )
                                val rawMm = PartBoundsMm(
                                    "raw", "Selection",
                                    candidateBox.minX * 1000.0, candidateBox.maxX * 1000.0,
                                    candidateBox.minY * 1000.0, candidateBox.maxY * 1000.0,
                                    candidateBox.minZ * 1000.0, candidateBox.maxZ * 1000.0
                                )
                                val guideRes = SmartGuidesEngine.computeResizeSmartGuides(
                                    stationaryParts = env.getStationaryBoundsMm(),
                                    startBoxMm = startMm,
                                    rawBoxMm = rawMm,
                                    draggedMinX = handle == UniversalGizmoHandle.SCALE_X,
                                    draggedMaxX = handle == UniversalGizmoHandle.SCALE_X,
                                    draggedMinY = false,
                                    draggedMaxY = handle == UniversalGizmoHandle.SCALE_Y,
                                    draggedMinZ = handle == UniversalGizmoHandle.SCALE_Z,
                                    draggedMaxZ = handle == UniversalGizmoHandle.SCALE_Z,
                                    minDimMm = minDimM * 1000.0,
                                    snapThresholdMm = snapThresh,
                                    gridStepMm = env.getSnapGridMm()
                                )
                                env.setActiveSmartGuides(guideRes)
                                candidateBox = BoxMeters(
                                    if (handle == UniversalGizmoHandle.SCALE_X) (guideRes.snappedBoxMm.minX / 1000.0).toFloat() else candidateBox.minX,
                                    if (handle == UniversalGizmoHandle.SCALE_X) (guideRes.snappedBoxMm.maxX / 1000.0).toFloat() else candidateBox.maxX,
                                    if (handle == UniversalGizmoHandle.SCALE_Y) (guideRes.snappedBoxMm.minY / 1000.0).toFloat() else candidateBox.minY,
                                    if (handle == UniversalGizmoHandle.SCALE_Y) (guideRes.snappedBoxMm.maxY / 1000.0).toFloat() else candidateBox.maxY,
                                    if (handle == UniversalGizmoHandle.SCALE_Z) (guideRes.snappedBoxMm.minZ / 1000.0).toFloat() else candidateBox.minZ,
                                    if (handle == UniversalGizmoHandle.SCALE_Z) (guideRes.snappedBoxMm.maxZ / 1000.0).toFloat() else candidateBox.maxZ
                                )
                            }
                            nextBox = candidateBox
                            env.setPreviewBox(nextBox)
                        }
                        handle.isRotate -> {
                            val axis = handle.axis ?: StudioArrayAxis.Y
                            val originPx = touchState.rotOriginPx ?: env.projectWorldToPx(touchState.rotGizmoOrigin)
                            val curDistPx = originPx?.let { hypot(event.x - it.x, event.y - it.y) } ?: touchState.rotBaseRadiusPx
                            val speedScale = GizmoMath.computeRotateDistanceSpeedScale(touchState.rotBaseRadiusPx, curDistPx)
                            val stepDeg = GizmoMath.computeRotationStepDeg(
                                dx = dx,
                                dy = dy,
                                tangentX = touchState.rotTangentX,
                                tangentY = touchState.rotTangentY,
                                baseRadiusPx = touchState.rotBaseRadiusPx,
                                curDistFromOriginPx = curDistPx,
                                baseDegPerPx = 0.65f,
                                rotationSensitivity = env.getGizmoRotationSensitivity()
                            )
                            val rawDeltaDeg = (touchState.rotRawAccumDeltaDeg + stepDeg).coerceIn(-360.0, 360.0)
                            touchState.rotRawAccumDeltaDeg = rawDeltaDeg
                            val snapRes = GizmoMath.snapWorldRotationAngle(
                                startAngleDeg = touchState.rotStartAngleDeg,
                                rawDeltaDeg = rawDeltaDeg
                            )
                            val deltaDeg = snapRes.snappedDeltaDeg
                            touchState.rotAccumDeltaDeg = deltaDeg
                            touchState.rotSpeedScale = speedScale
                            touchState.rotFingerPx = Offset(event.x, event.y)
                            val snapSig = if (snapRes.didSnap && snapRes.snappedWorldAngleDeg != null) {
                                "${axis.name}:${snapRes.snappedWorldAngleDeg.roundToInt()}"
                            } else ""
                            if (snapSig.isNotEmpty() && snapSig != touchState.lastRotSnapSig) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            touchState.lastRotSnapSig = snapSig
                            env.setActiveRotateProtractor(
                                RotateProtractorState(
                                    axis = axis,
                                    origin = touchState.rotGizmoOrigin,
                                    radiusM = touchState.rotRingRadiusM,
                                    startRadial = touchState.rotStartRadial,
                                    deltaDeg = deltaDeg,
                                    fingerPx = Offset(event.x, event.y),
                                    baseRadiusPx = touchState.rotBaseRadiusPx,
                                    speedScale = speedScale,
                                    color = handle.color,
                                    worldAngleDeg = snapRes.effectiveWorldAngleDeg,
                                    startAngleDeg = GizmoMath.normalizeAngle360(touchState.rotStartAngleDeg),
                                    alignKind = snapRes.alignKind,
                                    snappedWorldAngleDeg = snapRes.snappedWorldAngleDeg
                                )
                            )
                            if (env.getSelectedPartsList().size > 1) {
                                nextGrpRot = axis to deltaDeg
                                env.setGroupRotatePreview(nextGrpRot)
                            } else {
                                val st = touchState.startTilt
                                val qStart = FreeDesignEngine.eulerDegToQuat(st.rx, st.ry, st.rz)
                                val qDelta = FreeDesignEngine.axisAngleQuat(axis, deltaDeg)
                                nextTilt = FreeDesignEngine.quatToEulerDeg(FreeDesignEngine.mulQuat(qDelta, qStart))
                                env.setRotatePreviewTilt(nextTilt)
                            }
                        }
                    }
                    applyLive(
                        livePreviewBox = nextBox,
                        liveMoveOffset = nextOff,
                        liveRotateTilt = nextTilt,
                        liveGroupRotate = nextGrpRot,
                        isScalingLive = handle.isScale && env.getSelectedPartsList().isNotEmpty()
                    )
                    env.bumpProjectedTick()
                    true
                }
                touchState.mode == ActiveViewportTouchMode.MARQUEE_BOX -> {
                    if (hypot(event.x - touchState.prevX, event.y - touchState.prevY) >= 2f) {
                        touchState.prevX = event.x
                        touchState.prevY = event.y
                        env.marqueeEndState.value = Offset(event.x, event.y)
                    }
                    true
                }
                event.pointerCount >= 2 -> {
                    env.marqueeStartState.value = null
                    env.marqueeEndState.value = null
                    val x0 = event.getX(0)
                    val y0 = event.getY(0)
                    val x1 = event.getX(1)
                    val y1 = event.getY(1)
                    val midX = (x0 + x1) * 0.5f
                    val midY = (y0 + y1) * 0.5f
                    val span = hypot(x1 - x0, y1 - y0)
                    if (touchState.mode != ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM) {
                        touchState.mode = ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM
                        touchState.twoFingerUsed = true
                        touchState.prevMidX = midX
                        touchState.prevMidY = midY
                        touchState.prevSpan = span
                    } else {
                        cameraManipulator.panByScreenDelta(midX - touchState.prevMidX, midY - touchState.prevMidY)
                        if (touchState.prevSpan > 15f && span > 15f) {
                            val scale = (span / touchState.prevSpan).coerceIn(0.86f, 1.16f)
                            cameraManipulator.zoomByScaleFactor(scale)
                            if (env.getUseTrueOrtho2d()) {
                                val vp = env.getViewportSize()
                                env.applyProjectionFov(env.getActiveFovDeg(), vp.width, vp.height, true)
                            }
                        }
                        cameraNode.transform = cameraManipulator.getTransform()
                        env.bumpProjectedTick()
                        touchState.prevMidX = midX
                        touchState.prevMidY = midY
                        touchState.prevSpan = span
                    }
                    true
                }
                event.pointerCount == 1 -> {
                    if (touchState.mode == ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM) {
                        touchState.mode = ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN
                        touchState.prevX = event.x
                        touchState.prevY = event.y
                        true
                    } else if (touchState.mode == ActiveViewportTouchMode.NONE) {
                        val movedDist = hypot(event.x - touchState.downX, event.y - touchState.downY)
                        if (movedDist > env.touchSlopPx) {
                            if (env.getIsMultiSelectMode()) {
                                touchState.mode = ActiveViewportTouchMode.MARQUEE_BOX
                                touchState.prevX = event.x
                                touchState.prevY = event.y
                                env.marqueeStartState.value = Offset(touchState.downX, touchState.downY)
                                env.marqueeEndState.value = Offset(event.x, event.y)
                                true
                            } else {
                                touchState.mode = ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN
                                env.cancelSnapAnim()
                                orbitOrPanOneFinger(event.x - touchState.prevX, event.y - touchState.prevY, env)
                                cameraNode.transform = cameraManipulator.getTransform()
                                env.bumpProjectedTick()
                                touchState.prevX = event.x
                                touchState.prevY = event.y
                                true
                            }
                        } else {
                            false
                        }
                    } else if (touchState.mode == ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN) {
                        env.cancelSnapAnim()
                        orbitOrPanOneFinger(event.x - touchState.prevX, event.y - touchState.prevY, env)
                        cameraNode.transform = cameraManipulator.getTransform()
                        env.bumpProjectedTick()
                        touchState.prevX = event.x
                        touchState.prevY = event.y
                        true
                    } else false
                }
                else -> false
            }
        }
        MotionEvent.ACTION_POINTER_UP -> {
            if (touchState.mode == ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM) {
                if (event.pointerCount <= 2) {
                    val keepIdx = if (event.actionIndex == 0 && event.pointerCount > 1) 1 else 0
                    if (keepIdx < event.pointerCount) {
                        val kx = event.getX(keepIdx)
                        val ky = event.getY(keepIdx)
                        touchState.prevX = kx
                        touchState.prevY = ky
                        touchState.downX = kx
                        touchState.downY = ky
                    }
                    touchState.mode = ActiveViewportTouchMode.NONE
                }
                true
            } else false
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            val wasMode = touchState.mode
            val wasTwoFinger = touchState.twoFingerUsed
            touchState.mode = ActiveViewportTouchMode.NONE
            touchState.twoFingerUsed = false

            when (wasMode) {
                ActiveViewportTouchMode.MARQUEE_BOX -> {
                    val pA = env.marqueeStartState.value
                    val pB = if (event.actionMasked == MotionEvent.ACTION_UP) Offset(event.x, event.y) else env.marqueeEndState.value
                    env.marqueeStartState.value = null
                    env.marqueeEndState.value = null
                    if (event.actionMasked == MotionEvent.ACTION_UP && pA != null && pB != null) {
                        val draggedDist = hypot(pB.x - pA.x, pB.y - pA.y)
                        if (draggedDist >= env.touchSlopPx) {
                            val bindings = env.getPartBindings()
                            val hitIndices = env.collectMarqueePartIndices(pA, pB)
                            val hitIds = HashSet<String>(hitIndices.size)
                            for (idx in hitIndices) {
                                val id = bindings.getOrNull(idx)?.part?.id ?: continue
                                hitIds.add(id)
                            }
                            env.onMarqueeSelected(hitIds, env.getIsAdditiveMarquee())
                        }
                    }
                    true
                }
                ActiveViewportTouchMode.EDGE_GIZMO -> {
                    val committed = env.getPreviewBox()
                    val baseBox = env.getBaseEditBox()
                    val selParts = env.getSelectedPartsList()
                    env.setActiveResizerHandle(null)
                    env.setActiveSmartGuides(null)
                    env.setLastSmartGuideHapticSig("")
                    touchState.draggedResizerHandle = null
                    touchState.startBox = null
                    env.setPreviewBox(baseBox)
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        if (selParts.size > 1) {
                            env.onCommitGroupScale(
                                baseBox.centerX * 1000.0,
                                baseBox.centerY * 1000.0,
                                baseBox.centerZ * 1000.0,
                                baseBox.widthX * 1000.0,
                                baseBox.heightY * 1000.0,
                                baseBox.depthZ * 1000.0,
                                committed.centerX * 1000.0,
                                committed.centerY * 1000.0,
                                committed.centerZ * 1000.0,
                                committed.widthX * 1000.0,
                                committed.heightY * 1000.0,
                                committed.depthZ * 1000.0
                            )
                        } else {
                            env.onCommitEdgeResize(
                                env.getSelectedPart()?.id,
                                committed.widthX * 1000.0,
                                committed.heightY * 1000.0,
                                committed.depthZ * 1000.0,
                                committed.centerX * 1000.0,
                                committed.centerY * 1000.0,
                                committed.centerZ * 1000.0
                            )
                        }
                    }
                    true
                }
                ActiveViewportTouchMode.MOVE_GIZMO -> {
                    val selParts = env.getSelectedPartsList()
                    val sel = env.getSelectedPart()
                    val finalOffset = env.getMoveOffset()
                    env.setActiveMoveHandle(null)
                    env.setActiveSmartGuides(null)
                    env.setLastSmartGuideHapticSig("")
                    touchState.draggedMoveHandle = null
                    touchState.lockedGizmoSigns = null
                    env.setMovePreviewOffsetM(Float3(0f, 0f, 0f))
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        if (selParts.size > 1) {
                            env.onCommitGroupMove(
                                finalOffset.x * 1000.0,
                                finalOffset.y * 1000.0,
                                finalOffset.z * 1000.0
                            )
                        } else if (sel != null) {
                            env.onCommitPartMove(
                                sel.id,
                                sel.positionMm.x + finalOffset.x * 1000.0,
                                (sel.positionMm.y + finalOffset.y * 1000.0)
                                    .coerceAtLeast(env.getBaseEditBox().heightY * 500.0),
                                sel.positionMm.z + finalOffset.z * 1000.0
                            )
                        }
                    }
                    true
                }
                ActiveViewportTouchMode.ROTATE_GIZMO -> {
                    val selParts = env.getSelectedPartsList()
                    val sel = env.getSelectedPart()
                    val finalTilt = env.getRotatePreviewTilt()
                    val finalGroupRot = env.getGroupRotatePreview()
                    val curBox = env.getBaseEditBox()
                    env.setActiveRotAxis(null)
                    env.setActiveRotateProtractor(null)
                    touchState.draggedRotAxis = null
                    touchState.rotFingerPx = null
                    env.setRotatePreviewTilt(null)
                    env.setGroupRotatePreview(null)
                    if (selParts.size > 1 && finalGroupRot != null) {
                        env.onCommitGroupRotate(
                            finalGroupRot.first,
                            finalGroupRot.second,
                            curBox.centerX * 1000.0,
                            curBox.centerY * 1000.0,
                            curBox.centerZ * 1000.0
                        )
                    } else if (sel != null && finalTilt != null) {
                        env.onCommitPartRotate(sel.id, finalTilt.rx, finalTilt.ry, finalTilt.rz)
                    }
                    true
                }
                ActiveViewportTouchMode.UNIVERSAL_GIZMO -> {
                    val handle = touchState.draggedUniversalHandle
                    val selParts = env.getSelectedPartsList()
                    val selSingle = if (selParts.size == 1) selParts.first() else null
                    val finalOffset = env.getMoveOffset()
                    val committedBox = env.getPreviewBox()
                    val baseBox = env.getBaseEditBox()
                    val finalTilt = env.getRotatePreviewTilt()
                    val finalGroupRot = env.getGroupRotatePreview()
                    env.setActiveUniversalHandle(null)
                    env.setActiveRotateProtractor(null)
                    env.setActiveSmartGuides(null)
                    env.setLastSmartGuideHapticSig("")
                    touchState.draggedUniversalHandle = null
                    touchState.lockedGizmoSigns = null
                    touchState.rotFingerPx = null
                    touchState.rotRawAccumDeltaDeg = 0.0
                    touchState.rotStartAngleDeg = 0.0
                    touchState.lastRotSnapSig = ""
                    touchState.startBox = null
                    env.setPreviewBox(baseBox)
                    env.setMovePreviewOffsetM(Float3(0f, 0f, 0f))
                    env.setRotatePreviewTilt(null)
                    env.setGroupRotatePreview(null)
                    if (handle != null && event.actionMasked == MotionEvent.ACTION_UP) {
                        when {
                            handle.isMove -> {
                                if (selParts.size > 1) {
                                    env.onCommitGroupMove(
                                        finalOffset.x * 1000.0,
                                        finalOffset.y * 1000.0,
                                        finalOffset.z * 1000.0
                                    )
                                } else if (selSingle != null) {
                                    env.onCommitPartMove(
                                        selSingle.id,
                                        selSingle.positionMm.x + finalOffset.x * 1000.0,
                                        (selSingle.positionMm.y + finalOffset.y * 1000.0)
                                            .coerceAtLeast(baseBox.heightY * 500.0),
                                        selSingle.positionMm.z + finalOffset.z * 1000.0
                                    )
                                }
                            }
                            handle.isScale -> {
                                if (selParts.size > 1) {
                                    env.onCommitGroupScale(
                                        baseBox.centerX * 1000.0,
                                        baseBox.centerY * 1000.0,
                                        baseBox.centerZ * 1000.0,
                                        baseBox.widthX * 1000.0,
                                        baseBox.heightY * 1000.0,
                                        baseBox.depthZ * 1000.0,
                                        committedBox.centerX * 1000.0,
                                        committedBox.centerY * 1000.0,
                                        committedBox.centerZ * 1000.0,
                                        committedBox.widthX * 1000.0,
                                        committedBox.heightY * 1000.0,
                                        committedBox.depthZ * 1000.0
                                    )
                                } else if (selSingle != null) {
                                    env.onCommitUniversalScale(
                                        selSingle.id,
                                        committedBox.widthX * 1000.0,
                                        committedBox.heightY * 1000.0,
                                        committedBox.depthZ * 1000.0,
                                        committedBox.centerX * 1000.0,
                                        committedBox.centerY * 1000.0,
                                        committedBox.centerZ * 1000.0
                                    )
                                }
                            }
                            handle.isRotate -> {
                                if (selParts.size > 1 && finalGroupRot != null) {
                                    env.onCommitGroupRotate(
                                        finalGroupRot.first,
                                        finalGroupRot.second,
                                        baseBox.centerX * 1000.0,
                                        baseBox.centerY * 1000.0,
                                        baseBox.centerZ * 1000.0
                                    )
                                } else if (selSingle != null && finalTilt != null) {
                                    env.onCommitPartRotate(selSingle.id, finalTilt.rx, finalTilt.ry, finalTilt.rz)
                                }
                            }
                        }
                    }
                    true
                }
                ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN -> true
                ActiveViewportTouchMode.TWO_FINGER_PAN_ZOOM -> true
                ActiveViewportTouchMode.NONE -> wasTwoFinger
            }
        }
        else -> false
    }
}

private fun orbitOrPanOneFinger(dx: Float, dy: Float, env: ViewportTouchEnv) {
    if (env.getIsPanMode() || env.getUseTrueOrtho2d()) {
        env.cameraManipulator.panByScreenDelta(dx, dy)
    } else {
        val baseBox = env.getBaseEditBox()
        val moveOff = env.getMoveOffset()
        val gizmoPivot = if ((env.getIsTransformGizmoMode() || env.getIsMovePartMode() || env.getIsEdgeEditMode() || env.getIsRotatePartMode()) &&
            env.getSelectedPartsList().isNotEmpty()
        ) {
            Float3(
                baseBox.centerX + moveOff.x,
                baseBox.centerY + moveOff.y,
                baseBox.centerZ + moveOff.z
            )
        } else null
        if (gizmoPivot != null) {
            env.cameraManipulator.orbitAroundPivot(dx, dy, gizmoPivot)
        } else {
            env.cameraManipulator.orbitByScreenDelta(dx, dy)
        }
    }
}

internal fun handleViewportLongPress(motionEvent: MotionEvent, env: ViewportTouchEnv) {
    val touchState = env.touchState
    if (touchState.mode == ActiveViewportTouchMode.NONE && !touchState.twoFingerUsed) {
        val vp = env.getViewportSize()
        val targetId = pickPartByRay(
            cameraManipulator = env.cameraManipulator,
            fovDeg = env.getActiveFovDeg(),
            vpW = vp.width.toFloat(),
            vpH = vp.height.toFloat(),
            screenX = motionEvent.x,
            screenY = motionEvent.y,
            bindings = env.getPartBindings(),
            bvh = env.getPartBvh(),
            isOrtho = env.getUseTrueOrtho2d()
        )
        if (targetId != null) {
            touchState.longPressTriggered = true
            env.hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            env.onPartLongPressed(targetId)
        } else {
            // Long-press on empty grid activates multi-select & begins marquee drag immediately without releasing finger
            touchState.longPressTriggered = true
            touchState.mode = ActiveViewportTouchMode.MARQUEE_BOX
            touchState.prevX = motionEvent.x
            touchState.prevY = motionEvent.y
            env.marqueeStartState.value = Offset(motionEvent.x, motionEvent.y)
            env.marqueeEndState.value = Offset(motionEvent.x, motionEvent.y)
            env.hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            env.onEmptySpaceLongPressed()
        }
    }
}

internal fun handleViewportSingleTapConfirmed(motionEvent: MotionEvent, env: ViewportTouchEnv) {
    if (env.touchState.longPressTriggered) return
    val vp = env.getViewportSize()
    if (env.getIsTapeMeasureMode()) {
        val hit = pickPartHitByRay(
            cameraManipulator = env.cameraManipulator,
            fovDeg = env.getActiveFovDeg(),
            vpW = vp.width.toFloat(),
            vpH = vp.height.toFloat(),
            screenX = motionEvent.x,
            screenY = motionEvent.y,
            bindings = env.getPartBindings(),
            bvh = env.getPartBvh(),
            isOrtho = env.getUseTrueOrtho2d()
        )
        if (hit != null) {
            val binding = env.getPartBindings().firstOrNull { it.part.id == hit.partId }
            if (binding != null) {
                env.hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val boundsMm = bindingToBoundsMm(binding)
                val hitMm = Vec3Mm(
                    hit.worldHitM.x * 1000.0,
                    hit.worldHitM.y * 1000.0,
                    hit.worldHitM.z * 1000.0
                )
                env.onTapeMeasurePartTapped(binding.part.id, binding.part.name, boundsMm, hitMm)
            }
        }
    } else {
        val choolBindings = env.getChoolBindings()
        val hitJointBinding = if (env.getShowJointsInViewer() && choolBindings.isNotEmpty()) {
            val tapX = motionEvent.x
            val tapY = motionEvent.y
            val vpW = vp.width.toFloat()
            val vpH = vp.height.toFloat()
            val jointHitRadiusPx = env.jointHitRadiusPx
            val selParts = env.getSelectedPartsList()
            var best: ChoolNodeBinding? = null
            var bestScore = Float.POSITIVE_INFINITY
            for (cb in choolBindings) {
                val cPx = env.projectWorldToPx(Float3(cb.worldX, cb.worldY, cb.worldZ)) ?: continue
                if (cPx.x < -jointHitRadiusPx || cPx.x > vpW + jointHitRadiusPx ||
                    cPx.y < -jointHitRadiusPx || cPx.y > vpH + jointHitRadiusPx
                ) continue
                val dist = hypot(cPx.x - tapX, cPx.y - tapY)
                val matchesCenter = dist <= jointHitRadiusPx
                var insideBox = false
                if (!matchesCenter && cb.sizeX > 0f && cb.sizeY > 0f && cb.sizeZ > 0f) {
                    val hx = cb.sizeX * 0.5f
                    val hy = cb.sizeY * 0.5f
                    val hz = cb.sizeZ * 0.5f
                    var minSx = Float.POSITIVE_INFINITY
                    var maxSx = Float.NEGATIVE_INFINITY
                    var minSy = Float.POSITIVE_INFINITY
                    var maxSy = Float.NEGATIVE_INFINITY
                    for (sySign in -1..1 step 2) {
                        for (szSign in -1..1 step 2) {
                            for (sxSign in -1..1 step 2) {
                                val r = FreeDesignEngine.rotateVecByQuat(
                                    cb.totalQuat,
                                    (sxSign * hx).toDouble(),
                                    (sySign * hy).toDouble(),
                                    (szSign * hz).toDouble()
                                )
                                val pt = env.projectWorldToPx(
                                    Float3(
                                        cb.worldX + r.x.toFloat(),
                                        cb.worldY + r.y.toFloat(),
                                        cb.worldZ + r.z.toFloat()
                                    )
                                )
                                if (pt != null) {
                                    if (pt.x < minSx) minSx = pt.x
                                    if (pt.x > maxSx) maxSx = pt.x
                                    if (pt.y < minSy) minSy = pt.y
                                    if (pt.y > maxSy) maxSy = pt.y
                                }
                            }
                        }
                    }
                    val boxPad = 10f
                    insideBox = maxSx > minSx &&
                        tapX in (minSx - boxPad)..(maxSx + boxPad) &&
                        tapY in (minSy - boxPad)..(maxSy + boxPad)
                }
                if (matchesCenter || insideBox) {
                    val selBoost = if (
                        selParts.any {
                            it.id == cb.joint.tenonPartId || it.id == cb.joint.mortisePartId
                        }
                    ) -4f else 0f
                    val score = dist + selBoost
                    if (score < bestScore) {
                        bestScore = score
                        best = cb
                    }
                }
            }
            best
        } else {
            null
        }
        if (hitJointBinding != null) {
            env.hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            env.onJointClick(hitJointBinding.joint)
        } else {
            val tappedId = pickPartByRay(
                cameraManipulator = env.cameraManipulator,
                fovDeg = env.getActiveFovDeg(),
                vpW = vp.width.toFloat(),
                vpH = vp.height.toFloat(),
                screenX = motionEvent.x,
                screenY = motionEvent.y,
                bindings = env.getPartBindings(),
                bvh = env.getPartBvh(),
                isOrtho = env.getUseTrueOrtho2d()
            )
            if (tappedId == null) {
                env.onEmptySpaceTapped()
            } else {
                env.onPartTapped(tappedId)
            }
        }
    }
}

internal fun handleViewportDoubleTap(motionEvent: MotionEvent, env: ViewportTouchEnv) {
    val vp = env.getViewportSize()
    val targetId = pickPartByRay(
        cameraManipulator = env.cameraManipulator,
        fovDeg = env.getActiveFovDeg(),
        vpW = vp.width.toFloat(),
        vpH = vp.height.toFloat(),
        screenX = motionEvent.x,
        screenY = motionEvent.y,
        bindings = env.getPartBindings(),
        bvh = env.getPartBvh(),
        isOrtho = env.getUseTrueOrtho2d()
    )
    if (targetId != null) {
        env.onPartTapped(targetId)
        val binding = env.getPartBindings().firstOrNull { it.part.id == targetId }
        if (binding != null) {
            val center = Float3(binding.worldX, binding.worldY, binding.worldZ)
            val partMax = maxOf(binding.boxW, binding.boxH, binding.boxD).coerceAtLeast(0.18f)
            env.cameraManipulator.focusOnBox(center, partMax)
            env.cameraNode.transform = env.cameraManipulator.getTransform()
            env.applyProjectionFov(env.getActiveFovDeg(), vp.width, vp.height, env.getUseTrueOrtho2d())
            env.bumpProjectedTick()
        }
    } else {
        env.snapCameraSmooth(
            ViewCubeCameraPose(
                ViewCubeMath.HOME_YAW_RAD,
                ViewCubeMath.HOME_PITCH_RAD,
                ViewCubeMath.HOME_ROLL_RAD
            ),
            true
        )
    }
}
