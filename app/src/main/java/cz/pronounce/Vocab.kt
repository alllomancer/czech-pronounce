package cz.pronounce

/**
 * What a vocabulary drill needs beyond the word itself.
 *
 * @param meanings English answers that count as knowing the word (first one is shown).
 * @param forms Czech forms that count as "using the word" in a sentence. Czech changes
 *   word endings (voda → vodu, pes → psa), so each word lists its common forms.
 *   A leading "ne" (negation: vím → nevím) is accepted automatically.
 */
data class VocabInfo(
    val meanings: List<String>,
    val forms: List<String>,
    val example: String,
    val exampleEn: String,
)

private const val THINGS = "Things & people"
private const val ACTIONS = "Actions"
private const val DESCRIBING = "Describing words"
private const val TIME = "Time words"

private fun vocab(
    cz: String,
    meanings: List<String>,
    focus: Focus,
    topic: String,
    forms: List<String>,
    example: String,
    exampleEn: String,
) = Word(
    cz = cz,
    en = meanings.first(),
    focus = focus,
    level = Level.VOCAB,
    topic = topic,
    vocab = VocabInfo(meanings, (listOf(cz) + forms).distinct(), example, exampleEn),
)

val VOCABULARY: List<Word> = listOf(
    // Things & people
    vocab("voda", listOf("water"), Focus.STRESS, THINGS,
        listOf("vody", "vodě", "vodu", "vodou"),
        "Můžu dostat sklenici vody?", "Can I have a glass of water?"),
    vocab("chléb", listOf("bread"), Focus.CH, THINGS,
        listOf("chleba", "chlebem", "chlebu", "chleby"),
        "Koupím chléb a mléko.", "I'll buy bread and milk."),
    vocab("pes", listOf("dog"), Focus.STRESS, THINGS,
        listOf("psa", "psovi", "psem", "psi", "psy", "psů"),
        "Náš pes rád běhá.", "Our dog loves running."),
    vocab("kočka", listOf("cat"), Focus.SIBILANTS, THINGS,
        listOf("kočky", "kočce", "kočku", "kočkou", "koček"),
        "Kočka spí na gauči.", "The cat is sleeping on the sofa."),
    vocab("dům", listOf("house", "home", "building"), Focus.LONG, THINGS,
        listOf("domu", "domě", "domem", "domy", "domů"),
        "Bydlíme ve velkém domě.", "We live in a big house."),
    vocab("práce", listOf("work", "job"), Focus.LONG, THINGS,
        listOf("práci", "prací"),
        "Jdu do práce.", "I'm going to work."),
    vocab("přítel", listOf("friend", "boyfriend"), Focus.R_HACEK, THINGS,
        listOf("přítele", "příteli", "přítelem", "přátelé", "přátel", "přátelům"),
        "To je můj nejlepší přítel.", "That's my best friend."),
    vocab("město", listOf("city", "town"), Focus.SOFT, THINGS,
        listOf("města", "městě", "městem", "měst"),
        "Praha je krásné město.", "Prague is a beautiful city."),
    vocab("jídlo", listOf("food", "meal", "dish"), Focus.LONG, THINGS,
        listOf("jídla", "jídle", "jídlem", "jídel"),
        "To jídlo je výborné.", "That food is excellent."),
    vocab("škola", listOf("school"), Focus.SIBILANTS, THINGS,
        listOf("školy", "škole", "školu", "školou"),
        "Děti jdou do školy.", "The children are going to school."),
    vocab("kniha", listOf("book"), Focus.CH, THINGS,
        listOf("knihy", "knize", "knihu", "knihou", "knih"),
        "Čtu zajímavou knihu.", "I'm reading an interesting book."),
    vocab("rodina", listOf("family"), Focus.STRESS, THINGS,
        listOf("rodiny", "rodině", "rodinu", "rodinou"),
        "Moje rodina žije v Brně.", "My family lives in Brno."),
    vocab("peníze", listOf("money", "cash"), Focus.LONG, THINGS,
        listOf("peněz", "penězům", "penězi"),
        "Nemám u sebe peníze.", "I don't have any money on me."),

    // Actions
    vocab("jíst", listOf("to eat", "eat"), Focus.LONG, ACTIONS,
        listOf("jím", "jíš", "jí", "jíme", "jíte", "jedí", "jedl", "jedla", "jedli"),
        "Rád jím české jídlo.", "I like eating Czech food."),
    vocab("pít", listOf("to drink", "drink"), Focus.LONG, ACTIONS,
        listOf("piju", "piji", "piješ", "pije", "pijeme", "pijete", "pijí", "pil", "pila", "pili"),
        "Ráno piju kávu.", "I drink coffee in the morning."),
    vocab("mluvit", listOf("to speak", "speak", "to talk", "talk"), Focus.STRESS, ACTIONS,
        listOf("mluvím", "mluvíš", "mluví", "mluvíme", "mluvíte", "mluvil", "mluvila", "mluvili"),
        "Mluvím trochu česky.", "I speak a little Czech."),
    vocab("rozumět", listOf("to understand", "understand"), Focus.SOFT, ACTIONS,
        listOf("rozumím", "rozumíš", "rozumí", "rozumíme", "rozumíte", "rozumějí", "rozuměl", "rozuměla"),
        "Rozumím jen trochu.", "I only understand a little."),
    vocab("chtít", listOf("to want", "want"), Focus.CH, ACTIONS,
        listOf("chci", "chceš", "chce", "chceme", "chcete", "chtějí", "chtěl", "chtěla", "chtěli"),
        "Chci jet do Prahy.", "I want to go to Prague."),
    vocab("vědět", listOf("to know", "know"), Focus.SOFT, ACTIONS,
        listOf("vím", "víš", "ví", "víme", "víte", "vědí", "věděl", "věděla"),
        "Nevím, kde je nádraží.", "I don't know where the station is."),
    vocab("bydlet", listOf("to live", "live", "to reside"), Focus.STRESS, ACTIONS,
        listOf("bydlím", "bydlíš", "bydlí", "bydlíme", "bydlíte", "bydlel", "bydlela", "bydleli"),
        "Bydlím v Praze.", "I live in Prague."),
    vocab("pracovat", listOf("to work", "work"), Focus.STRESS, ACTIONS,
        listOf("pracuju", "pracuji", "pracuješ", "pracuje", "pracujeme", "pracujete", "pracujou", "pracují", "pracoval", "pracovala"),
        "Pracuju z domova.", "I work from home."),

    // Describing words
    vocab("dobrý", listOf("good"), Focus.LONG, DESCRIBING,
        listOf("dobrá", "dobré", "dobří", "dobrou", "dobrého", "dobrém", "dobře"),
        "To je dobrý nápad.", "That's a good idea."),
    vocab("velký", listOf("big", "large", "great"), Focus.LONG, DESCRIBING,
        listOf("velká", "velké", "velcí", "velkou", "velkého", "velkém"),
        "Máme velký byt.", "We have a big flat."),
    vocab("malý", listOf("small", "little"), Focus.LONG, DESCRIBING,
        listOf("malá", "malé", "malí", "malou", "malého", "malém"),
        "Bydlím v malém městě.", "I live in a small town."),
    vocab("krásný", listOf("beautiful", "lovely", "pretty"), Focus.LONG, DESCRIBING,
        listOf("krásná", "krásné", "krásní", "krásnou", "krásného", "krásném", "krásně"),
        "Dnes je krásné počasí.", "The weather is beautiful today."),
    vocab("drahý", listOf("expensive", "dear"), Focus.CH, DESCRIBING,
        listOf("drahá", "drahé", "drazí", "drahou", "drahého", "drahém", "draho"),
        "Ten hotel je moc drahý.", "That hotel is too expensive."),
    vocab("nový", listOf("new"), Focus.LONG, DESCRIBING,
        listOf("nová", "nové", "noví", "novou", "nového", "novém"),
        "Mám nový telefon.", "I have a new phone."),

    // Time words
    vocab("dnes", listOf("today"), Focus.STRESS, TIME,
        listOf("dneska"),
        "Dnes večer jdu do kina.", "Tonight I'm going to the cinema."),
    vocab("zítra", listOf("tomorrow"), Focus.R_HACEK, TIME,
        emptyList(),
        "Zítra mám volno.", "I have the day off tomorrow."),
    vocab("včera", listOf("yesterday"), Focus.SIBILANTS, TIME,
        emptyList(),
        "Včera jsme byli v kině.", "Yesterday we were at the cinema."),
    vocab("teď", listOf("now", "right now"), Focus.SOFT, TIME,
        listOf("teďka"),
        "Teď nemám čas.", "I don't have time now."),
    vocab("vždycky", listOf("always"), Focus.SIBILANTS, TIME,
        listOf("vždy"),
        "Vždycky piju čaj.", "I always drink tea."),
)

