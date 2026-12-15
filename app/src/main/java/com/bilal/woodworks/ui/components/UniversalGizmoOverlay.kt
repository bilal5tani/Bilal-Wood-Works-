package com.bilal.woodworks.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import com.bilal.woodworks.domain.model.StudioArrayAxis
import dev.romainguy.kotlin.math.Float3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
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
    val tangentY: Float = 0f
)

private const val ARC_INNER_FRAC = 0.36f
private const val ARC_OUTER_FRAC = 0.44f
private const val ARC_MID_FRAC = 0.40f
private const val PLANE_MIN_FRAC = 0.46f
private const val PLANE_MAX_FRAC = 0.62f
private const val SPHERE_FRAC = 0.74f
private const val CONE_BASE_FRAC = 0.96f
private const val CONE_TIP_FRAC = 1.24f
private const val LABEL_FRAC = 1.34f

internal fun hitTestUniversalGizmo(
    touchX: Float,
    touchY: Float,
    origin: Float3,
    armM: Float,
    coneHitRadiusPx: Float,
    sphereHitRadiusPx: Float,
    arcHitRadiusPx: Float,
    planeEdgeTolerancePx: Float,
    project: (Float3) -> Offset?
): UniversalGizmoHit? {
    val touchPt = Offset(touchX, touchY)
    val candidates = mutableListOf<Pair<UniversalGizmoHit, Float>>()

    // 1. Scale Spheres (clear middle-outer band at 0.74 * armM) & Move Cones (outermost 0.96..1.24 * armM)
    val axisInfos = listOf(
        Triple(UniversalGizmoHandle.MOVE_X, UniversalGizmoHandle.SCALE_X, Float3(1f, 0f, 0f)),
        Triple(UniversalGizmoHandle.MOVE_Y, UniversalGizmoHandle.SCALE_Y, Float3(0f, 1f, 0f)),
        Triple(UniversalGizmoHandle.MOVE_Z, UniversalGizmoHandle.SCALE_Z, Float3(0f, 0f, 1f))
    )
    axisInfos.forEach { (moveHandle, scaleHandle, dir) ->
        var sphereCoreDist = Float.MAX_VALUE
        project(origin + dir * (armM * SPHERE_FRAC))?.let { pt ->
            val d = hypot(touchX - pt.x, touchY - pt.y)
            sphereCoreDist = d
            if (d <= sphereHitRadiusPx) {
                // Prioritize Scale Sphere cleanly over overlapping cone/shaft regions
                val score = if (d <= sphereHitRadiusPx * 0.85f) d - 14f else d - 4f
                candidates.add(UniversalGizmoHit(scaleHandle) to score)
            }
        }
        if (sphereCoreDist > sphereHitRadiusPx * 0.72f) {
            listOf(CONE_BASE_FRAC, (CONE_BASE_FRAC + CONE_TIP_FRAC) * 0.5f, CONE_TIP_FRAC).forEach { frac ->
                project(origin + dir * (armM * frac))?.let { pt ->
                    val d = hypot(touchX - pt.x, touchY - pt.y)
                    if (d <= coneHitRadiusPx) {
                        candidates.add(UniversalGizmoHit(moveHandle) to d)
                    }
                }
            }
            // Inner shaft fallback stops well before the Scale Sphere
            val pStart = project(origin + dir * (armM * 0.12f))
            val pEnd = project(origin + dir * (armM * 0.50f))
            if (pStart != null && pEnd != null) {
                val segDist = pointToSegmentDistance(touchPt, pStart, pEnd)
                if (segDist <= arcHitRadiusPx * 0.75f) {
                    candidates.add(UniversalGizmoHit(moveHandle) to (segDist + 8f))
                }
            }
        }
    }

    // 3. Planar Move Squares (XY, YZ, XZ)
    val planes = listOf(
        Triple(UniversalGizmoHandle.PLANE_XZ, Float3(1f, 0f, 0f), Float3(0f, 0f, 1f)),
        Triple(UniversalGizmoHandle.PLANE_XY, Float3(1f, 0f, 0f), Float3(0f, 1f, 0f)),
        Triple(UniversalGizmoHandle.PLANE_YZ, Float3(0f, 1f, 0f), Float3(0f, 0f, 1f))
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

    // 4. Quarter Rotate Arcs: X (YZ plane), Y (XZ plane), Z (XY plane)
    val arcPlanes = listOf(
        Triple(UniversalGizmoHandle.ROTATE_X, Float3(0f, 1f, 0f), Float3(0f, 0f, 1f)),
        Triple(UniversalGizmoHandle.ROTATE_Y, Float3(1f, 0f, 0f), Float3(0f, 0f, 1f)),
        Triple(UniversalGizmoHandle.ROTATE_Z, Float3(1f, 0f, 0f), Float3(0f, 1f, 0f))
    )
    val steps = 16
    arcPlanes.forEach { (rotHandle, uDir, vDir) ->
        var bestDist = Float.MAX_VALUE
        var bestTx = 1f
        var bestTy = 0f
        for (i in 0 until steps) {
            val a0 = (i.toFloat() / steps) * (PI.toFloat() * 0.5f)
            val a1 = ((i + 1).toFloat() / steps) * (PI.toFloat() * 0.5f)
            val wp0 = origin + uDir * (armM * ARC_MID_FRAC * cos(a0)) + vDir * (armM * ARC_MID_FRAC * sin(a0))
            val wp1 = origin + uDir * (armM * ARC_MID_FRAC * cos(a1)) + vDir * (armM * ARC_MID_FRAC * sin(a1))
            val p0 = project(wp0) ?: continue
            val p1 = project(wp1) ?: continue
            val segDist = pointToSegmentDistance(touchPt, p0, p1)
            if (segDist < bestDist) {
                bestDist = segDist
                val tx = p1.x - p0.x
                val ty = p1.y - p0.y
                val tl = hypot(tx, ty).coerceAtLeast(1f)
                bestTx = tx / tl
                bestTy = ty / tl
            }
        }
        if (bestDist <= arcHitRadiusPx) {
            candidates.add(UniversalGizmoHit(rotHandle, bestTx, bestTy) to bestDist)
        }
    }

    return candidates.minByOrNull { it.second }?.first
}

internal fun DrawScope.drawUniversalTransformGizmo(
    origin: Float3,
    armM: Float,
    activeHandle: UniversalGizmoHandle?,
    textMeasurer: TextMeasurer,
    project: (Float3) -> Offset?
) {
    val centerPx = project(origin) ?: return
    val xNeg = project(origin + Float3(-armM * 0.36f, 0f, 0f))
    val yNeg = project(origin + Float3(0f, -armM * 0.36f, 0f))
    val zNeg = project(origin + Float3(0f, 0f, -armM * 0.36f))

    val xOver = project(origin + Float3(armM * 1.30f, 0f, 0f))
    val yOver = project(origin + Float3(0f, armM * 1.30f, 0f))
    val zOver = project(origin + Float3(0f, 0f, armM * 1.30f))

    // 1. Subtle dashed grey world reference rays (matching Blender universal gizmo)
    val rayDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    listOf(xNeg to xOver, yNeg to yOver, zNeg to zOver).forEach { (startPt, endPt) ->
        if (startPt != null && endPt != null) {
            drawLine(
                color = Color(0xFF9CA3AF).copy(alpha = 0.55f),
                start = startPt,
                end = endPt,
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = rayDash
            )
        }
    }

    // Active infinite axis guide rail when dragging Move/Scale on X/Y/Z
    if (activeHandle != null && (activeHandle.isMove || activeHandle.isScale) && activeHandle.axis != null) {
        val dir = when (activeHandle.axis) {
            StudioArrayAxis.X -> Float3(1f, 0f, 0f)
            StudioArrayAxis.Y -> Float3(0f, 1f, 0f)
            StudioArrayAxis.Z -> Float3(0f, 0f, 1f)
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
                strokeWidth = 2.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
        }
    }

    // 2. Planar Move Squares (XY, YZ, XZ)
    data class PlaneSpec(
        val handle: UniversalGizmoHandle,
        val uDir: Float3,
        val vDir: Float3,
        val uColor: Color,
        val vColor: Color
    )
    listOf(
        PlaneSpec(UniversalGizmoHandle.PLANE_XZ, Float3(1f, 0f, 0f), Float3(0f, 0f, 1f), Color(0xFFEF4444), Color(0xFF2563EB)),
        PlaneSpec(UniversalGizmoHandle.PLANE_XY, Float3(1f, 0f, 0f), Float3(0f, 1f, 0f), Color(0xFFEF4444), Color(0xFF22C55E)),
        PlaneSpec(UniversalGizmoHandle.PLANE_YZ, Float3(0f, 1f, 0f), Float3(0f, 0f, 1f), Color(0xFF22C55E), Color(0xFF2563EB))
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
            // Outer colored L-guides matching screenshot
            val bracketW = if (isActive) 3.dp.toPx() else 2.2.dp.toPx()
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

    // 3. Thick Quarter-Circle Rotation Arc Ribbons (Red X, Green Y, Blue Z)
    data class ArcSpec(
        val handle: UniversalGizmoHandle,
        val uDir: Float3,
        val vDir: Float3,
        val color: Color
    )
    listOf(
        ArcSpec(UniversalGizmoHandle.ROTATE_X, Float3(0f, 1f, 0f), Float3(0f, 0f, 1f), Color(0xFFDC2626)),
        ArcSpec(UniversalGizmoHandle.ROTATE_Y, Float3(1f, 0f, 0f), Float3(0f, 0f, 1f), Color(0xFF22C55E)),
        ArcSpec(UniversalGizmoHandle.ROTATE_Z, Float3(1f, 0f, 0f), Float3(0f, 1f, 0f), Color(0xFF1D4ED8))
    ).forEach { arc ->
        val isActive = activeHandle == arc.handle
        val segs = 18

        // When dragging a rotation arc, show full 360° reference ring lightly
        if (isActive) {
            var prevFull: Offset? = null
            for (i in 0..36) {
                val a = (i.toFloat() / 36f) * (2f * PI.toFloat())
                val wp = origin + arc.uDir * (armM * ARC_MID_FRAC * cos(a)) + arc.vDir * (armM * ARC_MID_FRAC * sin(a))
                val pt = project(wp)
                if (prevFull != null && pt != null) {
                    drawLine(
                        color = arc.color.copy(alpha = 0.45f),
                        start = prevFull,
                        end = pt,
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }
                prevFull = pt
            }
        }

        val innerPts = mutableListOf<Offset>()
        val outerPts = mutableListOf<Offset>()
        val innerR = armM * if (isActive) (ARC_INNER_FRAC - 0.015f) else ARC_INNER_FRAC
        val outerR = armM * if (isActive) (ARC_OUTER_FRAC + 0.02f) else ARC_OUTER_FRAC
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

    // 4. Axes: Shaft + Scale Sphere + Move Cone + Yellow Axis Label
    data class AxisVisual(
        val label: String,
        val dir: Float3,
        val color: Color,
        val moveHandle: UniversalGizmoHandle,
        val scaleHandle: UniversalGizmoHandle
    )
    listOf(
        AxisVisual("X", Float3(1f, 0f, 0f), Color(0xFFEF4444), UniversalGizmoHandle.MOVE_X, UniversalGizmoHandle.SCALE_X),
        AxisVisual("Y", Float3(0f, 1f, 0f), Color(0xFF22C55E), UniversalGizmoHandle.MOVE_Y, UniversalGizmoHandle.SCALE_Y),
        AxisVisual("Z", Float3(0f, 0f, 1f), Color(0xFF2563EB), UniversalGizmoHandle.MOVE_Z, UniversalGizmoHandle.SCALE_Z)
    ).forEach { ax ->
        val shaftStart = project(origin + ax.dir * (armM * 0.06f)) ?: centerPx
        val spherePt = project(origin + ax.dir * (armM * SPHERE_FRAC))
        val coneBasePt = project(origin + ax.dir * (armM * CONE_BASE_FRAC))
        val coneTipPt = project(origin + ax.dir * (armM * CONE_TIP_FRAC))
        val labelPt = project(origin + ax.dir * (armM * LABEL_FRAC))

        val isMoveActive = activeHandle == ax.moveHandle
        val isScaleActive = activeHandle == ax.scaleHandle

        // Shaft
        if (coneBasePt != null) {
            drawLine(
                color = Color.Black.copy(alpha = 0.30f),
                start = shaftStart,
                end = coneBasePt,
                strokeWidth = if (isMoveActive) 6.dp.toPx() else 4.2.dp.toPx()
            )
            drawLine(
                color = if (isMoveActive) Color(0xFFF59E0B) else ax.color,
                start = shaftStart,
                end = coneBasePt,
                strokeWidth = if (isMoveActive) 4.2.dp.toPx() else 2.8.dp.toPx()
            )
        }

        // Scale Sphere (clear gap in front of Move Cone)
        if (spherePt != null) {
            val sphereR = if (isScaleActive) 14.dp.toPx() else 11.dp.toPx()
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
                style = Stroke(width = if (isScaleActive) 2.2.dp.toPx() else 1.2.dp.toPx())
            )
        }

        // Move Cone
        if (coneBasePt != null && coneTipPt != null) {
            val dx = coneTipPt.x - coneBasePt.x
            val dy = coneTipPt.y - coneBasePt.y
            val len = hypot(dx, dy).coerceAtLeast(4f)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val baseHalfW = if (isMoveActive) 10.5.dp.toPx() else 8.2.dp.toPx()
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

        // Yellow X / Y / Z Axis Letter (matching screenshot)
        if (labelPt != null) {
            val shadowMeasured = textMeasurer.measure(
                text = AnnotatedString(ax.label),
                style = TextStyle(
                    color = Color.Black.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            val yellowMeasured = textMeasurer.measure(
                text = AnnotatedString(ax.label),
                style = TextStyle(
                    color = Color(0xFFFACC15),
                    fontSize = 13.sp,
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
        radius = 5.5.dp.toPx(),
        center = centerPx
    )
    drawCircle(
        color = Color(0xFFFDE047),
        radius = 4.dp.toPx(),
        center = centerPx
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
        best = minOf(best, pointToSegmentDistance(p, a, b))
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
