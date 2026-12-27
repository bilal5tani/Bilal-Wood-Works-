package com.bilal.woodworks.core.joinery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointSuggestion
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.ui.components.JointCanvasIcon

/**
 * Display modes supported by the unified [JointPicker] composable:
 * - [FULL_CARD]: Full 33-type picker card with search, filters, ratings, tips & smart suggestions
 * - [COMPACT_STRIP]: Horizontal chip strip used in Cutting Layout & Length Cutting cards
 * - [PRESET_CHIPS]: Quick template flow row (including Auto Smart) used in Chool dialogs & mode selectors
 */
enum class JointPickerMode {
    FULL_CARD,
    COMPACT_STRIP,
    PRESET_CHIPS
}

/**
 * Returns true for structural wooden/sheet parts where woodworking joint specs apply.
 */
fun supportsWoodJointType(part: WoodPart): Boolean =
    part.materialCategory == MaterialCategory.SHEET ||
        part.materialCategory == MaterialCategory.SOLID_WOOD

@Composable
fun jointGroupLabel(group: JointGroup): String = when (group) {
    JointGroup.BASIC -> stringResource(R.string.joint_group_basic)
    JointGroup.CORNER -> stringResource(R.string.joint_group_corner)
    JointGroup.FRAME -> stringResource(R.string.joint_group_frame)
    JointGroup.LOOSE_FASTENERS -> stringResource(R.string.joint_group_loose_fasteners)
    JointGroup.LENGTHENING -> stringResource(R.string.joint_group_lengthening)
    JointGroup.LOCAL_ESSENTIALS -> stringResource(R.string.joint_group_local_essentials)
    JointGroup.ADVANCED -> stringResource(R.string.joint_group_advanced)
}

@Composable
fun woodJointLabel(jointType: JointType): String {
    val isUrdu = LocalLayoutDirection.current == LayoutDirection.Rtl
    return if (isUrdu) jointType.urduLabel else jointType.displayLabel
}

@Composable
fun woodJointShortLabel(jointType: JointType): String = jointType.shortCode

@Composable
fun woodJointSpecHint(jointType: JointType): String {
    val isUrdu = LocalLayoutDirection.current == LayoutDirection.Rtl
    return if (isUrdu) jointType.spec.recommendedUseUrdu else jointType.spec.recommendedUse
}

/**
 * Single unified woodworking joint picker across the entire app (Editor 3D, Scratch Studio,
 * Simple Carpenter, Dimension Sheet, Modifier Panels, Chool Dialog, and Cutting Layout).
 */
@Composable
fun JointPicker(
    currentJoint: JointType,
    onSelectJoint: (JointType) -> Unit,
    modifier: Modifier = Modifier,
    mode: JointPickerMode = JointPickerMode.FULL_CARD,
    selectedPartsCount: Int = 1,
    onApplyToAllSelected: ((JointType) -> Unit)? = null,
    autoModeSelected: Boolean = false,
    onSelectAutoMode: (() -> Unit)? = null,
    whyThisJointText: String? = null,
    onSwapChoolSaal: (() -> Unit)? = null,
    cutListImpactLine: String? = null,
    isPreviewing: Boolean = false,
    onTogglePreview: (() -> Unit)? = null,
    showAdvancedJoints: Boolean = false,
    onToggleAdvancedJoints: ((Boolean) -> Unit)? = null,
    suggestion: JointSuggestion? = null,
    computedSpecText: String? = null,
    presetChoices: List<JointType?> = JointFilterLogic.quickPresetChoices,
    onSelectNullableJoint: ((JointType?) -> Unit)? = null,
    stripLabel: String? = null,
    testTagPrefix: String = "joint_selector"
) {
    when (mode) {
        JointPickerMode.FULL_CARD -> JointPickerFullCard(
            currentJoint = currentJoint,
            onSelectJoint = onSelectJoint,
            modifier = modifier,
            selectedPartsCount = selectedPartsCount,
            onApplyToAllSelected = onApplyToAllSelected,
            autoModeSelected = autoModeSelected,
            onSelectAutoMode = onSelectAutoMode,
            whyThisJointText = whyThisJointText,
            onSwapChoolSaal = onSwapChoolSaal,
            cutListImpactLine = cutListImpactLine,
            isPreviewing = isPreviewing,
            onTogglePreview = onTogglePreview,
            showAdvancedJoints = showAdvancedJoints,
            onToggleAdvancedJoints = onToggleAdvancedJoints,
            suggestion = suggestion,
            computedSpecText = computedSpecText,
            testTagPrefix = testTagPrefix
        )

        JointPickerMode.COMPACT_STRIP -> JointPickerCompactStrip(
            currentJoint = currentJoint,
            onSelectJoint = onSelectJoint,
            label = stripLabel,
            testTagPrefix = testTagPrefix,
            modifier = modifier
        )

        JointPickerMode.PRESET_CHIPS -> JointPickerPresetChips(
            selectedJointType = if (autoModeSelected) null else currentJoint,
            presetChoices = presetChoices,
            onSelectJointType = { choice ->
                if (onSelectNullableJoint != null) {
                    onSelectNullableJoint(choice)
                } else if (choice == null) {
                    onSelectAutoMode?.invoke()
                } else {
                    onSelectJoint(choice)
                }
            },
            testTagPrefix = testTagPrefix,
            modifier = modifier
        )
    }
}

