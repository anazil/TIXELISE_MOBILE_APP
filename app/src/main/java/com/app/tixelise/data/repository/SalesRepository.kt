package com.app.tixelise.data.repository

import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.TixeliseApi
import com.app.tixelise.core.network.apiCall
import com.app.tixelise.core.network.dto.SaleItemRequest
import com.app.tixelise.core.network.dto.SaleRequest
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.network.dto.TicketPrintConfigResponse

class SalesRepository(private val api: TixeliseApi) {

    /**
     * API_FLOW.md §6 — the idempotency key must stay the same when a timed-out
     * request is retried, otherwise the server records a second sale.
     */
    suspend fun createSale(
        eventId: Int,
        items: List<SaleItemRequest>,
        idempotencyKey: String
    ): ApiResult<SaleResponse> = apiCall {
        api.createSale(idempotencyKey, SaleRequest(event = eventId, items = items))
    }

    /** Tenant's customised receipt header/footer, used when printing a ticket. */
    suspend fun ticketPrintConfig(): ApiResult<TicketPrintConfigResponse> = apiCall {
        api.ticketPrintConfig()
    }
}
