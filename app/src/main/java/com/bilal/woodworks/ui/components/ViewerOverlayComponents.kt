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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ViewerTooltipWrapper(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Text(
                    text = tooltipText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        state = rememberTooltipState(),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
internal fun ViewerTooltipIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String = contentDescription,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    ViewerTooltipWrapper(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    checked -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                },
                border = if (checked && enabled) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primaryContainer)
                } else {
                    null
                },
                tonalElevation = if (checked) 4.dp else 0.dp,
                shadowElevation = if (checked) 3.dp else 0.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = when {
                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
                            checked -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ViewerTooltipIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String = contentDescription,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTagName: String? = null
) {
    ViewerTooltipWrapper(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ActiveToolStatusPill(
    uiState: EditorUiState,
    modifier: Modifier = Modifier
) {
    val (toolIcon, toolLabel) = when {
        uiState.isTransformGizmoMode -> Icons.Default.Transform to stringResource(R.string.tool_universal_gizmo)
        uiState.isMovePartMode -> Icons.Default.ControlCamera to stringResource(R.string.tool_move)
        uiState.isEdgeEditMode -> Icons.Default.OpenInFull to stringResource(R.string.tool_scale)
        uiState.isRotatePartMode -> Icons.Default.RotateRight to stringResource(R.string.tool_rotate)
        uiState.isMultiSelectMode -> Icons.Default.SelectAll to stringResource(R.string.tool_multi_select)
        uiState.isPanMode -> Icons.Default.PanTool to stringResource(R.string.tool_pan)
        else -> Icons.Default.Cached to stringResource(R.string.tool_orbit_cam)
    }
    val isEditToolActive = uiState.isTransformGizmoMode || uiState.isMovePartMode ||
        uiState.isEdgeEditMode || uiState.isRotatePartMode || uiState.isMultiSelectMode || uiState.isPanMode

    Surface(
        color = if (isEditToolActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEditToolActive) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = modifier.testTag("active_tool_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = toolIcon,
                contentDescription = null,
                tint = if (isEditToolActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.active_tool_badge, toolLabel),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isEditToolActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Unified top-embedded Tools Tray + Excluded Actions sub-bar directly underneath:
 * - Row 1 (`viewer_top_tools_tray`): Flush top-embedded horizontal strip with ALL tools.
 * - Row 2 (`viewer_excluded_actions_row`): Active tool pill + Editable Dimension pill + Multi-select HUD on Left;
 *   Excluded quick actions (Duplicate, Delete, Modifier Sheet Toggle, Fullscreen, Settings, Undo/Redo) on Right.
 * - Collapsible camera presets / exploded view bar directly beneath Row 2 when toggled open.
 */
@Composable
fun BoxScope.TopEmbeddedToolsTrayAndActions(
    design: DesignModel,
    uiState: EditorUiState,
    selectedPart: WoodPart?,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    isFullScreen: Boolean,
    showFullScreenToggle: Boolean,
    showFullscreenUndoRedo: Boolean,
    isModifierSheetOpen: Boolean,
    onToggleModifierSheet: () -> Unit,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onToggleTransformGizmoMode: () -> Unit,
    onToggleMovePartMode: () -> Unit,
    onToggleEdgeEditMode: () -> Unit,
    onToggleRotatePartMode: () -> Unit,
    onToggleWireframeMode: () -> Unit,
    onToggleDoorsOpen: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleDimensions: () -> Unit,
    onSelectCameraPreset: (CameraPreset) -> Unit,
    isMaterialDrawerOpen: Boolean,
    onToggleMaterialDrawer: () -> Unit,
    isHardwareDrawerOpen: Boolean,
    onToggleHardwareDrawer: () -> Unit,
    onZoomSelectedPart: () -> Unit,
    onResetView: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onExplodedChange: (Float) -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenViewerSettings: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    isAdditiveMarquee: Boolean,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit
) {
    val effectiveSelectedIds = remember(uiState.selectedPartIds, uiState.selectedPartId) {
        if (uiState.selectedPartIds.isNotEmpty()) uiState.selectedPartIds else setOfNotNull(uiState.selectedPartId)
    }
    val hasSelection = effectiveSelectedIds.isNotEmpty()
    val isGroupMulti = effectiveSelectedIds.size > 1
    var isCameraViewsExpanded by remember { mutableStateOf(false) }
    var isExplodedSliderExpanded by remember { mutableStateOf(false) }

    val isOrbitActive = !uiState.isTransformGizmoMode &&
        !uiState.isMovePartMode &&
        !uiState.isEdgeEditMode &&
        !uiState.isRotatePartMode &&
        !uiState.isPanMode &&
        !uiState.isMultiSelectMode

    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
    ) {
        // 1. TOP EMBEDDED TOOLS TRAY (contains all tools)
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
            tonalElevation = 5.dp,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("viewer_top_tools_tray")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerTooltipIconToggleButton(
                    checked = isOrbitActive,
                    onCheckedChange = { onSelectOrbitTool() },
                    icon = Icons.Default.Cached,
                    contentDescription = stringResource(R.string.tool_orbit_cam),
                    tooltipText = stringResource(R.string.tooltip_orbit_cam),
                    testTagName = "tray_orbit_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isPanMode,
                    onCheckedChange = { onTogglePanMode() },
                    icon = Icons.Default.PanTool,
                    contentDescription = stringResource(R.string.tool_pan),
                    tooltipText = stringResource(R.string.tooltip_pan),
                    testTagName = "top_pan_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isMultiSelectMode,
                    onCheckedChange = { onToggleMultiSelectMode() },
                    icon = Icons.Default.SelectAll,
                    contentDescription = stringResource(R.string.tool_multi_select),
                    tooltipText = stringResource(R.string.tooltip_multi_select),
                    testTagName = "viewer_multiselect_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isTransformGizmoMode,
                    onCheckedChange = { onToggleTransformGizmoMode() },
                    icon = Icons.Default.Transform,
                    contentDescription = stringResource(R.string.tool_universal_gizmo),
                    tooltipText = stringResource(R.string.tooltip_universal_gizmo),
                    testTagName = "viewer_universal_gizmo_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isMovePartMode,
                    onCheckedChange = { onToggleMovePartMode() },
                    icon = Icons.Default.ControlCamera,
                    contentDescription = stringResource(R.string.tool_move),
                    tooltipText = stringResource(R.string.tooltip_move),
                    testTagName = "toggle_move_part_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isEdgeEditMode,
                    onCheckedChange = { onToggleEdgeEditMode() },
                    icon = Icons.Default.OpenInFull,
                    contentDescription = stringResource(R.string.tool_scale),
                    tooltipText = stringResource(R.string.tooltip_scale),
                    testTagName = "toggle_edge_edit_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isRotatePartMode,
                    onCheckedChange = { onToggleRotatePartMode() },
                    icon = Icons.Default.RotateRight,
                    contentDescription = stringResource(R.string.tool_rotate),
                    tooltipText = stringResource(R.string.tooltip_rotate),
                    testTagName = "tray_rotate_part_btn"
                )

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 2.dp))

                ViewerTooltipIconToggleButton(
                    checked = uiState.isWireframeMode,
                    onCheckedChange = { onToggleWireframeMode() },
                    icon = Icons.Default.ViewInAr,
                    contentDescription = stringResource(R.string.toggle_wireframe),
                    testTagName = "toggle_wireframe_btn"
                )
                if (hasDoors || hasDrawers) {
                    val doorDesc = stringResource(
                        if (hasDoors && uiState.doorsOpen) R.string.toggle_doors_close
                        else if (hasDoors) R.string.toggle_doors_open
                        else if (uiState.doorsOpen) R.string.toggle_drawers_close
                        else R.string.toggle_drawers_open
                    )
                    ViewerTooltipIconToggleButton(
                        checked = uiState.doorsOpen,
                        onCheckedChange = { onToggleDoorsOpen() },
                        icon = Icons.Default.MeetingRoom,
                        contentDescription = doorDesc,
                        testTagName = "tray_doors_toggle_btn"
                    )
                }
                ViewerTooltipIconToggleButton(
                    checked = uiState.viewerShowGrid,
                    onCheckedChange = { onToggleGrid() },
                    icon = Icons.Default.GridOn,
                    contentDescription = stringResource(R.string.viewer_grid_short),
                    testTagName = "tray_grid_toggle_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.showDimensions,
                    onCheckedChange = { onToggleDimensions() },
                    icon = Icons.Default.Straighten,
                    contentDescription = stringResource(R.string.toggle_dimensions),
                    testTagName = "tray_dimensions_toggle_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = isCameraViewsExpanded,
                    onCheckedChange = { isCameraViewsExpanded = it },
                    icon = Icons.Default.Videocam,
                    contentDescription = stringResource(R.string.tooltip_camera_views),
                    tooltipText = stringResource(R.string.tooltip_camera_views),
                    testTagName = "tray_camera_views_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = isMaterialDrawerOpen,
                    onCheckedChange = { onToggleMaterialDrawer() },
                    icon = Icons.Default.Texture,
                    contentDescription = stringResource(R.string.material_library_title),
                    tooltipText = stringResource(R.string.tooltip_material_library),
                    testTagName = "viewer_material_library_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = isHardwareDrawerOpen,
                    onCheckedChange = { onToggleHardwareDrawer() },
                    icon = Icons.Default.Build,
                    contentDescription = stringResource(R.string.hardware_catalog_title),
                    tooltipText = stringResource(R.string.tooltip_hardware_catalog),
                    testTagName = "viewer_hardware_library_btn"
                )
                if (hasSelection) {
                    ViewerTooltipIconButton(
                        onClick = onZoomSelectedPart,
                        icon = Icons.Default.CenterFocusStrong,
                        contentDescription = stringResource(R.string.zoom_selected_part),
                        testTagName = "zoom_part_btn"
                    )
                }
                ViewerTooltipIconButton(
                    onClick = onResetView,
                    icon = Icons.Default.RestartAlt,
                    contentDescription = stringResource(R.string.reset_3d_view),
                    testTagName = "reset_camera_btn"
                )
                ViewerTooltipIconButton(
                    onClick = onCaptureSnapshot,
                    icon = Icons.Default.CameraAlt,
                    contentDescription = stringResource(R.string.capture_snapshot),
                    testTagName = "tray_snapshot_btn"
                )
                if (isFullScreen) {
                    ViewerTooltipIconToggleButton(
                        checked = isExplodedSliderExpanded,
                        onCheckedChange = { isExplodedSliderExpanded = it },
                        icon = Icons.Default.Layers,
                        contentDescription = stringResource(R.string.exploded_view),
                        testTagName = "tray_exploded_btn"
                    )
                }
            }
        }

        // 2. EXCLUDED ACTIONS & STATUS ROW DIRECTLY BELOW EMBEDDED TOP TRAY
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("viewer_excluded_actions_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Active Tool Pill, Dimension Layout directly below it, and Multi-Select HUD
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActiveToolStatusPill(uiState = uiState)
                if (!isGroupMulti && (selectedPart != null || uiState.showDimensions)) {
                    val dimText = if (selectedPart != null) {
                        val lStr = UnitConverter.format(selectedPart.lengthMm, uiState.activeUnit)
                        val wStr = UnitConverter.format(selectedPart.widthMm, uiState.activeUnit)
                        val tStr = UnitConverter.format(selectedPart.thicknessMm, uiState.activeUnit)
                        "$lStr × $wStr × $tStr"
                    } else {
                        val wLabel = UnitConverter.format(design.spec.overallWidthMm, uiState.activeUnit)
                        val hLabel = UnitConverter.format(design.spec.overallHeightMm, uiState.activeUnit)
                        val dLabel = UnitConverter.format(design.spec.overallDepthMm, uiState.activeUnit)
                        "$wLabel × $hLabel × $dLabel"
                    }
                    Surface(
                        onClick = onToggleModifierSheet,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 3.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selectedPart != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("viewer_editable_dimension_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dimText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.tap_to_edit_dim),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                if (uiState.isMultiSelectMode || isGroupMulti) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("viewer_multiselect_hud")
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            if (hasSelection) {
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

                // Chool Inspection summary pill when single Chool part is selected
                if (!isGroupMulti && selectedPart != null) {
                    val breakdown = remember(design, selectedPart.id) {
                        FrameJoineryEngine.computePartBreakdown(
                            part = selectedPart,
                            joints = FrameJoineryEngine.extractFrameJoints(design)
                        )
                    }
                    if (breakdown.totalChoolLengthMm > 0.5) {
                        val unit = uiState.activeUnit
                        val choolStr = UnitConverter.format(breakdown.totalChoolLengthMm, unit)
                        val clearStr = "${UnitConverter.format(breakdown.clearLengthMm, unit)} × ${UnitConverter.format(breakdown.clearWidthMm, unit)}"
                        Surface(
                            onClick = onToggleModifierSheet,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("selected_part_inspection_card")
                        ) {
                            Text(
                                text = "${stringResource(R.string.inspect_chool_length)}: $choolStr • $clearStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(6.dp))

            // Right: Excluded Action Buttons (Duplicate, Delete, Modifier Sheet Toggle, Fullscreen, Settings, Undo/Redo)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier.testTag("viewer_excluded_actions_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dupLabel = stringResource(
                            when {
                                !hasSelection -> R.string.tooltip_duplicate_select_first
                                isGroupMulti -> R.string.group_duplicate
                                else -> R.string.action_duplicate
                            }
                        )
                        ViewerTooltipIconButton(
                            onClick = onDuplicateSelection,
                            icon = Icons.Default.ContentCopy,
                            contentDescription = dupLabel,
                            tooltipText = dupLabel,
                            enabled = hasSelection,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            testTagName = "viewer_duplicate_part_btn"
                        )
                        if (hasSelection) {
                            val hasUnlocked = design.parts.any { it.id in effectiveSelectedIds && !it.isLocked }
                            val deleteLabel = stringResource(if (isGroupMulti) R.string.group_delete else R.string.action_delete)
                            ViewerTooltipIconButton(
                                onClick = onDeleteSelection,
                                icon = Icons.Default.Delete,
                                contentDescription = deleteLabel,
                                tooltipText = deleteLabel,
                                enabled = hasUnlocked,
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                testTagName = "viewer_delete_part_btn"
                            )
                        }
                        ViewerTooltipIconToggleButton(
                            checked = isModifierSheetOpen,
                            onCheckedChange = { onToggleModifierSheet() },
                            icon = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.modifier_open_btn),
                            tooltipText = stringResource(R.string.tooltip_modifier_sheet),
                            testTagName = "viewer_toggle_modifier_btn"
                        )
                        if (showFullScreenToggle) {
                            ViewerTooltipIconToggleButton(
                                checked = isFullScreen,
                                onCheckedChange = { onToggleFullScreen() },
                                icon = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = stringResource(
                                    if (isFullScreen) R.string.exit_fullscreen else R.string.toggle_fullscreen
                                ),
                                tooltipText = stringResource(R.string.tooltip_fullscreen),
                                testTagName = "viewport_fullscreen_toggle"
                            )
                        }
                        ViewerTooltipIconButton(
                            onClick = onOpenViewerSettings,
                            icon = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.viewer_settings_btn),
                            tooltipText = stringResource(R.string.tooltip_settings),
                            testTagName = "viewer_settings_btn"
                        )
                    }
                }

                if (isFullScreen && showFullscreenUndoRedo) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerTooltipIconButton(
                                onClick = onUndo,
                                icon = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.action_undo),
                                enabled = uiState.canUndo,
                                size = 32.dp,
                                iconSize = 16.dp,
                                testTagName = "fullscreen_undo_btn"
                            )
                            ViewerTooltipIconButton(
                                onClick = onRedo,
                                icon = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.action_redo),
                                enabled = uiState.canRedo,
                                size = 32.dp,
                                iconSize = 16.dp,
                                testTagName = "fullscreen_redo_btn"
                            )
                        }
                    }
                }
            }
        }

        // 3. COLLAPSIBLE CAMERA VIEW PRESETS BAR (when Camera Views toggled open)
        AnimatedVisibility(
            visible = isCameraViewsExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("camera_view_${preset.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 4. COLLAPSIBLE EXPLODED SLIDER (Fullscreen)
        AnimatedVisibility(
            visible = isFullScreen && isExplodedSliderExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.exploded_view), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    Slider(value = uiState.explodedFactor, onValueChange = onExplodedChange, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun MovePrecisionPadBlock(
    hasSingleSelection: Boolean,
    onNudge: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onAutoAdjust: () -> Unit,
    onSnapFloor: () -> Unit
) {
    var stepMm by remember { mutableDoubleStateOf(10.0) }
    val stepOptions = listOf(1.0 to "1mm", 10.0 to "1cm", 25.4 to "1\"")

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("move_arrow_pad")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stepOptions.forEach { (valueMm, label) ->
                FilterChip(
                    selected = abs(stepMm - valueMm) < 0.2,
                    onClick = { stepMm = valueMm },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    modifier = Modifier.height(34.dp)
                )
            }
            VerticalDivider(modifier = Modifier.height(20.dp))
            FilledTonalButton(
                onClick = { onNudge(-stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_neg_x")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move -X", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("X", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onNudge(stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_pos_x")
            ) {
                Text("X", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move +X", modifier = Modifier.size(14.dp))
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_pos_y")
            ) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Move +Y", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, -stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_neg_y")
            ) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Move -Y", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, stepMm) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_pos_z")
            ) {
                Icon(Icons.Default.SouthWest, contentDescription = "Move +Z", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z+", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, -stepMm) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp).testTag("move_arrow_neg_z")
            ) {
                Icon(Icons.Default.NorthEast, contentDescription = "Move -Z", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z-", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            if (hasSingleSelection) {
                VerticalDivider(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = onAutoAdjust,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.auto_adjust_part), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onSnapFloor,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                ) {
                    Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.snap_to_floor), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
