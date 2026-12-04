package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.Phase2ResizeEngine
import com.bilal.woodworks.domain.resize.SmartResizeEngine
import com.bilal.woodworks.domain.templates.Phase2TemplateGenerators
import org.junit.Assert.*
import org.junit.Test

class Phase2TemplatesAndResizeTest {

    private val defaultRules = listOf(
        ShopRule(
            id = "rule_sheet",
            materialCategory = MaterialCategory.SHEET,
            thicknessMm = 19.0,
            maxDoorWidthMm = 600.0,
            maxShelfSpanMm = 900.0,
            minCompartmentWidthMm = 250.0,
            minPanelHeightMm = 180.0
        )
    )

    @Test
    fun `kitchen unit resize keeps locked unit fixed and syncs remaining width`() {
        val kitchen = Phase2TemplateGenerators.createDefaultKitchenCabinet(
            widthMm = 2400.0,
            heightMm = 860.0,
            depthMm = 600.0,
            thicknessMm = 20.0
        )
        val locked = Phase2ResizeEngine.toggleKitchenUnitLock(kitchen, "ku_2")
        val lockedWidth = (locked.spec as ProductSpec.KitchenCabinetSpec).units[1].widthMm

        val outcome = Phase2ResizeEngine.resizeKitchenUnitWidth(locked, "ku_1", 900.0, defaultRules)
        assertTrue(outcome is ResizeOutcome.Success)

        val updated = (outcome as ResizeOutcome.Success).updatedDesign
        val spec = updated.spec as ProductSpec.KitchenCabinetSpec
        assertEquals(900.0, spec.units[0].widthMm, 0.01)
        assertEquals(lockedWidth, spec.units[1].widthMm, 0.01)

        val totalSum = spec.units.sumOf { it.widthMm } + (spec.units.size + 1) * spec.primaryThicknessMm
        assertEquals(2400.0, totalSum, 0.01)

        // Dependent shelf in ku_1 must match 900mm width
        val ku1Shelf = updated.parts.first { it.id == "ku_1_shelf_1" }
        assertEquals(900.0, ku1Shelf.lengthMm, 0.01)
    }

    @Test
    fun `shelf rack column and row lock sync and back panel toggle work correctly`() {
        val rack = Phase2TemplateGenerators.createDefaultShelfRack(
            widthMm = 1280.0,
            heightMm = 1900.0,
            depthMm = 350.0,
            thicknessMm = 20.0
        )
        // Lock Col 1 and Row 1
        val lockedOutcome = Phase2ResizeEngine.updateRackGrid(
            design = rack,
            toggleLockColIdx = 1,
            toggleLockRowIdx = 1,
            hasBackPanel = false,
            rules = defaultRules
        )
        assertTrue(lockedOutcome is ResizeOutcome.Success)
        val lockedDesign = (lockedOutcome as ResizeOutcome.Success).updatedDesign
        assertFalse(lockedDesign.parts.any { it.id == "rack_back" })

        val lockedSpec = lockedDesign.spec as ProductSpec.ShelfRackSpec
        val lockedCol1W = lockedSpec.columnWidthsMm[1]
        val lockedRow1H = lockedSpec.rowHeightsMm[1]

        // Resize Col 0 to 500mm -> Col 1 stays fixed, Col 2 absorbs remainder
        val colRes = Phase2ResizeEngine.resizeRackColumnWidth(lockedDesign, 0, 500.0, defaultRules)
        assertTrue(colRes is ResizeOutcome.Success)
        val colSpec = (colRes as ResizeOutcome.Success).updatedDesign.spec as ProductSpec.ShelfRackSpec
        assertEquals(500.0, colSpec.columnWidthsMm[0], 0.01)
        assertEquals(lockedCol1W, colSpec.columnWidthsMm[1], 0.01)
        val colTotal = colSpec.columnWidthsMm.sum() + (colSpec.columnWidthsMm.size + 1) * colSpec.primaryThicknessMm
        assertEquals(1280.0, colTotal, 0.01)

        // Resize Row 0 to 300mm -> Row 1 stays fixed, Rows 2 & 3 share remainder
        val rowRes = Phase2ResizeEngine.resizeRackRowHeight(colRes.updatedDesign, 0, 300.0, defaultRules)
        assertTrue(rowRes is ResizeOutcome.Success)
        val rowSpec = (rowRes as ResizeOutcome.Success).updatedDesign.spec as ProductSpec.ShelfRackSpec
        assertEquals(300.0, rowSpec.rowHeightsMm[0], 0.01)
        assertEquals(lockedRow1H, rowSpec.rowHeightsMm[1], 0.01)
        assertEquals(rowSpec.rowHeightsMm[2], rowSpec.rowHeightsMm[3], 0.01)
        val rowTotal = rowSpec.rowHeightsMm.sum() + (rowSpec.rowHeightsMm.size + 1) * rowSpec.primaryThicknessMm
        assertEquals(1900.0, rowTotal, 0.01)
    }

