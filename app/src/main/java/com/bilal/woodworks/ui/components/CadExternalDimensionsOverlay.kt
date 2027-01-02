package com.bilal.woodworks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import dev.romainguy.kotlin.math.Float3
import kotlin.math.abs
import kotlin.math.hypot

internal data class CadDimBoxMeters(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val widthX: Float get() = (maxX - minX).coerceAtLeast(0.005f)
    val heightY: Float get() = (maxY - minY).coerceAtLeast(0.005f)
    val depthZ: Float get() = (maxZ - minZ).coerceAtLeast(0.005f)
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
}

internal data class CadPartCalloutItem(
    val part: WoodPart,
    val worldCenter: Float3,
    val halfW: Float,
    val halfH: Float,
    val halfD: Float,
    val isSelected: Boolean,
    val worldCorners: List<Float3> = emptyList()
)

/**
 * AutoCAD / 3ds Max style external engineering dimensioning overlay:
 * - Timber & board textures stay clean (no stickers on faces)
 * - Outer W/H/D witness/extension lines with 45° architectural tick marks
 * - In **3D mode**: ONLY clean outer W/H/D lines are shown (no part pills cluttering the model)
 * - In **2D ortho mode** (Front, Back, Top, Bottom, Left Side, Right Side): visible-only part
 *   callout pills are organized cleanly outside the product on all 4 sides (zero overlay on model)
 */
