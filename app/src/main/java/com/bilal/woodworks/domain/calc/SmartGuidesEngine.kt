package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class SmartGuideAxis { X, Y, Z }

enum class SmartGuideAlignmentKind {
    MIN_TO_MIN,
    MAX_TO_MAX,
    CENTER_TO_CENTER,
    ABUT_FLUSH,
    FLOOR_ZERO,
    WORLD_ORIGIN_ZERO
}

data class PartBoundsMm(
    val id: String,
    val name: String,
    val minX: Double,
    val maxX: Double,
    val minY: Double,
    val maxY: Double,
    val minZ: Double,
    val maxZ: Double
) {
    val centerX: Double get() = (minX + maxX) * 0.5
    val centerY: Double get() = (minY + maxY) * 0.5
    val centerZ: Double get() = (minZ + maxZ) * 0.5
    val widthX: Double get() = (maxX - minX).coerceAtLeast(1.0)
    val heightY: Double get() = (maxY - minY).coerceAtLeast(1.0)
    val depthZ: Double get() = (maxZ - minZ).coerceAtLeast(1.0)

    fun minFor(axis: SmartGuideAxis): Double = when (axis) {
        SmartGuideAxis.X -> minX
        SmartGuideAxis.Y -> minY
        SmartGuideAxis.Z -> minZ
    }

    fun maxFor(axis: SmartGuideAxis): Double = when (axis) {
        SmartGuideAxis.X -> maxX
        SmartGuideAxis.Y -> maxY
        SmartGuideAxis.Z -> maxZ
    }

    fun centerFor(axis: SmartGuideAxis): Double = when (axis) {
        SmartGuideAxis.X -> centerX
        SmartGuideAxis.Y -> centerY
        SmartGuideAxis.Z -> centerZ
    }

    fun sizeFor(axis: SmartGuideAxis): Double = when (axis) {
        SmartGuideAxis.X -> widthX
        SmartGuideAxis.Y -> heightY
        SmartGuideAxis.Z -> depthZ
    }

    fun shifted(dx: Double, dy: Double, dz: Double): PartBoundsMm = copy(
        minX = minX + dx,
        maxX = maxX + dx,
        minY = minY + dy,
        maxY = maxY + dy,
        minZ = minZ + dz,
        maxZ = maxZ + dz
    )

    companion object {
        fun fromWoodPart(part: WoodPart): PartBoundsMm {
            val dims = FreeDesignEngine.resolveBoundingDimsMm(part)
            val hw = dims.widthX * 0.5
            val hh = dims.heightY * 0.5
            val hd = dims.depthZ * 0.5
            return PartBoundsMm(
                id = part.id,
                name = part.name,
                minX = part.positionMm.x - hw,
                maxX = part.positionMm.x + hw,
                minY = part.positionMm.y - hh,
                maxY = part.positionMm.y + hh,
                minZ = part.positionMm.z - hd,
                maxZ = part.positionMm.z + hd
            )
        }
    }
}

data class SmartGuideAlignment(
    val axis: SmartGuideAxis,
    val coordMm: Double,
    val startMm: Vector3Mm,
    val endMm: Vector3Mm,
    val kind: SmartGuideAlignmentKind,
    val targetPartName: String
)

data class SmartGuideSpacingGap(
    val axis: SmartGuideAxis,
    val startMm: Vector3Mm,
    val endMm: Vector3Mm,
    val gapMm: Double,
    val isReferencePair: Boolean
)

data class SmartGuidesResult(
    val snappedDeltaXMm: Double,
    val snappedDeltaYMm: Double,
    val snappedDeltaZMm: Double,
    val snappedBoxMm: PartBoundsMm,
    val alignments: List<SmartGuideAlignment>,
    val spacings: List<SmartGuideSpacingGap>,
    val didSnap: Boolean
)

/**
 * Pure geometry Smart Guides calculator for 3D CAD moving and bounding-box resizing.
 * Detects:
 * 1) Edge & Center Alignment against surrounding stationary parts (left/right/top/bottom/front/back flush + centers)
 * 2) Equal Spacing (barabar distance):
 *    - Exact midpoint between two neighboring parts along an axis
 *    - Matching gap against an existing consecutive pair of neighboring parts along an axis
 */
object SmartGuidesEngine {

    private data class AxisSnapCandidate(
        val correctionMm: Double,
        val priority: Int, // 0 = direct edge/center/midpoint, 1 = equal gap pattern match
        val alignmentHint: Pair<SmartGuideAlignmentKind, PartBoundsMm?>? = null,
        val spacingHints: List<SmartGuideSpacingGap> = emptyList()
    )

    fun buildStationaryBounds(
        allParts: List<WoodPart>,
        excludedIds: Set<String>
    ): List<PartBoundsMm> {
        if (allParts.isEmpty()) return emptyList()
        return allParts.asSequence()
            .filter { it.id !in excludedIds }
            .map { PartBoundsMm.fromWoodPart(it) }
            .toList()
    }

