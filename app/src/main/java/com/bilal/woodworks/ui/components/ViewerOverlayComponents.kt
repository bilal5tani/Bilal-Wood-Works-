package com.bilal.woodworks.ui.components

import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.IsolateMode
import com.bilal.woodworks.domain.calc.IsolateScope
import com.bilal.woodworks.domain.calc.PartAlignAction
import com.bilal.woodworks.domain.calc.PartDistributeAxis
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassSurface
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.JoineryState
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.ViewerState
import com.bilal.woodworks.ui.viewmodel.toJoineryState
import com.bilal.woodworks.ui.viewmodel.toSelectionState
import com.bilal.woodworks.ui.viewmodel.toViewerState
import kotlinx.coroutines.launch
import kotlin.math.abs

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Hides the system status bar in 3D fullscreen mode (transient swipe to reveal)
 * and reliably restores it when exiting fullscreen or leaving the screen.
 */
@Composable
internal fun FullscreenSystemBarsEffect(isFullScreen: Boolean) {
    val view = LocalView.current
    DisposableEffect(isFullScreen, view) {
        val window = view.context.findActivity()?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        if (controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullScreen) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose {
            if (isFullScreen && controller != null) {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }
}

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
        val targetCorner = if (checked && enabled) (size / 2f) else 10.dp
        val morphCorner by animateDpAsState(
            targetValue = targetCorner,
            animationSpec = ExpressiveMotion.spatialSpring(),
            label = "viewer_toggle_corner"
        )
        val morphShape = RoundedCornerShape(morphCorner)
        val glass = LocalGlassStyle.current
        val bgColor by animateColorAsState(
            targetValue = when {
                !enabled -> glass.subtleColor.copy(alpha = 0.45f)
                checked -> MaterialTheme.colorScheme.primary
                else -> glass.cardColor.copy(alpha = (glass.cardColor.alpha + 0.08f).coerceAtMost(0.95f))
            },
            animationSpec = ExpressiveMotion.effectsSpring(),
            label = "viewer_toggle_bg"
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(size)
                .clip(morphShape)
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        ) {
            Surface(
                shape = morphShape,
                color = bgColor,
                border = when {
                    checked && enabled -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primaryContainer)
                    enabled -> BorderStroke(0.9.dp, glass.outerContrastBorderColor)
                    else -> glass.borderStroke(0.6.dp, subtle = true)
                },
                tonalElevation = 0.dp,
                shadowElevation = if (checked) 3.dp else 0.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    ExpressiveIconBounce(selected = checked && enabled) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            tint = when {
                                !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.40f)
                                checked -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                            },
                            modifier = Modifier.size(iconSize)
                        )
                    }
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
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.86f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
    testTagName: String? = null
) {
    ViewerTooltipWrapper(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        ) {
            val glass = LocalGlassStyle.current
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (enabled) containerColor else glass.subtleColor.copy(alpha = 0.42f),
                border = if (enabled && glass.enabled) {
                    BorderStroke(0.85.dp, glass.outerContrastBorderColor)
                } else {
                    null
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.40f),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ActiveToolStatusPill(
    selectionState: SelectionState,
    modifier: Modifier = Modifier
) {
    val (toolIcon, toolLabel) = when {
        selectionState.isTransformGizmoMode -> Icons.Default.Transform to stringResource(R.string.tool_universal_gizmo)
        selectionState.isMovePartMode -> Icons.Default.ControlCamera to stringResource(R.string.tool_move)
        selectionState.isEdgeEditMode -> Icons.Default.OpenInFull to stringResource(R.string.tool_resizer)
        selectionState.isRotatePartMode -> Icons.Default.RotateRight to stringResource(R.string.tool_rotate)
        selectionState.isScalePartMode -> Icons.Default.AspectRatio to stringResource(R.string.tool_scale)
        selectionState.isMultiSelectMode -> Icons.Default.SelectAll to stringResource(R.string.tool_multi_select)
        selectionState.isTapeMeasureMode -> Icons.Default.SquareFoot to stringResource(R.string.tool_tape_measure)
        selectionState.isPanMode -> Icons.Default.PanTool to stringResource(R.string.tool_pan)
        else -> Icons.Default.Cached to stringResource(R.string.tool_orbit_cam)
    }
    val isEditToolActive = selectionState.isTransformGizmoMode || selectionState.isMovePartMode ||
        selectionState.isEdgeEditMode || selectionState.isRotatePartMode || selectionState.isScalePartMode ||
        selectionState.isMultiSelectMode || selectionState.isTapeMeasureMode || selectionState.isPanMode

    val pillShape = RoundedCornerShape(50)
    val accent = if (isEditToolActive) MaterialTheme.colorScheme.primary else null
    Surface(
        color = Color.Transparent,
        shape = pillShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier
            .glassLiveBackdrop(
                shape = pillShape,
                variant = if (isEditToolActive) GlassVariant.ACCENT_TINT else GlassVariant.OVERLAY,
                accentColor = accent,
                elevationOverride = 4.dp
            )
            .testTag("active_tool_status_pill")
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
                softWrap = false,
                overflow = TextOverflow.Ellipsis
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
    showSettingsButton: Boolean = true,
    isModifierSheetOpen: Boolean,
    onToggleModifierSheet: () -> Unit,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onToggleTransformGizmoMode: () -> Unit,
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit = {},
    onToggleEdgeEditMode: () -> Unit = {},
    onToggleTapeMeasureMode: () -> Unit = {},
    onToggleSmartGuides: () -> Unit = {},
    onToggleWireframeMode: () -> Unit,
    onToggleDoorsOpen: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleDimensions: () -> Unit,
    isMaterialDrawerOpen: Boolean,
    onToggleMaterialDrawer: () -> Unit,
    isHardwareDrawerOpen: Boolean,
    onToggleHardwareDrawer: () -> Unit,
    onZoomSelectedPart: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onOpenArView: (() -> Unit)? = null,
    onExplodedChange: (Float) -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenViewerSettings: () -> Unit,
    isLightingPanelOpen: Boolean = false,
    onToggleLightingPanel: (() -> Unit)? = null,
    isWoodTexturePanelOpen: Boolean = false,
    onToggleWoodTexturePanel: (() -> Unit)? = null,
    isAiAssistOpen: Boolean = false,
    onToggleAiAssist: (() -> Unit)? = null,
    isAssemblyGuideOpen: Boolean = false,
    onToggleAssemblyGuide: (() -> Unit)? = null,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    isAdditiveMarquee: Boolean,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onAlignSelectedParts: (PartAlignAction) -> Unit = {},
    onDistributeSelectedParts: (PartDistributeAxis, Boolean) -> Unit = { _, _ -> },
    isLandscapeLeftTray: Boolean = false,
    onTrayHeightChanged: (Dp) -> Unit = {},
    onOpenJoinerySetup: (() -> Unit)? = null,
    isolateMode: IsolateMode = IsolateMode.OFF,
    isolateScope: IsolateScope = IsolateScope.SELECTED_AND_CONNECTED,
    onCycleIsolateMode: () -> Unit = {},
    onSelectIsolateMode: (IsolateMode) -> Unit = {},
    onSelectIsolateScope: (IsolateScope) -> Unit = {}
) {
    TopEmbeddedToolsTrayAndActions(
        design = design,
        activeUnit = uiState.activeUnit,
        canUndo = uiState.canUndo,
        canRedo = uiState.canRedo,
        joineryState = uiState.toJoineryState(),
        selectionState = uiState.toSelectionState(),
        viewerState = uiState.toViewerState(),
        selectedPart = selectedPart,
        hasDoors = hasDoors,
        hasDrawers = hasDrawers,
        isFullScreen = isFullScreen,
        showFullScreenToggle = showFullScreenToggle,
        showFullscreenUndoRedo = showFullscreenUndoRedo,
        showSettingsButton = showSettingsButton,
        isModifierSheetOpen = isModifierSheetOpen,
        onToggleModifierSheet = onToggleModifierSheet,
        onSelectOrbitTool = onSelectOrbitTool,
        onTogglePanMode = onTogglePanMode,
        onToggleMultiSelectMode = onToggleMultiSelectMode,
        onToggleTransformGizmoMode = onToggleTransformGizmoMode,
        onSelectGizmoToolMode = onSelectGizmoToolMode,
        onToggleEdgeEditMode = onToggleEdgeEditMode,
        onToggleTapeMeasureMode = onToggleTapeMeasureMode,
        onToggleSmartGuides = onToggleSmartGuides,
        onToggleWireframeMode = onToggleWireframeMode,
        onToggleDoorsOpen = onToggleDoorsOpen,
        onToggleGrid = onToggleGrid,
        onToggleDimensions = onToggleDimensions,
        isMaterialDrawerOpen = isMaterialDrawerOpen,
        onToggleMaterialDrawer = onToggleMaterialDrawer,
        isHardwareDrawerOpen = isHardwareDrawerOpen,
        onToggleHardwareDrawer = onToggleHardwareDrawer,
        onZoomSelectedPart = onZoomSelectedPart,
        onCaptureSnapshot = onCaptureSnapshot,
        onOpenArView = onOpenArView,
        onExplodedChange = onExplodedChange,
        onDuplicateSelection = onDuplicateSelection,
        onDeleteSelection = onDeleteSelection,
        onToggleFullScreen = onToggleFullScreen,
        onOpenViewerSettings = onOpenViewerSettings,
        isLightingPanelOpen = isLightingPanelOpen,
        onToggleLightingPanel = onToggleLightingPanel,
        isWoodTexturePanelOpen = isWoodTexturePanelOpen,
        onToggleWoodTexturePanel = onToggleWoodTexturePanel,
        isAiAssistOpen = isAiAssistOpen,
        onToggleAiAssist = onToggleAiAssist,
        isAssemblyGuideOpen = isAssemblyGuideOpen,
        onToggleAssemblyGuide = onToggleAssemblyGuide,
        onUndo = onUndo,
        onRedo = onRedo,
        isAdditiveMarquee = isAdditiveMarquee,
        onToggleAdditiveMarquee = onToggleAdditiveMarquee,
        onSelectAllParts = onSelectAllParts,
        onClearSelection = onClearSelection,
        onAlignSelectedParts = onAlignSelectedParts,
        onDistributeSelectedParts = onDistributeSelectedParts,
        isLandscapeLeftTray = isLandscapeLeftTray,
        onTrayHeightChanged = onTrayHeightChanged,
        onOpenJoinerySetup = onOpenJoinerySetup,
        isolateMode = isolateMode,
        isolateScope = isolateScope,
        onCycleIsolateMode = onCycleIsolateMode,
        onSelectIsolateMode = onSelectIsolateMode,
        onSelectIsolateScope = onSelectIsolateScope
    )
}

@Composable
fun BoxScope.TopEmbeddedToolsTrayAndActions(
    design: DesignModel,
    activeUnit: UnitSystem,
    canUndo: Boolean,
    canRedo: Boolean,
    joineryState: JoineryState,
    selectionState: SelectionState,
    viewerState: ViewerState,
    selectedPart: WoodPart?,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    isFullScreen: Boolean,
    showFullScreenToggle: Boolean,
    showFullscreenUndoRedo: Boolean,
    showSettingsButton: Boolean = true,
    isModifierSheetOpen: Boolean,
    onToggleModifierSheet: () -> Unit,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onToggleTransformGizmoMode: () -> Unit,
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit = {},
    onToggleEdgeEditMode: () -> Unit = {},
    onToggleTapeMeasureMode: () -> Unit = {},
    onToggleSmartGuides: () -> Unit = {},
    onToggleWireframeMode: () -> Unit,
    onToggleDoorsOpen: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleDimensions: () -> Unit,
    isMaterialDrawerOpen: Boolean,
    onToggleMaterialDrawer: () -> Unit,
    isHardwareDrawerOpen: Boolean,
    onToggleHardwareDrawer: () -> Unit,
    onZoomSelectedPart: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onOpenArView: (() -> Unit)? = null,
    onExplodedChange: (Float) -> Unit,
    onDuplicateSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenViewerSettings: () -> Unit,
    isLightingPanelOpen: Boolean = false,
    onToggleLightingPanel: (() -> Unit)? = null,
    isWoodTexturePanelOpen: Boolean = false,
    onToggleWoodTexturePanel: (() -> Unit)? = null,
    isAiAssistOpen: Boolean = false,
    onToggleAiAssist: (() -> Unit)? = null,
    isAssemblyGuideOpen: Boolean = false,
    onToggleAssemblyGuide: (() -> Unit)? = null,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    isAdditiveMarquee: Boolean,
    onToggleAdditiveMarquee: () -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onAlignSelectedParts: (PartAlignAction) -> Unit = {},
    onDistributeSelectedParts: (PartDistributeAxis, Boolean) -> Unit = { _, _ -> },
    isLandscapeLeftTray: Boolean = false,
    onTrayHeightChanged: (Dp) -> Unit = {},
    onOpenJoinerySetup: (() -> Unit)? = null,
    isolateMode: IsolateMode = IsolateMode.OFF,
    isolateScope: IsolateScope = IsolateScope.SELECTED_AND_CONNECTED,
    onCycleIsolateMode: () -> Unit = {},
    onSelectIsolateMode: (IsolateMode) -> Unit = {},
    onSelectIsolateScope: (IsolateScope) -> Unit = {}
) {
    val effectiveSelectedIds = remember(selectionState.selectedPartIds, selectionState.selectedPartId) {
        if (selectionState.selectedPartIds.isNotEmpty()) selectionState.selectedPartIds else setOfNotNull(selectionState.selectedPartId)
    }
    val hasSelection = effectiveSelectedIds.isNotEmpty()
    val isGroupMulti = effectiveSelectedIds.size > 1
    var isExplodedSliderExpanded by remember { mutableStateOf(false) }
    var isTrayExpanded by rememberSaveable { mutableStateOf(true) }
    var isSubTrayExpanded by rememberSaveable { mutableStateOf(true) }
    val density = LocalDensity.current
    val trayScrollState = rememberScrollState()
    val subTrayScrollState = rememberScrollState()
    val trayScope = rememberCoroutineScope()
    val glass = LocalGlassStyle.current
    val traySurfaceColor = glass.overlayColor

    val isOrbitActive = !selectionState.isTransformGizmoMode &&
        !selectionState.isMovePartMode &&
        !selectionState.isEdgeEditMode &&
        !selectionState.isRotatePartMode &&
        !selectionState.isScalePartMode &&
        !selectionState.isPanMode &&
        !selectionState.isMultiSelectMode &&
        !selectionState.isTapeMeasureMode

    val isAnyGizmoToolActive = selectionState.isTransformGizmoMode ||
        selectionState.isMovePartMode ||
        selectionState.isRotatePartMode ||
        selectionState.isScalePartMode
    val activeGizmoIcon = when (viewerState.viewerGizmoToolMode) {
        GizmoToolMode.ALL_IN_ONE -> Icons.Default.Transform
        GizmoToolMode.MOVE_ONLY -> Icons.Default.ControlCamera
        GizmoToolMode.ROTATE_ONLY -> Icons.Default.RotateRight
        GizmoToolMode.SCALE_ONLY -> Icons.Default.AspectRatio
    }
    val activeGizmoLabel = when (viewerState.viewerGizmoToolMode) {
        GizmoToolMode.ALL_IN_ONE -> stringResource(R.string.gizmo_tool_all_in_one)
        GizmoToolMode.MOVE_ONLY -> stringResource(R.string.gizmo_tool_move_only)
        GizmoToolMode.ROTATE_ONLY -> stringResource(R.string.gizmo_tool_rotate_only)
        GizmoToolMode.SCALE_ONLY -> stringResource(R.string.gizmo_tool_scale_only)
    }

    val trayToolsContent: @Composable () -> Unit = {
        ViewerTrayToolItems(
            selectionState = selectionState,
            viewerState = viewerState,
            isOrbitActive = isOrbitActive,
            isAnyGizmoToolActive = isAnyGizmoToolActive,
            activeGizmoIcon = activeGizmoIcon,
            activeGizmoLabel = activeGizmoLabel,
            hasDoors = hasDoors,
            hasDrawers = hasDrawers,
            hasSelection = hasSelection,
            isHardwareDrawerOpen = isHardwareDrawerOpen,
            isExplodedSliderExpanded = isExplodedSliderExpanded,
            onExplodedSliderExpandedChange = { isExplodedSliderExpanded = it },
            isVertical = isLandscapeLeftTray,
            onSelectOrbitTool = onSelectOrbitTool,
            onTogglePanMode = onTogglePanMode,
            onToggleMultiSelectMode = onToggleMultiSelectMode,
            onToggleTransformGizmoMode = onToggleTransformGizmoMode,
            onToggleEdgeEditMode = onToggleEdgeEditMode,
            onToggleTapeMeasureMode = onToggleTapeMeasureMode,
            onToggleWireframeMode = onToggleWireframeMode,
            onToggleDoorsOpen = onToggleDoorsOpen,
            onToggleGrid = onToggleGrid,
            onToggleSmartGuides = onToggleSmartGuides,
            onToggleDimensions = onToggleDimensions,
            onToggleHardwareDrawer = onToggleHardwareDrawer,
            onZoomSelectedPart = onZoomSelectedPart,
            onCaptureSnapshot = onCaptureSnapshot,
            onOpenArView = onOpenArView,
            isolateMode = isolateMode,
            onCycleIsolateMode = onCycleIsolateMode
        )
    }

    // Measure the Top Sub-Tray + attached tab AND the status/Undo-Redo header so the Left Rail
    // always starts cleanly underneath Undo/Redo with zero overlap!
    var topSubTrayBarHeightDp by remember { mutableStateOf(44.dp) }
    var topSubTrayHeightDp by remember { mutableStateOf(62.dp) }
    var statusBelowTrayHeightDp by remember { mutableStateOf(44.dp) }
    val railTopPadding by animateDpAsState(
        targetValue = topSubTrayHeightDp + statusBelowTrayHeightDp + 10.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "leftRailTopPadding"
    )

    // Localized category labels and descriptions for the Left Side Scrollable Tool Picker
    val catNavigate = stringResource(R.string.tool_cat_navigate)
    val catTransform = stringResource(R.string.tool_cat_transform)
    val catView = stringResource(R.string.tool_cat_view)
    val catInspect = stringResource(R.string.tool_cat_inspect)

    val doorLabel = stringResource(
        if (hasDoors && viewerState.doorsOpen) R.string.toggle_doors_close
        else if (hasDoors) R.string.toggle_doors_open
        else if (viewerState.doorsOpen) R.string.toggle_drawers_close
        else R.string.toggle_drawers_open
    )

    val toolEntries = buildList {
        add(
            ViewerToolPickerEntry(
                id = "orbit",
                icon = Icons.Default.Cached,
                name = stringResource(R.string.tool_orbit_cam),
                description = stringResource(R.string.tool_desc_orbit),
                category = catNavigate,
                isActive = isOrbitActive,
                testTag = "tray_orbit_btn",
                onClick = onSelectOrbitTool
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "pan",
                icon = Icons.Default.PanTool,
                name = stringResource(R.string.tool_pan),
                description = stringResource(R.string.tool_desc_pan),
                category = catNavigate,
                isActive = selectionState.isPanMode,
                testTag = "top_pan_btn",
                onClick = onTogglePanMode
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "multi_select",
                icon = Icons.Default.SelectAll,
                name = stringResource(R.string.tool_multi_select),
                description = stringResource(R.string.tool_desc_multi_select),
                category = catNavigate,
                isActive = selectionState.isMultiSelectMode,
                hasDropdown = true,
                testTag = "viewer_multiselect_btn",
                onClick = onToggleMultiSelectMode
            )
        )
        if (hasSelection) {
            add(
                ViewerToolPickerEntry(
                    id = "zoom_part",
                    icon = Icons.Default.CenterFocusStrong,
                    name = stringResource(R.string.zoom_selected_part),
                    description = stringResource(R.string.tool_desc_zoom_part),
                    category = catNavigate,
                    isActive = false,
                    testTag = "zoom_part_btn",
                    onClick = onZoomSelectedPart
                )
            )
        }
        add(
            ViewerToolPickerEntry(
                id = "gizmo",
                icon = activeGizmoIcon,
                name = activeGizmoLabel,
                description = stringResource(R.string.tool_desc_gizmo),
                category = catTransform,
                isActive = isAnyGizmoToolActive,
                hasDropdown = true,
                testTag = "viewer_universal_gizmo_btn",
                onClick = onToggleTransformGizmoMode
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "resizer",
                icon = Icons.Default.OpenInFull,
                name = stringResource(R.string.tool_resizer),
                description = stringResource(R.string.tool_desc_resizer),
                category = catTransform,
                isActive = selectionState.isEdgeEditMode,
                testTag = "tray_resizer_btn",
                onClick = onToggleEdgeEditMode
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "tape_measure",
                icon = Icons.Default.SquareFoot,
                name = stringResource(R.string.tool_tape_measure),
                description = stringResource(R.string.tool_desc_tape_measure),
                category = catTransform,
                isActive = selectionState.isTapeMeasureMode,
                testTag = "tray_tape_measure_btn",
                onClick = onToggleTapeMeasureMode
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "smart_guides",
                icon = Icons.Default.AlignHorizontalCenter,
                name = stringResource(R.string.smart_guides_short),
                description = stringResource(R.string.tool_desc_smart_guides),
                category = catTransform,
                isActive = viewerState.viewerSmartGuidesEnabled,
                testTag = "tray_smart_guides_btn",
                onClick = onToggleSmartGuides
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "wireframe",
                icon = Icons.Default.ViewInAr,
                name = stringResource(R.string.toggle_wireframe),
                description = stringResource(R.string.tool_desc_wireframe),
                category = catView,
                isActive = viewerState.isWireframeMode,
                testTag = "toggle_wireframe_btn",
                onClick = onToggleWireframeMode
            )
        )
        if (hasDoors || hasDrawers) {
            add(
                ViewerToolPickerEntry(
                    id = "doors",
                    icon = Icons.Default.MeetingRoom,
                    name = doorLabel,
                    description = stringResource(R.string.tool_desc_doors),
                    category = catView,
                    isActive = viewerState.doorsOpen,
                    testTag = "tray_doors_toggle_btn",
                    onClick = onToggleDoorsOpen
                )
            )
        }
        add(
            ViewerToolPickerEntry(
                id = "grid",
                icon = Icons.Default.GridOn,
                name = stringResource(R.string.viewer_grid_short),
                description = stringResource(R.string.tool_desc_grid),
                category = catView,
                isActive = viewerState.viewerShowGrid,
                testTag = "tray_grid_toggle_btn",
                onClick = onToggleGrid
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "dimensions",
                icon = Icons.Default.Straighten,
                name = stringResource(R.string.toggle_dimensions),
                description = stringResource(R.string.tool_desc_dimensions),
                category = catView,
                isActive = viewerState.showDimensions,
                testTag = "tray_dimensions_toggle_btn",
                onClick = onToggleDimensions
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "exploded",
                icon = Icons.Default.Layers,
                name = stringResource(R.string.exploded_view),
                description = stringResource(R.string.tool_desc_exploded),
                category = catView,
                isActive = isExplodedSliderExpanded || viewerState.explodedFactor > 0.01f,
                testTag = "tray_exploded_btn",
                onClick = { isExplodedSliderExpanded = !isExplodedSliderExpanded }
            )
        )
        if (hasSelection || isolateMode != IsolateMode.OFF) {
            add(
                ViewerToolPickerEntry(
                    id = "isolate",
                    icon = Icons.Default.FilterCenterFocus,
                    name = stringResource(R.string.tool_isolate),
                    description = stringResource(R.string.tool_desc_isolate),
                    category = catView,
                    isActive = isolateMode != IsolateMode.OFF,
                    hasDropdown = true,
                    testTag = "tray_isolate_btn",
                    onClick = onCycleIsolateMode
                )
            )
        }
        add(
            ViewerToolPickerEntry(
                id = "hardware",
                icon = Icons.Default.Build,
                name = stringResource(R.string.hardware_catalog_title),
                description = stringResource(R.string.tool_desc_hardware),
                category = catInspect,
                isActive = isHardwareDrawerOpen,
                testTag = "viewer_hardware_library_btn",
                onClick = onToggleHardwareDrawer
            )
        )
        add(
            ViewerToolPickerEntry(
                id = "snapshot",
                icon = Icons.Default.CameraAlt,
                name = stringResource(R.string.capture_snapshot),
                description = stringResource(R.string.tool_desc_snapshot),
                category = catInspect,
                isActive = false,
                testTag = "tray_snapshot_btn",
                onClick = onCaptureSnapshot
            )
        )
        if (onOpenArView != null) {
            add(
                ViewerToolPickerEntry(
                    id = "ar_view",
                    icon = Icons.Default.ViewInAr,
                    name = stringResource(R.string.ar_view_in_ar),
                    description = stringResource(R.string.tool_desc_ar),
                    category = catInspect,
                    isActive = false,
                    isAccent = true,
                    testTag = "tray_view_in_ar_btn",
                    onClick = onOpenArView
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
    ) {

        // 2. CONTEXTUAL SUB-TOOLS & QUICK ACTIONS ROW
        val hasGizmoSubTools = isAnyGizmoToolActive
        val hasMultiSelectSubTools = selectionState.isMultiSelectMode || isGroupMulti
        val hasIsolateSubTools = isolateMode != IsolateMode.OFF
        val hasContextualSubTools = hasGizmoSubTools || hasMultiSelectSubTools || hasIsolateSubTools
        val showUndoRedo = showFullscreenUndoRedo
        val showActionButtons = hasSelection || showFullScreenToggle || showSettingsButton ||
            onToggleWoodTexturePanel != null || onToggleLightingPanel != null ||
            onToggleAssemblyGuide != null || onToggleAiAssist != null
        val hasQuickActions = showActionButtons
        val hasActionsRow = hasContextualSubTools || hasQuickActions

        val actionsItemsContent: @Composable () -> Unit = {
            if (hasIsolateSubTools) {
                SubToolVarietyChip(
                    selected = isolateMode == IsolateMode.GHOST_OTHERS,
                    icon = Icons.Default.BlurOn,
                    label = stringResource(R.string.isolate_mode_ghost),
                    onClick = { onSelectIsolateMode(IsolateMode.GHOST_OTHERS) },
                    testTagName = "isolate_chip_ghost"
                )
                SubToolVarietyChip(
                    selected = isolateMode == IsolateMode.HIDE_OTHERS,
                    icon = Icons.Default.VisibilityOff,
                    label = stringResource(R.string.isolate_mode_hide),
                    onClick = { onSelectIsolateMode(IsolateMode.HIDE_OTHERS) },
                    testTagName = "isolate_chip_hide"
                )
                SubToolVarietyChip(
                    selected = isolateScope == IsolateScope.SELECTED_ONLY,
                    icon = Icons.Default.CropFree,
                    label = stringResource(R.string.isolate_scope_selected),
                    onClick = { onSelectIsolateScope(IsolateScope.SELECTED_ONLY) },
                    testTagName = "isolate_scope_selected_chip"
                )
                SubToolVarietyChip(
                    selected = isolateScope == IsolateScope.SELECTED_AND_CONNECTED,
                    icon = Icons.Default.Hub,
                    label = stringResource(R.string.isolate_scope_connected),
                    onClick = { onSelectIsolateScope(IsolateScope.SELECTED_AND_CONNECTED) },
                    testTagName = "isolate_scope_connected_chip"
                )
                SubToolVarietyChip(
                    selected = false,
                    icon = Icons.Default.Close,
                    label = stringResource(R.string.isolate_exit),
                    onClick = { onSelectIsolateMode(IsolateMode.OFF) },
                    testTagName = "isolate_exit_chip"
                )
            } else if (hasGizmoSubTools) {
                listOf(
                    Triple(GizmoToolMode.ALL_IN_ONE, Icons.Default.Transform, R.string.gizmo_tool_all_in_one),
                    Triple(GizmoToolMode.MOVE_ONLY, Icons.Default.ControlCamera, R.string.gizmo_tool_move_only),
                    Triple(GizmoToolMode.ROTATE_ONLY, Icons.Default.RotateRight, R.string.gizmo_tool_rotate_only),
                    Triple(GizmoToolMode.SCALE_ONLY, Icons.Default.AspectRatio, R.string.gizmo_tool_scale_only)
                ).forEach { (mode, icon, labelRes) ->
                    val isSelectedMode = viewerState.viewerGizmoToolMode == mode
                    val subTag = when (mode) {
                        GizmoToolMode.ALL_IN_ONE -> "gizmo_submenu_all_in_one"
                        GizmoToolMode.MOVE_ONLY -> "gizmo_submenu_move_only"
                        GizmoToolMode.ROTATE_ONLY -> "gizmo_submenu_rotate_only"
                        GizmoToolMode.SCALE_ONLY -> "gizmo_submenu_scale_only"
                    }
                    SubToolVarietyChip(
                        selected = isSelectedMode,
                        icon = icon,
                        label = stringResource(labelRes),
                        onClick = { onSelectGizmoToolMode(mode) },
                        testTagName = subTag
                    )
                }
            } else if (hasMultiSelectSubTools) {
                if (isGroupMulti) {
                    AlignDistributeToolbarButton(
                        selectedCount = effectiveSelectedIds.size,
                        onAlign = onAlignSelectedParts,
                        onDistribute = onDistributeSelectedParts
                    )
                }
                if (selectionState.isMultiSelectMode) {
                    SubToolVarietyChip(
                        selected = isAdditiveMarquee,
                        icon = Icons.Default.LibraryAdd,
                        label = stringResource(R.string.multi_select_add_mode),
                        onClick = onToggleAdditiveMarquee,
                        testTagName = "viewer_marquee_add_btn"
                    )
                }
                if (design.parts.size > 1) {
                    SubToolVarietyChip(
                        selected = false,
                        icon = Icons.Default.SelectAll,
                        label = stringResource(R.string.select_all_parts),
                        onClick = onSelectAllParts,
                        testTagName = "viewer_select_all_btn"
                    )
                }
                if (hasSelection) {
                    SubToolVarietyChip(
                        selected = false,
                        icon = Icons.Default.Clear,
                        label = stringResource(R.string.clear_selection),
                        onClick = onClearSelection,
                        testTagName = "viewer_clear_sel_btn"
                    )
                }
            }

            if (hasContextualSubTools && hasQuickActions) {
                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .height(20.dp),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
            }

            if (hasSelection) {
                val dupLabel = stringResource(
                    if (isGroupMulti) R.string.group_duplicate else R.string.action_duplicate
                )
                ViewerTooltipIconButton(
                    onClick = onDuplicateSelection,
                    icon = Icons.Default.ContentCopy,
                    contentDescription = dupLabel,
                    tooltipText = dupLabel,
                    enabled = true,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTagName = "viewer_duplicate_part_btn"
                )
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
            if (onToggleWoodTexturePanel != null) {
                ViewerTooltipIconToggleButton(
                    checked = isWoodTexturePanelOpen,
                    onCheckedChange = { onToggleWoodTexturePanel() },
                    icon = Icons.Default.Texture,
                    contentDescription = stringResource(R.string.tooltip_wood_texture),
                    tooltipText = stringResource(R.string.tooltip_wood_texture),
                    testTagName = "viewer_wood_texture_btn"
                )
            }
            if (onToggleLightingPanel != null) {
                ViewerTooltipIconToggleButton(
                    checked = isLightingPanelOpen,
                    onCheckedChange = { onToggleLightingPanel() },
                    icon = Icons.Default.WbSunny,
                    contentDescription = stringResource(R.string.tooltip_lighting),
                    tooltipText = stringResource(R.string.tooltip_lighting),
                    testTagName = "viewer_lighting_btn"
                )
            }
            if (onToggleAssemblyGuide != null) {
                ViewerTooltipIconToggleButton(
                    checked = isAssemblyGuideOpen,
                    onCheckedChange = { onToggleAssemblyGuide() },
                    icon = Icons.Default.FormatListNumbered,
                    contentDescription = stringResource(R.string.assembly_guide_title),
                    tooltipText = stringResource(R.string.assembly_guide_title),
                    testTagName = "viewer_assembly_guide_btn"
                )
            }
            if (onToggleAiAssist != null) {
                ViewerTooltipIconToggleButton(
                    checked = isAiAssistOpen,
                    onCheckedChange = { onToggleAiAssist() },
                    icon = Icons.Default.AutoAwesome,
                    contentDescription = stringResource(R.string.tooltip_ai_assist),
                    tooltipText = stringResource(R.string.tooltip_ai_assist),
                    testTagName = "viewer_ai_assist_btn"
                )
            }
            if (showSettingsButton) {
                ViewerTooltipIconButton(
                    onClick = onOpenViewerSettings,
                    icon = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.viewer_settings_btn),
                    tooltipText = stringResource(R.string.tooltip_settings),
                    testTagName = "viewer_settings_btn"
                )
            }
        }
        val actionsContent: @Composable (embeddedInUnifiedTray: Boolean) -> Unit = { embeddedInUnifiedTray ->
            if (embeddedInUnifiedTray) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viewer_excluded_actions_pill")
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(subTrayScrollState)
                                .widthIn(min = maxWidth)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            actionsItemsContent()
                        }
                    }

                    if (subTrayScrollState.canScrollBackward) {
                        TrayScrollArrowButton(
                            icon = Icons.Default.ChevronLeft,
                            contentDescription = stringResource(R.string.scroll_tray_left),
                            surfaceColor = traySurfaceColor,
                            testTagName = "sub_tray_scroll_left_indicator",
                            onClick = {
                                trayScope.launch {
                                    subTrayScrollState.animateScrollTo((subTrayScrollState.value - 220).coerceAtLeast(0))
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 3.dp)
                        )
                    }

                    if (subTrayScrollState.canScrollForward) {
                        TrayScrollArrowButton(
                            icon = Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.scroll_tray_right),
                            surfaceColor = traySurfaceColor,
                            testTagName = "sub_tray_scroll_right_indicator",
                            onClick = {
                                trayScope.launch {
                                    subTrayScrollState.animateScrollTo((subTrayScrollState.value + 220).coerceAtMost(subTrayScrollState.maxValue))
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 3.dp)
                        )
                    }
                }
            } else {
                val actionsPillShape = RoundedCornerShape(18.dp)
                Surface(
                    color = Color.Transparent,
                    shape = actionsPillShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .glassLiveBackdrop(shape = actionsPillShape, variant = GlassVariant.OVERLAY, elevationOverride = 5.dp)
                        .testTag("viewer_excluded_actions_pill")
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(subTrayScrollState)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            actionsItemsContent()
                        }

                        if (subTrayScrollState.canScrollBackward) {
                            TrayScrollArrowButton(
                                icon = Icons.Default.ChevronLeft,
                                contentDescription = stringResource(R.string.scroll_tray_left),
                                surfaceColor = traySurfaceColor,
                                testTagName = "sub_tray_scroll_left_indicator",
                                onClick = {
                                    trayScope.launch {
                                        subTrayScrollState.animateScrollTo((subTrayScrollState.value - 220).coerceAtLeast(0))
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 2.dp)
                            )
                        }

                        if (subTrayScrollState.canScrollForward) {
                            TrayScrollArrowButton(
                                icon = Icons.Default.ChevronRight,
                                contentDescription = stringResource(R.string.scroll_tray_right),
                                surfaceColor = traySurfaceColor,
                                testTagName = "sub_tray_scroll_right_indicator",
                                onClick = {
                                    trayScope.launch {
                                        subTrayScrollState.animateScrollTo((subTrayScrollState.value + 220).coerceAtMost(subTrayScrollState.maxValue))
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        val showDimChip = isGroupMulti || selectedPart != null || viewerState.showDimensions
        val dimensionChipContent: @Composable () -> Unit = {
            if (showDimChip) {
                val dimText = if (isGroupMulti) {
                    val grpParts = remember(design.parts, effectiveSelectedIds) {
                        design.parts.filter { it.id in effectiveSelectedIds }
                    }
                    val gb = remember(grpParts) {
                        com.bilal.woodworks.domain.templates.FreeDesignEngine.computeGroupBoundingBoxMm(grpParts)
                    }
                    if (gb != null) {
                        val (_, dims) = gb
                        val wStr = UnitConverter.format(dims.widthX, activeUnit)
                        val hStr = UnitConverter.format(dims.heightY, activeUnit)
                        val dStr = UnitConverter.format(dims.depthZ, activeUnit)
                        "$wStr × $hStr × $dStr"
                    } else {
                        stringResource(R.string.multi_selected_count, effectiveSelectedIds.size)
                    }
                } else if (selectedPart != null) {
                    val lStr = UnitConverter.format(selectedPart.lengthMm, activeUnit)
                    val wStr = UnitConverter.format(selectedPart.widthMm, activeUnit)
                    val tStr = UnitConverter.format(selectedPart.thicknessMm, activeUnit)
                    "$lStr × $wStr × $tStr"
                } else {
                    val wLabel = UnitConverter.format(design.spec.overallWidthMm, activeUnit)
                    val hLabel = UnitConverter.format(design.spec.overallHeightMm, activeUnit)
                    val dLabel = UnitConverter.format(design.spec.overallDepthMm, activeUnit)
                    "$wLabel × $hLabel × $dLabel"
                }
                val context = LocalContext.current
                val copiedToastText = stringResource(R.string.dimensions_copied_toast, dimText)
                val dimChipShape = RoundedCornerShape(50)
                val dimAccent = if (selectedPart != null) MaterialTheme.colorScheme.primary else null
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.widthIn(max = 260.dp)
                ) {
                    Surface(
                        color = Color.Transparent,
                        shape = dimChipShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier
                            .glassLiveBackdrop(
                                shape = dimChipShape,
                                variant = GlassVariant.OVERLAY,
                                accentColor = dimAccent,
                                elevationOverride = 4.dp
                            )
                            .clip(dimChipShape)
                            .clickable(onClick = onToggleModifierSheet)
                            .testTag("viewer_editable_dimension_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 26.dp, top = 4.dp, bottom = 4.dp),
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
                    // Keep visual pill compact (~30dp) while preserving a full 48dp accessible copy target
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(28.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset(x = 8.dp)
                                .requiredSize(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cb?.setPrimaryClip(ClipData.newPlainText("dimensions", dimText))
                                    Toast.makeText(context, copiedToastText, Toast.LENGTH_SHORT).show()
                                }
                                .testTag("viewer_copy_dimension_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.copy_dimensions_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .offset(x = (-8).dp)
                                    .size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        val extraStatusChipsContent: @Composable () -> Unit = {
            if (selectionState.isMultiSelectMode || isGroupMulti) {
                val hudShape = RoundedCornerShape(50)
                Surface(
                    color = Color.Transparent,
                    shape = hudShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .glassLiveBackdrop(
                            shape = hudShape,
                            variant = GlassVariant.OVERLAY,
                            accentColor = MaterialTheme.colorScheme.primary,
                            elevationOverride = 4.dp
                        )
                        .testTag("viewer_multiselect_hud")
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
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Setup Joints pill when single chool part or multiple parts are selected
            if (isGroupMulti || selectedPart != null) {
                val shouldShowJoineryPill = if (isGroupMulti) {
                    true
                } else {
                    val isCustomSpec = design.spec is com.bilal.woodworks.domain.model.ProductSpec.CustomSpec
                    val breakdown = remember(
                        design.parts,
                        design.choolJointAssignments,
                        isCustomSpec,
                        selectedPart?.id,
                        joineryState.joineryConnectMode,
                        joineryState.defaultJointType,
                        joineryState.jointContactToleranceMm
                    ) {
                        val sp = selectedPart ?: return@remember null
                        FrameJoineryEngine.computePartBreakdown(
                            part = sp,
                            joints = FrameJoineryEngine.extractFrameJoints(
                                design,
                                joineryState.joineryConnectMode,
                                joineryState.defaultJointType,
                                joineryState.jointContactToleranceMm.toDouble()
                            )
                        )
                    }
                    (breakdown?.totalChoolLengthMm ?: 0.0) > 0.5
                }
                if (shouldShowJoineryPill) {
                    val inspectShape = RoundedCornerShape(50)
                    Surface(
                        color = Color.Transparent,
                        shape = inspectShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier
                            .glassLiveBackdrop(
                                shape = inspectShape,
                                variant = GlassVariant.OVERLAY,
                                accentColor = MaterialTheme.colorScheme.primary,
                                elevationOverride = 4.dp
                            )
                            .clip(inspectShape)
                            .clickable(onClick = { onOpenJoinerySetup?.invoke() ?: onToggleModifierSheet() })
                            .testTag("selected_part_inspection_card")
                    ) {
                        Text(
                            text = stringResource(R.string.setup_joints_pill),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        LaunchedEffect(topSubTrayHeightDp) {
            onTrayHeightChanged(topSubTrayHeightDp)
        }

        val undoRedoPillContent: @Composable () -> Unit = {
            if (showUndoRedo) {
                val pillShape = RoundedCornerShape(50)
                val undoTint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
                val redoTint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
                Surface(
                    color = Color.Transparent,
                    shape = pillShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .glassLiveBackdrop(
                            shape = pillShape,
                            variant = GlassVariant.OVERLAY,
                            elevationOverride = 4.dp
                        )
                        .testTag("viewer_undo_redo_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(26.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(width = 36.dp, height = 26.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset(x = (-6).dp)
                                    .requiredSize(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canUndo, onClick = onUndo)
                                    .testTag("fullscreen_undo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = stringResource(R.string.action_undo),
                                    tint = undoTint,
                                    modifier = Modifier
                                        .offset(x = 6.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                        VerticalDivider(
                            modifier = Modifier.height(14.dp),
                            thickness = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(width = 36.dp, height = 26.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset(x = 6.dp)
                                    .requiredSize(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canRedo, onClick = onRedo)
                                    .testTag("fullscreen_redo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = stringResource(R.string.action_redo),
                                    tint = redoTint,
                                    modifier = Modifier
                                        .offset(x = (-6).dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ALWAYS TOP SUB-TRAY: full-width glass bar housing contextual sub-tools & quick actions,
        // with a flush attached hide/show tab right underneath its center edge.
        val statusColStartPad by animateDpAsState(
            targetValue = if (isTrayExpanded) 112.dp else 34.dp,
            animationSpec = ExpressiveMotion.spatialSpring(),
            label = "statusColStartPad"
        )
        val topSubTrayShape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
        val subTrayHandleShape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
        val subTrayTabHeight = 18.dp

        if (hasActionsRow) {
            LaunchedEffect(isSubTrayExpanded, topSubTrayBarHeightDp) {
                topSubTrayHeightDp = if (isSubTrayExpanded) topSubTrayBarHeightDp + subTrayTabHeight else subTrayTabHeight
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = isSubTrayExpanded,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = ExpressiveMotion.spatialSpring()
                    ) + fadeIn(animationSpec = ExpressiveMotion.effectsSpring()),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = ExpressiveMotion.spatialSpring()
                    ) + fadeOut(animationSpec = ExpressiveMotion.effectsSpring())
                ) {
                    Surface(
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = topSubTrayShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                topSubTrayBarHeightDp = with(density) { size.height.toDp() }
                            }
                            .glassLiveBackdrop(shape = topSubTrayShape, variant = GlassVariant.OVERLAY)
                            .testTag("viewer_excluded_actions_row")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            actionsContent(true)
                        }
                    }
                }

                // Attached flush hide/show tab (^ when shown, v when hidden) riding with the sub-tray edge
                var subDragAccY by remember { mutableFloatStateOf(0f) }
                val subToggleDesc = stringResource(R.string.tray_toggle_subtray_cd)
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .width(52.dp)
                        .height(subTrayTabHeight)
                ) {
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .wrapContentSize(align = Alignment.TopCenter, unbounded = true)
                            .size(width = 64.dp, height = 48.dp)
                            .pointerInput(isSubTrayExpanded) {
                                detectVerticalDragGestures(
                                    onDragStart = { subDragAccY = 0f },
                                    onDragEnd = {
                                        if (subDragAccY < -20f) {
                                            isSubTrayExpanded = false
                                        } else if (subDragAccY > 20f) {
                                            isSubTrayExpanded = true
                                        }
                                        subDragAccY = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount -> subDragAccY += dragAmount }
                                )
                            }
                            .clip(subTrayHandleShape)
                            .clickable { isSubTrayExpanded = !isSubTrayExpanded }
                            .semantics { contentDescription = subToggleDesc }
                            .testTag("viewer_sub_tray_toggle")
                    ) {
                        Surface(
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = subTrayHandleShape,
                            modifier = Modifier
                                .width(52.dp)
                                .height(subTrayTabHeight)
                                .glassLiveBackdrop(
                                    shape = subTrayHandleShape,
                                    variant = GlassVariant.OVERLAY,
                                    elevationOverride = 5.dp
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                if (isSubTrayExpanded) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .width(30.dp)
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    )
                                }
                                Icon(
                                    imageVector = if (isSubTrayExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = if (isSubTrayExpanded) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LaunchedEffect(Unit) {
                topSubTrayBarHeightDp = 0.dp
                topSubTrayHeightDp = 0.dp
            }
        }

        // Compact status + Undo/Redo header positioned flush left directly ABOVE the Left Side Tool Picker Rail
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    statusBelowTrayHeightDp = with(density) { size.height.toDp() }
                }
                .padding(start = 8.dp, end = 122.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                undoRedoPillContent()
                ActiveToolStatusPill(selectionState = selectionState)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dimensionChipContent()
                extraStatusChipsContent()
            }
        }

        // 3. COLLAPSIBLE EXPLODED SLIDER
        AnimatedVisibility(
            visible = isExplodedSliderExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val sliderShape = RoundedCornerShape(18.dp)
            Surface(
                color = Color.Transparent,
                shape = sliderShape,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = statusColStartPad,
                        end = 8.dp,
                        top = 2.dp,
                        bottom = 2.dp
                    )
                    .glassLiveBackdrop(shape = sliderShape, variant = GlassVariant.OVERLAY, elevationOverride = 5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.exploded_view), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    Slider(value = viewerState.explodedFactor, onValueChange = onExplodedChange, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // ALWAYS-LEFT Scrollable Tool Picker Rail (placed cleanly underneath Undo/Redo, drawn last so it stays on top)
    LeftSideToolPickerRail(
        tools = toolEntries,
        isExpanded = isTrayExpanded,
        onExpandedChange = { isTrayExpanded = it },
        topPadding = railTopPadding
    )
}

@Composable
private fun TrayScrollArrowButton(
    icon: ImageVector,
    contentDescription: String,
    surfaceColor: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep visual arrow compact (24dp) with zero gradient behind it, while preserving a 48dp touch target
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .requiredSize(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(testTagName)
        ) {
            Surface(
                shape = CircleShape,
                color = surfaceColor.copy(alpha = 0.96f),
                shadowElevation = 2.dp,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayGroupDivider(isVertical: Boolean) {
    if (isVertical) {
        HorizontalDivider(
            modifier = Modifier
                .width(24.dp)
                .padding(vertical = 2.dp),
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    } else {
        VerticalDivider(
            modifier = Modifier
                .height(22.dp)
                .padding(horizontal = 2.dp),
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun SubToolVarietyChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTagName: String
) {
    val chipShape = RoundedCornerShape(14.dp)
    val glass = LocalGlassStyle.current
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.86f)
    }
    val fgColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(chipShape)
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Surface(
            shape = chipShape,
            color = bgColor,
            border = if (selected) {
                BorderStroke(1.2.dp, MaterialTheme.colorScheme.primaryContainer)
            } else {
                BorderStroke(0.85.dp, glass.outerContrastBorderColor)
            },
            tonalElevation = 0.dp,
            shadowElevation = if (selected) 2.dp else 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ViewerTrayToolItems(
    selectionState: SelectionState,
    viewerState: ViewerState,
    isOrbitActive: Boolean,
    isAnyGizmoToolActive: Boolean,
    activeGizmoIcon: ImageVector,
    activeGizmoLabel: String,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    hasSelection: Boolean,
    isHardwareDrawerOpen: Boolean,
    isExplodedSliderExpanded: Boolean,
    onExplodedSliderExpandedChange: (Boolean) -> Unit,
    isVertical: Boolean,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onToggleTransformGizmoMode: () -> Unit,
    onToggleEdgeEditMode: () -> Unit,
    onToggleTapeMeasureMode: () -> Unit,
    onToggleWireframeMode: () -> Unit,
    onToggleDoorsOpen: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSmartGuides: () -> Unit,
    onToggleDimensions: () -> Unit,
    onToggleHardwareDrawer: () -> Unit,
    onZoomSelectedPart: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onOpenArView: (() -> Unit)? = null,
    isolateMode: IsolateMode = IsolateMode.OFF,
    onCycleIsolateMode: () -> Unit = {}
) {
    // 1. Navigate & Select
    ViewerTooltipIconToggleButton(
        checked = isOrbitActive,
        onCheckedChange = { onSelectOrbitTool() },
        icon = Icons.Default.Cached,
        contentDescription = stringResource(R.string.tool_orbit_cam),
        tooltipText = stringResource(R.string.tooltip_orbit_cam),
        testTagName = "tray_orbit_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = selectionState.isPanMode,
        onCheckedChange = { onTogglePanMode() },
        icon = Icons.Default.PanTool,
        contentDescription = stringResource(R.string.tool_pan),
        tooltipText = stringResource(R.string.tooltip_pan),
        testTagName = "top_pan_btn"
    )
    Box {
        ViewerTooltipIconToggleButton(
            checked = selectionState.isMultiSelectMode,
            onCheckedChange = { onToggleMultiSelectMode() },
            icon = Icons.Default.SelectAll,
            contentDescription = stringResource(R.string.tool_multi_select),
            tooltipText = stringResource(R.string.tooltip_multi_select),
            testTagName = "viewer_multiselect_btn"
        )
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = null,
            tint = if (selectionState.isMultiSelectMode) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 5.dp)
                .size(11.dp)
        )
    }
    if (hasSelection) {
        ViewerTooltipIconButton(
            onClick = onZoomSelectedPart,
            icon = Icons.Default.CenterFocusStrong,
            contentDescription = stringResource(R.string.zoom_selected_part),
            testTagName = "zoom_part_btn"
        )
    }

    TrayGroupDivider(isVertical = isVertical)

    // 2. Transform & Measure
    Box {
        ViewerTooltipIconToggleButton(
            checked = isAnyGizmoToolActive,
            onCheckedChange = { onToggleTransformGizmoMode() },
            icon = activeGizmoIcon,
            contentDescription = activeGizmoLabel,
            tooltipText = activeGizmoLabel,
            testTagName = "viewer_universal_gizmo_btn"
        )
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = null,
            tint = if (isAnyGizmoToolActive) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 5.dp)
                .size(11.dp)
        )
    }
    ViewerTooltipIconToggleButton(
        checked = selectionState.isEdgeEditMode,
        onCheckedChange = { onToggleEdgeEditMode() },
        icon = Icons.Default.OpenInFull,
        contentDescription = stringResource(R.string.tool_resizer),
        tooltipText = stringResource(R.string.tooltip_resizer),
        testTagName = "tray_resizer_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = selectionState.isTapeMeasureMode,
        onCheckedChange = { onToggleTapeMeasureMode() },
        icon = Icons.Default.SquareFoot,
        contentDescription = stringResource(R.string.tool_tape_measure),
        tooltipText = stringResource(R.string.tooltip_tape_measure),
        testTagName = "tray_tape_measure_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = viewerState.viewerSmartGuidesEnabled,
        onCheckedChange = { onToggleSmartGuides() },
        icon = Icons.Default.AlignHorizontalCenter,
        contentDescription = stringResource(R.string.smart_guides_short),
        tooltipText = stringResource(R.string.smart_guides_toggle),
        testTagName = "tray_smart_guides_btn"
    )

    TrayGroupDivider(isVertical = isVertical)

    // 3. View & Display
    ViewerTooltipIconToggleButton(
        checked = viewerState.isWireframeMode,
        onCheckedChange = { onToggleWireframeMode() },
        icon = Icons.Default.ViewInAr,
        contentDescription = stringResource(R.string.toggle_wireframe),
        testTagName = "toggle_wireframe_btn"
    )
    if (hasDoors || hasDrawers) {
        val doorDesc = stringResource(
            if (hasDoors && viewerState.doorsOpen) R.string.toggle_doors_close
            else if (hasDoors) R.string.toggle_doors_open
            else if (viewerState.doorsOpen) R.string.toggle_drawers_close
            else R.string.toggle_drawers_open
        )
        ViewerTooltipIconToggleButton(
            checked = viewerState.doorsOpen,
            onCheckedChange = { onToggleDoorsOpen() },
            icon = Icons.Default.MeetingRoom,
            contentDescription = doorDesc,
            testTagName = "tray_doors_toggle_btn"
        )
    }
    ViewerTooltipIconToggleButton(
        checked = viewerState.viewerShowGrid,
        onCheckedChange = { onToggleGrid() },
        icon = Icons.Default.GridOn,
        contentDescription = stringResource(R.string.viewer_grid_short),
        testTagName = "tray_grid_toggle_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = viewerState.showDimensions,
        onCheckedChange = { onToggleDimensions() },
        icon = Icons.Default.Straighten,
        contentDescription = stringResource(R.string.toggle_dimensions),
        testTagName = "tray_dimensions_toggle_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = isExplodedSliderExpanded || viewerState.explodedFactor > 0.01f,
        onCheckedChange = { onExplodedSliderExpandedChange(!isExplodedSliderExpanded) },
        icon = Icons.Default.Layers,
        contentDescription = stringResource(R.string.exploded_view),
        testTagName = "tray_exploded_btn"
    )
    if (hasSelection || isolateMode != IsolateMode.OFF) {
        val isIsolateActive = isolateMode != IsolateMode.OFF
        Box {
            ViewerTooltipIconToggleButton(
                checked = isIsolateActive,
                onCheckedChange = { onCycleIsolateMode() },
                icon = Icons.Default.FilterCenterFocus,
                contentDescription = stringResource(R.string.tool_isolate),
                tooltipText = stringResource(R.string.tool_isolate),
                testTagName = "tray_isolate_btn"
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isIsolateActive) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 5.dp)
                    .size(11.dp)
            )
        }
    }

    TrayGroupDivider(isVertical = isVertical)

    // 4. Inspect & Output
    ViewerTooltipIconToggleButton(
        checked = isHardwareDrawerOpen,
        onCheckedChange = { onToggleHardwareDrawer() },
        icon = Icons.Default.Build,
        contentDescription = stringResource(R.string.hardware_catalog_title),
        tooltipText = stringResource(R.string.tooltip_hardware_catalog),
        testTagName = "viewer_hardware_library_btn"
    )
    ViewerTooltipIconButton(
        onClick = onCaptureSnapshot,
        icon = Icons.Default.CameraAlt,
        contentDescription = stringResource(R.string.capture_snapshot),
        testTagName = "tray_snapshot_btn"
    )
    if (onOpenArView != null) {
        ViewerTooltipIconButton(
            onClick = onOpenArView,
            icon = Icons.Default.ViewInAr,
            contentDescription = stringResource(R.string.ar_view_in_ar),
            tooltipText = stringResource(R.string.ar_view_in_ar_tooltip),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.primary,
            testTagName = "tray_view_in_ar_btn"
        )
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
        shape = RoundedCornerShape(18.dp),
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

/**
 * Compact upward chevron ("^") pill anchored at bottom-center when one or more parts are selected,
 * replacing auto-opening bottom sheets so the user expands the Modifier Sheet on demand.
 */
@Composable
fun BoxScope.SelectionModifierUpArrowPill(
    selectedCount: Int,
    partName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when {
        selectedCount > 1 -> stringResource(R.string.multi_selected_count, selectedCount)
        !partName.isNullOrBlank() -> partName
        else -> stringResource(R.string.open_modifier_handle_label)
    }
    val handleShape = RoundedCornerShape(22.dp)
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = handleShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 12.dp)
            .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
            .glassLiveBackdrop(
                shape = handleShape,
                variant = GlassVariant.OVERLAY,
                borderWidth = 1.2.dp,
                accentColor = MaterialTheme.colorScheme.primary
            )
            .testTag("modifier_sheet_up_arrow")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = stringResource(R.string.open_modifier_sheet_desc),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
        }
    }
}
