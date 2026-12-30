package com.bilal.woodworks.feature.clients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.db.QuotationEntity
import com.bilal.woodworks.ui.components.ExpressiveMorphButton
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassSurface
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full Quotes tab content merged from PendingQuotesScreen into Clients > Quotes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotesTabContent(
    quotations: List<QuotationEntity>,
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    clients: List<ClientEntity>,
    currencySymbol: String,
    onOpenQuoteForDesign: (String) -> Unit,
    onOpenDesign3D: (String) -> Unit,
    onOpenClient: (String) -> Unit,
    onStartNewDesign: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPaddingDp: Int = 96
) {
    val glass = LocalGlassStyle.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(QuoteFilter.ALL) }
    var datePreset by remember { mutableStateOf(DateRangePreset.ALL) }
    var customStartUtc by remember { mutableStateOf<Long?>(null) }
    var customEndUtc by remember { mutableStateOf<Long?>(null) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var showClientMenu by remember { mutableStateOf(false) }

    val ordersById = remember(orders) { orders.associateBy { it.id } }
    val clientsById = remember(clients) { clients.associateBy { it.id } }
    val designsById = remember(designs) { designs.associateBy { it.id } }

    val awaitingCount = remember(quotations, ordersById, designsById) {
        quotations.count { !isQuoteApproved(it, ordersById, designsById) }
    }
    val approvedCount = remember(quotations, awaitingCount) {
        (quotations.size - awaitingCount).coerceAtLeast(0)
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        activeFilter != QuoteFilter.ALL ||
        datePreset != DateRangePreset.ALL ||
        selectedClientId != null

    val (rangeStartMs, rangeEndMs) = remember(datePreset, customStartUtc, customEndUtc) {
        computeDateRangeBounds(datePreset, customStartUtc, customEndUtc)
    }

    val filteredQuotes = remember(
        quotations,
        searchQuery,
        activeFilter,
        rangeStartMs,
        rangeEndMs,
        selectedClientId,
        ordersById,
        clientsById,
        designsById
    ) {
        filterQuotations(
            quotations = quotations,
            ordersById = ordersById,
            clientsById = clientsById,
            designsById = designsById,
            statusFilter = activeFilter,
            query = searchQuery,
            rangeStartMs = rangeStartMs,
            rangeEndMs = rangeEndMs,
            selectedClientId = selectedClientId
        )
    }

    val totalValue = remember(filteredQuotes) { filteredQuotes.sumOf { it.finalTotal } }
    val unquotedDesigns = remember(designs, quotations, searchQuery, selectedClientId, ordersById, clientsById) {
        filterUnquotedDesigns(
            designs = designs,
            quotations = quotations,
            ordersById = ordersById,
            clientsById = clientsById,
            query = searchQuery,
            selectedClientId = selectedClientId
        )
    }

    val moneyFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val customRangeLabel = remember(customStartUtc, customEndUtc) {
        val s = customStartUtc?.let { shortDateFormat.format(Date(utcDateMillisToLocalStartOfDay(it))) }
        val e = customEndUtc?.let { shortDateFormat.format(Date(utcDateMillisToLocalStartOfDay(it))) }
        when {
            s != null && e != null -> "$s – $e"
            s != null -> s
            else -> null
        }
    }
    val clearAllFilters: () -> Unit = {
        searchQuery = ""
        activeFilter = QuoteFilter.ALL
        datePreset = DateRangePreset.ALL
        customStartUtc = null
        customEndUtc = null
        selectedClientId = null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pending_quotes_screen"),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bento Summary Row
        item(key = "quotes_summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val featuredShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 104.dp)
                        .clip(featuredShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pending_quotes_total_value),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "$currencySymbol ${moneyFormat.format(totalValue.roundToInt())}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 104.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(24.dp),
                            variant = GlassVariant.CARD,
                            borderWidth = 1.dp
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pending_quotes_saved_count),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = filteredQuotes.size.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(
                                R.string.pending_quotes_linked_summary,
                                awaitingCount,
                                approvedCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Search Bar, Client Dropdown Filter, Date Range & Status Pills
        if (quotations.isNotEmpty() || designs.isNotEmpty()) {
            item(key = "quotes_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.pending_quotes_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.action_cancel)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = glass.cardColor,
                                unfocusedContainerColor = glass.subtleColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pending_quotes_search_input")
                        )

                        if (clients.isNotEmpty()) {
                            val selectedClient = selectedClientId?.let { clientsById[it] }
                            Box {
                                Surface(
                                    onClick = { showClientMenu = true },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selectedClient != null) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        glass.subtleColor
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedClient != null) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("pending_quotes_client_filter_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = stringResource(R.string.pending_quotes_select_client),
                                            tint = if (selectedClient != null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showClientMenu,
                                    onDismissRequest = { showClientMenu = false },
                                    containerColor = glass.dropdownColor
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.pending_quotes_all_clients),
                                                fontWeight = if (selectedClientId == null) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            selectedClientId = null
                                            showClientMenu = false
                                        }
                                    )
                                    clients.sortedBy { it.name.lowercase(Locale.getDefault()) }.forEach { client ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = client.name,
                                                        fontWeight = if (selectedClientId == client.id) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                    if (client.phone.isNotBlank()) {
                                                        Text(
                                                            text = client.phone,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                selectedClientId = client.id
                                                showClientMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active client filter chip
                    selectedClientId?.let { cid ->
                        clientsById[cid]?.let { client ->
                            FilterChip(
                                selected = true,
                                onClick = { selectedClientId = null },
                                shape = RoundedCornerShape(50),
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.pending_quotes_clear_filters),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(client.name, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pending_quotes_active_client_chip")
                            )
                        }
                    }

                    if (quotations.isNotEmpty()) {
                        // Date Range Presets + Custom Picker Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = datePreset == DateRangePreset.CUSTOM,
                                onClick = { showDatePickerDialog = true },
                                shape = RoundedCornerShape(50),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = if (datePreset == DateRangePreset.CUSTOM) {
                                    {
                                        IconButton(
                                            onClick = {
                                                datePreset = DateRangePreset.ALL
                                                customStartUtc = null
                                                customEndUtc = null
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.pending_quotes_date_clear),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else null,
                                label = {
                                    Text(
                                        text = if (datePreset == DateRangePreset.CUSTOM && customRangeLabel != null) {
                                            customRangeLabel
                                        } else {
                                            stringResource(R.string.pending_quotes_date_custom)
                                        },
                                        fontWeight = if (datePreset == DateRangePreset.CUSTOM) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_date_custom_chip")
                            )
                            FilterChip(
                                selected = datePreset == DateRangePreset.ALL,
                                onClick = { datePreset = DateRangePreset.ALL },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        stringResource(R.string.pending_quotes_date_all),
                                        fontWeight = if (datePreset == DateRangePreset.ALL) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_date_all_chip")
                            )
                            FilterChip(
                                selected = datePreset == DateRangePreset.LAST_7_DAYS,
                                onClick = { datePreset = DateRangePreset.LAST_7_DAYS },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        stringResource(R.string.pending_quotes_date_7d),
                                        fontWeight = if (datePreset == DateRangePreset.LAST_7_DAYS) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_date_7d_chip")
                            )
                            FilterChip(
                                selected = datePreset == DateRangePreset.LAST_30_DAYS,
                                onClick = { datePreset = DateRangePreset.LAST_30_DAYS },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        stringResource(R.string.pending_quotes_date_30d),
                                        fontWeight = if (datePreset == DateRangePreset.LAST_30_DAYS) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_date_30d_chip")
                            )
                            FilterChip(
                                selected = datePreset == DateRangePreset.THIS_MONTH,
                                onClick = { datePreset = DateRangePreset.THIS_MONTH },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        stringResource(R.string.pending_quotes_date_month),
                                        fontWeight = if (datePreset == DateRangePreset.THIS_MONTH) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_date_month_chip")
                            )
                        }

                        // Status Filter Pills Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = activeFilter == QuoteFilter.ALL,
                                onClick = { activeFilter = QuoteFilter.ALL },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        "${stringResource(R.string.pending_quotes_filter_all)} (${quotations.size})",
                                        fontWeight = if (activeFilter == QuoteFilter.ALL) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_filter_all")
                            )
                            FilterChip(
                                selected = activeFilter == QuoteFilter.AWAITING,
                                onClick = { activeFilter = QuoteFilter.AWAITING },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        "${stringResource(R.string.pending_quotes_filter_awaiting)} ($awaitingCount)",
                                        fontWeight = if (activeFilter == QuoteFilter.AWAITING) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_filter_awaiting")
                            )
                            FilterChip(
                                selected = activeFilter == QuoteFilter.APPROVED,
                                onClick = { activeFilter = QuoteFilter.APPROVED },
                                shape = RoundedCornerShape(50),
                                label = {
                                    Text(
                                        "${stringResource(R.string.pending_quotes_filter_approved)} ($approvedCount)",
                                        fontWeight = if (activeFilter == QuoteFilter.APPROVED) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("quotes_filter_approved")
                            )
                        }
                    }
                }
            }
        }

        // Empty States or Quote List
        if (quotations.isEmpty()) {
            item(key = "quotes_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RequestQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.pending_quotes_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.pending_quotes_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        ExpressiveMorphButton(
                            onClick = onStartNewDesign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pending_quotes_start_new_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.pending_quotes_start_design), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (filteredQuotes.isEmpty()) {
            item(key = "quotes_empty_filter") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(24.dp),
                            variant = GlassVariant.CARD,
                            borderWidth = 1.dp
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pending_quotes_empty_filter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (hasActiveFilters) {
                            FilledTonalButton(
                                onClick = clearAllFilters,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pending_quotes_clear_filters_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.pending_quotes_clear_filters),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredQuotes, key = { it.id }) { quote ->
                val linkedOrder = resolveLinkedOrder(quote, ordersById, designsById)
                val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }
                val designExists = designsById.containsKey(quote.designId)
                val statusLabel = when (linkedOrder?.status) {
                    null, OrderStatus.QUOTATION -> stringResource(R.string.pending_quotes_status_awaiting)
                    else -> linkedOrder.status.name.replace('_', ' ')
                }
                val isApproved = isQuoteApproved(quote, ordersById, designsById)

                QuoteListItem(
                    quote = quote,
                    currencySymbol = currencySymbol,
                    formattedTotal = moneyFormat.format(quote.finalTotal.roundToInt()),
                    formattedDiscount = moneyFormat.format(quote.discountAmount.roundToInt()),
                    dateLabel = dateFormat.format(Date(quote.createdAt)),
                    subtitle = when {
                        linkedClient != null && linkedOrder != null -> "${linkedClient.name} · ${linkedOrder.title}"
                        linkedOrder != null -> linkedOrder.title
                        else -> stringResource(R.string.pending_quotes_standalone)
                    },
                    statusLabel = statusLabel,
                    isApproved = isApproved,
                    designExists = designExists,
                    onOpenQuote = { if (designExists) onOpenQuoteForDesign(quote.designId) },
                    onOpen3D = { if (designExists) onOpenDesign3D(quote.designId) },
                    onOpenClient = linkedClient?.let { client -> { onOpenClient(client.id) } }
                )
            }
        }

        // Quick-start quotes from unquoted designs
        if (unquotedDesigns.isNotEmpty()) {
            item(key = "quotes_drafts_header") {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.pending_quotes_drafts_header),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(unquotedDesigns.take(6), key = { "draft_${it.id}" }) { design ->
                val linkedOrder = design.orderId?.let { ordersById[it] }
                val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(22.dp),
                            variant = GlassVariant.CARD,
                            borderWidth = 1.dp
                        )
                        .clickable { onOpenQuoteForDesign(design.id) }
                        .testTag("draft_quote_card_${design.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = design.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = linkedClient?.let { "${it.name} · R${design.revisionNumber}" }
                                    ?: "R${design.revisionNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onOpenQuoteForDesign(design.id) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pending_quotes_create_quote),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePickerDialog) {
        val dateRangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartUtc,
            initialSelectedEndDateMillis = customEndUtc
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                TextButton(
                    onClick = {
                        val s = dateRangeState.selectedStartDateMillis
                        val e = dateRangeState.selectedEndDateMillis
                        if (s != null) {
                            customStartUtc = s
                            customEndUtc = e ?: s
                            datePreset = DateRangePreset.CUSTOM
                        }
                        showDatePickerDialog = false
                    },
                    enabled = dateRangeState.selectedStartDateMillis != null,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quotes_date_picker_apply_btn")
                ) {
                    Text(stringResource(R.string.action_apply), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePickerDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DateRangePicker(
                state = dateRangeState,
                title = {
                    Text(
                        text = stringResource(R.string.pending_quotes_date_picker_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                    )
                },
                showModeToggle = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            )
        }
    }
}
