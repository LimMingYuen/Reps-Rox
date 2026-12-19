package com.repsrox.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/** The plan that repeats: what it prints onto the weeks ahead, and what it leaves alone. */
class RollingPlanTest {

    private val monday = LocalDate.of(2026, 9, 7)
    private val squat = buildExercise("Back squat", sets = 5, reps = 5, kg = 120f)

    private val plan = WeekTemplate(
        id = "p1",
        name = "Imported plan",
        sessions = listOf(
            TemplateSession(DayOfWeek.MONDAY, "Lower A", SessionKind.STRENGTH, exercises = listOf(squat)),
            TemplateSession(DayOfWeek.THURSDAY, "Upper A", SessionKind.STRENGTH, exercises = listOf(squat)),
        ),
    )

    private fun stored(date: LocalDate, id: String = "s1", done: Boolean = false) =
        PlannedSession(id, date, "Written down", SessionKind.STRENGTH, done = done)

    @Test
    fun `a plan prints onto every week ahead, not just this one`() {
        val projected = projectPlan(stored = emptyList(), rolling = plan, today = monday, weeks = 4)

        assertEquals(8, projected.size)
        assertEquals(
            listOf(monday, monday.plusDays(3), monday.plusWeeks(1), monday.plusWeeks(1).plusDays(3)),
            projected.take(4).map { it.date },
        )
        assertEquals(listOf("Lower A", "Upper A"), projected.take(2).map { it.name })
    }

    @Test
    fun `no plan in force leaves the week exactly as it was written`() {
        val written = listOf(stored(monday))
        assertEquals(written, projectPlan(written, rolling = null, today = monday))
        assertEquals(written, projectPlan(written, rolling = plan.copy(sessions = emptyList()), today = monday))
    }

    @Test
    fun `a week holding anything of its own is left whole to itself`() {
        val projected = projectPlan(listOf(stored(monday.plusDays(2))), plan, today = monday, weeks = 2)

        // This week is that one session and nothing else; next week still prints.
        assertEquals(listOf(monday.plusDays(2)), projected.filter { it.date < monday.plusWeeks(1) }.map { it.date })
        assertEquals(2, projected.count { it.date >= monday.plusWeeks(1) })
    }

    @Test
    fun `weeks behind you are never printed into`() {
        val lastWeek = monday.minusWeeks(1)
        val projected = projectPlan(emptyList(), plan, today = monday, weeks = 2)

        assertTrue(projected.none { it.date < monday })
        assertTrue(projected.none { it.date.weekStart() == lastWeek })
    }

    @Test
    fun `a printed session says which week it came from, a written one does not`() {
        val printed = projectPlan(emptyList(), plan, today = monday, weeks = 1).first()

        assertEquals(monday, rollingWeek(printed.id))
        assertNull(rollingWeek("a1"))
        assertNull(rollingWeek("rolling-not-a-date-0"))
    }

    @Test
    fun `editing a printed week writes it down first, so there is something to edit`() {
        val written = writeDownWeek(stored = emptyList(), rolling = plan, weekStart = monday)!!

        assertEquals(listOf(monday, monday.plusDays(3)), written.map { it.date })
        assertEquals(listOf("Lower A", "Upper A"), written.map { it.name })
        // The ids it lands under are the ones the week was being read by, so the
        // edit that triggered this still finds its own session afterwards.
        assertEquals(
            projectPlan(emptyList(), plan, monday, weeks = 1).map { it.id },
            written.map { it.id },
        )
    }

    @Test
    fun `a week already written down is left alone, and so is one with no plan`() {
        val own = listOf(stored(monday.plusDays(1)))

        assertNull(writeDownWeek(own, plan, monday))
        assertNull(writeDownWeek(emptyList(), rolling = null, weekStart = monday))
        assertNull(writeDownWeek(emptyList(), plan.copy(sessions = emptyList()), monday))
    }

    @Test
    fun `writing one week down leaves every other week to the plan`() {
        val written = writeDownWeek(emptyList(), plan, monday)!!
        val projected = projectPlan(written, plan, today = monday, weeks = 3)

        // This week is now its own; the two ahead of it are still the plan's.
        assertEquals(2, projected.count { it.date.weekStart() == monday })
        assertEquals(2, projected.count { it.date.weekStart() == monday.plusWeeks(1) })
        assertTrue(projected.filter { it.date.weekStart() == monday }.none { rollingWeek(it.id) != monday })
    }

