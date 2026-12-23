package com.bilal.woodworks.ui.components

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.domain.model.AttachedHardwareCategory
import com.bilal.woodworks.domain.model.HardwareAttachmentEdge
import com.bilal.woodworks.domain.model.HardwareJoineryCatalog
import com.bilal.woodworks.domain.model.HardwareVisualStyle
import com.bilal.woodworks.domain.model.PartHardwareAttachment
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.WoodPart
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Size
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.Node
import kotlin.math.min

internal class HardwareNodeBinding(
    val node: Node,
    val attachment: PartHardwareAttachment,
    val localOffsetM: Float3
)

internal object Hardware3DNodeBuilder {

    data class BuiltHardwareNodes(
        val bindings: List<HardwareNodeBinding>,
        val materials: List<MaterialInstance>
    )

    fun buildForPart(
        engine: Engine,
        materialLoader: MaterialLoader,
        part: WoodPart,
        boxW: Float,
        boxH: Float,
        boxD: Float,
        attachments: List<PartHardwareAttachment>,
        isWireframeMode: Boolean,
        wireFallbackMat: MaterialInstance
    ): BuiltHardwareNodes {
        if (attachments.isEmpty()) return BuiltHardwareNodes(emptyList(), emptyList())

        val bindings = mutableListOf<HardwareNodeBinding>()
        val createdMaterials = mutableListOf<MaterialInstance>()
        val materialCache = mutableMapOf<Long, MaterialInstance>()

        fun getMetalMat(hex: Long, accent: Boolean, isWoodLike: Boolean = false, isMatte: Boolean = false): MaterialInstance {
            if (isWireframeMode) return wireFallbackMat
            val key = (if (accent) hex xor 0x111111L else hex) xor (if (isWoodLike) 0x20000000L else 0L) xor (if (isMatte) 0x40000000L else 0L)
            return materialCache.getOrPut(key) {
                val base = Color(hex)
                val finalColor = if (accent) {
                    Color(
                        red = (base.red * 0.72f).coerceIn(0f, 1f),
                        green = (base.green * 0.72f).coerceIn(0f, 1f),
                        blue = (base.blue * 0.72f).coerceIn(0f, 1f),
                        alpha = 1f
                    )
                } else {
                    base
                }
                val metallic = when {
                    isWoodLike -> 0.0f
                    isMatte -> 0.35f
                    else -> 0.85f
                }
                val roughness = when {
                    isWoodLike -> 0.62f
                    isMatte -> 0.58f
                    accent -> 0.36f
                    else -> 0.24f
                }
                materialLoader.createColorInstance(
                    color = finalColor,
                    metallic = metallic,
                    roughness = roughness,
                    reflectance = if (isWoodLike) 0.35f else 0.75f
                ).also { createdMaterials.add(it) }
            }
        }

        attachments.forEach { att ->
            val spec = HardwareJoineryCatalog.findById(att.catalogItemId)
            val metalHex = spec?.metalColorHex ?: 0xFFC0C7D0L
            val primaryMat = getMetalMat(metalHex, accent = false)
            val darkMat = getMetalMat(metalHex, accent = true)

            val effectiveEdge = HardwareJoineryCatalog.resolveEffectiveEdge(part, att.edge, att.category)
            val qty = att.quantity.coerceIn(1, 20)
            val insetM = (att.offsetInsetMm / 1000.0).toFloat().coerceIn(0.008f, 0.06f)

            when (att.category) {
                AttachedHardwareCategory.HINGE -> {
                    val edges = expandEdges(effectiveEdge, defaultSingle = HardwareAttachmentEdge.LEFT_EDGE)
                    edges.forEach { edge ->
                        val positions = spacedPositionsAlongEdge(edge, qty, boxW, boxH, insetM)
                        positions.forEach { (lx, ly) ->
                            // Hinge cup housing on back/inner face of the door/panel
                            val lz = -(boxD * 0.5f) - 0.0045f
                            val cupW = min(0.035f, boxW * 0.24f).coerceAtLeast(0.016f)
                            val cupH = min(0.036f, boxH * 0.16f).coerceAtLeast(0.016f)
                            val cupD = 0.010f
                            val cupNode = CubeNode(
                                engine = engine,
                                size = Size(cupW, cupH, cupD),
                                materialInstance = primaryMat
                            )
                            bindings += HardwareNodeBinding(cupNode, att, Float3(lx, ly, lz))

                            // Hinge mounting arm extending toward edge seam
                            val armSign = when (edge) {
                                HardwareAttachmentEdge.LEFT_EDGE -> -1f
                                HardwareAttachmentEdge.RIGHT_EDGE -> 1f
                                else -> 0f
                            }
                            val armW = if (armSign != 0f) 0.036f else 0.016f
                            val armH = if (armSign != 0f) 0.016f else 0.034f
                            val armOffsetX = when (edge) {
                                HardwareAttachmentEdge.LEFT_EDGE -> lx - cupW * 0.35f
                                HardwareAttachmentEdge.RIGHT_EDGE -> lx + cupW * 0.35f
                                else -> lx
                            }
                            val armOffsetY = when (edge) {
                                HardwareAttachmentEdge.TOP_EDGE -> ly + cupH * 0.35f
                                HardwareAttachmentEdge.BOTTOM_EDGE -> ly - cupH * 0.35f
                                else -> ly
                            }
                            val armNode = CubeNode(
                                engine = engine,
                                size = Size(armW, armH, 0.013f),
                                materialInstance = darkMat
                            )
                            bindings += HardwareNodeBinding(armNode, att, Float3(armOffsetX, armOffsetY, lz - 0.006f))
                        }
                    }
                }

                AttachedHardwareCategory.DRAWER_SLIDE -> {
                    val railDepth = (boxD * 0.86f).coerceIn(0.08f, 0.70f)
                    val innerBarDepth = (railDepth * 0.78f).coerceAtLeast(0.05f)
                    if (effectiveEdge == HardwareAttachmentEdge.BOTTOM_EDGE) {
                        val runnerOffsetsX = listOf(
                            -(boxW * 0.5f - 0.022f).coerceAtLeast(0.01f),
                            (boxW * 0.5f - 0.022f).coerceAtLeast(0.01f)
                        )
                        val ry = -(boxH * 0.5f) - 0.007f
                        runnerOffsetsX.forEach { rx ->
                            val railNode = CubeNode(
                                engine = engine,
                                size = Size(0.018f, 0.014f, railDepth),
                                materialInstance = primaryMat
                            )
                            bindings += HardwareNodeBinding(railNode, att, Float3(rx, ry, 0f))
                        }
                    } else {
                        val sideSigns = when (effectiveEdge) {
                            HardwareAttachmentEdge.LEFT_EDGE -> listOf(-1f)
                            HardwareAttachmentEdge.RIGHT_EDGE -> listOf(1f)
                            else -> listOf(-1f, 1f)
                        }
                        val rows = if (effectiveEdge == HardwareAttachmentEdge.BOTH_SIDES) {
                            qty.coerceIn(1, 4)
                        } else {
                            qty.coerceIn(1, 4)
                        }
                        val yPositions = if (rows == 1) {
                            listOf(0f)
                        } else {
                            val span = (boxH * 0.72f).coerceAtLeast(0.04f)
                            val startY = -span * 0.5f
                            val step = span / (rows - 1)
                            List(rows) { i -> startY + step * i }
                        }
                        sideSigns.forEach { sign ->
                            val rx = sign * (boxW * 0.5f + 0.006f)
                            yPositions.forEach { ry ->
                                val outerRail = CubeNode(
                                    engine = engine,
                                    size = Size(0.011f, 0.036f.coerceAtMost(boxH * 0.65f), railDepth),
                                    materialInstance = darkMat
                                )
                                bindings += HardwareNodeBinding(outerRail, att, Float3(rx, ry, 0f))

                                val innerRail = CubeNode(
                                    engine = engine,
                                    size = Size(0.013f, 0.014f.coerceAtMost(boxH * 0.35f), innerBarDepth),
                                    materialInstance = primaryMat
                                )
                                bindings += HardwareNodeBinding(innerRail, att, Float3(rx + sign * 0.001f, ry, 0.012f))
                            }
                        }
                    }
                }

                AttachedHardwareCategory.CAM_LOCK -> {
                    val edges = expandEdges(effectiveEdge, defaultSingle = HardwareAttachmentEdge.BOTH_SIDES)
                    val normalZ = boxD <= boxW && boxD <= boxH
                    val normalY = !normalZ && boxH <= boxW && boxH <= boxD
                    edges.forEach { edge ->
                        val anchors = camLockAnchors(edge, qty, boxW, boxH, boxD, insetM, normalY, normalZ)
                        anchors.forEach { anchor ->
                            val camSize = when {
                                normalZ -> Size(0.016f, 0.016f, 0.007f)
                                normalY -> Size(0.016f, 0.007f, 0.016f)
                                else -> Size(0.007f, 0.016f, 0.016f)
                            }
                            val camNode = CubeNode(
                                engine = engine,
                                size = camSize,
                                materialInstance = primaryMat
                            )
                            bindings += HardwareNodeBinding(camNode, att, anchor.camPos)

                            val dowelNode = CubeNode(
                                engine = engine,
                                size = anchor.dowelSize,
                                materialInstance = darkMat
                            )
                            bindings += HardwareNodeBinding(dowelNode, att, anchor.dowelPos)
                        }
                    }
                }

                AttachedHardwareCategory.HANDLE,
                AttachedHardwareCategory.KNOB -> {
                    val isWoodFinish = spec?.finishLabel?.contains("Wood", ignoreCase = true) == true ||
                        spec?.finishLabel?.contains("Timber", ignoreCase = true) == true
                    val isMatteFinish = spec?.finishLabel?.contains("Matte", ignoreCase = true) == true ||
                        spec?.finishLabel?.contains("Black", ignoreCase = true) == true
                    val finishMat = getMetalMat(metalHex, accent = false, isWoodLike = isWoodFinish, isMatte = isMatteFinish)
                    val accentMat = getMetalMat(metalHex, accent = true, isWoodLike = isWoodFinish, isMatte = isMatteFinish)
                    val style = spec?.visualStyle ?: if (att.category == AttachedHardwareCategory.KNOB) {
                        HardwareVisualStyle.ROUND_KNOB
                    } else {
                        HardwareVisualStyle.BAR_PULL
                    }
                    val isDrawer = part.role == PartRole.DRAWER_FRONT
                    val frontZ = boxD * 0.5f
                    val edges = expandEdges(effectiveEdge, defaultSingle = if (isDrawer) HardwareAttachmentEdge.TOP_EDGE else HardwareAttachmentEdge.RIGHT_EDGE)

                    edges.forEach { edge ->
                        val isVertical = !isDrawer && (edge == HardwareAttachmentEdge.LEFT_EDGE || edge == HardwareAttachmentEdge.RIGHT_EDGE)
                        val anchorX = when (edge) {
                            HardwareAttachmentEdge.LEFT_EDGE -> -(boxW * 0.5f - insetM.coerceAtMost(boxW * 0.35f))
                            HardwareAttachmentEdge.RIGHT_EDGE -> (boxW * 0.5f - insetM.coerceAtMost(boxW * 0.35f))
                            else -> 0f
                        }
                        val anchorY = when {
                            style == HardwareVisualStyle.EDGE_PULL && edge == HardwareAttachmentEdge.TOP_EDGE -> boxH * 0.5f - 0.004f
                            style == HardwareVisualStyle.EDGE_PULL && edge == HardwareAttachmentEdge.BOTTOM_EDGE -> -(boxH * 0.5f - 0.004f)
                            edge == HardwareAttachmentEdge.TOP_EDGE && !isDrawer -> (boxH * 0.5f - insetM.coerceAtMost(boxH * 0.35f))
                            edge == HardwareAttachmentEdge.BOTTOM_EDGE && !isDrawer -> -(boxH * 0.5f - insetM.coerceAtMost(boxH * 0.35f))
                            isDrawer -> 0f
                            else -> 0f
                        }

                        val positions = if (qty <= 1) {
                            listOf(anchorX to anchorY)
                        } else if (isVertical) {
                            val span = (boxH * 0.45f).coerceAtLeast(0.08f)
                            val startY = -span * 0.5f
                            val step = span / (qty - 1)
                            List(qty) { i -> anchorX to (startY + step * i) }
                        } else {
                            val span = (boxW * 0.52f).coerceAtLeast(0.08f)
                            val startX = -span * 0.5f
                            val step = span / (qty - 1)
                            List(qty) { i -> (startX + step * i) to anchorY }
                        }

                        positions.forEach { (px, py) ->
                            when (style) {
                                HardwareVisualStyle.BAR_PULL, HardwareVisualStyle.BOW_PULL -> {
                                    val isLong = spec?.id?.contains("320") == true
                                    val isMedium = spec?.id?.contains("160") == true
                                    val barLen = when {
                                        isLong -> min(0.32f, (if (isVertical) boxH else boxW) * 0.58f).coerceAtLeast(0.10f)
                                        isMedium -> min(0.18f, (if (isVertical) boxH else boxW) * 0.50f).coerceAtLeast(0.08f)
                                        else -> min(0.14f, (if (isVertical) boxH else boxW) * 0.44f).coerceAtLeast(0.07f)
                                    }
                                    val barThick = if (style == HardwareVisualStyle.BOW_PULL) 0.013f else 0.011f
                                    val standOff = if (style == HardwareVisualStyle.BOW_PULL) 0.026f else 0.024f
                                    val postOffset = barLen * 0.38f

                                    val p1 = if (isVertical) Float3(px, py - postOffset, frontZ + standOff * 0.5f)
                                    else Float3(px - postOffset, py, frontZ + standOff * 0.5f)
                                    val p2 = if (isVertical) Float3(px, py + postOffset, frontZ + standOff * 0.5f)
                                    else Float3(px + postOffset, py, frontZ + standOff * 0.5f)
                                    val postSize = Size(0.010f, 0.010f, standOff)
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = postSize, materialInstance = accentMat), att, p1)
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = postSize, materialInstance = accentMat), att, p2)

                                    val barSize = if (isVertical) Size(barThick, barLen, barThick) else Size(barLen, barThick, barThick)
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = barSize, materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + standOff)
                                    )
                                    if (style == HardwareVisualStyle.BOW_PULL) {
                                        val crestSize = if (isVertical) Size(barThick * 1.1f, barLen * 0.58f, barThick * 0.85f)
                                        else Size(barLen * 0.58f, barThick * 1.1f, barThick * 0.85f)
                                        bindings += HardwareNodeBinding(
                                            CubeNode(engine = engine, size = crestSize, materialInstance = finishMat),
                                            att,
                                            Float3(px, py, frontZ + standOff + 0.005f)
                                        )
                                    }
                                }

                                HardwareVisualStyle.EDGE_PULL -> {
                                    val pullSpan = min(0.16f, (if (isVertical) boxH else boxW) * 0.52f).coerceAtLeast(0.06f)
                                    val lipSize = if (isVertical) Size(0.018f, pullSpan, 0.022f) else Size(pullSpan, 0.018f, 0.022f)
                                    val edgeGripSize = if (isVertical) Size(0.005f, pullSpan, 0.032f) else Size(pullSpan, 0.005f, 0.032f)
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = edgeGripSize, materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.010f)
                                    )
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = lipSize, materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + 0.022f)
                                    )
                                }

                                HardwareVisualStyle.CUP_PULL -> {
                                    val cupW = min(0.105f, boxW * 0.36f).coerceAtLeast(0.06f)
                                    val cupH = 0.036f
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(cupW, 0.008f, 0.020f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py + cupH * 0.35f, frontZ + 0.009f)
                                    )
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(cupW * 0.90f, cupH * 0.72f, 0.024f), materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + 0.012f)
                                    )
                                }

                                HardwareVisualStyle.T_KNOB -> {
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.012f, 0.012f, 0.024f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.012f)
                                    )
                                    val tSize = if (isVertical) Size(0.013f, 0.056f, 0.013f) else Size(0.056f, 0.013f, 0.013f)
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = tSize, materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + 0.026f)
                                    )
                                }

                                HardwareVisualStyle.SQUARE_KNOB -> {
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.012f, 0.012f, 0.018f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.009f)
                                    )
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.030f, 0.030f, 0.014f), materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + 0.023f)
                                    )
                                }

                                HardwareVisualStyle.RING_KNOB -> {
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.032f, 0.032f, 0.008f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.004f)
                                    )
                                    // Hanging ring approximation (top/bottom/left/right bar frame)
                                    val rSpan = 0.030f
                                    val rT = 0.006f
                                    val rz = frontZ + 0.014f
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = Size(rSpan, rT, rT), materialInstance = finishMat), att, Float3(px, py - 0.002f, rz))
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = Size(rSpan, rT, rT), materialInstance = finishMat), att, Float3(px, py - 0.026f, rz))
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = Size(rT, rSpan * 0.85f, rT), materialInstance = finishMat), att, Float3(px - rSpan * 0.42f, py - 0.014f, rz))
                                    bindings += HardwareNodeBinding(CubeNode(engine = engine, size = Size(rT, rSpan * 0.85f, rT), materialInstance = finishMat), att, Float3(px + rSpan * 0.42f, py - 0.014f, rz))
                                }

                                else -> {
                                    // ROUND_KNOB / STANDARD: pedestal stem + beveled face cap
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.013f, 0.013f, 0.020f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.010f)
                                    )
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.032f, 0.032f, 0.011f), materialInstance = finishMat),
                                        att,
                                        Float3(px, py, frontZ + 0.024f)
                                    )
                                    bindings += HardwareNodeBinding(
                                        CubeNode(engine = engine, size = Size(0.024f, 0.024f, 0.005f), materialInstance = accentMat),
                                        att,
                                        Float3(px, py, frontZ + 0.030f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BuiltHardwareNodes(bindings = bindings, materials = createdMaterials)
    }

    private data class CamAnchor(
        val camPos: Float3,
        val dowelPos: Float3,
        val dowelSize: Size
    )

    private fun expandEdges(
        edge: HardwareAttachmentEdge,
        defaultSingle: HardwareAttachmentEdge
    ): List<HardwareAttachmentEdge> = when (edge) {
        HardwareAttachmentEdge.BOTH_SIDES -> listOf(HardwareAttachmentEdge.LEFT_EDGE, HardwareAttachmentEdge.RIGHT_EDGE)
        HardwareAttachmentEdge.AUTO_SMART -> listOf(defaultSingle)
        else -> listOf(edge)
    }

    private fun spacedPositionsAlongEdge(
        edge: HardwareAttachmentEdge,
        qty: Int,
        boxW: Float,
        boxH: Float,
        insetM: Float
    ): List<Pair<Float, Float>> {
        val count = qty.coerceIn(1, 10)
        return when (edge) {
            HardwareAttachmentEdge.LEFT_EDGE, HardwareAttachmentEdge.RIGHT_EDGE -> {
                val sign = if (edge == HardwareAttachmentEdge.LEFT_EDGE) -1f else 1f
                val x = sign * (boxW * 0.5f - insetM).coerceAtLeast(0f)
                val margin = min(boxH * 0.14f, 0.11f)
                val usable = (boxH - 2f * margin).coerceAtLeast(0.02f)
                if (count == 1) {
                    listOf(x to 0f)
                } else {
                    val topY = usable * 0.5f
                    val step = usable / (count - 1)
                    List(count) { idx -> x to (topY - step * idx) }
                }
            }
            HardwareAttachmentEdge.TOP_EDGE, HardwareAttachmentEdge.BOTTOM_EDGE -> {
                val sign = if (edge == HardwareAttachmentEdge.TOP_EDGE) 1f else -1f
                val y = sign * (boxH * 0.5f - insetM).coerceAtLeast(0f)
                val margin = min(boxW * 0.14f, 0.11f)
                val usable = (boxW - 2f * margin).coerceAtLeast(0.02f)
                if (count == 1) {
                    listOf(0f to y)
                } else {
                    val startX = -usable * 0.5f
                    val step = usable / (count - 1)
                    List(count) { idx -> (startX + step * idx) to y }
                }
            }
            else -> listOf(0f to 0f)
        }
    }

    private fun camLockAnchors(
        edge: HardwareAttachmentEdge,
        qty: Int,
        boxW: Float,
        boxH: Float,
        boxD: Float,
        insetM: Float,
        normalY: Boolean,
        normalZ: Boolean
    ): List<CamAnchor> {
        val count = qty.coerceIn(1, 10)
        val camFaceOffsetY = if (normalY) boxH * 0.5f + 0.0025f else 0f
        val camFaceOffsetZ = if (normalZ) boxD * 0.5f + 0.0025f else 0f
        val camFaceOffsetX = if (!normalY && !normalZ) boxW * 0.5f + 0.0025f else 0f

        return when (edge) {
            HardwareAttachmentEdge.LEFT_EDGE, HardwareAttachmentEdge.RIGHT_EDGE -> {
                val sign = if (edge == HardwareAttachmentEdge.LEFT_EDGE) -1f else 1f
                val camX = sign * (boxW * 0.5f - insetM).coerceAtLeast(0f)
                val dowelX = sign * (boxW * 0.5f - insetM * 0.45f)
                val dowelLen = insetM * 1.1f
                val spanAxis = if (normalY) boxD else boxH
                val margin = min(spanAxis * 0.16f, 0.075f)
                val usable = (spanAxis - 2f * margin).coerceAtLeast(0.02f)
                List(count) { idx ->
                    val offset = if (count == 1) 0f else -usable * 0.5f + (usable / (count - 1)) * idx
                    val cy = if (normalY) camFaceOffsetY else offset
                    val cz = if (normalY) offset else camFaceOffsetZ
                    val dy = if (normalY) 0f else offset
                    val dz = if (normalY) offset else 0f
                    CamAnchor(
                        camPos = Float3(camX, cy, cz),
                        dowelPos = Float3(dowelX, dy, dz),
                        dowelSize = Size(dowelLen, 0.006f, 0.006f)
                    )
                }
            }
            HardwareAttachmentEdge.TOP_EDGE, HardwareAttachmentEdge.BOTTOM_EDGE -> {
                val sign = if (edge == HardwareAttachmentEdge.TOP_EDGE) 1f else -1f
                val camY = sign * (boxH * 0.5f - insetM).coerceAtLeast(0f)
                val dowelY = sign * (boxH * 0.5f - insetM * 0.45f)
                val dowelLen = insetM * 1.1f
                val spanAxis = if (normalZ) boxW else boxD
                val margin = min(spanAxis * 0.16f, 0.075f)
                val usable = (spanAxis - 2f * margin).coerceAtLeast(0.02f)
                List(count) { idx ->
                    val offset = if (count == 1) 0f else -usable * 0.5f + (usable / (count - 1)) * idx
                    val cx = if (normalZ) offset else camFaceOffsetX
                    val cz = if (normalZ) camFaceOffsetZ else offset
                    val dx = if (normalZ) offset else 0f
                    val dz = if (normalZ) 0f else offset
                    CamAnchor(
                        camPos = Float3(cx, camY, cz),
                        dowelPos = Float3(dx, dowelY, dz),
                        dowelSize = Size(0.006f, dowelLen, 0.006f)
                    )
                }
            }
            else -> emptyList()
        }
    }
}
