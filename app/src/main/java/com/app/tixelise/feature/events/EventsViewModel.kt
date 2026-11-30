package com.app.tixelise.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.dto.EventDto
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EventsUiState {
    data object Loading : EventsUiState
    data class Success(val events: List<EventDto>) : EventsUiState
    data class Error(val message: String) : EventsUiState
}

class EventsViewModel : ViewModel() {

    private val eventsRepository = ServiceLocator.eventsRepository

    private val _state = MutableStateFlow<EventsUiState>(EventsUiState.Loading)
    val state: StateFlow<EventsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = EventsUiState.Loading
            _state.value = when (val result = eventsRepository.events()) {
                is ApiResult.Success -> EventsUiState.Success(result.data)
                is ApiResult.Failure -> EventsUiState.Error(result.error.userMessage())
            }
        }
    }
}