    fun computeMoveSmartGuides(
        stationaryParts: List<PartBoundsMm>,
        movingStartBoxMm: PartBoundsMm,
        rawDeltaXMm: Double,
        rawDeltaYMm: Double,
        rawDeltaZMm: Double,
        activeAxes: Set<SmartGuideAxis> = setOf(SmartGuideAxis.X, SmartGuideAxis.Y, SmartGuideAxis.Z),
        snapThresholdMm: Double = 14.0,
        gridStepMm: Double = 0.0
    ): SmartGuidesResult {
        val rawBox = movingStartBoxMm.shifted(rawDeltaXMm, rawDeltaYMm, rawDeltaZMm)
        if (activeAxes.isEmpty()) {
            return SmartGuidesResult(
                snappedDeltaXMm = rawDeltaXMm,
                snappedDeltaYMm = rawDeltaYMm,
                snappedDeltaZMm = rawDeltaZMm,
                snappedBoxMm = rawBox,
                alignments = emptyList(),
                spacings = emptyList(),
                didSnap = false
            )
        }

        var corrX = 0.0
        var corrY = 0.0
        var corrZ = 0.0
        var anySnapped = false
        val winningSpacings = mutableListOf<SmartGuideSpacingGap>()

        for (axis in activeAxes) {
            val candidates = mutableListOf<AxisSnapCandidate>()
            val rawMin = rawBox.minFor(axis)
            val rawMax = rawBox.maxFor(axis)
            val rawCenter = rawBox.centerFor(axis)
            val rawSize = rawBox.sizeFor(axis)

            // Floor snap when moving along Y
            if (axis == SmartGuideAxis.Y && abs(rawMin) <= snapThresholdMm) {
                candidates += AxisSnapCandidate(
                    correctionMm = -rawMin,
                    priority = 0,
                    alignmentHint = SmartGuideAlignmentKind.FLOOR_ZERO to null
                )
            }

            // Alignment candidates against each stationary part
            for (s in stationaryParts) {
                val sMin = s.minFor(axis)
                val sMax = s.maxFor(axis)
                val sCenter = s.centerFor(axis)

                val minToMin = sMin - rawMin
                if (abs(minToMin) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(minToMin, 0, SmartGuideAlignmentKind.MIN_TO_MIN to s)
                }
                val maxToMax = sMax - rawMax
                if (abs(maxToMax) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(maxToMax, 0, SmartGuideAlignmentKind.MAX_TO_MAX to s)
                }
                val centerToCenter = sCenter - rawCenter
                if (abs(centerToCenter) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(centerToCenter, 0, SmartGuideAlignmentKind.CENTER_TO_CENTER to s)
                }
                val minToMax = sMax - rawMin
                if (abs(minToMax) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(minToMax, 0, SmartGuideAlignmentKind.ABUT_FLUSH to s)
                }
                val maxToMin = sMin - rawMax
                if (abs(maxToMin) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(maxToMin, 0, SmartGuideAlignmentKind.ABUT_FLUSH to s)
                }
            }

            // World origin axis alignment (X=0 / Z=0) at priority 1 (below direct part alignment)
            if (axis != SmartGuideAxis.Y) {
                val originMin = -rawMin
                if (abs(originMin) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(originMin, 1, SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO to null)
                }
                val originCenter = -rawCenter
                if (abs(originCenter) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(originCenter, 1, SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO to null)
                }
                val originMax = -rawMax
                if (abs(originMax) <= snapThresholdMm) {
                    candidates += AxisSnapCandidate(originMax, 1, SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO to null)
                }
            }

            // Equal-spacing candidates (midpoint between L and R, + matching reference gap)
            val spacingCands = findMoveSpacingCandidates(
                axis = axis,
                rawBox = rawBox,
                rawMin = rawMin,
                rawMax = rawMax,
                rawSize = rawSize,
                stationaryParts = stationaryParts,
                snapThresholdMm = snapThresholdMm
            )
            candidates.addAll(spacingCands)

            // Grid step snap fallback (priority 2): keeps multi-selected group spacing intact
            if (gridStepMm > 0.1) {
                val gridThresh = min(snapThresholdMm, gridStepMm * 0.45)
                val gridSnaps = listOf(
                    (kotlin.math.round(rawMin / gridStepMm) * gridStepMm) - rawMin,
                    (kotlin.math.round(rawCenter / gridStepMm) * gridStepMm) - rawCenter,
                    (kotlin.math.round(rawMax / gridStepMm) * gridStepMm) - rawMax
                )
                val bestGridCorr = gridSnaps
                    .filter { abs(it) <= gridThresh && (axis != SmartGuideAxis.Y || rawMin + it >= -0.01) }
                    .minByOrNull { abs(it) }
                if (bestGridCorr != null) {
                    candidates += AxisSnapCandidate(bestGridCorr, 2)
                }
            }

            val best = candidates.minWithOrNull(
                compareBy<AxisSnapCandidate> { it.priority }.thenBy { abs(it.correctionMm) }
            )
            if (best != null) {
                anySnapped = true
                when (axis) {
                    SmartGuideAxis.X -> corrX = best.correctionMm
                    SmartGuideAxis.Y -> corrY = best.correctionMm
                    SmartGuideAxis.Z -> corrZ = best.correctionMm
                }
            }
        }

        val finalDx = rawDeltaXMm + corrX
        val minAllowedDy = -movingStartBoxMm.minY
        val finalDy = (rawDeltaYMm + corrY).coerceAtLeast(minAllowedDy)
        val finalDz = rawDeltaZMm + corrZ
        val finalBox = movingStartBoxMm.shifted(finalDx, finalDy, finalDz)

        // Collect all visible alignment guides on the snapped position for active axes
        val alignments = collectAlignmentsForBox(
            box = finalBox,
            stationaryParts = stationaryParts,
            axes = activeAxes,
            toleranceMm = 1.0
        )

        // Re-evaluate equal spacings exactly on the snapped final box so visual markers reflect true gaps
        for (axis in activeAxes) {
            winningSpacings += collectExactEqualSpacingsForMoveBox(
                axis = axis,
                finalBox = finalBox,
                stationaryParts = stationaryParts
            )
        }

        return SmartGuidesResult(
            snappedDeltaXMm = finalDx,
            snappedDeltaYMm = finalDy,
            snappedDeltaZMm = finalDz,
            snappedBoxMm = finalBox,
            alignments = alignments,
            spacings = winningSpacings,
            didSnap = anySnapped || alignments.isNotEmpty() || winningSpacings.isNotEmpty()
        )
    }

