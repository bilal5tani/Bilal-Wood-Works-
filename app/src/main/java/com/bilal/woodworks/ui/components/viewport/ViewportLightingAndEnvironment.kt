package com.bilal.woodworks.ui.components.viewport

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.ui.components.lightingRigFor
import com.bilal.woodworks.ui.components.resolveFillLightDirection
import com.bilal.woodworks.ui.components.resolveKeyLightDirection
import com.bilal.woodworks.ui.components.resolveRimLightDirection
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Skybox
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.environment.Environment
import io.github.sceneview.loaders.EnvironmentLoader
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.LightNode
import io.github.sceneview.node.Node
import kotlin.math.roundToInt

internal fun applyViewportLightingRig(
    engine: Engine,
    mainLightNode: LightNode,
    fillLightNode: LightNode,
    backLightNode: LightNode,
    lightingBrightness: Float,
    lightingPreset: LightingPreset,
    shadowsEnabled: Boolean,
    lightAzimuthDeg: Float,
    lightElevationDeg: Float,
    shadowIntensity: Float,
    isWireframeMode: Boolean
) {
    val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
    val rig = lightingRigFor(lightingPreset)
    // Stronger shadow intensity deepens contrast by easing fill light slightly
    val contrastScale = (1.35f - shadowIntensity.coerceIn(0.15f, 1.0f) * 0.65f).coerceIn(0.55f, 1.25f)
    val keyDir = resolveKeyLightDirection(lightAzimuthDeg, lightElevationDeg)
    val fillDir = resolveFillLightDirection(lightAzimuthDeg)
    val rimDir = resolveRimLightDirection(lightAzimuthDeg)
    val shouldCast = shadowsEnabled && !isWireframeMode

    val lm = engine.lightManager
    val mainInst = lm.getInstance(mainLightNode.entity)
    if (mainInst != 0) {
        lm.setDirection(mainInst, keyDir.x, keyDir.y, keyDir.z)
        lm.setColor(mainInst, rig.keyColor.red, rig.keyColor.green, rig.keyColor.blue)
        lm.setIntensity(mainInst, rig.keyIntensity * mult)
        lm.setShadowCaster(mainInst, shouldCast)
    }
    val fillInst = lm.getInstance(fillLightNode.entity)
    if (fillInst != 0) {
        lm.setDirection(fillInst, fillDir.x, fillDir.y, fillDir.z)
        lm.setColor(fillInst, rig.fillColor.red, rig.fillColor.green, rig.fillColor.blue)
        lm.setIntensity(fillInst, rig.fillIntensity * mult * contrastScale)
        lm.setShadowCaster(fillInst, false)
    }
    val rimInst = lm.getInstance(backLightNode.entity)
    if (rimInst != 0) {
        lm.setDirection(rimInst, rimDir.x, rimDir.y, rimDir.z)
        lm.setColor(rimInst, rig.rimColor.red, rig.rimColor.green, rig.rimColor.blue)
        lm.setIntensity(rimInst, rig.rimIntensity * mult)
        lm.setShadowCaster(rimInst, false)
    }
}

