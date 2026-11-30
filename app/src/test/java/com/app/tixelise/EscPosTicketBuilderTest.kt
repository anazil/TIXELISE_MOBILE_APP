package com.app.tixelise

import com.app.tixelise.core.network.dto.SaleItemResponse
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.network.dto.TicketDto
import com.app.tixelise.core.printer.EscPosTicketBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EscPosTicketBuilderTest {

    private val sale = SaleResponse(
        id = 88,
        saleReference = "EV004-S-1A2B3C4D",
        eventName = "Sunburn Arena Night",
        status = "completed",
        grossTotal = "1497.00",
        currency = "INR",
        items = listOf(
            SaleItemResponse(
                category = 12,
                categoryName = "Adult",
                quantity = 2,
                unitPrice = "499.00",
                lineTotal = "998.00"
            ),
            SaleItemResponse(
                category = 13,
                categoryName = "Child",
                quantity = 1,
                unitPrice = "499.00",
                lineTotal = "499.00"
            )
        ),
        tickets = listOf(
            ticket("t1", "Adult", 1, "000001"),
            ticket("t2", "Adult", 2, "000002"),
            ticket("t3", "Child", 3, "000003")
        ),
        createdAt = "2026-11-01T09:30:00Z"
    )

    @Test
    fun `one receipt per sale, initialised, double height header, cut`() {
        val slips = EscPosTicketBuilder.build(sale, "Asia/Kolkata", "TIXELISE", "Inclusive of GST & taxes")

        // A sale of three tickets is still a single slip.
        assertEquals(1, slips.size)

        val bytes = slips.single().map { it.toInt() and 0xFF }
        assertEquals("ESC @ init", listOf(0x1B, 0x40), bytes.take(2))
        assertTrue("GS ! double height", bytes.containsSequence(0x1D, 0x21, 0x11))
        assertEquals("GS V cut", listOf(0x1D, 0x56, 0x00), bytes.takeLast(3))
    }

    @Test
    fun `receipt totals each category and prints only the latest ticket code`() {
        val text = EscPosTicketBuilder.build(sale, "Asia/Kolkata", "TIXELISE", "Inclusive of GST & taxes")
            .first()
            .toString(Charsets.ISO_8859_1)

        assertTrue(text.contains("TIXELISE"))
        assertTrue(text.contains("Sunburn Arena Night"))
        assertTrue(text.contains("Sale: EV004-S-1A2B3C4D"))

        // Category totals, not one block per ticket.
        assertTrue(text.contains("ADULT x 2"))
        assertTrue(text.contains("CHILD x 1"))
        assertTrue(text.contains("998.00"))
        assertTrue(text.contains("499.00"))
        assertTrue(text.contains("TOTAL"))
        assertTrue(text.contains("1497.00"))
        assertTrue(text.contains("Inclusive of GST & taxes"))

        // Only the highest sequence number is listed, even when wrapped.
        val flattened = text.replace("\n", "")
        val lastTicket = sale.tickets.maxByOrNull { it.sequenceNumber }!!
        assertTrue("missing ${lastTicket.ticketCode}", flattened.contains(lastTicket.ticketCode))
        sale.tickets.dropLast(1).forEach {
            assertTrue("unexpected ${it.ticketCode}", !flattened.contains(it.ticketCode))
        }
    }

    @Test
    fun `no printed line is wider than the roll`() {
        val text = EscPosTicketBuilder.build(sale, "Asia/Kolkata", "TIXELISE", "Inclusive of GST & taxes")
            .first()
            .toString(Charsets.ISO_8859_1)

        printable(text).split('\n').filter { it.isNotBlank() }.forEach { line ->
            assertTrue("line fits 32 chars ($line)", line.length <= 32)
        }
    }

    /** Drops ESC/POS command bytes so only what reaches the paper is measured. */
    private fun printable(text: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            when (text[i]) {
                '\u001B' -> i += if (i + 1 < text.length && text[i + 1] == '@') 2 else 3
                '\u001D' -> i += 3
                else -> out.append(text[i++])
            }
        }
        return out.toString()
    }

    private fun ticket(id: String, categoryName: String, sequence: Int, suffix: String) = TicketDto(
        id = id,
        ticketCode = "EV004-ST012-EV004-20261101T093000Z-$suffix",
        categoryName = categoryName,
        sequenceNumber = sequence,
        status = "issued",
        issuedAt = "2026-11-01T09:30:00Z"
    )

    private fun List<Int>.containsSequence(vararg sequence: Int): Boolean =
        windowed(sequence.size).any { it == sequence.toList() }
}
