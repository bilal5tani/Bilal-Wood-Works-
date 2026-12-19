package com.bilal.woodworks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import java.util.Locale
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.viewer_settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.viewer_settings_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onResetView,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.reset_3d_view),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 1. Workspace & Units
            SettingsSectionCard(
                icon = Icons.Default.ViewInAr,
                title = stringResource(R.string.settings_section_workspace)
            ) {
                Text(
                    text = stringResource(R.string.viewer_measurement_units_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                UnitSelectorRow(
                    selectedUnit = uiState.activeUnit,
                    onSelectUnit = onSelectUnit,
                    compactPills = true,
                    modifier = Modifier.testTag("viewer_settings_unit_selector")
                )

                if (onSetSimpleCarpenterMode != null) {
                    Spacer(Modifier.height(12.dp))
                    SettingsSubDivider()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.studio_workspace_mode_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    SegmentedOptionRow(
                        modifier = Modifier.testTag("settings_studio_mode_toggle")
                    ) {
                        SegmentedOptionButton(
                            label = stringResource(R.string.mode_simple_carpenter),
                            selected = uiState.isSimpleCarpenterMode,
                            onClick = { onSetSimpleCarpenterMode(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_mode_simple")
                        )
                        SegmentedOptionButton(
                            label = stringResource(R.string.mode_pro_3d),
                            selected = !uiState.isSimpleCarpenterMode,
                            onClick = { onSetSimpleCarpenterMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_mode_pro")
                        )
                    }
                }
            }

            // 2. Appearance & Lighting
            SettingsSectionCard(
                icon = Icons.Default.Palette,
                title = stringResource(R.string.settings_section_appearance)
            ) {
                Text(
                    text = stringResource(R.string.viewer_theme_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeSwatchCard(
                        label = stringResource(R.string.viewer_theme_warm),
                        selected = uiState.viewerTheme == ViewportTheme.WARM_STUDIO,
                        bgColor = Color(0xFFF0E8DB),
                        gridColor = Color(0xFFBEB09B),
                        wireColor = Color(0xFF3A2C22),
                        accentColor = Color(0xFFC2410C),
                        onClick = { onSetViewportTheme(ViewportTheme.WARM_STUDIO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_theme_warm_card")
                    )
                    ThemeSwatchCard(
                        label = stringResource(R.string.viewer_theme_light),
                        selected = uiState.viewerTheme == ViewportTheme.LIGHT_CAD,
                        bgColor = Color(0xFFF2F7FC),
                        gridColor = Color(0xFFCBD5E1),
                        wireColor = Color(0xFF1E293B),
                        accentColor = Color(0xFF0284C7),
                        onClick = { onSetViewportTheme(ViewportTheme.LIGHT_CAD) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_theme_light_card")
                    )
                    ThemeSwatchCard(
                        label = stringResource(R.string.viewer_theme_dark),
                        selected = uiState.viewerTheme == ViewportTheme.DARK_STUDIO,
                        bgColor = Color(0xFF242930),
                        gridColor = Color(0xFF475569),
                        wireColor = Color(0xFFE2E8F0),
                        accentColor = Color(0xFFFB923C),
                        onClick = { onSetViewportTheme(ViewportTheme.DARK_STUDIO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_theme_dark_card")
                    )
                }

                Spacer(Modifier.height(14.dp))
                SettingsSubDivider()
                Spacer(Modifier.height(10.dp))

                LabeledValueSlider(
                    label = stringResource(R.string.viewer_lighting_label),
                    valueText = "${(uiState.viewerLightingBrightness * 100f).roundToInt()}%",
                    value = uiState.viewerLightingBrightness,
                    valueRange = 0.6f..1.5f,
                    onValueChange = onSetLightingBrightness
                )

                Spacer(Modifier.height(8.dp))

                LabeledValueSlider(
                    label = stringResource(R.string.viewer_sensitivity_label),
                    valueText = "${String.format(Locale.US, "%.1f", uiState.viewerCameraSensitivity)}x",
                    value = uiState.viewerCameraSensitivity,
                    valueRange = 0.5f..1.8f,
                    onValueChange = onSetCameraSensitivity
                )
            }

            // 3. Guides & Dimensions
            SettingsSectionCard(
                icon = Icons.Default.GridOn,
                title = stringResource(R.string.settings_section_guides)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Default.GridOn,
                    title = stringResource(R.string.viewer_grid_toggle),
                    checked = uiState.viewerShowGrid,
                    onCheckedChange = onSetShowGrid,
                    switchTestTag = "viewer_setting_grid_switch"
                )

                AnimatedVisibility(
                    visible = uiState.viewerShowGrid,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 32.dp, top = 4.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.viewer_grid_spacing_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                50 to "50 mm",
                                100 to "100 mm",
                                150 to "150 mm (6\")",
                                305 to "305 mm (1 ft)"
                            ).forEach { (mm, label) ->
                                FilterChip(
                                    selected = uiState.viewerGridSpacingMm == mm,
                                    onClick = { onSetGridSpacingMm(mm) },
                                    label = { Text(label, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }

                SettingsSubDivider()

                SettingsSwitchRow(
                    icon = Icons.Default.ControlCamera,
                    title = stringResource(R.string.viewer_axes_toggle),
                    checked = uiState.viewerShowAxes,
                    onCheckedChange = onSetShowAxes,
                    switchTestTag = "viewer_setting_axes_switch"
                )

                SettingsSubDivider()

                SettingsSwitchRow(
                    icon = Icons.Default.AlignHorizontalCenter,
                    title = stringResource(R.string.smart_guides_toggle),
                    subtitle = stringResource(R.string.smart_guides_desc),
                    checked = uiState.viewerSmartGuidesEnabled,
                    onCheckedChange = onSetSmartGuidesEnabled,
                    switchTestTag = "viewer_setting_smart_guides_switch"
                )

                SettingsSubDivider()

                SettingsSwitchRow(
                    icon = Icons.Default.Straighten,
                    title = stringResource(R.string.viewer_dimensions_toggle),
                    checked = uiState.showDimensions,
                    onCheckedChange = { onToggleDimensions() },
                    switchTestTag = "viewer_setting_dims_switch"
                )

                AnimatedVisibility(
                    visible = uiState.showDimensions,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 32.dp, top = 4.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.viewer_marking_scope_toggle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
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
                        SegmentedOptionRow {
                            SegmentedOptionButton(
                                label = stringResource(R.string.marking_scope_all),
                                selected = uiState.showAllPartsDimensions,
                                enabled = uiState.showDimensions,
                                onClick = { onSetShowAllPartsDimensions(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("marking_scope_all_chip")
                            )
                            SegmentedOptionButton(
                                label = stringResource(R.string.marking_scope_selected),
                                selected = !uiState.showAllPartsDimensions,
                                enabled = uiState.showDimensions,
                                onClick = { onSetShowAllPartsDimensions(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("marking_scope_selected_chip")
                            )
                        }
                    }
                }

                if (customSpec != null) {
                    SettingsSubDivider()
                    SettingsSwitchRow(
                        icon = Icons.Default.FilterCenterFocus,
                        title = stringResource(R.string.viewer_snap_label),
                        checked = customSpec.snapEnabled,
                        onCheckedChange = onToggleSnapEnabled
                    )
                    AnimatedVisibility(
                        visible = customSpec.snapEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 32.dp, top = 4.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.viewer_snap_spacing_short),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    6.35 to "2 sut (6mm)",
                                    12.7 to "1/2\" (13mm)",
                                    25.4 to "1\" (25mm)"
                                ).forEach { (gMm, label) ->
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
                }
            }

            // 4. Gizmos & Transform
            SettingsSectionCard(
                icon = Icons.Default.Transform,
                title = stringResource(R.string.settings_section_gizmos)
            ) {
                Text(
                    text = stringResource(R.string.gizmo_size_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                SegmentedOptionRow {
                    listOf(
                        Triple(GizmoSize.SMALL, R.string.gizmo_size_small, "gizmo_size_small"),
                        Triple(GizmoSize.MEDIUM, R.string.gizmo_size_medium, "gizmo_size_medium"),
                        Triple(GizmoSize.LARGE, R.string.gizmo_size_large, "gizmo_size_large")
                    ).forEach { (gSize, labelRes, tag) ->
                        SegmentedOptionButton(
                            label = stringResource(labelRes),
                            selected = uiState.viewerGizmoSize == gSize,
                            onClick = { onSetGizmoSize(gSize) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.gizmo_tool_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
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
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag(tag)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                SettingsSubDivider()
                Spacer(Modifier.height(10.dp))

                LabeledValueSlider(
                    label = stringResource(R.string.gizmo_flip_sensitivity),
                    valueText = "${String.format(Locale.US, "%.1f", uiState.viewerGizmoFlipSensitivity)}x",
                    value = uiState.viewerGizmoFlipSensitivity,
                    valueRange = 0.2f..2.0f,
                    onValueChange = onSetGizmoFlipSensitivity,
                    sliderModifier = Modifier.testTag("gizmo_flip_sensitivity_slider")
                )

                Spacer(Modifier.height(6.dp))

                LabeledValueSlider(
                    label = stringResource(R.string.gizmo_rotation_sensitivity),
                    valueText = "${String.format(Locale.US, "%.1f", uiState.viewerGizmoRotationSensitivity)}x",
                    value = uiState.viewerGizmoRotationSensitivity,
                    valueRange = 0.3f..2.5f,
                    onValueChange = onSetGizmoRotationSensitivity,
                    sliderModifier = Modifier.testTag("gizmo_rotation_sensitivity_slider")
                )

                Spacer(Modifier.height(6.dp))

                LabeledValueSlider(
                    label = stringResource(R.string.gizmo_scaling_sensitivity),
                    valueText = "${String.format(Locale.US, "%.1f", uiState.viewerGizmoScalingSensitivity)}x",
                    value = uiState.viewerGizmoScalingSensitivity,
                    valueRange = 0.3f..2.5f,
                    onValueChange = onSetGizmoScalingSensitivity,
                    sliderModifier = Modifier.testTag("gizmo_scaling_sensitivity_slider")
                )
            }

            // 5. Joinery & Chool
            SettingsSectionCard(
                icon = Icons.Default.Build,
                title = stringResource(R.string.settings_section_joinery)
            ) {
                JoineryConnectModeSelector(
                    selectedMode = uiState.joineryConnectMode,
                    onSelectMode = onSetJoineryConnectMode,
                    selectedTemplate = uiState.defaultJoineryTemplate,
                    onSelectTemplate = onSetDefaultJoineryTemplate,
                    onAutoConnectAllTouching = onAutoConnectTouchingChools
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSubDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        modifier = Modifier.padding(vertical = 2.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun LabeledValueSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    sliderModifier: Modifier = Modifier
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = sliderModifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ThemeSwatchCard(
    label: String,
    selected: Boolean,
    bgColor: Color,
    gridColor: Color,
    wireColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Floor grid preview lines
                    drawLine(gridColor, Offset(0f, h * 0.65f), Offset(w, h * 0.65f), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, h * 0.85f), Offset(w, h * 0.85f), strokeWidth = 1f)
                    drawLine(gridColor, Offset(w * 0.25f, h * 0.5f), Offset(w * 0.1f, h), strokeWidth = 1f)
                    drawLine(gridColor, Offset(w * 0.75f, h * 0.5f), Offset(w * 0.9f, h), strokeWidth = 1f)
                    // Wireframe box preview
                    val bx = w * 0.24f
                    val by = h * 0.20f
                    val bw = w * 0.52f
                    val bh = h * 0.52f
                    drawRect(
                        color = wireColor.copy(alpha = 0.10f),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh)
                    )
                    drawRect(
                        color = wireColor,
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                        style = Stroke(width = 1.6f)
                    )
                    // Mini joinery dot accent
                    drawRect(
                        color = accentColor,
                        topLeft = Offset(bx + bw * 0.72f, by + bh * 0.28f),
                        size = Size(bw * 0.28f, bh * 0.44f),
                        style = Stroke(width = 1.8f)
                    )
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SegmentedOptionRow(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun SegmentedOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
