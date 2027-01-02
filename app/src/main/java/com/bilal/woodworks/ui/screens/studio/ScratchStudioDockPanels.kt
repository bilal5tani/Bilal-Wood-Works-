package com.bilal.woodworks.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.EdgeBandingSelectorCard
import com.bilal.woodworks.ui.components.ExpressiveSingleDrumField
import com.bilal.woodworks.ui.components.GrainDirectionToggleCard
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.components.supportsGrainDirection
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.screens.compartment.FreePartGeometryControls
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.toSelectionState
import kotlin.math.abs
import kotlin.math.roundToInt

enum class StudioToolCategory(val labelRes: Int) {
    ALL(R.string.cat_all),
    SHEETS(R.string.cat_sheets),
    SOLID_WOOD(R.string.cat_solid_wood),
    PVC_TRIM(R.string.cat_pvc_trim),
    GLASS_JALI(R.string.cat_glass_jali),
    BLOCKS_HW(R.string.cat_blocks_hw)
}

internal data class StudioPrimitiveTool(
    val primitive: FreePrimitiveType,
    val labelRes: Int,
    val subtitle: String,
    val icon: ImageVector,
    val swatchHex: Long,
    val category: StudioToolCategory
)

internal data class StudioPresetTool(
    val preset: FreePartPreset,
    val labelRes: Int,
    val icon: ImageVector,
    val swatchHex: Long
)

internal val studioPrimitiveTools = listOf(
    StudioPrimitiveTool(FreePrimitiveType.PLYWOOD_SHEET, R.string.prim_plywood, "19mm Sheet", Icons.Default.Layers, 0xFFD9AE7EL, StudioToolCategory.SHEETS),
    StudioPrimitiveTool(FreePrimitiveType.MDF_SHEET, R.string.prim_mdf, "16mm Sheet", Icons.Default.ViewAgenda, 0xFFC59B6DL, StudioToolCategory.SHEETS),
    StudioPrimitiveTool(FreePrimitiveType.LAMINATE_UV_SHEET, R.string.prim_laminate_uv, "19mm UV", Icons.Default.AutoAwesomeMosaic, 0xFF8D5524L, StudioToolCategory.SHEETS),
    StudioPrimitiveTool(FreePrimitiveType.PVC_SHEET, R.string.prim_pvc_sheet, "16mm WPC", Icons.Default.Shield, 0xFFE8ECEFL, StudioToolCategory.SHEETS),
    StudioPrimitiveTool(FreePrimitiveType.BACK_SHEET_6MM, R.string.prim_back_6mm, "6mm Back", Icons.Default.CheckBoxOutlineBlank, 0xFFD3B08BL, StudioToolCategory.SHEETS),
    StudioPrimitiveTool(FreePrimitiveType.LENGTH_TIMBER, R.string.prim_length_wood, "3×1.5\" CFT", Icons.Default.Straighten, 0xFF7B4820L, StudioToolCategory.SOLID_WOOD),
    StudioPrimitiveTool(FreePrimitiveType.POST_LEG, R.string.prim_post_leg, "2.5×2.5\" Post", Icons.Default.ViewWeek, 0xFFB8804EL, StudioToolCategory.SOLID_WOOD),
    StudioPrimitiveTool(FreePrimitiveType.PVC_GOLA, R.string.prim_pvc_gola, "22×28mm RFT", Icons.Default.DragHandle, 0xFFD2D8DEL, StudioToolCategory.PVC_TRIM),
    StudioPrimitiveTool(FreePrimitiveType.PVC_TRIM_STRIP, R.string.prim_pvc_patti, "25×6mm RFT", Icons.Default.HorizontalRule, 0xFFE6ECF0L, StudioToolCategory.PVC_TRIM),
    StudioPrimitiveTool(FreePrimitiveType.GLASS_PANEL, R.string.prim_glass, "6mm Clear", Icons.Default.Window, 0xFF9ED4E8L, StudioToolCategory.GLASS_JALI),
    StudioPrimitiveTool(FreePrimitiveType.MIRROR_PANEL, R.string.prim_mirror, "5mm Mirror", Icons.Default.Flip, 0xFFD8E4ECL, StudioToolCategory.GLASS_JALI),
    StudioPrimitiveTool(FreePrimitiveType.JALI_PANEL, R.string.prim_jali, "6mm Jali/MS", Icons.Default.GridOn, 0xFF3E454EL, StudioToolCategory.GLASS_JALI),
    StudioPrimitiveTool(FreePrimitiveType.HARDWARE_ROD, R.string.prim_rod, "25mm Pipe", Icons.Default.LinearScale, 0xFFC5CCD4L, StudioToolCategory.BLOCKS_HW)
)

