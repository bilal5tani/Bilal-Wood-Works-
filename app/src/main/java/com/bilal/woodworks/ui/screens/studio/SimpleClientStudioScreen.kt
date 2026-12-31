package com.bilal.woodworks.ui.screens.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.bilal.woodworks.R
import com.bilal.woodworks.core.ui.WorkspaceOverflowMenu
import com.bilal.woodworks.feature.workspace.WorkspaceMode
import kotlinx.coroutines.delay
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.AlmariDoorType
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.TableTopShape
import com.bilal.woodworks.ui.components.ExpressiveLoadingIndicator
import com.bilal.woodworks.ui.components.FullscreenSystemBarsEffect
import com.bilal.woodworks.ui.components.SceneView3DViewport
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.LightPrimary
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.google.android.filament.Engine
import kotlin.math.roundToInt

private enum class SimpleStageMode { VIEW_3D, PLAN_2D }
private enum class SimpleToolTab(val icon: ImageVector, val labelRes: Int) {
    SIZE(Icons.Default.Straighten, R.string.simple_tab_size),
    LAYOUT(Icons.Default.ViewQuilt, R.string.simple_tab_layout),
    SHAPE(Icons.Default.RoundedCorner, R.string.simple_tab_shape),
    FINISH(Icons.Default.Palette, R.string.simple_tab_finish)
}

