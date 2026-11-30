package com.app.tixelise.core.network

import com.app.tixelise.core.network.dto.LicenseListingResponse
import com.app.tixelise.core.network.dto.LicenseRegisterRequest
import com.app.tixelise.core.network.dto.LicenseRegisterResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * License server: a different host with its own envelope
 * ({ "success": ..., "error": "..." }), so no bearer token and no 401 refresh.
 * Same rule as [TixeliseApi]: relative paths only, never a leading slash.
 */
interface ActivationApi {

    @GET(".")
    suspend fun listing(): LicenseListingResponse

    /** Returns [Response] because 4xx bodies still carry the server's error text. */
    @POST("license/register/")
    suspend fun register(@Body body: LicenseRegisterRequest): Response<LicenseRegisterResponse>
}
