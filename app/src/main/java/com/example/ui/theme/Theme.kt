package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val WhiteLightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = PureWhite,
    primaryContainer = EmeraldSoftTint,
    onPrimaryContainer = DeepEmeraldDark,
    secondary = TrustBlue,
    onSecondary = PureWhite,
    secondaryContainer = TrustBlueTint,
    onSecondaryContainer = TrustBlue,
    tertiary = CrimsonBlood,
    onTertiary = PureWhite,
    tertiaryContainer = CrimsonTint,
    onTertiaryContainer = CrimsonBlood,
    background = PureWhite,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SoftCloudWhite,
    onSurfaceVariant = SlateBody,
    outline = EmbossedBorderSubtle,
    outlineVariant = SoftIceWhite,
    error = CrimsonBlood,
    onError = PureWhite,
    errorContainer = CrimsonTint,
    onErrorContainer = CrimsonBlood
)

private val SlateDarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = DarkCanvas,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkTrustBlue,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkTrustBlueContainer,
    onSecondaryContainer = DarkTrustBlueOnContainer,
    tertiary = DarkCrimson,
    onTertiary = DarkCanvas,
    tertiaryContainer = DarkCrimsonContainer,
    onTertiaryContainer = DarkCrimsonOnContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkBody,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = DarkCrimson,
    onError = DarkCanvas,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = DarkCrimsonOnContainer
)

val LocalAppDarkTheme = staticCompositionLocalOf { false }

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ManobotarSebaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SlateDarkColorScheme else WhiteLightColorScheme
    CompositionLocalProvider(LocalAppDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
