package com.bilal.woodworks.domain.calc

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Simple 3D point/vector in millimeters used by the 3D Tape Measure tool.
 */
data class Vec3Mm(
    val x: Double,
    val y: Double,
    val z: Double
) {
    operator fun minus(other: Vec3Mm): Vec3Mm = Vec3Mm(x - other.x, y - other.y, z - other.z)
    operator fun plus(other: Vec3Mm): Vec3Mm = Vec3Mm(x + other.x, y + other.y, z + other.z)
    fun length(): Double = sqrt(x * x + y * y + z * z)
}

/**
 * Which distance metric is highlighted by the 3D Tape Measure overlay.
 */
enum class TapePointMode {
    /** Closest clear gap between the two parts' bounding boxes (shows 0 for flush, warning for overlap). */
    FACE_CLEARANCE,

    /** Distance between the centers of Part A and Part B along with XYZ offsets. */
    CENTER_TO_CENTER,

    /** Exact 3D diagonal distance between the surface points tapped on Part A and Part B. */
    EXACT_POINTS
}

/**
 * Anchored reference on a single 3D part.
 * [hitLocalMm] is stored relative to the part's bounding box center so the point
 * tracks smoothly if the part is later moved.
 */
data class TapeAnchor(
    val partId: String,
    val partName: String,
    val hitLocalMm: Vec3Mm,
    val boundsMm: PartBoundsMm
) {
    val centerMm: Vec3Mm
        get() = Vec3Mm(
            x = (boundsMm.minX + boundsMm.maxX) * 0.5,
            y = (boundsMm.minY + boundsMm.maxY) * 0.5,
            z = (boundsMm.minZ + boundsMm.maxZ) * 0.5
        )

    val hitWorldMm: Vec3Mm
        get() = centerMm + hitLocalMm

    companion object {
        fun fromWorldHit(
            partId: String,
            partName: String,
            boundsMm: PartBoundsMm,
            hitWorldMm: Vec3Mm
        ): TapeAnchor {
            val center = Vec3Mm(
                x = (boundsMm.minX + boundsMm.maxX) * 0.5,
                y = (boundsMm.minY + boundsMm.maxY) * 0.5,
                z = (boundsMm.minZ + boundsMm.maxZ) * 0.5
            )
            return TapeAnchor(
                partId = partId,
                partName = partName,
                hitLocalMm = hitWorldMm - center,
                boundsMm = boundsMm
            )
        }
    }
}

/**
 * Full 3D measurement result between two parts supporting Gap/Clearance,
 * Center-to-Center, and Exact Tap-Point modes simultaneously.
 */