    fun computeResizeSmartGuides(
        stationaryParts: List<PartBoundsMm>,
        startBoxMm: PartBoundsMm,
        rawBoxMm: PartBoundsMm,
        draggedMinX: Boolean,
        draggedMaxX: Boolean,
        draggedMinY: Boolean,
        draggedMaxY: Boolean,
        draggedMinZ: Boolean,
        draggedMaxZ: Boolean,
        minDimMm: Double = 20.0,
        uniformProportional: Boolean = false,
        snapThresholdMm: Double = 14.0,
        gridStepMm: Double = 0.0
    ): SmartGuidesResult {
        var minX = rawBoxMm.minX
        var maxX = rawBoxMm.maxX
        var minY = rawBoxMm.minY.coerceAtLeast(0.0)
        var maxY = rawBoxMm.maxY
        var minZ = rawBoxMm.minZ
        var maxZ = rawBoxMm.maxZ
        var anySnapped = false

        fun bestBoundarySnap(
            rawBoundary: Double,
            axis: SmartGuideAxis,
            isMinEdge: Boolean,
            oppositeBoundary: Double
        ): Double? {
            var bestTarget: Double? = null
            var bestDist = snapThresholdMm + 0.001

            if (axis == SmartGuideAxis.Y && isMinEdge && abs(rawBoundary) <= snapThresholdMm) {
                if (oppositeBoundary - 0.0 >= minDimMm) {
                    bestTarget = 0.0
                    bestDist = abs(rawBoundary)
                }
            }

            for (s in stationaryParts) {
                val targets = doubleArrayOf(s.minFor(axis), s.maxFor(axis), s.centerFor(axis))
                for (t in targets) {
                    val d = abs(t - rawBoundary)
                    if (d < bestDist) {
                        val valid = if (isMinEdge) (oppositeBoundary - t) >= minDimMm else (t - oppositeBoundary) >= minDimMm
                        if (valid) {
                            bestDist = d
                            bestTarget = t
                        }
                    }
                }
            }

            // Equal size match: match the dimension of an adjacent stationary part when dragging one face
            val desiredSize = abs(rawBoundary - oppositeBoundary)
            for (s in stationaryParts) {
                if (!overlapsOrthogonal(rawBoxMm, s, axis, marginMm = 400.0)) continue
                val sSize = s.sizeFor(axis)
                val targetBoundary = if (isMinEdge) oppositeBoundary - sSize else oppositeBoundary + sSize
                val d = abs(sSize - desiredSize)
                val valid = if (isMinEdge) targetBoundary >= 0.0 || axis != SmartGuideAxis.Y else true
                if (d < bestDist && sSize >= minDimMm && valid) {
                    bestDist = d
                    bestTarget = targetBoundary
                }
            }
            // World origin axis (X=0 / Z=0) fallback when no part boundary snapped
            if (bestTarget == null && axis != SmartGuideAxis.Y && abs(rawBoundary) <= snapThresholdMm) {
                val valid = if (isMinEdge) (oppositeBoundary - 0.0) >= minDimMm else (0.0 - oppositeBoundary) >= minDimMm
                if (valid) {
                    bestTarget = 0.0
                    bestDist = abs(rawBoundary)
                }
            }

            // Grid step snap fallback when no part/origin boundary snapped
            if (bestTarget == null && gridStepMm > 0.1) {
                val gridThresh = min(snapThresholdMm, gridStepMm * 0.45)
                val snappedGrid = kotlin.math.round(rawBoundary / gridStepMm) * gridStepMm
                val d = abs(snappedGrid - rawBoundary)
                val validSize = if (isMinEdge) (oppositeBoundary - snappedGrid) >= minDimMm else (snappedGrid - oppositeBoundary) >= minDimMm
                val validFloor = axis != SmartGuideAxis.Y || snappedGrid >= 0.0
                if (d <= gridThresh && validSize && validFloor) {
                    bestTarget = snappedGrid
                    bestDist = d
                }
            }
            return bestTarget
        }

        val activeResizeAxes = buildSet {
            if (draggedMinX || draggedMaxX) add(SmartGuideAxis.X)
            if (draggedMinY || draggedMaxY) add(SmartGuideAxis.Y)
            if (draggedMinZ || draggedMaxZ) add(SmartGuideAxis.Z)
        }

        if (draggedMinX && !draggedMaxX) {
            bestBoundarySnap(minX, SmartGuideAxis.X, true, maxX)?.let { minX = it; anySnapped = true }
        } else if (draggedMaxX && !draggedMinX) {
            bestBoundarySnap(maxX, SmartGuideAxis.X, false, minX)?.let { maxX = it; anySnapped = true }
        } else if (draggedMinX && draggedMaxX) {
            val cx = (minX + maxX) * 0.5
            val minSnap = bestBoundarySnap(minX, SmartGuideAxis.X, true, maxX)
            val maxSnap = bestBoundarySnap(maxX, SmartGuideAxis.X, false, minX)
            val chosenHalf = listOfNotNull(
                minSnap?.let { cx - it },
                maxSnap?.let { it - cx }
            ).filter { it * 2.0 >= minDimMm }.minByOrNull { abs(it - (maxX - cx)) }
            if (chosenHalf != null) {
                minX = cx - chosenHalf
                maxX = cx + chosenHalf
                anySnapped = true
            }
        }

        if (draggedMinY && !draggedMaxY) {
            bestBoundarySnap(minY, SmartGuideAxis.Y, true, maxY)?.let { minY = it.coerceAtLeast(0.0); anySnapped = true }
        } else if (draggedMaxY && !draggedMinY) {
            bestBoundarySnap(maxY, SmartGuideAxis.Y, false, minY)?.let { maxY = it; anySnapped = true }
        }

        if (draggedMinZ && !draggedMaxZ) {
            bestBoundarySnap(minZ, SmartGuideAxis.Z, true, maxZ)?.let { minZ = it; anySnapped = true }
        } else if (draggedMaxZ && !draggedMinZ) {
            bestBoundarySnap(maxZ, SmartGuideAxis.Z, false, minZ)?.let { maxZ = it; anySnapped = true }
        } else if (draggedMinZ && draggedMaxZ) {
            val cz = (minZ + maxZ) * 0.5
            val minSnap = bestBoundarySnap(minZ, SmartGuideAxis.Z, true, maxZ)
            val maxSnap = bestBoundarySnap(maxZ, SmartGuideAxis.Z, false, minZ)
            val chosenHalf = listOfNotNull(
                minSnap?.let { cz - it },
                maxSnap?.let { it - cz }
            ).filter { it * 2.0 >= minDimMm }.minByOrNull { abs(it - (maxZ - cz)) }
            if (chosenHalf != null) {
                minZ = cz - chosenHalf
                maxZ = cz + chosenHalf
                anySnapped = true
            }
        }

        // Enforce uniform scale lock if requested and dragging a corner
        if (uniformProportional && (draggedMinX || draggedMaxX) && (draggedMinY || draggedMaxY) && (draggedMinZ || draggedMaxZ)) {
            val sx = (maxX - minX) / startBoxMm.widthX
            val sy = (maxY - minY) / startBoxMm.heightY
            val sz = (maxZ - minZ) / startBoxMm.depthZ
            // Pick scale closest to snapped axis or average
            val uScale = max(
                minDimMm / minOf(startBoxMm.widthX, startBoxMm.heightY, startBoxMm.depthZ),
                if (anySnapped) listOf(sx, sy, sz).maxByOrNull { abs(it - 1.0) } ?: sx else (sx + sy + sz) / 3.0
            )
            val newW = startBoxMm.widthX * uScale
            val newH = startBoxMm.heightY * uScale
            val newD = startBoxMm.depthZ * uScale
            if (draggedMinX) minX = startBoxMm.maxX - newW else maxX = startBoxMm.minX + newW
            if (draggedMinY) {
                minY = (startBoxMm.maxY - newH).coerceAtLeast(0.0)
                maxY = minY + newH
            } else {
                maxY = startBoxMm.minY + newH
            }
            if (draggedMinZ) minZ = startBoxMm.maxZ - newD else maxZ = startBoxMm.minZ + newD
        }

        val snappedBox = rawBoxMm.copy(
            minX = minX,
            maxX = maxX.coerceAtLeast(minX + minDimMm),
            minY = minY.coerceAtLeast(0.0),
            maxY = maxY.coerceAtLeast(minY + minDimMm),
            minZ = minZ,
            maxZ = maxZ.coerceAtLeast(minZ + minDimMm)
        )

        val alignments = collectAlignmentsForResize(
            box = snappedBox,
            stationaryParts = stationaryParts,
            draggedMinX = draggedMinX,
            draggedMaxX = draggedMaxX,
            draggedMinY = draggedMinY,
            draggedMaxY = draggedMaxY,
            draggedMinZ = draggedMinZ,
            draggedMaxZ = draggedMaxZ,
            toleranceMm = 1.0
        )

        val spacings = buildList {
            for (axis in activeResizeAxes) {
                addAll(collectResizeEqualSpacing(axis, snappedBox, stationaryParts))
            }
        }

        return SmartGuidesResult(
            snappedDeltaXMm = snappedBox.centerX - startBoxMm.centerX,
            snappedDeltaYMm = snappedBox.centerY - startBoxMm.centerY,
            snappedDeltaZMm = snappedBox.centerZ - startBoxMm.centerZ,
            snappedBoxMm = snappedBox,
            alignments = alignments,
            spacings = spacings,
            didSnap = anySnapped || alignments.isNotEmpty() || spacings.isNotEmpty()
        )
    }

