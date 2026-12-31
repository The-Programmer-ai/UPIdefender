package com.example.upidefender.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SafetyColors(
    val safe: Color,
    val safeContainer: Color,
    val onSafeContainer: Color,
    val teal: Color,
    val tealContainer: Color,
    val onTealContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningBorder: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
)

private val LightSafetyColors = SafetyColors(
    safe = SafeGreen,
    safeContainer = SafeGreenContainer,
    onSafeContainer = OnSafeGreenContainer,
    teal = TealAccent,
    tealContainer = TealContainer,
    onTealContainer = OnTealContainer,
    warning = WarningAmber,
    warningContainer = WarningAmberContainer,
    onWarningContainer = OnWarningAmberContainer,
    warningBorder = WarningAmberBorder,
    danger = AlertRed,
    dangerContainer = AlertRedContainer,
    onDangerContainer = OnAlertRedContainer,
)

private val DarkSafetyColors = SafetyColors(
    safe = SafeGreenDark,
    safeContainer = SafeGreenContainerDark,
    onSafeContainer = OnSafeGreenContainerDark,
    teal = TealAccentDark,
    tealContainer = TealContainerDark,
    onTealContainer = OnTealContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningAmberContainerDark,
    onWarningContainer = OnWarningAmberContainerDark,
    warningBorder = WarningAmberBorderDark,
    danger = AlertRedDark,
    dangerContainer = AlertRedContainerDark,
    onDangerContainer = OnAlertRedContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = OnNavyPrimaryContainer,
    secondary = SafeGreen,
    onSecondary = Color.White,
    secondaryContainer = SafeGreenContainer,
    onSecondaryContainer = OnSafeGreenContainer,
    tertiary = TealAccent,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline,
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = Color(0xFF041A33),
    primaryContainer = NavyPrimaryContainerDark,
    onPrimaryContainer = OnNavyPrimaryContainerDark,
    secondary = SafeGreenDark,
    onSecondary = Color(0xFF032413),
    secondaryContainer = SafeGreenContainerDark,
    onSecondaryContainer = OnSafeGreenContainerDark,
    tertiary = TealAccentDark,
    onTertiary = Color(0xFF061E26),
    tertiaryContainer = TealContainerDark,
    onTertiaryContainer = OnTealContainerDark,
    error = AlertRedDark,
    onError = Color(0xFF420A07),
    errorContainer = AlertRedContainerDark,
    onErrorContainer = OnAlertRedContainerDark,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
)

/** Crisp, legacy square-cornered shapes across all Material 3 components. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

val LocalSafetyColors = staticCompositionLocalOf { LightSafetyColors }

object AppTheme {
    val safetyColors: SafetyColors
        @Composable get() = LocalSafetyColors.current
}

/**
 * Intentionally disables dynamic Material You colors so warning/safe/emergency
 * semantics (amber, trust green, red, deep blue, black-slate) remain unmistakable
 * on every shopkeeper phone.
 */
@Composable
fun UPIdefenderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val safetyColors = if (darkTheme) DarkSafetyColors else LightSafetyColors

    CompositionLocalProvider(LocalSafetyColors provides safetyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
