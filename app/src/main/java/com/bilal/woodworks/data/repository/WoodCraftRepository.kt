package com.bilal.woodworks.data.repository

import androidx.room.withTransaction
import com.bilal.woodworks.data.local.db.*
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.data.local.prefs.SettingsDataStore
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.CostBreakdown
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.ShopRule
import com.bilal.woodworks.domain.units.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = false
}

@Serializable
data class CostSummarySnapshot(
    val solidWoodCost: Double,
    val sheetCost: Double,
    val edgeBandingCost: Double,
    val hardwareCost: Double,
    val finishingCost: Double,
    val labourCost: Double,
    val transportCharge: Double,
    val otherCharges: Double,
    val baseSubtotal: Double,
    val profitPercent: Double,
    val profitAmount: Double,
    val discountAmount: Double,
    val finalTotal: Double
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val clients: List<ClientEntity>,
    val orders: List<OrderEntity>,
    val designs: List<DesignEntity>,
    val quotations: List<QuotationEntity>,
    val payments: List<PaymentEntity>,
    val materialRates: List<MaterialRateEntity>,
    val shopRules: List<ShopRuleEntity>
)

class WoodCraftRepository(
    private val db: AppDatabase,
    private val settingsStore: SettingsDataStore
) {
    val clientsFlow: Flow<List<ClientEntity>> = db.clientDao().observeAll()
    val ordersFlow: Flow<List<OrderEntity>> = db.orderDao().observeAll()
    val designsFlow: Flow<List<DesignEntity>> = db.designDao().observeAll()
    val quotationsFlow: Flow<List<QuotationEntity>> = db.quotationDao().observeAll()
    val paymentsFlow: Flow<List<PaymentEntity>> = db.paymentDao().observeAll()
    val ratesFlow: Flow<List<MaterialRateEntity>> = db.materialRateDao().observeAll()
    val shopRulesFlow: Flow<List<ShopRuleEntity>> = db.shopRuleDao().observeAll()
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun setDefaultUnit(unit: UnitSystem) {
        settingsStore.setDefaultUnit(unit)
    }

    suspend fun setJoineryConnectMode(mode: JoineryConnectMode) {
        settingsStore.setJoineryConnectMode(mode)
    }

    suspend fun setDefaultJointType(jointType: JointType?) {
        settingsStore.setDefaultJointType(jointType)
    }

    suspend fun setJointContactToleranceMm(toleranceMm: Float) {
        settingsStore.setJointContactToleranceMm(toleranceMm)
    }

    suspend fun setShowJointsInViewer(show: Boolean) {
        settingsStore.setShowJointsInViewer(show)
    }

    suspend fun setShowAdvancedJoints(show: Boolean) {
        settingsStore.setShowAdvancedJoints(show)
    }

    suspend fun setMyWorkshopTools(tools: Set<com.bilal.woodworks.domain.model.WorkshopTool>) {
        settingsStore.setMyWorkshopTools(tools)
    }

    suspend fun setGlassmorphismEnabled(enabled: Boolean) {
        settingsStore.setGlassmorphismEnabled(enabled)
    }

    suspend fun setGlassOpacity(opacity: Float) {
        settingsStore.setGlassOpacity(opacity)
    }

    suspend fun setGlassBlurRadiusDp(radiusDp: Float) {
        settingsStore.setGlassBlurRadiusDp(radiusDp)
    }

    suspend fun setGlassTintPreset(preset: com.bilal.woodworks.ui.theme.GlassTintPreset) {
        settingsStore.setGlassTintPreset(preset)
    }

    suspend fun setGlassBorderEnabled(enabled: Boolean) {
        settingsStore.setGlassBorderEnabled(enabled)
    }

    suspend fun setGlassShadowEnabled(enabled: Boolean) {
        settingsStore.setGlassShadowEnabled(enabled)
    }

    suspend fun applyGlassPreset(
        enabled: Boolean = true,
        opacity: Float,
        blurRadiusDp: Float,
        tintPreset: com.bilal.woodworks.ui.theme.GlassTintPreset? = null,
        borderEnabled: Boolean = true,
        shadowEnabled: Boolean = true
    ) {
        settingsStore.applyGlassPreset(
            enabled = enabled,
            opacity = opacity,
            blurRadiusDp = blurRadiusDp,
            tintPreset = tintPreset,
            borderEnabled = borderEnabled,
            shadowEnabled = shadowEnabled
        )
    }

    suspend fun updateViewerSettings(
        showGrid: Boolean? = null,
        gridSpacingMm: Int? = null,
        showAxes: Boolean? = null,
        showDimensions: Boolean? = null,
        showAllDimensions: Boolean? = null,
        viewportTheme: ViewportTheme? = null,
        lightingBrightness: Float? = null,
        lightingPreset: com.bilal.woodworks.data.local.prefs.LightingPreset? = null,
        shadowsEnabled: Boolean? = null,
        lightAzimuthDeg: Float? = null,
        lightElevationDeg: Float? = null,
        shadowIntensity: Float? = null,
        cameraSensitivity: Float? = null,
        smartGuidesEnabled: Boolean? = null,
        gizmoSize: GizmoSize? = null,
        gizmoToolMode: GizmoToolMode? = null,
        gizmoFlipSensitivity: Float? = null,
        gizmoRotationSensitivity: Float? = null,
        gizmoScalingSensitivity: Float? = null
    ) {
        settingsStore.updateViewerSettings(
            showGrid = showGrid,
            gridSpacingMm = gridSpacingMm,
            showAxes = showAxes,
            showDimensions = showDimensions,
            showAllDimensions = showAllDimensions,
            viewportTheme = viewportTheme,
            lightingBrightness = lightingBrightness,
            lightingPreset = lightingPreset,
            shadowsEnabled = shadowsEnabled,
            lightAzimuthDeg = lightAzimuthDeg,
            lightElevationDeg = lightElevationDeg,
            shadowIntensity = shadowIntensity,
            cameraSensitivity = cameraSensitivity,
            smartGuidesEnabled = smartGuidesEnabled,
            gizmoSize = gizmoSize,
            gizmoToolMode = gizmoToolMode,
            gizmoFlipSensitivity = gizmoFlipSensitivity,
            gizmoRotationSensitivity = gizmoRotationSensitivity,
            gizmoScalingSensitivity = gizmoScalingSensitivity
        )
    }

    val domainRatesMapFlow: Flow<Map<String, MaterialRateInfo>> = ratesFlow.map { list ->
        list.associate { entity ->
            entity.id to MaterialRateInfo(
                id = entity.id,
                name = entity.name,
                nameUrdu = entity.nameUrdu,
                category = entity.category,
                unit = entity.unit,
                rate = entity.rate,
                defaultThicknessMm = entity.defaultThicknessMm,
                sheetLengthMm = entity.sheetLengthMm,
                sheetWidthMm = entity.sheetWidthMm,
                wastagePercent = entity.wastagePercent,
                colorHex = entity.colorHex,
                isSampleRate = entity.isSampleRate
            )
        }
    }

    val domainShopRulesFlow: Flow<List<ShopRule>> = shopRulesFlow.map { list ->
        list.map {
            ShopRule(
                id = it.id,
                materialCategory = it.materialCategory,
                thicknessMm = it.thicknessMm,
                maxDoorWidthMm = it.maxDoorWidthMm,
                maxShelfSpanMm = it.maxShelfSpanMm,
                minCompartmentWidthMm = it.minCompartmentWidthMm,
                minPanelHeightMm = it.minPanelHeightMm,
                sheetLengthMm = it.sheetLengthMm,
                sheetWidthMm = it.sheetWidthMm,
                sawKerfMm = it.sawKerfMm,
                edgeTrimMm = it.edgeTrimMm
            )
        }
    }

    fun observeOrdersForClient(clientId: String): Flow<List<OrderEntity>> =
        db.orderDao().observeForClient(clientId)

    fun observePaymentsForOrder(orderId: String): Flow<List<PaymentEntity>> =
        db.paymentDao().observeForOrder(orderId)

    fun observeQuotationsForDesign(designId: String): Flow<List<QuotationEntity>> =
        db.quotationDao().observeForDesign(designId)

    suspend fun getDesignEntity(id: String): DesignEntity? = db.designDao().getById(id)

    suspend fun getQuotationEntity(id: String): QuotationEntity? = db.quotationDao().getById(id)

    suspend fun getOrderEntity(id: String): OrderEntity? = db.orderDao().getById(id)

    suspend fun getClientEntity(id: String): ClientEntity? = db.clientDao().getById(id)

    fun decodeDesignModel(json: String): DesignModel? =
        runCatching { AppJson.decodeFromString<DesignModel>(json).migrateLegacyJoinery() }.getOrNull()

    fun encodeDesignModel(model: DesignModel): String = AppJson.encodeToString(model)

    suspend fun saveNewDesign(
        model: DesignModel,
        orderId: String? = null,
        previewImagePath: String? = null
    ): DesignEntity {
        val entity = DesignEntity(
            id = model.id,
            orderId = orderId,
            name = model.title,
            productType = model.productType,
            designJson = encodeDesignModel(model),
            previewImagePath = previewImagePath,
            revisionNumber = 1,
            hasSavedQuotation = false,
            updatedAt = System.currentTimeMillis()
        )
        db.designDao().upsert(entity)
        return entity
    }

    /**
     * Never mutates a design that already has a saved quotation; creates a new revision instead.
     */
    suspend fun saveDesignSafely(
        existingEntity: DesignEntity?,
        updatedModel: DesignModel,
        previewImagePath: String? = existingEntity?.previewImagePath
    ): DesignEntity {
        val now = System.currentTimeMillis()
        if (existingEntity == null) {
            return saveNewDesign(updatedModel, null, previewImagePath)
        }
        return if (existingEntity.hasSavedQuotation) {
            val newRevId = UUID.randomUUID().toString()
            val newModel = updatedModel.copy(id = newRevId)
            val newEntity = existingEntity.copy(
                id = newRevId,
                name = updatedModel.title,
                designJson = encodeDesignModel(newModel),
                previewImagePath = previewImagePath,
                revisionNumber = existingEntity.revisionNumber + 1,
                hasSavedQuotation = false,
                updatedAt = now
            )
            db.designDao().upsert(newEntity)
            newEntity
        } else {
            val updated = existingEntity.copy(
                name = updatedModel.title,
                designJson = encodeDesignModel(updatedModel),
                previewImagePath = previewImagePath,
                updatedAt = now
            )
            db.designDao().upsert(updated)
            updated
        }
    }

    suspend fun saveAsCopy(
        sourceModel: DesignModel,
        copyTitle: String,
        orderId: String? = null,
        previewImagePath: String? = null
    ): DesignEntity {
        val copyId = UUID.randomUUID().toString()
        val copyModel = sourceModel.copy(id = copyId, title = copyTitle)
        return saveNewDesign(copyModel, orderId, previewImagePath)
    }

    /**
     * Saves any Scratch Studio / custom design as a reusable product-category template.
     * Persists in the existing `designs` table without touching the working project.
     */
    suspend fun saveAsTemplate(
        sourceModel: DesignModel,
        templateTitle: String,
        category: ProductType,
        previewImagePath: String? = null
    ): DesignEntity {
        val templateId = UUID.randomUUID().toString()
        val cleanTitle = templateTitle.trim().ifBlank { sourceModel.title }
        val templateModel = sourceModel.copy(
            id = templateId,
            title = cleanTitle,
            isSavedTemplate = true,
            templateCategory = category
        )
        val entity = DesignEntity(
            id = templateId,
            orderId = null,
            name = cleanTitle,
            productType = category,
            designJson = encodeDesignModel(templateModel),
            previewImagePath = previewImagePath,
            revisionNumber = 1,
            hasSavedQuotation = false,
            updatedAt = System.currentTimeMillis()
        )
        db.designDao().upsert(entity)
        return entity
    }

    /** Clones a saved reusable template into a fresh client working design (keeps template untouched). */
    suspend fun cloneTemplateToDesign(
        templateEntity: DesignEntity,
        newTitle: String? = null,
        orderId: String? = null
    ): DesignEntity? {
        val decoded = decodeDesignModel(templateEntity.designJson) ?: return null
        val copyId = UUID.randomUUID().toString()
        val finalTitle = newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: decoded.title
        val copyModel = decoded.copy(
            id = copyId,
            title = finalTitle,
            isSavedTemplate = false,
            templateCategory = null
        )
        return saveNewDesign(
            model = copyModel,
            orderId = orderId,
            previewImagePath = templateEntity.previewImagePath
        )
    }

    suspend fun updatePreviewImage(designId: String, path: String) {
        val existing = db.designDao().getById(designId) ?: return
        db.designDao().upsert(existing.copy(previewImagePath = path, updatedAt = System.currentTimeMillis()))
    }

    suspend fun renameDesign(designId: String, newTitle: String): DesignEntity? {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return null
        val existing = db.designDao().getById(designId) ?: return null
        val updatedJson = runCatching {
            val decoded = AppJson.decodeFromString<DesignModel>(existing.designJson)
            encodeDesignModel(decoded.copy(title = trimmed))
        }.getOrElse { existing.designJson }
        val updated = existing.copy(
            name = trimmed,
            designJson = updatedJson,
            updatedAt = System.currentTimeMillis()
        )
        db.designDao().upsert(updated)
        return updated
    }

    suspend fun deleteDesign(id: String) = db.designDao().deleteById(id)

    suspend fun saveQuotationSnapshot(
        designEntity: DesignEntity,
        model: DesignModel,
        rates: List<MaterialRateEntity>,
        breakdown: CostBreakdown,
        terms: String
    ): QuotationEntity {
        val summary = CostSummarySnapshot(
            solidWoodCost = breakdown.solidWoodLines.sumOf { it.cost },
            sheetCost = breakdown.sheetLines.sumOf { it.cost },
            edgeBandingCost = breakdown.edgeBandingCost,
            hardwareCost = breakdown.hardwareTotalCost,
            finishingCost = breakdown.finishingCost,
            labourCost = breakdown.labourCost,
            transportCharge = breakdown.transportCharge,
            otherCharges = breakdown.otherCharges,
            baseSubtotal = breakdown.baseSubtotal,
            profitPercent = breakdown.profitPercent,
            profitAmount = breakdown.profitAmount,
            discountAmount = breakdown.discountAmount,
            finalTotal = breakdown.finalTotal
        )
        val quotation = QuotationEntity(
            id = UUID.randomUUID().toString(),
            orderId = designEntity.orderId,
            designId = designEntity.id,
            designTitle = model.title,
            revisionNumber = designEntity.revisionNumber,
            designSnapshotJson = encodeDesignModel(model),
            ratesSnapshotJson = AppJson.encodeToString(rates),
            costSummaryJson = AppJson.encodeToString(summary),
            subtotalAmount = breakdown.baseSubtotal,
            profitPercent = breakdown.profitPercent,
            discountAmount = breakdown.discountAmount,
            finalTotal = breakdown.finalTotal,
            terms = terms
        )
        db.withTransaction {
            db.quotationDao().upsert(quotation)
            db.designDao().upsert(designEntity.copy(hasSavedQuotation = true, updatedAt = System.currentTimeMillis()))
        }
        return quotation
    }

    suspend fun upsertClient(client: ClientEntity) = db.clientDao().upsert(client)
    suspend fun deleteClient(id: String) = db.clientDao().deleteById(id)

    suspend fun upsertOrder(order: OrderEntity) = db.orderDao().upsert(order)
    suspend fun deleteOrder(id: String) = db.orderDao().deleteById(id)

    suspend fun upsertPayment(payment: PaymentEntity) = db.paymentDao().upsert(payment)
    suspend fun deletePayment(id: String) = db.paymentDao().deleteById(id)

    suspend fun upsertRate(rate: MaterialRateEntity) = db.materialRateDao().upsert(rate)
    suspend fun deleteRate(id: String) = db.materialRateDao().deleteById(id)

    suspend fun upsertShopRule(rule: ShopRuleEntity) = db.shopRuleDao().upsert(rule)

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            settings = settingsStore.getCurrent(),
            clients = db.clientDao().getAllOnce(),
            orders = db.orderDao().getAllOnce(),
            designs = db.designDao().getAllOnce(),
            quotations = db.quotationDao().getAllOnce(),
            payments = db.paymentDao().getAllOnce(),
            materialRates = db.materialRateDao().getAllOnce(),
            shopRules = db.shopRuleDao().getAllOnce()
        )
        return AppJson.encodeToString(payload)
    }

    suspend fun importBackupJson(json: String): Result<Unit> = runCatching {
        val payload = AppJson.decodeFromString<BackupPayload>(json)
        db.withTransaction {
            db.paymentDao().clearAll()
            db.quotationDao().clearAll()
            db.designDao().clearAll()
            db.orderDao().clearAll()
            db.clientDao().clearAll()
            db.materialRateDao().clearAll()
            db.shopRuleDao().clearAll()

            db.clientDao().upsertAll(payload.clients)
            db.orderDao().upsertAll(payload.orders)
            db.designDao().upsertAll(payload.designs)
            db.quotationDao().upsertAll(payload.quotations)
            db.paymentDao().upsertAll(payload.payments)
            db.materialRateDao().upsertAll(payload.materialRates)
            db.shopRuleDao().upsertAll(payload.shopRules)
        }
        settingsStore.restoreAll(payload.settings)
    }
}
