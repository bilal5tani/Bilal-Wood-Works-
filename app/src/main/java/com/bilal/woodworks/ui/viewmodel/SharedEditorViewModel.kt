package com.bilal.woodworks.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bilal.woodworks.data.local.db.*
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
import com.bilal.woodworks.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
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
        thicknessMm: Double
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
            repository.upsertRate(
                MaterialRateEntity(
                    id = id,
                    name = name.trim(),
                    nameUrdu = name.trim(),
                    category = category,
                    unit = unit,
                    rate = rate,
                    defaultThicknessMm = thicknessMm,
                    isSampleRate = false
                )
            )
        }
    }

    fun saveShopRule(rule: ShopRuleEntity) {
        viewModelScope.launch { repository.upsertShopRule(rule) }
    }

    fun deleteDesign(designId: String) {
        viewModelScope.launch { repository.deleteDesign(designId) }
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
    FRONT,
    SIDE,
    TOP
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
    val selectedCompartmentId: String? = null,
    val doorsOpen: Boolean = false,
    val explodedFactor: Float = 0f,
    val showDimensions: Boolean = true,
    val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
    val suggestions: List<ShopRuleSuggestion> = emptyList(),
    val blockedReason: ResizeBlockedReason? = null,
    val linkedClient: ClientEntity? = null,
    val linkedOrder: OrderEntity? = null,
    val advancePaid: Double = 0.0,
    val revisionNoticeNumber: Int? = null,
    val activeUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR,
    val isWireframeMode: Boolean = false,
    val isEdgeEditMode: Boolean = false,
    val isMovePartMode: Boolean = false,
    val focusPartTrigger: Int = 0,
    val resetCameraTrigger: Int = 0,
    val viewerShowGrid: Boolean = true,
    val viewerGridSpacingMm: Int = 150,
    val viewerShowAxes: Boolean = true,
    val viewerTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    val viewerLightingBrightness: Float = 1.0f,
    val viewerCameraSensitivity: Float = 1.0f
)

