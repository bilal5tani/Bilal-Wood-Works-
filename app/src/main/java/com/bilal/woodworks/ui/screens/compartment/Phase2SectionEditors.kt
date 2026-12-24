package com.bilal.woodworks.ui.screens.compartment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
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
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlin.math.abs

@Composable
internal fun KitchenUnitsEditor(
    spec: ProductSpec.KitchenCabinetSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    val selectedId = uiState.selectedCompartmentId?.takeIf { id -> spec.units.any { it.id == id } }
        ?: spec.units.firstOrNull()?.id
    val selectedUnit = spec.units.firstOrNull { it.id == selectedId }

    val glass = LocalGlassStyle.current
    Text("Front View — Tap any Kitchen Unit", style = MaterialTheme.typography.titleSmall)
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(glass.subtleColor, MaterialTheme.shapes.small)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val totalInner = spec.units.sumOf { it.widthMm }.coerceAtLeast(1.0)
                spec.units.forEach { unit ->
                    val weight = (unit.widthMm / totalInner).toFloat().coerceAtLeast(0.1f)
                    val isSelected = unit.id == selectedUnit?.id
                    Surface(
                        color = if (isSelected) glass.accentTintColor else glass.cardColor,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .clickable { viewModel.selectCompartment(unit.id) }
                            .testTag("kitchen_unit_${unit.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(unit.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                if (unit.isLocked) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.locked_label), modifier = Modifier.size(12.dp))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (unit.drawersCount > 0) Text("${unit.drawersCount} Drw", style = MaterialTheme.typography.labelSmall)
                                if (unit.shelvesCount > 0) Text("${unit.shelvesCount} Sh", style = MaterialTheme.typography.labelSmall)
                                if (unit.hasDoors) Text("${unit.doorCount} Door", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = UnitConverter.format(unit.widthMm, uiState.activeUnit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            val boardsTotal = (spec.units.size + 1) * spec.primaryThicknessMm
            val sumCheck = spec.units.sumOf { it.widthMm } + boardsTotal
            val isBalanced = abs(sumCheck - spec.overallWidthMm) < 0.5
            Text(
                text = "${stringResource(R.string.inner_balance_ok)}: ${UnitConverter.format(sumCheck, uiState.activeUnit)} / ${UnitConverter.format(spec.overallWidthMm, uiState.activeUnit)}" +
                    if (isBalanced) " ✓" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    // Add / Copy / Remove Kitchen Unit Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { viewModel.addKitchenUnit(null) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("add_kitchen_unit_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_kitchen_unit), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { selectedUnit?.let { viewModel.addKitchenUnit(it.id) } },
            enabled = selectedUnit != null,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("copy_kitchen_unit_btn")
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.copy_kitchen_unit), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { selectedUnit?.let { viewModel.removeKitchenUnit(it.id) } },
            enabled = selectedUnit != null && spec.units.size > 1,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("remove_kitchen_unit_btn")
        ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
        }
    }

    if (selectedUnit != null) {
        var exactWidthMm by remember(selectedUnit.id, selectedUnit.widthMm) {
            mutableDoubleStateOf(selectedUnit.widthMm)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
            border = glass.borderStroke(1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedUnit.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = selectedUnit.isLocked,
                        onClick = { viewModel.toggleKitchenUnitLock(selectedUnit.id) },
                        leadingIcon = {
                            Icon(
                                if (selectedUnit.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                if (selectedUnit.isLocked) stringResource(R.string.unlock_width)
                                else stringResource(R.string.lock_width)
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.nudgeKitchenUnitWidth(selectedUnit.id, -UnitConverter.MM_PER_INCH) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.minus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeKitchenUnitWidth(selectedUnit.id, -UnitConverter.MM_PER_SUTAR) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.minus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeKitchenUnitWidth(selectedUnit.id, UnitConverter.MM_PER_SUTAR) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.plus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.nudgeKitchenUnitWidth(selectedUnit.id, UnitConverter.MM_PER_INCH) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(stringResource(R.string.plus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }

                UnitDimensionInput(
                    label = stringResource(R.string.dim_width),
                    valueMm = exactWidthMm,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { exactWidthMm = it },
                    testTagPrefix = "kitchen_unit_w"
                )
                Button(
                    onClick = { viewModel.resizeKitchenUnitWidth(selectedUnit.id, exactWidthMm) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.action_apply)) }

                HorizontalDivider()

                StepperRow(
                    label = stringResource(R.string.shelves_count),
                    value = selectedUnit.shelvesCount,
                    onDecrement = { viewModel.updateKitchenInternals(selectedUnit.id, shelves = selectedUnit.shelvesCount - 1) },
                    onIncrement = { viewModel.updateKitchenInternals(selectedUnit.id, shelves = selectedUnit.shelvesCount + 1) }
                )
                StepperRow(
                    label = stringResource(R.string.drawers_count),
                    value = selectedUnit.drawersCount,
                    onDecrement = { viewModel.updateKitchenInternals(selectedUnit.id, drawers = selectedUnit.drawersCount - 1) },
                    onIncrement = { viewModel.updateKitchenInternals(selectedUnit.id, drawers = selectedUnit.drawersCount + 1) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.door_count_label), style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = selectedUnit.hasDoors,
                        onCheckedChange = { viewModel.updateKitchenInternals(selectedUnit.id, hasDoors = it) }
                    )
                }
                if (selectedUnit.hasDoors) {
                    StepperRow(
                        label = stringResource(R.string.door_count_label),
                        value = selectedUnit.doorCount,
                        onDecrement = { viewModel.updateKitchenInternals(selectedUnit.id, doorCount = selectedUnit.doorCount - 1) },
                        onIncrement = { viewModel.updateKitchenInternals(selectedUnit.id, doorCount = selectedUnit.doorCount + 1) }
                    )
                }

                HorizontalDivider()
                Text(stringResource(R.string.countertop_size_label), style = MaterialTheme.typography.titleSmall)
                var overhangMm by remember(spec.countertopOverhangMm) { mutableDoubleStateOf(spec.countertopOverhangMm) }
                var topThickMm by remember(spec.countertopThicknessMm) { mutableDoubleStateOf(spec.countertopThicknessMm) }
                UnitDimensionInput(
                    label = "Overhang",
                    valueMm = overhangMm,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { overhangMm = it },
                    testTagPrefix = "kitchen_overhang"
                )
                UnitDimensionInput(
                    label = "Countertop Thickness",
                    valueMm = topThickMm,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { topThickMm = it },
                    testTagPrefix = "kitchen_top_t"
                )
                Button(
                    onClick = {
                        viewModel.updateKitchenInternals(
                            unitId = selectedUnit.id,
                            overhangMm = overhangMm,
                            countertopThickMm = topThickMm
                        )
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.action_apply)) }
            }
        }
    }
}

@Composable
internal fun RackGridEditor(
    spec: ProductSpec.ShelfRackSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    var selectedColIdx by remember { mutableIntStateOf(0) }
    var selectedRowIdx by remember { mutableIntStateOf(0) }
    val safeCol = selectedColIdx.coerceIn(0, (spec.columnWidthsMm.size - 1).coerceAtLeast(0))
    val safeRow = selectedRowIdx.coerceIn(0, (spec.rowHeightsMm.size - 1).coerceAtLeast(0))

    val glass = LocalGlassStyle.current
    Text("Front View — Tap any Grid Cell (Row & Column)", style = MaterialTheme.typography.titleSmall)
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val totalCol = spec.columnWidthsMm.sumOf { it }.coerceAtLeast(1.0)
            val totalRow = spec.rowHeightsMm.sumOf { it }.coerceAtLeast(1.0)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(glass.subtleColor, MaterialTheme.shapes.small)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                spec.rowHeightsMm.reversed().forEachIndexed { revIdx, rh ->
                    val actualRow = spec.rowHeightsMm.lastIndex - revIdx
                    val rowWeight = (rh / totalRow).toFloat().coerceAtLeast(0.12f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(rowWeight),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        spec.columnWidthsMm.forEachIndexed { colIdx, cw ->
                            val colWeight = (cw / totalCol).toFloat().coerceAtLeast(0.12f)
                            val isSelected = actualRow == safeRow && colIdx == safeCol
                            Surface(
                                color = if (isSelected) glass.accentTintColor else glass.cardColor,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(colWeight)
                                    .fillMaxHeight()
                                    .clickable {
                                        selectedColIdx = colIdx
                                        selectedRowIdx = actualRow
                                    }
                                    .testTag("rack_cell_${actualRow}_${colIdx}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                    Text(
                                        text = "R${actualRow + 1}×C${colIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.updateRackGrid(addCol = true) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("add_rack_col_btn")
                ) { Text(stringResource(R.string.add_column), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                Button(
                    onClick = { viewModel.updateRackGrid(addRow = true) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("add_rack_row_btn")
                ) { Text(stringResource(R.string.add_row), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.updateRackGrid(removeColIdx = safeCol) },
                    enabled = spec.columnWidthsMm.size > 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("Remove Col ${safeCol + 1}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                OutlinedButton(
                    onClick = { viewModel.updateRackGrid(removeRowIdx = safeRow) },
                    enabled = spec.rowHeightsMm.size > 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("Remove Row ${safeRow + 1}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            }
        }
    }

    // Selected Column Sync Card
    if (spec.columnWidthsMm.isNotEmpty()) {
        val curW = spec.columnWidthsMm[safeCol]
        val isColLocked = safeCol in spec.lockedColumns
        var editColW by remember(safeCol, curW) { mutableDoubleStateOf(curW) }

        Card(
            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
            border = glass.borderStroke(1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Column ${safeCol + 1} (${UnitConverter.format(curW, uiState.activeUnit)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = isColLocked,
                        onClick = { viewModel.updateRackGrid(toggleLockColIdx = safeCol) },
                        leadingIcon = { Icon(if (isColLocked) Icons.Default.Lock else Icons.Default.LockOpen, null, Modifier.size(16.dp)) },
                        label = { Text(if (isColLocked) stringResource(R.string.unlock_width) else stringResource(R.string.lock_width), maxLines = 1, softWrap = false) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.nudgeRackColumnWidth(safeCol, -UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackColumnWidth(safeCol, -UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackColumnWidth(safeCol, UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackColumnWidth(safeCol, UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
                UnitDimensionInput(
                    label = "Column ${safeCol + 1} Width",
                    valueMm = editColW,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { editColW = it },
                    testTagPrefix = "rack_col_w"
                )
                Button(
                    onClick = { viewModel.resizeRackColumnWidth(safeCol, editColW) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.action_apply)) }
            }
        }
    }

    // Selected Row Sync Card
    if (spec.rowHeightsMm.isNotEmpty()) {
        val curH = spec.rowHeightsMm[safeRow]
        val isRowLocked = safeRow in spec.lockedRows
        var editRowH by remember(safeRow, curH) { mutableDoubleStateOf(curH) }

        Card(
            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
            border = glass.borderStroke(1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Row ${safeRow + 1} (${UnitConverter.format(curH, uiState.activeUnit)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = isRowLocked,
                        onClick = { viewModel.updateRackGrid(toggleLockRowIdx = safeRow) },
                        leadingIcon = { Icon(if (isRowLocked) Icons.Default.Lock else Icons.Default.LockOpen, null, Modifier.size(16.dp)) },
                        label = { Text(if (isRowLocked) stringResource(R.string.unlock_width) else stringResource(R.string.lock_width), maxLines = 1, softWrap = false) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.nudgeRackRowHeight(safeRow, -UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackRowHeight(safeRow, -UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackRowHeight(safeRow, UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeRackRowHeight(safeRow, UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
                UnitDimensionInput(
                    label = "Row ${safeRow + 1} Height",
                    valueMm = editRowH,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { editRowH = it },
                    testTagPrefix = "rack_row_h"
                )
                Button(
                    onClick = { viewModel.resizeRackRowHeight(safeRow, editRowH) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.action_apply)) }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Back Panel (MDF/Ply)", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = spec.hasBackPanel,
                        onCheckedChange = { viewModel.updateRackGrid(hasBackPanel = it) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun WindowPanesEditor(
    spec: ProductSpec.WindowFrameSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    var selectedPaneIdx by remember { mutableIntStateOf(0) }
    val safePane = selectedPaneIdx.coerceIn(0, (spec.paneWidthsMm.size - 1).coerceAtLeast(0))

    val glass = LocalGlassStyle.current
    Text("Front View — Tap any Window Pane", style = MaterialTheme.typography.titleSmall)
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(glass.subtleColor, MaterialTheme.shapes.small)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val totalW = spec.paneWidthsMm.sumOf { it }.coerceAtLeast(1.0)
                spec.paneWidthsMm.forEachIndexed { idx, pw ->
                    val wWeight = (pw / totalW).toFloat().coerceAtLeast(0.12f)
                    val isSel = idx == safePane
                    val isLocked = idx in spec.lockedPaneIndices
                    Surface(
                        color = if (isSel) glass.accentTintColor else glass.cardColor,
                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(wWeight)
                            .fillMaxHeight()
                            .clickable { selectedPaneIdx = idx }
                            .testTag("window_pane_$idx")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Pane ${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                if (isLocked) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Lock, null, Modifier.size(12.dp))
                                }
                            }
                            Text(UnitConverter.format(pw, uiState.activeUnit), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.updateWindowConfig(addPane = true) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.add_pane), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                OutlinedButton(
                    onClick = { viewModel.updateWindowConfig(removePaneIdx = safePane) },
                    enabled = spec.paneWidthsMm.size > 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("Remove Pane ${safePane + 1}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            }
        }
    }

    if (spec.paneWidthsMm.isNotEmpty()) {
        val curW = spec.paneWidthsMm[safePane]
        val isLocked = safePane in spec.lockedPaneIndices
        var editPaneW by remember(safePane, curW) { mutableDoubleStateOf(curW) }

        Card(
            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
            border = glass.borderStroke(1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pane ${safePane + 1}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = isLocked,
                        onClick = { viewModel.updateWindowConfig(toggleLockPaneIdx = safePane) },
                        leadingIcon = { Icon(if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen, null, Modifier.size(16.dp)) },
                        label = { Text(if (isLocked) stringResource(R.string.unlock_width) else stringResource(R.string.lock_width), maxLines = 1, softWrap = false) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.nudgeWindowPaneWidth(safePane, -UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeWindowPaneWidth(safePane, -UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.minus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeWindowPaneWidth(safePane, UnitConverter.MM_PER_SUTAR) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_sutar), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = { viewModel.nudgeWindowPaneWidth(safePane, UnitConverter.MM_PER_INCH) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp), modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.plus_1_inch), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }

                UnitDimensionInput(
                    label = "Pane ${safePane + 1} Width",
                    valueMm = editPaneW,
                    unitSystem = uiState.activeUnit,
                    onValueMmChange = { editPaneW = it },
                    testTagPrefix = "window_pane_w"
                )
                Button(
                    onClick = { viewModel.resizeWindowPaneWidth(safePane, editPaneW) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.action_apply)) }

                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Glass Shutter", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = spec.hasGlass, onCheckedChange = { viewModel.updateWindowConfig(hasGlass = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Wire Mesh Jali", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = spec.hasJali, onCheckedChange = { viewModel.updateWindowConfig(hasJali = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("MS Security Grill", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = spec.hasGrill, onCheckedChange = { viewModel.updateWindowConfig(hasGrill = it) })
                }
                if (spec.hasGrill) {
                    StepperRow(
                        label = "Grill Bars",
                        value = spec.grillBarsCount,
                        onDecrement = { viewModel.updateWindowConfig(grillBarsCount = spec.grillBarsCount - 1) },
                        onIncrement = { viewModel.updateWindowConfig(grillBarsCount = spec.grillBarsCount + 1) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChairEditor(
    spec: ProductSpec.ChairSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    var seatH by remember(spec.seatHeightMm) { mutableDoubleStateOf(spec.seatHeightMm) }
    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UnitDimensionInput(
                label = "Seat Height",
                valueMm = seatH,
                unitSystem = uiState.activeUnit,
                onValueMmChange = { seatH = it },
                testTagPrefix = "chair_seat_h"
            )
            Button(
                onClick = { viewModel.updateChairConfig(seatHeightMm = seatH) },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.action_apply)) }

            HorizontalDivider()
            Text("Back Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChairBackStyle.entries.forEach { bs ->
                    FilterChip(
                        selected = spec.backStyle == bs,
                        onClick = { viewModel.updateChairConfig(backStyle = bs) },
                        label = { Text(bs.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            if (spec.backStyle == ChairBackStyle.SLATS) {
                StepperRow(
                    label = "Back Slats",
                    value = spec.slatsCount,
                    onDecrement = { viewModel.updateChairConfig(slatsCount = spec.slatsCount - 1) },
                    onIncrement = { viewModel.updateChairConfig(slatsCount = spec.slatsCount + 1) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Armrests", style = MaterialTheme.typography.titleSmall)
                Switch(checked = spec.hasArms, onCheckedChange = { viewModel.updateChairConfig(hasArms = it) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StoolEditor(
    spec: ProductSpec.StoolSpec,
    viewModel: EditorViewModel
) {
    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Seat Shape", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoolSeatShape.entries.forEach { shape ->
                    FilterChip(
                        selected = spec.seatShape == shape,
                        onClick = { viewModel.updateStoolConfig(seatShape = shape) },
                        label = { Text(shape.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Text("Leg Count", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3, 4).forEach { count ->
                    FilterChip(
                        selected = spec.legCount == count,
                        onClick = { viewModel.updateStoolConfig(legCount = count) },
                        label = { Text("$count Legs", maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Footrest Support Rails", style = MaterialTheme.typography.titleSmall)
                Switch(checked = spec.hasSupportRails, onCheckedChange = { viewModel.updateStoolConfig(hasSupportRails = it) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BedEditor(
    spec: ProductSpec.BedSpec,
    viewModel: EditorViewModel
) {
    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bed Size Preset", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BedSizePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = spec.bedSizePreset == preset,
                        onClick = { viewModel.updateBedConfig(preset = preset) },
                        label = { Text(preset.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Text("Headboard Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(BedBoardStyle.PANEL, BedBoardStyle.SLATS).forEach { style ->
                    FilterChip(
                        selected = spec.headboardStyle == style,
                        onClick = { viewModel.updateBedConfig(headboardStyle = style) },
                        label = { Text(style.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Text("Footboard Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BedBoardStyle.entries.forEach { style ->
                    FilterChip(
                        selected = spec.footboardStyle == style,
                        onClick = { viewModel.updateBedConfig(footboardStyle = style) },
                        label = { Text(style.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            StepperRow(
                label = "Support Slats",
                value = spec.slatsCount,
                onDecrement = { viewModel.updateBedConfig(slatsCount = spec.slatsCount - 1) },
                onIncrement = { viewModel.updateBedConfig(slatsCount = spec.slatsCount + 1) }
            )
            StepperRow(
                label = "Storage Drawers",
                value = spec.storageDrawersCount,
                onDecrement = { viewModel.updateBedConfig(storageDrawersCount = spec.storageDrawersCount - 1) },
                onIncrement = { viewModel.updateBedConfig(storageDrawersCount = spec.storageDrawersCount + 1) }
            )
        }
    }
}
