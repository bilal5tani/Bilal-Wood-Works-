package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.StudioArrayAxis
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * User-selectable gizmo visual & hit-target size preset.
 */
@Serializable
enum class GizmoSize(val scaleMultiplier: Float) {
    SMALL(0.76f),
    MEDIUM(1.00f),
    LARGE(1.32f)
}

/**
 * User-selectable gizmo tool mode (available in Settings and Top Tools Tray submenu).
 */
@Serializable
enum class GizmoToolMode {
    ALL_IN_ONE,
    MOVE_ONLY,
    ROTATE_ONLY,
    SCALE_ONLY
}

/**
 * Signed axis multipliers (+1f or -1f) for dynamic 3ds Max style gizmo flipping.
 */
data class GizmoAxisSigns(
    val x: Float = 1f,
    val y: Float = 1f,
    val z: Float = 1f
) {
    fun signFor(axis: StudioArrayAxis): Float = when (axis) {
        StudioArrayAxis.X -> x
        StudioArrayAxis.Y -> y
        StudioArrayAxis.Z -> z
    }
}

/**
 * Pure screen-space point returned by viewport projection callbacks.
 */
data class GizmoScreenPt(val x: Float, val y: Float)

/**
 * Pure math helpers for dynamic camera/screen-aware gizmo flipping,
 * distance-scaled precision rotation, and configurable sensitivities.
 */
object GizmoMath {

    /**
     * Base hysteresis threshold on dot(worldAxis, cameraDir) at sensitivity = 1.0x.
     */
    const val CAMERA_FLIP_DEADZONE = 0.10f

    /**
     * Base screen clearance advantage (px) required before forcing an opposite flip
     * when the current axis tip clips off-screen (at sensitivity = 1.0x).
     */
    const val SCREEN_FLIP_HYSTERESIS_PX = 14f

    /**
     * Computes inside-viewport clearance in pixels (negative means clipped or behind camera).
     */
    fun screenClearancePx(
        pt: GizmoScreenPt?,
        vpW: Float,
        vpH: Float,
        marginPx: Float
    ): Float {
        if (pt == null) return -10_000f
        if (!pt.x.isFinite() || !pt.y.isFinite()) return -10_000f
        val left = pt.x - marginPx
        val right = (vpW - marginPx) - pt.x
        val top = pt.y - marginPx
        val bottom = (vpH - marginPx) - pt.y
        return min(min(left, right), min(top, bottom))
    }

    /**
     * Effective flip deadzone scaled inversely by flipping sensitivity (0.2x..2.0x).
     * Low sensitivity = wider deadzone (steadier). High sensitivity = narrower deadzone (flips eagerly).
     */
    fun effectiveFlipDeadzone(flipSensitivity: Float): Float {
        val sens = flipSensitivity.coerceIn(0.2f, 2.0f)
        return (CAMERA_FLIP_DEADZONE / sens).coerceIn(0.02f, 0.45f)
    }

    /**
     * Effective screen-edge margin scaled directly by flipping sensitivity (0.2x..2.0x).
     * High sensitivity flips earlier before the arrow reaches the viewport edge.
     */
    fun effectiveFlipMarginPx(baseMarginPx: Float, flipSensitivity: Float): Float {
        val sens = flipSensitivity.coerceIn(0.2f, 2.0f)
        return baseMarginPx * (0.45f + 0.55f * sens)
    }

    /**
     * Effective screen clearance hysteresis scaled inversely by flipping sensitivity.
     */
    fun effectiveScreenFlipHysteresisPx(flipSensitivity: Float): Float {
        val sens = flipSensitivity.coerceIn(0.2f, 2.0f)
        return (SCREEN_FLIP_HYSTERESIS_PX / sens).coerceIn(4f, 40f)
    }

    /**
     * Resolves a single axis sign (+1f / -1f) using:
     * 1) Screen-edge clipping protection (flip immediately if current tip leaves viewport
     *    and the opposite tip has clearly better visibility).
     * 2) 3ds Max camera-facing quadrant orientation with sensitivity-scaled deadzone hysteresis.
     */
    fun resolveAxisSign(
        axisDotToEye: Float,
        posTip: GizmoScreenPt?,
        negTip: GizmoScreenPt?,
        vpW: Float,
        vpH: Float,
        marginPx: Float,
        prevSign: Float,
        flipSensitivity: Float = 1.0f
    ): Float {
        val normPrev = if (prevSign < 0f) -1f else 1f
        val effMargin = effectiveFlipMarginPx(marginPx, flipSensitivity)
        val effHyst = effectiveScreenFlipHysteresisPx(flipSensitivity)
        val effDeadzone = effectiveFlipDeadzone(flipSensitivity)

        val posClear = screenClearancePx(posTip, vpW, vpH, effMargin)
        val negClear = screenClearancePx(negTip, vpW, vpH, effMargin)
        val prevClear = if (normPrev > 0f) posClear else negClear
        val oppClear = if (normPrev > 0f) negClear else posClear

        if (prevClear < 0f && oppClear > prevClear + effHyst) {
            return -normPrev
        }

        val camDesired = when {
            axisDotToEye > effDeadzone -> 1f
            axisDotToEye < -effDeadzone -> -1f
            else -> normPrev
        }
        val camClear = if (camDesired > 0f) posClear else negClear
        val altClear = if (camDesired > 0f) negClear else posClear
        return if (camClear < 0f && altClear > camClear + effHyst) {
            -camDesired
        } else {
            camDesired
        }
    }

