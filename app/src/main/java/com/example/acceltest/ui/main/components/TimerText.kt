package com.example.acceltest.ui.main.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.acceltest.core.time.DurationFormatter
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/**
 * Monospace mm:ss.SSS timer display with emphasis on the millisecond part.
 *
 * Uses a monospace font so digits don't jitter while updating.
 */
@Composable
fun TimerText(
    millis: Long,
    style: androidx.compose.ui.text.TextStyle = AccelTestType.TimerDisplay,
    color: androidx.compose.ui.graphics.Color = AccelTestColor.Primary,
    modifier: Modifier = Modifier,
) {
    Text(
        text = DurationFormatter.formatMillis(millis),
        style = style.copy(color = color),
        modifier = modifier,
    )
}
