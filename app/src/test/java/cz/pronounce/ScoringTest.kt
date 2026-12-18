package cz.pronounce

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {
    @Test fun firstGuessMatchIsPerfect() {
        val a = Scoring.assess("řeka", listOf("Řeka", "reka"), floatArrayOf(0.9f, 0.1f))
        assertEquals(Verdict.PERFECT, a.verdict)
        assertEquals(98, a.score)
    }

    @Test fun lowerGuessMatchIsGood() {
        val a = Scoring.assess("tři", listOf("tři", "při").reversed(), null)
        assertEquals(Verdict.GOOD, a.verdict)
    }

    @Test fun missingHacekIsCloseAndMarksTheLetter() {
        val a = Scoring.assess("řeka", listOf("reka"), null)
        assertEquals(Verdict.CLOSE, a.verdict)
        assertEquals(setOf(0), a.wrongLetters)
    }

    @Test fun nothingHeardIsMiss() {
        val a = Scoring.assess("krk", emptyList(), null)
        assertEquals(Verdict.MISS, a.verdict)
        assertEquals(0, a.score)
    }

    @Test fun unrelatedWordScoresLow() {
        val a = Scoring.assess("zmrzlina", listOf("maminka"), null)
        assertTrue(a.score < 30)
    }
}

class PairsAndPhrasesTest {
    private val rada = WORDS.first { it.level == Level.PAIR && it.cz == "rada" }

    @Test fun hearingThePairPartnerNamesTheSound() {
        val a = Scoring.assess(rada.cz, listOf("řada", "rada"), null, rada.contrast)
        assertEquals(Verdict.MISS, a.verdict)
        assertTrue(a.message.contains("řada"))
        assertEquals(setOf(0), a.wrongLetters)
    }

    @Test fun pairsAreSymmetric() {
        val rada2 = rada.contrast!!
        val back = WORDS.first { it.level == Level.PAIR && it.cz == rada2.cz }
        assertEquals("rada", back.contrast?.cz)
    }

    @Test fun oneWrongWordInPhraseIsStillClose() {
        val a = Scoring.assess("kolik to stojí", listOf("kolik to stoji"), null)
        assertEquals(Verdict.CLOSE, a.verdict) // accents-only path
        val b = Scoring.assess("jedno pivo prosím", listOf("jedno pivo prosil"), null)
        assertTrue("phrase score ${b.score}", b.score >= 60)
    }

    @Test fun weakWordsWeighMoreThanMasteredOnes() {
        val weak = Progress.weight(Stat(attempts = 3, total = 120, last = 30, best = 50))
        val strong = Progress.weight(Stat(attempts = 3, total = 285, last = 95, best = 98))
        assertTrue(weak > strong * 3)
        assertTrue(Progress.weight(null) > strong)
    }
}

class SoundDiffTest {
    private fun notes(t: String, h: String) = SoundDiff.explain(t, h)

    @Test fun plainRForRHacek() = assertTrue(notes("řeka", "reka").single().contains("plain “r”"))

    @Test fun shortVowel() = assertTrue(notes("dál", "dal").single().contains("too short"))

    @Test fun chAsH() = assertTrue(notes("chlad", "hlad").single().contains("“ch” came out as “h”"))

    @Test fun spellingOnlyDifferencesAreIgnored() = assertEquals(emptyList<String>(), notes("byt", "bit"))

    @Test fun tooDifferentGivesNoNotes() = assertEquals(emptyList<String>(), notes("zmrzlina", "maminka"))

    @Test fun assessmentCarriesNotesAndAlternatives() {
        val a = Scoring.assess("kůň", listOf("kun", "kuň", "kůl"), null)
        assertEquals("kun", a.heard)
        assertEquals(2, a.soundNotes.size) // ů too short, ň not soft
        assertTrue(a.soundNotes.any { it.contains("wasn't soft") })
        assertEquals(listOf("kuň", "kůl"), a.alternatives)
    }
}

class SentenceTest {
    @Test fun wrongLettersLandOnTheRightCharactersPastPunctuation() {
        val display = "Promiňte, nerozumím."
        val a = Scoring.assess(display, listOf("promiňte nerozumim"), null)
        val shown = Scoring.toDisplayIndices(display, a.wrongLetters)
        assertEquals(setOf(display.lastIndexOf('í')), shown)
    }

    @Test fun capitalsAndQuestionMarksDontCountAsMistakes() {
        val a = Scoring.assess("Můžete to zopakovat?", listOf("můžete to zopakovat"), null)
        assertEquals(Verdict.PERFECT, a.verdict)
    }

    @Test fun sentencesHaveNoDigitsAndEndWithPunctuation() {
        WORDS.filter { it.level == Level.SENTENCE }.forEach {
            assertTrue(it.cz, it.cz.none(Char::isDigit))
            assertTrue(it.cz, it.cz.last() in ".?!")
            assertTrue(it.cz, it.topic != null)
        }
    }
}

class WeatherTest {
    @Test fun weatherTopicHasWordsAndSentences() {
        val weather = WORDS.filter { it.topic == "Weather" }
        assertTrue(weather.count { it.level == Level.WORD } >= 8)
        assertTrue(weather.count { it.level == Level.SENTENCE } >= 10)
    }