internal fun createViewportStudioEnvironment(
    environmentLoader: EnvironmentLoader,
    engine: Engine,
    viewportTheme: ViewportTheme,
    lightingBrightness: Float,
    lightingPreset: LightingPreset,
    shadowIntensity: Float
): Environment {
    val mult = lightingBrightness.coerceIn(0.6f, 1.5f)
    val rig = lightingRigFor(lightingPreset)
    val ambientScale = (1.28f - shadowIntensity.coerceIn(0.15f, 1.0f) * 0.52f).coerceIn(0.62f, 1.2f)
    val (skyR, skyG, skyB) = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Triple(0.94f, 0.91f, 0.86f)
        ViewportTheme.LIGHT_CAD -> Triple(0.95f, 0.97f, 0.99f)
        ViewportTheme.DARK_STUDIO -> Triple(0.14f, 0.16f, 0.19f)
    }
    val tintedR = (skyR * rig.skyBias.x).coerceIn(0.05f, 1.0f)
    val tintedG = (skyG * rig.skyBias.y).coerceIn(0.05f, 1.0f)
    val tintedB = (skyB * rig.skyBias.z).coerceIn(0.05f, 1.0f)
    val (floorR, floorG, floorB) = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Triple(0.26f, 0.22f, 0.17f)
        ViewportTheme.LIGHT_CAD -> Triple(0.24f, 0.26f, 0.29f)
        ViewportTheme.DARK_STUDIO -> Triple(0.08f, 0.09f, 0.11f)
    }
    val indirectLight = IndirectLight.Builder()
        .irradiance(
            2,
            floatArrayOf(
                // Band 0: richer overall studio bounce
                0.96f * rig.skyBias.x, 0.94f * rig.skyBias.y, 0.90f * rig.skyBias.z,
                // Band 1 (Y): soft ceiling skylight (+) vs grounded floor bounce (-)
                floorR, floorG, floorB,
                // Band 1 (Z): gentle front key-side ambient separation
                0.14f * rig.skyBias.x, 0.13f * rig.skyBias.y, 0.11f * rig.skyBias.z,
                // Band 1 (X): subtle cool-to-warm lateral bounce across wood grain
                0.08f, 0.09f, 0.11f
            )
        )
        .intensity(rig.indirectIntensity * mult * ambientScale * 1.06f)
        .build(engine)
    val skybox = Skybox.Builder()
        .color(tintedR, tintedG, tintedB, 1.0f)
        .build(engine)
    return environmentLoader.createEnvironment(
        indirectLight = indirectLight,
        skybox = skybox
    )
}

internal data class StudioStageBundle(
    val nodes: List<GeometryNode>,
    val materials: List<MaterialInstance>,
    val textures: List<com.google.android.filament.Texture>
) {
    fun destroy(engine: Engine, materialLoader: MaterialLoader) {
        nodes.forEach { n -> runCatching { n.destroy() } }
        materials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
        textures.forEach { t -> runCatching { engine.destroyTexture(t) } }
    }
}

private val studioRepeatSampler: com.google.android.filament.TextureSampler by lazy {
    com.google.android.filament.TextureSampler(
        com.google.android.filament.TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        com.google.android.filament.TextureSampler.MagFilter.LINEAR,
        com.google.android.filament.TextureSampler.WrapMode.REPEAT
    )
}

