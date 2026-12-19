package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.TapeAnchor
import com.bilal.woodworks.domain.calc.TapeMeasureEngine
import com.bilal.woodworks.domain.calc.TapeMeasurement
import com.bilal.woodworks.domain.calc.TapePointMode
import com.bilal.woodworks.domain.calc.Vec3Mm
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import dev.romainguy.kotlin.math.Float3
import kotlin.math.abs
import kotlin.math.hypot

private val TapeAmber = Color(0xFFF59E0B)
private val TapeAmberLight = Color(0xFFFCD34D)
private val TapeFlushEmerald = Color(0xFF10B981)
private val TapeOverlapRed = Color(0xFFEF4444)
private val TapeDarkCasing = Color(0xFF111827)
private val AxisRed = Color(0xFFEF4444)
private val AxisGreen = Color(0xFF22C55E)
private val AxisBlue = Color(0xFF3B82F6)

private fun Vec3Mm.toWorldMeters(): Float3 = Float3(
    (x / 1000.0).toFloat(),
    (y / 1000.0).toFloat(),
    (z / 1000.0).toFloat()
)

private fun measurementAccentColor(m: TapeMeasurement): Color = when {
    m.activeMode == TapePointMode.FACE_CLEARANCE && m.isOverlapping -> TapeOverlapRed
    m.activeMode == TapePointMode.FACE_CLEARANCE && m.isTouching -> TapeFlushEmerald
    else -> TapeAmber
}

private fun measurementPillLabel(m: TapeMeasurement, unitSystem: UnitSystem): String {
    val valStr = UnitConverter.format(m.activeDistanceMm(), unitSystem)
    return when {
        m.activeMode == TapePointMode.FACE_CLEARANCE && m.isOverlapping -> "Overlap $valStr"
        m.activeMode == TapePointMode.FACE_CLEARANCE && m.isTouching -> "Flush • 0"
        m.activeMode == TapePointMode.CENTER_TO_CENTER -> "Ctr $valStr"
        m.activeMode == TapePointMode.EXACT_POINTS -> "Pt $valStr"
        else -> valStr
    }
}

/**
 * 3D Viewport Canvas overlay rendering pinned tape measurements, active Anchor A/B markers,
 * RGB stairstep XYZ delta guides, perpendicular tick caps, and floating midpoint distance pills.
 */
@Composable
internal fun TapeMeasureCanvasOverlay(
    isTapeMeasureMode: Boolean,
    anchorA: TapeAnchor?,
    activeMeasurement: TapeMeasurement?,
    pinnedMeasurements: List<TapeMeasurement>,
    boundsByPartId: Map<String, PartBoundsMm>,
    namesByPartId: Map<String, String>,
    unitSystem: UnitSystem,
    viewportSize: IntSize,
    frameTick: Long,
    project: (Float3) -> Offset?,
    modifier: Modifier = Modifier
) {
    if (!isTapeMeasureMode && pinnedMeasurements.isEmpty()) return
    if (viewportSize.width <= 10 || viewportSize.height <= 10) return

    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("tape_measure_canvas_overlay")
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = frameTick

        // 1. Pinned reference measurements (softer visual weight so active stands out)
        pinnedMeasurements.forEach { raw ->
            val live = TapeMeasureEngine.refreshMeasurement(raw, boundsByPartId, namesByPartId) ?: raw
            drawSingleMeasurement(
                m = live,
                unitSystem = unitSystem,
                textMeasurer = textMeasurer,
                isPinned = true,
                vpW = size.width,
                vpH = size.height,
                project = project
            )
        }

        // 2. Active measurement (full contrast + RGB XYZ breakdown stairstep)
        val liveActive = activeMeasurement?.let {
            TapeMeasureEngine.refreshMeasurement(it, boundsByPartId, namesByPartId) ?: it
        }
        if (isTapeMeasureMode && liveActive != null) {
            drawSingleMeasurement(
                m = liveActive,
                unitSystem = unitSystem,
                textMeasurer = textMeasurer,
                isPinned = false,
                vpW = size.width,
                vpH = size.height,
                project = project
            )
        } else if (isTapeMeasureMode && anchorA != null) {
            val liveBounds = boundsByPartId[anchorA.partId] ?: anchorA.boundsMm
            val liveAnchor = anchorA.copy(
                boundsMm = liveBounds,
                partName = namesByPartId[anchorA.partId] ?: anchorA.partName
            )
            project(liveAnchor.hitWorldMm.toWorldMeters())?.let { pA ->
                drawAnchorBadge(
                    pt = pA,
                    label = "A",
                    accent = TapeAmber,
                    textMeasurer = textMeasurer,
                    radiusPx = 12.dp.toPx()
                )
            }
        }
    }
}

