package com.bilal.woodworks.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ViewerSettingsBottomSheet(
    uiState: EditorUiState,
    customSpec: ProductSpec.CustomSpec?,
    onDismiss: () -> Unit,
    onSelectUnit: (UnitSystem) -> Unit = {},
    onSetShowGrid: (Boolean) -> Unit,
    onSetGridSpacingMm: (Int) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onToggleDimensions: () -> Unit,
    onSetShowAllPartsDimensions: (Boolean) -> Unit,
    onSetViewportTheme: (ViewportTheme) -> Unit,
    onSetLightingBrightness: (Float) -> Unit,
    onSetCameraSensitivity: (Float) -> Unit,
    onSetSmartGuidesEnabled: (Boolean) -> Unit = {},
    onSetGizmoSize: (GizmoSize) -> Unit = {},
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit = {},
    onSetGizmoFlipSensitivity: (Float) -> Unit = {},
    onSetGizmoRotationSensitivity: (Float) -> Unit = {},
    onSetGizmoScalingSensitivity: (Float) -> Unit = {},
    onToggleSnapEnabled: (Boolean) -> Unit,
    onSetSnapGridMm: (Double) -> Unit,
    onResetView: () -> Unit,
    onSetJoineryConnectMode: (JoineryConnectMode) -> Unit = {},
    onSetDefaultJoineryTemplate: (JoineryPresetTemplate) -> Unit = {},
    onAutoConnectTouchingChools: (() -> Unit)? = null,
    onSetSimpleCarpenterMode: ((Boolean) -> Unit)? = null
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

            // Measurement Pill Units (ft, in, mm, cm)
            Text(
                text = stringResource(R.string.viewer_measurement_units_label),
                style = MaterialTheme.typography.labelLarge
            )
            UnitSelectorRow(
                selectedUnit = uiState.activeUnit,
                onSelectUnit = onSelectUnit,
                compactPills = true,
                modifier = Modifier.testTag("viewer_settings_unit_selector")
            )

            if (onSetSimpleCarpenterMode != null) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.studio_workspace_mode_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_studio_mode_toggle"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.isSimpleCarpenterMode,
                        onClick = { onSetSimpleCarpenterMode(true) },
                        leadingIcon = if (uiState.isSimpleCarpenterMode) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(stringResource(R.string.mode_simple_carpenter), maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_mode_simple")
                    )
                    FilterChip(
                        selected = !uiState.isSimpleCarpenterMode,
                        onClick = { onSetSimpleCarpenterMode(false) },
                        leadingIcon = if (!uiState.isSimpleCarpenterMode) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(stringResource(R.string.mode_pro_3d), maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_mode_pro")
                    )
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

            // Smart Guides (Align & Equal Spacing) Toggle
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
                    Icon(Icons.Default.AlignHorizontalCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(stringResource(R.string.smart_guides_toggle), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = stringResource(R.string.smart_guides_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = uiState.viewerSmartGuidesEnabled,
                    onCheckedChange = onSetSmartGuidesEnabled,
                    modifier = Modifier.testTag("viewer_setting_smart_guides_switch")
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

            // Smart Connect Mode & Preset Joint Templates
            JoineryConnectModeSelector(
                selectedMode = uiState.joineryConnectMode,
                onSelectMode = onSetJoineryConnectMode,
                selectedTemplate = uiState.defaultJoineryTemplate,
                onSelectTemplate = onSetDefaultJoineryTemplate,
                onAutoConnectAllTouching = onAutoConnectTouchingChools
            )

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

            HorizontalDivider()

            // Gizmos Settings (Size, Tool, Flipping/Rotation/Scaling Sensitivity)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Transform, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.gizmos_settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Size: Small, Medium, Large
            Text(stringResource(R.string.gizmo_size_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(GizmoSize.SMALL, R.string.gizmo_size_small, "gizmo_size_small"),
                    Triple(GizmoSize.MEDIUM, R.string.gizmo_size_medium, "gizmo_size_medium"),
                    Triple(GizmoSize.LARGE, R.string.gizmo_size_large, "gizmo_size_large")
                ).forEach { (gSize, labelRes, tag) ->
                    val selected = uiState.viewerGizmoSize == gSize
                    FilterChip(
                        selected = selected,
                        onClick = { onSetGizmoSize(gSize) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(tag)
                    )
                }
            }

            // Tools: All-in-One, Move Only, Rotate Only, Scale Only
            Text(stringResource(R.string.gizmo_tool_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(GizmoToolMode.ALL_IN_ONE, Icons.Default.Transform, R.string.gizmo_tool_all_in_one),
                    Triple(GizmoToolMode.MOVE_ONLY, Icons.Default.ControlCamera, R.string.gizmo_tool_move_only),
                    Triple(GizmoToolMode.ROTATE_ONLY, Icons.Default.RotateRight, R.string.gizmo_tool_rotate_only),
                    Triple(GizmoToolMode.SCALE_ONLY, Icons.Default.AspectRatio, R.string.gizmo_tool_scale_only)
                ).forEach { (toolMode, icon, labelRes) ->
                    val selected = uiState.viewerGizmoToolMode == toolMode
                    val tag = when (toolMode) {
                        GizmoToolMode.ALL_IN_ONE -> "gizmo_tool_all_in_one"
                        GizmoToolMode.MOVE_ONLY -> "gizmo_tool_move_only"
                        GizmoToolMode.ROTATE_ONLY -> "gizmo_tool_rotate_only"
                        GizmoToolMode.SCALE_ONLY -> "gizmo_tool_scale_only"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectGizmoToolMode(toolMode) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(tag)
                    )
                }
            }

            // Flipping Sensitivity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.gizmo_flip_sensitivity), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", uiState.viewerGizmoFlipSensitivity)}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.viewerGizmoFlipSensitivity,
                onValueChange = onSetGizmoFlipSensitivity,
                valueRange = 0.2f..2.0f,
                modifier = Modifier.testTag("gizmo_flip_sensitivity_slider")
            )

            // Rotation Sensitivity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.gizmo_rotation_sensitivity), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", uiState.viewerGizmoRotationSensitivity)}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.viewerGizmoRotationSensitivity,
                onValueChange = onSetGizmoRotationSensitivity,
                valueRange = 0.3f..2.5f,
                modifier = Modifier.testTag("gizmo_rotation_sensitivity_slider")
            )

            // Scaling Sensitivity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.gizmo_scaling_sensitivity), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", uiState.viewerGizmoScalingSensitivity)}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.viewerGizmoScalingSensitivity,
                onValueChange = onSetGizmoScalingSensitivity,
                valueRange = 0.3f..2.5f,
                modifier = Modifier.testTag("gizmo_scaling_sensitivity_slider")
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
                                selected = abs(customSpec.snapGridMm - gMm) < 1.0,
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