    @Test
    fun `weeks the plan printed are written down as they pass`() {
        val settled = settleWeeks(emptyList(), plan, from = monday.minusWeeks(2), today = monday)!!

        // The two weeks behind this one, and not the week under way — it still prints.
        assertEquals(
            listOf(monday.minusWeeks(2), monday.minusWeeks(1)),
            settled.map { it.date.weekStart() }.distinct(),
        )
        assertEquals(4, settled.size)
        assertTrue(settled.none { it.done })
        assertEquals(listOf("Lower A", "Upper A"), settled.take(2).map { it.name })
    }

    @Test
    fun `settling leaves alone a week that is already its own business`() {
        val own = stored(monday.minusWeeks(1).plusDays(2), id = "mine")
        val settled = settleWeeks(listOf(own), plan, from = monday.minusWeeks(2), today = monday)!!

        assertEquals(listOf("mine"), settled.filter { it.date.weekStart() == monday.minusWeeks(1) }.map { it.id })
        assertEquals(2, settled.count { it.date.weekStart() == monday.minusWeeks(2) })
    }

    @Test
    fun `there is nothing to settle without a plan, or on a week already settled`() {
        assertNull(settleWeeks(emptyList(), rolling = null, from = monday.minusWeeks(2), today = monday))
        assertNull(settleWeeks(emptyList(), plan.copy(sessions = emptyList()), monday.minusWeeks(2), monday))
        assertNull(settleWeeks(emptyList(), plan, from = monday, today = monday))
        assertNull(settleWeeks(emptyList(), plan, from = monday.plusWeeks(1), today = monday))
    }

    @Test
    fun `a settled week survives where the projection no longer reaches it`() {
        val lastWeek = monday.minusWeeks(1)
        assertTrue(projectPlan(emptyList(), plan, today = monday).none { it.date.weekStart() == lastWeek })

        val settled = settleWeeks(emptyList(), plan, from = lastWeek, today = monday)!!
        assertEquals(2, projectPlan(settled, plan, today = monday).count { it.date.weekStart() == lastWeek })
    }

    @Test
    fun `a finished week keeps its record when the plan is still in force`() {
        val done = listOf(stored(monday, id = "banked", done = true))
        val projected = projectPlan(done, plan, today = monday, weeks = 2)

        assertEquals(listOf("banked"), projected.filter { it.date.weekStart() == monday }.map { it.id })
        assertTrue(projected.single { it.id == "banked" }.done)
    }

