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