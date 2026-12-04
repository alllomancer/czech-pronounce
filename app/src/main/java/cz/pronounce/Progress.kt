package cz.pronounce

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

data class Stat(val attempts: Int, val total: Int, val last: Int, val best: Int) {
    val avg: Int get() = if (attempts == 0) 0 else total / attempts
}

/** Per-item scores, saved on the phone so the app remembers what you struggle with. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** Bumped on every change, so Compose screens that read it refresh. */
    var version by mutableIntStateOf(0)
        private set

    fun get(word: Word): Stat? = prefs.getString(word.key, null)?.let(::decode)

    fun record(word: Word, score: Int) {
        val old = get(word) ?: Stat(0, 0, 0, 0)
        val new = Stat(old.attempts + 1, old.total + score, score, maxOf(old.best, score))
        prefs.edit().putString(word.key, "${new.attempts},${new.total},${new.last},${new.best}").apply()
        version++
    }

    fun reset() {
        prefs.edit().clear().apply()
        version++
    }

    /**
     * Picks the next item, favouring ones you haven't tried and ones you score low on,
     * so practice time goes where it's needed. Never repeats [current] if there's a choice.
     */
    fun pick(pool: List<Word>, current: Word?, random: Random = Random): Word {
        val candidates = pool.filter { it != current }.ifEmpty { pool }
        val weights = candidates.map { w -> weight(get(w)) }
        var r = random.nextDouble() * weights.sum()
        candidates.forEachIndexed { i, w ->
            r -= weights[i]
            if (r <= 0) return w
        }
        return candidates.last()
    }

    private fun decode(s: String): Stat? {
        val p = s.split(',').mapNotNull { it.toIntOrNull() }
        return if (p.size == 4) Stat(p[0], p[1], p[2], p[3]) else null
    }

    companion object {
        fun weight(stat: Stat?): Double = when {
            stat == null -> 3.0 // new
            else -> 0.4 + (100 - stat.avg) / 100.0 * 3 + (if (stat.last < 70) 1.5 else 0.0)
        }
    }
}
