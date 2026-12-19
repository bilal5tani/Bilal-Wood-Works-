package com.bilal.woodworks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.domain.calc.SmartGuideAlignment
import com.bilal.woodworks.domain.calc.SmartGuideAxis
import com.bilal.woodworks.domain.calc.SmartGuideSpacingGap
import com.bilal.woodworks.domain.calc.SmartGuidesResult
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import dev.romainguy.kotlin.math.Float3
import kotlin.math.hypot

/**
 * Renders live 3D Smart Guides (alignment rays + equal-spacing gap arrows & dimension pills)
 * projected onto the 3D scene Canvas during drag-move and bounding-box resize operations.
 */
@Composable
internal fun SmartGuidesOverlay(
    guidesResult: SmartGuidesResult?,
    unitSystem: UnitSystem,
    viewportSize: IntSize,
    frameTick: Long,
    project: (Float3) -> Offset?
) {
    if (guidesResult == null || (guidesResult.alignments.isEmpty() && guidesResult.spacings.isEmpty())) return
    if (viewportSize.width <= 10 || viewportSize.height <= 10) return

    val textMeasurer = rememberTextMeasurer()
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tickGuard = frameTick

        val alignDash = PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f)
        val gapDash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
        val placedLabels = mutableListOf<Offset>()

        // 1. Edge & Center Alignment Guide Lines (Amber / Orange for crisp CAD visibility)
        guidesResult.alignments.take(6).forEach { align: SmartGuideAlignment ->
            val p1 = project(
                Float3(
                    (align.startMm.x / 1000.0).toFloat(),
                    (align.startMm.y / 1000.0).toFloat(),
                    (align.startMm.z / 1000.0).toFloat()
                )
            )
            val p2 = project(
                Float3(
                    (align.endMm.x / 1000.0).toFloat(),
                    (align.endMm.y / 1000.0).toFloat(),
                    (align.endMm.z / 1000.0).toFloat()
                )
            )
            if (p1 != null && p2 != null) {
                val guideColor = when (align.axis) {
                    SmartGuideAxis.X -> Color(0xFFF97316) // Vibrant Orange
                    SmartGuideAxis.Y -> Color(0xFFF59E0B) // Amber Gold
                    SmartGuideAxis.Z -> Color(0xFFEC4899) // Magenta Rose
                }
                // Soft outer halo for contrast on dark or bright wood
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = p1,
                    end = p2,
                    strokeWidth = 3.8.dp.toPx(),
                    pathEffect = alignDash
                )
                drawLine(
                    color = guideColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.0.dp.toPx(),
                    pathEffect = alignDash
                )
                // Cross-ticks at guide endpoints
                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val nx = (-dy / len) * 5.dp.toPx()
                val ny = (dx / len) * 5.dp.toPx()
                drawLine(guideColor, Offset(p1.x - nx, p1.y - ny), Offset(p1.x + nx, p1.y + ny), strokeWidth = 2.dp.toPx())
                drawLine(guideColor, Offset(p2.x - nx, p2.y - ny), Offset(p2.x + nx, p2.y + ny), strokeWidth = 2.dp.toPx())

                val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                if (mid.x in 36f..(vpW - 36f) &&
                    mid.y in 60f..(vpH - 60f) &&
                    placedLabels.none { hypot(it.x - mid.x, it.y - mid.y) < 75f }
                ) {
                    placedLabels += mid
                    val badgeText = when (align.kind) {
                        com.bilal.woodworks.domain.calc.SmartGuideAlignmentKind.FLOOR_ZERO -> "Floor 0"
                        com.bilal.woodworks.domain.calc.SmartGuideAlignmentKind.WORLD_ORIGIN_ZERO -> "${align.axis.name} = 0"
                        else -> "Align ${align.axis.name}"
                    }
                    val measured = textMeasurer.measure(
                        text = AnnotatedString(badgeText),
                        style = TextStyle(color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    )
                    val padH = 5.dp.toPx()
                    val padV = 2.5.dp.toPx()
                    val bw = measured.size.width + padH * 2f
                    val bh = measured.size.height + padV * 2f
                    val bx = (mid.x - bw * 0.5f).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
                    val by = (mid.y - bh - 6.dp.toPx()).coerceIn(48f, (vpH - bh - 48f).coerceAtLeast(48f))
                    drawRoundRect(
                        color = guideColor.copy(alpha = 0.94f),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawText(measured, topLeft = Offset(bx + padH, by + padV))
                }
            }
        }

        // 2. Equal Spacing (Barabar Distance) Span Guides + Matching Dimension Pills
        guidesResult.spacings.take(6).forEach { spacing: SmartGuideSpacingGap ->
            val p1 = project(
                Float3(
                    (spacing.startMm.x / 1000.0).toFloat(),
                    (spacing.startMm.y / 1000.0).toFloat(),
                    (spacing.startMm.z / 1000.0).toFloat()
                )
            )
            val p2 = project(
                Float3(
                    (spacing.endMm.x / 1000.0).toFloat(),
                    (spacing.endMm.y / 1000.0).toFloat(),
                    (spacing.endMm.z / 1000.0).toFloat()
                )
            )
            if (p1 != null && p2 != null) {
                val spanColor = if (spacing.isReferencePair) Color(0xFF0D9488) else Color(0xFF10B981)
                drawLine(
                    color = Color.White.copy(alpha = 0.80f),
                    start = p1,
                    end = p2,
                    strokeWidth = 4.0.dp.toPx()
                )
                drawLine(
                    color = spanColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.2.dp.toPx(),
                    pathEffect = if (spacing.isReferencePair) gapDash else null
                )
                // Perpendicular end caps
                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val nx = (-dy / len) * 6.dp.toPx()
                val ny = (dx / len) * 6.dp.toPx()
                drawLine(spanColor, Offset(p1.x - nx, p1.y - ny), Offset(p1.x + nx, p1.y + ny), strokeWidth = 2.2.dp.toPx())
                drawLine(spanColor, Offset(p2.x - nx, p2.y - ny), Offset(p2.x + nx, p2.y + ny), strokeWidth = 2.2.dp.toPx())

                val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                if (mid.x in 30f..(vpW - 30f) && mid.y in 54f..(vpH - 54f)) {
                    placedLabels += mid
                    val dimFormatted = UnitConverter.format(spacing.gapMm, unitSystem)
                    val labelTxt = "= $dimFormatted"
                    val measured = textMeasurer.measure(
                        text = AnnotatedString(labelTxt),
                        style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                    val padH = 6.dp.toPx()
                    val padV = 3.dp.toPx()
                    val bw = measured.size.width + padH * 2f
                    val bh = measured.size.height + padV * 2f
                    val bx = (mid.x - bw * 0.5f).coerceIn(8f, (vpW - bw - 8f).coerceAtLeast(8f))
                    val by = (mid.y - bh * 0.5f).coerceIn(48f, (vpH - bh - 48f).coerceAtLeast(48f))
                    drawRoundRect(
                        color = Color(0xFF065F46).copy(alpha = 0.94f),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawText(measured, topLeft = Offset(bx + padH, by + padV))
                }
            }
        }
    }
}
