package com.bilal.woodworks.domain.resize

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import java.util.UUID
import kotlin.math.abs

object RuleValidator {

    fun validateDesign(design: DesignModel, rules: List<ShopRule>): List<ShopRuleSuggestion> {
        val suggestions = mutableListOf<ShopRuleSuggestion>()
        val defaultRule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule(id = "default", materialCategory = MaterialCategory.SHEET, thicknessMm = 19.0)

        design.parts.forEach { part ->
            val rule = rules.firstOrNull {
                it.materialCategory == part.materialCategory &&
                    abs(it.thicknessMm - part.thicknessMm) <= 2.0
            } ?: defaultRule

            when (part.role) {
                PartRole.DOOR -> {
                    if (part.widthMm > rule.maxDoorWidthMm + 0.5) {
                        suggestions += ShopRuleSuggestion(
                            type = SuggestionType.DOOR_TOO_WIDE,
                            targetId = part.groupId,
                            targetLabel = part.name,
                            actualMm = part.widthMm,
                            limitMm = rule.maxDoorWidthMm
                        )
                    }
                }
                PartRole.SHELF -> {
                    if (part.lengthMm > rule.maxShelfSpanMm + 0.5) {
                        suggestions += ShopRuleSuggestion(
                            type = SuggestionType.SHELF_SPAN_TOO_LONG,
                            targetId = part.groupId,
                            targetLabel = part.name,
                            actualMm = part.lengthMm,
                            limitMm = rule.maxShelfSpanMm
                        )
                    }
                }
                else -> Unit
            }

            if (part.materialCategory == MaterialCategory.SHEET) {
                val usableSheetL = (rule.sheetLengthMm - 2 * rule.edgeTrimMm).coerceAtLeast(100.0)
                val usableSheetW = (rule.sheetWidthMm - 2 * rule.edgeTrimMm).coerceAtLeast(100.0)
                val sheetMaxDim = maxOf(usableSheetL, usableSheetW)
                val sheetMinDim = minOf(usableSheetL, usableSheetW)
                val pMax = maxOf(part.lengthMm, part.widthMm)
                val pMin = minOf(part.lengthMm, part.widthMm)
                val exceeding = when (part.grainDirection) {
                    GrainDirection.NONE -> when {
                        pMax > sheetMaxDim + 0.1 -> Triple(pMax, sheetMaxDim, "length")
                        pMin > sheetMinDim + 0.1 -> Triple(pMin, sheetMinDim, "width")
                        else -> null
                    }
                    GrainDirection.ALONG_LENGTH -> when {
                        part.lengthMm > usableSheetL + 0.1 -> Triple(part.lengthMm, usableSheetL, "length")
                        part.widthMm > usableSheetW + 0.1 -> Triple(part.widthMm, usableSheetW, "width")
                        else -> null
                    }
                    GrainDirection.ALONG_WIDTH -> when {
                        part.widthMm > usableSheetL + 0.1 -> Triple(part.widthMm, usableSheetL, "length")
                        part.lengthMm > usableSheetW + 0.1 -> Triple(part.lengthMm, usableSheetW, "width")
                        else -> null
                    }
                }
                if (exceeding != null) {
                    suggestions += ShopRuleSuggestion(
                        type = SuggestionType.PART_EXCEEDS_SHEET,
                        targetId = part.id,
                        targetLabel = part.name,
                        actualMm = exceeding.first,
                        limitMm = exceeding.second,
                        dimensionLabel = exceeding.third
                    )
                }
            }
        }
        return suggestions.distinctBy { it.type to it.targetId }
    }
}

object SmartResizeEngine {

    fun resizeOverallDimensions(
        design: DesignModel,
        newWidthMm: Double,
        newHeightMm: Double,
        newDepthMm: Double,
        newThicknessMm: Double,
        rules: List<ShopRule>
    ): ResizeOutcome {
        if (newWidthMm < 200.0 || newHeightMm < 200.0 || newDepthMm < 100.0 || newThicknessMm < 6.0) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }

