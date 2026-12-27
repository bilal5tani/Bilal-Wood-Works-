package com.bilal.woodworks.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bilal.woodworks.core.joinery.JointPicker
import com.bilal.woodworks.core.joinery.JointPickerMode
import com.bilal.woodworks.core.joinery.jointGroupLabel as coreJointGroupLabel
import com.bilal.woodworks.core.joinery.supportsWoodJointType as coreSupportsWoodJointType
import com.bilal.woodworks.core.joinery.woodJointLabel as coreWoodJointLabel
import com.bilal.woodworks.core.joinery.woodJointShortLabel as coreWoodJointShortLabel
import com.bilal.woodworks.core.joinery.woodJointSpecHint as coreWoodJointSpecHint
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointSuggestion
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.WoodPart

/**
 * Thin compatibility wrapper delegating to [com.bilal.woodworks.core.joinery.supportsWoodJointType].
 */
fun supportsWoodJointType(part: WoodPart): Boolean = coreSupportsWoodJointType(part)

@Composable
fun jointGroupLabel(group: JointGroup): String = coreJointGroupLabel(group)

@Composable
fun woodJointLabel(jointType: JointType): String = coreWoodJointLabel(jointType)

@Composable
fun woodJointShortLabel(jointType: JointType): String = coreWoodJointShortLabel(jointType)

@Composable
fun woodJointSpecHint(jointType: JointType): String = coreWoodJointSpecHint(jointType)

/**
 * Thin wrapper delegating directly to the unified [JointPicker] (`FULL_CARD` mode)
 * under `core/joinery`. All 6 call sites share a single implementation.
 */
@Composable
fun WoodJointSelectorCard(
    currentJoint: JointType,
    onSelectJoint: (JointType) -> Unit,
    modifier: Modifier = Modifier,
    selectedPartsCount: Int = 1,
    onApplyToAllSelected: ((JointType) -> Unit)? = null,
    autoModeSelected: Boolean = false,
    onSelectAutoMode: (() -> Unit)? = null,
    whyThisJointText: String? = null,
    onSwapChoolSaal: (() -> Unit)? = null,
    cutListImpactLine: String? = null,
    isPreviewing: Boolean = false,
    onTogglePreview: (() -> Unit)? = null,
    showAdvancedJoints: Boolean = false,
    onToggleAdvancedJoints: ((Boolean) -> Unit)? = null,
    suggestion: JointSuggestion? = null,
    computedSpecText: String? = null,
    testTagPrefix: String = "joint_selector"
) {
    JointPicker(
        currentJoint = currentJoint,
        onSelectJoint = onSelectJoint,
        modifier = modifier,
        mode = JointPickerMode.FULL_CARD,
        selectedPartsCount = selectedPartsCount,
        onApplyToAllSelected = onApplyToAllSelected,
        autoModeSelected = autoModeSelected,
        onSelectAutoMode = onSelectAutoMode,
        whyThisJointText = whyThisJointText,
        onSwapChoolSaal = onSwapChoolSaal,
        cutListImpactLine = cutListImpactLine,
        isPreviewing = isPreviewing,
        onTogglePreview = onTogglePreview,
        showAdvancedJoints = showAdvancedJoints,
        onToggleAdvancedJoints = onToggleAdvancedJoints,
        suggestion = suggestion,
        computedSpecText = computedSpecText,
        testTagPrefix = testTagPrefix
    )
}
