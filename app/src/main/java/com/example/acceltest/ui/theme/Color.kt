package com.example.acceltest.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * High-contrast color palette for the text-first UI.
 *
 * Per DESIGN.md §5 the app uses a light background with dark, high-contrast text: the interval
 * labels, the app title and the menu button are rendered in black / dark grey so they stay
 * readable, while the timer digits use a dark green accent that is legible on white.
 */
object AccelTestColor {

    // --- Backgrounds ---------------------------------------------------------
    val Surface = Color(0xFFFFFFFF)   // white app background
    val SurfaceVariant = Color(0xFFECECEC)   // light grey for cards/rows
    val SurfaceInverse = Color(0xFF121212)   // dark, used for inverted surfaces

    // --- Text ----------------------------------------------------------------
    val OnSurface = Color(0xFF212121)   // dark grey for body text
    val OnSurfaceHighEmphasis = Color(0xFF000000)   // black for titles and interval labels
    val OnSurfaceDisabled = Color(0xFF616161)   // dimmed for disabled states

    // --- Accents -------------------------------------------------------------
    val Primary = Color(0xFF007A33)   // dark green for timer text and accent icons
    val PrimaryContainer = Color(0xFF00E676)   // bright green for filled buttons
    val Error = Color(0xFFC62828)   // dark red for errors / stopped states
    val Warning = Color(0xFFA65C00)   // dark amber for warnings

    // --- Status --------------------------------------------------------------
    val GpsConnected = Color(0xFF007A33)   // green
    val GpsDisconnected = Color(0xFFC62828)   // red
    val GpsLowAccuracy = Color(0xFFA65C00)   // amber
}
