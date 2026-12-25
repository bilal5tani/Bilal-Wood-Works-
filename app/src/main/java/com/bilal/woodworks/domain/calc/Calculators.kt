package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.units.UnitConverter

data class MaterialRateInfo(
    val id: String,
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

data class SolidWoodLineItem(
    val materialId: String,
    val materialName: String,
    val netCft: Double,
    val wastagePercent: Double,
    val billableCft: Double,
    val ratePerCft: Double,
    val cost: Double
)

data class SheetLineItem(
    val materialId: String,
    val materialName: String,
    val thicknessMm: Double,
    val sheetsRequired: Int,
    val leftoverSqFt: Double,
    val ratePerSheet: Double,
    val cost: Double
)

data class HardwareLineItem(
    val item: HardwareItem,
    val unitRate: Double,
    val cost: Double
)

data class TrimLineItem(
    val materialId: String,
    val materialName: String,
    val netRft: Double,
    val wastagePercent: Double,
    val billableRft: Double,
    val ratePerRft: Double,
    val cost: Double
)

data class EdgeBandingLineItem(
    val bandMaterialId: String,
    val materialName: String,
    val stripType: EdgeStripType,
    val thicknessMm: Double,
    val totalMm: Double,
    val linearMeters: Double,
    val runningFeet: Double,
    val ratePerMeter: Double,
    val ratePerRft: Double,
    val cost: Double
)

data class CostBreakdown(
    val solidWoodLines: List<SolidWoodLineItem>,
    val sheetLines: List<SheetLineItem>,
    val trimLines: List<TrimLineItem> = emptyList(),
    val edgeBandingLines: List<EdgeBandingLineItem> = emptyList(),
    val edgeBandingMeters: Double = 0.0,
    val edgeBandingRft: Double,
    val edgeBandingRate: Double,
    val edgeBandingCost: Double,
    val hardwareLines: List<HardwareLineItem>,
    val hardwareTotalCost: Double,
    val finishingSqFt: Double,
    val finishingRatePerSqFt: Double,
    val finishingCost: Double,
    val totalAreaSqFt: Double,
    val labourCost: Double,
    val transportCharge: Double,
    val otherCharges: Double,
    val baseSubtotal: Double,
    val profitPercent: Double,
    val profitAmount: Double,
    val discountAmount: Double,
    val finalTotal: Double,
    val missingRateNames: List<String> = emptyList()
)

object SolidWoodCalculator {

    /**
     * Exact CFT formula: length(in) * width(in) * thickness(in) / 1728.0 * quantity
     */
    fun calculatePartCft(
        lengthMm: Double,
        widthMm: Double,
        thicknessMm: Double,
        quantity: Int
    ): Double {
        val lIn = UnitConverter.mmToInches(lengthMm)
        val wIn = UnitConverter.mmToInches(widthMm)
        val tIn = UnitConverter.mmToInches(thicknessMm)
        return (lIn * wIn * tIn / 1728.0) * quantity
    }

    fun summarizeSolidWood(
        parts: List<WoodPart>,
        rates: Map<String, MaterialRateInfo>,
        wastageOverrides: Map<String, Double>
    ): List<SolidWoodLineItem> {
        return parts
            .filter { it.materialCategory == MaterialCategory.SOLID_WOOD }
            .groupBy { it.materialId }
            .map { (matId, matParts) ->
                val rateInfo = rates[matId]
                val netCft = matParts.sumOf {
                    calculatePartCft(it.lengthMm, it.widthMm, it.thicknessMm, it.quantity)
                }
                val wastage = wastageOverrides[matId] ?: rateInfo?.wastagePercent ?: 12.0
                val billable = netCft * (1.0 + wastage / 100.0)
                val unitRate = rateInfo?.rate ?: 0.0
                SolidWoodLineItem(
                    materialId = matId,
                    materialName = rateInfo?.name ?: matId,
                    netCft = netCft,
                    wastagePercent = wastage,
                    billableCft = billable,
                    ratePerCft = unitRate,
                    cost = billable * unitRate
                )
            }
    }
}

object EdgeBandingCalculator {
    private fun bandedParts(parts: List<WoodPart>): List<WoodPart> = parts.filter {
        it.materialCategory != MaterialCategory.EDGE_BANDING &&
            (it.materialCategory == MaterialCategory.SHEET || it.edgeBanding.hasAnyEdge())
    }

    fun calculateTotalMm(parts: List<WoodPart>): Double = bandedParts(parts).sumOf { part ->
        part.edgeBanding.bandedLengthMm(part.lengthMm, part.widthMm) * part.quantity
    }

    fun calculateTotalMeters(parts: List<WoodPart>): Double =
        UnitConverter.mmToMeters(calculateTotalMm(parts))

    fun calculateTotalRft(parts: List<WoodPart>): Double =
        UnitConverter.mmToRunningFeet(calculateTotalMm(parts))

    fun summarizeEdgeBanding(
        parts: List<WoodPart>,
        rates: Map<String, MaterialRateInfo>
    ): List<EdgeBandingLineItem> {
        return bandedParts(parts)
            .mapNotNull { part ->
                val mm = part.edgeBanding.bandedLengthMm(part.lengthMm, part.widthMm) * part.quantity
                if (mm <= 0.0) {
                    null
                } else {
                    val bandMatId = part.edgeBanding.bandMaterialId.ifBlank { "edge_pvc_2mm" }
                    val thicknessKey = (kotlin.math.round(EdgeBandingCatalog.resolvedThicknessMm(part.edgeBanding, rates) * 10.0) / 10.0)
                    (bandMatId to thicknessKey) to mm
                }
            }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .map { (key, lengthsMm) ->
                val (bandMatId, thicknessMm) = key
                val totalMm = lengthsMm.sum()
                val meters = UnitConverter.mmToMeters(totalMm)
                val rft = UnitConverter.mmToRunningFeet(totalMm)
                val ratePerMeter = EdgeBandingCatalog.effectiveRatePerMeter(bandMatId, rates, thicknessMm)
                val ratePerRft = ratePerMeter * (UnitConverter.MM_PER_FOOT / 1000.0)
                val baseName = EdgeBandingCatalog.materialDisplayName(bandMatId, rates)
                val stripType = EdgeBandingCatalog.inferStripType(bandMatId, baseName)
                val thickTag = EdgeBandingCatalog.formatThicknessLabel(thicknessMm)
                val materialName = if (thickTag in baseName || "${thicknessMm}mm" in baseName) {
                    baseName
                } else {
                    "$baseName ($thickTag)"
                }
                EdgeBandingLineItem(
                    bandMaterialId = bandMatId,
                    materialName = materialName,
                    stripType = stripType,
                    thicknessMm = thicknessMm,
                    totalMm = totalMm,
                    linearMeters = meters,
                    runningFeet = rft,
                    ratePerMeter = ratePerMeter,
                    ratePerRft = ratePerRft,
                    cost = meters * ratePerMeter
                )
            }
            .sortedByDescending { it.linearMeters }
    }
}

object FinishingCalculator {
    fun calculateFinishingSqFt(parts: List<WoodPart>, multiplier: Double = 1.0): Double {
        val exposedSqMm = parts
            .filter {
                it.materialCategory == MaterialCategory.SOLID_WOOD ||
                    it.materialCategory == MaterialCategory.SHEET
            }
            .sumOf { part ->
                val faceFactor = when (part.role) {
                    PartRole.BACK, PartRole.DRAWER_SIDE, PartRole.DRAWER_BOTTOM -> 0.5
                    PartRole.DOOR, PartRole.TABLE_TOP, PartRole.DOOR_PANEL, PartRole.DOOR_STILE, PartRole.DOOR_RAIL -> 2.0
                    else -> 1.25
                }
                part.areaSqMm * faceFactor
            }
        return UnitConverter.mmToSqFt(exposedSqMm) * multiplier
    }
}

object HardwareCalculator {

    fun calculateHardware(
        spec: ProductSpec,
        parts: List<WoodPart>,
        existingOverrides: List<HardwareItem> = emptyList(),
        hardwareAttachments: List<PartHardwareAttachment> = emptyList(),
        choolJointAssignments: List<ChoolJointAssignment> = emptyList(),
        detectedJoints: List<FrameChoolJoint>? = null
    ): List<HardwareItem> {
        val overrideMap = existingOverrides.filter { it.isOverridden }.associateBy { it.id }
        val autoItems = mutableListOf<HardwareItem>()

        val partIds = parts.mapTo(HashSet()) { it.id }
        val validAttachments = hardwareAttachments.filter { it.partId in partIds && it.quantity > 0 }
        val hingeAttachedPartIds = validAttachments
            .filter { it.category == AttachedHardwareCategory.HINGE }
            .mapTo(HashSet()) { it.partId }
        val slideAttachedPartIds = validAttachments
            .filter { it.category == AttachedHardwareCategory.DRAWER_SLIDE }
            .mapTo(HashSet()) { it.partId }
        val handleAttachedPartIds = validAttachments
            .filter { it.category == AttachedHardwareCategory.HANDLE || it.category == AttachedHardwareCategory.KNOB }
            .mapTo(HashSet()) { it.partId }
        val explicitHingeCount = validAttachments
            .filter { it.category == AttachedHardwareCategory.HINGE }
            .sumOf { it.quantity }
        val explicitSlideCount = validAttachments
            .filter { it.category == AttachedHardwareCategory.DRAWER_SLIDE }
            .sumOf { it.quantity }
        val explicitHandleCount = validAttachments
            .filter { it.category == AttachedHardwareCategory.HANDLE || it.category == AttachedHardwareCategory.KNOB }
            .sumOf { it.quantity }
        val nonFrontSlideCount = validAttachments
            .filter {
                it.category == AttachedHardwareCategory.DRAWER_SLIDE &&
                    parts.firstOrNull { p -> p.id == it.partId }?.role != PartRole.DRAWER_FRONT
            }
            .sumOf { it.quantity }

        when (spec) {
            is ProductSpec.AlmariSpec -> {
                var totalHinges = 0
                var totalHandles = 0
                var totalLocks = 0
                var totalChannels = 0
                var totalRods = 0

                parts.filter { it.role == PartRole.DOOR && !it.isSlidingDoor }.forEach { door ->
                    if (door.id !in hingeAttachedPartIds) {
                        val hingesPerDoor = when {
                            door.lengthMm >= 1800.0 -> 4
                            door.lengthMm >= 1200.0 -> 3
                            else -> 2
                        }
                        totalHinges += hingesPerDoor * door.quantity
                    }
                    if (door.id !in handleAttachedPartIds) totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                parts.filter { it.role == PartRole.DOOR && it.isSlidingDoor }.forEach { door ->
                    if (door.id !in handleAttachedPartIds) totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                val allDrawerFronts = parts.filter { it.role == PartRole.DRAWER_FRONT }
                val uncoveredDrawerFronts = allDrawerFronts
                    .filter { it.id !in slideAttachedPartIds }
                    .sumOf { it.quantity }
                totalChannels += (uncoveredDrawerFronts - nonFrontSlideCount).coerceAtLeast(0)
                totalHandles += allDrawerFronts.filter { it.id !in handleAttachedPartIds }.sumOf { it.quantity }
                totalRods += parts.count { it.role == PartRole.ROD }

                if (totalHinges > 0) autoItems += HardwareItem("hw_hinges", "hw_hinge", "Cabinet Hinges", HardwareType.HINGE, totalHinges)
                if (totalChannels > 0) autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, totalChannels)
                if (totalHandles > 0) autoItems += HardwareItem("hw_handles", "hw_handle", "Handles", HardwareType.HANDLE, totalHandles)
                if (totalLocks > 0) autoItems += HardwareItem("hw_locks", "hw_lock", "Cupboard Locks", HardwareType.LOCK, totalLocks)
                if (totalRods > 0) autoItems += HardwareItem("hw_rods", "hw_hanger_rod", "Hanger Rods", HardwareType.HANGER_ROD, totalRods)
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Fittings Pack", HardwareType.SCREW_PACK, (parts.size / 6).coerceAtLeast(1))
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Nails", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.TableSpec -> {
                if (spec.drawersCount > 0) {
                    val remainingChannels = (spec.drawersCount - explicitSlideCount).coerceAtLeast(0)
                    if (remainingChannels > 0) {
                        autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, remainingChannels)
                    }
                    val remainingHandles = (spec.drawersCount - explicitHandleCount).coerceAtLeast(0)
                    if (remainingHandles > 0) {
                        autoItems += HardwareItem("hw_handles", "hw_handle", "Drawer Handles", HardwareType.HANDLE, remainingHandles)
                    }
                }
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Corner Brackets", HardwareType.SCREW_PACK, 1)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Dowels", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.DoorChowkhatSpec -> {
                val leafCount = if (spec.leafType == DoorLeafType.DOUBLE) 2 else 1
                val hingesPerLeaf = if (spec.overallHeightMm >= 2000.0) 4 else 3
                val remainingHinges = ((hingesPerLeaf * leafCount) - explicitHingeCount).coerceAtLeast(0)
                if (remainingHinges > 0) {
                    autoItems += HardwareItem("hw_hinges", "hw_door_hinge", "Heavy Door Hinges", HardwareType.HINGE, remainingHinges)
                }
                autoItems += HardwareItem("hw_locks", "hw_mortise_lock", "Mortise Door Lock & Handle", HardwareType.LOCK, 1)
                autoItems += HardwareItem("hw_holdfast", "hw_holdfast", "Chowkhat Holdfasts", HardwareType.HOLDFAST, 6)
                autoItems += HardwareItem("hw_screws", "hw_screws", "Wood Screws & Nails", HardwareType.SCREW_PACK, 1)
            }

            is ProductSpec.ChairSpec, is ProductSpec.StoolSpec -> {
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Corner Blocks", HardwareType.SCREW_PACK, 1)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Dowels", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.BedSpec -> {
                if (spec.storageDrawersCount > 0) {
                    val remainingChannels = (spec.storageDrawersCount - explicitSlideCount).coerceAtLeast(0)
                    if (remainingChannels > 0) {
                        autoItems += HardwareItem("hw_channels", "hw_channel", "Heavy Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, remainingChannels)
                    }
                    val remainingHandles = (spec.storageDrawersCount - explicitHandleCount).coerceAtLeast(0)
                    if (remainingHandles > 0) {
                        autoItems += HardwareItem("hw_handles", "hw_handle", "Drawer Handles", HardwareType.HANDLE, remainingHandles)
                    }
                }
                autoItems += HardwareItem("hw_screws", "hw_screws", "Bed Bolts & Brackets", HardwareType.SCREW_PACK, 2)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Nails", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.WindowFrameSpec -> {
                val panes = spec.paneWidthsMm.size.coerceAtLeast(1)
                val hingesCount = panes * ((if (spec.hasGlass) 2 else 0) + (if (spec.hasJali) 2 else 0))
                val remainingHinges = (hingesCount - explicitHingeCount).coerceAtLeast(0)
                if (remainingHinges > 0) autoItems += HardwareItem("hw_hinges", "hw_door_hinge", "Window Hinges", HardwareType.HINGE, remainingHinges)
                val remainingHandles = (panes * 2 - explicitHandleCount).coerceAtLeast(0)
                if (remainingHandles > 0) {
                    autoItems += HardwareItem("hw_handles", "hw_handle", "Window Handles & Latches", HardwareType.HANDLE, remainingHandles)
                }
                autoItems += HardwareItem("hw_holdfast", "hw_holdfast", "Window Holdfasts", HardwareType.HOLDFAST, 6)
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Nails Pack", HardwareType.SCREW_PACK, 1)
            }

            is ProductSpec.KitchenCabinetSpec -> {
                val totalDoors = spec.units.sumOf { if (it.hasDoors) it.doorCount else 0 }
                val totalDrawers = spec.units.sumOf { it.drawersCount }
                val remainingHinges = ((totalDoors * 2) - explicitHingeCount).coerceAtLeast(0)
                val remainingChannels = (totalDrawers - explicitSlideCount).coerceAtLeast(0)
                if (remainingHinges > 0) autoItems += HardwareItem("hw_hinges", "hw_hinge", "Hydraulic Hinges", HardwareType.HINGE, remainingHinges)
                if (remainingChannels > 0) autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, remainingChannels)
                val handles = (totalDoors + totalDrawers - explicitHandleCount).coerceAtLeast(0)
                if (handles > 0) autoItems += HardwareItem("hw_handles", "hw_handle", "Kitchen Handles", HardwareType.HANDLE, handles)
                autoItems += HardwareItem("hw_screws", "hw_screws", "Cabinet Screws & Legs", HardwareType.SCREW_PACK, 2)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Dowels", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.ShelfRackSpec -> {
                autoItems += HardwareItem("hw_screws", "hw_screws", "Shelf Screws & Wall Brackets", HardwareType.SCREW_PACK, 1)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Nails", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.CustomSpec -> {
                var totalHinges = 0
                var totalHandles = 0
                var totalLocks = 0
                parts.filter { it.role == PartRole.DOOR && !it.isSlidingDoor }.forEach { door ->
                    if (door.id !in hingeAttachedPartIds) {
                        val hingesPerDoor = when {
                            door.lengthMm >= 1800.0 -> 4
                            door.lengthMm >= 1200.0 -> 3
                            else -> 2
                        }
                        totalHinges += hingesPerDoor * door.quantity
                    }
                    if (door.id !in handleAttachedPartIds) totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                parts.filter { it.role == PartRole.DOOR && it.isSlidingDoor }.forEach { door ->
                    if (door.id !in handleAttachedPartIds) totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                val allDrawerFronts = parts.filter { it.role == PartRole.DRAWER_FRONT }
                val uncoveredDrawerFronts = allDrawerFronts
                    .filter { it.id !in slideAttachedPartIds }
                    .sumOf { it.quantity }
                val totalChannels = (uncoveredDrawerFronts - nonFrontSlideCount).coerceAtLeast(0)
                totalHandles += allDrawerFronts.filter { it.id !in handleAttachedPartIds }.sumOf { it.quantity }
                val totalRods = parts.count { it.role == PartRole.ROD }
                val mirrorOrGlass = parts.count {
                    it.materialCategory == MaterialCategory.MIRROR || it.materialCategory == MaterialCategory.GLASS
                }

                if (totalHinges > 0) autoItems += HardwareItem("hw_hinges", "hw_hinge", "Cabinet Hinges", HardwareType.HINGE, totalHinges)
                if (totalChannels > 0) autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, totalChannels)
                if (totalHandles > 0) autoItems += HardwareItem("hw_handles", "hw_handle", "Handles", HardwareType.HANDLE, totalHandles)
                if (totalLocks > 0) autoItems += HardwareItem("hw_locks", "hw_lock", "Cupboard Locks", HardwareType.LOCK, totalLocks)
                if (totalRods > 0) autoItems += HardwareItem("hw_rods", "hw_hanger_rod", "Hanger Rods", HardwareType.HANGER_ROD, totalRods)
                if (mirrorOrGlass > 0) autoItems += HardwareItem("hw_mirror_clips", "hw_mirror_clip", "Glass / Mirror Clips", HardwareType.MIRROR_CLIP, mirrorOrGlass * 4)
                if (parts.isNotEmpty()) {
                    autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Fittings Pack", HardwareType.SCREW_PACK, (parts.size / 6).coerceAtLeast(1))
                    autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Nails", HardwareType.NAILS_GLUE, 1)
                }
            }
        }

        if (validAttachments.isNotEmpty()) {
            validAttachments.groupBy { it.catalogItemId }.forEach { (catalogId, group) ->
                val first = group.first()
                val totalQty = group.sumOf { it.quantity }
                val hwType = when (first.category) {
                    AttachedHardwareCategory.HINGE -> HardwareType.HINGE
                    AttachedHardwareCategory.DRAWER_SLIDE -> HardwareType.DRAWER_CHANNEL
                    AttachedHardwareCategory.CAM_LOCK -> HardwareType.CAM_LOCK
                    AttachedHardwareCategory.HANDLE,
                    AttachedHardwareCategory.KNOB -> HardwareType.HANDLE
                }
                autoItems += HardwareItem(
                    id = "hw_attached_$catalogId",
                    rateId = first.linkedRateId,
                    name = "${first.name} (Catalog)",
                    type = hwType,
                    quantity = totalQty
                )
            }
        }

        // Auto-add fastener hardware required by active joints (all 33 types scaled by contact length/thickness)
        val jointHardwareQty = linkedMapOf<String, Pair<JointHardwareRequirement, Int>>()
        val activeJoints = detectedJoints ?: FrameJoineryEngine.extractJointsFromParts(
            parts = parts,
            assignments = choolJointAssignments,
            allowEqualSolidWood = spec is ProductSpec.CustomSpec
        )
        val partById = parts.associateBy { it.id }
        var anyJointUsesGlue = false
        if (activeJoints.isNotEmpty()) {
            activeJoints.forEach { joint ->
                val jSpec = joint.jointType.spec
                if (jSpec.usesGlue) anyJointUsesGlue = true
                val tenonPart = partById[joint.tenonPartId]
                val mortisePart = partById[joint.mortisePartId]
                jSpec.requiredHardware.forEach { req ->
                    val scaledQty = JointRuleEngine.computeHardwareQuantity(
                        req = req,
                        jointType = joint.jointType,
                        contactLengthMm = joint.tenonWidthMm.coerceAtLeast(40.0),
                        tenonThicknessMm = tenonPart?.thicknessMm ?: 18.0,
                        tenonWidthMm = joint.tenonWidthMm.coerceAtLeast(40.0),
                        mortiseThicknessMm = mortisePart?.thicknessMm ?: 18.0
                    )
                    val existingQty = jointHardwareQty[req.hardwareId]?.second ?: 0
                    jointHardwareQty[req.hardwareId] = req to (existingQty + scaledQty)
                }
            }
        }
        // Also count per-part joint types that aren't already represented by a pair joint
        val coveredPartIds = activeJoints.flatMapTo(HashSet()) { listOf(it.tenonPartId, it.mortisePartId) }
        parts.forEach { part ->
            if (part.id !in coveredPartIds && part.jointType.isSpecified) {
                val pSpec = part.jointType.spec
                if (pSpec.usesGlue) anyJointUsesGlue = true
                pSpec.requiredHardware.forEach { req ->
                    val perPartQty = JointRuleEngine.computeHardwareQuantity(
                        req = req,
                        jointType = part.jointType,
                        contactLengthMm = part.widthMm.coerceAtLeast(40.0),
                        tenonThicknessMm = part.thicknessMm,
                        tenonWidthMm = part.widthMm.coerceAtLeast(40.0),
                        mortiseThicknessMm = part.thicknessMm
                    )
                    val qty = perPartQty * part.quantity.coerceAtLeast(1)
                    val existingQty = jointHardwareQty[req.hardwareId]?.second ?: 0
                    jointHardwareQty[req.hardwareId] = req to (existingQty + qty)
                }
            }
        }
        jointHardwareQty.values.forEach { (req, totalQty) ->
            if (totalQty > 0) {
                autoItems += HardwareItem(
                    id = req.hardwareId,
                    rateId = req.rateId,
                    name = req.name,
                    type = req.hardwareType,
                    quantity = totalQty
                )
            }
        }
        if (anyJointUsesGlue && autoItems.none { it.id == "hw_glue" || it.type == HardwareType.NAILS_GLUE }) {
            autoItems += HardwareItem(
                id = "hw_glue",
                rateId = "hw_glue",
                name = "Wood Glue (Shirish)",
                type = HardwareType.NAILS_GLUE,
                quantity = 1
            )
        }

        val merged = autoItems.map { item -> overrideMap[item.id] ?: item }
        val customManual = existingOverrides.filter { it.isOverridden && autoItems.none { a -> a.id == it.id } }
        return merged + customManual
    }
}

object CostCalculator {

    fun calculate(
        design: DesignModel,
        rates: Map<String, MaterialRateInfo>,
        cuttingResult: CuttingOptimizationResult
    ): CostBreakdown {
        val missingRateNames = LinkedHashSet<String>()

        val solidWoodLines = SolidWoodCalculator.summarizeSolidWood(
            parts = design.parts,
            rates = rates,
            wastageOverrides = design.costSettings.solidWoodWastageOverrides
        )
        solidWoodLines.forEach { line ->
            if (line.billableCft > 0.0 && line.ratePerCft <= 0.0) {
                missingRateNames.add(line.materialName)
            }
        }

        // Whole sheets charged directly from optimizer (never add sheet wastage twice!)
        val sheetLines = cuttingResult.groups.map { group ->
            val rateInfo = rates[group.materialId]
            val ratePerSheet = rateInfo?.rate ?: 0.0
            val materialName = rateInfo?.name ?: group.materialId
            if (group.totalSheets > 0 && ratePerSheet <= 0.0) {
                missingRateNames.add(materialName)
            }
            SheetLineItem(
                materialId = group.materialId,
                materialName = materialName,
                thicknessMm = group.thicknessMm,
                sheetsRequired = group.totalSheets,
                leftoverSqFt = UnitConverter.mmToSqFt(group.totalLeftoverAreaSqMm),
                ratePerSheet = ratePerSheet,
                cost = group.totalSheets * ratePerSheet
            )
        }

        val trimLines = design.parts
            .filter { it.materialCategory == MaterialCategory.EDGE_BANDING }
            .groupBy { it.materialId }
            .map { (matId, matParts) ->
                val rateInfo = rates[matId]
                val totalMm = matParts.sumOf { it.lengthMm * it.quantity }
                val netRft = UnitConverter.mmToRunningFeet(totalMm)
                val wastage = design.costSettings.solidWoodWastageOverrides[matId] ?: rateInfo?.wastagePercent ?: 5.0
                val billable = netRft * (1.0 + wastage / 100.0)
                val unitRate = rateInfo?.rate ?: 0.0
                val materialName = rateInfo?.name ?: matId
                if (billable > 0.0 && unitRate <= 0.0) {
                    missingRateNames.add(materialName)
                }
                TrimLineItem(
                    materialId = matId,
                    materialName = materialName,
                    netRft = netRft,
                    wastagePercent = wastage,
                    billableRft = billable,
                    ratePerRft = unitRate,
                    cost = billable * unitRate
                )
            }

        val edgeBandingLines = EdgeBandingCalculator.summarizeEdgeBanding(design.parts, rates)
        edgeBandingLines.forEach { ebLine ->
            if (ebLine.linearMeters > 0.0 && ebLine.ratePerMeter <= 0.0) {
                missingRateNames.add(ebLine.materialName)
            }
        }
        val edgeMeters = edgeBandingLines.sumOf { it.linearMeters }
        val edgeRft = edgeBandingLines.sumOf { it.runningFeet }
        val edgeCost = edgeBandingLines.sumOf { it.cost }
        val edgeRate = if (edgeRft > 0.0) edgeCost / edgeRft else (rates["edge_pvc_2mm"]?.rate ?: 0.0)

        val hardwareLines = design.hardwareItems.map { item ->
            val dbRate = rates[item.rateId]?.rate
            val rate = if (dbRate != null && dbRate > 0.0) {
                dbRate
            } else {
                HardwareJoineryCatalog.defaultRateForHardwareItemId(item.id) ?: dbRate ?: 0.0
            }
            if (item.quantity > 0 && rate <= 0.0) {
                missingRateNames.add(item.name)
            }
            HardwareLineItem(item = item, unitRate = rate, cost = item.quantity * rate)
        }
        val hardwareCost = hardwareLines.sumOf { it.cost }

        // Non-sheet specialty materials (Glass / Mirror / Jali) priced per sq ft if present
        val specialPanelsCost = design.parts
            .filter {
                it.materialCategory == MaterialCategory.GLASS ||
                    it.materialCategory == MaterialCategory.MIRROR ||
                    it.materialCategory == MaterialCategory.JALI
            }
            .sumOf { part ->
                val sqFt = UnitConverter.mmToSqFt(part.areaSqMm)
                val rateInfo = rates[part.materialId]
                val rate = rateInfo?.rate ?: 0.0
                if (sqFt > 0.0 && rate <= 0.0) {
                    missingRateNames.add(rateInfo?.name ?: part.materialId)
                }
                sqFt * rate
            }

        val finishingSqFt = if (design.finishingSpec.finishType == FinishType.NONE) 0.0
        else FinishingCalculator.calculateFinishingSqFt(design.parts, design.finishingSpec.areaMultiplier)
        val finishingRateInfo = rates[design.finishingSpec.rateId]
        val finishingRate = finishingRateInfo?.rate ?: 0.0
        if (design.finishingSpec.finishType != FinishType.NONE && finishingSqFt > 0.0 && finishingRate <= 0.0) {
            missingRateNames.add(finishingRateInfo?.name ?: design.finishingSpec.rateId)
        }
        val finishingCost = finishingSqFt * finishingRate

        val totalPartAreaSqFt = UnitConverter.mmToSqFt(design.parts.sumOf { it.areaSqMm })
        val settings = design.costSettings
        val labourCost = when (settings.labourMode) {
            LabourMode.PER_SQFT -> totalPartAreaSqFt * settings.labourRate
            LabourMode.PER_DAY -> settings.labourDays * settings.labourRate
            LabourMode.FIXED -> settings.labourRate
        }

        val materialTotal = solidWoodLines.sumOf { it.cost } +
            sheetLines.sumOf { it.cost } +
            trimLines.sumOf { it.cost } +
            edgeCost +
            specialPanelsCost

        val baseSubtotal = materialTotal +
            hardwareCost +
            finishingCost +
            labourCost +
            settings.transportCharge +
            settings.otherCharges

        val withProfit = baseSubtotal * (1.0 + settings.profitPercent / 100.0)
        val profitAmount = withProfit - baseSubtotal
        val finalTotal = (withProfit - settings.discountAmount).coerceAtLeast(0.0)

        return CostBreakdown(
            solidWoodLines = solidWoodLines,
            sheetLines = sheetLines,
            trimLines = trimLines,
            edgeBandingLines = edgeBandingLines,
            edgeBandingMeters = edgeMeters,
            edgeBandingRft = edgeRft,
            edgeBandingRate = edgeRate,
            edgeBandingCost = edgeCost,
            hardwareLines = hardwareLines,
            hardwareTotalCost = hardwareCost,
            finishingSqFt = finishingSqFt,
            finishingRatePerSqFt = finishingRate,
            finishingCost = finishingCost,
            totalAreaSqFt = totalPartAreaSqFt,
            labourCost = labourCost,
            transportCharge = settings.transportCharge,
            otherCharges = settings.otherCharges,
            baseSubtotal = baseSubtotal,
            profitPercent = settings.profitPercent,
            profitAmount = profitAmount,
            discountAmount = settings.discountAmount,
            finalTotal = finalTotal,
            missingRateNames = missingRateNames.toList()
        )
    }
}
