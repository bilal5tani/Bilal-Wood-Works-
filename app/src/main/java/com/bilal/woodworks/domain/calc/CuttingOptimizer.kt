package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.ChoolJointAssignment
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.ShopRule
import com.bilal.woodworks.domain.model.JointSummaryGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class SheetPlacement(
    val partId: String,
    val partName: String,
    val xMm: Double,
    val yMm: Double,
    val placedLengthMm: Double,
    val placedWidthMm: Double,
    val rotated: Boolean,
    val placementKey: String = partId,
    val colorIndex: Int = 0,
    val grainDirection: GrainDirection = GrainDirection.ALONG_LENGTH,
    val jointType: JointType = JointType.BUTT
)

data class OffcutRect(
    val xMm: Double,
    val yMm: Double,
    val lengthMm: Double,
    val widthMm: Double
)

data class PackedSheet(
    val sheetNumber: Int,
    val sheetLengthMm: Double,
    val sheetWidthMm: Double,
    val edgeTrimMm: Double,
    val placements: List<SheetPlacement>,
    val usedAreaSqMm: Double,
    val leftoverAreaSqMm: Double,
    val largestOffcutLengthMm: Double = 0.0,
    val largestOffcutWidthMm: Double = 0.0,
    val offcutRects: List<OffcutRect> = emptyList()
) {
    val efficiencyPercent: Int
        get() {
            val total = sheetLengthMm * sheetWidthMm
            return if (total > 0.0) ((usedAreaSqMm / total) * 100.0).toInt().coerceIn(0, 100) else 0
        }
}

data class OversizedPartWarning(
    val partId: String,
    val partName: String,
    val partLengthMm: Double,
    val partWidthMm: Double,
    val usableSheetLengthMm: Double,
    val usableSheetWidthMm: Double
)

data class SheetOptimizationGroup(
    val materialId: String,
    val materialName: String,
    val thicknessMm: Double,
    val sheetLengthMm: Double,
    val sheetWidthMm: Double,
    val sawKerfMm: Double,
    val edgeTrimMm: Double,
    val sheets: List<PackedSheet>,
    val oversizedParts: List<OversizedPartWarning>
) {
    val totalSheets: Int get() = sheets.size
    val totalUsedAreaSqMm: Double get() = sheets.sumOf { it.usedAreaSqMm }
    val totalLeftoverAreaSqMm: Double get() = sheets.sumOf { it.leftoverAreaSqMm }
}

data class LengthPlacement(
    val partId: String,
    val partName: String,
    val startMm: Double,
    val cutLengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double,
    val includesChoolMm: Double = 0.0,
    val placementKey: String = partId,
    val colorIndex: Int = 0,
    val jointType: JointType = JointType.BUTT
)

data class PackedLengthStock(
    val stockNumber: Int,
    val stockLengthMm: Double,
    val edgeTrimMm: Double,
    val placements: List<LengthPlacement>,
    val usedLengthMm: Double,
    val leftoverLengthMm: Double,
    val tailOffcutLengthMm: Double
) {
    val efficiencyPercent: Int
        get() = if (stockLengthMm > 0.0) {
            ((usedLengthMm / stockLengthMm) * 100.0).toInt().coerceIn(0, 100)
        } else 0
}

data class OversizedLengthWarning(
    val partId: String,
    val partName: String,
    val partLengthMm: Double,
    val usableStockLengthMm: Double
)

data class LengthOptimizationGroup(
    val materialId: String,
    val materialName: String,
    val sectionWidthMm: Double,
    val sectionThicknessMm: Double,
    val stockLengthMm: Double,
    val sawKerfMm: Double,
    val edgeTrimMm: Double,
    val stocks: List<PackedLengthStock>,
    val oversizedParts: List<OversizedLengthWarning>
) {
    val totalStocks: Int get() = stocks.size
    val totalUsedLengthMm: Double get() = stocks.sumOf { it.usedLengthMm }
    val totalLeftoverLengthMm: Double get() = stocks.sumOf { it.leftoverLengthMm }
}

