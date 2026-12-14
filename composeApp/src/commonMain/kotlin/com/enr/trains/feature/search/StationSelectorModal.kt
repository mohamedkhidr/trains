package com.enr.trains.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enr.trains.data.station.Station
import com.enr.trains.platform.PlatformBackHandler
import com.enr.trains.theme.NileRailTokens

/**
 * Full-viewport in-window dark RTL station selector overlay matching Stitch screen
 * `f9c1df420a7a4e3097c6292612e0dd11`.
 *
 * Uses synchronous local Compose text state and renders inside the host window (rather than a
 * separate Android Dialog window) so IME composing input on Android/Samsung keyboards stays active.
 */
@Composable
fun StationSelectorModal(
    slot: StationSlot,
    stations: List<Station>,
    selectedStationId: Long?,
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectStation: (Station) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (slot) {
        StationSlot.DEPARTURE -> "محطة القيام"
        StationSlot.ARRIVAL -> "محطة الوصول"
    }

    var localQuery by remember(slot) { mutableStateOf(query) }

    PlatformBackHandler(enabled = true, onBack = onDismiss)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        // Header & Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NileRailTokens.BackgroundPrimary)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(38.dp)
                            .semantics { contentDescription = "إغلاق" },
                        shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                        color = NileRailTokens.SurfaceCard,
                        border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CloseCrossIcon(
                                color = NileRailTokens.OnSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = title,
                        color = NileRailTokens.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = "${stations.size} محطة",
                    color = NileRailTokens.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            // Live Search Input Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                color = NileRailTokens.SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (localQuery.isNotEmpty()) {
                        NileRailTokens.AccentEmerald
                    } else {
                        NileRailTokens.SurfaceElevated
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModalSearchIcon(
                        color = NileRailTokens.PrimaryGlow,
                        modifier = Modifier.size(16.dp),
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        if (localQuery.isEmpty()) {
                            Text(
                                text = "ابحث عن اسم المحطة...",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = localQuery,
                            onValueChange = { updated ->
                                localQuery = updated
                                onQueryChange(updated)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            textStyle = TextStyle(
                                color = NileRailTokens.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            cursorBrush = SolidColor(NileRailTokens.AccentEmerald),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (localQuery.isNotEmpty()) {
                        Surface(
                            onClick = {
                                localQuery = ""
                                onClearQuery()
                            },
                            modifier = Modifier
                                .size(26.dp)
                                .semantics { contentDescription = "مسح البحث" },
                            shape = CircleShape,
                            color = NileRailTokens.ErrorCoral.copy(alpha = 0.14f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CloseCrossIcon(
                                    color = NileRailTokens.ErrorCoral,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

        // Station Directory List or Empty State
        if (stations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = NileRailTokens.SurfaceCard,
                    border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ModalSearchIcon(
                            color = NileRailTokens.TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "لم يتم العثور على محطات مطابقة",
                    color = NileRailTokens.OnSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "تأكد من كتابة اسم المحطة بشكل صحيح",
                    color = NileRailTokens.TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                itemsIndexed(
                    items = stations,
                    key = { _, station -> station.id },
                ) { index, station ->
                    val isSelected = station.id == selectedStationId
                    val isFirst = index == 0
                    val isLast = index == stations.lastIndex
                    val rowShape = RoundedCornerShape(
                        topStart = if (isFirst) NileRailTokens.CornerRadius else 0.dp,
                        topEnd = if (isFirst) NileRailTokens.CornerRadius else 0.dp,
                        bottomStart = if (isLast) NileRailTokens.CornerRadius else 0.dp,
                        bottomEnd = if (isLast) NileRailTokens.CornerRadius else 0.dp,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(
                                if (isSelected) {
                                    NileRailTokens.AccentEmeraldMuted.copy(alpha = 0.45f)
                                } else {
                                    NileRailTokens.SurfaceCard
                                },
                            )
                            .clickable { onSelectStation(station) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = station.arName,
                                color = if (isSelected) {
                                    NileRailTokens.PrimaryGlow
                                } else {
                                    NileRailTokens.TextPrimary
                                },
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(NileRailTokens.AccentEmerald),
                                )
                            } else {
                                ChevronLeftIcon(
                                    color = NileRailTokens.TextSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        if (!isLast) {
                            HorizontalDivider(
                                color = NileRailTokens.SurfaceElevated.copy(alpha = 0.7f),
                                thickness = 1.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CloseCrossIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.14f
        val pad = size.minDimension * 0.18f
        drawLine(
            color = color,
            start = Offset(pad, pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width - pad, pad),
            end = Offset(pad, size.height - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ModalSearchIcon(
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

@Composable
private fun ChevronLeftIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.14f
        val leftX = size.width * 0.34f
        val rightX = size.width * 0.66f
        val midY = size.height * 0.5f
        val topY = size.height * 0.2f
        val bottomY = size.height * 0.8f
        drawLine(color, Offset(rightX, topY), Offset(leftX, midY), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(leftX, midY), Offset(rightX, bottomY), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
