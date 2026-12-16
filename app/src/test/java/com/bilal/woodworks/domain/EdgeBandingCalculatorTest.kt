package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.EdgeBandingCalculator
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.SmartResizeEngine
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeBandingCalculatorTest {

    @Test
    fun `EdgeBandingSpec calculates linear meters across selected sides and quantities`() {
        val partA = WoodPart(
            id = "p_a",
            name = "Door A",
            role = PartRole.DOOR,
            lengthMm = 1800.0,
            widthMm = 600.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(
                top = true,
                bottom = true,
                left = false,
                right = true,
                bandMaterialId = "edge_pvc_2mm"
            ),
            quantity = 2
        )
        // Single piece: 1800 + 1800 + 600 = 4200 mm = 4.20 m; Qty 2 => 8.40 m
        assertEquals(8.40, EdgeBandingCalculator.calculateTotalMeters(listOf(partA)), 0.001)
        assertEquals("T•B•R", partA.edgeBanding.shortEdgesCode())
        assertEquals(3, partA.edgeBanding.activeEdgeCount())
        assertTrue(partA.edgeBanding.hasAnyEdge())
    }

    @Test
    fun `EdgeBandingCalculator groups PVC and Wood Veneer strips separately with accurate meter and RFT rates`() {
        val pvcPanel = WoodPart(
            id = "p1",
            name = "Shelf",
            role = PartRole.SHELF,
            lengthMm = 1000.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(
                top = true,
                bottom = false,
                left = true,
                right = false,
                bandMaterialId = "edge_pvc_white"
            ),
            quantity = 2
        )
        // (1000 + 500) * 2 = 3000 mm = 3.0 m @ 75.0/m = 225.0

        val veneerDoor = WoodPart(
            id = "p2",
            name = "Veneer Door",
            role = PartRole.DOOR,
            lengthMm = 2000.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(
                top = true,
                bottom = true,
                left = true,
                right = true,
                bandMaterialId = "edge_veneer_oak"
            ),
            quantity = 1
        )
        // (2000*2 + 500*2) = 5000 mm = 5.0 m @ 120.0/m = 600.0

        // Standalone EDGE_BANDING trim bar must not be double-counted as panel edge banding
        val trimBar = WoodPart(
            id = "t1",
            name = "Gola Profile",
            role = PartRole.CUSTOM,
            lengthMm = 1200.0,
            widthMm = 22.0,
            thicknessMm = 28.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "pvc_gola_profile",
            materialCategory = MaterialCategory.EDGE_BANDING,
            edgeBanding = EdgeBandingSpec(top = true)
        )

        val rates = mapOf(
            "sheet_plywood_19" to MaterialRateInfo("sheet_plywood_19", "Ply 19mm", "", MaterialCategory.SHEET, "SHEET", 5000.0, 19.0),
            "edge_pvc_white" to MaterialRateInfo("edge_pvc_white", "PVC 2mm (Matte White)", "", MaterialCategory.EDGE_BANDING, "M", 75.0, 2.0),
            "edge_veneer_oak" to MaterialRateInfo("edge_veneer_oak", "Natural Oak Wood Veneer", "", MaterialCategory.EDGE_BANDING, "M", 120.0, 0.6),
            "pvc_gola_profile" to MaterialRateInfo("pvc_gola_profile", "Gola Profile", "", MaterialCategory.EDGE_BANDING, "RFT", 85.0, 28.0)
        )

        val design = DesignModel(
            id = "d_eb",
            title = "Multi-Strip Wardrobe",
            productType = ProductType.ALMARI,
            spec = ProductSpec.AlmariSpec(),
            parts = listOf(pvcPanel, veneerDoor, trimBar),
            hardwareItems = emptyList()
        )
        val cutting = CuttingOptimizer.optimize(design.parts, rates, ShopRule("r", MaterialCategory.SHEET, 19.0))
        val breakdown = CostCalculator.calculate(design, rates, cutting)

        assertEquals(8.0, breakdown.edgeBandingMeters, 0.001)
        assertEquals(2, breakdown.edgeBandingLines.size)

        val veneerLine = breakdown.edgeBandingLines.first { it.bandMaterialId == "edge_veneer_oak" }
        assertEquals(EdgeStripType.WOOD_VENEER, veneerLine.stripType)
        assertEquals(5.0, veneerLine.linearMeters, 0.001)
        assertEquals(600.0, veneerLine.cost, 0.01)

        val pvcLine = breakdown.edgeBandingLines.first { it.bandMaterialId == "edge_pvc_white" }
        assertEquals(EdgeStripType.PVC, pvcLine.stripType)
        assertEquals(3.0, pvcLine.linearMeters, 0.001)
        assertEquals(225.0, pvcLine.cost, 0.01)

        assertEquals(825.0, breakdown.edgeBandingCost, 0.01)
    }

    @Test
    fun `EdgeBandingCatalog provides fallback meter rate when DB rates map is empty`() {
        val part = WoodPart(
            id = "p_fallback",
            name = "Table Top",
            role = PartRole.TABLE_TOP,
            lengthMm = 1500.0,
            widthMm = 750.0,
            thicknessMm = 25.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "solid_sheesham",
            materialCategory = MaterialCategory.SOLID_WOOD,
            edgeBanding = EdgeBandingSpec(
                top = true,
                bottom = true,
                left = false,
                right = false,
                bandMaterialId = "edge_veneer_walnut"
            )
        )
        // 1500 * 2 = 3.0 m; Walnut catalog default = 130.0/m => 390.0
        val lines = EdgeBandingCalculator.summarizeEdgeBanding(listOf(part), emptyMap())
        assertEquals(1, lines.size)
        assertEquals(3.0, lines[0].linearMeters, 0.001)
        assertEquals(130.0, lines[0].ratePerMeter, 0.01)
        assertEquals(390.0, lines[0].cost, 0.01)
        assertEquals(EdgeStripType.WOOD_VENEER, lines[0].stripType)
    }

    @Test
    fun `SmartResizeEngine updatePartOverride preserves edge banding on parametric and custom designs`() {
        val baseAlmari = DesignTemplateGenerator.createDefaultAlmari()
        val firstDoor = baseAlmari.parts.first { it.role == PartRole.DOOR }
        val customEb = EdgeBandingSpec(
            top = true,
            bottom = false,
            left = true,
            right = true,
            bandMaterialId = "edge_veneer_sheesham"
        )
        val updatedAlmari = SmartResizeEngine.updatePartOverride(
            design = baseAlmari,
            partId = firstDoor.id,
            edgeBanding = customEb
        )
        val rebuiltDoor = updatedAlmari.parts.first { it.id == firstDoor.id }
        assertEquals(customEb, rebuiltDoor.edgeBanding)

        val customPart = firstDoor.copy(id = "custom_door_1", edgeBanding = EdgeBandingSpec())
        val customDesign = DesignModel(
            id = "d_custom",
            title = "Studio Build",
            productType = ProductType.CUSTOM,
            spec = ProductSpec.CustomSpec(customParts = listOf(customPart), isScratchStudio = true),
            parts = listOf(customPart),
            hardwareItems = emptyList()
        )
        val updatedCustom = SmartResizeEngine.updatePartOverride(
            design = customDesign,
            partId = customPart.id,
            edgeBanding = customEb
        )
        assertEquals(customEb, updatedCustom.parts.first().edgeBanding)
        assertEquals(customEb, (updatedCustom.spec as ProductSpec.CustomSpec).customParts.first().edgeBanding)
        assertFalse(EdgeBandingCatalog.supportsEdgeBanding(customPart.copy(materialCategory = MaterialCategory.EDGE_BANDING)))
        assertTrue(EdgeBandingCatalog.supportsEdgeBanding(customPart))
    }

    @Test
    fun `Cut list PVC thickness selector separates 0_5mm 1mm and 2mm linear meters for quotation`() {
        val partThin = WoodPart(
            id = "cut_05",
            name = "Drawer Front",
            role = PartRole.DRAWER_FRONT,
            lengthMm = 600.0,
            widthMm = 200.0,
            thicknessMm = 18.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingCatalog.applyPvcThickness(
                current = EdgeBandingSpec(),
                thicknessMm = 0.5,
                enableDefaultSidesIfNone = true
            ),
            quantity = 2
        )
        // Top & bottom auto-enabled when none were set: (600*2) * 2 = 2400mm = 2.40m
        val partMed = WoodPart(
            id = "cut_10",
            name = "Adjustable Shelf",
            role = PartRole.SHELF,
            lengthMm = 1000.0,
            widthMm = 500.0,
            thicknessMm = 18.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingCatalog.applyPvcThickness(EdgeBandingSpec(top = true), 1.0),
            quantity = 1
        )
        // Top only = 1000mm = 1.00m
        val partHeavy = WoodPart(
            id = "cut_20",
            name = "Tall Door",
            role = PartRole.DOOR,
            lengthMm = 1500.0,
            widthMm = 500.0,
            thicknessMm = 18.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingCatalog.applyPvcThickness(
                EdgeBandingSpec(top = true, bottom = true, bandMaterialId = "edge_pvc_white"),
                2.0
            ),
            quantity = 1
        )
        // Top + Bottom = 3000mm = 3.00m

        val design = DesignModel(
            id = "d_pvc_tiers",
            title = "Cut List Thickness Test",
            productType = ProductType.ALMARI,
            spec = ProductSpec.AlmariSpec(),
            parts = listOf(partThin, partMed, partHeavy),
            hardwareItems = emptyList()
        )
        val cutting = CuttingOptimizer.optimize(design.parts, emptyMap(), ShopRule("r", MaterialCategory.SHEET, 19.0))
        val breakdown = CostCalculator.calculate(design, emptyMap(), cutting)

        assertEquals(6.40, breakdown.edgeBandingMeters, 0.001)
        assertEquals(3, breakdown.edgeBandingLines.size)
        val line05 = breakdown.edgeBandingLines.first { it.thicknessMm == 0.5 }
        val line10 = breakdown.edgeBandingLines.first { it.thicknessMm == 1.0 }
        val line20 = breakdown.edgeBandingLines.first { it.thicknessMm == 2.0 }
        assertEquals(2.40, line05.linearMeters, 0.001)
        assertEquals(1.00, line10.linearMeters, 0.001)
        assertEquals(3.00, line20.linearMeters, 0.001)
        assertTrue(line05.ratePerMeter < line10.ratePerMeter)
        assertTrue(line10.ratePerMeter < line20.ratePerMeter)
    }
}

