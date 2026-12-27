package com.bilal.woodworks.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.bilal.woodworks.domain.model.BayLayoutTree
import com.bilal.woodworks.domain.model.BaySplitAxis
import com.bilal.woodworks.domain.model.DesignModel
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

private enum class SplitAxisPreference { AUTO, VERTICAL, HORIZONTAL }

private enum class DragTarget {
    NONE,
    PAN,
    SPLIT_EDGE,
    OUTER_LEFT_EDGE,
    OUTER_RIGHT_EDGE,
    OUTER_TOP_EDGE,
    OUTER_BOTTOM_EDGE,
    TABLE_LEFT_EDGE,
    TABLE_RIGHT_EDGE,
    TABLE_TOP_EDGE,
    TABLE_BOTTOM_EDGE,
    CORNER_RADIUS_HANDLE
}

/**
 * Interactive 2D Pan/Zoom/Split/Resize blueprint canvas for Simple Client Studio.
 * - **Front Elevation Mode**: Recursive BSP compartment ("khana") layout tree where:
 *   - Every compartment has a **center `+` button** that splits it into 2 equal parts (recursively).
 *   - Every deletable compartment (when > 1 bay exists) has a **top-right `×` cross icon** to delete it.
 *   - **Every edge** (all interior vertical/horizontal split dividers + all 4 outer frame edges)
 *     has a draggable pill handle **dead center on the edge** to pan/resize smoothly in real time.
 * - **Top Plank Shape Mode**: Exact 2D outline from [Shape3DMeshBuilder] with drag handles dead center
 *   on **all 4 edges** (Left, Right, Top, Bottom) plus the corner radius handle.
 */
