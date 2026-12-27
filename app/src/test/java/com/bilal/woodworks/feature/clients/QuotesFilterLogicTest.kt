package com.bilal.woodworks.feature.clients

import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.db.QuotationEntity
import com.bilal.woodworks.domain.model.ProductType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class QuotesFilterLogicTest {

    private val tz: TimeZone = TimeZone.getTimeZone("UTC")
    private val nowMs: Long = Calendar.getInstance(tz).apply {
        set(2026, Calendar.DECEMBER, 20, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun daysAgo(days: Int): Long = Calendar.getInstance(tz).apply {
        timeInMillis = nowMs
        add(Calendar.DAY_OF_YEAR, -days)
    }.timeInMillis

    private val clientAli = ClientEntity(id = "c1", name = "Ali Raza", phone = "0300-1112222", address = "Lahore")
    private val clientSara = ClientEntity(id = "c2", name = "Sara Khan", phone = "0321-9998888", address = "Karachi")

    private val orderAwaiting = OrderEntity(
        id = "o1",
        clientId = "c1",
        title = "Bedroom Set",
        status = OrderStatus.QUOTATION,
        deliveryDateMillis = null,
        reminderEnabled = false
    )
    private val orderApproved = OrderEntity(
        id = "o2",
        clientId = "c2",
        title = "Kitchen Remodel",
        status = OrderStatus.APPROVED,
        deliveryDateMillis = null,
        reminderEnabled = false
    )

    private val design1 = DesignEntity(
        id = "d1",
        orderId = "o1",
        name = "Master Almari",
        productType = ProductType.ALMARI,
        designJson = "{}"
    )
    private val design2 = DesignEntity(
        id = "d2",
        orderId = "o2",
        name = "Oak Dining Table",
        productType = ProductType.TABLE,
        designJson = "{}"
    )
    private val designDraft = DesignEntity(
        id = "d3",
        orderId = "o1",
        name = "Study Rack",
        productType = ProductType.SHELF_RACK,
        designJson = "{}"
    )

    private val quoteAwaitingRecent = QuotationEntity(
        id = "q1",
        orderId = "o1",
        designId = "d1",
        designTitle = "Master Almari",
        revisionNumber = 1,
        designSnapshotJson = "{}",
        ratesSnapshotJson = "{}",
        costSummaryJson = "{}",
        subtotalAmount = 80000.0,
        profitPercent = 15.0,
        discountAmount = 2000.0,
        finalTotal = 90000.0,
        terms = "50% advance",
        createdAt = daysAgo(2)
    )
    private val quoteApprovedOld = QuotationEntity(
        id = "q2",
        orderId = "o2",
        designId = "d2",
        designTitle = "Oak Dining Table",
        revisionNumber = 2,
        designSnapshotJson = "{}",
        ratesSnapshotJson = "{}",
        costSummaryJson = "{}",
        subtotalAmount = 50000.0,
        profitPercent = 10.0,
        discountAmount = 0.0,
        finalTotal = 55000.0,
        terms = "",
        createdAt = daysAgo(45)
    )
    private val quoteStandalone = QuotationEntity(
        id = "q3",
        orderId = null,
        designId = "d_missing",
        designTitle = "Custom Door",
        revisionNumber = 1,
        designSnapshotJson = "{}",
        ratesSnapshotJson = "{}",
        costSummaryJson = "{}",
        subtotalAmount = 20000.0,
        profitPercent = 0.0,
        discountAmount = 500.0,
        finalTotal = 19500.0,
        terms = "",
        createdAt = daysAgo(12)
    )

    private val ordersById = listOf(orderAwaiting, orderApproved).associateBy { it.id }
    private val clientsById = listOf(clientAli, clientSara).associateBy { it.id }
    private val designsById = listOf(design1, design2, designDraft).associateBy { it.id }
    private val allQuotes = listOf(quoteAwaitingRecent, quoteApprovedOld, quoteStandalone)

    @Test
    fun isQuoteApproved_reflectsLinkedOrderStatus() {
        assertFalse(isQuoteApproved(quoteAwaitingRecent, ordersById, designsById))
        assertTrue(isQuoteApproved(quoteApprovedOld, ordersById, designsById))
        assertFalse(isQuoteApproved(quoteStandalone, ordersById, designsById))
    }

    @Test
    fun filterQuotations_statusFilterSplitsAwaitingAndApproved() {
        val all = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "", null, null, null)
        val awaiting = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.AWAITING, "", null, null, null)
        val approved = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.APPROVED, "", null, null, null)

        assertEquals(listOf("q1", "q2", "q3"), all.map { it.id })
        assertEquals(listOf("q1", "q3"), awaiting.map { it.id })
        assertEquals(listOf("q2"), approved.map { it.id })
    }

    @Test
    fun filterQuotations_searchMatchesClientPhoneOrderAndDesign() {
        val byClient = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "sara", null, null, null)
        val byPhone = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "1112222", null, null, null)
        val byOrder = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "kitchen", null, null, null)
        val byDesign = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "door", null, null, null)

        assertEquals(listOf("q2"), byClient.map { it.id })
        assertEquals(listOf("q1"), byPhone.map { it.id })
        assertEquals(listOf("q2"), byOrder.map { it.id })
        assertEquals(listOf("q3"), byDesign.map { it.id })
    }

    @Test
    fun filterQuotations_clientAndDateRangeFiltersCombineCleanly() {
        val (start7d, end7d) = computeDateRangeBounds(DateRangePreset.LAST_7_DAYS, null, null, nowMs, tz)
        val recent = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "", start7d, end7d, null)
        assertEquals(listOf("q1"), recent.map { it.id })

        val (start30d, end30d) = computeDateRangeBounds(DateRangePreset.LAST_30_DAYS, null, null, nowMs, tz)
        val last30 = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "", start30d, end30d, null)
        assertEquals(listOf("q1", "q3"), last30.map { it.id })

        val aliOnly = filterQuotations(allQuotes, ordersById, clientsById, designsById, QuoteFilter.ALL, "", null, null, "c1")
        assertEquals(listOf("q1"), aliOnly.map { it.id })
    }

    @Test
    fun filterUnquotedDesigns_excludesQuotedAndRespectsClientFilter() {
        val draftsAll = filterUnquotedDesigns(listOf(design1, design2, designDraft), allQuotes, ordersById, clientsById, "", null)
        val draftsSara = filterUnquotedDesigns(listOf(design1, design2, designDraft), allQuotes, ordersById, clientsById, "", "c2")

        assertEquals(listOf("d3"), draftsAll.map { it.id })
        assertTrue(draftsSara.isEmpty())
    }
}
