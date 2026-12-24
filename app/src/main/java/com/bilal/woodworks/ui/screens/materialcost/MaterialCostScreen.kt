package com.bilal.woodworks.ui.screens.materialcost

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.model.FinishType
import com.bilal.woodworks.domain.model.LabourMode
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaterialCostScreen(
    uiState: EditorUiState,
    settings: AppSettings,
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onOpenCuttingLayout: () -> Unit,
    onOpenQuotation: () -> Unit
) {
    val design = uiState.design
    val cost = uiState.costBreakdown
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val quoteSavedMsg = stringResource(R.string.quotation_saved_msg)
    val glass = LocalGlassStyle.current

    Scaffold(
        modifier = Modifier.glassAmbientBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = glass.barColor,
                    scrolledContainerColor = glass.barColor
                ),
                title = { Text(stringResource(R.string.material_cost_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (design == null || cost == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val cur = settings.currencySymbol
        var cs by remember(design.costSettings) { mutableStateOf(design.costSettings) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cost.missingRateNames.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth().testTag("missing_rates_warning_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.missing_rates_warning_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.missing_rates_warning_body,
                                    cost.missingRateNames.joinToString(", ")
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Solid Wood Section
            if (cost.solidWoodLines.isNotEmpty()) {
                SectionCard(title = stringResource(R.string.solid_wood_section)) {
                    cost.solidWoodLines.forEach { line ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(line.materialName, fontWeight = FontWeight.Medium)
                                Text("$cur ${line.cost.roundToInt()}", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Net: ${String.format("%.2f", line.netCft)} CFT  +  ${line.wastagePercent.roundToInt()}% wastage = ${String.format("%.2f", line.billableCft)} CFT @ $cur ${line.ratePerCft.roundToInt()}/CFT",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            var wastText by remember(line.materialId, line.wastagePercent) {
                                mutableStateOf(formatCostDecimal(line.wastagePercent))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = wastText,
                                    onValueChange = {
                                        wastText = it
                                        it.toDoubleOrNull()?.let { w ->
                                            val updatedMap = cs.solidWoodWastageOverrides + (line.materialId to w.coerceIn(0.0, 50.0))
                                            cs = cs.copy(solidWoodWastageOverrides = updatedMap)
                                            viewModel.updateCostSettings(cs)
                                        }
                                    },
                                    label = { Text(stringResource(R.string.wastage_percent)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.width(130.dp)
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    }
                }
            }

            // Sheet Materials (Whole sheets from Optimiser)
            if (cost.sheetLines.isNotEmpty()) {
                SectionCard(title = stringResource(R.string.sheet_section)) {
                    cost.sheetLines.forEach { sheet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${sheet.materialName} (${sheet.thicknessMm.roundToInt()}mm)", fontWeight = FontWeight.Medium)
                                Text(
                                    "${sheet.sheetsRequired} sheets @ $cur ${sheet.ratePerSheet.roundToInt()}  •  Leftover ${String.format("%.1f", sheet.leftoverSqFt)} sq ft",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("$cur ${sheet.cost.roundToInt()}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    TextButton(onClick = onOpenCuttingLayout) {
                        Text(stringResource(R.string.cutting_layout_btn))
                    }
                }
            }

            // Edge Banding (PVC / Wood Veneer in Linear Meters)
            if (cost.edgeBandingLines.isNotEmpty() || cost.edgeBandingMeters > 0.0) {
                SectionCard(title = stringResource(R.string.edge_banding_meters_section)) {
                    cost.edgeBandingLines.forEach { ebLine ->
                        val typeTag = EdgeBandingCatalog.stripTypeLabel(ebLine.stripType)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(ebLine.materialName, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "$typeTag • ${String.format("%.2f", ebLine.linearMeters)} m (${String.format("%.1f", ebLine.runningFeet)} RFT) @ $cur ${ebLine.ratePerMeter.roundToInt()}/m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("$cur ${ebLine.cost.roundToInt()}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.edge_banding_total_meters)} (${String.format("%.2f", cost.edgeBandingMeters)} m)",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("$cur ${cost.edgeBandingCost.roundToInt()}", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Linear PVC Gola & Trim Profiles (RFT)
            if (cost.trimLines.isNotEmpty()) {
                SectionCard(title = stringResource(R.string.trim_profiles_section)) {
                    cost.trimLines.forEach { tr ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tr.materialName, fontWeight = FontWeight.Medium)
                                Text(
                                    "Net ${String.format("%.1f", tr.netRft)} RFT + ${tr.wastagePercent.roundToInt()}% = ${String.format("%.1f", tr.billableRft)} RFT @ $cur ${tr.ratePerRft.roundToInt()}/RFT",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("$cur ${tr.cost.roundToInt()}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            // Hardware
            SectionCard(title = stringResource(R.string.hardware_section)) {
                cost.hardwareLines.forEach { hw ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(hw.item.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "@ $cur ${hw.unitRate.roundToInt()} = $cur ${hw.cost.roundToInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.overrideHardwareQty(hw.item.id, hw.item.quantity - 1) },
                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "-")
                            }
                            Text("${hw.item.quantity}", fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { viewModel.overrideHardwareQty(hw.item.id, hw.item.quantity + 1) },
                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "+")
                            }
                        }
                    }
                }
                if (design.hardwareAttachments.isNotEmpty()) {
                    val partNames = remember(design.parts) { design.parts.associate { it.id to it.name } }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        text = stringResource(R.string.cost_sheet_panel_attachments_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    design.hardwareAttachments.forEach { att ->
                        val partLabel = partNames[att.partId] ?: att.partId
                        val edgeLabel = com.bilal.woodworks.domain.model.HardwareJoineryCatalog.edgeDisplayLabel(att.edge)
                        Text(
                            text = "• $partLabel: ${att.name} ($edgeLabel) × ${att.quantity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.quotation_hardware_total_label), fontWeight = FontWeight.SemiBold)
                    Text("$cur ${cost.hardwareTotalCost.roundToInt()}", fontWeight = FontWeight.Bold)
                }
            }

            // Finishing
            SectionCard(title = stringResource(R.string.finishing_section)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FinishType.entries.forEach { ft ->
                        val rateId = when (ft) {
                            FinishType.POLISH -> "finish_polish"
                            FinishType.PAINT -> "finish_paint"
                            FinishType.LACQUER -> "finish_lacquer"
                            FinishType.NONE -> "none"
                        }
                        FilterChip(
                            selected = design.finishingSpec.finishType == ft,
                            onClick = {
                                viewModel.updateFinishingSpec(design.finishingSpec.copy(finishType = ft, rateId = rateId))
                            },
                            label = { Text(ft.name, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${String.format("%.1f", cost.finishingSqFt)} sq ft @ $cur ${cost.finishingRatePerSqFt.roundToInt()}")
                    Text("$cur ${cost.finishingCost.roundToInt()}", fontWeight = FontWeight.Bold)
                }
            }

            // Labour, Transport, Profit, Discount
            SectionCard(title = stringResource(R.string.labour_section)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        LabourMode.FIXED to R.string.labour_mode_fixed,
                        LabourMode.PER_SQFT to R.string.labour_mode_sqft,
                        LabourMode.PER_DAY to R.string.labour_mode_day
                    ).forEach { (mode, resId) ->
                        FilterChip(
                            selected = cs.labourMode == mode,
                            onClick = {
                                cs = cs.copy(labourMode = mode)
                                viewModel.updateCostSettings(cs)
                            },
                            label = { Text(stringResource(resId), maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericCostField(
                        label = "Labour Rate",
                        value = cs.labourRate,
                        onValueChange = {
                            cs = cs.copy(labourRate = it)
                            viewModel.updateCostSettings(cs)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (cs.labourMode == LabourMode.PER_DAY) {
                        NumericCostField(
                            label = "Days",
                            value = cs.labourDays,
                            onValueChange = {
                                cs = cs.copy(labourDays = it)
                                viewModel.updateCostSettings(cs)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericCostField(
                        label = stringResource(R.string.transport_charges),
                        value = cs.transportCharge,
                        onValueChange = {
                            cs = cs.copy(transportCharge = it)
                            viewModel.updateCostSettings(cs)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NumericCostField(
                        label = stringResource(R.string.other_charges),
                        value = cs.otherCharges,
                        onValueChange = {
                            cs = cs.copy(otherCharges = it)
                            viewModel.updateCostSettings(cs)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericCostField(
                        label = stringResource(R.string.profit_percent),
                        value = cs.profitPercent,
                        onValueChange = {
                            cs = cs.copy(profitPercent = it)
                            viewModel.updateCostSettings(cs)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NumericCostField(
                        label = stringResource(R.string.discount_amount),
                        value = cs.discountAmount,
                        onValueChange = {
                            cs = cs.copy(discountAmount = it)
                            viewModel.updateCostSettings(cs)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Breakdown Summary Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                border = glass.borderStroke(1.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.subtotal_label), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$cur ${cost.baseSubtotal.roundToInt()}", fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${stringResource(R.string.profit_percent)} (${cost.profitPercent.roundToInt()}%)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$cur ${cost.profitAmount.roundToInt()}", fontWeight = FontWeight.SemiBold)
                    }
                    if (cost.discountAmount > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.discount_amount), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("- $cur ${cost.discountAmount.roundToInt()}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Bold Filled Grand Total Banner
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.final_total_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "$cur ${cost.finalTotal.roundToInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenCuttingLayout,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    Text(
                        stringResource(R.string.cutting_layout_title),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onOpenQuotation,
                    shape = RoundedCornerShape(24.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    Text(
                        stringResource(R.string.quotation_btn),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    scope.launch {
                        viewModel.saveQuotationSnapshot(settings.defaultTerms)
                        snackbarHostState.showSnackbar(quoteSavedMsg)
                    }
                },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("save_quotation_snapshot_btn")
            ) {
                Icon(Icons.Default.BookmarkAdded, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.save_quotation_snapshot),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val glass = LocalGlassStyle.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.borderStroke(1.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NumericCostField(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(value) { mutableStateOf(formatCostDecimal(value)) }
    val glass = LocalGlassStyle.current
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            it.toDoubleOrNull()?.let(onValueChange)
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = glass.cardColor,
            unfocusedContainerColor = glass.subtleColor
        ),
        modifier = modifier
    )
}

private fun formatCostDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
