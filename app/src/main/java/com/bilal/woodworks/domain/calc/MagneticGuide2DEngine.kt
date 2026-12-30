package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.BaySplitAxis
import com.bilal.woodworks.domain.model.ComputedBayRect
import com.bilal.woodworks.domain.model.ComputedSplitEdge
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.abs
import kotlin.math.round

enum class MagneticGuide2DKind {
    CENTER,
    THIRDS,
    ALIGN_EDGE,
    EQUAL_SPAN,
    STEP_INCREMENT,
    EQUAL_SIDES
}

enum class MagneticGuide2DOrientation {
    VERTICAL,
    HORIZONTAL
}

/**
 * A dashed magnetic guide line expressed in 2D blueprint model coordinates (mm).
 * For [MagneticGuide2DOrientation.VERTICAL], [posMm] is X and [startMm]..[endMm] is Y.
 * For [MagneticGuide2DOrientation.HORIZONTAL], [posMm] is Y and [startMm]..[endMm] is X.
 */
data class MagneticGuide2DLine(
    val orientation: MagneticGuide2DOrientation,
    val posMm: Double,
    val startMm: Double,
    val endMm: Double,
    val kind: MagneticGuide2DKind,
    val label: String
)

/**
 * An equal-dimension measurement bar showing matching bay widths or heights.
 */
data class MagneticGuide2DSpan(
    val orientation: MagneticGuide2DOrientation,
    val spanStartMm: Double,
    val spanEndMm: Double,
    val crossPosMm: Double,
    val spanMm: Double,
    val label: String,
    val isReference: Boolean = false
)

data class MagneticGuide2DResult(
    val snappedValueMm: Double,
    val snapKey: String? = null,
    val lines: List<MagneticGuide2DLine> = emptyList(),
    val spans: List<MagneticGuide2DSpan> = emptyList()
) {
    val isSnapped: Boolean get() = snapKey != null
}

/**
 * Pure mm-space magnetic guide line engine for the 2D blueprint editor.
 * Supports:
 * - Center (50%) and rule-of-thirds (1/3, 2/3) snaps inside the parent compartment
 * - Overall frame centerline snap
 * - Sibling divider / shelf alignment snaps across nested compartments
 * - Equal-width / equal-height bay spacing snaps with matching dimension bars
 * - Workshop step increment & square-aspect (W = H / W = D) snaps on outer edges
 */
object MagneticGuide2DEngine {

    private const val ALIGN_EPS_MM = 0.75
    private const val EQUAL_SPAN_EPS_MM = 1.0
    private const val MM_METRIC_STEP = 50.0
    private const val MM_IMPERIAL_STEP = 25.4 // 1 inch

    /** Converts a screen-space snap radius (px) to a comfortable mm threshold clamped for usability. */
    fun computeThresholdMm(pxPerMm: Float, snapRadiusPx: Float = 26f): Double {
        val safeScale = pxPerMm.coerceAtLeast(0.05f).toDouble()
        return (snapRadiusPx.toDouble() / safeScale).coerceIn(8.0, 38.0)
    }

