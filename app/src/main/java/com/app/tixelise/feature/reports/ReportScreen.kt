package com.app.tixelise.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.app.tixelise.core.network.dto.ReportSaleResponse
import com.app.tixelise.core.network.dto.ReportTotalsResponse
import com.app.tixelise.core.network.dto.StaffSalesResponse
import com.app.tixelise.core.util.DateTimeFormatterUtil
import com.app.tixelise.core.util.MoneyFormatter
import com.app.tixelise.ui.components.TixeliseLogo

private val BrandGreen = Color(0xFF00A878)
private val PaleGreen = Color(0xFFECF8F3)
private val CardColor = Color(0xFFF7F9FA)
private val CardBorder = Color(0xFFB7CFB3)
private val SecondaryTextColor = Color(0xFF45484B)
private val ErrorRed = Color(0xFFD32F2F)

@Composable
fun ReportScreen(
    eventName: String,
    onBackClick: () -> Unit
) {
    val viewModel: ReportsViewModel = viewModel()
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    ReportContent(
        uiState = uiState,
        eventName = eventName,
        onBackClick = onBackClick,
        onRetry = viewModel::load,
        onRefresh = viewModel::refresh,
        onPreset = viewModel::applyPreset
    )
}

@Composable
private fun ReportContent(
    uiState: ReportsUiState,
    eventName: String,
    onBackClick: () -> Unit,
    onRetry: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onPreset: (DatePreset) -> Unit = {}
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HeaderIcon(
                imageVector = Icons.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = onBackClick
            )
            TixeliseLogo()
            HeaderIcon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Refresh",
                onClick = onRefresh
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 21.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Reports",
                color = Color(0xFF171A19),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            DateFilterRow(label = uiState.filterLabel, onPreset = onPreset)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = eventName,
            color = SecondaryTextColor,
            fontSize = 11.sp,
            maxLines = 1
        )

        when {
            uiState.loading -> CenteredStatus {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = BrandGreen,
                    strokeWidth = 2.dp
                )
            }

            uiState.report == null && uiState.error != null -> CenteredStatus {
                Text(text = uiState.error.orEmpty(), fontSize = 12.sp, color = ErrorRed)
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onRetry) { Text(text = "Retry") }
            }

            uiState.report != null -> ReportBody(
                report = uiState.report,
                refreshing = uiState.refreshing,
                onRefresh = onRefresh
            )
        }
    }
}

@Composable
private fun ColumnScope.CenteredStatus(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.ReportBody(
    report: StaffSalesResponse,
    refreshing: Boolean,
    onRefresh: () -> Unit
) {
    val totals = report.totals

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        SummaryCard(
            label = "Ticket Sales",
            value = totals.tickets.toString(),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            label = "Transactions",
            value = totals.transactions.toString(),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            label = "Net Amount",
            value = MoneyFormatter.format(totals.net, report.currency),
            modifier = Modifier.weight(1f),
            highlighted = true
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "All Sales",
            color = Color(0xFF171A19),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Recent ${totals.transactions} transactions",
            color = SecondaryTextColor,
            fontSize = 9.sp
        )
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
    ) {
        if (report.sales.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No sales recorded for this period.",
                    fontSize = 13.sp,
                    color = SecondaryTextColor
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(report.sales, key = { it.saleId }) { sale ->
                    SaleRow(
                        title = categorySummary(sale),
                        subtitle = "${sale.saleReference} · " +
                            DateTimeFormatterUtil.issueTime(sale.createdAt, report.timezone),
                        amount = MoneyFormatter.format(sale.netTotal, report.currency),
                        quantity = sale.tickets
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun DateFilterRow(
    label: String,
    onPreset: (DatePreset) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(PaleGreen)
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = BrandGreen,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color(0xFF171A19),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = null,
                tint = SecondaryTextColor,
                modifier = Modifier.size(18.dp)
            )
        }

        // A plain dropdown of fixed ranges: no date-picker dialog, so nothing
        // heavy to measure and no crash risk.
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DatePreset.values().forEach { preset ->
                DropdownMenuItem(
                    text = { Text(text = presetLabel(preset), fontSize = 14.sp) },
                    onClick = {
                        expanded = false
                        onPreset(preset)
                    }
                )
            }
        }
    }
}

private fun presetLabel(preset: DatePreset): String = when (preset) {
    DatePreset.Today -> "Today"
    DatePreset.Yesterday -> "Yesterday"
    DatePreset.Last7 -> "Last 7 days"
    DatePreset.ThisMonth -> "This month"
}

/** "Adult x2 · Child x1" from the item breakdown; falls back to the event name. */
private fun categorySummary(sale: ReportSaleResponse): String {
    val summary = sale.items.joinToString(" · ") { "${it.categoryName} x${it.quantity}" }
    return summary.ifBlank { sale.eventName.ifBlank { "Tickets" } }
}

@Composable
private fun HeaderIcon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFFF1F4F7))
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = Color(0xFF9AA7B7),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) PaleGreen else CardColor)
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 12.dp)
    ) {
        Text(
            text = value,
            color = if (highlighted) BrandGreen else Color(0xFF171A19),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = SecondaryTextColor,
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SaleRow(
    title: String,
    subtitle: String,
    amount: String,
    quantity: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardColor)
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(PaleGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ConfirmationNumber,
                contentDescription = null,
                tint = BrandGreen,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.size(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color(0xFF171A19),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = SecondaryTextColor,
                fontSize = 9.sp,
                maxLines = 1
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                color = BrandGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "x$quantity",
                color = SecondaryTextColor,
                fontSize = 9.sp
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun ReportScreenPreview() {
    val report = StaffSalesResponse(
        currency = "INR",
        timezone = "Asia/Kolkata",
        totals = ReportTotalsResponse(tickets = 5, transactions = 2, net = "550.00"),
        sales = listOf(
            ReportSaleResponse(
                saleId = 41,
                saleReference = "OCUWOT7VR8YJU-S-87614C61",
                createdAt = "2026-11-05T06:11:51.120000+00:00",
                eventName = "Kakkanad",
                tickets = 5,
                netTotal = "550.00"
            )
        )
    )
    ReportContent(
        uiState = ReportsUiState(loading = false, report = report),
        eventName = "Wayanad Food Fest",
        onBackClick = {}
    )
}
