package com.app.tixelise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.util.DateTimeFormatterUtil
import com.app.tixelise.di.ServiceLocator
import com.app.tixelise.feature.auth.LoginScreen
import com.app.tixelise.feature.events.EventSelectionScreen
import com.app.tixelise.feature.license.LicenseActivationScreen
import com.app.tixelise.feature.reports.ReportScreen
import com.app.tixelise.feature.sales.SaleSuccessScreen
import com.app.tixelise.feature.tickets.TicketSelectionScreen
import com.app.tixelise.ui.theme.TixeliseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TixeliseTheme(dynamicColor = false) {
                val sessionStore = ServiceLocator.sessionStore
                val session by sessionStore.session.collectAsStateWithLifecycle()
                val timezone = session?.timezone ?: "Asia/Kolkata"

                // First launch on an unlicensed terminal: activation gate before login.
                // Once activated (and not expired) the gate never shows again.
                var currentPage by rememberSaveable {
                    mutableStateOf(
                        when {
                            ServiceLocator.licenseStore.cachedValid() == null -> "license"
                            sessionStore.cachedSession() != null -> "events"
                            else -> "login"
                        }
                    )
                }
                var selectedEventId by rememberSaveable { mutableStateOf(-1) }
                var selectedEventName by rememberSaveable { mutableStateOf("") }
                var selectedEventDate by rememberSaveable { mutableStateOf("") }
                var lastSale by remember { mutableStateOf<SaleResponse?>(null) }
                var showExitConfirm by remember { mutableStateOf(false) }

                // Failed refresh / logout: always back to login, never to the gate.
                LaunchedEffect(session) {
                    if (session == null && currentPage != "login" && currentPage != "license") {
                        currentPage = "login"
                    }
                }

                BackHandler(enabled = currentPage != "login" && currentPage != "license") {
                    when (currentPage) {
                        "reports" -> currentPage = "tickets"
                        "sale_success" -> currentPage = "tickets"
                        "tickets" -> currentPage = "events"
                        // The event list is the root of the till, so back asks before
                        // closing the app instead of dropping the user to login.
                        else -> showExitConfirm = true
                    }
                }

                if (showExitConfirm) {
                    AlertDialog(
                        onDismissRequest = { showExitConfirm = false },
                        title = { Text(text = "Exit Tixelise?") },
                        text = { Text(text = "The app will close. Your signed-in session is kept.") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showExitConfirm = false
                                    finish()
                                }
                            ) {
                                Text(text = "Exit")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExitConfirm = false }) {
                                Text(text = "Cancel")
                            }
                        }
                    )
                }

                when (currentPage) {
                    "license" -> LicenseActivationScreen(
                        onActivated = { currentPage = "login" }
                    )

                    "events" -> EventSelectionScreen(
                        illustrationRes = R.drawable.event_illustration,
                        onEventClick = { event ->
                            selectedEventId = event.id
                            selectedEventName = event.name
                            selectedEventDate = DateTimeFormatterUtil.eventRange(
                                event.startAt,
                                event.endAt,
                                timezone
                            )
                            currentPage = "tickets"
                        }
                    )

                    "tickets" -> if (selectedEventId < 0) {
                        LaunchedEffect(Unit) { currentPage = "events" }
                    } else {
                        TicketSelectionScreen(
                            eventId = selectedEventId,
                            eventName = selectedEventName,
                            eventDate = selectedEventDate,
                            onBackClick = { currentPage = "events" },
                            onChangeEventClick = { currentPage = "events" },
                            onReportClick = { currentPage = "reports" },
                            onSaleCompleted = { sale ->
                                lastSale = sale
                                currentPage = "sale_success"
                            }
                        )
                    }

                    "reports" -> ReportScreen(
                        eventName = selectedEventName,
                        onBackClick = { currentPage = "tickets" }
                    )

                    "sale_success" -> SaleSuccessScreen(
                        sale = lastSale,
                        timezone = timezone,
                        onDoneClick = { currentPage = "tickets" }
                    )

                    else -> LoginScreen(
                        illustrationRes = R.drawable.login_illustration,
                        // The activated license owns the tenant: prefill its client id.
                        initialTenantCode = ServiceLocator.licenseStore.cachedValid()?.clientId.orEmpty(),
                        onLoginSuccess = { currentPage = "events" }
                    )
                }
            }
        }
    }
}
