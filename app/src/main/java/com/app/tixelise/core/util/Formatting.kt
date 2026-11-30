package com.app.tixelise.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Money is a decimal string end to end; formatting never goes through Double. */
object MoneyFormatter {

    private val symbols = mapOf(
        "INR" to "₹",
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "AED" to "د.إ"
    )

    fun format(amount: String, currency: String): String {
        val value = amount.toBigDecimalOrNull() ?: return amount
        val symbol = symbols[currency] ?: "$currency "
        return "$symbol${value.setScale(2, RoundingMode.HALF_UP).toPlainString()}"
    }

    /** Display-only total; the server's gross_total is the authoritative figure. */
    fun total(lines: List<Pair<String, Int>>): String =
        lines.fold(BigDecimal.ZERO) { acc, (price, quantity) ->
            acc + (price.toBigDecimalOrNull() ?: BigDecimal.ZERO) * BigDecimal(quantity)
        }.setScale(2, RoundingMode.HALF_UP).toPlainString()
}

object DateTimeFormatterUtil {

    private val dayMonth = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
    private val dayMonthTime = DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH)

    /** "2026-12-20T13:30:00+00:00" x2 -> "20 Dec - 20 Dec 2026" in the tenant's zone. */
    fun eventRange(startAt: String, endAt: String, timezone: String): String {
        val zone = zone(timezone)
        val start = startAt.toZonedDateTime(zone) ?: return ""
        val end = endAt.toZonedDateTime(zone) ?: return ""
        return "${start.format(dayMonth)} - ${end.format(dayMonth)} ${end.year}"
    }

    fun issueTime(issuedAt: String, timezone: String): String =
        issuedAt.toZonedDateTime(zone(timezone))?.format(dayMonthTime) ?: issuedAt

    private fun zone(timezone: String): ZoneId =
        runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.systemDefault())

    private fun String.toZonedDateTime(zone: ZoneId) =
        runCatching { OffsetDateTime.parse(this).atZoneSameInstant(zone) }.getOrNull()
}
