package com.app.tixelise.core.printer.ubx

import com.app.tixelise.core.printer.PrintResult
import com.app.tixelise.core.printer.TicketDocument
import com.app.tixelise.core.printer.TicketPrinter
import com.app.tixelise.core.util.DateTimeFormatterUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Prints one receipt per sale on the TVS i9200 / UBX 58 mm printer through the
 * firmware's canvas API. A sale of five tickets is a single page: category totals
 * plus the number of the last ticket issued, not one slip per ticket.
 */
class UrovoTicketPrinter : TicketPrinter {

    private val device = UrovoPrinterDevice()

    override val isAvailable: Boolean get() = device.isAvailable

    override suspend fun print(document: TicketDocument): PrintResult = withContext(Dispatchers.IO) {
        if (!device.isAvailable) {
            return@withContext PrintResult.Failure("Printer not found on this device.")
        }

        val page = receipt(document)
        val code = device.printPage(page.ops, PAPER_WIDTH, page.height)
        if (code != 0) {
            return@withContext PrintResult.Failure(
                "Print error (code $code) — check the roll and tap Reprint."
            )
        }

        PrintResult.Success
    }

    private fun receipt(document: TicketDocument): Page {
        val sale = document.sale
        val ops = mutableListOf<PrinterTextOp>()
        var y = TOP_MARGIN

        fun add(text: String, size: Int, bold: Boolean = false, x: Int = MARGIN) {
            ops += PrinterTextOp(text, x, y, size, bold)
            y += lineHeight(size)
        }

        // Left text with the amount pushed to the right edge of the roll.
        fun row(left: String, right: String, size: Int, bold: Boolean = false) {
            ops += PrinterTextOp(left, MARGIN, y, size, bold)
            if (right.isNotBlank()) {
                ops += PrinterTextOp(right, rightAlignedX(right, size), y, size, bold)
            }
            y += lineHeight(size)
        }

        fun rule() = add("-".repeat(SEPARATOR_CHARS), 12)

        val headerSize = fitHeaderSize(document.header)
        add(document.header, headerSize, bold = true, x = centeredX(document.header, headerSize))
        rule()

        wrap(sale.eventName.ifBlank { "Event" }, EVENT_CHARS).forEach { add(it, 24, bold = true) }
        if (sale.createdAt.isNotBlank()) {
            add(DateTimeFormatterUtil.issueTime(sale.createdAt, document.timezone), 18)
        }
        add("Sale: ${sale.saleReference}", 18)
        rule()

        if (sale.items.isNotEmpty()) {
            sale.items.forEach { item ->
                row("${item.categoryName.uppercase()} x ${item.quantity}", "Rs. ${item.lineTotal}", 20)
            }
        } else {
            // Older sales may arrive without items[]; the tickets still carry the category.
            sale.tickets.groupBy { it.categoryName }.forEach { (name, tickets) ->
                row("${name.uppercase()} x ${tickets.size}", "", 20)
            }
        }

        rule()
        row("TOTAL", "Rs. ${sale.grossTotal}", 24, bold = true)
        rule()

        // Only the last sequenced ticket is printed: one code, not one per ticket.
        sale.tickets.maxByOrNull { it.sequenceNumber }?.let { ticket ->
            add("Ticket", 18, bold = true)
            wrap(ticket.ticketCode.ifBlank { sale.saleReference }, CODE_CHARS)
                .forEach { add(it, 14) }
        }
        add(document.footer, 16)

        // Trailing blank space feeds the paper past the tear bar / cutter.
        return Page(ops = ops, height = maxOf(MIN_PAGE_HEIGHT, y + BOTTOM_FEED))
    }

    private data class Page(val ops: List<PrinterTextOp>, val height: Int)

    /** Greedy wrap; hard-breaks tokens longer than the roll (ticket codes). */
    private fun wrap(text: String, width: Int): List<String> {
        if (text.isBlank()) return emptyList()

        val lines = mutableListOf<String>()
        val current = StringBuilder()

        for (word in text.split(' ')) {
            if (word.length > width) {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    current.clear()
                }
                var rest = word
                while (rest.length > width) {
                    lines += rest.substring(0, width)
                    rest = rest.substring(width)
                }
                current.append(rest)
                continue
            }
            if (current.isNotEmpty() && current.length + word.length + 1 > width) {
                lines += current.toString()
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }

        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }

    private fun lineHeight(size: Int): Int = size + 10

    /** Keeps a long custom header on one line by shrinking it until it fits. */
    private fun fitHeaderSize(text: String): Int {
        var size = 26
        while (size > 16 && text.length * size * CHAR_WIDTH_RATIO > PAPER_WIDTH - 2 * MARGIN) {
            size -= 2
        }
        return size
    }

    /** Both printer fonts and font sizes differ, so centring is estimated. */
    private fun centeredX(text: String, size: Int): Int =
        ((PAPER_WIDTH - text.length * size * CHAR_WIDTH_RATIO) / 2).toInt().coerceAtLeast(0)

    /** Estimated end of the right-hand amount, so it hugs the right margin. */
    private fun rightAlignedX(right: String, size: Int): Int =
        (PAPER_WIDTH - MARGIN - right.length * size * CHAR_WIDTH_RATIO)
            .toInt()
            .coerceAtLeast(MARGIN)

    private companion object {
        const val PAPER_WIDTH = 384        // 58 mm roll, 203 dpi
        const val MARGIN = 10
        const val TOP_MARGIN = 24
        const val BOTTOM_FEED = 140
        const val MIN_PAGE_HEIGHT = 580
        const val EVENT_CHARS = 38
        const val CODE_CHARS = 44
        const val SEPARATOR_CHARS = 58
        const val CHAR_WIDTH_RATIO = 0.55f
    }
}
