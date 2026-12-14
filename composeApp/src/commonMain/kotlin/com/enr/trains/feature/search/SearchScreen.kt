package com.enr.trains.feature.search

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enr.trains.data.station.Station
import com.enr.trains.theme.NileRailTokens
import kotlinx.datetime.LocalDate

@Composable
fun SearchScreen(
    state: SearchState,
    onDepartureClick: () -> Unit,
    onArrivalClick: () -> Unit,
    onNearestStationClick: () -> Unit,
    onSwapStations: () -> Unit,
    onClassSelectorClick: () -> Unit,
    onDateSelectorClick: () -> Unit,
    onSelectTravelDate: (LocalDate) -> Unit,
    onDismissDatePicker: () -> Unit,
    onTimeOfDaySelect: (TimeOfDayFilter) -> Unit,
    onAdjustCustomStartHour: (Int) -> Unit,
    onAdjustCustomEndHour: (Int) -> Unit,
    onToggleHolidayAndFridayOnly: () -> Unit,
    onSearchClick: () -> Unit,
    onRetryLoad: () -> Unit,
    onStationQueryChange: (String) -> Unit,
    onClearStationQuery: () -> Unit,
    onSelectStation: (Station) -> Unit,
    onDismissPicker: () -> Unit,
    onToggleClass: (Long) -> Unit,
    onToggleAllClasses: () -> Unit,
    onApplyClasses: () -> Unit,
    onDismissClassModal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swapRotation by animateFloatAsState(
        targetValue = state.swapCount * 180f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "swapRotation",
    )

    val pulseTransition = rememberInfiniteTransition(label = "statusDotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dotAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                color = NileRailTokens.SurfaceCard,
                border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header / Context Bar matching Stitch screen be5ff7a96c054b2dbfccba4f0ba9b20b
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NileRailTokens.PrimaryGlow.copy(alpha = dotAlpha)),
                            )
                            Text(
                                text = "تحديد محطتي السفر",
                                color = NileRailTokens.OnSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        val departureBadge = state.departureStation?.arName?.let { "محطة $it" }
                        if (departureBadge != null) {
                            Surface(
                                shape = CircleShape,
                                color = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    NileRailTokens.AccentEmerald.copy(alpha = 0.35f),
                                ),
                            ) {
                                Text(
                                    text = departureBadge,
                                    color = NileRailTokens.PrimaryGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

                    val loadError = state.loadErrorMessage
                    when {
                        state.isLoadingStations -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = NileRailTokens.AccentEmerald,
                                    strokeWidth = 2.5.dp,
                                )
                                Text(
                                    text = "جاري تحميل محطات سكك حديد مصر...",
                                    color = NileRailTokens.TextSecondary,
                                    fontSize = 13.sp,
                                )
                            }
                        }

                        loadError != null -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ErrorBanner(message = loadError)
                                Button(
                                    onClick = onRetryLoad,
                                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NileRailTokens.AccentEmerald,
                                        contentColor = NileRailTokens.BackgroundPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Text(
                                        text = "إعادة المحاولة",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        else -> {
                            // Station Selection Pair with Center Floating Swap Button
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    StationFieldCard(
                                        label = "محطة القيام",
                                        stationName = state.departureStation?.arName,
                                        placeholder = "اختر محطة القيام",
                                        accentColor = NileRailTokens.PrimaryGlow,
                                        badgeBackground = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.65f),
                                        badgeBorder = NileRailTokens.AccentEmerald.copy(alpha = 0.4f),
                                        isOrigin = true,
                                        onClick = onDepartureClick,
                                        trailingContent = {
                                            NearestStationPillChip(
                                                isLocating = state.isLocatingNearestStation,
                                                onClick = onNearestStationClick,
                                            )
                                        },
                                    )

                                    StationFieldCard(
                                        label = "محطة الوصول",
                                        stationName = state.arrivalStation?.arName,
                                        placeholder = "اختر محطة الوصول",
                                        accentColor = NileRailTokens.ErrorCoral,
                                        badgeBackground = NileRailTokens.ErrorCoral.copy(alpha = 0.14f),
                                        badgeBorder = NileRailTokens.ErrorCoral.copy(alpha = 0.35f),
                                        isOrigin = false,
                                        onClick = onArrivalClick,
                                    )
                                }

                                Surface(
                                    onClick = onSwapStations,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(42.dp)
                                        .semantics { contentDescription = "تبديل المحطتين" },
                                    shape = CircleShape,
                                    color = NileRailTokens.AccentEmerald,
                                    border = BorderStroke(3.dp, NileRailTokens.SurfaceCard),
                                    shadowElevation = 6.dp,
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SwapArrowsIcon(
                                            color = NileRailTokens.BackgroundPrimary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .rotate(swapRotation),
                                        )
                                    }
                                }
                            }

                            val gpsBanner = state.nearestStationBannerText
                            if (gpsBanner != null) {
                                NearestStationConfirmationBanner(message = gpsBanner)
                            }

                            val locationError = state.locationErrorMessage
                            if (locationError != null) {
                                ErrorBanner(message = locationError)
                            }

                            // Train Class Selector Row (الدرجة / Class)
                            Surface(
                                onClick = onClassSelectorClick,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                color = NileRailTokens.SurfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.selectedClassIds.isNotEmpty()) {
                                        NileRailTokens.AccentEmerald.copy(alpha = 0.55f)
                                    } else {
                                        NileRailTokens.SurfaceElevated
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "الدرجة / Class",
                                        color = NileRailTokens.OnSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = state.selectedClassesSummary,
                                            color = if (state.selectedClassIds.isNotEmpty()) {
                                                NileRailTokens.PrimaryGlow
                                            } else {
                                                NileRailTokens.TextSecondary
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        ClassStarIcon(
                                            color = NileRailTokens.PrimaryGlow,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }

                            // Travel Date Selector Row (تاريخ الرحلة)
                            Surface(
                                onClick = onDateSelectorClick,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                color = NileRailTokens.SurfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.travelDate != null && state.travelDate != state.todayDate) {
                                        NileRailTokens.AccentEmerald.copy(alpha = 0.55f)
                                    } else {
                                        NileRailTokens.SurfaceElevated
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "تاريخ الرحلة",
                                        color = NileRailTokens.OnSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = state.formattedTravelDate,
                                            color = if (state.travelDate != null && state.travelDate != state.todayDate) {
                                                NileRailTokens.PrimaryGlow
                                            } else {
                                                NileRailTokens.TextSecondary
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        CalendarIcon(
                                            color = NileRailTokens.PrimaryGlow,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }

                            // 4-Column Time-of-Day Radio Pills (الكل / صباحاً / مساءً / محدد)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TimeOfDayFilter.entries.forEach { option ->
                                    TimeOfDayRadioPill(
                                        label = option.arLabel,
                                        selected = state.timeOfDayFilter == option,
                                        onClick = { onTimeOfDaySelect(option) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            // Inline Custom Time-Range Steppers when محدد is selected
                            if (state.timeOfDayFilter == TimeOfDayFilter.CUSTOM) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                    color = NileRailTokens.SurfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        NileRailTokens.AccentEmerald.copy(alpha = 0.4f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CustomHourStepper(
                                            label = "من",
                                            formattedTime = formatArabicMinute(state.customStartMinute),
                                            onDecrement = { onAdjustCustomStartHour(-1) },
                                            onIncrement = { onAdjustCustomStartHour(1) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        CustomHourStepper(
                                            label = "إلى",
                                            formattedTime = formatArabicMinute(state.customEndMinute),
                                            onDecrement = { onAdjustCustomEndHour(-1) },
                                            onIncrement = { onAdjustCustomEndHour(1) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            // Friday & Holiday Trains Checkbox Pill (قطارات الجمع والإجازات)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(NileRailTokens.CornerRadius))
                                        .clickable { onToggleHolidayAndFridayOnly() },
                                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                    color = if (state.holidayAndFridayOnly) {
                                        NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.5f)
                                    } else {
                                        NileRailTokens.SurfaceContainer
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (state.holidayAndFridayOnly) {
                                            NileRailTokens.AccentEmerald.copy(alpha = 0.65f)
                                        } else {
                                            NileRailTokens.SurfaceElevated
                                        },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Checkbox(
                                            checked = state.holidayAndFridayOnly,
                                            onCheckedChange = { onToggleHolidayAndFridayOnly() },
                                            modifier = Modifier.size(20.dp),
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = NileRailTokens.AccentEmerald,
                                                uncheckedColor = NileRailTokens.TextSecondary,
                                                checkmarkColor = NileRailTokens.BackgroundPrimary,
                                            ),
                                        )
                                        CalendarIcon(
                                            color = NileRailTokens.PrimaryGlow,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "قطارات الجمع والإجازات",
                                            color = if (state.holidayAndFridayOnly) {
                                                NileRailTokens.PrimaryGlow
                                            } else {
                                                NileRailTokens.OnSurface
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            val validationMessage = when (state.validationError) {
                                SearchValidationError.MISSING_STATIONS -> SearchCopy.ERROR_MISSING_STATIONS
                                SearchValidationError.SAME_STATION -> SearchCopy.ERROR_SAME_STATION
                                SearchValidationError.INVALID_CUSTOM_TIME_RANGE -> SearchCopy.ERROR_INVALID_TIME_RANGE
                                null -> null
                            }
                            if (validationMessage != null) {
                                ErrorBanner(message = validationMessage)
                            }

                            Button(
                                onClick = onSearchClick,
                                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NileRailTokens.AccentEmerald,
                                    contentColor = NileRailTokens.BackgroundPrimary,
                                ),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SearchMagnifierIcon(
                                        color = NileRailTokens.BackgroundPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "بحث",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val activeSlot = state.activePickerSlot
        if (activeSlot != null) {
            val selectedId = when (activeSlot) {
                StationSlot.DEPARTURE -> state.departureStation?.id
                StationSlot.ARRIVAL -> state.arrivalStation?.id
            }
            StationSelectorModal(
                slot = activeSlot,
                stations = state.filteredStations,
                selectedStationId = selectedId,
                query = state.stationSearchQuery,
                onQueryChange = onStationQueryChange,
                onClearQuery = onClearStationQuery,
                onSelectStation = onSelectStation,
                onDismiss = onDismissPicker,
            )
        }

        if (state.isClassModalOpen) {
            TrainClassSelectorModal(
                trainClasses = state.trainClasses,
                draftSelectedIds = state.draftSelectedClassIds,
                onToggleClass = onToggleClass,
                onToggleAll = onToggleAllClasses,
                onApply = onApplyClasses,
                onDismiss = onDismissClassModal,
            )
        }

        val today = state.todayDate
        val selectedDate = state.travelDate ?: today
        if (state.isDatePickerOpen && today != null && selectedDate != null) {
            TravelDatePickerModal(
                today = today,
                selectedDate = selectedDate,
                onSelectDate = onSelectTravelDate,
                onDismiss = onDismissDatePicker,
            )
        }
    }
}

@Composable
private fun TimeOfDayRadioPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = if (selected) {
            NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.6f)
        } else {
            NileRailTokens.SurfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) NileRailTokens.AccentEmerald else NileRailTokens.SurfaceElevated,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) NileRailTokens.AccentEmerald else Color.Transparent,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.size(12.dp),
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.5.dp,
                        if (selected) NileRailTokens.PrimaryGlow else NileRailTokens.TextSecondary,
                    ),
                ) {
                    if (selected) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(NileRailTokens.BackgroundPrimary),
                            )
                        }
                    }
                }
            }

            Text(
                text = label,
                color = if (selected) NileRailTokens.PrimaryGlow else NileRailTokens.OnSurface,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CustomHourStepper(
    label: String,
    formattedTime: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            color = NileRailTokens.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onDecrement,
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                color = NileRailTokens.SurfaceElevated,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "-",
                        color = NileRailTokens.PrimaryGlow,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = formattedTime,
                color = NileRailTokens.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )

            Surface(
                onClick = onIncrement,
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                color = NileRailTokens.SurfaceElevated,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+",
                        color = NileRailTokens.PrimaryGlow,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StationFieldCard(
    label: String,
    stationName: String?,
    placeholder: String,
    accentColor: Color,
    badgeBackground: Color,
    badgeBorder: Color,
    isOrigin: Boolean,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = NileRailTokens.SurfaceContainer,
        border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = badgeBackground,
                    border = BorderStroke(1.dp, badgeBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isOrigin) {
                            OriginFlagIcon(
                                color = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            DestinationPinIcon(
                                color = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        color = NileRailTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stationName ?: placeholder,
                        color = if (stationName != null) {
                            NileRailTokens.TextPrimary
                        } else {
                            NileRailTokens.TextSecondary
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            if (trailingContent != null) {
                trailingContent()
            } else {
                Surface(
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = NileRailTokens.SurfaceElevated,
                ) {
                    Text(
                        text = "اختيار",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestStationPillChip(
    isLocating: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = { if (!isLocating) onClick() },
        shape = RoundedCornerShape(50),
        color = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, NileRailTokens.AccentEmerald.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    color = NileRailTokens.PrimaryGlow,
                    strokeWidth = 1.8.dp,
                )
            } else {
                GpsCrosshairIcon(
                    color = NileRailTokens.PrimaryGlow,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = if (isLocating) "جاري التحديد..." else "أقرب محطة لموقعي",
                color = NileRailTokens.PrimaryGlow,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NearestStationConfirmationBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, NileRailTokens.AccentEmerald.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GpsCrosshairIcon(
                color = NileRailTokens.PrimaryGlow,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = message,
                color = NileRailTokens.PrimaryGlow,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = NileRailTokens.ErrorCoral.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, NileRailTokens.ErrorCoral.copy(alpha = 0.6f)),
    ) {
        Text(
            text = message,
            color = NileRailTokens.ErrorCoral,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun GpsCrosshairIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.13f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ringRadius = size.minDimension * 0.28f
        val innerDotRadius = size.minDimension * 0.10f
        drawCircle(
            color = color,
            radius = ringRadius,
            center = Offset(cx, cy),
            style = Stroke(width = sw),
        )
        drawCircle(
            color = color,
            radius = innerDotRadius,
            center = Offset(cx, cy),
        )
        // Top, bottom, left, right crosshair ticks
        drawLine(color, Offset(cx, size.height * 0.06f), Offset(cx, cy - ringRadius), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy + ringRadius), Offset(cx, size.height * 0.94f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.06f, cy), Offset(cx - ringRadius, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(cx + ringRadius, cy), Offset(size.width * 0.94f, cy), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun CalendarIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.12f
        val top = size.height * 0.22f
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.1f, top),
            size = Size(size.width * 0.8f, size.height * 0.7f),
            cornerRadius = CornerRadius(size.minDimension * 0.14f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.1f, size.height * 0.44f),
            end = Offset(size.width * 0.9f, size.height * 0.44f),
            strokeWidth = sw,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.32f, size.height * 0.1f),
            end = Offset(size.width * 0.32f, size.height * 0.3f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.68f, size.height * 0.1f),
            end = Offset(size.width * 0.68f, size.height * 0.3f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ClassStarIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = size.minDimension * 0.48f
        val inner = outer * 0.44f
        val path = Path().apply {
            moveTo(cx, cy - outer)
            lineTo(cx + inner * 0.6f, cy - inner * 0.6f)
            lineTo(cx + outer, cy)
            lineTo(cx + inner * 0.6f, cy + inner * 0.6f)
            lineTo(cx, cy + outer)
            lineTo(cx - inner * 0.6f, cy + inner * 0.6f)
            lineTo(cx - outer, cy)
            lineTo(cx - inner * 0.6f, cy - inner * 0.6f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun OriginFlagIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val poleX = size.width * 0.25f
        drawLine(
            color = color,
            start = Offset(poleX, size.height * 0.15f),
            end = Offset(poleX, size.height * 0.88f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        val flagPath = Path().apply {
            moveTo(poleX, size.height * 0.18f)
            lineTo(size.width * 0.82f, size.height * 0.34f)
            lineTo(poleX, size.height * 0.54f)
            close()
        }
        drawPath(path = flagPath, color = color)
    }
}

@Composable
private fun DestinationPinIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.12f
        val centerX = size.width * 0.5f
        val radius = size.minDimension * 0.28f
        val pinCenterY = size.height * 0.38f
        drawCircle(
            color = color,
            radius = radius,
            center = Offset(centerX, pinCenterY),
            style = Stroke(width = strokeWidth),
        )
        drawCircle(
            color = color,
            radius = radius * 0.38f,
            center = Offset(centerX, pinCenterY),
        )
        drawLine(
            color = color,
            start = Offset(centerX, pinCenterY + radius),
            end = Offset(centerX, size.height * 0.88f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun SwapArrowsIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.13f
        val leftX = size.width * 0.32f
        val rightX = size.width * 0.68f
        val topY = size.height * 0.18f
        val bottomY = size.height * 0.82f
        val head = size.minDimension * 0.17f

        // Up arrow (left)
        drawLine(color, Offset(leftX, bottomY), Offset(leftX, topY), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(leftX - head, topY + head), Offset(leftX, topY), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(leftX + head, topY + head), Offset(leftX, topY), strokeWidth = sw, cap = StrokeCap.Round)

        // Down arrow (right)
        drawLine(color, Offset(rightX, topY), Offset(rightX, bottomY), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(rightX - head, bottomY - head), Offset(rightX, bottomY), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(rightX + head, bottomY - head), Offset(rightX, bottomY), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun SearchMagnifierIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.14f
        val radius = size.minDimension * 0.30f
        val center = Offset(size.width * 0.44f, size.height * 0.44f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}
