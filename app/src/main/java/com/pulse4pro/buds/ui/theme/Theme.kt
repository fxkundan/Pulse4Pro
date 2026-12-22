package com.pulse4pro.buds.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ObsidianTokens {
    val Background = Color(0xFF06070B)
    val BackgroundElevated = Color(0xFF0C0E15)
    val SurfaceCard = Color(0xFF12151F)
    val SurfaceGlass = Color(0xCC151824)
    val SurfaceActive = Color(0xFF1A2030)
    val Hairline = Color(0xFF23293A)
    val HairlineBright = Color(0xFF333D56)

    val IceCyan = Color(0xFF58D5FF)
    val IceCyanDim = Color(0x2858D5FF)
    val WarmAmber = Color(0xFFFFB454)
    val WarmAmberDim = Color(0x28FFB454)
    val Emerald = Color(0xFF3CE6A8)
    val EmeraldDim = Color(0x283CE6A8)
    val Coral = Color(0xFFFF6B7A)
    val CoralDim = Color(0x28FF6B7A)
    val Violet = Color(0xFF9C8CFF)

    val TextPrimary = Color(0xFFF1F5FB)
    val TextSecondary = Color(0xFF98A3B8)
    val TextMuted = Color(0xFF606B82)
}

private val PulseDarkScheme = darkColorScheme(
    primary = ObsidianTokens.IceCyan,
    onPrimary = Color(0xFF031720),
    secondary = ObsidianTokens.WarmAmber,
    onSecondary = Color(0xFF231500),
    tertiary = ObsidianTokens.Emerald,
    background = ObsidianTokens.Background,
    onBackground = ObsidianTokens.TextPrimary,
    surface = ObsidianTokens.SurfaceCard,
    onSurface = ObsidianTokens.TextPrimary,
    surfaceVariant = ObsidianTokens.SurfaceActive,
    onSurfaceVariant = ObsidianTokens.TextSecondary,
    outline = ObsidianTokens.Hairline,
    outlineVariant = ObsidianTokens.HairlineBright,
    error = ObsidianTokens.Coral
)

private val PulseTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun Pulse4ProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseDarkScheme,
        typography = PulseTypography,
        content = content
    )
}