@Composable
private fun JointPickerCompactStrip(
    currentJoint: JointType,
    onSelectJoint: (JointType) -> Unit,
    label: String?,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = (label ?: stringResource(R.string.joint_type_label)) + ":",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        JointCatalog.allTypes.forEach { joint ->
            val selected = currentJoint == joint
            FilterChip(
                selected = selected,
                onClick = { onSelectJoint(joint) },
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
                    .testTag("${testTagPrefix}_${joint.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JointPickerPresetChips(
    selectedJointType: JointType?,
    presetChoices: List<JointType?>,
    onSelectJointType: (JointType?) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.joinery_preset_template_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (selectedJointType == null) {
                stringResource(R.string.joinery_template_auto_smart_desc)
            } else {
                woodJointSpecHint(selectedJointType)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presetChoices.forEach { preset ->
                val tagSuffix = preset?.name?.lowercase() ?: "auto_smart"
                FilterChip(
                    selected = selectedJointType == preset,
                    onClick = { onSelectJointType(preset) },
                    label = {
                        Text(
                            text = if (preset == null) {
                                stringResource(R.string.joint_picker_auto)
                            } else {
                                woodJointLabel(preset)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_$tagSuffix")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JointPickerFullCard(
    currentJoint: JointType,
    onSelectJoint: (JointType) -> Unit,
    modifier: Modifier = Modifier,
    selectedPartsCount: Int = 1,
    onApplyToAllSelected: ((JointType) -> Unit)? = null,
    autoModeSelected: Boolean = false,
    onSelectAutoMode: (() -> Unit)? = null,
    whyThisJointText: String? = null,
    onSwapChoolSaal: (() -> Unit)? = null,
    cutListImpactLine: String? = null,
    isPreviewing: Boolean = false,
    onTogglePreview: (() -> Unit)? = null,
    showAdvancedJoints: Boolean = false,
    onToggleAdvancedJoints: ((Boolean) -> Unit)? = null,
    suggestion: JointSuggestion? = null,
    computedSpecText: String? = null,
    testTagPrefix: String = "joint_selector"
) {
    val isUrdu = LocalLayoutDirection.current == LayoutDirection.Rtl
    var expandedAll by remember { mutableStateOf(false) }
    var localAdvanced by remember(showAdvancedJoints) { mutableStateOf(showAdvancedJoints) }
    val effectiveAdvanced = if (onToggleAdvancedJoints != null) showAdvancedJoints else localAdvanced

    var selectedGroup by remember(currentJoint, effectiveAdvanced) {
        val g = currentJoint.group
        mutableStateOf<JointGroup?>(if (g.isAdvanced && !effectiveAdvanced) JointGroup.BASIC else g)
    }
    var searchQuery by remember { mutableStateOf("") }
    var strongOnly by remember { mutableStateOf(false) }
    var beginnerOnly by remember { mutableStateOf(false) }
    var noSpecialToolsOnly by remember { mutableStateOf(false) }

    val spec = currentJoint.spec
    val activeLabel = if (autoModeSelected) {
        stringResource(R.string.joint_picker_auto)
    } else {
        woodJointLabel(currentJoint)
    }
    val visibleGroups = remember(effectiveAdvanced) {
        JointCatalog.visibleGroups(effectiveAdvanced)
    }
    val filterState = remember(
        searchQuery,
        strongOnly,
        beginnerOnly,
        noSpecialToolsOnly,
        effectiveAdvanced,
        selectedGroup,
        expandedAll
    ) {
        JointPickerFilter(
            searchQuery = searchQuery,
            strongOnly = strongOnly,
            beginnerOnly = beginnerOnly,
            noSpecialToolsOnly = noSpecialToolsOnly,
            showAdvanced = effectiveAdvanced,
            selectedGroup = selectedGroup,
            expandedAll = expandedAll
        )
    }
    val visibleTypes = remember(filterState, currentJoint.group) {
        JointFilterLogic.filterJointTypes(filterState, fallbackGroup = currentJoint.group)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row with current Canvas icon + active joint pill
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
                    JointCanvasIcon(
                        jointType = currentJoint,
                        size = 28.dp
                    )
                    Text(
                        text = stringResource(R.string.joint_picker_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!autoModeSelected && currentJoint == JointType.BUTT) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        Color(currentJoint.group.colorHex).copy(alpha = 0.16f)
                    }
                ) {
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!autoModeSelected && currentJoint == JointType.BUTT) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Color(currentJoint.group.colorHex)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Smart suggestion banner
            if (suggestion != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_suggestion_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.joint_picker_best_match)} ${woodJointLabel(suggestion.primary)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = suggestion.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SuggestionChip(
                                onClick = { onSelectJoint(suggestion.primary) },
                                label = { Text(woodJointShortLabel(suggestion.primary), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_suggestion_primary")
                            )
                            suggestion.alternatives.forEach { alt ->
                                SuggestionChip(
                                    onClick = { onSelectJoint(alt) },
                                    label = { Text(woodJointShortLabel(alt), style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("${testTagPrefix}_suggestion_alt_${alt.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Search box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.joint_picker_search_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(android.R.string.cancel)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("joint_picker_search")
            )

            // Quick filter chips + Advanced toggle (OFF by default)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = strongOnly,
                    onClick = { strongOnly = !strongOnly },
                    label = { Text(stringResource(R.string.joint_filter_strong), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_filter_strong")
                )
                FilterChip(
                    selected = beginnerOnly,
                    onClick = { beginnerOnly = !beginnerOnly },
                    label = { Text(stringResource(R.string.joint_filter_beginner), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_filter_beginner")
                )
                FilterChip(
                    selected = noSpecialToolsOnly,
                    onClick = { noSpecialToolsOnly = !noSpecialToolsOnly },
                    label = { Text(stringResource(R.string.joint_filter_no_special_tools), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_filter_basic_tools")
                )
                FilterChip(
                    selected = effectiveAdvanced,
                    onClick = {
                        val next = !effectiveAdvanced
                        if (onToggleAdvancedJoints != null) {
                            onToggleAdvancedJoints(next)
                        } else {
                            localAdvanced = next
                        }
                        if (next) {
                            selectedGroup = JointGroup.ADVANCED
                        } else if (selectedGroup?.isAdvanced == true) {
                            selectedGroup = JointGroup.BASIC
                        }
                    },
                    label = { Text(stringResource(R.string.joint_filter_show_advanced), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_toggle_advanced")
                )
            }

            // Group filter row (+ Auto Smart option)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onSelectAutoMode != null) {
                    FilterChip(
                        selected = autoModeSelected,
                        onClick = onSelectAutoMode,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.joint_picker_auto),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (autoModeSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_auto_smart")
                    )
                }
                visibleGroups.forEach { group ->
                    val isGroupSelected = selectedGroup == group && !filterState.hasActiveFilter
                    FilterChip(
                        selected = isGroupSelected,
                        onClick = {
                            selectedGroup = if (isGroupSelected && expandedAll) null else group
                            expandedAll = true
                        },
                        label = {
                            Text(
                                text = jointGroupLabel(group),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isGroupSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_group_${group.name.lowercase()}")
                    )
                }
                TextButton(
                    onClick = {
                        expandedAll = !expandedAll
                        if (expandedAll) selectedGroup = null
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_toggle_all_btn")
                ) {
                    Icon(
                        imageVector = if (expandedAll) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            if (expandedAll) R.string.joint_picker_collapse else R.string.joint_picker_expand_all
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Grouped joint chips with pure Compose Canvas icons
            if (visibleTypes.isEmpty()) {
                Text(
                    text = stringResource(R.string.joint_picker_no_matches),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleTypes.forEach { joint ->
                        val selected = !autoModeSelected && currentJoint == joint
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectJoint(joint) },
                            leadingIcon = {
                                JointCanvasIcon(
                                    jointType = joint,
                                    size = 22.dp,
                                    tintOverride = if (selected) MaterialTheme.colorScheme.onPrimary else null
                                )
                            },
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
                                selectedContainerColor = Color(joint.group.colorHex),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${testTagPrefix}_${joint.name.lowercase()}")
                        )
                    }
                }
            }

            // Strength & Difficulty rating chips + hardware / tool / 3D note
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.joint_picker_strength, spec.strengthRating),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = stringResource(R.string.joint_picker_difficulty, spec.difficultyRating),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (spec.requiredHardware.isNotEmpty()) {
                    val hw = spec.requiredHardware.first()
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Hardware,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (hw.scaleByContactLength) {
                                    stringResource(R.string.joint_picker_hw_scaled_note, hw.name)
                                } else {
                                    stringResource(R.string.joint_picker_hw_note, hw.quantityPerJoint, hw.name)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = stringResource(R.string.joint_picker_no_hw),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (spec.is3DApproximation) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = stringResource(R.string.joint_picker_approx_3d),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Best for + Roman Urdu tip + Tools needed
            Text(
                text = stringResource(
                    R.string.joint_picker_when_to_use,
                    if (isUrdu) spec.recommendedUseUrdu else spec.recommendedUse
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.joint_picker_tip_label)} ${spec.tipRomanUrdu}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${stringResource(R.string.joint_picker_tools_label)} ${spec.toolSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Dynamic computed specification or cut-list impact preview line
            AnimatedVisibility(visible = !computedSpecText.isNullOrBlank() || !cutListImpactLine.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = listOfNotNull(computedSpecText, cutListImpactLine).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // "Why this joint?" + Swap Chool/Saal + Ghost Preview actions
            if (!whyThisJointText.isNullOrBlank() || onSwapChoolSaal != null || onTogglePreview != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!whyThisJointText.isNullOrBlank()) {
                        Text(
                            text = "${stringResource(R.string.joint_picker_why_label)} $whyThisJointText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("${testTagPrefix}_why_text")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSwapChoolSaal != null && spec.supportsTenonSwap) {
                            SuggestionChip(
                                onClick = onSwapChoolSaal,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.joint_picker_swap_chool_saal),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_swap_chool_saal_btn")
                            )
                        }
                        if (onTogglePreview != null) {
                            FilterChip(
                                selected = isPreviewing,
                                onClick = onTogglePreview,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(
                                            if (isPreviewing) R.string.joint_picker_previewing
                                            else R.string.joint_picker_preview_btn
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_preview_btn")
                            )
                        }
                    }
                }
            }

            if (selectedPartsCount > 1 && onApplyToAllSelected != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onApplyToAllSelected(currentJoint) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_apply_multi_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.joint_apply_multi_btn, selectedPartsCount),
                            style = MaterialTheme.typography.labelSmall,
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
