package com.example.acceltest.ui.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/** Stable test identifiers for the modal add-interval form. */
object AddIntervalDialogTags {
    const val START_SPEED = "add_interval_start_speed"
    const val TARGET_SPEED = "add_interval_target_speed"
    const val ADD = "add_interval_add"
}

/**
 * Modal form for adding a measurement interval.
 *
 * The form always shows a start-speed and a target-speed input; a `0 -> X` interval is simply
 * entered with `0` as the start speed. Blank and malformed values are rejected with an inline
 * explanation instead of being silently converted to zero.
 */
@Composable
fun AddIntervalDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAdd: (SpeedInterval) -> Unit,
    modifier: Modifier = Modifier,
    externalError: String? = null,
    onClearError: () -> Unit = {},
) {
    var startSpeed by rememberSaveable { mutableStateOf("") }
    var targetSpeed by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf("") }

    if (!visible) return

    val focusManager = LocalFocusManager.current
    val displayedError = validationError.ifBlank { externalError.orEmpty() }

    fun submit() {
        val start = parseSpeed(startSpeed)
        if (start == null) {
            validationError = if (startSpeed.isBlank()) {
                "Enter a start speed"
            } else {
                "Enter a valid start speed"
            }
            return
        }

        val target = parseSpeed(targetSpeed)
        if (target == null) {
            validationError = if (targetSpeed.isBlank()) {
                "Enter a target speed"
            } else {
                "Enter a valid target speed"
            }
            return
        }
        if (target <= 0.0) {
            validationError = "Target speed must be greater than zero"
            return
        }
        if (target <= start) {
            validationError = "Target speed must be greater than start speed"
            return
        }

        validationError = ""
        onClearError()
        onAdd(SpeedInterval(startSpeed = start, targetSpeed = target))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text = "Add Interval",
                style = AccelTestType.Heading,
                color = AccelTestColor.OnSurfaceHighEmphasis,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = startSpeed,
                    onValueChange = {
                        startSpeed = sanitizeSpeedInput(it)
                        validationError = ""
                        onClearError()
                    },
                    label = { Text(text = "Start Speed (km/h)") },
                    supportingText = { Text(text = "Use 0 for a standstill start") },
                    singleLine = true,
                    isError = displayedError.isNotEmpty(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(AddIntervalDialogTags.START_SPEED),
                )

                OutlinedTextField(
                    value = targetSpeed,
                    onValueChange = {
                        targetSpeed = sanitizeSpeedInput(it)
                        validationError = ""
                        onClearError()
                    },
                    label = { Text(text = "Target Speed (km/h)") },
                    singleLine = true,
                    isError = displayedError.isNotEmpty(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(AddIntervalDialogTags.TARGET_SPEED),
                )

                if (displayedError.isNotEmpty()) {
                    Text(
                        text = displayedError,
                        style = AccelTestType.BodySmall,
                        color = AccelTestColor.Error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                modifier = Modifier.testTag(AddIntervalDialogTags.ADD),
            ) {
                Text(text = "Add", style = AccelTestType.BodyMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", style = AccelTestType.BodyMedium)
            }
        },
    )
}

/** Keeps only digits and one decimal separator, with at most two decimal places. */
private fun sanitizeSpeedInput(input: String): String {
    val normalized = input.replace(',', '.')
    val filtered = buildString {
        var decimalSeen = false
        normalized.forEach { character ->
            when {
                character.isDigit() -> append(character)
                character == '.' && !decimalSeen -> {
                    decimalSeen = true
                    append(character)
                }
            }
        }
    }

    val decimalIndex = filtered.indexOf('.')
    if (decimalIndex < 0) return filtered
    val whole = filtered.substring(0, decimalIndex)
    val fraction = filtered.substring(decimalIndex + 1).take(2)
    return "$whole.$fraction"
}

/** Parses a non-negative speed entered with either a dot or a comma decimal separator. */
private fun parseSpeed(input: String): Double? =
    input.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
