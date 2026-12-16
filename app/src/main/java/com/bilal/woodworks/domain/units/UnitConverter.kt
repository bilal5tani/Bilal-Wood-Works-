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
}
