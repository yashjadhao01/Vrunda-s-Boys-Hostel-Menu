package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = SaffronOnPrimary,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = SaffronOnContainer,
    secondary = TurmericSecondary,
    onSecondary = TurmericOnSecondary,
    secondaryContainer = TurmericContainer,
    onSecondaryContainer = TurmericOnContainer,
    tertiary = MintTertiary,
    onTertiary = MintOnTertiary,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = MintOnContainer,
    background = CreamBackground,
    onBackground = EspressoOnSurface,
    surface = WarmSurface,
    onSurface = EspressoOnSurface,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = EspressoMuted,
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSaffronPrimary,
    onPrimary = DarkSaffronOnPrimary,
    primaryContainer = DarkSaffronContainer,
    onPrimaryContainer = DarkSaffronOnContainer,
    secondary = DarkTurmericSecondary,
    onSecondary = DarkSaffronOnPrimary,
    secondaryContainer = DarkTurmericContainer,
    onSecondaryContainer = DarkTurmericOnContainer,
    tertiary = DarkMintTertiary,
    onTertiary = DarkSaffronOnPrimary,
    tertiaryContainer = DarkMintContainer,
    onTertiaryContainer = DarkMintOnContainer,
    background = DarkCocoaBackground,
    onBackground = DarkOnSurface,
    surface = DarkCocoaSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkCocoaSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline
)

val VrundaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VrundaMessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VrundaTypography,
        shapes = VrundaShapes,
        content = content
    )
}
