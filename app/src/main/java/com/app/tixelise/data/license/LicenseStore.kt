package com.app.tixelise.data.license

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.first

private val Context.licenseDataStore by preferencesDataStore(name = "license")

data class ActivatedLicense(
    val licenseKey: String,
    val clientId: String,
    val customerName: String,
    val expiryDate: String,
    val deviceId: String,
    val activatedAt: String
) {
    /**
     * The license server is not consulted on every launch, so the stored expiry
     * date is what decides whether an activation is still trusted.
     */
    fun isValid(today: LocalDate = LocalDate.now()): Boolean = try {
        !LocalDate.parse(expiryDate).isBefore(today)
    } catch (e: DateTimeParseException) {
        false
    }
}

class LicenseStore(context: Context) {

    private val dataStore = context.applicationContext.licenseDataStore

    @Volatile
    private var cached: ActivatedLicense? = null

    fun cached(): ActivatedLicense? = cached

    /** The activation that may skip the license screen; null when missing or expired. */
    fun cachedValid(): ActivatedLicense? = cached?.takeIf { it.isValid() }

    suspend fun restore() {
        val prefs = dataStore.data.first()
        val key = prefs[KEY_LICENSE_KEY].orEmpty()
        val clientId = prefs[KEY_CLIENT_ID].orEmpty()

        cached = if (key.isNotBlank() && clientId.isNotBlank()) {
            ActivatedLicense(
                licenseKey = key,
                clientId = clientId,
                customerName = prefs[KEY_CUSTOMER_NAME].orEmpty(),
                expiryDate = prefs[KEY_EXPIRY_DATE].orEmpty(),
                deviceId = prefs[KEY_DEVICE_ID].orEmpty(),
                activatedAt = prefs[KEY_ACTIVATED_AT].orEmpty()
            )
        } else {
            null
        }
    }

    suspend fun save(license: ActivatedLicense) {
        dataStore.edit { prefs ->
            prefs[KEY_LICENSE_KEY] = license.licenseKey
            prefs[KEY_CLIENT_ID] = license.clientId
            prefs[KEY_CUSTOMER_NAME] = license.customerName
            prefs[KEY_EXPIRY_DATE] = license.expiryDate
            prefs[KEY_DEVICE_ID] = license.deviceId
            prefs[KEY_ACTIVATED_AT] = license.activatedAt
        }
        cached = license
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
        cached = null
    }

    private companion object {
        val KEY_LICENSE_KEY = stringPreferencesKey("license_key")
        val KEY_CLIENT_ID = stringPreferencesKey("client_id")
        val KEY_CUSTOMER_NAME = stringPreferencesKey("customer_name")
        val KEY_EXPIRY_DATE = stringPreferencesKey("expiry_date")
        val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        val KEY_ACTIVATED_AT = stringPreferencesKey("activated_at")
    }
}