data class CuttingOptimizationResult(
    val groups: List<SheetOptimizationGroup>,
    val lengthGroups: List<LengthOptimizationGroup> = emptyList(),
    val jointSummaryGroups: List<JointSummaryGroup> = emptyList()
)

private data class FreeRect(val x: Double, val y: Double, val w: Double, val h: Double)

private data class CutPiece(
    val partId: String,
    val placementKey: String,
    val partName: String,
    val lengthMm: Double,
    val widthMm: Double,
    val grainDirection: GrainDirection,
    val jointType: JointType,
    val colorIndex: Int
)

private enum class PieceSortStrategy {
    AREA_DESC,
    MAX_SIDE_DESC,
    SHORT_SIDE_DESC,
    PERIMETER_DESC
}

private enum class RectScoreStrategy {
    SHORT_SIDE_FIT,
    BEST_AREA_FIT,
    LONG_SIDE_FIT
}

private enum class SplitStrategy {
    MAX_REMAINING_AREA,
    MIN_SHORTER_LEFTOVER
}

private class OpenSheetBin(
    val sheetNumber: Int,
    initialRect: FreeRect
) {
    val freeRects = mutableListOf(initialRect)
    val placements = mutableListOf<SheetPlacement>()
}

object CuttingOptimizer {

    private val STANDARD_TIMBER_FEET = listOf(6, 8, 10, 12)

    fun optimize(
        parts: List<WoodPart>,
        rates: Map<String, MaterialRateInfo>,
        defaultRule: ShopRule,
        allowAutoRotateAll: Boolean = false,
        solidWoodStockLengthFt: Int = 0,
        lockedGrainPartIds: Set<String> = emptySet(),
        choolJointAssignments: List<ChoolJointAssignment> = emptyList(),
        contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM
    ): CuttingOptimizationResult {
        val sheetParts = parts.filter { it.materialCategory == MaterialCategory.SHEET }
        val grouped = sheetParts.groupBy { it.materialId to it.thicknessMm }

        val resultGroups = grouped.map { (key, groupParts) ->
            val (matId, thickness) = key
            val rateInfo = rates[matId]
            val sheetL = rateInfo?.sheetLengthMm ?: defaultRule.sheetLengthMm
            val sheetW = rateInfo?.sheetWidthMm ?: defaultRule.sheetWidthMm
            val kerf = defaultRule.sawKerfMm.coerceAtLeast(0.0)
            val trim = defaultRule.edgeTrimMm.coerceAtLeast(0.0)

            val usableL = (sheetL - 2.0 * trim).coerceAtLeast(50.0)
            val usableW = (sheetW - 2.0 * trim).coerceAtLeast(50.0)

            val allPieces = mutableListOf<CutPiece>()
            var colorCounter = 0
            groupParts.forEach { part ->
                val widthAllowance = if (part.jointType.spec.widthAllowanceFactor > 0.0) {
                    JointRuleEngine.computeCutListAllowanceMm(
                        type = part.jointType,
                        tenonThicknessMm = part.thicknessMm,
                        tenonWidthMm = part.widthMm,
                        mortiseThicknessMm = part.thicknessMm,
                        contactLengthMm = part.lengthMm
                    ).second
                } else 0.0
                val safeL = UnitConverter.roundForCuttingList(part.lengthMm)
                val safeW = UnitConverter.roundForCuttingList(part.widthMm + widthAllowance)
                val effectiveGrain = if (allowAutoRotateAll && part.id !in lockedGrainPartIds) {
                    GrainDirection.NONE
                } else {
                    part.grainDirection
                }
                repeat(part.quantity.coerceAtLeast(1)) { idx ->
                    val label = if (part.quantity > 1) "${part.name} #${idx + 1}" else part.name
                    allPieces += CutPiece(
                        partId = part.id,
                        placementKey = "${matId}_${thickness.toInt()}_${part.id}#$idx",
                        partName = label,
                        lengthMm = safeL,
                        widthMm = safeW,
                        grainDirection = effectiveGrain,
                        jointType = part.jointType,
                        colorIndex = colorCounter++
                    )
                }
            }

            val oversized = mutableListOf<OversizedPartWarning>()
            val validPieces = mutableListOf<CutPiece>()
            allPieces.forEach { piece ->
                if (canFitAnywhere(piece, usableL, usableW)) {
                    validPieces += piece
                } else {
                    oversized += OversizedPartWarning(
                        partId = piece.partId,
                        partName = piece.partName,
                        partLengthMm = piece.lengthMm,
                        partWidthMm = piece.widthMm,
                        usableSheetLengthMm = usableL,
                        usableSheetWidthMm = usableW
                    )
                }
            }

            val sheets = packBestFitMultiStrategy(
                pieces = validPieces,
                sheetL = sheetL,
                sheetW = sheetW,
                usableL = usableL,
                usableW = usableW,
                kerf = kerf,
                trim = trim
            )

            SheetOptimizationGroup(
                materialId = matId,
                materialName = rateInfo?.name ?: matId,
                thicknessMm = thickness,
                sheetLengthMm = sheetL,
                sheetWidthMm = sheetW,
                sawKerfMm = kerf,
                edgeTrimMm = trim,
                sheets = sheets,
                oversizedParts = oversized
            )
        }

        val extractedJoints = FrameJoineryEngine.extractJointsFromParts(
            parts = parts,
            assignments = choolJointAssignments,
            contactToleranceMm = contactToleranceMm
        )
        val lengthGroups = optimizeSolidWoodLengths(
            parts = parts,
            rates = rates,
            defaultRule = defaultRule,
            solidWoodStockLengthFt = solidWoodStockLengthFt,
            extractedJoints = extractedJoints
        )
        val jointSummary = FrameJoineryEngine.summarizeJoints(extractedJoints)

        return CuttingOptimizationResult(
            groups = resultGroups,
            lengthGroups = lengthGroups,
            jointSummaryGroups = jointSummary
        )
    }

