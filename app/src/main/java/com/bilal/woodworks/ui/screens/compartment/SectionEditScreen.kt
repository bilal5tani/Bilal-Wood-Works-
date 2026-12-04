package com.bilal.woodworks.ui.screens.compartment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.*
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SectionEditScreen(
    uiState: EditorUiState,
    settings: AppSettings,
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val design = uiState.design
    val spec = design?.spec

    val screenTitle = when (spec) {
        is ProductSpec.AlmariSpec -> stringResource(R.string.compartment_screen_title)
        is ProductSpec.DoorChowkhatSpec -> stringResource(R.string.door_panel_screen_title)
        is ProductSpec.TableSpec -> stringResource(R.string.table_parts_screen_title)
        is ProductSpec.ChairSpec -> stringResource(R.string.chair_edit_title)
        is ProductSpec.StoolSpec -> stringResource(R.string.stool_edit_title)
        is ProductSpec.BedSpec -> stringResource(R.string.bed_edit_title)
        is ProductSpec.WindowFrameSpec -> stringResource(R.string.window_edit_title)
        is ProductSpec.KitchenCabinetSpec -> stringResource(R.string.kitchen_edit_title)
        is ProductSpec.ShelfRackSpec -> stringResource(R.string.rack_edit_title)
        is ProductSpec.CustomSpec -> stringResource(R.string.free_design_edit_title)
        null -> stringResource(R.string.compartment_screen_title)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(screenTitle, maxLines = 1)
                        uiState.costBreakdown?.let { cost ->
                            Text(
                                text = "${settings.currencySymbol} ${cost.finalTotal.roundToInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undo() }, enabled = uiState.canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.action_undo))
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = uiState.canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.action_redo))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (spec == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UnitSelectorRow(
                selectedUnit = uiState.activeUnit,
                onSelectUnit = { viewModel.setActiveUnit(it) }
            )

            uiState.blockedReason?.let { reason ->
                BlockedReasonBanner(
                    reason = reason,
                    unitSystem = uiState.activeUnit,
                    onDismiss = { viewModel.clearBlockedReason() }
                )
            }

            uiState.suggestions.forEach { suggestion ->
                ShopSuggestionBanner(
                    suggestion = suggestion,
                    unitSystem = uiState.activeUnit,
                    onAccept = { viewModel.acceptSuggestion(suggestion) },
                    onDismiss = { viewModel.dismissSuggestion(suggestion) }
                )
            }

            when (spec) {
                is ProductSpec.AlmariSpec -> AlmariCompartmentEditor(spec, uiState, viewModel)
                is ProductSpec.DoorChowkhatSpec -> DoorPanelEditor(spec, uiState, viewModel)
                is ProductSpec.TableSpec -> TablePartsEditor(spec, uiState, viewModel)
                is ProductSpec.ChairSpec -> ChairEditor(spec, uiState, viewModel)
                is ProductSpec.StoolSpec -> StoolEditor(spec, viewModel)
                is ProductSpec.BedSpec -> BedEditor(spec, viewModel)
                is ProductSpec.WindowFrameSpec -> WindowPanesEditor(spec, uiState, viewModel)
                is ProductSpec.KitchenCabinetSpec -> KitchenUnitsEditor(spec, uiState, viewModel)
                is ProductSpec.ShelfRackSpec -> RackGridEditor(spec, uiState, viewModel)
                is ProductSpec.CustomSpec -> FreeDesignPartsEditor(spec, uiState, viewModel)
            }

            if (spec !is ProductSpec.CustomSpec) {
                var showConvertConfirm by remember { mutableStateOf(false) }
                HorizontalDivider()
                OutlinedButton(
                    onClick = { showConvertConfirm = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("section_convert_free_btn")
                ) {
                    Icon(Icons.Default.DesignServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.convert_to_free_design),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showConvertConfirm) {
                    AlertDialog(
                        onDismissRequest = { showConvertConfirm = false },
                        title = { Text(stringResource(R.string.convert_to_free_design)) },
                        text = { Text(stringResource(R.string.convert_free_design_msg)) },
                        confirmButton = {
                            Button(onClick = {
                                showConvertConfirm = false
                                viewModel.convertToFreeDesign()
                            }) {
                                Text(stringResource(R.string.action_apply))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showConvertConfirm = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlmariCompartmentEditor(
    spec: ProductSpec.AlmariSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    val selectedId = uiState.selectedCompartmentId ?: spec.compartments.firstOrNull()?.id
    val selectedComp = spec.compartments.firstOrNull { it.id == selectedId }

    // Front View Interactive Schematic
    Text("Front View — Tap any Khana", style = MaterialTheme.typography.titleSmall)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val totalInner = spec.compartments.sumOf { it.widthMm }.coerceAtLeast(1.0)
                spec.compartments.forEach { comp ->
                    val weight = (comp.widthMm / totalInner).toFloat().coerceAtLeast(0.1f)
                    val isSelected = comp.id == selectedComp?.id
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .clickable { viewModel.selectCompartment(comp.id) }
                            .testTag("front_khana_${comp.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(comp.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                if (comp.isLocked) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.locked_label), modifier = Modifier.size(12.dp))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (comp.hasHangerRod) Text("Rod", style = MaterialTheme.typography.labelSmall)
                                Text("${comp.shelvesCount} Sh", style = MaterialTheme.typography.labelSmall)
                                if (comp.drawersCount > 0) Text("${comp.drawersCount} Drw", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = UnitConverter.format(comp.widthMm, uiState.activeUnit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            val boardsTotal = (spec.compartments.size + 1) * spec.primaryThicknessMm
            val sumCheck = spec.compartments.sumOf { it.widthMm } + boardsTotal
            val isBalanced = abs(sumCheck - spec.overallWidthMm) < 0.5
            Text(
                text = "${stringResource(R.string.inner_balance_ok)}: ${UnitConverter.format(sumCheck, uiState.activeUnit)} / ${UnitConverter.format(spec.overallWidthMm, uiState.activeUnit)}" +
                    if (isBalanced) " ✓" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    // Add / Copy / Remove Compartment Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { viewModel.addCompartment(null) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("add_compartment_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_compartment), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { selectedComp?.let { viewModel.addCompartment(it.id) } },
            enabled = selectedComp != null,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("copy_compartment_btn")
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.copy_compartment), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { selectedComp?.let { viewModel.removeCompartment(it.id) } },
            enabled = selectedComp != null && spec.compartments.size > 1,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("remove_compartment_btn")
        ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.remove_compartment))
        }
    }

    if (selectedComp != null) {
        var exactWidthMm by remember(selectedComp.id, selectedComp.widthMm) {
            mutableDoubleStateOf(selectedComp.widthMm)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedComp.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = selectedComp.isLocked,
                        onClick = { viewModel.toggleCompartmentLock(selectedComp.id) },
                        leadingIcon = {
                            Icon(
                                if (selectedComp.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                if (selectedComp.isLocked) stringResource(R.string.unlock_width)
                                else stringResource(R.string.lock_width)
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("lock_compartment_btn")
                    )
                }

                // Quick +/- 1 inch and +/- 1 sutar nudge buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.nudgeCompartmentWidth(selectedComp.id, -UnitConverter.MM_PER_INCH) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.minus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeCompartmentWidth(selectedComp.id, -UnitConverter.MM_PER_SUTAR) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.minus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeCompartmentWidth(selectedComp.id, UnitConverter.MM_PER_SUTAR) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.plus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeCompartmentWidth(selectedComp.id, UnitConverter.MM_PER_INCH) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.plus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }

                UnitDimensionInput(
                    label = stringResource(R.string.dim_width),
                    valueMm = exactWidthMm,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { exactWidthMm = it },
                    testTagPrefix = "comp_width"
                )
                Button(
                    onClick = { viewModel.resizeCompartmentWidth(selectedComp.id, exactWidthMm) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.action_apply))
                }

                HorizontalDivider()

                // Shelves & Drawers steppers
                StepperRow(
                    label = stringResource(R.string.shelves_count),
                    value = selectedComp.shelvesCount,
                    onDecrement = { viewModel.updateCompartmentInternals(selectedComp.id, shelves = selectedComp.shelvesCount - 1) },
                    onIncrement = { viewModel.updateCompartmentInternals(selectedComp.id, shelves = selectedComp.shelvesCount + 1) }
                )
                StepperRow(
                    label = stringResource(R.string.drawers_count),
                    value = selectedComp.drawersCount,
                    onDecrement = { viewModel.updateCompartmentInternals(selectedComp.id, drawers = selectedComp.drawersCount - 1) },
                    onIncrement = { viewModel.updateCompartmentInternals(selectedComp.id, drawers = selectedComp.drawersCount + 1) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.hanger_rod), style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = selectedComp.hasHangerRod,
                        onCheckedChange = { viewModel.updateCompartmentInternals(selectedComp.id, rod = it) }
                    )
                }

                Text(stringResource(R.string.door_type_label), style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlmariDoorType.entries.forEach { dType ->
                        FilterChip(
                            selected = selectedComp.doorType == dType,
                            onClick = { viewModel.updateCompartmentInternals(selectedComp.id, doorType = dType) },
                            label = { Text(dType.name, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                if (selectedComp.doorType != AlmariDoorType.NONE) {
                    StepperRow(
                        label = stringResource(R.string.door_count_label),
                        value = selectedComp.doorCount,
                        onDecrement = { viewModel.updateCompartmentInternals(selectedComp.id, doorCount = selectedComp.doorCount - 1) },
                        onIncrement = { viewModel.updateCompartmentInternals(selectedComp.id, doorCount = selectedComp.doorCount + 1) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoorPanelEditor(
    spec: ProductSpec.DoorChowkhatSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    var selectedPanelIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedPanelIdx.coerceIn(0, (spec.panelHeightsMm.size - 1).coerceAtLeast(0))

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Door Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DoorStyle.entries.forEach { style ->
                    FilterChip(
                        selected = spec.doorStyle == style,
                        onClick = { viewModel.updateDoorConfig(doorStyle = style) },
                        label = { Text(style.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Text("Leaf Type & Opening Side", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DoorLeafType.entries.forEach { lt ->
                    FilterChip(
                        selected = spec.leafType == lt,
                        onClick = { viewModel.updateDoorConfig(leafType = lt) },
                        label = { Text(lt.name, maxLines = 1, softWrap = false) }
                    )
                }
                OpeningSide.entries.forEach { side ->
                    FilterChip(
                        selected = spec.openingSide == side,
                        onClick = { viewModel.updateDoorConfig(openingSide = side) },
                        label = { Text(side.name, maxLines = 1, softWrap = false) }
                    )
                }
            }

            StepperRow(
                label = "Panels Count",
                value = spec.panelCount,
                onDecrement = { viewModel.updateDoorConfig(panelCount = spec.panelCount - 1) },
                onIncrement = { viewModel.updateDoorConfig(panelCount = spec.panelCount + 1) }
            )

            // Interactive Vertical Panel Schematic
            if (spec.doorStyle != DoorStyle.FLUSH && spec.panelHeightsMm.isNotEmpty()) {
                Text("Tap a panel to resize & sync", style = MaterialTheme.typography.titleSmall)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.panelHeightsMm.forEachIndexed { idx, pH ->
                        val locked = idx in spec.lockedPanelIndices
                        val isSel = idx == safeIdx
                        Surface(
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { selectedPanelIdx = idx }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Panel ${idx + 1}", fontWeight = FontWeight.Medium)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(UnitConverter.format(pH, uiState.activeUnit), color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    IconButton(onClick = { viewModel.updateDoorConfig(togglePanelLockIdx = idx) }) {
                                        Icon(
                                            if (locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val curH = spec.panelHeightsMm[safeIdx]
                var editPanelH by remember(safeIdx, curH) { mutableDoubleStateOf(curH) }
                UnitDimensionInput(
                    label = "Panel ${safeIdx + 1} Height",
                    valueMm = editPanelH,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { editPanelH = it },
                    testTagPrefix = "door_panel_h"
                )
                Button(
                    onClick = { viewModel.resizeDoorPanelHeight(safeIdx, editPanelH) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TablePartsEditor(
    spec: ProductSpec.TableSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Top Shape", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TableTopShape.entries.forEach { shape ->
                    FilterChip(
                        selected = spec.topShape == shape,
                        onClick = { viewModel.updateTableConfig(topShape = shape) },
                        label = { Text(shape.name.replace('_', ' '), maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Text("Leg Style & Count", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TableLegStyle.entries.forEach { ls ->
                    FilterChip(
                        selected = spec.legStyle == ls,
                        onClick = { viewModel.updateTableConfig(legStyle = ls) },
                        label = { Text(ls.name, maxLines = 1, softWrap = false) }
                    )
                }
                listOf(4, 6).forEach { count ->
                    FilterChip(
                        selected = spec.legCount == count,
                        onClick = { viewModel.updateTableConfig(legCount = count) },
                        label = { Text("$count Legs", maxLines = 1, softWrap = false) }
                    )
                }
            }

            var legSection by remember(spec.legSectionMm) { mutableDoubleStateOf(spec.legSectionMm) }
            UnitDimensionInput(
                label = "Leg Section Thickness",
                valueMm = legSection,
                unitSystem = uiState.activeUnit,
                onValueMmChange = { legSection = it },
                testTagPrefix = "table_leg_sec"
            )
            Button(
                onClick = { viewModel.updateTableConfig(legSectionMm = legSection) },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.action_apply))
            }

            StepperRow(
                label = stringResource(R.string.drawers_count),
                value = spec.drawersCount,
                onDecrement = { viewModel.updateTableConfig(drawersCount = spec.drawersCount - 1) },
                onIncrement = { viewModel.updateTableConfig(drawersCount = spec.drawersCount + 1) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lower Storage Shelf", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = spec.hasLowerShelf,
                    onCheckedChange = { viewModel.updateTableConfig(hasLowerShelf = it) }
                )
            }
        }
    }
}

@Composable
internal fun StepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onDecrement, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "-")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            FilledTonalIconButton(onClick = onIncrement, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(Icons.Default.Add, contentDescription = "+")
            }
        }
    }
}
