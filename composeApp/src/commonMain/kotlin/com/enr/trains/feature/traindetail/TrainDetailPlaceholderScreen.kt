package com.enr.trains.feature.traindetail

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
import androidx.compose.foundation.shape.CircleShape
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
import com.enr.trains.feature.search.formatArabicMinute
import com.enr.trains.theme.NileRailTokens

/**
 * Minimal Train Detail destination unlocked by US-2.3 train-number / voice lookup.
 * Replaced by full stop-by-stop timeline and remaining-time status badges in US-4.1.
 */
@Composable
fun TrainDetailPlaceholderScreen(
    trainNumber: String,
    classArName: String,
    originStationName: String,
    destinationStationName: String,
    departureMinute: Int,
    arrivalMinute: Int,
    stopCount: Int,
    info: String,
    runsOnFridays: Boolean,
    runsOnHolidays: Boolean,
    onlyFridaysHolidays: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "قطار رقم $trainNumber",
                        color = NileRailTokens.PrimaryGlow,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    Surface(
                        shape = CircleShape,
                        color = NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, NileRailTokens.AccentEmerald.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = classArName,
                            color = NileRailTokens.PrimaryGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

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
                                text = "القيام",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = originStationName,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = formatArabicMinute(departureMinute),
                                color = NileRailTokens.PrimaryGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "←",
                                color = NileRailTokens.AccentEmerald,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "$stopCount محطة",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "الوصول",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = destinationStationName,
                                color = NileRailTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = formatArabicMinute(arrivalMinute),
                                color = NileRailTokens.OnSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (!runsOnFridays || !runsOnHolidays) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.ErrorCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NileRailTokens.ErrorCoral.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "لا يعمل الجمع والأجازات",
                            color = NileRailTokens.ErrorCoral,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                } else if (onlyFridaysHolidays) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NileRailTokens.WarningAmber.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "يعمل أيام الجمع والإجازات فقط",
                            color = NileRailTokens.WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (info.isNotBlank()) {
                    Text(
                        text = info,
                        color = NileRailTokens.OnSurface,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Text(
                    text = "سيظهر خط سير القطار الكامل ومواعيد التوقف لكل محطة عند تنفيذ قصة مسار القطار (US-4.1).",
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
