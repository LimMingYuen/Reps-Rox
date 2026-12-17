package com.repsrox.app.ui.screens

import androidx.compose.ui.graphics.Color
import com.repsrox.app.ui.components.Meter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repsrox.app.data.Exercise
import com.repsrox.app.data.PlannedSession
import com.repsrox.app.data.SetUnit
import com.repsrox.app.data.carryForward
import com.repsrox.app.data.formatMinutes
import com.repsrox.app.ui.PlanViewModel
import com.repsrox.app.ui.RepsRoxViewModel
import com.repsrox.app.ui.components.AccentAction
import com.repsrox.app.ui.components.Panel
import com.repsrox.app.ui.components.QuietAction
import com.repsrox.app.ui.components.RuledRow
import com.repsrox.app.ui.components.SectionLabel
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.OnAccent
import com.repsrox.app.ui.theme.AccentLine
import com.repsrox.app.ui.theme.AccentLineSoft
import com.repsrox.app.ui.theme.AccentSet
import com.repsrox.app.ui.theme.AccentWash
import com.repsrox.app.ui.theme.BorderAction
import com.repsrox.app.ui.theme.BorderChip
import com.repsrox.app.ui.theme.BorderSoft
import com.repsrox.app.ui.theme.SurfaceBg
import com.repsrox.app.ui.theme.SurfaceRaised
import com.repsrox.app.ui.theme.TextDim
import com.repsrox.app.ui.theme.TextFaint
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.TextMuted
import com.repsrox.app.ui.theme.TextPrimary
import com.repsrox.app.ui.theme.TextSecondary
import com.repsrox.app.ui.theme.TextSubtle
import com.repsrox.app.ui.theme.display
import com.repsrox.app.ui.theme.inter
import com.repsrox.app.ui.theme.mono
import com.repsrox.app.ui.theme.oswald
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle

