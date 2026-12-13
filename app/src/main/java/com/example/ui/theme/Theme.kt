package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ProntiqPastels(
    val lavender: Color,
    val onLavender: Color,
    val sage: Color,
    val onSage: Color,
    val peach: Color,
    val onPeach: Color,
    val mist: Color,
    val onMist: Color,
    val border: Color,
    val isDark: Boolean
)

private val LightPastels = ProntiqPastels(
    lavender = LavenderSoft,
    onLavender = LavenderDeep,
    sage = SageSoft,
    onSage = SageAccent,
    peach = PeachSoft,
    onPeach = PeachAccent,
    mist = MistSoft,
    onMist = MistAccent,
    border = LightBorder,
    isDark = false
)

private val DarkPastels = ProntiqPastels(
    lavender = LavenderDarkContainer,
    onLavender = Color(0xFFDCD5F7),
    sage = SageDarkContainer,
    onSage = Color(0xFFC5E3DA),
    peach = PeachDarkContainer,
    onPeach = Color(0xFFF0D5BA),
    mist = MistDarkContainer,
    onMist = Color(0xFFC8DCF2),
    border = DarkBorder,
    isDark = true
)

val LocalProntiqPastels = staticCompositionLocalOf { LightPastels }

private val ProntiqShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ProntiqTheme(
    darkTheme: Boolean = false,
    accentKey: String = "LAVENDER",
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val accentColorLight = when (accentKey) {
        "SAGE" -> SageAccent
        "MIST" -> MistAccent
        "PEACH" -> PeachAccent
        else -> LavenderAccent
    }
    val accentContainerLight = when (accentKey) {
        "SAGE" -> SageSoft
        "MIST" -> MistSoft
        "PEACH" -> PeachSoft
        else -> LavenderSoft
    }
    val accentColorDark = when (accentKey) {
        "SAGE" -> Color(0xFF9AC9BA)
        "MIST" -> Color(0xFFA0C2E4)
        "PEACH" -> Color(0xFFE3BE9B)
        else -> Color(0xFFC6BBEF)
    }
    val accentContainerDark = when (accentKey) {
        "SAGE" -> SageDarkContainer
        "MIST" -> MistDarkContainer
        "PEACH" -> PeachDarkContainer
        else -> LavenderDarkContainer
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColorDark,
            onPrimary = DarkBg,
            primaryContainer = accentContainerDark,
            onPrimaryContainer = TextPrimaryDark,
            secondary = Color(0xFFA7CFC2),
            onSecondary = DarkBg,
            secondaryContainer = SageDarkContainer,
            onSecondaryContainer = Color(0xFFD5EFE7),
            tertiary = Color(0xFFE5C4A2),
            onTertiary = DarkBg,
            tertiaryContainer = PeachDarkContainer,
            onTertiaryContainer = Color(0xFFF7E2CE),
            background = DarkBg,
            onBackground = TextPrimaryDark,
            surface = DarkSurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = TextSecondaryDark,
            outline = DarkBorder,
            outlineVariant = Color(0xFF33303B),
            error = Color(0xFFE29B9B),
            onError = DarkBg,
            errorContainer = ErrorContainerDark,
            onErrorContainer = Color(0xFFF8D6D6)
        )
    } else {
        lightColorScheme(
            primary = accentColorLight,
            onPrimary = Color.White,
            primaryContainer = accentContainerLight,
            onPrimaryContainer = TextPrimaryLight,
            secondary = SageAccent,
            onSecondary = Color.White,
            secondaryContainer = SageSoft,
            onSecondaryContainer = TextPrimaryLight,
            tertiary = PeachAccent,
            onTertiary = Color.White,
            tertiaryContainer = PeachSoft,
            onTertiaryContainer = TextPrimaryLight,
            background = OffWhiteBg,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = TextSecondaryLight,
            outline = LightBorder,
            outlineVariant = Color(0xFFEAE5DC),
            error = ErrorSoft,
            onError = Color.White,
            errorContainer = ErrorContainerLight,
            onErrorContainer = Color(0xFF6B2828)
        )
    }

    val pastels = if (darkTheme) DarkPastels else LightPastels

    CompositionLocalProvider(LocalProntiqPastels provides pastels) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildProntiqTypography(fontScale),
            shapes = ProntiqShapes,
            content = content
        )
    }
}

object ProntiqColors {
    val pastels: ProntiqPastels
        @Composable get() = LocalProntiqPastels.current
}
