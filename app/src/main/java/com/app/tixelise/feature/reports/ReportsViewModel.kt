package com.app.tixelise.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.dto.StaffSalesResponse
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Quick, crash-free date ranges. Each maps to a `date_from` / `date_to` pair. */
enum class DatePreset { Today, Yesterday, Last7, ThisMonth }

/**
 * [loading] is the full-screen first load / filter change; [refreshing] is a
 * pull-to-refresh that keeps the current list on screen while it re-fetches.
 * [dateFrom] / [dateTo] are ISO `YYYY-MM-DD`; both null means "today" (server default).
 */
data class ReportsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val report: StaffSalesResponse? = null,
    val error: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val filterLabel: String = "Today"
)

class ReportsViewModel : ViewModel() {

    private val reportsRepository = ServiceLocator.reportsRepository

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    init {
        load()
    }

    /**
     * Applies a preset range and reloads. Dates are computed in the tenant's
     * timezone so they line up with how the server resolves the range. "Today"
     * sends no params at all, which the server already defines as today.
     */
    fun applyPreset(preset: DatePreset) {
        val today = LocalDate.now(tenantZone())
        val (from, to, label) = when (preset) {
            DatePreset.Today -> Triple(null, null, "Today")
            DatePreset.Yesterday -> {
                val day = today.minusDays(1).toString()
                Triple(day, day, "Yesterday")
            }
            DatePreset.Last7 -> Triple(today.minusDays(6).toString(), today.toString(), "Last 7 days")
            DatePreset.ThisMonth -> Triple(today.withDayOfMonth(1).toString(), today.toString(), "This month")
        }
        _state.value = _state.value.copy(dateFrom = from, dateTo = to, filterLabel = label)
        load()
    }

    /** Full-screen load used on first entry and whenever the filter changes. */
    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            fetch()
        }
    }

    /** Pull-to-refresh: keeps the existing rows visible behind the spinner. */
    fun refresh() {
        val current = _state.value
        if (current.loading || current.refreshing) return
        viewModelScope.launch {
            _state.value = current.copy(refreshing = true, error = null)
            fetch()
        }
    }

    private suspend fun fetch() {
        val snapshot = _state.value
        when (val result = reportsRepository.staffSales(snapshot.dateFrom, snapshot.dateTo)) {
            is ApiResult.Success -> _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                report = result.data,
                error = null
            )
            is ApiResult.Failure -> _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                error = result.error.userMessage()
            )
        }
    }

    private fun tenantZone(): ZoneId = runCatching {
        ZoneId.of(ServiceLocator.sessionStore.cachedSession()?.timezone ?: "Asia/Kolkata")
    }.getOrElse { ZoneId.systemDefault() }
}
