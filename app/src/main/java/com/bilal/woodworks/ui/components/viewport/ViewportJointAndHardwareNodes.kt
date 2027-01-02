package com.bilal.woodworks.ui.components.viewport

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.IsolateMode
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.SpatialBvh
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.ui.components.Hardware3DNodeBuilder
import com.bilal.woodworks.ui.components.HardwareNodeBinding
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialTextureGenerator
import com.bilal.woodworks.ui.components.WoodPbrMaterialFactory
import com.bilal.woodworks.ui.components.Shape3DMeshBuilder
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.utils.TextureType
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Size
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.RenderableNode
import io.github.sceneview.texture.ImageTexture
import kotlin.math.abs

internal data class ViewportSceneBuildResult(
    val leafBounds: Map<String, Pair<Float, Float>>,
    val partBindings: List<PartNodeBinding>,
    val partBvh: SpatialBvh,
    val choolBindings: List<ChoolNodeBinding>,
    val mortiseBindings: List<MortiseNodeBinding>,
    val hardwareBindings: List<HardwareNodeBinding>
)

internal fun rebuildViewportSceneNodes(
    engine: Engine,
    materialLoader: MaterialLoader,
    design: DesignModel,
    rates: Map<String, MaterialRateInfo>,
    isWireframeMode: Boolean,
    choolJoints: List<FrameChoolJoint>,
    centerY: Float,
    openProgress: Float,
    explodedFactor: Float,
    childNodes: MutableList<Node>,
    partNodesMap: MutableMap<Node, String>,
    extraPartNodes: MutableList<Node>,
    activePartMaterials: MutableList<MaterialInstance>,
    cachedFinishTextures: MutableMap<String, Texture>,
    wireMats: WireframeMaterialSet,
    tenonEdgeMat: MaterialInstance,
    mortisePocketMat: MaterialInstance,
    mortiseRimMat: MaterialInstance
): ViewportSceneBuildResult {
    val wireSelectedMat = wireMats.selected
    val wireDefaultMat = wireMats.default
    val choolSelectedMat = wireMats.choolSelected
    val choolMortiseMat = wireMats.choolMortise
    val choolHalfLapMat = wireMats.choolHalfLap
    val choolDovetailMat = wireMats.choolDovetail
    val choolDadoMat = wireMats.choolDado
    val choolShoulderMat = wireMats.choolShoulder

    val oldNodes = (partNodesMap.keys + extraPartNodes).distinct()
    partNodesMap.clear()
    extraPartNodes.clear()
    if (oldNodes.isNotEmpty()) {
        childNodes.removeAll(oldNodes.toSet())
        oldNodes.forEach { n -> runCatching { n.destroy() } }
    }
    activePartMaterials.forEach { m -> runCatching { materialLoader.destroyMaterialInstance(m) } }
    activePartMaterials.clear()

    val leafBounds = mutableMapOf<String, Pair<Float, Float>>()
    design.parts.forEach { p ->
        if (p.groupId.startsWith("leaf_") || p.groupId.startsWith("pane_")) {
            val (bw, _, _) = resolveBoxDimensionsM(p)
            val cx = (p.positionMm.x / 1000.0).toFloat()
            val minX = cx - bw / 2f
            val maxX = cx + bw / 2f
            val existing = leafBounds[p.groupId]
            leafBounds[p.groupId] = if (existing == null) {
                minX to maxX
            } else {
                minOf(existing.first, minX) to maxOf(existing.second, maxX)
            }
        }
    }

    val nodesToAdd = ArrayList<Node>(design.parts.size + choolJoints.size * 4)
    val newBindings = ArrayList<PartNodeBinding>(design.parts.size)
    val pendingMortiseCavities = ArrayList<Pair<String, MortiseNodeBinding>>(choolJoints.size)
    val carvedMortisePartIds = HashSet<String>(choolJoints.size)
    design.parts.forEach { part ->
        val (boxW, boxH, boxD) = resolveBoxDimensionsM(part)
        val factoryHex = MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
        val rateHex = rates[part.materialId]?.colorHex
        val explicitFinish = MaterialFinishCatalog.findById(part.surfaceFinishId)
        val hasCustomRateColor = rateHex != null && rateHex != factoryHex
        val resolvedFinish = explicitFinish ?: if (part.customColorHex == null && !hasCustomRateColor) {
            MaterialFinishCatalog.defaultFinishForMaterial(part.materialId)
        } else {
            null
        }
        val baseHex = explicitFinish?.baseColorHex
            ?: part.customColorHex
            ?: rateHex
            ?: factoryHex

        var bodyLocalOffsetM = Float3(0f, 0f, 0f)
        var renderedBodyW = boxW
        var renderedBodyH = boxH
        var renderedBodyD = boxD
        val node: Node = if (isWireframeMode) {
            val geom = buildWireframeBoxGeometry(engine, boxW, boxH, boxD)
            GeometryNode(
                engine = engine,
                geometry = geom,
                materialInstance = wireDefaultMat
            )
        } else {
            val shouldered = FrameJoineryEngine.computeShoulderedBodySpan(part, choolJoints)
            val bodyW = (shouldered.bodySizeMm.x / 1000.0).toFloat().coerceAtLeast(0.005f)
            val bodyH = (shouldered.bodySizeMm.y / 1000.0).toFloat().coerceAtLeast(0.005f)
            val bodyD = (shouldered.bodySizeMm.z / 1000.0).toFloat().coerceAtLeast(0.005f)
            renderedBodyW = bodyW
            renderedBodyH = bodyH
            renderedBodyD = bodyD
            bodyLocalOffsetM = Float3(
                ((shouldered.bodyCenterMm.x - part.positionMm.x) / 1000.0).toFloat(),
                ((shouldered.bodyCenterMm.y - part.positionMm.y) / 1000.0).toFloat(),
                ((shouldered.bodyCenterMm.z - part.positionMm.z) / 1000.0).toFloat()
            )

            val renderColor = Color(baseHex)
            val roughness = resolvedFinish?.roughness ?: when (part.materialCategory) {
                MaterialCategory.GLASS -> 0.14f
                MaterialCategory.MIRROR -> 0.12f
                MaterialCategory.HARDWARE -> 0.35f
                else -> 0.72f
            }
            val metallic = resolvedFinish?.metallic ?: when (part.materialCategory) {
                MaterialCategory.HARDWARE -> 0.25f
                MaterialCategory.MIRROR -> 0.15f
                MaterialCategory.GLASS -> 0.05f
                else -> 0.0f
            }
            val reflectance = resolvedFinish?.reflectance ?: when (part.materialCategory) {
                MaterialCategory.MIRROR -> 0.9f
                MaterialCategory.GLASS -> 0.75f
                MaterialCategory.HARDWARE -> 0.65f
                else -> 0.3f
            }

            val isWoodTexPart = resolvedFinish != null && resolvedFinish.isWoodTexture &&
                part.materialCategory != MaterialCategory.GLASS &&
                part.materialCategory != MaterialCategory.MIRROR &&
                part.materialCategory != MaterialCategory.HARDWARE
            val verticalGrain = MaterialTextureGenerator.resolveVerticalGrain(part.grainDirection)
            val matInstance = if (isWoodTexPart && resolvedFinish != null) {
                WoodPbrMaterialFactory.createOrGetWoodPbrMaterialInstance(
                    engine = engine,
                    materialLoader = materialLoader,
                    spec = resolvedFinish,
                    verticalGrain = verticalGrain,
                    textureCache = cachedFinishTextures
                )
            } else {
                materialLoader.createColorInstance(
                    color = renderColor,
                    metallic = metallic,
                    roughness = roughness,
                    reflectance = reflectance
                )
            }
            activePartMaterials.add(matInstance)
            val incomingMortiseJoints = choolJoints.filter { joint ->
                joint.mortisePartId == part.id && isCarvedMortiseGeometry(joint.jointType.spec.geometryKind)
            }
            val tilt = part.tiltRotationDeg
            val canCarveMortise = incomingMortiseJoints.isNotEmpty() &&
                abs(tilt.rx) <= 0.5 && abs(tilt.ry) <= 0.5 && abs(tilt.rz) <= 0.5
            if (canCarveMortise) {
                carvedMortisePartIds.add(part.id)
                val carved = buildCarvedMortiseGeometries(
                    engine = engine,
                    bodyW = bodyW,
                    bodyH = bodyH,
                    bodyD = bodyD,
                    bodyCenterMm = shouldered.bodyCenterMm,
                    incomingJoints = incomingMortiseJoints
                )
                if (carved.cavityGeometry != null) {
                    val cavityNode = GeometryNode(
                        engine = engine,
                        geometry = carved.cavityGeometry,
                        materialInstance = mortisePocketMat
                    )
                    val cavityMb = MortiseNodeBinding(
                        node = cavityNode,
                        rimNode = null,
                        joint = incomingMortiseJoints.first(),
                        mortisePart = part,
                        localOffsetM = bodyLocalOffsetM,
                        alwaysShowInSolid = true
                    )
                    extraPartNodes.add(cavityNode)
                    pendingMortiseCavities.add(part.id to cavityMb)
                }
                GeometryNode(
                    engine = engine,
                    geometry = carved.outerGeometry,
                    materialInstance = matInstance
                )
            } else {
                val shapedGeom = Shape3DMeshBuilder.buildExtrudedGeometryForPart(
                    engine = engine,
                    part = part,
                    bodyW = bodyW,
                    bodyH = bodyH,
                    bodyD = bodyD
                )
                if (shapedGeom != null) {
                    GeometryNode(
                        engine = engine,
                        geometry = shapedGeom,
                        materialInstance = matInstance
                    )
                } else if (isWoodTexPart && resolvedFinish != null) {
                    val tileSizeM = WoodPbrMaterialFactory.resolveProfile(resolvedFinish).tileSizeM
                    val woodGeom = WoodPbrMaterialFactory.buildWorldMappedWoodBoxGeometry(
                        engine = engine,
                        sizeW = bodyW,
                        sizeH = bodyH,
                        sizeD = bodyD,
                        tileSizeM = tileSizeM,
                        verticalGrain = verticalGrain
                    )
                    GeometryNode(
                        engine = engine,
                        geometry = woodGeom,
                        materialInstance = matInstance
                    )
                } else {
                    CubeNode(
                        engine = engine,
                        size = Size(bodyW, bodyH, bodyD),
                        materialInstance = matInstance
                    )
                }
            }
        }

        val binding = PartNodeBinding(
            node = node,
            highlightNode = null,
            part = part,
            boxW = boxW,
            boxH = boxH,
            boxD = boxD,
            bodyW = renderedBodyW,
            bodyH = renderedBodyH,
            bodyD = renderedBodyD,
            baseColorHex = baseHex,
            bodyLocalOffsetM = bodyLocalOffsetM
        )
        applyPartTransform(
            binding = binding,
            centerY = centerY,
            openProgress = openProgress,
            explodedFactor = explodedFactor,
            leafBounds = leafBounds
        )
        partNodesMap[node] = part.id
        newBindings.add(binding)
        nodesToAdd.add(node)
    }

    // Build 3D Chool tenon nodes & receiving Mortise/Dado pocket nodes anchored to their parent PartNodeBindings
    val bindingByPartId = newBindings.associateBy { it.part.id }
    val newChoolBindings = ArrayList<ChoolNodeBinding>(choolJoints.size)
    val newMortiseBindings = ArrayList<MortiseNodeBinding>(choolJoints.size * 2)
    pendingMortiseCavities.forEach { (mortisePartId, cavityMb) ->
        val parentBinding = bindingByPartId[mortisePartId] ?: return@forEach
        applyMortiseTransform(cavityMb, parentBinding, showPocket = true)
        newMortiseBindings.add(cavityMb)
        nodesToAdd.add(cavityMb.node)
    }
    val isHighJointCountLod = choolJoints.size > 400
    choolJoints.forEach { joint ->
        val parentBinding = bindingByPartId[joint.tenonPartId] ?: return@forEach
        val tenonPart = parentBinding.part
        val tenonLocal = FrameJoineryEngine.worldToPartLocal(
            part = tenonPart,
            worldCenterMm = joint.centerMm,
            worldSizeMm = joint.sizeMm,
            worldCutAxis = joint.cutAxis,
            worldDirectionSign = joint.directionSign
        )
        val localOffsetM = Float3(
            (tenonLocal.localOffsetMm.x / 1000.0).toFloat(),
            (tenonLocal.localOffsetMm.y / 1000.0).toFloat(),
            (tenonLocal.localOffsetMm.z / 1000.0).toFloat()
        )
        val sx = (tenonLocal.localSizeMm.x / 1000.0).toFloat().coerceAtLeast(0.004f)
        val sy = (tenonLocal.localSizeMm.y / 1000.0).toFloat().coerceAtLeast(0.004f)
        val sz = (tenonLocal.localSizeMm.z / 1000.0).toFloat().coerceAtLeast(0.004f)

        val gKind = joint.jointType.spec.geometryKind
        val tenonNode: Node
        var shoulderNode: Node? = null
        var outlineNode: Node? = null
        if (isWireframeMode) {
            val lineMat = when (gKind) {
                JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                JointGeometryKind.LAP -> choolHalfLapMat
                JointGeometryKind.DOVETAIL, JointGeometryKind.FINGER, JointGeometryKind.BUTTERFLY_KEY -> choolDovetailMat
                JointGeometryKind.HARDWARE_BRACKET -> choolSelectedMat
                else -> choolDadoMat
            }
            val boxGeom = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                buildDashedDovetailBoxGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
            } else {
                buildDashedChoolBoxGeometry(engine, sx, sy, sz)
            }
            tenonNode = GeometryNode(
                engine = engine,
                geometry = boxGeom,
                materialInstance = lineMat
            )
            if (!isHighJointCountLod) {
                val ringGeom = buildDashedShoulderRingGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
                shoulderNode = GeometryNode(
                    engine = engine,
                    geometry = ringGeom,
                    materialInstance = choolShoulderMat
                ).also { sh ->
                    extraPartNodes.add(sh)
                    nodesToAdd.add(sh)
                }
            }
        } else {
            val isMetalFastenerPin = joint.jointType == JointType.NAIL_AND_GLUE ||
                joint.jointType == JointType.SCREW_AND_GLUE ||
                joint.jointType == JointType.CONFIRMAT_SCREW ||
                joint.jointType == JointType.POCKET_HOLE ||
                joint.jointType == JointType.SCREW_AND_PLUG
            if (isMetalFastenerPin) {
                val isNail = joint.jointType == JointType.NAIL_AND_GLUE
                val isBrassScrew = joint.jointType == JointType.SCREW_AND_GLUE ||
                    joint.jointType == JointType.SCREW_AND_PLUG
                val pinColor = when {
                    isBrassScrew -> Color(0xFFD9C07A)
                    isNail -> Color(0xFFD0D7DE)
                    else -> Color(0xFFC4CCD4)
                }
                val pinMat = materialLoader.createColorInstance(
                    color = pinColor,
                    metallic = 0.85f,
                    roughness = 0.28f,
                    reflectance = 0.6f
                )
                activePartMaterials.add(pinMat)
                val longSpanM = when (tenonLocal.localCutAxis) {
                    ChoolCutAxis.X -> maxOf(sy, sz)
                    ChoolCutAxis.Y -> maxOf(sx, sz)
                    ChoolCutAxis.Z -> maxOf(sx, sy)
                }
                val pinCount = ((longSpanM / 0.14f).toInt() + 1).coerceIn(2, 6)
                tenonNode = GeometryNode(
                    engine = engine,
                    geometry = buildFastenerPinsGeometry(
                        engine = engine,
                        widthM = sx,
                        heightM = sy,
                        depthM = sz,
                        axis = tenonLocal.localCutAxis,
                        directionSign = tenonLocal.localDirectionSign,
                        count = pinCount,
                        isNail = isNail
                    ),
                    materialInstance = pinMat
                )
                partNodesMap[tenonNode] = tenonPart.id
            } else {
                val parentHex = tenonPart.customColorHex
                    ?: rates[tenonPart.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(tenonPart.materialId, tenonPart.materialCategory)
                val baseColor = Color(parentHex)
                val lum = 0.299f * baseColor.red + 0.587f * baseColor.green + 0.114f * baseColor.blue
                val groupAccent = Color(joint.jointType.group.colorHex)
                val tenonShade = when (gKind) {
                    JointGeometryKind.HARDWARE_BRACKET -> Color(0xFFB0BEC5) // Brushed zinc/angle iron hardware box
                    JointGeometryKind.BUTTERFLY_KEY -> Color(0xFF4E342E)    // Contrasting walnut bowtie inlay
                    JointGeometryKind.FASTENER_PIN -> groupAccent.copy(alpha = 0.92f)
                    JointGeometryKind.SCARF -> groupAccent.copy(alpha = 0.85f)
                    else -> if (lum > 0.35f) {
                        Color(
                            red = (baseColor.red * 0.78f).coerceIn(0f, 1f),
                            green = (baseColor.green * 0.71f).coerceIn(0f, 1f),
                            blue = (baseColor.blue * 0.62f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    } else {
                        Color(
                            red = (baseColor.red + (0.76f - baseColor.red) * 0.28f).coerceIn(0f, 1f),
                            green = (baseColor.green + (0.56f - baseColor.green) * 0.28f).coerceIn(0f, 1f),
                            blue = (baseColor.blue + (0.36f - baseColor.blue) * 0.28f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    }
                }
                val matInstance = materialLoader.createColorInstance(
                    color = tenonShade,
                    metallic = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.75f else 0f,
                    roughness = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.35f else 0.86f,
                    reflectance = if (gKind == JointGeometryKind.HARDWARE_BRACKET) 0.55f else 0.15f
                )
                activePartMaterials.add(matInstance)
                tenonNode = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                    GeometryNode(
                        engine = engine,
                        geometry = buildDovetailWedgeGeometry(engine, sx, sy, sz, tenonLocal.localCutAxis, tenonLocal.localDirectionSign),
                        materialInstance = matInstance
                    )
                } else {
                    CubeNode(
                        engine = engine,
                        size = Size(sx, sy, sz),
                        materialInstance = matInstance
                    )
                }
                partNodesMap[tenonNode] = tenonPart.id
                if (!isHighJointCountLod) {
                    val tenonEdgeGeom = if (gKind == JointGeometryKind.DOVETAIL || gKind == JointGeometryKind.BUTTERFLY_KEY) {
                        buildDovetailWireframeGeometry(engine, sx + 0.0006f, sy + 0.0006f, sz + 0.0006f, tenonLocal.localCutAxis, tenonLocal.localDirectionSign)
                    } else {
                        buildWireframeBoxGeometry(engine, sx + 0.0006f, sy + 0.0006f, sz + 0.0006f)
                    }
                    outlineNode = GeometryNode(
                        engine = engine,
                        geometry = tenonEdgeGeom,
                        materialInstance = tenonEdgeMat
                    ).also { ol ->
                        extraPartNodes.add(ol)
                        nodesToAdd.add(ol)
                    }
                }
            }
        }

        val cb = ChoolNodeBinding(
            node = tenonNode,
            shoulderNode = shoulderNode,
            outlineNode = outlineNode,
            joint = joint,
            tenonPart = tenonPart,
            localOffsetM = localOffsetM,
            sizeX = sx,
            sizeY = sy,
            sizeZ = sz,
            localCutAxis = tenonLocal.localCutAxis,
            localDirectionSign = tenonLocal.localDirectionSign
        )
        applyChoolTransform(cb, parentBinding)
        extraPartNodes.add(tenonNode)
        newChoolBindings.add(cb)
        nodesToAdd.add(tenonNode)

        val mortiseBinding = bindingByPartId[joint.mortisePartId]
        val shouldCreateMortiseNode = mortiseBinding != null &&
            (isWireframeMode || isCarvedMortiseGeometry(gKind))
        if (shouldCreateMortiseNode && mortiseBinding != null) {
            val mortisePart = mortiseBinding.part
            val worldMortiseCenter = when (joint.cutAxis) {
                ChoolCutAxis.X -> Vector3Mm(
                    joint.shoulderPlanePosMm - joint.directionSign * 0.6,
                    joint.centerMm.y,
                    joint.centerMm.z
                )
                ChoolCutAxis.Y -> Vector3Mm(
                    joint.centerMm.x,
                    joint.shoulderPlanePosMm - joint.directionSign * 0.6,
                    joint.centerMm.z
                )
                ChoolCutAxis.Z -> Vector3Mm(
                    joint.centerMm.x,
                    joint.centerMm.y,
                    joint.shoulderPlanePosMm - joint.directionSign * 0.6
                )
            }
            val mortiseLocal = FrameJoineryEngine.worldToPartLocal(
                part = mortisePart,
                worldCenterMm = worldMortiseCenter,
                worldSizeMm = joint.sizeMm,
                worldCutAxis = joint.cutAxis,
                worldDirectionSign = joint.directionSign
            )
            val mortiseLocalOffsetM = Float3(
                (mortiseLocal.localOffsetMm.x / 1000.0).toFloat(),
                (mortiseLocal.localOffsetMm.y / 1000.0).toFloat(),
                (mortiseLocal.localOffsetMm.z / 1000.0).toFloat()
            )
            val mBaseX = (mortiseLocal.localSizeMm.x / 1000.0).toFloat().coerceAtLeast(0.004f)
            val mBaseY = (mortiseLocal.localSizeMm.y / 1000.0).toFloat().coerceAtLeast(0.004f)
            val mBaseZ = (mortiseLocal.localSizeMm.z / 1000.0).toFloat().coerceAtLeast(0.004f)
            val msx = if (mortiseLocal.localCutAxis == ChoolCutAxis.X) 0.0014f else mBaseX
            val msy = if (mortiseLocal.localCutAxis == ChoolCutAxis.Y) 0.0014f else mBaseY
            val msz = if (mortiseLocal.localCutAxis == ChoolCutAxis.Z) 0.0014f else mBaseZ

            val mb: MortiseNodeBinding
            if (isWireframeMode) {
                val pocketWireGeom = buildDashedChoolBoxGeometry(engine, msx, msy, msz)
                val mortiseNode = GeometryNode(
                    engine = engine,
                    geometry = pocketWireGeom,
                    materialInstance = when (joint.jointType.spec.geometryKind) {
                        JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                        JointGeometryKind.LAP -> choolHalfLapMat
                        JointGeometryKind.DOVETAIL, JointGeometryKind.FINGER -> choolDovetailMat
                        else -> choolDadoMat
                    }
                )
                mb = MortiseNodeBinding(
                    node = mortiseNode,
                    rimNode = null,
                    joint = joint,
                    mortisePart = mortisePart,
                    localOffsetM = mortiseLocalOffsetM,
                    sizeX = msx,
                    sizeY = msy,
                    sizeZ = msz
                )
                extraPartNodes.add(mortiseNode)
                nodesToAdd.add(mortiseNode)
            } else if (mortisePart.id in carvedMortisePartIds) {
                val rimGeom = buildWireframeBoxGeometry(engine, msx + 0.0006f, msy + 0.0006f, msz + 0.0006f)
                val rimNode = GeometryNode(
                    engine = engine,
                    geometry = rimGeom,
                    materialInstance = mortiseRimMat
                )
                mb = MortiseNodeBinding(
                    node = rimNode,
                    rimNode = rimNode,
                    joint = joint,
                    mortisePart = mortisePart,
                    localOffsetM = mortiseLocalOffsetM
                )
                extraPartNodes.add(rimNode)
                nodesToAdd.add(rimNode)
            } else {
                val mortiseNode = CubeNode(
                    engine = engine,
                    size = Size(msx, msy, msz),
                    materialInstance = mortisePocketMat
                )
                val rimGeom = buildWireframeBoxGeometry(engine, msx + 0.0004f, msy + 0.0004f, msz + 0.0004f)
                val rimNode = GeometryNode(
                    engine = engine,
                    geometry = rimGeom,
                    materialInstance = mortiseRimMat
                ).also { rm ->
                    extraPartNodes.add(rm)
                    nodesToAdd.add(rm)
                }
                mb = MortiseNodeBinding(
                    node = mortiseNode,
                    rimNode = rimNode,
                    joint = joint,
                    mortisePart = mortisePart,
                    localOffsetM = mortiseLocalOffsetM
                )
                extraPartNodes.add(mortiseNode)
                nodesToAdd.add(mortiseNode)
            }

            applyMortiseTransform(
                binding = mb,
                parentBinding = mortiseBinding,
                showPocket = isWireframeMode || explodedFactor > 0.015f
            )
            newMortiseBindings.add(mb)
        }
    }

    val attachmentsByPartId = design.hardwareAttachments.groupBy { it.partId }
    val newHardwareBindings = ArrayList<HardwareNodeBinding>()
    attachmentsByPartId.forEach { (partId, partAtts) ->
        val parentBinding = bindingByPartId[partId] ?: return@forEach
        val builtHw = Hardware3DNodeBuilder.buildForPart(
            engine = engine,
            materialLoader = materialLoader,
            part = parentBinding.part,
            boxW = parentBinding.boxW,
            boxH = parentBinding.boxH,
            boxD = parentBinding.boxD,
            attachments = partAtts,
            isWireframeMode = isWireframeMode,
            wireFallbackMat = wireDefaultMat
        )
        activePartMaterials.addAll(builtHw.materials)
        builtHw.bindings.forEach { hb ->
            applyHardwareTransform(hb, parentBinding)
            partNodesMap[hb.node] = partId
            extraPartNodes.add(hb.node)
            nodesToAdd.add(hb.node)
            newHardwareBindings.add(hb)
        }
    }

    if (nodesToAdd.isNotEmpty()) {
        childNodes.addAll(nodesToAdd)
    }
    val bvh = SpatialBvh(newBindings.size)
    for (i in newBindings.indices) {
        populateBvhItemFromBinding(bvh, i, newBindings[i])
    }
    bvh.build()

    return ViewportSceneBuildResult(
        leafBounds = leafBounds,
        partBindings = newBindings,
        partBvh = bvh,
        choolBindings = newChoolBindings,
        mortiseBindings = newMortiseBindings,
        hardwareBindings = newHardwareBindings
    )
}

internal fun applyViewportSelectionHighlight(
    engine: Engine,
    partBindings: List<PartNodeBinding>,
    choolBindings: List<ChoolNodeBinding>,
    mortiseBindings: List<MortiseNodeBinding>,
    effectiveSelectedIds: Set<String>,
    selectedCompartmentId: String?,
    isWireframeMode: Boolean,
    childNodes: MutableList<Node>,
    partNodesMap: MutableMap<Node, String>,
    extraPartNodes: MutableList<Node>,
    selectionHighlightMat: MaterialInstance,
    wireMats: WireframeMaterialSet,
    tenonEdgeMat: MaterialInstance,
    mortiseRimMat: MaterialInstance
) {
    if (partBindings.isEmpty()) return
    val wireSelectedMat = wireMats.selected
    val wireCompMat = wireMats.comp
    val wireDefaultMat = wireMats.default
    val choolSelectedMat = wireMats.choolSelected
    val choolMortiseMat = wireMats.choolMortise
    val choolHalfLapMat = wireMats.choolHalfLap
    val choolDovetailMat = wireMats.choolDovetail
    val choolDadoMat = wireMats.choolDado

    val newHighlights = mutableListOf<Node>()
    partBindings.forEach { binding ->
        val isSel = binding.part.id in effectiveSelectedIds
        val isComp = selectedCompartmentId != null && binding.part.groupId == selectedCompartmentId
        binding.isSelected = isSel
        if (isSel && binding.highlightNode == null) {
            val (ow, oh, od) = if (isWireframeMode) {
                Triple(binding.boxW, binding.boxH, binding.boxD)
            } else {
                Triple(binding.bodyW, binding.bodyH, binding.bodyD)
            }
            val outlineNode = runCatching {
                val outlineGeom = buildThickSelectionOutlineGeometry(engine, ow, oh, od)
                GeometryNode(
                    engine = engine,
                    geometry = outlineGeom,
                    materialInstance = selectionHighlightMat
                ) {
                    castShadows(false)
                    receiveShadows(false)
                    priority(6)
                }
            }.getOrNull()
            if (outlineNode != null) {
                binding.highlightNode = outlineNode
                partNodesMap[outlineNode] = binding.part.id
                extraPartNodes.add(outlineNode)
                newHighlights.add(outlineNode)
            }
        }
        if (isWireframeMode) {
            val wireMat = when {
                isSel -> wireSelectedMat
                isComp -> wireCompMat
                else -> wireDefaultMat
            }
            (binding.node as? RenderableNode)?.materialInstance = wireMat
        }
        syncPartNodePositions(binding)
    }
    if (newHighlights.isNotEmpty()) {
        runCatching { childNodes.addAll(newHighlights) }
    }
    choolBindings.forEach { cb ->
        val isSelJoint = cb.joint.tenonPartId in effectiveSelectedIds || cb.joint.mortisePartId in effectiveSelectedIds
        if (isWireframeMode) {
            val mat = when {
                isSelJoint -> choolSelectedMat
                cb.joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                cb.joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> choolHalfLapMat
                cb.joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                    cb.joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> choolDovetailMat
                else -> choolDadoMat
            }
            (cb.node as? RenderableNode)?.materialInstance = mat
        } else {
            (cb.outlineNode as? RenderableNode)?.materialInstance = if (isSelJoint) choolSelectedMat else tenonEdgeMat
        }
    }
    mortiseBindings.forEach { mb ->
        val isSelJoint = mb.joint.tenonPartId in effectiveSelectedIds || mb.joint.mortisePartId in effectiveSelectedIds
        if (isWireframeMode) {
            val mat = when {
                isSelJoint -> choolSelectedMat
                mb.joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> choolMortiseMat
                mb.joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> choolHalfLapMat
                mb.joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                    mb.joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> choolDovetailMat
                else -> choolDadoMat
            }
            (mb.node as? RenderableNode)?.materialInstance = mat
        } else {
            (mb.rimNode as? RenderableNode)?.materialInstance = if (isSelJoint) choolSelectedMat else mortiseRimMat
        }
    }
}

internal fun ensureViewportGhostNodes(
    engine: Engine,
    partBindings: List<PartNodeBinding>,
    childNodes: MutableList<Node>,
    extraPartNodes: MutableList<Node>,
    wireDefaultMat: MaterialInstance
) {
    val newGhosts = mutableListOf<Node>()
    partBindings.forEach { binding ->
        if (binding.ghostNode == null) {
            val ghost = runCatching {
                val geom = buildWireframeBoxGeometry(engine, binding.bodyW, binding.bodyH, binding.bodyD)
                GeometryNode(
                    engine = engine,
                    geometry = geom,
                    materialInstance = wireDefaultMat
                ) {
                    castShadows(false)
                    receiveShadows(false)
                }
            }.getOrNull()
            if (ghost != null) {
                ghost.isVisible = false
                binding.ghostNode = ghost
                extraPartNodes.add(ghost)
                newGhosts.add(ghost)
            }
        }
    }
    if (newGhosts.isNotEmpty()) {
        runCatching { childNodes.addAll(newGhosts) }
    }
}

internal fun syncViewportExplodedAndAssemblyTransforms(
    partBindings: List<PartNodeBinding>,
    choolBindings: List<ChoolNodeBinding>,
    mortiseBindings: List<MortiseNodeBinding>,
    hardwareBindings: List<HardwareNodeBinding>,
    leafBoundsState: Map<String, Pair<Float, Float>>,
    openProgress: Float,
    explodedFactor: Float,
    assemblyVisiblePartIds: Set<String>?,
    assemblyHighlightPartIds: Set<String>,
    isWireframeMode: Boolean,
    centerY: Float,
    partBvh: SpatialBvh?,
    isolateMode: IsolateMode = IsolateMode.OFF,
    isolatedPartIds: Set<String>? = null
) {
    val byId = partBindings.associateBy { it.part.id }
    val activeVisibility = assemblyVisiblePartIds
    val activeHighlight = assemblyHighlightPartIds
    val isIsolating = isolateMode != IsolateMode.OFF && isolatedPartIds != null

    partBindings.forEach { binding ->
        val assemblyVisible = activeVisibility == null || binding.part.id in activeVisibility
        val isKept = !isIsolating || binding.part.id in isolatedPartIds!!
        val showSolid = assemblyVisible && isKept
        val showGhost = assemblyVisible && !isKept && isolateMode == IsolateMode.GHOST_OTHERS

        val stepLift = if (showSolid && activeHighlight.isNotEmpty() && binding.part.id in activeHighlight) {
            explodedFactor.coerceAtLeast(0.14f)
        } else {
            explodedFactor
        }
        applyPartTransform(
            binding = binding,
            centerY = centerY,
            openProgress = openProgress,
            explodedFactor = stepLift,
            leafBounds = leafBoundsState
        )
        binding.node.isVisible = showSolid
        binding.decalNodes.forEach { it.isVisible = showSolid }
        binding.highlightNode?.isVisible = showSolid && (binding.isSelected || binding.part.id in activeHighlight)
        binding.ghostNode?.isVisible = showGhost
    }
    choolBindings.forEach { cb ->
        val parent = byId[cb.tenonPart.id]
        val assemblyVisible = activeVisibility == null || cb.tenonPart.id in activeVisibility
        val isKept = !isIsolating ||
            cb.tenonPart.id in isolatedPartIds!! ||
            cb.joint.mortisePartId in isolatedPartIds
        val visible = assemblyVisible && isKept
        applyChoolTransform(cb, parent)
        cb.node.isVisible = visible
        cb.shoulderNode?.isVisible = visible
        cb.outlineNode?.isVisible = visible
    }
    val showPocket = isWireframeMode || explodedFactor > 0.015f || activeHighlight.isNotEmpty() || isIsolating
    mortiseBindings.forEach { mb ->
        val parent = byId[mb.mortisePart.id]
        val assemblyVisible = activeVisibility == null || mb.mortisePart.id in activeVisibility
        val isKept = !isIsolating ||
            mb.mortisePart.id in isolatedPartIds!! ||
            mb.joint.tenonPartId in isolatedPartIds
        val visible = assemblyVisible && isKept
        applyMortiseTransform(
            binding = mb,
            parentBinding = parent,
            showPocket = visible && (showPocket || (mb.alwaysShowInSolid && !isWireframeMode))
        )
        mb.node.isVisible = visible
        mb.rimNode?.isVisible = visible
    }
    hardwareBindings.forEach { hb ->
        val parent = byId[hb.attachment.partId]
        val assemblyVisible = activeVisibility == null || hb.attachment.partId in activeVisibility
        val isKept = !isIsolating || hb.attachment.partId in isolatedPartIds!!
        val visible = assemblyVisible && isKept
        applyHardwareTransform(hb, parent)
        hb.node.isVisible = visible
    }
    partBvh?.isDirty = true
}
