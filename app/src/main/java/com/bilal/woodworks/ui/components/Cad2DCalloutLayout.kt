package com.bilal.woodworks.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal enum class CalloutSide {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM
}

internal data class CalloutPillSize(
    val widthPx: Float,
    val heightPx: Float
)

/**
 * Projected 2D footprint and depth information for a single part inside an orthographic 2D view
 * (Front, Back, Top, Bottom, Left Side, Right Side).
 *
 * [frontDepth] is the maximum dot product of the part's 8 world corners with the unit vector
 * pointing toward the camera (`cameraEye - cameraTarget`). Higher means closer to the viewer.
 */
internal data class ProjectedPart2D(
    val id: String,
    val title: String,
    val dimsText: String,
    val isSelected: Boolean,
    val screenRect: Rect,
    val frontDepth: Float,
    val backDepth: Float,
    val areaScore: Float
)

internal data class PlacedCallout2D(
    val part: ProjectedPart2D,
    val side: CalloutSide,
    val badgeRect: Rect,
    val anchorPx: Offset,
    val elbowPx: Offset,
    val shelfStartPx: Offset
)

/**
 * Pure, deterministic 2D CAD callout visibility filtering and 4-side non-overlapping stacker.
 *
 * Guarantees:
 * 1. Only parts actually visible on the current 2D ortho face (plus any explicitly selected part)
 *    receive callout pills — hidden interior shelves and back faces behind solid panels are dropped.
 * 2. NO callout pill ever overlays on top of the product bounding rectangle ([prodRect]).
 * 3. NO two callout pills overlap each other.
 * 4. Pills are organized cleanly line-by-line along the 4 sides (LEFT, RIGHT, TOP, BOTTOM) with
 *    ordered non-crossing orthogonal leader lines.
 */
internal object Cad2DCalloutLayoutMath {

    private const val DEPTH_BIAS_M = 0.004f // 4mm bias so touching/coplanar panels don't cull each other
    private const val RECT_EDGE_TOL_PX = 1.0f

    /**
     * Filters [parts] down to parts that are genuinely visible from the current orthographic camera.
     * Uses 5-point front-face occlusion sampling against every part sitting closer to the camera.
     */
    fun filterVisibleParts(parts: List<ProjectedPart2D>): List<ProjectedPart2D> {
        if (parts.isEmpty()) return emptyList()
        val eligible = parts.filter { it.isSelected || (it.screenRect.width >= 2f && it.screenRect.height >= 2f) }
        if (eligible.isEmpty()) return emptyList()

        return eligible.filter { candidate ->
            if (candidate.isSelected) return@filter true
            val r = candidate.screenRect
            val samples = listOf(
                Offset(r.center.x, r.center.y),
                Offset(r.left + r.width * 0.22f, r.top + r.height * 0.22f),
                Offset(r.left + r.width * 0.78f, r.top + r.height * 0.22f),
                Offset(r.left + r.width * 0.22f, r.top + r.height * 0.78f),
                Offset(r.left + r.width * 0.78f, r.top + r.height * 0.78f)
            )
            // Keep part if at least 1 of the 5 sample points is NOT occluded by a strictly closer part.
            samples.any { pt ->
                eligible.none { other ->
                    other.id != candidate.id &&
                        other.frontDepth > candidate.frontDepth + DEPTH_BIAS_M &&
                        pt.x > other.screenRect.left + RECT_EDGE_TOL_PX &&
                        pt.x < other.screenRect.right - RECT_EDGE_TOL_PX &&
                        pt.y > other.screenRect.top + RECT_EDGE_TOL_PX &&
                        pt.y < other.screenRect.bottom - RECT_EDGE_TOL_PX
                }
            }
        }
    }

