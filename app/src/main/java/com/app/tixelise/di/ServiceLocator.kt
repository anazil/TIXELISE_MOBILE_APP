package com.app.tixelise.di

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.app.tixelise.core.network.ActivationProvider
import com.app.tixelise.core.network.ApiProvider
import com.app.tixelise.core.network.TixeliseApi
import com.app.tixelise.core.printer.TicketPrinter
import com.app.tixelise.core.printer.ubx.UrovoTicketPrinter
import com.app.tixelise.data.license.LicenseStore
import com.app.tixelise.data.repository.AuthRepository
import com.app.tixelise.data.repository.EventsRepository
import com.app.tixelise.data.repository.LicenseRepository
import com.app.tixelise.data.repository.ReportsRepository
import com.app.tixelise.data.repository.SalesRepository
import com.app.tixelise.data.session.SessionStore
import kotlinx.coroutines.runBlocking

/**
 * Manual dependency container (no DI framework yet): created once in
 * [com.app.tixelise.TixeliseApp], read by no-argument ViewModels.
 */
object ServiceLocator {

    private var api: TixeliseApi? = null

    lateinit var sessionStore: SessionStore
        private set

    lateinit var licenseStore: LicenseStore
        private set

    /** Stable per app-install on this terminal; sent to the license server. */
    private lateinit var deviceId: String

    /** Human readable label the license server stores, e.g. "TVS i9200". */
    private lateinit var deviceName: String

    val authRepository: AuthRepository by lazy { AuthRepository(requireApi(), sessionStore) }
    val eventsRepository: EventsRepository by lazy { EventsRepository(requireApi()) }
    val salesRepository: SalesRepository by lazy { SalesRepository(requireApi()) }
    val reportsRepository: ReportsRepository by lazy { ReportsRepository(requireApi()) }

    val licenseRepository: LicenseRepository by lazy {
        LicenseRepository(
            api = ActivationProvider.create(),
            store = licenseStore,
            deviceId = deviceId,
            deviceName = deviceName
        )
    }

    /**
     * Prints on the terminal's built-in 58 mm head through the UBX/USDK firmware
     * class (reflection, no vendor JAR). Reports itself unavailable on devices
     * without that class, e.g. the emulator.
     */
    val ticketPrinter: TicketPrinter by lazy { UrovoTicketPrinter() }

    fun init(context: Context) {
        if (::sessionStore.isInitialized) return
        sessionStore = SessionStore(context.applicationContext)
        licenseStore = LicenseStore(context.applicationContext)
        deviceId = Settings.Secure
            .getString(context.applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
            .orEmpty()
        deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            .ifBlank { "POS Terminal" }
        api = ApiProvider.create(sessionStore)
        // Restore the persisted till session and license before the first
        // composition: the login gate and the auth interceptor both need them.
        runBlocking {
            sessionStore.restore()
            licenseStore.restore()
        }
        // Bind the printer at startup so detection (or its absence) is visible in
        // logcat instead of only surfacing on the first sale.
        Log.i("ServiceLocator", "printer available=${ticketPrinter.isAvailable}")
    }

    private fun requireApi(): TixeliseApi =
        requireNotNull(api) { "ServiceLocator.init() must be called in Application.onCreate()" }
}