data class TapeMeasurement(
    val id: String,
    val anchorA: TapeAnchor,
    val anchorB: TapeAnchor,
    val clearanceStartMm: Vec3Mm,
    val clearanceEndMm: Vec3Mm,
    val clearanceDistanceMm: Double,
    val gapXMm: Double,
    val gapYMm: Double,
    val gapZMm: Double,
    val isOverlapping: Boolean,
    val isTouching: Boolean,
    val overlapXMm: Double,
    val overlapYMm: Double,
    val overlapZMm: Double,
    val minOverlapDepthMm: Double,
    val centerToCenterMm: Double,
    val centerDxMm: Double,
    val centerDyMm: Double,
    val centerDzMm: Double,
    val pointToPointMm: Double,
    val pointDxMm: Double,
    val pointDyMm: Double,
    val pointDzMm: Double,
    val activeMode: TapePointMode = TapePointMode.FACE_CLEARANCE
) {
    fun activeStartMm(): Vec3Mm = when (activeMode) {
        TapePointMode.FACE_CLEARANCE -> clearanceStartMm
        TapePointMode.CENTER_TO_CENTER -> anchorA.centerMm
        TapePointMode.EXACT_POINTS -> anchorA.hitWorldMm
    }

    fun activeEndMm(): Vec3Mm = when (activeMode) {
        TapePointMode.FACE_CLEARANCE -> clearanceEndMm
        TapePointMode.CENTER_TO_CENTER -> anchorB.centerMm
        TapePointMode.EXACT_POINTS -> anchorB.hitWorldMm
    }

    fun activeDistanceMm(): Double = when (activeMode) {
        TapePointMode.FACE_CLEARANCE -> if (isOverlapping) minOverlapDepthMm else clearanceDistanceMm
        TapePointMode.CENTER_TO_CENTER -> centerToCenterMm
        TapePointMode.EXACT_POINTS -> pointToPointMm
    }

    /** Returns signed/clear (ΔX, ΔY, ΔZ) deltas matching [activeMode]. */
    fun activeAxisDeltasMm(): Triple<Double, Double, Double> = when (activeMode) {
        TapePointMode.FACE_CLEARANCE -> Triple(gapXMm, gapYMm, gapZMm)
        TapePointMode.CENTER_TO_CENTER -> Triple(abs(centerDxMm), abs(centerDyMm), abs(centerDzMm))
        TapePointMode.EXACT_POINTS -> Triple(abs(pointDxMm), abs(pointDyMm), abs(pointDzMm))
    }

    /** Midpoint of the active 3D measurement segment in mm. */
    fun activeMidpointMm(): Vec3Mm {
        val s = activeStartMm()
        val e = activeEndMm()
        return Vec3Mm(
            x = (s.x + e.x) * 0.5,
            y = (s.y + e.y) * 0.5,
            z = (s.z + e.z) * 0.5
        )
    }
}

/**
 * Pure JVM geometry engine for the 3D Tape Measure tool.
 */
object TapeMeasureEngine {

    private const val TOUCH_EPSILON_MM = 0.5

    private data class IntervalGapResult(
        val pointA: Double,
        val pointB: Double,
        /** Positive when separated, zero when touching, negative when overlapping. */
        val signedGap: Double,
        val overlapDepth: Double
    )

    private fun intervalGap(aMin: Double, aMax: Double, bMin: Double, bMax: Double): IntervalGapResult {
        return when {
            aMax < bMin -> IntervalGapResult(
                pointA = aMax,
                pointB = bMin,
                signedGap = bMin - aMax,
                overlapDepth = 0.0
            )
            bMax < aMin -> IntervalGapResult(
                pointA = aMin,
                pointB = bMax,
                signedGap = aMin - bMax,
                overlapDepth = 0.0
            )
            else -> {
                val lo = max(aMin, bMin)
                val hi = min(aMax, bMax)
                val mid = (lo + hi) * 0.5
                val ov = (hi - lo).coerceAtLeast(0.0)
                IntervalGapResult(
                    pointA = mid,
                    pointB = mid,
                    signedGap = if (ov > TOUCH_EPSILON_MM) -ov else 0.0,
                    overlapDepth = ov
                )
            }
        }
    }

