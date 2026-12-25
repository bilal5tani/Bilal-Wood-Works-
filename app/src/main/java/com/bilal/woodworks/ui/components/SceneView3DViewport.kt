package com.bilal.woodworks.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Window
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.ui.theme.LocalGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.blurBitmapWithLuma
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.roundToInt
import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.GizmoAxisSigns
import com.bilal.woodworks.domain.calc.GizmoMath
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.MarqueeFrustum
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.RotationAlignKind
import com.bilal.woodworks.domain.calc.SmartGuideAxis
import com.bilal.woodworks.domain.calc.SmartGuidesEngine
import com.bilal.woodworks.domain.calc.SmartGuidesResult
import com.bilal.woodworks.domain.calc.SpatialBvh
import com.bilal.woodworks.domain.calc.TapeAnchor
import com.bilal.woodworks.domain.calc.TapeMeasurement
import com.bilal.woodworks.domain.calc.Vec3Mm
import com.bilal.woodworks.domain.calc.ViewCubeBasis
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeFace
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
// Unified Joinery uses JointType (imported above)
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Skybox
import com.google.android.filament.Texture
import com.google.android.filament.utils.TextureType
import dev.romainguy.kotlin.math.Float2
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Mat4
import dev.romainguy.kotlin.math.Quaternion
import dev.romainguy.kotlin.math.cross
import dev.romainguy.kotlin.math.lookAt
import dev.romainguy.kotlin.math.normalize
import io.github.sceneview.Scene
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.gesture.CameraGestureDetector
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.math.Transform
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.LightNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.RenderableNode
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class MoveAxisHandle(val label: String, val axis: Float3?, val color: Color) {
    X("Move X", Float3(1f, 0f, 0f), Color(0xFFEF4444)),
    Y("Move Y", Float3(0f, 1f, 0f), Color(0xFF16A34A)),
    Z("Move Z", Float3(0f, 0f, 1f), Color(0xFF2563EB)),
    FREE_XZ("Move XZ", null, Color(0xFFE8A33D))
}

private enum class ActiveViewportTouchMode {
    NONE,
    EDGE_GIZMO,
    MOVE_GIZMO,
    ROTATE_GIZMO,
    UNIVERSAL_GIZMO,
    MARQUEE_BOX,
    CAMERA_ORBIT_OR_PAN,
    TWO_FINGER_PAN_ZOOM
}

private class ViewportTouchState {
    var mode: ActiveViewportTouchMode = ActiveViewportTouchMode.NONE
    var twoFingerUsed: Boolean = false
    var longPressTriggered: Boolean = false
    var downX: Float = 0f
    var downY: Float = 0f
    var prevX: Float = 0f
    var prevY: Float = 0f
    var prevMidX: Float = 0f
    var prevMidY: Float = 0f
    var prevSpan: Float = 0f

    // Gizmo drag baselines
    var dragTotalDx: Float = 0f
    var dragTotalDy: Float = 0f
    var startBox: BoxMeters? = null
    var draggedResizerHandle: BoundingBoxResizerHandle? = null
    var resizerP0: Offset? = null
    var resizerPxEnd: Offset? = null
    var resizerPyEnd: Offset? = null
    var resizerPzEnd: Offset? = null

    var draggedMoveHandle: MoveAxisHandle? = null
    var draggedUniversalHandle: UniversalGizmoHandle? = null
    var startMoveOffset: Float3 = Float3(0f, 0f, 0f)
    var moveP0: Offset? = null
    var movePxEnd: Offset? = null
    var movePyEnd: Offset? = null
    var movePzEnd: Offset? = null

    var draggedRotAxis: StudioArrayAxis? = null
    var rotTangentX: Float = 1f
    var rotTangentY: Float = 0f
    var startTilt: RotationDeg = RotationDeg()
    var rotOriginPx: Offset? = null
    var rotBaseRadiusPx: Float = 80f
    var rotStartRadial: Float3 = Float3(1f, 0f, 0f)
    var rotAccumDeltaDeg: Double = 0.0
    var rotRawAccumDeltaDeg: Double = 0.0
    var rotStartAngleDeg: Double = 0.0
    var lastRotSnapSig: String = ""
    var rotSpeedScale: Float = 1f
    var rotFingerPx: Offset? = null
    var rotRingRadiusM: Float = 0.25f
    var rotGizmoOrigin: Float3 = Float3(0f, 0f, 0f)
    var lastGizmoSigns: GizmoAxisSigns = GizmoAxisSigns()
    var lockedGizmoSigns: GizmoAxisSigns? = null

    var lastFrameCamTargetX: Float = Float.NaN
    var lastFrameCamTargetY: Float = Float.NaN
    var lastFrameCamTargetZ: Float = Float.NaN
    var lastFrameCamDist: Float = Float.NaN
    var lastFrameCamYaw: Float = Float.NaN
    var lastFrameCamPitch: Float = Float.NaN
    var lastFrameOpenProg: Float = -1f
}

private data class BoxMeters(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val widthX: Float get() = (maxX - minX).coerceAtLeast(0.001f)
    val heightY: Float get() = (maxY - minY).coerceAtLeast(0.001f)
    val depthZ: Float get() = (maxZ - minZ).coerceAtLeast(0.001f)
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f

    fun corners(): List<Float3> = listOf(
        Float3(minX, minY, minZ),
        Float3(maxX, minY, minZ),
        Float3(maxX, maxY, minZ),
        Float3(minX, maxY, minZ),
        Float3(minX, minY, maxZ),
        Float3(maxX, minY, maxZ),
        Float3(maxX, maxY, maxZ),
        Float3(minX, maxY, maxZ)
    )
}

