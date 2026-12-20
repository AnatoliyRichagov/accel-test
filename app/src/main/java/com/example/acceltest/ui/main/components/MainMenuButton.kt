package com.example.acceltest.ui.main.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/** Stable test identifiers for the header menu. */
object MainMenuTags {
    const val BUTTON = "main_menu_button"
    const val HISTORY = "main_menu_history"
    const val SETTINGS = "main_menu_settings"
}

/**
 * Header hamburger button that opens the app menu.
 *
 * The menu offers the two destinations of the app: the test history and the settings screen.
 */
@Composable
fun MainMenuButton(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
            modifier = Modifier
                .testTag(MainMenuTags.BUTTON),
        ) {
            Text(
                text = "☰",
                style = AccelTestType.BodyLarge,
                color = AccelTestColor.OnSurface,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(text = "History") },
                onClick = {
                    expanded = false
                    onOpenHistory()
                },
                modifier = Modifier.testTag(MainMenuTags.HISTORY),
            )
            DropdownMenuItem(
                text = { Text(text = "Settings") },
                onClick = {
                    expanded = false
                    onOpenSettings()
                },
                modifier = Modifier.testTag(MainMenuTags.SETTINGS),
            )
        }
    }
}