        val rule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, newThicknessMm)

        val updatedSpec: ProductSpec = when (val spec = design.spec) {
            is ProductSpec.AlmariSpec -> {
                val minWidth = rule.minCompartmentWidthMm
                val boardsTotal = (spec.compartments.size + 1) * newThicknessMm
                val lockedSum = spec.compartments.filter { it.isLocked }.sumOf { it.widthMm }
                val unlocked = spec.compartments.filter { !it.isLocked }

                if (unlocked.isEmpty() && abs(newWidthMm - spec.overallWidthMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
                }

                val remainingForUnlocked = newWidthMm - boardsTotal - lockedSum
                if (unlocked.isNotEmpty()) {
                    val eachUnlocked = remainingForUnlocked / unlocked.size
                    if (eachUnlocked < minWidth - 0.05) {
                        val minRequired = boardsTotal + lockedSum + unlocked.size * minWidth
                        return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(minRequired))
                    }
                    val newComps = spec.compartments.map { comp ->
                        if (comp.isLocked) comp else comp.copy(widthMm = eachUnlocked)
                    }
                    spec.copy(
                        overallWidthMm = newWidthMm,
                        overallHeightMm = newHeightMm,
                        overallDepthMm = newDepthMm,
                        primaryThicknessMm = newThicknessMm,
                        compartments = newComps
                    )
                } else {
                    spec.copy(
                        overallHeightMm = newHeightMm,
                        overallDepthMm = newDepthMm,
                        primaryThicknessMm = newThicknessMm
                    )
                }
            }

            is ProductSpec.TableSpec -> {
                if (newWidthMm < spec.legSectionMm * 3 || newDepthMm < spec.legSectionMm * 3) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(spec.legSectionMm * 3))
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm
                )
            }

            is ProductSpec.DoorChowkhatSpec -> {
                val minW = spec.frameWidthMm * 2 + spec.stileWidthMm * 2 + 120.0
                if (newWidthMm < minW) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(minW))
                }
                val railH = 120.0
                val innerDoorH = newHeightMm - spec.frameWidthMm - 8.0
                val totalPanelsAvail = innerDoorH - (spec.panelCount + 1) * railH
                if (totalPanelsAvail < spec.panelCount * rule.minPanelHeightMm) {
                    return ResizeOutcome.Blocked(
                        ResizeBlockedReason.OverallSizeTooSmall(
                            spec.frameWidthMm + 8.0 + (spec.panelCount + 1) * railH + spec.panelCount * rule.minPanelHeightMm
                        )
                    )
                }
                val lockedSum = spec.panelHeightsMm.withIndex()
                    .filter { it.index in spec.lockedPanelIndices }
                    .sumOf { it.value }
                val unlockedCount = spec.panelCount - spec.lockedPanelIndices.size
                if (unlockedCount <= 0 && abs(newHeightMm - spec.overallHeightMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)
                }
                val eachUnlocked = if (unlockedCount > 0) (totalPanelsAvail - lockedSum) / unlockedCount else 0.0
                if (unlockedCount > 0 && eachUnlocked < rule.minPanelHeightMm - 0.05) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(1, rule.minPanelHeightMm))
                }
                val newPanels = spec.panelHeightsMm.mapIndexed { idx, oldH ->
                    if (idx in spec.lockedPanelIndices) oldH else eachUnlocked
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    frameDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm,
                    panelHeightsMm = newPanels
                )
            }
            is ProductSpec.ChairSpec,
            is ProductSpec.StoolSpec,
            is ProductSpec.BedSpec,
            is ProductSpec.WindowFrameSpec,
            is ProductSpec.KitchenCabinetSpec,
            is ProductSpec.ShelfRackSpec -> {
                return Phase2ResizeEngine.resizeOverall(
                    design = design,
                    newWidthMm = newWidthMm,
                    newHeightMm = newHeightMm,
                    newDepthMm = newDepthMm,
                    newThicknessMm = newThicknessMm,
                    rules = rules
                )
            }

            is ProductSpec.CustomSpec -> {
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm
                )
            }
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun resizeCompartmentWidth(
        design: DesignModel,
        compartmentId: String,
        newWidthMm: Double,
        rules: List<ShopRule>
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.AlmariSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val rule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, spec.primaryThicknessMm)
        val minW = rule.minCompartmentWidthMm

        val target = spec.compartments.firstOrNull { it.id == compartmentId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)

        if (newWidthMm < minW - 0.05) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth(target.label, minW))
        }

        val otherUnlocked = spec.compartments.filter { it.id != compartmentId && !it.isLocked }
        if (otherUnlocked.isEmpty()) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
        }

        val boardsTotal = (spec.compartments.size + 1) * spec.primaryThicknessMm
        val otherLockedSum = spec.compartments
            .filter { it.id != compartmentId && it.isLocked }
            .sumOf { it.widthMm }
        val remaining = spec.overallWidthMm - boardsTotal - newWidthMm - otherLockedSum
        val eachOther = remaining / otherUnlocked.size

        if (eachOther < minW - 0.05) {
            val tightest = otherUnlocked.first()
            return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth(tightest.label, minW))
        }

        val updatedComps = spec.compartments.map { comp ->
            when {
                comp.id == compartmentId -> comp.copy(widthMm = newWidthMm)
                comp.isLocked -> comp
                else -> comp.copy(widthMm = eachOther)
            }
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(spec = spec.copy(compartments = updatedComps))
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun toggleCompartmentLock(design: DesignModel, compartmentId: String): DesignModel {
        val spec = design.spec as? ProductSpec.AlmariSpec ?: return design
        val updated = spec.compartments.map {
            if (it.id == compartmentId) it.copy(isLocked = !it.isLocked) else it
        }
        return DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(compartments = updated)))
    }

    fun updateCompartmentInternals(
        design: DesignModel,
        compartmentId: String,
        shelvesCount: Int? = null,
        drawersCount: Int? = null,
        hasHangerRod: Boolean? = null,
        doorType: AlmariDoorType? = null,
        doorCount: Int? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.AlmariSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val updated = spec.compartments.map { comp ->
            if (comp.id == compartmentId) {
                comp.copy(
                    shelvesCount = (shelvesCount ?: comp.shelvesCount).coerceIn(0, 12),
                    drawersCount = (drawersCount ?: comp.drawersCount).coerceIn(0, 6),
                    hasHangerRod = hasHangerRod ?: comp.hasHangerRod,
                    doorType = doorType ?: comp.doorType,
                    doorCount = (doorCount ?: comp.doorCount).coerceIn(1, 4)
                )
            } else comp
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(compartments = updated)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun addOrCopyCompartment(
        design: DesignModel,
        sourceCompId: String? = null,
        rules: List<ShopRule>
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.AlmariSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val rule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, spec.primaryThicknessMm)
        val minW = rule.minCompartmentWidthMm

        val unlocked = spec.compartments.filter { !it.isLocked }
        if (unlocked.isEmpty()) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
        }

        val newCount = spec.compartments.size + 1
        val boardsTotal = (newCount + 1) * spec.primaryThicknessMm
        val lockedSum = spec.compartments.filter { it.isLocked }.sumOf { it.widthMm }
        val availableForUnlocked = spec.overallWidthMm - boardsTotal - lockedSum
        val newEachWidth = availableForUnlocked / (unlocked.size + 1)

        if (newEachWidth < minW - 0.05) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("New Khana", minW))
        }

        val template = sourceCompId?.let { id -> spec.compartments.firstOrNull { it.id == id } }
        val newComp = CompartmentSpec(
            id = "comp_${UUID.randomUUID().toString().take(6)}",
            label = "Khana $newCount",
            widthMm = newEachWidth,
            isLocked = false,
            shelvesCount = template?.shelvesCount ?: 3,
            drawersCount = template?.drawersCount ?: 0,
            hasHangerRod = template?.hasHangerRod ?: false,
            doorType = template?.doorType ?: AlmariDoorType.HINGED,
            doorCount = template?.doorCount ?: 1
        )

        val updatedList = spec.compartments.map {
            if (it.isLocked) it else it.copy(widthMm = newEachWidth)
        } + newComp

        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(compartments = updatedList)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun removeCompartment(
        design: DesignModel,
        compartmentId: String,
        rules: List<ShopRule>
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.AlmariSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (spec.compartments.size <= 1) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.CannotRemoveLastCompartment)
        }

        val remainingList = spec.compartments.filterNot { it.id == compartmentId }
        val unlocked = remainingList.filter { !it.isLocked }
        if (unlocked.isEmpty()) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
        }

        val boardsTotal = (remainingList.size + 1) * spec.primaryThicknessMm
        val lockedSum = remainingList.filter { it.isLocked }.sumOf { it.widthMm }
        val eachUnlocked = (spec.overallWidthMm - boardsTotal - lockedSum) / unlocked.size

        val updatedList = remainingList.mapIndexed { idx, comp ->
            val renamed = comp.copy(label = "Khana ${idx + 1}")
            if (renamed.isLocked) renamed else renamed.copy(widthMm = eachUnlocked)
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(compartments = updatedList)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun resizeDoorPanelHeight(
        design: DesignModel,
        panelIndex: Int,
        newHeightMm: Double,
        rules: List<ShopRule>
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.DoorChowkhatSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val rule = rules.firstOrNull { it.materialCategory == MaterialCategory.SOLID_WOOD }
            ?: ShopRule("default_wood", MaterialCategory.SOLID_WOOD, spec.primaryThicknessMm)
        val minH = rule.minPanelHeightMm

        if (panelIndex !in spec.panelHeightsMm.indices) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }
        if (newHeightMm < minH - 0.05) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(panelIndex + 1, minH))
        }

        val otherUnlockedIndices = spec.panelHeightsMm.indices.filter {
            it != panelIndex && it !in spec.lockedPanelIndices
        }
        if (otherUnlockedIndices.isEmpty()) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)
        }

        val railH = 120.0
        val innerDoorH = spec.overallHeightMm - spec.frameWidthMm - 8.0
        val totalPanelsAvail = innerDoorH - (spec.panelCount + 1) * railH
        val otherLockedSum = spec.panelHeightsMm.withIndex()
            .filter { it.index != panelIndex && it.index in spec.lockedPanelIndices }
            .sumOf { it.value }
        val remaining = totalPanelsAvail - newHeightMm - otherLockedSum
        val eachOther = remaining / otherUnlockedIndices.size

        if (eachOther < minH - 0.05) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(otherUnlockedIndices.first() + 1, minH))
        }

        val updatedHeights = spec.panelHeightsMm.mapIndexed { idx, oldH ->
            when {
                idx == panelIndex -> newHeightMm
                idx in spec.lockedPanelIndices -> oldH
                else -> eachOther
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(spec = spec.copy(panelHeightsMm = updatedHeights))
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateDoorConfig(
        design: DesignModel,
        doorStyle: DoorStyle? = null,
        leafType: DoorLeafType? = null,
        openingSide: OpeningSide? = null,
        panelCount: Int? = null,
        frameWidthMm: Double? = null,
        togglePanelLockIdx: Int? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.DoorChowkhatSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)

        val newCount = (panelCount ?: spec.panelCount).coerceIn(1, 6)
        val newFrameW = (frameWidthMm ?: spec.frameWidthMm).coerceIn(45.0, 150.0)
        val newLocked = if (togglePanelLockIdx != null) {
            if (togglePanelLockIdx in spec.lockedPanelIndices) {
                spec.lockedPanelIndices - togglePanelLockIdx
            } else {
                spec.lockedPanelIndices + togglePanelLockIdx
            }
        } else {
            spec.lockedPanelIndices.filter { it < newCount }.toSet()
        }

        val newPanelHeights = if (newCount != spec.panelCount || frameWidthMm != null) {
            val railH = 120.0
            val innerDoorH = spec.overallHeightMm - newFrameW - 8.0
            val avail = (innerDoorH - (newCount + 1) * railH).coerceAtLeast(newCount * 120.0)
            List(newCount) { avail / newCount }
        } else {
            spec.panelHeightsMm
        }

        val updated = spec.copy(
            doorStyle = doorStyle ?: spec.doorStyle,
            leafType = leafType ?: spec.leafType,
            openingSide = openingSide ?: spec.openingSide,
            panelCount = newCount,
            frameWidthMm = newFrameW,
            panelHeightsMm = newPanelHeights,
            lockedPanelIndices = newLocked
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateTableConfig(
        design: DesignModel,
        topShape: TableTopShape? = null,
        cornerRadiusMm: Double? = null,
        legStyle: TableLegStyle? = null,
        legCount: Int? = null,
        legSectionMm: Double? = null,
        drawersCount: Int? = null,
        hasLowerShelf: Boolean? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.TableSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val maxRadius = (minOf(spec.overallWidthMm, spec.overallDepthMm) / 2.0).coerceAtLeast(10.0)
        val updated = spec.copy(
            topShape = topShape ?: spec.topShape,
            cornerRadiusMm = (cornerRadiusMm ?: spec.cornerRadiusMm).coerceIn(0.0, maxRadius),
            legStyle = legStyle ?: spec.legStyle,
            legCount = legCount ?: spec.legCount,
            legSectionMm = (legSectionMm ?: spec.legSectionMm).coerceIn(35.0, 150.0),
            drawersCount = (drawersCount ?: spec.drawersCount).coerceIn(0, 4),
            hasLowerShelf = hasLowerShelf ?: spec.hasLowerShelf
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updatePartOverride(
        design: DesignModel,
        partId: String,
        materialId: String? = null,
        thicknessMm: Double? = null,
        edgeBanding: EdgeBandingSpec? = null,
        grainDirection: GrainDirection? = null,
        jointType: JointType? = null,
        customColorHex: Long? = null,
        clearCustomColor: Boolean = false,
        surfaceFinishId: String? = null,
        clearSurfaceFinish: Boolean = false,
        rules: List<ShopRule> = emptyList()
    ): DesignModel {
        val newMatMap = if (materialId != null) design.partMaterialOverrides + (partId to materialId) else design.partMaterialOverrides
        val newThickMap = if (thicknessMm != null) design.partThicknessOverrides + (partId to thicknessMm) else design.partThicknessOverrides
        val newEdgeMap = if (edgeBanding != null) design.partEdgeOverrides + (partId to edgeBanding) else design.partEdgeOverrides
        val newGrainMap = if (grainDirection != null) design.partGrainOverrides + (partId to grainDirection) else design.partGrainOverrides
        val newColorMap = when {
            clearCustomColor -> design.partColorOverrides - partId
            customColorHex != null -> design.partColorOverrides + (partId to customColorHex)
            else -> design.partColorOverrides
        }
        val newFinishMap = when {
            clearSurfaceFinish -> design.partFinishOverrides - partId
            surfaceFinishId != null -> design.partFinishOverrides + (partId to surfaceFinishId)
            else -> design.partFinishOverrides
        }

        // Single source of truth: update jointType directly on the part (and CustomSpec.customParts)
        val updatedParts = if (jointType != null) {
            design.parts.map { p -> if (p.id == partId) p.copy(jointType = jointType) else p }
        } else {
            design.parts
        }
        val updatedCustomSpec = (design.spec as? ProductSpec.CustomSpec)?.let { cs ->
            cs.copy(
                customParts = cs.customParts.map { p ->
                    if (p.id != partId) p
                    else p.copy(
                        edgeBanding = edgeBanding ?: p.edgeBanding,
                        grainDirection = grainDirection ?: p.grainDirection,
                        jointType = jointType ?: p.jointType,
                        customColorHex = if (clearCustomColor) null else customColorHex ?: p.customColorHex,
                        surfaceFinishId = if (clearSurfaceFinish) null else surfaceFinishId ?: p.surfaceFinishId
                    )
                }
            )
        } ?: design.spec

        return DesignTemplateGenerator.rebuildDesign(
            design.copy(
                spec = updatedCustomSpec,
                parts = updatedParts,
                partMaterialOverrides = newMatMap,
                partThicknessOverrides = newThickMap,
                partEdgeOverrides = newEdgeMap,
                partGrainOverrides = newGrainMap,
                partJointOverrides = emptyMap(),
                partColorOverrides = newColorMap,
                partFinishOverrides = newFinishMap
            )
        )
    }

    fun applyFinishOverridesBatch(
        design: DesignModel,
        partIds: Set<String>,
        finishSpec: MaterialFinishSpec?,
        applyLinkedCostMaterial: Boolean = false
    ): DesignModel {
        if (partIds.isEmpty()) return design
        val validIds = design.parts.map { it.id }.toSet().intersect(partIds)
        if (validIds.isEmpty()) return design

        var newMatMap = design.partMaterialOverrides
        var newColorMap = design.partColorOverrides
        var newFinishMap = design.partFinishOverrides

        validIds.forEach { pid ->
            if (finishSpec == null) {
                newFinishMap = newFinishMap - pid
                newColorMap = newColorMap - pid
            } else {
                newFinishMap = newFinishMap + (pid to finishSpec.id)
                newColorMap = newColorMap + (pid to finishSpec.baseColorHex)
                if (applyLinkedCostMaterial && finishSpec.linkedMaterialId != null) {
                    newMatMap = newMatMap + (pid to finishSpec.linkedMaterialId)
                }
            }
        }

        val updatedCustomSpec = (design.spec as? ProductSpec.CustomSpec)?.let { cs ->
            cs.copy(
                customParts = cs.customParts.map { p ->
                    if (p.id !in validIds) p
                    else if (finishSpec == null) {
                        p.copy(surfaceFinishId = null, customColorHex = null)
                    } else {
                        p.copy(
                            surfaceFinishId = finishSpec.id,
                            customColorHex = finishSpec.baseColorHex,
                            materialId = if (applyLinkedCostMaterial && finishSpec.linkedMaterialId != null) {
                                finishSpec.linkedMaterialId
                            } else p.materialId
                        )
                    }
                }
            )
        } ?: design.spec

        return DesignTemplateGenerator.rebuildDesign(
            design.copy(
                spec = updatedCustomSpec,
                partMaterialOverrides = newMatMap,
                partColorOverrides = newColorMap,
                partFinishOverrides = newFinishMap
            )
        )
    }

    fun applySuggestion(design: DesignModel, suggestion: ShopRuleSuggestion, rules: List<ShopRule>): ResizeOutcome {
        return when (val spec = design.spec) {
            is ProductSpec.AlmariSpec -> {
                when (suggestion.type) {
                    SuggestionType.DOOR_TOO_WIDE -> {
                        val targetComp = spec.compartments.firstOrNull { it.id == suggestion.targetId }
                            ?: return ResizeOutcome.Success(design)
                        updateCompartmentInternals(
                            design = design,
                            compartmentId = targetComp.id,
                            doorCount = targetComp.doorCount + 1,
                            rules = rules
                        )
                    }
                    SuggestionType.SHELF_SPAN_TOO_LONG -> {
                        addOrCopyCompartment(design = design, sourceCompId = suggestion.targetId, rules = rules)
                    }
                    SuggestionType.PART_EXCEEDS_SHEET -> ResizeOutcome.Success(design)
                }
            }
            is ProductSpec.KitchenCabinetSpec -> {
                when (suggestion.type) {
                    SuggestionType.DOOR_TOO_WIDE -> {
                        val targetUnit = spec.units.firstOrNull { it.id == suggestion.targetId }
                            ?: return ResizeOutcome.Success(design)
                        Phase2ResizeEngine.updateKitchenUnitInternals(
                            design = design,
                            unitId = targetUnit.id,
                            doorCount = targetUnit.doorCount + 1,
                            rules = rules
                        )
                    }
                    SuggestionType.SHELF_SPAN_TOO_LONG -> {
                        Phase2ResizeEngine.addOrCopyKitchenUnit(design = design, copyId = suggestion.targetId, rules = rules)
                    }
                    SuggestionType.PART_EXCEEDS_SHEET -> ResizeOutcome.Success(design)
                }
            }
            is ProductSpec.ShelfRackSpec -> {
                when (suggestion.type) {
                    SuggestionType.SHELF_SPAN_TOO_LONG -> {
                        Phase2ResizeEngine.updateRackGrid(design = design, addCol = true, rules = rules)
                    }
                    else -> ResizeOutcome.Success(design)
                }
            }
            else -> ResizeOutcome.Success(design)
        }
    }
}

class DesignHistoryManager(initial: DesignModel) {
    private val undoStack = ArrayDeque<DesignModel>()
    private val redoStack = ArrayDeque<DesignModel>()
    var current: DesignModel = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commit(next: DesignModel) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > 50) undoStack.removeFirst()
        current = next
        redoStack.clear()
    }

    fun undo(): DesignModel? {
        val prev = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        current = prev
        return current
    }

    fun redo(): DesignModel? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        current = next
        return current
    }

    fun reset(newInitial: DesignModel) {
        undoStack.clear()
        redoStack.clear()
        current = newInitial
    }
}
