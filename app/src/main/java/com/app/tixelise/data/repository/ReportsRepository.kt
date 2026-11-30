package com.app.tixelise.data.repository

import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.TixeliseApi
import com.app.tixelise.core.network.apiCall
import com.app.tixelise.core.network.dto.StaffSalesResponse

class ReportsRepository(private val api: TixeliseApi) {

    /**
     * Staff sales detail behind the report screen. Leaving the dates null asks
     * the server for today; a pos_staff token is always pinned to its own rows.
     */
    suspend fun staffSales(
        dateFrom: String? = null,
        dateTo: String? = null,
        staffId: Int? = null
    ): ApiResult<StaffSalesResponse> = apiCall {
        api.staffSales(dateFrom = dateFrom, dateTo = dateTo, staff = staffId)
    }
}