    @Test
    fun `a document becomes a plan keyed by the day of the week, not the date`() {
        val parsed = parsePlan(
            """
            ## Sessions

            ### 2026-09-07 · Lower A — Quad focus
            | Exercise | Sets | Reps | Weight |
            | --- | --- | --- | --- |
            | Back squat | 4 | 10 | 60 |

            ### 2026-09-10 · Upper A
            | Exercise | Sets | Reps | Weight |
            | --- | --- | --- | --- |
            | Bench press | 3 | 8 | 50 |
            """.trimIndent(),
        )

        val template = parsed.asWeekTemplate(id = "t1", name = "Imported plan")!!

        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), template.sessions.map { it.dayOfWeek })
        assertEquals(listOf("Lower A — Quad focus", "Upper A"), template.sessions.map { it.name })
        assertEquals(listOf("Back squat"), template.sessions.first().exercises.map { it.name })
    }

    @Test
    fun `a session heading with only a date still names its day`() {
        val parsed = parsePlan(
            """
            ## Sessions

            ### 2026-09-08
            | Exercise | Sets | Reps | Weight |
            | --- | --- | --- | --- |
            | Deadlift | 3 | 5 | 100 |
            """.trimIndent(),
        )

        assertTrue(parsed.names.isEmpty())
        assertEquals("Tuesday", parsed.asWeekTemplate("t1", "Imported plan")!!.sessions.single().name)
    }

    @Test
    fun `a document over two weeks becomes a plan that alternates`() {
        val parsed = parsePlan(
            """
            ## Sessions

            ### 2026-09-07 · First Monday
            | Exercise | Sets | Reps | Weight |
            | --- | --- | --- | --- |
            | Back squat | 5 | 5 | 120 |

            ### 2026-09-14 · Second Monday
            | Exercise | Sets | Reps | Weight |
            | --- | --- | --- | --- |
            | Front squat | 5 | 5 | 90 |
            """.trimIndent(),
        )

        val template = parsed.asWeekTemplate("t1", "Imported plan")!!
        assertEquals(2, template.cycleWeeks)
        assertEquals(monday, template.anchor)

        val projected = projectPlan(stored = emptyList(), rolling = template, today = monday, weeks = 4)
        assertEquals(
            listOf("First Monday", "Second Monday", "First Monday", "Second Monday"),
            projected.map { it.name },
        )
        assertEquals((0L..3L).map { monday.plusWeeks(it) }, projected.map { it.date })
    }

    @Test
    fun `a cycle counts its weeks from its anchor, even reading from before it`() {
        val cycle = WeekTemplate(
            id = "c1",
            name = "Two weeks",
            sessions = listOf(
                TemplateSession(DayOfWeek.WEDNESDAY, "Upper A", SessionKind.STRENGTH, exercises = listOf(squat)),
                TemplateSession(DayOfWeek.WEDNESDAY, "Lower B", SessionKind.STRENGTH, exercises = listOf(squat), week = 1),
            ),
            anchor = monday,
        )

        assertEquals("Upper A", cycle.materialise(monday) { "x$it" }.single().name)
        assertEquals("Lower B", cycle.materialise(monday.plusWeeks(1)) { "x$it" }.single().name)
        assertEquals("Lower B", cycle.materialise(monday.minusWeeks(1)) { "x$it" }.single().name)
        // The id keeps the session's place in the whole plan, so carrying a change works.
        assertEquals("x1", cycle.materialise(monday.plusWeeks(3)) { "x$it" }.single().id)
    }

    @Test
    fun `a change on a cycle's second week carries into that week only`() {
        val bench = buildExercise("Bench press", sets = 3, reps = 8, kg = 50f)
        val cycle = WeekTemplate(
            id = "c1",
            name = "Two weeks",
            sessions = listOf(
                TemplateSession(DayOfWeek.WEDNESDAY, "Upper A", SessionKind.STRENGTH, exercises = listOf(squat)),
                TemplateSession(DayOfWeek.WEDNESDAY, "Lower B", SessionKind.STRENGTH, exercises = listOf(squat), week = 1),
            ),
            anchor = monday,
        )
        // Written down since, so it carries a fresh id and is found by its weekday.
        val session = cycle.materialise(monday.plusWeeks(1)) { "fresh" }.single()
        val changed = cycle.carryForward(session, 0, squat, bench)!!

        assertEquals(listOf("Back squat"), changed.sessions[0].exercises.map { it.name })
        assertEquals(listOf("Bench press"), changed.sessions[1].exercises.map { it.name })
    }

    @Test
    fun `a document reads a combined sets by reps column`() {
        val parsed = parsePlan(
            """
            ## Sessions

            ### 2026-09-07 · Upper A
            | Exercise | Sets × reps | Rest | Start weight |
            | --- | --- | --- | --- |
            | Dumbbell flat press | 4 × 10 | 90 s | 55 kg |
            | Dumbbell single-arm row | 3 × 12 each arm | 60 s | 20 kg |
            """.trimIndent(),
        )

        val exercises = parsed.sessions.getValue(monday)
        assertEquals(listOf(4, 3), exercises.map { it.sets.size })
        assertEquals(listOf(10, 12), exercises.map { it.sets.first().reps })
        assertEquals(listOf("55", "20"), exercises.map { it.sets.first().kg })
        assertTrue(parsed.problems.isEmpty())
    }

    @Test
    fun `a document with no sessions is no plan at all`() {
        assertNull(parsePlan("## Sessions\n\nNothing planned.").asWeekTemplate("t1", "Imported plan"))
    }

    // ── The week already written down ───────────────────────────────────────

    @Test
    fun `a new plan re-shapes the week under way, not just the weeks ahead`() {
        // The week the app is looked at in is always written down, so without this
        // the home screen would keep showing the session the import replaced.
        val seeded = listOf(
            PlannedSession("seed-0", monday, "Old Monday", SessionKind.STRENGTH),
            PlannedSession("seed-1", monday.plusDays(2), "Old Wednesday", SessionKind.RUN),
        )

        val written = applyPlanToWrittenWeeks(seeded, plan, today = monday) { "new-$it" }

        assertEquals(listOf(monday, monday.plusDays(3)), written.map { it.date })
        assertEquals(listOf("Lower A", "Upper A"), written.map { it.name })
    }

    @Test
    fun `a banked session survives the plan being re-laid over its week`() {
        val banked = PlannedSession("s1", monday, "Old Monday", SessionKind.STRENGTH, done = true)

        val written = applyPlanToWrittenWeeks(listOf(banked), plan, today = monday) { "new-$it" }

        // Monday is spoken for by what was actually done; Thursday still lands.
        assertEquals(banked, written.first())
        assertEquals(listOf(monday, monday.plusDays(3)), written.map { it.date })
    }

    @Test
    fun `a leftover sample session marked done does not keep the plan off its day`() {
        // Old builds seeded a sample week with its days already ticked off.
        val seeded = PlannedSession("seed-0", monday, "Upper pull + carries", SessionKind.STRENGTH, done = true)

        val written = applyPlanToWrittenWeeks(listOf(seeded), plan, today = monday) { "new-$it" }

        assertEquals(listOf("Lower A", "Upper A"), written.map { it.name })
    }

    @Test
    fun `weeks behind you are left as they were written`() {
        val lastWeek = listOf(stored(monday.minusWeeks(1), id = "old"))

        assertEquals(lastWeek, applyPlanToWrittenWeeks(lastWeek, plan, today = monday) { "new-$it" })
    }

    @Test
    fun `a written-down week further ahead takes the plan too`() {
        val nextWeek = listOf(stored(monday.plusWeeks(1).plusDays(1), id = "ahead"))

        val written = applyPlanToWrittenWeeks(nextWeek, plan, today = monday) { "new-$it" }

        assertEquals(
            listOf(monday.plusWeeks(1), monday.plusWeeks(1).plusDays(3)),
            written.map { it.date },
        )
    }

    @Test
    fun `a week holding nothing of its own is left to the plan to print`() {
        assertEquals(emptyList<PlannedSession>(), applyPlanToWrittenWeeks(emptyList(), plan, monday) { "new-$it" })
    }

    // ── A session moved out of the week it was printed in ───────────────────

    /**
     * What older builds left behind: next Monday's printed session stored in this
     * week, and nothing of next week's written down.
     */
    private val movedEarly = listOf(
        stored(monday.plusDays(2), id = "mine"),
        plan.materialise(monday.plusWeeks(1)) { rollingId(monday.plusWeeks(1), it) }
            .first().copy(date = monday.plusDays(5)),
    )

    private fun assertNoneLostOrDoubled(before: List<PlannedSession>, after: List<PlannedSession>) {
        assertEquals(after.map { it.id }.distinct(), after.map { it.id })
        assertTrue(after.containsAll(before))
    }

    @Test
    fun `a session moved out of its week is not printed there again`() {
        val projected = projectPlan(movedEarly, plan, today = monday, weeks = 3)

        assertNoneLostOrDoubled(movedEarly, projected)
        // Next week keeps the session that was not moved, and the week after is whole.
        assertEquals(listOf("Upper A"), projected.filter { it.date.weekStart() == monday.plusWeeks(1) }.map { it.name })
        assertEquals(2, projected.count { it.date.weekStart() == monday.plusWeeks(2) })
    }

    @Test
    fun `writing down a week a session was moved out of does not double it`() {
        val written = writeDownWeek(movedEarly, plan, monday.plusWeeks(1))!!

        assertNoneLostOrDoubled(movedEarly, written)
        assertEquals(3, written.size)
    }

    @Test
    fun `settling a week a session was moved out of does not double it`() {
        val settled = settleWeeks(movedEarly, plan, from = monday, today = monday.plusWeeks(2))!!

        assertNoneLostOrDoubled(movedEarly, settled)
        assertEquals(3, settled.size)
    }

    /** What `PlanViewModel.save` does: write down what needs it, then put the session in by id. */
    private fun save(before: List<PlannedSession>, session: PlannedSession, rolling: WeekTemplate = plan) =
        (writeDownForSave(before, rolling, session) ?: before).filterNot { it.id == session.id } + session

    @Test
    fun `moving a printed session writes down both the week it leaves and the one it joins`() {
        val nextWeek = monday.plusWeeks(1)
        val printed = projectPlan(emptyList(), plan, today = monday, weeks = 2).first { it.date == nextWeek }
        val moved = printed.copy(date = monday.plusDays(5))

        val saved = save(emptyList(), moved)

        assertEquals(listOf(monday, monday.plusDays(3), monday.plusDays(5), nextWeek.plusDays(3)), saved.map { it.date }.sorted())
        assertNoneLostOrDoubled(listOf(moved), projectPlan(saved, plan, today = monday))
        assertNull(settleWeeks(saved, plan, from = monday, today = monday.plusWeeks(2)))
    }

    @Test
    fun `a session put off to a later week leaves the week it was printed in`() {
        val printed = projectPlan(emptyList(), plan, today = monday, weeks = 1).first()
        val moved = printed.copy(date = monday.plusWeeks(1).plusDays(1))

        val saved = save(emptyList(), moved)

        assertNoneLostOrDoubled(listOf(moved), saved)
        assertEquals(listOf(monday.plusDays(3)), saved.map { it.date }.filter { it < monday.plusWeeks(1) })
    }

    @Test
    fun `moving the only session a week prints leaves nothing there to print`() {
        val single = plan.copy(sessions = plan.sessions.take(1))
        val nextWeek = monday.plusWeeks(1)
        val moved = projectPlan(emptyList(), single, today = monday, weeks = 2).last().copy(date = monday.plusDays(5))

        val saved = save(emptyList(), moved, single)

        assertNull(writeDownWeek(saved, single, nextWeek))
        assertNull(settleWeeks(saved, single, from = monday, today = monday.plusWeeks(2)))
        assertTrue(projectPlan(saved, single, today = monday).none { it.date.weekStart() == nextWeek })
    }

    @Test
    fun `editing a moved session again does not bring its old week back`() {
        // Moved out of last week into this one, and the rest of last week deleted since.
        val moved = plan.materialise(monday.minusWeeks(1)) { rollingId(monday.minusWeeks(1), it) }
            .first().copy(date = monday)

        assertNull(writeDownForSave(listOf(moved), plan, moved.copy(name = "Renamed")))
    }

    @Test
    fun `a plan already holding a moved session can be edited without losing anything`() {
        val left = projectPlan(movedEarly, plan, today = monday, weeks = 2).last()

        val saved = save(movedEarly, left.copy(name = "Renamed"))

        assertNoneLostOrDoubled(movedEarly, saved)
        assertEquals(3, saved.size)
    }

    // ── Carrying a change made on the day into the plan ──────────────────────

    private val heavier = squat.copy(sets = squat.sets.map { it.copy(kg = "125") })

    @Test
    fun `a load raised on the day carries into every week the plan prints after`() {
        val thursday = projectPlan(emptyList(), plan, today = monday, weeks = 1)[1]

        val carried = plan.carryForward(thursday, 0, squat, heavier)!!

        assertEquals(listOf(heavier), carried.sessions[1].exercises)
        // Only the session changed moves; Monday still reads the old load.
        assertEquals(listOf(squat), carried.sessions[0].exercises)
        val nextThursday = projectPlan(emptyList(), carried, today = monday.plusWeeks(1), weeks = 1)[1]
        assertEquals("125", nextThursday.exercises.single().sets.first().kg)
    }

    @Test
    fun `a session written down under a fresh id is found by its weekday`() {
        val written = PlannedSession("uuid", monday, "Lower A", SessionKind.STRENGTH, exercises = listOf(squat))

        val carried = plan.carryForward(written, 0, squat, heavier)!!

        assertEquals(listOf(heavier), carried.sessions[0].exercises)
    }

    @Test
    fun `the exercise is found by name when the day's order has moved`() {
        val press = buildExercise("Bench press", sets = 3, reps = 8, kg = 80f)
        val twoLifts = plan.copy(
            sessions = listOf(plan.sessions[0].copy(exercises = listOf(press, squat))),
        )
        val session = twoLifts.materialise(monday) { rollingId(monday, it) }.single()

        // Squat sits first on the board today, second in the plan.
        val carried = twoLifts.carryForward(session, 0, squat, heavier)!!

        assertEquals(listOf(press, heavier), carried.sessions[0].exercises)
    }

    @Test
    fun `nothing to carry when the plan has no such day, lift or change`() {
        val monday0 = projectPlan(emptyList(), plan, today = monday, weeks = 1)[0]
        val wednesday = PlannedSession("x", monday.plusDays(2), "Extra", SessionKind.STRENGTH)
        val deadlift = buildExercise("Deadlift", sets = 3, reps = 5, kg = 180f)

        assertNull(plan.carryForward(wednesday, 0, squat, heavier))
        assertNull(plan.carryForward(monday0, 0, deadlift, deadlift.copy(target = "3 × 5 · 185 kg")))
        assertNull(plan.carryForward(monday0, 0, squat, squat))
    }
}
