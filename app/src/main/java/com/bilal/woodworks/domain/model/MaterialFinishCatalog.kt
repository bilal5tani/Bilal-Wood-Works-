package com.bilal.woodworks.domain.model

enum class MaterialFinishCategory {
    NATURAL_WOOD,
    SHEET_VENEER,
    SOLID_MATTE,
    HIGH_GLOSS
}

enum class WoodGrainPattern {
    OAK_FINE,
    WALNUT_SWIRL,
    PINE_KNOTS,
    STRAIGHT_CEDAR,
    ROSEWOOD_STREAKS,
    BIRCH_FINE,
    MAHOGANY_RIBBON,
    MDF_SPECKLE,
    SOLID_FLAT
}

data class MaterialFinishSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: MaterialFinishCategory,
    val grainPattern: WoodGrainPattern,
    val baseColorHex: Long,
    val grainDarkHex: Long,
    val grainHighlightHex: Long,
    val roughness: Float,
    val metallic: Float = 0f,
    val reflectance: Float = 0.35f,
    val grainDensity: Float = 1.0f,
    val knotCount: Int = 0,
    val linkedMaterialId: String? = null
) {
    val isWoodTexture: Boolean
        get() = grainPattern != WoodGrainPattern.SOLID_FLAT
}

object MaterialFinishCatalog {

