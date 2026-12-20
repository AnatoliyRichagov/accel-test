package com.example.acceltest.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.comparisons.compareBy
import com.example.acceltest.domain.repository.SensorRepository
import com.example.acceltest.domain.usecase.AddIntervalUseCase
import com.example.acceltest.domain.usecase.DeleteIntervalUseCase
import com.example.acceltest.domain.usecase.ObserveIntervalsUseCase
import com.example.acceltest.domain.usecase.ObserveStartSensitivityUseCase
import com.example.acceltest.domain.usecase.ObserveTestStateUseCase
import com.example.acceltest.domain.usecase.ResetTestUseCase
import com.example.acceltest.domain.usecase.SaveTestRunUseCase
import com.example.acceltest.domain.usecase.SyncIntervalsUseCase
import com.example.acceltest.ui.main.components.AddIntervalDialog
import com.example.acceltest.ui.main.components.GpsStatusBar
import com.example.acceltest.ui.main.components.IntervalRow
import com.example.acceltest.ui.main.components.MainMenuButton
import com.example.acceltest.ui.main.components.ResetButton
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/**
 * Main text-based screen: interval rows, timers, add and reset actions, and the GPS status bar.
 *
 * Wireframe per DESIGN.md §5:
 *   ☰  ACCELERATION TESTER                   ↻
 *   0 - 30 km/h                    00:02.145   X
 *   0 - 60 km/h                    00:04.890   X
 *   ...
 *   [ + ADD INTERVAL ]
 *   GPS: 3D Fix (High Acc) | Sat: 14 | Acc: ±1.1m
 *
 * The screen is purely declarative: all state comes from [MainViewModel], which owns the
 * [com.example.acceltest.domain.engine.AccelerationTestEngine] and the sensor subscription.
 */
@Composable
fun MainScreen(
    engine: com.example.acceltest.domain.engine.AccelerationTestEngine,
    observeIntervalsUseCase: ObserveIntervalsUseCase,
    addIntervalUseCase: AddIntervalUseCase,
    deleteIntervalUseCase: DeleteIntervalUseCase,
    resetTestUseCase: ResetTestUseCase,
    saveTestRunUseCase: SaveTestRunUseCase,
    observeTestStateUseCase: ObserveTestStateUseCase,
    syncIntervalsUseCase: SyncIntervalsUseCase,
    observeStartSensitivityUseCase: ObserveStartSensitivityUseCase,
    sensorRepository: SensorRepository,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel: MainViewModel = viewModel {
        MainViewModel(
            engine = engine,
            sensorRepository = sensorRepository,
            observeIntervalsUseCase = observeIntervalsUseCase,
            addIntervalUseCase = addIntervalUseCase,
            deleteIntervalUseCase = deleteIntervalUseCase,
            resetTestUseCase = resetTestUseCase,
            saveTestRunUseCase = saveTestRunUseCase,
            observeTestStateUseCase = observeTestStateUseCase,
            syncIntervalsUseCase = syncIntervalsUseCase,
            observeStartSensitivityUseCase = observeStartSensitivityUseCase,
        )
    }

    val uiState = viewModel.uiState.value

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Header row: hamburger + title + reset arrow, all on the same visual level.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 0.dp, top = 8.dp, end = 0.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainMenuButton(
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
            )

            Text(
                text = "ACCELERATION TESTER",
                style = AccelTestType.Heading,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )

            ResetButton(
                onClick = { viewModel.resetTimers() },
            )
        }

        Divider()

        // Live GPS speed displayed below the header and above the interval list.
        Row(
            modifier = Modifier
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
                    text = "GPS SPEED:",
                    style = AccelTestType.Heading.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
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
                    text = String.format("%.1f", uiState.currentSpeedKmh) + " km/h",
                    style = AccelTestType.TimerDisplaySmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = AccelTestColor.Primary,
                )
            }
        }

        // Interval rows list, separated by a horizontal line.
        // Intervals are displayed slowest first: ascending start speed, then target speed.
        val sortedIntervals = uiState.intervals.sortedWith(compareBy({ it.startSpeed }, { it.targetSpeed }))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            itemsIndexed(
                items = sortedIntervals,
                key = { _, interval -> interval.label },
            ) { index, interval ->
                IntervalRow(
                    intervalTimer = viewModel.timerFor(interval),
                    onDelete = { viewModel.deleteInterval(interval.label) },
                )
                if (index < sortedIntervals.lastIndex) {
                    Divider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        // Validation feedback for rejected intervals.
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = AccelTestType.BodySmall,
                color = AccelTestColor.Error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // Add interval button (full width, primary).
        Button(
            onClick = { viewModel.openAddDialog() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 64.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccelTestColor.PrimaryContainer,
            ),
        ) {
            Text(
                text = "+ ADD INTERVAL",
                style = AccelTestType.BodyMedium.copy(
                    color = Color.Black,
                ),
            )
        }

        // GPS status bar.
        GpsStatusBar(
            gpsFix = uiState.gpsFix,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 16.dp),
        )

        if (uiState.isAddIntervalDialogOpen) {
            AddIntervalDialog(
                visible = true,
                onDismiss = { viewModel.closeAddDialog() },
                onAdd = { interval -> viewModel.addInterval(interval) },
                externalError = uiState.errorMessage,
                onClearError = viewModel::clearError,
            )
        }
    }
}

/** Simple divider line. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(AccelTestColor.OnSurfaceDisabled.copy(alpha = 0.35f)),
    ) { }
}
