package com.wattch.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val WattchLightColorScheme = lightColorScheme(
    primary = WattchPrimary,
    onPrimary = WattchOnPrimary,

    secondary = WattchSecondary,
    onSecondary = WattchOnSecondary,

    tertiary = WattchAccent,
    onTertiary = WattchPrimary,

    tertiaryContainer = WattchTertiaryContainer,
    onTertiaryContainer = WattchOnTertiaryContainer,

    background = WattchBackground,
    onBackground = WattchOnBackground,

    surface = WattchCard,
    onSurface = WattchOnSurface,

    surfaceVariant = WattchSurfaceVariant,
    onSurfaceVariant = WattchOnSurfaceVariant,

    outline = WattchOutline,

    error = StatusOverdue,
    onError = OnStatusOverdue
)

private val WattchDarkColorScheme = darkColorScheme(
    primary = WattchDarkPrimary,
    onPrimary = WattchDarkOnPrimary,

    secondary = WattchDarkSecondary,
    onSecondary = WattchDarkOnSecondary,

    tertiary = WattchDarkSecondary,
    onTertiary = WattchDarkOnSecondary,

    tertiaryContainer = WattchDarkTertiaryContainer,
    onTertiaryContainer = WattchDarkOnTertiaryContainer,

    background = WattchDarkBackground,
    onBackground = WattchDarkOnBackground,

    surface = WattchDarkSurface,
    onSurface = WattchDarkOnSurface,

    surfaceVariant = WattchDarkSurfaceVariant,
    onSurfaceVariant = WattchDarkOnSurfaceVariant,

    outline = WattchDarkOutline,

    error = WattchDarkError,
    onError = WattchDarkOnError
)

@Composable
fun WattchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        WattchDarkColorScheme
    } else {
        WattchLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WattchTypography,
        content = content
    )
}