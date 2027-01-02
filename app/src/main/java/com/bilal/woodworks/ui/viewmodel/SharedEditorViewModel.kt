package com.bilal.woodworks.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bilal.woodworks.data.local.db.*
import com.bilal.woodworks.data.local.prefs.AiModelPreference
import com.bilal.woodworks.data.local.prefs.AiProviderType
import com.bilal.woodworks.data.local.prefs.AiResponseLanguage
import com.bilal.woodworks.data.local.prefs.AiResponseStyle
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.data.local.prefs.SettingsDataStore
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.data.repository.WoodCraftRepository
import com.bilal.woodworks.domain.calc.*
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.DesignHistoryManager
import com.bilal.woodworks.domain.resize.Phase2ResizeEngine
import com.bilal.woodworks.domain.resize.RuleValidator
import com.bilal.woodworks.domain.resize.SmartResizeEngine
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.templates.Phase2TemplateGenerators
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MainViewModel(
    private val repository: WoodCraftRepository,
    private val settingsStore: SettingsDataStore
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val clients: StateFlow<List<ClientEntity>> = repository.clientsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repository.ordersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val designs: StateFlow<List<DesignEntity>> = repository.designsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quotations: StateFlow<List<QuotationEntity>> = repository.quotationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repository.paymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rates: StateFlow<List<MaterialRateEntity>> = repository.ratesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopRules: StateFlow<List<ShopRuleEntity>> = repository.shopRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setLanguage(isUrdu: Boolean) {
        viewModelScope.launch { settingsStore.setLanguage(isUrdu) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDefaultUnit(unit: UnitSystem) {
        viewModelScope.launch { settingsStore.setDefaultUnit(unit) }
    }

    fun setGlassmorphismEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGlassmorphismEnabled(enabled) }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { settingsStore.setGlassOpacity(opacity) }
    }

    fun setGlassBlurRadiusDp(radiusDp: Float) {
        viewModelScope.launch { settingsStore.setGlassBlurRadiusDp(radiusDp) }
    }

    fun setGlassTintPreset(preset: com.bilal.woodworks.ui.theme.GlassTintPreset) {
        viewModelScope.launch { settingsStore.setGlassTintPreset(preset) }
    }

    fun setGlassBorderEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGlassBorderEnabled(enabled) }
    }

    fun setGlassShadowEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGlassShadowEnabled(enabled) }
    }

    fun applyGlassPreset(
        enabled: Boolean = true,
        opacity: Float,
        blurRadiusDp: Float,
        tintPreset: com.bilal.woodworks.ui.theme.GlassTintPreset? = null,
        borderEnabled: Boolean = true,
        shadowEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            settingsStore.applyGlassPreset(
                enabled = enabled,
                opacity = opacity,
                blurRadiusDp = blurRadiusDp,
                tintPreset = tintPreset,
                borderEnabled = borderEnabled,
                shadowEnabled = shadowEnabled
            )
        }
    }

    fun setJoineryConnectMode(mode: JoineryConnectMode) {
        viewModelScope.launch { settingsStore.setJoineryConnectMode(mode) }
    }

    fun setDefaultJointType(jointType: JointType?) {
        viewModelScope.launch { settingsStore.setDefaultJointType(jointType) }
    }

    fun setJointContactToleranceMm(toleranceMm: Float) {
        viewModelScope.launch { settingsStore.setJointContactToleranceMm(toleranceMm) }
    }

    fun setShowJointsInViewer(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowJointsInViewer(show) }
    }

    fun setShowAdvancedJoints(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowAdvancedJoints(show) }
    }

    fun setMyWorkshopTools(tools: Set<com.bilal.woodworks.domain.model.WorkshopTool>) {
        viewModelScope.launch { settingsStore.setMyWorkshopTools(tools) }
    }

    fun updateAiSettings(
        assistEnabled: Boolean? = null,
        responseLanguage: AiResponseLanguage? = null,
        responseStyle: AiResponseStyle? = null,
        modelPreference: AiModelPreference? = null,
        includeFinishInPlan: Boolean? = null,
        includeJointsInPlan: Boolean? = null,
        providerType: AiProviderType? = null,
        customBaseUrl: String? = null,
        customModelId: String? = null
    ) {
        viewModelScope.launch {
            settingsStore.updateAiSettings(
                assistEnabled = assistEnabled,
                responseLanguage = responseLanguage,
                responseStyle = responseStyle,
                modelPreference = modelPreference,
                includeFinishInPlan = includeFinishInPlan,
                includeJointsInPlan = includeJointsInPlan,
                providerType = providerType,
                customBaseUrl = customBaseUrl,
                customModelId = customModelId
            )
        }
    }

    fun resetAiSettings() {
        viewModelScope.launch { settingsStore.resetAiSettings() }
    }

    fun updateShopProfile(
        name: String,
        phone: String,
        address: String,
        currency: String,
        terms: String,
        logoPath: String? = null
    ) {
        viewModelScope.launch {
            settingsStore.updateShopProfile(name, phone, address, currency, terms, logoPath)
        }
    }

    fun saveClient(name: String, phone: String, address: String, existingId: String? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.upsertClient(
                ClientEntity(
                    id = existingId ?: UUID.randomUUID().toString(),
                    name = name.trim(),
                    phone = phone.trim(),
                    address = address.trim()
                )
            )
        }
    }

    fun deleteClient(clientId: String) {
        viewModelScope.launch { repository.deleteClient(clientId) }
    }

    fun saveOrder(
        clientId: String,
        title: String,
        status: OrderStatus = OrderStatus.QUOTATION,
        deliveryDateMillis: Long? = null,
        reminderEnabled: Boolean = false,
        existingOrder: OrderEntity? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val order = existingOrder?.copy(
                title = title.trim(),
                status = status,
                deliveryDateMillis = deliveryDateMillis,
                reminderEnabled = reminderEnabled,
                updatedAt = System.currentTimeMillis()
            ) ?: OrderEntity(
                id = UUID.randomUUID().toString(),
                clientId = clientId,
                title = title.trim(),
                status = status,
                deliveryDateMillis = deliveryDateMillis,
                reminderEnabled = reminderEnabled
            )
            repository.upsertOrder(order)
        }
    }

    fun updateOrderStatus(order: OrderEntity, status: OrderStatus) {
        viewModelScope.launch {
            repository.upsertOrder(order.copy(status = status, updatedAt = System.currentTimeMillis()))
        }
    }

    fun addPayment(orderId: String, amount: Double, isAdvance: Boolean, note: String) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.upsertPayment(
                PaymentEntity(
                    id = UUID.randomUUID().toString(),
                    orderId = orderId,
                    amount = amount,
                    isAdvance = isAdvance,
                    note = note.trim()
                )
            )
        }
    }

    fun saveMaterialRate(rate: MaterialRateEntity) {
        viewModelScope.launch {
            repository.upsertRate(rate.copy(isSampleRate = false))
        }
    }

    fun addCustomRate(
        name: String,
        category: MaterialCategory,
        unit: String,
        rate: Double,
        thicknessMm: Double,
        colorHex: Long? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val prefix = when (category) {
                MaterialCategory.SOLID_WOOD -> "wood_"
                MaterialCategory.SHEET -> "sheet_"
                MaterialCategory.HARDWARE -> "hw_"
                MaterialCategory.FINISHING -> "finish_"
                else -> "mat_"
            }
            val id = prefix + UUID.randomUUID().toString().take(8)
            val resolvedColor = colorHex ?: MaterialColorCatalog.factoryDefaultHex(id, category)
            repository.upsertRate(
                MaterialRateEntity(
                    id = id,
                    name = name.trim(),
                    nameUrdu = name.trim(),
                    category = category,
                    unit = unit,
                    rate = rate,
                    defaultThicknessMm = thicknessMm,
                    colorHex = resolvedColor,
                    isSampleRate = false
                )
            )
        }
    }

    fun deleteMaterialRate(id: String) {
        viewModelScope.launch { repository.deleteRate(id) }
    }

    fun saveShopRule(rule: ShopRuleEntity) {
        viewModelScope.launch { repository.upsertShopRule(rule) }
    }

    fun deleteDesign(designId: String) {
        viewModelScope.launch { repository.deleteDesign(designId) }
    }

    fun renameDesign(designId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.renameDesign(designId, trimmed) }
    }

    suspend fun createTemplateDesign(
        productType: ProductType,
        title: String,
        widthMm: Double,
        heightMm: Double,
        depthMm: Double,
        thicknessMm: Double,
        orderId: String?,
        customStarterMode: CustomStarterMode = CustomStarterMode.BOX_FRAME
    ): String {
        val model = when (productType) {
            ProductType.ALMARI -> DesignTemplateGenerator.createDefaultAlmari(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.TABLE -> DesignTemplateGenerator.createDefaultTable(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.DOOR_CHOWKHAT -> DesignTemplateGenerator.createDefaultDoor(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.CHAIR -> Phase2TemplateGenerators.createDefaultChair(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.STOOL -> Phase2TemplateGenerators.createDefaultStool(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.BED -> Phase2TemplateGenerators.createDefaultBed(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.WINDOW_FRAME -> Phase2TemplateGenerators.createDefaultWindow(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.KITCHEN_CABINET -> Phase2TemplateGenerators.createDefaultKitchenCabinet(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.SHELF_RACK -> Phase2TemplateGenerators.createDefaultShelfRack(title, widthMm, heightMm, depthMm, thicknessMm)
            ProductType.CUSTOM -> FreeDesignEngine.createDefaultCustomDesign(
                title = title,
                widthMm = widthMm,
                heightMm = heightMm,
                depthMm = depthMm,
                thicknessMm = thicknessMm,
                starterMode = customStarterMode
            )
        }
        val entity = repository.saveNewDesign(model, orderId)
        return entity.id
    }

    suspend fun createScratchStudioDesign(
        title: String = "Scratch Project",
        widthMm: Double = 1828.8,
        heightMm: Double = 2133.6,
        depthMm: Double = 609.6,
        thicknessMm: Double = 19.0,
        orderId: String? = null
    ): String {
        val model = FreeDesignEngine.createDefaultCustomDesign(
            title = title.ifBlank { "Scratch Project" },
            widthMm = widthMm,
            heightMm = heightMm,
            depthMm = depthMm,
            thicknessMm = thicknessMm,
            starterMode = CustomStarterMode.BLANK,
            isScratchStudio = true
        )
        val entity = repository.saveNewDesign(model, orderId)
        return entity.id
    }

    suspend fun saveDesignAsTemplate(
        sourceModel: DesignModel,
        templateTitle: String,
        category: ProductType,
        previewImagePath: String? = null
    ): String {
        val entity = repository.saveAsTemplate(
            sourceModel = sourceModel,
            templateTitle = templateTitle,
            category = category,
            previewImagePath = previewImagePath
        )
        return entity.id
    }

    suspend fun cloneTemplateForClient(
        templateEntity: DesignEntity,
        orderId: String? = null
    ): String? {
        return repository.cloneTemplateToDesign(templateEntity, orderId = orderId)?.id
    }

    suspend fun exportBackup(): String = repository.exportBackupJson()

    suspend fun importBackup(json: String): Result<Unit> = repository.importBackupJson(json)

    class Factory(
        private val repository: WoodCraftRepository,
        private val settingsStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsStore) as T
        }
    }
}

enum class CameraPreset {
    ISOMETRIC,
    PERSPECTIVE,
    TOP,
    LEFT,
    RIGHT,
    BOTTOM,
    FRONT,
    BACK
}

data class EditorUiState(
    val isLoading: Boolean = true,
    val designEntity: DesignEntity? = null,
    val design: DesignModel? = null,
    val cuttingResult: CuttingOptimizationResult = CuttingOptimizationResult(emptyList()),
    val costBreakdown: CostBreakdown? = null,
    val costDelta: Double = 0.0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val selectedPartId: String? = null,
    val selectedPartIds: Set<String> = emptySet(),
    val selectedCompartmentId: String? = null,
    val doorsOpen: Boolean = false,
    val explodedFactor: Float = 0f,
    val showDimensions: Boolean = true,
    val showAllPartsDimensions: Boolean = true,
    val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
    val suggestions: List<ShopRuleSuggestion> = emptyList(),
    val blockedReason: ResizeBlockedReason? = null,
    val linkedClient: ClientEntity? = null,
    val linkedOrder: OrderEntity? = null,
    val advancePaid: Double = 0.0,
    val revisionNoticeNumber: Int? = null,
    val activeUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR,
    val isWireframeMode: Boolean = false,
    val isTransformGizmoMode: Boolean = true,
    val isEdgeEditMode: Boolean = false,
    val isMovePartMode: Boolean = false,
    val isRotatePartMode: Boolean = false,
    val isScalePartMode: Boolean = false,
    val isPanMode: Boolean = false,
    val isMultiSelectMode: Boolean = false,
    val isTapeMeasureMode: Boolean = false,
    val tapeMeasureAnchorA: TapeAnchor? = null,
    val tapeMeasureActive: TapeMeasurement? = null,
    val tapeMeasurePointMode: TapePointMode = TapePointMode.FACE_CLEARANCE,
    val pinnedTapeMeasurements: List<TapeMeasurement> = emptyList(),
    val focusPartTrigger: Int = 0,
    val resetCameraTrigger: Int = 0,
    val cameraPresetTrigger: Int = 0,
    val viewerShowGrid: Boolean = true,
    val viewerGridSpacingMm: Int = 150,
    val viewerShowAxes: Boolean = true,
    val viewerTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    val viewerLightingBrightness: Float = 1.0f,
    val viewerLightingPreset: com.bilal.woodworks.data.local.prefs.LightingPreset = com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO,
    val viewerShadowsEnabled: Boolean = true,
    val viewerLightAzimuthDeg: Float = 38f,
    val viewerLightElevationDeg: Float = 52f,
    val viewerShadowIntensity: Float = 0.65f,
    val viewerCameraSensitivity: Float = 1.0f,
    val viewerSmartGuidesEnabled: Boolean = true,
    val viewerGizmoSize: GizmoSize = GizmoSize.MEDIUM,
    val viewerGizmoToolMode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    val viewerGizmoFlipSensitivity: Float = 1.0f,
    val viewerGizmoRotationSensitivity: Float = 1.0f,
    val viewerGizmoScalingSensitivity: Float = 1.0f,
    val solidWoodStockLengthFt: Int = 0,
    val isSimpleCarpenterMode: Boolean = true,
    val tapeStepMm: Double = 25.4,
    val joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    val defaultJointType: JointType? = null,
    val jointContactToleranceMm: Float = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM.toFloat(),
    val showJointsInViewer: Boolean = false,
    val showAdvancedJoints: Boolean = false,
    val myWorkshopTools: Set<com.bilal.woodworks.domain.model.WorkshopTool> = com.bilal.woodworks.domain.model.WorkshopTool.defaultAll,
    val glassmorphismEnabled: Boolean = true,
    val glassOpacity: Float = com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY,
    val glassBlurRadiusDp: Float = com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP,
    val glassTintPreset: com.bilal.woodworks.ui.theme.GlassTintPreset = com.bilal.woodworks.ui.theme.GlassTintPreset.WARM_CREAM,
    val glassBorderEnabled: Boolean = true,
    val glassShadowEnabled: Boolean = true,
    val pendingChoolAttachPair: TouchJoinCandidate? = null,
    val previewGhostJoint: FrameChoolJoint? = null,
    val focusJointRequest: FrameChoolJoint? = null,
    val showJointListSheet: Boolean = false
)

class EditorViewModel(
    private val repository: WoodCraftRepository
) : ViewModel() {

    private var history: DesignHistoryManager? = null
    private val saveMutex = Mutex()
    private var pendingSaveJob: Job? = null
    private var computeJob: Job? = null
    private var computeGeneration: Long = 0L
    private var pendingSaveModel: DesignModel? = null
    private val revisionForwardMap = mutableMapOf<String, String>()
    private data class SavedToolSnapshot(
        val isTransformGizmoMode: Boolean,
        val isEdgeEditMode: Boolean,
        val isMovePartMode: Boolean,
        val isRotatePartMode: Boolean,
        val isScalePartMode: Boolean,
        val isPanMode: Boolean,
        val isTapeMeasureMode: Boolean
    )

    private var toolBeforeMultiSelect: SavedToolSnapshot? = null

    private fun captureToolSnapshot(st: EditorUiState): SavedToolSnapshot = SavedToolSnapshot(
        isTransformGizmoMode = st.isTransformGizmoMode,
        isEdgeEditMode = st.isEdgeEditMode,
        isMovePartMode = st.isMovePartMode,
        isRotatePartMode = st.isRotatePartMode,
        isScalePartMode = st.isScalePartMode,
        isPanMode = st.isPanMode,
        isTapeMeasureMode = st.isTapeMeasureMode
    )

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    val viewerSettingsUiState: StateFlow<com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsUiState> =
        _state.map { st ->
            val customSpec = st.design?.spec as? ProductSpec.CustomSpec
            com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsUiState(
                unit = st.activeUnit,
                theme = st.viewerTheme,
                brightness = st.viewerLightingBrightness,
                lightingPreset = st.viewerLightingPreset,
                shadowsEnabled = st.viewerShadowsEnabled,
                lightAzimuthDeg = st.viewerLightAzimuthDeg,
                lightElevationDeg = st.viewerLightElevationDeg,
                shadowIntensity = st.viewerShadowIntensity,
                orbitSpeed = st.viewerCameraSensitivity,
                showGrid = st.viewerShowGrid,
                gridSpacingMm = st.viewerGridSpacingMm,
                showAxes = st.viewerShowAxes,
                smartGuidesEnabled = st.viewerSmartGuidesEnabled,
                showDimensions = st.showDimensions,
                showAllPartsDimensions = st.showAllPartsDimensions,
                snapEnabled = customSpec?.snapEnabled,
                snapGridMm = customSpec?.snapGridMm ?: 12.7,
                gizmoSize = st.viewerGizmoSize,
                gizmoToolMode = st.viewerGizmoToolMode,
                gizmoFlipSensitivity = st.viewerGizmoFlipSensitivity,
                gizmoRotationSensitivity = st.viewerGizmoRotationSensitivity,
                gizmoScalingSensitivity = st.viewerGizmoScalingSensitivity,
                joineryConnectMode = st.joineryConnectMode,
                defaultJointType = st.defaultJointType,
                jointContactToleranceMm = st.jointContactToleranceMm,
                showJointsInViewer = st.showJointsInViewer,
                glassmorphismEnabled = st.glassmorphismEnabled,
                glassOpacity = st.glassOpacity,
                glassBlurRadiusDp = st.glassBlurRadiusDp,
                glassTintPreset = st.glassTintPreset,
                glassBorderEnabled = st.glassBorderEnabled,
                glassShadowEnabled = st.glassShadowEnabled
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsUiState()
        )

    /** Projected design document, cost, cutting, and linked client/order state slice. */
    val designState: StateFlow<DesignState> = _state
        .designSlice()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = _state.value.toDesignState()
        )

    /** Projected joinery mode, workshop tools, and overlay preview state slice. */
    val joineryState: StateFlow<JoineryState> = _state
        .joinerySlice()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = _state.value.toJoineryState()
        )

    /** Projected selection and active editing/measurement tool mode state slice. */
    val selectionState: StateFlow<SelectionState> = _state
        .selectionSlice()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = _state.value.toSelectionState()
        )

    /** Projected camera, lighting, grid, gizmo, and glass styling state slice. */
    val viewerState: StateFlow<ViewerState> = _state
        .viewerSlice()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = _state.value.toViewerState()
        )

    /**
     * Cached joinery extraction result — recomputed only when design parts/assignments,
     * connect mode, default joint type, or contact tolerance change (never per recomposition).
     */
    val joineryResult: StateFlow<JointExtractionResult> = _state
        .map { st ->
            JoineryCacheKey(
                design = st.design,
                connectMode = st.joineryConnectMode,
                defaultJointType = st.defaultJointType,
                contactToleranceMm = st.jointContactToleranceMm
            )
        }
        .distinctUntilChanged()
        .map { key ->
            val d = key.design ?: return@map JointExtractionResult()
            FrameJoineryEngine.extractJoineryResult(
                design = d,
                connectMode = key.connectMode,
                defaultJointType = key.defaultJointType,
                contactToleranceMm = key.contactToleranceMm.toDouble()
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JointExtractionResult())

    private data class JoineryCacheKey(
        val design: DesignModel?,
        val connectMode: JoineryConnectMode,
        val defaultJointType: JointType?,
        val contactToleranceMm: Float
    )

    fun latestRevisionId(designId: String): String {
        var cur = designId
        val visited = HashSet<String>()
        while (visited.add(cur)) {
            val next = revisionForwardMap[cur] ?: break
            cur = next
        }
        return cur
    }

    val ratesList: StateFlow<List<MaterialRateEntity>> = repository.ratesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ratesMap: StateFlow<Map<String, MaterialRateInfo>> = repository.domainRatesMapFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val shopRules: StateFlow<List<ShopRule>> = repository.domainShopRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    init {
        viewModelScope.launch {
            settings.collect { s ->
                _state.update {
                    it.copy(
                        activeUnit = s.defaultUnit,
                        showDimensions = s.viewerShowDimensions,
                        showAllPartsDimensions = s.viewerShowAllDimensions,
                        viewerShowGrid = s.viewerShowGrid,
                        viewerGridSpacingMm = s.viewerGridSpacingMm,
                        viewerShowAxes = s.viewerShowAxes,
                        viewerTheme = s.viewerTheme,
                        viewerLightingBrightness = s.viewerLightingBrightness,
                        viewerLightingPreset = s.viewerLightingPreset,
                        viewerShadowsEnabled = s.viewerShadowsEnabled,
                        viewerLightAzimuthDeg = s.viewerLightAzimuthDeg,
                        viewerLightElevationDeg = s.viewerLightElevationDeg,
                        viewerShadowIntensity = s.viewerShadowIntensity,
                        viewerCameraSensitivity = s.viewerCameraSensitivity,
                        viewerSmartGuidesEnabled = s.viewerSmartGuidesEnabled,
                        viewerGizmoSize = s.viewerGizmoSize,
                        viewerGizmoToolMode = s.viewerGizmoToolMode,
                        viewerGizmoFlipSensitivity = s.viewerGizmoFlipSensitivity,
                        viewerGizmoRotationSensitivity = s.viewerGizmoRotationSensitivity,
                        viewerGizmoScalingSensitivity = s.viewerGizmoScalingSensitivity,
                        joineryConnectMode = s.joineryConnectMode,
                        defaultJointType = s.defaultJointType,
                        jointContactToleranceMm = s.jointContactToleranceMm,
                        showJointsInViewer = s.showJointsInViewer,
                        showAdvancedJoints = s.showAdvancedJoints,
                        myWorkshopTools = s.myWorkshopTools,
                        glassmorphismEnabled = s.glassmorphismEnabled,
                        glassOpacity = s.glassOpacity,
                        glassBlurRadiusDp = s.glassBlurRadiusDp,
                        glassTintPreset = s.glassTintPreset,
                        glassBorderEnabled = s.glassBorderEnabled,
                        glassShadowEnabled = s.glassShadowEnabled,
                        pendingChoolAttachPair = if (s.joineryConnectMode == JoineryConnectMode.AUTO_SMART) null else it.pendingChoolAttachPair
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(ratesMap, shopRules) { rMap, rules -> rMap to rules }
                .collect { (rMap, rules) ->
                    val currentDesign = _state.value.design ?: return@collect
                    recalculate(currentDesign, rMap, rules, delta = 0.0)
                }
        }
    }

    fun setActiveUnit(unit: UnitSystem, persist: Boolean = true) {
        _state.update { it.copy(activeUnit = unit) }
        if (persist) {
            viewModelScope.launch { repository.setDefaultUnit(unit) }
        }
    }

    fun loadDesign(designId: String) {
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        pendingSaveModel = null
        computeJob?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, blockedReason = null) }
            val loaded = withContext(Dispatchers.IO) {
                val entity = repository.getDesignEntity(designId) ?: return@withContext null
                val model = repository.decodeDesignModel(entity.designJson) ?: return@withContext null
                val rebuilt = withContext(Dispatchers.Default) {
                    DesignTemplateGenerator.rebuildDesign(model)
                }
                val order = entity.orderId?.let { repository.getOrderEntity(it) }
                val client = order?.clientId?.let { repository.getClientEntity(it) }
                val advance = order?.let {
                    repository.observePaymentsForOrder(it.id).first().sumOf { p -> p.amount }
                } ?: 0.0
                LoadedDesignBundle(entity, rebuilt, order, client, advance)
            }
            if (loaded == null) {
                _state.update { it.copy(isLoading = false) }
                return@launch
            }
            history = DesignHistoryManager(loaded.design)

            val firstCompId = when (val s = loaded.design.spec) {
                is ProductSpec.AlmariSpec -> s.compartments.firstOrNull()?.id
                is ProductSpec.KitchenCabinetSpec -> s.units.firstOrNull()?.id
                else -> null
            }
            _state.update { cur ->
                val isDifferentDesign = cur.designEntity?.id != loaded.entity.id
                val hasActiveEditTool = cur.isTransformGizmoMode || cur.isMovePartMode ||
                    cur.isRotatePartMode || cur.isScalePartMode || cur.isEdgeEditMode
                val validIds = if (isDifferentDesign) {
                    emptySet()
                } else {
                    effectiveSelectedIds(cur).filter { id ->
                        loaded.design.parts.any { it.id == id }
                    }.toSet()
                }
                val fallbackPartId = if (hasActiveEditTool) loaded.design.parts.firstOrNull()?.id else null
                val nextSelectedIds = if (validIds.isNotEmpty()) validIds else setOfNotNull(fallbackPartId)
                val nextSelectedPartId = when {
                    !isDifferentDesign && cur.selectedPartId != null &&
                        loaded.design.parts.any { it.id == cur.selectedPartId } -> cur.selectedPartId
                    else -> nextSelectedIds.firstOrNull()
                }
                cur.copy(
                    isLoading = false,
                    designEntity = loaded.entity,
                    design = loaded.design,
                    selectedPartId = nextSelectedPartId,
                    selectedPartIds = nextSelectedIds,
                    selectedCompartmentId = firstCompId,
                    blockedReason = null,
                    linkedOrder = loaded.order,
                    linkedClient = loaded.client,
                    advancePaid = loaded.advance,
                    revisionNoticeNumber = if (loaded.entity.hasSavedQuotation) loaded.entity.revisionNumber + 1 else null
                )
            }
            recalculate(loaded.design, ratesMap.value, shopRules.value, delta = 0.0)
        }
    }

    private data class LoadedDesignBundle(
        val entity: DesignEntity,
        val design: DesignModel,
        val order: OrderEntity?,
        val client: ClientEntity?,
        val advance: Double
    )

    private fun scheduleSave(model: DesignModel, immediate: Boolean = false) {
        pendingSaveModel = model
        pendingSaveJob?.cancel()
        pendingSaveJob = viewModelScope.launch {
            if (!immediate) {
                delay(SAVE_DEBOUNCE_MS)
            }
            val modelToSave = pendingSaveModel ?: return@launch
            pendingSaveModel = null
            persistDesignSerialized(modelToSave)
        }
    }

    /**
     * Immediately persists the current design (refreshing updatedAt so it appears at the top of
     * Home Screen Recent Designs). Skips creating a duplicate revision if a quoted design has no
     * pending unsaved edits.
     */
    fun saveDesignNow(onSaved: (() -> Unit)? = null) {
        val currentEntity = _state.value.designEntity
        val pending = pendingSaveModel
        val modelToSave = when {
            pending != null -> pending
            currentEntity == null -> _state.value.design
            !currentEntity.hasSavedQuotation -> _state.value.design
            else -> null
        }
        if (modelToSave == null) {
            onSaved?.invoke()
            return
        }
        pendingSaveModel = null
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        viewModelScope.launch {
            persistDesignSerialized(modelToSave)
            onSaved?.invoke()
        }
    }

    /**
     * Auto-saves any pending debounced changes (or an unsaved new design) immediately before
     * leaving the editor, without creating a duplicate revision on an unmodified quoted design.
     */
    fun flushPendingSave(onDone: (() -> Unit)? = null) {
        val pending = pendingSaveModel
        val currentEntity = _state.value.designEntity
        val modelToSave = when {
            pending != null -> pending
            currentEntity == null -> _state.value.design
            else -> null
        }
        if (modelToSave == null) {
            onDone?.invoke()
            return
        }
        pendingSaveModel = null
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        viewModelScope.launch {
            persistDesignSerialized(modelToSave)
            onDone?.invoke()
        }
    }

    private suspend fun persistDesignSerialized(model: DesignModel): DesignEntity? {
        return saveMutex.withLock {
            val currentEntity = _state.value.designEntity
            val modelWithId = currentEntity?.let { model.copy(id = it.id) } ?: model
            val savedEntity = withContext(Dispatchers.IO) {
                repository.saveDesignSafely(currentEntity, modelWithId)
            }
            val idChanged = currentEntity != null && savedEntity.id != currentEntity.id
            if (idChanged && currentEntity != null) {
                revisionForwardMap[currentEntity.id] = savedEntity.id
            }
            _state.update { st ->
                val latestDesign = st.design
                val updatedDesign = when {
                    latestDesign == null -> modelWithId.copy(id = savedEntity.id)
                    idChanged -> latestDesign.copy(id = savedEntity.id)
                    else -> latestDesign
                }
                st.copy(
                    designEntity = savedEntity,
                    design = updatedDesign,
                    revisionNoticeNumber = if (savedEntity.hasSavedQuotation) savedEntity.revisionNumber + 1 else null
                )
            }
            savedEntity
        }
    }

    private fun applyMutation(
        newDesign: DesignModel,
        suggestions: List<ShopRuleSuggestion>? = null
    ) {
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        val currentId = _state.value.designEntity?.id ?: _state.value.design?.id ?: newDesign.id
        val normalizedDesign = if (newDesign.id != currentId) newDesign.copy(id = currentId) else newDesign
        val mgr = history ?: DesignHistoryManager(normalizedDesign).also { history = it }
        mgr.commit(normalizedDesign)

        // Immediately reflect the mutated model and undo/redo availability; compute heavy geometry/cost off Main.
        _state.update {
            it.copy(
                design = normalizedDesign,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                suggestions = suggestions ?: it.suggestions,
                blockedReason = null
            )
        }

        val ratesSnapshot = ratesMap.value
        val rulesSnapshot = shopRules.value
        val stockLenFt = _state.value.solidWoodStockLengthFt
        val gen = ++computeGeneration
        computeJob?.cancel()
        computeJob = viewModelScope.launch {
            val (cutting, breakdown, computedSuggestions) = withContext(Dispatchers.Default) {
                val (c, b) = computeAll(normalizedDesign, ratesSnapshot, rulesSnapshot, stockLenFt)
                val s = suggestions ?: RuleValidator.validateDesign(normalizedDesign, rulesSnapshot)
                Triple(c, b, s)
            }
            if (gen == computeGeneration) {
                _state.update {
                    it.copy(
                        cuttingResult = cutting,
                        costBreakdown = breakdown,
                        costDelta = breakdown.finalTotal - prevCost,
                        suggestions = computedSuggestions
                    )
                }
            }
        }

        scheduleSave(normalizedDesign)
    }

    private fun handleOutcome(outcome: ResizeOutcome) {
        when (outcome) {
            is ResizeOutcome.Success -> applyMutation(outcome.updatedDesign, outcome.suggestions)
            is ResizeOutcome.Blocked -> _state.update { it.copy(blockedReason = outcome.reason) }
        }
    }

    fun clearBlockedReason() {
        _state.update { it.copy(blockedReason = null) }
    }

    fun dismissSuggestion(suggestion: ShopRuleSuggestion) {
        _state.update { st -> st.copy(suggestions = st.suggestions.filterNot { it == suggestion }) }
    }

    fun acceptSuggestion(suggestion: ShopRuleSuggestion) {
        val current = _state.value.design ?: return
        handleOutcome(SmartResizeEngine.applySuggestion(current, suggestion, shopRules.value))
    }

    fun resizeOverall(widthMm: Double, heightMm: Double, depthMm: Double, thicknessMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(
            SmartResizeEngine.resizeOverallDimensions(
                current, widthMm, heightMm, depthMm, thicknessMm, shopRules.value
            )
        )
    }

    /** Read-only preview of cost & sheet count impact for AR Fit Check using the real SmartResizeEngine. */
    data class ResizePreviewImpact(
        val currentTotal: Double,
        val newTotal: Double,
        val costDelta: Double,
        val currentSheets: Int,
        val newSheets: Int,
        val sheetDelta: Int,
        val isBlocked: Boolean,
        val blockedReason: ResizeBlockedReason? = null
    )

    fun previewResizeImpact(
        widthMm: Double,
        heightMm: Double,
        depthMm: Double
    ): ResizePreviewImpact? {
        val st = _state.value
        val current = st.design ?: return null
        val thicknessMm = current.parts.firstOrNull { it.materialCategory == MaterialCategory.SHEET }?.thicknessMm
            ?: current.parts.firstOrNull()?.thicknessMm
            ?: 18.0
        val currentTotal = st.costBreakdown?.finalTotal ?: 0.0
        val currentSheets = st.cuttingResult.groups.sumOf { it.totalSheets }

        val outcome = SmartResizeEngine.resizeOverallDimensions(
            current, widthMm, heightMm, depthMm, thicknessMm, shopRules.value
        )
        return when (outcome) {
            is ResizeOutcome.Success -> {
                val (newCutting, newCost) = computeAll(outcome.updatedDesign, ratesMap.value, shopRules.value)
                val newSheets = newCutting.groups.sumOf { it.totalSheets }
                ResizePreviewImpact(
                    currentTotal = currentTotal,
                    newTotal = newCost.finalTotal,
                    costDelta = newCost.finalTotal - currentTotal,
                    currentSheets = currentSheets,
                    newSheets = newSheets,
                    sheetDelta = newSheets - currentSheets,
                    isBlocked = false
                )
            }
            is ResizeOutcome.Blocked -> ResizePreviewImpact(
                currentTotal = currentTotal,
                newTotal = currentTotal,
                costDelta = 0.0,
                currentSheets = currentSheets,
                newSheets = currentSheets,
                sheetDelta = 0,
                isBlocked = true,
                blockedReason = outcome.reason
            )
        }
    }

    /** Applies AR-suggested dimensions via the existing SmartResizeEngine. Returns true if applied. */
    fun applyArSuggestedResize(widthMm: Double, heightMm: Double, depthMm: Double): Boolean {
        val current = _state.value.design ?: return false
        val thicknessMm = current.parts.firstOrNull { it.materialCategory == MaterialCategory.SHEET }?.thicknessMm
            ?: current.parts.firstOrNull()?.thicknessMm
            ?: 18.0
        val outcome = SmartResizeEngine.resizeOverallDimensions(
            current, widthMm, heightMm, depthMm, thicknessMm, shopRules.value
        )
        handleOutcome(outcome)
        return outcome is ResizeOutcome.Success
    }

    fun selectCompartment(compId: String) {
        _state.update { it.copy(selectedCompartmentId = compId, blockedReason = null) }
    }

    fun resizeCompartmentWidth(compId: String, newWidthMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(SmartResizeEngine.resizeCompartmentWidth(current, compId, newWidthMm, shopRules.value))
    }

    fun nudgeCompartmentWidth(compId: String, deltaMm: Double) {
        val spec = _state.value.design?.spec as? ProductSpec.AlmariSpec ?: return
        val comp = spec.compartments.firstOrNull { it.id == compId } ?: return
        resizeCompartmentWidth(compId, comp.widthMm + deltaMm)
    }

    fun toggleCompartmentLock(compId: String) {
        val current = _state.value.design ?: return
        applyMutation(SmartResizeEngine.toggleCompartmentLock(current, compId))
    }

    fun addCompartment(copyFromId: String? = null) {
        val current = _state.value.design ?: return
        handleOutcome(SmartResizeEngine.addOrCopyCompartment(current, copyFromId, shopRules.value))
    }

    fun removeCompartment(compId: String) {
        val current = _state.value.design ?: return
        handleOutcome(SmartResizeEngine.removeCompartment(current, compId, shopRules.value))
    }

    fun updateCompartmentInternals(
        compId: String,
        shelves: Int? = null,
        drawers: Int? = null,
        rod: Boolean? = null,
        doorType: AlmariDoorType? = null,
        doorCount: Int? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            SmartResizeEngine.updateCompartmentInternals(
                current, compId, shelves, drawers, rod, doorType, doorCount, shopRules.value
            )
        )
    }

    fun resizeDoorPanelHeight(panelIndex: Int, newHeightMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(SmartResizeEngine.resizeDoorPanelHeight(current, panelIndex, newHeightMm, shopRules.value))
    }

    fun updateDoorConfig(
        doorStyle: DoorStyle? = null,
        leafType: DoorLeafType? = null,
        openingSide: OpeningSide? = null,
        panelCount: Int? = null,
        frameWidthMm: Double? = null,
        togglePanelLockIdx: Int? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            SmartResizeEngine.updateDoorConfig(
                current, doorStyle, leafType, openingSide, panelCount, frameWidthMm, togglePanelLockIdx, shopRules.value
            )
        )
    }

    fun updateTableConfig(
        topShape: TableTopShape? = null,
        cornerRadiusMm: Double? = null,
        legStyle: TableLegStyle? = null,
        legCount: Int? = null,
        legSectionMm: Double? = null,
        drawersCount: Int? = null,
        hasLowerShelf: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            SmartResizeEngine.updateTableConfig(
                current, topShape, cornerRadiusMm, legStyle, legCount, legSectionMm, drawersCount, hasLowerShelf, shopRules.value
            )
        )
    }

    /**
     * Applies plank shape & corner radius to either a parametric [ProductSpec.TableSpec] or
     * any individual plank (e.g. a custom Scratch Studio table top / desk slab / shelf).
     */
    fun applySimpleTopShape(
        shape: TableTopShape,
        cornerRadiusMm: Double,
        targetPartId: String? = null
    ) {
        val current = _state.value.design ?: return
        if (current.spec is ProductSpec.TableSpec) {
            updateTableConfig(topShape = shape, cornerRadiusMm = cornerRadiusMm)
            return
        }
        val resolvedId = targetPartId ?: findPrimaryTopPlankId(current) ?: return
        val maxR = current.parts.firstOrNull { it.id == resolvedId }
            ?.let { (minOf(it.lengthMm, it.widthMm) / 2.0).coerceAtLeast(10.0) }
            ?: 200.0
        val clampedR = if (shape == TableTopShape.RECTANGLE) 0.0 else cornerRadiusMm.coerceIn(0.0, maxR)
        val updatedParts = current.parts.map { p ->
            if (p.id == resolvedId) p.copy(shapeProfile = shape, cornerRadiusMm = clampedR) else p
        }
        val updatedSpec = if (current.spec is ProductSpec.CustomSpec) {
            current.spec.copy(customParts = updatedParts)
        } else {
            current.spec
        }
        applyMutation(current.copy(spec = updatedSpec, parts = updatedParts))
    }

    /** Finds the best candidate "top plank" in any design (TABLE_TOP, COUNTERTOP, or widest high horizontal board). */
    fun findPrimaryTopPlankId(design: DesignModel? = _state.value.design): String? {
        if (design == null || design.parts.isEmpty()) return null
        design.parts.firstOrNull { it.role == PartRole.TABLE_TOP || it.role == PartRole.COUNTERTOP }
            ?.let { return it.id }
        return design.parts
            .filter { it.role == PartRole.TOP || it.role == PartRole.SHELF || it.role == PartRole.CUSTOM || it.role == PartRole.SEAT }
            .maxByOrNull { it.lengthMm * it.widthMm + it.positionMm.y * 50.0 }
            ?.id
            ?: design.parts.maxByOrNull { it.positionMm.y }?.id
    }

    /**
     * Quick client edit for custom Scratch Studio designs: inserts a horizontal shelf plank
     * centered inside the requested bay (or full interior width).
     */
    fun addQuickShelfToCustom(centerXMm: Double = 0.0, bayWidthMm: Double? = null, yMm: Double? = null) {
        val current = _state.value.design ?: return
        val t = current.spec.primaryThicknessMm.coerceIn(12.0, 40.0)
        val w = (bayWidthMm ?: (current.spec.overallWidthMm - 2.0 * t)).coerceAtLeast(180.0)
        val d = (current.spec.overallDepthMm - 24.0).coerceAtLeast(160.0)
        val targetY = yMm ?: (current.spec.overallHeightMm * 0.5)
        val newShelf = WoodPart(
            id = "shelf_${UUID.randomUUID().toString().take(8)}",
            name = "Shelf Board",
            groupId = "quick_shelves",
            role = PartRole.SHELF,
            lengthMm = w,
            widthMm = d,
            thicknessMm = t,
            positionMm = Vector3Mm(centerXMm, targetY, 0.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = current.spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true)
        )
        val updatedParts = current.parts + newShelf
        val updatedSpec = if (current.spec is ProductSpec.CustomSpec) {
            current.spec.copy(customParts = updatedParts)
        } else {
            return
        }
        applyMutation(current.copy(spec = updatedSpec, parts = updatedParts))
    }

    /**
     * Quick client edit for custom Scratch Studio designs: inserts a clean drawer front + box
     * centered inside the requested bay.
     */
    fun addQuickDrawerToCustom(centerXMm: Double = 0.0, bayWidthMm: Double? = null, yMm: Double? = null) {
        val current = _state.value.design ?: return
        if (current.spec !is ProductSpec.CustomSpec) return
        val t = current.spec.primaryThicknessMm.coerceIn(12.0, 25.0)
        val frontW = (bayWidthMm ?: (current.spec.overallWidthMm - 2.0 * t - 6.0)).coerceAtLeast(180.0)
        val drawerH = 180.0
        val depth = (current.spec.overallDepthMm - 50.0).coerceAtLeast(180.0)
        val existingDrawers = current.parts.count { it.role == PartRole.DRAWER_FRONT }
        val targetY = yMm ?: (220.0 + existingDrawers * (drawerH + 16.0)).coerceAtMost(current.spec.overallHeightMm - drawerH)
        val frontZ = current.spec.overallDepthMm * 0.5 - t * 0.5
        val gid = "drawer_${UUID.randomUUID().toString().take(6)}"
        val front = WoodPart(
            id = "${gid}_front",
            name = "Drawer Front ${existingDrawers + 1}",
            groupId = gid,
            role = PartRole.DRAWER_FRONT,
            lengthMm = frontW,
            widthMm = drawerH,
            thicknessMm = t,
            positionMm = Vector3Mm(centerXMm, targetY, frontZ),
            materialId = current.spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true)
        )
        val boxBack = WoodPart(
            id = "${gid}_back",
            name = "Drawer Box",
            groupId = gid,
            role = PartRole.DRAWER_BACK,
            lengthMm = (frontW - 26.0).coerceAtLeast(140.0),
            widthMm = (drawerH - 34.0).coerceAtLeast(100.0),
            thicknessMm = depth,
            positionMm = Vector3Mm(centerXMm, targetY - 6.0, frontZ - depth * 0.5 - t * 0.5),
            materialId = current.spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET
        )
        val updatedParts = current.parts + front + boxBack
        val updatedSpec = current.spec.copy(customParts = updatedParts)
        applyMutation(current.copy(spec = updatedSpec, parts = updatedParts))
    }

    /** Quick client edit for custom Scratch Studio designs: adds a vertical partition divider. */
    fun addQuickDividerToCustom(centerXMm: Double = 0.0) {
        val current = _state.value.design ?: return
        if (current.spec !is ProductSpec.CustomSpec) return
        val t = current.spec.primaryThicknessMm.coerceIn(12.0, 32.0)
        val h = (current.spec.overallHeightMm - 2.0 * t).coerceAtLeast(300.0)
        val d = (current.spec.overallDepthMm - 20.0).coerceAtLeast(160.0)
        val divider = WoodPart(
            id = "div_${UUID.randomUUID().toString().take(8)}",
            name = "Divider",
            groupId = "quick_dividers",
            role = PartRole.PARTITION,
            lengthMm = h,
            widthMm = d,
            thicknessMm = t,
            positionMm = Vector3Mm(centerXMm, current.spec.overallHeightMm * 0.5, 0.0),
            rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
            materialId = current.spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(left = true)
        )
        val updatedParts = current.parts + divider
        applyMutation(current.copy(spec = current.spec.copy(customParts = updatedParts), parts = updatedParts))
    }

    /** Splits a 2D Layout compartment ("khana") into 2 equal parts and updates 3D boards live. */
    fun splitBayNode(leafId: String, axis: BaySplitAxis) {
        val current = _state.value.design ?: return
        val baseTree = current.bayLayoutRoot ?: BayLayoutTree.buildDefaultTreeForDesign(current)
        val nextTree = BayLayoutTree.splitLeaf(baseTree, leafId, axis)
        val nextParts = BayLayoutTree.applyTreeToDesignParts(current, nextTree)
        val nextSpec = if (current.spec is ProductSpec.CustomSpec) {
            current.spec.copy(customParts = nextParts)
        } else {
            current.spec
        }
        applyMutation(current.copy(bayLayoutRoot = nextTree, spec = nextSpec, parts = nextParts))
    }

    /** Deletes a 2D Layout compartment ("khana") by expanding its sibling cleanly and syncs 3D. */
    fun deleteBayNode(leafId: String) {
        val current = _state.value.design ?: return
        val baseTree = current.bayLayoutRoot ?: BayLayoutTree.buildDefaultTreeForDesign(current)
        if (BayLayoutTree.countLeaves(baseTree) <= 1) return
        val nextTree = BayLayoutTree.deleteLeaf(baseTree, leafId)
        val nextParts = BayLayoutTree.applyTreeToDesignParts(current, nextTree)
        val nextSpec = if (current.spec is ProductSpec.CustomSpec) {
            current.spec.copy(customParts = nextParts)
        } else {
            current.spec
        }
        applyMutation(current.copy(bayLayoutRoot = nextTree, spec = nextSpec, parts = nextParts))
    }

    /** Updates a split edge's ratio when dragging an interior edge-center handle and syncs 3D live. */
    fun resizeBaySplitRatio(
        splitNodeId: String,
        newRatio: Double,
        minRatio: Double = 0.12,
        maxRatio: Double = 0.88
    ) {
        val current = _state.value.design ?: return
        val baseTree = current.bayLayoutRoot ?: BayLayoutTree.buildDefaultTreeForDesign(current)
        val nextTree = BayLayoutTree.updateSplitRatio(baseTree, splitNodeId, newRatio, minRatio, maxRatio)
        val nextParts = BayLayoutTree.applyTreeToDesignParts(current, nextTree)
        val nextSpec = if (current.spec is ProductSpec.CustomSpec) {
            current.spec.copy(customParts = nextParts)
        } else {
            current.spec
        }
        applyMutation(current.copy(bayLayoutRoot = nextTree, spec = nextSpec, parts = nextParts))
    }

    /** Slides a vertical divider smoothly in X inside a custom design (pan/drag resize). */
    fun shiftCustomDividerX(partId: String, newCenterXMm: Double) {
        val current = _state.value.design ?: return
        if (current.spec !is ProductSpec.CustomSpec) return
        val minBound = -current.spec.overallWidthMm * 0.5 + 180.0
        val maxBound = current.spec.overallWidthMm * 0.5 - 180.0
        val clampedX = newCenterXMm.coerceIn(minBound, maxBound)
        val updatedParts = current.parts.map { p ->
            if (p.id == partId) p.copy(positionMm = p.positionMm.copy(x = clampedX)) else p
        }
        applyMutation(current.copy(spec = current.spec.copy(customParts = updatedParts), parts = updatedParts))
    }

    // --- Phase 2 Kitchen Cabinet ---

    fun resizeKitchenUnitWidth(unitId: String, newWidthMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.resizeKitchenUnitWidth(current, unitId, newWidthMm, shopRules.value))
    }

    fun nudgeKitchenUnitWidth(unitId: String, deltaMm: Double) {
        val spec = _state.value.design?.spec as? ProductSpec.KitchenCabinetSpec ?: return
        val unit = spec.units.firstOrNull { it.id == unitId } ?: return
        resizeKitchenUnitWidth(unitId, unit.widthMm + deltaMm)
    }

    fun toggleKitchenUnitLock(unitId: String) {
        val current = _state.value.design ?: return
        applyMutation(Phase2ResizeEngine.toggleKitchenUnitLock(current, unitId))
    }

    fun addKitchenUnit(copyId: String? = null) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.addOrCopyKitchenUnit(current, copyId, shopRules.value))
    }

    fun removeKitchenUnit(unitId: String) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.removeKitchenUnit(current, unitId, shopRules.value))
    }

    fun updateKitchenInternals(
        unitId: String,
        shelves: Int? = null,
        drawers: Int? = null,
        hasDoors: Boolean? = null,
        doorCount: Int? = null,
        overhangMm: Double? = null,
        countertopThickMm: Double? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            Phase2ResizeEngine.updateKitchenUnitInternals(
                current, unitId, shelves, drawers, hasDoors, doorCount, overhangMm, countertopThickMm, shopRules.value
            )
        )
    }

    // --- Phase 2 Shelf / Rack ---

    fun resizeRackColumnWidth(colIdx: Int, newWidthMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.resizeRackColumnWidth(current, colIdx, newWidthMm, shopRules.value))
    }

    fun nudgeRackColumnWidth(colIdx: Int, deltaMm: Double) {
        val spec = _state.value.design?.spec as? ProductSpec.ShelfRackSpec ?: return
        val cur = spec.columnWidthsMm.getOrNull(colIdx) ?: return
        resizeRackColumnWidth(colIdx, cur + deltaMm)
    }

    fun resizeRackRowHeight(rowIdx: Int, newHeightMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.resizeRackRowHeight(current, rowIdx, newHeightMm, shopRules.value))
    }

    fun nudgeRackRowHeight(rowIdx: Int, deltaMm: Double) {
        val spec = _state.value.design?.spec as? ProductSpec.ShelfRackSpec ?: return
        val cur = spec.rowHeightsMm.getOrNull(rowIdx) ?: return
        resizeRackRowHeight(rowIdx, cur + deltaMm)
    }

    fun updateRackGrid(
        addCol: Boolean = false,
        removeColIdx: Int? = null,
        addRow: Boolean = false,
        removeRowIdx: Int? = null,
        toggleLockColIdx: Int? = null,
        toggleLockRowIdx: Int? = null,
        hasBackPanel: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            Phase2ResizeEngine.updateRackGrid(
                current, addCol, removeColIdx, addRow, removeRowIdx, toggleLockColIdx, toggleLockRowIdx, hasBackPanel, shopRules.value
            )
        )
    }

    // --- Phase 2 Window Frame ---

    fun resizeWindowPaneWidth(paneIdx: Int, newWidthMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.resizeWindowPaneWidth(current, paneIdx, newWidthMm, shopRules.value))
    }

    fun nudgeWindowPaneWidth(paneIdx: Int, deltaMm: Double) {
        val spec = _state.value.design?.spec as? ProductSpec.WindowFrameSpec ?: return
        val cur = spec.paneWidthsMm.getOrNull(paneIdx) ?: return
        resizeWindowPaneWidth(paneIdx, cur + deltaMm)
    }

    fun updateWindowConfig(
        addPane: Boolean = false,
        removePaneIdx: Int? = null,
        toggleLockPaneIdx: Int? = null,
        hasGlass: Boolean? = null,
        hasJali: Boolean? = null,
        hasGrill: Boolean? = null,
        grillBarsCount: Int? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            Phase2ResizeEngine.updateWindowConfig(
                current, addPane, removePaneIdx, toggleLockPaneIdx, hasGlass, hasJali, hasGrill, grillBarsCount, shopRules.value
            )
        )
    }

    // --- Phase 2 Chair, Stool, Bed ---

    fun updateChairConfig(
        seatHeightMm: Double? = null,
        backStyle: ChairBackStyle? = null,
        slatsCount: Int? = null,
        hasArms: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.updateChairConfig(current, seatHeightMm, backStyle, slatsCount, hasArms, shopRules.value))
    }

    fun updateStoolConfig(
        seatShape: StoolSeatShape? = null,
        legCount: Int? = null,
        hasSupportRails: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.updateStoolConfig(current, seatShape, legCount, hasSupportRails, shopRules.value))
    }

    fun updateBedConfig(
        preset: BedSizePreset? = null,
        headboardStyle: BedBoardStyle? = null,
        footboardStyle: BedBoardStyle? = null,
        slatsCount: Int? = null,
        storageDrawersCount: Int? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(Phase2ResizeEngine.updateBedConfig(current, preset, headboardStyle, footboardStyle, slatsCount, storageDrawersCount, shopRules.value))
    }

    fun updatePartOverride(
        partId: String,
        materialId: String? = null,
        thicknessMm: Double? = null,
        edgeBanding: EdgeBandingSpec? = null,
        grainDirection: GrainDirection? = null,
        jointType: JointType? = null,
        customColorHex: Long? = null,
        clearCustomColor: Boolean = false,
        surfaceFinishId: String? = null,
        clearSurfaceFinish: Boolean = false
    ) {
        val current = _state.value.design ?: return
        val afterOverride = SmartResizeEngine.updatePartOverride(
            design = current,
            partId = partId,
            materialId = materialId,
            thicknessMm = thicknessMm,
            edgeBanding = edgeBanding,
            grainDirection = grainDirection,
            jointType = jointType,
            customColorHex = customColorHex,
            clearCustomColor = clearCustomColor,
            surfaceFinishId = surfaceFinishId,
            clearSurfaceFinish = clearSurfaceFinish,
            rules = shopRules.value
        )
        // For CustomSpec, keep customParts synchronized with material/thickness/edge/grain/color/finish edits
        val synced = if (afterOverride.spec is ProductSpec.CustomSpec) {
            afterOverride.copy(spec = afterOverride.spec.copy(customParts = afterOverride.parts))
        } else {
            afterOverride
        }
        applyMutation(synced)
    }

    fun applyMaterialFinishToSelection(
        finishSpec: MaterialFinishSpec?,
        applyLinkedCostMaterial: Boolean = false
    ) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val updated = SmartResizeEngine.applyFinishOverridesBatch(
            design = current,
            partIds = activeIds,
            finishSpec = finishSpec,
            applyLinkedCostMaterial = applyLinkedCostMaterial
        )
        val synced = if (updated.spec is ProductSpec.CustomSpec) {
            updated.copy(spec = updated.spec.copy(customParts = updated.parts))
        } else {
            updated
        }
        applyMutation(synced)
    }

    fun applyMaterialFinishToAllParts(
        finishSpec: MaterialFinishSpec?,
        applyLinkedCostMaterial: Boolean = false
    ) {
        val current = _state.value.design ?: return
        val woodIds = current.parts
            .filter {
                it.materialCategory != MaterialCategory.GLASS &&
                    it.materialCategory != MaterialCategory.MIRROR &&
                    it.materialCategory != MaterialCategory.HARDWARE
            }
            .map { it.id }
            .toSet()
        if (woodIds.isEmpty()) return
        val updated = SmartResizeEngine.applyFinishOverridesBatch(
            design = current,
            partIds = woodIds,
            finishSpec = finishSpec,
            applyLinkedCostMaterial = applyLinkedCostMaterial
        )
        val synced = if (updated.spec is ProductSpec.CustomSpec) {
            updated.copy(spec = updated.spec.copy(customParts = updated.parts))
        } else {
            updated
        }
        applyMutation(synced)
    }

    fun setSelectionGrainDirection(grainDirection: GrainDirection) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        var working = current
        activeIds.forEach { pid ->
            working = SmartResizeEngine.updatePartOverride(
                design = working,
                partId = pid,
                grainDirection = grainDirection,
                rules = shopRules.value
            )
        }
        val synced = if (working.spec is ProductSpec.CustomSpec) {
            working.copy(spec = working.spec.copy(customParts = working.parts))
        } else {
            working
        }
        applyMutation(synced)
    }

    fun setSelectionJointType(jointType: JointType) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        var working = current
        activeIds.forEach { pid ->
            working = SmartResizeEngine.updatePartOverride(
                design = working,
                partId = pid,
                jointType = jointType,
                rules = shopRules.value
            )
        }
        val synced = if (working.spec is ProductSpec.CustomSpec) {
            working.copy(spec = working.spec.copy(customParts = working.parts))
        } else {
            working
        }
        applyMutation(synced)
    }

    /**
     * Applies AI-recommended wood texture finish and per-part woodworking joint types
     * in a single atomic Undo-friendly mutation.
     */
    fun applyAiSuggestions(
        recommendedFinishId: String?,
        jointSuggestions: Map<String, JointType>
    ): Boolean {
        val current = _state.value.design ?: return false
        var working = current
        var changed = false

        val finishSpec = recommendedFinishId?.let { id ->
            MaterialFinishCatalog.quickWoodFinishes.firstOrNull { it.second.id == id }?.second
        }
        if (finishSpec != null) {
            val woodIds = working.parts
                .filter {
                    it.materialCategory != MaterialCategory.GLASS &&
                        it.materialCategory != MaterialCategory.MIRROR &&
                        it.materialCategory != MaterialCategory.HARDWARE
                }
                .map { it.id }
                .toSet()
            if (woodIds.isNotEmpty()) {
                working = SmartResizeEngine.applyFinishOverridesBatch(
                    design = working,
                    partIds = woodIds,
                    finishSpec = finishSpec,
                    applyLinkedCostMaterial = false
                )
                changed = true
            }
        }

        val validParts = working.parts.associateBy { it.id }
        jointSuggestions.forEach { (partId, joint) ->
            val part = validParts[partId] ?: return@forEach
            if (!joint.isSpecified) return@forEach
            if (part.materialCategory == MaterialCategory.SHEET ||
                part.materialCategory == MaterialCategory.SOLID_WOOD
            ) {
                working = SmartResizeEngine.updatePartOverride(
                    design = working,
                    partId = partId,
                    jointType = joint,
                    rules = shopRules.value
                )
                changed = true
            }
        }

        if (!changed) return false
        val synced = if (working.spec is ProductSpec.CustomSpec) {
            working.copy(spec = working.spec.copy(customParts = working.parts))
        } else {
            working
        }
        applyMutation(synced)
        return true
    }

    fun applyEdgeBandingToSelection(edgeBanding: EdgeBandingSpec, targetPartIds: Set<String>? = null) {
        val current = _state.value.design ?: return
        val activeIds = targetPartIds ?: effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        var working = current
        activeIds.forEach { pid ->
            working = SmartResizeEngine.updatePartOverride(
                design = working,
                partId = pid,
                edgeBanding = edgeBanding,
                rules = shopRules.value
            )
        }
        val synced = if (working.spec is ProductSpec.CustomSpec) {
            working.copy(spec = working.spec.copy(customParts = working.parts))
        } else {
            working
        }
        applyMutation(synced)
    }

    fun attachHardwareToSelection(
        spec: HardwareCatalogSpec,
        requestedEdge: HardwareAttachmentEdge = HardwareAttachmentEdge.AUTO_SMART,
        customQuantity: Int? = null
    ) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return

        val selectedParts = current.parts.filter { it.id in activeIds }
        if (selectedParts.isEmpty()) return

        val updatedList = current.hardwareAttachments.toMutableList()
        selectedParts.forEach { part ->
            val resolvedEdge = HardwareJoineryCatalog.resolveEffectiveEdge(
                part = part,
                requestedEdge = requestedEdge,
                category = spec.category
            )
            val qty = (customQuantity ?: HardwareJoineryCatalog.recommendedQuantity(spec, part)).coerceIn(1, 20)
            val existingIdx = updatedList.indexOfFirst {
                it.partId == part.id && it.catalogItemId == spec.id && it.edge == resolvedEdge
            }
            if (existingIdx >= 0) {
                val existing = updatedList[existingIdx]
                updatedList[existingIdx] = existing.copy(
                    quantity = qty,
                    name = spec.name,
                    linkedRateId = spec.linkedRateId,
                    offsetInsetMm = spec.insetMm
                )
            } else {
                updatedList += PartHardwareAttachment(
                    id = "hwatt_${UUID.randomUUID().toString().take(8)}",
                    partId = part.id,
                    catalogItemId = spec.id,
                    category = spec.category,
                    name = spec.name,
                    edge = resolvedEdge,
                    quantity = qty,
                    linkedRateId = spec.linkedRateId,
                    offsetInsetMm = spec.insetMm
                )
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(hardwareAttachments = updatedList)
        )
        applyMutation(rebuilt)
    }

    fun updateHardwareAttachmentQty(attachmentId: String, newQty: Int) {
        val current = _state.value.design ?: return
        val updatedList = if (newQty <= 0) {
            current.hardwareAttachments.filterNot { it.id == attachmentId }
        } else {
            current.hardwareAttachments.map { att ->
                if (att.id == attachmentId) att.copy(quantity = newQty.coerceIn(1, 20)) else att
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(hardwareAttachments = updatedList)
        )
        applyMutation(rebuilt)
    }

    fun removeHardwareAttachment(attachmentId: String) {
        val current = _state.value.design ?: return
        val updatedList = current.hardwareAttachments.filterNot { it.id == attachmentId }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(hardwareAttachments = updatedList)
        )
        applyMutation(rebuilt)
    }

    fun clearHardwareAttachmentsOnSelection() {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val updatedList = current.hardwareAttachments.filterNot { it.partId in activeIds }
        if (updatedList.size == current.hardwareAttachments.size) return
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(hardwareAttachments = updatedList)
        )
        applyMutation(rebuilt)
    }

    fun updateMaterialDefaultColor(materialId: String, colorHex: Long) {
        val rate = ratesList.value.firstOrNull { it.id == materialId } ?: return
        viewModelScope.launch {
            repository.upsertRate(rate.copy(colorHex = colorHex, isSampleRate = false))
        }
    }

    fun resetMaterialDefaultColor(materialId: String) {
        val rate = ratesList.value.firstOrNull { it.id == materialId } ?: return
        val factoryHex = MaterialColorCatalog.factoryDefaultHex(rate.id, rate.category)
        viewModelScope.launch {
            repository.upsertRate(rate.copy(colorHex = factoryHex))
        }
    }

    fun updateSelectedPartDimensions(
        partId: String,
        lengthMm: Double,
        widthMm: Double,
        thicknessMm: Double,
        quantity: Int? = null
    ) {
        val current = _state.value.design ?: return
        val part = current.parts.firstOrNull { it.id == partId } ?: return
        if (current.spec is ProductSpec.CustomSpec) {
            updateFreePartGeometry(
                partId = partId,
                lengthMm = lengthMm,
                widthMm = widthMm,
                thicknessMm = thicknessMm,
                quantity = quantity
            )
            return
        }
        val sameLWQ = kotlin.math.abs(lengthMm - part.lengthMm) < 0.5 &&
            kotlin.math.abs(widthMm - part.widthMm) < 0.5 &&
            (quantity == null || quantity == part.quantity)
        if (sameLWQ) {
            updatePartOverride(partId = partId, thicknessMm = thicknessMm)
        } else {
            val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
            handleOutcome(
                FreeDesignEngine.updatePartGeometry(
                    design = converted,
                    partId = partId,
                    lengthMm = lengthMm,
                    widthMm = widthMm,
                    thicknessMm = thicknessMm,
                    quantity = quantity,
                    rules = shopRules.value
                )
            )
        }
    }

    fun deleteSelectedPart() {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) {
            current
        } else {
            FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        }
        val outcome = if (activeIds.size > 1) {
            FreeDesignEngine.removePartsGroup(targetDesign, activeIds, shopRules.value)
        } else {
            FreeDesignEngine.removePart(targetDesign, activeIds.first(), shopRules.value)
        }
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success) {
            val remainingIds = outcome.updatedDesign.parts.map { it.id }.toSet()
            val nextId = if (activeIds.size > 1) null else outcome.updatedDesign.parts.firstOrNull()?.id?.takeIf { it in remainingIds }
            _state.update { st ->
                st.copy(
                    selectedPartId = nextId,
                    selectedPartIds = setOfNotNull(nextId),
                    isMovePartMode = if (nextId == null) false else st.isMovePartMode,
                    isRotatePartMode = if (nextId == null) false else st.isRotatePartMode,
                    isScalePartMode = if (nextId == null) false else st.isScalePartMode
                )
            }
        }
    }

    // --- Phase 3 Free Design Tools ---

    fun convertToFreeDesign() {
        val current = _state.value.design ?: return
        if (current.spec is ProductSpec.CustomSpec) return
        val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        applyMutation(converted)
    }

    fun addFreePart(preset: FreePartPreset, autoAdjust: Boolean = true) {
        val current = _state.value.design ?: return
        val (outcome, addedId) = FreeDesignEngine.addPartFromPreset(
            design = current,
            preset = preset,
            rules = shopRules.value,
            autoAdjustToProduct = autoAdjust
        )
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && addedId != null) {
            _state.update {
                it.copy(
                    selectedPartId = addedId,
                    isMovePartMode = if (!autoAdjust) true else it.isMovePartMode,
                    isEdgeEditMode = if (!autoAdjust) false else it.isEdgeEditMode
                )
            }
        }
    }

    fun addFreePrimitive(primitive: FreePrimitiveType, autoAdjust: Boolean = true) {
        val current = _state.value.design ?: return
        val (outcome, addedId) = FreeDesignEngine.addPrimitivePart(
            design = current,
            primitive = primitive,
            rules = shopRules.value,
            autoAdjustToProduct = autoAdjust,
            anchorPartId = _state.value.selectedPartId
        )
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && addedId != null) {
            _state.update {
                it.copy(
                    selectedPartId = addedId,
                    selectedPartIds = setOf(addedId),
                    isMovePartMode = if (!autoAdjust && !it.isRotatePartMode && !it.isScalePartMode) true else it.isMovePartMode,
                    isEdgeEditMode = if (!autoAdjust) false else it.isEdgeEditMode
                )
            }
        }
    }

    private fun ensureCustomDesign(design: DesignModel): DesignModel =
        if (design.spec is ProductSpec.CustomSpec) design
        else FreeDesignEngine.convertToFreeDesign(design, shopRules.value)

    fun autoAdjustFreePart(partId: String) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        handleOutcome(FreeDesignEngine.autoAdjustPartToProduct(targetDesign, partId, shopRules.value))
    }

    fun moveFreePartTo(partId: String, xMm: Double, yMm: Double, zMm: Double) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val outcome = FreeDesignEngine.movePartTo(targetDesign, partId, xMm, yMm, zMm, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success) {
            maybePromptAttachChool(outcome.updatedDesign, partId)
        }
    }

    fun updateFreePartGeometry(
        partId: String,
        name: String? = null,
        lengthMm: Double? = null,
        widthMm: Double? = null,
        thicknessMm: Double? = null,
        quantity: Int? = null,
        xMm: Double? = null,
        yMm: Double? = null,
        zMm: Double? = null,
        orientation: BoardOrientation? = null,
        openHingeLeft: Boolean? = null,
        isSlidingDoor: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        handleOutcome(
            FreeDesignEngine.updatePartGeometry(
                design = targetDesign,
                partId = partId,
                name = name,
                lengthMm = lengthMm,
                widthMm = widthMm,
                thicknessMm = thicknessMm,
                quantity = quantity,
                xMm = xMm,
                yMm = yMm,
                zMm = zMm,
                orientation = orientation,
                openHingeLeft = openHingeLeft,
                isSlidingDoor = isSlidingDoor,
                rules = shopRules.value
            )
        )
    }

    fun nudgeFreePart(partId: String, dxMm: Double = 0.0, dyMm: Double = 0.0, dzMm: Double = 0.0) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        val outcome = FreeDesignEngine.nudgePartPosition(targetDesign, partId, dxMm, dyMm, dzMm, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success) {
            maybePromptAttachChool(outcome.updatedDesign, partId)
        }
    }

    fun snapFreePart(partId: String, target: SnapTarget) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        val outcome = FreeDesignEngine.snapPart(targetDesign, partId, target, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && target != SnapTarget.FLOOR) {
            maybePromptAttachChool(outcome.updatedDesign, partId)
        }
    }

    fun duplicateFreePart(partId: String) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val (outcome, newId) = FreeDesignEngine.duplicatePart(targetDesign, partId, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && newId != null) {
            _state.update { it.copy(selectedPartId = newId, selectedPartIds = setOf(newId)) }
        }
    }

    fun duplicateSelectedPartsGroup() {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        if (activeIds.size == 1) {
            duplicateFreePart(activeIds.first())
            return
        }
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val (outcome, newIds) = FreeDesignEngine.duplicatePartsGroup(targetDesign, activeIds, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && newIds.isNotEmpty()) {
            _state.update {
                it.copy(
                    selectedPartIds = newIds,
                    selectedPartId = newIds.firstOrNull()
                )
            }
        }
    }

    fun moveSelectedPartsGroup(dxMm: Double, dyMm: Double, dzMm: Double) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(FreeDesignEngine.movePartsGroup(targetDesign, activeIds, dxMm, dyMm, dzMm, shopRules.value))
    }

    fun alignSelectedParts(action: PartAlignAction) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.size < 2) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(AlignDistributeEngine.alignParts(targetDesign, activeIds, action, shopRules.value))
    }

    fun distributeSelectedParts(axis: PartDistributeAxis, equalCenters: Boolean = false) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.size < 3) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(
            AlignDistributeEngine.distributeParts(
                design = targetDesign,
                partIds = activeIds,
                axis = axis,
                equalCenters = equalCenters,
                rules = shopRules.value
            )
        )
    }

    fun rotateSelectedPartsGroup(axis: StudioArrayAxis, deltaDeg: Double, pivotMm: Vector3Mm? = null) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(FreeDesignEngine.rotatePartsGroup(targetDesign, activeIds, axis, deltaDeg, pivotMm, shopRules.value))
    }

    fun scaleSelectedPartsGroup(
        oldCenterMm: Vector3Mm,
        oldDimsMm: FreeDesignEngine.BoundingBoxMm,
        newCenterMm: Vector3Mm,
        newDimsMm: FreeDesignEngine.BoundingBoxMm
    ) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.isEmpty()) return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(
            FreeDesignEngine.scalePartsGroup(
                targetDesign, activeIds, oldCenterMm, oldDimsMm, newCenterMm, newDimsMm, shopRules.value
            )
        )
    }

    fun scaleSelectedPartsGroupToDims(
        newWidthXMm: Double,
        newHeightYMm: Double,
        newDepthZMm: Double
    ) {
        val current = _state.value.design ?: return
        val activeIds = effectiveSelectedIds(_state.value)
        if (activeIds.size <= 1) return
        val groupParts = current.parts.filter { it.id in activeIds }
        val (oldCenter, oldDims) = FreeDesignEngine.computeGroupBoundingBoxMm(groupParts) ?: return
        val clampedW = newWidthXMm.coerceAtLeast(20.0)
        val clampedH = newHeightYMm.coerceAtLeast(20.0)
        val clampedD = newDepthZMm.coerceAtLeast(20.0)
        val oldMinY = (oldCenter.y - oldDims.heightY * 0.5).coerceAtLeast(0.0)
        val newCenter = Vector3Mm(
            x = oldCenter.x,
            y = oldMinY + clampedH * 0.5,
            z = oldCenter.z
        )
        scaleSelectedPartsGroup(
            oldCenterMm = oldCenter,
            oldDimsMm = oldDims,
            newCenterMm = newCenter,
            newDimsMm = FreeDesignEngine.BoundingBoxMm(clampedW, clampedH, clampedD)
        )
    }

    fun mirrorFreePartX(partId: String) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        val (outcome, newId) = FreeDesignEngine.mirrorPartX(targetDesign, partId, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && newId != null) {
            _state.update { it.copy(selectedPartId = newId) }
        }
    }

    fun removeFreePart(partId: String) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        val outcome = FreeDesignEngine.removePart(targetDesign, partId, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success) {
            _state.update { st ->
                if (st.selectedPartId == partId) {
                    st.copy(selectedPartId = outcome.updatedDesign.parts.firstOrNull()?.id)
                } else st
            }
        }
    }

    fun toggleFreePartLock(partId: String) {
        val current = _state.value.design ?: return
        val targetDesign = ensureCustomDesign(current)
        applyMutation(FreeDesignEngine.togglePartLock(targetDesign, partId))
    }

    fun updateFreeSnapConfig(snapEnabled: Boolean? = null, snapGridMm: Double? = null) {
        val current = _state.value.design ?: return
        applyMutation(FreeDesignEngine.updateSnapConfig(current, snapEnabled, snapGridMm))
    }

    fun rotateFreePartTilt(
        partId: String,
        rxDeg: Double? = null,
        ryDeg: Double? = null,
        rzDeg: Double? = null
    ) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(FreeDesignEngine.rotatePartTilt(targetDesign, partId, rxDeg, ryDeg, rzDeg, shopRules.value))
    }

    fun stepRotateFreePart(partId: String, axis: StudioArrayAxis, deltaDeg: Double) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(FreeDesignEngine.stepRotatePart(targetDesign, partId, axis, deltaDeg, shopRules.value))
    }

    fun resetFreePartTilt(partId: String) {
        rotateFreePartTilt(partId, 0.0, 0.0, 0.0)
    }

    fun arrayFreePart(partId: String, count: Int, axis: StudioArrayAxis, gapMm: Double) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val (outcome, lastId) = FreeDesignEngine.arrayPart(targetDesign, partId, count, axis, gapMm, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && lastId != null) {
            _state.update { it.copy(selectedPartId = lastId) }
        }
    }

    fun toggleSimpleCarpenterMode() {
        _state.update { it.copy(isSimpleCarpenterMode = !it.isSimpleCarpenterMode) }
    }

    fun setSimpleCarpenterMode(enabled: Boolean) {
        _state.update { it.copy(isSimpleCarpenterMode = enabled) }
    }

    fun setTapeStepMm(stepMm: Double) {
        _state.update { it.copy(tapeStepMm = stepMm.coerceIn(1.0, 304.8)) }
    }

    fun cutAndPlacePrimitive(
        primitive: FreePrimitiveType,
        lengthMm: Double,
        widthMm: Double,
        thicknessMm: Double,
        orientation: BoardOrientation,
        joinSide: CarpenterJoinSide,
        anchorPartId: String? = null,
        materialIdOverride: String? = null,
        nameOverride: String? = null
    ) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val (outcome, addedId) = FreeDesignEngine.addPrimitiveCutAndJoin(
            design = targetDesign,
            primitive = primitive,
            lengthMm = lengthMm,
            widthMm = widthMm,
            thicknessMm = thicknessMm,
            orientation = orientation,
            joinSide = joinSide,
            anchorPartId = anchorPartId ?: _state.value.selectedPartId,
            materialIdOverride = materialIdOverride,
            nameOverride = nameOverride,
            rules = shopRules.value
        )
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && addedId != null) {
            _state.update { it.copy(selectedPartId = addedId, selectedPartIds = setOf(addedId)) }
            if (joinSide != CarpenterJoinSide.ON_FLOOR) {
                maybePromptAttachChool(outcome.updatedDesign, addedId)
            }
        }
    }

    fun joinFreePartToAnchor(
        partId: String,
        anchorPartId: String? = null,
        joinSide: CarpenterJoinSide
    ) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val outcome = FreeDesignEngine.joinPartToAnchor(
            design = targetDesign,
            partId = partId,
            anchorPartId = anchorPartId,
            joinSide = joinSide,
            rules = shopRules.value
        )
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && joinSide != CarpenterJoinSide.ON_FLOOR) {
            maybePromptAttachChool(outcome.updatedDesign, partId)
        }
    }

    fun setJoineryConnectMode(mode: JoineryConnectMode) {
        _state.update {
            it.copy(
                joineryConnectMode = mode,
                pendingChoolAttachPair = if (mode == JoineryConnectMode.AUTO_SMART) null else it.pendingChoolAttachPair
            )
        }
        viewModelScope.launch { repository.setJoineryConnectMode(mode) }
    }

    fun setDefaultJointType(jointType: JointType?) {
        _state.update { it.copy(defaultJointType = jointType) }
        viewModelScope.launch { repository.setDefaultJointType(jointType) }
    }

    fun setJointContactToleranceMm(toleranceMm: Float) {
        val clamped = toleranceMm.coerceIn(0.5f, 15.0f)
        _state.update { it.copy(jointContactToleranceMm = clamped) }
        viewModelScope.launch { repository.setJointContactToleranceMm(clamped) }
        val current = _state.value.design ?: return
        recalculate(current, ratesMap.value, shopRules.value, delta = 0.0)
    }

    fun setShowJointsInViewer(show: Boolean) {
        _state.update { it.copy(showJointsInViewer = show) }
        viewModelScope.launch { repository.setShowJointsInViewer(show) }
    }

    fun setShowAdvancedJoints(show: Boolean) {
        _state.update { it.copy(showAdvancedJoints = show) }
        viewModelScope.launch { repository.setShowAdvancedJoints(show) }
    }

    fun setMyWorkshopTools(tools: Set<com.bilal.woodworks.domain.model.WorkshopTool>) {
        val safe = tools.ifEmpty { setOf(com.bilal.woodworks.domain.model.WorkshopTool.HAND_TOOLS) }
        _state.update { it.copy(myWorkshopTools = safe) }
        viewModelScope.launch { repository.setMyWorkshopTools(safe) }
    }

    fun setPreviewGhostJoint(joint: FrameChoolJoint?) {
        _state.update { it.copy(previewGhostJoint = joint) }
    }

    fun clearPreviewGhostJoint() {
        _state.update { it.copy(previewGhostJoint = null) }
    }

    fun setShowJointListSheet(show: Boolean) {
        _state.update { it.copy(showJointListSheet = show) }
    }

    fun requestFocusJoint(joint: FrameChoolJoint) {
        _state.update {
            it.copy(
                selectedPartId = joint.tenonPartId,
                selectedPartIds = setOf(joint.tenonPartId, joint.mortisePartId),
                showJointsInViewer = true,
                focusJointRequest = joint,
                showJointListSheet = false
            )
        }
    }

    fun consumeFocusJointRequest() {
        _state.update { it.copy(focusJointRequest = null) }
    }

    fun setGlassmorphismEnabled(enabled: Boolean) {
        _state.update { it.copy(glassmorphismEnabled = enabled) }
        viewModelScope.launch { repository.setGlassmorphismEnabled(enabled) }
    }

    fun setGlassOpacity(opacity: Float) {
        _state.update { it.copy(glassOpacity = opacity) }
        viewModelScope.launch { repository.setGlassOpacity(opacity) }
    }

    fun setGlassBlurRadiusDp(radiusDp: Float) {
        _state.update { it.copy(glassBlurRadiusDp = radiusDp) }
        viewModelScope.launch { repository.setGlassBlurRadiusDp(radiusDp) }
    }

    fun setGlassTintPreset(preset: com.bilal.woodworks.ui.theme.GlassTintPreset) {
        _state.update { it.copy(glassTintPreset = preset) }
        viewModelScope.launch { repository.setGlassTintPreset(preset) }
    }

    fun setGlassBorderEnabled(enabled: Boolean) {
        _state.update { it.copy(glassBorderEnabled = enabled) }
        viewModelScope.launch { repository.setGlassBorderEnabled(enabled) }
    }

    fun setGlassShadowEnabled(enabled: Boolean) {
        _state.update { it.copy(glassShadowEnabled = enabled) }
        viewModelScope.launch { repository.setGlassShadowEnabled(enabled) }
    }

    fun toggleChoolPeek() {
        _state.update {
            it.copy(explodedFactor = if (it.explodedFactor < 0.05f) 0.22f else 0f)
        }
    }

    fun assignChoolJoint(
        tenonPartId: String,
        mortisePartId: String,
        mode: ChoolJointOverrideMode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
        jointType: JointType? = _state.value.defaultJointType,
        customTenonDepthMm: Double? = null,
        customTenonWidthMm: Double? = null,
        customTenonThicknessMm: Double? = null,
        selectionReason: String? = null
    ) {
        val current = _state.value.design ?: return
        if (tenonPartId == mortisePartId) return
        val canonKey = FrameJoineryEngine.canonicalPairKey(tenonPartId, mortisePartId)
        val filtered = current.choolJointAssignments.filterNot {
            FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId) == canonKey
        }
        val partA = current.parts.firstOrNull { it.id == tenonPartId }
        val partB = current.parts.firstOrNull { it.id == mortisePartId }
        val involvesSheet = partA?.materialCategory == MaterialCategory.SHEET ||
            partB?.materialCategory == MaterialCategory.SHEET
        val effectiveType = when {
            mode == ChoolJointOverrideMode.PLAIN_BUTT -> JointType.BUTT
            involvesSheet && jointType != null && jointType.spec.requiresSolidWood &&
                partA != null && partB != null ->
                JointCatalog.defaultSheetFastener(partA, partB)
            else -> jointType
        }
        val entry = ChoolJointAssignment(
            id = "assign_$canonKey",
            tenonPartId = tenonPartId,
            mortisePartId = mortisePartId,
            mode = mode,
            jointType = effectiveType,
            template = null,
            customTenonDepthMm = if (mode == ChoolJointOverrideMode.CHOOL_AND_HOLE) customTenonDepthMm else null,
            customTenonWidthMm = if (mode == ChoolJointOverrideMode.CHOOL_AND_HOLE) customTenonWidthMm else null,
            customTenonThicknessMm = if (mode == ChoolJointOverrideMode.CHOOL_AND_HOLE) customTenonThicknessMm else null,
            selectionReason = selectionReason
        )
        // Keep WoodPart.jointType synced as single source of truth when a specific type is chosen
        val syncedParts = if (effectiveType != null && effectiveType.isSpecified) {
            current.parts.map { p -> if (p.id == tenonPartId) p.copy(jointType = effectiveType) else p }
        } else {
            current.parts
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(
                parts = syncedParts,
                choolJointAssignments = filtered + entry
            )
        )
        applyMutation(rebuilt)
        _state.update { it.copy(pendingChoolAttachPair = null, previewGhostJoint = null) }
    }

    fun swapChoolJoint(tenonPartId: String, mortisePartId: String) {
        val current = _state.value.design
        val canonKey = FrameJoineryEngine.canonicalPairKey(tenonPartId, mortisePartId)
        val existing = current?.choolJointAssignments?.firstOrNull {
            FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId) == canonKey
        }
        assignChoolJoint(
            tenonPartId = mortisePartId,
            mortisePartId = tenonPartId,
            mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
            jointType = existing?.resolvedJointType ?: _state.value.defaultJointType,
            customTenonDepthMm = existing?.customTenonDepthMm,
            customTenonWidthMm = existing?.customTenonWidthMm,
            customTenonThicknessMm = existing?.customTenonThicknessMm,
            selectionReason = "Swapped Chool/Saal manually"
        )
    }

    fun autoConnectAllTouchingChools() {
        val current = _state.value.design ?: return
        val activeType = _state.value.defaultJointType
        val tol = _state.value.jointContactToleranceMm.toDouble()
        val existingByPair = current.choolJointAssignments.associateBy {
            FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId)
        }.toMutableMap()
        val candidates = FrameJoineryEngine.findAttachedJoinCandidates(
            design = current,
            contactToleranceMm = tol
        )
        candidates.forEach { c ->
            val key = FrameJoineryEngine.canonicalPairKey(c.partA.id, c.partB.id)
            val prev = existingByPair[key]
            if (prev == null) {
                existingByPair[key] = ChoolJointAssignment(
                    id = "assign_$key",
                    tenonPartId = c.suggestedTenonPartId,
                    mortisePartId = c.suggestedMortisePartId,
                    mode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
                    jointType = activeType ?: c.suggestedJointType,
                    selectionReason = c.selectionReason
                )
            } else if (prev.mode != ChoolJointOverrideMode.PLAIN_BUTT && activeType != null) {
                existingByPair[key] = prev.copy(jointType = activeType, template = null)
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            current.copy(choolJointAssignments = existingByPair.values.toList())
        )
        applyMutation(rebuilt)
        _state.update { it.copy(pendingChoolAttachPair = null, previewGhostJoint = null) }
    }

    fun dismissPendingChoolAttach() {
        _state.update { it.copy(pendingChoolAttachPair = null, previewGhostJoint = null) }
    }

    fun openChoolAttachPromptForCandidate(candidate: TouchJoinCandidate) {
        _state.update { it.copy(pendingChoolAttachPair = candidate) }
    }

    fun openChoolSetupForJoint(joint: FrameChoolJoint) {
        val current = _state.value.design ?: return
        val partA = current.parts.firstOrNull { it.id == joint.tenonPartId } ?: return
        val partB = current.parts.firstOrNull { it.id == joint.mortisePartId } ?: return
        val canonKey = FrameJoineryEngine.canonicalPairKey(partA.id, partB.id)
        val existing = current.choolJointAssignments.firstOrNull {
            FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId) == canonKey
        }
        val involvesSolidWood = partA.materialCategory == MaterialCategory.SOLID_WOOD ||
            partB.materialCategory == MaterialCategory.SOLID_WOOD
        val candidate = TouchJoinCandidate(
            partA = partA,
            partB = partB,
            suggestedTenonPartId = joint.tenonPartId,
            suggestedMortisePartId = joint.mortisePartId,
            existingAssignment = existing,
            contactAxis = joint.cutAxis,
            involvesSolidWood = involvesSolidWood,
            selectionReason = joint.selectionReason,
            suggestedJointType = joint.jointType
        )
        _state.update {
            it.copy(
                selectedPartId = joint.tenonPartId,
                selectedPartIds = setOf(joint.tenonPartId, joint.mortisePartId),
                pendingChoolAttachPair = candidate
            )
        }
    }

    private fun maybePromptAttachChool(updatedDesign: DesignModel, focusPartId: String) {
        if (_state.value.joineryConnectMode != JoineryConnectMode.MANUAL) return
        val unassigned = FrameJoineryEngine.findAttachedJoinCandidates(
            design = updatedDesign,
            focusPartId = focusPartId,
            contactToleranceMm = _state.value.jointContactToleranceMm.toDouble()
        ).filter { it.existingAssignment == null }
        val next = unassigned.firstOrNull { it.involvesSolidWood } ?: unassigned.firstOrNull()
        if (next != null) {
            _state.update { it.copy(pendingChoolAttachPair = next) }
        }
    }

    fun addEvenShelvesInside(count: Int) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        val (outcome, lastId) = FreeDesignEngine.addEvenShelvesInside(
            design = targetDesign,
            count = count,
            rules = shopRules.value
        )
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && lastId != null) {
            _state.update { it.copy(selectedPartId = lastId) }
        }
    }

    fun updateCostSettings(newSettings: CostSettings) {
        val current = _state.value.design ?: return
        applyMutation(current.copy(costSettings = newSettings))
    }

    fun updateFinishingSpec(spec: FinishingSpec) {
        val current = _state.value.design ?: return
        applyMutation(current.copy(finishingSpec = spec))
    }

    fun overrideHardwareQty(itemId: String, newQty: Int) {
        val current = _state.value.design ?: return
        val updatedItems = current.hardwareItems.map {
            if (it.id == itemId) it.copy(quantity = newQty.coerceAtLeast(0), isOverridden = true) else it
        }
        applyMutation(current.copy(hardwareItems = updatedItems))
    }

    fun undo() {
        val mgr = history ?: return
        val prevRaw = mgr.undo() ?: return
        val currentId = _state.value.designEntity?.id ?: prevRaw.id
        val prev = if (prevRaw.id != currentId) prevRaw.copy(id = currentId) else prevRaw
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        _state.update {
            it.copy(
                design = prev,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                blockedReason = null
            )
        }
        val ratesSnapshot = ratesMap.value
        val rulesSnapshot = shopRules.value
        val stockLenFt = _state.value.solidWoodStockLengthFt
        val gen = ++computeGeneration
        computeJob?.cancel()
        computeJob = viewModelScope.launch {
            val (cutting, breakdown, sug) = withContext(Dispatchers.Default) {
                val (c, b) = computeAll(prev, ratesSnapshot, rulesSnapshot, stockLenFt)
                Triple(c, b, RuleValidator.validateDesign(prev, rulesSnapshot))
            }
            if (gen == computeGeneration) {
                _state.update {
                    it.copy(
                        cuttingResult = cutting,
                        costBreakdown = breakdown,
                        costDelta = breakdown.finalTotal - prevCost,
                        suggestions = sug
                    )
                }
            }
        }
        scheduleSave(prev)
    }

    fun redo() {
        val mgr = history ?: return
        val nextRaw = mgr.redo() ?: return
        val currentId = _state.value.designEntity?.id ?: nextRaw.id
        val next = if (nextRaw.id != currentId) nextRaw.copy(id = currentId) else nextRaw
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        _state.update {
            it.copy(
                design = next,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                blockedReason = null
            )
        }
        val ratesSnapshot = ratesMap.value
        val rulesSnapshot = shopRules.value
        val stockLenFt = _state.value.solidWoodStockLengthFt
        val gen = ++computeGeneration
        computeJob?.cancel()
        computeJob = viewModelScope.launch {
            val (cutting, breakdown, sug) = withContext(Dispatchers.Default) {
                val (c, b) = computeAll(next, ratesSnapshot, rulesSnapshot, stockLenFt)
                Triple(c, b, RuleValidator.validateDesign(next, rulesSnapshot))
            }
            if (gen == computeGeneration) {
                _state.update {
                    it.copy(
                        cuttingResult = cutting,
                        costBreakdown = breakdown,
                        costDelta = breakdown.finalTotal - prevCost,
                        suggestions = sug
                    )
                }
            }
        }
        scheduleSave(next)
    }

    private fun effectiveSelectedIds(st: EditorUiState): Set<String> =
        if (st.selectedPartIds.isNotEmpty()) st.selectedPartIds else setOfNotNull(st.selectedPartId)

    fun selectPart(partId: String?) {
        val st = _state.value
        if (st.isMultiSelectMode) {
            if (partId != null) {
                togglePartInSelection(partId)
            }
            return
        }
        val part = st.design?.parts?.firstOrNull { it.id == partId }
        val compId = if (part != null && (part.groupId.startsWith("comp_") || part.groupId.startsWith("ku_"))) {
            part.groupId
        } else {
            st.selectedCompartmentId
        }
        _state.update { cur ->
            cur.copy(
                selectedPartId = partId,
                selectedPartIds = setOfNotNull(partId),
                selectedCompartmentId = compId,
                isMovePartMode = if (partId == null) false else cur.isMovePartMode,
                isRotatePartMode = if (partId == null) false else cur.isRotatePartMode,
                isScalePartMode = if (partId == null) false else cur.isScalePartMode
            )
        }
    }

    fun togglePartInSelection(partId: String) {
        _state.update { st ->
            val currentIds = effectiveSelectedIds(st)
            val nextIds = if (partId in currentIds) currentIds - partId else currentIds + partId
            val nextPrimary = if (partId in nextIds) partId else nextIds.lastOrNull()
            st.copy(
                selectedPartIds = nextIds,
                selectedPartId = nextPrimary,
                isMovePartMode = if (nextIds.isEmpty()) false else st.isMovePartMode,
                isRotatePartMode = if (nextIds.isEmpty()) false else st.isRotatePartMode,
                isScalePartMode = if (nextIds.isEmpty()) false else st.isScalePartMode
            )
        }
    }

    fun longPressSelectPart(partId: String) {
        _state.update { st ->
            val validIds = st.design?.parts?.mapTo(HashSet()) { it.id } ?: emptySet()
            if (partId !in validIds) return@update st
            val currentIds = effectiveSelectedIds(st).intersect(validIds)
            val nextIds = when {
                currentIds.isEmpty() -> setOf(partId)
                partId !in currentIds -> currentIds + partId
                currentIds.size > 1 -> currentIds - partId
                else -> currentIds
            }
            val nextPrimary = if (partId in nextIds) partId else nextIds.lastOrNull()
            st.copy(
                selectedPartIds = nextIds,
                selectedPartId = nextPrimary,
                isMovePartMode = if (nextIds.isEmpty()) false else st.isMovePartMode,
                isRotatePartMode = if (nextIds.isEmpty()) false else st.isRotatePartMode,
                isScalePartMode = if (nextIds.isEmpty()) false else st.isScalePartMode
            )
        }
    }

    fun selectPartsMarquee(partIds: Set<String>, additive: Boolean = false) {
        _state.update { st ->
            val validIds = st.design?.parts?.map { it.id }?.toSet() ?: emptySet()
            val filtered = partIds.intersect(validIds)
            val nextIds = if (additive) effectiveSelectedIds(st).intersect(validIds) + filtered else filtered
            st.copy(
                selectedPartIds = nextIds,
                selectedPartId = nextIds.firstOrNull(),
                isMovePartMode = if (nextIds.isEmpty()) false else st.isMovePartMode,
                isRotatePartMode = if (nextIds.isEmpty()) false else st.isRotatePartMode,
                isScalePartMode = if (nextIds.isEmpty()) false else st.isScalePartMode
            )
        }
    }

    fun selectAllParts() {
        val allIds = _state.value.design?.parts?.map { it.id }?.toSet() ?: emptySet()
        _state.update { st ->
            st.copy(
                selectedPartIds = allIds,
                selectedPartId = allIds.firstOrNull()
            )
        }
    }

    fun clearSelection() {
        _state.update { st ->
            st.copy(
                selectedPartIds = emptySet(),
                selectedPartId = null,
                isMovePartMode = false,
                isRotatePartMode = false,
                isScalePartMode = false
            )
        }
    }

    fun clearSelectionKeepTool() {
        _state.update { st ->
            st.copy(
                selectedPartId = null,
                selectedPartIds = emptySet()
            )
        }
    }

    fun deactivateToCleanView() {
        toolBeforeMultiSelect = null
        _state.update { st ->
            st.copy(
                selectedPartId = null,
                selectedPartIds = emptySet(),
                isTransformGizmoMode = false,
                isEdgeEditMode = false,
                isMovePartMode = false,
                isRotatePartMode = false,
                isScalePartMode = false,
                isPanMode = false,
                isMultiSelectMode = false
            )
        }
    }

    fun activateMultiSelectFromEmptyLongPress() {
        _state.update { st ->
            if (st.isMultiSelectMode) return@update st
            toolBeforeMultiSelect = captureToolSnapshot(st)
            st.copy(
                isMultiSelectMode = true,
                isTapeMeasureMode = false,
                isTransformGizmoMode = false,
                isPanMode = false,
                isEdgeEditMode = false,
                isMovePartMode = false,
                isRotatePartMode = false,
                isScalePartMode = false
            )
        }
    }

    fun deactivateMultiSelectAndRestoreTool() {
        val saved = toolBeforeMultiSelect
        toolBeforeMultiSelect = null
        _state.update { st ->
            if (!st.isMultiSelectMode) return@update st
            if (saved != null) {
                st.copy(
                    isMultiSelectMode = false,
                    isTransformGizmoMode = saved.isTransformGizmoMode,
                    isEdgeEditMode = saved.isEdgeEditMode,
                    isMovePartMode = saved.isMovePartMode,
                    isRotatePartMode = saved.isRotatePartMode,
                    isScalePartMode = saved.isScalePartMode,
                    isPanMode = saved.isPanMode,
                    isTapeMeasureMode = saved.isTapeMeasureMode
                )
            } else {
                st.copy(isMultiSelectMode = false)
            }
        }
    }

    fun toggleMultiSelectMode() {
        _state.update { st ->
            val next = !st.isMultiSelectMode
            if (next) {
                toolBeforeMultiSelect = captureToolSnapshot(st)
                st.copy(
                    isMultiSelectMode = true,
                    isTapeMeasureMode = false,
                    isTransformGizmoMode = false,
                    isPanMode = false,
                    isEdgeEditMode = false,
                    isMovePartMode = false,
                    isRotatePartMode = false,
                    isScalePartMode = false
                )
            } else {
                val saved = toolBeforeMultiSelect
                toolBeforeMultiSelect = null
                if (saved != null) {
                    st.copy(
                        isMultiSelectMode = false,
                        isTransformGizmoMode = saved.isTransformGizmoMode,
                        isEdgeEditMode = saved.isEdgeEditMode,
                        isMovePartMode = saved.isMovePartMode,
                        isRotatePartMode = saved.isRotatePartMode,
                        isScalePartMode = saved.isScalePartMode,
                        isPanMode = saved.isPanMode,
                        isTapeMeasureMode = saved.isTapeMeasureMode
                    )
                } else {
                    st.copy(isMultiSelectMode = false)
                }
            }
        }
    }

    fun toggleDoorsOpen() {
        _state.update { it.copy(doorsOpen = !it.doorsOpen) }
    }

    fun setExplodedFactor(factor: Float) {
        _state.update { it.copy(explodedFactor = factor.coerceIn(0f, 1f)) }
    }

    fun toggleDimensions() {
        val next = !_state.value.showDimensions
        _state.update { it.copy(showDimensions = next) }
        viewModelScope.launch { repository.updateViewerSettings(showDimensions = next) }
    }

    fun setShowAllPartsDimensions(showAll: Boolean) {
        _state.update { it.copy(showAllPartsDimensions = showAll) }
        viewModelScope.launch { repository.updateViewerSettings(showAllDimensions = showAll) }
    }

    fun setViewerShowGrid(show: Boolean) {
        _state.update { it.copy(viewerShowGrid = show) }
        viewModelScope.launch { repository.updateViewerSettings(showGrid = show) }
    }

    fun setViewerGridSpacingMm(spacingMm: Int) {
        val clamped = spacingMm.coerceIn(25, 600)
        _state.update { it.copy(viewerGridSpacingMm = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(gridSpacingMm = clamped) }
    }

    fun setViewerShowAxes(show: Boolean) {
        _state.update { it.copy(viewerShowAxes = show) }
        viewModelScope.launch { repository.updateViewerSettings(showAxes = show) }
    }

    fun setViewerTheme(theme: ViewportTheme) {
        _state.update { it.copy(viewerTheme = theme) }
        viewModelScope.launch { repository.updateViewerSettings(viewportTheme = theme) }
    }

    fun setViewerLightingBrightness(brightness: Float) {
        val clamped = brightness.coerceIn(0.6f, 1.5f)
        _state.update { it.copy(viewerLightingBrightness = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(lightingBrightness = clamped) }
    }

    fun setViewerLightingPreset(preset: com.bilal.woodworks.data.local.prefs.LightingPreset) {
        val (az, el, shadowInt, brightness) = when (preset) {
            com.bilal.woodworks.data.local.prefs.LightingPreset.STUDIO -> listOf(38f, 52f, 0.65f, 1.0f)
            com.bilal.woodworks.data.local.prefs.LightingPreset.DAYLIGHT -> listOf(55f, 68f, 0.78f, 1.18f)
            com.bilal.woodworks.data.local.prefs.LightingPreset.WORKSHOP -> listOf(24f, 44f, 0.68f, 1.02f)
            com.bilal.woodworks.data.local.prefs.LightingPreset.SOFT -> listOf(12f, 62f, 0.34f, 1.06f)
            com.bilal.woodworks.data.local.prefs.LightingPreset.DRAMATIC -> listOf(128f, 28f, 0.90f, 0.92f)
        }
        _state.update {
            it.copy(
                viewerLightingPreset = preset,
                viewerLightAzimuthDeg = az,
                viewerLightElevationDeg = el,
                viewerShadowIntensity = shadowInt,
                viewerLightingBrightness = brightness
            )
        }
        viewModelScope.launch {
            repository.updateViewerSettings(
                lightingPreset = preset,
                lightAzimuthDeg = az,
                lightElevationDeg = el,
                shadowIntensity = shadowInt,
                lightingBrightness = brightness
            )
        }
    }

    fun setViewerShadowsEnabled(enabled: Boolean) {
        _state.update { it.copy(viewerShadowsEnabled = enabled) }
        viewModelScope.launch { repository.updateViewerSettings(shadowsEnabled = enabled) }
    }

    fun setViewerLightAzimuthDeg(deg: Float) {
        val wrapped = ((deg % 360f) + 360f) % 360f
        _state.update { it.copy(viewerLightAzimuthDeg = wrapped) }
        viewModelScope.launch { repository.updateViewerSettings(lightAzimuthDeg = wrapped) }
    }

    fun setViewerLightElevationDeg(deg: Float) {
        val clamped = deg.coerceIn(15f, 85f)
        _state.update { it.copy(viewerLightElevationDeg = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(lightElevationDeg = clamped) }
    }

    fun setViewerShadowIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.15f, 1.0f)
        _state.update { it.copy(viewerShadowIntensity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(shadowIntensity = clamped) }
    }

    fun setViewerCameraSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.5f, 1.8f)
        _state.update { it.copy(viewerCameraSensitivity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(cameraSensitivity = clamped) }
    }

    fun setViewerSmartGuidesEnabled(enabled: Boolean) {
        _state.update { it.copy(viewerSmartGuidesEnabled = enabled) }
        viewModelScope.launch { repository.updateViewerSettings(smartGuidesEnabled = enabled) }
    }

    fun setViewerGizmoSize(size: GizmoSize) {
        _state.update { it.copy(viewerGizmoSize = size) }
        viewModelScope.launch { repository.updateViewerSettings(gizmoSize = size) }
    }

    fun setViewerGizmoFlipSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.2f, 2.0f)
        _state.update { it.copy(viewerGizmoFlipSensitivity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(gizmoFlipSensitivity = clamped) }
    }

    fun setViewerGizmoRotationSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.3f, 2.5f)
        _state.update { it.copy(viewerGizmoRotationSensitivity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(gizmoRotationSensitivity = clamped) }
    }

    fun setViewerGizmoScalingSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.3f, 2.5f)
        _state.update { it.copy(viewerGizmoScalingSensitivity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(gizmoScalingSensitivity = clamped) }
    }

    fun selectGizmoToolMode(mode: GizmoToolMode, activateNow: Boolean = true) {
        val current = _state.value.design
        if (activateNow && mode != GizmoToolMode.ALL_IN_ONE && current != null && current.spec !is ProductSpec.CustomSpec) {
            val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
            applyMutation(converted)
        }
        _state.update { st ->
            if (!activateNow) {
                st.copy(viewerGizmoToolMode = mode)
            } else {
                val currentIds = effectiveSelectedIds(st)
                val fallbackId = st.design?.parts?.firstOrNull()?.id
                val nextIds = if (currentIds.isEmpty()) setOfNotNull(fallbackId) else currentIds
                val nextSelected = st.selectedPartId ?: nextIds.firstOrNull()
                st.copy(
                    viewerGizmoToolMode = mode,
                    selectedPartId = nextSelected,
                    selectedPartIds = nextIds,
                    isTransformGizmoMode = mode == GizmoToolMode.ALL_IN_ONE,
                    isMovePartMode = mode == GizmoToolMode.MOVE_ONLY,
                    isRotatePartMode = mode == GizmoToolMode.ROTATE_ONLY,
                    isScalePartMode = mode == GizmoToolMode.SCALE_ONLY,
                    isEdgeEditMode = false,
                    isPanMode = false,
                    isMultiSelectMode = false,
                    isTapeMeasureMode = false
                )
            }
        }
        viewModelScope.launch { repository.updateViewerSettings(gizmoToolMode = mode) }
    }

    fun setCameraPreset(preset: CameraPreset) {
        _state.update { it.copy(cameraPreset = preset, cameraPresetTrigger = it.cameraPresetTrigger + 1) }
    }

    fun selectOrbitTool() {
        _state.update {
            it.copy(
                isTransformGizmoMode = false,
                isEdgeEditMode = false,
                isMovePartMode = false,
                isRotatePartMode = false,
                isScalePartMode = false,
                isPanMode = false,
                isMultiSelectMode = false,
                isTapeMeasureMode = false
            )
        }
    }

    fun toggleTapeMeasureMode() {
        _state.update { st ->
            val enabling = !st.isTapeMeasureMode
            if (!enabling) {
                return@update st.copy(isTapeMeasureMode = false)
            }
            // If user already had 2+ parts selected, auto-measure between the first two immediately!
            val currentIds = effectiveSelectedIds(st).toList()
            val design = st.design
            var autoAnchorA = st.tapeMeasureAnchorA
            var autoActive = st.tapeMeasureActive
            if (autoActive == null && autoAnchorA == null && design != null && currentIds.size >= 2) {
                val pA = design.parts.firstOrNull { it.id == currentIds[0] }
                val pB = design.parts.firstOrNull { it.id == currentIds[1] }
                if (pA != null && pB != null) {
                    val bA = partToApproxBoundsMm(pA)
                    val bB = partToApproxBoundsMm(pB)
                    val a = TapeAnchor(pA.id, pA.name, Vec3Mm(0.0, 0.0, 0.0), bA)
                    val b = TapeAnchor(pB.id, pB.name, Vec3Mm(0.0, 0.0, 0.0), bB)
                    autoAnchorA = a
                    autoActive = TapeMeasureEngine.measure(a, b, mode = st.tapeMeasurePointMode)
                }
            }
            st.copy(
                isTapeMeasureMode = true,
                tapeMeasureAnchorA = autoAnchorA,
                tapeMeasureActive = autoActive,
                isTransformGizmoMode = false,
                isEdgeEditMode = false,
                isMovePartMode = false,
                isRotatePartMode = false,
                isScalePartMode = false,
                isPanMode = false,
                isMultiSelectMode = false
            )
        }
    }

    private fun partToApproxBoundsMm(part: WoodPart): PartBoundsMm {
        val dims = FreeDesignEngine.resolveBoundingDimsMm(part)
        val hx = dims.widthX * 0.5
        val hy = dims.heightY * 0.5
        val hz = dims.depthZ * 0.5
        return PartBoundsMm(
            id = part.id,
            name = part.name,
            minX = part.positionMm.x - hx,
            maxX = part.positionMm.x + hx,
            minY = part.positionMm.y - hy,
            maxY = part.positionMm.y + hy,
            minZ = part.positionMm.z - hz,
            maxZ = part.positionMm.z + hz
        )
    }

    fun setTapeMeasurePointMode(mode: TapePointMode) {
        _state.update { st ->
            val updatedActive = st.tapeMeasureActive?.copy(activeMode = mode)
            st.copy(tapeMeasurePointMode = mode, tapeMeasureActive = updatedActive)
        }
    }

    fun recordTapeMeasureTap(partId: String, partName: String, boundsMm: PartBoundsMm, hitWorldMm: Vec3Mm) {
        val anchor = TapeAnchor.fromWorldHit(partId, partName, boundsMm, hitWorldMm)
        _state.update { st ->
            val existingA = st.tapeMeasureAnchorA
            val existingActive = st.tapeMeasureActive
            when {
                existingA == null || existingActive != null -> {
                    // Start a fresh measurement from Point A
                    st.copy(
                        tapeMeasureAnchorA = anchor,
                        tapeMeasureActive = null
                    )
                }
                existingA.partId == anchor.partId -> {
                    // Tapped same part again -> update Point A's exact surface hit spot
                    st.copy(tapeMeasureAnchorA = anchor)
                }
                else -> {
                    val m = TapeMeasureEngine.measure(
                        anchorA = existingA,
                        anchorB = anchor,
                        mode = st.tapeMeasurePointMode,
                        id = "active"
                    )
                    st.copy(tapeMeasureActive = m)
                }
            }
        }
    }

    fun pinActiveTapeMeasurement() {
        _state.update { st ->
            val active = st.tapeMeasureActive ?: return@update st
            val pinned = active.copy(id = "pin_${UUID.randomUUID().toString().take(8)}")
            val nextPins = (st.pinnedTapeMeasurements + pinned).takeLast(8)
            st.copy(
                pinnedTapeMeasurements = nextPins,
                tapeMeasureAnchorA = null,
                tapeMeasureActive = null
            )
        }
    }

    fun clearActiveTapeMeasurement() {
        _state.update { it.copy(tapeMeasureAnchorA = null, tapeMeasureActive = null) }
    }

    fun clearPinnedTapeMeasurements() {
        _state.update { it.copy(pinnedTapeMeasurements = emptyList()) }
    }

    fun toggleTransformGizmoMode() {
        _state.update { st ->
            val enabling = !st.isTransformGizmoMode
            val currentIds = effectiveSelectedIds(st)
            val fallbackId = st.design?.parts?.firstOrNull()?.id
            val nextIds = if (enabling && currentIds.isEmpty()) setOfNotNull(fallbackId) else currentIds
            val nextSelected = st.selectedPartId ?: nextIds.firstOrNull()
            st.copy(
                selectedPartId = nextSelected,
                selectedPartIds = nextIds,
                isTransformGizmoMode = enabling,
                isEdgeEditMode = if (enabling) false else st.isEdgeEditMode,
                isMovePartMode = if (enabling) false else st.isMovePartMode,
                isRotatePartMode = if (enabling) false else st.isRotatePartMode,
                isScalePartMode = if (enabling) false else st.isScalePartMode,
                isPanMode = if (enabling) false else st.isPanMode,
                isMultiSelectMode = if (enabling) false else st.isMultiSelectMode,
                isTapeMeasureMode = if (enabling) false else st.isTapeMeasureMode
            )
        }
    }

    fun togglePanMode() {
        _state.update {
            val next = !it.isPanMode
            it.copy(
                isPanMode = next,
                isTransformGizmoMode = if (next) false else it.isTransformGizmoMode,
                isEdgeEditMode = if (next) false else it.isEdgeEditMode,
                isMovePartMode = if (next) false else it.isMovePartMode,
                isRotatePartMode = if (next) false else it.isRotatePartMode,
                isScalePartMode = if (next) false else it.isScalePartMode,
                isMultiSelectMode = if (next) false else it.isMultiSelectMode,
                isTapeMeasureMode = if (next) false else it.isTapeMeasureMode
            )
        }
    }

    fun toggleWireframeMode() {
        _state.update { it.copy(isWireframeMode = !it.isWireframeMode) }
    }

    fun toggleEdgeEditMode() {
        val enabling = !_state.value.isEdgeEditMode
        val current = _state.value.design
        val willHaveSelection = effectiveSelectedIds(_state.value).isNotEmpty() || current?.parts?.isNotEmpty() == true
        if (enabling && current != null && current.spec !is ProductSpec.CustomSpec && willHaveSelection) {
            val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
            applyMutation(converted)
        }
        _state.update { st ->
            val currentIds = effectiveSelectedIds(st)
            val fallbackId = st.design?.parts?.firstOrNull()?.id
            val nextIds = if (enabling && currentIds.isEmpty()) setOfNotNull(fallbackId) else currentIds
            val nextSelected = st.selectedPartId ?: nextIds.firstOrNull()
            st.copy(
                selectedPartId = nextSelected,
                selectedPartIds = nextIds,
                isEdgeEditMode = enabling,
                isTransformGizmoMode = if (enabling) false else st.isTransformGizmoMode,
                isMovePartMode = if (enabling) false else st.isMovePartMode,
                isRotatePartMode = if (enabling) false else st.isRotatePartMode,
                isScalePartMode = if (enabling) false else st.isScalePartMode,
                isPanMode = if (enabling) false else st.isPanMode,
                isMultiSelectMode = if (enabling) false else st.isMultiSelectMode,
                isTapeMeasureMode = if (enabling) false else st.isTapeMeasureMode
            )
        }
    }

    fun toggleMovePartMode() {
        val enabling = !_state.value.isMovePartMode
        val current = _state.value.design
        if (enabling && current != null && current.spec !is ProductSpec.CustomSpec) {
            val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
            applyMutation(converted)
        }
        _state.update { st ->
            val currentIds = effectiveSelectedIds(st)
            val fallbackId = st.design?.parts?.firstOrNull()?.id
            val nextIds = if (enabling && currentIds.isEmpty()) setOfNotNull(fallbackId) else currentIds
            val nextSelected = st.selectedPartId ?: nextIds.firstOrNull()
            st.copy(
                selectedPartId = nextSelected,
                selectedPartIds = nextIds,
                isMovePartMode = enabling,
                isTransformGizmoMode = if (enabling) false else st.isTransformGizmoMode,
                isEdgeEditMode = if (enabling) false else st.isEdgeEditMode,
                isRotatePartMode = if (enabling) false else st.isRotatePartMode,
                isScalePartMode = if (enabling) false else st.isScalePartMode,
                isPanMode = if (enabling) false else st.isPanMode,
                isMultiSelectMode = if (enabling) false else st.isMultiSelectMode,
                isTapeMeasureMode = if (enabling) false else st.isTapeMeasureMode
            )
        }
    }

    fun toggleRotatePartMode() {
        val enabling = !_state.value.isRotatePartMode
        val current = _state.value.design
        if (enabling && current != null && current.spec !is ProductSpec.CustomSpec) {
            val converted = FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
            applyMutation(converted)
        }
        _state.update { st ->
            val currentIds = effectiveSelectedIds(st)
            val fallbackId = st.design?.parts?.firstOrNull()?.id
            val nextIds = if (enabling && currentIds.isEmpty()) setOfNotNull(fallbackId) else currentIds
            val nextSelected = st.selectedPartId ?: nextIds.firstOrNull()
            st.copy(
                selectedPartId = nextSelected,
                selectedPartIds = nextIds,
                isRotatePartMode = enabling,
                isTransformGizmoMode = if (enabling) false else st.isTransformGizmoMode,
                isMovePartMode = if (enabling) false else st.isMovePartMode,
                isEdgeEditMode = if (enabling) false else st.isEdgeEditMode,
                isScalePartMode = if (enabling) false else st.isScalePartMode,
                isPanMode = if (enabling) false else st.isPanMode,
                isMultiSelectMode = if (enabling) false else st.isMultiSelectMode,
                isTapeMeasureMode = if (enabling) false else st.isTapeMeasureMode
            )
        }
    }

    fun requestZoomToSelectedPart() {
        if (_state.value.selectedPartId != null) {
            _state.update { it.copy(focusPartTrigger = it.focusPartTrigger + 1) }
        }
    }

    fun requestResetCameraView() {
        _state.update { it.copy(resetCameraTrigger = it.resetCameraTrigger + 1) }
    }

    fun toggleAutoRotateCutting() {
        val current = _state.value.design ?: return
        val updated = current.copy(autoRotateCutting = !current.autoRotateCutting)
        applyMutation(updated)
    }

    fun setSolidWoodStockLengthFt(feet: Int) {
        val normalized = if (feet in listOf(6, 8, 10, 12)) feet else 0
        _state.update { it.copy(solidWoodStockLengthFt = normalized) }
        val current = _state.value.design ?: return
        recalculate(current, ratesMap.value, shopRules.value, delta = 0.0)
    }

    fun toggleCutPlacementChecked(placementKey: String) {
        val current = _state.value.design ?: return
        val updatedKeys = if (placementKey in current.completedCutKeys) {
            current.completedCutKeys - placementKey
        } else {
            current.completedCutKeys + placementKey
        }
        val updatedDesign = current.copy(completedCutKeys = updatedKeys)
        _state.update { it.copy(design = updatedDesign) }
        scheduleSave(updatedDesign)
    }

    fun resizePartByEdgeDrag(
        partId: String?,
        newBoxWidthXMm: Double,
        newBoxHeightYMm: Double,
        newBoxDepthZMm: Double,
        newCenterXMm: Double,
        newCenterYMm: Double,
        newCenterZMm: Double
    ) {
        val current = _state.value.design ?: return
        if (partId != null) {
            val targetDesign = ensureCustomDesign(current)
            handleOutcome(
                FreeDesignEngine.resizePartByBoundingBox(
                    design = targetDesign,
                    partId = partId,
                    newBoxWidthX = newBoxWidthXMm,
                    newBoxHeightY = newBoxHeightYMm,
                    newBoxDepthZ = newBoxDepthZMm,
                    newCenterX = newCenterXMm,
                    newCenterY = newCenterYMm,
                    newCenterZ = newCenterZMm,
                    rules = shopRules.value
                )
            )
        } else {
            // Parametric templates resize smoothly by overall envelope W / H / D
            resizeOverall(
                widthMm = newBoxWidthXMm,
                heightMm = newBoxHeightYMm,
                depthMm = newBoxDepthZMm,
                thicknessMm = current.spec.primaryThicknessMm
            )
        }
    }

    fun scalePartUniversal(
        partId: String,
        newBoxWidthXMm: Double,
        newBoxHeightYMm: Double,
        newBoxDepthZMm: Double,
        newCenterXMm: Double,
        newCenterYMm: Double,
        newCenterZMm: Double
    ) {
        val current = _state.value.design ?: return
        val targetDesign = if (current.spec is ProductSpec.CustomSpec) current
        else FreeDesignEngine.convertToFreeDesign(current, shopRules.value)
        handleOutcome(
            FreeDesignEngine.resizePartByBoundingBox(
                design = targetDesign,
                partId = partId,
                newBoxWidthX = newBoxWidthXMm,
                newBoxHeightY = newBoxHeightYMm,
                newBoxDepthZ = newBoxDepthZMm,
                newCenterX = newCenterXMm,
                newCenterY = newCenterYMm,
                newCenterZ = newCenterZMm,
                rules = shopRules.value
            )
        )
    }

    suspend fun saveAsCopy(newTitle: String): String? {
        val current = _state.value.design ?: return null
        val copied = repository.saveAsCopy(
            sourceModel = current,
            copyTitle = newTitle.ifBlank { "${current.title} (Copy)" },
            orderId = _state.value.designEntity?.orderId,
            previewImagePath = _state.value.designEntity?.previewImagePath
        )
        return copied.id
    }

    fun renameCurrentDesign(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        val current = _state.value.design ?: return
        val entity = _state.value.designEntity
        val updatedModel = current.copy(title = trimmed)
        _state.update {
            it.copy(
                design = updatedModel,
                designEntity = it.designEntity?.copy(name = trimmed)
            )
        }
        if (entity != null) {
            viewModelScope.launch {
                val saved = repository.renameDesign(entity.id, trimmed)
                if (saved != null) {
                    _state.update { st ->
                        if (st.designEntity?.id == saved.id) st.copy(designEntity = saved) else st
                    }
                }
            }
        }
    }

    suspend fun saveQuotationSnapshot(terms: String): QuotationEntity? {
        // Flush any pending debounced edit first so the snapshot matches the latest design.
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        val flushedModel = pendingSaveModel
        pendingSaveModel = null
        if (flushedModel != null) {
            persistDesignSerialized(flushedModel)
        }

        return saveMutex.withLock {
            val entity = _state.value.designEntity ?: return@withLock null
            val model = _state.value.design ?: return@withLock null
            val breakdown = _state.value.costBreakdown ?: return@withLock null
            val ratesSnapshot = ratesList.value
            val quote = withContext(Dispatchers.IO) {
                repository.saveQuotationSnapshot(
                    designEntity = entity,
                    model = model,
                    rates = ratesSnapshot,
                    breakdown = breakdown,
                    terms = terms
                )
            }
            _state.update {
                it.copy(
                    designEntity = entity.copy(hasSavedQuotation = true),
                    revisionNoticeNumber = entity.revisionNumber + 1
                )
            }
            quote
        }
    }

    suspend fun savePreviewBitmap(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        val entity = _state.value.designEntity ?: return@withContext null
        val dir = File(context.filesDir, "previews").apply { mkdirs() }
        val file = File(dir, "preview_${entity.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        repository.updatePreviewImage(entity.id, file.absolutePath)
        _state.update { it.copy(designEntity = it.designEntity?.copy(previewImagePath = file.absolutePath)) }
        file.absolutePath
    }

    private fun recalculate(
        design: DesignModel,
        rates: Map<String, MaterialRateInfo>,
        rules: List<ShopRule>,
        delta: Double
    ) {
        val stockLenFt = _state.value.solidWoodStockLengthFt
        val gen = ++computeGeneration
        computeJob?.cancel()
        computeJob = viewModelScope.launch {
            val (cutting, breakdown, sug) = withContext(Dispatchers.Default) {
                val (c, b) = computeAll(design, rates, rules, stockLenFt)
                Triple(c, b, RuleValidator.validateDesign(design, rules))
            }
            if (gen == computeGeneration) {
                _state.update {
                    it.copy(
                        cuttingResult = cutting,
                        costBreakdown = breakdown,
                        costDelta = delta,
                        suggestions = sug
                    )
                }
            }
        }
    }

    private fun computeAll(
        design: DesignModel,
        rates: Map<String, MaterialRateInfo>,
        rules: List<ShopRule>,
        solidWoodStockLengthFt: Int = _state.value.solidWoodStockLengthFt
    ): Pair<CuttingOptimizationResult, CostBreakdown> {
        val sheetRule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, 19.0)
        val cutting = CuttingOptimizer.optimize(
            parts = design.parts,
            rates = rates,
            defaultRule = sheetRule,
            allowAutoRotateAll = design.autoRotateCutting,
            solidWoodStockLengthFt = solidWoodStockLengthFt,
            lockedGrainPartIds = design.partGrainOverrides.keys,
            choolJointAssignments = design.choolJointAssignments,
            contactToleranceMm = _state.value.jointContactToleranceMm.toDouble()
        )
        val cost = CostCalculator.calculate(design, rates, cutting)
        return cutting to cost
    }

    companion object {
        private const val SAVE_DEBOUNCE_MS = 300L
    }

    class Factory(private val repository: WoodCraftRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(repository) as T
        }
    }
}