    private data class LengthCutPiece(
        val partId: String,
        val placementKey: String,
        val partName: String,
        val cutLengthMm: Double,
        val widthMm: Double,
        val thicknessMm: Double,
        val includesChoolMm: Double,
        val jointType: JointType,
        val colorIndex: Int
    )

    private enum class LengthPackStrategy {
        FIRST_FIT_DECREASING,
        BEST_FIT_DECREASING
    }

    private fun optimizeSolidWoodLengths(
        parts: List<WoodPart>,
        rates: Map<String, MaterialRateInfo>,
        defaultRule: ShopRule,
        solidWoodStockLengthFt: Int,
        extractedJoints: List<FrameChoolJoint>
    ): List<LengthOptimizationGroup> {
        val solidParts = parts.filter {
            it.materialCategory == MaterialCategory.SOLID_WOOD ||
                it.materialCategory == MaterialCategory.EDGE_BANDING
        }
        if (solidParts.isEmpty()) return emptyList()

        val choolDepthByPartId = extractedJoints
            .groupBy { it.tenonPartId }
            .mapValues { (_, list) ->
                list.sumOf { j ->
                    j.computedParams?.cutListExtraLengthMm?.takeIf { it > 0.0 } ?: j.tenonDepthMm
                }
            }

        val kerf = defaultRule.sawKerfMm.coerceAtLeast(0.0)
        val trim = defaultRule.edgeTrimMm.coerceAtLeast(0.0)

        // Group by wood species / linear profile + cross-section (width x thickness in whole mm)
        val grouped = solidParts.groupBy { part ->
            val wKey = kotlin.math.round(part.widthMm).toInt()
            val tKey = kotlin.math.round(part.thicknessMm).toInt()
            Triple(part.materialId, wKey, tKey)
        }

        return grouped.map { (key, groupParts) ->
            val (matId, wInt, tInt) = key
            val rateInfo = rates[matId]
            val secW = wInt.toDouble()
            val secT = tInt.toDouble()
            val isLinearTrimProfile = matId.startsWith("pvc_") || matId.startsWith("edge_")

            val allPieces = mutableListOf<LengthCutPiece>()
            var colorCounter = 0
            groupParts.forEach { part ->
                val cutL = UnitConverter.roundForCuttingList(part.lengthMm)
                val choolMm = choolDepthByPartId[part.id] ?: 0.0
                repeat(part.quantity.coerceAtLeast(1)) { idx ->
                    val label = if (part.quantity > 1) "${part.name} #${idx + 1}" else part.name
                    allPieces += LengthCutPiece(
                        partId = part.id,
                        placementKey = "len_${matId}_${wInt}x${tInt}_${part.id}#$idx",
                        partName = label,
                        cutLengthMm = cutL,
                        widthMm = part.widthMm,
                        thicknessMm = part.thicknessMm,
                        includesChoolMm = choolMm,
                        jointType = part.jointType,
                        colorIndex = colorCounter++
                    )
                }
            }

            val chosenStockLengthMm = if (solidWoodStockLengthFt in STANDARD_TIMBER_FEET) {
                solidWoodStockLengthFt * 304.8
            } else {
                // Auto mode: evaluate 6, 8, 10, 12 ft stock and pick standard length minimizing total waste with fewest oversized parts
                val maxPiece = allPieces.maxOfOrNull { it.cutLengthMm } ?: 0.0
                val fittingFt = STANDARD_TIMBER_FEET.filter { ft ->
                    (ft * 304.8 - 2.0 * trim) >= maxPiece - 0.01
                }
                val candidatesFt = fittingFt.ifEmpty { listOf(STANDARD_TIMBER_FEET.last()) }
                val preferredFt = if (isLinearTrimProfile) 10 else 8
                val bestFt = candidatesFt.maxByOrNull { ft ->
                    val stockMm = ft * 304.8
                    val usable = (stockMm - 2.0 * trim).coerceAtLeast(50.0)
                    val valid = allPieces.filter { it.cutLengthMm <= usable + 0.01 }
                    val packed = packLengthsBestStrategy(valid, stockMm, usable, kerf, trim)
                    val totalUsed = packed.sumOf { it.usedLengthMm }
                    val totalStock = (packed.size * stockMm).coerceAtLeast(1.0)
                    val utilRatio = totalUsed / totalStock
                    val tieBonus = if (ft == preferredFt) 0.015 else 0.0
                    utilRatio + tieBonus
                } ?: preferredFt
                bestFt * 304.8
            }

            val usableStockMm = (chosenStockLengthMm - 2.0 * trim).coerceAtLeast(50.0)
            val oversized = mutableListOf<OversizedLengthWarning>()
            val validPieces = mutableListOf<LengthCutPiece>()
            allPieces.forEach { piece ->
                if (piece.cutLengthMm <= usableStockMm + 0.01) {
                    validPieces += piece
                } else {
                    oversized += OversizedLengthWarning(
                        partId = piece.partId,
                        partName = piece.partName,
                        partLengthMm = piece.cutLengthMm,
                        usableStockLengthMm = usableStockMm
                    )
                }
            }

            val packedStocks = packLengthsBestStrategy(
                pieces = validPieces,
                stockLengthMm = chosenStockLengthMm,
                usableLengthMm = usableStockMm,
                kerf = kerf,
                trim = trim
            )

            LengthOptimizationGroup(
                materialId = matId,
                materialName = rateInfo?.name ?: matId,
                sectionWidthMm = secW,
                sectionThicknessMm = secT,
                stockLengthMm = chosenStockLengthMm,
                sawKerfMm = kerf,
                edgeTrimMm = trim,
                stocks = packedStocks,
                oversizedParts = oversized
            )
        }
    }

