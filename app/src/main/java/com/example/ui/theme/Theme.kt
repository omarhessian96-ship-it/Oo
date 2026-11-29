package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MonaasbaLightScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CrispWhite,
    primaryContainer = ForestGreenLight,
    onPrimaryContainer = WarmCream,
    secondary = LuxuryGold,
    onSecondary = OnGold,
    secondaryContainer = LuxuryGoldContainer,
    onSecondaryContainer = ForestGreenDark,
    tertiary = SuccessEmerald,
    onTertiary = CrispWhite,
    background = WarmBeige,
    onBackground = InkCharcoal,
    surface = CrispWhite,
    onSurface = InkCharcoal,
    surfaceVariant = SoftSand,
    onSurfaceVariant = MutedSage,
    outline = OutlineBeige,
    error = ErrorRed,
    onError = CrispWhite
)

private val MonaasbaDarkScheme = darkColorScheme(
    primary = LuxuryGoldBright,
    onPrimary = ForestGreenDark,
    primaryContainer = ForestGreenLight,
    onPrimaryContainer = WarmCream,
    secondary = LuxuryGold,
    onSecondary = OnGold,
    secondaryContainer = ForestGreen,
    onSecondaryContainer = LuxuryGoldContainer,
    tertiary = SuccessEmerald,
    onTertiary = CrispWhite,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceVariant,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    outline = ForestGreenLight,
    error = ErrorRed,
    onError = CrispWhite
)

val MonaasbaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MonaasbaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MonaasbaDarkScheme else MonaasbaLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MonaasbaTypography,
        shapes = MonaasbaShapes,
        content = content
    )
}
