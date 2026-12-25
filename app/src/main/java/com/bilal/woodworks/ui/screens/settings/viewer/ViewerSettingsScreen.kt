package com.bilal.woodworks.ui.screens.settings.viewer

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.units.UnitSystem
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.GlassTintPreset
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.MAX_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MAX_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.MIN_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.GlassLivePreviewBackdrop
import com.bilal.woodworks.ui.theme.MIN_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.theme.glassSurface
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Single source of truth for Reset, Reset all, and Reset-text visibility.
 */
object ViewerSettingsDefaults {
    val unit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR
    val theme: ViewportTheme = ViewportTheme.DARK_STUDIO
    const val brightness: Float = 0.92f
    val lightingPreset: com.bilal.woodworks.data.local.prefs.LightingPreset = com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO
    const val shadowsEnabled: Boolean = true
    const val lightAzimuthDeg: Float = 38f
    const val lightElevationDeg: Float = 52f
    const val shadowIntensity: Float = 0.65f
    const val orbitSpeed: Float = 1.0f
    const val showGrid: Boolean = true
    const val gridSpacingMm: Int = 150
    const val showAxes: Boolean = true
    const val smartGuidesEnabled: Boolean = true
    const val showDimensions: Boolean = true
    const val showAllPartsDimensions: Boolean = false
    val gizmoSize: GizmoSize = GizmoSize.SMALL
    val gizmoToolMode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE
    const val gizmoFlipSensitivity: Float = 0.5f
    const val gizmoRotationSensitivity: Float = 0.7f
    const val gizmoScalingSensitivity: Float = 0.7f
    val joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART
    val defaultJointType: JointType? = null
    const val jointContactToleranceMm: Float = 4.0f
    const val showJointsInViewer: Boolean = false
    const val glassmorphismEnabled: Boolean = true
    const val glassOpacity: Float = DEFAULT_GLASS_OPACITY
    const val glassBlurRadiusDp: Float = DEFAULT_GLASS_BLUR_DP
    val glassTintPreset: GlassTintPreset = GlassTintPreset.WARM_CREAM
    const val glassBorderEnabled: Boolean = true
    const val glassShadowEnabled: Boolean = true

    // Existing slider ranges (unchanged from SettingsDataStore / ViewerSettingsBottomSheet)
    val brightnessRange: ClosedFloatingPointRange<Float> = 0.6f..1.5f
    val azimuthRange: ClosedFloatingPointRange<Float> = 0f..360f
    val elevationRange: ClosedFloatingPointRange<Float> = 15f..85f
    val shadowIntensityRange: ClosedFloatingPointRange<Float> = 0.15f..1.0f
    val orbitSpeedRange: ClosedFloatingPointRange<Float> = 0.5f..1.8f
    val flipSensitivityRange: ClosedFloatingPointRange<Float> = 0.2f..2.0f
    val rotationSensitivityRange: ClosedFloatingPointRange<Float> = 0.3f..2.5f
    val scalingSensitivityRange: ClosedFloatingPointRange<Float> = 0.3f..2.5f
    val jointToleranceRange: ClosedFloatingPointRange<Float> = 0.5f..15.0f
}

/**
 * Immutable UI state for the 3D Viewer Settings screen.
 */
data class ViewerSettingsUiState(
    val unit: UnitSystem = ViewerSettingsDefaults.unit,
    val theme: ViewportTheme = ViewerSettingsDefaults.theme,
    val brightness: Float = ViewerSettingsDefaults.brightness,
    val lightingPreset: com.bilal.woodworks.data.local.prefs.LightingPreset = ViewerSettingsDefaults.lightingPreset,
    val shadowsEnabled: Boolean = ViewerSettingsDefaults.shadowsEnabled,
    val lightAzimuthDeg: Float = ViewerSettingsDefaults.lightAzimuthDeg,
    val lightElevationDeg: Float = ViewerSettingsDefaults.lightElevationDeg,
    val shadowIntensity: Float = ViewerSettingsDefaults.shadowIntensity,
    val orbitSpeed: Float = ViewerSettingsDefaults.orbitSpeed,
    val showGrid: Boolean = ViewerSettingsDefaults.showGrid,
    val gridSpacingMm: Int = ViewerSettingsDefaults.gridSpacingMm,
    val showAxes: Boolean = ViewerSettingsDefaults.showAxes,
    val smartGuidesEnabled: Boolean = ViewerSettingsDefaults.smartGuidesEnabled,
    val showDimensions: Boolean = ViewerSettingsDefaults.showDimensions,
    val showAllPartsDimensions: Boolean = ViewerSettingsDefaults.showAllPartsDimensions,
    val snapEnabled: Boolean? = null,
    val snapGridMm: Double = 12.7,
    val gizmoSize: GizmoSize = ViewerSettingsDefaults.gizmoSize,
    val gizmoToolMode: GizmoToolMode = ViewerSettingsDefaults.gizmoToolMode,
    val gizmoFlipSensitivity: Float = ViewerSettingsDefaults.gizmoFlipSensitivity,
    val gizmoRotationSensitivity: Float = ViewerSettingsDefaults.gizmoRotationSensitivity,
    val gizmoScalingSensitivity: Float = ViewerSettingsDefaults.gizmoScalingSensitivity,
    val joineryConnectMode: JoineryConnectMode = ViewerSettingsDefaults.joineryConnectMode,
    val defaultJointType: JointType? = ViewerSettingsDefaults.defaultJointType,
    val jointContactToleranceMm: Float = ViewerSettingsDefaults.jointContactToleranceMm,
    val showJointsInViewer: Boolean = ViewerSettingsDefaults.showJointsInViewer,
    val glassmorphismEnabled: Boolean = ViewerSettingsDefaults.glassmorphismEnabled,
    val glassOpacity: Float = ViewerSettingsDefaults.glassOpacity,
    val glassBlurRadiusDp: Float = ViewerSettingsDefaults.glassBlurRadiusDp,
    val glassTintPreset: GlassTintPreset = ViewerSettingsDefaults.glassTintPreset,
    val glassBorderEnabled: Boolean = ViewerSettingsDefaults.glassBorderEnabled,
    val glassShadowEnabled: Boolean = ViewerSettingsDefaults.glassShadowEnabled
) {
    fun toExportJson(): String = JSONObject().apply {
        put("unit", unit.name)
        put("viewerTheme", theme.name)
        put("viewerLightingBrightness", brightness.toDouble())
        put("viewerLightingPreset", lightingPreset.name)
        put("viewerShadowsEnabled", shadowsEnabled)
        put("viewerLightAzimuthDeg", lightAzimuthDeg.toDouble())
        put("viewerLightElevationDeg", lightElevationDeg.toDouble())
        put("viewerShadowIntensity", shadowIntensity.toDouble())
        put("viewerCameraSensitivity", orbitSpeed.toDouble())
        put("viewerShowGrid", showGrid)
        put("viewerGridSpacingMm", gridSpacingMm)
        put("viewerShowAxes", showAxes)
        put("viewerSmartGuidesEnabled", smartGuidesEnabled)
        put("viewerShowDimensions", showDimensions)
        put("viewerShowAllDimensions", showAllPartsDimensions)
        put("viewerGizmoSize", gizmoSize.name)
        put("viewerGizmoToolMode", gizmoToolMode.name)
        put("viewerGizmoFlipSensitivity", gizmoFlipSensitivity.toDouble())
        put("viewerGizmoRotationSensitivity", gizmoRotationSensitivity.toDouble())
        put("viewerGizmoScalingSensitivity", gizmoScalingSensitivity.toDouble())
        put("joineryConnectMode", joineryConnectMode.name)
        put("defaultJointType", defaultJointType?.name ?: "AUTO_SMART")
        put("jointContactToleranceMm", jointContactToleranceMm.toDouble())
        put("showJointsInViewer", showJointsInViewer)
        put("glassmorphismEnabled", glassmorphismEnabled)
        put("glassOpacity", glassOpacity.toDouble())
        put("glassBlurRadiusDp", glassBlurRadiusDp.toDouble())
        put("glassTintPreset", glassTintPreset.name)
        put("glassBorderEnabled", glassBorderEnabled)
        put("glassShadowEnabled", glassShadowEnabled)
    }.toString(2)
}

