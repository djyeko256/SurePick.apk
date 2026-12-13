package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SurePickDarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = TurfMidnight,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = PitchLime,
    onSecondary = TurfMidnight,
    secondaryContainer = LimeContainer,
    onSecondaryContainer = PitchLime,
    tertiary = GoldBright,
    onTertiary = TurfMidnight,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = GoldBright,
    background = TurfMidnight,
    onBackground = IceText,
    surface = TurfSurface,
    onSurface = IceText,
    surfaceVariant = TurfCard,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = TurfMidnight,
    surfaceContainerLow = TurfSurface,
    surfaceContainer = TurfCard,
    surfaceContainerHigh = TurfCardElevated,
    outline = TurfOutline,
    outlineVariant = TurfOutlineStrong,
    error = CoralLoss,
    onError = IceText,
    errorContainer = CoralContainer,
    onErrorContainer = CoralLoss,
)

val SurePickShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SurePickTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SurePickDarkColorScheme,
        typography = AppTypography,
        shapes = SurePickShapes,
        content = content
    )
}
