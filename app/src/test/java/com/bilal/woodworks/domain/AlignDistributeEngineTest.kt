package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.AlignDistributeEngine
import com.bilal.woodworks.domain.calc.PartAlignAction
import com.bilal.woodworks.domain.calc.PartDistributeAxis
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.ResizeBlockedReason
import com.bilal.woodworks.domain.model.ResizeOutcome
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlignDistributeEngineTest {

    private fun part(
        id: String,
        x: Double,
        y: Double,
        z: Double,
        lenX: Double = 100.0,
        widthZ: Double = 50.0,
        thickY: Double = 20.0,
        locked: Boolean = false
    ): WoodPart = WoodPart(
        id = id,
        name = "Part $id",
        role = PartRole.SHELF,
        materialId = "sheet_plywood_19",
        materialCategory = MaterialCategory.SHEET,
        thicknessMm = thickY,
        lengthMm = lenX,
        widthMm = widthZ,
        rotationDeg = com.bilal.woodworks.domain.model.RotationDeg(rx = 90.0),
        positionMm = Vector3Mm(x, y, z),
        isLocked = locked
    )

    private fun customDesign(parts: List<WoodPart>): DesignModel {
        val base = com.bilal.woodworks.domain.templates.FreeDesignEngine.createDefaultCustomDesign(
            starterMode = com.bilal.woodworks.domain.model.CustomStarterMode.BOX_FRAME
        )
        val baseSpec = base.spec as ProductSpec.CustomSpec
        return base.copy(
            spec = baseSpec.copy(
                overallWidthMm = 1200.0,
                overallHeightMm = 1000.0,
                overallDepthMm = 600.0,
                customParts = parts
            ),
            parts = parts
        )
    }

    private fun partsOf(outcome: ResizeOutcome): Map<String, WoodPart> {
        assertTrue("Expected Success, got $outcome", outcome is ResizeOutcome.Success)
        return (outcome as ResizeOutcome.Success).updatedDesign.parts.associateBy { it.id }
    }

    @Test
    fun alignParts_leftCenterRight_alignsXEdgesCorrectly() {
        val d = customDesign(
            listOf(
                part("a", x = 100.0, y = 100.0, z = 100.0, lenX = 100.0), // [50..150]
                part("b", x = 500.0, y = 200.0, z = 100.0, lenX = 200.0)  // [400..600]
            )
        )
        val ids = setOf("a", "b")

        val left = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.LEFT))
        assertEquals(100.0, left.getValue("a").positionMm.x, 0.01) // minX = 50
        assertEquals(150.0, left.getValue("b").positionMm.x, 0.01) // minX = 50 -> center = 150

        val right = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.RIGHT))
        assertEquals(550.0, right.getValue("a").positionMm.x, 0.01) // maxX = 600 -> center = 550
        assertEquals(500.0, right.getValue("b").positionMm.x, 0.01) // maxX = 600

        val center = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.CENTER_X))
        assertEquals(325.0, center.getValue("a").positionMm.x, 0.01) // (50+600)/2
        assertEquals(325.0, center.getValue("b").positionMm.x, 0.01)
    }

    @Test
    fun alignParts_bottomTopBackFront_alignsYZAndClampsFloor() {
        val d = customDesign(
            listOf(
                part("a", x = 0.0, y = 10.0, z = 100.0, widthZ = 40.0, thickY = 20.0),  // Y:[0..20], Z:[80..120]
                part("b", x = 0.0, y = 300.0, z = 400.0, widthZ = 100.0, thickY = 60.0) // Y:[270..330], Z:[350..450]
            )
        )
        val ids = setOf("a", "b")

        val bottom = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.BOTTOM))
        assertEquals(10.0, bottom.getValue("a").positionMm.y, 0.01)
        assertEquals(30.0, bottom.getValue("b").positionMm.y, 0.01) // minY = 0

        val top = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.TOP))
        assertEquals(320.0, top.getValue("a").positionMm.y, 0.01) // maxY = 330
        assertEquals(300.0, top.getValue("b").positionMm.y, 0.01)

        val back = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.BACK))
        assertEquals(100.0, back.getValue("a").positionMm.z, 0.01) // minZ = 80
        assertEquals(130.0, back.getValue("b").positionMm.z, 0.01) // minZ = 80 -> center = 130

        val front = partsOf(AlignDistributeEngine.alignParts(d, ids, PartAlignAction.FRONT))
        assertEquals(430.0, front.getValue("a").positionMm.z, 0.01) // maxZ = 450
        assertEquals(400.0, front.getValue("b").positionMm.z, 0.01)
    }

    @Test
    fun alignParts_respectsLockedAnchorAndBlocksAllLocked() {
        val d = customDesign(
            listOf(
                part("anchor", x = 200.0, y = 100.0, z = 0.0, lenX = 100.0, locked = true), // [150..250]
                part("free", x = 600.0, y = 100.0, z = 0.0, lenX = 80.0, locked = false)    // [560..640]
            )
        )
        val aligned = partsOf(AlignDistributeEngine.alignParts(d, setOf("anchor", "free"), PartAlignAction.LEFT))
        assertEquals(200.0, aligned.getValue("anchor").positionMm.x, 0.01) // unchanged
        assertEquals(190.0, aligned.getValue("free").positionMm.x, 0.01)   // minX = 150 -> center = 190

        val allLocked = customDesign(
            listOf(
                part("a", 0.0, 100.0, 0.0, locked = true),
                part("b", 200.0, 100.0, 0.0, locked = true)
            )
        )
        val res = AlignDistributeEngine.alignParts(allLocked, setOf("a", "b"), PartAlignAction.LEFT)
        assertTrue(res is ResizeOutcome.Blocked && res.reason is ResizeBlockedReason.PartIsLocked)
    }

    @Test
    fun distributeParts_equalClearGap_spacesVaryingThicknessesEvenly() {
        // Span along X: [0..1000] = 1000 mm
        // Sizes: a=100, b=50, c=150, d=100 -> sum=400 -> remaining=600 -> 3 gaps of 200 mm each!
        val design = customDesign(
            listOf(
                part("a", x = 50.0, y = 100.0, z = 0.0, lenX = 100.0),   // [0..100]
                part("b", x = 180.0, y = 100.0, z = 0.0, lenX = 50.0),   // moved!
                part("c", x = 620.0, y = 100.0, z = 0.0, lenX = 150.0),  // moved!
                part("d", x = 950.0, y = 100.0, z = 0.0, lenX = 100.0)   // [900..1000]
            )
        )
        val res = partsOf(
            AlignDistributeEngine.distributeParts(design, setOf("a", "b", "c", "d"), PartDistributeAxis.X, equalCenters = false)
        )
        val aMax = res.getValue("a").positionMm.x + 50.0
        val bMin = res.getValue("b").positionMm.x - 25.0
        val bMax = res.getValue("b").positionMm.x + 25.0
        val cMin = res.getValue("c").positionMm.x - 75.0
        val cMax = res.getValue("c").positionMm.x + 75.0
        val dMin = res.getValue("d").positionMm.x - 50.0

        assertEquals(200.0, bMin - aMax, 0.01)
        assertEquals(200.0, cMin - bMax, 0.01)
        assertEquals(200.0, dMin - cMax, 0.01)
    }

    @Test
    fun distributeParts_equalCenters_spacesCentersEvenly() {
        val design = customDesign(
            listOf(
                part("a", x = 0.0, y = 100.0, z = 0.0, thickY = 20.0),
                part("b", x = 0.0, y = 140.0, z = 0.0, thickY = 60.0),
                part("c", x = 0.0, y = 700.0, z = 0.0, thickY = 20.0)
            )
        )
        val res = partsOf(
            AlignDistributeEngine.distributeParts(design, setOf("a", "b", "c"), PartDistributeAxis.Y, equalCenters = true)
        )
        assertEquals(100.0, res.getValue("a").positionMm.y, 0.01)
        assertEquals(400.0, res.getValue("b").positionMm.y, 0.01)
        assertEquals(700.0, res.getValue("c").positionMm.y, 0.01)
    }

    @Test
    fun distributeParts_blocksWhenLessThanThreePartsSelected() {
        val design = customDesign(
            listOf(
                part("a", x = 0.0, y = 100.0, z = 0.0),
                part("b", x = 300.0, y = 100.0, z = 0.0)
            )
        )
        val res = AlignDistributeEngine.distributeParts(design, setOf("a", "b"), PartDistributeAxis.X)
        assertTrue(res is ResizeOutcome.Blocked)
    }
}
