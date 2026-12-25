package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.MaterialFinishSpec
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.utils.TextureType
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Quaternion
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.math.Transform
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.Node
import io.github.sceneview.texture.ImageTexture
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared part binding used by both the 3D Editor viewport and AR real-size placement.
 */
class FurniturePartBinding(
    val node: Node,
    val part: WoodPart,
    val boxW: Float,
    val boxH: Float,
    val boxD: Float,
    val baseColorHex: Long,
    val bodyLocalOffsetM: Float3 = Float3(0f, 0f, 0f),
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var worldZ: Float = 0f,
    var rotYDeg: Float = 0f,
    var totalQuat: FreeDesignEngine.Quat4 = FreeDesignEngine.Quat4(0f, 0f, 0f, 1f)
)

data class ResolvedPartAppearance(
    val resolvedFinish: MaterialFinishSpec?,
    val baseHex: Long,
    val roughness: Float,
    val metallic: Float,
    val reflectance: Float
)

/**
 * Owns all Filament nodes, materials, and textures built for an AR furniture instance so
 * they can be updated in-place (doors/drawers) without rebuilding and cleanly released on exit.
 */
class BuiltFurnitureModel internal constructor(
    val rootNode: Node,
    val ringNode: Node?,
    val shadowNode: Node?,
    val rotateHandleNode: Node?,
    val partBindings: List<FurniturePartBinding>,
    private val hardwareBindings: List<HardwareNodeBinding>,
    val leafBounds: Map<String, Pair<Float, Float>>,
    val centerY: Float,
    val modelDepthM: Float,
    val modelWidthM: Float,
    val modelHeightM: Float,
    val minBottomLocalY: Float,
    private val materials: List<MaterialInstance>,
    private val textures: List<Texture>
) {
    /** Updates hinged doors, sliding doors, drawers, and attached hardware with zero node reallocation. */
    fun updateAnimations(openProgress: Float, explodedFactor: Float = 0f) {
        val byId = partBindings.associateBy { it.part.id }
        partBindings.forEach { binding ->
            FurnitureModelBuilder.applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = explodedFactor,
                leafBounds = leafBounds,
                floorOffsetY = -minBottomLocalY
            )
        }
        hardwareBindings.forEach { hb ->
            val parent = byId[hb.attachment.partId]
            FurnitureModelBuilder.applyHardwareTransform(hb, parent)
        }
    }

    /** Shows/hides selection visuals (dashed ring + rotate handle). Contact shadow stays visible. */
    fun setSelected(selected: Boolean) {
        ringNode?.isVisible = selected
        rotateHandleNode?.isVisible = selected
    }

    /** Destroys all owned Filament GPU resources safely. */
    fun destroy(engine: Engine, materialLoader: MaterialLoader) {
        runCatching { rootNode.destroy() }
        materials.forEach { mat -> runCatching { materialLoader.destroyMaterialInstance(mat) } }
        textures.forEach { tex -> runCatching { engine.destroyTexture(tex) } }
    }
}

/**
 * Single shared builder for WoodCraft 3D furniture geometry, PBR materials, wood grain textures,
 * hardware attachments, and door/drawer kinematic transforms.
 *
 * Strictly uses [ArUnits.mmToM] everywhere so AR models render at exact 1:1 physical scale.
 */
object FurnitureModelBuilder {

    /** Converts a [WoodPart]'s local bounding dimensions from mm to meters (1:1 scale). */
    fun resolveBoxDimensionsM(part: WoodPart): Triple<Float, Float, Float> {
        val base = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        val bx = ArUnits.mmToM(base.widthX).coerceAtLeast(0.005f)
        val by = ArUnits.mmToM(base.heightY).coerceAtLeast(0.005f)
        val bz = ArUnits.mmToM(base.depthZ).coerceAtLeast(0.005f)
        return Triple(bx, by, bz)
    }

    /** Resolves surface finish, color, roughness, metallic, and reflectance identically to the 3D Editor. */
    fun resolvePartAppearance(
        part: WoodPart,
        rates: Map<String, MaterialRateInfo>
    ): ResolvedPartAppearance {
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

        return ResolvedPartAppearance(
            resolvedFinish = resolvedFinish,
            baseHex = baseHex,
            roughness = roughness,
            metallic = metallic,
            reflectance = reflectance
        )
    }