    /**
     * Computes magnetic snap target and active visual guide lines/spans when dragging
     * an interior compartment split divider or shelf edge.
     */
    fun computeSplitEdgeSnap(
        draggedEdge: ComputedSplitEdge,
        rawPosMm: Double,
        allEdges: List<ComputedSplitEdge>,
        allLeaves: List<ComputedBayRect>,
        frameBoundsLeftMm: Double,
        frameBoundsTopMm: Double,
        frameBoundsRightMm: Double,
        frameBoundsBottomMm: Double,
        thicknessMm: Double,
        snapThresholdMm: Double,
        unitSystem: UnitSystem = UnitSystem.MM
    ): MagneticGuide2DResult {
        val isVert = draggedEdge.axis == BaySplitAxis.VERTICAL
        val parentStart = draggedEdge.parentStartMm
        val parentSpan = draggedEdge.parentSpanMm.coerceAtLeast(1.0)
        val minAllowed = parentStart + parentSpan * draggedEdge.minRatio
        val maxAllowed = parentStart + parentSpan * draggedEdge.maxRatio
        val clampedRaw = rawPosMm.coerceIn(minAllowed, maxAllowed)

        val candidates = mutableListOf<SnapCandidate>()
        val halfT = (thicknessMm * 0.5).coerceAtLeast(1.0)

        // 1. Parent compartment 50% center (highest priority tie-breaker)
        val parentCenter = parentStart + parentSpan * 0.5
        if (parentCenter in minAllowed..maxAllowed) {
            candidates += SnapCandidate(
                targetMm = parentCenter,
                key = "parent_center_${draggedEdge.splitNodeId}",
                priority = 0,
                kind = MagneticGuide2DKind.CENTER
            )
        }

        // 2. Overall frame centerline (if noticeably different from parent center)
        val frameCenter = if (isVert) {
            (frameBoundsLeftMm + frameBoundsRightMm) * 0.5
        } else {
            (frameBoundsTopMm + frameBoundsBottomMm) * 0.5
        }
        if (frameCenter in minAllowed..maxAllowed && abs(frameCenter - parentCenter) > 4.0) {
            candidates += SnapCandidate(
                targetMm = frameCenter,
                key = "frame_center_${if (isVert) "x" else "y"}",
                priority = 1,
                kind = MagneticGuide2DKind.CENTER
            )
        }

        // 3. Sibling divider / shelf alignment
        val otherSameAxisEdges = allEdges.filter {
            it.splitNodeId != draggedEdge.splitNodeId && it.axis == draggedEdge.axis
        }
        otherSameAxisEdges.forEach { other ->
            val otherPos = if (isVert) other.x1Mm else other.y1Mm
            if (otherPos in minAllowed..maxAllowed) {
                candidates += SnapCandidate(
                    targetMm = otherPos,
                    key = "align_${other.splitNodeId}",
                    priority = 1,
                    kind = MagneticGuide2DKind.ALIGN_EDGE
                )
            }
        }

        // 4. Parent rule-of-thirds (1/3 and 2/3)
        val third1 = parentStart + parentSpan / 3.0
        val third2 = parentStart + parentSpan * (2.0 / 3.0)
        if (third1 in minAllowed..maxAllowed) {
            candidates += SnapCandidate(
                targetMm = third1,
                key = "third_1_${draggedEdge.splitNodeId}",
                priority = 2,
                kind = MagneticGuide2DKind.THIRDS
            )
        }
        if (third2 in minAllowed..maxAllowed) {
            candidates += SnapCandidate(
                targetMm = third2,
                key = "third_2_${draggedEdge.splitNodeId}",
                priority = 2,
                kind = MagneticGuide2DKind.THIRDS
            )
        }

        // 5. Equal-width / equal-height matching against unrelated bays
        val parentEnd = parentStart + parentSpan
        val referenceLeaves = allLeaves.filter { leaf ->
            if (isVert) {
                val insideParentX = leaf.leftMm >= parentStart - 1.0 && leaf.rightMm <= parentEnd + 1.0
                val overlapsParentY = leaf.bottomMm > draggedEdge.y1Mm + 1.0 && leaf.topMm < draggedEdge.y2Mm - 1.0
                !(insideParentX && overlapsParentY) && leaf.widthMm > 40.0
            } else {
                val insideParentY = leaf.topMm >= parentStart - 1.0 && leaf.bottomMm <= parentEnd + 1.0
                val overlapsParentX = leaf.rightMm > draggedEdge.x1Mm + 1.0 && leaf.leftMm < draggedEdge.x2Mm - 1.0
                !(insideParentY && overlapsParentX) && leaf.heightMm > 40.0
            }
        }
        val uniqueSpans = mutableListOf<Double>()
        referenceLeaves.forEach { leaf ->
            val refSpan = if (isVert) leaf.widthMm else leaf.heightMm
            if (uniqueSpans.none { abs(it - refSpan) < 1.5 }) {
                uniqueSpans += refSpan
                // Match first child bay span
                val posForFirst = parentStart + refSpan + halfT
                if (posForFirst in minAllowed..maxAllowed) {
                    candidates += SnapCandidate(
                        targetMm = posForFirst,
                        key = "eq_first_${refSpan.toInt()}",
                        priority = 2,
                        kind = MagneticGuide2DKind.EQUAL_SPAN
                    )
                }
                // Match second child bay span
                val posForSecond = parentEnd - refSpan - halfT
                if (posForSecond in minAllowed..maxAllowed) {
                    candidates += SnapCandidate(
                        targetMm = posForSecond,
                        key = "eq_second_${refSpan.toInt()}",
                        priority = 2,
                        kind = MagneticGuide2DKind.EQUAL_SPAN
                    )
                }
            }
        }

        // Select closest candidate within threshold (breaking near-ties by priority)
        val best = candidates
            .mapNotNull { c ->
                val dist = abs(c.targetMm - clampedRaw)
                if (dist <= snapThresholdMm) c to dist else null
            }
            .minWithOrNull(
                compareBy<Pair<SnapCandidate, Double>> { (_, dist) ->
                    // Quantize distance slightly so priority breaks near-identical ties cleanly
                    (dist / 2.5).toInt()
                }.thenBy { (c, _) -> c.priority }
                    .thenBy { (_, dist) -> dist }
            )
            ?.first

        if (best == null) {
            return MagneticGuide2DResult(snappedValueMm = clampedRaw)
        }

        val snappedPos = best.targetMm.coerceIn(minAllowed, maxAllowed)
        val lines = mutableListOf<MagneticGuide2DLine>()
        val spans = mutableListOf<MagneticGuide2DSpan>()
        val lineOrientation = if (isVert) {
            MagneticGuide2DOrientation.VERTICAL
        } else {
            MagneticGuide2DOrientation.HORIZONTAL
        }

        val extStart = if (isVert) frameBoundsTopMm else frameBoundsLeftMm
        val extEnd = if (isVert) frameBoundsBottomMm else frameBoundsRightMm
        val draggedCrossCenter = if (isVert) {
            (draggedEdge.y1Mm + draggedEdge.y2Mm) * 0.5
        } else {
            (draggedEdge.x1Mm + draggedEdge.x2Mm) * 0.5
        }

        // Emit matching center / thirds / frame center line
        if (abs(snappedPos - parentCenter) <= ALIGN_EPS_MM) {
            lines += MagneticGuide2DLine(
                orientation = lineOrientation,
                posMm = parentCenter,
                startMm = extStart,
                endMm = extEnd,
                kind = MagneticGuide2DKind.CENTER,
                label = "Center 50%"
            )
        } else if (abs(snappedPos - frameCenter) <= ALIGN_EPS_MM) {
            lines += MagneticGuide2DLine(
                orientation = lineOrientation,
                posMm = frameCenter,
                startMm = extStart,
                endMm = extEnd,
                kind = MagneticGuide2DKind.CENTER,
                label = "Frame Center"
            )
        } else if (abs(snappedPos - third1) <= ALIGN_EPS_MM) {
            lines += MagneticGuide2DLine(
                orientation = lineOrientation,
                posMm = third1,
                startMm = extStart,
                endMm = extEnd,
                kind = MagneticGuide2DKind.THIRDS,
                label = "1/3"
            )
        } else if (abs(snappedPos - third2) <= ALIGN_EPS_MM) {
            lines += MagneticGuide2DLine(
                orientation = lineOrientation,
                posMm = third2,
                startMm = extStart,
                endMm = extEnd,
                kind = MagneticGuide2DKind.THIRDS,
                label = "2/3"
            )
        }

        // Emit sibling alignment lines
        val alignedSiblings = otherSameAxisEdges.filter { other ->
            val otherPos = if (isVert) other.x1Mm else other.y1Mm
            abs(otherPos - snappedPos) <= ALIGN_EPS_MM
        }
        if (alignedSiblings.isNotEmpty()) {
            val minSeg = minOf(
                if (isVert) draggedEdge.y1Mm else draggedEdge.x1Mm,
                alignedSiblings.minOf { if (isVert) it.y1Mm else it.x1Mm }
            )
            val maxSeg = maxOf(
                if (isVert) draggedEdge.y2Mm else draggedEdge.x2Mm,
                alignedSiblings.maxOf { if (isVert) it.y2Mm else it.x2Mm }
            )
            lines += MagneticGuide2DLine(
                orientation = lineOrientation,
                posMm = snappedPos,
                startMm = minSeg,
                endMm = maxSeg,
                kind = MagneticGuide2DKind.ALIGN_EDGE,
                label = if (isVert) "Align X" else "Align Y"
            )
        }

        // Emit equal-span bars when child bays match each other or a sibling bay
        val firstSpan = (snappedPos - halfT - parentStart).coerceAtLeast(0.0)
        val secondSpan = (parentEnd - (snappedPos + halfT)).coerceAtLeast(0.0)
        val spanOrientation = if (isVert) {
            MagneticGuide2DOrientation.HORIZONTAL
        } else {
            MagneticGuide2DOrientation.VERTICAL
        }

        if (abs(firstSpan - secondSpan) <= EQUAL_SPAN_EPS_MM) {
            val lbl = "= ${UnitConverter.format(firstSpan, unitSystem)}"
            spans += MagneticGuide2DSpan(
                orientation = spanOrientation,
                spanStartMm = parentStart,
                spanEndMm = snappedPos - halfT,
                crossPosMm = draggedCrossCenter,
                spanMm = firstSpan,
                label = lbl,
                isReference = false
            )
            spans += MagneticGuide2DSpan(
                orientation = spanOrientation,
                spanStartMm = snappedPos + halfT,
                spanEndMm = parentEnd,
                crossPosMm = draggedCrossCenter,
                spanMm = secondSpan,
                label = lbl,
                isReference = false
            )
        } else {
            // Check match with reference bays
            val matchedFirst = referenceLeaves.firstOrNull { leaf ->
                abs((if (isVert) leaf.widthMm else leaf.heightMm) - firstSpan) <= EQUAL_SPAN_EPS_MM
            }
            val matchedSecond = referenceLeaves.firstOrNull { leaf ->
                abs((if (isVert) leaf.widthMm else leaf.heightMm) - secondSpan) <= EQUAL_SPAN_EPS_MM
            }
            if (matchedFirst != null) {
                val lbl = "= ${UnitConverter.format(firstSpan, unitSystem)}"
                spans += MagneticGuide2DSpan(
                    orientation = spanOrientation,
                    spanStartMm = parentStart,
                    spanEndMm = snappedPos - halfT,
                    crossPosMm = draggedCrossCenter,
                    spanMm = firstSpan,
                    label = lbl,
                    isReference = false
                )
                spans += MagneticGuide2DSpan(
                    orientation = spanOrientation,
                    spanStartMm = if (isVert) matchedFirst.leftMm else matchedFirst.topMm,
                    spanEndMm = if (isVert) matchedFirst.rightMm else matchedFirst.bottomMm,
                    crossPosMm = if (isVert) matchedFirst.centerYMm else matchedFirst.centerXMm,
                    spanMm = if (isVert) matchedFirst.widthMm else matchedFirst.heightMm,
                    label = lbl,
                    isReference = true
                )
            }
            if (matchedSecond != null && matchedSecond.id != matchedFirst?.id) {
                val lbl = "= ${UnitConverter.format(secondSpan, unitSystem)}"
                spans += MagneticGuide2DSpan(
                    orientation = spanOrientation,
                    spanStartMm = snappedPos + halfT,
                    spanEndMm = parentEnd,
                    crossPosMm = draggedCrossCenter,
                    spanMm = secondSpan,
                    label = lbl,
                    isReference = false
                )
                spans += MagneticGuide2DSpan(
                    orientation = spanOrientation,
                    spanStartMm = if (isVert) matchedSecond.leftMm else matchedSecond.topMm,
                    spanEndMm = if (isVert) matchedSecond.rightMm else matchedSecond.bottomMm,
                    crossPosMm = if (isVert) matchedSecond.centerYMm else matchedSecond.centerXMm,
                    spanMm = if (isVert) matchedSecond.widthMm else matchedSecond.heightMm,
                    label = lbl,
                    isReference = true
                )
            }
        }

        return MagneticGuide2DResult(
            snappedValueMm = snappedPos,
            snapKey = best.key,
            lines = lines,
            spans = spans
        )
    }

