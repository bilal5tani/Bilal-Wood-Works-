package com.bilal.woodworks.feature.clients

import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.db.QuotationEntity
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class QuoteFilter {
    ALL,
    AWAITING,
    APPROVED
}

enum class DateRangePreset {
    ALL,
    LAST_7_DAYS,
    LAST_30_DAYS,
    THIS_MONTH,
    CUSTOM
}

fun utcDateMillisToLocalStartOfDay(
    utcMillis: Long,
    localTimeZone: TimeZone = TimeZone.getDefault()
): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance(localTimeZone).apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun utcDateMillisToLocalEndOfDay(
    utcMillis: Long,
    localTimeZone: TimeZone = TimeZone.getDefault()
): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance(localTimeZone).apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun computeDateRangeBounds(
    preset: DateRangePreset,
    customStartUtc: Long?,
    customEndUtc: Long?,
    nowMillis: Long = System.currentTimeMillis(),
    localTimeZone: TimeZone = TimeZone.getDefault()
): Pair<Long?, Long?> {
    val nowEnd = Calendar.getInstance(localTimeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    return when (preset) {
        DateRangePreset.ALL -> null to null
        DateRangePreset.LAST_7_DAYS -> {
            val start = Calendar.getInstance(localTimeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -6)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.LAST_30_DAYS -> {
            val start = Calendar.getInstance(localTimeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -29)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.THIS_MONTH -> {
            val start = Calendar.getInstance(localTimeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to nowEnd
        }
        DateRangePreset.CUSTOM -> {
            val start = customStartUtc?.let { utcDateMillisToLocalStartOfDay(it, localTimeZone) }
            val end = customEndUtc?.let { utcDateMillisToLocalEndOfDay(it, localTimeZone) }
                ?: customStartUtc?.let { utcDateMillisToLocalEndOfDay(it, localTimeZone) }
            start to end
        }
    }
}

fun resolveLinkedOrder(
    quote: QuotationEntity,
    ordersById: Map<String, OrderEntity>,
    designsById: Map<String, DesignEntity>
): OrderEntity? = quote.orderId?.let { ordersById[it] }
    ?: designsById[quote.designId]?.orderId?.let { ordersById[it] }

fun isQuoteApproved(
    quote: QuotationEntity,
    ordersById: Map<String, OrderEntity>,
    designsById: Map<String, DesignEntity>
): Boolean {
    val linkedOrder = resolveLinkedOrder(quote, ordersById, designsById)
    return linkedOrder != null && linkedOrder.status != OrderStatus.QUOTATION
}

fun filterQuotations(
    quotations: List<QuotationEntity>,
    ordersById: Map<String, OrderEntity>,
    clientsById: Map<String, ClientEntity>,
    designsById: Map<String, DesignEntity>,
    statusFilter: QuoteFilter,
    query: String,
    rangeStartMs: Long?,
    rangeEndMs: Long?,
    selectedClientId: String?,
    locale: Locale = Locale.getDefault()
): List<QuotationEntity> {
    val qTrim = query.trim().lowercase(locale)
    return quotations.filter { quote ->
        val approved = isQuoteApproved(quote, ordersById, designsById)
        val matchesFilter = when (statusFilter) {
            QuoteFilter.ALL -> true
            QuoteFilter.AWAITING -> !approved
            QuoteFilter.APPROVED -> approved
        }
        if (!matchesFilter) return@filter false

        if (rangeStartMs != null && quote.createdAt < rangeStartMs) return@filter false
        if (rangeEndMs != null && quote.createdAt > rangeEndMs) return@filter false

        val linkedOrder = resolveLinkedOrder(quote, ordersById, designsById)
        val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }

        if (selectedClientId != null && linkedClient?.id != selectedClientId) {
            return@filter false
        }

        if (qTrim.isEmpty()) return@filter true

        quote.designTitle.lowercase(locale).contains(qTrim) ||
            linkedOrder?.title?.lowercase(locale)?.contains(qTrim) == true ||
            linkedClient?.name?.lowercase(locale)?.contains(qTrim) == true ||
            linkedClient?.phone?.lowercase(locale)?.contains(qTrim) == true
    }
}

fun filterUnquotedDesigns(
    designs: List<DesignEntity>,
    quotations: List<QuotationEntity>,
    ordersById: Map<String, OrderEntity>,
    clientsById: Map<String, ClientEntity>,
    query: String,
    selectedClientId: String?,
    locale: Locale = Locale.getDefault()
): List<DesignEntity> {
    val quotedDesignIds = quotations.map { it.designId }.toSet()
    val qTrim = query.trim().lowercase(locale)
    return designs.filter { design ->
        if (design.id in quotedDesignIds) return@filter false
        val linkedOrder = design.orderId?.let { ordersById[it] }
        val linkedClient = linkedOrder?.clientId?.let { clientsById[it] }
        if (selectedClientId != null && linkedClient?.id != selectedClientId) return@filter false
        if (qTrim.isEmpty()) return@filter true
        design.name.lowercase(locale).contains(qTrim) ||
            linkedClient?.name?.lowercase(locale)?.contains(qTrim) == true ||
            linkedClient?.phone?.lowercase(locale)?.contains(qTrim) == true ||
            linkedOrder?.title?.lowercase(locale)?.contains(qTrim) == true
    }
}
