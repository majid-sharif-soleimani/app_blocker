package com.majid.appblocker.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantic color palette for security states and status indicators.
 * Eliminates magic hex literals across UI components.
 */
object AppColors {
    val ArmedSurface = Color(0xFFFEF2F2)
    val ArmedAccent = Color(0xFFB91C1C)
    val ArmedDangerButton = Color(0xFFDC2626)
    val ArmedTextPrimary = Color(0xFF7F1D1D)
    val ArmedTextSecondary = Color(0xFF991B1B)

    val OverlayBackground = Color(0xFF991B1B)
    val OverlayTargetAccent = Color(0xFFFECACA)

    val PreparationSurface = Color(0xFFEFF6FF)
    val PreparationAccent = Color(0xFF1D4ED8)

    val StatusActive = Color(0xFF15803D)
    val StatusWarning = Color(0xFFD97706)
    val StatusNeutral = Color(0xFF64748B)
}