internal fun buildStudioStageNodes(
    engine: Engine,
    materialLoader: MaterialLoader,
    viewportTheme: ViewportTheme,
    maxDimM: Float,
    centerX: Float = 0f,
    centerZ: Float = 0f,
    minZ: Float = -maxDimM * 0.4f,
    minY: Float = 0f
): StudioStageBundle {
    val nodes = mutableListOf<GeometryNode>()
    val materials = mutableListOf<MaterialInstance>()
    val textures = mutableListOf<com.google.android.filament.Texture>()

    val floorHalf = (maxDimM * 4.8f).coerceIn(5.5f, 16.0f)
    val floorY = minY - 0.004f
    val wallGap = (maxDimM * 0.55f).coerceIn(0.65f, 2.2f)
    val backZ = (minZ - wallGap).coerceAtMost(centerZ - 0.5f)
    val wallHalfW = floorHalf
    val wallH = (maxDimM * 2.8f).coerceIn(3.2f, 7.5f)
    val tileSizeFloorM = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> 0.92f
        ViewportTheme.LIGHT_CAD -> 0.85f
        ViewportTheme.DARK_STUDIO -> 0.80f
    }

    // 1. Procedural seamless floor texture (oak planks / travertine / smoked slate)
    val floorBmp = generateStudioFloorBitmap(viewportTheme, sizePx = 256)
    val floorTex = runCatching {
        io.github.sceneview.texture.ImageTexture.Builder()
            .bitmap(floorBmp, com.google.android.filament.utils.TextureType.COLOR)
            .build(engine)
    }.getOrNull()
    runCatching { floorBmp.recycle() }
    val floorRough = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> 0.56f
        ViewportTheme.LIGHT_CAD -> 0.72f
        ViewportTheme.DARK_STUDIO -> 0.48f
    }
    val floorReflect = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> 0.42f
        ViewportTheme.LIGHT_CAD -> 0.30f
        ViewportTheme.DARK_STUDIO -> 0.50f
    }
    val floorFallbackColor = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Color(0xFFD9C7AE)
        ViewportTheme.LIGHT_CAD -> Color(0xFFE7ECF2)
        ViewportTheme.DARK_STUDIO -> Color(0xFF232831)
    }
    val floorMat = if (floorTex != null) {
        textures.add(floorTex)
        materialLoader.createTextureInstance(floorTex, true, 0f, floorRough, floorReflect).also { mi ->
            runCatching { mi.setParameter("texture", floorTex, studioRepeatSampler) }
        }
    } else {
        materialLoader.createColorInstance(floorFallbackColor, 0f, floorRough, floorReflect)
    }
    materials.add(floorMat)

    val uvFloor = (floorHalf * 2f / tileSizeFloorM).coerceAtLeast(1f)
    val floorGeom = io.github.sceneview.geometries.Geometry.Builder(
        com.google.android.filament.RenderableManager.PrimitiveType.TRIANGLES
    )
        .vertices(
            listOf(
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX - floorHalf, floorY, centerZ - floorHalf),
                    normal = Float3(0f, 1f, 0f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(0f, 0f)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX + floorHalf, floorY, centerZ - floorHalf),
                    normal = Float3(0f, 1f, 0f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(uvFloor, 0f)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX + floorHalf, floorY, centerZ + floorHalf),
                    normal = Float3(0f, 1f, 0f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(uvFloor, uvFloor)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX - floorHalf, floorY, centerZ + floorHalf),
                    normal = Float3(0f, 1f, 0f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(0f, uvFloor)
                )
            )
        )
        .indices(listOf(0, 2, 1, 0, 3, 2))
        .build(engine)
    nodes.add(
        GeometryNode(engine = engine, geometry = floorGeom, materialInstance = floorMat).apply {
            val inst = engine.renderableManager.getInstance(entity)
            if (inst != 0) {
                engine.renderableManager.setCastShadows(inst, false)
                engine.renderableManager.setReceiveShadows(inst, true)
            }
        }
    )

    // 2. Architectural limewash/plaster back wall receiving real soft cast shadows
    val wallBmp = generateStudioWallBitmap(viewportTheme, sizePx = 256)
    val wallTex = runCatching {
        io.github.sceneview.texture.ImageTexture.Builder()
            .bitmap(wallBmp, com.google.android.filament.utils.TextureType.COLOR)
            .build(engine)
    }.getOrNull()
    runCatching { wallBmp.recycle() }
    val wallFallbackColor = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Color(0xFFEDE6DA)
        ViewportTheme.LIGHT_CAD -> Color(0xFFF3F6FA)
        ViewportTheme.DARK_STUDIO -> Color(0xFF282D36)
    }
    val wallMat = if (wallTex != null) {
        textures.add(wallTex)
        materialLoader.createTextureInstance(wallTex, true, 0f, 0.92f, 0.14f).also { mi ->
            runCatching { mi.setParameter("texture", wallTex, studioRepeatSampler) }
        }
    } else {
        materialLoader.createColorInstance(wallFallbackColor, 0f, 0.92f, 0.14f)
    }
    materials.add(wallMat)

    val wallUvX = (wallHalfW * 2f / 1.8f).coerceAtLeast(1f)
    val wallUvY = (wallH / 1.8f).coerceAtLeast(1f)
    val wallGeom = io.github.sceneview.geometries.Geometry.Builder(
        com.google.android.filament.RenderableManager.PrimitiveType.TRIANGLES
    )
        .vertices(
            listOf(
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX - wallHalfW, floorY, backZ),
                    normal = Float3(0f, 0f, 1f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(0f, wallUvY)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX + wallHalfW, floorY, backZ),
                    normal = Float3(0f, 0f, 1f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(wallUvX, wallUvY)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX + wallHalfW, floorY + wallH, backZ),
                    normal = Float3(0f, 0f, 1f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(wallUvX, 0f)
                ),
                io.github.sceneview.geometries.Geometry.Vertex(
                    position = Float3(centerX - wallHalfW, floorY + wallH, backZ),
                    normal = Float3(0f, 0f, 1f),
                    uvCoordinate = dev.romainguy.kotlin.math.Float2(0f, 0f)
                )
            )
        )
        .indices(listOf(0, 1, 2, 0, 2, 3))
        .build(engine)
    nodes.add(
        GeometryNode(engine = engine, geometry = wallGeom, materialInstance = wallMat).apply {
            val inst = engine.renderableManager.getInstance(entity)
            if (inst != 0) {
                engine.renderableManager.setCastShadows(inst, false)
                engine.renderableManager.setReceiveShadows(inst, true)
            }
        }
    )

    // 3. Crisp architectural baseboard molding along the floor-wall seam
    val baseboardH = 0.095f
    val baseboardD = 0.022f
    val baseboardColor = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Color(0xFFF6F1E8)
        ViewportTheme.LIGHT_CAD -> Color(0xFFFFFFFF)
        ViewportTheme.DARK_STUDIO -> Color(0xFF1A1E25)
    }
    val baseboardMat = materialLoader.createColorInstance(baseboardColor, 0f, 0.58f, 0.32f)
    materials.add(baseboardMat)
    val bbGeom = io.github.sceneview.geometries.Cube.Builder()
        .size(Float3(wallHalfW * 2f, baseboardH, baseboardD))
        .center(Float3(centerX, floorY + baseboardH * 0.5f, backZ + baseboardD * 0.5f))
        .build(engine)
    nodes.add(
        GeometryNode(engine = engine, geometry = bbGeom, materialInstance = baseboardMat).apply {
            val inst = engine.renderableManager.getInstance(entity)
            if (inst != 0) {
                engine.renderableManager.setCastShadows(inst, true)
                engine.renderableManager.setReceiveShadows(inst, true)
            }
        }
    )

    return StudioStageBundle(nodes = nodes, materials = materials, textures = textures)
}

