package com.bilal.woodworks.ui.screens.compartment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.NumericStepperField
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeMaterialPaletteCard(
    autoAdjustNewParts: Boolean,
    onAutoAdjustChange: (Boolean) -> Unit,
    onAddPrimitive: (FreePrimitiveType, Boolean) -> Unit,
    onOpenProductPresets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(FreePrimitiveType.LENGTH_TIMBER, R.string.prim_length_wood, Icons.Default.Straighten),
        Triple(FreePrimitiveType.POST_LEG, R.string.prim_post_leg, Icons.Default.ViewWeek),
        Triple(FreePrimitiveType.PLYWOOD_SHEET, R.string.prim_plywood, Icons.Default.Layers),
        Triple(FreePrimitiveType.MDF_SHEET, R.string.prim_mdf, Icons.Default.ViewAgenda),
        Triple(FreePrimitiveType.LAMINATE_UV_SHEET, R.string.prim_laminate_uv, Icons.Default.AutoAwesomeMosaic),
        Triple(FreePrimitiveType.PVC_SHEET, R.string.prim_pvc_sheet, Icons.Default.Shield),
        Triple(FreePrimitiveType.PVC_GOLA, R.string.prim_pvc_gola, Icons.Default.DragHandle),
        Triple(FreePrimitiveType.PVC_TRIM_STRIP, R.string.prim_pvc_patti, Icons.Default.HorizontalRule),
        Triple(FreePrimitiveType.BACK_SHEET_6MM, R.string.prim_back_6mm, Icons.Default.CheckBoxOutlineBlank),
        Triple(FreePrimitiveType.GLASS_PANEL, R.string.prim_glass, Icons.Default.Window),
        Triple(FreePrimitiveType.MIRROR_PANEL, R.string.prim_mirror, Icons.Default.Flip),
        Triple(FreePrimitiveType.JALI_PANEL, R.string.prim_jali, Icons.Default.GridOn),
        Triple(FreePrimitiveType.HARDWARE_ROD, R.string.prim_rod, Icons.Default.LinearScale)
    )

    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.create_materials_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onOpenProductPresets,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("palette_more_parts_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.more_product_parts),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Auto-Adjust vs Manual Place toggle
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = autoAdjustNewParts,
                    onClick = { onAutoAdjustChange(true) },
                    leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            stringResource(R.string.auto_fit_new_parts),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mode_auto_adjust_parts")
                )
                FilterChip(
                    selected = !autoAdjustNewParts,
                    onClick = { onAutoAdjustChange(false) },
                    leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            stringResource(R.string.manual_place_new_parts),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mode_manual_place_parts")
                )
            }

            // Separate buttons for every core material / 3ds Max-style primitive
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items.forEach { (primitive, labelRes, icon) ->
                    OutlinedButton(
                        onClick = { onAddPrimitive(primitive, autoAdjustNewParts) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("prim_${primitive.name.lowercase()}")
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(labelRes),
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
fun AddFreePartPresetDialog(
    productType: ProductType = ProductType.CUSTOM,
    starterMode: CustomStarterMode = CustomStarterMode.BLANK,
    initialAutoAdjust: Boolean = true,
    onDismiss: () -> Unit,
    onSelectPreset: (FreePartPreset, Boolean) -> Unit
) {
    var autoAdjust by remember { mutableStateOf(initialAutoAdjust) }
    val labelMap = mapOf(
        FreePartPreset.SHELF_BOARD to R.string.part_preset_shelf,
        FreePartPreset.VERTICAL_PARTITION to R.string.part_preset_partition,
        FreePartPreset.BACK_PANEL to R.string.part_preset_back,
        FreePartPreset.LEG_POST to R.string.part_preset_leg,
        FreePartPreset.RAIL_X to R.string.part_preset_rail_x,
        FreePartPreset.RAIL_Z to R.string.part_preset_rail_z,
        FreePartPreset.DOOR_HINGED to R.string.part_preset_door,
        FreePartPreset.DOOR_SLIDING to R.string.part_preset_sliding_door,
        FreePartPreset.DRAWER to R.string.part_preset_drawer,
        FreePartPreset.HANGER_ROD to R.string.part_preset_rod,
        FreePartPreset.GLASS_PANEL to R.string.part_preset_glass,
        FreePartPreset.MIRROR_PANEL to R.string.part_preset_mirror,
        FreePartPreset.JALI_PANEL to R.string.part_preset_jali,
        FreePartPreset.TABLE_TOP to R.string.part_preset_table_top,
        FreePartPreset.COUNTERTOP_SLAB to R.string.part_preset_countertop,
        FreePartPreset.BED_SLAT to R.string.part_preset_bed_slat,
        FreePartPreset.HEADBOARD_PANEL to R.string.part_preset_headboard,
        FreePartPreset.CHAIR_SEAT to R.string.part_preset_chair_seat,
        FreePartPreset.CHAIR_BACKREST to R.string.part_preset_chair_backrest,
        FreePartPreset.GRILL_BAR to R.string.part_preset_grill_bar
    )

    val productLabelRes = when (productType) {
        ProductType.ALMARI -> R.string.product_almari
        ProductType.TABLE -> R.string.product_table
        ProductType.DOOR_CHOWKHAT -> R.string.product_door
        ProductType.CHAIR -> R.string.product_chair
        ProductType.STOOL -> R.string.product_stool
        ProductType.BED -> R.string.product_bed
        ProductType.WINDOW_FRAME -> R.string.product_window
        ProductType.KITCHEN_CABINET -> R.string.product_kitchen
        ProductType.SHELF_RACK -> R.string.product_rack
        ProductType.CUSTOM -> R.string.product_free_design
    }

    val allowedPresets = remember(productType, starterMode) {
        FreeDesignEngine.presetsForProduct(productType, starterMode)
    }

    val glass = LocalGlassStyle.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = glass.dialogColor,
        title = {
            com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
            Text(
                stringResource(R.string.add_part_for_product, stringResource(productLabelRes)),
                maxLines = 2
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = autoAdjust,
                        onClick = { autoAdjust = true },
                        label = { Text(stringResource(R.string.auto_fit_new_parts), maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = !autoAdjust,
                        onClick = { autoAdjust = false },
                        label = { Text(stringResource(R.string.manual_place_new_parts), maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                allowedPresets.forEach { preset ->
                    val labelRes = labelMap[preset] ?: R.string.add_custom_part
                    OutlinedButton(
                        onClick = {
                            onSelectPreset(preset, autoAdjust)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("add_preset_${preset.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = when (preset) {
                                FreePartPreset.DOOR_HINGED, FreePartPreset.DOOR_SLIDING -> Icons.Default.MeetingRoom
                                FreePartPreset.DRAWER -> Icons.Default.Inbox
                                FreePartPreset.LEG_POST -> Icons.Default.TableBar
                                FreePartPreset.TABLE_TOP, FreePartPreset.COUNTERTOP_SLAB -> Icons.Default.TableRestaurant
                                FreePartPreset.CHAIR_SEAT, FreePartPreset.CHAIR_BACKREST -> Icons.Default.Chair
                                FreePartPreset.BED_SLAT, FreePartPreset.HEADBOARD_PANEL -> Icons.Default.Bed
                                FreePartPreset.GLASS_PANEL, FreePartPreset.MIRROR_PANEL, FreePartPreset.JALI_PANEL, FreePartPreset.GRILL_BAR -> Icons.Default.Window
                                FreePartPreset.HANGER_ROD -> Icons.Default.HorizontalRule
                                else -> Icons.Default.ViewModule
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), maxLines = 1, softWrap = false)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreePartGeometryControls(
    part: WoodPart,
    spec: ProductSpec.CustomSpec,
    unitSystem: UnitSystem,
    viewModel: EditorViewModel,
    isMovePartMode: Boolean = false,
    onToggleMovePartMode: (() -> Unit)? = null,
    showDimensionsEditor: Boolean = true
) {
    val orientation = FreeDesignEngine.getOrientation(part)
    val nudgeBig = UnitConverter.MM_PER_INCH
    val nudgeSmall = UnitConverter.MM_PER_SUTAR

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick action row: Move 3D, Auto-Adjust, Duplicate, Mirror X, Lock, Delete
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onToggleMovePartMode != null) {
                FilterChip(
                    selected = isMovePartMode,
                    onClick = onToggleMovePartMode,
                    leadingIcon = { Icon(Icons.Default.ControlCamera, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(stringResource(R.string.toggle_move_part), maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("free_move_3d_chip")
                )
            }
            FilledTonalButton(
                onClick = { viewModel.autoAdjustFreePart(part.id) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("auto_adjust_part_btn")
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.auto_adjust_part), maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { viewModel.duplicateFreePart(part.id) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("free_duplicate_part_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_duplicate), maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { viewModel.mirrorFreePartX(part.id) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("free_mirror_part_btn")
            ) {
                Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.mirror_x), maxLines = 1, softWrap = false)
            }
            FilterChip(
                selected = part.isLocked,
                onClick = { viewModel.toggleFreePartLock(part.id) },
                leadingIcon = {
                    Icon(
                        if (part.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        stringResource(
                            if (part.isLocked) R.string.unlock_part else R.string.lock_part
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("free_lock_part_btn")
            )
            OutlinedButton(
                onClick = { viewModel.removeFreePart(part.id) },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("free_delete_part_btn")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_delete), maxLines = 1, softWrap = false)
            }
        }

        // Smart Snapping Shortcuts
        Text(
            text = stringResource(R.string.snap_settings_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val snapButtons = listOf(
                SnapTarget.FLOOR to R.string.snap_to_floor,
                SnapTarget.ON_TOP_NEIGHBOR to R.string.snap_on_top,
                SnapTarget.UNDER_NEIGHBOR to R.string.snap_under,
                SnapTarget.LEFT_NEIGHBOR to R.string.snap_to_left,
                SnapTarget.RIGHT_NEIGHBOR to R.string.snap_to_right,
                SnapTarget.FRONT_FLUSH to R.string.snap_front_flush,
                SnapTarget.BACK_FLUSH to R.string.snap_back_flush,
                SnapTarget.CENTER_X to R.string.snap_center_x,
                SnapTarget.CENTER_Z to R.string.snap_center_z
            )
            snapButtons.forEach { (target, labelRes) ->
                OutlinedButton(
                    onClick = { viewModel.snapFreePart(part.id, target) },
                    enabled = !part.isLocked,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("snap_${target.name.lowercase()}")
                ) {
                    Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                }
            }
        }

        // Position & Nudge (X / Y / Z)
        Text(
            text = "${stringResource(R.string.part_position_label)}  (X:${part.positionMm.x.roundToInt()}  Y:${part.positionMm.y.roundToInt()}  Z:${part.positionMm.z.roundToInt()} mm)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dxMm = -nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("X -1 in", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dxMm = -nudgeSmall) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("X -1 sut", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dxMm = nudgeSmall) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("X +1 sut", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dxMm = nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("X +1 in", maxLines = 1, softWrap = false)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dyMm = -nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Y -1 in", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dyMm = nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Y +1 in", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dzMm = -nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Z -1 in", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = { viewModel.nudgeFreePart(part.id, dzMm = nudgeBig) }, enabled = !part.isLocked, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Z +1 in", maxLines = 1, softWrap = false)
            }
        }

        // Exact Manual X / Y / Z entry (mm)
        var manualXMm by remember(part.id, part.positionMm.x) { mutableDoubleStateOf(part.positionMm.x) }
        var manualYMm by remember(part.id, part.positionMm.y) { mutableDoubleStateOf(part.positionMm.y) }
        var manualZMm by remember(part.id, part.positionMm.z) { mutableDoubleStateOf(part.positionMm.z) }

        Text(
            text = stringResource(R.string.manual_xyz_pos),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumericStepperField(
                prefixLabel = "X",
                value = manualXMm,
                onValueChange = { manualXMm = it },
                enabled = !part.isLocked,
                stepAmount = 5.0,
                resetKey = part.id to part.positionMm.x,
                testTag = "free_move_x",
                modifier = Modifier.weight(1f)
            )
            NumericStepperField(
                prefixLabel = "Y",
                value = manualYMm,
                onValueChange = { manualYMm = it },
                enabled = !part.isLocked,
                stepAmount = 5.0,
                resetKey = part.id to part.positionMm.y,
                testTag = "free_move_y",
                modifier = Modifier.weight(1f)
            )
            NumericStepperField(
                prefixLabel = "Z",
                value = manualZMm,
                onValueChange = { manualZMm = it },
                enabled = !part.isLocked,
                stepAmount = 5.0,
                resetKey = part.id to part.positionMm.z,
                testTag = "free_move_z",
                modifier = Modifier.weight(1f)
            )
        }
        FilledTonalButton(
            onClick = {
                viewModel.moveFreePartTo(
                    partId = part.id,
                    xMm = manualXMm,
                    yMm = manualYMm,
                    zMm = manualZMm
                )
            },
            enabled = !part.isLocked,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("apply_manual_xyz_btn")
        ) {
            Text(stringResource(R.string.apply_position), maxLines = 1, softWrap = false)
        }

        // Board Orientation Presets
        Text(
            text = stringResource(R.string.part_orientation_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val orientations = listOf(
                BoardOrientation.FLAT_HORIZONTAL to R.string.orient_flat,
                BoardOrientation.UPRIGHT_SIDE to R.string.orient_side,
                BoardOrientation.UPRIGHT_FRONT to R.string.orient_front,
                BoardOrientation.RAIL_X to R.string.orient_rail_x,
                BoardOrientation.RAIL_Z to R.string.orient_rail_z,
                BoardOrientation.FLAT_Z to R.string.orient_flat_z
            )
            orientations.forEach { (ori, labelRes) ->
                FilterChip(
                    selected = orientation == ori,
                    onClick = { viewModel.updateFreePartGeometry(part.id, orientation = ori) },
                    enabled = !part.isLocked,
                    label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        if (part.role == PartRole.DOOR) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = part.openHingeLeft,
                    onClick = { viewModel.updateFreePartGeometry(part.id, openHingeLeft = !part.openHingeLeft) },
                    label = { Text(if (part.openHingeLeft) "Hinge Left" else "Hinge Right", maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
                FilterChip(
                    selected = part.isSlidingDoor,
                    onClick = { viewModel.updateFreePartGeometry(part.id, isSlidingDoor = !part.isSlidingDoor) },
                    label = { Text(if (part.isSlidingDoor) "Sliding Door" else "Hinged Door", maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        if (showDimensionsEditor) {
            var partName by remember(part.id, part.name) { mutableStateOf(part.name) }
            var lengthMm by remember(part.id, part.lengthMm) { mutableDoubleStateOf(part.lengthMm) }
            var widthMm by remember(part.id, part.widthMm) { mutableDoubleStateOf(part.widthMm) }
            var thickMm by remember(part.id, part.thicknessMm) { mutableDoubleStateOf(part.thicknessMm) }
            var qtyText by remember(part.id, part.quantity) { mutableStateOf(part.quantity.toString()) }

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = partName,
                    onValueChange = { partName = it },
                    label = { Text(stringResource(R.string.part_name_label)) },
                    singleLine = true,
                    enabled = !part.isLocked,
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(stringResource(R.string.part_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = !part.isLocked,
                    modifier = Modifier.weight(1f)
                )
            }

            UnitDimensionInput(
                label = stringResource(R.string.dim_length),
                valueMm = lengthMm,
                unitSystem = unitSystem,
                onValueMmChange = { lengthMm = it },
                testTagPrefix = "free_part_len"
            )
            UnitDimensionInput(
                label = stringResource(R.string.dim_width),
                valueMm = widthMm,
                unitSystem = unitSystem,
                onValueMmChange = { widthMm = it },
                testTagPrefix = "free_part_wid"
            )
            UnitDimensionInput(
                label = stringResource(R.string.dim_thickness),
                valueMm = thickMm,
                unitSystem = unitSystem,
                onValueMmChange = { thickMm = it },
                testTagPrefix = "free_part_thk"
            )

            Button(
                onClick = {
                    viewModel.updateFreePartGeometry(
                        partId = part.id,
                        name = partName,
                        lengthMm = lengthMm,
                        widthMm = widthMm,
                        thicknessMm = thickMm,
                        quantity = qtyText.toIntOrNull()?.coerceAtLeast(1)
                    )
                },
                enabled = !part.isLocked,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("free_part_apply_btn")
            ) {
                Text(stringResource(R.string.action_apply), maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeDesignPartsEditor(
    spec: ProductSpec.CustomSpec,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    var showAddPresetDialog by remember { mutableStateOf(false) }
    var autoAdjustNewParts by remember { mutableStateOf(true) }
    val selectedPart = spec.customParts.firstOrNull { it.id == uiState.selectedPartId }
        ?: spec.customParts.firstOrNull()

    // 3ds Max Style Material & Object Builder Palette
    FreeMaterialPaletteCard(
        autoAdjustNewParts = autoAdjustNewParts,
        onAutoAdjustChange = { autoAdjustNewParts = it },
        onAddPrimitive = { prim, auto -> viewModel.addFreePrimitive(prim, auto) },
        onOpenProductPresets = { showAddPresetDialog = true }
    )

    // Magnetic Snap Settings Card
    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.snap_magnetic_toggle),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = spec.snapEnabled,
                    onCheckedChange = { viewModel.updateFreeSnapConfig(snapEnabled = it) }
                )
            }
            if (spec.snapEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        3.175 to "1 sut",
                        12.7 to "1/2 in",
                        25.4 to "1 in"
                    ).forEach { (stepMm, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(spec.snapGridMm - stepMm) < 0.5,
                            onClick = { viewModel.updateFreeSnapConfig(snapGridMm = stepMm) },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
        }
    }

    // Add Part + Inventory Header
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Parts (${spec.customParts.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = { showAddPresetDialog = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("free_add_part_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_custom_part), maxLines = 1, softWrap = false)
        }
    }

    if (spec.customParts.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = glass.subtleColor),
            border = glass.borderStroke(1.dp, subtle = true)
        ) {
            Text(
                text = stringResource(R.string.empty_free_parts),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.customParts.forEach { part ->
                val isSel = part.id == selectedPart?.id
                Surface(
                    color = if (isSel) glass.accentTintColor else glass.cardColor,
                    border = if (isSel) {
                        glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 2.dp)
                    } else {
                        glass.borderStroke(1.dp)
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { viewModel.selectPart(part.id) }
                        .testTag("free_part_row_${part.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = part.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (part.isLocked) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = "${UnitConverter.format(part.lengthMm, uiState.activeUnit)} × ${UnitConverter.format(part.widthMm, uiState.activeUnit)} × ${part.thicknessMm.roundToInt()}mm (Qty ${part.quantity})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = part.role.name.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    if (selectedPart != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
            border = glass.borderStroke(1.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.selected_part_title)}: ${selectedPart.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FreePartGeometryControls(
                    part = selectedPart,
                    spec = spec,
                    unitSystem = uiState.activeUnit,
                    viewModel = viewModel,
                    isMovePartMode = uiState.isMovePartMode,
                    onToggleMovePartMode = { viewModel.toggleMovePartMode() },
                    showDimensionsEditor = true
                )
            }
        }
    }

    if (showAddPresetDialog) {
        val effectiveType = uiState.design?.let { FreeDesignEngine.resolveEffectiveProductType(it) }
            ?: spec.sourceProductType
            ?: ProductType.CUSTOM
        AddFreePartPresetDialog(
            productType = effectiveType,
            starterMode = spec.starterMode,
            initialAutoAdjust = autoAdjustNewParts,
            onDismiss = { showAddPresetDialog = false },
            onSelectPreset = { preset, autoAdjust -> viewModel.addFreePart(preset, autoAdjust) }
        )
    }
}

