package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.*
import org.junit.Test

class ScratchStudioEngineTest {

    private val defaultRules = listOf(
        ShopRule("rule_sheet", MaterialCategory.SHEET, 19.0),
        ShopRule("rule_wood", MaterialCategory.SOLID_WOOD, 25.4)
    )

    private val defaultRates: Map<String, MaterialRateInfo> = listOf(
        MaterialRateInfo("sheet_plywood_19", "Commercial Ply 19mm", "پلائی", MaterialCategory.SHEET, "sheet", 6500.0, 19.0),
        MaterialRateInfo("sheet_mdf_6", "MDF 6mm", "ایم ڈی ایف", MaterialCategory.SHEET, "sheet", 2400.0, 6.0),
        MaterialRateInfo("wood_sheesham", "Sheesham", "شیشم", MaterialCategory.SOLID_WOOD, "cft", 4800.0, 25.4),
        MaterialRateInfo("pvc_gola_profile", "PVC Gola Profile", "پی وی سی گولا", MaterialCategory.EDGE_BANDING, "rft", 145.0, 22.0),
        MaterialRateInfo("pvc_trim_patti", "PVC Patti / Trim", "پی وی سی پٹی", MaterialCategory.EDGE_BANDING, "rft", 45.0, 6.0),
        MaterialRateInfo("edge_pvc_2mm", "PVC Edge 2mm", "ایج بینڈنگ", MaterialCategory.EDGE_BANDING, "rft", 28.0, 2.0)
    ).associateBy { it.id }

    @Test
    fun scratchStudioDesign_startsBlankWithStudioFlag() {
        val design = FreeDesignEngine.createDefaultCustomDesign(
            title = "Custom Studio Project",
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )

        val spec = design.spec as? ProductSpec.CustomSpec
        assertNotNull(spec)
        assertTrue(spec!!.isScratchStudio)
        assertTrue(design.parts.isEmpty())
    }

    @Test
    fun rotatePartTilt_andStepRotate_updatesBoundingBoxAndClampsFloor() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (addRes, partId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.LENGTH_TIMBER,
            rules = defaultRules
        )
        assertTrue(addRes is ResizeOutcome.Success)
        design = (addRes as ResizeOutcome.Success).updatedDesign
        val id = requireNotNull(partId)

        val initialPart = design.parts.first { it.id == id }
        val baseBox = FreeDesignEngine.resolveBaseBoxDimsMm(initialPart)

        // Move close to floor first, then tilt 45 deg around Z
        val lowered = FreeDesignEngine.updatePartGeometry(
            design = design,
            partId = id,
            yMm = 50.0,
            rules = defaultRules
        ) as ResizeOutcome.Success
        design = lowered.updatedDesign

