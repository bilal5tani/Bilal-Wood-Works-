package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class CostCalculatorTest {

    @Test
    fun `worked example - cost total with solid wood, whole sheets, edge banding, hardware, finishing, labour, profit, discount`() {
        // Worked example:
        // 1) Solid wood part: 48 in x 12 in x 3 in, qty 1 => (48*12*3)/1728 = 1.0 net CFT.
        //    Wastage 10% => 1.1 billable CFT * 5000 = 5500.0
        // 2) Sheet part: 1000 x 500 x 19 mm, qty 1 => 1 whole sheet * 6000 = 6000.0 (no sheet wastage added!)
        //    Edge banding on top only (1000 mm = 3.28084 ft) * 30.48 Rs/RFT = 100.0
        // 3) Hardware: 2 hinges * 250 = 500.0
        // 4) Finishing: NONE = 0.0
        // 5) Labour FIXED = 3000.0, Transport = 1000.0, Other = 400.0
        // Base subtotal = 5500 + 6000 + 100 + 500 + 0 + 3000 + 1000 + 400 = 16500.0
        // Profit 20% => 16500 * 1.20 = 19800.0 (profit = 3300.0)
        // Discount = 800.0 => Final Total = 19000.0
        val woodPart = WoodPart(
            id = "w1", name = "Beam", role = PartRole.LEG,
            lengthMm = 48.0 * 25.4, widthMm = 12.0 * 25.4, thicknessMm = 3.0 * 25.4,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "wood_test", materialCategory = MaterialCategory.SOLID_WOOD
        )
        val sheetPart = WoodPart(
            id = "s1", name = "Shelf", role = PartRole.SHELF,
            lengthMm = 1000.0, widthMm = 500.0, thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "sheet_test", materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true)
        )
        val design = DesignModel(
            id = "d1",
            title = "Worked Cost Test",
            productType = ProductType.ALMARI,
            spec = ProductSpec.AlmariSpec(),
            parts = listOf(woodPart, sheetPart),
            hardwareItems = listOf(HardwareItem("hw1", "hw_hinge", "Hinges", HardwareType.HINGE, 2, true)),
            finishingSpec = FinishingSpec(finishType = FinishType.NONE),
            costSettings = CostSettings(
                labourMode = LabourMode.FIXED,
                labourRate = 3000.0,
                transportCharge = 1000.0,
                otherCharges = 400.0,
                profitPercent = 20.0,
                discountAmount = 800.0
            )
        )
        val rates = mapOf(
            "wood_test" to MaterialRateInfo("wood_test", "Wood", "لکڑی", MaterialCategory.SOLID_WOOD, "CFT", 5000.0, 25.4, wastagePercent = 10.0),
            "sheet_test" to MaterialRateInfo("sheet_test", "Sheet", "شیٹ", MaterialCategory.SHEET, "SHEET", 6000.0, 19.0, wastagePercent = 15.0),
            "edge_pvc_2mm" to MaterialRateInfo("edge_pvc_2mm", "Edge", "ایج", MaterialCategory.EDGE_BANDING, "RFT", 30.48, 2.0),
            "hw_hinge" to MaterialRateInfo("hw_hinge", "Hinge", "قبضہ", MaterialCategory.HARDWARE, "PIECE", 250.0, 0.0)
        )
        val rule = ShopRule("r", MaterialCategory.SHEET, 19.0)
        val cutting = CuttingOptimizer.optimize(design.parts, rates, rule)
        val breakdown = CostCalculator.calculate(design, rates, cutting)

        assertEquals(5500.0, breakdown.solidWoodLines.sumOf { it.cost }, 0.01)
        assertEquals(6000.0, breakdown.sheetLines.sumOf { it.cost }, 0.01)
        assertEquals(100.0, breakdown.edgeBandingCost, 0.01)
        assertEquals(500.0, breakdown.hardwareTotalCost, 0.01)
        assertEquals(16500.0, breakdown.baseSubtotal, 0.01)
        assertEquals(3300.0, breakdown.profitAmount, 0.01)
        assertEquals(19000.0, breakdown.finalTotal, 0.01)
    }
}
