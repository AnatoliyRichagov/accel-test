package com.example.acceltest.ui.navigation

/**
 * Type-safe navigation destinations for the main, history and settings screens.
 */
sealed class AccelTestDestination {
    object MainScreen : AccelTestDestination()
    object HistoryScreen : AccelTestDestination()
    object SettingsScreen : AccelTestDestination()

    val route: String
        get() = when (this) {
            is MainScreen -> "main"
            is HistoryScreen -> "history"
            is SettingsScreen -> "settings"
        }
}
