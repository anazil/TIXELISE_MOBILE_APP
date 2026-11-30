package com.app.tixelise.data.repository

import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.TixeliseApi
import com.app.tixelise.core.network.apiCall
import com.app.tixelise.core.network.dto.LoginRequest
import com.app.tixelise.data.session.SessionStore

class AuthRepository(
    private val api: TixeliseApi,
    private val sessionStore: SessionStore
) {

    /** API_FLOW.md §2 — persists both tokens plus the tenant on success. */
    suspend fun login(tenantCode: String, username: String, password: String): ApiResult<Unit> {
        val result = apiCall {
            api.login(
                LoginRequest(
                    tenantCode = tenantCode.trim(),
                    username = username.trim(),
                    password = password
                )
            )
        }
        return when (result) {
            is ApiResult.Success -> {
                sessionStore.save(result.data)
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> result
        }
    }

    suspend fun logout() {
        sessionStore.clear()
    }
}