    /**
     * Organizes visible part callout pills cleanly outside [prodRect] on all 4 sides
     * (LEFT column, RIGHT column, TOP stacked rows, BOTTOM stacked rows).
     *
     * Never places a pill over [prodRect] or on top of another pill.
     */
    fun layoutAroundProduct(
        visibleParts: List<ProjectedPart2D>,
        prodRect: Rect,
        viewportW: Float,
        viewportH: Float,
        topSafePx: Float,
        bottomSafePx: Float,
        sidePadPx: Float,
        outerClearancePx: Float,
        rowGapPx: Float,
        colGapPx: Float,
        maxPerSide: Int = 10,
        maxTotal: Int = 16,
        measurePill: (ProjectedPart2D) -> CalloutPillSize
    ): List<PlacedCallout2D> {
        if (visibleParts.isEmpty() || viewportW <= 40f || viewportH <= 40f) return emptyList()

        // Deduplicate tiny slivers & prioritize selected + largest visible parts first.
        val prioritized = visibleParts
            .sortedWith(
                compareByDescending<ProjectedPart2D> { it.isSelected }
                    .thenByDescending { it.areaScore }
            )
            .take(maxTotal)

        val pillSizes = prioritized.associateBy({ it.id }, measurePill)
        val avgPillW = pillSizes.values.map { it.widthPx }.average().toFloat().coerceAtLeast(60f)

        val minX = sidePadPx
        val maxX = (viewportW - sidePadPx).coerceAtLeast(minX + 10f)
        val minY = topSafePx
        val maxY = (viewportH - bottomSafePx).coerceAtLeast(minY + 10f)

        val leftGutterW = (prodRect.left - outerClearancePx - minX).coerceAtLeast(0f)
        val rightGutterW = (maxX - (prodRect.right + outerClearancePx)).coerceAtLeast(0f)
        val topGutterH = (prodRect.top - outerClearancePx - minY).coerceAtLeast(0f)
        val bottomGutterH = (maxY - (prodRect.bottom + outerClearancePx)).coerceAtLeast(0f)

        val canUseLeft = leftGutterW >= min(avgPillW * 0.72f, 92f)
        val canUseRight = rightGutterW >= min(avgPillW * 0.72f, 92f)
        val canUseTop = topGutterH >= 28f
        val canUseBottom = bottomGutterH >= 28f

        val buckets = mutableMapOf(
            CalloutSide.LEFT to mutableListOf<ProjectedPart2D>(),
            CalloutSide.RIGHT to mutableListOf<ProjectedPart2D>(),
            CalloutSide.TOP to mutableListOf<ProjectedPart2D>(),
            CalloutSide.BOTTOM to mutableListOf<ProjectedPart2D>()
        )

        val halfW = (prodRect.width * 0.5f).coerceAtLeast(1f)
        val halfH = (prodRect.height * 0.5f).coerceAtLeast(1f)

        // 1) Initial natural assignment based on where the part sits inside the product silhouette.
        for (part in prioritized) {
            val nx = ((part.screenRect.center.x - prodRect.center.x) / halfW).coerceIn(-1f, 1f)
            val ny = ((part.screenRect.center.y - prodRect.center.y) / halfH).coerceIn(-1f, 1f)
            val natural = when {
                ny <= -0.52f && abs(nx) <= 0.78f -> CalloutSide.TOP
                ny >= 0.52f && abs(nx) <= 0.78f -> CalloutSide.BOTTOM
                nx < 0f -> CalloutSide.LEFT
                else -> CalloutSide.RIGHT
            }
            val chosen = redirectToAvailableSide(
                preferred = natural,
                nx = nx,
                ny = ny,
                canUseLeft = canUseLeft,
                canUseRight = canUseRight,
                canUseTop = canUseTop,
                canUseBottom = canUseBottom,
                topGutterH = topGutterH,
                bottomGutterH = bottomGutterH
            ) ?: continue
            buckets.getValue(chosen).add(part)
        }

        // Trim any side past maxPerSide (keeping highest-priority items, overflowing if room exists).
        val allSides = listOf(CalloutSide.LEFT, CalloutSide.RIGHT, CalloutSide.TOP, CalloutSide.BOTTOM)
        for (side in allSides) {
            val list = buckets.getValue(side)
            if (list.size > maxPerSide) {
                list.subList(maxPerSide, list.size).clear()
            }
        }

        val placed = mutableListOf<PlacedCallout2D>()
        val occupied = mutableListOf<Rect>()

        fun canPlace(rect: Rect): Boolean {
            if (rect.left < minX - 0.5f || rect.right > maxX + 0.5f) return false
            if (rect.top < minY - 0.5f || rect.bottom > maxY + 0.5f) return false
            if (rect.overlaps(prodRect)) return false
            return occupied.none { it.overlaps(rect) }
        }

        // 2) Layout LEFT vertical column (right-aligned right beside prodRect.left - outerClearancePx)
        val leftItems = buckets.getValue(CalloutSide.LEFT).sortedBy { it.screenRect.center.y }
        if (leftItems.isNotEmpty() && canUseLeft) {
            val colRightX = prodRect.left - outerClearancePx
            val totalH = leftItems.sumOf { pillSizes.getValue(it.id).heightPx.toDouble() }.toFloat() +
                rowGapPx * (leftItems.size - 1).coerceAtLeast(0)
            val targetCenterY = leftItems.map { it.screenRect.center.y }.average().toFloat()
            var cursorY = (targetCenterY - totalH * 0.5f).coerceIn(minY, (maxY - totalH).coerceAtLeast(minY))

            for (part in leftItems) {
                val sz = pillSizes.getValue(part.id)
                val pw = sz.widthPx.coerceAtMost(colRightX - minX)
                if (pw < 36f) continue
                val rect = Rect(
                    left = (colRightX - pw).coerceAtLeast(minX),
                    top = cursorY,
                    right = colRightX,
                    bottom = cursorY + sz.heightPx
                )
                if (canPlace(rect)) {
                    val anchor = anchorOnEdge(part.screenRect, CalloutSide.LEFT)
                    val elbowX = (prodRect.left - min(outerClearancePx * 0.42f, 12f))
                    val shelf = Offset(rect.right, rect.center.y)
                    val elbow = Offset(elbowX, shelf.y)
                    placed.add(PlacedCallout2D(part, CalloutSide.LEFT, rect, anchor, elbow, shelf))
                    occupied.add(rect.inflate(2f))
                    cursorY += sz.heightPx + rowGapPx
                } else {
                    // Overflow cleanly into TOP/BOTTOM if column ran out of vertical height
                    val fallbackSide = if (part.screenRect.center.y <= prodRect.center.y && canUseTop) {
                        CalloutSide.TOP
                    } else if (canUseBottom) {
                        CalloutSide.BOTTOM
                    } else {
                        CalloutSide.TOP
                    }
                    buckets.getValue(fallbackSide).add(part)
                }
            }
        }

        // 3) Layout RIGHT vertical column (left-aligned right beside prodRect.right + outerClearancePx)
        val rightItems = buckets.getValue(CalloutSide.RIGHT).sortedBy { it.screenRect.center.y }
        if (rightItems.isNotEmpty() && canUseRight) {
            val colLeftX = prodRect.right + outerClearancePx
            val totalH = rightItems.sumOf { pillSizes.getValue(it.id).heightPx.toDouble() }.toFloat() +
                rowGapPx * (rightItems.size - 1).coerceAtLeast(0)
            val targetCenterY = rightItems.map { it.screenRect.center.y }.average().toFloat()
            var cursorY = (targetCenterY - totalH * 0.5f).coerceIn(minY, (maxY - totalH).coerceAtLeast(minY))

            for (part in rightItems) {
                val sz = pillSizes.getValue(part.id)
                val pw = sz.widthPx.coerceAtMost(maxX - colLeftX)
                if (pw < 36f) continue
                val rect = Rect(
                    left = colLeftX,
                    top = cursorY,
                    right = (colLeftX + pw).coerceAtMost(maxX),
                    bottom = cursorY + sz.heightPx
                )
                if (canPlace(rect)) {
                    val anchor = anchorOnEdge(part.screenRect, CalloutSide.RIGHT)
                    val elbowX = (prodRect.right + min(outerClearancePx * 0.42f, 12f))
                    val shelf = Offset(rect.left, rect.center.y)
                    val elbow = Offset(elbowX, shelf.y)
                    placed.add(PlacedCallout2D(part, CalloutSide.RIGHT, rect, anchor, elbow, shelf))
                    occupied.add(rect.inflate(2f))
                    cursorY += sz.heightPx + rowGapPx
                } else {
                    val fallbackSide = if (part.screenRect.center.y <= prodRect.center.y && canUseTop) {
                        CalloutSide.TOP
                    } else if (canUseBottom) {
                        CalloutSide.BOTTOM
                    } else {
                        CalloutSide.TOP
                    }
                    buckets.getValue(fallbackSide).add(part)
                }
            }
        }

        // 4) Layout TOP organized stacked rows growing cleanly upward from prodRect.top - outerClearancePx
        val topItems = buckets.getValue(CalloutSide.TOP)
            .distinctBy { it.id }
            .sortedWith(compareBy<ProjectedPart2D> { it.screenRect.center.y }.thenBy { it.screenRect.center.x })
        if (topItems.isNotEmpty() && canUseTop) {
            placeHorizontalBandStack(
                items = topItems,
                side = CalloutSide.TOP,
                bandEdgeY = prodRect.top - outerClearancePx,
                minY = minY,
                maxY = prodRect.top - outerClearancePx,
                minX = minX,
                maxX = maxX,
                rowGapPx = rowGapPx,
                colGapPx = colGapPx,
                prodRect = prodRect,
                outerClearancePx = outerClearancePx,
                pillSizes = pillSizes,
                occupied = occupied,
                placed = placed,
                canPlace = ::canPlace
            )
        }

        // 5) Layout BOTTOM organized stacked rows growing cleanly downward from prodRect.bottom + outerClearancePx
        val bottomItems = buckets.getValue(CalloutSide.BOTTOM)
            .distinctBy { it.id }
            .sortedWith(compareByDescending<ProjectedPart2D> { it.screenRect.center.y }.thenBy { it.screenRect.center.x })
        if (bottomItems.isNotEmpty() && canUseBottom) {
            placeHorizontalBandStack(
                items = bottomItems,
                side = CalloutSide.BOTTOM,
                bandEdgeY = prodRect.bottom + outerClearancePx,
                minY = prodRect.bottom + outerClearancePx,
                maxY = maxY,
                minX = minX,
                maxX = maxX,
                rowGapPx = rowGapPx,
                colGapPx = colGapPx,
                prodRect = prodRect,
                outerClearancePx = outerClearancePx,
                pillSizes = pillSizes,
                occupied = occupied,
                placed = placed,
                canPlace = ::canPlace
            )
        }

        return placed
    }

