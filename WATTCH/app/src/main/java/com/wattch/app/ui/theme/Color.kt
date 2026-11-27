package com.wattch.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// LIGHT MODE PALETTE
// ==========================================

// Brand colors
val WattchForestDeep = Color(0xFF0F3D23)
val WattchPrimary = Color(0xFF16502E)
val WattchForestLift = Color(0xFF2A6B42)
val WattchSecondary = Color(0xFF2E8B34)
val WattchGreenBright = Color(0xFF3F9E45)
val WattchAccent = Color(0xFFA6D99B)
val WattchTint = Color(0xFFE3F1E1)

// Background and surfaces
val WattchBackground = Color(0xFFF4F7F4)
val WattchCard = Color(0xFFFFFFFF)
val WattchTextMuted = Color(0xFF5B6B61)
val WattchOutline = Color(0xFFE1E8E2)

// Additional light Material colors
val WattchOnPrimary = Color(0xFFFFFFFF)
val WattchOnSecondary = Color(0xFF0C0C0C)
val WattchOnBackground = Color(0xFF16502E)
val WattchOnSurface = Color(0xFF16502E)
val WattchSurfaceVariant = Color(0xFFE8F0E9)
val WattchOnSurfaceVariant = Color(0xFF5B6B61)
val WattchTertiaryContainer = Color(0xFFE3F1E1)
val WattchOnTertiaryContainer = Color(0xFF16502E)


// ==========================================
// DARK MODE PALETTE
// Based on the supplied WATTCH dark dashboard
// ==========================================

// Primary
val WattchDarkPrimary = Color(0xFF1B5E3A)
val WattchDarkOnPrimary = Color(0xFFFFFFFF)

// Secondary
val WattchDarkSecondary = Color(0xFF5CC46A)
val WattchDarkOnSecondary = Color(0xFF08241A)

// Tertiary
val WattchDarkTertiaryContainer = Color(0xFF1E3527)
val WattchDarkOnTertiaryContainer = Color(0xFFD7EEDD)

// Background
val WattchDarkBackground = Color(0xFF0D1411)
val WattchDarkOnBackground = Color(0xFFE3EEE7)

// Surface
val WattchDarkSurface = Color(0xFF131C18)
val WattchDarkOnSurface = Color(0xFFE3EEE7)

// Surface variant
val WattchDarkSurfaceVariant = Color(0xFF24322B)
val WattchDarkOnSurfaceVariant = Color(0xFFA3B5AB)

// Outline
val WattchDarkOutline = Color(0xFF35453D)

// Error
val WattchDarkError = Color(0xFFFF8A7A)
val WattchDarkOnError = Color(0xFF2A0A06)

// Additional dark colors
val WattchDarkPrimaryDeep = Color(0xFF0F3D23)
val WattchDarkPrimaryLift = Color(0xFF16502E)
val WattchDarkCard = Color(0xFF131C18)
val WattchDarkMuted = Color(0xFFA3B5AB)
val WattchDarkBorder = Color(0xFF35453D)


// ==========================================
// STATUS COLORS
// ==========================================

// Light and shared status colors
val StatusPaid = Color(0xFF2E8B34)
val StatusPending = Color(0xFFB26A00)
val StatusOverdue = Color(0xFFC0392B)

// Status text colors
val OnStatusPaid = Color(0xFF0C0C0C)
val OnStatusPending = Color(0xFF0F0F0F)
val OnStatusOverdue = Color(0xFFFFFFFF)

// Dark mode status colors
val DarkStatusPaid = Color(0xFF5CC46A)
val DarkStatusPending = Color(0xFFFFC15A)
val DarkStatusOverdue = Color(0xFFFF8A7A)

val DarkOnStatusPaid = Color(0xFF08241A)
val DarkOnStatusPending = Color(0xFF2A1A00)
val DarkOnStatusOverdue = Color(0xFF2A0A06)


// ==========================================
// LIGHT MODE GRADIENTS
// ==========================================

// Main forest gradient for hero cards
val ForestGradient = Brush.linearGradient(
    colors = listOf(
        WattchForestLift,
        WattchPrimary,
        WattchForestDeep
    )
)

// Green gradient for primary actions
val ActionGradient = Brush.verticalGradient(
    colors = listOf(
        WattchGreenBright,
        WattchSecondary
    )
)

// Light screen background gradient
val LightBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFE3F1E1),
        WattchBackground,
        WattchBackground
    )
)


// ==========================================
// DARK MODE GRADIENTS
// ==========================================

// Dark hero card gradient
// Matches: dark-primary -> primary -> primary-deep
val DarkForestGradient = Brush.linearGradient(
    colors = listOf(
        WattchDarkPrimary,
        WattchPrimary,
        WattchDarkPrimaryDeep
    )
)

// Dark primary action gradient
val DarkActionGradient = Brush.verticalGradient(
    colors = listOf(
        WattchDarkSecondary,
        WattchDarkPrimary
    )
)

// Dark dashboard background gradient
val DarkBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1E3527),
        WattchDarkBackground,
        WattchDarkBackground
    )
)

// Dark chart bar gradient
val DarkChartGradient = Brush.verticalGradient(
    colors = listOf(
        WattchDarkSecondary,
        WattchDarkPrimary
    )
)