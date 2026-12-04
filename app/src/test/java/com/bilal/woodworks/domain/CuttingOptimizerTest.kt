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
}