    private fun placeHorizontalBandStack(
        items: List<ProjectedPart2D>,
        side: CalloutSide,
        bandEdgeY: Float,
        minY: Float,
        maxY: Float,
        minX: Float,
        maxX: Float,
        rowGapPx: Float,
        colGapPx: Float,
        prodRect: Rect,
        outerClearancePx: Float,
        pillSizes: Map<String, CalloutPillSize>,
        occupied: MutableList<Rect>,
        placed: MutableList<PlacedCallout2D>,
        canPlace: (Rect) -> Boolean
    ) {
        val availW = (maxX - minX).coerceAtLeast(40f)
        // Group into neat centered rows ordered left-to-right so leader lines stay tidy & uncrossed.
        val rows = mutableListOf<MutableList<ProjectedPart2D>>()
        var curRow = mutableListOf<ProjectedPart2D>()
        var curRowW = 0f
        for (item in items) {
            val w = pillSizes.getValue(item.id).widthPx.coerceAtMost(availW)
            val needed = if (curRow.isEmpty()) w else w + colGapPx
            if (curRow.isNotEmpty() && curRowW + needed > availW) {
                rows.add(curRow.sortedBy { it.screenRect.center.x }.toMutableList())
                curRow = mutableListOf(item)
                curRowW = w
            } else {
                curRow.add(item)
                curRowW += needed
            }
        }
        if (curRow.isNotEmpty()) {
            rows.add(curRow.sortedBy { it.screenRect.center.x }.toMutableList())
        }

        val growUp = side == CalloutSide.TOP
        var edgeCursorY = bandEdgeY

        for (row in rows) {
            val rowH = row.maxOf { pillSizes.getValue(it.id).heightPx }
            val topY = if (growUp) edgeCursorY - rowH else edgeCursorY
            val bottomY = topY + rowH
            if (topY < minY - 0.5f || bottomY > maxY + 0.5f) break

            val rowTotalW = row.sumOf { pillSizes.getValue(it.id).widthPx.coerceAtMost(availW).toDouble() }.toFloat() +
                colGapPx * (row.size - 1).coerceAtLeast(0)
            var cursorX = (prodRect.center.x - rowTotalW * 0.5f).coerceIn(minX, (maxX - rowTotalW).coerceAtLeast(minX))

            var placedAnyInRow = false
            for (part in row) {
                val sz = pillSizes.getValue(part.id)
                val pw = sz.widthPx.coerceAtMost(availW)
                val pillTop = if (growUp) bottomY - sz.heightPx else topY
                val rect = Rect(
                    offset = Offset(cursorX, pillTop),
                    size = Size(pw, sz.heightPx)
                )
                if (canPlace(rect)) {
                    val anchor = anchorOnEdge(part.screenRect, side)
                    val elbowY = if (growUp) {
                        prodRect.top - min(outerClearancePx * 0.42f, 12f)
                    } else {
                        prodRect.bottom + min(outerClearancePx * 0.42f, 12f)
                    }
                    val shelf = if (growUp) Offset(rect.center.x, rect.bottom) else Offset(rect.center.x, rect.top)
                    val elbow = Offset(shelf.x, elbowY)
                    placed.add(PlacedCallout2D(part, side, rect, anchor, elbow, shelf))
                    occupied.add(rect.inflate(2f))
                    placedAnyInRow = true
                }
                cursorX += pw + colGapPx
            }
            if (placedAnyInRow) {
                edgeCursorY = if (growUp) topY - rowGapPx else bottomY + rowGapPx
            }
        }
    }