    @Test
    fun `window pane resize syncs unlocked panes and updates grill hardware`() {
        val window = Phase2TemplateGenerators.createDefaultWindow(widthMm = 1524.0, heightMm = 1219.2)
        val addPaneRes = Phase2ResizeEngine.updateWindowConfig(window, addPane = true, rules = defaultRules)
        assertTrue(addPaneRes is ResizeOutcome.Success)
        val threePaneWin = (addPaneRes as ResizeOutcome.Success).updatedDesign

        val spec3 = threePaneWin.spec as ProductSpec.WindowFrameSpec
        assertEquals(3, spec3.paneWidthsMm.size)
        // 3 panes * (glass + jali) = 6 shutters -> 12 hinges
        val hinges = threePaneWin.hardwareItems.first { it.type == HardwareType.HINGE }
        assertEquals(12, hinges.quantity)

        val resizePane = Phase2ResizeEngine.resizeWindowPaneWidth(threePaneWin, 0, 500.0, defaultRules)
        assertTrue(resizePane is ResizeOutcome.Success)
        val updatedSpec = (resizePane as ResizeOutcome.Success).updatedDesign.spec as ProductSpec.WindowFrameSpec
        assertEquals(500.0, updatedSpec.paneWidthsMm[0], 0.01)
        assertEquals(updatedSpec.paneWidthsMm[1], updatedSpec.paneWidthsMm[2], 0.01)
    }

    @Test
    fun `bed preset and drawers update dimensions slats and hardware channels`() {
        val bed = Phase2TemplateGenerators.createDefaultBed()
        val res = Phase2ResizeEngine.updateBedConfig(
            design = bed,
            preset = BedSizePreset.QUEEN,
            slatsCount = 14,
            storageDrawersCount = 4,
            rules = defaultRules
        )
        assertTrue(res is ResizeOutcome.Success)
        val updated = (res as ResizeOutcome.Success).updatedDesign
        val spec = updated.spec as ProductSpec.BedSpec

        assertEquals(1524.0, spec.overallWidthMm, 0.01)
        assertEquals(2032.0, spec.overallDepthMm, 0.01)
        assertEquals(14, updated.parts.count { it.role == PartRole.SLAT })
        assertEquals(4, updated.parts.count { it.role == PartRole.DRAWER_FRONT })

        val channels = updated.hardwareItems.first { it.type == HardwareType.DRAWER_CHANNEL }
        assertEquals(4, channels.quantity)
    }

    @Test
    fun `chair and stool resize overall cleanly via SmartResizeEngine`() {
        val chair = Phase2TemplateGenerators.createDefaultChair()
        val chairRes = SmartResizeEngine.resizeOverallDimensions(
            design = chair,
            newWidthMm = 500.0,
            newHeightMm = 960.0,
            newDepthMm = 480.0,
            newThicknessMm = 28.0,
            rules = defaultRules
        )
        assertTrue(chairRes is ResizeOutcome.Success)
        val updatedChair = (chairRes as ResizeOutcome.Success).updatedDesign
        val seat = updatedChair.parts.first { it.role == PartRole.SEAT }
        assertEquals(500.0, seat.lengthMm, 0.01)
        assertEquals(480.0, seat.widthMm, 0.01)

        val stool = Phase2TemplateGenerators.createDefaultStool()
        val stoolUpdate = Phase2ResizeEngine.updateStoolConfig(
            design = stool,
            seatShape = StoolSeatShape.ROUND,
            legCount = 3,
            hasSupportRails = false,
            rules = defaultRules
        )
        assertTrue(stoolUpdate is ResizeOutcome.Success)
        val updatedStool = (stoolUpdate as ResizeOutcome.Success).updatedDesign
        assertEquals(3, updatedStool.parts.count { it.role == PartRole.LEG })
        assertEquals(0, updatedStool.parts.count { it.role == PartRole.STRETCHER_RAIL })
    }
}
