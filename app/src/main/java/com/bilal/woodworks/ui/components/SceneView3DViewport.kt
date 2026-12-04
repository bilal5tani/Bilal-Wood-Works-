package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Skybox
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Mat4
import dev.romainguy.kotlin.math.cross
import dev.romainguy.kotlin.math.lookAt
import dev.romainguy.kotlin.math.normalize
import io.github.sceneview.Scene
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.gesture.CameraGestureDetector
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.GeometryNode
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ResizeEdgeFace(val label: String, val axis: Float3, val color: Color) {
    LEFT("Left -X", Float3(-1f, 0f, 0f), Color(0xFFEF4444)),
    RIGHT("Right +X", Float3(1f, 0f, 0f), Color(0xFFEF4444)),
    BOTTOM("Bottom -Y", Float3(0f, -1f, 0f), Color(0xFF16A34A)),
    TOP("Top +Y", Float3(0f, 1f, 0f), Color(0xFF16A34A)),
    BACK("Back -Z", Float3(0f, 0f, -1f), Color(0xFF2563EB)),
    FRONT("Front +Z", Float3(0f, 0f, 1f), Color(0xFF2563EB))
}

private enum class MoveAxisHandle(val label: String, val axis: Float3?, val color: Color) {
    X("Move X", Float3(1f, 0f, 0f), Color(0xFFEF4444)),
    Y("Move Y", Float3(0f, 1f, 0f), Color(0xFF16A34A)),
    Z("Move Z", Float3(0f, 0f, 1f), Color(0xFF2563EB)),
    FREE_XZ("Move XZ", null, Color(0xFFE8A33D))
}

private data class BoxMeters(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val widthX: Float get() = (maxX - minX).coerceAtLeast(0.01f)
    val heightY: Float get() = (maxY - minY).coerceAtLeast(0.01f)
    val depthZ: Float get() = (maxZ - minZ).coerceAtLeast(0.01f)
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

    fun faceCenter(face: ResizeEdgeFace): Float3 = when (face) {
        ResizeEdgeFace.LEFT -> Float3(minX, centerY, centerZ)
        ResizeEdgeFace.RIGHT -> Float3(maxX, centerY, centerZ)
        ResizeEdgeFace.BOTTOM -> Float3(centerX, minY, centerZ)
        ResizeEdgeFace.TOP -> Float3(centerX, maxY, centerZ)
        ResizeEdgeFace.BACK -> Float3(centerX, centerY, minZ)
        ResizeEdgeFace.FRONT -> Float3(centerX, centerY, maxZ)
    }
}

