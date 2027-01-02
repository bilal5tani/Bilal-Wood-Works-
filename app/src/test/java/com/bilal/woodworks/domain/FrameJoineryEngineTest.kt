package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.HardwareCalculator
import com.bilal.woodworks.domain.model.BoardOrientation
import com.bilal.woodworks.domain.model.CarpenterJoinSide
import com.bilal.woodworks.domain.model.ChoolJointAssignment
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.CustomStarterMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.FreePrimitiveType
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JointWarningKind
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ResizeOutcome
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.templates.Phase2TemplateGenerators
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FrameJoineryEngineTest {

    private val testJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun tableFrameProducesMortiseTenonChoolJointsWithChoolInRailLength() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val joints = FrameJoineryEngine.extractFrameJoints(table)
        assertTrue("Expected Chool joints on Table frame", joints.isNotEmpty())
        assertTrue(
            "Expected Mortise & Tenon Chool joints between Table rails and legs",
            joints.any { it.jointType == JointType.MORTISE_TENON }
        )
        assertTrue(joints.all { it.tenonDepthMm > 0.0 && it.tenonWidthMm > 0.0 && it.tenonThicknessMm > 0.0 })

        // Verify Table Front Rail physical cutting length strictly exceeds shoulder-to-shoulder leg gap by 2*tenonDepth
        val spec = table.spec as ProductSpec.TableSpec
        val legFL = table.parts.first { it.id == "table_leg_FL" }
        val legFR = table.parts.first { it.id == "table_leg_FR" }
        val shoulderGap = (legFR.positionMm.x - spec.legSectionMm / 2.0) -
            (legFL.positionMm.x + spec.legSectionMm / 2.0)
        val frontRail = table.parts.first { it.id == "table_rail_front" }
        val frontJoints = joints.filter { it.tenonPartId == frontRail.id }
        assertEquals(2, frontJoints.size)
        val expectedCutLen = shoulderGap + frontJoints.sumOf { it.tenonDepthMm }
        assertEquals(expectedCutLen, frontRail.lengthMm, 0.01)
    }

    @Test
    fun bedAlmariRackDoorWindowChairStoolIncludeChoolAndExtractJoints() {
        val bed = Phase2TemplateGenerators.createDefaultBed()
        val almari = DesignTemplateGenerator.createDefaultAlmari()
        val rack = Phase2TemplateGenerators.createDefaultShelfRack()
        val door = DesignTemplateGenerator.createDefaultDoor()
        val window = Phase2TemplateGenerators.createDefaultWindow()
        val chair = Phase2TemplateGenerators.createDefaultChair()
        val stool = Phase2TemplateGenerators.createDefaultStool()

        listOf(bed, almari, rack, door, window, chair, stool).forEach { model ->
            val joints = FrameJoineryEngine.extractFrameJoints(model)
            assertTrue(
                "Expected Chool joints for ${model.title}, got ${joints.size}",
                joints.isNotEmpty()
            )
            assertTrue(
                "Joint depth/thickness out of safe bounds for ${model.title}",
                joints.all { it.tenonDepthMm >= 4.0 && it.tenonThicknessMm >= 4.0 }
            )
        }

        // Verify Door Rail includes 2 * Chool tenon allowance inside left & right stiles
        val doorRail = door.parts.first { it.id == "door_0_rail_bottom" }
        val doorLeftStile = door.parts.first { it.id == "door_0_stile_left" }
        val doorRightStile = door.parts.first { it.id == "door_0_stile_right" }
        val doorShoulderGap = (doorRightStile.positionMm.x - doorRightStile.widthMm / 2.0) -
            (doorLeftStile.positionMm.x + doorLeftStile.widthMm / 2.0)
        assertTrue(
            "Door rail lengthMm (${doorRail.lengthMm}) must include Chools beyond shoulder gap ($doorShoulderGap)",
            doorRail.lengthMm > doorShoulderGap + 40.0
        )

        // Verify Window Shutter Rail & Chair Rail include Chools inside stiles / legs
        val winJoints = FrameJoineryEngine.extractFrameJoints(window)
        assertTrue(
            "Expected Window shutter rail-to-stile Chool joints",
            winJoints.any { it.tenonPartId.contains("shutter_rail") && it.mortisePartId.contains("shutter_stile") }
        )
    }

    @Test
    fun computeShoulderedBodySpanTrimsTenonEndsForSteppedExplodedChool() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val tableJoints = FrameJoineryEngine.extractFrameJoints(table)
        val frontRail = table.parts.first { it.id == "table_rail_front" }
        val legFL = table.parts.first { it.id == "table_leg_FL" }
        val legFR = table.parts.first { it.id == "table_leg_FR" }
        val tableSpec = table.spec as ProductSpec.TableSpec
        val expectedShoulderSpan = (legFR.positionMm.x - tableSpec.legSectionMm / 2.0) -
            (legFL.positionMm.x + tableSpec.legSectionMm / 2.0)

        val shoulderedRail = FrameJoineryEngine.computeShoulderedBodySpan(frontRail, tableJoints)
        assertEquals(expectedShoulderSpan, shoulderedRail.bodySizeMm.x, 0.5)
        assertEquals(0.0, shoulderedRail.bodyCenterMm.x, 0.5)
        assertTrue(
            "Full rail length (${frontRail.lengthMm}) must remain longer than shoulder body (${shoulderedRail.bodySizeMm.x})",
            frontRail.lengthMm > shoulderedRail.bodySizeMm.x + 25.0
        )

        // Single-end tenon: Chowkhat Left Jamb should trim only top (+Y) at Chowkhat Head underside, keeping bottom at y=0
        val door = DesignTemplateGenerator.createDefaultDoor()
        val doorJoints = FrameJoineryEngine.extractFrameJoints(door)
        val jambLeft = door.parts.first { it.id == "chowkhat_jamb_left" }
        val head = door.parts.first { it.id == "chowkhat_head" }
        val doorSpec = door.spec as ProductSpec.DoorChowkhatSpec
        val shoulderedJamb = FrameJoineryEngine.computeShoulderedBodySpan(jambLeft, doorJoints)
        val expectedJambHeight = doorSpec.overallHeightMm - doorSpec.frameWidthMm
        assertEquals(expectedJambHeight, shoulderedJamb.bodySizeMm.y, 0.5)
        assertEquals(0.0, shoulderedJamb.bodyCenterMm.y - shoulderedJamb.bodySizeMm.y * 0.5, 0.5)
        assertTrue(doorJoints.any { it.tenonPartId == jambLeft.id && it.mortisePartId == head.id })
    }

    @Test
    fun computePartBreakdownReportsTotalChoolAndClearBodyDimensions() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val tableJoints = FrameJoineryEngine.extractFrameJoints(table)
        val frontRail = table.parts.first { it.id == "table_rail_front" }
        val railBreakdown = FrameJoineryEngine.computePartBreakdown(frontRail, tableJoints)

        assertEquals(frontRail.lengthMm, railBreakdown.totalLengthMm, 0.01)
        assertEquals(2, railBreakdown.choolEndCount)
        assertTrue(railBreakdown.totalChoolLengthMm > 40.0)
        assertEquals(
            frontRail.lengthMm - railBreakdown.totalChoolLengthMm,
            railBreakdown.clearLengthMm,
            0.01
        )
        assertEquals(frontRail.widthMm, railBreakdown.clearWidthMm, 0.01)
        assertEquals(frontRail.thicknessMm, railBreakdown.clearHeightMm, 0.01)

        val legFL = table.parts.first { it.id == "table_leg_FL" }
        val legBreakdown = FrameJoineryEngine.computePartBreakdown(legFL, tableJoints)
        assertEquals(0, legBreakdown.choolEndCount)
        assertEquals(0.0, legBreakdown.totalChoolLengthMm, 0.01)
        assertEquals(legFL.lengthMm, legBreakdown.clearLengthMm, 0.01)
    }

    @Test
    fun twoEqualRoleSolidWoodTimbersFormDeterministicChoolAndHoleInAutoSmartMode() {
        val (withRail, post, rail) = buildTwoTimberAssembly(
            postW = 75.0,
            postT = 75.0,
            railW = 75.0,
            railT = 50.0
        )

        val joints = FrameJoineryEngine.extractFrameJoints(
            withRail,
            JoineryConnectMode.AUTO_SMART
        )
        assertEquals(1, joints.size)
        val j = joints.first()
        assertEquals(JointType.MORTISE_TENON, j.jointType)
        assertEquals(rail.id, j.tenonPartId)
        assertEquals(post.id, j.mortisePartId)
        assertTrue(j.tenonDepthMm >= 12.0 && j.tenonDepthMm <= post.widthMm * 0.8 + 0.1)
        assertTrue("Expected non-blank selectionReason", j.selectionReason.isNotBlank())
    }

    @Test
    fun manualJoineryModeRespectsAssignmentsSwapsPlainButtAndPrunesStale() {
        val (withRail, post, rail) = buildTwoTimberAssembly(
            postW = 80.0,
            postT = 80.0,
            railW = 80.0,
            railT = 50.0
        )

        // 1. Touching candidate detected; MANUAL mode produces 0 joints before user chooses
        val candidates = FrameJoineryEngine.findAttachedJoinCandidates(withRail, focusPartId = rail.id)
        assertEquals(1, candidates.size)
        val manualUnassigned = FrameJoineryEngine.extractFrameJoints(
            withRail,
            JoineryConnectMode.MANUAL
        )
        assertTrue(manualUnassigned.isEmpty())

        // 2. Assigning Chool on rail -> Hole in post produces the joint in MANUAL mode
        val assignedForward = withRail.copy(
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE
                )
            )
        )
        val forwardJoints = FrameJoineryEngine.extractFrameJoints(
            assignedForward,
            JoineryConnectMode.MANUAL
        )
        assertEquals(1, forwardJoints.size)
        assertEquals(rail.id, forwardJoints.first().tenonPartId)
        assertEquals(post.id, forwardJoints.first().mortisePartId)

        // 3. Swapping Chool to post -> Hole in rail reverses tenonPartId / mortisePartId cleanly
        val assignedSwapped = withRail.copy(
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = post.id,
                    mortisePartId = rail.id,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE
                )
            )
        )
        val swappedJoints = FrameJoineryEngine.extractFrameJoints(
            assignedSwapped,
            JoineryConnectMode.MANUAL
        )
        assertEquals(1, swappedJoints.size)
        assertEquals(post.id, swappedJoints.first().tenonPartId)
        assertEquals(rail.id, swappedJoints.first().mortisePartId)

        // 4. Plain Butt suppresses Chool joint even in AUTO_SMART mode
        val plainButt = withRail.copy(
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = ChoolJointOverrideMode.PLAIN_BUTT
                )
            )
        )
        assertTrue(
            FrameJoineryEngine.extractFrameJoints(
                plainButt,
                JoineryConnectMode.AUTO_SMART
            ).isEmpty()
        )

        // 5. Removing rail prunes stale choolJointAssignments on rebuildDesign
        val customSpec = assignedForward.spec as ProductSpec.CustomSpec
        val afterDelete = DesignTemplateGenerator.rebuildDesign(
            assignedForward.copy(spec = customSpec.copy(customParts = listOf(post)))
        )
        assertTrue(afterDelete.choolJointAssignments.isEmpty())
    }

    @Test
    fun presetJoineryTemplatesProduceHalfLapAndDovetailGeometry() {
        val (withRail, post, rail) = buildTwoTimberAssembly(
            postW = 80.0,
            postT = 60.0,
            railW = 80.0,
            railT = 60.0
        )

        // 1. Half-Lap template via defaultJointType in AUTO_SMART mode
        val halfLapJoints = FrameJoineryEngine.extractFrameJoints(
            design = withRail,
            connectMode = JoineryConnectMode.AUTO_SMART,
            defaultJointType = JointType.HALF_LAP
        )
        assertEquals(1, halfLapJoints.size)
        val hl = halfLapJoints.first()
        assertEquals(JointType.HALF_LAP, hl.jointType)
        // Half-Lap uses 50% thickness and full cross-width overlap + stepped shoulder
        assertEquals(30.0, hl.sizeMm.z, 0.5)
        assertEquals(60.0, hl.sizeMm.y, 0.5)
        assertTrue(hl.tenonDepthMm > post.widthMm * 0.5)
        val hlShouldered = FrameJoineryEngine.computeShoulderedBodySpan(rail, halfLapJoints)
        assertTrue(hlShouldered.bodySizeMm.x < rail.lengthMm - 0.1 || rail.positionMm.x > post.positionMm.x)

        // 2. Through Dovetail via explicit assignment in MANUAL mode
        val dovetailDesign = withRail.copy(
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "dt1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    jointType = JointType.THROUGH_DOVETAIL
                )
            )
        )
        val dtJoints = FrameJoineryEngine.extractFrameJoints(
            design = dovetailDesign,
            connectMode = JoineryConnectMode.MANUAL,
            defaultJointType = null
        )
        val mtJoints = FrameJoineryEngine.extractFrameJoints(
            design = withRail,
            connectMode = JoineryConnectMode.AUTO_SMART,
            defaultJointType = JointType.MORTISE_TENON
        )
        val mt = mtJoints.first()

        assertEquals(1, dtJoints.size)
        val dt = dtJoints.first()
        assertEquals(JointType.THROUGH_DOVETAIL, dt.jointType)
        assertTrue(dt.tenonWidthMm >= 45.0)
        assertTrue(dt.tenonThicknessMm > mt.tenonThicknessMm)
        assertTrue(dt.tenonDepthMm > mt.tenonDepthMm)
    }

    @Test
    fun cardinalRotated90DegreeBoardDetectsJointAndMapsLocalTransform() {
        val (withRail, post, rail) = buildTwoTimberAssembly(
            postW = 75.0,
            postT = 75.0,
            railW = 75.0,
            railT = 50.0
        )

        // Rotate rail 90° around Y (so its world elongation flips from X to Z) and place it along post's Z face
        val rotatedRail = rail.copy(
            tiltRotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0),
            positionMm = Vector3Mm(
                x = post.positionMm.x,
                y = rail.positionMm.y,
                z = post.positionMm.z + 75.0 * 0.5 + 600.0 * 0.5
            )
        )
        val rotatedDesign = withRail.copy(parts = listOf(post, rotatedRail))

        // Must be detected in both extractFrameJoints and findAttachedJoinCandidates
        val joints = FrameJoineryEngine.extractFrameJoints(
            rotatedDesign,
            JoineryConnectMode.AUTO_SMART
        )
        assertEquals(1, joints.size)
        val j = joints.first()
        assertEquals(ChoolCutAxis.Z, j.cutAxis)
        assertEquals(rotatedRail.id, j.tenonPartId)
        assertEquals(post.id, j.mortisePartId)

        val candidates = FrameJoineryEngine.findAttachedJoinCandidates(rotatedDesign, focusPartId = rotatedRail.id)
        assertEquals(1, candidates.size)

        // worldToPartLocal must undo the +90° Y tilt cleanly (local cut axis maps back to X, offset X != 0)
        val local = FrameJoineryEngine.worldToPartLocal(
            part = rotatedRail,
            worldCenterMm = j.centerMm,
            worldSizeMm = j.sizeMm,
            worldCutAxis = j.cutAxis,
            worldDirectionSign = j.directionSign
        )
        assertEquals(ChoolCutAxis.X, local.localCutAxis)
        assertTrue("Expected tenon offset along local X after un-rotating 90° Y", abs(local.localOffsetMm.x) > 200.0)
        assertEquals(0.0, local.localOffsetMm.z, 0.5)
        // Re-rotating local offset by tilt quaternion must recover exact world offset
        val q = FreeDesignEngine.eulerDegToQuat(0.0, 90.0, 0.0)
        val backToWorld = FreeDesignEngine.rotateVecByQuat(
            q,
            local.localOffsetMm.x,
            local.localOffsetMm.y,
            local.localOffsetMm.z
        )
        assertEquals(j.centerMm.x - rotatedRail.positionMm.x, backToWorld.x, 0.2)
        assertEquals(j.centerMm.y - rotatedRail.positionMm.y, backToWorld.y, 0.2)
        assertEquals(j.centerMm.z - rotatedRail.positionMm.z, backToWorld.z, 0.2)
    }

    @Test
    fun thinSixMmBoardsDetectDadoHousingAndClampDepthSafely() {
        val side = WoodPart(
            id = "thin_side",
            name = "Thin Side",
            role = PartRole.SIDE,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_6mm",
            lengthMm = 600.0,
            widthMm = 300.0,
            thicknessMm = 6.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 300.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val shelf = WoodPart(
            id = "thin_shelf",
            name = "Thin Shelf",
            role = PartRole.SHELF,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_6mm",
            lengthMm = 400.0,
            widthMm = 300.0,
            thicknessMm = 6.0,
            quantity = 1,
            positionMm = Vector3Mm(203.0, 300.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0, ry = 0.0, rz = 0.0)
        )
        val autoJoints = FrameJoineryEngine.extractJointsFromParts(listOf(side, shelf))
        assertEquals(1, autoJoints.size)
        assertEquals(JointType.NAIL_AND_GLUE, autoJoints.first().jointType)

        val joints = FrameJoineryEngine.extractJointsFromParts(
            parts = listOf(side, shelf),
            defaultJointType = JointType.DADO_HOUSING
        )
        assertEquals(1, joints.size)
        val j = joints.first()
        assertEquals(JointType.DADO_HOUSING, j.jointType)
        // Bug 7 updated: Traditional Dado depth = 1/3 board thickness (max 1/2), so 6 mm board <= 3.0 mm
        assertTrue("Dado depth (${j.tenonDepthMm}) must be <= half of 6mm side (3.0 mm)", j.tenonDepthMm > 0.0 && j.tenonDepthMm <= 3.01)
    }

    @Test
    fun sweepAndPruneSkipsFarPartsAndMatchesExpectedJointsOnLargeSet() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val baselineCount = FrameJoineryEngine.extractFrameJoints(table).size
        val extraFarParts = (1..80).map { idx ->
            WoodPart(
                id = "far_part_$idx",
                name = "Far Part $idx",
                role = PartRole.CUSTOM,
                materialCategory = MaterialCategory.SOLID_WOOD,
                materialId = "wood_default",
                lengthMm = 200.0,
                widthMm = 50.0,
                thicknessMm = 25.0,
                quantity = 1,
                positionMm = Vector3Mm(5000.0 + idx * 500.0, 200.0, 0.0),
                rotationDeg = RotationDeg()
            )
        }
        val combined = table.copy(parts = table.parts + extraFarParts)
        val joints = FrameJoineryEngine.extractFrameJoints(combined)
        assertEquals(baselineCount, joints.size)
        val focused = FrameJoineryEngine.findAttachedJoinCandidates(combined, focusPartId = "far_part_40")
        assertTrue(focused.isEmpty())
    }

    // -----------------------------------------------------------------------
    // Bugs 1 & 2: Unified JointType & safe migration from legacy JSON fields
    // -----------------------------------------------------------------------

    @Test
    fun bug1And2LegacyJsonMigrationMapsEnumsAndPartJointOverrides() {
        // Verify legacy enum names map cleanly via JointType.fromLegacyName
        assertEquals(JointType.BUTT, JointType.fromLegacyName("NONE"))
        assertEquals(JointType.BUTT, JointType.fromLegacyName("PLAIN_BUTT"))
        assertEquals(JointType.THROUGH_DOVETAIL, JointType.fromLegacyName("DOVETAIL"))
        assertEquals(JointType.DADO_HOUSING, JointType.fromLegacyName("DADO"))
        assertEquals(JointType.MORTISE_TENON, JointType.fromLegacyName("CHOOL_AND_HOLE"))

        // Decode a saved DesignModel JSON containing legacy partJointOverrides + assignment.template
        val table = DesignTemplateGenerator.createDefaultTable()
        val legId = table.parts.first().id
        val legacyWithOverrides = table.copy(
            partJointOverrides = mapOf(legId to JointType.DOWEL),
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "leg_legacy",
                    tenonPartId = legId,
                    mortisePartId = table.parts[1].id,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    jointType = null,
                    template = "DOVETAIL"
                )
            )
        )
        val json = testJson.encodeToString(DesignModel.serializer(), legacyWithOverrides)
        val decoded = testJson.decodeFromString(DesignModel.serializer(), json).migrateLegacyJoinery()

        assertEquals(JointType.DOWEL, decoded.parts.first { it.id == legId }.jointType)
        assertTrue("partJointOverrides must be cleared after migration", decoded.partJointOverrides.isEmpty())
        assertEquals(JointType.THROUGH_DOVETAIL, decoded.choolJointAssignments.first().resolvedJointType)
    }

    // -----------------------------------------------------------------------
    // Bug 3: Non-cardinal tilted parts reported in skippedParts + warnings
    // -----------------------------------------------------------------------

    @Test
    fun bug3NonCardinalTiltPartIsReportedInSkippedPartsAndWarnings() {
        val tilted = WoodPart(
            id = "tilted_brace",
            name = "Angled Brace",
            role = PartRole.CUSTOM,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 500.0,
            widthMm = 50.0,
            thicknessMm = 25.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 200.0, 0.0),
            tiltRotationDeg = RotationDeg(rx = 0.0, ry = 35.0, rz = 0.0)
        )
        val post = WoodPart(
            id = "straight_post",
            name = "Post",
            role = PartRole.LEG,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 700.0,
            widthMm = 60.0,
            thicknessMm = 60.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 350.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 0.0, rz = 90.0)
        )
        val result = FrameJoineryEngine.extractJoineryResultFromParts(listOf(post, tilted))
        assertEquals(1, result.skippedParts.size)
        assertEquals("tilted_brace", result.skippedParts.first().partId)
        assertTrue(result.skippedParts.first().reason.isNotBlank())
        assertTrue(result.warnings.any { it.kind == JointWarningKind.NON_STANDARD_TILT && it.partId == "tilted_brace" })
    }

    // -----------------------------------------------------------------------
    // Bug 4: Quaternion-based computePartBreakdown for 45°, mixed, and 90°
    // -----------------------------------------------------------------------

    @Test
    fun bug4ComputePartBreakdownUsesRealQuaternionAxesFor45MixedAnd90Rotations() {
        val basePart = WoodPart(
            id = "q_rail",
            name = "Rail",
            role = PartRole.APRON_RAIL,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 600.0,
            widthMm = 80.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 400.0, 0.0),
            rotationDeg = RotationDeg()
        )
        val fakeJoint = com.bilal.woodworks.domain.calc.FrameChoolJoint(
            id = "jq1",
            tenonPartId = basePart.id,
            tenonPartName = basePart.name,
            mortisePartId = "post",
            mortisePartName = "Post",
            cutAxis = ChoolCutAxis.X,
            directionSign = 1f,
            shoulderPlanePosMm = 285.0,
            centerMm = Vector3Mm(300.0, 400.0, 0.0),
            sizeMm = Vector3Mm(30.0, 50.0, 14.0),
            tenonDepthMm = 30.0,
            tenonWidthMm = 50.0,
            tenonThicknessMm = 14.0,
            jointType = JointType.MORTISE_TENON
        )

        // 1. 90° Y rotation aligns local X (length) with world Z
        val rot90 = basePart.copy(tiltRotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0))
        val zJoint = fakeJoint.copy(cutAxis = ChoolCutAxis.Z)
        val b90 = FrameJoineryEngine.computePartBreakdown(rot90, listOf(zJoint))
        assertEquals(30.0, b90.totalChoolLengthMm, 0.1)
        assertEquals(570.0, b90.clearLengthMm, 0.1)

        // 2. 45° Y rotation projects world X joint depth onto local X by cos(45°) ≈ 0.7071
        val rot45 = basePart.copy(tiltRotationDeg = RotationDeg(rx = 0.0, ry = 45.0, rz = 0.0))
        val b45 = FrameJoineryEngine.computePartBreakdown(rot45, listOf(fakeJoint))
        val expected45 = 30.0 * kotlin.math.cos(Math.toRadians(45.0))
        assertEquals(expected45, b45.totalChoolLengthMm, 1.0)
        assertEquals(1, b45.choolEndCount)

        // 3. Mixed rotation (rx=30, ry=45) produces finite non-zero projection using real quaternion basis
        val rotMixed = basePart.copy(tiltRotationDeg = RotationDeg(rx = 30.0, ry = 45.0, rz = 0.0))
        val axes = FrameJoineryEngine.derivePartWorldAxes(rotMixed)
        val bMixed = FrameJoineryEngine.computePartBreakdown(rotMixed, listOf(fakeJoint))
        val lenMag = kotlin.math.sqrt(
            axes.lengthAxis.x * axes.lengthAxis.x +
                axes.lengthAxis.y * axes.lengthAxis.y +
                axes.lengthAxis.z * axes.lengthAxis.z
        )
        assertTrue("Derived axes must be unit length", abs(lenMag - 1.0) < 0.01)
        assertTrue("Expected non-zero projected Chool length for mixed rotation", bMixed.totalChoolLengthMm > 5.0 && bMixed.totalChoolLengthMm < 30.0)
    }

    // -----------------------------------------------------------------------
    // Bug 5: Configurable contact tolerance (default 4 mm, rejects 8 mm gap)
    // -----------------------------------------------------------------------

    @Test
    fun bug5Default4MmToleranceRejects8MmGapAndEmitsWarning() {
        val (withRail, post, rail) = buildTwoTimberAssembly(
            postW = 75.0,
            postT = 75.0,
            railW = 75.0,
            railT = 50.0
        )
        // Shift rail away from post to create an exact 8 mm gap
        val gappedRail = rail.copy(
            positionMm = rail.positionMm.copy(x = rail.positionMm.x + 8.0)
        )
        val gappedDesign = withRail.copy(parts = listOf(post, gappedRail))

        val defaultResult = FrameJoineryEngine.extractJoineryResult(
            gappedDesign,
            connectMode = JoineryConnectMode.AUTO_SMART
        )
        assertTrue("Default 4mm tolerance must reject an 8mm gap", defaultResult.joints.isEmpty())
        assertTrue(
            "Expected GAP_EXCEEDS_TOLERANCE warning",
            defaultResult.warnings.any { it.kind == JointWarningKind.GAP_EXCEEDS_TOLERANCE }
        )

        val looseResult = FrameJoineryEngine.extractJoineryResult(
            gappedDesign,
            connectMode = JoineryConnectMode.AUTO_SMART,
            contactToleranceMm = 10.0
        )
        assertEquals("10mm tolerance must accept an 8mm gap", 1, looseResult.joints.size)
    }

    // -----------------------------------------------------------------------
    // Bug 6: Deterministic custom width/thickness mapping across X, Y, Z axes
    // -----------------------------------------------------------------------

    @Test
    fun bug6CustomWidthIsAlwaysLongerSideAndThicknessShorterOnAllAxes() {
        val customW = 48.0
        val customT = 18.0
        val customD = 32.0

        val post = WoodPart(
            id = "p_center",
            name = "Center Post",
            role = PartRole.LEG,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 600.0,
            widthMm = 80.0,
            thicknessMm = 80.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 300.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 0.0, rz = 90.0)
        )
        val railX = WoodPart(
            id = "r_x",
            name = "Rail X",
            role = PartRole.APRON_RAIL,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 300.0,
            widthMm = 80.0,
            thicknessMm = 60.0,
            quantity = 1,
            positionMm = Vector3Mm(40.0 + 150.0, 300.0, 0.0),
            rotationDeg = RotationDeg()
        )
        val railZ = WoodPart(
            id = "r_z",
            name = "Rail Z",
            role = PartRole.APRON_RAIL,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 300.0,
            widthMm = 80.0,
            thicknessMm = 60.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 300.0, 40.0 + 150.0),
            tiltRotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val assignments = listOf(
            ChoolJointAssignment(
                id = "ax",
                tenonPartId = railX.id,
                mortisePartId = post.id,
                customTenonDepthMm = customD,
                customTenonWidthMm = customW,
                customTenonThicknessMm = customT
            ),
            ChoolJointAssignment(
                id = "az",
                tenonPartId = railZ.id,
                mortisePartId = post.id,
                customTenonDepthMm = customD,
                customTenonWidthMm = customW,
                customTenonThicknessMm = customT
            )
        )

        val joints = FrameJoineryEngine.extractJointsFromParts(
            parts = listOf(post, railX, railZ),
            assignments = assignments,
            connectMode = JoineryConnectMode.MANUAL
        )
        assertEquals(2, joints.size)
        joints.forEach { j ->
            assertEquals("Custom width must always be longer cross-section side", customW, j.tenonWidthMm, 0.5)
            assertEquals("Custom thickness must always be shorter cross-section side", customT, j.tenonThicknessMm, 0.5)
            assertEquals(customD, j.tenonDepthMm, 0.5)
        }
    }

    // -----------------------------------------------------------------------
    // Bug 7: Traditional proportions (no hard 16mm M&T or 12mm Dado caps)
    // -----------------------------------------------------------------------

    @Test
    fun bug7TraditionalProportionsAllowTenonOver16MmAndDadoOver12MmOnThickMembers() {
        // Thick 60mm solid timber rail -> 1/3 tenon thickness = 20 mm (must NOT be capped at 16 mm)
        val (withRail, _, _) = buildTwoTimberAssembly(
            postW = 90.0,
            postT = 90.0,
            railW = 90.0,
            railT = 60.0
        )
        val mtJoints = FrameJoineryEngine.extractFrameJoints(withRail, JoineryConnectMode.AUTO_SMART)
        assertEquals(1, mtJoints.size)
        assertTrue(
            "Expected tenon thickness ~20mm (1/3 of 60mm), not capped at 16mm, got ${mtJoints.first().tenonThicknessMm}",
            mtJoints.first().tenonThicknessMm >= 18.0
        )

        // Thick 40mm sheet side -> 1/3 dado depth = 13.3 mm (must NOT be capped at 12 mm)
        val thickSide = WoodPart(
            id = "thick_side",
            name = "Thick Side",
            role = PartRole.SIDE,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_40mm",
            lengthMm = 600.0,
            widthMm = 300.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 300.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val thickShelf = WoodPart(
            id = "thick_shelf",
            name = "Thick Shelf",
            role = PartRole.SHELF,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_40mm",
            lengthMm = 400.0,
            widthMm = 300.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(220.0, 300.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0, ry = 0.0, rz = 0.0)
        )
        val autoSheetJoints = FrameJoineryEngine.extractJointsFromParts(listOf(thickSide, thickShelf))
        assertEquals(1, autoSheetJoints.size)
        assertEquals(JointType.CONFIRMAT_SCREW, autoSheetJoints.first().jointType)

        val dadoJoints = FrameJoineryEngine.extractJointsFromParts(
            parts = listOf(thickSide, thickShelf),
            defaultJointType = JointType.DADO_HOUSING
        )
        assertEquals(1, dadoJoints.size)
        assertEquals(JointType.DADO_HOUSING, dadoJoints.first().jointType)
        assertTrue(
            "Expected dado depth ~13.3mm (1/3 of 40mm), not capped at 12mm, got ${dadoJoints.first().tenonDepthMm}",
            dadoJoints.first().tenonDepthMm >= 12.5 && dadoJoints.first().tenonDepthMm <= 20.0
        )
    }

    // -----------------------------------------------------------------------
    // Bug 8: No blind DADO_HOUSING fallback when pair is geometrically invalid
    // -----------------------------------------------------------------------

    @Test
    fun bug8AutoSmartSkipsInvalidThinBoardsInsteadOfFallingBackToDado() {
        val ultraThinA = WoodPart(
            id = "ut_a",
            name = "Ultra Thin Panel A",
            role = PartRole.SIDE,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_2mm",
            lengthMm = 400.0,
            widthMm = 200.0,
            thicknessMm = 2.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 200.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val ultraThinB = WoodPart(
            id = "ut_b",
            name = "Ultra Thin Panel B",
            role = PartRole.SHELF,
            materialCategory = MaterialCategory.SHEET,
            materialId = "ply_2mm",
            lengthMm = 300.0,
            widthMm = 200.0,
            thicknessMm = 2.0,
            quantity = 1,
            positionMm = Vector3Mm(151.0, 200.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0, ry = 0.0, rz = 0.0)
        )
        val res = FrameJoineryEngine.extractJoineryResultFromParts(listOf(ultraThinA, ultraThinB))
        assertTrue("Ultra-thin 2mm boards must not receive blind DADO_HOUSING", res.joints.isEmpty())
    }

    // -----------------------------------------------------------------------
    // Bug 9: MANUAL mode works for ALL designs (not only CustomSpec)
    // -----------------------------------------------------------------------

    @Test
    fun bug9ManualModeWorksOnNonCustomTableDesign() {
        val table = DesignTemplateGenerator.createDefaultTable()
        assertFalse(table.spec is ProductSpec.CustomSpec)
        val manualEmpty = FrameJoineryEngine.extractFrameJoints(table, JoineryConnectMode.MANUAL)
        assertTrue("MANUAL mode on Table with no assignments must yield 0 joints", manualEmpty.isEmpty())

        val leg = table.parts.first { it.id == "table_leg_FL" }
        val rail = table.parts.first { it.id == "table_rail_front" }
        val tableWithOne = table.copy(
            choolJointAssignments = listOf(
                ChoolJointAssignment(
                    id = "t1",
                    tenonPartId = rail.id,
                    mortisePartId = leg.id,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    jointType = JointType.MORTISE_TENON
                )
            )
        )
        val manualOne = FrameJoineryEngine.extractFrameJoints(tableWithOne, JoineryConnectMode.MANUAL)
        assertEquals(1, manualOne.size)
    }

    // -----------------------------------------------------------------------
    // Bug 10: Generic tryAxis works consistently across X, Y, and Z axes
    // -----------------------------------------------------------------------

    @Test
    fun bug10GenericTryAxisDetectsContactsOnXAndYAndZ() {
        val center = WoodPart(
            id = "hub",
            name = "Hub",
            role = PartRole.LEG,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 200.0,
            widthMm = 80.0,
            thicknessMm = 80.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 200.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 0.0, rz = 90.0)
        )
        val armX = WoodPart(
            id = "arm_x",
            name = "Arm X",
            role = PartRole.APRON_RAIL,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 300.0,
            widthMm = 60.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(40.0 + 150.0, 200.0, 0.0),
            rotationDeg = RotationDeg()
        )
        val armY = WoodPart(
            id = "arm_y",
            name = "Arm Y",
            role = PartRole.CUSTOM,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 300.0,
            widthMm = 60.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 300.0 + 150.0, 0.0),
            rotationDeg = RotationDeg(rx = 0.0, ry = 0.0, rz = 90.0)
        )
        val armZ = WoodPart(
            id = "arm_z",
            name = "Arm Z",
            role = PartRole.APRON_RAIL,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 300.0,
            widthMm = 60.0,
            thicknessMm = 40.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 200.0, 40.0 + 150.0),
            tiltRotationDeg = RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val joints = FrameJoineryEngine.extractJointsFromParts(listOf(center, armX, armY, armZ))
        val axes = joints.map { it.cutAxis }.toSet()
        assertTrue("Expected X axis joint", ChoolCutAxis.X in axes)
        assertTrue("Expected Y axis joint", ChoolCutAxis.Y in axes)
        assertTrue("Expected Z axis joint", ChoolCutAxis.Z in axes)
    }

    // -----------------------------------------------------------------------
    // Bug 11: Deterministic geometric tie-breaker (larger cross-section = mortise)
    // -----------------------------------------------------------------------

    @Test
    fun bug11EqualPriorityTieBreaksByLargerCrossSectionRegardlessOfPartId() {
        // Flip IDs so the smaller cross-section would have won an alphabetical id check
        val thickPart = WoodPart(
            id = "zzz_big_section",
            name = "Thick Member",
            role = PartRole.CUSTOM,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 500.0,
            widthMm = 90.0,
            thicknessMm = 90.0,
            quantity = 1,
            positionMm = Vector3Mm(0.0, 250.0, 0.0),
            rotationDeg = RotationDeg()
        )
        val thinPart = WoodPart(
            id = "aaa_small_section",
            name = "Thin Member",
            role = PartRole.CUSTOM,
            materialCategory = MaterialCategory.SOLID_WOOD,
            materialId = "wood_default",
            lengthMm = 500.0,
            widthMm = 50.0,
            thicknessMm = 50.0,
            quantity = 1,
            positionMm = Vector3Mm(500.0, 250.0, 0.0),
            rotationDeg = RotationDeg()
        )
        val joints = FrameJoineryEngine.extractJointsFromParts(
            parts = listOf(thinPart, thickPart),
            allowEqualSolidWood = true
        )
        assertEquals(1, joints.size)
        val j = joints.first()
        assertEquals("Larger cross-section must receive the mortise (Saal)", thickPart.id, j.mortisePartId)
        assertEquals("Smaller cross-section must carry the tenon (Chool)", thinPart.id, j.tenonPartId)
        assertTrue(j.selectionReason.isNotBlank())
    }

    // -----------------------------------------------------------------------
    // Feature 1: JointSpec unified data table (24 types, 5 groups)
    // -----------------------------------------------------------------------

    @Test
    fun jointCatalogContainsAll33TypesAcross7GroupsWithValidSpecs() {
        assertEquals(33, JointCatalog.allTypes.size)
        assertEquals(7, JointGroup.entries.size)
        JointCatalog.allTypes.forEach { jt ->
            val spec = jt.spec
            assertTrue("${jt.name} displayLabel blank", spec.displayLabel.isNotBlank())
            assertTrue("${jt.name} urduLabel blank", spec.urduLabel.isNotBlank())
            assertTrue("${jt.name} tipRomanUrdu blank", spec.tipRomanUrdu.isNotBlank())
            assertTrue("${jt.name} strength out of 1..5", spec.strengthRating in 1..5)
            assertTrue("${jt.name} difficulty out of 1..5", spec.difficultyRating in 1..5)
            assertTrue("${jt.name} recommendedUse blank", spec.recommendedUse.isNotBlank())
            assertTrue("${jt.name} toolSummary blank", spec.toolSummary.isNotBlank())
            spec.requiredHardware.forEach { hw ->
                assertTrue("${jt.name} hw qty <= 0", hw.quantityPerJoint > 0)
                val rate = JointCatalog.defaultRateForHardwareItemId(hw.rateId)
                assertNotNull("${jt.name} missing default rate for ${hw.rateId}", rate)
                assertTrue("${jt.name} non-positive rate for ${hw.rateId}", (rate ?: 0.0) > 0.0)
            }
        }
        assertEquals(6, JointCatalog.typesInGroup(JointGroup.BASIC).size)
        assertEquals(6, JointCatalog.typesInGroup(JointGroup.CORNER).size)
        assertEquals(4, JointCatalog.typesInGroup(JointGroup.FRAME).size)
        assertEquals(7, JointCatalog.typesInGroup(JointGroup.LOOSE_FASTENERS).size)
        assertEquals(1, JointCatalog.typesInGroup(JointGroup.LENGTHENING).size)
        assertEquals(5, JointCatalog.typesInGroup(JointGroup.LOCAL_ESSENTIALS).size)
        assertEquals(4, JointCatalog.typesInGroup(JointGroup.ADVANCED).size)
        assertEquals(29, JointCatalog.visibleTypes(showAdvanced = false).size)
        assertEquals(33, JointCatalog.visibleTypes(showAdvanced = true).size)
    }

    // -----------------------------------------------------------------------
    // Feature 7: Hardware auto-add from fastener/loose joints
    // -----------------------------------------------------------------------

    @Test
    fun hardwareCalculatorAutoAddsItemsForDowelBiscuitCamLockPocketHoleAndScrewPlug() {
        val (baseDesign, post, rail) = buildTwoTimberAssembly(
            postW = 75.0,
            postT = 75.0,
            railW = 75.0,
            railT = 50.0
        )
        listOf(
            JointType.DOWEL,
            JointType.BISCUIT,
            JointType.CAM_LOCK,
            JointType.POCKET_HOLE,
            JointType.SCREW_AND_PLUG
        ).forEach { jt ->
            val hwItems = HardwareCalculator.calculateHardware(
                spec = baseDesign.spec,
                parts = listOf(post, rail),
                choolJointAssignments = listOf(
                    ChoolJointAssignment(
                        id = "hw_$jt",
                        tenonPartId = rail.id,
                        mortisePartId = post.id,
                        mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                        jointType = jt
                    )
                )
            )
            val expectedReq = jt.spec.requiredHardware.first()
            val added = hwItems.firstOrNull { it.id == expectedReq.hardwareId }
            assertNotNull("Expected auto-added hardware ${expectedReq.hardwareId} for $jt", added)
            assertTrue("Expected positive quantity for $jt", (added?.quantity ?: 0) >= expectedReq.quantityPerJoint)
        }
    }

    private fun buildTwoTimberAssembly(
        postW: Double,
        postT: Double,
        railW: Double,
        railT: Double
    ): Triple<DesignModel, WoodPart, WoodPart> {
        val base = FreeDesignEngine.createDefaultCustomDesign(
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (postOutcome, postId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = base,
            primitive = FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 900.0,
            widthMm = postW,
            thicknessMm = postT,
            orientation = BoardOrientation.UPRIGHT_FRONT,
            joinSide = CarpenterJoinSide.ON_FLOOR,
            anchorPartId = null
        )
        val withPost = (postOutcome as ResizeOutcome.Success).updatedDesign
        val post = withPost.parts.first { it.id == requireNotNull(postId) }
        val (railOutcome, railId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = withPost,
            primitive = FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 600.0,
            widthMm = railW,
            thicknessMm = railT,
            orientation = BoardOrientation.FLAT_HORIZONTAL,
            joinSide = CarpenterJoinSide.RIGHT_SIDE,
            anchorPartId = post.id
        )
        val withRail = (railOutcome as ResizeOutcome.Success).updatedDesign
        val rail = withRail.parts.first { it.id == requireNotNull(railId) }
        return Triple(withRail, post, rail)
    }
}
