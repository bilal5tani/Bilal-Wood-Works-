package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.utils.TextureType
import dev.romainguy.kotlin.math.Float2
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.texture.ImageTexture
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Physically inspired 3-point lighting parameters for each [LightingPreset].
 */
internal data class LightingRigProfile(
    val keyColor: Color,
    val keyIntensity: Float,
    val fillColor: Color,
    val fillIntensity: Float,
    val rimColor: Color,
    val rimIntensity: Float,
    val indirectIntensity: Float,
    val skyBias: Float3,
    val shadowTintRgb: Triple<Int, Int, Int>
)

internal fun lightingRigFor(preset: LightingPreset): LightingRigProfile = when (preset) {
    LightingPreset.STUDIO -> LightingRigProfile(
        keyColor = Color(1.0f, 0.98f, 0.94f),
        keyIntensity = 95_000f,
        fillColor = Color(0.92f, 0.96f, 1.0f),
        fillIntensity = 42_000f,
        rimColor = Color(1.0f, 0.95f, 0.88f),
        rimIntensity = 38_000f,
        indirectIntensity = 42_000f,
        skyBias = Float3(1.0f, 1.0f, 1.0f),
        shadowTintRgb = Triple(22, 18, 14)
    )
    LightingPreset.DAYLIGHT -> LightingRigProfile(
        keyColor = Color(1.0f, 0.97f, 0.90f),
        keyIntensity = 122_000f,
        fillColor = Color(0.84f, 0.92f, 1.0f),
        fillIntensity = 46_000f,
        rimColor = Color(0.95f, 0.98f, 1.0f),
        rimIntensity = 30_000f,
        indirectIntensity = 52_000f,
        skyBias = Float3(0.98f, 1.01f, 1.05f),
        shadowTintRgb = Triple(18, 24, 34)
    )
    LightingPreset.WORKSHOP -> LightingRigProfile(
        keyColor = Color(1.0f, 0.87f, 0.70f),
        keyIntensity = 104_000f,
        fillColor = Color(0.96f, 0.89f, 0.79f),
        fillIntensity = 38_000f,
        rimColor = Color(1.0f, 0.82f, 0.58f),
        rimIntensity = 44_000f,
        indirectIntensity = 36_000f,
        skyBias = Float3(1.04f, 0.97f, 0.90f),
        shadowTintRgb = Triple(32, 20, 12)
    )
    LightingPreset.SOFT -> LightingRigProfile(
        keyColor = Color(0.99f, 0.99f, 1.0f),
        keyIntensity = 72_000f,
        fillColor = Color(0.96f, 0.97f, 1.0f),
        fillIntensity = 68_000f,
        rimColor = Color(1.0f, 0.98f, 0.96f),
        rimIntensity = 52_000f,
        indirectIntensity = 62_000f,
        skyBias = Float3(1.0f, 1.0f, 1.02f),
        shadowTintRgb = Triple(36, 36, 40)
    )
    LightingPreset.DRAMATIC -> LightingRigProfile(
        keyColor = Color(1.0f, 0.91f, 0.78f),
        keyIntensity = 128_000f,
        fillColor = Color(0.76f, 0.84f, 0.96f),
        fillIntensity = 18_000f,
        rimColor = Color(1.0f, 0.86f, 0.68f),
        rimIntensity = 56_000f,
        indirectIntensity = 20_000f,
        skyBias = Float3(0.86f, 0.85f, 0.88f),
        shadowTintRgb = Triple(10, 8, 8)
    )
}

/**
 * Converts solar azimuth (0..360 deg, 0 = front +Z, 90 = right +X) and elevation (15..85 deg)
 * into a normalized Filament directional light vector pointing FROM the light TOWARD the origin.
 */
internal fun resolveKeyLightDirection(azimuthDeg: Float, elevationDeg: Float): Float3 {
    val az = Math.toRadians(azimuthDeg.toDouble())
    val el = Math.toRadians(elevationDeg.coerceIn(15f, 85f).toDouble())
    val cosEl = cos(el)
    // Light source sits at (+sin(az)*cosEl, +sin(el), +cos(az)*cosEl), so ray travels opposite:
    return Float3(
        x = -(sin(az) * cosEl).toFloat(),
        y = -sin(el).toFloat(),
        z = -(cos(az) * cosEl).toFloat()
    )
}

/**
 * Opposite fill light direction so shadows remain subtly readable without washing out contrast.
 */
