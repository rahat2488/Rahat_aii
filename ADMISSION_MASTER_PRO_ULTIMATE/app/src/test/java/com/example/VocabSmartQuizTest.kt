package com.example

import com.example.data.model.VocabEntry
import com.example.data.model.VocabQuizKind
import com.example.data.model.VocabSmartQuizGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VocabSmartQuizTest {

    private fun entry(serial: Int, cat: String, word: String, meaning: String, errata: String = "") =
        VocabEntry(
            id = "v_$serial",
            serial = serial,
            dayNumber = 1,
            category = cat,
            word = word,
            meaning = meaning,
            errata = errata
        )

    @Test
    fun prepositionGeneratesBlankWithCorrectPreposition() {
        val e = entry(1, "Preposition", "Marry to", "বিয়ে করা/দেওয়া")
        val q = VocabSmartQuizGenerator.buildSingleQuestion(e, listOf(e), preferTopicSkill = true, index = 0, random = Random(1))
        assertEquals(VocabQuizKind.PREPOSITION_BLANK, q.kind)
        assertEquals("Marry ___", q.displayHead)
        assertEquals(4, q.options.size)
        assertEquals("to", q.options[q.correctIndex])
        assertTrue(q.hintText.contains("বিয়ে"))
    }

    @Test
    fun groupVerbGeneratesParticleBlank() {
        val e = entry(2, "Group Verb", "account for-give explanation", "ব্যাখ্যা দেওয়া, দায়ী হওয়া")
        val q = VocabSmartQuizGenerator.buildSingleQuestion(e, listOf(e), preferTopicSkill = true, index = 0, random = Random(2))
        assertEquals(VocabQuizKind.GROUP_VERB_BLANK, q.kind)
        assertEquals("account ___", q.displayHead)
        assertEquals("for", q.options[q.correctIndex])
    }

    @Test
    fun oneWordSubstitutionSupportsBothDefinitionAndWordModes() {
        val pool = listOf(
            entry(1, "One Word Substitution", "Centenary — 100 years", "এক শতাব্দী"),
            entry(2, "One Word Substitution", "cardiologist — heart specialist", "হৃদরোগ বিশেষজ্ঞ"),
            entry(3, "One Word Substitution", "Nocturnal — active in night", "নিশাচর"),
            entry(4, "One Word Substitution", "vegetarian — eat only vegetable", "নিরামিষভোজী")
        )
        val qDefToWord = VocabSmartQuizGenerator.buildSingleQuestion(pool[0], pool, preferTopicSkill = true, index = 0, random = Random(3))
        assertEquals(VocabQuizKind.ONE_WORD_DEFINITION, qDefToWord.kind)
        assertEquals("100 years", qDefToWord.displayHead)
        assertEquals("Centenary", qDefToWord.options[qDefToWord.correctIndex])

        val qWordToDef = VocabSmartQuizGenerator.buildSingleQuestion(pool[0], pool, preferTopicSkill = true, index = 1, random = Random(4))
        assertEquals(VocabQuizKind.ONE_WORD_DEFINITION, qWordToDef.kind)
        assertEquals("Centenary", qWordToDef.displayHead)
        assertEquals("100 years", qWordToDef.options[qWordToDef.correctIndex])
    }

    @Test
    fun idiomsGenerateEnglishAndBengaliUsageQuestions() {
        val pool = listOf(
            entry(1, "Idioms & Phrases", "Dog days-hot weather", "গ্রীষ্মের প্রচণ্ড গরমের দিন"),
            entry(2, "Idioms & Phrases", "out and out-thoroughly", "পুরোপুরি"),
            entry(3, "Idioms & Phrases", "a dime a dozen-common", "সহজলভ্য"),
            entry(4, "Idioms & Phrases", "Bottom line-essential point", "মূল কথা")
        )
        val qEng = VocabSmartQuizGenerator.buildSingleQuestion(pool[0], pool, preferTopicSkill = true, index = 0, random = Random(5))
        assertEquals(VocabQuizKind.IDIOM_USAGE, qEng.kind)
        assertEquals("Dog days", qEng.displayHead)
        assertEquals("hot weather", qEng.options[qEng.correctIndex])

        val qRev = VocabSmartQuizGenerator.buildSingleQuestion(pool[0], pool, preferTopicSkill = true, index = 1, random = Random(6))
        assertEquals(VocabQuizKind.IDIOM_USAGE, qRev.kind)
        assertEquals("গ্রীষ্মের প্রচণ্ড গরমের দিন", qRev.displayHead)
        assertEquals("Dog days", qRev.options[qRev.correctIndex])
    }

    @Test
    fun partsOfSpeechDetectsNormalizedTag() {
        val e = entry(1, "Parts of Speech", "Warning (noun)", "সতর্ক করা")
        val q = VocabSmartQuizGenerator.buildSingleQuestion(e, listOf(e), preferTopicSkill = true, index = 0, random = Random(7))
        assertEquals(VocabQuizKind.PARTS_OF_SPEECH, q.kind)
        assertEquals("Warning", q.displayHead)
        assertEquals("Noun", q.options[q.correctIndex])
        assertEquals(4, q.options.size)
    }

    @Test
    fun spellingGeneratesFourDistinctOptionsWithCorrectWord() {
        val e = entry(1, "Spelling", "conscience", "বিবেক")
        val q = VocabSmartQuizGenerator.buildSingleQuestion(e, listOf(e), preferTopicSkill = true, index = 0, random = Random(8))
        assertEquals(VocabQuizKind.SPELLING_CHECK, q.kind)
        assertEquals(4, q.options.toSet().size)
        assertEquals("conscience", q.options[q.correctIndex])
    }

    @Test
    fun mixedQuizCombinesTopicSkillsAndBengaliMeanings() {
        val preps = (1..10).map { i ->
            entry(i, "Preposition", listOf("Marry to", "Angry with", "Stare at", "Insist on", "Remind of", "Blessed with", "Wrapped in", "Famous for", "Listen to", "Agree with")[i - 1], "অর্থ $i")
        }
        val questions = VocabSmartQuizGenerator.generateQuestions(preps, preps, count = 10, mixMeanings = true, random = Random(9))
        assertEquals(10, questions.size)
        assertTrue(questions.any { it.kind == VocabQuizKind.PREPOSITION_BLANK })
        assertTrue(questions.any { it.kind == VocabQuizKind.MEANING_BN })
    }
}
