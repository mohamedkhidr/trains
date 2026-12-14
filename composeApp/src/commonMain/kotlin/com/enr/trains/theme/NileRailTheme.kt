package com.enr.trains.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Nile Rail Executive design tokens defined in `openspec/project.md`.
 */
object NileRailTokens {
    val BackgroundPrimary = Color(0xFF0E141D)
    val SurfaceCard = Color(0xFF161C25)
    val SurfaceContainer = Color(0xFF1A2029)
    val SurfaceElevated = Color(0xFF1F2937)
    val AccentEmerald = Color(0xFF10B981)
    val AccentEmeraldMuted = Color(0xFF064E3B)
    val PrimaryGlow = Color(0xFF4EDEA3)
    val SecondaryTeal = Color(0xFF6BD8CB)
    val TextPrimary = Color(0xFFF9FAFB)
    val OnSurface = Color(0xFFDDE2F0)
    val TextSecondary = Color(0xFF9CA3AF)
    val OnSurfaceVariant = Color(0xFFBBCABF)
    val WarningAmber = Color(0xFFF59E0B)
    val InfoSky = Color(0xFF38BDF8)
    val RussianStripeRed = Color(0xFFDC2626)
    val RussianStripeBlue = Color(0xFF2563EB)
    val ErrorCoral = Color(0xFFEF4444)
    val CornerRadius = 8.dp
}

private val NileRailColorScheme = darkColorScheme(
    primary = NileRailTokens.AccentEmerald,
    onPrimary = NileRailTokens.BackgroundPrimary,
    primaryContainer = NileRailTokens.AccentEmeraldMuted,
    onPrimaryContainer = NileRailTokens.TextPrimary,
    secondary = NileRailTokens.AccentEmerald,
    onSecondary = NileRailTokens.BackgroundPrimary,
    background = NileRailTokens.BackgroundPrimary,
    onBackground = NileRailTokens.TextPrimary,
    surface = NileRailTokens.SurfaceCard,
    onSurface = NileRailTokens.TextPrimary,
    surfaceVariant = NileRailTokens.SurfaceElevated,
    onSurfaceVariant = NileRailTokens.TextSecondary,
    outline = NileRailTokens.SurfaceElevated,
    error = NileRailTokens.ErrorCoral,
    onError = NileRailTokens.TextPrimary,
)

private val NileRailShapes = Shapes(
    small = RoundedCornerShape(NileRailTokens.CornerRadius),
    medium = RoundedCornerShape(NileRailTokens.CornerRadius),
    large = RoundedCornerShape(NileRailTokens.CornerRadius),
)

private val NileRailTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun NileRailTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = NileRailColorScheme,
            shapes = NileRailShapes,
            typography = NileRailTypography,
            content = content,
        )
    }
}
