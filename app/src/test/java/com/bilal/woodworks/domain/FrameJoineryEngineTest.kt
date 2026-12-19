package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.ChoolJointType
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.Phase2TemplateGenerators
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameJoineryEngineTest {

    @Test
    fun tableFrameProducesMortiseTenonChoolJointsWithChoolInRailLength() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val joints = FrameJoineryEngine.extractFrameJoints(table)
        assertTrue("Expected Chool joints on Table frame", joints.isNotEmpty())
        assertTrue(
            "Expected Mortise & Tenon Chool joints between Table rails and legs",
            joints.any { it.jointType == ChoolJointType.MORTISE_TENON }
        )
        assertTrue(joints.all { it.tenonDepthMm > 0.0 && it.tenonWidthMm > 0.0 && it.tenonThicknessMm > 0.0 })

        // Verify Table Front Rail physical cutting length strictly exceeds shoulder-to-shoulder leg gap by 2*tenonDepth
        val spec = table.spec as com.bilal.woodworks.domain.model.ProductSpec.TableSpec
        val legFL = table.parts.first { it.id == "table_leg_FL" }
        val legFR = table.parts.first { it.id == "table_leg_FR" }
        val shoulderGap = (legFR.positionMm.x - spec.legSectionMm / 2.0) -
            (legFL.positionMm.x + spec.legSectionMm / 2.0)
        val frontRail = table.parts.first { it.id == "table_rail_front" }
        val frontJoints = joints.filter { it.tenonPartId == frontRail.id }
        org.junit.Assert.assertEquals(2, frontJoints.size)
        val expectedCutLen = shoulderGap + frontJoints.sumOf { it.tenonDepthMm }
        org.junit.Assert.assertEquals(expectedCutLen, frontRail.lengthMm, 0.01)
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
            assertTrue(joints.all { it.tenonDepthMm >= 6.0 && it.tenonThicknessMm >= 6.0 })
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
        val tableSpec = table.spec as com.bilal.woodworks.domain.model.ProductSpec.TableSpec
        val expectedShoulderSpan = (legFR.positionMm.x - tableSpec.legSectionMm / 2.0) -
            (legFL.positionMm.x + tableSpec.legSectionMm / 2.0)

        val shoulderedRail = FrameJoineryEngine.computeShoulderedBodySpan(frontRail, tableJoints)
        org.junit.Assert.assertEquals(expectedShoulderSpan, shoulderedRail.bodySizeMm.x, 0.5)
        org.junit.Assert.assertEquals(0.0, shoulderedRail.bodyCenterMm.x, 0.5)
        assertTrue(
            "Full rail length (${frontRail.lengthMm}) must remain longer than shoulder body (${shoulderedRail.bodySizeMm.x})",
            frontRail.lengthMm > shoulderedRail.bodySizeMm.x + 25.0
        )

        // Single-end tenon: Chowkhat Left Jamb should trim only top (+Y) at Chowkhat Head underside, keeping bottom at y=0
        val door = DesignTemplateGenerator.createDefaultDoor()
        val doorJoints = FrameJoineryEngine.extractFrameJoints(door)
        val jambLeft = door.parts.first { it.id == "chowkhat_jamb_left" }
        val head = door.parts.first { it.id == "chowkhat_head" }
        val doorSpec = door.spec as com.bilal.woodworks.domain.model.ProductSpec.DoorChowkhatSpec
        val shoulderedJamb = FrameJoineryEngine.computeShoulderedBodySpan(jambLeft, doorJoints)
        val expectedJambHeight = doorSpec.overallHeightMm - doorSpec.frameWidthMm
        org.junit.Assert.assertEquals(expectedJambHeight, shoulderedJamb.bodySizeMm.y, 0.5)
        org.junit.Assert.assertEquals(0.0, shoulderedJamb.bodyCenterMm.y - shoulderedJamb.bodySizeMm.y * 0.5, 0.5)
        assertTrue(doorJoints.any { it.tenonPartId == jambLeft.id && it.mortisePartId == head.id })
    }

    @Test
    fun computePartBreakdownReportsTotalChoolAndClearBodyDimensions() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val tableJoints = FrameJoineryEngine.extractFrameJoints(table)
        val frontRail = table.parts.first { it.id == "table_rail_front" }
        val railBreakdown = FrameJoineryEngine.computePartBreakdown(frontRail, tableJoints)

        org.junit.Assert.assertEquals(frontRail.lengthMm, railBreakdown.totalLengthMm, 0.01)
        org.junit.Assert.assertEquals(2, railBreakdown.choolEndCount)
        assertTrue(railBreakdown.totalChoolLengthMm > 40.0)
        org.junit.Assert.assertEquals(
            frontRail.lengthMm - railBreakdown.totalChoolLengthMm,
            railBreakdown.clearLengthMm,
            0.01
        )
        org.junit.Assert.assertEquals(frontRail.widthMm, railBreakdown.clearWidthMm, 0.01)
        org.junit.Assert.assertEquals(frontRail.thicknessMm, railBreakdown.clearHeightMm, 0.01)

        val legFL = table.parts.first { it.id == "table_leg_FL" }
        val legBreakdown = FrameJoineryEngine.computePartBreakdown(legFL, tableJoints)
        org.junit.Assert.assertEquals(0, legBreakdown.choolEndCount)
        org.junit.Assert.assertEquals(0.0, legBreakdown.totalChoolLengthMm, 0.01)
        org.junit.Assert.assertEquals(legFL.lengthMm, legBreakdown.clearLengthMm, 0.01)
    }

    @Test
    fun twoEqualRoleSolidWoodTimbersFormDeterministicChoolAndHoleInAutoSmartMode() {
        val base = com.bilal.woodworks.domain.templates.FreeDesignEngine.createDefaultCustomDesign(
            starterMode = com.bilal.woodworks.domain.model.CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (postOutcome, postId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = base,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 900.0,
            widthMm = 75.0,
            thicknessMm = 75.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.UPRIGHT_FRONT,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.ON_FLOOR,
            anchorPartId = null
        )
        val withPost = (postOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val post = withPost.parts.first { it.id == requireNotNull(postId) }
        val (railOutcome, railId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = withPost,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 600.0,
            widthMm = 75.0,
            thicknessMm = 50.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.FLAT_HORIZONTAL,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.RIGHT_SIDE,
            anchorPartId = post.id
        )
        val withRail = (railOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val rail = withRail.parts.first { it.id == requireNotNull(railId) }

        val joints = FrameJoineryEngine.extractFrameJoints(
            withRail,
            com.bilal.woodworks.domain.model.JoineryConnectMode.AUTO_SMART
        )
        org.junit.Assert.assertEquals(1, joints.size)
        val j = joints.first()
        org.junit.Assert.assertEquals(ChoolJointType.MORTISE_TENON, j.jointType)
        org.junit.Assert.assertEquals(rail.id, j.tenonPartId)
        org.junit.Assert.assertEquals(post.id, j.mortisePartId)
        assertTrue(j.tenonDepthMm >= 12.0 && j.tenonDepthMm <= post.widthMm * 0.8 + 0.1)
    }

    @Test
    fun manualJoineryModeRespectsAssignmentsSwapsPlainButtAndPrunesStale() {
        val base = com.bilal.woodworks.domain.templates.FreeDesignEngine.createDefaultCustomDesign(
            starterMode = com.bilal.woodworks.domain.model.CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (postOutcome, postId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = base,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 900.0,
            widthMm = 80.0,
            thicknessMm = 80.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.UPRIGHT_FRONT,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.ON_FLOOR,
            anchorPartId = null
        )
        val withPost = (postOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val post = withPost.parts.first { it.id == requireNotNull(postId) }
        val (railOutcome, railId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = withPost,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 500.0,
            widthMm = 80.0,
            thicknessMm = 50.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.FLAT_HORIZONTAL,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.RIGHT_SIDE,
            anchorPartId = post.id
        )
        val withRail = (railOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val rail = withRail.parts.first { it.id == requireNotNull(railId) }

        // 1. Touching candidate detected; MANUAL mode produces 0 joints before user chooses
        val candidates = FrameJoineryEngine.findAttachedJoinCandidates(withRail, focusPartId = rail.id)
        org.junit.Assert.assertEquals(1, candidates.size)
        val manualUnassigned = FrameJoineryEngine.extractFrameJoints(
            withRail,
            com.bilal.woodworks.domain.model.JoineryConnectMode.MANUAL
        )
        org.junit.Assert.assertTrue(manualUnassigned.isEmpty())

        // 2. Assigning Chool on rail -> Hole in post produces the joint in MANUAL mode
        val assignedForward = withRail.copy(
            choolJointAssignments = listOf(
                com.bilal.woodworks.domain.model.ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = com.bilal.woodworks.domain.model.ChoolJointOverrideMode.CHOOL_AND_HOLE
                )
            )
        )
        val forwardJoints = FrameJoineryEngine.extractFrameJoints(
            assignedForward,
            com.bilal.woodworks.domain.model.JoineryConnectMode.MANUAL
        )
        org.junit.Assert.assertEquals(1, forwardJoints.size)
        org.junit.Assert.assertEquals(rail.id, forwardJoints.first().tenonPartId)
        org.junit.Assert.assertEquals(post.id, forwardJoints.first().mortisePartId)

        // 3. Swapping Chool to post -> Hole in rail reverses tenonPartId / mortisePartId cleanly
        val assignedSwapped = withRail.copy(
            choolJointAssignments = listOf(
                com.bilal.woodworks.domain.model.ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = post.id,
                    mortisePartId = rail.id,
                    mode = com.bilal.woodworks.domain.model.ChoolJointOverrideMode.CHOOL_AND_HOLE
                )
            )
        )
        val swappedJoints = FrameJoineryEngine.extractFrameJoints(
            assignedSwapped,
            com.bilal.woodworks.domain.model.JoineryConnectMode.MANUAL
        )
        org.junit.Assert.assertEquals(1, swappedJoints.size)
        org.junit.Assert.assertEquals(post.id, swappedJoints.first().tenonPartId)
        org.junit.Assert.assertEquals(rail.id, swappedJoints.first().mortisePartId)

        // 4. Plain Butt suppresses Chool joint even in AUTO_SMART mode
        val plainButt = withRail.copy(
            choolJointAssignments = listOf(
                com.bilal.woodworks.domain.model.ChoolJointAssignment(
                    id = "a1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = com.bilal.woodworks.domain.model.ChoolJointOverrideMode.PLAIN_BUTT
                )
            )
        )
        org.junit.Assert.assertTrue(
            FrameJoineryEngine.extractFrameJoints(
                plainButt,
                com.bilal.woodworks.domain.model.JoineryConnectMode.AUTO_SMART
            ).isEmpty()
        )

        // 5. Removing rail prunes stale choolJointAssignments on rebuildDesign
        val customSpec = assignedForward.spec as com.bilal.woodworks.domain.model.ProductSpec.CustomSpec
        val afterDelete = DesignTemplateGenerator.rebuildDesign(
            assignedForward.copy(spec = customSpec.copy(customParts = listOf(post)))
        )
        org.junit.Assert.assertTrue(afterDelete.choolJointAssignments.isEmpty())
    }

    @Test
    fun presetJoineryTemplatesProduceHalfLapAndDovetailGeometry() {
        val base = com.bilal.woodworks.domain.templates.FreeDesignEngine.createDefaultCustomDesign(
            starterMode = com.bilal.woodworks.domain.model.CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (postOutcome, postId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = base,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 900.0,
            widthMm = 80.0,
            thicknessMm = 60.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.UPRIGHT_FRONT,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.ON_FLOOR,
            anchorPartId = null
        )
        val withPost = (postOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val post = withPost.parts.first { it.id == requireNotNull(postId) }
        val (railOutcome, railId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = withPost,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 500.0,
            widthMm = 80.0,
            thicknessMm = 60.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.FLAT_HORIZONTAL,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.RIGHT_SIDE,
            anchorPartId = post.id
        )
        val withRail = (railOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val rail = withRail.parts.first { it.id == requireNotNull(railId) }

        // 1. Half-Lap template via defaultTemplate in AUTO_SMART mode
        val halfLapJoints = FrameJoineryEngine.extractFrameJoints(
            design = withRail,
            connectMode = com.bilal.woodworks.domain.model.JoineryConnectMode.AUTO_SMART,
            defaultTemplate = com.bilal.woodworks.domain.model.JoineryPresetTemplate.HALF_LAP
        )
        org.junit.Assert.assertEquals(1, halfLapJoints.size)
        val hl = halfLapJoints.first()
        org.junit.Assert.assertEquals(ChoolJointType.HALF_LAP, hl.jointType)
        // Half-Lap uses 50% thickness and full cross-width overlap + stepped shoulder
        org.junit.Assert.assertEquals(30.0, hl.sizeMm.z, 0.5)
        org.junit.Assert.assertEquals(60.0, hl.sizeMm.y, 0.5)
        assertTrue(hl.tenonDepthMm > post.widthMm * 0.5)
        val hlShouldered = FrameJoineryEngine.computeShoulderedBodySpan(rail, halfLapJoints)
        assertTrue(hlShouldered.bodySizeMm.x < rail.lengthMm - 0.1 || rail.positionMm.x > post.positionMm.x)

        // 2. Dovetail template via explicit assignment in MANUAL mode
        val dovetailDesign = withRail.copy(
            choolJointAssignments = listOf(
                com.bilal.woodworks.domain.model.ChoolJointAssignment(
                    id = "dt1",
                    tenonPartId = rail.id,
                    mortisePartId = post.id,
                    mode = com.bilal.woodworks.domain.model.ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    template = com.bilal.woodworks.domain.model.JoineryPresetTemplate.DOVETAIL
                )
            )
        )
        val dtJoints = FrameJoineryEngine.extractFrameJoints(
            design = dovetailDesign,
            connectMode = com.bilal.woodworks.domain.model.JoineryConnectMode.MANUAL,
            defaultTemplate = com.bilal.woodworks.domain.model.JoineryPresetTemplate.AUTO_SMART
        )
        val mtJoints = FrameJoineryEngine.extractFrameJoints(
            design = withRail,
            connectMode = com.bilal.woodworks.domain.model.JoineryConnectMode.AUTO_SMART,
            defaultTemplate = com.bilal.woodworks.domain.model.JoineryPresetTemplate.MORTISE_TENON
        )
        val mt = mtJoints.first()

        org.junit.Assert.assertEquals(1, dtJoints.size)
        val dt = dtJoints.first()
        org.junit.Assert.assertEquals(ChoolJointType.DOVETAIL, dt.jointType)
        assertTrue(dt.tenonWidthMm >= 45.0)
        assertTrue(dt.tenonThicknessMm > mt.tenonThicknessMm)
        assertTrue(dt.tenonDepthMm > mt.tenonDepthMm)
    }

    @Test
    fun cardinalRotated90DegreeBoardDetectsJointAndMapsLocalTransform() {
        val base = com.bilal.woodworks.domain.templates.FreeDesignEngine.createDefaultCustomDesign(
            starterMode = com.bilal.woodworks.domain.model.CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val (postOutcome, postId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = base,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 900.0,
            widthMm = 75.0,
            thicknessMm = 75.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.UPRIGHT_FRONT,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.ON_FLOOR,
            anchorPartId = null
        )
        val withPost = (postOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val post = withPost.parts.first { it.id == requireNotNull(postId) }
        val (railOutcome, railId) = com.bilal.woodworks.domain.templates.FreeDesignEngine.addPrimitiveCutAndJoin(
            design = withPost,
            primitive = com.bilal.woodworks.domain.model.FreePrimitiveType.LENGTH_TIMBER,
            lengthMm = 600.0,
            widthMm = 75.0,
            thicknessMm = 50.0,
            orientation = com.bilal.woodworks.domain.model.BoardOrientation.FLAT_HORIZONTAL,
            joinSide = com.bilal.woodworks.domain.model.CarpenterJoinSide.RIGHT_SIDE,
            anchorPartId = post.id
        )
        val withRail = (railOutcome as com.bilal.woodworks.domain.model.ResizeOutcome.Success).updatedDesign
        val rail = withRail.parts.first { it.id == requireNotNull(railId) }

        // Rotate rail 90° around Y (so its world elongation flips from X to Z) and place it along post's Z face
        val rotatedRail = rail.copy(
            tiltRotationDeg = com.bilal.woodworks.domain.model.RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0),
            positionMm = com.bilal.woodworks.domain.model.Vector3Mm(
                x = post.positionMm.x,
                y = rail.positionMm.y,
                z = post.positionMm.z + 75.0 * 0.5 + 600.0 * 0.5
            )
        )
        val rotatedDesign = withRail.copy(parts = listOf(post, rotatedRail))

        // Must be detected in both extractFrameJoints and findAttachedJoinCandidates
        val joints = FrameJoineryEngine.extractFrameJoints(
            rotatedDesign,
            com.bilal.woodworks.domain.model.JoineryConnectMode.AUTO_SMART
        )
        org.junit.Assert.assertEquals(1, joints.size)
        val j = joints.first()
        org.junit.Assert.assertEquals(com.bilal.woodworks.domain.calc.ChoolCutAxis.Z, j.cutAxis)
        org.junit.Assert.assertEquals(rotatedRail.id, j.tenonPartId)
        org.junit.Assert.assertEquals(post.id, j.mortisePartId)

        val candidates = FrameJoineryEngine.findAttachedJoinCandidates(rotatedDesign, focusPartId = rotatedRail.id)
        org.junit.Assert.assertEquals(1, candidates.size)

        // worldToPartLocal must undo the +90° Y tilt cleanly (local cut axis maps back to X, offset X != 0)
        val local = FrameJoineryEngine.worldToPartLocal(
            part = rotatedRail,
            worldCenterMm = j.centerMm,
            worldSizeMm = j.sizeMm,
            worldCutAxis = j.cutAxis,
            worldDirectionSign = j.directionSign
        )
        org.junit.Assert.assertEquals(com.bilal.woodworks.domain.calc.ChoolCutAxis.X, local.localCutAxis)
        assertTrue("Expected tenon offset along local X after un-rotating 90° Y", kotlin.math.abs(local.localOffsetMm.x) > 200.0)
        org.junit.Assert.assertEquals(0.0, local.localOffsetMm.z, 0.5)
        // Re-rotating local offset by tilt quaternion must recover exact world offset
        val q = com.bilal.woodworks.domain.templates.FreeDesignEngine.eulerDegToQuat(0.0, 90.0, 0.0)
        val backToWorld = com.bilal.woodworks.domain.templates.FreeDesignEngine.rotateVecByQuat(
            q,
            local.localOffsetMm.x,
            local.localOffsetMm.y,
            local.localOffsetMm.z
        )
        org.junit.Assert.assertEquals(j.centerMm.x - rotatedRail.positionMm.x, backToWorld.x, 0.2)
        org.junit.Assert.assertEquals(j.centerMm.y - rotatedRail.positionMm.y, backToWorld.y, 0.2)
        org.junit.Assert.assertEquals(j.centerMm.z - rotatedRail.positionMm.z, backToWorld.z, 0.2)
    }

    @Test
    fun thinSixMmBoardsDetectDadoHousingAndClampDepthSafely() {
        val side = com.bilal.woodworks.domain.model.WoodPart(
            id = "thin_side",
            name = "Thin Side",
            role = com.bilal.woodworks.domain.model.PartRole.SIDE,
            materialCategory = com.bilal.woodworks.domain.model.MaterialCategory.SHEET,
            materialId = "ply_6mm",
            lengthMm = 600.0,
            widthMm = 300.0,
            thicknessMm = 6.0,
            quantity = 1,
            positionMm = com.bilal.woodworks.domain.model.Vector3Mm(0.0, 300.0, 0.0),
            rotationDeg = com.bilal.woodworks.domain.model.RotationDeg(rx = 0.0, ry = 90.0, rz = 0.0)
        )
        val shelf = com.bilal.woodworks.domain.model.WoodPart(
            id = "thin_shelf",
            name = "Thin Shelf",
            role = com.bilal.woodworks.domain.model.PartRole.SHELF,
            materialCategory = com.bilal.woodworks.domain.model.MaterialCategory.SHEET,
            materialId = "ply_6mm",
            lengthMm = 400.0,
            widthMm = 300.0,
            thicknessMm = 6.0,
            quantity = 1,
            positionMm = com.bilal.woodworks.domain.model.Vector3Mm(203.0, 300.0, 0.0),
            rotationDeg = com.bilal.woodworks.domain.model.RotationDeg(rx = 90.0, ry = 0.0, rz = 0.0)
        )
        val joints = FrameJoineryEngine.extractJointsFromParts(listOf(side, shelf))
        org.junit.Assert.assertEquals(1, joints.size)
        val j = joints.first()
        org.junit.Assert.assertEquals(ChoolJointType.DADO_HOUSING, j.jointType)
        assertTrue("Dado depth (${j.tenonDepthMm}) must not pierce 6mm side", j.tenonDepthMm > 0.0 && j.tenonDepthMm <= 6.0)
    }

    @Test
    fun sweepAndPruneSkipsFarPartsAndMatchesExpectedJointsOnLargeSet() {
        val table = DesignTemplateGenerator.createDefaultTable()
        val baselineCount = FrameJoineryEngine.extractFrameJoints(table).size
        val extraFarParts = (1..80).map { idx ->
            com.bilal.woodworks.domain.model.WoodPart(
                id = "far_part_$idx",
                name = "Far Part $idx",
                role = com.bilal.woodworks.domain.model.PartRole.CUSTOM,
                materialCategory = com.bilal.woodworks.domain.model.MaterialCategory.SOLID_WOOD,
                materialId = "wood_default",
                lengthMm = 200.0,
                widthMm = 50.0,
                thicknessMm = 25.0,
                quantity = 1,
                positionMm = com.bilal.woodworks.domain.model.Vector3Mm(5000.0 + idx * 500.0, 200.0, 0.0),
                rotationDeg = com.bilal.woodworks.domain.model.RotationDeg()
            )
        }
        val combined = table.copy(parts = table.parts + extraFarParts)
        val joints = FrameJoineryEngine.extractFrameJoints(combined)
        org.junit.Assert.assertEquals(baselineCount, joints.size)
        val focused = FrameJoineryEngine.findAttachedJoinCandidates(combined, focusPartId = "far_part_40")
        assertTrue(focused.isEmpty())
    }
}
