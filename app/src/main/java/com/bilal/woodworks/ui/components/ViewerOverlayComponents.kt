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
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlin.math.roundToInt

/**
 * Collapsible in-viewer control tray + Move 3D precision arrow bar rendered inside the 3D Viewport.
 * Tapping the toggle arrow button cleanly shows or hides the tray so the user has full canvas access.
 */
@Composable
fun BoxScope.ViewerOverlayDock(
    uiState: EditorUiState,
    selectedPart: WoodPart?,
    isCustomDesign: Boolean,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    isFullScreen: Boolean,
    isTrayExpanded: Boolean,
    onToggleTray: () -> Unit,
    onSelectOrbitTool: () -> Unit,
    onToggleMovePartMode: () -> Unit,
    onToggleEdgeEditMode: () -> Unit,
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
    onFloorSnapMovePart: () -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Improved precision arrow pad shown while Move 3D tool is active
        AnimatedVisibility(
            visible = uiState.isMovePartMode && isCustomDesign && selectedPart != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            MovePrecisionArrowBar(
                selectedPart = selectedPart,
                onNudge = onNudgeMovePart,
                onAutoAdjust = onAutoAdjustMovePart,
                onSnapFloor = onFloorSnapMovePart
            )
        }

        // Compact Toggle Arrow Bar (always visible inside 3D viewer to expand/collapse the tool tray)
        val activeToolLabel = when {
            uiState.isMovePartMode -> stringResource(R.string.toggle_move_part)
            uiState.isEdgeEditMode -> stringResource(R.string.toggle_edge_edit)
            uiState.isWireframeMode -> stringResource(R.string.toggle_wireframe)
            else -> stringResource(R.string.viewer_tools_tray)
        }
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onToggleTray)
                .testTag("viewer_tray_toggle_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Handyman,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = activeToolLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                if (selectedPart != null) {
                    Text(
                        text = "• ${selectedPart.name.take(14)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isTrayExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(
                        if (isTrayExpanded) R.string.viewer_hide_tray else R.string.viewer_show_tray
                    ),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Collapsible Tray holding ALL 3D viewer controls inside the viewport
        AnimatedVisibility(
            visible = isTrayExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("viewer_tool_tray")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Row 1: Primary Tools & Camera Angle Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isOrbitActive = !uiState.isMovePartMode && !uiState.isEdgeEditMode
                        FilterChip(
                            selected = isOrbitActive,
                            onClick = onSelectOrbitTool,
                            leadingIcon = { Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.tool_orbit_select), maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tray_orbit_btn")
                        )
                        if (isCustomDesign) {
                            FilterChip(
                                selected = uiState.isMovePartMode,
                                onClick = onToggleMovePartMode,
                                leadingIcon = { Icon(Icons.Default.ControlCamera, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(stringResource(R.string.toggle_move_part), maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("toggle_move_part_btn")
                            )
                        }
                        FilterChip(
                            selected = uiState.isEdgeEditMode,
                            onClick = onToggleEdgeEditMode,
                            leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.toggle_edge_edit), maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_edge_edit_btn")
                        )
                        FilterChip(
                            selected = uiState.isWireframeMode,
                            onClick = onToggleWireframeMode,
                            leadingIcon = { Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.toggle_wireframe), maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_wireframe_btn")
                        )
                        VerticalDivider(modifier = Modifier.height(26.dp))
                        CameraPreset.entries.forEach { preset ->
                            val label = when (preset) {
                                CameraPreset.ISOMETRIC -> stringResource(R.string.view_3d)
                                CameraPreset.FRONT -> stringResource(R.string.view_front)
                                CameraPreset.SIDE -> stringResource(R.string.view_side)
                                CameraPreset.TOP -> stringResource(R.string.view_top)
                            }
                            FilterChip(
                                selected = uiState.cameraPreset == preset,
                                onClick = { onSelectCameraPreset(preset) },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    // Row 2: View Helpers, Grid, Settings, Snapshot & Fullscreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasDoors || hasDrawers) {
                            FilterChip(
                                selected = uiState.doorsOpen,
                                onClick = onToggleDoorsOpen,
                                leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(
                                        when {
                                            hasDoors && uiState.doorsOpen -> stringResource(R.string.toggle_doors_close)
                                            hasDoors -> stringResource(R.string.toggle_doors_open)
                                            uiState.doorsOpen -> stringResource(R.string.toggle_drawers_close)
                                            else -> stringResource(R.string.toggle_drawers_open)
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                        if (selectedPart != null) {
                            FilledTonalButton(
                                onClick = onZoomSelectedPart,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("zoom_part_btn")
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.zoom_selected_part), maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = onResetView,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("reset_camera_btn")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.reset_3d_view), maxLines = 1, softWrap = false)
                        }
                        FilterChip(
                            selected = uiState.viewerShowGrid,
                            onClick = onToggleGrid,
                            leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.viewer_grid_short), maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tray_grid_toggle_btn")
                        )
                        FilterChip(
                            selected = uiState.showDimensions,
                            onClick = onToggleDimensions,
                            label = { Text(stringResource(R.string.toggle_dimensions), maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                        FilledTonalButton(
                            onClick = onCaptureSnapshot,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.capture_snapshot), maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            onClick = onOpenViewerSettings,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("viewer_settings_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.viewer_settings_btn), maxLines = 1, softWrap = false)
                        }
                        FilterChip(
                            selected = isFullScreen,
                            onClick = onToggleFullScreen,
                            leadingIcon = {
                                Icon(
                                    if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(if (isFullScreen) R.string.exit_fullscreen else R.string.toggle_fullscreen),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("viewport_fullscreen_toggle")
                        )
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
                                style = MaterialTheme.typography.labelMedium,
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
    selectedPart: WoodPart?,
    onNudge: (dxMm: Double, dyMm: Double, dzMm: Double) -> Unit,
    onAutoAdjust: () -> Unit,
    onSnapFloor: () -> Unit
) {
    if (selectedPart == null) return
    var stepMm by remember { mutableDoubleStateOf(10.0) }
    val stepOptions = listOf(1.0 to "1mm", 10.0 to "10mm", 25.4 to "1\"")

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stepOptions.forEach { (valueMm, label) ->
                FilterChip(
                    selected = kotlin.math.abs(stepMm - valueMm) < 0.2,
                    onClick = { stepMm = valueMm },
                    label = { Text(label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
            VerticalDivider(modifier = Modifier.height(24.dp))

            // Red X Arrows (-X / +X)
            FilledTonalButton(
                onClick = { onNudge(-stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_neg_x")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move -X", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("X", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(stepMm, 0.0, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEF4444).copy(alpha = 0.16f),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_pos_x")
            ) {
                Text("X", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move +X", modifier = Modifier.size(16.dp))
            }

            // Green Y Arrows (+Y / -Y)
            FilledTonalButton(
                onClick = { onNudge(0.0, stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_pos_y")
            ) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Move +Y", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, -stepMm, 0.0) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                    contentColor = Color(0xFF15803D)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_neg_y")
            ) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Move -Y", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Y", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            // Blue Z Arrows (+Z Front / -Z Back)
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, stepMm) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_pos_z")
            ) {
                Icon(Icons.Default.SouthWest, contentDescription = "Move +Z Forward", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z+", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onNudge(0.0, 0.0, -stepMm) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2563EB).copy(alpha = 0.16f),
                    contentColor = Color(0xFF1D4ED8)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("move_arrow_neg_z")
            ) {
                Icon(Icons.Default.NorthEast, contentDescription = "Move -Z Back", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Z-", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            VerticalDivider(modifier = Modifier.height(24.dp))
            OutlinedButton(
                onClick = onAutoAdjust,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.auto_adjust_part), maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onSnapFloor,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.snap_to_floor), maxLines = 1, softWrap = false)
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

            // Dimensions HUD Toggle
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