    val allFinishes: List<MaterialFinishSpec> = listOf(
        // --- NATURAL WOODS (Oak, Walnut, Pine, Sheesham, Teak, Cedar, Maple) ---
        MaterialFinishSpec(
            id = "oak_white",
            name = "White Oak",
            subtitle = "Warm golden cathedral grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.OAK_FINE,
            baseColorHex = 0xFFC79F69,
            grainDarkHex = 0xFF8C6233,
            grainHighlightHex = 0xFFDDBD8D,
            roughness = 0.66f,
            reflectance = 0.34f,
            grainDensity = 1.25f,
            linkedMaterialId = "wood_kail"
        ),
        MaterialFinishSpec(
            id = "oak_red",
            name = "Red Oak",
            subtitle = "Amber rosy open-pore grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.OAK_FINE,
            baseColorHex = 0xFFB87F52,
            grainDarkHex = 0xFF7B4726,
            grainHighlightHex = 0xFFD29D72,
            roughness = 0.68f,
            reflectance = 0.32f,
            grainDensity = 1.35f,
            linkedMaterialId = "wood_diyar"
        ),
        MaterialFinishSpec(
            id = "walnut_american",
            name = "American Walnut",
            subtitle = "Rich chocolate swirled heartwood",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.WALNUT_SWIRL,
            baseColorHex = 0xFF633E29,
            grainDarkHex = 0xFF331C10,
            grainHighlightHex = 0xFF85593E,
            roughness = 0.60f,
            reflectance = 0.40f,
            grainDensity = 1.15f,
            linkedMaterialId = "wood_sheesham"
        ),
        MaterialFinishSpec(
            id = "walnut_dark",
            name = "Espresso Walnut",
            subtitle = "Deep roasted dark luxury grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.WALNUT_SWIRL,
            baseColorHex = 0xFF42281B,
            grainDarkHex = 0xFF21120B,
            grainHighlightHex = 0xFF5D3B29,
            roughness = 0.56f,
            reflectance = 0.44f,
            grainDensity = 1.10f,
            linkedMaterialId = "wood_sheesham"
        ),
        MaterialFinishSpec(
            id = "pine_natural",
            name = "Natural Knotty Pine",
            subtitle = "Creamy blonde with organic knots",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.PINE_KNOTS,
            baseColorHex = 0xFFE3C796,
            grainDarkHex = 0xFFB0844A,
            grainHighlightHex = 0xFFF2DCB4,
            roughness = 0.74f,
            reflectance = 0.28f,
            grainDensity = 0.90f,
            knotCount = 3,
            linkedMaterialId = "wood_kail"
        ),
        MaterialFinishSpec(
            id = "pine_honey",
            name = "Honey Pine",
            subtitle = "Warm amber aged timber rings",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.PINE_KNOTS,
            baseColorHex = 0xFFD19E5E,
            grainDarkHex = 0xFF945E2A,
            grainHighlightHex = 0xFFE5BA80,
            roughness = 0.70f,
            reflectance = 0.30f,
            grainDensity = 0.95f,
            knotCount = 2,
            linkedMaterialId = "wood_partal"
        ),
        MaterialFinishSpec(
            id = "sheesham_rosewood",
            name = "Sheesham Rosewood",
            subtitle = "Classic contrasting dark & amber streaks",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.ROSEWOOD_STREAKS,
            baseColorHex = 0xFF7D4829,
            grainDarkHex = 0xFF3E1F10,
            grainHighlightHex = 0xFFA4663E,
            roughness = 0.62f,
            reflectance = 0.38f,
            grainDensity = 1.30f,
            linkedMaterialId = "wood_sheesham"
        ),
        MaterialFinishSpec(
            id = "teak_burmese",
            name = "Burmese Teak",
            subtitle = "Oiled golden brown tight grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.STRAIGHT_CEDAR,
            baseColorHex = 0xFF9B6538,
            grainDarkHex = 0xFF5D3719,
            grainHighlightHex = 0xFFB98252,
            roughness = 0.58f,
            reflectance = 0.40f,
            grainDensity = 1.40f,
            linkedMaterialId = "wood_sheesham"
        ),
        MaterialFinishSpec(
            id = "diyar_cedar",
            name = "Diyar Cedar",
            subtitle = "Silky straight fine highland grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.STRAIGHT_CEDAR,
            baseColorHex = 0xFFC59B6D,
            grainDarkHex = 0xFF91673F,
            grainHighlightHex = 0xFFDAB68B,
            roughness = 0.70f,
            reflectance = 0.30f,
            grainDensity = 1.50f,
            linkedMaterialId = "wood_diyar"
        ),
        MaterialFinishSpec(
            id = "maple_hard",
            name = "Hard Maple",
            subtitle = "Pale Nordic creamy satin grain",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.BIRCH_FINE,
            baseColorHex = 0xFFE6D0AE,
            grainDarkHex = 0xFFC2A37B,
            grainHighlightHex = 0xFFF3E4CA,
            roughness = 0.64f,
            reflectance = 0.35f,
            grainDensity = 1.20f,
            linkedMaterialId = "wood_partal"
        ),
        MaterialFinishSpec(
            id = "mahogany_honduran",
            name = "Honduran Mahogany",
            subtitle = "Deep reddish-brown ribbon sheen",
            category = MaterialFinishCategory.NATURAL_WOOD,
            grainPattern = WoodGrainPattern.MAHOGANY_RIBBON,
            baseColorHex = 0xFF7B3323,
            grainDarkHex = 0xFF42170E,
            grainHighlightHex = 0xFF9F4B34,
            roughness = 0.54f,
            reflectance = 0.44f,
            grainDensity = 1.32f,
            linkedMaterialId = "wood_sheesham"
        ),

        // --- SHEET & VENEER ---
        MaterialFinishSpec(
            id = "plywood_birch",
            name = "Birch Plywood",
            subtitle = "Architectural blonde sheet veneer",
            category = MaterialFinishCategory.SHEET_VENEER,
            grainPattern = WoodGrainPattern.BIRCH_FINE,
            baseColorHex = 0xFFD4B58D,
            grainDarkHex = 0xFFAE8C63,
            grainHighlightHex = 0xFFE5CAA4,
            roughness = 0.72f,
            reflectance = 0.28f,
            grainDensity = 1.15f,
            linkedMaterialId = "sheet_plywood_19"
        ),
        MaterialFinishSpec(
            id = "laminate_smoked_oak",
            name = "Smoked Oak Veneer",
            subtitle = "Modern charcoal-brown wood laminate",
            category = MaterialFinishCategory.SHEET_VENEER,
            grainPattern = WoodGrainPattern.OAK_FINE,
            baseColorHex = 0xFF56473B,
            grainDarkHex = 0xFF332820,
            grainHighlightHex = 0xFF6F5E4F,
            roughness = 0.55f,
            reflectance = 0.42f,
            grainDensity = 1.30f,
            linkedMaterialId = "sheet_laminate_19"
        ),
        MaterialFinishSpec(
            id = "laminate_natural_walnut",
            name = "Walnut Laminate",
            subtitle = "Smooth satin engineered walnut",
            category = MaterialFinishCategory.SHEET_VENEER,
            grainPattern = WoodGrainPattern.WALNUT_SWIRL,
            baseColorHex = 0xFF845535,
            grainDarkHex = 0xFF52311B,
            grainHighlightHex = 0xFF9F6E4A,
            roughness = 0.52f,
            reflectance = 0.45f,
            grainDensity = 1.10f,
            linkedMaterialId = "sheet_laminate_19"
        ),
        MaterialFinishSpec(
            id = "mdf_natural",
            name = "Raw Pressed MDF",
            subtitle = "Fine uniform wood-fiber board",
            category = MaterialFinishCategory.SHEET_VENEER,
            grainPattern = WoodGrainPattern.MDF_SPECKLE,
            baseColorHex = 0xFFA87F56,
            grainDarkHex = 0xFF8C6641,
            grainHighlightHex = 0xFFBD956C,
            roughness = 0.84f,
            reflectance = 0.18f,
            grainDensity = 1.0f,
            linkedMaterialId = "sheet_mdf_16"
        ),

        // --- SOLID MATTE FINISHES ---
        MaterialFinishSpec(
            id = "solid_matte_white",
            name = "Chalk White",
            subtitle = "Velvet architectural matte",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFFF4F1EA,
            grainDarkHex = 0xFFE5E0D6,
            grainHighlightHex = 0xFFFAF8F3,
            roughness = 0.86f,
            reflectance = 0.22f,
            linkedMaterialId = "sheet_pvc_16"
        ),
        MaterialFinishSpec(
            id = "solid_matte_cashmere",
            name = "Warm Cashmere",
            subtitle = "Soft greige matte finish",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFFD9CFC1,
            grainDarkHex = 0xFFC8BDB0,
            grainHighlightHex = 0xFFE6DDD1,
            roughness = 0.84f,
            reflectance = 0.24f
        ),
        MaterialFinishSpec(
            id = "solid_matte_sage",
            name = "Sage Olive",
            subtitle = "Muted botanical matte lacquer",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF6B8A75,
            grainDarkHex = 0xFF5A7763,
            grainHighlightHex = 0xFF7B9B86,
            roughness = 0.84f,
            reflectance = 0.24f
        ),
        MaterialFinishSpec(
            id = "solid_matte_slate",
            name = "Slate Grey",
            subtitle = "Cool modern neutral matte",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF64707D,
            grainDarkHex = 0xFF525E6B,
            grainHighlightHex = 0xFF74808D,
            roughness = 0.82f,
            reflectance = 0.26f
        ),
        MaterialFinishSpec(
            id = "solid_matte_navy",
            name = "Midnight Navy",
            subtitle = "Deep coastal blue matte",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF243B55,
            grainDarkHex = 0xFF1A2D42,
            grainHighlightHex = 0xFF304A68,
            roughness = 0.82f,
            reflectance = 0.26f
        ),
        MaterialFinishSpec(
            id = "solid_matte_charcoal",
            name = "Matte Charcoal",
            subtitle = "Anthracite low-sheen finish",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF2D323B,
            grainDarkHex = 0xFF22262E,
            grainHighlightHex = 0xFF393F4A,
            roughness = 0.84f,
            reflectance = 0.24f
        ),
        MaterialFinishSpec(
            id = "solid_matte_terracotta",
            name = "Clay Terracotta",
            subtitle = "Earthy warm architectural matte",
            category = MaterialFinishCategory.SOLID_MATTE,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFFB25B42,
            grainDarkHex = 0xFF994A34,
            grainHighlightHex = 0xFFC56C52,
            roughness = 0.85f,
            reflectance = 0.22f
        ),

        // --- HIGH GLOSS LACQUER / ACRYLIC ---
        MaterialFinishSpec(
            id = "solid_gloss_white",
            name = "Arctic Gloss",
            subtitle = "Mirror-sheen UV acrylic white",
            category = MaterialFinishCategory.HIGH_GLOSS,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFFFAFCFF,
            grainDarkHex = 0xFFECF1F7,
            grainHighlightHex = 0xFFFFFFFF,
            roughness = 0.16f,
            reflectance = 0.82f,
            linkedMaterialId = "sheet_pvc_16"
        ),
        MaterialFinishSpec(
            id = "solid_gloss_champagne",
            name = "Champagne Gloss",
            subtitle = "Polished warm pearl acrylic",
            category = MaterialFinishCategory.HIGH_GLOSS,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFFE6D6BE,
            grainDarkHex = 0xFFD4C2A6,
            grainHighlightHex = 0xFFF3E6D3,
            roughness = 0.18f,
            reflectance = 0.78f
        ),
        MaterialFinishSpec(
            id = "solid_gloss_emerald",
            name = "Forest Gloss",
            subtitle = "High-gloss deep emerald lacquer",
            category = MaterialFinishCategory.HIGH_GLOSS,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF195846,
            grainDarkHex = 0xFF114133,
            grainHighlightHex = 0xFF256D59,
            roughness = 0.18f,
            reflectance = 0.78f
        ),
        MaterialFinishSpec(
            id = "solid_gloss_black",
            name = "Piano Black",
            subtitle = "Ultra-gloss obsidian lacquer",
            category = MaterialFinishCategory.HIGH_GLOSS,
            grainPattern = WoodGrainPattern.SOLID_FLAT,
            baseColorHex = 0xFF1A1D24,
            grainDarkHex = 0xFF101218,
            grainHighlightHex = 0xFF2A2F3A,
            roughness = 0.14f,
            reflectance = 0.86f
        )
    )

