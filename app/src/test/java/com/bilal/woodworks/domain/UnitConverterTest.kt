package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.units.DimensionSegment
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitConverterTest {

    @Test
    fun `worked example - 1 inch equals 8 sutar equals 25_4 mm`() {
        assertEquals(25.4, UnitConverter.toMm(inches = 1.0), 0.0001)
        assertEquals(25.4, UnitConverter.toMm(sutar = 8.0), 0.0001)
        assertEquals(3.175, UnitConverter.toMm(sutar = 1.0), 0.0001)
    }

    @Test
    fun `worked example - 6 ft 3 in 4 sutar converts accurately to mm and back`() {
        // 6 ft = 72 in; + 3 in = 75 in; + 4 sutar (0.5 in) = 75.5 in = 1917.7 mm
        val mm = UnitConverter.toMm(feet = 6.0, inches = 3.0, sutar = 4.0)
        assertEquals(1917.7, mm, 0.001)

        val components = UnitConverter.fromMmToFeetInchSutar(mm)
        assertEquals(6, components.feet)
        assertEquals(3, components.inches)
        assertEquals(4.0, components.sutar, 0.05)

        val formatted = UnitConverter.format(mm, UnitSystem.FEET_INCHES_SUTAR)
        assertEquals("6' 3\" 4s", formatted)
    }

    @Test
    fun `roundForCuttingList never exceeds maxFitMm`() {
        val exact = 599.8
        val maxFit = 599.5
        val cutDim = UnitConverter.roundForCuttingList(exact, maxFit)
        assertTrue(cutDim <= maxFit)
        assertEquals(599.5, cutDim, 0.001)
    }

    @Test
    fun `centimeters conversion and formatting works accurately`() {
        assertEquals(1200.0, UnitConverter.toMmFromCm(120.0), 0.001)
        assertEquals(12.5, UnitConverter.mmToCm(125.0), 0.001)
        assertEquals("120 cm", UnitConverter.format(1200.0, UnitSystem.CM))
        assertEquals("12.5 cm", UnitConverter.format(125.0, UnitSystem.CM))
    }

    @Test
    fun `stepDimensionMm carries and borrows cleanly across feet, inches, and sutar`() {
        // 0' 11" 2s + 1 in => 1' 0" 2s
        val elevenInTwoSut = UnitConverter.toMm(feet = 0.0, inches = 11.0, sutar = 2.0)
        val steppedUpIn = UnitConverter.stepDimensionMm(
            currentMm = elevenInTwoSut,
            unitSystem = UnitSystem.FEET_INCHES_SUTAR,
            segment = DimensionSegment.INCHES,
            deltaSteps = 1
        )
        val upFis = UnitConverter.fromMmToFeetInchSutar(steppedUpIn)
        assertEquals(1, upFis.feet)
        assertEquals(0, upFis.inches)
        assertEquals(2.0, upFis.sutar, 0.05)

        // 1' 0" 2s - 1 in => 0' 11" 2s
        val steppedDownIn = UnitConverter.stepDimensionMm(
            currentMm = steppedUpIn,
            unitSystem = UnitSystem.FEET_INCHES_SUTAR,
            segment = DimensionSegment.INCHES,
            deltaSteps = -1
        )
        val downFis = UnitConverter.fromMmToFeetInchSutar(steppedDownIn)
        assertEquals(0, downFis.feet)
        assertEquals(11, downFis.inches)
        assertEquals(2.0, downFis.sutar, 0.05)

        // 0' 11" 7.5s + 0.5 sutar => 1' 0" 0s
        val nearFoot = UnitConverter.toMm(feet = 0.0, inches = 11.0, sutar = 7.5)
        val crossedFoot = UnitConverter.stepDimensionMm(
            currentMm = nearFoot,
            unitSystem = UnitSystem.FEET_INCHES_SUTAR,
            segment = DimensionSegment.SUTAR,
            deltaSteps = 1
        )
        val footFis = UnitConverter.fromMmToFeetInchSutar(crossedFoot)
        assertEquals(1, footFis.feet)
        assertEquals(0, footFis.inches)
        assertEquals(0.0, footFis.sutar, 0.05)

        // 1' 0" 0s - 0.5 sutar => 0' 11" 7.5s
        val borrowedFoot = UnitConverter.stepDimensionMm(
            currentMm = crossedFoot,
            unitSystem = UnitSystem.FEET_INCHES_SUTAR,
            segment = DimensionSegment.SUTAR,
            deltaSteps = -1
        )
        val borrowedFis = UnitConverter.fromMmToFeetInchSutar(borrowedFoot)
        assertEquals(0, borrowedFis.feet)
        assertEquals(11, borrowedFis.inches)
        assertEquals(7.5, borrowedFis.sutar, 0.05)
    }

    @Test
    fun `stepDimensionMm clamps safely for MM and CM`() {
        val mmZeroFloor = UnitConverter.stepDimensionMm(
            currentMm = 1.0,
            unitSystem = UnitSystem.MM,
            segment = DimensionSegment.MM,
            deltaSteps = -5,
            minMm = 1.0
        )
        assertEquals(1.0, mmZeroFloor, 0.001)

        val cmStepUp = UnitConverter.stepDimensionMm(
            currentMm = 100.0, // 10.0 cm
            unitSystem = UnitSystem.CM,
            segment = DimensionSegment.CM,
            deltaSteps = 3, // +1.5 cm => 11.5 cm => 115.0 mm
            minMm = 1.0
        )
        assertEquals(115.0, cmStepUp, 0.01)
    }

    @Test
    fun `sanitizeNumericInput keeps blank text empty and strips redundant leading zeros`() {
        assertEquals("", UnitConverter.sanitizeNumericInput("", allowDecimal = false))
        assertEquals("4", UnitConverter.sanitizeNumericInput("04", allowDecimal = false))
        assertEquals("0", UnitConverter.sanitizeNumericInput("0", allowDecimal = false))
        assertEquals("0", UnitConverter.sanitizeNumericInput("00", allowDecimal = false))
        assertEquals("0.5", UnitConverter.sanitizeNumericInput("0.5", allowDecimal = true))
        assertEquals(".5", UnitConverter.sanitizeNumericInput(".5", allowDecimal = true))
        assertEquals("-12", UnitConverter.sanitizeNumericInput("-012", allowDecimal = false, allowNegative = true))
    }
}
