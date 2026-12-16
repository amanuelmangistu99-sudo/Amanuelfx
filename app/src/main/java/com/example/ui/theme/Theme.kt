package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TerminalDarkColorScheme = darkColorScheme(
    primary = EmeraldBull,
    onPrimary = Color(0xFF022C22),
    primaryContainer = EmeraldBullContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = GoldAccent,
    onSecondary = Color(0xFF271700),
    secondaryContainer = GoldAccentContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = CyanTelemetry,
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = CyanTelemetryContainer,
    onTertiaryContainer = Color(0xFFBAE6FD),
    error = CrimsonBear,
    onError = Color.White,
    errorContainer = CrimsonBearContainer,
    onErrorContainer = Color(0xFFFECACA),
    background = ObsidianBackground,
    onBackground = IceTextPrimary,
    surface = TerminalSurface,
    onSurface = IceTextPrimary,
    surfaceVariant = TerminalSurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLow = TerminalSurface,
    surfaceContainer = TerminalSurfaceElevated,
    surfaceContainerHigh = TerminalSurfaceHighest,
    outline = GridOutline,
    outlineVariant = GridOutlineSubtle
)

val TerminalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun XsychofxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TerminalDarkColorScheme,
        typography = Typography,
        shapes = TerminalShapes,
        content = content
    )
}
