package com.bilal.woodworks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlin.math.roundToInt

/**
 * In-viewer CAD HUD + Collapsible Tool Tray rendered inside the 3D Viewport:
 * - Top-Left: Move, Rotate (Orbit), Scale (Edge Resize) + Editable Selected/Overall Dimension chip
 * - Top-Right: Bin (Delete Selected Part when selected) + Fullscreen Toggle + Undo/Redo (when fullscreen)
 * - Bottom: Move Precision Arrow Pad + Toggle Arrow + Icon-only tool tray + Camera View text chips (with Perspective)
 */
@Composable
fun BoxScope.ViewerOverlayDock(
    design: DesignModel,
    uiState: EditorUiState,
    selectedPart: WoodPart?,
    isCustomDesign: Boolean,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    isFullScreen: Boolean,
    isTrayExpanded: Boolean,
    onToggleTray: () -> Unit,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMovePartMode: () -> Unit,
    onToggleEdgeEditMode: () -> Unit,
    onEditDimensionsClick: () -> Unit,
    onDeleteSelectedPart: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleWireframeMode: () -> Unit,
    onSelectCameraPreset: (CameraPreset) -> Unit,
    onToggleDoorsOpen: () -> Unit,
    onZoomSelectedPart: () -> Unit,
    onResetView: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleDimensions: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenViewerSettings: () -> Unit,
    onExplodedChange: (Float) -> Unit,
    onNudgeMovePart: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onAutoAdjustMovePart: () -> Unit,
    onFloorSnapMovePart: () -> Unit,
    onToggleRotatePartMode: () -> Unit = {},
    onToggleTransformGizmoMode: () -> Unit = {},
    isAdditiveMarquee: Boolean = false,
    onToggleMultiSelectMode: () -> Unit = {},
    onToggleAdditiveMarquee: () -> Unit = {},
    onSelectAllParts: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onDuplicateSelectedPartsGroup: () -> Unit = {},
    isMaterialDrawerOpen: Boolean = false,
    onToggleMaterialDrawer: () -> Unit = {},
    isHardwareDrawerOpen: Boolean = false,
    onToggleHardwareDrawer: () -> Unit = {}
) {
    val effectiveSelectedIds = remember(uiState.selectedPartIds, uiState.selectedPartId) {
        if (uiState.selectedPartIds.isNotEmpty()) uiState.selectedPartIds else setOfNotNull(uiState.selectedPartId)
    }
    val isGroupMulti = effectiveSelectedIds.size > 1

    // --- TOP-LEFT: Vertical Transform Tools (Orbit, Pan, Multi-Select, Move, Scale, Rotate Item) + HUD beside it ---
    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = 6.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        val isOrbitActive = !uiState.isTransformGizmoMode &&
            !uiState.isMovePartMode &&
            !uiState.isEdgeEditMode &&
            !uiState.isRotatePartMode &&
            !uiState.isPanMode &&
            !uiState.isMultiSelectMode
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FilledTonalIconToggleButton(
                    checked = isOrbitActive,
                    onCheckedChange = { onSelectOrbitTool() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("tray_orbit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cached,
                        contentDescription = stringResource(R.string.tool_orbit_cam),
                        modifier = Modifier.size(17.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = uiState.isPanMode,
                    onCheckedChange = { onTogglePanMode() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("top_pan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PanTool,
                        contentDescription = stringResource(R.string.tool_pan),
                        modifier = Modifier.size(17.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = uiState.isMultiSelectMode,
                    onCheckedChange = { onToggleMultiSelectMode() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("viewer_multiselect_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SelectAll,
                        contentDescription = stringResource(R.string.tool_multi_select),
                        modifier = Modifier.size(17.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = uiState.isTransformGizmoMode,
                    onCheckedChange = { onToggleTransformGizmoMode() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("viewer_universal_gizmo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Transform,
                        contentDescription = stringResource(R.string.tool_universal_gizmo),
                        modifier = Modifier.size(17.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = uiState.isMovePartMode,
                    onCheckedChange = { onToggleMovePartMode() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("toggle_move_part_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ControlCamera,
                        contentDescription = stringResource(R.string.tool_move),
                        modifier = Modifier.size(17.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = uiState.isEdgeEditMode,
                    onCheckedChange = { onToggleEdgeEditMode() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("toggle_edge_edit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = stringResource(R.string.tool_scale),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (uiState.isMultiSelectMode || isGroupMulti) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("viewer_multiselect_hud")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (effectiveSelectedIds.isEmpty()) {
                                stringResource(R.string.multi_select_hint)
                            } else {
                                stringResource(R.string.multi_selected_count, effectiveSelectedIds.size)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (uiState.isMultiSelectMode) {
                            FilterChip(
                                selected = isAdditiveMarquee,
                                onClick = onToggleAdditiveMarquee,
                                label = { Text(stringResource(R.string.multi_select_add_mode), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("viewer_marquee_add_btn")
                            )
                        }
                        if (design.parts.size > 1) {
                            TextButton(
                                onClick = onSelectAllParts,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 32.dp, minHeight = 28.dp)
                                    .height(28.dp)
                                    .testTag("viewer_select_all_btn")
                            ) {
                                Text(stringResource(R.string.select_all_parts), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (effectiveSelectedIds.isNotEmpty()) {
                            TextButton(
                                onClick = onClearSelection,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 32.dp, minHeight = 28.dp)
                                    .height(28.dp)
                                    .testTag("viewer_clear_sel_btn")
                            ) {
                                Text(stringResource(R.string.clear_selection), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Editable Dimension Chip (shows Selected Part L x W x T, or Overall W x H x D)
            if (!isGroupMulti && (selectedPart != null || uiState.showDimensions)) {
            val dimText = if (selectedPart != null) {
                val lStr = UnitConverter.format(selectedPart.lengthMm, uiState.activeUnit)
                val wStr = UnitConverter.format(selectedPart.widthMm, uiState.activeUnit)
                val tStr = UnitConverter.format(selectedPart.thicknessMm, uiState.activeUnit)
                "${selectedPart.name.take(12)}: $lStr × $wStr × $tStr"
            } else {
                val wLabel = UnitConverter.format(design.spec.overallWidthMm, uiState.activeUnit)
                val hLabel = UnitConverter.format(design.spec.overallHeightMm, uiState.activeUnit)
                val dLabel = UnitConverter.format(design.spec.overallDepthMm, uiState.activeUnit)
                "W $wLabel × H $hLabel × D $dLabel"
            }
            Surface(
                onClick = onEditDimensionsClick,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 3.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedPart != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .widthIn(max = 200.dp)
                    .defaultMinSize(minHeight = 32.dp)
                    .testTag("viewer_editable_dimension_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = dimText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.tap_to_edit_dim),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Selected Part Observation Breakdown (only when single part has Chool: Total Length, Chool Length, Without-Chool L × W × H)
        if (!isGroupMulti && selectedPart != null) {
            val breakdown = remember(design, selectedPart.id) {
                FrameJoineryEngine.computePartBreakdown(
                    part = selectedPart,
                    joints = FrameJoineryEngine.extractFrameJoints(design)
                )
            }
            if (breakdown.totalChoolLengthMm > 0.5) {
                val unit = uiState.activeUnit
                val totalLenStr = UnitConverter.format(breakdown.totalLengthMm, unit)
                val sumStr = UnitConverter.format(breakdown.totalChoolLengthMm, unit)
                val choolStr = if (breakdown.choolEndCount > 1) {
                    val eachStr = UnitConverter.format(breakdown.singleChoolDepthMm, unit)
                    "$sumStr (${breakdown.choolEndCount}× $eachStr)"
                } else {
                    sumStr
                }
                val clearLStr = UnitConverter.format(breakdown.clearLengthMm, unit)
                val clearWStr = UnitConverter.format(breakdown.clearWidthMm, unit)
                val clearHStr = UnitConverter.format(breakdown.clearHeightMm, unit)

                Surface(
                    onClick = onEditDimensionsClick,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    shape = RoundedCornerShape(10.dp),
                    tonalElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .testTag("selected_part_inspection_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.inspect_total_length),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = totalLenStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.inspect_chool_length),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = choolStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD97706),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = stringResource(R.string.inspect_clear_area_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$clearLStr × $clearWStr × $clearHStr",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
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

    // --- TOP-RIGHT: Bin (only when selected) + Fullscreen Toggle + Undo/Redo (in Fullscreen) ---
    Column(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 6.dp, top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (effectiveSelectedIds.isNotEmpty()) {
                    val hasUnlocked = design.parts.any { it.id in effectiveSelectedIds && !it.isLocked }
                    FilledTonalIconButton(
                        onClick = onDuplicateSelectedPartsGroup,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("viewer_duplicate_part_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(if (isGroupMulti) R.string.group_duplicate else R.string.action_duplicate),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onDeleteSelectedPart,
                        enabled = hasUnlocked,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("viewer_delete_part_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(if (isGroupMulti) R.string.group_delete else R.string.action_delete),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                FilledTonalIconToggleButton(
                    checked = isMaterialDrawerOpen,
                    onCheckedChange = { onToggleMaterialDrawer() },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("viewer_material_library_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Texture,
                        contentDescription = stringResource(R.string.material_library_title),
                        modifier = Modifier.size(18.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = isHardwareDrawerOpen,
                    onCheckedChange = { onToggleHardwareDrawer() },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("viewer_hardware_library_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = stringResource(R.string.hardware_catalog_title),
                        modifier = Modifier.size(18.dp)
                    )
                }
                FilledTonalIconToggleButton(
                    checked = isFullScreen,
                    onCheckedChange = { onToggleFullScreen() },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("viewport_fullscreen_toggle")
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = stringResource(
                            if (isFullScreen) R.string.exit_fullscreen else R.string.toggle_fullscreen
                        ),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (isFullScreen) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onUndo,
                        enabled = uiState.canUndo,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("fullscreen_undo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.action_undo),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onRedo,
                        enabled = uiState.canRedo,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("fullscreen_redo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.action_redo),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // --- BOTTOM DOCK: Move Arrow Pad + Bare Arrow Tray Toggle + Compact Icon Tools (with Pan Hand) & Camera Views ---
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedVisibility(
            visible = uiState.isMovePartMode && (isCustomDesign || effectiveSelectedIds.isNotEmpty()) && effectiveSelectedIds.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            MovePrecisionArrowBar(
                hasSingleSelection = !isGroupMulti && selectedPart != null,
                onNudge = onNudgeMovePart,
                onAutoAdjust = onAutoAdjustMovePart,
                onSnapFloor = onFloorSnapMovePart
            )
        }

        // Bare Arrow Toggle (no background, no icon, no text) to expand/collapse the Tools tray
        val arrowTint = if (uiState.viewerTheme == ViewportTheme.DARK_STUDIO) {
            Color(0xFFF1F5F9)
        } else {
            Color(0xFF1F2937)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clickable(onClick = onToggleTray)
                .testTag("viewer_tray_toggle_btn")
        ) {
            Icon(
                imageVector = if (isTrayExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                contentDescription = stringResource(
                    if (isTrayExpanded) R.string.viewer_hide_tray else R.string.viewer_show_tray
                ),
                tint = arrowTint,
                modifier = Modifier.size(28.dp)
            )
        }

        AnimatedVisibility(
            visible = isTrayExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("viewer_tool_tray")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Row 1: Compact Icon-ONLY Tool & Helper Buttons (includes Pan with Hand icon)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconToggleButton(
                            checked = uiState.isPanMode,
                            onCheckedChange = { onTogglePanMode() },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("tray_pan_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PanTool,
                                contentDescription = stringResource(R.string.tool_pan),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconToggleButton(
                            checked = uiState.isWireframeMode,
                            onCheckedChange = { onToggleWireframeMode() },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_wireframe_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = stringResource(R.string.toggle_wireframe),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (hasDoors || hasDrawers) {
                            FilledTonalIconToggleButton(
                                checked = uiState.doorsOpen,
                                onCheckedChange = { onToggleDoorsOpen() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MeetingRoom,
                                    contentDescription = stringResource(
                                        if (hasDoors && uiState.doorsOpen) R.string.toggle_doors_close
                                        else if (hasDoors) R.string.toggle_doors_open
                                        else if (uiState.doorsOpen) R.string.toggle_drawers_close
                                        else R.string.toggle_drawers_open
                                    ),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (effectiveSelectedIds.isNotEmpty()) {
                            FilledTonalIconButton(
                                onClick = onZoomSelectedPart,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("zoom_part_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = stringResource(R.string.zoom_selected_part),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onResetView,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("reset_camera_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = stringResource(R.string.reset_3d_view),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconToggleButton(
                            checked = uiState.viewerShowGrid,
                            onCheckedChange = { onToggleGrid() },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("tray_grid_toggle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = stringResource(R.string.viewer_grid_short),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconToggleButton(
                            checked = uiState.showDimensions,
                            onCheckedChange = { onToggleDimensions() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = stringResource(R.string.toggle_dimensions),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onEditDimensionsClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("tray_edit_dim_color_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = stringResource(R.string.material_color_title),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onCaptureSnapshot,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = stringResource(R.string.capture_snapshot),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onOpenViewerSettings,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("viewer_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(R.string.viewer_settings_btn),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Row 2: Compact Camera View Presets WITH text labels (3D, Persp, Top, Left, Right, Bottom, Front)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CameraPreset.entries.forEach { preset ->
                            val label = when (preset) {
                                CameraPreset.ISOMETRIC -> stringResource(R.string.view_3d)
                                CameraPreset.PERSPECTIVE -> stringResource(R.string.view_perspective)
                                CameraPreset.TOP -> stringResource(R.string.view_top)
                                CameraPreset.LEFT -> stringResource(R.string.view_left)
                                CameraPreset.RIGHT -> stringResource(R.string.view_right)
                                CameraPreset.BOTTOM -> stringResource(R.string.view_bottom)
                                CameraPreset.FRONT -> stringResource(R.string.view_front)
                            }
                            FilterChip(
                                selected = uiState.cameraPreset == preset,
                                onClick = { onSelectCameraPreset(preset) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("camera_view_${preset.name.lowercase()}")
                            )
                        }
                    }

                    if (isFullScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.exploded_view),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(Modifier.width(8.dp))
                            Slider(
                                value = uiState.explodedFactor,
                                onValueChange = onExplodedChange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovePrecisionArrowBar(
    hasSingleSelection: Boolean,
    onNudge: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onAutoAdjust: () -> Unit,
    onSnapFloor: () -> Unit
) {
    var stepMm by remember { mutableDoubleStateOf(10.0) }
    val stepOptions = listOf(1.0 to "1mm", 10.0 to "10mm", 25.4 to "1\"")

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("move_arrow_pad")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stepOptions.forEach { (valueMm, label) ->
                FilterChip(
                    selected = kotlin.math.abs(stepMm - valueMm) < 0.2,
                    onClick = { stepMm = valueMm },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    modifier = Modifier.height(32.dp)
                )
            }
            VerticalDivider(modifier = Modifier.height(20.dp))

            // Red X Arrows (-X / +X)
            FilledTonalButton(
                onClick = { onNudge(-stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_neg_x")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move -X", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("X", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_pos_x")
            ) {
                Text("X", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move +X", modifier = Modifier.size(14.dp))
            }

            // Green Y Arrows (+Y / -Y)
            FilledTonalButton(
                onClick = { onNudge(0.0, stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_pos_y")
            ) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Move +Y", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, -stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_neg_y")
            ) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Move -Y", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            // Blue Z Arrows (+Z Front / -Z Back)
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, stepMm) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_pos_z")
            ) {
                Icon(Icons.Default.SouthWest, contentDescription = "Move +Z Forward", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z+", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, -stepMm) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                    .height(32.dp)
                    .testTag("move_arrow_neg_z")
            ) {
                Icon(Icons.Default.NorthEast, contentDescription = "Move -Z Back", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z-", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            if (hasSingleSelection) {
                VerticalDivider(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = onAutoAdjust,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 32.dp)
                        .height(32.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.auto_adjust_part), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onSnapFloor,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 32.dp)
                        .height(32.dp)
                ) {
                    Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.snap_to_floor), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ViewerSettingsBottomSheet(
    uiState: EditorUiState,
    customSpec: ProductSpec.CustomSpec?,
    onDismiss: () -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetGridSpacingMm: (Int) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onToggleDimensions: () -> Unit,
    onSetShowAllPartsDimensions: (Boolean) -> Unit,
    onSetViewportTheme: (ViewportTheme) -> Unit,
    onSetLightingBrightness: (Float) -> Unit,
    onSetCameraSensitivity: (Float) -> Unit,
    onToggleSnapEnabled: (Boolean) -> Unit,
    onSetSnapGridMm: (Double) -> Unit,
    onResetView: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.viewer_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onResetView,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.reset_3d_view), maxLines = 1, softWrap = false)
                }
            }

            HorizontalDivider()

            // Floor Grid Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GridOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.viewer_grid_toggle), style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = uiState.viewerShowGrid,
                    onCheckedChange = onSetShowGrid,
                    modifier = Modifier.testTag("viewer_setting_grid_switch")
                )
            }

            // Grid Cell Spacing Options
            Text(stringResource(R.string.viewer_grid_spacing), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(50 to "50 mm", 100 to "100 mm", 150 to "150 mm (6\")", 305 to "305 mm (1 ft)").forEach { (mm, label) ->
                    FilterChip(
                        selected = uiState.viewerGridSpacingMm == mm,
                        onClick = { onSetGridSpacingMm(mm) },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            // Origin Axes Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ControlCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.viewer_axes_toggle), style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = uiState.viewerShowAxes,
                    onCheckedChange = onSetShowAxes,
                    modifier = Modifier.testTag("viewer_setting_axes_switch")
                )
            }

            // Wood Markings On/Off Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.viewer_dimensions_toggle), style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = uiState.showDimensions,
                    onCheckedChange = { onToggleDimensions() },
                    modifier = Modifier.testTag("viewer_setting_dims_switch")
                )
            }

            // Show All Items vs Show Selected Item Toggle Switch
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.viewer_marking_scope_toggle),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(
                                if (uiState.showAllPartsDimensions) R.string.viewer_marking_all_desc
                                else R.string.viewer_marking_selected_desc
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = uiState.showAllPartsDimensions,
                        enabled = uiState.showDimensions,
                        onCheckedChange = onSetShowAllPartsDimensions,
                        modifier = Modifier.testTag("viewer_setting_marking_scope_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.showAllPartsDimensions,
                        enabled = uiState.showDimensions,
                        onClick = { onSetShowAllPartsDimensions(true) },
                        label = {
                            Text(
                                text = stringResource(R.string.marking_scope_all),
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("marking_scope_all_chip")
                    )
                    FilterChip(
                        selected = !uiState.showAllPartsDimensions,
                        enabled = uiState.showDimensions,
                        onClick = { onSetShowAllPartsDimensions(false) },
                        label = {
                            Text(
                                text = stringResource(R.string.marking_scope_selected),
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("marking_scope_selected_chip")
                    )
                }
            }

            HorizontalDivider()

            // Viewport Theme
            Text(stringResource(R.string.viewer_theme_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ViewportTheme.WARM_STUDIO to stringResource(R.string.viewer_theme_warm),
                    ViewportTheme.LIGHT_CAD to stringResource(R.string.viewer_theme_light),
                    ViewportTheme.DARK_STUDIO to stringResource(R.string.viewer_theme_dark)
                ).forEach { (theme, label) ->
                    FilterChip(
                        selected = uiState.viewerTheme == theme,
                        onClick = { onSetViewportTheme(theme) },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            // Studio Lighting Brightness
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.viewer_lighting_label), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${(uiState.viewerLightingBrightness * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.viewerLightingBrightness,
                onValueChange = onSetLightingBrightness,
                valueRange = 0.6f..1.5f
            )

            // Orbit & Pan Sensitivity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.viewer_sensitivity_label), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${String.format("%.1f", uiState.viewerCameraSensitivity)}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.viewerCameraSensitivity,
                onValueChange = onSetCameraSensitivity,
                valueRange = 0.5f..1.8f
            )

            // Free Design Snap Settings (when editing Custom / Free Design)
            if (customSpec != null) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.viewer_snap_label), style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = customSpec.snapEnabled,
                        onCheckedChange = onToggleSnapEnabled
                    )
                }
                if (customSpec.snapEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(6.35 to "2 sut (6mm)", 12.7 to "1/2\" (13mm)", 25.4 to "1\" (25mm)").forEach { (gMm, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(customSpec.snapGridMm - gMm) < 1.0,
                                onClick = { onSetSnapGridMm(gMm) },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
