package com.bilal.woodworks.ui.components

import androidx.compose.runtime.Composable
import com.bilal.woodworks.core.ui.ResizeSheet
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitSystem

/**
 * Thin compatibility wrapper delegating directly to the unified [ResizeSheet] under `core/ui`.
 */
@Composable
fun EditDimensionsBottomSheet(
    design: DesignModel,
    selectedPart: WoodPart?,
    activeUnit: UnitSystem,
    ratesMap: Map<String, MaterialRateInfo>,
    onUnitChange: (UnitSystem) -> Unit,
    onApplyPartDimensions: (partId: String, lengthMm: Double, widthMm: Double, thicknessMm: Double, quantity: Int) -> Unit,
    onApplyOverallDimensions: (widthMm: Double, heightMm: Double, depthMm: Double, thicknessMm: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    currencySymbol: String = "Rs",
    onUpdateEdgeBanding: ((partId: String, EdgeBandingSpec) -> Unit)? = null,
    onUpdateGrainDirection: ((partId: String, GrainDirection) -> Unit)? = null,
    onUpdateJointType: ((partId: String, JointType) -> Unit)? = null,
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    onDismiss: () -> Unit
) {
    ResizeSheet(
        design = design,
        selectedPart = selectedPart,
        activeUnit = activeUnit,
        ratesMap = ratesMap,
        onUnitChange = onUnitChange,
        onApplyPartDimensions = onApplyPartDimensions,
        onApplyOverallDimensions = onApplyOverallDimensions,
        onSelectPartColor = onSelectPartColor,
        onResetPartColor = onResetPartColor,
        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
        currencySymbol = currencySymbol,
        onUpdateEdgeBanding = onUpdateEdgeBanding,
        onUpdateGrainDirection = onUpdateGrainDirection,
        onUpdateJointType = onUpdateJointType,
        joineryConnectMode = joineryConnectMode,
        defaultJointType = defaultJointType,
        contactToleranceMm = contactToleranceMm,
        onDismiss = onDismiss
    )
}
