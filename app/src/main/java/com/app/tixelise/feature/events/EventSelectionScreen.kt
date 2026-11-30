package com.app.tixelise.feature.events

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.tixelise.core.network.dto.EventDto
import com.app.tixelise.core.util.DateTimeFormatterUtil
import com.app.tixelise.di.ServiceLocator
import com.app.tixelise.ui.components.TixeliseLogo

private val BrandGreen = Color(0xFF00A878)
private val FieldColor = Color(0xFFF5F7F9)
private val CardColor = Color(0xFFF0F3F6)
private val SecondaryTextColor = Color(0xFF5F6266)
private val MutedIconColor = Color(0xFF9AA7B7)
private val ErrorRed = Color(0xFFD32F2F)

@Composable
fun EventSelectionScreen(
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
    onEventClick: (EventDto) -> Unit = {}
) {
    val viewModel: EventsViewModel = viewModel()
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val timezone = ServiceLocator.sessionStore.cachedSession()?.timezone ?: "Asia/Kolkata"

    EventSelectionContent(
        uiState = uiState,
        timezone = timezone,
        modifier = modifier,
        illustrationRes = illustrationRes,
        onEventClick = onEventClick,
        onRetry = viewModel::load
    )
}

@Composable
private fun EventSelectionContent(
    uiState: EventsUiState,
    timezone: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
    onEventClick: (EventDto) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    var searchText by rememberSaveable { mutableStateOf("") }

    val allEvents = (uiState as? EventsUiState.Success)?.events.orEmpty()
    val visibleEvents = allEvents.filter { it.name.contains(searchText, ignoreCase = true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TixeliseLogo()
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Select an event",
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF202124)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "Choose an event to continue",
                fontSize = 12.sp,
                color = SecondaryTextColor
            )
            Spacer(modifier = Modifier.height(20.dp))
            EventSearchField(
                value = searchText,
                onValueChange = { searchText = it }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState is EventsUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = BrandGreen,
                        strokeWidth = 2.dp
                    )
                }

                uiState is EventsUiState.Error -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.message,
                            fontSize = 12.sp,
                            color = ErrorRed
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        RetryButton(onClick = onRetry)
                    }
                }

                allEvents.isEmpty() -> {
                    Text(
                        text = "No events assigned",
                        fontSize = 13.sp,
                        color = SecondaryTextColor
                    )
                }

                visibleEvents.isEmpty() -> {
                    Text(
                        text = "No events match \"$searchText\"",
                        fontSize = 13.sp,
                        color = SecondaryTextColor
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleEvents, key = { it.id }) { event ->
                            EventCard(
                                event = event,
                                dateLabel = DateTimeFormatterUtil.eventRange(
                                    event.startAt,
                                    event.endAt,
                                    timezone
                                ),
                                onClick = { onEventClick(event) }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            illustrationRes?.let { resourceId ->
                Image(
                    painter = painterResource(resourceId),
                    contentDescription = "Colorful event market illustration",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter
                )
            }
        }
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandGreen,
            contentColor = Color.White
        )
    ) {
        Text(text = "Retry", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EventSearchField(
    value: String,
    onValueChange: (String) -> Unit
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(FieldColor)
            .padding(horizontal = 16.dp),
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            color = SecondaryTextColor,
            fontSize = 14.sp
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Search events..",
                            color = SecondaryTextColor,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search events",
                    tint = MutedIconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}

@Composable
private fun EventCard(
    event: EventDto,
    dateLabel: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = event.name,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = Color(0xFF202124),
            maxLines = 1
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MutedIconColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = dateLabel,
                fontSize = 8.sp,
                color = Color(0xFF34373A),
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFD8D8D8))
            )
        }
    }
}

private val previewEvents = listOf(
    EventDto(
        id = 19,
        code = "EV004",
        name = "Sunburn Arena Night",
        venue = "Nehru Stadium",
        startAt = "2026-12-20T13:30:00+00:00",
        endAt = "2026-12-20T18:30:00+00:00"
    ),
    EventDto(
        id = 20,
        code = "EV004",
        name = "Wayanad Food Fest",
        venue = "Kalpetta Grounds",
        startAt = "2026-11-01T04:00:00+00:00",
        endAt = "2026-11-03T14:00:00+00:00"
    )
)

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun EventSelectionScreenPreview() {
    EventSelectionContent(
        uiState = EventsUiState.Success(previewEvents),
        timezone = "Asia/Kolkata"
    )
}

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun EventSelectionEmptyPreview() {
    EventSelectionContent(
        uiState = EventsUiState.Success(emptyList()),
        timezone = "Asia/Kolkata"
    )
}