    private fun overlapsOrthogonal(
        a: PartBoundsMm,
        b: PartBoundsMm,
        alongAxis: SmartGuideAxis,
        marginMm: Double = 120.0
    ): Boolean {
        val overlapX = min(a.maxX, b.maxX) - max(a.minX, b.minX) >= -marginMm
        val overlapY = min(a.maxY, b.maxY) - max(a.minY, b.minY) >= -marginMm
        val overlapZ = min(a.maxZ, b.maxZ) - max(a.minZ, b.minZ) >= -marginMm
        return when (alongAxis) {
            SmartGuideAxis.X -> overlapY && overlapZ
            SmartGuideAxis.Y -> overlapX && overlapZ
            SmartGuideAxis.Z -> overlapX && overlapY
        }
    }

    private fun findMoveSpacingCandidates(
        axis: SmartGuideAxis,
        rawBox: PartBoundsMm,
        rawMin: Double,
        rawMax: Double,
        rawSize: Double,
        stationaryParts: List<PartBoundsMm>,
        snapThresholdMm: Double
    ): List<AxisSnapCandidate> {
        val relevant = stationaryParts
            .filter { overlapsOrthogonal(rawBox, it, axis) }
            .sortedBy { it.minFor(axis) }
        if (relevant.isEmpty()) return emptyList()

        val out = mutableListOf<AxisSnapCandidate>()

        // 1. Midpoint between closest left neighbor L and closest right neighbor R
        val leftNeighbor = relevant.filter { it.maxFor(axis) <= rawMin + snapThresholdMm }
            .maxByOrNull { it.maxFor(axis) }
        val rightNeighbor = relevant.filter { it.minFor(axis) >= rawMax - snapThresholdMm }
            .minByOrNull { it.minFor(axis) }

        if (leftNeighbor != null && rightNeighbor != null) {
            val totalClearSpan = rightNeighbor.minFor(axis) - leftNeighbor.maxFor(axis)
            val equalGap = (totalClearSpan - rawSize) * 0.5
            if (equalGap >= 2.0) {
                val targetMin = leftNeighbor.maxFor(axis) + equalGap
                val corr = targetMin - rawMin
                if (abs(corr) <= snapThresholdMm) {
                    out += AxisSnapCandidate(
                        correctionMm = corr,
                        priority = 0
                    )
                }
            }
        }

        // 2. Match consecutive reference gaps among existing neighboring parts
        val refGaps = mutableListOf<Triple<PartBoundsMm, PartBoundsMm, Double>>()
        for (i in 0 until relevant.size - 1) {
            val a = relevant[i]
            val b = relevant[i + 1]
            val g = b.minFor(axis) - a.maxFor(axis)
            if (g in 4.0..2500.0) {
                refGaps += Triple(a, b, g)
            }
        }
        if (refGaps.isNotEmpty()) {
            if (leftNeighbor != null) {
                val curGap = rawMin - leftNeighbor.maxFor(axis)
                for ((_, _, refGap) in refGaps) {
                    val corr = (leftNeighbor.maxFor(axis) + refGap) - rawMin
                    if (curGap > -snapThresholdMm && abs(corr) <= snapThresholdMm) {
                        out += AxisSnapCandidate(correctionMm = corr, priority = 1)
                    }
                }
            }
            if (rightNeighbor != null) {
                val curGap = rightNeighbor.minFor(axis) - rawMax
                for ((_, _, refGap) in refGaps) {
                    val targetMax = rightNeighbor.minFor(axis) - refGap
                    val corr = targetMax - rawMax
                    if (curGap > -snapThresholdMm && abs(corr) <= snapThresholdMm) {
                        out += AxisSnapCandidate(correctionMm = corr, priority = 1)
                    }
                }
            }
        }
        return out
    }

