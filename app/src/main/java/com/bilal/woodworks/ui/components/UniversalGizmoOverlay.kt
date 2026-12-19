package com.bilal.woodworks.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.domain.calc.GizmoAxisSigns
import com.bilal.woodworks.domain.calc.GizmoMath
import com.bilal.woodworks.domain.calc.GizmoScreenPt
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.RotationAlignKind
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import dev.romainguy.kotlin.math.Float3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal enum class UniversalGizmoHandle(
    val label: String,
    val color: Color,
    val isMove: Boolean = false,
    val isScale: Boolean = false,
    val isRotate: Boolean = false,
    val isPlane: Boolean = false,
    val axis: StudioArrayAxis? = null
) {
    MOVE_X("Move X", Color(0xFFEF4444), isMove = true, axis = StudioArrayAxis.X),
    MOVE_Y("Move Y", Color(0xFF22C55E), isMove = true, axis = StudioArrayAxis.Y),
    MOVE_Z("Move Z", Color(0xFF2563EB), isMove = true, axis = StudioArrayAxis.Z),
    PLANE_XZ("Move XZ Floor", Color(0xFFE8A33D), isMove = true, isPlane = true),
    PLANE_XY("Move XY Front", Color(0xFF22C55E), isMove = true, isPlane = true),
    PLANE_YZ("Move YZ Side", Color(0xFF2563EB), isMove = true, isPlane = true),
    SCALE_X("Scale X", Color(0xFFEF4444), isScale = true, axis = StudioArrayAxis.X),
    SCALE_Y("Scale Y", Color(0xFF22C55E), isScale = true, axis = StudioArrayAxis.Y),
    SCALE_Z("Scale Z", Color(0xFF2563EB), isScale = true, axis = StudioArrayAxis.Z),
    ROTATE_X("Rotate X", Color(0xFFEF4444), isRotate = true, axis = StudioArrayAxis.X),
    ROTATE_Y("Rotate Y", Color(0xFF22C55E), isRotate = true, axis = StudioArrayAxis.Y),
    ROTATE_Z("Rotate Z", Color(0xFF2563EB), isRotate = true, axis = StudioArrayAxis.Z)
}

internal data class UniversalGizmoHit(
    val handle: UniversalGizmoHandle,
    val tangentX: Float = 1f,
    val tangentY: Float = 0f,
    val startRadial: Float3 = Float3(1f, 0f, 0f)
)

internal data class RotateProtractorState(
    val axis: StudioArrayAxis,
    val origin: Float3,
    val radiusM: Float,
    val startRadial: Float3,
    val deltaDeg: Double,
    val fingerPx: Offset?,
    val baseRadiusPx: Float,
    val speedScale: Float,
    val color: Color,
    val worldAngleDeg: Double = deltaDeg,
    val startAngleDeg: Double = 0.0,
    val alignKind: RotationAlignKind = RotationAlignKind.NONE,
    val snappedWorldAngleDeg: Double? = null
)

private const val ARC_INNER_FRAC = 0.36f
private const val ARC_OUTER_FRAC = 0.44f
internal const val UNIVERSAL_ARC_MID_FRAC = 0.40f
private const val ROTATE_ONLY_ARC_INNER_FRAC = 0.56f
private const val ROTATE_ONLY_ARC_OUTER_FRAC = 0.68f
internal const val ROTATE_ONLY_ARC_MID_FRAC = 0.62f
private const val PLANE_MIN_FRAC = 0.46f
private const val PLANE_MAX_FRAC = 0.62f
private const val SPHERE_FRAC = 0.74f
private const val CONE_BASE_FRAC = 0.96f
private const val CONE_TIP_FRAC = 1.24f
private const val LABEL_FRAC = 1.34f

internal fun computeViewportGizmoSigns(
    origin: Float3,
    cameraEye: Float3,
    armM: Float,
    tipFrac: Float = LABEL_FRAC,
    vpW: Float,
    vpH: Float,
    marginPx: Float,
    prev: GizmoAxisSigns,
    flipSensitivity: Float = 1.0f,
    project: (Float3) -> Offset?
): GizmoAxisSigns {
    fun projPt(v: Float3): GizmoScreenPt? = project(v)?.let { GizmoScreenPt(it.x, it.y) }
    val d = armM * tipFrac
    return GizmoMath.computeDynamicSigns(
        originX = origin.x,
        originY = origin.y,
        originZ = origin.z,
        eyeX = cameraEye.x,
        eyeY = cameraEye.y,
        eyeZ = cameraEye.z,
        posXTip = projPt(origin + Float3(d, 0f, 0f)),
        negXTip = projPt(origin + Float3(-d, 0f, 0f)),
        posYTip = projPt(origin + Float3(0f, d, 0f)),
        negYTip = projPt(origin + Float3(0f, -d, 0f)),
        posZTip = projPt(origin + Float3(0f, 0f, d)),
        negZTip = projPt(origin + Float3(0f, 0f, -d)),
        vpW = vpW,
        vpH = vpH,
        marginPx = marginPx,
        prev = prev,
        flipSensitivity = flipSensitivity
    )
}

internal fun rotateDirByAxisDeg(axis: StudioArrayAxis, dir: Float3, deg: Double): Float3 {
    val q = FreeDesignEngine.axisAngleQuat(axis, deg)
    val r = FreeDesignEngine.rotateVecByQuat(q, dir.x.toDouble(), dir.y.toDouble(), dir.z.toDouble())
    return Float3(r.x.toFloat(), r.y.toFloat(), r.z.toFloat())
}

