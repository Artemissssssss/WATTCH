package com.wattch.app.ui.theme

import androidx.compose.material3.MaterialTheme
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

@Composable
fun WattchTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WattchLightColorScheme,
        typography = WattchTypography,
        content = content
    )
}