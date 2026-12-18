package com.bilal.woodworks.domain.units

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Serializable
enum class UnitSystem {
    FEET_INCHES_SUTAR,
    INCHES_SUTAR,
    MM,
    CM
}

data class FeetInchSutar(
    val feet: Int,
    val inches: Int,
    val sutar: Double
)

object UnitConverter {
    const val MM_PER_INCH: Double = 25.4
    const val SUTAR_PER_INCH: Double = 8.0
    const val MM_PER_SUTAR: Double = MM_PER_INCH / SUTAR_PER_INCH // 3.175 mm
    const val INCHES_PER_FOOT: Double = 12.0
    const val MM_PER_FOOT: Double = MM_PER_INCH * INCHES_PER_FOOT // 304.8 mm
    const val MM_PER_CM: Double = 10.0

    fun toMm(feet: Double = 0.0, inches: Double = 0.0, sutar: Double = 0.0): Double {
        return feet * MM_PER_FOOT + inches * MM_PER_INCH + sutar * MM_PER_SUTAR
    }

    fun toMmFromInches(inches: Double): Double = inches * MM_PER_INCH

    fun toMmFromSutar(sutar: Double): Double = sutar * MM_PER_SUTAR

    fun toMmFromCm(cm: Double): Double = cm * MM_PER_CM

    fun mmToCm(mm: Double): Double = mm / MM_PER_CM

    fun mmToInches(mm: Double): Double = mm / MM_PER_INCH

    fun mmToFeet(mm: Double): Double = mm / MM_PER_FOOT

    fun mmToSqFt(sqMm: Double): Double = sqMm / (MM_PER_FOOT * MM_PER_FOOT)

    fun mmToRunningFeet(mm: Double): Double = mm / MM_PER_FOOT

    fun mmToMeters(mm: Double): Double = mm / 1000.0

    fun fromMmToFeetInchSutar(mm: Double): FeetInchSutar {
        val safeMm = mm.coerceAtLeast(0.0)
        val totalSutar = safeMm / MM_PER_SUTAR
        val roundedTotalSutar = (totalSutar * 100.0).roundToInt() / 100.0

        val totalWholeInches = floor(roundedTotalSutar / SUTAR_PER_INCH + 1e-6).toInt()
        var feet = totalWholeInches / 12
        var inches = totalWholeInches % 12
        var sutar = roundedTotalSutar - (totalWholeInches * SUTAR_PER_INCH)

        // Snap near-8 sutar up to next inch cleanly for display
        if (sutar >= 7.95) {
            sutar = 0.0
            inches += 1
            if (inches >= 12) {
                inches = 0
                feet += 1
            }
        } else if (abs(sutar) < 0.05) {
            sutar = 0.0
        }

        return FeetInchSutar(feet = feet, inches = inches, sutar = sutar)
    }

    fun fromMmToInchesSutar(mm: Double): Pair<Int, Double> {
        val safeMm = mm.coerceAtLeast(0.0)
        val totalSutar = (safeMm / MM_PER_SUTAR * 100.0).roundToInt() / 100.0
        var inches = floor(totalSutar / SUTAR_PER_INCH + 1e-6).toInt()
        var sutar = totalSutar - (inches * SUTAR_PER_INCH)
        if (sutar >= 7.95) {
            sutar = 0.0
            inches += 1
        } else if (abs(sutar) < 0.05) {
            sutar = 0.0
        }
        return inches to sutar
    }

