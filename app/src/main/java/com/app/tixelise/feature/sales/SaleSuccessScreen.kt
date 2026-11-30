package com.app.tixelise.feature.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.network.dto.TicketDto
import com.app.tixelise.core.printer.PrintStatus
import com.app.tixelise.core.util.DateTimeFormatterUtil
import com.app.tixelise.core.util.MoneyFormatter
import com.app.tixelise.ui.components.TixeliseLogo

private val BrandGreen = Color(0xFF00A878)
private val PaleGreen = Color(0xFFECF8F3)
private val CardColor = Color(0xFFF7F9FA)
private val CardBorder = Color(0xFFB7CFB3)
private val SecondaryTextColor = Color(0xFF45484B)
private val ErrorRed = Color(0xFFD32F2F)

/**
 * Shown after POST /pos/sales/ succeeds. Printing happens here, not at checkout:
 * the sale is already recorded, so a print failure must never create a new sale.
 */
@Composable
fun SaleSuccessScreen(
    sale: SaleResponse?,
    timezone: String,
    onDoneClick: () -> Unit
) {
    val viewModel: SaleSuccessViewModel = viewModel()
    val printState by viewModel.printState.collectAsStateWithLifecycle()

    LaunchedEffect(sale, timezone) { viewModel.prepare(sale, timezone) }

    SaleSuccessContent(
        sale = sale,
        printState = printState,
        timezone = timezone,
        onReprint = viewModel::reprint,
        onDoneClick = onDoneClick
    )
}

@Composable
private fun SaleSuccessContent(
    sale: SaleResponse?,
    printState: PrintStatus,
    timezone: String,
    onReprint: () -> Unit = {},
    onDoneClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 17.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 25.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            TixeliseLogo()
        }

        if (sale == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sale details are unavailable.",
                    color = ErrorRed,
                    fontSize = 13.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = BrandGreen,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sale completed",
                    color = Color(0xFF171A19),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = sale.saleReference,
                    color = SecondaryTextColor,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PaleGreen)
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = sale.eventName.ifBlank { "Event" },
                        color = Color(0xFF171A19),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${sale.tickets.size} tickets issued",
                        color = SecondaryTextColor,
                        fontSize = 9.sp
                    )
                }
                Text(
                    text = MoneyFormatter.format(sale.grossTotal, sale.currency),
                    color = BrandGreen,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            PrintStatusRow(printState = printState, onReprint = onReprint)

            Text(
                text = "Tickets",
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
                color = Color(0xFF171A19),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(sale.tickets, key = { it.id.ifBlank { it.ticketCode } }) { ticket ->
                    TicketRow(ticket = ticket, timezone = timezone)
                }
                item { Spacer(modifier = Modifier.height(18.dp)) }
            }
        }

        Button(
            onClick = onDoneClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 54.dp)
                .height(49.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandGreen,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Done",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TicketRow(ticket: TicketDto, timezone: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardColor)
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.ConfirmationNumber,
            contentDescription = null,
            tint = BrandGreen,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ticket.ticketCode,
                color = Color(0xFF171A19),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${ticket.categoryName} · ${DateTimeFormatterUtil.issueTime(ticket.issuedAt, timezone)}",
                color = SecondaryTextColor,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
        Text(
            text = ticket.sequenceNumber.toString().padStart(2, '0'),
            color = SecondaryTextColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PrintStatusRow(printState: PrintStatus, onReprint: () -> Unit) {
    val failed = printState is PrintStatus.Failed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (failed) Color(0xFFFDECEA) else CardColor)
            .border(1.dp, if (failed) ErrorRed else CardBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        when (printState) {
            is PrintStatus.Printing -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = BrandGreen,
                strokeWidth = 2.dp
            )

            is PrintStatus.Printed -> Icon(
                imageVector = Icons.Outlined.Print,
                contentDescription = null,
                tint = BrandGreen,
                modifier = Modifier.size(16.dp)
            )

            is PrintStatus.Failed -> Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = when (printState) {
                is PrintStatus.Printing -> "Printing ticket…"
                is PrintStatus.Printed -> "Ticket printed"
                is PrintStatus.Failed -> printState.message
            },
            modifier = Modifier.weight(1f),
            color = if (failed) ErrorRed else Color(0xFF171A19),
            fontSize = 11.sp
        )

        if (failed) {
            TextButton(onClick = onReprint) {
                Text(
                    text = "Reprint",
                    color = BrandGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun SaleSuccessScreenPreview() {
    SaleSuccessContent(
        printState = PrintStatus.Printed,
        sale = SaleResponse(
            id = 88,
            saleReference = "EV004-S-1A2B3C4D",
            eventName = "Sunburn Arena Night",
            status = "completed",
            grossTotal = "1197.00",
            currency = "INR",
            tickets = listOf(
                TicketDto(
                    id = "t1",
                    ticketCode = "EV004-ST012-EV004-20261101T093000Z-000001",
                    categoryName = "Adult",
                    sequenceNumber = 1,
                    status = "issued",
                    issuedAt = "2026-11-01T09:30:00Z"
                ),
                TicketDto(
                    id = "t2",
                    ticketCode = "EV004-ST012-EV004-20261101T093000Z-000002",
                    categoryName = "Adult",
                    sequenceNumber = 2,
                    status = "issued",
                    issuedAt = "2026-11-01T09:30:00Z"
                )
            )
        ),
        timezone = "Asia/Kolkata",
        onReprint = {},
        onDoneClick = {}
    )
}