private fun DrawScope.drawSingleMeasurement(
    m: TapeMeasurement,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    isPinned: Boolean,
    vpW: Float,
    vpH: Float,
    project: (Float3) -> Offset?
) {
    val startMm = m.activeStartMm()
    val endMm = m.activeEndMm()
    val startPx = project(startMm.toWorldMeters()) ?: return
    val endPx = project(endMm.toWorldMeters()) ?: return
    val accent = measurementAccentColor(m)
    val lineAlpha = if (isPinned) 0.78f else 0.98f
    val mainStrokePx = if (isPinned) 2.2.dp.toPx() else 3.4.dp.toPx()
    val casingPx = mainStrokePx + 2.4.dp.toPx()

    // Draw subtle RGB stairstep XYZ legs for active non-touching multi-axis measurements
    if (!isPinned) {
        val cornerXMm = Vec3Mm(endMm.x, startMm.y, startMm.z)
        val cornerXYMm = Vec3Mm(endMm.x, endMm.y, startMm.z)
        val dxAbs = abs(endMm.x - startMm.x)
        val dyAbs = abs(endMm.y - startMm.y)
        val dzAbs = abs(endMm.z - startMm.z)
        val nonZeroAxes = listOf(dxAbs > 2.0, dyAbs > 2.0, dzAbs > 2.0).count { it }
        if (nonZeroAxes >= 2) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
            val legStroke = 1.6.dp.toPx()
            val pCX = project(cornerXMm.toWorldMeters())
            val pCXY = project(cornerXYMm.toWorldMeters())
            if (dxAbs > 2.0 && pCX != null) {
                drawLine(AxisRed.copy(alpha = 0.72f), startPx, pCX, strokeWidth = legStroke, pathEffect = dash, cap = StrokeCap.Round)
            }
            if (dyAbs > 2.0 && pCX != null && pCXY != null) {
                drawLine(AxisGreen.copy(alpha = 0.72f), pCX, pCXY, strokeWidth = legStroke, pathEffect = dash, cap = StrokeCap.Round)
            }
            if (dzAbs > 2.0 && pCXY != null) {
                drawLine(AxisBlue.copy(alpha = 0.72f), pCXY, endPx, strokeWidth = legStroke, pathEffect = dash, cap = StrokeCap.Round)
            }
        }
    }

    val segDx = endPx.x - startPx.x
    val segDy = endPx.y - startPx.y
    val segLen = hypot(segDx, segDy)

    // Main dimension line + perpendicular steel-tape end ticks
    if (segLen > 3f) {
        val nx = -segDy / segLen
        val ny = segDx / segLen
        val tickHalf = if (isPinned) 6.dp.toPx() else 9.dp.toPx()

        // Dark casing under-stroke for crisp visibility over light or dark wood
        drawLine(
            color = TapeDarkCasing.copy(alpha = 0.72f * lineAlpha),
            start = startPx,
            end = endPx,
            strokeWidth = casingPx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = lineAlpha),
            start = startPx,
            end = endPx,
            strokeWidth = mainStrokePx,
            pathEffect = if (isPinned) PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f) else null,
            cap = StrokeCap.Round
        )

        // End ticks
        for (endPt in listOf(startPx, endPx)) {
            val t0 = Offset(endPt.x + nx * tickHalf, endPt.y + ny * tickHalf)
            val t1 = Offset(endPt.x - nx * tickHalf, endPt.y - ny * tickHalf)
            drawLine(TapeDarkCasing.copy(alpha = 0.75f * lineAlpha), t0, t1, strokeWidth = casingPx * 0.85f, cap = StrokeCap.Round)
            drawLine(accent.copy(alpha = lineAlpha), t0, t1, strokeWidth = mainStrokePx * 0.85f, cap = StrokeCap.Round)
        }
    }

    // Anchor badges
    if (!isPinned) {
        drawAnchorBadge(startPx, "A", accent, textMeasurer, radiusPx = 10.dp.toPx())
        drawAnchorBadge(endPx, "B", accent, textMeasurer, radiusPx = 10.dp.toPx())
    } else {
        drawCircle(TapeDarkCasing.copy(alpha = 0.8f), radius = 4.5.dp.toPx(), center = startPx)
        drawCircle(accent, radius = 3.dp.toPx(), center = startPx)
        drawCircle(TapeDarkCasing.copy(alpha = 0.8f), radius = 4.5.dp.toPx(), center = endPx)
        drawCircle(accent, radius = 3.dp.toPx(), center = endPx)
    }

    // Floating midpoint measurement pill clamped safely inside viewport
    val labelText = measurementPillLabel(m, unitSystem)
    val style = TextStyle(
        color = Color.White,
        fontSize = if (isPinned) 10.5.sp else 12.sp,
        fontWeight = FontWeight.Bold
    )
    val measured = textMeasurer.measure(AnnotatedString(labelText), style = style)
    val padH = if (isPinned) 6.dp.toPx() else 9.dp.toPx()
    val padV = if (isPinned) 3.dp.toPx() else 4.5.dp.toPx()
    val pillW = measured.size.width + padH * 2f
    val pillH = measured.size.height + padV * 2f

    val midX = (startPx.x + endPx.x) * 0.5f
    val midY = (startPx.y + endPx.y) * 0.5f - (if (segLen < 24f) 24.dp.toPx() else 14.dp.toPx())
    val safeX = (midX - pillW * 0.5f).coerceIn(10.dp.toPx(), (vpW - pillW - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()))
    val safeY = (midY - pillH * 0.5f).coerceIn(58.dp.toPx(), (vpH - pillH - 120.dp.toPx()).coerceAtLeast(58.dp.toPx()))

    drawRoundRect(
        color = TapeDarkCasing.copy(alpha = if (isPinned) 0.82f else 0.94f),
        topLeft = Offset(safeX, safeY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.45f, pillH * 0.45f)
    )
    drawRoundRect(
        color = accent.copy(alpha = lineAlpha),
        topLeft = Offset(safeX, safeY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.45f, pillH * 0.45f),
        style = Stroke(width = if (isPinned) 1.2.dp.toPx() else 1.8.dp.toPx())
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(safeX + padH, safeY + padV)
    )
}