    private fun collectExactEqualSpacingsForMoveBox(
        axis: SmartGuideAxis,
        finalBox: PartBoundsMm,
        stationaryParts: List<PartBoundsMm>
    ): List<SmartGuideSpacingGap> {
        val relevant = stationaryParts
            .filter { overlapsOrthogonal(finalBox, it, axis) }
            .sortedBy { it.minFor(axis) }
        if (relevant.isEmpty()) return emptyList()

        val leftNeighbor = relevant.filter { it.maxFor(axis) <= finalBox.minFor(axis) + 1.0 }
            .maxByOrNull { it.maxFor(axis) }
        val rightNeighbor = relevant.filter { it.minFor(axis) >= finalBox.maxFor(axis) - 1.0 }
            .minByOrNull { it.minFor(axis) }

        val result = mutableListOf<SmartGuideSpacingGap>()
        val tol = 1.5

        if (leftNeighbor != null && rightNeighbor != null) {
            val gL = finalBox.minFor(axis) - leftNeighbor.maxFor(axis)
            val gR = rightNeighbor.minFor(axis) - finalBox.maxFor(axis)
            if (gL >= 2.0 && gR >= 2.0 && abs(gL - gR) <= tol) {
                val gapAvg = (gL + gR) * 0.5
                result += buildSpacingGap(axis, leftNeighbor, finalBox, gapAvg, isReferencePair = false)
                result += buildSpacingGap(axis, finalBox, rightNeighbor, gapAvg, isReferencePair = false)
                return result
            }
        }

        // Otherwise check reference gap matches
        val refGaps = mutableListOf<Triple<PartBoundsMm, PartBoundsMm, Double>>()
        for (i in 0 until relevant.size - 1) {
            val a = relevant[i]
            val b = relevant[i + 1]
            val g = b.minFor(axis) - a.maxFor(axis)
            if (g in 4.0..2500.0) {
                refGaps += Triple(a, b, g)
            }
        }
        if (leftNeighbor != null) {
            val gL = finalBox.minFor(axis) - leftNeighbor.maxFor(axis)
            val match = refGaps.firstOrNull { (_, _, rg) -> abs(gL - rg) <= tol }
            if (match != null && gL >= 2.0) {
                result += buildSpacingGap(axis, leftNeighbor, finalBox, gL, isReferencePair = false)
                result += buildSpacingGap(axis, match.first, match.second, match.third, isReferencePair = true)
                return result
            }
        }
        if (rightNeighbor != null) {
            val gR = rightNeighbor.minFor(axis) - finalBox.maxFor(axis)
            val match = refGaps.firstOrNull { (_, _, rg) -> abs(gR - rg) <= tol }
            if (match != null && gR >= 2.0) {
                result += buildSpacingGap(axis, finalBox, rightNeighbor, gR, isReferencePair = false)
                result += buildSpacingGap(axis, match.first, match.second, match.third, isReferencePair = true)
            }
        }
        return result
    }

