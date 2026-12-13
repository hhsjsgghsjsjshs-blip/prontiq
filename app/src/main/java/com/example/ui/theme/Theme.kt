package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentPreset(
    val key: String,
    val label: String,
    val primary: Color,
    val soft: Color
) {
    VIOLET("VIOLET", "Roxo", ProntiqViolet, ProntiqVioletSoft),
    INDIGO("INDIGO", "Índigo", ProntiqIndigo, ProntiqIndigoSoft),
    EMERALD("EMERALD", "Esmeralda", ProntiqEmerald, ProntiqEmeraldSoft),
    CYAN("CYAN", "Ciano", ProntiqCyan, ProntiqCyanSoft),
    AMBER("AMBER", "Âmbar", ProntiqAmber, ProntiqAmberSoft),
    ROSE("ROSE", "Rosa", ProntiqRose, ProntiqRoseSoft);

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.name == key } ?: VIOLET
    }
}

private fun prontiqDarkScheme(accent: AccentPreset): ColorScheme = darkColorScheme(
    primary = accent.primary,
    onPrimary = Color(0xFF0A0A0E),
    primaryContainer = accent.primary.copy(alpha = 0.20f),
    onPrimaryContainer = accent.soft,
    secondary = accent.soft,
    onSecondary = Color(0xFF14141D),
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = SuccessGreen,
    onTertiary = Color(0xFF07150C),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = GraphiteSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = GraphiteMuted,
    outline = GraphiteBorder,
    outlineVariant = GraphiteBorder.copy(alpha = 0.6f),
    error = ErrorRed,
    onError = Color.White
)

private fun prontiqLightScheme(accent: AccentPreset): ColorScheme = lightColorScheme(
    primary = accent.primary,
    onPrimary = Color.White,
    primaryContainer = accent.primary.copy(alpha = 0.14f),
    onPrimaryContainer = accent.primary,
    secondary = accent.primary.copy(alpha = 0.8f),
    onSecondary = Color.White,
    secondaryContainer = LightElevated,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = LightBorder,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.7f),
    error = ErrorRed,
    onError = Color.White
)

val ProntiqShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ProntiqTheme(
    darkTheme: Boolean = true,
    accentKey: String = "VIOLET",
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val accent = AccentPreset.fromKey(accentKey)
    val colorScheme = if (darkTheme) prontiqDarkScheme(accent) else prontiqLightScheme(accent)
    val typography = buildProntiqTypography(fontScale.coerceIn(0.85f, 1.25f))

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = ProntiqShapes,
        content = content
    )
}