internal fun resolveFillLightDirection(azimuthDeg: Float): Float3 {
    val az = Math.toRadians((azimuthDeg + 155f).toDouble())
    val el = Math.toRadians(28.0)
    val cosEl = cos(el)
    return Float3(
        x = -(sin(az) * cosEl).toFloat(),
        y = -sin(el).toFloat(),
        z = -(cos(az) * cosEl).toFloat()
    )
}

/**
 * Rim/back light direction separating furniture silhouettes from the studio backdrop.
 */
internal fun resolveRimLightDirection(azimuthDeg: Float): Float3 {
    val az = Math.toRadians((azimuthDeg + 215f).toDouble())
    val el = Math.toRadians(36.0)
    val cosEl = cos(el)
    return Float3(
        x = -(sin(az) * cosEl).toFloat(),
        y = -sin(el).toFloat(),
        z = -(cos(az) * cosEl).toFloat()
    )
}

internal data class ProjectedFloorShadow(
    val node: GeometryNode,
    val texture: Texture,
    val material: MaterialInstance
)

private val FLOOR_SHADOW_SAMPLER by lazy {
    TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    )
}

/**
 * Builds a translucent projected ground shadow silhouette directly from every [WoodPart] in the scene.
 * Combines a soft directional cast shadow (aligned with the sun azimuth/elevation) with a grounded
 * ambient-occlusion contact shadow beneath base parts touching the floor.
 */
