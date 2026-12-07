package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val CraftsmanLightColorScheme = lightColorScheme(
    primary = PonderosaPine,
    onPrimary = LinenSurface,
    primaryContainer = PonderosaPineContainer,
    onPrimaryContainer = OnPonderosaPineContainer,
    secondary = RedRocksTerracotta,
    onSecondary = LinenSurface,
    secondaryContainer = RedRocksContainer,
    onSecondaryContainer = OnRedRocksContainer,
    tertiary = GoldenAspen,
    onTertiary = LinenSurface,
    tertiaryContainer = GoldenAspenContainer,
    onTertiaryContainer = OnGoldenAspenContainer,
    background = SandstoneBackground,
    onBackground = EspressoInk,
    surface = LinenSurface,
    onSurface = EspressoInk,
    surfaceVariant = CraftsmanSandSurfaceVariant,
    onSurfaceVariant = CedarStoneMuted,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = CraftsmanErrorLight,
    errorContainer = CraftsmanErrorContainerLight
)

private val CraftsmanDarkColorScheme = darkColorScheme(
    primary = SoftSagePine,
    onPrimary = OnSoftSagePine,
    primaryContainer = SoftSagePineContainer,
    onPrimaryContainer = OnSoftSagePineContainer,
    secondary = WarmClay,
    onSecondary = OnWarmClay,
    secondaryContainer = WarmClayContainer,
    onSecondaryContainer = OnWarmClayContainer,
    tertiary = SoftAspenGold,
    onTertiary = OnSoftAspenGold,
    tertiaryContainer = SoftAspenGoldContainer,
    onTertiaryContainer = OnSoftAspenGoldContainer,
    background = TimberBackground,
    onBackground = ParchmentTextDark,
    surface = TimberSurface,
    onSurface = ParchmentTextDark,
    surfaceVariant = TimberSurfaceVariant,
    onSurfaceVariant = WarmStoneTextDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = TimberOutline,
    outlineVariant = TimberOutlineVariant,
    error = CraftsmanErrorDark,
    errorContainer = CraftsmanErrorContainerDark
)

val HearthsteadShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HearthsteadTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) CraftsmanDarkColorScheme else CraftsmanLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HearthsteadTypography,
        shapes = HearthsteadShapes,
        content = content
    )
}
