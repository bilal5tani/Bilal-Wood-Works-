package com.bilal.woodworks.domain.model

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** Axis along which a compartment ("khana") is split into two parts. */
@Serializable
enum class BaySplitAxis {
    /** Vertical partition board creating Left (first) and Right (second) compartments. */
    VERTICAL,

    /** Horizontal shelf board creating Top (first) and Bottom (second) compartments. */
    HORIZONTAL
}

/**
 * Recursive binary space-partitioning (BSP) tree representing nested furniture compartments.
 * Every leaf is an editable "khana" with a center `+` split button and (when siblings exist)
 * a top-right `×` delete button. Every internal node defines a shared draggable divider/shelf edge.
 */
@Serializable
data class BayNode(
    val id: String,
    val splitAxis: BaySplitAxis? = null,
    /** Fraction of parent interior span assigned to [first] child (clamped 0.15..0.85). */
    val splitRatio: Double = 0.5,
    val first: BayNode? = null,
    val second: BayNode? = null
) {
    val isLeaf: Boolean get() = splitAxis == null || first == null || second == null
}

/** Computed rectangle (in mm, Y measured downward from interior top) for a leaf compartment. */
data class ComputedBayRect(
    val id: String,
    val leftMm: Double,
    val topMm: Double,
    val rightMm: Double,
    val bottomMm: Double
) {
    val widthMm: Double get() = (rightMm - leftMm).coerceAtLeast(0.0)
    val heightMm: Double get() = (bottomMm - topMm).coerceAtLeast(0.0)
    val centerXMm: Double get() = (leftMm + rightMm) * 0.5
    val centerYMm: Double get() = (topMm + bottomMm) * 0.5
}

/** Computed interior divider or shelf edge corresponding to an internal [BayNode]. */
data class ComputedSplitEdge(
    val splitNodeId: String,
    val axis: BaySplitAxis,
    val x1Mm: Double,
    val y1Mm: Double,
    val x2Mm: Double,
    val y2Mm: Double,
    val parentStartMm: Double,
    val parentSpanMm: Double,
    val firstSpanMm: Double,
    val secondSpanMm: Double,
    val minRatio: Double,
    val maxRatio: Double
) {
    val centerXMm: Double get() = (x1Mm + x2Mm) * 0.5
    val centerYMm: Double get() = (y1Mm + y2Mm) * 0.5
}

/** Pure math & tree helpers driving both the 2D interactive canvas and 3D WoodPart sync. */
object BayLayoutTree {

    const val BAY_TREE_GROUP_ID = "bay_tree"
    private const val MIN_CHILD_MM = 95.0
    private const val MIN_RATIO = 0.12
    private const val MAX_RATIO = 0.88

    fun newRoot(id: String = "bay_root"): BayNode = BayNode(id = id)

    fun countLeaves(node: BayNode): Int {
        if (node.isLeaf) return 1
        return countLeaves(node.first!!) + countLeaves(node.second!!)
    }

    /** Splits [targetLeafId] into two equal parts along [axis]. */
    fun splitLeaf(node: BayNode, targetLeafId: String, axis: BaySplitAxis): BayNode {
        if (node.isLeaf) {
            if (node.id != targetLeafId) return node
            val id1 = "bay_${UUID.randomUUID().toString().take(8)}"
            val id2 = "bay_${UUID.randomUUID().toString().take(8)}"
            return node.copy(
                splitAxis = axis,
                splitRatio = 0.5,
                first = BayNode(id = id1),
                second = BayNode(id = id2)
            )
        }
        return node.copy(
            first = splitLeaf(node.first!!, targetLeafId, axis),
            second = splitLeaf(node.second!!, targetLeafId, axis)
        )
    }

    /** Deletes [targetLeafId] by promoting its sibling cleanly into the parent's slot. */
    fun deleteLeaf(root: BayNode, targetLeafId: String): BayNode {
        if (root.isLeaf) return root
        val (updated, _) = deleteRec(root, targetLeafId)
        return updated ?: root
    }

    private fun deleteRec(node: BayNode, targetLeafId: String): Pair<BayNode?, Boolean> {
        if (node.isLeaf) {
            return if (node.id == targetLeafId) null to true else node to false
        }
        val (newFirst, deletedInFirst) = deleteRec(node.first!!, targetLeafId)
        if (deletedInFirst) {
            return (newFirst?.let { node.copy(first = it) } ?: node.second) to true
        }
        val (newSecond, deletedInSecond) = deleteRec(node.second!!, targetLeafId)
        if (deletedInSecond) {
            return (newSecond?.let { node.copy(second = it) } ?: node.first) to true
        }
        return node to false
    }

