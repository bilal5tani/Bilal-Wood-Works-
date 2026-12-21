package com.bilal.woodworks.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.db.ShopRuleEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.screens.settings.viewer.PickerBottomSheet
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSearchBar
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSection
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSegmented
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsValueRow
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsColors
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsDimens
import com.bilal.woodworks.ui.theme.ThemeMode
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.util.Locale

private enum class AppSettingsPicker {
    CHOOL_MODE,
    JOINERY_TEMPLATE
}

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
    var activePicker by remember { mutableStateOf<AppSettingsPicker?>(null) }

    // Search & collapsible section states (matches ViewerSettingsScreen flat design)
    var searchQuery by remember { mutableStateOf("") }
    var prefsExpanded by remember { mutableStateOf(true) }
    var shopExpanded by remember { mutableStateOf(false) }
    var rulesExpanded by remember { mutableStateOf(false) }
    var backupExpanded by remember { mutableStateOf(false) }
    var ratesExpanded by remember { mutableStateOf(true) }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val isSearching = q.isNotEmpty()

    val prefsMatches = !isSearching || matchesSettingsQuery(
        q, "preferences", "language", "english", "urdu", "theme", "light", "dark", "system",
        "unit", "units", "ft", "in", "mm", "cm", "joinery", "chool", "template", "mortise", "tenon"
    )
    val shopMatches = !isSearching || matchesSettingsQuery(
        q, "shop", "profile", "name", "phone", "address", "currency", "terms", "logo"
    )
    val rulesMatches = !isSearching || matchesSettingsQuery(
        q, "rules", "door", "width", "shelf", "span", "saw", "kerf", "edge", "trim"
    )
    val backupMatches = !isSearching || matchesSettingsQuery(
        q, "backup", "restore", "export", "import", "json"
    )
    val matchingRates = remember(rates, q, isSearching) {
        if (!isSearching) rates
        else rates.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.nameUrdu.contains(q, ignoreCase = true) ||
                it.category.name.contains(q, ignoreCase = true)
        }
    }
    val ratesHeaderMatches = !isSearching ||
        matchesSettingsQuery(q, "material", "hardware", "rates", "price", "cost", "rate") ||
        matchingRates.isNotEmpty()
    val anyMatches = prefsMatches || shopMatches || rulesMatches || backupMatches || ratesHeaderMatches

    val effectivePrefsOpen = if (isSearching) prefsMatches else prefsExpanded
    val effectiveShopOpen = if (isSearching) shopMatches else shopExpanded
    val effectiveRulesOpen = if (isSearching) rulesMatches else rulesExpanded
    val effectiveBackupOpen = if (isSearching) backupMatches else backupExpanded
    val effectiveRatesOpen = if (isSearching) ratesHeaderMatches else ratesExpanded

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

    val choolModeOptions = listOf(
        JoineryConnectMode.AUTO_SMART to stringResource(R.string.vs_mode_auto_smart),
        JoineryConnectMode.MANUAL to stringResource(R.string.vs_mode_manual_ask)
    )
    val choolModeLabel = choolModeOptions.first { it.first == settings.joineryConnectMode }.second

    val templateOptions = listOf(
        JoineryPresetTemplate.AUTO_SMART to stringResource(R.string.vs_tpl_auto_smart),
        JoineryPresetTemplate.MORTISE_TENON to stringResource(R.string.vs_tpl_mortise_tenon),
        JoineryPresetTemplate.HALF_LAP to stringResource(R.string.vs_tpl_half_lap),
        JoineryPresetTemplate.DOVETAIL to stringResource(R.string.vs_tpl_dovetail),
        JoineryPresetTemplate.DADO_HOUSING to stringResource(R.string.vs_tpl_dado)
    )
    val templateLabel = templateOptions.first { it.first == settings.defaultJoineryTemplate }.second

    val themeSummary = when (settings.themeMode) {
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    }
    val langSummary = if (settings.isUrdu) stringResource(R.string.language_urdu) else stringResource(R.string.language_english)

    Scaffold(
        containerColor = ViewerSettingsColors.screenBg,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ViewerSettingsColors.screenBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ViewerSettingsDimens.topBarHeight)
                        .padding(horizontal = ViewerSettingsDimens.sidePadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        color = ViewerSettingsColors.textPrimary,
                        fontSize = ViewerSettingsDimens.topBarTitleSize,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(
                    thickness = ViewerSettingsDimens.dividerThickness,
                    color = ViewerSettingsColors.divider
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(ViewerSettingsColors.screenBg)
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = ViewerSettingsDimens.listBottomPadding)
        ) {
            // Search bar
            item(key = "settings_search") {
                Spacer(Modifier.height(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
                SettingsSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.vs_search_placeholder),
                    testTag = "app_settings_search_input"
                )
                Spacer(Modifier.height(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
            }

            if (isSearching && !anyMatches) {
                item(key = "settings_empty_search") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ViewerSettingsDimens.topBarHeight)
                    ) {
                        Text(
                            text = stringResource(R.string.vs_no_settings_found),
                            color = ViewerSettingsColors.textSecondary,
                            fontSize = ViewerSettingsDimens.titleSize
                        )
                    }
                }
            } else {
                // 1. Preferences (Language, Theme, Default Unit, Joinery Defaults)
                if (prefsMatches) {
                    item(key = "section_preferences") {
                        SettingsSection(
                            icon = Icons.Default.Tune,
                            title = stringResource(R.string.as_section_preferences),
                            summary = "$langSummary · $themeSummary",
                            expanded = effectivePrefsOpen,
                            onToggleExpand = { prefsExpanded = !prefsExpanded },
                            testTag = "app_settings_section_prefs"
                        ) {
                            // Language
                            FlatLabeledBlock(title = stringResource(R.string.language_label)) {
                                SettingsSegmented(
                                    options = listOf(
                                        false to stringResource(R.string.language_english),
                                        true to stringResource(R.string.language_urdu)
                                    ),
                                    selected = settings.isUrdu,
                                    onSelect = { viewModel.setLanguage(it) },
                                    testTagPrefix = "lang_segment"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            // App Theme
                            FlatLabeledBlock(title = stringResource(R.string.theme_label)) {
                                SettingsSegmented(
                                    options = listOf(
                                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                                        ThemeMode.SYSTEM to stringResource(R.string.theme_system)
                                    ),
                                    selected = settings.themeMode,
                                    onSelect = { viewModel.setThemeMode(it) },
                                    testTagPrefix = "theme_segment"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            // Default Units
                            FlatLabeledBlock(title = stringResource(R.string.default_unit_label)) {
                                SettingsSegmented(
                                    options = listOf(
                                        UnitSystem.FEET_INCHES_SUTAR to stringResource(R.string.vs_unit_ft),
                                        UnitSystem.INCHES_SUTAR to stringResource(R.string.vs_unit_in),
                                        UnitSystem.MM to stringResource(R.string.vs_unit_mm),
                                        UnitSystem.CM to stringResource(R.string.vs_unit_cm)
                                    ),
                                    selected = settings.defaultUnit,
                                    onSelect = { viewModel.setDefaultUnit(it) },
                                    testTagPrefix = "default_unit_segment"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            // Default Joinery pickers
                            SettingsValueRow(
                                title = stringResource(R.string.vs_chool_mode),
                                valueText = choolModeLabel,
                                onClick = { activePicker = AppSettingsPicker.CHOOL_MODE },
                                testTag = "app_settings_chool_mode_row"
                            )
                            SettingsValueRow(
                                title = stringResource(R.string.vs_preset_template),
                                valueText = templateLabel,
                                onClick = { activePicker = AppSettingsPicker.JOINERY_TEMPLATE },
                                showDivider = false,
                                testTag = "app_settings_joinery_template_row"
                            )
                        }
                    }
                }

                // 2. Shop Profile
                if (shopMatches) {
                    item(key = "section_shop") {
                        SettingsSection(
                            icon = Icons.Default.Store,
                            title = stringResource(R.string.shop_profile_title),
                            summary = "${settings.shopName} · ${settings.currencySymbol}",
                            expanded = effectiveShopOpen,
                            onToggleExpand = { shopExpanded = !shopExpanded },
                            testTag = "app_settings_section_shop"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                    ),
                                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                OutlinedTextField(
                                    value = shopName,
                                    onValueChange = { shopName = it },
                                    label = { Text(stringResource(R.string.shop_name_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shopPhone,
                                    onValueChange = { shopPhone = it },
                                    label = { Text(stringResource(R.string.shop_phone_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shopAddress,
                                    onValueChange = { shopAddress = it },
                                    label = { Text(stringResource(R.string.shop_address_label)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = currency,
                                    onValueChange = { currency = it },
                                    label = { Text(stringResource(R.string.currency_symbol_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = terms,
                                    onValueChange = { terms = it },
                                    label = { Text(stringResource(R.string.terms_label)) },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        border = BorderStroke(
                                            ViewerSettingsDimens.borderWidth,
                                            ViewerSettingsColors.border
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                                        )
                                        Spacer(Modifier.width(ViewerSettingsDimens.halfGrid))
                                        Text(
                                            text = stringResource(R.string.as_shop_logo_btn),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.updateShopProfile(shopName, shopPhone, shopAddress, currency, terms)
                                        },
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        elevation = ButtonDefaults.buttonElevation(
                                            defaultElevation = ViewerSettingsDimens.none,
                                            pressedElevation = ViewerSettingsDimens.none
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_save),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Shop Rules
                if (rulesMatches && shopRules.isNotEmpty()) {
                    item(key = "section_rules") {
                        val rule = shopRules.first()
                        var maxDoor by remember(rule.maxDoorWidthMm) { mutableStateOf(formatSettingDecimal(rule.maxDoorWidthMm)) }
                        var maxShelf by remember(rule.maxShelfSpanMm) { mutableStateOf(formatSettingDecimal(rule.maxShelfSpanMm)) }
                        var kerf by remember(rule.sawKerfMm) { mutableStateOf(formatSettingDecimal(rule.sawKerfMm)) }
                        var trim by remember(rule.edgeTrimMm) { mutableStateOf(formatSettingDecimal(rule.edgeTrimMm)) }

                        SettingsSection(
                            icon = Icons.Default.Rule,
                            title = stringResource(R.string.shop_rules_title),
                            summary = "${formatSettingDecimal(rule.sawKerfMm)} mm · ${formatSettingDecimal(rule.edgeTrimMm)} mm",
                            expanded = effectiveRulesOpen,
                            onToggleExpand = { rulesExpanded = !rulesExpanded },
                            testTag = "app_settings_section_rules"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                    ),
                                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)) {
                                    OutlinedTextField(
                                        value = maxDoor,
                                        onValueChange = { maxDoor = it },
                                        label = { Text(stringResource(R.string.max_door_width_label) + " (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = maxShelf,
                                        onValueChange = { maxShelf = it },
                                        label = { Text(stringResource(R.string.max_shelf_span_label) + " (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)) {
                                    OutlinedTextField(
                                        value = kerf,
                                        onValueChange = { kerf = it },
                                        label = { Text(stringResource(R.string.saw_kerf_label) + " (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = trim,
                                        onValueChange = { trim = it },
                                        label = { Text(stringResource(R.string.edge_trim_label) + " (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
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
                                    shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = ViewerSettingsDimens.none,
                                        pressedElevation = ViewerSettingsDimens.none
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                ) {
                                    Text(stringResource(R.string.action_save))
                                }
                            }
                        }
                    }
                }

                // 4. Backup & Restore
                if (backupMatches) {
                    item(key = "section_backup") {
                        SettingsSection(
                            icon = Icons.Default.Backup,
                            title = stringResource(R.string.backup_restore_title),
                            summary = stringResource(R.string.as_backup_json_summary),
                            expanded = effectiveBackupOpen,
                            onToggleExpand = { backupExpanded = !backupExpanded },
                            testTag = "app_settings_section_backup"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                            ) {
                                Button(
                                    onClick = {
                                        exportBackupLauncher.launch("woodcraft_backup_${System.currentTimeMillis()}.json")
                                    },
                                    shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = ViewerSettingsDimens.none,
                                        pressedElevation = ViewerSettingsDimens.none
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                                    )
                                    Spacer(Modifier.width(ViewerSettingsDimens.halfGrid))
                                    Text(
                                        text = stringResource(R.string.export_backup_btn),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                    border = BorderStroke(
                                        ViewerSettingsDimens.borderWidth,
                                        ViewerSettingsColors.border
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                                    )
                                    Spacer(Modifier.width(ViewerSettingsDimens.halfGrid))
                                    Text(
                                        text = stringResource(R.string.import_backup_btn),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Material & Hardware Rates
                if (ratesHeaderMatches) {
                    item(key = "section_rates") {
                        SettingsSection(
                            icon = Icons.Default.Payments,
                            title = stringResource(R.string.as_section_rates),
                            summary = stringResource(R.string.as_rates_count, matchingRates.size),
                            expanded = effectiveRatesOpen,
                            onToggleExpand = { ratesExpanded = !ratesExpanded },
                            testTag = "app_settings_section_rates"
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Disclaimer banner (flat, hairline border)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        )
                                        .clip(RoundedCornerShape(ViewerSettingsDimens.segmentedRadius))
                                        .background(ViewerSettingsColors.surfaceSubtle)
                                        .border(
                                            ViewerSettingsDimens.borderWidth,
                                            ViewerSettingsColors.border,
                                            RoundedCornerShape(ViewerSettingsDimens.segmentedRadius)
                                        )
                                        .padding(
                                            horizontal = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid,
                                            vertical = ViewerSettingsDimens.grid
                                        )
                                ) {
                                    Text(
                                        text = stringResource(R.string.sample_rates_disclaimer),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.subtitleSize
                                    )
                                }

                                // Add custom rate row action
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.halfGrid
                                        )
                                ) {
                                    OutlinedButton(
                                        onClick = { showAddRateDialog = true },
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        border = BorderStroke(
                                            ViewerSettingsDimens.borderWidth,
                                            ViewerSettingsColors.accent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = ViewerSettingsColors.accent,
                                            modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                                        )
                                        Spacer(Modifier.width(ViewerSettingsDimens.halfGrid))
                                        Text(
                                            text = stringResource(R.string.add_custom_rate),
                                            color = ViewerSettingsColors.accent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Spacer(Modifier.height(ViewerSettingsDimens.halfGrid))
                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )

                                // Flat rate rows separated by 1dp dividers
                                matchingRates.forEachIndexed { idx, rate ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.rowMinHeight)
                                            .clickable { editingRate = rate }
                                            .padding(
                                                start = ViewerSettingsDimens.sidePadding,
                                                end = ViewerSettingsDimens.halfGrid,
                                                top = ViewerSettingsDimens.grid,
                                                bottom = ViewerSettingsDimens.grid
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(ViewerSettingsDimens.rateSwatchSize)
                                                .clip(CircleShape)
                                                .background(Color(rate.colorHex))
                                                .border(
                                                    ViewerSettingsDimens.borderWidth,
                                                    ViewerSettingsColors.border,
                                                    CircleShape
                                                )
                                        )
                                        Spacer(Modifier.width(ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid))
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid)
                                            ) {
                                                Text(
                                                    text = if (settings.isUrdu) rate.nameUrdu else rate.name,
                                                    color = ViewerSettingsColors.textPrimary,
                                                    fontSize = ViewerSettingsDimens.titleSize,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (rate.isSampleRate) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(ViewerSettingsDimens.chipRadius))
                                                            .background(ViewerSettingsColors.surfaceSubtle)
                                                            .padding(
                                                                horizontal = ViewerSettingsDimens.halfGrid + ViewerSettingsDimens.halfGrid / 2,
                                                                vertical = ViewerSettingsDimens.halfGrid / 2
                                                            )
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.sample_rate_badge),
                                                            color = ViewerSettingsColors.textSecondary,
                                                            fontSize = ViewerSettingsDimens.captionSize
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${rate.category.name} • ${settings.currencySymbol} ${formatSettingDecimal(rate.rate)} / ${rate.unit}",
                                                color = ViewerSettingsColors.textSecondary,
                                                fontSize = ViewerSettingsDimens.subtitleSize,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { editingRate = rate }) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = stringResource(R.string.action_edit),
                                                tint = ViewerSettingsColors.textValue,
                                                modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                                            )
                                        }
                                    }
                                    if (idx < matchingRates.lastIndex) {
                                        HorizontalDivider(
                                            thickness = ViewerSettingsDimens.dividerThickness,
                                            color = ViewerSettingsColors.divider,
                                            modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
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

    // Modal Bottom Sheet Pickers for Joinery Defaults
    when (activePicker) {
        AppSettingsPicker.CHOOL_MODE -> PickerBottomSheet(
            title = stringResource(R.string.vs_chool_mode),
            options = choolModeOptions,
            selected = settings.joineryConnectMode,
            onSelect = { viewModel.setJoineryConnectMode(it) },
            onDismiss = { activePicker = null }
        )
        AppSettingsPicker.JOINERY_TEMPLATE -> PickerBottomSheet(
            title = stringResource(R.string.vs_preset_template),
            options = templateOptions,
            selected = settings.defaultJoineryTemplate,
            onSelect = { viewModel.setDefaultJoineryTemplate(it) },
            onDismiss = { activePicker = null }
        )
        null -> Unit
    }

    // Edit Rate Dialog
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
                    verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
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

    // Add Custom Rate Dialog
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
                    verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.as_material_name_label)) },
                        singleLine = true
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid),
                        verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid)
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
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(stringResource(R.string.rate_currency_label, settings.currencySymbol)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = thickStr,
                        onValueChange = { thickStr = it },
                        label = { Text(stringResource(R.string.as_default_thickness_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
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

    // Restore Backup Confirmation Dialog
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

@Composable
private fun FlatLabeledBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = ViewerSettingsDimens.sidePadding,
                vertical = ViewerSettingsDimens.grid
            ),
        verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
    ) {
        Text(
            text = title,
            color = ViewerSettingsColors.textSecondary,
            fontSize = ViewerSettingsDimens.subtitleSize,
            fontWeight = FontWeight.Medium
        )
        content()
    }
}

private fun matchesSettingsQuery(query: String, vararg keywords: String): Boolean =
    keywords.any { it.contains(query, ignoreCase = true) }

private fun formatSettingDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
