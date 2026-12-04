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

data class CostBreakdown(
    val solidWoodLines: List<SolidWoodLineItem>,
    val sheetLines: List<SheetLineItem>,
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
    val finalTotal: Double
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
    fun calculateTotalRft(parts: List<WoodPart>): Double {
        val totalMm = parts
            .filter { it.materialCategory == MaterialCategory.SHEET }
            .sumOf { part ->
                part.edgeBanding.bandedLengthMm(part.lengthMm, part.widthMm) * part.quantity
            }
        return UnitConverter.mmToRunningFeet(totalMm)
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
        existingOverrides: List<HardwareItem> = emptyList()
    ): List<HardwareItem> {
        val overrideMap = existingOverrides.filter { it.isOverridden }.associateBy { it.id }
        val autoItems = mutableListOf<HardwareItem>()

        when (spec) {
            is ProductSpec.AlmariSpec -> {
                var totalHinges = 0
                var totalHandles = 0
                var totalLocks = 0
                var totalChannels = 0
                var totalRods = 0

                parts.filter { it.role == PartRole.DOOR && !it.isSlidingDoor }.forEach { door ->
                    val hingesPerDoor = when {
                        door.lengthMm >= 1800.0 -> 4
                        door.lengthMm >= 1200.0 -> 3
                        else -> 2
                    }
                    totalHinges += hingesPerDoor * door.quantity
                    totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                parts.filter { it.role == PartRole.DOOR && it.isSlidingDoor }.forEach { door ->
                    totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                val drawerFronts = parts.filter { it.role == PartRole.DRAWER_FRONT }.sumOf { it.quantity }
                totalChannels += drawerFronts
                totalHandles += drawerFronts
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
                    autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, spec.drawersCount)
                    autoItems += HardwareItem("hw_handles", "hw_handle", "Drawer Handles", HardwareType.HANDLE, spec.drawersCount)
                }
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Corner Brackets", HardwareType.SCREW_PACK, 1)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Dowels", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.DoorChowkhatSpec -> {
                val leafCount = if (spec.leafType == DoorLeafType.DOUBLE) 2 else 1
                val hingesPerLeaf = if (spec.overallHeightMm >= 2000.0) 4 else 3
                autoItems += HardwareItem("hw_hinges", "hw_door_hinge", "Heavy Door Hinges", HardwareType.HINGE, hingesPerLeaf * leafCount)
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
                    autoItems += HardwareItem("hw_channels", "hw_channel", "Heavy Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, spec.storageDrawersCount)
                    autoItems += HardwareItem("hw_handles", "hw_handle", "Drawer Handles", HardwareType.HANDLE, spec.storageDrawersCount)
                }
                autoItems += HardwareItem("hw_screws", "hw_screws", "Bed Bolts & Brackets", HardwareType.SCREW_PACK, 2)
                autoItems += HardwareItem("hw_glue", "hw_glue", "Wood Glue & Nails", HardwareType.NAILS_GLUE, 1)
            }

            is ProductSpec.WindowFrameSpec -> {
                val panes = spec.paneWidthsMm.size.coerceAtLeast(1)
                val hingesCount = panes * ((if (spec.hasGlass) 2 else 0) + (if (spec.hasJali) 2 else 0))
                if (hingesCount > 0) autoItems += HardwareItem("hw_hinges", "hw_door_hinge", "Window Hinges", HardwareType.HINGE, hingesCount)
                autoItems += HardwareItem("hw_handles", "hw_handle", "Window Handles & Latches", HardwareType.HANDLE, panes * 2)
                autoItems += HardwareItem("hw_holdfast", "hw_holdfast", "Window Holdfasts", HardwareType.HOLDFAST, 6)
                autoItems += HardwareItem("hw_screws", "hw_screws", "Screws & Nails Pack", HardwareType.SCREW_PACK, 1)
            }

            is ProductSpec.KitchenCabinetSpec -> {
                val totalDoors = spec.units.sumOf { if (it.hasDoors) it.doorCount else 0 }
                val totalDrawers = spec.units.sumOf { it.drawersCount }
                if (totalDoors > 0) autoItems += HardwareItem("hw_hinges", "hw_hinge", "Hydraulic Hinges", HardwareType.HINGE, totalDoors * 2)
                if (totalDrawers > 0) autoItems += HardwareItem("hw_channels", "hw_channel", "Drawer Channels (Pair)", HardwareType.DRAWER_CHANNEL, totalDrawers)
                val handles = totalDoors + totalDrawers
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
                    val hingesPerDoor = when {
                        door.lengthMm >= 1800.0 -> 4
                        door.lengthMm >= 1200.0 -> 3
                        else -> 2
                    }
                    totalHinges += hingesPerDoor * door.quantity
                    totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                parts.filter { it.role == PartRole.DOOR && it.isSlidingDoor }.forEach { door ->
                    totalHandles += door.quantity
                    totalLocks += door.quantity
                }
                val drawerFronts = parts.filter { it.role == PartRole.DRAWER_FRONT }.sumOf { it.quantity }
                val totalChannels = drawerFronts
                totalHandles += drawerFronts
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
        val solidWoodLines = SolidWoodCalculator.summarizeSolidWood(
            parts = design.parts,
            rates = rates,
            wastageOverrides = design.costSettings.solidWoodWastageOverrides
        )

        // Whole sheets charged directly from optimizer (never add sheet wastage twice!)
        val sheetLines = cuttingResult.groups.map { group ->
            val rateInfo = rates[group.materialId]
            val ratePerSheet = rateInfo?.rate ?: 0.0
            SheetLineItem(
                materialId = group.materialId,
                materialName = rateInfo?.name ?: group.materialId,
                thicknessMm = group.thicknessMm,
                sheetsRequired = group.totalSheets,
                leftoverSqFt = UnitConverter.mmToSqFt(group.totalLeftoverAreaSqMm),
                ratePerSheet = ratePerSheet,
                cost = group.totalSheets * ratePerSheet
            )
        }

        val edgeRft = EdgeBandingCalculator.calculateTotalRft(design.parts)
        val edgeRate = rates["edge_pvc_2mm"]?.rate ?: 0.0
        val edgeCost = edgeRft * edgeRate

        val hardwareLines = design.hardwareItems.map { item ->
            val rate = rates[item.rateId]?.rate ?: 0.0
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
                val rate = rates[part.materialId]?.rate ?: 0.0
                sqFt * rate
            }

        val finishingSqFt = if (design.finishingSpec.finishType == FinishType.NONE) 0.0
        else FinishingCalculator.calculateFinishingSqFt(design.parts, design.finishingSpec.areaMultiplier)
        val finishingRate = rates[design.finishingSpec.rateId]?.rate ?: 0.0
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
            finalTotal = finalTotal
        )
    }
}