@Composable
fun InteractiveCompartmentCanvas(
    design: DesignModel,
    mode: BlueprintMode,
    selectedCompartmentId: String?,
    selectedPartIdForShape: String?,
    onSelectCompartment: (String?) -> Unit,
    onSplitBay: (leafId: String, axis: BaySplitAxis) -> Unit,
    onDeleteBay: (leafId: String) -> Unit,
    onResizeBaySplitRatio: (splitNodeId: String, newRatio: Double, minRatio: Double, maxRatio: Double) -> Unit,
    onResizeAlmariDivider: (compId: String, newWidthMm: Double) -> Unit = { _, _ -> },
    onResizeKitchenDivider: (unitId: String, newWidthMm: Double) -> Unit = { _, _ -> },
    onResizeRackDivider: (colIdx: Int, newWidthMm: Double) -> Unit = { _, _ -> },
    onShiftCustomDividerX: (partId: String, newCenterXMm: Double) -> Unit = { _, _ -> },
    onResizeOverall: (widthMm: Double, heightMm: Double, depthMm: Double, thicknessMm: Double) -> Unit,
    onUpdateTopShapeRadius: (shape: TableTopShape, cornerRadiusMm: Double) -> Unit,
    modifier: Modifier = Modifier,
    showOverlays: Boolean = true
) {
    var panOffset by remember(mode, design.id) { mutableStateOf(Offset.Zero) }
    var zoom by remember(mode, design.id) { mutableFloatStateOf(1f) }
    var activeDragLabel by remember { mutableStateOf<String?>(null) }
    var splitPref by remember { mutableStateOf(SplitAxisPreference.AUTO) }

    val activeTree = remember(design.bayLayoutRoot, design.id, design.spec) {
        design.bayLayoutRoot ?: BayLayoutTree.buildDefaultTreeForDesign(design)
    }

    val latestDesign by rememberUpdatedState(design)
    val latestMode by rememberUpdatedState(mode)
    val latestShapePartId by rememberUpdatedState(selectedPartIdForShape)
    val latestSplitPref by rememberUpdatedState(splitPref)
    val latestOnSelectComp by rememberUpdatedState(onSelectCompartment)
    val latestOnSplitBay by rememberUpdatedState(onSplitBay)
    val latestOnDeleteBay by rememberUpdatedState(onDeleteBay)
    val latestOnResizeSplit by rememberUpdatedState(onResizeBaySplitRatio)
    val latestOnResizeOverall by rememberUpdatedState(onResizeOverall)
    val latestOnUpdateRadius by rememberUpdatedState(onUpdateTopShapeRadius)

    val density = LocalDensity.current
    val edgeHitRadiusPx = with(density) { 28.dp.toPx() }
    val buttonHitExtraPx = with(density) { 10.dp.toPx() }

    val paperBg = Color(0xFFFAF5EE)
    val gridColor = Color(0xFFE7DDD0)
    val woodStroke = LightPrimary
    val woodFill = Color(0xFFEDE0CF)
    val bayFill = Color(0xFFF6EFE4)
    val selectedFill = LightAccent.copy(alpha = 0.22f)
    val handleColor = LightAccent
    val deleteRed = Color(0xFFB9382C)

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
                        var tappedDeleteId: String? = null
                        var tappedSplitLeaf: LeafButtonHit? = null
                        var draggedSplit: SplitEdgeHandleHit? = null
                        var moved = false

                        // Priority 1: Top-right × delete button
                        // Priority 2: Center + split button
                        // Priority 3: Interior split edge-center handles
                        // Priority 4: Outer 4 edge-center handles
                        // Priority 5: Pan background / Pinch zoom
                        if (curMode == BlueprintMode.FRONT_ELEVATION) {
                            val hitDelete = layoutRef.deleteButtons.minByOrNull {
                                hypot(it.center.x - downPos.x, it.center.y - downPos.y)
                            }
                            if (hitDelete != null &&
                                hypot(hitDelete.center.x - downPos.x, hitDelete.center.y - downPos.y) <= hitDelete.radiusPx + buttonHitExtraPx
                            ) {
                                dragTarget = DragTarget.NONE
                                tappedDeleteId = hitDelete.leafId
                            } else {
                                val hitPlus = layoutRef.plusButtons.minByOrNull {
                                    hypot(it.center.x - downPos.x, it.center.y - downPos.y)
                                }
                                if (hitPlus != null &&
                                    hypot(hitPlus.center.x - downPos.x, hitPlus.center.y - downPos.y) <= hitPlus.radiusPx + buttonHitExtraPx
                                ) {
                                    dragTarget = DragTarget.NONE
                                    tappedSplitLeaf = hitPlus
                                } else {
                                    val hitSplit = layoutRef.splitHandles.minByOrNull {
                                        hypot(it.center.x - downPos.x, it.center.y - downPos.y)
                                    }
                                    if (hitSplit != null &&
                                        hypot(hitSplit.center.x - downPos.x, hitSplit.center.y - downPos.y) <= edgeHitRadiusPx
                                    ) {
                                        dragTarget = DragTarget.SPLIT_EDGE
                                        draggedSplit = hitSplit
                                    } else {
                                        dragTarget = hitTestOuterEdge(
                                            downPos = downPos,
                                            left = layoutRef.outerLeftHandle,
                                            right = layoutRef.outerRightHandle,
                                            top = layoutRef.outerTopHandle,
                                            bottom = layoutRef.outerBottomHandle,
                                            hitRadiusPx = edgeHitRadiusPx,
                                            isTable = false
                                        )
                                    }
                                }
                            }
                        } else {
                            if (layoutRef.cornerHandlePos?.let { hypot(it.x - downPos.x, it.y - downPos.y) <= edgeHitRadiusPx } == true) {
                                dragTarget = DragTarget.CORNER_RADIUS_HANDLE
                            } else {
                                dragTarget = hitTestOuterEdge(
                                    downPos = downPos,
                                    left = layoutRef.outerLeftHandle,
                                    right = layoutRef.outerRightHandle,
                                    top = layoutRef.outerTopHandle,
                                    bottom = layoutRef.outerBottomHandle,
                                    hitRadiusPx = edgeHitRadiusPx,
                                    isTable = true
                                )
                            }
                        }

                        var prevPos = downPos
                        var currentSplitPosMm = draggedSplit?.let {
                            if (it.axis == BaySplitAxis.VERTICAL) it.currentDivMm else it.currentDivMm
                        } ?: 0.0

                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (abs(zoomChange - 1f) > 0.005f) {
                                    zoom = (zoom * zoomChange).coerceIn(0.6f, 2.8f)
                                    moved = true
                                }
                                activeChanges.forEach { it.consume() }
                                continue
                            }

                            val change = activeChanges.first()
                            val delta = change.position - prevPos
                            prevPos = change.position
                            if (!change.positionChanged()) continue
                            if (delta.getDistance() > 3f) moved = true
                            change.consume()

                            val pxPerMm = layoutRef.pxPerMm.coerceAtLeast(0.05f)
                            when (dragTarget) {
                                DragTarget.NONE -> Unit

                                DragTarget.PAN -> {
                                    panOffset += delta
                                }

                                DragTarget.SPLIT_EDGE -> {
                                    val s = draggedSplit ?: continue
                                    val deltaMm = if (s.axis == BaySplitAxis.VERTICAL) {
                                        (delta.x / pxPerMm).toDouble()
                                    } else {
                                        (delta.y / pxPerMm).toDouble()
                                    }
                                    currentSplitPosMm += deltaMm
                                    val newRatio = ((currentSplitPosMm - s.parentStartMm) / s.parentSpanMm.coerceAtLeast(1.0))
                                        .coerceIn(s.minRatio, s.maxRatio)
                                    latestOnResizeSplit(s.splitNodeId, newRatio, s.minRatio, s.maxRatio)
                                    val aMm = (s.parentSpanMm * newRatio).roundToInt()
                                    val bMm = (s.parentSpanMm * (1.0 - newRatio)).roundToInt()
                                    activeDragLabel = if (s.axis == BaySplitAxis.VERTICAL) {
                                        "│ $aMm | $bMm mm"
                                    } else {
                                        "─ $aMm / $bMm mm"
                                    }
                                }

                                DragTarget.OUTER_RIGHT_EDGE,
                                DragTarget.OUTER_LEFT_EDGE -> {
                                    val sign = if (dragTarget == DragTarget.OUTER_RIGHT_EDGE) 1.0 else -1.0
                                    val deltaMm = (delta.x / pxPerMm).toDouble() * sign * 2.0
                                    val newW = (d.spec.overallWidthMm + deltaMm).coerceIn(350.0, 4800.0)
                                    latestOnResizeOverall(newW, d.spec.overallHeightMm, d.spec.overallDepthMm, d.spec.primaryThicknessMm)
                                    activeDragLabel = "W ${newW.roundToInt()} mm"
                                }

                                DragTarget.OUTER_BOTTOM_EDGE,
                                DragTarget.OUTER_TOP_EDGE -> {
                                    val sign = if (dragTarget == DragTarget.OUTER_BOTTOM_EDGE) 1.0 else -1.0
                                    val deltaMm = (delta.y / pxPerMm).toDouble() * sign * 2.0
                                    val newH = (d.spec.overallHeightMm + deltaMm).coerceIn(350.0, 3400.0)
                                    latestOnResizeOverall(d.spec.overallWidthMm, newH, d.spec.overallDepthMm, d.spec.primaryThicknessMm)
                                    activeDragLabel = "H ${newH.roundToInt()} mm"
                                }

                                DragTarget.TABLE_RIGHT_EDGE,
                                DragTarget.TABLE_LEFT_EDGE -> {
                                    val sign = if (dragTarget == DragTarget.TABLE_RIGHT_EDGE) 1.0 else -1.0
                                    val deltaMm = (delta.x / pxPerMm).toDouble() * sign * 2.0
                                    val newW = (d.spec.overallWidthMm + deltaMm).coerceIn(400.0, 4200.0)
                                    latestOnResizeOverall(newW, d.spec.overallHeightMm, d.spec.overallDepthMm, d.spec.primaryThicknessMm)
                                    activeDragLabel = "W ${newW.roundToInt()} mm"
                                }

                                DragTarget.TABLE_BOTTOM_EDGE,
                                DragTarget.TABLE_TOP_EDGE -> {
                                    val sign = if (dragTarget == DragTarget.TABLE_BOTTOM_EDGE) 1.0 else -1.0
                                    val deltaMm = (delta.y / pxPerMm).toDouble() * sign * 2.0
                                    val newD = (d.spec.overallDepthMm + deltaMm).coerceIn(300.0, 2600.0)
                                    latestOnResizeOverall(d.spec.overallWidthMm, d.spec.overallHeightMm, newD, d.spec.primaryThicknessMm)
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
                            }
                        }

                        activeDragLabel = null

                        // Handle button taps or bay selection tap
                        if (!moved) {
                            when {
                                tappedDeleteId != null -> {
                                    latestOnDeleteBay(tappedDeleteId)
                                }

                                tappedSplitLeaf != null -> {
                                    val axis = when (latestSplitPref) {
                                        SplitAxisPreference.VERTICAL -> BaySplitAxis.VERTICAL
                                        SplitAxisPreference.HORIZONTAL -> BaySplitAxis.HORIZONTAL
                                        SplitAxisPreference.AUTO -> BayLayoutTree.suggestAutoAxis(
                                            tappedSplitLeaf.widthMm,
                                            tappedSplitLeaf.heightMm
                                        )
                                    }
                                    latestOnSplitBay(tappedSplitLeaf.leafId, axis)
                                }

                                curMode == BlueprintMode.FRONT_ELEVATION -> {
                                    val hitBox = layoutRef.compartmentBoxes.firstOrNull { box ->
                                        downPos.x in box.left..box.right && downPos.y in box.top..box.bottom
                                    }
                                    latestOnSelectComp(hitBox?.id)
                                }
                            }
                        }
                    }
                }
        ) {
            drawArchitecturalGrid(gridColor)

            if (mode == BlueprintMode.FRONT_ELEVATION) {
                drawBspFrontElevation(
                    design = design,
                    tree = activeTree,
                    selectedCompartmentId = selectedCompartmentId,
                    panOffset = panOffset,
                    zoom = zoom,
                    woodStroke = woodStroke,
                    woodFill = woodFill,
                    bayFill = bayFill,
                    selectedFill = selectedFill,
                    handleColor = handleColor,
                    deleteRed = deleteRed,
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
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact hint pill / live drag readout
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.92f),
                    shadowElevation = 2.dp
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
                                stringResource(R.string.simple_2d_hint_bsp)
                            } else {
                                stringResource(R.string.simple_2d_hint_top)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LightPrimary
                        )
                    }
                }

                // Compact Split Axis Selector (Auto | │ | ─) in Front Elevation mode
                if (mode == BlueprintMode.FRONT_ELEVATION) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SplitAxisChip(
                            label = stringResource(R.string.simple_split_auto),
                            selected = splitPref == SplitAxisPreference.AUTO,
                            onClick = { splitPref = SplitAxisPreference.AUTO },
                            testTag = "split_pref_auto"
                        )
                        SplitAxisChip(
                            label = stringResource(R.string.simple_split_vertical),
                            selected = splitPref == SplitAxisPreference.VERTICAL,
                            onClick = { splitPref = SplitAxisPreference.VERTICAL },
                            testTag = "split_pref_vertical"
                        )
                        SplitAxisChip(
                            label = stringResource(R.string.simple_split_horizontal),
                            selected = splitPref == SplitAxisPreference.HORIZONTAL,
                            onClick = { splitPref = SplitAxisPreference.HORIZONTAL },
                            testTag = "split_pref_horizontal"
                        )
                    }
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

