package com.bilal.woodworks.ui.components.viewport

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.GizmoMath
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.calc.RotationAlignKind
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.StudioArrayAxis
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.BoundingBoxResizerHandle
import com.bilal.woodworks.ui.components.CadDimBoxMeters
import com.bilal.woodworks.ui.components.CadExternalDimensionsOverlay
import com.bilal.woodworks.ui.components.CadPartCalloutItem
import com.bilal.woodworks.ui.components.RotateProtractorState
import com.bilal.woodworks.ui.components.UniversalGizmoHandle
import com.bilal.woodworks.ui.components.computeViewportGizmoSigns
import com.bilal.woodworks.ui.components.drawBoundingBoxResizer
import com.bilal.woodworks.ui.components.drawRotateProtractorOverlay
import com.bilal.woodworks.ui.components.drawUniversalTransformGizmo
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.node.CameraNode
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun ViewportCadDimensionsSection(
    design: DesignModel,
    selectedPartsList: List<WoodPart>,
    partBindings: List<PartNodeBinding>,
    effectiveSelectedIds: Set<String>,
    previewBox: BoxMeters,
    baseEditBox: BoxMeters,
    movePreviewOffsetM: Float3,
    activeResizerHandle: BoundingBoxResizerHandle?,
    activeUniversalHandle: UniversalGizmoHandle?,
    isEdgeEditMode: Boolean,
    activeGizmoMode: GizmoToolMode?,
    showDimensions: Boolean,
    showAllPartsDimensions: Boolean,
    isOrtho2d: Boolean,
    cameraViewDir: Float3,
    viewportSize: IntSize,
    projectedTick: Long,
    unitSystem: UnitSystem,
    viewportTheme: ViewportTheme,
    projectWorldToPx: (Float3) -> Offset?
) {
    val cadDimBox = remember(
        selectedPartsList,
        partBindings,
        previewBox,
        baseEditBox,
        movePreviewOffsetM,
        activeResizerHandle,
        activeUniversalHandle,
        isEdgeEditMode,
        activeGizmoMode,
        design.spec
    ) {
        when {
            selectedPartsList.isNotEmpty() -> {
                val activeBox = when {
                    (isEdgeEditMode && activeResizerHandle != null) ||
                        (activeGizmoMode != null && activeUniversalHandle?.isScale == true) -> previewBox
                    abs(movePreviewOffsetM.x) > 0.0001f || abs(movePreviewOffsetM.y) > 0.0001f || abs(movePreviewOffsetM.z) > 0.0001f -> BoxMeters(
                        minX = baseEditBox.minX + movePreviewOffsetM.x,
                        maxX = baseEditBox.maxX + movePreviewOffsetM.x,
                        minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
                        maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
                        minZ = baseEditBox.minZ + movePreviewOffsetM.z,
                        maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
                    )
                    selectedPartsList.size == 1 -> {
                        val p = selectedPartsList.first()
                        val bbox = FreeDesignEngine.resolveBoundingDimsMm(p)
                        val bw = (bbox.widthX / 1000.0).toFloat()
                        val bh = (bbox.heightY / 1000.0).toFloat()
                        val bd = (bbox.depthZ / 1000.0).toFloat()
                        val cx = (p.positionMm.x / 1000.0).toFloat()
                        val cy = (p.positionMm.y / 1000.0).toFloat()
                        val cz = (p.positionMm.z / 1000.0).toFloat()
                        BoxMeters(cx - bw / 2f, cx + bw / 2f, cy - bh / 2f, cy + bh / 2f, cz - bd / 2f, cz + bd / 2f)
                    }
                    else -> baseEditBox
                }
                CadDimBoxMeters(
                    minX = activeBox.minX,
                    maxX = activeBox.maxX,
                    minY = activeBox.minY,
                    maxY = activeBox.maxY,
                    minZ = activeBox.minZ,
                    maxZ = activeBox.maxZ
                )
            }
            else -> {
                val gb = FreeDesignEngine.computeGroupBoundingBoxMm(design.parts)
                if (gb != null) {
                    val (c, d) = gb
                    val cx = (c.x / 1000.0).toFloat()
                    val cy = (c.y / 1000.0).toFloat()
                    val cz = (c.z / 1000.0).toFloat()
                    val bw = (d.widthX / 1000.0).toFloat()
                    val bh = (d.heightY / 1000.0).toFloat()
                    val bd = (d.depthZ / 1000.0).toFloat()
                    CadDimBoxMeters(cx - bw / 2f, cx + bw / 2f, cy - bh / 2f, cy + bh / 2f, cz - bd / 2f, cz + bd / 2f)
                } else {
                    val hw = (design.spec.overallWidthMm / 2000.0).toFloat()
                    val h = (design.spec.overallHeightMm / 1000.0).toFloat()
                    val hd = (design.spec.overallDepthMm / 2000.0).toFloat()
                    CadDimBoxMeters(-hw, hw, 0f, h, -hd, hd)
                }
            }
        }
    }
    val partCallouts = remember(partBindings, effectiveSelectedIds, showAllPartsDimensions, isOrtho2d) {
        if (!isOrtho2d || !showAllPartsDimensions) emptyList()
        else partBindings.map { b ->
            val hx = b.boxW * 0.5f
            val hy = b.boxH * 0.5f
            val hz = b.boxD * 0.5f
            val corners = ArrayList<Float3>(8)
            for (sySign in -1..1 step 2) {
                val ly = (sySign * hy).toDouble()
                for (szSign in -1..1 step 2) {
                    val lz = (szSign * hz).toDouble()
                    for (sxSign in -1..1 step 2) {
                        val lx = (sxSign * hx).toDouble()
                        val r = FreeDesignEngine.rotateVecByQuat(b.totalQuat, lx, ly, lz)
                        corners.add(
                            Float3(
                                b.worldX + r.x.toFloat(),
                                b.worldY + r.y.toFloat(),
                                b.worldZ + r.z.toFloat()
                            )
                        )
                    }
                }
            }
            CadPartCalloutItem(
                part = b.part,
                worldCenter = Float3(b.worldX, b.worldY, b.worldZ),
                halfW = hx,
                halfH = hy,
                halfD = hz,
                isSelected = b.part.id in effectiveSelectedIds,
                worldCorners = corners
            )
        }
    }
    CadExternalDimensionsOverlay(
        showDimensions = showDimensions,
        showAllPartsDimensions = showAllPartsDimensions,
        isOrtho2d = isOrtho2d,
        cameraViewDir = cameraViewDir,
        viewportSize = viewportSize,
        frameTick = projectedTick,
        dimBox = cadDimBox,
        partCallouts = partCallouts,
        unitSystem = unitSystem,
        viewportTheme = viewportTheme,
        project = projectWorldToPx
    )
}