    /**
     * Computes magnetic snap target for dragging outer frame edges (W/H in front view or W/D in top view).
     * Supports square-aspect snap (W = H or W = D) and workshop step increments (50 mm or 1").
     */
    fun computeOverallDimSnap(
        rawDimMm: Double,
        otherDimMm: Double,
        minDimMm: Double,
        maxDimMm: Double,
        isHorizontalDim: Boolean,
        dimLabel: String,
        otherLabel: String,
        snapThresholdMm: Double,
        unitSystem: UnitSystem
    ): MagneticGuide2DResult {
        val clampedRaw = rawDimMm.coerceIn(minDimMm, maxDimMm)
        val stepMm = when (unitSystem) {
            UnitSystem.FEET_INCHES_SUTAR, UnitSystem.INCHES_SUTAR -> MM_IMPERIAL_STEP
            UnitSystem.MM, UnitSystem.CM -> MM_METRIC_STEP
        }
        val stepThreshold = (snapThresholdMm * 0.45).coerceAtMost(stepMm * 0.30)

        val candidates = mutableListOf<SnapCandidate>()

        // 1. Square aspect snap (W = H or W = D)
        if (otherDimMm in minDimMm..maxDimMm) {
            candidates += SnapCandidate(
                targetMm = otherDimMm,
                key = "equal_sides_${dimLabel}_${otherLabel}",
                priority = 0,
                kind = MagneticGuide2DKind.EQUAL_SIDES
            )
        }

        // 2. Workshop grid increment snap
        val nearestStep = (round(clampedRaw / stepMm) * stepMm).coerceIn(minDimMm, maxDimMm)
        if (abs(nearestStep - clampedRaw) <= stepThreshold) {
            candidates += SnapCandidate(
                targetMm = nearestStep,
                key = "step_${dimLabel}_${nearestStep.toInt()}",
                priority = 2,
                kind = MagneticGuide2DKind.STEP_INCREMENT
            )
        }

        val best = candidates
            .mapNotNull { c ->
                val dist = abs(c.targetMm - clampedRaw)
                val limit = if (c.kind == MagneticGuide2DKind.EQUAL_SIDES) snapThresholdMm else stepThreshold
                if (dist <= limit) c to dist else null
            }
            .minWithOrNull(compareBy<Pair<SnapCandidate, Double>> { it.first.priority }.thenBy { it.second })
            ?.first
            ?: return MagneticGuide2DResult(snappedValueMm = clampedRaw)

        val snapped = best.targetMm.coerceIn(minDimMm, maxDimMm)
        val edgeOrient = if (isHorizontalDim) {
            MagneticGuide2DOrientation.VERTICAL
        } else {
            MagneticGuide2DOrientation.HORIZONTAL
        }
        val badge = when (best.kind) {
            MagneticGuide2DKind.EQUAL_SIDES -> "$dimLabel = $otherLabel"
            else -> "$dimLabel ${UnitConverter.format(snapped, unitSystem)}"
        }

        // Symmetric outer edges centered around 0.0
        val halfSpan = snapped * 0.5
        val lines = listOf(
            MagneticGuide2DLine(
                orientation = edgeOrient,
                posMm = -halfSpan,
                startMm = -otherDimMm * 0.5,
                endMm = otherDimMm * 0.5,
                kind = best.kind,
                label = badge
            ),
            MagneticGuide2DLine(
                orientation = edgeOrient,
                posMm = halfSpan,
                startMm = -otherDimMm * 0.5,
                endMm = otherDimMm * 0.5,
                kind = best.kind,
                label = badge
            )
        )

        return MagneticGuide2DResult(
            snappedValueMm = snapped,
            snapKey = best.key,
            lines = lines
        )
    }

    private data class SnapCandidate(
        val targetMm: Double,
        val key: String,
        val priority: Int,
        val kind: MagneticGuide2DKind
    )
}
