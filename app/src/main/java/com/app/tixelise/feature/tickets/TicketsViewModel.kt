package com.app.tixelise.feature.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.dto.CategoryDto
import com.app.tixelise.core.network.dto.SaleItemRequest
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class TicketsUiState(
    val loading: Boolean = true,
    val categories: List<CategoryDto> = emptyList(),
    val quantities: Map<Int, Int> = emptyMap(),
    val loadError: String? = null,
    val checkoutInProgress: Boolean = false,
    val checkoutError: String? = null,
    val completedSale: SaleResponse? = null,
    val currency: String = "INR"
)

class TicketsViewModel : ViewModel() {

    private val eventsRepository = ServiceLocator.eventsRepository
    private val salesRepository = ServiceLocator.salesRepository
    private val authRepository = ServiceLocator.authRepository

    private val _state = MutableStateFlow(
        TicketsUiState(currency = ServiceLocator.sessionStore.cachedSession()?.currency ?: "INR")
    )
    val state: StateFlow<TicketsUiState> = _state.asStateFlow()

    private var eventId: Int = 0

    // One key per basket: reused on retry so a timed-out sale is never charged twice.
    private var idempotencyKey: String = UUID.randomUUID().toString()

    fun load(eventId: Int) {
        if (this.eventId == eventId && _state.value.categories.isNotEmpty()) return
        this.eventId = eventId
        idempotencyKey = UUID.randomUUID().toString()

        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, loadError = null)
            when (val result = eventsRepository.categories(eventId)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    loadError = null,
                    categories = result.data,
                    quantities = result.data.associate { it.category to 0 }
                )
                is ApiResult.Failure -> _state.value = _state.value.copy(
                    loading = false,
                    loadError = result.error.userMessage()
                )
            }
        }
    }

    fun increase(categoryId: Int) = changeQuantity(categoryId, +1)

    fun decrease(categoryId: Int) = changeQuantity(categoryId, -1)

    private fun changeQuantity(categoryId: Int, delta: Int) {
        val current = _state.value.quantities[categoryId] ?: 0
        // The server accepts 1-100 per line; 0 lines are dropped at checkout.
        val next = (current + delta).coerceIn(0, 100)
        _state.value = _state.value.copy(
            quantities = _state.value.quantities + (categoryId to next),
            checkoutError = null
        )
    }

    fun checkout() {
        val snapshot = _state.value
        if (snapshot.checkoutInProgress || eventId == 0) return

        val items = snapshot.categories.mapNotNull { category ->
            val quantity = snapshot.quantities[category.category] ?: 0
            if (quantity > 0) SaleItemRequest(category.category, quantity) else null
        }
        if (items.isEmpty()) {
            _state.value = snapshot.copy(checkoutError = "Select at least one ticket.")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(checkoutInProgress = true, checkoutError = null)
            when (val result = salesRepository.createSale(eventId, items, idempotencyKey)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    checkoutInProgress = false,
                    completedSale = result.data
                )
                is ApiResult.Failure -> _state.value = _state.value.copy(
                    checkoutInProgress = false,
                    checkoutError = result.error.userMessage()
                )
            }
        }
    }

    /**
     * Called by the UI once it has navigated away. The ViewModel is Activity-scoped,
     * so it survives the trip to the success screen — the basket has to be reset
     * here or the sold quantities would still be selected on return.
     */
    fun saleHandled() {
        _state.value = _state.value.copy(
            completedSale = null,
            quantities = _state.value.categories.associate { it.category to 0 },
            checkoutError = null
        )
        idempotencyKey = UUID.randomUUID().toString()
    }

    /**
     * Clears the stored session. MainActivity watches the session flow and drops
     * back to login on its own, so nothing else has to be navigated here.
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            // The ViewModel is Activity-scoped: drop the basket and the loaded
            // event so the next operator does not inherit this one's selection.
            eventId = 0
            _state.value = TicketsUiState(
                currency = ServiceLocator.sessionStore.cachedSession()?.currency ?: "INR"
            )
        }
    }
}
