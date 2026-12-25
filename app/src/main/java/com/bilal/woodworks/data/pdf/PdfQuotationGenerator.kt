package com.bilal.woodworks.data.pdf

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.calc.CostBreakdown
import com.bilal.woodworks.domain.calc.CuttingOptimizationResult
import com.bilal.woodworks.domain.calc.PackedLengthStock
import com.bilal.woodworks.domain.calc.PackedSheet
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class QuotationPdfType {
    CLIENT,
    WORKSHOP
}

object PdfQuotationGenerator {

    private const val PAGE_W = 595 // A4 width in pt
    private const val PAGE_H = 842 // A4 height in pt
    private const val MARGIN = 36f

    fun generatePdf(
        context: Context,
        pdfType: QuotationPdfType,
        settings: AppSettings,
        design: DesignModel,
        breakdown: CostBreakdown,
        cuttingResult: CuttingOptimizationResult,
        unitSystem: UnitSystem,
        client: ClientEntity?,
        order: OrderEntity?,
        advancePaid: Double,
        previewImagePath: String?,
        terms: String
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1F14")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A4A25")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1F14")
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B5342")
            textSize = 9.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7C4AE")
            strokeWidth = 1f
        }
        val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBF6EE")
            style = Paint.Style.FILL
        }

        // Header Box
        canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 66f, accentFill)
        settings.shopLogoPath?.let { path ->
            val logoBmp = runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            if (logoBmp != null) {
                val dst = RectF(MARGIN + 8f, y + 8f, MARGIN + 58f, y + 58f)
                canvas.drawBitmap(logoBmp, null, dst, null)
            }
        }
        val headerLeft = if (settings.shopLogoPath != null) MARGIN + 68f else MARGIN + 12f
        canvas.drawText(settings.shopName, headerLeft, y + 24f, titlePaint)
        canvas.drawText("${settings.shopPhone}  |  ${settings.shopAddress}", headerLeft, y + 42f, mutedPaint)
        val badgeText = if (pdfType == QuotationPdfType.CLIENT) "CLIENT QUOTATION" else "WORKSHOP JOB SHEET"
        canvas.drawText(badgeText, PAGE_W - MARGIN - 135f, y + 24f, subtitlePaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
        canvas.drawText("Date: $dateStr", PAGE_W - MARGIN - 135f, y + 42f, mutedPaint)
        y += 82f

        // Client & Design summary
        canvas.drawText("Design: ${design.title} (${design.productType.name.replace('_', ' ')})", MARGIN, y, subtitlePaint)
        y += 16f
        val dimSummary = "Size (W × H × D): ${UnitConverter.format(design.spec.overallWidthMm, unitSystem)} × " +
            "${UnitConverter.format(design.spec.overallHeightMm, unitSystem)} × " +
            "${UnitConverter.format(design.spec.overallDepthMm, unitSystem)}"
        canvas.drawText(dimSummary, MARGIN, y, bodyPaint)
        y += 16f

        if (client != null) {
            canvas.drawText("Client: ${client.name}  |  ${client.phone}", MARGIN, y, bodyPaint)
            y += 14f
            if (client.address.isNotBlank()) {
                canvas.drawText("Address: ${client.address}", MARGIN, y, mutedPaint)
                y += 14f
            }
        }
        order?.deliveryDateMillis?.let { millis ->
            val delDate = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
            canvas.drawText("Delivery Date: $delDate  |  Status: ${order.status.name}", MARGIN, y, bodyPaint)
            y += 16f
        }
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 14f

        // Optional 3D Snapshot Image
        previewImagePath?.let { path ->
            val bmp = runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            if (bmp != null) {
                val imgH = 160f
                val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                val imgW = (imgH * aspect).coerceAtMost(PAGE_W - 2 * MARGIN)
                val left = (PAGE_W - imgW) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, y, left + imgW, y + imgH), null)
                y += imgH + 14f
            }
        }

        fun newPageIfNeeded(needed: Float) {
            if (y + needed > PAGE_H - MARGIN) {
                doc.finishPage(page)
                val nextInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, doc.pages.size + 1).create()
                page = doc.startPage(nextInfo)
                canvas = page.canvas
                y = MARGIN
            }
        }

        val cur = settings.currencySymbol
        if (pdfType == QuotationPdfType.CLIENT) {
            // Client PDF: Hides internal cost breakdown and profit!
            newPageIfNeeded(100f)
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 92f, accentFill)
            y += 22f
            canvas.drawText("Quotation Summary", MARGIN + 12f, y, subtitlePaint)
            y += 20f
            canvas.drawText("Total Price: $cur ${breakdown.finalTotal.roundToInt()}", MARGIN + 12f, y, titlePaint)
            y += 20f
            val balance = (breakdown.finalTotal - advancePaid).coerceAtLeast(0.0)
            canvas.drawText("Advance Paid: $cur ${advancePaid.roundToInt()}", MARGIN + 12f, y, bodyPaint)
            canvas.drawText("Balance Due: $cur ${balance.roundToInt()}", PAGE_W / 2f, y, subtitlePaint)
            y += 38f

            if (breakdown.hardwareLines.isNotEmpty()) {
                newPageIfNeeded(36f)
                canvas.drawText("Hardware & Joinery Included:", MARGIN, y, subtitlePaint)
                y += 16f
                breakdown.hardwareLines.forEach { hw ->
                    newPageIfNeeded(16f)
                    val displayName = hw.item.name.removeSuffix(" (Catalog)").take(56)
                    canvas.drawText("• $displayName", MARGIN + 4f, y, bodyPaint)
                    canvas.drawText("${hw.item.quantity} pcs", PAGE_W - MARGIN - 55f, y, bodyPaint)
                    y += 14f
                }
                y += 10f
            }

            if (breakdown.edgeBandingLines.isNotEmpty()) {
                newPageIfNeeded(38f)
                canvas.drawText(
                    "Edge Banding Strips Included (Total: ${String.format(Locale.ENGLISH, "%.2f", breakdown.edgeBandingMeters)} m):",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
                breakdown.edgeBandingLines.forEach { eb ->
                    newPageIfNeeded(16f)
                    val typeLabel = EdgeBandingCatalog.stripTypeLabel(eb.stripType)
                    canvas.drawText("• ${eb.materialName.take(44)} ($typeLabel)", MARGIN + 4f, y, bodyPaint)
                    canvas.drawText(
                        "${String.format(Locale.ENGLISH, "%.2f", eb.linearMeters)} m",
                        PAGE_W - MARGIN - 55f, y, bodyPaint
                    )
                    y += 14f
                }
                y += 10f
            }

            newPageIfNeeded(32f)
            canvas.drawText("Terms & Conditions:", MARGIN, y, subtitlePaint)
            y += 16f
            terms.chunked(82).forEach { line ->
                newPageIfNeeded(16f)
                canvas.drawText(line, MARGIN, y, bodyPaint)
                y += 14f
            }
        } else {
            // Workshop PDF: Full cutting list, material CFT, hardware, and 2D sheet diagrams
            canvas.drawText("Cutting List (${design.parts.size} items)", MARGIN, y, subtitlePaint)
            y += 16f
            canvas.drawText("Part Name", MARGIN, y, mutedPaint)
            canvas.drawText("L × W × T", MARGIN + 210f, y, mutedPaint)
            canvas.drawText("Qty", MARGIN + 390f, y, mutedPaint)
            canvas.drawText("Material", MARGIN + 430f, y, mutedPaint)
            y += 10f
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
            y += 14f

            design.parts.forEach { part ->
                newPageIfNeeded(16f)
                val l = UnitConverter.format(UnitConverter.roundForCuttingList(part.lengthMm), unitSystem)
                val w = UnitConverter.format(UnitConverter.roundForCuttingList(part.widthMm), unitSystem)
                val t = "${part.thicknessMm.roundToInt()}mm"
                canvas.drawText(part.name.take(32), MARGIN, y, bodyPaint)
                canvas.drawText("$l × $w × $t", MARGIN + 210f, y, bodyPaint)
                canvas.drawText("${part.quantity}", MARGIN + 395f, y, bodyPaint)
                canvas.drawText(part.materialId.take(18), MARGIN + 430f, y, mutedPaint)
                y += 14f
            }

            y += 10f
            newPageIfNeeded(80f)
            canvas.drawText("Solid Wood & Hardware Summary", MARGIN, y, subtitlePaint)
            y += 16f
            breakdown.solidWoodLines.forEach { sw ->
                newPageIfNeeded(16f)
                canvas.drawText(
                    "${sw.materialName}: Net ${String.format("%.2f", sw.netCft)} CFT + ${sw.wastagePercent.roundToInt()}% = ${String.format("%.2f", sw.billableCft)} CFT",
                    MARGIN, y, bodyPaint
                )
                y += 14f
            }
            breakdown.trimLines.forEach { tr ->
                newPageIfNeeded(16f)
                canvas.drawText(
                    "${tr.materialName}: Net ${String.format("%.1f", tr.netRft)} RFT + ${tr.wastagePercent.roundToInt()}% = ${String.format("%.1f", tr.billableRft)} RFT",
                    MARGIN, y, bodyPaint
                )
                y += 14f
            }
            breakdown.edgeBandingLines.forEach { eb ->
                newPageIfNeeded(16f)
                canvas.drawText(
                    "${eb.materialName}: ${String.format(Locale.ENGLISH, "%.2f", eb.linearMeters)} m (${String.format(Locale.ENGLISH, "%.1f", eb.runningFeet)} RFT) @ $cur ${eb.ratePerMeter.roundToInt()}/m = $cur ${eb.cost.roundToInt()}",
                    MARGIN, y, bodyPaint
                )
                y += 14f
            }
            if (breakdown.edgeBandingLines.isNotEmpty()) {
                newPageIfNeeded(16f)
                canvas.drawText(
                    "Total Edge Banding: ${String.format(Locale.ENGLISH, "%.2f", breakdown.edgeBandingMeters)} m ($cur ${breakdown.edgeBandingCost.roundToInt()})",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
            }
            breakdown.hardwareLines.forEach { hw ->
                newPageIfNeeded(16f)
                canvas.drawText(
                    "${hw.item.name}: ${hw.item.quantity} pcs @ $cur ${hw.unitRate.roundToInt()} = $cur ${hw.cost.roundToInt()}",
                    MARGIN, y, bodyPaint
                )
                y += 14f
            }
            if (breakdown.hardwareLines.isNotEmpty()) {
                newPageIfNeeded(16f)
                canvas.drawText(
                    "Hardware Total: $cur ${breakdown.hardwareTotalCost.roundToInt()}",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
            }

            if (design.hardwareAttachments.isNotEmpty()) {
                val partNames = design.parts.associate { it.id to it.name }
                newPageIfNeeded(38f)
                y += 4f
                canvas.drawText(
                    "Panel Hardware & Joinery Schedule (${design.hardwareAttachments.size})",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
                design.hardwareAttachments.forEach { att ->
                    newPageIfNeeded(16f)
                    val partLabel = (partNames[att.partId] ?: att.partId).take(24)
                    val edgeLabel = com.bilal.woodworks.domain.model.HardwareJoineryCatalog.edgeDisplayLabel(att.edge)
                    canvas.drawText(
                        "• $partLabel → ${att.name.take(28)} ($edgeLabel) × ${att.quantity}",
                        MARGIN, y, bodyPaint
                    )
                    y += 14f
                }
            }

            val bandedParts = design.parts.filter { it.edgeBanding.hasAnyEdge() }
            if (bandedParts.isNotEmpty()) {
                newPageIfNeeded(38f)
                y += 4f
                canvas.drawText(
                    "Panel Edge Banding Schedule (${bandedParts.size})",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
                bandedParts.forEach { part ->
                    newPageIfNeeded(16f)
                    val stripShort = EdgeBandingCatalog.findById(part.edgeBanding.bandMaterialId)?.shortName
                        ?: part.edgeBanding.bandMaterialId
                    val thickTag = EdgeBandingCatalog.formatThicknessLabel(
                        EdgeBandingCatalog.resolvedThicknessMm(part.edgeBanding)
                    )
                    val stripLabel = if (thickTag in stripShort) stripShort else "$stripShort $thickTag"
                    val partMeters = part.edgeBanding.bandedLengthMeters(part.lengthMm, part.widthMm) * part.quantity
                    val qtyTag = if (part.quantity > 1) " x${part.quantity}" else ""
                    canvas.drawText(
                        "• ${part.name.take(24)}$qtyTag → ${part.edgeBanding.shortEdgesCode()} ($stripLabel) — ${String.format(Locale.ENGLISH, "%.2f", partMeters)} m",
                        MARGIN, y, bodyPaint
                    )
                    y += 14f
                }
            }

            val summaryGroups = cuttingResult.jointSummaryGroups
            if (summaryGroups.isNotEmpty()) {
                newPageIfNeeded(44f)
                y += 6f
                val totalJoints = summaryGroups.sumOf { it.count }
                canvas.drawText(
                    "Joints Summary ($totalJoints total, ${summaryGroups.size} types)",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
                summaryGroups.forEach { group ->
                    newPageIfNeeded(38f)
                    val spec = group.jointType.spec
                    canvas.drawText(
                        "• ${spec.displayLabel} (${spec.urduLabel}) ×${group.count}",
                        MARGIN, y, bodyPaint
                    )
                    y += 12f
                    val noteText = group.workshopNote.ifBlank { spec.workshopNote }
                    canvas.drawText(
                        "    ${noteText.take(96)}",
                        MARGIN, y, mutedPaint
                    )
                    y += 12f
                    if (noteText.length > 96) {
                        canvas.drawText(
                            "    ${noteText.substring(96).take(96)}",
                            MARGIN, y, mutedPaint
                        )
                        y += 12f
                    }
                    if (group.sampleParts.isNotEmpty()) {
                        canvas.drawText(
                            "    Pairs: ${group.sampleParts.joinToString(", ").take(88)}",
                            MARGIN, y, mutedPaint
                        )
                        y += 12f
                    }
                }
            }

            val jointedParts = design.parts.filter { it.jointType.isSpecified }
            if (jointedParts.isNotEmpty()) {
                newPageIfNeeded(38f)
                y += 4f
                canvas.drawText(
                    "Part Joint Notes (${jointedParts.size})",
                    MARGIN, y, subtitlePaint
                )
                y += 16f
                jointedParts.forEach { part ->
                    newPageIfNeeded(16f)
                    val qtyTag = if (part.quantity > 1) " x${part.quantity}" else ""
                    canvas.drawText(
                        "• ${part.name.take(24)}$qtyTag → ${part.jointType.displayLabel} (${part.jointType.specNote.take(56)})",
                        MARGIN, y, bodyPaint
                    )
                    y += 14f
                }
            }

            // Visual Sheet Cutting Diagrams
            cuttingResult.groups.forEach { group ->
                group.sheets.forEach { sheet ->
                    newPageIfNeeded(210f)
                    y += 8f
                    canvas.drawText(
                        "${group.materialName} (${group.thicknessMm.roundToInt()}mm) — Sheet ${sheet.sheetNumber} (${sheet.efficiencyPercent}% used)",
                        MARGIN, y, subtitlePaint
                    )
                    y += 10f
                    drawSheetDiagram(canvas, sheet, MARGIN, y, PAGE_W - 2 * MARGIN, 165f)
                    y += 180f
                }
            }

            // Visual Solid Wood Length Cutting Diagrams
            cuttingResult.lengthGroups.forEach { group ->
                val stockFt = (group.stockLengthMm / 304.8).roundToInt()
                group.stocks.forEach { stock ->
                    newPageIfNeeded(82f)
                    y += 8f
                    canvas.drawText(
                        "${group.materialName} (${group.sectionWidthMm.roundToInt()}×${group.sectionThicknessMm.roundToInt()}mm, ${stockFt}ft stock) — Length ${stock.stockNumber} (${stock.efficiencyPercent}% used)",
                        MARGIN, y, subtitlePaint
                    )
                    y += 10f
                    drawLengthDiagram(canvas, stock, unitSystem, MARGIN, y, PAGE_W - 2 * MARGIN, 36f)
                    y += 50f
                }
            }
        }

        doc.finishPage(page)

        val outDir = File(context.cacheDir, "quotations").apply { mkdirs() }
        val prefix = if (pdfType == QuotationPdfType.CLIENT) "Client_Quote" else "Workshop_CutList"
        val safeTitle = design.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
        val outFile = File(outDir, "${prefix}_${safeTitle}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun drawSheetDiagram(
        canvas: Canvas,
        sheet: PackedSheet,
        left: Float,
        top: Float,
        maxWidth: Float,
        maxHeight: Float
    ) {
        val scaleX = maxWidth / sheet.sheetLengthMm.toFloat()
        val scaleY = maxHeight / sheet.sheetWidthMm.toFloat()
        val scale = minOf(scaleX, scaleY)
        val drawW = (sheet.sheetLengthMm * scale).toFloat()
        val drawH = (sheet.sheetWidthMm * scale).toFloat()

        val bgPaint = Paint().apply {
            color = Color.parseColor("#F5DFC8")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#7A4A25")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val pieceFill = Paint().apply {
            color = Color.parseColor("#E8A33D")
            alpha = 95
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1F14")
            textSize = 7.5f
        }

        canvas.drawRect(left, top, left + drawW, top + drawH, bgPaint)
        canvas.drawRect(left, top, left + drawW, top + drawH, borderPaint)

        sheet.placements.forEach { p ->
            val px = left + (p.xMm * scale).toFloat()
            val py = top + (p.yMm * scale).toFloat()
            val pw = (p.placedLengthMm * scale).toFloat()
            val ph = (p.placedWidthMm * scale).toFloat()
            canvas.drawRect(px, py, px + pw, py + ph, pieceFill)
            canvas.drawRect(px, py, px + pw, py + ph, borderPaint)
            if (pw > 38f && ph > 14f) {
                canvas.drawText(p.partName.take(16), px + 3f, py + 10f, textPaint)
            }
        }
    }

    private fun drawLengthDiagram(
        canvas: Canvas,
        stock: PackedLengthStock,
        unitSystem: UnitSystem,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val scale = width / stock.stockLengthMm.toFloat().coerceAtLeast(1f)
        val bgPaint = Paint().apply {
            color = Color.parseColor("#F5DFC8")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#7A4A25")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val pieceFill = Paint().apply {
            color = Color.parseColor("#D9822B")
            alpha = 115
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1F14")
            textSize = 7.5f
        }

        canvas.drawRect(left, top, left + width, top + height, bgPaint)
        stock.placements.forEachIndexed { idx, p ->
            val px = left + (p.startMm * scale).toFloat()
            val pw = (p.cutLengthMm * scale).toFloat().coerceAtLeast(2f)
            canvas.drawRect(px, top, px + pw, top + height, pieceFill)
            canvas.drawRect(px, top, px + pw, top + height, borderPaint)
            if (pw > 30f) {
                val lenText = UnitConverter.format(p.cutLengthMm, unitSystem)
                val label = if (pw > 75f) "#${idx + 1} $lenText" else "#${idx + 1}"
                canvas.drawText(label, px + 3f, top + 14f, textPaint)
                if (pw > 75f) {
                    canvas.drawText(p.partName.take(14), px + 3f, top + 26f, textPaint)
                }
            }
        }
        canvas.drawRect(left, top, left + width, top + height, borderPaint)
    }
}
