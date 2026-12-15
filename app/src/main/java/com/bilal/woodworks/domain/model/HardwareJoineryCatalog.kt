package com.bilal.woodworks.domain.model

import kotlin.math.max

data class HardwareCatalogSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: AttachedHardwareCategory,
    val specBadge: String,
    val finishLabel: String,
    val metalColorHex: Long,
    val defaultQtyPerPart: Int,
    val linkedRateId: String,
    val defaultUnitRate: Double,
    val defaultEdge: HardwareAttachmentEdge,
    val insetMm: Double
)

object HardwareJoineryCatalog {

    val allItems: List<HardwareCatalogSpec> = listOf(
        // --- HINGES ---
        HardwareCatalogSpec(
            id = "hinge_soft_full_110",
            name = "Soft-Close Full Overlay",
            subtitle = "110° Hydraulic 35mm European cup",
            category = AttachedHardwareCategory.HINGE,
            specBadge = "110° Full",
            finishLabel = "Nickel Plated",
            metalColorHex = 0xFFC0C7D0,
            defaultQtyPerPart = 2,
            linkedRateId = "hw_hinge",
            defaultUnitRate = 220.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 22.0
        ),
        HardwareCatalogSpec(
            id = "hinge_soft_half_110",
            name = "Soft-Close Half Overlay",
            subtitle = "Shared center partition 35mm cup",
            category = AttachedHardwareCategory.HINGE,
            specBadge = "110° Half",
            finishLabel = "Brushed Nickel",
            metalColorHex = 0xFFB5BDC6,
            defaultQtyPerPart = 2,
            linkedRateId = "hw_hinge",
            defaultUnitRate = 220.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 22.0
        ),
        HardwareCatalogSpec(
            id = "hinge_inset_110",
            name = "Flush Inset Concealed",
            subtitle = "Internal flush-door damped arm",
            category = AttachedHardwareCategory.HINGE,
            specBadge = "110° Inset",
            finishLabel = "Satin Steel",
            metalColorHex = 0xFF9EA6B0,
            defaultQtyPerPart = 2,
            linkedRateId = "hw_hinge_inset",
            defaultUnitRate = 260.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 22.0
        ),
        HardwareCatalogSpec(
            id = "hinge_corner_165",
            name = "Wide-Angle 165° Hinge",
            subtitle = "Corner cabinet & bi-fold heavy arm",
            category = AttachedHardwareCategory.HINGE,
            specBadge = "165° Wide",
            finishLabel = "Dark Nickel",
            metalColorHex = 0xFF646D78,
            defaultQtyPerPart = 3,
            linkedRateId = "hw_hinge_wide",
            defaultUnitRate = 550.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 24.0
        ),
        HardwareCatalogSpec(
            id = "hinge_butt_brass",
            name = "Heavy Brass Butt Hinge",
            subtitle = "4-inch mortised solid timber leaf",
            category = AttachedHardwareCategory.HINGE,
            specBadge = "4\" Brass",
            finishLabel = "Antique Brass",
            metalColorHex = 0xFFD4A843,
            defaultQtyPerPart = 3,
            linkedRateId = "hw_door_hinge",
            defaultUnitRate = 450.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 12.0
        ),

        // --- DRAWER SLIDES ---
        HardwareCatalogSpec(
            id = "slide_telescopic_450",
            name = "Telescopic 18\" Slide Pair",
            subtitle = "45kg full-extension ball bearing",
            category = AttachedHardwareCategory.DRAWER_SLIDE,
            specBadge = "18\" / 450mm",
            finishLabel = "Zinc Steel",
            metalColorHex = 0xFFAAB2BD,
            defaultQtyPerPart = 1,
            linkedRateId = "hw_channel",
            defaultUnitRate = 850.0,
            defaultEdge = HardwareAttachmentEdge.BOTH_SIDES,
            insetMm = 0.0
        ),
        HardwareCatalogSpec(
            id = "slide_undermount_soft",
            name = "Soft-Close Undermount",
            subtitle = "Concealed synchronized 18\" runner",
            category = AttachedHardwareCategory.DRAWER_SLIDE,
            specBadge = "Soft-Close",
            finishLabel = "Galvanized",
            metalColorHex = 0xFF8C96A3,
            defaultQtyPerPart = 1,
            linkedRateId = "hw_slide_undermount",
            defaultUnitRate = 2400.0,
            defaultEdge = HardwareAttachmentEdge.BOTTOM_EDGE,
            insetMm = 14.0
        ),
        HardwareCatalogSpec(
            id = "slide_heavy_500",
            name = "Heavy-Duty 20\" Channel",
            subtitle = "68kg pantry & deep tool drawer pair",
            category = AttachedHardwareCategory.DRAWER_SLIDE,
            specBadge = "20\" Heavy",
            finishLabel = "Black Anodized",
            metalColorHex = 0xFF2D333E,
            defaultQtyPerPart = 1,
            linkedRateId = "hw_slide_heavy",
            defaultUnitRate = 1650.0,
            defaultEdge = HardwareAttachmentEdge.BOTH_SIDES,
            insetMm = 0.0
        ),
        HardwareCatalogSpec(
            id = "slide_roller_400",
            name = "Bottom Epoxy Roller 16\"",
            subtitle = "Economy white powder-coat pair",
            category = AttachedHardwareCategory.DRAWER_SLIDE,
            specBadge = "16\" Roller",
            finishLabel = "White Epoxy",
            metalColorHex = 0xFFE2E8F0,
            defaultQtyPerPart = 1,
            linkedRateId = "hw_slide_roller",
            defaultUnitRate = 480.0,
            defaultEdge = HardwareAttachmentEdge.BOTH_SIDES,
            insetMm = 0.0
        ),

        // --- CAM LOCKS & JOINERY ---
        HardwareCatalogSpec(
            id = "cam_minifix_15",
            name = "15mm Minifix Cam & Dowel",
            subtitle = "Concealed knock-down carcass joint",
            category = AttachedHardwareCategory.CAM_LOCK,
            specBadge = "Ø15mm Cam",
            finishLabel = "Zinc Alloy",
            metalColorHex = 0xFFB8BEC6,
            defaultQtyPerPart = 2,
            linkedRateId = "hw_cam_lock",
            defaultUnitRate = 110.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 34.0
        ),
        HardwareCatalogSpec(
            id = "cam_heavy_18",
            name = "Heavy 18mm Cam & Bolt",
            subtitle = "Reinforced frame & wardrobe lock",
            category = AttachedHardwareCategory.CAM_LOCK,
            specBadge = "Ø18mm Heavy",
            finishLabel = "Steel + Zinc",
            metalColorHex = 0xFF7D8590,
            defaultQtyPerPart = 3,
            linkedRateId = "hw_cam_heavy",
            defaultUnitRate = 165.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 34.0
        ),
        HardwareCatalogSpec(
            id = "cam_rafix_flush",
            name = "Concealed Rafix Shelf Lock",
            subtitle = "One-piece drop-on housing connector",
            category = AttachedHardwareCategory.CAM_LOCK,
            specBadge = "Rafix 20mm",
            finishLabel = "Nickel Matte",
            metalColorHex = 0xFFC4CCD4,
            defaultQtyPerPart = 4,
            linkedRateId = "hw_cam_rafix",
            defaultUnitRate = 140.0,
            defaultEdge = HardwareAttachmentEdge.BOTH_SIDES,
            insetMm = 28.0
        ),
        HardwareCatalogSpec(
            id = "cam_dowel_pin",
            name = "Brass Cam & Dowel Set",
            subtitle = "Anti-twist pin + cam barrel fastener",
            category = AttachedHardwareCategory.CAM_LOCK,
            specBadge = "Pin + Cam",
            finishLabel = "Brass Finish",
            metalColorHex = 0xFFC89B3C,
            defaultQtyPerPart = 2,
            linkedRateId = "hw_cam_brass",
            defaultUnitRate = 130.0,
            defaultEdge = HardwareAttachmentEdge.AUTO_SMART,
            insetMm = 32.0
        )
    )

