package com.app.tixelise.core.network

import com.app.tixelise.core.network.dto.RefreshRequest
import com.app.tixelise.data.session.SessionStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * API_FLOW.md §3: on a 401, refresh once, store both rotated tokens, replay the
 * request. If the refresh fails the session is dead and the user goes back to login.
 */
class TokenAuthenticator(
    private val sessionStore: SessionStore,
    private val refreshApi: TixeliseApi
) : Authenticator {

    private val refreshMutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Only token failures are recoverable here.
        if (response.request.header("Authorization") == null) return null
        // Already replayed once — never loop.
        if (response.priorResponse != null) return null

        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")

        return runBlocking {
            refreshMutex.withLock {
                val session = sessionStore.cachedSession()
                val currentAccess = session?.accessToken

                // Another call refreshed while this one was in flight.
                if (!currentAccess.isNullOrBlank() && currentAccess != failedToken) {
                    return@withLock response.request.withToken(currentAccess)
                }

                val refreshToken = session?.refreshToken
                if (refreshToken.isNullOrBlank()) {
                    sessionStore.clear()
                    return@withLock null
                }

                val refreshed = runCatching { refreshApi.refresh(RefreshRequest(refreshToken)) }.getOrNull()
                if (refreshed == null) {
                    sessionStore.clear()
                    null
                } else {
                    sessionStore.updateTokens(refreshed.access, refreshed.refresh)
                    response.request.withToken(refreshed.access)
                }
            }
        }
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()
}