    fun format(mm: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.MM -> {
                val rounded = mm.roundToLong()
                if (abs(mm - rounded) < 0.05) "$rounded mm"
                else String.format("%.1f mm", mm)
            }
            UnitSystem.CM -> {
                val cm = mm / MM_PER_CM
                val roundedTenth = (cm * 10.0).roundToLong() / 10.0
                val whole = roundedTenth.roundToLong()
                if (abs(roundedTenth - whole) < 0.05) "$whole cm"
                else String.format("%.1f cm", roundedTenth)
            }
            UnitSystem.INCHES_SUTAR -> {
                val (inches, sutar) = fromMmToInchesSutar(mm)
                val sutarStr = formatSutar(sutar)
                if (sutarStr.isEmpty()) "${inches}\""
                else "${inches}\" ${sutarStr}s"
            }
            UnitSystem.FEET_INCHES_SUTAR -> {
                val (ft, inc, sut) = fromMmToFeetInchSutar(mm)
                val sutarStr = formatSutar(sut)
                buildString {
                    if (ft > 0) append("${ft}' ")
                    append("${inc}\"")
                    if (sutarStr.isNotEmpty()) append(" ${sutarStr}s")
                }.trim()
            }
        }
    }

    private fun formatSutar(sutar: Double): String {
        if (sutar < 0.05) return ""
        val rounded = (sutar * 2.0).roundToInt() / 2.0
        return if (abs(rounded - rounded.toInt()) < 0.01) {
            rounded.toInt().toString()
        } else {
            String.format("%.1f", rounded)
        }
    }

    /**
     * Rounds a cutting list dimension to nearest 0.5 mm without ever exceeding
     * the available physical fit envelope, ensuring total cut pieces fit cleanly.
     */
    fun roundForCuttingList(exactMm: Double, maxFitMm: Double = Double.MAX_VALUE): Double {
        val rounded = (exactMm * 2.0).roundToInt() / 2.0
        return if (rounded > maxFitMm) {
            floor(maxFitMm * 2.0) / 2.0
        } else {
            rounded
        }
    }

    /**
     * Steps a single unit segment up or down by [deltaSteps], automatically carrying or
     * borrowing across larger segments (e.g. 11" + 1 -> 1' 0", 0s - 0.5 -> 7.5s) while
     * clamping to [minMm].
     */
    fun stepDimensionMm(
        currentMm: Double,
        unitSystem: UnitSystem,
        segment: DimensionSegment,
        deltaSteps: Int,
        minMm: Double = 0.0
    ): Double {
        if (deltaSteps == 0) return currentMm.coerceAtLeast(minMm)
        val safeMm = currentMm.coerceAtLeast(0.0)
        return when (unitSystem) {
            UnitSystem.FEET_INCHES_SUTAR -> {
                val (ft, inc, sut) = fromMmToFeetInchSutar(safeMm)
                when (segment) {
                    DimensionSegment.FEET -> {
                        val newFt = (ft + deltaSteps).coerceAtLeast(0)
                        toMm(feet = newFt.toDouble(), inches = inc.toDouble(), sutar = sut)
                            .coerceAtLeast(minMm)
                    }
                    DimensionSegment.INCHES -> {
                        val newTotalInches = (ft * 12 + inc + deltaSteps).coerceAtLeast(0)
                        toMm(feet = 0.0, inches = newTotalInches.toDouble(), sutar = sut)
                            .coerceAtLeast(minMm)
                    }
                    DimensionSegment.SUTAR,
                    DimensionSegment.MM,
                    DimensionSegment.CM -> {
                        val snappedHalfSutar = ((safeMm / MM_PER_SUTAR) * 2.0).roundToInt() / 2.0
                        val newTotalSutar = (snappedHalfSutar + deltaSteps * 0.5).coerceAtLeast(0.0)
                        toMm(sutar = newTotalSutar).coerceAtLeast(minMm)
                    }
                }
            }
            UnitSystem.INCHES_SUTAR -> {
                val (inc, sut) = fromMmToInchesSutar(safeMm)
                when (segment) {
                    DimensionSegment.FEET,
                    DimensionSegment.INCHES -> {
                        val newInc = (inc + deltaSteps).coerceAtLeast(0)
                        toMm(inches = newInc.toDouble(), sutar = sut).coerceAtLeast(minMm)
                    }
                    DimensionSegment.SUTAR,
                    DimensionSegment.MM,
                    DimensionSegment.CM -> {
                        val snappedHalfSutar = ((safeMm / MM_PER_SUTAR) * 2.0).roundToInt() / 2.0
                        val newTotalSutar = (snappedHalfSutar + deltaSteps * 0.5).coerceAtLeast(0.0)
                        toMm(sutar = newTotalSutar).coerceAtLeast(minMm)
                    }
                }
            }
            UnitSystem.MM -> {
                val baseMm = safeMm.roundToInt()
                (baseMm + deltaSteps).toDouble().coerceAtLeast(minMm)
            }
            UnitSystem.CM -> {
                val halfCm = (mmToCm(safeMm) * 2.0).roundToInt() / 2.0
                val newCm = (halfCm + deltaSteps * 0.5).coerceAtLeast(mmToCm(minMm))
                toMmFromCm(newCm).coerceAtLeast(minMm)
            }
        }
    }

    /**
     * Filters raw text from a numeric dimension box without inserting "0" when empty.
     * Strips redundant leading zeros like "04" -> "4" while preserving "0", "0.5", and ".5".
     */
    fun sanitizeNumericInput(
        raw: String,
        allowDecimal: Boolean,
        allowNegative: Boolean = false
    ): String {
        val sb = StringBuilder(raw.length)
        var seenDot = false
        for (i in raw.indices) {
            val ch = raw[i]
            when {
                ch in '0'..'9' -> sb.append(ch)
                allowNegative && ch == '-' && sb.isEmpty() -> sb.append(ch)
                allowDecimal && ch == '.' && !seenDot -> {
                    sb.append(ch)
                    seenDot = true
                }
            }
        }
        val filtered = sb.toString()
        val hasMinus = filtered.startsWith("-")
        val body = if (hasMinus) filtered.substring(1) else filtered
        val normalizedBody = if (body.length >= 2 && body[0] == '0' && body[1] != '.') {
            val trimmed = body.trimStart('0')
            if (trimmed.isEmpty() || trimmed.startsWith('.')) "0$trimmed" else trimmed
        } else {
            body
        }
        return if (hasMinus) "-$normalizedBody" else normalizedBody
    }

    fun formatEditableDecimal(value: Double): String {
        val roundedTenth = (value * 10.0).roundToInt() / 10.0
        return if (abs(roundedTenth - roundedTenth.roundToInt()) < 0.05) {
            roundedTenth.roundToInt().toString()
        } else {
            String.format("%.1f", roundedTenth)
        }
    }
}

enum class DimensionSegment {
    FEET,
    INCHES,
    SUTAR,
    MM,
    CM
}