internal fun buildProjectedFloorShadow(
    engine: Engine,
    materialLoader: MaterialLoader,
    parts: List<WoodPart>,
    azimuthDeg: Float,
    elevationDeg: Float,
    shadowIntensity: Float,
    preset: LightingPreset,
    viewportTheme: ViewportTheme,
    yFloorM: Float = -0.0028f
): ProjectedFloorShadow? {
    if (parts.isEmpty() || shadowIntensity <= 0.02f) return null

    val clampedEl = elevationDeg.coerceIn(15f, 85f)
    val azRad = Math.toRadians(azimuthDeg.toDouble())
    val elRad = Math.toRadians(clampedEl.toDouble())
    // Direction shadow travels across the XZ floor (opposite the light source direction)
    val invTan = (1.0 / tan(elRad)).coerceAtMost(2.8)
    val projDirX = -sin(azRad) * invTan
    val projDirZ = -cos(azRad) * invTan

    data class Pt2(val x: Float, val z: Float)

    val castHulls = ArrayList<List<Pt2>>(parts.size)
    val contactHulls = ArrayList<List<Pt2>>()
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY
    var minWorldY = Float.POSITIVE_INFINITY

    // First find the actual model floor Y so floating or shifted assemblies stay grounded cleanly
    for (part in parts) {
        if (part.materialCategory == MaterialCategory.GLASS) continue
        val base = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        val hx = (base.widthX.coerceAtLeast(2.0) * 0.5) / 1000.0
        val hy = (base.heightY.coerceAtLeast(2.0) * 0.5) / 1000.0
        val hz = (base.depthZ.coerceAtLeast(2.0) * 0.5) / 1000.0
        val t = part.tiltRotationDeg
        val hasTilt = abs(t.rx) >= 0.05 || abs(t.ry) >= 0.05 || abs(t.rz) >= 0.05
        val quat = if (hasTilt) FreeDesignEngine.eulerDegToQuat(t.rx, t.ry, t.rz) else null
        val p = part.positionMm
        val px = p.x / 1000.0
        val py = p.y / 1000.0
        val pz = p.z / 1000.0
        for (idx in 0 until 8) {
            val sx = if ((idx and 1) != 0) hx else -hx
            val sy = if ((idx and 2) != 0) hy else -hy
            val sz = if ((idx and 4) != 0) hz else -hz
            val rot = if (quat != null) FreeDesignEngine.rotateVecByQuat(quat, sx, sy, sz) else Vector3Mm(sx, sy, sz)
            val wy = py + rot.y
            if (wy < minWorldY) minWorldY = wy.toFloat()
        }
    }
    if (!minWorldY.isFinite()) return null

    for (part in parts) {
        if (part.materialCategory == MaterialCategory.GLASS) continue
        val base = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        val hx = (base.widthX.coerceAtLeast(2.0) * 0.5) / 1000.0
        val hy = (base.heightY.coerceAtLeast(2.0) * 0.5) / 1000.0
        val hz = (base.depthZ.coerceAtLeast(2.0) * 0.5) / 1000.0
        val t = part.tiltRotationDeg
        val hasTilt = abs(t.rx) >= 0.05 || abs(t.ry) >= 0.05 || abs(t.rz) >= 0.05
        val quat = if (hasTilt) FreeDesignEngine.eulerDegToQuat(t.rx, t.ry, t.rz) else null
        val p = part.positionMm
        val px = p.x / 1000.0
        val py = p.y / 1000.0
        val pz = p.z / 1000.0

        val castPts = ArrayList<Pt2>(8)
        val basePts = ArrayList<Pt2>(8)
        var partMinY = Double.POSITIVE_INFINITY

        for (idx in 0 until 8) {
            val sx = if ((idx and 1) != 0) hx else -hx
            val sy = if ((idx and 2) != 0) hy else -hy
            val sz = if ((idx and 4) != 0) hz else -hz
            val rot = if (quat != null) FreeDesignEngine.rotateVecByQuat(quat, sx, sy, sz) else Vector3Mm(sx, sy, sz)
            val wx = px + rot.x
            val wy = (py + rot.y) - minWorldY
            val wz = pz + rot.z
            if (wy < partMinY) partMinY = wy

            val hAboveFloor = wy.coerceAtLeast(0.0)
            val shX = (wx + projDirX * hAboveFloor).toFloat()
            val shZ = (wz + projDirZ * hAboveFloor).toFloat()
            castPts.add(Pt2(shX, shZ))
            basePts.add(Pt2(wx.toFloat(), wz.toFloat()))
            if (shX < minX) minX = shX
            if (shX > maxX) maxX = shX
            if (shZ < minZ) minZ = shZ
            if (shZ > maxZ) maxZ = shZ
            if (wx.toFloat() < minX) minX = wx.toFloat()
            if (wx.toFloat() > maxX) maxX = wx.toFloat()
            if (wz.toFloat() < minZ) minZ = wz.toFloat()
            if (wz.toFloat() > maxZ) maxZ = wz.toFloat()
        }

        val hull = convexHull2D(castPts.map { it.x to it.z }).map { Pt2(it.first, it.second) }
        if (hull.size >= 3) castHulls.add(hull)

        if (partMinY <= 0.14) {
            val aoHull = convexHull2D(basePts.map { it.x to it.z }).map { Pt2(it.first, it.second) }
            if (aoHull.size >= 3) contactHulls.add(aoHull)
        }
    }

    if (castHulls.isEmpty()) return null

    val spanX = (maxX - minX).coerceAtLeast(0.3f)
    val spanZ = (maxZ - minZ).coerceAtLeast(0.3f)
    val blurPadM = max(spanX, spanZ) * 0.22f + 0.12f
    val worldMinX = minX - blurPadM
    val worldMaxX = maxX + blurPadM
    val worldMinZ = minZ - blurPadM
    val worldMaxZ = maxZ + blurPadM
    val worldW = (worldMaxX - worldMinX).coerceAtLeast(0.4f)
    val worldD = (worldMaxZ - worldMinZ).coerceAtLeast(0.4f)

    val bmpSize = 384
    val bmp = runCatching { Bitmap.createBitmap(bmpSize, bmpSize, Bitmap.Config.ARGB_8888) }.getOrNull()
        ?: return null
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

    fun toBmpX(wx: Float): Float = ((wx - worldMinX) / worldW) * bmpSize
    fun toBmpY(wz: Float): Float = ((wz - worldMinZ) / worldD) * bmpSize

    val rig = lightingRigFor(preset)
    val (sr, sg, sb) = if (viewportTheme == ViewportTheme.DARK_STUDIO) {
        Triple(0, 0, 0)
    } else {
        rig.shadowTintRgb
    }

    val themeAlphaScale = when (viewportTheme) {
        ViewportTheme.DARK_STUDIO -> 1.15f
        ViewportTheme.WARM_STUDIO -> 1.0f
        ViewportTheme.LIGHT_CAD -> 0.85f
    }
    val softnessScale = when (preset) {
        LightingPreset.SOFT -> 1.45f
        LightingPreset.DRAMATIC -> 0.65f
        LightingPreset.DAYLIGHT -> 0.80f
        else -> 1.0f
    }
    val effStrength = (shadowIntensity * themeAlphaScale).coerceIn(0.08f, 1.0f)

    // Pass 1: Soft directional cast shadow (drawn as a merged union-ish single path layer via offscreen alpha)
    val castBitmap = runCatching { Bitmap.createBitmap(bmpSize, bmpSize, Bitmap.Config.ARGB_8888) }.getOrNull()
    if (castBitmap != null) {
        val castCanvas = Canvas(castBitmap)
        val castSolidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(255, sr, sg, sb)
            style = Paint.Style.FILL
        }
        val blurPx = (bmpSize * 0.036f * softnessScale).coerceIn(4f, 34f)
        castSolidPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        val path = Path()
        for (hull in castHulls) {
            path.reset()
            path.moveTo(toBmpX(hull[0].x), toBmpY(hull[0].z))
            for (i in 1 until hull.size) {
                path.lineTo(toBmpX(hull[i].x), toBmpY(hull[i].z))
            }
            path.close()
            castCanvas.drawPath(path, castSolidPaint)
        }
        val compositePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (effStrength * 128f).toInt().coerceIn(14, 155)
        }
        canvas.drawBitmap(castBitmap, 0f, 0f, compositePaint)
        castBitmap.recycle()
    }

    // Pass 2: Tighter ambient-occlusion contact shadow right under base parts
    if (contactHulls.isNotEmpty()) {
        val aoBitmap = runCatching { Bitmap.createBitmap(bmpSize, bmpSize, Bitmap.Config.ARGB_8888) }.getOrNull()
        if (aoBitmap != null) {
            val aoCanvas = Canvas(aoBitmap)
            val aoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(255, sr, sg, sb)
                style = Paint.Style.FILL
                maskFilter = BlurMaskFilter((bmpSize * 0.018f).coerceIn(3f, 16f), BlurMaskFilter.Blur.NORMAL)
            }
            val path = Path()
            for (hull in contactHulls) {
                path.reset()
                path.moveTo(toBmpX(hull[0].x), toBmpY(hull[0].z))
                for (i in 1 until hull.size) {
                    path.lineTo(toBmpX(hull[i].x), toBmpY(hull[i].z))
                }
                path.close()
                aoCanvas.drawPath(path, aoPaint)
            }
            val compositeAo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (effStrength * 105f).toInt().coerceIn(16, 130)
            }
            canvas.drawBitmap(aoBitmap, 0f, 0f, compositeAo)
            aoBitmap.recycle()
        }
    }

    val texture = runCatching {
        ImageTexture.Builder()
            .bitmap(bmp, TextureType.COLOR)
            .build(engine)
    }.getOrNull()
    bmp.recycle()
    if (texture == null) return null

    val matInstance = materialLoader.createImageInstance(texture, FLOOR_SHADOW_SAMPLER)

    // Flat XZ quad with CCW upward-facing normal (+Y); Filament ImageTexture has v=1 at bitmap top
    val vertices = listOf(
        Geometry.Vertex(position = Float3(worldMinX, yFloorM, worldMinZ), normal = Float3(0f, 1f, 0f), uvCoordinate = Float2(0f, 1f)),
        Geometry.Vertex(position = Float3(worldMinX, yFloorM, worldMaxZ), normal = Float3(0f, 1f, 0f), uvCoordinate = Float2(0f, 0f)),
        Geometry.Vertex(position = Float3(worldMaxX, yFloorM, worldMaxZ), normal = Float3(0f, 1f, 0f), uvCoordinate = Float2(1f, 0f)),
        Geometry.Vertex(position = Float3(worldMaxX, yFloorM, worldMinZ), normal = Float3(0f, 1f, 0f), uvCoordinate = Float2(1f, 1f))
    )
    val indices = listOf(0, 1, 2, 0, 2, 3)

    val geom = Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)

    val node = GeometryNode(
        engine = engine,
        geometry = geom,
        materialInstance = matInstance
    ) {
        castShadows(false)
        receiveShadows(false)
        priority(1)
    }

    return ProjectedFloorShadow(
        node = node,
        texture = texture,
        material = matInstance
    )
}

/**
 * Andrew's monotone chain 2D convex hull (returns vertices in CCW order).
 */
private fun convexHull2D(points: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
    val sorted = points.distinctBy { (it.first * 1000f).toInt() to (it.second * 1000f).toInt() }
        .sortedWith(compareBy({ it.first }, { it.second }))
    if (sorted.size <= 2) return sorted

    fun cross(o: Pair<Float, Float>, a: Pair<Float, Float>, b: Pair<Float, Float>): Float =
        (a.first - o.first) * (b.second - o.second) - (a.second - o.second) * (b.first - o.first)

    val lower = ArrayList<Pair<Float, Float>>()
    for (p in sorted) {
        while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) {
            lower.removeAt(lower.lastIndex)
        }
        lower.add(p)
    }
    val upper = ArrayList<Pair<Float, Float>>()
    for (i in sorted.indices.reversed()) {
        val p = sorted[i]
        while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) {
            upper.removeAt(upper.lastIndex)
        }
        upper.add(p)
    }
    lower.removeAt(lower.lastIndex)
    upper.removeAt(upper.lastIndex)
    return lower + upper
}
