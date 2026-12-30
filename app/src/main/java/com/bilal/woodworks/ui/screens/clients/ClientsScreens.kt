package com.bilal.woodworks.ui.screens.clients

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.*
import com.bilal.woodworks.data.local.prefs.AppSettings
import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.feature.clients.QuoteListItem
import com.bilal.woodworks.feature.clients.QuotesTabContent
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private enum class ClientsTab {
    CLIENTS,
    QUOTES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsOrdersScreen(
    clients: List<ClientEntity>,
    orders: List<OrderEntity>,
    viewModel: MainViewModel,
    onSelectClient: (String) -> Unit,
    designs: List<DesignEntity> = emptyList(),
    quotations: List<QuotationEntity> = emptyList(),
    payments: List<PaymentEntity> = emptyList(),
    currencySymbol: String = "Rs.",
    initialTab: String? = null,
    onInitialTabConsumed: () -> Unit = {},
    onOpenQuoteForDesign: (String) -> Unit = {},
    onOpenDesign3D: (String) -> Unit = {},
    onStartNewDesign: () -> Unit = {}
) {
    var activeTab by remember {
        mutableStateOf(
            if (initialTab.equals("quotes", ignoreCase = true)) ClientsTab.QUOTES else ClientsTab.CLIENTS
        )
    }
    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            activeTab = if (initialTab.equals("quotes", ignoreCase = true)) ClientsTab.QUOTES else ClientsTab.CLIENTS
            onInitialTabConsumed()
        }
    }

    var showAddClient by remember { mutableStateOf(false) }
    var pendingDeleteClient by remember { mutableStateOf<ClientEntity?>(null) }
    val glass = LocalGlassStyle.current

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            if (activeTab == ClientsTab.CLIENTS) {
                ExtendedFloatingActionButton(
                    onClick = { showAddClient = true },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_client), fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(22.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
                    modifier = Modifier.testTag("add_client_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.clients_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                val badgeCount = if (activeTab == ClientsTab.CLIENTS) clients.size else quotations.size
                if (badgeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // Clients | Quotes Segmented Tab Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(ClientsTab.CLIENTS, "${stringResource(R.string.clients_tab_clients)} (${clients.size})", "clients_tab_clients"),
                    Triple(ClientsTab.QUOTES, "${stringResource(R.string.clients_tab_quotes)} (${quotations.size})", "clients_tab_quotes")
                ).forEach { (tab, label, tag) ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else glass.subtleColor,
                        border = if (selected) null else glass.borderStroke(1.dp, subtle = true),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(tag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (activeTab == ClientsTab.QUOTES) {
                QuotesTabContent(
                    quotations = quotations,
                    designs = designs,
                    orders = orders,
                    clients = clients,
                    currencySymbol = currencySymbol,
                    onOpenQuoteForDesign = onOpenQuoteForDesign,
                    onOpenDesign3D = onOpenDesign3D,
                    onOpenClient = onSelectClient,
                    onStartNewDesign = onStartNewDesign,
                    bottomPaddingDp = 96
                )
            } else if (clients.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                    border = glass.borderStroke(1.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(18.dp))
                        ) {
                            Icon(Icons.Default.PeopleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                        }
                        Text(stringResource(R.string.empty_clients), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(clients, key = { it.id }) { client ->
                        val clientOrders = orders.filter { it.clientId == client.id }
                        val clientOrderIds = clientOrders.map { it.id }.toSet()
                        val quotedTotal = clientOrders.sumOf { order ->
                            val orderDesigns = designs.filter { it.orderId == order.id }
                            val orderQuotes = quotations.filter {
                                it.orderId == order.id || orderDesigns.any { d -> d.id == it.designId }
                            }
                            orderDesigns.sumOf { d ->
                                orderQuotes.firstOrNull { it.designId == d.id }?.finalTotal ?: 0.0
                            }
                        }
                        val paidTotal = payments.filter { it.orderId in clientOrderIds }.sumOf { it.amount }
                        val balance = (quotedTotal - paidTotal).coerceAtLeast(0.0)

                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                            border = glass.borderStroke(1.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectClient(client.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        client.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${client.phone} • Orders: ${clientOrders.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(1.dp))
                                    val showDue = balance > 0.5
                                    val badgeBg = if (showDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                                    val badgeFg = if (showDue) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                    val badgeText = when {
                                        showDue -> "Due: $currencySymbol ${balance.roundToInt()}"
                                        quotedTotal > 0.5 -> "Paid"
                                        else -> "No quotes yet"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = badgeBg
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { pendingDeleteClient = client },
                                    modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddClient) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddClient = false },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.add_client))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.client_name)) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(stringResource(R.string.client_phone)) }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(stringResource(R.string.client_address)) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveClient(name, phone, address)
                    showAddClient = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddClient = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    pendingDeleteClient?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteClient = null },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.delete_client_title))
            },
            text = { Text(stringResource(R.string.delete_client_message, target.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClient(target.id)
                        pendingDeleteClient = null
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
                TextButton(onClick = { pendingDeleteClient = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(
    client: ClientEntity?,
    orders: List<OrderEntity>,
    designs: List<DesignEntity>,
    quotations: List<QuotationEntity>,
    payments: List<PaymentEntity>,
    settings: AppSettings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNewDesignForOrder: (String) -> Unit,
    onOpenDesign: (String) -> Unit,
    onOpenQuote: (String) -> Unit = {}
) {
    var showAddOrder by remember { mutableStateOf(false) }
    var paymentOrderTarget by remember { mutableStateOf<OrderEntity?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val glass = LocalGlassStyle.current

    Scaffold(
        modifier = Modifier.glassAmbientBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = glass.barColor,
                    scrolledContainerColor = glass.barColor
                ),
                title = { Text(client?.name ?: "Client") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showAddOrder = true }) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = stringResource(R.string.add_order))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (client == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Client not found")
            }
            return@Scaffold
        }

        val cur = settings.currencySymbol
        val clientOrders = orders.filter { it.clientId == client.id }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                    border = glass.borderStroke(1.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Contact Info",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(client.phone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        if (client.address.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text(client.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            items(clientOrders, key = { it.id }) { order ->
                val orderDesigns = designs.filter { it.orderId == order.id }
                val orderQuotes = quotations.filter { it.orderId == order.id || orderDesigns.any { d -> d.id == it.designId } }
                val quotedTotal = orderDesigns.sumOf { d ->
                    orderQuotes.firstOrNull { it.designId == d.id }?.finalTotal ?: 0.0
                }
                val orderPayments = payments.filter { it.orderId == order.id }.sortedByDescending { it.paidAt }
                val paidSum = orderPayments.sumOf { it.amount }
                val balance = (quotedTotal - paidSum).coerceAtLeast(0.0)
                val statusLabel = order.status.name.replace('_', ' ')

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                        border = glass.borderStroke(1.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    order.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OrderStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = order.status == st,
                                        onClick = { viewModel.updateOrderStatus(order, st) },
                                        label = { Text(st.name.replace('_', ' ')) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            order.deliveryDateMillis?.let { ms ->
                                val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (order.reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.Event,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text("Delivery: $df", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            // 3-metric row: Quoted | Paid | Due (matches Board 04)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Quoted", "$cur ${quotedTotal.roundToInt()}", MaterialTheme.colorScheme.onSurface),
                                    Triple("Paid", "$cur ${paidSum.roundToInt()}", MaterialTheme.colorScheme.primary),
                                    Triple("Due", "$cur ${balance.roundToInt()}", if (balance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                ).forEach { (label, amount, tint) ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = glass.subtleColor,
                                        border = glass.borderStroke(1.dp, subtle = true),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(amount, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            orderDesigns.forEach { d ->
                                OutlinedButton(
                                    onClick = { onOpenDesign(d.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp))
                                    ) {
                                        Icon(
                                            Icons.Default.ViewInAr,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "${d.name} (Rev ${d.revisionNumber})",
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                                }
                            }

                            // Side-by-side pill buttons matching Board 04
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { paymentOrderTarget = order },
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.add_payment),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onNewDesignForOrder(order.id) },
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.home_start_new),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Linked Quotations using shared QuoteListItem
                    if (orderQuotes.isNotEmpty()) {
                        val moneyFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
                        val quoteDateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
                        val isApprovedOrder = order.status != OrderStatus.QUOTATION
                        val quoteStatusText = if (isApprovedOrder) {
                            order.status.name.replace('_', ' ')
                        } else {
                            stringResource(R.string.pending_quotes_status_awaiting)
                        }
                        Text(
                            text = stringResource(R.string.client_detail_quotes_header),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        orderQuotes.sortedByDescending { it.createdAt }.forEach { quote ->
                            val designExists = orderDesigns.any { it.id == quote.designId } ||
                                designs.any { it.id == quote.designId }
                            QuoteListItem(
                                quote = quote,
                                currencySymbol = cur,
                                formattedTotal = moneyFormat.format(quote.finalTotal.roundToInt()),
                                formattedDiscount = moneyFormat.format(quote.discountAmount.roundToInt()),
                                dateLabel = quoteDateFormat.format(Date(quote.createdAt)),
                                subtitle = order.title,
                                statusLabel = quoteStatusText,
                                isApproved = isApprovedOrder,
                                designExists = designExists,
                                onOpenQuote = { if (designExists) onOpenQuote(quote.designId) },
                                onOpen3D = { if (designExists) onOpenDesign(quote.designId) },
                                onOpenClient = null
                            )
                        }
                    }

                    // Payment History card (matches Board 04)
                    if (orderPayments.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                            border = glass.borderStroke(1.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Payment History",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                orderPayments.forEachIndexed { idx, payment ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = glass.dividerColor
                                        )
                                    }
                                    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(payment.paidAt))
                                    val label = when {
                                        payment.note.isNotBlank() -> payment.note
                                        payment.isAdvance -> "Advance"
                                        else -> "Payment"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            if (payment.isAdvance) Icons.Default.History else Icons.Default.CreditCard,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = dateStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "$cur ${payment.amount.roundToInt()}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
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

    if (showAddOrder && client != null) {
        var title by remember { mutableStateOf("") }
        var daysFromNow by remember { mutableStateOf("14") }
        var reminderEnabled by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddOrder = false },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.add_order))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Order Title") }, singleLine = true)
                    OutlinedTextField(
                        value = daysFromNow,
                        onValueChange = { daysFromNow = it },
                        label = { Text("Delivery in Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reminderEnabled, onCheckedChange = {
                            reminderEnabled = it
                            if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        })
                        Text(stringResource(R.string.delivery_reminder))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val days = daysFromNow.toLongOrNull() ?: 14L
                    val deliveryMs = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days)
                    viewModel.saveOrder(
                        clientId = client.id,
                        title = title,
                        deliveryDateMillis = deliveryMs,
                        reminderEnabled = reminderEnabled
                    )
                    showAddOrder = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddOrder = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    paymentOrderTarget?.let { order ->
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isAdvance by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { paymentOrderTarget = null },
            containerColor = glass.dialogColor,
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.add_payment))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isAdvance, onCheckedChange = { isAdvance = it })
                        Text(stringResource(R.string.payment_is_advance))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    amountStr.toDoubleOrNull()?.let { amt ->
                        viewModel.addPayment(order.id, amt, isAdvance, note)
                    }
                    paymentOrderTarget = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { paymentOrderTarget = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
