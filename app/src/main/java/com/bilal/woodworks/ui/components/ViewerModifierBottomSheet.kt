package com.bilal.woodworks.ui.components

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.TouchJoinCandidate
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.JoineryState
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.toJoineryState
import com.bilal.woodworks.ui.viewmodel.toSelectionState

@Composable
fun ViewerModifierBottomSheet(
    design: DesignModel,
    uiState: EditorUiState,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    isAdditiveMarquee: Boolean,
    onSelectUnit: (UnitSystem) -> Unit,
    onNudgeMove: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onMovePartTo: (partId: String, xMm: Double, yMm: Double, zMm: Double) -> Unit,
    onSnapPart: (partId: String, target: SnapTarget) -> Unit,
    onAutoAdjustPart: (partId: String) -> Unit,
    onApplyPartDimensions: (partId: String, lMm: Double, wMm: Double, tMm: Double, qty: Int) -> Unit,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> },
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onOpenBoxResizer: () -> Unit = {},
    onStepRotatePart: (partId: String, axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onRotatePartAbsolute: (partId: String, rx: Double?, ry: Double?, rz: Double?) -> Unit,
    onResetPartTilt: (partId: String) -> Unit,
    onStepRotateGroup: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
    onSetGrainDirection: (partId: String, grain: GrainDirection) -> Unit = { _, _ -> },
    onApplyGrainDirectionSelection: (grain: GrainDirection) -> Unit = {},
    onSetJointType: (partId: String, joint: JointType) -> Unit = { _, _ -> },
    onApplyJointTypeSelection: (joint: JointType) -> Unit = {},
    onMirrorPartX: (partId: String) -> Unit,
    onToggleLockPart: (partId: String) -> Unit,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onOpenMaterialLibrary: () -> Unit,
    onOpenHardwareCatalog: () -> Unit,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    ViewerModifierBottomSheet(
        design = design,
        activeUnit = uiState.activeUnit,
        selectionState = uiState.toSelectionState(),
        joineryState = uiState.toJoineryState(),
        isChoolPeekActive = uiState.explodedFactor > 0.05f,
        selectedPart = selectedPart,
        effectiveSelectedIds = effectiveSelectedIds,
        ratesMap = ratesMap,
        currencySymbol = currencySymbol,
        isAdditiveMarquee = isAdditiveMarquee,
        onSelectUnit = onSelectUnit,
        onNudgeMove = onNudgeMove,
        onMovePartTo = onMovePartTo,
        onSnapPart = onSnapPart,
        onAutoAdjustPart = onAutoAdjustPart,
        onApplyPartDimensions = onApplyPartDimensions,
        onApplyGroupDimensions = onApplyGroupDimensions,
        onApplyOverallDimensions = onApplyOverallDimensions,
        onOpenBoxResizer = onOpenBoxResizer,
        onStepRotatePart = onStepRotatePart,
        onRotatePartAbsolute = onRotatePartAbsolute,
        onResetPartTilt = onResetPartTilt,
        onStepRotateGroup = onStepRotateGroup,
        onSelectPartColor = onSelectPartColor,
        onResetPartColor = onResetPartColor,
        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
        onUpdateEdgeBanding = onUpdateEdgeBanding,
        onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
        onSetGrainDirection = onSetGrainDirection,
        onApplyGrainDirectionSelection = onApplyGrainDirectionSelection,
        onSetJointType = onSetJointType,
        onApplyJointTypeSelection = onApplyJointTypeSelection,
        onMirrorPartX = onMirrorPartX,
        onToggleLockPart = onToggleLockPart,
        onToggleAdditiveMarquee = onToggleAdditiveMarquee,
        onSelectAllParts = onSelectAllParts,
        onClearSelection = onClearSelection,
        onDuplicateSelection = onDuplicateSelection,
        onDeleteSelection = onDeleteSelection,
        onOpenMaterialLibrary = onOpenMaterialLibrary,
        onOpenHardwareCatalog = onOpenHardwareCatalog,
        onToggleChoolPeek = onToggleChoolPeek,
        onSwapChoolJoint = onSwapChoolJoint,
        onSetPlainButtChool = onSetPlainButtChool,
        onOpenChoolSetupDialog = onOpenChoolSetupDialog,
        onClose = onClose,
        modifier = modifier
    )
}