private fun generateStudioFloorBitmap(
    viewportTheme: ViewportTheme,
    sizePx: Int
): android.graphics.Bitmap {
    val bmp = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
    val pixels = IntArray(sizePx * sizePx)
    when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> {
            // Seamless wide-plank warm European oak gallery flooring
            val planks = 4
            val plankH = sizePx / planks
            for (y in 0 until sizePx) {
                val pIdx = (y / plankH).coerceIn(0, planks - 1)
                val ly = y - pIdx * plankH
                val offset = ((pIdx * 173) % sizePx)
                val seamY = ly == 0 || ly == 1 || ly == plankH - 1
                val plankTint = (((pIdx * 53) % 19) - 9) * 1.4f
                for (x in 0 until sizePx) {
                    val sx = (x + offset) % sizePx
                    val seamX = sx == 0 || sx == 1
                    val wave = kotlin.math.sin((y * 0.37f) + kotlin.math.sin(x * 0.024543693f) * 3.1f)
                    val fine = kotlin.math.sin(y * 1.45f + x * 0.049087385f)
                    val grain = wave * 4.5f + fine * 1.8f
                    var r = 208f + plankTint + grain
                    var g = 186f + plankTint * 0.88f + grain * 0.85f
                    var b = 154f + plankTint * 0.72f + grain * 0.65f
                    if (seamY || seamX) {
                        r *= 0.68f; g *= 0.66f; b *= 0.64f
                    } else if (ly == 2) {
                        r += 6f; g += 5f; b += 4f
                    }
                    pixels[y * sizePx + x] = android.graphics.Color.rgb(
                        r.roundToInt().coerceIn(0, 255),
                        g.roundToInt().coerceIn(0, 255),
                        b.roundToInt().coerceIn(0, 255)
                    )
                }
            }
        }
        ViewportTheme.LIGHT_CAD, ViewportTheme.DARK_STUDIO -> {
            // Seamless large-format architectural travertine / smoked slate tiles
            val isDark = viewportTheme == ViewportTheme.DARK_STUDIO
            val tiles = 2
            val tileSz = sizePx / tiles
            val baseR = if (isDark) 42f else 228f
            val baseG = if (isDark) 47f else 232f
            val baseB = if (isDark) 55f else 237f
            for (y in 0 until sizePx) {
                val ty = y / tileSz
                val ly = y % tileSz
                val groutY = ly < 2 || ly >= tileSz - 1
                for (x in 0 until sizePx) {
                    val tx = x / tileSz
                    val lx = x % tileSz
                    val groutX = lx < 2 || lx >= tileSz - 1
                    val tileShift = (((tx * 7 + ty * 13) % 5) - 2) * (if (isDark) 2.2f else 2.8f)
                    val cloud = (kotlin.math.sin(x * 0.0368155f) * kotlin.math.cos(y * 0.0368155f) +
                        0.5f * kotlin.math.sin((x + y) * 0.073631f)) * (if (isDark) 4.0f else 4.5f)
                    val speckle = (((x * 374761393 + y * 668265263) ushr 24) and 0x0F) - 7.5f
                    var r = baseR + tileShift + cloud + speckle * 0.25f
                    var g = baseG + tileShift + cloud + speckle * 0.25f
                    var b = baseB + tileShift + cloud + speckle * 0.25f
                    if (groutX || groutY) {
                        val factor = if (isDark) 0.62f else 0.84f
                        r *= factor; g *= factor; b *= factor
                    }
                    pixels[y * sizePx + x] = android.graphics.Color.rgb(
                        r.roundToInt().coerceIn(0, 255),
                        g.roundToInt().coerceIn(0, 255),
                        b.roundToInt().coerceIn(0, 255)
                    )
                }
            }
        }
    }
    bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    return bmp
}

