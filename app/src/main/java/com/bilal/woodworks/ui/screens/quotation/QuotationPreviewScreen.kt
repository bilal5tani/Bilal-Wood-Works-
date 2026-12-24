package com.bilal.woodworks.ui.screens.quotation

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.data.pdf.PdfQuotationGenerator
import com.bilal.woodworks.data.pdf.QuotationPdfType
import com.bilal.woodworks.domain.model.EdgeBandingCatalog
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.ExpressiveLoadingIndicator
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSegmented
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuotationPreviewScreen(
    uiState: EditorUiState,
    settings: AppSettings,
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val design = uiState.design
    val cost = uiState.costBreakdown
    val ratesMap by viewModel.ratesMap.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pdfType by remember { mutableStateOf(QuotationPdfType.CLIENT) }
    var terms by remember(settings.defaultTerms) { mutableStateOf(settings.defaultTerms) }
    var advanceInput by remember(uiState.advancePaid) {
        mutableStateOf(
            if (uiState.advancePaid % 1.0 == 0.0) uiState.advancePaid.toLong().toString()
            else java.math.BigDecimal.valueOf(uiState.advancePaid).stripTrailingZeros().toPlainString()
        )
    }
    var isGenerating by remember { mutableStateOf(false) }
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
                title = { Text(stringResource(R.string.quotation_preview_title)) },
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
                ExpressiveLoadingIndicator(size = 52.dp, contained = true)
            }
            return@Scaffold
        }

        val cur = settings.currencySymbol
        val advance = advanceInput.toDoubleOrNull() ?: 0.0
        val balance = (cost.finalTotal - advance).coerceAtLeast(0.0)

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
                    modifier = Modifier.fillMaxWidth().testTag("quotation_missing_rates_warning")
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

            // Mode Switcher: Client PDF vs Workshop PDF (Board 03 flat segmented)
            SettingsSegmented(
                options = listOf(
                    QuotationPdfType.CLIENT to stringResource(R.string.pdf_client_mode),
                    QuotationPdfType.WORKSHOP to stringResource(R.string.pdf_workshop_mode)
                ),
                selected = pdfType,
                onSelect = { pdfType = it },
                testTagPrefix = "pdf_mode_segment"
            )

            Text(
                text = if (pdfType == QuotationPdfType.CLIENT) stringResource(R.string.pdf_client_desc)
                else stringResource(R.string.pdf_workshop_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Preview Summary Card — high-contrast warm paper invoice sheet (Board 03)
            val paperBg = Color(0xFFFAF6F0)
            val paperInk = Color(0xFF2A1A0E)
            val paperMuted = Color(0xFF6B5342)
            val paperBorder = Color(0xFFD7C4AE)
            val paperAccent = Color(0xFF7A4A25)

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = paperBg,
                    contentColor = paperInk
                ),
                border = BorderStroke(1.dp, paperBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            settings.shopName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = paperInk,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = paperAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "REV ${uiState.designEntity?.revisionNumber ?: 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = paperAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "${settings.shopPhone} • ${settings.shopAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = paperMuted
                    )
                    HorizontalDivider(color = paperBorder)
                    Text(
                        design.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = paperInk
                    )
                    Text(
                        "W: ${UnitConverter.format(design.spec.overallWidthMm, uiState.activeUnit)} × " +
                            "H: ${UnitConverter.format(design.spec.overallHeightMm, uiState.activeUnit)} × " +
                            "D: ${UnitConverter.format(design.spec.overallDepthMm, uiState.activeUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = paperMuted
                    )
                    uiState.linkedClient?.let { c ->
                        Text(
                            "Client: ${c.name} (${c.phone})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = paperInk
                        )
                    }
                    HorizontalDivider(color = paperBorder)

                    if (pdfType == QuotationPdfType.CLIENT) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.final_total_label), fontWeight = FontWeight.Bold, color = paperInk)
                            Text("$cur ${cost.finalTotal.roundToInt()}", fontWeight = FontWeight.ExtraBold, color = paperAccent)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.advance_amount), color = paperMuted)
                            Text("$cur ${advance.roundToInt()}", color = paperInk, fontWeight = FontWeight.Medium)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.balance_amount), fontWeight = FontWeight.SemiBold, color = paperInk)
                            Text("$cur ${balance.roundToInt()}", fontWeight = FontWeight.Bold, color = paperInk)
                        }
                        if (cost.hardwareLines.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Text(
                                text = stringResource(R.string.quotation_hardware_included_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = paperInk
                            )
                            cost.hardwareLines.forEach { hw ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${hw.item.name.removeSuffix(" (Catalog)")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperMuted,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${hw.item.quantity} pcs",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = paperInk
                                    )
                                }
                            }
                        }
                        if (cost.edgeBandingLines.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.quotation_edge_banding_included),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = paperInk
                                )
                                Text(
                                    text = "${String.format("%.2f", cost.edgeBandingMeters)} m",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = paperAccent
                                )
                            }
                            cost.edgeBandingLines.forEach { ebLine ->
                                val typeLabel = EdgeBandingCatalog.stripTypeLabel(ebLine.stripType)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${ebLine.materialName} ($typeLabel)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperMuted,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${String.format("%.2f", ebLine.linearMeters)} m",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = paperInk
                                    )
                                }
                            }
                        }
                    } else {
                        Text("Cutting List Items: ${design.parts.size}", fontWeight = FontWeight.SemiBold, color = paperInk)
                        cost.sheetLines.forEach { s ->
                            Text("• ${s.materialName}: ${s.sheetsRequired} sheets", style = MaterialTheme.typography.bodySmall, color = paperInk)
                        }
                        cost.solidWoodLines.forEach { w ->
                            Text("• ${w.materialName}: ${String.format("%.2f", w.billableCft)} CFT", style = MaterialTheme.typography.bodySmall, color = paperInk)
                        }
                        cost.trimLines.forEach { t ->
                            Text("• ${t.materialName}: ${String.format("%.1f", t.billableRft)} RFT", style = MaterialTheme.typography.bodySmall, color = paperInk)
                        }

                        if (cost.edgeBandingLines.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.edge_banding_meters_section),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = paperInk
                                )
                                Text(
                                    text = "${String.format("%.2f", cost.edgeBandingMeters)} m • $cur ${cost.edgeBandingCost.roundToInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = paperAccent
                                )
                            }
                            cost.edgeBandingLines.forEach { ebLine ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${ebLine.materialName}: ${String.format("%.2f", ebLine.linearMeters)} m @ $cur ${ebLine.ratePerMeter.roundToInt()}/m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperInk,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$cur ${ebLine.cost.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperMuted
                                    )
                                }
                            }
                        }

                        if (cost.hardwareLines.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.quotation_hardware_bom_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = paperInk
                                )
                                Text(
                                    text = "$cur ${cost.hardwareTotalCost.roundToInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = paperAccent
                                )
                            }
                            cost.hardwareLines.forEach { hw ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${hw.item.name} × ${hw.item.quantity}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperInk,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$cur ${hw.cost.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = paperMuted
                                    )
                                }
                            }
                        }

                        if (design.hardwareAttachments.isNotEmpty()) {
                            val partNames = remember(design.parts) { design.parts.associate { it.id to it.name } }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Text(
                                text = stringResource(R.string.quotation_panel_schedule_title, design.hardwareAttachments.size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = paperInk
                            )
                            design.hardwareAttachments.forEach { att ->
                                val partLabel = partNames[att.partId] ?: att.partId
                                val edgeLabel = com.bilal.woodworks.domain.model.HardwareJoineryCatalog.edgeDisplayLabel(att.edge)
                                Text(
                                    text = "• $partLabel → ${att.name} ($edgeLabel) × ${att.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = paperMuted
                                )
                            }
                        }

                        val bandedParts = remember(design.parts) {
                            design.parts.filter { it.edgeBanding.hasAnyEdge() }
                        }
                        if (bandedParts.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = paperBorder)
                            Text(
                                text = stringResource(R.string.quotation_edge_schedule_title, bandedParts.size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = paperInk
                            )
                            bandedParts.forEach { part ->
                                val stripSpec = EdgeBandingCatalog.findById(part.edgeBanding.bandMaterialId)
                                val stripShort = stripSpec?.shortName ?: part.edgeBanding.bandMaterialId
                                val thickTag = EdgeBandingCatalog.formatThicknessLabel(
                                    EdgeBandingCatalog.resolvedThicknessMm(part.edgeBanding, ratesMap)
                                )
                                val stripLabel = if (thickTag in stripShort) stripShort else "$stripShort $thickTag"
                                val partMeters = part.edgeBanding.bandedLengthMeters(part.lengthMm, part.widthMm) * part.quantity
                                val qtyTag = if (part.quantity > 1) " ×${part.quantity}" else ""
                                Text(
                                    text = "• ${part.name}$qtyTag → ${part.edgeBanding.shortEdgesCode()} ($stripLabel) — ${String.format("%.2f", partMeters)} m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = paperMuted
                                )
                            }
                        }
                    }
                }
            }

            if (pdfType == QuotationPdfType.CLIENT) {
                // Side-by-side Advance Paid (paper) / Balance Due (flat tinted) cards (Board 03)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = paperBg, contentColor = paperInk),
                        border = BorderStroke(1.dp, paperBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.advance_amount),
                                style = MaterialTheme.typography.labelSmall,
                                color = paperMuted
                            )
                            Text(
                                text = "$cur ${advance.roundToInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = paperInk
                            )
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (glass.enabled) glass.accentTintColor else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.balance_amount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$cur ${balance.roundToInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = advanceInput,
                    onValueChange = { advanceInput = it },
                    label = { Text(stringResource(R.string.advance_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glass.cardColor,
                        unfocusedContainerColor = glass.subtleColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = terms,
                    onValueChange = { terms = it },
                    label = { Text(stringResource(R.string.terms_label)) },
                    minLines = 2,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glass.cardColor,
                        unfocusedContainerColor = glass.subtleColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    isGenerating = true
                    scope.launch {
                        // Freeze quotation snapshot first
                        viewModel.saveQuotationSnapshot(terms)
                        val pdfFile = withContext(Dispatchers.IO) {
                            PdfQuotationGenerator.generatePdf(
                                context = context,
                                pdfType = pdfType,
                                settings = settings,
                                design = design,
                                breakdown = cost,
                                cuttingResult = uiState.cuttingResult,
                                unitSystem = uiState.activeUnit,
                                client = uiState.linkedClient,
                                order = uiState.linkedOrder,
                                advancePaid = advance,
                                previewImagePath = uiState.designEntity?.previewImagePath,
                                terms = terms
                            )
                        }
                        isGenerating = false
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            pdfFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "${design.title} - ${settings.shopName}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.action_share)))
                    }
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(50),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("generate_share_pdf_btn")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.generate_and_share_pdf),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.Share, contentDescription = null)
                }
            }
        }
    }
}
