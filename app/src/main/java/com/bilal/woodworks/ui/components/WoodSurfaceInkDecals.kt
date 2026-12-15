package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.PartDimensionBreakdown
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal data class BuiltWoodDecal(
    val nodes: List<GeometryNode>,
    val textures: List<Texture>,
    val materials: List<MaterialInstance>
)

private data class LocalFaceBasis(
    val normal: Float3,
    val right: Float3,
    val up: Float3,
    val halfNormal: Float,
    val halfRight: Float,
    val halfUp: Float
)

private data class OrientedDecalQuad(
    val center: Float3,
    val textRight: Float3,
    val textUp: Float3,
    val normal: Float3,
    val halfW: Float,
    val halfH: Float
) {
    val worldW: Float get() = halfW * 2f
    val worldH: Float get() = halfH * 2f
    val aspect: Float get() = (worldW / worldH.coerceAtLeast(0.005f)).coerceAtLeast(1f)
}

private val DECAL_SAMPLER by lazy {
    TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    ).apply {
        anisotropy = 8.0f
    }
}

/**
 * Builds true 3D Filament surface decals glued 0.9 mm outside the visible wood faces
 * so dimension markings rotate in 3D perspective, occlude behind other parts, and zoom
 * in/out 1:1 with the timber piece itself.
 */
