package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class JoineryBlueprintAxis {
    FRONT,
    TOP,
    SIDE
}

private data class ProjectedRect(
    val left: Double,
    val right: Double,
    val bottom: Double,
    val top: Double
) {
    val cx: Double get() = (left + right) * 0.5
    val cy: Double get() = (bottom + top) * 0.5
    val w: Double get() = (right - left).coerceAtLeast(1.0)
    val h: Double get() = (top - bottom).coerceAtLeast(1.0)
}

internal fun recommendJoineryBlueprintAxis(
    parts: List<WoodPart>,
    joints: List<FrameChoolJoint>
): JoineryBlueprintAxis {
    if (parts.isEmpty()) return JoineryBlueprintAxis.FRONT
    val box = FreeDesignEngine.computeGroupBoundingBoxMm(parts)?.second ?: return JoineryBlueprintAxis.FRONT
    val xyArea = box.widthX * box.heightY
    val xzArea = box.widthX * box.depthZ
    val zyArea = box.depthZ * box.heightY
    val jointXSpread = joints.map { it.centerMm.x }.let { if (it.size >= 2) (it.max() - it.min()) else 0.0 }
    val jointYSpread = joints.map { it.centerMm.y }.let { if (it.size >= 2) (it.max() - it.min()) else 0.0 }
    val jointZSpread = joints.map { it.centerMm.z }.let { if (it.size >= 2) (it.max() - it.min()) else 0.0 }
    val frontScore = xyArea + jointXSpread * jointYSpread * 2.0
    val topScore = xzArea + jointXSpread * jointZSpread * 2.0
    val sideScore = zyArea + jointZSpread * jointYSpread * 2.0
    return when {
        frontScore >= topScore && frontScore >= sideScore -> JoineryBlueprintAxis.FRONT
        topScore >= sideScore -> JoineryBlueprintAxis.TOP
        else -> JoineryBlueprintAxis.SIDE
    }
}

private fun projectBox(
    cx: Double,
    cy: Double,
    cz: Double,
    sx: Double,
    sy: Double,
    sz: Double,
    axis: JoineryBlueprintAxis
): ProjectedRect {
    return when (axis) {
        JoineryBlueprintAxis.FRONT -> ProjectedRect(
            left = cx - sx * 0.5,
            right = cx + sx * 0.5,
            bottom = cy - sy * 0.5,
            top = cy + sy * 0.5
        )
        JoineryBlueprintAxis.TOP -> ProjectedRect(
            left = cx - sx * 0.5,
            right = cx + sx * 0.5,
            bottom = cz - sz * 0.5,
            top = cz + sz * 0.5
        )
        JoineryBlueprintAxis.SIDE -> ProjectedRect(
            left = cz - sz * 0.5,
            right = cz + sz * 0.5,
            bottom = cy - sy * 0.5,
            top = cy + sy * 0.5
        )
    }
}

