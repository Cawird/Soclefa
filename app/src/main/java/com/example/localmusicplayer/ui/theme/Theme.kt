package com.example.localmusicplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.localmusicplayer.model.AppAccentColor
import com.example.localmusicplayer.model.AppThemeMode

val LocalIsDarkTheme = compositionLocalOf { true }

@Immutable
data class AppSurfaces(
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val hairline: Color,
    val fieldOutline: Color,
    val textSecondary: Color,
)

private val DarkSurfaces = AppSurfaces(
    bg = Color(0xFF000000),
    surface1 = Color(0xFF121215),
    surface2 = Color(0xFF18181C),
    hairline = Color.White.copy(alpha = 0.08f),
    fieldOutline = Color.White.copy(alpha = 0.22f),
    textSecondary = Color(0xFF8E8E98),
)

private val LightSurfaces = AppSurfaces(
    bg = Color(0xFFFFFFFF),
    surface1 = Color(0xFFF2F2F5),
    surface2 = Color(0xFFFFFFFF),
    hairline = Color.Black.copy(alpha = 0.06f),
    fieldOutline = Color.Black.copy(alpha = 0.18f),
    textSecondary = Color(0xFF686873),
)

val LocalAppSurfaces = compositionLocalOf { DarkSurfaces }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF121215),
    onSurfaceVariant = Color(0xFF8E8E98),
    outline = Color(0xFFD0D0D0),
    outlineVariant = Color.White.copy(alpha = 0.08f),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF000000),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF2F2F5),
    onSurfaceVariant = Color(0xFF686873),
    outline = Color(0xFF2B2B2B),
    outlineVariant = Color.Black.copy(alpha = 0.06f),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

private val AppTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
)

@Composable
fun LocalMusicPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentColor: AppAccentColor = AppAccentColor.WHITE,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    val primaryColor = Color(if (darkTheme) accentColor.darkHex else accentColor.lightHex)
    val onPrimaryColor = if (darkTheme) Color(0xFF000000) else Color(0xFFFFFFFF)
    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(primary = primaryColor, onPrimary = onPrimaryColor)
    } else {
        LightColorScheme.copy(primary = primaryColor, onPrimary = onPrimaryColor)
    }
    val surfaces = if (darkTheme) DarkSurfaces else LightSurfaces

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalAppSurfaces provides surfaces,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