@Composable
internal fun BoxScope.ViewportEdgeResizerOverlay(
    activeResizerHandle: BoundingBoxResizerHandle?,
    previewBox: BoxMeters,
    baseEditBox: BoxMeters,
    projectedTick: Long,
    cameraManipulator: WoodCraftCameraManipulator,
    selectedPartsList: List<WoodPart>,
    unitSystem: UnitSystem,
    uniformResizerCorner: Boolean,
    onToggleUniformResizerCorner: () -> Unit,
    liveReadoutBottomOffset: Dp,
    projectWorldToPx: (Float3) -> Offset?
) {
    val activeBox = if (activeResizerHandle != null) previewBox else baseEditBox
    val frameTick = projectedTick

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tickGuard = frameTick
            drawBoundingBoxResizer(
                minX = activeBox.minX,
                maxX = activeBox.maxX,
                minY = activeBox.minY,
                maxY = activeBox.maxY,
                minZ = activeBox.minZ,
                maxZ = activeBox.maxZ,
                cameraEye = cameraManipulator.eyeWorldPos(),
                activeHandle = activeResizerHandle,
                project = projectWorldToPx
            )
        }

        // Bottom HUD: Proportional corner lock toggle + live dimensions while dragging
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = liveReadoutBottomOffset)
        ) {
            activeResizerHandle?.let { handle ->
                val wStr = UnitConverter.format(activeBox.widthX * 1000.0, unitSystem)
                val hStr = UnitConverter.format(activeBox.heightY * 1000.0, unitSystem)
                val dStr = UnitConverter.format(activeBox.depthZ * 1000.0, unitSystem)
                val groupNote = if (selectedPartsList.size > 1) " (${selectedPartsList.size})" else ""
                Surface(
                    color = Color(0xFF1F2937).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("resizer_live_readout")
                ) {
                    Text(
                        text = "${handle.label}$groupNote:  W $wStr × H $hStr × D $dStr",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } ?: run {
                FilterChip(
                    selected = uniformResizerCorner,
                    onClick = onToggleUniformResizerCorner,
                    leadingIcon = {
                        Icon(
                            imageVector = if (uniformResizerCorner) {
                                Icons.Default.Lock
                            } else {
                                Icons.Default.LockOpen
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.resizer_uniform_lock),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("viewport_resizer_uniform_lock_chip")
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.ViewportLegacyMoveOverlay(
    viewportSize: IntSize,
    baseEditBox: BoxMeters,
    movePreviewOffsetM: Float3,
    cameraManipulator: WoodCraftCameraManipulator,
    gizmoSize: GizmoSize,
    gizmoFlipSensitivity: Float,
    gizmoMarginPx: Float,
    activeFovDeg: Double,
    projectedTick: Long,
    touchState: ViewportTouchState,
    activeMoveHandle: MoveAxisHandle?,
    selectedPartsList: List<WoodPart>,
    unitSystem: UnitSystem,
    liveReadoutBottomOffset: Dp,
    projectWorldToPx: (Float3) -> Offset?
) {
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()

    val movedBox = BoxMeters(
        minX = baseEditBox.minX + movePreviewOffsetM.x,
        maxX = baseEditBox.maxX + movePreviewOffsetM.x,
        minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
        maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
        minZ = baseEditBox.minZ + movePreviewOffsetM.z,
        maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
    )
    val gizmoOrigin = Float3(movedBox.centerX, movedBox.centerY, movedBox.centerZ)
    val armM = computeViewportConstantGizmoArmM(
        cameraManipulator = cameraManipulator,
        gizmoOrigin = gizmoOrigin,
        vpW = viewportSize.width,
        vpH = viewportSize.height,
        sizeScale = gizmoSize.scaleMultiplier,
        targetFraction = 0.22f,
        fovDeg = activeFovDeg
    )
    val frameTick = projectedTick

    val projectedCorners = remember(frameTick, movedBox, vpW, vpH) {
        movedBox.corners().map { projectWorldToPx(it) }
    }
    val centerPx = remember(frameTick, gizmoOrigin, vpW, vpH) {
        projectWorldToPx(gizmoOrigin)
    }
    val moveSigns = remember(frameTick, gizmoOrigin, armM, vpW, vpH, activeMoveHandle, gizmoFlipSensitivity) {
        touchState.lockedGizmoSigns ?: computeViewportGizmoSigns(
            origin = gizmoOrigin,
            cameraEye = cameraManipulator.eyeWorldPos(),
            armM = armM,
            tipFrac = 1.20f,
            vpW = vpW,
            vpH = vpH,
            marginPx = gizmoMarginPx,
            prev = touchState.lastGizmoSigns,
            flipSensitivity = gizmoFlipSensitivity,
            project = projectWorldToPx
        ).also { touchState.lastGizmoSigns = it }
    }
    val tipPxMap = remember(frameTick, gizmoOrigin, armM, vpW, vpH, moveSigns) {
        mapOf(
            MoveAxisHandle.X to projectWorldToPx(gizmoOrigin + Float3(armM * moveSigns.x, 0f, 0f)),
            MoveAxisHandle.Y to projectWorldToPx(gizmoOrigin + Float3(0f, armM * moveSigns.y, 0f)),
            MoveAxisHandle.Z to projectWorldToPx(gizmoOrigin + Float3(0f, 0f, armM * moveSigns.z))
        )
    }

    val gizmoTextMeasurer = rememberTextMeasurer()

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edgePairs = listOf(
                0 to 1, 1 to 2, 2 to 3, 3 to 0,
                4 to 5, 5 to 6, 6 to 7, 7 to 4,
                0 to 4, 1 to 5, 2 to 6, 3 to 7
            )
            val boxColor = if (activeMoveHandle != null) Color(0xFFE8A33D) else Color(0xFF16A34A)
            val dashEffect = if (activeMoveHandle != null) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            edgePairs.forEach { (i, j) ->
                val a = projectedCorners.getOrNull(i)
                val b = projectedCorners.getOrNull(j)
                if (a != null && b != null) {
                    drawLine(
                        color = boxColor,
                        start = a,
                        end = b,
                        strokeWidth = if (activeMoveHandle != null) 2.5f else 1.7f,
                        pathEffect = dashEffect
                    )
                }
            }

            val origin = centerPx
            if (origin != null) {
                val arrowAxes = listOf(
                    Triple(MoveAxisHandle.X, "X", tipPxMap[MoveAxisHandle.X]),
                    Triple(MoveAxisHandle.Y, "Y", tipPxMap[MoveAxisHandle.Y]),
                    Triple(MoveAxisHandle.Z, "Z", tipPxMap[MoveAxisHandle.Z])
                )
                arrowAxes.forEach { (handle, axisTag, tip) ->
                    if (tip == null) return@forEach
                    val dx = tip.x - origin.x
                    val dy = tip.y - origin.y
                    val len = hypot(dx, dy)
                    if (len < 6f) return@forEach
                    val ux = dx / len
                    val uy = dy / len
                    val px = -uy
                    val py = ux
                    val isActive = activeMoveHandle == handle

                    if (isActive) {
                        drawLine(
                            color = handle.color.copy(alpha = 0.45f),
                            start = Offset(origin.x - ux * 600f, origin.y - uy * 600f),
                            end = Offset(tip.x + ux * 600f, tip.y + uy * 600f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    } else {
                        drawLine(
                            color = handle.color.copy(alpha = 0.42f),
                            start = Offset(origin.x - dx * 0.25f, origin.y - dy * 0.25f),
                            end = origin,
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }

                    val headLen = if (isActive) 18.dp.toPx() else 15.dp.toPx()
                    val headHalfW = if (isActive) 9.5.dp.toPx() else 8.dp.toPx()
                    val shaftEnd = Offset(tip.x - ux * (headLen * 0.72f), tip.y - uy * (headLen * 0.72f))

                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = origin,
                        end = shaftEnd,
                        strokeWidth = if (isActive) 11f else 8f
                    )
                    drawLine(
                        color = handle.color,
                        start = origin,
                        end = shaftEnd,
                        strokeWidth = if (isActive) 7.5f else 5.5f
                    )

                    val arrowPath = ComposePath().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(
                            tip.x - ux * headLen + px * headHalfW,
                            tip.y - uy * headLen + py * headHalfW
                        )
                        lineTo(
                            tip.x - ux * headLen - px * headHalfW,
                            tip.y - uy * headLen - py * headHalfW
                        )
                        close()
                    }
                    drawPath(path = arrowPath, color = handle.color)
                    drawPath(
                        path = arrowPath,
                        color = Color.White,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    val labelCenter = Offset(tip.x + ux * 15.dp.toPx(), tip.y + uy * 15.dp.toPx())
                    val badgeR = if (isActive) 11.dp.toPx() else 9.5.dp.toPx()
                    drawCircle(color = Color.White, radius = badgeR + 1.5.dp.toPx(), center = labelCenter)
                    drawCircle(color = handle.color, radius = badgeR, center = labelCenter)
                    val measured = gizmoTextMeasurer.measure(
                        text = AnnotatedString(axisTag),
                        style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            labelCenter.x - measured.size.width / 2f,
                            labelCenter.y - measured.size.height / 2f
                        )
                    )
                }

                val centerRadius = if (activeMoveHandle == MoveAxisHandle.FREE_XZ) 19.dp.toPx() else 14.dp.toPx()
                drawCircle(color = Color.White, radius = centerRadius + 2.dp.toPx(), center = origin)
                drawCircle(color = MoveAxisHandle.FREE_XZ.color, radius = centerRadius, center = origin)
                val dR = centerRadius * 0.5f
                val diamond = ComposePath().apply {
                    moveTo(origin.x, origin.y - dR)
                    lineTo(origin.x + dR, origin.y)
                    lineTo(origin.x, origin.y + dR)
                    lineTo(origin.x - dR, origin.y)
                    close()
                }
                drawPath(path = diamond, color = Color.White, style = Stroke(width = 2.dp.toPx()))
            }
        }

        activeMoveHandle?.let { handle ->
            val dxMm = movePreviewOffsetM.x * 1000.0
            val dyMm = movePreviewOffsetM.y * 1000.0
            val dzMm = movePreviewOffsetM.z * 1000.0
            val readoutText = if (selectedPartsList.size > 1) {
                val dxStr = UnitConverter.format(dxMm, unitSystem)
                val dyStr = UnitConverter.format(dyMm, unitSystem)
                val dzStr = UnitConverter.format(dzMm, unitSystem)
                "Group (${selectedPartsList.size}) ${handle.label}: ΔX $dxStr • ΔY $dyStr • ΔZ $dzStr"
            } else {
                val single = selectedPartsList.first()
                val xMm = single.positionMm.x + dxMm
                val yMm = (single.positionMm.y + dyMm).coerceAtLeast(baseEditBox.heightY * 500.0)
                val zMm = single.positionMm.z + dzMm
                val xStr = UnitConverter.format(xMm, unitSystem)
                val yStr = UnitConverter.format(yMm, unitSystem)
                val zStr = UnitConverter.format(zMm, unitSystem)
                "${handle.label}:  X $xStr  •  Y $yStr  •  Z $zStr"
            }
            Surface(
                color = Color(0xFF1F2937).copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = liveReadoutBottomOffset)
            ) {
                Text(
                    text = readoutText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.ViewportLegacyRotateOverlay(
    baseEditBox: BoxMeters,
    gizmoSize: GizmoSize,
    projectedTick: Long,
    selectedPartsList: List<WoodPart>,
    selectedPartForResize: WoodPart?,
    rotatePreviewTilt: RotationDeg?,
    groupRotatePreview: Pair<StudioArrayAxis, Double>?,
    activeRotAxis: StudioArrayAxis?,
    activeRotateProtractor: RotateProtractorState?,
    liveReadoutBottomOffset: Dp,
    projectWorldToPx: (Float3) -> Offset?
) {
    val gizmoOrigin = Float3(baseEditBox.centerX, baseEditBox.centerY, baseEditBox.centerZ)
    val ringRadiusM = (maxOf(baseEditBox.widthX, baseEditBox.heightY, baseEditBox.depthZ) * 0.65f * gizmoSize.scaleMultiplier)
        .coerceIn(0.11f, 0.62f)
    val frameTick = projectedTick
    val shownTilt = if (selectedPartsList.size == 1 && selectedPartForResize != null) {
        rotatePreviewTilt ?: selectedPartForResize.tiltRotationDeg
    } else {
        val gp = groupRotatePreview
        if (gp != null) {
            when (gp.first) {
                StudioArrayAxis.X -> RotationDeg(rx = gp.second)
                StudioArrayAxis.Y -> RotationDeg(ry = gp.second)
                StudioArrayAxis.Z -> RotationDeg(rz = gp.second)
            }
        } else RotationDeg()
    }
    val rotQuat = FreeDesignEngine.eulerDegToQuat(shownTilt.rx, shownTilt.ry, shownTilt.rz)

    val rotTextMeasurer = rememberTextMeasurer()
    val liveProtractor = activeRotateProtractor

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = frameTick
        val steps = 28
        fun drawAxisRing(axis: StudioArrayAxis, color: Color, localPt: (Double) -> Triple<Double, Double, Double>) {
            val isActive = activeRotAxis == axis
            var prev: Offset? = null
            for (i in 0..steps) {
                val a = (i.toDouble() / steps) * 2.0 * PI
                val (lx, ly, lz) = localPt(a)
                val rVec = FreeDesignEngine.rotateVecByQuat(rotQuat, lx, ly, lz)
                val wp = Float3(
                    gizmoOrigin.x + rVec.x.toFloat(),
                    gizmoOrigin.y + rVec.y.toFloat(),
                    gizmoOrigin.z + rVec.z.toFloat()
                )
                val cur = projectWorldToPx(wp)
                if (prev != null && cur != null) {
                    drawLine(
                        color = if (isActive) Color(0xFFE8A33D) else color.copy(alpha = 0.80f),
                        start = prev,
                        end = cur,
                        strokeWidth = if (isActive) 5.0f else 2.8f
                    )
                }
                prev = cur
            }
        }
        val r = ringRadiusM.toDouble()
        drawAxisRing(StudioArrayAxis.X, Color(0xFFEF4444)) { a -> Triple(0.0, r * cos(a), r * sin(a)) }
        drawAxisRing(StudioArrayAxis.Y, Color(0xFF16A34A)) { a -> Triple(r * cos(a), 0.0, r * sin(a)) }
        drawAxisRing(StudioArrayAxis.Z, Color(0xFF2563EB)) { a -> Triple(r * cos(a), r * sin(a), 0.0) }
        if (liveProtractor != null) {
            drawRotateProtractorOverlay(
                state = liveProtractor,
                textMeasurer = rotTextMeasurer,
                project = projectWorldToPx
            )
        }
    }

    Surface(
        color = Color(0xFF1F2937).copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = liveReadoutBottomOffset)
    ) {
        val speedHint = liveProtractor?.let {
            if (it.speedScale < 0.75f) " • ${String.format(Locale.US, "%.1f×", it.speedScale)} Fine" else ""
        } ?: ""
        val label = if (selectedPartsList.size > 1) {
            val gp = groupRotatePreview
            if (gp != null) "Group (${selectedPartsList.size}) Rotate ${gp.first.name}: ${GizmoMath.formatDegreeLabel(gp.second, speedHint.isNotEmpty())}$speedHint"
            else "Group (${selectedPartsList.size}) Rotate: Drag X/Y/Z ring"
        } else {
            "Rotate: X ${shownTilt.rx.roundToInt()}° • Y ${shownTilt.ry.roundToInt()}° • Z ${shownTilt.rz.roundToInt()}°$speedHint"
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
internal fun BoxScope.ViewportUniversalGizmoOverlay(
    activeGizmoMode: GizmoToolMode,
    activeUniversalHandle: UniversalGizmoHandle?,
    previewBox: BoxMeters,
    baseEditBox: BoxMeters,
    movePreviewOffsetM: Float3,
    cameraManipulator: WoodCraftCameraManipulator,
    viewportSize: IntSize,
    gizmoSize: GizmoSize,
    activeFovDeg: Double,
    projectedTick: Long,
    gizmoMarginPx: Float,
    gizmoFlipSensitivity: Float,
    touchState: ViewportTouchState,
    activeRotateProtractor: RotateProtractorState?,
    selectedPartsList: List<WoodPart>,
    unitSystem: UnitSystem,
    rotatePreviewTilt: RotationDeg?,
    groupRotatePreview: Pair<StudioArrayAxis, Double>?,
    liveReadoutBottomOffset: Dp,
    projectWorldToPx: (Float3) -> Offset?
) {
    val activeHandle = activeUniversalHandle
    val shownBox = when {
        activeHandle?.isScale == true -> previewBox
        else -> BoxMeters(
            minX = baseEditBox.minX + movePreviewOffsetM.x,
            maxX = baseEditBox.maxX + movePreviewOffsetM.x,
            minY = (baseEditBox.minY + movePreviewOffsetM.y).coerceAtLeast(0f),
            maxY = (baseEditBox.maxY + movePreviewOffsetM.y).coerceAtLeast(baseEditBox.heightY),
            minZ = baseEditBox.minZ + movePreviewOffsetM.z,
            maxZ = baseEditBox.maxZ + movePreviewOffsetM.z
        )
    }
    val gizmoOrigin = Float3(shownBox.centerX, shownBox.centerY, shownBox.centerZ)
    val armM = computeViewportConstantGizmoArmM(
        cameraManipulator = cameraManipulator,
        gizmoOrigin = gizmoOrigin,
        vpW = viewportSize.width,
        vpH = viewportSize.height,
        sizeScale = gizmoSize.scaleMultiplier,
        targetFraction = 0.29f,
        fovDeg = activeFovDeg
    )
    val frameTick = projectedTick
    val gizmoTextMeasurer = rememberTextMeasurer()
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()
    val tipFracForMode = when (activeGizmoMode) {
        GizmoToolMode.SCALE_ONLY -> 1.15f
        GizmoToolMode.ROTATE_ONLY -> 0.88f
        else -> 1.34f
    }
    val dynSigns = remember(frameTick, gizmoOrigin, armM, vpW, vpH, activeHandle, activeGizmoMode, gizmoFlipSensitivity) {
        touchState.lockedGizmoSigns ?: computeViewportGizmoSigns(
            origin = gizmoOrigin,
            cameraEye = cameraManipulator.eyeWorldPos(),
            armM = armM,
            tipFrac = tipFracForMode,
            vpW = vpW,
            vpH = vpH,
            marginPx = gizmoMarginPx,
            prev = touchState.lastGizmoSigns,
            flipSensitivity = gizmoFlipSensitivity,
            project = projectWorldToPx
        ).also { touchState.lastGizmoSigns = it }
    }
    val liveProtractor = if (activeGizmoMode != GizmoToolMode.SCALE_ONLY && activeHandle?.isRotate == true) activeRotateProtractor else null

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tickGuard = frameTick
            drawUniversalTransformGizmo(
                origin = gizmoOrigin,
                armM = armM,
                signs = dynSigns,
                activeHandle = activeHandle,
                protractor = liveProtractor,
                textMeasurer = gizmoTextMeasurer,
                mode = activeGizmoMode,
                sizeScale = gizmoSize.scaleMultiplier,
                project = projectWorldToPx
            )
        }

        activeHandle?.let { h ->
            val readoutText = when {
                h.isMove -> {
                    val dxMm = movePreviewOffsetM.x * 1000.0
                    val dyMm = movePreviewOffsetM.y * 1000.0
                    val dzMm = movePreviewOffsetM.z * 1000.0
                    if (selectedPartsList.size > 1) {
                        "${h.label} (${selectedPartsList.size}): ΔX ${UnitConverter.format(dxMm, unitSystem)} • ΔY ${UnitConverter.format(dyMm, unitSystem)} • ΔZ ${UnitConverter.format(dzMm, unitSystem)}"
                    } else {
                        val single = selectedPartsList.first()
                        val xMm = single.positionMm.x + dxMm
                        val yMm = (single.positionMm.y + dyMm).coerceAtLeast(baseEditBox.heightY * 500.0)
                        val zMm = single.positionMm.z + dzMm
                        "${h.label}:  X ${UnitConverter.format(xMm, unitSystem)}  •  Y ${UnitConverter.format(yMm, unitSystem)}  •  Z ${UnitConverter.format(zMm, unitSystem)}"
                    }
                }
                h.isScale -> {
                    val wStr = UnitConverter.format(shownBox.widthX * 1000.0, unitSystem)
                    val hStr = UnitConverter.format(shownBox.heightY * 1000.0, unitSystem)
                    val dStr = UnitConverter.format(shownBox.depthZ * 1000.0, unitSystem)
                    "${h.label}:  W $wStr × H $hStr × D $dStr"
                }
                else -> {
                    val p = liveProtractor
                    val speedHint = p?.let {
                        if (it.speedScale < 0.75f) " • ${String.format(Locale.US, "%.1f×", it.speedScale)} Fine" else ""
                    } ?: ""
                    val alignHint = when (p?.alignKind) {
                        RotationAlignKind.HORIZONTAL_VERTICAL ->
                            p.snappedWorldAngleDeg?.let { " • Aligned ${it.roundToInt()}°" } ?: ""
                        RotationAlignKind.DIAGONAL_45 ->
                            p.snappedWorldAngleDeg?.let { " • 45° Grid ${it.roundToInt()}°" } ?: ""
                        else -> ""
                    }
                    if (selectedPartsList.size > 1) {
                        val degVal = p?.deltaDeg ?: groupRotatePreview?.second ?: 0.0
                        "${h.label} (${selectedPartsList.size}): ${GizmoMath.formatDegreeLabel(degVal, speedHint.isNotEmpty())}$alignHint$speedHint"
                    } else {
                        val t = rotatePreviewTilt ?: selectedPartsList.first().tiltRotationDeg
                        val deltaPart = p?.let { " (${GizmoMath.formatDegreeLabel(it.deltaDeg, speedHint.isNotEmpty())})" } ?: ""
                        "${h.label}$deltaPart: X ${t.rx.roundToInt()}° • Y ${t.ry.roundToInt()}° • Z ${t.rz.roundToInt()}°$alignHint$speedHint"
                    }
                }
            }
            val pillBorderColor = when (liveProtractor?.alignKind) {
                RotationAlignKind.HORIZONTAL_VERTICAL -> Color(0xFF10B981)
                RotationAlignKind.DIAGONAL_45 -> Color(0xFF38BDF8)
                else -> Color.Transparent
            }
            Surface(
                color = Color(0xFF1F2937).copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = if (pillBorderColor != Color.Transparent) BorderStroke(1.2.dp, pillBorderColor) else null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = liveReadoutBottomOffset)
                    .testTag("universal_gizmo_live_readout")
            ) {
                Text(
                    text = readoutText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.ViewportWireframeOverlay(
    viewportSize: IntSize,
    projectedTick: Long,
    cameraNode: CameraNode,
    partBindings: List<PartNodeBinding>,
    choolBindings: List<ChoolNodeBinding>,
    mortiseBindings: List<MortiseNodeBinding>,
    selectedPartId: String?,
    effectiveSelectedIds: Set<String>,
    selectedCompartmentId: String?,
    wirePalette: WireframeThemePalette,
    unitSystem: UnitSystem
) {
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()
    val choolMeasurer = rememberTextMeasurer()
    val wireFrameTick = projectedTick
    val choolBadgeLabelPrefix = stringResource(R.string.chool_wireframe_badge)
    val halfLapBadgeLabel = stringResource(R.string.joinery_template_half_lap)
    val dovetailBadgeLabel = stringResource(R.string.joinery_template_dovetail)
    val dadoBadgeLabel = stringResource(R.string.joinery_template_dado)

    fun projectWirePt(worldPos: Float3): Offset? {
        return try {
            val uv = cameraNode.worldToView(worldPos)
            val sx = uv.x * vpW
            val sy = (1f - uv.y) * vpH
            if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
        } catch (_: Throwable) {
            null
        }
    }

    fun boxCornersWorld(
        cx: Float,
        cy: Float,
        cz: Float,
        hx: Float,
        hy: Float,
        hz: Float,
        q: FreeDesignEngine.Quat4
    ): Array<Offset?> {
        val out = arrayOfNulls<Offset>(8)
        var idx = 0
        for (sySign in -1..1 step 2) {
            val ly = sySign * hy
            for (szSign in -1..1 step 2) {
                val lz = szSign * hz
                for (sxSign in -1..1 step 2) {
                    val lx = sxSign * hx
                    val r = FreeDesignEngine.rotateVecByQuat(
                        q,
                        lx.toDouble(),
                        ly.toDouble(),
                        lz.toDouble()
                    )
                    out[idx++] = projectWirePt(
                        Float3(cx + r.x.toFloat(), cy + r.y.toFloat(), cz + r.z.toFloat())
                    )
                }
            }
        }
        return out
    }

    val boxEdges = remember {
        intArrayOf(
            0, 1, 1, 3, 3, 2, 2, 0, // bottom face
            4, 5, 5, 7, 7, 6, 6, 4, // top face
            0, 4, 1, 5, 2, 6, 3, 7  // vertical edges
        )
    }
    val boxFaces = remember {
        arrayOf(
            intArrayOf(0, 1, 3, 2),
            intArrayOf(4, 5, 7, 6),
            intArrayOf(0, 1, 5, 4),
            intArrayOf(2, 3, 7, 6),
            intArrayOf(0, 2, 6, 4),
            intArrayOf(1, 3, 7, 5)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = wireFrameTick
        val partStrokeW = 1.25.dp.toPx()
        val selStrokeW = 2.1.dp.toPx()
        val jointStrokeW = 1.9.dp.toPx()
        val jointSelStrokeW = 2.4.dp.toPx()
        val mortiseDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val leaderDash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
        val fadeStartPx = 40.dp.toPx()
        val fadeFullPx = 66.dp.toPx()

        fun drawOrientedBox(
            corners: Array<Offset?>,
            edgeColor: Color,
            strokeWidthPx: Float,
            fillColor: Color? = null,
            pathEffect: PathEffect? = null
        ) {
            if (fillColor != null) {
                val fPath = ComposePath()
                boxFaces.forEach { face ->
                    val p0 = corners[face[0]] ?: return@forEach
                    val p1 = corners[face[1]] ?: return@forEach
                    val p2 = corners[face[2]] ?: return@forEach
                    val p3 = corners[face[3]] ?: return@forEach
                    fPath.reset()
                    fPath.moveTo(p0.x, p0.y)
                    fPath.lineTo(p1.x, p1.y)
                    fPath.lineTo(p2.x, p2.y)
                    fPath.lineTo(p3.x, p3.y)
                    fPath.close()
                    drawPath(path = fPath, color = fillColor)
                }
            }
            var i = 0
            while (i < boxEdges.size) {
                val a = corners[boxEdges[i]]
                val b = corners[boxEdges[i + 1]]
                if (a != null && b != null) {
                    drawLine(
                        color = edgeColor,
                        start = a,
                        end = b,
                        strokeWidth = strokeWidthPx,
                        pathEffect = pathEffect
                    )
                }
                i += 2
            }
        }

        // 1. Crisp balanced vector wireframes for all wood parts (unselected first, selected on top)
        val orderedParts = partBindings.sortedBy { if (it.isSelected) 1 else 0 }
        orderedParts.forEach { b ->
            val isComp = selectedCompartmentId != null && b.part.groupId == selectedCompartmentId
            val edgeColor = when {
                b.isSelected -> wirePalette.selectedEdge
                isComp -> wirePalette.compEdge
                else -> wirePalette.defaultEdge
            }
            val fillColor = when {
                b.isSelected -> wirePalette.selectedFill
                else -> wirePalette.partFill
            }
            val corners = boxCornersWorld(
                cx = b.worldX,
                cy = b.worldY,
                cz = b.worldZ,
                hx = b.boxW * 0.5f,
                hy = b.boxH * 0.5f,
                hz = b.boxD * 0.5f,
                q = b.totalQuat
            )
            drawOrientedBox(
                corners = corners,
                edgeColor = edgeColor,
                strokeWidthPx = if (b.isSelected) selStrokeW else partStrokeW,
                fillColor = fillColor
            )
        }

        // 2. Mortise pockets (dashed, theme-balanced so holes are unmistakable)
        mortiseBindings.forEach { mb ->
            if (mb.sizeX <= 0f || mb.sizeY <= 0f || mb.sizeZ <= 0f) return@forEach
            val j = mb.joint
            val isSelJoint = j.tenonPartId in effectiveSelectedIds || j.mortisePartId in effectiveSelectedIds
            val mColor = when {
                isSelJoint -> wirePalette.choolSelected
                j.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                j.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                j.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                    j.jointType.spec.geometryKind == JointGeometryKind.FINGER ||
                    j.jointType.spec.geometryKind == JointGeometryKind.BUTTERFLY_KEY -> wirePalette.choolDovetail
                j.jointType.spec.geometryKind == JointGeometryKind.HARDWARE_BRACKET ||
                    j.jointType.spec.geometryKind == JointGeometryKind.FASTENER_PIN ||
                    j.jointType.spec.geometryKind == JointGeometryKind.SCARF ||
                    j.jointType.spec.geometryKind == JointGeometryKind.MITER -> Color(j.jointType.group.colorHex)
                else -> wirePalette.choolDado
            }
            val corners = boxCornersWorld(
                cx = mb.worldX,
                cy = mb.worldY,
                cz = mb.worldZ,
                hx = mb.sizeX * 0.5f,
                hy = mb.sizeY * 0.5f,
                hz = mb.sizeZ * 0.5f,
                q = mb.totalQuat
            )
            drawOrientedBox(
                corners = corners,
                edgeColor = mColor.copy(alpha = if (isSelJoint) 0.95f else 0.78f),
                strokeWidthPx = if (isSelJoint) 1.9.dp.toPx() else 1.4.dp.toPx(),
                fillColor = mColor.copy(alpha = if (isSelJoint) 0.14f else 0.08f),
                pathEffect = mortiseDash
            )
        }

        // 3. Chool / Tenon / Half-Lap / Dovetail / Dado solid-tint wireframes + zoom-only dimension pills
        val placedBadgeCenters = mutableListOf<Offset>()
        val candidateBindings = choolBindings.sortedByDescending { cb ->
            val j = cb.joint
            if (j.tenonPartId == selectedPartId || j.mortisePartId == selectedPartId) 1 else 0
        }

        candidateBindings.forEach { cb ->
            val joint = cb.joint
            val isSelectedJoint = joint.tenonPartId in effectiveSelectedIds || joint.mortisePartId in effectiveSelectedIds
            val lineColor = when {
                isSelectedJoint -> wirePalette.choolSelected
                joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.FINGER ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.BUTTERFLY_KEY -> wirePalette.choolDovetail
                joint.jointType.spec.geometryKind == JointGeometryKind.HARDWARE_BRACKET ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.FASTENER_PIN ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.SCARF ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.MITER -> Color(joint.jointType.group.colorHex)
                else -> wirePalette.choolDado
            }

            val hasLocalDims = cb.sizeX > 0f && cb.sizeY > 0f && cb.sizeZ > 0f
            var screenSpanPx = 0f
            if (hasLocalDims) {
                val corners = boxCornersWorld(
                    cx = cb.worldX,
                    cy = cb.worldY,
                    cz = cb.worldZ,
                    hx = cb.sizeX * 0.5f,
                    hy = cb.sizeY * 0.5f,
                    hz = cb.sizeZ * 0.5f,
                    q = cb.totalQuat
                )
                drawOrientedBox(
                    corners = corners,
                    edgeColor = lineColor,
                    strokeWidthPx = if (isSelectedJoint) jointSelStrokeW else jointStrokeW,
                    fillColor = lineColor.copy(alpha = if (isSelectedJoint) 0.28f else 0.19f)
                )
                var minSx = Float.POSITIVE_INFINITY
                var maxSx = Float.NEGATIVE_INFINITY
                var minSy = Float.POSITIVE_INFINITY
                var maxSy = Float.NEGATIVE_INFINITY
                corners.forEach { pt ->
                    if (pt != null) {
                        if (pt.x < minSx) minSx = pt.x
                        if (pt.x > maxSx) maxSx = pt.x
                        if (pt.y < minSy) minSy = pt.y
                        if (pt.y > maxSy) maxSy = pt.y
                    }
                }
                if (maxSx > minSx || maxSy > minSy) {
                    screenSpanPx = hypot(maxSx - minSx, maxSy - minSy)
                }
            }

            // Show Chool dimension pill ONLY when zoomed in close on the chool
            val pillAlpha = ((screenSpanPx - fadeStartPx) / (fadeFullPx - fadeStartPx)).coerceIn(0f, 1f)
            if (pillAlpha > 0.05f) {
                val cPx = projectWirePt(Float3(cb.worldX, cb.worldY, cb.worldZ))
                if (cPx != null &&
                    cPx.x in 30f..(vpW - 30f) &&
                    cPx.y in 60f..(vpH - 60f) &&
                    placedBadgeCenters.size < 6 &&
                    placedBadgeCenters.none { hypot(it.x - cPx.x, it.y - cPx.y) < 115f }
                ) {
                    placedBadgeCenters += cPx
                    val dTxt = UnitConverter.format(joint.tenonDepthMm, unitSystem)
                    val wTxt = UnitConverter.format(joint.tenonWidthMm, unitSystem)
                    val tTxt = UnitConverter.format(joint.tenonThicknessMm, unitSystem)
                    val typePrefix = when (joint.jointType.spec.geometryKind) {
                        JointGeometryKind.TENON_MORTISE -> choolBadgeLabelPrefix
                        JointGeometryKind.LAP -> halfLapBadgeLabel
                        JointGeometryKind.DOVETAIL -> dovetailBadgeLabel
                        JointGeometryKind.DADO_GROOVE -> dadoBadgeLabel
                        JointGeometryKind.HARDWARE_BRACKET,
                        JointGeometryKind.BUTTERFLY_KEY,
                        JointGeometryKind.FASTENER_PIN,
                        JointGeometryKind.SCARF,
                        JointGeometryKind.FINGER,
                        JointGeometryKind.MITER,
                        JointGeometryKind.BUTT -> joint.jointType.shortCode
                    }
                    val badgeText = "$typePrefix $dTxt×$wTxt×$tTxt"
                    val measured = choolMeasurer.measure(
                        text = AnnotatedString(badgeText),
                        style = TextStyle(
                            color = wirePalette.pillText.copy(alpha = pillAlpha),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    val padH = 6.dp.toPx()
                    val padV = 3.dp.toPx()
                    val bw = measured.size.width + padH * 2f
                    val bh = measured.size.height + padV * 2f
                    val badgeX = (cPx.x - bw * 0.5f).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
                    val badgeY = (cPx.y - bh - 18.dp.toPx()).coerceIn(52f, (vpH - bh - 52f).coerceAtLeast(52f))

                    drawLine(
                        color = lineColor.copy(alpha = 0.85f * pillAlpha),
                        start = cPx,
                        end = Offset(badgeX + bw * 0.5f, badgeY + bh),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = leaderDash
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = pillAlpha),
                        radius = 3.5.dp.toPx(),
                        center = cPx
                    )
                    drawRoundRect(
                        color = wirePalette.pillBg.copy(alpha = 0.90f * pillAlpha),
                        topLeft = Offset(badgeX, badgeY),
                        size = ComposeSize(bw, bh),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.72f * pillAlpha),
                        topLeft = Offset(badgeX, badgeY),
                        size = ComposeSize(bw, bh),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(badgeX + padH, badgeY + padV)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.ViewportJointMarkersOverlay(
    viewportSize: IntSize,
    projectedTick: Long,
    cameraNode: CameraNode,
    choolBindings: List<ChoolNodeBinding>,
    effectiveSelectedIds: Set<String>,
    viewportTheme: ViewportTheme,
    isWireframeMode: Boolean,
    wirePalette: WireframeThemePalette
) {
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()
    val jointTick = projectedTick
    val boxEdges = remember {
        intArrayOf(
            0, 1, 1, 3, 3, 2, 2, 0,
            4, 5, 5, 7, 7, 6, 6, 4,
            0, 4, 1, 5, 2, 6, 3, 7
        )
    }
    val boxFaces = remember {
        arrayOf(
            intArrayOf(0, 1, 3, 2),
            intArrayOf(4, 5, 7, 6),
            intArrayOf(0, 1, 5, 4),
            intArrayOf(2, 3, 7, 6),
            intArrayOf(0, 2, 6, 4),
            intArrayOf(1, 3, 7, 5)
        )
    }

    fun projectJointPt(worldPos: Float3): Offset? {
        return try {
            val uv = cameraNode.worldToView(worldPos)
            val sx = uv.x * vpW
            val sy = (1f - uv.y) * vpH
            if (sx.isNaN() || sy.isNaN() || !sx.isFinite() || !sy.isFinite()) null else Offset(sx, sy)
        } catch (_: Throwable) {
            null
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = jointTick
        val haloBg = if (viewportTheme == ViewportTheme.DARK_STUDIO) {
            Color(0xD91A130D)
        } else {
            Color(0xE8FFF8F0)
        }
        val outerStrokeW = 2.dp.toPx()
        val boxStrokeW = 1.6.dp.toPx()
        val selBoxStrokeW = 2.2.dp.toPx()

        val ordered = choolBindings.sortedBy { cb ->
            val j = cb.joint
            if (j.tenonPartId in effectiveSelectedIds || j.mortisePartId in effectiveSelectedIds) 1 else 0
        }
        val drawnCenters = mutableListOf<Offset>()

        ordered.forEach { cb ->
            val joint = cb.joint
            val isSelectedJoint = joint.tenonPartId in effectiveSelectedIds ||
                joint.mortisePartId in effectiveSelectedIds
            val markerColor = when {
                isSelectedJoint -> wirePalette.choolSelected
                joint.jointType.spec.geometryKind == JointGeometryKind.TENON_MORTISE -> wirePalette.choolMortise
                joint.jointType.spec.geometryKind == JointGeometryKind.LAP -> wirePalette.choolHalfLap
                joint.jointType.spec.geometryKind == JointGeometryKind.DOVETAIL ||
                    joint.jointType.spec.geometryKind == JointGeometryKind.FINGER -> wirePalette.choolDovetail
                else -> wirePalette.choolDado
            }

            // Show translucent joint wireframe box in solid mode too
            if (!isWireframeMode && cb.sizeX > 0f && cb.sizeY > 0f && cb.sizeZ > 0f) {
                val hx = cb.sizeX * 0.5f
                val hy = cb.sizeY * 0.5f
                val hz = cb.sizeZ * 0.5f
                val corners = arrayOfNulls<Offset>(8)
                var idx = 0
                for (sySign in -1..1 step 2) {
                    for (szSign in -1..1 step 2) {
                        for (sxSign in -1..1 step 2) {
                            val r = FreeDesignEngine.rotateVecByQuat(
                                cb.totalQuat,
                                (sxSign * hx).toDouble(),
                                (sySign * hy).toDouble(),
                                (szSign * hz).toDouble()
                            )
                            corners[idx++] = projectJointPt(
                                Float3(
                                    cb.worldX + r.x.toFloat(),
                                    cb.worldY + r.y.toFloat(),
                                    cb.worldZ + r.z.toFloat()
                                )
                            )
                        }
                    }
                }
                val fPath = ComposePath()
                val fillTint = markerColor.copy(alpha = if (isSelectedJoint) 0.24f else 0.14f)
                boxFaces.forEach { face ->
                    val p0 = corners[face[0]] ?: return@forEach
                    val p1 = corners[face[1]] ?: return@forEach
                    val p2 = corners[face[2]] ?: return@forEach
                    val p3 = corners[face[3]] ?: return@forEach
                    fPath.reset()
                    fPath.moveTo(p0.x, p0.y)
                    fPath.lineTo(p1.x, p1.y)
                    fPath.lineTo(p2.x, p2.y)
                    fPath.lineTo(p3.x, p3.y)
                    fPath.close()
                    drawPath(path = fPath, color = fillTint)
                }
                var ei = 0
                val edgeColor = markerColor.copy(alpha = if (isSelectedJoint) 0.96f else 0.80f)
                val sw = if (isSelectedJoint) selBoxStrokeW else boxStrokeW
                while (ei < boxEdges.size) {
                    val a = corners[boxEdges[ei]]
                    val b = corners[boxEdges[ei + 1]]
                    if (a != null && b != null) {
                        drawLine(color = edgeColor, start = a, end = b, strokeWidth = sw)
                    }
                    ei += 2
                }
            }

            // Draw crisp tappable joint dot/ring handle at center
            val centerPx = projectJointPt(Float3(cb.worldX, cb.worldY, cb.worldZ))
            if (centerPx != null &&
                centerPx.x in 12f..(vpW - 12f) &&
                centerPx.y in 12f..(vpH - 12f) &&
                (isSelectedJoint || drawnCenters.none { hypot(it.x - centerPx.x, it.y - centerPx.y) < 10.dp.toPx() })
            ) {
                drawnCenters += centerPx
                val outerR = if (isSelectedJoint) 11.5.dp.toPx() else 9.dp.toPx()
                val innerR = if (isSelectedJoint) 5.dp.toPx() else 4.dp.toPx()
                drawCircle(color = haloBg, radius = outerR, center = centerPx)
                drawCircle(
                    color = markerColor,
                    radius = outerR,
                    center = centerPx,
                    style = Stroke(width = outerStrokeW)
                )
                drawCircle(color = markerColor, radius = innerR, center = centerPx)
            }
        }
    }
}

@Composable
internal fun BoxScope.MarqueeSelectionOverlay(
    isMultiSelectMode: Boolean,
    startState: State<Offset?>,
    endState: State<Offset?>,
    bindings: List<PartNodeBinding>,
    liveReadoutBottomOffset: Dp,
    project: (Float3) -> Offset?,
    collectHitIndices: (Offset, Offset) -> List<Int>
) {
    if (!isMultiSelectMode) return
    val mStart = startState.value ?: return
    val mEnd = endState.value ?: return
    val previewHitIndices = remember(mStart, mEnd, bindings) {
        collectHitIndices(mStart, mEnd)
    }
    val left = min(mStart.x, mEnd.x)
    val top = min(mStart.y, mEnd.y)
    val w = (max(mStart.x, mEnd.x) - left).coerceAtLeast(2f)
    val h = (max(mStart.y, mEnd.y) - top).coerceAtLeast(2f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            color = Color(0xFF0EA5E9).copy(alpha = 0.16f),
            topLeft = Offset(left, top),
            size = ComposeSize(w, h)
        )
        drawRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(left, top),
            size = ComposeSize(w, h),
            style = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
            )
        )
        for (i in previewHitIndices.indices) {
            val b = bindings.getOrNull(previewHitIndices[i]) ?: continue
            project(Float3(b.worldX, b.worldY, b.worldZ))?.let { c ->
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = c)
                drawCircle(color = Color(0xFFFF7A00), radius = 5.5.dp.toPx(), center = c)
            }
        }
    }
    Surface(
        color = Color(0xFF0F172A).copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = liveReadoutBottomOffset)
    ) {
        Text(
            text = "Box Select: ${previewHitIndices.size} items",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
