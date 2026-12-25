package com.bilal.woodworks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointType

/**
 * Pure Jetpack Compose Canvas icon representing each of the 33 woodworking joints
 * geometrically without bundled raster/vector drawable files.
 * Uses the joint group's accent color for clear visual grouping.
 */
@Composable
fun JointCanvasIcon(
    jointType: JointType,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tintOverride: Color? = null
) {
    val accent = tintOverride ?: Color(jointType.group.colorHex)
    val softFill = accent.copy(alpha = 0.22f)
    val surfaceLine = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val spec = jointType.spec

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "${spec.displayLabel} icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = (minOf(w, h) * 0.08f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = s, cap = StrokeCap.Round)

        when (jointType) {
            JointType.BUTT -> {
                drawRect(softFill, Offset(w * 0.12f, h * 0.22f), Size(w * 0.28f, h * 0.56f))
                drawRect(surfaceLine, Offset(w * 0.12f, h * 0.22f), Size(w * 0.28f, h * 0.56f), style = stroke)
                drawRect(accent.copy(alpha = 0.35f), Offset(w * 0.42f, h * 0.36f), Size(w * 0.46f, h * 0.28f))
                drawRect(accent, Offset(w * 0.42f, h * 0.36f), Size(w * 0.46f, h * 0.28f), style = stroke)
            }

            JointType.RABBET -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.18f)
                    lineTo(w * 0.48f, h * 0.18f)
                    lineTo(w * 0.48f, h * 0.46f)
                    lineTo(w * 0.30f, h * 0.46f)
                    lineTo(w * 0.30f, h * 0.82f)
                    lineTo(w * 0.12f, h * 0.82f)
                    close()
                }
                drawPath(p, softFill)
                drawPath(p, surfaceLine, style = stroke)
                drawRect(accent.copy(alpha = 0.5f), Offset(w * 0.32f, h * 0.48f), Size(w * 0.56f, h * 0.32f))
                drawRect(accent, Offset(w * 0.32f, h * 0.48f), Size(w * 0.56f, h * 0.32f), style = stroke)
            }

            JointType.DADO_HOUSING, JointType.GROOVE, JointType.SPLINE -> {
                drawRect(softFill, Offset(w * 0.14f, h * 0.16f), Size(w * 0.30f, h * 0.68f))
                drawRect(surfaceLine, Offset(w * 0.14f, h * 0.16f), Size(w * 0.30f, h * 0.68f), style = stroke)
                drawRect(accent.copy(alpha = 0.6f), Offset(w * 0.30f, h * 0.38f), Size(w * 0.58f, h * 0.24f))
                drawRect(accent, Offset(w * 0.30f, h * 0.38f), Size(w * 0.58f, h * 0.24f), style = stroke)
                if (jointType == JointType.GROOVE || jointType == JointType.SPLINE) {
                    drawLine(accent, Offset(w * 0.28f, h * 0.18f), Offset(w * 0.28f, h * 0.82f), strokeWidth = s * 0.9f)
                }
            }

            JointType.TONGUE_AND_GROOVE -> {
                // Left board with groove
                val left = Path().apply {
                    moveTo(w * 0.10f, h * 0.25f)
                    lineTo(w * 0.48f, h * 0.25f)
                    lineTo(w * 0.48f, h * 0.40f)
                    lineTo(w * 0.34f, h * 0.40f)
                    lineTo(w * 0.34f, h * 0.60f)
                    lineTo(w * 0.48f, h * 0.60f)
                    lineTo(w * 0.48f, h * 0.75f)
                    lineTo(w * 0.10f, h * 0.75f)
                    close()
                }
                drawPath(left, softFill)
                drawPath(left, surfaceLine, style = stroke)
                // Right board with tongue
                val right = Path().apply {
                    moveTo(w * 0.52f, h * 0.25f)
                    lineTo(w * 0.90f, h * 0.25f)
                    lineTo(w * 0.90f, h * 0.75f)
                    lineTo(w * 0.52f, h * 0.75f)
                    lineTo(w * 0.52f, h * 0.60f)
                    lineTo(w * 0.38f, h * 0.60f)
                    lineTo(w * 0.38f, h * 0.40f)
                    lineTo(w * 0.52f, h * 0.40f)
                    close()
                }
                drawPath(right, accent.copy(alpha = 0.45f))
                drawPath(right, accent, style = stroke)
            }

            JointType.HALF_LAP, JointType.CROSS_LAP -> {
                if (jointType == JointType.CROSS_LAP) {
                    drawRect(softFill, Offset(w * 0.38f, h * 0.10f), Size(w * 0.24f, h * 0.80f))
                    drawRect(surfaceLine, Offset(w * 0.38f, h * 0.10f), Size(w * 0.24f, h * 0.80f), style = stroke)
                    drawRect(accent.copy(alpha = 0.45f), Offset(w * 0.10f, h * 0.38f), Size(w * 0.80f, h * 0.24f))
                    drawRect(accent, Offset(w * 0.10f, h * 0.38f), Size(w * 0.80f, h * 0.24f), style = stroke)
                } else {
                    drawRect(softFill, Offset(w * 0.14f, h * 0.28f), Size(w * 0.50f, h * 0.24f))
                    drawRect(surfaceLine, Offset(w * 0.14f, h * 0.28f), Size(w * 0.50f, h * 0.24f), style = stroke)
                    drawRect(accent.copy(alpha = 0.5f), Offset(w * 0.36f, h * 0.50f), Size(w * 0.50f, h * 0.24f))
                    drawRect(accent, Offset(w * 0.36f, h * 0.50f), Size(w * 0.50f, h * 0.24f), style = stroke)
                }
            }

            JointType.MITER, JointType.SPLINE_MITER -> {
                val p1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.84f)
                    lineTo(w * 0.14f, h * 0.16f)
                    lineTo(w * 0.44f, h * 0.46f)
                    lineTo(w * 0.44f, h * 0.84f)
                    close()
                }
                val p2 = Path().apply {
                    moveTo(w * 0.18f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.44f)
                    lineTo(w * 0.48f, h * 0.44f)
                    close()
                }
                drawPath(p1, softFill)
                drawPath(p1, surfaceLine, style = stroke)
                drawPath(p2, accent.copy(alpha = 0.42f))
                drawPath(p2, accent, style = stroke)
                if (jointType == JointType.SPLINE_MITER) {
                    drawLine(accent, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.36f, h * 0.36f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
                }
            }

            JointType.FINGER_BOX -> {
                val teeth = 5
                val th = h * 0.72f / teeth
                for (i in 0 until teeth) {
                    val y = h * 0.14f + i * th
                    val isEven = i % 2 == 0
                    drawRect(
                        color = if (isEven) accent.copy(alpha = 0.6f) else softFill,
                        topLeft = Offset(if (isEven) w * 0.14f else w * 0.36f, y),
                        size = Size(w * 0.50f, th * 0.92f)
                    )
                    drawRect(
                        color = if (isEven) accent else surfaceLine,
                        topLeft = Offset(if (isEven) w * 0.14f else w * 0.36f, y),
                        size = Size(w * 0.50f, th * 0.92f),
                        style = Stroke(width = s * 0.7f)
                    )
                }
            }

            JointType.THROUGH_DOVETAIL, JointType.HALF_BLIND_DOVETAIL, JointType.SLIDING_DOVETAIL -> {
                val tail = Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.58f, h * 0.20f)
                    lineTo(w * 0.58f, h * 0.80f)
                    lineTo(w * 0.22f, h * 0.68f)
                    close()
                }
                drawRect(softFill, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f))
                drawPath(tail, accent.copy(alpha = 0.68f))
                drawPath(tail, accent, style = stroke)
                if (jointType == JointType.HALF_BLIND_DOVETAIL) {
                    drawRect(surfaceLine, Offset(w * 0.58f, h * 0.14f), Size(w * 0.28f, h * 0.72f), style = stroke)
                } else {
                    drawRect(surfaceLine, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), style = stroke)
                }
            }

            JointType.MORTISE_TENON,
            JointType.THROUGH_TENON,
            JointType.HAUNCHED_TENON,
            JointType.LOOSE_TENON,
            JointType.WEDGED_TENON,
            JointType.STUB_TENON -> {
                // Vertical stile/leg
                drawRect(softFill, Offset(w * 0.14f, h * 0.12f), Size(w * 0.32f, h * 0.76f))
                drawRect(surfaceLine, Offset(w * 0.14f, h * 0.12f), Size(w * 0.32f, h * 0.76f), style = stroke)
                // Horizontal rail
                drawRect(softFill, Offset(w * 0.46f, h * 0.28f), Size(w * 0.42f, h * 0.44f))
                drawRect(surfaceLine, Offset(w * 0.46f, h * 0.28f), Size(w * 0.42f, h * 0.44f), style = stroke)
                val tenonLeft = when (jointType) {
                    JointType.THROUGH_TENON, JointType.WEDGED_TENON -> w * 0.06f
                    JointType.STUB_TENON -> w * 0.30f
                    JointType.LOOSE_TENON -> w * 0.24f
                    else -> w * 0.20f
                }
                val tenonRight = if (jointType == JointType.LOOSE_TENON) w * 0.66f else w * 0.46f
                drawRect(accent.copy(alpha = 0.70f), Offset(tenonLeft, h * 0.40f), Size(tenonRight - tenonLeft, h * 0.20f))
                drawRect(accent, Offset(tenonLeft, h * 0.40f), Size(tenonRight - tenonLeft, h * 0.20f), style = stroke)
                if (jointType == JointType.HAUNCHED_TENON) {
                    drawRect(accent, Offset(w * 0.34f, h * 0.28f), Size(w * 0.12f, h * 0.12f))
                }
                if (jointType == JointType.WEDGED_TENON) {
                    drawLine(Color(0xFFFFD54F), Offset(w * 0.08f, h * 0.44f), Offset(w * 0.22f, h * 0.46f), strokeWidth = s * 0.9f)
                    drawLine(Color(0xFFFFD54F), Offset(w * 0.08f, h * 0.56f), Offset(w * 0.22f, h * 0.54f), strokeWidth = s * 0.9f)
                }
            }

            JointType.BRIDLE -> {
                drawRect(accent.copy(alpha = 0.4f), Offset(w * 0.14f, h * 0.14f), Size(w * 0.28f, h * 0.72f))
                drawRect(surfaceLine, Offset(w * 0.14f, h * 0.14f), Size(w * 0.28f, h * 0.72f), style = stroke)
                drawRect(softFill, Offset(w * 0.14f, h * 0.32f), Size(w * 0.72f, h * 0.36f))
                drawRect(accent, Offset(w * 0.14f, h * 0.42f), Size(w * 0.72f, h * 0.16f))
            }

            JointType.DOWEL -> {
                drawRect(softFill, Offset(w * 0.12f, h * 0.20f), Size(w * 0.32f, h * 0.60f))
                drawRect(surfaceLine, Offset(w * 0.12f, h * 0.20f), Size(w * 0.32f, h * 0.60f), style = stroke)
                drawRect(softFill, Offset(w * 0.46f, h * 0.20f), Size(w * 0.42f, h * 0.60f))
                drawRect(surfaceLine, Offset(w * 0.46f, h * 0.20f), Size(w * 0.42f, h * 0.60f), style = stroke)
                drawRoundRect(accent, Offset(w * 0.28f, h * 0.30f), Size(w * 0.34f, h * 0.12f), CornerRadius(6f, 6f))
                drawRoundRect(accent, Offset(w * 0.28f, h * 0.58f), Size(w * 0.34f, h * 0.12f), CornerRadius(6f, 6f))
            }

            JointType.BISCUIT -> {
                drawRect(softFill, Offset(w * 0.12f, h * 0.22f), Size(w * 0.34f, h * 0.56f))
                drawRect(softFill, Offset(w * 0.48f, h * 0.22f), Size(w * 0.40f, h * 0.56f))
                drawOval(accent, Offset(w * 0.28f, h * 0.32f), Size(w * 0.38f, h * 0.36f))
                drawLine(surfaceLine, Offset(w * 0.47f, h * 0.18f), Offset(w * 0.47f, h * 0.82f), strokeWidth = s)
            }

            JointType.POCKET_HOLE, JointType.SCREW_AND_GLUE, JointType.CONFIRMAT_SCREW, JointType.NAIL_AND_GLUE -> {
                drawRect(softFill, Offset(w * 0.14f, h * 0.16f), Size(w * 0.28f, h * 0.68f))
                drawRect(surfaceLine, Offset(w * 0.14f, h * 0.16f), Size(w * 0.28f, h * 0.68f), style = stroke)
                drawRect(softFill, Offset(w * 0.44f, h * 0.36f), Size(w * 0.44f, h * 0.28f))
                drawRect(surfaceLine, Offset(w * 0.44f, h * 0.36f), Size(w * 0.44f, h * 0.28f), style = stroke)
                when (jointType) {
                    JointType.POCKET_HOLE -> {
                        drawLine(accent, Offset(w * 0.66f, h * 0.36f), Offset(w * 0.26f, h * 0.62f), strokeWidth = s * 1.35f, cap = StrokeCap.Round)
                    }
                    JointType.NAIL_AND_GLUE -> {
                        drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = s * 1.2f, cap = StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.12f, h * 0.42f), Offset(w * 0.12f, h * 0.58f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
                    }
                    else -> {
                        // Screw + Confirmat with clear stepped head
                        drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.74f, h * 0.50f), strokeWidth = s * 1.3f, cap = StrokeCap.Round)
                        drawCircle(accent, radius = s * 1.5f, center = Offset(w * 0.14f, h * 0.50f))
                    }
                }
            }

            JointType.CAM_LOCK -> {
                drawRect(softFill, Offset(w * 0.12f, h * 0.18f), Size(w * 0.26f, h * 0.64f))
                drawRect(surfaceLine, Offset(w * 0.12f, h * 0.18f), Size(w * 0.26f, h * 0.64f), style = stroke)
                drawRect(softFill, Offset(w * 0.40f, h * 0.36f), Size(w * 0.48f, h * 0.28f))
                drawRect(surfaceLine, Offset(w * 0.40f, h * 0.36f), Size(w * 0.48f, h * 0.28f), style = stroke)
                drawCircle(accent, radius = w * 0.11f, center = Offset(w * 0.64f, h * 0.50f))
                drawLine(accent, Offset(w * 0.26f, h * 0.50f), Offset(w * 0.56f, h * 0.50f), strokeWidth = s * 1.3f)
            }

            JointType.SCREW_AND_PLUG -> {
                drawRect(softFill, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f))
                drawRect(surfaceLine, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), style = stroke)
                drawCircle(accent.copy(alpha = 0.65f), radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(accent, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            }

            JointType.SCARF -> {
                val p1 = Path().apply {
                    moveTo(w * 0.08f, h * 0.34f)
                    lineTo(w * 0.64f, h * 0.34f)
                    lineTo(w * 0.36f, h * 0.66f)
                    lineTo(w * 0.08f, h * 0.66f)
                    close()
                }
                val p2 = Path().apply {
                    moveTo(w * 0.68f, h * 0.34f)
                    lineTo(w * 0.92f, h * 0.34f)
                    lineTo(w * 0.92f, h * 0.66f)
                    lineTo(w * 0.40f, h * 0.66f)
                    close()
                }
                drawPath(p1, softFill)
                drawPath(p1, surfaceLine, style = stroke)
                drawPath(p2, accent.copy(alpha = 0.5f))
                drawPath(p2, accent, style = stroke)
            }

            JointType.L_BRACKET -> {
                drawRect(softFill, Offset(w * 0.14f, h * 0.16f), Size(w * 0.22f, h * 0.68f))
                drawRect(softFill, Offset(w * 0.36f, h * 0.62f), Size(w * 0.50f, h * 0.22f))
                val bracket = Path().apply {
                    moveTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.46f, h * 0.24f)
                    lineTo(w * 0.46f, h * 0.52f)
                    lineTo(w * 0.78f, h * 0.52f)
                    lineTo(w * 0.78f, h * 0.60f)
                    lineTo(w * 0.38f, h * 0.60f)
                    close()
                }
                drawPath(bracket, accent)
            }

            JointType.Z_CLIP -> {
                drawRect(softFill, Offset(w * 0.12f, h * 0.16f), Size(w * 0.76f, h * 0.22f))
                drawRect(softFill, Offset(w * 0.16f, h * 0.44f), Size(w * 0.22f, h * 0.40f))
                val z = Path().apply {
                    moveTo(w * 0.30f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.40f)
                    lineTo(w * 0.76f, h * 0.40f)
                }
                drawPath(z, accent, style = Stroke(width = s * 1.4f, cap = StrokeCap.Round))
            }

            JointType.BUTTERFLY_KEY -> {
                drawRect(softFill, Offset(w * 0.10f, h * 0.18f), Size(w * 0.80f, h * 0.64f))
                drawLine(surfaceLine, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), strokeWidth = s * 0.8f)
                val bowtie = Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.46f)
                    lineTo(w * 0.78f, h * 0.32f)
                    lineTo(w * 0.78f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.22f, h * 0.68f)
                    close()
                }
                drawPath(bowtie, accent)
            }
        }
    }
}
