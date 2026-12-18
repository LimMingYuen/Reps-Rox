package com.repsrox.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.repsrox.app.data.KCAL_RANGE
import com.repsrox.app.data.MACRO_RANGE_G
import com.repsrox.app.data.MEAL_DETAIL_MAX_CHARS
import com.repsrox.app.data.Meal
import com.repsrox.app.data.MealSlot
import com.repsrox.app.data.sanitise
import com.repsrox.app.ui.components.AccentAction
import com.repsrox.app.ui.components.ChoiceChip
import com.repsrox.app.ui.components.NumberField
import com.repsrox.app.ui.components.Panel
import com.repsrox.app.ui.components.PlainTextField
import com.repsrox.app.ui.components.QuietAction
import com.repsrox.app.ui.components.SectionLabel
import com.repsrox.app.ui.newMeal
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.BorderAction
import com.repsrox.app.ui.theme.TextFaint
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.inter
import com.repsrox.app.ui.theme.oswald
import java.time.LocalDate

/**
 * What was eaten and what it is worth. Opened from a slot's own add, [slot] is
 * already answered and isn't asked again; only an edit offers to change it. The
 * figures are optional, though a new meal needs food or a figure to say
 * anything. [initial] opens the dialog pre-filled to edit a meal already
 * on the day; [onDelete] is offered only alongside one. Editing never disturbs
 * the check-in: whether you ate it is not something this dialog decides.
 */
@Composable
fun MealDialog(
    date: LocalDate,
    slot: MealSlot,
    initial: Meal? = null,
    onDismiss: () -> Unit,
    onSave: (Meal) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var picked by remember { mutableStateOf(slot) }
    var food by remember { mutableStateOf(initial?.food().orEmpty()) }
    var kcal by remember { mutableStateOf(initial?.kcal?.takeIf { it > 0 }?.toString().orEmpty()) }
    var protein by remember { mutableStateOf(initial?.proteinG?.takeIf { it > 0 }?.toString().orEmpty()) }
    var carbs by remember { mutableStateOf(initial?.carbsG?.takeIf { it > 0 }?.toString().orEmpty()) }

    // A blank figure is zero, which is a real answer; a typed one has to read.
    val kcalValue = kcal.figure()
    val proteinValue = protein.figure()
    val carbsValue = carbs.figure()

    val cleanFood = sanitise(food)
    val saysSomething = initial != null || cleanFood.isNotEmpty() ||
        listOf(kcalValue, proteinValue, carbsValue).any { it != null && it > 0 }
    val canSave = saysSomething &&
        kcalValue != null && kcalValue in KCAL_RANGE &&
        proteinValue != null && proteinValue in MACRO_RANGE_G &&
        carbsValue != null && carbsValue in MACRO_RANGE_G

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (initial == null) focus.requestFocus() }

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
            SectionLabel(if (initial == null) "Add ${picked.label}" else "Edit ${picked.label}")

            // Adding, the section tapped already says which meal. Only an edit can
            // move one, two to a row so "Breakfast" fits a narrow phone.
            if (initial != null) {
                Column(
                    Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MealSlot.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { option ->
                                ChoiceChip(
                                    label = option.label,
                                    selected = option == picked,
                                    modifier = Modifier.weight(1f),
                                    onClick = { picked = option },
                                )
                            }
                        }
                    }
                }
            }

            PlainTextField(
                value = food,
                onValueChange = { food = it },
                placeholder = picked.example(),
                maxChars = MEAL_DETAIL_MAX_CHARS,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .focusRequester(focus),
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Figure("Calories", kcal, { kcal = it }, "kcal", Modifier.weight(1.2f))
                Figure("Protein", protein, { protein = it }, "g", Modifier.weight(1f))
                Figure("Carbs", carbs, { carbs = it }, "g", Modifier.weight(1f))
            }

            Text(
                "Leave a figure empty if you're not counting it.",
                color = TextFaint,
                style = inter(12f),
                modifier = Modifier.padding(top = 8.dp),
            )
            if (kcal.isNotBlank() && (kcalValue == null || kcalValue !in KCAL_RANGE)) {
                MealHint("Up to ${KCAL_RANGE.last} kcal")
            }
            if (protein.isNotBlank() && (proteinValue == null || proteinValue !in MACRO_RANGE_G)) {
                MealHint("Up to ${MACRO_RANGE_G.last} g protein")
            }
            if (carbs.isNotBlank() && (carbsValue == null || carbsValue !in MACRO_RANGE_G)) {
                MealHint("Up to ${MACRO_RANGE_G.last} g carbs")
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuietAction("Cancel", modifier = Modifier.weight(1f), onClick = onDismiss)
                AccentAction(
                    if (initial == null) "Add" else "Save",
                    modifier = Modifier.weight(1f),
                    borderColor = if (canSave) Accent else BorderAction,
                    onClick = {
                        if (canSave) {
                            onSave(
                                initial?.copy(
                                    name = picked.label,
                                    detail = cleanFood,
                                    kcal = kcalValue!!,
                                    proteinG = proteinValue!!,
                                    carbsG = carbsValue!!,
                                ) ?: newMeal(
                                    date = date,
                                    slot = picked,
                                    detail = cleanFood,
                                    kcal = kcalValue!!,
                                    proteinG = proteinValue!!,
                                    carbsG = carbsValue!!,
                                ),
                            )
                        }
                    },
                )
            }

            if (onDelete != null) {
                QuietAction(
                    "Remove from the day",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    onClick = onDelete,
                )
            }
        }
    }
}

/** A labelled whole-number field, shared with the targets dialog. */
@Composable
internal fun Figure(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionLabel(label, tracking = 0.10f, modifier = Modifier.padding(bottom = 5.dp))
        NumberField(
            value = value,
            onValueChange = onValueChange,
            suffix = suffix,
            placeholder = "—",
            textStyle = oswald(22f, FontWeight.W700),
            decimal = false,
        )
    }
}

@Composable
private fun MealHint(text: String) {
    Text(text, color = TextMeta, style = inter(12f), modifier = Modifier.padding(top = 5.dp))
}

private fun MealSlot.example(): String = when (this) {
    MealSlot.BREAKFAST -> "Oats, whey, banana"
    MealSlot.LUNCH -> "Rice, chicken, greens"
    MealSlot.DINNER -> "Salmon, potatoes, salad"
    MealSlot.SNACK -> "Yoghurt, berries"
}

/** A blank figure is zero; anything else has to read as a whole one. */
private fun String.figure(): Int? = if (isBlank()) 0 else toIntOrNull()
