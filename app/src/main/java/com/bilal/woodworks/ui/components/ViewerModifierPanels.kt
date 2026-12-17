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
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.screens.studio.StudioRotateControlsPanel
import com.bilal.woodworks.ui.viewmodel.EditorUiState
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

        var manualX by remember(selectedPart.id, selectedPart.positionMm.x) {
            mutableStateOf(selectedPart.positionMm.x.roundToInt().toString())
        }
        var manualY by remember(selectedPart.id, selectedPart.positionMm.y) {
            mutableStateOf(selectedPart.positionMm.y.roundToInt().toString())
        }
        var manualZ by remember(selectedPart.id, selectedPart.positionMm.z) {
            mutableStateOf(selectedPart.positionMm.z.roundToInt().toString())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = manualX,
                onValueChange = { manualX = it },
                label = { Text("X mm", maxLines = 1) },
                singleLine = true,
                enabled = !selectedPart.isLocked,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = manualY,
                onValueChange = { manualY = it },
                label = { Text("Y mm", maxLines = 1) },
                singleLine = true,
                enabled = !selectedPart.isLocked,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = manualZ,
                onValueChange = { manualZ = it },
                label = { Text("Z mm", maxLines = 1) },
                singleLine = true,
                enabled = !selectedPart.isLocked,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    onMovePartTo(
                        selectedPart.id,
                        manualX.toDoubleOrNull() ?: selectedPart.positionMm.x,
                        manualY.toDoubleOrNull() ?: selectedPart.positionMm.y,
                        manualZ.toDoubleOrNull() ?: selectedPart.positionMm.z
                    )
                },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
            }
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
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJoineryTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
    isChoolPeekActive: Boolean = false,
    onToggleChoolPeek: () -> Unit = {},
    onSwapChoolJoint: (tenonPartId: String, mortisePartId: String) -> Unit = { _, _ -> },
    onSetPlainButtChool: (partIdA: String, partIdB: String) -> Unit = { _, _ -> },
    onOpenChoolSetupDialog: (TouchJoinCandidate) -> Unit = {}
) {
    if (selectedPart != null && effectiveSelectedIds.size <= 1) {
        var lenMm by remember(selectedPart.id, selectedPart.lengthMm) { mutableDoubleStateOf(selectedPart.lengthMm) }
        var widMm by remember(selectedPart.id, selectedPart.widthMm) { mutableDoubleStateOf(selectedPart.widthMm) }
        var thkMm by remember(selectedPart.id, selectedPart.thicknessMm) { mutableDoubleStateOf(selectedPart.thicknessMm) }
        var qty by remember(selectedPart.id, selectedPart.quantity) { mutableIntStateOf(selectedPart.quantity) }

        val breakdown = remember(design, selectedPart.id, joineryConnectMode, defaultJoineryTemplate) {
            FrameJoineryEngine.computePartBreakdown(
                part = selectedPart,
                joints = FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJoineryTemplate)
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

        SelectedPartChoolJoineryCard(
            design = design,
            selectedPart = selectedPart,
            joineryConnectMode = joineryConnectMode,
            defaultJoineryTemplate = defaultJoineryTemplate,
            isPeekActive = isChoolPeekActive,
            onTogglePeek = onToggleChoolPeek,
            onSwapJoint = onSwapChoolJoint,
            onSetPlainButt = onSetPlainButtChool,
            onOpenSetupDialog = onOpenChoolSetupDialog
        )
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
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onStepRotatePart: (partId: String, axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onRotatePartAbsolute: (partId: String, rx: Double?, ry: Double?, rz: Double?) -> Unit,
    onResetPartTilt: (partId: String) -> Unit,
    onStepRotateGroup: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
    onMirrorPartX: (partId: String) -> Unit,
    onToggleLockPart: (partId: String) -> Unit,
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJoineryTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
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
            onApplyOverallDimensions = onApplyOverallDimensions,
            onSelectPartColor = onSelectPartColor,
            onResetPartColor = onResetPartColor,
            onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
            onUpdateEdgeBanding = onUpdateEdgeBanding,
            onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
            joineryConnectMode = joineryConnectMode,
            defaultJoineryTemplate = defaultJoineryTemplate,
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
    onDeleteSelection: () -> Unit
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
    onApplyOverallDimensions: (wMm: Double, hMm: Double, dMm: Double, tMm: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit,
    onResetPartColor: (partId: String) -> Unit,
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit,
    onUpdateEdgeBanding: (partId: String, spec: EdgeBandingSpec) -> Unit,
    onApplyEdgeBandingSelection: (spec: EdgeBandingSpec) -> Unit,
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
        unitSystem = uiState.activeUnit,
        ratesMap = ratesMap,
        currencySymbol = currencySymbol,
        onApplyPartDimensions = onApplyPartDimensions,
        onApplyOverallDimensions = onApplyOverallDimensions,
        onSelectPartColor = onSelectPartColor,
        onResetPartColor = onResetPartColor,
        onApplyMaterialDefaultColor = onApplyMaterialDefaultColor,
        onUpdateEdgeBanding = onUpdateEdgeBanding,
        onApplyEdgeBandingSelection = onApplyEdgeBandingSelection,
        joineryConnectMode = uiState.joineryConnectMode,
        defaultJoineryTemplate = uiState.defaultJoineryTemplate,
        isChoolPeekActive = uiState.explodedFactor > 0.05f,
        onToggleChoolPeek = onToggleChoolPeek,
        onSwapChoolJoint = onSwapChoolJoint,
        onSetPlainButtChool = onSetPlainButtChool,
        onOpenChoolSetupDialog = onOpenChoolSetupDialog
    )
}
