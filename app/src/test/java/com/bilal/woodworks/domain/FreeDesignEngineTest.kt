package com.bilal.woodworks.domain

import com.bilal.woodworks.data.repository.AppJson
import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizer
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.DesignHistoryManager
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class FreeDesignEngineTest {

    private val defaultRules = listOf(
        ShopRule("rule_sheet", MaterialCategory.SHEET, 19.0),
        ShopRule("rule_wood", MaterialCategory.SOLID_WOOD, 25.4)
    )

    private val defaultRates: Map<String, MaterialRateInfo> = listOf(
        MaterialRateInfo("sheet_plywood_19", "Commercial Ply 19mm", "پلائی", MaterialCategory.SHEET, "sheet", 6500.0, 19.0),
        MaterialRateInfo("sheet_mdf_6", "MDF 6mm", "ایم ڈی ایف", MaterialCategory.SHEET, "sheet", 2400.0, 6.0),
        MaterialRateInfo("sheet_laminate_19", "Laminate 19mm", "لیمنیٹ", MaterialCategory.SHEET, "sheet", 8200.0, 19.0),
        MaterialRateInfo("wood_sheesham", "Sheesham", "شیشم", MaterialCategory.SOLID_WOOD, "cft", 4800.0, 25.4),
        MaterialRateInfo("glass_clear_6", "Clear Glass 6mm", "شیشہ", MaterialCategory.GLASS, "sqft", 320.0, 6.0),
        MaterialRateInfo("hw_hinge", "Hinges", "قبضے", MaterialCategory.HARDWARE, "pc", 220.0, 0.0),
        MaterialRateInfo("hw_channel", "Channels", "چینل", MaterialCategory.HARDWARE, "pair", 850.0, 0.0),
        MaterialRateInfo("hw_handle", "Handle", "ہینڈل", MaterialCategory.HARDWARE, "pc", 180.0, 0.0),
        MaterialRateInfo("hw_lock", "Lock", "تالا", MaterialCategory.HARDWARE, "pc", 450.0, 0.0),
        MaterialRateInfo("hw_mirror_clip", "Clips", "کلپس", MaterialCategory.HARDWARE, "pc", 45.0, 0.0),
        MaterialRateInfo("hw_screws", "Screws", "اسکرو", MaterialCategory.HARDWARE, "pack", 350.0, 0.0),
        MaterialRateInfo("hw_glue", "Glue", "گلو", MaterialCategory.HARDWARE, "pack", 500.0, 0.0),
        MaterialRateInfo("edge_pvc_2mm", "PVC Edge 2mm", "ایج بینڈنگ", MaterialCategory.EDGE_BANDING, "rft", 28.0, 2.0),
        MaterialRateInfo("finish_polish", "Polish", "پالش", MaterialCategory.FINISHING, "sqft", 140.0, 0.0)
    ).associateBy { it.id }

    @Test
    fun createCustomStarterModes_generateExpectedPartsAndCost() {
        val box = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)
        assertEquals(ProductType.CUSTOM, box.productType)
        assertTrue(box.spec is ProductSpec.CustomSpec)
        assertEquals(7, box.parts.size)

        val bench = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.WORKBENCH)
        assertEquals(9, bench.parts.size)

        val blank = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BLANK)
        assertTrue(blank.parts.isEmpty())

        val sheetRule = defaultRules.first()
        val cut = CuttingOptimizer.optimize(box.parts, defaultRates, sheetRule)
        val cost = CostCalculator.calculate(box, defaultRates, cut)
        assertTrue(cost.finalTotal > 0.0)
    }

    @Test
    fun convertAlmariToFreeDesign_preservesPartsAndSupportsUndo() {
        val almari = DesignTemplateGenerator.createDefaultAlmari()
        val history = DesignHistoryManager(almari)

        val converted = FreeDesignEngine.convertToFreeDesign(almari, defaultRules)
        history.commit(converted)

        assertEquals(ProductType.CUSTOM, converted.productType)
        assertTrue(converted.spec is ProductSpec.CustomSpec)
        assertEquals(almari.parts.size, converted.parts.size)

        val restored = history.undo()
        assertNotNull(restored)
        assertEquals(ProductType.ALMARI, restored?.productType)
    }

    @Test
    fun addPresetsAndHardware_updatesHardwareCountsAccurately() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)

        val (doorRes, doorId) = FreeDesignEngine.addPartFromPreset(design, FreePartPreset.DOOR_HINGED, defaultRules)
        assertTrue(doorRes is ResizeOutcome.Success)
        assertNotNull(doorId)
        design = (doorRes as ResizeOutcome.Success).updatedDesign

        val (drawerRes, _) = FreeDesignEngine.addPartFromPreset(design, FreePartPreset.DRAWER, defaultRules)
        assertTrue(drawerRes is ResizeOutcome.Success)
        design = (drawerRes as ResizeOutcome.Success).updatedDesign

        val (glassRes, _) = FreeDesignEngine.addPartFromPreset(design, FreePartPreset.GLASS_PANEL, defaultRules)
        assertTrue(glassRes is ResizeOutcome.Success)
        design = (glassRes as ResizeOutcome.Success).updatedDesign

        assertTrue(design.hardwareItems.any { it.type == HardwareType.HINGE && it.quantity >= 3 })
        assertTrue(design.hardwareItems.any { it.type == HardwareType.DRAWER_CHANNEL && it.quantity == 1 })
        assertTrue(design.hardwareItems.any { it.type == HardwareType.MIRROR_CLIP && it.quantity == 4 })
    }

    @Test
    fun snapFloorOnTopAndMirrorX_alignsCoordinatesExactly() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BLANK)
        val (legRes, legId) = FreeDesignEngine.addPartFromPreset(design, FreePartPreset.LEG_POST, defaultRules)
        design = (legRes as ResizeOutcome.Success).updatedDesign
        requireNotNull(legId)

        // Move leg off-center and above floor, then snap to floor
        val moved = FreeDesignEngine.updatePartGeometry(
            design, legId, xMm = -400.0, yMm = 600.0, zMm = 150.0, rules = defaultRules
        ) as ResizeOutcome.Success
        design = moved.updatedDesign

        val floored = FreeDesignEngine.snapPart(design, legId, SnapTarget.FLOOR, defaultRules) as ResizeOutcome.Success
        design = floored.updatedDesign
        val leg = design.parts.first { it.id == legId }
        val legBox = FreeDesignEngine.resolveBoundingDimsMm(leg)
        assertEquals(legBox.heightY / 2.0, leg.positionMm.y, 0.01)

        // Mirror leg across X = 0
        val (mirRes, mirId) = FreeDesignEngine.mirrorPartX(design, legId, defaultRules)
        design = (mirRes as ResizeOutcome.Success).updatedDesign
        val mirrored = design.parts.first { it.id == mirId }
        assertTrue(abs(mirrored.positionMm.x - 400.0) < 0.01)

        // Add shelf and snap ON_TOP of leg
        val (shelfRes, shelfId) = FreeDesignEngine.addPartFromPreset(design, FreePartPreset.SHELF_BOARD, defaultRules)
        design = (shelfRes as ResizeOutcome.Success).updatedDesign
        requireNotNull(shelfId)
        val onTop = FreeDesignEngine.snapPart(design, shelfId, SnapTarget.ON_TOP_NEIGHBOR, defaultRules) as ResizeOutcome.Success
        val shelf = onTop.updatedDesign.parts.first { it.id == shelfId }
        val shelfBox = FreeDesignEngine.resolveBoundingDimsMm(shelf)
        assertEquals(legBox.heightY + shelfBox.heightY / 2.0, shelf.positionMm.y, 0.01)
    }

    @Test
    fun lockPart_blocksEditAndDeleteUntilUnlocked_andJsonRoundTrips() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)
        val targetId = design.parts.first().id

        design = FreeDesignEngine.togglePartLock(design, targetId)
        val blockedMove = FreeDesignEngine.nudgePartPosition(design, targetId, dxMm = 25.4, rules = defaultRules)
        assertTrue(blockedMove is ResizeOutcome.Blocked)
        assertTrue((blockedMove as ResizeOutcome.Blocked).reason is ResizeBlockedReason.PartIsLocked)

        val blockedDelete = FreeDesignEngine.removePart(design, targetId, defaultRules)
        assertTrue(blockedDelete is ResizeOutcome.Blocked)

        // Unlock and verify delete succeeds
        design = FreeDesignEngine.togglePartLock(design, targetId)
        val deleted = FreeDesignEngine.removePart(design, targetId, defaultRules)
        assertTrue(deleted is ResizeOutcome.Success)
        val updated = (deleted as ResizeOutcome.Success).updatedDesign
        assertFalse(updated.parts.any { it.id == targetId })

        // Verify kotlinx.serialization round-trip for CustomSpec
        val json = AppJson.encodeToString(updated)
        val decoded = AppJson.decodeFromString<DesignModel>(json)
        assertEquals(updated.parts.size, decoded.parts.size)
        assertTrue(decoded.spec is ProductSpec.CustomSpec)
    }

    @Test
    fun presetsForProduct_filtersPartsByProductType_andPreservesSourceTypeOnConversion() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val convertedTable = FreeDesignEngine.convertToFreeDesign(table, defaultRules)
        assertEquals(ProductType.TABLE, FreeDesignEngine.resolveEffectiveProductType(convertedTable))

        val tablePresets = FreeDesignEngine.presetsForProduct(FreeDesignEngine.resolveEffectiveProductType(convertedTable))
        assertTrue(FreePartPreset.TABLE_TOP in tablePresets)
        assertTrue(FreePartPreset.LEG_POST in tablePresets)
        assertFalse(FreePartPreset.HANGER_ROD in tablePresets)
        assertFalse(FreePartPreset.HEADBOARD_PANEL in tablePresets)

        val almariPresets = FreeDesignEngine.presetsForProduct(ProductType.ALMARI)
        assertTrue(FreePartPreset.HANGER_ROD in almariPresets)
        assertFalse(FreePartPreset.TABLE_TOP in almariPresets)
        assertFalse(FreePartPreset.GRILL_BAR in almariPresets)
    }

    @Test
    fun resizePartByBoundingBox_updatesPartDimensionsAndCenterCleanly() {
        var design = FreeDesignEngine.createDefaultCustomDesign(starterMode = CustomStarterMode.BOX_FRAME)
        val shelf = design.parts.first { it.role == PartRole.SHELF }
        val beforeBox = FreeDesignEngine.resolveBoundingDimsMm(shelf)

        val extraW = 120.0
        val newBoxW = beforeBox.widthX + extraW
        val newCenterX = shelf.positionMm.x + extraW / 2.0 // right edge dragged, left edge anchored

        val outcome = FreeDesignEngine.resizePartByBoundingBox(
            design = design,
            partId = shelf.id,
            newBoxWidthX = newBoxW,
            newBoxHeightY = beforeBox.heightY,
            newBoxDepthZ = beforeBox.depthZ,
            newCenterX = newCenterX,
            newCenterY = shelf.positionMm.y,
            newCenterZ = shelf.positionMm.z,
            rules = defaultRules
        )
        assertTrue(outcome is ResizeOutcome.Success)
        design = (outcome as ResizeOutcome.Success).updatedDesign
        val updatedShelf = design.parts.first { it.id == shelf.id }
        val afterBox = FreeDesignEngine.resolveBoundingDimsMm(updatedShelf)
        assertEquals(newBoxW, afterBox.widthX, 0.5)
        // Left edge remains anchored
        val beforeMinX = shelf.positionMm.x - beforeBox.widthX / 2.0
        val afterMinX = updatedShelf.positionMm.x - afterBox.widthX / 2.0
        assertEquals(beforeMinX, afterMinX, 0.5)
    }
}

