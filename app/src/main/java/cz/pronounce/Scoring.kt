package cz.pronounce

import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class Verdict { PERFECT, GOOD, CLOSE, MISS }

data class Assessment(
    val score: Int,
    val verdict: Verdict,
    /** What the recognizer heard (best guess), or null if nothing. */
    val heard: String?,
    val message: String,
    /** Indices into the lowercased target that didn't match what was heard. */
    val wrongLetters: Set<Int> = emptySet(),
    /** Plain-language notes on which sounds differed ("ř came out as a plain r"). */
    val soundNotes: List<String> = emptyList(),
    /** The recognizer's other guesses, for a fuller picture of how it sounded. */
    val alternatives: List<String> = emptyList(),
)

/**
 * Turns speech-recognizer output into a pronunciation score.
 *
 * The recognizer returns up to N guesses of what was said, best first. The idea:
 * if a native-trained Czech recognizer's first guess is your word, you were
 * intelligible. If the word only shows up as a lower guess, you were close.
 * Otherwise we compare letters to show roughly where it went wrong.
 */
object Scoring {
    private val CZ = Locale("cs", "CZ")

    fun normalize(s: String): String =
        s.lowercase(CZ)
            .replace(Regex("[^\\p{L}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    /**
     * Maps positions in [normalize]d text back to positions in the original [display] text,
     * which may have capitals, commas and question marks. Works for normally spaced text.
     */
    fun toDisplayIndices(display: String, normalizedIndices: Set<Int>): Set<Int> {
        if (normalizedIndices.isEmpty()) return emptySet()
        val out = mutableSetOf<Int>()
        var n = 0
        display.trim().let { trimmed ->
            val offset = display.indexOf(trimmed)
            trimmed.forEachIndexed { i, c ->
                if (c.isLetter() || c.isWhitespace()) {
                    if (n in normalizedIndices && c.isLetter()) out += i + offset
                    n++
                }
            }
        }
        return out
    }

    fun stripDiacritics(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(
                    dp[j] + 1,
                    dp[j - 1] + 1,
                    prev + if (a[i - 1] == b[j - 1]) 0 else 1,
                )
                prev = tmp
            }
        }
        return dp[b.length]
    }

    fun similarity(a: String, b: String): Double {
        val len = max(a.length, b.length)
        return if (len == 0) 1.0 else 1.0 - levenshtein(a, b).toDouble() / len
    }

    /** Positions in [target] that were substituted or dropped when aligned with [heard]. */
    fun wrongLetters(target: String, heard: String): Set<Int> {
        val n = target.length
        val m = heard.length
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i
        for (j in 0..m) d[0][j] = j
        for (i in 1..n) for (j in 1..m) {
            d[i][j] = minOf(
                d[i - 1][j] + 1,
                d[i][j - 1] + 1,
                d[i - 1][j - 1] + if (target[i - 1] == heard[j - 1]) 0 else 1,
            )
        }
        val wrong = mutableSetOf<Int>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && d[i][j] == d[i - 1][j - 1] + (if (target[i - 1] == heard[j - 1]) 0 else 1) -> {
                    if (target[i - 1] != heard[j - 1]) wrong += i - 1
                    i--; j--
                }
                i > 0 && d[i][j] == d[i - 1][j] + 1 -> { wrong += i - 1; i-- }
                else -> j-- // extra sound inserted; nothing to mark in the target
            }
        }
        return wrong.filterTo(mutableSetOf()) { target[it] != ' ' }
    }

    /**
     * @param contrast for minimal pairs, the other word of the pair. Hearing it
     *   means the one contrasting sound slipped, which is worth saying plainly.
     */
    fun assess(
        target: String,
        hypotheses: List<String>,
        confidences: FloatArray?,
        contrast: Word? = null,
    ): Assessment {
        val t = normalize(target)
        val hyps = hypotheses.map(::normalize).filter { it.isNotEmpty() }.distinct()
        if (hyps.isEmpty()) {
            return Assessment(
                0, Verdict.MISS, null,
                "Couldn't make out a Czech word, so it probably sounded quite different. Tap Listen slowly, then try again.",
                t.indices.toSet(),
            )
        }

        val idx = hyps.indexOf(t)
        if (idx == 0) {
            val conf = confidences?.getOrNull(0)?.takeIf { it > 0f }
            val score = conf?.let { (80 + 20 * it).roundToInt() } ?: 95
            return Assessment(score.coerceAtMost(100), Verdict.PERFECT, hyps[0], "Výborně! Understood straight away.")
        }

        // From here on, explain what the word sounded like.
        fun heardAs(h: String, score: Int, verdict: Verdict, message: String) = Assessment(
            score, verdict, h, message,
            wrongLetters = wrongLetters(t, h),
            soundNotes = SoundDiff.explain(t, h),
            alternatives = hyps.filter { it != h && it != t }.take(3),
        )

        if (contrast != null && hyps[0] == normalize(contrast.cz)) {
            return heardAs(
                hyps[0], if (idx > 0) 40 else 20, Verdict.MISS,
                "That's the other word of the pair: ${contrast.cz} (${contrast.en}).",
            )
        }

        if (idx > 0) {
            return heardAs(
                hyps[0], (75 - 5 * (idx - 1)).coerceAtLeast(60), Verdict.GOOD,
                "Understood, but only as a second guess.",
            )
        }

        val bare = stripDiacritics(t)
        hyps.firstOrNull { stripDiacritics(it) == bare }?.let { h ->
            return heardAs(h, 55, Verdict.CLOSE, "Almost: the letters are right but the marks (háček, čárka) didn't come through.")
        }

        val best = hyps.maxBy { similarity(it, t) }
        val sim = similarity(best, t)
        // In a phrase, one slipped word shouldn't sink the whole attempt.
        val multiWord = t.contains(' ')
        val score = (sim * if (multiWord) 85 else 50).roundToInt()
        return heardAs(
            best, score,
            if (sim >= 0.6) Verdict.CLOSE else Verdict.MISS,
            if (sim >= 0.6) "Close." else "That sounded like a different word.",
        )
    }
}