internal fun normalizeFloat3(v: Float3): Float3 {
    val len = kotlin.math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
    return if (len > 1e-5f) Float3(v.x / len, v.y / len, v.z / len) else Float3(1f, 0f, 0f)
}

internal fun hitTestUniversalGizmo(
    touchX: Float,
    touchY: Float,
    origin: Float3,
    armM: Float,
    signs: GizmoAxisSigns,
    coneHitRadiusPx: Float,
    sphereHitRadiusPx: Float,
    arcHitRadiusPx: Float,
    planeEdgeTolerancePx: Float,
    mode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    project: (Float3) -> Offset?
): UniversalGizmoHit? {
    val touchPt = Offset(touchX, touchY)
    val candidates = mutableListOf<Pair<UniversalGizmoHit, Float>>()

    val showMove = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.MOVE_ONLY
    val showScale = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.SCALE_ONLY
    val showRotate = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.ROTATE_ONLY
    val isScaleOnly = mode == GizmoToolMode.SCALE_ONLY
    val isRotateOnly = mode == GizmoToolMode.ROTATE_ONLY

    val xDir = Float3(signs.x, 0f, 0f)
    val yDir = Float3(0f, signs.y, 0f)
    val zDir = Float3(0f, 0f, signs.z)
    val sphereFrac = if (isScaleOnly) 0.92f else SPHERE_FRAC

    // 1. Scale Spheres & Move Cones
    if (showMove || showScale) {
        val axisInfos = listOf(
            Triple(UniversalGizmoHandle.MOVE_X, UniversalGizmoHandle.SCALE_X, xDir),
            Triple(UniversalGizmoHandle.MOVE_Y, UniversalGizmoHandle.SCALE_Y, yDir),
            Triple(UniversalGizmoHandle.MOVE_Z, UniversalGizmoHandle.SCALE_Z, zDir)
        )
        axisInfos.forEach { (moveHandle, scaleHandle, dir) ->
            var sphereCoreDist = Float.MAX_VALUE
            if (showScale) {
                project(origin + dir * (armM * sphereFrac))?.let { pt ->
                    val d = hypot(touchX - pt.x, touchY - pt.y)
                    sphereCoreDist = d
                    val hitR = if (isScaleOnly) sphereHitRadiusPx * 1.15f else sphereHitRadiusPx
                    if (d <= hitR) {
                        val score = if (d <= hitR * 0.85f) d - 14f else d - 4f
                        candidates.add(UniversalGizmoHit(scaleHandle) to score)
                    }
                }
                if (isScaleOnly) {
                    val pStart = project(origin + dir * (armM * 0.14f))
                    val pEnd = project(origin + dir * (armM * sphereFrac))
                    if (pStart != null && pEnd != null) {
                        val segDist = pointToSegmentDistance(touchPt, pStart, pEnd)
                        if (segDist <= sphereHitRadiusPx * 0.70f) {
                            candidates.add(UniversalGizmoHit(scaleHandle) to (segDist + 10f))
                        }
                    }
                }
            }
            if (showMove && (!showScale || sphereCoreDist > sphereHitRadiusPx * 0.72f)) {
                listOf(CONE_BASE_FRAC, (CONE_BASE_FRAC + CONE_TIP_FRAC) * 0.5f, CONE_TIP_FRAC).forEach { frac ->
                    project(origin + dir * (armM * frac))?.let { pt ->
                        val d = hypot(touchX - pt.x, touchY - pt.y)
                        if (d <= coneHitRadiusPx) {
                            candidates.add(UniversalGizmoHit(moveHandle) to d)
                        }
                    }
                }
                val shaftStartFrac = if (mode == GizmoToolMode.MOVE_ONLY) 0.10f else 0.12f
                val shaftEndFrac = if (mode == GizmoToolMode.MOVE_ONLY) CONE_BASE_FRAC else 0.50f
                val pStart = project(origin + dir * (armM * shaftStartFrac))
                val pEnd = project(origin + dir * (armM * shaftEndFrac))
                if (pStart != null && pEnd != null) {
                    val segDist = pointToSegmentDistance(touchPt, pStart, pEnd)
                    if (segDist <= arcHitRadiusPx * 0.85f) {
                        candidates.add(UniversalGizmoHit(moveHandle) to (segDist + 8f))
                    }
                }
            }
        }
    }

    // 2. Planar Move Squares (XY, YZ, XZ) oriented to the flipped camera-facing octant
    if (showMove) {
        val planes = listOf(
            Triple(UniversalGizmoHandle.PLANE_XZ, xDir, zDir),
            Triple(UniversalGizmoHandle.PLANE_XY, xDir, yDir),
            Triple(UniversalGizmoHandle.PLANE_YZ, yDir, zDir)
        )
        planes.forEach { (planeHandle, uDir, vDir) ->
            val p00 = project(origin + uDir * (armM * PLANE_MIN_FRAC) + vDir * (armM * PLANE_MIN_FRAC))
            val p10 = project(origin + uDir * (armM * PLANE_MAX_FRAC) + vDir * (armM * PLANE_MIN_FRAC))
            val p11 = project(origin + uDir * (armM * PLANE_MAX_FRAC) + vDir * (armM * PLANE_MAX_FRAC))
            val p01 = project(origin + uDir * (armM * PLANE_MIN_FRAC) + vDir * (armM * PLANE_MAX_FRAC))
            if (p00 != null && p10 != null && p11 != null && p01 != null) {
                val quad = listOf(p00, p10, p11, p01)
                val quadCenter = Offset((p00.x + p10.x + p11.x + p01.x) * 0.25f, (p00.y + p10.y + p11.y + p01.y) * 0.25f)
                val area2 = abs(
                    (p10.x - p00.x) * (p01.y - p00.y) - (p10.y - p00.y) * (p01.x - p00.x)
                )
                if (area2 > 140f) {
                    if (isPointInConvexQuad(touchPt, quad)) {
                        candidates.add(UniversalGizmoHit(planeHandle) to 4f)
                    } else {
                        val edgeDist = minQuadEdgeDistance(touchPt, quad)
                        if (edgeDist <= planeEdgeTolerancePx) {
                            candidates.add(UniversalGizmoHit(planeHandle) to (edgeDist + 8f))
                        }
                    }
                } else {
                    val cDist = hypot(touchX - quadCenter.x, touchY - quadCenter.y)
                    if (cDist <= planeEdgeTolerancePx) {
                        candidates.add(UniversalGizmoHit(planeHandle) to (cDist + 8f))
                    }
                }
            }
        }
    }

    // 3. Quarter Rotate Arcs: X (YZ plane), Y (XZ plane), Z (XY plane) in flipped octant
    // Tangent is computed strictly from FreeDesignEngine.axisAngleQuat(axis, +3°) so drag direction
    // ALWAYS matches actual 3D rotation regardless of which octant the arc flipped to!
    if (showRotate) {
        val arcPlanes = listOf(
            Triple(UniversalGizmoHandle.ROTATE_X, yDir, zDir),
            Triple(UniversalGizmoHandle.ROTATE_Y, xDir, zDir),
            Triple(UniversalGizmoHandle.ROTATE_Z, xDir, yDir)
        )
        val steps = 18
        val arcR = armM * if (isRotateOnly) ROTATE_ONLY_ARC_MID_FRAC else UNIVERSAL_ARC_MID_FRAC
        val hitTol = if (isRotateOnly) arcHitRadiusPx * 1.35f else arcHitRadiusPx
        arcPlanes.forEach { (rotHandle, uDir, vDir) ->
            val rotAxis = rotHandle.axis ?: StudioArrayAxis.Y
            var bestDist = Float.MAX_VALUE
            var bestRadial = normalizeFloat3(uDir + vDir)
            var bestTx = 1f
            var bestTy = 0f
            for (i in 0 until steps) {
                val a0 = (i.toFloat() / steps) * (PI.toFloat() * 0.5f)
                val a1 = ((i + 1).toFloat() / steps) * (PI.toFloat() * 0.5f)
                val radial0 = normalizeFloat3(uDir * cos(a0) + vDir * sin(a0))
                val radial1 = normalizeFloat3(uDir * cos(a1) + vDir * sin(a1))
                val p0 = project(origin + radial0 * arcR) ?: continue
                val p1 = project(origin + radial1 * arcR) ?: continue
                val segDist = pointToSegmentDistance(touchPt, p0, p1)
                if (segDist < bestDist) {
                    bestDist = segDist
                    val aMid = (a0 + a1) * 0.5f
                    val midRadial = normalizeFloat3(uDir * cos(aMid) + vDir * sin(aMid))
                    bestRadial = midRadial
                    val nextRadial = rotateDirByAxisDeg(rotAxis, midRadial, 3.0)
                    val pm = project(origin + midRadial * arcR) ?: p0
                    val pn = project(origin + nextRadial * arcR) ?: p1
                    val tx = pn.x - pm.x
                    val ty = pn.y - pm.y
                    val tl = hypot(tx, ty).coerceAtLeast(1f)
                    bestTx = tx / tl
                    bestTy = ty / tl
                }
            }
            if (bestDist <= hitTol) {
                candidates.add(UniversalGizmoHit(rotHandle, bestTx, bestTy, bestRadial) to bestDist)
            }
        }
    }

    return candidates.minByOrNull { it.second }?.first
}

