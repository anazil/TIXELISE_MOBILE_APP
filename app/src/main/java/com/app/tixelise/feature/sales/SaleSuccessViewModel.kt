package com.app.tixelise.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.printer.PrintResult
import com.app.tixelise.core.printer.PrintStatus
import com.app.tixelise.core.printer.TicketDocument
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SaleSuccessViewModel : ViewModel() {

    private val printer = ServiceLocator.ticketPrinter
    private val salesRepository = ServiceLocator.salesRepository

    private val _printState = MutableStateFlow<PrintStatus>(PrintStatus.Printing)
    val printState: StateFlow<PrintStatus> = _printState.asStateFlow()

    private var sale: SaleResponse? = null
    private var timezone: String = "Asia/Kolkata"
    private var printedSaleId: Int? = null

    fun prepare(sale: SaleResponse?, timezone: String) {
        if (sale == null) {
            _printState.value = PrintStatus.Failed("Sale details are unavailable.")
            return
        }
        this.sale = sale
        this.timezone = timezone

        // Survives recomposition and rotation: one automatic print per sale.
        if (printedSaleId == sale.id) return
        printedSaleId = sale.id
        printTicket()
    }

    /** Reprints the stored tickets[] — never creates a second sale. */
    fun reprint() {
        val current = sale ?: return
        printedSaleId = current.id
        printTicket()
    }

    private fun printTicket() {
        val current = sale ?: return

        viewModelScope.launch {
            _printState.value = PrintStatus.Printing

            if (!printer.isAvailable) {
                _printState.value = PrintStatus.Failed("No printer driver on this device yet.")
                return@launch
            }

            val (header, footer) = loadPrintConfig()
            val document = TicketDocument(
                sale = current,
                timezone = timezone,
                header = header,
                footer = footer
            )
            _printState.value = when (val result = printer.print(document)) {
                is PrintResult.Success -> PrintStatus.Printed
                is PrintResult.Failure -> PrintStatus.Failed(result.message)
            }
        }
    }

    /**
     * Tenant's custom receipt header/footer from /pos/ticket-print/. Best effort:
     * any failure or blank value falls back to the built-in defaults, so a config
     * outage never blocks printing a completed sale.
     */
    private suspend fun loadPrintConfig(): Pair<String, String> =
        when (val result = salesRepository.ticketPrintConfig()) {
            is ApiResult.Success -> {
                val config = result.data
                val header = config.header.ifBlank { TicketDocument.DEFAULT_HEADER }
                val footer = config.footer.ifBlank { TicketDocument.DEFAULT_FOOTER }
                header to footer
            }
            is ApiResult.Failure ->
                TicketDocument.DEFAULT_HEADER to TicketDocument.DEFAULT_FOOTER
        }
}
