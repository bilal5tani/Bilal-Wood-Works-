package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.SmartResizeEngine
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.*
import org.junit.Test

class MaterialFinishLibraryTest {

    private fun makeTestDesign(): DesignModel {
        val partA = WoodPart(
            id = "part_a",
            name = "Shelf A",
            groupId = "grp",
            role = PartRole.SHELF,
            lengthMm = 600.0,
            widthMm = 400.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 200.0, 0.0),
            rotationDeg = RotationDeg(),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET
        )
        val partB = WoodPart(
            id = "part_b",
            name = "Side B",
            groupId = "grp",
            role = PartRole.PARTITION,
            lengthMm = 800.0,
            widthMm = 400.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(300.0, 400.0, 0.0),
            rotationDeg = RotationDeg(),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET
        )
        val spec = ProductSpec.CustomSpec(
            overallWidthMm = 900.0,
            overallHeightMm = 900.0,
            overallDepthMm = 500.0,
            primaryThicknessMm = 19.0,
            customParts = listOf(partA, partB),
            isScratchStudio = true
        )
        return DesignModel(
            id = "mat_lib_test",
            title = "Material Library Test",
            productType = ProductType.CUSTOM,
            spec = spec,
            parts = listOf(partA, partB),
            hardwareItems = emptyList()
        )
    }

    @Test
    fun catalog_hasUniqueIdsAndCoversWoodAndSolidFinishes() {
        val all = MaterialFinishCatalog.allFinishes
        assertEquals("Finish IDs must be unique", all.size, all.map { it.id }.toSet().size)
        assertTrue(all.any { it.name.contains("Oak", ignoreCase = true) && it.isWoodTexture })
        assertTrue(all.any { it.name.contains("Walnut", ignoreCase = true) && it.isWoodTexture })
        assertTrue(all.any { it.name.contains("Pine", ignoreCase = true) && it.isWoodTexture })
        assertTrue(all.any { it.category == MaterialFinishCategory.SOLID_MATTE && !it.isWoodTexture })
        assertTrue(all.any { it.category == MaterialFinishCategory.HIGH_GLOSS && it.roughness < 0.25f })
    }

    @Test
    fun applyFinishOverridesBatch_updatesSelectedPartsAndSyncsCostMaterialWhenRequested() {
        val design = makeTestDesign()
        val walnut = MaterialFinishCatalog.findById("walnut_american")!!

        val withoutCostSync = SmartResizeEngine.applyFinishOverridesBatch(
            design = design,
            partIds = setOf("part_a", "part_b"),
            finishSpec = walnut,
            applyLinkedCostMaterial = false
        )
        withoutCostSync.parts.forEach { part ->
            assertEquals("walnut_american", part.surfaceFinishId)
            assertEquals(walnut.baseColorHex, part.customColorHex)
            assertEquals("sheet_plywood_19", part.materialId)
        }

        val withCostSync = SmartResizeEngine.applyFinishOverridesBatch(
            design = design,
            partIds = setOf("part_a"),
            finishSpec = walnut,
            applyLinkedCostMaterial = true
        )
        val updatedA = withCostSync.parts.first { it.id == "part_a" }
        val untouchedB = withCostSync.parts.first { it.id == "part_b" }
        assertEquals("walnut_american", updatedA.surfaceFinishId)
        assertEquals(walnut.linkedMaterialId, updatedA.materialId)
        assertNull(untouchedB.surfaceFinishId)
        assertEquals("sheet_plywood_19", untouchedB.materialId)
    }

    @Test
    fun applyFinishOverridesBatch_nullClearsFinishAndColorOverrides() {
        val design = makeTestDesign()
        val pine = MaterialFinishCatalog.findById("pine_natural")!!

        val applied = SmartResizeEngine.applyFinishOverridesBatch(
            design = design,
            partIds = setOf("part_a", "part_b"),
            finishSpec = pine,
            applyLinkedCostMaterial = false
        )
        val cleared = SmartResizeEngine.applyFinishOverridesBatch(
            design = applied,
            partIds = setOf("part_a"),
            finishSpec = null,
            applyLinkedCostMaterial = false
        )

        val clearedA = cleared.parts.first { it.id == "part_a" }
        val keptB = cleared.parts.first { it.id == "part_b" }
        assertNull(clearedA.surfaceFinishId)
        assertNull(clearedA.customColorHex)
        assertEquals("pine_natural", keptB.surfaceFinishId)
    }

    @Test
    fun parametricRebuildAndFreeConvertPreserveSurfaceFinishId() {
        val almari = DesignTemplateGenerator.createDefaultAlmari(title = "Test Almari")
        val targetPart = almari.parts.first()
        val oak = MaterialFinishCatalog.findById("oak_white")!!

        val styled = SmartResizeEngine.applyFinishOverridesBatch(
            design = almari,
            partIds = setOf(targetPart.id),
            finishSpec = oak,
            applyLinkedCostMaterial = false
        )
        assertEquals("oak_white", styled.partFinishOverrides[targetPart.id])
        assertEquals("oak_white", styled.parts.first { it.id == targetPart.id }.surfaceFinishId)

        val converted = FreeDesignEngine.convertToFreeDesign(styled)
        assertTrue(converted.partFinishOverrides.isEmpty())
        assertEquals("oak_white", converted.parts.first { it.id == targetPart.id }.surfaceFinishId)
    }
}
