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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.AttachedHardwareCategory
import com.bilal.woodworks.domain.model.HardwareAttachmentEdge
import com.bilal.woodworks.domain.model.HardwareCatalogSpec
import com.bilal.woodworks.domain.model.HardwareJoineryCatalog
import com.bilal.woodworks.domain.model.HardwareVisualStyle
import com.bilal.woodworks.domain.model.PartHardwareAttachment
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlin.math.roundToInt

/**
 * Right-anchored animated Side Panel Drawer for browsing Hinges, Drawer Slides, and Cam Locks
 * and attaching them directly onto selected 3D cabinet parts with live viewport preview & BOM sync.
 */
@Composable
fun BoxScope.HardwareJoinerySideDrawer(
    isOpen: Boolean,
    selectedParts: List<WoodPart>,
    totalPartsCount: Int,
    attachments: List<PartHardwareAttachment>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    onSelectAllParts: () -> Unit,
    onAttachHardware: (spec: HardwareCatalogSpec, edge: HardwareAttachmentEdge, customQty: Int?) -> Unit,
    onUpdateAttachmentQty: (attachmentId: String, newQty: Int) -> Unit,
    onRemoveAttachment: (attachmentId: String) -> Unit,
    onClearSelectionAttachments: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AttachedHardwareCategory?>(null) }
    var selectedEdge by remember { mutableStateOf(HardwareAttachmentEdge.AUTO_SMART) }
    var useAutoQty by remember { mutableStateOf(true) }
    var manualQty by remember { mutableIntStateOf(2) }

    val selectedPartIds = remember(selectedParts) { selectedParts.mapTo(HashSet()) { it.id } }
    val primaryPart = selectedParts.firstOrNull()
    val suggestedCategory = remember(primaryPart) {
        HardwareJoineryCatalog.suggestedCategoryForPart(primaryPart)
    }

    val attachedOnSelection = remember(attachments, selectedPartIds) {
        if (selectedPartIds.isEmpty()) emptyList()
        else attachments.filter { it.partId in selectedPartIds }
    }
    val attachedCatalogIdsOnSelection = remember(attachedOnSelection) {
        attachedOnSelection.mapTo(HashSet()) { it.catalogItemId }
    }

    val filteredItems = remember(searchQuery, selectedCategory) {
        val base = HardwareJoineryCatalog.itemsForCategory(selectedCategory)
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter {
            it.name.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.specBadge.lowercase().contains(q)
        }
    }

    val partNameById = remember(selectedParts) {
        selectedParts.associate { it.id to it.name }
    }

    AnimatedVisibility(
        visible = isOpen,
        enter = slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .widthIn(min = 272.dp, max = 324.dp)
            .fillMaxWidth(0.80f)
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
                .testTag("hardware_catalog_side_drawer")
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
                                        Color(0xFF334155),
                                        Color(0xFFB45309)
                                    )
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.hardware_catalog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val targetLabel = when {
                            selectedParts.isEmpty() -> stringResource(R.string.hw_no_selection)
                            selectedParts.size == 1 -> stringResource(R.string.hw_attach_target, selectedParts.first().name)
                            else -> stringResource(R.string.hw_attach_count, selectedParts.size)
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
                            .testTag("hardware_catalog_close_btn")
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
                                text = stringResource(R.string.hw_no_selection),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onSelectAllParts,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 36.dp)
                                    .testTag("hw_select_all_btn")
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
                            text = stringResource(R.string.hardware_catalog_search_hint),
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
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("hardware_catalog_search")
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
                    val tabs: List<Pair<AttachedHardwareCategory?, Int>> = listOf(
                        null to R.string.hw_cat_all,
                        AttachedHardwareCategory.HANDLE to R.string.hw_cat_handles,
                        AttachedHardwareCategory.KNOB to R.string.hw_cat_knobs,
                        AttachedHardwareCategory.HINGE to R.string.hw_cat_hinges,
                        AttachedHardwareCategory.DRAWER_SLIDE to R.string.hw_cat_slides,
                        AttachedHardwareCategory.CAM_LOCK to R.string.hw_cat_cams
                    )
                    tabs.forEach { (cat, labelRes) ->
                        val isSuggested = cat != null && cat == suggestedCategory
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (isSuggested) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFD97706))
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .testTag("hw_cat_${cat?.name?.lowercase() ?: "all"}")
                        )
                    }
                }

                // Mount Edge + Qty Override Config Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.hw_mount_edge_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        val edgeOptions = listOf(
                            HardwareAttachmentEdge.AUTO_SMART to R.string.hw_edge_auto,
                            HardwareAttachmentEdge.LEFT_EDGE to R.string.hw_edge_left,
                            HardwareAttachmentEdge.RIGHT_EDGE to R.string.hw_edge_right,
                            HardwareAttachmentEdge.BOTH_SIDES to R.string.hw_edge_both,
                            HardwareAttachmentEdge.TOP_EDGE to R.string.hw_edge_top,
                            HardwareAttachmentEdge.BOTTOM_EDGE to R.string.hw_edge_bottom
                        )
                        edgeOptions.forEach { (edge, labelRes) ->
                            FilterChip(
                                selected = selectedEdge == edge,
                                onClick = { selectedEdge = edge },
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
                                    .height(30.dp)
                                    .testTag("hw_edge_${edge.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = useAutoQty,
                            onClick = { useAutoQty = !useAutoQty },
                            label = {
                                Text(
                                    text = stringResource(R.string.hw_qty_auto),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(30.dp)
                                .testTag("hw_qty_auto_chip")
                        )
                        if (!useAutoQty) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (manualQty > 1) manualQty-- },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "-", modifier = Modifier.size(15.dp))
                                    }
                                    Text(
                                        text = stringResource(R.string.hw_qty_label, manualQty),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { if (manualQty < 16) manualQty++ },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "+", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                // Catalog Grid
                if (filteredItems.isEmpty()) {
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
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.hw_empty_search),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isAttached = item.id in attachedCatalogIdsOnSelection
                            val isBestFit = item.category == suggestedCategory
                            val unitPrice = ratesMap[item.linkedRateId]?.rate?.takeIf { it > 0.0 } ?: item.defaultUnitRate
                            val previewQty = if (!useAutoQty) {
                                manualQty
                            } else if (primaryPart != null) {
                                HardwareJoineryCatalog.recommendedQuantity(item, primaryPart)
                            } else {
                                item.defaultQtyPerPart
                            }
                            HardwareCatalogCard(
                                item = item,
                                isAttached = isAttached,
                                isBestFit = isBestFit,
                                previewQty = previewQty,
                                unitRate = unitPrice,
                                currencySymbol = currencySymbol,
                                enabled = selectedParts.isNotEmpty(),
                                onClick = {
                                    onAttachHardware(
                                        item,
                                        selectedEdge,
                                        if (useAutoQty) null else manualQty
                                    )
                                }
                            )
                        }
                    }
                }

                // Bottom "Attached on Selection" list for quick adjust / detach
                if (attachedOnSelection.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.hw_attached_section_title, attachedOnSelection.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = onClearSelectionAttachments,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minHeight = 32.dp)
                                .height(32.dp)
                                .testTag("hw_clear_selection_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.hw_clear_selection),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 152.dp)
                    ) {
                        items(attachedOnSelection, key = { it.id }) { att ->
                            AttachedHardwareRow(
                                attachment = att,
                                hostPartName = if (selectedParts.size > 1) partNameById[att.partId] else null,
                                onQtyChange = { newQty -> onUpdateAttachmentQty(att.id, newQty) },
                                onRemove = { onRemoveAttachment(att.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareCatalogCard(
    item: HardwareCatalogSpec,
    isAttached: Boolean,
    isBestFit: Boolean,
    previewQty: Int,
    unitRate: Double?,
    currencySymbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isAttached) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(
            width = if (isAttached) 2.dp else 1.dp,
            color = when {
                isAttached -> MaterialTheme.colorScheme.primary
                isBestFit -> Color(0xFFD97706).copy(alpha = 0.75f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("hw_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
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
                    color = Color.Black.copy(alpha = 0.66f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = item.specBadge,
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
                } else if (isBestFit) {
                    Surface(
                        color = Color(0xFFD97706),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hw_recommended_badge),
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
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
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (unitRate != null && unitRate > 0.0) "$currencySymbol ${unitRate.roundToInt()}" else item.finishLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "+${previewQty}x ${stringResource(R.string.hw_attach_action)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachedHardwareRow(
    attachment: PartHardwareAttachment,
    hostPartName: String?,
    onQtyChange: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val edgeLabel = when (attachment.edge) {
        HardwareAttachmentEdge.AUTO_SMART -> "AUTO"
        HardwareAttachmentEdge.LEFT_EDGE -> "LEFT"
        HardwareAttachmentEdge.RIGHT_EDGE -> "RIGHT"
        HardwareAttachmentEdge.BOTH_SIDES -> "L+R"
        HardwareAttachmentEdge.TOP_EDGE -> "TOP"
        HardwareAttachmentEdge.BOTTOM_EDGE -> "BTM"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = edgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (hostPartName != null) {
                        Text(
                            text = hostPartName,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = { onQtyChange(attachment.quantity - 1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "-", modifier = Modifier.size(15.dp))
            }
            Text(
                text = "${attachment.quantity}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { onQtyChange(attachment.quantity + 1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "+", modifier = Modifier.size(15.dp))
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .testTag("hw_attached_remove_${attachment.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Custom technical CAD blueprint graphic rendered on Canvas for each hardware category.
 */
@Composable
internal fun HardwareSchematicCanvas(
    category: AttachedHardwareCategory,
    metalColor: Color,
    visualStyle: HardwareVisualStyle = HardwareVisualStyle.STANDARD,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(Color(0xFF17202E))) {
        val w = size.width
        val h = size.height
        val gridPaintColor = Color(0xFF283548)
        val step = 12.dp.toPx()
        var gx = step
        while (gx < w) {
            drawLine(gridPaintColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += step
        }
        var gy = step
        while (gy < h) {
            drawLine(gridPaintColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += step
        }

        val highlight = Color(
            red = (metalColor.red + 0.18f).coerceIn(0f, 1f),
            green = (metalColor.green + 0.18f).coerceIn(0f, 1f),
            blue = (metalColor.blue + 0.18f).coerceIn(0f, 1f),
            alpha = 1f
        )
        val shadow = Color(
            red = (metalColor.red * 0.6f).coerceIn(0f, 1f),
            green = (metalColor.green * 0.6f).coerceIn(0f, 1f),
            blue = (metalColor.blue * 0.6f).coerceIn(0f, 1f),
            alpha = 1f
        )

        when (category) {
            AttachedHardwareCategory.HINGE -> {
                val cy = h * 0.5f
                val cupCenter = Offset(w * 0.30f, cy)
                val cupR = h * 0.27f
                // 35mm Cup
                drawCircle(color = metalColor, radius = cupR, center = cupCenter)
                drawCircle(color = shadow, radius = cupR * 0.68f, center = cupCenter, style = Stroke(width = 2.5f))
                // Cup flange screw ears
                drawCircle(color = highlight, radius = 3.2f, center = Offset(w * 0.25f, cy - cupR * 0.92f))
                drawCircle(color = highlight, radius = 3.2f, center = Offset(w * 0.25f, cy + cupR * 0.92f))
                // Articulated Hinge Arm
                drawRoundRect(
                    color = metalColor,
                    topLeft = Offset(w * 0.34f, cy - h * 0.11f),
                    size = Size(w * 0.42f, h * 0.22f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Cruciform Mounting Plate
                drawRoundRect(
                    color = highlight,
                    topLeft = Offset(w * 0.70f, cy - h * 0.32f),
                    size = Size(w * 0.14f, h * 0.64f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCircle(color = Color(0xFF17202E), radius = 2.8f, center = Offset(w * 0.77f, cy - h * 0.19f))
                drawCircle(color = Color(0xFF17202E), radius = 2.8f, center = Offset(w * 0.77f, cy + h * 0.19f))
            }

            AttachedHardwareCategory.DRAWER_SLIDE -> {
                val cy = h * 0.5f
                // Outer cabinet rail
                drawRoundRect(
                    color = shadow,
                    topLeft = Offset(w * 0.10f, cy - h * 0.20f),
                    size = Size(w * 0.62f, h * 0.40f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Inner telescopic runner extended
                drawRoundRect(
                    color = metalColor,
                    topLeft = Offset(w * 0.28f, cy - h * 0.11f),
                    size = Size(w * 0.62f, h * 0.22f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Ball bearings along channel
                for (i in 0..4) {
                    val bx = w * (0.34f + i * 0.11f)
                    drawCircle(color = highlight, radius = 3.0f, center = Offset(bx, cy))
                }
                // Mounting slots
                drawLine(
                    color = Color(0xFF17202E),
                    start = Offset(w * 0.16f, cy - h * 0.08f),
                    end = Offset(w * 0.24f, cy - h * 0.08f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF17202E),
                    start = Offset(w * 0.16f, cy + h * 0.08f),
                    end = Offset(w * 0.24f, cy + h * 0.08f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            AttachedHardwareCategory.CAM_LOCK -> {
                val cy = h * 0.5f
                val camCenter = Offset(w * 0.34f, cy)
                val camR = h * 0.28f
                // Cam lock housing drum
                drawCircle(color = metalColor, radius = camR, center = camCenter)
                drawCircle(color = highlight, radius = camR, center = camCenter, style = Stroke(width = 2f))
                // Cross screwdriver slot inside cam
                drawLine(
                    color = Color(0xFF17202E),
                    start = Offset(camCenter.x - camR * 0.45f, camCenter.y),
                    end = Offset(camCenter.x + camR * 0.45f, camCenter.y),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF17202E),
                    start = Offset(camCenter.x, camCenter.y - camR * 0.45f),
                    end = Offset(camCenter.x, camCenter.y + camR * 0.45f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
                // Connecting Minifix steel dowel shaft
                drawLine(
                    color = highlight,
                    start = Offset(camCenter.x + camR * 0.85f, cy),
                    end = Offset(w * 0.84f, cy),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                // Threaded sleeve / collar
                drawRoundRect(
                    color = shadow,
                    topLeft = Offset(w * 0.68f, cy - h * 0.12f),
                    size = Size(w * 0.18f, h * 0.24f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Joint seam dashed line
                drawLine(
                    color = Color(0xFFD97706),
                    start = Offset(w * 0.60f, h * 0.14f),
                    end = Offset(w * 0.60f, h * 0.86f),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                )
            }

            AttachedHardwareCategory.HANDLE -> {
                val cy = h * 0.50f
                val cx = w * 0.50f
                when (visualStyle) {
                    HardwareVisualStyle.BOW_PULL -> {
                        val archPath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * 0.18f, cy + h * 0.14f)
                            lineTo(w * 0.22f, cy - h * 0.10f)
                            quadraticTo(cx, cy - h * 0.30f, w * 0.78f, cy - h * 0.10f)
                            lineTo(w * 0.82f, cy + h * 0.14f)
                        }
                        drawPath(
                            path = archPath,
                            color = shadow,
                            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = archPath,
                            color = metalColor,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = highlight, radius = 3.2f, center = Offset(w * 0.20f, cy + h * 0.16f))
                        drawCircle(color = highlight, radius = 3.2f, center = Offset(w * 0.80f, cy + h * 0.16f))
                    }
                    HardwareVisualStyle.EDGE_PULL -> {
                        // Top lip profile mounting on panel edge
                        drawLine(
                            color = Color(0xFFD97706),
                            start = Offset(w * 0.10f, h * 0.34f),
                            end = Offset(w * 0.90f, h * 0.34f),
                            strokeWidth = 1.6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                        )
                        drawRoundRect(
                            color = shadow,
                            topLeft = Offset(w * 0.16f, h * 0.30f),
                            size = Size(w * 0.68f, h * 0.18f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = metalColor,
                            topLeft = Offset(w * 0.16f, h * 0.44f),
                            size = Size(w * 0.68f, h * 0.24f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawLine(
                            color = highlight,
                            start = Offset(w * 0.20f, h * 0.56f),
                            end = Offset(w * 0.80f, h * 0.56f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                    HardwareVisualStyle.CUP_PULL -> {
                        // Antique half-moon shell cup pull
                        drawArc(
                            color = shadow,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(w * 0.20f, h * 0.24f),
                            size = Size(w * 0.60f, h * 0.72f)
                        )
                        drawArc(
                            color = metalColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(w * 0.23f, h * 0.28f),
                            size = Size(w * 0.54f, h * 0.62f)
                        )
                        drawCircle(color = highlight, radius = 2.6f, center = Offset(w * 0.27f, h * 0.56f))
                        drawCircle(color = highlight, radius = 2.6f, center = Offset(w * 0.73f, h * 0.56f))
                    }
                    else -> {
                        // Modern tubular Bar Pull with 2 standoff legs
                        drawRoundRect(
                            color = shadow,
                            topLeft = Offset(w * 0.24f, cy - h * 0.02f),
                            size = Size(w * 0.08f, h * 0.28f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                        drawRoundRect(
                            color = shadow,
                            topLeft = Offset(w * 0.68f, cy - h * 0.02f),
                            size = Size(w * 0.08f, h * 0.28f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                        drawRoundRect(
                            color = metalColor,
                            topLeft = Offset(w * 0.12f, cy - h * 0.17f),
                            size = Size(w * 0.76f, h * 0.19f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawLine(
                            color = highlight,
                            start = Offset(w * 0.16f, cy - h * 0.11f),
                            end = Offset(w * 0.84f, cy - h * 0.11f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFD97706),
                            start = Offset(w * 0.12f, cy + h * 0.26f),
                            end = Offset(w * 0.88f, cy + h * 0.26f),
                            strokeWidth = 1.4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                        )
                    }
                }
            }

            AttachedHardwareCategory.KNOB -> {
                val cy = h * 0.50f
                val cx = w * 0.50f
                when (visualStyle) {
                    HardwareVisualStyle.T_KNOB -> {
                        drawRoundRect(
                            color = shadow,
                            topLeft = Offset(cx - w * 0.055f, cy - h * 0.04f),
                            size = Size(w * 0.11f, h * 0.30f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = metalColor,
                            topLeft = Offset(cx - w * 0.26f, cy - h * 0.22f),
                            size = Size(w * 0.52f, h * 0.22f),
                            cornerRadius = CornerRadius(5f, 5f)
                        )
                        drawLine(
                            color = highlight,
                            start = Offset(cx - w * 0.22f, cy - h * 0.14f),
                            end = Offset(cx + w * 0.22f, cy - h * 0.14f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                    HardwareVisualStyle.SQUARE_KNOB -> {
                        val side = h * 0.50f
                        drawRoundRect(
                            color = shadow,
                            topLeft = Offset(cx - side * 0.54f, cy - side * 0.44f),
                            size = Size(side * 1.08f, side * 1.08f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = metalColor,
                            topLeft = Offset(cx - side * 0.46f, cy - side * 0.52f),
                            size = Size(side * 0.92f, side * 0.92f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = highlight,
                            topLeft = Offset(cx - side * 0.30f, cy - side * 0.36f),
                            size = Size(side * 0.60f, side * 0.60f),
                            cornerRadius = CornerRadius(2f, 2f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                    HardwareVisualStyle.RING_KNOB -> {
                        drawCircle(color = shadow, radius = h * 0.18f, center = Offset(cx, cy - h * 0.16f))
                        drawCircle(color = metalColor, radius = h * 0.14f, center = Offset(cx, cy - h * 0.16f))
                        drawCircle(
                            color = shadow,
                            radius = h * 0.24f,
                            center = Offset(cx, cy + h * 0.10f),
                            style = Stroke(width = 6.dp.toPx())
                        )
                        drawCircle(
                            color = metalColor,
                            radius = h * 0.24f,
                            center = Offset(cx, cy + h * 0.10f),
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                        drawCircle(color = highlight, radius = 3f, center = Offset(cx, cy - h * 0.16f))
                    }
                    else -> {
                        // Classic round mushroom pedestal knob
                        val r = h * 0.30f
                        drawCircle(color = shadow, radius = r * 1.05f, center = Offset(cx, cy + 2f))
                        drawCircle(color = metalColor, radius = r, center = Offset(cx, cy))
                        drawCircle(color = highlight, radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(width = 2f))
                        drawCircle(color = highlight.copy(alpha = 0.65f), radius = r * 0.26f, center = Offset(cx - r * 0.28f, cy - r * 0.28f))
                    }
                }
            }
        }
    }
}
