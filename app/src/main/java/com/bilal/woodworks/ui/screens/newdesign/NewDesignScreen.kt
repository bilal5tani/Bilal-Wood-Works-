package com.bilal.woodworks.ui.screens.newdesign

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.domain.model.CustomStarterMode
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.ExpressiveMorphButton
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.theme.LocalGlassStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewDesignScreen(
    defaultUnit: UnitSystem,
    clients: List<ClientEntity>,
    orders: List<OrderEntity>,
    preselectedOrderId: String?,
    onCreateDesign: (
        productType: ProductType,
        title: String,
        widthMm: Double,
        heightMm: Double,
        depthMm: Double,
        thicknessMm: Double,
        orderId: String?,
        customStarterMode: CustomStarterMode
    ) -> Unit,
    onOpenPhotoDesign: (String?) -> Unit,
    customTemplateCounts: Map<ProductType, Int> = emptyMap(),
    onOpenProductTemplates: ((ProductType, String?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedType by remember { mutableStateOf(ProductType.ALMARI) }
    var customStarterMode by remember { mutableStateOf(CustomStarterMode.BOX_FRAME) }
    var unitSystem by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    var title by remember { mutableStateOf("3-Door Almari") }

    var widthMm by remember { mutableDoubleStateOf(1828.8) }
    var heightMm by remember { mutableDoubleStateOf(2133.6) }
    var depthMm by remember { mutableDoubleStateOf(609.6) }
    var thicknessMm by remember { mutableDoubleStateOf(19.0) }
    var selectedOrderId by remember { mutableStateOf(preselectedOrderId) }
    var orderMenuExpanded by remember { mutableStateOf(false) }
    val glass = LocalGlassStyle.current

    fun applyTemplateDefaults(type: ProductType) {
        if (onOpenProductTemplates != null) {
            onOpenProductTemplates(type, selectedOrderId)
            return
        }
        selectedType = type
        when (type) {
            ProductType.ALMARI -> {
                title = "3-Door Almari"
                widthMm = 1828.8; heightMm = 2133.6; depthMm = 609.6; thicknessMm = 19.0
            }
            ProductType.TABLE -> {
                title = "Custom Wood Table"
                widthMm = 1524.0; heightMm = 762.0; depthMm = 914.4; thicknessMm = 25.4
            }
            ProductType.DOOR_CHOWKHAT -> {
                title = "Door with Chowkhat"
                widthMm = 1066.8; heightMm = 2133.6; depthMm = 127.0; thicknessMm = 38.1
            }
            ProductType.CHAIR -> {
                title = "Dining / Study Chair"
                widthMm = 457.2; heightMm = 914.4; depthMm = 457.2; thicknessMm = 25.4
            }
            ProductType.STOOL -> {
                title = "Workshop / Bar Stool"
                widthMm = 381.0; heightMm = 609.6; depthMm = 381.0; thicknessMm = 25.4
            }
            ProductType.BED -> {
                title = "King Size Bed"
                widthMm = 1828.8; heightMm = 1066.8; depthMm = 2032.0; thicknessMm = 25.4
            }
            ProductType.WINDOW_FRAME -> {
                title = "Window with Chowkhat"
                widthMm = 1524.0; heightMm = 1219.2; depthMm = 101.6; thicknessMm = 31.75
            }
            ProductType.KITCHEN_CABINET -> {
                title = "Base Kitchen Cabinet"
                widthMm = 2438.4; heightMm = 863.6; depthMm = 609.6; thicknessMm = 19.0
            }
            ProductType.SHELF_RACK -> {
                title = "Multi-Tier Shelf Rack"
                widthMm = 1219.2; heightMm = 1828.8; depthMm = 355.6; thicknessMm = 19.0
            }
            ProductType.CUSTOM -> {
                title = "Custom Woodwork"
                widthMm = 1219.2; heightMm = 1828.8; depthMm = 457.2; thicknessMm = 19.0
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.new_design_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "11",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        fun badgeFor(type: ProductType): String? {
            val c = customTemplateCounts[type] ?: 0
            return if (c > 0) "$c Custom" else null
        }

        // Phase 1 & Phase 2 Active Templates
        ProductTemplateCard(
            title = stringResource(R.string.product_almari),
            desc = stringResource(R.string.product_almari_desc),
            icon = Icons.Default.DoorSliding,
            selected = selectedType == ProductType.ALMARI,
            badge = badgeFor(ProductType.ALMARI),
            onClick = { applyTemplateDefaults(ProductType.ALMARI) },
            testTag = "template_almari"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_table),
            desc = stringResource(R.string.product_table_desc),
            icon = Icons.Default.TableRestaurant,
            selected = selectedType == ProductType.TABLE,
            badge = badgeFor(ProductType.TABLE),
            onClick = { applyTemplateDefaults(ProductType.TABLE) },
            testTag = "template_table"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_door),
            desc = stringResource(R.string.product_door_desc),
            icon = Icons.Default.MeetingRoom,
            selected = selectedType == ProductType.DOOR_CHOWKHAT,
            badge = badgeFor(ProductType.DOOR_CHOWKHAT),
            onClick = { applyTemplateDefaults(ProductType.DOOR_CHOWKHAT) },
            testTag = "template_door"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_chair),
            desc = stringResource(R.string.product_chair_desc),
            icon = Icons.Default.Chair,
            selected = selectedType == ProductType.CHAIR,
            badge = badgeFor(ProductType.CHAIR),
            onClick = { applyTemplateDefaults(ProductType.CHAIR) },
            testTag = "template_chair"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_stool),
            desc = stringResource(R.string.product_stool_desc),
            icon = Icons.Default.EventSeat,
            selected = selectedType == ProductType.STOOL,
            badge = badgeFor(ProductType.STOOL),
            onClick = { applyTemplateDefaults(ProductType.STOOL) },
            testTag = "template_stool"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_bed),
            desc = stringResource(R.string.product_bed_desc),
            icon = Icons.Default.Bed,
            selected = selectedType == ProductType.BED,
            badge = badgeFor(ProductType.BED),
            onClick = { applyTemplateDefaults(ProductType.BED) },
            testTag = "template_bed"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_window),
            desc = stringResource(R.string.product_window_desc),
            icon = Icons.Default.Window,
            selected = selectedType == ProductType.WINDOW_FRAME,
            badge = badgeFor(ProductType.WINDOW_FRAME),
            onClick = { applyTemplateDefaults(ProductType.WINDOW_FRAME) },
            testTag = "template_window"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_kitchen),
            desc = stringResource(R.string.product_kitchen_desc),
            icon = Icons.Default.Kitchen,
            selected = selectedType == ProductType.KITCHEN_CABINET,
            badge = badgeFor(ProductType.KITCHEN_CABINET),
            onClick = { applyTemplateDefaults(ProductType.KITCHEN_CABINET) },
            testTag = "template_kitchen"
        )
        ProductTemplateCard(
            title = stringResource(R.string.product_rack),
            desc = stringResource(R.string.product_rack_desc),
            icon = Icons.Default.ViewModule,
            selected = selectedType == ProductType.SHELF_RACK,
            badge = badgeFor(ProductType.SHELF_RACK),
            onClick = { applyTemplateDefaults(ProductType.SHELF_RACK) },
            testTag = "template_rack"
        )

        // Phase 3 Active: Free Design Editor
        val freeTitle = stringResource(R.string.product_free_design)
        val photoTitle = stringResource(R.string.product_photo_design)
        ProductTemplateCard(
            title = freeTitle,
            desc = stringResource(R.string.product_free_design_desc),
            icon = Icons.Default.DesignServices,
            selected = selectedType == ProductType.CUSTOM,
            badge = badgeFor(ProductType.CUSTOM),
            onClick = { applyTemplateDefaults(ProductType.CUSTOM) },
            testTag = "template_free_design"
        )
        // Phase 4 Active: Photo to Design (AI)
        ProductTemplateCard(
            title = photoTitle,
            desc = stringResource(R.string.product_photo_design_desc),
            icon = Icons.Default.PhotoCamera,
            selected = false,
            badge = stringResource(R.string.ai_badge),
            onClick = { onOpenPhotoDesign(selectedOrderId) },
            testTag = "template_photo_design"
        )

        HorizontalDivider()

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.design_name_label)) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = glass.cardColor,
                unfocusedContainerColor = glass.subtleColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_design_title_input")
        )

        // Optional Client / Order Picker
        if (orders.isNotEmpty()) {
            Box {
                val linkedOrder = orders.firstOrNull { it.id == selectedOrderId }
                val linkedClient = clients.firstOrNull { it.id == linkedOrder?.clientId }
                OutlinedButton(
                    onClick = { orderMenuExpanded = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        linkedOrder?.let { "${linkedClient?.name ?: ""} — ${it.title}" }
                            ?: stringResource(R.string.select_client_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DropdownMenu(
                    expanded = orderMenuExpanded,
                    onDismissRequest = { orderMenuExpanded = false },
                    containerColor = glass.dropdownColor
                ) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            selectedOrderId = null
                            orderMenuExpanded = false
                        }
                    )
                    orders.forEach { order ->
                        val cName = clients.firstOrNull { it.id == order.clientId }?.name ?: ""
                        DropdownMenuItem(
                            text = { Text("$cName — ${order.title}") },
                            onClick = {
                                selectedOrderId = order.id
                                orderMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Inline Units row matching Board 01 ("Units [ft | in | mm | cm]")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Units",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            UnitSelectorRow(
                selectedUnit = unitSystem,
                onSelectUnit = { unitSystem = it },
                compactPills = true,
                modifier = Modifier.weight(1f)
            )
        }

        UnitDimensionInput(
            label = stringResource(R.string.dim_width),
            valueMm = widthMm,
            unitSystem = unitSystem,
            onValueMmChange = { widthMm = it },
            testTagPrefix = "new_width"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_height),
            valueMm = heightMm,
            unitSystem = unitSystem,
            onValueMmChange = { heightMm = it },
            testTagPrefix = "new_height"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_depth),
            valueMm = depthMm,
            unitSystem = unitSystem,
            onValueMmChange = { depthMm = it },
            testTagPrefix = "new_depth"
        )
        UnitDimensionInput(
            label = stringResource(R.string.dim_thickness),
            valueMm = thicknessMm,
            unitSystem = unitSystem,
            onValueMmChange = { thicknessMm = it },
            testTagPrefix = "new_thickness"
        )

        if (selectedType == ProductType.CUSTOM) {
            Text(
                text = stringResource(R.string.free_design_starter_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomStarterMode.entries.forEach { mode ->
                    val label = when (mode) {
                        CustomStarterMode.BOX_FRAME -> stringResource(R.string.free_starter_box)
                        CustomStarterMode.WORKBENCH -> stringResource(R.string.free_starter_workbench)
                        CustomStarterMode.BLANK -> stringResource(R.string.free_starter_blank)
                    }
                    FilterChip(
                        selected = customStarterMode == mode,
                        onClick = {
                            customStarterMode = mode
                            if (mode == CustomStarterMode.WORKBENCH && heightMm > 1000.0) {
                                heightMm = 762.0
                                depthMm = 609.6
                                thicknessMm = 25.4
                            }
                        },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("starter_${mode.name.lowercase()}")
                    )
                }
            }
        }

        ExpressiveMorphButton(
            onClick = {
                onCreateDesign(
                    selectedType,
                    title.ifBlank { selectedType.name },
                    widthMm,
                    heightMm,
                    depthMm,
                    thicknessMm,
                    selectedOrderId,
                    customStarterMode
                )
            },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .testTag("create_design_button")
        ) {
            Icon(Icons.Default.ViewInAr, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.create_and_open_3d),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProductTemplateCard(
    title: String,
    desc: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalGlassStyle.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (glass.enabled) 0.85f else 1f) else glass.cardColor
        ),
        border = if (selected) {
            glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.5.dp)
        } else {
            glass.borderStroke(1.dp)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    )
            ) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                    border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
