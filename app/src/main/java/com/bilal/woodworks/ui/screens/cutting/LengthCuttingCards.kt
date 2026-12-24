package com.bilal.woodworks.ui.screens.cutting

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.LengthOptimizationGroup
import com.bilal.woodworks.domain.calc.PackedLengthStock
import com.bilal.woodworks.domain.model.WoodJointType
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.supportsWoodJointType
import com.bilal.woodworks.ui.components.woodJointLabel
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import kotlin.math.roundToInt

@Composable
internal fun LengthGroupCuttingCard(
    group: LengthOptimizationGroup,
    uiState: EditorUiState,
    completedKeys: Set<String>,
    highlightedKey: String?,
    onHighlight: (String) -> Unit,
    onToggleCutChecked: (String) -> Unit,
    onUpdatePartJoint: (String, WoodJointType) -> Unit = { _, _ -> }
) {
    val secWStr = UnitConverter.format(group.sectionWidthMm, uiState.activeUnit)
    val secTStr = UnitConverter.format(group.sectionThicknessMm, uiState.activeUnit)
    val stockLenStr = UnitConverter.format(group.stockLengthMm, uiState.activeUnit)
    val stockFt = (group.stockLengthMm / 304.8).roundToInt()
    val leftoverStr = UnitConverter.format(group.totalLeftoverLengthMm, uiState.activeUnit)
    val avgUsage = if (group.stocks.isNotEmpty()) {
        group.stocks.map { it.efficiencyPercent }.average().roundToInt()
    } else 0

    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "${group.materialName} ($secWStr × $secTStr)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (group.stocks.isNotEmpty()) {
                Text(
                    text = "${stringResource(R.string.stocks_required, group.totalStocks)}  •  ${stringResource(R.string.leftover_length_summary, leftoverStr, avgUsage)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Stock: $stockLenStr (${stockFt}ft) | Section: ${group.sectionWidthMm.roundToInt()}×${group.sectionThicknessMm.roundToInt()}mm | Kerf: ${group.sawKerfMm}mm | Trim: ${group.edgeTrimMm}mm",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            group.oversizedParts.forEach { warn ->
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${stringResource(R.string.oversize_length_warning, "${stockFt}ft")} ${warn.partName} (${UnitConverter.format(warn.partLengthMm, uiState.activeUnit)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            group.stocks.forEach { stock ->
                LengthBarDiagramCard(
                    stock = stock,
                    sawKerfMm = group.sawKerfMm,
                    uiState = uiState,
                    completedKeys = completedKeys,
                    highlightedKey = highlightedKey,
                    onHighlight = onHighlight,
                    onToggleCutChecked = onToggleCutChecked,
                    onUpdatePartJoint = onUpdatePartJoint
                )
            }
        }
    }
}

@Composable
private fun LengthBarDiagramCard(
    stock: PackedLengthStock,
    sawKerfMm: Double,
    uiState: EditorUiState,
    completedKeys: Set<String>,
    highlightedKey: String?,
    onHighlight: (String) -> Unit,
    onToggleCutChecked: (String) -> Unit,
    onUpdatePartJoint: (String, WoodJointType) -> Unit
) {
    val barBg = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val glass = LocalGlassStyle.current

    val usageColor = when {
        stock.efficiencyPercent >= 85 -> Color(0xFF15803D)
        stock.efficiencyPercent >= 65 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }
    val stockDoneCount = stock.placements.count { it.placementKey in completedKeys }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.stock_number, stock.stockNumber)} — ${stock.efficiencyPercent}% used ($stockDoneCount/${stock.placements.size} cut)",
                style = MaterialTheme.typography.labelLarge,
                color = usageColor,
                fontWeight = FontWeight.SemiBold
            )
            if (stock.tailOffcutLengthMm >= 25.0) {
                Text(
                    text = stringResource(
                        R.string.usable_offcut_single,
                        UnitConverter.format(stock.tailOffcutLengthMm, uiState.activeUnit)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVar
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val totalMm = stock.stockLengthMm.toFloat().coerceAtLeast(1f)
                val barW = size.width
                val barH = size.height
                val scale = barW / totalMm

                // Full stock timber bar background
                drawRect(color = barBg, size = Size(barW, barH))

                // Trim markers at both ends
                val trimPx = stock.edgeTrimMm.toFloat() * scale
                if (trimPx >= 1.5f) {
                    drawRect(
                        color = primaryColor.copy(alpha = 0.22f),
                        topLeft = Offset.Zero,
                        size = Size(trimPx, barH)
                    )
                    drawRect(
                        color = primaryColor.copy(alpha = 0.22f),
                        topLeft = Offset((barW - trimPx).coerceAtLeast(0f), 0f),
                        size = Size(trimPx, barH)
                    )
                }

                // Cut placements along the 1D bar
                stock.placements.forEachIndexed { idx, p ->
                    val px = p.startMm.toFloat() * scale
                    val pw = (p.cutLengthMm.toFloat() * scale).coerceAtLeast(2f)
                    val isCut = p.placementKey in completedKeys
                    val isHighlighted = p.placementKey == highlightedKey
                    val baseColor = DISTINCT_PART_PALETTE[p.colorIndex.mod(DISTINCT_PART_PALETTE.size)]

                    drawRect(
                        color = if (isCut) Color(0xFF16A34A).copy(alpha = 0.36f) else baseColor.copy(alpha = 0.82f),
                        topLeft = Offset(px, 2f),
                        size = Size(pw, barH - 4f)
                    )

                    if (isCut) {
                        clipRect(left = px, top = 2f, right = px + pw, bottom = barH - 2f) {
                            val step = 16f
                            var hx = px - barH
                            while (hx < px + pw + barH) {
                                drawLine(
                                    color = Color(0xFF14532D).copy(alpha = 0.45f),
                                    start = Offset(hx, barH - 2f),
                                    end = Offset(hx + barH, 2f),
                                    strokeWidth = 2f
                                )
                                hx += step
                            }
                        }
                    }

                    // Saw kerf gap right after placement (except last before tail)
                    if (idx < stock.placements.lastIndex && sawKerfMm > 0.0) {
                        val kerfPx = (sawKerfMm.toFloat() * scale).coerceAtLeast(1.5f)
                        drawRect(
                            color = Color(0xFF111827),
                            topLeft = Offset(px + pw, 2f),
                            size = Size(kerfPx, barH - 4f)
                        )
                    }

                    drawRect(
                        color = when {
                            isHighlighted -> Color(0xFF111827)
                            isCut -> Color(0xFF15803D)
                            else -> Color(0xFF1F2937)
                        },
                        topLeft = Offset(px, 2f),
                        size = Size(pw, barH - 4f),
                        style = Stroke(width = if (isHighlighted) 4.5f else 2f)
                    )

                    if (pw > 26f) {
                        val lenShort = UnitConverter.format(p.cutLengthMm, uiState.activeUnit)
                        val label = when {
                            pw > 130f -> "#${idx + 1} $lenShort" + if (isCut) " ✓" else ""
                            pw > 62f -> "#${idx + 1} $lenShort"
                            else -> "#${idx + 1}" + if (isCut) " ✓" else ""
                        }
                        val measured = textMeasurer.measure(
                            text = AnnotatedString(label),
                            style = TextStyle(
                                color = if (isCut) Color(0xFF052E16) else Color.White,
                                fontSize = if (pw > 80f) 10.sp else 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val tx = px + ((pw - measured.size.width) / 2f).coerceAtLeast(2f)
                        val ty = (barH - measured.size.height) / 2f
                        clipRect(left = px + 2f, top = 2f, right = px + pw - 2f, bottom = barH - 2f) {
                            drawText(measured, topLeft = Offset(tx, ty))
                        }
                    }
                }

                // Tail offcut hashed outline if meaningful
                val lastEndPx = stock.placements.lastOrNull()?.let {
                    (it.startMm + it.cutLengthMm).toFloat() * scale
                } ?: trimPx
                val tailEndPx = (barW - trimPx).coerceAtLeast(lastEndPx)
                val tailPx = tailEndPx - lastEndPx
                if (tailPx > 20f) {
                    drawRect(
                        color = onSurfaceVar.copy(alpha = 0.35f),
                        topLeft = Offset(lastEndPx + 2f, 6f),
                        size = Size((tailPx - 4f).coerceAtLeast(1f), barH - 12f),
                        style = Stroke(
                            width = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    )
                }

                // Outer frame stroke
                drawRect(color = primaryColor, size = Size(barW, barH), style = Stroke(width = 3f))
            }
        }

        // Interactive color-matched length cut checklist
        val partById = remember(uiState.design?.parts) {
            uiState.design?.parts?.associateBy { it.id }.orEmpty()
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            stock.placements.forEachIndexed { idx, p ->
                val lenStr = UnitConverter.format(p.cutLengthMm, uiState.activeUnit)
                val isCut = p.placementKey in completedKeys
                val isHighlighted = p.placementKey == highlightedKey
                val swatchColor = DISTINCT_PART_PALETTE[p.colorIndex.mod(DISTINCT_PART_PALETTE.size)]
                val part = partById[p.partId]
                val activeJoint = part?.jointType ?: p.jointType

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        isCut -> Color(0xFF16A34A).copy(alpha = 0.14f)
                        isHighlighted -> glass.accentTintColor
                        else -> glass.subtleColor
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isHighlighted || isCut) {
                                Modifier.border(
                                    1.2.dp,
                                    if (isCut) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(18.dp)
                                )
                            } else Modifier
                        )
                        .clickable { onHighlight(p.placementKey) }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
                            )
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.partName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (isCut) TextDecoration.LineThrough else TextDecoration.None
                                )
                                val choolTag = if (p.includesChoolMm > 0.5) {
                                    "  •  " + stringResource(
                                        R.string.length_includes_chool_tag,
                                        UnitConverter.format(p.includesChoolMm, uiState.activeUnit)
                                    )
                                } else ""
                                Text(
                                    text = "$lenStr$choolTag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (p.includesChoolMm > 0.5) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (activeJoint.isSpecified) {
                                    Text(
                                        text = stringResource(R.string.cut_joint_badge, woodJointLabel(activeJoint)),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (isCut) {
                                Text(
                                    text = stringResource(R.string.cut_done_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D)
                                )
                            }
                            Checkbox(
                                checked = isCut,
                                onCheckedChange = { onToggleCutChecked(p.placementKey) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("cut_check_${p.placementKey}")
                            )
                        }
                        if (part != null && supportsWoodJointType(part)) {
                            PartJointToggleRow(
                                part = part,
                                onUpdatePartJoint = onUpdatePartJoint
                            )
                        }
                    }
                }
            }
        }
    }
}