    private fun packLengthsBestStrategy(
        pieces: List<LengthCutPiece>,
        stockLengthMm: Double,
        usableLengthMm: Double,
        kerf: Double,
        trim: Double
    ): List<PackedLengthStock> {
        if (pieces.isEmpty()) return emptyList()
        val sorted = pieces.sortedByDescending { it.cutLengthMm }

        var bestResult: List<PackedLengthStock>? = null
        var bestScore: Pair<Int, Double>? = null

        for (strategy in LengthPackStrategy.entries) {
            val bins = mutableListOf<MutableList<LengthCutPiece>>()
            val binUsedWithKerf = mutableListOf<Double>()

            sorted.forEach { piece ->
                var chosenBinIdx = -1
                var bestSlack = Double.MAX_VALUE

                for (i in bins.indices) {
                    val addCost = if (bins[i].isEmpty()) piece.cutLengthMm else kerf + piece.cutLengthMm
                    val remaining = usableLengthMm - binUsedWithKerf[i]
                    if (addCost <= remaining + 0.01) {
                        if (strategy == LengthPackStrategy.FIRST_FIT_DECREASING) {
                            chosenBinIdx = i
                            break
                        } else {
                            val slack = remaining - addCost
                            if (slack < bestSlack) {
                                bestSlack = slack
                                chosenBinIdx = i
                            }
                        }
                    }
                }

                if (chosenBinIdx == -1) {
                    bins += mutableListOf(piece)
                    binUsedWithKerf += piece.cutLengthMm
                } else {
                    val addCost = kerf + piece.cutLengthMm
                    bins[chosenBinIdx].add(piece)
                    binUsedWithKerf[chosenBinIdx] = binUsedWithKerf[chosenBinIdx] + addCost
                }
            }

            val candidate = bins.mapIndexed { idx, binPieces ->
                var cursor = trim
                val placements = binPieces.mapIndexed { pIdx, p ->
                    val start = if (pIdx == 0) cursor else cursor + kerf
                    cursor = start + p.cutLengthMm
                    LengthPlacement(
                        partId = p.partId,
                        partName = p.partName,
                        startMm = start,
                        cutLengthMm = p.cutLengthMm,
                        widthMm = p.widthMm,
                        thicknessMm = p.thicknessMm,
                        includesChoolMm = p.includesChoolMm,
                        placementKey = p.placementKey,
                        colorIndex = p.colorIndex,
                        jointType = p.jointType
                    )
                }
                val usedSum = placements.sumOf { it.cutLengthMm }
                val tailRemaining = ((stockLengthMm - trim) - cursor).coerceAtLeast(0.0)
                PackedLengthStock(
                    stockNumber = idx + 1,
                    stockLengthMm = stockLengthMm,
                    edgeTrimMm = trim,
                    placements = placements,
                    usedLengthMm = usedSum,
                    leftoverLengthMm = (stockLengthMm - usedSum).coerceAtLeast(0.0),
                    tailOffcutLengthMm = tailRemaining
                )
            }

            val concentration = candidate.sumOf { s ->
                val r = s.usedLengthMm / stockLengthMm.coerceAtLeast(1.0)
                r * r
            }
            val score = candidate.size to concentration
            val cur = bestScore
            if (cur == null ||
                score.first < cur.first ||
                (score.first == cur.first && score.second > cur.second + 1e-5)
            ) {
                bestScore = score
                bestResult = candidate
            }
        }
        return bestResult ?: emptyList()
    }

