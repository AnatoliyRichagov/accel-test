package com.example.acceltest.ui.main.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.acceltest.domain.model.GpsFix
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/**
 * Bottom text bar showing GPS fix, satellites, and accuracy.
 *
 * Per DESIGN.md §5: "GPS Status: [Fix Type] | Satellites: [Count] | Accuracy: [±X.X m]".
 *
 * The satellite count is the live count reported by the GNSS receiver: satellites used in the
 * current fix, or the satellites in view while no fix is available.
 */
@Composable
fun GpsStatusBar(
    gpsFix: GpsFix,
    modifier: Modifier = Modifier,
) {
    val statusColor = when (gpsFix.statusLabel) {
        "High Acc" -> AccelTestColor.GpsConnected
        "Low Acc" -> AccelTestColor.GpsLowAccuracy
        else -> AccelTestColor.GpsDisconnected
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "GPS Status: ${gpsFix.statusLabel}",
            style = AccelTestType.BodySmall,
            color = statusColor,
        )
        Text(
            text = " | Sat: ${gpsFix.displayedSatelliteCount}",
            style = AccelTestType.BodySmall,
            color = com.example.acceltest.ui.theme.AccelTestColor.OnSurfaceDisabled,
        )
        Text(
            text = " | Acc: ±${gpsFix.accuracyMeters.toString().takeWhile { it != '.' }}.${gpsFix.accuracyMeters.toString().substringAfter('.').take(1)}m",
            style = AccelTestType.BodySmall,
            color = com.example.acceltest.ui.theme.AccelTestColor.OnSurfaceDisabled,
        )
    }
}
