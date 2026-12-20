package com.example.acceltest.ui.main.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.acceltest.ui.theme.AccelTestColor
import com.example.acceltest.ui.theme.AccelTestType

/**
 * Compact reset action rendered as a counter-clockwise circular arrow (↻).
 *
 * Per DESIGN.md §5.2 the reset control sits on the same visual level as the title at the
 * top-right of the screen, so it is an icon-sized button instead of a full-width text button.
 */
@Composable
fun ResetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
        modifier = modifier
            .semantics { contentDescription = "Reset timers" },
    ) {
        Text(
            text = "↻",
            style = AccelTestType.Heading.copy(fontSize = 24.sp),
            color = AccelTestColor.Primary,
        )
    }
}
