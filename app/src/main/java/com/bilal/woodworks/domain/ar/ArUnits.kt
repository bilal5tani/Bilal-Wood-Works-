package com.bilal.woodworks.domain.ar

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Single source of truth for converting between WoodCraft's internal millimeters (mm)
 * and ARCore / Filament meters (m), plus room-space formatting and clearance math.
 *
 * Always use [mmToM] / [mToMm] for every ARCore transform so furniture renders at exact 1:1 scale.
 */
object ArUnits {
    const val MM_PER_METER: Double = 1000.0
    const val MM_PER_INCH: Double = 25.4
    const val INCHES_PER_FOOT: Int = 12
    const val DEFAULT_WALL_GAP_MM: Double = 20.0
    const val DEFAULT_CLEARANCE_MM: Double = 20.0
    const val MIN_VALID_DIMENSION_MM: Double = 50.0
    const val MAX_VALID_DIMENSION_MM: Double = 12_000.0

    /** Converts millimeters to meters for ARCore / Filament nodes (1:1 real scale). */
    fun mmToM(mm: Double): Float = (mm / MM_PER_METER).toFloat()

    /** Converts millimeters (Float) to meters for ARCore / Filament nodes. */
    fun mmToM(mm: Float): Float = (mm / 1000f)

    /** Converts meters from ARCore hit-tests/anchors back to millimeters. */
    fun mToMm(meters: Float): Double = meters.toDouble() * MM_PER_METER

    /** Converts meters (Double) to millimeters. */
    fun mToMm(meters: Double): Double = meters * MM_PER_METER

    /** Euclidean distance between two 3D ARCore world-space points (meters) returned in millimeters. */
    fun distanceMm(
        ax: Float,
        ay: Float,
        az: Float,
        bx: Float,
        by: Float,
        bz: Float
    ): Double {
        val dx = (bx - ax).toDouble()
        val dy = (by - ay).toDouble()
        val dz = (bz - az).toDouble()
        return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz) * MM_PER_METER
    }

    /** Formats millimeters as rounded integer mm, e.g. "1829 mm". */
    fun formatMm(mm: Double): String = "${mm.roundToInt()} mm"

    /** Formats millimeters as feet and inches, e.g. 6' 0" or 2' 6.5". */
    fun formatFeetInches(mm: Double): String {
        val safeMm = mm.coerceAtLeast(0.0)
        val totalInches = safeMm / MM_PER_INCH
        var feet = floor(totalInches / INCHES_PER_FOOT).toInt()
        var inches = totalInches - feet * INCHES_PER_FOOT
        // Round to nearest half-inch for readable carpenter feedback
        val roundedHalfInches = (inches * 2.0).roundToInt() / 2.0
        if (roundedHalfInches >= INCHES_PER_FOOT.toDouble()) {
            feet += 1
            inches = 0.0
        } else {
            inches = roundedHalfInches
        }
        val inchText = if (abs(inches - inches.roundToInt()) < 0.01) {
            "${inches.roundToInt()}\""
        } else {
            String.format("%.1f\"", inches)
        }
        return "$feet' $inchText"
    }

    /** Compact dual label for live AR chips, e.g. "1829 mm (6' 0\")". */
    fun formatMmAndFtIn(mm: Double): String = "${formatMm(mm)} (${formatFeetInches(mm)})"

    /** Short chip label using mm and ft-in, e.g. "W 1829mm · 6' 0\"". */
    fun formatChip(prefix: String, mm: Double): String =
        "$prefix ${mm.roundToInt()}mm · ${formatFeetInches(mm)}"
}

enum class ArMeasureTab {
    WIDTH,
    HEIGHT,
    DEPTH
}

/**
 * Room measurements captured in AR (in millimeters).
 * Stored inside SavedStateHandle so measurements survive rotation / process recreation.
 */