    private val byId = allItems.associateBy { it.id }

    fun findById(id: String?): HardwareCatalogSpec? = id?.let { byId[it] }

    fun defaultRateForHardwareItemId(hardwareItemId: String): Double? {
        if (!hardwareItemId.startsWith("hw_attached_")) return null
        val catalogId = hardwareItemId.removePrefix("hw_attached_")
        return findById(catalogId)?.defaultUnitRate
    }

    fun edgeDisplayLabel(edge: HardwareAttachmentEdge): String = when (edge) {
        HardwareAttachmentEdge.AUTO_SMART -> "Auto"
        HardwareAttachmentEdge.LEFT_EDGE -> "Left"
        HardwareAttachmentEdge.RIGHT_EDGE -> "Right"
        HardwareAttachmentEdge.BOTH_SIDES -> "L+R Pair"
        HardwareAttachmentEdge.TOP_EDGE -> "Top"
        HardwareAttachmentEdge.BOTTOM_EDGE -> "Bottom"
    }

    fun itemsForCategory(category: AttachedHardwareCategory?): List<HardwareCatalogSpec> =
        if (category == null) allItems else allItems.filter { it.category == category }

    fun recommendedQuantity(spec: HardwareCatalogSpec, part: WoodPart): Int {
        val majorSpan = max(part.lengthMm, part.widthMm)
        return when (spec.category) {
            AttachedHardwareCategory.HINGE -> when {
                majorSpan >= 1800.0 -> 4
                majorSpan >= 1200.0 -> 3
                else -> spec.defaultQtyPerPart.coerceAtLeast(2)
            }
            AttachedHardwareCategory.DRAWER_SLIDE -> {
                if (part.role == PartRole.SIDE || part.role == PartRole.PARTITION) 2 else 1
            }
            AttachedHardwareCategory.CAM_LOCK -> when {
                majorSpan >= 1500.0 -> 4
                majorSpan >= 750.0 -> 3
                else -> spec.defaultQtyPerPart.coerceAtLeast(2)
            }
        }
    }