    private fun canFitAnywhere(piece: CutPiece, usableL: Double, usableW: Double): Boolean {
        return when (piece.grainDirection) {
            GrainDirection.ALONG_LENGTH -> piece.lengthMm <= usableL + 0.01 && piece.widthMm <= usableW + 0.01
            GrainDirection.ALONG_WIDTH -> piece.widthMm <= usableL + 0.01 && piece.lengthMm <= usableW + 0.01
            GrainDirection.NONE -> (piece.lengthMm <= usableL + 0.01 && piece.widthMm <= usableW + 0.01) ||
                (piece.widthMm <= usableL + 0.01 && piece.lengthMm <= usableW + 0.01)
        }
    }

    private fun packBestFitMultiStrategy(
        pieces: List<CutPiece>,
        sheetL: Double,
        sheetW: Double,
        usableL: Double,
        usableW: Double,
        kerf: Double,
        trim: Double
    ): List<PackedSheet> {
        if (pieces.isEmpty()) return emptyList()

        var bestSheets: List<PackedSheet>? = null
        var bestScore: Triple<Int, Double, Double>? = null
        val totalSheetArea = (sheetL * sheetW).coerceAtLeast(1.0)

        for (sortStrategy in PieceSortStrategy.entries) {
            val ordered = sortPieces(pieces, sortStrategy)
            for (rectStrategy in RectScoreStrategy.entries) {
                for (splitStrategy in SplitStrategy.entries) {
                    val candidate = packOpenBinsGuillotine(
                        pieces = ordered,
                        sheetL = sheetL,
                        sheetW = sheetW,
                        usableL = usableL,
                        usableW = usableW,
                        kerf = kerf,
                        trim = trim,
                        rectStrategy = rectStrategy,
                        splitStrategy = splitStrategy
                    )

                    val sheetCount = candidate.size
                    val fillConcentration = candidate.sumOf { sheet ->
                        val ratio = sheet.usedAreaSqMm / totalSheetArea
                        ratio * ratio
                    }
                    val lastOffcut = candidate.lastOrNull()?.let {
                        it.largestOffcutLengthMm * it.largestOffcutWidthMm
                    } ?: 0.0

                    val score = Triple(sheetCount, fillConcentration, lastOffcut)
                    val curBest = bestScore
                    val isBetter = curBest == null ||
                        score.first < curBest.first ||
                        (score.first == curBest.first && score.second > curBest.second + 1e-5) ||
                        (score.first == curBest.first && abs(score.second - curBest.second) <= 1e-5 && score.third > curBest.third)

                    if (isBetter) {
                        bestScore = score
                        bestSheets = candidate
                    }
                }
            }
        }
        return bestSheets ?: emptyList()
    }