    private fun collectResizeEqualSpacing(
        axis: SmartGuideAxis,
        snappedBox: PartBoundsMm,
        stationaryParts: List<PartBoundsMm>
    ): List<SmartGuideSpacingGap> {
        // Show gap to nearest neighbor when box matches a reference part's size
        val boxSize = snappedBox.sizeFor(axis)
        val matched = stationaryParts.firstOrNull {
            overlapsOrthogonal(snappedBox, it, axis, marginMm = 400.0) && abs(it.sizeFor(axis) - boxSize) <= 1.2
        } ?: return emptyList()
        return listOf(
            buildSpanBetweenEnds(axis, matched, boxSize, isReferencePair = true),
            buildSpanBetweenEnds(axis, snappedBox, boxSize, isReferencePair = false)
        )
    }

    private fun buildSpanBetweenEnds(
        axis: SmartGuideAxis,
        box: PartBoundsMm,
        sizeMm: Double,
        isReferencePair: Boolean
    ): SmartGuideSpacingGap = when (axis) {
        SmartGuideAxis.X -> SmartGuideSpacingGap(
            axis = axis,
            startMm = Vector3Mm(box.minX, box.maxY + 18.0, box.centerZ),
            endMm = Vector3Mm(box.maxX, box.maxY + 18.0, box.centerZ),
            gapMm = sizeMm,
            isReferencePair = isReferencePair
        )
        SmartGuideAxis.Y -> SmartGuideSpacingGap(
            axis = axis,
            startMm = Vector3Mm(box.maxX + 18.0, box.minY, box.centerZ),
            endMm = Vector3Mm(box.maxX + 18.0, box.maxY, box.centerZ),
            gapMm = sizeMm,
            isReferencePair = isReferencePair
        )
        SmartGuideAxis.Z -> SmartGuideSpacingGap(
            axis = axis,
            startMm = Vector3Mm(box.centerX, box.maxY + 18.0, box.minZ),
            endMm = Vector3Mm(box.centerX, box.maxY + 18.0, box.maxZ),
            gapMm = sizeMm,
            isReferencePair = isReferencePair
        )
    }

