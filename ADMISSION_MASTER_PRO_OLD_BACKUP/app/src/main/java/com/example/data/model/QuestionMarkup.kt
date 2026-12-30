package com.example.data.model

/**
 * Pure Kotlin helper for lossless storage & extraction of rich question content
 * (reading passages/উদ্দীপক before or after the question, inline underline/bold/italic markup,
 * punctuation fidelity, and extensible subject/Unit-B/Unit-D section metadata)
 * within the existing Firestore schema (`text` <= 2000, `explanation` <= 3000, `tags` <= 15).
 */
data class ExtractedQuestionParts(
    val passageTitle: String,
    val passage: String,
    val stem: String,
    val passagePosition: String = "before" // "before" or "after"
)

data class EncodedQuestionFields(
    val text: String,
    val explanation: String,
    val tags: List<String>
)

object QuestionMarkup {
    const val TAG_SEQ_PREFIX = "seq:"
    const val TAG_SECTION_PREFIX = "sec:"
    const val TAG_SECTION_NUM_PREFIX = "secnum:"
    const val TAG_PASSAGE_GROUP_PREFIX = "pgrp:"
    const val TAG_PASSAGE_POS_PREFIX = "ppos:"
    const val TAG_ELECTIVE_PREFIX = "elec:"

    private const val MAX_TEXT_LEN = 2000
    private const val MAX_EXPLANATION_LEN = 3000
    private const val MAX_TAGS_COUNT = 15