private enum class ViewerSettingsPicker {
    LIGHTING_PRESET,
    GRID_STEP,
    SNAP_STEP,
    GIZMO_TOOL,
    CHOOL_MODE,
    JOINERY_TEMPLATE
}

private const val SLIDER_RESET_EPSILON = 0.015f

/**
 * Stateful entry point collecting a [StateFlow] of [ViewerSettingsUiState] via lifecycle-aware collection.
 */
@Composable
fun ViewerSettingsScreen(
    uiStateFlow: StateFlow<ViewerSettingsUiState>,
    onBack: () -> Unit,
    onSelectUnit: (UnitSystem) -> Unit,
    onSetTheme: (ViewportTheme) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetLightingPreset: (com.bilal.woodworks.data.local.prefs.LightingPreset) -> Unit = {},
    onSetShadowsEnabled: (Boolean) -> Unit = {},
    onSetLightAzimuthDeg: (Float) -> Unit = {},
    onSetLightElevationDeg: (Float) -> Unit = {},
    onSetShadowIntensity: (Float) -> Unit = {},
    onSetOrbitSpeed: (Float) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetGridSpacingMm: (Int) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onSetSmartGuidesEnabled: (Boolean) -> Unit,
    onSetShowDimensions: (Boolean) -> Unit,
    onSetShowAllPartsDimensions: (Boolean) -> Unit,
    onSetSnapEnabled: ((Boolean) -> Unit)? = null,
    onSetSnapGridMm: ((Double) -> Unit)? = null,
    onSetGizmoSize: (GizmoSize) -> Unit,
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit,
    onSetGizmoFlipSensitivity: (Float) -> Unit,
    onSetGizmoRotationSensitivity: (Float) -> Unit,
    onSetGizmoScalingSensitivity: (Float) -> Unit,
    onSetJoineryConnectMode: (JoineryConnectMode) -> Unit,
    onSetDefaultJointType: (JointType?) -> Unit,
    onSetJointContactToleranceMm: (Float) -> Unit = {},
    onSetShowJointsInViewer: (Boolean) -> Unit = {},
    onSetGlassmorphismEnabled: (Boolean) -> Unit = {},
    onSetGlassOpacity: (Float) -> Unit = {},
    onSetGlassBlurRadiusDp: (Float) -> Unit = {},
    onSetGlassTintPreset: (GlassTintPreset) -> Unit = {},
    onSetGlassBorderEnabled: (Boolean) -> Unit = {},
    onSetGlassShadowEnabled: (Boolean) -> Unit = {},
    onApplyJoineryToTouching: (() -> Unit)? = null
) {
    val uiState by uiStateFlow.collectAsStateWithLifecycle()
    ViewerSettingsScreenContent(
        uiState = uiState,
        onBack = onBack,
        onSelectUnit = onSelectUnit,
        onSetTheme = onSetTheme,
        onSetBrightness = onSetBrightness,
        onSetLightingPreset = onSetLightingPreset,
        onSetShadowsEnabled = onSetShadowsEnabled,
        onSetLightAzimuthDeg = onSetLightAzimuthDeg,
        onSetLightElevationDeg = onSetLightElevationDeg,
        onSetShadowIntensity = onSetShadowIntensity,
        onSetOrbitSpeed = onSetOrbitSpeed,
        onSetShowGrid = onSetShowGrid,
        onSetGridSpacingMm = onSetGridSpacingMm,
        onSetShowAxes = onSetShowAxes,
        onSetSmartGuidesEnabled = onSetSmartGuidesEnabled,
        onSetShowDimensions = onSetShowDimensions,
        onSetShowAllPartsDimensions = onSetShowAllPartsDimensions,
        onSetSnapEnabled = onSetSnapEnabled,
        onSetSnapGridMm = onSetSnapGridMm,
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
        onApplyJoineryToTouching = onApplyJoineryToTouching
    )
}

