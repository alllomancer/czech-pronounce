package cz.pronounce

/**
 * Explains, in plain words, how what was heard differs from the target,
 * sound by sound: "ř came out as a plain r", "á was too short".
 *
 * Works on Czech spelling, which is close to phonetic: one letter is one sound,
 * except "ch", which is treated as a single sound here.
 */
object SoundDiff {
    private val LONG_TO_SHORT = mapOf(
        "á" to "a", "é" to "e", "í" to "i", "ý" to "y", "ó" to "o", "ú" to "u", "ů" to "u",
    )
    private val HACEK_TO_PLAIN = mapOf(
        "ř" to "r", "š" to "s", "č" to "c", "ž" to "z", "ď" to "d", "ť" to "t", "ň" to "n", "ě" to "e",
    )
    /** Spelled differently, sound the same: a recognizer spelling choice, not your mistake. */
    private val SAME_SOUND = setOf(setOf("i", "y"), setOf("í", "ý"), setOf("ú", "ů"))

    private sealed interface Op
    private data class Sub(val want: String, val got: String) : Op
    private data class Missing(val want: String) : Op
    private data class Extra(val got: String) : Op

    fun tokens(s: String): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            if (s.startsWith("ch", i)) { out += "ch"; i += 2 } else { out += s[i].toString(); i++ }
        }
        return out
    }

    /** Up to [max] notes on what changed. Empty if the two match or are too different to compare. */
    fun explain(target: String, heard: String, max: Int = 3): List<String> {
        if (target == heard) return emptyList()
        // Too different overall and letter-by-letter notes are noise ("z sounded like a").
        // Compare without accents, so kůň → kun still counts as close.
        val sameShape = Scoring.similarity(Scoring.stripDiacritics(target), Scoring.stripDiacritics(heard))
        if (sameShape < 0.5) return emptyList()
        return align(tokens(target), tokens(heard))
            .mapNotNull(::describe)
            .distinct()
            .take(max)
    }

    private fun align(a: List<String>, b: List<String>): List<Op> {
        val d = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in 0..a.size) d[i][0] = i
        for (j in 0..b.size) d[0][j] = j
        for (i in 1..a.size) for (j in 1..b.size) {
            d[i][j] = minOf(
                d[i - 1][j] + 1,
                d[i][j - 1] + 1,
                d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1,
            )
        }
        val ops = ArrayDeque<Op>()
        var i = a.size
        var j = b.size
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && d[i][j] == d[i - 1][j - 1] + (if (a[i - 1] == b[j - 1]) 0 else 1)) {
                if (a[i - 1] != b[j - 1]) ops.addFirst(Sub(a[i - 1], b[j - 1]))
                i--; j--
            } else if (i > 0 && d[i][j] == d[i - 1][j] + 1) {
                ops.addFirst(Missing(a[i - 1])); i--
            } else {
                ops.addFirst(Extra(b[j - 1])); j--
            }
        }
        return ops
    }

    private fun describe(op: Op): String? = when (op) {
        is Missing -> if (op.want == " ") null else "“${op.want}” was missing"
        is Extra -> if (op.got == " ") null else "there was an extra “${op.got}”"
        is Sub -> substitution(op.want, op.got)
    }

    private fun substitution(want: String, got: String): String? {
        if (want == " " || got == " ") return null
        if (setOf(want, got) in SAME_SOUND) return null
        return when {
            LONG_TO_SHORT[want] == got -> "“$want” was too short: it sounded like “$got”. Hold it about twice as long."
            LONG_TO_SHORT[got] == want -> "“$want” was held too long: it sounded like “$got”"
            want == "ř" && got == "r" -> "“ř” came out as a plain “r”: press the tongue tip harder so it buzzes"
            want == "ř" && (got == "ž" || got == "š") -> "“ř” sounded like “$got”: keep the trill of the tongue tip in it"
            want == "ě" && got == "e" -> "“ě” wasn't soft: it sounded like a plain “e”"
            want in setOf("ď", "ť", "ň") && HACEK_TO_PLAIN[want] == got ->
                "“$want” wasn't soft: it sounded like “$got”. Lift the middle of the tongue to the palate."
            want in setOf("š", "č", "ž") && HACEK_TO_PLAIN[want] == got ->
                "“$want” sounded like “$got”: round the lips and pull the tongue back for the hushing sound"
            HACEK_TO_PLAIN[got] == want -> "“$want” sounded like “$got”"
            want == "ch" && got == "h" -> "“ch” came out as “h”: make it rougher, like Scottish “loch”"
            want == "ch" && got == "k" -> "“ch” came out as “k”: don't close the throat, keep the air flowing"
            want == "h" && got == "ch" -> "“h” came out as “ch”: Czech h is softer and voiced, like in “aha”"
            else -> "“$want” sounded like “$got”"
        }
    }
}
