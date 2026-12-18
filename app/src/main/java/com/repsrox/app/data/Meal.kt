package com.repsrox.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/** The four parts every day of eating is split into, in the order they come round. */
enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
}

/**
 * The slot a meal's name puts it in. Whatever is none of the three main meals is
 * a snack — as is a "pre-lunch snack", which names a meal only to say when.
 */
fun mealSlotOf(name: String): MealSlot {
    val text = name.lowercase()
    return when {
        "snack" in text -> MealSlot.SNACK
        "breakfast" in text || "brunch" in text -> MealSlot.BREAKFAST
        "lunch" in text -> MealSlot.LUNCH
        "dinner" in text || "supper" in text -> MealSlot.DINNER
        else -> MealSlot.SNACK
    }
}

/**
 * One thing eaten, or planned to be. A meal hangs off a date rather than off a
 * session, so the fuel screen reads a day at a time and the plan document can
 * write meals out under the same dates its sessions use.
 */
data class Meal(
    val id: String,
    val date: LocalDate,
    /** The slot's label for a meal added here; an imported one can carry a name of its own. */
    val name: String,
    /** What is actually on the plate — "Oats, whey, banana". */
    val detail: String = "",
    val kcal: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    /** Whether it has been eaten. Planning a meal never checks it off. */
    val logged: Boolean = false,
) {
    val slot: MealSlot get() = mealSlotOf(name)

    /** The name, when it says something the slot's heading does not already. */
    private val ownName: String? get() = name.takeUnless { it.equals(slot.label, ignoreCase = true) }

    /** The first line of a meal row: the food itself, since the heading above says which meal. */
    fun title(): String = ownName ?: detail.ifBlank { name }

    /** The second line: what a named meal holds, and its macros. Blank when there is neither. */
    fun meta(): String = listOfNotNull(detail.takeIf { ownName != null }, macroLine())
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    /** The food as one line to edit, so a meal with a name of its own keeps it. */
    fun food(): String = listOfNotNull(ownName, detail).filter { it.isNotBlank() }.joinToString(" · ")

    /** "40 g protein · 70 g carbs", dropping whichever figure was left at zero. */
    fun macroLine(): String = listOfNotNull(
        proteinG.takeIf { it > 0 }?.let { "$it g protein" },
        carbsG.takeIf { it > 0 }?.let { "$it g carbs" },
    ).joinToString(" · ")

    /** The kcal column: a dash rather than a zero, since nothing is not none. */
    fun kcalLabel(): String = if (kcal > 0) formatKcal(kcal) else "—"
}

/** The ranges a meal is held to; outside them the entry is a slip, not a meal. */
val KCAL_RANGE = 0..5_000
val MACRO_RANGE_G = 0..500
const val MEAL_NAME_MAX_CHARS = 40

/** Room for a full name folded in ahead of the food — see [Meal.food]. */
const val MEAL_DETAIL_MAX_CHARS = 110

/**
 * The day's targets. These are only where an install starts: the athlete sets
 * their own on the fuel screen, kept as [FuelTargets]. Calories are the only one training moves — the design's
 * 2,540 is a training day's figure, which is the base plus the bonus.
 */
const val BASE_TARGET_KCAL = 2_220
val TARGET_KCAL_RANGE = 1_000..6_000
const val TRAINING_KCAL = 320
const val TARGET_PROTEIN_G = 165
const val TARGET_CARBS_G = 290

/** Wider than a meal's own range: a whole day's carbs can run well past 500 g. */
val TARGET_MACRO_RANGE_G = 10..1_000

/** What the athlete is aiming at. [baseKcal] is a rest day's, before any bonus. */
data class FuelTargets(
    val baseKcal: Int = BASE_TARGET_KCAL,
    val proteinG: Int = TARGET_PROTEIN_G,
    val carbsG: Int = TARGET_CARBS_G,
)

/** What a day is aiming at: the [base], plus the bonus a day that trains earns. */
fun targetKcal(training: Boolean, base: Int = BASE_TARGET_KCAL): Int =
    base + if (training) TRAINING_KCAL else 0

/** One macro's row on the fuel screen: what's banked against what's aimed at. */
data class Macro(val label: String, val value: String, val percent: Int, val accented: Boolean)

/**
 * What a day's eating adds up to. Only logged meals count towards the macros —
 * a meal still on the plan is intent, not intake — while [plannedKcal] carries
 * the whole day so you can see what is still to come.
 */
