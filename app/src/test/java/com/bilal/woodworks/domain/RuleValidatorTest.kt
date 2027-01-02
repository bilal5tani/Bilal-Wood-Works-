package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ShopRule
import com.bilal.woodworks.domain.model.SuggestionType
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.resize.RuleValidator
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleValidatorTest {

    @Test
    fun almariBackPanelExceedingSheetWidthReportsWidthNotLength() {
        val design = DesignTemplateGenerator.createDefaultAlmari()
        val rule = ShopRule(
            id = "sheet_6mm",
            materialCategory = MaterialCategory.SHEET,
            thicknessMm = 6.0,
            sheetLengthMm = 2438.4,
            sheetWidthMm = 1219.2,
            edgeTrimMm = 10.0
        )

        val suggestion = RuleValidator.validateDesign(design, listOf(rule))
            .firstOrNull { it.type == SuggestionType.PART_EXCEEDS_SHEET && it.targetId == "almari_back" }

        assertNotNull(suggestion)
        assertEquals("width", suggestion!!.dimensionLabel)
        assertTrue(suggestion.actualMm > suggestion.limitMm)
        assertEquals(1790.8, suggestion.actualMm, 0.1)
        assertEquals(1199.2, suggestion.limitMm, 0.1)
    }

    @Test
    fun panelExceedingSheetLengthReportsLengthLimit() {
        val base = DesignTemplateGenerator.createDefaultAlmari()
        val longPart = WoodPart(
            id = "long_panel",
            name = "Long Panel",
            groupId = "test",
            role = PartRole.BACK,
            lengthMm = 2500.0,
            widthMm = 600.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "mat_sheet",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.NONE
        )
        val design = base.copy(parts = listOf(longPart))

        val suggestion = RuleValidator.validateDesign(design, emptyList()).single()

        assertEquals(SuggestionType.PART_EXCEEDS_SHEET, suggestion.type)
        assertEquals("length", suggestion.dimensionLabel)
        assertEquals(2500.0, suggestion.actualMm, 0.1)
        assertEquals(2418.4, suggestion.limitMm, 0.1)
    }

    @Test
    fun alongWidthGrainUsesMatchedRuleAndReportsWidthLimit() {
        val base = DesignTemplateGenerator.createDefaultAlmari()
        val part = WoodPart(
            id = "grain_part",
            name = "Grain Panel",
            groupId = "test",
            role = PartRole.BACK,
            lengthMm = 1300.0,
            widthMm = 2000.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 0.0, 0.0),
            materialId = "mat_sheet",
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.ALONG_WIDTH
        )
        val design = base.copy(parts = listOf(part))
        val customRule = ShopRule(
            id = "sheet_19",
            materialCategory = MaterialCategory.SHEET,
            thicknessMm = 19.0,
            sheetLengthMm = 2440.0,
            sheetWidthMm = 1220.0,
            edgeTrimMm = 10.0
        )

        val suggestion = RuleValidator.validateDesign(design, listOf(customRule)).single()

        assertEquals("width", suggestion.dimensionLabel)
        assertEquals(1300.0, suggestion.actualMm, 0.1)
        assertEquals(1200.0, suggestion.limitMm, 0.1)
    }
}
