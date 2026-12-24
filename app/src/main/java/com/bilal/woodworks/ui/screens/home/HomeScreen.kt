package com.bilal.woodworks.ui.screens.home

import com.bilal.woodworks.ui.components.ExpressiveMorphButton
import com.bilal.woodworks.ui.components.ExpressiveMotion

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.db.QuotationEntity
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.ui.components.renderDesignPreviewBitmap
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    quotations: List<QuotationEntity>,
    onStartNewDesign: () -> Unit,
    onOpenScratchStudio: () -> Unit,
    onOpenPhotoDesign: () -> Unit,
    onOpenDesign: (String) -> Unit,
    onDeleteDesign: (String) -> Unit,
    onOpenClients: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    ratesMap: Map<String, MaterialRateInfo> = emptyMap(),
    onRenameDesign: (String, String) -> Unit = { _, _ -> },
    onOpenPendingQuotes: () -> Unit = {}
) {
    val activeOrdersCount = orders.count { it.status != OrderStatus.DELIVERED }
    val pendingQuotesCount = quotations.size
    val upcomingDeliveries = orders
        .filter { it.deliveryDateMillis != null && it.status != OrderStatus.DELIVERED }
        .sortedBy { it.deliveryDateMillis }
    var pendingDeleteDesign by remember { mutableStateOf<DesignEntity?>(null) }
    var pendingRenameDesign by remember { mutableStateOf<DesignEntity?>(null) }

    val glass = LocalGlassStyle.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Expressive Editorial Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Carpenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.home_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(50.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(18.dp),
                            variant = GlassVariant.OVERLAY,
                            borderWidth = 1.dp
                        )
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Bold Hero Workshop Card (clean image backdrop + action cluster only)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0x40F7EDE0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Box(modifier = Modifier.heightIn(min = 196.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_woodcraft_banner_1796266783736),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x1F1A120B),
                                        Color(0x661A120B),
                                        Color(0xE0140D08)
                                    )
                                )
                            )
                    )

                    // Bottom Action Cluster: 1 Full-Width Primary CTA + 2 Paired Tonal Tiles
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveMorphButton(
                            onClick = onStartNewDesign,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE8A33D),
                                contentColor = Color(0xFF241504)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("home_start_new_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.home_start_new),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroActionTile(
                                label = stringResource(R.string.scratch_studio_btn),
                                icon = Icons.Default.DesignServices,
                                containerColor = Color(0xD92B1E14),
                                iconTint = Color(0xFFE8A33D),
                                borderColor = Color(0x55F7EDE0),
                                onClick = onOpenScratchStudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_scratch_studio_button")
                            )
                            HeroActionTile(
                                label = stringResource(R.string.home_photo_ai_short),
                                icon = Icons.Default.AutoAwesome,
                                containerColor = Color(0xD9241B14),
                                iconTint = Color(0xFFF6C677),
                                borderColor = Color(0x4DF7EDE0),
                                onClick = onOpenPhotoDesign,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_photo_ai_button")
                            )
                        }
                    }
                }
            }
        }

        // Expressive Bento KPI Row (color-blocked featured tile + frosted companions)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoStatCard(
                    title = stringResource(R.string.home_stat_designs),
                    value = designs.size.toString(),
                    icon = Icons.Default.DashboardCustomize,
                    featured = true,
                    modifier = Modifier.weight(1.1f)
                )
                BentoStatCard(
                    title = stringResource(R.string.home_stat_orders),
                    value = activeOrdersCount.toString(),
                    icon = Icons.Default.ReceiptLong,
                    featured = false,
                    onClick = onOpenClients,
                    modifier = Modifier.weight(1f)
                )
                BentoStatCard(
                    title = stringResource(R.string.home_stat_quotes),
                    value = pendingQuotesCount.toString(),
                    icon = Icons.Default.RequestQuote,
                    featured = false,
                    onClick = onOpenPendingQuotes,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_pending_quotes_card")
                )
            }
        }

        // Recent Designs Header + Full-Bleed Horizontal Carousel
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_recent_designs),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (designs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "${designs.size} saved",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (designs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(24.dp),
                            variant = GlassVariant.CARD,
                            borderWidth = 1.dp
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                Icons.Default.Carpenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.home_empty_designs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    items(designs, key = { it.id }) { design ->
                        DesignPreviewCard(
                            design = design,
                            ratesMap = ratesMap,
                            onClick = { onOpenDesign(design.id) },
                            onRename = { pendingRenameDesign = design },
                            onDelete = { pendingDeleteDesign = design }
                        )
                    }
                }
            }
        }

        // Upcoming Deliveries
        item {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_upcoming_deliveries),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (upcomingDeliveries.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onOpenClients,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (upcomingDeliveries.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_empty_deliveries),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(upcomingDeliveries.take(5), key = { it.id }) { order ->
                val dateStr = order.deliveryDateMillis?.let {
                    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it))
                } ?: ""
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(22.dp),
                            variant = GlassVariant.CARD,
                            borderWidth = 1.dp
                        )
                        .clickable { onOpenClients() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                        ) {
                            Icon(
                                Icons.Default.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                order.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                dateStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = order.status.name.replace('_', ' '),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingRenameDesign?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { pendingRenameDesign = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = glass.dialogColor,
            title = { Text(stringResource(R.string.rename_design_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.rename_design_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_design_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newName.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameDesign(target.id, trimmed)
                        }
                        pendingRenameDesign = null
                    },
                    enabled = newName.trim().isNotEmpty(),
                    modifier = Modifier.testTag("rename_design_confirm_btn")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenameDesign = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    pendingDeleteDesign?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDesign = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = glass.dialogColor,
            title = { Text(stringResource(R.string.delete_design_title)) },
            text = { Text(stringResource(R.string.delete_design_message, target.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDesign(target.id)
                        pendingDeleteDesign = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDesign = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun HeroActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 13.dp else 20.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "hero_tile_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "hero_tile_scale"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFBF3E8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    featured: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)
    val baseModifier = if (featured) {
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    )
                )
            )
    } else {
        modifier.glassSurface(
            shape = shape,
            variant = GlassVariant.CARD,
            borderWidth = 1.dp
        )
    }
    val clickModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(modifier = clickModifier.heightIn(min = 108.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (featured) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (featured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (featured) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (featured) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DesignPreviewCard(
    design: DesignEntity,
    ratesMap: Map<String, MaterialRateInfo>,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val typeLabel = when (design.productType) {
        ProductType.ALMARI -> stringResource(R.string.product_almari)
        ProductType.TABLE -> stringResource(R.string.product_table)
        ProductType.DOOR_CHOWKHAT -> stringResource(R.string.product_door)
        ProductType.CHAIR -> stringResource(R.string.product_chair)
        ProductType.STOOL -> stringResource(R.string.product_stool)
        ProductType.BED -> stringResource(R.string.product_bed)
        ProductType.WINDOW_FRAME -> stringResource(R.string.product_window)
        ProductType.KITCHEN_CABINET -> stringResource(R.string.product_kitchen)
        ProductType.SHELF_RACK -> stringResource(R.string.product_rack)
        ProductType.CUSTOM -> stringResource(R.string.product_free_design)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val previewBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        design.previewImagePath,
        design.updatedAt,
        design.designJson,
        isDark,
        ratesMap
    ) {
        value = withContext(Dispatchers.Default) {
            // 1. Prefer real 3D Filament snapshot if it is up-to-date with the latest edit
            val path = design.previewImagePath
            if (path != null) {
                val f = File(path)
                if (f.exists() && f.length() > 0L && f.lastModified() >= design.updatedAt - 2000L) {
                    BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()?.let { return@withContext it }
                }
            }
            // 2. Otherwise render an occlusion-correct Z-buffered 3D preview from actual parts & colors
            renderDesignPreviewBitmap(
                designJson = design.designJson,
                ratesMap = ratesMap,
                widthPx = 400,
                heightPx = 296,
                isDark = isDark
            )?.asImageBitmap()
        }
    }

    val iconVector = when (design.productType) {
        ProductType.ALMARI -> Icons.Default.DoorSliding
        ProductType.TABLE -> Icons.Default.TableRestaurant
        ProductType.DOOR_CHOWKHAT -> Icons.Default.MeetingRoom
        ProductType.CHAIR -> Icons.Default.Chair
        ProductType.STOOL -> Icons.Default.EventSeat
        ProductType.BED -> Icons.Default.Bed
        ProductType.WINDOW_FRAME -> Icons.Default.Window
        ProductType.KITCHEN_CABINET -> Icons.Default.Kitchen
        ProductType.SHELF_RACK -> Icons.Default.ViewModule
        ProductType.CUSTOM -> Icons.Default.DesignServices
    }

    val glass = LocalGlassStyle.current
    Box(
        modifier = Modifier
            .width(178.dp)
            .glassSurface(
                shape = RoundedCornerShape(24.dp),
                variant = GlassVariant.CARD,
                borderWidth = 1.dp
            )
            .clickable(onClick = onClick)
            .testTag("design_card_${design.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!,
                        contentDescription = design.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = typeLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC16110C),
                    border = BorderStroke(1.dp, Color(0x40F7EDE0)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "R${design.revisionNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF1E9DF),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = design.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("design_menu_${design.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.menu_more_actions),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = glass.dropdownColor
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_rename)) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            },
                            modifier = Modifier.testTag("design_rename_${design.id}")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                            modifier = Modifier.testTag("design_delete_${design.id}")
                        )
                    }
                }
            }
        }
    }
}