        val tilted = FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = id,
            rzDeg = 45.0,
            rules = defaultRules
        ) as ResizeOutcome.Success
        design = tilted.updatedDesign

        val tiltedPart = design.parts.first { it.id == id }
        val tiltedBox = FreeDesignEngine.resolveBoundingDimsMm(tiltedPart)
        assertEquals(45.0, tiltedPart.tiltRotationDeg.rz, 0.1)
        assertTrue(tiltedBox.heightY > baseBox.heightY)
        assertTrue(tiltedPart.positionMm.y >= tiltedBox.heightY / 2.0 - 0.01)

        val shouldered = com.bilal.woodworks.domain.calc.FrameJoineryEngine.computeShoulderedBodySpan(tiltedPart, emptyList())
        assertEquals(baseBox.widthX, shouldered.bodySizeMm.x, 0.01)
        assertEquals(baseBox.heightY, shouldered.bodySizeMm.y, 0.01)
        assertEquals(baseBox.depthZ, shouldered.bodySizeMm.z, 0.01)

        // Step rotate +10 deg on Z -> 55 deg, and +90 deg on Y -> 90 deg
        val steppedZ = FreeDesignEngine.stepRotatePart(
            design = design,
            partId = id,
            axis = StudioArrayAxis.Z,
            deltaDeg = 10.0,
            rules = defaultRules
        ) as ResizeOutcome.Success
        val steppedY = FreeDesignEngine.stepRotatePart(
            design = steppedZ.updatedDesign,
            partId = id,
            axis = StudioArrayAxis.Y,
            deltaDeg = 90.0,
            rules = defaultRules
        ) as ResizeOutcome.Success

        val finalPart = steppedY.updatedDesign.parts.first { it.id == id }
        assertEquals(55.0, finalPart.tiltRotationDeg.rz, 0.1)
        assertEquals(90.0, finalPart.tiltRotationDeg.ry, 0.1)
    }

    @Test
    fun arrayPart_clampsCountAndAppliesAxisStrideWithUniqueIds() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (addRes, partId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            rules = defaultRules
        )
        design = (addRes as ResizeOutcome.Success).updatedDesign
        val id = requireNotNull(partId)
        val src = design.parts.first { it.id == id }
        val box = FreeDesignEngine.resolveBoundingDimsMm(src)

        val gapMm = 50.0
        val (arrRes, lastId) = FreeDesignEngine.arrayPart(
            design = design,
            partId = id,
            count = 4,
            axis = StudioArrayAxis.X,
            gapMm = gapMm,
            rules = defaultRules
        )
        assertTrue(arrRes is ResizeOutcome.Success)
        assertNotNull(lastId)
        val arrayedDesign = (arrRes as ResizeOutcome.Success).updatedDesign
        assertEquals(4, arrayedDesign.parts.size)
        assertEquals(4, arrayedDesign.parts.map { it.id }.distinct().size)

        val expectedStride = box.widthX + gapMm
        val orderedX = arrayedDesign.parts.map { it.positionMm.x }
        assertEquals(src.positionMm.x, orderedX[0], 0.1)
        assertEquals(src.positionMm.x + expectedStride, orderedX[1], 0.1)
        assertEquals(src.positionMm.x + expectedStride * 2.0, orderedX[2], 0.1)
        assertEquals(src.positionMm.x + expectedStride * 3.0, orderedX[3], 0.1)

        // Clamp count upper bound to 20
        val (clampedRes, _) = FreeDesignEngine.arrayPart(
            design = design,
            partId = id,
            count = 50,
            axis = StudioArrayAxis.Y,
            gapMm = 20.0,
            rules = defaultRules
        )
        val clampedDesign = (clampedRes as ResizeOutcome.Success).updatedDesign
        assertEquals(20, clampedDesign.parts.size)
    }

    @Test
    fun pvcGolaPrimitive_syncsWithCuttingOptimizerAndCostCalculator() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (addRes, partId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.PVC_GOLA,
            rules = defaultRules
        )
        assertTrue(addRes is ResizeOutcome.Success)
        design = (addRes as ResizeOutcome.Success).updatedDesign
        val gola = design.parts.first { it.id == requireNotNull(partId) }
        assertEquals("pvc_gola_profile", gola.materialId)
        assertEquals(MaterialCategory.EDGE_BANDING, gola.materialCategory)

        // Set exact 4 ft (1219.2 mm) length and qty 2 -> 8 RFT * 145 PKR = 1160 PKR
        val resized = FreeDesignEngine.updatePartGeometry(
            design = design,
            partId = gola.id,
            lengthMm = 1219.2,
            quantity = 2,
            rules = defaultRules
        ) as ResizeOutcome.Success
        design = resized.updatedDesign

        val cutting = CuttingOptimizer.optimize(design.parts, defaultRates, defaultRules.first())
        assertTrue(
            "Expected PVC Gola in lengthGroups",
            cutting.lengthGroups.any { it.materialId == "pvc_gola_profile" }
        )

        val breakdown = CostCalculator.calculate(design, defaultRates, cutting)
        assertEquals(1, breakdown.trimLines.size)
        val trimLine = breakdown.trimLines.first()
        assertEquals("pvc_gola_profile", trimLine.materialId)
        assertEquals(8.0, trimLine.netRft, 0.05)
        val expectedBillable = trimLine.netRft * (1.0 + trimLine.wastagePercent / 100.0)
        assertEquals(expectedBillable, trimLine.billableRft, 0.05)
        assertEquals(expectedBillable * 145.0, trimLine.cost, 1.0)
        assertTrue(breakdown.finalTotal >= trimLine.cost)
    }

    @Test
    fun cutAndPlace_andJoinToAnchor_attachesFlushFacesAndFitsInside() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )

        // 1. Cut a base plywood board on floor (1200 x 500 x 19 mm, flat)
        val (baseRes, baseId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            lengthMm = 1200.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            orientation = BoardOrientation.FLAT_HORIZONTAL,
            joinSide = CarpenterJoinSide.ON_FLOOR,
            rules = defaultRules
        )
        assertTrue(baseRes is ResizeOutcome.Success)
        design = (baseRes as ResizeOutcome.Success).updatedDesign
        val anchorId = requireNotNull(baseId)
        val basePart = design.parts.first { it.id == anchorId }
        val baseBox = FreeDesignEngine.resolveBoundingDimsMm(basePart)
        assertEquals(baseBox.heightY / 2.0, basePart.positionMm.y, 0.01)

        // 2. Cut a standing upright side board on TOP of base
        val (topRes, sideId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            lengthMm = 800.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            orientation = BoardOrientation.UPRIGHT_SIDE,
            joinSide = CarpenterJoinSide.ON_TOP,
            anchorPartId = anchorId,
            rules = defaultRules
        )
        assertTrue(topRes is ResizeOutcome.Success)
        design = (topRes as ResizeOutcome.Success).updatedDesign
        val sidePart = design.parts.first { it.id == requireNotNull(sideId) }
        val sideBox = FreeDesignEngine.resolveBoundingDimsMm(sidePart)
        val baseTopY = basePart.positionMm.y + baseBox.heightY / 2.0
        assertEquals(baseTopY + sideBox.heightY / 2.0, sidePart.positionMm.y, 0.1)

        // 3. Move that side board flush to RIGHT_SIDE of base
        val rightJoin = FreeDesignEngine.joinPartToAnchor(
            design = design,
            partId = sidePart.id,
            anchorPartId = anchorId,
            joinSide = CarpenterJoinSide.RIGHT_SIDE,
            rules = defaultRules
        ) as ResizeOutcome.Success
        design = rightJoin.updatedDesign
        val joinedSide = design.parts.first { it.id == sidePart.id }
        val baseMaxX = basePart.positionMm.x + baseBox.widthX / 2.0
        assertEquals(baseMaxX + sideBox.widthX / 2.0, joinedSide.positionMm.x, 0.1)

        // 4. Cut PVC Gola flush on FRONT_FACE of base
        val (golaRes, golaId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PVC_GOLA,
            lengthMm = 1200.0,
            widthMm = 28.0,
            thicknessMm = 22.0,
            orientation = BoardOrientation.RAIL_X,
            joinSide = CarpenterJoinSide.FRONT_FACE,
            anchorPartId = anchorId,
            rules = defaultRules
        )
        assertTrue(golaRes is ResizeOutcome.Success)
        design = (golaRes as ResizeOutcome.Success).updatedDesign
        val gola = design.parts.first { it.id == requireNotNull(golaId) }
        val golaBox = FreeDesignEngine.resolveBoundingDimsMm(gola)
        assertEquals(basePart.positionMm.z + baseBox.depthZ / 2.0 + golaBox.depthZ / 2.0, gola.positionMm.z, 0.1)
    }

    @Test
    fun addEvenShelvesInside_createsEvenlySpacedShelvesAndSyncsCutListAndCost() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        // Build quick left + right upright sides at x = -450 and x = +450
        val (lRes, lId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            lengthMm = 1600.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            orientation = BoardOrientation.UPRIGHT_SIDE,
            joinSide = CarpenterJoinSide.ON_FLOOR,
            rules = defaultRules
        )
        design = (lRes as ResizeOutcome.Success).updatedDesign
        design = (FreeDesignEngine.updatePartGeometry(design, lId!!, xMm = -450.0, rules = defaultRules) as ResizeOutcome.Success).updatedDesign

        val (rRes, rId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            lengthMm = 1600.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            orientation = BoardOrientation.UPRIGHT_SIDE,
            joinSide = CarpenterJoinSide.ON_FLOOR,
            rules = defaultRules
        )
        design = (rRes as ResizeOutcome.Success).updatedDesign
        design = (FreeDesignEngine.updatePartGeometry(design, rId!!, xMm = 450.0, rules = defaultRules) as ResizeOutcome.Success).updatedDesign

        // Add 3 even shelves inside
        val (shelvesRes, lastShelfId) = FreeDesignEngine.addEvenShelvesInside(
            design = design,
            count = 3,
            rules = defaultRules
        )
        assertTrue(shelvesRes is ResizeOutcome.Success)
        assertNotNull(lastShelfId)
        val updated = (shelvesRes as ResizeOutcome.Success).updatedDesign
        val shelves = updated.parts.filter { it.role == PartRole.SHELF }.sortedBy { it.positionMm.y }
        assertEquals(3, shelves.size)
        // Equal vertical intervals
        val gap01 = shelves[1].positionMm.y - shelves[0].positionMm.y
        val gap12 = shelves[2].positionMm.y - shelves[1].positionMm.y
        assertEquals(gap01, gap12, 0.5)

        val cutting = CuttingOptimizer.optimize(updated.parts, defaultRates, defaultRules.first())
        val breakdown = CostCalculator.calculate(updated, defaultRates, cutting)
        assertTrue(cutting.groups.isNotEmpty())
        assertTrue(breakdown.sheetLines.isNotEmpty())
        assertTrue(breakdown.finalTotal > 0.0)
    }
}
