package com.repsrox.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val FINISHED_AT: Instant = Instant.ofEpochSecond(1_755_302_400)

private fun session(
    name: String = "Lower push + sled finisher",
    seconds: Int = 3492,
    exercises: List<LoggedExercise> = listOf(
        LoggedExercise("Back squat", List(5) { WorkSet(5, "120") }),
        LoggedExercise("Sled push", List(4) { WorkSet(25, "150", SetUnit.METRES) }),
    ),
) = Session(FINISHED_AT, name, seconds, exercises)

class SessionLogCodecTest {

    @Test
    fun `round trips a session`() {
        assertEquals(listOf(session()), decodeSessions(encodeSessions(listOf(session()))))
    }

    @Test
    fun `keeps the unit that says a figure is metres`() {
        val decoded = decodeSessions(encodeSessions(listOf(session())))
        assertEquals(SetUnit.METRES, decoded.single().exercises[1].sets.first().unit)
    }

    @Test
    fun `keeps the readable records and drops the rest`() {
        val raw = """
            1755302400|3492|Lower push|Back squat:5*120
            not-a-time|3492|Lower push|Back squat:5*120
            1755216000|nope|Lower push|Back squat:5*120
            1755129600|1800|Upper pull|
        """.trimIndent()

        assertEquals(listOf("Lower push"), decodeSessions(raw).map { it.name })
    }

    @Test
    fun `drops the sets it cannot read but keeps the session`() {
        val decoded = decodeSessions("1755302400|3492|Lower push|Back squat:5*120,x*120,5*heavy")
        assertEquals(listOf(WorkSet(5, "120")), decoded.single().exercises.single().sets)
    }

    @Test
    fun `keeps a bodyweight session, so yesterday's does not read as the newest`() {
        // As older builds wrote it: the load left empty, not zero.
        val raw = """
            1755302400|1800|Core|Burpees:12*,12*;Broad jump:20**m
            1755216000|3492|Lower push|Back squat:5*120
        """.trimIndent()

        val newest = decodeSessions(raw).first()
        assertEquals("Core", newest.name)
        assertEquals(
            listOf(
                LoggedExercise("Burpees", List(2) { WorkSet(12, "") }),
                LoggedExercise("Broad jump", listOf(WorkSet(20, "", SetUnit.METRES))),
            ),
            newest.exercises,
        )
        assertEquals(raw, encodeSessions(decodeSessions(raw)))
    }

    @Test
    fun `reads records from before the plan link, and writes them back unchanged`() {
        val raw = """
            1755302400|3492|Lower push|Back squat:5*120,5*120;Sled push:25*150*m
            1755129600|1800|Upper pull|Barbell row:8*60
        """.trimIndent()

        val log = decodeSessions(raw)
        assertEquals(listOf(null, null), log.map { it.plannedId })
        assertEquals(raw, encodeSessions(log))
    }

    @Test
    fun `round trips the planned session a record came from`() {
        val linked = session().copy(plannedId = "rolling-2025-08-11-0")
        assertEquals(listOf(linked), decodeSessions(encodeSessions(listOf(linked))))
    }

    @Test
    fun `reads an empty link as none`() {
        assertNull(decodeSessions("1755302400|3492|Lower push|Back squat:5*120|").single().plannedId)
    }

    @Test
    fun `decodes an emptied log as empty, not as a bad record`() {
        assertEquals(emptyList<Session>(), decodeSessions(""))
    }

    @Test
    fun `returns sessions newest first however they were stored`() {
        val raw = """
            1755129600|1800|Older|Back squat:5*120
            1755302400|3492|Newer|Back squat:5*120
        """.trimIndent()

        assertEquals(listOf("Newer", "Older"), decodeSessions(raw).map { it.name })
    }

    @Test
    fun `strips separators out of a name rather than letting it break the record`() {
        val decoded = decodeSessions(encodeSessions(listOf(session(name = "Legs|and:sled"))))
        assertEquals("Legsandsled", decoded.single().name)
    }
}

class BankedForTest {

    private val zone = ZoneId.of("UTC")

    /** The Wednesday of a week running Monday 10 to Sunday 16 August. */
    private val day = LocalDate.of(2026, 8, 12)

    private fun planned(id: String, date: LocalDate = day, name: String = "Easy day") =
        PlannedSession(id, date, name, SessionKind.STRENGTH, done = true)

    private fun banked(date: LocalDate, plannedId: String? = null, name: String = "Easy day", hour: Long = 12) =
        session(name = name).copy(
            finishedAt = date.atStartOfDay(zone).plusHours(hour).toInstant(),
            plannedId = plannedId,
        )

