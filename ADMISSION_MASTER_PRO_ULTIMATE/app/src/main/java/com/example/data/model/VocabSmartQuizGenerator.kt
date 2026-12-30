package com.example.data.model

import kotlin.random.Random

enum class VocabQuizKind(val labelBn: String) {
    PREPOSITION_BLANK("প্রিপজিশন"),
    GROUP_VERB_BLANK("গ্রুপ ভার্ব"),
    ONE_WORD_DEFINITION("ওয়ান ওয়ার্ড"),
    IDIOM_USAGE("ইডিয়মস ও ফ্রেজ"),
    PARTS_OF_SPEECH("পার্টস অফ স্পিচ"),
    SPELLING_CHECK("সঠিক বানান"),
    MEANING_BN("শব্দার্থ")
}

data class VocabQuizQuestion(
    val entry: VocabEntry,
    val kind: VocabQuizKind,
    val badgeBn: String,
    val promptText: String,
    val displayHead: String,
    val hintText: String = "",
    val options: List<String>,
    val correctIndex: Int,
    val explanationBn: String
)

/**
 * Generates realistic admission-standard Vocabulary MCQ questions that test BOTH
 * topic-specific skills (appropriate preposition blanks, group verb particles,
 * one-word substitutions, idioms/phrases, parts of speech, spelling) AND Bengali meanings.
 */
object VocabSmartQuizGenerator {

    private val COMMON_PREPOSITIONS = listOf(
        "to", "of", "with", "in", "for", "from", "on", "into", "at",
        "over", "about", "against", "between", "up", "after", "by",
        "under", "through", "upon", "off", "out", "down", "beyond", "without", "within"
    )

    private val MULTI_WORD_PREPS = listOf(
        "in front of", "up with", "out of", "away from", "down with",
        "along with", "on to", "off with", "back on", "up to"
    )

    private val GROUP_VERB_PARTICLES = listOf(
        "off", "of", "from", "down", "for", "up", "out", "in", "on",
        "over", "away", "after", "aside", "with", "by", "into", "about",
        "back", "through", "apart", "at", "to"
    )

    private val POS_OPTIONS = listOf("Noun", "Verb", "Adjective", "Adverb")
    private val POS_REGEX = Regex("""^(.+?)\s*\(([^)]+)\)\s*$""")
    private val PREP_LEADING_REGEX = Regex("""^(in|on|at|by|for|from|to|with|into|over|under|beyond|within|without|after|before|during|through)\s+(.+)$""", RegexOption.IGNORE_CASE)

    fun generateQuestions(
        pool: List<VocabEntry>,
        allVocab: List<VocabEntry> = pool,
        count: Int = 10,
        mixMeanings: Boolean = true,
        random: Random = Random.Default
    ): List<VocabQuizQuestion> {
        if (pool.isEmpty()) return emptyList()
        val distractorSource = if (allVocab.size >= 8) allVocab else pool
        val picked = pool.shuffled(random).take(count.coerceAtLeast(1).coerceAtMost(pool.size))
        return picked.mapIndexed { idx, entry ->
            // Alternate topic-specific rules with Bengali meaning questions so BOTH are tested.
            val preferTopicSkill = !mixMeanings || (idx % 3 != 2)
            if (preferTopicSkill) {
                buildTopicSpecificQuestion(entry, distractorSource, idx, random)
                    ?: buildMeaningQuestion(entry, distractorSource, random)
            } else {
                buildMeaningQuestion(entry, distractorSource, random)
            }
        }
    }

    fun buildSingleQuestion(
        entry: VocabEntry,
        distractorSource: List<VocabEntry>,
        preferTopicSkill: Boolean = true,
        index: Int = 0,
        random: Random = Random.Default
    ): VocabQuizQuestion = if (preferTopicSkill) {
        buildTopicSpecificQuestion(entry, distractorSource, index, random)
            ?: buildMeaningQuestion(entry, distractorSource, random)
    } else {
        buildMeaningQuestion(entry, distractorSource, random)
    }

