package com.bilal.woodworks.feature.more

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.MaterialRateEntity
import com.bilal.woodworks.data.local.db.ShopRuleEntity
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.screens.rates.RatesScreen
import com.bilal.woodworks.ui.screens.settings.SettingsScreen
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsScreen
import com.bilal.woodworks.ui.screens.settings.viewer.ViewerSettingsUiState
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.GlassTintPreset
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.MAX_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MAX_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.MIN_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MIN_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.ThemeMode
import com.bilal.woodworks.ui.theme.glassSurface
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class MoreDestination {
    HUB,
    RATES,
    SETTINGS,
    VIEWER_DEFAULTS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    settings: AppSettings,
    rates: List<MaterialRateEntity>,
    shopRules: List<ShopRuleEntity>,
    mainViewModel: MainViewModel,
    editorUiState: EditorUiState,
    editorViewModel: EditorViewModel,
    initialSection: String? = null
) {
    var destination by remember {
        mutableStateOf(resolveInitialDestination(initialSection))
    }
    var settingsInitialSection by remember {
        mutableStateOf(resolveSettingsSection(initialSection))
    }

    LaunchedEffect(initialSection) {
        if (initialSection != null) {
            destination = resolveInitialDestination(initialSection)
            settingsInitialSection = resolveSettingsSection(initialSection)
        }
    }

    BackHandler(enabled = destination != MoreDestination.HUB) {
        destination = MoreDestination.HUB
    }

    when (destination) {
        MoreDestination.RATES -> {
            RatesScreen(
                settings = settings,
                rates = rates,
                viewModel = mainViewModel,
                onBack = { destination = MoreDestination.HUB }
            )
        }

        MoreDestination.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                shopRules = shopRules,
                viewModel = mainViewModel,
                onBack = { destination = MoreDestination.HUB },
                initialSection = settingsInitialSection
            )
        }

        MoreDestination.VIEWER_DEFAULTS -> {
            MoreViewerDefaultsHost(
                editorUiState = editorUiState,
                editorViewModel = editorViewModel,
                mainViewModel = mainViewModel,
                onBack = { destination = MoreDestination.HUB }
            )
        }

        MoreDestination.HUB -> {
            MoreHubContent(
                settings = settings,
                ratesCount = rates.size,
                shopRulesCount = shopRules.size,
                mainViewModel = mainViewModel,
                onOpenRates = { destination = MoreDestination.RATES },
                onOpenShopAndRules = {
                    settingsInitialSection = "shop"
                    destination = MoreDestination.SETTINGS
                },
                onOpenAiSettings = {
                    settingsInitialSection = "ai"
                    destination = MoreDestination.SETTINGS
                },
                onOpenViewerDefaults = { destination = MoreDestination.VIEWER_DEFAULTS },
                onOpenBackup = {
                    settingsInitialSection = "backup"
                    destination = MoreDestination.SETTINGS
                }
            )
        }
    }
}

private fun resolveInitialDestination(section: String?): MoreDestination =
    when (section?.lowercase(Locale.ROOT)) {
        "rates" -> MoreDestination.RATES
        "viewer", "viewer_defaults" -> MoreDestination.VIEWER_DEFAULTS
        "shop", "rules", "ai", "backup", "glass", "prefs", "joinery", "settings" -> MoreDestination.SETTINGS
        else -> MoreDestination.HUB
    }