internal fun buildWoodPartSurfaceDecals(
    engine: Engine,
    materialLoader: MaterialLoader,
    part: WoodPart,
    breakdown: PartDimensionBreakdown,
    bodyW: Float,
    bodyH: Float,
    bodyD: Float,
    baseHex: Long,
    isSelected: Boolean,
    isWireframeMode: Boolean,
    viewportTheme: ViewportTheme,
    unitSystem: UnitSystem
): BuiltWoodDecal {
    if (!isSelected && (part.materialCategory == MaterialCategory.HARDWARE || part.materialCategory == MaterialCategory.FINISHING)) {
        return BuiltWoodDecal(emptyList(), emptyList(), emptyList())
    }

    val hx = bodyW * 0.5f
    val hy = bodyH * 0.5f
    val hz = bodyD * 0.5f
    val eps = 0.0009f

    // Verified right-handed face frames (right x up == normal)
    val zPair = listOf(
        LocalFaceBasis(Float3(0f, 0f, 1f), Float3(1f, 0f, 0f), Float3(0f, 1f, 0f), hz, hx, hy),
        LocalFaceBasis(Float3(0f, 0f, -1f), Float3(-1f, 0f, 0f), Float3(0f, 1f, 0f), hz, hx, hy)
    )
    val xPair = listOf(
        LocalFaceBasis(Float3(1f, 0f, 0f), Float3(0f, 0f, -1f), Float3(0f, 1f, 0f), hx, hz, hy),
        LocalFaceBasis(Float3(-1f, 0f, 0f), Float3(0f, 0f, 1f), Float3(0f, 1f, 0f), hx, hz, hy)
    )
    val yPair = listOf(
        LocalFaceBasis(Float3(0f, 1f, 0f), Float3(1f, 0f, 0f), Float3(0f, 0f, -1f), hy, hx, hz),
        LocalFaceBasis(Float3(0f, -1f, 0f), Float3(1f, 0f, 0f), Float3(0f, 0f, 1f), hy, hx, hz)
    )

    val rankedPairs = listOf(
        Triple(bodyW * bodyH, min(bodyW, bodyH), zPair),
        Triple(bodyD * bodyH, min(bodyD, bodyH), xPair),
        Triple(bodyW * bodyD, min(bodyW, bodyD), yPair)
    ).sortedByDescending { it.first }

    val selectedPairs = mutableListOf<List<LocalFaceBasis>>()
    val primary = rankedPairs.firstOrNull()
    if (primary != null && primary.first >= 0.0012f && primary.second >= 0.014f) {
        selectedPairs.add(primary.third)
    }
    val secondary = rankedPairs.getOrNull(1)
    if (secondary != null && secondary.second >= 0.028f && secondary.first >= 0.0020f) {
        selectedPairs.add(secondary.third)
    }
    if (selectedPairs.isEmpty()) {
        return BuiltWoodDecal(emptyList(), emptyList(), emptyList())
    }

    fun orientFace(face: LocalFaceBasis): OrientedDecalQuad {
        val center = Float3(
            face.normal.x * (face.halfNormal + eps),
            face.normal.y * (face.halfNormal + eps),
            face.normal.z * (face.halfNormal + eps)
        )
        // Rotate 90 degrees CCW in the face plane on tall narrow posts/stiles so writing runs along the grain
        return if (face.halfRight >= face.halfUp * 0.72f) {
            OrientedDecalQuad(
                center = center,
                textRight = face.right,
                textUp = face.up,
                normal = face.normal,
                halfW = face.halfRight,
                halfH = face.halfUp
            )
        } else {
            OrientedDecalQuad(
                center = center,
                textRight = face.up,
                textUp = Float3(-face.right.x, -face.right.y, -face.right.z),
                normal = face.normal,
                halfW = face.halfUp,
                halfH = face.halfRight
            )
        }
    }

    // Group quads by similar world aspect ratio so square posts share 1 texture across 4 faces
    val orientedQuads = selectedPairs.flatten().map(::orientFace)
    val aspectBuckets = mutableListOf<MutableList<OrientedDecalQuad>>()
    for (quad in orientedQuads) {
        val existing = aspectBuckets.firstOrNull { bucket ->
            val refAspect = bucket.first().aspect
            abs(quad.aspect - refAspect) / refAspect <= 0.22f
        }
        if (existing != null) existing.add(quad) else aspectBuckets.add(mutableListOf(quad))
    }

    val builtNodes = mutableListOf<GeometryNode>()
    val builtTextures = mutableListOf<Texture>()
    val builtMaterials = mutableListOf<MaterialInstance>()

    for (bucket in aspectBuckets) {
        val ref = bucket.first()
        val bitmap = renderWoodInkBitmap(
            part = part,
            breakdown = breakdown,
            faceAspect = ref.aspect,
            faceMinSideM = min(ref.worldW, ref.worldH),
            baseHex = baseHex,
            isSelected = isSelected,
            isWireframeMode = isWireframeMode,
            viewportTheme = viewportTheme,
            unitSystem = unitSystem
        ) ?: continue

        val texture = runCatching {
            ImageTexture.Builder()
                .bitmap(bitmap, TextureType.COLOR)
                .build(engine)
        }.getOrNull()
        bitmap.recycle()
        if (texture == null) continue

        val matInstance = materialLoader.createImageInstance(texture, DECAL_SAMPLER)
        val geometry = buildDecalQuadsGeometry(engine, bucket)
        val node = GeometryNode(
            engine = engine,
            geometry = geometry,
            materialInstance = matInstance
        ) {
            castShadows(false)
            receiveShadows(false)
            priority(5)
        }

        builtNodes.add(node)
        builtTextures.add(texture)
        builtMaterials.add(matInstance)
    }

    return BuiltWoodDecal(
        nodes = builtNodes,
        textures = builtTextures,
        materials = builtMaterials
    )
}

