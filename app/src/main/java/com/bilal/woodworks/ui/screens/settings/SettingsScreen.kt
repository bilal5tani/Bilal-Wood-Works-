package com.bilal.woodworks.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.db.ShopRuleEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.JoineryConnectModeSelector
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.theme.ThemeMode
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    rates: List<MaterialRateEntity>,
    shopRules: List<ShopRuleEntity>,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val backupSuccessMsg = stringResource(R.string.backup_success)
    val restoreSuccessMsg = stringResource(R.string.restore_success)
    val restoreFailedTemplate = stringResource(R.string.restore_failed_msg)

    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var shopAddress by remember(settings.shopAddress) { mutableStateOf(settings.shopAddress) }
    var currency by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var terms by remember(settings.defaultTerms) { mutableStateOf(settings.defaultTerms) }
    var editingRate by remember { mutableStateOf<MaterialRateEntity?>(null) }
    var showAddRateDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val dir = File(context.filesDir, "shop").apply { mkdirs() }
                val dest = File(dir, "shop_logo.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                viewModel.updateShopProfile(shopName, shopPhone, shopAddress, currency, terms, dest.absolutePath)
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                snackbarHostState.showSnackbar(backupSuccessMsg)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (json != null) {
                    pendingRestoreJson = json
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Language & Theme & Units
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !settings.isUrdu,
                                onClick = { viewModel.setLanguage(false) },
                                label = { Text(stringResource(R.string.language_english), maxLines = 1, softWrap = false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("lang_en_chip")
                            )
                            FilterChip(
                                selected = settings.isUrdu,
                                onClick = { viewModel.setLanguage(true) },
                                label = { Text(stringResource(R.string.language_urdu), maxLines = 1, softWrap = false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("lang_ur_chip")
                            )
                        }

                        Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ThemeMode.LIGHT to R.string.theme_light,
                                ThemeMode.DARK to R.string.theme_dark,
                                ThemeMode.SYSTEM to R.string.theme_system
                            ).forEach { (mode, resId) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(stringResource(resId), maxLines = 1, softWrap = false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }

                        Text(stringResource(R.string.default_unit_label), style = MaterialTheme.typography.titleSmall)
                        UnitSelectorRow(
                            selectedUnit = settings.defaultUnit,
                            onSelectUnit = { viewModel.setDefaultUnit(it) }
                        )

                        HorizontalDivider()

                        JoineryConnectModeSelector(
                            selectedMode = settings.joineryConnectMode,
                            onSelectMode = { viewModel.setJoineryConnectMode(it) },
                            selectedTemplate = settings.defaultJoineryTemplate,
                            onSelectTemplate = { viewModel.setDefaultJoineryTemplate(it) }
                        )
                    }
                }
            }

            // Shop Profile
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.shop_profile_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text(stringResource(R.string.shop_name_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text(stringResource(R.string.shop_phone_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text(stringResource(R.string.shop_address_label)) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text(stringResource(R.string.currency_symbol_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text(stringResource(R.string.terms_label)) }, minLines = 2, modifier = Modifier.fillMaxWidth())

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Shop Logo", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    viewModel.updateShopProfile(shopName, shopPhone, shopAddress, currency, terms)
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.action_save), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Shop Rules Editor
            item {
                shopRules.firstOrNull()?.let { rule ->
                    var maxDoor by remember(rule.maxDoorWidthMm) { mutableStateOf(formatSettingDecimal(rule.maxDoorWidthMm)) }
                    var maxShelf by remember(rule.maxShelfSpanMm) { mutableStateOf(formatSettingDecimal(rule.maxShelfSpanMm)) }
                    var kerf by remember(rule.sawKerfMm) { mutableStateOf(formatSettingDecimal(rule.sawKerfMm)) }
                    var trim by remember(rule.edgeTrimMm) { mutableStateOf(formatSettingDecimal(rule.edgeTrimMm)) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.shop_rules_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = maxDoor, onValueChange = { maxDoor = it }, label = { Text(stringResource(R.string.max_door_width_label) + " (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = maxShelf, onValueChange = { maxShelf = it }, label = { Text(stringResource(R.string.max_shelf_span_label) + " (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = kerf, onValueChange = { kerf = it }, label = { Text(stringResource(R.string.saw_kerf_label) + " (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = trim, onValueChange = { trim = it }, label = { Text(stringResource(R.string.edge_trim_label) + " (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            }
                            Button(
                                onClick = {
                                    viewModel.saveShopRule(
                                        rule.copy(
                                            maxDoorWidthMm = maxDoor.toDoubleOrNull() ?: rule.maxDoorWidthMm,
                                            maxShelfSpanMm = maxShelf.toDoubleOrNull() ?: rule.maxShelfSpanMm,
                                            sawKerfMm = kerf.toDoubleOrNull() ?: rule.sawKerfMm,
                                            edgeTrimMm = trim.toDoubleOrNull() ?: rule.edgeTrimMm
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.action_save))
                            }
                        }
                    }
                }
            }

            // Local Backup & Restore
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.backup_restore_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { exportBackupLauncher.launch("woodcraft_backup_${System.currentTimeMillis()}.json") },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.export_backup_btn), maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.import_backup_btn), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Material Rates Section Header + Sample Rate Disclaimer
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Material & Hardware Rates",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { showAddRateDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.add_custom_rate), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.sample_rates_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            items(rates, key = { it.id }) { rate ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(rate.colorHex))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (settings.isUrdu) rate.nameUrdu else rate.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (rate.isSampleRate) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sample_rate_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "${rate.category.name} • ${settings.currencySymbol} ${formatSettingDecimal(rate.rate)} / ${rate.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { editingRate = rate },
                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                    }
                }
            }
        }
    }

    editingRate?.let { rate ->
        var rateStr by remember(rate.id) { mutableStateOf(formatSettingDecimal(rate.rate)) }
        var wastageStr by remember(rate.id) { mutableStateOf(formatSettingDecimal(rate.wastagePercent)) }
        var colorHex by remember(rate.id) { mutableLongStateOf(rate.colorHex) }
        val factoryHex = MaterialColorCatalog.factoryDefaultHex(rate.id, rate.category)
        AlertDialog(
            onDismissRequest = { editingRate = null },
            title = { Text(if (settings.isUrdu) rate.nameUrdu else rate.name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(stringResource(R.string.rate_with_unit_label, settings.currencySymbol, rate.unit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (rate.category == MaterialCategory.SOLID_WOOD) {
                        OutlinedTextField(
                            value = wastageStr,
                            onValueChange = { wastageStr = it },
                            label = { Text(stringResource(R.string.wastage_percent)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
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

    if (showAddRateDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(MaterialCategory.SOLID_WOOD) }
        var rateStr by remember { mutableStateOf("") }
        var thickStr by remember { mutableStateOf("25.4") }
        var colorHex by remember(category) { mutableLongStateOf(MaterialColorCatalog.factoryDefaultHex("custom", category)) }

        AlertDialog(
            onDismissRequest = { showAddRateDialog = false },
            title = { Text(stringResource(R.string.add_custom_rate)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Material Name") }, singleLine = true)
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
                            MaterialCategory.HARDWARE
                        ).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.name, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedTextField(value = rateStr, onValueChange = { rateStr = it }, label = { Text(stringResource(R.string.rate_currency_label, settings.currencySymbol)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = thickStr, onValueChange = { thickStr = it }, label = { Text("Default Thickness (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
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
                Button(onClick = {
                    val unit = when (category) {
                        MaterialCategory.SOLID_WOOD -> "CFT"
                        MaterialCategory.SHEET -> "SHEET"
                        MaterialCategory.HARDWARE -> "PIECE"
                        else -> "SQFT"
                    }
                    viewModel.addCustomRate(
                        name = name,
                        category = category,
                        unit = unit,
                        rate = rateStr.toDoubleOrNull() ?: 0.0,
                        thicknessMm = thickStr.toDoubleOrNull() ?: 19.0,
                        colorHex = colorHex
                    )
                    showAddRateDialog = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddRateDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    pendingRestoreJson?.let { backupJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text(stringResource(R.string.restore_backup_title)) },
            text = { Text(stringResource(R.string.restore_backup_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestoreJson = null
                        scope.launch {
                            val res = viewModel.importBackup(backupJson)
                            snackbarHostState.showSnackbar(
                                if (res.isSuccess) restoreSuccessMsg
                                else String.format(restoreFailedTemplate, res.exceptionOrNull()?.message.orEmpty())
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_restore))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private fun formatSettingDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