internal fun DrawScope.drawUniversalTransformGizmo(
    origin: Float3,
    armM: Float,
    signs: GizmoAxisSigns,
    activeHandle: UniversalGizmoHandle?,
    protractor: RotateProtractorState?,
    textMeasurer: TextMeasurer,
    mode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    sizeScale: Float = 1.0f,
    project: (Float3) -> Offset?
) {
    val centerPx = project(origin) ?: return
    val visualScale = sizeScale.coerceIn(0.75f, 1.35f)
    val showMove = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.MOVE_ONLY
    val showScale = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.SCALE_ONLY
    val showRotate = mode == GizmoToolMode.ALL_IN_ONE || mode == GizmoToolMode.ROTATE_ONLY
    val isScaleOnly = mode == GizmoToolMode.SCALE_ONLY
    val isRotateOnly = mode == GizmoToolMode.ROTATE_ONLY

    val xDir = Float3(signs.x, 0f, 0f)
    val yDir = Float3(0f, signs.y, 0f)
    val zDir = Float3(0f, 0f, signs.z)
    val sphereFrac = if (isScaleOnly) 0.92f else SPHERE_FRAC
    val labelFrac = when (mode) {
        GizmoToolMode.SCALE_ONLY -> 1.15f
        GizmoToolMode.ROTATE_ONLY -> 0.88f
        else -> LABEL_FRAC
    }
    val rayEndFrac = when (mode) {
        GizmoToolMode.SCALE_ONLY -> 1.10f
        GizmoToolMode.ROTATE_ONLY -> 0.82f
        else -> 1.30f
    }

    // 1. Subtle dashed grey world reference rays aligned with dynamic signs
    val rayDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    listOf(xDir, yDir, zDir).forEach { dir ->
        val startPt = project(origin - dir * (armM * 0.36f))
        val endPt = project(origin + dir * (armM * rayEndFrac))
        if (startPt != null && endPt != null) {
            drawLine(
                color = Color(0xFF9CA3AF).copy(alpha = 0.55f),
                start = startPt,
                end = endPt,
                strokeWidth = (1.6f * visualScale).dp.toPx(),
                pathEffect = rayDash
            )
        }
    }

    // Active infinite axis guide rail when dragging Move/Scale on X/Y/Z
    if (activeHandle != null && (activeHandle.isMove || activeHandle.isScale) && activeHandle.axis != null) {
        val dir = when (activeHandle.axis) {
            StudioArrayAxis.X -> xDir
            StudioArrayAxis.Y -> yDir
            StudioArrayAxis.Z -> zDir
        }
        project(origin + dir * armM)?.let { tip ->
            val dx = tip.x - centerPx.x
            val dy = tip.y - centerPx.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / len
            val uy = dy / len
            drawLine(
                color = activeHandle.color.copy(alpha = 0.55f),
                start = Offset(centerPx.x - ux * 750f, centerPx.y - uy * 750f),
                end = Offset(tip.x + ux * 750f, tip.y + uy * 750f),
                strokeWidth = (2.6f * visualScale).dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
        }
    }

    // 2. Planar Move Squares (XY, YZ, XZ) oriented to flipped octant
    if (showMove) {
        data class PlaneSpec(
            val handle: UniversalGizmoHandle,
            val uDir: Float3,
            val vDir: Float3,
            val uColor: Color,
            val vColor: Color
        )
        listOf(
            PlaneSpec(UniversalGizmoHandle.PLANE_XZ, xDir, zDir, Color(0xFFEF4444), Color(0xFF2563EB)),
            PlaneSpec(UniversalGizmoHandle.PLANE_XY, xDir, yDir, Color(0xFFEF4444), Color(0xFF22C55E)),
            PlaneSpec(UniversalGizmoHandle.PLANE_YZ, yDir, zDir, Color(0xFF22C55E), Color(0xFF2563EB))
        ).forEach { plane ->
            val p00 = project(origin + plane.uDir * (armM * PLANE_MIN_FRAC) + plane.vDir * (armM * PLANE_MIN_FRAC))
            val p10 = project(origin + plane.uDir * (armM * PLANE_MAX_FRAC) + plane.vDir * (armM * PLANE_MIN_FRAC))
            val p11 = project(origin + plane.uDir * (armM * PLANE_MAX_FRAC) + plane.vDir * (armM * PLANE_MAX_FRAC))
            val p01 = project(origin + plane.uDir * (armM * PLANE_MIN_FRAC) + plane.vDir * (armM * PLANE_MAX_FRAC))
            if (p00 != null && p10 != null && p11 != null && p01 != null) {
                val isActive = activeHandle == plane.handle
                val quadPath = Path().apply {
                    moveTo(p00.x, p00.y)
                    lineTo(p10.x, p10.y)
                    lineTo(p11.x, p11.y)
                    lineTo(p01.x, p01.y)
                    close()
                }
                drawPath(
                    path = quadPath,
                    color = if (isActive) Color(0xFFF59E0B).copy(alpha = 0.60f)
                    else Color(0xFFCBD5E1).copy(alpha = 0.52f)
                )
                val bracketW = (if (isActive) 3f else 2.2f * visualScale).dp.toPx()
                drawLine(
                    color = if (isActive) Color(0xFFF59E0B) else plane.uColor,
                    start = p01,
                    end = p11,
                    strokeWidth = bracketW
                )
                drawLine(
                    color = if (isActive) Color(0xFFF59E0B) else plane.vColor,
                    start = p10,
                    end = p11,
                    strokeWidth = bracketW
                )
            }
        }
    }

    // 3. Thick Quarter-Circle Rotation Arc Ribbons (Red X, Green Y, Blue Z) in flipped octant
    if (showRotate) {
        data class ArcSpec(
            val handle: UniversalGizmoHandle,
            val uDir: Float3,
            val vDir: Float3,
            val color: Color
        )
        val baseInFrac = if (isRotateOnly) ROTATE_ONLY_ARC_INNER_FRAC else ARC_INNER_FRAC
        val baseOutFrac = if (isRotateOnly) ROTATE_ONLY_ARC_OUTER_FRAC else ARC_OUTER_FRAC
        listOf(
            ArcSpec(UniversalGizmoHandle.ROTATE_X, yDir, zDir, Color(0xFFDC2626)),
            ArcSpec(UniversalGizmoHandle.ROTATE_Y, xDir, zDir, Color(0xFF22C55E)),
            ArcSpec(UniversalGizmoHandle.ROTATE_Z, xDir, yDir, Color(0xFF1D4ED8))
        ).forEach { arc ->
            val isActive = activeHandle == arc.handle
            val segs = 22
            val innerPts = mutableListOf<Offset>()
            val outerPts = mutableListOf<Offset>()
            val innerR = armM * if (isActive) (baseInFrac - 0.015f) else baseInFrac
            val outerR = armM * if (isActive) (baseOutFrac + 0.02f) else baseOutFrac
            for (i in 0..segs) {
                val a = (i.toFloat() / segs) * (PI.toFloat() * 0.5f)
                val ca = cos(a)
                val sa = sin(a)
                val pIn = project(origin + arc.uDir * (innerR * ca) + arc.vDir * (innerR * sa)) ?: continue
                val pOut = project(origin + arc.uDir * (outerR * ca) + arc.vDir * (outerR * sa)) ?: continue
                innerPts.add(pIn)
                outerPts.add(pOut)
            }
            if (innerPts.size >= 2 && outerPts.size == innerPts.size) {
                val ribbonPath = Path().apply {
                    moveTo(outerPts.first().x, outerPts.first().y)
                    for (i in 1 until outerPts.size) {
                        lineTo(outerPts[i].x, outerPts[i].y)
                    }
                    for (i in innerPts.lastIndex downTo 0) {
                        lineTo(innerPts[i].x, innerPts[i].y)
                    }
                    close()
                }
                val fillCol = if (isActive) Color(0xFFF59E0B) else arc.color.copy(alpha = 0.88f)
                drawPath(path = ribbonPath, color = fillCol)
                drawPath(
                    path = ribbonPath,
                    color = Color.Black.copy(alpha = 0.35f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }

    // 4. Axes: Shaft + (optional) Scale Sphere + (optional) Move Cone + Yellow Axis Label
    data class AxisVisual(
        val label: String,
        val dir: Float3,
        val color: Color,
        val moveHandle: UniversalGizmoHandle,
        val scaleHandle: UniversalGizmoHandle
    )
    listOf(
        AxisVisual("X", xDir, Color(0xFFEF4444), UniversalGizmoHandle.MOVE_X, UniversalGizmoHandle.SCALE_X),
        AxisVisual("Y", yDir, Color(0xFF22C55E), UniversalGizmoHandle.MOVE_Y, UniversalGizmoHandle.SCALE_Y),
        AxisVisual("Z", zDir, Color(0xFF2563EB), UniversalGizmoHandle.MOVE_Z, UniversalGizmoHandle.SCALE_Z)
    ).forEach { ax ->
        val shaftStart = project(origin + ax.dir * (armM * 0.06f)) ?: centerPx
        val spherePt = if (showScale) project(origin + ax.dir * (armM * sphereFrac)) else null
        val coneBasePt = if (showMove) project(origin + ax.dir * (armM * CONE_BASE_FRAC)) else null
        val coneTipPt = if (showMove) project(origin + ax.dir * (armM * CONE_TIP_FRAC)) else null
        val labelPt = project(origin + ax.dir * (armM * labelFrac))

        val isMoveActive = activeHandle == ax.moveHandle
        val isScaleActive = activeHandle == ax.scaleHandle
        val shaftEndPt = when {
            showMove -> coneBasePt
            showScale -> spherePt
            else -> project(origin + ax.dir * (armM * 0.72f))
        }
        val isShaftActive = when {
            showMove -> isMoveActive
            showScale -> isScaleActive
            else -> false
        }

        if (shaftEndPt != null) {
            drawLine(
                color = Color.Black.copy(alpha = if (isRotateOnly) 0.18f else 0.30f),
                start = shaftStart,
                end = shaftEndPt,
                strokeWidth = ((if (isShaftActive) 6f else if (isRotateOnly) 2.2f else if (isScaleOnly) 5f else 4.2f) * visualScale).dp.toPx()
            )
            drawLine(
                color = if (isShaftActive) Color(0xFFF59E0B) else ax.color.copy(alpha = if (isRotateOnly) 0.65f else 1f),
                start = shaftStart,
                end = shaftEndPt,
                strokeWidth = ((if (isShaftActive) 4.2f else if (isRotateOnly) 1.5f else if (isScaleOnly) 3.4f else 2.8f) * visualScale).dp.toPx()
            )
        }

        if (showScale && spherePt != null) {
            val baseSphereDp = if (isScaleOnly) {
                if (isScaleActive) 15.5f else 12.5f
            } else {
                if (isScaleActive) 14f else 11f
            }
            val sphereR = (baseSphereDp * visualScale).dp.toPx()
            val baseCol = if (isScaleActive) Color(0xFFF59E0B) else ax.color
            val highlightCol = lerp(baseCol, Color.White, 0.58f)
            val shadowCol = lerp(baseCol, Color.Black, 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightCol, baseCol, shadowCol),
                    center = Offset(spherePt.x - sphereR * 0.28f, spherePt.y - sphereR * 0.28f),
                    radius = sphereR * 1.35f
                ),
                radius = sphereR,
                center = spherePt
            )
            drawCircle(
                color = if (isScaleActive) Color.White else Color.White.copy(alpha = 0.72f),
                radius = sphereR,
                center = spherePt,
                style = Stroke(width = (if (isScaleActive) 2.2f else 1.2f).dp.toPx())
            )
        }

        if (showMove && coneBasePt != null && coneTipPt != null) {
            val dx = coneTipPt.x - coneBasePt.x
            val dy = coneTipPt.y - coneBasePt.y
            val len = hypot(dx, dy).coerceAtLeast(4f)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val baseHalfW = ((if (isMoveActive) 10.5f else 8.2f) * visualScale).dp.toPx()
            val coneBaseCol = if (isMoveActive) Color(0xFFF59E0B) else ax.color
            val coneLeft = Offset(coneBasePt.x + px * baseHalfW, coneBasePt.y + py * baseHalfW)
            val coneRight = Offset(coneBasePt.x - px * baseHalfW, coneBasePt.y - py * baseHalfW)

            val conePath = Path().apply {
                moveTo(coneTipPt.x, coneTipPt.y)
                lineTo(coneLeft.x, coneLeft.y)
                lineTo(coneRight.x, coneRight.y)
                close()
            }
            drawPath(
                brush = Brush.linearGradient(
                    colors = listOf(
                        lerp(coneBaseCol, Color.White, 0.35f),
                        coneBaseCol,
                        lerp(coneBaseCol, Color.Black, 0.30f)
                    ),
                    start = coneLeft,
                    end = coneRight
                ),
                path = conePath
            )
            drawPath(
                path = conePath,
                color = if (isMoveActive) Color.White else Color.Black.copy(alpha = 0.35f),
                style = Stroke(width = if (isMoveActive) 1.8.dp.toPx() else 1.dp.toPx())
            )
        }

        if (labelPt != null) {
            val labelSizeSp = (13f * visualScale.coerceIn(0.85f, 1.20f)).sp
            val shadowMeasured = textMeasurer.measure(
                text = AnnotatedString(ax.label),
                style = TextStyle(
                    color = Color.Black.copy(alpha = 0.75f),
                    fontSize = labelSizeSp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            val yellowMeasured = textMeasurer.measure(
                text = AnnotatedString(ax.label),
                style = TextStyle(
                    color = Color(0xFFFACC15),
                    fontSize = labelSizeSp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            val tx = labelPt.x - yellowMeasured.size.width * 0.5f
            val ty = labelPt.y - yellowMeasured.size.height * 0.5f
            drawText(textLayoutResult = shadowMeasured, topLeft = Offset(tx + 1.2f, ty + 1.2f))
            drawText(textLayoutResult = yellowMeasured, topLeft = Offset(tx, ty))
        }
    }

    // 5. Center Yellow Origin Dot
    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = (5.5f * visualScale).dp.toPx(),
        center = centerPx
    )
    drawCircle(
        color = Color(0xFFFDE047),
        radius = (4f * visualScale).dp.toPx(),
        center = centerPx
    )

    // 6. Protractor Angle Overlay + World-Grid Alignment Guide Lines when actively rotating
    if (showRotate && protractor != null) {
        drawRotateProtractorOverlay(
            state = protractor,
            textMeasurer = textMeasurer,
            project = project
        )
    }
}

/**
 * Shared 3ds Max / Blender style rotation protractor overlay:
 * - Full 360° dashed guide ring with 15° minor & 45°/90° major ticks
 * - Translucent swept sector wedge from 0° to live deltaDeg
 * - Dotted radial line for 0° start reference and live deltaDeg current angle
 * - Thin dashed tether line from origin to current finger position showing precision mode
 * - Floating degree pill badge (+45° / +12.4° 0.3×) clamped inside viewport
 */
internal fun DrawScope.drawRotateProtractorOverlay(
    state: RotateProtractorState,
    textMeasurer: TextMeasurer,
    project: (Float3) -> Offset?
) {
    val originPx = project(state.origin) ?: return
    val baseRadial = normalizeFloat3(state.startRadial)
    val r = state.radiusM
    val accent = Color(0xFFF59E0B)
    val startRefColor = Color.White.copy(alpha = 0.92f)
    val tickDash = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)
    val radialDotted = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    val fingerDotted = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
    val alignDash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

    // 0. World-grid Horizontal / Vertical / 45° Alignment Guide Lines in the active rotation plane
    val (gridU, gridV) = when (state.axis) {
        StudioArrayAxis.X -> Float3(0f, 1f, 0f) to Float3(0f, 0f, 1f)
        StudioArrayAxis.Y -> Float3(1f, 0f, 0f) to Float3(0f, 0f, 1f)
        StudioArrayAxis.Z -> Float3(1f, 0f, 0f) to Float3(0f, 1f, 0f)
    }
    val snapColor = when (state.alignKind) {
        RotationAlignKind.HORIZONTAL_VERTICAL -> Color(0xFF10B981) // Emerald H/V grid snap
        RotationAlignKind.DIAGONAL_45 -> Color(0xFF38BDF8)       // Sky-blue 45° diagonal snap
        RotationAlignKind.NONE -> Color.Transparent
    }
    // Helper to extend a world-plane direction line cleanly across the viewport
    fun drawExtendedWorldGuide(dirWorld: Float3, lineColor: Color, strokeDp: Float, alpha: Float, dashed: Boolean) {
        val samplePt = project(state.origin + dirWorld * r) ?: return
        val dx = samplePt.x - originPx.x
        val dy = samplePt.y - originPx.y
        val len = hypot(dx, dy)
        if (len < 4f) return
        val ux = dx / len
        val uy = dy / len
        val reach = hypot(size.width, size.height).coerceAtLeast(900f)
        val pStart = Offset(originPx.x - ux * reach, originPx.y - uy * reach)
        val pEnd = Offset(originPx.x + ux * reach, originPx.y + uy * reach)
        drawLine(
            color = Color.Black.copy(alpha = alpha * 0.45f),
            start = pStart,
            end = pEnd,
            strokeWidth = (strokeDp + 1.4f).dp.toPx(),
            pathEffect = if (dashed) alignDash else null
        )
        drawLine(
            color = lineColor.copy(alpha = alpha),
            start = pStart,
            end = pEnd,
            strokeWidth = strokeDp.dp.toPx(),
            pathEffect = if (dashed) alignDash else null
        )
    }
    // Subtle always-on world H/V reference ticks near the ring so carpenter sees where 0°/90° sit even starting at 17°
    listOf(gridU, gridV, -gridU, -gridV).forEach { cardinal ->
        val pIn = project(state.origin + cardinal * (r * 0.88f))
        val pOut = project(state.origin + cardinal * (r * 1.18f))
        if (pIn != null && pOut != null) {
            drawLine(
                color = Color(0xFF10B981).copy(alpha = if (state.alignKind == RotationAlignKind.HORIZONTAL_VERTICAL) 0.95f else 0.42f),
                start = pIn,
                end = pOut,
                strokeWidth = if (state.alignKind == RotationAlignKind.HORIZONTAL_VERTICAL) 2.6.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
    // Crisp full-viewport guide lines when magnetically aligned to H/V (0°/90°/180°/270°) or Diagonal (45°)
    when (state.alignKind) {
        RotationAlignKind.HORIZONTAL_VERTICAL -> {
            drawExtendedWorldGuide(gridU, snapColor, 2.2f, 0.92f, dashed = true)
            drawExtendedWorldGuide(gridV, snapColor, 2.2f, 0.92f, dashed = true)
        }
        RotationAlignKind.DIAGONAL_45 -> {
            val diagA = normalizeFloat3(gridU + gridV)
            val diagB = normalizeFloat3(gridU - gridV)
            drawExtendedWorldGuide(diagA, snapColor, 2.0f, 0.90f, dashed = true)
            drawExtendedWorldGuide(diagB, snapColor, 2.0f, 0.90f, dashed = true)
        }
        RotationAlignKind.NONE -> Unit
    }

    // 1. Full 360° dashed protractor ring
    var prevPt: Offset? = null
    val ringSegs = 48
    for (i in 0..ringSegs) {
        val deg = (i.toDouble() / ringSegs) * 360.0
        val dir = rotateDirByAxisDeg(state.axis, baseRadial, deg)
        val pt = project(state.origin + dir * r)
        if (prevPt != null && pt != null) {
            drawLine(
                color = state.color.copy(alpha = 0.55f),
                start = prevPt,
                end = pt,
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = tickDash
            )
        }
        prevPt = pt
    }

    // 2. Protractor tick marks every 15° (major at 45°/90°)
    for (deg in 0 until 360 step 15) {
        val isCardinal = deg % 90 == 0
        val isMajor = deg % 45 == 0
        val innerMul = when {
            isCardinal -> 0.85f
            isMajor -> 0.90f
            else -> 0.94f
        }
        val outerMul = when {
            isCardinal -> 1.12f
            isMajor -> 1.07f
            else -> 1.03f
        }
        val dir = rotateDirByAxisDeg(state.axis, baseRadial, deg.toDouble())
        val pIn = project(state.origin + dir * (r * innerMul))
        val pOut = project(state.origin + dir * (r * outerMul))
        if (pIn != null && pOut != null) {
            drawLine(
                color = if (isCardinal) Color.White.copy(alpha = 0.85f) else state.color.copy(alpha = 0.60f),
                start = pIn,
                end = pOut,
                strokeWidth = if (isCardinal) 2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Swept translucent sector wedge from 0° to deltaDeg
    val clampedSweep = state.deltaDeg.coerceIn(-359.5, 359.5)
    val sweepAbs = abs(clampedSweep)
    if (sweepAbs >= 0.4) {
        val wedgeSegs = max(6, (sweepAbs / 4.0).toInt().coerceAtMost(90))
        val wedgePts = ArrayList<Offset>(wedgeSegs + 1)
        for (i in 0..wedgeSegs) {
            val a = clampedSweep * (i.toDouble() / wedgeSegs)
            val dir = rotateDirByAxisDeg(state.axis, baseRadial, a)
            project(state.origin + dir * r)?.let { wedgePts.add(it) }
        }
        if (wedgePts.size >= 2) {
            val wedgePath = Path().apply {
                moveTo(originPx.x, originPx.y)
                wedgePts.forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(
                path = wedgePath,
                color = accent.copy(alpha = 0.24f)
            )
            // Bold arc rim highlighting the exact swept angle
            for (i in 0 until wedgePts.size - 1) {
                drawLine(
                    color = accent,
                    start = wedgePts[i],
                    end = wedgePts[i + 1],
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // 4. Dotted 0° start reference line from origin past ring
    val startRimPt = project(state.origin + baseRadial * r)
    val startExtPt = project(state.origin + baseRadial * (r * 1.24f))
    if (startExtPt != null) {
        drawLine(
            color = Color.Black.copy(alpha = 0.45f),
            start = originPx,
            end = startExtPt,
            strokeWidth = 3.2.dp.toPx(),
            pathEffect = radialDotted,
            cap = StrokeCap.Round
        )
        drawLine(
            color = startRefColor,
            start = originPx,
            end = startExtPt,
            strokeWidth = 1.9.dp.toPx(),
            pathEffect = radialDotted,
            cap = StrokeCap.Round
        )
    }
    if (startRimPt != null) {
        drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = 5.5.dp.toPx(), center = startRimPt)
        drawCircle(color = Color.White, radius = 3.8.dp.toPx(), center = startRimPt)
    }

    // 5. Dotted current angle line from origin past ring
    val curDir = rotateDirByAxisDeg(state.axis, baseRadial, state.deltaDeg)
    val curRimPt = project(state.origin + curDir * r)
    val curExtPt = project(state.origin + curDir * (r * 1.28f))
    if (curExtPt != null) {
        drawLine(
            color = Color.Black.copy(alpha = 0.50f),
            start = originPx,
            end = curExtPt,
            strokeWidth = 3.8.dp.toPx(),
            pathEffect = radialDotted,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent,
            start = originPx,
            end = curExtPt,
            strokeWidth = 2.4.dp.toPx(),
            pathEffect = radialDotted,
            cap = StrokeCap.Round
        )
    }
    if (curRimPt != null) {
        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = curRimPt)
        drawCircle(color = accent, radius = 5.dp.toPx(), center = curRimPt)
    }

    // 6. Optional dotted tether line from origin to current finger showing distance-based speed
    val finger = state.fingerPx
    if (finger != null) {
        val distPx = hypot(finger.x - originPx.x, finger.y - originPx.y)
        if (distPx > 24f) {
            val isPrecision = state.speedScale < 0.78f
            val tetherColor = if (isPrecision) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f)
            drawLine(
                color = tetherColor.copy(alpha = if (isPrecision) 0.75f else 0.45f),
                start = originPx,
                end = finger,
                strokeWidth = if (isPrecision) 1.8.dp.toPx() else 1.2.dp.toPx(),
                pathEffect = fingerDotted,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = tetherColor.copy(alpha = 0.85f),
                radius = 4.5.dp.toPx(),
                center = finger,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }

    // 7. Floating degree angle badge near the bisector (or current angle rim if angle small)
    val isFine = state.speedScale < 0.75f
    val isSnapped = state.alignKind != RotationAlignKind.NONE && state.snappedWorldAngleDeg != null
    val worldRounded = kotlin.math.round(GizmoMath.normalizeAngle360(state.worldAngleDeg)).toInt()
    val hasNonZeroStart = abs(state.startAngleDeg % 360.0) >= 0.5 && abs((state.startAngleDeg % 360.0) - 360.0) >= 0.5
    val badgeText = when {
        isSnapped && state.alignKind == RotationAlignKind.HORIZONTAL_VERTICAL -> {
            val alignTag = if (worldRounded % 180 == 0) "H" else "V"
            val dStr = GizmoMath.formatDegreeLabel(state.deltaDeg, showDecimal = false)
            if (hasNonZeroStart) "$alignTag • ${worldRounded}° (Δ$dStr)" else "$alignTag • ${worldRounded}° ✓"
        }
        isSnapped && state.alignKind == RotationAlignKind.DIAGONAL_45 -> {
            val dStr = GizmoMath.formatDegreeLabel(state.deltaDeg, showDecimal = false)
            if (hasNonZeroStart) "${worldRounded}° ✓ (Δ$dStr)" else "${worldRounded}° ✓"
        }
        hasNonZeroStart -> {
            val dStr = GizmoMath.formatDegreeLabel(state.deltaDeg, showDecimal = isFine)
            val spd = if (isFine) " ${String.format(java.util.Locale.US, "%.1f×", state.speedScale)}" else ""
            "${worldRounded}° (Δ$dStr)$spd"
        }
        isFine -> {
            val degText = GizmoMath.formatDegreeLabel(state.deltaDeg, showDecimal = true)
            val spd = String.format(java.util.Locale.US, "%.1f×", state.speedScale)
            "$degText  ($spd)"
        }
        else -> GizmoMath.formatDegreeLabel(state.deltaDeg, showDecimal = false)
    }
    val labelDir = rotateDirByAxisDeg(state.axis, baseRadial, clampedSweep * 0.5)
    val anchorWorldPt = state.origin + labelDir * (r * 1.38f)
    val rawLabelPt = project(anchorWorldPt) ?: curExtPt ?: originPx
    val measured = textMeasurer.measure(
        text = AnnotatedString(badgeText),
        style = TextStyle(
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    )
    val padH = 9.dp.toPx()
    val padV = 4.5.dp.toPx()
    val pillW = measured.size.width + padH * 2f
    val pillH = measured.size.height + padV * 2f
    val clampedX = (rawLabelPt.x - pillW * 0.5f).coerceIn(12f, max(12f, size.width - pillW - 12f))
    val clampedY = (rawLabelPt.y - pillH * 0.5f).coerceIn(12f, max(12f, size.height - pillH - 12f))

    val badgeBorderColor = when {
        isSnapped -> snapColor
        isFine -> Color(0xFF38BDF8)
        else -> accent
    }
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.94f),
        topLeft = Offset(clampedX, clampedY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    drawRoundRect(
        color = badgeBorderColor,
        topLeft = Offset(clampedX, clampedY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        style = Stroke(width = if (isSnapped) 2.2.dp.toPx() else 1.6.dp.toPx())
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(clampedX + padH, clampedY + padV)
    )
}

private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lenSq = abx * abx + aby * aby
    if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + abx * t
    val projY = a.y + aby * t
    return hypot(p.x - projX, p.y - projY)
}

private fun minQuadEdgeDistance(p: Offset, quad: List<Offset>): Float {
    var best = Float.MAX_VALUE
    for (i in quad.indices) {
        val a = quad[i]
        val b = quad[(i + 1) % quad.size]
        best = min(best, pointToSegmentDistance(p, a, b))
    }
    return best
}

private fun isPointInConvexQuad(p: Offset, quad: List<Offset>): Boolean {
    if (quad.size != 4) return false
    var pos = 0
    var neg = 0
    for (i in 0 until 4) {
        val a = quad[i]
        val b = quad[(i + 1) % 4]
        val cross = (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x)
        if (cross > 1e-3f) pos++
        else if (cross < -1e-3f) neg++
    }
    return pos == 0 || neg == 0
}