    private fun buildTopicSpecificQuestion(
        entry: VocabEntry,
        distractorSource: List<VocabEntry>,
        index: Int,
        random: Random
    ): VocabQuizQuestion? = when {
        entry.category.equals("Preposition", ignoreCase = true) ->
            buildPrepositionQuestion(entry, random)
        entry.category.equals("Group Verb", ignoreCase = true) ->
            buildGroupVerbQuestion(entry, random)
        entry.category.equals("One Word Substitution", ignoreCase = true) ->
            buildOneWordQuestion(entry, distractorSource, index, random)
        entry.category.equals("Idioms & Phrases", ignoreCase = true) ->
            buildIdiomQuestion(entry, distractorSource, index, random)
        entry.category.equals("Parts of Speech", ignoreCase = true) ->
            buildPartsOfSpeechQuestion(entry, random)
        entry.category.equals("Spelling", ignoreCase = true) ->
            buildSpellingQuestion(entry, random)
        else -> null
    }

    private fun baseExplanation(entry: VocabEntry): String = buildString {
        append("${entry.word} = ${entry.meaning}")
        if (entry.errata.isNotBlank()) append("\nনোট: ${entry.errata}")
    }

    private fun buildPrepositionQuestion(entry: VocabEntry, random: Random): VocabQuizQuestion? {
        val raw = cleanCorrectedPhrase(entry).trim()
        if (raw.isBlank() || raw.contains("/")) return null
        val lower = raw.lowercase()

        // 1) Multi-word trailing preposition (e.g., "Put up with", "In front of")
        val multiMatch = MULTI_WORD_PREPS.firstOrNull { prep ->
            lower.endsWith(" $prep") && raw.length > prep.length + 1
        }
        if (multiMatch != null) {
            val base = raw.dropLast(multiMatch.length).trimEnd()
            val distractors = MULTI_WORD_PREPS
                .filterNot { it.equals(multiMatch, ignoreCase = true) }
                .shuffled(random)
                .take(3)
            val options = (distractors + multiMatch).shuffled(random)
            return VocabQuizQuestion(
                entry = entry,
                kind = VocabQuizKind.PREPOSITION_BLANK,
                badgeBn = "প্রিপজিশন",
                promptText = "শূন্যস্থানে সঠিক প্রিপজিশন কোনটি?",
                displayHead = "$base ___",
                hintText = "অর্থ: ${entry.meaning}",
                options = options,
                correctIndex = options.indexOf(multiMatch),
                explanationBn = "$base $multiMatch = ${entry.meaning}" + errataSuffix(entry)
            )
        }

        // 2) Standard trailing preposition (e.g., "Marry to", "Angry with", "Stare at")
        val tokens = raw.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size >= 2) {
            val lastClean = tokens.last().trim('.', ',', ';', ':').lowercase()
            if (lastClean in COMMON_PREPOSITIONS) {
                val base = tokens.dropLast(1).joinToString(" ")
                val distractors = COMMON_PREPOSITIONS
                    .filterNot { it.equals(lastClean, ignoreCase = true) }
                    .shuffled(random)
                    .take(3)
                val options = (distractors + lastClean).shuffled(random)
                return VocabQuizQuestion(
                    entry = entry,
                    kind = VocabQuizKind.PREPOSITION_BLANK,
                    badgeBn = "প্রিপজিশন",
                    promptText = "'$base'-এর সাথে সঠিক প্রিপজিশন কোনটি?",
                    displayHead = "$base ___",
                    hintText = "অর্থ: ${entry.meaning}",
                    options = options,
                    correctIndex = options.indexOf(lastClean),
                    explanationBn = "$base $lastClean = ${entry.meaning}" + errataSuffix(entry)
                )
            }
        }