private fun generateStudioWallBitmap(
    viewportTheme: ViewportTheme,
    sizePx: Int
): android.graphics.Bitmap {
    val bmp = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
    val pixels = IntArray(sizePx * sizePx)
    val (baseR, baseG, baseB) = when (viewportTheme) {
        ViewportTheme.WARM_STUDIO -> Triple(236f, 229f, 217f)
        ViewportTheme.LIGHT_CAD -> Triple(242f, 246f, 250f)
        ViewportTheme.DARK_STUDIO -> Triple(42f, 47f, 56f)
    }
    val amp = if (viewportTheme == ViewportTheme.DARK_STUDIO) 4.5f else 5.5f
    for (y in 0 until sizePx) {
        val vGrad = (1f - (y.toFloat() / sizePx)) * (if (viewportTheme == ViewportTheme.DARK_STUDIO) 4f else 6f)
        for (x in 0 until sizePx) {
            val plaster = (
                kotlin.math.sin(x * 0.024543693f) * kotlin.math.cos(y * 0.024543693f) * 0.55f +
                    kotlin.math.sin((x * 2 - y) * 0.024543693f) * 0.30f +
                    kotlin.math.cos((x + y * 3) * 0.012271846f) * 0.25f
                ) * amp
            val grain = ((((x * 1103515245 + y * 12345) ushr 22) and 0x07) - 3.5f) * 0.45f
            pixels[y * sizePx + x] = android.graphics.Color.rgb(
                (baseR + plaster + grain + vGrad).roundToInt().coerceIn(0, 255),
                (baseG + plaster * 0.96f + grain + vGrad).roundToInt().coerceIn(0, 255),
                (baseB + plaster * 0.90f + grain + vGrad).roundToInt().coerceIn(0, 255)
            )
        }
    }
    bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    return bmp
}