class EditorViewModel(
    private val repository: WoodCraftRepository
) : ViewModel() {

    private var history: DesignHistoryManager? = null
    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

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
                        viewerShowGrid = s.viewerShowGrid,
                        viewerGridSpacingMm = s.viewerGridSpacingMm,
                        viewerShowAxes = s.viewerShowAxes,
                        viewerTheme = s.viewerTheme,
                        viewerLightingBrightness = s.viewerLightingBrightness,
                        viewerCameraSensitivity = s.viewerCameraSensitivity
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

    fun setActiveUnit(unit: UnitSystem) {
        _state.update { it.copy(activeUnit = unit) }
    }

    fun loadDesign(designId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, blockedReason = null) }
            val entity = repository.getDesignEntity(designId)
            val model = entity?.let { repository.decodeDesignModel(it.designJson) }
            if (entity == null || model == null) {
                _state.update { it.copy(isLoading = false) }
                return@launch
            }
            val rebuilt = DesignTemplateGenerator.rebuildDesign(model)
            history = DesignHistoryManager(rebuilt)

            val order = entity.orderId?.let { repository.getOrderEntity(it) }
            val client = order?.clientId?.let { repository.getClientEntity(it) }
            val advance = order?.let {
                repository.observePaymentsForOrder(it.id).first().sumOf { p -> p.amount }
            } ?: 0.0

            val firstCompId = when (val s = rebuilt.spec) {
                is ProductSpec.AlmariSpec -> s.compartments.firstOrNull()?.id
                is ProductSpec.KitchenCabinetSpec -> s.units.firstOrNull()?.id
                else -> null
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    designEntity = entity,
                    design = rebuilt,
                    selectedCompartmentId = firstCompId,
                    linkedOrder = order,
                    linkedClient = client,
                    advancePaid = advance,
                    revisionNoticeNumber = if (entity.hasSavedQuotation) entity.revisionNumber + 1 else null
                )
            }
            recalculate(rebuilt, ratesMap.value, shopRules.value, delta = 0.0)
        }
    }

    private fun applyMutation(
        newDesign: DesignModel,
        suggestions: List<ShopRuleSuggestion> = RuleValidator.validateDesign(newDesign, shopRules.value)
    ) {
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        val mgr = history ?: DesignHistoryManager(newDesign).also { history = it }
        mgr.commit(newDesign)

        val (cutting, breakdown) = computeAll(newDesign, ratesMap.value, shopRules.value)
        val delta = breakdown.finalTotal - prevCost

        _state.update {
            it.copy(
                design = newDesign,
                cuttingResult = cutting,
                costBreakdown = breakdown,
                costDelta = delta,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                suggestions = suggestions,
                blockedReason = null
            )
        }

        viewModelScope.launch {
            val currentEntity = _state.value.designEntity
            val savedEntity = repository.saveDesignSafely(currentEntity, newDesign)
            _state.update {
                it.copy(
                    designEntity = savedEntity,
                    design = newDesign.copy(id = savedEntity.id),
                    revisionNoticeNumber = if (savedEntity.hasSavedQuotation) savedEntity.revisionNumber + 1 else null
                )
            }
        }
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
        legStyle: TableLegStyle? = null,
        legCount: Int? = null,
        legSectionMm: Double? = null,
        drawersCount: Int? = null,
        hasLowerShelf: Boolean? = null
    ) {
        val current = _state.value.design ?: return
        handleOutcome(
            SmartResizeEngine.updateTableConfig(
                current, topShape, legStyle, legCount, legSectionMm, drawersCount, hasLowerShelf, shopRules.value
            )
        )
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
        grainDirection: GrainDirection? = null
    ) {
        val current = _state.value.design ?: return
        val afterOverride = SmartResizeEngine.updatePartOverride(
            current, partId, materialId, thicknessMm, edgeBanding, grainDirection, shopRules.value
        )
        // For CustomSpec, keep customParts synchronized with material/thickness/edge/grain edits
        val synced = if (afterOverride.spec is ProductSpec.CustomSpec) {
            afterOverride.copy(spec = afterOverride.spec.copy(customParts = afterOverride.parts))
        } else {
            afterOverride
        }
        applyMutation(synced)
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

    fun autoAdjustFreePart(partId: String) {
        val current = _state.value.design ?: return
        handleOutcome(FreeDesignEngine.autoAdjustPartToProduct(current, partId, shopRules.value))
    }

    fun moveFreePartTo(partId: String, xMm: Double, yMm: Double, zMm: Double) {
        val current = _state.value.design ?: return
        handleOutcome(FreeDesignEngine.movePartTo(current, partId, xMm, yMm, zMm, shopRules.value))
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
        handleOutcome(
            FreeDesignEngine.updatePartGeometry(
                design = current,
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
        handleOutcome(FreeDesignEngine.nudgePartPosition(current, partId, dxMm, dyMm, dzMm, shopRules.value))
    }

    fun snapFreePart(partId: String, target: SnapTarget) {
        val current = _state.value.design ?: return
        handleOutcome(FreeDesignEngine.snapPart(current, partId, target, shopRules.value))
    }

    fun duplicateFreePart(partId: String) {
        val current = _state.value.design ?: return
        val (outcome, newId) = FreeDesignEngine.duplicatePart(current, partId, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && newId != null) {
            _state.update { it.copy(selectedPartId = newId) }
        }
    }

    fun mirrorFreePartX(partId: String) {
        val current = _state.value.design ?: return
        val (outcome, newId) = FreeDesignEngine.mirrorPartX(current, partId, shopRules.value)
        handleOutcome(outcome)
        if (outcome is ResizeOutcome.Success && newId != null) {
            _state.update { it.copy(selectedPartId = newId) }
        }
    }

    fun removeFreePart(partId: String) {
        val current = _state.value.design ?: return
        val outcome = FreeDesignEngine.removePart(current, partId, shopRules.value)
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
        applyMutation(FreeDesignEngine.togglePartLock(current, partId))
    }

    fun updateFreeSnapConfig(snapEnabled: Boolean? = null, snapGridMm: Double? = null) {
        val current = _state.value.design ?: return
        applyMutation(FreeDesignEngine.updateSnapConfig(current, snapEnabled, snapGridMm))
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
        val prev = mgr.undo() ?: return
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        val (cutting, breakdown) = computeAll(prev, ratesMap.value, shopRules.value)
        _state.update {
            it.copy(
                design = prev,
                cuttingResult = cutting,
                costBreakdown = breakdown,
                costDelta = breakdown.finalTotal - prevCost,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                suggestions = RuleValidator.validateDesign(prev, shopRules.value),
                blockedReason = null
            )
        }
        viewModelScope.launch {
            _state.value.designEntity?.let { repository.saveDesignSafely(it, prev) }
        }
    }

    fun redo() {
        val mgr = history ?: return
        val next = mgr.redo() ?: return
        val prevCost = _state.value.costBreakdown?.finalTotal ?: 0.0
        val (cutting, breakdown) = computeAll(next, ratesMap.value, shopRules.value)
        _state.update {
            it.copy(
                design = next,
                cuttingResult = cutting,
                costBreakdown = breakdown,
                costDelta = breakdown.finalTotal - prevCost,
                canUndo = mgr.canUndo,
                canRedo = mgr.canRedo,
                suggestions = RuleValidator.validateDesign(next, shopRules.value),
                blockedReason = null
            )
        }
        viewModelScope.launch {
            _state.value.designEntity?.let { repository.saveDesignSafely(it, next) }
        }
    }

    fun selectPart(partId: String?) {
        val part = _state.value.design?.parts?.firstOrNull { it.id == partId }
        val compId = if (part != null && (part.groupId.startsWith("comp_") || part.groupId.startsWith("ku_"))) {
            part.groupId
        } else {
            _state.value.selectedCompartmentId
        }
        _state.update { it.copy(selectedPartId = partId, selectedCompartmentId = compId) }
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

    fun setViewerCameraSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.5f, 1.8f)
        _state.update { it.copy(viewerCameraSensitivity = clamped) }
        viewModelScope.launch { repository.updateViewerSettings(cameraSensitivity = clamped) }
    }

    fun setCameraPreset(preset: CameraPreset) {
        _state.update { it.copy(cameraPreset = preset) }
    }

    fun selectOrbitTool() {
        _state.update { it.copy(isEdgeEditMode = false, isMovePartMode = false) }
    }

    fun toggleWireframeMode() {
        _state.update { it.copy(isWireframeMode = !it.isWireframeMode) }
    }

    fun toggleEdgeEditMode() {
        _state.update {
            val next = !it.isEdgeEditMode
            it.copy(
                isEdgeEditMode = next,
                isMovePartMode = if (next) false else it.isMovePartMode
            )
        }
    }

    fun toggleMovePartMode() {
        _state.update {
            val next = !it.isMovePartMode
            it.copy(
                isMovePartMode = next,
                isEdgeEditMode = if (next) false else it.isEdgeEditMode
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

    fun toggleCutPlacementChecked(placementKey: String) {
        val current = _state.value.design ?: return
        val updatedKeys = if (placementKey in current.completedCutKeys) {
            current.completedCutKeys - placementKey
        } else {
            current.completedCutKeys + placementKey
        }
        val updatedDesign = current.copy(completedCutKeys = updatedKeys)
        _state.update { it.copy(design = updatedDesign) }
        viewModelScope.launch {
            _state.value.designEntity?.let { entity ->
                val saved = repository.saveDesignSafely(entity, updatedDesign)
                _state.update { it.copy(designEntity = saved) }
            }
        }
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
        if (current.spec is ProductSpec.CustomSpec && partId != null) {
            handleOutcome(
                FreeDesignEngine.resizePartByBoundingBox(
                    design = current,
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

    suspend fun saveQuotationSnapshot(terms: String): QuotationEntity? {
        val entity = _state.value.designEntity ?: return null
        val model = _state.value.design ?: return null
        val breakdown = _state.value.costBreakdown ?: return null
        val quote = repository.saveQuotationSnapshot(
            designEntity = entity,
            model = model,
            rates = ratesList.value,
            breakdown = breakdown,
            terms = terms
        )
        _state.update {
            it.copy(
                designEntity = entity.copy(hasSavedQuotation = true),
                revisionNoticeNumber = entity.revisionNumber + 1
            )
        }
        return quote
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
        val (cutting, breakdown) = computeAll(design, rates, rules)
        _state.update {
            it.copy(
                cuttingResult = cutting,
                costBreakdown = breakdown,
                costDelta = delta,
                suggestions = RuleValidator.validateDesign(design, rules)
            )
        }
    }

    private fun computeAll(
        design: DesignModel,
        rates: Map<String, MaterialRateInfo>,
        rules: List<ShopRule>
    ): Pair<CuttingOptimizationResult, CostBreakdown> {
        val sheetRule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, 19.0)
        val cutting = CuttingOptimizer.optimize(
            parts = design.parts,
            rates = rates,
            defaultRule = sheetRule,
            allowAutoRotateAll = design.autoRotateCutting
        )
        val cost = CostCalculator.calculate(design, rates, cutting)
        return cutting to cost
    }

    class Factory(private val repository: WoodCraftRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(repository) as T
        }
    }
}
