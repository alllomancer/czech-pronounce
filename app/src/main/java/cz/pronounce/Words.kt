package cz.pronounce

/** A sound family that is hard for learners, with a short how-to. */
enum class Focus(val label: String, val tip: String) {
    R_HACEK(
        "ř",
        "Start from a rolled r, then press the tongue tip up harder so it buzzes like ž at the same time. It is one sound, not r + ž."
    ),
    CH(
        "ch / h",
        "ch is like the end of Scottish \"loch\": friction at the back of the mouth. Czech h is different: voiced and breathy, like in \"aha\"."
    ),
    SOFT(
        "ď ť ň / ě / i",
        "Press the middle of the tongue against the hard palate, as in \"new\" (British). After d, t, n the letters ě and i soften the consonant: ti = ťi, dě = ďe. With y it stays hard."
    ),
    LONG(
        "long vowels",
        "Á, é, í, ý, ó, ú, ů are held about twice as long. Length changes meaning: dal (gave) vs dál (further)."
    ),
    NO_VOWEL(
        "r / l as vowels",
        "R and l can carry a syllable on their own. Don't add a vowel: krk is one syllable, k-r-k."
    ),
    SIBILANTS(
        "č š ž",
        "č = ch in \"church\", š = sh, ž = s in \"measure\". Keep them crisp and distinct from c, s, z."
    ),
    STRESS(
        "stress",
        "Stress is always on the first syllable, even in long words. Keep the vowels after it unreduced."
    ),
}

enum class Level(val label: String) {
    WORD("Words"),
    PAIR("Minimal pairs"),
    PHRASE("Phrases"),
    SENTENCE("Sentences"),
    VOCAB("Vocabulary"),
    TWISTER("Twisters"),
}

/**
 * Something to say. For minimal pairs, [contrast] is the other word of the pair:
 * if the recognizer hears that one, you know exactly which sound slipped.
 */
data class Word(
    val cz: String,
    val en: String,
    val focus: Focus,
    val level: Level = Level.WORD,
    val contrast: Word? = null,
    /** Everyday situation, for sentences ("At the café"). */
    val topic: String? = null,
    /** For vocabulary drills: accepted meanings, word forms and an example sentence. */
    val vocab: VocabInfo? = null,
) {
    val key: String get() = "${level.name}:$cz"

    /** Hard cap on a recording. Normally it ends sooner, when you stop speaking. */
    val maxRecordMs: Long get() = when (level) {
        Level.WORD, Level.PAIR, Level.VOCAB -> 6_000
        Level.PHRASE -> 10_000
        Level.SENTENCE -> 15_000
        Level.TWISTER -> 20_000
    }

    /** Silence that means "finished speaking". Longer for phrases, which have pauses between words. */
    val endSilenceMs: Long get() = when (level) {
        Level.WORD, Level.PAIR, Level.VOCAB -> 900
        Level.PHRASE, Level.SENTENCE, Level.TWISTER -> 1_500
    }
}

private fun pair(a: String, aEn: String, b: String, bEn: String, focus: Focus): List<Word> {
    val wa = Word(a, aEn, focus, Level.PAIR)
    val wb = Word(b, bEn, focus, Level.PAIR)
    return listOf(wa.copy(contrast = wb), wb.copy(contrast = wa))
}

private val SINGLE_WORDS = listOf(
    // ř
    Word("řeka", "river", Focus.R_HACEK),
    Word("tři", "three", Focus.R_HACEK),
    Word("moře", "sea", Focus.R_HACEK),
    Word("čtyři", "four", Focus.R_HACEK),
    Word("přítel", "friend", Focus.R_HACEK),
    Word("řízek", "schnitzel", Focus.R_HACEK),
    Word("hřiště", "playground", Focus.R_HACEK),
    Word("příští", "next", Focus.R_HACEK),
    // ch
    Word("chleba", "bread", Focus.CH),
    Word("ucho", "ear", Focus.CH),
    Word("chata", "cottage", Focus.CH),
    Word("chci", "I want", Focus.CH),
    Word("hrách", "peas", Focus.CH),
    // soft consonants
    Word("děkuji", "thank you", Focus.SOFT),
    Word("tělo", "body", Focus.SOFT),
    Word("něco", "something", Focus.SOFT),
    Word("kůň", "horse", Focus.SOFT),
    Word("teď", "now", Focus.SOFT),
    Word("město", "city", Focus.SOFT),
    // long vowels
    Word("být", "to be", Focus.LONG),
    Word("dobrý", "good", Focus.LONG),
    Word("mýdlo", "soap", Focus.LONG),
    Word("dům", "house", Focus.LONG),
    Word("stůl", "table", Focus.LONG),
    Word("pátek", "Friday", Focus.LONG),
    // syllabic r / l
    Word("krk", "neck", Focus.NO_VOWEL),
    Word("prst", "finger", Focus.NO_VOWEL),
    Word("vlk", "wolf", Focus.NO_VOWEL),
    Word("čtvrt", "quarter", Focus.NO_VOWEL),
    Word("zmrzlina", "ice cream", Focus.NO_VOWEL),
    // č š ž
    Word("čokoláda", "chocolate", Focus.SIBILANTS),
    Word("šťastný", "happy", Focus.SIBILANTS),
    Word("žena", "woman", Focus.SIBILANTS),
    Word("ještě", "still / yet", Focus.SIBILANTS),
    Word("kočka", "cat", Focus.SIBILANTS),
    // stress
    Word("nemocnice", "hospital", Focus.STRESS),
    Word("rozumím", "I understand", Focus.STRESS),
    // weather
    Word("počasí", "weather", Focus.LONG, topic = WEATHER),
    Word("déšť", "rain", Focus.SIBILANTS, topic = WEATHER),
    Word("sníh", "snow", Focus.LONG, topic = WEATHER),
    Word("vítr", "wind", Focus.NO_VOWEL, topic = WEATHER),
    Word("slunce", "sun", Focus.STRESS, topic = WEATHER),
    Word("bouřka", "thunderstorm", Focus.R_HACEK, topic = WEATHER),
    Word("mráz", "frost", Focus.LONG, topic = WEATHER),
    Word("mlha", "fog", Focus.NO_VOWEL, topic = WEATHER),
    Word("duha", "rainbow", Focus.CH, topic = WEATHER),
    Word("chladno", "chilly", Focus.CH, topic = WEATHER),
)