    private fun sortPieces(pieces: List<CutPiece>, strategy: PieceSortStrategy): List<CutPiece> {
        return when (strategy) {
            PieceSortStrategy.AREA_DESC -> pieces.sortedByDescending { it.lengthMm * it.widthMm * 1000.0 + max(it.lengthMm, it.widthMm) }
            PieceSortStrategy.MAX_SIDE_DESC -> pieces.sortedByDescending { max(it.lengthMm, it.widthMm) * 10000.0 + it.lengthMm * it.widthMm }
            PieceSortStrategy.SHORT_SIDE_DESC -> pieces.sortedByDescending { min(it.lengthMm, it.widthMm) * 10000.0 + max(it.lengthMm, it.widthMm) }
            PieceSortStrategy.PERIMETER_DESC -> pieces.sortedByDescending { (it.lengthMm + it.widthMm) * 1000.0 + it.lengthMm * it.widthMm }
        }
    }

    private fun packOpenBinsGuillotine(
        pieces: List<CutPiece>,
        sheetL: Double,
        sheetW: Double,
        usableL: Double,
        usableW: Double,
        kerf: Double,
        trim: Double,
        rectStrategy: RectScoreStrategy,
        splitStrategy: SplitStrategy
    ): List<PackedSheet> {
        val bins = mutableListOf<OpenSheetBin>()

        for (piece in pieces) {
            var chosenBinIndex = -1
            var chosenMatch: RectMatch? = null

            // Check existing open bins in order (First-Fit / Best-Rect within earliest sheet that fits)
            for (bIdx in bins.indices) {
                val match = findBestRect(bins[bIdx].freeRects, piece, rectStrategy)
                if (match != null) {
                    chosenBinIndex = bIdx
                    chosenMatch = match
                    break
                }
            }

            if (chosenBinIndex == -1 || chosenMatch == null) {
                val newBin = OpenSheetBin(
                    sheetNumber = bins.size + 1,
                    initialRect = FreeRect(trim, trim, usableL, usableW)
                )
                bins += newBin
                chosenBinIndex = bins.lastIndex
                chosenMatch = findBestRect(newBin.freeRects, piece, rectStrategy)
            }

            if (chosenMatch != null) {
                val targetBin = bins[chosenBinIndex]
                val (rectIndex, rect, pw, ph, rotated) = chosenMatch
                targetBin.placements += SheetPlacement(
                    partId = piece.partId,
                    partName = piece.partName,
                    xMm = rect.x,
                    yMm = rect.y,
                    placedLengthMm = pw,
                    placedWidthMm = ph,
                    rotated = rotated,
                    placementKey = piece.placementKey,
                    colorIndex = piece.colorIndex,
                    grainDirection = piece.grainDirection,
                    jointType = piece.jointType
                )
                targetBin.freeRects.removeAt(rectIndex)
                splitAndMergeFreeRect(targetBin.freeRects, rect, pw, ph, kerf, splitStrategy)
            }
        }

        val totalSheetArea = sheetL * sheetW
        return bins.map { bin ->
            val usedArea = bin.placements.sumOf { it.placedLengthMm * it.placedWidthMm }
            val biggestOffcut = bin.freeRects.maxByOrNull { it.w * it.h }
            val visibleOffcuts = bin.freeRects
                .filter { it.w >= 30.0 && it.h >= 30.0 }
                .sortedByDescending { it.w * it.h }
                .map { OffcutRect(xMm = it.x, yMm = it.y, lengthMm = it.w, widthMm = it.h) }
            PackedSheet(
                sheetNumber = bin.sheetNumber,
                sheetLengthMm = sheetL,
                sheetWidthMm = sheetW,
                edgeTrimMm = trim,
                placements = bin.placements,
                usedAreaSqMm = usedArea,
                leftoverAreaSqMm = (totalSheetArea - usedArea).coerceAtLeast(0.0),
                largestOffcutLengthMm = biggestOffcut?.w ?: 0.0,
                largestOffcutWidthMm = biggestOffcut?.h ?: 0.0,
                offcutRects = visibleOffcuts
            )
        }
    }

