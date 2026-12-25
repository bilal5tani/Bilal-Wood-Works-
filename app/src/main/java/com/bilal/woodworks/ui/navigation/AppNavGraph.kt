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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Tune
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
import com.bilal.woodworks.ui.screens.quotation.PendingQuotesScreen
import com.bilal.woodworks.ui.screens.quotation.QuotationPreviewScreen
import com.bilal.woodworks.ui.screens.rates.RatesScreen
import com.bilal.woodworks.ui.screens.settings.SettingsScreen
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
            dest.hasRoute<AppRoute.Rates>() ||
            dest.hasRoute<AppRoute.SettingsRates>()
    } ?: true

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
                val isRates = currentDest?.hasRoute<AppRoute.Rates>() == true

                val navigateTopLevel: (AppRoute) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                ExpressiveFloatingBottomDock(
                    glassEnabled = glass.enabled,
                    isHome = isHome,
                    isNew = isNew,
                    isClients = isClients,
                    isRates = isRates,
                    onHomeClick = { navigateTopLevel(AppRoute.Home) },
                    onClientsClick = { navigateTopLevel(AppRoute.ClientsOrders) },
                    onRatesClick = { navigateTopLevel(AppRoute.Rates) },
                    onNewDesignClick = { navigateTopLevel(AppRoute.NewDesign()) }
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
                    onStartNewDesign = { navController.navigate(AppRoute.NewDesign()) },
                    onOpenScratchStudio = {
                        scope.launch {
                            val nextIdx = designs.count { it.productType == ProductType.CUSTOM } + 1
                            val studioTitle = context.getString(R.string.scratch_studio_numbered_title, nextIdx)
                            val id = mainViewModel.createScratchStudioDesign(title = studioTitle)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.ScratchStudio(id))
                        }
                    },
                    onOpenPhotoDesign = { navController.navigate(AppRoute.PhotoDesign()) },
                    onOpenDesign = { id ->
                        editorViewModel.loadDesign(id)
                        val entity = designs.firstOrNull { it.id == id }
                        val isStudio = entity?.designJson?.contains("\"isScratchStudio\":true") == true
                        if (isStudio) {
                            navController.navigate(AppRoute.ScratchStudio(id))
                        } else {
                            navController.navigate(AppRoute.Editor3D(id))
                        }
                    },
                    onDeleteDesign = { mainViewModel.deleteDesign(it) },
                    onRenameDesign = { id, newName -> mainViewModel.renameDesign(id, newName) },
                    onOpenClients = { navController.navigate(AppRoute.ClientsOrders) },
                    onOpenSettings = { navController.navigate(AppRoute.SettingsRates) },
                    onOpenPendingQuotes = { navController.navigate(AppRoute.PendingQuotes) }
                )
            }

            composable<AppRoute.NewDesign> { backEntry ->
                val route: AppRoute.NewDesign = backEntry.toRoute()
                NewDesignScreen(
                    defaultUnit = settings.defaultUnit,
                    clients = clients,
                    orders = orders,
                    preselectedOrderId = route.orderId,
                    onCreateDesign = { type, title, w, h, d, t, orderId, starterMode ->
                        scope.launch {
                            val id = mainViewModel.createTemplateDesign(type, title, w, h, d, t, orderId, starterMode)
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.Editor3D(id))
                        }
                    },
                    onOpenPhotoDesign = { orderId ->
                        navController.navigate(AppRoute.PhotoDesign(orderId))
                    },
                    customTemplateCounts = customTemplateCounts,
                    onOpenProductTemplates = { type, orderId ->
                        navController.navigate(AppRoute.ProductTemplates(type.name, orderId))
                    }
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
                            navController.navigate(AppRoute.Editor3D(id))
                        }
                    },
                    onOpenNewScratchStudio = {
                        scope.launch {
                            val id = mainViewModel.createScratchStudioDesign(
                                title = "Custom ${productType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                                orderId = route.orderId
                            )
                            editorViewModel.loadDesign(id)
                            navController.navigate(AppRoute.ScratchStudio(id))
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
                            navController.navigate(AppRoute.Editor3D(route.designId))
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
                        navController.navigate(AppRoute.Editor3D(newDesignId)) {
                            popUpTo<AppRoute.PhotoDesign> { inclusive = true }
                        }
                    }
                )
            }

            composable<AppRoute.Editor3D>(
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) { backEntry ->
                val route: AppRoute.Editor3D = backEntry.toRoute()
                val loadedEntityId = editorUiState.designEntity?.id
                val targetRevisionId = editorViewModel.latestRevisionId(route.designId)
                val activeDesignId = editorUiState.design?.id ?: targetRevisionId

                LaunchedEffect(route.designId, targetRevisionId, loadedEntityId) {
                    if (targetRevisionId != route.designId) {
                        navController.navigate(AppRoute.Editor3D(targetRevisionId)) {
                            popUpTo(AppRoute.Editor3D(route.designId)) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else if (loadedEntityId != targetRevisionId && !editorUiState.isLoading) {
                        editorViewModel.loadDesign(targetRevisionId)
                    }
                }
                val activeEngine = sharedEngine
                if (activeEngine != null) {
                    Editor3DScreen(
                        uiState = editorUiState,
                        ratesList = rates,
                        ratesMap = ratesMap,
                        settings = settings,
                        viewModel = editorViewModel,
                        engine = activeEngine,
                        onBack = { navController.popBackStack() },
                        onOpenSectionEdit = { navController.navigate(AppRoute.SectionEdit(activeDesignId)) },
                        onOpenMaterialCost = { navController.navigate(AppRoute.MaterialCost(activeDesignId)) },
                        onOpenCuttingLayout = { navController.navigate(AppRoute.CuttingLayout(activeDesignId)) },
                        onOpenQuotation = { navController.navigate(AppRoute.QuotationPreview(activeDesignId)) },
                        onCopiedDesign = { newId ->
                            editorViewModel.loadDesign(newId)
                            navController.navigate(AppRoute.Editor3D(newId)) {
                                popUpTo(AppRoute.Editor3D(route.designId)) { inclusive = true }
                            }
                        },
                        onOpenScratchStudio = {
                            navController.navigate(AppRoute.ScratchStudio(activeDesignId))
                        },
                        onOpenArView = {
                            navController.navigate(AppRoute.ArView(activeDesignId))
                        }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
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

            composable<AppRoute.ScratchStudio>(
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) { backEntry ->
                val route: AppRoute.ScratchStudio = backEntry.toRoute()
                val loadedEntityId = editorUiState.designEntity?.id
                val targetRevisionId = editorViewModel.latestRevisionId(route.designId)
                val activeDesignId = editorUiState.design?.id ?: targetRevisionId

                LaunchedEffect(route.designId, targetRevisionId, loadedEntityId) {
                    if (targetRevisionId != route.designId) {
                        navController.navigate(AppRoute.ScratchStudio(targetRevisionId)) {
                            popUpTo(AppRoute.ScratchStudio(route.designId)) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else if (loadedEntityId != targetRevisionId && !editorUiState.isLoading) {
                        editorViewModel.loadDesign(targetRevisionId)
                    }
                }
                val activeEngine = sharedEngine
                if (activeEngine != null) {
                    ScratchStudioScreen(
                        uiState = editorUiState,
                        ratesList = rates,
                        ratesMap = ratesMap,
                        settings = settings,
                        viewModel = editorViewModel,
                        engine = activeEngine,
                        onBack = { navController.popBackStack() },
                        onOpenMaterialCost = { navController.navigate(AppRoute.MaterialCost(activeDesignId)) },
                        onOpenCuttingLayout = { navController.navigate(AppRoute.CuttingLayout(activeDesignId)) },
                        onOpenQuotation = { navController.navigate(AppRoute.QuotationPreview(activeDesignId)) },
                        onSaveAsTemplate = { templateName, category ->
                            val currentModel = editorUiState.design ?: return@ScratchStudioScreen
                            scope.launch {
                                mainViewModel.saveDesignAsTemplate(
                                    sourceModel = currentModel,
                                    templateTitle = templateName,
                                    category = category,
                                    previewImagePath = editorUiState.designEntity?.previewImagePath
                                )
                            }
                        }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            composable<AppRoute.SectionEdit> {
                SectionEditScreen(
                    uiState = editorUiState,
                    settings = settings,
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() }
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
                PendingQuotesScreen(
                    quotations = quotations,
                    designs = designs,
                    orders = orders,
                    clients = clients,
                    currencySymbol = settings.currencySymbol,
                    onBack = { navController.popBackStack() },
                    onOpenQuoteForDesign = { designId ->
                        editorViewModel.loadDesign(designId)
                        navController.navigate(AppRoute.QuotationPreview(designId))
                    },
                    onOpenDesign3D = { designId ->
                        editorViewModel.loadDesign(designId)
                        val entity = designs.firstOrNull { it.id == designId }
                        val isStudio = entity?.designJson?.contains("\"isScratchStudio\":true") == true
                        if (isStudio) {
                            navController.navigate(AppRoute.ScratchStudio(designId))
                        } else {
                            navController.navigate(AppRoute.Editor3D(designId))
                        }
                    },
                    onOpenClient = { clientId -> navController.navigate(AppRoute.ClientDetail(clientId)) },
                    onStartNewDesign = { navController.navigate(AppRoute.NewDesign()) }
                )
            }

            composable<AppRoute.ClientsOrders> {
                ClientsOrdersScreen(
                    clients = clients,
                    orders = orders,
                    viewModel = mainViewModel,
                    onSelectClient = { clientId -> navController.navigate(AppRoute.ClientDetail(clientId)) },
                    designs = designs,
                    quotations = quotations,
                    payments = payments,
                    currencySymbol = settings.currencySymbol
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
                    onOpenDesign = { designId ->
                        editorViewModel.loadDesign(designId)
                        navController.navigate(AppRoute.Editor3D(designId))
                    }
                )
            }

            composable<AppRoute.Rates> {
                RatesScreen(
                    settings = settings,
                    rates = rates,
                    viewModel = mainViewModel
                )
            }

            composable<AppRoute.SettingsRates> {
                SettingsScreen(
                    settings = settings,
                    shopRules = shopRules,
                    viewModel = mainViewModel,
                    onBack = { navController.popBackStack() }
                )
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
    isRates: Boolean,
    onHomeClick: () -> Unit,
    onClientsClick: () -> Unit,
    onRatesClick: () -> Unit,
    onNewDesignClick: () -> Unit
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = dockModifier
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                label = stringResource(R.string.nav_clients),
                icon = Icons.Default.People,
                selected = isClients,
                onClick = onClientsClick,
                testTag = "nav_tab_clients"
            )
            ExpressiveDockTab(
                label = stringResource(R.string.nav_settings),
                icon = Icons.Default.Payments,
                selected = isRates,
                onClick = onRatesClick,
                testTag = "nav_tab_rates"
            )
        }

        ExpressiveDockFab(
            selected = isNew,
            contentDescription = stringResource(R.string.nav_new_design),
            onClick = onNewDesignClick,
            testTag = "nav_fab_new_design"
        )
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

@Composable
private fun ExpressiveDockFab(
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = when {
            pressed -> 14.dp
            selected -> 28.dp
            else -> 20.dp
        },
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "dock_fab_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "dock_fab_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dock_fab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dock_fab_fg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        shadowElevation = 6.dp,
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            ExpressiveIconBounce(selected = selected) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