private class WoodCraftCameraManipulator(
    initialCenterY: Float,
    initialMaxDimM: Float
) : CameraGestureDetector.CameraManipulator {

    var target = Float3(0f, initialCenterY, 0f)
    var distance = (initialMaxDimM * 1.85f).coerceIn(0.35f, 16f)
    var yawRad = 0.65f
    var pitchRad = 0.34f
    var minDist = 0.20f
    var maxDist = 20f
    var sensitivity = 1.0f

    private var viewportW = 1
    private var viewportH = 1
    private var lastGrabX = 0
    private var lastGrabY = 0
    private var isStrafe = false
    private var isGrabbing = false
    private var lastScrollDelta = 0f

    fun resetToPreset(preset: CameraPreset, maxDimM: Float, centerY: Float) {
        target = Float3(0f, centerY, 0f)
        maxDist = (maxDimM * 7f).coerceAtLeast(12f)
        distance = (maxDimM * 1.85f).coerceIn(0.35f, maxDist)
        when (preset) {
            CameraPreset.ISOMETRIC -> {
                yawRad = 0.65f
                pitchRad = 0.34f
            }
            CameraPreset.FRONT -> {
                yawRad = 0f
                pitchRad = 0.04f
            }
            CameraPreset.SIDE -> {
                yawRad = (PI / 2.0).toFloat()
                pitchRad = 0.04f
            }
            CameraPreset.TOP -> {
                yawRad = 0.002f
                pitchRad = 1.40f
            }
        }
    }

    fun focusOnBox(center: Float3, partMaxDimM: Float) {
        target = center
        distance = (partMaxDimM * 1.85f).coerceIn(0.28f, maxDist)
    }

    private fun currentEye(): Float3 {
        val cosP = cos(pitchRad)
        return Float3(
            target.x + distance * cosP * sin(yawRad),
            target.y + distance * sin(pitchRad),
            target.z + distance * cosP * cos(yawRad)
        )
    }

    fun panByScreenDelta(dxPx: Float, dyPx: Float) {
        val eye = currentEye()
        val forward = normalize(target - eye)
        val right = normalize(cross(forward, Float3(0f, 1f, 0f)))
        val camUp = normalize(cross(right, forward))
        val h = viewportH.coerceAtLeast(240).toFloat()
        val metersPerPx = ((distance * 0.95f) / h) * sensitivity
        target = Float3(
            target.x - right.x * dxPx * metersPerPx + camUp.x * dyPx * metersPerPx,
            (target.y - right.y * dxPx * metersPerPx + camUp.y * dyPx * metersPerPx).coerceIn(-2f, 5f),
            target.z - right.z * dxPx * metersPerPx + camUp.z * dyPx * metersPerPx
        )
    }

    fun orbitByScreenDelta(dxPx: Float, dyPx: Float) {
        val step = 0.0065f * sensitivity
        yawRad -= dxPx * step
        pitchRad = (pitchRad + dyPx * step).coerceIn(-1.30f, 1.44f)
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
        return lookAt(currentEye(), target, Float3(0f, 1f, 0f))
    }

    override fun grabBegin(x: Int, y: Int, strafe: Boolean) {
        lastGrabX = x
        lastGrabY = y
        isStrafe = strafe
        isGrabbing = true
    }

    override fun grabUpdate(x: Int, y: Int) {
        if (!isGrabbing) {
            grabBegin(x, y, isStrafe)
            return
        }
        val dx = (x - lastGrabX).toFloat()
        // CameraGestureDetector.TouchPair provides y = viewHeight - rawY, so negate dy to match screen-down direction.
        val dy = -(y - lastGrabY).toFloat()
        lastGrabX = x
        lastGrabY = y
        if (isStrafe) {
            panByScreenDelta(dx, dy)
        } else {
            orbitByScreenDelta(dx, dy)
        }
    }

    override fun grabEnd() {
        isGrabbing = false
    }

    override fun scrollBegin(x: Int, y: Int, scrollDelta: Float) {
        lastScrollDelta = scrollDelta
    }

    override fun scrollUpdate(x: Int, y: Int, scrollDelta: Float, prevScrollDelta: Float) {
        val diff = scrollDelta - prevScrollDelta
        val factor = (1f + diff * 0.45f).coerceIn(0.85f, 1.18f)
        zoomByScaleFactor(factor)
        lastScrollDelta = scrollDelta
    }

    override fun scrollEnd() {
        lastScrollDelta = 0f
    }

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
    selectedCompartmentId: String?,
    doorsOpen: Boolean,
    explodedFactor: Float,
    showDimensions: Boolean,
    cameraPreset: CameraPreset,
    unitSystem: UnitSystem,
    onPartTapped: (String?) -> Unit,
    onSnapshotReady: ((() -> Unit) -> Unit)? = null,
    onBitmapCaptured: (Bitmap) -> Unit = {},
    isFullScreen: Boolean = false,
    onToggleFullScreen: (() -> Unit)? = null,
    isWireframeMode: Boolean = false,
    isEdgeEditMode: Boolean = false,
    isMovePartMode: Boolean = false,
    showGrid: Boolean = true,
    gridSpacingMm: Int = 150,
    showAxes: Boolean = true,
    viewportTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    lightingBrightness: Float = 1.0f,
    cameraSensitivity: Float = 1.0f,
    liveReadoutBottomOffset: Dp = 64.dp,
    focusPartTrigger: Int = 0,
    resetCameraTrigger: Int = 0,
    onCommitEdgeResize: (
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
        intensity = 85_000.0f
        lightDirection = Float3(-0.35f, -0.75f, -0.55f)
        isShadowCaster = false
    }
    val fillLightNode = remember(engine) {
        LightNode(engine = engine, type = LightManager.Type.DIRECTIONAL) {
            direction(0.65f, -0.25f, -0.60f)
            color(0.98f, 0.98f, 1.0f)
            intensity(55_000.0f)
            castShadows(false)
        }
    }
    val backLightNode = remember(engine) {
        LightNode(engine = engine, type = LightManager.Type.DIRECTIONAL) {
            direction(0.15f, -0.40f, 0.85f)
            color(1.0f, 0.96f, 0.92f)
            intensity(50_000.0f)
            castShadows(false)
        }
    }

    LaunchedEffect(lightingBrightness) {
        val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
        mainLightNode.intensity = 85_000.0f * mult
        fillLightNode.intensity = 55_000.0f * mult
        backLightNode.intensity = 50_000.0f * mult
    }

    val studioEnvironment = remember(environmentLoader, engine, viewportTheme, lightingBrightness) {
        val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
        val (skyR, skyG, skyB) = when (viewportTheme) {
            ViewportTheme.WARM_STUDIO -> Triple(0.94f, 0.91f, 0.86f)
            ViewportTheme.LIGHT_CAD -> Triple(0.95f, 0.97f, 0.99f)
            ViewportTheme.DARK_STUDIO -> Triple(0.14f, 0.16f, 0.19f)
        }
        val indirectLight = IndirectLight.Builder()
            .irradiance(
                2,
                floatArrayOf(
                    0.92f, 0.90f, 0.86f,
                    0.20f, 0.20f, 0.18f,
                    0.06f, 0.06f, 0.06f,
                    0.04f, 0.04f, 0.04f
                )
            )
            .intensity(45_000.0f * mult)
            .build(engine)
        val skybox = Skybox.Builder()
            .color(skyR, skyG, skyB, 1.0f)
            .build(engine)
        environmentLoader.createEnvironment(
            indirectLight = indirectLight,
            skybox = skybox
        )
    }

    val maxDimM = remember(design.spec) {
        (maxOf(
            design.spec.overallWidthMm,
            design.spec.overallHeightMm,
            design.spec.overallDepthMm
        ).toFloat() / 1000f).coerceAtLeast(0.3f)
    }
    val centerY = (design.spec.overallHeightMm / 2000.0).toFloat()

    val cameraManipulator = remember {
        WoodCraftCameraManipulator(centerY, maxDimM)
    }

    LaunchedEffect(cameraSensitivity) {
        cameraManipulator.sensitivity = cameraSensitivity.coerceIn(0.5f, 1.8f)
    }

    val cameraNode = rememberCameraNode(engine) {
        transform = cameraManipulator.getTransform()
    }

    // Sync camera presets & manual Reset View trigger
    LaunchedEffect(cameraPreset, resetCameraTrigger, design.id) {
        cameraManipulator.resetToPreset(cameraPreset, maxDimM, centerY)
        cameraNode.transform = cameraManipulator.getTransform()
    }

    // Zoom onto selected part when user clicks "Zoom Part"
    LaunchedEffect(focusPartTrigger) {
        if (focusPartTrigger > 0 && selectedPartId != null) {
            val part = design.parts.firstOrNull { it.id == selectedPartId }
            if (part != null) {
                val (bw, bh, bd) = resolveBoxDimensionsM(part)
                val center = Float3(
                    (part.positionMm.x / 1000.0).toFloat(),
                    (part.positionMm.y / 1000.0).toFloat(),
                    (part.positionMm.z / 1000.0).toFloat()
                )
                cameraManipulator.focusOnBox(center, maxOf(bw, bh, bd).coerceAtLeast(0.18f))
                cameraNode.transform = cameraManipulator.getTransform()
            }
        }
    }

    val currentOnPartTapped by rememberUpdatedState(onPartTapped)
    val currentOnSnapshotReady by rememberUpdatedState(onSnapshotReady)
    val currentOnBitmapCaptured by rememberUpdatedState(onBitmapCaptured)
    val currentOnCommitEdgeResize by rememberUpdatedState(onCommitEdgeResize)
    val currentOnCommitPartMove by rememberUpdatedState(onCommitPartMove)

    val childNodes = rememberNodes {
        add(fillLightNode)
        add(backLightNode)
    }

    // Shared wireframe materials so we avoid allocating per-part wireframe materials unnecessarily
    val wireSelectedMat = remember(materialLoader) {
        materialLoader.createColorInstance(
            color = Color(0xFFE8A33D),
            metallic = 0f,
            roughness = 0.9f,
            reflectance = 0.1f
        )
    }
    val wireCompMat = remember(materialLoader) {
        materialLoader.createColorInstance(
            color = Color(0xFF0284C7),
            metallic = 0f,
            roughness = 0.9f,
            reflectance = 0.1f
        )
    }
    val wireDefaultMat = remember(materialLoader) {
        materialLoader.createColorInstance(
            color = Color(0xFF1F4E79),
            metallic = 0f,
            roughness = 0.9f,
            reflectance = 0.1f
        )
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

    val gridNodes = remember { mutableListOf<Node>() }
    val partNodesMap = remember { mutableMapOf<Node, String>() }
    var partBindings by remember { mutableStateOf<List<PartNodeBinding>>(emptyList()) }
    var leafBoundsState by remember { mutableStateOf<Map<String, Pair<Float, Float>>>(emptyMap()) }

    // Manage 3D Floor Grid and X/Y/Z Origin Axes
    LaunchedEffect(showGrid, gridSpacingMm, showAxes, viewportTheme, maxDimM) {
        if (gridNodes.isNotEmpty()) {
            childNodes.removeAll(gridNodes.toSet())
            gridNodes.clear()
        }
        val stepM = (gridSpacingMm.coerceIn(25, 600) / 1000f)
        val halfCells = ((maxOf(maxDimM * 1.4f, 1.5f) / stepM).roundToInt()).coerceIn(6, 28)
        val halfExtent = halfCells * stepM

        if (showGrid) {
            val (minorColor, majorColor) = when (viewportTheme) {
                ViewportTheme.WARM_STUDIO -> Color(0xFFC9BCA9) to Color(0xFF9C8B75)
                ViewportTheme.LIGHT_CAD -> Color(0xFFCBD5E1) to Color(0xFF94A3B8)
                ViewportTheme.DARK_STUDIO -> Color(0xFF394252) to Color(0xFF5A687D)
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

    // Rebuild 3D nodes when design, materials, selection, or wireframe toggle changes
    LaunchedEffect(design, rates, selectedPartId, selectedCompartmentId, isWireframeMode) {
        val oldNodes = partNodesMap.keys.toList()
        partNodesMap.clear()
        if (oldNodes.isNotEmpty()) {
            childNodes.removeAll(oldNodes.toSet())
        }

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

        val newBindings = ArrayList<PartNodeBinding>(design.parts.size)
        design.parts.forEach { part ->
            val (boxW, boxH, boxD) = resolveBoxDimensionsM(part)
            val isSelectedPart = part.id == selectedPartId
            val isSelectedComp = selectedCompartmentId != null && part.groupId == selectedCompartmentId

            val node: Node = if (isWireframeMode) {
                val wireMat: MaterialInstance = when {
                    isSelectedPart -> wireSelectedMat
                    isSelectedComp -> wireCompMat
                    else -> wireDefaultMat
                }
                val geom = buildWireframeBoxGeometry(engine, boxW, boxH, boxD)
                GeometryNode(
                    engine = engine,
                    geometry = geom,
                    materialInstance = wireMat
                )
            } else {
                val baseHex = rates[part.materialId]?.colorHex ?: when (part.materialCategory) {
                    MaterialCategory.GLASS -> 0xFF9ED8E8
                    MaterialCategory.MIRROR -> 0xFFCDE2F0
                    MaterialCategory.JALI -> 0xFF5A5A5A
                    MaterialCategory.HARDWARE -> 0xFFB0B8C1
                    else -> 0xFF9C6B3F
                }
                val composeColor = when {
                    isSelectedPart -> Color(0xFFE8A33D)
                    isSelectedComp -> Color(baseHex).copy(alpha = 1f)
                    else -> Color(baseHex)
                }
                val roughness = when (part.materialCategory) {
                    MaterialCategory.GLASS -> 0.14f
                    MaterialCategory.MIRROR -> 0.12f
                    MaterialCategory.HARDWARE -> 0.35f
                    else -> 0.72f
                }
                val metallic = when (part.materialCategory) {
                    MaterialCategory.HARDWARE -> 0.25f
                    MaterialCategory.MIRROR -> 0.15f
                    MaterialCategory.GLASS -> 0.05f
                    else -> 0.0f
                }
                val reflectance = when (part.materialCategory) {
                    MaterialCategory.MIRROR -> 0.9f
                    MaterialCategory.GLASS -> 0.75f
                    MaterialCategory.HARDWARE -> 0.65f
                    else -> 0.3f
                }
                val matInstance = materialLoader.createColorInstance(
                    color = composeColor,
                    metallic = metallic,
                    roughness = roughness,
                    reflectance = reflectance
                )
                CubeNode(
                    engine = engine,
                    size = Size(boxW, boxH, boxD),
                    materialInstance = matInstance
                )
            }

            val binding = PartNodeBinding(node = node, part = part, boxW = boxW, boxH = boxH, boxD = boxD)
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = explodedFactor,
                leafBounds = leafBounds
            )
            partNodesMap[node] = part.id
            newBindings.add(binding)
            childNodes.add(node)
        }
        leafBoundsState = leafBounds
        partBindings = newBindings
    }

    // Animate doors/drawers/exploded slider without reallocating nodes
    LaunchedEffect(partBindings, leafBoundsState, openProgress, explodedFactor, centerY) {
        partBindings.forEach { binding ->
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = explodedFactor,
                leafBounds = leafBoundsState
            )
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

    // Desktop-style Window-Edge Resize & Move 3D target state
    val isCustomDesign = design.spec is ProductSpec.CustomSpec
    val selectedPartForResize = remember(design, selectedPartId, isCustomDesign) {
        if (isCustomDesign && selectedPartId != null) {
            design.parts.firstOrNull { it.id == selectedPartId }
        } else null
    }

    val baseEditBox = remember(design.spec, selectedPartForResize) {
        if (selectedPartForResize != null) {
            val (bw, bh, bd) = resolveBoxDimensionsM(selectedPartForResize)
            val cx = (selectedPartForResize.positionMm.x / 1000.0).toFloat()
            val cy = (selectedPartForResize.positionMm.y / 1000.0).toFloat()
            val cz = (selectedPartForResize.positionMm.z / 1000.0).toFloat()
            BoxMeters(
                minX = cx - bw / 2f, maxX = cx + bw / 2f,
                minY = cy - bh / 2f, maxY = cy + bh / 2f,
                minZ = cz - bd / 2f, maxZ = cz + bd / 2f
            )
        } else {
            val hw = (design.spec.overallWidthMm / 2000.0).toFloat()
            val h = (design.spec.overallHeightMm / 1000.0).toFloat()
            val hd = (design.spec.overallDepthMm / 2000.0).toFloat()
            BoxMeters(-hw, hw, 0f, h, -hd, hd)
        }
    }

    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeDragFace by remember { mutableStateOf<ResizeEdgeFace?>(null) }
    var previewBox by remember(baseEditBox, isEdgeEditMode) { mutableStateOf(baseEditBox) }
    var activeMoveHandle by remember(selectedPartForResize?.id, isMovePartMode) { mutableStateOf<MoveAxisHandle?>(null) }
    var movePreviewOffsetM by remember(baseEditBox, isMovePartMode) { mutableStateOf(Float3(0f, 0f, 0f)) }
    var projectedTick by remember { mutableLongStateOf(0L) }

    // Live-preview selected part translation during Move 3D drag
    LaunchedEffect(partBindings, selectedPartForResize?.id, movePreviewOffsetM, leafBoundsState, openProgress, explodedFactor, centerY) {
        val activeMoveId = selectedPartForResize?.id
        partBindings.forEach { binding ->
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = explodedFactor,
                leafBounds = leafBoundsState
            )
            if (activeMoveId != null && binding.part.id == activeMoveId &&
                (abs(movePreviewOffsetM.x) > 0.0001f || abs(movePreviewOffsetM.y) > 0.0001f || abs(movePreviewOffsetM.z) > 0.0001f)
            ) {
                val nx = binding.worldX + movePreviewOffsetM.x
                val ny = binding.worldY + movePreviewOffsetM.y
                val nz = binding.worldZ + movePreviewOffsetM.z
                binding.worldX = nx
                binding.worldY = ny
                binding.worldZ = nz
                binding.node.position = Position(nx, ny, nz)
            }
        }
    }

    // 2-finger gesture tracker (Pan + Pinch Zoom together without CameraGestureDetector interference)
    var twoFingerActive by remember { mutableStateOf(false) }
    var prevMidX by remember { mutableFloatStateOf(0f) }
    var prevMidY by remember { mutableFloatStateOf(0f) }
    var prevSpan by remember { mutableFloatStateOf(0f) }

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
            modifier = Modifier.fillMaxSize(),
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
                if (isEdgeEditMode || isWireframeMode || isMovePartMode) {
                    projectedTick++
                }
            },
            onTouchEvent = { event, _ ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        if (event.pointerCount >= 2) {
                            cameraManipulator.grabEnd()
                            twoFingerActive = true
                            val x0 = event.getX(0)
                            val y0 = event.getY(0)
                            val x1 = event.getX(1)
                            val y1 = event.getY(1)
                            prevMidX = (x0 + x1) * 0.5f
                            prevMidY = (y0 + y1) * 0.5f
                            prevSpan = hypot(x1 - x0, y1 - y0)
                            true
                        } else false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (event.pointerCount >= 2) {
                            val x0 = event.getX(0)
                            val y0 = event.getY(0)
                            val x1 = event.getX(1)
                            val y1 = event.getY(1)
                            val midX = (x0 + x1) * 0.5f
                            val midY = (y0 + y1) * 0.5f
                            val span = hypot(x1 - x0, y1 - y0)
                            if (!twoFingerActive) {
                                twoFingerActive = true
                                prevMidX = midX
                                prevMidY = midY
                                prevSpan = span
                            } else {
                                cameraManipulator.panByScreenDelta(midX - prevMidX, midY - prevMidY)
                                if (prevSpan > 15f && span > 15f) {
                                    val scale = (span / prevSpan).coerceIn(0.86f, 1.16f)
                                    cameraManipulator.zoomByScaleFactor(scale)
                                }
                                cameraNode.transform = cameraManipulator.getTransform()
                                prevMidX = midX
                                prevMidY = midY
                                prevSpan = span
                            }
                            true
                        } else if (twoFingerActive) {
                            // Consume trailing move while lifting 2nd finger to avoid camera snap
                            true
                        } else false
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        if (twoFingerActive) {
                            if (event.pointerCount <= 2) {
                                twoFingerActive = false
                            }
                            true
                        } else false
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val wasTwo = twoFingerActive
                        twoFingerActive = false
                        wasTwo
                    }
                    else -> false
                }
            },
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { motionEvent, node ->
                    val hitByNode = node?.let { partNodesMap[it] }
                    val hitByRay = pickPartByRay(cameraNode, motionEvent.x, motionEvent.y, partBindings)
                    currentOnPartTapped(hitByNode ?: hitByRay)
                },
                onDoubleTap = { motionEvent, node ->
                    val hitByNode = node?.let { partNodesMap[it] }
                    val hitByRay = pickPartByRay(cameraNode, motionEvent.x, motionEvent.y, partBindings)
                    val targetId = hitByNode ?: hitByRay
                    if (targetId != null) {
                        currentOnPartTapped(targetId)
                        val binding = partBindings.firstOrNull { it.part.id == targetId }
                        if (binding != null) {
                            val center = Float3(binding.worldX, binding.worldY, binding.worldZ)
                            val partMax = maxOf(binding.boxW, binding.boxH, binding.boxD).coerceAtLeast(0.18f)
                            cameraManipulator.focusOnBox(center, partMax)
                            cameraNode.transform = cameraManipulator.getTransform()
                        }
                    } else {
                        cameraManipulator.resetToPreset(cameraPreset, maxDimM, centerY)
                        cameraNode.transform = cameraManipulator.getTransform()
                    }
                }
            )
        )

        // Desktop-style Window-Edge Resize Interactive Overlay
        if (isEdgeEditMode && viewportSize.width > 10 && viewportSize.height > 10) {
            val activeBox = if (activeDragFace != null) previewBox else baseEditBox
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()

            fun projectWorldToPx(worldPos: Float3): Offset? {
                return try {
                    val uv = cameraNode.worldToView(worldPos)
                    val sx = uv.x * vpW
                    val sy = (1f - uv.y) * vpH
                    if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
                } catch (_: Throwable) {
                    null
                }
            }

            // Force periodic recompute tied to frame ticks so handles follow orbit/pan/zoom smoothly
            val frameTick = projectedTick
            val projectedCorners = remember(frameTick, activeBox, vpW, vpH) {
                activeBox.corners().map { projectWorldToPx(it) }
            }
            val projectedFaces = remember(frameTick, activeBox, vpW, vpH) {
                ResizeEdgeFace.entries.associateWith { face ->
                    projectWorldToPx(activeBox.faceCenter(face))
                }
            }

            val hitRadiusPx = with(LocalDensity.current) { 30.dp.toPx() }
            val currentMinDimM = if (selectedPartForResize != null) 0.015f else 0.15f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(baseEditBox, selectedPartForResize?.id, isEdgeEditMode, vpW, vpH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val nearest = ResizeEdgeFace.entries
                                .mapNotNull { face ->
                                    val pt = projectWorldToPx(previewBox.faceCenter(face)) ?: return@mapNotNull null
                                    val dist = hypot(down.position.x - pt.x, down.position.y - pt.y)
                                    Triple(face, pt, dist)
                                }
                                .filter { it.third <= hitRadiusPx }
                                .minByOrNull { it.third }

                            if (nearest == null) {
                                // Do NOT consume down/drags outside handles so 1-finger orbit / 2-finger pan pass through cleanly!
                                return@awaitEachGesture
                            }

                            val draggedFace = nearest.first
                            activeDragFace = draggedFace
                            val startBox = previewBox
                            down.consume()

                            var totalScreenDx = 0f
                            var totalScreenDy = 0f

                            // Compute 2D projection of unit outward 3D axis vector around the face center
                            val fCenter = startBox.faceCenter(draggedFace)
                            val p0 = projectWorldToPx(fCenter)
                            val stepWorld = 0.25f
                            val p1 = projectWorldToPx(fCenter + draggedFace.axis * stepWorld)

                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val delta = change.position - change.previousPosition
                                if (delta != Offset.Zero) {
                                    change.consume()
                                    totalScreenDx += delta.x
                                    totalScreenDy += delta.y

                                    val worldDeltaMeters = if (p0 != null && p1 != null) {
                                        val ax = p1.x - p0.x
                                        val ay = p1.y - p0.y
                                        val axLen = hypot(ax, ay)
                                        if (axLen > 4f) {
                                            val projPx = (totalScreenDx * (ax / axLen)) + (totalScreenDy * (ay / axLen))
                                            (projPx / axLen) * stepWorld
                                        } else {
                                            0f
                                        }
                                    } else 0f

                                    previewBox = applyEdgeResizeDelta(
                                        startBox = startBox,
                                        face = draggedFace,
                                        deltaMeters = worldDeltaMeters,
                                        minSizeM = currentMinDimM
                                    )
                                }
                            }

                            val committed = previewBox
                            activeDragFace = null
                            currentOnCommitEdgeResize(
                                selectedPartForResize?.id,
                                committed.widthX * 1000.0,
                                committed.heightY * 1000.0,
                                committed.depthZ * 1000.0,
                                committed.centerX * 1000.0,
                                committed.centerY * 1000.0,
                                committed.centerZ * 1000.0
                            )
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val edgePairs = listOf(
                        0 to 1, 1 to 2, 2 to 3, 3 to 0,
                        4 to 5, 5 to 6, 6 to 7, 7 to 4,
                        0 to 4, 1 to 5, 2 to 6, 3 to 7
                    )
                    val boxColor = if (activeDragFace != null) Color(0xFFE8A33D) else Color(0xFF0284C7)
                    val dashEffect = if (activeDragFace != null) null else PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

                    edgePairs.forEach { (i, j) ->
                        val a = projectedCorners.getOrNull(i)
                        val b = projectedCorners.getOrNull(j)
                        if (a != null && b != null) {
                            drawLine(
                                color = boxColor,
                                start = a,
                                end = b,
                                strokeWidth = if (activeDragFace != null) 4.5f else 3f,
                                pathEffect = dashEffect
                            )
                        }
                    }

                    // Draw 6 desktop-window border handles on faces
                    ResizeEdgeFace.entries.forEach { face ->
                        val pt = projectedFaces[face] ?: return@forEach
                        val isActive = face == activeDragFace
                        val radius = if (isActive) 18.dp.toPx() else 13.dp.toPx()
                        drawCircle(
                            color = Color.White,
                            radius = radius + 2.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = face.color,
                            radius = radius,
                            center = pt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = radius * 0.35f,
                            center = pt
                        )
                    }
                }

                // Floating live dimension pill while resizing an edge
                activeDragFace?.let { face ->
                    val wStr = UnitConverter.format(activeBox.widthX * 1000.0, unitSystem)
                    val hStr = UnitConverter.format(activeBox.heightY * 1000.0, unitSystem)
                    val dStr = UnitConverter.format(activeBox.depthZ * 1000.0, unitSystem)
                    Surface(
                        color = Color(0xFF1F2937).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = liveReadoutBottomOffset)
                    ) {
                        Text(
                            text = "${face.label}:  W $wStr × H $hStr × D $dStr",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else if (isMovePartMode && selectedPartForResize != null && viewportSize.width > 10 && viewportSize.height > 10) {
            val vpW = viewportSize.width.toFloat()
            val vpH = viewportSize.height.toFloat()

            fun projectWorldToPxMove(worldPos: Float3): Offset? {
                return try {
                    val uv = cameraNode.worldToView(worldPos)
                    val sx = uv.x * vpW
                    val sy = (1f - uv.y) * vpH
                    if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
                } catch (_: Throwable) {
                    null
                }
            }

            val movedBox = BoxMeters(
                minX = baseEditBox.minX + movePreviewOffsetM.x,
                maxX = baseEditBox.maxX + movePreviewOffsetM.x,
                minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
                maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
                minZ = baseEditBox.minZ + movePreviewOffsetM.z,
                maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
            )
            val gizmoOrigin = Float3(movedBox.centerX, movedBox.centerY, movedBox.centerZ)
            val armM = (cameraManipulator.distance * 0.18f).coerceIn(0.14f, 0.52f)
            val frameTick = projectedTick

            val projectedCorners = remember(frameTick, movedBox, vpW, vpH) {
                movedBox.corners().map { projectWorldToPxMove(it) }
            }
            val centerPx = remember(frameTick, gizmoOrigin, vpW, vpH) {
                projectWorldToPxMove(gizmoOrigin)
            }
            val tipPxMap = remember(frameTick, gizmoOrigin, armM, vpW, vpH) {
                mapOf(
                    MoveAxisHandle.X to projectWorldToPxMove(gizmoOrigin + Float3(armM, 0f, 0f)),
                    MoveAxisHandle.Y to projectWorldToPxMove(gizmoOrigin + Float3(0f, armM, 0f)),
                    MoveAxisHandle.Z to projectWorldToPxMove(gizmoOrigin + Float3(0f, 0f, armM))
                )
            }

            val hitRadiusPx = with(LocalDensity.current) { 32.dp.toPx() }
            val minCenterY = baseEditBox.heightY * 0.5f

            val gizmoTextMeasurer = rememberTextMeasurer()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedPartForResize.id, baseEditBox, isMovePartMode, vpW, vpH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val curOrigin = Float3(
                                baseEditBox.centerX + movePreviewOffsetM.x,
                                baseEditBox.centerY + movePreviewOffsetM.y,
                                baseEditBox.centerZ + movePreviewOffsetM.z
                            )
                            val curArmM = (cameraManipulator.distance * 0.22f).coerceIn(0.16f, 0.58f)
                            val candidates = buildList {
                                projectWorldToPxMove(curOrigin)?.let {
                                    add(MoveAxisHandle.FREE_XZ to hypot(down.position.x - it.x, down.position.y - it.y))
                                }
                                listOf(MoveAxisHandle.X, MoveAxisHandle.Y, MoveAxisHandle.Z).forEach { h ->
                                    val axis = h.axis ?: return@forEach
                                    projectWorldToPxMove(curOrigin + axis * curArmM)?.let {
                                        add(h to hypot(down.position.x - it.x, down.position.y - it.y))
                                    }
                                    projectWorldToPxMove(curOrigin + axis * (curArmM * 0.65f))?.let {
                                        add(h to hypot(down.position.x - it.x, down.position.y - it.y))
                                    }
                                    projectWorldToPxMove(curOrigin + axis * (curArmM * 0.35f))?.let {
                                        add(h to hypot(down.position.x - it.x, down.position.y - it.y))
                                    }
                                }
                            }
                            val nearest = candidates
                                .filter { it.second <= hitRadiusPx }
                                .minByOrNull { it.second }

                            if (nearest == null) {
                                // Let 1-finger orbit & 2-finger pan/zoom pass through freely
                                return@awaitEachGesture
                            }

                            val draggedHandle = nearest.first
                            activeMoveHandle = draggedHandle
                            val startOffset = movePreviewOffsetM
                            down.consume()

                            var totalScreenDx = 0f
                            var totalScreenDy = 0f
                            val stepWorld = 0.25f
                            val p0 = projectWorldToPxMove(curOrigin)
                            val pxEnd = projectWorldToPxMove(curOrigin + Float3(stepWorld, 0f, 0f))
                            val pyEnd = projectWorldToPxMove(curOrigin + Float3(0f, stepWorld, 0f))
                            val pzEnd = projectWorldToPxMove(curOrigin + Float3(0f, 0f, stepWorld))

                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val delta = change.position - change.previousPosition
                                if (delta != Offset.Zero) {
                                    change.consume()
                                    totalScreenDx += delta.x
                                    totalScreenDy += delta.y

                                    val worldDelta: Float3 = when (draggedHandle) {
                                        MoveAxisHandle.X -> {
                                            val d = if (p0 != null && pxEnd != null) {
                                                val ax = pxEnd.x - p0.x
                                                val ay = pxEnd.y - p0.y
                                                val len = hypot(ax, ay)
                                                if (len > 4f) ((totalScreenDx * (ax / len) + totalScreenDy * (ay / len)) / len) * stepWorld else 0f
                                            } else 0f
                                            Float3(d, 0f, 0f)
                                        }
                                        MoveAxisHandle.Y -> {
                                            val d = if (p0 != null && pyEnd != null) {
                                                val ax = pyEnd.x - p0.x
                                                val ay = pyEnd.y - p0.y
                                                val len = hypot(ax, ay)
                                                if (len > 4f) ((totalScreenDx * (ax / len) + totalScreenDy * (ay / len)) / len) * stepWorld else 0f
                                            } else 0f
                                            Float3(0f, d, 0f)
                                        }
                                        MoveAxisHandle.Z -> {
                                            val d = if (p0 != null && pzEnd != null) {
                                                val ax = pzEnd.x - p0.x
                                                val ay = pzEnd.y - p0.y
                                                val len = hypot(ax, ay)
                                                if (len > 4f) ((totalScreenDx * (ax / len) + totalScreenDy * (ay / len)) / len) * stepWorld else 0f
                                            } else 0f
                                            Float3(0f, 0f, d)
                                        }
                                        MoveAxisHandle.FREE_XZ -> {
                                            if (p0 != null && pxEnd != null && pzEnd != null) {
                                                val axX = pxEnd.x - p0.x
                                                val axY = pxEnd.y - p0.y
                                                val azX = pzEnd.x - p0.x
                                                val azY = pzEnd.y - p0.y
                                                val det = axX * azY - axY * azX
                                                if (abs(det) > 25f) {
                                                    val dxM = ((totalScreenDx * azY - totalScreenDy * azX) / det) * stepWorld
                                                    val dzM = ((axX * totalScreenDy - axY * totalScreenDx) / det) * stepWorld
                                                    Float3(dxM, 0f, dzM)
                                                } else {
                                                    val lenX = hypot(axX, axY).coerceAtLeast(4f)
                                                    val lenZ = hypot(azX, azY).coerceAtLeast(4f)
                                                    val dxM = ((totalScreenDx * (axX / lenX) + totalScreenDy * (axY / lenX)) / lenX) * stepWorld
                                                    val dzM = ((totalScreenDx * (azX / lenZ) + totalScreenDy * (azY / lenZ)) / lenZ) * stepWorld
                                                    Float3(dxM, 0f, dzM)
                                                }
                                            } else Float3(0f, 0f, 0f)
                                        }
                                    }

                                    val nextY = (baseEditBox.centerY + startOffset.y + worldDelta.y)
                                        .coerceAtLeast(minCenterY) - baseEditBox.centerY
                                    movePreviewOffsetM = Float3(
                                        startOffset.x + worldDelta.x,
                                        nextY,
                                        startOffset.z + worldDelta.z
                                    )
                                }
                            }

                            val finalOffset = movePreviewOffsetM
                            activeMoveHandle = null
                            movePreviewOffsetM = Float3(0f, 0f, 0f)
                            currentOnCommitPartMove(
                                selectedPartForResize.id,
                                selectedPartForResize.positionMm.x + finalOffset.x * 1000.0,
                                (selectedPartForResize.positionMm.y + finalOffset.y * 1000.0)
                                    .coerceAtLeast(baseEditBox.heightY * 500.0),
                                selectedPartForResize.positionMm.z + finalOffset.z * 1000.0
                            )
                        }
                    }
            ) {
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
                                strokeWidth = if (activeMoveHandle != null) 4.5f else 3f,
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
                                // Subtle negative tail stub for clearer 3D orientation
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

                            // White halo + colored shaft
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

                            // Crisp 3D triangular arrowhead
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

                            // Axis badge pill ("X", "Y", "Z") just past tip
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

                        // Center XZ plane diamond + circle handle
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
                    val xMm = selectedPartForResize.positionMm.x + dxMm
                    val yMm = (selectedPartForResize.positionMm.y + dyMm)
                        .coerceAtLeast(baseEditBox.heightY * 500.0)
                    val zMm = selectedPartForResize.positionMm.z + dzMm
                    val xStr = UnitConverter.format(xMm, unitSystem)
                    val yStr = UnitConverter.format(yMm, unitSystem)
                    val zStr = UnitConverter.format(zMm, unitSystem)
                    Surface(
                        color = Color(0xFF1F2937).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = liveReadoutBottomOffset)
                    ) {
                        Text(
                            text = "${handle.label}:  X $xStr  •  Y $yStr  •  Z $zStr",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (showDimensions) {
            val wLabel = UnitConverter.format(design.spec.overallWidthMm, unitSystem)
            val hLabel = UnitConverter.format(design.spec.overallHeightMm, unitSystem)
            val dLabel = UnitConverter.format(design.spec.overallDepthMm, unitSystem)

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "W: $wLabel  |  H: $hLabel  |  D: $dLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        overlayContent()
    }
}

private fun applyEdgeResizeDelta(
    startBox: BoxMeters,
    face: ResizeEdgeFace,
    deltaMeters: Float,
    minSizeM: Float
): BoxMeters = when (face) {
    ResizeEdgeFace.RIGHT -> {
        val newMaxX = (startBox.maxX + deltaMeters).coerceAtLeast(startBox.minX + minSizeM)
        startBox.copy(maxX = newMaxX)
    }
    ResizeEdgeFace.LEFT -> {
        // Dragging Left edge outward (-X axis direction => positive delta along outward axis means moving Left boundary further -X)
        val newMinX = (startBox.minX - deltaMeters).coerceAtMost(startBox.maxX - minSizeM)
        startBox.copy(minX = newMinX)
    }
    ResizeEdgeFace.TOP -> {
        val newMaxY = (startBox.maxY + deltaMeters).coerceAtLeast(startBox.minY + minSizeM)
        startBox.copy(maxY = newMaxY)
    }
    ResizeEdgeFace.BOTTOM -> {
        val newMinY = (startBox.minY - deltaMeters).coerceIn(0f, startBox.maxY - minSizeM)
        startBox.copy(minY = newMinY)
    }
    ResizeEdgeFace.FRONT -> {
        val newMaxZ = (startBox.maxZ + deltaMeters).coerceAtLeast(startBox.minZ + minSizeM)
        startBox.copy(maxZ = newMaxZ)
    }
    ResizeEdgeFace.BACK -> {
        val newMinZ = (startBox.minZ - deltaMeters).coerceAtMost(startBox.maxZ - minSizeM)
        startBox.copy(minZ = newMinZ)
    }
}

private class PartNodeBinding(
    val node: Node,
    val part: WoodPart,
    val boxW: Float,
    val boxH: Float,
    val boxD: Float,
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var worldZ: Float = 0f,
    var rotYDeg: Float = 0f
)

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

private fun pickPartByRay(
    cameraNode: CameraNode,
    screenX: Float,
    screenY: Float,
    bindings: List<PartNodeBinding>
): String? {
    if (bindings.isEmpty()) return null
    val ray = try {
        cameraNode.screenPointToRay(screenX, screenY)
    } catch (_: Throwable) {
        return null
    }
    val ox = ray.origin.x
    val oy = ray.origin.y
    val oz = ray.origin.z
    val dx = ray.direction.x
    val dy = ray.direction.y
    val dz = ray.direction.z

    var bestPartId: String? = null
    var bestDist = Float.MAX_VALUE

    for (b in bindings) {
        // Transform ray into box local frame (undo translation and rotY)
        val rx0 = ox - b.worldX
        val ry0 = oy - b.worldY
        val rz0 = oz - b.worldZ

        val rad = -Math.toRadians(b.rotYDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        val lox = rx0 * cosA - rz0 * sinA
        val loz = rx0 * sinA + rz0 * cosA
        val ldx = dx * cosA - dz * sinA
        val ldz = dx * sinA + dz * cosA

        val t = intersectRayBox(
            ox = lox, oy = ry0, oz = loz,
            dx = ldx, dy = dy, dz = ldz,
            hx = b.boxW * 0.5f, hy = b.boxH * 0.5f, hz = b.boxD * 0.5f
        )
        if (t != null && t < bestDist) {
            bestDist = t
            bestPartId = b.part.id
        }
    }
    return bestPartId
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
    binding.node.position = Position(px, py, pz)
    binding.node.rotation = Rotation(0f, rotY, 0f)
}

private fun resolveBoxDimensionsM(part: WoodPart): Triple<Float, Float, Float> {
    val sx = (part.lengthMm / 1000.0).toFloat().coerceAtLeast(0.005f)
    val sy = (part.widthMm / 1000.0).toFloat().coerceAtLeast(0.005f)
    val sz = (part.thicknessMm / 1000.0).toFloat().coerceAtLeast(0.005f)
    val rx90 = abs(part.rotationDeg.rx - 90.0) < 1.0
    val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
    val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0
    return when {
        rx90 && ry90 -> Triple(sy, sz, sx)
        ry90 && rz90 -> Triple(sz, sy, sx)
        ry90 -> Triple(sz, sx, sy)
        rx90 -> Triple(sx, sz, sy)
        rz90 -> Triple(sy, sx, sz)
        else -> Triple(sx, sy, sz)
    }
}

private fun findSurfaceView(view: View): SurfaceView? {
    if (view is SurfaceView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            findSurfaceView(view.getChildAt(i))?.let { return it }
        }
    }
    return null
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
        val hex = rates[part.materialId]?.colorHex ?: 0xFF9C6B3F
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
