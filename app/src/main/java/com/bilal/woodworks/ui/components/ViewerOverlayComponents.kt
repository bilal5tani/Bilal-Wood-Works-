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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    ViewerTooltipWrapper(tooltipText = tooltipText) {
        Surface(
            onClick = { if (enabled) onCheckedChange(!checked) },
            enabled = enabled,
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
            modifier = Modifier
                .size(size)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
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

@Composable
internal fun ViewerTooltipIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String = contentDescription,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTagName: String? = null
) {
    ViewerTooltipWrapper(tooltipText = tooltipText) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
            modifier = Modifier
                .size(size)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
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
 * In-viewer CAD HUD + Collapsible Tool Tray rendered inside the 3D Viewport:
 * - Top-Left: Transform Tools + Active Tool Pill + Editable Dimension chip
 * - Top-Right: Duplicate + Delete + Materials + Hardware + Fullscreen + Undo/Redo
 * - Bottom: Move Precision Arrow Pad + Toggle Arrow + Tooltip Icon Tool Tray + Camera Views
 * - Clean View Mode: hides all HUDs when tapping empty space on the grid so only the model shows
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
    onToggleHardwareDrawer: () -> Unit = {},
    isCleanViewMode: Boolean = false,
    onExitCleanView: () -> Unit = {}
) {
    val effectiveSelectedIds = remember(uiState.selectedPartIds, uiState.selectedPartId) {
        if (uiState.selectedPartIds.isNotEmpty()) uiState.selectedPartIds else setOfNotNull(uiState.selectedPartId)
    }
    val isGroupMulti = effectiveSelectedIds.size > 1

    if (isCleanViewMode) {
        ViewerTooltipWrapper(
            tooltipText = stringResource(R.string.clean_view_show_tools),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            FilledTonalButton(
                onClick = onExitCleanView,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .height(36.dp)
                    .testTag("viewer_restore_tools_btn")
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.clean_view_show_tools),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        return
    }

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
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ViewerTooltipIconToggleButton(
                    checked = isOrbitActive,
                    onCheckedChange = { onSelectOrbitTool() },
                    icon = Icons.Default.Cached,
                    contentDescription = stringResource(R.string.tool_orbit_cam),
                    tooltipText = stringResource(R.string.tooltip_orbit_cam),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "tray_orbit_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isPanMode,
                    onCheckedChange = { onTogglePanMode() },
                    icon = Icons.Default.PanTool,
                    contentDescription = stringResource(R.string.tool_pan),
                    tooltipText = stringResource(R.string.tooltip_pan),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "top_pan_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isMultiSelectMode,
                    onCheckedChange = { onToggleMultiSelectMode() },
                    icon = Icons.Default.SelectAll,
                    contentDescription = stringResource(R.string.tool_multi_select),
                    tooltipText = stringResource(R.string.tooltip_multi_select),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "viewer_multiselect_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isTransformGizmoMode,
                    onCheckedChange = { onToggleTransformGizmoMode() },
                    icon = Icons.Default.Transform,
                    contentDescription = stringResource(R.string.tool_universal_gizmo),
                    tooltipText = stringResource(R.string.tooltip_universal_gizmo),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "viewer_universal_gizmo_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isMovePartMode,
                    onCheckedChange = { onToggleMovePartMode() },
                    icon = Icons.Default.ControlCamera,
                    contentDescription = stringResource(R.string.tool_move),
                    tooltipText = stringResource(R.string.tooltip_move),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "toggle_move_part_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = uiState.isEdgeEditMode,
                    onCheckedChange = { onToggleEdgeEditMode() },
                    icon = Icons.Default.OpenInFull,
                    contentDescription = stringResource(R.string.tool_scale),
                    tooltipText = stringResource(R.string.tooltip_scale),
                    size = 34.dp,
                    iconSize = 17.dp,
                    testTagName = "toggle_edge_edit_btn"
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ActiveToolStatusPill(uiState = uiState)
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
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val hasSelection = effectiveSelectedIds.isNotEmpty()
                val duplicateLabel = stringResource(
                    when {
                        !hasSelection -> R.string.tooltip_duplicate_select_first
                        isGroupMulti -> R.string.group_duplicate
                        else -> R.string.action_duplicate
                    }
                )
                ViewerTooltipIconButton(
                    onClick = onDuplicateSelectedPartsGroup,
                    icon = Icons.Default.ContentCopy,
                    contentDescription = duplicateLabel,
                    tooltipText = duplicateLabel,
                    enabled = hasSelection,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 36.dp,
                    testTagName = "viewer_duplicate_part_btn"
                )
                if (hasSelection) {
                    val hasUnlocked = design.parts.any { it.id in effectiveSelectedIds && !it.isLocked }
                    val deleteLabel = stringResource(if (isGroupMulti) R.string.group_delete else R.string.action_delete)
                    ViewerTooltipIconButton(
                        onClick = onDeleteSelectedPart,
                        icon = Icons.Default.Delete,
                        contentDescription = deleteLabel,
                        tooltipText = deleteLabel,
                        enabled = hasUnlocked,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        size = 36.dp,
                        testTagName = "viewer_delete_part_btn"
                    )
                }
                ViewerTooltipIconToggleButton(
                    checked = isMaterialDrawerOpen,
                    onCheckedChange = { onToggleMaterialDrawer() },
                    icon = Icons.Default.Texture,
                    contentDescription = stringResource(R.string.material_library_title),
                    size = 36.dp,
                    testTagName = "viewer_material_library_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = isHardwareDrawerOpen,
                    onCheckedChange = { onToggleHardwareDrawer() },
                    icon = Icons.Default.Build,
                    contentDescription = stringResource(R.string.hardware_catalog_title),
                    size = 36.dp,
                    testTagName = "viewer_hardware_library_btn"
                )
                ViewerTooltipIconToggleButton(
                    checked = isFullScreen,
                    onCheckedChange = { onToggleFullScreen() },
                    icon = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = stringResource(
                        if (isFullScreen) R.string.exit_fullscreen else R.string.toggle_fullscreen
                    ),
                    size = 36.dp,
                    testTagName = "viewport_fullscreen_toggle"
                )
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
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViewerTooltipIconButton(
                        onClick = onUndo,
                        icon = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = stringResource(R.string.action_undo),
                        enabled = uiState.canUndo,
                        size = 36.dp,
                        testTagName = "fullscreen_undo_btn"
                    )
                    ViewerTooltipIconButton(
                        onClick = onRedo,
                        icon = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = stringResource(R.string.action_redo),
                        enabled = uiState.canRedo,
                        size = 36.dp,
                        testTagName = "fullscreen_redo_btn"
                    )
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
                    // Row 1: Compact Icon-ONLY Tool & Helper Buttons with M3 Tooltips + Clear Active Highlight
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViewerTooltipIconToggleButton(
                            checked = uiState.isPanMode,
                            onCheckedChange = { onTogglePanMode() },
                            icon = Icons.Default.PanTool,
                            contentDescription = stringResource(R.string.tool_pan),
                            tooltipText = stringResource(R.string.tooltip_pan),
                            size = 36.dp,
                            testTagName = "tray_pan_btn"
                        )
                        ViewerTooltipIconToggleButton(
                            checked = uiState.isRotatePartMode,
                            onCheckedChange = { onToggleRotatePartMode() },
                            icon = Icons.Default.RotateRight,
                            contentDescription = stringResource(R.string.tool_rotate),
                            tooltipText = stringResource(R.string.tooltip_rotate),
                            size = 36.dp,
                            testTagName = "tray_rotate_part_btn"
                        )
                        ViewerTooltipIconToggleButton(
                            checked = uiState.isWireframeMode,
                            onCheckedChange = { onToggleWireframeMode() },
                            icon = Icons.Default.ViewInAr,
                            contentDescription = stringResource(R.string.toggle_wireframe),
                            size = 36.dp,
                            testTagName = "toggle_wireframe_btn"
                        )
                        val dupTooltip = stringResource(
                            when {
                                effectiveSelectedIds.isEmpty() -> R.string.tooltip_duplicate_select_first
                                isGroupMulti -> R.string.group_duplicate
                                else -> R.string.action_duplicate
                            }
                        )
                        ViewerTooltipIconButton(
                            onClick = onDuplicateSelectedPartsGroup,
                            icon = Icons.Default.ContentCopy,
                            contentDescription = dupTooltip,
                            tooltipText = dupTooltip,
                            enabled = effectiveSelectedIds.isNotEmpty(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 36.dp,
                            testTagName = "tray_duplicate_part_btn"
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
                                size = 36.dp
                            )
                        }
                        if (effectiveSelectedIds.isNotEmpty()) {
                            ViewerTooltipIconButton(
                                onClick = onZoomSelectedPart,
                                icon = Icons.Default.CenterFocusStrong,
                                contentDescription = stringResource(R.string.zoom_selected_part),
                                size = 36.dp,
                                testTagName = "zoom_part_btn"
                            )
                        }
                        ViewerTooltipIconButton(
                            onClick = onResetView,
                            icon = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.reset_3d_view),
                            size = 36.dp,
                            testTagName = "reset_camera_btn"
                        )
                        ViewerTooltipIconToggleButton(
                            checked = uiState.viewerShowGrid,
                            onCheckedChange = { onToggleGrid() },
                            icon = Icons.Default.GridOn,
                            contentDescription = stringResource(R.string.viewer_grid_short),
                            size = 36.dp,
                            testTagName = "tray_grid_toggle_btn"
                        )
                        ViewerTooltipIconToggleButton(
                            checked = uiState.showDimensions,
                            onCheckedChange = { onToggleDimensions() },
                            icon = Icons.Default.Straighten,
                            contentDescription = stringResource(R.string.toggle_dimensions),
                            size = 36.dp,
                            testTagName = "tray_dimensions_toggle_btn"
                        )
                        ViewerTooltipIconButton(
                            onClick = onEditDimensionsClick,
                            icon = Icons.Default.Palette,
                            contentDescription = stringResource(R.string.material_color_title),
                            size = 36.dp,
                            testTagName = "tray_edit_dim_color_btn"
                        )
                        ViewerTooltipIconButton(
                            onClick = onCaptureSnapshot,
                            icon = Icons.Default.CameraAlt,
                            contentDescription = stringResource(R.string.capture_snapshot),
                            size = 36.dp
                        )
                        ViewerTooltipIconButton(
                            onClick = onOpenViewerSettings,
                            icon = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.viewer_settings_btn),
                            size = 36.dp,
                            testTagName = "viewer_settings_btn"
                        )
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