/**
 * Pure flat dark industrial 3D Viewer Settings screen built around a single LazyColumn.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViewerSettingsScreenContent(
    uiState: ViewerSettingsUiState,
    onBack: () -> Unit,
    onSelectUnit: (UnitSystem) -> Unit,
    onSetTheme: (ViewportTheme) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetLightingPreset: (com.bilal.woodworks.data.local.prefs.LightingPreset) -> Unit = {},
    onSetShadowsEnabled: (Boolean) -> Unit = {},
    onSetLightAzimuthDeg: (Float) -> Unit = {},
    onSetLightElevationDeg: (Float) -> Unit = {},
    onSetShadowIntensity: (Float) -> Unit = {},
    onSetOrbitSpeed: (Float) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetGridSpacingMm: (Int) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onSetSmartGuidesEnabled: (Boolean) -> Unit,
    onSetShowDimensions: (Boolean) -> Unit,
    onSetShowAllPartsDimensions: (Boolean) -> Unit,
    onSetSnapEnabled: ((Boolean) -> Unit)? = null,
    onSetSnapGridMm: ((Double) -> Unit)? = null,
    onSetGizmoSize: (GizmoSize) -> Unit,
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit,
    onSetGizmoFlipSensitivity: (Float) -> Unit,
    onSetGizmoRotationSensitivity: (Float) -> Unit,
    onSetGizmoScalingSensitivity: (Float) -> Unit,
    onSetJoineryConnectMode: (JoineryConnectMode) -> Unit,
    onSetDefaultJointType: (JointType?) -> Unit,
    onSetJointContactToleranceMm: (Float) -> Unit = {},
    onSetShowJointsInViewer: (Boolean) -> Unit = {},
    onSetGlassmorphismEnabled: (Boolean) -> Unit = {},
    onSetGlassOpacity: (Float) -> Unit = {},
    onSetGlassBlurRadiusDp: (Float) -> Unit = {},
    onSetGlassTintPreset: (GlassTintPreset) -> Unit = {},
    onSetGlassBorderEnabled: (Boolean) -> Unit = {},
    onSetGlassShadowEnabled: (Boolean) -> Unit = {},
    onApplyJoineryToTouching: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val resetDoneMsg = stringResource(R.string.vs_reset_done)
    val exportChooserTitle = stringResource(R.string.vs_export_chooser)

    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf<ViewerSettingsPicker?>(null) }

    // Default section expand states: all start closed on open
    var appearanceExpanded by remember { mutableStateOf(false) }
    var lightingExpanded by remember { mutableStateOf(false) }
    var guidesExpanded by remember { mutableStateOf(false) }
    var gizmosExpanded by remember { mutableStateOf(false) }
    var joineryExpanded by remember { mutableStateOf(false) }
    var glassExpanded by remember { mutableStateOf(false) }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val isSearching = q.isNotEmpty()

    // Keyword filters for live search across sections & rows
    val unitsMatches = !isSearching || matchesAny(q, "units", "ft", "feet", "in", "inch", "mm", "cm", "sutar")
    val appearanceMatches = !isSearching || matchesAny(
        q, "appearance", "theme", "warm studio", "clean cad", "dark studio",
        "brightness", "light", "orbit", "pan", "speed", "camera"
    )
    val lightingMatches = !isSearching || matchesAny(
        q, "lighting", "light", "shadow", "shadows", "sun", "angle", "azimuth",
        "height", "elevation", "studio", "daylight", "workshop", "soft", "dramatic", "strength"
    )
    val guidesMatches = !isSearching || matchesAny(
        q, "guides", "floor grid", "grid", "grid step", "origin axes", "axes",
        "smart guides", "snap", "edges", "centers", "cad dimensions",
        "dimensions", "autocad", "callouts", "all parts", "selected"
    )
    val gizmosMatches = !isSearching || matchesAny(
        q, "gizmo", "gizmos", "size", "tool", "all-in-one", "move", "rotate",
        "scale", "flip", "rotation", "scaling", "sensitivity"
    )
    val joineryMatches = !isSearching || matchesAny(
        q, "joinery", "joint", "joints", "show joints", "tap", "setup",
        "chool", "mode", "auto smart", "manual", "template",
        "mortise", "tenon", "half-lap", "dovetail", "dado", "apply", "touching"
    )
    val glassMatches = !isSearching || matchesAny(
        q, "glass", "glassmorphism", "frost", "frosted", "blur", "blurry",
        "opacity", "transparent", "tint", "cream", "amber", "slate", "border", "shadow", "preset"
    )
    val anyMatches = appearanceMatches || lightingMatches || guidesMatches || gizmosMatches || joineryMatches || glassMatches || (isSearching && unitsMatches)

    val effectiveAppearanceOpen = if (isSearching) appearanceMatches else appearanceExpanded
    val effectiveLightingOpen = if (isSearching) lightingMatches else lightingExpanded
    val effectiveGuidesOpen = if (isSearching) guidesMatches else guidesExpanded
    val effectiveGizmosOpen = if (isSearching) gizmosMatches else gizmosExpanded
    val effectiveJoineryOpen = if (isSearching) joineryMatches else joineryExpanded
    val effectiveGlassOpen = if (isSearching) glassMatches else glassExpanded

    val themeLabel = when (uiState.theme) {
        ViewportTheme.WARM_STUDIO -> stringResource(R.string.vs_theme_warm)
        ViewportTheme.LIGHT_CAD -> stringResource(R.string.vs_theme_cad)
        ViewportTheme.DARK_STUDIO -> stringResource(R.string.vs_theme_dark)
    }
    val brightnessPct = "${(uiState.brightness * 100f).roundToInt()}%"
    val orbitText = "${String.format(Locale.US, "%.1f", uiState.orbitSpeed)}x"
    val flipText = "${String.format(Locale.US, "%.1f", uiState.gizmoFlipSensitivity)}x"
    val rotText = "${String.format(Locale.US, "%.1f", uiState.gizmoRotationSensitivity)}x"
    val scaleText = "${String.format(Locale.US, "%.1f", uiState.gizmoScalingSensitivity)}x"

    val gridStepOptions = listOf(
        50 to stringResource(R.string.vs_grid_50),
        100 to stringResource(R.string.vs_grid_100),
        150 to stringResource(R.string.vs_grid_150),
        305 to stringResource(R.string.vs_grid_305)
    )
    val gridStepLabel = gridStepOptions.firstOrNull { it.first == uiState.gridSpacingMm }?.second
        ?: "${uiState.gridSpacingMm} mm"

    val snapStepOptions = listOf(
        6.35 to stringResource(R.string.vs_snap_6),
        12.7 to stringResource(R.string.vs_snap_13),
        25.4 to stringResource(R.string.vs_snap_25)
    )
    val snapStepLabel = snapStepOptions.firstOrNull { abs(it.first - uiState.snapGridMm) < 1.0 }?.second
        ?: "${uiState.snapGridMm.roundToInt()} mm"

    val gizmoSizeShort = when (uiState.gizmoSize) {
        GizmoSize.SMALL -> stringResource(R.string.vs_gizmo_s)
        GizmoSize.MEDIUM -> stringResource(R.string.vs_gizmo_m)
        GizmoSize.LARGE -> stringResource(R.string.vs_gizmo_l)
    }
    val gizmoToolOptions = listOf(
        GizmoToolMode.ALL_IN_ONE to stringResource(R.string.vs_tool_all_in_one),
        GizmoToolMode.MOVE_ONLY to stringResource(R.string.vs_tool_move),
        GizmoToolMode.ROTATE_ONLY to stringResource(R.string.vs_tool_rotate),
        GizmoToolMode.SCALE_ONLY to stringResource(R.string.vs_tool_scale)
    )
    val gizmoToolLabel = gizmoToolOptions.first { it.first == uiState.gizmoToolMode }.second

    val choolModeOptions = listOf(
        JoineryConnectMode.AUTO_SMART to stringResource(R.string.vs_mode_auto_smart),
        JoineryConnectMode.MANUAL to stringResource(R.string.vs_mode_manual_ask)
    )
    val choolModeLabel = choolModeOptions.first { it.first == uiState.joineryConnectMode }.second

    val autoJointLabel = stringResource(R.string.joint_picker_auto)
    val templateOptions = remember(autoJointLabel) {
        listOf<Pair<JointType?, String>>(null to autoJointLabel) +
            JointCatalog.allTypes.map { jt -> jt to jt.displayLabel }
    }
    val templateLabel = templateOptions.firstOrNull { it.first == uiState.defaultJointType }?.second ?: autoJointLabel

    val lightingPresetOptions = listOf(
        com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO to stringResource(R.string.vs_light_studio),
        com.bilal.woodworks.data.local.prefs.LightingPreset.DAYLIGHT to stringResource(R.string.vs_light_daylight),
        com.bilal.woodworks.data.local.prefs.LightingPreset.WORKSHOP to stringResource(R.string.vs_light_workshop),
        com.bilal.woodworks.data.local.prefs.LightingPreset.SOFT to stringResource(R.string.vs_light_soft),
        com.bilal.woodworks.data.local.prefs.LightingPreset.DRAMATIC to stringResource(R.string.vs_light_dramatic)
    )
    val lightingPresetLabel = lightingPresetOptions.first { it.first == uiState.lightingPreset }.second
    val azimuthText = "${uiState.lightAzimuthDeg.roundToInt()}°"
    val elevationText = "${uiState.lightElevationDeg.roundToInt()}°"
    val shadowStrengthText = "${(uiState.shadowIntensity * 100f).roundToInt()}%"

    fun resetAllToDefaults() {
        onSelectUnit(ViewerSettingsDefaults.unit)
        onSetTheme(ViewerSettingsDefaults.theme)
        onSetLightingPreset(ViewerSettingsDefaults.lightingPreset)
        onSetShadowsEnabled(ViewerSettingsDefaults.shadowsEnabled)
        onSetLightAzimuthDeg(ViewerSettingsDefaults.lightAzimuthDeg)
        onSetLightElevationDeg(ViewerSettingsDefaults.lightElevationDeg)
        onSetShadowIntensity(ViewerSettingsDefaults.shadowIntensity)
        onSetBrightness(ViewerSettingsDefaults.brightness)
        onSetOrbitSpeed(ViewerSettingsDefaults.orbitSpeed)
        onSetShowGrid(ViewerSettingsDefaults.showGrid)
        onSetGridSpacingMm(ViewerSettingsDefaults.gridSpacingMm)
        onSetShowAxes(ViewerSettingsDefaults.showAxes)
        onSetSmartGuidesEnabled(ViewerSettingsDefaults.smartGuidesEnabled)
        onSetShowDimensions(ViewerSettingsDefaults.showDimensions)
        onSetShowAllPartsDimensions(ViewerSettingsDefaults.showAllPartsDimensions)
        onSetGizmoSize(ViewerSettingsDefaults.gizmoSize)
        onSelectGizmoToolMode(ViewerSettingsDefaults.gizmoToolMode)
        onSetGizmoFlipSensitivity(ViewerSettingsDefaults.gizmoFlipSensitivity)
        onSetGizmoRotationSensitivity(ViewerSettingsDefaults.gizmoRotationSensitivity)
        onSetGizmoScalingSensitivity(ViewerSettingsDefaults.gizmoScalingSensitivity)
        onSetJoineryConnectMode(ViewerSettingsDefaults.joineryConnectMode)
        onSetDefaultJointType(ViewerSettingsDefaults.defaultJointType)
        onSetJointContactToleranceMm(ViewerSettingsDefaults.jointContactToleranceMm)
        onSetShowJointsInViewer(ViewerSettingsDefaults.showJointsInViewer)
        onSetGlassmorphismEnabled(ViewerSettingsDefaults.glassmorphismEnabled)
        onSetGlassOpacity(ViewerSettingsDefaults.glassOpacity)
        onSetGlassBlurRadiusDp(ViewerSettingsDefaults.glassBlurRadiusDp)
        onSetGlassTintPreset(ViewerSettingsDefaults.glassTintPreset)
        onSetGlassBorderEnabled(ViewerSettingsDefaults.glassBorderEnabled)
        onSetGlassShadowEnabled(ViewerSettingsDefaults.glassShadowEnabled)
        scope.launch { snackbarHostState.showSnackbar(resetDoneMsg) }
    }

    fun exportSettings() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, exportChooserTitle)
            putExtra(Intent.EXTRA_TEXT, uiState.toExportJson())
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, exportChooserTitle))
        }
    }

    val glass = LocalGlassStyle.current
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.glassAmbientBackground(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        variant = GlassVariant.BAR,
                        borderWidth = ViewerSettingsDimens.none
                    )
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ViewerSettingsDimens.topBarHeight)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(16.dp),
                                variant = GlassVariant.OVERLAY,
                                borderWidth = 1.dp
                            )
                            .testTag("viewer_settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.vs_back_cd),
                            tint = ViewerSettingsColors.textPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.vs_title),
                        color = ViewerSettingsColors.textPrimary,
                        fontSize = ViewerSettingsDimens.topBarTitleSize,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = ViewerSettingsDimens.halfGrid)
                    )
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .glassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    variant = GlassVariant.OVERLAY,
                                    borderWidth = 1.dp
                                )
                                .testTag("viewer_settings_overflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.vs_more_cd),
                                tint = ViewerSettingsColors.textPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = glass.dropdownColor
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.vs_reset_all),
                                        color = ViewerSettingsColors.textPrimary,
                                        fontSize = ViewerSettingsDimens.titleSize
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    resetAllToDefaults()
                                },
                                modifier = Modifier.testTag("viewer_settings_reset_all_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.vs_export_settings),
                                        color = ViewerSettingsColors.textPrimary,
                                        fontSize = ViewerSettingsDimens.titleSize
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    exportSettings()
                                },
                                modifier = Modifier.testTag("viewer_settings_export_item")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(ViewerSettingsColors.screenBg)
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = ViewerSettingsDimens.listBottomPadding)
        ) {
            // 2. Search bar
            item(key = "search") {
                Spacer(Modifier.height(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
                SettingsSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.vs_search_placeholder)
                )
                Spacer(Modifier.height(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
            }

            if (isSearching && !anyMatches) {
                item(key = "empty_search") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ViewerSettingsDimens.topBarHeight)
                    ) {
                        Text(
                            text = stringResource(R.string.vs_no_settings_found),
                            color = ViewerSettingsColors.textSecondary,
                            fontSize = ViewerSettingsDimens.titleSize
                        )
                    }
                }
            } else {
                // 3. Live preview strip (hidden only when search yields specific non-preview sections? Keep visible cleanly!)
                if (!isSearching) {
                    item(key = "preview") {
                        ViewerPreviewStrip(
                            theme = uiState.theme,
                            showGrid = uiState.showGrid,
                            gridSpacingMm = uiState.gridSpacingMm,
                            showAxes = uiState.showAxes,
                            brightness = uiState.brightness,
                            shadowsEnabled = uiState.shadowsEnabled,
                            lightAzimuthDeg = uiState.lightAzimuthDeg,
                            lightElevationDeg = uiState.lightElevationDeg,
                            shadowIntensity = uiState.shadowIntensity
                        )
                        Spacer(Modifier.height(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
                    }
                }

                // 4. Units row (segmented ft | in | mm | cm)
                if (unitsMatches) {
                    item(key = "units") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid
                                    ),
                                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                Text(
                                    text = stringResource(R.string.vs_units_label),
                                    color = ViewerSettingsColors.textSecondary,
                                    fontSize = ViewerSettingsDimens.subtitleSize,
                                    fontWeight = FontWeight.Medium
                                )
                                SettingsSegmented(
                                    options = listOf(
                                        UnitSystem.FEET_INCHES_SUTAR to stringResource(R.string.vs_unit_ft),
                                        UnitSystem.INCHES_SUTAR to stringResource(R.string.vs_unit_in),
                                        UnitSystem.MM to stringResource(R.string.vs_unit_mm),
                                        UnitSystem.CM to stringResource(R.string.vs_unit_cm)
                                    ),
                                    selected = uiState.unit,
                                    onSelect = onSelectUnit,
                                    testTagPrefix = "viewer_settings_unit"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider
                            )
                        }
                    }
                }

                // 5a. Appearance section (default OPEN)
                if (appearanceMatches) {
                    item(key = "section_appearance") {
                        SettingsSection(
                            icon = Icons.Default.Palette,
                            title = stringResource(R.string.vs_section_appearance),
                            summary = "$themeLabel · $brightnessPct",
                            expanded = effectiveAppearanceOpen,
                            onToggleExpand = { appearanceExpanded = !appearanceExpanded },
                            testTag = "viewer_section_appearance"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                ThemeTile(
                                    label = stringResource(R.string.vs_theme_warm),
                                    selected = uiState.theme == ViewportTheme.WARM_STUDIO,
                                    bgColor = ViewerSettingsColors.tileWarmBg,
                                    gridColor = ViewerSettingsColors.tileWarmGrid,
                                    wireColor = ViewerSettingsColors.tileWarmWire,
                                    onClick = { onSetTheme(ViewportTheme.WARM_STUDIO) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "viewer_theme_warm_card"
                                )
                                ThemeTile(
                                    label = stringResource(R.string.vs_theme_cad),
                                    selected = uiState.theme == ViewportTheme.LIGHT_CAD,
                                    bgColor = ViewerSettingsColors.tileCadBg,
                                    gridColor = ViewerSettingsColors.tileCadGrid,
                                    wireColor = ViewerSettingsColors.tileCadWire,
                                    onClick = { onSetTheme(ViewportTheme.LIGHT_CAD) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "viewer_theme_light_card"
                                )
                                ThemeTile(
                                    label = stringResource(R.string.vs_theme_dark),
                                    selected = uiState.theme == ViewportTheme.DARK_STUDIO,
                                    bgColor = ViewerSettingsColors.tileDarkBg,
                                    gridColor = ViewerSettingsColors.tileDarkGrid,
                                    wireColor = ViewerSettingsColors.tileDarkWire,
                                    onClick = { onSetTheme(ViewportTheme.DARK_STUDIO) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "viewer_theme_dark_card"
                                )
                            }

                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_brightness),
                                valueText = brightnessPct,
                                value = uiState.brightness,
                                valueRange = ViewerSettingsDefaults.brightnessRange,
                                isModified = abs(uiState.brightness - ViewerSettingsDefaults.brightness) > SLIDER_RESET_EPSILON,
                                onValueChange = onSetBrightness,
                                onReset = { onSetBrightness(ViewerSettingsDefaults.brightness) },
                                sliderTestTag = "viewer_brightness_slider",
                                resetTestTag = "viewer_brightness_reset"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_orbit_speed),
                                valueText = orbitText,
                                value = uiState.orbitSpeed,
                                valueRange = ViewerSettingsDefaults.orbitSpeedRange,
                                isModified = abs(uiState.orbitSpeed - ViewerSettingsDefaults.orbitSpeed) > SLIDER_RESET_EPSILON,
                                onValueChange = onSetOrbitSpeed,
                                onReset = { onSetOrbitSpeed(ViewerSettingsDefaults.orbitSpeed) },
                                showDivider = false,
                                sliderTestTag = "viewer_orbit_speed_slider",
                                resetTestTag = "viewer_orbit_speed_reset"
                            )
                        }
                    }
                }

                // 5a2. Lighting & shadows section (default OPEN)
                if (lightingMatches) {
                    item(key = "section_lighting") {
                        val lightingSummary = "$lightingPresetLabel · " +
                            if (uiState.shadowsEnabled) stringResource(R.string.vs_shadows) else "Off"
                        SettingsSection(
                            icon = Icons.Default.WbSunny,
                            title = stringResource(R.string.vs_section_lighting),
                            summary = lightingSummary,
                            expanded = effectiveLightingOpen,
                            onToggleExpand = { lightingExpanded = !lightingExpanded },
                            testTag = "viewer_section_lighting"
                        ) {
                            SettingsValueRow(
                                title = stringResource(R.string.vs_light_preset),
                                valueText = lightingPresetLabel,
                                onClick = { activePicker = ViewerSettingsPicker.LIGHTING_PRESET },
                                testTag = "viewer_lighting_preset_row"
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.vs_shadows),
                                subtitle = stringResource(R.string.vs_shadows_sub),
                                checked = uiState.shadowsEnabled,
                                onCheckedChange = onSetShadowsEnabled,
                                switchTestTag = "viewer_shadows_switch"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_sun_angle),
                                valueText = azimuthText,
                                value = uiState.lightAzimuthDeg,
                                valueRange = ViewerSettingsDefaults.azimuthRange,
                                isModified = abs(uiState.lightAzimuthDeg - ViewerSettingsDefaults.lightAzimuthDeg) > 1.0f,
                                onValueChange = onSetLightAzimuthDeg,
                                onReset = { onSetLightAzimuthDeg(ViewerSettingsDefaults.lightAzimuthDeg) },
                                sliderTestTag = "viewer_sun_angle_slider",
                                resetTestTag = "viewer_sun_angle_reset"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_sun_height),
                                valueText = elevationText,
                                value = uiState.lightElevationDeg,
                                valueRange = ViewerSettingsDefaults.elevationRange,
                                isModified = abs(uiState.lightElevationDeg - ViewerSettingsDefaults.lightElevationDeg) > 1.0f,
                                onValueChange = onSetLightElevationDeg,
                                onReset = { onSetLightElevationDeg(ViewerSettingsDefaults.lightElevationDeg) },
                                showDivider = uiState.shadowsEnabled,
                                sliderTestTag = "viewer_sun_height_slider",
                                resetTestTag = "viewer_sun_height_reset"
                            )

                            AnimatedVisibility(
                                visible = uiState.shadowsEnabled,
                                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                            ) {
                                SettingsSliderRow(
                                    title = stringResource(R.string.vs_shadow_strength),
                                    valueText = shadowStrengthText,
                                    value = uiState.shadowIntensity,
                                    valueRange = ViewerSettingsDefaults.shadowIntensityRange,
                                    isModified = abs(uiState.shadowIntensity - ViewerSettingsDefaults.shadowIntensity) > SLIDER_RESET_EPSILON,
                                    onValueChange = onSetShadowIntensity,
                                    onReset = { onSetShadowIntensity(ViewerSettingsDefaults.shadowIntensity) },
                                    showDivider = false,
                                    sliderTestTag = "viewer_shadow_strength_slider",
                                    resetTestTag = "viewer_shadow_strength_reset"
                                )
                            }
                        }
                    }
                }

                // 5b. Guides section (default OPEN)
                if (guidesMatches) {
                    item(key = "section_guides") {
                        val guidesSummary = buildList {
                            if (uiState.showGrid) add(stringResource(R.string.vs_grid_chip, uiState.gridSpacingMm))
                            if (uiState.showAxes) add(stringResource(R.string.vs_origin_axes))
                        }.take(2).joinToString(" · ")

                        SettingsSection(
                            icon = Icons.Default.GridOn,
                            title = stringResource(R.string.vs_section_guides),
                            summary = guidesSummary,
                            expanded = effectiveGuidesOpen,
                            onToggleExpand = { guidesExpanded = !guidesExpanded },
                            testTag = "viewer_section_guides"
                        ) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.vs_floor_grid),
                                checked = uiState.showGrid,
                                onCheckedChange = onSetShowGrid,
                                switchTestTag = "viewer_setting_grid_switch"
                            )

                            AnimatedVisibility(
                                visible = uiState.showGrid,
                                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                            ) {
                                SettingsValueRow(
                                    title = stringResource(R.string.vs_grid_step),
                                    valueText = gridStepLabel,
                                    onClick = { activePicker = ViewerSettingsPicker.GRID_STEP },
                                    startIndent = ViewerSettingsDimens.sidePadding + ViewerSettingsDimens.subRowIndent,
                                    testTag = "viewer_grid_step_row"
                                )
                            }

                            SettingsSwitchRow(
                                title = stringResource(R.string.vs_origin_axes),
                                checked = uiState.showAxes,
                                onCheckedChange = onSetShowAxes,
                                switchTestTag = "viewer_setting_axes_switch"
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.vs_smart_guides),
                                subtitle = stringResource(R.string.vs_smart_guides_sub),
                                checked = uiState.smartGuidesEnabled,
                                onCheckedChange = onSetSmartGuidesEnabled,
                                switchTestTag = "viewer_setting_smart_guides_switch"
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.vs_cad_dims),
                                subtitle = stringResource(R.string.vs_cad_dims_sub),
                                checked = uiState.showDimensions,
                                onCheckedChange = onSetShowDimensions,
                                showDivider = uiState.showDimensions || (uiState.snapEnabled != null && onSetSnapEnabled != null),
                                switchTestTag = "viewer_setting_dims_switch"
                            )

                            AnimatedVisibility(
                                visible = uiState.showDimensions,
                                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = ViewerSettingsDimens.sidePadding + ViewerSettingsDimens.subRowIndent,
                                                end = ViewerSettingsDimens.sidePadding,
                                                top = ViewerSettingsDimens.grid,
                                                bottom = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.vs_callouts),
                                            color = ViewerSettingsColors.textSecondary,
                                            fontSize = ViewerSettingsDimens.subtitleSize,
                                            fontWeight = FontWeight.Medium
                                        )
                                        SettingsSegmented(
                                            options = listOf(
                                                true to stringResource(R.string.vs_callouts_all),
                                                false to stringResource(R.string.vs_callouts_selected)
                                            ),
                                            selected = uiState.showAllPartsDimensions,
                                            onSelect = onSetShowAllPartsDimensions,
                                            testTagPrefix = "marking_scope"
                                        )
                                    }
                                    if (uiState.snapEnabled != null && onSetSnapEnabled != null) {
                                        HorizontalDivider(
                                            thickness = ViewerSettingsDimens.dividerThickness,
                                            color = ViewerSettingsColors.divider,
                                            modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                        )
                                    }
                                }
                            }

                            // Keep existing CustomSpec snap-to-grid setting intact
                            if (uiState.snapEnabled != null && onSetSnapEnabled != null) {
                                SettingsSwitchRow(
                                    title = stringResource(R.string.vs_snap_to_grid),
                                    checked = uiState.snapEnabled,
                                    onCheckedChange = onSetSnapEnabled,
                                    showDivider = uiState.snapEnabled,
                                    switchTestTag = "viewer_setting_snap_switch"
                                )
                                AnimatedVisibility(
                                    visible = uiState.snapEnabled && onSetSnapGridMm != null,
                                    enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                                ) {
                                    SettingsValueRow(
                                        title = stringResource(R.string.vs_snap_step),
                                        valueText = snapStepLabel,
                                        onClick = { activePicker = ViewerSettingsPicker.SNAP_STEP },
                                        startIndent = ViewerSettingsDimens.sidePadding + ViewerSettingsDimens.subRowIndent,
                                        showDivider = false,
                                        testTag = "viewer_snap_step_row"
                                    )
                                }
                            }
                        }
                    }
                }

                // 5c. Gizmos section (default CLOSED)
                if (gizmosMatches) {
                    item(key = "section_gizmos") {
                        SettingsSection(
                            icon = Icons.Default.Transform,
                            title = stringResource(R.string.vs_section_gizmos),
                            summary = "$gizmoSizeShort · $gizmoToolLabel",
                            expanded = effectiveGizmosOpen,
                            onToggleExpand = { gizmosExpanded = !gizmosExpanded },
                            testTag = "viewer_section_gizmos"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid
                                    ),
                                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                Text(
                                    text = stringResource(R.string.vs_gizmo_size),
                                    color = ViewerSettingsColors.textSecondary,
                                    fontSize = ViewerSettingsDimens.subtitleSize,
                                    fontWeight = FontWeight.Medium
                                )
                                SettingsSegmented(
                                    options = listOf(
                                        GizmoSize.SMALL to stringResource(R.string.vs_gizmo_s),
                                        GizmoSize.MEDIUM to stringResource(R.string.vs_gizmo_m),
                                        GizmoSize.LARGE to stringResource(R.string.vs_gizmo_l)
                                    ),
                                    selected = uiState.gizmoSize,
                                    onSelect = onSetGizmoSize,
                                    testTagPrefix = "gizmo_size"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            SettingsValueRow(
                                title = stringResource(R.string.vs_gizmo_tool),
                                valueText = gizmoToolLabel,
                                onClick = { activePicker = ViewerSettingsPicker.GIZMO_TOOL },
                                testTag = "gizmo_tool_row"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_flip_sensitivity),
                                valueText = flipText,
                                value = uiState.gizmoFlipSensitivity,
                                valueRange = ViewerSettingsDefaults.flipSensitivityRange,
                                isModified = abs(uiState.gizmoFlipSensitivity - ViewerSettingsDefaults.gizmoFlipSensitivity) > SLIDER_RESET_EPSILON,
                                onValueChange = onSetGizmoFlipSensitivity,
                                onReset = { onSetGizmoFlipSensitivity(ViewerSettingsDefaults.gizmoFlipSensitivity) },
                                sliderTestTag = "gizmo_flip_sensitivity_slider",
                                resetTestTag = "gizmo_flip_reset"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_rotation_sensitivity),
                                valueText = rotText,
                                value = uiState.gizmoRotationSensitivity,
                                valueRange = ViewerSettingsDefaults.rotationSensitivityRange,
                                isModified = abs(uiState.gizmoRotationSensitivity - ViewerSettingsDefaults.gizmoRotationSensitivity) > SLIDER_RESET_EPSILON,
                                onValueChange = onSetGizmoRotationSensitivity,
                                onReset = { onSetGizmoRotationSensitivity(ViewerSettingsDefaults.gizmoRotationSensitivity) },
                                sliderTestTag = "gizmo_rotation_sensitivity_slider",
                                resetTestTag = "gizmo_rotation_reset"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.vs_scaling_sensitivity),
                                valueText = scaleText,
                                value = uiState.gizmoScalingSensitivity,
                                valueRange = ViewerSettingsDefaults.scalingSensitivityRange,
                                isModified = abs(uiState.gizmoScalingSensitivity - ViewerSettingsDefaults.gizmoScalingSensitivity) > SLIDER_RESET_EPSILON,
                                onValueChange = onSetGizmoScalingSensitivity,
                                onReset = { onSetGizmoScalingSensitivity(ViewerSettingsDefaults.gizmoScalingSensitivity) },
                                showDivider = false,
                                sliderTestTag = "gizmo_scaling_sensitivity_slider",
                                resetTestTag = "gizmo_scaling_reset"
                            )
                        }
                    }
                }

                // 5d. Joinery section (default CLOSED)
                if (joineryMatches) {
                    item(key = "section_joinery") {
                        val joinerySummary = if (uiState.showJointsInViewer) {
                            "${stringResource(R.string.vs_show_joints_summary_on)} · $templateLabel"
                        } else {
                            "$choolModeLabel · $templateLabel"
                        }
                        SettingsSection(
                            icon = Icons.Default.Build,
                            title = stringResource(R.string.vs_section_joinery),
                            summary = joinerySummary,
                            expanded = effectiveJoineryOpen,
                            onToggleExpand = { joineryExpanded = !joineryExpanded },
                            testTag = "viewer_section_joinery"
                        ) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.show_joints_title),
                                subtitle = stringResource(R.string.show_joints_subtitle),
                                checked = uiState.showJointsInViewer,
                                onCheckedChange = onSetShowJointsInViewer,
                                switchTestTag = "vs_show_joints_switch"
                            )

                            SettingsValueRow(
                                title = stringResource(R.string.vs_chool_mode),
                                valueText = choolModeLabel,
                                onClick = { activePicker = ViewerSettingsPicker.CHOOL_MODE },
                                testTag = "joinery_mode_row"
                            )

                            SettingsValueRow(
                                title = stringResource(R.string.vs_preset_template),
                                valueText = templateLabel,
                                onClick = { activePicker = ViewerSettingsPicker.JOINERY_TEMPLATE },
                                showDivider = true,
                                testTag = "joinery_template_row"
                            )

                            SettingsSliderRow(
                                title = stringResource(R.string.joint_tolerance_title),
                                valueText = stringResource(R.string.joint_tolerance_value, uiState.jointContactToleranceMm),
                                value = uiState.jointContactToleranceMm.coerceIn(
                                    ViewerSettingsDefaults.jointToleranceRange.start,
                                    ViewerSettingsDefaults.jointToleranceRange.endInclusive
                                ),
                                valueRange = ViewerSettingsDefaults.jointToleranceRange,
                                isModified = abs(uiState.jointContactToleranceMm - ViewerSettingsDefaults.jointContactToleranceMm) > 0.1f,
                                onValueChange = { raw ->
                                    val snapped = (raw * 2f).roundToInt() / 2f
                                    onSetJointContactToleranceMm(snapped)
                                },
                                onReset = { onSetJointContactToleranceMm(ViewerSettingsDefaults.jointContactToleranceMm) },
                                showDivider = onApplyJoineryToTouching != null,
                                sliderTestTag = "vs_joint_tolerance_slider",
                                resetTestTag = "vs_joint_tolerance_reset"
                            )

                            if (onApplyJoineryToTouching != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                        )
                                ) {
                                    Button(
                                        onClick = onApplyJoineryToTouching,
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ViewerSettingsColors.accent,
                                            contentColor = ViewerSettingsColors.onAccent
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(
                                            defaultElevation = ViewerSettingsDimens.grid * 0,
                                            pressedElevation = ViewerSettingsDimens.grid * 0
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                            .testTag("joinery_auto_connect_all_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.vs_apply_touching),
                                            fontSize = ViewerSettingsDimens.titleSize,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5e. Frosted Glass / Glassmorphism section (synced with App Settings)
                if (glassMatches) {
                    item(key = "section_glass") {
                        val opacityPct = (uiState.glassOpacity * 100f).roundToInt()
                        val blurDpInt = uiState.glassBlurRadiusDp.roundToInt()
                        val glassSummary = if (uiState.glassmorphismEnabled) {
                            "${blurDpInt}dp · $opacityPct%"
                        } else {
                            stringResource(R.string.glass_preview_off)
                        }
                        SettingsSection(
                            icon = Icons.Default.BlurOn,
                            title = stringResource(R.string.glass_settings_title),
                            summary = glassSummary,
                            expanded = effectiveGlassOpen,
                            onToggleExpand = { glassExpanded = !glassExpanded },
                            testTag = "viewer_section_glass"
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid
                                    )
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            ) {
                                GlassLivePreviewBackdrop(
                                    enabled = uiState.glassmorphismEnabled,
                                    blurRadiusDp = uiState.glassBlurRadiusDp,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .glassSurface(
                                            shape = RoundedCornerShape(16.dp),
                                            variant = GlassVariant.OVERLAY,
                                            borderWidth = 1.dp
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.glass_preview_label),
                                            color = ViewerSettingsColors.textPrimary,
                                            fontSize = ViewerSettingsDimens.titleSize,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (uiState.glassmorphismEnabled) {
                                                stringResource(R.string.glass_preview_sub, blurDpInt, opacityPct)
                                            } else {
                                                stringResource(R.string.glass_preview_off)
                                            },
                                            color = ViewerSettingsColors.textSecondary,
                                            fontSize = ViewerSettingsDimens.captionSize,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            SettingsSwitchRow(
                                title = stringResource(R.string.glass_enable_title),
                                subtitle = stringResource(R.string.glass_enable_subtitle),
                                checked = uiState.glassmorphismEnabled,
                                onCheckedChange = onSetGlassmorphismEnabled,
                                showDivider = uiState.glassmorphismEnabled,
                                switchTestTag = "vs_glass_enable_switch"
                            )

                            if (uiState.glassmorphismEnabled) {
                                SettingsSliderRow(
                                    title = stringResource(R.string.glass_blur_label),
                                    valueText = "${blurDpInt} dp",
                                    value = uiState.glassBlurRadiusDp,
                                    valueRange = MIN_GLASS_BLUR_DP..MAX_GLASS_BLUR_DP,
                                    isModified = abs(uiState.glassBlurRadiusDp - DEFAULT_GLASS_BLUR_DP) > 0.5f,
                                    onValueChange = onSetGlassBlurRadiusDp,
                                    onReset = { onSetGlassBlurRadiusDp(DEFAULT_GLASS_BLUR_DP) },
                                    sliderTestTag = "vs_glass_blur_slider",
                                    resetTestTag = "vs_glass_blur_reset"
                                )
                                SettingsSliderRow(
                                    title = stringResource(R.string.glass_opacity_label),
                                    valueText = "$opacityPct%",
                                    value = uiState.glassOpacity,
                                    valueRange = MIN_GLASS_OPACITY..MAX_GLASS_OPACITY,
                                    isModified = abs(uiState.glassOpacity - DEFAULT_GLASS_OPACITY) > 0.01f,
                                    onValueChange = onSetGlassOpacity,
                                    onReset = { onSetGlassOpacity(DEFAULT_GLASS_OPACITY) },
                                    sliderTestTag = "vs_glass_opacity_slider",
                                    resetTestTag = "vs_glass_opacity_reset"
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.glass_tint_label),
                                        color = ViewerSettingsColors.textPrimary,
                                        fontSize = ViewerSettingsDimens.titleSize,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val tintOptions = listOf(
                                        Triple(GlassTintPreset.WARM_CREAM, R.string.glass_tint_warm_cream, Color(0xFFF3E2CA)),
                                        Triple(GlassTintPreset.CLEAR_FROST, R.string.glass_tint_clear_frost, Color(0xFFE1E8F0)),
                                        Triple(GlassTintPreset.AMBER_WOOD, R.string.glass_tint_amber_wood, Color(0xFFE6B579)),
                                        Triple(GlassTintPreset.SMOKED_SLATE, R.string.glass_tint_smoked_slate, Color(0xFF9E9790))
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        tintOptions.forEach { (preset, labelRes, swatch) ->
                                            FilterChip(
                                                selected = uiState.glassTintPreset == preset,
                                                onClick = { onSetGlassTintPreset(preset) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(11.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch)
                                                            .border(0.8.dp, Color(0x66000000), CircleShape)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        fontSize = ViewerSettingsDimens.captionSize,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = glass.accentTintColor
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("vs_glass_tint_${preset.name.lowercase(Locale.ROOT)}")
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.glass_border_title),
                                    subtitle = stringResource(R.string.glass_border_subtitle),
                                    checked = uiState.glassBorderEnabled,
                                    onCheckedChange = onSetGlassBorderEnabled,
                                    switchTestTag = "vs_glass_border_switch"
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.glass_shadow_title),
                                    subtitle = stringResource(R.string.glass_shadow_subtitle),
                                    checked = uiState.glassShadowEnabled,
                                    onCheckedChange = onSetGlassShadowEnabled,
                                    showDivider = false,
                                    switchTestTag = "vs_glass_shadow_switch"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Material 3 ModalBottomSheet Pickers
    when (activePicker) {
        ViewerSettingsPicker.LIGHTING_PRESET -> PickerBottomSheet(
            title = stringResource(R.string.vs_light_preset),
            options = lightingPresetOptions,
            selected = uiState.lightingPreset,
            onSelect = onSetLightingPreset,
            onDismiss = { activePicker = null }
        )
        ViewerSettingsPicker.GRID_STEP -> PickerBottomSheet(
            title = stringResource(R.string.vs_grid_step),
            options = gridStepOptions,
            selected = uiState.gridSpacingMm,
            onSelect = onSetGridSpacingMm,
            onDismiss = { activePicker = null }
        )
        ViewerSettingsPicker.SNAP_STEP -> if (onSetSnapGridMm != null) {
            PickerBottomSheet(
                title = stringResource(R.string.vs_snap_step),
                options = snapStepOptions,
                selected = snapStepOptions.minByOrNull { abs(it.first - uiState.snapGridMm) }?.first ?: 12.7,
                onSelect = onSetSnapGridMm,
                onDismiss = { activePicker = null }
            )
        }
        ViewerSettingsPicker.GIZMO_TOOL -> PickerBottomSheet(
            title = stringResource(R.string.vs_gizmo_tool),
            options = gizmoToolOptions,
            selected = uiState.gizmoToolMode,
            onSelect = onSelectGizmoToolMode,
            onDismiss = { activePicker = null }
        )
        ViewerSettingsPicker.CHOOL_MODE -> PickerBottomSheet(
            title = stringResource(R.string.vs_chool_mode),
            options = choolModeOptions,
            selected = uiState.joineryConnectMode,
            onSelect = onSetJoineryConnectMode,
            onDismiss = { activePicker = null }
        )
        ViewerSettingsPicker.JOINERY_TEMPLATE -> PickerBottomSheet(
            title = stringResource(R.string.vs_preset_template),
            options = templateOptions,
            selected = uiState.defaultJointType,
            onSelect = onSetDefaultJointType,
            onDismiss = { activePicker = null }
        )
        null -> Unit
    }
}

private fun matchesAny(query: String, vararg keywords: String): Boolean =
    keywords.any { it.contains(query, ignoreCase = true) }

@Preview(showBackground = true, backgroundColor = 0xFF16110C, heightDp = 820, widthDp = 390)
@Composable
private fun ViewerSettingsScreenPreview() {
    ViewerSettingsScreenContent(
        uiState = ViewerSettingsUiState(
            brightness = 1.1f,
            showGrid = true,
            gridSpacingMm = 150,
            showAxes = true,
            showDimensions = true,
            showAllPartsDimensions = false
        ),
        onBack = {},
        onSelectUnit = {},
        onSetTheme = {},
        onSetBrightness = {},
        onSetOrbitSpeed = {},
        onSetShowGrid = {},
        onSetGridSpacingMm = {},
        onSetShowAxes = {},
        onSetSmartGuidesEnabled = {},
        onSetShowDimensions = {},
        onSetShowAllPartsDimensions = {},
        onSetGizmoSize = {},
        onSelectGizmoToolMode = {},
        onSetGizmoFlipSensitivity = {},
        onSetGizmoRotationSensitivity = {},
        onSetGizmoScalingSensitivity = {},
        onSetJoineryConnectMode = {},
        onSetDefaultJointType = {},
        onApplyJoineryToTouching = {}
    )
}
