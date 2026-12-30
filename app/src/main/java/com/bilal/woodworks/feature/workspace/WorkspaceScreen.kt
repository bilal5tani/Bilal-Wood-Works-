package com.bilal.woodworks.feature.workspace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilal.woodworks.R
import com.bilal.woodworks.core.ui.WorkspaceOverflowMenu
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.ui.ar.ArAvailabilityStatus
import com.bilal.woodworks.ui.ar.ArCoreSupportChecker
import com.bilal.woodworks.ui.screens.compartment.SectionEditScreen
import com.bilal.woodworks.ui.screens.editor3d.Editor3DScreen
import com.bilal.woodworks.ui.screens.studio.ScratchStudioScreen
import com.bilal.woodworks.ui.screens.studio.SimpleClientStudioScreen
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.LocalIsIn3DViewer
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.google.android.filament.Engine

/**
 * Single unified Workspace screen combining:
 * - Pro 3D mode (`Editor3DScreen`)
 * - Free Studio / Blank Canvas mode (`ScratchStudioScreen`, incl. Simple Carpenter)
 * - Layout tab (`SectionEditScreen`, no separate route needed)
 *
 * Mode switching (Pro 3D / Free Studio / Layout) and workspace actions (Cost, Cutting,
 * Quote PDF, AR if supported, Snapshot, Assembly, Client View) all live inside the shared
 * extra-rounded 3-dot overflow menu for maximum viewport space.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    initialMode: WorkspaceMode,
    uiState: EditorUiState,
    ratesList: List<MaterialRateEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    settings: AppSettings,
    viewModel: EditorViewModel,
    engine: Engine?,
    onBack: () -> Unit,
    onOpenMaterialCost: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit,
    onCopiedDesign: (String) -> Unit,
    onSaveAsTemplate: (templateName: String, category: ProductType) -> Unit,
    onOpenArView: () -> Unit,
    onOpenClientView: () -> Unit
) {
    var activeMode by rememberSaveable(initialMode) { mutableStateOf(initialMode) }
    var last3dMode by rememberSaveable(initialMode) {
        mutableStateOf(
            when (initialMode) {
                WorkspaceMode.BLANK_CANVAS -> WorkspaceMode.BLANK_CANVAS
                WorkspaceMode.SIMPLE_STUDIO -> WorkspaceMode.SIMPLE_STUDIO
                else -> WorkspaceMode.PRO_3D
            }
        )
    }

    val context = LocalContext.current
    var arAvailability by remember { mutableStateOf(ArAvailabilityStatus.CHECKING) }
    LaunchedEffect(context) {
        arAvailability = ArCoreSupportChecker.checkAvailability(context)
    }
    val isArSupported = arAvailability == ArAvailabilityStatus.SUPPORTED_INSTALLED ||
        arAvailability == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL

    fun switchMode(next: WorkspaceMode) {
        if (next != WorkspaceMode.LAYOUT) {
            last3dMode = next
        }
        activeMode = next
    }

    val handleExitWorkspace: () -> Unit = {
        viewModel.flushPendingSave { onBack() }
    }

    // Back from Layout tab returns cleanly to the active 3D / Studio mode first
    BackHandler(enabled = activeMode == WorkspaceMode.LAYOUT) {
        activeMode = last3dMode
    }

    CompositionLocalProvider(LocalIsIn3DViewer provides (activeMode != WorkspaceMode.LAYOUT)) {
    when (activeMode) {
        WorkspaceMode.PRO_3D -> {
            if (engine != null) {
                Editor3DScreen(
                    uiState = uiState,
                    ratesList = ratesList,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = viewModel,
                    engine = engine,
                    onBack = handleExitWorkspace,
                    onOpenSectionEdit = { switchMode(WorkspaceMode.LAYOUT) },
                    onOpenMaterialCost = onOpenMaterialCost,
                    onOpenCuttingLayout = onOpenCuttingLayout,
                    onOpenQuotation = onOpenQuotation,
                    onCopiedDesign = onCopiedDesign,
                    onOpenScratchStudio = { switchMode(WorkspaceMode.BLANK_CANVAS) },
                    onOpenArView = onOpenArView,
                    onOpenClientView = { switchMode(WorkspaceMode.SIMPLE_STUDIO) },
                    activeWorkspaceMode = activeMode,
                    onSwitchWorkspaceMode = { switchMode(it) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        WorkspaceMode.BLANK_CANVAS -> {
            if (engine != null) {
                ScratchStudioScreen(
                    uiState = uiState,
                    ratesList = ratesList,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = viewModel,
                    engine = engine,
                    onBack = handleExitWorkspace,
                    onOpenMaterialCost = onOpenMaterialCost,
                    onOpenCuttingLayout = onOpenCuttingLayout,
                    onOpenQuotation = onOpenQuotation,
                    onSaveAsTemplate = onSaveAsTemplate,
                    onOpenArView = onOpenArView,
                    onOpenClientView = { switchMode(WorkspaceMode.SIMPLE_STUDIO) },
                    activeWorkspaceMode = activeMode,
                    onSwitchWorkspaceMode = { switchMode(it) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        WorkspaceMode.SIMPLE_STUDIO -> {
            if (engine != null) {
                SimpleClientStudioScreen(
                    uiState = uiState,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = viewModel,
                    engine = engine,
                    onBack = handleExitWorkspace,
                    onOpenFullEditor = { switchMode(WorkspaceMode.PRO_3D) },
                    onOpenQuotation = onOpenQuotation,
                    onOpenArView = if (isArSupported) onOpenArView else null,
                    onOpenMaterialCost = onOpenMaterialCost,
                    onOpenCuttingLayout = onOpenCuttingLayout,
                    activeWorkspaceMode = activeMode,
                    onSwitchWorkspaceMode = { switchMode(it) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        WorkspaceMode.LAYOUT -> {
            val designSlice by viewModel.designState.collectAsStateWithLifecycle()
            var showLayoutMenu by remember { mutableStateOf(false) }
            val glass = LocalGlassStyle.current
            val topIconColors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )

            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = glass.barColor,
                        scrolledContainerColor = glass.barColor,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Text(
                            text = stringResource(R.string.workspace_mode_layout),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { activeMode = last3dMode },
                            colors = topIconColors,
                            modifier = Modifier.testTag("layout_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = designSlice.canUndo,
                            colors = topIconColors,
                            modifier = Modifier.testTag("layout_undo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.action_undo)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = designSlice.canRedo,
                            colors = topIconColors,
                            modifier = Modifier.testTag("layout_redo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.action_redo)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showLayoutMenu = true },
                                colors = topIconColors,
                                modifier = Modifier.testTag("layout_more_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.menu_more_actions)
                                )
                            }
                            WorkspaceOverflowMenu(
                                expanded = showLayoutMenu,
                                onDismissRequest = { showLayoutMenu = false },
                                activeMode = activeMode,
                                onSwitchMode = { switchMode(it) },
                                isArSupported = isArSupported,
                                onCostClick = onOpenMaterialCost,
                                onCuttingClick = onOpenCuttingLayout,
                                onQuotePdfClick = onOpenQuotation,
                                onArClick = if (isArSupported) onOpenArView else null,
                                onSnapshotClick = null,
                                onAssemblyClick = null,
                                onClientViewClick = { switchMode(WorkspaceMode.SIMPLE_STUDIO) }
                            )
                        }
                    }
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SectionEditScreen(
                        uiState = uiState,
                        settings = settings,
                        viewModel = viewModel,
                        onBack = { activeMode = last3dMode },
                        embeddedInWorkspace = true
                    )
                }
            }
        }
    }
    }
}
