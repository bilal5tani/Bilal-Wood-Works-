package com.bilal.woodworks.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bilal.woodworks.core.joinery.JointListSheet as CoreJointListSheet
import com.bilal.woodworks.core.joinery.JointWarningChipsRow as CoreJointWarningChipsRow
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.JointExtractionResult
import com.bilal.woodworks.domain.model.JointWarning
import com.bilal.woodworks.domain.units.UnitSystem

/**
 * Thin compatibility wrapper delegating to [com.bilal.woodworks.core.joinery.JointWarningChipsRow].
 */
@Composable
fun JointWarningChipsRow(
    warnings: List<JointWarning>,
    onTapWarning: ((JointWarning) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    CoreJointWarningChipsRow(
        warnings = warnings,
        onTapWarning = onTapWarning,
        modifier = modifier
    )
}

/**
 * Thin compatibility wrapper delegating to the unified [com.bilal.woodworks.core.joinery.JointListSheet].
 */
@Composable
fun JointListBottomSheet(
    result: JointExtractionResult,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onFocusJoint: (FrameChoolJoint) -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onConnectAllTouching: () -> Unit
) {
    CoreJointListSheet(
        result = result,
        unitSystem = unitSystem,
        onDismiss = onDismiss,
        onFocusJoint = onFocusJoint,
        onSwapJoint = onSwapJoint,
        onConnectAllTouching = onConnectAllTouching
    )
}
