package com.bilal.woodworks.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.ProductType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
enum class OrderStatus {
    QUOTATION,
    APPROVED,
    IN_PROGRESS,
    READY,
    DELIVERED
}

@Serializable
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class OrderEntity(
    @PrimaryKey val id: String,
    val clientId: String,
    val title: String,
    val status: OrderStatus = OrderStatus.QUOTATION,
    val deliveryDateMillis: Long? = null,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "designs",
    indices = [Index("orderId")]
)
data class DesignEntity(
    @PrimaryKey val id: String,
    val orderId: String? = null,
    val name: String,
    val productType: ProductType,
    val designJson: String,
    val previewImagePath: String? = null,
    val revisionNumber: Int = 1,
    val hasSavedQuotation: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "quotations",
    indices = [Index("orderId"), Index("designId")]
)
data class QuotationEntity(
    @PrimaryKey val id: String,
    val orderId: String? = null,
    val designId: String,
    val designTitle: String,
    val revisionNumber: Int,
    val designSnapshotJson: String,
    val ratesSnapshotJson: String,
    val costSummaryJson: String,
    val subtotalAmount: Double,
    val profitPercent: Double,
    val discountAmount: Double,
    val finalTotal: Double,
    val terms: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val amount: Double,
    val isAdvance: Boolean = false,
    val note: String = "",
    val paidAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "material_rates")
data class MaterialRateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameUrdu: String,
    val category: MaterialCategory,
    val unit: String,
    val rate: Double,
    val defaultThicknessMm: Double,
    val sheetLengthMm: Double = 2438.4,
    val sheetWidthMm: Double = 1219.2,
    val wastagePercent: Double = 10.0,
    val colorHex: Long = 0xFF9C6B3F,
    val isSampleRate: Boolean = true
)

@Serializable
@Entity(tableName = "shop_rules")
data class ShopRuleEntity(
    @PrimaryKey val id: String,
    val materialCategory: MaterialCategory,
    val thicknessMm: Double,
    val maxDoorWidthMm: Double = 600.0,
    val maxShelfSpanMm: Double = 900.0,
    val minCompartmentWidthMm: Double = 250.0,
    val minPanelHeightMm: Double = 180.0,
    val sheetLengthMm: Double = 2438.4,
    val sheetWidthMm: Double = 1219.2,
    val sawKerfMm: Double = 3.0,
    val edgeTrimMm: Double = 10.0
)
