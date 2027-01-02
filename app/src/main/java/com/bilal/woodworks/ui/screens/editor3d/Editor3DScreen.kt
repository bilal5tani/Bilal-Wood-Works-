package com.bilal.woodworks.ui.screens.editor3d

import com.bilal.woodworks.ui.components.ExpressiveLoadingIndicator
import com.bilal.woodworks.ui.theme.LiveGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassBackdropState
import com.bilal.woodworks.ui.theme.LocalGlassStyle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.CustomStarterMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.components.*
import com.bilal.woodworks.ui.screens.compartment.AddFreePartPresetDialog
import com.bilal.woodworks.ui.screens.compartment.FreeMaterialPaletteCard
import com.bilal.woodworks.ui.screens.compartment.FreePartGeometryControls
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.DesignState
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.JoineryState
import com.bilal.woodworks.ui.viewmodel.SelectionState
import com.bilal.woodworks.ui.viewmodel.ViewerState
import com.google.android.filament.Engine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Editor3DScreen(
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    settings: AppSettings,
    viewModel: EditorViewModel,
    engine: Engine,
    onBack: () -> Unit,
    onOpenSectionEdit: () -> Unit,
    onOpenMaterialCost: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit,
    onCopiedDesign: (String) -> Unit,
    onOpenScratchStudio: (() -> Unit)? = null,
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
    val joineryResult by viewModel.joineryResult.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val tapeCopiedMsg = stringResource(R.string.tape_measure_copied)

    var snapshotTrigger by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showSmartResizeDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddPartDialog by remember { mutableStateOf(false) }
    var showConvertFreeDialog by remember { mutableStateOf(false) }
    var showViewerSettingsSheet by remember { mutableStateOf(false) }
    var showLightingPanel by remember { mutableStateOf(false) }
    var showWoodTexturePanel by remember { mutableStateOf(false) }
    var showAiAssistPanel by remember { mutableStateOf(false) }
    var showAssemblyGuide by remember { mutableStateOf(false) }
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
    var showEditDimensionsSheet by remember { mutableStateOf(false) }
    var showMaterialLibraryDrawer by remember { mutableStateOf(false) }
    var showHardwareDrawer by remember { mutableStateOf(false) }
    var isFullScreen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showToolModifierSheet by remember { mutableStateOf(false) }
    fun enterSnapshotSetup() {
        wasFullScreenBeforeSnapshot = isFullScreen
        isFullScreen = true
        showToolModifierSheet = false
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
    var isAdditiveMarquee by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showArEntrySheet by remember { mutableStateOf(false) }
    var arAvailability by remember { mutableStateOf(com.bilal.woodworks.ui.ar.ArAvailabilityStatus.CHECKING) }
    LaunchedEffect(onOpenArView) {
        if (onOpenArView != null) {
            arAvailability = com.bilal.woodworks.ui.ar.ArCoreSupportChecker.checkAvailability(context)
        }
    }
    val isArSupported = onOpenArView != null && (
        arAvailability == com.bilal.woodworks.ui.ar.ArAvailabilityStatus.SUPPORTED_INSTALLED ||
            arAvailability == com.bilal.woodworks.ui.ar.ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL
        )

    val snapshotSavedMsg = stringResource(R.string.snapshot_saved)
    val copyCreatedMsg = stringResource(R.string.copy_created)

    com.bilal.woodworks.ui.components.FullscreenSystemBarsEffect(isFullScreen = isFullScreen)

    LaunchedEffect(joinerySlice.focusJointRequest) {
        if (joinerySlice.focusJointRequest != null) {
            viewModel.requestZoomToSelectedPart()
            viewModel.consumeFocusJointRequest()
        }
    }

    BackHandler(enabled = showToolModifierSheet || isFullScreen || showWoodTexturePanel || showLightingPanel || showAiAssistPanel || showAssemblyGuide) {
        when {
            showAssemblyGuide -> {
                showAssemblyGuide = false
                isAssemblyAutoPlaying = false
            }
            showAiAssistPanel -> showAiAssistPanel = false
            showWoodTexturePanel -> showWoodTexturePanel = false
            showLightingPanel -> showLightingPanel = false
            showToolModifierSheet -> showToolModifierSheet = false
            else -> isFullScreen = false
        }
    }

    val hasDoors = remember(design) {
        design?.parts?.any {
            it.role == PartRole.DOOR || it.role == PartRole.DOOR_STILE || it.role == PartRole.WINDOW_SHUTTER
        } == true
    }
    val hasDrawers = remember(design) {
        design?.parts?.any { it.role == PartRole.DRAWER_FRONT } == true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isFullScreen) {
                val topIconColors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = LocalGlassStyle.current.barColor,
                        scrolledContainerColor = LocalGlassStyle.current.barColor,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Column(
                            modifier = Modifier
                                .clickable(enabled = design != null) { showRenameDialog = true }
                                .testTag("editor_rename_title_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    design?.title ?: stringResource(R.string.editor_title),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (design != null) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.action_rename),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            designSlice.costBreakdown?.let { cost ->
                                val delta = designSlice.costDelta
                                val deltaStr = when {
                                    abs(delta) < 1.0 -> ""
                                    delta > 0 -> " (+${settings.currencySymbol} ${delta.roundToInt()})"
                                    else -> " (-${settings.currencySymbol} ${abs(delta).roundToInt()})"
                                }
                                Text(
                                    text = "${settings.currencySymbol} ${cost.finalTotal.roundToInt()}$deltaStr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, colors = topIconColors) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        ViewerTooltipWrapper(tooltipText = stringResource(R.string.tooltip_fullscreen)) {
                            IconButton(
                                onClick = { isFullScreen = !isFullScreen },
                                colors = topIconColors,
                                modifier = Modifier.testTag("editor_fullscreen_btn")
                            ) {
                                Icon(
                                    imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = stringResource(R.string.tooltip_fullscreen)
                                )
                            }
                        }
                        Box {
                            ViewerTooltipWrapper(tooltipText = stringResource(R.string.menu_more_actions)) {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    colors = topIconColors,
                                    modifier = Modifier.testTag("editor_more_menu_btn")
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_more_actions))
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
                                onArClick = if (isArSupported) {
                                    { showArEntrySheet = true }
                                } else null,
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
                                                text = stringResource(R.string.viewer_settings_btn),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showViewerSettingsSheet = true
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("editor_settings_btn")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.action_copy),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.FileCopy,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showCopyDialog = true
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("editor_save_copy_btn")
                                    )
                                }
                            )
                        }
                    }
                )
            }

            if (designSlice.isLoading || design == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveLoadingIndicator(size = 56.dp, contained = true)
                }
            } else {
                val selectedPart = design.parts.firstOrNull { it.id == selectionSlice.selectedPartId }
                val effectiveSelectedIds = remember(selectionSlice.selectedPartIds, selectionSlice.selectedPartId) {
                    if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds else setOfNotNull(selectionSlice.selectedPartId)
                }

                val liveGlassBackdrop = remember { LiveGlassBackdropState() }
                CompositionLocalProvider(LocalGlassBackdropState provides liveGlassBackdrop) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (isFullScreen) {
                                Modifier.windowInsetsPadding(
                                    WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                                )
                            } else {
                                Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            }
                        )
                ) {
                    val isExpanded = maxWidth >= 600.dp
                    val viewportHeight = (maxHeight * 0.48f).coerceIn(260.dp, 360.dp)
                    val leftPaneWidth = (maxWidth - 36.dp) * 0.53f

                    if (!isFullScreen) {
                        if (isExpanded) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Spacer(modifier = Modifier.width(leftPaneWidth + 24.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .padding(top = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    EditorControlsPane(
                                        design = design,
                                        designSlice = designSlice,
                                        joinerySlice = joinerySlice,
                                        selectionSlice = selectionSlice,
                                        viewerSlice = viewerSlice,
                                        ratesList = ratesList,
                                        ratesMap = ratesMap,
                                        currencySymbol = settings.currencySymbol,
                                        autoAdjustNewParts = autoAdjustNewParts,
                                        onAutoAdjustNewPartsChange = { autoAdjustNewParts = it },
                                        onOpenSectionEdit = onOpenSectionEdit,
                                        onOpenMaterialCost = onOpenMaterialCost,
                                        onOpenCuttingLayout = onOpenCuttingLayout,
                                        onOpenQuotation = onOpenQuotation,
                                        onShowAddPartDialog = { showAddPartDialog = true },
                                        onShowSmartResizeDialog = { showSmartResizeDialog = true },
                                        onShowConvertFreeDialog = { showConvertFreeDialog = true },
                                        onOpenHardwareCatalog = {
                                            showMaterialLibraryDrawer = false
                                            showHardwareDrawer = true
                                        },
                                        isArSupported = isArSupported,
                                        onOpenArClick = if (isArSupported) {
                                            { showArEntrySheet = true }
                                        } else null,
                                        onSnapshotClick = { enterSnapshotSetup() },
                                        isAssemblyOpen = showAssemblyGuide,
                                        onToggleAssembly = {
                                            val next = !showAssemblyGuide
                                            showAssemblyGuide = next
                                            isAssemblyAutoPlaying = false
                                            if (next) {
                                                assemblyStepIndex = 0
                                                showWoodTexturePanel = false
                                                showLightingPanel = false
                                                showAiAssistPanel = false
                                                showToolModifierSheet = false
                                                showMaterialLibraryDrawer = false
                                                showHardwareDrawer = false
                                            }
                                        },
                                        onOpenClientView = onOpenClientView,
                                        onOpenModifierSheet = { showToolModifierSheet = true },
                                        onEnterFullScreen = { isFullScreen = true },
                                        viewModel = viewModel
                                    )
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Spacer(modifier = Modifier.height(viewportHeight + 18.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    EditorControlsPane(
                                        design = design,
                                        designSlice = designSlice,
                                        joinerySlice = joinerySlice,
                                        selectionSlice = selectionSlice,
                                        viewerSlice = viewerSlice,
                                        ratesList = ratesList,
                                        ratesMap = ratesMap,
                                        currencySymbol = settings.currencySymbol,
                                        autoAdjustNewParts = autoAdjustNewParts,
                                        onAutoAdjustNewPartsChange = { autoAdjustNewParts = it },
                                        onOpenSectionEdit = onOpenSectionEdit,
                                        onOpenMaterialCost = onOpenMaterialCost,
                                        onOpenCuttingLayout = onOpenCuttingLayout,
                                        onOpenQuotation = onOpenQuotation,
                                        onShowAddPartDialog = { showAddPartDialog = true },
                                        onShowSmartResizeDialog = { showSmartResizeDialog = true },
                                        onShowConvertFreeDialog = { showConvertFreeDialog = true },
                                        onOpenHardwareCatalog = {
                                            showMaterialLibraryDrawer = false
                                            showHardwareDrawer = true
                                        },
                                        isArSupported = isArSupported,
                                        onOpenArClick = if (isArSupported) {
                                            { showArEntrySheet = true }
                                        } else null,
                                        onSnapshotClick = { enterSnapshotSetup() },
                                        isAssemblyOpen = showAssemblyGuide,
                                        onToggleAssembly = {
                                            val next = !showAssemblyGuide
                                            showAssemblyGuide = next
                                            isAssemblyAutoPlaying = false
                                            if (next) {
                                                assemblyStepIndex = 0
                                                showWoodTexturePanel = false
                                                showLightingPanel = false
                                                showAiAssistPanel = false
                                                showToolModifierSheet = false
                                                showMaterialLibraryDrawer = false
                                                showHardwareDrawer = false
                                            }
                                        },
                                        onOpenClientView = onOpenClientView,
                                        onOpenModifierSheet = { showToolModifierSheet = true },
                                        onEnterFullScreen = { isFullScreen = true },
                                        viewModel = viewModel
                                    )
                                }
                            }
                        }
                    }

                    val viewportModifier = when {
                        isFullScreen -> Modifier.fillMaxSize()
                        isExpanded -> Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                            .width(leftPaneWidth)
                            .fillMaxHeight()
                        else -> Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp)
                            .fillMaxWidth()
                            .height(viewportHeight)
                    }

                    val isCustomDesign = design.spec is ProductSpec.CustomSpec
                    val hasAnySelection = effectiveSelectedIds.isNotEmpty()
                    var topTrayHeightDp by remember { mutableStateOf(106.dp) }
                    val dynamicViewCubeTopPadding by animateDpAsState(
                        targetValue = if (isFullScreen) (topTrayHeightDp + 6.dp).coerceAtLeast(6.dp) else 8.dp,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.85f,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "editorViewCubeTopPad"
                    )
                    val readoutBottomOffset = when {
                        showToolModifierSheet && (isFullScreen || isExpanded) -> 310.dp
                        isFullScreen && !showToolModifierSheet -> 70.dp
                        else -> 16.dp
                    }

                    // Single persistent SceneView3DViewport across normal & fullscreen states so Filament SurfaceView is never torn down on toggle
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
                        onToggleFullScreen = { isFullScreen = !isFullScreen },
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
                        liveReadoutBottomOffset = readoutBottomOffset,
                        viewCubeTopPadding = dynamicViewCubeTopPadding,
                        showViewCubeFull = isFullScreen,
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
                        modifier = viewportModifier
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
                        if (isFullScreen) {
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
                            showSettingsButton = true,
                            isModifierSheetOpen = showToolModifierSheet,
                            onToggleModifierSheet = { showToolModifierSheet = !showToolModifierSheet },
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
                            onToggleTransformGizmoMode = { viewModel.toggleTransformGizmoMode() },
                            onSelectGizmoToolMode = { viewModel.selectGizmoToolMode(it) },
                            onToggleEdgeEditMode = { viewModel.toggleEdgeEditMode() },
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
                            onOpenArView = if (isArSupported) {
                                { showArEntrySheet = true }
                            } else null,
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
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }

                        designSlice.blockedReason?.let { reason ->
                            val lockedPart = if (reason is com.bilal.woodworks.domain.model.ResizeBlockedReason.PartIsLocked) {
                                design.parts.firstOrNull { it.isLocked && (it.id in effectiveSelectedIds || it.name == reason.partName) }
                                    ?: design.parts.firstOrNull { it.isLocked && it.name == reason.partName }
                            } else null
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = dynamicViewCubeTopPadding, start = 12.dp, end = 80.dp)
                            ) {
                                BlockedReasonBanner(
                                    reason = reason,
                                    unitSystem = designSlice.activeUnit,
                                    onDismiss = { viewModel.clearBlockedReason() },
                                    onUnlock = lockedPart?.let { p ->
                                        {
                                            viewModel.toggleFreePartLock(p.id)
                                            viewModel.clearBlockedReason()
                                        }
                                    }
                                )
                            }
                        }

                        if (!showToolModifierSheet && !selectionSlice.isTapeMeasureMode && !showLightingPanel && !showWoodTexturePanel && !showAiAssistPanel && !showAssemblyGuide) {
                            com.bilal.woodworks.ui.components.CameraPresetChipBar(
                                activePreset = viewerSlice.cameraPreset,
                                onSelectPreset = { preset -> viewModel.setCameraPreset(preset) },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 12.dp, bottom = 14.dp, end = 84.dp)
                                    .testTag("editor_2d_view_btn")
                            )

                            if (isFullScreen) {
                                SelectionModifierUpArrowPill(
                                    selectedCount = effectiveSelectedIds.size,
                                    partName = selectedPart?.name,
                                    onClick = { showToolModifierSheet = true },
                                    modifier = Modifier
                                        .widthIn(max = 152.dp)
                                        .padding(bottom = 2.dp)
                                )

                                FloatingActionButton(
                                    onClick = { showAddPartDialog = true },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 14.dp, bottom = 14.dp)
                                        .testTag("editor_fullscreen_add_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.add_custom_part)
                                    )
                                }
                            }
                        }
                        }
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
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )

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
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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

                    if (showArEntrySheet && onOpenArView != null) {
                        com.bilal.woodworks.ui.ar.ArEntryBottomSheet(
                            designTitle = design.title,
                            availability = arAvailability,
                            onAvailabilityChanged = { arAvailability = it },
                            onPermissionReady = {
                                showArEntrySheet = false
                                onOpenArView()
                            },
                            onDismiss = { showArEntrySheet = false }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showToolModifierSheet,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .imePadding()
                    ) {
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
                    }
                }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }

    // Smart Resize Sheet (unified ResizeSheet backed by SmartResizeEngine)
    if (showSmartResizeDialog && design != null) {
        com.bilal.woodworks.core.ui.ResizeSheet(
            design = design,
            selectedPart = null,
            activeUnit = designSlice.activeUnit,
            ratesMap = ratesMap,
            onUnitChange = { viewModel.setActiveUnit(it) },
            onApplyOverallDimensions = { wMm, hMm, dMm, tMm ->
                viewModel.resizeOverall(wMm, hMm, dMm, tMm)
            },
            onDismiss = { showSmartResizeDialog = false }
        )
    }

    // Save As Copy Dialog
    if (showCopyDialog && design != null) {
        var copyTitle by remember { mutableStateOf("${design.title} Copy") }
        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = LocalGlassStyle.current.dialogColor,
            title = { Text(stringResource(R.string.action_copy)) },
            text = {
                OutlinedTextField(
                    value = copyTitle,
                    onValueChange = { copyTitle = it },
                    label = { Text(stringResource(R.string.design_name_label)) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCopyDialog = false
                    scope.launch {
                        val newId = viewModel.saveAsCopy(copyTitle)
                        if (newId != null) {
                            snackbarHostState.showSnackbar(copyCreatedMsg)
                            onCopiedDesign(newId)
                        }
                    }
                }) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCopyDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Rename Design Dialog
    if (showRenameDialog && design != null) {
        var newTitle by remember(design.title) { mutableStateOf(design.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = LocalGlassStyle.current.dialogColor,
            title = { Text(stringResource(R.string.rename_design_title)) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text(stringResource(R.string.rename_design_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_rename_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameCurrentDesign(newTitle)
                        showRenameDialog = false
                    },
                    enabled = newTitle.trim().isNotEmpty(),
                    modifier = Modifier.testTag("editor_rename_confirm_btn")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddPartDialog && design != null) {
        AddFreePartPresetDialog(
            productType = FreeDesignEngine.resolveEffectiveProductType(design),
            starterMode = (design.spec as? ProductSpec.CustomSpec)?.starterMode ?: CustomStarterMode.BLANK,
            initialAutoAdjust = autoAdjustNewParts,
            onDismiss = { showAddPartDialog = false },
            onSelectPreset = { preset, autoAdjust -> viewModel.addFreePart(preset, autoAdjust) }
        )
    }

    if (showConvertFreeDialog && design != null) {
        AlertDialog(
            onDismissRequest = { showConvertFreeDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = LocalGlassStyle.current.dialogColor,
            title = { Text(stringResource(R.string.convert_to_free_design)) },
            text = { Text(stringResource(R.string.convert_free_design_msg)) },
            confirmButton = {
                Button(onClick = {
                    showConvertFreeDialog = false
                    viewModel.convertToFreeDesign()
                }) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConvertFreeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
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
            onAutoConnectTouchingChools = { viewModel.autoConnectAllTouchingChools() }
        )
    }

    if (showEditDimensionsSheet && design != null) {
        val currentSelectedPart = design.parts.firstOrNull { it.id == selectionSlice.selectedPartId }
        EditDimensionsBottomSheet(
            design = design,
            selectedPart = currentSelectedPart,
            activeUnit = designSlice.activeUnit,
            ratesMap = ratesMap,
            onUnitChange = { viewModel.setActiveUnit(it) },
            onApplyPartDimensions = { partId, lMm, wMm, tMm, qty ->
                viewModel.updateSelectedPartDimensions(partId, lMm, wMm, tMm, qty)
            },
            onApplyOverallDimensions = { wMm, hMm, dMm, tMm ->
                viewModel.resizeOverall(wMm, hMm, dMm, tMm)
            },
            onSelectPartColor = { partId, hex ->
                viewModel.updatePartOverride(partId = partId, customColorHex = hex)
            },
            onResetPartColor = { partId ->
                viewModel.updatePartOverride(partId = partId, clearCustomColor = true)
            },
            onApplyMaterialDefaultColor = { materialId, hex ->
                viewModel.updateMaterialDefaultColor(materialId, hex)
            },
            currencySymbol = settings.currencySymbol,
            onUpdateEdgeBanding = { partId, ebSpec ->
                viewModel.updatePartOverride(partId = partId, edgeBanding = ebSpec)
            },
            onUpdateGrainDirection = { partId, grain ->
                viewModel.updatePartOverride(partId = partId, grainDirection = grain)
            },
            onUpdateJointType = { partId, joint ->
                viewModel.updatePartOverride(partId = partId, jointType = joint)
            },
            joineryConnectMode = joinerySlice.joineryConnectMode,
            defaultJointType = joinerySlice.defaultJointType,
            contactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
            onDismiss = { showEditDimensionsSheet = false }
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

    if (joinerySlice.showJointListSheet && design != null) {
        JointListBottomSheet(
            result = joineryResult,
            unitSystem = designSlice.activeUnit,
            onDismiss = { viewModel.setShowJointListSheet(false) },
            onFocusJoint = { joint -> viewModel.requestFocusJoint(joint) },
            onSwapJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
            onConnectAllTouching = { viewModel.autoConnectAllTouchingChools() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.EditorControlsPane(
    design: DesignModel,
    designSlice: DesignState,
    joinerySlice: JoineryState,
    selectionSlice: SelectionState,
    viewerSlice: ViewerState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    autoAdjustNewParts: Boolean,
    onAutoAdjustNewPartsChange: (Boolean) -> Unit,
    onOpenSectionEdit: () -> Unit,
    onOpenMaterialCost: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit,
    onShowAddPartDialog: () -> Unit,
    onShowSmartResizeDialog: () -> Unit,
    onShowConvertFreeDialog: () -> Unit,
    onOpenHardwareCatalog: () -> Unit,
    isArSupported: Boolean,
    onOpenArClick: (() -> Unit)?,
    onSnapshotClick: () -> Unit,
    isAssemblyOpen: Boolean,
    onToggleAssembly: () -> Unit,
    onOpenClientView: (() -> Unit)?,
    onOpenModifierSheet: () -> Unit = {},
    onEnterFullScreen: () -> Unit = {},
    viewModel: EditorViewModel
) {
    if (design.isAiEstimate) {
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_ai_estimate_banner")
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.editor_ai_estimate_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }

    designSlice.revisionNoticeNumber?.let { rev ->
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.revision_notice, rev),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    designSlice.blockedReason?.let { reason ->
        val effIds = if (selectionSlice.selectedPartIds.isNotEmpty()) selectionSlice.selectedPartIds
        else setOfNotNull(selectionSlice.selectedPartId)
        val lockedPart = if (reason is com.bilal.woodworks.domain.model.ResizeBlockedReason.PartIsLocked) {
            design.parts.firstOrNull { it.isLocked && (it.id in effIds || it.name == reason.partName) }
                ?: design.parts.firstOrNull { it.isLocked && it.name == reason.partName }
        } else null
        BlockedReasonBanner(
            reason = reason,
            unitSystem = designSlice.activeUnit,
            onDismiss = { viewModel.clearBlockedReason() },
            onUnlock = lockedPart?.let { p ->
                {
                    viewModel.toggleFreePartLock(p.id)
                    viewModel.clearBlockedReason()
                }
            }
        )
    }

    designSlice.suggestions.forEach { suggestion ->
        ShopSuggestionBanner(
            suggestion = suggestion,
            unitSystem = designSlice.activeUnit,
            onAccept = { viewModel.acceptSuggestion(suggestion) },
            onDismiss = { viewModel.dismissSuggestion(suggestion) }
        )
    }

    Text(
        text = stringResource(
            when {
                selectionSlice.isTapeMeasureMode -> R.string.tape_measure_hint
                selectionSlice.isTransformGizmoMode && (selectionSlice.selectedPartId != null || selectionSlice.selectedPartIds.isNotEmpty()) -> R.string.universal_gizmo_hint
                selectionSlice.isMovePartMode -> R.string.move_nudge_hint
                selectionSlice.isEdgeEditMode -> R.string.edge_edit_hint
                selectionSlice.isPanMode -> R.string.pan_mode_hint
                else -> R.string.gesture_hint_pan_zoom
            }
        ),
        style = MaterialTheme.typography.labelSmall,
        color = if (selectionSlice.isTapeMeasureMode || selectionSlice.isTransformGizmoMode || selectionSlice.isEdgeEditMode || selectionSlice.isMovePartMode || selectionSlice.isPanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Compact 3D Gizmo & Modify quick bar (visible even without entering Fullscreen)
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChip(
                selected = selectionSlice.isTransformGizmoMode,
                onClick = { viewModel.toggleTransformGizmoMode() },
                leadingIcon = { Icon(Icons.Default.Transform, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.tool_universal_gizmo), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_gizmo_all")
            )
        }
        item {
            FilterChip(
                selected = selectionSlice.isMovePartMode,
                onClick = { viewModel.toggleMovePartMode() },
                leadingIcon = { Icon(Icons.Default.ControlCamera, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.tool_move), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_gizmo_move")
            )
        }
        item {
            FilterChip(
                selected = selectionSlice.isEdgeEditMode,
                onClick = { viewModel.toggleEdgeEditMode() },
                leadingIcon = { Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.tool_resizer), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_gizmo_resize")
            )
        }
        item {
            FilterChip(
                selected = selectionSlice.isRotatePartMode,
                onClick = { viewModel.toggleRotatePartMode() },
                leadingIcon = { Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.tool_rotate), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_gizmo_rotate")
            )
        }
        item {
            FilledTonalButton(
                onClick = onOpenModifierSheet,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_modify_btn")
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.modifier_open_btn), maxLines = 1, softWrap = false)
            }
        }
        item {
            OutlinedButton(
                onClick = onEnterFullScreen,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_quick_fullscreen_btn")
            ) {
                Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.tooltip_fullscreen), maxLines = 1, softWrap = false)
            }
        }
    }

    // Exploded View Slider
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.exploded_view), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(12.dp))
            Slider(
                value = viewerSlice.explodedFactor,
                onValueChange = { viewModel.setExplodedFactor(it) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    val isFreeDesign = design.spec is ProductSpec.CustomSpec

    if (isFreeDesign) {
        FreeMaterialPaletteCard(
            autoAdjustNewParts = autoAdjustNewParts,
            onAutoAdjustChange = onAutoAdjustNewPartsChange,
            onAddPrimitive = { prim, auto -> viewModel.addFreePrimitive(prim, auto) },
            onOpenProductPresets = onShowAddPartDialog
        )
    }

    // Primary Workflow Action Grid
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onOpenSectionEdit,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_section_edit")
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(
                    if (isFreeDesign) R.string.free_layout_btn else R.string.compartment_edit_btn
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isFreeDesign) {
            FilledTonalButton(
                onClick = onShowAddPartDialog,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("editor_add_free_part_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.add_custom_part),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            OutlinedButton(
                onClick = onShowSmartResizeDialog,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_smart_resize")
            ) {
                Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Resize W/H/D", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isFreeDesign) {
            OutlinedButton(
                onClick = onShowSmartResizeDialog,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_smart_resize")
            ) {
                Text("Envelope", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        } else {
            OutlinedButton(
                onClick = onShowConvertFreeDialog,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_open_free_design")
            ) {
                Icon(Icons.Default.DesignServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.convert_to_free_design),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Selected Part Inspector (tap any part in 3D!)
    val selectedPart = design.parts.firstOrNull { it.id == selectionSlice.selectedPartId }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedPart == null) {
                Text(
                    text = stringResource(R.string.tap_part_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.selected_part_title)}: ${selectedPart.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedPart.isLocked) {
                        FilledTonalButton(
                            onClick = { viewModel.toggleFreePartLock(selectedPart.id) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("inspector_unlock_part_btn")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.unlock_part), maxLines = 1, softWrap = false)
                        }
                    }
                }
                Text(
                    text = "L: ${selectedPart.lengthMm.roundToInt()}mm × W: ${selectedPart.widthMm.roundToInt()}mm × T: ${selectedPart.thicknessMm.roundToInt()}mm (Qty ${selectedPart.quantity})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenModifierSheet,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inspector_edit_part_modifier_btn")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.modifier_open_btn),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.toggleFreePartLock(selectedPart.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inspector_toggle_lock_btn")
                    ) {
                        Icon(
                            if (selectedPart.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(if (selectedPart.isLocked) R.string.unlock_part else R.string.lock_part),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Material Picker for Selected Part
                val eligibleRates = ratesList.filter {
                    it.category == MaterialCategory.SOLID_WOOD ||
                        it.category == MaterialCategory.SHEET ||
                        it.category == MaterialCategory.GLASS ||
                        it.category == MaterialCategory.MIRROR ||
                        it.category == MaterialCategory.JALI
                }
                var matExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { matExpanded = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Material: ${ratesMap[selectedPart.materialId]?.name ?: selectedPart.materialId}")
                    }
                    DropdownMenu(expanded = matExpanded, onDismissRequest = { matExpanded = false }) {
                        eligibleRates.forEach { r ->
                            DropdownMenuItem(
                                text = { Text("${r.name} (${r.defaultThicknessMm.roundToInt()}mm)") },
                                onClick = {
                                    viewModel.updatePartOverride(
                                        partId = selectedPart.id,
                                        materialId = r.id,
                                        thicknessMm = if (r.defaultThicknessMm > 0) r.defaultThicknessMm else selectedPart.thicknessMm
                                    )
                                    matExpanded = false
                                }
                            )
                        }
                    }
                }

                // Part & Material Color Selector
                val materialDefaultHex = ratesMap[selectedPart.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(selectedPart.materialId, selectedPart.materialCategory)
                val partColorHex = selectedPart.customColorHex ?: materialDefaultHex
                MaterialColorSelectorBlock(
                    category = selectedPart.materialCategory,
                    currentColorHex = partColorHex,
                    defaultColorHex = materialDefaultHex,
                    isUsingCustomPartOverride = selectedPart.customColorHex != null,
                    onSelectColorHex = { hex ->
                        viewModel.updatePartOverride(partId = selectedPart.id, customColorHex = hex)
                    },
                    onResetDefault = {
                        viewModel.updatePartOverride(partId = selectedPart.id, clearCustomColor = true)
                    },
                    showApplyToAllMaterialOption = ratesMap.containsKey(selectedPart.materialId),
                    onApplyAsMaterialDefault = { hex ->
                        viewModel.updateMaterialDefaultColor(selectedPart.materialId, hex)
                        viewModel.updatePartOverride(partId = selectedPart.id, clearCustomColor = true)
                    }
                )

                // Wood Grain Direction (Horizontal / Vertical / Auto) for accurate cut list optimization
                if (supportsGrainDirection(selectedPart)) {
                    val effectiveSelectedCount = if (selectionSlice.selectedPartIds.isNotEmpty()) {
                        selectionSlice.selectedPartIds.size
                    } else 1
                    GrainDirectionToggleCard(
                        currentGrain = selectedPart.grainDirection,
                        selectedPartsCount = effectiveSelectedCount,
                        onSelectGrain = { grain ->
                            viewModel.updatePartOverride(selectedPart.id, grainDirection = grain)
                        },
                        onApplyToAllSelected = { grain ->
                            viewModel.setSelectionGrainDirection(grain)
                        },
                        testTagPrefix = "editor_grain_toggle"
                    )
                }

                val cachedJoinery by viewModel.joineryResult.collectAsStateWithLifecycle()
                val relatedJoint = remember(cachedJoinery.joints, selectedPart.id) {
                    cachedJoinery.joints.firstOrNull {
                        it.tenonPartId == selectedPart.id || it.mortisePartId == selectedPart.id
                    }
                }
                val partImpactLine = remember(cachedJoinery.joints, selectedPart.id, selectedPart.name, selectedPart.jointType) {
                    val ownTenons = cachedJoinery.joints.filter { it.tenonPartId == selectedPart.id }
                    if (ownTenons.isNotEmpty()) {
                        val avgDepth = ownTenons.map { it.tenonDepthMm }.average()
                        FrameJoineryEngine.formatCutListImpactLine(
                            partName = selectedPart.name,
                            jointType = ownTenons.first().jointType,
                            tenonDepthMm = avgDepth,
                            endCount = ownTenons.size
                        )
                    } else if (selectedPart.jointType.spec.requiredHardware.isNotEmpty()) {
                        FrameJoineryEngine.formatCutListImpactLine(
                            partName = selectedPart.name,
                            jointType = selectedPart.jointType,
                            tenonDepthMm = 0.0,
                            endCount = 1
                        )
                    } else null
                }

                if (cachedJoinery.warnings.isNotEmpty()) {
                    JointWarningChipsRow(
                        warnings = cachedJoinery.warnings,
                        onTapWarning = { warn ->
                            viewModel.selectPart(warn.partId)
                            viewModel.setShowJointListSheet(true)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.setShowJointListSheet(true) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("editor_open_joint_list_btn")
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.joint_list_btn, cachedJoinery.joints.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.autoConnectAllTouchingChools() },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("editor_connect_all_joints_btn")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.joint_connect_all_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Unified 33-Type Woodworking Joint Picker (Chool / Saal)
                if (supportsWoodJointType(selectedPart)) {
                    val effectiveSelectedCount = if (selectionSlice.selectedPartIds.isNotEmpty()) {
                        selectionSlice.selectedPartIds.size
                    } else 1
                    val smartSuggestion = remember(relatedJoint, selectedPart, joinerySlice.myWorkshopTools, joinerySlice.showAdvancedJoints) {
                        val partnerId = relatedJoint?.let { j ->
                            if (j.tenonPartId == selectedPart.id) j.mortisePartId else j.tenonPartId
                        } ?: return@remember null
                        val partner = designSlice.design?.parts?.firstOrNull { it.id == partnerId } ?: return@remember null
                        com.bilal.woodworks.domain.calc.JointRuleEngine.suggestJoint(
                            partA = selectedPart,
                            partB = partner,
                            contactKind = relatedJoint.contactKind,
                            myTools = joinerySlice.myWorkshopTools,
                            showAdvanced = joinerySlice.showAdvancedJoints
                        )
                    }
                    WoodJointSelectorCard(
                        currentJoint = selectedPart.jointType,
                        selectedPartsCount = effectiveSelectedCount,
                        onSelectJoint = { joint ->
                            viewModel.updatePartOverride(selectedPart.id, jointType = joint)
                        },
                        onApplyToAllSelected = { joint ->
                            viewModel.setSelectionJointType(joint)
                        },
                        whyThisJointText = relatedJoint?.selectionReason,
                        onSwapChoolSaal = relatedJoint?.let { j ->
                            { viewModel.swapChoolJoint(j.tenonPartId, j.mortisePartId) }
                        },
                        cutListImpactLine = partImpactLine,
                        isPreviewing = joinerySlice.previewGhostJoint != null &&
                            joinerySlice.previewGhostJoint?.id == relatedJoint?.id,
                        onTogglePreview = relatedJoint?.let { j ->
                            {
                                if (joinerySlice.previewGhostJoint?.id == j.id) {
                                    viewModel.clearPreviewGhostJoint()
                                } else {
                                    viewModel.setPreviewGhostJoint(j)
                                }
                            }
                        },
                        showAdvancedJoints = joinerySlice.showAdvancedJoints,
                        onToggleAdvancedJoints = { viewModel.setShowAdvancedJoints(it) },
                        suggestion = smartSuggestion,
                        computedSpecText = relatedJoint?.computedParams?.summarySpecText,
                        testTagPrefix = "editor_joint_selector"
                    )
                }

                // Edge Banding (PVC / Wood Veneer Strip & Sides Selector)
                if (EdgeBandingCatalog.supportsEdgeBanding(selectedPart)) {
                    val effectiveSelectedCount = if (selectionSlice.selectedPartIds.isNotEmpty()) {
                        selectionSlice.selectedPartIds.size
                    } else 1
                    EdgeBandingSelectorCard(
                        part = selectedPart,
                        ratesMap = ratesMap,
                        currencySymbol = currencySymbol,
                        unitSystem = designSlice.activeUnit,
                        selectedPartsCount = effectiveSelectedCount,
                        onUpdateEdgeBanding = { ebSpec ->
                            viewModel.updatePartOverride(selectedPart.id, edgeBanding = ebSpec)
                        },
                        onApplyToAllSelected = { ebSpec ->
                            viewModel.applyEdgeBandingToSelection(ebSpec)
                        }
                    )
                }

                // Hardware & Joinery Attachments Summary for Selected Part
                HorizontalDivider()
                val partAttachments = remember(design.hardwareAttachments, selectedPart.id) {
                    design.hardwareAttachments.filter { it.partId == selectedPart.id }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.hardware_catalog_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (partAttachments.isEmpty()) {
                                stringResource(R.string.hw_part_no_attachments)
                            } else {
                                stringResource(R.string.hw_part_attachments_count, partAttachments.size)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenHardwareCatalog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("inspector_attach_hardware_btn")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.hw_open_catalog_btn),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Chool & Hole Joinery Setup & Swap for Selected Part
                HorizontalDivider()
                SelectedPartChoolJoineryCard(
                    design = design,
                    selectedPart = selectedPart,
                    joineryConnectMode = joinerySlice.joineryConnectMode,
                    defaultJointType = joinerySlice.defaultJointType,
                    contactToleranceMm = joinerySlice.jointContactToleranceMm.toDouble(),
                    isPeekActive = viewerSlice.explodedFactor > 0.05f,
                    onTogglePeek = { viewModel.toggleChoolPeek() },
                    onSwapJoint = { tId, mId -> viewModel.swapChoolJoint(tId, mId) },
                    onSetPlainButt = { idA, idB -> viewModel.assignChoolJoint(idA, idB, ChoolJointOverrideMode.PLAIN_BUTT) },
                    onOpenSetupDialog = { cand -> viewModel.openChoolAttachPromptForCandidate(cand) }
                )

                // Phase 3 Free Design Live 3D Geometry Controls (move 3D, auto-adjust, nudge, snap, orient, duplicate, mirror, resize)
                val customSpec = design.spec as? ProductSpec.CustomSpec
                if (customSpec != null) {
                    HorizontalDivider()
                    FreePartGeometryControls(
                        part = selectedPart,
                        spec = customSpec,
                        unitSystem = designSlice.activeUnit,
                        viewModel = viewModel,
                        isMovePartMode = selectionSlice.isMovePartMode,
                        onToggleMovePartMode = { viewModel.toggleMovePartMode() },
                        showDimensionsEditor = true
                    )
                }
            }
        }
    }
}
