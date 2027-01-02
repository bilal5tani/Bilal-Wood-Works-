package com.bilal.woodworks.core.joinery

import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType

/**
 * Shared filter state used by [JointPicker] across all picker modes.
 */
data class JointPickerFilter(
    val searchQuery: String = "",
    val strongOnly: Boolean = false,
    val beginnerOnly: Boolean = false,
    val noSpecialToolsOnly: Boolean = false,
    val showAdvanced: Boolean = false,
    val selectedGroup: JointGroup? = null,
    val expandedAll: Boolean = false
) {
    val hasActiveFilter: Boolean
        get() = searchQuery.isNotBlank() || strongOnly || beginnerOnly || noSpecialToolsOnly
}

/**
 * Pure Kotlin filtering & preset definitions shared between [JointPicker]
 * and [JointListSheet] so search/filter behavior stays identical everywhere.
 */
object JointFilterLogic {

    /** Quick-pick joint templates shown in [JointPickerMode.PRESET_CHIPS] (`null` = Auto Smart). */
    val quickPresetChoices: List<JointType?> = listOf(
        null,
        JointType.MORTISE_TENON,
        JointType.HALF_LAP,
        JointType.THROUGH_DOVETAIL,
        JointType.DADO_HOUSING,
        JointType.CONFIRMAT_SCREW,
        JointType.SCREW_AND_GLUE,
        JointType.NAIL_AND_GLUE,
        JointType.DOWEL,
        JointType.BISCUIT,
        JointType.POCKET_HOLE,
        JointType.CAM_LOCK
    )

    /** Quick-pick joint templates for sheet boards (MDF/ply/particle/melamine) — no chool/tenon/dovetail. */
    val sheetQuickPresetChoices: List<JointType?> = listOf(
        null,
        JointType.CONFIRMAT_SCREW,
        JointType.SCREW_AND_GLUE,
        JointType.NAIL_AND_GLUE,
        JointType.CAM_LOCK,
        JointType.DOWEL,
        JointType.BISCUIT,
        JointType.POCKET_HOLE,
        JointType.DADO_HOUSING,
        JointType.RABBET,
        JointType.L_BRACKET
    )

    fun filterJointTypes(
        filter: JointPickerFilter,
        fallbackGroup: JointGroup
    ): List<JointType> {
        val query = filter.searchQuery.trim().lowercase()
        val base = when {
            filter.hasActiveFilter || (filter.expandedAll && filter.selectedGroup == null) ->
                JointCatalog.visibleTypes(filter.showAdvanced)
            else ->
                JointCatalog.typesInGroup(filter.selectedGroup ?: fallbackGroup)
                    .filter { filter.showAdvanced || !it.isAdvanced }
        }
        return base.filter { type ->
            val sp = type.spec
            val matchQuery = query.isEmpty() ||
                sp.displayLabel.lowercase().contains(query) ||
                sp.urduLabel.lowercase().contains(query) ||
                sp.shortCode.lowercase().contains(query) ||
                sp.tipRomanUrdu.lowercase().contains(query) ||
                sp.recommendedUse.lowercase().contains(query)
            val matchStrong = !filter.strongOnly || sp.strengthRating >= 4
            val matchBeginner = !filter.beginnerOnly || sp.difficultyRating <= 2
            val matchBasicTools = !filter.noSpecialToolsOnly || !sp.specialToolsRequired
            matchQuery && matchStrong && matchBeginner && matchBasicTools
        }
    }

    fun filterJointsForSheet(
        joints: List<FrameChoolJoint>,
        searchQuery: String,
        selectedGroup: JointGroup?
    ): List<FrameChoolJoint> {
        val query = searchQuery.trim().lowercase()
        return joints.filter { joint ->
            val matchesGroup = selectedGroup == null || joint.jointType.group == selectedGroup
            val sp = joint.jointType.spec
            val matchesQuery = query.isEmpty() ||
                joint.tenonPartName.lowercase().contains(query) ||
                joint.mortisePartName.lowercase().contains(query) ||
                sp.displayLabel.lowercase().contains(query) ||
                sp.urduLabel.lowercase().contains(query) ||
                sp.shortCode.lowercase().contains(query) ||
                joint.selectionReason.lowercase().contains(query)
            matchesGroup && matchesQuery
        }
    }

    fun availableGroupsInJoints(joints: List<FrameChoolJoint>): List<JointGroup> =
        joints.map { it.jointType.group }.distinct()
}
