package com.bilal.woodworks.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.ProductType

class RoomConverters {
    @TypeConverter
    fun fromOrderStatus(value: OrderStatus): String = value.name

    @TypeConverter
    fun toOrderStatus(value: String): OrderStatus = OrderStatus.valueOf(value)

    @TypeConverter
    fun fromProductType(value: ProductType): String = value.name

    @TypeConverter
    fun toProductType(value: String): ProductType = ProductType.valueOf(value)

    @TypeConverter
    fun fromMaterialCategory(value: MaterialCategory): String = value.name

    @TypeConverter
    fun toMaterialCategory(value: String): MaterialCategory = MaterialCategory.valueOf(value)
}

@Database(
    entities = [
        ClientEntity::class,
        OrderEntity::class,
        DesignEntity::class,
        QuotationEntity::class,
        PaymentEntity::class,
        MaterialRateEntity::class,
        ShopRuleEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun orderDao(): OrderDao
    abstract fun designDao(): DesignDao
    abstract fun quotationDao(): QuotationDao
    abstract fun paymentDao(): PaymentDao
    abstract fun materialRateDao(): MaterialRateDao
    abstract fun shopRuleDao(): ShopRuleDao

    companion object {
        // Future schema migrations go here and get registered in ALL_MIGRATIONS when version increments.
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Placeholder for future v1 -> v2 schema changes.
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "woodcraft_3d.db"
            )
                .addMigrations(*ALL_MIGRATIONS)
                .build()
        }
    }
}

object SampleDataSeeder {

    suspend fun seedIfEmpty(db: AppDatabase) {
        val rateDao = db.materialRateDao()
        val existingIds = rateDao.getAllOnce().map { it.id }.toSet()
        val missingRates = defaultSampleRates().filter { it.id !in existingIds }
        if (missingRates.isNotEmpty()) {
            rateDao.upsertAll(missingRates)
        }
        val ruleDao = db.shopRuleDao()
        if (ruleDao.getAllOnce().isEmpty()) {
            ruleDao.upsertAll(defaultShopRules())
        }
    }

