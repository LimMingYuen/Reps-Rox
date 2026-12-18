package com.repsrox.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repsrox.app.data.FuelSummary
import com.repsrox.app.data.PlannedSession
import com.repsrox.app.data.SessionKind
import com.repsrox.app.data.WeekLoad
import com.repsrox.app.data.dayLabel
import com.repsrox.app.data.formatKcal
import com.repsrox.app.data.formatKilos
import com.repsrox.app.data.formatMinutes
import com.repsrox.app.data.formatSigned
import com.repsrox.app.data.formatTonnes
import com.repsrox.app.data.formatVolume
import com.repsrox.app.data.summarise
import com.repsrox.app.data.summariseFuel
import com.repsrox.app.data.targetKcal
import com.repsrox.app.data.totalSets
import com.repsrox.app.data.volumeKg
import com.repsrox.app.data.weekDates
import com.repsrox.app.data.weekLoad
import com.repsrox.app.data.weekStart
import com.repsrox.app.ui.BodyViewModel
import com.repsrox.app.ui.FuelViewModel
import com.repsrox.app.ui.PlanViewModel
import com.repsrox.app.ui.RepsRoxViewModel
import com.repsrox.app.ui.Screen
import com.repsrox.app.ui.components.AccentAction
import com.repsrox.app.ui.components.Meter
import com.repsrox.app.ui.components.Panel
import com.repsrox.app.ui.components.RuledRow
import com.repsrox.app.ui.components.SectionLabel
import com.repsrox.app.ui.components.SegmentRing
import com.repsrox.app.ui.components.StatBlock
import com.repsrox.app.ui.components.icon
import com.repsrox.app.ui.theme.Accent
import com.repsrox.app.ui.theme.TextFaint
import com.repsrox.app.ui.theme.TextMeta
import com.repsrox.app.ui.theme.TextMuted
import com.repsrox.app.ui.theme.TextPrimary
import com.repsrox.app.ui.theme.TextSecondary
import com.repsrox.app.ui.theme.Track
import com.repsrox.app.ui.theme.display
import com.repsrox.app.ui.theme.inter
import com.repsrox.app.ui.theme.mono
import com.repsrox.app.ui.theme.oswald
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun TodayScreen(
    viewModel: RepsRoxViewModel,
    bodyViewModel: BodyViewModel = viewModel(),
    planViewModel: PlanViewModel = viewModel(),
    fuelViewModel: FuelViewModel = viewModel(),
) {
    val weight = bodyViewModel.weighIns.collectAsState().value
        ?.let { entries -> remember(entries) { summarise(entries) } }

    val plan = planViewModel.sessions.collectAsState().value.orEmpty()
    val bankedSessions = viewModel.bankedSessions.collectAsState().value
    val today = remember { LocalDate.now() }
    // A rest day is not something to start, so the card looks past it.
    val todaySession = plan.firstOrNull { it.date == today && it.kind != SessionKind.REST }

    // The ring reads this week only, not everything ever planned. Rest days are
    // on it too: a planned rest is part of the week, and taking it is keeping to it.
    val dates = today.weekStart().weekDates().toSet()
    val week = plan.filter { it.date in dates }
    val banked = week.count { it.banked(today) }
    // Week one is the week the plan starts in, so the number means something.
    val weekNumber = plan.minOfOrNull { it.date }
        ?.let { ChronoUnit.WEEKS.between(it.weekStart(), today.weekStart()) + 1 }
        ?.takeIf { it >= 1 }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            SectionLabel(
                "${today.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.US)} " +
                    "${today.dayOfMonth} ${today.month.getDisplayName(DateTextStyle.FULL, Locale.US)}",
            )
            Text(
                weekNumber?.let { "Week $it" } ?: "This week",
                color = TextPrimary,
                style = oswald(26f, FontWeight.W700, lineHeight = 1.15f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        TodaySessionCard(
            session = todaySession,
            onStart = { todaySession?.let(viewModel::open) },
            onPlan = { viewModel.goBuild(today) },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(
                label = "Bodyweight",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.go(Screen.Body) },
            ) {
                Text(
                    buildAnnotatedString {
                        append(weight?.let { formatKilos(it.latest.kg) } ?: "—")
                        withStyle(SpanStyle(fontSize = 12.sp, color = TextMeta)) { append(" kg") }
                    },
                    color = TextPrimary,
                    style = oswald(28f, FontWeight.W700, lineHeight = 1.2f),
                )
                Text(
                    weight?.fortnightChange?.let { "${formatSigned(it)} in 14d" } ?: "log a weigh-in",
                    color = if (weight?.fortnightChange != null) Accent else TextMeta,
                    style = inter(12f, lineHeight = 1f),
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            val load = bankedSessions?.let { log -> remember(log, today) { weekLoad(log, today) } }
            Tile(label = "Last 7 days", modifier = Modifier.weight(1f)) {
                Text(
                    load?.sessions?.toString() ?: "—",
                    color = TextPrimary,
                    style = oswald(28f, FontWeight.W700, lineHeight = 1.2f),
                )
                Text(
                    // Still reading off disk: a neutral caption over a claim.
                    load?.caption() ?: "sessions",
                    color = if (load != null && load.volumeKg > 0f) Accent else TextMeta,
                    style = inter(12f, lineHeight = 1f),
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }

        WeekRingCard(
            banked = banked,
            planned = week.size,
            next = week.firstOrNull { !it.banked(today) && it.date >= today },
            onSeeWeek = { viewModel.go(Screen.Plan) },
        )

        val baseKcal = fuelViewModel.baseKcal.collectAsState().value
        val fuel = fuelViewModel.meals.collectAsState().value
            ?.filter { it.date == today }
            ?.let { meals ->
                remember(meals, todaySession, baseKcal) {
                    baseKcal?.let { summariseFuel(meals, targetKcal(todaySession != null, it)) }
                }
            }
        FuelStrip(summary = fuel, onClick = { viewModel.go(Screen.Fuel) })

        Column(Modifier.padding(top = 2.dp)) {
            SectionLabel("Last sessions", modifier = Modifier.padding(bottom = 9.dp))
            val banked = bankedSessions
            when {
                banked == null -> Unit
                banked.isEmpty() -> Text(
                    "Nothing banked yet. Finish a session and it lands here.",
                    color = TextMeta,
                    style = inter(12.5f, lineHeight = 1.5f),
                )
                // Only strength sessions are banked, so they all read as one kind.
                else -> banked.take(3).forEach { session ->
                    RuledRow(onClick = { viewModel.openSession(session) }) {
                        Icon(
                            SessionKind.STRENGTH.icon(),
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                session.name,
                                color = TextPrimary,
                                style = inter(14.5f, FontWeight.W500, lineHeight = 1.3f),
                            )
                            Text(
                                "${formatMinutes(session.seconds)} · " +
                                    "${formatVolume(session.volumeKg)} · ${session.totalSets} sets",
                                color = TextMeta,
                                style = inter(12f),
                            )
                        }
                        Text(session.dayLabel(), color = TextFaint, style = mono(12f))
                    }
                }
            }
        }
    }
}

/**
 * The tile's second line. Tonnage rides along as detail rather than leading,
 * since a week of runs and station work moves no barbell and would otherwise
 * read as an empty week.
 */
private fun WeekLoad.caption(): String {
    val noun = if (sessions == 1) "session" else "sessions"
    return when {
        sessions == 0 -> "bank a session"
        volumeKg <= 0f -> noun
        else -> "$noun · ${formatVolume(volumeKg)}"
    }
}

private const val RECENT_ROWS = 3

@Composable
private fun TodaySessionCard(
    session: PlannedSession?,
    onStart: () -> Unit,
    onPlan: () -> Unit,
) {
    if (session == null) {
        Panel(onClick = onPlan, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Today · open".uppercase(),
                color = Accent,
                style = inter(11f, FontWeight.W500, lineHeight = 1f, tracking = 0.12f),
            )
            Text(
                "Nothing planned".uppercase(),
                color = TextPrimary,
                style = display(34f),
            )
            AccentAction(
                "Plan a session",
                icon = Icons.Filled.Add,
                verticalPadding = 10.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPlan,
            )
        }
        return
    }

    Panel(
        onClick = onStart,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Today · ${session.kind.name.lowercase()}".uppercase(),
                color = Accent,
                style = inter(11f, FontWeight.W500, lineHeight = 1f, tracking = 0.12f),
            )
            Spacer(Modifier.weight(1f))
            if (session.done) {
                Text("banked", color = TextMeta, style = mono(12f))
            }
        }
        Text(
            session.name.uppercase(),
            color = TextPrimary,
            style = display(44f),
        )
        // A session that prescribes exercises can be counted; a run is described
        // by the line it was written with.
        if (session.exercises.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatBlock("${session.exercises.size}", "exercises")
                StatBlock("${session.plannedSets}", "sets")
                if (session.volumeKg > 0f) {
                    StatBlock(formatTonnes(session.volumeKg), "planned volume")
                }
            }
        } else if (session.note.isNotBlank()) {
            Text(session.note, color = TextSecondary, style = inter(13f, lineHeight = 1.4f))
        }
        AccentAction(
            if (session.done) "Open summary" else "Start session",
            icon = Icons.Filled.PlayArrow,
            verticalPadding = 10.dp,
            modifier = Modifier.fillMaxWidth(),
            onClick = onStart,
        )
    }
}

