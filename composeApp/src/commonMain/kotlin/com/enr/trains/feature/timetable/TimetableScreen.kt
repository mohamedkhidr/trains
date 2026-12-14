package com.enr.trains.feature.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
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
import com.enr.trains.data.timetable.TimetableTrainItem
import com.enr.trains.data.timetable.formatArabicDuration
import com.enr.trains.data.timetable.formatArabicStopCount
import com.enr.trains.data.timetable.formatClockParts
import com.enr.trains.theme.NileRailTokens

@Composable
fun TimetableScreen(
    state: TimetableState,
    onBack: () -> Unit,
    onReverseRoute: () -> Unit,
    onToggleCardExpanded: (Long) -> Unit,
    onOpenTrainDetail: (TimetableTrainItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swapRotation by animateFloatAsState(
        targetValue = state.swapCount * 180f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "timetableSwapRotation",
    )

    val livePulseTransition = rememberInfiniteTransition(label = "liveAlertPulse")
    val pulseProgress by livePulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseProgress",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Sticky Route Header Bar (adapted from Stitch 8c80fe39141042f592177d1784a32855 to NileRailTokens)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = NileRailTokens.SurfaceCard,
            border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onBack,
                        modifier = Modifier
                            .size(38.dp)
                            .semantics { contentDescription = "الرجوع" },
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.SurfaceContainer,
                        border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "→",
                                color = NileRailTokens.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Route Context Frame (Origin <-> Swap <-> Destination)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.SurfaceContainer,
                        border = BorderStroke(1.dp, NileRailTokens.WarningAmber.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "محطة القيام",
                                    color = NileRailTokens.TextSecondary,
                                    fontSize = 10.sp,
                                )
                                Text(
                                    text = state.departureStationName,
                                    color = NileRailTokens.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Surface(
                                onClick = onReverseRoute,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(30.dp)
                                    .semantics { contentDescription = "تبديل محطة القيام والوصول" },
                                shape = CircleShape,
                                color = NileRailTokens.WarningAmber.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, NileRailTokens.WarningAmber.copy(alpha = 0.4f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "⇄",
                                        color = NileRailTokens.WarningAmber,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.rotate(swapRotation),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = "محطة الوصول",
                                    color = NileRailTokens.WarningAmber,
                                    fontSize = 10.sp,
                                )
                                Text(
                                    text = state.arrivalStationName,
                                    color = NileRailTokens.WarningAmber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Meta Summary Bar (Active filters & Train count)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val filterSummary = state.activeFilterSummary.ifBlank { "جميع القطارات" }
                    Text(
                        text = filterSummary,
                        color = NileRailTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (!state.isLoading && state.errorMessage == null) {
                        Surface(
                            shape = CircleShape,
                            color = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, NileRailTokens.AccentEmerald.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "${state.trains.size} قطار",
                                color = NileRailTokens.PrimaryGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        // Body Content
        val errorMessage = state.errorMessage
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            color = NileRailTokens.AccentEmerald,
                            strokeWidth = 2.5.dp,
                        )
                        Text(
                            text = "جاري تحميل جدول القطارات...",
                            color = NileRailTokens.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 440.dp),
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.SurfaceCard,
                        border = BorderStroke(1.dp, NileRailTokens.ErrorCoral.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = errorMessage,
                                color = NileRailTokens.ErrorCoral,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NileRailTokens.AccentEmerald,
                                    contentColor = NileRailTokens.BackgroundPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            ) {
                                Text(
                                    text = "إعادة المحاولة",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            state.trains.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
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
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = TimetableCopy.EMPTY_TITLE,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = TimetableCopy.EMPTY_SUBTITLE,
                                color = NileRailTokens.TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onBack,
                                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NileRailTokens.AccentEmerald,
                                    contentColor = NileRailTokens.BackgroundPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            ) {
                                Text(
                                    text = "تعديل البحث",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = state.trains,
                        key = { it.trainId },
                    ) { train ->
                        CompactExpandableTrainCard(
                            train = train,
                            alert = state.alertFor(train),
                            pulseProgress = pulseProgress,
                            expanded = train.trainId in state.expandedTrainIds,
                            onToggleExpand = { onToggleCardExpanded(train.trainId) },
                            onOpenTrainDetail = { onOpenTrainDetail(train) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactExpandableTrainCard(
    train: TimetableTrainItem,
    alert: TrainCardAlert,
    pulseProgress: Float,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenTrainDetail: () -> Unit,
) {
    val (depClock, depMeridiem) = formatClockParts(train.departureMinute)
    val (arrClock, arrMeridiem) = formatClockParts(train.arrivalMinute)
    val classStyle = resolveTrainClassStyle(train.classId, train.classArName)

    val cardBorder = when (alert.kind) {
        TrainAlertKind.DEPARTING_SOON -> BorderStroke(2.dp, NileRailTokens.AccentEmerald)
        TrainAlertKind.HOLIDAY_RESTRICTION -> BorderStroke(1.5.dp, NileRailTokens.ErrorCoral)
        TrainAlertKind.NONE -> BorderStroke(
            width = 1.dp,
            color = if (expanded) {
                NileRailTokens.WarningAmber.copy(alpha = 0.6f)
            } else {
                NileRailTokens.SurfaceElevated
            },
        )
    }

    Surface(
        onClick = onToggleExpand,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
        color = NileRailTokens.SurfaceCard,
        border = cardBorder,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Color-Coded Urgent Live Alert Strip (US-3.2: Green <1h pulsing OR Red Friday/Holiday)
            val bannerText = alert.compactBannerText
            if (bannerText != null) {
                when (alert.kind) {
                    TrainAlertKind.DEPARTING_SOON -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NileRailTokens.AccentEmerald.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PulsingLiveDot(
                                pulseProgress = pulseProgress,
                                color = NileRailTokens.PrimaryGlow,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = bannerText,
                                color = NileRailTokens.PrimaryGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val secondaryRestriction = alert.secondaryRestrictionText
                            if (secondaryRestriction != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = NileRailTokens.ErrorCoral.copy(alpha = 0.16f),
                                    border = BorderStroke(0.75.dp, NileRailTokens.ErrorCoral.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = secondaryRestriction,
                                        color = NileRailTokens.ErrorCoral,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = NileRailTokens.AccentEmerald.copy(alpha = 0.30f),
                            thickness = 1.dp,
                        )
                    }

                    TrainAlertKind.HOLIDAY_RESTRICTION -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NileRailTokens.ErrorCoral.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlertTriangleIcon(
                                color = NileRailTokens.ErrorCoral,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = bannerText,
                                color = NileRailTokens.ErrorCoral,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        HorizontalDivider(
                            color = NileRailTokens.ErrorCoral.copy(alpha = 0.35f),
                            thickness = 1.dp,
                        )
                    }

                    TrainAlertKind.NONE -> Unit
                }
            }

            // Compact Default Row: Schedule Box + Train Identity/Fare Block (NO expand chevron, NO duplicate price)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Schedule Box (Departure — Duration/Stops — Arrival)
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = NileRailTokens.SurfaceContainer,
                    border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Departure time
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = depClock,
                                color = if (alert.kind == TrainAlertKind.DEPARTING_SOON || expanded) {
                                    NileRailTokens.WarningAmber
                                } else {
                                    NileRailTokens.TextPrimary
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = depMeridiem,
                                color = if (depMeridiem == "م") {
                                    NileRailTokens.WarningAmber
                                } else {
                                    NileRailTokens.TextSecondary
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }

                        // Center Duration + Timeline + Stop Count
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = classStyle.background,
                                border = BorderStroke(0.75.dp, classStyle.border),
                            ) {
                                Text(
                                    text = formatArabicDuration(train.durationMinutes),
                                    color = classStyle.content,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                )
                            }

                            JourneyConnectorLine(
                                startColor = classStyle.content,
                                endColor = NileRailTokens.TextSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                            )

                            Text(
                                text = formatArabicStopCount(train.intermediateStopCount),
                                color = NileRailTokens.TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Arrival time
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = arrClock,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = arrMeridiem,
                                color = if (arrMeridiem == "م") {
                                    NileRailTokens.WarningAmber
                                } else {
                                    NileRailTokens.TextSecondary
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                    }
                }

                // Trailing Train Identity & Single Ticket Price Block
                Column(
                    modifier = Modifier.widthIn(min = 86.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = train.trainNumber,
                            color = NileRailTokens.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(NileRailTokens.SurfaceElevated),
                        )
                        val fare = train.primaryFareEgp
                        if (fare != null) {
                            val fareColor = if (fare >= 50) {
                                NileRailTokens.WarningAmber
                            } else {
                                NileRailTokens.OnSurface
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "$fare",
                                    color = fareColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    text = "ج.م",
                                    color = fareColor.copy(alpha = 0.85f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 1.dp),
                                )
                            }
                        } else {
                            Text(
                                text = "--",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = classStyle.background,
                        border = BorderStroke(1.dp, classStyle.border),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            if (classStyle.isRussianStripe) {
                                Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 3.dp, height = 8.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(NileRailTokens.RussianStripeRed),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 3.dp, height = 8.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(NileRailTokens.RussianStripeBlue),
                                    )
                                }
                            }
                            Text(
                                text = train.classArName,
                                color = classStyle.content,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Expanded Inline Details (Full Route Direction, Non-Urgent Notes, Cabin Fares, Route Action)
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NileRailTokens.BackgroundPrimary.copy(alpha = 0.45f)),
                ) {
                    HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val expandedTimeStatus = alert.expandedTimeStatusText
                        if (expandedTimeStatus != null) {
                            val statusColor = if (alert.isDeparted) {
                                NileRailTokens.ErrorCoral
                            } else {
                                NileRailTokens.WarningAmber
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = expandedTimeStatus,
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Full Route Direction
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                            color = NileRailTokens.SurfaceContainer,
                            border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(NileRailTokens.WarningAmber),
                                    )
                                    Text(
                                        text = "خط السير والوجهة:",
                                        color = NileRailTokens.TextSecondary,
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        text = "${train.fullOriginStationName} ← ${train.fullDestinationStationName}",
                                        color = NileRailTokens.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Non-urgent route/service notes (hidden in compact view)
                        if (train.nonUrgentNotes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                train.nonUrgentNotes.forEach { note ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                                        color = NileRailTokens.InfoSky.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, NileRailTokens.InfoSky.copy(alpha = 0.35f)),
                                    ) {
                                        Text(
                                            text = "ملاحظة خط السير: $note",
                                            color = NileRailTokens.InfoSky,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Multi-cabin fare breakdown (only shown when > 1 cabin class exists to avoid duplicate single price)
                        if (train.cabinFares.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                train.cabinFares.forEach { cabin ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cabin.profileArName,
                                            color = NileRailTokens.TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${cabin.priceEgp} ج.م",
                                            color = NileRailTokens.WarningAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onOpenTrainDetail,
                            shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NileRailTokens.AccentEmerald,
                                contentColor = NileRailTokens.BackgroundPrimary,
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                        ) {
                            Text(
                                text = "عرض خط السير الكامل (${train.totalStopCount} محطة)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TrainClassBadgeStyle(
    val content: Color,
    val background: Color,
    val border: Color,
    val isRussianStripe: Boolean = false,
)

private fun resolveTrainClassStyle(
    classId: Long,
    classArName: String,
): TrainClassBadgeStyle = when {
    // Talgo (11), VIP (5), Developed Spanish (12), Sleeper (6) -> Gold/Amber premium highlight
    classId in setOf(5L, 6L, 11L, 12L) ||
        classArName.contains("تالجو") ||
        classArName.contains("خاص") ||
        classArName.contains("نوم") ||
        classArName.contains("اسباني") -> TrainClassBadgeStyle(
        content = NileRailTokens.WarningAmber,
        background = NileRailTokens.WarningAmber.copy(alpha = 0.14f),
        border = NileRailTokens.WarningAmber.copy(alpha = 0.38f),
    )

    // Russian / AC Russian (7, 9, 10) -> Emerald with Russian red/blue indicator stripe
    classId in setOf(7L, 9L, 10L) || classArName.contains("روسي") -> TrainClassBadgeStyle(
        content = NileRailTokens.PrimaryGlow,
        background = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.55f),
        border = NileRailTokens.AccentEmerald.copy(alpha = 0.42f),
        isRussianStripe = true,
    )

    // Improved / Tahya Misr (8) -> Sky blue accent matching Stitch
    classId == 8L || classArName.contains("محسن") -> TrainClassBadgeStyle(
        content = NileRailTokens.InfoSky,
        background = NileRailTokens.InfoSky.copy(alpha = 0.12f),
        border = NileRailTokens.InfoSky.copy(alpha = 0.35f),
    )

    // Standard AC / Mixed (3, 4) -> Secondary Teal
    else -> TrainClassBadgeStyle(
        content = NileRailTokens.SecondaryTeal,
        background = NileRailTokens.SecondaryTeal.copy(alpha = 0.14f),
        border = NileRailTokens.SecondaryTeal.copy(alpha = 0.38f),
    )
}

@Composable
private fun PulsingLiveDot(
    pulseProgress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.28f
        val haloRadius = baseRadius + (size.minDimension * 0.22f * pulseProgress)
        val haloAlpha = (1f - pulseProgress) * 0.75f
        drawCircle(
            color = color.copy(alpha = haloAlpha),
            radius = haloRadius,
            center = center,
        )
        drawCircle(
            color = color,
            radius = baseRadius,
            center = center,
        )
    }
}

@Composable
private fun AlertTriangleIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.13f
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.12f)
            lineTo(size.width * 0.9f, size.height * 0.86f)
            lineTo(size.width * 0.1f, size.height * 0.86f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.5f, size.height * 0.4f),
            end = Offset(size.width * 0.5f, size.height * 0.62f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = sw * 0.55f,
            center = Offset(size.width * 0.5f, size.height * 0.74f),
        )
    }
}

@Composable
private fun JourneyConnectorLine(
    startColor: Color,
    endColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cy = size.height / 2f
        val dotRadius = size.height * 0.32f
        val startX = dotRadius
        val endX = size.width - dotRadius

        drawLine(
            color = endColor.copy(alpha = 0.45f),
            start = Offset(startX + dotRadius, cy),
            end = Offset(endX - dotRadius, cy),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = startColor,
            radius = dotRadius,
            center = Offset(startX, cy),
        )
        drawCircle(
            color = endColor,
            radius = dotRadius,
            center = Offset(endX, cy),
        )
    }
}
