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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.repsrox.app.data.FuelTargets
import com.repsrox.app.data.TARGET_KCAL_RANGE
import com.repsrox.app.data.TARGET_MACRO_RANGE_G
import com.repsrox.app.data.TRAINING_KCAL
import com.repsrox.app.data.formatKcal
import com.repsrox.app.data.targetKcal
import com.repsrox.app.ui.components.AccentAction
import com.repsrox.app.ui.components.Panel
import com.repsrox.app.ui.components.QuietAction
import com.repsrox.app.ui.components.SectionLabel
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.BorderAction
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.inter

/**
 * What a day's eating aims at. The calories asked for are a rest day's, never the
 * training day's, so the line beneath says what a day that trains gets. The
 * macros hold whichever kind of day it is.
 */
@Composable
fun FuelTargetsDialog(
    initial: FuelTargets,
    onDismiss: () -> Unit,
    onSave: (FuelTargets) -> Unit,
) {
    var kcal by remember { mutableStateOf(initial.baseKcal.toString()) }
    var protein by remember { mutableStateOf(initial.proteinG.toString()) }
    var carbs by remember { mutableStateOf(initial.carbsG.toString()) }

    val kcalValue = kcal.toIntOrNull()?.takeIf { it in TARGET_KCAL_RANGE }
    val proteinValue = protein.toIntOrNull()?.takeIf { it in TARGET_MACRO_RANGE_G }
    val carbsValue = carbs.toIntOrNull()?.takeIf { it in TARGET_MACRO_RANGE_G }
    val edited = if (kcalValue != null && proteinValue != null && carbsValue != null) {
        FuelTargets(kcalValue, proteinValue, carbsValue)
    } else {
        null
    }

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
            SectionLabel("Daily targets")

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Figure("Calories", kcal, { kcal = it }, "kcal", Modifier.weight(1.2f))
                Figure("Protein", protein, { protein = it }, "g", Modifier.weight(1f))
                Figure("Carbs", carbs, { carbs = it }, "g", Modifier.weight(1f))
            }

            Text(
                when {
                    kcalValue == null ->
                        "Calories: ${formatKcal(TARGET_KCAL_RANGE.first)} to ${formatKcal(TARGET_KCAL_RANGE.last)} kcal"
                    edited == null ->
                        "Protein and carbs: ${TARGET_MACRO_RANGE_G.first} to ${formatKcal(TARGET_MACRO_RANGE_G.last)} g"
                    else ->
                        "Calories are for a rest day. Training days add $TRAINING_KCAL, " +
                            "making ${formatKcal(targetKcal(training = true, base = kcalValue))} kcal."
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
                    borderColor = if (edited != null) Accent else BorderAction,
                    onClick = { if (edited != null) onSave(edited) },
                )
            }
        }
    }
}
