package com.repsrox.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.repsrox.app.data.DEFAULT_REST_SECONDS
import com.repsrox.app.data.Exercise
import com.repsrox.app.data.LoggedExercise
import com.repsrox.app.data.PlanRepository
import com.repsrox.app.data.PlannedSession
import com.repsrox.app.data.ProfileRepository
import com.repsrox.app.data.REST_RANGE_SECONDS
import com.repsrox.app.data.REST_STEP_SECONDS
import com.repsrox.app.data.RUN_SECONDS_PER_KM
import com.repsrox.app.data.RollingPlanRepository
import com.repsrox.app.data.Session
import com.repsrox.app.data.SessionKind
import com.repsrox.app.data.SessionRepository
import com.repsrox.app.data.WorkoutProgress
import com.repsrox.app.data.WorkoutRepository
import com.repsrox.app.data.bankedFor
import com.repsrox.app.data.formatMinutes
import com.repsrox.app.data.rollingWeek
import com.repsrox.app.data.weekStart
import com.repsrox.app.data.writeDownWeek
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

/**
 * Everything the design's script block kept in component state. Every clock
 * here starts at zero and stopped: opening a board is not starting the work on
 * it, which is what the Start button is for.
 *
 * The strength session is the one thing here that outlives the process: finishing
 * it writes it to [SessionRepository] and the summary reads it back. The run
 * holds its open splits only as long as the process lives, but a session
 * killed mid-way — the process, not the athlete — picks back up where the
 * tracker last saved it, through [WorkoutRepository].
 */
class RepsRoxViewModel(application: Application) : AndroidViewModel(application) {

    private val sessions = SessionRepository(application)
    private val plans = PlanRepository(application)
    private val workouts = WorkoutRepository(application)
    private val profile = ProfileRepository(application)
    private val rolling = RollingPlanRepository(application)

    var screen by mutableStateOf(Screen.Today)
        private set

    /**
     * The screen whose link led here. Body, the summary and the builder
     * each have more than one way in, so a fixed parent sends Back somewhere the
     * athlete never was. Null falls back to [parent].
     */
    private var cameFrom: Screen? = null

    /**
     * The session being tracked, once one has been opened off the plan. Null until
     * then, which is when the screens fall back to the design's own content.
     */
    var activeSession by mutableStateOf<PlannedSession?>(null)
        private set

    /** The week being looked at, shared by the week screen and the plan shelf. */
    var weekStart by mutableStateOf(LocalDate.now().weekStart())
        private set

    /** The day a new session is opened against — whichever one was tapped. */
    var buildDate by mutableStateOf(LocalDate.now())
        private set

    /** The session the builder is editing, or null when it's building a fresh one. */
    var editingSession by mutableStateOf<PlannedSession?>(null)
        private set

    /** Sets banked per exercise, indexed alongside [activeExercises]. Sized by [open]. */
    val setsDone = mutableStateListOf<Int>()

    var currentExercise by mutableIntStateOf(0)
        private set

    var restSeconds by mutableIntStateOf(0)
        private set

    /** How long the rest clock is wound to after a set. Kept across sessions. */
    var restTarget by mutableIntStateOf(DEFAULT_REST_SECONDS)
        private set

    /** The live session's own clock. Starts at zero and stopped, like the run's. */
    var sessionSeconds by mutableIntStateOf(0)
        private set

    /** True while a session's board is open — finished or not yet started included. */
    var sessionLive by mutableStateOf(false)
        private set

