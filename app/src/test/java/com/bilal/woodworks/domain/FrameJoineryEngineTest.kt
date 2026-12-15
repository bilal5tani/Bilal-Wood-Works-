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
}
