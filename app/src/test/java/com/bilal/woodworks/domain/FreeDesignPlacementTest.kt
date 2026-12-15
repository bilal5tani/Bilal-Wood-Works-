package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class FreeDesignPlacementTest {

    private val defaultRules = listOf(
        ShopRule("rule_sheet", MaterialCategory.SHEET, 19.0),
        ShopRule("rule_wood", MaterialCategory.SOLID_WOOD, 25.4)
    )

    @Test
    fun addPrimitivePart_createsAll3dsMaxMaterialsWithExpectedSpecs() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)

        val expectedMaterials = mapOf(
            FreePrimitiveType.LENGTH_TIMBER to ("wood_sheesham" to MaterialCategory.SOLID_WOOD),
            FreePrimitiveType.POST_LEG to ("wood_diyar" to MaterialCategory.SOLID_WOOD),
            FreePrimitiveType.PLYWOOD_SHEET to ("sheet_plywood_19" to MaterialCategory.SHEET),
            FreePrimitiveType.MDF_SHEET to ("sheet_mdf_16" to MaterialCategory.SHEET),
            FreePrimitiveType.LAMINATE_UV_SHEET to ("sheet_laminate_19" to MaterialCategory.SHEET),
            FreePrimitiveType.PVC_SHEET to ("sheet_pvc_16" to MaterialCategory.SHEET),
            FreePrimitiveType.PVC_GOLA to ("pvc_gola_profile" to MaterialCategory.EDGE_BANDING),
            FreePrimitiveType.PVC_TRIM_STRIP to ("pvc_trim_patti" to MaterialCategory.EDGE_BANDING),
            FreePrimitiveType.BACK_SHEET_6MM to ("sheet_mdf_6" to MaterialCategory.SHEET),
            FreePrimitiveType.GLASS_PANEL to ("glass_clear_6" to MaterialCategory.GLASS),
            FreePrimitiveType.MIRROR_PANEL to ("mirror_5" to MaterialCategory.MIRROR),
            FreePrimitiveType.JALI_PANEL to ("jali_ms_grill" to MaterialCategory.JALI),
            FreePrimitiveType.HARDWARE_ROD to ("hw_hanger_rod" to MaterialCategory.HARDWARE)
        )

        FreePrimitiveType.entries.forEach { primitive ->
            val (outcome, addedId) = FreeDesignEngine.addPrimitivePart(
                design = design,
                primitive = primitive,
                rules = defaultRules,
                autoAdjustToProduct = true
            )
            assertTrue("Expected Success for $primitive", outcome is ResizeOutcome.Success)
            assertNotNull("Expected non-null id for $primitive", addedId)
            design = (outcome as ResizeOutcome.Success).updatedDesign
            val part = design.parts.firstOrNull { it.id == addedId }
            assertNotNull("Part missing for $primitive", part)
            val (expMatId, expCat) = expectedMaterials.getValue(primitive)
            assertEquals("Material mismatch for $primitive", expMatId, part!!.materialId)
            assertEquals("Category mismatch for $primitive", expCat, part.materialCategory)
            assertTrue(part.lengthMm > 0.0 && part.widthMm > 0.0 && part.thicknessMm > 0.0)
        }
    }

    @Test
    fun addPartFromPreset_autoAdjustVsManualPlacement_positionsCorrectly() {
        val almari = FreeDesignEngine.convertToFreeDesign(
            DesignTemplateGenerator.createDefaultAlmari(),
            defaultRules
        )
        val almariSpec = almari.spec as ProductSpec.CustomSpec
        val maxStructFrontZ = almari.parts.filter {
            it.role == PartRole.SIDE || it.role == PartRole.TOP || it.role == PartRole.BOTTOM
        }.maxOf { it.positionMm.z + FreeDesignEngine.resolveBoundingDimsMm(it).depthZ / 2.0 }

        // Auto-adjust places shelf cleanly inside bay (Z inside carcass)
        val (autoRes, autoId) = FreeDesignEngine.addPartFromPreset(
            design = almari,
            preset = FreePartPreset.SHELF_BOARD,
            rules = defaultRules,
            autoAdjustToProduct = true
        )
        assertTrue(autoRes is ResizeOutcome.Success)
        val autoShelf = (autoRes as ResizeOutcome.Success).updatedDesign.parts.first { it.id == autoId }
        assertTrue(
            "Auto-adjusted shelf Z (${autoShelf.positionMm.z}) should sit inside carcass (<= $maxStructFrontZ)",
            autoShelf.positionMm.z <= maxStructFrontZ
        )

        // Manual placement puts shelf out in front for user positioning
        val (manualRes, manualId) = FreeDesignEngine.addPartFromPreset(
            design = almari,
            preset = FreePartPreset.SHELF_BOARD,
            rules = defaultRules,
            autoAdjustToProduct = false
        )
        assertTrue(manualRes is ResizeOutcome.Success)
        val manualShelf = (manualRes as ResizeOutcome.Success).updatedDesign.parts.first { it.id == manualId }
        assertTrue(
            "Manual shelf Z (${manualShelf.positionMm.z}) should be placed in front of carcass ($maxStructFrontZ)",
            manualShelf.positionMm.z > maxStructFrontZ
        )
        assertTrue(manualShelf.lengthMm < almariSpec.overallWidthMm)
    }

    @Test
    fun autoAdjustPartToProduct_fitsLooseShelfCleanlyInsideBoxBay() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)
        val (manualRes, shelfId) = FreeDesignEngine.addPartFromPreset(
            design = design,
            preset = FreePartPreset.SHELF_BOARD,
            rules = defaultRules,
            autoAdjustToProduct = false
        )
        design = (manualRes as ResizeOutcome.Success).updatedDesign
        requireNotNull(shelfId)

        val looseShelf = design.parts.first { it.id == shelfId }
        assertTrue(looseShelf.positionMm.z > 200.0)

        val adjustedRes = FreeDesignEngine.autoAdjustPartToProduct(design, shelfId, defaultRules)
        assertTrue(adjustedRes is ResizeOutcome.Success)
        val updatedDesign = (adjustedRes as ResizeOutcome.Success).updatedDesign
        val fittedShelf = updatedDesign.parts.first { it.id == shelfId }

        val leftSide = updatedDesign.parts.first { it.id == "free_left_side" }
        val rightSide = updatedDesign.parts.first { it.id == "free_right_side" }
        val innerLeft = leftSide.positionMm.x + FreeDesignEngine.resolveBoundingDimsMm(leftSide).widthX / 2.0
        val innerRight = rightSide.positionMm.x - FreeDesignEngine.resolveBoundingDimsMm(rightSide).widthX / 2.0
        val expectedInnerWidth = innerRight - innerLeft

        assertEquals(expectedInnerWidth, fittedShelf.lengthMm, 1.0)
        assertEquals(0.0, fittedShelf.positionMm.x, 1.0)
        assertTrue("Fitted shelf Z should be inside carcass", fittedShelf.positionMm.z < 50.0)
    }

    @Test
    fun movePartTo_clampsFloorAndAppliesMagneticSnapToNeighborBoard() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)
        val (res, primId) = FreeDesignEngine.addPrimitivePart(
            design = design,
            primitive = FreePrimitiveType.PLYWOOD_SHEET,
            rules = defaultRules,
            autoAdjustToProduct = false
        )
        design = (res as ResizeOutcome.Success).updatedDesign
        requireNotNull(primId)

        val part = design.parts.first { it.id == primId }
        val box = FreeDesignEngine.resolveBoundingDimsMm(part)

        // Attempt to move below floor -> should clamp Y to box.heightY / 2.0
        val floorClampRes = FreeDesignEngine.movePartTo(
            design = design,
            partId = primId,
            xMm = 0.0,
            yMm = -100.0,
            zMm = part.positionMm.z,
            rules = defaultRules
        )
        assertTrue(floorClampRes is ResizeOutcome.Success)
        val clampedPart = (floorClampRes as ResizeOutcome.Success).updatedDesign.parts.first { it.id == primId }
        assertEquals(box.heightY / 2.0, clampedPart.positionMm.y, 0.01)

        // Move X within 15mm of inner right face of left side board -> should snap flush against inner face
        val leftSide = design.parts.first { it.id == "free_left_side" }
        val leftInnerFaceX = leftSide.positionMm.x + FreeDesignEngine.resolveBoundingDimsMm(leftSide).widthX / 2.0
        val nearTargetX = leftInnerFaceX + box.widthX / 2.0 + 8.0 // 8mm away (< 15mm magnetic threshold)

        val snapRes = FreeDesignEngine.movePartTo(
            design = (floorClampRes as ResizeOutcome.Success).updatedDesign,
            partId = primId,
            xMm = nearTargetX,
            yMm = 400.0,
            zMm = clampedPart.positionMm.z,
            rules = defaultRules
        )
        assertTrue(snapRes is ResizeOutcome.Success)
        val snappedPart = (snapRes as ResizeOutcome.Success).updatedDesign.parts.first { it.id == primId }
        val snappedLeftFaceX = snappedPart.positionMm.x - box.widthX / 2.0
        assertTrue(
            "Expected left face ($snappedLeftFaceX) to magnetically snap to left side inner face ($leftInnerFaceX)",
            abs(snappedLeftFaceX - leftInnerFaceX) < 0.1
        )
    }
}
