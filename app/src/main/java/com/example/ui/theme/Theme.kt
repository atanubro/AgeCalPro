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
import com.example.data.prefs.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = NavyPrimary,
    onSecondary = Color.White,
    secondaryContainer = NavyContainer,
    onSecondaryContainer = OnNavyContainer,
    tertiary = TealBright,
    onTertiary = Color.White,
    background = SlateBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = IneligibleRed,
    onError = Color.White,
    errorContainer = IneligibleRedBgLight,
    onErrorContainer = IneligibleRed
)

private val DarkColorScheme = darkColorScheme(
    primary = TealLightDark,
    onPrimary = Color(0xFF002A2B),
    primaryContainer = Color(0xFF004F50),
    onPrimaryContainer = Color(0xFFCFF7F5),
    secondary = NavyLightDark,
    onSecondary = Color(0xFF002447),
    secondaryContainer = Color(0xFF163554),
    onSecondaryContainer = Color(0xFFD6E9FF),
    tertiary = TealBright,
    onTertiary = Color.White,
    background = MidnightBgDark,
    onBackground = TextPrimaryDark,
    surface = MidnightSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5A0B0B),
    errorContainer = IneligibleRedBgDark,
    onErrorContainer = Color(0xFFFECACA)
)

val AgeCalcShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AgeCalcProTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    largeTextMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = buildAgeCalcTypography(largeTextMode),
        shapes = AgeCalcShapes,
        content = content
    )
}
