package com.bilal.woodworks.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsScreen
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsUiState
import com.bilal.woodworks.ui.theme.ApplyGlassDialogWindowBlur
import com.bilal.woodworks.ui.theme.GlassTintPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Compatibility wrapper presenting the redesigned flat full-screen [ViewerSettingsScreen]
 * without modifying any existing callers, ViewModel methods, or persistence logic.
 */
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
    onSetLightingPreset: (com.bilal.woodworks.data.local.prefs.LightingPreset) -> Unit = {},
    onSetShadowsEnabled: (Boolean) -> Unit = {},
    onSetLightAzimuthDeg: (Float) -> Unit = {},
    onSetLightElevationDeg: (Float) -> Unit = {},
    onSetShadowIntensity: (Float) -> Unit = {},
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
    onSetDefaultJointType: (JointType?) -> Unit = {},
    onSetJointContactToleranceMm: (Float) -> Unit = {},
    onSetShowJointsInViewer: (Boolean) -> Unit = {},
    onSetGlassmorphismEnabled: (Boolean) -> Unit = {},
    onSetGlassOpacity: (Float) -> Unit = {},
    onSetGlassBlurRadiusDp: (Float) -> Unit = {},
    onSetGlassTintPreset: (GlassTintPreset) -> Unit = {},
    onSetGlassBorderEnabled: (Boolean) -> Unit = {},
    onSetGlassShadowEnabled: (Boolean) -> Unit = {},
    onAutoConnectTouchingChools: (() -> Unit)? = null,
    onSetSimpleCarpenterMode: ((Boolean) -> Unit)? = null
) {
    val mappedState = ViewerSettingsUiState(
        unit = uiState.activeUnit,
        theme = uiState.viewerTheme,
        brightness = uiState.viewerLightingBrightness,
        lightingPreset = uiState.viewerLightingPreset,
        shadowsEnabled = uiState.viewerShadowsEnabled,
        lightAzimuthDeg = uiState.viewerLightAzimuthDeg,
        lightElevationDeg = uiState.viewerLightElevationDeg,
        shadowIntensity = uiState.viewerShadowIntensity,
        orbitSpeed = uiState.viewerCameraSensitivity,
        showGrid = uiState.viewerShowGrid,
        gridSpacingMm = uiState.viewerGridSpacingMm,
        showAxes = uiState.viewerShowAxes,
        smartGuidesEnabled = uiState.viewerSmartGuidesEnabled,
        showDimensions = uiState.showDimensions,
        showAllPartsDimensions = uiState.showAllPartsDimensions,
        snapEnabled = customSpec?.snapEnabled,
        snapGridMm = customSpec?.snapGridMm ?: 12.7,
        gizmoSize = uiState.viewerGizmoSize,
        gizmoToolMode = uiState.viewerGizmoToolMode,
        gizmoFlipSensitivity = uiState.viewerGizmoFlipSensitivity,
        gizmoRotationSensitivity = uiState.viewerGizmoRotationSensitivity,
        gizmoScalingSensitivity = uiState.viewerGizmoScalingSensitivity,
        joineryConnectMode = uiState.joineryConnectMode,
        defaultJointType = uiState.defaultJointType,
        jointContactToleranceMm = uiState.jointContactToleranceMm,
        showJointsInViewer = uiState.showJointsInViewer,
        glassmorphismEnabled = uiState.glassmorphismEnabled,
        glassOpacity = uiState.glassOpacity,
        glassBlurRadiusDp = uiState.glassBlurRadiusDp,
        glassTintPreset = uiState.glassTintPreset,
        glassBorderEnabled = uiState.glassBorderEnabled,
        glassShadowEnabled = uiState.glassShadowEnabled
    )
    val stateFlow = remember { MutableStateFlow(mappedState) }
    SideEffect {
        stateFlow.value = mappedState
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ApplyGlassDialogWindowBlur()
        ViewerSettingsScreen(
            uiStateFlow = stateFlow,
            onBack = onDismiss,
            onSelectUnit = onSelectUnit,
            onSetTheme = onSetViewportTheme,
            onSetBrightness = onSetLightingBrightness,
            onSetLightingPreset = onSetLightingPreset,
            onSetShadowsEnabled = onSetShadowsEnabled,
            onSetLightAzimuthDeg = onSetLightAzimuthDeg,
            onSetLightElevationDeg = onSetLightElevationDeg,
            onSetShadowIntensity = onSetShadowIntensity,
            onSetOrbitSpeed = onSetCameraSensitivity,
            onSetShowGrid = onSetShowGrid,
            onSetGridSpacingMm = onSetGridSpacingMm,
            onSetShowAxes = onSetShowAxes,
            onSetSmartGuidesEnabled = onSetSmartGuidesEnabled,
            onSetShowDimensions = { desired ->
                if (desired != uiState.showDimensions) {
                    onToggleDimensions()
                }
            },
            onSetShowAllPartsDimensions = onSetShowAllPartsDimensions,
            onSetSnapEnabled = if (customSpec != null) onToggleSnapEnabled else null,
            onSetSnapGridMm = if (customSpec != null) onSetSnapGridMm else null,
            onSetGizmoSize = onSetGizmoSize,
            onSelectGizmoToolMode = onSelectGizmoToolMode,
            onSetGizmoFlipSensitivity = onSetGizmoFlipSensitivity,
            onSetGizmoRotationSensitivity = onSetGizmoRotationSensitivity,
            onSetGizmoScalingSensitivity = onSetGizmoScalingSensitivity,
            onSetJoineryConnectMode = onSetJoineryConnectMode,
            onSetDefaultJointType = onSetDefaultJointType,
            onSetJointContactToleranceMm = onSetJointContactToleranceMm,
            onSetShowJointsInViewer = onSetShowJointsInViewer,
            onSetGlassmorphismEnabled = onSetGlassmorphismEnabled,
            onSetGlassOpacity = onSetGlassOpacity,
            onSetGlassBlurRadiusDp = onSetGlassBlurRadiusDp,
            onSetGlassTintPreset = onSetGlassTintPreset,
            onSetGlassBorderEnabled = onSetGlassBorderEnabled,
            onSetGlassShadowEnabled = onSetGlassShadowEnabled,
            onApplyJoineryToTouching = onAutoConnectTouchingChools
        )
    }
}