private fun resolveSettingsSection(section: String?): String? =
    when (section?.lowercase(Locale.ROOT)) {
        "shop", "rules", "ai", "backup", "glass", "prefs", "joinery" -> section.lowercase(Locale.ROOT)
        else -> null
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreHubContent(
    settings: AppSettings,
    ratesCount: Int,
    shopRulesCount: Int,
    mainViewModel: MainViewModel,
    onOpenRates: () -> Unit,
    onOpenShopAndRules: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenViewerDefaults: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val glass = LocalGlassStyle.current
    var glassAdvancedExpanded by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(22.dp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("more_hub_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "more_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (glass.enabled) 0.85f else 1f),
                    shape = RoundedCornerShape(16.dp),
                    border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.more_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.more_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Primary Market Rates card
        item(key = "more_rates_card") {
            Surface(
                shape = cardShape,
                color = if (glass.enabled) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                border = if (glass.enabled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (glass.enabled) {
                            Modifier.glassSurface(
                                shape = cardShape,
                                variant = GlassVariant.CARD,
                                borderWidth = 1.dp
                            )
                        } else {
                            Modifier.clip(cardShape)
                        }
                    )
                    .clickable(onClick = onOpenRates)
                    .testTag("more_row_rates")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.more_row_rates),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.more_row_rates_sub, ratesCount, settings.currencySymbol),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Inline Preferences card (Language, Units, Theme, Frosted Glass + Advanced expander)
        item(key = "more_preferences_card") {
            val containerModifier = if (glass.enabled) {
                Modifier.glassSurface(
                    shape = cardShape,
                    variant = GlassVariant.CARD,
                    borderWidth = 1.dp
                )
            } else {
                Modifier
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), cardShape)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(containerModifier)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.as_section_preferences),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Language
                PreferenceChipGroup(
                    label = stringResource(R.string.language_label),
                    options = listOf(
                        false to stringResource(R.string.language_english),
                        true to stringResource(R.string.language_urdu)
                    ),
                    selected = settings.isUrdu,
                    onSelect = { mainViewModel.setLanguage(it) },
                    testTagPrefix = "more_lang"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Theme
                PreferenceChipGroup(
                    label = stringResource(R.string.theme_label),
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark)
                    ),
                    selected = settings.themeMode,
                    onSelect = { mainViewModel.setThemeMode(it) },
                    testTagPrefix = "more_theme"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Default Units
                PreferenceChipGroup(
                    label = stringResource(R.string.default_unit_label),
                    options = listOf(
                        UnitSystem.FEET_INCHES_SUTAR to stringResource(R.string.unit_pill_ft),
                        UnitSystem.INCHES_SUTAR to stringResource(R.string.unit_pill_in),
                        UnitSystem.MM to stringResource(R.string.unit_pill_mm),
                        UnitSystem.CM to stringResource(R.string.unit_pill_cm)
                    ),
                    selected = settings.defaultUnit,
                    onSelect = { mainViewModel.setDefaultUnit(it) },
                    testTagPrefix = "more_unit"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Frosted Glass toggle + collapsed "Advanced" expander
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { mainViewModel.setGlassmorphismEnabled(!settings.glassmorphismEnabled) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BlurOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.glass_enable_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.glass_enable_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = settings.glassmorphismEnabled,
                        onCheckedChange = { mainViewModel.setGlassmorphismEnabled(it) },
                        modifier = Modifier.testTag("more_glass_enable_switch")
                    )
                }

                AnimatedVisibility(
                    visible = settings.glassmorphismEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (glassAdvancedExpanded) 180f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "more_glass_adv_chevron"
                    )
                    val opacityPercent = (settings.glassOpacity * 100f).roundToInt()
                    val blurDpInt = settings.glassBlurRadiusDp.roundToInt()
                    val isGlassModified = abs(settings.glassOpacity - DEFAULT_GLASS_OPACITY) > 0.01f ||
                        abs(settings.glassBlurRadiusDp - DEFAULT_GLASS_BLUR_DP) > 0.5f ||
                        settings.glassTintPreset != GlassTintPreset.WARM_CREAM ||
                        !settings.glassBorderEnabled ||
                        !settings.glassShadowEnabled

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { glassAdvancedExpanded = !glassAdvancedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("more_glass_advanced_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.glass_advanced_toggle),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${blurDpInt}dp · $opacityPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.rotate(chevronRotation)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = glassAdvancedExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Blur slider
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.glass_blur_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$blurDpInt dp",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = settings.glassBlurRadiusDp,
                                        onValueChange = { mainViewModel.setGlassBlurRadiusDp(it) },
                                        valueRange = MIN_GLASS_BLUR_DP..MAX_GLASS_BLUR_DP,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag("more_glass_blur_slider")
                                    )
                                }

                                // Opacity slider
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.glass_opacity_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$opacityPercent%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = settings.glassOpacity,
                                        onValueChange = { mainViewModel.setGlassOpacity(it) },
                                        valueRange = MIN_GLASS_OPACITY..MAX_GLASS_OPACITY,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag("more_glass_opacity_slider")
                                    )
                                }

                                // Tint chips
                                Text(
                                    text = stringResource(R.string.glass_tint_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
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
                                            onClick = { mainViewModel.setGlassTintPreset(preset) },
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
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = glass.accentTintColor
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("more_glass_tint_${preset.name.lowercase(Locale.ROOT)}")
                                        )
                                    }
                                }

                                if (isGlassModified) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                mainViewModel.applyGlassPreset(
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
                                                .testTag("more_glass_reset_btn")
                                        ) {
                                            Text(stringResource(R.string.glass_reset_btn))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped navigation card (Shop Profile & Rules, AI Settings, Viewer Defaults, Backup/Restore)
        item(key = "more_tools_group") {
            val containerModifier = if (glass.enabled) {
                Modifier.glassSurface(
                    shape = cardShape,
                    variant = GlassVariant.CARD,
                    borderWidth = 1.dp
                )
            } else {
                Modifier
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), cardShape)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(containerModifier)
            ) {
                MoreNavRow(
                    icon = Icons.Default.Store,
                    title = stringResource(R.string.more_row_shop_rules),
                    subtitle = stringResource(R.string.more_row_shop_rules_sub, settings.shopName, shopRulesCount),
                    onClick = onOpenShopAndRules,
                    testTag = "more_row_shop_rules"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(start = 68.dp)
                )
                MoreNavRow(
                    icon = Icons.Default.AutoAwesome,
                    title = stringResource(R.string.more_row_ai),
                    subtitle = stringResource(R.string.more_row_ai_sub),
                    onClick = onOpenAiSettings,
                    testTag = "more_row_ai"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(start = 68.dp)
                )
                MoreNavRow(
                    icon = Icons.Default.ViewInAr,
                    title = stringResource(R.string.more_row_viewer_defaults),
                    subtitle = stringResource(R.string.more_row_viewer_defaults_sub),
                    onClick = onOpenViewerDefaults,
                    testTag = "more_row_viewer_defaults"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(start = 68.dp)
                )
                MoreNavRow(
                    icon = Icons.Default.Backup,
                    title = stringResource(R.string.more_row_backup),
                    subtitle = stringResource(R.string.more_row_backup_sub),
                    onClick = onOpenBackup,
                    testTag = "more_row_backup"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> PreferenceChipGroup(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, (value, title) ->
                FilterChip(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    label = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_$idx")
                )
            }
        }
    }
}

