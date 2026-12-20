package com.example.acceltest.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.acceltest.core.Constants
import com.example.acceltest.domain.usecase.ObserveStartSensitivityUseCase
import com.example.acceltest.domain.usecase.SetStartSensitivityUseCase
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/** Stable test identifiers for the settings screen. */
object SettingsScreenTags {
    const val SENSITIVITY_SLIDER = "settings_sensitivity_slider"
    const val SENSITIVITY_VALUE = "settings_sensitivity_value"
    const val RESET_DEFAULT = "settings_reset_default"
}

/**
 * Settings screen with the measurement-start sensitivity.
 *
 * The sensitivity is the speed threshold above which the vehicle counts as moving and a
 * standstill measurement may start. Lower values react sooner, higher values require more speed
 * before the timer is armed. The value is persisted and applied to the engine at runtime.
 */
@Composable
fun SettingsScreen(
    observeStartSensitivityUseCase: ObserveStartSensitivityUseCase,
    setStartSensitivityUseCase: SetStartSensitivityUseCase,
    onBack: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel {
        SettingsViewModel(
            observeStartSensitivityUseCase = observeStartSensitivityUseCase,
            setStartSensitivityUseCase = setStartSensitivityUseCase,
        )
    }

    val uiState = viewModel.uiState.value

    // The slider follows the user's finger while dragging and is written to the store once the
    // interaction ends, so a drag does not produce a stream of DataStore writes.
    var sliderValue by remember(uiState.startSensitivityKmh) {
        mutableFloatStateOf(uiState.startSensitivityKmh.toFloat())
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Text(
            text = "SETTINGS",
            style = AccelTestType.Heading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 16.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(
                    color = AccelTestColor.SurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(12.dp),
        ) {
            Text(
                text = "Measurement start sensitivity",
                style = AccelTestType.BodyMedium,
                color = AccelTestColor.OnSurfaceHighEmphasis,
            )
            Text(
                text = "The speed at which the app decides the vehicle is moving and a " +
                    "measurement may start. Lower values start earlier.",
                style = AccelTestType.BodySmall,
                color = AccelTestColor.OnSurfaceDisabled,
                modifier = Modifier.padding(top = 4.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatSensitivity(sliderValue.toDouble())} km/h",
                    style = AccelTestType.BodyMedium,
                    color = AccelTestColor.Primary,
                    modifier = Modifier.testTag(SettingsScreenTags.SENSITIVITY_VALUE),
                )
                Text(
                    text = "  (${sensitivityDescription(sliderValue.toDouble())})",
                    style = AccelTestType.BodySmall,
                    color = AccelTestColor.OnSurfaceDisabled,
                )
            }

            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = {
                    viewModel.setStartSensitivity(sliderValue.toDouble())
                },
                valueRange = Constants.MIN_START_SENSITIVITY_KMH.toFloat()..
                    Constants.MAX_START_SENSITIVITY_KMH.toFloat(),
                steps = sensitivitySliderSteps(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SettingsScreenTags.SENSITIVITY_SLIDER),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "More sensitive",
                    style = AccelTestType.BodySmall,
                    color = AccelTestColor.OnSurfaceDisabled,
                )
                Text(
                    text = "Less sensitive",
                    style = AccelTestType.BodySmall,
                    color = AccelTestColor.OnSurfaceDisabled,
                )
            }

            TextButton(
                onClick = {
                    sliderValue = Constants.MOTION_START_THRESHOLD_KMH.toFloat()
                    viewModel.setStartSensitivity(Constants.MOTION_START_THRESHOLD_KMH)
                },
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag(SettingsScreenTags.RESET_DEFAULT),
            ) {
                Text(text = "RESET TO DEFAULT", style = AccelTestType.BodySmall)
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

/** Number of discrete slider positions between the minimum and the maximum threshold. */
private fun sensitivitySliderSteps(): Int {
    val range = Constants.MAX_START_SENSITIVITY_KMH - Constants.MIN_START_SENSITIVITY_KMH
    // Compose's `steps` parameter counts the positions between the endpoints, so the number of
    // intervals has to be passed to keep the slider on the supported 0.25 km/h grid.
    return (range / Constants.START_SENSITIVITY_STEP_KMH).toInt()
}

/** Formats the threshold with two decimals, e.g. `1.50`. */
private fun formatSensitivity(kmh: Double): String = String.format(java.util.Locale.US, "%.2f", kmh)

/** Human readable description of the configured sensitivity. */
private fun sensitivityDescription(kmh: Double): String = when {
    kmh <= Constants.MIN_START_SENSITIVITY_KMH + 0.5 -> "very sensitive"
    kmh <= 2.0 -> "balanced"
    else -> "conservative"
}
