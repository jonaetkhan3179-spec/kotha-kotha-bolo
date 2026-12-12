package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KothaLightColorScheme = lightColorScheme(
    primary = KothaPink,
    onPrimary = PureWhite,
    primaryContainer = KothaPinkLight,
    onPrimaryContainer = KothaPinkDark,
    secondary = KothaPurple,
    onSecondary = PureWhite,
    secondaryContainer = KothaPurpleLight,
    onSecondaryContainer = KothaPurpleDark,
    tertiary = GoldCoin,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = CardBorderLight,
    error = DangerRed,
    onError = PureWhite,
)

private val KothaDarkColorScheme = darkColorScheme(
    primary = KothaPink,
    onPrimary = PureWhite,
    primaryContainer = KothaPinkDark,
    onPrimaryContainer = KothaPinkLight,
    secondary = KothaPurple,
    onSecondary = PureWhite,
    secondaryContainer = KothaPurpleDark,
    onSecondaryContainer = KothaPurpleLight,
    tertiary = GoldCoin,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = CardBorderDark,
    error = DangerRed,
    onError = PureWhite,
)

val KothaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun KothaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KothaDarkColorScheme else KothaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KothaTypography,
        shapes = KothaShapes,
        content = content,
    )
}
