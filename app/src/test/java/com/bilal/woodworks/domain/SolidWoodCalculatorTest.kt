package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.SolidWoodCalculator
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class SolidWoodCalculatorTest {

    @Test
    fun `worked example - 2 door stiles 84in x 4_5in x 1_5in in Diyar with 12 percent wastage`() {
        // Worked example:
        // Length = 84 in (7 ft), Width = 4.5 in, Thickness = 1.5 in, Quantity = 2
        // Net CFT = (84 * 4.5 * 1.5) / 1728 * 2 = 567 / 1728 * 2 = 0.65625 CFT
        // With 12% wastage = 0.65625 * 1.12 = 0.735 CFT
        // At Rs. 7200 / CFT => Rs. 5292.0
        val stile = WoodPart(
            id = "stile",
            name = "Door Stile",
            role = PartRole.DOOR_STILE,
            lengthMm = UnitConverter.toMm(inches = 84.0),
            widthMm = UnitConverter.toMm(inches = 4.5),
            thicknessMm = UnitConverter.toMm(inches = 1.5),
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "wood_diyar",
            materialCategory = MaterialCategory.SOLID_WOOD,
            quantity = 2
        )

        val netCft = SolidWoodCalculator.calculatePartCft(
            stile.lengthMm, stile.widthMm, stile.thicknessMm, stile.quantity
        )
        assertEquals(0.65625, netCft, 0.0001)

        val rates = mapOf(
            "wood_diyar" to MaterialRateInfo(
                id = "wood_diyar",
                name = "Diyar",
                nameUrdu = "دیار",
                category = MaterialCategory.SOLID_WOOD,
                unit = "CFT",
                rate = 7200.0,
                defaultThicknessMm = 38.1,
                wastagePercent = 12.0
            )
        )
        val summary = SolidWoodCalculator.summarizeSolidWood(listOf(stile), rates, emptyMap())
        assertEquals(1, summary.size)
        assertEquals(0.65625, summary[0].netCft, 0.0001)
        assertEquals(0.735, summary[0].billableCft, 0.0001)
        assertEquals(5292.0, summary[0].cost, 0.01)
    }
}
