package com.bilal.woodworks.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.db.QuotationEntity
import com.bilal.woodworks.domain.model.ProductType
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
    modifier: Modifier = Modifier
) {
    val activeOrdersCount = orders.count { it.status != OrderStatus.DELIVERED }
    val pendingQuotesCount = quotations.size
    val upcomingDeliveries = orders
        .filter { it.deliveryDateMillis != null && it.status != OrderStatus.DELIVERED }
        .sortedBy { it.deliveryDateMillis }
    var pendingDeleteDesign by remember { mutableStateOf<DesignEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Workshop Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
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
                                        Color(0x331B130D),
                                        Color(0xCC1B130D)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF7EDE0),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE8A33D)
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onStartNewDesign,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE8A33D),
                                    contentColor = Color(0xFF231508)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_start_new_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.home_start_new),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onOpenScratchStudio,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF3E2723),
                                    contentColor = Color(0xFFF7EDE0)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_scratch_studio_button")
                            ) {
                                Icon(Icons.Default.DesignServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.scratch_studio_btn),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenPhotoDesign,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xCC2C1E14),
                                    contentColor = Color(0xFFF7EDE0)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_photo_ai_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.home_photo_ai_short),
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

        // Quick Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.home_stat_designs),
                    value = designs.size.toString(),
                    icon = Icons.Default.ViewInAr,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.home_stat_orders),
                    value = activeOrdersCount.toString(),
                    icon = Icons.Default.Assignment,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenClients() }
                )
                StatCard(
                    title = stringResource(R.string.home_stat_quotes),
                    value = pendingQuotesCount.toString(),
                    icon = Icons.Default.Description,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenSettings() }
                )
            }
        }

        // Recent Designs Header
        item {
            Text(
                text = stringResource(R.string.home_recent_designs),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (designs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Carpenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.home_empty_designs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(designs, key = { it.id }) { design ->
                DesignRowCard(
                    design = design,
                    onClick = { onOpenDesign(design.id) },
                    onDelete = { pendingDeleteDesign = design }
                )
            }
        }

        // Upcoming Deliveries
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_upcoming_deliveries),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (upcomingDeliveries.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_empty_deliveries),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(upcomingDeliveries.take(5), key = { it.id }) { order ->
                val dateStr = order.deliveryDateMillis?.let {
                    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it))
                } ?: ""
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenClients() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(order.title, style = MaterialTheme.typography.titleMedium)
                            Text(dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AssistChip(onClick = onOpenClients, label = { Text(order.status.name) })
                    }
                }
            }
        }
    }

    pendingDeleteDesign?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDesign = null },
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
private fun StatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DesignRowCard(
    design: DesignEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("design_card_${design.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (design.productType) {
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
                    },
                    contentDescription = typeLabel,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(design.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$typeLabel  •  Rev ${design.revisionNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
            }
        }
    }
}
