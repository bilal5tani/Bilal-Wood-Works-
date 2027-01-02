package com.bilal.woodworks.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.ai.AiProviderKeyStore
import com.bilal.woodworks.ai.CustomAiProviderClient
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.db.ShopRuleEntity
import com.bilal.woodworks.data.local.prefs.AiModelPreference
import com.bilal.woodworks.data.local.prefs.AiProviderType
import com.bilal.woodworks.data.local.prefs.AiResponseLanguage
import com.bilal.woodworks.data.local.prefs.AiResponseStyle
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.ExpressiveSingleDrumField
import com.bilal.woodworks.ui.components.MaterialColorCatalog
import com.bilal.woodworks.ui.components.MaterialColorSelectorBlock
import com.bilal.woodworks.ui.screens.settings.viewer.PickerBottomSheet
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSearchBar
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSection
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSegmented
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsSwitchRow
import com.bilal.woodworks.ui.screens.settings.viewer.SettingsValueRow
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsColors
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsDimens
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.material3.FilterChipDefaults
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.GlassTintPreset
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.MAX_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MAX_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.MIN_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.GlassLivePreviewBackdrop
import com.bilal.woodworks.ui.theme.MIN_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.ThemeMode
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.theme.glassSurface
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.Brush
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.util.Locale

private enum class AppSettingsPicker {
    CHOOL_MODE,
    JOINERY_TEMPLATE,
    AI_LANGUAGE,
    AI_PROVIDER
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    shopRules: List<ShopRuleEntity>,
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null,
    initialSection: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val backupSuccessMsg = stringResource(R.string.backup_success)
    val restoreSuccessMsg = stringResource(R.string.restore_success)
    val restoreFailedTemplate = stringResource(R.string.restore_failed_msg)
    val aiResetToast = stringResource(R.string.ai_set_reset_toast)
    val aiKeySavedToast = stringResource(R.string.ai_set_key_saved_toast)
    val aiKeyRemovedToast = stringResource(R.string.ai_set_key_removed_toast)
    val aiKeySaveFailedMsg = stringResource(R.string.ai_set_key_save_failed)
    val aiMissingKeyMsg = stringResource(R.string.ai_set_missing_key_error)
    val aiTestOkTemplate = stringResource(R.string.ai_set_test_ok)

    val aiKeyStore = remember(context) { AiProviderKeyStore(context) }

    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var shopAddress by remember(settings.shopAddress) { mutableStateOf(settings.shopAddress) }
    var currency by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var terms by remember(settings.defaultTerms) { mutableStateOf(settings.defaultTerms) }
    var apiKeyInput by remember(settings.aiProviderType) { mutableStateOf("") }
    var showApiKey by remember(settings.aiProviderType) { mutableStateOf(false) }
    var maskedSavedKey by remember(settings.aiProviderType) {
        mutableStateOf(aiKeyStore.maskedKey(settings.aiProviderType))
    }
    var customBaseUrlInput by remember(settings.aiCustomBaseUrl, settings.aiProviderType) {
        mutableStateOf(settings.aiCustomBaseUrl)
    }
    var customModelIdInput by remember(settings.aiCustomModelId, settings.aiProviderType) {
        mutableStateOf(settings.aiCustomModelId)
    }
    var isTestingAiConnection by remember(settings.aiProviderType) { mutableStateOf(false) }
    var aiConnectionStatus by remember(settings.aiProviderType) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var activePicker by remember { mutableStateOf<AppSettingsPicker?>(null) }

    // Search & collapsible section states (optionally pre-expanded from More tab)
    val initialKey = initialSection?.lowercase(Locale.ROOT)
    var searchQuery by remember { mutableStateOf("") }
    var glassExpanded by remember(initialKey) { mutableStateOf(initialKey == "glass") }
    var glassAdvancedExpanded by remember { mutableStateOf(false) }
    var prefsExpanded by remember(initialKey) { mutableStateOf(initialKey == "prefs") }
    var joineryExpanded by remember(initialKey) { mutableStateOf(initialKey == "joinery") }
    var aiExpanded by remember(initialKey) { mutableStateOf(initialKey == "ai") }
    var shopExpanded by remember(initialKey) { mutableStateOf(initialKey == "shop") }
    var rulesExpanded by remember(initialKey) { mutableStateOf(initialKey == "shop" || initialKey == "rules") }
    var backupExpanded by remember(initialKey) { mutableStateOf(initialKey == "backup") }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val isSearching = q.isNotEmpty()