    /** Computes X extents for multi-part door leaves / window shutters so they swing cleanly around their hinge. */
    fun computeLeafBounds(parts: List<WoodPart>): Map<String, Pair<Float, Float>> {
        val leafBounds = HashMap<String, Pair<Float, Float>>()
        parts.forEach { p ->
            if (p.groupId.startsWith("leaf_") || p.groupId.startsWith("pane_")) {
                val (bw, _, _) = resolveBoxDimensionsM(p)
                val cx = ArUnits.mmToM(p.positionMm.x)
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
        return leafBounds
    }

    /** Shared kinematic transform for hinged doors, sliding doors, drawers, tilt, and optional exploded view. */
    fun applyPartTransform(
        binding: FurniturePartBinding,
        centerY: Float,
        openProgress: Float,
        explodedFactor: Float,
        leafBounds: Map<String, Pair<Float, Float>>,
        floorOffsetY: Float = 0f
    ) {
        val part = binding.part
        val boxW = binding.boxW
        val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
        val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0

        var px = ArUnits.mmToM(part.positionMm.x)
        var py = ArUnits.mmToM(part.positionMm.y) + floorOffsetY
        var pz = ArUnits.mmToM(part.positionMm.z)
        var rotY = 0f

        if (explodedFactor > 0.01f) {
            val dx = px
            val dy = (py - floorOffsetY) - centerY
            val dz = pz
            val push = explodedFactor * 0.35f
            px += dx * push * 1.2f
            py += dy * push * 0.9f
            pz += dz * push * 1.4f
        }

        if (openProgress > 0.005f) {
            val isLeafMember = (part.groupId.startsWith("leaf_") || part.groupId.startsWith("pane_")) &&
                (part.role == PartRole.DOOR_STILE || part.role == PartRole.DOOR_RAIL ||
                    part.role == PartRole.DOOR_PANEL || part.role == PartRole.WINDOW_SHUTTER)
            when {
                part.role == PartRole.DOOR -> {
                    if (part.isSlidingDoor) {
                        val dir = if (part.openHingeLeft) 1f else -1f
                        px += dir * boxW * 0.72f * openProgress
                    } else {
                        val angleDeg = (if (part.openHingeLeft) -85f else 85f) * openProgress
                        val rad = Math.toRadians(angleDeg.toDouble())
                        val halfW = boxW / 2f
                        val hingeX = if (part.openHingeLeft) px - halfW else px + halfW
                        val offsetSign = if (part.openHingeLeft) 1f else -1f
                        px = hingeX + (offsetSign * halfW * cos(rad)).toFloat()
                        pz += (halfW * abs(sin(rad))).toFloat()
                        rotY = angleDeg
                    }
                }

                isLeafMember -> {
                    val bounds = leafBounds[part.groupId]
                    if (bounds != null) {
                        val hingeX = if (part.openHingeLeft) bounds.first else bounds.second
                        val angleDeg = (if (part.openHingeLeft) -85f else 85f) * openProgress
                        val rad = Math.toRadians(angleDeg.toDouble())
                        val dx = px - hingeX
                        px = hingeX + (dx * cos(rad)).toFloat()
                        pz += (abs(dx) * abs(sin(rad))).toFloat()
                        rotY = angleDeg
                    }
                }

                part.role == PartRole.DRAWER_FRONT || part.role == PartRole.DRAWER_SIDE ||
                    part.role == PartRole.DRAWER_BOTTOM -> {
                    if (ry90 && rz90) {
                        px += (if (px < 0f) -1f else 1f) * 0.25f * openProgress
                    } else {
                        pz += 0.28f * openProgress
                    }
                }

                else -> Unit
            }
        }

        binding.worldX = px
        binding.worldY = py
        binding.worldZ = pz
        binding.rotYDeg = rotY
        val baseTilt = FreeDesignEngine.eulerDegToQuat(
            part.tiltRotationDeg.rx,
            part.tiltRotationDeg.ry,
            part.tiltRotationDeg.rz
        )
        binding.totalQuat = if (abs(rotY) > 0.01f) {
            FreeDesignEngine.mulQuat(FreeDesignEngine.eulerDegToQuat(0.0, rotY.toDouble(), 0.0), baseTilt)
        } else {
            baseTilt
        }

        val rotatedOffset = FreeDesignEngine.rotateVecByQuat(
            binding.totalQuat,
            binding.bodyLocalOffsetM.x.toDouble(),
            binding.bodyLocalOffsetM.y.toDouble(),
            binding.bodyLocalOffsetM.z.toDouble()
        )
        binding.node.transform = Transform(
            position = Position(
                px + rotatedOffset.x.toFloat(),
                py + rotatedOffset.y.toFloat(),
                pz + rotatedOffset.z.toFloat()
            ),
            quaternion = Quaternion(
                binding.totalQuat.x,
                binding.totalQuat.y,
                binding.totalQuat.z,
                binding.totalQuat.w
            ),
            scale = Scale(1f, 1f, 1f)
        )
    }

    internal fun applyHardwareTransform(
        binding: HardwareNodeBinding,
        parentBinding: FurniturePartBinding?
    ) {
        if (parentBinding == null) {
            binding.node.isVisible = false
            return
        }
        val rotated = FreeDesignEngine.rotateVecByQuat(
            parentBinding.totalQuat,
            binding.localOffsetM.x.toDouble(),
            binding.localOffsetM.y.toDouble(),
            binding.localOffsetM.z.toDouble()
        )
        binding.node.transform = Transform(
            position = Position(
                parentBinding.worldX + rotated.x.toFloat(),
                parentBinding.worldY + rotated.y.toFloat(),
                parentBinding.worldZ + rotated.z.toFloat()
            ),
            quaternion = Quaternion(
                parentBinding.totalQuat.x,
                parentBinding.totalQuat.y,
                parentBinding.totalQuat.z,
                parentBinding.totalQuat.w
            ),
            scale = Scale(1f, 1f, 1f)
        )
    }

    /**
     * Builds a real-scale (1:1 meters) AR furniture node tree from [design], reusing the editor's
     * exact material finishes, wood grain textures, hardware attachments, and door/drawer kinematics.
     *
     * LOD rules for smooth 30+ FPS on mid-range phones:
     * - Wireframe & joint overlays are disabled by default.
     * - Wood grain textures are cached and generated at 256px.
     * - Includes a soft contact shadow and dashed floor ring + rotate handle.
     */
    fun buildForAr(
        engine: Engine,
        materialLoader: MaterialLoader,
        design: DesignModel,
        rates: Map<String, MaterialRateInfo>,
        openProgress: Float = 0f,
        selected: Boolean = true,
        includeHardware: Boolean = true
    ): BuiltFurnitureModel {
        val rootNode = Node(engine)
        val createdMaterials = mutableListOf<MaterialInstance>()
        val createdTextures = mutableListOf<Texture>()
        val textureCache = mutableMapOf<String, Texture>()
        val materialCache = mutableMapOf<String, MaterialInstance>()
        val leafBounds = computeLeafBounds(design.parts)

        // Compute exact bounding box in meters so the model rests cleanly on the AR floor (y = 0)
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        design.parts.forEach { p ->
            val (bw, bh, bd) = resolveBoxDimensionsM(p)
            val cx = ArUnits.mmToM(p.positionMm.x)
            val cy = ArUnits.mmToM(p.positionMm.y)
            val cz = ArUnits.mmToM(p.positionMm.z)
            minX = minOf(minX, cx - bw / 2f)
            maxX = maxOf(maxX, cx + bw / 2f)
            minY = minOf(minY, cy - bh / 2f)
            maxY = maxOf(maxY, cy + bh / 2f)
            minZ = minOf(minZ, cz - bd / 2f)
            maxZ = maxOf(maxZ, cz + bd / 2f)
        }
        val floorY = if (minY.isFinite()) minY else 0f
        val centerY = if (minY.isFinite() && maxY.isFinite()) (minY + maxY) / 2f else 0f
        val modelWidthM = if (minX.isFinite() && maxX.isFinite()) (maxX - minX).coerceAtLeast(0.15f) else ArUnits.mmToM(design.spec.overallWidthMm)
        val modelHeightM = if (minY.isFinite() && maxY.isFinite()) (maxY - minY).coerceAtLeast(0.15f) else ArUnits.mmToM(design.spec.overallHeightMm)
        val modelDepthM = if (minZ.isFinite() && maxZ.isFinite()) (maxZ - minZ).coerceAtLeast(0.15f) else ArUnits.mmToM(design.spec.overallDepthMm)

        val dummyWireMat = materialLoader.createColorInstance(
            color = Color(0xFFE8A33DL),
            metallic = 0f,
            roughness = 0.8f,
            reflectance = 0.2f
        ).also { createdMaterials.add(it) }

        val partBindings = ArrayList<FurniturePartBinding>(design.parts.size)
        val hardwareBindings = ArrayList<HardwareNodeBinding>()

        // LOD cap for huge custom scenes: skip decorative tiny screws when part count > 180
        val allowHardware = includeHardware && design.parts.size <= 180

        design.parts.forEach { part ->
            val (boxW, boxH, boxD) = resolveBoxDimensionsM(part)
            val appearance = resolvePartAppearance(part, rates)
            val finish = appearance.resolvedFinish
            val useWoodTex = finish != null && finish.isWoodTexture &&
                part.materialCategory != MaterialCategory.GLASS &&
                part.materialCategory != MaterialCategory.MIRROR &&
                part.materialCategory != MaterialCategory.HARDWARE

            val matKey = if (useWoodTex && finish != null) {
                "tex_${finish.id}_${MaterialTextureGenerator.resolveVerticalGrain(part.grainDirection)}"
            } else {
                "col_${appearance.baseHex}_${appearance.roughness}_${appearance.metallic}"
            }

            val matInstance = materialCache.getOrPut(matKey) {
                val created = if (useWoodTex && finish != null) {
                    val verticalGrain = MaterialTextureGenerator.resolveVerticalGrain(part.grainDirection)
                    val texKey = "${finish.id}_$verticalGrain"
                    val texture = textureCache[texKey] ?: run {
                        val bmp = MaterialTextureGenerator.generateBitmap(
                            spec = finish,
                            sizePx = 256,
                            verticalGrain = verticalGrain,
                            tintColorArgb = null,
                            tintFraction = 0f
                        )
                        val tex = runCatching {
                            ImageTexture.Builder()
                                .bitmap(bmp, TextureType.COLOR)
                                .build(engine)
                        }.getOrNull()
                        bmp.recycle()
                        if (tex != null) {
                            textureCache[texKey] = tex
                            createdTextures.add(tex)
                        }
                        tex
                    }
                    if (texture != null) {
                        materialLoader.createTextureInstance(
                            texture,
                            true,
                            appearance.metallic,
                            appearance.roughness,
                            appearance.reflectance
                        )
                    } else {
                        materialLoader.createColorInstance(
                            color = Color(appearance.baseHex),
                            metallic = appearance.metallic,
                            roughness = appearance.roughness,
                            reflectance = appearance.reflectance
                        )
                    }
                } else {
                    val baseColor = Color(appearance.baseHex)
                    val tinted = when (part.materialCategory) {
                        MaterialCategory.GLASS -> baseColor.copy(alpha = 0.42f)
                        else -> baseColor
                    }
                    materialLoader.createColorInstance(
                        color = tinted,
                        metallic = appearance.metallic,
                        roughness = appearance.roughness,
                        reflectance = appearance.reflectance
                    )
                }
                createdMaterials.add(created)
                created
            }

            val shapedGeom = Shape3DMeshBuilder.buildExtrudedGeometryForPart(
                engine = engine,
                part = part,
                bodyW = boxW,
                bodyH = boxH,
                bodyD = boxD
            )
            val partNode: Node = if (shapedGeom != null) {
                io.github.sceneview.node.GeometryNode(
                    engine = engine,
                    geometry = shapedGeom,
                    materialInstance = matInstance
                )
            } else {
                CubeNode(
                    engine = engine,
                    size = Size(boxW, boxH, boxD),
                    materialInstance = matInstance
                )
            }
            rootNode.addChildNode(partNode)

            val binding = FurniturePartBinding(
                node = partNode,
                part = part,
                boxW = boxW,
                boxH = boxH,
                boxD = boxD,
                baseColorHex = appearance.baseHex
            )
            applyPartTransform(
                binding = binding,
                centerY = centerY,
                openProgress = openProgress,
                explodedFactor = 0f,
                leafBounds = leafBounds,
                floorOffsetY = -floorY
            )
            partBindings.add(binding)

            if (allowHardware) {
                val atts = design.hardwareAttachments.filter { it.partId == part.id }
                if (atts.isNotEmpty()) {
                    val builtHw = Hardware3DNodeBuilder.buildForPart(
                        engine = engine,
                        materialLoader = materialLoader,
                        part = part,
                        boxW = boxW,
                        boxH = boxH,
                        boxD = boxD,
                        attachments = atts,
                        isWireframeMode = false,
                        wireFallbackMat = dummyWireMat
                    )
                    createdMaterials.addAll(builtHw.materials)
                    builtHw.bindings.forEach { hb ->
                        applyHardwareTransform(hb, binding)
                        rootNode.addChildNode(hb.node)
                        hardwareBindings.add(hb)
                    }
                }
            }
        }

        // Soft contact shadow directly underneath the model footprint
        val shadowW = (modelWidthM * 1.24f).coerceAtLeast(0.35f)
        val shadowD = (modelDepthM * 1.24f).coerceAtLeast(0.35f)
        val shadowNode = runCatching {
            val bmp = createContactShadowBitmap(192)
            val tex = ImageTexture.Builder().bitmap(bmp, TextureType.COLOR).build(engine)
            bmp.recycle()
            createdTextures.add(tex)
            val mat = materialLoader.createTextureInstance(tex, false, 0f, 1f, 0f)
            createdMaterials.add(mat)
            CubeNode(
                engine = engine,
                size = Size(shadowW, 0.002f, shadowD),
                materialInstance = mat
            ).apply {
                position = Position(0f, 0.002f, 0f)
                rootNode.addChildNode(this)
            }
        }.getOrNull()

        // Dashed selection floor ring + warm-amber rotate handle in front of the furniture
        val ringDiameter = (kotlin.math.hypot(modelWidthM.toDouble(), modelDepthM.toDouble()).toFloat() * 1.08f)
            .coerceAtLeast(0.55f)
        val ringNode = runCatching {
            val bmp = createDashedRingBitmap(256)
            val tex = ImageTexture.Builder().bitmap(bmp, TextureType.COLOR).build(engine)
            bmp.recycle()
            createdTextures.add(tex)
            val mat = materialLoader.createTextureInstance(tex, false, 0f, 0.9f, 0.1f)
            createdMaterials.add(mat)
            CubeNode(
                engine = engine,
                size = Size(ringDiameter, 0.003f, ringDiameter),
                materialInstance = mat
            ).apply {
                position = Position(0f, 0.004f, 0f)
                isVisible = selected
                rootNode.addChildNode(this)
            }
        }.getOrNull()

        val rotateHandleNode = CubeNode(
            engine = engine,
            size = Size(0.065f, 0.018f, 0.065f),
            materialInstance = dummyWireMat
        ).apply {
            position = Position(0f, 0.012f, ringDiameter * 0.5f)
            isVisible = selected
            rootNode.addChildNode(this)
        }

        return BuiltFurnitureModel(
            rootNode = rootNode,
            ringNode = ringNode,
            shadowNode = shadowNode,
            rotateHandleNode = rotateHandleNode,
            partBindings = partBindings,
            hardwareBindings = hardwareBindings,
            leafBounds = leafBounds,
            centerY = centerY,
            modelDepthM = modelDepthM,
            modelWidthM = modelWidthM,
            modelHeightM = modelHeightM,
            minBottomLocalY = floorY,
            materials = createdMaterials,
            textures = createdTextures
        )
    }

    private fun createContactShadowBitmap(sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val half = sizePx / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                half,
                half,
                half * 0.96f,
                intArrayOf(
                    android.graphics.Color.argb(128, 18, 12, 8),
                    android.graphics.Color.argb(64, 18, 12, 8),
                    android.graphics.Color.argb(0, 18, 12, 8)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(half, half, half * 0.96f, paint)
        return bmp
    }

    private fun createDashedRingBitmap(sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = (sizePx * 0.025f).coerceAtLeast(4f)
        val radius = sizePx / 2f - stroke * 1.6f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = android.graphics.Color.argb(235, 232, 163, 61) // #E8A33D warm amber
            pathEffect = DashPathEffect(floatArrayOf(sizePx * 0.07f, sizePx * 0.045f), 0f)
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, radius, paint)
        return bmp
    }
}