    private fun splitAndMergeFreeRect(
        freeRects: MutableList<FreeRect>,
        rect: FreeRect,
        pw: Double,
        ph: Double,
        kerf: Double,
        splitStrategy: SplitStrategy
    ) {
        val rightW = (rect.w - pw - kerf).coerceAtLeast(0.0)
        val bottomH = (rect.h - ph - kerf).coerceAtLeast(0.0)

        val splitVertically = when (splitStrategy) {
            SplitStrategy.MAX_REMAINING_AREA -> rightW * rect.h >= bottomH * rect.w
            SplitStrategy.MIN_SHORTER_LEFTOVER -> rightW <= bottomH
        }

        if (splitVertically) {
            if (rightW > 5.0) {
                freeRects += FreeRect(rect.x + pw + kerf, rect.y, rightW, rect.h)
            }
            if (bottomH > 5.0) {
                freeRects += FreeRect(rect.x, rect.y + ph + kerf, pw, bottomH)
            }
        } else {
            if (bottomH > 5.0) {
                freeRects += FreeRect(rect.x, rect.y + ph + kerf, rect.w, bottomH)
            }
            if (rightW > 5.0) {
                freeRects += FreeRect(rect.x + pw + kerf, rect.y, rightW, ph)
            }
        }

        mergeFreeRects(freeRects)
    }

