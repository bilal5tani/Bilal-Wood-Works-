package com.bilal.woodworks.ui.screens.clients

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsOrdersScreen(
    clients: List<ClientEntity>,
    orders: List<OrderEntity>,
    viewModel: MainViewModel,
    onSelectClient: (String) -> Unit
) {
    var showAddClient by remember { mutableStateOf(false) }
    var pendingDeleteClient by remember { mutableStateOf<ClientEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddClient = true },
                modifier = Modifier.testTag("add_client_fab")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = stringResource(R.string.add_client))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.clients_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            if (clients.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PeopleOutline, contentDescription = null, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.empty_clients), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(clients, key = { it.id }) { client ->
                        val clientOrders = orders.filter { it.clientId == client.id }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectClient(client.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(client.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${client.phone} • ${clientOrders.size} orders", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { pendingDeleteClient = client }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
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
            title = { Text(stringResource(R.string.add_client)) },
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
            title = { Text(stringResource(R.string.delete_client_title)) },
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onOpenDesign: (String) -> Unit
) {
    var showAddOrder by remember { mutableStateOf(false) }
    var paymentOrderTarget by remember { mutableStateOf<OrderEntity?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Scaffold(
        topBar = {
            TopAppBar(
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
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(client.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(client.phone, style = MaterialTheme.typography.bodyMedium)
                        if (client.address.isNotBlank()) {
                            Text(client.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                val orderPayments = payments.filter { it.orderId == order.id }
                val paidSum = orderPayments.sumOf { it.amount }
                val balance = (quotedTotal - paidSum).coerceAtLeast(0.0)

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(order.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OrderStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = order.status == st,
                                    onClick = { viewModel.updateOrderStatus(order, st) },
                                    label = { Text(st.name.replace('_', ' ')) }
                                )
                            }
                        }

                        order.deliveryDateMillis?.let { ms ->
                            val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
                            Text("Delivery: $df ${if (order.reminderEnabled) "🔔" else ""}", style = MaterialTheme.typography.bodySmall)
                        }

                        Text(
                            "Quoted: $cur ${quotedTotal.roundToInt()}  |  Paid: $cur ${paidSum.roundToInt()}  |  Balance: $cur ${balance.roundToInt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        orderDesigns.forEach { d ->
                            OutlinedButton(
                                onClick = { onOpenDesign(d.id) },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("${d.name} (Rev ${d.revisionNumber})")
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNewDesignForOrder(order.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    stringResource(R.string.home_start_new),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { paymentOrderTarget = order },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    stringResource(R.string.add_payment),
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

    if (showAddOrder && client != null) {
        var title by remember { mutableStateOf("") }
        var daysFromNow by remember { mutableStateOf("14") }
        var reminderEnabled by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddOrder = false },
            title = { Text(stringResource(R.string.add_order)) },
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
            title = { Text(stringResource(R.string.add_payment)) },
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
