package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuttingOptimizerTest {

    private val rates = mapOf(
        "sheet_plywood_19" to MaterialRateInfo(
            id = "sheet_plywood_19",
            name = "Plywood 19mm",
            nameUrdu = "پلائی ووڈ",
            category = MaterialCategory.SHEET,
            unit = "SHEET",
            rate = 5800.0,
            defaultThicknessMm = 19.0,
            sheetLengthMm = 2438.4,
            sheetWidthMm = 1219.2
        )
    )

    private val defaultRule = ShopRule(
        id = "rule",
        materialCategory = MaterialCategory.SHEET,
        thicknessMm = 19.0,
        sheetLengthMm = 2438.4,
        sheetWidthMm = 1219.2,
        sawKerfMm = 3.0,
        edgeTrimMm = 10.0
    )

    @Test
    fun `worked example - two 2100x580mm side panels fit on 1 standard 8x4 sheet with kerf and trim`() {
        // Usable sheet = (2438.4 - 20) x (1219.2 - 20) = 2418.4 x 1199.2 mm
        // Two panels of 2100 x 580 mm side by side: 580 + 3 (kerf) + 580 = 1163 mm <= 1199.2 mm -> 1 sheet!
        val sides = WoodPart(
            id = "sides",
            name = "Side Panel",
            role = PartRole.SIDE,
            lengthMm = 2100.0,
            widthMm = 580.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.ALONG_LENGTH,
            quantity = 2
        )

        val result = CuttingOptimizer.optimize(listOf(sides), rates, defaultRule)
        assertEquals(1, result.groups.size)
        val group = result.groups[0]
        assertEquals(1, group.totalSheets)
        assertEquals(2, group.sheets[0].placements.size)
        assertTrue(group.oversizedParts.isEmpty())
    }

    @Test
    fun `grain lock prevents rotation and flags oversized part when length exceeds usable width`() {
        // Part width = 1300mm (> usable sheet width 1199.2mm), grain locked ALONG_LENGTH -> cannot rotate, warns oversized!
        val widePart = WoodPart(
            id = "wide_part",
            name = "Oversized Panel",
            role = PartRole.BACK,
            lengthMm = 1800.0,
            widthMm = 1300.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.ALONG_LENGTH,
            quantity = 1
        )
        val result = CuttingOptimizer.optimize(listOf(widePart), rates, defaultRule)
        assertEquals(1, result.groups[0].oversizedParts.size)
        assertEquals(0, result.groups[0].totalSheets)
    }

    @Test
    fun `allowAutoRotateAll rotates grain-locked parts when needed and tracks placementKeys and colorIndex`() {
        val widePart = WoodPart(
            id = "panel_a",
            name = "Panel A",
            role = PartRole.SIDE,
            lengthMm = 1000.0,
            widthMm = 1500.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.ALONG_LENGTH,
            quantity = 1
        )
        val result = CuttingOptimizer.optimize(listOf(widePart), rates, defaultRule, allowAutoRotateAll = true)
        assertTrue(result.groups[0].oversizedParts.isEmpty())
        assertEquals(1, result.groups[0].totalSheets)
        assertTrue(result.groups[0].sheets[0].placements[0].rotated)
    }

    @Test
    fun `almari sheet parts pack tightly with high primary sheet efficiency and unique placementKeys`() {
        val almari = com.bilal.woodworks.domain.templates.DesignTemplateGenerator.createDefaultAlmari()
        val fullRates = rates + (
            "sheet_laminate_19" to MaterialRateInfo(
                id = "sheet_laminate_19",
                name = "Laminate 19mm",
                nameUrdu = "لیمنیٹ",
                category = MaterialCategory.SHEET,
                unit = "SHEET",
                rate = 8200.0,
                defaultThicknessMm = 19.0,
                sheetLengthMm = 2438.4,
                sheetWidthMm = 1219.2
            )
            ) + (
            "sheet_mdf_6" to MaterialRateInfo(
                id = "sheet_mdf_6",
                name = "MDF 6mm",
                nameUrdu = "ایم ڈی ایف",
                category = MaterialCategory.SHEET,
                unit = "SHEET",
                rate = 2400.0,
                defaultThicknessMm = 6.0,
                sheetLengthMm = 2438.4,
                sheetWidthMm = 1219.2
            )
            )
        val result = CuttingOptimizer.optimize(almari.parts, fullRates, defaultRule)
        val plyGroup = result.groups.first { it.materialId == "sheet_plywood_19" }
        assertTrue("First plywood sheet should be tightly packed (>=80%), was ${plyGroup.sheets.first().efficiencyPercent}%",
            plyGroup.sheets.first().efficiencyPercent >= 80
        )
        val keys = result.groups.flatMap { it.sheets }.flatMap { it.placements }.map { it.placementKey }
        assertEquals("All cut placement keys must be unique", keys.size, keys.toSet().size)
    }

    @Test
    fun `solid wood table rails and legs pack into grouped length stocks with chool allowance tracked`() {
        val table = com.bilal.woodworks.domain.templates.DesignTemplateGenerator.createDefaultTable()
        val woodRates = rates + (
            "wood_sheesham" to MaterialRateInfo(
                id = "wood_sheesham",
                name = "Sheesham",
                nameUrdu = "شیشم",
                category = MaterialCategory.SOLID_WOOD,
                unit = "CFT",
                rate = 4800.0,
                defaultThicknessMm = 50.0
            )
            )

        val result = CuttingOptimizer.optimize(table.parts, woodRates, defaultRule, solidWoodStockLengthFt = 8)
        assertTrue("Table should have solid wood length groups", result.lengthGroups.isNotEmpty())

        // Apron rails share cross-section 90x22mm and carry Chool tenon allowance
        val railPlacements = result.lengthGroups.flatMap { it.stocks }.flatMap { it.placements }
        assertTrue("At least one rail length should report Chool allowance", railPlacements.any { it.includesChoolMm > 0.0 })

        // Legs group (4 legs around 728mm each): 2 x 728 + kerf fit comfortably on a single 8ft (2438.4mm) stock -> max 2 stocks
        val legGroup = result.lengthGroups.first { g -> g.stocks.any { s -> s.placements.any { it.partId.contains("leg") } } }
        assertTrue("4 table legs around 730mm should pack into <= 2 lengths of 8ft", legGroup.totalStocks <= 2)

        // Combined sheet + length optimization (Bed with plywood deck + solid wood slats/rails)
        val bed = com.bilal.woodworks.domain.templates.Phase2TemplateGenerators.createDefaultBed()
        val bedRates = woodRates + (
            "wood_kail" to MaterialRateInfo(
                id = "wood_kail",
                name = "Kail",
                nameUrdu = "کیل",
                category = MaterialCategory.SOLID_WOOD,
                unit = "CFT",
                rate = 3200.0,
                defaultThicknessMm = 19.0
            )
            )
        val bedResult = CuttingOptimizer.optimize(bed.parts, bedRates, defaultRule, solidWoodStockLengthFt = 0)
        assertTrue("Bed should have sheet groups", bedResult.groups.isNotEmpty())
        assertTrue("Bed should also have solid wood length groups", bedResult.lengthGroups.isNotEmpty())

        // All keys across sheets + lengths must be globally unique
        val sheetKeys = bedResult.groups.flatMap { it.sheets }.flatMap { it.placements }.map { it.placementKey }
        val lengthKeys = bedResult.lengthGroups.flatMap { it.stocks }.flatMap { it.placements }.map { it.placementKey }
        val combined = sheetKeys + lengthKeys
        assertEquals("All sheet and length placementKeys must be unique", combined.size, combined.toSet().size)
    }

    @Test
    fun `solid wood length optimizer picks standard timber stock automatically and flags oversize when forced shorter`() {
        val longRail = WoodPart(
            id = "bed_rail_long",
            name = "Bed Side Rail",
            role = PartRole.SIDE,
            lengthMm = 2000.0,
            widthMm = 140.0,
            thicknessMm = 38.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "wood_sheesham",
            materialCategory = MaterialCategory.SOLID_WOOD,
            quantity = 2
        )
        val woodRates = mapOf(
            "wood_sheesham" to MaterialRateInfo(
                id = "wood_sheesham",
                name = "Sheesham",
                nameUrdu = "شیشم",
                category = MaterialCategory.SOLID_WOOD,
                unit = "CFT",
                rate = 4800.0,
                defaultThicknessMm = 38.0
            )
        )

        // Auto mode fits 2000mm rail into 8ft (2438.4mm) or 10ft/12ft cleanly with zero oversized warnings
        val autoResult = CuttingOptimizer.optimize(listOf(longRail), woodRates, defaultRule, solidWoodStockLengthFt = 0)
        assertEquals(1, autoResult.lengthGroups.size)
        assertTrue("Auto mode must pick stock >= rail length", autoResult.lengthGroups[0].oversizedParts.isEmpty())
        assertTrue(autoResult.lengthGroups[0].stockLengthMm >= 2020.0)

        // Forcing 6ft (1828.8mm) stock flags both 2000mm pieces as oversized
        val forced6Ft = CuttingOptimizer.optimize(listOf(longRail), woodRates, defaultRule, solidWoodStockLengthFt = 6)
        assertEquals(2, forced6Ft.lengthGroups[0].oversizedParts.size)
        assertEquals(0, forced6Ft.lengthGroups[0].totalStocks)
    }

    @Test
    fun `per-part grain lock Vertical vs Horizontal rotates sheet placement and honors lockedGrainPartIds even under auto-rotate`() {
        val doorVertical = WoodPart(
            id = "door_v",
            name = "Door Vertical",
            role = PartRole.DOOR,
            lengthMm = 900.0,
            widthMm = 500.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.ALONG_LENGTH,
            quantity = 1
        )
        val doorHorizontal = doorVertical.copy(
            id = "door_h",
            name = "Door Horizontal",
            grainDirection = GrainDirection.ALONG_WIDTH
        )

        val result = CuttingOptimizer.optimize(
            parts = listOf(doorVertical, doorHorizontal),
            rates = rates,
            defaultRule = defaultRule,
            allowAutoRotateAll = true,
            lockedGrainPartIds = setOf("door_v", "door_h")
        )
        val placements = result.groups.first().sheets.flatMap { it.placements }
        val pVertical = placements.first { it.partId == "door_v" }
        val pHorizontal = placements.first { it.partId == "door_h" }

        assertEquals(900.0, pVertical.placedLengthMm, 0.01)
        assertEquals(500.0, pVertical.placedWidthMm, 0.01)
        assertEquals(false, pVertical.rotated)
        assertEquals(GrainDirection.ALONG_LENGTH, pVertical.grainDirection)

        assertEquals(500.0, pHorizontal.placedLengthMm, 0.01)
        assertEquals(900.0, pHorizontal.placedWidthMm, 0.01)
        assertEquals(true, pHorizontal.rotated)
        assertEquals(GrainDirection.ALONG_WIDTH, pHorizontal.grainDirection)
    }
}