data class FuelSummary(
    val targetKcal: Int,
    val targetProteinG: Int,
    val targetCarbsG: Int,
    val loggedKcal: Int,
    val loggedProteinG: Int,
    val loggedCarbsG: Int,
    val plannedKcal: Int,
    val logged: Int,
    val meals: Int,
) {
    val macros: List<Macro> get() = listOf(
        macro("Calories", loggedKcal, targetKcal, "", accented = false),
        macro("Protein", loggedProteinG, targetProteinG, " g", accented = true),
        macro("Carbs", loggedCarbsG, targetCarbsG, " g", accented = false),
    )

    /** "2 of 4 checked in · 1,400 kcal still planned", or what's left of that. */
    fun meta(): String {
        if (meals == 0) return "Nothing planned"
        val remaining = plannedKcal - loggedKcal
        return listOfNotNull(
            "$logged of $meals checked in",
            remaining.takeIf { it > 0 }?.let { "${formatKcal(it)} kcal still planned" },
        ).joinToString(" · ")
    }
}

/** Reduces a single day's meals to the figures the fuel screen shows. */
fun summariseFuel(
    meals: List<Meal>,
    training: Boolean = false,
    targets: FuelTargets = FuelTargets(),
): FuelSummary {
    val logged = meals.filter { it.logged }
    return FuelSummary(
        targetKcal = targetKcal(training, targets.baseKcal),
        targetProteinG = targets.proteinG,
        targetCarbsG = targets.carbsG,
        loggedKcal = logged.sumOf { it.kcal },
        loggedProteinG = logged.sumOf { it.proteinG },
        loggedCarbsG = logged.sumOf { it.carbsG },
        plannedKcal = meals.sumOf { it.kcal },
        logged = logged.size,
        meals = meals.size,
    )
}

private fun macro(label: String, banked: Int, target: Int, unit: String, accented: Boolean) = Macro(
    label = label,
    value = "${formatKcal(banked)} / ${formatKcal(target)}$unit",
    percent = if (target <= 0) 0 else (banked * 100f / target).roundToInt(),
    accented = accented,
)

/** Thousands are grouped, the way a calorie figure is read: "2,540". */
fun formatKcal(value: Int): String = String.format(Locale.US, "%,d", value)

// ── The rolling meal week ───────────────────────────────────────────────────

/**
 * Eating repeats the way training does: an imported document's meal days are read
 * as days of the week and printed onto every day from today on that holds nothing
 * of its own. Printed days are not written to disk, so a new document changes every
 * day ahead at once.
 *
 * Meals roll a day at a time rather than a week at a time — checking breakfast in
 * on Monday should not freeze what Thursday is going to be. The first change to a
 * printed day writes that day down (see [MealRepository]), and it is its own
 * business from then on, even if every meal on it is later deleted.
 */
const val ROLLING_MEAL_PREFIX = "rolling-meal"

/** The id a meal printed from the rolling week carries — the day it fell on, and where in it. */
fun rollingMealId(date: LocalDate, index: Int): String = "$ROLLING_MEAL_PREFIX-$date-$index"

/** The day a printed meal belongs to, or null for a meal that was entered by hand. */
fun rollingMealDay(id: String): LocalDate? {
    if (!id.startsWith("$ROLLING_MEAL_PREFIX-")) return null
    val date = id.removePrefix("$ROLLING_MEAL_PREFIX-").substringBeforeLast("-")
    return runCatching { LocalDate.parse(date) }.getOrNull()
}

/**
 * A document's meal days as a week worth repeating, or a cycle of up to
 * [MAX_CYCLE_WEEKS] of them. The meals keep the dates they were written against,
 * which say both which weekday and which week of the cycle they belong to — see
 * [printMealDay]. Weeks past the longest cycle are left out, as they are for sessions.
 */
fun mealWeek(days: Map<LocalDate, List<Meal>>): List<Meal> {
    val end = days.keys.minOrNull()?.weekStart()?.plusWeeks(MAX_CYCLE_WEEKS.toLong()) ?: return emptyList()
    return days.toSortedMap().entries
        .filter { it.key.isBefore(end) }
        .flatMap { (date, meals) -> meals.map { it.copy(date = date, logged = false) } }
}

/**
 * What [rolling] puts on [date]: that weekday's meals from the week of the cycle
 * [date] falls in, none of them eaten yet. The cycle counts from the week of the
 * earliest meal. A weekday its own week leaves out takes the earliest week that has
 * one, so a single week of days written across a Monday still fills every week.
 */
fun printMealDay(rolling: List<Meal>, date: LocalDate): List<Meal> {
    val sameWeekday = rolling.filter { it.date.dayOfWeek == date.dayOfWeek }
    if (sameWeekday.isEmpty()) return emptyList()
    val anchor = rolling.minOf { it.date }.weekStart()
    val cycle = ChronoUnit.WEEKS.between(anchor, rolling.maxOf { it.date }.weekStart()) + 1
    val week = Math.floorMod(ChronoUnit.WEEKS.between(anchor, date.weekStart()), cycle)
    val named = anchor.plusWeeks(week).plusDays(date.dayOfWeek.value - 1L)
    val source = if (sameWeekday.any { it.date == named }) named else sameWeekday.minOf { it.date }
    return sameWeekday.filter { it.date == source }
        .mapIndexed { index, meal -> meal.copy(id = rollingMealId(date, index), date = date, logged = false) }
}

