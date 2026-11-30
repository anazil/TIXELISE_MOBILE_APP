package com.app.tixelise.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.tixelise.core.network.dto.LoginResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val role: String,
    val tenantId: Int,
    val tenantCode: String,
    val tenantName: String,
    val timezone: String,
    val currency: String
)

/**
 * Holds the login session (API_FLOW.md §2). A till signs in once and stays signed
 * in for a year, so the tokens are persisted and never exported (see backup rules).
 *
 * [cachedSession] is a non-suspending snapshot for the OkHttp interceptors.
 */
class SessionStore(private val context: Context) {

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    @Volatile
    private var cached: Session? = null

    /** Loads a persisted session once at startup. */
    suspend fun restore() {
        val prefs = context.sessionDataStore.data.first()
        val access = prefs[Keys.ACCESS] ?: return
        val refresh = prefs[Keys.REFRESH] ?: return

        val restored = Session(
            accessToken = access,
            refreshToken = refresh,
            role = prefs[Keys.ROLE] ?: "pos_staff",
            tenantId = prefs[Keys.TENANT_ID] ?: 0,
            tenantCode = prefs[Keys.TENANT_CODE] ?: "",
            tenantName = prefs[Keys.TENANT_NAME] ?: "",
            timezone = prefs[Keys.TIMEZONE] ?: "Asia/Kolkata",
            currency = prefs[Keys.CURRENCY] ?: "INR"
        )
        publish(restored)
    }

    fun cachedSession(): Session? = cached

    suspend fun save(response: LoginResponse) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ACCESS] = response.access
            prefs[Keys.REFRESH] = response.refresh
            prefs[Keys.ROLE] = response.role
            prefs[Keys.TENANT_ID] = response.tenant.id
            prefs[Keys.TENANT_CODE] = response.tenant.code
            prefs[Keys.TENANT_NAME] = response.tenant.name
            prefs[Keys.TIMEZONE] = response.tenant.timezone
            prefs[Keys.CURRENCY] = response.tenant.currency
        }
        publish(
            Session(
                accessToken = response.access,
                refreshToken = response.refresh,
                role = response.role,
                tenantId = response.tenant.id,
                tenantCode = response.tenant.code,
                tenantName = response.tenant.name,
                timezone = response.tenant.timezone,
                currency = response.tenant.currency
            )
        )
    }

    /** The refresh token rotates (§3) — both values must be replaced together. */
    suspend fun updateTokens(access: String, refresh: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ACCESS] = access
            prefs[Keys.REFRESH] = refresh
        }
        cached = cached?.copy(accessToken = access, refreshToken = refresh)
        _session.value = cached
    }

    suspend fun clear() {
        context.sessionDataStore.edit { prefs -> prefs.clear() }
        publish(null)
    }

    private fun publish(value: Session?) {
        cached = value
        _session.value = value
    }

    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val ROLE = stringPreferencesKey("role")
        val TENANT_ID = intPreferencesKey("tenant_id")
        val TENANT_CODE = stringPreferencesKey("tenant_code")
        val TENANT_NAME = stringPreferencesKey("tenant_name")
        val TIMEZONE = stringPreferencesKey("timezone")
        val CURRENCY = stringPreferencesKey("currency")
    }
}
