package com.bilal.woodworks.ui.screens.cutting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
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
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.calc.PackedSheet
import com.bilal.woodworks.domain.calc.SheetOptimizationGroup
import com.bilal.woodworks.domain.calc.SheetPlacement
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.EdgeBandingSpec
import com.bilal.woodworks.domain.model.EdgeStripType
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.supportsWoodJointType
import com.bilal.woodworks.ui.components.woodJointLabel
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import java.util.Locale
import kotlin.math.roundToInt

internal val DISTINCT_PART_PALETTE = listOf(
    Color(0xFFE69F00), // Warm Amber
    Color(0xFF3B82F6), // Bright Cobalt
    Color(0xFF10B981), // Emerald
    Color(0xFFEC4899), // Rose Pink
    Color(0xFF8B5CF6), // Violet
    Color(0xFF06B6D4), // Cyan
    Color(0xFFF97316), // Burnt Orange
    Color(0xFF84CC16), // Lime Olive
    Color(0xFF6366F1), // Indigo
    Color(0xFFE11D48), // Crimson
    Color(0xFF14B8A6), // Teal
    Color(0xFFA855F7)  // Purple
)

private enum class CutLayoutFilter {
    ALL,
    SHEETS,
    LENGTHS
}

private fun colorForPlacement(p: SheetPlacement): Color =
    DISTINCT_PART_PALETTE[p.colorIndex.mod(DISTINCT_PART_PALETTE.size)]

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuttingLayoutScreen(
    uiState: EditorUiState,
    ratesMap: Map<String, MaterialRateInfo> = emptyMap(),
    onBack: () -> Unit,
    onToggleAutoRotate: () -> Unit = {},
    onToggleCutChecked: (String) -> Unit = {},
    onSelectStockLengthFt: (Int) -> Unit = {},
    onUpdatePartEdgeBanding: (String, EdgeBandingSpec) -> Unit = { _, _ -> },
    onUpdatePartGrain: (String, GrainDirection) -> Unit = { _, _ -> },
    onUpdatePartJoint: (String, JointType) -> Unit = { _, _ -> }
) {
    val result = uiState.cuttingResult
    val design = uiState.design
    val completedKeys = design?.completedCutKeys ?: emptySet()
    val autoRotateEnabled = design?.autoRotateCutting ?: false

    val allKeys = remember(result) {
        buildList {
            result.groups.forEach { g -> g.sheets.forEach { s -> s.placements.forEach { add(it.placementKey) } } }
            result.lengthGroups.forEach { g -> g.stocks.forEach { st -> st.placements.forEach { add(it.placementKey) } } }
        }
    }
    val totalCuts = allKeys.size
    val completedCount = remember(allKeys, completedKeys) {
        allKeys.count { it in completedKeys }
    }
    var highlightedKey by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf(CutLayoutFilter.ALL) }

    val totalSheetsCount = remember(result) { result.groups.sumOf { it.totalSheets } }
    val totalStocksCount = remember(result) { result.lengthGroups.sumOf { it.totalStocks } }
    val showSheets = activeFilter != CutLayoutFilter.LENGTHS && result.groups.isNotEmpty()
    val showLengths = activeFilter != CutLayoutFilter.SHEETS && result.lengthGroups.isNotEmpty()
    val glass = LocalGlassStyle.current

    Scaffold(
        modifier = Modifier.glassAmbientBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = glass.barColor,
                    scrolledContainerColor = glass.barColor
                ),
                title = { Text(stringResource(R.string.cutting_layout_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (totalCuts > 0) {
                        Surface(
                            color = if (completedCount == totalCuts) {
                                Color(0xFF16A34A).copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (completedCount == totalCuts) Color(0xFF15803D) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.cut_progress_summary, completedCount, totalCuts),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (result.groups.isEmpty() && result.lengthGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.no_sheets_needed), style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "cutting_controls_header") {
                Surface(
                    color = glass.cardColor,
                    shape = RoundedCornerShape(24.dp),
                    border = glass.borderStroke(1.dp),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val filterItems = buildList {
                            add(Triple(CutLayoutFilter.ALL, stringResource(R.string.filter_all_cuts), "filter_cuts_all"))
                            if (result.groups.isNotEmpty()) {
                                add(Triple(CutLayoutFilter.SHEETS, stringResource(R.string.filter_sheets_only, totalSheetsCount), "filter_cuts_sheets"))
                            }
                            if (result.lengthGroups.isNotEmpty()) {
                                add(Triple(CutLayoutFilter.LENGTHS, stringResource(R.string.filter_lengths_only, totalStocksCount), "filter_cuts_lengths"))
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(glass.subtleColor)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            filterItems.forEach { (filter, label, tag) ->
                                val selected = activeFilter == filter
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { activeFilter = filter }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag(tag)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (showLengths) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Straighten,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.stock_length_selector_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = uiState.solidWoodStockLengthFt == 0,
                                    onClick = { onSelectStockLengthFt(0) },
                                    label = { Text(stringResource(R.string.stock_length_auto)) },
                                    modifier = Modifier.testTag("stock_len_auto")
                                )
                                listOf(6, 8, 10, 12).forEach { ft ->
                                    FilterChip(
                                        selected = uiState.solidWoodStockLengthFt == ft,
                                        onClick = { onSelectStockLengthFt(ft) },
                                        label = { Text(stringResource(R.string.stock_length_ft, ft)) },
                                        modifier = Modifier.testTag("stock_len_${ft}ft")
                                    )
                                }
                            }
                        }

                        if (showSheets) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Rotate90DegreesCcw,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.auto_rotate_cutting),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Switch(
                                    checked = autoRotateEnabled,
                                    onCheckedChange = { onToggleAutoRotate() },
                                    modifier = Modifier.testTag("cutting_auto_rotate_switch")
                                )
                            }
                            val totalEbMeters = uiState.costBreakdown?.edgeBandingMeters ?: 0.0
                            Surface(
                                color = glass.subtleColor,
                                shape = RoundedCornerShape(16.dp),
                                border = glass.borderStroke(1.dp, subtle = true),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cutting_total_edge_banding_banner")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.cutting_total_edge_banding,
                                        String.format(Locale.ENGLISH, "%.2f", totalEbMeters)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Texture,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.cut_grain_sheet_axis_legend),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val summaryGroups = result.jointSummaryGroups
                        val partJointCounts = remember(design?.parts) {
                            design?.parts
                                ?.filter { it.jointType.isSpecified }
                                ?.groupBy { it.jointType }
                                ?.mapValues { (_, list) -> list.sumOf { it.quantity.coerceAtLeast(1) } }
                                .orEmpty()
                        }
                        if (summaryGroups.isNotEmpty() || partJointCounts.isNotEmpty()) {
                            Surface(
                                color = glass.accentTintColor,
                                shape = RoundedCornerShape(16.dp),
                                border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cutting_joint_summary_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.cut_joint_summary_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (summaryGroups.isNotEmpty()) {
                                        summaryGroups.forEach { grp ->
                                            Text(
                                                text = "• ${grp.count}× ${woodJointLabel(grp.jointType)} — ${grp.workshopNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    } else {
                                        val summaryParts = JointCatalog.allTypes
                                            .filter { it.isSpecified && (partJointCounts[it] ?: 0) > 0 }
                                            .map { jt -> "${partJointCounts[jt]} ${woodJointLabel(jt)}" }
                                        Text(
                                            text = summaryParts.joinToString("  •  "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showLengths) {
                item(key = "section_lengths_header") {
                    Text(
                        text = stringResource(R.string.section_length_cuts),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(
                    result.lengthGroups,
                    key = { "len_${it.materialId}_${it.sectionWidthMm.roundToInt()}x${it.sectionThicknessMm.roundToInt()}" }
                ) { group ->
                    LengthGroupCuttingCard(
                        group = group,
                        uiState = uiState,
                        completedKeys = completedKeys,
                        highlightedKey = highlightedKey,
                        onHighlight = { key -> highlightedKey = if (highlightedKey == key) null else key },
                        onToggleCutChecked = onToggleCutChecked,
                        onUpdatePartJoint = onUpdatePartJoint
                    )
                }
            }

            if (showSheets) {
                item(key = "section_sheets_header") {
                    Text(
                        text = stringResource(R.string.section_sheet_cuts),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(result.groups, key = { "${it.materialId}_${it.thicknessMm}" }) { group ->
                    GroupCuttingCard(
                        group = group,
                        uiState = uiState,
                        ratesMap = ratesMap,
                        completedKeys = completedKeys,
                        highlightedKey = highlightedKey,
                        onHighlight = { key -> highlightedKey = if (highlightedKey == key) null else key },
                        onToggleCutChecked = onToggleCutChecked,
                        onUpdatePartEdgeBanding = onUpdatePartEdgeBanding,
                        onUpdatePartGrain = onUpdatePartGrain,
                        onUpdatePartJoint = onUpdatePartJoint
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCuttingCard(
    group: SheetOptimizationGroup,
    uiState: EditorUiState,
    ratesMap: Map<String, MaterialRateInfo>,
    completedKeys: Set<String>,
    highlightedKey: String?,
    onHighlight: (String) -> Unit,
    onToggleCutChecked: (String) -> Unit,
    onUpdatePartEdgeBanding: (String, EdgeBandingSpec) -> Unit,
    onUpdatePartGrain: (String, GrainDirection) -> Unit,
    onUpdatePartJoint: (String, JointType) -> Unit
) {
    val leftoverSqFt = String.format("%.1f", UnitConverter.mmToSqFt(group.totalLeftoverAreaSqMm))
    val avgUsage = if (group.sheets.isNotEmpty()) group.sheets.map { it.efficiencyPercent }.average().roundToInt() else 0
    val partById = remember(uiState.design?.parts) {
        uiState.design?.parts?.associateBy { it.id }.orEmpty()
    }
    val distinctOversized = remember(group.oversizedParts) {
        group.oversizedParts.distinctBy { it.partId }
    }

    val glass = LocalGlassStyle.current
    Card(
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "${group.materialName} (${group.thicknessMm.roundToInt()}mm)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${stringResource(R.string.sheets_required, group.totalSheets)}  •  ${stringResource(R.string.leftover_area, leftoverSqFt, avgUsage)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Sheet: ${group.sheetLengthMm.roundToInt()}×${group.sheetWidthMm.roundToInt()}mm | Kerf: ${group.sawKerfMm}mm | Trim: ${group.edgeTrimMm}mm",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            distinctOversized.forEach { warn ->
                val warnPart = partById[warn.partId]
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${stringResource(R.string.oversize_warning)} ${warn.partName} (${warn.partLengthMm.roundToInt()}×${warn.partWidthMm.roundToInt()}mm)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        if (warnPart != null) {
                            PartGrainToggleRow(
                                part = warnPart,
                                onUpdatePartGrain = onUpdatePartGrain
                            )
                        }
                    }
                }
            }

            group.sheets.forEach { sheet ->
                SheetDiagramCard(
                    sheet = sheet,
                    uiState = uiState,
                    ratesMap = ratesMap,
                    completedKeys = completedKeys,
                    highlightedKey = highlightedKey,
                    onHighlight = onHighlight,
                    onToggleCutChecked = onToggleCutChecked,
                    onUpdatePartEdgeBanding = onUpdatePartEdgeBanding,
                    onUpdatePartGrain = onUpdatePartGrain,
                    onUpdatePartJoint = onUpdatePartJoint
                )
            }
        }
    }
}

@Composable
private fun SheetDiagramCard(
    sheet: PackedSheet,
    uiState: EditorUiState,
    ratesMap: Map<String, MaterialRateInfo>,
    completedKeys: Set<String>,
    highlightedKey: String?,
    onHighlight: (String) -> Unit,
    onToggleCutChecked: (String) -> Unit,
    onUpdatePartEdgeBanding: (String, EdgeBandingSpec) -> Unit,
    onUpdatePartGrain: (String, GrainDirection) -> Unit,
    onUpdatePartJoint: (String, JointType) -> Unit
) {
    val sheetBg = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVarColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val glass = LocalGlassStyle.current

    val usageColor = when {
        sheet.efficiencyPercent >= 85 -> Color(0xFF15803D)
        sheet.efficiencyPercent >= 65 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }
    val sheetDoneCount = sheet.placements.count { it.placementKey in completedKeys }
    val sheetLengthLabel = UnitConverter.format(sheet.sheetLengthMm, uiState.activeUnit)
    val sheetWidthLabel = UnitConverter.format(sheet.sheetWidthMm, uiState.activeUnit)
    val offcutTag = stringResource(R.string.sheet_offcut_tag)
    val grainArrowLabel = stringResource(R.string.sheet_grain_arrow_label)

    // Store board transform so tapping directly on the 2D canvas highlights the matching part row
    var lastOriginX by remember { mutableFloatStateOf(0f) }
    var lastOriginY by remember { mutableFloatStateOf(0f) }
    var lastScale by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.sheet_number, sheet.sheetNumber)} — ${sheet.efficiencyPercent}% used (${sheetDoneCount}/${sheet.placements.size} cut)",
                style = MaterialTheme.typography.labelLarge,
                color = usageColor,
                fontWeight = FontWeight.SemiBold
            )
            if (sheet.largestOffcutLengthMm >= 50.0 && sheet.largestOffcutWidthMm >= 50.0) {
                Text(
                    text = stringResource(
                        R.string.usable_offcut_label,
                        UnitConverter.format(sheet.largestOffcutLengthMm, uiState.activeUnit),
                        UnitConverter.format(sheet.largestOffcutWidthMm, uiState.activeUnit)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Top grain-direction banner + outer sheet dimension pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            ) {
                Text(
                    text = grainArrowLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "$sheetLengthLabel × $sheetWidthLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio((sheet.sheetLengthMm / sheet.sheetWidthMm).toFloat().coerceIn(1.3f, 2.2f))
                .testTag("sheet_diagram_canvas_${sheet.sheetNumber}")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(sheet.placements) {
                        detectTapGestures { tap ->
                            val hit = sheet.placements.firstOrNull { p ->
                                val px = lastOriginX + p.xMm.toFloat() * lastScale
                                val py = lastOriginY + p.yMm.toFloat() * lastScale
                                val pw = p.placedLengthMm.toFloat() * lastScale
                                val ph = p.placedWidthMm.toFloat() * lastScale
                                tap.x in px..(px + pw) && tap.y in py..(py + ph)
                            }
                            if (hit != null) onHighlight(hit.placementKey)
                        }
                    }
            ) {
                val padLeft = 10.dp.toPx()
                val padRight = 38.dp.toPx()
                val padTop = 22.dp.toPx()
                val padBottom = 10.dp.toPx()

                val availW = (size.width - padLeft - padRight).coerceAtLeast(40f)
                val availH = (size.height - padTop - padBottom).coerceAtLeast(40f)
                val scale = minOf(
                    availW / sheet.sheetLengthMm.toFloat(),
                    availH / sheet.sheetWidthMm.toFloat()
                )
                val drawW = sheet.sheetLengthMm.toFloat() * scale
                val drawH = sheet.sheetWidthMm.toFloat() * scale
                val originX = padLeft + (availW - drawW) * 0.5f
                val originY = padTop + (availH - drawH) * 0.5f

                lastOriginX = originX
                lastOriginY = originY
                lastScale = scale

                // Outer Length ruler above sheet
                val rulerY = originY - 10.dp.toPx()
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(originX, rulerY),
                    end = Offset(originX + drawW, rulerY),
                    strokeWidth = 1.4f
                )
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(originX, rulerY - 4f),
                    end = Offset(originX, originY - 2f),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(originX + drawW, rulerY - 4f),
                    end = Offset(originX + drawW, originY - 2f),
                    strokeWidth = 1.2f
                )
                val topDimMeasured = textMeasurer.measure(
                    text = AnnotatedString(sheetLengthLabel),
                    style = TextStyle(
                        color = onSurfaceVarColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                val topLabelX = originX + (drawW - topDimMeasured.size.width) * 0.5f
                drawRect(
                    color = sheetBg.copy(alpha = 0.85f),
                    topLeft = Offset(topLabelX - 4f, rulerY - topDimMeasured.size.height * 0.5f),
                    size = Size(topDimMeasured.size.width + 8f, topDimMeasured.size.height.toFloat())
                )
                drawText(
                    topDimMeasured,
                    topLeft = Offset(topLabelX, rulerY - topDimMeasured.size.height * 0.5f)
                )

                // Outer Width ruler on right edge
                val rulerX = originX + drawW + 8.dp.toPx()
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(rulerX, originY),
                    end = Offset(rulerX, originY + drawH),
                    strokeWidth = 1.4f
                )
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(originX + drawW + 2f, originY),
                    end = Offset(rulerX + 4f, originY),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = onSurfaceVarColor.copy(alpha = 0.65f),
                    start = Offset(originX + drawW + 2f, originY + drawH),
                    end = Offset(rulerX + 4f, originY + drawH),
                    strokeWidth = 1.2f
                )
                val sideDimMeasured = textMeasurer.measure(
                    text = AnnotatedString(sheetWidthLabel),
                    style = TextStyle(
                        color = onSurfaceVarColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                drawText(
                    sideDimMeasured,
                    topLeft = Offset(
                        (rulerX + 4.dp.toPx()).coerceAtMost(size.width - sideDimMeasured.size.width - 1f),
                        originY + (drawH - sideDimMeasured.size.height) * 0.5f
                    )
                )

                // Sheet base fill
                drawRect(
                    color = sheetBg,
                    topLeft = Offset(originX, originY),
                    size = Size(drawW, drawH)
                )

                // Subtle lengthwise sheet grain guide lines + small directional arrow
                var grainY = originY + 14f
                while (grainY < originY + drawH - 6f) {
                    drawLine(
                        color = primaryColor.copy(alpha = 0.09f),
                        start = Offset(originX + 4f, grainY),
                        end = Offset(originX + drawW - 4f, grainY),
                        strokeWidth = 1f
                    )
                    grainY += 18f
                }

                // Hatched usable offcut rectangles (real leftover zones from guillotine packer)
                val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                sheet.offcutRects.forEach { off ->
                    val ox = originX + off.xMm.toFloat() * scale
                    val oy = originY + off.yMm.toFloat() * scale
                    val ow = off.lengthMm.toFloat() * scale
                    val oh = off.widthMm.toFloat() * scale
                    if (ow > 8f && oh > 8f) {
                        drawRect(
                            color = Color(0xFF64748B).copy(alpha = 0.12f),
                            topLeft = Offset(ox, oy),
                            size = Size(ow, oh)
                        )
                        clipRect(left = ox, top = oy, right = ox + ow, bottom = oy + oh) {
                            val step = 12f
                            var hx = ox - oh
                            while (hx < ox + ow + oh) {
                                drawLine(
                                    color = Color(0xFF64748B).copy(alpha = 0.24f),
                                    start = Offset(hx, oy + oh),
                                    end = Offset(hx + oh, oy),
                                    strokeWidth = 1.1f
                                )
                                hx += step
                            }
                        }
                        drawRect(
                            color = Color(0xFF64748B).copy(alpha = 0.45f),
                            topLeft = Offset(ox, oy),
                            size = Size(ow, oh),
                            style = Stroke(width = 1.2f, pathEffect = dashedEffect)
                        )
                        if (ow > 64f && oh > 28f) {
                            val offLabel = "$offcutTag\n${UnitConverter.format(off.lengthMm, uiState.activeUnit)} × ${UnitConverter.format(off.widthMm, uiState.activeUnit)}"
                            val offMeasured = textMeasurer.measure(
                                text = AnnotatedString(offLabel),
                                style = TextStyle(
                                    color = onSurfaceVarColor.copy(alpha = 0.85f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            clipRect(left = ox + 2f, top = oy + 2f, right = ox + ow - 2f, bottom = oy + oh - 2f) {
                                drawText(
                                    offMeasured,
                                    topLeft = Offset(
                                        ox + (ow - offMeasured.size.width) * 0.5f,
                                        oy + (oh - offMeasured.size.height) * 0.5f
                                    )
                                )
                            }
                        }
                    }
                }

                // Dashed edge-trim margin guide
                val trimPx = sheet.edgeTrimMm.toFloat() * scale
                if (trimPx > 0.5f) {
                    drawRect(
                        color = primaryColor.copy(alpha = 0.45f),
                        topLeft = Offset(originX + trimPx, originY + trimPx),
                        size = Size((drawW - 2 * trimPx).coerceAtLeast(1f), (drawH - 2 * trimPx).coerceAtLeast(1f)),
                        style = Stroke(width = 1.3f, pathEffect = dashedEffect)
                    )
                }

                // Placed panels
                sheet.placements.forEachIndexed { idx, p ->
                    val px = originX + p.xMm.toFloat() * scale
                    val py = originY + p.yMm.toFloat() * scale
                    val pw = p.placedLengthMm.toFloat() * scale
                    val ph = p.placedWidthMm.toFloat() * scale
                    val isCut = p.placementKey in completedKeys
                    val isHighlighted = p.placementKey == highlightedKey
                    val baseColor = colorForPlacement(p)

                    // Base part color fill
                    drawRect(
                        color = if (isCut) Color(0xFF16A34A).copy(alpha = 0.36f) else baseColor.copy(alpha = 0.84f),
                        topLeft = Offset(px, py),
                        size = Size(pw, ph)
                    )

                    // Grain direction lines aligned horizontally with the 8 ft sheet X-axis for locked parts
                    if (p.grainDirection != GrainDirection.NONE && ph > 12f && pw > 16f) {
                        clipRect(left = px + 2f, top = py + 2f, right = px + pw - 2f, bottom = py + ph - 2f) {
                            var gy = py + 7f
                            val grainColor = if (isCut) Color(0xFF14532D).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.26f)
                            while (gy < py + ph - 3f) {
                                drawLine(
                                    color = grainColor,
                                    start = Offset(px + 3f, gy),
                                    end = Offset(px + pw - 3f, gy),
                                    strokeWidth = 1.2f
                                )
                                gy += 10f
                            }
                            // Small directional grain arrow near top edge of locked panels
                            if (pw > 40f && ph > 22f) {
                                val ay = py + 6f
                                val axStart = px + 6f
                                val axEnd = (px + 24f).coerceAtMost(px + pw - 6f)
                                val arrowColor = if (isCut) Color(0xFF14532D).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.65f)
                                drawLine(
                                    color = arrowColor,
                                    start = Offset(axStart, ay),
                                    end = Offset(axEnd, ay),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                                val tip = Path().apply {
                                    moveTo(axEnd, ay)
                                    lineTo(axEnd - 4f, ay - 2.6f)
                                    lineTo(axEnd - 4f, ay + 2.6f)
                                    close()
                                }
                                drawPath(tip, color = arrowColor)
                            }
                        }
                    }

                    // Diagonal cut-done hatch overlay for cut pieces
                    if (isCut) {
                        clipRect(left = px, top = py, right = px + pw, bottom = py + ph) {
                            val step = 16f
                            var hx = px - ph
                            while (hx < px + pw + ph) {
                                drawLine(
                                    color = Color(0xFF14532D).copy(alpha = 0.40f),
                                    start = Offset(hx, py + ph),
                                    end = Offset(hx + ph, py),
                                    strokeWidth = 1.8f
                                )
                                hx += step
                            }
                        }
                    }

                    // Crisp outline (highlighted dark ring if selected)
                    drawRect(
                        color = when {
                            isHighlighted -> Color(0xFF111827)
                            isCut -> Color(0xFF15803D)
                            else -> Color(0xFF1F2937).copy(alpha = 0.85f)
                        },
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        style = Stroke(width = if (isHighlighted) 5f else 1.8f)
                    )

                    // Label (#index + optional rotated icon + check mark + L×W dimensions when room permits)
                    if (pw > 24f && ph > 16f) {
                        val badge = buildString {
                            append("#${idx + 1}")
                            if (p.rotated) append(" ↻")
                            if (isCut) append(" ✓")
                        }
                        val dimStr = "${UnitConverter.format(p.placedLengthMm, uiState.activeUnit)} × ${UnitConverter.format(p.placedWidthMm, uiState.activeUnit)}"
                        val labelText = when {
                            pw > 102f && ph > 44f -> "$badge ${p.partName.take(12)}\n$dimStr"
                            pw > 78f && ph > 34f -> "$badge\n$dimStr"
                            else -> badge
                        }
                        val measured = textMeasurer.measure(
                            text = AnnotatedString(labelText),
                            style = TextStyle(
                                color = if (isCut) Color(0xFF052E16) else Color.White,
                                fontSize = if (pw > 78f) 9.sp else 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 11.sp
                            )
                        )
                        val tx = px + ((pw - measured.size.width) / 2f).coerceAtLeast(2f)
                        val ty = py + ((ph - measured.size.height) / 2f).coerceAtLeast(2f)
                        clipRect(left = px + 2f, top = py + 2f, right = px + pw - 2f, bottom = py + ph - 2f) {
                            drawText(measured, topLeft = Offset(tx, ty))
                        }
                    }
                }

                // Crisp outer sheet boundary drawn last so corners stay sharp
                drawRect(
                    color = primaryColor,
                    topLeft = Offset(originX, originY),
                    size = Size(drawW, drawH),
                    style = Stroke(width = 2.6f)
                )
            }
        }

        // Compact visual legend row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DiagramLegendItem(
                label = stringResource(R.string.sheet_legend_grain_locked),
                swatchColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                isDashed = false,
                symbol = "→"
            )
            DiagramLegendItem(
                label = stringResource(R.string.sheet_legend_rotated),
                swatchColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f),
                isDashed = false,
                symbol = "↻"
            )
            DiagramLegendItem(
                label = stringResource(R.string.sheet_legend_cut),
                swatchColor = Color(0xFF16A34A).copy(alpha = 0.45f),
                isDashed = false,
                symbol = "✓"
            )
            DiagramLegendItem(
                label = stringResource(R.string.sheet_legend_offcut),
                swatchColor = Color(0xFF64748B).copy(alpha = 0.25f),
                isDashed = true,
                symbol = null
            )
            DiagramLegendItem(
                label = stringResource(R.string.sheet_legend_trim),
                swatchColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                isDashed = true,
                symbol = null
            )
        }

        // Color-matched interactive cut checklist rows
        val partById = remember(uiState.design?.parts) {
            uiState.design?.parts?.associateBy { it.id }.orEmpty()
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sheet.placements.forEachIndexed { idx, p ->
                val lStr = UnitConverter.format(p.placedLengthMm, uiState.activeUnit)
                val wStr = UnitConverter.format(p.placedWidthMm, uiState.activeUnit)
                val isCut = p.placementKey in completedKeys
                val isHighlighted = p.placementKey == highlightedKey
                val swatchColor = colorForPlacement(p)
                val part = partById[p.partId]
                val edgeSummary = part?.takeIf { it.edgeBanding.hasAnyEdge() }?.let { ep ->
                    val stripShort = EdgeBandingCatalog.findById(ep.edgeBanding.bandMaterialId)?.shortName
                        ?: ep.edgeBanding.bandMaterialId
                    val thickLabel = EdgeBandingCatalog.formatThicknessLabel(
                        EdgeBandingCatalog.resolvedThicknessMm(ep.edgeBanding, ratesMap)
                    )
                    val stripDisplay = if (thickLabel in stripShort) stripShort else "$stripShort $thickLabel"
                    val pieceMeters = ep.edgeBanding.bandedLengthMeters(ep.lengthMm, ep.widthMm)
                    "Edge: ${ep.edgeBanding.shortEdgesCode()} • $stripDisplay (${String.format(Locale.ENGLISH, "%.2f", pieceMeters)} m)"
                }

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
                                val grainStatusText = when (part?.grainDirection ?: p.grainDirection) {
                                    GrainDirection.ALONG_LENGTH -> stringResource(R.string.cut_grain_status_vertical)
                                    GrainDirection.ALONG_WIDTH -> stringResource(R.string.cut_grain_status_horizontal)
                                    GrainDirection.NONE -> stringResource(R.string.cut_grain_status_auto)
                                }
                                Text(
                                    text = "$lStr × $wStr" + if (p.rotated) "  •  Rotated 90° ↻" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (p.rotated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = grainStatusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                if (edgeSummary != null) {
                                    Text(
                                        text = edgeSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                val activeJoint = part?.jointType ?: p.jointType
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

                        if (part != null) {
                            PartGrainToggleRow(
                                part = part,
                                onUpdatePartGrain = onUpdatePartGrain
                            )
                            if (supportsWoodJointType(part)) {
                                PartJointToggleRow(
                                    part = part,
                                    onUpdatePartJoint = onUpdatePartJoint
                                )
                            }
                        }

                        if (part != null && EdgeBandingCatalog.supportsEdgeBanding(part)) {
                            val eb = part.edgeBanding
                            val activeThickness = EdgeBandingCatalog.resolvedThicknessMm(eb, ratesMap)
                            val isPvc = EdgeBandingCatalog.inferStripType(eb.bandMaterialId) == EdgeStripType.PVC
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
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
                                    val isSelected = eb.hasAnyEdge() && isPvc &&
                                        kotlin.math.abs(activeThickness - thickOpt) < 0.08
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            val updated = EdgeBandingCatalog.applyPvcThickness(
                                                current = eb,
                                                thicknessMm = thickOpt,
                                                enableDefaultSidesIfNone = true
                                            )
                                            onUpdatePartEdgeBanding(part.id, updated)
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.edge_pvc_thickness_option, optTag),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag("cut_eb_thick_${part.id}_$optTag")
                                    )
                                }
                                if (eb.hasAnyEdge()) {
                                    listOf(
                                        Triple("T", eb.top, { e: EdgeBandingSpec -> e.copy(top = !e.top) }),
                                        Triple("B", eb.bottom, { e: EdgeBandingSpec -> e.copy(bottom = !e.bottom) }),
                                        Triple("L", eb.left, { e: EdgeBandingSpec -> e.copy(left = !e.left) }),
                                        Triple("R", eb.right, { e: EdgeBandingSpec -> e.copy(right = !e.right) })
                                    ).forEach { (code, checked, toggleFn) ->
                                        FilterChip(
                                            selected = checked,
                                            onClick = { onUpdatePartEdgeBanding(part.id, toggleFn(eb)) },
                                            label = { Text(code, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("cut_eb_side_${part.id}_$code")
                                        )
                                    }
                                    AssistChip(
                                        onClick = {
                                            onUpdatePartEdgeBanding(
                                                part.id,
                                                eb.copy(top = false, bottom = false, left = false, right = false)
                                            )
                                        },
                                        label = {
                                            Text(
                                                stringResource(R.string.edge_pvc_none),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("cut_eb_clear_${part.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartGrainToggleRow(
    part: WoodPart,
    onUpdatePartGrain: (String, GrainDirection) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.cut_grain_direction_label) + ":",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FilterChip(
            selected = part.grainDirection == GrainDirection.ALONG_LENGTH,
            onClick = { onUpdatePartGrain(part.id, GrainDirection.ALONG_LENGTH) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.cut_grain_vertical),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier.testTag("cut_grain_vertical_${part.id}")
        )
        FilterChip(
            selected = part.grainDirection == GrainDirection.ALONG_WIDTH,
            onClick = { onUpdatePartGrain(part.id, GrainDirection.ALONG_WIDTH) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.cut_grain_horizontal),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier.testTag("cut_grain_horizontal_${part.id}")
        )
        FilterChip(
            selected = part.grainDirection == GrainDirection.NONE,
            onClick = { onUpdatePartGrain(part.id, GrainDirection.NONE) },
            label = {
                Text(
                    text = stringResource(R.string.cut_grain_auto),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier.testTag("cut_grain_auto_${part.id}")
        )
    }
}

@Composable
internal fun PartJointToggleRow(
    part: WoodPart,
    onUpdatePartJoint: (String, JointType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.joint_type_label) + ":",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        JointCatalog.allTypes.forEach { joint ->
            val selected = part.jointType == joint
            FilterChip(
                selected = selected,
                onClick = { onUpdatePartJoint(part.id, joint) },
                label = {
                    Text(
                        text = woodJointLabel(joint),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cut_joint_${part.id}_${joint.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun DiagramLegendItem(
    label: String,
    swatchColor: Color,
    isDashed: Boolean,
    symbol: String?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(swatchColor)
                .then(
                    if (isDashed) {
                        Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            RoundedCornerShape(3.dp)
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (symbol != null) {
                Text(
                    text = symbol,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