private class WoodCraftCameraManipulator(
    initialCenterY: Float,
    initialMaxDimM: Float
) : CameraGestureDetector.CameraManipulator {

    var target = Float3(0f, initialCenterY, 0f)
    var distance = (initialMaxDimM * 1.85f).coerceIn(0.35f, 16f)
    var yawRad = ViewCubeMath.HOME_YAW_RAD
    var pitchRad = ViewCubeMath.HOME_PITCH_RAD
    var rollRad = ViewCubeMath.HOME_ROLL_RAD
    var minDist = 0.20f
    var maxDist = 80f
    var sensitivity = 1.0f
    var forcePanMode = false

    private var viewportW = 1
    private var viewportH = 1
    private var lastGrabX = 0
    private var lastGrabY = 0
    private var isStrafe = false
    private var isGrabbing = false
    private var lastScrollDelta = 0f

    fun resetToPreset(preset: CameraPreset, maxDimM: Float, centerTarget: Float3, use2dOrtho: Boolean = false) {
        target = centerTarget
        maxDist = (maxDimM * 45f).coerceAtLeast(80f)
        distance = when {
            use2dOrtho -> (maxDimM * 5.8f).coerceIn(1.2f, maxDist)
            preset == CameraPreset.PERSPECTIVE -> (maxDimM * 1.42f).coerceIn(0.30f, maxDist)
            else -> (maxDimM * 2.30f).coerceIn(0.40f, maxDist)
        }
        rollRad = 0f
        when (preset) {
            CameraPreset.ISOMETRIC -> {
                yawRad = ViewCubeMath.HOME_YAW_RAD
                pitchRad = ViewCubeMath.HOME_PITCH_RAD
            }
            CameraPreset.PERSPECTIVE -> {
                yawRad = 0.72f
                pitchRad = 0.24f
            }
            CameraPreset.TOP -> {
                yawRad = 0f
                pitchRad = ViewCubeMath.TOP_PITCH_RAD
            }
            CameraPreset.LEFT -> {
                yawRad = (-PI / 2.0).toFloat()
                pitchRad = 0f
            }
            CameraPreset.RIGHT -> {
                yawRad = (PI / 2.0).toFloat()
                pitchRad = 0f
            }
            CameraPreset.BOTTOM -> {
                yawRad = 0f
                pitchRad = ViewCubeMath.BOTTOM_PITCH_RAD
            }
            CameraPreset.FRONT -> {
                yawRad = 0f
                pitchRad = 0f
            }
            CameraPreset.BACK -> {
                yawRad = PI.toFloat()
                pitchRad = 0f
            }
        }
    }

    fun basis(): ViewCubeBasis = ViewCubeMath.computeCameraBasis(yawRad, pitchRad, rollRad)

    fun currentPose(): ViewCubeCameraPose = ViewCubeCameraPose(yawRad, pitchRad, rollRad)

    fun focusOnBox(center: Float3, partMaxDimM: Float) {
        target = center
        distance = (partMaxDimM * 1.85f).coerceIn(0.28f, maxDist)
    }

    fun eyeWorldPos(): Float3 = currentEye()

    private fun currentEye(): Float3 {
        val cosP = cos(pitchRad)
        return Float3(
            target.x + distance * cosP * sin(yawRad),
            target.y + distance * sin(pitchRad),
            target.z + distance * cosP * cos(yawRad)
        )
    }

    var orthoHalfHeightM: Float = 0f

    fun panByScreenDelta(dxPx: Float, dyPx: Float) {
        val b = basis()
        val right = Float3(b.right.x, b.right.y, b.right.z)
        val camUp = Float3(b.up.x, b.up.y, b.up.z)
        val h = viewportH.coerceAtLeast(240).toFloat()
        val metersPerPx = if (orthoHalfHeightM > 0f) {
            (orthoHalfHeightM * 2f) / h
        } else {
            ((distance * 0.95f) / h) * sensitivity
        }
        target = Float3(
            target.x - right.x * dxPx * metersPerPx + camUp.x * dyPx * metersPerPx,
            (target.y - right.y * dxPx * metersPerPx + camUp.y * dyPx * metersPerPx).coerceIn(-2f, 5f),
            target.z - right.z * dxPx * metersPerPx + camUp.z * dyPx * metersPerPx
        )
    }

    private fun rotateAroundAxis(v: Float3, axisUnit: Float3, angleRad: Float): Float3 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        val d = axisUnit.x * v.x + axisUnit.y * v.y + axisUnit.z * v.z
        val cx = axisUnit.y * v.z - axisUnit.z * v.y
        val cy = axisUnit.z * v.x - axisUnit.x * v.z
        val cz = axisUnit.x * v.y - axisUnit.y * v.x
        return Float3(
            v.x * c + cx * s + axisUnit.x * d * (1f - c),
            v.y * c + cy * s + axisUnit.y * d * (1f - c),
            v.z * c + cz * s + axisUnit.z * d * (1f - c)
        )
    }

    fun orbitByScreenDelta(dxPx: Float, dyPx: Float) {
        val step = 0.0065f * sensitivity
        yawRad = ViewCubeMath.wrapAnglePi(yawRad - dxPx * step)
        pitchRad = (pitchRad + dyPx * step).coerceIn(ViewCubeMath.BOTTOM_PITCH_RAD, ViewCubeMath.TOP_PITCH_RAD)
    }

    fun orbitAroundPivot(dxPx: Float, dyPx: Float, pivot: Float3) {
        val step = 0.0065f * sensitivity
        val dYaw = -dxPx * step
        val nextPitch = (pitchRad + dyPx * step).coerceIn(ViewCubeMath.BOTTOM_PITCH_RAD, ViewCubeMath.TOP_PITCH_RAD)
        val dPitch = nextPitch - pitchRad

        val eye = currentEye()
        val pe = eye - pivot
        val pt = target - pivot

        val cosY = cos(dYaw)
        val sinY = sin(dYaw)
        val peYaw = Float3(
            pe.x * cosY + pe.z * sinY,
            pe.y,
            -pe.x * sinY + pe.z * cosY
        )
        val ptYaw = Float3(
            pt.x * cosY + pt.z * sinY,
            pt.y,
            -pt.x * sinY + pt.z * cosY
        )

        val newYaw = ViewCubeMath.wrapAnglePi(yawRad + dYaw)
        val rightAxis = Float3(cos(newYaw), 0f, -sin(newYaw))
        val peFinal = rotateAroundAxis(peYaw, rightAxis, -dPitch)
        val ptFinal = rotateAroundAxis(ptYaw, rightAxis, -dPitch)

        val newEye = pivot + peFinal
        val newTarget = pivot + ptFinal
        val offset = newEye - newTarget
        target = newTarget
        distance = sqrt(offset.x * offset.x + offset.y * offset.y + offset.z * offset.z)
            .coerceIn(minDist, maxDist)
        yawRad = newYaw
        pitchRad = nextPitch
    }

    fun zoomByScaleFactor(factor: Float) {
        if (factor > 0.01f) {
            distance = (distance / factor).coerceIn(minDist, maxDist)
        }
    }

    override fun setViewport(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
    }

    override fun getTransform(): Mat4 {
        val b = basis()
        return lookAt(currentEye(), target, Float3(b.up.x, b.up.y, b.up.z))
    }

    override fun grabBegin(x: Int, y: Int, strafe: Boolean) = Unit

    override fun grabUpdate(x: Int, y: Int) = Unit

    override fun grabEnd() = Unit

    override fun scrollBegin(x: Int, y: Int, scrollDelta: Float) = Unit

    override fun scrollUpdate(x: Int, y: Int, scrollDelta: Float, prevScrollDelta: Float) = Unit

    override fun scrollEnd() = Unit

    override fun update(deltaTime: Float) = Unit
}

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
    lightingPreset: com.bilal.woodworks.data.local.prefs.LightingPreset = com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO,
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
    modifier: Modifier = Modifier,
    overlayContent: @Composable BoxScope.() -> Unit = {}
) {
    val openProgress by animateFloatAsState(
        targetValue = if (doorsOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "door_open_anim"
    )

    val modelView = rememberView(engine)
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
        val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
        val rig = lightingRigFor(lightingPreset)
        // Stronger shadow intensity deepens contrast by easing fill light slightly
        val contrastScale = (1.35f - shadowIntensity.coerceIn(0.15f, 1.0f) * 0.65f).coerceIn(0.55f, 1.25f)
        val keyDir = resolveKeyLightDirection(lightAzimuthDeg, lightElevationDeg)
        val fillDir = resolveFillLightDirection(lightAzimuthDeg)
        val rimDir = resolveRimLightDirection(lightAzimuthDeg)
        val shouldCast = shadowsEnabled && !isWireframeMode

        val lm = engine.lightManager
        val mainInst = lm.getInstance(mainLightNode.entity)
        if (mainInst != 0) {
            lm.setDirection(mainInst, keyDir.x, keyDir.y, keyDir.z)
            lm.setColor(mainInst, rig.keyColor.red, rig.keyColor.green, rig.keyColor.blue)
            lm.setIntensity(mainInst, rig.keyIntensity * mult)
            lm.setShadowCaster(mainInst, shouldCast)
        }
        val fillInst = lm.getInstance(fillLightNode.entity)
        if (fillInst != 0) {
            lm.setDirection(fillInst, fillDir.x, fillDir.y, fillDir.z)
            lm.setColor(fillInst, rig.fillColor.red, rig.fillColor.green, rig.fillColor.blue)
            lm.setIntensity(fillInst, rig.fillIntensity * mult * contrastScale)
            lm.setShadowCaster(fillInst, false)
        }
        val rimInst = lm.getInstance(backLightNode.entity)
        if (rimInst != 0) {
            lm.setDirection(rimInst, rimDir.x, rimDir.y, rimDir.z)
            lm.setColor(rimInst, rig.rimColor.red, rig.rimColor.green, rig.rimColor.blue)
            lm.setIntensity(rimInst, rig.rimIntensity * mult)
            lm.setShadowCaster(rimInst, false)
        }
    }

    val studioEnvironment = remember(
        environmentLoader,
        engine,
        viewportTheme,
        lightingBrightness,
        lightingPreset,
        shadowIntensity
    ) {
        val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
        val rig = lightingRigFor(lightingPreset)
        val ambientScale = (1.28f - shadowIntensity.coerceIn(0.15f, 1.0f) * 0.52f).coerceIn(0.62f, 1.2f)
        val (skyR, skyG, skyB) = when (viewportTheme) {
            ViewportTheme.WARM_STUDIO -> Triple(0.94f, 0.91f, 0.86f)
            ViewportTheme.LIGHT_CAD -> Triple(0.95f, 0.97f, 0.99f)
            ViewportTheme.DARK_STUDIO -> Triple(0.14f, 0.16f, 0.19f)
        }
        val tintedR = (skyR * rig.skyBias.x).coerceIn(0.05f, 1.0f)
        val tintedG = (skyG * rig.skyBias.y).coerceIn(0.05f, 1.0f)
        val tintedB = (skyB * rig.skyBias.z).coerceIn(0.05f, 1.0f)
        val indirectLight = IndirectLight.Builder()
            .irradiance(
                2,
                floatArrayOf(
                    0.92f * rig.skyBias.x, 0.90f * rig.skyBias.y, 0.86f * rig.skyBias.z,
                    0.20f, 0.20f, 0.18f,
                    0.06f, 0.06f, 0.06f,
                    0.04f, 0.04f, 0.04f
                )
            )
            .intensity(rig.indirectIntensity * mult * ambientScale)
            .build(engine)
        val skybox = Skybox.Builder()
            .color(tintedR, tintedG, tintedB, 1.0f)
            .build(engine)
        environmentLoader.createEnvironment(
            indirectLight = indirectLight,
            skybox = skybox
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

    var projectedTick by remember { mutableLongStateOf(0L) }
    var usePerspectiveFov by remember(cameraPreset) {
        mutableStateOf(cameraPreset == CameraPreset.PERSPECTIVE)
    }
    var useTrueOrtho2d by remember(cameraPreset) {
        mutableStateOf(
            cameraPreset == CameraPreset.TOP ||
                cameraPreset == CameraPreset.BOTTOM ||
                cameraPreset == CameraPreset.LEFT ||
                cameraPreset == CameraPreset.RIGHT
        )
    }
    var activeFovDeg by remember(cameraPreset) {
        mutableDoubleStateOf(
            when (cameraPreset) {
                CameraPreset.PERSPECTIVE -> 52.0
                CameraPreset.TOP, CameraPreset.BOTTOM, CameraPreset.LEFT, CameraPreset.RIGHT -> 8.0
                else -> 22.0
            }
        )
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
        if (vpW <= 10 || vpH <= 10) return
        val aspect = vpW.toDouble() / vpH.toDouble()
        runCatching {
            if (ortho2d) {
                val halfH = (cameraManipulator.distance.toDouble() * tan(Math.toRadians(fovDeg.coerceIn(2.0, 60.0) * 0.5)))
                    .coerceIn(0.08, 120.0)
                val halfW = halfH * aspect
                cameraManipulator.orthoHalfHeightM = halfH.toFloat()
                cameraNode.camera.setProjection(
                    com.google.android.filament.Camera.Projection.ORTHO,
                    -halfW,
                    halfW,
                    -halfH,
                    halfH,
                    0.03,
                    300.0
                )
            } else {
                cameraManipulator.orthoHalfHeightM = 0f
                cameraNode.setProjection(
                    fovDeg,
                    aspect,
                    0.03,
                    300.0,
                    com.google.android.filament.Camera.Fov.VERTICAL
                )
            }
        }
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

    fun computeProductBoundsM(): Pair<Float3, Float3> {
        val bList = partBindingsRef[0]
        if (bList.isNotEmpty()) {
            var minX = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            var minZ = Float.POSITIVE_INFINITY
            var maxZ = Float.NEGATIVE_INFINITY
            for (b in bList) {
                val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
                val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
                val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
                val ex = (abs(ax.x) + abs(ay.x) + abs(az.x)).toFloat()
                val ey = (abs(ax.y) + abs(ay.y) + abs(az.y)).toFloat()
                val ez = (abs(ax.z) + abs(ay.z) + abs(az.z)).toFloat()
                minX = min(minX, b.worldX - ex)
                maxX = max(maxX, b.worldX + ex)
                minY = min(minY, b.worldY - ey)
                maxY = max(maxY, b.worldY + ey)
                minZ = min(minZ, b.worldZ - ez)
                maxZ = max(maxZ, b.worldZ + ez)
            }
            if (minX.isFinite() && maxX.isFinite() && minY.isFinite() && maxY.isFinite() && minZ.isFinite() && maxZ.isFinite()) {
                val c = Float3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
                val h = Float3(
                    ((maxX - minX) * 0.5f).coerceAtLeast(0.08f),
                    ((maxY - minY) * 0.5f).coerceAtLeast(0.08f),
                    ((maxZ - minZ) * 0.5f).coerceAtLeast(0.08f)
                )
                return c to h
            }
        }
        val ab = actualBoundsMm
        return if (ab != null) {
            val (c, d) = ab
            Float3((c.x / 1000.0).toFloat(), (c.y / 1000.0).toFloat(), (c.z / 1000.0).toFloat()) to
                Float3(
                    (d.widthX / 2000.0).toFloat().coerceAtLeast(0.08f),
                    (d.heightY / 2000.0).toFloat().coerceAtLeast(0.08f),
                    (d.depthZ / 2000.0).toFloat().coerceAtLeast(0.08f)
                )
        } else {
            val h = (framingMaxDimM * 0.5f).coerceAtLeast(0.14f)
            centerTarget to Float3(h, h, h)
        }
    }

    fun computeFitDistance(
        pose: ViewCubeCameraPose,
        halfExtents: Float3,
        fovDeg: Double,
        isOrtho2d: Boolean,
        fillFraction: Float = 0.68f
    ): Float {
        val basis = ViewCubeMath.computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
        val projHalfW = abs(basis.right.x) * halfExtents.x + abs(basis.right.y) * halfExtents.y + abs(basis.right.z) * halfExtents.z
        val projHalfH = abs(basis.up.x) * halfExtents.x + abs(basis.up.y) * halfExtents.y + abs(basis.up.z) * halfExtents.z
        val projHalfD = abs(basis.forwardToEye.x) * halfExtents.x + abs(basis.forwardToEye.y) * halfExtents.y + abs(basis.forwardToEye.z) * halfExtents.z
        val vpW = viewportSize.width.toFloat()
        val vpH = viewportSize.height.toFloat()
        val aspect = if (vpW > 10f && vpH > 10f) (vpW / vpH).coerceIn(0.35f, 3.0f) else 1.0f
        val tanHalfV = tan(Math.toRadians(fovDeg.coerceIn(2.0, 90.0) * 0.5)).toFloat().coerceAtLeast(1e-3f)
        val tanHalfH = tanHalfV * aspect
        val fill = fillFraction.coerceIn(0.35f, 0.90f)
        val rawDist = if (isOrtho2d) {
            val neededHalfH = max(projHalfH / fill, projHalfW / (aspect * fill))
            neededHalfH / tanHalfV
        } else {
            val distV = projHalfH / (tanHalfV * fill) + projHalfD
            val distH = projHalfW / (tanHalfH * fill) + projHalfD
            max(distV, distH)
        }
        val maxAllowed = max(cameraManipulator.maxDist, rawDist * 1.25f)
        cameraManipulator.maxDist = maxAllowed
        return rawDist.coerceIn(0.28f, maxAllowed)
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
        val (goalTarget, goalHalfExtents) = computeProductBoundsM()
        val goalDist = computeFitDistance(
            pose = targetPose,
            halfExtents = goalHalfExtents,
            fovDeg = activeFovDeg,
            isOrtho2d = useTrueOrtho2d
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

        val (goalTarget, goalHalfExtents) = computeProductBoundsM()
        val goalDist = if (resetTargetAndDist) {
            computeFitDistance(
                pose = targetPose,
                halfExtents = goalHalfExtents,
                fovDeg = targetFov,
                isOrtho2d = targetOrtho2d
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

    // Sync camera presets & manual Reset View trigger:
    // snap immediately on initial load / design switch, smoothly animate on preset changes.
    LaunchedEffect(cameraPreset, cameraPresetTrigger, resetCameraTrigger, design.id) {
        val is2dOrthoView = cameraPreset == CameraPreset.TOP ||
            cameraPreset == CameraPreset.BOTTOM ||
            cameraPreset == CameraPreset.LEFT ||
            cameraPreset == CameraPreset.RIGHT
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
            applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height, ortho2d = is2dOrthoView)
            cameraNode.transform = cameraManipulator.getTransform()
            projectedTick++
            lastLoadedDesignId = design.id
        } else {
            val targetPose = when (cameraPreset) {
                CameraPreset.ISOMETRIC -> ViewCubeCameraPose(ViewCubeMath.HOME_YAW_RAD, ViewCubeMath.HOME_PITCH_RAD, 0f)
                CameraPreset.PERSPECTIVE -> ViewCubeCameraPose(0.72f, 0.24f, 0f)
                CameraPreset.TOP -> ViewCubeCameraPose(0f, ViewCubeMath.TOP_PITCH_RAD, 0f)
                CameraPreset.LEFT -> ViewCubeCameraPose((-PI / 2.0).toFloat(), 0f, 0f)
                CameraPreset.RIGHT -> ViewCubeCameraPose((PI / 2.0).toFloat(), 0f, 0f)
                CameraPreset.BOTTOM -> ViewCubeCameraPose(0f, ViewCubeMath.BOTTOM_PITCH_RAD, 0f)
                CameraPreset.FRONT -> ViewCubeCameraPose(0f, 0f, 0f)
                CameraPreset.BACK -> ViewCubeCameraPose(PI.toFloat(), 0f, 0f)
            }
            snapToCameraView(
                targetPose = targetPose,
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

    // Zoom onto selected part(s) when user clicks "Zoom Part"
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

    // Theme-balanced wireframe palette & cached Filament materials (zero leaks, instant theme switching)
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
    val wireSelectedMat = wireMats.selected
    val wireCompMat = wireMats.comp
    val wireDefaultMat = wireMats.default
    val axisXMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFFEF4444), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val axisYMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF16A34A), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val axisZMat = remember(materialLoader) {
        materialLoader.createColorInstance(color = Color(0xFF2563EB), metallic = 0f, roughness = 0.95f, reflectance = 0f)
    }
    val choolSelectedMat = wireMats.choolSelected
    val choolMortiseMat = wireMats.choolMortise
    val choolHalfLapMat = wireMats.choolHalfLap
    val choolDovetailMat = wireMats.choolDovetail
    val choolDadoMat = wireMats.choolDado
    val choolShoulderMat = wireMats.choolShoulder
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
        val mat = if (tex != null) {
            materialLoader.createImageInstance(tex)
        } else {
            wireSelectedMat
        }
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

    // Dynamic soft projected floor shadow reacting to actual furniture silhouette, sun angle & preset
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

    // Sync Filament shadow casting/receiving flags instantaneously on all part meshes
    LaunchedEffect(partBindings, shadowsEnabled, isWireframeMode) {
        val rm = engine.renderableManager
        val enableShadows = shadowsEnabled && !isWireframeMode
        partBindings.forEach { binding ->
            val inst = rm.getInstance(binding.node.entity)
            if (inst != 0) {
                val isGlass = binding.part.materialCategory == MaterialCategory.GLASS
                rm.setCastShadows(inst, enableShadows && !isGlass)
                rm.setReceiveShadows(inst, enableShadows)
            }
        }
    }

    // Manage 3D Floor Grid and X/Y/Z Origin Axes
    LaunchedEffect(showGrid, gridSpacingMm, showAxes, viewportTheme, maxDimM, isWireframeMode) {
        if (gridNodes.isNotEmpty()) {
            childNodes.removeAll(gridNodes.toSet())
            gridNodes.clear()
        }
        val stepM = (gridSpacingMm.coerceIn(25, 600) / 1000f)
        val halfCells = ((maxOf(maxDimM * 1.4f, 1.5f) / stepM).roundToInt()).coerceIn(6, 28)
        val halfExtent = halfCells * stepM

        if (showGrid) {
            val (minorColor, majorColor) = if (isWireframeMode) {
                wirePalette.gridMinor to wirePalette.gridMajor
            } else {
                when (viewportTheme) {
                    ViewportTheme.WARM_STUDIO -> Color(0xFFC9BCA9) to Color(0xFF9C8B75)
                    ViewportTheme.LIGHT_CAD -> Color(0xFFCBD5E1) to Color(0xFF94A3B8)
                    ViewportTheme.DARK_STUDIO -> Color(0xFF394252) to Color(0xFF5A687D)
                }
            }
            val minorMat = materialLoader.createColorInstance(minorColor, metallic = 0f, roughness = 0.95f, reflectance = 0f)
            val majorMat = materialLoader.createColorInstance(majorColor, metallic = 0f, roughness = 0.95f, reflectance = 0f)
            val minorGeom = buildFloorGridGeometry(engine, halfCells, stepM, yM = -0.002f, majorOnly = false, majorEvery = 4)
            val majorGeom = buildFloorGridGeometry(engine, halfCells, stepM, yM = -0.0015f, majorOnly = true, majorEvery = 4)
            minorGeom?.let { g ->
                GeometryNode(engine = engine, geometry = g, materialInstance = minorMat).also {
                    gridNodes.add(it)
                    childNodes.add(it)
                }
            }
            majorGeom?.let { g ->
                GeometryNode(engine = engine, geometry = g, materialInstance = majorMat).also {
                    gridNodes.add(it)
                    childNodes.add(it)
                }
            }
        }

        if (showAxes) {
            val axisLen = halfExtent.coerceAtLeast(1.2f)
            val xGeom = buildAxisLineGeometry(engine, Float3(-axisLen, -0.001f, 0f), Float3(axisLen, -0.001f, 0f))
            val zGeom = buildAxisLineGeometry(engine, Float3(0f, -0.001f, -axisLen), Float3(0f, -0.001f, axisLen))
            val yGeom = buildAxisLineGeometry(engine, Float3(0f, 0f, 0f), Float3(0f, 0.35f, 0f))
            listOf(
                xGeom to axisXMat,
                zGeom to axisZMat,
                yGeom to axisYMat
            ).forEach { (geom, mat) ->
                GeometryNode(engine = engine, geometry = geom, materialInstance = mat).also {
                    gridNodes.add(it)
                    childNodes.add(it)
                }
            }
        }
    }

    // Rebuild 3D geometry nodes when design, materials, wireframe toggle, joinery, or theme change (NOT on selection changes)
    LaunchedEffect(design.parts, design.hardwareAttachments, rates, isWireframeMode, choolJoints, viewportTheme) {
        val oldNodes = (partNodesMap.keys + extraPartNodes).distinct()
        partNodesMap.clear()
        extraPartNodes.clear()
        if (oldNodes.isNotEmpty()) {
            childNodes.removeAll(oldNodes.toSet())
            oldNodes.forEach { n -> runCatching { n.destroy() } }
        }
        activePartMaterials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
        activePartMaterials.clear()

        val leafBounds = mutableMapOf<String, Pair<Float, Float>>()
        design.parts.forEach { p ->
            if (p.groupId.startsWith("leaf_") || p.groupId.startsWith("pane_")) {
                val (bw, _, _) = resolveBoxDimensionsM(p)
                val cx = (p.positionMm.x / 1000.0).toFloat()
                val minX = cx - bw / 2f
                val maxX = cx + bw / 2f
                val existing = leafBounds[p.groupId]
                leafBounds[p.groupId] = if (existing == null) {
                    minX to maxX
                } else {
                    minOf(existing.first, minX) to maxOf(existing.second, maxX)
                }
            }
        }

        val nodesToAdd = ArrayList<Node>(design.parts.size + choolJoints.size * 4)
        val newBindings = ArrayList<PartNodeBinding>(design.parts.size)
        val pendingMortiseCavities = ArrayList<Pair<String, MortiseNodeBinding>>(choolJoints.size)
        val carvedMortisePartIds = HashSet<String>(choolJoints.size)
        design.parts.forEach { part ->
            val (boxW, boxH, boxD) = resolveBoxDimensionsM(part)
            val factoryHex = MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
            val rateHex = rates[part.materialId]?.colorHex
            val explicitFinish = MaterialFinishCatalog.findById(part.surfaceFinishId)
            val hasCustomRateColor = rateHex != null && rateHex != factoryHex
            val resolvedFinish = explicitFinish ?: if (part.customColorHex == null && !hasCustomRateColor) {
                MaterialFinishCatalog.defaultFinishForMaterial(part.materialId)
            } else {
                null
            }
            val baseHex = explicitFinish?.baseColorHex
                ?: part.customColorHex
                ?: rateHex
                ?: factoryHex

            var bodyLocalOffsetM = Float3(0f, 0f, 0f)
            var renderedBodyW = boxW
            var renderedBodyH = boxH
            var renderedBodyD = boxD
            val node: Node = if (isWireframeMode) {
                val geom = buildWireframeBoxGeometry(engine, boxW, boxH, boxD)
                GeometryNode(
                    engine = engine,
                    geometry = geom,
                    materialInstance = wireDefaultMat
                )
            } else {
                val shouldered = FrameJoineryEngine.computeShoulderedBodySpan(part, choolJoints)
                val bodyW = (shouldered.bodySizeMm.x / 1000.0).toFloat().coerceAtLeast(0.005f)
                val bodyH = (shouldered.bodySizeMm.y / 1000.0).toFloat().coerceAtLeast(0.005f)
                val bodyD = (shouldered.bodySizeMm.z / 1000.0).toFloat().coerceAtLeast(0.005f)
                renderedBodyW = bodyW
                renderedBodyH = bodyH
                renderedBodyD = bodyD
                bodyLocalOffsetM = Float3(
                    ((shouldered.bodyCenterMm.x - part.positionMm.x) / 1000.0).toFloat(),
                    ((shouldered.bodyCenterMm.y - part.positionMm.y) / 1000.0).toFloat(),
                    ((shouldered.bodyCenterMm.z - part.positionMm.z) / 1000.0).toFloat()
                )

                val renderColor = Color(baseHex)
                val roughness = resolvedFinish?.roughness ?: when (part.materialCategory) {
                    MaterialCategory.GLASS -> 0.14f
                    MaterialCategory.MIRROR -> 0.12f
                    MaterialCategory.HARDWARE -> 0.35f
                    else -> 0.72f
                }
                val metallic = resolvedFinish?.metallic ?: when (part.materialCategory) {
                    MaterialCategory.HARDWARE -> 0.25f
                    MaterialCategory.MIRROR -> 0.15f
                    MaterialCategory.GLASS -> 0.05f
                    else -> 0.0f
                }
                val reflectance = resolvedFinish?.reflectance ?: when (part.materialCategory) {
                    MaterialCategory.MIRROR -> 0.9f
                    MaterialCategory.GLASS -> 0.75f
                    MaterialCategory.HARDWARE -> 0.65f
                    else -> 0.3f
                }

                val matInstance = if (resolvedFinish != null && resolvedFinish.isWoodTexture &&
                    part.materialCategory != MaterialCategory.GLASS &&
                    part.materialCategory != MaterialCategory.MIRROR &&
                    part.materialCategory != MaterialCategory.HARDWARE
                ) {
                    val verticalGrain = MaterialTextureGenerator.resolveVerticalGrain(part.grainDirection)
                    val texKey = "${resolvedFinish.id}_${verticalGrain}_0"
                    val finishTexture = cachedFinishTextures[texKey] ?: run {
                        val bmp = MaterialTextureGenerator.generateBitmap(
                            spec = resolvedFinish,
                            sizePx = 256,
                            verticalGrain = verticalGrain,
                            tintColorArgb = null,
                            tintFraction = 0f
                        )
                        val created = runCatching {
                            ImageTexture.Builder()
                                .bitmap(bmp, TextureType.COLOR)
                                .build(engine)
                        }.getOrNull()
                        bmp.recycle()
                        if (created != null) {
                            cachedFinishTextures[texKey] = created
                        }
                        created
                    }
                    if (finishTexture != null) {
                        materialLoader.createTextureInstance(
                            finishTexture,
                            true,
                            metallic,
                            roughness,
                            reflectance
                        )
                    } else {
                        materialLoader.createColorInstance(
                            color = renderColor,
                            metallic = metallic,
                            roughness = roughness,
                            reflectance = reflectance
                        )
                    }
                } else {
                    materialLoader.createColorInstance(
                        color = renderColor,
                        metallic = metallic,
                        roughness = roughness,
                        reflectance = reflectance
                    )
                }
                activePartMaterials.add(matInstance)
                val incomingMortiseJoints = choolJoints.filter { it.mortisePartId == part.id }
                val tilt = part.tiltRotationDeg
                val canCarveMortise = incomingMortiseJoints.isNotEmpty() &&
                    abs(tilt.rx) <= 0.5 && abs(tilt.ry) <= 0.5 && abs(tilt.rz) <= 0.5
                if (canCarveMortise) {
                    carvedMortisePartIds.add(part.id)
                    val carved = buildCarvedMortiseGeometries(
                        engine = engine,
                        bodyW = bodyW,
                        bodyH = bodyH,
                        bodyD = bodyD,
                        bodyCenterMm = shouldered.bodyCenterMm,
                        incomingJoints = incomingMortiseJoints
                    )
                    if (carved.cavityGeometry != null) {
                        val cavityNode = GeometryNode(
                            engine = engine,
                            geometry = carved.cavityGeometry,
                            materialInstance = mortisePocketMat
                        )
                        val cavityMb = MortiseNodeBinding(
                            node = cavityNode,
                            rimNode = null,
                            joint = incomingMortiseJoints.first(),
                            mortisePart = part,
                            localOffsetM = bodyLocalOffsetM,
                            alwaysShowInSolid = true
                        )
                        extraPartNodes.add(cavityNode)
                        pendingMortiseCavities.add(part.id to cavityMb)
                    }
                    GeometryNode(
                        engine = engine,
                        geometry = carved.outerGeometry,
                        materialInstance = matInstance
                    )
                } else {
                    val shapedGeom = Shape3DMeshBuilder.buildExtrudedGeometryForPart(
                        engine = engine,
                        part = part,
                        bodyW = bodyW,
                        bodyH = bodyH,
                        bodyD = bodyD
                    )
                    if (shapedGeom != null) {
                        GeometryNode(
                            engine = engine,
                            geometry = shapedGeom,
                            materialInstance = matInstance
                        )
                    } else {
                        CubeNode(
                            engine = engine,
                            size = Size(bodyW, bodyH, bodyD),
                            materialInstance = matInstance
                        )
                    }
                }
            }

            val binding = PartNodeBinding(
                node = node,
                highlightNode = null,
                part = part,
                boxW = boxW,
                boxH = boxH,
                boxD = boxD,
                bodyW = renderedBodyW,
                bodyH = renderedBodyH,
                bodyD = renderedBodyD,
                baseColorHex = baseHex,
                bodyLocalOffsetM = bodyLocalOffsetM
            )
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = explodedFactor,
                leafBounds = leafBounds
            )
            partNodesMap[node] = part.id
            newBindings.add(binding)
            nodesToAdd.add(node)
        }

        // Build 3D Chool tenon nodes & receiving Mortise/Dado pocket nodes anchored to their parent PartNodeBindings
        val bindingByPartId = newBindings.associateBy { it.part.id }
        val newChoolBindings = ArrayList<ChoolNodeBinding>(choolJoints.size)
        val newMortiseBindings = ArrayList<MortiseNodeBinding>(choolJoints.size * 2)
        pendingMortiseCavities.forEach { (mortisePartId, cavityMb) ->
            val parentBinding = bindingByPartId[mortisePartId] ?: return@forEach
            applyMortiseTransform(cavityMb, parentBinding, showPocket = true)
            newMortiseBindings.add(cavityMb)
            nodesToAdd.add(cavityMb.node)
        }
        val isHighJointCountLod = choolJoints.size > 400
        choolJoints.forEach { joint ->
            val parentBinding = bindingByPartId[joint.tenonPartId] ?: return@forEach
            val tenonPart = parentBinding.part
            val tenonLocal = FrameJoineryEngine.worldToPartLocal(
                part = tenonPart,
                worldCenterMm = joint.centerMm,
                worldSizeMm = joint.sizeMm,
                worldCutAxis = joint.cutAxis,
                worldDirectionSign = joint.directionSign
            )
            val localOffsetM = Float3(
                (tenonLocal.localOffsetMm.x / 1000.0).toFloat(),
                (tenonLocal.localOffsetMm.y / 1000.0).toFloat(),
                (tenonLocal.localOffsetMm.z / 1000.0).toFloat()
            )
            val sx = (tenonLocal.localSizeMm.x / 1000.0).toFloat().coerceAtLeast(0.004f)
            val sy = (tenonLocal.localSizeMm.y / 1000.0).toFloat().coerceAtLeast(0.004f)
            val sz = (tenonLocal.localSizeMm.z / 1000.0).toFloat().coerceAtLeast(0.004f)

            val gKind = joint.jointType.spec.geometryKind
            val tenonNode: Node
            var shoulderNode: Node? = null
            var outlineNode: Node? = null
            if (isWireframeMode) {
                val lineMat = when (gKind) {
                    JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                    JointGeometryKind.LAP -> choolHalfLapMat
                    JointGeometryKind.DOVETAIL, JointGeometryKind.FINGER, JointGeometryKind.BUTTERFLY_KEY -> choolDovetailMat
                    JointGeometryKind.HARDWARE_BRACKET -> choolSelectedMat
                    else -> choolDadoMat
                }
                val boxGeom = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                    buildDashedDovetailBoxGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
                } else {
                    buildDashedChoolBoxGeometry(engine, sx, sy, sz)
                }
                tenonNode = GeometryNode(
                    engine = engine,
                    geometry = boxGeom,
                    materialInstance = lineMat
                )
                if (!isHighJointCountLod) {
                    val ringGeom = buildDashedShoulderRingGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
                    shoulderNode = GeometryNode(
                        engine = engine,
                        geometry = ringGeom,
                        materialInstance = choolShoulderMat
                    ).also { sh ->
                        extraPartNodes.add(sh)
                        nodesToAdd.add(sh)
                    }
                }
            } else {
                val parentHex = tenonPart.customColorHex
                    ?: rates[tenonPart.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(tenonPart.materialId, tenonPart.materialCategory)
                val baseColor = Color(parentHex)
                val lum = 0.299f * baseColor.red + 0.587f * baseColor.green + 0.114f * baseColor.blue
                val groupAccent = Color(joint.jointType.group.colorHex)
                val tenonShade = when (gKind) {
                    JointGeometryKind.HARDWARE_BRACKET -> Color(0xFFB0BEC5) // Brushed zinc/angle iron hardware box
                    JointGeometryKind.BUTTERFLY_KEY -> Color(0xFF4E342E)    // Contrasting walnut bowtie inlay
                    JointGeometryKind.FASTENER_PIN -> groupAccent.copy(alpha = 0.92f)
                    JointGeometryKind.SCARF -> groupAccent.copy(alpha = 0.85f)
                    else -> if (lum > 0.35f) {
                        Color(
                            red = (baseColor.red * 0.78f).coerceIn(0f, 1f),
                            green = (baseColor.green * 0.71f).coerceIn(0f, 1f),
                            blue = (baseColor.blue * 0.62f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    } else {
                        Color(
                            red = (baseColor.red + (0.76f - baseColor.red) * 0.28f).coerceIn(0f, 1f),
                            green = (baseColor.green + (0.56f - baseColor.green) * 0.28f).coerceIn(0f, 1f),
                            blue = (baseColor.blue + (0.36f - baseColor.blue) * 0.28f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    }
                }
                val matInstance = materialLoader.createColorInstance(
                    color = tenonShade,
                    metallic = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.75f else 0f,
                    roughness = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.35f else 0.86f,
                    reflectance = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.55f else 0.15f
                )
                activePartMaterials.add(matInstance)
                tenonNode = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                    GeometryNode(
                        engine = engine,
                        geometry = buildDovetailWedgeGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign),
                        materialInstance = matInstance
                    )
                } else {
                    CubeNode(
                        engine = engine,
                        size = Size(sx, sy, sz),
                        materialInstance = matInstance
                    )
                }
                partNodesMap[tenonNode] = tenonPart.id
                if (!isHighJointCountLod) {
                    val tenonEdgeGeom = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                        buildDovetailWireframeGeometry(engine, sx + 0.0006f, sy + 0.0006f, sz + 0.0006f, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
                    } else {
                        buildWireframeBoxGeometry(engine, sx + 0.0006f, sy + 0.0006f, sz + 0.0006f)
                    }
                    outlineNode = GeometryNode(
                        engine = engine,
                        geometry = tenonEdgeGeom,
                        materialInstance = tenonEdgeMat
                    ).also { ol ->
                        extraPartNodes.add(ol)
                        nodesToAdd.add(ol)
                    }
                }
            }

            var choolSx = 0f
            var choolSy = 0f
            var choolSz = 0f
            var choolCutAxisLocal = ChoolCutAxis.X
            var choolDirSignLocal = 1f
            choolSx = sx
            choolSy = sy
            choolSz = sz
            choolCutAxisLocal = tenonLocal.localCutAxis
            choolDirSignLocal = tenonLocal.localDirectionSign

            val cb = ChoolNodeBinding(
                node = tenonNode,
                shoulderNode = shoulderNode,
                outlineNode = outlineNode,
                joint = joint,
                tenonPart = tenonPart,
                localOffsetM = localOffsetM,
                sizeX = choolSx,
                sizeY = choolSy,
                sizeZ = choolSz,
                localCutAxis = choolCutAxisLocal,
                localDirectionSign = choolDirSignLocal
            )
            applyChoolTransform(cb, parentBinding)
            extraPartNodes.add(tenonNode)
            newChoolBindings.add(cb)
            nodesToAdd.add(tenonNode)

            val mortiseBinding = bindingByPartId[joint.mortisePartId]
            if (mortiseBinding != null) {
                val mortisePart = mortiseBinding.part
                val worldMortiseCenter = when (joint.cutAxis) {
                    ChoolCutAxis.X -> Vector3Mm(
                        joint.shoulderPlanePosMm - joint.directionSign * 0.6,
                        joint.centerMm.y,
                        joint.centerMm.z
                    )
                    ChoolCutAxis.Y -> Vector3Mm(
                        joint.centerMm.x,
                        joint.shoulderPlanePosMm - joint.directionSign * 0.6,
                        joint.centerMm.z
                    )
                    ChoolCutAxis.Z -> Vector3Mm(
                        joint.centerMm.x,
                        joint.centerMm.y,
                        joint.shoulderPlanePosMm - joint.directionSign * 0.6
                    )
                }
                val mortiseLocal = FrameJoineryEngine.worldToPartLocal(
                    part = mortisePart,
                    worldCenterMm = worldMortiseCenter,
                    worldSizeMm = joint.sizeMm,
                    worldCutAxis = joint.cutAxis,
                    worldDirectionSign = joint.directionSign
                )
                val mortiseLocalOffsetM = Float3(
                    (mortiseLocal.localOffsetMm.x / 1000.0).toFloat(),
                    (mortiseLocal.localOffsetMm.y / 1000.0).toFloat(),
                    (mortiseLocal.localOffsetMm.z / 1000.0).toFloat()
                )
                val mBaseX = (mortiseLocal.localSizeMm.x / 1000.0).toFloat().coerceAtLeast(0.004f)
                val mBaseY = (mortiseLocal.localSizeMm.y / 1000.0).toFloat().coerceAtLeast(0.004f)
                val mBaseZ = (mortiseLocal.localSizeMm.z / 1000.0).toFloat().coerceAtLeast(0.004f)
                val msx = if (mortiseLocal.localCutAxis == ChoolCutAxis.X) 0.0014f else mBaseX
                val msy = if (mortiseLocal.localCutAxis == ChoolCutAxis.Y) 0.0014f else mBaseY
                val msz = if (mortiseLocal.localCutAxis == ChoolCutAxis.Z) 0.0014f else mBaseZ

                val mb: MortiseNodeBinding
                if (isWireframeMode) {
                    val pocketWireGeom = buildDashedChoolBoxGeometry(engine, msx, msy, msz)
                    val mortiseNode = GeometryNode(
                        engine = engine,
                        geometry = pocketWireGeom,
                        materialInstance = when (joint.jointType.spec.geometryKind) {
                            JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                            JointGeometryKind.LAP -> choolHalfLapMat
                            JointGeometryKind.DOVETAIL, JointGeometryKind.FINGER -> choolDovetailMat
                            else -> choolDadoMat
                        }
                    )
                    mb = MortiseNodeBinding(
                        node = mortiseNode,
                        rimNode = null,
                        joint = joint,
                        mortisePart = mortisePart,
                        localOffsetM = mortiseLocalOffsetM,
                        sizeX = msx,
                        sizeY = msy,
                        sizeZ = msz
                    )
                    extraPartNodes.add(mortiseNode)
                    nodesToAdd.add(mortiseNode)
                } else if (mortisePart.id in carvedMortisePartIds) {
                    val rimGeom = buildWireframeBoxGeometry(engine, msx + 0.0006f, msy + 0.0006f, msz + 0.0006f)
                    val rimNode = GeometryNode(
                        engine = engine,
                        geometry = rimGeom,
                        materialInstance = mortiseRimMat
                    )
                    mb = MortiseNodeBinding(
                        node = rimNode,
                        rimNode = rimNode,
                        joint = joint,
                        mortisePart = mortisePart,
                        localOffsetM = mortiseLocalOffsetM
                    )
                    extraPartNodes.add(rimNode)
                    nodesToAdd.add(rimNode)
                } else {
                    val mortiseNode = CubeNode(
                        engine = engine,
                        size = Size(msx, msy, msz),
                        materialInstance = mortisePocketMat
                    )
                    val rimGeom = buildWireframeBoxGeometry(engine, msx + 0.0004f, msy + 0.0004f, msz + 0.0004f)
                    val rimNode = GeometryNode(
                        engine = engine,
                        geometry = rimGeom,
                        materialInstance = mortiseRimMat
                    ).also { rm ->
                        extraPartNodes.add(rm)
                        nodesToAdd.add(rm)
                    }
                    mb = MortiseNodeBinding(
                        node = mortiseNode,
                        rimNode = rimNode,
                        joint = joint,
                        mortisePart = mortisePart,
                        localOffsetM = mortiseLocalOffsetM
                    )
                    extraPartNodes.add(mortiseNode)
                    nodesToAdd.add(mortiseNode)
                }

                applyMortiseTransform(
                    binding = mb,
                    parentBinding = mortiseBinding,
                    showPocket = isWireframeMode || explodedFactor > 0.015f
                )
                newMortiseBindings.add(mb)
            }
        }

        val attachmentsByPartId = design.hardwareAttachments.groupBy { it.partId }
        val newHardwareBindings = ArrayList<HardwareNodeBinding>()
        attachmentsByPartId.forEach { (partId, partAtts) ->
            val parentBinding = bindingByPartId[partId] ?: return@forEach
            val builtHw = Hardware3DNodeBuilder.buildForPart(
                engine = engine,
                materialLoader = materialLoader,
                part = parentBinding.part,
                boxW = parentBinding.boxW,
                boxH = parentBinding.boxH,
                boxD = parentBinding.boxD,
                attachments = partAtts,
                isWireframeMode = isWireframeMode,
                wireFallbackMat = wireDefaultMat
            )
            activePartMaterials.addAll(builtHw.materials)
            builtHw.bindings.forEach { hb ->
                applyHardwareTransform(hb, parentBinding)
                partNodesMap[hb.node] = partId
                extraPartNodes.add(hb.node)
                nodesToAdd.add(hb.node)
                newHardwareBindings.add(hb)
            }
        }

        if (nodesToAdd.isNotEmpty()) {
            childNodes.addAll(nodesToAdd)
        }
        val bvh = SpatialBvh(newBindings.size)
        for (i in newBindings.indices) {
            populateBvhItemFromBinding(bvh, i, newBindings[i])
        }
        bvh.build()
        leafBoundsState = leafBounds
        partBindingsRef[0] = newBindings
        partBindings = newBindings
        partBvh = bvh
        choolBindings = newChoolBindings
        mortiseBindings = newMortiseBindings
        hardwareBindings = newHardwareBindings
    }

    // O(1) selection highlighting: toggle thick outline nodes & swap wireframe materials in-place without rebuilding scene nodes
    LaunchedEffect(partBindings, choolBindings, mortiseBindings, effectiveSelectedIds, selectedCompartmentId, isWireframeMode, viewportTheme) {
        if (partBindings.isEmpty()) return@LaunchedEffect
        val newHighlights = mutableListOf<Node>()
        partBindings.forEach { binding ->
            val isSel = binding.part.id in effectiveSelectedIds
            val isComp = selectedCompartmentId != null && binding.part.groupId == selectedCompartmentId
            binding.isSelected = isSel
            if (isSel && binding.highlightNode == null) {
                val (ow, oh, od) = if (isWireframeMode) {
                    Triple(binding.boxW, binding.boxH, binding.boxD)
                } else {
                    Triple(binding.bodyW, binding.bodyH, binding.bodyD)
                }
                val outlineNode = runCatching {
                    val outlineGeom = buildThickSelectionOutlineGeometry(engine, ow, oh, od)
                    GeometryNode(
                        engine = engine,
                        geometry = outlineGeom,
                        materialInstance = selectionHighlightMat
                    ) {
                        castShadows(false)
                        receiveShadows(false)
                        priority(6)
                    }
                }.getOrNull()
                if (outlineNode != null) {
                    binding.highlightNode = outlineNode
                    partNodesMap[outlineNode] = binding.part.id
                    extraPartNodes.add(outlineNode)
                    newHighlights.add(outlineNode)
                }
            }
            if (isWireframeMode) {
                val wireMat = when {
                    isSel -> wireSelectedMat
                    isComp -> wireCompMat
                    else -> wireDefaultMat
                }
                (binding.node as? RenderableNode)?.materialInstance = wireMat
            }
            syncPartNodePositions(binding)
        }
        if (newHighlights.isNotEmpty()) {
            runCatching { childNodes.addAll(newHighlights) }
        }
        choolBindings.forEach { cb ->
            val isSelJoint = cb.joint.tenonPartId in effectiveSelectedIds || cb.joint.mortisePartId in effectiveSelectedIds
            if (isWireframeMode) {
                val mat = when {
                    isSelJoint -> choolSelectedMat
                    cb.joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                    cb.joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> choolHalfLapMat
                    cb.joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                        cb.joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> choolDovetailMat
                    else -> choolDadoMat
                }
                (cb.node as? RenderableNode)?.materialInstance = mat
            } else {
                (cb.outlineNode as? RenderableNode)?.materialInstance = if (isSelJoint) choolSelectedMat else tenonEdgeMat
            }
        }
        mortiseBindings.forEach { mb ->
            val isSelJoint = mb.joint.tenonPartId in effectiveSelectedIds || mb.joint.mortisePartId in effectiveSelectedIds
            if (isWireframeMode) {
                val mat = when {
                    isSelJoint -> choolSelectedMat
                    mb.joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                    mb.joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> choolHalfLapMat
                    mb.joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                        mb.joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> choolDovetailMat
                    else -> choolDadoMat
                }
                (mb.node as? RenderableNode)?.materialInstance = mat
            } else {
                (mb.rimNode as? RenderableNode)?.materialInstance = if (isSelJoint) choolSelectedMat else mortiseRimMat
            }
        }
    }

    // Keep wood faces free of sticker decals; CAD dimensions are drawn externally via CadExternalDimensionsOverlay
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

    // Animate doors/drawers/exploded slider and assembly step visibility without reallocating nodes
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
        isWireframeMode,
        centerY
    ) {
        val byId = partBindings.associateBy { it.part.id }
        val activeVisibility = assemblyVisiblePartIds
        val activeHighlight = assemblyHighlightPartIds
        partBindings.forEach { binding ->
            val partVisible = activeVisibility == null || binding.part.id in activeVisibility
            val stepLift = if (partVisible && activeHighlight.isNotEmpty() && binding.part.id in activeHighlight) {
                explodedFactor.coerceAtLeast(0.14f)
            } else {
                explodedFactor
            }
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = stepLift,
                leafBounds = leafBoundsState
            )
            binding.node.isVisible = partVisible
            binding.decalNodes.forEach { it.isVisible = partVisible }
            binding.highlightNode?.isVisible = partVisible && (binding.isSelected || binding.part.id in activeHighlight)
        }
        choolBindings.forEach { cb ->
            val parent = byId[cb.tenonPart.id]
            val visible = activeVisibility == null || cb.tenonPart.id in activeVisibility
            applyChoolTransform(cb, parent)
            cb.node.isVisible = visible
            cb.shoulderNode?.isVisible = visible
            cb.outlineNode?.isVisible = visible
        }
        val showPocket = isWireframeMode || explodedFactor > 0.015f || activeHighlight.isNotEmpty()
        mortiseBindings.forEach { mb ->
            val parent = byId[mb.mortisePart.id]
            val visible = activeVisibility == null || mb.mortisePart.id in activeVisibility
            applyMortiseTransform(
                binding = mb,
                parentBinding = parent,
                showPocket = visible && (showPocket || (mb.alwaysShowInSolid && !isWireframeMode))
            )
            mb.node.isVisible = visible
            mb.rimNode?.isVisible = visible
        }
        hardwareBindings.forEach { hb ->
            val parent = byId[hb.attachment.partId]
            val visible = activeVisibility == null || hb.attachment.partId in activeVisibility
            applyHardwareTransform(hb, parent)
            hb.node.isVisible = visible
        }
        partBvh?.isDirty = true
        if (isWireframeMode) {
            projectedTick++
        }
    }

    val rootView = LocalView.current

    // Snapshot trigger
    LaunchedEffect(design, rates) {
        currentOnSnapshotReady?.invoke {
            val sv = findSurfaceView(rootView)
            if (sv != null && sv.width > 0 && sv.height > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val bmp = Bitmap.createBitmap(sv.width, sv.height, Bitmap.Config.ARGB_8888)
                try {
                    PixelCopy.request(sv, bmp, { copyResult ->
                        if (copyResult == PixelCopy.SUCCESS) {
                            currentOnBitmapCaptured(bmp)
                        } else {
                            currentOnBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
                        }
                    }, Handler(Looper.getMainLooper()))
                } catch (_: Throwable) {
                    currentOnBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
                }
            } else {
                currentOnBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
            }
        }
    }

    // Live frosted-glass backdrop capture for floating 3D viewer overlays.
    // SurfaceView pixels live on a separate hardware composer layer beneath Compose, so Compose's
    // Modifier.blur() cannot sample them directly. We capture a tiny (~144 px) PixelCopy snapshot,
    // run a 3-pass box blur off the main thread, and publish the ImageBitmap to LocalGlassBackdropState.
    val liveGlassStyle = LocalGlassStyle.current
    val liveGlassBackdrop = LocalGlassBackdropState.current
    val currentBlurRadiusDp by rememberUpdatedState(liveGlassStyle.blurRadiusDp)
    val currentGlassEnabled by rememberUpdatedState(liveGlassStyle.enabled)
    val liveOpenProgress by rememberUpdatedState(openProgress)

    // Track logical scene changes so we immediately re-capture when geometry, materials, lighting, or theme change.
    val backdropSceneVersion = remember(
        design,
        rates,
        viewportTheme,
        doorsOpen,
        explodedFactor,
        isWireframeMode,
        shadowsEnabled,
        lightingBrightness,
        lightingPreset,
        lightAzimuthDeg,
        lightElevationDeg,
        shadowIntensity,
        showGrid,
        showAxes,
        showJointsInViewer,
        cameraPresetTrigger,
        resetCameraTrigger,
        focusPartTrigger,
        viewportSize.width,
        viewportSize.height
    ) { System.nanoTime() }
    val currentBackdropSceneVersion by rememberUpdatedState(backdropSceneVersion)

    // Instant blur-slider response: re-blur cached downscaled bitmap with zero PixelCopy cost.
    LaunchedEffect(liveGlassBackdrop, liveGlassStyle.enabled, liveGlassStyle.blurRadiusDp) {
        if (liveGlassBackdrop == null) return@LaunchedEffect
        if (!liveGlassStyle.enabled || liveGlassStyle.blurRadiusDp <= 0.5f) {
            liveGlassBackdrop.blurredBitmap = null
            liveGlassBackdrop.lastBlurredRadiusDp = -1f
            return@LaunchedEffect
        }
        val cachedRaw = liveGlassBackdrop.rawBitmap ?: return@LaunchedEffect
        val blurRadiusDp = liveGlassStyle.blurRadiusDp
        val kernelRadius = (blurRadiusDp * 0.28f).roundToInt().coerceIn(1, 14)
        val result = withContext(Dispatchers.Default) {
            runCatching { blurBitmapWithLuma(cachedRaw, kernelRadius) }.getOrNull()
        }
        if (result != null && currentGlassEnabled && currentBlurRadiusDp == blurRadiusDp) {
            liveGlassBackdrop.lumaGrid = result.lumaGrid
            liveGlassBackdrop.blurredBitmap = result.bitmap.asImageBitmap()
            liveGlassBackdrop.lastBlurredRadiusDp = blurRadiusDp
        }
    }

    // Continuous adaptive PixelCopy loop (only active when Glassmorphism + blur > 0.5 dp).
    // Includes real-device hardening: largest valid SurfaceView selection, explicit srcRect,
    // blank-frame detection, Window PixelCopy fallback (API 26+), stuck-copy watchdog, and
    // blurred isometric fallback so frosted glass always works across mobile GPUs & OEM skins.
    LaunchedEffect(liveGlassBackdrop, liveGlassStyle.enabled, liveGlassStyle.blurRadiusDp > 0.5f, rootView) {
        if (liveGlassBackdrop == null || !liveGlassStyle.enabled || liveGlassStyle.blurRadiusDp <= 0.5f) {
            return@LaunchedEffect
        }
        val mainHandler = Handler(Looper.getMainLooper())
        val copyInFlight = AtomicBoolean(false)
        var lastCopyStartMs = 0L
        var lastCapturedSceneVersion = -1L
        var lastCamX = Float.NaN
        var lastCamY = Float.NaN
        var lastCamZ = Float.NaN
        var lastDist = Float.NaN
        var lastYaw = Float.NaN
        var lastPitch = Float.NaN
        var lastOpen = Float.NaN
        var lastCaptureMs = 0L
        var needsSettleCapture = false
        var consecutiveFailures = 0

        fun publishRawAndBlur(rawBmp: Bitmap) {
            if (!currentGlassEnabled || currentBlurRadiusDp <= 0.5f) {
                copyInFlight.set(false)
                return
            }
            val appliedBlurDp = currentBlurRadiusDp
            val kernelRadius = (appliedBlurDp * 0.28f).roundToInt().coerceIn(1, 14)
            liveGlassBackdrop.rawBitmap = rawBmp
            snapScope.launch {
                val result = withContext(Dispatchers.Default) {
                    runCatching { blurBitmapWithLuma(rawBmp, kernelRadius) }.getOrNull()
                }
                if (result != null && currentGlassEnabled && currentBlurRadiusDp > 0.5f) {
                    liveGlassBackdrop.lumaGrid = result.lumaGrid
                    liveGlassBackdrop.blurredBitmap = result.bitmap.asImageBitmap()
                    liveGlassBackdrop.lastBlurredRadiusDp = appliedBlurDp
                }
                copyInFlight.set(false)
            }
        }

        fun publishIsometricFallback() {
            consecutiveFailures++
            if (liveGlassBackdrop.blurredBitmap != null && consecutiveFailures < 4) {
                copyInFlight.set(false)
                return
            }
            snapScope.launch {
                val fallback = withContext(Dispatchers.Default) {
                    runCatching {
                        val iso = renderFallbackIsometricBitmap(design, rates)
                        val scaled = Bitmap.createScaledBitmap(iso, 144, 96, true)
                        if (scaled !== iso) iso.recycle()
                        scaled
                    }.getOrNull()
                }
                if (fallback != null && currentGlassEnabled && currentBlurRadiusDp > 0.5f) {
                    publishRawAndBlur(fallback)
                } else {
                    copyInFlight.set(false)
                }
            }
        }

        fun tryWindowFallback(sv: SurfaceView, targetW: Int, targetH: Int) {
            val hostWindow = findHostWindow(rootView.context)
            if (hostWindow == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                publishIsometricFallback()
                return
            }
            val loc = IntArray(2)
            sv.getLocationInWindow(loc)
            val winRect = AndroidRect(loc[0], loc[1], loc[0] + sv.width, loc[1] + sv.height)
            if (winRect.width() <= 16 || winRect.height() <= 16) {
                publishIsometricFallback()
                return
            }
            val winBmp = try {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                publishIsometricFallback()
                return
            }
            try {
                PixelCopy.request(hostWindow, winRect, winBmp, { winRes ->
                    if (winRes == PixelCopy.SUCCESS && hasVisibleContent(winBmp)) {
                        consecutiveFailures = 0
                        publishRawAndBlur(winBmp)
                    } else {
                        publishIsometricFallback()
                    }
                }, mainHandler)
            } catch (_: Throwable) {
                publishIsometricFallback()
            }
        }

        fun requestLiveCopy() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                if (copyInFlight.compareAndSet(false, true)) {
                    lastCopyStartMs = System.currentTimeMillis()
                    publishIsometricFallback()
                }
                return
            }
            if (!currentGlassEnabled || currentBlurRadiusDp <= 0.5f) return
            val nowMs = System.currentTimeMillis()
            // Watchdog: recover automatically if a platform callback was dropped during pause/resume
            if (copyInFlight.get() && (nowMs - lastCopyStartMs) > 2200L) {
                copyInFlight.set(false)
            }
            if (!copyInFlight.compareAndSet(false, true)) return
            lastCopyStartMs = nowMs

            val sv = findSurfaceView(rootView)
            if (sv == null || !sv.isAttachedToWindow || sv.width <= 16 || sv.height <= 16 || sv.holder.surface?.isValid != true) {
                publishIsometricFallback()
                return
            }
            val maxSide = 144f
            val scale = (maxSide / max(sv.width, sv.height).toFloat()).coerceAtMost(1f)
            val targetW = (sv.width * scale).roundToInt().coerceIn(24, 160)
            val targetH = (sv.height * scale).roundToInt().coerceIn(24, 160)
            val copyBmp = try {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                copyInFlight.set(false)
                return
            }
            val srcRect = AndroidRect(0, 0, sv.width, sv.height)
            try {
                PixelCopy.request(sv, srcRect, copyBmp, { result ->
                    if (result == PixelCopy.SUCCESS && hasVisibleContent(copyBmp)) {
                        consecutiveFailures = 0
                        publishRawAndBlur(copyBmp)
                    } else {
                        // Real-device GPU fallback: retry from host Window compositor buffer
                        tryWindowFallback(sv, targetW, targetH)
                    }
                }, mainHandler)
            } catch (_: Throwable) {
                tryWindowFallback(sv, targetW, targetH)
            }
        }

        // Allow Filament's first frame and Window SurfaceSyncGroup transaction to complete before PixelCopy
        delay(650L)
        while (currentGlassEnabled && currentBlurRadiusDp > 0.5f) {
            val nowMs = System.currentTimeMillis()
            val curSceneVer = currentBackdropSceneVersion
            val t = cameraManipulator.target
            val d = cameraManipulator.distance
            val yaw = cameraManipulator.yawRad
            val pitch = cameraManipulator.pitchRad
            val op = liveOpenProgress

            val camMoved = lastCamX != t.x || lastCamY != t.y || lastCamZ != t.z ||
                lastDist != d || lastYaw != yaw || lastPitch != pitch ||
                abs(lastOpen - op) > 0.002f
            val sceneChanged = curSceneVer != lastCapturedSceneVersion
            val heartbeatDue = liveGlassBackdrop.blurredBitmap == null || (nowMs - lastCaptureMs) > 2500L

            if (sceneChanged || camMoved || needsSettleCapture || heartbeatDue) {
                lastCapturedSceneVersion = curSceneVer
                lastCamX = t.x
                lastCamY = t.y
                lastCamZ = t.z
                lastDist = d
                lastYaw = yaw
                lastPitch = pitch
                lastOpen = op
                lastCaptureMs = nowMs
                needsSettleCapture = sceneChanged || camMoved
                requestLiveCopy()
                delay(if (camMoved) 320L else if (consecutiveFailures > 0) 800L else 450L)
            } else {
                delay(400L)
            }
        }
    }

    // Desktop-style Window-Edge Resize, Move & Rotate 3D target state (single item OR multi-selected group)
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
    val hasActiveGroupSelection = selectedPartsList.size > 1
    val hasAnyTransformSelection = selectedPartsList.isNotEmpty() && (isCustomDesign || hasActiveGroupSelection)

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

    var activeResizerHandle by remember { mutableStateOf<BoundingBoxResizerHandle?>(null) }
    var uniformResizerCorner by remember { mutableStateOf(true) }
    var previewBox by remember(baseEditBox, isEdgeEditMode, activeGizmoMode) { mutableStateOf(baseEditBox) }
    var activeSmartGuides by remember(effectiveSelectedIds, isEdgeEditMode, activeGizmoMode) {
        mutableStateOf<SmartGuidesResult?>(null)
    }
    var lastSmartGuideHapticSig by remember { mutableStateOf("") }
    var activeMoveHandle by remember(effectiveSelectedIds, isMovePartMode) { mutableStateOf<MoveAxisHandle?>(null) }
    var activeUniversalHandle by remember(effectiveSelectedIds, activeGizmoMode) { mutableStateOf<UniversalGizmoHandle?>(null) }
    var movePreviewOffsetM by remember(baseEditBox, activeGizmoMode) { mutableStateOf(Float3(0f, 0f, 0f)) }
    var activeRotAxis by remember(effectiveSelectedIds, isRotatePartMode) { mutableStateOf<StudioArrayAxis?>(null) }
    var rotatePreviewTilt by remember(selectedSinglePart?.id, selectedSinglePart?.tiltRotationDeg, activeGizmoMode) {
        mutableStateOf<RotationDeg?>(null)
    }
    var groupRotatePreview by remember(effectiveSelectedIds, activeGizmoMode) {
        mutableStateOf<Pair<StudioArrayAxis, Double>?>(null)
    }
    var activeRotateProtractor by remember(effectiveSelectedIds, activeGizmoMode) {
        mutableStateOf<RotateProtractorState?>(null)
    }
    val marqueeStartState = remember { mutableStateOf<Offset?>(null) }
    val marqueeEndState = remember { mutableStateOf<Offset?>(null) }

    // Keep projection updated when viewport dimensions resize
    LaunchedEffect(viewportSize.width, viewportSize.height) {
        applyProjectionFov(activeFovDeg, viewportSize.width, viewportSize.height)
    }

    val currentChoolBindings by rememberUpdatedState(choolBindings)
    val currentMortiseBindings by rememberUpdatedState(mortiseBindings)
    val currentHardwareBindings by rememberUpdatedState(hardwareBindings)
    val currentLeafBounds by rememberUpdatedState(leafBoundsState)
    val currentOpenProgress by rememberUpdatedState(openProgress)
    val currentExplodedFactor by rememberUpdatedState(explodedFactor)
    val currentEffectiveSelectedIds by rememberUpdatedState(effectiveSelectedIds)

    fun applyLiveTransformsSnapshot(
        bindings: List<PartNodeBinding>,
        cBindings: List<ChoolNodeBinding>,
        mBindings: List<MortiseNodeBinding>,
        selIds: Set<String>,
        selPartsCount: Int,
        baseBox: BoxMeters,
        livePreviewBox: BoxMeters,
        liveMoveOffset: Float3,
        liveRotateTilt: RotationDeg?,
        liveGroupRotate: Pair<StudioArrayAxis, Double>?,
        isScalingLive: Boolean,
        centerYVal: Float,
        openProg: Float,
        explodedFac: Float,
        leafBoundsVal: Map<String, Pair<Float, Float>>,
        wireframe: Boolean,
        hBindings: List<HardwareNodeBinding> = currentHardwareBindings
    ) {
        val byId = bindings.associateBy { it.part.id }
        val isGroup = selPartsCount > 1
        val sx = if (isScalingLive) (livePreviewBox.widthX / baseBox.widthX.coerceAtLeast(0.001f)).coerceIn(0.1f, 10f) else 1f
        val sy = if (isScalingLive) (livePreviewBox.heightY / baseBox.heightY.coerceAtLeast(0.001f)).coerceIn(0.1f, 10f) else 1f
        val sz = if (isScalingLive) (livePreviewBox.depthZ / baseBox.depthZ.coerceAtLeast(0.001f)).coerceIn(0.1f, 10f) else 1f
        val targetIds = if (isScalingLive && selIds.isEmpty()) bindings.mapTo(HashSet()) { it.part.id } else selIds
        val liveScaleByPartId = HashMap<String, Float3>(targetIds.size.coerceAtLeast(1))

        bindings.forEach { binding ->
            applyPartTransform(
                binding = binding,
                centerY = centerYVal,
                openProgress = openProg,
                explodedFactor = explodedFac,
                leafBounds = leafBoundsVal
            )
            if (binding.part.id in targetIds) {
                var liveScale = Scale(1f, 1f, 1f)
                var touched = false
                if (isGroup && liveGroupRotate != null) {
                    val qDelta = FreeDesignEngine.axisAngleQuat(liveGroupRotate.first, liveGroupRotate.second)
                    val rel = FreeDesignEngine.rotateVecByQuat(
                        qDelta,
                        (binding.worldX - baseBox.centerX).toDouble(),
                        (binding.worldY - baseBox.centerY).toDouble(),
                        (binding.worldZ - baseBox.centerZ).toDouble()
                    )
                    binding.worldX = baseBox.centerX + rel.x.toFloat()
                    binding.worldY = baseBox.centerY + rel.y.toFloat()
                    binding.worldZ = baseBox.centerZ + rel.z.toFloat()
                    binding.totalQuat = FreeDesignEngine.mulQuat(qDelta, binding.totalQuat)
                    touched = true
                } else if (!isGroup && liveRotateTilt != null) {
                    val baseTilt = FreeDesignEngine.eulerDegToQuat(liveRotateTilt.rx, liveRotateTilt.ry, liveRotateTilt.rz)
                    binding.totalQuat = if (abs(binding.rotYDeg) > 0.01f) {
                        FreeDesignEngine.mulQuat(FreeDesignEngine.eulerDegToQuat(0.0, binding.rotYDeg.toDouble(), 0.0), baseTilt)
                    } else {
                        baseTilt
                    }
                    touched = true
                }
                if (abs(liveMoveOffset.x) > 0.0001f || abs(liveMoveOffset.y) > 0.0001f || abs(liveMoveOffset.z) > 0.0001f) {
                    binding.worldX += liveMoveOffset.x
                    binding.worldY += liveMoveOffset.y
                    binding.worldZ += liveMoveOffset.z
                    touched = true
                }
                if (isScalingLive) {
                    binding.worldX = livePreviewBox.centerX + (binding.worldX - baseBox.centerX) * sx
                    binding.worldY = livePreviewBox.centerY + (binding.worldY - baseBox.centerY) * sy
                    binding.worldZ = livePreviewBox.centerZ + (binding.worldZ - baseBox.centerZ) * sz
                    val q = binding.totalQuat
                    val isIdentityQuat = abs(q.x) < 0.005f && abs(q.y) < 0.005f && abs(q.z) < 0.005f
                    liveScale = if (isIdentityQuat) {
                        Scale(sx, sy, sz)
                    } else {
                        val ux = FreeDesignEngine.rotateVecByQuat(q, 1.0, 0.0, 0.0)
                        val uy = FreeDesignEngine.rotateVecByQuat(q, 0.0, 1.0, 0.0)
                        val uz = FreeDesignEngine.rotateVecByQuat(q, 0.0, 0.0, 1.0)
                        fun axisMag(v: com.bilal.woodworks.domain.model.Vector3Mm): Float = sqrt(
                            (sx * v.x) * (sx * v.x) +
                                (sy * v.y) * (sy * v.y) +
                                (sz * v.z) * (sz * v.z)
                        ).toFloat().coerceIn(0.1f, 10f)
                        Scale(axisMag(ux), axisMag(uy), axisMag(uz))
                    }
                    liveScaleByPartId[binding.part.id] = liveScale
                    touched = true
                }
                if (touched) {
                    syncPartNodePositions(binding, liveScale)
                }
            }
        }
        cBindings.forEach { cb ->
            applyChoolTransform(cb, byId[cb.tenonPart.id], liveScaleByPartId[cb.tenonPart.id] ?: Scale(1f, 1f, 1f))
        }
        val showPocket = wireframe || explodedFac > 0.015f
        mBindings.forEach { mb ->
            applyMortiseTransform(
                binding = mb,
                parentBinding = byId[mb.mortisePart.id],
                showPocket = showPocket || (mb.alwaysShowInSolid && !wireframe),
                parentScale = liveScaleByPartId[mb.mortisePart.id] ?: Scale(1f, 1f, 1f)
            )
        }
        hBindings.forEach { hb ->
            applyHardwareTransform(hb, byId[hb.attachment.partId], parentScale = liveScaleByPartId[hb.attachment.partId] ?: Scale(1f, 1f, 1f))
        }
        partBvh?.isDirty = true
    }

    // Live-preview selected part(s) translation, rotation & scaling during Move/Rotate/Scale 3D drag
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
            hBindings = hardwareBindings
        )
        if (isWireframeMode || showDimensions) {
            projectedTick++
        }
    }

    // Latest-state snapshots so Scene's AndroidView touch handler always sees current tools/selection/sizes
    val context = LocalContext.current
    val density = LocalDensity.current
    val touchSlopPx = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(10f) }
    val edgeHitRadiusPx = with(density) { 30.dp.toPx() }
    val moveHitRadiusPx = with(density) { 32.dp.toPx() }
    val rotRingHitRadiusPx = with(density) { 22.dp.toPx() }
    val gizmoMarginPx = with(density) { 42.dp.toPx() }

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
    val jointHitRadiusPx = with(density) { 28.dp.toPx() }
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

    fun computeConstantGizmoArmM(
        gizmoOrigin: Float3,
        vpW: Int,
        vpH: Int,
        sizeScale: Float,
        targetFraction: Float = 0.29f,
        fovDeg: Double = currentActiveFovDeg
    ): Float {
        val h = vpH.coerceAtLeast(1).toFloat()
        val w = vpW.coerceAtLeast(1).toFloat()
        val refScreenPx = min(w, h)
        val orthoHalfH = cameraManipulator.orthoHalfHeightM
        val visibleSpanAtRefM = if (orthoHalfH > 0f) {
            (2f * orthoHalfH) * (refScreenPx / h)
        } else {
            val eye = cameraManipulator.eyeWorldPos()
            val b = cameraManipulator.basis()
            val fwdX = -b.forwardToEye.x
            val fwdY = -b.forwardToEye.y
            val fwdZ = -b.forwardToEye.z
            val depthM = (
                (gizmoOrigin.x - eye.x) * fwdX +
                    (gizmoOrigin.y - eye.y) * fwdY +
                    (gizmoOrigin.z - eye.z) * fwdZ
                ).coerceAtLeast(0.05f)
            val halfTanV = tan(Math.toRadians(fovDeg.coerceIn(2.0, 90.0) * 0.5))
                .toFloat()
                .coerceAtLeast(1e-3f)
            (2f * depthM * halfTanV) * (refScreenPx / h)
        }
        return (visibleSpanAtRefM * targetFraction * sizeScale).coerceIn(0.004f, 150f)
    }

    fun collectMarqueePartIndices(pA: Offset, pB: Offset): List<Int> {
        val bindings = currentPartBindings
        if (bindings.isEmpty()) return emptyList()
        val left = min(pA.x, pB.x)
        val right = max(pA.x, pB.x)
        val top = min(pA.y, pB.y)
        val bottom = max(pA.y, pB.y)
        val vpW = currentViewportSize.width.toFloat()
        val vpH = currentViewportSize.height.toFloat()
        if (vpW <= 10f || vpH <= 10f) return emptyList()

        val bvh = ensureFreshBvh(currentPartBvh, bindings)
        val vpMatrix = FloatArray(16)
        if (bvh != null && extractColumnMajorVpMatrix(cameraNode, vpMatrix)) {
            val hits = ArrayList<Int>(16)
            val ok = runCatching {
                val frustum = MarqueeFrustum.fromColumnMajorVP(
                    vp = vpMatrix,
                    vpW = vpW,
                    vpH = vpH,
                    leftPx = left,
                    topPx = top,
                    rightPx = right,
                    bottomPx = bottom
                )
                bvh.queryMarqueeIndices(frustum, hits) { idx ->
                    val b = bindings.getOrNull(idx) ?: return@queryMarqueeIndices false
                    obbOverlapsScreenRectVp(
                        vp = vpMatrix,
                        vpW = vpW,
                        vpH = vpH,
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        b = b
                    )
                }
            }.isSuccess
            if (ok) return hits
        }

        val fallback = ArrayList<Int>()
        for (idx in bindings.indices) {
            if (obbOverlapsScreenRectFallback(bindings[idx], left, top, right, bottom, ::projectWorldToPx)) {
                fallback.add(idx)
            }
        }
        return fallback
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
            onTouchEvent = { event, _ ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        touchState.mode = ActiveViewportTouchMode.NONE
                        touchState.twoFingerUsed = false
                        touchState.longPressTriggered = false
                        touchState.downX = event.x
                        touchState.downY = event.y
                        touchState.prevX = event.x
                        touchState.prevY = event.y

                        val vpW = currentViewportSize.width
                        val vpH = currentViewportSize.height
                        val selPart = currentSelectedPart
                        val selParts = currentSelectedPartsList
                        val curBox = currentBaseEditBox

                        // 1. Check active Gizmo Handles first (3ds Max: grab handle = manipulate; grab elsewhere = orbit/pan/marquee/tap)
                        if (currentIsEdgeEditMode && selParts.isNotEmpty() && vpW > 10 && vpH > 10) {
                            val box = currentPreviewBox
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
                                hitRadiusPx = edgeHitRadiusPx,
                                project = ::projectWorldToPx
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
                                touchState.resizerP0 = projectWorldToPx(hWorld)
                                touchState.resizerPxEnd = projectWorldToPx(hWorld + Float3(0.25f, 0f, 0f))
                                touchState.resizerPyEnd = projectWorldToPx(hWorld + Float3(0f, 0.25f, 0f))
                                touchState.resizerPzEnd = projectWorldToPx(hWorld + Float3(0f, 0f, 0.25f))
                                activeResizerHandle = hitHandle
                                activeSmartGuides = null
                                lastSmartGuideHapticSig = ""
                                return@Scene true
                            }
                        } else if ((currentIsTransformGizmoMode || currentIsMovePartMode || currentIsRotatePartMode || currentIsScalePartMode) && selParts.isNotEmpty() && vpW > 10 && vpH > 10) {
                            val curGizmoMode = when {
                                currentIsTransformGizmoMode -> GizmoToolMode.ALL_IN_ONE
                                currentIsMovePartMode -> GizmoToolMode.MOVE_ONLY
                                currentIsRotatePartMode -> GizmoToolMode.ROTATE_ONLY
                                else -> GizmoToolMode.SCALE_ONLY
                            }
                            val curOff = currentMoveOffset
                            val curOrigin = Float3(curBox.centerX + curOff.x, curBox.centerY + curOff.y, curBox.centerZ + curOff.z)
                            val curScaleMul = currentGizmoSize.scaleMultiplier
                            val curArmM = computeConstantGizmoArmM(
                                gizmoOrigin = curOrigin,
                                vpW = vpW,
                                vpH = vpH,
                                sizeScale = curScaleMul,
                                targetFraction = 0.29f,
                                fovDeg = currentActiveFovDeg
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
                                marginPx = gizmoMarginPx,
                                prev = touchState.lastGizmoSigns,
                                flipSensitivity = currentGizmoFlipSensitivity,
                                project = ::projectWorldToPx
                            )
                            touchState.lastGizmoSigns = dynSigns
                            val hitScale = curScaleMul.coerceIn(0.82f, 1.30f)
                            val hit = hitTestUniversalGizmo(
                                touchX = event.x,
                                touchY = event.y,
                                origin = curOrigin,
                                armM = curArmM,
                                signs = dynSigns,
                                coneHitRadiusPx = moveHitRadiusPx * 0.82f * hitScale,
                                sphereHitRadiusPx = moveHitRadiusPx * 0.95f * hitScale,
                                arcHitRadiusPx = rotRingHitRadiusPx * (if (curGizmoMode == GizmoToolMode.ROTATE_ONLY) 1.05f else 0.90f) * hitScale,
                                planeEdgeTolerancePx = rotRingHitRadiusPx * 0.75f * hitScale,
                                mode = curGizmoMode,
                                project = ::projectWorldToPx
                            )
                            if (hit != null) {
                                val handle = hit.handle
                                touchState.mode = ActiveViewportTouchMode.UNIVERSAL_GIZMO
                                touchState.draggedUniversalHandle = handle
                                touchState.lockedGizmoSigns = dynSigns
                                touchState.dragTotalDx = 0f
                                touchState.dragTotalDy = 0f
                                activeUniversalHandle = handle
                                when {
                                    handle.isMove -> {
                                        touchState.startMoveOffset = curOff
                                        touchState.moveP0 = projectWorldToPx(curOrigin)
                                        touchState.movePxEnd = projectWorldToPx(curOrigin + Float3(0.25f, 0f, 0f))
                                        touchState.movePyEnd = projectWorldToPx(curOrigin + Float3(0f, 0.25f, 0f))
                                        touchState.movePzEnd = projectWorldToPx(curOrigin + Float3(0f, 0f, 0.25f))
                                    }
                                    handle.isScale -> {
                                        val sBox = currentPreviewBox
                                        touchState.startBox = sBox
                                        touchState.moveP0 = projectWorldToPx(curOrigin)
                                        touchState.movePxEnd = projectWorldToPx(curOrigin + Float3(0.25f, 0f, 0f))
                                        touchState.movePyEnd = projectWorldToPx(curOrigin + Float3(0f, 0.25f, 0f))
                                        touchState.movePzEnd = projectWorldToPx(curOrigin + Float3(0f, 0f, 0.25f))
                                    }
                                    handle.isRotate -> {
                                        val selSingle = if (selParts.size == 1) selParts.first() else null
                                        val curTilt = if (selSingle != null) {
                                            currentRotatePreviewTilt ?: selSingle.tiltRotationDeg
                                        } else {
                                            val gp = currentGroupRotatePreview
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
                                        val originPx = projectWorldToPx(curOrigin)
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
                                        activeRotateProtractor = RotateProtractorState(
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
                                        if (selParts.size == 1) {
                                            rotatePreviewTilt = curTilt
                                        } else {
                                            groupRotatePreview = rotAxis to 0.0
                                        }
                                    }
                                }
                                return@Scene true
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
                            marqueeStartState.value = null
                            marqueeEndState.value = null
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
                                val handle = touchState.draggedResizerHandle ?: return@Scene false
                                val sBox = touchState.startBox ?: return@Scene false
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
                                    uniformProportional = currentUniformResizerCorner
                                )
                                val deltaM = Float3(
                                    GizmoMath.applyScalingSensitivity(rawDeltaM.x, currentGizmoScalingSensitivity),
                                    GizmoMath.applyScalingSensitivity(rawDeltaM.y, currentGizmoScalingSensitivity),
                                    GizmoMath.applyScalingSensitivity(rawDeltaM.z, currentGizmoScalingSensitivity)
                                )
                                val minDimM = if (currentSelectedPartsList.isNotEmpty()) 0.02f else 0.15f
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
                                    uniformProportional = currentUniformResizerCorner
                                )
                                var nextBox = BoxMeters(
                                    rawCoords[0], rawCoords[1],
                                    rawCoords[2], rawCoords[3],
                                    rawCoords[4], rawCoords[5]
                                )
                                if (currentSmartGuidesEnabled) {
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
                                        stationaryParts = currentStationaryBoundsMm,
                                        startBoxMm = startMm,
                                        rawBoxMm = rawMm,
                                        draggedMinX = handle.sx < 0,
                                        draggedMaxX = handle.sx > 0,
                                        draggedMinY = handle.sy < 0,
                                        draggedMaxY = handle.sy > 0,
                                        draggedMinZ = handle.sz < 0,
                                        draggedMaxZ = handle.sz > 0,
                                        minDimMm = minDimM * 1000.0,
                                        uniformProportional = currentUniformResizerCorner && handle.kind == ResizerHandleKind.CORNER,
                                        snapThresholdMm = snapThresh,
                                        gridStepMm = currentSnapGridMm
                                    )
                                    nextBox = BoxMeters(
                                        (guideRes.snappedBoxMm.minX / 1000.0).toFloat(),
                                        (guideRes.snappedBoxMm.maxX / 1000.0).toFloat(),
                                        (guideRes.snappedBoxMm.minY / 1000.0).toFloat(),
                                        (guideRes.snappedBoxMm.maxY / 1000.0).toFloat(),
                                        (guideRes.snappedBoxMm.minZ / 1000.0).toFloat(),
                                        (guideRes.snappedBoxMm.maxZ / 1000.0).toFloat()
                                    )
                                    activeSmartGuides = guideRes
                                    val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                                    if (guideRes.didSnap && sig != lastSmartGuideHapticSig && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                                        lastSmartGuideHapticSig = sig
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                } else {
                                    activeSmartGuides = null
                                }
                                previewBox = nextBox
                                applyLiveTransformsSnapshot(
                                    bindings = currentPartBindings,
                                    cBindings = currentChoolBindings,
                                    mBindings = currentMortiseBindings,
                                    selIds = currentEffectiveSelectedIds,
                                    selPartsCount = currentSelectedPartsList.size,
                                    baseBox = currentBaseEditBox,
                                    livePreviewBox = nextBox,
                                    liveMoveOffset = currentMoveOffset,
                                    liveRotateTilt = currentRotatePreviewTilt,
                                    liveGroupRotate = currentGroupRotatePreview,
                                    isScalingLive = true,
                                    centerYVal = currentCenterY,
                                    openProg = currentOpenProgress,
                                    explodedFac = currentExplodedFactor,
                                    leafBoundsVal = currentLeafBounds,
                                    wireframe = currentIsWireframeMode
                                )
                                projectedTick++
                                true
                            }
                            touchState.mode == ActiveViewportTouchMode.MOVE_GIZMO -> {
                                val handle = touchState.draggedMoveHandle ?: return@Scene false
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
                                var nextOff = if (currentSmartGuidesEnabled) {
                                    val b = currentBaseEditBox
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
                                        stationaryParts = currentStationaryBoundsMm,
                                        movingStartBoxMm = startBoxMm,
                                        rawDeltaXMm = (sOff.x + worldDelta.x) * 1000.0,
                                        rawDeltaYMm = (sOff.y + worldDelta.y) * 1000.0,
                                        rawDeltaZMm = (sOff.z + worldDelta.z) * 1000.0,
                                        activeAxes = activeAxes,
                                        snapThresholdMm = snapThresh,
                                        gridStepMm = currentSnapGridMm
                                    )
                                    activeSmartGuides = guideRes
                                    val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                                    if (guideRes.didSnap && sig != lastSmartGuideHapticSig && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                                        lastSmartGuideHapticSig = sig
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    Float3(
                                        (guideRes.snappedDeltaXMm / 1000.0).toFloat(),
                                        (guideRes.snappedDeltaYMm / 1000.0).toFloat(),
                                        (guideRes.snappedDeltaZMm / 1000.0).toFloat()
                                    )
                                } else {
                                    activeSmartGuides = null
                                    val minCenterY = currentBaseEditBox.heightY * 0.5f
                                    val nextY = (currentBaseEditBox.centerY + sOff.y + worldDelta.y)
                                        .coerceAtLeast(minCenterY) - currentBaseEditBox.centerY
                                    Float3(sOff.x + worldDelta.x, nextY, sOff.z + worldDelta.z)
                                }
                                movePreviewOffsetM = nextOff
                                applyLiveTransformsSnapshot(
                                    bindings = currentPartBindings,
                                    cBindings = currentChoolBindings,
                                    mBindings = currentMortiseBindings,
                                    selIds = currentEffectiveSelectedIds,
                                    selPartsCount = currentSelectedPartsList.size,
                                    baseBox = currentBaseEditBox,
                                    livePreviewBox = currentPreviewBox,
                                    liveMoveOffset = nextOff,
                                    liveRotateTilt = currentRotatePreviewTilt,
                                    liveGroupRotate = currentGroupRotatePreview,
                                    isScalingLive = false,
                                    centerYVal = currentCenterY,
                                    openProg = currentOpenProgress,
                                    explodedFac = currentExplodedFactor,
                                    leafBoundsVal = currentLeafBounds,
                                    wireframe = currentIsWireframeMode
                                )
                                projectedTick++
                                true
                            }
                            touchState.mode == ActiveViewportTouchMode.ROTATE_GIZMO -> {
                                val axis = touchState.draggedRotAxis ?: return@Scene false
                                val dx = event.x - touchState.prevX
                                val dy = event.y - touchState.prevY
                                touchState.prevX = event.x
                                touchState.prevY = event.y
                                touchState.dragTotalDx += dx
                                touchState.dragTotalDy += dy
                                val originPx = touchState.rotOriginPx ?: projectWorldToPx(touchState.rotGizmoOrigin)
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
                                    rotationSensitivity = currentGizmoRotationSensitivity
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
                                activeRotateProtractor = RotateProtractorState(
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
                                var nextTilt = currentRotatePreviewTilt
                                var nextGrpRot = currentGroupRotatePreview
                                if (currentSelectedPartsList.size > 1) {
                                    nextGrpRot = axis to deltaDeg
                                    groupRotatePreview = nextGrpRot
                                } else {
                                    val st = touchState.startTilt
                                    val qStart = FreeDesignEngine.eulerDegToQuat(st.rx, st.ry, st.rz)
                                    val qDelta = FreeDesignEngine.axisAngleQuat(axis, deltaDeg)
                                    nextTilt = FreeDesignEngine.quatToEulerDeg(FreeDesignEngine.mulQuat(qDelta, qStart))
                                    rotatePreviewTilt = nextTilt
                                }
                                applyLiveTransformsSnapshot(
                                    bindings = currentPartBindings,
                                    cBindings = currentChoolBindings,
                                    mBindings = currentMortiseBindings,
                                    selIds = currentEffectiveSelectedIds,
                                    selPartsCount = currentSelectedPartsList.size,
                                    baseBox = currentBaseEditBox,
                                    livePreviewBox = currentPreviewBox,
                                    liveMoveOffset = currentMoveOffset,
                                    liveRotateTilt = nextTilt,
                                    liveGroupRotate = nextGrpRot,
                                    isScalingLive = false,
                                    centerYVal = currentCenterY,
                                    openProg = currentOpenProgress,
                                    explodedFac = currentExplodedFactor,
                                    leafBoundsVal = currentLeafBounds,
                                    wireframe = currentIsWireframeMode
                                )
                                projectedTick++
                                true
                            }
                            touchState.mode == ActiveViewportTouchMode.UNIVERSAL_GIZMO -> {
                                val handle = touchState.draggedUniversalHandle ?: return@Scene false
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

                                var nextOff = currentMoveOffset
                                var nextBox = currentPreviewBox
                                var nextTilt = currentRotatePreviewTilt
                                var nextGrpRot = currentGroupRotatePreview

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
                                        nextOff = if (currentSmartGuidesEnabled) {
                                            val b = currentBaseEditBox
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
                                                stationaryParts = currentStationaryBoundsMm,
                                                movingStartBoxMm = startBoxMm,
                                                rawDeltaXMm = (sOff.x + worldDelta.x) * 1000.0,
                                                rawDeltaYMm = (sOff.y + worldDelta.y) * 1000.0,
                                                rawDeltaZMm = (sOff.z + worldDelta.z) * 1000.0,
                                                activeAxes = activeAxes,
                                                snapThresholdMm = snapThresh,
                                                gridStepMm = currentSnapGridMm
                                            )
                                            activeSmartGuides = guideRes
                                            val sig = "${guideRes.alignments.size}:${guideRes.spacings.size}:${guideRes.alignments.firstOrNull()?.kind}:${guideRes.alignments.firstOrNull()?.coordMm?.roundToInt()}"
                                            if (guideRes.didSnap && sig != lastSmartGuideHapticSig && (guideRes.alignments.isNotEmpty() || guideRes.spacings.isNotEmpty())) {
                                                lastSmartGuideHapticSig = sig
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            Float3(
                                                (guideRes.snappedDeltaXMm / 1000.0).toFloat(),
                                                (guideRes.snappedDeltaYMm / 1000.0).toFloat(),
                                                (guideRes.snappedDeltaZMm / 1000.0).toFloat()
                                            )
                                        } else {
                                            activeSmartGuides = null
                                            val minCenterY = currentBaseEditBox.heightY * 0.5f
                                            val nextY = (currentBaseEditBox.centerY + sOff.y + worldDelta.y)
                                                .coerceAtLeast(minCenterY) - currentBaseEditBox.centerY
                                            Float3(sOff.x + worldDelta.x, nextY, sOff.z + worldDelta.z)
                                        }
                                        movePreviewOffsetM = nextOff
                                    }
                                    handle.isScale -> {
                                        val sBox = touchState.startBox ?: return@Scene false
                                        val minDimM = 0.02f
                                        val scaleSens = currentGizmoScalingSensitivity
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
                                        if (currentSmartGuidesEnabled) {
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
                                                stationaryParts = currentStationaryBoundsMm,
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
                                                gridStepMm = currentSnapGridMm
                                            )
                                            activeSmartGuides = guideRes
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
                                        previewBox = nextBox
                                    }
                                    handle.isRotate -> {
                                        val axis = handle.axis ?: StudioArrayAxis.Y
                                        val originPx = touchState.rotOriginPx ?: projectWorldToPx(touchState.rotGizmoOrigin)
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
                                            rotationSensitivity = currentGizmoRotationSensitivity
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
                                        activeRotateProtractor = RotateProtractorState(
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
                                        if (currentSelectedPartsList.size > 1) {
                                            nextGrpRot = axis to deltaDeg
                                            groupRotatePreview = nextGrpRot
                                        } else {
                                            val st = touchState.startTilt
                                            val qStart = FreeDesignEngine.eulerDegToQuat(st.rx, st.ry, st.rz)
                                            val qDelta = FreeDesignEngine.axisAngleQuat(axis, deltaDeg)
                                            nextTilt = FreeDesignEngine.quatToEulerDeg(FreeDesignEngine.mulQuat(qDelta, qStart))
                                            rotatePreviewTilt = nextTilt
                                        }
                                    }
                                }
                                applyLiveTransformsSnapshot(
                                    bindings = currentPartBindings,
                                    cBindings = currentChoolBindings,
                                    mBindings = currentMortiseBindings,
                                    selIds = currentEffectiveSelectedIds,
                                    selPartsCount = currentSelectedPartsList.size,
                                    baseBox = currentBaseEditBox,
                                    livePreviewBox = nextBox,
                                    liveMoveOffset = nextOff,
                                    liveRotateTilt = nextTilt,
                                    liveGroupRotate = nextGrpRot,
                                    isScalingLive = handle.isScale && currentSelectedPartsList.isNotEmpty(),
                                    centerYVal = currentCenterY,
                                    openProg = currentOpenProgress,
                                    explodedFac = currentExplodedFactor,
                                    leafBoundsVal = currentLeafBounds,
                                    wireframe = currentIsWireframeMode
                                )
                                projectedTick++
                                true
                            }
                            touchState.mode == ActiveViewportTouchMode.MARQUEE_BOX -> {
                                if (hypot(event.x - touchState.prevX, event.y - touchState.prevY) >= 2f) {
                                    touchState.prevX = event.x
                                    touchState.prevY = event.y
                                    marqueeEndState.value = Offset(event.x, event.y)
                                }
                                true
                            }
                            event.pointerCount >= 2 -> {
                                marqueeStartState.value = null
                                marqueeEndState.value = null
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
                                        if (currentUseTrueOrtho2d) {
                                            applyProjectionFov(
                                                currentActiveFovDeg,
                                                currentViewportSize.width,
                                                currentViewportSize.height,
                                                ortho2d = true
                                            )
                                        }
                                    }
                                    cameraNode.transform = cameraManipulator.getTransform()
                                    projectedTick++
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
                                    if (movedDist > touchSlopPx) {
                                        if (currentIsMultiSelectMode) {
                                            touchState.mode = ActiveViewportTouchMode.MARQUEE_BOX
                                            touchState.prevX = event.x
                                            touchState.prevY = event.y
                                            marqueeStartState.value = Offset(touchState.downX, touchState.downY)
                                            marqueeEndState.value = Offset(event.x, event.y)
                                            true
                                        } else {
                                            touchState.mode = ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN
                                            snapAnimJob?.cancel()
                                            val dx = event.x - touchState.prevX
                                            val dy = event.y - touchState.prevY
                                            if (currentIsPanMode || currentUseTrueOrtho2d) {
                                                cameraManipulator.panByScreenDelta(dx, dy)
                                            } else {
                                                val gizmoPivot = if ((currentIsTransformGizmoMode || currentIsMovePartMode || currentIsEdgeEditMode || currentIsRotatePartMode) &&
                                                    currentSelectedPartsList.isNotEmpty()
                                                ) {
                                                    Float3(
                                                        currentBaseEditBox.centerX + currentMoveOffset.x,
                                                        currentBaseEditBox.centerY + currentMoveOffset.y,
                                                        currentBaseEditBox.centerZ + currentMoveOffset.z
                                                    )
                                                } else null
                                                if (gizmoPivot != null) {
                                                    cameraManipulator.orbitAroundPivot(dx, dy, gizmoPivot)
                                                } else {
                                                    cameraManipulator.orbitByScreenDelta(dx, dy)
                                                }
                                            }
                                            cameraNode.transform = cameraManipulator.getTransform()
                                            projectedTick++
                                            touchState.prevX = event.x
                                            touchState.prevY = event.y
                                            true
                                        }
                                    } else {
                                        false
                                    }
                                } else if (touchState.mode == ActiveViewportTouchMode.CAMERA_ORBIT_OR_PAN) {
                                    snapAnimJob?.cancel()
                                    val dx = event.x - touchState.prevX
                                    val dy = event.y - touchState.prevY
                                    if (currentIsPanMode || currentUseTrueOrtho2d) {
                                        cameraManipulator.panByScreenDelta(dx, dy)
                                    } else {
                                        val gizmoPivot = if ((currentIsTransformGizmoMode || currentIsMovePartMode || currentIsEdgeEditMode || currentIsRotatePartMode) &&
                                            currentSelectedPartsList.isNotEmpty()
                                        ) {
                                            Float3(
                                                currentBaseEditBox.centerX + currentMoveOffset.x,
                                                currentBaseEditBox.centerY + currentMoveOffset.y,
                                                currentBaseEditBox.centerZ + currentMoveOffset.z
                                            )
                                        } else null
                                        if (gizmoPivot != null) {
                                            cameraManipulator.orbitAroundPivot(dx, dy, gizmoPivot)
                                        } else {
                                            cameraManipulator.orbitByScreenDelta(dx, dy)
                                        }
                                    }
                                    cameraNode.transform = cameraManipulator.getTransform()
                                    projectedTick++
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
                                val pA = marqueeStartState.value
                                val pB = if (event.actionMasked == MotionEvent.ACTION_UP) Offset(event.x, event.y) else marqueeEndState.value
                                marqueeStartState.value = null
                                marqueeEndState.value = null
                                if (event.actionMasked == MotionEvent.ACTION_UP && pA != null && pB != null) {
                                    val draggedDist = hypot(pB.x - pA.x, pB.y - pA.y)
                                    if (draggedDist >= touchSlopPx) {
                                        val bindings = currentPartBindings
                                        val hitIndices = collectMarqueePartIndices(pA, pB)
                                        val hitIds = HashSet<String>(hitIndices.size)
                                        for (idx in hitIndices) {
                                            val id = bindings.getOrNull(idx)?.part?.id ?: continue
                                            hitIds.add(id)
                                        }
                                        currentOnMarqueeSelected(hitIds, currentIsAdditiveMarquee)
                                    }
                                }
                                true
                            }
                            ActiveViewportTouchMode.EDGE_GIZMO -> {
                                val committed = currentPreviewBox
                                val baseBox = currentBaseEditBox
                                val selParts = currentSelectedPartsList
                                activeResizerHandle = null
                                activeSmartGuides = null
                                lastSmartGuideHapticSig = ""
                                touchState.draggedResizerHandle = null
                                touchState.startBox = null
                                if (event.actionMasked == MotionEvent.ACTION_UP) {
                                    if (selParts.size > 1) {
                                        currentOnCommitGroupScale(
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
                                        currentOnCommitEdgeResize(
                                            currentSelectedPart?.id,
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
                                val selParts = currentSelectedPartsList
                                val sel = currentSelectedPart
                                val finalOffset = currentMoveOffset
                                activeMoveHandle = null
                                activeSmartGuides = null
                                lastSmartGuideHapticSig = ""
                                touchState.draggedMoveHandle = null
                                touchState.lockedGizmoSigns = null
                                movePreviewOffsetM = Float3(0f, 0f, 0f)
                                if (event.actionMasked == MotionEvent.ACTION_UP) {
                                    if (selParts.size > 1) {
                                        currentOnCommitGroupMove(
                                            finalOffset.x * 1000.0,
                                            finalOffset.y * 1000.0,
                                            finalOffset.z * 1000.0
                                        )
                                    } else if (sel != null) {
                                        currentOnCommitPartMove(
                                            sel.id,
                                            sel.positionMm.x + finalOffset.x * 1000.0,
                                            (sel.positionMm.y + finalOffset.y * 1000.0)
                                                .coerceAtLeast(currentBaseEditBox.heightY * 500.0),
                                            sel.positionMm.z + finalOffset.z * 1000.0
                                        )
                                    }
                                }
                                true
                            }
                            ActiveViewportTouchMode.ROTATE_GIZMO -> {
                                val selParts = currentSelectedPartsList
                                val sel = currentSelectedPart
                                val finalTilt = currentRotatePreviewTilt
                                val finalGroupRot = currentGroupRotatePreview
                                val curBox = currentBaseEditBox
                                activeRotAxis = null
                                activeRotateProtractor = null
                                touchState.draggedRotAxis = null
                                touchState.rotFingerPx = null
                                rotatePreviewTilt = null
                                groupRotatePreview = null
                                if (selParts.size > 1 && finalGroupRot != null) {
                                    currentOnCommitGroupRotate(
                                        finalGroupRot.first,
                                        finalGroupRot.second,
                                        curBox.centerX * 1000.0,
                                        curBox.centerY * 1000.0,
                                        curBox.centerZ * 1000.0
                                    )
                                } else if (sel != null && finalTilt != null) {
                                    currentOnCommitPartRotate(sel.id, finalTilt.rx, finalTilt.ry, finalTilt.rz)
                                }
                                true
                            }
                            ActiveViewportTouchMode.UNIVERSAL_GIZMO -> {
                                val handle = touchState.draggedUniversalHandle
                                val selParts = currentSelectedPartsList
                                val selSingle = if (selParts.size == 1) selParts.first() else null
                                val finalOffset = currentMoveOffset
                                val committedBox = currentPreviewBox
                                val baseBox = currentBaseEditBox
                                val finalTilt = currentRotatePreviewTilt
                                val finalGroupRot = currentGroupRotatePreview
                                activeUniversalHandle = null
                                activeRotateProtractor = null
                                activeSmartGuides = null
                                lastSmartGuideHapticSig = ""
                                touchState.draggedUniversalHandle = null
                                touchState.lockedGizmoSigns = null
                                touchState.rotFingerPx = null
                                touchState.rotRawAccumDeltaDeg = 0.0
                                touchState.rotStartAngleDeg = 0.0
                                touchState.lastRotSnapSig = ""
                                touchState.startBox = null
                                movePreviewOffsetM = Float3(0f, 0f, 0f)
                                rotatePreviewTilt = null
                                groupRotatePreview = null
                                if (handle != null && event.actionMasked == MotionEvent.ACTION_UP) {
                                    when {
                                        handle.isMove -> {
                                            if (selParts.size > 1) {
                                                currentOnCommitGroupMove(
                                                    finalOffset.x * 1000.0,
                                                    finalOffset.y * 1000.0,
                                                    finalOffset.z * 1000.0
                                                )
                                            } else if (selSingle != null) {
                                                currentOnCommitPartMove(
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
                                                currentOnCommitGroupScale(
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
                                                currentOnCommitUniversalScale(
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
                                                currentOnCommitGroupRotate(
                                                    finalGroupRot.first,
                                                    finalGroupRot.second,
                                                    baseBox.centerX * 1000.0,
                                                    baseBox.centerY * 1000.0,
                                                    baseBox.centerZ * 1000.0
                                                )
                                            } else if (selSingle != null && finalTilt != null) {
                                                currentOnCommitPartRotate(selSingle.id, finalTilt.rx, finalTilt.ry, finalTilt.rz)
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
            },
            onGestureListener = rememberOnGestureListener(
                onLongPress = { motionEvent, _ ->
                    if (touchState.mode == ActiveViewportTouchMode.NONE && !touchState.twoFingerUsed) {
                        val targetId = pickPartByRay(
                            cameraManipulator = cameraManipulator,
                            fovDeg = currentActiveFovDeg,
                            vpW = currentViewportSize.width.toFloat(),
                            vpH = currentViewportSize.height.toFloat(),
                            screenX = motionEvent.x,
                            screenY = motionEvent.y,
                            bindings = currentPartBindings,
                            bvh = currentPartBvh,
                            isOrtho = currentUseTrueOrtho2d
                        )
                        if (targetId != null) {
                            touchState.longPressTriggered = true
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnPartLongPressed(targetId)
                        } else {
                            // Long-press on empty grid activates multi-select & begins marquee drag immediately without releasing finger
                            touchState.longPressTriggered = true
                            touchState.mode = ActiveViewportTouchMode.MARQUEE_BOX
                            touchState.prevX = motionEvent.x
                            touchState.prevY = motionEvent.y
                            marqueeStartState.value = Offset(motionEvent.x, motionEvent.y)
                            marqueeEndState.value = Offset(motionEvent.x, motionEvent.y)
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnEmptySpaceLongPressed()
                        }
                    }
                },
                onSingleTapConfirmed = { motionEvent, _ ->
                    if (!touchState.longPressTriggered) {
                        if (currentIsTapeMeasureMode) {
                            val hit = pickPartHitByRay(
                                cameraManipulator = cameraManipulator,
                                fovDeg = currentActiveFovDeg,
                                vpW = currentViewportSize.width.toFloat(),
                                vpH = currentViewportSize.height.toFloat(),
                                screenX = motionEvent.x,
                                screenY = motionEvent.y,
                                bindings = currentPartBindings,
                                bvh = currentPartBvh,
                                isOrtho = currentUseTrueOrtho2d
                            )
                            if (hit != null) {
                                val binding = currentPartBindings.firstOrNull { it.part.id == hit.partId }
                                if (binding != null) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val boundsMm = bindingToBoundsMm(binding)
                                    val hitMm = Vec3Mm(
                                        hit.worldHitM.x * 1000.0,
                                        hit.worldHitM.y * 1000.0,
                                        hit.worldHitM.z * 1000.0
                                    )
                                    currentOnTapeMeasurePartTapped(binding.part.id, binding.part.name, boundsMm, hitMm)
                                }
                            }
                        } else {
                            val hitJointBinding = if (currentShowJointsInViewer && currentChoolBindings.isNotEmpty()) {
                                val tapX = motionEvent.x
                                val tapY = motionEvent.y
                                val vpW = currentViewportSize.width.toFloat()
                                val vpH = currentViewportSize.height.toFloat()
                                var best: ChoolNodeBinding? = null
                                var bestScore = Float.POSITIVE_INFINITY
                                for (cb in currentChoolBindings) {
                                    val cPx = projectWorldToPx(Float3(cb.worldX, cb.worldY, cb.worldZ)) ?: continue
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
                                                    val pt = projectWorldToPx(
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
                                            currentSelectedPartsList.any {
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
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnJointClick(hitJointBinding.joint)
                            } else {
                                val tappedId = pickPartByRay(
                                    cameraManipulator = cameraManipulator,
                                    fovDeg = currentActiveFovDeg,
                                    vpW = currentViewportSize.width.toFloat(),
                                    vpH = currentViewportSize.height.toFloat(),
                                    screenX = motionEvent.x,
                                    screenY = motionEvent.y,
                                    bindings = currentPartBindings,
                                    bvh = currentPartBvh,
                                    isOrtho = currentUseTrueOrtho2d
                                )
                                if (tappedId == null) {
                                    currentOnEmptySpaceTapped()
                                } else {
                                    currentOnPartTapped(tappedId)
                                }
                            }
                        }
                    }
                },
                onDoubleTap = { motionEvent, _ ->
                    val targetId = pickPartByRay(
                        cameraManipulator = cameraManipulator,
                        fovDeg = currentActiveFovDeg,
                        vpW = currentViewportSize.width.toFloat(),
                        vpH = currentViewportSize.height.toFloat(),
                        screenX = motionEvent.x,
                        screenY = motionEvent.y,
                        bindings = currentPartBindings,
                        bvh = currentPartBvh,
                        isOrtho = currentUseTrueOrtho2d
                    )
                    if (targetId != null) {
                        currentOnPartTapped(targetId)
                        val binding = currentPartBindings.firstOrNull { it.part.id == targetId }
                        if (binding != null) {
                            val center = Float3(binding.worldX, binding.worldY, binding.worldZ)
                            val partMax = maxOf(binding.boxW, binding.boxH, binding.boxD).coerceAtLeast(0.18f)
                            cameraManipulator.focusOnBox(center, partMax)
                            cameraNode.transform = cameraManipulator.getTransform()
                            applyProjectionFov(currentActiveFovDeg, currentViewportSize.width, currentViewportSize.height, ortho2d = currentUseTrueOrtho2d)
                            projectedTick++
                        }
                    } else {
                        snapCameraSmooth(
                            targetPose = ViewCubeCameraPose(
                                ViewCubeMath.HOME_YAW_RAD,
                                ViewCubeMath.HOME_PITCH_RAD,
                                ViewCubeMath.HOME_ROLL_RAD
                            ),
                            resetTargetAndDist = true
                        )
                    }
                }
            )
        )

        // AutoCAD / 3ds Max style external engineering dimensioning overlay
        if (showDimensions && partBindings.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val cadDimBox = remember(
                selectedPartsList,
                partBindings,
                previewBox,
                baseEditBox,
                movePreviewOffsetM,
                activeResizerHandle,
                activeUniversalHandle,
                isEdgeEditMode,
                activeGizmoMode,
                design.spec
            ) {
                when {
                    selectedPartsList.isNotEmpty() -> {
                        val activeBox = when {
                            (isEdgeEditMode && activeResizerHandle != null) ||
                                (activeGizmoMode != null && activeUniversalHandle?.isScale == true) -> previewBox
                            abs(movePreviewOffsetM.x) > 0.0001f || abs(movePreviewOffsetM.y) > 0.0001f || abs(movePreviewOffsetM.z) > 0.0001f -> BoxMeters(
                                minX = baseEditBox.minX + movePreviewOffsetM.x,
                                maxX = baseEditBox.maxX + movePreviewOffsetM.x,
                                minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
                                maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
                                minZ = baseEditBox.minZ + movePreviewOffsetM.z,
                                maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
                            )
                            selectedPartsList.size == 1 -> {
                                val p = selectedPartsList.first()
                                val bbox = FreeDesignEngine.resolveBoundingDimsMm(p)
                                val bw = (bbox.widthX / 1000.0).toFloat()
                                val bh = (bbox.heightY / 1000.0).toFloat()
                                val bd = (bbox.depthZ / 1000.0).toFloat()
                                val cx = (p.positionMm.x / 1000.0).toFloat()
                                val cy = (p.positionMm.y / 1000.0).toFloat()
                                val cz = (p.positionMm.z / 1000.0).toFloat()
                                BoxMeters(cx - bw / 2f, cx + bw / 2f, cy - bh / 2f, cy + bh / 2f, cz - bd / 2f, cz + bd / 2f)
                            }
                            else -> baseEditBox
                        }
                        CadDimBoxMeters(
                            minX = activeBox.minX,
                            maxX = activeBox.maxX,
                            minY = activeBox.minY,
                            maxY = activeBox.maxY,
                            minZ = activeBox.minZ,
                            maxZ = activeBox.maxZ
                        )
                    }
                    else -> {
                        val gb = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)
                        if (gb != null) {
                            val (c, d) = gb
                            val cx = (c.x / 1000.0).toFloat()
                            val cy = (c.y / 1000.0).toFloat()
                            val cz = (c.z / 1000.0).toFloat()
                            val bw = (d.widthX / 1000.0).toFloat()
                            val bh = (d.heightY / 1000.0).toFloat()
                            val bd = (d.depthZ / 1000.0).toFloat()
                            CadDimBoxMeters(cx - bw / 2f, cx + bw / 2f, cy - bh / 2f, cy + bh / 2f, cz - bd / 2f, cz + bd / 2f)
                        } else {
                            val hw = (design.spec.overallWidthMm / 2000.0).toFloat()
                            val h = (design.spec.overallHeightMm / 1000.0).toFloat()
                            val hd = (design.spec.overallDepthMm / 2000.0).toFloat()
                            CadDimBoxMeters(-hw, hw, 0f, h, -hd, hd)
                        }
                    }
                }
            }
            val partCallouts = remember(partBindings, effectiveSelectedIds, showAllPartsDimensions) {
                if (!showAllPartsDimensions) emptyList()
                else partBindings.map { b ->
                    CadPartCalloutItem(
                        part = b.part,
                        worldCenter = Float3(b.worldX, b.worldY, b.worldZ),
                        halfW = b.boxW * 0.5f,
                        halfH = b.boxH * 0.5f,
                        halfD = b.boxD * 0.5f,
                        isSelected = b.part.id in effectiveSelectedIds
                    )
                }
            }
            CadExternalDimensionsOverlay(
                showDimensions = showDimensions,
                showAllPartsDimensions = showAllPartsDimensions,
                viewportSize = viewportSize,
                frameTick = projectedTick,
                dimBox = cadDimBox,
                partCallouts = partCallouts,
                unitSystem = unitSystem,
                viewportTheme = viewportTheme,
                project = ::projectWorldToPx
            )
        }

        // Bounding Box Item Resizer Overlay (26 Face/Edge/Corner handles for single & multi-select)
        if (isEdgeEditMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val activeBox = if (activeResizerHandle != null) previewBox else baseEditBox
            val frameTick = projectedTick

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val tickGuard = frameTick
                    drawBoundingBoxResizer(
                        minX = activeBox.minX,
                        maxX = activeBox.maxX,
                        minY = activeBox.minY,
                        maxY = activeBox.maxY,
                        minZ = activeBox.minZ,
                        maxZ = activeBox.maxZ,
                        cameraEye = cameraManipulator.eyeWorldPos(),
                        activeHandle = activeResizerHandle,
                        project = ::projectWorldToPx
                    )
                }

                // Bottom HUD: Proportional corner lock toggle + live dimensions while dragging
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = liveReadoutBottomOffset)
                ) {
                    activeResizerHandle?.let { handle ->
                        val wStr = UnitConverter.format(activeBox.widthX * 1000.0, unitSystem)
                        val hStr = UnitConverter.format(activeBox.heightY * 1000.0, unitSystem)
                        val dStr = UnitConverter.format(activeBox.depthZ * 1000.0, unitSystem)
                        val groupNote = if (selectedPartsList.size > 1) " (${selectedPartsList.size})" else ""
                        Surface(
                            color = Color(0xFF1F2937).copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("resizer_live_readout")
                        ) {
                            Text(
                                text = "${handle.label}$groupNote:  W $wStr × H $hStr × D $dStr",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } ?: run {
                        FilterChip(
                            selected = uniformResizerCorner,
                            onClick = { uniformResizerCorner = !uniformResizerCorner },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (uniformResizerCorner) {
                                        Icons.Default.Lock
                                    } else {
                                        Icons.Default.LockOpen
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.resizer_uniform_lock),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("viewport_resizer_uniform_lock_chip")
                        )
                    }
                }
            }
        } else if (false && isMovePartMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()

            val movedBox = BoxMeters(
                minX = baseEditBox.minX + movePreviewOffsetM.x,
                maxX = baseEditBox.maxX + movePreviewOffsetM.x,
                minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
                maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
                minZ = baseEditBox.minZ + movePreviewOffsetM.z,
                maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
            )
            val gizmoOrigin = Float3(movedBox.centerX, movedBox.centerY, movedBox.centerZ)
            val armM = computeConstantGizmoArmM(
                gizmoOrigin = gizmoOrigin,
                vpW = viewportSize.width,
                vpH = viewportSize.height,
                sizeScale = gizmoSize.scaleMultiplier,
                targetFraction = 0.22f,
                fovDeg = activeFovDeg
            )
            val frameTick = projectedTick

            val projectedCorners = remember(frameTick, movedBox, vpW, vpH) {
                movedBox.corners().map { projectWorldToPx(it) }
            }
            val centerPx = remember(frameTick, gizmoOrigin, vpW, vpH) {
                projectWorldToPx(gizmoOrigin)
            }
            val moveSigns = remember(frameTick, gizmoOrigin, armM, vpW, vpH, activeMoveHandle, gizmoFlipSensitivity) {
                touchState.lockedGizmoSigns ?: computeViewportGizmoSigns(
                    origin = gizmoOrigin,
                    cameraEye = cameraManipulator.eyeWorldPos(),
                    armM = armM,
                    tipFrac = 1.20f,
                    vpW = vpW,
                    vpH = vpH,
                    marginPx = gizmoMarginPx,
                    prev = touchState.lastGizmoSigns,
                    flipSensitivity = gizmoFlipSensitivity,
                    project = ::projectWorldToPx
                ).also { touchState.lastGizmoSigns = it }
            }
            val tipPxMap = remember(frameTick, gizmoOrigin, armM, vpW, vpH, moveSigns) {
                mapOf(
                    MoveAxisHandle.X to projectWorldToPx(gizmoOrigin + Float3(armM * moveSigns.x, 0f, 0f)),
                    MoveAxisHandle.Y to projectWorldToPx(gizmoOrigin + Float3(0f, armM * moveSigns.y, 0f)),
                    MoveAxisHandle.Z to projectWorldToPx(gizmoOrigin + Float3(0f, 0f, armM * moveSigns.z))
                )
            }

            val gizmoTextMeasurer = rememberTextMeasurer()

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val edgePairs = listOf(
                        0 to 1, 1 to 2, 2 to 3, 3 to 0,
                        4 to 5, 5 to 6, 6 to 7, 7 to 4,
                        0 to 4, 1 to 5, 2 to 6, 3 to 7
                    )
                    val boxColor = if (activeMoveHandle != null) Color(0xFFE8A33D) else Color(0xFF16A34A)
                    val dashEffect = if (activeMoveHandle != null) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    edgePairs.forEach { (i, j) ->
                        val a = projectedCorners.getOrNull(i)
                        val b = projectedCorners.getOrNull(j)
                        if (a != null && b != null) {
                            drawLine(
                                color = boxColor,
                                start = a,
                                end = b,
                                strokeWidth = if (activeMoveHandle != null) 2.5f else 1.7f,
                                pathEffect = dashEffect
                            )
                        }
                    }

                    val origin = centerPx
                    if (origin != null) {
                        val arrowAxes = listOf(
                            Triple(MoveAxisHandle.X, "X", tipPxMap[MoveAxisHandle.X]),
                            Triple(MoveAxisHandle.Y, "Y", tipPxMap[MoveAxisHandle.Y]),
                            Triple(MoveAxisHandle.Z, "Z", tipPxMap[MoveAxisHandle.Z])
                        )
                        arrowAxes.forEach { (handle, axisTag, tip) ->
                            if (tip == null) return@forEach
                            val dx = tip.x - origin.x
                            val dy = tip.y - origin.y
                            val len = hypot(dx, dy)
                            if (len < 6f) return@forEach
                            val ux = dx / len
                            val uy = dy / len
                            val px = -uy
                            val py = ux
                            val isActive = activeMoveHandle == handle

                            // Extended active axis guide rail across the screen while dragging
                            if (isActive) {
                                drawLine(
                                    color = handle.color.copy(alpha = 0.45f),
                                    start = Offset(origin.x - ux * 600f, origin.y - uy * 600f),
                                    end = Offset(tip.x + ux * 600f, tip.y + uy * 600f),
                                    strokeWidth = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            } else {
                                drawLine(
                                    color = handle.color.copy(alpha = 0.42f),
                                    start = Offset(origin.x - dx * 0.25f, origin.y - dy * 0.25f),
                                    end = origin,
                                    strokeWidth = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                            }

                            val headLen = if (isActive) 18.dp.toPx() else 15.dp.toPx()
                            val headHalfW = if (isActive) 9.5.dp.toPx() else 8.dp.toPx()
                            val shaftEnd = Offset(tip.x - ux * (headLen * 0.72f), tip.y - uy * (headLen * 0.72f))

                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = origin,
                                end = shaftEnd,
                                strokeWidth = if (isActive) 11f else 8f
                            )
                            drawLine(
                                color = handle.color,
                                start = origin,
                                end = shaftEnd,
                                strokeWidth = if (isActive) 7.5f else 5.5f
                            )

                            val arrowPath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(tip.x, tip.y)
                                lineTo(
                                    tip.x - ux * headLen + px * headHalfW,
                                    tip.y - uy * headLen + py * headHalfW
                                )
                                lineTo(
                                    tip.x - ux * headLen - px * headHalfW,
                                    tip.y - uy * headLen - py * headHalfW
                                )
                                close()
                            }
                            drawPath(path = arrowPath, color = handle.color)
                            drawPath(
                                path = arrowPath,
                                color = Color.White,
                                style = Stroke(width = 2.dp.toPx())
                            )

                            val labelCenter = Offset(tip.x + ux * 15.dp.toPx(), tip.y + uy * 15.dp.toPx())
                            val badgeR = if (isActive) 11.dp.toPx() else 9.5.dp.toPx()
                            drawCircle(color = Color.White, radius = badgeR + 1.5.dp.toPx(), center = labelCenter)
                            drawCircle(color = handle.color, radius = badgeR, center = labelCenter)
                            val measured = gizmoTextMeasurer.measure(
                                text = AnnotatedString(axisTag),
                                style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(
                                    labelCenter.x - measured.size.width / 2f,
                                    labelCenter.y - measured.size.height / 2f
                                )
                            )
                        }

                        val centerRadius = if (activeMoveHandle == MoveAxisHandle.FREE_XZ) 19.dp.toPx() else 14.dp.toPx()
                        drawCircle(color = Color.White, radius = centerRadius + 2.dp.toPx(), center = origin)
                        drawCircle(color = MoveAxisHandle.FREE_XZ.color, radius = centerRadius, center = origin)
                        val dR = centerRadius * 0.5f
                        val diamond = androidx.compose.ui.graphics.Path().apply {
                            moveTo(origin.x, origin.y - dR)
                            lineTo(origin.x + dR, origin.y)
                            lineTo(origin.x, origin.y + dR)
                            lineTo(origin.x - dR, origin.y)
                            close()
                        }
                        drawPath(path = diamond, color = Color.White, style = Stroke(width = 2.dp.toPx()))
                    }
                }

                activeMoveHandle?.let { handle ->
                    val dxMm = movePreviewOffsetM.x * 1000.0
                    val dyMm = movePreviewOffsetM.y * 1000.0
                    val dzMm = movePreviewOffsetM.z * 1000.0
                    val readoutText = if (selectedPartsList.size > 1) {
                        val dxStr = UnitConverter.format(dxMm, unitSystem)
                        val dyStr = UnitConverter.format(dyMm, unitSystem)
                        val dzStr = UnitConverter.format(dzMm, unitSystem)
                        "Group (${selectedPartsList.size}) ${handle.label}: ΔX $dxStr • ΔY $dyStr • ΔZ $dzStr"
                    } else {
                        val single = selectedPartsList.first()
                        val xMm = single.positionMm.x + dxMm
                        val yMm = (single.positionMm.y + dyMm).coerceAtLeast(baseEditBox.heightY * 500.0)
                        val zMm = single.positionMm.z + dzMm
                        val xStr = UnitConverter.format(xMm, unitSystem)
                        val yStr = UnitConverter.format(yMm, unitSystem)
                        val zStr = UnitConverter.format(zMm, unitSystem)
                        "${handle.label}:  X $xStr  •  Y $yStr  •  Z $zStr"
                    }
                    Surface(
                        color = Color(0xFF1F2937).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = liveReadoutBottomOffset)
                    ) {
                        Text(
                            text = readoutText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else if (false && isRotatePartMode && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val gizmoOrigin = Float3(baseEditBox.centerX, baseEditBox.centerY, baseEditBox.centerZ)
            val ringRadiusM = (maxOf(baseEditBox.widthX, baseEditBox.heightY, baseEditBox.depthZ) * 0.65f * gizmoSize.scaleMultiplier)
                .coerceIn(0.11f, 0.62f)
            val frameTick = projectedTick
            val shownTilt = if (selectedPartsList.size == 1 && selectedPartForResize != null) {
                rotatePreviewTilt ?: selectedPartForResize.tiltRotationDeg
            } else {
                val gp = groupRotatePreview
                if (gp != null) {
                    when (gp.first) {
                        StudioArrayAxis.X -> RotationDeg(rx = gp.second)
                        StudioArrayAxis.Y -> RotationDeg(ry = gp.second)
                        StudioArrayAxis.Z -> RotationDeg(rz = gp.second)
                    }
                } else RotationDeg()
            }
            val rotQuat = FreeDesignEngine.eulerDegToQuat(shownTilt.rx, shownTilt.ry, shownTilt.rz)

            val rotTextMeasurer = rememberTextMeasurer()
            val liveProtractor = activeRotateProtractor

            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tickGuard = frameTick
                val steps = 28
                fun drawAxisRing(axis: StudioArrayAxis, color: Color, localPt: (Double) -> Triple<Double, Double, Double>) {
                    val isActive = activeRotAxis == axis
                    var prev: Offset? = null
                    for (i in 0..steps) {
                        val a = (i.toDouble() / steps) * 2.0 * PI
                        val (lx, ly, lz) = localPt(a)
                        val rVec = FreeDesignEngine.rotateVecByQuat(rotQuat, lx, ly, lz)
                        val wp = Float3(
                            gizmoOrigin.x + rVec.x.toFloat(),
                            gizmoOrigin.y + rVec.y.toFloat(),
                            gizmoOrigin.z + rVec.z.toFloat()
                        )
                        val cur = projectWorldToPx(wp)
                        if (prev != null && cur != null) {
                            drawLine(
                                color = if (isActive) Color(0xFFE8A33D) else color.copy(alpha = 0.80f),
                                start = prev!!,
                                end = cur,
                                strokeWidth = if (isActive) 5.0f else 2.8f
                            )
                        }
                        prev = cur
                    }
                }
                val r = ringRadiusM.toDouble()
                drawAxisRing(StudioArrayAxis.X, Color(0xFFEF4444)) { a -> Triple(0.0, r * cos(a), r * sin(a)) }
                drawAxisRing(StudioArrayAxis.Y, Color(0xFF16A34A)) { a -> Triple(r * cos(a), 0.0, r * sin(a)) }
                drawAxisRing(StudioArrayAxis.Z, Color(0xFF2563EB)) { a -> Triple(r * cos(a), r * sin(a), 0.0) }
                if (liveProtractor != null) {
                    drawRotateProtractorOverlay(
                        state = liveProtractor,
                        textMeasurer = rotTextMeasurer,
                        project = ::projectWorldToPx
                    )
                }
            }

            Surface(
                color = Color(0xFF1F2937).copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = liveReadoutBottomOffset)
            ) {
                val speedHint = liveProtractor?.let {
                    if (it.speedScale < 0.75f) " • ${String.format(java.util.Locale.US, "%.1f×", it.speedScale)} Fine" else ""
                } ?: ""
                val label = if (selectedPartsList.size > 1) {
                    val gp = groupRotatePreview
                    if (gp != null) "Group (${selectedPartsList.size}) Rotate ${gp.first.name}: ${GizmoMath.formatDegreeLabel(gp.second, speedHint.isNotEmpty())}$speedHint"
                    else "Group (${selectedPartsList.size}) Rotate: Drag X/Y/Z ring"
                } else {
                    "Rotate: X ${shownTilt.rx.roundToInt()}° • Y ${shownTilt.ry.roundToInt()}° • Z ${shownTilt.rz.roundToInt()}°$speedHint"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else if (activeGizmoMode != null && selectedPartsList.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val activeHandle = activeUniversalHandle
            val shownBox = when {
                activeHandle?.isScale == true -> previewBox
                else -> BoxMeters(
                    minX = baseEditBox.minX + movePreviewOffsetM.x,
                    maxX = baseEditBox.maxX + movePreviewOffsetM.x,
                    minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
                    maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
                    minZ = baseEditBox.minZ + movePreviewOffsetM.z,
                    maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
                )
            }
            val gizmoOrigin = Float3(shownBox.centerX, shownBox.centerY, shownBox.centerZ)
            val armM = computeConstantGizmoArmM(
                gizmoOrigin = gizmoOrigin,
                vpW = viewportSize.width,
                vpH = viewportSize.height,
                sizeScale = gizmoSize.scaleMultiplier,
                targetFraction = 0.29f,
                fovDeg = activeFovDeg
            )
            val frameTick = projectedTick
            val gizmoTextMeasurer = rememberTextMeasurer()
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()
            val tipFracForMode = when (activeGizmoMode) {
                GizmoToolMode.SCALE_ONLY -> 1.15f
                GizmoToolMode.ROTATE_ONLY -> 0.88f
                else -> 1.34f
            }
            val dynSigns = remember(frameTick, gizmoOrigin, armM, vpW, vpH, activeHandle, activeGizmoMode, gizmoFlipSensitivity) {
                touchState.lockedGizmoSigns ?: computeViewportGizmoSigns(
                    origin = gizmoOrigin,
                    cameraEye = cameraManipulator.eyeWorldPos(),
                    armM = armM,
                    tipFrac = tipFracForMode,
                    vpW = vpW,
                    vpH = vpH,
                    marginPx = gizmoMarginPx,
                    prev = touchState.lastGizmoSigns,
                    flipSensitivity = gizmoFlipSensitivity,
                    project = ::projectWorldToPx
                ).also { touchState.lastGizmoSigns = it }
            }
            val liveProtractor = if (activeGizmoMode != GizmoToolMode.SCALE_ONLY && activeHandle?.isRotate == true) activeRotateProtractor else null

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val tickGuard = frameTick
                    drawUniversalTransformGizmo(
                        origin = gizmoOrigin,
                        armM = armM,
                        signs = dynSigns,
                        activeHandle = activeHandle,
                        protractor = liveProtractor,
                        textMeasurer = gizmoTextMeasurer,
                        mode = activeGizmoMode,
                        sizeScale = gizmoSize.scaleMultiplier,
                        project = ::projectWorldToPx
                    )
                }

                activeHandle?.let { h ->
                    val readoutText = when {
                        h.isMove -> {
                            val dxMm = movePreviewOffsetM.x * 1000.0
                            val dyMm = movePreviewOffsetM.y * 1000.0
                            val dzMm = movePreviewOffsetM.z * 1000.0
                            if (selectedPartsList.size > 1) {
                                "${h.label} (${selectedPartsList.size}): ΔX ${UnitConverter.format(dxMm, unitSystem)} • ΔY ${UnitConverter.format(dyMm, unitSystem)} • ΔZ ${UnitConverter.format(dzMm, unitSystem)}"
                            } else {
                                val single = selectedPartsList.first()
                                val xMm = single.positionMm.x + dxMm
                                val yMm = (single.positionMm.y + dyMm).coerceAtLeast(baseEditBox.heightY * 500.0)
                                val zMm = single.positionMm.z + dzMm
                                "${h.label}:  X ${UnitConverter.format(xMm, unitSystem)}  •  Y ${UnitConverter.format(yMm, unitSystem)}  •  Z ${UnitConverter.format(zMm, unitSystem)}"
                            }
                        }
                        h.isScale -> {
                            val wStr = UnitConverter.format(shownBox.widthX * 1000.0, unitSystem)
                            val hStr = UnitConverter.format(shownBox.heightY * 1000.0, unitSystem)
                            val dStr = UnitConverter.format(shownBox.depthZ * 1000.0, unitSystem)
                            "${h.label}:  W $wStr × H $hStr × D $dStr"
                        }
                        else -> {
                            val p = liveProtractor
                            val speedHint = p?.let {
                                if (it.speedScale < 0.75f) " • ${String.format(java.util.Locale.US, "%.1f×", it.speedScale)} Fine" else ""
                            } ?: ""
                            val alignHint = when (p?.alignKind) {
                                RotationAlignKind.HORIZONTAL_VERTICAL ->
                                    p.snappedWorldAngleDeg?.let { " • Aligned ${it.roundToInt()}°" } ?: ""
                                RotationAlignKind.DIAGONAL_45 ->
                                    p.snappedWorldAngleDeg?.let { " • 45° Grid ${it.roundToInt()}°" } ?: ""
                                else -> ""
                            }
                            if (selectedPartsList.size > 1) {
                                val degVal = p?.deltaDeg ?: groupRotatePreview?.second ?: 0.0
                                "${h.label} (${selectedPartsList.size}): ${GizmoMath.formatDegreeLabel(degVal, speedHint.isNotEmpty())}$alignHint$speedHint"
                            } else {
                                val t = rotatePreviewTilt ?: selectedPartsList.first().tiltRotationDeg
                                val deltaPart = p?.let { " (${GizmoMath.formatDegreeLabel(it.deltaDeg, speedHint.isNotEmpty())})" } ?: ""
                                "${h.label}$deltaPart: X ${t.rx.roundToInt()}° • Y ${t.ry.roundToInt()}° • Z ${t.rz.roundToInt()}°$alignHint$speedHint"
                            }
                        }
                    }
                    val pillBorderColor = when (liveProtractor?.alignKind) {
                        RotationAlignKind.HORIZONTAL_VERTICAL -> Color(0xFF10B981)
                        RotationAlignKind.DIAGONAL_45 -> Color(0xFF38BDF8)
                        else -> Color.Transparent
                    }
                    Surface(
                        color = Color(0xFF1F2937).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        border = if (pillBorderColor != Color.Transparent) androidx.compose.foundation.BorderStroke(1.2.dp, pillBorderColor) else null,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = liveReadoutBottomOffset)
                            .testTag("universal_gizmo_live_readout")
                    ) {
                        Text(
                            text = readoutText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Smart Guides Overlay (Alignment Rays & Equal-Spacing Pills during move/resize drags)
        if (smartGuidesEnabled) {
            SmartGuidesOverlay(
                guidesResult = activeSmartGuides,
                unitSystem = unitSystem,
                viewportSize = viewportSize,
                frameTick = projectedTick,
                project = ::projectWorldToPx
            )
        }

        // 3D Tape Measure Overlay (Pinned & active measurements live-synced with part bounds)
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

        // Marquee Selection Box Overlay (isolated child composable powered by BVH query & O(K) dot draw)
        MarqueeSelectionOverlay(
            isMultiSelectMode = isMultiSelectMode || marqueeStartState.value != null,
            startState = marqueeStartState,
            endState = marqueeEndState,
            bindings = partBindings,
            liveReadoutBottomOffset = liveReadoutBottomOffset,
            project = ::projectWorldToPx,
            collectHitIndices = ::collectMarqueePartIndices
        )

        // Wireframe Mode: Crisp theme-balanced vector overlay for parts & chool joints + zoom-triggered chool dimension pills
        if (isWireframeMode && viewportSize.width > 10 && viewportSize.height > 10) {
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()
            val choolMeasurer = rememberTextMeasurer()
            val wireFrameTick = projectedTick
            val choolBadgeLabelPrefix = stringResource(R.string.chool_wireframe_badge)
            val halfLapBadgeLabel = stringResource(R.string.joinery_template_half_lap)
            val dovetailBadgeLabel = stringResource(R.string.joinery_template_dovetail)
            val dadoBadgeLabel = stringResource(R.string.joinery_template_dado)

            fun projectWirePt(worldPos: Float3): Offset? {
                return try {
                    val uv = cameraNode.worldToView(worldPos)
                    val sx = uv.x * vpW
                    val sy = (1f - uv.y) * vpH
                    if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
                } catch (_: Throwable) {
                    null
                }
            }

            fun boxCornersWorld(
                cx: Float,
                cy: Float,
                cz: Float,
                hx: Float,
                hy: Float,
                hz: Float,
                q: FreeDesignEngine.Quat4
            ): Array<Offset?> {
                val out = arrayOfNulls<Offset>(8)
                var idx = 0
                for (sySign in -1..1 step 2) {
                    val ly = sySign * hy
                    for (szSign in -1..1 step 2) {
                        val lz = szSign * hz
                        for (sxSign in -1..1 step 2) {
                            val lx = sxSign * hx
                            val r = FreeDesignEngine.rotateVecByQuat(
                                q,
                                lx.toDouble(),
                                ly.toDouble(),
                                lz.toDouble()
                            )
                            out[idx++] = projectWirePt(
                                Float3(cx + r.x.toFloat(), cy + r.y.toFloat(), cz + r.z.toFloat())
                            )
                        }
                    }
                }
                return out
            }

            val boxEdges = remember {
                intArrayOf(
                    0, 1, 1, 3, 3, 2, 2, 0, // bottom face
                    4, 5, 5, 7, 7, 6, 6, 4, // top face
                    0, 4, 1, 5, 2, 6, 3, 7  // vertical edges
                )
            }
            val boxFaces = remember {
                arrayOf(
                    intArrayOf(0, 1, 3, 2),
                    intArrayOf(4, 5, 7, 6),
                    intArrayOf(0, 1, 5, 4),
                    intArrayOf(2, 3, 7, 6),
                    intArrayOf(0, 2, 6, 4),
                    intArrayOf(1, 3, 7, 5)
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tickGuard = wireFrameTick
                val partStrokeW = 1.25.dp.toPx()
                val selStrokeW = 2.1.dp.toPx()
                val jointStrokeW = 1.9.dp.toPx()
                val jointSelStrokeW = 2.4.dp.toPx()
                val mortiseDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val leaderDash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                val fadeStartPx = 40.dp.toPx()
                val fadeFullPx = 66.dp.toPx()

                fun drawOrientedBox(
                    corners: Array<Offset?>,
                    edgeColor: Color,
                    strokeWidthPx: Float,
                    fillColor: Color? = null,
                    pathEffect: PathEffect? = null
                ) {
                    if (fillColor != null) {
                        val fPath = androidx.compose.ui.graphics.Path()
                        boxFaces.forEach { face ->
                            val p0 = corners[face[0]] ?: return@forEach
                            val p1 = corners[face[1]] ?: return@forEach
                            val p2 = corners[face[2]] ?: return@forEach
                            val p3 = corners[face[3]] ?: return@forEach
                            fPath.reset()
                            fPath.moveTo(p0.x, p0.y)
                            fPath.lineTo(p1.x, p1.y)
                            fPath.lineTo(p2.x, p2.y)
                            fPath.lineTo(p3.x, p3.y)
                            fPath.close()
                            drawPath(path = fPath, color = fillColor)
                        }
                    }
                    var i = 0
                    while (i < boxEdges.size) {
                        val a = corners[boxEdges[i]]
                        val b = corners[boxEdges[i + 1]]
                        if (a != null && b != null) {
                            drawLine(
                                color = edgeColor,
                                start = a,
                                end = b,
                                strokeWidth = strokeWidthPx,
                                pathEffect = pathEffect
                            )
                        }
                        i += 2
                    }
                }

                // 1. Crisp balanced vector wireframes for all wood parts (unselected first, selected on top)
                val orderedParts = partBindings.sortedBy { if (it.isSelected) 1 else 0 }
                orderedParts.forEach { b ->
                    val isComp = selectedCompartmentId != null && b.part.groupId == selectedCompartmentId
                    val edgeColor = when {
                        b.isSelected -> wirePalette.selectedEdge
                        isComp -> wirePalette.compEdge
                        else -> wirePalette.defaultEdge
                    }
                    val fillColor = when {
                        b.isSelected -> wirePalette.selectedFill
                        else -> wirePalette.partFill
                    }
                    val corners = boxCornersWorld(
                        cx = b.worldX,
                        cy = b.worldY,
                        cz = b.worldZ,
                        hx = b.boxW * 0.5f,
                        hy = b.boxH * 0.5f,
                        hz = b.boxD * 0.5f,
                        q = b.totalQuat
                    )
                    drawOrientedBox(
                        corners = corners,
                        edgeColor = edgeColor,
                        strokeWidthPx = if (b.isSelected) selStrokeW else partStrokeW,
                        fillColor = fillColor
                    )
                }

                // 2. Mortise pockets (dashed, theme-balanced so holes are unmistakable)
                mortiseBindings.forEach { mb ->
                    if (mb.sizeX <= 0f || mb.sizeY <= 0f || mb.sizeZ <= 0f) return@forEach
                    val j = mb.joint
                    val isSelJoint = j.tenonPartId in effectiveSelectedIds || j.mortisePartId in effectiveSelectedIds
                    val mColor = when {
                        isSelJoint -> wirePalette.choolSelected
                        j.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                        j.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                        j.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                            j.jointType.spec.geometryKind == JointGeometryKind.FINGER ||
                            j.jointType.spec.geometryKind == JointGeometryKind.BUTTERFLY_KEY -> wirePalette.choolDovetail
                        j.jointType.spec.geometryKind == JointGeometryKind.HARDWARE_BRACKET ||
                            j.jointType.spec.geometryKind == JointGeometryKind.FASTENER_PIN ||
                            j.jointType.spec.geometryKind == JointGeometryKind.SCARF ||
                            j.jointType.spec.geometryKind == JointGeometryKind.MITER -> Color(j.jointType.group.colorHex)
                        else -> wirePalette.choolDado
                    }
                    val corners = boxCornersWorld(
                        cx = mb.worldX,
                        cy = mb.worldY,
                        cz = mb.worldZ,
                        hx = mb.sizeX * 0.5f,
                        hy = mb.sizeY * 0.5f,
                        hz = mb.sizeZ * 0.5f,
                        q = mb.totalQuat
                    )
                    drawOrientedBox(
                        corners = corners,
                        edgeColor = mColor.copy(alpha = if (isSelJoint) 0.95f else 0.78f),
                        strokeWidthPx = if (isSelJoint) 1.9.dp.toPx() else 1.4.dp.toPx(),
                        fillColor = mColor.copy(alpha = if (isSelJoint) 0.14f else 0.08f),
                        pathEffect = mortiseDash
                    )
                }

                // 3. Chool / Tenon / Half-Lap / Dovetail / Dado solid-tint wireframes + zoom-only dimension pills
                val placedBadgeCenters = mutableListOf<Offset>()
                val candidateBindings = choolBindings.sortedByDescending { cb ->
                    val j = cb.joint
                    if (j.tenonPartId == selectedPartId || j.mortisePartId == selectedPartId) 1 else 0
                }

                candidateBindings.forEach { cb ->
                    val joint = cb.joint
                    val isSelectedJoint = joint.tenonPartId in effectiveSelectedIds || joint.mortisePartId in effectiveSelectedIds
                    val lineColor = when {
                        isSelectedJoint -> wirePalette.choolSelected
                        joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                        joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                        joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.FINGER ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.BUTTERFLY_KEY -> wirePalette.choolDovetail
                        joint.jointType.spec.geometryKind == JointGeometryKind.HARDWARE_BRACKET ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.FASTENER_PIN ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.SCARF ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.MITER -> Color(joint.jointType.group.colorHex)
                        else -> wirePalette.choolDado
                    }

                    val hasLocalDims = cb.sizeX > 0f && cb.sizeY > 0f && cb.sizeZ > 0f
                    var screenSpanPx = 0f
                    if (hasLocalDims) {
                        val corners = boxCornersWorld(
                            cx = cb.worldX,
                            cy = cb.worldY,
                            cz = cb.worldZ,
                            hx = cb.sizeX * 0.5f,
                            hy = cb.sizeY * 0.5f,
                            hz = cb.sizeZ * 0.5f,
                            q = cb.totalQuat
                        )
                        drawOrientedBox(
                            corners = corners,
                            edgeColor = lineColor,
                            strokeWidthPx = if (isSelectedJoint) jointSelStrokeW else jointStrokeW,
                            fillColor = lineColor.copy(alpha = if (isSelectedJoint) 0.28f else 0.19f)
                        )
                        var minSx = Float.POSITIVE_INFINITY
                        var maxSx = Float.NEGATIVE_INFINITY
                        var minSy = Float.POSITIVE_INFINITY
                        var maxSy = Float.NEGATIVE_INFINITY
                        corners.forEach { pt ->
                            if (pt != null) {
                                if (pt.x < minSx) minSx = pt.x
                                if (pt.x > maxSx) maxSx = pt.x
                                if (pt.y < minSy) minSy = pt.y
                                if (pt.y > maxSy) maxSy = pt.y
                            }
                        }
                        if (maxSx > minSx || maxSy > minSy) {
                            screenSpanPx = hypot(maxSx - minSx, maxSy - minSy)
                        }
                    }

                    // Show Chool dimension pill ONLY when zoomed in close on the chool
                    val pillAlpha = ((screenSpanPx - fadeStartPx) / (fadeFullPx - fadeStartPx)).coerceIn(0f, 1f)
                    if (pillAlpha > 0.05f) {
                        val cPx = projectWirePt(Float3(cb.worldX, cb.worldY, cb.worldZ))
                        if (cPx != null &&
                            cPx.x in 30f..(vpW - 30f) &&
                            cPx.y in 60f..(vpH - 60f) &&
                            placedBadgeCenters.size < 6 &&
                            placedBadgeCenters.none { hypot(it.x - cPx.x, it.y - cPx.y) < 115f }
                        ) {
                            placedBadgeCenters += cPx
                            val dTxt = UnitConverter.format(joint.tenonDepthMm, unitSystem)
                            val wTxt = UnitConverter.format(joint.tenonWidthMm, unitSystem)
                            val tTxt = UnitConverter.format(joint.tenonThicknessMm, unitSystem)
                            val typePrefix = when (joint.jointType.spec.geometryKind) {
                                JointGeometryKind.TENON_MORTISE -> choolBadgeLabelPrefix
                                JointGeometryKind.LAP -> halfLapBadgeLabel
                                JointGeometryKind.DOVETAIL -> dovetailBadgeLabel
                                JointGeometryKind.DADO_GROOVE -> dadoBadgeLabel
                                JointGeometryKind.HARDWARE_BRACKET,
                                JointGeometryKind.BUTTERFLY_KEY,
                                JointGeometryKind.FASTENER_PIN,
                                JointGeometryKind.SCARF,
                                JointGeometryKind.FINGER,
                                JointGeometryKind.MITER,
                                JointGeometryKind.BUTT -> joint.jointType.shortCode
                            }
                            val badgeText = "$typePrefix $dTxt×$wTxt×$tTxt"
                            val measured = choolMeasurer.measure(
                                text = AnnotatedString(badgeText),
                                style = TextStyle(
                                    color = wirePalette.pillText.copy(alpha = pillAlpha),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            val padH = 6.dp.toPx()
                            val padV = 3.dp.toPx()
                            val bw = measured.size.width + padH * 2f
                            val bh = measured.size.height + padV * 2f
                            val badgeX = (cPx.x - bw * 0.5f).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
                            val badgeY = (cPx.y - bh - 18.dp.toPx()).coerceIn(52f, (vpH - bh - 52f).coerceAtLeast(52f))

                            drawLine(
                                color = lineColor.copy(alpha = 0.85f * pillAlpha),
                                start = cPx,
                                end = Offset(badgeX + bw * 0.5f, badgeY + bh),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = leaderDash
                            )
                            drawCircle(
                                color = lineColor.copy(alpha = pillAlpha),
                                radius = 3.5.dp.toPx(),
                                center = cPx
                            )
                            drawRoundRect(
                                color = wirePalette.pillBg.copy(alpha = 0.90f * pillAlpha),
                                topLeft = Offset(badgeX, badgeY),
                                size = androidx.compose.ui.geometry.Size(bw, bh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = lineColor.copy(alpha = 0.72f * pillAlpha),
                                topLeft = Offset(badgeX, badgeY),
                                size = androidx.compose.ui.geometry.Size(bw, bh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(badgeX + padH, badgeY + padV)
                            )
                        }
                    }
                }
            }
        }

        // Interactive Joint Markers overlay (when Settings -> Joinery Settings -> Show joints is ON)
        if (showJointsInViewer && choolBindings.isNotEmpty() && viewportSize.width > 10 && viewportSize.height > 10) {
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()
            val jointTick = projectedTick
            val boxEdges = remember {
                intArrayOf(
                    0, 1, 1, 3, 3, 2, 2, 0,
                    4, 5, 5, 7, 7, 6, 6, 4,
                    0, 4, 1, 5, 2, 6, 3, 7
                )
            }
            val boxFaces = remember {
                arrayOf(
                    intArrayOf(0, 1, 3, 2),
                    intArrayOf(4, 5, 7, 6),
                    intArrayOf(0, 1, 5, 4),
                    intArrayOf(2, 3, 7, 6),
                    intArrayOf(0, 2, 6, 4),
                    intArrayOf(1, 3, 7, 5)
                )
            }

            fun projectJointPt(worldPos: Float3): Offset? {
                return try {
                    val uv = cameraNode.worldToView(worldPos)
                    val sx = uv.x * vpW
                    val sy = (1f - uv.y) * vpH
                    if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
                } catch (_: Throwable) {
                    null
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tickGuard = jointTick
                val haloBg = if (viewportTheme == ViewportTheme.DARK_STUDIO) {
                    Color(0xD91A130D)
                } else {
                    Color(0xE8FFF8F0)
                }
                val outerStrokeW = 2.dp.toPx()
                val boxStrokeW = 1.6.dp.toPx()
                val selBoxStrokeW = 2.2.dp.toPx()

                val ordered = choolBindings.sortedBy { cb ->
                    val j = cb.joint
                    if (j.tenonPartId in effectiveSelectedIds || j.mortisePartId in effectiveSelectedIds) 1 else 0
                }
                val drawnCenters = mutableListOf<Offset>()

                ordered.forEach { cb ->
                    val joint = cb.joint
                    val isSelectedJoint = joint.tenonPartId in effectiveSelectedIds ||
                        joint.mortisePartId in effectiveSelectedIds
                    val markerColor = when {
                        isSelectedJoint -> wirePalette.choolSelected
                        joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                        joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                        joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                            joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> wirePalette.choolDovetail
                        else -> wirePalette.choolDado
                    }

                    // Show translucent joint wireframe box in solid mode too
                    if (!isWireframeMode && cb.sizeX > 0f && cb.sizeY > 0f && cb.sizeZ > 0f) {
                        val hx = cb.sizeX * 0.5f
                        val hy = cb.sizeY * 0.5f
                        val hz = cb.sizeZ * 0.5f
                        val corners = arrayOfNulls<Offset>(8)
                        var idx = 0
                        for (sySign in -1..1 step 2) {
                            for (szSign in -1..1 step 2) {
                                for (sxSign in -1..1 step 2) {
                                    val r = FreeDesignEngine.rotateVecByQuat(
                                        cb.totalQuat,
                                        (sxSign * hx).toDouble(),
                                        (sySign * hy).toDouble(),
                                        (szSign * hz).toDouble()
                                    )
                                    corners[idx++] = projectJointPt(
                                        Float3(
                                            cb.worldX + r.x.toFloat(),
                                            cb.worldY + r.y.toFloat(),
                                            cb.worldZ + r.z.toFloat()
                                        )
                                    )
                                }
                            }
                        }
                        val fPath = androidx.compose.ui.graphics.Path()
                        val fillTint = markerColor.copy(alpha = if (isSelectedJoint) 0.24f else 0.14f)
                        boxFaces.forEach { face ->
                            val p0 = corners[face[0]] ?: return@forEach
                            val p1 = corners[face[1]] ?: return@forEach
                            val p2 = corners[face[2]] ?: return@forEach
                            val p3 = corners[face[3]] ?: return@forEach
                            fPath.reset()
                            fPath.moveTo(p0.x, p0.y)
                            fPath.lineTo(p1.x, p1.y)
                            fPath.lineTo(p2.x, p2.y)
                            fPath.lineTo(p3.x, p3.y)
                            fPath.close()
                            drawPath(path = fPath, color = fillTint)
                        }
                        var ei = 0
                        val edgeColor = markerColor.copy(alpha = if (isSelectedJoint) 0.96f else 0.80f)
                        val sw = if (isSelectedJoint) selBoxStrokeW else boxStrokeW
                        while (ei < boxEdges.size) {
                            val a = corners[boxEdges[ei]]
                            val b = corners[boxEdges[ei + 1]]
                            if (a != null && b != null) {
                                drawLine(color = edgeColor, start = a, end = b, strokeWidth = sw)
                            }
                            ei += 2
                        }
                    }

                    // Draw crisp tappable joint dot/ring handle at center
                    val centerPx = projectJointPt(Float3(cb.worldX, cb.worldY, cb.worldZ))
                    if (centerPx != null &&
                        centerPx.x in 12f..(vpW - 12f) &&
                        centerPx.y in 12f..(vpH - 12f) &&
                        (isSelectedJoint || drawnCenters.none { hypot(it.x - centerPx.x, it.y - centerPx.y) < 10.dp.toPx() })
                    ) {
                        drawnCenters += centerPx
                        val outerR = if (isSelectedJoint) 11.5.dp.toPx() else 9.dp.toPx()
                        val innerR = if (isSelectedJoint) 5.dp.toPx() else 4.dp.toPx()
                        drawCircle(color = haloBg, radius = outerR, center = centerPx)
                        drawCircle(
                            color = markerColor,
                            radius = outerR,
                            center = centerPx,
                            style = Stroke(width = outerStrokeW)
                        )
                        drawCircle(color = markerColor, radius = innerR, center = centerPx)
                    }
                }
            }
        }

        // Interactive 3D ViewCube HUD synced in real-time with cameraManipulator
        if (viewportSize.width > 10 && viewportSize.height > 10) {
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

@Composable
private fun BoxScope.MarqueeSelectionOverlay(
    isMultiSelectMode: Boolean,
    startState: State<Offset?>,
    endState: State<Offset?>,
    bindings: List<PartNodeBinding>,
    liveReadoutBottomOffset: Dp,
    project: (Float3) -> Offset?,
    collectHitIndices: (Offset, Offset) -> List<Int>
) {
    if (!isMultiSelectMode) return
    val mStart = startState.value ?: return
    val mEnd = endState.value ?: return
    val previewHitIndices = remember(mStart, mEnd, bindings) {
        collectHitIndices(mStart, mEnd)
    }
    val left = min(mStart.x, mEnd.x)
    val top = min(mStart.y, mEnd.y)
    val w = (max(mStart.x, mEnd.x) - left).coerceAtLeast(2f)
    val h = (max(mStart.y, mEnd.y) - top).coerceAtLeast(2f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            color = Color(0xFF0EA5E9).copy(alpha = 0.16f),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(w, h)
        )
        drawRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(w, h),
            style = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
            )
        )
        for (i in previewHitIndices.indices) {
            val b = bindings.getOrNull(previewHitIndices[i]) ?: continue
            project(Float3(b.worldX, b.worldY, b.worldZ))?.let { c ->
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = c)
                drawCircle(color = Color(0xFFFF7A00), radius = 5.5.dp.toPx(), center = c)
            }
        }
    }
    Surface(
        color = Color(0xFF0F172A).copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = liveReadoutBottomOffset)
    ) {
        Text(
            text = "Box Select: ${previewHitIndices.size} items",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private class PartNodeBinding(
    val node: Node,
    var highlightNode: Node? = null,
    var isSelected: Boolean = false,
    var decalNodes: List<Node> = emptyList(),
    val part: WoodPart,
    val boxW: Float,
    val boxH: Float,
    val boxD: Float,
    val bodyW: Float = boxW,
    val bodyH: Float = boxH,
    val bodyD: Float = boxD,
    val baseColorHex: Long = 0xFFD2A679L,
    val bodyLocalOffsetM: Float3 = Float3(0f, 0f, 0f),
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var worldZ: Float = 0f,
    var rotYDeg: Float = 0f,
    var totalQuat: FreeDesignEngine.Quat4 = FreeDesignEngine.Quat4(0f, 0f, 0f, 1f)
)

private data class WireframeThemePalette(
    val defaultEdge: Color,
    val partFill: Color,
    val compEdge: Color,
    val selectedEdge: Color,
    val selectedFill: Color,
    val choolSelected: Color,
    val choolMortise: Color,
    val choolHalfLap: Color,
    val choolDovetail: Color,
    val choolDado: Color,
    val choolShoulder: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val pillBg: Color,
    val pillText: Color
)

private class WireframeMaterialSet(
    val selected: MaterialInstance,
    val comp: MaterialInstance,
    val default: MaterialInstance,
    val choolSelected: MaterialInstance,
    val choolMortise: MaterialInstance,
    val choolHalfLap: MaterialInstance,
    val choolDovetail: MaterialInstance,
    val choolDado: MaterialInstance,
    val choolShoulder: MaterialInstance
) {
    fun all(): List<MaterialInstance> = listOf(
        selected, comp, default, choolSelected, choolMortise,
        choolHalfLap, choolDovetail, choolDado, choolShoulder
    )
}

private fun wireframeThemePalette(theme: ViewportTheme): WireframeThemePalette = when (theme) {
    ViewportTheme.WARM_STUDIO -> WireframeThemePalette(
        defaultEdge = Color(0xFF3A2C22),
        partFill = Color(0xFF8C6239).copy(alpha = 0.08f),
        compEdge = Color(0xFF0369A1),
        selectedEdge = Color(0xFFB45309),
        selectedFill = Color(0xFFF59E0B).copy(alpha = 0.14f),
        choolSelected = Color(0xFFC2410C),
        choolMortise = Color(0xFFC2410C),
        choolHalfLap = Color(0xFF047857),
        choolDovetail = Color(0xFF6D28D9),
        choolDado = Color(0xFF0369A1),
        choolShoulder = Color(0xFFB91C1C),
        gridMinor = Color(0xFFD9CEBC),
        gridMajor = Color(0xFFB8A68E),
        pillBg = Color(0xFF2B211A),
        pillText = Color(0xFFFFFBF5)
    )
    ViewportTheme.LIGHT_CAD -> WireframeThemePalette(
        defaultEdge = Color(0xFF1E293B),
        partFill = Color(0xFF2563EB).copy(alpha = 0.05f),
        compEdge = Color(0xFF0284C7),
        selectedEdge = Color(0xFFD97706),
        selectedFill = Color(0xFFF59E0B).copy(alpha = 0.12f),
        choolSelected = Color(0xFFEA580C),
        choolMortise = Color(0xFFEA580C),
        choolHalfLap = Color(0xFF059669),
        choolDovetail = Color(0xFF7C3AED),
        choolDado = Color(0xFF0284C7),
        choolShoulder = Color(0xFFDC2626),
        gridMinor = Color(0xFFDCE5EF),
        gridMajor = Color(0xFFB2C2D4),
        pillBg = Color(0xFF0F172A),
        pillText = Color(0xFFF8FAFC)
    )
    ViewportTheme.DARK_STUDIO -> WireframeThemePalette(
        defaultEdge = Color(0xFFE2E8F0),
        partFill = Color(0xFF94A3B8).copy(alpha = 0.09f),
        compEdge = Color(0xFF38BDF8),
        selectedEdge = Color(0xFFFBBF24),
        selectedFill = Color(0xFFFBBF24).copy(alpha = 0.14f),
        choolSelected = Color(0xFFFB923C),
        choolMortise = Color(0xFFFB923C),
        choolHalfLap = Color(0xFF34D399),
        choolDovetail = Color(0xFFA78BFA),
        choolDado = Color(0xFF38BDF8),
        choolShoulder = Color(0xFFF87171),
        gridMinor = Color(0xFF303846),
        gridMajor = Color(0xFF475569),
        pillBg = Color(0xFF0F172A),
        pillText = Color(0xFFF8FAFC)
    )
}

private class ChoolNodeBinding(
    val node: Node,
    val shoulderNode: Node? = null,
    val outlineNode: Node? = null,
    val joint: FrameChoolJoint,
    val tenonPart: WoodPart,
    val localOffsetM: Float3,
    val sizeX: Float = 0f,
    val sizeY: Float = 0f,
    val sizeZ: Float = 0f,
    val localCutAxis: ChoolCutAxis = ChoolCutAxis.X,
    val localDirectionSign: Float = 1f,
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var worldZ: Float = 0f,
    var totalQuat: FreeDesignEngine.Quat4 = FreeDesignEngine.Quat4(0f, 0f, 0f, 1f)
)

private class MortiseNodeBinding(
    val node: Node,
    val rimNode: Node? = null,
    val joint: FrameChoolJoint,
    val mortisePart: WoodPart,
    val localOffsetM: Float3,
    val alwaysShowInSolid: Boolean = false,
    val sizeX: Float = 0f,
    val sizeY: Float = 0f,
    val sizeZ: Float = 0f,
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var worldZ: Float = 0f,
    var totalQuat: FreeDesignEngine.Quat4 = FreeDesignEngine.Quat4(0f, 0f, 0f, 1f)
)

private fun addDashedSegment3D(
    vertices: MutableList<Geometry.Vertex>,
    indices: MutableList<Int>,
    start: Float3,
    end: Float3,
    dashLenM: Float = 0.007f,
    gapLenM: Float = 0.0045f
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dz = end.z - start.z
    val total = sqrt(dx * dx + dy * dy + dz * dz)
    if (total < 1e-4f) return
    val step = (dashLenM + gapLenM).coerceAtLeast(0.002f)
    val ux = dx / total
    val uy = dy / total
    val uz = dz / total
    var t = 0f
    while (t < total) {
        val tEnd = min(t + dashLenM, total)
        val baseIdx = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(start.x + ux * t, start.y + uy * t, start.z + uz * t)))
        vertices.add(Geometry.Vertex(position = Float3(start.x + ux * tEnd, start.y + uy * tEnd, start.z + uz * tEnd)))
        indices.add(baseIdx)
        indices.add(baseIdx + 1)
        t += step
    }
}

private fun buildDashedChoolBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    val c = arrayOf(
        Float3(-hx, -hy, -hz),
        Float3(hx, -hy, -hz),
        Float3(hx, hy, -hz),
        Float3(-hx, hy, -hz),
        Float3(-hx, -hy, hz),
        Float3(hx, -hy, hz),
        Float3(hx, hy, hz),
        Float3(-hx, hy, hz)
    )
    val pairs = arrayOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    val vertices = ArrayList<Geometry.Vertex>(96)
    val indices = ArrayList<Int>(96)
    pairs.forEach { (i, j) ->
        addDashedSegment3D(vertices, indices, c[i], c[j])
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildDashedShoulderRingGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val pad = 0.0015f
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    val corners: List<Float3> = when (axis) {
        ChoolCutAxis.X -> {
            val sx = if (directionSign > 0f) -hx else hx
            val py = hy + pad
            val pz = hz + pad
            listOf(Float3(sx, -py, -pz), Float3(sx, py, -pz), Float3(sx, py, pz), Float3(sx, -py, pz))
        }
        ChoolCutAxis.Y -> {
            val sy = if (directionSign > 0f) -hy else hy
            val px = hx + pad
            val pz = hz + pad
            listOf(Float3(-px, sy, -pz), Float3(px, sy, -pz), Float3(px, sy, pz), Float3(-px, sy, pz))
        }
        ChoolCutAxis.Z -> {
            val sz = if (directionSign > 0f) -hz else hz
            val px = hx + pad
            val py = hy + pad
            listOf(Float3(-px, -py, sz), Float3(px, -py, sz), Float3(px, py, sz), Float3(-px, py, sz))
        }
    }
    val vertices = ArrayList<Geometry.Vertex>(32)
    val indices = ArrayList<Int>(32)
    for (k in 0..3) {
        addDashedSegment3D(
            vertices, indices,
            corners[k], corners[(k + 1) % 4],
            dashLenM = 0.0045f, gapLenM = 0.0035f
        )
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildWireframeBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.003f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.003f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.003f)
    val vertices = listOf(
        Geometry.Vertex(position = Float3(-hx, -hy, -hz)),
        Geometry.Vertex(position = Float3(hx, -hy, -hz)),
        Geometry.Vertex(position = Float3(hx, hy, -hz)),
        Geometry.Vertex(position = Float3(-hx, hy, -hz)),
        Geometry.Vertex(position = Float3(-hx, -hy, hz)),
        Geometry.Vertex(position = Float3(hx, -hy, hz)),
        Geometry.Vertex(position = Float3(hx, hy, hz)),
        Geometry.Vertex(position = Float3(-hx, hy, hz))
    )
    val indices = listOf(
        0, 1, 1, 2, 2, 3, 3, 0, // Back face
        4, 5, 5, 6, 6, 7, 7, 4, // Front face
        0, 4, 1, 5, 2, 6, 3, 7  // Side edges
    )
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun dovetailCorners(
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float,
    neckScale: Float = 0.62f
): Array<Float3> {
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    // Shoulder plane is at -directionSign * cutHalf, tip is at +directionSign * cutHalf
    val isShoulderFirst = directionSign > 0f
    val sStart = if (isShoulderFirst) neckScale else 1f
    val sEnd = if (isShoulderFirst) 1f else neckScale
    return when (axis) {
        ChoolCutAxis.X -> arrayOf(
            Float3(-hx, -hy * sStart, -hz), Float3(-hx, hy * sStart, -hz),
            Float3(-hx, hy * sStart, hz), Float3(-hx, -hy * sStart, hz),
            Float3(hx, -hy * sEnd, -hz), Float3(hx, hy * sEnd, -hz),
            Float3(hx, hy * sEnd, hz), Float3(hx, -hy * sEnd, hz)
        )
        ChoolCutAxis.Y -> arrayOf(
            Float3(-hx * sStart, -hy, -hz), Float3(hx * sStart, -hy, -hz),
            Float3(hx * sStart, -hy, hz), Float3(-hx * sStart, -hy, hz),
            Float3(-hx * sEnd, hy, -hz), Float3(hx * sEnd, hy, -hz),
            Float3(hx * sEnd, hy, hz), Float3(-hx * sEnd, hy, hz)
        )
        ChoolCutAxis.Z -> arrayOf(
            Float3(-hx * sStart, -hy, -hz), Float3(hx * sStart, -hy, -hz),
            Float3(hx * sStart, hy, -hz), Float3(-hx * sStart, hy, -hz),
            Float3(-hx * sEnd, -hy, hz), Float3(hx * sEnd, -hy, hz),
            Float3(hx * sEnd, hy, hz), Float3(-hx * sEnd, hy, hz)
        )
    }
}

private fun buildDashedDovetailBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val pairs = arrayOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    val vertices = ArrayList<Geometry.Vertex>(96)
    val indices = ArrayList<Int>(96)
    pairs.forEach { (i, j) ->
        addDashedSegment3D(vertices, indices, c[i], c[j])
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildDovetailWireframeGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val vertices = c.map { Geometry.Vertex(position = it) }
    val indices = listOf(
        0, 1, 1, 2, 2, 3, 3, 0,
        4, 5, 5, 6, 6, 7, 7, 4,
        0, 4, 1, 5, 2, 6, 3, 7
    )
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildDovetailWedgeGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val vertices = ArrayList<Geometry.Vertex>(24)
    val indices = ArrayList<Int>(36)
    val uv = Float2(0.5f, 0.5f)
    val bodyCenter = Float3(0f, 0f, 0f)

    fun addOutwardQuad(a: Float3, b: Float3, cPt: Float3, d: Float3) {
        val e1 = b - a
        val e2 = d - a
        val cx = e1.y * e2.z - e1.z * e2.y
        val cy = e1.z * e2.x - e1.x * e2.z
        val cz = e1.x * e2.y - e1.y * e2.x
        val quadCenter = (a + b + cPt + d) * 0.25f
        val toOut = quadCenter - bodyCenter
        val dot = cx * toOut.x + cy * toOut.y + cz * toOut.z
        val flip = dot < 0f
        val len = kotlin.math.sqrt(cx * cx + cy * cy + cz * cz).coerceAtLeast(1e-6f)
        val n = if (flip) Float3(-cx / len, -cy / len, -cz / len) else Float3(cx / len, cy / len, cz / len)
        val base = vertices.size
        vertices.add(Geometry.Vertex(position = a, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = b, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = cPt, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = d, normal = n, uvCoordinate = uv))
        if (flip) {
            indices.add(base); indices.add(base + 3); indices.add(base + 2)
            indices.add(base); indices.add(base + 2); indices.add(base + 1)
        } else {
            indices.add(base); indices.add(base + 1); indices.add(base + 2)
            indices.add(base); indices.add(base + 2); indices.add(base + 3)
        }
    }

    // Caps + 4 side faces of prism
    addOutwardQuad(c[0], c[1], c[2], c[3])
    addOutwardQuad(c[4], c[5], c[6], c[7])
    addOutwardQuad(c[0], c[1], c[5], c[4])
    addOutwardQuad(c[1], c[2], c[6], c[5])
    addOutwardQuad(c[2], c[3], c[7], c[6])
    addOutwardQuad(c[3], c[0], c[4], c[7])

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildThickSelectionOutlineGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.003f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.003f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.003f)
    val minSide = minOf(widthM, heightM, depthM).coerceAtLeast(0.006f)
    val r = (minSide * 0.016f).coerceIn(0.00045f, 0.0011f)
    val pad = 0.0007f
    val ox = hx + pad
    val oy = hy + pad
    val oz = hz + pad

    val vertices = ArrayList<Geometry.Vertex>(12 * 24)
    val indices = ArrayList<Int>(12 * 36)
    val uv = Float2(0.5f, 0.5f)

    fun addBoxBar(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
        fun addFace(c: Float3, right: Float3, up: Float3, n: Float3) {
            val base = vertices.size
            vertices.add(Geometry.Vertex(position = c - right - up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c - right + up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c + right + up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c + right - up, normal = n, uvCoordinate = uv))
            indices.add(base + 3); indices.add(base + 1); indices.add(base + 0)
            indices.add(base + 3); indices.add(base + 2); indices.add(base + 1)
        }
        addFace(Float3(cx, cy, cz + sz), Float3(sx, 0f, 0f), Float3(0f, sy, 0f), Float3(0f, 0f, 1f))
        addFace(Float3(cx, cy, cz - sz), Float3(-sx, 0f, 0f), Float3(0f, sy, 0f), Float3(0f, 0f, -1f))
        addFace(Float3(cx + sx, cy, cz), Float3(0f, 0f, -sz), Float3(0f, sy, 0f), Float3(1f, 0f, 0f))
        addFace(Float3(cx - sx, cy, cz), Float3(0f, 0f, sz), Float3(0f, sy, 0f), Float3(-1f, 0f, 0f))
        addFace(Float3(cx, cy + sy, cz), Float3(sx, 0f, 0f), Float3(0f, 0f, -sz), Float3(0f, 1f, 0f))
        addFace(Float3(cx, cy - sy, cz), Float3(sx, 0f, 0f), Float3(0f, 0f, sz), Float3(0f, -1f, 0f))
    }

    // 4 edges along X
    for (sy in listOf(-oy, oy)) {
        for (sz in listOf(-oz, oz)) {
            addBoxBar(0f, sy, sz, ox + r, r, r)
        }
    }
    // 4 edges along Y
    for (sx in listOf(-ox, ox)) {
        for (sz in listOf(-oz, oz)) {
            addBoxBar(sx, 0f, sz, r, oy + r, r)
        }
    }
    // 4 edges along Z
    for (sx in listOf(-ox, ox)) {
        for (sy in listOf(-oy, oy)) {
            addBoxBar(sx, sy, 0f, r, r, oz + r)
        }
    }

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private data class CarvedMortiseResult(
    val outerGeometry: Geometry,
    val cavityGeometry: Geometry?
)

private fun buildCarvedMortiseGeometries(
    engine: Engine,
    bodyW: Float,
    bodyH: Float,
    bodyD: Float,
    bodyCenterMm: Vector3Mm,
    incomingJoints: List<FrameChoolJoint>
): CarvedMortiseResult {
    data class FaceHole(val u0: Float, val u1: Float, val v0: Float, val v1: Float, val depthM: Float)
    data class Rect2D(val u0: Float, val u1: Float, val v0: Float, val v1: Float)
    data class FaceSpec(
        val uDir: Float3,
        val vDir: Float3,
        val nDir: Float3,
        val halfU: Float,
        val halfV: Float,
        val faceOffset: Float,
        val inwardLimit: Float
    )

    val hx = (bodyW * 0.5f).coerceAtLeast(0.0025f)
    val hy = (bodyH * 0.5f).coerceAtLeast(0.0025f)
    val hz = (bodyD * 0.5f).coerceAtLeast(0.0025f)

    // Face indices: 0=+Z, 1=-Z, 2=+X, 3=-X, 4=+Y, 5=-Y
    val faces = arrayOf(
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 1f, 0f), Float3(0f, 0f, 1f), hx, hy, hz, bodyD),
        FaceSpec(Float3(-1f, 0f, 0f), Float3(0f, 1f, 0f), Float3(0f, 0f, -1f), hx, hy, hz, bodyD),
        FaceSpec(Float3(0f, 0f, -1f), Float3(0f, 1f, 0f), Float3(1f, 0f, 0f), hz, hy, hx, bodyW),
        FaceSpec(Float3(0f, 0f, 1f), Float3(0f, 1f, 0f), Float3(-1f, 0f, 0f), hz, hy, hx, bodyW),
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 0f, -1f), Float3(0f, 1f, 0f), hx, hz, hy, bodyH),
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 0f, 1f), Float3(0f, -1f, 0f), hx, hz, hy, bodyH)
    )

    val holesByFace = Array(6) { mutableListOf<FaceHole>() }
    val clr = 0.0005f // 0.5mm clearance around tenon inside carved mortise pocket

    incomingJoints.forEach { joint ->
        val rcx = ((joint.centerMm.x - bodyCenterMm.x) / 1000.0).toFloat()
        val rcy = ((joint.centerMm.y - bodyCenterMm.y) / 1000.0).toFloat()
        val rcz = ((joint.centerMm.z - bodyCenterMm.z) / 1000.0).toFloat()
        val hsx = ((joint.sizeMm.x / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)
        val hsy = ((joint.sizeMm.y / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)
        val hsz = ((joint.sizeMm.z / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)

        val faceIdx: Int
        val uCenter: Float
        val vCenter: Float
        val hu: Float
        val hv: Float
        when (joint.cutAxis) {
            ChoolCutAxis.Z -> {
                faceIdx = if (joint.directionSign > 0f) 1 else 0
                uCenter = if (faceIdx == 0) rcx else -rcx
                vCenter = rcy
                hu = hsx + clr
                hv = hsy + clr
            }
            ChoolCutAxis.X -> {
                faceIdx = if (joint.directionSign > 0f) 3 else 2
                uCenter = if (faceIdx == 2) -rcz else rcz
                vCenter = rcy
                hu = hsz + clr
                hv = hsy + clr
            }
            ChoolCutAxis.Y -> {
                faceIdx = if (joint.directionSign > 0f) 5 else 4
                uCenter = rcx
                vCenter = if (faceIdx == 4) -rcz else rcz
                hu = hsx + clr
                hv = hsz + clr
            }
        }
        val spec = faces[faceIdx]
        val borderMargin = 0.0004f
        val maxU = (spec.halfU - borderMargin).coerceAtLeast(0.001f)
        val maxV = (spec.halfV - borderMargin).coerceAtLeast(0.001f)
        val u0 = (uCenter - hu).coerceIn(-maxU, maxU)
        val u1 = (uCenter + hu).coerceIn(-maxU, maxU)
        val v0 = (vCenter - hv).coerceIn(-maxV, maxV)
        val v1 = (vCenter + hv).coerceIn(-maxV, maxV)
        val maxDepth = (spec.inwardLimit - 0.002f).coerceAtLeast(0.004f)
        val depthM = ((joint.tenonDepthMm / 1000.0).toFloat() + 0.001f).coerceIn(0.004f, maxDepth)
        if (u1 - u0 > 0.002f && v1 - v0 > 0.002f) {
            holesByFace[faceIdx].add(FaceHole(u0, u1, v0, v1, depthM))
        }
    }

    val outerVerts = ArrayList<Geometry.Vertex>(96)
    val outerIdx = ArrayList<Int>(144)
    val cavityVerts = ArrayList<Geometry.Vertex>(96)
    val cavityIdx = ArrayList<Int>(144)

    fun emitQuad(
        verts: MutableList<Geometry.Vertex>,
        idxs: MutableList<Int>,
        center: Float3,
        right: Float3,
        up: Float3,
        normal: Float3,
        uv00: Float2,
        uv01: Float2,
        uv11: Float2,
        uv10: Float2
    ) {
        val base = verts.size
        verts.add(Geometry.Vertex(position = center - right - up, normal = normal, uvCoordinate = uv00))
        verts.add(Geometry.Vertex(position = center - right + up, normal = normal, uvCoordinate = uv01))
        verts.add(Geometry.Vertex(position = center + right + up, normal = normal, uvCoordinate = uv11))
        verts.add(Geometry.Vertex(position = center + right - up, normal = normal, uvCoordinate = uv10))
        idxs.add(base + 3); idxs.add(base + 1); idxs.add(base + 0)
        idxs.add(base + 3); idxs.add(base + 2); idxs.add(base + 1)
    }

    for (f in 0 until 6) {
        val spec = faces[f]
        val holes = holesByFace[f]
        var rects = listOf(Rect2D(-spec.halfU, spec.halfU, -spec.halfV, spec.halfV))
        val eps = 0.0002f
        holes.forEach { hole ->
            val next = ArrayList<Rect2D>(rects.size + 4)
            rects.forEach { r ->
                if (hole.u1 <= r.u0 + eps || hole.u0 >= r.u1 - eps || hole.v1 <= r.v0 + eps || hole.v0 >= r.v1 - eps) {
                    next.add(r)
                } else {
                    val cu0 = max(r.u0, hole.u0)
                    val cu1 = min(r.u1, hole.u1)
                    val cv0 = max(r.v0, hole.v0)
                    val cv1 = min(r.v1, hole.v1)
                    if (cu0 - r.u0 > 0.0003f) next.add(Rect2D(r.u0, cu0, r.v0, r.v1))
                    if (r.u1 - cu1 > 0.0003f) next.add(Rect2D(cu1, r.u1, r.v0, r.v1))
                    if (cu1 - cu0 > 0.0003f && cv0 - r.v0 > 0.0003f) next.add(Rect2D(cu0, cu1, r.v0, cv0))
                    if (cu1 - cu0 > 0.0003f && r.v1 - cv1 > 0.0003f) next.add(Rect2D(cu0, cu1, cv1, r.v1))
                }
            }
            rects = next
        }

        val invW = 1f / (2f * spec.halfU).coerceAtLeast(1e-4f)
        val invH = 1f / (2f * spec.halfV).coerceAtLeast(1e-4f)
        rects.forEach { r ->
            val uMid = (r.u0 + r.u1) * 0.5f
            val vMid = (r.v0 + r.v1) * 0.5f
            val hu = (r.u1 - r.u0) * 0.5f
            val hv = (r.v1 - r.v0) * 0.5f
            val center = spec.uDir * uMid + spec.vDir * vMid + spec.nDir * spec.faceOffset
            val tx0 = ((r.u0 + spec.halfU) * invW).coerceIn(0f, 1f)
            val tx1 = ((r.u1 + spec.halfU) * invW).coerceIn(0f, 1f)
            val ty0 = ((r.v0 + spec.halfV) * invH).coerceIn(0f, 1f)
            val ty1 = ((r.v1 + spec.halfV) * invH).coerceIn(0f, 1f)
            emitQuad(
                outerVerts, outerIdx,
                center = center,
                right = spec.uDir * hu,
                up = spec.vDir * hv,
                normal = spec.nDir,
                uv00 = Float2(tx0, ty0),
                uv01 = Float2(tx0, ty1),
                uv11 = Float2(tx1, ty1),
                uv10 = Float2(tx1, ty0)
            )
        }

        val flatUv = Float2(0.5f, 0.5f)
        holes.forEach { hole ->
            val uMid = (hole.u0 + hole.u1) * 0.5f
            val vMid = (hole.v0 + hole.v1) * 0.5f
            val hu = (hole.u1 - hole.u0) * 0.5f
            val hv = (hole.v1 - hole.v0) * 0.5f
            val halfD = hole.depthM * 0.5f
            val midDepth = spec.faceOffset - halfD

            // Pocket floor (facing +nDir out of hole)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * vMid + spec.nDir * (spec.faceOffset - hole.depthM),
                right = spec.uDir * hu,
                up = spec.vDir * hv,
                normal = spec.nDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Left wall (u = u0, normal = +uDir; vDir x nDir == +uDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * hole.u0 + spec.vDir * vMid + spec.nDir * midDepth,
                right = spec.vDir * hv,
                up = spec.nDir * halfD,
                normal = spec.uDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Right wall (u = u1, normal = -uDir; nDir x vDir == -uDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * hole.u1 + spec.vDir * vMid + spec.nDir * midDepth,
                right = spec.nDir * halfD,
                up = spec.vDir * hv,
                normal = -spec.uDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Bottom wall (v = v0, normal = +vDir; nDir x uDir == +vDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * hole.v0 + spec.nDir * midDepth,
                right = spec.nDir * halfD,
                up = spec.uDir * hu,
                normal = spec.vDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Top wall (v = v1, normal = -vDir; uDir x nDir == -vDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * hole.v1 + spec.nDir * midDepth,
                right = spec.uDir * hu,
                up = spec.nDir * halfD,
                normal = -spec.vDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
        }
    }

    val outerGeometry = Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(outerVerts)
        .indices(outerIdx)
        .build(engine)
    val cavityGeometry = if (cavityVerts.isNotEmpty()) {
        Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
            .vertices(cavityVerts)
            .indices(cavityIdx)
            .build(engine)
    } else null

    return CarvedMortiseResult(outerGeometry = outerGeometry, cavityGeometry = cavityGeometry)
}

private fun buildFloorGridGeometry(
    engine: Engine,
    halfCells: Int,
    stepM: Float,
    yM: Float,
    majorOnly: Boolean,
    majorEvery: Int
): Geometry? {
    val halfExtent = halfCells * stepM
    val vertices = ArrayList<Geometry.Vertex>((halfCells * 2 + 1) * 4)
    val indices = ArrayList<Int>((halfCells * 2 + 1) * 4)

    for (i in -halfCells..halfCells) {
        if (i == 0) continue // center lines drawn as X/Z axes or major line if needed
        val isMajor = (i % majorEvery == 0)
        if (majorOnly && !isMajor) continue
        if (!majorOnly && isMajor) continue
        val c = i * stepM
        // Line parallel to Z at x = c
        val base1 = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(c, yM, -halfExtent)))
        vertices.add(Geometry.Vertex(position = Float3(c, yM, halfExtent)))
        indices.add(base1)
        indices.add(base1 + 1)
        // Line parallel to X at z = c
        val base2 = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(-halfExtent, yM, c)))
        vertices.add(Geometry.Vertex(position = Float3(halfExtent, yM, c)))
        indices.add(base2)
        indices.add(base2 + 1)
    }

    if (vertices.isEmpty()) return null
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun buildAxisLineGeometry(
    engine: Engine,
    start: Float3,
    end: Float3
): Geometry {
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(
            listOf(
                Geometry.Vertex(position = start),
                Geometry.Vertex(position = end)
            )
        )
        .indices(listOf(0, 1))
        .build(engine)
}

private fun populateBvhItemFromBinding(
    bvh: SpatialBvh,
    idx: Int,
    b: PartNodeBinding
) {
    val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
    val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
    val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
    bvh.setItemObb(
        itemIdx = idx,
        worldX = b.worldX,
        worldY = b.worldY,
        worldZ = b.worldZ,
        axX = ax.x.toFloat(), axY = ax.y.toFloat(), axZ = ax.z.toFloat(),
        ayX = ay.x.toFloat(), ayY = ay.y.toFloat(), ayZ = ay.z.toFloat(),
        azX = az.x.toFloat(), azY = az.y.toFloat(), azZ = az.z.toFloat()
    )
}

private fun ensureFreshBvh(
    bvh: SpatialBvh?,
    bindings: List<PartNodeBinding>
): SpatialBvh? {
    if (bvh == null || bvh.itemCount != bindings.size) return null
    if (bvh.isDirty) {
        for (i in bindings.indices) {
            populateBvhItemFromBinding(bvh, i, bindings[i])
        }
        bvh.refit()
    }
    return bvh
}

private fun extractColumnMajorVpMatrix(
    cameraNode: CameraNode,
    outVp: FloatArray
): Boolean {
    return try {
        val vp = cameraNode.cullingProjectionTransform * cameraNode.viewTransform
        val c0 = vp.x
        val c1 = vp.y
        val c2 = vp.z
        val c3 = vp.w
        outVp[0] = c0.x; outVp[1] = c0.y; outVp[2] = c0.z; outVp[3] = c0.w
        outVp[4] = c1.x; outVp[5] = c1.y; outVp[6] = c1.z; outVp[7] = c1.w
        outVp[8] = c2.x; outVp[9] = c2.y; outVp[10] = c2.z; outVp[11] = c2.w
        outVp[12] = c3.x; outVp[13] = c3.y; outVp[14] = c3.z; outVp[15] = c3.w
        outVp[0].isFinite() && outVp[5].isFinite() && outVp[10].isFinite() && outVp[15].isFinite()
    } catch (_: Throwable) {
        false
    }
}

private fun obbOverlapsScreenRectVp(
    vp: FloatArray,
    vpW: Float,
    vpH: Float,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    b: PartNodeBinding
): Boolean {
    val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
    val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
    val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
    val axx = ax.x.toFloat(); val axy = ax.y.toFloat(); val axz = ax.z.toFloat()
    val ayx = ay.x.toFloat(); val ayy = ay.y.toFloat(); val ayz = ay.z.toFloat()
    val azx = az.x.toFloat(); val azy = az.y.toFloat(); val azz = az.z.toFloat()

    var pMinX = Float.POSITIVE_INFINITY
    var pMaxX = Float.NEGATIVE_INFINITY
    var pMinY = Float.POSITIVE_INFINITY
    var pMaxY = Float.NEGATIVE_INFINITY
    var anyProj = false

    val m0 = vp[0]; val m4 = vp[4]; val m8 = vp[8]; val m12 = vp[12]
    val m1 = vp[1]; val m5 = vp[5]; val m9 = vp[9]; val m13 = vp[13]
    val m3 = vp[3]; val m7 = vp[7]; val m11 = vp[11]; val m15 = vp[15]

    for (i in 0 until 8) {
        val sx = if ((i and 1) == 0) -1f else 1f
        val sy = if ((i and 2) == 0) -1f else 1f
        val sz = if ((i and 4) == 0) -1f else 1f
        val wx = b.worldX + sx * axx + sy * ayx + sz * azx
        val wy = b.worldY + sx * axy + sy * ayy + sz * azy
        val wz = b.worldZ + sx * axz + sy * ayz + sz * azz
        val cw = m3 * wx + m7 * wy + m11 * wz + m15
        if (cw > 1e-4f) {
            val invW = 1f / cw
            val cx = (m0 * wx + m4 * wy + m8 * wz + m12) * invW
            val cy = (m1 * wx + m5 * wy + m9 * wz + m13) * invW
            val px = (cx * 0.5f + 0.5f) * vpW
            val py = (0.5f - cy * 0.5f) * vpH
            if (px.isFinite() && py.isFinite()) {
                anyProj = true
                if (px < pMinX) pMinX = px
                if (px > pMaxX) pMaxX = px
                if (py < pMinY) pMinY = py
                if (py > pMaxY) pMaxY = py
            }
        }
    }
    if (!anyProj) {
        val cw = m3 * b.worldX + m7 * b.worldY + m11 * b.worldZ + m15
        if (cw > 1e-4f) {
            val invW = 1f / cw
            val cx = (m0 * b.worldX + m4 * b.worldY + m8 * b.worldZ + m12) * invW
            val cy = (m1 * b.worldX + m5 * b.worldY + m9 * b.worldZ + m13) * invW
            val px = (cx * 0.5f + 0.5f) * vpW
            val py = (0.5f - cy * 0.5f) * vpH
            if (px.isFinite() && py.isFinite()) {
                anyProj = true
                pMinX = px; pMaxX = px; pMinY = py; pMaxY = py
            }
        }
    }
    return anyProj && pMaxX >= left && pMinX <= right && pMaxY >= top && pMinY <= bottom
}

private fun obbOverlapsScreenRectFallback(
    b: PartNodeBinding,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    projectWorldToPx: (Float3) -> Offset?
): Boolean {
    val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
    val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
    val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
    val axx = ax.x.toFloat(); val axy = ax.y.toFloat(); val axz = ax.z.toFloat()
    val ayx = ay.x.toFloat(); val ayy = ay.y.toFloat(); val ayz = ay.z.toFloat()
    val azx = az.x.toFloat(); val azy = az.y.toFloat(); val azz = az.z.toFloat()
    var pMinX = Float.POSITIVE_INFINITY
    var pMaxX = Float.NEGATIVE_INFINITY
    var pMinY = Float.POSITIVE_INFINITY
    var pMaxY = Float.NEGATIVE_INFINITY
    var anyProj = false
    for (i in 0 until 8) {
        val sx = if ((i and 1) == 0) -1f else 1f
        val sy = if ((i and 2) == 0) -1f else 1f
        val sz = if ((i and 4) == 0) -1f else 1f
        val wx = b.worldX + sx * axx + sy * ayx + sz * azx
        val wy = b.worldY + sx * axy + sy * ayy + sz * azy
        val wz = b.worldZ + sx * axz + sy * ayz + sz * azz
        val pt = projectWorldToPx(Float3(wx, wy, wz))
        if (pt != null) {
            anyProj = true
            if (pt.x < pMinX) pMinX = pt.x
            if (pt.x > pMaxX) pMaxX = pt.x
            if (pt.y < pMinY) pMinY = pt.y
            if (pt.y > pMaxY) pMaxY = pt.y
        }
    }
    if (!anyProj) {
        projectWorldToPx(Float3(b.worldX, b.worldY, b.worldZ))?.let { cPt ->
            anyProj = true
            pMinX = cPt.x; pMaxX = cPt.x; pMinY = cPt.y; pMaxY = cPt.y
        }
    }
    return anyProj && pMaxX >= left && pMinX <= right && pMaxY >= top && pMinY <= bottom
}

private data class PartRayHit(
    val partId: String,
    val worldHitM: Float3
)

private fun bindingToBoundsMm(b: PartNodeBinding): PartBoundsMm {
    val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
    val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
    val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
    val hx = (abs(ax.x) + abs(ay.x) + abs(az.x)) * 1000.0
    val hy = (abs(ax.y) + abs(ay.y) + abs(az.y)) * 1000.0
    val hz = (abs(ax.z) + abs(ay.z) + abs(az.z)) * 1000.0
    val cx = b.worldX * 1000.0
    val cy = b.worldY * 1000.0
    val cz = b.worldZ * 1000.0
    return PartBoundsMm(
        id = b.part.id,
        name = b.part.name,
        minX = cx - hx,
        maxX = cx + hx,
        minY = cy - hy,
        maxY = cy + hy,
        minZ = cz - hz,
        maxZ = cz + hz
    )
}

private fun pickPartByRay(
    cameraManipulator: WoodCraftCameraManipulator,
    fovDeg: Double,
    vpW: Float,
    vpH: Float,
    screenX: Float,
    screenY: Float,
    bindings: List<PartNodeBinding>,
    bvh: SpatialBvh? = null,
    isOrtho: Boolean = false
): String? = pickPartHitByRay(
    cameraManipulator = cameraManipulator,
    fovDeg = fovDeg,
    vpW = vpW,
    vpH = vpH,
    screenX = screenX,
    screenY = screenY,
    bindings = bindings,
    bvh = bvh,
    isOrtho = isOrtho
)?.partId

private fun pickPartHitByRay(
    cameraManipulator: WoodCraftCameraManipulator,
    fovDeg: Double,
    vpW: Float,
    vpH: Float,
    screenX: Float,
    screenY: Float,
    bindings: List<PartNodeBinding>,
    bvh: SpatialBvh? = null,
    isOrtho: Boolean = false
): PartRayHit? {
    if (bindings.isEmpty() || vpW <= 10f || vpH <= 10f) return null
    val eye = cameraManipulator.eyeWorldPos()
    val b = cameraManipulator.basis()
    val forward = Float3(-b.forwardToEye.x, -b.forwardToEye.y, -b.forwardToEye.z)
    val right = Float3(b.right.x, b.right.y, b.right.z)
    val camUp = Float3(b.up.x, b.up.y, b.up.z)

    val ndcX = (screenX / vpW) * 2f - 1f
    val ndcY = 1f - (screenY / vpH) * 2f
    val origin: Float3
    val dir: Float3
    if (isOrtho) {
        val halfH = if (cameraManipulator.orthoHalfHeightM > 0f) {
            cameraManipulator.orthoHalfHeightM
        } else {
            (cameraManipulator.distance * tan(Math.toRadians(fovDeg.coerceIn(2.0, 60.0) * 0.5)).toFloat()).coerceAtLeast(0.08f)
        }
        val halfW = halfH * (vpW / vpH)
        origin = eye + right * (ndcX * halfW) + camUp * (ndcY * halfH)
        dir = normalize(forward)
    } else {
        val halfH = tan(Math.toRadians(fovDeg * 0.5)).toFloat()
        val halfW = halfH * (vpW / vpH)
        origin = eye
        dir = normalize(forward + right * (ndcX * halfW) + camUp * (ndcY * halfH))
    }

    val ox = origin.x
    val oy = origin.y
    val oz = origin.z
    val dx = dir.x
    val dy = dir.y
    val dz = dir.z

    fun testPartObb(binding: PartNodeBinding): Float? {
        val rx0 = (ox - binding.worldX).toDouble()
        val ry0 = (oy - binding.worldY).toDouble()
        val rz0 = (oz - binding.worldZ).toDouble()
        val lo = FreeDesignEngine.invRotateVecByQuat(binding.totalQuat, rx0, ry0, rz0)
        val ld = FreeDesignEngine.invRotateVecByQuat(binding.totalQuat, dx.toDouble(), dy.toDouble(), dz.toDouble())
        return intersectRayBox(
            ox = lo.x.toFloat(), oy = lo.y.toFloat(), oz = lo.z.toFloat(),
            dx = ld.x.toFloat(), dy = ld.y.toFloat(), dz = ld.z.toFloat(),
            hx = binding.boxW * 0.5f, hy = binding.boxH * 0.5f, hz = binding.boxD * 0.5f
        )
    }

    val freshBvh = ensureFreshBvh(bvh, bindings)
    if (freshBvh != null) {
        var bestT = Float.MAX_VALUE
        var bestIdx: Int? = null
        freshBvh.queryRayFirstHit(ox, oy, oz, dx, dy, dz) { idx ->
            val t = testPartObb(bindings[idx])
            if (t != null && t < bestT) {
                bestT = t
                bestIdx = idx
            }
            t
        }
        return bestIdx?.let { idx ->
            PartRayHit(
                partId = bindings[idx].part.id,
                worldHitM = Float3(ox + dx * bestT, oy + dy * bestT, oz + dz * bestT)
            )
        }
    }

    var bestPartId: String? = null
    var bestDist = Float.MAX_VALUE
    for (binding in bindings) {
        val t = testPartObb(binding)
        if (t != null && t < bestDist) {
            bestDist = t
            bestPartId = binding.part.id
        }
    }
    return bestPartId?.let { id ->
        PartRayHit(
            partId = id,
            worldHitM = Float3(ox + dx * bestDist, oy + dy * bestDist, oz + dz * bestDist)
        )
    }
}

private fun intersectRayBox(
    ox: Float, oy: Float, oz: Float,
    dx: Float, dy: Float, dz: Float,
    hx: Float, hy: Float, hz: Float
): Float? {
    var tMin = 0.0f
    var tMax = Float.MAX_VALUE

    fun slab(origin: Float, dir: Float, half: Float): Boolean {
        if (abs(dir) < 1e-6f) {
            return origin >= -half && origin <= half
        }
        var t1 = (-half - origin) / dir
        var t2 = (half - origin) / dir
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
        }
        tMin = max(tMin, t1)
        tMax = min(tMax, t2)
        return tMin <= tMax
    }

    if (!slab(ox, dx, hx) || !slab(oy, dy, hy) || !slab(oz, dz, hz)) return null
    return tMin
}

private fun applyPartTransform(
    binding: PartNodeBinding,
    centerY: Float,
    openProgress: Float,
    explodedFactor: Float,
    leafBounds: Map<String, Pair<Float, Float>>
) {
    val part = binding.part
    val boxW = binding.boxW
    val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
    val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0

    var px = (part.positionMm.x / 1000.0).toFloat()
    var py = (part.positionMm.y / 1000.0).toFloat()
    var pz = (part.positionMm.z / 1000.0).toFloat()
    var rotY = 0f

    if (explodedFactor > 0.01f) {
        val dx = px
        val dy = py - centerY
        val dz = pz
        val push = explodedFactor * 0.35f
        px += dx * push * 1.2f
        py += dy * push * 0.9f
        pz += dz * push * 1.4f
    }

    if (openProgress > 0.005f) {
        val isLeafMember = (part.groupId.startsWith("leaf_") || part.groupId.startsWith("pane_")) &&
            (part.role == PartRole.DOOR_STILE || part.role == PartRole.DOOR_RAIL || part.role == PartRole.DOOR_PANEL || part.role == PartRole.WINDOW_SHUTTER)
        when {
            part.role == PartRole.DOOR -> {
                if (part.isSlidingDoor) {
                    val dir = if (part.openHingeLeft) 1f else -1f
                    px += dir * boxW * 0.72f * openProgress
                } else {
                    val angleDeg = (if (part.openHingeLeft) -85f else 85f) * openProgress
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val halfW = boxW / 2f
                    val hingeX = if (part.openHingeLeft) px - halfW else px + halfW
                    val offsetSign = if (part.openHingeLeft) 1f else -1f
                    px = hingeX + (offsetSign * halfW * cos(rad)).toFloat()
                    pz += (halfW * abs(sin(rad))).toFloat()
                    rotY = angleDeg
                }
            }
            isLeafMember -> {
                val bounds = leafBounds[part.groupId]
                if (bounds != null) {
                    val hingeX = if (part.openHingeLeft) bounds.first else bounds.second
                    val angleDeg = (if (part.openHingeLeft) -85f else 85f) * openProgress
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val dx = px - hingeX
                    px = hingeX + (dx * cos(rad)).toFloat()
                    pz += (abs(dx) * abs(sin(rad))).toFloat()
                    rotY = angleDeg
                }
            }
            part.role == PartRole.DRAWER_FRONT || part.role == PartRole.DRAWER_SIDE || part.role == PartRole.DRAWER_BOTTOM -> {
                if (ry90 && rz90) {
                    px += (if (px < 0f) -1f else 1f) * 0.25f * openProgress
                } else {
                    pz += 0.28f * openProgress
                }
            }
            else -> Unit
        }
    }

    binding.worldX = px
    binding.worldY = py
    binding.worldZ = pz
    binding.rotYDeg = rotY
    val baseTilt = FreeDesignEngine.eulerDegToQuat(
        part.tiltRotationDeg.rx,
        part.tiltRotationDeg.ry,
        part.tiltRotationDeg.rz
    )
    binding.totalQuat = if (abs(rotY) > 0.01f) {
        FreeDesignEngine.mulQuat(FreeDesignEngine.eulerDegToQuat(0.0, rotY.toDouble(), 0.0), baseTilt)
    } else {
        baseTilt
    }
    syncPartNodePositions(binding)
}

private fun transformLocalToWorld(
    binding: PartNodeBinding,
    localOffsetM: Float3
): Position {
    val rotated = FreeDesignEngine.rotateVecByQuat(
        binding.totalQuat,
        localOffsetM.x.toDouble(),
        localOffsetM.y.toDouble(),
        localOffsetM.z.toDouble()
    )
    return Position(
        binding.worldX + rotated.x.toFloat(),
        binding.worldY + rotated.y.toFloat(),
        binding.worldZ + rotated.z.toFloat()
    )
}

private fun syncPartNodePositions(
    binding: PartNodeBinding,
    scale: Float3 = Scale(1f, 1f, 1f)
) {
    val scaledOffset = Float3(
        binding.bodyLocalOffsetM.x * scale.x,
        binding.bodyLocalOffsetM.y * scale.y,
        binding.bodyLocalOffsetM.z * scale.z
    )
    val bodyPos = transformLocalToWorld(binding, scaledOffset)
    val q = Quaternion(
        binding.totalQuat.x,
        binding.totalQuat.y,
        binding.totalQuat.z,
        binding.totalQuat.w
    )
    val mat = Transform(position = bodyPos, quaternion = q, scale = scale)
    binding.node.transform = mat
    binding.highlightNode?.transform = if (binding.isSelected) {
        mat
    } else {
        Transform(position = Position(0f, -100f, 0f), quaternion = q, scale = Scale(0.0001f))
    }
    binding.decalNodes.forEach { dn ->
        dn.transform = mat
    }
}

private fun applyChoolTransform(
    binding: ChoolNodeBinding,
    parentBinding: PartNodeBinding?,
    parentScale: Float3 = Scale(1f, 1f, 1f)
) {
    if (parentBinding != null) {
        val scaledOffset = Float3(
            binding.localOffsetM.x * parentScale.x,
            binding.localOffsetM.y * parentScale.y,
            binding.localOffsetM.z * parentScale.z
        )
        val pos = transformLocalToWorld(parentBinding, scaledOffset)
        binding.worldX = pos.x
        binding.worldY = pos.y
        binding.worldZ = pos.z
        binding.totalQuat = parentBinding.totalQuat
        val q = Quaternion(
            parentBinding.totalQuat.x,
            parentBinding.totalQuat.y,
            parentBinding.totalQuat.z,
            parentBinding.totalQuat.w
        )
        val mat = Transform(position = pos, quaternion = q, scale = parentScale)
        binding.node.transform = mat
        binding.shoulderNode?.transform = mat
        binding.outlineNode?.transform = mat
    } else {
        val wx = (binding.joint.centerMm.x / 1000.0).toFloat()
        val wy = (binding.joint.centerMm.y / 1000.0).toFloat()
        val wz = (binding.joint.centerMm.z / 1000.0).toFloat()
        binding.worldX = wx
        binding.worldY = wy
        binding.worldZ = wz
        binding.totalQuat = FreeDesignEngine.Quat4(0f, 0f, 0f, 1f)
        val pos = Position(wx, wy, wz)
        binding.node.position = pos
        binding.shoulderNode?.let { it.position = pos }
        binding.outlineNode?.let { it.position = pos }
    }
}

private fun applyMortiseTransform(
    binding: MortiseNodeBinding,
    parentBinding: PartNodeBinding?,
    showPocket: Boolean,
    parentScale: Float3 = Scale(1f, 1f, 1f)
) {
    val s = if (showPocket) parentScale else Scale(0.0001f)
    if (parentBinding != null) {
        val scaledOffset = Float3(
            binding.localOffsetM.x * parentScale.x,
            binding.localOffsetM.y * parentScale.y,
            binding.localOffsetM.z * parentScale.z
        )
        val pos = transformLocalToWorld(parentBinding, scaledOffset)
        binding.worldX = pos.x
        binding.worldY = pos.y
        binding.worldZ = pos.z
        binding.totalQuat = parentBinding.totalQuat
        val q = Quaternion(
            parentBinding.totalQuat.x,
            parentBinding.totalQuat.y,
            parentBinding.totalQuat.z,
            parentBinding.totalQuat.w
        )
        val mat = Transform(position = pos, quaternion = q, scale = s)
        binding.node.transform = mat
        binding.rimNode?.transform = mat
    } else {
        binding.node.scale = Scale(0.0001f)
        binding.rimNode?.scale = Scale(0.0001f)
    }
}

private fun applyHardwareTransform(
    binding: HardwareNodeBinding,
    parentBinding: PartNodeBinding?,
    parentScale: Float3 = Scale(1f, 1f, 1f)
) {
    if (parentBinding != null) {
        val scaledOffset = Float3(
            binding.localOffsetM.x * parentScale.x,
            binding.localOffsetM.y * parentScale.y,
            binding.localOffsetM.z * parentScale.z
        )
        val pos = transformLocalToWorld(parentBinding, scaledOffset)
        val q = Quaternion(
            parentBinding.totalQuat.x,
            parentBinding.totalQuat.y,
            parentBinding.totalQuat.z,
            parentBinding.totalQuat.w
        )
        binding.node.transform = Transform(position = pos, quaternion = q, scale = Scale(1f, 1f, 1f))
    } else {
        binding.node.scale = Scale(0.0001f)
    }
}

private fun resolveBoxDimensionsM(part: WoodPart): Triple<Float, Float, Float> =
    FurnitureModelBuilder.resolveBoxDimensionsM(part)

private fun findSurfaceView(view: View): SurfaceView? {
    var best: SurfaceView? = null
    var bestArea = 0L
    fun walk(v: View) {
        if (v is SurfaceView) {
            val valid = v.isAttachedToWindow && v.isShown && v.width > 16 && v.height > 16 &&
                v.holder.surface?.isValid == true
            val area = v.width.toLong() * v.height.toLong()
            if (valid && area > bestArea) {
                best = v
                bestArea = area
            }
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                walk(v.getChildAt(i))
            }
        }
    }
    walk(view)
    return best
}

private fun findHostWindow(context: Context): Window? {
    var ctx: Context? = context
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx.window
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Checks a 5×5 sample grid to catch real-device GPU drivers that report PixelCopy.SUCCESS
 * while returning an empty transparent or solid-black uninitialized buffer.
 */
private fun hasVisibleContent(bmp: Bitmap): Boolean {
    val w = bmp.width
    val h = bmp.height
    if (w < 4 || h < 4) return false
    var opaqueSamples = 0
    var nonBlackSamples = 0
    for (gy in 0 until 5) {
        val y = ((gy + 0.5f) * h / 5f).toInt().coerceIn(0, h - 1)
        for (gx in 0 until 5) {
            val x = ((gx + 0.5f) * w / 5f).toInt().coerceIn(0, w - 1)
            val c = bmp.getPixel(x, y)
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            if (a > 24) opaqueSamples++
            if (r > 4 || g > 4 || b > 4) nonBlackSamples++
        }
    }
    return opaqueSamples >= 12 && nonBlackSamples >= 4
}

private fun renderFallbackIsometricBitmap(
    design: DesignModel,
    rates: Map<String, MaterialRateInfo>
): Bitmap {
    val w = 720
    val h = 480
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#FBF6EE"))

    val maxDim = maxOf(
        design.spec.overallWidthMm,
        design.spec.overallHeightMm,
        design.spec.overallDepthMm
    ).coerceAtLeast(300.0)
    val scale = (260.0 / maxDim).toFloat()
    val originX = w * 0.5f
    val originY = h * 0.82f

    fun project(xMm: Double, yMm: Double, zMm: Double): Pair<Float, Float> {
        val sx = originX + ((xMm - zMm * 0.55) * scale).toFloat()
        val sy = originY - ((yMm + zMm * 0.35) * scale).toFloat()
        return sx to sy
    }

    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#2E1F14")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    design.parts.sortedBy { it.positionMm.z }.forEach { part ->
        val hex = part.customColorHex
            ?: rates[part.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hex.toInt() or 0xFF000000.toInt()
            style = Paint.Style.FILL
        }
        val (bwM, bhM, bdM) = resolveBoxDimensionsM(part)
        val bw = bwM * 1000.0
        val bh = bhM * 1000.0
        val bd = bdM * 1000.0
        val x0 = part.positionMm.x - bw / 2.0
        val x1 = part.positionMm.x + bw / 2.0
        val y0 = part.positionMm.y - bh / 2.0
        val y1 = part.positionMm.y + bh / 2.0
        val zFront = part.positionMm.z + bd / 2.0

        val p1 = project(x0, y0, zFront)
        val p2 = project(x1, y0, zFront)
        val p3 = project(x1, y1, zFront)
        val p4 = project(x0, y1, zFront)

        val path = Path().apply {
            moveTo(p1.first, p1.second)
            lineTo(p2.first, p2.second)
            lineTo(p3.first, p3.second)
            lineTo(p4.first, p4.second)
            close()
        }
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)
    }
    return bmp
}