internal fun applyPhotorealisticViewportQuality(
    engine: Engine,
    filamentView: com.google.android.filament.View,
    shadowsEnabled: Boolean
): com.google.android.filament.ColorGrading? {
    // Keep interactive 3D viewport fast & responsive: disable heavy per-frame SSAO & Bloom,
    // use lightweight PCF shadows, and turn full DPCF+SSAO+Bloom on only for Offline Studio renders.
    runCatching {
        filamentView.antiAliasing = com.google.android.filament.View.AntiAliasing.FXAA
        filamentView.setShadowType(com.google.android.filament.View.ShadowType.PCF)
        filamentView.ambientOcclusionOptions = com.google.android.filament.View.AmbientOcclusionOptions().apply {
            enabled = false
        }
        filamentView.bloomOptions = com.google.android.filament.View.BloomOptions().apply {
            enabled = false
        }
    }
    return runCatching {
        val cg = com.google.android.filament.ColorGrading.Builder()
            .toneMapper(com.google.android.filament.ToneMapper.ACES())
            .exposure(0.06f)
            .contrast(1.06f)
            .saturation(1.08f)
            .build(engine)
        filamentView.colorGrading = cg
        cg
    }.getOrNull()
}

internal fun applyOfflineRenderQuality(
    filamentView: com.google.android.filament.View,
    shadowsEnabled: Boolean
) {
    runCatching {
        filamentView.antiAliasing = com.google.android.filament.View.AntiAliasing.FXAA
        filamentView.dynamicResolutionOptions = com.google.android.filament.View.DynamicResolutionOptions().apply {
            enabled = false
        }
        filamentView.setShadowType(
            if (shadowsEnabled) {
                com.google.android.filament.View.ShadowType.DPCF
            } else {
                com.google.android.filament.View.ShadowType.PCF
            }
        )
        filamentView.softShadowOptions = com.google.android.filament.View.SoftShadowOptions().apply {
            penumbraScale = 1.75f
            penumbraRatioScale = 1.35f
        }
        filamentView.ambientOcclusionOptions = com.google.android.filament.View.AmbientOcclusionOptions().apply {
            enabled = true
            radius = 0.28f
            power = 1.38f
            bias = 0.0004f
            intensity = 1.70f
            quality = com.google.android.filament.View.QualityLevel.HIGH
            lowPassFilter = com.google.android.filament.View.QualityLevel.HIGH
            upsampling = com.google.android.filament.View.QualityLevel.HIGH
            bentNormals = false
        }
        filamentView.bloomOptions = com.google.android.filament.View.BloomOptions().apply {
            enabled = true
            strength = 0.048f
            threshold = true
            highlight = 10.0f
            quality = com.google.android.filament.View.QualityLevel.MEDIUM
        }
    }
}

internal fun restoreInteractiveViewportQuality(
    filamentView: com.google.android.filament.View,
    shadowsEnabled: Boolean
) {
    runCatching {
        filamentView.setShadowType(com.google.android.filament.View.ShadowType.PCF)
        filamentView.ambientOcclusionOptions = com.google.android.filament.View.AmbientOcclusionOptions().apply {
            enabled = false
        }
        filamentView.bloomOptions = com.google.android.filament.View.BloomOptions().apply {
            enabled = false
        }
    }
}

