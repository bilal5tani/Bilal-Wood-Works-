package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class GroupTransformTest {

    private val defaultRules = listOf(
        ShopRule("rule_sheet", MaterialCategory.SHEET, 19.0),
        ShopRule("rule_wood", MaterialCategory.SOLID_WOOD, 25.4)
    )

    private fun makeTwoBlockDesign(): Pair<DesignModel, Pair<String, String>> {
        val partA = WoodPart(
            id = "part_a",
            name = "Block A",
            groupId = "grp",
            role = PartRole.SHELF,
            lengthMm = 400.0,
            widthMm = 200.0,
            thicknessMm = 20.0,
            positionMm = Vector3Mm(-150.0, 110.0, 0.0),
            rotationDeg = RotationDeg(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET
        )
        val partB = WoodPart(
            id = "part_b",
            name = "Block B",
            groupId = "grp",
            role = PartRole.SHELF,
            lengthMm = 400.0,
            widthMm = 200.0,
            thicknessMm = 20.0,
            positionMm = Vector3Mm(150.0, 210.0, 0.0),
            rotationDeg = RotationDeg(0.0, 0.0, 0.0),
            materialId = "sheet_plywood_19",
            materialCategory = MaterialCategory.SHEET
        )
        val spec = ProductSpec.CustomSpec(
            overallWidthMm = 1200.0,
            overallHeightMm = 1200.0,
            overallDepthMm = 600.0,
            primaryThicknessMm = 19.0,
            customParts = listOf(partA, partB),
            isScratchStudio = true
        )
        val design = DesignModel(
            id = "group_test_design",
            title = "Group Test",
            productType = ProductType.CUSTOM,
            spec = spec,
            parts = listOf(partA, partB),
            hardwareItems = emptyList()
        )
        return design to ("part_a" to "part_b")
    }

    @Test
    fun quatToEulerDeg_roundTripPreservesOrientation() {
        val angles = listOf(
            Triple(0.0, 0.0, 0.0),
            Triple(25.0, 40.0, -15.0),
            Triple(-35.0, 75.0, 50.0),
            Triple(10.0, -120.0, 30.0)
        )
        val probe = Triple(1.0, 2.0, -3.0)
        angles.forEach { (rx, ry, rz) ->
            val q1 = FreeDesignEngine.eulerDegToQuat(rx, ry, rz)
            val euler = FreeDesignEngine.quatToEulerDeg(q1)
            val q2 = FreeDesignEngine.eulerDegToQuat(euler.rx, euler.ry, euler.rz)
            val v1 = FreeDesignEngine.rotateVecByQuat(q1, probe.first, probe.second, probe.third)
            val v2 = FreeDesignEngine.rotateVecByQuat(q2, probe.first, probe.second, probe.third)
            assertEquals("X mismatch for ($rx, $ry, $rz)", v1.x, v2.x, 1e-4)
            assertEquals("Y mismatch for ($rx, $ry, $rz)", v1.y, v2.y, 1e-4)
            assertEquals("Z mismatch for ($rx, $ry, $rz)", v1.z, v2.z, 1e-4)
        }
    }

    @Test
    fun computeGroupBoundingBoxMm_computesUnionOfSelectedParts() {
        val (design, _) = makeTwoBlockDesign()
        val groupBox = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)
        assertNotNull(groupBox)
        val (center, dims) = groupBox!!
        // partA X=[-350, 50], Y=[10, 210], Z=[-10, 10]
        // partB X=[-50, 350], Y=[110, 310], Z=[-10, 10]
        assertEquals(0.0, center.x, 0.1)
        assertEquals(160.0, center.y, 0.1)
        assertEquals(0.0, center.z, 0.1)
        assertEquals(700.0, dims.widthX, 0.1)
        assertEquals(300.0, dims.heightY, 0.1)
        assertEquals(20.0, dims.depthZ, 0.1)
    }

    @Test
    fun movePartsGroup_preservesRelativeOffsetsAndClampsFloorUniformly() {
        val (design, ids) = makeTwoBlockDesign()
        val outcome = FreeDesignEngine.movePartsGroup(
            design = design,
            partIds = setOf(ids.first, ids.second),
            dxMm = 80.0,
            dyMm = -50.0, // minBottomY is 10mm, so safeDy should clamp to -10mm uniformly!
            dzMm = 45.0,
            rules = defaultRules
        )
        assertTrue(outcome is ResizeOutcome.Success)
        val updated = (outcome as ResizeOutcome.Success).updatedDesign
        val a = updated.parts.first { it.id == ids.first }
        val b = updated.parts.first { it.id == ids.second }

        assertEquals(-70.0, a.positionMm.x, 0.1)
        assertEquals(230.0, b.positionMm.x, 0.1)
        assertEquals(45.0, a.positionMm.z, 0.1)
        assertEquals(45.0, b.positionMm.z, 0.1)
        // Both shifted down by 10mm (preserving 100mm height gap between centers)
        assertEquals(100.0, a.positionMm.y, 0.1)
        assertEquals(200.0, b.positionMm.y, 0.1)
        assertEquals(100.0, b.positionMm.y - a.positionMm.y, 0.1)
    }

    @Test
    fun rotatePartsGroup_rotatesAroundGroupPivotAndUpdatesTilt() {
        val (design, ids) = makeTwoBlockDesign()
        // Pivot at (0, 160, 0). partA at (-150, 110, 0), partB at (150, 210, 0).
        // Rotating +90 deg around Y maps (dx, dz) -> (dz, -dx) or (-dz, dx) depending on sign convention,
        // and keeps distance from pivot & height unchanged while updating tilt.ry by ~90 deg.
        val outcome = FreeDesignEngine.rotatePartsGroup(
            design = design,
            partIds = setOf(ids.first, ids.second),
            axis = StudioArrayAxis.Y,
            deltaDeg = 90.0,
            pivotMm = Vector3Mm(0.0, 160.0, 0.0),
            rules = defaultRules
        )
        assertTrue(outcome is ResizeOutcome.Success)
        val updated = (outcome as ResizeOutcome.Success).updatedDesign
        val a = updated.parts.first { it.id == ids.first }
        val b = updated.parts.first { it.id == ids.second }

        assertEquals(0.0, a.positionMm.x, 0.5)
        assertEquals(0.0, b.positionMm.x, 0.5)
        assertEquals(300.0, abs(a.positionMm.z - b.positionMm.z), 0.5)
        assertEquals(90.0, abs(a.tiltRotationDeg.ry), 0.5)
        assertEquals(90.0, abs(b.tiltRotationDeg.ry), 0.5)
    }

    @Test
    fun scalePartsGroup_scalesSizesAndPositionsProportionally() {
        val (design, ids) = makeTwoBlockDesign()
        val (oldCenter, oldDims) = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)!!
        val newDims = oldDims.copy(widthX = oldDims.widthX * 2.0, heightY = oldDims.heightY * 1.5)
        val outcome = FreeDesignEngine.scalePartsGroup(
            design = design,
            partIds = setOf(ids.first, ids.second),
            oldBoxCenter = oldCenter,
            oldBoxDims = oldDims,
            newBoxCenter = oldCenter,
            newBoxDims = newDims,
            rules = defaultRules
        )
        assertTrue(outcome is ResizeOutcome.Success)
        val updated = (outcome as ResizeOutcome.Success).updatedDesign
        val a = updated.parts.first { it.id == ids.first }
        val b = updated.parts.first { it.id == ids.second }

        assertEquals(800.0, a.lengthMm, 0.5)
        assertEquals(300.0, a.widthMm, 0.5)
        assertEquals(-300.0, a.positionMm.x, 0.5)
        assertEquals(300.0, b.positionMm.x, 0.5)
    }

    @Test
    fun duplicateAndRemovePartsGroup_clonesAndDeletesMultipleParts() {
        val (design, ids) = makeTwoBlockDesign()
        val (dupOutcome, newIds) = FreeDesignEngine.duplicatePartsGroup(
            design = design,
            partIds = setOf(ids.first, ids.second),
            rules = defaultRules
        )
        assertTrue(dupOutcome is ResizeOutcome.Success)
        assertEquals(2, newIds.size)
        val afterDup = (dupOutcome as ResizeOutcome.Success).updatedDesign
        assertEquals(4, afterDup.parts.size)

        val delOutcome = FreeDesignEngine.removePartsGroup(
            design = afterDup,
            partIds = newIds,
            rules = defaultRules
        )
        assertTrue(delOutcome is ResizeOutcome.Success)
        val afterDel = (delOutcome as ResizeOutcome.Success).updatedDesign
        assertEquals(2, afterDel.parts.size)
        assertTrue(afterDel.parts.none { it.id in newIds })
    }

    @Test
    fun scalePartsGroup_preservesMemberTiltRotationAndScalesAlongRotatedAxes() {
        val (design, ids) = makeTwoBlockDesign()
        val (c0, _) = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)!!
        val rotOutcome = FreeDesignEngine.rotatePartsGroup(
            design = design,
            partIds = setOf(ids.first, ids.second),
            axis = StudioArrayAxis.Y,
            deltaDeg = 90.0,
            pivotMm = c0,
            rules = defaultRules
        ) as ResizeOutcome.Success
        val rotatedDesign = rotOutcome.updatedDesign
        val (rotCenter, rotDims) = FreeDesignEngine.computeGroupBoundingBoxMm(rotatedDesign.parts)!!

        // Now scale the 90°-rotated group 2x along world Z (which is now each block's local lengthMm!)
        val scaledDims = rotDims.copy(depthZ = rotDims.depthZ * 2.0)
        val scaleOutcome = FreeDesignEngine.scalePartsGroup(
            design = rotatedDesign,
            partIds = setOf(ids.first, ids.second),
            oldBoxCenter = rotCenter,
            oldBoxDims = rotDims,
            newBoxCenter = rotCenter,
            newBoxDims = scaledDims,
            rules = defaultRules
        ) as ResizeOutcome.Success

        val scaledA = scaleOutcome.updatedDesign.parts.first { it.id == ids.first }
        val scaledB = scaleOutcome.updatedDesign.parts.first { it.id == ids.second }
        assertEquals(90.0, abs(scaledA.tiltRotationDeg.ry), 0.5)
        assertEquals(90.0, abs(scaledB.tiltRotationDeg.ry), 0.5)
        assertEquals(800.0, scaledA.lengthMm, 0.5)
        assertEquals(800.0, scaledB.lengthMm, 0.5)
        assertEquals(20.0, scaledA.thicknessMm, 0.5)
        assertEquals(20.0, scaledB.thicknessMm, 0.5)
    }
}