    /** Updates [splitRatio] on the internal node with [splitNodeId]. */
    fun updateSplitRatio(
        node: BayNode,
        splitNodeId: String,
        newRatio: Double,
        minRatio: Double = MIN_RATIO,
        maxRatio: Double = MAX_RATIO
    ): BayNode {
        if (node.isLeaf) return node
        if (node.id == splitNodeId) {
            val lo = minRatio.coerceIn(0.08, 0.48)
            val hi = maxRatio.coerceIn(0.52, 0.92)
            return node.copy(splitRatio = newRatio.coerceIn(lo, hi))
        }
        return node.copy(
            first = updateSplitRatio(node.first!!, splitNodeId, newRatio, minRatio, maxRatio),
            second = updateSplitRatio(node.second!!, splitNodeId, newRatio, minRatio, maxRatio)
        )
    }

    /** Auto-picks split orientation: wide compartments split Left/Right, tall split Top/Bottom. */
    fun suggestAutoAxis(widthMm: Double, heightMm: Double): BaySplitAxis =
        if (widthMm >= heightMm * 0.9) BaySplitAxis.VERTICAL else BaySplitAxis.HORIZONTAL

    /** Computes all leaf rectangles and interior split edges inside the given interior bounds. */
    fun computeLayout(
        root: BayNode,
        leftMm: Double,
        topMm: Double,
        rightMm: Double,
        bottomMm: Double,
        thicknessMm: Double
    ): Pair<List<ComputedBayRect>, List<ComputedSplitEdge>> {
        val leaves = mutableListOf<ComputedBayRect>()
        val edges = mutableListOf<ComputedSplitEdge>()
        collectLayout(root, leftMm, topMm, rightMm, bottomMm, thicknessMm, leaves, edges)
        return leaves to edges
    }

    private fun collectLayout(
        node: BayNode,
        left: Double,
        top: Double,
        right: Double,
        bottom: Double,
        t: Double,
        leaves: MutableList<ComputedBayRect>,
        edges: MutableList<ComputedSplitEdge>
    ) {
        if (node.isLeaf) {
            leaves.add(ComputedBayRect(node.id, left, top, right, bottom))
            return
        }
        val ratio = node.splitRatio.coerceIn(MIN_RATIO, MAX_RATIO)
        val halfT = (t * 0.5).coerceAtLeast(1.0)
        if (node.splitAxis == BaySplitAxis.VERTICAL) {
            val span = (right - left).coerceAtLeast(1.0)
            val minR = (MIN_CHILD_MM / span).coerceIn(MIN_RATIO, 0.45)
            val maxR = (1.0 - minR).coerceIn(0.55, MAX_RATIO)
            val safeRatio = ratio.coerceIn(minR, maxR)
            val divX = left + span * safeRatio
            val leftEnd = (divX - halfT).coerceAtLeast(left + 1.0)
            val rightStart = (divX + halfT).coerceAtMost(right - 1.0)

            edges.add(
                ComputedSplitEdge(
                    splitNodeId = node.id,
                    axis = BaySplitAxis.VERTICAL,
                    x1Mm = divX,
                    y1Mm = top,
                    x2Mm = divX,
                    y2Mm = bottom,
                    parentStartMm = left,
                    parentSpanMm = span,
                    firstSpanMm = (leftEnd - left).coerceAtLeast(0.0),
                    secondSpanMm = (right - rightStart).coerceAtLeast(0.0),
                    minRatio = minR,
                    maxRatio = maxR
                )
            )
            collectLayout(node.first!!, left, top, leftEnd, bottom, t, leaves, edges)
            collectLayout(node.second!!, rightStart, top, right, bottom, t, leaves, edges)
        } else {
            val span = (bottom - top).coerceAtLeast(1.0)
            val minR = (MIN_CHILD_MM / span).coerceIn(MIN_RATIO, 0.45)
            val maxR = (1.0 - minR).coerceIn(0.55, MAX_RATIO)
            val safeRatio = ratio.coerceIn(minR, maxR)
            val divY = top + span * safeRatio
            val topEnd = (divY - halfT).coerceAtLeast(top + 1.0)
            val bottomStart = (divY + halfT).coerceAtMost(bottom - 1.0)

            edges.add(
                ComputedSplitEdge(
                    splitNodeId = node.id,
                    axis = BaySplitAxis.HORIZONTAL,
                    x1Mm = left,
                    y1Mm = divY,
                    x2Mm = right,
                    y2Mm = divY,
                    parentStartMm = top,
                    parentSpanMm = span,
                    firstSpanMm = (topEnd - top).coerceAtLeast(0.0),
                    secondSpanMm = (bottom - bottomStart).coerceAtLeast(0.0),
                    minRatio = minR,
                    maxRatio = maxR
                )
            )
            collectLayout(node.first!!, left, top, right, topEnd, t, leaves, edges)
            collectLayout(node.second!!, left, bottomStart, right, bottom, t, leaves, edges)
        }
    }

