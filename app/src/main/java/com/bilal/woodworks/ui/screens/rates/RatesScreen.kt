package com.bilal.woodworks.ui.screens.rates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.ui.components.ExpressiveSingleDrumField
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import java.math.BigDecimal
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RatesScreen(
    settings: AppSettings,
    rates: List<MaterialRateEntity>,
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MaterialCategory?>(null) }
    var editingRate by remember { mutableStateOf<MaterialRateEntity?>(null) }
    var showAddRateDialog by remember { mutableStateOf(false) }
    var deletingRate by remember { mutableStateOf<MaterialRateEntity?>(null) }
    val glass = LocalGlassStyle.current

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val customCount = remember(rates) { rates.count { !it.isSampleRate } }

    val filteredRates = remember(rates, q, selectedCategory) {
        rates.filter { item ->
            val catOk = selectedCategory == null || item.category == selectedCategory
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            item.name.contains(q, ignoreCase = true) ||
                item.nameUrdu.contains(q, ignoreCase = true) ||
                item.category.name.contains(q, ignoreCase = true) ||
                item.unit.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddRateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_custom_rate), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("rates_add_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("rates_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header
            item(key = "rates_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("rates_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (glass.enabled) 0.85f else 1f),
                        shape = RoundedCornerShape(16.dp),
                        border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rates_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.rates_screen_subtitle, rates.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Summary KPI Strip
            item(key = "rates_kpi_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RateKpiCard(
                        label = stringResource(R.string.rates_stat_total),
                        value = rates.size.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RateKpiCard(
                        label = stringResource(R.string.rates_stat_custom),
                        value = customCount.toString(),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    RateKpiCard(
                        label = stringResource(R.string.rates_stat_currency),
                        value = settings.currencySymbol.ifBlank { "Rs" },
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Market Rates Disclaimer Banner
            item(key = "rates_disclaimer") {
                Surface(
                    color = glass.subtleColor,
                    shape = RoundedCornerShape(20.dp),
                    border = glass.borderStroke(1.dp, subtle = true),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.sample_rates_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Search Bar
            item(key = "rates_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.rates_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_cancel))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glass.cardColor,
                        unfocusedContainerColor = glass.subtleColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rates_search_input")
                )
            }

            // Category Filter Chips
            item(key = "rates_categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.rates_filter_all), maxLines = 1, softWrap = false) }
                    )
                    val categories = listOf(
                        MaterialCategory.SOLID_WOOD to R.string.rates_filter_wood,
                        MaterialCategory.SHEET to R.string.rates_filter_sheet,
                        MaterialCategory.HARDWARE to R.string.rates_filter_hardware,
                        MaterialCategory.GLASS to R.string.rates_filter_glass,
                        MaterialCategory.MIRROR to R.string.rates_filter_mirror,
                        MaterialCategory.JALI to R.string.rates_filter_jali,
                        MaterialCategory.FINISHING to R.string.rates_filter_finishing
                    )
                    categories.forEach { (cat, labelRes) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            // Empty State
            if (filteredRates.isEmpty()) {
                item(key = "rates_empty") {
                    Surface(
                        color = glass.cardColor,
                        shape = RoundedCornerShape(24.dp),
                        border = glass.borderStroke(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.rates_empty_search),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredRates,
                    key = { _, rate -> "rate_card_${rate.id}" },
                    contentType = { _, _ -> "rate_card" }
                ) { _, rate ->
                    RateItemCard(
                        rate = rate,
                        isUrdu = settings.isUrdu,
                        currencySymbol = settings.currencySymbol.ifBlank { "Rs" },
                        onEdit = { editingRate = rate },
                        onDelete = { deletingRate = rate }
                    )
                }
            }
        }
    }

    // Edit Rate Dialog
    editingRate?.let { rate ->
        var rateStr by remember(rate.id) { mutableStateOf(formatRateDecimal(rate.rate)) }
        var wastageStr by remember(rate.id) { mutableStateOf(formatRateDecimal(rate.wastagePercent)) }
        var thickStr by remember(rate.id) { mutableStateOf(formatRateDecimal(rate.defaultThicknessMm)) }
        var colorHex by remember(rate.id) { mutableLongStateOf(rate.colorHex) }
        val factoryHex = MaterialColorCatalog.factoryDefaultHex(rate.id, rate.category)
        AlertDialog(
            onDismissRequest = { editingRate = null },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(if (settings.isUrdu) rate.nameUrdu else rate.name)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(stringResource(R.string.rate_with_unit_label, settings.currencySymbol.ifBlank { "Rs" }, rate.unit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (rate.category == MaterialCategory.SOLID_WOOD) {
                        OutlinedTextField(
                            value = wastageStr,
                            onValueChange = { wastageStr = it },
                            label = { Text(stringResource(R.string.wastage_percent)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (rate.category != MaterialCategory.HARDWARE && rate.category != MaterialCategory.FINISHING) {
                        ExpressiveSingleDrumField(
                            label = stringResource(R.string.as_default_thickness_label),
                            value = thickStr.toDoubleOrNull() ?: rate.defaultThicknessMm,
                            minValue = 1.0,
                            maxValue = 150.0,
                            step = 0.5,
                            unitSuffix = "mm",
                            allowDecimal = true,
                            onValueChange = { thickStr = if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it) },
                            testTag = "rates_edit_thickness_drum",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider()
                    MaterialColorSelectorBlock(
                        category = rate.category,
                        currentColorHex = colorHex,
                        defaultColorHex = factoryHex,
                        isUsingCustomPartOverride = false,
                        onSelectColorHex = { colorHex = it },
                        onResetDefault = { colorHex = factoryHex }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMaterialRate(
                        rate.copy(
                            rate = rateStr.toDoubleOrNull() ?: rate.rate,
                            wastagePercent = wastageStr.toDoubleOrNull() ?: rate.wastagePercent,
                            defaultThicknessMm = thickStr.toDoubleOrNull() ?: rate.defaultThicknessMm,
                            colorHex = colorHex
                        )
                    )
                    editingRate = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingRate = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    // Add Custom Rate Dialog
    if (showAddRateDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(MaterialCategory.SOLID_WOOD) }
        var unitOverride by remember(category) {
            mutableStateOf(
                when (category) {
                    MaterialCategory.SOLID_WOOD -> "CFT"
                    MaterialCategory.SHEET -> "SHEET"
                    MaterialCategory.HARDWARE -> "PIECE"
                    MaterialCategory.FINISHING -> "SQFT"
                    else -> "SQFT"
                }
            )
        }
        var rateStr by remember { mutableStateOf("") }
        var thickStr by remember { mutableStateOf("25.4") }
        var colorHex by remember(category) {
            mutableLongStateOf(MaterialColorCatalog.factoryDefaultHex("custom", category))
        }

        AlertDialog(
            onDismissRequest = { showAddRateDialog = false },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.add_custom_rate))
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.as_material_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            MaterialCategory.SOLID_WOOD,
                            MaterialCategory.SHEET,
                            MaterialCategory.GLASS,
                            MaterialCategory.MIRROR,
                            MaterialCategory.JALI,
                            MaterialCategory.HARDWARE,
                            MaterialCategory.FINISHING
                        ).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.name.replace('_', ' '), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = unitOverride,
                        onValueChange = { unitOverride = it.uppercase(Locale.ROOT) },
                        label = { Text(stringResource(R.string.rates_unit_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(stringResource(R.string.rate_currency_label, settings.currencySymbol.ifBlank { "Rs" })) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExpressiveSingleDrumField(
                        label = stringResource(R.string.as_default_thickness_label),
                        value = thickStr.toDoubleOrNull() ?: 25.4,
                        minValue = 1.0,
                        maxValue = 150.0,
                        step = 0.5,
                        unitSuffix = "mm",
                        allowDecimal = true,
                        onValueChange = { thickStr = if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it) },
                        testTag = "rates_add_thickness_drum",
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    val factoryHex = MaterialColorCatalog.factoryDefaultHex("custom", category)
                    MaterialColorSelectorBlock(
                        category = category,
                        currentColorHex = colorHex,
                        defaultColorHex = factoryHex,
                        isUsingCustomPartOverride = false,
                        onSelectColorHex = { colorHex = it },
                        onResetDefault = { colorHex = factoryHex }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && (rateStr.toDoubleOrNull() ?: 0.0) >= 0.0,
                    onClick = {
                        viewModel.addCustomRate(
                            name = name,
                            category = category,
                            unit = unitOverride.ifBlank { "PIECE" },
                            rate = rateStr.toDoubleOrNull() ?: 0.0,
                            thicknessMm = thickStr.toDoubleOrNull() ?: 19.0,
                            colorHex = colorHex
                        )
                        showAddRateDialog = false
                    }
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddRateDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    // Delete Confirmation Dialog
    deletingRate?.let { rate ->
        val displayName = if (settings.isUrdu) rate.nameUrdu else rate.name
        AlertDialog(
            onDismissRequest = { deletingRate = null },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.rates_delete_title))
            },
            text = { Text(stringResource(R.string.rates_delete_msg, displayName)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMaterialRate(rate.id)
                        deletingRate = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingRate = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun RateKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassStyle.current
    Surface(
        color = glass.cardColor,
        shape = RoundedCornerShape(22.dp),
        border = glass.borderStroke(1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RateItemCard(
    rate: MaterialRateEntity,
    isUrdu: Boolean,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val swatchColor = remember(rate.colorHex) { Color(rate.colorHex) }
    val priceText = remember(currencySymbol, rate.rate, rate.unit) {
        "$currencySymbol ${formatRateDecimal(rate.rate)} / ${rate.unit}"
    }
    val categoryLabel = remember(rate.category) {
        rate.category.name.replace('_', ' ')
    }
    val glass = LocalGlassStyle.current
    Surface(
        onClick = onEdit,
        color = glass.cardColor,
        shape = RoundedCornerShape(22.dp),
        border = glass.borderStroke(1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_card_${rate.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(swatchColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isUrdu) rate.nameUrdu else rate.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (rate.isSampleRate) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.sample_rate_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (rate.category == MaterialCategory.SOLID_WOOD && rate.wastagePercent > 0.0) {
                    Text(
                        text = stringResource(R.string.rates_wastage_label, formatRateDecimal(rate.wastagePercent)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

private fun formatRateDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
