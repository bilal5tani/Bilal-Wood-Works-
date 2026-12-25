package com.bilal.woodworks.ui.screens.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.TableTopShape
import com.bilal.woodworks.ui.components.Shape3DMeshBuilder
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.LightPrimary
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class BlueprintMode {
    FRONT_ELEVATION,
    TOP_PLANK_SHAPE
}

private enum class DragTarget {
    NONE,
    PAN,
    DIVIDER,
    TABLE_WIDTH_HANDLE,
    TABLE_DEPTH_HANDLE,
    CORNER_RADIUS_HANDLE
}

/**
 * Interactive 2D Pan/Zoom/Resize blueprint canvas for Simple Client Studio.
 * - **Front Elevation Mode**: Shows compartments, shelves, hanging rods, drawers, and custom Scratch Studio
 *   partitions with draggable vertical divider handles (resize bays live) and tap-to-select compartments.
 * - **Top Plank Shape Mode**: Shows the exact 2D outline from [Shape3DMeshBuilder] with draggable Width,
 *   Depth, and Corner Radius handles so clients can reshape table tops & round corners with one finger.
 */
@Composable
fun InteractiveCompartmentCanvas(
    design: DesignModel,
    mode: BlueprintMode,
    selectedCompartmentId: String?,
    selectedPartIdForShape: String?,
    onSelectCompartment: (String?) -> Unit,
    onResizeAlmariDivider: (compId: String, newWidthMm: Double) -> Unit,
    onResizeKitchenDivider: (unitId: String, newWidthMm: Double) -> Unit,
    onResizeRackDivider: (colIdx: Int, newWidthMm: Double) -> Unit,
    onShiftCustomDividerX: (partId: String, newCenterXMm: Double) -> Unit,
    onResizeOverall: (widthMm: Double, heightMm: Double, depthMm: Double, thicknessMm: Double) -> Unit,
    onUpdateTopShapeRadius: (shape: TableTopShape, cornerRadiusMm: Double) -> Unit,
    modifier: Modifier = Modifier,
    showOverlays: Boolean = true
) {
    var panOffset by remember(mode, design.id) { mutableStateOf(Offset.Zero) }
    var zoom by remember(mode, design.id) { mutableFloatStateOf(1f) }
    var activeDragLabel by remember { mutableStateOf<String?>(null) }

    val latestDesign by rememberUpdatedState(design)
    val latestMode by rememberUpdatedState(mode)
    val latestShapePartId by rememberUpdatedState(selectedPartIdForShape)
    val latestOnSelectComp by rememberUpdatedState(onSelectCompartment)
    val latestOnResizeAlmari by rememberUpdatedState(onResizeAlmariDivider)
    val latestOnResizeKitchen by rememberUpdatedState(onResizeKitchenDivider)
    val latestOnResizeRack by rememberUpdatedState(onResizeRackDivider)
    val latestOnShiftCustom by rememberUpdatedState(onShiftCustomDividerX)
    val latestOnResizeOverall by rememberUpdatedState(onResizeOverall)
    val latestOnUpdateRadius by rememberUpdatedState(onUpdateTopShapeRadius)

    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 30.dp.toPx() }
    val paperBg = Color(0xFFFAF5EE)
    val gridColor = Color(0xFFE7DDD0)
    val woodStroke = LightPrimary
    val woodFill = Color(0xFFEDE0CF)
    val selectedFill = LightAccent.copy(alpha = 0.24f)
    val handleColor = LightAccent

    // Cache live hit-test geometry from the latest layout pass
    val layoutRef = remember { CanvasLayoutCache() }

    Box(
        modifier = modifier
            .background(paperBg)
            .testTag("interactive_2d_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val d = latestDesign
                        val curMode = latestMode
                        var dragTarget = DragTarget.PAN
                        var draggedDividerKey: String? = null
                        var draggedDividerIdx = -1
                        var moved = false

                        // Hit-test interactive handles before falling back to pan
                        if (curMode == BlueprintMode.FRONT_ELEVATION) {
                            val hitDiv = layoutRef.dividerHandles.minByOrNull { abs(it.screenX - downPos.x) }
                            if (hitDiv != null && abs(hitDiv.screenX - downPos.x) <= hitRadiusPx &&
                                downPos.y in (hitDiv.topY - 24f)..(hitDiv.bottomY + 24f)
                            ) {
                                dragTarget = DragTarget.DIVIDER
                                draggedDividerKey = hitDiv.key
                                draggedDividerIdx = hitDiv.index
                            }
                        } else {
                            if (layoutRef.widthHandlePos?.let { hypot(it.x - downPos.x, it.y - downPos.y) <= hitRadiusPx } == true) {
                                dragTarget = DragTarget.TABLE_WIDTH_HANDLE
                            } else if (layoutRef.depthHandlePos?.let { hypot(it.x - downPos.x, it.y - downPos.y) <= hitRadiusPx } == true) {
                                dragTarget = DragTarget.TABLE_DEPTH_HANDLE
                            } else if (layoutRef.cornerHandlePos?.let { hypot(it.x - downPos.x, it.y - downPos.y) <= hitRadiusPx } == true) {
                                dragTarget = DragTarget.CORNER_RADIUS_HANDLE
                            }
                        }

                        var prevPos = downPos
                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                // Pinch to zoom canvas smoothly
                                val zoomChange = event.calculateZoom()
                                if (abs(zoomChange - 1f) > 0.005f) {
                                    zoom = (zoom * zoomChange).coerceIn(0.6f, 2.6f)
                                    moved = true
                                }
                                activeChanges.forEach { it.consume() }
                                continue
                            }

                            val change = activeChanges.first()
                            val delta = change.position - prevPos
                            prevPos = change.position
                            if (!change.positionChanged()) continue
                            if (delta.getDistance() > 2f) moved = true
                            change.consume()

                            val pxPerMm = layoutRef.pxPerMm.coerceAtLeast(0.05f)
                            when (dragTarget) {
                                DragTarget.PAN -> {
                                    panOffset += delta
                                }

                                DragTarget.DIVIDER -> {
                                    val deltaMm = (delta.x / pxPerMm).toDouble()
                                    val spec = d.spec
                                    when (spec) {
                                        is ProductSpec.AlmariSpec -> {
                                            val comp = spec.compartments.firstOrNull { it.id == draggedDividerKey }
                                            if (comp != null && !comp.isLocked) {
                                                val newW = (comp.widthMm + deltaMm).coerceAtLeast(250.0)
                                                latestOnResizeAlmari(comp.id, newW)
                                                activeDragLabel = "Bay ${newW.roundToInt()} mm"
                                            }
                                        }

                                        is ProductSpec.KitchenCabinetSpec -> {
                                            val unit = spec.units.firstOrNull { it.id == draggedDividerKey }
                                            if (unit != null && !unit.isLocked) {
                                                val newW = (unit.widthMm + deltaMm).coerceAtLeast(250.0)
                                                latestOnResizeKitchen(unit.id, newW)
                                                activeDragLabel = "Unit ${newW.roundToInt()} mm"
                                            }
                                        }

                                        is ProductSpec.ShelfRackSpec -> {
                                            val w = spec.columnWidthsMm.getOrNull(draggedDividerIdx)
                                            if (w != null) {
                                                val newW = (w + deltaMm).coerceAtLeast(200.0)
                                                latestOnResizeRack(draggedDividerIdx, newW)
                                                activeDragLabel = "Col ${newW.roundToInt()} mm"
                                            }
                                        }

                                        is ProductSpec.CustomSpec -> {
                                            val part = d.parts.firstOrNull { it.id == draggedDividerKey }
                                            if (part != null) {
                                                val newX = part.positionMm.x + deltaMm
                                                latestOnShiftCustom(part.id, newX)
                                                activeDragLabel = "X ${newX.roundToInt()} mm"
                                            }
                                        }

                                        else -> Unit
                                    }
                                }

                                DragTarget.TABLE_WIDTH_HANDLE -> {
                                    val deltaMm = (delta.x * 2f / pxPerMm).toDouble()
                                    val newW = (d.spec.overallWidthMm + deltaMm).coerceIn(400.0, 4200.0)
                                    latestOnResizeOverall(
                                        newW,
                                        d.spec.overallHeightMm,
                                        d.spec.overallDepthMm,
                                        d.spec.primaryThicknessMm
                                    )
                                    activeDragLabel = "W ${newW.roundToInt()} mm"
                                }

                                DragTarget.TABLE_DEPTH_HANDLE -> {
                                    val deltaMm = (delta.y * 2f / pxPerMm).toDouble()
                                    val newD = (d.spec.overallDepthMm + deltaMm).coerceIn(300.0, 2600.0)
                                    latestOnResizeOverall(
                                        d.spec.overallWidthMm,
                                        d.spec.overallHeightMm,
                                        newD,
                                        d.spec.primaryThicknessMm
                                    )
                                    activeDragLabel = "D ${newD.roundToInt()} mm"
                                }

                                DragTarget.CORNER_RADIUS_HANDLE -> {
                                    val currentPart = d.parts.firstOrNull { it.id == latestShapePartId }
                                    val curShape = (d.spec as? ProductSpec.TableSpec)?.topShape
                                        ?: currentPart?.shapeProfile
                                        ?: TableTopShape.ROUNDED_CORNER
                                    val curR = (d.spec as? ProductSpec.TableSpec)?.cornerRadiusMm
                                        ?: currentPart?.cornerRadiusMm
                                        ?: 60.0
                                    val deltaMm = ((-delta.x + delta.y) * 0.7f / pxPerMm).toDouble()
                                    val maxR = (minOf(d.spec.overallWidthMm, d.spec.overallDepthMm) * 0.5).coerceAtLeast(20.0)
                                    val nextR = (curR + deltaMm).coerceIn(0.0, maxR)
                                    val targetShape = if (curShape == TableTopShape.RECTANGLE || curShape == TableTopShape.OVAL) {
                                        TableTopShape.ROUNDED_CORNER
                                    } else {
                                        curShape
                                    }
                                    latestOnUpdateRadius(targetShape, nextR)
                                    activeDragLabel = "R ${nextR.roundToInt()} mm"
                                }

                                DragTarget.NONE -> Unit
                            }
                        }

                        activeDragLabel = null

                        // Tap detection on compartments
                        if (!moved && curMode == BlueprintMode.FRONT_ELEVATION) {
                            val hitBox = layoutRef.compartmentBoxes.firstOrNull { box ->
                                downPos.x in box.left..box.right && downPos.y in box.top..box.bottom
                            }
                            latestOnSelectComp(hitBox?.id)
                        }
                    }
                }
        ) {
            drawArchitecturalGrid(gridColor)

            if (mode == BlueprintMode.FRONT_ELEVATION) {
                drawFrontElevation(
                    design = design,
                    selectedCompartmentId = selectedCompartmentId,
                    panOffset = panOffset,
                    zoom = zoom,
                    woodStroke = woodStroke,
                    woodFill = woodFill,
                    selectedFill = selectedFill,
                    handleColor = handleColor,
                    cache = layoutRef
                )
            } else {
                drawTopPlankShape(
                    design = design,
                    selectedPartId = selectedPartIdForShape,
                    panOffset = panOffset,
                    zoom = zoom,
                    woodStroke = woodStroke,
                    woodFill = woodFill,
                    handleColor = handleColor,
                    cache = layoutRef
                )
            }
        }

        if (showOverlays) {
            // Top-left pan/drag hint pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.9f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PanTool,
                        contentDescription = null,
                        tint = LightPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = activeDragLabel ?: if (mode == BlueprintMode.FRONT_ELEVATION) {
                            stringResource(R.string.simple_2d_hint_front)
                        } else {
                            stringResource(R.string.simple_2d_hint_top)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LightPrimary
                    )
                }
            }

            // Top-right Reset View button (48dp touch target)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                onClick = {
                    panOffset = Offset.Zero
                    zoom = 1f
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(48.dp)
                    .testTag("simple_2d_reset_view_btn")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = stringResource(R.string.simple_2d_reset_view),
                        tint = LightPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private data class DividerHandle(val key: String, val index: Int, val screenX: Float, val topY: Float, val bottomY: Float)