    @Test fun everyItemIsUnique() {
        val dupes = WORDS.groupBy { it.key }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), dupes)
    }
}

class VocabTest {
    private fun w(cz: String) = VOCABULARY.first { it.cz == cz }

    @Test fun meaningAcceptsSynonymsAndFillerWords() {
        val dum = w("dům").vocab!!.meanings
        assertTrue(VocabCheck.meaning(listOf("it means home"), dum).correct)
        assertTrue(VocabCheck.meaning(listOf("a house"), dum).correct)
        assertTrue(VocabCheck.meaning(listOf("horse", "house"), dum).correct) // second guess counts
        assertTrue(!VocabCheck.meaning(listOf("car"), dum).correct)
    }

    @Test fun verbMeaningWithOrWithoutTo() {
        val jist = w("jíst").vocab!!.meanings
        assertTrue(VocabCheck.meaning(listOf("to eat"), jist).correct)
        assertTrue(VocabCheck.meaning(listOf("eat"), jist).correct)
    }

    @Test fun sentenceAcceptsInflectedForms() {
        val r = VocabCheck.sentence(listOf("Můžu dostat sklenici vody?"), w("voda"))
        assertTrue(r.passed)
        assertEquals("vody", r.formUsed)
        assertTrue(VocabCheck.sentence(listOf("vidím malého psa"), w("pes")).passed)
    }

    @Test fun negatedVerbCounts() {
        assertTrue(VocabCheck.sentence(listOf("já nevím kde to je"), w("vědět")).passed)
    }

    @Test fun wordAloneIsTooShortAndMissingWordFails() {
        val alone = VocabCheck.sentence(listOf("voda"), w("voda"))
        assertTrue(alone.usedWord && !alone.longEnough)
        val missing = VocabCheck.sentence(listOf("mám rád pivo"), w("voda"))
        assertTrue(!missing.usedWord)
    }

    @Test fun everyExampleUsesItsOwnWord() {
        VOCABULARY.forEach { assertTrue(it.cz, VocabCheck.sentence(listOf(it.vocab!!.example), it).passed) }
    }

    @Test fun drillScoreWeights() {
        val full = VocabDrill(
            step = VocabStep.DONE,
            pron = Assessment(100, Verdict.PERFECT, "x", ""),
            meaning = MeaningResult(true, "x"),
            sentence = SentenceResult(true, true, "x", "x"),
        )
        assertEquals(100, full.score)
        assertEquals(40, full.copy(meaning = null, sentence = null).score)
    }
}

class TypedMeaningTest {
    @Test fun typedAnswersAreForgivingAboutCaseAndTypos() {
        val m = VOCABULARY.first { it.cz == "kočka" }.vocab!!.meanings
        assertTrue(VocabCheck.meaning(listOf("Cat"), m).correct)
        assertTrue(VocabCheck.meaning(listOf("a cat."), m).correct)
        assertTrue(VocabCheck.meaning(listOf("expensiv"), VOCABULARY.first { it.cz == "drahý" }.vocab!!.meanings).correct)
        assertTrue(!VocabCheck.meaning(listOf("dog"), m).correct)
    }
}

class DailyHistoryTest {
    private val today = java.time.LocalDate.of(2026, 12, 18)
    private fun d(day: Int) = java.time.LocalDate.of(2026, 12, day)

    private val h = History(
        entries = mapOf(
            d(10) to DayEntry(25, 20), // met
            d(11) to DayEntry(5, 20),  // not enough
            // 12th: app not opened → missed
            d(13) to DayEntry(20, 20),
            d(14) to DayEntry(30, 20),
            d(15) to DayEntry(10, 10), // goal was lower that day → still met
            d(16) to DayEntry(12, 10),
            d(17) to DayEntry(20, 20),
            d(18) to DayEntry(3, 20),  // today, in progress
        ),
        goal = 20,
        start = d(10),
    )

    @Test fun dayColours() {
        assertEquals(DayStatus.MET, h.status(d(10), today))
        assertEquals(DayStatus.MISSED, h.status(d(11), today))
        assertEquals(DayStatus.MISSED, h.status(d(12), today))
        assertEquals(DayStatus.MET, h.status(d(15), today))
        assertEquals(DayStatus.TODAY, h.status(today, today))
        assertEquals(DayStatus.NONE, h.status(d(9), today))  // before tracking started
        assertEquals(DayStatus.NONE, h.status(d(19), today)) // future
    }

    @Test fun streakCountsUpToYesterdayWhileTodayIsUnfinished() {
        assertEquals(5, h.streak(today)) // 13–17
        val done = h.copy(entries = h.entries + (today to DayEntry(20, 20)))
        assertEquals(DayStatus.MET, done.status(today, today))
        assertEquals(6, done.streak(today))
        assertEquals(6, done.bestStreak(today))
    }

    @Test fun monthTallySkipsTodayUntilMet() {
        assertEquals(6 to 8, h.monthTally(2026, 12, today)) // 10–17: 6 met of 8
    }
}