data class ArSpace(
    val widthMm: Double? = null,
    val heightMm: Double? = null,
    val depthMm: Double? = null
) {
    val hasAnyMeasurement: Boolean
        get() = widthMm != null || heightMm != null || depthMm != null

    val isComplete: Boolean
        get() = widthMm != null && heightMm != null && depthMm != null

    fun valueFor(tab: ArMeasureTab): Double? = when (tab) {
        ArMeasureTab.WIDTH -> widthMm
        ArMeasureTab.HEIGHT -> heightMm
        ArMeasureTab.DEPTH -> depthMm
    }

    fun withMeasurement(tab: ArMeasureTab, mm: Double): ArSpace {
        val clamped = mm.coerceIn(ArUnits.MIN_VALID_DIMENSION_MM, ArUnits.MAX_VALID_DIMENSION_MM)
        return when (tab) {
            ArMeasureTab.WIDTH -> copy(widthMm = clamped)
            ArMeasureTab.HEIGHT -> copy(heightMm = clamped)
            ArMeasureTab.DEPTH -> copy(depthMm = clamped)
        }
    }

    fun clear(tab: ArMeasureTab): ArSpace = when (tab) {
        ArMeasureTab.WIDTH -> copy(widthMm = null)
        ArMeasureTab.HEIGHT -> copy(heightMm = null)
        ArMeasureTab.DEPTH -> copy(depthMm = null)
    }
}

enum class ArFitStatus {
    NO_MEASUREMENT,
    FITS,
    TOO_LARGE
}

data class ArAxisFit(
    val axis: ArMeasureTab,
    val designMm: Double,
    val roomMm: Double?,
    val clearanceMm: Double = ArUnits.DEFAULT_CLEARANCE_MM
) {
    /** Positive means extra space left; negative means design exceeds room by that amount. */
    val diffMm: Double?
        get() = roomMm?.let { it - designMm }

    /** Suggested design dimension leaving [clearanceMm] free (never exceeds original if it already fits snugly? Wait: suggest max fit with clearance). */
    val suggestedMm: Double?
        get() = roomMm?.let { (it - clearanceMm).coerceAtLeast(100.0) }

    val fits: Boolean
        get() = roomMm == null || designMm <= roomMm

    val needsResize: Boolean
        get() = roomMm != null && designMm > roomMm
}

data class ArFitCheckResult(
    val status: ArFitStatus,
    val widthFit: ArAxisFit,
    val heightFit: ArAxisFit,
    val depthFit: ArAxisFit,
    val suggestedWidthMm: Double,
    val suggestedHeightMm: Double,
    val suggestedDepthMm: Double,
    val clearanceMm: Double = ArUnits.DEFAULT_CLEARANCE_MM
) {
    val axes: List<ArAxisFit> get() = listOf(widthFit, heightFit, depthFit)

    val hasAnyResizeSuggestion: Boolean
        get() = widthFit.needsResize || heightFit.needsResize || depthFit.needsResize

    companion object {
        fun evaluate(
            designWidthMm: Double,
            designHeightMm: Double,
            designDepthMm: Double,
            space: ArSpace,
            clearanceMm: Double = ArUnits.DEFAULT_CLEARANCE_MM
        ): ArFitCheckResult {
            val wFit = ArAxisFit(ArMeasureTab.WIDTH, designWidthMm, space.widthMm, clearanceMm)
            val hFit = ArAxisFit(ArMeasureTab.HEIGHT, designHeightMm, space.heightMm, clearanceMm)
            val dFit = ArAxisFit(ArMeasureTab.DEPTH, designDepthMm, space.depthMm, clearanceMm)

            val status = when {
                !space.hasAnyMeasurement -> ArFitStatus.NO_MEASUREMENT
                wFit.fits && hFit.fits && dFit.fits -> ArFitStatus.FITS
                else -> ArFitStatus.TOO_LARGE
            }

            return ArFitCheckResult(
                status = status,
                widthFit = wFit,
                heightFit = hFit,
                depthFit = dFit,
                suggestedWidthMm = if (wFit.needsResize) (wFit.suggestedMm ?: designWidthMm) else designWidthMm,
                suggestedHeightMm = if (hFit.needsResize) (hFit.suggestedMm ?: designHeightMm) else designHeightMm,
                suggestedDepthMm = if (dFit.needsResize) (dFit.suggestedMm ?: designDepthMm) else designDepthMm,
                clearanceMm = clearanceMm
            )
        }
    }
}
