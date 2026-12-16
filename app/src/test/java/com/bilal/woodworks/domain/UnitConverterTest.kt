package com.bilal.woodworks.domain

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
}
