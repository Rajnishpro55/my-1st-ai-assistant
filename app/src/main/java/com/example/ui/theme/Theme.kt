package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VelvetDarkColorScheme = darkColorScheme(
    primary = RoseBlossom,
    onPrimary = VelvetPlumDeep,
    primaryContainer = RoseContainer,
    onPrimaryContainer = OnRoseContainer,
    secondary = MarigoldGold,
    onSecondary = VelvetPlumDeep,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = OnMarigoldContainer,
    tertiary = LotusLavender,
    onTertiary = VelvetPlumDeep,
    background = VelvetPlum,
    onBackground = PearlCream,
    surface = VelvetPlum,
    onSurface = PearlCream,
    surfaceVariant = VelvetCard,
    onSurfaceVariant = DustyRose,
    surfaceContainerLowest = VelvetPlumDeep,
    surfaceContainerLow = VelvetCard,
    surfaceContainer = VelvetCard,
    surfaceContainerHigh = VelvetCardElevated,
    surfaceContainerHighest = Color(0xFF422838),
    outline = MutedMauve,
    outlineVariant = VelvetCardBorder,
    error = ErrorCoral,
    onError = VelvetPlumDeep,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val RoseLightColorScheme = lightColorScheme(
    primary = RosePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = RoseContainerLight,
    onPrimaryContainer = OnRoseContainerLight,
    secondary = MarigoldLight,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainerLight,
    onSecondaryContainer = OnMarigoldContainerLight,
    tertiary = Color(0xFF7B4DA3),
    onTertiary = Color.White,
    background = IvoryBlush,
    onBackground = PlumInk,
    surface = IvoryBlush,
    onSurface = PlumInk,
    surfaceVariant = IvoryCardSoft,
    onSurfaceVariant = PlumMuted,
    surfaceContainerLowest = IvoryCard,
    surfaceContainerLow = IvoryCard,
    surfaceContainer = IvoryCardSoft,
    surfaceContainerHigh = Color(0xFFFFE4E9),
    surfaceContainerHighest = Color(0xFFFAD8E0),
    outline = PlumMuted,
    outlineVariant = IvoryBorder,
    error = ErrorLight,
    onError = Color.White
)

data class PyaariExtendedColors(
    val cardBorder: Color,
    val orbCore: Color,
    val orbGlow: Color,
    val onlineDot: Color,
    val isDark: Boolean
)

val LocalPyaariColors = staticCompositionLocalOf {
    PyaariExtendedColors(
        cardBorder = VelvetCardBorder,
        orbCore = RoseBlossom,
        orbGlow = MarigoldGold,
        onlineDot = SuccessMint,
        isDark = true
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun PyaariTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VelvetDarkColorScheme else RoseLightColorScheme
    val extendedColors = if (darkTheme) {
        PyaariExtendedColors(
            cardBorder = VelvetCardBorder,
            orbCore = RoseBlossom,
            orbGlow = MarigoldGold,
            onlineDot = SuccessMint,
            isDark = true
        )
    } else {
        PyaariExtendedColors(
            cardBorder = IvoryBorder,
            orbCore = RosePrimaryLight,
            orbGlow = MarigoldLight,
            onlineDot = Color(0xFF2E9C66),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalPyaariColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
