package com.app.tixelise.core.network

import com.app.tixelise.core.network.dto.CategoryDto
import com.app.tixelise.core.network.dto.EventDto
import com.app.tixelise.core.network.dto.LoginRequest
import com.app.tixelise.core.network.dto.LoginResponse
import com.app.tixelise.core.network.dto.RefreshRequest
import com.app.tixelise.core.network.dto.RefreshResponse
import com.app.tixelise.core.network.dto.SaleRequest
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.network.dto.StaffSalesResponse
import com.app.tixelise.core.network.dto.TicketPrintConfigResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * All paths are RELATIVE to BuildConfig.API_BASE_URL (which ends in /api/v1/).
 * Never prefix a path with "/" — that would discard the /api/v1 segment.
 */
interface TixeliseApi {

    @POST("auth/login/")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("auth/refresh/")
    suspend fun refresh(@Body body: RefreshRequest): RefreshResponse

    @GET("pos/events/")
    suspend fun events(): List<EventDto>

    @GET("pos/events/{eventId}/categories/")
    suspend fun categories(@Path("eventId") eventId: Int): List<CategoryDto>

    @POST("pos/sales/")
    suspend fun createSale(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: SaleRequest
    ): SaleResponse

    /**
     * Reports > staff sales detail. All params optional: no dates = today,
     * `staff` is ignored for a pos_staff token (the server pins it to the caller).
     */
    @GET("admin/reports/staff-sales/")
    suspend fun staffSales(
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("staff") staff: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): StaffSalesResponse

    /** Tenant's customised receipt header/footer, printed on every ticket. */
    @GET("pos/ticket-print/")
    suspend fun ticketPrintConfig(): TicketPrintConfigResponse
}