@Composable
fun LiveScreen(viewModel: RepsRoxViewModel, planViewModel: PlanViewModel = viewModel()) {
    val exercises = viewModel.activeExercises
    val exercise = exercises.getOrNull(viewModel.currentExercise) ?: return
    val session = viewModel.activeSession
    var editingSet by remember { mutableStateOf<Int?>(null) }
    var editingExercise by remember { mutableStateOf(false) }
    val rollingPlan by planViewModel.rollingPlan.collectAsState()
    var carrying by remember { mutableStateOf<CarryForward?>(null) }

    // The board and the plan are the same session, so a change here is written back.
    // It lands on this week only; a session the rolling plan prints also asks whether
    // the weeks ahead should take it, or next week would still read the old load.
    fun rewrite(changed: Exercise) {
        val index = viewModel.currentExercise
        viewModel.updateExercise(index, changed)?.let(planViewModel::save)
        if (session != null && rollingPlan?.carryForward(session, index, exercise, changed) != null) {
            carrying = CarryForward(session, index, exercise, changed)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                formatMinutes(viewModel.sessionSeconds),
                color = TextPrimary,
                style = oswald(36f, FontWeight.W700, tracking = 0.02f),
            )
            if (viewModel.sessionOn) RecordingPulse() else PausedLabel(viewModel.sessionSeconds)
            Spacer(Modifier.weight(1f))
            Text(
                "${viewModel.totalSetsDone}/${viewModel.plannedSets} sets",
                color = TextMeta,
                style = mono(12f),
            )
        }

        if (session != null) {
            Text(
                session.name,
                color = TextSecondary,
                style = inter(14.5f, FontWeight.W500, lineHeight = 1.3f),
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        Panel(
            borderColor = AccentLineSoft,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    exercise.name.uppercase(),
                    color = TextPrimary,
                    style = display(34f),
                )
                Spacer(Modifier.weight(1f))
                Text(exercise.target, color = TextSecondary, style = mono(13f))
                // Drawn small to sit quietly in the card, with a finger-sized target.
                Box(
                    Modifier
                        .size(32.dp)
                        .clickable { editingExercise = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit ${exercise.name}",
                        tint = TextDim,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                exercise.sets.forEachIndexed { index, set ->
                    SetChip(
                        reps = set.reps,
                        kg = set.kg,
                        unit = set.unit,
                        banked = index < viewModel.setsDone[viewModel.currentExercise],
                        onClick = { viewModel.logSet(viewModel.currentExercise, index) },
                        onHold = { editingSet = index },
                    )
                }
            }
            Text(
                "Tap a set to bank it. Hold one to change its weight or reps; " +
                    "the pencil changes how many sets.",
                color = TextFaint,
                style = inter(12f),
            )
        }

        RestCard(
            seconds = viewModel.restSeconds,
            target = viewModel.restTarget,
            onAdjust = viewModel::adjustRest,
            onSkip = viewModel::skipRest,
        )

        Column {
            SectionLabel("Up next", modifier = Modifier.padding(bottom = 6.dp))
            exercises.forEachIndexed { index, item ->
                val isCurrent = index == viewModel.currentExercise
                val complete = viewModel.setsDone[index] == item.sets.size
                RuledRow(onClick = { viewModel.selectExercise(index) }) {
                    Text(
                        "${index + 1}",
                        color = if (isCurrent) Accent else TextDim,
                        style = oswald(12f, FontWeight.W700),
                        modifier = Modifier.width(14.dp),
                    )
                    Text(
                        item.name,
                        color = when {
                            isCurrent -> Accent
                            complete -> TextMuted
                            else -> TextPrimary
                        },
                        style = inter(14.5f, FontWeight.W500, lineHeight = 1.3f),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${viewModel.setsDone[index]}/${item.sets.size}",
                        color = TextFaint,
                        style = mono(12f),
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentAction(
                // A session yet to be started reads Start, not Resume: there is
                // nothing to resume until the clock has run.
                when {
                    viewModel.sessionOn -> "Pause"
                    viewModel.sessionSeconds == 0 -> "Start"
                    else -> "Resume"
                },
                modifier = Modifier.weight(1f),
                onClick = viewModel::toggleSession,
            )
            QuietAction(
                "Finish session",
                modifier = Modifier.weight(1f),
                onClick = viewModel::finishSession,
            )
        }
    }

    editingSet?.let { index ->
        val set = exercise.sets.getOrNull(index)
        if (set == null) {
            editingSet = null
        } else {
            EditSetDialog(
                number = index + 1,
                initial = set,
                onDismiss = { editingSet = null },
                onSave = { changed ->
                    rewrite(exercise.copy(sets = exercise.sets.toMutableList().also { it[index] = changed }))
                    editingSet = null
                },
            )
        }
    }

    if (editingExercise) {
        AddExerciseDialog(
            initial = exercise,
            onDismiss = { editingExercise = false },
            onSave = { changed ->
                rewrite(changed)
                editingExercise = false
            },
            // The last exercise stays: a board with nothing on it has nothing to bank.
            onDelete = if (exercises.size > 1) {
                {
                    viewModel.removeExercise(viewModel.currentExercise)?.let(planViewModel::save)
                    editingExercise = false
                }
            } else {
                null
            },
        )
    }

    carrying?.let { carry ->
        val day = carry.session.date.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.US)
        ConfirmDialog(
            title = "Keep for the weeks ahead?",
            body = "Every $day your plan prints from here on will set ${carry.after.name} " +
                "as you just changed it. Today only leaves the plan as it was.",
            confirm = "Keep it",
            dismiss = "Today only",
            onDismiss = { carrying = null },
            onConfirm = {
                planViewModel.carryForward(carry.session, carry.index, carry.before, carry.after)
                carrying = null
            },
        )
    }
}

/** A change made on the day, waiting on whether the rolling plan should take it too. */
private data class CarryForward(
    val session: PlannedSession,
    val index: Int,
    val before: Exercise,
    val after: Exercise,
)

/** The design's `rrpulse`: full to 35% and back, over two seconds. */
@Composable
private fun RecordingPulse() {
    val transition = rememberInfiniteTransition(label = "recording")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "alpha",
    )
    Text(
        "recording".uppercase(),
        color = Accent,
        style = inter(11f, lineHeight = 1f, tracking = 0.12f),
        modifier = Modifier.alpha(alpha),
    )
}

/** What stands where the pulse does while the clock is stopped. */
@Composable
private fun PausedLabel(seconds: Int) {
    Text(
        (if (seconds == 0) "not started" else "paused").uppercase(),
        color = TextMeta,
        style = inter(11f, lineHeight = 1f, tracking = 0.12f),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.SetChip(
    reps: Int,
    kg: String,
    unit: SetUnit,
    banked: Boolean,
    onClick: () -> Unit,
    onHold: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        Modifier
            .weight(1f)
            .height(56.dp)
            .clip(shape)
            .background(if (banked) AccentSet else SurfaceRaised, shape)
            .border(1.dp, if (banked) Accent else BorderChip, shape)
            .combinedClickable(onClick = onClick, onLongClick = onHold),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val metres = unit == SetUnit.METRES
        // A loaded carry has its second line taken by the load, so the distance says so itself.
        Text(
            if (metres && kg.isNotBlank()) "$reps m" else "$reps",
            color = if (banked) Accent else TextPrimary,
            style = oswald(17f, FontWeight.W700),
        )
        Text(
            // Unloaded work carries no load, so the chip names what is being counted instead.
            if (kg.isNotBlank()) "$kg kg" else if (metres) "metres" else "reps",
            color = if (banked) Accent else TextPrimary,
            style = inter(11f, lineHeight = 1f, tracking = 0.04f),
        )
    }
}

@Composable
private fun RestCard(seconds: Int, target: Int, onAdjust: (Int) -> Unit, onSkip: () -> Unit) {
    // While the clock runs the count is the volt thing on screen; when it runs
    // out the whole card floods volt, since that is the moment to lift.
    val resting = seconds > 0
    val ink = if (resting) Accent else OnAccent

    Panel(
        background = if (resting) SurfaceBg else Accent,
        borderColor = if (resting) BorderSoft else Accent,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Rest · ${formatMinutes(target)}", color = if (resting) TextFaint else OnAccent)
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Outlined.Timer,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            if (resting) formatMinutes(seconds) else "READY",
            color = ink,
            style = display(84f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (resting) {
            Meter(fraction = seconds / target.coerceAtLeast(1).toFloat())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RestButton("−15", "Shorten rest by 15 seconds", resting, Modifier.weight(1f)) { onAdjust(-1) }
            RestButton("Skip rest", "Skip rest", resting, Modifier.weight(1.4f), primary = true, onClick = onSkip)
            RestButton("+15", "Lengthen rest by 15 seconds", resting, Modifier.weight(1f)) { onAdjust(1) }
        }
    }
}

@Composable
private fun RestButton(
    label: String,
    description: String,
    resting: Boolean,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    // On the volt "ready" card everything inverts to black.
    val fill = when {
        primary && resting -> TextPrimary
        primary -> OnAccent
        else -> Color.Transparent
    }
    val ink = when {
        primary && resting -> OnAccent
        primary -> Accent
        resting -> TextPrimary
        else -> OnAccent
    }
    Box(
        modifier
            .height(48.dp)
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, if (primary) fill else if (resting) BorderAction else OnAccent, shape)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = ink, style = inter(15f, FontWeight.W700, lineHeight = 1f))
    }
}
