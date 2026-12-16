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

    @Test
    fun rotatedItems_preserveRotationWhenScaledAcrossAllTypes() {
        var design = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )

        // 1. Rotate LENGTH_TIMBER 90° around Y (so it points along world Z), then scale along Z
        val (lenRes, lenId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.LENGTH_TIMBER,
            rules = defaultRules
        )
        design = (lenRes as ResizeOutcome.Success).updatedDesign
        val lId = requireNotNull(lenId)
        val initialLen = design.parts.first { it.id == lId }
        val origLenMm = initialLen.lengthMm
        val origWidMm = initialLen.widthMm
        val origThkMm = initialLen.thicknessMm

        design = (FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = lId,
            ryDeg = 90.0,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign

        val rotLenPart = design.parts.first { it.id == lId }
        val rotLenBox = FreeDesignEngine.resolveBoundingDimsMm(rotLenPart)
        assertEquals(origLenMm, rotLenBox.depthZ, 0.5)
        assertEquals(origThkMm, rotLenBox.widthX, 0.5)

        val targetZMm = origLenMm + 400.0
        val scaledLenOutcome = FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = lId,
            newBoxWidthX = rotLenBox.widthX,
            newBoxHeightY = rotLenBox.heightY,
            newBoxDepthZ = targetZMm,
            newCenterX = rotLenPart.positionMm.x,
            newCenterY = rotLenPart.positionMm.y,
            newCenterZ = rotLenPart.positionMm.z,
            rules = defaultRules
        ) as ResizeOutcome.Success
        design = scaledLenOutcome.updatedDesign
        val scaledLenPart = design.parts.first { it.id == lId }
        assertEquals(0.0, scaledLenPart.tiltRotationDeg.rx, 0.05)
        assertEquals(90.0, scaledLenPart.tiltRotationDeg.ry, 0.05)
        assertEquals(0.0, scaledLenPart.tiltRotationDeg.rz, 0.05)
        assertEquals(RotationDeg(0.0, 0.0, 0.0), scaledLenPart.rotationDeg)
        assertEquals(targetZMm, scaledLenPart.lengthMm, 0.5)
        assertEquals(origWidMm, scaledLenPart.widthMm, 0.5)
        assertEquals(origThkMm, scaledLenPart.thicknessMm, 0.5)
        assertEquals(targetZMm, FreeDesignEngine.resolveBoundingDimsMm(scaledLenPart).depthZ, 0.5)

        // 2. Oblique 45° tilt on LENGTH_TIMBER -> scaling keeps 45° tilt intact
        design = (FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = lId,
            rxDeg = 0.0,
            ryDeg = 45.0,
            rzDeg = 0.0,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val obliquePart = design.parts.first { it.id == lId }
        val obliqueBox = FreeDesignEngine.resolveBoundingDimsMm(obliquePart)
        design = (FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = lId,
            newBoxWidthX = obliqueBox.widthX * 1.25,
            newBoxHeightY = obliqueBox.heightY,
            newBoxDepthZ = obliqueBox.depthZ * 1.25,
            newCenterX = obliquePart.positionMm.x,
            newCenterY = obliquePart.positionMm.y,
            newCenterZ = obliquePart.positionMm.z,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val afterObliqueScale = design.parts.first { it.id == lId }
        assertEquals(45.0, afterObliqueScale.tiltRotationDeg.ry, 0.05)
        assertEquals(targetZMm * 1.25, afterObliqueScale.lengthMm, 0.5)

        // 3. UPRIGHT_SIDE PLYWOOD_SHEET tilted 90° around Z (lying horizontal along X), scaled along X
        val (sheetRes, sheetId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            lengthMm = 1200.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            orientation = BoardOrientation.UPRIGHT_SIDE,
            joinSide = CarpenterJoinSide.ON_FLOOR,
            rules = defaultRules
        )
        design = (sheetRes as ResizeOutcome.Success).updatedDesign
        val sId = requireNotNull(sheetId)
        design = (FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = sId,
            rzDeg = 90.0,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val tiltedSheet = design.parts.first { it.id == sId }
        val tiltedSheetBox = FreeDesignEngine.resolveBoundingDimsMm(tiltedSheet)
        assertEquals(1200.0, tiltedSheetBox.widthX, 0.5)
        assertEquals(19.0, tiltedSheetBox.heightY, 0.5)

        design = (FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = sId,
            newBoxWidthX = 1600.0,
            newBoxHeightY = tiltedSheetBox.heightY,
            newBoxDepthZ = tiltedSheetBox.depthZ,
            newCenterX = tiltedSheet.positionMm.x,
            newCenterY = tiltedSheet.positionMm.y,
            newCenterZ = tiltedSheet.positionMm.z,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val scaledSheet = design.parts.first { it.id == sId }
        assertEquals(90.0, scaledSheet.tiltRotationDeg.rz, 0.05)
        assertEquals(90.0, scaledSheet.rotationDeg.ry, 0.05)
        assertEquals(1600.0, scaledSheet.lengthMm, 0.5)
        assertEquals(500.0, scaledSheet.widthMm, 0.5)
        assertEquals(19.0, scaledSheet.thicknessMm, 0.5)

        // 4. POST_LEG tilted 90° around X (pointing along Z), scaled along Z & updated via updatePartGeometry
        val (postRes, postId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.POST_LEG,
            rules = defaultRules
        )
        design = (postRes as ResizeOutcome.Success).updatedDesign
        val pId = requireNotNull(postId)
        val origPost = design.parts.first { it.id == pId }
        design = (FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = pId,
            rxDeg = 90.0,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val tiltedPost = design.parts.first { it.id == pId }
        val postBox = FreeDesignEngine.resolveBoundingDimsMm(tiltedPost)
        design = (FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = pId,
            newBoxWidthX = postBox.widthX,
            newBoxHeightY = postBox.heightY,
            newBoxDepthZ = origPost.lengthMm + 250.0,
            newCenterX = tiltedPost.positionMm.x,
            newCenterY = tiltedPost.positionMm.y,
            newCenterZ = tiltedPost.positionMm.z,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val scaledPost = design.parts.first { it.id == pId }
        assertEquals(90.0, scaledPost.tiltRotationDeg.rx, 0.05)
        assertEquals(origPost.lengthMm + 250.0, scaledPost.lengthMm, 0.5)

        // 5. Thin 6mm back panel preserves thickness & tilt when scaled on length/height
        val (panelRes, panelId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.BACK_SHEET_6MM,
            rules = defaultRules
        )
        design = (panelRes as ResizeOutcome.Success).updatedDesign
        val dId = requireNotNull(panelId)
        design = (FreeDesignEngine.rotatePartTilt(
            design = design,
            partId = dId,
            ryDeg = 90.0,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val tiltedPanel = design.parts.first { it.id == dId }
        val panelBox = FreeDesignEngine.resolveBoundingDimsMm(tiltedPanel)
        design = (FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = dId,
            newBoxWidthX = panelBox.widthX,
            newBoxHeightY = panelBox.heightY + 200.0,
            newBoxDepthZ = panelBox.depthZ + 100.0,
            newCenterX = tiltedPanel.positionMm.x,
            newCenterY = tiltedPanel.positionMm.y,
            newCenterZ = tiltedPanel.positionMm.z,
            rules = defaultRules
        ) as ResizeOutcome.Success).updatedDesign
        val scaledPanel = design.parts.first { it.id == dId }
        assertEquals(90.0, scaledPanel.tiltRotationDeg.ry, 0.05)
        assertEquals(tiltedPanel.lengthMm + 200.0, scaledPanel.lengthMm, 0.5)
        assertEquals(tiltedPanel.widthMm + 100.0, scaledPanel.widthMm, 0.5)
        assertEquals(tiltedPanel.thicknessMm, scaledPanel.thicknessMm, 0.5)
    }
}