@Composable
fun ViewerModifierBottomSheet(
    design: DesignModel,
    activeUnit: UnitSystem,
    selectionState: SelectionState,
    joineryState: JoineryState,
    isChoolPeekActive: Boolean,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    isAdditiveMarquee: Boolean,
    onSelectUnit: (UnitSystem) -> Unit,
    onNudgeMove: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onMovePartTo: (partId: String, xMm: Double, yMm: Double, zMm: Double) -> Unit,
    onSnapPart: (partId: String, target: SnapTarget) -> Unit,
    onAutoAdjustPart: (partId: String) -> Unit,
    onApplyPartDimensions: (partId: String, lMm: Double, wMm: Double, tMm: Double, qty: Int) -> Unit,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> },
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onOpenBoxResizer: () -> Unit = {},
    onStepRotatePart: (partId: String, axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onRotatePartAbsolute: (partId: String, rx: Double?, ry: Double?, rz: Double?) -> Unit,
    onResetPartTilt: (partId: String) -> Unit,
    onStepRotateGroup: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
    onSetGrainDirection: (partId: String, grain: GrainDirection) -> Unit = { _, _ -> },
    onApplyGrainDirectionSelection: (grain: GrainDirection) -> Unit = {},
    onSetJointType: (partId: String, joint: JointType) -> Unit = { _, _ -> },
    onApplyJointTypeSelection: (joint: JointType) -> Unit = {},
    onMirrorPartX: (partId: String) -> Unit,
    onToggleLockPart: (partId: String) -> Unit,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onOpenMaterialLibrary: () -> Unit,
    onOpenHardwareCatalog: () -> Unit,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGroupMulti = effectiveSelectedIds.size > 1
    val (toolIcon, toolLabel) = when {
        selectionState.isTransformGizmoMode -> Icons.Default.Transform to stringResource(R.string.tool_universal_gizmo)
        selectionState.isMovePartMode -> Icons.Default.ControlCamera to stringResource(R.string.tool_move)
        selectionState.isEdgeEditMode -> Icons.Default.OpenInFull to stringResource(R.string.tool_resizer)
        selectionState.isRotatePartMode -> Icons.Default.RotateRight to stringResource(R.string.tool_rotate)
        selectionState.isScalePartMode -> Icons.Default.AspectRatio to stringResource(R.string.tool_scale)
        selectionState.isMultiSelectMode -> Icons.Default.SelectAll to stringResource(R.string.tool_multi_select)
        selectionState.isPanMode -> Icons.Default.PanTool to stringResource(R.string.tool_pan)
        else -> Icons.Default.Cached to stringResource(R.string.tool_orbit_cam)
    }

    val targetSubtitle = when {
        isGroupMulti -> stringResource(R.string.modifier_group_selection_note, effectiveSelectedIds.size)
        selectedPart != null -> selectedPart.name
        else -> stringResource(R.string.modifier_overall_dims)
    }

    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Surface(
        color = Color.Transparent,
        shape = sheetShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .glassLiveBackdrop(shape = sheetShape, variant = GlassVariant.SHEET)
            .testTag("viewer_modifier_bottom_sheet")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(2.dp),
                        modifier = Modifier.size(width = 36.dp, height = 4.dp)
                    ) {}
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = toolIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.modifier_sheet_title, toolLabel),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = targetSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenHardwareCatalog,
                        modifier = Modifier.testTag("viewer_modifier_hardware_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = stringResource(R.string.hardware_catalog_title),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("viewer_modifier_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Instant ft / in / mm / cm pill selector synced across all CAD pills & inputs
                UnitSelectorRow(
                    selectedUnit = activeUnit,
                    onSelectUnit = onSelectUnit,
                    compactPills = true
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    selectionState.isMovePartMode -> MoveModifierContent(
                        selectedPart = selectedPart,
                        isGroupMulti = isGroupMulti,
                        hasSelection = effectiveSelectedIds.isNotEmpty(),
                        unitSystem = activeUnit,
                        onNudgeMove = onNudgeMove,
                        onMovePartTo = onMovePartTo,
                        onSnapPart = onSnapPart,
                        onAutoAdjustPart = onAutoAdjustPart
                    )
                    selectionState.isEdgeEditMode || selectionState.isScalePartMode -> ScaleModifierContent(
                        design = design,
                        selectedPart = selectedPart,
                        effectiveSelectedIds = effectiveSelectedIds,
                        unitSystem = activeUnit,
                        ratesMap = ratesMap,
                        currencySymbol = currencySymbol,
                        onApplyPartDimensions = onApplyPartDimensions,
                        onApplyGroupDimensions = onApplyGroupDimensions,
                        onApplyOverallDimensions = onApplyOverallDimensions,
                        isEdgeEditModeActive = selectionState.isEdgeEditMode,
                        onOpenBoxResizer = onOpenBoxResizer,
                        onSelectPartColor = onSelectPartColor,
                        onResetPartColor = onResetPartColor,
                        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
                        onUpdateEdgeBanding = onUpdateEdgeBanding,
                        onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
                        onSetGrainDirection = onSetGrainDirection,
                        onApplyGrainDirectionSelection = onApplyGrainDirectionSelection,
                        onSetJointType = onSetJointType,
                        onApplyJointTypeSelection = onApplyJointTypeSelection,
                        joineryConnectMode = joineryState.joineryConnectMode,
                        defaultJointType = joineryState.defaultJointType,
                        contactToleranceMm = joineryState.jointContactToleranceMm.toDouble(),
                        isChoolPeekActive = isChoolPeekActive,
                        onToggleChoolPeek = onToggleChoolPeek,
                        onSwapChoolJoint = onSwapChoolJoint,
                        onSetPlainButtChool = onSetPlainButtChool,
                        onOpenChoolSetupDialog = onOpenChoolSetupDialog
                    )
                    selectionState.isRotatePartMode -> RotateModifierContent(
                        selectedPart = selectedPart,
                        effectiveSelectedIds = effectiveSelectedIds,
                        onStepRotatePart = onStepRotatePart,
                        onRotatePartAbsolute = onRotatePartAbsolute,
                        onResetPartTilt = onResetPartTilt,
                        onStepRotateGroup = onStepRotateGroup
                    )
                    selectionState.isTransformGizmoMode -> UniversalGizmoModifierContent(
                        design = design,
                        selectedPart = selectedPart,
                        effectiveSelectedIds = effectiveSelectedIds,
                        unitSystem = activeUnit,
                        ratesMap = ratesMap,
                        currencySymbol = currencySymbol,
                        onNudgeMove = onNudgeMove,
                        onMovePartTo = onMovePartTo,
                        onSnapPart = onSnapPart,
                        onAutoAdjustPart = onAutoAdjustPart,
                        onApplyPartDimensions = onApplyPartDimensions,
                        onApplyGroupDimensions = onApplyGroupDimensions,
                        onApplyOverallDimensions = onApplyOverallDimensions,
                        onOpenBoxResizer = onOpenBoxResizer,
                        onStepRotatePart = onStepRotatePart,
                        onRotatePartAbsolute = onRotatePartAbsolute,
                        onResetPartTilt = onResetPartTilt,
                        onStepRotateGroup = onStepRotateGroup,
                        onSelectPartColor = onSelectPartColor,
                        onResetPartColor = onResetPartColor,
                        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
                        onUpdateEdgeBanding = onUpdateEdgeBanding,
                        onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
                        onSetGrainDirection = onSetGrainDirection,
                        onApplyGrainDirectionSelection = onApplyGrainDirectionSelection,
                        onSetJointType = onSetJointType,
                        onApplyJointTypeSelection = onApplyJointTypeSelection,
                        onMirrorPartX = onMirrorPartX,
                        onToggleLockPart = onToggleLockPart,
                        joineryConnectMode = joineryState.joineryConnectMode,
                        defaultJointType = joineryState.defaultJointType,
                        contactToleranceMm = joineryState.jointContactToleranceMm.toDouble(),
                        isChoolPeekActive = isChoolPeekActive,
                        onToggleChoolPeek = onToggleChoolPeek,
                        onSwapChoolJoint = onSwapChoolJoint,
                        onSetPlainButtChool = onSetPlainButtChool,
                        onOpenChoolSetupDialog = onOpenChoolSetupDialog
                    )
                    selectionState.isMultiSelectMode -> MultiSelectModifierContent(
                        partsCount = design.parts.size,
                        selectedCount = effectiveSelectedIds.size,
                        isAdditiveMarquee = isAdditiveMarquee,
                        onToggleAdditiveMarquee = onToggleAdditiveMarquee,
                        onSelectAllParts = onSelectAllParts,
                        onClearSelection = onClearSelection,
                        onNudgeMove = onNudgeMove,
                        onStepRotateGroup = onStepRotateGroup,
                        onDuplicateSelection = onDuplicateSelection,
                        onDeleteSelection = onDeleteSelection,
                        onOpenBoxResizer = onOpenBoxResizer,
                        design = design,
                        effectiveSelectedIds = effectiveSelectedIds,
                        unitSystem = activeUnit,
                        onApplyGroupDimensions = onApplyGroupDimensions
                    )
                    else -> InspectCameraModifierContent(
                        design = design,
                        activeUnit = activeUnit,
                        selectionState = selectionState,
                        joineryState = joineryState,
                        isChoolPeekActive = isChoolPeekActive,
                        selectedPart = selectedPart,
                        effectiveSelectedIds = effectiveSelectedIds,
                        ratesMap = ratesMap,
                        currencySymbol = currencySymbol,
                        onApplyPartDimensions = onApplyPartDimensions,
                        onApplyGroupDimensions = onApplyGroupDimensions,
                        onApplyOverallDimensions = onApplyOverallDimensions,
                        onOpenBoxResizer = onOpenBoxResizer,
                        onSelectPartColor = onSelectPartColor,
                        onResetPartColor = onResetPartColor,
                        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
                        onUpdateEdgeBanding = onUpdateEdgeBanding,
                        onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
                        onSetGrainDirection = onSetGrainDirection,
                        onApplyGrainDirectionSelection = onApplyGrainDirectionSelection,
                        onSetJointType = onSetJointType,
                        onApplyJointTypeSelection = onApplyJointTypeSelection,
                        onMirrorPartX = onMirrorPartX,
                        onToggleLockPart = onToggleLockPart,
                        onOpenMaterialLibrary = onOpenMaterialLibrary,
                        onOpenHardwareCatalog = onOpenHardwareCatalog,
                        onToggleChoolPeek = onToggleChoolPeek,
                        onSwapChoolJoint = onSwapChoolJoint,
                        onSetPlainButtChool = onSetPlainButtChool,
                        onOpenChoolSetupDialog = onOpenChoolSetupDialog
                    )
                }

                // Consistent Joinery section across Move, Rotate, Scale, All-in-One, Multi-Select & Inspect modes
                if (effectiveSelectedIds.size == 2) {
                    val pairParts = effectiveSelectedIds.mapNotNull { id ->
                        design.parts.firstOrNull { it.id == id }
                    }
                    if (pairParts.size == 2) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        MultiSelectPairJoineryCard(
                            design = design,
                            partA = pairParts[0],
                            partB = pairParts[1],
                            joineryConnectMode = joineryState.joineryConnectMode,
                            defaultJointType = joineryState.defaultJointType,
                            contactToleranceMm = joineryState.jointContactToleranceMm.toDouble(),
                            isPeekActive = isChoolPeekActive,
                            onTogglePeek = onToggleChoolPeek,
                            onSwapJoint = onSwapChoolJoint,
                            onSetPlainButt = onSetPlainButtChool,
                            onOpenSetupDialog = onOpenChoolSetupDialog
                        )
                    }
                } else if (effectiveSelectedIds.size <= 1 && selectedPart != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    SelectedPartChoolJoineryCard(
                        design = design,
                        selectedPart = selectedPart,
                        joineryConnectMode = joineryState.joineryConnectMode,
                        defaultJointType = joineryState.defaultJointType,
                        contactToleranceMm = joineryState.jointContactToleranceMm.toDouble(),
                        isPeekActive = isChoolPeekActive,
                        onTogglePeek = onToggleChoolPeek,
                        onSwapJoint = onSwapChoolJoint,
                        onSetPlainButt = onSetPlainButtChool,
                        onOpenSetupDialog = onOpenChoolSetupDialog
                    )
                }
            }
        }
    }
}
