package com.vishal.jarvis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalReduceMotion = staticCompositionLocalOf { false }

private val PallyColorScheme = darkColorScheme(
    primary = Palette.Cyan,
    onPrimary = Color(0xFF04222B),
    primaryContainer = Color(0xFF12303E),
    onPrimaryContainer = Palette.Cyan,
    secondary = Palette.Blue,
    onSecondary = Color(0xFF06152E),
    tertiary = Palette.Violet,
    onTertiary = Color(0xFF150D33),
    background = Palette.Bg0,
    onBackground = Palette.TextPrimary,
    surface = Palette.Bg1,
    onSurface = Palette.TextPrimary,
    surfaceVariant = Color(0xFF101C2E),
    onSurfaceVariant = Palette.TextSecondary,
    outline = Palette.Hairline,
    outlineVariant = Palette.Hairline,
    error = Palette.Error,
    onError = Color(0xFF2B0509)
)

private val PallyTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun PallyTheme(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = PallyColorScheme,
            typography = PallyTypography,
            content = content
        )
    }
}