    /** True only while the session clock is running — Start begins it, not arriving. */
    var sessionOn by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch { profile.restSeconds.collect { restTarget = it } }
    }

    /** The run's own clock. Starts at zero and stopped: opening the board is not running. */
    var runSeconds by mutableIntStateOf(0)
        private set

    var runOn by mutableStateOf(false)
        private set

    /** Kilometres closed, in the order they were run. What the splits table shows. */
    val runSplits = mutableStateListOf<Int>()

    /**
     * Which banked session the summary shows. Null means the newest one. Held whole
     * rather than looked up in the log, since one just finished is still being
     * written and the newest on disk is the session before it.
     */
    var viewedSession by mutableStateOf<Session?>(null)
        private set

    /** Null until the first read off disk lands, so the summary does not flash its empty state. */
    val bankedSessions: StateFlow<List<Session>?> = sessions.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ── Derived ─────────────────────────────────────────────────────────────

    /** What the live tracker works through — the opened session's own board. */
    val activeExercises: List<Exercise>
        get() = activeSession?.exercises.orEmpty()

    val plannedSets: Int get() = activeExercises.sumOf { it.sets.size }

    val totalSetsDone: Int get() = setsDone.sum()

    /** The clock on the kilometre in progress. */
    val currentLapSeconds: Int get() = runSeconds - runSplits.sum()

    /** Average kilometre so far. Null until one has been closed. */
    val runPace: String?
        get() = if (runSplits.isEmpty()) null else formatMinutes(runSplits.sum() / runSplits.size)

    /** Fixed to [Locale.US] so the decimal separator matches the rest of the design. */
    val runKilometres: String
        get() = String.format(Locale.US, "%.2f", runSeconds / RUN_SECONDS_PER_KM)

    /** The exercises as actually worked, which is what gets banked. */
    private val bankedExercises: List<LoggedExercise>
        get() = activeExercises.mapIndexedNotNull { index, exercise ->
            val done = setsDone.getOrElse(index) { 0 }
            if (done == 0) null else LoggedExercise(exercise.name, exercise.sets.take(done))
        }

    // ── Intents ─────────────────────────────────────────────────────────────

    fun go(destination: Screen) {
        // Walking back into the live screen after banking one starts the next.
        if (destination == Screen.Live && !sessionLive) startSession()
        // Every route into the summary but picking a session shows the newest.
        if (destination == Screen.Summary) viewedSession = null
        moveTo(destination)
    }

    /** A tap on the bottom bar. Nothing was followed to get there, so Back has nothing to retrace. */
    fun selectTab(tab: NavTab) {
        go(tab.root)
        cameFrom = null
    }

    /** Opens one particular session, rather than whichever is newest on disk. */
    fun openSession(session: Session) {
        viewedSession = session
        moveTo(Screen.Summary)
    }

    /** Back retraces the link that was followed, and only then falls to the screen's fixed parent. */
    fun back(): Boolean {
        val target = cameFrom ?: screen.parent() ?: return false
        cameFrom = null
        screen = target
        return true
    }

    /**
     * Only a screen that holds links is somewhere to go back to: leaving the
     * builder or a finished tracker is not a step Back should undo.
     */
    private fun moveTo(destination: Screen) {
        cameFrom = screen.takeIf { it in LINKING_SCREENS && it != destination }
        screen = destination
    }

    /**
     * Tapping a set banks every set up to it; tapping the last banked set gives
     * it back. Either way the rest clock restarts.
     */
    fun logSet(exercise: Int, index: Int) {
        setsDone[exercise] = if (setsDone[exercise] == index + 1) index else index + 1
        restSeconds = restTarget
        // Banking a set on a board never started is starting it. A clock that was
        // paused on purpose stays paused.
        if (sessionSeconds == 0) sessionOn = true
        persist()
    }

    fun toggleSession() {
        sessionOn = !sessionOn
        persist()
    }

    /** Moves the rest by [steps] notches, and the clock with it if one is running. */
    fun adjustRest(steps: Int) {
        val target = (restTarget + steps * REST_STEP_SECONDS).coerceIn(REST_RANGE_SECONDS)
        val change = target - restTarget
        if (change == 0) return
        restTarget = target
        if (restSeconds > 0) restSeconds = (restSeconds + change).coerceAtLeast(0)
        viewModelScope.launch { profile.setRestSeconds(target) }
    }

    /**
     * Rewrites the exercise at [index] on the open board — a set run heavy or light,
     * or one more set than was written. Returns the session as it now reads so the
     * caller can write it to the plan, or null when there is nothing open to change.
     * Sets banked past the end of a shortened exercise are given back.
     */
    fun updateExercise(index: Int, exercise: Exercise): PlannedSession? {
        val session = activeSession ?: return null
        if (index !in session.exercises.indices) return null
        val updated = session.copy(
            exercises = session.exercises.toMutableList().also { it[index] = exercise },
        )
        activeSession = updated
        setsDone[index] = setsDone[index].coerceAtMost(exercise.sets.size)
        persist()
        return updated
    }

    /**
     * Takes the exercise at [index] off the open board, and the sets banked into it
     * with it. Returns the session as it now reads so the caller can write it to the
     * plan, or null when nothing changed — a board is never emptied of its last
     * exercise, since a strength session holding nothing is not a session.
     */
    fun removeExercise(index: Int): PlannedSession? {
        val session = activeSession ?: return null
        if (index !in session.exercises.indices || session.exercises.size <= 1) return null
        val updated = session.copy(
            exercises = session.exercises.toMutableList().also { it.removeAt(index) },
        )
        activeSession = updated
        setsDone.removeAt(index)
        // Stay on the same exercise when one above it goes; otherwise the next one
        // slides into place, or the last is stepped back onto.
        if (index < currentExercise) currentExercise--
        currentExercise = currentExercise.coerceIn(0, updated.exercises.lastIndex)
        persist()
        return updated
    }

    fun selectExercise(index: Int) {
        currentExercise = index
        persist()
    }

    fun skipRest() {
        restSeconds = 0
    }

    /**
     * Writes the session to disk and opens its summary. A session with nothing
     * banked in it is worth no record, so it just ends.
     */
    fun finishSession() {
        val worked = bankedExercises
        val opened = activeSession
        if (worked.isNotEmpty()) {
            val session = Session(
                finishedAt = Instant.now(),
                name = opened?.name ?: "Session",
                seconds = sessionSeconds,
                exercises = worked,
                plannedId = opened?.id,
            )
            // In this order: a session marked done has to have its record on disk, and
            // what was saved to resume it is only let go of once it has.
            viewModelScope.launch {
                sessions.bank(session)
                if (opened != null) {
                    markDone(opened.id)
                    workouts.clear(opened.id)
                }
            }
            openSession(session)
        } else {
            // Nothing worth a record, and nothing left to resume.
            if (opened != null) viewModelScope.launch { workouts.clear(opened.id) }
            // With nothing banked the summary would show some older session as this one.
            go(Screen.Plan)
        }
        sessionLive = false
        sessionOn = false
    }

    /**
     * Marks [id] done. A session the plan is only printing holds no row to mark, so
     * its week is written down first — the same step any other change to it takes.
     */
    private suspend fun markDone(id: String) {
        rollingWeek(id)?.let { week ->
            writeDownWeek(plans.sessions.first(), rolling.plan.first(), week)?.let { plans.replaceAll(it) }
        }
        plans.setDone(id, done = true)
    }

    /**
     * Ends a run: marks its plan session done and drops whatever was saved to
     * resume it. A board the clock never ran on was not worked, so it stays open
     * on the plan. A run is not banked as a session, so there is no summary to show —
     * it goes back to the week instead.
     */
    fun endTracked() {
        val opened = activeSession
        val worked = runSeconds > 0
        runOn = false
        if (opened != null && worked) {
            // Let go of first, so nothing saves progress against a session now done.
            activeSession = null
            viewModelScope.launch { workouts.clear(opened.id) }
            viewModelScope.launch { markDone(opened.id) }
        }
        go(Screen.Plan)
    }

    /**
     * Opens a session off the plan — what the live tracker (or run screen)
     * works through. Reopening the session already being tracked keeps whatever
     * has been banked into it; a different one picks up whatever was saved
     * against it, or starts clean.
     */
    fun open(session: PlannedSession) {
        if (!session.done) {
            openTracker(session)
            return
        }
        // A finished session opens what was banked for it, not a blank board to
        // work through — and bank — a second time. Read off disk, since the copy
        // held here may be stale or not loaded yet and would miss it.
        val from = screen
        viewModelScope.launch {
            val banked = sessions.sessions.first().bankedFor(session, plans.sessions.first())
            // The athlete went somewhere else while it was being read; leave them there.
            if (screen != from) return@launch
            if (banked != null) openSession(banked) else openTracker(session)
        }
    }

    /** Puts [session] on the board it is worked through on. */
    private fun openTracker(session: PlannedSession) {
        val tracker = when (session.kind) {
            SessionKind.RUN -> Screen.Run
            SessionKind.STRENGTH, SessionKind.REST -> Screen.Live
        }
        // The session already on the board is walked back into as it stands: what
        // is saved for it holds the clock but not the splits.
        if (session == activeSession && !session.done) {
            go(tracker)
            return
        }
        if (session.id != activeSession?.id) persist()
        activeSession = session
        setsDone.clear()
        setsDone.addAll(List(session.exercises.size) { 0 })
        startSession()
        if (session.kind == SessionKind.RUN) startRun()
        if (!session.done) restore(session.id, session.exercises)
        go(tracker)
    }

    /** Moves the week screen to the week beginning [date]. */
    fun goToWeek(date: LocalDate) {
        weekStart = date.weekStart()
    }

    /** Opens the builder to add a fresh session on [date]. */
    fun goBuild(date: LocalDate) {
        buildDate = date
        editingSession = null
        go(Screen.Build)
    }

    /** Opens the builder to edit [session] in place. */
    fun goEdit(session: PlannedSession) {
        buildDate = session.date
        editingSession = session
        go(Screen.Build)
    }

    /** Clears the board for the next session. The clock starts at zero, not mid-session. */
    private fun startSession() {
        setsDone.indices.forEach { setsDone[it] = 0 }
        currentExercise = 0
        restSeconds = 0
        sessionSeconds = 0
        sessionLive = true
        sessionOn = false
    }

    fun toggleRun() {
        runOn = !runOn
        persist()
    }

    /** Closes the kilometre in progress at whatever the clock says it took. */
    fun lap() {
        val lap = currentLapSeconds
        // A lap of nothing is a double tap, not a kilometre.
        if (lap <= 0) return
        runSplits.add(lap)
    }

    /** Clears the run board. The clock starts at zero and stopped. */
    private fun startRun() {
        runOn = false
        runSeconds = 0
        runSplits.clear()
    }

    /** One second of wall clock: rest counts down, the timers count up. */
    fun tick() {
        if (restSeconds > 0) restSeconds--
        if (sessionLive && sessionOn) {
            sessionSeconds++
            // Often enough that a killed process loses seconds, not the session.
            if (sessionSeconds % 10 == 0) persist()
        }
        if (runOn) {
            runSeconds++
            if (runSeconds % 10 == 0) persist()
        }
    }

    /** Writes the tracker's state against the active session. A banked session has no need to save. */
    private fun persist() {
        val session = activeSession?.takeIf { !it.done } ?: return
        val id = session.id
        // A run saves its own clock, keeping the tracker's exercise selection
        // alongside, though only the strength session reads it back.
        val progress = when (session.kind) {
            SessionKind.RUN -> WorkoutProgress(runSeconds, 0, setsDone.toList())
            else -> WorkoutProgress(sessionSeconds, currentExercise, setsDone.toList())
        }
        viewModelScope.launch { workouts.save(id, progress) }
    }

    private fun restore(id: String, exercises: List<Exercise>) {
        viewModelScope.launch {
            val saved = workouts.load(id) ?: return@launch
            // The read is async: skip it if another session was opened meanwhile, or
            // if the session has been edited since and no longer lines up.
            if (activeSession?.id != id || saved.setsDone.size != exercises.size) return@launch
            if (activeSession?.kind == SessionKind.RUN) {
                runSeconds = saved.elapsed
                return@launch
            }
            saved.setsDone.forEachIndexed { index, done ->
                setsDone[index] = done.coerceIn(0, exercises[index].sets.size)
            }
            currentExercise = saved.currentExercise.coerceIn(0, exercises.lastIndex)
            sessionSeconds = saved.elapsed
        }
    }
}
