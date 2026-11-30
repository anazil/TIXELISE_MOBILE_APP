package com.app.tixelise.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LicenseListingResponse(
    val success: Boolean = false,
    @SerialName("project_name") val projectName: String = "",
    val customers: List<LicenseCustomer> = emptyList()
)

@Serializable
data class LicenseCustomer(
    @SerialName("customer_name") val customerName: String = "",
    @SerialName("client_id") val clientId: String = "",
    @SerialName("license_key") val licenseKey: String = "",
    @SerialName("package") val packageName: String = "",
    val modules: List<LicenseModule> = emptyList(),
    @SerialName("license_summary") val licenseSummary: LicenseSummary = LicenseSummary(),
    @SerialName("license_validity") val licenseValidity: LicenseValidity = LicenseValidity(),
    val status: String = ""
)

@Serializable
data class LicenseModule(
    @SerialName("module_name") val moduleName: String = "",
    @SerialName("module_code") val moduleCode: String = ""
)

@Serializable
data class LicenseSummary(
    @SerialName("registered_devices") val registeredDevices: Int = 0,
    @SerialName("max_devices") val maxDevices: Int = 0
)

@Serializable
data class LicenseValidity(
    @SerialName("expiry_date") val expiryDate: String = "",
    @SerialName("remaining_days") val remainingDays: Int = 0,
    @SerialName("is_expired") val isExpired: Boolean = false
)

/**
 * Confirmed against the server: license_key, device_id and device_name are all
 * required; the reply is { success, error } even on 4xx.
 */
@Serializable
data class LicenseRegisterRequest(
    @SerialName("license_key") val licenseKey: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("device_name") val deviceName: String
)

@Serializable
data class LicenseRegisterResponse(
    val success: Boolean = false,
    val error: String = ""
)