/**
 * Simple Client Studio — client-facing live customization screen without raw CAD controls.
 * Switches smoothly between **3D View** and an interactive **2D Pan & Resize Plan**, letting the
 * client adjust overall size, drag compartment dividers, add/remove drawers & shelves, change
 * table/top plank shape & rounded corners, and preview wood finishes with live Rs. cost.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SimpleClientStudioScreen(
    uiState: EditorUiState,
    ratesMap: Map<String, MaterialRateInfo>,
    settings: AppSettings,
    viewModel: EditorViewModel,
    engine: Engine,
    onBack: () -> Unit,
    onOpenFullEditor: () -> Unit,
    onOpenQuotation: () -> Unit,
    onOpenArView: (() -> Unit)? = null,
    onOpenMaterialCost: (() -> Unit)? = null,
    onOpenCuttingLayout: (() -> Unit)? = null,
    activeWorkspaceMode: WorkspaceMode? = null,
    onSwitchWorkspaceMode: ((WorkspaceMode) -> Unit)? = null
) {
    val design = uiState.design
    val glass = LocalGlassStyle.current
    val context = LocalContext.current
    val savedMsg = stringResource(R.string.simple_design_saved)

    var stageMode by remember { mutableStateOf(SimpleStageMode.VIEW_3D) }
    var activeTab by remember { mutableStateOf(SimpleToolTab.SIZE) }
    var doorsOpen by remember { mutableStateOf(false) }
    var isFullScreen by rememberSaveable { mutableStateOf(false) }
    var showEditTrays by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var justSaved by remember { mutableStateOf(false) }
    var isLeaving by remember { mutableStateOf(false) }
    var selectedCompId by remember(design?.id) {
        mutableStateOf(
            when (val sp = design?.spec) {
                is ProductSpec.AlmariSpec -> sp.compartments.firstOrNull()?.id
                is ProductSpec.KitchenCabinetSpec -> sp.units.firstOrNull()?.id
                else -> null
            }
        )
    }

    val selectedPart = remember(design?.parts, uiState.selectedPartId) {
        design?.parts?.firstOrNull { it.id == uiState.selectedPartId }
    }
    val effectiveSelectedIds = remember(uiState.selectedPartIds, uiState.selectedPartId) {
        if (uiState.selectedPartIds.isNotEmpty()) uiState.selectedPartIds
        else setOfNotNull(uiState.selectedPartId)
    }

    LaunchedEffect(justSaved) {
        if (justSaved) {
            delay(1600)
            justSaved = false
        }
    }

    val handleSaveClick: () -> Unit = {
        viewModel.saveDesignNow {
            justSaved = true
            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val handleAutoSaveAndBack: () -> Unit = {
        if (!isLeaving) {
            isLeaving = true
            viewModel.flushPendingSave {
                onBack()
            }
        }
    }

    FullscreenSystemBarsEffect(isFullScreen = isFullScreen)

    BackHandler(enabled = true) {
        when {
            showOverflowMenu -> showOverflowMenu = false
            showEditTrays -> showEditTrays = false
            isFullScreen -> isFullScreen = false
            else -> handleAutoSaveAndBack()
        }
    }

    val isTableLike = design?.spec is ProductSpec.TableSpec
    val primaryTopPlankId = remember(design?.parts) { viewModel.findPrimaryTopPlankId(design) }

    // Smart default blueprint mode for the 2D Plan toggle
    val blueprintMode = if (activeTab == SimpleToolTab.SHAPE || isTableLike) {
        BlueprintMode.TOP_PLANK_SHAPE
    } else {
        BlueprintMode.FRONT_ELEVATION
    }

    val density = LocalDensity.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
    val dockHeightDp = with(density) { dockHeightPx.toDp() }

    val viewCubeTopPadding by animateDpAsState(
        targetValue = (if (!isFullScreen) topBarHeightDp else 0.dp) + if (showEditTrays) 64.dp else 12.dp,
        label = "simpleStudioViewCubeTopPad"
    )
    val animatedDockPad by animateDpAsState(
        targetValue = if (showEditTrays) dockHeightDp else 0.dp,
        label = "simpleStudioDockPad"
    )

    // Root Box keeps SceneView3DViewport at a constant full-screen size so toggling fullscreen,
    // Edit trays, or 2D/3D never resizes or tears down the Filament SurfaceView buffer.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("simple_client_studio_screen")
    ) {
        if (uiState.isLoading || design == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveLoadingIndicator(size = 52.dp, contained = true)
            }
        } else {
            // Persistent full-screen 3D viewport — NEVER resized or removed when switching modes or trays
            SceneView3DViewport(
                design = design,
                engine = engine,
                rates = ratesMap,
                selectedPartId = uiState.selectedPartId,
                selectedPartIds = effectiveSelectedIds,
                selectedCompartmentId = if (showEditTrays) selectedCompId else null,
                doorsOpen = doorsOpen,
                explodedFactor = 0f,
                showDimensions = showEditTrays && stageMode == SimpleStageMode.VIEW_3D,
                showAllPartsDimensions = false,
                cameraPreset = CameraPreset.ISOMETRIC,
                unitSystem = uiState.activeUnit,
                isFullScreen = true,
                viewCubeTopPadding = viewCubeTopPadding,
                onPartTapped = { partId ->
                    viewModel.selectPart(partId)
                },
                onEmptySpaceTapped = {
                    viewModel.clearSelectionKeepTool()
                },
                modifier = Modifier.fillMaxSize()
            )

            // 2D Blueprint Editor overlaid above the persistent SurfaceView when PLAN_2D is selected
            if (stageMode == SimpleStageMode.PLAN_2D) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFAF5EE))
                        .padding(
                            top = if (!isFullScreen) topBarHeightDp else 0.dp,
                            bottom = animatedDockPad
                        )
                        .then(
                            if (isFullScreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                            else Modifier
                        )
                ) {
                    InteractiveCompartmentCanvas(
                        design = design,
                        mode = blueprintMode,
                        selectedCompartmentId = selectedCompId,
                        selectedPartIdForShape = primaryTopPlankId,
                        onSelectCompartment = { selectedCompId = it },
                        onSplitBay = { leafId, axis -> viewModel.splitBayNode(leafId, axis) },
                        onDeleteBay = { leafId -> viewModel.deleteBayNode(leafId) },
                        onResizeBaySplitRatio = { splitNodeId, newRatio, minRatio, maxRatio ->
                            viewModel.resizeBaySplitRatio(splitNodeId, newRatio, minRatio, maxRatio)
                        },
                        onResizeAlmariDivider = { compId, newW -> viewModel.resizeCompartmentWidth(compId, newW) },
                        onResizeKitchenDivider = { unitId, newW -> viewModel.resizeKitchenUnitWidth(unitId, newW) },
                        onResizeRackDivider = { idx, newW -> viewModel.resizeRackColumnWidth(idx, newW) },
                        onShiftCustomDividerX = { partId, newX -> viewModel.shiftCustomDividerX(partId, newX) },
                        onResizeOverall = { w, h, d, t -> viewModel.resizeOverall(w, h, d, t) },
                        onUpdateTopShapeRadius = { shape, r ->
                            viewModel.applySimpleTopShape(shape, r, primaryTopPlankId)
                        },
                        showOverlays = showEditTrays,
                        unitSystem = uiState.activeUnit,
                        guidesEnabled = uiState.viewerSmartGuidesEnabled,
                        onToggleGuides = { enabled -> viewModel.setViewerSmartGuidesEnabled(enabled) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Floating Exit Fullscreen control when top bar is hidden
            AnimatedVisibility(
                visible = isFullScreen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    shadowElevation = 4.dp,
                    onClick = { isFullScreen = false },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("simple_studio_exit_fullscreen_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = stringResource(R.string.simple_exit_fullscreen),
                            tint = LightPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Floating segmented switch (3D View / 2D Plan) — shown when Edit trays are open
            AnimatedVisibility(
                visible = showEditTrays,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = (if (!isFullScreen) topBarHeightDp else 0.dp) + 10.dp
                    )
                    .then(
                        if (isFullScreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                        else Modifier
                    )
            ) {
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = stageMode == SimpleStageMode.VIEW_3D,
                        onClick = { stageMode = SimpleStageMode.VIEW_3D },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = LightPrimary,
                            activeContentColor = Color.White,
                            inactiveContainerColor = Color.White.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier.testTag("simple_stage_3d_btn")
                    ) {
                        Text(stringResource(R.string.simple_stage_3d), fontWeight = FontWeight.SemiBold)
                    }
                    SegmentedButton(
                        selected = stageMode == SimpleStageMode.PLAN_2D,
                        onClick = { stageMode = SimpleStageMode.PLAN_2D },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = LightPrimary,
                            activeContentColor = Color.White,
                            inactiveContainerColor = Color.White.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier.testTag("simple_stage_2d_btn")
                    ) {
                        Text(stringResource(R.string.simple_stage_2d), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Quick Open Doors toggle chip when viewing 3D with Edit trays open
            AnimatedVisibility(
                visible = showEditTrays && stageMode == SimpleStageMode.VIEW_3D && design.parts.any {
                    it.role == com.bilal.woodworks.domain.model.PartRole.DOOR ||
                        it.role == com.bilal.woodworks.domain.model.PartRole.DRAWER_FRONT
                },
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = animatedDockPad + 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (doorsOpen) LightAccent else Color.White.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                    onClick = { doorsOpen = !doorsOpen },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Default.DoorSliding,
                            contentDescription = null,
                            tint = if (doorsOpen) Color(0xFF231508) else LightPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (doorsOpen) stringResource(R.string.simple_doors_close) else stringResource(R.string.simple_doors_open),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (doorsOpen) Color(0xFF231508) else LightPrimary
                        )
                    }
                }
            }

            // Floating Selected Part pill so tapping any item in Simple Studio gives an immediate Edit path
            AnimatedVisibility(
                visible = stageMode == SimpleStageMode.VIEW_3D && selectedPart != null,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(
                        if (showEditTrays) Modifier.padding(start = 10.dp, end = 128.dp, bottom = animatedDockPad + 10.dp)
                        else Modifier
                            .navigationBarsPadding()
                            .padding(start = 12.dp, end = 128.dp, bottom = 16.dp)
                    )
            ) {
                selectedPart?.let { part ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = glass.barColor,
                        border = glass.borderStroke(1.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("simple_selected_part_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = part.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (part.isLocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = stringResource(R.string.lock_part),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${part.lengthMm.roundToInt()}×${part.widthMm.roundToInt()}×${part.thicknessMm.roundToInt()} mm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.selectPart(part.id)
                                    onOpenFullEditor()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("simple_edit_selected_part_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.simple_full_editor_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Floating Edit button when trays are hidden so user sees only the model & gizmos
            AnimatedVisibility(
                visible = !showEditTrays,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showEditTrays = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.action_edit),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("simple_studio_edit_trays_btn")
                )
            }
        }

        // Compact Client-Friendly Top Bar overlaid at top (hidden during Fullscreen)
        AnimatedVisibility(
            visible = !isFullScreen,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = glass.barColor,
                border = glass.borderStroke(0.75.dp, subtle = true),
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { topBarHeightPx = it.height }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = handleAutoSaveAndBack, modifier = Modifier.testTag("simple_studio_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = design?.title ?: stringResource(R.string.simple_studio_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val costStr = uiState.costBreakdown?.let {
                            "${settings.currencySymbol} ${it.finalTotal.roundToInt()}"
                        } ?: "${settings.currencySymbol} 0"
                        Text(
                            text = costStr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.undo() }, enabled = uiState.canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.action_undo))
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = uiState.canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.action_redo))
                    }
                    IconButton(
                        onClick = handleSaveClick,
                        enabled = design != null && !uiState.isLoading,
                        modifier = Modifier.testTag("simple_studio_save_btn")
                    ) {
                        Icon(
                            imageVector = if (justSaved) Icons.Default.Check else Icons.Default.Save,
                            contentDescription = stringResource(R.string.action_save),
                            tint = if (justSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("simple_studio_more_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.menu_more_actions)
                            )
                        }
                        WorkspaceOverflowMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            activeMode = activeWorkspaceMode ?: WorkspaceMode.SIMPLE_STUDIO,
                            onSwitchMode = onSwitchWorkspaceMode ?: { target ->
                                if (target == WorkspaceMode.PRO_3D) onOpenFullEditor()
                            },
                            isArSupported = onOpenArView != null,
                            onCostClick = onOpenMaterialCost ?: {},
                            onCuttingClick = onOpenCuttingLayout ?: {},
                            onQuotePdfClick = onOpenQuotation,
                            onArClick = onOpenArView,
                            onSnapshotClick = null,
                            onAssemblyClick = null,
                            onClientViewClick = null,
                            extraItems = {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.tooltip_fullscreen),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Fullscreen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        isFullScreen = true
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("simple_studio_fullscreen_menu_item")
                                )
                            }
                        )
                    }
                }
            }
        }

        // Bottom Client Quick-Edit Dock overlaid above the fixed-size SurfaceView
        if (!uiState.isLoading && design != null) {
        AnimatedVisibility(
            visible = showEditTrays,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { dockHeightPx = it.height }
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Dock Header with Done/Collapse toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.simple_studio_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onClick = { showEditTrays = false },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("simple_studio_done_trays_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.simple_hide_trays_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.simple_done_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 4 Easy Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SimpleToolTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            onClick = {
                                activeTab = tab
                                if (tab == SimpleToolTab.SHAPE && stageMode == SimpleStageMode.VIEW_3D) {
                                    // Keep 3D visible so client sees rounded corners update immediately!
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("simple_tab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            ) {
                                Icon(
                                    tab.icon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Tab Content (scrollable but compact)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        SimpleToolTab.SIZE -> {
                            SimpleDimensionStepper(
                                label = stringResource(R.string.dim_width),
                                valueMm = design.spec.overallWidthMm,
                                stepMm = 50.0,
                                onChange = { newW ->
                                    viewModel.resizeOverall(
                                        newW.coerceIn(350.0, 4800.0),
                                        design.spec.overallHeightMm,
                                        design.spec.overallDepthMm,
                                        design.spec.primaryThicknessMm
                                    )
                                }
                            )
                            SimpleDimensionStepper(
                                label = stringResource(R.string.dim_height),
                                valueMm = design.spec.overallHeightMm,
                                stepMm = 50.0,
                                onChange = { newH ->
                                    viewModel.resizeOverall(
                                        design.spec.overallWidthMm,
                                        newH.coerceIn(350.0, 3200.0),
                                        design.spec.overallDepthMm,
                                        design.spec.primaryThicknessMm
                                    )
                                }
                            )
                            SimpleDimensionStepper(
                                label = stringResource(R.string.dim_depth),
                                valueMm = design.spec.overallDepthMm,
                                stepMm = 25.0,
                                onChange = { newD ->
                                    viewModel.resizeOverall(
                                        design.spec.overallWidthMm,
                                        design.spec.overallHeightMm,
                                        newD.coerceIn(250.0, 2600.0),
                                        design.spec.primaryThicknessMm
                                    )
                                }
                            )
                        }

                        SimpleToolTab.LAYOUT -> {
                            SimpleLayoutControls(
                                design = design,
                                selectedCompId = selectedCompId,
                                onSelectComp = { selectedCompId = it },
                                viewModel = viewModel
                            )
                        }

                        SimpleToolTab.SHAPE -> {
                            val currentPart = design.parts.firstOrNull { it.id == primaryTopPlankId }
                            val currentShape = (design.spec as? ProductSpec.TableSpec)?.topShape
                                ?: currentPart?.shapeProfile
                                ?: TableTopShape.RECTANGLE
                            val currentRadius = (design.spec as? ProductSpec.TableSpec)?.cornerRadiusMm
                                ?: currentPart?.cornerRadiusMm
                                ?: 60.0
                            val maxRadius = (minOf(design.spec.overallWidthMm, design.spec.overallDepthMm) * 0.5)
                                .coerceIn(40.0, 300.0)

                            Text(
                                text = stringResource(R.string.simple_top_shape_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TableTopShape.entries.forEach { shape ->
                                    val label = when (shape) {
                                        TableTopShape.RECTANGLE -> stringResource(R.string.shape_rectangle)
                                        TableTopShape.ROUNDED_CORNER -> stringResource(R.string.shape_rounded)
                                        TableTopShape.OVAL -> stringResource(R.string.shape_oval)
                                        TableTopShape.CHAMFERED -> stringResource(R.string.shape_chamfered)
                                        TableTopShape.SEMI_ROUND -> stringResource(R.string.shape_semi_round)
                                    }
                                    FilterChip(
                                        selected = currentShape == shape,
                                        onClick = {
                                            val r = if (shape == TableTopShape.RECTANGLE) 0.0 else currentRadius.coerceAtLeast(50.0)
                                            viewModel.applySimpleTopShape(shape, r, primaryTopPlankId)
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            if (currentShape != TableTopShape.RECTANGLE && currentShape != TableTopShape.OVAL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.simple_corner_radius_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${currentRadius.roundToInt()} mm",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = currentRadius.toFloat().coerceIn(0f, maxRadius.toFloat()),
                                    onValueChange = { next ->
                                        viewModel.applySimpleTopShape(currentShape, next.toDouble(), primaryTopPlankId)
                                    },
                                    valueRange = 0f..maxRadius.toFloat()
                                )
                            }
                        }

                        SimpleToolTab.FINISH -> {
                            val activeFinishId = remember(design.parts) {
                                design.parts.mapNotNull { it.surfaceFinishId }.distinct().singleOrNull()
                            }
                            Text(
                                text = stringResource(R.string.simple_finish_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MaterialFinishCatalog.quickWoodFinishes.forEach { (label, spec) ->
                                    val selected = activeFinishId == spec.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable {
                                                viewModel.applyMaterialFinishToAllParts(
                                                    finishSpec = spec,
                                                    applyLinkedCostMaterial = true
                                                )
                                            }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(Color(spec.baseColorHex))
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom CTA Row: Full 3D Editor | Save Quote
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFullEditor,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("simple_open_full_editor_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.simple_full_editor_btn), maxLines = 1)
                    }
                    Button(
                        onClick = onOpenQuotation,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("simple_open_quote_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.quotation_btn), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun SimpleDimensionStepper(
    label: String,
    valueMm: Double,
    stepMm: Double,
    onChange: (Double) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = ArUnits.formatMmAndFtIn(valueMm),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onChange(valueMm - stepMm) }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
                }
                IconButton(onClick = { onChange(valueMm + stepMm) }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase $label")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimpleLayoutControls(
    design: com.bilal.woodworks.domain.model.DesignModel,
    selectedCompId: String?,
    onSelectComp: (String) -> Unit,
    viewModel: EditorViewModel
) {
    when (val spec = design.spec) {
        is ProductSpec.AlmariSpec -> {
            val activeComp = spec.compartments.firstOrNull { it.id == selectedCompId } ?: spec.compartments.firstOrNull()
            if (activeComp != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.compartments.forEachIndexed { idx, comp ->
                        FilterChip(
                            selected = comp.id == activeComp.id,
                            onClick = { onSelectComp(comp.id) },
                            label = { Text(comp.label.ifBlank { "Bay ${idx + 1}" }) }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickCountPill(
                        label = stringResource(R.string.simple_shelves),
                        count = activeComp.shelvesCount,
                        onMinus = { viewModel.updateCompartmentInternals(activeComp.id, shelves = (activeComp.shelvesCount - 1).coerceAtLeast(0)) },
                        onPlus = { viewModel.updateCompartmentInternals(activeComp.id, shelves = (activeComp.shelvesCount + 1).coerceAtMost(8)) }
                    )
                    QuickCountPill(
                        label = stringResource(R.string.simple_drawers),
                        count = activeComp.drawersCount,
                        onMinus = { viewModel.updateCompartmentInternals(activeComp.id, drawers = (activeComp.drawersCount - 1).coerceAtLeast(0)) },
                        onPlus = { viewModel.updateCompartmentInternals(activeComp.id, drawers = (activeComp.drawersCount + 1).coerceAtMost(5)) }
                    )
                    FilterChip(
                        selected = activeComp.hasHangerRod,
                        onClick = { viewModel.updateCompartmentInternals(activeComp.id, rod = !activeComp.hasHangerRod) },
                        label = { Text(stringResource(R.string.simple_hanger_rod)) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = activeComp.doorType == AlmariDoorType.SLIDING,
                        onClick = {
                            val next = when (activeComp.doorType) {
                                AlmariDoorType.HINGED -> AlmariDoorType.SLIDING
                                AlmariDoorType.SLIDING -> AlmariDoorType.NONE
                                AlmariDoorType.NONE -> AlmariDoorType.HINGED
                            }
                            viewModel.updateCompartmentInternals(activeComp.id, doorType = next)
                        },
                        label = { Text("Door: ${activeComp.doorType.name.lowercase().replaceFirstChar { it.uppercase() }}") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    OutlinedButton(
                        onClick = { viewModel.addCompartment(activeComp.id) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.simple_add_bay))
                    }
                    if (spec.compartments.size > 1) {
                        OutlinedButton(
                            onClick = { viewModel.removeCompartment(activeComp.id) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.simple_remove_bay))
                        }
                    }
                }
            }
        }

        is ProductSpec.TableSpec -> {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCountPill(
                    label = stringResource(R.string.simple_drawers),
                    count = spec.drawersCount,
                    onMinus = { viewModel.updateTableConfig(drawersCount = (spec.drawersCount - 1).coerceAtLeast(0)) },
                    onPlus = { viewModel.updateTableConfig(drawersCount = (spec.drawersCount + 1).coerceAtMost(4)) }
                )
                FilterChip(
                    selected = spec.hasLowerShelf,
                    onClick = { viewModel.updateTableConfig(hasLowerShelf = !spec.hasLowerShelf) },
                    label = { Text(stringResource(R.string.simple_lower_shelf)) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
                FilterChip(
                    selected = spec.legCount >= 6,
                    onClick = { viewModel.updateTableConfig(legCount = if (spec.legCount >= 6) 4 else 6) },
                    label = { Text("${spec.legCount} Legs") },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        is ProductSpec.KitchenCabinetSpec -> {
            val activeUnit = spec.units.firstOrNull { it.id == selectedCompId } ?: spec.units.firstOrNull()
            if (activeUnit != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickCountPill(
                        label = stringResource(R.string.simple_shelves),
                        count = activeUnit.shelvesCount,
                        onMinus = { viewModel.updateKitchenInternals(activeUnit.id, shelves = (activeUnit.shelvesCount - 1).coerceAtLeast(0)) },
                        onPlus = { viewModel.updateKitchenInternals(activeUnit.id, shelves = (activeUnit.shelvesCount + 1).coerceAtMost(6)) }
                    )
                    QuickCountPill(
                        label = stringResource(R.string.simple_drawers),
                        count = activeUnit.drawersCount,
                        onMinus = { viewModel.updateKitchenInternals(activeUnit.id, drawers = (activeUnit.drawersCount - 1).coerceAtLeast(0)) },
                        onPlus = { viewModel.updateKitchenInternals(activeUnit.id, drawers = (activeUnit.drawersCount + 1).coerceAtMost(4)) }
                    )
                    OutlinedButton(
                        onClick = { viewModel.addKitchenUnit(activeUnit.id) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.simple_add_bay))
                    }
                }
            }
        }

        is ProductSpec.CustomSpec -> {
            Text(
                text = stringResource(R.string.simple_custom_layout_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.addQuickShelfToCustom() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("simple_add_shelf_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.simple_add_shelf))
                }
                Button(
                    onClick = { viewModel.addQuickDrawerToCustom() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("simple_add_drawer_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.simple_add_drawer))
                }
                OutlinedButton(
                    onClick = { viewModel.addQuickDividerToCustom() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("simple_add_divider_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.simple_add_divider))
                }
            }
        }

        else -> {
            Text(
                text = stringResource(R.string.simple_layout_generic_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickCountPill(
    label: String,
    count: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Default.Remove, contentDescription = "Remove $label", modifier = Modifier.size(18.dp))
            }
            Text(
                text = "$label: $count",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onPlus) {
                Icon(Icons.Default.Add, contentDescription = "Add $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
