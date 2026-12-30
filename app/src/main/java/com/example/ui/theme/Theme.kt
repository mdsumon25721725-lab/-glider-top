package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GliderDarkColorScheme =
  darkColorScheme(
    primary = GliderBlueDark,
    onPrimary = Color(0xFF002A6B),
    primaryContainer = GliderBlueDarkContainer,
    onPrimaryContainer = GliderOnBlueDarkContainer,
    secondary = GliderTealDark,
    onSecondary = Color(0xFF003731),
    secondaryContainer = GliderTealDarkContainer,
    onSecondaryContainer = GliderOnTealDarkContainer,
    tertiary = GliderAmberDark,
    onTertiary = Color(0xFF422700),
    tertiaryContainer = GliderAmberDarkContainer,
    onTertiaryContainer = GliderOnAmberDarkContainer,
    background = GliderDarkBg,
    onBackground = GliderDarkInk,
    surface = GliderDarkSurface,
    onSurface = GliderDarkInk,
    surfaceVariant = GliderDarkSurfaceVariant,
    onSurfaceVariant = GliderDarkInkMuted,
    outline = GliderDarkOutline,
    outlineVariant = GliderDarkOutlineVariant,
    error = GliderErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = GliderErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = Color(0xFF060B14),
    surfaceContainerLow = Color(0xFF0E1626),
    surfaceContainer = GliderDarkSurface,
    surfaceContainerHigh = Color(0xFF172236),
    surfaceContainerHighest = Color(0xFF1F2D45),
  )

private val GliderLightColorScheme =
  lightColorScheme(
    primary = GliderBlue,
    onPrimary = Color.White,
    primaryContainer = GliderBlueContainer,
    onPrimaryContainer = GliderOnBlueContainer,
    secondary = GliderTeal,
    onSecondary = Color.White,
    secondaryContainer = GliderTealContainer,
    onSecondaryContainer = GliderOnTealContainer,
    tertiary = GliderAmber,
    onTertiary = Color.White,
    tertiaryContainer = GliderAmberContainer,
    onTertiaryContainer = GliderOnAmberContainer,
    background = GliderLightBg,
    onBackground = GliderLightInk,
    surface = GliderLightSurface,
    onSurface = GliderLightInk,
    surfaceVariant = GliderLightSurfaceVariant,
    onSurfaceVariant = GliderLightInkMuted,
    outline = GliderLightOutline,
    outlineVariant = GliderLightOutlineVariant,
    error = GliderErrorLight,
    onError = Color.White,
    errorContainer = GliderErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFF1F5FB),
    surfaceContainerHigh = Color(0xFFEAF0F8),
    surfaceContainerHighest = Color(0xFFE2EAF4),
  )

val GliderShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun GliderTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) GliderDarkColorScheme else GliderLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = GliderTypography,
    shapes = GliderShapes,
    content = content,
  )
}
