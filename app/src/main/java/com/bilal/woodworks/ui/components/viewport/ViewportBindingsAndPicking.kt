package com.bilal.woodworks.ui.components.viewport

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.GizmoAxisSigns
import com.bilal.woodworks.domain.calc.MarqueeFrustum
import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.SpatialBvh
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.components.BoundingBoxResizerHandle
import com.bilal.woodworks.ui.components.FurnitureModelBuilder
import com.bilal.woodworks.ui.components.HardwareNodeBinding
import com.bilal.woodworks.ui.components.UniversalGizmoHandle
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Quaternion
import dev.romainguy.kotlin.math.normalize
import io.github.sceneview.math.Position
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Transform
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.Node
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

internal enum class MoveAxisHandle(val label: String, val axis: Float3?, val color: Color) {
    X("Move X", Float3(1f, 0f, 0f), Color(0xFFEF4444)),
    Y("Move Y", Float3(0f, 1f, 0f), Color(0xFF16A34A)),
    Z("Move Z", Float3(0f, 0f, 1f), Color(0xFF2563EB)),
    FREE_XZ("Move XZ", null, Color(0xFFE8A33D))
}

internal enum class ActiveViewportTouchMode {
    NONE,
    EDGE_GIZMO,
    MOVE_GIZMO,
    ROTATE_GIZMO,
    UNIVERSAL_GIZMO,
    MARQUEE_BOX,
    CAMERA_ORBIT_OR_PAN,
    TWO_FINGER_PAN_ZOOM
}

internal class ViewportTouchState {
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

internal data class BoxMeters(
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

internal class PartNodeBinding(
    val node: Node,
    var highlightNode: Node? = null,
    var ghostNode: Node? = null,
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

internal class ChoolNodeBinding(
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

internal class MortiseNodeBinding(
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

internal fun populateBvhItemFromBinding(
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

internal fun ensureFreshBvh(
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

internal fun obbOverlapsScreenRectVp(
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

internal fun obbOverlapsScreenRectFallback(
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

internal fun collectViewportMarqueePartIndices(
    pA: Offset,
    pB: Offset,
    bindings: List<PartNodeBinding>,
    partBvh: SpatialBvh?,
    cameraNode: CameraNode,
    vpW: Float,
    vpH: Float,
    projectWorldToPx: (Float3) -> Offset?
): List<Int> {
    if (bindings.isEmpty()) return emptyList()
    val left = min(pA.x, pB.x)
    val right = max(pA.x, pB.x)
    val top = min(pA.y, pB.y)
    val bottom = max(pA.y, pB.y)
    if (vpW <= 10f || vpH <= 10f) return emptyList()

    val bvh = ensureFreshBvh(partBvh, bindings)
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
        if (obbOverlapsScreenRectFallback(bindings[idx], left, top, right, bottom, projectWorldToPx)) {
            fallback.add(idx)
        }
    }
    return fallback
}

internal data class PartRayHit(
    val partId: String,
    val worldHitM: Float3
)

internal fun bindingToBoundsMm(b: PartNodeBinding): PartBoundsMm {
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

internal fun pickPartByRay(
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

internal fun pickPartHitByRay(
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

internal fun applyPartTransform(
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

internal fun transformLocalToWorld(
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

internal fun syncPartNodePositions(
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
    binding.ghostNode?.transform = mat
    binding.highlightNode?.transform = if (binding.isSelected) {
        mat
    } else {
        Transform(position = Position(0f, -100f, 0f), quaternion = q, scale = Scale(0.0001f))
    }
    binding.decalNodes.forEach { dn ->
        dn.transform = mat
    }
}

internal fun applyChoolTransform(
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

internal fun applyMortiseTransform(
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

internal fun applyHardwareTransform(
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

internal fun applyLiveTransformsSnapshot(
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
    hBindings: List<HardwareNodeBinding>,
    partBvh: SpatialBvh?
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
                    fun axisMag(v: Vector3Mm): Float = sqrt(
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

internal fun resolveBoxDimensionsM(part: WoodPart): Triple<Float, Float, Float> =
    FurnitureModelBuilder.resolveBoxDimensionsM(part)
