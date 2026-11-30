package com.app.tixelise.core.network

import okhttp3.Interceptor
import okhttp3.Response

/** Adds the Bearer token from the cached session to every authenticated call. */
class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header("Authorization") != null) return chain.proceed(request)

        val token = tokenProvider()
        val authorized = if (token.isNullOrBlank()) {
            request
        } else {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(authorized)
    }
}
