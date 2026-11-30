package com.app.tixelise.core.network

import com.app.tixelise.BuildConfig
import com.app.tixelise.data.session.SessionStore
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * The ONE place in the app that knows the API host. Everything else uses the
 * paths declared on [TixeliseApi], so changing BuildConfig.API_BASE_URL (which
 * comes from gradle.properties) re-points every endpoint at once.
 */
object ApiProvider {

    val baseUrl: String = BuildConfig.API_BASE_URL

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
        redactHeader("Authorization")
    }

    fun create(sessionStore: SessionStore): TixeliseApi {
        // Token refresh only: no auth interceptor and no authenticator, so a 401
        // while refreshing can never recurse.
        val refreshApi = buildRetrofit(
            sessionStore = sessionStore,
            withAuth = false,
            tokenAuthenticator = null
        ).create(TixeliseApi::class.java)

        return buildRetrofit(
            sessionStore = sessionStore,
            withAuth = true,
            tokenAuthenticator = TokenAuthenticator(sessionStore, refreshApi)
        ).create(TixeliseApi::class.java)
    }

    private fun buildRetrofit(
        sessionStore: SessionStore,
        withAuth: Boolean,
        tokenAuthenticator: Authenticator?
    ): Retrofit {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .apply {
                if (withAuth) {
                    addInterceptor(AuthInterceptor { sessionStore.cachedSession()?.accessToken })
                }
                if (tokenAuthenticator != null) authenticator(tokenAuthenticator)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
