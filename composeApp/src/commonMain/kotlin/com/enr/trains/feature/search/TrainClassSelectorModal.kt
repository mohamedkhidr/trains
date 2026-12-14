package com.enr.trains.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enr.trains.data.trainclass.TrainClass
import com.enr.trains.platform.PlatformBackHandler
import com.enr.trains.theme.NileRailTokens

/**
 * Full-viewport in-window multi-select train class overlay matching Stitch screen
 * `244f493655f8469684ccf9b564c92230`.
 */
@Composable
fun TrainClassSelectorModal(
    trainClasses: List<TrainClass>,
    draftSelectedIds: Set<Long>,
    onToggleClass: (Long) -> Unit,
    onToggleAll: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = trainClasses.isNotEmpty() && draftSelectedIds.size == trainClasses.size
    val canApply = draftSelectedIds.isNotEmpty()

    PlatformBackHandler(enabled = true, onBack = onDismiss)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NileRailTokens.BackgroundPrimary)
            .safeDrawingPadding(),
    ) {
        // Header: Close (X) | Centered Title | إلغاء التحديد / تحديد الكل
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
                    .semantics { contentDescription = "إغلاق الفلتر" },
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
                text = "فئات ودرجات القطارات",
                color = NileRailTokens.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )

            TextButton(
                onClick = onToggleAll,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Text(
                    text = if (allSelected) "إلغاء التحديد" else "تحديد الكل",
                    color = NileRailTokens.PrimaryGlow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

        // Scrollable list of classes
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Master "Select All" Card
            item(key = "master_all") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NileRailTokens.CornerRadius))
                        .clickable { onToggleAll() },
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = NileRailTokens.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (allSelected) {
                            NileRailTokens.AccentEmerald.copy(alpha = 0.65f)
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
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "الكل (جميع الفئات)",
                                color = NileRailTokens.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "عرض جميع رحلات وقطارات اليوم",
                                color = NileRailTokens.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }

                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { onToggleAll() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NileRailTokens.AccentEmerald,
                                uncheckedColor = NileRailTokens.TextSecondary,
                                checkmarkColor = NileRailTokens.BackgroundPrimary,
                            ),
                        )
                    }
                }
            }

            // Section Divider + Selected Count Badge
            item(key = "section_divider") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "الأسطول والدرجات المتاحة",
                        color = NileRailTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = NileRailTokens.SurfaceElevated,
                        thickness = 1.dp,
                    )
                    Surface(
                        shape = CircleShape,
                        color = NileRailTokens.SurfaceCard,
                        border = BorderStroke(1.dp, NileRailTokens.SurfaceElevated),
                    ) {
                        Text(
                            text = "${draftSelectedIds.size} محدد",
                            color = NileRailTokens.PrimaryGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            items(
                items = trainClasses,
                key = { it.id },
            ) { trainClass ->
                val checked = trainClass.id in draftSelectedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NileRailTokens.CornerRadius))
                        .clickable { onToggleClass(trainClass.id) },
                    shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                    color = if (checked) {
                        NileRailTokens.SurfaceCard
                    } else {
                        NileRailTokens.SurfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (checked) {
                            NileRailTokens.AccentEmerald.copy(alpha = 0.45f)
                        } else {
                            NileRailTokens.SurfaceElevated
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = trainClass.arName,
                            color = if (checked) {
                                NileRailTokens.TextPrimary
                            } else {
                                NileRailTokens.OnSurfaceVariant
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleClass(trainClass.id) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NileRailTokens.AccentEmerald,
                                uncheckedColor = NileRailTokens.TextSecondary,
                                checkmarkColor = NileRailTokens.BackgroundPrimary,
                            ),
                        )
                    }
                }
            }
        }

        // Sticky Bottom Apply Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NileRailTokens.BackgroundPrimary)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HorizontalDivider(color = NileRailTokens.SurfaceElevated, thickness = 1.dp)

            if (!canApply) {
                Text(
                    text = SearchCopy.SELECT_AT_LEAST_ONE_CLASS,
                    color = NileRailTokens.WarningAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = onApply,
                enabled = canApply,
                shape = RoundedCornerShape(NileRailTokens.CornerRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NileRailTokens.AccentEmerald,
                    contentColor = NileRailTokens.BackgroundPrimary,
                    disabledContainerColor = NileRailTokens.SurfaceElevated,
                    disabledContentColor = NileRailTokens.TextSecondary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ApplyCheckIcon(
                        color = if (canApply) {
                            NileRailTokens.BackgroundPrimary
                        } else {
                            NileRailTokens.TextSecondary
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "تطبيق",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplyCheckIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.16f
        val start = Offset(size.width * 0.18f, size.height * 0.54f)
        val mid = Offset(size.width * 0.42f, size.height * 0.78f)
        val end = Offset(size.width * 0.84f, size.height * 0.26f)
        drawLine(color, start, mid, strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, mid, end, strokeWidth = sw, cap = StrokeCap.Round)
    }
}
