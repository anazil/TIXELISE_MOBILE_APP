package com.app.tixelise.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Wire models for API_FLOW.md. Money is always a decimal STRING (never Double):
// "499.00" -> BigDecimal at the UI/domain edge.

@Serializable
data class LoginRequest(
    @SerialName("tenant_code") val tenantCode: String,
    val username: String,
    val password: String
)

@Serializable
data class TenantDto(
    val id: Int = 0,
    val code: String = "",
    val name: String = "",
    val timezone: String = "Asia/Kolkata",
    val currency: String = "INR"
)

@Serializable
data class LoginResponse(
    val access: String,
    val refresh: String,
    val role: String = "pos_staff",
    val tenant: TenantDto = TenantDto()
)

@Serializable
data class RefreshRequest(val refresh: String)

@Serializable
data class RefreshResponse(val access: String, val refresh: String)

@Serializable
data class EventDto(
    val id: Int,
    val code: String = "",
    val name: String = "",
    val venue: String = "",
    @SerialName("start_at") val startAt: String = "",
    @SerialName("end_at") val endAt: String = ""
)

@Serializable
data class CategoryDto(
    val category: Int,
    val code: String = "",
    val name: String = "",
    val price: String = "0.00",
    val currency: String = "INR"
)

@Serializable
data class SaleItemRequest(
    val category: Int,
    val quantity: Int
)

@Serializable
data class SaleRequest(
    val event: Int,
    val items: List<SaleItemRequest>
)

@Serializable
data class SaleItemResponse(
    val id: Int = 0,
    val category: Int = 0,
    @SerialName("category_code") val categoryCode: String = "",
    @SerialName("category_name") val categoryName: String = "",
    val quantity: Int = 0,
    @SerialName("unit_price_snapshot") val unitPrice: String = "0.00",
    @SerialName("line_total") val lineTotal: String = "0.00"
)

@Serializable
data class TicketDto(
    val id: String = "",
    @SerialName("ticket_code") val ticketCode: String = "",
    val event: Int = 0,
    @SerialName("event_code") val eventCode: String = "",
    @SerialName("staff") val staff: Int = 0,
    @SerialName("staff_code") val staffCode: String = "",
    val category: Int = 0,
    @SerialName("category_name") val categoryName: String = "",
    @SerialName("sequence_number") val sequenceNumber: Int = 0,
    val status: String = "",
    @SerialName("issued_at") val issuedAt: String = "",
    @SerialName("reprint_count") val reprintCount: Int = 0
)

@Serializable
data class SaleResponse(
    val id: Int = 0,
    @SerialName("sale_reference") val saleReference: String = "",
    val event: Int = 0,
    @SerialName("event_code") val eventCode: String = "",
    @SerialName("event_name") val eventName: String = "",
    @SerialName("staff") val staff: Int = 0,
    @SerialName("staff_code") val staffCode: String = "",
    @SerialName("staff_name") val staffName: String = "",
    val status: String = "",
    @SerialName("gross_total") val grossTotal: String = "0.00",
    @SerialName("refund_total") val refundTotal: String = "0.00",
    val currency: String = "INR",
    val items: List<SaleItemResponse> = emptyList(),
    val tickets: List<TicketDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
    val replayed: Boolean = false
)

// Reports API (admin/reports/staff-sales/). Money is a decimal STRING here too.
// The item shape differs from the sale response: category_id/unit_price, not
// category/unit_price_snapshot, so it gets its own model rather than reuse.

@Serializable
data class ReportItemResponse(
    @SerialName("category_id") val categoryId: Int = 0,
    @SerialName("category_code") val categoryCode: String = "",
    @SerialName("category_name") val categoryName: String = "",
    val quantity: Int = 0,
    @SerialName("unit_price") val unitPrice: String = "0.00",
    @SerialName("line_total") val lineTotal: String = "0.00"
)

@Serializable
data class ReportSaleResponse(
    @SerialName("sale_id") val saleId: Int = 0,
    @SerialName("sale_reference") val saleReference: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val date: String = "",
    val time: String = "",
    val status: String = "",
    @SerialName("event_id") val eventId: Int = 0,
    @SerialName("event_code") val eventCode: String = "",
    @SerialName("event_name") val eventName: String = "",
    @SerialName("staff_id") val staffId: Int = 0,
    @SerialName("staff_code") val staffCode: String = "",
    @SerialName("staff_name") val staffName: String = "",
    val tickets: Int = 0,
    val items: List<ReportItemResponse> = emptyList(),
    @SerialName("gross_total") val grossTotal: String = "0.00",
    @SerialName("refund_total") val refundTotal: String = "0.00",
    @SerialName("net_total") val netTotal: String = "0.00"
)

@Serializable
data class ReportTotalsResponse(
    val tickets: Int = 0,
    val transactions: Int = 0,
    val amount: String = "0.00",
    val refunds: String = "0.00",
    val net: String = "0.00"
)

@Serializable
data class StaffSalesResponse(
    @SerialName("date_from") val dateFrom: String = "",
    @SerialName("date_to") val dateTo: String = "",
    val timezone: String = "Asia/Kolkata",
    val currency: String = "INR",
    val scope: String = "",
    val count: Int = 0,
    val returned: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0,
    val totals: ReportTotalsResponse = ReportTotalsResponse(),
    val sales: List<ReportSaleResponse> = emptyList()
)

/** Tenant's customised receipt header/footer, printed on every ticket. */
@Serializable
data class TicketPrintConfigResponse(
    val header: String = "",
    val footer: String = "",
    val customized: Boolean = false
)
