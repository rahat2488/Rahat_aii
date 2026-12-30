package com.example.data.parser

import com.example.data.model.Difficulty
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.data.model.Subject
import com.example.data.model.makeQuestionFingerprint
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

data class ParsedQuestionDraft(
    val text: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String = "",
    val subject: Subject = Subject.MIXED,
    val topic: String = "",
    val dayNumber: Int = 1,
    val source: String = "",
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val tags: List<String> = emptyList(),
    val isDuplicate: Boolean = false,
    val passage: String = "",
    val passageTitle: String = "",
    val section: String = "",
    val sectionNumber: Int? = null,
    val passageGroup: String = "",
    val passagePosition: String = "before",
    val electiveGroup: Boolean = false
) {
    fun fingerprint(): String = makeQuestionFingerprint(text)
}

data class ImportParseResult(
    val drafts: List<ParsedQuestionDraft>,
    val errorsBn: List<String>,
    val fileType: String
)

object ImportParsers {

    fun parseByExtension(
        fileName: String,
        bytes: ByteArray,
        defaultSubject: Subject,
        defaultDay: Int,
        existingFingerprints: Set<String>
    ): ImportParseResult {
        val lower = fileName.lowercase()
        val raw = when {
            lower.endsWith(".json") -> parseJson(bytes.toString(Charsets.UTF_8), defaultSubject, defaultDay, existingFingerprints)
            lower.endsWith(".csv") -> parseCsv(bytes.toString(Charsets.UTF_8), defaultSubject, defaultDay, existingFingerprints)
            lower.endsWith(".pdf") -> parsePdfBytes(bytes, defaultSubject, defaultDay, existingFingerprints)
            else -> parseTxt(bytes.toString(Charsets.UTF_8), defaultSubject, defaultDay, existingFingerprints)
        }
        return raw
    }

    private fun stripJsonMarkdownFences(raw: String): String {
        val cleaned = raw.removePrefix("\uFEFF").trim()
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        val fencedMatch = fenceRegex.find(cleaned)
        if (fencedMatch != null) {
            return fencedMatch.groupValues[1].trim()
        }
        return cleaned
    }

