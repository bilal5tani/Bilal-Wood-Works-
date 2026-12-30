package com.bilal.woodworks.ui.components

import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeFace
import com.bilal.woodworks.domain.calc.ViewCubeHotspot
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.calc.ViewCubeStepArrow
import com.bilal.woodworks.domain.calc.ViewCubeVec2
import com.bilal.woodworks.domain.calc.ViewCubeVec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Interactive Autodesk-style 3D ViewCube HUD synced in real-time with WoodCraftCameraManipulator.
 * Features:
 * - 6 beveled faces (TOP, BOT, FRONT, BACK, LEFT, RIGHT) + 12 edge chamfers + 8 corner caps
 * - Rotating N / E / S / W compass ring around cube base
 * - Home button (resets to default 3D view)
 * - 4 adjacent-face triangular arrows + 2 curved 90-degree roll arrows when aligned to a face
 * - Direct finger drag on the ViewCube to orbit the 3D scene smoothly
 * - Compact Ortho / Persp projection toggle pill underneath
 */
@Composable
fun ViewCubeOverlay(
    yawRad: Float,
    pitchRad: Float,
    rollRad: Float,
    isPerspectiveFov: Boolean,
    viewportTheme: ViewportTheme,
    compactMode: Boolean = false,
    onSnapPose: (ViewCubeCameraPose) -> Unit,
    onResetHome: () -> Unit,
    onOrbitDelta: (dxPx: Float, dyPx: Float) -> Unit,
    onTogglePerspectiveFov: () -> Unit,
    onSelectCameraFace: ((ViewCubeFace) -> Unit)? = null,
    onSelectProjectionMode: ((isPerspective: Boolean) -> Unit)? = null,
    showOnlyHomeButton: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hudWidth: Dp = if (compactMode) 114.dp else 132.dp
    val hudHeight: Dp = if (compactMode) 100.dp else 114.dp
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val touchSlop = viewConfig.touchSlop

    val pose = ViewCubeCameraPose(yawRad = yawRad, pitchRad = pitchRad, rollRad = rollRad)
    val alignedFace = ViewCubeMath.detectAlignedFace(pose)
    val isHome = ViewCubeMath.isHomePose(pose)

    val topLabel = stringResource(R.string.viewcube_face_top)
    val botLabel = stringResource(R.string.viewcube_face_bottom)
    val frontLabel = stringResource(R.string.viewcube_face_front)
    val backLabel = stringResource(R.string.viewcube_face_back)
    val leftLabel = stringResource(R.string.viewcube_face_left)
    val rightLabel = stringResource(R.string.viewcube_face_right)

    val faceLabels = remember(topLabel, botLabel, frontLabel, backLabel, leftLabel, rightLabel) {
        mapOf(
            ViewCubeFace.TOP to topLabel,
            ViewCubeFace.BOTTOM to botLabel,
            ViewCubeFace.FRONT to frontLabel,
            ViewCubeFace.BACK to backLabel,
            ViewCubeFace.LEFT to leftLabel,
            ViewCubeFace.RIGHT to rightLabel
        )
    }

    val isDark = viewportTheme == ViewportTheme.DARK_STUDIO
    val accentAmber = Color(0xFFE8A33D)
    val primaryBlue = MaterialTheme.colorScheme.primary
    val bezelBaseColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFFD7E0EA)
    val plateBaseColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFFFFFFFF)
    val outlineColor = if (isDark) Color(0xFF475569) else Color(0xFF64748B)
    val innerOutlineColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF94A3B8).copy(alpha = 0.7f)
    val faceTextColor = Color(0xFF1E293B)
    val ringFillColor = if (isDark) Color(0xFF0F172A).copy(alpha = 0.58f) else Color(0xFFE2E8F0).copy(alpha = 0.80f)
    val ringBorderColor = if (isDark) Color(0xFF64748B).copy(alpha = 0.55f) else Color(0xFF94A3B8).copy(alpha = 0.70f)
    val compassCardinalColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
    val northColor = Color(0xFFD97706)
    val arrowFillColor = if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.90f) else Color(0xFFE2E8F0).copy(alpha = 0.94f)
    val arrowStrokeColor = if (isDark) Color(0xFF475569) else Color(0xFF64748B)

    var pressedHotspot by remember { mutableStateOf<ViewCubeHotspot?>(null) }
    var pressedArrow by remember { mutableStateOf<ViewCubeStepArrow?>(null) }
    var pressedRollCw by remember { mutableStateOf<Boolean?>(null) }

    val curPose by rememberUpdatedState(pose)
    val curAlignedFace by rememberUpdatedState(alignedFace)
    val curOnSnapPose by rememberUpdatedState(onSnapPose)
    val curOnOrbitDelta by rememberUpdatedState(onOrbitDelta)

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val compassPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val labelMatrix = remember { Matrix() }

    if (showOnlyHomeButton) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onResetHome)
                .testTag("viewcube_home_btn")
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(34.dp)
                    .glassLiveBackdrop(
                        shape = CircleShape,
                        variant = if (isHome) GlassVariant.ACCENT_TINT else GlassVariant.OVERLAY,
                        accentColor = if (isHome) primaryBlue else null,
                        elevationOverride = 4.dp
                    )
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = stringResource(R.string.viewcube_home_desc),
                        tint = if (isHome) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        return
    }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = modifier.testTag("viewcube_hud")
    ) {
        Box(
            modifier = Modifier.size(width = hudWidth, height = hudHeight)
        ) {
            val hudPx = with(density) { hudWidth.toPx() }
            val hudHPx = with(density) { hudHeight.toPx() }
            val centerPx = ViewCubeVec2(hudPx * 0.46f, hudHPx * 0.47f)
            val cubeSizePx = hudPx * 0.40f
            val arrowHitRadiusPx = with(density) { (if (compactMode) 13.5.dp else 15.dp).toPx() }
            val arrowOffsetPx = cubeSizePx * 0.72f
            val rollRadiusPx = cubeSizePx * 0.80f
            // Symmetrical CCW (-135 deg, upper-left) and CW (-45 deg, upper-right) roll arrows with wide clearance from step arrows and Home button
            val rollCcwAngle = (-135.0 * PI / 180.0).toFloat()
            val rollCwAngle = (-45.0 * PI / 180.0).toFloat()
            val rollCcwCenter = ViewCubeVec2(
                centerPx.x + rollRadiusPx * cos(rollCcwAngle),
                centerPx.y + rollRadiusPx * sin(rollCcwAngle)
            )
            val rollCwCenter = ViewCubeVec2(
                centerPx.x + rollRadiusPx * cos(rollCwAngle),
                centerPx.y + rollRadiusPx * sin(rollCwAngle)
            )
            val stepArrowCenters = mapOf(
                ViewCubeStepArrow.UP to ViewCubeVec2(centerPx.x, centerPx.y - arrowOffsetPx),
                ViewCubeStepArrow.DOWN to ViewCubeVec2(centerPx.x, centerPx.y + arrowOffsetPx),
                ViewCubeStepArrow.LEFT to ViewCubeVec2(centerPx.x - arrowOffsetPx, centerPx.y),
                ViewCubeStepArrow.RIGHT to ViewCubeVec2(centerPx.x + arrowOffsetPx, centerPx.y)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("viewcube_canvas")
                    .pointerInput(hudPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val startPos = down.position
                            var prevPos = startPos
                            var isDragging = false

                            // Show press highlight on touch down if over interactive element
                            val downVec = ViewCubeVec2(startPos.x, startPos.y)
                            if (curAlignedFace != null) {
                                when {
                                    ViewCubeMath.hitDistancePx(downVec, rollCcwCenter) <= arrowHitRadiusPx ->
                                        pressedRollCw = false
                                    ViewCubeMath.hitDistancePx(downVec, rollCwCenter) <= arrowHitRadiusPx ->
                                        pressedRollCw = true
                                    else -> {
                                        val hitArrow = stepArrowCenters.entries.firstOrNull {
                                            ViewCubeMath.hitDistancePx(downVec, it.value) <= arrowHitRadiusPx
                                        }?.key
                                        if (hitArrow != null) {
                                            pressedArrow = hitArrow
                                        } else {
                                            pressedHotspot = ViewCubeMath.hitTestHotspot(
                                                downVec,
                                                curPose,
                                                centerPx,
                                                cubeSizePx
                                            )
                                        }
                                    }
                                }
                            } else {
                                pressedHotspot = ViewCubeMath.hitTestHotspot(
                                    downVec,
                                    curPose,
                                    centerPx,
                                    cubeSizePx
                                )
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change == null) break

                                if (!change.pressed) {
                                    change.consume()
                                    if (!isDragging) {
                                        val tapPos = ViewCubeVec2(change.position.x, change.position.y)
                                        val aligned = curAlignedFace
                                        var handled = false
                                        if (aligned != null) {
                                            when {
                                                ViewCubeMath.hitDistancePx(tapPos, rollCcwCenter) <= arrowHitRadiusPx -> {
                                                    curOnSnapPose(ViewCubeMath.rollOrtho90(curPose, clockwise = false))
                                                    handled = true
                                                }
                                                ViewCubeMath.hitDistancePx(tapPos, rollCwCenter) <= arrowHitRadiusPx -> {
                                                    curOnSnapPose(ViewCubeMath.rollOrtho90(curPose, clockwise = true))
                                                    handled = true
                                                }
                                                else -> {
                                                    val hitArrow = stepArrowCenters.entries.firstOrNull {
                                                        ViewCubeMath.hitDistancePx(tapPos, it.value) <= arrowHitRadiusPx
                                                    }?.key
                                                    if (hitArrow != null) {
                                                        curOnSnapPose(ViewCubeMath.stepAdjacentFace(curPose, hitArrow))
                                                        handled = true
                                                    }
                                                }
                                            }
                                        }
                                        if (!handled) {
                                            val hotspot = ViewCubeMath.hitTestHotspot(
                                                tapPos,
                                                curPose,
                                                centerPx,
                                                cubeSizePx
                                            )
                                            if (hotspot != null) {
                                                curOnSnapPose(ViewCubeMath.poseForHotspot(hotspot))
                                            }
                                        }
                                    }
                                    pressedHotspot = null
                                    pressedArrow = null
                                    pressedRollCw = null
                                    break
                                }

                                val dx = change.position.x - prevPos.x
                                val dy = change.position.y - prevPos.y
                                val totalDist = hypot(change.position.x - startPos.x, change.position.y - startPos.y)
                                if (!isDragging && totalDist > touchSlop) {
                                    isDragging = true
                                    pressedHotspot = null
                                    pressedArrow = null
                                    pressedRollCw = null
                                }
                                if (isDragging) {
                                    change.consume()
                                    curOnOrbitDelta(dx * 1.35f, dy * 1.35f)
                                } else {
                                    change.consume()
                                }
                                prevPos = change.position
                            }
                        }
                    }
            ) {
                val basis = ViewCubeMath.computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
                val scalePx = cubeSizePx * 0.72f

                // 1. Projected Compass Ring (N / E / S / W) at base of cube
                val ringOuterR = 0.96f
                val ringInnerR = 0.74f
                val yRing = -0.53f
                val ringSegs = 36
                val outerPts = ArrayList<Offset>(ringSegs)
                val innerPts = ArrayList<Offset>(ringSegs)
                for (i in 0 until ringSegs) {
                    val a = (i.toFloat() / ringSegs) * (2.0 * PI).toFloat()
                    val ca = cos(a)
                    val sa = sin(a)
                    val (po, _) = ViewCubeMath.projectPoint(
                        ViewCubeVec3(ringOuterR * ca, yRing, ringOuterR * sa),
                        basis,
                        centerPx,
                        scalePx
                    )
                    val (piPt, _) = ViewCubeMath.projectPoint(
                        ViewCubeVec3(ringInnerR * ca, yRing, ringInnerR * sa),
                        basis,
                        centerPx,
                        scalePx
                    )
                    outerPts.add(Offset(po.x, po.y))
                    innerPts.add(Offset(piPt.x, piPt.y))
                }
                val ringBandPath = Path().apply {
                    outerPts.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                    // Reverse inner winding for even-odd ring band fill
                    for (idx in innerPts.lastIndex downTo 0) {
                        val pt = innerPts[idx]
                        if (idx == innerPts.lastIndex) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(path = ringBandPath, color = ringFillColor, style = Fill)
                val outerOutline = Path().apply {
                    outerPts.forEachIndexed { idx, pt -> if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
                    close()
                }
                val innerOutline = Path().apply {
                    innerPts.forEachIndexed { idx, pt -> if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
                    close()
                }
                drawPath(path = outerOutline, color = ringBorderColor, style = Stroke(width = 1.dp.toPx()))
                drawPath(path = innerOutline, color = ringBorderColor.copy(alpha = 0.7f), style = Stroke(width = 0.8.dp.toPx()))

                // Cardinal labels N / E / S / W around compass ring
                val compassPoints = ViewCubeMath.projectCompassPoints(
                    pose = pose,
                    centerPx = centerPx,
                    ringRadius3D = 0.85f,
                    cubeSizePx = cubeSizePx
                )
                compassPaint.textSize = (cubeSizePx * 0.165f).coerceAtLeast(10f)
                val compassYOffset = -(compassPaint.ascent() + compassPaint.descent()) * 0.5f
                drawIntoCanvas { canvas ->
                    compassPoints.forEach { cp ->
                        compassPaint.color = if (cp.label == "N") northColor.toArgb() else compassCardinalColor.toArgb()
                        canvas.nativeCanvas.drawText(
                            cp.label,
                            cp.posPx.x,
                            cp.posPx.y + compassYOffset,
                            compassPaint
                        )
                    }
                }

                // 2. Visible Bevelled Cube Faces (painter-sorted far -> near)
                val projectedFaces = ViewCubeMath.projectVisibleFaces(pose, centerPx, cubeSizePx)
                val activeHoverFace = pressedHotspot?.matchedFace()
                val textHalfPx = cubeSizePx * 0.24f
                textPaint.textSize = (cubeSizePx * 0.165f).coerceAtLeast(10f)
                val textBaselineOffset = -(textPaint.ascent() + textPaint.descent()) * 0.5f

                projectedFaces.forEach { pf ->
                    val shade = (0.82f + 0.18f * pf.facingCos).coerceIn(0.75f, 1.0f)
                    val isFaceAligned = pf.face == alignedFace
                    val isFacePressed = pressedHotspot?.isFace == true && activeHoverFace == pf.face

                    val bezelFill = Color(
                        red = (bezelBaseColor.red * shade).coerceIn(0f, 1f),
                        green = (bezelBaseColor.green * shade).coerceIn(0f, 1f),
                        blue = (bezelBaseColor.blue * shade).coerceIn(0f, 1f),
                        alpha = 0.96f
                    )
                    val innerFill = when {
                        isFacePressed -> accentAmber.copy(alpha = 0.35f)
                        isFaceAligned -> Color(
                            red = (plateBaseColor.red * 0.95f).coerceIn(0f, 1f),
                            green = (plateBaseColor.green * 0.97f).coerceIn(0f, 1f),
                            blue = 1f,
                            alpha = 0.98f
                        )
                        else -> Color(
                            red = (plateBaseColor.red * (0.90f + 0.10f * pf.facingCos)).coerceIn(0f, 1f),
                            green = (plateBaseColor.green * (0.90f + 0.10f * pf.facingCos)).coerceIn(0f, 1f),
                            blue = (plateBaseColor.blue * (0.92f + 0.08f * pf.facingCos)).coerceIn(0f, 1f),
                            alpha = 0.96f
                        )
                    }

                    val outerPath = Path().apply {
                        pf.cornersPx.forEachIndexed { i, v ->
                            if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
                        }
                        close()
                    }
                    val innerPath = Path().apply {
                        pf.innerCornersPx.forEachIndexed { i, v ->
                            if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
                        }
                        close()
                    }

                    drawPath(path = outerPath, color = bezelFill, style = Fill)
                    drawPath(path = innerPath, color = innerFill, style = Fill)
                    drawPath(
                        path = innerPath,
                        color = when {
                            isFacePressed -> accentAmber
                            isFaceAligned -> accentAmber.copy(alpha = 0.95f)
                            else -> innerOutlineColor
                        },
                        style = Stroke(width = if (isFaceAligned || isFacePressed) 1.5.dp.toPx() else 0.75.dp.toPx())
                    )
                    drawPath(
                        path = outerPath,
                        color = outlineColor,
                        style = Stroke(width = 1.05.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // Project face label cleanly onto face plane
                    val labelAlpha = ((pf.facingCos - 0.10f) / 0.25f).coerceIn(0f, 1f)
                    if (labelAlpha > 0.02f) {
                        val uVecX = pf.uTipPx.x - pf.centerPx.x
                        val uVecY = pf.uTipPx.y - pf.centerPx.y
                        val vVecX = pf.vTipPx.x - pf.centerPx.x
                        val vVecY = pf.vTipPx.y - pf.centerPx.y
                        val mScale = 0.80f / textHalfPx
                        labelMatrix.setValues(
                            floatArrayOf(
                                uVecX * mScale, vVecX * mScale, pf.centerPx.x,
                                uVecY * mScale, vVecY * mScale, pf.centerPx.y,
                                0f, 0f, 1f
                            )
                        )
                        textPaint.color = faceTextColor.copy(alpha = labelAlpha).toArgb()
                        val faceText = faceLabels[pf.face] ?: pf.face.name
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.save()
                            canvas.nativeCanvas.concat(labelMatrix)
                            canvas.nativeCanvas.drawText(faceText, 0f, textBaselineOffset, textPaint)
                            canvas.nativeCanvas.restore()
                        }
                    }
                }

                // Subtle corner hotspot highlight / chamfer cues on front-facing 3D corners
                val visibleCorners = listOf(-1, 1).flatMap { sx ->
                    listOf(-1, 1).flatMap { sy ->
                        listOf(-1, 1).mapNotNull { sz ->
                            val cVec = ViewCubeVec3(sx * 0.5f, sy * 0.5f, sz * 0.5f)
                            val dotEye = cVec.normalized().dot(basis.forwardToEye)
                            if (dotEye > 0.22f) {
                                val (cPt, _) = ViewCubeMath.projectPoint(cVec, basis, centerPx, scalePx)
                                Triple(ViewCubeHotspot(sx, sy, sz), cPt, dotEye)
                            } else null
                        }
                    }
                }
                visibleCorners.forEach { (hotspot, cPt, dotEye) ->
                    val isCornerPressed = pressedHotspot == hotspot
                    if (isCornerPressed) {
                        drawCircle(
                            color = accentAmber.copy(alpha = 0.85f),
                            radius = 5.5.dp.toPx(),
                            center = Offset(cPt.x, cPt.y)
                        )
                    } else if (alignedFace == null && dotEye > 0.65f) {
                        drawCircle(
                            color = plateBaseColor.copy(alpha = 0.90f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(cPt.x, cPt.y)
                        )
                        drawCircle(
                            color = outlineColor.copy(alpha = 0.65f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(cPt.x, cPt.y),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }

                // If an edge chamfer hotspot is actively pressed, highlight edge midpoint
                pressedHotspot?.takeIf { it.isEdge }?.let { edgeSpot ->
                    val edgePt3 = ViewCubeVec3(edgeSpot.hx * 0.5f, edgeSpot.hy * 0.5f, edgeSpot.hz * 0.5f)
                    val (ep, _) = ViewCubeMath.projectPoint(edgePt3, basis, centerPx, scalePx)
                    drawCircle(
                        color = accentAmber.copy(alpha = 0.85f),
                        radius = 5.dp.toPx(),
                        center = Offset(ep.x, ep.y)
                    )
                }

                // 3. Orthographic Step Arrows & 90-degree Curved Roll Arrows
                if (alignedFace != null) {
                    val triDepth = 5.5.dp.toPx()
                    val triHalfBase = 5.dp.toPx()
                    stepArrowCenters.forEach { (arrow, c) ->
                        val isPressed = pressedArrow == arrow
                        val (dirX, dirY) = when (arrow) {
                            ViewCubeStepArrow.UP -> 0f to -1f
                            ViewCubeStepArrow.DOWN -> 0f to 1f
                            ViewCubeStepArrow.LEFT -> -1f to 0f
                            ViewCubeStepArrow.RIGHT -> 1f to 0f
                        }
                        val perpX = -dirY
                        val perpY = dirX
                        val tipX = c.x + dirX * triDepth * 0.55f
                        val tipY = c.y + dirY * triDepth * 0.55f
                        val baseCenterX = c.x - dirX * triDepth * 0.45f
                        val baseCenterY = c.y - dirY * triDepth * 0.45f

                        val triPath = Path().apply {
                            moveTo(tipX, tipY)
                            lineTo(baseCenterX + perpX * triHalfBase, baseCenterY + perpY * triHalfBase)
                            lineTo(baseCenterX - perpX * triHalfBase, baseCenterY - perpY * triHalfBase)
                            close()
                        }
                        drawPath(
                            path = triPath,
                            color = if (isPressed) accentAmber else arrowFillColor,
                            style = Fill
                        )
                        drawPath(
                            path = triPath,
                            color = if (isPressed) accentAmber else arrowStrokeColor,
                            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }

                    // Draw CCW and CW curved roll arrows along upper-right arc
                    fun drawCurvedRollArrow(isCw: Boolean, arcCenterAngleRad: Float) {
                        val isPressed = pressedRollCw == isCw
                        val arcColor = if (isPressed) accentAmber else arrowFillColor
                        val arcStroke = if (isPressed) accentAmber else arrowStrokeColor
                        val sweep = 0.34f
                        val startA = arcCenterAngleRad - sweep * 0.5f
                        val endA = arcCenterAngleRad + sweep * 0.5f
                        val steps = 8
                        val arcPath = Path().apply {
                            for (i in 0..steps) {
                                val a = startA + (endA - startA) * (i.toFloat() / steps)
                                val ax = centerPx.x + rollRadiusPx * cos(a)
                                val ay = centerPx.y + rollRadiusPx * sin(a)
                                if (i == 0) moveTo(ax, ay) else lineTo(ax, ay)
                            }
                        }
                        drawPath(
                            path = arcPath,
                            color = arcStroke,
                            style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = arcPath,
                            color = arcColor,
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Arrowhead at CCW end (startA) or CW end (endA)
                        val tipAngle = if (isCw) endA else startA
                        val tangentSign = if (isCw) 1f else -1f
                        val tx = -sin(tipAngle) * tangentSign
                        val ty = cos(tipAngle) * tangentSign
                        val nx = cos(tipAngle)
                        val ny = sin(tipAngle)
                        val baseAx = centerPx.x + rollRadiusPx * cos(tipAngle)
                        val baseAy = centerPx.y + rollRadiusPx * sin(tipAngle)
                        val headLen = 4.8.dp.toPx()
                        val headHalf = 3.6.dp.toPx()
                        val headPath = Path().apply {
                            moveTo(baseAx + tx * headLen, baseAy + ty * headLen)
                            lineTo(baseAx - tx * 1.2f + nx * headHalf, baseAy - ty * 1.2f + ny * headHalf)
                            lineTo(baseAx - tx * 1.2f - nx * headHalf, baseAy - ty * 1.2f - ny * headHalf)
                            close()
                        }
                        drawPath(path = headPath, color = arcColor, style = Fill)
                        drawPath(path = headPath, color = arcStroke, style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round))
                    }

                    drawCurvedRollArrow(isCw = false, arcCenterAngleRad = rollCcwAngle)
                    drawCurvedRollArrow(isCw = true, arcCenterAngleRad = rollCwAngle)
                }
            }

            // 4. Top-right Home icon button (visual flush at top, full 48dp touch area via requiredSize)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredSize(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onResetHome)
                        .testTag("viewcube_home_btn")
                ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = null,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(26.dp)
                        .glassLiveBackdrop(
                            shape = CircleShape,
                            variant = if (isHome) GlassVariant.ACCENT_TINT else GlassVariant.OVERLAY,
                            accentColor = if (isHome) primaryBlue else null,
                            elevationOverride = 4.dp
                        )
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = stringResource(R.string.viewcube_home_desc),
                            tint = if (isHome) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            }
        }

        // 5. 3ds Max-style Active View pill + DropdownMenu (Persp, 3D Ortho, Home, Top, Bottom, Front, Back, Left, Right)
        var showViewMenu by remember { mutableStateOf(false) }
        val activeViewLabel = when (alignedFace) {
            ViewCubeFace.TOP -> stringResource(R.string.view_menu_top)
            ViewCubeFace.BOTTOM -> stringResource(R.string.view_menu_bottom)
            ViewCubeFace.FRONT -> stringResource(R.string.view_menu_front)
            ViewCubeFace.BACK -> stringResource(R.string.view_menu_back)
            ViewCubeFace.LEFT -> stringResource(R.string.view_menu_left)
            ViewCubeFace.RIGHT -> stringResource(R.string.view_menu_right)
            null -> if (isPerspectiveFov) {
                stringResource(R.string.viewcube_mode_persp)
            } else {
                stringResource(R.string.viewcube_mode_ortho)
            }
        }
        val pillHighlighted = isPerspectiveFov || alignedFace != null

        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier
                .padding(end = 2.dp)
                .offset(y = if (compactMode) (-12).dp else (-14).dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.height(22.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredSize(width = 78.dp, height = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showViewMenu = true }
                        .testTag("viewcube_fov_toggle")
                ) {
                    val viewPillShape = RoundedCornerShape(8.dp)
                    Surface(
                        shape = viewPillShape,
                        color = Color.Transparent,
                        border = null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.glassLiveBackdrop(
                            shape = viewPillShape,
                            variant = GlassVariant.OVERLAY,
                            accentColor = if (pillHighlighted) primaryBlue else null,
                            elevationOverride = 4.dp
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = activeViewLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = if (pillHighlighted) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.tooltip_camera_views),
                                tint = if (pillHighlighted) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = showViewMenu,
                onDismissRequest = { showViewMenu = false },
                containerColor = LocalGlassStyle.current.dropdownColor,
                modifier = Modifier.testTag("viewcube_camera_menu")
            ) {
                Text(
                    text = stringResource(R.string.view_menu_projection),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.view_menu_perspective),
                            fontWeight = if (isPerspectiveFov && alignedFace == null) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isPerspectiveFov && alignedFace == null) Icons.Default.Check else Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = if (isPerspectiveFov && alignedFace == null) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showViewMenu = false
                        if (onSelectProjectionMode != null) {
                            onSelectProjectionMode(true)
                        } else if (!isPerspectiveFov) {
                            onTogglePerspectiveFov()
                        }
                    },
                    modifier = Modifier.testTag("view_menu_item_persp")
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.view_menu_ortho_3d),
                            fontWeight = if (!isPerspectiveFov && alignedFace == null) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (!isPerspectiveFov && alignedFace == null) Icons.Default.Check else Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = if (!isPerspectiveFov && alignedFace == null) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showViewMenu = false
                        if (onSelectProjectionMode != null) {
                            onSelectProjectionMode(false)
                        } else if (isPerspectiveFov) {
                            onTogglePerspectiveFov()
                        }
                    },
                    modifier = Modifier.testTag("view_menu_item_ortho")
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.view_menu_home_iso)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            tint = if (isHome) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showViewMenu = false
                        onResetHome()
                    },
                    modifier = Modifier.testTag("view_menu_item_home")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.view_menu_standard_views),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                val standardFaces = listOf(
                    Triple(ViewCubeFace.TOP, R.string.view_menu_top, "view_menu_item_top"),
                    Triple(ViewCubeFace.BOTTOM, R.string.view_menu_bottom, "view_menu_item_bottom"),
                    Triple(ViewCubeFace.FRONT, R.string.view_menu_front, "view_menu_item_front"),
                    Triple(ViewCubeFace.BACK, R.string.view_menu_back, "view_menu_item_back"),
                    Triple(ViewCubeFace.LEFT, R.string.view_menu_left, "view_menu_item_left"),
                    Triple(ViewCubeFace.RIGHT, R.string.view_menu_right, "view_menu_item_right")
                )
                standardFaces.forEach { (face, labelRes, tag) ->
                    val isCurrent = alignedFace == face
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(labelRes),
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) primaryBlue else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        leadingIcon = if (isCurrent) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = primaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            showViewMenu = false
                            if (onSelectCameraFace != null) {
                                onSelectCameraFace(face)
                            } else {
                                onSnapPose(ViewCubeMath.poseForFace(face))
                            }
                        },
                        modifier = Modifier.testTag(tag)
                    )
                }
            }
        }
    }
}
