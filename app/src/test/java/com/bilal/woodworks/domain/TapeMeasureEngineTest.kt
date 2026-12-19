package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.TapeAnchor
import com.bilal.woodworks.domain.calc.TapeMeasureEngine
import com.bilal.woodworks.domain.calc.TapePointMode
import com.bilal.woodworks.domain.calc.Vec3Mm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class TapeMeasureEngineTest {

    private fun box(id: String, name: String, minX: Double, maxX: Double, minY: Double, maxY: Double, minZ: Double, maxZ: Double) =
        PartBoundsMm(id, name, minX, maxX, minY, maxY, minZ, maxZ)

    @Test
    fun measure_separatedPartsHorizontalGap_computesExactClearanceAndCenter() {
        val leftStile = box("a", "Left Stile", 0.0, 50.0, 0.0, 1000.0, 0.0, 20.0)
        val rightStile = box("b", "Right Stile", 450.0, 500.0, 0.0, 1000.0, 0.0, 20.0)
        val a = TapeAnchor.fromWorldHit("a", "Left Stile", leftStile, Vec3Mm(50.0, 200.0, 20.0))
        val b = TapeAnchor.fromWorldHit("b", "Right Stile", rightStile, Vec3Mm(450.0, 500.0, 20.0))

        val m = TapeMeasureEngine.measure(a, b, mode = TapePointMode.FACE_CLEARANCE)

        assertFalse(m.isOverlapping)
        assertFalse(m.isTouching)
        assertEquals(400.0, m.clearanceDistanceMm, 0.001)
        assertEquals(400.0, m.gapXMm, 0.001)
        assertEquals(450.0, m.centerToCenterMm, 0.001)
        assertEquals(500.0, m.pointToPointMm, 0.001) // 3-4-5 triangle: dx=400, dy=300
    }

    @Test
    fun measure_3dDiagonalGap_computesEuclideanClearance() {
        val p1 = box("a", "Part A", 0.0, 100.0, 0.0, 100.0, 0.0, 100.0)
        val p2 = box("b", "Part B", 130.0, 230.0, 140.0, 240.0, 100.0, 200.0)
        val a = TapeAnchor.fromWorldHit("a", "Part A", p1, Vec3Mm(100.0, 100.0, 50.0))
        val b = TapeAnchor.fromWorldHit("b", "Part B", p2, Vec3Mm(130.0, 140.0, 150.0))

        val m = TapeMeasureEngine.measure(a, b)

        assertFalse(m.isOverlapping)
        assertFalse(m.isTouching)
        // gapX = 30, gapY = 40, gapZ = 0 -> sqrt(900 + 1600) = 50
        assertEquals(50.0, m.clearanceDistanceMm, 0.001)
        assertEquals(30.0, m.gapXMm, 0.001)
        assertEquals(40.0, m.gapYMm, 0.001)
        val expectedCenter = sqrt(130.0 * 130.0 + 140.0 * 140.0 + 100.0 * 100.0)
        assertEquals(expectedCenter, m.centerToCenterMm, 0.001)
    }

    @Test
    fun measure_touchingParts_reportsFlushZero() {
        val left = box("a", "Side", 0.0, 19.0, 0.0, 800.0, 0.0, 500.0)
        val shelf = box("b", "Shelf", 19.0, 600.0, 300.0, 319.0, 0.0, 500.0)
        val a = TapeAnchor.fromWorldHit("a", "Side", left, Vec3Mm(19.0, 310.0, 250.0))
        val b = TapeAnchor.fromWorldHit("b", "Shelf", shelf, Vec3Mm(19.0, 310.0, 250.0))

        val m = TapeMeasureEngine.measure(a, b)

        assertFalse(m.isOverlapping)
        assertTrue(m.isTouching)
        assertEquals(0.0, m.clearanceDistanceMm, 0.001)
        assertEquals(0.0, m.activeDistanceMm(), 0.001)
    }

    @Test
    fun measure_overlappingParts_reportsCollisionAndMinPenetration() {
        val aBox = box("a", "Panel A", 0.0, 120.0, 0.0, 500.0, 0.0, 500.0)
        val bBox = box("b", "Panel B", 100.0, 220.0, 0.0, 500.0, 0.0, 500.0)
        val a = TapeAnchor.fromWorldHit("a", "Panel A", aBox, Vec3Mm(100.0, 250.0, 250.0))
        val b = TapeAnchor.fromWorldHit("b", "Panel B", bBox, Vec3Mm(120.0, 250.0, 250.0))

        val m = TapeMeasureEngine.measure(a, b)

        assertTrue(m.isOverlapping)
        assertFalse(m.isTouching)
        assertEquals(20.0, m.overlapXMm, 0.001)
        assertEquals(20.0, m.minOverlapDepthMm, 0.001)
        assertEquals(20.0, m.activeDistanceMm(), 0.001)
        assertEquals(-20.0, m.gapXMm, 0.001)
    }

    @Test
    fun refreshMeasurement_updatesDistanceWhenPartMovesAndReturnsNullIfDeleted() {
        val left = box("a", "Left", 0.0, 50.0, 0.0, 100.0, 0.0, 50.0)
        val rightInitial = box("b", "Right", 250.0, 300.0, 0.0, 100.0, 0.0, 50.0)
        val a = TapeAnchor.fromWorldHit("a", "Left", left, Vec3Mm(50.0, 50.0, 25.0))
        val b = TapeAnchor.fromWorldHit("b", "Right", rightInitial, Vec3Mm(250.0, 50.0, 25.0))
        val initial = TapeMeasureEngine.measure(a, b, mode = TapePointMode.EXACT_POINTS)
        assertEquals(200.0, initial.pointToPointMm, 0.001)

        val rightMoved = box("b", "Right Shelf", 350.0, 400.0, 0.0, 100.0, 0.0, 50.0)
        val refreshed = TapeMeasureEngine.refreshMeasurement(
            existing = initial,
            boundsByPartId = mapOf("a" to left, "b" to rightMoved),
            namesByPartId = mapOf("b" to "Right Shelf")
        )
        assertNotNull(refreshed)
        assertEquals(300.0, refreshed!!.clearanceDistanceMm, 0.001)
        assertEquals(300.0, refreshed.pointToPointMm, 0.001)
        assertEquals("Right Shelf", refreshed.anchorB.partName)

        val deleted = TapeMeasureEngine.refreshMeasurement(
            existing = initial,
            boundsByPartId = mapOf("a" to left)
        )
        assertNull(deleted)
    }

    @Test
    fun formatSummaryText_producesReadableClipboardLine() {
        val aBox = box("a", "Top", 0.0, 600.0, 500.0, 520.0, 0.0, 300.0)
        val bBox = box("b", "Shelf", 0.0, 600.0, 200.0, 220.0, 0.0, 300.0)
        val m = TapeMeasureEngine.measure(
            TapeAnchor.fromWorldHit("a", "Top", aBox, Vec3Mm(300.0, 500.0, 150.0)),
            TapeAnchor.fromWorldHit("b", "Shelf", bBox, Vec3Mm(300.0, 220.0, 150.0))
        )
        val summary = TapeMeasureEngine.formatSummaryText(m) { "${it.toInt()} mm" }
        assertTrue(summary.contains("Top → Shelf"))
        assertTrue(summary.contains("Gap: 280 mm"))
        assertTrue(summary.contains("ΔY 280 mm"))
    }
}