        // 3) Leading preposition pattern (e.g., "In year/week", "Beyond this point", "on time")
        val leadMatch = PREP_LEADING_REGEX.find(raw)
        if (leadMatch != null) {
            val prep = leadMatch.groupValues[1].lowercase()
            val rest = leadMatch.groupValues[2].trim()
            if (rest.isNotBlank()) {
                val distractors = COMMON_PREPOSITIONS
                    .filterNot { it.equals(prep, ignoreCase = true) }
                    .shuffled(random)
                    .take(3)
                val options = (distractors + prep).shuffled(random)
                return VocabQuizQuestion(
                    entry = entry,
                    kind = VocabQuizKind.PREPOSITION_BLANK,
                    badgeBn = "প্রিপজিশন",
                    promptText = "শূন্যস্থানে সঠিক প্রিপজিশন কোনটি?",
                    displayHead = "___ $rest",
                    hintText = "অর্থ: ${entry.meaning}",
                    options = options,
                    correctIndex = options.indexOf(prep),
                    explanationBn = "$prep $rest = ${entry.meaning}" + errataSuffix(entry)
                )
            }
        }

        return null
    }

    private fun buildGroupVerbQuestion(entry: VocabEntry, random: Random): VocabQuizQuestion? {
        val raw = cleanCorrectedPhrase(entry)
        val phrasePart = raw.substringBefore("-").trim()
        val engHint = if (raw.contains("-")) raw.substringAfter("-").trim() else ""
        val tokens = phrasePart.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size < 2) return null

        val lastClean = tokens.last().trim('.', ',', ';').lowercase()
        val prevClean = if (tokens.size >= 3) tokens[tokens.size - 2].lowercase() else ""
        val multiParticle = if (prevClean in listOf("down", "up", "out", "along", "away", "back") && lastClean in GROUP_VERB_PARTICLES) {
            "$prevClean $lastClean"
        } else null

        val (stem, target) = if (multiParticle != null && tokens.size >= 3) {
            tokens.dropLast(2).joinToString(" ") to multiParticle
        } else if (lastClean in GROUP_VERB_PARTICLES) {
            tokens.dropLast(1).joinToString(" ") to lastClean
        } else {
            return null
        }

        val pool = if (multiParticle != null) {
            (listOf("down with", "up with", "out of", "along with", "away from", "back on", "up to") + GROUP_VERB_PARTICLES)
        } else {
            GROUP_VERB_PARTICLES
        }
        val distractors = pool
            .filterNot { it.equals(target, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        val options = (distractors + target).shuffled(random)
        val hint = buildString {
            append("অর্থ: ${entry.meaning}")
            if (engHint.isNotBlank()) append(" • $engHint")
        }
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.GROUP_VERB_BLANK,
            badgeBn = "গ্রুপ ভার্ব",
            promptText = "সঠিক গ্রুপ ভার্বটি পূর্ণ করুন:",
            displayHead = "$stem ___",
            hintText = hint,
            options = options,
            correctIndex = options.indexOf(target),
            explanationBn = "$stem $target = ${entry.meaning}" +
                (if (engHint.isNotBlank()) " ($engHint)" else "") +
                errataSuffix(entry)
        )
    }

    private fun buildOneWordQuestion(
        entry: VocabEntry,
        distractorSource: List<VocabEntry>,
        index: Int,
        random: Random
    ): VocabQuizQuestion? {
        val raw = cleanCorrectedPhrase(entry)
        val sep = when {
            raw.contains("—") -> "—"
            raw.contains("–") -> "–"
            else -> null
        }
        val owsPool = distractorSource.filter {
            it.id != entry.id && it.category.equals("One Word Substitution", ignoreCase = true)
        }
        val fallbackPool = if (owsPool.size >= 4) owsPool else distractorSource.filter { it.id != entry.id }

        if (sep != null) {
            val term = raw.substringBefore(sep).trim()
            val definition = raw.substringAfter(sep).trim().trimEnd('.')
            if (term.isNotBlank() && definition.isNotBlank()) {
                return if (index % 2 == 0) {
                    // Definition -> One Word (e.g., "100 years" -> "Centenary")
                    val distractors = fallbackPool
                        .map { cleanCorrectedPhrase(it).substringBefore("—").substringBefore("–").trim() }
                        .filter { it.isNotBlank() && !it.equals(term, ignoreCase = true) }
                        .distinct()
                        .shuffled(random)
                        .take(3)
                    if (distractors.size < 3) return null
                    val options = (distractors + term).shuffled(random)
                    VocabQuizQuestion(
                        entry = entry,
                        kind = VocabQuizKind.ONE_WORD_DEFINITION,
                        badgeBn = "ওয়ান ওয়ার্ড",
                        promptText = "নিচের বর্ণনাটির এক শব্দ (One Word) কোনটি?",
                        displayHead = definition,
                        hintText = "বাংলা অর্থ: ${entry.meaning}",
                        options = options,
                        correctIndex = options.indexOf(term),
                        explanationBn = "$term — $definition (${entry.meaning})" + errataSuffix(entry)
                    )
                } else {
                    // One Word -> English Definition (e.g., "Centenary" -> "100 years")
                    val distractors = owsPool
                        .mapNotNull { other ->
                            val oRaw = cleanCorrectedPhrase(other)
                            val oSep = if (oRaw.contains("—")) "—" else if (oRaw.contains("–")) "–" else null
                            oSep?.let { oRaw.substringAfter(it).trim().trimEnd('.') }
                        }
                        .filter { it.isNotBlank() && !it.equals(definition, ignoreCase = true) }
                        .distinct()
                        .shuffled(random)
                        .take(3)
                    if (distractors.size < 3) return null
                    val options = (distractors + definition).shuffled(random)
                    VocabQuizQuestion(
                        entry = entry,
                        kind = VocabQuizKind.ONE_WORD_DEFINITION,
                        badgeBn = "ওয়ান ওয়ার্ড",
                        promptText = "'$term' শব্দের সঠিক ইংরেজি বর্ণনা কোনটি?",
                        displayHead = term,
                        hintText = "বাংলা অর্থ: ${entry.meaning}",
                        options = options,
                        correctIndex = options.indexOf(definition),
                        explanationBn = "$term — $definition (${entry.meaning})" + errataSuffix(entry)
                    )
                }
            }
        }

        // No em-dash: ask reverse Bengali meaning -> One Word term
        val distractors = fallbackPool
            .map { cleanCorrectedPhrase(it).substringBefore("—").substringBefore("–").trim() }
            .filter { it.isNotBlank() && !it.equals(raw, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        if (distractors.size < 3) return null
        val options = (distractors + raw).shuffled(random)
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.ONE_WORD_DEFINITION,
            badgeBn = "ওয়ান ওয়ার্ড",
            promptText = "নিচের অর্থটির সঠিক এক শব্দ (One Word) কোনটি?",
            displayHead = entry.meaning,
            options = options,
            correctIndex = options.indexOf(raw),
            explanationBn = "$raw = ${entry.meaning}" + errataSuffix(entry)
        )
    }

    private fun buildIdiomQuestion(
        entry: VocabEntry,
        distractorSource: List<VocabEntry>,
        index: Int,
        random: Random
    ): VocabQuizQuestion? {
        val raw = cleanCorrectedPhrase(entry)
        val hasEngMeaning = raw.contains("-") && raw.substringAfterLast("-").trim().let {
            it.isNotBlank() && it.length in 3..40 && it.any(Char::isLetter)
        }
        val idiomPool = distractorSource.filter {
            it.id != entry.id && it.category.equals("Idioms & Phrases", ignoreCase = true)
        }
        val fallbackPool = if (idiomPool.size >= 4) idiomPool else distractorSource.filter { it.id != entry.id }

        if (hasEngMeaning && index % 2 == 0) {
            val idiomHead = raw.substringBeforeLast("-").trim()
            val engMeaning = raw.substringAfterLast("-").trim()
            val distractors = idiomPool
                .mapNotNull { other ->
                    val oRaw = cleanCorrectedPhrase(other)
                    if (oRaw.contains("-")) oRaw.substringAfterLast("-").trim() else null
                }
                .filter { it.isNotBlank() && !it.equals(engMeaning, ignoreCase = true) }
                .distinct()
                .shuffled(random)
                .take(3)
            if (distractors.size == 3 && idiomHead.isNotBlank()) {
                val options = (distractors + engMeaning).shuffled(random)
                return VocabQuizQuestion(
                    entry = entry,
                    kind = VocabQuizKind.IDIOM_USAGE,
                    badgeBn = "ইডিয়মস",
                    promptText = "ইডিয়ম/ফ্রেজটির সঠিক ইংরেজি অর্থ কোনটি?",
                    displayHead = idiomHead,
                    hintText = "বাংলা অর্থ: ${entry.meaning}",
                    options = options,
                    correctIndex = options.indexOf(engMeaning),
                    explanationBn = "$idiomHead = $engMeaning (${entry.meaning})" + errataSuffix(entry)
                )
            }
        }

        // Reverse: Bengali meaning -> Pick correct Idiom
        val cleanHead = raw.substringBefore("-").trim().ifBlank { raw }
        val distractors = fallbackPool
            .map { cleanCorrectedPhrase(it).substringBefore("-").trim() }
            .filter { it.isNotBlank() && !it.equals(cleanHead, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        if (distractors.size < 3) return null
        val options = (distractors + cleanHead).shuffled(random)
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.IDIOM_USAGE,
            badgeBn = "ইডিয়মস",
            promptText = "নিচের অর্থটির সঠিক Idiom / Phrase কোনটি?",
            displayHead = entry.meaning,
            options = options,
            correctIndex = options.indexOf(cleanHead),
            explanationBn = "$cleanHead = ${entry.meaning}" + errataSuffix(entry)
        )
    }

    private fun buildPartsOfSpeechQuestion(entry: VocabEntry, random: Random): VocabQuizQuestion? {
        val match = POS_REGEX.find(entry.word.trim()) ?: return null
        val pureWord = match.groupValues[1].trim()
        val rawTag = match.groupValues[2].trim().lowercase().trimEnd('.')
        val normalizedPos = when {
            rawTag.startsWith("n") -> "Noun"
            rawTag.startsWith("v") -> "Verb"
            rawTag.startsWith("adj") -> "Adjective"
            rawTag.startsWith("adv") -> "Adverb"
            else -> return null
        }
        val options = POS_OPTIONS.shuffled(random)
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.PARTS_OF_SPEECH,
            badgeBn = "Parts of Speech",
            promptText = "নিচের শব্দটির সঠিক Parts of Speech কোনটি?",
            displayHead = pureWord,
            hintText = "অর্থ: ${entry.meaning}",
            options = options,
            correctIndex = options.indexOf(normalizedPos),
            explanationBn = "$pureWord = $normalizedPos (${entry.meaning})" + errataSuffix(entry)
        )
    }

    private fun buildSpellingQuestion(entry: VocabEntry, random: Random): VocabQuizQuestion? {
        val target = entry.word.trim().substringBefore("—").trim()
        if (target.length < 5 || !target.all { it.isLetter() || it == '-' || it == ' ' }) return null
        val misspellings = generateMisspellings(target, random)
        if (misspellings.size < 3) return null
        val options = (misspellings + target).shuffled(random)
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.SPELLING_CHECK,
            badgeBn = "সঠিক বানান",
            promptText = "নিচের কোন বানানটি সঠিক?",
            displayHead = "অর্থ: ${entry.meaning}",
            options = options,
            correctIndex = options.indexOf(target),
            explanationBn = "সঠিক বানান: $target = ${entry.meaning}" + errataSuffix(entry)
        )
    }

    private fun buildMeaningQuestion(
        entry: VocabEntry,
        distractorSource: List<VocabEntry>,
        random: Random
    ): VocabQuizQuestion {
        val distractors = distractorSource
            .filter { it.id != entry.id && !it.meaning.equals(entry.meaning, ignoreCase = true) }
            .shuffled(random)
            .map { it.meaning }
            .distinct()
            .take(3)
        val options = (distractors + entry.meaning).shuffled(random)
        return VocabQuizQuestion(
            entry = entry,
            kind = VocabQuizKind.MEANING_BN,
            badgeBn = "শব্দার্থ • ${entry.category}",
            promptText = "সঠিক বাংলা অর্থ নির্বাচন করুন:",
            displayHead = entry.word,
            options = options,
            correctIndex = options.indexOf(entry.meaning).coerceAtLeast(0),
            explanationBn = baseExplanation(entry)
        )
    }

    private fun cleanCorrectedPhrase(entry: VocabEntry): String {
        val err = entry.errata.trim()
        if (err.startsWith("সঠিক:") && !err.contains(",")) {
            val correction = err.removePrefix("সঠিক:").trim()
            if (correction.isNotBlank() && correction.all { it.code < 128 }) {
                val baseWords = entry.word.trim().split(" ")
                val corrWords = correction.split(" ")
                // Use correction directly when it represents a complete phrase
                if (corrWords.size >= 2 || baseWords.size == 1) return correction
            }
        }
        return entry.word.trim()
    }

    private fun errataSuffix(entry: VocabEntry): String =
        if (entry.errata.isNotBlank()) "\nসংশোধনী: ${entry.errata}" else ""

    fun generateMisspellings(word: String, random: Random = Random.Default): List<String> {
        val candidates = linkedSetOf<String>()
        val lower = word.lowercase()

        fun addIfDifferent(w: String) {
            val formatted = if (word.first().isUpperCase() && w.isNotEmpty()) {
                w.replaceFirstChar { it.uppercaseChar() }
            } else {
                w
            }
            if (!formatted.equals(word, ignoreCase = true) && formatted.length >= 4) {
                candidates.add(formatted)
            }
        }

        // Pattern swaps common in BD admission spelling MCQs
        val swaps = listOf(
            "ie" to "ei", "ei" to "ie",
            "ent" to "ant", "ant" to "ent",
            "ence" to "ance", "ance" to "ence",
            "able" to "ible", "ible" to "able",
            "ise" to "ize", "ize" to "ise",
            "sc" to "s", "cc" to "c", "tt" to "t",
            "rr" to "r", "ll" to "l", "ss" to "s", "mm" to "m", "nn" to "n",
            "ea" to "ae", "ou" to "uo", "tion" to "sion", "sion" to "tion",
            "ph" to "f", "ck" to "k"
        )
        for ((from, to) in swaps) {
            if (lower.contains(from)) {
                addIfDifferent(lower.replaceFirst(from, to))
            }
        }

        // Double a single middle consonant
        for (i in 1 until lower.length - 1) {
            val ch = lower[i]
            if (ch in "bcdfglmnpqrst" && lower[i - 1] != ch && lower[i + 1] != ch) {
                addIfDifferent(lower.substring(0, i + 1) + ch + lower.substring(i + 1))
                break
            }
        }

        // Swap two adjacent middle letters
        for (i in 1 until lower.length - 2) {
            if (lower[i] != lower[i + 1]) {
                val chars = lower.toCharArray()
                val tmp = chars[i]
                chars[i] = chars[i + 1]
                chars[i + 1] = tmp
                addIfDifferent(String(chars))
            }
        }

        // Replace one vowel with a confusing vowel
        val vowelSwap = mapOf('a' to 'e', 'e' to 'a', 'i' to 'e', 'o' to 'u', 'u' to 'o')
        for (i in 1 until lower.length - 1) {
            val repl = vowelSwap[lower[i]]
            if (repl != null) {
                addIfDifferent(lower.substring(0, i) + repl + lower.substring(i + 1))
            }
        }

        // Drop a middle letter as fallback
        if (candidates.size < 3 && lower.length > 4) {
            val mid = lower.length / 2
            addIfDifferent(lower.removeRange(mid, mid + 1))
            addIfDifferent(lower.removeRange(mid - 1, mid))
        }

        return candidates.toList().shuffled(random).take(3)
    }
}