/**
 * The meals as the app reads them: what is stored, plus [rolling] printed onto
 * every day from [today] on that holds nothing of its own and was never
 * [written] down. Days behind you are left as they were — a plan says what you
 * will eat, and cannot say what you ate.
 */
fun projectMeals(
    stored: List<Meal>,
    rolling: List<Meal>,
    written: Set<LocalDate>,
    today: LocalDate,
    weeks: Int = ROLLING_HORIZON_WEEKS,
): List<Meal> {
    if (rolling.isEmpty()) return stored
    val spokenFor = stored.mapTo(written.toMutableSet()) { it.date }
    val printed = generateSequence(today) { it.plusDays(1) }
        .takeWhile { it.isBefore(today.weekStart().plusWeeks(weeks.toLong())) }
        .filterNot { it in spokenFor }
        .flatMap { printMealDay(rolling, it) }
    return (stored + printed).sortedBy { it.date }
}

/**
 * [date] written down as the rolling week currently prints it, or null when there
 * is nothing to write: the day is behind you, already holds meals of its own, was
 * written down before, or the week has nothing for it.
 */
fun writeDownMealDay(
    stored: List<Meal>,
    rolling: List<Meal>,
    written: Set<LocalDate>,
    date: LocalDate,
    today: LocalDate,
): List<Meal>? {
    if (date.isBefore(today) || date in written || stored.any { it.date == date }) return null
    val printed = printMealDay(rolling, date).ifEmpty { return null }
    return (stored + printed).sortedBy { it.date }
}

/**
 * The days from [from] up to, but not including, [today], written down as the
 * rolling week printed them — or null when there is nothing to write.
 *
 * A printed day is worked out at read time and never stored, so the morning after
 * it stops being printed there is nothing left of it: a day you planned and never
 * touched would simply be gone. Settling it as it passes keeps the plan you ate
 * off, unchecked, since nothing was ever checked in on it.
 *
 * Days holding meals of their own, and days written down and then emptied, are
 * already their own business and are left alone.
 */
fun settleMealDays(
    stored: List<Meal>,
    rolling: List<Meal>,
    written: Set<LocalDate>,
    from: LocalDate,
    today: LocalDate,
): List<Meal>? {
    if (rolling.isEmpty() || !from.isBefore(today)) return null
    val spokenFor = stored.mapTo(written.toMutableSet()) { it.date }
    val printed = generateSequence(from) { it.plusDays(1) }
        .takeWhile { it.isBefore(today) }
        .filterNot { it in spokenFor }
        .flatMap { printMealDay(rolling, it) }
        .toList()
    if (printed.isEmpty()) return null
    return (stored + printed).sortedBy { it.date }
}

/**
 * The days an imported document lands on: the dates it names, plus its weekday's
 * meals on every day from [today] on that was already written down — those days
 * no longer print from the plan, and a new plan that changed every day but the
 * ones you had touched would read as not having landed. A day the document names
 * outright is never overwritten by a weekday's copy.
 */
fun importMealDays(
    days: Map<LocalDate, List<Meal>>,
    stored: List<Meal>,
    written: Set<LocalDate>,
    today: LocalDate,
): Map<LocalDate, List<Meal>> {
    val rolling = mealWeek(days)
    val carried = stored.mapTo(written.toMutableSet()) { it.date }
        .filter { !it.isBefore(today) && it !in days.keys }
        .mapNotNull { date -> printMealDay(rolling, date).takeIf { it.isNotEmpty() }?.let { date to it } }
    return days + carried
}

/**
 * Lays imported days over [current]. A date the document carries replaces that
 * date's meals outright; every other date is left alone, so importing one day
 * never disturbs the rest of the week.
 *
 * Check-ins survive a re-import: a meal coming back under a name already
 * checked off that day comes back checked off, since a document describes what
 * you plan to eat and says nothing about what you have eaten. Where the day holds
 * several under one name — two snacks — the food has to match as well, so eating
 * one never checks off the other.
 */
fun applyMealDays(current: List<Meal>, days: Map<LocalDate, List<Meal>>): List<Meal> {
    if (days.isEmpty()) return current
    val before = current.groupBy { it.date }

    val replaced = days.entries.flatMap { (date, meals) ->
        meals.map { meal ->
            val held = before[date].orEmpty().filter { it.name.equals(meal.name, ignoreCase = true) }
            val alone = held.size <= 1 && meals.count { it.name.equals(meal.name, ignoreCase = true) } == 1
            meal.copy(
                date = date,
                logged = held.any { it.logged && (alone || it.detail.equals(meal.detail, ignoreCase = true)) },
            )
        }
    }
    return (current.filterNot { it.date in days.keys } + replaced).sortedBy { it.date }
}
