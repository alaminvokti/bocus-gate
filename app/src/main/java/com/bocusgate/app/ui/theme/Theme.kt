package com.bocusgate.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object GateColors {
    val Background = Color(0xFF0A0F1A)
    val Surface = Color(0xFF131B2E)
    val SurfaceVariant = Color(0xFF1C2740)
    val SurfaceDeep = Color(0xFF0D1524)
    val Border = Color(0xFF25324C)

    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0x2410B981)
    val EmeraldBorder = Color(0x5510B981)

    val Rose = Color(0xFFF43F5E)
    val RoseLight = Color(0xFFFB7185)
    val RoseSoft = Color(0x24F43F5E)
    val RoseBorder = Color(0x55F43F5E)

    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0x24F59E0B)
    val AmberBorder = Color(0x55F59E0B)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val BocusGateColorScheme = darkColorScheme(
    primary = GateColors.Emerald,
    onPrimary = Color(0xFF042016),
    secondary = GateColors.Amber,
    onSecondary = Color(0xFF241600),
    error = GateColors.Rose,
    onError = Color.White,
    background = GateColors.Background,
    onBackground = GateColors.TextPrimary,
    surface = GateColors.Surface,
    onSurface = GateColors.TextPrimary,
    surfaceVariant = GateColors.SurfaceVariant,
    onSurfaceVariant = GateColors.TextSecondary,
    outline = GateColors.Border
)

private val BocusGateTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = GateColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = GateColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = GateColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = GateColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = GateColors.TextSecondary
    )
)

@Composable
fun BocusGateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BocusGateColorScheme,
        typography = BocusGateTypography,
        content = content
    )
}
