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
    val indirectLight = IndirectLight.Builder()
        .irradiance(
            2,
            floatArrayOf(
                0.92f * rig.skyBias.x, 0.90f * rig.skyBias.y, 0.86f * rig.skyBias.z,
                0.20f, 0.20f, 0.18f,
                0.06f, 0.06f, 0.06f,
                0.04f, 0.04f, 0.04f
            )
        )
        .intensity(rig.indirectIntensity * mult * ambientScale)
        .build(engine)
    val skybox = Skybox.Builder()
        .color(tintedR, tintedG, tintedB, 1.0f)
        .build(engine)
    return environmentLoader.createEnvironment(
        indirectLight = indirectLight,
        skybox = skybox
    )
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
