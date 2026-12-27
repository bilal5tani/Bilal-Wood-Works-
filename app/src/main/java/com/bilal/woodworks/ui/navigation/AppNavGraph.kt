package com.bilal.woodworks.ui.navigation

import com.bilal.woodworks.ui.components.ExpressiveIconBounce
import com.bilal.woodworks.ui.components.ExpressiveMotion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.bilal.woodworks.ui.theme.GlassBlurredBackdrop
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.theme.glassSurface
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sceneview.rememberEngine
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilal.woodworks.R
import com.bilal.woodworks.di.AppContainer
import com.bilal.woodworks.ui.screens.clients.ClientDetailScreen
import com.bilal.woodworks.ui.screens.clients.ClientsOrdersScreen
import com.bilal.woodworks.ui.screens.compartment.SectionEditScreen
import com.bilal.woodworks.ui.screens.cutting.CuttingLayoutScreen
import com.bilal.woodworks.ui.screens.editor3d.Editor3DScreen
import com.bilal.woodworks.ui.screens.home.HomeScreen
import com.bilal.woodworks.ui.screens.materialcost.MaterialCostScreen
import com.bilal.woodworks.ui.screens.newdesign.NewDesignScreen
import com.bilal.woodworks.ui.screens.newdesign.ProductTemplatesScreen
import com.bilal.woodworks.ui.screens.photodesign.PhotoDesignScreen
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.ui.screens.quotation.QuotationPreviewScreen
import com.bilal.woodworks.feature.more.MoreScreen
import com.bilal.woodworks.ui.screens.studio.ScratchStudioScreen
import com.bilal.woodworks.ui.screens.studio.SimpleClientStudioScreen
import com.bilal.woodworks.ui.ar.ArAvailabilityStatus
import com.bilal.woodworks.ui.ar.ArCoreSupportChecker
import com.bilal.woodworks.ui.ar.ArScreen
import com.bilal.woodworks.ui.ar.ArViewModel
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import com.bilal.woodworks.ui.viewmodel.PhotoDesignViewModel
import kotlinx.coroutines.launch