    /** Through the codec, so it is matched as the log hands it back: newest first, names stripped. */
    private fun logOf(vararg sessions: Session) = decodeSessions(encodeSessions(sessions.toList()))

    private fun List<Session>.find(planned: PlannedSession, vararg others: PlannedSession) =
        bankedFor(planned, listOf(planned) + others, zone)

    @Test
    fun `finds a linked session done early or late, in another week even`() {
        for (done in listOf(day.minusDays(1), day.plusDays(1), day.plusDays(9))) {
            val record = banked(done, plannedId = "a")
            assertEquals(record, logOf(record).find(planned("a")))
        }
    }

    @Test
    fun `finds a linked session renamed and moved since`() {
        val record = banked(day, plannedId = "a")
        assertEquals(record, logOf(record).find(planned("a", day.plusDays(8), "Recovery")))
    }

    @Test
    fun `tells two linked sessions of the same name apart`() {
        val first = banked(day, plannedId = "b")
        val second = banked(day.plusDays(1), plannedId = "a")
        val log = logOf(first, second)
        val a = planned("a")
        val b = planned("b", day.plusDays(1))

        assertEquals(second, log.find(a, b))
        assertEquals(first, log.find(b, a))
    }

    @Test
    fun `takes the newest of two records linked to one session`() {
        val again = banked(day, plannedId = "a", hour = 18)
        assertEquals(again, logOf(banked(day, plannedId = "a"), again).find(planned("a")))
    }

    @Test
    fun `finds an unlinked session whose name lost its separators in the log`() {
        val found = logOf(banked(day, name = "Lower 2, muscle")).find(planned("a", name = "Lower 2, muscle"))
        assertEquals("Lower 2 muscle", found?.name)
    }

    @Test
    fun `finds an unlinked session done on another day of the week`() {
        for (done in listOf(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 16))) {
            val record = banked(done)
            assertEquals(record, logOf(record).find(planned("a")))
        }
    }

    @Test
    fun `prefers the planned day to a newer one in the same week`() {
        val onTheDay = banked(day)
        assertEquals(onTheDay, logOf(onTheDay, banked(day.plusDays(2))).find(planned("a")))
    }

    @Test
    fun `leaves work done on another session's planned day to that session`() {
        val record = banked(day.plusDays(1))
        val other = planned("b", day.plusDays(1))

        assertNull(logOf(record).find(planned("a"), other))
        assertEquals(record, logOf(record).find(other, planned("a")))
    }

    @Test
    fun `prefers the linked record to an unlinked one on the planned day`() {
        val linked = banked(day.minusDays(1), plannedId = "a")
        assertEquals(linked, logOf(linked, banked(day)).find(planned("a")))
    }

    @Test
    fun `never opens strength work for a run of the same name`() {
        val run = planned("a").copy(kind = SessionKind.RUN)
        assertNull(logOf(banked(day)).find(run))
    }

    @Test
    fun `passes over another name, another week and another session's record`() {
        assertNull(logOf(banked(day, name = "Lower push")).find(planned("a")))
        assertNull(logOf(banked(day.plusDays(7))).find(planned("a")))
        assertNull(logOf(banked(day, plannedId = "b")).find(planned("a")))
        assertNull(emptyList<Session>().find(planned("a")))
    }
}

class SessionFiguresTest {

    @Test
    fun `counts every banked set`() {
        assertEquals(9, session().totalSets)
    }

    @Test
    fun `banks tonnage from the loaded sets only`() {
        // 5 × 5 × 120 kg; the sled's four 25 m lengths are a distance, not reps.
        assertEquals(3000f, session().volumeKg, 0.01f)
    }

    @Test
    fun `reads the heaviest loaded set, never a carry`() {
        val heavy = session(
            exercises = listOf(
                LoggedExercise("Back squat", listOf(WorkSet(5, "120"), WorkSet(3, "140"))),
                LoggedExercise("Sled push", listOf(WorkSet(25, "150", SetUnit.METRES))),
            ),
        )
        assertEquals(TopSet("Back squat", WorkSet(3, "140")), heavy.topSet)
    }

    @Test
    fun `has no top set when nothing loaded was banked`() {
        val carriesOnly = session(
            exercises = listOf(
                LoggedExercise("Sled push", listOf(WorkSet(25, "150", SetUnit.METRES))),
            ),
        )
        assertNull(carriesOnly.topSet)
    }

    @Test
    fun `has no top set when only bodyweight was banked`() {
        val bodyweight = session(exercises = listOf(LoggedExercise("Burpees", listOf(WorkSet(12, "")))))
        assertNull(bodyweight.topSet)
    }

