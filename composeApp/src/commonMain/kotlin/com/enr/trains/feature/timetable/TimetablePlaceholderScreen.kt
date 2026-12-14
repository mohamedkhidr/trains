package com.enr.trains.feature.timetable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enr.trains.feature.search.TimeOfDayFilter
import com.enr.trains.feature.search.formatArabicMinute
import com.enr.trains.theme.NileRailTokens

/**
 * Minimal Timetable destination placeholder unlocked after US-2.1 / US-2.4 / US-2.5 Search navigation.
 * Replaced by full train timetable cards and filters in US-3.1..US-3.4.
 */
@Composable
fun TimetablePlaceholderScreen(
    departureStationName: String,
    arrivalStationName: String,
    selectedClassCount: Int,
    travelDateIso: String,
    timeOfDayFilter: TimeOfDayFilter,
    customStartMinute: Int,
    customEndMinute: Int,
    holidayAndFridayOnly: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val classFilterSummary = when {
        selectedClassCount <= 0 -> "الدرجة: جميع الدرجات"
        selectedClassCount == 1 -> "الدرجة: درجة واحدة محددة"
        else -> "الدرجة: $selectedClassCount درجات محددة"
    }

    val timeSummary = when (timeOfDayFilter) {
        TimeOfDayFilter.CUSTOM ->
            "الفترة: ${formatArabicMinute(customStartMinute)} – ${formatArabicMinute(customEndMinute)}"
        else -> "الفترة: ${timeOfDayFilter.arLabel}"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary)
            .safeDrawingPadding()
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
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "مواعيد القطارات",
                    color = NileRailTokens.PrimaryGlow,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = NileRailTokens.SurfaceContainer,
                    border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "محطة القيام",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = departureStationName,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = "←",
                            color = NileRailTokens.AccentEmerald,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "محطة الوصول",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = arrivalStationName,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (travelDateIso.isNotBlank()) {
                        Text(
                            text = "التاريخ: $travelDateIso",
                            color = NileRailTokens.OnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Text(
                        text = "$timeSummary • $classFilterSummary",
                        color = NileRailTokens.PrimaryGlow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (holidayAndFridayOnly) {
                        Text(
                            text = "فلتر مفعل: قطارات الجمع والإجازات فقط",
                            color = NileRailTokens.WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = "ستظهر قائمة القطارات والمواعيد الكاملة لهذه الرحلة عند تنفيذ قصص جدول المواعيد (US-3.1).",
                    color = NileRailTokens.TextSecondary,
                    fontSize = 13.sp,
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
                        .height(46.dp),
                ) {
                    Text(
                        text = "رجوع إلى البحث",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