    private fun redirectToAvailableSide(
        preferred: CalloutSide,
        nx: Float,
        ny: Float,
        canUseLeft: Boolean,
        canUseRight: Boolean,
        canUseTop: Boolean,
        canUseBottom: Boolean,
        topGutterH: Float,
        bottomGutterH: Float
    ): CalloutSide? {
        fun isAvail(s: CalloutSide) = when (s) {
            CalloutSide.LEFT -> canUseLeft
            CalloutSide.RIGHT -> canUseRight
            CalloutSide.TOP -> canUseTop
            CalloutSide.BOTTOM -> canUseBottom
        }
        if (isAvail(preferred)) return preferred

        // Prefer TOP/BOTTOM based on vertical half when left/right side gutters are too narrow on phones.
        val verticalChoice = when {
            ny < -0.1f && canUseTop -> CalloutSide.TOP
            ny > 0.1f && canUseBottom -> CalloutSide.BOTTOM
            topGutterH >= bottomGutterH && canUseTop -> CalloutSide.TOP
            canUseBottom -> CalloutSide.BOTTOM
            canUseTop -> CalloutSide.TOP
            else -> null
        }
        val horizontalChoice = when {
            nx < 0f && canUseLeft -> CalloutSide.LEFT
            nx >= 0f && canUseRight -> CalloutSide.RIGHT
            canUseLeft -> CalloutSide.LEFT
            canUseRight -> CalloutSide.RIGHT
            else -> null
        }
        return when (preferred) {
            CalloutSide.LEFT, CalloutSide.RIGHT -> verticalChoice ?: horizontalChoice
            CalloutSide.TOP, CalloutSide.BOTTOM -> horizontalChoice ?: verticalChoice
        }
    }

    private fun anchorOnEdge(partRect: Rect, side: CalloutSide): Offset {
        val insetX = min(partRect.width * 0.22f, 8f)
        val insetY = min(partRect.height * 0.22f, 8f)
        return when (side) {
            CalloutSide.LEFT -> Offset(partRect.left + insetX, partRect.center.y)
            CalloutSide.RIGHT -> Offset(partRect.right - insetX, partRect.center.y)
            CalloutSide.TOP -> Offset(partRect.center.x, partRect.top + insetY)
            CalloutSide.BOTTOM -> Offset(partRect.center.x, partRect.bottom - insetY)
        }
    }
}