internal fun syncViewportShadowFlags(
    engine: Engine,
    partBindings: List<PartNodeBinding>,
    shadowsEnabled: Boolean,
    isWireframeMode: Boolean
) {
    val rm = engine.renderableManager
    val enableShadows = shadowsEnabled && !isWireframeMode
    partBindings.forEach { binding ->
        val inst = rm.getInstance(binding.node.entity)
        if (inst != 0) {
            val isGlass = binding.part.materialCategory == MaterialCategory.GLASS
            rm.setCastShadows(inst, enableShadows && !isGlass)
            rm.setReceiveShadows(inst, enableShadows)
        }
    }
}

internal fun rebuildViewportFloorGridAndAxes(
    engine: Engine,
    materialLoader: MaterialLoader,
    childNodes: MutableList<Node>,
    gridNodes: MutableList<Node>,
    showGrid: Boolean,
    gridSpacingMm: Int,
    showAxes: Boolean,
    viewportTheme: ViewportTheme,
    maxDimM: Float,
    isWireframeMode: Boolean,
    wirePalette: WireframeThemePalette,
    axisXMat: MaterialInstance,
    axisYMat: MaterialInstance,
    axisZMat: MaterialInstance
) {
    if (gridNodes.isNotEmpty()) {
        childNodes.removeAll(gridNodes.toSet())
        gridNodes.clear()
    }
    val stepM = (gridSpacingMm.coerceIn(25, 600) / 1000f)
    val halfCells = ((maxOf(maxDimM * 1.4f, 1.5f) / stepM).roundToInt()).coerceIn(6, 28)
    val halfExtent = halfCells * stepM

    if (showGrid) {
        val (minorColor, majorColor) = if (isWireframeMode) {
            wirePalette.gridMinor to wirePalette.gridMajor
        } else {
            when (viewportTheme) {
                ViewportTheme.WARM_STUDIO -> Color(0xFFC9BCA9) to Color(0xFF9C8B75)
                ViewportTheme.LIGHT_CAD -> Color(0xFFCBD5E1) to Color(0xFF94A3B8)
                ViewportTheme.DARK_STUDIO -> Color(0xFF394252) to Color(0xFF5A687D)
            }
        }
        val minorMat = materialLoader.createColorInstance(minorColor, metallic = 0f, roughness = 0.95f, reflectance = 0f)
        val majorMat = materialLoader.createColorInstance(majorColor, metallic = 0f, roughness = 0.95f, reflectance = 0f)
        val minorGeom = buildFloorGridGeometry(engine, halfCells, stepM, yM = -0.002f, majorOnly = false, majorEvery = 4)
        val majorGeom = buildFloorGridGeometry(engine, halfCells, stepM, yM = -0.0015f, majorOnly = true, majorEvery = 4)
        minorGeom?.let { g ->
            GeometryNode(engine = engine, geometry = g, materialInstance = minorMat).also {
                gridNodes.add(it)
                childNodes.add(it)
            }
        }
        majorGeom?.let { g ->
            GeometryNode(engine = engine, geometry = g, materialInstance = majorMat).also {
                gridNodes.add(it)
                childNodes.add(it)
            }
        }
    }

    if (showAxes) {
        val axisLen = halfExtent.coerceAtLeast(1.2f)
        val xGeom = buildAxisLineGeometry(engine, Float3(-axisLen, -0.001f, 0f), Float3(axisLen, -0.001f, 0f))
        val zGeom = buildAxisLineGeometry(engine, Float3(0f, -0.001f, -axisLen), Float3(0f, -0.001f, axisLen))
        val yGeom = buildAxisLineGeometry(engine, Float3(0f, 0f, 0f), Float3(0f, 0.35f, 0f))
        listOf(
            xGeom to axisXMat,
            zGeom to axisZMat,
            yGeom to axisYMat
        ).forEach { (geom, mat) ->
            GeometryNode(engine = engine, geometry = geom, materialInstance = mat).also {
                gridNodes.add(it)
                childNodes.add(it)
            }
        }
    }
}