@Composable
private fun SplitAxisChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) LightPrimary else Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (selected) LightPrimary else LightPrimary.copy(alpha = 0.25f)),
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else LightPrimary
            )
        }
    }
}

private fun hitTestOuterEdge(
    downPos: Offset,
    left: Offset?,
    right: Offset?,
    top: Offset?,
    bottom: Offset?,
    hitRadiusPx: Float,
    isTable: Boolean
): DragTarget {
    val candidates = listOfNotNull(
        left?.let { (if (isTable) DragTarget.TABLE_LEFT_EDGE else DragTarget.OUTER_LEFT_EDGE) to it },
        right?.let { (if (isTable) DragTarget.TABLE_RIGHT_EDGE else DragTarget.OUTER_RIGHT_EDGE) to it },
        top?.let { (if (isTable) DragTarget.TABLE_TOP_EDGE else DragTarget.OUTER_TOP_EDGE) to it },
        bottom?.let { (if (isTable) DragTarget.TABLE_BOTTOM_EDGE else DragTarget.OUTER_BOTTOM_EDGE) to it }
    )
    val best = candidates.minByOrNull { hypot(it.second.x - downPos.x, it.second.y - downPos.y) }
    return if (best != null && hypot(best.second.x - downPos.x, best.second.y - downPos.y) <= hitRadiusPx) {
        best.first
    } else {
        DragTarget.PAN
    }
}