    fun resolveEffectiveEdge(
        part: WoodPart,
        requestedEdge: HardwareAttachmentEdge,
        category: AttachedHardwareCategory
    ): HardwareAttachmentEdge {
        if (requestedEdge != HardwareAttachmentEdge.AUTO_SMART) return requestedEdge
        return when (category) {
            AttachedHardwareCategory.HINGE -> {
                if (part.openHingeLeft) HardwareAttachmentEdge.LEFT_EDGE
                else HardwareAttachmentEdge.RIGHT_EDGE
            }
            AttachedHardwareCategory.DRAWER_SLIDE -> {
                if (part.role == PartRole.DRAWER_BOTTOM) HardwareAttachmentEdge.BOTTOM_EDGE
                else HardwareAttachmentEdge.BOTH_SIDES
            }
            AttachedHardwareCategory.CAM_LOCK -> when (part.role) {
                PartRole.TOP,
                PartRole.BOTTOM,
                PartRole.SHELF,
                PartRole.COUNTERTOP,
                PartRole.APRON_RAIL,
                PartRole.STRETCHER_RAIL -> HardwareAttachmentEdge.BOTH_SIDES
                PartRole.SIDE,
                PartRole.PARTITION -> HardwareAttachmentEdge.TOP_EDGE
                else -> HardwareAttachmentEdge.BOTH_SIDES
            }
        }
    }

    fun suggestedCategoryForPart(part: WoodPart?): AttachedHardwareCategory? {
        if (part == null) return null
        return when (part.role) {
            PartRole.DOOR,
            PartRole.DOOR_STILE,
            PartRole.WINDOW_SHUTTER -> AttachedHardwareCategory.HINGE
            PartRole.DRAWER_FRONT,
            PartRole.DRAWER_SIDE,
            PartRole.DRAWER_BACK,
            PartRole.DRAWER_BOTTOM -> AttachedHardwareCategory.DRAWER_SLIDE
            PartRole.SIDE,
            PartRole.TOP,
            PartRole.BOTTOM,
            PartRole.SHELF,
            PartRole.PARTITION,
            PartRole.COUNTERTOP,
            PartRole.BACK -> AttachedHardwareCategory.CAM_LOCK
            else -> null
        }
    }
}