    /**
     * Computes dynamic X/Y/Z signs for the gizmo origin given camera eye position,
     * screen projection of +/- axis tip points, and flip sensitivity (0.2x..2.0x).
     */
    fun computeDynamicSigns(
        originX: Float,
        originY: Float,
        originZ: Float,
        eyeX: Float,
        eyeY: Float,
        eyeZ: Float,
        posXTip: GizmoScreenPt?,
        negXTip: GizmoScreenPt?,
        posYTip: GizmoScreenPt?,
        negYTip: GizmoScreenPt?,
        posZTip: GizmoScreenPt?,
        negZTip: GizmoScreenPt?,
        vpW: Float,
        vpH: Float,
        marginPx: Float,
        prev: GizmoAxisSigns = GizmoAxisSigns(),
        flipSensitivity: Float = 1.0f
    ): GizmoAxisSigns {
        val dx = eyeX - originX
        val dy = eyeY - originY
        val dz = eyeZ - originZ
        val len = sqrt(dx * dx + dy * dy + dz * dz)
        val nx = if (len > 1e-4f) dx / len else 0f
        val ny = if (len > 1e-4f) dy / len else 1f
        val nz = if (len > 1e-4f) dz / len else 0f

        return GizmoAxisSigns(
            x = resolveAxisSign(nx, posXTip, negXTip, vpW, vpH, marginPx, prev.x, flipSensitivity),
            y = resolveAxisSign(ny, posYTip, negYTip, vpW, vpH, marginPx, prev.y, flipSensitivity),
            z = resolveAxisSign(nz, posZTip, negZTip, vpW, vpH, marginPx, prev.z, flipSensitivity)
        )
    }

    /**
     * Distance-based precision rotation speed multiplier.
     * Dragging on/near the gizmo ring (curDist == baseRadius) yields 1.0x speed.
     * Moving farther from the origin slows rotation smoothly (down to 0.08x) so the
     * user can dial exact fractional degrees with ease.
     */
    fun computeRotateDistanceSpeedScale(
        baseRadiusPx: Float,
        curDistFromOriginPx: Float
    ): Float {
        val base = baseRadiusPx.coerceAtLeast(32f)
        val cur = curDistFromOriginPx.coerceAtLeast(16f)
        if (cur <= base) {
            return (base / cur).pow(0.45f).coerceIn(1.0f, 1.55f)
        }
        return (base / cur).pow(1.25f).coerceIn(0.08f, 1.0f)
    }

    /**
     * Computes incremental rotation step in degrees from a single drag move delta
     * projected along the active tangent vector, scaled by current finger distance
     * from the gizmo origin and user-configured rotation sensitivity (0.3x..2.5x).
     */
    fun computeRotationStepDeg(
        dx: Float,
        dy: Float,
        tangentX: Float,
        tangentY: Float,
        baseRadiusPx: Float,
        curDistFromOriginPx: Float,
        baseDegPerPx: Float = 0.58f,
        rotationSensitivity: Float = 1.0f
    ): Double {
        val tLen = hypot(tangentX, tangentY).coerceAtLeast(1e-4f)
        val tx = tangentX / tLen
        val ty = tangentY / tLen
        val projPx = dx * tx + dy * ty
        val speedScale = computeRotateDistanceSpeedScale(baseRadiusPx, curDistFromOriginPx)
        val sens = rotationSensitivity.coerceIn(0.3f, 2.5f)
        return (projPx * baseDegPerPx * speedScale * sens).toDouble()
    }

    /**
     * Applies user-configured scaling sensitivity (0.3x..2.5x) to a raw world-space drag delta.
     */
    fun applyScalingSensitivity(rawDeltaM: Float, scalingSensitivity: Float): Float {
        return rawDeltaM * scalingSensitivity.coerceIn(0.3f, 2.5f)
    }

