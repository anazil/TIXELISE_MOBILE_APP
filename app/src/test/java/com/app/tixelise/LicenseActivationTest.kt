package com.app.tixelise

import com.app.tixelise.core.network.dto.LicenseListingResponse
import com.app.tixelise.core.network.dto.LicenseRegisterRequest
import com.app.tixelise.data.license.ActivatedLicense
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseActivationTest {

    private val json = Json { ignoreUnknownKeys = true }

    /** Trimmed copy of the live listing payload for this project. */
    private val listingPayload = """
        {
          "success": true,
          "project_name": "Tixelise",
          "packages": [{"package_name": "Tixelise", "days_limit": 365, "users_count": 0}],
          "demo_licenses": [],
          "customers": [
            {
              "customer_name": "TASK MOBILE APPLICATION",
              "client_id": "OCUWOT7VR8YJU",
              "license_key": "V6S5-1E9L-33H1-BHC6",
              "package": "Tixelise",
              "modules": [{"module_name": "Tixelise", "module_code": "MOD090"}],
              "license_summary": {"registered_devices": 0, "max_devices": 5},
              "license_validity": {
                "expiry_date": "2027-10-26",
                "remaining_days": 359,
                "is_expired": false
              },
              "registered_devices": [],
              "status": "Active"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `listing payload decodes into the customer license`() {
        val listing = json.decodeFromString<LicenseListingResponse>(listingPayload)

        assertTrue(listing.success)
        assertEquals("Tixelise", listing.projectName)

        val customer = listing.customers.single()
        assertEquals("TASK MOBILE APPLICATION", customer.customerName)
        assertEquals("OCUWOT7VR8YJU", customer.clientId)
        assertEquals("V6S5-1E9L-33H1-BHC6", customer.licenseKey)
        assertEquals("Active", customer.status)
        assertFalse(customer.licenseValidity.isExpired)
        assertEquals("2027-10-26", customer.licenseValidity.expiryDate)
        assertEquals(359, customer.licenseValidity.remainingDays)
        assertEquals(5, customer.licenseSummary.maxDevices)
        assertEquals("MOD090", customer.modules.single().moduleCode)
    }

    @Test
    fun `an empty listing yields no customer to activate`() {
        val listing = json.decodeFromString<LicenseListingResponse>(
            """{"success": true, "project_name": "Tixelise", "customers": []}"""
        )

        assertTrue(listing.success)
        assertTrue(listing.customers.isEmpty())
    }

    @Test
    fun `register request carries the license key and device identity`() {
        val body = json.encodeToString(
            LicenseRegisterRequest(
                licenseKey = "V6S5-1E9L-33H1-BHC6",
                deviceId = "android-id",
                deviceName = "TVS i9200"
            )
        )

        assertEquals(
            """{"license_key":"V6S5-1E9L-33H1-BHC6","device_id":"android-id","device_name":"TVS i9200"}""",
            body
        )
    }

    @Test
    fun `cached activation expires on the day after expiry_date`() {
        val license = ActivatedLicense(
            licenseKey = "V6S5-1E9L-33H1-BHC6",
            clientId = "OCUWOT7VR8YJU",
            customerName = "TASK MOBILE APPLICATION",
            expiryDate = "2027-10-26",
            deviceId = "device",
            activatedAt = "2026-11-01T10:00"
        )

        assertTrue(license.isValid(LocalDate.of(2026, 11, 1)))
        assertTrue(license.isValid(LocalDate.of(2027, 10, 26)))
        assertFalse(license.isValid(LocalDate.of(2027, 10, 27)))
        // A license without a parseable date cannot be trusted offline.
        assertFalse(license.copy(expiryDate = "").isValid(LocalDate.of(2026, 11, 1)))
    }
}
