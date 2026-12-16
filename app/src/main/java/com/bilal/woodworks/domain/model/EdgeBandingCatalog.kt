package com.bilal.woodworks.domain.model

import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.units.UnitConverter

enum class EdgeStripType {
    PVC,
    WOOD_VENEER
}

data class EdgeBandingCatalogSpec(
    val id: String,
    val name: String,
    val shortName: String,
    val stripType: EdgeStripType,
    val thicknessMm: Double,
    val widthMm: Double = 22.0,
    val colorHex: Long,
    val defaultRatePerMeter: Double,
    val defaultRatePerRft: Double
)

object EdgeBandingCatalog {

    val PVC_THICKNESS_OPTIONS_MM: List<Double> = listOf(0.5, 1.0, 2.0)

    val allItems: List<EdgeBandingCatalogSpec> = listOf(
        EdgeBandingCatalogSpec(
            id = "edge_pvc_05mm",
            name = "PVC 0.5mm (Slim Tape)",
            shortName = "PVC 0.5mm",
            stripType = EdgeStripType.PVC,
            thicknessMm = 0.5,
            colorHex = 0xFFAA7B51,
            defaultRatePerMeter = 38.0,
            defaultRatePerRft = 11.58
        ),
        EdgeBandingCatalogSpec(
            id = "edge_pvc_1mm",
            name = "PVC 1mm (Medium Tape)",
            shortName = "PVC 1mm",
            stripType = EdgeStripType.PVC,
            thicknessMm = 1.0,
            colorHex = 0xFF8E5E36,
            defaultRatePerMeter = 52.0,
            defaultRatePerRft = 15.85
        ),
        EdgeBandingCatalogSpec(
            id = "edge_pvc_2mm",
            name = "PVC 2mm (Warm Wood)",
            shortName = "PVC 2mm",
            stripType = EdgeStripType.PVC,
            thicknessMm = 2.0,
            colorHex = 0xFF7A4A25,
            defaultRatePerMeter = 72.18,
            defaultRatePerRft = 22.0
        ),
        EdgeBandingCatalogSpec(
            id = "edge_pvc_08mm",
            name = "PVC 0.8mm (Slim Tape)",
            shortName = "PVC 0.8mm",
            stripType = EdgeStripType.PVC,
            thicknessMm = 0.8,
            colorHex = 0xFF9C6B3F,
            defaultRatePerMeter = 46.0,
            defaultRatePerRft = 14.0
        ),
        EdgeBandingCatalogSpec(
            id = "edge_pvc_white",
            name = "PVC 2mm (Matte White)",
            shortName = "PVC White",
            stripType = EdgeStripType.PVC,
            thicknessMm = 2.0,
            colorHex = 0xFFF1F5F9,
            defaultRatePerMeter = 75.0,
            defaultRatePerRft = 22.86
        ),
        EdgeBandingCatalogSpec(
            id = "edge_pvc_black",
            name = "PVC 2mm (Charcoal Black)",
            shortName = "PVC Black",
            stripType = EdgeStripType.PVC,
            thicknessMm = 2.0,
            colorHex = 0xFF262A30,
            defaultRatePerMeter = 78.0,
            defaultRatePerRft = 23.77
        ),
        EdgeBandingCatalogSpec(
            id = "edge_veneer_oak",
            name = "Natural Oak Wood Veneer",
            shortName = "Oak Veneer",
            stripType = EdgeStripType.WOOD_VENEER,
            thicknessMm = 0.6,
            colorHex = 0xFFC89B62,
            defaultRatePerMeter = 115.0,
            defaultRatePerRft = 35.05
        ),
        EdgeBandingCatalogSpec(
            id = "edge_veneer_walnut",
            name = "Dark Walnut Wood Veneer",
            shortName = "Walnut Veneer",
            stripType = EdgeStripType.WOOD_VENEER,
            thicknessMm = 0.6,
            colorHex = 0xFF5D3A24,
            defaultRatePerMeter = 130.0,
            defaultRatePerRft = 39.62
        ),
        EdgeBandingCatalogSpec(
            id = "edge_veneer_sheesham",
            name = "Sheesham Wood Veneer 1.5mm",
            shortName = "Sheesham Veneer",
            stripType = EdgeStripType.WOOD_VENEER,
            thicknessMm = 1.5,
            colorHex = 0xFF8B4C29,
            defaultRatePerMeter = 150.0,
            defaultRatePerRft = 45.72
        )
    )

    private val byId = allItems.associateBy { it.id }

    fun findById(id: String?): EdgeBandingCatalogSpec? = id?.let { byId[it] }

    fun itemsForStripType(type: EdgeStripType?): List<EdgeBandingCatalogSpec> =
        if (type == null) allItems else allItems.filter { it.stripType == type }

    fun stripTypeLabel(type: EdgeStripType): String = when (type) {
        EdgeStripType.PVC -> "PVC"
        EdgeStripType.WOOD_VENEER -> "Wood Veneer"
    }

    fun formatThicknessLabel(thicknessMm: Double): String {
        val rounded = kotlin.math.round(thicknessMm * 10.0) / 10.0
        return if (kotlin.math.abs(rounded - rounded.toInt()) < 0.05) {
            "${rounded.toInt()}mm"
        } else {
            "${rounded}mm"
        }
    }