    /**
     * Computes a complete 3D measurement between [anchorA] and [anchorB].
     */
    fun measure(
        anchorA: TapeAnchor,
        anchorB: TapeAnchor,
        mode: TapePointMode = TapePointMode.FACE_CLEARANCE,
        id: String = "active"
    ): TapeMeasurement {
        val a = anchorA.boundsMm
        val b = anchorB.boundsMm

        val gx = intervalGap(a.minX, a.maxX, b.minX, b.maxX)
        val gy = intervalGap(a.minY, a.maxY, b.minY, b.maxY)
        val gz = intervalGap(a.minZ, a.maxZ, b.minZ, b.maxZ)

        val clearanceStart = Vec3Mm(gx.pointA, gy.pointA, gz.pointA)
        val clearanceEnd = Vec3Mm(gx.pointB, gy.pointB, gz.pointB)

        val posGapX = max(0.0, gx.signedGap)
        val posGapY = max(0.0, gy.signedGap)
        val posGapZ = max(0.0, gz.signedGap)
        val isOverlapping = gx.overlapDepth > TOUCH_EPSILON_MM &&
            gy.overlapDepth > TOUCH_EPSILON_MM &&
            gz.overlapDepth > TOUCH_EPSILON_MM

        val clearanceDist = if (isOverlapping) {
            0.0
        } else {
            sqrt(posGapX * posGapX + posGapY * posGapY + posGapZ * posGapZ)
        }
        val isTouching = !isOverlapping && clearanceDist <= TOUCH_EPSILON_MM
        val minOverlap = if (isOverlapping) {
            min(gx.overlapDepth, min(gy.overlapDepth, gz.overlapDepth))
        } else 0.0

        val cA = anchorA.centerMm
        val cB = anchorB.centerMm
        val cDx = cB.x - cA.x
        val cDy = cB.y - cA.y
        val cDz = cB.z - cA.z
        val cDist = sqrt(cDx * cDx + cDy * cDy + cDz * cDz)

        val pA = anchorA.hitWorldMm
        val pB = anchorB.hitWorldMm
        val pDx = pB.x - pA.x
        val pDy = pB.y - pA.y
        val pDz = pB.z - pA.z
        val pDist = sqrt(pDx * pDx + pDy * pDy + pDz * pDz)

        return TapeMeasurement(
            id = id,
            anchorA = anchorA,
            anchorB = anchorB,
            clearanceStartMm = clearanceStart,
            clearanceEndMm = clearanceEnd,
            clearanceDistanceMm = clearanceDist,
            gapXMm = if (gx.signedGap > 0.0) gx.signedGap else -gx.overlapDepth,
            gapYMm = if (gy.signedGap > 0.0) gy.signedGap else -gy.overlapDepth,
            gapZMm = if (gz.signedGap > 0.0) gz.signedGap else -gz.overlapDepth,
            isOverlapping = isOverlapping,
            isTouching = isTouching,
            overlapXMm = gx.overlapDepth,
            overlapYMm = gy.overlapDepth,
            overlapZMm = gz.overlapDepth,
            minOverlapDepthMm = minOverlap,
            centerToCenterMm = cDist,
            centerDxMm = cDx,
            centerDyMm = cDy,
            centerDzMm = cDz,
            pointToPointMm = pDist,
            pointDxMm = pDx,
            pointDyMm = pDy,
            pointDzMm = pDz,
            activeMode = mode
        )
    }

    /**
     * Refreshes an existing measurement against live part bounds.
     * Returns null if either part was removed from the scene.
     */
    fun refreshMeasurement(
        existing: TapeMeasurement,
        boundsByPartId: Map<String, PartBoundsMm>,
        namesByPartId: Map<String, String> = emptyMap()
    ): TapeMeasurement? {
        val bA = boundsByPartId[existing.anchorA.partId] ?: return null
        val bB = boundsByPartId[existing.anchorB.partId] ?: return null
        val a = existing.anchorA.copy(
            boundsMm = bA,
            partName = namesByPartId[existing.anchorA.partId] ?: existing.anchorA.partName
        )
        val b = existing.anchorB.copy(
            boundsMm = bB,
            partName = namesByPartId[existing.anchorB.partId] ?: existing.anchorB.partName
        )
        return measure(a, b, mode = existing.activeMode, id = existing.id)
    }

    /**
     * Formats a compact shareable text summary for clipboard copy.
     */
    fun formatSummaryText(
        m: TapeMeasurement,
        formatLen: (Double) -> String
    ): String {
        val modeName = when (m.activeMode) {
            TapePointMode.FACE_CLEARANCE -> when {
                m.isOverlapping -> "Overlap"
                m.isTouching -> "Flush"
                else -> "Gap"
            }
            TapePointMode.CENTER_TO_CENTER -> "Center-to-Center"
            TapePointMode.EXACT_POINTS -> "Point-to-Point"
        }
        val (dx, dy, dz) = m.activeAxisDeltasMm()
        val mainVal = formatLen(m.activeDistanceMm())
        return "${m.anchorA.partName} → ${m.anchorB.partName} | $modeName: $mainVal " +
            "(ΔX ${formatLen(abs(dx))}, ΔY ${formatLen(abs(dy))}, ΔZ ${formatLen(abs(dz))})"
    }
}