    fun defaultSampleRates(): List<MaterialRateEntity> = listOf(
        // Solid Woods (per CFT) - clearly marked as Sample Rates
        MaterialRateEntity("wood_diyar", "Diyar (Deodar)", "دیار", MaterialCategory.SOLID_WOOD, "CFT", 7200.0, 38.1, wastagePercent = 12.0, colorHex = 0xFFC59B6D, isSampleRate = true),
        MaterialRateEntity("wood_sheesham", "Sheesham", "شیشم", MaterialCategory.SOLID_WOOD, "CFT", 5400.0, 25.4, wastagePercent = 15.0, colorHex = 0xFF7B4828, isSampleRate = true),
        MaterialRateEntity("wood_kail", "Kail (Pine)", "کیل", MaterialCategory.SOLID_WOOD, "CFT", 3800.0, 38.1, wastagePercent = 12.0, colorHex = 0xFFD9B88C, isSampleRate = true),
        MaterialRateEntity("wood_partal", "Partal", "پرتل", MaterialCategory.SOLID_WOOD, "CFT", 2900.0, 25.4, wastagePercent = 12.0, colorHex = 0xFFDCC49E, isSampleRate = true),

        // Sheets (per 8x4 Sheet) - clearly marked as Sample Rates
        MaterialRateEntity("sheet_plywood_19", "Commercial Plywood 19mm", "پلائی ووڈ 19mm", MaterialCategory.SHEET, "SHEET", 5800.0, 19.0, 2438.4, 1219.2, 0.0, 0xFFB8895A, true),
        MaterialRateEntity("sheet_laminate_19", "Laminate / UV Sheet 19mm", "لیمنیٹ / UV شیٹ", MaterialCategory.SHEET, "SHEET", 7400.0, 19.0, 2438.4, 1219.2, 0.0, 0xFF8C5A34, true),
        MaterialRateEntity("sheet_mdf_16", "MDF Sheet 16mm", "ایم ڈی ایف 16mm", MaterialCategory.SHEET, "SHEET", 4600.0, 16.0, 2438.4, 1219.2, 0.0, 0xFFA67C52, true),
        MaterialRateEntity("sheet_lasani_16", "Lasani / Chipboard 16mm", "لسانی / چپ بورڈ", MaterialCategory.SHEET, "SHEET", 3900.0, 16.0, 2438.4, 1219.2, 0.0, 0xFFC8A67D, true),
        MaterialRateEntity("sheet_pvc_16", "PVC / WPC Sheet 16mm", "پی وی سی شیٹ 16mm", MaterialCategory.SHEET, "SHEET", 6200.0, 16.0, 2438.4, 1219.2, 0.0, 0xFFE6ECF0, true),
        MaterialRateEntity("sheet_mdf_6", "Back Sheet MDF 6mm", "بیک شیٹ 6mm", MaterialCategory.SHEET, "SHEET", 2100.0, 6.0, 2438.4, 1219.2, 0.0, 0xFFD2B48C, true),

        // Edge Banding (PVC / Wood Veneer) & Linear PVC Profiles
        MaterialRateEntity("edge_pvc_05mm", "PVC Edge Banding 0.5mm", "ایج بینڈنگ PVC 0.5mm", MaterialCategory.EDGE_BANDING, "M", 38.0, 0.5, colorHex = 0xFFAA7B51, isSampleRate = true),
        MaterialRateEntity("edge_pvc_1mm", "PVC Edge Banding 1mm", "ایج بینڈنگ PVC 1mm", MaterialCategory.EDGE_BANDING, "M", 52.0, 1.0, colorHex = 0xFF8E5E36, isSampleRate = true),
        MaterialRateEntity("edge_pvc_2mm", "PVC Edge Banding 2mm", "ایج بینڈنگ PVC 2mm", MaterialCategory.EDGE_BANDING, "RFT", 22.0, 2.0, colorHex = 0xFF7A4A25, isSampleRate = true),
        MaterialRateEntity("edge_pvc_08mm", "PVC Edge Tape 0.8mm", "ایج بینڈنگ PVC 0.8mm", MaterialCategory.EDGE_BANDING, "M", 46.0, 0.8, colorHex = 0xFF9C6B3F, isSampleRate = true),
        MaterialRateEntity("edge_pvc_white", "PVC 2mm Matte White", "سفید PVC ایج بینڈنگ", MaterialCategory.EDGE_BANDING, "M", 75.0, 2.0, colorHex = 0xFFF1F5F9, isSampleRate = true),
        MaterialRateEntity("edge_pvc_black", "PVC 2mm Charcoal Black", "سیاہ PVC ایج بینڈنگ", MaterialCategory.EDGE_BANDING, "M", 78.0, 2.0, colorHex = 0xFF262A30, isSampleRate = true),
        MaterialRateEntity("edge_veneer_oak", "Natural Oak Wood Veneer", "اوک ووڈ وینیئر", MaterialCategory.EDGE_BANDING, "M", 115.0, 0.6, colorHex = 0xFFC89B62, isSampleRate = true),
        MaterialRateEntity("edge_veneer_walnut", "Dark Walnut Wood Veneer", "وال نٹ ووڈ وینیئر", MaterialCategory.EDGE_BANDING, "M", 130.0, 0.6, colorHex = 0xFF5D3A24, isSampleRate = true),
        MaterialRateEntity("edge_veneer_sheesham", "Sheesham Wood Veneer 1.5mm", "شیشم ووڈ وینیئر", MaterialCategory.EDGE_BANDING, "M", 150.0, 1.5, colorHex = 0xFF8B4C29, isSampleRate = true),
        MaterialRateEntity("pvc_gola_profile", "PVC Gola Profile", "پی وی سی گولہ پروفائل", MaterialCategory.EDGE_BANDING, "RFT", 145.0, 22.0, colorHex = 0xFFD2D8DE, isSampleRate = true),
        MaterialRateEntity("pvc_trim_patti", "PVC Patti / Trim Strip", "پی وی سی پٹی / مولڈنگ", MaterialCategory.EDGE_BANDING, "RFT", 45.0, 6.0, colorHex = 0xFFE6ECF0, isSampleRate = true),

        // Hardware (per Piece / Pair)
        MaterialRateEntity("hw_hinge", "Hydraulic Cabinet Hinge", "ہائیڈرولک قبضہ", MaterialCategory.HARDWARE, "PIECE", 220.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_hinge_inset", "Flush Inset Concealed Hinge", "انسیٹ قبضہ", MaterialCategory.HARDWARE, "PIECE", 260.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_hinge_wide", "Wide-Angle 165° Hinge", "165 ڈگری قبضہ", MaterialCategory.HARDWARE, "PIECE", 550.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_door_hinge", "Heavy Brass Door Hinge", "دروازے کا قبضہ", MaterialCategory.HARDWARE, "PIECE", 450.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_channel", "Telescopic Drawer Channel (Pair)", "دراز چینل جوڑی", MaterialCategory.HARDWARE, "PIECE", 850.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_slide_undermount", "Soft-Close Undermount Slide (Pair)", "سوفٹ کلوز انڈر ماؤنٹ سلائیڈ", MaterialCategory.HARDWARE, "PIECE", 2400.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_slide_heavy", "Heavy-Duty 20\" Drawer Channel (Pair)", "ہیوی ڈیوٹی دراز چینل", MaterialCategory.HARDWARE, "PIECE", 1650.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_slide_roller", "Bottom Epoxy Roller Slide (Pair)", "ایپوکسی رولر سلائیڈ", MaterialCategory.HARDWARE, "PIECE", 480.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_handle", "Cabinet / Drawer Handle", "ہینڈل", MaterialCategory.HARDWARE, "PIECE", 250.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_lock", "Cupboard Lock", "الماری لاک", MaterialCategory.HARDWARE, "PIECE", 400.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_mortise_lock", "Mortise Door Lock Set", "دروازہ لاک سیٹ", MaterialCategory.HARDWARE, "PIECE", 3200.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_hanger_rod", "SS Hanger Rod with Brackets", "ہینگر راڈ", MaterialCategory.HARDWARE, "PIECE", 650.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_holdfast", "Chowkhat Holdfast", "چوکھٹ ہولڈ فاسٹ", MaterialCategory.HARDWARE, "PIECE", 180.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_cam_lock", "Cam Lock & Minifix Dowel Set", "کیم لاک اور منی فکس بولٹ", MaterialCategory.HARDWARE, "PIECE", 110.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_cam_heavy", "Heavy 18mm Cam Lock & Bolt Set", "ہیوی 18mm کیم لاک", MaterialCategory.HARDWARE, "PIECE", 165.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_cam_rafix", "Concealed Rafix Shelf Lock", "ریفکس شیلف لاک", MaterialCategory.HARDWARE, "PIECE", 140.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_cam_brass", "Brass Cam & Dowel Set", "پیتل کیم اور ڈول سیٹ", MaterialCategory.HARDWARE, "PIECE", 130.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_screws", "Screws & Fittings Pack", "پیچ اور فٹنگ", MaterialCategory.HARDWARE, "PIECE", 450.0, 0.0, isSampleRate = true),
        MaterialRateEntity("hw_glue", "Wood Glue & Nails", "گلو اور کیل", MaterialCategory.HARDWARE, "PIECE", 600.0, 0.0, isSampleRate = true),

        // Finishing (per Sq Ft)
        MaterialRateEntity("finish_polish", "Wood Spirit / PU Polish", "پالش", MaterialCategory.FINISHING, "SQFT", 85.0, 0.0, isSampleRate = true),
        MaterialRateEntity("finish_paint", "Deco / Enamel Paint", "پینٹ", MaterialCategory.FINISHING, "SQFT", 95.0, 0.0, isSampleRate = true),
        MaterialRateEntity("finish_lacquer", "Clear Lacquer Coat", "لیکر", MaterialCategory.FINISHING, "SQFT", 70.0, 0.0, isSampleRate = true),

        // Specialty Panels (per Sq Ft)
        MaterialRateEntity("glass_clear_6", "Clear / Frosted Glass 6mm", "شیشہ 6mm", MaterialCategory.GLASS, "SQFT", 260.0, 6.0, colorHex = 0xFF9ED8E8, isSampleRate = true),
        MaterialRateEntity("mirror_5", "Looking Mirror 5mm", "آئینہ 5mm", MaterialCategory.MIRROR, "SQFT", 320.0, 5.0, colorHex = 0xFFBFD7EA, isSampleRate = true),
        MaterialRateEntity("jali_ms_grill", "Jali / MS Mesh Panel", "جالی", MaterialCategory.JALI, "SQFT", 290.0, 6.0, colorHex = 0xFF5A5A5A, isSampleRate = true)
    )

    fun defaultShopRules(): List<ShopRuleEntity> = listOf(
        ShopRuleEntity(
            id = "rule_sheet_19",
            materialCategory = MaterialCategory.SHEET,
            thicknessMm = 19.0,
            maxDoorWidthMm = 600.0,
            maxShelfSpanMm = 900.0,
            minCompartmentWidthMm = 250.0,
            minPanelHeightMm = 180.0,
            sheetLengthMm = 2438.4,
            sheetWidthMm = 1219.2,
            sawKerfMm = 3.0,
            edgeTrimMm = 10.0
        ),
        ShopRuleEntity(
            id = "rule_wood_38",
            materialCategory = MaterialCategory.SOLID_WOOD,
            thicknessMm = 38.1,
            maxDoorWidthMm = 950.0,
            maxShelfSpanMm = 1200.0,
            minCompartmentWidthMm = 220.0,
            minPanelHeightMm = 180.0,
            sheetLengthMm = 2438.4,
            sheetWidthMm = 1219.2,
            sawKerfMm = 3.0,
            edgeTrimMm = 10.0
        )
    )
}