private data class CompartmentBox(val id: String, val left: Float, val top: Float, val right: Float, val bottom: Float)

private class CanvasLayoutCache {
    var pxPerMm: Float = 0.2f
    val dividerHandles = mutableListOf<DividerHandle>()
    val compartmentBoxes = mutableListOf<CompartmentBox>()
    var widthHandlePos: Offset? = null
    var depthHandlePos: Offset? = null
    var cornerHandlePos: Offset? = null
}

private fun DrawScope.drawArchitecturalGrid(gridColor: Color) {
    val step = 36f
    var x = 0f
    while (x <= size.width) {
        drawLine(gridColor.copy(alpha = 0.65f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(gridColor.copy(alpha = 0.65f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawFrontElevation(
    design: DesignModel,
    selectedCompartmentId: String?,
    panOffset: Offset,
    zoom: Float,
    woodStroke: Color,
    woodFill: Color,
    selectedFill: Color,
    handleColor: Color,
    cache: CanvasLayoutCache
) {
    cache.dividerHandles.clear()
    cache.compartmentBoxes.clear()
    cache.widthHandlePos = null
    cache.depthHandlePos = null
    cache.cornerHandlePos = null

    val totalW = design.spec.overallWidthMm.coerceAtLeast(300.0)
    val totalH = design.spec.overallHeightMm.coerceAtLeast(300.0)
    val margin = 58f
    val availW = (size.width - margin * 2f).coerceAtLeast(80f)
    val availH = (size.height - margin * 2f).coerceAtLeast(80f)
    val baseScale = minOf(availW / totalW.toFloat(), availH / totalH.toFloat())
    val scale = baseScale * zoom
    cache.pxPerMm = scale

    val drawW = totalW.toFloat() * scale
    val drawH = totalH.toFloat() * scale
    val left = (size.width - drawW) * 0.5f + panOffset.x
    val top = (size.height - drawH) * 0.5f + panOffset.y
    val right = left + drawW
    val bottom = top + drawH

    // Outer frame
    drawRoundRect(
        color = woodFill,
        topLeft = Offset(left, top),
        size = Size(drawW, drawH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = woodStroke,
        topLeft = Offset(left, top),
        size = Size(drawW, drawH),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 4.5f)
    )

    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(90, 52, 24)
        textSize = 26f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    val spec = design.spec
    when (spec) {
        is ProductSpec.AlmariSpec -> {
            val comps = spec.compartments
            val sumW = comps.sumOf { it.widthMm }.coerceAtLeast(1.0)
            var curX = left
            comps.forEachIndexed { idx, comp ->
                val cw = (comp.widthMm / sumW).toFloat() * drawW
                val cRight = curX + cw
                val isSel = comp.id == selectedCompartmentId
                cache.compartmentBoxes.add(CompartmentBox(comp.id, curX, top, cRight, bottom))

                if (isSel) {
                    drawRect(selectedFill, Offset(curX + 3f, top + 3f), Size((cw - 6f).coerceAtLeast(0f), drawH - 6f))
                    drawRect(handleColor, Offset(curX + 3f, top + 3f), Size((cw - 6f).coerceAtLeast(0f), drawH - 6f), style = Stroke(4f))
                }

                // Drawers at bottom
                val drawerH = (comp.drawerHeightMm.toFloat() * scale).coerceIn(22f, drawH * 0.22f)
                repeat(comp.drawersCount) { dIdx ->
                    val dy = bottom - (dIdx + 1) * drawerH - 6f
                    drawRect(Color(0xFFD6B892), Offset(curX + 8f, dy + 2f), Size((cw - 16f).coerceAtLeast(0f), drawerH - 4f))
                    drawRect(woodStroke, Offset(curX + 8f, dy + 2f), Size((cw - 16f).coerceAtLeast(0f), drawerH - 4f), style = Stroke(2.2f))
                    // Handle dot
                    drawLine(woodStroke, Offset(curX + cw * 0.35f, dy + drawerH * 0.5f), Offset(curX + cw * 0.65f, dy + drawerH * 0.5f), strokeWidth = 3.5f)
                }

                // Shelves above drawers
                val usedBottom = bottom - comp.drawersCount * drawerH - 12f
                val shelfSpace = (usedBottom - top - 18f).coerceAtLeast(24f)
                if (comp.shelvesCount > 0) {
                    val stepY = shelfSpace / (comp.shelvesCount + 1)
                    repeat(comp.shelvesCount) { sIdx ->
                        val sy = top + 12f + (sIdx + 1) * stepY
                        drawLine(woodStroke, Offset(curX + 6f, sy), Offset(cRight - 6f, sy), strokeWidth = 3.5f)
                    }
                }

                // Hanger rod
                if (comp.hasHangerRod) {
                    val ry = top + drawH * 0.16f
                    drawLine(Color(0xFF6B6E73), Offset(curX + 8f, ry), Offset(cRight - 8f, ry), strokeWidth = 4.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                }

                // Compartment width label
                drawContext.canvas.nativeCanvas.drawText(
                    "${comp.widthMm.roundToInt()}mm",
                    (curX + cRight) * 0.5f,
                    top + 32f,
                    textPaint
                )

                // Draggable divider handle between compartments
                if (idx < comps.lastIndex) {
                    drawLine(woodStroke, Offset(cRight, top), Offset(cRight, bottom), strokeWidth = 5f)
                    val handleY = (top + bottom) * 0.5f
                    drawRoundRect(
                        color = handleColor,
                        topLeft = Offset(cRight - 14f, handleY - 34f),
                        size = Size(28f, 68f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawLine(Color(0xFF231508), Offset(cRight - 4f, handleY - 14f), Offset(cRight - 4f, handleY + 14f), strokeWidth = 2.5f)
                    drawLine(Color(0xFF231508), Offset(cRight + 4f, handleY - 14f), Offset(cRight + 4f, handleY + 14f), strokeWidth = 2.5f)
                    cache.dividerHandles.add(DividerHandle(comp.id, idx, cRight, top, bottom))
                }

                curX = cRight
            }
        }

        is ProductSpec.KitchenCabinetSpec -> {
            val units = spec.units
            val sumW = units.sumOf { it.widthMm }.coerceAtLeast(1.0)
            var curX = left
            units.forEachIndexed { idx, unit ->
                val uw = (unit.widthMm / sumW).toFloat() * drawW
                val uRight = curX + uw
                cache.compartmentBoxes.add(CompartmentBox(unit.id, curX, top, uRight, bottom))
                if (unit.id == selectedCompartmentId) {
                    drawRect(selectedFill, Offset(curX + 3f, top + 3f), Size((uw - 6f).coerceAtLeast(0f), drawH - 6f))
                }
                val drawerH = (drawH * 0.22f).coerceIn(22f, 60f)
                repeat(unit.drawersCount) { dIdx ->
                    val dy = top + 14f + dIdx * drawerH
                    drawRect(Color(0xFFD6B892), Offset(curX + 8f, dy), Size((uw - 16f).coerceAtLeast(0f), drawerH - 6f))
                    drawRect(woodStroke, Offset(curX + 8f, dy), Size((uw - 16f).coerceAtLeast(0f), drawerH - 6f), style = Stroke(2f))
                }
                drawContext.canvas.nativeCanvas.drawText("${unit.widthMm.roundToInt()}mm", (curX + uRight) * 0.5f, bottom - 14f, textPaint)
                if (idx < units.lastIndex) {
                    drawLine(woodStroke, Offset(uRight, top), Offset(uRight, bottom), strokeWidth = 5f)
                    val hy = (top + bottom) * 0.5f
                    drawRoundRect(handleColor, Offset(uRight - 14f, hy - 30f), Size(28f, 60f), CornerRadius(14f, 14f))
                    cache.dividerHandles.add(DividerHandle(unit.id, idx, uRight, top, bottom))
                }
                curX = uRight
            }
        }

        is ProductSpec.ShelfRackSpec -> {
            val cols = spec.columnWidthsMm.ifEmpty { listOf(totalW) }
            val sumW = cols.sum().coerceAtLeast(1.0)
            var curX = left
            cols.forEachIndexed { idx, w ->
                val cw = (w / sumW).toFloat() * drawW
                val cRight = curX + cw
                cache.compartmentBoxes.add(CompartmentBox("col_$idx", curX, top, cRight, bottom))
                drawContext.canvas.nativeCanvas.drawText("${w.roundToInt()}mm", (curX + cRight) * 0.5f, top + 28f, textPaint)
                if (idx < cols.lastIndex) {
                    drawLine(woodStroke, Offset(cRight, top), Offset(cRight, bottom), strokeWidth = 5f)
                    val hy = (top + bottom) * 0.5f
                    drawRoundRect(handleColor, Offset(cRight - 14f, hy - 30f), Size(28f, 60f), CornerRadius(14f, 14f))
                    cache.dividerHandles.add(DividerHandle("col_$idx", idx, cRight, top, bottom))
                }
                curX = cRight
            }
            val rows = spec.rowHeightsMm.ifEmpty { listOf(totalH) }
            val sumH = rows.sum().coerceAtLeast(1.0)
            var curY = top
            rows.forEachIndexed { idx, rh ->
                val ch = (rh / sumH).toFloat() * drawH
                curY += ch
                if (idx < rows.lastIndex) {
                    drawLine(woodStroke, Offset(left, curY), Offset(right, curY), strokeWidth = 3.5f)
                }
            }
        }

        else -> {
            // Custom Scratch Studio elevation: project actual WoodPart boards in XY front view
            val cx = (left + right) * 0.5f
            design.parts.forEach { part ->
                val px = cx + part.positionMm.x.toFloat() * scale
                val py = bottom - part.positionMm.y.toFloat() * scale
                val pw = when (part.role) {
                    PartRole.PARTITION, PartRole.SIDE, PartRole.LEG -> part.thicknessMm.toFloat() * scale
                    else -> part.lengthMm.toFloat() * scale
                }.coerceAtLeast(6f)
                val ph = when (part.role) {
                    PartRole.PARTITION, PartRole.SIDE, PartRole.LEG -> part.lengthMm.toFloat() * scale
                    PartRole.DRAWER_FRONT -> part.widthMm.toFloat() * scale
                    else -> part.thicknessMm.toFloat() * scale
                }.coerceAtLeast(6f)

                val pLeft = px - pw * 0.5f
                val pTop = py - ph * 0.5f
                val fillCol = when (part.role) {
                    PartRole.DRAWER_FRONT -> Color(0xFFD6B892)
                    PartRole.PARTITION -> Color(0xFFC29B6C)
                    else -> Color(0xFFD9C3A8)
                }
                drawRect(fillCol, Offset(pLeft, pTop), Size(pw, ph))
                drawRect(woodStroke, Offset(pLeft, pTop), Size(pw, ph), style = Stroke(2f))

                if (part.role == PartRole.PARTITION) {
                    val handleY = (pTop + pTop + ph) * 0.5f
                    drawRoundRect(handleColor, Offset(px - 14f, handleY - 28f), Size(28f, 56f), CornerRadius(14f, 14f))
                    cache.dividerHandles.add(DividerHandle(part.id, -1, px, pTop, pTop + ph))
                }
            }
        }
    }

    // Overall W & H callouts
    drawContext.canvas.nativeCanvas.drawText(
        "W ${ArUnits.formatMm(totalW)}  (${ArUnits.formatFeetInches(totalW)})",
        (left + right) * 0.5f,
        bottom + 38f,
        textPaint
    )
    drawContext.canvas.nativeCanvas.drawText(
        "H ${ArUnits.formatMm(totalH)}",
        (left + right) * 0.5f,
        top - 16f,
        textPaint
    )
}

private fun DrawScope.drawTopPlankShape(
    design: DesignModel,
    selectedPartId: String?,
    panOffset: Offset,
    zoom: Float,
    woodStroke: Color,
    woodFill: Color,
    handleColor: Color,
    cache: CanvasLayoutCache
) {
    cache.dividerHandles.clear()
    cache.compartmentBoxes.clear()

    val part = design.parts.firstOrNull { it.id == selectedPartId }
    val shape = (design.spec as? ProductSpec.TableSpec)?.topShape
        ?: part?.shapeProfile
        ?: TableTopShape.RECTANGLE
    val radiusMm = (design.spec as? ProductSpec.TableSpec)?.cornerRadiusMm
        ?: part?.cornerRadiusMm
        ?: 0.0

    val wMm = design.spec.overallWidthMm.coerceAtLeast(300.0)
    val dMm = design.spec.overallDepthMm.coerceAtLeast(300.0)
    val margin = 72f
    val availW = (size.width - margin * 2f).coerceAtLeast(80f)
    val availH = (size.height - margin * 2f).coerceAtLeast(80f)
    val scale = minOf(availW / wMm.toFloat(), availH / dMm.toFloat()) * zoom
    cache.pxPerMm = scale

    val drawW = wMm.toFloat() * scale
    val drawD = dMm.toFloat() * scale
    val cx = size.width * 0.5f + panOffset.x
    val cy = size.height * 0.5f + panOffset.y

    val poly = Shape3DMeshBuilder.buildProfilePolygonXz(
        widthM = drawW,
        depthM = drawD,
        shape = shape,
        cornerRadiusM = radiusMm.toFloat() * scale,
        arcSegments = 14
    )
    val path = Path().apply {
        poly.forEachIndexed { idx, (px, pz) ->
            if (idx == 0) moveTo(cx + px, cy + pz) else lineTo(cx + px, cy + pz)
        }
        close()
    }

    drawPath(path, woodFill)
    drawPath(path, woodStroke, style = Stroke(width = 5f))

    // Width handle (right edge)
    val wHandle = Offset(cx + drawW * 0.5f, cy)
    drawCircle(handleColor, radius = 18f, center = wHandle)
    drawCircle(woodStroke, radius = 18f, center = wHandle, style = Stroke(3f))
    cache.widthHandlePos = wHandle

    // Depth handle (bottom edge)
    val dHandle = Offset(cx, cy + drawD * 0.5f)
    drawCircle(handleColor, radius = 18f, center = dHandle)
    drawCircle(woodStroke, radius = 18f, center = dHandle, style = Stroke(3f))
    cache.depthHandlePos = dHandle

    // Corner radius handle (top-right corner inset)
    val cornerInset = (radiusMm.toFloat() * scale).coerceIn(14f, minOf(drawW, drawD) * 0.42f)
    val rHandle = Offset(cx + drawW * 0.5f - cornerInset * 0.55f, cy - drawD * 0.5f + cornerInset * 0.55f)
    drawCircle(Color(0xFFFFFFFF), radius = 16f, center = rHandle)
    drawCircle(LightPrimary, radius = 16f, center = rHandle, style = Stroke(3.5f))
    cache.cornerHandlePos = rHandle

    val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(90, 52, 24)
        textSize = 27f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(
        "W ${ArUnits.formatMm(wMm)} × D ${ArUnits.formatMm(dMm)}",
        cx,
        cy + 8f,
        labelPaint
    )
    if (shape != TableTopShape.RECTANGLE && shape != TableTopShape.OVAL) {
        drawContext.canvas.nativeCanvas.drawText(
            "R ${radiusMm.roundToInt()} mm",
            cx,
            cy + 42f,
            labelPaint
        )
    }
}
