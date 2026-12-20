package com.example.acceltest.ui.main.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.acceltest.domain.model.IntervalTimer
import com.example.acceltest.domain.model.IntervalStatus
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

@Composable
fun IntervalRow(
    intervalTimer: IntervalTimer,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = when (intervalTimer.status) {
        IntervalStatus.Completed -> AccelTestColor.Primary
        IntervalStatus.Running -> AccelTestColor.Warning
        IntervalStatus.Aborted -> AccelTestColor.Error
        IntervalStatus.Idle -> AccelTestColor.OnSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = intervalTimer.interval.label,
                style = AccelTestType.IntervalLabel,
                color = AccelTestColor.OnSurfaceHighEmphasis,
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = com.example.acceltest.core.time.DurationFormatter.formatMillis(
                    intervalTimer.elapsedMillis,
                ),
                style = AccelTestType.TimerDisplay,
                color = statusColor,
            )

            Text(
                text = "X",
                style = AccelTestType.BodyMedium,
                color = AccelTestColor.Error,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable(onClick = onDelete),
            )
        }
    }
}