@Composable
private fun MoreNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Reuses the existing [ViewerSettingsScreen] composable directly with zero duplicated rows.
 */
@Composable
private fun MoreViewerDefaultsHost(
    editorUiState: EditorUiState,
    editorViewModel: EditorViewModel,
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    val mappedState = ViewerSettingsUiState(
        unit = editorUiState.activeUnit,
        theme = editorUiState.viewerTheme,
        brightness = editorUiState.viewerLightingBrightness,
        lightingPreset = editorUiState.viewerLightingPreset,
        shadowsEnabled = editorUiState.viewerShadowsEnabled,
        lightAzimuthDeg = editorUiState.viewerLightAzimuthDeg,
        lightElevationDeg = editorUiState.viewerLightElevationDeg,
        shadowIntensity = editorUiState.viewerShadowIntensity,
        orbitSpeed = editorUiState.viewerCameraSensitivity,
        showGrid = editorUiState.viewerShowGrid,
        gridSpacingMm = editorUiState.viewerGridSpacingMm,
        showAxes = editorUiState.viewerShowAxes,
        smartGuidesEnabled = editorUiState.viewerSmartGuidesEnabled,
        showDimensions = editorUiState.showDimensions,
        showAllPartsDimensions = editorUiState.showAllPartsDimensions,
        snapEnabled = null,
        snapGridMm = 12.7,
        gizmoSize = editorUiState.viewerGizmoSize,
        gizmoToolMode = editorUiState.viewerGizmoToolMode,
        gizmoFlipSensitivity = editorUiState.viewerGizmoFlipSensitivity,
        gizmoRotationSensitivity = editorUiState.viewerGizmoRotationSensitivity,
        gizmoScalingSensitivity = editorUiState.viewerGizmoScalingSensitivity,
        joineryConnectMode = editorUiState.joineryConnectMode,
        defaultJointType = editorUiState.defaultJointType,
        jointContactToleranceMm = editorUiState.jointContactToleranceMm,
        showJointsInViewer = editorUiState.showJointsInViewer,
        glassmorphismEnabled = editorUiState.glassmorphismEnabled,
        glassOpacity = editorUiState.glassOpacity,
        glassBlurRadiusDp = editorUiState.glassBlurRadiusDp,
        glassTintPreset = editorUiState.glassTintPreset,
        glassBorderEnabled = editorUiState.glassBorderEnabled,
        glassShadowEnabled = editorUiState.glassShadowEnabled
    )
    val stateFlow = remember { MutableStateFlow(mappedState) }
    SideEffect {
        stateFlow.value = mappedState
    }

    ViewerSettingsScreen(
        uiStateFlow = stateFlow,
        onBack = onBack,
        onSelectUnit = {
            editorViewModel.setActiveUnit(it)
            mainViewModel.setDefaultUnit(it)
        },
        onSetTheme = { editorViewModel.setViewerTheme(it) },
        onSetBrightness = { editorViewModel.setViewerLightingBrightness(it) },
        onSetLightingPreset = { editorViewModel.setViewerLightingPreset(it) },
        onSetShadowsEnabled = { editorViewModel.setViewerShadowsEnabled(it) },
        onSetLightAzimuthDeg = { editorViewModel.setViewerLightAzimuthDeg(it) },
        onSetLightElevationDeg = { editorViewModel.setViewerLightElevationDeg(it) },
        onSetShadowIntensity = { editorViewModel.setViewerShadowIntensity(it) },
        onSetOrbitSpeed = { editorViewModel.setViewerCameraSensitivity(it) },
        onSetShowGrid = { editorViewModel.setViewerShowGrid(it) },
        onSetGridSpacingMm = { editorViewModel.setViewerGridSpacingMm(it) },
        onSetShowAxes = { editorViewModel.setViewerShowAxes(it) },
        onSetSmartGuidesEnabled = { editorViewModel.setViewerSmartGuidesEnabled(it) },
        onSetShowDimensions = { desired ->
            if (desired != editorUiState.showDimensions) {
                editorViewModel.toggleDimensions()
            }
        },
        onSetShowAllPartsDimensions = { editorViewModel.setShowAllPartsDimensions(it) },
        onSetSnapEnabled = null,
        onSetSnapGridMm = null,
        onSetGizmoSize = { editorViewModel.setViewerGizmoSize(it) },
        onSelectGizmoToolMode = { editorViewModel.selectGizmoToolMode(it, activateNow = false) },
        onSetGizmoFlipSensitivity = { editorViewModel.setViewerGizmoFlipSensitivity(it) },
        onSetGizmoRotationSensitivity = { editorViewModel.setViewerGizmoRotationSensitivity(it) },
        onSetGizmoScalingSensitivity = { editorViewModel.setViewerGizmoScalingSensitivity(it) },
        onSetJoineryConnectMode = {
            editorViewModel.setJoineryConnectMode(it)
            mainViewModel.setJoineryConnectMode(it)
        },
        onSetDefaultJointType = {
            editorViewModel.setDefaultJointType(it)
            mainViewModel.setDefaultJointType(it)
        },
        onSetJointContactToleranceMm = {
            editorViewModel.setJointContactToleranceMm(it)
            mainViewModel.setJointContactToleranceMm(it)
        },
        onSetShowJointsInViewer = {
            editorViewModel.setShowJointsInViewer(it)
            mainViewModel.setShowJointsInViewer(it)
        },
        onSetGlassmorphismEnabled = {
            editorViewModel.setGlassmorphismEnabled(it)
            mainViewModel.setGlassmorphismEnabled(it)
        },
        onSetGlassOpacity = {
            editorViewModel.setGlassOpacity(it)
            mainViewModel.setGlassOpacity(it)
        },
        onSetGlassBlurRadiusDp = {
            editorViewModel.setGlassBlurRadiusDp(it)
            mainViewModel.setGlassBlurRadiusDp(it)
        },
        onSetGlassTintPreset = {
            editorViewModel.setGlassTintPreset(it)
            mainViewModel.setGlassTintPreset(it)
        },
        onSetGlassBorderEnabled = {
            editorViewModel.setGlassBorderEnabled(it)
            mainViewModel.setGlassBorderEnabled(it)
        },
        onSetGlassShadowEnabled = {
            editorViewModel.setGlassShadowEnabled(it)
            mainViewModel.setGlassShadowEnabled(it)
        },
        onApplyJoineryToTouching = null
    )
}
