package com.bilal.woodworks.domain

import com.bilal.woodworks.data.local.db.SampleDataSeeder
import com.bilal.woodworks.domain.ai.AiCompartmentHint
import com.bilal.woodworks.domain.ai.AiCustomPartHint
import com.bilal.woodworks.domain.ai.AiDesignMapper
import com.bilal.woodworks.domain.ai.AiPhotoDesignEstimate
import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class AiDesignMapperTest {

    private val defaultRatesMap: Map<String, MaterialRateInfo> =
        SampleDataSeeder.defaultSampleRates().associate {
            it.id to MaterialRateInfo(
                id = it.id,
                name = it.name,
                nameUrdu = it.nameUrdu,
                category = it.category,
                unit = it.unit,
                rate = it.rate,
                defaultThicknessMm = it.defaultThicknessMm,
                sheetLengthMm = it.sheetLengthMm,
                sheetWidthMm = it.sheetWidthMm,
                wastagePercent = it.wastagePercent,
                colorHex = it.colorHex
            )
        }

    @Test
    fun almariEstimatePreservesCompartmentInvariantAndCosting() {
        val estimate = AiPhotoDesignEstimate(
            productType = ProductType.ALMARI,
            title = "3-Door Sliding Almari",
            overallWidthMm = 1828.8,
            overallHeightMm = 2133.6,
            overallDepthMm = 609.6,
            primaryThicknessMm = 19.0,
            primaryMaterialId = "sheet_plywood_19",
            doorMaterialId = "sheet_laminate_19",
            doorType = AlmariDoorType.SLIDING,
            compartments = listOf(
                AiCompartmentHint("Bay 1", widthRatio = 1.0, shelvesCount = 4, drawersCount = 0),
                AiCompartmentHint("Bay 2", widthRatio = 1.5, shelvesCount = 1, drawersCount = 2, hasHangerRod = true),
                AiCompartmentHint("Bay 3", widthRatio = 1.0, shelvesCount = 3, drawersCount = 1)
            )
        )

        val design = AiDesignMapper.mapToDesignModel(estimate)
        assertTrue(design.isAiEstimate)
        assertEquals(ProductType.ALMARI, design.productType)
        assertTrue(design.parts.isNotEmpty())
        assertTrue(design.hardwareItems.isNotEmpty())

        val spec = design.spec as ProductSpec.AlmariSpec
        assertEquals(3, spec.compartments.size)
        val totalInner = spec.compartments.sumOf { it.widthMm }
        val totalBoards = (spec.compartments.size + 1) * spec.primaryThicknessMm
        assertTrue(abs((totalInner + totalBoards) - spec.overallWidthMm) < 0.01)

        val cutting = CuttingOptimizer.optimize(design.parts, defaultRatesMap, ShopRule("sheet", MaterialCategory.SHEET, 19.0))
        val cost = CostCalculator.calculate(design, defaultRatesMap, cutting)
        assertTrue(cost.finalTotal > 0.0)
    }

    @Test
    fun doorAndAllStandardTemplatesMapWithoutEmptyParts() {
        val products = listOf(
            ProductType.TABLE,
            ProductType.DOOR_CHOWKHAT,
            ProductType.CHAIR,
            ProductType.STOOL,
            ProductType.BED,
            ProductType.WINDOW_FRAME,
            ProductType.KITCHEN_CABINET,
            ProductType.SHELF_RACK
        )
        products.forEach { type ->
            val estimate = AiPhotoDesignEstimate(
                productType = type,
                title = "AI $type",
                overallWidthMm = 1400.0,
                overallHeightMm = 1800.0,
                overallDepthMm = 500.0,
                primaryThicknessMm = 25.0,
                primaryMaterialId = "invalid_unknown_mat",
                hasGlass = true,
                drawersCount = 2,
                shelvesCount = 3
            )
            val model = AiDesignMapper.mapToDesignModel(estimate)
            assertTrue("Expected isAiEstimate true for $type", model.isAiEstimate)
            assertTrue("Expected non-empty parts for $type", model.parts.isNotEmpty())
        }
    }

    @Test
    fun customAiEstimateMapsSpecialtyMaterialsAndClampsFloor() {
        val estimate = AiPhotoDesignEstimate(
            productType = ProductType.CUSTOM,
            title = "Vanity Mirror Unit",
            overallWidthMm = 1200.0,
            overallHeightMm = 1600.0,
            overallDepthMm = 450.0,
            primaryThicknessMm = 19.0,
            customParts = listOf(
                AiCustomPartHint(
                    name = "Vanity Mirror",
                    preset = "MIRROR_PANEL",
                    orientation = "UPRIGHT_FRONT",
                    lengthMm = 900.0,
                    widthMm = 600.0,
                    thicknessMm = 5.0,
                    xMm = 0.0,
                    yMm = 100.0, // deliberately low to verify floor clamping
                    zMm = 180.0
                ),
                AiCustomPartHint(
                    name = "Counter Board",
                    preset = "SHELF_BOARD",
                    orientation = "FLAT_HORIZONTAL",
                    lengthMm = 1160.0,
                    widthMm = 430.0,
                    thicknessMm = 19.0,
                    xMm = 0.0,
                    yMm = 760.0,
                    zMm = 0.0
                )
            )
        )

        val design = AiDesignMapper.mapToDesignModel(estimate)
        assertTrue(design.isAiEstimate)
        val spec = design.spec as ProductSpec.CustomSpec
        assertEquals(2, spec.customParts.size)
        val mirror = design.parts.first { it.name == "Vanity Mirror" }
        assertEquals(MaterialCategory.MIRROR, mirror.materialCategory)
        assertTrue(mirror.positionMm.y >= 450.0 - 0.1)
    }
}