    val glassMatches = !isSearching || matchesSettingsQuery(
        q, "glass", "glassmorphism", "frost", "frosted", "blur", "blurry", "opacity", "transparent",
        "translucent", "cream", "amber", "slate", "tint", "border", "shadow", "preset", "sheen", "appearance", "style"
    )
    val prefsMatches = !isSearching || matchesSettingsQuery(
        q, "preferences", "language", "english", "urdu", "theme", "light", "dark", "system",
        "unit", "units", "ft", "in", "mm", "cm"
    )
    val joineryMatches = !isSearching || matchesSettingsQuery(
        q, "joinery", "joint", "joints", "show joints", "chool", "template",
        "mortise", "tenon", "half-lap", "dovetail", "dado", "tap", "setup"
    )
    val aiMatches = !isSearching || matchesSettingsQuery(
        q, "ai", "assist", "gemini", "model", "smart", "fast", "response", "style",
        "concise", "balanced", "detailed", "language", "roman", "urdu", "english",
        "finish", "joint", "cloud", "plan", "provider", "api", "key", "openai",
        "openrouter", "groq", "custom", "url", "endpoint", "quota", "token"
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
    val anyMatches = glassMatches || prefsMatches || joineryMatches || aiMatches || shopMatches || rulesMatches || backupMatches

    val effectiveGlassOpen = if (isSearching) glassMatches else glassExpanded
    val effectivePrefsOpen = if (isSearching) prefsMatches else prefsExpanded
    val effectiveJoineryOpen = if (isSearching) joineryMatches else joineryExpanded
    val effectiveAiOpen = if (isSearching) aiMatches else aiExpanded
    val effectiveShopOpen = if (isSearching) shopMatches else shopExpanded
    val effectiveRulesOpen = if (isSearching) rulesMatches else rulesExpanded
    val effectiveBackupOpen = if (isSearching) backupMatches else backupExpanded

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

    val autoJointLabel = stringResource(R.string.joint_picker_auto)
    val templateOptions = remember(autoJointLabel, settings.isUrdu) {
        listOf<Pair<JointType?, String>>(null to autoJointLabel) +
            JointCatalog.allTypes.map { jt ->
                jt to (if (settings.isUrdu) jt.urduLabel else jt.displayLabel)
            }
    }
    val templateLabel = templateOptions.firstOrNull { it.first == settings.defaultJointType }?.second ?: autoJointLabel

    val themeSummary = when (settings.themeMode) {
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    }
    val langSummary = if (settings.isUrdu) stringResource(R.string.language_urdu) else stringResource(R.string.language_english)

    val aiProviderOptions = listOf(
        AiProviderType.FIREBASE_DEFAULT to stringResource(R.string.ai_prov_firebase_default),
        AiProviderType.GEMINI_API_KEY to stringResource(R.string.ai_prov_gemini_key),
        AiProviderType.OPENAI to stringResource(R.string.ai_prov_openai),
        AiProviderType.OPENROUTER to stringResource(R.string.ai_prov_openrouter),
        AiProviderType.GROQ to stringResource(R.string.ai_prov_groq),
        AiProviderType.CUSTOM_OPENAI_COMPATIBLE to stringResource(R.string.ai_prov_custom)
    )
    val aiProviderLabel = aiProviderOptions.first { it.first == settings.aiProviderType }.second

    val aiLangOptions = listOf(
        AiResponseLanguage.AUTO to stringResource(R.string.ai_set_lang_auto),
        AiResponseLanguage.ENGLISH to stringResource(R.string.ai_set_lang_english),
        AiResponseLanguage.ROMAN_URDU to stringResource(R.string.ai_set_lang_roman_urdu),
        AiResponseLanguage.URDU to stringResource(R.string.ai_set_lang_urdu)
    )
    val aiLangLabel = aiLangOptions.first { it.first == settings.aiResponseLanguage }.second
    val aiModelSummary = if (settings.aiModelPreference == AiModelPreference.FAST) {
        stringResource(R.string.ai_set_model_fast)
    } else {
        stringResource(R.string.ai_set_model_smart)
    }
    val aiSectionSummary = if (!settings.aiAssistEnabled) {
        stringResource(R.string.joint_type_none)
    } else {
        "$aiProviderLabel · $aiModelSummary"
    }
    val isAiModified = !settings.aiAssistEnabled ||
        settings.aiProviderType != AiProviderType.FIREBASE_DEFAULT ||
        settings.aiCustomBaseUrl.isNotBlank() ||
        settings.aiCustomModelId.isNotBlank() ||
        settings.aiResponseLanguage != AiResponseLanguage.AUTO ||
        settings.aiResponseStyle != AiResponseStyle.BALANCED ||
        settings.aiModelPreference != AiModelPreference.SMART ||
        !settings.aiIncludeFinishInPlan ||
        !settings.aiIncludeJointsInPlan

    val glass = LocalGlassStyle.current
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.glassAmbientBackground(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        variant = GlassVariant.BAR,
                        borderWidth = 0.dp
                    )
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ViewerSettingsDimens.topBarHeight)
                        .padding(
                            start = if (onBack != null) 12.dp else ViewerSettingsDimens.sidePadding,
                            end = ViewerSettingsDimens.sidePadding
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .glassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    variant = GlassVariant.OVERLAY,
                                    borderWidth = 1.dp
                                )
                                .testTag("settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = ViewerSettingsColors.textPrimary
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        color = ViewerSettingsColors.textPrimary,
                        fontSize = ViewerSettingsDimens.topBarTitleSize,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = ViewerSettingsDimens.listBottomPadding + 16.dp)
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
                // 0. Frosted Glass / Glassmorphism UI Controls
                if (glassMatches) {
                    item(key = "section_glass") {
                        val opacityPercent = (settings.glassOpacity * 100f).roundToInt()
                        val blurDpInt = settings.glassBlurRadiusDp.roundToInt()
                        val glassSummary = if (settings.glassmorphismEnabled) {
                            "${blurDpInt}dp · $opacityPercent%"
                        } else {
                            stringResource(R.string.glass_preview_off)
                        }
                        val isGlassModified = !settings.glassmorphismEnabled ||
                            abs(settings.glassOpacity - DEFAULT_GLASS_OPACITY) > 0.01f ||
                            abs(settings.glassBlurRadiusDp - DEFAULT_GLASS_BLUR_DP) > 0.5f ||
                            settings.glassTintPreset != GlassTintPreset.WARM_CREAM ||
                            !settings.glassBorderEnabled ||
                            !settings.glassShadowEnabled
                        SettingsSection(
                            icon = Icons.Default.BlurOn,
                            title = stringResource(R.string.glass_settings_title),
                            summary = glassSummary,
                            expanded = effectiveGlassOpen,
                            onToggleExpand = { glassExpanded = !glassExpanded },
                            testTag = "app_settings_section_glass"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = ViewerSettingsDimens.sidePadding,
                                        vertical = ViewerSettingsDimens.grid
                                    ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Live hardware-blurred preview card over rich wood-grain + amber bokeh backdrop
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    // Cross-version software-blurred backdrop works identically on Android 7–16+
                                    GlassLivePreviewBackdrop(
                                        enabled = settings.glassmorphismEnabled,
                                        blurRadiusDp = settings.glassBlurRadiusDp,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Floating frosted glass sample panel on top
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .glassSurface(
                                                shape = RoundedCornerShape(18.dp),
                                                variant = GlassVariant.OVERLAY,
                                                borderWidth = 1.dp
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.glass_preview_label),
                                                    color = ViewerSettingsColors.textPrimary,
                                                    fontSize = ViewerSettingsDimens.titleSize,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (settings.glassmorphismEnabled) {
                                                        stringResource(R.string.glass_preview_sub, blurDpInt, opacityPercent)
                                                    } else {
                                                        stringResource(R.string.glass_preview_off)
                                                    },
                                                    color = ViewerSettingsColors.textSecondary,
                                                    fontSize = ViewerSettingsDimens.captionSize,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (settings.glassmorphismEnabled) MaterialTheme.colorScheme.primary
                                                        else ViewerSettingsColors.textSecondary.copy(alpha = 0.45f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            SettingsSwitchRow(
                                title = stringResource(R.string.glass_enable_title),
                                subtitle = stringResource(R.string.glass_enable_subtitle),
                                checked = settings.glassmorphismEnabled,
                                onCheckedChange = { viewModel.setGlassmorphismEnabled(it) },
                                switchTestTag = "glass_enable_switch",
                                showDivider = settings.glassmorphismEnabled
                            )

                            if (settings.glassmorphismEnabled) {
                                val glassAdvChevronRotation by animateFloatAsState(
                                    targetValue = if (glassAdvancedExpanded || isSearching) 180f else 0f,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "glass_advanced_chevron"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { glassAdvancedExpanded = !glassAdvancedExpanded }
                                        .padding(horizontal = ViewerSettingsDimens.sidePadding, vertical = 6.dp)
                                        .testTag("glass_advanced_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.glass_advanced_toggle),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = ViewerSettingsDimens.titleSize,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${blurDpInt}dp · $opacityPercent%",
                                            color = ViewerSettingsColors.textSecondary,
                                            fontSize = ViewerSettingsDimens.captionSize
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.rotate(glassAdvChevronRotation)
                                        )
                                    }
                                }
                                AnimatedVisibility(
                                    visible = glassAdvancedExpanded || isSearching,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                // Quick Presets Row (Subtle / Frosted / Ultra Blur)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.glass_presets_label),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.captionSize,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val isSubtlePreset = abs(settings.glassOpacity - 0.88f) < 0.03f &&
                                        abs(settings.glassBlurRadiusDp - 10f) < 1.5f && !settings.glassShadowEnabled
                                    val isFrostedPreset = abs(settings.glassOpacity - DEFAULT_GLASS_OPACITY) < 0.03f &&
                                        abs(settings.glassBlurRadiusDp - DEFAULT_GLASS_BLUR_DP) < 1.5f && settings.glassShadowEnabled
                                    val isUltraPreset = abs(settings.glassOpacity - 0.56f) < 0.03f &&
                                        abs(settings.glassBlurRadiusDp - 28f) < 1.5f && settings.glassShadowEnabled
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = isSubtlePreset,
                                            onClick = {
                                                viewModel.applyGlassPreset(
                                                    opacity = 0.88f,
                                                    blurRadiusDp = 10f,
                                                    borderEnabled = true,
                                                    shadowEnabled = false
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(R.string.glass_preset_subtle),
                                                    fontSize = ViewerSettingsDimens.captionSize,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("glass_preset_subtle_chip")
                                        )
                                        FilterChip(
                                            selected = isFrostedPreset,
                                            onClick = {
                                                viewModel.applyGlassPreset(
                                                    opacity = DEFAULT_GLASS_OPACITY,
                                                    blurRadiusDp = DEFAULT_GLASS_BLUR_DP,
                                                    borderEnabled = true,
                                                    shadowEnabled = true
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(R.string.glass_preset_frosted),
                                                    fontSize = ViewerSettingsDimens.captionSize,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("glass_preset_frosted_chip")
                                        )
                                        FilterChip(
                                            selected = isUltraPreset,
                                            onClick = {
                                                viewModel.applyGlassPreset(
                                                    opacity = 0.56f,
                                                    blurRadiusDp = 28f,
                                                    borderEnabled = true,
                                                    shadowEnabled = true
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(R.string.glass_preset_ultra),
                                                    fontSize = ViewerSettingsDimens.captionSize,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("glass_preset_ultra_chip")
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )

                                // Blur Strength Slider (0 dp – 32 dp)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.glass_blur_label),
                                            color = ViewerSettingsColors.textPrimary,
                                            fontSize = ViewerSettingsDimens.titleSize,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${blurDpInt} dp",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = ViewerSettingsDimens.valueSize,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = settings.glassBlurRadiusDp,
                                        onValueChange = { viewModel.setGlassBlurRadiusDp(it) },
                                        valueRange = MIN_GLASS_BLUR_DP..MAX_GLASS_BLUR_DP,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("glass_blur_slider")
                                    )
                                    Text(
                                        text = stringResource(R.string.glass_blur_hint),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.captionSize
                                    )
                                }

                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )

                                // Glass Opacity Slider (30% – 95%)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.glass_opacity_label),
                                            color = ViewerSettingsColors.textPrimary,
                                            fontSize = ViewerSettingsDimens.titleSize,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "$opacityPercent%",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = ViewerSettingsDimens.valueSize,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = settings.glassOpacity,
                                        onValueChange = { viewModel.setGlassOpacity(it) },
                                        valueRange = MIN_GLASS_OPACITY..MAX_GLASS_OPACITY,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("glass_opacity_slider")
                                    )
                                    Text(
                                        text = stringResource(R.string.glass_opacity_hint),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.captionSize
                                    )
                                }

                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )

                                // Glass Tint Selector
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.glass_tint_label),
                                        color = ViewerSettingsColors.textPrimary,
                                        fontSize = ViewerSettingsDimens.titleSize,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val tintOptions = listOf(
                                        Triple(GlassTintPreset.WARM_CREAM, R.string.glass_tint_warm_cream, Color(0xFFF3E2CA)),
                                        Triple(GlassTintPreset.CLEAR_FROST, R.string.glass_tint_clear_frost, Color(0xFFE1E8F0)),
                                        Triple(GlassTintPreset.AMBER_WOOD, R.string.glass_tint_amber_wood, Color(0xFFE6B579)),
                                        Triple(GlassTintPreset.SMOKED_SLATE, R.string.glass_tint_smoked_slate, Color(0xFF9E9790))
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        tintOptions.forEach { (preset, labelRes, swatch) ->
                                            FilterChip(
                                                selected = settings.glassTintPreset == preset,
                                                onClick = { viewModel.setGlassTintPreset(preset) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch)
                                                            .border(0.8.dp, Color(0x66000000), CircleShape)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        fontSize = ViewerSettingsDimens.captionSize,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = glass.accentTintColor
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("glass_tint_${preset.name.lowercase(Locale.ROOT)}")
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    thickness = ViewerSettingsDimens.dividerThickness,
                                    color = ViewerSettingsColors.divider,
                                    modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                                )

                                // Border & Shadow toggles
                                SettingsSwitchRow(
                                    title = stringResource(R.string.glass_border_title),
                                    subtitle = stringResource(R.string.glass_border_subtitle),
                                    checked = settings.glassBorderEnabled,
                                    onCheckedChange = { viewModel.setGlassBorderEnabled(it) },
                                    switchTestTag = "glass_border_switch",
                                    showDivider = true
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.glass_shadow_title),
                                    subtitle = stringResource(R.string.glass_shadow_subtitle),
                                    checked = settings.glassShadowEnabled,
                                    onCheckedChange = { viewModel.setGlassShadowEnabled(it) },
                                    switchTestTag = "glass_shadow_switch",
                                    showDivider = isGlassModified
                                )
                                }
                                }
                            }

                            if (isGlassModified) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ViewerSettingsDimens.sidePadding, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            viewModel.applyGlassPreset(
                                                enabled = true,
                                                opacity = DEFAULT_GLASS_OPACITY,
                                                blurRadiusDp = DEFAULT_GLASS_BLUR_DP,
                                                tintPreset = GlassTintPreset.WARM_CREAM,
                                                borderEnabled = true,
                                                shadowEnabled = true
                                            )
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("glass_reset_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.glass_reset_btn),
                                            fontSize = ViewerSettingsDimens.captionSize,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
                        }
                    }
                }

