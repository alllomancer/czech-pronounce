package cz.pronounce

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

/** How many exercises you did on one day, and what the goal was that day. */
data class DayEntry(val count: Int, val goal: Int) {
    val met: Boolean get() = count >= goal
}

enum class DayStatus {
    /** Goal reached. */
    MET,
    /** A past day where the goal wasn't reached (including days the app wasn't opened). */
    MISSED,
    /** Today, goal not reached yet. */
    TODAY,
    /** Before you started tracking, or in the future. */
    NONE,
}

/**
 * Daily practice history. Pure logic, so it can be tested without a phone:
 * [DailyLog] stores it in SharedPreferences.
 */
data class History(
    val entries: Map<LocalDate, DayEntry>,
    val goal: Int,
    /** First day of tracking. Days before it are not counted as missed. */
    val start: LocalDate,
) {
    fun entry(day: LocalDate): DayEntry = entries[day] ?: DayEntry(0, goal)

    fun status(day: LocalDate, today: LocalDate): DayStatus = when {
        day.isAfter(today) || day.isBefore(start) -> DayStatus.NONE
        entry(day).met -> DayStatus.MET
        day == today -> DayStatus.TODAY
        else -> DayStatus.MISSED
    }

    /** Days in a row with the goal met, ending today (or yesterday, if today isn't done yet). */
    fun streak(today: LocalDate): Int {
        var day = if (entry(today).met) today else today.minusDays(1)
        var n = 0
        while (!day.isBefore(start) && entry(day).met) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    fun bestStreak(today: LocalDate): Int {
        var best = 0
        var run = 0
        var day = start
        while (!day.isAfter(today)) {
            if (entry(day).met) { run++; best = maxOf(best, run) } else run = 0
            day = day.plusDays(1)
        }
        return best
    }

    /** Goal met / days counted, in the given month up to today. */
    fun monthTally(year: Int, month: Int, today: LocalDate): Pair<Int, Int> {
        var met = 0
        var counted = 0
        var day = LocalDate.of(year, month, 1)
        while (day.monthValue == month) {
            when (status(day, today)) {
                DayStatus.MET -> { met++; counted++ }
                DayStatus.MISSED -> counted++
                else -> {}
            }
            day = day.plusDays(1)
        }
        return met to counted
    }
}

/** Saves the daily history on the phone, apart from word scores, so resetting scores keeps it. */
class DailyLog(context: Context, private val clock: () -> LocalDate = { LocalDate.now() }) {
    private val prefs = context.getSharedPreferences("daily", Context.MODE_PRIVATE)

    /** Bumped on every change, so Compose screens that read it refresh. */
    var version by mutableIntStateOf(0)
        private set

    init {
        if (!prefs.contains(KEY_START)) prefs.edit().putString(KEY_START, clock().toString()).apply()
    }

    val goal: Int get() = prefs.getInt(KEY_GOAL, DEFAULT_GOAL)

    fun today(): LocalDate = clock()

    /** One more exercise done today. */
    fun record() {
        val day = clock()
        val old = load().entry(day)
        save(day, DayEntry(old.count + 1, goal))
        version++
    }

    /** Changes the goal from today on. Past days keep the goal they had. */
    fun setGoal(value: Int) {
        val g = value.coerceIn(MIN_GOAL, MAX_GOAL)
        val day = clock()
        prefs.edit().putInt(KEY_GOAL, g).apply()
        save(day, DayEntry(load().entry(day).count, g))
        version++
    }

    fun load(): History {
        val goal = goal
        val entries = prefs.all.mapNotNull { (k, v) ->
            if (!k.startsWith(PREFIX) || v !is String) return@mapNotNull null
            val day = runCatching { LocalDate.parse(k.removePrefix(PREFIX)) }.getOrNull() ?: return@mapNotNull null
            val p = v.split(',').mapNotNull { it.toIntOrNull() }
            if (p.size == 2) day to DayEntry(p[0], p[1]) else null
        }.toMap()
        val start = prefs.getString(KEY_START, null)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: clock()
        val first = entries.keys.minByOrNull { it.toEpochDay() }
        return History(entries, goal, if (first != null && first.isBefore(start)) first else start)
    }

    private fun save(day: LocalDate, e: DayEntry) {
        prefs.edit().putString(PREFIX + day, "${e.count},${e.goal}").apply()
    }

    companion object {
        private const val PREFIX = "d:"
        private const val KEY_GOAL = "goal"
        private const val KEY_START = "start"
        const val DEFAULT_GOAL = 20
        const val MIN_GOAL = 5
        const val MAX_GOAL = 200
        const val GOAL_STEP = 5
    }
}
