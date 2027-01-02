package com.bilal.woodworks.ui.screens.studio

import com.bilal.woodworks.ui.components.ExpressiveLoadingIndicator
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LiveGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.FreePrimitiveType
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.components.ChoolJoinAssignmentDialog
import com.bilal.woodworks.ui.components.FullscreenSystemBarsEffect
import com.bilal.woodworks.ui.components.HardwareJoinerySideDrawer
import com.bilal.woodworks.ui.components.MaterialLibrarySideDrawer
import com.bilal.woodworks.ui.components.SceneView3DViewport
import com.bilal.woodworks.ui.components.SelectionModifierUpArrowPill
import com.bilal.woodworks.ui.components.TapeMeasureHudCard
import com.bilal.woodworks.ui.components.TopEmbeddedToolsTrayAndActions
import com.bilal.woodworks.ui.components.ViewerModifierBottomSheet
import com.bilal.woodworks.ui.components.ViewerSettingsBottomSheet
import com.bilal.woodworks.ui.components.ViewerTooltipWrapper
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.google.android.filament.Engine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class StudioDockTab(val labelRes: Int) {
    CREATE(R.string.tab_create),
    MODIFY(R.string.tab_modify),
    PARTS(R.string.tab_parts)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScratchStudioScreen(
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    settings: AppSettings,
    viewModel: EditorViewModel,
    engine: Engine,
    onBack: () -> Unit,
    onOpenMaterialCost: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit,
    onSaveAsTemplate: (templateName: String, category: com.bilal.woodworks.domain.model.ProductType) -> Unit = { _, _ -> },
    onOpenArView: (() -> Unit)? = null,
    onOpenClientView: (() -> Unit)? = null,
    activeWorkspaceMode: com.bilal.woodworks.feature.workspace.WorkspaceMode? = null,
    onSwitchWorkspaceMode: ((com.bilal.woodworks.feature.workspace.WorkspaceMode) -> Unit)? = null
) {
    val designSlice by viewModel.designState.collectAsStateWithLifecycle()
    val joinerySlice by viewModel.joineryState.collectAsStateWithLifecycle()
    val selectionSlice by viewModel.selectionState.collectAsStateWithLifecycle()
    val viewerSlice by viewModel.viewerState.collectAsStateWithLifecycle()
    val design = designSlice.design
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isFullScreen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(StudioDockTab.CREATE) }
    var showWoodCreateSheet by remember { mutableStateOf(false) }
    var showToolModifierSheet by remember { mutableStateOf(false) }
    var showJoinerySetupPopup by remember { mutableStateOf(false) }
    var showFullJointsWorkbench by remember { mutableStateOf(false) }
    var isolateMode by remember { mutableStateOf(com.bilal.woodworks.domain.calc.IsolateMode.OFF) }
    var isolateScope by remember { mutableStateOf(com.bilal.woodworks.domain.calc.IsolateScope.SELECTED_AND_CONNECTED) }
    LaunchedEffect(selectionSlice.selectedPartId, selectionSlice.selectedPartIds) {
        if (selectionSlice.selectedPartId == null && selectionSlice.selectedPartIds.isEmpty()) {
            isolateMode = com.bilal.woodworks.domain.calc.IsolateMode.OFF
        }
    }
    var autoAdjustNewParts by remember { mutableStateOf(true) }
    var showViewerSettingsSheet by remember { mutableStateOf(false) }
    var showLightingPanel by remember { mutableStateOf(false) }
    var showWoodTexturePanel by remember { mutableStateOf(false) }
    var showAiAssistPanel by remember { mutableStateOf(false) }
    var showAssemblyGuide by remember { mutableStateOf(false) }
    var arAvailability by remember { mutableStateOf(com.bilal.woodworks.ui.ar.ArAvailabilityStatus.CHECKING) }
    LaunchedEffect(context, onOpenArView) {
        if (onOpenArView != null) {
            arAvailability = com.bilal.woodworks.ui.ar.ArCoreSupportChecker.checkAvailability(context)
        }
    }
    val isArSupported = onOpenArView != null && (
        arAvailability == com.bilal.woodworks.ui.ar.ArAvailabilityStatus.SUPPORTED_INSTALLED ||
            arAvailability == com.bilal.woodworks.ui.ar.ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL
        )
    var assemblyStepIndex by remember(design?.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    var assemblyDisplayMode by remember(design?.id) {
        mutableStateOf(com.bilal.woodworks.ui.components.AssemblyDisplayMode.BUILD_UP)
    }
    var isAssemblyAutoPlaying by remember(design?.id) { mutableStateOf(false) }
    var pendingSnapshotBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isSnapshotSetupMode by remember { mutableStateOf(false) }
    var isCapturingSnapshot by remember { mutableStateOf(false) }
    var wasFullScreenBeforeSnapshot by remember { mutableStateOf(false) }
    var snapshotFrameConfig by remember {
        mutableStateOf(com.bilal.woodworks.ui.components.viewport.SnapshotFrameConfig())
    }
    var snapshotActiveAngle by remember {
        mutableStateOf<com.bilal.woodworks.ui.components.viewport.SnapshotAnglePreset?>(
            com.bilal.woodworks.ui.components.viewport.SnapshotAnglePreset.HERO_3_4
        )
    }
    var snapshotFitTrigger by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var snapshotZoomTrigger by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var snapshotAngleTrigger by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(settings.aiAssistEnabled) {
        if (!settings.aiAssistEnabled) showAiAssistPanel = false
    }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showMaterialLibraryDrawer by remember { mutableStateOf(false) }
    var showHardwareDrawer by remember { mutableStateOf(false) }
    fun enterSnapshotSetup() {
        wasFullScreenBeforeSnapshot = isFullScreen
        isFullScreen = true
        showToolModifierSheet = false
        showWoodCreateSheet = false
        showMaterialLibraryDrawer = false
        showHardwareDrawer = false
        showWoodTexturePanel = false
        showLightingPanel = false
        showAiAssistPanel = false
        showAssemblyGuide = false
        isAssemblyAutoPlaying = false
        isCapturingSnapshot = false
        isSnapshotSetupMode = true
        snapshotFitTrigger++
    }
    fun exitSnapshotSetup() {
        isCapturingSnapshot = false
        isSnapshotSetupMode = false
        isFullScreen = wasFullScreenBeforeSnapshot
    }
    var isAdditiveMarquee by remember { mutableStateOf(false) }
    var snapshotTrigger by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingCutPrimitive by remember { mutableStateOf<FreePrimitiveType?>(null) }

    val snapshotSavedMsg = stringResource(R.string.snapshot_saved)
    val tapeCopiedMsg = stringResource(R.string.tape_measure_copied)
    val templateSavedMsg = stringResource(R.string.save_template_success)

    BackHandler(enabled = isFullScreen || showToolModifierSheet || showWoodCreateSheet || showWoodTexturePanel || showLightingPanel || showAiAssistPanel || showAssemblyGuide) {
        when {
            showAssemblyGuide -> {
                showAssemblyGuide = false
                isAssemblyAutoPlaying = false
            }
            showAiAssistPanel -> showAiAssistPanel = false
            showWoodTexturePanel -> showWoodTexturePanel = false
            showLightingPanel -> showLightingPanel = false
            showToolModifierSheet -> showToolModifierSheet = false
            showWoodCreateSheet -> showWoodCreateSheet = false
            else -> isFullScreen = false
        }
    }

    FullscreenSystemBarsEffect(isFullScreen = isFullScreen)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                if (isFullScreen) {
                    WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                } else {
                    WindowInsets.systemBars
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Studio Bar (hidden when Fullscreen mode is active)
            if (!isFullScreen) {
            val glassBar = LocalGlassStyle.current
            val topIconColors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
            Surface(
                color = glassBar.barColor,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = glassBar.borderStroke(0.75.dp, subtle = true),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        colors = topIconColors,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("studio_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenMaterialCost)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = design?.title ?: stringResource(R.string.scratch_studio_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val costStr = designSlice.costBreakdown?.let {
                            "${settings.currencySymbol} ${it.finalTotal.roundToInt()}"
                        } ?: "${settings.currencySymbol} 0"
                        Text(
                            text = "$costStr • ${design?.parts?.size ?: 0} parts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    ViewerTooltipWrapper(tooltipText = stringResource(R.string.viewer_settings_btn)) {
                        IconButton(
                            onClick = { showViewerSettingsSheet = true },
                            colors = topIconColors,
                            modifier = Modifier.testTag("studio_settings_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.viewer_settings_btn), modifier = Modifier.size(20.dp))
                        }
                    }
                    Box {
                        ViewerTooltipWrapper(tooltipText = stringResource(R.string.menu_more_actions)) {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                colors = topIconColors,
                                modifier = Modifier.testTag("studio_more_menu_btn")
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_more_actions), modifier = Modifier.size(20.dp))
                            }
                        }
                        com.bilal.woodworks.core.ui.WorkspaceOverflowMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            activeMode = activeWorkspaceMode,
                            onSwitchMode = onSwitchWorkspaceMode,
                            isArSupported = isArSupported,
                            onCostClick = onOpenMaterialCost,
                            onCuttingClick = onOpenCuttingLayout,
                            onQuotePdfClick = onOpenQuotation,
                            onArClick = if (isArSupported) onOpenArView else null,
                            onSnapshotClick = { enterSnapshotSetup() },
                            onAssemblyClick = {
                                val next = !showAssemblyGuide
                                showAssemblyGuide = next
                                isAssemblyAutoPlaying = false
                                if (next) {
                                    assemblyStepIndex = 0
                                    showWoodTexturePanel = false
                                    showLightingPanel = false
                                    showAiAssistPanel = false
                                    showToolModifierSheet = false
                                    showWoodCreateSheet = false
                                    showMaterialLibraryDrawer = false
                                    showHardwareDrawer = false
                                }
                            },
                            onClientViewClick = onOpenClientView,
                            isAssemblyActive = showAssemblyGuide,
                            extraItems = {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.save_template_menu_item),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.BookmarkAdd,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showSaveTemplateDialog = true
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("studio_menu_save_template_item")
                                )
                            }
                        )
                    }
                    if (showSaveTemplateDialog && design != null) {
                        SaveAsTemplateDialog(
                            initialTitle = design.title,
                            initialCategory = design.templateCategory ?: com.bilal.woodworks.domain.model.ProductType.ALMARI,
                            onDismiss = { showSaveTemplateDialog = false },
                            onConfirmSave = { templateName, category ->
                                showSaveTemplateDialog = false
                                onSaveAsTemplate(templateName, category)
                                scope.launch { snackbarHostState.showSnackbar(templateSavedMsg) }
                            }
                        )
                    }
                }
            }
            }

            if (designSlice.isLoading || design == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveLoadingIndicator(size = 56.dp, contained = true)
                }
            } else {
                val customSpec = (design.spec as? ProductSpec.CustomSpec)
                    ?: ProductSpec.CustomSpec(
                        overallWidthMm = design.spec.overallWidthMm,
                        overallHeightMm = design.spec.overallHeightMm,
                        overallDepthMm = design.spec.overallDepthMm,
                        primaryThicknessMm = design.spec.primaryThicknessMm,
                        isScratchStudio = true
                    )
                val selectedPart = design.parts.firstOrNull { it.id == selectionSlice.selectedPartId }
                val effectiveSelectedIds = remember(selectionSlice.selectedPartIds, selectionSlice.selectedPartId) {
                    if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds else setOfNotNull(selectionSlice.selectedPartId)
                }
                val hasDoors = remember(design) {
                    design.parts.any {
                        it.role == PartRole.DOOR || it.role == PartRole.DOOR_STILE || it.role == PartRole.WINDOW_SHUTTER
                    }
                }
                val hasDrawers = remember(design) {
                    design.parts.any { it.role == PartRole.DRAWER_FRONT }
                }
                val density = LocalDensity.current
                var bottomOverlayHeightDp by remember { mutableStateOf(296.dp) }
                val hasAnySelection = effectiveSelectedIds.isNotEmpty()
                val effectiveReadoutBottomOffset = when {
                    showToolModifierSheet || showWoodCreateSheet -> bottomOverlayHeightDp + 10.dp
                    hasAnySelection -> 72.dp
                    else -> 20.dp
                }

                // Constant-size 3D Workspace BoxWithConstraints: detects landscape cleanly & keeps SurfaceView persistent
                val liveGlassBackdrop = remember { LiveGlassBackdropState() }
                CompositionLocalProvider(LocalGlassBackdropState provides liveGlassBackdrop) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
                    var topTrayHeightDp by remember { mutableStateOf(if (isLandscape) 50.dp else 106.dp) }
                    val dynamicViewCubeTopPadding by animateDpAsState(
                        targetValue = (topTrayHeightDp + 6.dp).coerceAtLeast(6.dp),
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.85f,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "studioViewCubeTopPad"
                    )
                    val assemblySteps = remember(design) {
                        com.bilal.woodworks.domain.calc.AssemblyGuideEngine.buildSteps(design)
                    }
                    val safeAssemblyStep = if (showAssemblyGuide && assemblySteps.isNotEmpty()) {
                        assemblySteps[assemblyStepIndex.coerceIn(0, assemblySteps.lastIndex)]
                    } else null
                    val assemblyVisibleIds = when {
                        safeAssemblyStep == null -> null
                        assemblyDisplayMode == com.bilal.woodworks.ui.components.AssemblyDisplayMode.SHOW_ALL -> null
                        assemblyDisplayMode == com.bilal.woodworks.ui.components.AssemblyDisplayMode.ISOLATE_STEP -> safeAssemblyStep.activePartIds
                        else -> safeAssemblyStep.cumulativePartIds
                    }
                    val assemblyHighlightIds = if (
                        safeAssemblyStep != null &&
                        assemblyDisplayMode != com.bilal.woodworks.ui.components.AssemblyDisplayMode.SHOW_ALL
                    ) {
                        safeAssemblyStep.activePartIds
                    } else {
                        emptySet()
                    }

                    SceneView3DViewport(
                        design = design,
                        engine = engine,
                        rates = ratesMap,
                        selectedPartId = if (isSnapshotSetupMode) null else selectionSlice.selectedPartId,
                        selectedPartIds = if (isSnapshotSetupMode) emptySet() else effectiveSelectedIds,
                        selectedCompartmentId = if (isSnapshotSetupMode) null else selectionSlice.selectedCompartmentId,
                        doorsOpen = viewerSlice.doorsOpen,
                        explodedFactor = viewerSlice.explodedFactor,
                        assemblyVisiblePartIds = assemblyVisibleIds,
                        assemblyHighlightPartIds = assemblyHighlightIds,
                        showDimensions = if (isSnapshotSetupMode) snapshotFrameConfig.showDimensions else viewerSlice.showDimensions,
                        showAllPartsDimensions = viewerSlice.showAllPartsDimensions,
                        cameraPreset = viewerSlice.cameraPreset,
                        unitSystem = designSlice.activeUnit,
                        onPartTapped = { partId ->
                            viewModel.selectPart(partId)
                        },
                        onEmptySpaceTapped = {
                            if (selectionSlice.isMultiSelectMode) {
                                viewModel.deactivateMultiSelectAndRestoreTool()
                            } else {
                                viewModel.clearSelectionKeepTool()
                            }
                            showToolModifierSheet = false
                            showMaterialLibraryDrawer = false
                            showHardwareDrawer = false
                        },
                        onPartLongPressed = { partId ->
                            viewModel.longPressSelectPart(partId)
                        },
                        onEmptySpaceLongPressed = {
                            viewModel.activateMultiSelectFromEmptyLongPress()
                            showToolModifierSheet = false
                            showMaterialLibraryDrawer = false
                            showHardwareDrawer = false
                        },
                        onSnapshotReady = { trigger -> snapshotTrigger = trigger },
                        onBitmapCaptured = { bmp ->
                            isCapturingSnapshot = false
                            if (isSnapshotSetupMode) {
                                isSnapshotSetupMode = false
                                isFullScreen = wasFullScreenBeforeSnapshot
                            }
                            pendingSnapshotBitmap = bmp
                        },
                        isFullScreen = isFullScreen,
                        isWireframeMode = viewerSlice.isWireframeMode,
                        isTransformGizmoMode = if (isSnapshotSetupMode) false else selectionSlice.isTransformGizmoMode,
                        isEdgeEditMode = if (isSnapshotSetupMode) false else selectionSlice.isEdgeEditMode,
                        isMovePartMode = if (isSnapshotSetupMode) false else selectionSlice.isMovePartMode,
                        isRotatePartMode = if (isSnapshotSetupMode) false else selectionSlice.isRotatePartMode,
                        isScalePartMode = if (isSnapshotSetupMode) false else selectionSlice.isScalePartMode,
                        isPanMode = selectionSlice.isPanMode,
                        isMultiSelectMode = if (isSnapshotSetupMode) false else selectionSlice.isMultiSelectMode,
                        isAdditiveMarquee = isAdditiveMarquee,
                        isTapeMeasureMode = if (isSnapshotSetupMode) false else selectionSlice.isTapeMeasureMode,
                        tapeMeasureAnchorA = selectionSlice.tapeMeasureAnchorA,
                        tapeMeasureActive = selectionSlice.tapeMeasureActive,
                        pinnedTapeMeasurements = selectionSlice.pinnedTapeMeasurements,
                        onTapeMeasurePartTapped = { id, name, boundsMm, hitWorldMm ->
                            viewModel.recordTapeMeasureTap(id, name, boundsMm, hitWorldMm)
                        },
                        showGrid = if (isSnapshotSetupMode) snapshotFrameConfig.showFloorGrid else viewerSlice.viewerShowGrid,
                        gridSpacingMm = viewerSlice.viewerGridSpacingMm,
                        showAxes = if (isSnapshotSetupMode) snapshotFrameConfig.showFloorGrid else viewerSlice.viewerShowAxes,
                        viewportTheme = viewerSlice.viewerTheme,
                        lightingBrightness = viewerSlice.viewerLightingBrightness,
                        lightingPreset = viewerSlice.viewerLightingPreset,
                        shadowsEnabled = viewerSlice.viewerShadowsEnabled,
                        lightAzimuthDeg = viewerSlice.viewerLightAzimuthDeg,
                        lightElevationDeg = viewerSlice.viewerLightElevationDeg,
                        shadowIntensity = viewerSlice.viewerShadowIntensity,
                        cameraSensitivity = viewerSlice.viewerCameraSensitivity,
                        smartGuidesEnabled = viewerSlice.viewerSmartGuidesEnabled,
                        gizmoSize = viewerSlice.viewerGizmoSize,
                        gizmoFlipSensitivity = viewerSlice.viewerGizmoFlipSensitivity,
                        gizmoRotationSensitivity = viewerSlice.viewerGizmoRotationSensitivity,
                        gizmoScalingSensitivity = viewerSlice.viewerGizmoScalingSensitivity,
                        joineryConnectMode = joinerySlice.joineryConnectMode,
                        defaultJointType = joinerySlice.defaultJointType,
                        jointContactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
                        previewGhostJoint = joinerySlice.previewGhostJoint,
                        showJointsInViewer = joinerySlice.showJointsInViewer,
                        onJointClick = { joint -> viewModel.openChoolSetupForJoint(joint) },
                        liveReadoutBottomOffset = effectiveReadoutBottomOffset,
                        viewCubeTopPadding = dynamicViewCubeTopPadding,
                        isolateMode = isolateMode,
                        isolateScope = isolateScope,
                        focusPartTrigger = viewerSlice.focusPartTrigger,
                        resetCameraTrigger = viewerSlice.resetCameraTrigger,
                        cameraPresetTrigger = viewerSlice.cameraPresetTrigger,
                        onMarqueeSelected = { ids, additive ->
                            viewModel.selectPartsMarquee(ids, additive)
                        },
                        onCommitEdgeResize = { partId, nw, nh, nd, ncx, ncy, ncz ->
                            viewModel.resizePartByEdgeDrag(partId, nw, nh, nd, ncx, ncy, ncz)
                        },
                        onCommitUniversalScale = { partId, nw, nh, nd, ncx, ncy, ncz ->
                            if (partId != null) {
                                viewModel.scalePartUniversal(partId, nw, nh, nd, ncx, ncy, ncz)
                            }
                        },
                        onCommitPartMove = { partId, xMm, yMm, zMm ->
                            viewModel.moveFreePartTo(partId, xMm, yMm, zMm)
                        },
                        onCommitPartRotate = { partId, rxDeg, ryDeg, rzDeg ->
                            viewModel.rotateFreePartTilt(partId, rxDeg, ryDeg, rzDeg)
                        },
                        onCommitGroupMove = { dxMm, dyMm, dzMm ->
                            viewModel.moveSelectedPartsGroup(dxMm, dyMm, dzMm)
                        },
                        onCommitGroupRotate = { axis, deltaDeg, pxMm, pyMm, pzMm ->
                            viewModel.rotateSelectedPartsGroup(axis, deltaDeg, Vector3Mm(pxMm, pyMm, pzMm))
                        },
                        onCommitGroupScale = { ocx, ocy, ocz, ow, oh, od, ncx, ncy, ncz, nw, nh, nd ->
                            viewModel.scaleSelectedPartsGroup(
                                oldCenterMm = Vector3Mm(ocx, ocy, ocz),
                                oldDimsMm = FreeDesignEngine.BoundingBoxMm(ow, oh, od),
                                newCenterMm = Vector3Mm(ncx, ncy, ncz),
                                newDimsMm = FreeDesignEngine.BoundingBoxMm(nw, nh, nd)
                            )
                        },
                        isSnapshotSetupMode = isSnapshotSetupMode,
                        snapshotFrameConfig = snapshotFrameConfig,
                        snapshotFitTrigger = snapshotFitTrigger,
                        snapshotZoomTrigger = snapshotZoomTrigger,
                        snapshotAnglePreset = snapshotActiveAngle,
                        snapshotAngleTrigger = snapshotAngleTrigger,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isSnapshotSetupMode) {
                            com.bilal.woodworks.ui.components.SnapshotSetupOverlay(
                                config = snapshotFrameConfig,
                                isCapturing = isCapturingSnapshot,
                                activeAnglePreset = snapshotActiveAngle,
                                onConfigChange = { snapshotFrameConfig = it },
                                onFitFrame = {
                                    snapshotFitTrigger++
                                },
                                onSelectAngle = { angle ->
                                    snapshotActiveAngle = angle
                                    snapshotAngleTrigger++
                                },
                                onFillChange = { newFill ->
                                    snapshotFrameConfig = snapshotFrameConfig.copy(fillFraction = newFill)
                                    snapshotZoomTrigger++
                                },
                                onCapture = {
                                    if (!isCapturingSnapshot) {
                                        isCapturingSnapshot = true
                                        snapshotTrigger?.invoke()
                                    }
                                },
                                onCancel = { exitSnapshotSetup() }
                            )
                            return@SceneView3DViewport
                        }
                        val addItemFirstMsg = stringResource(R.string.rotate_add_item_first)
                        TopEmbeddedToolsTrayAndActions(
                            design = design,
                            activeUnit = designSlice.activeUnit,
                            canUndo = designSlice.canUndo,
                            canRedo = designSlice.canRedo,
                            joineryState = joinerySlice,
                            selectionState = selectionSlice,
                            viewerState = viewerSlice,
                            selectedPart = selectedPart,
                            hasDoors = hasDoors,
                            hasDrawers = hasDrawers,
                            isFullScreen = isFullScreen,
                            showFullScreenToggle = true,
                            showFullscreenUndoRedo = true,
                            showSettingsButton = isFullScreen,
                            isLandscapeLeftTray = isLandscape,
                            isModifierSheetOpen = showToolModifierSheet,
                            onToggleModifierSheet = {
                                val next = !showToolModifierSheet
                                showToolModifierSheet = next
                                if (next) showWoodCreateSheet = false
                            },
                            onOpenJoinerySetup = {
                                val count = if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds.size
                                else if (selectionSlice.selectedPartId != null) 1 else 0
                                if (count > 2) showFullJointsWorkbench = true
                                else showJoinerySetupPopup = true
                            },
                            isolateMode = isolateMode,
                            isolateScope = isolateScope,
                            onCycleIsolateMode = { isolateMode = isolateMode.next() },
                            onSelectIsolateMode = { isolateMode = it },
                            onSelectIsolateScope = { isolateScope = it },
                            onSelectOrbitTool = { viewModel.selectOrbitTool() },
                            onTogglePanMode = { viewModel.togglePanMode() },
                            onToggleMultiSelectMode = { viewModel.toggleMultiSelectMode() },
                            onToggleTransformGizmoMode = {
                                if (design.parts.isEmpty()) {
                                    activeTab = StudioDockTab.CREATE
                                    showWoodCreateSheet = true
                                    scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                } else {
                                    viewModel.toggleTransformGizmoMode()
                                }
                            },
                            onSelectGizmoToolMode = { mode ->
                                if (design.parts.isEmpty()) {
                                    viewModel.selectGizmoToolMode(mode, activateNow = false)
                                    activeTab = StudioDockTab.CREATE
                                    showWoodCreateSheet = true
                                    scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                } else {
                                    viewModel.selectGizmoToolMode(mode, activateNow = true)
                                }
                            },
                            onToggleEdgeEditMode = {
                                if (design.parts.isEmpty()) {
                                    activeTab = StudioDockTab.CREATE
                                    showWoodCreateSheet = true
                                    scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                } else {
                                    viewModel.toggleEdgeEditMode()
                                }
                            },
                            onToggleTapeMeasureMode = { viewModel.toggleTapeMeasureMode() },
                            onToggleSmartGuides = { viewModel.setViewerSmartGuidesEnabled(!viewerSlice.viewerSmartGuidesEnabled) },
                            onToggleWireframeMode = { viewModel.toggleWireframeMode() },
                            onToggleDoorsOpen = { viewModel.toggleDoorsOpen() },
                            onToggleGrid = { viewModel.setViewerShowGrid(!viewerSlice.viewerShowGrid) },
                            onToggleDimensions = { viewModel.toggleDimensions() },
                            isMaterialDrawerOpen = showMaterialLibraryDrawer,
                            onToggleMaterialDrawer = {
                                val next = !showMaterialLibraryDrawer
                                showMaterialLibraryDrawer = next
                                if (next) {
                                    showHardwareDrawer = false
                                    showWoodTexturePanel = false
                                    showLightingPanel = false
                                    showAiAssistPanel = false
                                    showAssemblyGuide = false
                                    isAssemblyAutoPlaying = false
                                }
                            },
                            isHardwareDrawerOpen = showHardwareDrawer,
                            onToggleHardwareDrawer = {
                                val next = !showHardwareDrawer
                                showHardwareDrawer = next
                                if (next) {
                                    showMaterialLibraryDrawer = false
                                    showWoodTexturePanel = false
                                    showLightingPanel = false
                                    showAiAssistPanel = false
                                    showAssemblyGuide = false
                                    isAssemblyAutoPlaying = false
                                }
                            },
                            onZoomSelectedPart = { viewModel.requestZoomToSelectedPart() },
                            onCaptureSnapshot = { enterSnapshotSetup() },
                            onExplodedChange = { viewModel.setExplodedFactor(it) },
                            onDuplicateSelection = { viewModel.duplicateSelectedPartsGroup() },
                            onDeleteSelection = { viewModel.deleteSelectedPart() },
                            onToggleFullScreen = { isFullScreen = !isFullScreen },
                            onOpenViewerSettings = { showViewerSettingsSheet = true },
                            isWoodTexturePanelOpen = showWoodTexturePanel,
                            onToggleWoodTexturePanel = {
                                val next = !showWoodTexturePanel
                                showWoodTexturePanel = next
                                if (next) {
                                    showLightingPanel = false
                                    showAiAssistPanel = false
                                    showAssemblyGuide = false
                                    isAssemblyAutoPlaying = false
                                    showToolModifierSheet = false
                                    showWoodCreateSheet = false
                                    showMaterialLibraryDrawer = false
                                    showHardwareDrawer = false
                                }
                            },
                            isLightingPanelOpen = showLightingPanel,
                            onToggleLightingPanel = {
                                val next = !showLightingPanel
                                showLightingPanel = next
                                if (next) {
                                    showWoodTexturePanel = false
                                    showAiAssistPanel = false
                                    showAssemblyGuide = false
                                    isAssemblyAutoPlaying = false
                                    showToolModifierSheet = false
                                    showWoodCreateSheet = false
                                    showMaterialLibraryDrawer = false
                                    showHardwareDrawer = false
                                }
                            },
                            isAssemblyGuideOpen = showAssemblyGuide,
                            onToggleAssemblyGuide = {
                                val next = !showAssemblyGuide
                                showAssemblyGuide = next
                                isAssemblyAutoPlaying = false
                                if (next) {
                                    assemblyStepIndex = 0
                                    showWoodTexturePanel = false
                                    showLightingPanel = false
                                    showAiAssistPanel = false
                                    showToolModifierSheet = false
                                    showWoodCreateSheet = false
                                    showMaterialLibraryDrawer = false
                                    showHardwareDrawer = false
                                }
                            },
                            isAiAssistOpen = showAiAssistPanel,
                            onToggleAiAssist = if (settings.aiAssistEnabled) {
                                {
                                    val next = !showAiAssistPanel
                                    showAiAssistPanel = next
                                    if (next) {
                                        showWoodTexturePanel = false
                                        showLightingPanel = false
                                        showAssemblyGuide = false
                                        isAssemblyAutoPlaying = false
                                        showToolModifierSheet = false
                                        showWoodCreateSheet = false
                                        showMaterialLibraryDrawer = false
                                        showHardwareDrawer = false
                                    }
                                }
                            } else null,
                            onUndo = { viewModel.undo() },
                            onRedo = { viewModel.redo() },
                            isAdditiveMarquee = isAdditiveMarquee,
                            onToggleAdditiveMarquee = { isAdditiveMarquee = !isAdditiveMarquee },
                            onSelectAllParts = { viewModel.selectAllParts() },
                            onClearSelection = { viewModel.clearSelectionKeepTool() },
                            onAlignSelectedParts = { action ->
                                viewModel.alignSelectedParts(action)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.align_done_toast,
                                            action.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                                            effectiveSelectedIds.size
                                        )
                                    )
                                }
                            },
                            onDistributeSelectedParts = { axis, equalCenters ->
                                viewModel.distributeSelectedParts(axis, equalCenters = equalCenters)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.distribute_done_toast,
                                            axis.name,
                                            effectiveSelectedIds.size
                                        )
                                    )
                                }
                            },
                            onTrayHeightChanged = { topTrayHeightDp = it }
                        )

                        if (design.parts.isEmpty() && !showWoodCreateSheet && !showToolModifierSheet && !showWoodTexturePanel && !showLightingPanel && !showAiAssistPanel && !selectionSlice.isTapeMeasureMode) {
                            val hintShape = RoundedCornerShape(50)
                            Surface(
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                border = null,
                                shadowElevation = 0.dp,
                                shape = hintShape,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        start = if (isLandscape) 64.dp else 16.dp,
                                        end = 84.dp,
                                        bottom = 72.dp
                                    )
                                    .glassLiveBackdrop(shape = hintShape, variant = GlassVariant.OVERLAY)
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_scratch_hint),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (selectionSlice.isTapeMeasureMode) {
                            TapeMeasureHudCard(
                                anchorA = selectionSlice.tapeMeasureAnchorA,
                                activeMeasurement = selectionSlice.tapeMeasureActive,
                                pinnedCount = selectionSlice.pinnedTapeMeasurements.size,
                                unitSystem = designSlice.activeUnit,
                                onSelectPointMode = { viewModel.setTapeMeasurePointMode(it) },
                                onPinMeasurement = { viewModel.pinActiveTapeMeasurement() },
                                onCopyMeasurement = { text ->
                                    val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cb.setPrimaryClip(android.content.ClipData.newPlainText("Tape Measure", text))
                                    scope.launch { snackbarHostState.showSnackbar(tapeCopiedMsg) }
                                },
                                onClearMeasurement = { viewModel.clearActiveTapeMeasurement() },
                                onClearPins = { viewModel.clearPinnedTapeMeasurements() },
                                onClose = { viewModel.toggleTapeMeasureMode() },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        start = if (isLandscape) 62.dp else 12.dp,
                                        end = 12.dp,
                                        top = 12.dp,
                                        bottom = 12.dp
                                    )
                            )
                        }

                        if (hasAnySelection && !showToolModifierSheet && !showWoodCreateSheet && !selectionSlice.isTapeMeasureMode && !showLightingPanel && !showWoodTexturePanel && !showAiAssistPanel && !showAssemblyGuide) {
                            SelectionModifierUpArrowPill(
                                selectedCount = effectiveSelectedIds.size,
                                partName = selectedPart?.name,
                                onClick = { showToolModifierSheet = true }
                            )
                        }

                        val activeWoodFinishId = remember(effectiveSelectedIds, design.parts) {
                            val pool = if (effectiveSelectedIds.isNotEmpty()) {
                                design.parts.filter { it.id in effectiveSelectedIds }
                            } else {
                                design.parts
                            }
                            pool.mapNotNull { it.surfaceFinishId }.distinct().singleOrNull()
                        }

                        com.bilal.woodworks.ui.components.WoodTextureSelectorPanel(
                            visible = showWoodTexturePanel,
                            selectedCount = effectiveSelectedIds.size,
                            activeFinishId = activeWoodFinishId,
                            onApplyToSelection = { spec ->
                                viewModel.applyMaterialFinishToSelection(spec, applyLinkedCostMaterial = false)
                            },
                            onApplyToAll = { spec ->
                                viewModel.applyMaterialFinishToAllParts(spec, applyLinkedCostMaterial = false)
                            },
                            onOpenFullLibrary = {
                                showMaterialLibraryDrawer = true
                            },
                            onDismiss = { showWoodTexturePanel = false },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = if (isLandscape) 62.dp else 12.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                )
                        )

                        com.bilal.woodworks.ui.components.LightingShadowFloatingPanel(
                            visible = showLightingPanel,
                            preset = viewerSlice.viewerLightingPreset,
                            brightness = viewerSlice.viewerLightingBrightness,
                            shadowsEnabled = viewerSlice.viewerShadowsEnabled,
                            azimuthDeg = viewerSlice.viewerLightAzimuthDeg,
                            elevationDeg = viewerSlice.viewerLightElevationDeg,
                            shadowIntensity = viewerSlice.viewerShadowIntensity,
                            onSelectPreset = { viewModel.setViewerLightingPreset(it) },
                            onSetBrightness = { viewModel.setViewerLightingBrightness(it) },
                            onSetShadowsEnabled = { viewModel.setViewerShadowsEnabled(it) },
                            onSetAzimuthDeg = { viewModel.setViewerLightAzimuthDeg(it) },
                            onSetElevationDeg = { viewModel.setViewerLightElevationDeg(it) },
                            onSetShadowIntensity = { viewModel.setViewerShadowIntensity(it) },
                            onReset = {
                                viewModel.setViewerLightingPreset(com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO)
                                viewModel.setViewerShadowsEnabled(true)
                            },
                            onDismiss = { showLightingPanel = false },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = if (isLandscape) 62.dp else 12.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                )
                        )

                        com.bilal.woodworks.ui.components.AiEditorAssistHost(
                            visible = showAiAssistPanel,
                            design = design,
                            designState = designSlice,
                            effectiveSelectedIds = effectiveSelectedIds,
                            ratesMap = ratesMap,
                            currencySymbol = settings.currencySymbol,
                            isUrdu = settings.isUrdu,
                            responseLanguage = settings.aiResponseLanguage,
                            responseStyle = settings.aiResponseStyle,
                            modelPreference = settings.aiModelPreference,
                            includeFinishInPlan = settings.aiIncludeFinishInPlan,
                            includeJointsInPlan = settings.aiIncludeJointsInPlan,
                            providerType = settings.aiProviderType,
                            customBaseUrl = settings.aiCustomBaseUrl,
                            customModelId = settings.aiCustomModelId,
                            onApplySuggestions = { finishId, jointMap ->
                                viewModel.applyAiSuggestions(finishId, jointMap)
                            },
                            onShowToast = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onDismiss = { showAiAssistPanel = false },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .imePadding()
                                .padding(
                                    start = if (isLandscape) 62.dp else 12.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                )
                        )

                        com.bilal.woodworks.ui.components.AssemblyGuidePanel(
                            visible = showAssemblyGuide,
                            steps = assemblySteps,
                            currentStepIndex = assemblyStepIndex,
                            displayMode = assemblyDisplayMode,
                            isAutoPlaying = isAssemblyAutoPlaying,
                            explodedFactor = viewerSlice.explodedFactor,
                            isUrdu = settings.isUrdu,
                            onStepChange = { assemblyStepIndex = it },
                            onDisplayModeChange = { assemblyDisplayMode = it },
                            onToggleAutoPlay = { isAssemblyAutoPlaying = !isAssemblyAutoPlaying },
                            onExplodedChange = { viewModel.setExplodedFactor(it) },
                            onDismiss = {
                                showAssemblyGuide = false
                                isAssemblyAutoPlaying = false
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = if (isLandscape) 62.dp else 12.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                )
                        )

                        pendingSnapshotBitmap?.let { rawBmp ->
                            com.bilal.woodworks.ui.components.SnapshotShareDialog(
                                rawBitmap = rawBmp,
                                design = design,
                                activeUnit = designSlice.activeUnit,
                                shopName = settings.shopName,
                                shopPhone = settings.shopPhone,
                                currencySymbol = settings.currencySymbol,
                                estimatedTotal = designSlice.costBreakdown?.finalTotal,
                                onSave = { composed ->
                                    scope.launch {
                                        viewModel.savePreviewBitmap(context, composed)
                                        snackbarHostState.showSnackbar(snapshotSavedMsg)
                                    }
                                },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onRetake = {
                                    pendingSnapshotBitmap = null
                                    enterSnapshotSetup()
                                },
                                onDismiss = { pendingSnapshotBitmap = null }
                            )
                        }

                        if (!showWoodCreateSheet && !showToolModifierSheet && !selectionSlice.isTapeMeasureMode && !showLightingPanel && !showWoodTexturePanel && !showAiAssistPanel && !showAssemblyGuide) {
                            com.bilal.woodworks.ui.components.CameraPresetChipBar(
                                activePreset = viewerSlice.cameraPreset,
                                onSelectPreset = { preset -> viewModel.setCameraPreset(preset) },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(
                                        start = if (isLandscape) 60.dp else 12.dp,
                                        bottom = 14.dp,
                                        end = 84.dp
                                    )
                            )

                            FloatingActionButton(
                                onClick = {
                                    activeTab = StudioDockTab.CREATE
                                    showWoodCreateSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 14.dp, bottom = 14.dp)
                                    .testTag("studio_open_wood_sheet_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.add_wood_sheet_desc)
                                )
                            }
                        }
                    }

                    // Bottom Overlay Column: Active Tool Modifier Bottom Sheet OR Collapsible 3ds Max Dock
                    // Overlaid above the fixed-size SurfaceView so collapsing/expanding never resizes the SurfaceView buffer.
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .imePadding()
                            .onSizeChanged { size ->
                                bottomOverlayHeightDp = with(density) { size.height.toDp() }
                            }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Final)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                    ) {
                        // Blocked reason banner if any action was rejected (e.g. locked part)
                        designSlice.blockedReason?.let { reason ->
                            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                com.bilal.woodworks.ui.components.BlockedReasonBanner(
                                    reason = reason,
                                    unitSystem = designSlice.activeUnit,
                                    onDismiss = { viewModel.clearBlockedReason() }
                                )
                            }
                        }

                        if (showToolModifierSheet) {
                            ViewerModifierBottomSheet(
                                design = design,
                                activeUnit = designSlice.activeUnit,
                                selectionState = selectionSlice,
                                joineryState = joinerySlice,
                                isChoolPeekActive = viewerSlice.explodedFactor > 0.05f,
                                selectedPart = selectedPart,
                                effectiveSelectedIds = effectiveSelectedIds,
                                ratesMap = ratesMap,
                                currencySymbol = settings.currencySymbol,
                                isAdditiveMarquee = isAdditiveMarquee,
                                onSelectUnit = { viewModel.setActiveUnit(it) },
                                onNudgeMove = { dx, dy, dz ->
                                    if (effectiveSelectedIds.size > 1) {
                                        viewModel.moveSelectedPartsGroup(dx, dy, dz)
                                    } else {
                                        selectedPart?.let { viewModel.nudgeFreePart(it.id, dxMm = dx, dyMm = dy, dzMm = dz) }
                                    }
                                },
                                onMovePartTo = { partId, xMm, yMm, zMm ->
                                    viewModel.moveFreePartTo(partId, xMm, yMm, zMm)
                                },
                                onSnapPart = { partId, target ->
                                    viewModel.snapFreePart(partId, target)
                                },
                                onAutoAdjustPart = { partId ->
                                    viewModel.autoAdjustFreePart(partId)
                                },
                                onApplyPartDimensions = { partId, lMm, wMm, tMm, qty ->
                                    viewModel.updateSelectedPartDimensions(partId, lMm, wMm, tMm, qty)
                                },
                                onApplyGroupDimensions = { wMm, hMm, dMm ->
                                    viewModel.scaleSelectedPartsGroupToDims(wMm, hMm, dMm)
                                },
                                onApplyOverallDimensions = { wMm, hMm, dMm, tMm ->
                                    viewModel.resizeOverall(wMm, hMm, dMm, tMm)
                                },
                                onOpenBoxResizer = {
                                    if (!selectionSlice.isEdgeEditMode) viewModel.toggleEdgeEditMode()
                                    showToolModifierSheet = false
                                },
                                onStepRotatePart = { partId, axis, delta ->
                                    viewModel.stepRotateFreePart(partId, axis, delta)
                                },
                                onRotatePartAbsolute = { partId, rx, ry, rz ->
                                    viewModel.rotateFreePartTilt(partId, rx, ry, rz)
                                },
                                onResetPartTilt = { partId ->
                                    viewModel.resetFreePartTilt(partId)
                                },
                                onStepRotateGroup = { axis, delta ->
                                    viewModel.rotateSelectedPartsGroup(axis, delta)
                                },
                                onSelectPartColor = { partId, hex ->
                                    viewModel.updatePartOverride(partId = partId, customColorHex = hex)
                                },
                                onResetPartColor = { partId ->
                                    viewModel.updatePartOverride(partId = partId, clearCustomColor = true)
                                },
                                onApplyMaterialDefaultColor = { matId, hex ->
                                    viewModel.updateMaterialDefaultColor(matId, hex)
                                },
                                onUpdateEdgeBanding = { partId, ebSpec ->
                                    viewModel.updatePartOverride(partId, edgeBanding = ebSpec)
                                },
                                onApplyEdgeBandingSelection = { ebSpec ->
                                    viewModel.applyEdgeBandingToSelection(ebSpec)
                                },
                                onSetGrainDirection = { partId, grain ->
                                    viewModel.updatePartOverride(partId = partId, grainDirection = grain)
                                },
                                onApplyGrainDirectionSelection = { grain ->
                                    viewModel.setSelectionGrainDirection(grain)
                                },
                                onSetJointType = { partId, joint ->
                                    viewModel.updatePartOverride(partId = partId, jointType = joint)
                                },
                                onApplyJointTypeSelection = { joint ->
                                    viewModel.setSelectionJointType(joint)
                                },
                                onMirrorPartX = { partId ->
                                    viewModel.mirrorFreePartX(partId)
                                },
                                onToggleLockPart = { partId ->
                                    viewModel.toggleFreePartLock(partId)
                                },
                                onToggleAdditiveMarquee = { isAdditiveMarquee = !isAdditiveMarquee },
                                onSelectAllParts = { viewModel.selectAllParts() },
                                onClearSelection = { viewModel.clearSelectionKeepTool() },
                                onDuplicateSelection = { viewModel.duplicateSelectedPartsGroup() },
                                onDeleteSelection = { viewModel.deleteSelectedPart() },
                                onOpenMaterialLibrary = {
                                    showMaterialLibraryDrawer = true
                                    showHardwareDrawer = false
                                },
                                onOpenHardwareCatalog = {
                                    showHardwareDrawer = true
                                    showMaterialLibraryDrawer = false
                                },
                                onToggleChoolPeek = { viewModel.toggleChoolPeek() },
                                onSwapChoolJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
                                onSetPlainButtChool = { idA, idB -> viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT) },
                                onOpenChoolSetupDialog = { cand -> viewModel.openChoolAttachPromptForCandidate(cand) },
                                onClose = { showToolModifierSheet = false }
                            )
                        } else {
                            AnimatedVisibility(
                                visible = showWoodCreateSheet,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                                Surface(
                                    color = androidx.compose.ui.graphics.Color.Transparent,
                                    border = null,
                                    shape = sheetShape,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassLiveBackdrop(shape = sheetShape, variant = GlassVariant.SHEET)
                                        .testTag("studio_wood_create_sheet")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Top Sheet Header: 1-Line Coach Hint + X Close Button
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val coachText = when {
                                                !viewerSlice.isSimpleCarpenterMode -> stringResource(R.string.create_materials_title)
                                                design.parts.isEmpty() -> stringResource(R.string.carpenter_hint_empty)
                                                selectedPart != null -> stringResource(R.string.carpenter_hint_selected, selectedPart.name)
                                                else -> stringResource(R.string.carpenter_hint_has_parts)
                                            }
                                            Text(
                                                text = coachText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (viewerSlice.isSimpleCarpenterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (viewerSlice.isSimpleCarpenterMode) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )

                                            IconButton(
                                                onClick = { showWoodCreateSheet = false },
                                                modifier = Modifier.testTag("studio_close_wood_sheet_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(R.string.close_wood_sheet_desc)
                                                )
                                            }
                                        }

                                        TabRow(
                                            selectedTabIndex = activeTab.ordinal,
                                            modifier = Modifier.fillMaxWidth(),
                                            divider = {}
                                        ) {
                                            StudioDockTab.entries.forEach { tab ->
                                                val label = when (tab) {
                                                    StudioDockTab.CREATE -> stringResource(
                                                        if (viewerSlice.isSimpleCarpenterMode) R.string.tab_carpenter_cut else R.string.tab_create
                                                    )
                                                    StudioDockTab.MODIFY -> stringResource(
                                                        if (viewerSlice.isSimpleCarpenterMode) R.string.tab_carpenter_join else R.string.tab_modify
                                                    )
                                                    StudioDockTab.PARTS -> "${stringResource(tab.labelRes)} (${design.parts.size})"
                                                }
                                                Tab(
                                                    selected = activeTab == tab,
                                                    onClick = { activeTab = tab },
                                                    text = {
                                                        Text(
                                                            text = label,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 210.dp, max = 300.dp)
                                        ) {
                                            when (activeTab) {
                                            StudioDockTab.CREATE -> {
                                                if (viewerSlice.isSimpleCarpenterMode) {
                                                    SimpleCarpenterCreateTab(
                                                        hasParts = design.parts.isNotEmpty(),
                                                        onOpenCutDialog = { prim -> pendingCutPrimitive = prim },
                                                        onAddPreset = { preset -> viewModel.addFreePart(preset, autoAdjust = true) },
                                                        onAddEvenShelves = { count -> viewModel.addEvenShelvesInside(count) }
                                                    )
                                                } else {
                                                    ScratchStudioCreateTab(
                                                        spec = customSpec,
                                                        autoAdjustNewParts = autoAdjustNewParts,
                                                        onAutoAdjustChange = { autoAdjustNewParts = it },
                                                        onToggleSnap = { enabled -> viewModel.updateFreeSnapConfig(snapEnabled = enabled) },
                                                        onSetSnapGridMm = { mm -> viewModel.updateFreeSnapConfig(snapGridMm = mm) },
                                                        onAddPrimitive = { prim, auto -> viewModel.addFreePrimitive(prim, auto) },
                                                        onAddPreset = { preset, auto -> viewModel.addFreePart(preset, auto) }
                                                    )
                                                }
                                            }
                                            StudioDockTab.MODIFY -> {
                                                if (viewerSlice.isSimpleCarpenterMode) {
                                                    SimpleCarpenterJoinTab(
                                                        selectedPart = selectedPart,
                                                        allParts = design.parts,
                                                        design = design,
                                                        activeUnit = designSlice.activeUnit,
                                                        joineryState = joinerySlice,
                                                        selectionState = selectionSlice,
                                                        tapeStepMm = viewerSlice.tapeStepMm,
                                                        isPeekActive = viewerSlice.explodedFactor > 0.05f,
                                                        ratesList = ratesList,
                                                        ratesMap = ratesMap,
                                                        viewModel = viewModel,
                                                        currencySymbol = settings.currencySymbol
                                                    )
                                                } else {
                                                    ScratchStudioModifyTab(
                                                        selectedPart = selectedPart,
                                                        spec = customSpec,
                                                        activeUnit = designSlice.activeUnit,
                                                        selectionState = selectionSlice,
                                                        ratesList = ratesList,
                                                        ratesMap = ratesMap,
                                                        viewModel = viewModel,
                                                        currencySymbol = settings.currencySymbol
                                                    )
                                                }
                                            }
                                            StudioDockTab.PARTS -> ScratchStudioPartsTab(
                                                parts = design.parts,
                                                selectedPartId = selectionSlice.selectedPartId,
                                                selectedPartIds = effectiveSelectedIds,
                                                unitSystem = designSlice.activeUnit,
                                                ratesMap = ratesMap,
                                                onSelectPart = { id ->
                                                    viewModel.selectPart(id)
                                                    if (!selectionSlice.isMultiSelectMode && effectiveSelectedIds.size <= 1) {
                                                        activeTab = StudioDockTab.MODIFY
                                                    }
                                                },
                                                onToggleMultiSelectPart = { id ->
                                                    viewModel.togglePartInSelection(id)
                                                },
                                                onSelectAll = { viewModel.selectAllParts() },
                                                onClearSelection = { viewModel.clearSelection() },
                                                onZoomToPart = { id ->
                                                    viewModel.selectPart(id)
                                                    viewModel.requestZoomToSelectedPart()
                                                },
                                                onToggleLock = { id -> viewModel.toggleFreePartLock(id) },
                                                onDeletePart = { id -> viewModel.removeFreePart(id) }
                                            )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                MaterialLibrarySideDrawer(
                    isOpen = showMaterialLibraryDrawer,
                    selectedParts = design.parts.filter { it.id in effectiveSelectedIds },
                    totalPartsCount = design.parts.size,
                    attachments = design.hardwareAttachments,
                    ratesMap = ratesMap,
                    currencySymbol = settings.currencySymbol,
                    onSelectAllParts = { viewModel.selectAllParts() },
                    onApplyFinish = { finish, syncCost ->
                        viewModel.applyMaterialFinishToSelection(finish, syncCost)
                    },
                    onResetFinish = {
                        viewModel.applyMaterialFinishToSelection(null, applyLinkedCostMaterial = false)
                    },
                    onSetGrainDirection = { grain ->
                        viewModel.setSelectionGrainDirection(grain)
                    },
                    onAttachHardware = { spec, edge, qty ->
                        viewModel.attachHardwareToSelection(spec, edge, qty)
                    },
                    onDismiss = { showMaterialLibraryDrawer = false }
                )

                HardwareJoinerySideDrawer(
                    isOpen = showHardwareDrawer,
                    selectedParts = design.parts.filter { it.id in effectiveSelectedIds },
                    totalPartsCount = design.parts.size,
                    attachments = design.hardwareAttachments,
                    ratesMap = ratesMap,
                    currencySymbol = settings.currencySymbol,
                    onSelectAllParts = { viewModel.selectAllParts() },
                    onAttachHardware = { spec, edge, qty ->
                        viewModel.attachHardwareToSelection(spec, edge, qty)
                    },
                    onUpdateAttachmentQty = { attId, newQty ->
                        viewModel.updateHardwareAttachmentQty(attId, newQty)
                    },
                    onRemoveAttachment = { attId ->
                        viewModel.removeHardwareAttachment(attId)
                    },
                    onClearSelectionAttachments = {
                        viewModel.clearHardwareAttachmentsOnSelection()
                    },
                    onDismiss = { showHardwareDrawer = false }
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (showToolModifierSheet || showWoodCreateSheet) bottomOverlayHeightDp + 8.dp
                            else 72.dp
                        )
                )
            }
        }
        }
    }
}

    if (pendingCutPrimitive != null && design != null) {
        val prim = pendingCutPrimitive!!
        CarpenterCutPlaceDialog(
            primitive = prim,
            existingParts = design.parts,
            selectedAnchorPartId = selectionSlice.selectedPartId,
            activeUnit = designSlice.activeUnit,
            onSelectUnit = { viewModel.setActiveUnit(it) },
            onDismiss = { pendingCutPrimitive = null },
            onConfirmCutAndPlace = { len, wid, thk, ori, joinSide, anchorId ->
                viewModel.cutAndPlacePrimitive(
                    primitive = prim,
                    lengthMm = len,
                    widthMm = wid,
                    thicknessMm = thk,
                    orientation = ori,
                    joinSide = joinSide,
                    anchorPartId = anchorId
                )
                pendingCutPrimitive = null
            }
        )
    }

    if (showViewerSettingsSheet && design != null) {
        ViewerSettingsBottomSheet(
            activeUnit = designSlice.activeUnit,
            joineryState = joinerySlice,
            viewerState = viewerSlice,
            customSpec = design.spec as? ProductSpec.CustomSpec,
            onDismiss = { showViewerSettingsSheet = false },
            onSelectUnit = { viewModel.setActiveUnit(it) },
            onSetShowGrid = { viewModel.setViewerShowGrid(it) },
            onSetGridSpacingMm = { viewModel.setViewerGridSpacingMm(it) },
            onSetShowAxes = { viewModel.setViewerShowAxes(it) },
            onToggleDimensions = { viewModel.toggleDimensions() },
            onSetShowAllPartsDimensions = { viewModel.setShowAllPartsDimensions(it) },
            onSetViewportTheme = { viewModel.setViewerTheme(it) },
            onSetLightingBrightness = { viewModel.setViewerLightingBrightness(it) },
            onSetLightingPreset = { viewModel.setViewerLightingPreset(it) },
            onSetShadowsEnabled = { viewModel.setViewerShadowsEnabled(it) },
            onSetLightAzimuthDeg = { viewModel.setViewerLightAzimuthDeg(it) },
            onSetLightElevationDeg = { viewModel.setViewerLightElevationDeg(it) },
            onSetShadowIntensity = { viewModel.setViewerShadowIntensity(it) },
            onSetCameraSensitivity = { viewModel.setViewerCameraSensitivity(it) },
            onSetSmartGuidesEnabled = { viewModel.setViewerSmartGuidesEnabled(it) },
            onSetGizmoSize = { viewModel.setViewerGizmoSize(it) },
            onSelectGizmoToolMode = { viewModel.selectGizmoToolMode(it, activateNow = design.parts.isNotEmpty()) },
            onSetGizmoFlipSensitivity = { viewModel.setViewerGizmoFlipSensitivity(it) },
            onSetGizmoRotationSensitivity = { viewModel.setViewerGizmoRotationSensitivity(it) },
            onSetGizmoScalingSensitivity = { viewModel.setViewerGizmoScalingSensitivity(it) },
            onToggleSnapEnabled = { viewModel.updateFreeSnapConfig(snapEnabled = it) },
            onSetSnapGridMm = { viewModel.updateFreeSnapConfig(snapGridMm = it) },
            onResetView = { viewModel.requestResetCameraView() },
            onSetJoineryConnectMode = { viewModel.setJoineryConnectMode(it) },
            onSetDefaultJointType = { viewModel.setDefaultJointType(it) },
            onSetJointContactToleranceMm = { viewModel.setJointContactToleranceMm(it) },
            onSetShowJointsInViewer = { viewModel.setShowJointsInViewer(it) },
            onSetGlassmorphismEnabled = { viewModel.setGlassmorphismEnabled(it) },
            onSetGlassOpacity = { viewModel.setGlassOpacity(it) },
            onSetGlassBlurRadiusDp = { viewModel.setGlassBlurRadiusDp(it) },
            onSetGlassTintPreset = { viewModel.setGlassTintPreset(it) },
            onSetGlassBorderEnabled = { viewModel.setGlassBorderEnabled(it) },
            onSetGlassShadowEnabled = { viewModel.setGlassShadowEnabled(it) },
            onAutoConnectTouchingChools = { viewModel.autoConnectAllTouchingChools() },
            onSetSimpleCarpenterMode = { viewModel.setSimpleCarpenterMode(it) }
        )
    }

    if (showJoinerySetupPopup && design != null) {
        val effIds = if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds
        else setOfNotNull(selectionSlice.selectedPartId)
        val popupSelectedPart = design.parts.firstOrNull { it.id == selectionSlice.selectedPartId }
            ?: design.parts.firstOrNull { it.id in effIds }
        if (popupSelectedPart != null) {
            com.bilal.woodworks.ui.components.JoinerySetupPopupDialog(
                design = design,
                selectedPart = popupSelectedPart,
                selectedPartIds = effIds,
                activeUnit = designSlice.activeUnit,
                joineryConnectMode = joinerySlice.joineryConnectMode,
                defaultJointType = joinerySlice.defaultJointType,
                contactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
                isPeekActive = viewerSlice.explodedFactor > 0.05f,
                onTogglePeek = { viewModel.toggleChoolPeek() },
                onSwapJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
                onSetPlainButt = { idA, idB -> viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT) },
                onOpenSetupDialog = { cand ->
                    showJoinerySetupPopup = false
                    viewModel.openChoolAttachPromptForCandidate(cand)
                },
                onEditJoint = { joint ->
                    showJoinerySetupPopup = false
                    viewModel.openChoolSetupForJoint(joint)
                },
                onOpenFullWorkbench = {
                    showJoinerySetupPopup = false
                    showFullJointsWorkbench = true
                },
                onDismiss = { showJoinerySetupPopup = false }
            )
        }
    }

    if (showFullJointsWorkbench && design != null) {
        val effIds = if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds
        else setOfNotNull(selectionSlice.selectedPartId)
        com.bilal.woodworks.ui.components.JointsWorkbenchFullScreenDialog(
            design = design,
            selectedPartIds = effIds,
            activeUnit = designSlice.activeUnit,
            joineryConnectMode = joinerySlice.joineryConnectMode,
            defaultJointType = joinerySlice.defaultJointType,
            contactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
            onEditJoint = { joint -> viewModel.openChoolSetupForJoint(joint) },
            onSwapJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
            onSetPlainButt = { idA, idB -> viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT) },
            onFocusJoint3D = { joint -> viewModel.requestFocusJoint(joint) },
            onConnectAllTouching = { viewModel.autoConnectAllTouchingChools() },
            onDismiss = { showFullJointsWorkbench = false }
        )
    }

    joinerySlice.pendingChoolAttachPair?.let { candidate ->
        ChoolJoinAssignmentDialog(
            candidate = candidate,
            defaultJointType = joinerySlice.defaultJointType,
            activeUnit = designSlice.activeUnit,
            contactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
            onAssignTenonMortise = { tenonId, mortiseId, jointType, depthMm, widthMm, thkMm ->
                viewModel.assignChoolJoint(
                    tenonPartId = tenonId,
                    mortisePartId = mortiseId,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    jointType = jointType,
                    customTenonDepthMm = depthMm,
                    customTenonWidthMm = widthMm,
                    customTenonThicknessMm = thkMm
                )
            },
            onSetPlainButt = { idA, idB ->
                viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT)
            },
            onDismiss = { viewModel.dismissPendingChoolAttach() }
        )
    }
}
