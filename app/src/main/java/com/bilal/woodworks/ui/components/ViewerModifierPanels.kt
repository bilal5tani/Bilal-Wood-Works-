package com.bilal.woodworks.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.TouchJoinCandidate
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.screens.studio.StudioRotateControlsPanel
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.JoineryState
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.toJoineryState
import com.bilal.woodworks.ui.viewmodel.toSelectionState
import kotlin.math.roundToInt

private enum class GizmoModifierTab(val labelRes: Int) {
    MOVE(R.string.modifier_gizmo_tab_move),
    SCALE(R.string.modifier_gizmo_tab_scale),
    ROTATE(R.string.modifier_gizmo_tab_rotate),
    STYLE(R.string.modifier_gizmo_tab_style)
}

@Composable
internal fun MoveModifierContent(
    selectedPart: WoodPart?,
    isGroupMulti: Boolean,
    hasSelection: Boolean,
    unitSystem: UnitSystem,
    onNudgeMove: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onMovePartTo: (partId: String, xMm: Double, yMm: Double, zMm: Double) -> Unit,
    onSnapPart: (partId: String, target: SnapTarget) -> Unit,
    onAutoAdjustPart: (partId: String) -> Unit
) {
    if (!hasSelection) {
        Text(
            text = stringResource(R.string.tap_part_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    MovePrecisionPadBlock(
        hasSingleSelection = !isGroupMulti && selectedPart != null,
        onNudge = onNudgeMove,
        onAutoAdjust = { selectedPart?.let { onAutoAdjustPart(it.id) } },
        onSnapFloor = { selectedPart?.let { onSnapPart(it.id, SnapTarget.FLOOR) } }
    )

    if (!isGroupMulti && selectedPart != null) {
        val xStr = UnitConverter.format(selectedPart.positionMm.x, unitSystem)
        val yStr = UnitConverter.format(selectedPart.positionMm.y, unitSystem)
        val zStr = UnitConverter.format(selectedPart.positionMm.z, unitSystem)
        Text(
            text = "X: $xStr  •  Y: $yStr  •  Z: $zStr",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )

        var manualXMm by remember(selectedPart.id, selectedPart.positionMm.x) {
            mutableDoubleStateOf(selectedPart.positionMm.x)
        }
        var manualYMm by remember(selectedPart.id, selectedPart.positionMm.y) {
            mutableDoubleStateOf(selectedPart.positionMm.y)
        }
        var manualZMm by remember(selectedPart.id, selectedPart.positionMm.z) {
            mutableDoubleStateOf(selectedPart.positionMm.z)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumericStepperField(
                prefixLabel = "X",
                value = manualXMm,
                onValueChange = { manualXMm = it },
                enabled = !selectedPart.isLocked,
                stepAmount = 5.0,
                resetKey = selectedPart.id to selectedPart.positionMm.x,
                testTag = "mod_move_x",
                modifier = Modifier.weight(1f)
            )
            NumericStepperField(
                prefixLabel = "Y",
                value = manualYMm,
                onValueChange = { manualYMm = it },
                enabled = !selectedPart.isLocked,
                stepAmount = 5.0,
                resetKey = selectedPart.id to selectedPart.positionMm.y,
                testTag = "mod_move_y",
                modifier = Modifier.weight(1f)
            )
            NumericStepperField(
                prefixLabel = "Z",
                value = manualZMm,
                onValueChange = { manualZMm = it },
                enabled = !selectedPart.isLocked,
                stepAmount = 5.0,
                resetKey = selectedPart.id to selectedPart.positionMm.z,
                testTag = "mod_move_z",
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = {
                onMovePartTo(selectedPart.id, manualXMm, manualYMm, manualZMm)
            },
            enabled = !selectedPart.isLocked,
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("mod_move_apply_btn")
        ) {
            Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                SnapTarget.FLOOR to R.string.snap_to_floor,
                SnapTarget.ON_TOP_NEIGHBOR to R.string.snap_on_top,
                SnapTarget.UNDER_NEIGHBOR to R.string.snap_under,
                SnapTarget.LEFT_NEIGHBOR to R.string.snap_to_left,
                SnapTarget.RIGHT_NEIGHBOR to R.string.snap_to_right,
                SnapTarget.FRONT_FLUSH to R.string.snap_front_flush,
                SnapTarget.BACK_FLUSH to R.string.snap_back_flush,
                SnapTarget.CENTER_X to R.string.snap_center_x,
                SnapTarget.CENTER_Z to R.string.snap_center_z
            ).forEach { (target, labelRes) ->
                OutlinedButton(
                    onClick = { onSnapPart(selectedPart.id, target) },
                    enabled = !selectedPart.isLocked,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
internal fun ScaleModifierContent(
    design: DesignModel,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    unitSystem: UnitSystem,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    onApplyPartDimensions: (partId: String, lMm: Double, wMm: Double, tMm: Double, qty: Int) -> Unit,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> },
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    isEdgeEditModeActive: Boolean = false,
    onOpenBoxResizer: () -> Unit = {},
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
    onSetGrainDirection: (partId: String, grain: GrainDirection) -> Unit = { _, _ -> },
    onApplyGrainDirectionSelection: (grain: GrainDirection) -> Unit = {},
    onSetJointType: (partId: String, joint: JointType) -> Unit = { _, _ -> },
    onApplyJointTypeSelection: (joint: JointType) -> Unit = {},
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    isChoolPeekActive: Boolean = false,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {}
) {
    if (effectiveSelectedIds.size > 1) {
        val groupParts = remember(design.parts, effectiveSelectedIds) {
            design.parts.filter { it.id in effectiveSelectedIds }
        }
        val groupBox = remember(groupParts) {
            FreeDesignEngine.computeGroupBoundingBoxMm(groupParts)
        }
        if (groupBox != null) {
            val (_, dims) = groupBox
            var proportionalLock by remember { mutableStateOf(true) }
            var grpWMm by remember(dims.widthX, effectiveSelectedIds) { mutableDoubleStateOf(dims.widthX) }
            var grpHMm by remember(dims.heightY, effectiveSelectedIds) { mutableDoubleStateOf(dims.heightY) }
            var grpDMm by remember(dims.depthZ, effectiveSelectedIds) { mutableDoubleStateOf(dims.depthZ) }
            val hasUnlocked = groupParts.any { !it.isLocked }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.group_resize_title, effectiveSelectedIds.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FilterChip(
                    selected = proportionalLock,
                    onClick = { proportionalLock = !proportionalLock },
                    leadingIcon = {
                        Icon(
                            imageVector = if (proportionalLock) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(stringResource(R.string.resizer_uniform_lock), maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("mod_group_proportional_chip")
                )
            }

            UnitDimensionInput(
                label = stringResource(R.string.dim_width),
                valueMm = grpWMm,
                unitSystem = unitSystem,
                onValueMmChange = { nextW ->
                    val clampedW = nextW.coerceAtLeast(20.0)
                    if (proportionalLock && dims.widthX > 1.0) {
                        val ratio = clampedW / dims.widthX
                        grpHMm = (dims.heightY * ratio).coerceAtLeast(20.0)
                        grpDMm = (dims.depthZ * ratio).coerceAtLeast(20.0)
                    }
                    grpWMm = clampedW
                },
                testTagPrefix = "mod_grp_w"
            )
            UnitDimensionInput(
                label = stringResource(R.string.dim_height),
                valueMm = grpHMm,
                unitSystem = unitSystem,
                onValueMmChange = { nextH ->
                    val clampedH = nextH.coerceAtLeast(20.0)
                    if (proportionalLock && dims.heightY > 1.0) {
                        val ratio = clampedH / dims.heightY
                        grpWMm = (dims.widthX * ratio).coerceAtLeast(20.0)
                        grpDMm = (dims.depthZ * ratio).coerceAtLeast(20.0)
                    }
                    grpHMm = clampedH
                },
                testTagPrefix = "mod_grp_h"
            )
            UnitDimensionInput(
                label = stringResource(R.string.dim_depth),
                valueMm = grpDMm,
                unitSystem = unitSystem,
                onValueMmChange = { nextD ->
                    val clampedD = nextD.coerceAtLeast(20.0)
                    if (proportionalLock && dims.depthZ > 1.0) {
                        val ratio = clampedD / dims.depthZ
                        grpWMm = (dims.widthX * ratio).coerceAtLeast(20.0)
                        grpHMm = (dims.heightY * ratio).coerceAtLeast(20.0)
                    }
                    grpDMm = clampedD
                },
                testTagPrefix = "mod_grp_d"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenBoxResizer,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mod_group_open_resizer_btn")
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.group_resize_open_box), maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { onApplyGroupDimensions(grpWMm, grpHMm, grpDMm) },
                    enabled = hasUnlocked,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mod_apply_group_dims_btn")
                ) {
                    Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
                }
            }
        }
    } else if (selectedPart != null && effectiveSelectedIds.size <= 1) {
        var lenMm by remember(selectedPart.id, selectedPart.lengthMm) { mutableDoubleStateOf(selectedPart.lengthMm) }
        var widMm by remember(selectedPart.id, selectedPart.widthMm) { mutableDoubleStateOf(selectedPart.widthMm) }
        var thkMm by remember(selectedPart.id, selectedPart.thicknessMm) { mutableDoubleStateOf(selectedPart.thicknessMm) }
        var qty by remember(selectedPart.id, selectedPart.quantity) { mutableIntStateOf(selectedPart.quantity) }

        val isCustomSpec = design.spec is com.bilal.woodworks.domain.model.ProductSpec.CustomSpec
        val breakdown = remember(
            design.parts,
            design.choolJointAssignments,
            isCustomSpec,
            selectedPart.id,
            joineryConnectMode,
            defaultJointType,
            contactToleranceMm
        ) {
            FrameJoineryEngine.computePartBreakdown(
                part = selectedPart,
                joints = FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJointType, contactToleranceMm)
            )
        }
        if (breakdown.totalChoolLengthMm > 0.5) {
            val clearTxt = "${UnitConverter.format(breakdown.clearLengthMm, unitSystem)} × " +
                "${UnitConverter.format(breakdown.clearWidthMm, unitSystem)} × " +
                UnitConverter.format(breakdown.clearHeightMm, unitSystem)
            Text(
                text = "${stringResource(R.string.inspect_chool_length)}: ${UnitConverter.format(breakdown.totalChoolLengthMm, unitSystem)} • $clearTxt",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        UnitDimensionInput(stringResource(R.string.dim_length), lenMm, unitSystem, { lenMm = it }, testTagPrefix = "mod_part_len")
        UnitDimensionInput(stringResource(R.string.dim_width), widMm, unitSystem, { widMm = it }, testTagPrefix = "mod_part_wid")
        UnitDimensionInput(stringResource(R.string.dim_thickness), thkMm, unitSystem, { thkMm = it }, testTagPrefix = "mod_part_thk")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.part_qty_label), style = MaterialTheme.typography.labelLarge)
                FilledTonalIconButton(onClick = { if (qty > 1) qty-- }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                }
                Text(qty.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FilledTonalIconButton(onClick = { qty++ }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!isEdgeEditModeActive) {
                    FilledTonalButton(
                        onClick = onOpenBoxResizer,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("mod_part_open_resizer_btn")
                    ) {
                        Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.group_resize_open_box), maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = { onApplyPartDimensions(selectedPart.id, lenMm, widMm, thkMm, qty) },
                    enabled = !selectedPart.isLocked,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mod_apply_part_dims_btn")
                ) {
                    Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
                }
            }
        }

        val matDefaultHex = ratesMap[selectedPart.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(selectedPart.materialId, selectedPart.materialCategory)
        MaterialColorSelectorBlock(
            category = selectedPart.materialCategory,
            currentColorHex = selectedPart.customColorHex ?: matDefaultHex,
            defaultColorHex = matDefaultHex,
            isUsingCustomPartOverride = selectedPart.customColorHex != null,
            onSelectColorHex = { hex -> onSelectPartColor(selectedPart.id, hex) },
            onResetDefault = { onResetPartColor(selectedPart.id) },
            showApplyToAllMaterialOption = ratesMap.containsKey(selectedPart.materialId),
            onApplyAsMaterialDefault = { hex ->
                onApplyMaterialDefaultColor(selectedPart.materialId, hex)
                onResetPartColor(selectedPart.id)
            }
        )

        if (supportsGrainDirection(selectedPart)) {
            GrainDirectionToggleCard(
                currentGrain = selectedPart.grainDirection,
                selectedPartsCount = effectiveSelectedIds.size.coerceAtLeast(1),
                onSelectGrain = { grain -> onSetGrainDirection(selectedPart.id, grain) },
                onApplyToAllSelected = onApplyGrainDirectionSelection,
                testTagPrefix = "mod_grain_toggle"
            )
        }

        if (supportsWoodJointType(selectedPart)) {
            WoodJointSelectorCard(
                currentJoint = selectedPart.jointType,
                selectedPartsCount = effectiveSelectedIds.size.coerceAtLeast(1),
                onSelectJoint = { joint -> onSetJointType(selectedPart.id, joint) },
                onApplyToAllSelected = onApplyJointTypeSelection,
                testTagPrefix = "mod_joint_selector"
            )
        }

        if (EdgeBandingCatalog.supportsEdgeBanding(selectedPart)) {
            EdgeBandingSelectorCard(
                part = selectedPart,
                ratesMap = ratesMap,
                currencySymbol = currencySymbol,
                unitSystem = unitSystem,
                selectedPartsCount = effectiveSelectedIds.size.coerceAtLeast(1),
                onUpdateEdgeBanding = { eb -> onUpdateEdgeBanding(selectedPart.id, eb) },
                onApplyToAllSelected = onApplyEdgeBandingSelection
            )
        }
    } else {
        var wMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallWidthMm) }
        var hMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallHeightMm) }
        var dMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallDepthMm) }
        var tMm by remember(design.spec) { mutableDoubleStateOf(design.spec.primaryThicknessMm) }

        UnitDimensionInput(stringResource(R.string.dim_width), wMm, unitSystem, { wMm = it }, testTagPrefix = "mod_all_w")
        UnitDimensionInput(stringResource(R.string.dim_height), hMm, unitSystem, { hMm = it }, testTagPrefix = "mod_all_h")
        UnitDimensionInput(stringResource(R.string.dim_depth), dMm, unitSystem, { dMm = it }, testTagPrefix = "mod_all_d")
        UnitDimensionInput(stringResource(R.string.dim_thickness), tMm, unitSystem, { tMm = it }, testTagPrefix = "mod_all_t")
        Button(
            onClick = { onApplyOverallDimensions(wMm, hMm, dMm, tMm) },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("mod_apply_overall_dims_btn")
        ) {
            Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
internal fun RotateModifierContent(
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    onStepRotatePart: (partId: String, axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onRotatePartAbsolute: (partId: String, rx: Double?, ry: Double?, rz: Double?) -> Unit,
    onResetPartTilt: (partId: String) -> Unit,
    onStepRotateGroup: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit
) {
    if (effectiveSelectedIds.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioArrayAxis.entries.forEach { axis ->
                OutlinedButton(
                    onClick = { onStepRotateGroup(axis, -15.0) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("${axis.name} -15°", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { onStepRotateGroup(axis, 15.0) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("${axis.name} +15°", maxLines = 1, softWrap = false)
                }
            }
        }
        return
    }
    if (selectedPart == null) {
        Text(
            text = stringResource(R.string.tap_part_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    StudioRotateControlsPanel(
        part = selectedPart,
        onRotateAbsolute = { rx, ry, rz -> onRotatePartAbsolute(selectedPart.id, rx, ry, rz) },
        onStepRotate = { axis, delta -> onStepRotatePart(selectedPart.id, axis, delta) },
        onResetTilt = { onResetPartTilt(selectedPart.id) },
        compact = true
    )
}

@Composable
internal fun UniversalGizmoModifierContent(
    design: DesignModel,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    unitSystem: UnitSystem,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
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
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    isChoolPeekActive: Boolean = false,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(GizmoModifierTab.SCALE) }

    TabRow(selectedTabIndex = activeTab.ordinal, divider = {}) {
        GizmoModifierTab.entries.forEach { tab ->
            Tab(
                selected = activeTab == tab,
                onClick = { activeTab = tab },
                text = { Text(stringResource(tab.labelRes), maxLines = 1, softWrap = false) }
            )
        }
    }

    when (activeTab) {
        GizmoModifierTab.MOVE -> MoveModifierContent(
            selectedPart = selectedPart,
            isGroupMulti = effectiveSelectedIds.size > 1,
            hasSelection = effectiveSelectedIds.isNotEmpty(),
            unitSystem = unitSystem,
            onNudgeMove = onNudgeMove,
            onMovePartTo = onMovePartTo,
            onSnapPart = onSnapPart,
            onAutoAdjustPart = onAutoAdjustPart
        )
        GizmoModifierTab.SCALE -> ScaleModifierContent(
            design = design,
            selectedPart = selectedPart,
            effectiveSelectedIds = effectiveSelectedIds,
            unitSystem = unitSystem,
            ratesMap = ratesMap,
            currencySymbol = currencySymbol,
            onApplyPartDimensions = onApplyPartDimensions,
            onApplyGroupDimensions = onApplyGroupDimensions,
            onApplyOverallDimensions = onApplyOverallDimensions,
            isEdgeEditModeActive = false,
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
            joineryConnectMode = joineryConnectMode,
            defaultJointType = defaultJointType,
            contactToleranceMm = contactToleranceMm,
            isChoolPeekActive = isChoolPeekActive,
            onToggleChoolPeek = onToggleChoolPeek,
            onSwapChoolJoint = onSwapChoolJoint,
            onSetPlainButtChool = onSetPlainButtChool,
            onOpenChoolSetupDialog = onOpenChoolSetupDialog
        )
        GizmoModifierTab.ROTATE -> RotateModifierContent(
            selectedPart = selectedPart,
            effectiveSelectedIds = effectiveSelectedIds,
            onStepRotatePart = onStepRotatePart,
            onRotatePartAbsolute = onRotatePartAbsolute,
            onResetPartTilt = onResetPartTilt,
            onStepRotateGroup = onStepRotateGroup
        )
        GizmoModifierTab.STYLE -> {
            if (selectedPart != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { onMirrorPartX(selectedPart.id) }) {
                        Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.mirror_x), maxLines = 1, softWrap = false)
                    }
                    FilterChip(
                        selected = selectedPart.isLocked,
                        onClick = { onToggleLockPart(selectedPart.id) },
                        leadingIcon = {
                            Icon(
                                if (selectedPart.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                stringResource(if (selectedPart.isLocked) R.string.unlock_part else R.string.lock_part),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
                val matDefaultHex = ratesMap[selectedPart.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(selectedPart.materialId, selectedPart.materialCategory)
                MaterialColorSelectorBlock(
                    category = selectedPart.materialCategory,
                    currentColorHex = selectedPart.customColorHex ?: matDefaultHex,
                    defaultColorHex = matDefaultHex,
                    isUsingCustomPartOverride = selectedPart.customColorHex != null,
                    onSelectColorHex = { hex -> onSelectPartColor(selectedPart.id, hex) },
                    onResetDefault = { onResetPartColor(selectedPart.id) },
                    showApplyToAllMaterialOption = ratesMap.containsKey(selectedPart.materialId),
                    onApplyAsMaterialDefault = { hex ->
                        onApplyMaterialDefaultColor(selectedPart.materialId, hex)
                        onResetPartColor(selectedPart.id)
                    }
                )
                if (supportsGrainDirection(selectedPart)) {
                    GrainDirectionToggleCard(
                        currentGrain = selectedPart.grainDirection,
                        selectedPartsCount = effectiveSelectedIds.size.coerceAtLeast(1),
                        onSelectGrain = { grain -> onSetGrainDirection(selectedPart.id, grain) },
                        onApplyToAllSelected = onApplyGrainDirectionSelection,
                        testTagPrefix = "gizmo_style_grain_toggle"
                    )
                }
                if (supportsWoodJointType(selectedPart)) {
                    WoodJointSelectorCard(
                        currentJoint = selectedPart.jointType,
                        selectedPartsCount = effectiveSelectedIds.size.coerceAtLeast(1),
                        onSelectJoint = { joint -> onSetJointType(selectedPart.id, joint) },
                        onApplyToAllSelected = onApplyJointTypeSelection,
                        testTagPrefix = "gizmo_style_joint_selector"
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.tap_part_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun MultiSelectModifierContent(
    partsCount: Int,
    selectedCount: Int,
    isAdditiveMarquee: Boolean,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onNudgeMove: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onStepRotateGroup: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onOpenBoxResizer: () -> Unit = {},
    design: DesignModel? = null,
    effectiveSelectedIds: Set<String> = emptySet(),
    unitSystem: UnitSystem = UnitSystem.MM,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = isAdditiveMarquee,
            onClick = onToggleAdditiveMarquee,
            label = { Text(stringResource(R.string.multi_select_add_mode), maxLines = 1, softWrap = false) }
        )
        if (partsCount > 1) {
            OutlinedButton(onClick = onSelectAllParts, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Text(stringResource(R.string.select_all_parts), maxLines = 1, softWrap = false)
            }
        }
        if (selectedCount > 0) {
            FilledTonalButton(
                onClick = onOpenBoxResizer,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("multi_open_resizer_btn")
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.group_resize_open_box), maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Text(stringResource(R.string.clear_selection), maxLines = 1, softWrap = false)
            }
            FilledTonalButton(onClick = onDuplicateSelection, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.group_duplicate), maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onDeleteSelection,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.group_delete), maxLines = 1, softWrap = false)
            }
        }
    }

    if (selectedCount > 1 && design != null) {
        ScaleModifierContent(
            design = design,
            selectedPart = null,
            effectiveSelectedIds = effectiveSelectedIds,
            unitSystem = unitSystem,
            ratesMap = emptyMap(),
            currencySymbol = "",
            onApplyPartDimensions = { _, _, _, _, _ -> },
            onApplyGroupDimensions = onApplyGroupDimensions,
            onApplyOverallDimensions = { _, _, _, _ -> },
            isEdgeEditModeActive = false,
            onOpenBoxResizer = onOpenBoxResizer,
            onSelectPartColor = { _, _ -> },
            onResetPartColor = {},
            onApplyMaterialDefaultColor = { _, _ -> },
            onUpdateEdgeBanding = { _, _ -> },
            onApplyEdgeBandingSelection = {}
        )
    }

    if (selectedCount > 0) {
        MovePrecisionPadBlock(
            hasSingleSelection = false,
            onNudge = onNudgeMove,
            onAutoAdjust = {},
            onSnapFloor = {}
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioArrayAxis.entries.forEach { axis ->
                OutlinedButton(
                    onClick = { onStepRotateGroup(axis, -15.0) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("${axis.name} -15°", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onStepRotateGroup(axis, 15.0) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("${axis.name} +15°", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
internal fun InspectCameraModifierContent(
    design: DesignModel,
    uiState: EditorUiState,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    onApplyPartDimensions: (partId: String, lMm: Double, wMm: Double, tMm: Double, qty: Int) -> Unit,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> },
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onOpenBoxResizer: () -> Unit = {},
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
    onOpenMaterialLibrary: () -> Unit,
    onOpenHardwareCatalog: () -> Unit,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {}
) {
    InspectCameraModifierContent(
        design = design,
        activeUnit = uiState.activeUnit,
        selectionState = uiState.toSelectionState(),
        joineryState = uiState.toJoineryState(),
        isChoolPeekActive = uiState.explodedFactor > 0.05f,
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

@Composable
internal fun InspectCameraModifierContent(
    design: DesignModel,
    activeUnit: UnitSystem,
    selectionState: SelectionState,
    joineryState: JoineryState,
    isChoolPeekActive: Boolean,
    selectedPart: WoodPart?,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    onApplyPartDimensions: (partId: String, lMm: Double, wMm: Double, tMm: Double, qty: Int) -> Unit,
    onApplyGroupDimensions: (newWidthXMm: Double, newHeightYMm: Double, newDepthZMm: Double) -> Unit = { _, _, _ -> },
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onOpenBoxResizer: () -> Unit = {},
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
    onOpenMaterialLibrary: () -> Unit,
    onOpenHardwareCatalog: () -> Unit,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {}
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(onClick = onOpenMaterialLibrary) {
            Icon(Icons.Default.Texture, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.material_library_title), maxLines = 1, softWrap = false)
        }
        FilledTonalButton(onClick = onOpenHardwareCatalog) {
            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.hardware_catalog_title), maxLines = 1, softWrap = false)
        }
        if (selectedPart != null) {
            FilledTonalButton(onClick = { onMirrorPartX(selectedPart.id) }) {
                Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.mirror_x), maxLines = 1, softWrap = false)
            }
            FilterChip(
                selected = selectedPart.isLocked,
                onClick = { onToggleLockPart(selectedPart.id) },
                label = {
                    Text(
                        stringResource(if (selectedPart.isLocked) R.string.unlock_part else R.string.lock_part),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
    }

    ScaleModifierContent(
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
}
