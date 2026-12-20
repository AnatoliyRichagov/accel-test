package com.example.acceltest.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.example.acceltest.ui.theme.AccelTestColor

/**
 * Typography for the high-contrast, text-based UI.
 *
 * Per DESIGN.md §5.2 the interval label is slightly larger than the timer text so the visual
 * hierarchy stays clear while driving, and the timer uses a monospace font so the digits do
 * not jitter while they update.
 */
object AccelTestType {

    val BodyLarge = TextStyle(
        fontSize = 18.sp,
        color = AccelTestColor.OnSurfaceHighEmphasis,
    )

    val BodyMedium = TextStyle(
        fontSize = 15.sp,
        color = AccelTestColor.OnSurface,
    )

    val BodySmall = TextStyle(
        fontSize = 13.sp,
        color = AccelTestColor.OnSurface,
    )

    /** Interval label, e.g. "0 - 100 km/h". Slightly larger than the timer. */
    val IntervalLabel = TextStyle(
        fontSize = 22.sp,
        color = AccelTestColor.OnSurfaceHighEmphasis,
    )

    /** Primary timer readout, formatted as `mm:ss.SSS`. */
    val TimerDisplay = TextStyle(
        fontSize = 20.sp,
        fontFamily = FontFamily.Monospace,
        color = AccelTestColor.Primary,
    )

    /** Compact timer readout used in compact layouts such as the history list. */
    val TimerDisplaySmall = TextStyle(
        fontSize = 18.sp,
        fontFamily = FontFamily.Monospace,
        color = AccelTestColor.Primary,
    )

    val Label = TextStyle(
        fontSize = 15.sp,
        color = AccelTestColor.OnSurface,
    )

    val Heading = TextStyle(
        fontSize = 20.sp,
        color = AccelTestColor.OnSurfaceHighEmphasis,
    )
}
