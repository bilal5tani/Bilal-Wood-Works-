package com.bilal.woodworks.core.joinery

import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.Vector3Mm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JointFilterLogicTest {

    private fun sampleJoint(
        id: String,
        tenon: String,
        mortise: String,
        type: JointType,
        reason: String = ""
    ) = FrameChoolJoint(
        id = id,
        tenonPartId = "p_$tenon",
        tenonPartName = tenon,
        mortisePartId = "p_$mortise",
        mortisePartName = mortise,
        jointType = type,
        cutAxis = ChoolCutAxis.X,
        directionSign = 1f,
        centerMm = Vector3Mm(0.0, 0.0, 0.0),
        sizeMm = Vector3Mm(20.0, 20.0, 10.0),
        shoulderPlanePosMm = 0.0,
        tenonDepthMm = 20.0,
        tenonWidthMm = 40.0,
        tenonThicknessMm = 12.0,
        selectionReason = reason
    )

    @Test
    fun `advanced joints hidden unless showAdvanced is true`() {
        val hidden = JointFilterLogic.filterJointTypes(
            filter = JointPickerFilter(expandedAll = true, showAdvanced = false),
            fallbackGroup = JointGroup.BASIC
        )
        assertTrue(hidden.none { it.isAdvanced })

        val shown = JointFilterLogic.filterJointTypes(
            filter = JointPickerFilter(expandedAll = true, showAdvanced = true),
            fallbackGroup = JointGroup.BASIC
        )
        assertTrue(shown.any { it.isAdvanced })
    }

    @Test
    fun `search matches english display label and short code`() {
        val dovetail = JointFilterLogic.filterJointTypes(
            filter = JointPickerFilter(searchQuery = "dovetail"),
            fallbackGroup = JointGroup.BASIC
        )
        assertTrue(dovetail.isNotEmpty())
        assertTrue(dovetail.all { it.spec.displayLabel.lowercase().contains("dovetail") })
    }

    @Test
    fun `strength beginner and no-special-tools filters narrow results accurately`() {
        val filtered = JointFilterLogic.filterJointTypes(
            filter = JointPickerFilter(
                strongOnly = true,
                beginnerOnly = true,
                noSpecialToolsOnly = true
            ),
            fallbackGroup = JointGroup.BASIC
        )
        assertTrue(
            filtered.all {
                it.spec.strengthRating >= 4 &&
                    it.spec.difficultyRating <= 2 &&
                    !it.spec.specialToolsRequired
            }
        )
    }

    @Test
    fun `sheet filter narrows by group and search text`() {
        val joints = listOf(
            sampleJoint("1", "Front Rail", "Left Stile", JointType.MORTISE_TENON, "strong frame"),
            sampleJoint("2", "Top Panel", "Left Side", JointType.CAM_LOCK, "flat pack"),
            sampleJoint("3", "Back Rail", "Right Stile", JointType.HALF_LAP, "corner lap")
        )

        val camOnly = JointFilterLogic.filterJointsForSheet(
            joints = joints,
            searchQuery = "",
            selectedGroup = JointType.CAM_LOCK.group
        )
        assertEquals(listOf("2"), camOnly.map { it.id })

        val railSearch = JointFilterLogic.filterJointsForSheet(
            joints = joints,
            searchQuery = "front rail",
            selectedGroup = null
        )
        assertEquals(listOf("1"), railSearch.map { it.id })
        assertFalse(railSearch.any { it.id == "2" })
    }

    @Test
    fun `availableGroupsInJoints preserves distinct groups`() {
        val joints = listOf(
            sampleJoint("1", "A", "B", JointType.MORTISE_TENON),
            sampleJoint("2", "C", "D", JointType.MORTISE_TENON),
            sampleJoint("3", "E", "F", JointType.CAM_LOCK)
        )
        val groups = JointFilterLogic.availableGroupsInJoints(joints)
        assertEquals(listOf(JointType.MORTISE_TENON.group, JointType.CAM_LOCK.group), groups)
    }
}
