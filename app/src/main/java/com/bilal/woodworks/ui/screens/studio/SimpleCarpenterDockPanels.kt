package com.bilal.woodworks.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.EdgeBandingSelectorCard
import com.bilal.woodworks.ui.components.GrainDirectionToggleCard
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.components.supportsGrainDirection
import com.bilal.woodworks.ui.components.SelectedPartChoolJoineryCard
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.JoineryState
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.toJoineryState
import com.bilal.woodworks.ui.viewmodel.toSelectionState
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleCarpenterCreateTab(
    hasParts: Boolean,
    onOpenCutDialog: (FreePrimitiveType) -> Unit,
    onAddPreset: (FreePartPreset) -> Unit,
    onAddEvenShelves: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeCategory by remember { mutableStateOf(StudioToolCategory.ALL) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Workshop Shortcuts (Shelves + Ready Assemblies)
        Text(
            text = stringResource(R.string.carpenter_quick_kits),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasParts) {
                listOf(
                    2 to R.string.carpenter_2_shelves,
                    3 to R.string.carpenter_3_shelves,
                    4 to R.string.carpenter_4_shelves
                ).forEach { (count, res) ->
                    FilledTonalButton(
                        onClick = { onAddEvenShelves(count) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("carpenter_shelves_$count")
                    ) {
                        Icon(Icons.Default.ViewStream, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(res), maxLines = 1, softWrap = false)
                    }
                }
            }
            studioPresetTools.forEach { presetTool ->
                OutlinedButton(
                    onClick = { onAddPreset(presetTool.preset) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("carpenter_preset_${presetTool.preset.name.lowercase()}")
                ) {
                    Icon(presetTool.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(presetTool.labelRes), maxLines = 1, softWrap = false)
                }
            }
        }

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioToolCategory.entries.forEach { cat ->
                FilterChip(
                    selected = activeCategory == cat,
                    onClick = { activeCategory = cat },
                    label = { Text(stringResource(cat.labelRes), maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // Material & Shape Tool Grid — tap any tool to open the friendly Cut & Place Card
        val visibleTools = remember(activeCategory) {
            if (activeCategory == StudioToolCategory.ALL) studioPrimitiveTools
            else studioPrimitiveTools.filter { it.category == activeCategory }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            visibleTools.forEach { tool ->
                Surface(
                    onClick = { onOpenCutDialog(tool.primitive) },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(min = 140.dp)
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("carpenter_cut_tool_${tool.primitive.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(tool.swatchHex))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = Color(0xFF1F2937),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Column(modifier = Modifier.widthIn(max = 128.dp)) {
                            Text(
                                text = stringResource(tool.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleCarpenterJoinTab(
    selectedPart: WoodPart?,
    allParts: List<WoodPart>,
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    viewModel: EditorViewModel,
    currencySymbol: String = "Rs",
    modifier: Modifier = Modifier
) {
    SimpleCarpenterJoinTab(
        selectedPart = selectedPart,
        allParts = allParts,
        design = uiState.design,
        activeUnit = uiState.activeUnit,
        joineryState = uiState.toJoineryState(),
        selectionState = uiState.toSelectionState(),
        tapeStepMm = uiState.tapeStepMm,
        isPeekActive = uiState.explodedFactor > 0.05f,
        ratesList = ratesList,
        ratesMap = ratesMap,
        viewModel = viewModel,
        currencySymbol = currencySymbol,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleCarpenterJoinTab(
    selectedPart: WoodPart?,
    allParts: List<WoodPart>,
    design: DesignModel?,
    activeUnit: UnitSystem,
    joineryState: JoineryState,
    selectionState: SelectionState,
    tapeStepMm: Double,
    isPeekActive: Boolean,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    viewModel: EditorViewModel,
    currencySymbol: String = "Rs",
    modifier: Modifier = Modifier
) {
    if (selectedPart == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.carpenter_select_piece_tip),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var lengthMm by remember(selectedPart.id, selectedPart.lengthMm) { mutableDoubleStateOf(selectedPart.lengthMm) }
    var widthMm by remember(selectedPart.id, selectedPart.widthMm) { mutableDoubleStateOf(selectedPart.widthMm) }
    var thickMm by remember(selectedPart.id, selectedPart.thicknessMm) { mutableDoubleStateOf(selectedPart.thicknessMm) }
    var showTiltRow by remember(selectedPart.id) { mutableStateOf(false) }

    val otherParts = remember(allParts, selectedPart.id) { allParts.filter { it.id != selectedPart.id } }
    var joinTargetId by remember(selectedPart.id, otherParts.size) {
        mutableStateOf(otherParts.lastOrNull()?.id)
    }
    var joinTargetMenuOpen by remember { mutableStateOf(false) }
    var matMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. 1-Tap Face Join (On Floor / Top / Left / Right / Front / Back / Fit Inside)
        Text(
            text = stringResource(R.string.carpenter_join_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (otherParts.isNotEmpty()) {
            val anchor = otherParts.firstOrNull { it.id == joinTargetId } ?: otherParts.last()
            Box {
                OutlinedButton(
                    onClick = { joinTargetMenuOpen = true },
                    enabled = !selectedPart.isLocked,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.cut_dialog_join_with)} ${anchor.name}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = joinTargetMenuOpen, onDismissRequest = { joinTargetMenuOpen = false }) {
                    otherParts.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.name) },
                            onClick = {
                                joinTargetId = p.id
                                joinTargetMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val joinActions = buildList {
                add(Triple(CarpenterJoinSide.ON_FLOOR, R.string.join_on_floor, Icons.Default.VerticalAlignBottom))
                if (otherParts.isNotEmpty()) {
                    add(Triple(CarpenterJoinSide.ON_TOP, R.string.join_on_top, Icons.Default.VerticalAlignTop))
                    add(Triple(CarpenterJoinSide.LEFT_SIDE, R.string.join_left_side, Icons.Default.West))
                    add(Triple(CarpenterJoinSide.RIGHT_SIDE, R.string.join_right_side, Icons.Default.East))
                    add(Triple(CarpenterJoinSide.FRONT_FACE, R.string.join_front_face, Icons.Default.SouthWest))
                    add(Triple(CarpenterJoinSide.BACK_FACE, R.string.join_back_face, Icons.Default.NorthEast))
                    add(Triple(CarpenterJoinSide.FIT_INSIDE, R.string.join_fit_inside, Icons.Default.FitScreen))
                }
            }
            joinActions.forEach { (side, labelRes, icon) ->
                FilledTonalButton(
                    onClick = { viewModel.joinFreePartToAnchor(selectedPart.id, joinTargetId, side) },
                    enabled = !selectedPart.isLocked,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("carpenter_join_${side.name.lowercase()}")
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                }
            }
        }

        design?.let { currentDesign ->
            SelectedPartChoolJoineryCard(
                design = currentDesign,
                selectedPart = selectedPart,
                joineryConnectMode = joineryState.joineryConnectMode,
                defaultJointType = joineryState.defaultJointType,
                contactToleranceMm = joineryState.jointContactToleranceMm.toDouble(),
                isPeekActive = isPeekActive,
                onTogglePeek = { viewModel.toggleChoolPeek() },
                onSwapJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
                onSetPlainButt = { idA, idB -> viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT) },
                onOpenSetupDialog = { cand -> viewModel.openChoolAttachPromptForCandidate(cand) }
            )
        }

        HorizontalDivider()

        // 2. Tape-Measure Step Mover
        Text(
            text = stringResource(R.string.carpenter_tape_move_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                3.175 to "1 Sutar",
                12.7 to "1/2\"",
                25.4 to "1\"",
                152.4 to "6\""
            ).forEach { (step, label) ->
                FilterChip(
                    selected = abs(tapeStepMm - step) < 0.5,
                    onClick = { viewModel.setTapeStepMm(step) },
                    label = { Text(label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
        val step = tapeStepMm
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dxMm = -step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_left), maxLines = 1) }
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dxMm = step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_right), maxLines = 1) }
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dyMm = step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_up), maxLines = 1) }
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dyMm = -step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_down), maxLines = 1) }
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dzMm = step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_front), maxLines = 1) }
            OutlinedButton(
                onClick = { viewModel.nudgeFreePart(selectedPart.id, dzMm = -step) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.carpenter_move_back), maxLines = 1) }
        }

        HorizontalDivider()

        // 3. Stand / Lay / Turn 90° (+ Optional Tilt)
        Text(
            text = stringResource(R.string.carpenter_posture_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        val curOrientation = remember(selectedPart.rotationDeg) { FreeDesignEngine.getOrientation(selectedPart) }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                BoardOrientation.FLAT_HORIZONTAL to R.string.posture_flat,
                BoardOrientation.UPRIGHT_SIDE to R.string.posture_stand_side,
                BoardOrientation.UPRIGHT_FRONT to R.string.posture_stand_front
            ).forEach { (ori, labelRes) ->
                FilterChip(
                    selected = curOrientation == ori && abs(selectedPart.tiltRotationDeg.rx) < 0.5 && abs(selectedPart.tiltRotationDeg.ry) < 0.5 && abs(selectedPart.tiltRotationDeg.rz) < 0.5,
                    onClick = {
                        viewModel.updateFreePartGeometry(partId = selectedPart.id, orientation = ori)
                    },
                    enabled = !selectedPart.isLocked,
                    label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
            FilledTonalButton(
                onClick = { viewModel.stepRotateFreePart(selectedPart.id, StudioArrayAxis.Y, 90.0) },
                enabled = !selectedPart.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.carpenter_turn_90), maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { showTiltRow = !showTiltRow },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.carpenter_tilt_optional), maxLines = 1, softWrap = false)
            }
        }
        if (showTiltRow) {
            StudioRotateControlsPanel(
                part = selectedPart,
                onRotateAbsolute = { rx, ry, rz -> viewModel.rotateFreePartTilt(selectedPart.id, rx, ry, rz) },
                onStepRotate = { axis, delta -> viewModel.stepRotateFreePart(selectedPart.id, axis, delta) },
                onResetTilt = { viewModel.resetFreePartTilt(selectedPart.id) },
                compact = true
            )
        }

        HorizontalDivider()

        // 4. Cut Size Edit (L x W x T) + Material & Color
        UnitSelectorRow(
            selectedUnit = activeUnit,
            onSelectUnit = { viewModel.setActiveUnit(it) }
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_length),
            valueMm = lengthMm,
            unitSystem = activeUnit,
            onValueMmChange = { lengthMm = it },
            testTagPrefix = "carpenter_edit_len"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_width),
            valueMm = widthMm,
            unitSystem = activeUnit,
            onValueMmChange = { widthMm = it },
            testTagPrefix = "carpenter_edit_wid"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_thickness),
            valueMm = thickMm,
            unitSystem = activeUnit,
            onValueMmChange = { thickMm = it },
            testTagPrefix = "carpenter_edit_thk"
        )
        Button(
            onClick = {
                viewModel.updateFreePartGeometry(
                    partId = selectedPart.id,
                    lengthMm = lengthMm,
                    widthMm = widthMm,
                    thicknessMm = thickMm
                )
            },
            enabled = !selectedPart.isLocked,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("carpenter_apply_size_btn")
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_apply))
        }

        val eligibleRates = remember(ratesList, selectedPart.materialCategory) {
            ratesList.filter { it.category == selectedPart.materialCategory }.ifEmpty { ratesList }
        }
        Box {
            OutlinedButton(
                onClick = { matMenuOpen = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${ratesMap[selectedPart.materialId]?.name ?: selectedPart.materialId}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = matMenuOpen, onDismissRequest = { matMenuOpen = false }) {
                eligibleRates.forEach { r ->
                    DropdownMenuItem(
                        text = { Text("${r.name} (${r.defaultThicknessMm.roundToInt()}mm)") },
                        onClick = {
                            viewModel.updatePartOverride(
                                partId = selectedPart.id,
                                materialId = r.id,
                                thicknessMm = if (r.defaultThicknessMm > 0) r.defaultThicknessMm else selectedPart.thicknessMm
                            )
                            matMenuOpen = false
                        }
                    )
                }
            }
        }

        val materialDefaultHex = ratesMap[selectedPart.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(selectedPart.materialId, selectedPart.materialCategory)
        MaterialColorSelectorBlock(
            category = selectedPart.materialCategory,
            currentColorHex = selectedPart.customColorHex ?: materialDefaultHex,
            defaultColorHex = materialDefaultHex,
            isUsingCustomPartOverride = selectedPart.customColorHex != null,
            onSelectColorHex = { hex -> viewModel.updatePartOverride(selectedPart.id, customColorHex = hex) },
            onResetDefault = { viewModel.updatePartOverride(selectedPart.id, clearCustomColor = true) },
            showApplyToAllMaterialOption = ratesMap.containsKey(selectedPart.materialId),
            onApplyAsMaterialDefault = { hex ->
                viewModel.updateMaterialDefaultColor(selectedPart.materialId, hex)
                viewModel.updatePartOverride(selectedPart.id, clearCustomColor = true)
            }
        )

        if (supportsGrainDirection(selectedPart)) {
            val selectedCount = if (selectionState.selectedPartIds.isNotEmpty()) selectionState.selectedPartIds.size else 1
            GrainDirectionToggleCard(
                currentGrain = selectedPart.grainDirection,
                selectedPartsCount = selectedCount,
                onSelectGrain = { grain ->
                    viewModel.updatePartOverride(selectedPart.id, grainDirection = grain)
                },
                onApplyToAllSelected = { grain ->
                    viewModel.setSelectionGrainDirection(grain)
                },
                testTagPrefix = "carpenter_grain_toggle"
            )
        }

        if (com.bilal.woodworks.ui.components.supportsWoodJointType(selectedPart)) {
            val selectedCount = if (selectionState.selectedPartIds.isNotEmpty()) selectionState.selectedPartIds.size else 1
            com.bilal.woodworks.ui.components.WoodJointSelectorCard(
                currentJoint = selectedPart.jointType,
                selectedPartsCount = selectedCount,
                onSelectJoint = { joint ->
                    viewModel.updatePartOverride(selectedPart.id, jointType = joint)
                },
                onApplyToAllSelected = { joint ->
                    viewModel.setSelectionJointType(joint)
                },
                testTagPrefix = "carpenter_joint_selector"
            )
        }

        if (EdgeBandingCatalog.supportsEdgeBanding(selectedPart)) {
            val selectedCount = if (selectionState.selectedPartIds.isNotEmpty()) selectionState.selectedPartIds.size else 1
            EdgeBandingSelectorCard(
                part = selectedPart,
                ratesMap = ratesMap,
                currencySymbol = currencySymbol,
                unitSystem = activeUnit,
                selectedPartsCount = selectedCount,
                onUpdateEdgeBanding = { ebSpec ->
                    viewModel.updatePartOverride(selectedPart.id, edgeBanding = ebSpec)
                },
                onApplyToAllSelected = { ebSpec ->
                    viewModel.applyEdgeBandingToSelection(ebSpec)
                }
            )
        }

        HorizontalDivider()

        // 5. Repeat & Mirror + Lock / Delete
        Text(
            text = stringResource(R.string.carpenter_repeat_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { viewModel.mirrorFreePartX(selectedPart.id) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.carpenter_pair_mirror), maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { viewModel.duplicateFreePart(selectedPart.id) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_copy), maxLines = 1, softWrap = false)
            }
        }
        StudioArrayBuilderCard(
            part = selectedPart,
            onCreateArray = { count, axis, gapMm ->
                viewModel.arrayFreePart(selectedPart.id, count, axis, gapMm)
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.toggleFreePartLock(selectedPart.id) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(if (selectedPart.isLocked) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (selectedPart.isLocked) "Unlock" else "Lock", maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.removeFreePart(selectedPart.id) },
                enabled = !selectedPart.isLocked,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_delete), maxLines = 1)
            }
        }
    }
}