    @Test
    fun `shows tonnes above a tonne and kilos below it`() {
        assertEquals("7.8t", formatVolume(7820f))
        assertEquals("840 kg", formatVolume(840f))
    }
}

class SessionDetailTest {

    @Test
    fun `spells out the reps when the weight held`() {
        val exercise = LoggedExercise("Back squat", List(3) { WorkSet(5, "120") })
        assertEquals("5 / 5 / 5 · 120 kg", exercise.detail())
    }

    @Test
    fun `counts the lengths when the figure is metres`() {
        val exercise = LoggedExercise("Sled push", List(4) { WorkSet(25, "150", SetUnit.METRES) })
        assertEquals("4 × 25 m · 150 kg", exercise.detail())
    }

    @Test
    fun `names no load for bodyweight work`() {
        assertEquals("12 / 12", LoggedExercise("Burpees", List(2) { WorkSet(12, "") }).detail())
        assertEquals(
            "1 × 20 m",
            LoggedExercise("Broad jump", listOf(WorkSet(20, "", SetUnit.METRES))).detail(),
        )
        assertEquals(
            "8 / 8×10",
            LoggedExercise("Pull-up", listOf(WorkSet(8, ""), WorkSet(8, "10"))).detail(),
        )
    }

    @Test
    fun `pairs reps with weight when the load moved between sets`() {
        val exercise = LoggedExercise("Back squat", listOf(WorkSet(5, "120"), WorkSet(3, "140")))
        assertEquals("5×120 / 3×140", exercise.detail())
    }
}

class SessionDayLabelTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    /** Saturday, and the day the design's week calls today. */
    private val today: LocalDate = LocalDate.of(2026, 8, 15)

    private fun bankedOn(date: LocalDate) =
        session().copy(finishedAt = date.atStartOfDay(zone).toInstant())

    private fun labelFor(date: LocalDate) = bankedOn(date).dayLabel(today, zone)

    @Test
    fun `names today and yesterday rather than dating them`() {
        assertEquals("today", labelFor(today))
        assertEquals("yesterday", labelFor(today.minusDays(1)))
    }

    @Test
    fun `gives the weekday for the rest of the week`() {
        assertEquals("Wed", labelFor(today.minusDays(3)))
        assertEquals("Sun", labelFor(today.minusDays(6)))
    }

    @Test
    fun `dates anything a weekday would be ambiguous for`() {
        assertEquals("8 Aug", labelFor(today.minusDays(7)))
        assertEquals("5 Aug", labelFor(today.minusDays(10)))
    }

    @Test
    fun `reads the day off the zone it was banked in`() {
        assertEquals(today, bankedOn(today).day(zone))
    }
}

class WeekLoadTest {

    private val today = LocalDate.of(2026, 8, 15)
    private val zone = ZoneId.of("UTC")

    private fun session(day: LocalDate, vararg sets: WorkSet) = Session(
        finishedAt = day.atStartOfDay(zone).toInstant().plusSeconds(12 * 3600),
        name = "Session",
        seconds = 3492,
        exercises = listOf(LoggedExercise("Back squat", sets.toList())),
    )

    private fun reps(reps: Int, kg: String) = WorkSet(reps, kg, SetUnit.REPS)
    private fun metres(m: Int, kg: String) = WorkSet(m, kg, SetUnit.METRES)

    @Test
    fun `counts the sessions and tonnage of the seven days ending today`() {
        val load = weekLoad(
            listOf(
                session(today, reps(5, "120")),
                session(today.minusDays(6), reps(5, "100")),
            ),
            today,
            zone,
        )

        assertEquals(2, load.sessions)
        assertEquals(1100f, load.volumeKg, 0.01f)
    }

    @Test
    fun `the seventh day back is outside the window`() {
        val load = weekLoad(listOf(session(today.minusDays(7), reps(5, "120"))), today, zone)

        assertEquals(0, load.sessions)
        assertEquals(0f, load.volumeKg, 0.01f)
    }

    @Test
    fun `a session dated ahead of today is not this week's work`() {
        val load = weekLoad(listOf(session(today.plusDays(1), reps(5, "120"))), today, zone)

        assertEquals(0, load.sessions)
    }

    @Test
    fun `a week of metre-logged work counts as sessions but moves no tonnage`() {
        val load = weekLoad(listOf(session(today, metres(25, "150"))), today, zone)

        assertEquals(1, load.sessions)
        assertEquals(0f, load.volumeKg, 0.01f)
    }

    @Test
    fun `nothing banked is an empty week rather than no answer`() {
        val load = weekLoad(emptyList(), today, zone)

        assertEquals(0, load.sessions)
        assertEquals(0f, load.volumeKg, 0.01f)
    }
}
