package com.app.tixelise.core.printer

/** Outcome of handing built ESC/POS bytes to a transport. */
sealed interface PrintResult {
    data object Success : PrintResult
    data class Failure(val message: String) : PrintResult
}

/** What the sale-success screen renders while/after printing. */
sealed interface PrintStatus {
    data object Printing : PrintStatus
    data object Printed : PrintStatus
    data class Failed(val message: String) : PrintStatus
}

/**
 * Transport-agnostic printer. Canvas printers (UBX) draw from the document's sale
 * data; raw-byte transports use [TicketDocument.escPosSlips]. Either way the sale
 * flow and ticket content live outside the transport.
 */
interface TicketPrinter {
    /** False when this build/hardware cannot print (e.g. emulator, no firmware class). */
    val isAvailable: Boolean

    suspend fun print(document: TicketDocument): PrintResult
}
