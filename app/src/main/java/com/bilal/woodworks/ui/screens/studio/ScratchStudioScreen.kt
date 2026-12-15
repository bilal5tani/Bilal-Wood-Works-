package com.bilal.woodworks.ui.screens.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import com.bilal.woodworks.domain.model.FreePrimitiveType
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.HardwareJoinerySideDrawer
import com.bilal.woodworks.ui.components.MaterialLibrarySideDrawer
import com.bilal.woodworks.ui.components.SceneView3DViewport
import com.bilal.woodworks.ui.components.ViewerSettingsBottomSheet
import com.bilal.woodworks.ui.viewmodel.CameraPreset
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
    onOpenQuotation: () -> Unit
) {
    val design = uiState.design
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(StudioDockTab.CREATE) }
    var isDockExpanded by remember { mutableStateOf(true) }
    var autoAdjustNewParts by remember { mutableStateOf(true) }
    var showViewerSettingsSheet by remember { mutableStateOf(false) }
    var showMaterialLibraryDrawer by remember { mutableStateOf(false) }
    var showHardwareDrawer by remember { mutableStateOf(false) }
    var showCameraBar by remember { mutableStateOf(false) }
    var isAdditiveMarquee by remember { mutableStateOf(false) }
    var snapshotTrigger by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingCutPrimitive by remember { mutableStateOf<FreePrimitiveType?>(null) }

    val snapshotSavedMsg = stringResource(R.string.snapshot_saved)

    BackHandler(enabled = !isDockExpanded) {
        isDockExpanded = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Studio Bar: Back, Title + Live Cost, Undo/Redo, Cut List, Quote PDF, Settings
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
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
                        modifier = Modifier
                            .size(44.dp)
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val costStr = uiState.costBreakdown?.let {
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
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = uiState.canUndo,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("studio_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.action_undo), modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = uiState.canRedo,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("studio_redo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.action_redo), modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onOpenCuttingLayout,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("studio_cutting_btn")
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = stringResource(R.string.cutting_layout_btn), modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onOpenQuotation,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("studio_quotation_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.quotation_btn), modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { showViewerSettingsSheet = true },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("studio_settings_btn")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.viewer_settings_btn), modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (uiState.isLoading || design == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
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
                val selectedPart = design.parts.firstOrNull { it.id == uiState.selectedPartId }
                val effectiveSelectedIds = remember(uiState.selectedPartIds, uiState.selectedPartId) {
                    if (uiState.selectedPartIds.isNotEmpty()) uiState.selectedPartIds else setOfNotNull(uiState.selectedPartId)
                }
                val isGroupMulti = effectiveSelectedIds.size > 1
                val density = LocalDensity.current
                var bottomOverlayHeightDp by remember { mutableStateOf(296.dp) }

                // Constant-size 3D Workspace Box: bottom dock & rotate strip overlay without resizing SurfaceView
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    SceneView3DViewport(
                        design = design,
                        engine = engine,
                        rates = ratesMap,
                        selectedPartId = uiState.selectedPartId,
                        selectedPartIds = effectiveSelectedIds,
                        selectedCompartmentId = uiState.selectedCompartmentId,
                        doorsOpen = uiState.doorsOpen,
                        explodedFactor = uiState.explodedFactor,
                        showDimensions = uiState.showDimensions,
                        showAllPartsDimensions = uiState.showAllPartsDimensions,
                        cameraPreset = uiState.cameraPreset,
                        unitSystem = uiState.activeUnit,
                        onPartTapped = { partId ->
                            viewModel.selectPart(partId)
                        },
                        onPartLongPressed = { partId ->
                            viewModel.longPressSelectPart(partId)
                        },
                        onSnapshotReady = { trigger -> snapshotTrigger = trigger },
                        onBitmapCaptured = { bmp ->
                            scope.launch {
                                viewModel.savePreviewBitmap(context, bmp)
                                snackbarHostState.showSnackbar(snapshotSavedMsg)
                            }
                        },
                        isFullScreen = true,
                        isWireframeMode = uiState.isWireframeMode,
                        isTransformGizmoMode = uiState.isTransformGizmoMode,
                        isEdgeEditMode = uiState.isEdgeEditMode,
                        isMovePartMode = uiState.isMovePartMode,
                        isRotatePartMode = uiState.isRotatePartMode,
                        isPanMode = uiState.isPanMode,
                        isMultiSelectMode = uiState.isMultiSelectMode,
                        isAdditiveMarquee = isAdditiveMarquee,
                        showGrid = uiState.viewerShowGrid,
                        gridSpacingMm = uiState.viewerGridSpacingMm,
                        showAxes = uiState.viewerShowAxes,
                        viewportTheme = uiState.viewerTheme,
                        lightingBrightness = uiState.viewerLightingBrightness,
                        cameraSensitivity = uiState.viewerCameraSensitivity,
                        liveReadoutBottomOffset = bottomOverlayHeightDp + 10.dp,
                        focusPartTrigger = uiState.focusPartTrigger,
                        resetCameraTrigger = uiState.resetCameraTrigger,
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
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val isOrbitActive = !uiState.isTransformGizmoMode &&
                            !uiState.isMovePartMode &&
                            !uiState.isEdgeEditMode &&
                            !uiState.isRotatePartMode &&
                            !uiState.isPanMode &&
                            !uiState.isMultiSelectMode
                        val addItemFirstMsg = stringResource(R.string.rotate_add_item_first)

                        // TOP-LEFT: Vertical 3ds Max Transform Toolbar (Orbit, Pan, Multi-Select, All-in-One Gizmo, Move Nudge, Edge Resize) + HUD beside it
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 8.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 4.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FilledTonalIconToggleButton(
                                        checked = isOrbitActive,
                                        onCheckedChange = { viewModel.selectOrbitTool() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_orbit")
                                    ) {
                                        Icon(Icons.Default.Cached, contentDescription = stringResource(R.string.tool_orbit_cam), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isPanMode,
                                        onCheckedChange = { viewModel.togglePanMode() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_pan")
                                    ) {
                                        Icon(Icons.Default.PanTool, contentDescription = stringResource(R.string.tool_pan), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isMultiSelectMode,
                                        onCheckedChange = { viewModel.toggleMultiSelectMode() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_multiselect")
                                    ) {
                                        Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.tool_multi_select), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isTransformGizmoMode,
                                        onCheckedChange = {
                                            if (design.parts.isEmpty()) {
                                                activeTab = StudioDockTab.CREATE
                                                isDockExpanded = true
                                                scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                            } else {
                                                viewModel.toggleTransformGizmoMode()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_universal_gizmo")
                                    ) {
                                        Icon(Icons.Default.Transform, contentDescription = stringResource(R.string.tool_universal_gizmo), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isMovePartMode,
                                        onCheckedChange = {
                                            if (design.parts.isEmpty()) {
                                                activeTab = StudioDockTab.CREATE
                                                isDockExpanded = true
                                                scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                            } else {
                                                viewModel.toggleMovePartMode()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_move")
                                    ) {
                                        Icon(Icons.Default.ControlCamera, contentDescription = stringResource(R.string.tool_move), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isEdgeEditMode,
                                        onCheckedChange = {
                                            if (design.parts.isEmpty()) {
                                                activeTab = StudioDockTab.CREATE
                                                isDockExpanded = true
                                                scope.launch { snackbarHostState.showSnackbar(addItemFirstMsg) }
                                            } else {
                                                if (uiState.selectedPartId == null) {
                                                    viewModel.selectPart(design.parts.first().id)
                                                }
                                                viewModel.toggleEdgeEditMode()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_tool_scale")
                                    ) {
                                        Icon(Icons.Default.OpenInFull, contentDescription = stringResource(R.string.tool_scale), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (uiState.isMultiSelectMode || isGroupMulti) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(12.dp),
                                    tonalElevation = 4.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier.testTag("studio_multiselect_hud")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        if (uiState.isMultiSelectMode) {
                                            FilterChip(
                                                selected = isAdditiveMarquee,
                                                onClick = { isAdditiveMarquee = !isAdditiveMarquee },
                                                label = { Text(stringResource(R.string.multi_select_add_mode), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                                modifier = Modifier
                                                    .height(28.dp)
                                                    .testTag("studio_marquee_add_btn")
                                            )
                                        }
                                        if (design.parts.size > 1) {
                                            TextButton(
                                                onClick = { viewModel.selectAllParts() },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 32.dp, minHeight = 28.dp)
                                                    .height(28.dp)
                                                    .testTag("studio_select_all_btn")
                                            ) {
                                                Text(stringResource(R.string.select_all_parts), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (effectiveSelectedIds.isNotEmpty()) {
                                            TextButton(
                                                onClick = { viewModel.clearSelection() },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 32.dp, minHeight = 28.dp)
                                                    .height(28.dp)
                                                    .testTag("studio_clear_sel_btn")
                                            ) {
                                                Text(stringResource(R.string.clear_selection), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            } else if (selectedPart != null) {
                                val lStr = UnitConverter.format(selectedPart.lengthMm, uiState.activeUnit)
                                val wStr = UnitConverter.format(selectedPart.widthMm, uiState.activeUnit)
                                val tStr = UnitConverter.format(selectedPart.thicknessMm, uiState.activeUnit)
                                Surface(
                                    onClick = {
                                        activeTab = StudioDockTab.MODIFY
                                        isDockExpanded = true
                                    },
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier.widthIn(max = 210.dp)
                                ) {
                                    Text(
                                        text = "${selectedPart.name}: $lStr × $wStr × $tStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // TOP-RIGHT: Quick Part & Camera Utilities (Duplicate, Delete, Wireframe, Camera Views, Snapshot, Reset)
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 8.dp, top = 8.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 4.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (effectiveSelectedIds.isNotEmpty()) {
                                        val hasUnlocked = design.parts.any { it.id in effectiveSelectedIds && !it.isLocked }
                                        FilledTonalIconButton(
                                            onClick = { viewModel.duplicateSelectedPartsGroup() },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("studio_quick_duplicate")
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = stringResource(if (isGroupMulti) R.string.group_duplicate else R.string.action_duplicate),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        FilledTonalIconButton(
                                            onClick = { viewModel.deleteSelectedPart() },
                                            enabled = hasUnlocked,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            ),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("studio_quick_delete")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = stringResource(if (isGroupMulti) R.string.group_delete else R.string.action_delete),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = showMaterialLibraryDrawer,
                                        onCheckedChange = {
                                            val next = !showMaterialLibraryDrawer
                                            showMaterialLibraryDrawer = next
                                            if (next) showHardwareDrawer = false
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_material_library_btn")
                                    ) {
                                        Icon(Icons.Default.Texture, contentDescription = stringResource(R.string.material_library_title), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = showHardwareDrawer,
                                        onCheckedChange = {
                                            val next = !showHardwareDrawer
                                            showHardwareDrawer = next
                                            if (next) showMaterialLibraryDrawer = false
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("studio_hardware_catalog_btn")
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = stringResource(R.string.hardware_catalog_title), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = uiState.isWireframeMode,
                                        onCheckedChange = { viewModel.toggleWireframeMode() },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Default.ViewInAr, contentDescription = stringResource(R.string.toggle_wireframe), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconToggleButton(
                                        checked = showCameraBar,
                                        onCheckedChange = { showCameraBar = !showCameraBar },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = stringResource(R.string.view_3d), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconButton(
                                        onClick = { snapshotTrigger?.invoke() },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = stringResource(R.string.capture_snapshot), modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconButton(
                                        onClick = { viewModel.requestResetCameraView() },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Default.RestartAlt, contentDescription = stringResource(R.string.reset_3d_view), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showCameraBar) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CameraPreset.entries.forEach { preset ->
                                            val labelRes = when (preset) {
                                                CameraPreset.ISOMETRIC -> R.string.view_3d
                                                CameraPreset.PERSPECTIVE -> R.string.view_perspective
                                                CameraPreset.TOP -> R.string.view_top
                                                CameraPreset.LEFT -> R.string.view_left
                                                CameraPreset.RIGHT -> R.string.view_right
                                                CameraPreset.BOTTOM -> R.string.view_bottom
                                                CameraPreset.FRONT -> R.string.view_front
                                            }
                                            FilterChip(
                                                selected = uiState.cameraPreset == preset,
                                                onClick = { viewModel.setCameraPreset(preset) },
                                                label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                                modifier = Modifier.height(32.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (design.parts.isEmpty() && (!uiState.isSimpleCarpenterMode || !isDockExpanded)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_scratch_hint),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Bottom Overlay Column (Rotate Strip + Blocked Banner + Collapsible 3ds Max Dock)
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
                        uiState.blockedReason?.let { reason ->
                            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                com.bilal.woodworks.ui.components.BlockedReasonBanner(
                                    reason = reason,
                                    unitSystem = uiState.activeUnit,
                                    onDismiss = { viewModel.clearBlockedReason() }
                                )
                            }
                        }

                        // Bottom Collapsible Dock: Simple Carpenter Mode <-> Pro 3D Mode
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            tonalElevation = 6.dp,
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Top Dock Strip: 1-Line Carpenter Coach Hint + Simple/Pro 3D Pill + Collapse Arrow
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val coachText = when {
                                        !uiState.isSimpleCarpenterMode -> stringResource(R.string.create_materials_title)
                                        design.parts.isEmpty() -> stringResource(R.string.carpenter_hint_empty)
                                        selectedPart != null -> stringResource(R.string.carpenter_hint_selected, selectedPart.name)
                                        else -> stringResource(R.string.carpenter_hint_has_parts)
                                    }
                                    Text(
                                        text = coachText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.isSimpleCarpenterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (uiState.isSimpleCarpenterMode) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                        modifier = Modifier.testTag("studio_mode_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = { viewModel.setSimpleCarpenterMode(true) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (uiState.isSimpleCarpenterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 32.dp)
                                                    .testTag("studio_mode_simple")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.mode_simple_carpenter),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (uiState.isSimpleCarpenterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { viewModel.setSimpleCarpenterMode(false) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (!uiState.isSimpleCarpenterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 32.dp)
                                                    .testTag("studio_mode_pro")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.mode_pro_3d),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (!uiState.isSimpleCarpenterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { isDockExpanded = !isDockExpanded },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("studio_dock_collapse_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isDockExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringResource(
                                                if (isDockExpanded) R.string.viewer_hide_tray else R.string.viewer_show_tray
                                            )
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
                                                if (uiState.isSimpleCarpenterMode) R.string.tab_carpenter_cut else R.string.tab_create
                                            )
                                            StudioDockTab.MODIFY -> stringResource(
                                                if (uiState.isSimpleCarpenterMode) R.string.tab_carpenter_join else R.string.tab_modify
                                            )
                                            StudioDockTab.PARTS -> "${stringResource(tab.labelRes)} (${design.parts.size})"
                                        }
                                        Tab(
                                            selected = activeTab == tab,
                                            onClick = {
                                                activeTab = tab
                                                isDockExpanded = true
                                            },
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

                                AnimatedVisibility(
                                    visible = isDockExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 210.dp, max = 300.dp)
                                    ) {
                                        when (activeTab) {
                                            StudioDockTab.CREATE -> {
                                                if (uiState.isSimpleCarpenterMode) {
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
                                                if (uiState.isSimpleCarpenterMode) {
                                                    SimpleCarpenterJoinTab(
                                                        selectedPart = selectedPart,
                                                        allParts = design.parts,
                                                        uiState = uiState,
                                                        ratesList = ratesList,
                                                        ratesMap = ratesMap,
                                                        viewModel = viewModel,
                                                        currencySymbol = settings.currencySymbol
                                                    )
                                                } else {
                                                    ScratchStudioModifyTab(
                                                        selectedPart = selectedPart,
                                                        spec = customSpec,
                                                        uiState = uiState,
                                                        ratesList = ratesList,
                                                        ratesMap = ratesMap,
                                                        viewModel = viewModel,
                                                        currencySymbol = settings.currencySymbol
                                                    )
                                                }
                                            }
                                            StudioDockTab.PARTS -> ScratchStudioPartsTab(
                                                parts = design.parts,
                                                selectedPartId = uiState.selectedPartId,
                                                selectedPartIds = effectiveSelectedIds,
                                                unitSystem = uiState.activeUnit,
                                                ratesMap = ratesMap,
                                                onSelectPart = { id ->
                                                    viewModel.selectPart(id)
                                                    if (!uiState.isMultiSelectMode && effectiveSelectedIds.size <= 1) {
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

                MaterialLibrarySideDrawer(
                    isOpen = showMaterialLibraryDrawer,
                    selectedParts = design.parts.filter { it.id in effectiveSelectedIds },
                    totalPartsCount = design.parts.size,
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
                        .padding(bottom = bottomOverlayHeightDp + 8.dp)
                )
            }
        }
    }
}

    if (pendingCutPrimitive != null && design != null) {
        val prim = pendingCutPrimitive!!
        CarpenterCutPlaceDialog(
            primitive = prim,
            existingParts = design.parts,
            selectedAnchorPartId = uiState.selectedPartId,
            activeUnit = uiState.activeUnit,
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
            uiState = uiState,
            customSpec = design.spec as? ProductSpec.CustomSpec,
            onDismiss = { showViewerSettingsSheet = false },
            onSetShowGrid = { viewModel.setViewerShowGrid(it) },
            onSetGridSpacingMm = { viewModel.setViewerGridSpacingMm(it) },
            onSetShowAxes = { viewModel.setViewerShowAxes(it) },
            onToggleDimensions = { viewModel.toggleDimensions() },
            onSetShowAllPartsDimensions = { viewModel.setShowAllPartsDimensions(it) },
            onSetViewportTheme = { viewModel.setViewerTheme(it) },
            onSetLightingBrightness = { viewModel.setViewerLightingBrightness(it) },
            onSetCameraSensitivity = { viewModel.setViewerCameraSensitivity(it) },
            onToggleSnapEnabled = { viewModel.updateFreeSnapConfig(snapEnabled = it) },
            onSetSnapGridMm = { viewModel.updateFreeSnapConfig(snapGridMm = it) },
            onResetView = { viewModel.requestResetCameraView() }
        )
    }
}