    private fun buildSpacingGap(
        axis: SmartGuideAxis,
        first: PartBoundsMm,
        second: PartBoundsMm,
        gapMm: Double,
        isReferencePair: Boolean
    ): SmartGuideSpacingGap {
        val midX = (first.centerX + second.centerX) * 0.5
        val midY = max(first.centerY, second.centerY)
        val midZ = (first.centerZ + second.centerZ) * 0.5
        return when (axis) {
            SmartGuideAxis.X -> SmartGuideSpacingGap(
                axis = axis,
                startMm = Vector3Mm(first.maxX, midY, midZ),
                endMm = Vector3Mm(second.minX, midY, midZ),
                gapMm = gapMm,
                isReferencePair = isReferencePair
            )
            SmartGuideAxis.Y -> SmartGuideSpacingGap(
                axis = axis,
                startMm = Vector3Mm(midX, first.maxY, midZ),
                endMm = Vector3Mm(midX, second.minY, midZ),
                gapMm = gapMm,
                isReferencePair = isReferencePair
            )
            SmartGuideAxis.Z -> SmartGuideSpacingGap(
                axis = axis,
                startMm = Vector3Mm(midX, midY, first.maxZ),
                endMm = Vector3Mm(midX, midY, second.minZ),
                gapMm = gapMm,
                isReferencePair = isReferencePair
            )
        }
    }

    private fun collectAlignmentsForBox(
        box: PartBoundsMm,
        stationaryParts: List<PartBoundsMm>,
        axes: Set<SmartGuideAxis>,
        toleranceMm: Double
    ): List<SmartGuideAlignment> {
        val out = mutableListOf<SmartGuideAlignment>()
        for (axis in axes) {
            var emitted = 0
            for (s in stationaryParts) {
                if (emitted >= 2) break
                val checks = listOf(
                    Triple(box.minFor(axis), s.minFor(axis), SmartGuideAlignmentKind.MIN_TO_MIN),
                    Triple(box.maxFor(axis), s.maxFor(axis), SmartGuideAlignmentKind.MAX_TO_MAX),
                    Triple(box.centerFor(axis), s.centerFor(axis), SmartGuideAlignmentKind.CENTER_TO_CENTER),
                    Triple(box.minFor(axis), s.maxFor(axis), SmartGuideAlignmentKind.ABUT_FLUSH),
                    Triple(box.maxFor(axis), s.minFor(axis), SmartGuideAlignmentKind.ABUT_FLUSH)
                )
                val match = checks.firstOrNull { (a, b, _) -> abs(a - b) <= toleranceMm }
                if (match != null) {
                    val coord = match.second
                    out += buildAlignmentLine(axis, coord, box, s, match.third)
                    emitted++
                }
            }
            if (axis == SmartGuideAxis.Y && abs(box.minY) <= toleranceMm) {
                val pad = 80.0
                out += SmartGuideAlignment(
                    axis = SmartGuideAxis.Y,
                    coordMm = 0.0,
                    startMm = Vector3Mm(box.minX - pad, 0.0, box.centerZ),
                    endMm = Vector3Mm(box.maxX + pad, 0.0, box.centerZ),
                    kind = SmartGuideAlignmentKind.FLOOR_ZERO,
                    targetPartName = "Floor"
                )
            } else if (axis == SmartGuideAxis.X && emitted < 2) {
                val hitsOrigin = abs(box.minX) <= toleranceMm || abs(box.maxX) <= toleranceMm || abs(box.centerX) <= toleranceMm
                if (hitsOrigin) {
                    val pad = 100.0
                    val y = box.maxY.coerceAtLeast(10.0)
                    out += SmartGuideAlignment(
                        axis = SmartGuideAxis.X,
                        coordMm = 0.0,
                        startMm = Vector3Mm(0.0, y, box.minZ - pad),
                        endMm = Vector3Mm(0.0, y, box.maxZ + pad),
                        kind = SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO,
                        targetPartName = "Origin X"
                    )
                }
            } else if (axis == SmartGuideAxis.Z && emitted < 2) {
                val hitsOrigin = abs(box.minZ) <= toleranceMm || abs(box.maxZ) <= toleranceMm || abs(box.centerZ) <= toleranceMm
                if (hitsOrigin) {
                    val pad = 100.0
                    val y = box.maxY.coerceAtLeast(10.0)
                    out += SmartGuideAlignment(
                        axis = SmartGuideAxis.Z,
                        coordMm = 0.0,
                        startMm = Vector3Mm(box.minX - pad, y, 0.0),
                        endMm = Vector3Mm(box.maxX + pad, y, 0.0),
                        kind = SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO,
                        targetPartName = "Origin Z"
                    )
                }
            }
        }
        return out
    }