@Composable
internal fun CadExternalDimensionsOverlay(
    showDimensions: Boolean,
    showAllPartsDimensions: Boolean,
    isOrtho2d: Boolean,
    cameraViewDir: Float3,
    viewportSize: IntSize,
    frameTick: Long,
    dimBox: CadDimBoxMeters?,
    partCallouts: List<CadPartCalloutItem>,
    unitSystem: UnitSystem,
    viewportTheme: ViewportTheme,
    project: (Float3) -> Offset?
) {
    if (!showDimensions || dimBox == null || viewportSize.width <= 20 || viewportSize.height <= 20) return

    val textMeasurer = rememberTextMeasurer()
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()
    val isDark = viewportTheme == ViewportTheme.DARK_STUDIO

    val axisColorX = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
    val axisColorY = if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
    val axisColorZ = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    val pillBg = if (isDark) Color(0xFF0F172A).copy(alpha = 0.88f) else Color(0xFFFAF8F5).copy(alpha = 0.92f)
    val pillTextColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1E293B)
    val calloutLineColor = if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.72f) else Color(0xFF334155).copy(alpha = 0.68f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = frameTick
        val centerPx = project(Float3(dimBox.centerX, dimBox.centerY, dimBox.centerZ)) ?: return@Canvas

        // 8 corners of target bounding box
        val c000 = Float3(dimBox.minX, dimBox.minY, dimBox.minZ)
        val c100 = Float3(dimBox.maxX, dimBox.minY, dimBox.minZ)
        val c110 = Float3(dimBox.maxX, dimBox.maxY, dimBox.minZ)
        val c010 = Float3(dimBox.minX, dimBox.maxY, dimBox.minZ)
        val c001 = Float3(dimBox.minX, dimBox.minY, dimBox.maxZ)
        val c101 = Float3(dimBox.maxX, dimBox.minY, dimBox.maxZ)
        val c111 = Float3(dimBox.maxX, dimBox.maxY, dimBox.maxZ)
        val c011 = Float3(dimBox.minX, dimBox.maxY, dimBox.maxZ)

        val placedPillRects = ArrayList<androidx.compose.ui.geometry.Rect>(12)

        fun pickOutermostEdge(edges: List<Pair<Float3, Float3>>, score: (Offset, Offset) -> Float): Pair<Offset, Offset>? {
            var best: Pair<Offset, Offset>? = null
            var bestScore = Float.NEGATIVE_INFINITY
            for ((a3, b3) in edges) {
                val pA = project(a3) ?: continue
                val pB = project(b3) ?: continue
                if (hypot(pB.x - pA.x, pB.y - pA.y) < 18f) continue
                val s = score(pA, pB)
                if (s > bestScore) {
                    bestScore = s
                    best = pA to pB
                }
            }
            return best
        }

        // 1) Width (X) along lowest visible X-edge on screen (pushes downward/outward)
        val xEdge = pickOutermostEdge(
            listOf(c001 to c101, c000 to c100, c011 to c111, c010 to c110)
        ) { a, b -> (a.y + b.y) * 0.5f }
        if (xEdge != null) {
            val label = "W ${UnitConverter.format(dimBox.widthX * 1000.0, unitSystem)}"
            drawCadExternalDimension(
                pA = xEdge.first,
                pB = xEdge.second,
                boxCenterPx = centerPx,
                preferredOutward = Offset(0f, 1f),
                label = label,
                lineColor = axisColorX,
                pillBg = pillBg,
                pillTextColor = pillTextColor,
                textMeasurer = textMeasurer,
                vpW = vpW,
                vpH = vpH,
                placedRects = placedPillRects
            )
        }

        // 2) Height (Y) along outermost vertical edge horizontally away from center
        val yEdge = pickOutermostEdge(
            listOf(c000 to c010, c100 to c110, c001 to c011, c101 to c111)
        ) { a, b ->
            val midX = (a.x + b.x) * 0.5f
            abs(midX - centerPx.x)
        }
        if (yEdge != null) {
            val midX = (yEdge.first.x + yEdge.second.x) * 0.5f
            val hSign = if (midX >= centerPx.x) 1f else -1f
            val label = "H ${UnitConverter.format(dimBox.heightY * 1000.0, unitSystem)}"
            drawCadExternalDimension(
                pA = yEdge.first,
                pB = yEdge.second,
                boxCenterPx = centerPx,
                preferredOutward = Offset(hSign, 0f),
                label = label,
                lineColor = axisColorY,
                pillBg = pillBg,
                pillTextColor = pillTextColor,
                textMeasurer = textMeasurer,
                vpW = vpW,
                vpH = vpH,
                placedRects = placedPillRects
            )
        }

        // 3) Depth (Z) along outermost bottom depth edge
        val zEdge = pickOutermostEdge(
            listOf(c000 to c001, c100 to c101, c010 to c011, c110 to c111)
        ) { a, b ->
            val midX = (a.x + b.x) * 0.5f
            val midY = (a.y + b.y) * 0.5f
            hypot(midX - centerPx.x, midY - centerPx.y) + (midY - centerPx.y) * 0.45f
        }
        if (zEdge != null) {
            val label = "D ${UnitConverter.format(dimBox.depthZ * 1000.0, unitSystem)}"
            drawCadExternalDimension(
                pA = zEdge.first,
                pB = zEdge.second,
                boxCenterPx = centerPx,
                preferredOutward = Offset(0f, 1f),
                label = label,
                lineColor = axisColorZ,
                pillBg = pillBg,
                pillTextColor = pillTextColor,
                textMeasurer = textMeasurer,
                vpW = vpW,
                vpH = vpH,
                placedRects = placedPillRects
            )
        }

        // 4) Individual part callout pills are shown ONLY in 2D orthographic views
        // (Front, Back, Top, Bottom, Left Side, Right Side) — never floating over the 3D model!
        if (isOrtho2d && showAllPartsDimensions && partCallouts.isNotEmpty()) {
            val vLen = kotlin.math.sqrt(
                cameraViewDir.x * cameraViewDir.x +
                    cameraViewDir.y * cameraViewDir.y +
                    cameraViewDir.z * cameraViewDir.z
            ).coerceAtLeast(1e-5f)
            val vx = cameraViewDir.x / vLen
            val vy = cameraViewDir.y / vLen
            val vz = cameraViewDir.z / vLen

            // Compute product 2D screen bounding rect from the 8 corners of dimBox
            val boxCorners = listOf(c000, c100, c110, c010, c001, c101, c111, c011)
            var pMinX = Float.POSITIVE_INFINITY
            var pMaxX = Float.NEGATIVE_INFINITY
            var pMinY = Float.POSITIVE_INFINITY
            var pMaxY = Float.NEGATIVE_INFINITY
            for (c in boxCorners) {
                val p = project(c) ?: continue
                if (p.x < pMinX) pMinX = p.x
                if (p.x > pMaxX) pMaxX = p.x
                if (p.y < pMinY) pMinY = p.y
                if (p.y > pMaxY) pMaxY = p.y
            }
            if (!pMinX.isFinite() || !pMaxX.isFinite() || !pMinY.isFinite() || !pMaxY.isFinite()) return@Canvas
            val prodRect = Rect(pMinX, pMinY, pMaxX, pMaxY)

            // Project each part's oriented world corners for accurate 2D occlusion culling
            val projectedParts = partCallouts.mapNotNull { item ->
                val corners = if (item.worldCorners.size == 8) {
                    item.worldCorners
                } else {
                    val cx = item.worldCenter.x
                    val cy = item.worldCenter.y
                    val cz = item.worldCenter.z
                    listOf(
                        Float3(cx - item.halfW, cy - item.halfH, cz - item.halfD),
                        Float3(cx + item.halfW, cy - item.halfH, cz - item.halfD),
                        Float3(cx - item.halfW, cy + item.halfH, cz - item.halfD),
                        Float3(cx + item.halfW, cy + item.halfH, cz - item.halfD),
                        Float3(cx - item.halfW, cy - item.halfH, cz + item.halfD),
                        Float3(cx + item.halfW, cy - item.halfH, cz + item.halfD),
                        Float3(cx - item.halfW, cy + item.halfH, cz + item.halfD),
                        Float3(cx + item.halfW, cy + item.halfH, cz + item.halfD)
                    )
                }
                var minX = Float.POSITIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY
                var maxY = Float.NEGATIVE_INFINITY
                var maxDepth = Float.NEGATIVE_INFINITY
                var minDepth = Float.POSITIVE_INFINITY
                var anyProj = false
                for (c in corners) {
                    val p = project(c)
                    if (p != null) {
                        anyProj = true
                        if (p.x < minX) minX = p.x
                        if (p.x > maxX) maxX = p.x
                        if (p.y < minY) minY = p.y
                        if (p.y > maxY) maxY = p.y
                    }
                    val d = c.x * vx + c.y * vy + c.z * vz
                    if (d > maxDepth) maxDepth = d
                    if (d < minDepth) minDepth = d
                }
                if (!anyProj || !minX.isFinite() || !minY.isFinite()) return@mapNotNull null

                val lStr = UnitConverter.format(item.part.lengthMm, unitSystem)
                val wStr = UnitConverter.format(item.part.widthMm, unitSystem)
                val tStr = UnitConverter.format(item.part.thicknessMm, unitSystem)
                val cleanName = item.part.name.trim().ifEmpty { "Part" }.take(16)
                val sRect = Rect(minX, minY, maxX, maxY)
                ProjectedPart2D(
                    id = item.part.id,
                    title = cleanName,
                    dimsText = "$lStr × $wStr × $tStr",
                    isSelected = item.isSelected,
                    screenRect = sRect,
                    frontDepth = maxDepth,
                    backDepth = minDepth,
                    areaScore = (sRect.width * sRect.height).coerceAtLeast(1f)
                )
            }

            val visibleParts = Cad2DCalloutLayoutMath.filterVisibleParts(projectedParts)
            val padH = 6.dp.toPx()
            val padV = 3.dp.toPx()
            val lineGapPx = 1.dp.toPx()
            val titleStyleCache = HashMap<Boolean, TextStyle>(2)
            val dimsStyle = TextStyle(
                color = pillTextColor.copy(alpha = 0.85f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium
            )
            val titleLayoutMap = HashMap<String, androidx.compose.ui.text.TextLayoutResult>(visibleParts.size)
            val dimsLayoutMap = HashMap<String, androidx.compose.ui.text.TextLayoutResult>(visibleParts.size)

            val placedCallouts = Cad2DCalloutLayoutMath.layoutAroundProduct(
                visibleParts = visibleParts,
                prodRect = prodRect,
                viewportW = vpW,
                viewportH = vpH,
                topSafePx = 68.dp.toPx(),
                bottomSafePx = 64.dp.toPx(),
                sidePadPx = 8.dp.toPx(),
                outerClearancePx = 38.dp.toPx(),
                rowGapPx = 4.dp.toPx(),
                colGapPx = 5.dp.toPx()
            ) { part ->
                val tStyle = titleStyleCache.getOrPut(part.isSelected) {
                    TextStyle(
                        color = if (part.isSelected) axisColorZ else pillTextColor,
                        fontSize = 8.5.sp,
                        fontWeight = if (part.isSelected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
                val tRes = textMeasurer.measure(AnnotatedString(part.title), style = tStyle, maxLines = 1)
                val dRes = textMeasurer.measure(AnnotatedString(part.dimsText), style = dimsStyle, maxLines = 1)
                titleLayoutMap[part.id] = tRes
                dimsLayoutMap[part.id] = dRes
                val contentW = maxOf(tRes.size.width, dRes.size.width).toFloat()
                val contentH = tRes.size.height + lineGapPx + dRes.size.height
                CalloutPillSize(
                    widthPx = contentW + padH * 2f,
                    heightPx = contentH + padV * 2f
                )
            }

            // Draw clean orthogonal stepped leader lines first, then crisp pills on top
            val dotRadius = 2.4.dp.toPx()
            val leaderStroke = 1.0.dp.toPx()
            val selLeaderStroke = 1.4.dp.toPx()
            val cornerR = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            for (callout in placedCallouts) {
                val accent = if (callout.part.isSelected) axisColorZ else calloutLineColor
                val strokeW = if (callout.part.isSelected) selLeaderStroke else leaderStroke

                // Orthogonal stepped leader: anchor dot -> elbow -> pill shelf edge
                drawLine(
                    color = accent.copy(alpha = if (callout.part.isSelected) 0.92f else 0.65f),
                    start = callout.anchorPx,
                    end = callout.elbowPx,
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent.copy(alpha = if (callout.part.isSelected) 0.92f else 0.65f),
                    start = callout.elbowPx,
                    end = callout.shelfStartPx,
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = pillBg,
                    radius = dotRadius + 1.dp.toPx(),
                    center = callout.anchorPx
                )
                drawCircle(
                    color = accent,
                    radius = dotRadius,
                    center = callout.anchorPx
                )
            }

            for (callout in placedCallouts) {
                val accent = if (callout.part.isSelected) axisColorZ else calloutLineColor
                val rect = callout.badgeRect
                drawRoundRect(
                    color = pillBg,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = cornerR
                )
                drawRoundRect(
                    color = if (callout.part.isSelected) accent else accent.copy(alpha = 0.50f),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = cornerR,
                    style = Stroke(width = if (callout.part.isSelected) 1.3.dp.toPx() else 0.8.dp.toPx())
                )
                val tRes = titleLayoutMap[callout.part.id]
                val dRes = dimsLayoutMap[callout.part.id]
                if (tRes != null && dRes != null) {
                    val tx = rect.left + padH
                    val ty = rect.top + padV
                    drawText(textLayoutResult = tRes, topLeft = Offset(tx, ty))
                    drawText(
                        textLayoutResult = dRes,
                        topLeft = Offset(tx, ty + tRes.size.height + lineGapPx)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCadExternalDimension(
    pA: Offset,
    pB: Offset,
    boxCenterPx: Offset,
    preferredOutward: Offset,
    label: String,
    lineColor: Color,
    pillBg: Color,
    pillTextColor: Color,
    textMeasurer: TextMeasurer,
    vpW: Float,
    vpH: Float,
    placedRects: MutableList<androidx.compose.ui.geometry.Rect>
) {
    val dx = pB.x - pA.x
    val dy = pB.y - pA.y
    val len = hypot(dx, dy)
    if (len < 16f) return

    val tx = dx / len
    val ty = dy / len
    // Two unit normals perpendicular to edge
    val n1x = -ty
    val n1y = tx
    val n2x = ty
    val n2y = -tx

    val midX = (pA.x + pB.x) * 0.5f
    val midY = (pA.y + pB.y) * 0.5f
    val fromCenterX = midX - boxCenterPx.x
    val fromCenterY = midY - boxCenterPx.y

    val dot1 = n1x * fromCenterX + n1y * fromCenterY
    val dot2 = n2x * fromCenterX + n2y * fromCenterY
    val (nx, ny) = when {
        abs(dot1 - dot2) > 4f -> if (dot1 >= dot2) n1x to n1y else n2x to n2y
        (n1x * preferredOutward.x + n1y * preferredOutward.y) >=
            (n2x * preferredOutward.x + n2y * preferredOutward.y) -> n1x to n1y
        else -> n2x to n2y
    }

    val witnessGap = 5.dp.toPx()
    val dimOffset = 22.dp.toPx()
    val witnessOvershoot = 5.dp.toPx()
    val tickHalf = 4.5.dp.toPx()

    val wAStart = Offset(pA.x + nx * witnessGap, pA.y + ny * witnessGap)
    val wAEnd = Offset(pA.x + nx * (dimOffset + witnessOvershoot), pA.y + ny * (dimOffset + witnessOvershoot))
    val wBStart = Offset(pB.x + nx * witnessGap, pB.y + ny * witnessGap)
    val wBEnd = Offset(pB.x + nx * (dimOffset + witnessOvershoot), pB.y + ny * (dimOffset + witnessOvershoot))

    val dA = Offset(pA.x + nx * dimOffset, pA.y + ny * dimOffset)
    val dB = Offset(pB.x + nx * dimOffset, pB.y + ny * dimOffset)

    val witnessColor = lineColor.copy(alpha = 0.60f)
    val witnessStroke = 0.9.dp.toPx()
    val dimStroke = 1.25.dp.toPx()

    // Extension / witness lines
    drawLine(color = witnessColor, start = wAStart, end = wAEnd, strokeWidth = witnessStroke, cap = StrokeCap.Round)
    drawLine(color = witnessColor, start = wBStart, end = wBEnd, strokeWidth = witnessStroke, cap = StrokeCap.Round)

    // Main dimension line
    drawLine(color = lineColor, start = dA, end = dB, strokeWidth = dimStroke, cap = StrokeCap.Round)

    // 45° Architectural slash ticks at both endpoints
    val invSqrt2 = 0.70710677f
    val tickDx = (tx + nx) * invSqrt2 * tickHalf
    val tickDy = (ty + ny) * invSqrt2 * tickHalf
    drawLine(
        color = lineColor,
        start = Offset(dA.x - tickDx, dA.y - tickDy),
        end = Offset(dA.x + tickDx, dA.y + tickDy),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = lineColor,
        start = Offset(dB.x - tickDx, dB.y - tickDy),
        end = Offset(dB.x + tickDx, dB.y + tickDy),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(color = lineColor, radius = 2.dp.toPx(), center = dA)
    drawCircle(color = lineColor, radius = 2.dp.toPx(), center = dB)

    // Centered crisp numeric capsule badge
    val measured = textMeasurer.measure(
        text = AnnotatedString(label),
        style = TextStyle(
            color = pillTextColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    )
    val padH = 5.5.dp.toPx()
    val padV = 2.dp.toPx()
    val bw = measured.size.width + padH * 2f
    val bh = measured.size.height + padV * 2f

    val dMidX = (dA.x + dB.x) * 0.5f
    val dMidY = (dA.y + dB.y) * 0.5f
    var badgeLeft = (dMidX - bw * 0.5f).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
    var badgeTop = (dMidY - bh * 0.5f).coerceIn(44f, (vpH - bh - 44f).coerceAtLeast(44f))

    // Nudge slightly along outward normal if overlapping an already-placed external pill
    var candidateRect = androidx.compose.ui.geometry.Rect(badgeLeft, badgeTop, badgeLeft + bw, badgeTop + bh)
    if (placedRects.any { it.overlaps(candidateRect) }) {
        badgeLeft = (badgeLeft + nx * (bh + 6f)).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
        badgeTop = (badgeTop + ny * (bh + 6f)).coerceIn(44f, (vpH - bh - 44f).coerceAtLeast(44f))
        candidateRect = androidx.compose.ui.geometry.Rect(badgeLeft, badgeTop, badgeLeft + bw, badgeTop + bh)
    }
    placedRects.add(candidateRect)

    drawRoundRect(
        color = pillBg,
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = lineColor.copy(alpha = 0.65f),
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 0.9.dp.toPx())
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(badgeLeft + padH, badgeTop + padV)
    )
}