private data class CompartmentBox(val id: String, val left: Float, val top: Float, val right: Float, val bottom: Float)

private data class LeafButtonHit(
    val leafId: String,
    val center: Offset,
    val radiusPx: Float,
    val widthMm: Double = 0.0,
    val heightMm: Double = 0.0
)

private data class SplitEdgeHandleHit(
    val splitNodeId: String,
    val axis: BaySplitAxis,
    val center: Offset,
    val parentStartMm: Double,
    val parentSpanMm: Double,
    val currentDivMm: Double,
    val minRatio: Double,
    val maxRatio: Double
)

private class CanvasLayoutCache {
    var pxPerMm: Float = 0.2f
    val compartmentBoxes = mutableListOf<CompartmentBox>()
    val plusButtons = mutableListOf<LeafButtonHit>()
    val deleteButtons = mutableListOf<LeafButtonHit>()
    val splitHandles = mutableListOf<SplitEdgeHandleHit>()
    var outerLeftHandle: Offset? = null
    var outerRightHandle: Offset? = null
    var outerTopHandle: Offset? = null
    var outerBottomHandle: Offset? = null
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

private fun DrawScope.drawEdgePillHandle(
    center: Offset,
    isVerticalEdge: Boolean,
    fillColor: Color,
    strokeColor: Color
) {
    val w = if (isVerticalEdge) 22f else 54f
    val h = if (isVerticalEdge) 54f else 22f
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(11f, 11f)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(11f, 11f),
        style = Stroke(width = 2.4f)
    )
    val grip = Color(0xFF231508)
    if (isVerticalEdge) {
        drawLine(grip, Offset(center.x - 3.5f, center.y - 11f), Offset(center.x - 3.5f, center.y + 11f), 2.2f, StrokeCap.Round)
        drawLine(grip, Offset(center.x + 3.5f, center.y - 11f), Offset(center.x + 3.5f, center.y + 11f), 2.2f, StrokeCap.Round)
    } else {
        drawLine(grip, Offset(center.x - 11f, center.y - 3.5f), Offset(center.x + 11f, center.y - 3.5f), 2.2f, StrokeCap.Round)
        drawLine(grip, Offset(center.x - 11f, center.y + 3.5f), Offset(center.x + 11f, center.y + 3.5f), 2.2f, StrokeCap.Round)
    }
}

