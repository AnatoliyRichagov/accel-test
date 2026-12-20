package com.example.acceltest.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.acceltest.appContainer
import com.example.acceltest.ui.history.HistoryScreen
import com.example.acceltest.ui.main.MainScreen
import com.example.acceltest.ui.settings.SettingsScreen

/**
 * Root navigation between the test screen, the history log and the settings screen.
 *
 * The hamburger menu in the main screen's header offers both destinations; every secondary
 * screen returns to the test screen through its back action and through the system back button.
 */
@Composable
fun AccelTestNavHost() {
    val context = LocalContext.current
    // The container holds the engine and the repositories; it must survive recompositions.
    val container = remember(context) { context.appContainer }
    var destination by remember { mutableStateOf(AppDestination.Main) }

    // The system back button returns to the test screen instead of closing the app. On the test
    // screen the default behaviour (leaving the app) is kept.
    BackHandler(enabled = destination != AppDestination.Main) {
        destination = AppDestination.Main
    }

    when (destination) {
        AppDestination.Main -> MainScreen(
            engine = container.engine,
            observeIntervalsUseCase = container.observeIntervalsUseCase,
            addIntervalUseCase = container.addIntervalUseCase,
            deleteIntervalUseCase = container.deleteIntervalUseCase,
            resetTestUseCase = container.resetTestUseCase,
            saveTestRunUseCase = container.saveTestRunUseCase,
            observeTestStateUseCase = container.observeTestStateUseCase,
            syncIntervalsUseCase = container.syncIntervalsUseCase,
            observeStartSensitivityUseCase = container.observeStartSensitivityUseCase,
            sensorRepository = container.sensorRepository,
            onOpenHistory = { destination = AppDestination.History },
            onOpenSettings = { destination = AppDestination.Settings },
        )

        AppDestination.History -> HistoryScreen(
            observeHistoryUseCase = container.observeHistoryUseCase,
            onBack = { destination = AppDestination.Main },
        )

        AppDestination.Settings -> SettingsScreen(
            observeStartSensitivityUseCase = container.observeStartSensitivityUseCase,
            setStartSensitivityUseCase = container.setStartSensitivityUseCase,
            onBack = { destination = AppDestination.Main },
        )
    }
}

/** The screens reachable from the main screen's menu. */
private enum class AppDestination {
    Main,
    History,
    Settings,
}