    fun resolvedThicknessMm(
        spec: EdgeBandingSpec,
        rates: Map<String, MaterialRateInfo> = emptyMap()
    ): Double {
        spec.bandThicknessMm?.let { if (it > 0.0) return it }
        val bandId = spec.bandMaterialId.ifBlank { "edge_pvc_2mm" }
        return findById(bandId)?.thicknessMm
            ?: rates[bandId]?.defaultThicknessMm?.takeIf { it > 0.0 }
            ?: 2.0
    }

    fun pvcBandIdForThickness(thicknessMm: Double): String = when {
        thicknessMm <= 0.65 -> "edge_pvc_05mm"
        thicknessMm <= 1.5 -> "edge_pvc_1mm"
        else -> "edge_pvc_2mm"
    }

    fun applyPvcThickness(
        current: EdgeBandingSpec,
        thicknessMm: Double,
        enableDefaultSidesIfNone: Boolean = false
    ): EdgeBandingSpec {
        val curId = current.bandMaterialId.ifBlank { "edge_pvc_2mm" }
        val targetId = if (curId == "edge_pvc_white" || curId == "edge_pvc_black") {
            curId
        } else {
            pvcBandIdForThickness(thicknessMm)
        }
        val activateSides = enableDefaultSidesIfNone && !current.hasAnyEdge()
        return current.copy(
            top = if (activateSides) true else current.top,
            bottom = if (activateSides) true else current.bottom,
            bandMaterialId = targetId,
            bandThicknessMm = thicknessMm
        )
    }

    fun inferStripType(bandMaterialId: String, materialName: String = ""): EdgeStripType {
        findById(bandMaterialId)?.let { return it.stripType }
        val lower = "$bandMaterialId $materialName".lowercase()
        return if ("veneer" in lower || "wood" in lower || "oak" in lower || "walnut" in lower || "teak" in lower) {
            EdgeStripType.WOOD_VENEER
        } else {
            EdgeStripType.PVC
        }
    }

    private fun thicknessRateTier(thicknessMm: Double): Double = when {
        thicknessMm <= 0.65 -> 0.55
        thicknessMm <= 1.5 -> 0.75
        else -> 1.0
    }

    fun effectiveRatePerMeter(
        bandMaterialId: String,
        rates: Map<String, MaterialRateInfo>,
        targetThicknessMm: Double? = null
    ): Double {
        val rateInfo = rates[bandMaterialId]
        val catalogSpec = findById(bandMaterialId)
        val baseThickness = catalogSpec?.thicknessMm
            ?: rateInfo?.defaultThicknessMm?.takeIf { it > 0.0 }
            ?: 2.0
        val baseRate = when {
            rateInfo != null && rateInfo.rate > 0.0 -> {
                val u = rateInfo.unit.trim().uppercase()
                if (u == "M" || u == "METER" || u == "METERS" || u == "LM") {
                    rateInfo.rate
                } else {
                    // Convert per-RFT rate cleanly to per-linear-meter (1 m = 1000 / 304.8 ft)
                    rateInfo.rate * (1000.0 / UnitConverter.MM_PER_FOOT)
                }
            }
            catalogSpec != null -> catalogSpec.defaultRatePerMeter
            else -> {
                val fallbackPvc = rates["edge_pvc_2mm"]
                if (fallbackPvc != null && fallbackPvc.rate > 0.0) {
                    val u = fallbackPvc.unit.trim().uppercase()
                    if (u == "M" || u == "METER" || u == "METERS" || u == "LM") {
                        fallbackPvc.rate
                    } else {
                        fallbackPvc.rate * (1000.0 / UnitConverter.MM_PER_FOOT)
                    }
                } else {
                    findById("edge_pvc_2mm")?.defaultRatePerMeter ?: allItems.first().defaultRatePerMeter
                }
            }
        }
        return if (targetThicknessMm != null && targetThicknessMm > 0.0 && kotlin.math.abs(targetThicknessMm - baseThickness) > 0.08) {
            val scale = thicknessRateTier(targetThicknessMm) / thicknessRateTier(baseThickness)
            baseRate * scale
        } else {
            baseRate
        }
    }

    fun materialDisplayName(
        bandMaterialId: String,
        rates: Map<String, MaterialRateInfo>
    ): String = rates[bandMaterialId]?.name
        ?: findById(bandMaterialId)?.name
        ?: bandMaterialId

    fun supportsEdgeBanding(part: WoodPart): Boolean {
        if (part.materialCategory == MaterialCategory.EDGE_BANDING) return false
        if (part.materialCategory == MaterialCategory.HARDWARE) return false
        if (part.materialCategory == MaterialCategory.GLASS || part.materialCategory == MaterialCategory.MIRROR || part.materialCategory == MaterialCategory.JALI) return false
        return part.materialCategory == MaterialCategory.SHEET || part.role in setOf(
            PartRole.SIDE,
            PartRole.TOP,
            PartRole.BOTTOM,
            PartRole.BACK,
            PartRole.PLINTH,
            PartRole.PARTITION,
            PartRole.SHELF,
            PartRole.DOOR,
            PartRole.DRAWER_FRONT,
            PartRole.DRAWER_SIDE,
            PartRole.DRAWER_BACK,
            PartRole.DRAWER_BOTTOM,
            PartRole.TABLE_TOP,
            PartRole.HEADBOARD,
            PartRole.FOOTBOARD,
            PartRole.COUNTERTOP,
            PartRole.CUSTOM
        )
    }
}
