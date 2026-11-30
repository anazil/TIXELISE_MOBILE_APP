package com.app.tixelise.data.repository

import com.app.tixelise.core.network.ActivationApi
import com.app.tixelise.core.network.dto.LicenseRegisterRequest
import com.app.tixelise.core.network.dto.LicenseRegisterResponse
import com.app.tixelise.data.license.ActivatedLicense
import com.app.tixelise.data.license.LicenseStore
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.Response

sealed interface LicenseActivationResult {
    data class Activated(val license: ActivatedLicense) : LicenseActivationResult
    data class Rejected(val message: String) : LicenseActivationResult
}

/**
 * Validates a key against the license listing, registers the device, then keeps
 * the activation locally so the gate is skipped on every later launch.
 */
class LicenseRepository(
    private val api: ActivationApi,
    private val store: LicenseStore,
    private val deviceId: String,
    private val deviceName: String
) {

    private val json = Json { ignoreUnknownKeys = true }

    fun cachedValid(): ActivatedLicense? = store.cachedValid()

    suspend fun activate(input: String): LicenseActivationResult {
        val key = normalizeKey(input)
        if (key.count { it.isLetterOrDigit() } != KEY_CHARACTERS) {
            return LicenseActivationResult.Rejected("Enter the full $KEY_CHARACTERS-character key.")
        }

        return try {
            val listing = api.listing()
            if (!listing.success) {
                return LicenseActivationResult.Rejected("The activation server returned an error.")
            }

            val customer = listing.customers.firstOrNull {
                it.licenseKey.equals(key, ignoreCase = true)
            } ?: return LicenseActivationResult.Rejected("This license key was not found.")

            if (!customer.status.equals("Active", ignoreCase = true)) {
                return LicenseActivationResult.Rejected(
                    "License is ${customer.status.ifBlank { "inactive" }}."
                )
            }

            val validity = customer.licenseValidity
            if (validity.isExpired || validity.remainingDays <= 0) {
                return LicenseActivationResult.Rejected(
                    "This license expired on ${validity.expiryDate}. Contact your provider."
                )
            }

            // The device must be registered before the license is trusted locally.
            val registration = api.register(
                LicenseRegisterRequest(
                    licenseKey = customer.licenseKey,
                    deviceId = deviceId,
                    deviceName = deviceName
                )
            ).payload()
            if (!registration.success) {
                return LicenseActivationResult.Rejected(
                    registration.error.ifBlank { "Device registration failed." }
                )
            }

            val license = ActivatedLicense(
                licenseKey = customer.licenseKey,
                clientId = customer.clientId,
                customerName = customer.customerName,
                expiryDate = validity.expiryDate,
                deviceId = deviceId,
                activatedAt = LocalDateTime.now().toString()
            )
            store.save(license)
            LicenseActivationResult.Activated(license)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LicenseActivationResult.Rejected(
                "Couldn't reach the activation server. Check the connection and try again."
            )
        }
    }

    /**
     * The server answers failures with 4xx but still sends { success, error }, so
     * the message has to be read from the error body instead of thrown away.
     */
    private fun Response<LicenseRegisterResponse>.payload(): LicenseRegisterResponse {
        body()?.let { return it }

        val raw = errorBody()?.string().orEmpty()
        return runCatching { json.decodeFromString<LicenseRegisterResponse>(raw) }
            .getOrElse {
                LicenseRegisterResponse(
                    success = false,
                    error = "Registration failed (HTTP ${code()})."
                )
            }
    }

    /** "v6s5 1e9l 33h1 bhc6" -> "V6S5-1E9L-33H1-BHC6" */
    private fun normalizeKey(input: String): String {
        val raw = input.uppercase().filter { it.isLetterOrDigit() }
        return if (raw.length == KEY_CHARACTERS) raw.chunked(4).joinToString("-") else raw
    }

    private companion object {
        const val KEY_CHARACTERS = 16
    }
}