internal val studioPresetTools = listOf(
    StudioPresetTool(FreePartPreset.TABLE_TOP, R.string.part_preset_table_top, Icons.Default.TableRestaurant, 0xFF7B4820L),
    StudioPresetTool(FreePartPreset.DOOR_HINGED, R.string.part_preset_door, Icons.Default.MeetingRoom, 0xFF8D5524L),
    StudioPresetTool(FreePartPreset.DOOR_SLIDING, R.string.part_preset_sliding_door, Icons.Default.DoorSliding, 0xFF8D5524L),
    StudioPresetTool(FreePartPreset.DRAWER, R.string.part_preset_drawer, Icons.Default.Inbox, 0xFFC59B6DL),
    StudioPresetTool(FreePartPreset.SHELF_BOARD, R.string.part_preset_shelf, Icons.Default.ViewStream, 0xFFD9AE7EL),
    StudioPresetTool(FreePartPreset.VERTICAL_PARTITION, R.string.part_preset_partition, Icons.Default.ViewColumn, 0xFFD9AE7EL)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScratchStudioCreateTab(
    spec: ProductSpec.CustomSpec,
    autoAdjustNewParts: Boolean,
    onAutoAdjustChange: (Boolean) -> Unit,
    onToggleSnap: (Boolean) -> Unit,
    onSetSnapGridMm: (Double) -> Unit,
    onAddPrimitive: (FreePrimitiveType, Boolean) -> Unit,
    onAddPreset: (FreePartPreset, Boolean) -> Unit,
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
        // Placement + Magnetic Snap strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = autoAdjustNewParts,
                onClick = { onAutoAdjustChange(true) },
                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.snap_drop_mode), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("studio_smart_drop_chip")
            )
            FilterChip(
                selected = !autoAdjustNewParts,
                onClick = { onAutoAdjustChange(false) },
                leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.free_drop_mode), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("studio_free_drop_chip")
            )
            VerticalDivider(modifier = Modifier.height(26.dp))
            FilterChip(
                selected = spec.snapEnabled,
                onClick = { onToggleSnap(!spec.snapEnabled) },
                leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.snap_magnetic_toggle), maxLines = 1, softWrap = false) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
            if (spec.snapEnabled) {
                listOf(3.175 to "1 sut", 12.7 to "1/2\"", 25.4 to "1\"").forEach { (mm, label) ->
                    FilterChip(
                        selected = abs(spec.snapGridMm - mm) < 0.5,
                        onClick = { onSetSnapGridMm(mm) },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }

        // Category Filter Pills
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
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("studio_cat_${cat.name.lowercase()}")
                )
            }
        }

        val visiblePrimitives = remember(activeCategory) {
            if (activeCategory == StudioToolCategory.ALL) studioPrimitiveTools
            else studioPrimitiveTools.filter { it.category == activeCategory }
        }

        if (visiblePrimitives.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                visiblePrimitives.forEach { tool ->
                    OutlinedButton(
                        onClick = { onAddPrimitive(tool.primitive, autoAdjustNewParts) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("studio_prim_${tool.primitive.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(tool.swatchHex))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(tool.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = stringResource(tool.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (activeCategory == StudioToolCategory.ALL || activeCategory == StudioToolCategory.BLOCKS_HW) {
            Text(
                text = stringResource(R.string.more_product_parts),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                studioPresetTools.forEach { pTool ->
                    FilledTonalButton(
                        onClick = { onAddPreset(pTool.preset, autoAdjustNewParts) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("studio_preset_${pTool.preset.name.lowercase()}")
                    ) {
                        Icon(pTool.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(pTool.labelRes),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioRotateControlsPanel(
    part: WoodPart,
    onRotateAbsolute: (rxDeg: Double?, ryDeg: Double?, rzDeg: Double?) -> Unit,
    onStepRotate: (axis: StudioArrayAxis, deltaDeg: Double) -> Unit,
    onResetTilt: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    var activeAxis by remember { mutableStateOf(StudioArrayAxis.Y) }
    var stepDeg by remember { mutableDoubleStateOf(5.0) }

    val currentAngle = when (activeAxis) {
        StudioArrayAxis.X -> part.tiltRotationDeg.rx
        StudioArrayAxis.Y -> part.tiltRotationDeg.ry
        StudioArrayAxis.Z -> part.tiltRotationDeg.rz
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (compact) {
                    "Rotate ${activeAxis.name}: ${currentAngle.roundToInt()}°"
                } else {
                    stringResource(R.string.rotate_part_panel_title)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = onResetTilt,
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("rotate_reset_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.rotate_reset), maxLines = 1, softWrap = false)
            }
        }

        // X / Y / Z Axis Chips + 5° / 10° Stepper selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val axes = listOf(
                Triple(StudioArrayAxis.X, R.string.rotate_axis_x, Color(0xFFEF4444)),
                Triple(StudioArrayAxis.Y, R.string.rotate_axis_y, Color(0xFF16A34A)),
                Triple(StudioArrayAxis.Z, R.string.rotate_axis_z, Color(0xFF2563EB))
            )
            axes.forEach { (axis, labelRes, dotColor) ->
                val angleVal = when (axis) {
                    StudioArrayAxis.X -> part.tiltRotationDeg.rx
                    StudioArrayAxis.Y -> part.tiltRotationDeg.ry
                    StudioArrayAxis.Z -> part.tiltRotationDeg.rz
                }
                FilterChip(
                    selected = activeAxis == axis,
                    onClick = { activeAxis = axis },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    },
                    label = {
                        Text(
                            text = "${stringResource(labelRes)} (${angleVal.roundToInt()}°)",
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rotate_axis_${axis.name.lowercase()}")
                )
            }
            VerticalDivider(modifier = Modifier.height(24.dp))
            listOf(5.0 to R.string.rotate_step_5, 10.0 to R.string.rotate_step_10).forEach { (deg, res) ->
                FilterChip(
                    selected = abs(stepDeg - deg) < 0.5,
                    onClick = { stepDeg = deg },
                    label = { Text(stringResource(res), maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rotate_step_${deg.toInt()}")
                )
            }
        }

        // 90° Quick Flips + 5°/10° Stepper buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onStepRotate(activeAxis, -90.0) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rotate_neg_90_btn")
            ) {
                Text("-90°", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onStepRotate(activeAxis, -stepDeg) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rotate_neg_step_btn")
            ) {
                Text("-${stepDeg.toInt()}°", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onStepRotate(activeAxis, stepDeg) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rotate_pos_step_btn")
            ) {
                Text("+${stepDeg.toInt()}°", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { onStepRotate(activeAxis, 90.0) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rotate_pos_90_btn")
            ) {
                Text("+90°", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        // Smooth Angle Slider (-180° to +180°)
        var sliderVal by remember(part.id, activeAxis, currentAngle) {
            mutableFloatStateOf(currentAngle.toFloat().coerceIn(-180f, 180f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("-180°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = sliderVal,
                onValueChange = { next ->
                    sliderVal = next
                },
                onValueChangeFinished = {
                    val v = sliderVal.toDouble()
                    when (activeAxis) {
                        StudioArrayAxis.X -> onRotateAbsolute(v, null, null)
                        StudioArrayAxis.Y -> onRotateAbsolute(null, v, null)
                        StudioArrayAxis.Z -> onRotateAbsolute(null, null, v)
                    }
                },
                valueRange = -180f..180f,
                enabled = !part.isLocked,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rotate_angle_slider")
            )
            Text(
                text = "${sliderVal.roundToInt()}°",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun StudioArrayBuilderCard(
    part: WoodPart,
    onCreateArray: (count: Int, axis: StudioArrayAxis, gapMm: Double) -> Unit
) {
    var arrayAxis by remember { mutableStateOf(StudioArrayAxis.X) }
    var count by remember { mutableIntStateOf(3) }
    var gapText by remember { mutableStateOf("25") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.array_builder_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioArrayAxis.entries.forEach { axis ->
                    FilterChip(
                        selected = arrayAxis == axis,
                        onClick = { arrayAxis = axis },
                        label = { Text(axis.name, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                FilledTonalIconButton(
                    onClick = { if (count > 2) count-- },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease count")
                }
                Text(
                    text = "${stringResource(R.string.array_count)}: $count",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalIconButton(
                    onClick = { if (count < 20) count++ },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase count")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveSingleDrumField(
                    label = stringResource(R.string.array_gap),
                    value = (gapText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                    minValue = 0.0,
                    maxValue = 1000.0,
                    step = 5.0,
                    unitSuffix = "mm",
                    onValueChange = { gapText = it.roundToInt().toString() },
                    compact = true,
                    testTag = "studio_array_gap_drum",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val gapMm = (gapText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        onCreateArray(count, arrayAxis, gapMm)
                    },
                    enabled = !part.isLocked,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("studio_apply_array_btn")
                ) {
                    Icon(Icons.Default.ViewModule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.apply_array), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScratchStudioModifyTab(
    selectedPart: WoodPart?,
    spec: ProductSpec.CustomSpec,
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    viewModel: EditorViewModel,
    currencySymbol: String = "Rs",
    modifier: Modifier = Modifier
) {
    ScratchStudioModifyTab(
        selectedPart = selectedPart,
        spec = spec,
        activeUnit = uiState.activeUnit,
        selectionState = uiState.toSelectionState(),
        ratesList = ratesList,
        ratesMap = ratesMap,
        viewModel = viewModel,
        currencySymbol = currencySymbol,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScratchStudioModifyTab(
    selectedPart: WoodPart?,
    spec: ProductSpec.CustomSpec,
    activeUnit: UnitSystem,
    selectionState: SelectionState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    viewModel: EditorViewModel,
    currencySymbol: String = "Rs",
    modifier: Modifier = Modifier
) {
    if (selectedPart == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.select_part_to_modify),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var partName by remember(selectedPart.id, selectedPart.name) { mutableStateOf(selectedPart.name) }
    var lengthMm by remember(selectedPart.id, selectedPart.lengthMm) { mutableDoubleStateOf(selectedPart.lengthMm) }
    var widthMm by remember(selectedPart.id, selectedPart.widthMm) { mutableDoubleStateOf(selectedPart.widthMm) }
    var thickMm by remember(selectedPart.id, selectedPart.thicknessMm) { mutableDoubleStateOf(selectedPart.thicknessMm) }
    var qtyText by remember(selectedPart.id, selectedPart.quantity) { mutableStateOf(selectedPart.quantity.toString()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Name + Qty + Unit selector
        UnitSelectorRow(
            selectedUnit = activeUnit,
            onSelectUnit = { viewModel.setActiveUnit(it) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = partName,
                onValueChange = { partName = it },
                label = { Text(stringResource(R.string.part_name_label)) },
                singleLine = true,
                enabled = !selectedPart.isLocked,
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text(stringResource(R.string.part_qty_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                enabled = !selectedPart.isLocked,
                modifier = Modifier.weight(1f)
            )
        }

        UnitDimensionInput(
            label = stringResource(R.string.dim_length),
            valueMm = lengthMm,
            unitSystem = activeUnit,
            onValueMmChange = { lengthMm = it },
            testTagPrefix = "studio_len"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_width),
            valueMm = widthMm,
            unitSystem = activeUnit,
            onValueMmChange = { widthMm = it },
            testTagPrefix = "studio_wid"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_thickness),
            valueMm = thickMm,
            unitSystem = activeUnit,
            onValueMmChange = { thickMm = it },
            testTagPrefix = "studio_thk"
        )

        Button(
            onClick = {
                viewModel.updateFreePartGeometry(
                    partId = selectedPart.id,
                    name = partName,
                    lengthMm = lengthMm,
                    widthMm = widthMm,
                    thicknessMm = thickMm,
                    quantity = qtyText.toIntOrNull()?.coerceAtLeast(1)
                )
            },
            enabled = !selectedPart.isLocked,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("studio_apply_dims_btn")
        ) {
            Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
        }

        HorizontalDivider()

        // 3-Axis Rotate Section
        StudioRotateControlsPanel(
            part = selectedPart,
            onRotateAbsolute = { rx, ry, rz -> viewModel.rotateFreePartTilt(selectedPart.id, rx, ry, rz) },
            onStepRotate = { axis, delta -> viewModel.stepRotateFreePart(selectedPart.id, axis, delta) },
            onResetTilt = { viewModel.resetFreePartTilt(selectedPart.id) }
        )

        HorizontalDivider()

        // Linear Array Builder
        StudioArrayBuilderCard(
            part = selectedPart,
            onCreateArray = { count, axis, gap -> viewModel.arrayFreePart(selectedPart.id, count, axis, gap) }
        )

        HorizontalDivider()

        // Material + Color + Edge Banding
        val eligibleRates = remember(ratesList) {
            ratesList.filter {
                it.category == MaterialCategory.SOLID_WOOD ||
                    it.category == MaterialCategory.SHEET ||
                    it.category == MaterialCategory.EDGE_BANDING ||
                    it.category == MaterialCategory.GLASS ||
                    it.category == MaterialCategory.MIRROR ||
                    it.category == MaterialCategory.JALI ||
                    it.category == MaterialCategory.HARDWARE
            }
        }
        var matExpanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(
                onClick = { matExpanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("studio_material_picker_btn")
            ) {
                Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Material: ${ratesMap[selectedPart.materialId]?.name ?: selectedPart.materialId}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = matExpanded, onDismissRequest = { matExpanded = false }) {
                eligibleRates.forEach { r ->
                    DropdownMenuItem(
                        text = { Text("${r.name} (${r.defaultThicknessMm.roundToInt()}mm • ${r.unit})") },
                        onClick = {
                            viewModel.updatePartOverride(
                                partId = selectedPart.id,
                                materialId = r.id,
                                thicknessMm = if (r.defaultThicknessMm > 0) r.defaultThicknessMm else selectedPart.thicknessMm
                            )
                            matExpanded = false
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
                testTagPrefix = "studio_grain_toggle"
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
                testTagPrefix = "studio_joint_selector"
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

        // Snapping, Move Nudge, Manual X/Y/Z, Duplicate, Mirror, Lock, Delete, Orientation
        FreePartGeometryControls(
            part = selectedPart,
            spec = spec,
            unitSystem = activeUnit,
            viewModel = viewModel,
            isMovePartMode = selectionState.isMovePartMode,
            onToggleMovePartMode = { viewModel.toggleMovePartMode() },
            showDimensionsEditor = false
        )
    }
}

@Composable
fun ScratchStudioPartsTab(
    parts: List<WoodPart>,
    selectedPartId: String?,
    selectedPartIds: Set<String> = setOfNotNull(selectedPartId),
    unitSystem: UnitSystem,
    ratesMap: Map<String, MaterialRateInfo>,
    onSelectPart: (String) -> Unit,
    onToggleMultiSelectPart: (String) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onZoomToPart: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDeletePart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (parts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.empty_free_parts),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (parts.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.multi_selected_count, selectedPartIds.size),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedPartIds.size > 1) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onSelectAll,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .testTag("studio_outliner_select_all")
                    ) {
                        Text(stringResource(R.string.select_all_parts), style = MaterialTheme.typography.labelSmall)
                    }
                    if (selectedPartIds.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearSelection,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("studio_outliner_clear")
                        ) {
                            Text(stringResource(R.string.clear_selection), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        parts.forEach { part ->
            val isSel = part.id in selectedPartIds || part.id == selectedPartId
            val matName = ratesMap[part.materialId]?.name ?: part.materialId
            val tilt = part.tiltRotationDeg
            val hasTilt = abs(tilt.rx) > 0.5 || abs(tilt.ry) > 0.5 || abs(tilt.rz) > 0.5
            Surface(
                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSel) 2.dp else 1.dp,
                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onSelectPart(part.id) }
                    .testTag("studio_outliner_part_${part.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onToggleMultiSelectPart(part.id) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("studio_outliner_check_${part.id}")
                    ) {
                        Icon(
                            imageVector = if (isSel) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = stringResource(R.string.tool_multi_select),
                            tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = part.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val lStr = UnitConverter.format(part.lengthMm, unitSystem)
                        val wStr = UnitConverter.format(part.widthMm, unitSystem)
                        val tStr = "${part.thicknessMm.roundToInt()}mm"
                        val tiltNote = if (hasTilt) " • ${tilt.rx.roundToInt()}°/${tilt.ry.roundToInt()}°/${tilt.rz.roundToInt()}°" else ""
                        Text(
                            text = "$lStr × $wStr × $tStr • $matName$tiltNote",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onZoomToPart(part.id) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.CenterFocusStrong,
                            contentDescription = stringResource(R.string.zoom_selected_part),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onToggleLock(part.id) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            if (part.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = stringResource(if (part.isLocked) R.string.unlock_part else R.string.lock_part),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeletePart(part.id) },
                        enabled = !part.isLocked,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = if (part.isLocked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