private val PAIRS = listOf(
    pair("rada", "advice", "řada", "row, series", Focus.R_HACEK),
    pair("rád", "glad", "řád", "order, rule", Focus.R_HACEK),
    pair("hrát", "to play", "hřát", "to warm", Focus.R_HACEK),
    pair("chlad", "cold", "hlad", "hunger", Focus.CH),
    pair("chrom", "chrome", "hrom", "thunder", Focus.CH),
    pair("ty", "you", "ti", "those (people)", Focus.SOFT),
    pair("dal", "(he) gave", "dál", "further", Focus.LONG),
    pair("byt", "flat, apartment", "být", "to be", Focus.LONG),
    pair("pas", "passport", "pás", "belt, strip", Focus.LONG),
    pair("vila", "villa", "víla", "fairy", Focus.LONG),
    pair("sál", "hall", "šál", "scarf", Focus.SIBILANTS),
    pair("sít", "to sow", "šít", "to sew", Focus.SIBILANTS),
).flatten()

private val PHRASES = listOf(
    Word("dobrý den", "hello (good day)", Focus.LONG, Level.PHRASE),
    Word("na shledanou", "goodbye", Focus.STRESS, Level.PHRASE),
    Word("dobrou chuť", "enjoy your meal", Focus.CH, Level.PHRASE),
    Word("děkuji pěkně", "thank you very much", Focus.SOFT, Level.PHRASE),
    Word("těší mě", "nice to meet you", Focus.SOFT, Level.PHRASE),
    Word("kolik to stojí", "how much is it", Focus.STRESS, Level.PHRASE),
    Word("jedno pivo prosím", "one beer, please", Focus.STRESS, Level.PHRASE),
    Word("kde je nádraží", "where is the station", Focus.R_HACEK, Level.PHRASE),
    Word("nerozumím", "I don't understand", Focus.STRESS, Level.PHRASE),
    Word("řekněte to znovu", "say it again", Focus.R_HACEK, Level.PHRASE),
    Word("mluvíte anglicky", "do you speak English", Focus.LONG, Level.PHRASE),
    Word("čtyři sta", "four hundred", Focus.R_HACEK, Level.PHRASE),
)

private const val MEETING = "Meeting people"
private const val CAFE = "Café & restaurant"
private const val TRAVEL = "Getting around"
private const val DAILY = "Everyday life"
private const val WEATHER = "Weather"

private fun sentence(cz: String, en: String, focus: Focus, topic: String) =
    Word(cz, en, focus, Level.SENTENCE, topic = topic)

