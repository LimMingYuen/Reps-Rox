package com.repsrox.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.repsrox.app.data.TARGET_KCAL_RANGE
import com.repsrox.app.data.TRAINING_KCAL
import com.repsrox.app.data.formatKcal
import com.repsrox.app.data.targetKcal
import com.repsrox.app.ui.components.AccentAction
import com.repsrox.app.ui.components.NumberField
import com.repsrox.app.ui.components.Panel
import com.repsrox.app.ui.components.QuietAction
import com.repsrox.app.ui.components.SectionLabel
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.BorderAction
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.inter
import com.repsrox.app.ui.theme.oswald

/**
 * The calories a rest day aims at. The base is what is asked for, never the
 * training day's figure, so the line beneath says what a day that trains gets.
 */
@Composable
fun CalorieTargetDialog(
    baseKcal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var typed by remember { mutableStateOf(baseKcal.toString()) }
    val kcal = typed.toIntOrNull()?.takeIf { it in TARGET_KCAL_RANGE }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Panel(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            SectionLabel("Rest day calorie target")

            NumberField(
                value = typed,
                onValueChange = { typed = it },
                suffix = "kcal",
                placeholder = "—",
                textStyle = oswald(26f, FontWeight.W700),
                decimal = false,
                modifier = Modifier.padding(top = 14.dp),
            )

            Text(
                if (kcal == null) {
                    "Between ${formatKcal(TARGET_KCAL_RANGE.first)} and ${formatKcal(TARGET_KCAL_RANGE.last)} kcal"
                } else {
                    "Training days add $TRAINING_KCAL, making ${formatKcal(targetKcal(training = true, base = kcal))} kcal."
                },
                color = TextMeta,
                style = inter(12f),
                modifier = Modifier.padding(top = 8.dp),
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuietAction("Cancel", modifier = Modifier.weight(1f), onClick = onDismiss)
                AccentAction(
                    "Save",
                    modifier = Modifier.weight(1f),
                    borderColor = if (kcal != null) Accent else BorderAction,
                    onClick = { if (kcal != null) onSave(kcal) },
                )
            }
        }
    }
}
