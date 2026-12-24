package com.example.ui.theme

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
data class TygramExtendedColors(
    val divider: Color,
    val bubbleIncoming: Color,
    val bubbleOutgoing: Color,
    val bubbleOutgoingText: Color,
    val accentBlue: Color,
    val accentBlueContainer: Color,
    val accentGreen: Color,
    val accentAmber: Color,
    val accentRed: Color,
    val textTertiary: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val pillPrimaryBg: Color,
    val pillPrimaryFg: Color,
    val isDark: Boolean,
)

private val DarkExtended = TygramExtendedColors(
    divider = TygramDivider,
    bubbleIncoming = TygramSurfaceHigh,
    bubbleOutgoing = TygramIndigo,
    bubbleOutgoingText = TygramWhite,
    accentBlue = TygramBlue,
    accentBlueContainer = TygramBlueSoft,
    accentGreen = TygramGreen,
    accentAmber = TygramAmber,
    accentRed = TygramRed,
    textTertiary = TygramTextTertiaryDark,
    surfaceCard = TygramSurfaceLow,
    surfaceElevated = TygramSurface,
    pillPrimaryBg = TygramWhite,
    pillPrimaryFg = TygramBlack,
    isDark = true,
)

private val LightExtended = TygramExtendedColors(
    divider = TygramLightDivider,
    bubbleIncoming = TygramLightSurface,
    bubbleOutgoing = TygramIndigo,
    bubbleOutgoingText = TygramWhite,
    accentBlue = TygramBlue,
    accentBlueContainer = Color(0xFFDCEAFF),
    accentGreen = Color(0xFF16A34A),
    accentAmber = Color(0xFFD97706),
    accentRed = Color(0xFFDC2626),
    textTertiary = TygramTextTertiaryLight,
    surfaceCard = TygramLightSurfaceLow,
    surfaceElevated = TygramLightSurface,
    pillPrimaryBg = TygramTextPrimaryLight,
    pillPrimaryFg = TygramLightBg,
    isDark = false,
)

val LocalTygramColors = staticCompositionLocalOf { DarkExtended }

private val TygramDarkColorScheme = darkColorScheme(
    primary = TygramWhite,
    onPrimary = TygramBlack,
    primaryContainer = TygramSurfaceHighest,
    onPrimaryContainer = TygramWhite,
    secondary = TygramBlue,
    onSecondary = TygramWhite,
    secondaryContainer = TygramBlueSoft,
    onSecondaryContainer = TygramWhite,
    tertiary = TygramIndigo,
    onTertiary = TygramWhite,
    background = TygramBlack,
    onBackground = TygramTextPrimaryDark,
    surface = TygramBlack,
    onSurface = TygramTextPrimaryDark,
    surfaceVariant = TygramSurfaceHigh,
    onSurfaceVariant = TygramTextSecondaryDark,
    surfaceContainerLowest = TygramBlack,
    surfaceContainerLow = TygramSurfaceLow,
    surfaceContainer = TygramSurface,
    surfaceContainerHigh = TygramSurfaceHigh,
    surfaceContainerHighest = TygramSurfaceHighest,
    outline = TygramOutline,
    outlineVariant = TygramDivider,
    error = TygramRed,
    onError = TygramWhite,
)

private val TygramLightColorScheme = lightColorScheme(
    primary = TygramTextPrimaryLight,
    onPrimary = TygramLightBg,
    primaryContainer = TygramLightSurfaceHigh,
    onPrimaryContainer = TygramTextPrimaryLight,
    secondary = TygramBlue,
    onSecondary = TygramWhite,
    secondaryContainer = Color(0xFFDCEAFF),
    onSecondaryContainer = Color(0xFF0A2550),
    tertiary = TygramIndigo,
    onTertiary = TygramWhite,
    background = TygramLightBg,
    onBackground = TygramTextPrimaryLight,
    surface = TygramLightBg,
    onSurface = TygramTextPrimaryLight,
    surfaceVariant = TygramLightSurface,
    onSurfaceVariant = TygramTextSecondaryLight,
    surfaceContainerLowest = TygramLightBg,
    surfaceContainerLow = TygramLightSurfaceLow,
    surfaceContainer = TygramLightSurface,
    surfaceContainerHigh = TygramLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDDDDE6),
    outline = TygramLightOutline,
    outlineVariant = TygramLightDivider,
    error = Color(0xFFDC2626),
    onError = TygramWhite,
)

val TygramShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object TygramTheme {
    val colors: TygramExtendedColors
        @Composable get() = LocalTygramColors.current
}

@Composable
fun TygramTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TygramDarkColorScheme else TygramLightColorScheme
    val extendedColors = if (darkTheme) DarkExtended else LightExtended

    CompositionLocalProvider(LocalTygramColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TygramTypography,
            shapes = TygramShapes,
            content = content,
        )
    }
}
