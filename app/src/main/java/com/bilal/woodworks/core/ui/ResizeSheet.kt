package com.bilal.woodworks.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.core.joinery.JointPicker
import com.bilal.woodworks.core.joinery.supportsWoodJointType
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.EdgeBandingSelectorCard
import com.bilal.woodworks.ui.components.GrainDirectionToggleCard
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.components.supportsGrainDirection
import com.bilal.woodworks.ui.theme.LocalGlassStyle

/**
 * Single unified Resize & Dimensions bottom sheet backed by the existing `SmartResizeEngine`
 * via callers' `onApplyOverallDimensions` / `onApplyPartDimensions` callbacks.
 * Replaces both `EditDimensionsBottomSheet` and the inline `SmartResizeDialog` AlertDialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResizeSheet(
    design: DesignModel,
    selectedPart: WoodPart?,
    activeUnit: UnitSystem,
    ratesMap: Map<String, MaterialRateInfo> = emptyMap(),
    onUnitChange: (UnitSystem) -> Unit,
    onApplyPartDimensions: (partId: String, lengthMm: Double, widthMm: Double, thicknessMm: Double, quantity: Int) -> Unit = { _, _, _, _, _ -> },
    onApplyOverallDimensions: (widthMm: Double, heightMm: Double, depthMm: Double, thicknessMm: Double) -> Unit,
    onSelectPartColor: (partId: String, colorHex: Long) -> Unit = { _, _ -> },
    onResetPartColor: (partId: String) -> Unit = {},
    onApplyMaterialDefaultColor: (materialId: String, colorHex: Long) -> Unit = { _, _ -> },
    currencySymbol: String = "Rs",
    onUpdateEdgeBanding: ((partId: String, EdgeBandingSpec) -> Unit)? = null,
    onUpdateGrainDirection: ((partId: String, GrainDirection) -> Unit)? = null,
    onUpdateJointType: ((partId: String, JointType) -> Unit)? = null,
    joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    onDismiss: () -> Unit
) {
    var unit by remember(activeUnit) { mutableStateOf(activeUnit) }
    val glass = LocalGlassStyle.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetColor,
        scrimColor = glass.scrimColor,
        modifier = Modifier.testTag("resize_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Straighten,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedPart != null) {
                            "${stringResource(R.string.edit_dimensions_title)} — ${selectedPart.name}"
                        } else {
                            "${stringResource(R.string.resize_sheet_title)} — ${design.title}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedPart == null) {
                        Text(
                            text = stringResource(R.string.resize_sheet_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            UnitSelectorRow(
                selectedUnit = unit,
                onSelectUnit = {
                    unit = it
                    onUnitChange(it)
                }
            )

            if (selectedPart != null) {
                var lenMm by remember(selectedPart.id, selectedPart.lengthMm) { mutableDoubleStateOf(selectedPart.lengthMm) }
                var widMm by remember(selectedPart.id, selectedPart.widthMm) { mutableDoubleStateOf(selectedPart.widthMm) }
                var thkMm by remember(selectedPart.id, selectedPart.thicknessMm) { mutableDoubleStateOf(selectedPart.thicknessMm) }
                var qty by remember(selectedPart.id, selectedPart.quantity) { mutableIntStateOf(selectedPart.quantity) }

                val isCustomSpec = design.spec is ProductSpec.CustomSpec
                val partBreakdown = remember(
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
                if (partBreakdown.totalChoolLengthMm > 0.5) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val totalTxt = UnitConverter.format(partBreakdown.totalLengthMm, unit)
                            val sumTxt = UnitConverter.format(partBreakdown.totalChoolLengthMm, unit)
                            val choolTxt = if (partBreakdown.choolEndCount > 1) {
                                "$sumTxt (${partBreakdown.choolEndCount}× ${UnitConverter.format(partBreakdown.singleChoolDepthMm, unit)})"
                            } else sumTxt
                            val clearTxt = "${UnitConverter.format(partBreakdown.clearLengthMm, unit)} × " +
                                "${UnitConverter.format(partBreakdown.clearWidthMm, unit)} × " +
                                UnitConverter.format(partBreakdown.clearHeightMm, unit)
                            Text(
                                text = "${stringResource(R.string.inspect_total_length)}: $totalTxt  •  ${stringResource(R.string.inspect_chool_length)}: $choolTxt",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${stringResource(R.string.inspect_clear_area_label)}: $clearTxt",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                UnitDimensionInput(
                    label = stringResource(R.string.dim_length),
                    valueMm = lenMm,
                    unitSystem = unit,
                    onValueMmChange = { lenMm = it },
                    testTagPrefix = "sheet_part_len"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_width),
                    valueMm = widMm,
                    unitSystem = unit,
                    onValueMmChange = { widMm = it },
                    testTagPrefix = "sheet_part_wid"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_thickness),
                    valueMm = thkMm,
                    unitSystem = unit,
                    onValueMmChange = { thkMm = it },
                    testTagPrefix = "sheet_part_thk"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.part_qty_label), style = MaterialTheme.typography.labelLarge)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (qty > 1) qty-- },
                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(qty.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalIconButton(
                            onClick = { qty++ },
                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                        }
                    }
                }

                HorizontalDivider()

                val materialDefaultHex = ratesMap[selectedPart.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(selectedPart.materialId, selectedPart.materialCategory)
                val currentHex = selectedPart.customColorHex ?: materialDefaultHex

                MaterialColorSelectorBlock(
                    category = selectedPart.materialCategory,
                    currentColorHex = currentHex,
                    defaultColorHex = materialDefaultHex,
                    isUsingCustomPartOverride = selectedPart.customColorHex != null,
                    onSelectColorHex = { hex -> onSelectPartColor(selectedPart.id, hex) },
                    onResetDefault = { onResetPartColor(selectedPart.id) },
                    showApplyToAllMaterialOption = ratesMap.containsKey(selectedPart.materialId),
                    onApplyAsMaterialDefault = { hex ->
                        onApplyMaterialDefaultColor(selectedPart.materialId, hex)
                        onResetPartColor(selectedPart.id)
                    }
                )

                if (onUpdateGrainDirection != null && supportsGrainDirection(selectedPart)) {
                    HorizontalDivider()
                    GrainDirectionToggleCard(
                        currentGrain = selectedPart.grainDirection,
                        onSelectGrain = { grain -> onUpdateGrainDirection(selectedPart.id, grain) },
                        testTagPrefix = "sheet_grain_toggle"
                    )
                }

                if (onUpdateJointType != null && supportsWoodJointType(selectedPart)) {
                    HorizontalDivider()
                    JointPicker(
                        currentJoint = selectedPart.jointType,
                        onSelectJoint = { joint -> onUpdateJointType(selectedPart.id, joint) },
                        testTagPrefix = "sheet_joint_selector"
                    )
                }

                if (onUpdateEdgeBanding != null && EdgeBandingCatalog.supportsEdgeBanding(selectedPart)) {
                    HorizontalDivider()
                    EdgeBandingSelectorCard(
                        part = selectedPart,
                        ratesMap = ratesMap,
                        currencySymbol = currencySymbol,
                        unitSystem = unit,
                        onUpdateEdgeBanding = { ebSpec -> onUpdateEdgeBanding(selectedPart.id, ebSpec) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onApplyPartDimensions(selectedPart.id, lenMm, widMm, thkMm, qty)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("apply_part_dimensions_btn")
                    ) {
                        Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
                    }
                }
            } else {
                var wMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallWidthMm) }
                var hMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallHeightMm) }
                var dMm by remember(design.spec) { mutableDoubleStateOf(design.spec.overallDepthMm) }
                var tMm by remember(design.spec) { mutableDoubleStateOf(design.spec.primaryThicknessMm) }

                UnitDimensionInput(
                    label = stringResource(R.string.dim_width),
                    valueMm = wMm,
                    unitSystem = unit,
                    onValueMmChange = { wMm = it },
                    testTagPrefix = "resize_w"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_height),
                    valueMm = hMm,
                    unitSystem = unit,
                    onValueMmChange = { hMm = it },
                    testTagPrefix = "resize_h"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_depth),
                    valueMm = dMm,
                    unitSystem = unit,
                    onValueMmChange = { dMm = it },
                    testTagPrefix = "resize_d"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_thickness),
                    valueMm = tMm,
                    unitSystem = unit,
                    onValueMmChange = { tMm = it },
                    testTagPrefix = "resize_t"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onApplyOverallDimensions(wMm, hMm, dMm, tMm)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("apply_overall_dimensions_btn")
                    ) {
                        Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