@Composable
fun JoineryBlueprint2D(
    parts: List<WoodPart>,
    selectedPartIds: Set<String>,
    joints: List<FrameChoolJoint>,
    activeUnit: UnitSystem,
    selectedJointId: String? = null,
    axis: JoineryBlueprintAxis? = null,
    onAxisChange: ((JoineryBlueprintAxis) -> Unit)? = null,
    onJointTap: (FrameChoolJoint) -> Unit = {},
    enableZoomPan: Boolean = false,
    canvasHeight: Dp = 190.dp,
    modifier: Modifier = Modifier
) {
    val defaultAxis = remember(parts, joints) { recommendJoineryBlueprintAxis(parts, joints) }
    var internalAxis by remember(defaultAxis) { mutableStateOf(defaultAxis) }
    val activeAxis = axis ?: internalAxis
    val setAxis: (JoineryBlueprintAxis) -> Unit = { next ->
        internalAxis = next
        onAxisChange?.invoke(next)
    }

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasPxSize by remember { mutableStateOf(IntSize.Zero) }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 26.dp.toPx() }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    val neighborFill = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
    val neighborStroke = MaterialTheme.colorScheme.outline.copy(alpha = 0.60f)
    val selectedFill = primaryColor.copy(alpha = 0.14f)
    val jointAmber = Color(0xFFD97706)
    val jointHighlight = Color(0xFFEA580C)
    val dimTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val badgeBgColor = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    val partRects = remember(parts, activeAxis) {
        parts.map { p ->
            val d = FreeDesignEngine.resolveBoundingDimsMm(p)
            p to projectBox(p.positionMm.x, p.positionMm.y, p.positionMm.z, d.widthX, d.heightY, d.depthZ, activeAxis)
        }
    }
    val jointRects = remember(joints, activeAxis) {
        joints.mapIndexed { index, j ->
            Triple(
                index + 1,
                j,
                projectBox(j.centerMm.x, j.centerMm.y, j.centerMm.z, j.sizeMm.x, j.sizeMm.y, j.sizeMm.z, activeAxis)
            )
        }
    }

    val worldBounds = remember(partRects, jointRects) {
        var minU = Double.POSITIVE_INFINITY
        var maxU = Double.NEGATIVE_INFINITY
        var minV = Double.POSITIVE_INFINITY
        var maxV = Double.NEGATIVE_INFINITY
        partRects.forEach { (_, r) ->
            minU = min(minU, r.left)
            maxU = max(maxU, r.right)
            minV = min(minV, r.bottom)
            maxV = max(maxV, r.top)
        }
        jointRects.forEach { (_, _, r) ->
            minU = min(minU, r.left)
            maxU = max(maxU, r.right)
            minV = min(minV, r.bottom)
            maxV = max(maxV, r.top)
        }
        if (!minU.isFinite()) ProjectedRect(0.0, 100.0, 0.0, 100.0)
        else ProjectedRect(minU, maxU, minV, maxV)
    }

    val overallWLabel = remember(worldBounds, activeUnit) { UnitConverter.format(worldBounds.w, activeUnit) }
    val overallHLabel = remember(worldBounds, activeUnit) { UnitConverter.format(worldBounds.h, activeUnit) }

    val computeTransform: (Float, Float) -> Pair<Float, Offset> = { viewW, viewH ->
        val padLeft = with(density) { 44.dp.toPx() }
        val padRight = with(density) { 20.dp.toPx() }
        val padTop = with(density) { 28.dp.toPx() }
        val padBottom = with(density) { 26.dp.toPx() }
        val availW = (viewW - padLeft - padRight).coerceAtLeast(40f)
        val availH = (viewH - padTop - padBottom).coerceAtLeast(40f)
        val scale = min(availW / worldBounds.w.toFloat(), availH / worldBounds.h.toFloat())
            .coerceAtLeast(0.01f) * zoom
        val drawW = worldBounds.w.toFloat() * scale
        val drawH = worldBounds.h.toFloat() * scale
        val originX = padLeft + (availW - drawW) * 0.5f + pan.x
        val originY = padTop + (availH - drawH) * 0.5f + pan.y
        scale to Offset(originX, originY)
    }

    val worldToScreen: (Double, Double, Float, Offset) -> Offset = { u, v, scale, origin ->
        val sx = origin.x + (u - worldBounds.left).toFloat() * scale
        // Flip vertical axis for FRONT and SIDE so +Y points upward; TOP keeps +Z downward
        val sy = if (activeAxis == JoineryBlueprintAxis.TOP) {
            origin.y + (v - worldBounds.bottom).toFloat() * scale
        } else {
            origin.y + (worldBounds.top - v).toFloat() * scale
        }
        Offset(sx, sy)
    }

    val currentJointRects by rememberUpdatedState(jointRects)
    val currentOnJointTap by rememberUpdatedState(onJointTap)
    val currentZoom by rememberUpdatedState(zoom)
    val currentPan by rememberUpdatedState(pan)
    val currentActiveAxis by rememberUpdatedState(activeAxis)
    val currentWorldBounds by rememberUpdatedState(worldBounds)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // View switcher row + legend / reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                JoineryBlueprintAxis.FRONT to R.string.joinery_blueprint_view_front,
                JoineryBlueprintAxis.TOP to R.string.joinery_blueprint_view_top,
                JoineryBlueprintAxis.SIDE to R.string.joinery_blueprint_view_side
            ).forEach { (viewAxis, labelRes) ->
                val isSelected = activeAxis == viewAxis
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        setAxis(viewAxis)
                        zoom = 1f
                        pan = Offset.Zero
                    },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("joinery_blueprint_axis_${viewAxis.name.lowercase()}")
                )
            }

            if (enableZoomPan && (zoom > 1.02f || pan != Offset.Zero)) {
                AssistChip(
                    onClick = {
                        zoom = 1f
                        pan = Offset.Zero
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.joinery_blueprint_reset_zoom),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("joinery_blueprint_reset_zoom_btn")
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surfaceBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight)
                .clip(RoundedCornerShape(14.dp))
                .onSizeChanged { canvasPxSize = it }
                .pointerInput(enableZoomPan) {
                    if (enableZoomPan) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            val newZoom = (zoom * zoomChange).coerceIn(1f, 4f)
                            zoom = newZoom
                            pan = if (newZoom > 1.01f) {
                                Offset(
                                    (pan.x + panChange.x).coerceIn(-600f, 600f),
                                    (pan.y + panChange.y).coerceIn(-600f, 600f)
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                }
                .pointerInput(parts, joints, activeAxis) {
                    detectTapGestures { tapOffset ->
                        val vw = canvasPxSize.width.toFloat().coerceAtLeast(1f)
                        val vh = canvasPxSize.height.toFloat().coerceAtLeast(1f)
                        val padLeft = with(density) { 44.dp.toPx() }
                        val padRight = with(density) { 20.dp.toPx() }
                        val padTop = with(density) { 28.dp.toPx() }
                        val padBottom = with(density) { 26.dp.toPx() }
                        val availW = (vw - padLeft - padRight).coerceAtLeast(40f)
                        val availH = (vh - padTop - padBottom).coerceAtLeast(40f)
                        val wb = currentWorldBounds
                        val scale = min(availW / wb.w.toFloat(), availH / wb.h.toFloat())
                            .coerceAtLeast(0.01f) * currentZoom
                        val drawW = wb.w.toFloat() * scale
                        val drawH = wb.h.toFloat() * scale
                        val originX = padLeft + (availW - drawW) * 0.5f + currentPan.x
                        val originY = padTop + (availH - drawH) * 0.5f + currentPan.y

                        var bestJoint: FrameChoolJoint? = null
                        var bestDist = hitRadiusPx
                        currentJointRects.forEach { (_, joint, rect) ->
                            val sx = originX + (rect.cx - wb.left).toFloat() * scale
                            val sy = if (currentActiveAxis == JoineryBlueprintAxis.TOP) {
                                originY + (rect.cy - wb.bottom).toFloat() * scale
                            } else {
                                originY + (wb.top - rect.cy).toFloat() * scale
                            }
                            val dist = hypot(tapOffset.x - sx, tapOffset.y - sy)
                            if (dist < bestDist) {
                                bestDist = dist
                                bestJoint = joint
                            }
                        }
                        bestJoint?.let { currentOnJointTap(it) }
                    }
                }
                .testTag("joinery_blueprint_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val (scale, origin) = computeTransform(size.width, size.height)

                // Subtle blueprint graph grid
                val gridStep = with(density) { 22.dp.toPx() }
                var gx = gridStep
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 0.8f)
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 0.8f)
                    gy += gridStep
                }

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val partStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = labelTextColor)
                val dimStyle = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = dimTextColor)
                val badgeStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = onPrimaryColor)
                val calloutStyle = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = jointHighlight)

                // 1. Draw neighbor parts first, then selected parts on top
                val sortedParts = partRects.sortedBy { if (it.first.id in selectedPartIds) 1 else 0 }
                sortedParts.forEach { (part, rect) ->
                    val isSelected = part.id in selectedPartIds
                    val p1 = worldToScreen(rect.left, rect.top, scale, origin)
                    val p2 = worldToScreen(rect.right, rect.bottom, scale, origin)
                    val left = min(p1.x, p2.x)
                    val top = min(p1.y, p2.y)
                    val width = (max(p1.x, p2.x) - left).coerceAtLeast(3f)
                    val height = (max(p1.y, p2.y) - top).coerceAtLeast(3f)

                    drawRoundRect(
                        color = if (isSelected) selectedFill else neighborFill,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = if (isSelected) primaryColor else neighborStroke,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(
                            width = if (isSelected) 2.2f else 1.2f,
                            pathEffect = if (isSelected) null else dashEffect
                        )
                    )

                    // Draw part name inside rectangle if there is room
                    if (width > 42f && height > 18f) {
                        val shortName = part.name.take(12)
                        val measured = textMeasurer.measure(shortName, partStyle)
                        if (measured.size.width <= width - 6f && measured.size.height <= height - 4f) {
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(
                                    left + (width - measured.size.width) * 0.5f,
                                    top + (height - measured.size.height) * 0.5f
                                )
                            )
                        }
                    }
                }

                // 2. Draw overall bounding dimension lines (W on bottom, H/D on left)
                val bMin = worldToScreen(worldBounds.left, worldBounds.bottom, scale, origin)
                val bMax = worldToScreen(worldBounds.right, worldBounds.top, scale, origin)
                val boxLeft = min(bMin.x, bMax.x)
                val boxRight = max(bMin.x, bMax.x)
                val boxTop = min(bMin.y, bMax.y)
                val boxBottom = max(bMin.y, bMax.y)

                val dimY = (boxBottom + with(density) { 12.dp.toPx() }).coerceAtMost(size.height - 10f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(boxLeft, dimY), Offset(boxRight, dimY), strokeWidth = 1.2f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(boxLeft, dimY - 4f), Offset(boxLeft, dimY + 4f), strokeWidth = 1.2f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(boxRight, dimY - 4f), Offset(boxRight, dimY + 4f), strokeWidth = 1.2f)
                val wMeasured = textMeasurer.measure(overallWLabel, dimStyle)
                val wTextX = ((boxLeft + boxRight - wMeasured.size.width) * 0.5f).coerceIn(4f, (size.width - wMeasured.size.width - 4f).coerceAtLeast(4f))
                drawRect(
                    color = surfaceBg.copy(alpha = 0.92f),
                    topLeft = Offset(wTextX - 3f, dimY - wMeasured.size.height * 0.5f),
                    size = Size(wMeasured.size.width + 6f, wMeasured.size.height.toFloat())
                )
                drawText(wMeasured, topLeft = Offset(wTextX, dimY - wMeasured.size.height * 0.5f))

                val dimX = (boxLeft - with(density) { 12.dp.toPx() }).coerceAtLeast(18f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(dimX, boxTop), Offset(dimX, boxBottom), strokeWidth = 1.2f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(dimX - 4f, boxTop), Offset(dimX + 4f, boxTop), strokeWidth = 1.2f)
                drawLine(dimTextColor.copy(alpha = 0.7f), Offset(dimX - 4f, boxBottom), Offset(dimX + 4f, boxBottom), strokeWidth = 1.2f)
                val hMeasured = textMeasurer.measure(overallHLabel, dimStyle)
                val hTextX = (dimX - hMeasured.size.width * 0.5f).coerceIn(2f, (size.width - hMeasured.size.width - 2f).coerceAtLeast(2f))
                val hTextY = ((boxTop + boxBottom - hMeasured.size.height) * 0.5f).coerceIn(4f, (size.height - hMeasured.size.height - 4f).coerceAtLeast(4f))
                drawRect(
                    color = surfaceBg.copy(alpha = 0.92f),
                    topLeft = Offset(hTextX - 2f, hTextY - 1f),
                    size = Size(hMeasured.size.width + 4f, hMeasured.size.height + 2f)
                )
                drawText(hMeasured, topLeft = Offset(hTextX, hTextY))

                // 3. Draw Joint zones + numbered markers (J1, J2...) + chool depth dimension
                jointRects.forEach { (num, joint, rect) ->
                    val isSelectedJoint = joint.id == selectedJointId
                    val jColor = if (isSelectedJoint) jointHighlight else jointAmber
                    val j1 = worldToScreen(rect.left, rect.top, scale, origin)
                    val j2 = worldToScreen(rect.right, rect.bottom, scale, origin)
                    val jl = min(j1.x, j2.x)
                    val jt = min(j1.y, j2.y)
                    val jw = (max(j1.x, j2.x) - jl).coerceAtLeast(8f)
                    val jh = (max(j1.y, j2.y) - jt).coerceAtLeast(8f)

                    drawRoundRect(
                        color = jColor.copy(alpha = if (isSelectedJoint) 0.45f else 0.30f),
                        topLeft = Offset(jl, jt),
                        size = Size(jw, jh),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = jColor,
                        topLeft = Offset(jl, jt),
                        size = Size(jw, jh),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(width = if (isSelectedJoint) 2.5f else 1.5f)
                    )

                    val center = Offset((jl + jw * 0.5f), (jt + jh * 0.5f))
                    val badgeRadius = if (isSelectedJoint) 13.dp.toPx() else 10.5.dp.toPx()
                    drawCircle(color = badgeBgColor, radius = badgeRadius + 2f, center = center)
                    drawCircle(color = jColor, radius = badgeRadius, center = center)

                    val badgeText = "J$num"
                    val badgeMeasured = textMeasurer.measure(badgeText, badgeStyle)
                    drawText(
                        badgeMeasured,
                        topLeft = Offset(
                            center.x - badgeMeasured.size.width * 0.5f,
                            center.y - badgeMeasured.size.height * 0.5f
                        )
                    )

                    // Show compact chool depth dimension pill on selected joint or when few joints exist
                    if (isSelectedJoint || jointRects.size <= 4) {
                        val depthStr = UnitConverter.format(joint.tenonDepthMm, activeUnit)
                        val dMeasured = textMeasurer.measure(depthStr, calloutStyle)
                        val cx = (center.x - dMeasured.size.width * 0.5f)
                            .coerceIn(4f, (size.width - dMeasured.size.width - 4f).coerceAtLeast(4f))
                        val cy = (center.y - badgeRadius - dMeasured.size.height - 4f)
                            .coerceAtLeast(4f)
                        drawRoundRect(
                            color = surfaceBg.copy(alpha = 0.94f),
                            topLeft = Offset(cx - 3f, cy - 1f),
                            size = Size(dMeasured.size.width + 6f, dMeasured.size.height + 2f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawText(dMeasured, topLeft = Offset(cx, cy))
                    }
                }
            }
        }

        // Compact legend & hint row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BlueprintLegendDot(color = primaryColor, label = stringResource(R.string.joinery_blueprint_legend_part))
            BlueprintLegendDot(color = neighborStroke, label = stringResource(R.string.joinery_blueprint_legend_neighbor))
            BlueprintLegendDot(color = jointAmber, label = stringResource(R.string.joinery_blueprint_legend_joint))
            if (joints.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.joinery_blueprint_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            } else {
                Text(
                    text = stringResource(R.string.joinery_blueprint_no_joints),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun BlueprintLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = color,
            shape = CircleShape,
            modifier = Modifier.size(8.dp)
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}
