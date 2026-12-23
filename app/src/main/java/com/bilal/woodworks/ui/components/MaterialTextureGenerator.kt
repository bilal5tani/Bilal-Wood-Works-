package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialFinishCategory
import com.bilal.woodworks.domain.model.MaterialFinishSpec
import com.bilal.woodworks.domain.model.WoodGrainPattern
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates deterministic, realistic procedural wood grain & surface finish bitmaps
 * for both 2D material library swatch cards and 3D Filament PBR textures.
 */
object MaterialTextureGenerator {

    private val swatchCache = ConcurrentHashMap<String, ImageBitmap>()

    fun getSwatchImageBitmap(spec: MaterialFinishSpec): ImageBitmap {
        return swatchCache.getOrPut(spec.id) {
            generateBitmap(spec = spec, sizePx = 128, verticalGrain = false).asImageBitmap()
        }
    }

    fun generateBitmap(
        spec: MaterialFinishSpec,
        sizePx: Int = 256,
        verticalGrain: Boolean = false,
        tintColorArgb: Int? = null,
        tintFraction: Float = 0f
    ): Bitmap {
        val w = sizePx.coerceIn(32, 512)
        val h = w
        val pixels = IntArray(w * h)

        val baseR = AndroidColor.red(spec.baseColorHex.toInt())
        val baseG = AndroidColor.green(spec.baseColorHex.toInt())
        val baseB = AndroidColor.blue(spec.baseColorHex.toInt())

        val darkR = AndroidColor.red(spec.grainDarkHex.toInt())
        val darkG = AndroidColor.green(spec.grainDarkHex.toInt())
        val darkB = AndroidColor.blue(spec.grainDarkHex.toInt())

        val hiR = AndroidColor.red(spec.grainHighlightHex.toInt())
        val hiG = AndroidColor.green(spec.grainHighlightHex.toInt())
        val hiB = AndroidColor.blue(spec.grainHighlightHex.toInt())

        val tintR = if (tintColorArgb != null) AndroidColor.red(tintColorArgb) else 0
        val tintG = if (tintColorArgb != null) AndroidColor.green(tintColorArgb) else 0
        val tintB = if (tintColorArgb != null) AndroidColor.blue(tintColorArgb) else 0
        val tf = tintFraction.coerceIn(0f, 1f)

        val seed = (spec.id.hashCode() and 0x7FFF) + 17
        val invSize = 1f / w.toFloat()

        // Precompute pine knot centers deterministically
        val knots = if (spec.knotCount > 0) {
            List(spec.knotCount) { idx ->
                val kx = 0.20f + 0.60f * hashFloat(seed + idx * 31, 13)
                val ky = 0.18f + 0.64f * hashFloat(seed + idx * 57, 29)
                val kr = 0.048f + 0.028f * hashFloat(seed + idx * 71, 43)
                Triple(kx, ky, kr)
            }
        } else {
            emptyList()
        }

        for (py in 0 until h) {
            for (px in 0 until w) {
                val u = if (verticalGrain) py * invSize else px * invSize
                val v = if (verticalGrain) px * invSize else py * invSize

                val toneT: Float = when (spec.grainPattern) {
                    WoodGrainPattern.SOLID_FLAT -> {
                        val sheen = if (spec.category == MaterialFinishCategory.HIGH_GLOSS) {
                            val diag = 1f - abs((u * 0.7f + v * 0.7f) - 0.52f) * 1.4f
                            diag.coerceIn(0f, 1f) * 0.32f
                        } else {
                            (fbm(u * 14f, v * 14f, seed) - 0.5f) * 0.08f
                        }
                        0.5f + sheen
                    }
                    WoodGrainPattern.MDF_SPECKLE -> {
                        val fiber = hashFloat((px * 374761393 + py * 668265263) xor seed, 97)
                        val coarse = fbm(u * 16f, v * 16f, seed)
                        (0.30f + fiber * 0.36f + coarse * 0.25f).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.OAK_FINE -> {
                        // Classic oak: gentle cathedral arches + crisp longitudinal vessel pores
                        val warp = fbm(u * 2.2f, v * 4.5f, seed) * 2.1f
                        val ringPhase = (v * 11f * spec.grainDensity + warp + sin(u * PI.toFloat() * 1.6f) * 0.85f)
                        val rings = (sin(ringPhase * PI.toFloat()) * 0.5f + 0.5f).pow(1.4f)
                        val pores = if (hashFloat(px + py * 4099 + seed, 53) > 0.86f && fbm(u * 24f, v * 70f, seed + 5) > 0.55f) -0.28f else 0f
                        val rays = (fbm(u * 6f, v * 36f, seed + 19) - 0.5f) * 0.20f
                        (0.24f + rings * 0.56f + pores + rays).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.WALNUT_SWIRL -> {
                        // Walnut: sweeping rich cathedral figure with deep dark heartwood veins
                        val swirl = fbm(u * 2.6f, v * 3.8f, seed) * 3.4f
                        val rings = sin((v * 8.5f * spec.grainDensity + swirl) * PI.toFloat()) * 0.5f + 0.5f
                        val contrast = rings.pow(1.65f)
                        val sapStreak = fbm(u * 1.5f, v * 7f, seed + 11) * 0.22f
                        (0.16f + contrast * 0.68f + sapStreak).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.PINE_KNOTS -> {
                        // Pine: broad softwood growth bands curving organically around knots
                        var knotWarp = 0f
                        var knotDarken = 0f
                        for ((kx, ky, kr) in knots) {
                            val dx = (u - kx) * 0.55f // elliptical along grain
                            val dy = (v - ky) * 1.35f
                            val dist = sqrt(dx * dx + dy * dy)
                            val falloff = (1f - (dist / (kr * 3.8f)).coerceIn(0f, 1f)).pow(2f)
                            knotWarp += falloff * 1.9f * (if (v >= ky) 1f else -1f)
                            if (dist < kr) {
                                val core = 1f - (dist / kr)
                                knotDarken = maxOf(knotDarken, core.pow(0.75f) * 0.85f)
                            }
                        }
                        val wave = fbm(u * 2.0f, v * 3.2f, seed) * 1.35f + knotWarp
                        val rings = (sin((v * 7.5f * spec.grainDensity + wave) * PI.toFloat()) * 0.5f + 0.5f).pow(1.9f)
                        (0.32f + rings * 0.52f - knotDarken).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.ROSEWOOD_STREAKS -> {
                        // Sheesham / Rosewood: dramatic alternating dark & golden streaks
                        val warp = fbm(u * 2.5f, v * 5.0f, seed) * 2.6f
                        val bands = sin((v * 10.5f * spec.grainDensity + warp) * PI.toFloat())
                        val sharp = ((bands * 0.5f + 0.5f)).pow(2.1f)
                        val micro = fbm(u * 8f, v * 48f, seed + 3) * 0.16f
                        (0.14f + sharp * 0.72f + micro).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.STRAIGHT_CEDAR -> {
                        // Teak / Diyar Cedar: tight, orderly architectural straight grain
                        val gentle = fbm(u * 1.8f, v * 6.0f, seed) * 0.9f
                        val rings = sin((v * 14f * spec.grainDensity + gentle) * PI.toFloat()) * 0.5f + 0.5f
                        val fine = fbm(u * 5f, v * 52f, seed + 7) * 0.18f
                        (0.24f + rings * 0.54f + fine).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.BIRCH_FINE -> {
                        // Maple / Birch: silky blonde low-contrast fine ripples
                        val gentle = fbm(u * 2.4f, v * 4.0f, seed) * 1.2f
                        val rings = sin((v * 9.5f * spec.grainDensity + gentle) * PI.toFloat()) * 0.5f + 0.5f
                        val silk = fbm(u * 12f, v * 28f, seed + 23) * 0.12f
                        (0.35f + rings * 0.44f + silk).coerceIn(0f, 1f)
                    }
                    WoodGrainPattern.MAHOGANY_RIBBON -> {
                        // Mahogany: interlocked satin ribbon stripes + delicate fine vessel pores
                        val wave = fbm(u * 1.6f, v * 4.8f, seed) * 1.15f
                        val ribbon = sin((v * 12.5f * spec.grainDensity + wave) * PI.toFloat()) * 0.5f + 0.5f
                        val shimmer = sin((u * 5.0f + v * 2.2f + fbm(u * 3f, v * 3f, seed + 13)) * PI.toFloat()) * 0.10f
                        val pores = if (hashFloat(px + py * 3571 + seed, 61) > 0.88f && fbm(u * 20f, v * 64f, seed + 9) > 0.52f) -0.22f else 0f
                        (0.22f + ribbon.pow(1.25f) * 0.58f + shimmer + pores).coerceIn(0f, 1f)
                    }
                }

                // Piece-wise 3-stop wood color interpolation: dark grain -> mid base -> warm highlight
                var r: Int
                var g: Int
                var b: Int
                if (toneT < 0.5f) {
                    val k = (toneT * 2f).coerceIn(0f, 1f)
                    r = lerpInt(darkR, baseR, k)
                    g = lerpInt(darkG, baseG, k)
                    b = lerpInt(darkB, baseB, k)
                } else {
                    val k = ((toneT - 0.5f) * 2f).coerceIn(0f, 1f)
                    r = lerpInt(baseR, hiR, k)
                    g = lerpInt(baseG, hiG, k)
                    b = lerpInt(baseB, hiB, k)
                }

                if (tf > 0.001f && tintColorArgb != null) {
                    r = lerpInt(r, tintR, tf)
                    g = lerpInt(g, tintG, tf)
                    b = lerpInt(b, tintB, tf)
                }

                pixels[py * w + px] = AndroidColor.argb(255, r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
            }
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    fun resolveVerticalGrain(grainDirection: GrainDirection): Boolean =
        grainDirection == GrainDirection.ALONG_WIDTH

    private fun lerpInt(a: Int, b: Int, t: Float): Int =
        (a + (b - a) * t).toInt()

    private fun hashFloat(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return (n and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
    }

    private fun valueNoise(x: Float, y: Float, seed: Int): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)

        val n00 = hashFloat(ix + seed * 19, iy + seed * 37)
        val n10 = hashFloat(ix + 1 + seed * 19, iy + seed * 37)
        val n01 = hashFloat(ix + seed * 19, iy + 1 + seed * 37)
        val n11 = hashFloat(ix + 1 + seed * 19, iy + 1 + seed * 37)

        val nx0 = n00 + (n10 - n00) * sx
        val nx1 = n01 + (n11 - n01) * sx
        return nx0 + (nx1 - nx0) * sy
    }

    private fun fbm(x: Float, y: Float, seed: Int): Float {
        var sum = 0f
        var amp = 0.55f
        var freq = 1f
        for (i in 0 until 3) {
            sum += valueNoise(x * freq, y * freq, seed + i * 101) * amp
            freq *= 2.05f
            amp *= 0.48f
        }
        return sum
    }
}
