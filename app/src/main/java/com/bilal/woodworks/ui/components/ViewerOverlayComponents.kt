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
import androidx.compose.ui.platform.LocalContext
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
    isLandscapeLeftTray: Boolean = false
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
        isLandscapeLeftTray = isLandscapeLeftTray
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
    isLandscapeLeftTray: Boolean = false
) {
    val effectiveSelectedIds = remember(selectionState.selectedPartIds, selectionState.selectedPartId) {
        if (selectionState.selectedPartIds.isNotEmpty()) selectionState.selectedPartIds else setOfNotNull(selectionState.selectedPartId)
    }
    val hasSelection = effectiveSelectedIds.isNotEmpty()
    val isGroupMulti = effectiveSelectedIds.size > 1
    var isExplodedSliderExpanded by remember { mutableStateOf(false) }
    var showGizmoSubMenu by remember { mutableStateOf(false) }
    var isMainTrayExpanded by rememberSaveable { mutableStateOf(true) }
    var isSubTrayExpanded by rememberSaveable { mutableStateOf(true) }
    val trayScrollState = rememberScrollState()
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
            showGizmoSubMenu = showGizmoSubMenu,
            onShowGizmoSubMenuChange = { showGizmoSubMenu = it },
            hasDoors = hasDoors,
            hasDrawers = hasDrawers,
            hasSelection = hasSelection,
            isHardwareDrawerOpen = isHardwareDrawerOpen,
            isFullScreen = isFullScreen,
            isExplodedSliderExpanded = isExplodedSliderExpanded,
            onExplodedSliderExpandedChange = { isExplodedSliderExpanded = it },
            isVertical = isLandscapeLeftTray,
            onSelectOrbitTool = onSelectOrbitTool,
            onTogglePanMode = onTogglePanMode,
            onToggleMultiSelectMode = onToggleMultiSelectMode,
            onSelectGizmoToolMode = onSelectGizmoToolMode,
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
            onOpenArView = onOpenArView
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
                visible = isMainTrayExpanded,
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
                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(topEnd = 14.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(traySurfaceColor.copy(alpha = 0.94f), Color.Transparent)
                                        )
                                    )
                                    .clickable {
                                        trayScope.launch {
                                            trayScrollState.animateScrollTo((trayScrollState.value - 240).coerceAtLeast(0))
                                        }
                                    }
                                    .testTag("tray_scroll_up_indicator")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = traySurfaceColor.copy(alpha = 0.96f),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.scroll_tray_up),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (trayScrollState.canScrollForward) {
                            Box(
                                contentAlignment = Alignment.BottomCenter,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(bottomEnd = 14.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, traySurfaceColor.copy(alpha = 0.94f))
                                        )
                                    )
                                    .clickable {
                                        trayScope.launch {
                                            trayScrollState.animateScrollTo((trayScrollState.value + 240).coerceAtMost(trayScrollState.maxValue))
                                        }
                                    }
                                    .testTag("tray_scroll_down_indicator")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = traySurfaceColor.copy(alpha = 0.96f),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .padding(bottom = 2.dp)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.scroll_tray_down),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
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
                    .pointerInput(isMainTrayExpanded) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccX = 0f },
                            onDragEnd = {
                                if (dragAccX < -24f) isMainTrayExpanded = false
                                else if (dragAccX > 24f) isMainTrayExpanded = true
                                dragAccX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> dragAccX += dragAmount }
                        )
                    }
                    .clip(leftHandleShape)
                    .clickable { isMainTrayExpanded = !isMainTrayExpanded }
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
                        imageVector = if (isMainTrayExpanded) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                        contentDescription = stringResource(
                            if (isMainTrayExpanded) R.string.tray_hide_main_tools else R.string.tray_show_main_tools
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
        if (!isLandscapeLeftTray) {
            // 1. PORTRAIT: COLLAPSIBLE TOP EMBEDDED TOOLS SHEET
            AnimatedVisibility(
                visible = isMainTrayExpanded,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                ) + slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
            ) {
                val topTrayShape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                var mainDragY by remember { mutableFloatStateOf(0f) }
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
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(36.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(bottomStart = 14.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(traySurfaceColor.copy(alpha = 0.95f), Color.Transparent)
                                            )
                                        )
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 2.dp)
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            trayScope.launch {
                                                trayScrollState.animateScrollTo((trayScrollState.value - 240).coerceAtLeast(0))
                                            }
                                        }
                                        .testTag("tray_scroll_left_indicator")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = traySurfaceColor.copy(alpha = 0.98f),
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Default.ChevronLeft,
                                                contentDescription = stringResource(R.string.scroll_tray_left),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (trayScrollState.canScrollForward) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(36.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(bottomEnd = 14.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(Color.Transparent, traySurfaceColor.copy(alpha = 0.95f))
                                            )
                                        )
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 2.dp)
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            trayScope.launch {
                                                trayScrollState.animateScrollTo((trayScrollState.value + 240).coerceAtMost(trayScrollState.maxValue))
                                            }
                                        }
                                        .testTag("tray_scroll_right_indicator")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = traySurfaceColor.copy(alpha = 0.98f),
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = stringResource(R.string.scroll_tray_right),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Sheet-style drag handle to collapse main tools tray
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 20.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { mainDragY = 0f },
                                        onDragEnd = {
                                            if (mainDragY < -20f) isMainTrayExpanded = false
                                            mainDragY = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount -> mainDragY += dragAmount }
                                    )
                                }
                                .clickable { isMainTrayExpanded = false }
                                .padding(vertical = 4.dp)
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
        }

        // 2. CONTEXTUAL ACTIONS & STATUS AREA
        val hasActionsRow = hasSelection || showFullScreenToggle || showSettingsButton || (isFullScreen && showFullscreenUndoRedo)
        val actionsContent: @Composable () -> Unit = {
            val fillSubTray = !isLandscapeLeftTray
            Row(
                modifier = if (fillSubTray) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp, if (fillSubTray) Alignment.Start else Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFullScreen && showFullscreenUndoRedo) {
                    val undoShape = RoundedCornerShape(16.dp)
                    Surface(
                        color = Color.Transparent,
                        shape = undoShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier.glassLiveBackdrop(shape = undoShape, variant = GlassVariant.OVERLAY, elevationOverride = 4.dp)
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
                                enabled = canUndo,
                                size = 32.dp,
                                iconSize = 16.dp,
                                testTagName = "fullscreen_undo_btn"
                            )
                            ViewerTooltipIconButton(
                                onClick = onRedo,
                                icon = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.action_redo),
                                enabled = canRedo,
                                size = 32.dp,
                                iconSize = 16.dp,
                                testTagName = "fullscreen_redo_btn"
                            )
                        }
                    }
                }
                if (hasSelection || showFullScreenToggle || showSettingsButton) {
                    val actionsPillShape = RoundedCornerShape(18.dp)
                    Surface(
                        color = Color.Transparent,
                        shape = actionsPillShape,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = (if (fillSubTray) Modifier.weight(1f) else Modifier)
                            .glassLiveBackdrop(shape = actionsPillShape, variant = GlassVariant.OVERLAY, elevationOverride = 5.dp)
                            .testTag("viewer_excluded_actions_pill")
                    ) {
                        BoxWithConstraints(modifier = if (fillSubTray) Modifier.fillMaxWidth() else Modifier) {
                            val rowMod = if (fillSubTray) {
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .widthIn(min = maxWidth)
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            } else {
                                Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                            }
                            Row(
                                modifier = rowMod,
                                horizontalArrangement = if (fillSubTray) {
                                    Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                } else {
                                    Arrangement.spacedBy(3.dp)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                ViewerTooltipIconToggleButton(
                                    checked = isModifierSheetOpen,
                                    onCheckedChange = { onToggleModifierSheet() },
                                    icon = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.modifier_open_btn),
                                    tooltipText = stringResource(R.string.tooltip_modifier_sheet),
                                    testTagName = "viewer_toggle_modifier_btn"
                                )
                            }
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
                Surface(
                    onClick = onToggleModifierSheet,
                    color = Color.Transparent,
                    shape = dimChipShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .defaultMinSize(minHeight = 32.dp)
                        .glassLiveBackdrop(
                            shape = dimChipShape,
                            variant = GlassVariant.OVERLAY,
                            accentColor = dimAccent,
                            elevationOverride = 4.dp
                        )
                        .testTag("viewer_editable_dimension_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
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
                        IconButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cb?.setPrimaryClip(ClipData.newPlainText("dimensions", dimText))
                                Toast.makeText(context, copiedToastText, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .testTag("viewer_copy_dimension_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.copy_dimensions_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        val extraStatusChipsContent: @Composable () -> Unit = {
            if (selectionState.isMultiSelectMode || isGroupMulti) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isGroupMulti) {
                        AlignDistributeToolbarButton(
                            selectedCount = effectiveSelectedIds.size,
                            onAlign = onAlignSelectedParts,
                            onDistribute = onDistributeSelectedParts
                        )
                    }
                    val hudShape = RoundedCornerShape(16.dp)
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
                        Row(
                            modifier = Modifier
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
                            if (selectionState.isMultiSelectMode) {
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
            }

            // Chool Inspection summary pill when single Chool part is selected
            if (!isGroupMulti && selectedPart != null) {
                val isCustomSpec = design.spec is com.bilal.woodworks.domain.model.ProductSpec.CustomSpec
                val breakdown = remember(
                    design.parts,
                    design.choolJointAssignments,
                    isCustomSpec,
                    selectedPart.id,
                    joineryState.joineryConnectMode,
                    joineryState.defaultJointType,
                    joineryState.jointContactToleranceMm
                ) {
                    FrameJoineryEngine.computePartBreakdown(
                        part = selectedPart,
                        joints = FrameJoineryEngine.extractFrameJoints(
                            design,
                            joineryState.joineryConnectMode,
                            joineryState.defaultJointType,
                            joineryState.jointContactToleranceMm.toDouble()
                        )
                    )
                }
                if (breakdown.totalChoolLengthMm > 0.5) {
                    val unit = activeUnit
                    val choolStr = UnitConverter.format(breakdown.totalChoolLengthMm, unit)
                    val clearStr = "${UnitConverter.format(breakdown.clearLengthMm, unit)} × ${UnitConverter.format(breakdown.clearWidthMm, unit)}"
                    val inspectShape = RoundedCornerShape(50)
                    Surface(
                        onClick = onToggleModifierSheet,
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
                            .testTag("selected_part_inspection_card")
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

        if (isLandscapeLeftTray) {
            // LANDSCAPE: Left = Status -> Dims -> Scrollable Multi-Select/Align Row, Right = Collapsible Sub-Tools Sheet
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        extraStatusChipsContent()
                    }
                }
                if (hasActionsRow) {
                    Column(
                        modifier = Modifier.padding(start = 6.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        AnimatedVisibility(
                            visible = isSubTrayExpanded,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                            ) + fadeOut()
                        ) {
                            actionsContent()
                        }
                        var subDragY by remember { mutableFloatStateOf(0f) }
                        val handleShape = RoundedCornerShape(50)
                        Surface(
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = handleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pointerInput(isSubTrayExpanded) {
                                    detectVerticalDragGestures(
                                        onDragStart = { subDragY = 0f },
                                        onDragEnd = {
                                            if (subDragY < -18f) isSubTrayExpanded = false
                                            else if (subDragY > 18f) isSubTrayExpanded = true
                                            subDragY = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount -> subDragY += dragAmount }
                                    )
                                }
                                .glassLiveBackdrop(shape = handleShape, variant = GlassVariant.OVERLAY, elevationOverride = 3.dp)
                                .clip(handleShape)
                                .clickable { isSubTrayExpanded = !isSubTrayExpanded }
                                .testTag("viewer_sub_tray_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!isSubTrayExpanded) {
                                    Text(
                                        text = stringResource(R.string.tray_show_sub_tools),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = if (isSubTrayExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(
                                        if (isSubTrayExpanded) R.string.tray_hide_sub_tools else R.string.tray_show_sub_tools
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // PORTRAIT: Collapsible Sub-Tools Sheet + Pull-tab Pills when collapsed + Status/Dims below
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("viewer_excluded_actions_row"),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (hasActionsRow) {
                    AnimatedVisibility(
                        visible = isSubTrayExpanded,
                        enter = expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        ) + slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
                        exit = shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
                        ) + slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
                    ) {
                        var subDragY by remember { mutableFloatStateOf(0f) }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                actionsContent()
                            }
                            // Compact drag-handle bar to collapse sub tools tray
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .widthIn(min = 96.dp)
                                    .defaultMinSize(minHeight = 20.dp)
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { subDragY = 0f },
                                            onDragEnd = {
                                                if (subDragY < -18f) isSubTrayExpanded = false
                                                subDragY = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount -> subDragY += dragAmount }
                                        )
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .clickable { isSubTrayExpanded = false }
                                    .padding(horizontal = 14.dp, vertical = 2.dp)
                                    .testTag("viewer_sub_tray_collapse_handle")
                            ) {
                                Surface(
                                    color = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.glassLiveBackdrop(
                                        shape = RoundedCornerShape(50),
                                        variant = GlassVariant.OVERLAY,
                                        elevationOverride = 2.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f))
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.tray_hide_sub_tools),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Centered pull-tab pills whenever Main or Sub tools tray is collapsed
                if (!isMainTrayExpanded || (hasActionsRow && !isSubTrayExpanded)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isMainTrayExpanded) {
                            var mainPullDragY by remember { mutableFloatStateOf(0f) }
                            val pillShape = RoundedCornerShape(50)
                            Surface(
                                color = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = pillShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { mainPullDragY = 0f },
                                            onDragEnd = {
                                                if (mainPullDragY > 18f) isMainTrayExpanded = true
                                                mainPullDragY = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount -> mainPullDragY += dragAmount }
                                        )
                                    }
                                    .glassLiveBackdrop(shape = pillShape, variant = GlassVariant.OVERLAY, elevationOverride = 4.dp)
                                    .clip(pillShape)
                                    .clickable { isMainTrayExpanded = true }
                                    .testTag("viewer_main_tray_expand_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                                    )
                                    Text(
                                        text = stringResource(R.string.tray_show_main_tools),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.tray_show_main_tools),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (hasActionsRow && !isSubTrayExpanded) {
                            var subPullDragY by remember { mutableFloatStateOf(0f) }
                            val pillShape = RoundedCornerShape(50)
                            Surface(
                                color = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = pillShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { subPullDragY = 0f },
                                            onDragEnd = {
                                                if (subPullDragY > 18f) isSubTrayExpanded = true
                                                subPullDragY = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount -> subPullDragY += dragAmount }
                                        )
                                    }
                                    .glassLiveBackdrop(shape = pillShape, variant = GlassVariant.OVERLAY, elevationOverride = 4.dp)
                                    .clip(pillShape)
                                    .clickable { isSubTrayExpanded = true }
                                    .testTag("viewer_sub_tray_expand_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.tray_show_sub_tools),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.tray_show_sub_tools),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 134.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    ActiveToolStatusPill(selectionState = selectionState)
                    dimensionChipContent()
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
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
private fun ViewerTrayToolItems(
    selectionState: SelectionState,
    viewerState: ViewerState,
    isOrbitActive: Boolean,
    isAnyGizmoToolActive: Boolean,
    activeGizmoIcon: ImageVector,
    activeGizmoLabel: String,
    showGizmoSubMenu: Boolean,
    onShowGizmoSubMenuChange: (Boolean) -> Unit,
    hasDoors: Boolean,
    hasDrawers: Boolean,
    hasSelection: Boolean,
    isHardwareDrawerOpen: Boolean,
    isFullScreen: Boolean,
    isExplodedSliderExpanded: Boolean,
    onExplodedSliderExpandedChange: (Boolean) -> Unit,
    isVertical: Boolean,
    onSelectOrbitTool: () -> Unit,
    onTogglePanMode: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onSelectGizmoToolMode: (GizmoToolMode) -> Unit,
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
    onOpenArView: (() -> Unit)? = null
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
        checked = selectionState.isPanMode,
        onCheckedChange = { onTogglePanMode() },
        icon = Icons.Default.PanTool,
        contentDescription = stringResource(R.string.tool_pan),
        tooltipText = stringResource(R.string.tooltip_pan),
        testTagName = "top_pan_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = selectionState.isMultiSelectMode,
        onCheckedChange = { onToggleMultiSelectMode() },
        icon = Icons.Default.SelectAll,
        contentDescription = stringResource(R.string.tool_multi_select),
        tooltipText = stringResource(R.string.tooltip_multi_select),
        testTagName = "viewer_multiselect_btn"
    )
    Box {
        ViewerTooltipIconToggleButton(
            checked = isAnyGizmoToolActive,
            onCheckedChange = { onShowGizmoSubMenuChange(true) },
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
        DropdownMenu(
            expanded = showGizmoSubMenu,
            onDismissRequest = { onShowGizmoSubMenuChange(false) },
            modifier = Modifier.testTag("gizmo_tool_submenu")
        ) {
            listOf(
                Triple(GizmoToolMode.ALL_IN_ONE, Icons.Default.Transform, R.string.gizmo_tool_all_in_one),
                Triple(GizmoToolMode.MOVE_ONLY, Icons.Default.ControlCamera, R.string.gizmo_tool_move_only),
                Triple(GizmoToolMode.ROTATE_ONLY, Icons.Default.RotateRight, R.string.gizmo_tool_rotate_only),
                Triple(GizmoToolMode.SCALE_ONLY, Icons.Default.AspectRatio, R.string.gizmo_tool_scale_only)
            ).forEach { (mode, icon, labelRes) ->
                val isSelectedMode = viewerState.viewerGizmoToolMode == mode
                val testTag = when (mode) {
                    GizmoToolMode.ALL_IN_ONE -> "gizmo_submenu_all_in_one"
                    GizmoToolMode.MOVE_ONLY -> "gizmo_submenu_move_only"
                    GizmoToolMode.ROTATE_ONLY -> "gizmo_submenu_rotate_only"
                    GizmoToolMode.SCALE_ONLY -> "gizmo_submenu_scale_only"
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(labelRes),
                            fontWeight = if (isSelectedMode) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelectedMode) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (isSelectedMode) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    onClick = {
                        onShowGizmoSubMenuChange(false)
                        onSelectGizmoToolMode(mode)
                    },
                    modifier = Modifier.testTag(testTag)
                )
            }
        }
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

    if (isVertical) {
        HorizontalDivider(modifier = Modifier.width(24.dp).padding(vertical = 2.dp))
    } else {
        VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 2.dp))
    }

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
        checked = viewerState.viewerSmartGuidesEnabled,
        onCheckedChange = { onToggleSmartGuides() },
        icon = Icons.Default.AlignHorizontalCenter,
        contentDescription = stringResource(R.string.smart_guides_short),
        tooltipText = stringResource(R.string.smart_guides_toggle),
        testTagName = "tray_smart_guides_btn"
    )
    ViewerTooltipIconToggleButton(
        checked = viewerState.showDimensions,
        onCheckedChange = { onToggleDimensions() },
        icon = Icons.Default.Straighten,
        contentDescription = stringResource(R.string.toggle_dimensions),
        testTagName = "tray_dimensions_toggle_btn"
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
    ViewerTooltipIconToggleButton(
        checked = isExplodedSliderExpanded || viewerState.explodedFactor > 0.01f,
        onCheckedChange = { onExplodedSliderExpandedChange(!isExplodedSliderExpanded) },
        icon = Icons.Default.Layers,
        contentDescription = stringResource(R.string.exploded_view),
        testTagName = "tray_exploded_btn"
    )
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