    /**
     * Builds an initial [BayNode] matching an existing design's compartments / columns
     * so users can immediately split, resize, or delete existing bays in 2D Layout.
     */
    fun buildDefaultTreeForDesign(design: DesignModel): BayNode {
        design.bayLayoutRoot?.let { return it }
        return when (val spec = design.spec) {
            is ProductSpec.AlmariSpec -> {
                if (spec.compartments.isEmpty()) newRoot()
                else chainSplits(
                    spans = spec.compartments.map { it.widthMm.coerceAtLeast(100.0) },
                    ids = spec.compartments.map { it.id },
                    axis = BaySplitAxis.VERTICAL
                )
            }

            is ProductSpec.KitchenCabinetSpec -> {
                if (spec.units.isEmpty()) newRoot()
                else chainSplits(
                    spans = spec.units.map { it.widthMm.coerceAtLeast(100.0) },
                    ids = spec.units.map { it.id },
                    axis = BaySplitAxis.VERTICAL
                )
            }

            is ProductSpec.ShelfRackSpec -> {
                val cols = spec.columnWidthsMm.ifEmpty { listOf(spec.overallWidthMm) }
                val rows = spec.rowHeightsMm.ifEmpty { listOf(spec.overallHeightMm) }
                val rowIds = rows.indices.map { "row_$it" }
                val colNodes = cols.indices.map { cIdx ->
                    chainSplits(
                        spans = rows.map { it.coerceAtLeast(80.0) },
                        ids = rowIds.map { "${it}_c$cIdx" },
                        axis = BaySplitAxis.HORIZONTAL
                    )
                }
                chainNodes(
                    spans = cols.map { it.coerceAtLeast(100.0) },
                    nodes = colNodes,
                    axis = BaySplitAxis.VERTICAL
                )
            }

            else -> newRoot()
        }
    }

    private fun chainSplits(spans: List<Double>, ids: List<String>, axis: BaySplitAxis): BayNode {
        val nodes = ids.map { BayNode(id = it) }
        return chainNodes(spans, nodes, axis)
    }

    private fun chainNodes(spans: List<Double>, nodes: List<BayNode>, axis: BaySplitAxis): BayNode {
        require(nodes.isNotEmpty())
        if (nodes.size == 1) return nodes.first()
        val firstSpan = spans.first().coerceAtLeast(1.0)
        val restSpans = spans.drop(1)
        val total = firstSpan + restSpans.sum().coerceAtLeast(1.0)
        val ratio = (firstSpan / total).coerceIn(MIN_RATIO, MAX_RATIO)
        return BayNode(
            id = "split_${UUID.randomUUID().toString().take(8)}",
            splitAxis = axis,
            splitRatio = ratio,
            first = nodes.first(),
            second = chainNodes(restSpans, nodes.drop(1), axis)
        )
    }

    /** Computes the interior cavity bounds (in mm) inside the outer carcass/frame. */
    fun interiorBoundsMm(design: DesignModel): InteriorBoundsMm {
        val spec = design.spec
        val t = spec.primaryThicknessMm.coerceIn(10.0, 40.0)
        val w = spec.overallWidthMm.coerceAtLeast(300.0)
        val h = spec.overallHeightMm.coerceAtLeast(300.0)
        val d = spec.overallDepthMm.coerceAtLeast(160.0)
        val plinth = when (spec) {
            is ProductSpec.AlmariSpec -> spec.plinthHeightMm.coerceAtLeast(0.0)
            is ProductSpec.KitchenCabinetSpec -> spec.plinthHeightMm.coerceAtLeast(0.0)
            else -> 0.0
        }
        val topDeduction = when (spec) {
            is ProductSpec.KitchenCabinetSpec -> spec.countertopThicknessMm.coerceAtLeast(t)
            else -> t
        }
        val bottomY = plinth + t
        val topY = (h - topDeduction).coerceAtLeast(bottomY + 120.0)
        return InteriorBoundsMm(
            leftMm = -w * 0.5 + t,
            rightMm = w * 0.5 - t,
            bottomYMm = bottomY,
            topYMm = topY,
            depthMm = (d - 16.0).coerceAtLeast(120.0),
            thicknessMm = t
        )
    }

