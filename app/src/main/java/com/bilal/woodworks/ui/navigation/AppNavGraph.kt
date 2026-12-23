package com.bilal.woodworks.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import com.bilal.woodworks.ui.screens.photodesign.PhotoDesignScreen
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.ui.screens.quotation.QuotationPreviewScreen
import com.bilal.woodworks.ui.screens.rates.RatesScreen
import com.bilal.woodworks.ui.screens.settings.SettingsScreen
import com.bilal.woodworks.ui.screens.studio.ScratchStudioScreen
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
    val sharedEngine = rememberEngine()

    val showBottomBar = currentDest?.let { dest ->
        dest.hasRoute<AppRoute.Home>() ||
            dest.hasRoute<AppRoute.NewDesign>() ||
            dest.hasRoute<AppRoute.ClientsOrders>() ||
            dest.hasRoute<AppRoute.Rates>() ||
            dest.hasRoute<AppRoute.SettingsRates>()
    } ?: true

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                    NavigationBarItem(
                        selected = currentDest?.hasRoute<AppRoute.Home>() == true,
                        onClick = {
                            navController.navigate(AppRoute.Home) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_home)) }
                    )
                    NavigationBarItem(
                        selected = currentDest?.hasRoute<AppRoute.NewDesign>() == true,
                        onClick = {
                            navController.navigate(AppRoute.NewDesign()) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.AddBox, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_new_design)) }
                    )
                    NavigationBarItem(
                        selected = currentDest?.hasRoute<AppRoute.ClientsOrders>() == true,
                        onClick = {
                            navController.navigate(AppRoute.ClientsOrders) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.People, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_clients)) }
                    )
                    NavigationBarItem(
                        selected = currentDest?.hasRoute<AppRoute.Rates>() == true,
                        onClick = {
                            navController.navigate(AppRoute.Rates) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_settings)) }
                    )
                    }
                }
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
                    designs = designs,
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
                    onOpenSettings = { navController.navigate(AppRoute.SettingsRates) }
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
                    }
                )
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
                Editor3DScreen(
                    uiState = editorUiState,
                    ratesList = rates,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = editorViewModel,
                    engine = sharedEngine,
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
                    }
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
                ScratchStudioScreen(
                    uiState = editorUiState,
                    ratesList = rates,
                    ratesMap = ratesMap,
                    settings = settings,
                    viewModel = editorViewModel,
                    engine = sharedEngine,
                    onBack = { navController.popBackStack() },
                    onOpenMaterialCost = { navController.navigate(AppRoute.MaterialCost(activeDesignId)) },
                    onOpenCuttingLayout = { navController.navigate(AppRoute.CuttingLayout(activeDesignId)) },
                    onOpenQuotation = { navController.navigate(AppRoute.QuotationPreview(activeDesignId)) }
                )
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

            composable<AppRoute.QuotationPreview> {
                QuotationPreviewScreen(
                    uiState = editorUiState,
                    settings = settings,
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() }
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
