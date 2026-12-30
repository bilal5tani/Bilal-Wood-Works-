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

    if (isLandscapeLeftTray) {
        // LANDSCAPE: Collapsible vertical left-edge tool sheet with pull-tab handle
        val leftTrayShape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(vertical = 6.dp)
        ) {
            AnimatedVisibility(
                visible = isTrayExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                ) + fadeOut()
            ) {
                Surface(
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = leftTrayShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .width(52.dp)
                        .glassLiveBackdrop(shape = leftTrayShape, variant = GlassVariant.OVERLAY)
                        .testTag("viewer_top_tools_tray")
                ) {
                    Box(contentAlignment = Alignment.TopCenter) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(trayScrollState)
                                .padding(horizontal = 2.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            trayToolsContent()
                        }

                        if (trayScrollState.canScrollBackward) {
                            TrayScrollArrowButton(
                                icon = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.scroll_tray_up),
                                surfaceColor = traySurfaceColor,
                                testTagName = "tray_scroll_up_indicator",
                                onClick = {
                                    trayScope.launch {
                                        trayScrollState.animateScrollTo((trayScrollState.value - 240).coerceAtLeast(0))
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 3.dp)
                            )
                        }

                        if (trayScrollState.canScrollForward) {
                            TrayScrollArrowButton(
                                icon = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.scroll_tray_down),
                                surfaceColor = traySurfaceColor,
                                testTagName = "tray_scroll_down_indicator",
                                onClick = {
                                    trayScope.launch {
                                        trayScrollState.animateScrollTo((trayScrollState.value + 240).coerceAtMost(trayScrollState.maxValue))
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }

            // Landscape left-edge pull-tab handle (tap or drag horizontally to hide/unhide)
            val leftHandleShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
            var dragAccX by remember { mutableFloatStateOf(0f) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .minimumInteractiveComponentSize()
                    .pointerInput(isTrayExpanded) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccX = 0f },
                            onDragEnd = {
                                if (dragAccX < -24f) isTrayExpanded = false
                                else if (dragAccX > 24f) isTrayExpanded = true
                                dragAccX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> dragAccX += dragAmount }
                        )
                    }
                    .clip(leftHandleShape)
                    .clickable { isTrayExpanded = !isTrayExpanded }
                    .testTag("viewer_main_tray_toggle")
            ) {
                Surface(
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = leftHandleShape,
                    modifier = Modifier
                        .glassLiveBackdrop(shape = leftHandleShape, variant = GlassVariant.OVERLAY, elevationOverride = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isTrayExpanded) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                        contentDescription = stringResource(
                            if (isTrayExpanded) R.string.tray_hide_main_tools else R.string.tray_show_main_tools
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp).size(18.dp)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
    ) {
        // 1. PORTRAIT MAIN TOOLS SCROLLABLE ROW (embedded inside unified tray below)
        val mainToolsRowContent: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(trayScrollState)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    trayToolsContent()
                }

                if (trayScrollState.canScrollBackward) {
                    TrayScrollArrowButton(
                        icon = Icons.Default.ChevronLeft,
                        contentDescription = stringResource(R.string.scroll_tray_left),
                        surfaceColor = traySurfaceColor,
                        testTagName = "tray_scroll_left_indicator",
                        onClick = {
                            trayScope.launch {
                                trayScrollState.animateScrollTo((trayScrollState.value - 240).coerceAtLeast(0))
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 3.dp)
                    )
                }

                if (trayScrollState.canScrollForward) {
                    TrayScrollArrowButton(
                        icon = Icons.Default.ChevronRight,
                        contentDescription = stringResource(R.string.scroll_tray_right),
                        surfaceColor = traySurfaceColor,
                        testTagName = "tray_scroll_right_indicator",
                        onClick = {
                            trayScope.launch {
                                trayScrollState.animateScrollTo((trayScrollState.value + 240).coerceAtMost(trayScrollState.maxValue))
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 3.dp)
                    )
                }
            }
        }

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

        LaunchedEffect(isLandscapeLeftTray, hasActionsRow, isTrayExpanded) {
            if (isLandscapeLeftTray && (!hasActionsRow || !isTrayExpanded)) {
                onTrayHeightChanged(0.dp)
            }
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

        if (isLandscapeLeftTray) {
            // LANDSCAPE: Left = Status -> Dims -> Undo/Redo -> Scrollable Multi-Select/Inspect Row, Right = Sub-tools synced to the single left toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("viewer_excluded_actions_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    ActiveToolStatusPill(selectionState = selectionState)
                    dimensionChipContent()
                    undoRedoPillContent()
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        extraStatusChipsContent()
                    }
                }
                if (hasActionsRow) {
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .onSizeChanged { size ->
                                onTrayHeightChanged(with(density) { size.height.toDp() })
                            }
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isTrayExpanded,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                            ) + fadeOut()
                        ) {
                            actionsContent(false)
                        }
                    }
                }
            }
        } else {
            // PORTRAIT: Unified collapsible tray card when expanded; when collapsed, centered Tools pill
            // shares the top row with the left status/dims column AND the right ViewCube/Home button!
            var expandedTrayHeightDp by remember { mutableStateOf(0.dp) }
            LaunchedEffect(isTrayExpanded, expandedTrayHeightDp) {
                onTrayHeightChanged(if (isTrayExpanded) expandedTrayHeightDp else 0.dp)
            }
            val statusColTopPadding by animateDpAsState(
                targetValue = if (isTrayExpanded) expandedTrayHeightDp + 4.dp else 6.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "portraitStatusColTopPad"
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val collapsedTopRowEndPad = if (!isTrayExpanded) {
                    (maxWidth / 2f + 42.dp).coerceAtLeast(134.dp)
                } else {
                    134.dp
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isTrayExpanded,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    ) + slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                    ) + slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            val measured = with(density) { size.height.toDp() }
                            expandedTrayHeightDp = measured
                            if (isTrayExpanded) {
                                onTrayHeightChanged(measured)
                            }
                        }
                ) {
                    val topTrayShape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                    var trayDragY by remember { mutableFloatStateOf(0f) }
                    Surface(
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = topTrayShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassLiveBackdrop(shape = topTrayShape, variant = GlassVariant.OVERLAY)
                            .testTag("viewer_top_tools_tray")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            mainToolsRowContent()

                            if (hasActionsRow) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("viewer_excluded_actions_row")
                                ) {
                                    actionsContent(true)
                                }
                            }

                            // Single unified drag/tap handle to hide both main and sub tools together
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 22.dp)
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { trayDragY = 0f },
                                            onDragEnd = {
                                                if (trayDragY < -20f) isTrayExpanded = false
                                                trayDragY = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount -> trayDragY += dragAmount }
                                        )
                                    }
                                    .clickable { isTrayExpanded = false }
                                    .padding(vertical = 3.dp)
                                    .testTag("viewer_main_tray_collapse_handle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(3.5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.tray_hide_main_tools),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !isTrayExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    var pullDragY by remember { mutableFloatStateOf(0f) }
                    val pillShape = RoundedCornerShape(50)
                    // Keep pill visually aligned (~24dp tall) on the same top baseline as Active pill & Home button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.height(24.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .requiredSize(width = 96.dp, height = 48.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { pullDragY = 0f },
                                        onDragEnd = {
                                            if (pullDragY > 18f) isTrayExpanded = true
                                            pullDragY = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount -> pullDragY += dragAmount }
                                    )
                                }
                                .clip(pillShape)
                                .clickable { isTrayExpanded = true }
                                .testTag("viewer_main_tray_expand_pill")
                        ) {
                            Surface(
                                color = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = pillShape,
                                modifier = Modifier.glassLiveBackdrop(
                                    shape = pillShape,
                                    variant = GlassVariant.OVERLAY,
                                    elevationOverride = 4.dp
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                                    )
                                    Text(
                                        text = stringResource(R.string.tray_show_main_tools),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.tray_show_main_tools),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Status pill, compact Dimensions chip, and multi-select/inspect chips rise to top-left when collapsed
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = statusColTopPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Box(modifier = Modifier.padding(end = collapsedTopRowEndPad)) {
                        ActiveToolStatusPill(selectionState = selectionState)
                    }
                    Box(modifier = Modifier.padding(end = 134.dp)) {
                        dimensionChipContent()
                    }
                    undoRedoPillContent()
                    Row(
                        modifier = Modifier
                            .padding(end = 134.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        extraStatusChipsContent()
                    }
                }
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
                        start = if (isLandscapeLeftTray) 58.dp else 8.dp,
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
