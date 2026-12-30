package com.bilal.woodworks.ui.screens.home

import com.bilal.woodworks.ui.components.ExpressiveMorphButton
import com.bilal.woodworks.ui.components.ExpressiveMotion

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import kotlin.math.absoluteValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    quotations: List<QuotationEntity>,
    onStartNewDesign: () -> Unit = {},
    onOpenScratchStudio: () -> Unit = {},
    onOpenPhotoDesign: () -> Unit = {},
    onOpenDesign: (String) -> Unit,
    onDeleteDesign: (String) -> Unit,
    onOpenClients: () -> Unit,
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
            }
        }

        // Clean Editorial Workshop Banner (start actions moved to New tab)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0x40F7EDE0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Box(modifier = Modifier.height(148.dp)) {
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
                                        Color(0x141A120B),
                                        Color(0x441A120B),
                                        Color(0xCC140D08)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_banner_caption),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFBF3E8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_banner_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE8D8C3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                RecentDesignsCarousel(
                    designs = designs,
                    ratesMap = ratesMap,
                    onOpenDesign = onOpenDesign,
                    onRenameDesign = { pendingRenameDesign = it },
                    onDeleteDesign = { pendingDeleteDesign = it }
                )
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
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.rename_design_title))
            },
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
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.delete_design_title))
            },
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
private fun RecentDesignsCarousel(
    designs: List<DesignEntity>,
    ratesMap: Map<String, MaterialRateInfo>,
    onOpenDesign: (String) -> Unit,
    onRenameDesign: (DesignEntity) -> Unit,
    onDeleteDesign: (DesignEntity) -> Unit
) {
    if (designs.size == 1) {
        val design = designs.first()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            DesignPreviewCard(
                design = design,
                ratesMap = ratesMap,
                onClick = { onOpenDesign(design.id) },
                onRename = { onRenameDesign(design) },
                onDelete = { onDeleteDesign(design) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { designs.size })
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 12.dp,
            key = { index -> designs[index].id },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recent_designs_carousel")
        ) { page ->
            val design = designs[page]
            val pageOffset = (
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            ).absoluteValue.coerceIn(0f, 1f)
            val cardScale = 0.93f + 0.07f * (1f - pageOffset)
            val cardAlpha = 0.78f + 0.22f * (1f - pageOffset)

            DesignPreviewCard(
                design = design,
                ratesMap = ratesMap,
                onClick = { onOpenDesign(design.id) },
                onRename = { onRenameDesign(design) },
                onDelete = { onDeleteDesign(design) },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
            )
        }

        if (designs.size <= 7) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("recent_designs_carousel_dots")
            ) {
                repeat(designs.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 7.dp,
                        label = "carousel_dot_width"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        },
                        label = "carousel_dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.testTag("recent_designs_carousel_counter")
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${designs.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DesignPreviewCard(
    design: DesignEntity,
    ratesMap: Map<String, MaterialRateInfo>,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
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
                widthPx = 640,
                heightPx = 380,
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
        modifier = modifier
            .glassSurface(
                shape = RoundedCornerShape(26.dp),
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
                    .height(184.dp)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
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
                        .padding(12.dp)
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
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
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
                        shape = RoundedCornerShape(20.dp),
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
