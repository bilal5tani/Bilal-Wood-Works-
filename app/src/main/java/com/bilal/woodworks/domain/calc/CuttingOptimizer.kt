package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.ShopRule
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
    val colorIndex: Int = 0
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
    val largestOffcutWidthMm: Double = 0.0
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

data class CuttingOptimizationResult(
    val groups: List<SheetOptimizationGroup>
)

private data class FreeRect(val x: Double, val y: Double, val w: Double, val h: Double)

private data class CutPiece(
    val partId: String,
    val placementKey: String,
    val partName: String,
    val lengthMm: Double,
    val widthMm: Double,
    val grainDirection: GrainDirection,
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

    fun optimize(
        parts: List<WoodPart>,
        rates: Map<String, MaterialRateInfo>,
        defaultRule: ShopRule,
        allowAutoRotateAll: Boolean = false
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
                val safeL = UnitConverter.roundForCuttingList(part.lengthMm)
                val safeW = UnitConverter.roundForCuttingList(part.widthMm)
                val effectiveGrain = if (allowAutoRotateAll) GrainDirection.NONE else part.grainDirection
                repeat(part.quantity.coerceAtLeast(1)) { idx ->
                    val label = if (part.quantity > 1) "${part.name} #${idx + 1}" else part.name
                    allPieces += CutPiece(
                        partId = part.id,
                        placementKey = "${matId}_${thickness.toInt()}_${part.id}#$idx",
                        partName = label,
                        lengthMm = safeL,
                        widthMm = safeW,
                        grainDirection = effectiveGrain,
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

        return CuttingOptimizationResult(resultGroups)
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
                    colorIndex = piece.colorIndex
                )
                targetBin.freeRects.removeAt(rectIndex)
                splitAndMergeFreeRect(targetBin.freeRects, rect, pw, ph, kerf, splitStrategy)
            }
        }

        val totalSheetArea = sheetL * sheetW
        return bins.map { bin ->
            val usedArea = bin.placements.sumOf { it.placedLengthMm * it.placedWidthMm }
            val biggestOffcut = bin.freeRects.maxByOrNull { it.w * it.h }
            PackedSheet(
                sheetNumber = bin.sheetNumber,
                sheetLengthMm = sheetL,
                sheetWidthMm = sheetW,
                edgeTrimMm = trim,
                placements = bin.placements,
                usedAreaSqMm = usedArea,
                leftoverAreaSqMm = (totalSheetArea - usedArea).coerceAtLeast(0.0),
                largestOffcutLengthMm = biggestOffcut?.w ?: 0.0,
                largestOffcutWidthMm = biggestOffcut?.h ?: 0.0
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
