package com.repsrox.app.ui.screens

import com.repsrox.app.ui.components.Meter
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repsrox.app.R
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
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.AccentLineSoft
import com.repsrox.app.ui.theme.AccentSet
import com.repsrox.app.ui.theme.BorderChip
import com.repsrox.app.ui.theme.SurfaceRaised
import com.repsrox.app.ui.theme.TextDim
import com.repsrox.app.ui.theme.TextFaint
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.TextMuted
import com.repsrox.app.ui.theme.TextPrimary
import com.repsrox.app.ui.theme.TextSecondary
import com.repsrox.app.ui.theme.display
import com.repsrox.app.ui.theme.inter
import com.repsrox.app.ui.theme.mono
import com.repsrox.app.ui.theme.oswald
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle

/**
 * The session as one list, with the exercise being worked opened up where it stands.
 * Its sets and the rest clock are inside it, so picking another exercise never means
 * scrolling back to a card at the top to use it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveScreen(viewModel: RepsRoxViewModel, planViewModel: PlanViewModel = viewModel()) {
    val exercises = viewModel.activeExercises
    val exercise = exercises.getOrNull(viewModel.currentExercise) ?: return
    val session = viewModel.activeSession
    var editingSet by remember { mutableStateOf<Int?>(null) }
    var editingExercise by remember { mutableStateOf(false) }
    val rollingPlan by planViewModel.rollingPlan.collectAsState()
    var carrying by remember { mutableStateOf<CarryForward?>(null) }
    val currentCard = remember { BringIntoViewRequester() }

    // Opening one exercise closes another, which can slide the new card off the top or
    // leave its foot under the nav bar. Wait a frame so the card has been laid out.
    LaunchedEffect(viewModel.currentExercise) {
        withFrameNanos { }
        currentCard.bringIntoView()
    }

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

        Column {
            exercises.forEachIndexed { index, item ->
                if (index == viewModel.currentExercise) {
                    CurrentExerciseCard(
                        exercise = item,
                        setsDone = viewModel.setsDone[index],
                        restSeconds = viewModel.restSeconds,
                        restTarget = viewModel.restTarget,
                        onLogSet = { set -> viewModel.logSet(index, set) },
                        onEditSet = { set -> editingSet = set },
                        onEdit = { editingExercise = true },
                        onAdjustRest = viewModel::adjustRest,
                        onSkipRest = viewModel::skipRest,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .bringIntoViewRequester(currentCard),
                    )
                } else {
                    ExerciseRow(
                        number = index + 1,
                        exercise = item,
                        setsDone = viewModel.setsDone[index],
                        onClick = { viewModel.selectExercise(index) },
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

/** Whether every set is banked. An exercise with no sets has nothing to finish. */
private fun Exercise.isComplete(setsDone: Int) = sets.isNotEmpty() && setsDone >= sets.size

/** The volt tick on a finished exercise, the same one a done day wears on the plan. */
@Composable
private fun CompleteTick(size: Dp) {
    Icon(
        Icons.Filled.CheckCircle,
        contentDescription = stringResource(R.string.live_exercise_complete),
        tint = Accent,
        modifier = Modifier.size(size),
    )
}

/**
 * An exercise waiting its turn, or already worked: one line that opens it. A finished
 * one trades its number for a tick, so what is left reads at a glance mid-session.
 */
@Composable
private fun ExerciseRow(number: Int, exercise: Exercise, setsDone: Int, onClick: () -> Unit) {
    val complete = exercise.isComplete(setsDone)
    RuledRow(onClick = onClick, verticalPadding = 15.dp) {
        // One width for both, so the names stay in line as ticks replace numbers.
        Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
            if (complete) {
                CompleteTick(18.dp)
            } else {
                Text("$number", color = TextDim, style = oswald(12f, FontWeight.W700))
            }
        }
        Text(
            exercise.name,
            color = if (complete) TextMuted else TextPrimary,
            style = inter(14.5f, FontWeight.W500, lineHeight = 1.3f),
            modifier = Modifier.weight(1f),
        )
        Text(
            "$setsDone/${exercise.sets.size}",
            color = if (complete) Accent else TextFaint,
            style = mono(12f),
        )
    }
}

/** The exercise being worked: what to lift, the sets to bank and the rest between them. */
@Composable
private fun CurrentExerciseCard(
    exercise: Exercise,
    setsDone: Int,
    restSeconds: Int,
    restTarget: Int,
    onLogSet: (Int) -> Unit,
    onEditSet: (Int) -> Unit,
    onEdit: () -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(
        modifier = modifier,
        borderColor = AccentLineSoft,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The target sits under the name, not beside it: a long name would leave
            // it no width, and it would wrap a letter at a time into a tall blank gap.
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(exercise.name.uppercase(), color = TextPrimary, style = display(22f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (exercise.isComplete(setsDone)) CompleteTick(16.dp)
                    Text(exercise.target, color = TextSecondary, style = mono(13f))
                }
            }
            // Drawn small to sit quietly in the card, with a finger-sized target.
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.live_edit_exercise, exercise.name),
                    tint = TextDim,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            exercise.sets.forEachIndexed { index, set ->
                SetChip(
                    reps = set.reps,
                    kg = set.kg,
                    unit = set.unit,
                    banked = index < setsDone,
                    onClick = { onLogSet(index) },
                    onHold = { onEditSet(index) },
                )
            }
        }
        RestStrip(restSeconds, restTarget, onAdjustRest, onSkipRest)
        Text(stringResource(R.string.live_sets_hint), color = TextFaint, style = inter(12f))
    }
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

/**
 * The rest clock, under the sets that start it. One quiet line: volt fill is kept for
 * the session's main button, so only the count, and then the word Ready, wears the
 * accent. It keeps one height whether or not it is running, so banking a set never
 * moves the sets below a thumb.
 */
@Composable
private fun RestStrip(seconds: Int, target: Int, onAdjust: (Int) -> Unit, onSkip: () -> Unit) {
    val resting = seconds > 0

    Box(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val label = @Composable { text: String ->
                    Text(
                        text,
                        color = TextFaint,
                        style = inter(12f),
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                if (resting) label(stringResource(R.string.live_rest))
                Text(
                    if (resting) formatMinutes(seconds) else stringResource(R.string.live_rest_ready),
                    color = Accent,
                    style = oswald(20f, FontWeight.W700),
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                // Once the clock is out, the length it will next run for is what ±15 changes.
                if (!resting) label(stringResource(R.string.live_rest_target, formatMinutes(target)))
            }
            // Skip comes and goes on the inside, so the other two never shift.
            if (resting) {
                RestButton(
                    stringResource(R.string.live_rest_skip),
                    stringResource(R.string.live_rest_skip_label),
                    onClick = onSkip,
                )
            }
            RestButton("−15", stringResource(R.string.live_rest_shorten)) { onAdjust(-1) }
            RestButton("+15", stringResource(R.string.live_rest_lengthen)) { onAdjust(1) }
        }
        if (resting) {
            Meter(
                fraction = seconds / target.coerceAtLeast(1).toFloat(),
                modifier = Modifier.align(Alignment.BottomCenter),
                height = 2.dp,
            )
        }
    }
}

/** Drawn as bare text to stay quiet beside the count, with a finger-sized target. */
@Composable
private fun RestButton(label: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = TextPrimary,
            style = inter(14f, FontWeight.W700, lineHeight = 1f),
            maxLines = 1,
        )
    }
}
