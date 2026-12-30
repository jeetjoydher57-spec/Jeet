package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBlackForContrast = androidx.compose.ui.graphics.Color(0xFF071F18)

private val CarromDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = OnBrass,
    primaryContainer = BrassContainer,
    onPrimaryContainer = BrassGold,
    secondary = LaserEmerald,
    onSecondary = ColorBlackForContrast,
    secondaryContainer = LaserEmeraldDark,
    onSecondaryContainer = LaserEmerald,
    tertiary = LaserSky,
    onTertiary = ColorBlackForContrast,
    background = EspressoBg,
    onBackground = IvoryText,
    surface = WalnutSurface,
    onSurface = IvoryText,
    surfaceVariant = WalnutSurfaceElevated,
    onSurfaceVariant = MutedSand,
    surfaceContainerLowest = EspressoBg,
    surfaceContainerLow = WalnutSurface,
    surfaceContainer = WalnutCard,
    surfaceContainerHigh = WalnutSurfaceElevated,
    surfaceContainerHighest = WalnutOutlineSubtle,
    outline = WalnutOutline,
    outlineVariant = WalnutOutlineSubtle,
    error = FoulCoral,
    onError = IvoryText,
    errorContainer = FoulContainer,
    onErrorContainer = FoulCoral,
)

val CarromShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CarromAimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CarromDarkColorScheme,
        typography = CarromTypography,
        shapes = CarromShapes,
        content = content,
    )
}
