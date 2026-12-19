package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.PartBoundsMm
import com.bilal.woodworks.domain.calc.SmartGuideAlignmentKind
import com.bilal.woodworks.domain.calc.SmartGuideAxis
import com.bilal.woodworks.domain.calc.SmartGuidesEngine
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.ResizeOutcome
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.ShopRule
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SmartGuidesEngineTest {

    private fun box(
        id: String,
        minX: Double,
        maxX: Double,
        minY: Double = 0.0,
        maxY: Double = 200.0,
        minZ: Double = 0.0,
        maxZ: Double = 200.0
    ): PartBoundsMm = PartBoundsMm(
        id = id,
        name = id,
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY,
        minZ = minZ,
        maxZ = maxZ
    )

    @Test
    fun computeMoveSmartGuides_snapsToNeighborEdgeAndCenter() {
        val neighbor = box("neighbor", minX = 100.0, maxX = 300.0, minY = 0.0, maxY = 200.0)
        // Moving box starts at minX=50..150, center=100; move +44mm -> rawMin=94 (within 14mm of neighbor.minX=100)
        val moving = box("moving", minX = 50.0, maxX = 150.0, minY = 250.0, maxY = 350.0)

        val res = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = listOf(neighbor),
            movingStartBoxMm = moving,
            rawDeltaXMm = 44.0,
            rawDeltaYMm = 0.0,
            rawDeltaZMm = 0.0,
            activeAxes = setOf(SmartGuideAxis.X),
            snapThresholdMm = 14.0
        )

        assertTrue(res.didSnap)
        assertEquals(50.0, res.snappedDeltaXMm, 0.01)
        assertEquals(100.0, res.snappedBoxMm.minX, 0.01)
        assertTrue(res.alignments.any { it.axis == SmartGuideAxis.X && it.kind == SmartGuideAlignmentKind.MIN_TO_MIN })

        // Now move +145mm -> rawCenter=245, rawMin=195; neighbor center is 200 -> rawCenter=195 vs 200 => snaps center-to-center (+100 delta)
        val resCenter = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = listOf(neighbor),
            movingStartBoxMm = moving,
            rawDeltaXMm = 94.0,
            rawDeltaYMm = 0.0,
            rawDeltaZMm = 0.0,
            activeAxes = setOf(SmartGuideAxis.X),
            snapThresholdMm = 14.0
        )
        assertTrue(resCenter.didSnap)
        assertEquals(200.0, resCenter.snappedBoxMm.centerX, 0.01)
        assertTrue(resCenter.alignments.any { it.kind == SmartGuideAlignmentKind.CENTER_TO_CENTER })
    }

    @Test
    fun computeMoveSmartGuides_snapsToEqualSpacingMidpointBetweenTwoNeighbors() {
        // Left part ends at X=100, Right part starts at X=500 -> clear span 400mm.
        // Moving box width = 100mm -> equal gap on both sides = (400 - 100) / 2 = 150mm (minX=250, maxX=350).
        val left = box("left", minX = 0.0, maxX = 100.0)
        val right = box("right", minX = 500.0, maxX = 600.0)
        val moving = box("mid", minX = 200.0, maxX = 300.0)

        // Move by +44mm -> rawMinX = 244 (6mm away from equal midpoint 250)
        val res = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = listOf(left, right),
            movingStartBoxMm = moving,
            rawDeltaXMm = 44.0,
            rawDeltaYMm = 0.0,
            rawDeltaZMm = 0.0,
            activeAxes = setOf(SmartGuideAxis.X),
            snapThresholdMm = 14.0
        )

        assertTrue(res.didSnap)
        assertEquals(250.0, res.snappedBoxMm.minX, 0.01)
        assertEquals(350.0, res.snappedBoxMm.maxX, 0.01)
        assertEquals(2, res.spacings.size)
        assertTrue(res.spacings.all { abs(it.gapMm - 150.0) < 0.5 && !it.isReferencePair })
    }

    @Test
    fun computeMoveSmartGuides_snapsToReferenceGapOfConsecutiveNeighbors() {
        // Pair A=[0, 100], B=[180, 280] establishes an 80mm gap.
        // Moving C (width 100) dragged near X = 280 + 80 = 360 (at rawMin=365) should snap to X=360!
        val partA = box("A", minX = 0.0, maxX = 100.0)
        val partB = box("B", minX = 180.0, maxX = 280.0)
        val movingC = box("C", minX = 300.0, maxX = 400.0)

        val res = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = listOf(partA, partB),
            movingStartBoxMm = movingC,
            rawDeltaXMm = 65.0, // rawMin = 365
            rawDeltaYMm = 0.0,
            rawDeltaZMm = 0.0,
            activeAxes = setOf(SmartGuideAxis.X),
            snapThresholdMm = 14.0
        )

        assertTrue(res.didSnap)
        assertEquals(360.0, res.snappedBoxMm.minX, 0.01)
        assertTrue(res.spacings.any { it.isReferencePair && abs(it.gapMm - 80.0) < 0.5 })
        assertTrue(res.spacings.any { !it.isReferencePair && abs(it.gapMm - 80.0) < 0.5 })
    }

    @Test
    fun computeResizeSmartGuides_snapsDraggedFaceWhileKeepingOppositeAnchored() {
        val target = box("target", minX = 0.0, maxX = 500.0, minY = 0.0, maxY = 400.0)
        val startBox = box("resizing", minX = 100.0, maxX = 300.0, minY = 0.0, maxY = 250.0)
        // Dragging +X face near target.maxX = 500 (say rawMaxX = 493) and +Y face far from anything
        val rawBox = startBox.copy(maxX = 493.0, maxY = 310.0)

        val res = SmartGuidesEngine.computeResizeSmartGuides(
            stationaryParts = listOf(target),
            startBoxMm = startBox,
            rawBoxMm = rawBox,
            draggedMinX = false,
            draggedMaxX = true,
            draggedMinY = false,
            draggedMaxY = true,
            draggedMinZ = false,
            draggedMaxZ = false,
            snapThresholdMm = 14.0
        )

        assertTrue(res.didSnap)
        assertEquals(100.0, res.snappedBoxMm.minX, 0.01) // opposite face strictly anchored!
        assertEquals(500.0, res.snappedBoxMm.maxX, 0.01) // snapped to target maxX
        assertEquals(310.0, res.snappedBoxMm.maxY, 0.01)
        assertTrue(res.alignments.any { it.axis == SmartGuideAxis.X && abs(it.coordMm - 500.0) < 0.5 })
    }

    @Test
    fun computeResizeSmartGuides_uniformLockPreservesProportions() {
        val startBox = box("cube", minX = 0.0, maxX = 200.0, minY = 0.0, maxY = 100.0, minZ = 0.0, maxZ = 100.0)
        // Corner drag stretching X to ~300, Y to ~140, Z to ~160 -> uniform proportional lock keeps 2:1:1 ratio!
        val rawBox = startBox.copy(maxX = 300.0, maxY = 140.0, maxZ = 160.0)

        val res = SmartGuidesEngine.computeResizeSmartGuides(
            stationaryParts = emptyList(),
            startBoxMm = startBox,
            rawBoxMm = rawBox,
            draggedMinX = false,
            draggedMaxX = true,
            draggedMinY = false,
            draggedMaxY = true,
            draggedMinZ = false,
            draggedMaxZ = true,
            uniformProportional = true
        )

        val ratioXY = res.snappedBoxMm.widthX / res.snappedBoxMm.heightY
        val ratioXZ = res.snappedBoxMm.widthX / res.snappedBoxMm.depthZ
        assertEquals(2.0, ratioXY, 0.01)
        assertEquals(2.0, ratioXZ, 0.01)
        assertFalse(res.didSnap)
    }

    @Test
    fun multiSelectGroupResize_scalesGroupPreservingRelativeOffsets() {
        val rules = listOf(
            ShopRule("rule_sheet", MaterialCategory.SHEET, 18.0),
            ShopRule("rule_wood", MaterialCategory.SOLID_WOOD, 25.4)
        )
        val p1 = WoodPart(
            id = "p1", name = "Post L", groupId = "g", role = PartRole.SHELF,
            lengthMm = 100.0, widthMm = 200.0, thicknessMm = 100.0,
            positionMm = Vector3Mm(-150.0, 100.0, 0.0),
            rotationDeg = RotationDeg(),
            materialId = "sheet_plywood_18", materialCategory = MaterialCategory.SHEET
        )
        val p2 = WoodPart(
            id = "p2", name = "Post R", groupId = "g", role = PartRole.SHELF,
            lengthMm = 100.0, widthMm = 200.0, thicknessMm = 100.0,
            positionMm = Vector3Mm(150.0, 100.0, 0.0),
            rotationDeg = RotationDeg(),
            materialId = "sheet_plywood_18", materialCategory = MaterialCategory.SHEET
        )
        val design = DesignModel(
            id = "d_multi",
            title = "Multi",
            productType = ProductType.CUSTOM,
            spec = ProductSpec.CustomSpec(
                overallWidthMm = 1000.0, overallHeightMm = 1000.0, overallDepthMm = 600.0,
                primaryThicknessMm = 18.0, customParts = listOf(p1, p2), isScratchStudio = true
            ),
            parts = listOf(p1, p2),
            hardwareItems = emptyList()
        )
        val (center, dims) = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)!!
        // Total X span = [-200..200] = 400mm; Y = [0..200] = 200mm; Z = [-50..50] = 100mm
        assertEquals(400.0, dims.widthX, 0.1)
        assertEquals(200.0, dims.heightY, 0.1)

        // Anchor bottom Y=0 when height scales 2x (400mm -> newCenterY = 200mm)
        val newDims = FreeDesignEngine.BoundingBoxMm(widthX = 800.0, heightY = 400.0, depthZ = 100.0)
        val newCenter = Vector3Mm(center.x, 200.0, center.z)
        val outcome = FreeDesignEngine.scalePartsGroup(
            design = design,
            partIds = setOf("p1", "p2"),
            oldBoxCenter = center,
            oldBoxDims = dims,
            newBoxCenter = newCenter,
            newBoxDims = newDims,
            rules = rules
        ) as ResizeOutcome.Success

        val (_, scaledDims) = FreeDesignEngine.computeGroupBoundingBoxMm(outcome.updatedDesign.parts)!!
        assertEquals(800.0, scaledDims.widthX, 0.5)
        assertEquals(400.0, scaledDims.heightY, 0.5)
        assertEquals(100.0, scaledDims.depthZ, 0.5)
    }

    @Test
    fun computeMoveSmartGuides_withEmptyStationary_snapsToFloorOriginAndGridStep() {
        // Multi-selection where all parts are selected -> stationaryParts is empty
        val group = box("group", minX = 110.0, maxX = 310.0, minY = 8.0, maxY = 208.0, minZ = 10.0, maxZ = 210.0)

        // Move slightly down -> snaps to floor Y=0 and emits FLOOR_ZERO guide
        val floorRes = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = emptyList(),
            movingStartBoxMm = group,
            rawDeltaXMm = 0.0,
            rawDeltaYMm = -2.0, // rawMinY = 6mm within 14mm threshold
            rawDeltaZMm = -5.0, // rawMinZ = 5mm -> snaps to Z=0 origin
            activeAxes = setOf(SmartGuideAxis.Y, SmartGuideAxis.Z),
            snapThresholdMm = 14.0
        )
        assertTrue(floorRes.didSnap)
        assertEquals(0.0, floorRes.snappedBoxMm.minY, 0.01)
        assertEquals(0.0, floorRes.snappedBoxMm.minZ, 0.01)
        assertTrue(floorRes.alignments.any { it.kind == SmartGuideAlignmentKind.FLOOR_ZERO && it.axis == SmartGuideAxis.Y })
        assertTrue(floorRes.alignments.any { it.kind == SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO && it.axis == SmartGuideAxis.Z })

        // Far from origin with gridStepMm = 25.0 -> snaps X cleanly to nearest 25mm multiple
        val gridRes = SmartGuidesEngine.computeMoveSmartGuides(
            stationaryParts = emptyList(),
            movingStartBoxMm = group,
            rawDeltaXMm = 19.0, // rawMinX = 129 -> snaps to 125 (-4mm)
            rawDeltaYMm = 0.0,
            rawDeltaZMm = 0.0,
            activeAxes = setOf(SmartGuideAxis.X),
            snapThresholdMm = 14.0,
            gridStepMm = 25.0
        )
        assertTrue(gridRes.didSnap)
        assertEquals(125.0, gridRes.snappedBoxMm.minX, 0.01)
        assertEquals(325.0, gridRes.snappedBoxMm.maxX, 0.01)
    }

    @Test
    fun computeResizeSmartGuides_symmetricXZ_snapsToNeighborAndGrid() {
        val wall = box("wall", minX = 300.0, maxX = 320.0, minY = 0.0, maxY = 400.0)
        // Symmetric X scale centered at X=100: raw [ -92 .. 292 ] -> +X face 8mm from wall.minX=300
        val startBox = box("sel", minX = 0.0, maxX = 200.0, minY = 0.0, maxY = 200.0)
        val rawBox = box("sel", minX = -92.0, maxX = 292.0, minY = 0.0, maxY = 200.0)

        val res = SmartGuidesEngine.computeResizeSmartGuides(
            stationaryParts = listOf(wall),
            startBoxMm = startBox,
            rawBoxMm = rawBox,
            draggedMinX = true,
            draggedMaxX = true,
            draggedMinY = false,
            draggedMaxY = false,
            draggedMinZ = false,
            draggedMaxZ = false,
            snapThresholdMm = 14.0
        )

        assertTrue(res.didSnap)
        assertEquals(300.0, res.snappedBoxMm.maxX, 0.01)
        assertEquals(-100.0, res.snappedBoxMm.minX, 0.01) // symmetric around center X=100!
        assertEquals(100.0, res.snappedBoxMm.centerX, 0.01)
    }
}
