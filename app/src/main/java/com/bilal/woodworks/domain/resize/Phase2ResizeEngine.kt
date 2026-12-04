package com.bilal.woodworks.domain.resize

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import java.util.UUID
import kotlin.math.abs

object Phase2ResizeEngine {

    fun resizeOverall(
        design: DesignModel,
        newWidthMm: Double,
        newHeightMm: Double,
        newDepthMm: Double,
        newThicknessMm: Double,
        rules: List<ShopRule>
    ): ResizeOutcome {
        val rule = rules.firstOrNull { it.materialCategory == MaterialCategory.SHEET }
            ?: ShopRule("default", MaterialCategory.SHEET, newThicknessMm)

        val updatedSpec: ProductSpec = when (val spec = design.spec) {
            is ProductSpec.ChairSpec -> {
                if (newWidthMm < 320.0 || newDepthMm < 320.0 || newHeightMm < 650.0) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(320.0))
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm,
                    seatHeightMm = spec.seatHeightMm.coerceAtMost(newHeightMm - 200.0)
                )
            }

            is ProductSpec.StoolSpec -> {
                if (newWidthMm < 260.0 || newDepthMm < 260.0 || newHeightMm < 300.0) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(260.0))
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm
                )
            }

            is ProductSpec.BedSpec -> {
                if (newWidthMm < 800.0 || newDepthMm < 1600.0 || newHeightMm < 700.0) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(800.0))
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm,
                    bedSizePreset = BedSizePreset.CUSTOM
                )
            }

            is ProductSpec.WindowFrameSpec -> {
                val mullionW = 45.0
                val n = spec.paneWidthsMm.size.coerceAtLeast(1)
                val fixed = 2 * spec.frameWidthMm + (n - 1) * mullionW
                val minPane = 200.0
                val lockedSum = spec.paneWidthsMm.withIndex().filter { it.index in spec.lockedPaneIndices }.sumOf { it.value }
                val unlockedCount = n - spec.lockedPaneIndices.size
                if (unlockedCount <= 0 && abs(newWidthMm - spec.overallWidthMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
                }
                val remaining = newWidthMm - fixed - lockedSum
                val each = if (unlockedCount > 0) remaining / unlockedCount else 0.0
                if (unlockedCount > 0 && each < minPane - 0.05) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(fixed + lockedSum + unlockedCount * minPane))
                }
                val newPanes = spec.paneWidthsMm.mapIndexed { idx, old ->
                    if (idx in spec.lockedPaneIndices) old else each
                }
                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm,
                    paneWidthsMm = newPanes
                )
            }

            is ProductSpec.KitchenCabinetSpec -> {
                val minW = rule.minCompartmentWidthMm
                val boardsTotal = (spec.units.size + 1) * newThicknessMm
                val lockedSum = spec.units.filter { it.isLocked }.sumOf { it.widthMm }
                val unlocked = spec.units.filter { !it.isLocked }
                if (unlocked.isEmpty() && abs(newWidthMm - spec.overallWidthMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
                }
                val remaining = newWidthMm - boardsTotal - lockedSum
                if (unlocked.isNotEmpty()) {
                    val each = remaining / unlocked.size
                    if (each < minW - 0.05) {
                        return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(boardsTotal + lockedSum + unlocked.size * minW))
                    }
                    spec.copy(
                        overallWidthMm = newWidthMm,
                        overallHeightMm = newHeightMm,
                        overallDepthMm = newDepthMm,
                        primaryThicknessMm = newThicknessMm,
                        units = spec.units.map { if (it.isLocked) it else it.copy(widthMm = each) }
                    )
                } else {
                    spec.copy(overallHeightMm = newHeightMm, overallDepthMm = newDepthMm, primaryThicknessMm = newThicknessMm)
                }
            }

            is ProductSpec.ShelfRackSpec -> {
                val minCol = rule.minCompartmentWidthMm
                val minRow = rule.minPanelHeightMm
                val cols = spec.columnWidthsMm.size.coerceAtLeast(1)
                val rows = spec.rowHeightsMm.size.coerceAtLeast(1)

                val colBoards = (cols + 1) * newThicknessMm
                val lockedColSum = spec.columnWidthsMm.withIndex().filter { it.index in spec.lockedColumns }.sumOf { it.value }
                val unlockedCols = cols - spec.lockedColumns.size
                if (unlockedCols <= 0 && abs(newWidthMm - spec.overallWidthMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
                }
                val eachCol = if (unlockedCols > 0) (newWidthMm - colBoards - lockedColSum) / unlockedCols else 0.0
                if (unlockedCols > 0 && eachCol < minCol - 0.05) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(colBoards + lockedColSum + unlockedCols * minCol))
                }

                val rowBoards = (rows + 1) * newThicknessMm
                val lockedRowSum = spec.rowHeightsMm.withIndex().filter { it.index in spec.lockedRows }.sumOf { it.value }
                val unlockedRows = rows - spec.lockedRows.size
                if (unlockedRows <= 0 && abs(newHeightMm - spec.overallHeightMm) > 0.1) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)
                }
                val eachRow = if (unlockedRows > 0) (newHeightMm - rowBoards - lockedRowSum) / unlockedRows else 0.0
                if (unlockedRows > 0 && eachRow < minRow - 0.05) {
                    return ResizeOutcome.Blocked(ResizeBlockedReason.OverallSizeTooSmall(rowBoards + lockedRowSum + unlockedRows * minRow))
                }

                spec.copy(
                    overallWidthMm = newWidthMm,
                    overallHeightMm = newHeightMm,
                    overallDepthMm = newDepthMm,
                    primaryThicknessMm = newThicknessMm,
                    columnWidthsMm = spec.columnWidthsMm.mapIndexed { i, old -> if (i in spec.lockedColumns) old else eachCol },
                    rowHeightsMm = spec.rowHeightsMm.mapIndexed { i, old -> if (i in spec.lockedRows) old else eachRow }
                )
            }

            else -> return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    // --- Kitchen Cabinet Unit Select & Sync ---

    fun resizeKitchenUnitWidth(design: DesignModel, unitId: String, newWidthMm: Double, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.KitchenCabinetSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minW = rules.firstOrNull()?.minCompartmentWidthMm ?: 250.0
        val target = spec.units.firstOrNull { it.id == unitId } ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (newWidthMm < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth(target.label, minW))

        val otherUnlocked = spec.units.filter { it.id != unitId && !it.isLocked }
        if (otherUnlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)

        val boards = (spec.units.size + 1) * spec.primaryThicknessMm
        val otherLocked = spec.units.filter { it.id != unitId && it.isLocked }.sumOf { it.widthMm }
        val eachOther = (spec.overallWidthMm - boards - newWidthMm - otherLocked) / otherUnlocked.size
        if (eachOther < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth(otherUnlocked.first().label, minW))

        val updated = spec.units.map { u ->
            when {
                u.id == unitId -> u.copy(widthMm = newWidthMm)
                u.isLocked -> u
                else -> u.copy(widthMm = eachOther)
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(units = updated)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun toggleKitchenUnitLock(design: DesignModel, unitId: String): DesignModel {
        val spec = design.spec as? ProductSpec.KitchenCabinetSpec ?: return design
        val updated = spec.units.map { if (it.id == unitId) it.copy(isLocked = !it.isLocked) else it }
        return DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(units = updated)))
    }

    fun addOrCopyKitchenUnit(design: DesignModel, copyId: String?, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.KitchenCabinetSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minW = rules.firstOrNull()?.minCompartmentWidthMm ?: 250.0
        val unlocked = spec.units.filter { !it.isLocked }
        if (unlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)

        val newCount = spec.units.size + 1
        val boards = (newCount + 1) * spec.primaryThicknessMm
        val lockedSum = spec.units.filter { it.isLocked }.sumOf { it.widthMm }
        val each = (spec.overallWidthMm - boards - lockedSum) / (unlocked.size + 1)
        if (each < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("New Unit", minW))

        val src = copyId?.let { id -> spec.units.firstOrNull { it.id == id } }
        val newUnit = KitchenUnitSpec(
            id = "ku_${UUID.randomUUID().toString().take(6)}",
            label = "Unit $newCount",
            widthMm = each,
            shelvesCount = src?.shelvesCount ?: 1,
            drawersCount = src?.drawersCount ?: 1,
            hasDoors = src?.hasDoors ?: true,
            doorCount = src?.doorCount ?: 1,
            isSinkUnit = src?.isSinkUnit ?: false
        )
        val list = spec.units.map { if (it.isLocked) it else it.copy(widthMm = each) } + newUnit
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(units = list)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun removeKitchenUnit(design: DesignModel, unitId: String, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.KitchenCabinetSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (spec.units.size <= 1) return ResizeOutcome.Blocked(ResizeBlockedReason.CannotRemoveLastCompartment)
        val rem = spec.units.filterNot { it.id == unitId }
        val unlocked = rem.filter { !it.isLocked }
        if (unlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)

        val boards = (rem.size + 1) * spec.primaryThicknessMm
        val lockedSum = rem.filter { it.isLocked }.sumOf { it.widthMm }
        val each = (spec.overallWidthMm - boards - lockedSum) / unlocked.size
        val list = rem.mapIndexed { idx, u ->
            val renamed = u.copy(label = "Unit ${idx + 1}")
            if (renamed.isLocked) renamed else renamed.copy(widthMm = each)
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(units = list)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateKitchenUnitInternals(
        design: DesignModel,
        unitId: String,
        shelves: Int? = null,
        drawers: Int? = null,
        hasDoors: Boolean? = null,
        doorCount: Int? = null,
        overhangMm: Double? = null,
        countertopThickMm: Double? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.KitchenCabinetSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val updatedUnits = spec.units.map { u ->
            if (u.id == unitId) {
                u.copy(
                    shelvesCount = (shelves ?: u.shelvesCount).coerceIn(0, 6),
                    drawersCount = (drawers ?: u.drawersCount).coerceIn(0, 5),
                    hasDoors = hasDoors ?: u.hasDoors,
                    doorCount = (doorCount ?: u.doorCount).coerceIn(1, 2)
                )
            } else u
        }
        val updatedSpec = spec.copy(
            units = updatedUnits,
            countertopOverhangMm = (overhangMm ?: spec.countertopOverhangMm).coerceIn(0.0, 100.0),
            countertopThicknessMm = (countertopThickMm ?: spec.countertopThicknessMm).coerceIn(16.0, 60.0)
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    // --- Shelf Rack Columns & Rows Select & Sync ---

    fun resizeRackColumnWidth(design: DesignModel, colIdx: Int, newWidthMm: Double, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.ShelfRackSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minW = rules.firstOrNull()?.minCompartmentWidthMm ?: 200.0
        if (colIdx !in spec.columnWidthsMm.indices) return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (newWidthMm < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("Column ${colIdx + 1}", minW))

        val otherUnlocked = spec.columnWidthsMm.indices.filter { it != colIdx && it !in spec.lockedColumns }
        if (otherUnlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)

        val boards = (spec.columnWidthsMm.size + 1) * spec.primaryThicknessMm
        val otherLocked = spec.columnWidthsMm.withIndex().filter { it.index != colIdx && it.index in spec.lockedColumns }.sumOf { it.value }
        val each = (spec.overallWidthMm - boards - newWidthMm - otherLocked) / otherUnlocked.size
        if (each < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("Column ${otherUnlocked.first() + 1}", minW))

        val newCols = spec.columnWidthsMm.mapIndexed { idx, old ->
            when {
                idx == colIdx -> newWidthMm
                idx in spec.lockedColumns -> old
                else -> each
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(columnWidthsMm = newCols)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun resizeRackRowHeight(design: DesignModel, rowIdx: Int, newHeightMm: Double, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.ShelfRackSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minH = rules.firstOrNull()?.minPanelHeightMm ?: 180.0
        if (rowIdx !in spec.rowHeightsMm.indices) return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (newHeightMm < minH - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(rowIdx + 1, minH))

        val otherUnlocked = spec.rowHeightsMm.indices.filter { it != rowIdx && it !in spec.lockedRows }
        if (otherUnlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)

        val boards = (spec.rowHeightsMm.size + 1) * spec.primaryThicknessMm
        val otherLocked = spec.rowHeightsMm.withIndex().filter { it.index != rowIdx && it.index in spec.lockedRows }.sumOf { it.value }
        val each = (spec.overallHeightMm - boards - newHeightMm - otherLocked) / otherUnlocked.size
        if (each < minH - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(otherUnlocked.first() + 1, minH))

        val newRows = spec.rowHeightsMm.mapIndexed { idx, old ->
            when {
                idx == rowIdx -> newHeightMm
                idx in spec.lockedRows -> old
                else -> each
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(rowHeightsMm = newRows)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateRackGrid(
        design: DesignModel,
        addCol: Boolean = false,
        removeColIdx: Int? = null,
        addRow: Boolean = false,
        removeRowIdx: Int? = null,
        toggleLockColIdx: Int? = null,
        toggleLockRowIdx: Int? = null,
        hasBackPanel: Boolean? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.ShelfRackSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minW = rules.firstOrNull()?.minCompartmentWidthMm ?: 200.0
        val minH = rules.firstOrNull()?.minPanelHeightMm ?: 180.0

        var cols = spec.columnWidthsMm
        var lockedCols = spec.lockedColumns
        var rows = spec.rowHeightsMm
        var lockedRows = spec.lockedRows

        if (toggleLockColIdx != null) {
            lockedCols = if (toggleLockColIdx in lockedCols) lockedCols - toggleLockColIdx else lockedCols + toggleLockColIdx
        }
        if (toggleLockRowIdx != null) {
            lockedRows = if (toggleLockRowIdx in lockedRows) lockedRows - toggleLockRowIdx else lockedRows + toggleLockRowIdx
        }

        if (addCol) {
            val newN = cols.size + 1
            val unlocked = cols.indices.count { it !in lockedCols }
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
            val boards = (newN + 1) * spec.primaryThicknessMm
            val lockedSum = cols.withIndex().filter { it.index in lockedCols }.sumOf { it.value }
            val each = (spec.overallWidthMm - boards - lockedSum) / (unlocked + 1)
            if (each < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("New Col", minW))
            cols = cols.mapIndexed { i, v -> if (i in lockedCols) v else each } + each
        }
        if (removeColIdx != null) {
            if (cols.size <= 1) return ResizeOutcome.Blocked(ResizeBlockedReason.CannotRemoveLastCompartment)
            val newN = cols.size - 1
            val keptIndices = cols.indices.filter { it != removeColIdx }
            val newLocked = keptIndices.mapIndexedNotNull { newI, oldI -> if (oldI in lockedCols) newI else null }.toSet()
            val unlocked = newN - newLocked.size
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
            val boards = (newN + 1) * spec.primaryThicknessMm
            val lockedSum = keptIndices.mapIndexedNotNull { newI, oldI -> if (newI in newLocked) cols[oldI] else null }.sum()
            val each = (spec.overallWidthMm - boards - lockedSum) / unlocked
            cols = keptIndices.mapIndexed { newI, oldI -> if (newI in newLocked) cols[oldI] else each }
            lockedCols = newLocked
        }

        if (addRow) {
            val newN = rows.size + 1
            val unlocked = rows.indices.count { it !in lockedRows }
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)
            val boards = (newN + 1) * spec.primaryThicknessMm
            val lockedSum = rows.withIndex().filter { it.index in lockedRows }.sumOf { it.value }
            val each = (spec.overallHeightMm - boards - lockedSum) / (unlocked + 1)
            if (each < minH - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumPanelHeight(newN, minH))
            rows = rows.mapIndexed { i, v -> if (i in lockedRows) v else each } + each
        }
        if (removeRowIdx != null) {
            if (rows.size <= 1) return ResizeOutcome.Blocked(ResizeBlockedReason.CannotRemoveLastCompartment)
            val newN = rows.size - 1
            val keptIndices = rows.indices.filter { it != removeRowIdx }
            val newLocked = keptIndices.mapIndexedNotNull { newI, oldI -> if (oldI in lockedRows) newI else null }.toSet()
            val unlocked = newN - newLocked.size
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedPanel)
            val boards = (newN + 1) * spec.primaryThicknessMm
            val lockedSum = keptIndices.mapIndexedNotNull { newI, oldI -> if (newI in newLocked) rows[oldI] else null }.sum()
            val each = (spec.overallHeightMm - boards - lockedSum) / unlocked
            rows = keptIndices.mapIndexed { newI, oldI -> if (newI in newLocked) rows[oldI] else each }
            lockedRows = newLocked
        }

        val updated = spec.copy(
            columnWidthsMm = cols,
            lockedColumns = lockedCols,
            rowHeightsMm = rows,
            lockedRows = lockedRows,
            hasBackPanel = hasBackPanel ?: spec.hasBackPanel
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    // --- Window Frame Panes Select & Sync ---

    fun resizeWindowPaneWidth(design: DesignModel, paneIdx: Int, newWidthMm: Double, rules: List<ShopRule>): ResizeOutcome {
        val spec = design.spec as? ProductSpec.WindowFrameSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val minW = 200.0
        if (paneIdx !in spec.paneWidthsMm.indices) return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (newWidthMm < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("Pane ${paneIdx + 1}", minW))

        val otherUnlocked = spec.paneWidthsMm.indices.filter { it != paneIdx && it !in spec.lockedPaneIndices }
        if (otherUnlocked.isEmpty()) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)

        val mullionW = 45.0
        val fixed = 2 * spec.frameWidthMm + (spec.paneWidthsMm.size - 1) * mullionW
        val otherLocked = spec.paneWidthsMm.withIndex().filter { it.index != paneIdx && it.index in spec.lockedPaneIndices }.sumOf { it.value }
        val each = (spec.overallWidthMm - fixed - newWidthMm - otherLocked) / otherUnlocked.size
        if (each < minW - 0.05) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("Pane ${otherUnlocked.first() + 1}", minW))

        val newPanes = spec.paneWidthsMm.mapIndexed { idx, old ->
            when {
                idx == paneIdx -> newWidthMm
                idx in spec.lockedPaneIndices -> old
                else -> each
            }
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(paneWidthsMm = newPanes)))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateWindowConfig(
        design: DesignModel,
        addPane: Boolean = false,
        removePaneIdx: Int? = null,
        toggleLockPaneIdx: Int? = null,
        hasGlass: Boolean? = null,
        hasJali: Boolean? = null,
        hasGrill: Boolean? = null,
        grillBarsCount: Int? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.WindowFrameSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        var panes = spec.paneWidthsMm
        var locked = spec.lockedPaneIndices
        val mullionW = 45.0

        if (toggleLockPaneIdx != null) {
            locked = if (toggleLockPaneIdx in locked) locked - toggleLockPaneIdx else locked + toggleLockPaneIdx
        }
        if (addPane) {
            val newN = panes.size + 1
            val unlocked = panes.indices.count { it !in locked }
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
            val fixed = 2 * spec.frameWidthMm + (newN - 1) * mullionW
            val lockedSum = panes.withIndex().filter { it.index in locked }.sumOf { it.value }
            val each = (spec.overallWidthMm - fixed - lockedSum) / (unlocked + 1)
            if (each < 200.0) return ResizeOutcome.Blocked(ResizeBlockedReason.BelowMinimumWidth("New Pane", 200.0))
            panes = panes.mapIndexed { i, v -> if (i in locked) v else each } + each
        }
        if (removePaneIdx != null) {
            if (panes.size <= 1) return ResizeOutcome.Blocked(ResizeBlockedReason.CannotRemoveLastCompartment)
            val newN = panes.size - 1
            val kept = panes.indices.filter { it != removePaneIdx }
            val newLocked = kept.mapIndexedNotNull { ni, oi -> if (oi in locked) ni else null }.toSet()
            val unlocked = newN - newLocked.size
            if (unlocked == 0) return ResizeOutcome.Blocked(ResizeBlockedReason.NoUnlockedCompartment)
            val fixed = 2 * spec.frameWidthMm + (newN - 1) * mullionW
            val lockedSum = kept.mapIndexedNotNull { ni, oi -> if (ni in newLocked) panes[oi] else null }.sum()
            val each = (spec.overallWidthMm - fixed - lockedSum) / unlocked
            panes = kept.mapIndexed { ni, oi -> if (ni in newLocked) panes[oi] else each }
            locked = newLocked
        }

        val updated = spec.copy(
            paneWidthsMm = panes,
            lockedPaneIndices = locked,
            hasGlass = hasGlass ?: spec.hasGlass,
            hasJali = hasJali ?: spec.hasJali,
            hasGrill = hasGrill ?: spec.hasGrill,
            grillBarsCount = (grillBarsCount ?: spec.grillBarsCount).coerceIn(0, 12)
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    // --- Chair, Stool, Bed Config Updates ---

    fun updateChairConfig(
        design: DesignModel,
        seatHeightMm: Double? = null,
        backStyle: ChairBackStyle? = null,
        slatsCount: Int? = null,
        hasArms: Boolean? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.ChairSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val updated = spec.copy(
            seatHeightMm = (seatHeightMm ?: spec.seatHeightMm).coerceIn(300.0, spec.overallHeightMm - 180.0),
            backStyle = backStyle ?: spec.backStyle,
            slatsCount = (slatsCount ?: spec.slatsCount).coerceIn(1, 7),
            hasArms = hasArms ?: spec.hasArms
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateStoolConfig(
        design: DesignModel,
        seatShape: StoolSeatShape? = null,
        legCount: Int? = null,
        hasSupportRails: Boolean? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.StoolSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val updated = spec.copy(
            seatShape = seatShape ?: spec.seatShape,
            legCount = if (legCount == 3) 3 else 4,
            hasSupportRails = hasSupportRails ?: spec.hasSupportRails
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun updateBedConfig(
        design: DesignModel,
        preset: BedSizePreset? = null,
        headboardStyle: BedBoardStyle? = null,
        footboardStyle: BedBoardStyle? = null,
        slatsCount: Int? = null,
        storageDrawersCount: Int? = null,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.BedSpec ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val newW = when (preset) {
            BedSizePreset.SINGLE -> 914.4
            BedSizePreset.QUEEN -> 1524.0
            BedSizePreset.KING -> 1828.8
            else -> spec.overallWidthMm
        }
        val newL = when (preset) {
            BedSizePreset.SINGLE, BedSizePreset.QUEEN, BedSizePreset.KING -> 2032.0
            else -> spec.overallDepthMm
        }
        val updated = spec.copy(
            overallWidthMm = newW,
            overallDepthMm = newL,
            bedSizePreset = preset ?: spec.bedSizePreset,
            headboardStyle = headboardStyle ?: spec.headboardStyle,
            footboardStyle = footboardStyle ?: spec.footboardStyle,
            slatsCount = (slatsCount ?: spec.slatsCount).coerceIn(4, 20),
            storageDrawersCount = (storageDrawersCount ?: spec.storageDrawersCount).coerceIn(0, 4)
        )
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }
}
