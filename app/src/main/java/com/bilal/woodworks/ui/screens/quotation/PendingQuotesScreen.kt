package com.bilal.woodworks.ui.screens.quotation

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private enum class QuoteFilter {
    ALL,
    AWAITING,
    APPROVED
}

private enum class DateRangePreset {
    ALL,
    LAST_7_DAYS,
    LAST_30_DAYS,
    THIS_MONTH,
    CUSTOM
}

private fun utcDateMillisToLocalStartOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun utcDateMillisToLocalEndOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

private fun computeDateRangeBounds(
    preset: DateRangePreset,
    customStartUtc: Long?,
    customEndUtc: Long?
): Pair<Long?, Long?> {
    val nowEnd = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    return when (preset) {
        DateRangePreset.ALL -> null to null
        DateRangePreset.LAST_7_DAYS -> {
            val start = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -6)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.LAST_30_DAYS -> {
            val start = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -29)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.THIS_MONTH -> {
            val start = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.CUSTOM -> {
            val start = customStartUtc?.let(::utcDateMillisToLocalStartOfDay)
            val end = customEndUtc?.let(::utcDateMillisToLocalEndOfDay)
                ?: customStartUtc?.let(::utcDateMillisToLocalEndOfDay)
            start to end
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingQuotesScreen(
    quotations: List<QuotationEntity>,
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    clients: List<ClientEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onOpenQuoteForDesign: (String) -> Unit,
    onOpenDesign3D: (String) -> Unit,
    onOpenClient: (String) -> Unit,
    onStartNewDesign: () -> Unit,
    modifier: Modifier = Modifier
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

    fun isApprovedQuote(q: QuotationEntity): Boolean {
        val linkedOrder = q.orderId?.let { ordersById[it] }
            ?: designsById[q.designId]?.orderId?.let { ordersById[it] }
        return linkedOrder != null && linkedOrder.status != OrderStatus.QUOTATION
    }

    val awaitingCount = remember(quotations, ordersById, designsById) {
        quotations.count { !isApprovedQuote(it) }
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
        val qTrim = searchQuery.trim().lowercase(Locale.getDefault())
        quotations.filter { quote ->
            val approved = isApprovedQuote(quote)
            val matchesFilter = when (activeFilter) {
                QuoteFilter.ALL -> true
                QuoteFilter.AWAITING -> !approved
                QuoteFilter.APPROVED -> approved
            }
            if (!matchesFilter) return@filter false

            if (rangeStartMs != null && quote.createdAt < rangeStartMs) return@filter false
            if (rangeEndMs != null && quote.createdAt > rangeEndMs) return@filter false

            val linkedOrder = quote.orderId?.let { ordersById[it] }
                ?: designsById[quote.designId]?.orderId?.let { ordersById[it] }
            val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }

            if (selectedClientId != null && linkedClient?.id != selectedClientId) {
                return@filter false
            }

            if (qTrim.isEmpty()) return@filter true

            quote.designTitle.lowercase(Locale.getDefault()).contains(qTrim) ||
                linkedOrder?.title?.lowercase(Locale.getDefault())?.contains(qTrim) == true ||
                linkedClient?.name?.lowercase(Locale.getDefault())?.contains(qTrim) == true ||
                linkedClient?.phone?.lowercase(Locale.getDefault())?.contains(qTrim) == true
        }
    }

    val totalValue = remember(filteredQuotes) { filteredQuotes.sumOf { it.finalTotal } }
    val unquotedDesigns = remember(designs, quotations, searchQuery, selectedClientId, ordersById, clientsById) {
        val quotedDesignIds = quotations.map { it.designId }.toSet()
        val qTrim = searchQuery.trim().lowercase(Locale.getDefault())
        designs.filter { design ->
            if (design.id in quotedDesignIds) return@filter false
            val linkedOrder = design.orderId?.let { ordersById[it] }
            val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }
            if (selectedClientId != null && linkedClient?.id != selectedClientId) return@filter false
            if (qTrim.isEmpty()) return@filter true
            design.name.lowercase(Locale.getDefault()).contains(qTrim) ||
                linkedClient?.name?.lowercase(Locale.getDefault())?.contains(qTrim) == true ||
                linkedClient?.phone?.lowercase(Locale.getDefault())?.contains(qTrim) == true ||
                linkedOrder?.title?.lowercase(Locale.getDefault())?.contains(qTrim) == true
        }
    }

    val moneyFormat = remember {
        NumberFormat.getIntegerInstance(Locale.US)
    }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }
    val shortDateFormat = remember {
        SimpleDateFormat("dd MMM", Locale.getDefault())
    }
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
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pending_quotes_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Expressive Editorial Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(16.dp),
                            variant = GlassVariant.OVERLAY,
                            borderWidth = 1.dp
                        )
                        .testTag("pending_quotes_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.pending_quotes_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = quotations.size.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bento Summary Row
        item {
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

        // Client Search Bar, Date Range Filter & Status Pills
        if (quotations.isNotEmpty() || designs.isNotEmpty()) {
            item {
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

                    // Active client chip when picked from dropdown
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
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.pending_quotes_clear_filters), modifier = Modifier.size(16.dp))
                                },
                                label = { Text(client.name, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pending_quotes_active_client_chip")
                            )
                        }
                    }

                    // Date Range Presets + Custom Picker Row
                    if (quotations.isNotEmpty()) {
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
            item {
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
            item {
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
                val linkedOrder = quote.orderId?.let { ordersById[it] }
                    ?: designsById[quote.designId]?.orderId?.let { ordersById[it] }
                val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }
                val designExists = designsById.containsKey(quote.designId)
                val statusLabel = when (linkedOrder?.status) {
                    null, OrderStatus.QUOTATION -> stringResource(R.string.pending_quotes_status_awaiting)
                    else -> linkedOrder.status.name.replace('_', ' ')
                }
                val isApproved = linkedOrder != null && linkedOrder.status != OrderStatus.QUOTATION

                QuoteCard(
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

        // Quick-start quotes from existing unquoted designs
        if (unquotedDesigns.isNotEmpty()) {
            item {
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

@Composable
private fun QuoteCard(
    quote: QuotationEntity,
    currencySymbol: String,
    formattedTotal: String,
    formattedDiscount: String,
    dateLabel: String,
    subtitle: String,
    statusLabel: String,
    isApproved: Boolean,
    designExists: Boolean,
    onOpenQuote: () -> Unit,
    onOpen3D: () -> Unit,
    onOpenClient: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(24.dp),
                variant = GlassVariant.CARD,
                borderWidth = 1.dp
            )
            .clickable(enabled = designExists, onClick = onOpenQuote)
            .testTag("quote_card_${quote.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (isApproved) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.RequestQuote,
                        contentDescription = null,
                        tint = if (isApproved) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quote.designTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isApproved) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isApproved) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = "R${quote.revisionNumber} · $statusLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isApproved) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Total & Meta Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$currencySymbol $formattedTotal",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (quote.profitPercent > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.pending_quotes_profit_tag,
                                    quote.profitPercent.roundToInt().toString()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (quote.discountAmount > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = stringResource(R.string.pending_quotes_discount_tag, formattedDiscount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (quote.terms.isNotBlank()) {
                    Text(
                        text = quote.terms.trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .weight(1f, fill = false)
                    )
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenQuote,
                    enabled = designExists,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quote_open_btn_${quote.id}")
                ) {
                    Icon(Icons.Default.RequestQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pending_quotes_open_quote),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onOpen3D,
                    enabled = designExists,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quote_3d_btn_${quote.id}")
                ) {
                    Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.pending_quotes_open_3d),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (onOpenClient != null) {
                    IconButton(
                        onClick = onOpenClient,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                            .testTag("quote_client_btn_${quote.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = stringResource(R.string.pending_quotes_open_client),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