    private val byId = allFinishes.associateBy { it.id }

    /**
     * Curated 5 signature natural wood textures for instant 1-tap styling in the 3D canvas:
     * Oak, Walnut, Teak, Maple, and Mahogany.
     */
    val quickWoodFinishes: List<Pair<String, MaterialFinishSpec>> by lazy {
        listOfNotNull(
            byId["oak_white"]?.let { "Oak" to it },
            byId["walnut_american"]?.let { "Walnut" to it },
            byId["teak_burmese"]?.let { "Teak" to it },
            byId["maple_hard"]?.let { "Maple" to it },
            byId["mahogany_honduran"]?.let { "Mahogany" to it }
        )
    }

    fun findById(finishId: String?): MaterialFinishSpec? = finishId?.let { byId[it] }

    fun finishesForCategory(category: MaterialFinishCategory?): List<MaterialFinishSpec> =
        if (category == null) allFinishes else allFinishes.filter { it.category == category }

    /**
     * Infers an appropriate natural wood/sheet texture for parts that haven't had an explicit
     * custom color or finish override applied yet.
     */
    fun defaultFinishForMaterial(materialId: String): MaterialFinishSpec? = when (materialId) {
        "wood_sheesham" -> byId["sheesham_rosewood"]
        "wood_diyar" -> byId["diyar_cedar"]
        "wood_kail" -> byId["pine_natural"]
        "wood_partal" -> byId["pine_honey"]
        "sheet_plywood_19" -> byId["plywood_birch"]
        "sheet_laminate_19" -> byId["laminate_natural_walnut"]
        "sheet_mdf_16", "sheet_mdf_6" -> byId["mdf_natural"]
        "sheet_lasani_16" -> byId["oak_white"]
        "sheet_pvc_16" -> byId["solid_matte_white"]
        else -> null
    }
}
