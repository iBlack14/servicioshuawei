package com.example.ui.theme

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
data class DiagnosticColors(
    val ok: Color,
    val okContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val blocked: Color,
    val blockedContainer: Color,
    val info: Color,
    val infoContainer: Color
)

val LocalDiagnosticColors = staticCompositionLocalOf {
    DiagnosticColors(
        ok = SignalTealLight,
        okContainer = SignalTealLightContainer,
        warning = AmberCautionLight,
        warningContainer = AmberCautionLightContainer,
        blocked = CrimsonBlockedLight,
        blockedContainer = CrimsonBlockedLightContainer,
        info = CobaltLightPrimary,
        infoContainer = CobaltLightPrimaryContainer
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = CobaltDarkPrimary,
    onPrimary = CobaltDarkOnPrimary,
    primaryContainer = CobaltDarkPrimaryContainer,
    onPrimaryContainer = CobaltDarkOnPrimaryContainer,
    secondary = SignalTealDark,
    onSecondary = Color(0xFF042622),
    secondaryContainer = SignalTealDarkContainer,
    onSecondaryContainer = SignalTealDark,
    tertiary = AmberCautionDark,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = AmberCautionDarkContainer,
    onTertiaryContainer = AmberCautionDark,
    error = CrimsonBlockedDark,
    onError = Color(0xFF33090C),
    errorContainer = CrimsonBlockedDarkContainer,
    onErrorContainer = CrimsonBlockedDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltLightPrimary,
    onPrimary = CobaltLightOnPrimary,
    primaryContainer = CobaltLightPrimaryContainer,
    onPrimaryContainer = CobaltLightOnPrimaryContainer,
    secondary = SignalTealLight,
    onSecondary = Color.White,
    secondaryContainer = SignalTealLightContainer,
    onSecondaryContainer = Color(0xFF064E47),
    tertiary = AmberCautionLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberCautionLightContainer,
    onTertiaryContainer = Color(0xFF78350F),
    error = CrimsonBlockedLight,
    onError = Color.White,
    errorContainer = CrimsonBlockedLightContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HuaweiCompatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val diagnosticColors = if (darkTheme) {
        DiagnosticColors(
            ok = SignalTealDark,
            okContainer = SignalTealDarkContainer,
            warning = AmberCautionDark,
            warningContainer = AmberCautionDarkContainer,
            blocked = CrimsonBlockedDark,
            blockedContainer = CrimsonBlockedDarkContainer,
            info = CobaltDarkPrimary,
            infoContainer = CobaltDarkPrimaryContainer
        )
    } else {
        DiagnosticColors(
            ok = SignalTealLight,
            okContainer = SignalTealLightContainer,
            warning = AmberCautionLight,
            warningContainer = AmberCautionLightContainer,
            blocked = CrimsonBlockedLight,
            blockedContainer = CrimsonBlockedLightContainer,
            info = CobaltLightPrimary,
            infoContainer = CobaltLightPrimaryContainer
        )
    }

    CompositionLocalProvider(LocalDiagnosticColors provides diagnosticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object HuaweiCompatThemeTokens {
    val status: DiagnosticColors
        @Composable get() = LocalDiagnosticColors.current
}