    /**
     * Formats an angle readout cleanly for the protractor badge.
     */
    fun formatDegreeLabel(deltaDeg: Double, showDecimal: Boolean): String {
        val sign = if (deltaDeg > 0.05) "+" else ""
        return if (showDecimal || abs(deltaDeg % 1.0) >= 0.05 && abs(deltaDeg) < 10.0) {
            String.format(java.util.Locale.US, "%s%.1f°", sign, deltaDeg)
        } else {
            val rounded = kotlin.math.round(deltaDeg).toInt()
            val intSign = if (rounded > 0) "+" else ""
            "$intSign${rounded}°"
        }
    }

    /**
     * Normalizes any angle in degrees to [0.0, 360.0).
     */
    fun normalizeAngle360(deg: Double): Double {
        val mod = deg % 360.0
        return if (mod < 0.0) mod + 360.0 else if (mod == -0.0) 0.0 else mod
    }

    /**
     * Resolves the reference world angle (in [0, 360)) for a multi-selected group of parts
     * along a rotation axis so magnetic H/V (0°/90°/180°/270°) and 45° snapping align the
     * actual world orientation of the group to the grid rather than only snapping the drag delta.
     *
     * Prefers the largest angular cluster (within 1.0° circular tolerance), breaking ties by
     * picking the cluster containing the first selected part.
     */
    fun resolveGroupStartAngleDeg(anglesDeg: List<Double>): Double {
        if (anglesDeg.isEmpty()) return 0.0
        val normalized = anglesDeg.map(::normalizeAngle360)
        if (normalized.size == 1) return normalized.first()

        var bestAngle = normalized.first()
        var bestCount = 0
        for (candidate in normalized) {
            var count = 0
            for (other in normalized) {
                val diff = abs(other - candidate)
                if (diff <= 1.0 || diff >= 359.0) {
                    count++
                }
            }
            if (count > bestCount) {
                bestCount = count
                bestAngle = candidate
            }
        }
        return bestAngle
    }

    /**
     * Applies light magnetic snapping to the item's ABSOLUTE world angle on the grid:
     * - Snaps to 0°/90°/180°/270° (Horizontal / Vertical alignment) within [cardinalMagnetDeg]
     * - Snaps to 45°/135°/225°/315° (Diagonal alignment) within [diagonalMagnetDeg]
     *
     * Works regardless of starting angle (e.g., starting at 17° snaps cleanly to 0°, 45°, or 90°).
     */
    fun snapWorldRotationAngle(
        startAngleDeg: Double,
        rawDeltaDeg: Double,
        cardinalMagnetDeg: Double = 4.5,
        diagonalMagnetDeg: Double = 3.2
    ): RotationSnapResult {
        val rawWorld = startAngleDeg + rawDeltaDeg
        val nearest90 = kotlin.math.round(rawWorld / 90.0) * 90.0
        val diff90 = abs(rawWorld - nearest90)
        if (diff90 <= cardinalMagnetDeg) {
            val normTarget = normalizeAngle360(nearest90)
            return RotationSnapResult(
                snappedDeltaDeg = nearest90 - startAngleDeg,
                rawWorldAngleDeg = normalizeAngle360(rawWorld),
                effectiveWorldAngleDeg = normTarget,
                snappedWorldAngleDeg = normTarget,
                alignKind = RotationAlignKind.HORIZONTAL_VERTICAL,
                didSnap = true
            )
        }
        val nearest45 = kotlin.math.round(rawWorld / 45.0) * 45.0
        val diff45 = abs(rawWorld - nearest45)
        if (diff45 <= diagonalMagnetDeg && (kotlin.math.round(nearest45).toInt() % 90 != 0)) {
            val normTarget = normalizeAngle360(nearest45)
            return RotationSnapResult(
                snappedDeltaDeg = nearest45 - startAngleDeg,
                rawWorldAngleDeg = normalizeAngle360(rawWorld),
                effectiveWorldAngleDeg = normTarget,
                snappedWorldAngleDeg = normTarget,
                alignKind = RotationAlignKind.DIAGONAL_45,
                didSnap = true
            )
        }
        return RotationSnapResult(
            snappedDeltaDeg = rawDeltaDeg,
            rawWorldAngleDeg = normalizeAngle360(rawWorld),
            effectiveWorldAngleDeg = normalizeAngle360(rawWorld),
            snappedWorldAngleDeg = null,
            alignKind = RotationAlignKind.NONE,
            didSnap = false
        )
    }
}

/**
 * Alignment family detected when rotating relative to the world grid.
 */
enum class RotationAlignKind {
    NONE,
    HORIZONTAL_VERTICAL,
    DIAGONAL_45
}

/**
 * Result of world-angle magnetic snapping during gizmo rotation.
 */
data class RotationSnapResult(
    val snappedDeltaDeg: Double,
    val rawWorldAngleDeg: Double,
    val effectiveWorldAngleDeg: Double,
    val snappedWorldAngleDeg: Double?,
    val alignKind: RotationAlignKind,
    val didSnap: Boolean
)
