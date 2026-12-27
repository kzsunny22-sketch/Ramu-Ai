package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorSurfaceLowLight = androidx.compose.ui.graphics.Color(0xFFF6F1E9)

private val AloLightColorScheme = lightColorScheme(
    primary = IndigoTeal,
    onPrimary = OnIndigoTeal,
    primaryContainer = AquaMist,
    onPrimaryContainer = OnAquaMist,
    secondary = SaffronGlow,
    onSecondary = OnSaffronGlow,
    secondaryContainer = AmberWash,
    onSecondaryContainer = OnAmberWash,
    tertiary = GoldenLantern,
    onTertiary = OnGoldenLantern,
    tertiaryContainer = GoldTint,
    onTertiaryContainer = OnGoldTint,
    background = IvoryBackground,
    onBackground = DeepInk,
    surface = IvoryBackground,
    onSurface = DeepInk,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = SlateInk,
    surfaceContainerLowest = PearlSurface,
    surfaceContainerLow = ColorSurfaceLowLight,
    surfaceContainer = SandSurfaceVariant,
    surfaceContainerHigh = SoftStoneSurface,
    surfaceContainerHighest = SoftStoneSurface,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorLight,
    onError = OnIndigoTeal,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val AloDarkColorScheme = darkColorScheme(
    primary = LuminousTeal,
    onPrimary = OnLuminousTeal,
    primaryContainer = DeepTealContainer,
    onPrimaryContainer = OnDeepTealContainer,
    secondary = WarmAmber,
    onSecondary = OnWarmAmber,
    secondaryContainer = DeepTerracotta,
    onSecondaryContainer = OnDeepTerracotta,
    tertiary = SoftGold,
    onTertiary = OnSoftGold,
    tertiaryContainer = DeepGoldContainer,
    onTertiaryContainer = OnDeepGoldContainer,
    background = MidnightBackground,
    onBackground = CrispMist,
    surface = MidnightBackground,
    onSurface = CrispMist,
    surfaceVariant = ElevatedSlateVariant,
    onSurfaceVariant = CoolMutedInk,
    surfaceContainerLowest = MidnightBackground,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = ElevatedSlateVariant,
    surfaceContainerHigh = HighestSlateSurface,
    surfaceContainerHighest = HighestSlateSurface,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    onError = OnErrorContainerDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

val AloShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AloAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AloDarkColorScheme else AloLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AloTypography,
        shapes = AloShapes,
        content = content,
    )
}
