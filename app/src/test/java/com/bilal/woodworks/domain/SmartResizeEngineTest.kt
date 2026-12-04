package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.DesignHistoryManager
import com.bilal.woodworks.domain.resize.SmartResizeEngine
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import org.junit.Assert.*
import org.junit.Test

class SmartResizeEngineTest {

    private val defaultRules = listOf(
        ShopRule(
            id = "rule",
            materialCategory = MaterialCategory.SHEET,
            thicknessMm = 19.0,
            maxDoorWidthMm = 600.0,
            maxShelfSpanMm = 900.0,
            minCompartmentWidthMm = 250.0,
            minPanelHeightMm = 180.0
        )
    )

    @Test
    fun `resizing one compartment shares remaining width equally among unlocked while keeping locked fixed`() {
        val almari = DesignTemplateGenerator.createDefaultAlmari(
            widthMm = 1800.0,
            heightMm = 2100.0,
            depthMm = 600.0,
            thicknessMm = 20.0
        )
        // Lock comp_2
        val locked = SmartResizeEngine.toggleCompartmentLock(almari, "comp_2")
        val specBefore = locked.spec as ProductSpec.AlmariSpec
        val lockedWidthBefore = specBefore.compartments[1].widthMm

        // Resize comp_1 to 700mm; overall=1800, boards = 4*20 = 80, comp_2 stays locked
        val outcome = SmartResizeEngine.resizeCompartmentWidth(locked, "comp_1", 700.0, defaultRules)
        assertTrue(outcome is ResizeOutcome.Success)
        val updatedSpec = (outcome as ResizeOutcome.Success).updatedDesign.spec as ProductSpec.AlmariSpec

        assertEquals(700.0, updatedSpec.compartments[0].widthMm, 0.01)
        assertEquals(lockedWidthBefore, updatedSpec.compartments[1].widthMm, 0.01)

        val expectedComp3 = 1800.0 - 80.0 - 700.0 - lockedWidthBefore
        assertEquals(expectedComp3, updatedSpec.compartments[2].widthMm, 0.01)

        val totalSum = updatedSpec.compartments.sumOf { it.widthMm } + (updatedSpec.compartments.size + 1) * updatedSpec.primaryThicknessMm
        assertEquals(1800.0, totalSum, 0.01)
    }

    @Test
    fun `resizing compartment blocks when no unlocked compartment remains`() {
        var almari = DesignTemplateGenerator.createDefaultAlmari()
        almari = SmartResizeEngine.toggleCompartmentLock(almari, "comp_2")
        almari = SmartResizeEngine.toggleCompartmentLock(almari, "comp_3")

        val outcome = SmartResizeEngine.resizeCompartmentWidth(almari, "comp_1", 650.0, defaultRules)
        assertTrue(outcome is ResizeOutcome.Blocked)
        assertEquals(ResizeBlockedReason.NoUnlockedCompartment, (outcome as ResizeOutcome.Blocked).reason)
    }

    @Test
    fun `resizing compartment blocks when another unlocked drops below minimum width`() {
        val almari = DesignTemplateGenerator.createDefaultAlmari(widthMm = 1200.0, thicknessMm = 20.0)
        // boards = 80, inner = 1120. Resizing comp_1 to 800 leaves 320 for 2 unlocked -> 160 each (< 250 min)
        val outcome = SmartResizeEngine.resizeCompartmentWidth(almari, "comp_1", 800.0, defaultRules)
        assertTrue(outcome is ResizeOutcome.Blocked)
        assertTrue((outcome as ResizeOutcome.Blocked).reason is ResizeBlockedReason.BelowMinimumWidth)
    }

    @Test
    fun `one undo reverses entire compartment resize and syncs dependent parts`() {
        val initial = DesignTemplateGenerator.createDefaultAlmari(widthMm = 1800.0, thicknessMm = 20.0)
        val history = DesignHistoryManager(initial)

        val outcome = SmartResizeEngine.resizeCompartmentWidth(initial, "comp_1", 720.0, defaultRules)
        val updated = (outcome as ResizeOutcome.Success).updatedDesign
        history.commit(updated)

        val shelfAfterEdit = updated.parts.first { it.id == "comp_1_shelf_1" }
        assertEquals(720.0, shelfAfterEdit.lengthMm, 0.01)

        val undone = history.undo()
        assertNotNull(undone)
        val shelfAfterUndo = undone!!.parts.first { it.id == "comp_1_shelf_1" }
        assertEquals((1800.0 - 80.0) / 3.0, shelfAfterUndo.lengthMm, 0.01)
    }

    @Test
    fun `wide door triggers shop suggestion without auto-changing door count`() {
        val almari = DesignTemplateGenerator.createDefaultAlmari(widthMm = 2400.0, thicknessMm = 20.0)
        // Each compartment ~773mm -> door width > 600mm limit
        val outcome = SmartResizeEngine.resizeOverallDimensions(almari, 2400.0, 2100.0, 600.0, 20.0, defaultRules)
        assertTrue(outcome is ResizeOutcome.Success)
        val success = outcome as ResizeOutcome.Success
        assertTrue(success.suggestions.any { it.type == SuggestionType.DOOR_TOO_WIDE })
        // Must NOT auto-change door count without user approval
        val spec = success.updatedDesign.spec as ProductSpec.AlmariSpec
        assertTrue(spec.compartments.all { it.doorCount == 1 })
    }
}