    private fun mergeFreeRects(freeRects: MutableList<FreeRect>) {
        var merged = true
        while (merged && freeRects.size > 1) {
            merged = false
            outer@ for (i in 0 until freeRects.size) {
                val a = freeRects[i]
                for (j in i + 1 until freeRects.size) {
                    val b = freeRects[j]
                    // Horizontally adjacent with matching height & Y
                    if (abs(a.y - b.y) < 0.05 && abs(a.h - b.h) < 0.05) {
                        if (abs(a.x + a.w - b.x) < 0.05) {
                            freeRects[i] = FreeRect(a.x, a.y, a.w + b.w, a.h)
                            freeRects.removeAt(j)
                            merged = true
                            break@outer
                        }
                        if (abs(b.x + b.w - a.x) < 0.05) {
                            freeRects[i] = FreeRect(b.x, b.y, a.w + b.w, a.h)
                            freeRects.removeAt(j)
                            merged = true
                            break@outer
                        }
                    }
                    // Vertically adjacent with matching width & X
                    if (abs(a.x - b.x) < 0.05 && abs(a.w - b.w) < 0.05) {
                        if (abs(a.y + a.h - b.y) < 0.05) {
                            freeRects[i] = FreeRect(a.x, a.y, a.w, a.h + b.h)
                            freeRects.removeAt(j)
                            merged = true
                            break@outer
                        }
                        if (abs(b.y + b.h - a.y) < 0.05) {
                            freeRects[i] = FreeRect(b.x, b.y, a.w, a.h + b.h)
                            freeRects.removeAt(j)
                            merged = true
                            break@outer
                        }
                    }
                }
            }
        }
    }

    private data class RectMatch(
        val rectIndex: Int,
        val rect: FreeRect,
        val placedW: Double,
        val placedH: Double,
        val rotated: Boolean,
        val scorePrimary: Double,
        val scoreSecondary: Double
    )

    private fun findBestRect(
        freeRects: List<FreeRect>,
        piece: CutPiece,
        strategy: RectScoreStrategy
    ): RectMatch? {
        var best: RectMatch? = null

        val orientations = when (piece.grainDirection) {
            GrainDirection.ALONG_LENGTH -> listOf(Triple(piece.lengthMm, piece.widthMm, false))
            GrainDirection.ALONG_WIDTH -> listOf(Triple(piece.widthMm, piece.lengthMm, true))
            GrainDirection.NONE -> listOf(
                Triple(piece.lengthMm, piece.widthMm, false),
                Triple(piece.widthMm, piece.lengthMm, true)
            )
        }

        freeRects.forEachIndexed { idx, rect ->
            orientations.forEach { (pw, ph, rotated) ->
                if (pw <= rect.w + 0.01 && ph <= rect.h + 0.01) {
                    val leftOverW = (rect.w - pw).coerceAtLeast(0.0)
                    val leftOverH = (rect.h - ph).coerceAtLeast(0.0)
                    val areaWaste = (rect.w * rect.h - pw * ph).coerceAtLeast(0.0)
                    val shortFit = min(leftOverW, leftOverH)
                    val longFit = max(leftOverW, leftOverH)

                    val (s1, s2) = when (strategy) {
                        RectScoreStrategy.SHORT_SIDE_FIT -> shortFit to longFit
                        RectScoreStrategy.BEST_AREA_FIT -> areaWaste to shortFit
                        RectScoreStrategy.LONG_SIDE_FIT -> longFit to shortFit
                    }
                    // Slight preference for non-rotated if equal score
                    val rotTie = if (rotated) 0.01 else 0.0
                    val candidate = RectMatch(idx, rect, pw, ph, rotated, s1 + rotTie, s2)
                    if (best == null ||
                        candidate.scorePrimary < best!!.scorePrimary - 1e-4 ||
                        (abs(candidate.scorePrimary - best!!.scorePrimary) <= 1e-4 && candidate.scoreSecondary < best!!.scoreSecondary)
                    ) {
                        best = candidate
                    }
                }
            }
        }
        return best
    }
}