private fun DrawScope.drawAnchorBadge(
    pt: Offset,
    label: String,
    accent: Color,
    textMeasurer: TextMeasurer,
    radiusPx: Float
) {
    drawCircle(
        color = accent.copy(alpha = 0.24f),
        radius = radiusPx * 1.5f,
        center = pt
    )
    drawCircle(
        color = TapeDarkCasing.copy(alpha = 0.92f),
        radius = radiusPx,
        center = pt
    )
    drawCircle(
        color = accent,
        radius = radiusPx,
        center = pt,
        style = Stroke(width = 2.dp.toPx())
    )
    val style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    val measured = textMeasurer.measure(AnnotatedString(label), style = style)
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(pt.x - measured.size.width * 0.5f, pt.y - measured.size.height * 0.5f)
    )
}

/**
 * Compact, carpenter-friendly + pro-ready floating HUD card shown at the bottom
 * of the 3D viewport while Tape Measure mode is active.
 */
@Composable
internal fun TapeMeasureHudCard(
    anchorA: TapeAnchor?,
    activeMeasurement: TapeMeasurement?,
    pinnedCount: Int,
    unitSystem: UnitSystem,
    onSelectPointMode: (TapePointMode) -> Unit,
    onPinMeasurement: () -> Unit,
    onCopyMeasurement: (String) -> Unit,
    onClearMeasurement: () -> Unit,
    onClearPins: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = activeMeasurement?.let(::measurementAccentColor) ?: TapeAmber

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("tape_measure_hud_card")
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SquareFoot,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.tool_tape_measure),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (activeMeasurement != null) {
                    IconButton(
                        onClick = onPinMeasurement,
                        modifier = Modifier.testTag("tape_measure_pin_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = stringResource(R.string.tape_measure_pin),
                            tint = TapeAmber,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = TapeMeasureEngine.formatSummaryText(activeMeasurement) { mm ->
                                UnitConverter.format(mm, unitSystem)
                            }
                            onCopyMeasurement(summary)
                        },
                        modifier = Modifier.testTag("tape_measure_copy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.tape_measure_copy),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (anchorA != null || activeMeasurement != null) {
                    IconButton(
                        onClick = onClearMeasurement,
                        modifier = Modifier.testTag("tape_measure_clear_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.tape_measure_clear),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("tape_measure_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.tape_measure_close),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Content body based on state
            when {
                activeMeasurement != null -> {
                    val m = activeMeasurement
                    val statusTag = when {
                        m.activeMode == TapePointMode.FACE_CLEARANCE && m.isOverlapping -> stringResource(R.string.tape_measure_status_overlap)
                        m.activeMode == TapePointMode.FACE_CLEARANCE && m.isTouching -> stringResource(R.string.tape_measure_status_flush)
                        m.activeMode == TapePointMode.CENTER_TO_CENTER -> stringResource(R.string.tape_measure_mode_center)
                        m.activeMode == TapePointMode.EXACT_POINTS -> stringResource(R.string.tape_measure_mode_points)
                        else -> stringResource(R.string.tape_measure_mode_gap)
                    }

                    // Primary big readout + status badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = UnitConverter.format(m.activeDistanceMm(), unitSystem),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            maxLines = 1,
                            modifier = Modifier.testTag("tape_measure_primary_readout")
                        )
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = statusTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${m.anchorA.partName} → ${m.anchorB.partName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Mode toggle chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modes = listOf(
                            TapePointMode.FACE_CLEARANCE to stringResource(R.string.tape_measure_mode_gap),
                            TapePointMode.CENTER_TO_CENTER to stringResource(R.string.tape_measure_mode_center),
                            TapePointMode.EXACT_POINTS to stringResource(R.string.tape_measure_mode_points)
                        )
                        modes.forEach { (mode, label) ->
                            val selected = m.activeMode == mode
                            val tag = when (mode) {
                                TapePointMode.FACE_CLEARANCE -> "tape_mode_gap"
                                TapePointMode.CENTER_TO_CENTER -> "tape_mode_center"
                                TapePointMode.EXACT_POINTS -> "tape_mode_points"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPointMode(mode) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(tag)
                            )
                        }
                    }

                    // Color-coded XYZ axis deltas row
                    val (dx, dy, dz) = m.activeAxisDeltasMm()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AxisDeltaChip("ΔX", dx, AxisRed, unitSystem, Modifier.weight(1f))
                        AxisDeltaChip("ΔY", dy, AxisGreen, unitSystem, Modifier.weight(1f))
                        AxisDeltaChip("ΔZ", dz, AxisBlue, unitSystem, Modifier.weight(1f))
                    }
                }

                anchorA != null -> {
                    val b = anchorA.boundsMm
                    val wStr = UnitConverter.format(b.maxX - b.minX, unitSystem)
                    val hStr = UnitConverter.format(b.maxY - b.minY, unitSystem)
                    val dStr = UnitConverter.format(b.maxZ - b.minZ, unitSystem)
                    Column(
                        modifier = Modifier.padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "A: ${anchorA.partName}  •  $wStr × $hStr × $dStr",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TapeAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.tape_measure_pick_b),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.tape_measure_pick_a),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp, bottom = 2.dp)
                    )
                }
            }

            if (pinnedCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.tape_measure_pinned_count, pinnedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = TapeAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = onClearPins,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tape_measure_clear_pins_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.tape_measure_clear_pins),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AxisDeltaChip(
    axisLabel: String,
    valueMm: Double,
    axisColor: Color,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val isOverlapAxis = valueMm < -0.5
    val displayText = if (isOverlapAxis) {
        "-${UnitConverter.format(abs(valueMm), unitSystem)}"
    } else {
        UnitConverter.format(abs(valueMm), unitSystem)
    }
    Surface(
        color = axisColor.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, axisColor.copy(alpha = 0.38f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = axisLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = axisColor,
                maxLines = 1
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
