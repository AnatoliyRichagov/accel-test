package com.example.acceltest.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.acceltest.core.time.DurationFormatter
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.usecase.ObserveHistoryUseCase
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/**
 * History log screen: timestamped past runs with the measured time of every interval.
 */
@Composable
fun HistoryScreen(
    observeHistoryUseCase: ObserveHistoryUseCase,
    onBack: () -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel {
        HistoryViewModel(observeHistoryUseCase = observeHistoryUseCase)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Text(
            text = "HISTORY",
            style = AccelTestType.Heading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 16.dp),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
        ) {
            items(
                items = viewModel.uiState.value.runs,
                key = { it.timestampMillis.toString() },
            ) { run: TestRun ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .background(
                                color = AccelTestColor.SurfaceVariant,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            ),
                    ) {
                        Text(
                            text = java.text.SimpleDateFormat(
                                "MMM dd, HH:mm",
                                java.util.Locale.getDefault(),
                            ).format(java.util.Date(run.timestampMillis)),
                            style = AccelTestType.BodyMedium,
                            color = AccelTestColor.OnSurfaceHighEmphasis,
                        )
                        Text(
                            text = "Top speed: ${run.topSpeedReached.toString().takeWhile { it != '.' }}.${run.topSpeedReached.toString().substringAfter('.').take(1)} km/h",
                            style = AccelTestType.BodySmall,
                            color = AccelTestColor.OnSurfaceDisabled,
                        )
                        run.results.forEach { result ->
                            Text(
                                text = "${result.interval.label} = ${DurationFormatter.formatMillis(result.timeMillis)}",
                                style = AccelTestType.TimerDisplaySmall,
                                color = AccelTestColor.Primary,
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 64.dp, vertical = 12.dp),
        ) {
            Text(
                text = "BACK TO TEST",
                style = AccelTestType.BodyMedium,
            )
        }
    }
}
