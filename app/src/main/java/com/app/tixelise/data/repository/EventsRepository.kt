package com.app.tixelise.data.repository

import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.TixeliseApi
import com.app.tixelise.core.network.apiCall
import com.app.tixelise.core.network.dto.CategoryDto
import com.app.tixelise.core.network.dto.EventDto

class EventsRepository(private val api: TixeliseApi) {

    /** API_FLOW.md §4 — an empty list means "nothing assigned", not an error. */
    suspend fun events(): ApiResult<List<EventDto>> = apiCall { api.events() }

    /** API_FLOW.md §5 — prices arrive already formatted by the server. */
    suspend fun categories(eventId: Int): ApiResult<List<CategoryDto>> =
        apiCall { api.categories(eventId) }
}
