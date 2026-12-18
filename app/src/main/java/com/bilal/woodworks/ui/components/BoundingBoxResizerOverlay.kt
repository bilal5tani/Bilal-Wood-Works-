package com.bilal.woodworks.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.romainguy.kotlin.math.Float3
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

internal enum class ResizerHandleKind {
    FACE,
    EDGE,
    CORNER
}

/**
 * Complete 26-handle 3D Bounding Box Resizer:
 * - 6 Face Centers (1-axis stretch, opposite face anchored)
 * - 12 Edge Midpoints (2-axis stretch, opposite edge anchored)
 * - 8 Corners (3-axis free or proportional stretch, opposite corner anchored)
 */
internal enum class BoundingBoxResizerHandle(
    val label: String,
    val sx: Int, // -1 = minX, 0 = midX, +1 = maxX
    val sy: Int, // -1 = minY, 0 = midY, +1 = maxY
    val sz: Int, // -1 = minZ, 0 = midZ, +1 = maxZ
    val kind: ResizerHandleKind,
    val color: Color
) {
    // 6 Face Centers
    FACE_LEFT("Left -X", -1, 0, 0, ResizerHandleKind.FACE, Color(0xFFEF4444)),
    FACE_RIGHT("Right +X", 1, 0, 0, ResizerHandleKind.FACE, Color(0xFFEF4444)),
    FACE_BOTTOM("Bottom -Y", 0, -1, 0, ResizerHandleKind.FACE, Color(0xFF16A34A)),
    FACE_TOP("Top +Y", 0, 1, 0, ResizerHandleKind.FACE, Color(0xFF16A34A)),
    FACE_BACK("Back -Z", 0, 0, -1, ResizerHandleKind.FACE, Color(0xFF2563EB)),
    FACE_FRONT("Front +Z", 0, 0, 1, ResizerHandleKind.FACE, Color(0xFF2563EB)),

    // 12 Edge Midpoints
    EDGE_LEFT_BOTTOM("Edge -X/-Y", -1, -1, 0, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_RIGHT_BOTTOM("Edge +X/-Y", 1, -1, 0, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_LEFT_TOP("Edge -X/+Y", -1, 1, 0, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_RIGHT_TOP("Edge +X/+Y", 1, 1, 0, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),

    EDGE_LEFT_BACK("Edge -X/-Z", -1, 0, -1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_RIGHT_BACK("Edge +X/-Z", 1, 0, -1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_LEFT_FRONT("Edge -X/+Z", -1, 0, 1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_RIGHT_FRONT("Edge +X/+Z", 1, 0, 1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),

    EDGE_BOTTOM_BACK("Edge -Y/-Z", 0, -1, -1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_TOP_BACK("Edge +Y/-Z", 0, 1, -1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_BOTTOM_FRONT("Edge -Y/+Z", 0, -1, 1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),
    EDGE_TOP_FRONT("Edge +Y/+Z", 0, 1, 1, ResizerHandleKind.EDGE, Color(0xFF0EA5E9)),

    // 8 Corners
    CORNER_LBF("Corner -X/-Y/+Z", -1, -1, 1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_RBF("Corner +X/-Y/+Z", 1, -1, 1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_LTF("Corner -X/+Y/+Z", -1, 1, 1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_RTF("Corner +X/+Y/+Z", 1, 1, 1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_LBB("Corner -X/-Y/-Z", -1, -1, -1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_RBB("Corner +X/-Y/-Z", 1, -1, -1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_LTB("Corner -X/+Y/-Z", -1, 1, -1, ResizerHandleKind.CORNER, Color(0xFFF59E0B)),
    CORNER_RTB("Corner +X/+Y/-Z", 1, 1, -1, ResizerHandleKind.CORNER, Color(0xFFF59E0B));

    val dragsX: Boolean get() = sx != 0
    val dragsY: Boolean get() = sy != 0
    val dragsZ: Boolean get() = sz != 0

    fun worldPosition(
        minX: Float, maxX: Float,
        minY: Float, maxY: Float,
        minZ: Float, maxZ: Float
    ): Float3 {
        val x = when (sx) {
            -1 -> minX
            1 -> maxX
            else -> (minX + maxX) * 0.5f
        }
        val y = when (sy) {
            -1 -> minY
            1 -> maxY
            else -> (minY + maxY) * 0.5f
        }
        val z = when (sz) {
            -1 -> minZ
            1 -> maxZ
            else -> (minZ + maxZ) * 0.5f
        }
        return Float3(x, y, z)
    }
}

internal fun hitTestBoundingBoxResizer(
    touchX: Float,
    touchY: Float,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
    minZ: Float,
    maxZ: Float,
    cameraEye: Float3,
    hitRadiusPx: Float,
    project: (Float3) -> Offset?
): BoundingBoxResizerHandle? {
    val boxCenter = Float3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
    val toCam = cameraEye - boxCenter

    data class HitCandidate(
        val handle: BoundingBoxResizerHandle,
        val screenDist: Float,
        val isFrontFacing: Boolean,
        val eyeDistSq: Float
    )

    val candidates = BoundingBoxResizerHandle.entries.mapNotNull { h ->
        val wp = h.worldPosition(minX, maxX, minY, maxY, minZ, maxZ)
        val pt = project(wp) ?: return@mapNotNull null
        val dist = hypot(touchX - pt.x, touchY - pt.y)
        if (dist > hitRadiusPx) return@mapNotNull null
        val nDot = h.sx * toCam.x + h.sy * toCam.y + h.sz * toCam.z
        val eyeDiff = cameraEye - wp
        val eyeDistSq = eyeDiff.x * eyeDiff.x + eyeDiff.y * eyeDiff.y + eyeDiff.z * eyeDiff.z
        HitCandidate(h, dist, nDot >= -0.05f, eyeDistSq)
    }
    if (candidates.isEmpty()) return null

    // Prioritize front-facing handles & closer screen hits; corners/faces win ties cleanly over overlapped midpoints
    return candidates.minWithOrNull(
        compareBy<HitCandidate> { if (it.isFrontFacing) 0 else 1 }
            .thenBy { it.screenDist }
            .thenBy { it.eyeDistSq }
    )?.handle
}

/**
 * Projects 2D screen drag `(totalDx, totalDy)` onto the active 1, 2, or 3 local world axes
 * of the grabbed BoundingBoxResizerHandle via regularized normal equations (Damped Least Squares),
 * ensuring opposite faces/edges/corners remain strictly anchored!
 */
internal fun computeBoundingBoxResizerDeltaM(
    handle: BoundingBoxResizerHandle,
    totalDx: Float,
    totalDy: Float,
    p0: Offset?,
    pxEnd: Offset?,
    pyEnd: Offset?,
    pzEnd: Offset?,
    stepWorld: Float = 0.25f,
    uniformProportional: Boolean = false
): Float3 {
    if (p0 == null) return Float3(0f, 0f, 0f)

    // Uniform proportional corner drag projects onto the outward corner diagonal in screen space
    if (uniformProportional && handle.kind == ResizerHandleKind.CORNER &&
        pxEnd != null && pyEnd != null && pzEnd != null
    ) {
        val ux = (pxEnd.x - p0.x) * handle.sx
        val uy = (pxEnd.y - p0.y) * handle.sx
        val vx = (pyEnd.x - p0.x) * handle.sy
        val vy = (pyEnd.y - p0.y) * handle.sy
        val wx = (pzEnd.x - p0.x) * handle.sz
        val wy = (pzEnd.y - p0.y) * handle.sz
        val diagX = ux + vx + wx
        val diagY = uy + vy + wy
        val diagLen = hypot(diagX, diagY)
        if (diagLen > 4f) {
            val proj = (totalDx * diagX + totalDy * diagY) / (diagLen * diagLen) * stepWorld
            return Float3(proj * handle.sx, proj * handle.sy, proj * handle.sz)
        }
        return Float3(0f, 0f, 0f)
    }

    val activeAxes = buildList<Pair<Int, Offset>> {
        if (handle.sx != 0 && pxEnd != null) add(0 to Offset(pxEnd.x - p0.x, pxEnd.y - p0.y))
        if (handle.sy != 0 && pyEnd != null) add(1 to Offset(pyEnd.x - p0.x, pyEnd.y - p0.y))
        if (handle.sz != 0 && pzEnd != null) add(2 to Offset(pzEnd.x - p0.x, pzEnd.y - p0.y))
    }
    if (activeAxes.isEmpty()) return Float3(0f, 0f, 0f)

    val lambda = 16f
    val out = floatArrayOf(0f, 0f, 0f)

    when (activeAxes.size) {
        1 -> {
            val (axisIdx, v) = activeAxes[0]
            val n2 = v.x * v.x + v.y * v.y
            if (n2 > 16f) {
                out[axisIdx] = ((totalDx * v.x + totalDy * v.y) / n2) * stepWorld
            }
        }
        2 -> {
            val (i0, v0) = activeAxes[0]
            val (i1, v1) = activeAxes[1]
            val a00 = v0.x * v0.x + v0.y * v0.y + lambda
            val a01 = v0.x * v1.x + v0.y * v1.y
            val a11 = v1.x * v1.x + v1.y * v1.y + lambda
            val b0 = v0.x * totalDx + v0.y * totalDy
            val b1 = v1.x * totalDx + v1.y * totalDy
            val det = a00 * a11 - a01 * a01
            if (abs(det) > 1e-4f) {
                out[i0] = ((b0 * a11 - b1 * a01) / det) * stepWorld
                out[i1] = ((a00 * b1 - a01 * b0) / det) * stepWorld
            }
        }
        else -> {
            val (i0, v0) = activeAxes[0]
            val (i1, v1) = activeAxes[1]
            val (i2, v2) = activeAxes[2]
            val m00 = v0.x * v0.x + v0.y * v0.y + lambda
            val m01 = v0.x * v1.x + v0.y * v1.y
            val m02 = v0.x * v2.x + v0.y * v2.y
            val m11 = v1.x * v1.x + v1.y * v1.y + lambda
            val m12 = v1.x * v2.x + v1.y * v2.y
            val m22 = v2.x * v2.x + v2.y * v2.y + lambda
            val b0 = v0.x * totalDx + v0.y * totalDy
            val b1 = v1.x * totalDx + v1.y * totalDy
            val b2 = v2.x * totalDx + v2.y * totalDy

            val c00 = m11 * m22 - m12 * m12
            val c01 = m02 * m12 - m01 * m22
            val c02 = m01 * m12 - m02 * m11
            val c11 = m00 * m22 - m02 * m02
            val c12 = m02 * m01 - m00 * m12
            val c22 = m00 * m11 - m01 * m01
            val det = m00 * c00 + m01 * c01 + m02 * c02
            if (abs(det) > 1e-4f) {
                out[i0] = ((b0 * c00 + b1 * c01 + b2 * c02) / det) * stepWorld
                out[i1] = ((b0 * c01 + b1 * c11 + b2 * c12) / det) * stepWorld
                out[i2] = ((b0 * c02 + b1 * c12 + b2 * c22) / det) * stepWorld
            }
        }
    }
    return Float3(out[0], out[1], out[2])
}

internal fun applyBoundingBoxResizerDeltaM(
    startMinX: Float,
    startMaxX: Float,
    startMinY: Float,
    startMaxY: Float,
    startMinZ: Float,
    startMaxZ: Float,
    handle: BoundingBoxResizerHandle,
    deltaM: Float3,
    minSizeM: Float,
    uniformProportional: Boolean = false
): FloatArray {
    var minX = startMinX
    var maxX = startMaxX
    var minY = startMinY
    var maxY = startMaxY
    var minZ = startMinZ
    var maxZ = startMaxZ

    if (handle.sx < 0) {
        minX = (startMinX + deltaM.x).coerceAtMost(startMaxX - minSizeM)
    } else if (handle.sx > 0) {
        maxX = (startMaxX + deltaM.x).coerceAtLeast(startMinX + minSizeM)
    }

    if (handle.sy < 0) {
        minY = (startMinY + deltaM.y).coerceIn(0f, startMaxY - minSizeM)
    } else if (handle.sy > 0) {
        maxY = (startMaxY + deltaM.y).coerceAtLeast(startMinY + minSizeM)
    }

    if (handle.sz < 0) {
        minZ = (startMinZ + deltaM.z).coerceAtMost(startMaxZ - minSizeM)
    } else if (handle.sz > 0) {
        maxZ = (startMaxZ + deltaM.z).coerceAtLeast(startMinZ + minSizeM)
    }

    if (uniformProportional && handle.kind == ResizerHandleKind.CORNER) {
        val baseW = (startMaxX - startMinX).coerceAtLeast(minSizeM)
        val baseH = (startMaxY - startMinY).coerceAtLeast(minSizeM)
        val baseD = (startMaxZ - startMinZ).coerceAtLeast(minSizeM)
        val sx = (maxX - minX) / baseW
        val sy = (maxY - minY) / baseH
        val sz = (maxZ - minZ) / baseD
        val minUniformScale = minSizeM / min(baseW, min(baseH, baseD))
        val uScale = max(minUniformScale, (sx + sy + sz) / 3f)
        val newW = baseW * uScale
        val newH = baseH * uScale
        val newD = baseD * uScale
        if (handle.sx < 0) minX = startMaxX - newW else maxX = startMinX + newW
        if (handle.sy < 0) {
            minY = (startMaxY - newH).coerceAtLeast(0f)
            maxY = minY + newH
        } else {
            maxY = startMinY + newH
        }
        if (handle.sz < 0) minZ = startMaxZ - newD else maxZ = startMinZ + newD
    }

    return floatArrayOf(minX, maxX, minY, maxY, minZ, maxZ)
}

internal fun DrawScope.drawBoundingBoxResizer(
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
    minZ: Float,
    maxZ: Float,
    cameraEye: Float3,
    activeHandle: BoundingBoxResizerHandle?,
    project: (Float3) -> Offset?
) {
    val corners = listOf(
        Float3(minX, minY, minZ),
        Float3(maxX, minY, minZ),
        Float3(maxX, maxY, minZ),
        Float3(minX, maxY, minZ),
        Float3(minX, minY, maxZ),
        Float3(maxX, minY, maxZ),
        Float3(maxX, maxY, maxZ),
        Float3(minX, maxY, maxZ)
    ).map(project)

    val edgePairs = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    val boxColor = if (activeHandle != null) Color(0xFFE8A33D) else Color(0xFF0284C7)
    val dashEffect = if (activeHandle != null) null else PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

    // 1. Wireframe bounding box
    edgePairs.forEach { (i, j) ->
        val a = corners.getOrNull(i)
        val b = corners.getOrNull(j)
        if (a != null && b != null) {
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = a,
                end = b,
                strokeWidth = if (activeHandle != null) 3.8f else 2.6f,
                pathEffect = dashEffect
            )
            drawLine(
                color = boxColor,
                start = a,
                end = b,
                strokeWidth = if (activeHandle != null) 2.4f else 1.7f,
                pathEffect = dashEffect
            )
        }
    }

    // 2. Sort handles back-to-front so front handles cleanly draw above back handles
    val boxCenter = Float3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
    val toCam = cameraEye - boxCenter

    val sortedHandles = BoundingBoxResizerHandle.entries
        .mapNotNull { h ->
            val wp = h.worldPosition(minX, maxX, minY, maxY, minZ, maxZ)
            val pt = project(wp) ?: return@mapNotNull null
            val nDot = h.sx * toCam.x + h.sy * toCam.y + h.sz * toCam.z
            val ed = cameraEye - wp
            val distSq = ed.x * ed.x + ed.y * ed.y + ed.z * ed.z
            Triple(h, pt, Pair(nDot >= -0.05f, distSq))
        }
        .sortedByDescending { it.third.second }

    sortedHandles.forEach { (handle, pt, vis) ->
        val isFront = vis.first
        val isActive = handle == activeHandle
        val alpha = when {
            isActive -> 1f
            isFront -> 0.96f
            else -> 0.42f
        }
        when (handle.kind) {
            ResizerHandleKind.CORNER -> {
                val r = if (isActive) 11.dp.toPx() else 7.5.dp.toPx()
                drawCircle(color = Color.White.copy(alpha = alpha), radius = r + 2.dp.toPx(), center = pt)
                drawCircle(color = handle.color.copy(alpha = alpha), radius = r, center = pt)
                drawCircle(color = Color(0xFF1F2937).copy(alpha = alpha), radius = r * 0.34f, center = pt)
            }
            ResizerHandleKind.EDGE -> {
                val half = if (isActive) 9.dp.toPx() else 6.2.dp.toPx()
                val diamond = Path().apply {
                    moveTo(pt.x, pt.y - half - 1.5.dp.toPx())
                    lineTo(pt.x + half + 1.5.dp.toPx(), pt.y)
                    lineTo(pt.x, pt.y + half + 1.5.dp.toPx())
                    lineTo(pt.x - half - 1.5.dp.toPx(), pt.y)
                    close()
                }
                drawPath(diamond, color = Color.White.copy(alpha = alpha))
                val inner = Path().apply {
                    moveTo(pt.x, pt.y - half)
                    lineTo(pt.x + half, pt.y)
                    lineTo(pt.x, pt.y + half)
                    lineTo(pt.x - half, pt.y)
                    close()
                }
                drawPath(inner, color = handle.color.copy(alpha = alpha))
            }
            ResizerHandleKind.FACE -> {
                val s = if (isActive) 22.dp.toPx() else 16.dp.toPx()
                val cr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(pt.x - s * 0.5f - 1.8.dp.toPx(), pt.y - s * 0.5f - 1.8.dp.toPx()),
                    size = Size(s + 3.6.dp.toPx(), s + 3.6.dp.toPx()),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = handle.color.copy(alpha = alpha),
                    topLeft = Offset(pt.x - s * 0.5f, pt.y - s * 0.5f),
                    size = Size(s, s),
                    cornerRadius = cr
                )
                drawCircle(color = Color.White.copy(alpha = alpha), radius = s * 0.18f, center = pt)
            }
        }
    }
}