    // Supports optional pos="before"|"after" and optional title="..." in any order
    private val PASSAGE_BLOCK_REGEX = Regex(
        """\[\[PASSAGE([^\]]*)]]\s*([\s\S]*?)\s*\[\[/PASSAGE]]\s*""",
        RegexOption.IGNORE_CASE
    )
    private val PASSAGE_EXT_REGEX = Regex(
        """\[\[PASSAGE_EXT([^\]]*)]]\s*([\s\S]*?)\s*\[\[/PASSAGE_EXT]]\s*""",
        RegexOption.IGNORE_CASE
    )
    private val ATTR_TITLE_REGEX = Regex("""title="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val ATTR_POS_REGEX = Regex("""pos="(before|after)"""", RegexOption.IGNORE_CASE)

    private val HTML_UNDERLINE_ALIASES = listOf(
        Regex("""<\s*ins\b[^>]*>""", RegexOption.IGNORE_CASE) to "<u>",
        Regex("""<\s*/\s*ins\s*>""", RegexOption.IGNORE_CASE) to "</u>",
        Regex("""\[\s*u\s*]""", RegexOption.IGNORE_CASE) to "<u>",
        Regex("""\[\s*/\s*u\s*]""", RegexOption.IGNORE_CASE) to "</u>",
        Regex("""<\s*u\b[^>]*>""", RegexOption.IGNORE_CASE) to "<u>",
        Regex("""<\s*/\s*u\s*>""", RegexOption.IGNORE_CASE) to "</u>",
        Regex("""<\s*strong\b[^>]*>""", RegexOption.IGNORE_CASE) to "<b>",
        Regex("""<\s*/\s*strong\s*>""", RegexOption.IGNORE_CASE) to "</b>",
        Regex("""<\s*b\b[^>]*>""", RegexOption.IGNORE_CASE) to "<b>",
        Regex("""<\s*/\s*b\s*>""", RegexOption.IGNORE_CASE) to "</b>",
        Regex("""<\s*em\b[^>]*>""", RegexOption.IGNORE_CASE) to "<i>",
        Regex("""<\s*/\s*em\s*>""", RegexOption.IGNORE_CASE) to "</i>",
        Regex("""<\s*i\b[^>]*>""", RegexOption.IGNORE_CASE) to "<i>",
        Regex("""<\s*/\s*i\s*>""", RegexOption.IGNORE_CASE) to "</i>",
        Regex("""<\s*br\s*/?\s*>""", RegexOption.IGNORE_CASE) to "\n"
    )
    private val INLINE_TAGS_STRIP_REGEX = Regex(
        """</?(?:u|b|i|em|strong|ins|span|p)\b[^>]*>|\[/?[ubi]]""",
        RegexOption.IGNORE_CASE
    )
    // Matches __word or phrase__ while NEVER touching fill-in-the-blank lines like ____ or _____
    private val DOUBLE_UNDERSCORE_INLINE_REGEX = Regex("""(?<!_)__([^_\n](?:[^\n]*?[^_\n])?)__(?!_)""")

    /** Normalizes `<ins>`, `[u]`, `<strong>`, `<em>`, `<br>` and `__word__` into canonical `<u>`/`<b>`/`<i>` markup. */
    fun normalizeInlineMarkup(raw: String): String {
        if (raw.isBlank()) return ""
        var s = raw
        for ((pattern, replacement) in HTML_UNDERLINE_ALIASES) {
            s = pattern.replace(s, replacement)
        }
        // Convert inline __word__ (not blank lines like _____) into <u>word</u>
        s = DOUBLE_UNDERSCORE_INLINE_REGEX.replace(s) { m ->
            val inner = m.groupValues[1]
            if (inner.isBlank() || inner.all { it == '_' || it == ' ' }) m.value else "<u>$inner</u>"
        }
        return s.trim()
    }

    fun normalizePassagePosition(raw: String?): String =
        if (raw?.trim()?.equals("after", ignoreCase = true) == true ||
            raw?.trim() == "পরে"
        ) "after" else "before"

    /** Strips passage tags and inline formatting markup for plain-text search, previews, or fingerprints. */
    fun stripMarkupForPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        var s = PASSAGE_BLOCK_REGEX.replace(raw, "")
        s = PASSAGE_EXT_REGEX.replace(s, "")
        s = INLINE_TAGS_STRIP_REGEX.replace(s, "")
        s = DOUBLE_UNDERSCORE_INLINE_REGEX.replace(s) { m -> m.groupValues[1] }
        return s.replace(Regex("[ \t]+"), " ").trim()
    }

    /** Checks whether a string contains any underline marker (`<u>`, `[u]`, `<ins>`, or inline `__word__`). */
    fun hasUnderlineMarkup(raw: String): Boolean {
        if (raw.isBlank()) return false
        return raw.contains("<u>", ignoreCase = true) ||
            raw.contains("[u]", ignoreCase = true) ||
            raw.contains("<ins", ignoreCase = true) ||
            DOUBLE_UNDERSCORE_INLINE_REGEX.containsMatchIn(raw)
    }

    /** Extracts passage title, passage body, placement (`before`/`after`), and clean question stem. */
    fun extractFromQuestionFields(rawText: String, rawExplanation: String = ""): ExtractedQuestionParts {
        val textMatch = PASSAGE_BLOCK_REGEX.find(rawText)
        if (textMatch != null) {
            val attrs = textMatch.groupValues[1]
            val title = ATTR_TITLE_REGEX.find(attrs)?.groupValues?.get(1)?.trim().orEmpty()
            val pos = normalizePassagePosition(ATTR_POS_REGEX.find(attrs)?.groupValues?.get(1))
            val passage = textMatch.groupValues[2].trim()
            val stem = rawText.removeRange(textMatch.range).trim()
            return ExtractedQuestionParts(
                passageTitle = title,
                passage = passage,
                stem = stem.ifBlank { rawText.trim() },
                passagePosition = pos
            )
        }
        val extMatch = PASSAGE_EXT_REGEX.find(rawExplanation)
        if (extMatch != null) {
            val attrs = extMatch.groupValues[1]
            val title = ATTR_TITLE_REGEX.find(attrs)?.groupValues?.get(1)?.trim().orEmpty()
            val pos = normalizePassagePosition(ATTR_POS_REGEX.find(attrs)?.groupValues?.get(1))
            val passage = extMatch.groupValues[2].trim()
            return ExtractedQuestionParts(
                passageTitle = title,
                passage = passage,
                stem = rawText.trim(),
                passagePosition = pos
            )
        }
        return ExtractedQuestionParts(passageTitle = "", passage = "", stem = rawText.trim(), passagePosition = "before")
    }

    /** Strips any overflow passage block stored inside `explanation` so users only see the real explanation. */
    fun cleanExplanation(rawExplanation: String): String {
        if (rawExplanation.isBlank()) return ""
        return PASSAGE_EXT_REGEX.replace(rawExplanation, "").trim()
    }

    /**
     * Encodes `passageTitle`, `passage`, `passagePosition`, `stem`, `explanation`, and section tags cleanly
     * within Firestore rule length limits (`text` <= 2000, `explanation` <= 3000, `tags` <= 15).
     * Never clips the question stem when a passage is long — overflows the passage into `explanation`.
     */
    fun encodeQuestionFields(
        stem: String,
        passage: String,
        passageTitle: String,
        explanation: String,
        baseTags: List<String>,
        seqIndex: Int? = null,
        section: String = "",
        sectionNumber: Int? = null,
        passageGroup: String = "",
        passagePosition: String = "before",
        electiveGroup: Boolean = false
    ): EncodedQuestionFields {
        val normStem = normalizeInlineMarkup(stem)
        val normPassage = normalizeInlineMarkup(passage)
        val normPos = normalizePassagePosition(passagePosition)
        val cleanTitle = passageTitle.replace("\"", "'").replace("]]", "").trim().take(140)
        val normExplanation = normalizeInlineMarkup(cleanExplanation(explanation))

        var finalText = normStem
        var finalExp = normExplanation

        if (normPassage.isNotBlank()) {
            val attrs = buildString {
                if (normPos == "after") append(""" pos="after"""")
                if (cleanTitle.isNotBlank()) append(""" title="$cleanTitle"""")
            }
            val openTag = "[[PASSAGE$attrs]]"
            val candidateText = "$openTag\n$normPassage\n[[/PASSAGE]]\n$normStem"
            if (candidateText.length <= MAX_TEXT_LEN) {
                finalText = candidateText
            } else {
                // Keep the ENTIRE question stem untouched in `text`, overflow passage into `explanation`.
                val extOpenTag = "[[PASSAGE_EXT$attrs]]"
                val overhead = extOpenTag.length + "\n\n[[/PASSAGE_EXT]]\n".length + normExplanation.length
                val allowedPassageLen = (MAX_EXPLANATION_LEN - overhead).coerceAtLeast(250)
                val safePassage = if (normPassage.length > allowedPassageLen) {
                    normPassage.take(allowedPassageLen)
                } else {
                    normPassage
                }
                finalExp = "$extOpenTag\n$safePassage\n[[/PASSAGE_EXT]]" +
                    if (normExplanation.isNotBlank()) "\n$normExplanation" else ""
            }
        }

        val cleanedExistingTags = baseTags.filterNot { isInternalTag(it) }
        val internalTags = buildList {
            if (seqIndex != null) add("$TAG_SEQ_PREFIX%05d".format(seqIndex.coerceAtLeast(0)))
            val cleanSec = section.trim().take(60)
            if (cleanSec.isNotBlank()) add("$TAG_SECTION_PREFIX$cleanSec")
            if (sectionNumber != null && sectionNumber > 0) add("$TAG_SECTION_NUM_PREFIX$sectionNumber")
            val cleanPgrp = passageGroup.trim().take(40)
            if (cleanPgrp.isNotBlank()) add("$TAG_PASSAGE_GROUP_PREFIX$cleanPgrp")
            if (normPos == "after") add("${TAG_PASSAGE_POS_PREFIX}after")
            if (electiveGroup) add("${TAG_ELECTIVE_PREFIX}1")
        }

        val mergedTags = (internalTags + cleanedExistingTags).distinct().take(MAX_TAGS_COUNT)
        return EncodedQuestionFields(
            text = finalText.take(MAX_TEXT_LEN),
            explanation = finalExp.take(MAX_EXPLANATION_LEN),
            tags = mergedTags
        )
    }

    fun isInternalTag(tag: String): Boolean =
        tag.startsWith(TAG_SEQ_PREFIX) ||
            tag.startsWith(TAG_SECTION_PREFIX) ||
            tag.startsWith(TAG_SECTION_NUM_PREFIX) ||
            tag.startsWith(TAG_PASSAGE_GROUP_PREFIX) ||
            tag.startsWith(TAG_PASSAGE_POS_PREFIX) ||
            tag.startsWith(TAG_ELECTIVE_PREFIX)

    /** Resolves a display title in Bengali for any subject/section key (Unit B, Unit D, or custom). */
    fun sectionDisplayTitleBn(rawSectionOrSubject: String): String {
        val clean = rawSectionOrSubject.trim()
        return when (clean.uppercase()) {
            "BANGLA", "BENGALI", "BAN", "বাংলা" -> "বাংলা"
            "ENGLISH", "ENG", "ইংরেজি", "ইংরাজি" -> "ইংরেজি"
            "GK", "GENERAL KNOWLEDGE", "GENERAL_KNOWLEDGE", "সাধারণ জ্ঞান", "সাধারণজ্ঞান" -> "সাধারণ জ্ঞান"
            "ANALYTICAL", "ANALYTICAL ABILITY", "ANALYTICAL_ABILITY", "ANALYSIS", "বিশ্লেষণ দক্ষতা", "বিশ্লেষণমূলক দক্ষতা" -> "বিশ্লেষণ দক্ষতা"
            "MATH", "MATHEMATICS", "গণিত", "সাধারণ গণিত", "উচ্চতর গণিত" -> "গণিত"
            "ECONOMICS", "ECON", "অর্থনীতি" -> "অর্থনীতি"
            "ICT", "আইসিটি", "তথ্য ও যোগাযোগ প্রযুক্তি" -> "তথ্য ও যোগাযোগ প্রযুক্তি"
            "MIXED", "সমন্বিত" -> "সমন্বিত"
            else -> clean.ifBlank { "সমন্বিত" }
        }
    }

    /** Canonical grouping key for subject sections (extensible for Unit B, Unit D, and any custom section). */
    fun canonicalSectionKey(rawSection: String, fallbackSubject: String): String {
        val clean = rawSection.trim().ifBlank { fallbackSubject.trim() }
        return when (clean.uppercase()) {
            "BANGLA", "BENGALI", "BAN", "বাংলা" -> "BANGLA"
            "ENGLISH", "ENG", "ইংরেজি", "ইংরাজি" -> "ENGLISH"
            "GK", "GENERAL KNOWLEDGE", "GENERAL_KNOWLEDGE", "সাধারণ জ্ঞান", "সাধারণজ্ঞান" -> "GK"
            "ANALYTICAL", "ANALYTICAL ABILITY", "ANALYTICAL_ABILITY", "ANALYSIS", "বিশ্লেষণ দক্ষতা", "বিশ্লেষণমূলক দক্ষতা" -> "ANALYTICAL"
            "MATH", "MATHEMATICS", "গণিত", "সাধারণ গণিত", "উচ্চতর গণিত" -> "MATH"
            "ECONOMICS", "ECON", "অর্থনীতি" -> "ECONOMICS"
            "MIXED", "সমন্বিত" -> "MIXED"
            else -> clean.uppercase()
        }
    }

    /** Returns true for D-Unit elective candidate sections (সাধারণ জ্ঞান, গণিত, অর্থনীতি). */
    fun isDUnitElectiveKey(canonicalKey: String): Boolean =
        canonicalKey in setOf("GK", "MATH", "ECONOMICS")
}
