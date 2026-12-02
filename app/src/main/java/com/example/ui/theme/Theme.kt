package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SalingoLightColorScheme = lightColorScheme(
    primary = DarkBurgundy,
    onPrimary = WarmIvory,
    primaryContainer = SoftBurgundy,
    onPrimaryContainer = WarmIvory,
    secondary = TenunGold,
    onSecondary = DarkText,
    secondaryContainer = TenunGoldSoft,
    onSecondaryContainer = DarkBurgundy,
    tertiary = SageGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SageGreenSoft,
    onTertiaryContainer = DarkText,
    background = WarmIvory,
    onBackground = DarkText,
    surface = WarmIvory,
    onSurface = DarkText,
    surfaceVariant = DustyRose,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = WarmIvorySurface,
    surfaceContainer = WarmIvoryElevated,
    surfaceContainerHigh = DustyRose,
    outline = DustyRoseDark,
    outlineVariant = DustyRose,
    error = IncorrectRed,
    onError = PureWhite,
    errorContainer = IncorrectRedContainer,
    onErrorContainer = IncorrectRed
)

private val SalingoDarkColorScheme = darkColorScheme(
    primary = TenunGold,
    onPrimary = DarkBurgundy,
    primaryContainer = SoftBurgundy,
    onPrimaryContainer = WarmIvory,
    secondary = DustyRose,
    onSecondary = DarkBurgundy,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = TenunGold,
    tertiary = SageGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SageGreenDark,
    onTertiaryContainer = WarmIvory,
    background = DarkSurfaceBase,
    onBackground = LightTextOnDark,
    surface = DarkSurfaceBase,
    onSurface = LightTextOnDark,
    surfaceVariant = DarkSurfaceCard,
    onSurfaceVariant = MutedTextOnDark,
    surfaceContainerLowest = DarkSurfaceBase,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = SoftBurgundy,
    outline = SoftBurgundy,
    outlineVariant = DarkSurfaceElevated,
    error = IncorrectRedContainer,
    onError = IncorrectRed,
    errorContainer = IncorrectRed,
    onErrorContainer = WarmIvory
)

val SalingoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SalingoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SalingoDarkColorScheme else SalingoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SalingoShapes,
        content = content
    )
}