private fun buildDecalQuadsGeometry(
    engine: Engine,
    quads: List<OrientedDecalQuad>
): Geometry {
    val vertices = ArrayList<Geometry.Vertex>(quads.size * 4)
    val indices = ArrayList<Int>(quads.size * 6)

    for (q in quads) {
        val baseIdx = vertices.size
        val rx = q.textRight.x * q.halfW
        val ry = q.textRight.y * q.halfW
        val rz = q.textRight.z * q.halfW
        val ux = q.textUp.x * q.halfH
        val uy = q.textUp.y * q.halfH
        val uz = q.textUp.z * q.halfH
        val c = q.center

        // 0: bottom-left (0, 0), 1: top-left (0, 1), 2: top-right (1, 1), 3: bottom-right (1, 0)
        vertices.add(Geometry.Vertex(position = Float3(c.x - rx - ux, c.y - ry - uy, c.z - rz - uz), normal = q.normal, uvCoordinate = Float2(0f, 0f)))
        vertices.add(Geometry.Vertex(position = Float3(c.x - rx + ux, c.y - ry + uy, c.z - rz + uz), normal = q.normal, uvCoordinate = Float2(0f, 1f)))
        vertices.add(Geometry.Vertex(position = Float3(c.x + rx + ux, c.y + ry + uy, c.z + rz + uz), normal = q.normal, uvCoordinate = Float2(1f, 1f)))
        vertices.add(Geometry.Vertex(position = Float3(c.x + rx - ux, c.y + ry - uy, c.z + rz - uz), normal = q.normal, uvCoordinate = Float2(1f, 0f)))

        // CCW outward winding matching SceneView Plane indices [3, 1, 0, 3, 2, 1]
        indices.add(baseIdx + 3)
        indices.add(baseIdx + 1)
        indices.add(baseIdx + 0)
        indices.add(baseIdx + 3)
        indices.add(baseIdx + 2)
        indices.add(baseIdx + 1)
    }

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

private fun renderWoodInkBitmap(
    part: WoodPart,
    breakdown: PartDimensionBreakdown,
    faceAspect: Float,
    faceMinSideM: Float,
    baseHex: Long,
    isSelected: Boolean,
    isWireframeMode: Boolean,
    viewportTheme: ViewportTheme,
    unitSystem: UnitSystem
): Bitmap? {
    val safeAspect = faceAspect.coerceIn(1f, 24f)
    val targetMaxW = if (isSelected) 1024 else 640
    val bmpW = targetMaxW
    val bmpH = (targetMaxW / safeAspect).roundToInt().coerceIn(52, targetMaxW)

    val bmp = runCatching { Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888) }.getOrNull()
        ?: return null
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

    val woodColor = Color(baseHex)
    val lum = 0.299f * woodColor.red + 0.587f * woodColor.green + 0.114f * woodColor.blue

    val (mainInkColor, accentInkColor, shadowColor, tickColor) = when {
        isWireframeMode -> {
            if (viewportTheme == ViewportTheme.DARK_STUDIO) {
                QuadColors(0xFFF8FAFC.toInt(), 0xFFFDE68A.toInt(), 0xCC0F172A.toInt(), 0xAA94A3B8.toInt())
            } else {
                QuadColors(0xFF0F172A.toInt(), 0xFFB45309.toInt(), 0xBBFBF6EE.toInt(), 0x88334155.toInt())
            }
        }
        part.materialCategory == MaterialCategory.GLASS || part.materialCategory == MaterialCategory.MIRROR -> {
            QuadColors(0xFF0F172A.toInt(), 0xFFB45309.toInt(), 0xCCF8FAFC.toInt(), 0x88334155.toInt())
        }
        lum < 0.44f -> {
            // Rich hardwood: warm carpenter chalk white + amber accent directly on wood
            QuadColors(
                main = 0xFFFFFBF0.toInt(),
                accent = 0xFFFDE68A.toInt(),
                shadow = 0xB8140B06.toInt(),
                tick = 0x99FFFBF0.toInt()
            )
        }
        else -> {
            // Light softwood / laminate / white PVC: crisp dark carpenter pencil ink directly on wood
            QuadColors(
                main = 0xFF1A1008.toInt(),
                accent = if (isSelected) 0xFF9A3412.toInt() else 0xFF3E2723.toInt(),
                shadow = 0xB8FFFDF8.toInt(),
                tick = 0x881A1008.toInt()
            )
        }
    }

    val lStr = UnitConverter.format(part.lengthMm, unitSystem)
    val wStr = UnitConverter.format(part.widthMm, unitSystem)
    val tStr = UnitConverter.format(part.thicknessMm, unitSystem)
    val clearLStr = UnitConverter.format(breakdown.clearLengthMm, unitSystem)
    val clearWStr = UnitConverter.format(breakdown.clearWidthMm, unitSystem)
    val clearHStr = UnitConverter.format(breakdown.clearHeightMm, unitSystem)

    val hasChool = breakdown.totalChoolLengthMm > 0.5
    val choolStr = if (hasChool) {
        val totalC = UnitConverter.format(breakdown.totalChoolLengthMm, unitSystem)
        if (breakdown.choolEndCount > 1) {
            "$totalC (${breakdown.choolEndCount}× ${UnitConverter.format(breakdown.singleChoolDepthMm, unitSystem)})"
        } else {
            totalC
        }
    } else {
        ""
    }

    val lines = mutableListOf<Pair<String, Int>>() // text to inkColor
    val cleanName = part.name.trim().take(20)
    when {
        isSelected && hasChool && bmpH >= 150 -> {
            lines.add("$cleanName  •  Total $lStr" to mainInkColor)
            lines.add("Chool: $choolStr" to accentInkColor)
            lines.add("No Chool: $clearLStr × $clearWStr × $clearHStr" to mainInkColor)
        }
        isSelected && hasChool && bmpH >= 86 -> {
            lines.add("Total $lStr  |  Chool: $choolStr" to accentInkColor)
            lines.add("Body: $clearLStr × $clearWStr × $clearHStr" to mainInkColor)
        }
        isSelected && hasChool -> {
            lines.add("Tot $lStr | Ch $choolStr | $clearLStr×$clearWStr×$clearHStr" to mainInkColor)
        }
        isSelected && bmpH >= 86 -> {
            lines.add(cleanName to accentInkColor)
            lines.add("$lStr × $wStr × $tStr" to mainInkColor)
        }
        isSelected -> {
            lines.add("$cleanName: $lStr × $wStr × $tStr" to mainInkColor)
        }
        bmpH >= 165 && faceMinSideM >= 0.08f -> {
            lines.add(cleanName to accentInkColor)
            lines.add("$lStr × $wStr × $tStr" to mainInkColor)
        }
        else -> {
            lines.add("$lStr × $wStr × $tStr" to mainInkColor)
        }
    }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val maxAllowedWidth = bmpW * 0.82f
    val verticalBudget = bmpH * 0.72f
    val lineCount = lines.size
    var textSizePx = (verticalBudget / (lineCount * 1.24f)).coerceIn(14f, 64f)

    // Shrink uniformly if any line exceeds board length width
    for ((lineText, _) in lines) {
        textPaint.textSize = textSizePx
        val w = textPaint.measureText(lineText)
        if (w > maxAllowedWidth && w > 1f) {
            textSizePx *= (maxAllowedWidth / w)
        }
    }
    textSizePx = textSizePx.coerceAtLeast(11f)
    textPaint.textSize = textSizePx

    val lineHeight = textSizePx * 1.22f
    val totalBlockH = lineCount * lineHeight
    val cy = bmpH * 0.5f
    val cx = bmpW * 0.5f
    val startBaselineY = cy - totalBlockH * 0.5f + textSizePx * 0.88f

    var maxLinePixelW = 0f
    lines.forEachIndexed { idx, (lineText, color) ->
        val sz = if (idx == 0 && lineCount >= 2 && !isSelected) textSizePx * 0.82f else textSizePx
        textPaint.textSize = sz
        textPaint.color = color
        textPaint.setShadowLayer(
            (sz * 0.14f).coerceIn(1.5f, 5f),
            0f,
            (sz * 0.05f).coerceIn(0.5f, 2f),
            shadowColor
        )
        maxLinePixelW = max(maxLinePixelW, textPaint.measureText(lineText))
        canvas.drawText(lineText, cx, startBaselineY + idx * lineHeight, textPaint)
    }

    // Draw carpenter dimension witness ticks & extension lines along the board ends
    val marginX = max(12f, bmpW * 0.03f)
    val gapHalf = maxLinePixelW * 0.5f + max(14f, bmpW * 0.025f)
    if (cx - marginX > gapHalf + 10f && bmpH >= 48) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tickColor
            strokeWidth = (bmpH * 0.032f).coerceIn(1.6f, 3.8f)
            style = Paint.Style.STROKE
        }
        val tickHalfH = (min(textSizePx * 0.55f, bmpH * 0.24f)).coerceAtLeast(5f)
        // Left & right extension hairlines
        canvas.drawLine(marginX, cy, cx - gapHalf, cy, linePaint)
        canvas.drawLine(cx + gapHalf, cy, bmpW - marginX, cy, linePaint)
        // Left & right perpendicular carpenter ticks
        canvas.drawLine(marginX, cy - tickHalfH, marginX, cy + tickHalfH, linePaint)
        canvas.drawLine(bmpW - marginX, cy - tickHalfH, bmpW - marginX, cy + tickHalfH, linePaint)
    }

    return bmp
}

private data class QuadColors(
    val main: Int,
    val accent: Int,
    val shadow: Int,
    val tick: Int
)
