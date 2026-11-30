package com.app.tixelise.feature.license

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.data.license.ActivatedLicense
import com.app.tixelise.data.repository.LicenseActivationResult
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LicenseUiState(
    val key: String = "",
    val loading: Boolean = false,
    val error: String = "",
    val activated: ActivatedLicense? = null
) {
    val canSubmit: Boolean get() = !loading && key.count { it.isLetterOrDigit() } == 16
}

class LicenseViewModel : ViewModel() {

    private val repository = ServiceLocator.licenseRepository

    private val _state = MutableStateFlow(LicenseUiState())
    val state: StateFlow<LicenseUiState> = _state.asStateFlow()

    fun onKeyChange(value: String) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(key = formatKey(value), error = "")
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return

        viewModelScope.launch {
            _state.value = current.copy(loading = true, error = "")
            _state.value = when (val result = repository.activate(current.key)) {
                is LicenseActivationResult.Activated -> LicenseUiState(
                    key = _state.value.key,
                    loading = false,
                    activated = result.license
                )

                is LicenseActivationResult.Rejected -> _state.value.copy(
                    loading = false,
                    error = result.message
                )
            }
        }
    }

    /** Keeps the field as XXXX-XXXX-XXXX-XXXX while typing. */
    private fun formatKey(value: String): String {
        val raw = value.uppercase().filter { it.isLetterOrDigit() }.take(16)
        return raw.chunked(4).joinToString("-")
    }
}
