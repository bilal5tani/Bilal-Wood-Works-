package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.BayLayoutTree
import com.bilal.woodworks.domain.model.BaySplitAxis
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ResizeOutcome
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BayLayoutRebuildTest {

    @Test
    fun rebuildDesign_preservesBayLayoutPartsAndMaterialOverrides() {
        val base = DesignTemplateGenerator.createDefaultAlmari()
        val almariSpec = base.spec as ProductSpec.AlmariSpec
        val firstCompId = almariSpec.compartments.first().id

        val initialTree = BayLayoutTree.buildDefaultTreeForDesign(base)
        val splitTree = BayLayoutTree.splitLeaf(initialTree, firstCompId, BaySplitAxis.HORIZONTAL)
        val bayParts = BayLayoutTree.applyTreeToDesignParts(base, splitTree)
        val editedShelf = bayParts.first { it.id == "bay_part_$firstCompId" }

        val editedDesign = base.copy(
            bayLayoutRoot = splitTree,
            parts = bayParts,
            partMaterialOverrides = mapOf(editedShelf.id to "wood_sheesham")
        )

        val rebuilt = DesignTemplateGenerator.rebuildDesign(editedDesign)
        val rebuiltShelf = rebuilt.parts.firstOrNull { it.id == editedShelf.id }

        assertNotNull("Expected bay_part_* board to survive rebuildDesign", rebuiltShelf)
        assertEquals(BayLayoutTree.BAY_TREE_GROUP_ID, rebuiltShelf!!.groupId)
        assertEquals("wood_sheesham", rebuiltShelf.materialId)
        assertEquals(
            bayParts.count { it.groupId == BayLayoutTree.BAY_TREE_GROUP_ID },
            rebuilt.parts.count { it.groupId == BayLayoutTree.BAY_TREE_GROUP_ID }
        )
    }

    @Test
    fun convertToFreeDesign_preservesBayLayoutPartsAndEnablesPartEdits() {
        val base = DesignTemplateGenerator.createDefaultAlmari()
        val almariSpec = base.spec as ProductSpec.AlmariSpec
        val firstCompId = almariSpec.compartments.first().id

        val initialTree = BayLayoutTree.buildDefaultTreeForDesign(base)
        val splitTree = BayLayoutTree.splitLeaf(initialTree, firstCompId, BaySplitAxis.HORIZONTAL)
        val bayParts = BayLayoutTree.applyTreeToDesignParts(base, splitTree)
        val targetPartId = "bay_part_$firstCompId"

        val editedDesign = base.copy(
            bayLayoutRoot = splitTree,
            parts = bayParts
        )

        val converted = FreeDesignEngine.convertToFreeDesign(editedDesign)
        assertTrue(converted.spec is ProductSpec.CustomSpec)
        assertNull("Expected bayLayoutRoot cleared after baking into CustomSpec", converted.bayLayoutRoot)

        val bakedPart = converted.parts.firstOrNull { it.id == targetPartId }
        assertNotNull("Expected bay_part_* board baked into CustomSpec", bakedPart)

        val moveOutcome = FreeDesignEngine.movePartTo(
            design = converted,
            partId = targetPartId,
            xMm = bakedPart!!.positionMm.x,
            yMm = bakedPart.positionMm.y + 80.0,
            zMm = bakedPart.positionMm.z
        )
        assertTrue("movePartTo should succeed on baked bay_part_*", moveOutcome is ResizeOutcome.Success)
        val movedDesign = (moveOutcome as ResizeOutcome.Success).updatedDesign
        val movedPart = movedDesign.parts.first { it.id == targetPartId }
        assertNotEquals(bakedPart.positionMm.y, movedPart.positionMm.y, 0.5)

        val nudgeOutcome = FreeDesignEngine.nudgePartPosition(
            design = movedDesign,
            partId = targetPartId,
            dxMm = 0.0,
            dyMm = 25.0,
            dzMm = 0.0
        )
        assertTrue("nudgePartPosition should succeed on baked bay_part_*", nudgeOutcome is ResizeOutcome.Success)
        val nudgedDesign = (nudgeOutcome as ResizeOutcome.Success).updatedDesign

        val resizeOutcome = FreeDesignEngine.resizePartByBoundingBox(
            design = nudgedDesign,
            partId = targetPartId,
            newBoxWidthX = bakedPart.lengthMm - 40.0,
            newBoxHeightY = bakedPart.thicknessMm,
            newBoxDepthZ = bakedPart.widthMm,
            newCenterX = bakedPart.positionMm.x,
            newCenterY = nudgedDesign.parts.first { it.id == targetPartId }.positionMm.y,
            newCenterZ = bakedPart.positionMm.z
        )
        assertTrue("resizePartByBoundingBox should succeed on baked bay_part_*", resizeOutcome is ResizeOutcome.Success)
        val resizedDesign = (resizeOutcome as ResizeOutcome.Success).updatedDesign

        val rebuiltAfterEdit = DesignTemplateGenerator.rebuildDesign(resizedDesign)
        val finalPart = rebuiltAfterEdit.parts.firstOrNull { it.id == targetPartId }
        assertNotNull(finalPart)
        assertEquals(
            resizedDesign.parts.first { it.id == targetPartId }.positionMm.y,
            finalPart!!.positionMm.y,
            0.01
        )
    }
}
