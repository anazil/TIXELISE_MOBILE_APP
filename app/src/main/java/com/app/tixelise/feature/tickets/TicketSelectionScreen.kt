package com.app.tixelise.feature.tickets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.app.tixelise.core.network.dto.CategoryDto
import com.app.tixelise.core.network.dto.SaleResponse
import com.app.tixelise.core.util.MoneyFormatter
import com.app.tixelise.ui.components.TixeliseLogo

private val BrandGreen = Color(0xFF00A878)
private val PaleGreen = Color(0xFFECF8F3)
private val CardColor = Color(0xFFF7F9FA)
private val CardBorder = Color(0xFFB7CFB3)
private val SecondaryTextColor = Color(0xFF45484B)
private val ErrorRed = Color(0xFFD32F2F)

@Composable
fun TicketSelectionScreen(
    eventId: Int,
    eventName: String,
    eventDate: String,
    onBackClick: () -> Unit,
    onChangeEventClick: () -> Unit,
    onReportClick: () -> Unit,
    onSaleCompleted: (SaleResponse) -> Unit
) {
    val viewModel: TicketsViewModel = viewModel()
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(eventId) { viewModel.load(eventId) }

    val completedSale = uiState.completedSale
    LaunchedEffect(completedSale) {
        if (completedSale != null) {
            onSaleCompleted(completedSale)
            viewModel.saleHandled()
        }
    }

    TicketSelectionContent(
        uiState = uiState,
        eventName = eventName,
        eventDate = eventDate,
        onBackClick = onBackClick,
        onChangeEventClick = onChangeEventClick,
        onReportClick = onReportClick,
        onIncrease = viewModel::increase,
        onDecrease = viewModel::decrease,
        onRetry = { viewModel.load(eventId) },
        onCheckout = viewModel::checkout,
        onLogout = viewModel::logout
    )
}

@Composable
private fun TicketSelectionContent(
    uiState: TicketsUiState,
    eventName: String,
    eventDate: String,
    onBackClick: () -> Unit = {},
    onChangeEventClick: () -> Unit = {},
    onReportClick: () -> Unit = {},
    onIncrease: (Int) -> Unit = {},
    onDecrease: (Int) -> Unit = {},
    onRetry: () -> Unit = {},
    onCheckout: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val ticketCount = uiState.quantities.values.sum()
    val totalText = MoneyFormatter.format(
        MoneyFormatter.total(uiState.categories.map { it.price to (uiState.quantities[it.category] ?: 0) }),
        uiState.currency
    )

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
            Box {
                HeaderIcon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "More options",
                    onClick = { menuExpanded = true }
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Report",
                                color = Color(0xFF171A19),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Report,
                                contentDescription = null,
                                tint = BrandGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onReportClick()
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Logout",
                                color = Color(0xFF171A19),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Logout,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            showLogoutConfirm = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    )
                }
            }
        }

        if (showLogoutConfirm) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirm = false },
                title = { Text(text = "Log out?") },
                text = {
                    Text(text = "You will need the tenant code, username and password to sign in again.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutConfirm = false
                            onLogout()
                        }
                    ) {
                        Text(text = "Log out")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirm = false }) {
                        Text(text = "Cancel")
                    }
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 21.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(PaleGreen)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eventName,
                    color = Color(0xFF171A19),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = Color(0xFF8A9AA8),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.size(5.dp))
                    Text(
                        text = eventDate,
                        color = Color(0xFF34373A),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, CardBorder, CircleShape)
                    .clickable(onClick = onChangeEventClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Change Event",
                    fontSize = 9.sp,
                    color = BrandGreen
                )
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    tint = BrandGreen,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            text = "Ticket Types",
            modifier = Modifier.padding(top = 21.dp, bottom = 16.dp),
            color = Color(0xFF171A19),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = BrandGreen,
                        strokeWidth = 2.dp
                    )
                }

                uiState.loadError != null -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.loadError,
                            color = ErrorRed,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = "Retry", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                uiState.categories.isEmpty() -> {
                    Text(
                        text = "No ticket types on sale for this event",
                        color = SecondaryTextColor,
                        fontSize = 12.sp
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        items(uiState.categories, key = { it.category }) { category ->
                            TicketTypeCard(
                                category = category,
                                quantity = uiState.quantities[category.category] ?: 0,
                                currency = uiState.currency,
                                onDecrease = { onDecrease(category.category) },
                                onIncrease = { onIncrease(category.category) }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.checkoutError != null) {
            Text(
                text = uiState.checkoutError,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                color = ErrorRed,
                fontSize = 12.sp
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (ticketCount == 1) "1 ticket" else "$ticketCount tickets",
                color = SecondaryTextColor,
                fontSize = 11.sp
            )
            Text(
                text = totalText,
                color = BrandGreen,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Button(
            onClick = onCheckout,
            enabled = uiState.categories.isNotEmpty() &&
                ticketCount > 0 &&
                !uiState.checkoutInProgress,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 62.dp)
                .height(49.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandGreen,
                contentColor = Color.White
            )
        ) {
            if (uiState.checkoutInProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Print Ticket",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Outlined.Print,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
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
private fun TicketTypeCard(
    category: CategoryDto,
    quantity: Int,
    currency: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardColor)
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                color = Color(0xFF171A19),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = category.code,
                color = SecondaryTextColor,
                fontSize = 9.sp,
                maxLines = 1
            )
        }

        Text(
            text = MoneyFormatter.format(category.price, category.currency.ifBlank { currency }),
            color = BrandGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.size(16.dp))

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, CardBorder, CircleShape)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            QuantityButton(
                icon = Icons.Outlined.Remove,
                description = "Remove one ${category.name} ticket",
                enabled = quantity > 0,
                onClick = onDecrease,
                filled = false
            )
            Text(
                text = quantity.toString(),
                color = Color(0xFF171A19),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            QuantityButton(
                icon = Icons.Outlined.Add,
                description = "Add one ${category.name} ticket",
                enabled = quantity < 100,
                onClick = onIncrease,
                filled = true
            )
        }
    }
}

@Composable
private fun QuantityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    filled: Boolean
) {
    Box(
        modifier = Modifier
            .size(27.dp)
            .clip(CircleShape)
            .background(if (filled) BrandGreen else Color(0xFFF2F5F5))
            .border(1.dp, if (filled) BrandGreen else CardBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (filled) Color.White else Color(0xFF34373A),
            modifier = Modifier.size(16.dp)
        )
    }
}

private val previewCategories = listOf(
    CategoryDto(category = 1, code = "ADULT", name = "Adult", price = "499.00", currency = "INR"),
    CategoryDto(category = 2, code = "CHILD", name = "Child", price = "199.00", currency = "INR"),
    CategoryDto(category = 3, code = "VIP", name = "VIP", price = "899.00", currency = "INR")
)

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun TicketSelectionScreenPreview() {
    TicketSelectionContent(
        uiState = TicketsUiState(
            loading = false,
            categories = previewCategories,
            quantities = previewCategories.associate { it.category to 2 },
            currency = "INR"
        ),
        eventName = "Sunburn Arena Night",
        eventDate = "20 Dec - 20 Dec 2026"
    )
}
