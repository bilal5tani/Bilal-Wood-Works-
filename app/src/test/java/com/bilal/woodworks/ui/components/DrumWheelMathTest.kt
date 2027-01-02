package com.bilal.woodworks.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrumWheelMathTest {

    @Test
    fun centeredItemHasZeroOffsetFullScaleAndOpacity() {
        val offset = DrumWheelMath.signedItemOffset(
            itemOffsetPx = 100,
            itemSizePx = 100,
            viewportStartOffsetPx = 0,
            viewportEndOffsetPx = 300
        )
        assertEquals(0f, offset, 0.001f)
        assertEquals(0f, DrumWheelMath.rotationXDeg(offset), 0.001f)
        assertEquals(1f, DrumWheelMath.scaleFactor(offset), 0.001f)
        assertEquals(1f, DrumWheelMath.alphaFactor(offset), 0.001f)
    }

    @Test
    fun offCenterItemTiltsScalesAndFadesSymmetrically() {
        val above = DrumWheelMath.signedItemOffset(0, 100, 0, 300)
        val below = DrumWheelMath.signedItemOffset(200, 100, 0, 300)

        assertEquals(-1f, above, 0.001f)
        assertEquals(1f, below, 0.001f)
        assertTrue(DrumWheelMath.rotationXDeg(above) > 0f)
        assertTrue(DrumWheelMath.rotationXDeg(below) < 0f)
        assertEquals(DrumWheelMath.scaleFactor(above), DrumWheelMath.scaleFactor(below), 0.001f)
        assertEquals(DrumWheelMath.alphaFactor(above), DrumWheelMath.alphaFactor(below), 0.001f)
        assertTrue(DrumWheelMath.alphaFactor(above) < 1f)
    }

    @Test
    fun indexAndValueRoundTripWithClamping() {
        val idx = DrumWheelMath.indexForValue(value = 18.5, minValue = 0.0, step = 0.5, maxIndex = 300)
        assertEquals(37, idx)
        assertEquals(18.5, DrumWheelMath.valueForIndex(idx, minValue = 0.0, step = 0.5), 0.001)

        assertEquals(0, DrumWheelMath.indexForValue(-50.0, 0.0, 5.0, 100))
        assertEquals(100, DrumWheelMath.indexForValue(9999.0, 0.0, 5.0, 100))
    }
}
