package com.bilal.woodworks.ui.components.viewport

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.Window
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.ui.components.FurnitureModelBuilder
import com.bilal.woodworks.ui.components.MaterialColorCatalog

internal fun findSurfaceView(view: View): SurfaceView? {
    var best: SurfaceView? = null
    var bestArea = 0L
    fun walk(v: View) {
        if (v is SurfaceView) {
            val valid = v.isAttachedToWindow && v.isShown && v.width > 16 && v.height > 16 &&
                v.holder.surface?.isValid == true
            val area = v.width.toLong() * v.height.toLong()
            if (valid && area > bestArea) {
                best = v
                bestArea = area
            }
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                walk(v.getChildAt(i))
            }
        }
    }
    walk(view)
    return best
}

internal fun findHostWindow(context: Context): Window? {
    var ctx: Context? = context
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx.window
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Checks a 5×5 sample grid to catch real-device GPU drivers that report PixelCopy.SUCCESS
 * while returning an empty transparent or solid-black uninitialized buffer.
 */
internal fun hasVisibleContent(bmp: Bitmap): Boolean {
    val w = bmp.width
    val h = bmp.height
    if (w < 4 || h < 4) return false
    var opaqueSamples = 0
    var nonBlackSamples = 0
    for (gy in 0 until 5) {
        val y = ((gy + 0.5f) * h / 5f).toInt().coerceIn(0, h - 1)
        for (gx in 0 until 5) {
            val x = ((gx + 0.5f) * w / 5f).toInt().coerceIn(0, w - 1)
            val c = bmp.getPixel(x, y)
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            if (a > 24) opaqueSamples++
            if (r > 4 || g > 4 || b > 4) nonBlackSamples++
        }
    }
    return opaqueSamples >= 12 && nonBlackSamples >= 4
}

internal fun renderFallbackIsometricBitmap(
    design: DesignModel,
    rates: Map<String, MaterialRateInfo>
): Bitmap {
    val w = 720
    val h = 480
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#FBF6EE"))

    val maxDim = maxOf(
        design.spec.overallWidthMm,
        design.spec.overallHeightMm,
        design.spec.overallDepthMm
    ).coerceAtLeast(300.0)
    val scale = (260.0 / maxDim).toFloat()
    val originX = w * 0.5f
    val originY = h * 0.82f

    fun project(xMm: Double, yMm: Double, zMm: Double): Pair<Float, Float> {
        val sx = originX + ((xMm - zMm * 0.55) * scale).toFloat()
        val sy = originY - ((yMm + zMm * 0.35) * scale).toFloat()
        return sx to sy
    }

    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#2E1F14")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    design.parts.sortedBy { it.positionMm.z }.forEach { part ->
        val hex = part.customColorHex
            ?: rates[part.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hex.toInt() or 0xFF000000.toInt()
            style = Paint.Style.FILL
        }
        val (bwM, bhM, bdM) = FurnitureModelBuilder.resolveBoxDimensionsM(part)
        val bw = bwM * 1000.0
        val bh = bhM * 1000.0
        val bd = bdM * 1000.0
        val x0 = part.positionMm.x - bw / 2.0
        val x1 = part.positionMm.x + bw / 2.0
        val y0 = part.positionMm.y - bh / 2.0
        val y1 = part.positionMm.y + bh / 2.0
        val zFront = part.positionMm.z + bd / 2.0

        val p1 = project(x0, y0, zFront)
        val p2 = project(x1, y0, zFront)
        val p3 = project(x1, y1, zFront)
        val p4 = project(x0, y1, zFront)

        val path = Path().apply {
            moveTo(p1.first, p1.second)
            lineTo(p2.first, p2.second)
            lineTo(p3.first, p3.second)
            lineTo(p4.first, p4.second)
            close()
        }
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)
    }
    return bmp
}
