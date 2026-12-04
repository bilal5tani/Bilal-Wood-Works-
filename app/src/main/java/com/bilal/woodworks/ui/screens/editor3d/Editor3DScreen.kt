package com.bilal.woodworks.ui.screens.editor3d

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.CustomStarterMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.SnapTarget
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.components.*
import com.bilal.woodworks.ui.screens.compartment.AddFreePartPresetDialog
import com.bilal.woodworks.ui.screens.compartment.FreeMaterialPaletteCard
import com.bilal.woodworks.ui.screens.compartment.FreePartGeometryControls
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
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
    onCopiedDesign: (String) -> Unit
) {
    val design = uiState.design
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var snapshotTrigger by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showSmartResizeDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showAddPartDialog by remember { mutableStateOf(false) }
    var showConvertFreeDialog by remember { mutableStateOf(false) }
    var showViewerSettingsSheet by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var isTrayExpanded by remember { mutableStateOf(true) }
    var autoAdjustNewParts by remember { mutableStateOf(true) }

    val snapshotSavedMsg = stringResource(R.string.snapshot_saved)
    val copyCreatedMsg = stringResource(R.string.copy_created)

    BackHandler(enabled = isFullScreen) {
        isFullScreen = false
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
                TopAppBar(
                    title = {
                        Column {
                            Text(design?.title ?: stringResource(R.string.editor_title), maxLines = 1)
                            uiState.costBreakdown?.let { cost ->
                                val delta = uiState.costDelta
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
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = uiState.canUndo,
                            modifier = Modifier.testTag("editor_undo_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.action_undo))
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = uiState.canRedo,
                            modifier = Modifier.testTag("editor_redo_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.action_redo))
                        }
                        IconButton(
                            onClick = { showCopyDialog = true },
                            modifier = Modifier.testTag("editor_save_copy_btn")
                        ) {
                            Icon(Icons.Default.FileCopy, contentDescription = stringResource(R.string.action_copy))
                        }
                    }
                )
            }

            if (uiState.isLoading || design == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val selectedPart = design.parts.firstOrNull { it.id == uiState.selectedPartId }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (isFullScreen) Modifier.windowInsetsPadding(WindowInsets.systemBars)
                            else Modifier.windowInsetsPadding(WindowInsets.navigationBars)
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
                                        uiState = uiState,
                                        ratesList = ratesList,
                                        ratesMap = ratesMap,
                                        autoAdjustNewParts = autoAdjustNewParts,
                                        onAutoAdjustNewPartsChange = { autoAdjustNewParts = it },
                                        onOpenSectionEdit = onOpenSectionEdit,
                                        onOpenMaterialCost = onOpenMaterialCost,
                                        onOpenCuttingLayout = onOpenCuttingLayout,
                                        onOpenQuotation = onOpenQuotation,
                                        onShowAddPartDialog = { showAddPartDialog = true },
                                        onShowSmartResizeDialog = { showSmartResizeDialog = true },
                                        onShowConvertFreeDialog = { showConvertFreeDialog = true },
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
                                        uiState = uiState,
                                        ratesList = ratesList,
                                        ratesMap = ratesMap,
                                        autoAdjustNewParts = autoAdjustNewParts,
                                        onAutoAdjustNewPartsChange = { autoAdjustNewParts = it },
                                        onOpenSectionEdit = onOpenSectionEdit,
                                        onOpenMaterialCost = onOpenMaterialCost,
                                        onOpenCuttingLayout = onOpenCuttingLayout,
                                        onOpenQuotation = onOpenQuotation,
                                        onShowAddPartDialog = { showAddPartDialog = true },
                                        onShowSmartResizeDialog = { showSmartResizeDialog = true },
                                        onShowConvertFreeDialog = { showConvertFreeDialog = true },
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
                    val readoutBottomOffset = when {
                        isTrayExpanded && isFullScreen -> 236.dp
                        isTrayExpanded -> 178.dp
                        uiState.isMovePartMode && isCustomDesign && selectedPart != null -> 118.dp
                        else -> 64.dp
                    }

                    // Single persistent SceneView3DViewport across normal & fullscreen states so Filament SurfaceView is never torn down on toggle
                    SceneView3DViewport(
                        design = design,
                        engine = engine,
                        rates = ratesMap,
                        selectedPartId = uiState.selectedPartId,
                        selectedCompartmentId = uiState.selectedCompartmentId,
                        doorsOpen = uiState.doorsOpen,
                        explodedFactor = uiState.explodedFactor,
                        showDimensions = uiState.showDimensions,
                        cameraPreset = uiState.cameraPreset,
                        unitSystem = uiState.activeUnit,
                        onPartTapped = { partId -> viewModel.selectPart(partId) },
                        onSnapshotReady = { trigger -> snapshotTrigger = trigger },
                        onBitmapCaptured = { bmp ->
                            scope.launch {
                                viewModel.savePreviewBitmap(context, bmp)
                                snackbarHostState.showSnackbar(snapshotSavedMsg)
                            }
                        },
                        isFullScreen = isFullScreen,
                        onToggleFullScreen = { isFullScreen = !isFullScreen },
                        isWireframeMode = uiState.isWireframeMode,
                        isEdgeEditMode = uiState.isEdgeEditMode,
                        isMovePartMode = uiState.isMovePartMode,
                        showGrid = uiState.viewerShowGrid,
                        gridSpacingMm = uiState.viewerGridSpacingMm,
                        showAxes = uiState.viewerShowAxes,
                        viewportTheme = uiState.viewerTheme,
                        lightingBrightness = uiState.viewerLightingBrightness,
                        cameraSensitivity = uiState.viewerCameraSensitivity,
                        liveReadoutBottomOffset = readoutBottomOffset,
                        focusPartTrigger = uiState.focusPartTrigger,
                        resetCameraTrigger = uiState.resetCameraTrigger,
                        onCommitEdgeResize = { partId, nw, nh, nd, ncx, ncy, ncz ->
                            viewModel.resizePartByEdgeDrag(partId, nw, nh, nd, ncx, ncy, ncz)
                        },
                        onCommitPartMove = { partId, xMm, yMm, zMm ->
                            viewModel.moveFreePartTo(partId, xMm, yMm, zMm)
                        },
                        modifier = viewportModifier
                    ) {
                        ViewerOverlayDock(
                            uiState = uiState,
                            selectedPart = selectedPart,
                            isCustomDesign = isCustomDesign,
                            hasDoors = hasDoors,
                            hasDrawers = hasDrawers,
                            isFullScreen = isFullScreen,
                            isTrayExpanded = isTrayExpanded,
                            onToggleTray = { isTrayExpanded = !isTrayExpanded },
                            onSelectOrbitTool = { viewModel.selectOrbitTool() },
                            onToggleMovePartMode = {
                                if (uiState.selectedPartId == null) {
                                    design.parts.firstOrNull()?.id?.let { viewModel.selectPart(it) }
                                }
                                viewModel.toggleMovePartMode()
                            },
                            onToggleEdgeEditMode = { viewModel.toggleEdgeEditMode() },
                            onToggleWireframeMode = { viewModel.toggleWireframeMode() },
                            onSelectCameraPreset = { viewModel.setCameraPreset(it) },
                            onToggleDoorsOpen = { viewModel.toggleDoorsOpen() },
                            onZoomSelectedPart = { viewModel.requestZoomToSelectedPart() },
                            onResetView = { viewModel.requestResetCameraView() },
                            onToggleGrid = { viewModel.setViewerShowGrid(!uiState.viewerShowGrid) },
                            onToggleDimensions = { viewModel.toggleDimensions() },
                            onCaptureSnapshot = { snapshotTrigger?.invoke() },
                            onToggleFullScreen = { isFullScreen = !isFullScreen },
                            onOpenViewerSettings = { showViewerSettingsSheet = true },
                            onExplodedChange = { viewModel.setExplodedFactor(it) },
                            onNudgeMovePart = { dx, dy, dz ->
                                selectedPart?.let { viewModel.nudgeFreePart(it.id, dxMm = dx, dyMm = dy, dzMm = dz) }
                            },
                            onAutoAdjustMovePart = {
                                selectedPart?.let { viewModel.autoAdjustFreePart(it.id) }
                            },
                            onFloorSnapMovePart = {
                                selectedPart?.let { viewModel.snapFreePart(it.id, SnapTarget.FLOOR) }
                            }
                        )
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

    // Smart Resize Dialog
    if (showSmartResizeDialog && design != null) {
        var unit by remember { mutableStateOf(uiState.activeUnit) }
        var wMm by remember(design) { mutableDoubleStateOf(design.spec.overallWidthMm) }
        var hMm by remember(design) { mutableDoubleStateOf(design.spec.overallHeightMm) }
        var dMm by remember(design) { mutableDoubleStateOf(design.spec.overallDepthMm) }
        var tMm by remember(design) { mutableDoubleStateOf(design.spec.primaryThicknessMm) }

        AlertDialog(
            onDismissRequest = { showSmartResizeDialog = false },
            title = { Text("Smart Parametric Resize") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UnitSelectorRow(unit, onSelectUnit = { unit = it })
                    UnitDimensionInput(stringResource(R.string.dim_width), wMm, unit, { wMm = it }, testTagPrefix = "resize_w")
                    UnitDimensionInput(stringResource(R.string.dim_height), hMm, unit, { hMm = it }, testTagPrefix = "resize_h")
                    UnitDimensionInput(stringResource(R.string.dim_depth), dMm, unit, { dMm = it }, testTagPrefix = "resize_d")
                    UnitDimensionInput(stringResource(R.string.dim_thickness), tMm, unit, { tMm = it }, testTagPrefix = "resize_t")
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setActiveUnit(unit)
                    viewModel.resizeOverall(wMm, hMm, dMm, tMm)
                    showSmartResizeDialog = false
                }) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSmartResizeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Save As Copy Dialog
    if (showCopyDialog && design != null) {
        var copyTitle by remember { mutableStateOf("${design.title} Copy") }
        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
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
            uiState = uiState,
            customSpec = design.spec as? ProductSpec.CustomSpec,
            onDismiss = { showViewerSettingsSheet = false },
            onSetShowGrid = { viewModel.setViewerShowGrid(it) },
            onSetGridSpacingMm = { viewModel.setViewerGridSpacingMm(it) },
            onSetShowAxes = { viewModel.setViewerShowAxes(it) },
            onToggleDimensions = { viewModel.toggleDimensions() },
            onSetViewportTheme = { viewModel.setViewerTheme(it) },
            onSetLightingBrightness = { viewModel.setViewerLightingBrightness(it) },
            onSetCameraSensitivity = { viewModel.setViewerCameraSensitivity(it) },
            onToggleSnapEnabled = { viewModel.updateFreeSnapConfig(snapEnabled = it) },
            onSetSnapGridMm = { viewModel.updateFreeSnapConfig(snapGridMm = it) },
            onResetView = { viewModel.requestResetCameraView() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.EditorControlsPane(
    design: DesignModel,
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    autoAdjustNewParts: Boolean,
    onAutoAdjustNewPartsChange: (Boolean) -> Unit,
    onOpenSectionEdit: () -> Unit,
    onOpenMaterialCost: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit,
    onShowAddPartDialog: () -> Unit,
    onShowSmartResizeDialog: () -> Unit,
    onShowConvertFreeDialog: () -> Unit,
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

    uiState.revisionNoticeNumber?.let { rev ->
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

    uiState.blockedReason?.let { reason ->
        BlockedReasonBanner(
            reason = reason,
            unitSystem = uiState.activeUnit,
            onDismiss = { viewModel.clearBlockedReason() }
        )
    }

    uiState.suggestions.forEach { suggestion ->
        ShopSuggestionBanner(
            suggestion = suggestion,
            unitSystem = uiState.activeUnit,
            onAccept = { viewModel.acceptSuggestion(suggestion) },
            onDismiss = { viewModel.dismissSuggestion(suggestion) }
        )
    }

    Text(
        text = stringResource(
            when {
                uiState.isMovePartMode -> R.string.move_nudge_hint
                uiState.isEdgeEditMode -> R.string.edge_edit_hint
                else -> R.string.gesture_hint_pan_zoom
            }
        ),
        style = MaterialTheme.typography.labelSmall,
        color = if (uiState.isEdgeEditMode || uiState.isMovePartMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )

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
                value = uiState.explodedFactor,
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
        FilledTonalButton(
            onClick = onOpenMaterialCost,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_material_cost")
        ) {
            Text(
                stringResource(R.string.material_cost_btn),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = onOpenCuttingLayout,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_cutting_layout")
        ) {
            Text(
                stringResource(R.string.cutting_layout_btn),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Button(
            onClick = onOpenQuotation,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_quotation_pdf")
        ) {
            Text(
                stringResource(R.string.quotation_btn),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    // Selected Part Inspector (tap any part in 3D!)
    val selectedPart = design.parts.firstOrNull { it.id == uiState.selectedPartId }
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
                Text(
                    text = "${stringResource(R.string.selected_part_title)}: ${selectedPart.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "L: ${selectedPart.lengthMm.roundToInt()}mm × W: ${selectedPart.widthMm.roundToInt()}mm × T: ${selectedPart.thicknessMm.roundToInt()}mm (Qty ${selectedPart.quantity})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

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

                // Grain Direction
                Text(stringResource(R.string.grain_direction_label), style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GrainDirection.entries.forEach { grain ->
                        FilterChip(
                            selected = selectedPart.grainDirection == grain,
                            onClick = {
                                viewModel.updatePartOverride(selectedPart.id, grainDirection = grain)
                            },
                            label = {
                                Text(
                                    grain.name.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                // Edge Banding Toggles
                if (selectedPart.materialCategory == MaterialCategory.SHEET) {
                    Text(stringResource(R.string.edge_banding_label), style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val eb = selectedPart.edgeBanding
                        FilterChip(
                            selected = eb.top,
                            onClick = { viewModel.updatePartOverride(selectedPart.id, edgeBanding = eb.copy(top = !eb.top)) },
                            label = { Text("Top", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = eb.bottom,
                            onClick = { viewModel.updatePartOverride(selectedPart.id, edgeBanding = eb.copy(bottom = !eb.bottom)) },
                            label = { Text("Bottom", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = eb.left,
                            onClick = { viewModel.updatePartOverride(selectedPart.id, edgeBanding = eb.copy(left = !eb.left)) },
                            label = { Text("Left", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = eb.right,
                            onClick = { viewModel.updatePartOverride(selectedPart.id, edgeBanding = eb.copy(right = !eb.right)) },
                            label = { Text("Right", maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Phase 3 Free Design Live 3D Geometry Controls (move 3D, auto-adjust, nudge, snap, orient, duplicate, mirror, resize)
                val customSpec = design.spec as? ProductSpec.CustomSpec
                if (customSpec != null) {
                    HorizontalDivider()
                    FreePartGeometryControls(
                        part = selectedPart,
                        spec = customSpec,
                        unitSystem = uiState.activeUnit,
                        viewModel = viewModel,
                        isMovePartMode = uiState.isMovePartMode,
                        onToggleMovePartMode = { viewModel.toggleMovePartMode() },
                        showDimensionsEditor = true
                    )
                }
            }
        }
    }
}
