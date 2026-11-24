package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class NeumorphicColors(
    val isDark: Boolean,
    val base: Color,
    val surface: Color,
    val elevated: Color,
    val lightShadow: Color,
    val darkShadow: Color,
    val borderHighlight: Color,
    val accent: Color,
    val accentCyan: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val navBarBackground: Color
)

val DarkNeumorphicColors = NeumorphicColors(
    isDark = true,
    base = CharcoalDeep,
    surface = CharcoalSurface,
    elevated = CharcoalElevated,
    lightShadow = DarkNeuLightShadow,
    darkShadow = DarkNeuDarkShadow,
    borderHighlight = GlassBorder,
    accent = VioletPrimary,
    accentCyan = CyanAccent,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    navBarBackground = Color(0xF513141F)
)

val LightNeumorphicColors = NeumorphicColors(
    isDark = false,
    base = DawnBackground,
    surface = DawnSurface,
    elevated = DawnElevated,
    lightShadow = LightNeuLightShadow,
    darkShadow = LightNeuDarkShadow,
    borderHighlight = LightGlassBorder,
    accent = VioletLightMode,
    accentCyan = CyanLightMode,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    navBarBackground = Color(0xF7E6EAF2)
)

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalNeumorphicColors = staticCompositionLocalOf { DarkNeumorphicColors }

private val ResonanceDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color(0xFF0E0F18),
    primaryContainer = PurpleDeep,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = TextPrimary,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = CharcoalDeep,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalDeep,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    outline = GlassBorder,
    error = RoseFavourite,
    onError = Color.White
)

private val ResonanceLightColorScheme = lightColorScheme(
    primary = VioletLightMode,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = CyanLightMode,
    onTertiary = Color.White,
    background = DawnBackground,
    onBackground = LightTextPrimary,
    surface = DawnSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = DawnDeep,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = DawnElevated,
    surfaceContainerLow = DawnSurface,
    surfaceContainer = DawnSurface,
    surfaceContainerHigh = DawnDeep,
    outline = Color(0x28101524),
    error = RoseFavourite,
    onError = Color.White
)

val ResonanceShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object ResonanceGradients {
    val AccentSweep = Brush.linearGradient(
        colors = listOf(VioletPrimary, ElectricBlue)
    )

    val DeepBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFF19152E), CharcoalDeep, ObsidianBlack)
    )

    val MiniPlayerGlass = Brush.horizontalGradient(
        colors = listOf(Color(0xEB1D1A33), Color(0xEB151A2E))
    )

    @Composable
    fun adaptiveBackdrop(): Brush {
        val neu = LocalNeumorphicColors.current
        return if (neu.isDark) {
            Brush.verticalGradient(
                colors = listOf(Color(0xFF1A162F), CharcoalDeep, ObsidianBlack)
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFEDF1F8), DawnBackground, Color(0xFFDDE3F0))
            )
        }
    }

    @Composable
    fun adaptiveMiniPlayer(): Brush {
        val neu = LocalNeumorphicColors.current
        return if (neu.isDark) {
            Brush.horizontalGradient(
                colors = listOf(Color(0xF01E1A36), Color(0xF0151B30))
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(Color(0xF5F2F5FC), Color(0xF5E7ECF7))
            )
        }
    }

    @Composable
    fun adaptiveAccentSweep(): Brush {
        val neu = LocalNeumorphicColors.current
        return if (neu.isDark) {
            Brush.linearGradient(listOf(VioletPrimary, ElectricBlue))
        } else {
            Brush.linearGradient(listOf(VioletLightMode, Color(0xFF2563EB)))
        }
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val animSpec = tween<Color>(durationMillis = 280)
    val primary by animateColorAsState(target.primary, animSpec, label = "cs_primary")
    val onPrimary by animateColorAsState(target.onPrimary, animSpec, label = "cs_onPrimary")
    val background by animateColorAsState(target.background, animSpec, label = "cs_bg")
    val onBackground by animateColorAsState(target.onBackground, animSpec, label = "cs_onBg")
    val surface by animateColorAsState(target.surface, animSpec, label = "cs_surface")
    val onSurface by animateColorAsState(target.onSurface, animSpec, label = "cs_onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, animSpec, label = "cs_sv")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, animSpec, label = "cs_onSv")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, animSpec, label = "cs_sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, animSpec, label = "cs_sch")
    val outline by animateColorAsState(target.outline, animSpec, label = "cs_outline")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        outline = outline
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

    val targetScheme = if (isDark) ResonanceDarkColorScheme else ResonanceLightColorScheme
    val animatedScheme = if (reduceMotion) targetScheme else animateColorScheme(targetScheme)
    val neuPalette = if (isDark) DarkNeumorphicColors else LightNeumorphicColors

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalIsDarkTheme provides isDark,
        LocalNeumorphicColors provides neuPalette
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = ResonanceTypography,
            shapes = ResonanceShapes,
            content = content
        )
    }
}