@Composable
private fun Tile(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Panel(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        SectionLabel(label, tracking = 0.12f, modifier = Modifier.padding(bottom = 7.dp))
        content()
    }
}

@Composable
private fun WeekRingCard(
    banked: Int,
    planned: Int,
    next: PlannedSession?,
    onSeeWeek: () -> Unit,
) {
    Panel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // No plan still draws the empty eight, rather than a bare circle.
            SegmentRing(size = 74.dp, done = banked, total = planned.takeIf { it > 0 } ?: 8, strokeWidth = 9f) {
                Text("$banked/$planned", color = TextPrimary, style = oswald(20f, FontWeight.W700))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "This week's sessions",
                    color = TextPrimary,
                    style = inter(15f, FontWeight.W500, lineHeight = 1.3f),
                )
                Text(
                    when {
                        planned == 0 -> "Nothing on the plan yet."
                        next == null -> "The week is banked. Write the next one."
                        else -> "$banked of $planned banked. Next up: ${next.name}."
                    },
                    color = TextSecondary,
                    style = inter(12.5f, lineHeight = 1.5f),
                    modifier = Modifier.padding(top = 3.dp),
                )
                Text(
                    "See the week →".uppercase(),
                    color = Accent,
                    style = inter(12f, FontWeight.W500, lineHeight = 1f, tracking = 0.06f),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable(onClick = onSeeWeek),
                )
            }
        }
    }
}

@Composable
private fun FuelStrip(summary: FuelSummary?, onClick: () -> Unit) {
    Panel(onClick = onClick, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.Restaurant,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(19.dp),
            )
            // Protein is the macro with the hard floor, so it is the one the strip carries.
            val protein = summary?.macros?.firstOrNull { it.label == "Protein" }
            Column(Modifier.weight(1f)) {
                Text(
                    protein?.let { "Protein ${it.value}" } ?: "Plan today's meals",
                    color = TextPrimary,
                    style = inter(14.5f, FontWeight.W500, lineHeight = 1.3f),
                )
                Meter(
                    fraction = (protein?.percent ?: 0) / 100f,
                    height = 4.dp,
                    track = Track,
                    modifier = Modifier.padding(top = 7.dp),
                )
            }
            Text(
                summary?.let { "${formatKcal(it.targetKcal)} kcal" } ?: "—",
                color = TextMeta,
                style = mono(12f),
            )
        }
    }
}
