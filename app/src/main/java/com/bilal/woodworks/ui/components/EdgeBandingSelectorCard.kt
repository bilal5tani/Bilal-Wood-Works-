package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.EdgeStripType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.roundToInt

private data class EdgeStripOption(
    val id: String,
    val name: String,
    val shortName: String,
    val stripType: EdgeStripType,
    val thicknessMm: Double,
    val colorHex: Long,
    val ratePerMeter: Double
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EdgeBandingSelectorCard(
    part: WoodPart,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    unitSystem: UnitSystem,
    selectedPartsCount: Int = 1,
    onUpdateEdgeBanding: (EdgeBandingSpec) -> Unit,
    onApplyToAllSelected: ((EdgeBandingSpec) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val eb = part.edgeBanding
    val activeBandId = eb.bandMaterialId.ifBlank { "edge_pvc_2mm" }
    var filterType by remember(activeBandId) { mutableStateOf<EdgeStripType?>(null) }

    val stripOptions = remember(ratesMap) {
        val catalogIds = EdgeBandingCatalog.allItems.mapTo(HashSet()) { it.id }
        val builtIn = EdgeBandingCatalog.allItems.map { spec ->
            EdgeStripOption(
                id = spec.id,
                name = ratesMap[spec.id]?.name ?: spec.name,
                shortName = spec.shortName,
                stripType = spec.stripType,
                thicknessMm = spec.thicknessMm,
                colorHex = ratesMap[spec.id]?.colorHex ?: spec.colorHex,
                ratePerMeter = EdgeBandingCatalog.effectiveRatePerMeter(spec.id, ratesMap)
            )
        }
        val customDb = ratesMap.values
            .filter {
                it.category == MaterialCategory.EDGE_BANDING &&
                    it.id !in catalogIds &&
                    !it.id.startsWith("pvc_gola") &&
                    !it.id.startsWith("pvc_trim")
            }
            .map { rate ->
                EdgeStripOption(
                    id = rate.id,
                    name = rate.name,
                    shortName = rate.name.take(18),
                    stripType = EdgeBandingCatalog.inferStripType(rate.id, rate.name),
                    thicknessMm = rate.defaultThicknessMm.takeIf { it > 0.0 } ?: 1.0,
                    colorHex = rate.colorHex,
                    ratePerMeter = EdgeBandingCatalog.effectiveRatePerMeter(rate.id, ratesMap)
                )
            }
        builtIn + customDb
    }

    val activeStrip = remember(stripOptions, activeBandId) {
        stripOptions.firstOrNull { it.id == activeBandId } ?: stripOptions.first()
    }
    val visibleStrips = remember(stripOptions, filterType) {
        if (filterType == null) stripOptions else stripOptions.filter { it.stripType == filterType }
    }

    val totalMetersForPart = remember(eb, part.lengthMm, part.widthMm, part.quantity) {
        eb.bandedLengthMeters(part.lengthMm, part.widthMm) * part.quantity
    }
    val stripColor = remember(activeStrip.colorHex) { Color(activeStrip.colorHex) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("edge_banding_selector_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row + live total linear meters badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.edge_banding_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activeStrip.name} • $currencySymbol ${activeStrip.ratePerMeter.roundToInt()}/m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (totalMetersForPart > 0.0) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${String.format("%.2f", totalMetersForPart)} m",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (totalMetersForPart > 0.0) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // PVC Thickness Selector (0.5mm, 1mm, 2mm PVC)
            val resolvedThickMm = EdgeBandingCatalog.resolvedThicknessMm(eb, ratesMap)
            val isActivePvc = EdgeBandingCatalog.inferStripType(activeBandId) == EdgeStripType.PVC
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.edge_pvc_thickness_label) + ":",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EdgeBandingCatalog.PVC_THICKNESS_OPTIONS_MM.forEach { thickOpt ->
                    val optTag = EdgeBandingCatalog.formatThicknessLabel(thickOpt)
                    val isThickSelected = isActivePvc && kotlin.math.abs(resolvedThickMm - thickOpt) < 0.08
                    FilterChip(
                        selected = isThickSelected,
                        onClick = {
                            onUpdateEdgeBanding(
                                EdgeBandingCatalog.applyPvcThickness(
                                    current = eb,
                                    thicknessMm = thickOpt,
                                    enableDefaultSidesIfNone = false
                                )
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.edge_pvc_thickness_option, optTag),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("edge_pvc_thick_$optTag")
                    )
                }
            }

            // Strip Type Filter (All / PVC / Wood Veneer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    null to R.string.edge_strip_all,
                    EdgeStripType.PVC to R.string.edge_strip_pvc,
                    EdgeStripType.WOOD_VENEER to R.string.edge_strip_veneer
                ).forEach { (type, labelRes) ->
                    FilterChip(
                        selected = filterType == type,
                        onClick = { filterType = type },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .testTag("edge_type_filter_${type?.name?.lowercase() ?: "all"}")
                    )
                }
            }

            // Horizontal Strip Material Swatches (PVC & Wood Veneer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visibleStrips.forEach { option ->
                    val isSelected = option.id == activeBandId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdateEdgeBanding(
                                    eb.copy(
                                        bandMaterialId = option.id,
                                        bandThicknessMm = option.thicknessMm
                                    )
                                )
                            }
                            .testTag("edge_strip_${option.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(option.colorHex))
                                    .border(1.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
                            ) {
                                if (isSelected) {
                                    val checkTint = if (option.id == "edge_pvc_white") Color.Black else Color.White
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = option.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "${EdgeBandingCatalog.stripTypeLabel(option.stripType)} • $currencySymbol ${option.ratePerMeter.roundToInt()}/m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Interactive 2D Panel Blueprint Diagram with Tappable Edges
            val lenFmt = remember(part.lengthMm, unitSystem) { UnitConverter.format(part.lengthMm, unitSystem) }
            val widFmt = remember(part.widthMm, unitSystem) { UnitConverter.format(part.widthMm, unitSystem) }
            val boardBaseColor = Color(
                ratesMap[part.materialId]?.colorHex
                    ?: MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
            ).copy(alpha = 0.35f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EdgeToggleBar(
                    label = "${stringResource(R.string.edge_side_top)} ($lenFmt)",
                    isActive = eb.top,
                    stripColor = stripColor,
                    onClick = { onUpdateEdgeBanding(eb.copy(top = !eb.top, bandMaterialId = activeBandId)) },
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .testTag("edge_band_top")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EdgeToggleBar(
                        label = stringResource(R.string.edge_side_left),
                        subLabel = widFmt,
                        isActive = eb.left,
                        stripColor = stripColor,
                        vertical = true,
                        onClick = { onUpdateEdgeBanding(eb.copy(left = !eb.left, bandMaterialId = activeBandId)) },
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .testTag("edge_band_left")
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 5.dp.toPx()
                            val pad = strokeW / 2f
                            drawRoundRect(
                                color = boardBaseColor,
                                topLeft = Offset(pad, pad),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color.Gray.copy(alpha = 0.4f),
                                topLeft = Offset(pad, pad),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            )
                            val activeColor = if (stripColor == Color(0xFFF1F5F9)) Color(0xFF0284C7) else stripColor
                            if (eb.top) {
                                drawLine(activeColor, Offset(pad, pad), Offset(size.width - pad, pad), strokeWidth = strokeW)
                            }
                            if (eb.bottom) {
                                drawLine(activeColor, Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), strokeWidth = strokeW)
                            }
                            if (eb.left) {
                                drawLine(activeColor, Offset(pad, pad), Offset(pad, size.height - pad), strokeWidth = strokeW)
                            }
                            if (eb.right) {
                                drawLine(activeColor, Offset(size.width - pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = strokeW)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = part.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = "${eb.activeEdgeCount()}/4 sides • ${eb.shortEdgesCode()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    EdgeToggleBar(
                        label = stringResource(R.string.edge_side_right),
                        subLabel = widFmt,
                        isActive = eb.right,
                        stripColor = stripColor,
                        vertical = true,
                        onClick = { onUpdateEdgeBanding(eb.copy(right = !eb.right, bandMaterialId = activeBandId)) },
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .testTag("edge_band_right")
                    )
                }

                EdgeToggleBar(
                    label = "${stringResource(R.string.edge_side_bottom)} ($lenFmt)",
                    isActive = eb.bottom,
                    stripColor = stripColor,
                    onClick = { onUpdateEdgeBanding(eb.copy(bottom = !eb.bottom, bandMaterialId = activeBandId)) },
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .testTag("edge_band_bottom")
                )
            }

            // 1-Tap Side Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = {
                        onUpdateEdgeBanding(eb.copy(top = true, bottom = true, left = true, right = true, bandMaterialId = activeBandId))
                    },
                    label = { Text(stringResource(R.string.edge_preset_all4), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("edge_preset_all4")
                )
                AssistChip(
                    onClick = {
                        onUpdateEdgeBanding(eb.copy(top = true, bottom = true, left = false, right = false, bandMaterialId = activeBandId))
                    },
                    label = { Text(stringResource(R.string.edge_preset_long), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("edge_preset_long")
                )
                AssistChip(
                    onClick = {
                        onUpdateEdgeBanding(eb.copy(top = false, bottom = false, left = true, right = true, bandMaterialId = activeBandId))
                    },
                    label = { Text(stringResource(R.string.edge_preset_short), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("edge_preset_short")
                )
                AssistChip(
                    onClick = {
                        onUpdateEdgeBanding(eb.copy(top = false, bottom = false, left = false, right = false, bandMaterialId = activeBandId))
                    },
                    label = { Text(stringResource(R.string.edge_preset_clear), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("edge_preset_clear")
                )
            }

            if (selectedPartsCount > 1 && onApplyToAllSelected != null) {
                FilledTonalButton(
                    onClick = { onApplyToAllSelected(eb.copy(bandMaterialId = activeBandId)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("edge_apply_multi_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.edge_apply_multi_btn, selectedPartsCount),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeToggleBar(
    label: String,
    isActive: Boolean,
    stripColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    vertical: Boolean = false
) {
    val activeAccent = if (stripColor == Color(0xFFF1F5F9)) Color(0xFF0284C7) else stripColor
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isActive) activeAccent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) activeAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isActive) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (vertical) 10.sp else 11.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