    private fun optFirstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.optString(k)
            if (v.isNotBlank() && v != "null") return v.trim()
        }
        return ""
    }

    private fun parseSubjectFlexible(raw: String, fallback: Subject): Subject {
        val clean = raw.trim()
        if (clean.isEmpty()) return fallback
        return when (clean.uppercase()) {
            "BANGLA", "BENGALI", "বাংলা", "BAN" -> Subject.BANGLA
            "ENGLISH", "ENG", "ইংরেজি", "ইংরাজি" -> Subject.ENGLISH
            "GK", "GENERAL KNOWLEDGE", "GENERAL_KNOWLEDGE", "সাধারণ জ্ঞান", "সাধারণজ্ঞান", "বাংলাদেশ ও আন্তর্জাতিক" -> Subject.GK
            else -> Subject.fromRaw(clean).takeIf { it != Subject.MIXED || clean.equals("MIXED", ignoreCase = true) } ?: fallback
        }
    }

    fun parseJson(
        content: String,
        defaultSubject: Subject,
        defaultDay: Int,
        existingFingerprints: Set<String>
    ): ImportParseResult {
        val drafts = mutableListOf<ParsedQuestionDraft>()
        val errors = mutableListOf<String>()
        val seen = existingFingerprints.toMutableSet()

        try {
            val trimmed = stripJsonMarkdownFences(content)
            val passagesById = mutableMapOf<String, Pair<String, String>>() // id -> (title, body)
            data class RawEntry(
                val obj: JSONObject,
                val sectionLabel: String,
                val sectionSubject: Subject?,
                val sectionPassage: String,
                val sectionPassageTitle: String,
                val sectionPassageGroup: String,
                val sectionPassagePosition: String,
                val sectionElective: Boolean,
                val localIndexInSection: Int,
                val fromSectionedSchema: Boolean
            )
            val entries = mutableListOf<RawEntry>()

            when {
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i)
                        if (obj == null) {
                            errors.add("প্রশ্ন #${i + 1}: বৈধ JSON অবজেক্ট নয়।")
                            continue
                        }
                        entries.add(RawEntry(obj, "", null, "", "", "", "before", false, i + 1, false))
                    }
                }
                trimmed.startsWith("{") -> {
                    val root = JSONObject(trimmed)
                    // Optional top-level "passages" object or array map
                    root.optJSONObject("passages")?.let { pObj ->
                        val keys = pObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val pv = pObj.opt(k)
                            when (pv) {
                                is String -> if (pv.isNotBlank()) passagesById[k] = "" to pv.trim()
                                is JSONObject -> {
                                    val pt = optFirstNonBlank(pv, "title", "passageTitle", "instruction", "heading")
                                    val pb = optFirstNonBlank(pv, "text", "body", "passage", "content", "uddipok")
                                    if (pb.isNotBlank()) passagesById[k] = pt to pb
                                }
                            }
                        }
                    }
                    root.optJSONArray("passages")?.let { pArr ->
                        for (i in 0 until pArr.length()) {
                            val pv = pArr.optJSONObject(i) ?: continue
                            val id = optFirstNonBlank(pv, "id", "group", "key").ifBlank { "p${i + 1}" }
                            val pt = optFirstNonBlank(pv, "title", "passageTitle", "instruction", "heading")
                            val pb = optFirstNonBlank(pv, "text", "body", "passage", "content", "uddipok")
                            if (pb.isNotBlank()) passagesById[id] = pt to pb
                        }
                    }

                    val batchArr = root.optJSONArray("batch")
                        ?: root.optJSONArray("pdfs")
                        ?: root.optJSONArray("papers")
                    val sectionsArr = root.optJSONArray("sections")
                    if (batchArr != null && batchArr.length() > 0) {
                        for (bIdx in 0 until batchArr.length()) {
                            val paperObj = batchArr.optJSONObject(bIdx) ?: continue
                            val paperLabel = optFirstNonBlank(paperObj, "fileName", "title", "name")
                                .ifBlank { "PDF #${bIdx + 1}" }
                            val pSections = paperObj.optJSONArray("sections")
                            if (pSections != null && pSections.length() > 0) {
                                for (sIdx in 0 until pSections.length()) {
                                    val secObj = pSections.optJSONObject(sIdx) ?: continue
                                    val secRawLabel = optFirstNonBlank(secObj, "section", "title", "name", "subject")
                                    val secSubjectRaw = optFirstNonBlank(secObj, "subject", "section", "name", "title")
                                    val secSubject = parseSubjectFlexible(secSubjectRaw, defaultSubject)
                                    val secPassage = optFirstNonBlank(
                                        secObj,
                                        "passage", "readingPassage", "uddipok", "stimulus", "context", "comprehension", "paragraph", "উদ্দীপক"
                                    )
                                    val secPassageTitle = optFirstNonBlank(
                                        secObj,
                                        "passageTitle", "passageHeading", "passageInstruction", "উদ্দীপকের_শিরোনাম"
                                    )
                                    val secPassagePos = QuestionMarkup.normalizePassagePosition(
                                        optFirstNonBlank(secObj, "passagePosition", "passagePlacement", "position")
                                    )
                                    val secElective = secObj.optBoolean("elective", false) ||
                                        secObj.optBoolean("isElective", false) ||
                                        secObj.optBoolean("optional", false) ||
                                        optFirstNonBlank(secObj, "groupType", "type").equals("elective", ignoreCase = true)
                                    val secPgrp = optFirstNonBlank(secObj, "passageGroup", "passageId")
                                        .ifBlank { if (secPassage.isNotBlank()) "p${bIdx + 1}_sec${sIdx + 1}" else "" }
                                    val qArr = secObj.optJSONArray("questions") ?: secObj.optJSONArray("items") ?: continue
                                    for (qIdx in 0 until qArr.length()) {
                                        val qObj = qArr.optJSONObject(qIdx)
                                        if (qObj == null) {
                                            errors.add("$paperLabel / $secRawLabel প্রশ্ন #${qIdx + 1}: বৈধ JSON অবজেক্ট নয়।")
                                            continue
                                        }
                                        entries.add(
                                            RawEntry(
                                                obj = qObj,
                                                sectionLabel = secRawLabel,
                                                sectionSubject = secSubject,
                                                sectionPassage = secPassage,
                                                sectionPassageTitle = secPassageTitle,
                                                sectionPassageGroup = secPgrp,
                                                sectionPassagePosition = secPassagePos,
                                                sectionElective = secElective,
                                                localIndexInSection = qIdx + 1,
                                                fromSectionedSchema = true
                                            )
                                        )
                                    }
                                }
                            } else {
                                val pQuestions = paperObj.optJSONArray("questions") ?: paperObj.optJSONArray("items") ?: continue
                                for (qIdx in 0 until pQuestions.length()) {
                                    val obj = pQuestions.optJSONObject(qIdx) ?: continue
                                    entries.add(RawEntry(obj, "", null, "", "", "", "before", false, qIdx + 1, false))
                                }
                            }
                        }
                    } else if (sectionsArr != null && sectionsArr.length() > 0) {
                        for (sIdx in 0 until sectionsArr.length()) {
                            val secObj = sectionsArr.optJSONObject(sIdx) ?: continue
                            val secRawLabel = optFirstNonBlank(secObj, "section", "title", "name", "subject")
                            val secSubjectRaw = optFirstNonBlank(secObj, "subject", "section", "name", "title")
                            val secSubject = parseSubjectFlexible(secSubjectRaw, defaultSubject)
                            val secPassage = optFirstNonBlank(
                                secObj,
                                "passage", "readingPassage", "uddipok", "stimulus", "context", "comprehension", "paragraph", "উদ্দীপক"
                            )
                            val secPassageTitle = optFirstNonBlank(
                                secObj,
                                "passageTitle", "passageHeading", "passageInstruction", "উদ্দীপকের_শিরোনাম"
                            )
                            val secPassagePos = QuestionMarkup.normalizePassagePosition(
                                optFirstNonBlank(secObj, "passagePosition", "passagePlacement", "position")
                            )
                            val secElective = secObj.optBoolean("elective", false) ||
                                secObj.optBoolean("isElective", false) ||
                                secObj.optBoolean("optional", false) ||
                                optFirstNonBlank(secObj, "groupType", "type").equals("elective", ignoreCase = true)
                            val secPgrp = optFirstNonBlank(secObj, "passageGroup", "passageId")
                                .ifBlank { if (secPassage.isNotBlank()) "sec${sIdx + 1}_p1" else "" }
                            val qArr = secObj.optJSONArray("questions") ?: secObj.optJSONArray("items") ?: continue
                            for (qIdx in 0 until qArr.length()) {
                                val qObj = qArr.optJSONObject(qIdx)
                                if (qObj == null) {
                                    errors.add("সেকশন ${secRawLabel.ifBlank { "#${sIdx + 1}" }} প্রশ্ন #${qIdx + 1}: বৈধ JSON অবজেক্ট নয়।")
                                    continue
                                }
                                entries.add(
                                    RawEntry(
                                        obj = qObj,
                                        sectionLabel = secRawLabel,
                                        sectionSubject = secSubject,
                                        sectionPassage = secPassage,
                                        sectionPassageTitle = secPassageTitle,
                                        sectionPassageGroup = secPgrp,
                                        sectionPassagePosition = secPassagePos,
                                        sectionElective = secElective,
                                        localIndexInSection = qIdx + 1,
                                        fromSectionedSchema = true
                                    )
                                )
                            }
                        }
                    } else {
                        val arr = when {
                            root.has("questions") -> root.getJSONArray("questions")
                            root.has("items") -> root.getJSONArray("items")
                            else -> JSONArray().put(root)
                        }
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i)
                            if (obj == null) {
                                errors.add("প্রশ্ন #${i + 1}: বৈধ JSON অবজেক্ট নয়।")
                                continue
                            }
                            entries.add(RawEntry(obj, "", null, "", "", "", "before", false, i + 1, false))
                        }
                    }
                }
                else -> {
                    errors.add("JSON ফরম্যাট সঠিক নয়: [ অথবা { দিয়ে শুরু হতে হবে।")
                    return ImportParseResult(emptyList(), errors, "JSON")
                }
            }

            // Track last passage per passageGroup so questions sharing a group inherit full passage seamlessly
            val groupPassageCache = mutableMapOf<String, Pair<String, String>>() // pgrp -> (title, body)
            val sectionCounters = mutableMapOf<String, Int>()

            for ((i, entry) in entries.withIndex()) {
                val obj = entry.obj
                val rawText = optFirstNonBlank(obj, "text", "question", "q")
                if (rawText.isBlank()) {
                    errors.add("প্রশ্ন #${i + 1}: প্রশ্নের মূল লেখা (text/question) পাওয়া যায়নি।")
                    continue
                }

                val optsArray = obj.optJSONArray("options")
                val optA = QuestionMarkup.normalizeInlineMarkup(
                    optFirstNonBlank(obj, "optionA", "a").ifBlank { optsArray?.optString(0).orEmpty() }
                )
                val optB = QuestionMarkup.normalizeInlineMarkup(
                    optFirstNonBlank(obj, "optionB", "b").ifBlank { optsArray?.optString(1).orEmpty() }
                )
                val optC = QuestionMarkup.normalizeInlineMarkup(
                    optFirstNonBlank(obj, "optionC", "c").ifBlank { optsArray?.optString(2).orEmpty() }
                )
                val optD = QuestionMarkup.normalizeInlineMarkup(
                    optFirstNonBlank(obj, "optionD", "d").ifBlank { optsArray?.optString(3).orEmpty() }
                )

                if (optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                    errors.add("প্রশ্ন #${i + 1}: ৪টি অপশন (A, B, C, D) সম্পূর্ণ নয়।")
                    continue
                }

                val ansRaw = when {
                    obj.has("correctIndex") -> obj.opt("correctIndex")?.toString()
                    obj.has("answerIndex") -> obj.opt("answerIndex")?.toString()
                    obj.has("answer") -> obj.opt("answer")?.toString()
                    obj.has("ans") -> obj.opt("ans")?.toString()
                    else -> "0"
                }
                val correctIdx = parseCorrectIndex(ansRaw, listOf(optA, optB, optC, optD))

                val rawSub = optFirstNonBlank(obj, "subject")
                val subject = if (rawSub.isNotBlank()) {
                    parseSubjectFlexible(rawSub, entry.sectionSubject ?: defaultSubject)
                } else {
                    entry.sectionSubject ?: defaultSubject
                }

                val rawSection = optFirstNonBlank(obj, "section", "sectionTitle").ifBlank { entry.sectionLabel }
                val canonicalSec = QuestionMarkup.canonicalSectionKey(rawSection, subject.name)
                val secDisplay = QuestionMarkup.sectionDisplayTitleBn(rawSection.ifBlank { subject.name })
                val nextInSec = (sectionCounters[canonicalSec] ?: 0) + 1
                sectionCounters[canonicalSec] = nextInSec

                val explicitSecNum = when {
                    obj.has("sectionNumber") -> obj.optInt("sectionNumber", 0).takeIf { it > 0 }
                    obj.has("questionNumber") -> obj.optInt("questionNumber", 0).takeIf { it > 0 }
                    obj.has("number") -> obj.optInt("number", 0).takeIf { it > 0 }
                    obj.has("sl") -> obj.optInt("sl", 0).takeIf { it > 0 }
                    obj.has("serial") -> obj.optInt("serial", 0).takeIf { it > 0 }
                    entry.fromSectionedSchema -> entry.localIndexInSection
                    else -> null
                }

                // Extract passage (inline inside text, explicit field, referenced passageId, or cached passageGroup)
                val extractedInline = QuestionMarkup.extractFromQuestionFields(rawText, "")
                val passageGroup = optFirstNonBlank(obj, "passageGroup", "passageId", "groupId")
                    .ifBlank { entry.sectionPassageGroup }
                var passageBody = optFirstNonBlank(
                    obj,
                    "passage", "readingPassage", "uddipok", "stimulus", "context", "comprehension", "paragraph", "উদ্দীপক"
                ).ifBlank { extractedInline.passage }.ifBlank { entry.sectionPassage }
                var passageTitle = optFirstNonBlank(
                    obj,
                    "passageTitle", "passageHeading", "passageInstruction", "উদ্দীপকের_শিরোনাম"
                ).ifBlank { extractedInline.passageTitle }.ifBlank { entry.sectionPassageTitle }

                if (passageBody.isBlank() && passageGroup.isNotBlank()) {
                    val ref = passagesById[passageGroup] ?: groupPassageCache[passageGroup]
                    if (ref != null) {
                        if (passageTitle.isBlank()) passageTitle = ref.first
                        passageBody = ref.second
                    }
                } else if (passageBody.isNotBlank() && passageGroup.isNotBlank()) {
                    groupPassageCache[passageGroup] = passageTitle to passageBody
                }

                val normStem = QuestionMarkup.normalizeInlineMarkup(extractedInline.stem)
                val normPassage = QuestionMarkup.normalizeInlineMarkup(passageBody)
                val normPassageTitle = passageTitle.trim()
                val passagePosRaw = optFirstNonBlank(obj, "passagePosition", "passagePlacement", "position")
                val resolvedPassagePos = when {
                    passagePosRaw.isNotBlank() -> QuestionMarkup.normalizePassagePosition(passagePosRaw)
                    extractedInline.passage.isNotBlank() -> extractedInline.passagePosition
                    else -> entry.sectionPassagePosition
                }
                val isElective = obj.optBoolean("elective", false) ||
                    obj.optBoolean("isElective", false) ||
                    obj.optBoolean("optional", false) ||
                    entry.sectionElective

                val day = obj.optInt("dayNumber", obj.optInt("day", defaultDay)).coerceIn(0, 22)
                val explanation = QuestionMarkup.normalizeInlineMarkup(optFirstNonBlank(obj, "explanation", "exp"))
                val topic = optFirstNonBlank(obj, "topic")
                val source = optFirstNonBlank(obj, "source")
                val diff = Difficulty.fromRaw(obj.optString("difficulty"))
                val tags = mutableListOf<String>()
                obj.optJSONArray("tags")?.let { ta ->
                    for (j in 0 until minOf(ta.length(), 15)) {
                        val t = ta.optString(j).trim()
                        if (t.isNotEmpty()) tags.add(t)
                    }
                }

                val fp = makeQuestionFingerprint(normStem)
                val isDup = !seen.add(fp)
                drafts.add(
                    ParsedQuestionDraft(
                        text = normStem,
                        optionA = optA,
                        optionB = optB,
                        optionC = optC,
                        optionD = optD,
                        correctIndex = correctIdx,
                        explanation = explanation,
                        subject = subject,
                        topic = topic,
                        dayNumber = day,
                        source = source,
                        difficulty = diff,
                        tags = tags,
                        isDuplicate = isDup,
                        passage = normPassage,
                        passageTitle = normPassageTitle,
                        section = secDisplay,
                        sectionNumber = explicitSecNum ?: nextInSec,
                        passageGroup = passageGroup,
                        passagePosition = resolvedPassagePos,
                        electiveGroup = isElective
                    )
                )
            }
        } catch (e: Exception) {
            errors.add("JSON পার্স ত্রুটি: ${e.message ?: "অজানা ত্রুটি"}")
        }

        return ImportParseResult(drafts, errors, "JSON")
    }

    fun parseCsv(
        content: String,
        defaultSubject: Subject,
        defaultDay: Int,
        existingFingerprints: Set<String>
    ): ImportParseResult {
        val drafts = mutableListOf<ParsedQuestionDraft>()
        val errors = mutableListOf<String>()
        val seen = existingFingerprints.toMutableSet()

        val lines = content.removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return ImportParseResult(emptyList(), listOf("CSV ফাইলটি খালি।"), "CSV")
        }

        val startIdx = if (lines.first().lowercase().contains("question") || lines.first().lowercase().contains("text")) 1 else 0
        for (idx in startIdx until lines.size) {
            val lineNo = idx + 1
            val cols = splitCsvLine(lines[idx])
            if (cols.size < 6) {
                errors.add("লাইন $lineNo: কমপক্ষে ৬টি কলাম প্রয়োজন (প্রশ্ন, A, B, C, D, উত্তর)। পাওয়া গেছে ${cols.size}টি।")
                continue
            }
            val text = cols[0].trim()
            val optA = cols[1].trim()
            val optB = cols[2].trim()
            val optC = cols[3].trim()
            val optD = cols[4].trim()
            if (text.isBlank() || optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                errors.add("লাইন $lineNo: প্রশ্ন বা কোনো অপশন ফাঁকা রয়েছে।")
                continue
            }
            val correctIdx = parseCorrectIndex(cols[5].trim(), listOf(optA, optB, optC, optD))
            val explanation = cols.getOrNull(6)?.trim().orEmpty()
            val subject = cols.getOrNull(7)?.trim()?.takeIf { it.isNotEmpty() }?.let { Subject.fromRaw(it) } ?: defaultSubject
            val topic = cols.getOrNull(8)?.trim().orEmpty()
            val day = cols.getOrNull(9)?.trim()?.toIntOrNull()?.coerceIn(0, 22) ?: defaultDay
            val source = cols.getOrNull(10)?.trim().orEmpty()
            val fp = makeQuestionFingerprint(text)
            val isDup = !seen.add(fp)
            drafts.add(
                ParsedQuestionDraft(
                    text = text,
                    optionA = optA,
                    optionB = optB,
                    optionC = optC,
                    optionD = optD,
                    correctIndex = correctIdx,
                    explanation = explanation,
                    subject = subject,
                    topic = topic,
                    dayNumber = day,
                    source = source,
                    isDuplicate = isDup
                )
            )
        }
        return ImportParseResult(drafts, errors, "CSV")
    }

    fun parseTxt(
        content: String,
        defaultSubject: Subject,
        defaultDay: Int,
        existingFingerprints: Set<String>
    ): ImportParseResult {
        val drafts = mutableListOf<ParsedQuestionDraft>()
        val errors = mutableListOf<String>()
        val seen = existingFingerprints.toMutableSet()

        val cleaned = content.removePrefix("\uFEFF").replace("\r\n", "\n")
        val blocks = cleaned.split(Regex("\n\\s*\n+")).map { it.trim() }.filter { it.isNotBlank() }

        for ((bIdx, block) in blocks.withIndex()) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) {
                if (bIdx > 0 || lines.any { it.contains("?") || it.contains("?") }) {
                    errors.add("ব্লক #${bIdx + 1}: যথেষ্ট লাইন নেই (প্রশ্ন + ৪টি অপশন + উত্তর প্রয়োজন)।")
                }
                continue
            }
            val qLine = lines.first().replace(Regex("^(\\d+|[০-৯]+)[.)]\\s*"), "").trim()
            val optMap = mutableMapOf<Int, String>()
            var ansRaw: String? = null
            var explanation = ""

            for (l in lines.drop(1)) {
                val optMatch = Regex("^([A-Da-dক-ঘ])[).:\\s]+(.+)$").find(l)
                val ansMatch = Regex("^(?:Ans|Answer|Correct|উত্তর)[:\\s\\-–—]+(.+)$", RegexOption.IGNORE_CASE).find(l)
                val expMatch = Regex("^(?:Exp|Explanation|ব্যাখ্যা)[:\\s\\-–—]+(.+)$", RegexOption.IGNORE_CASE).find(l)
                when {
                    ansMatch != null -> ansRaw = ansMatch.groupValues[1].trim()
                    expMatch != null -> explanation = expMatch.groupValues[1].trim()
                    optMatch != null -> {
                        val key = letterToIndex(optMatch.groupValues[1])
                        if (key in 0..3) optMap[key] = optMatch.groupValues[2].trim()
                    }
                }
            }

            if (optMap.size < 4) {
                errors.add("ব্লক #${bIdx + 1}: '${qLine.take(36)}...' — ৪টি অপশন (A–D বা ক–ঘ) শনাক্ত হয়নি (পাওয়া গেছে ${optMap.size}টি)।")
                continue
            }
            val opts = listOf(optMap[0]!!, optMap[1]!!, optMap[2]!!, optMap[3]!!)
            val correctIdx = parseCorrectIndex(ansRaw, opts)
            val fp = makeQuestionFingerprint(qLine)
            val isDup = !seen.add(fp)
            drafts.add(
                ParsedQuestionDraft(
                    text = qLine,
                    optionA = opts[0],
                    optionB = opts[1],
                    optionC = opts[2],
                    optionD = opts[3],
                    correctIndex = correctIdx,
                    explanation = explanation,
                    subject = defaultSubject,
                    dayNumber = defaultDay,
                    isDuplicate = isDup
                )
            )
        }
        return ImportParseResult(drafts, errors, "TXT")
    }

    /**
     * Pure-Kotlin PDF text extractor supporting FlateDecode streams, ToUnicode CMaps (Bangla/English UTF-16BE),
     * and BT..ET Tj/TJ operators. Results are always sent to the Review & Edit step before saving.
     */
    fun parsePdfBytes(
        bytes: ByteArray,
        defaultSubject: Subject,
        defaultDay: Int,
        existingFingerprints: Set<String>
    ): ImportParseResult {
        return try {
            val extracted = extractPdfText(bytes)
            if (extracted.isBlank()) {
                ImportParseResult(
                    drafts = emptyList(),
                    errorsBn = listOf(
                        "PDF থেকে পাঠযোগ্য টেক্সট পাওয়া যায়নি (সম্ভবত স্ক্যান করা ইমেজ PDF)। দয়া করে টেক্সট-ভিত্তিক PDF, JSON, CSV বা TXT ফাইল আপলোড করুন।"
                    ),
                    fileType = "PDF"
                )
            } else {
                val res = parseTxt(extracted, defaultSubject, defaultDay, existingFingerprints)
                val noteErrors = if (res.drafts.isEmpty()) {
                    listOf("PDF টেক্সট পাওয়া গেছে (${extracted.length} অক্ষর), কিন্তু প্রশ্ন-অপশন ফরম্যাটে (1. প্রশ্ন / A) .. / উত্তর: A) মেলেনি।") + res.errorsBn
                } else {
                    res.errorsBn
                }
                res.copy(errorsBn = noteErrors, fileType = "PDF")
            }
        } catch (e: Exception) {
            ImportParseResult(
                drafts = emptyList(),
                errorsBn = listOf("PDF পার্সিং ত্রুটি: ${e.message ?: "অসমর্থিত PDF ফরম্যাট"}"),
                fileType = "PDF"
            )
        }
    }

    private fun extractPdfText(pdfBytes: ByteArray): String {
        val rawLatin = pdfBytes.toString(Charsets.ISO_8859_1)
        val cmaps = mutableMapOf<Int, Map<Int, String>>()

        // Parse numbered objects for ToUnicode CMaps
        val objRegex = Regex("""(\d+)\s+0\s+obj\b([\s\S]*?)endobj""")
        val objs = mutableMapOf<Int, String>()
        for (m in objRegex.findAll(rawLatin)) {
            objs[m.groupValues[1].toIntOrNull() ?: continue] = m.groupValues[2]
        }

        fun decompressObjStream(objBody: String): String {
            val sStart = objBody.indexOf("stream")
            if (sStart < 0) return ""
            var dataStart = sStart + 6
            if (dataStart < objBody.length && objBody[dataStart] == '\r') dataStart++
            if (dataStart < objBody.length && objBody[dataStart] == '\n') dataStart++
            val sEnd = objBody.indexOf("endstream", dataStart)
            if (sEnd <= dataStart) return ""
            var endTrim = sEnd
            if (endTrim > dataStart && objBody[endTrim - 1] == '\n') endTrim--
            if (endTrim > dataStart && objBody[endTrim - 1] == '\r') endTrim--
            val slice = objBody.substring(dataStart, endTrim).toByteArray(Charsets.ISO_8859_1)
            return if (objBody.substring(0, sStart).contains("/FlateDecode")) {
                inflateBytes(slice).toString(Charsets.ISO_8859_1)
            } else {
                slice.toString(Charsets.ISO_8859_1)
            }
        }

        for ((num, body) in objs) {
            val dec = decompressObjStream(body)
            if (dec.contains("beginbfchar") || dec.contains("beginbfrange")) {
                val cm = parseCMap(dec)
                if (cm.isNotEmpty()) cmaps[num] = cm
            }
        }

        val combinedMap = mutableMapOf<Int, String>()
        cmaps.values.forEach { combinedMap.putAll(it) }

        val sb = StringBuilder()
        for ((_, body) in objs) {
            val dec = decompressObjStream(body)
            if (!dec.contains("BT") || !dec.contains("ET")) continue
            val btRegex = Regex("""BT([\s\S]*?)ET""")
            val strRegex = Regex("""<([0-9A-Fa-f]+)>|\(((?:\\.|[^\\()])*)\)""")
            for (bt in btRegex.findAll(dec)) {
                val block = bt.groupValues[1]
                for (sm in strRegex.findAll(block)) {
                    val hex = sm.groupValues[1]
                    val lit = sm.groupValues[2]
                    if (hex.isNotEmpty()) {
                        val decoded = decodeHexPdfString(hex, combinedMap)
                        if (decoded.isNotEmpty()) sb.append(decoded)
                    } else if (lit.isNotEmpty()) {
                        sb.append(unescapePdfLiteral(lit))
                    }
                }
                sb.append('\n')
            }
        }
        return sb.toString()
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun inflateBytes(data: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(data)
        val out = ByteArrayOutputStream(data.size * 2)
        val buf = ByteArray(4096)
        return try {
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, count)
                }
            }
            out.toByteArray()
        } catch (_: Exception) {
            data
        } finally {
            inflater.end()
        }
    }

    private fun parseCMap(cmapText: String): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        for (m in Regex("""beginbfchar([\s\S]*?)endbfchar""").findAll(cmapText)) {
            for (p in Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").findAll(m.groupValues[1])) {
                val src = p.groupValues[1].toIntOrNull(16) ?: continue
                val dst = hexToUtf16(p.groupValues[2])
                map[src] = dst
            }
        }
        for (m in Regex("""beginbfrange([\s\S]*?)endbfrange""").findAll(cmapText)) {
            for (line in m.groupValues[1].lines()) {
                val rm = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").find(line)
                if (rm != null) {
                    val start = rm.groupValues[1].toIntOrNull(16) ?: continue
                    val end = rm.groupValues[2].toIntOrNull(16) ?: continue
                    val dstStart = rm.groupValues[3].toIntOrNull(16) ?: continue
                    for (code in start..minOf(end, start + 512)) {
                        map[code] = (dstStart + (code - start)).toChar().toString()
                    }
                }
            }
        }
        return map
    }

    private fun decodeHexPdfString(hex: String, cmap: Map<Int, String>): String {
        val clean = if (hex.length % 2 == 0) hex else hex + "0"
        if (clean.length % 4 == 0 && cmap.isEmpty()) {
            return hexToUtf16(clean)
        }
        val sb = StringBuilder()
        var i = 0
        val use2Byte = cmap.keys.any { it > 255 }
        val step = if (use2Byte && clean.length >= 4) 4 else 2
        while (i + step <= clean.length) {
            val code = clean.substring(i, i + step).toIntOrNull(16) ?: 0
            val mapped = cmap[code]
            if (mapped != null) {
                sb.append(mapped)
            } else if (code in 32..126) {
                sb.append(code.toChar())
            }
            i += step
        }
        return sb.toString()
    }

    private fun hexToUtf16(hex: String): String {
        val bytes = ByteArray(hex.length / 2)
        for (i in bytes.indices) {
            bytes[i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return String(bytes, Charsets.UTF_16BE).replace("\u0000", "")
    }

    private fun unescapePdfLiteral(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val nc = s[i + 1]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(nc)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(cur.toString())
                    cur.setLength(0)
                }
                else -> cur.append(c)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    private fun letterToIndex(letter: String): Int = when (letter.trim().lowercase()) {
        "a", "ক", "1", "১" -> 0
        "b", "খ", "2", "২" -> 1
        "c", "গ", "3", "৩" -> 2
        "d", "ঘ", "4", "৪" -> 3
        else -> -1
    }

    private fun parseCorrectIndex(raw: String?, options: List<String>): Int {
        if (raw.isNullOrBlank()) return 0
        val clean = raw.trim()
        val num = clean.toIntOrNull()
        if (num != null) return if (num in 0..3) num else if (num in 1..4) num - 1 else 0
        val byLetter = letterToIndex(clean.take(1))
        if (byLetter in 0..3 && clean.length <= 2) return byLetter
        val matchedOpt = options.indexOfFirst { it.equals(clean, ignoreCase = true) }
        return if (matchedOpt in 0..3) matchedOpt else 0
    }

    fun exportQuestionsToJson(questions: List<Question>): String {
        val root = JSONObject()
        root.put("app", "Rahat AI")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("count", questions.size)
        val arr = JSONArray()
        for (q in questions) {
            val parts = q.extractedParts()
            arr.put(JSONObject().apply {
                q.sectionTag()?.let { put("section", it) }
                q.explicitSectionNumber()?.let { put("sectionNumber", it) }
                q.passageGroupTag()?.let { put("passageGroup", it) }
                if (parts.passageTitle.isNotBlank()) put("passageTitle", parts.passageTitle)
                if (parts.passage.isNotBlank()) {
                    put("passage", parts.passage)
                    val pos = q.passagePositionTag() ?: parts.passagePosition
                    if (pos == "after") put("passagePosition", "after")
                }
                if (q.isElectiveTagged()) put("elective", true)
                put("text", parts.stem)
                put("options", JSONArray(listOf(q.optionA, q.optionB, q.optionC, q.optionD)))
                put("optionA", q.optionA)
                put("optionB", q.optionB)
                put("optionC", q.optionC)
                put("optionD", q.optionD)
                put("correctIndex", q.safeCorrectIndex())
                put("explanation", q.visibleExplanation())
                put("subject", q.subject)
                put("topic", q.topic)
                put("dayNumber", q.dayNumber)
                put("source", q.source)
                put("difficulty", q.difficulty)
                put("tags", JSONArray(q.displayTags()))
            })
        }
        root.put("questions", arr)
        return root.toString(2)
    }
}