                // 1a. Joinery Settings
                if (joineryMatches) {
                    item(key = "section_joinery") {
                        val showJointsTag = if (settings.showJointsInViewer) {
                            stringResource(R.string.vs_show_joints_summary_on)
                        } else {
                            choolModeLabel
                        }
                        SettingsSection(
                            icon = Icons.Default.Build,
                            title = stringResource(R.string.joinery_settings_title),
                            summary = "$showJointsTag · $templateLabel",
                            expanded = effectiveJoineryOpen,
                            onToggleExpand = { joineryExpanded = !joineryExpanded },
                            testTag = "app_settings_section_joinery"
                        ) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.show_joints_title),
                                subtitle = stringResource(R.string.show_joints_subtitle),
                                checked = settings.showJointsInViewer,
                                onCheckedChange = { viewModel.setShowJointsInViewer(it) },
                                switchTestTag = "show_joints_switch"
                            )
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
                                showDivider = true,
                                testTag = "app_settings_joinery_template_row"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.joint_tolerance_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = stringResource(R.string.joint_tolerance_value, settings.jointContactToleranceMm),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.joint_tolerance_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = settings.jointContactToleranceMm.coerceIn(0.5f, 15f),
                                    onValueChange = { raw ->
                                        val snapped = (raw * 2f).roundToInt() / 2f
                                        viewModel.setJointContactToleranceMm(snapped)
                                    },
                                    valueRange = 0.5f..15f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("app_settings_joint_tolerance_slider")
                                )
                            }
                            SettingsSwitchRow(
                                title = stringResource(R.string.show_advanced_joints_title),
                                subtitle = stringResource(R.string.show_advanced_joints_subtitle),
                                checked = settings.showAdvancedJoints,
                                onCheckedChange = { viewModel.setShowAdvancedJoints(it) },
                                switchTestTag = "show_advanced_joints_switch"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.my_tools_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = stringResource(R.string.my_tools_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val isUrduTools = settings.isUrdu
                                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                androidx.compose.foundation.layout.FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.bilal.woodworks.domain.model.WorkshopTool.entries.forEach { tool ->
                                        val selected = tool in settings.myWorkshopTools
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                val next = if (selected) {
                                                    (settings.myWorkshopTools - tool).ifEmpty { setOf(tool) }
                                                } else {
                                                    settings.myWorkshopTools + tool
                                                }
                                                viewModel.setMyWorkshopTools(next)
                                            },
                                            label = {
                                                Text(
                                                    text = if (isUrduTools) tool.urduLabel else tool.displayLabel,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag("my_tool_chip_${tool.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1b. AI Settings
                if (aiMatches) {
                    item(key = "section_ai") {
                        SettingsSection(
                            icon = Icons.Default.AutoAwesome,
                            title = stringResource(R.string.as_section_ai),
                            summary = aiSectionSummary,
                            expanded = effectiveAiOpen,
                            onToggleExpand = { aiExpanded = !aiExpanded },
                            testTag = "app_settings_section_ai"
                        ) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.ai_set_enable_title),
                                subtitle = stringResource(R.string.ai_set_enable_subtitle),
                                checked = settings.aiAssistEnabled,
                                onCheckedChange = { viewModel.updateAiSettings(assistEnabled = it) },
                                switchTestTag = "ai_set_enable_switch"
                            )

                            SettingsValueRow(
                                title = stringResource(R.string.ai_set_provider_label),
                                valueText = aiProviderLabel,
                                onClick = { activePicker = AppSettingsPicker.AI_PROVIDER },
                                showDivider = settings.aiProviderType != AiProviderType.FIREBASE_DEFAULT,
                                testTag = "app_settings_ai_provider_row"
                            )

                            if (settings.aiProviderType == AiProviderType.FIREBASE_DEFAULT) {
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
                                        text = stringResource(R.string.ai_set_quota_note),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.subtitleSize
                                    )
                                }
                            } else {
                                val defaultModelForProvider = if (settings.aiModelPreference == AiModelPreference.FAST) {
                                    settings.aiProviderType.defaultFastModel
                                } else {
                                    settings.aiProviderType.defaultSmartModel
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = ViewerSettingsDimens.sidePadding,
                                            vertical = ViewerSettingsDimens.grid
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                                ) {
                                    OutlinedTextField(
                                        value = apiKeyInput,
                                        onValueChange = {
                                            apiKeyInput = it
                                            aiConnectionStatus = null
                                        },
                                        label = { Text(stringResource(R.string.ai_set_api_key_label)) },
                                        placeholder = { Text(stringResource(R.string.ai_set_api_key_hint)) },
                                        singleLine = true,
                                        visualTransformation = if (showApiKey) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showApiKey = !showApiKey },
                                                modifier = Modifier.testTag("ai_set_key_visibility_btn")
                                            ) {
                                                Icon(
                                                    imageVector = if (showApiKey) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                                    tint = ViewerSettingsColors.textSecondary
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_set_api_key_input")
                                    )

                                    Text(
                                        text = if (maskedSavedKey != null) {
                                            stringResource(R.string.ai_set_api_key_saved, maskedSavedKey.orEmpty())
                                        } else {
                                            stringResource(R.string.ai_set_api_key_missing)
                                        },
                                        color = if (maskedSavedKey != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        fontSize = ViewerSettingsDimens.subtitleSize
                                    )

                                    if (settings.aiProviderType == AiProviderType.CUSTOM_OPENAI_COMPATIBLE) {
                                        OutlinedTextField(
                                            value = customBaseUrlInput,
                                            onValueChange = {
                                                customBaseUrlInput = it
                                                aiConnectionStatus = null
                                            },
                                            label = { Text(stringResource(R.string.ai_set_base_url_label)) },
                                            placeholder = { Text(stringResource(R.string.ai_set_base_url_hint)) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_set_base_url_input")
                                        )
                                    }

                                    OutlinedTextField(
                                        value = customModelIdInput,
                                        onValueChange = {
                                            customModelIdInput = it
                                            aiConnectionStatus = null
                                        },
                                        label = { Text(stringResource(R.string.ai_set_custom_model_label)) },
                                        placeholder = {
                                            Text(
                                                text = stringResource(
                                                    R.string.ai_set_custom_model_hint,
                                                    defaultModelForProvider.ifBlank { "gpt-4o-mini" }
                                                )
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_set_custom_model_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.updateAiSettings(
                                                    customBaseUrl = customBaseUrlInput.trim(),
                                                    customModelId = customModelIdInput.trim()
                                                )
                                                val keyToSave = apiKeyInput.trim()
                                                if (keyToSave.isNotEmpty()) {
                                                    val saved = aiKeyStore.saveKey(settings.aiProviderType, keyToSave)
                                                    if (saved) {
                                                        maskedSavedKey = aiKeyStore.maskedKey(settings.aiProviderType)
                                                        apiKeyInput = ""
                                                        showApiKey = false
                                                        aiConnectionStatus = null
                                                        scope.launch { snackbarHostState.showSnackbar(aiKeySavedToast) }
                                                    } else {
                                                        scope.launch { snackbarHostState.showSnackbar(aiKeySaveFailedMsg) }
                                                    }
                                                } else if (maskedSavedKey != null) {
                                                    scope.launch { snackbarHostState.showSnackbar(aiKeySavedToast) }
                                                } else {
                                                    scope.launch { snackbarHostState.showSnackbar(aiMissingKeyMsg) }
                                                }
                                            },
                                            shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                            elevation = ButtonDefaults.buttonElevation(
                                                defaultElevation = ViewerSettingsDimens.none,
                                                pressedElevation = ViewerSettingsDimens.none
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                                .testTag("ai_set_save_key_btn")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.ai_set_save_key_btn),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (maskedSavedKey != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    aiKeyStore.removeKey(settings.aiProviderType)
                                                    maskedSavedKey = null
                                                    apiKeyInput = ""
                                                    aiConnectionStatus = null
                                                    scope.launch { snackbarHostState.showSnackbar(aiKeyRemovedToast) }
                                                },
                                                shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                                border = BorderStroke(
                                                    ViewerSettingsDimens.borderWidth,
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                                    .testTag("ai_set_remove_key_btn")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.ai_set_remove_key_btn),
                                                    color = MaterialTheme.colorScheme.error,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        enabled = !isTestingAiConnection,
                                        onClick = {
                                            val candidateKey = apiKeyInput.trim().ifEmpty {
                                                aiKeyStore.getKey(settings.aiProviderType)?.trim().orEmpty()
                                            }
                                            if (candidateKey.isEmpty()) {
                                                aiConnectionStatus = false to aiMissingKeyMsg
                                                return@OutlinedButton
                                            }
                                            val cleanBaseUrl = customBaseUrlInput.trim()
                                            val cleanModelId = customModelIdInput.trim()
                                            viewModel.updateAiSettings(
                                                customBaseUrl = cleanBaseUrl,
                                                customModelId = cleanModelId
                                            )
                                            isTestingAiConnection = true
                                            aiConnectionStatus = null
                                            scope.launch {
                                                val result = CustomAiProviderClient.testConnection(
                                                    provider = settings.aiProviderType,
                                                    apiKey = candidateKey,
                                                    customBaseUrl = cleanBaseUrl,
                                                    customModelId = cleanModelId,
                                                    modelPreference = settings.aiModelPreference
                                                )
                                                isTestingAiConnection = false
                                                aiConnectionStatus = result.fold(
                                                    onSuccess = { model -> true to String.format(aiTestOkTemplate, model) },
                                                    onFailure = { err ->
                                                        false to (err.localizedMessage?.takeIf { it.isNotBlank() }
                                                            ?: "Connection failed.")
                                                    }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        border = BorderStroke(
                                            ViewerSettingsDimens.borderWidth,
                                            ViewerSettingsColors.border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                            .testTag("ai_set_test_btn")
                                    ) {
                                        if (isTestingAiConnection) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(ViewerSettingsDimens.grid))
                                            Text(
                                                text = stringResource(R.string.ai_set_testing),
                                                color = ViewerSettingsColors.textPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.ai_set_test_btn),
                                                color = ViewerSettingsColors.textPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    aiConnectionStatus?.let { (ok, msg) ->
                                        Text(
                                            text = msg,
                                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                            fontSize = ViewerSettingsDimens.subtitleSize
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.ai_set_security_note),
                                        color = ViewerSettingsColors.textSecondary,
                                        fontSize = ViewerSettingsDimens.subtitleSize
                                    )
                                }
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            FlatLabeledBlock(title = stringResource(R.string.ai_set_model_label)) {
                                SettingsSegmented(
                                    options = listOf(
                                        AiModelPreference.SMART to stringResource(R.string.ai_set_model_smart),
                                        AiModelPreference.FAST to stringResource(R.string.ai_set_model_fast)
                                    ),
                                    selected = settings.aiModelPreference,
                                    onSelect = { viewModel.updateAiSettings(modelPreference = it) },
                                    testTagPrefix = "ai_model_segment"
                                )
                                Text(
                                    text = stringResource(
                                        if (settings.aiModelPreference == AiModelPreference.FAST) {
                                            R.string.ai_set_model_hint_fast
                                        } else {
                                            R.string.ai_set_model_hint_smart
                                        }
                                    ),
                                    color = ViewerSettingsColors.textSecondary,
                                    fontSize = ViewerSettingsDimens.subtitleSize
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            FlatLabeledBlock(title = stringResource(R.string.ai_set_style_label)) {
                                SettingsSegmented(
                                    options = listOf(
                                        AiResponseStyle.CONCISE to stringResource(R.string.ai_set_style_concise),
                                        AiResponseStyle.BALANCED to stringResource(R.string.ai_set_style_balanced),
                                        AiResponseStyle.DETAILED to stringResource(R.string.ai_set_style_detailed)
                                    ),
                                    selected = settings.aiResponseStyle,
                                    onSelect = { viewModel.updateAiSettings(responseStyle = it) },
                                    testTagPrefix = "ai_style_segment"
                                )
                            }
                            HorizontalDivider(
                                thickness = ViewerSettingsDimens.dividerThickness,
                                color = ViewerSettingsColors.divider,
                                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
                            )

                            SettingsValueRow(
                                title = stringResource(R.string.ai_set_lang_label),
                                valueText = aiLangLabel,
                                onClick = { activePicker = AppSettingsPicker.AI_LANGUAGE },
                                testTag = "app_settings_ai_lang_row"
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.ai_set_plan_finish_title),
                                subtitle = stringResource(R.string.ai_set_plan_finish_subtitle),
                                checked = settings.aiIncludeFinishInPlan,
                                onCheckedChange = { viewModel.updateAiSettings(includeFinishInPlan = it) },
                                switchTestTag = "ai_set_plan_finish_switch"
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.ai_set_plan_joints_title),
                                subtitle = stringResource(R.string.ai_set_plan_joints_subtitle),
                                checked = settings.aiIncludeJointsInPlan,
                                onCheckedChange = { viewModel.updateAiSettings(includeJointsInPlan = it) },
                                showDivider = false,
                                switchTestTag = "ai_set_plan_joints_switch"
                            )

                            // Cloud info & safety note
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
                                    text = stringResource(R.string.ai_set_cloud_notice),
                                    color = ViewerSettingsColors.textSecondary,
                                    fontSize = ViewerSettingsDimens.subtitleSize
                                )
                            }

                            if (isAiModified) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = ViewerSettingsDimens.sidePadding,
                                            end = ViewerSettingsDimens.sidePadding,
                                            bottom = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid
                                        )
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.resetAiSettings()
                                            scope.launch { snackbarHostState.showSnackbar(aiResetToast) }
                                        },
                                        shape = RoundedCornerShape(ViewerSettingsDimens.buttonRadius),
                                        border = BorderStroke(
                                            ViewerSettingsDimens.borderWidth,
                                            ViewerSettingsColors.border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = ViewerSettingsDimens.buttonHeight)
                                            .testTag("ai_set_reset_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ai_set_reset_btn),
                                            color = ViewerSettingsColors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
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
                                    ExpressiveSingleDrumField(
                                        label = stringResource(R.string.max_door_width_label),
                                        value = maxDoor.toDoubleOrNull() ?: rule.maxDoorWidthMm,
                                        minValue = 200.0,
                                        maxValue = 1500.0,
                                        step = 10.0,
                                        unitSuffix = "mm",
                                        onValueChange = { maxDoor = formatSettingDecimal(it) },
                                        compact = true,
                                        testTag = "settings_rule_max_door",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ExpressiveSingleDrumField(
                                        label = stringResource(R.string.max_shelf_span_label),
                                        value = maxShelf.toDoubleOrNull() ?: rule.maxShelfSpanMm,
                                        minValue = 200.0,
                                        maxValue = 2400.0,
                                        step = 10.0,
                                        unitSuffix = "mm",
                                        onValueChange = { maxShelf = formatSettingDecimal(it) },
                                        compact = true,
                                        testTag = "settings_rule_max_shelf",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.grid)) {
                                    ExpressiveSingleDrumField(
                                        label = stringResource(R.string.saw_kerf_label),
                                        value = kerf.toDoubleOrNull() ?: rule.sawKerfMm,
                                        minValue = 0.0,
                                        maxValue = 12.0,
                                        step = 0.5,
                                        unitSuffix = "mm",
                                        onValueChange = { kerf = formatSettingDecimal(it) },
                                        allowDecimal = true,
                                        compact = true,
                                        testTag = "settings_rule_kerf",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ExpressiveSingleDrumField(
                                        label = stringResource(R.string.edge_trim_label),
                                        value = trim.toDoubleOrNull() ?: rule.edgeTrimMm,
                                        minValue = 0.0,
                                        maxValue = 50.0,
                                        step = 1.0,
                                        unitSuffix = "mm",
                                        onValueChange = { trim = formatSettingDecimal(it) },
                                        compact = true,
                                        testTag = "settings_rule_trim",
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
            selected = settings.defaultJointType,
            onSelect = { viewModel.setDefaultJointType(it) },
            onDismiss = { activePicker = null }
        )
        AppSettingsPicker.AI_LANGUAGE -> PickerBottomSheet(
            title = stringResource(R.string.ai_set_lang_label),
            options = aiLangOptions,
            selected = settings.aiResponseLanguage,
            onSelect = { viewModel.updateAiSettings(responseLanguage = it) },
            onDismiss = { activePicker = null }
        )
        AppSettingsPicker.AI_PROVIDER -> PickerBottomSheet(
            title = stringResource(R.string.ai_set_provider_label),
            options = aiProviderOptions,
            selected = settings.aiProviderType,
            onSelect = { viewModel.updateAiSettings(providerType = it) },
            onDismiss = { activePicker = null }
        )
        null -> Unit
    }

    // Restore Backup Confirmation Dialog
    pendingRestoreJson?.let { backupJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.restore_backup_title))
            },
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
