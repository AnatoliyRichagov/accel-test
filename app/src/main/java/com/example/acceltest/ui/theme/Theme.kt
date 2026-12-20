package com.example.acceltest.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Material 3 color scheme for the app.
 *
 * The scheme is defined explicitly so that Material components (buttons, text fields, ripples)
 * use the same palette as the hand-styled text UI, instead of the platform default.
 */
private val AccelTestColorScheme = lightColorScheme(
    primary = AccelTestColor.Primary,
    onPrimary = Color.White,
    primaryContainer = AccelTestColor.PrimaryContainer,
    onPrimaryContainer = Color.Black,
    secondary = AccelTestColor.Primary,
    onSecondary = Color.White,
    background = AccelTestColor.Surface,
    onBackground = AccelTestColor.OnSurface,
    surface = AccelTestColor.Surface,
    onSurface = AccelTestColor.OnSurface,
    surfaceVariant = AccelTestColor.SurfaceVariant,
    onSurfaceVariant = AccelTestColor.OnSurface,
    error = AccelTestColor.Error,
    onError = Color.White,
)

@Composable
fun AccelTestTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = AccelTestColorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = AccelTestColor.Surface,
        ) {
            content()
        }
    }
}

fun RowScope.intervalRowStyle() = Modifier
    .fillMaxWidth()
    .padding(horizontal = 16.dp, vertical = 4.dp)

fun Modifier.primaryAction() = this
    .background(
        color = AccelTestColor.PrimaryContainer,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    )
    .padding(horizontal = 16.dp, vertical = 8.dp)

fun Modifier.secondaryAction() = this
    .background(
        color = AccelTestColor.Error,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    )
    .padding(horizontal = 12.dp, vertical = 6.dp)
