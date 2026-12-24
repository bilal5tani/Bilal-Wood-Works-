package com.bilal.woodworks.ui.components

import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.AttachedHardwareCategory
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.HardwareAttachmentEdge
import com.bilal.woodworks.domain.model.HardwareCatalogSpec
import com.bilal.woodworks.domain.model.HardwareJoineryCatalog
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.MaterialFinishCategory
import com.bilal.woodworks.domain.model.MaterialFinishSpec
import com.bilal.woodworks.domain.model.PartHardwareAttachment
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlin.math.roundToInt

private sealed interface MaterialLibraryTab {
    data object All : MaterialLibraryTab
    data class FinishCategory(val category: MaterialFinishCategory) : MaterialLibraryTab
    data class HardwareCategory(val category: AttachedHardwareCategory) : MaterialLibraryTab
}

private sealed interface MaterialLibraryEntry {
    val stableKey: String
    data class Finish(val spec: MaterialFinishSpec) : MaterialLibraryEntry {
        override val stableKey: String = "fin_${spec.id}"
    }
    data class Hardware(val spec: HardwareCatalogSpec) : MaterialLibraryEntry {
        override val stableKey: String = "hw_${spec.id}"
    }
}

/**
 * Right-anchored animated Side Panel Drawer for browsing real-world wood textures
 * (Oak, Walnut, Pine, Sheesham, Teak, Maple) and solid matte / high-gloss finishes
 * while watching the 3D scene update live beside the panel.
 */