    data class InteriorBoundsMm(
        val leftMm: Double,
        val rightMm: Double,
        val bottomYMm: Double,
        val topYMm: Double,
        val depthMm: Double,
        val thicknessMm: Double
    ) {
        val widthMm: Double get() = (rightMm - leftMm).coerceAtLeast(100.0)
        val heightMm: Double get() = (topYMm - bottomYMm).coerceAtLeast(100.0)
    }

    /**
     * Converts the recursive [BayNode] split edges into real 3D [WoodPart] boards
     * (vertical partitions + horizontal shelves) matching the app's exact rotation conventions.
     * Preserves outer carcass/frame boards untouched.
     */
    fun applyTreeToDesignParts(design: DesignModel, root: BayNode): List<WoodPart> {
        val bounds = interiorBoundsMm(design)
        // Compute layout with top=0, bottom=innerHeight (Y downwards in 2D blueprint)
        val (_, edges) = computeLayout(
            root = root,
            leftMm = bounds.leftMm,
            topMm = 0.0,
            rightMm = bounds.rightMm,
            bottomMm = bounds.heightMm,
            thicknessMm = bounds.thicknessMm
        )

        val t = bounds.thicknessMm
        val d = bounds.depthMm
        val matId = design.spec.primaryMaterialId

        val newInteriorParts = edges.mapIndexed { idx, edge ->
            if (edge.axis == BaySplitAxis.VERTICAL) {
                val partH = (edge.y2Mm - edge.y1Mm).coerceAtLeast(40.0)
                val worldCenterY = bounds.topYMm - edge.centerYMm
                WoodPart(
                    id = "bay_part_${edge.splitNodeId}",
                    name = "Divider ${idx + 1} (${partH.roundToInt()}mm)",
                    groupId = BAY_TREE_GROUP_ID,
                    role = PartRole.PARTITION,
                    lengthMm = partH,
                    widthMm = d,
                    thicknessMm = t,
                    positionMm = Vector3Mm(edge.centerXMm, worldCenterY, 0.0),
                    rotationDeg = RotationDeg(ry = 90.0),
                    materialId = matId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(left = true),
                    grainDirection = GrainDirection.NONE
                )
            } else {
                val partW = (edge.x2Mm - edge.x1Mm).coerceAtLeast(40.0)
                val worldCenterY = bounds.topYMm - edge.centerYMm
                WoodPart(
                    id = "bay_part_${edge.splitNodeId}",
                    name = "Shelf ${idx + 1} (${partW.roundToInt()}mm)",
                    groupId = BAY_TREE_GROUP_ID,
                    role = PartRole.SHELF,
                    lengthMm = partW,
                    widthMm = (d - 6.0).coerceAtLeast(100.0),
                    thicknessMm = t,
                    positionMm = Vector3Mm(edge.centerXMm, worldCenterY, -3.0),
                    rotationDeg = RotationDeg(rx = 90.0),
                    materialId = matId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true),
                    grainDirection = GrainDirection.NONE
                )
            }
        }

        // Remove previously generated bay_tree boards AND legacy auto partitions/shelves
        // on parametric cabinets so there are never duplicate overlapping boards in 3D.
        val isParametricCabinet = design.spec is ProductSpec.AlmariSpec ||
            design.spec is ProductSpec.KitchenCabinetSpec ||
            design.spec is ProductSpec.ShelfRackSpec
        val preservedOuterParts = design.parts.filter { part ->
            if (part.groupId == BAY_TREE_GROUP_ID) return@filter false
            if (isParametricCabinet && (part.role == PartRole.PARTITION || part.role == PartRole.SHELF)) {
                return@filter false
            }
            true
        }
        return preservedOuterParts + newInteriorParts
    }
}
