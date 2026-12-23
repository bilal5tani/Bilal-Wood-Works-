package com.bilal.woodworks.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.WoodJointType
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

data class SnapshotOverlayOptions(
    val includeDimensions: Boolean = true,
    val includeShopBranding: Boolean = true,
    val includePrice: Boolean = false
)

object SnapshotComposer {

    private const val OUT_W = 1600
    private const val OUT_H = 1200

    fun composePresentationBitmap(
        rawRender: Bitmap,
        design: DesignModel,
        activeUnit: UnitSystem,
        shopName: String,
        shopPhone: String,
        currencySymbol: String,
        estimatedTotal: Double?,
        options: SnapshotOverlayOptions
    ): Bitmap {
        val out = Bitmap.createBitmap(OUT_W, OUT_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Warm architectural drafting background
        canvas.drawColor(Color.rgb(246, 243, 238))

        val headerHeight = if (options.includeDimensions || options.includeShopBranding) 136f else 72f
        val footerHeight = if (options.includeDimensions) 144f else 40f
        val sidePad = 48f

        // Header card
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 42, 48) }
        canvas.drawRect(0f, 0f, OUT_W.toFloat(), headerHeight, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(206, 214, 220)
            textSize = 24f
        }

        val safeTitle = design.title.ifBlank { design.productType.name }
        canvas.drawText(safeTitle, sidePad, 62f, titlePaint)

        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val typeLabel = design.productType.name.replace('_', ' ')
        canvas.drawText("$typeLabel  •  $dateLabel", sidePad, 104f, subtitlePaint)

        if (options.includeShopBranding && shopName.isNotBlank()) {
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(232, 181, 114)
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(206, 214, 220)
                textSize = 22f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(shopName, OUT_W - sidePad, 62f, brandPaint)
            if (shopPhone.isNotBlank()) {
                canvas.drawText(shopPhone, OUT_W - sidePad, 102f, phonePaint)
            }
        }

        // Framed 3D render viewport
        val frameRect = RectF(
            sidePad,
            headerHeight + 28f,
            OUT_W - sidePad,
            OUT_H - footerHeight - 24f
        )
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, 0, 0, 0)
        }
        canvas.drawRoundRect(
            RectF(frameRect.left + 4f, frameRect.top + 6f, frameRect.right + 4f, frameRect.bottom + 6f),
            24f,
            24f,
            shadowPaint
        )
        val frameBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(frameRect, 24f, 24f, frameBg)

        // Draw raw 3D bitmap fitted proportionally inside the frame
        val innerPad = 12f
        val availW = (frameRect.width() - innerPad * 2f).coerceAtLeast(1f)
        val availH = (frameRect.height() - innerPad * 2f).coerceAtLeast(1f)
        val scale = min(availW / rawRender.width.toFloat(), availH / rawRender.height.toFloat())
        val drawW = rawRender.width * scale
        val drawH = rawRender.height * scale
        val left = frameRect.centerX() - drawW / 2f
        val top = frameRect.centerY() - drawH / 2f
        val srcRect = Rect(0, 0, rawRender.width, rawRender.height)
        val dstRect = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(rawRender, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 212, 202)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(frameRect, 24f, 24f, borderPaint)

        // Footer specs bar
        if (options.includeDimensions) {
            val pillTop = OUT_H - footerHeight + 12f
            val pillHeight = 96f
            val pillRect = RectF(sidePad, pillTop, OUT_W - sidePad, pillTop + pillHeight)
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(pillRect, 20f, 20f, pillBg)
            canvas.drawRoundRect(pillRect, 20f, 20f, borderPaint)

            val w = UnitConverter.format(design.spec.overallWidthMm, activeUnit)
            val h = UnitConverter.format(design.spec.overallHeightMm, activeUnit)
            val d = UnitConverter.format(design.spec.overallDepthMm, activeUnit)
            val pcs = design.parts.sumOf { it.quantity.coerceAtLeast(1) }

            val topFinishId = design.parts
                .mapNotNull { it.surfaceFinishId }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
            val finishLabel = topFinishId?.let { id ->
                MaterialFinishCatalog.quickWoodFinishes.firstOrNull { it.second.id == id }?.second?.name
            } ?: "Natural Wood"

            val topJoint = design.parts
                .map { it.jointType }
                .filter { it != WoodJointType.NONE }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?.displayLabel ?: "Standard"

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(112, 118, 124)
                textSize = 19f
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(34, 42, 48)
                textSize = 27f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val cols = mutableListOf(
                "DIMENSIONS (W × H × D)" to "$w × $h × $d",
                "PARTS" to "$pcs pcs",
                "FINISH" to finishLabel,
                "JOINERY" to topJoint
            )
            if (options.includePrice && estimatedTotal != null && estimatedTotal > 0.0) {
                cols += "EST. TOTAL" to "$currencySymbol ${estimatedTotal.roundToInt()}"
            }
            val colWidth = pillRect.width() / cols.size.toFloat()
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(228, 224, 218)
                strokeWidth = 2f
            }
            cols.forEachIndexed { idx, (label, value) ->
                val x = pillRect.left + idx * colWidth + 24f
                canvas.drawText(label, x, pillTop + 36f, labelPaint)
                val valueColor = if (label == "EST. TOTAL") Color.rgb(142, 78, 30) else Color.rgb(34, 42, 48)
                valPaint.color = valueColor
                val maxTextW = colWidth - 36f
                val fitted = fitText(value, valPaint, maxTextW)
                canvas.drawText(fitted, x, pillTop + 72f, valPaint)
                if (idx > 0) {
                    val dx = pillRect.left + idx * colWidth
                    canvas.drawLine(dx, pillTop + 18f, dx, pillTop + pillHeight - 18f, dividerPaint)
                }
            }
        }

        return out
    }

    private fun fitText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 3 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }

    fun writeShareFile(context: Context, bitmap: Bitmap, designTitle: String): Uri {
        val dir = File(context.cacheDir, "snapshots").apply { mkdirs() }
        val safeName = designTitle
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "woodcraft_design" }
            .take(32)
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    fun launchShareIntent(context: Context, uri: Uri, title: String, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