// Everyday spoken Czech. Colloquial forms like "můžu" and "potřebuju" are what people
// actually say and are standard in speech. No digits: the recognizer may write numbers
// as figures, which wouldn't match.
private val SENTENCES = listOf(
    sentence("Dobrý den, jak se máte?", "Hello, how are you?", Focus.LONG, MEETING),
    sentence("Mám se dobře, děkuji.", "I'm fine, thank you.", Focus.SOFT, MEETING),
    sentence("Jak se jmenujete?", "What's your name?", Focus.STRESS, MEETING),
    sentence("Těší mě, že vás poznávám.", "Nice to meet you.", Focus.SOFT, MEETING),
    sentence("Učím se česky.", "I'm learning Czech.", Focus.SIBILANTS, MEETING),
    sentence("Mluvte prosím pomaleji.", "Please speak more slowly.", Focus.STRESS, MEETING),
    sentence("Můžete to zopakovat?", "Could you repeat that?", Focus.LONG, MEETING),
    sentence("Promiňte, nerozumím.", "Sorry, I don't understand.", Focus.SOFT, MEETING),

    sentence("Máte volný stůl?", "Do you have a free table?", Focus.LONG, CAFE),
    sentence("Dal bych si kávu s mlékem.", "I'd like a coffee with milk. (A woman says \"Dala bych si…\")", Focus.LONG, CAFE),
    sentence("Chtěl bych vodu bez bublinek.", "I'd like still water. (A woman says \"Chtěla…\")", Focus.CH, CAFE),
    sentence("Je to všechno, děkuji.", "That's everything, thank you.", Focus.CH, CAFE),
    sentence("Můžu zaplatit kartou?", "Can I pay by card?", Focus.LONG, CAFE),
    sentence("Zaplatím, prosím.", "The bill, please.", Focus.LONG, CAFE),
    sentence("Kde je tady záchod?", "Where's the toilet here?", Focus.CH, CAFE),

    sentence("Jak se dostanu na nádraží?", "How do I get to the station?", Focus.R_HACEK, TRAVEL),
    sentence("Jede tento autobus do centra?", "Does this bus go to the centre?", Focus.STRESS, TRAVEL),
    sentence("Kde si můžu koupit jízdenku?", "Where can I buy a ticket?", Focus.LONG, TRAVEL),
    sentence("Na které zastávce mám vystoupit?", "Which stop do I get off at?", Focus.STRESS, TRAVEL),
    sentence("Je to daleko?", "Is it far?", Focus.STRESS, TRAVEL),

    sentence("Kolik je hodin?", "What time is it?", Focus.CH, DAILY),
    sentence("Dnes je hezky.", "It's nice out today.", Focus.CH, DAILY),
    sentence("Mám hlad.", "I'm hungry.", Focus.CH, DAILY),
    sentence("Těším se na víkend.", "I'm looking forward to the weekend.", Focus.SOFT, DAILY),
    sentence("Uvidíme se zítra.", "See you tomorrow.", Focus.LONG, DAILY),
    sentence("Přeji vám hezký den.", "Have a nice day.", Focus.R_HACEK, DAILY),
    sentence("Můžete mi pomoct?", "Can you help me?", Focus.LONG, DAILY),
    sentence("Potřebuju doktora.", "I need a doctor.", Focus.R_HACEK, DAILY),
    sentence("Bydlím v Praze.", "I live in Prague.", Focus.STRESS, DAILY),
    sentence("Nevím, kde to je.", "I don't know where it is.", Focus.LONG, DAILY),
    sentence("To je dobrý nápad.", "That's a good idea.", Focus.LONG, DAILY),
    sentence("Ještě jednou, prosím.", "Once more, please.", Focus.SIBILANTS, DAILY),

    sentence("Jaké je dnes počasí?", "What's the weather like today?", Focus.LONG, WEATHER),
    sentence("Prší.", "It's raining.", Focus.R_HACEK, WEATHER),
    sentence("Sněží.", "It's snowing.", Focus.SOFT, WEATHER),
    sentence("Svítí slunce.", "The sun is shining.", Focus.LONG, WEATHER),
    sentence("Venku je zima.", "It's cold outside.", Focus.STRESS, WEATHER),
    sentence("Je horko.", "It's hot.", Focus.CH, WEATHER),
    sentence("Je hezky, ale chladno.", "It's nice, but chilly.", Focus.CH, WEATHER),
    sentence("Fouká silný vítr.", "There's a strong wind.", Focus.LONG, WEATHER),
    sentence("Celý den je zataženo.", "It's overcast all day.", Focus.LONG, WEATHER),
    sentence("Zítra má pršet.", "It's supposed to rain tomorrow.", Focus.R_HACEK, WEATHER),
    sentence("Vezmi si deštník.", "Take an umbrella.", Focus.SIBILANTS, WEATHER),
    sentence("Blíží se bouřka.", "A storm is coming.", Focus.R_HACEK, WEATHER),
    sentence("Kolik je stupňů?", "What's the temperature?", Focus.SOFT, WEATHER),
    sentence("Dneska je krásně.", "It's lovely today.", Focus.LONG, WEATHER),
)

private val TWISTERS = listOf(
    Word("strč prst skrz krk", "stick a finger through your throat", Focus.NO_VOWEL, Level.TWISTER),
    Word(
        "tři sta třicet tři stříbrných stříkaček",
        "three hundred thirty-three silver hoses",
        Focus.R_HACEK, Level.TWISTER,
    ),
    Word(
        "příliš žluťoučký kůň úpěl ďábelské ódy",
        "a far too yellow horse moaned devilish odes",
        Focus.SOFT, Level.TWISTER,
    ),
    Word("šel pštros s pštrosicí", "an ostrich walked with a female ostrich", Focus.SIBILANTS, Level.TWISTER),
)

val WORDS: List<Word> = SINGLE_WORDS + PAIRS + PHRASES + SENTENCES + VOCABULARY + TWISTERS