private fun DrawScope.drawBspFrontElevation(
    design: DesignModel,
    tree: com.bilal.woodworks.domain.model.BayNode,
    selectedCompartmentId: String?,
    panOffset: Offset,
    zoom: Float,
    woodStroke: Color,
    woodFill: Color,
    bayFill: Color,
    selectedFill: Color,
    handleColor: Color,
    deleteRed: Color,
    cache: CanvasLayoutCache
) {
    cache.compartmentBoxes.clear()
    cache.plusButtons.clear()
    cache.deleteButtons.clear()
    cache.splitHandles.clear()
    cache.cornerHandlePos = null

    val totalW = design.spec.overallWidthMm.coerceAtLeast(300.0)
    val totalH = design.spec.overallHeightMm.coerceAtLeast(300.0)
    val bounds = BayLayoutTree.interiorBoundsMm(design)
    val margin = 68f
    val availW = (size.width - margin * 2f).coerceAtLeast(80f)
    val availH = (size.height - margin * 2f).coerceAtLeast(80f)
    val scale = minOf(availW / totalW.toFloat(), availH / totalH.toFloat()) * zoom
    cache.pxPerMm = scale

    val drawW = totalW.toFloat() * scale
    val drawH = totalH.toFloat() * scale
    val outerLeft = (size.width - drawW) * 0.5f + panOffset.x
    val outerTop = (size.height - drawH) * 0.5f + panOffset.y
    val outerRight = outerLeft + drawW
    val outerBottom = outerTop + drawH

    // Outer carcass frame
    drawRoundRect(
        color = woodFill,
        topLeft = Offset(outerLeft, outerTop),
        size = Size(drawW, drawH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = woodStroke,
        topLeft = Offset(outerLeft, outerTop),
        size = Size(drawW, drawH),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 4.5f)
    )

    val (leaves, edges) = BayLayoutTree.computeLayout(
        root = tree,
        leftMm = bounds.leftMm,
        topMm = 0.0,
        rightMm = bounds.rightMm,
        bottomMm = bounds.heightMm,
        thicknessMm = bounds.thicknessMm
    )

    val frameCenterX = (outerLeft + outerRight) * 0.5f
    val innerTopPx = outerTop + (totalH - bounds.topYMm).toFloat() * scale
    fun mmXToPx(xMm: Double): Float = frameCenterX + xMm.toFloat() * scale
    fun mmYToPx(yMm: Double): Float = innerTopPx + yMm.toFloat() * scale

    val canDelete = leaves.size > 1
    val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(90, 52, 24)
        textSize = 22f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    // 1. Draw every leaf compartment with center + split button and top-right × delete icon
    leaves.forEach { leaf ->
        val l = mmXToPx(leaf.leftMm)
        val t = mmYToPx(leaf.topMm)
        val r = mmXToPx(leaf.rightMm)
        val b = mmYToPx(leaf.bottomMm)
        val wPx = (r - l).coerceAtLeast(12f)
        val hPx = (b - t).coerceAtLeast(12f)
        val isSel = leaf.id == selectedCompartmentId

        cache.compartmentBoxes.add(CompartmentBox(leaf.id, l, t, r, b))

        drawRect(
            color = if (isSel) selectedFill else bayFill,
            topLeft = Offset(l, t),
            size = Size(wPx, hPx)
        )
        drawRect(
            color = if (isSel) handleColor else woodStroke.copy(alpha = 0.65f),
            topLeft = Offset(l, t),
            size = Size(wPx, hPx),
            style = Stroke(width = if (isSel) 3.5f else 2f)
        )

        val cx = (l + r) * 0.5f
        val cy = (t + b) * 0.5f

        // Dimension readout when bay has comfortable room
        if (wPx >= 95f && hPx >= 95f) {
            labelPaint.textSize = (minOf(wPx, hPx) * 0.12f).coerceIn(16f, 24f)
            drawContext.canvas.nativeCanvas.drawText(
                "${leaf.widthMm.roundToInt()}×${leaf.heightMm.roundToInt()}",
                cx,
                (cy - (minOf(wPx, hPx) * 0.22f).coerceIn(24f, 44f)).coerceAtLeast(t + 26f),
                labelPaint
            )
        }

        // Center + Split button
        val plusR = (minOf(wPx, hPx) * 0.17f).coerceIn(18f, 30f)
        drawCircle(color = Color.White, radius = plusR + 3f, center = Offset(cx, cy))
        drawCircle(color = woodStroke, radius = plusR, center = Offset(cx, cy))
        val crossArm = plusR * 0.48f
        drawLine(Color.White, Offset(cx - crossArm, cy), Offset(cx + crossArm, cy), 4f, StrokeCap.Round)
        drawLine(Color.White, Offset(cx, cy - crossArm), Offset(cx, cy + crossArm), 4f, StrokeCap.Round)
        cache.plusButtons.add(
            LeafButtonHit(
                leafId = leaf.id,
                center = Offset(cx, cy),
                radiusPx = plusR + 4f,
                widthMm = leaf.widthMm,
                heightMm = leaf.heightMm
            )
        )

        // Top-right × Delete button (when compartment can be deleted)
        if (canDelete) {
            val delR = (minOf(wPx, hPx) * 0.12f).coerceIn(14f, 22f)
            val delInset = delR + 8f
            val delCenter = Offset(
                (r - delInset).coerceAtLeast(cx + 8f),
                (t + delInset).coerceAtMost(cy - 8f)
            )
            drawCircle(color = Color.White, radius = delR + 2.5f, center = delCenter)
            drawCircle(color = deleteRed, radius = delR, center = delCenter)
            val xArm = delR * 0.42f
            drawLine(Color.White, Offset(delCenter.x - xArm, delCenter.y - xArm), Offset(delCenter.x + xArm, delCenter.y + xArm), 3.4f, StrokeCap.Round)
            drawLine(Color.White, Offset(delCenter.x + xArm, delCenter.y - xArm), Offset(delCenter.x - xArm, delCenter.y + xArm), 3.4f, StrokeCap.Round)
            cache.deleteButtons.add(
                LeafButtonHit(
                    leafId = leaf.id,
                    center = delCenter,
                    radiusPx = delR + 4f
                )
            )
        }
    }

    // 2. Draw interior divider/shelf boards + edge-center pan/drag handles
    edges.forEach { edge ->
        val p1 = Offset(mmXToPx(edge.x1Mm), mmYToPx(edge.y1Mm))
        val p2 = Offset(mmXToPx(edge.x2Mm), mmYToPx(edge.y2Mm))
        val center = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
        val boardStrokeW = (bounds.thicknessMm.toFloat() * scale).coerceIn(4f, 14f)
        drawLine(woodFill, p1, p2, strokeWidth = boardStrokeW)
        drawLine(woodStroke, p1, p2, strokeWidth = 3f)

        val isVert = edge.axis == BaySplitAxis.VERTICAL
        drawEdgePillHandle(center = center, isVerticalEdge = isVert, fillColor = handleColor, strokeColor = woodStroke)
        cache.splitHandles.add(
            SplitEdgeHandleHit(
                splitNodeId = edge.splitNodeId,
                axis = edge.axis,
                center = center,
                parentStartMm = edge.parentStartMm,
                parentSpanMm = edge.parentSpanMm,
                currentDivMm = if (isVert) edge.x1Mm else edge.y1Mm,
                minRatio = edge.minRatio,
                maxRatio = edge.maxRatio
            )
        )
    }

    // 3. Outer 4 edge-center handles (dead center on Top, Bottom, Left, Right edges)
    val outerLeftH = Offset(outerLeft, (outerTop + outerBottom) * 0.5f)
    val outerRightH = Offset(outerRight, (outerTop + outerBottom) * 0.5f)
    val outerTopH = Offset((outerLeft + outerRight) * 0.5f, outerTop)
    val outerBottomH = Offset((outerLeft + outerRight) * 0.5f, outerBottom)

    drawEdgePillHandle(outerLeftH, isVerticalEdge = true, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(outerRightH, isVerticalEdge = true, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(outerTopH, isVerticalEdge = false, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(outerBottomH, isVerticalEdge = false, fillColor = handleColor, strokeColor = woodStroke)

    cache.outerLeftHandle = outerLeftH
    cache.outerRightHandle = outerRightH
    cache.outerTopHandle = outerTopH
    cache.outerBottomHandle = outerBottomH

    // Overall W & H callouts
    val dimPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(90, 52, 24)
        textSize = 26f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(
        "W ${ArUnits.formatMm(totalW)}  (${ArUnits.formatFeetInches(totalW)})",
        (outerLeft + outerRight) * 0.5f,
        outerBottom + 44f,
        dimPaint
    )
    drawContext.canvas.nativeCanvas.drawText(
        "H ${ArUnits.formatMm(totalH)}",
        (outerLeft + outerRight) * 0.5f,
        outerTop - 24f,
        dimPaint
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
    cache.compartmentBoxes.clear()
    cache.plusButtons.clear()
    cache.deleteButtons.clear()
    cache.splitHandles.clear()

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

    // Handles dead center on ALL 4 edges
    val lHandle = Offset(cx - drawW * 0.5f, cy)
    val rHandle = Offset(cx + drawW * 0.5f, cy)
    val tHandle = Offset(cx, cy - drawD * 0.5f)
    val bHandle = Offset(cx, cy + drawD * 0.5f)
    drawEdgePillHandle(lHandle, isVerticalEdge = true, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(rHandle, isVerticalEdge = true, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(tHandle, isVerticalEdge = false, fillColor = handleColor, strokeColor = woodStroke)
    drawEdgePillHandle(bHandle, isVerticalEdge = false, fillColor = handleColor, strokeColor = woodStroke)
    cache.outerLeftHandle = lHandle
    cache.outerRightHandle = rHandle
    cache.outerTopHandle = tHandle
    cache.outerBottomHandle = bHandle

    // Corner radius handle (top-right corner inset)
    val cornerInset = (radiusMm.toFloat() * scale).coerceIn(14f, minOf(drawW, drawD) * 0.42f)
    val cHandle = Offset(cx + drawW * 0.5f - cornerInset * 0.55f, cy - drawD * 0.5f + cornerInset * 0.55f)
    drawCircle(Color.White, radius = 16f, center = cHandle)
    drawCircle(LightPrimary, radius = 16f, center = cHandle, style = Stroke(3.5f))
    cache.cornerHandlePos = cHandle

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
