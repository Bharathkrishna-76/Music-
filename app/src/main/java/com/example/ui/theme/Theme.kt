package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.lightColorScheme

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val ResonanceDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = ObsidianBlack,
    primaryContainer = PurpleDeep,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = TextPrimary,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = CharcoalDeep,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalDeep,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    outline = GlassBorder,
    error = RoseFavourite,
    onError = TextPrimary
)

private val ResonanceLightColorScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    background = Color(0xFFF8F9FD),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = Color(0x2E000000),
    error = RoseFavourite,
    onError = Color.White
)

val ResonanceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object ResonanceGradients {
    val AccentSweep = Brush.linearGradient(
        colors = listOf(VioletPrimary, ElectricBlue)
    )
    val DeepBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFF17102E), CharcoalDeep, ObsidianBlack)
    )
    val MiniPlayerGlass = Brush.horizontalGradient(
        colors = listOf(Color(0xE61A1530), Color(0xE611172B))
    )
}

@Composable
fun ResonanceTheme(
    themeMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemInDark
    }

    val reduceMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = if (isDark) ResonanceDarkColorScheme else ResonanceLightColorScheme,
            typography = ResonanceTypography,
            shapes = ResonanceShapes,
            content = content
        )
    }
}
