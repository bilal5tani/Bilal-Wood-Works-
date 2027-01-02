package com.bilal.woodworks.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolPickerWheelMathTest {

    @Test
    fun centeredToolIsFullyVisibleAndFlat() {
        assertEquals(1f, ToolPickerWheelMath.alphaForDistance(0f), 0.0001f)
        assertEquals(1f, ToolPickerWheelMath.alphaForDistance(0.28f), 0.0001f)
        assertEquals(1f, ToolPickerWheelMath.scaleForDistance(0f), 0.0001f)
        assertEquals(0f, ToolPickerWheelMath.rotationXForOffset(0f), 0.0001f)
    }

    @Test
    fun offCenterToolsAreClearlyFadedAndScaledDown() {
        val alpha1 = ToolPickerWheelMath.alphaForDistance(1f)
        val alpha2 = ToolPickerWheelMath.alphaForDistance(2f)
        val alpha3 = ToolPickerWheelMath.alphaForDistance(3f)
        assertTrue("1st neighbor should be faded (<= 0.58f), got $alpha1", alpha1 <= 0.58f)
        assertTrue("2nd neighbor should be dimmer than 1st neighbor", alpha2 < alpha1)
        assertTrue("3rd neighbor should be dimmer than 2nd neighbor", alpha3 < alpha2)
        assertTrue("3rd neighbor should remain clearly visible (>= 0.24f), got $alpha3", alpha3 >= 0.24f)
        assertTrue("Minimum alpha floor preserved", ToolPickerWheelMath.alphaForDistance(10f) >= 0.24f)

        val scale1 = ToolPickerWheelMath.scaleForDistance(1f)
        val scale2 = ToolPickerWheelMath.scaleForDistance(2f)
        val scale3 = ToolPickerWheelMath.scaleForDistance(3f)
        assertTrue("1st neighbor should be smaller than centered tool", scale1 < 1f)
        assertTrue("2nd neighbor should be smaller than 1st neighbor", scale2 < scale1)
        assertTrue("3rd neighbor should be smaller than 2nd neighbor", scale3 < scale2)
        assertEquals(0.70f, ToolPickerWheelMath.scaleForDistance(10f), 0.0001f)
    }

    @Test
    fun rotationTiltsSymmetricallyAroundCenter() {
        val above = ToolPickerWheelMath.rotationXForOffset(-1f)
        val below = ToolPickerWheelMath.rotationXForOffset(1f)
        assertEquals(-below, above, 0.0001f)
        assertTrue("Above center should tilt forward (+X)", above > 0f)
        assertEquals(44f, ToolPickerWheelMath.rotationXForOffset(-10f), 0.0001f)
        assertEquals(-44f, ToolPickerWheelMath.rotationXForOffset(10f), 0.0001f)
    }
}
