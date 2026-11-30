package com.app.tixelise.core.printer

import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.util.DateTimeFormatterUtil
import java.io.ByteArrayOutputStream

/**
 * Builds the 58 mm ESC/POS bytes for one sale receipt: category totals, the sale
 * total and the number of the last ticket issued. Pure byte building — no Android
 * or vendor types — so it stays unit-testable and transport-independent.
 */
object EscPosTicketBuilder {

    private const val LINE_WIDTH = 32   // 58 mm roll, Font A (32 chars / 384 dots)
    private const val ESC = 0x1B
    private const val GS = 0x1D

    fun build(
        sale: SaleResponse,
        timezone: String,
        header: String,
        footer: String
    ): List<ByteArray> = listOf(receipt(sale, timezone, header, footer))

    private fun receipt(sale: SaleResponse, timezone: String, header: String, footer: String): ByteArray {
        val out = ByteArrayOutputStream()

        out.cmd(ESC, 0x40)                 // initialise
        out.cmd(ESC, 0x61, 0x01)           // centre
        if (header.length <= 16) out.cmd(GS, 0x21, 0x11)   // double size only for short headers
        out.cmd(ESC, 0x45, 0x01)           // bold
        out.text("$header\n")
        out.cmd(GS, 0x21, 0x00)            // normal size
        out.cmd(ESC, 0x45, 0x00)

        out.text(wrap(sale.eventName.ifBlank { "Event" }, LINE_WIDTH))
        out.text(line())

        out.cmd(ESC, 0x61, 0x00)           // left
        if (sale.createdAt.isNotBlank()) {
            out.text("${DateTimeFormatterUtil.issueTime(sale.createdAt, timezone)}\n")
        }
        out.text("Sale: ${sale.saleReference}\n")
        out.text(line())

        if (sale.items.isNotEmpty()) {
            sale.items.forEach { item ->
                out.text(row("${item.categoryName.uppercase()} x ${item.quantity}", "Rs. ${item.lineTotal}") + "\n")
            }
        } else {
            // Older sales may arrive without items[]; the tickets still carry the category.
            sale.tickets.groupBy { it.categoryName }.forEach { (name, tickets) ->
                out.text(row("${name.uppercase()} x ${tickets.size}", "") + "\n")
            }
        }

        out.text(line())
        out.cmd(ESC, 0x45, 0x01)           // bold total
        out.text(row("TOTAL", "Rs. ${sale.grossTotal}") + "\n")
        out.cmd(ESC, 0x45, 0x00)
        out.text(line())

        // Only the last sequenced ticket is printed: one code, not one per ticket.
        sale.tickets.maxByOrNull { it.sequenceNumber }?.let { ticket ->
            out.cmd(ESC, 0x45, 0x01)
            out.text("Ticket\n")
            out.cmd(ESC, 0x45, 0x00)
            out.text(wrap(ticket.ticketCode.ifBlank { sale.saleReference }, LINE_WIDTH))
        }
        out.text("$footer\n\n")

        out.cmd(ESC, 0x64, 0x03)           // feed 3 lines
        out.cmd(GS, 0x56, 0x00)            // full cut (ignored on tear-bar printers)
        return out.toByteArray()
    }

    private fun line(): String = "-".repeat(LINE_WIDTH) + "\n"

    /** Left label, amount pushed to the right edge of the roll. */
    private fun row(left: String, right: String): String {
        val gap = LINE_WIDTH - left.length - right.length
        return if (gap > 0) left + " ".repeat(gap) + right else "$left $right"
    }

    /** Greedy wrap; hard-breaks tokens longer than the roll (ticket codes). */
    private fun wrap(text: String, width: Int): String {
        if (text.isBlank()) return "\n"

        val out = StringBuilder()
        var lineLength = 0

        for (word in text.split(' ')) {
            if (word.length > width) {
                if (lineLength > 0) {
                    out.append('\n')
                    lineLength = 0
                }
                var rest = word
                while (rest.length > width) {
                    out.append(rest, 0, width).append('\n')
                    rest = rest.substring(width)
                }
                out.append(rest)
                lineLength = rest.length
                continue
            }

            if (lineLength > 0 && lineLength + word.length + 1 > width) {
                out.append('\n')
                lineLength = 0
            }
            if (lineLength > 0) {
                out.append(' ')
                lineLength++
            }
            out.append(word)
            lineLength += word.length
        }

        return out.append('\n').toString()
    }

    private fun ByteArrayOutputStream.cmd(vararg bytes: Int) {
        bytes.forEach { write(it) }
    }

    private fun ByteArrayOutputStream.text(value: String) {
        write(value.toByteArray(Charsets.ISO_8859_1))
    }
}
