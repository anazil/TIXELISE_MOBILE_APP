package com.app.tixelise.core.printer

import com.app.tixelise.core.network.dto.SaleResponse

/**
 * Everything a printer needs for one sale. [escPosSlips] is built lazily and only
 * used by transports that accept raw bytes (USB / tty); canvas printers such as
 * the UBX one lay out [sale] themselves.
 *
 * [header] and [footer] come from the tenant's ticket-print config; the defaults
 * keep printing working when that config call fails.
 */
class TicketDocument(
    val sale: SaleResponse,
    val timezone: String,
    val header: String = DEFAULT_HEADER,
    val footer: String = DEFAULT_FOOTER
) {
    val escPosSlips: List<ByteArray> by lazy {
        EscPosTicketBuilder.build(sale, timezone, header, footer)
    }

    companion object {
        const val DEFAULT_HEADER = "TIXELISE"
        const val DEFAULT_FOOTER = "Inclusive of GST & taxes"
    }
}