/** Results of the second and third vocabulary steps. */
data class MeaningResult(val correct: Boolean, val heard: String?, val typed: Boolean = false)

data class SentenceResult(
    /** The sentence contained the word in one of its forms. */
    val usedWord: Boolean,
    /** At least three words, so it's a sentence rather than the word on its own. */
    val longEnough: Boolean,
    val heard: String?,
    /** The form of the word that was found, e.g. "vodu". */
    val formUsed: String?,
) {
    val passed: Boolean get() = usedWord && longEnough
}

object VocabCheck {
    private val FILLER = setOf("a", "an", "the", "to", "it", "means", "mean", "is", "its", "s", "like", "um", "uh")

    fun normalizeEnglish(s: String): String =
        s.lowercase()
            .replace(Regex("[^a-z\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it !in FILLER }
            .joinToString(" ")

    /** Did any of the English guesses contain an accepted meaning? Small misspellings are forgiven. */
    fun meaning(hypotheses: List<String>, meanings: List<String>): MeaningResult {
        val hyps = hypotheses.map(::normalizeEnglish).filter { it.isNotEmpty() }
        if (hyps.isEmpty()) return MeaningResult(false, null)
        val wanted = meanings.map(::normalizeEnglish).filter { it.isNotEmpty() }
        fun matches(h: String) = wanted.any { m ->
            h == m || " $h ".contains(" $m ") || Scoring.similarity(h, m) >= 0.8
        }
        val hit = hyps.firstOrNull(::matches)
        return MeaningResult(hit != null, hit ?: hyps.first())
    }

    /** Did any of the Czech guesses use the word (in some form) in a sentence of 3+ words? */
    fun sentence(hypotheses: List<String>, word: Word): SentenceResult {
        val forms = word.vocab?.forms.orEmpty().map(Scoring::normalize).toSet()
        val hyps = hypotheses.map(Scoring::normalize).filter { it.isNotEmpty() }
        if (hyps.isEmpty()) return SentenceResult(false, false, null, null)
        for (h in hyps) {
            val tokens = h.split(' ')
            val form = tokens.firstOrNull { isForm(it, forms) }
            if (form != null) return SentenceResult(true, tokens.size >= 3, h, form)
        }
        return SentenceResult(false, hyps.first().split(' ').size >= 3, hyps.first(), null)
    }

    private fun isForm(token: String, forms: Set<String>): Boolean =
        token in forms || (token.startsWith("ne") && token.length > 3 && token.removePrefix("ne") in forms)
}

enum class VocabStep { SAY, MEANING, SENTENCE, DONE }

/** Where you are in one word's three-step drill, and how each step went. */
data class VocabDrill(
    val step: VocabStep = VocabStep.SAY,
    val pron: Assessment? = null,
    val meaning: MeaningResult? = null,
    val meaningRevealed: Boolean = false,
    val sentence: SentenceResult? = null,
) {
    /** Meaning is visible once answered correctly, revealed, or the step is behind you. */
    val meaningShown: Boolean
        get() = meaning?.correct == true || meaningRevealed || step == VocabStep.SENTENCE || step == VocabStep.DONE

    /** 40% pronunciation, 30% meaning, 30% sentence (half if the word was used but the sentence was too short). */
    val score: Int
        get() = ((pron?.score ?: 0) * 0.4 +
            (if (meaning?.correct == true) 30.0 else 0.0) +
            when {
                sentence?.passed == true -> 30.0
                sentence?.usedWord == true -> 15.0
                else -> 0.0
            }).toInt()

    companion object {
        /** Pronunciation score needed to move on to the meaning step. */
        const val PASS = 60
    }
}