@Composable
fun AppNavGraph(
    container: AppContainer,
    mainViewModel: MainViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val clients by mainViewModel.clients.collectAsStateWithLifecycle()
    val orders by mainViewModel.orders.collectAsStateWithLifecycle()
    val designs by mainViewModel.designs.collectAsStateWithLifecycle()
    val quotations by mainViewModel.quotations.collectAsStateWithLifecycle()
    val payments by mainViewModel.payments.collectAsStateWithLifecycle()
    val rates by mainViewModel.rates.collectAsStateWithLifecycle()
    val shopRules by mainViewModel.shopRules.collectAsStateWithLifecycle()

    val editorViewModel: EditorViewModel = viewModel(
        factory = EditorViewModel.Factory(container.repository)
    )
    val editorUiState by editorViewModel.state.collectAsStateWithLifecycle()
    val ratesMap by editorViewModel.ratesMap.collectAsStateWithLifecycle()
    val isOn3DRoute = currentDest?.let { dest ->
        dest.hasRoute<AppRoute.Workspace>() ||
            dest.hasRoute<AppRoute.Editor3D>() ||
            dest.hasRoute<AppRoute.ScratchStudio>() ||
            dest.hasRoute<AppRoute.SimpleClientStudio>()
    } == true
    val savedTemplatesByCategory = remember(designs) {
        designs.mapNotNull { entity ->
            if (!entity.designJson.contains("\"isSavedTemplate\":true")) return@mapNotNull null
            val model = container.repository.decodeDesignModel(entity.designJson) ?: return@mapNotNull null
            if (!model.isSavedTemplate) return@mapNotNull null
            val cat = model.templateCategory ?: entity.productType
            cat to (entity to model)
        }.groupBy({ it.first }, { it.second })
    }
    val customTemplateCounts = remember(savedTemplatesByCategory) {
        savedTemplatesByCategory.mapValues { it.value.size }
    }
    val recentDesigns = remember(designs) {
        designs.filterNot { it.designJson.contains("\"isSavedTemplate\":true") }
    }
    var shouldInitEngine by remember { mutableStateOf(false) }
    LaunchedEffect(isOn3DRoute) {
        if (isOn3DRoute && !shouldInitEngine) {
            // Yield one frame so Window / SurfaceSyncGroup commits before Filament initializes
            withFrameNanos { }
            shouldInitEngine = true
        }
    }
    val sharedEngine = if (shouldInitEngine) rememberEngine() else null

    val showBottomBar = currentDest?.let { dest ->
        dest.hasRoute<AppRoute.Home>() ||
            dest.hasRoute<AppRoute.NewDesign>() ||
            dest.hasRoute<AppRoute.ClientsOrders>() ||
            dest.hasRoute<AppRoute.More>()
    } ?: true

    var clientsTabOverride by remember { mutableStateOf<String?>(null) }

    val navigateTopLevel: (AppRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openDesignInWorkspace: (String) -> Unit = { designId ->
        editorViewModel.loadDesign(designId)
        val entity = designs.firstOrNull { it.id == designId }
        val isStudio = entity?.designJson?.contains("\"isScratchStudio\":true") == true
        val mode = if (isStudio) {
            com.bilal.woodworks.feature.workspace.WorkspaceMode.BLANK_CANVAS.routeArg
        } else {
            com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg
        }
        navController.navigate(AppRoute.Workspace(designId = designId, mode = mode))
    }

    val openQuotesTab: () -> Unit = {
        clientsTabOverride = "quotes"
        navigateTopLevel(AppRoute.ClientsOrders(initialTab = "quotes"))
    }

    val glass = LocalGlassStyle.current
    Box(modifier = Modifier.fillMaxSize()) {
        if (showBottomBar) {
            GlassBlurredBackdrop()
        }
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            modifier = if (showBottomBar) Modifier.fillMaxSize() else Modifier.fillMaxSize().glassAmbientBackground(),
        bottomBar = {
            if (showBottomBar) {
                val isHome = currentDest?.hasRoute<AppRoute.Home>() == true
                val isNew = currentDest?.hasRoute<AppRoute.NewDesign>() == true
                val isClients = currentDest?.hasRoute<AppRoute.ClientsOrders>() == true
                val isMore = currentDest?.hasRoute<AppRoute.More>() == true

                ExpressiveFloatingBottomDock(
                    glassEnabled = glass.enabled,
                    isHome = isHome,
                    isNew = isNew,
                    isClients = isClients,
                    isMore = isMore,
                    onHomeClick = { navigateTopLevel(AppRoute.Home) },
                    onNewDesignClick = { navigateTopLevel(AppRoute.NewDesign()) },
                    onClientsClick = { navigateTopLevel(AppRoute.ClientsOrders()) },
                    onMoreClick = { navigateTopLevel(AppRoute.More()) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<AppRoute.Home> {
                HomeScreen(
                    designs = recentDesigns,
                    orders = orders,
                    quotations = quotations,
                    ratesMap = ratesMap,
                    onOpenDesign = openDesignInWorkspace,
                    onDeleteDesign = { mainViewModel.deleteDesign(it) },
                    onRenameDesign = { id, newName -> mainViewModel.renameDesign(id, newName) },
                    onOpenClients = { navigateTopLevel(AppRoute.ClientsOrders()) },
                    onOpenPendingQuotes = openQuotesTab
                )
            }

            composable<AppRoute.NewDesign> { backEntry ->
                val route: AppRoute.NewDesign = backEntry.toRoute()
                if (route.orderId == null) {
                    BackHandler { navigateTopLevel(AppRoute.Home) }
                }
                NewDesignScreen(
                    defaultUnit = settings.defaultUnit,
                    clients = clients,
                    orders = orders,
                    preselectedOrderId = route.orderId,
                    onCreateDesign = { type, title, w, h, d, t, orderId, starterMode ->
                        scope.launch {
                            val id = mainViewModel.createTemplateDesign(type, title, w, h, d, t, orderId, starterMode)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.Workspace(id, com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg))
                        }
                    },
                    onOpenPhotoDesign = { orderId ->
                        navController.navigate(AppRoute.PhotoDesign(orderId))
                    },
                    customTemplateCounts = customTemplateCounts,
                    onOpenProductTemplates = { type, orderId ->
                        navController.navigate(AppRoute.ProductTemplates(type.name, orderId))
                    },
                    onOpenBlankCanvas = { orderId ->
                        scope.launch {
                            val nextIdx = designs.count { it.productType == ProductType.CUSTOM } + 1
                            val studioTitle = context.getString(R.string.scratch_studio_numbered_title, nextIdx)
                            val id = mainViewModel.createScratchStudioDesign(title = studioTitle, orderId = orderId)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.Workspace(id, com.bilal.woodworks.feature.workspace.WorkspaceMode.BLANK_CANVAS.routeArg))
                        }
                    },
                    onBack = if (route.orderId != null) {
                        { navController.popBackStack() }
                    } else null
                )
            }

            composable<AppRoute.ProductTemplates> { backEntry ->
                val route: AppRoute.ProductTemplates = backEntry.toRoute()
                val productType = remember(route.productTypeName) {
                    runCatching { ProductType.valueOf(route.productTypeName) }.getOrDefault(ProductType.ALMARI)
                }
                val categoryTemplates = savedTemplatesByCategory[productType].orEmpty()
                ProductTemplatesScreen(
                    productType = productType,
                    defaultUnit = settings.defaultUnit,
                    savedTemplates = categoryTemplates,
                    onBack = { navController.popBackStack() },
                    onSelectCustomTemplate = { templateEntity ->
                        scope.launch {
                            val newId = mainViewModel.cloneTemplateForClient(templateEntity, route.orderId)
                            if (newId != null) {
                                editorViewModel.loadDesign(newId)
                                navController.navigate(AppRoute.SimpleClientStudio(newId))
                            }
                        }
                    },
                    onDeleteTemplate = { templateId ->
                        mainViewModel.deleteDesign(templateId)
                    },
                    onCreateStandardInSimpleStudio = { title, w, h, d, t, starterMode ->
                        scope.launch {
                            val id = mainViewModel.createTemplateDesign(productType, title, w, h, d, t, route.orderId, starterMode)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.SimpleClientStudio(id))
                        }
                    },
                    onCreateStandardInFullEditor = { title, w, h, d, t, starterMode ->
                        scope.launch {
                            val id = mainViewModel.createTemplateDesign(productType, title, w, h, d, t, route.orderId, starterMode)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.Workspace(id, com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg))
                        }
                    },
                    onOpenNewScratchStudio = {
                        scope.launch {
                            val id = mainViewModel.createScratchStudioDesign(
                                title = "Custom ${productType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                                orderId = route.orderId
                            )
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.Workspace(id, com.bilal.woodworks.feature.workspace.WorkspaceMode.BLANK_CANVAS.routeArg))
                        }
                    }
                )
            }

            composable<AppRoute.SimpleClientStudio>(
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) { backEntry ->
                val route: AppRoute.SimpleClientStudio = backEntry.toRoute()
                val loadedEntityId = editorUiState.designEntity?.id
                var arSupported by remember { mutableStateOf(false) }
                LaunchedEffect(route.designId, loadedEntityId) {
                    if (loadedEntityId != route.designId && !editorUiState.isLoading) {
                        editorViewModel.loadDesign(route.designId)
                    }
                    val avail = ArCoreSupportChecker.checkAvailability(context)
                    arSupported = avail == ArAvailabilityStatus.SUPPORTED_INSTALLED ||
                        avail == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL
                }
                val activeEngine = sharedEngine
                if (activeEngine != null) {
                    SimpleClientStudioScreen(
                        uiState = editorUiState,
                        ratesMap = ratesMap,
                        settings = settings,
                        viewModel = editorViewModel,
                        engine = activeEngine,
                        onBack = { navController.popBackStack() },
                        onOpenFullEditor = {
                            navController.navigate(AppRoute.Workspace(route.designId, com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg))
                        },
                        onOpenQuotation = {
                            navController.navigate(AppRoute.QuotationPreview(route.designId))
                        },
                        onOpenArView = if (arSupported) {
                            { navController.navigate(AppRoute.ArView(route.designId)) }
                        } else null
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            composable<AppRoute.PhotoDesign> { backEntry ->
                val route: AppRoute.PhotoDesign = backEntry.toRoute()
                val photoVm: PhotoDesignViewModel = viewModel(
                    factory = PhotoDesignViewModel.Factory(
                        aiService = container.aiPhotoService,
                        repository = container.repository,
                        initialOrderId = route.orderId,
                        defaultUnit = settings.defaultUnit
                    )
                )
                PhotoDesignScreen(
                    viewModel = photoVm,
                    isUrdu = settings.isUrdu,
                    clients = clients,
                    orders = orders,
                    onBack = { navController.popBackStack() },
                    onDesignReady = { newDesignId ->
                        editorViewModel.loadDesign(newDesignId)
                        navController.navigate(AppRoute.Workspace(newDesignId, com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg)) {
                            popUpTo<AppRoute.PhotoDesign> { inclusive = true }
                        }
                    }
                )
            }

            composable<AppRoute.Workspace>(
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) { backEntry ->
                val route: AppRoute.Workspace = backEntry.toRoute()
                val loadedEntityId = editorUiState.designEntity?.id
                val targetRevisionId = editorViewModel.latestRevisionId(route.designId)
                val activeDesignId = editorUiState.design?.id ?: targetRevisionId
                val initialMode = remember(route.mode, editorUiState.designEntity?.id) {
                    val entity = designs.firstOrNull { it.id == targetRevisionId }
                    val isStudio = entity?.designJson?.contains("\"isScratchStudio\":true") == true
                    com.bilal.woodworks.feature.workspace.WorkspaceMode.fromRouteArg(route.mode, isStudio)
                }

                LaunchedEffect(route.designId, targetRevisionId, loadedEntityId) {
                    if (targetRevisionId != route.designId) {
                        navController.navigate(AppRoute.Workspace(targetRevisionId, route.mode)) {
                            popUpTo(AppRoute.Workspace(route.designId, route.mode)) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else if (loadedEntityId != targetRevisionId && !editorUiState.isLoading) {
                        editorViewModel.loadDesign(targetRevisionId)
                    }
                }

                com.bilal.woodworks.feature.workspace.WorkspaceScreen(
                    initialMode = initialMode,
                    uiState = editorUiState,
                    ratesList = rates,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = editorViewModel,
                    engine = sharedEngine,
                    onBack = { navController.popBackStack() },
                    onOpenMaterialCost = { navController.navigate(AppRoute.MaterialCost(activeDesignId)) },
                    onOpenCuttingLayout = { navController.navigate(AppRoute.CuttingLayout(activeDesignId)) },
                    onOpenQuotation = { navController.navigate(AppRoute.QuotationPreview(activeDesignId)) },
                    onCopiedDesign = { newId ->
                        editorViewModel.loadDesign(newId)
                        navController.navigate(AppRoute.Workspace(newId, initialMode.routeArg)) {
                            popUpTo(AppRoute.Workspace(route.designId, route.mode)) { inclusive = true }
                        }
                    },
                    onSaveAsTemplate = { templateName, category ->
                        val currentModel = editorUiState.design ?: return@WorkspaceScreen
                        scope.launch {
                            mainViewModel.saveDesignAsTemplate(
                                sourceModel = currentModel,
                                templateTitle = templateName,
                                category = category,
                                previewImagePath = editorUiState.designEntity?.previewImagePath
                            )
                        }
                    },
                    onOpenArView = {
                        navController.navigate(AppRoute.ArView(activeDesignId))
                    },
                    onOpenClientView = {
                        navController.navigate(AppRoute.SimpleClientStudio(activeDesignId))
                    }
                )
            }

            // Legacy route redirects preserved for one release
            composable<AppRoute.Editor3D> { backEntry ->
                val route: AppRoute.Editor3D = backEntry.toRoute()
                LaunchedEffect(route.designId) {
                    navController.navigate(
                        AppRoute.Workspace(
                            designId = route.designId,
                            mode = com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D.routeArg
                        )
                    ) {
                        popUpTo<AppRoute.Editor3D> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable<AppRoute.ScratchStudio> { backEntry ->
                val route: AppRoute.ScratchStudio = backEntry.toRoute()
                LaunchedEffect(route.designId) {
                    navController.navigate(
                        AppRoute.Workspace(
                            designId = route.designId,
                            mode = com.bilal.woodworks.feature.workspace.WorkspaceMode.BLANK_CANVAS.routeArg
                        )
                    ) {
                        popUpTo<AppRoute.ScratchStudio> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable<AppRoute.SectionEdit> { backEntry ->
                val route: AppRoute.SectionEdit = backEntry.toRoute()
                LaunchedEffect(route.designId) {
                    navController.navigate(
                        AppRoute.Workspace(
                            designId = route.designId,
                            mode = com.bilal.woodworks.feature.workspace.WorkspaceMode.LAYOUT.routeArg
                        )
                    ) {
                        popUpTo<AppRoute.SectionEdit> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable<AppRoute.ArView>(
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) { backEntry ->
                val route: AppRoute.ArView = backEntry.toRoute()
                val arViewModel: ArViewModel = viewModel(factory = ArViewModel.Factory)
                ArScreen(
                    designId = route.designId,
                    editorUiState = editorUiState,
                    ratesMap = ratesMap,
                    editorViewModel = editorViewModel,
                    arViewModel = arViewModel,
                    settings = settings,
                    clients = clients,
                    mainViewModel = mainViewModel,
                    onClose = { navController.popBackStack() }
                )
            }

            composable<AppRoute.MaterialCost> { backEntry ->
                val route: AppRoute.MaterialCost = backEntry.toRoute()
                val activeDesignId = editorUiState.design?.id ?: route.designId
                MaterialCostScreen(
                    uiState = editorUiState,
                    settings = settings,
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCuttingLayout = { navController.navigate(AppRoute.CuttingLayout(activeDesignId)) },
                    onOpenQuotation = { navController.navigate(AppRoute.QuotationPreview(activeDesignId)) }
                )
            }

            composable<AppRoute.CuttingLayout> {
                CuttingLayoutScreen(
                    uiState = editorUiState,
                    ratesMap = ratesMap,
                    onBack = { navController.popBackStack() },
                    onToggleAutoRotate = { editorViewModel.toggleAutoRotateCutting() },
                    onToggleCutChecked = { placementKey -> editorViewModel.toggleCutPlacementChecked(placementKey) },
                    onSelectStockLengthFt = { feet -> editorViewModel.setSolidWoodStockLengthFt(feet) },
                    onUpdatePartEdgeBanding = { partId, ebSpec ->
                        editorViewModel.updatePartOverride(partId = partId, edgeBanding = ebSpec)
                    },
                    onUpdatePartGrain = { partId, grain ->
                        editorViewModel.updatePartOverride(partId = partId, grainDirection = grain)
                    },
                    onUpdatePartJoint = { partId, joint ->
                        editorViewModel.updatePartOverride(partId = partId, jointType = joint)
                    }
                )
            }

            composable<AppRoute.QuotationPreview> { backEntry ->
                val route: AppRoute.QuotationPreview = backEntry.toRoute()
                LaunchedEffect(route.designId) {
                    if (editorUiState.designEntity?.id != route.designId && !editorUiState.isLoading) {
                        editorViewModel.loadDesign(route.designId)
                    }
                }
                QuotationPreviewScreen(
                    uiState = editorUiState,
                    settings = settings,
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<AppRoute.PendingQuotes> {
                LaunchedEffect(Unit) {
                    clientsTabOverride = "quotes"
                    navController.navigate(AppRoute.ClientsOrders(initialTab = "quotes")) {
                        popUpTo<AppRoute.PendingQuotes> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable<AppRoute.ClientsOrders> { backEntry ->
                val route: AppRoute.ClientsOrders = backEntry.toRoute()
                BackHandler { navigateTopLevel(AppRoute.Home) }
                val effectiveInitialTab = clientsTabOverride ?: route.initialTab
                ClientsOrdersScreen(
                    clients = clients,
                    orders = orders,
                    viewModel = mainViewModel,
                    onSelectClient = { clientId -> navController.navigate(AppRoute.ClientDetail(clientId)) },
                    designs = designs,
                    quotations = quotations,
                    payments = payments,
                    currencySymbol = settings.currencySymbol,
                    initialTab = effectiveInitialTab,
                    onInitialTabConsumed = { clientsTabOverride = null },
                    onOpenQuoteForDesign = { designId ->
                        editorViewModel.loadDesign(designId)
                        navController.navigate(AppRoute.QuotationPreview(designId))
                    },
                    onOpenDesign3D = openDesignInWorkspace,
                    onStartNewDesign = { navigateTopLevel(AppRoute.NewDesign()) }
                )
            }

            composable<AppRoute.ClientDetail> { backEntry ->
                val route: AppRoute.ClientDetail = backEntry.toRoute()
                ClientDetailScreen(
                    client = clients.firstOrNull { it.id == route.clientId },
                    orders = orders,
                    designs = designs,
                    quotations = quotations,
                    payments = payments,
                    settings = settings,
                    viewModel = mainViewModel,
                    onBack = { navController.popBackStack() },
                    onNewDesignForOrder = { orderId -> navController.navigate(AppRoute.NewDesign(orderId)) },
                    onOpenDesign = openDesignInWorkspace,
                    onOpenQuote = { designId ->
                        editorViewModel.loadDesign(designId)
                        navController.navigate(AppRoute.QuotationPreview(designId))
                    }
                )
            }

            composable<AppRoute.More> { backEntry ->
                val route: AppRoute.More = backEntry.toRoute()
                BackHandler { navigateTopLevel(AppRoute.Home) }
                MoreScreen(
                    settings = settings,
                    rates = rates,
                    shopRules = shopRules,
                    mainViewModel = mainViewModel,
                    editorUiState = editorUiState,
                    editorViewModel = editorViewModel,
                    initialSection = route.section
                )
            }

            composable<AppRoute.Rates> {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.More(section = "rates")) {
                        popUpTo<AppRoute.Rates> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable<AppRoute.SettingsRates> {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.More()) {
                        popUpTo<AppRoute.SettingsRates> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ExpressiveFloatingBottomDock(
    glassEnabled: Boolean,
    isHome: Boolean,
    isNew: Boolean,
    isClients: Boolean,
    isMore: Boolean,
    onHomeClick: () -> Unit,
    onNewDesignClick: () -> Unit,
    onClientsClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val dockShape = RoundedCornerShape(34.dp)
    val dockModifier = if (glassEnabled) {
        Modifier
            .glassSurface(
                shape = dockShape,
                variant = GlassVariant.BAR,
                borderWidth = 1.dp
            )
    } else {
        Modifier
            .shadow(elevation = 8.dp, shape = dockShape, clip = false)
            .clip(dockShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                shape = dockShape
            )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = dockModifier
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveDockTab(
                label = stringResource(R.string.nav_home),
                icon = Icons.Default.Home,
                selected = isHome,
                onClick = onHomeClick,
                testTag = "nav_tab_home"
            )
            ExpressiveDockTab(
                label = stringResource(R.string.nav_new_design),
                icon = Icons.Default.AddBox,
                selected = isNew,
                onClick = onNewDesignClick,
                testTag = "nav_tab_new"
            )
            ExpressiveDockTab(
                label = stringResource(R.string.nav_clients),
                icon = Icons.Default.People,
                selected = isClients,
                onClick = onClientsClick,
                testTag = "nav_tab_clients"
            )
            ExpressiveDockTab(
                label = stringResource(R.string.nav_more),
                icon = Icons.Default.MoreHoriz,
                selected = isMore,
                onClick = onMoreClick,
                testTag = "nav_tab_more"
            )
        }
    }
}

@Composable
private fun ExpressiveDockTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dock_tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dock_tab_fg"
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 16.dp else 0.dp,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dock_tab_pad"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 50.dp, minHeight = 48.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding.coerceAtLeast(0.dp))
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ExpressiveIconBounce(selected = selected) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (selected) null else label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = expandHorizontally(animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(animationSpec = ExpressiveMotion.effectsSpring()),
                exit = shrinkHorizontally(animationSpec = ExpressiveMotion.effectsSpring()) + fadeOut(animationSpec = ExpressiveMotion.effectsSpring())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
