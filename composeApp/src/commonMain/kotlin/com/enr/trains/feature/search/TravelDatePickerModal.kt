package com.enr.trains.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enr.trains.platform.PlatformBackHandler
import com.enr.trains.theme.NileRailTokens
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Full-viewport in-window dark RTL Arabic date-picker overlay with quick day presets,
 * Friday schedule highlights, and disabled past dates.
 */
@Composable
fun TravelDatePickerModal(
    today: LocalDate,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayedMonthStart by remember(selectedDate) {
        mutableStateOf(LocalDate(selectedDate.year, selectedDate.monthNumber, 1))
    }
    val minMonthStart = LocalDate(today.year, today.monthNumber, 1)
    val maxMonthStart = minMonthStart.plus(DatePeriod(months = 6))

    val tomorrow = today.plus(DatePeriod(days = 1))
    val dayAfterTomorrow = today.plus(DatePeriod(days = 2))

    PlatformBackHandler(enabled = true, onBack = onDismiss)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary)
            .safeDrawingPadding(),
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(38.dp)
                    .semantics { contentDescription = "إغلاق التقويم" },
                shape = CircleShape,
                color = NileRailTokens.SurfaceCard,
                border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CloseCrossIcon(
                        color = NileRailTokens.OnSurface,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Text(
                text = "تاريخ الرحلة",
                color = NileRailTokens.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Quick Presets Row (اليوم / غداً / بعد غد)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickDatePresetChip(
                    label = "اليوم",
                    selected = selectedDate == today,
                    onClick = { onSelectDate(today) },
                    modifier = Modifier.weight(1f),
                )
                QuickDatePresetChip(
                    label = "غداً",
                    selected = selectedDate == tomorrow,
                    onClick = { onSelectDate(tomorrow) },
                    modifier = Modifier.weight(1f),
                )
                QuickDatePresetChip(
                    label = "بعد غد",
                    selected = selectedDate == dayAfterTomorrow,
                    onClick = { onSelectDate(dayAfterTomorrow) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Monthly Calendar Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                color = NileRailTokens.SurfaceCard,
                border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Month Navigation Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val canGoPrev = displayedMonthStart > minMonthStart
                        val canGoNext = displayedMonthStart < maxMonthStart

                        Surface(
                            onClick = {
                                if (canGoPrev) {
                                    displayedMonthStart = displayedMonthStart.minus(DatePeriod(months = 1))
                                }
                            },
                            enabled = canGoPrev,
                            shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                            color = NileRailTokens.SurfaceContainer,
                            border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "›",
                                    color = if (canGoPrev) {
                                        NileRailTokens.PrimaryGlow
                                    } else {
                                        NileRailTokens.TextSecondary.copy(alpha = 0.35f)
                                    },
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Text(
                            text = "${arabicMonthName(displayedMonthStart.month)} ${displayedMonthStart.year}",
                            color = NileRailTokens.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )

                        Surface(
                            onClick = {
                                if (canGoNext) {
                                    displayedMonthStart = displayedMonthStart.plus(DatePeriod(months = 1))
                                }
                            },
                            enabled = canGoNext,
                            shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                            color = NileRailTokens.SurfaceContainer,
                            border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "‹",
                                    color = if (canGoNext) {
                                        NileRailTokens.PrimaryGlow
                                    } else {
                                        NileRailTokens.TextSecondary.copy(alpha = 0.35f)
                                    },
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Weekday Headers (Saturday-first: س ح ن ث ر خ ج)
                    val weekdayHeaders = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdayHeaders.forEachIndexed { index, label ->
                            val isFridayColumn = index == 6
                            Text(
                                text = label,
                                color = if (isFridayColumn) {
                                    NileRailTokens.WarningAmber
                                } else {
                                    NileRailTokens.TextSecondary
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

                    // Calendar Days Grid
                    val daysInMonth = displayedMonthStart
                        .plus(DatePeriod(months = 1))
                        .minus(DatePeriod(days = 1))
                        .dayOfMonth
                    val leadingEmptyCells = (displayedMonthStart.dayOfWeek.isoDayNumber + 1) % 7
                    val totalCells = leadingEmptyCells + daysInMonth
                    val rowCount = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (rowIndex in 0 until rowCount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (colIndex in 0 until 7) {
                                    val cellIndex = rowIndex * 7 + colIndex
                                    val dayNumber = cellIndex - leadingEmptyCells + 1
                                    if (dayNumber in 1..daysInMonth) {
                                        val cellDate = LocalDate(
                                            displayedMonthStart.year,
                                            displayedMonthStart.monthNumber,
                                            dayNumber,
                                        )
                                        val isPast = cellDate < today
                                        val isSelected = cellDate == selectedDate
                                        val isToday = cellDate == today
                                        val isFriday = cellDate.dayOfWeek == DayOfWeek.FRIDAY

                                        val bgColor = when {
                                            isSelected -> NileRailTokens.AccentEmerald
                                            isFriday && !isPast -> NileRailTokens.WarningAmber.copy(alpha = 0.12f)
                                            else -> NileRailTokens.SurfaceCard
                                        }
                                        val border = when {
                                            isSelected -> null
                                            isToday -> BorderStroke(1.dp, NileRailTokens.AccentEmerald)
                                            isFriday && !isPast -> BorderStroke(
                                                1.dp,
                                                NileRailTokens.WarningAmber.copy(alpha = 0.35f),
                                            )
                                            else -> null
                                        }
                                        val textColor = when {
                                            isSelected -> NileRailTokens.BackgroundPrimary
                                            isPast -> NileRailTokens.TextSecondary.copy(alpha = 0.28f)
                                            isFriday -> NileRailTokens.WarningAmber
                                            else -> NileRailTokens.TextPrimary
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(CircleShape)
                                                .then(
                                                    if (!isPast) {
                                                        Modifier.clickable { onSelectDate(cellDate) }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                            shape = CircleShape,
                                            color = bgColor,
                                            border = border,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = dayNumber.toString(),
                                                    color = textColor,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected || isToday) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Medium
                                                    },
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NileRailTokens.AccentEmerald),
                    )
                    Text(
                        text = "التاريخ المحدد",
                        color = NileRailTokens.TextSecondary,
                        fontSize = 11.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NileRailTokens.WarningAmber),
                    )
                    Text(
                        text = "أيام الجمعة",
                        color = NileRailTokens.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDatePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = if (selected) {
            NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.65f)
        } else {
            NileRailTokens.SurfaceCard
        },
        border = BorderStroke(
            1.dp,
            if (selected) NileRailTokens.AccentEmerald else NileRailTokens.SurfaceElevated,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) NileRailTokens.PrimaryGlow else NileRailTokens.OnSurface,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