@Composable
fun BoxScope.MaterialLibrarySideDrawer(
    isOpen: Boolean,
    selectedParts: List<WoodPart>,
    totalPartsCount: Int,
    attachments: List<PartHardwareAttachment> = emptyList(),
    ratesMap: Map<String, MaterialRateInfo> = emptyMap(),
    currencySymbol: String = "Rs.",
    onSelectAllParts: () -> Unit,
    onApplyFinish: (finish: MaterialFinishSpec, syncCostMaterial: Boolean) -> Unit,
    onResetFinish: () -> Unit,
    onSetGrainDirection: (GrainDirection) -> Unit,
    onAttachHardware: (spec: HardwareCatalogSpec, edge: HardwareAttachmentEdge, customQty: Int?) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf<MaterialLibraryTab>(MaterialLibraryTab.All) }
    var syncCostMaterial by remember { mutableStateOf(false) }

    val selectedPartIds = remember(selectedParts) { selectedParts.mapTo(HashSet()) { it.id } }
    val attachedCatalogIdsOnSelection = remember(attachments, selectedPartIds) {
        if (selectedPartIds.isEmpty()) emptySet()
        else attachments.filter { it.partId in selectedPartIds }.mapTo(HashSet()) { it.catalogItemId }
    }

    val filteredEntries = remember(searchQuery, selectedTab) {
        val q = searchQuery.trim().lowercase()
        val handlesAndKnobs = HardwareJoineryCatalog.allItems.filter {
            it.category == AttachedHardwareCategory.HANDLE || it.category == AttachedHardwareCategory.KNOB
        }
        when (val tab = selectedTab) {
            is MaterialLibraryTab.FinishCategory -> {
                val base = MaterialFinishCatalog.finishesForCategory(tab.category)
                val list = if (q.isEmpty()) base else base.filter {
                    it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
                }
                list.map { MaterialLibraryEntry.Finish(it) }
            }
            is MaterialLibraryTab.HardwareCategory -> {
                val base = handlesAndKnobs.filter { it.category == tab.category }
                val list = if (q.isEmpty()) base else base.filter {
                    it.name.lowercase().contains(q) ||
                        it.subtitle.lowercase().contains(q) ||
                        it.specBadge.lowercase().contains(q) ||
                        it.finishLabel.lowercase().contains(q)
                }
                list.map { MaterialLibraryEntry.Hardware(it) }
            }
            MaterialLibraryTab.All -> {
                val finishes = MaterialFinishCatalog.finishesForCategory(null).let { base ->
                    if (q.isEmpty()) base else base.filter {
                        it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
                    }
                }
                val hw = if (q.isEmpty()) {
                    handlesAndKnobs
                } else {
                    handlesAndKnobs.filter {
                        it.name.lowercase().contains(q) ||
                            it.subtitle.lowercase().contains(q) ||
                            it.specBadge.lowercase().contains(q) ||
                            it.finishLabel.lowercase().contains(q) ||
                            it.category.name.lowercase().contains(q)
                    }
                }
                finishes.map { MaterialLibraryEntry.Finish(it) } + hw.map { MaterialLibraryEntry.Hardware(it) }
            }
        }
    }

    val activeFinishIds = remember(selectedParts) {
        selectedParts.mapNotNull { it.surfaceFinishId }.toSet()
    }
    val activeGrain = remember(selectedParts) {
        selectedParts.firstOrNull()?.grainDirection ?: GrainDirection.ALONG_LENGTH
    }

    AnimatedVisibility(
        visible = isOpen,
        enter = slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .widthIn(min = 264.dp, max = 316.dp)
            .fillMaxWidth(0.76f)
    ) {
        val drawerShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
        Surface(
            color = Color.Transparent,
            shape = drawerShape,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = null,
            modifier = Modifier
                .fillMaxSize()
                .glassLiveBackdrop(shape = drawerShape, variant = GlassVariant.DRAWER)
                .testTag("material_library_side_drawer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp, bottom = 8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Texture,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.material_library_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val targetLabel = when {
                            selectedParts.isEmpty() -> stringResource(R.string.mat_lib_no_selection)
                            selectedParts.size == 1 -> stringResource(R.string.mat_lib_apply_target, selectedParts.first().name)
                            else -> stringResource(R.string.mat_lib_apply_count, selectedParts.size)
                        }
                        Text(
                            text = targetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedParts.isEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("material_library_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }

                // Empty selection helper banner
                if (selectedParts.isEmpty() && totalPartsCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.mat_lib_no_selection),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onSelectAllParts,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .testTag("mat_lib_select_all_btn")
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.mat_lib_select_all_parts), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.material_library_search_hint),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("material_library_search")
                )

                // Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs: List<Triple<MaterialLibraryTab, Int, String>> = listOf(
                        Triple(MaterialLibraryTab.All, R.string.mat_cat_all, "all"),
                        Triple(MaterialLibraryTab.FinishCategory(MaterialFinishCategory.NATURAL_WOOD), R.string.mat_cat_wood, "natural_wood"),
                        Triple(MaterialLibraryTab.FinishCategory(MaterialFinishCategory.SHEET_VENEER), R.string.mat_cat_veneer, "sheet_veneer"),
                        Triple(MaterialLibraryTab.FinishCategory(MaterialFinishCategory.SOLID_MATTE), R.string.mat_cat_matte, "solid_matte"),
                        Triple(MaterialLibraryTab.FinishCategory(MaterialFinishCategory.HIGH_GLOSS), R.string.mat_cat_gloss, "high_gloss"),
                        Triple(MaterialLibraryTab.HardwareCategory(AttachedHardwareCategory.HANDLE), R.string.mat_cat_handles, "handles"),
                        Triple(MaterialLibraryTab.HardwareCategory(AttachedHardwareCategory.KNOB), R.string.mat_cat_knobs, "knobs")
                    )
                    tabs.forEach { (tab, labelRes, tagSuffix) ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .testTag("mat_lib_cat_$tagSuffix")
                        )
                    }
                }

                // Quick options bar: Grain orientation + Sync cost + Reset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedParts.isNotEmpty()) {
                        FilterChip(
                            selected = activeGrain == GrainDirection.ALONG_LENGTH,
                            onClick = {
                                val next = if (activeGrain == GrainDirection.ALONG_LENGTH) {
                                    GrainDirection.ALONG_WIDTH
                                } else {
                                    GrainDirection.ALONG_LENGTH
                                }
                                onSetGrainDirection(next)
                            },
                            label = {
                                Text(
                                    text = stringResource(
                                        if (activeGrain == GrainDirection.ALONG_WIDTH) R.string.mat_lib_grain_width
                                        else R.string.mat_lib_grain_length
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.height(32.dp)
                        )
                        FilterChip(
                            selected = syncCostMaterial,
                            onClick = { syncCostMaterial = !syncCostMaterial },
                            label = {
                                Text(
                                    text = stringResource(R.string.mat_lib_sync_cost_material),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.height(32.dp)
                        )
                        OutlinedButton(
                            onClick = onResetFinish,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 40.dp, minHeight = 32.dp)
                                .height(32.dp)
                                .testTag("mat_lib_reset_btn")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.mat_lib_reset_finish),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                // Swatch & Handle/Knob Grid
                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.mat_lib_empty_search),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredEntries, key = { it.stableKey }) { entry ->
                            when (entry) {
                                is MaterialLibraryEntry.Finish -> {
                                    val isApplied = entry.spec.id in activeFinishIds
                                    MaterialFinishSwatchCard(
                                        finish = entry.spec,
                                        isSelected = isApplied,
                                        enabled = selectedParts.isNotEmpty(),
                                        onClick = { onApplyFinish(entry.spec, syncCostMaterial) }
                                    )
                                }
                                is MaterialLibraryEntry.Hardware -> {
                                    val isAttached = entry.spec.id in attachedCatalogIdsOnSelection
                                    val unitPrice = ratesMap[entry.spec.linkedRateId]?.rate?.takeIf { it > 0.0 }
                                        ?: entry.spec.defaultUnitRate
                                    MaterialHardwareCard(
                                        item = entry.spec,
                                        isAttached = isAttached,
                                        unitRate = unitPrice,
                                        currencySymbol = currencySymbol,
                                        enabled = selectedParts.isNotEmpty(),
                                        onClick = {
                                            onAttachHardware(
                                                entry.spec,
                                                HardwareAttachmentEdge.AUTO_SMART,
                                                1
                                            )
                                        }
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
private fun MaterialFinishSwatchCard(
    finish: MaterialFinishSpec,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val swatchBitmap = remember(finish.id) {
        MaterialTextureGenerator.getSwatchImageBitmap(finish)
    }
    val badgeText = when (finish.category) {
        MaterialFinishCategory.NATURAL_WOOD -> "WOOD"
        MaterialFinishCategory.SHEET_VENEER -> "SHEET"
        MaterialFinishCategory.SOLID_MATTE -> "MATTE"
        MaterialFinishCategory.HIGH_GLOSS -> "GLOSS"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("mat_lib_item_${finish.id}")
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, Color.Black.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            ) {
                Image(
                    bitmap = swatchBitmap,
                    contentDescription = finish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                if (isSelected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = finish.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = finish.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MaterialHardwareCard(
    item: HardwareCatalogSpec,
    isAttached: Boolean,
    unitRate: Double,
    currencySymbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isAttached) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(
            width = if (isAttached) 2.dp else 1.dp,
            color = if (isAttached) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("mat_lib_hw_${item.id}")
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, Color.Black.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            ) {
                HardwareSchematicCanvas(
                    category = item.category,
                    metalColor = Color(item.metalColorHex),
                    visualStyle = item.visualStyle,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.64f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = if (item.category == AttachedHardwareCategory.KNOB) "KNOB" else "HANDLE",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                if (isAttached) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.hw_attached_badge),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$currencySymbol ${unitRate.roundToInt()} • ${item.finishLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
