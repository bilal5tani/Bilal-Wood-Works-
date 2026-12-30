package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.StringRes
import com.bilal.woodworks.R

enum class StudioBackdropPreset(@StringRes val labelRes: Int) {
    ORIGINAL(R.string.render_backdrop_original),
    PURE_STUDIO(R.string.render_backdrop_pure_studio),
    WARM_GALLERY(R.string.render_backdrop_warm_gallery),
    DARK_SHOWROOM(R.string.render_backdrop_dark_showroom)
}

/**
 * Full-bleed on-device studio lighting and color grading for 3D renders.
 * Runs 100% offline with zero geometric distortion and no fake border frames.
 */
object OfflineStudioPostProcessor {

    fun render(
        source: Bitmap,
        preset: StudioBackdropPreset,
        enhanceLighting: Boolean,
        sharpenClarity: Boolean = true
    ): Bitmap {
        if (preset == StudioBackdropPreset.ORIGINAL && !enhanceLighting && !sharpenClarity) {
            return source
        }

        val outW = source.width.coerceAtLeast(1)
        val outH = source.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val colorMatrix = ColorMatrix()

        // Preset filmic tone grade
        when (preset) {
            StudioBackdropPreset.ORIGINAL -> {
                if (enhanceLighting) {
                    colorMatrix.setSaturation(1.08f)
                    colorMatrix.postConcat(contrastWarmth(contrast = 1.07f, warmR = 1.015f, coolB = 0.985f, brightness = 4f))
                }
            }
            StudioBackdropPreset.PURE_STUDIO -> {
                colorMatrix.setSaturation(if (enhanceLighting) 1.06f else 1.02f)
                colorMatrix.postConcat(contrastWarmth(contrast = if (enhanceLighting) 1.09f else 1.04f, warmR = 1.00f, coolB = 1.01f, brightness = 7f))
            }
            StudioBackdropPreset.WARM_GALLERY -> {
                colorMatrix.setSaturation(if (enhanceLighting) 1.13f else 1.07f)
                colorMatrix.postConcat(contrastWarmth(contrast = if (enhanceLighting) 1.11f else 1.06f, warmR = 1.052f, coolB = 0.925f, brightness = 2f))
            }
            StudioBackdropPreset.DARK_SHOWROOM -> {
                colorMatrix.setSaturation(if (enhanceLighting) 1.15f else 1.08f)
                colorMatrix.postConcat(contrastWarmth(contrast = if (enhanceLighting) 1.18f else 1.12f, warmR = 1.02f, coolB = 0.968f, brightness = -14f))
            }
        }
        imagePaint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(source, Rect(0, 0, source.width, source.height), RectF(0f, 0f, outW.toFloat(), outH.toFloat()), imagePaint)

        // Subtle studio lighting wash & soft horizon depth gradient
        val topTint = when (preset) {
            StudioBackdropPreset.ORIGINAL -> Color.argb(0, 255, 255, 255)
            StudioBackdropPreset.PURE_STUDIO -> Color.argb(24, 244, 248, 255)
            StudioBackdropPreset.WARM_GALLERY -> Color.argb(30, 255, 234, 202)
            StudioBackdropPreset.DARK_SHOWROOM -> Color.argb(54, 12, 15, 22)
        }
        val bottomTint = when (preset) {
            StudioBackdropPreset.ORIGINAL -> Color.argb(12, 24, 20, 16)
            StudioBackdropPreset.PURE_STUDIO -> Color.argb(20, 190, 185, 178)
            StudioBackdropPreset.WARM_GALLERY -> Color.argb(34, 142, 108, 72)
            StudioBackdropPreset.DARK_SHOWROOM -> Color.argb(88, 8, 10, 14)
        }
        val horizonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, outH.toFloat(),
                intArrayOf(topTint, Color.argb(0, 0, 0, 0), bottomTint),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), horizonPaint)

        // Overhead/key softbox light bloom (screen-blended lightly)
        if (enhanceLighting || preset != StudioBackdropPreset.ORIGINAL) {
            val softboxAlpha = when (preset) {
                StudioBackdropPreset.DARK_SHOWROOM -> 40
                StudioBackdropPreset.WARM_GALLERY -> 46
                StudioBackdropPreset.PURE_STUDIO -> 42
                StudioBackdropPreset.ORIGINAL -> 24
            }
            val keyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                shader = RadialGradient(
                    outW * 0.24f,
                    outH * 0.14f,
                    outW * 0.62f,
                    intArrayOf(
                        Color.argb(softboxAlpha, 255, 248, 232),
                        Color.argb(0, 255, 248, 232)
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), keyGlowPaint)
        }

        // Studio lens vignette for natural photographic depth
        val vigAlpha = when (preset) {
            StudioBackdropPreset.DARK_SHOWROOM -> 118
            StudioBackdropPreset.WARM_GALLERY -> 50
            StudioBackdropPreset.PURE_STUDIO -> 30
            StudioBackdropPreset.ORIGINAL -> 24
        }
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                outW * 0.5f,
                outH * 0.46f,
                outW * 0.74f,
                intArrayOf(
                    Color.argb(0, 0, 0, 0),
                    Color.argb(vigAlpha / 3, 18, 14, 10),
                    Color.argb(vigAlpha, 10, 8, 6)
                ),
                floatArrayOf(0.52f, 0.79f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), vignettePaint)

        // Micro-clarity unsharp mask + ultra-subtle film grain (kills FXAA softness & gradient banding)
        if (sharpenClarity) {
            applyMicroClarityAndGrain(out, amount = if (enhanceLighting) 0.44f else 0.30f, grainAmp = 2)
        }

        return out
    }

    /**
     * Fast 4-neighbor high-pass unsharp mask + deterministic subtle sensor grain on CPU.
     * Sharpens wood grain pores, panel edges, and hardware without introducing halos.
     */
    private fun applyMicroClarityAndGrain(
        bitmap: Bitmap,
        amount: Float,
        grainAmp: Int
    ) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 4 || h < 4) return

        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)

        val a = amount.coerceIn(0f, 0.85f)
        for (y in 1 until h - 1) {
            val row = y * w
            val rowUp = row - w
            val rowDn = row + w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val l = src[idx - 1]
                val r = src[idx + 1]
                val u = src[rowUp + x]
                val d = src[rowDn + x]

                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF

                val blurR = (((l ushr 16) and 0xFF) + ((r ushr 16) and 0xFF) + ((u ushr 16) and 0xFF) + ((d ushr 16) and 0xFF)) shr 2
                val blurG = (((l ushr 8) and 0xFF) + ((r ushr 8) and 0xFF) + ((u ushr 8) and 0xFF) + ((d ushr 8) and 0xFF)) shr 2
                val blurB = ((l and 0xFF) + (r and 0xFF) + (u and 0xFF) + (d and 0xFF)) shr 2

                val grain = if (grainAmp > 0) {
                    val hash = (x * 374761393 + y * 668265263)
                    ((hash xor (hash ushr 13)) and 0x07) - 3
                } else 0
                val gOff = (grain * grainAmp) / 3

                val nr = (cr + ((cr - blurR) * a).toInt() + gOff).coerceIn(0, 255)
                val ng = (cg + ((cg - blurG) * a).toInt() + gOff).coerceIn(0, 255)
                val nb = (cb + ((cb - blurB) * a).toInt() + gOff).coerceIn(0, 255)
                dst[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }

    private fun contrastWarmth(
        contrast: Float,
        warmR: Float,
        coolB: Float,
        brightness: Float
    ): ColorMatrix {
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        return ColorMatrix(
            floatArrayOf(
                contrast * warmR, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast * coolB, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
}