    private fun collectAlignmentsForResize(
        box: PartBoundsMm,
        stationaryParts: List<PartBoundsMm>,
        draggedMinX: Boolean,
        draggedMaxX: Boolean,
        draggedMinY: Boolean,
        draggedMaxY: Boolean,
        draggedMinZ: Boolean,
        draggedMaxZ: Boolean,
        toleranceMm: Double
    ): List<SmartGuideAlignment> {
        val out = mutableListOf<SmartGuideAlignment>()
        fun checkBoundary(axis: SmartGuideAxis, coord: Double, kindMin: Boolean) {
            var count = 0
            for (s in stationaryParts) {
                if (count >= 2) break
                val targets = listOf(
                    s.minFor(axis) to if (kindMin) SmartGuideAlignmentKind.MIN_TO_MIN else SmartGuideAlignmentKind.ABUT_FLUSH,
                    s.maxFor(axis) to if (!kindMin) SmartGuideAlignmentKind.MAX_TO_MAX else SmartGuideAlignmentKind.ABUT_FLUSH,
                    s.centerFor(axis) to SmartGuideAlignmentKind.CENTER_TO_CENTER
                )
                val match = targets.firstOrNull { (t, _) -> abs(t - coord) <= toleranceMm }
                if (match != null) {
                    out += buildAlignmentLine(axis, match.first, box, s, match.second)
                    count++
                }
            }
        }
        if (draggedMinX) checkBoundary(SmartGuideAxis.X, box.minX, true)
        if (draggedMaxX) checkBoundary(SmartGuideAxis.X, box.maxX, false)
        if (draggedMinY) checkBoundary(SmartGuideAxis.Y, box.minY, true)
        if (draggedMaxY) checkBoundary(SmartGuideAxis.Y, box.maxY, false)
        if (draggedMinY && abs(box.minY) <= toleranceMm) {
            val pad = 80.0
            out += SmartGuideAlignment(
                axis = SmartGuideAxis.Y,
                coordMm = 0.0,
                startMm = Vector3Mm(box.minX - pad, 0.0, box.centerZ),
                endMm = Vector3Mm(box.maxX + pad, 0.0, box.centerZ),
                kind = SmartGuideAlignmentKind.FLOOR_ZERO,
                targetPartName = "Floor"
            )
        }
        if (draggedMinZ) checkBoundary(SmartGuideAxis.Z, box.minZ, true)
        if (draggedMaxZ) checkBoundary(SmartGuideAxis.Z, box.maxZ, false)
        return out
    }

    private fun buildAlignmentLine(
        axis: SmartGuideAxis,
        coordMm: Double,
        a: PartBoundsMm,
        b: PartBoundsMm,
        kind: SmartGuideAlignmentKind
    ): SmartGuideAlignment {
        val start: Vector3Mm
        val end: Vector3Mm
        when (axis) {
            SmartGuideAxis.X -> {
                val y = ((a.maxY + b.maxY) * 0.5).coerceAtLeast(10.0)
                val z1 = min(a.centerZ, b.centerZ) - 40.0
                val z2 = max(a.centerZ, b.centerZ) + 40.0
                start = Vector3Mm(coordMm, y, z1)
                end = Vector3Mm(coordMm, y, z2)
            }
            SmartGuideAxis.Y -> {
                val z = (a.maxZ + b.maxZ) * 0.5
                val x1 = min(a.centerX, b.centerX) - 40.0
                val x2 = max(a.centerX, b.centerX) + 40.0
                start = Vector3Mm(x1, coordMm, z)
                end = Vector3Mm(x2, coordMm, z)
            }
            SmartGuideAxis.Z -> {
                val y = ((a.maxY + b.maxY) * 0.5).coerceAtLeast(10.0)
                val x1 = min(a.centerX, b.centerX) - 40.0
                val x2 = max(a.centerX, b.centerX) + 40.0
                start = Vector3Mm(x1, y, coordMm)
                end = Vector3Mm(x2, y, coordMm)
            }
        }
        return SmartGuideAlignment(
            axis = axis,
            coordMm = coordMm,
            startMm = start,
            endMm = end,
            kind = kind,
            targetPartName = b.name
        )
    }
}
