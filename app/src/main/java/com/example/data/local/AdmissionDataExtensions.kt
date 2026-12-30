package com.example.data.local

import android.content.Context
import com.example.data.model.ExamHistory
import com.example.data.model.Question
import com.example.data.model.StudyPlanProgressSnapshot
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Real-data classification, analytics, and local preference stores for PART 04.
 * Strictly avoids fabricating university names, years, units, or sample questions.
 */
enum class UniversityGroup(val code: String, val labelBn: String, val keywords: List<String>) {
    DU("DU", "ঢাকা বিশ্ববিদ্যালয় (DU)", listOf("du ", "dhaka university", "ঢাকা বিশ্ববিদ্যালয়", "ঢাবি", "du_", "du-")),
    CU("CU", "চট্টগ্রাম বিশ্ববিদ্যালয় (CU)", listOf("cu ", "chittagong university", "chattogram university", "চট্টগ্রাম বিশ্ববিদ্যালয়", "চবি", "cu_", "cu-")),
    RU("RU", "রাজশাহী বিশ্ববিদ্যালয় (RU)", listOf("ru ", "rajshahi university", "রাজশাহী বিশ্ববিদ্যালয়", "রাবি", "ru_", "ru-")),
    JU("JU", "জাহাঙ্গীরনগর বিশ্ববিদ্যালয় (JU)", listOf("ju ", "jahangirnagar", "জাহাঙ্গীরনগর", "জাবি", "ju_", "ju-")),
    JNU("JnU", "জগন্নাথ বিশ্ববিদ্যালয় (JnU)", listOf("jnu", "jagannath", "জগন্নাথ", "জবি")),
    GST("GST", "গুচ্ছ (GST)", listOf("gst", "গুচ্ছ", "guccho")),
    BUP("BUP", "বাংলাদেশ ইউনিভার্সিটি অব প্রফেশনালস (BUP)", listOf("bup", "বিইউপি")),
    NU("NU", "জাতীয় বিশ্ববিদ্যালয় (NU)", listOf("nu ", "national university", "জাতীয় বিশ্ববিদ্যালয়", "nu_", "nu-")),
    OTHER("OTHER", "অন্যান্য পাবলিক বিশ্ববিদ্যালয়", listOf("sust", "ku ", "brur", "iu ", "mbstu", "pust", "hstu", "kuet", "ruet", "cuet", "buet", "bcs", "psc", "বিসিএস"))
}

enum class QuestionOrigin(val labelBn: String) {
    PREVIOUS_YEAR("যাচাইকৃত বিগত বছর"),
    ADMIN_PRACTICE("অ্যাডমিন অনুশীলন"),
    MODEL_TEST("মডেল টেস্ট"),
    AI_PRACTICE("AI অনুশীলন (অফিশিয়াল নয়)")
}

object QuestionBankClassifier {
    private val YEAR_REGEX = Regex("\\b(19\\d{2}|20\\d{2})(?:\\s*[-/]\\s*\\d{2,4})?\\b")
    private val UNIT_REGEX = Regex("(?:unit\\s*[-:]?\\s*([a-f])\\b|\\b([a-f])\\s*unit\\b|(ক|খ|গ|ঘ)\\s*ইউনিট)", RegexOption.IGNORE_CASE)

    fun detectUniversity(question: Question, vaultMap: Map<String, VaultFile>): UniversityGroup? {
        val vault = vaultMap[question.vaultFileId]
        val haystack = buildString {
            append(question.source).append(' ')
            append(vault?.title.orEmpty()).append(' ')
            append(vault?.fileName.orEmpty()).append(' ')
            append(question.displayTags().joinToString(" "))
        }.lowercase().trim()
        if (haystack.isBlank()) return null

        // Check multi-char/specific tokens before shorter prefixes like "nu " or "du "
        val ordered = listOf(
            UniversityGroup.JNU,
            UniversityGroup.GST,
            UniversityGroup.BUP,
            UniversityGroup.DU,
            UniversityGroup.CU,
            UniversityGroup.RU,
            UniversityGroup.JU,
            UniversityGroup.NU,
            UniversityGroup.OTHER
        )
        for (group in ordered) {
            if (group.keywords.any { kw ->
                    if (kw.endsWith(" ")) (" $haystack ").contains(" $kw") || haystack.startsWith(kw)
                    else haystack.contains(kw)
                }
            ) {
                return group
            }
        }
        return null
    }

    fun extractYear(question: Question, vaultMap: Map<String, VaultFile>): String? {
        val vault = vaultMap[question.vaultFileId]
        val raw = "${question.source} ${vault?.title.orEmpty()} ${question.displayTags().joinToString(" ")}"
        return YEAR_REGEX.find(raw)?.value?.trim()
    }

    fun extractUnit(question: Question, vaultMap: Map<String, VaultFile>): String? {
        val vault = vaultMap[question.vaultFileId]
        val raw = "${question.source} ${vault?.title.orEmpty()} ${question.displayTags().joinToString(" ")}"
        val match = UNIT_REGEX.find(raw) ?: return null
        val letter = (match.groupValues[1].ifBlank { match.groupValues[2] }.ifBlank { match.groupValues[3] }).uppercase()
        return when (letter) {
            "ক", "A" -> "A"
            "খ", "B" -> "B"
            "গ", "C" -> "C"
            "ঘ", "D" -> "D"
            "ঙ", "E" -> "E"
            "F" -> "F"
            else -> null
        }
    }

    fun classifyOrigin(question: Question, vaultMap: Map<String, VaultFile>): QuestionOrigin {
        val lowerTags = question.tags.map { it.lowercase() }
        val lowerSource = question.source.lowercase()
        val vault = vaultMap[question.vaultFileId]

        val isAi = lowerTags.any { it == "ai_generated" || it.startsWith("ai_") } ||
            lowerSource.startsWith("ai •") ||
            vault?.fileName?.startsWith("ai_topic_") == true ||
            vault?.fileName?.startsWith("admin_ai_") == true ||
            vault?.title?.startsWith("AI •") == true ||
            vault?.title?.startsWith("AI প্রশ্নব্যাংক") == true
        if (isAi) return QuestionOrigin.AI_PRACTICE

        if (vault?.category == VaultCategory.MODEL_TEST.name ||
            lowerTags.any { "model_test" in it || "model test" in it }
        ) {
            return QuestionOrigin.MODEL_TEST
        }

        val hasYearOrUniversity = extractYear(question, vaultMap) != null &&
            detectUniversity(question, vaultMap) != null
        val isVerifiedBank = vault?.category == VaultCategory.QUESTION_BANK.name &&
            lowerSource.isNotBlank() &&
            !lowerSource.contains("standard")
        if (hasYearOrUniversity || isVerifiedBank || lowerTags.any { it == "previous_year" || it == "verified_pyq" }) {
            return QuestionOrigin.PREVIOUS_YEAR
        }

        return QuestionOrigin.ADMIN_PRACTICE
    }

    fun isImportantQuestion(question: Question): Boolean {
        val lowerTags = question.tags.map { it.lowercase() }
        return lowerTags.any { "important" in it || "high_yield" in it || "গুরুত্বপূর্ণ" in it } ||
            question.difficulty.equals("HARD", ignoreCase = true)
    }
}

data class DashboardMetrics(
    val totalSolved: Long,
    val totalAttempts: Int,
    val averagePct: Int,
    val bestPct: Int,
    val todaySolved: Long,
    val weeklyExams: Int,
    val weeklyAvgPct: Int,
    val monthlyExams: Int,
    val monthlyAvgPct: Int
)

fun computeDashboardMetrics(
    history: List<ExamHistory>,
    nowMs: Long = System.currentTimeMillis()
): DashboardMetrics {
    val oneDayMs = 24L * 60L * 60L * 1000L
    val sevenDaysAgo = nowMs - (7L * oneDayMs)
    val thirtyDaysAgo = nowMs - (30L * oneDayMs)
    val startOfToday = nowMs - (nowMs % oneDayMs)

    fun pctOf(e: ExamHistory): Int =
        if (e.maxScore > 0) ((e.score / e.maxScore) * 100.0).toInt().coerceIn(0, 100) else 0

    val totalSolved = history.sumOf { it.totalQuestions }
    val pcts = history.map(::pctOf)
    val avg = if (pcts.isEmpty()) 0 else pcts.average().toInt().coerceIn(0, 100)
    val best = pcts.maxOrNull() ?: 0

    val todayList = history.filter { (it.createdAt?.toDate()?.time ?: 0L) >= startOfToday }
    val weeklyList = history.filter { (it.createdAt?.toDate()?.time ?: 0L) >= sevenDaysAgo }
    val monthlyList = history.filter { (it.createdAt?.toDate()?.time ?: 0L) >= thirtyDaysAgo }

    return DashboardMetrics(
        totalSolved = totalSolved,
        totalAttempts = history.size,
        averagePct = avg,
        bestPct = best,
        todaySolved = todayList.sumOf { it.totalQuestions },
        weeklyExams = weeklyList.size,
        weeklyAvgPct = if (weeklyList.isEmpty()) 0 else weeklyList.map(::pctOf).average().toInt().coerceIn(0, 100),
        monthlyExams = monthlyList.size,
        monthlyAvgPct = if (monthlyList.isEmpty()) 0 else monthlyList.map(::pctOf).average().toInt().coerceIn(0, 100)
    )
}

data class StudentPrivacyAndTargets(
    val targetUniversities: Set<String> = emptySet(),
    val dailyQuestionTarget: Int = 50,
    val showOnMeritList: Boolean = true,
    val allowFriendRequests: Boolean = true,
    val hideAcademicNumbers: Boolean = true
)

/**
 * Persists seen question IDs, notebook collections, bookmarked PDF IDs,
 * target universities, and privacy toggles locally per user without touching Room schema.
 */
class StudentExtrasStore(private val appContext: Context, private val userId: String) {
    private val safeUid = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
    private val storeDir: File
        get() = File(appContext.filesDir, "student_extras").apply { if (!exists()) mkdirs() }

    private fun seenFile(): File = File(storeDir, "seen_$safeUid.json")
    private fun collectionsFile(): File = File(storeDir, "collections_$safeUid.json")
    private fun pdfBookmarksFile(): File = File(storeDir, "pdf_bookmarks_$safeUid.json")
    private fun prefsFile(): File = File(storeDir, "prefs_$safeUid.json")

    // --- Seen Questions Tracker ---
    fun getSeenQuestionIds(): Set<String> = runCatching {
        val f = seenFile()
        if (!f.exists()) return emptySet()
        val arr = JSONArray(f.readText())
        buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() }.toSet()
    }.getOrDefault(emptySet())

    fun markQuestionsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val merged = (getSeenQuestionIds() + ids.filter { it.isNotBlank() }).toList().takeLast(5000)
        val arr = JSONArray()
        merged.forEach { arr.put(it) }
        runCatching { seenFile().writeText(arr.toString()) }
    }

    fun clearSeenQuestions() {
        runCatching { seenFile().delete() }
    }

    // --- Personal Question Notebook Collections (map: collectionName -> Set<questionId>) ---
    fun getCollections(): Map<String, Set<String>> = runCatching {
        val f = collectionsFile()
        if (!f.exists()) return emptyMap()
        val root = JSONObject(f.readText())
        buildMap {
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = root.optJSONArray(k) ?: JSONArray()
                put(k, buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) })
            }
        }
    }.getOrDefault(emptyMap())

    fun saveCollections(map: Map<String, Set<String>>) {
        val root = JSONObject()
        map.forEach { (name, ids) ->
            val arr = JSONArray()
            ids.filter { it.isNotBlank() }.forEach { arr.put(it) }
            root.put(name, arr)
        }
        runCatching { collectionsFile().writeText(root.toString()) }
    }

    // --- PDF Library Bookmarks ---
    fun getBookmarkedPdfIds(): Set<String> = runCatching {
        val f = pdfBookmarksFile()
        if (!f.exists()) return emptySet()
        val arr = JSONArray(f.readText())
        buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() }.toSet()
    }.getOrDefault(emptySet())

    fun saveBookmarkedPdfIds(ids: Set<String>) {
        val arr = JSONArray()
        ids.filter { it.isNotBlank() }.forEach { arr.put(it) }
        runCatching { pdfBookmarksFile().writeText(arr.toString()) }
    }

    // --- Target Universities & Privacy Controls ---
    fun getPrivacyAndTargets(): StudentPrivacyAndTargets = runCatching {
        val f = prefsFile()
        if (!f.exists()) return StudentPrivacyAndTargets()
        val obj = JSONObject(f.readText())
        val univArr = obj.optJSONArray("targetUniversities") ?: JSONArray()
        StudentPrivacyAndTargets(
            targetUniversities = buildSet {
                for (i in 0 until univArr.length()) add(univArr.optString(i))
            }.filter { it.isNotBlank() }.toSet(),
            dailyQuestionTarget = obj.optInt("dailyQuestionTarget", 50).coerceIn(10, 500),
            showOnMeritList = obj.optBoolean("showOnMeritList", true),
            allowFriendRequests = obj.optBoolean("allowFriendRequests", true),
            hideAcademicNumbers = obj.optBoolean("hideAcademicNumbers", true)
        )
    }.getOrDefault(StudentPrivacyAndTargets())

    fun savePrivacyAndTargets(settings: StudentPrivacyAndTargets) {
        val univArr = JSONArray()
        settings.targetUniversities.forEach { univArr.put(it) }
        val obj = JSONObject()
            .put("targetUniversities", univArr)
            .put("dailyQuestionTarget", settings.dailyQuestionTarget.coerceIn(10, 500))
            .put("showOnMeritList", settings.showOnMeritList)
            .put("allowFriendRequests", settings.allowFriendRequests)
            .put("hideAcademicNumbers", settings.hideAcademicNumbers)
        runCatching { prefsFile().writeText(obj.toString()) }
    }

    // --- Automatic Study Activity Streak & Percentage Tracker ---
    private fun autoStreakFile(): File = File(storeDir, "auto_streak_$safeUid.json")

    fun recordAutoStudyPillar(
        pillarKey: String,
        epochDay: Long = currentLocalEpochDay()
    ): AutoStreakSnapshot {
        val cleanKey = pillarKey.trim().uppercase().ifBlank { "STUDY" }
        val dayKey = epochDay.toString()
        val root = runCatching {
            val f = autoStreakFile()
            if (f.exists()) JSONObject(f.readText()) else JSONObject()
        }.getOrDefault(JSONObject())

        val dayArr = root.optJSONArray(dayKey) ?: JSONArray()
        val pillars = buildSet {
            for (i in 0 until dayArr.length()) {
                val p = dayArr.optString(i).trim().uppercase()
                if (p.isNotBlank()) add(p)
            }
            add(cleanKey)
        }
        val updatedArr = JSONArray()
        pillars.sorted().forEach { updatedArr.put(it) }
        root.put(dayKey, updatedArr)

        // Trim older entries beyond 120 days to keep file tiny
        val sortedDays = root.keys().asSequence().mapNotNull { it.toLongOrNull() }.sorted().toList()
        if (sortedDays.size > 120) {
            sortedDays.take(sortedDays.size - 120).forEach { root.remove(it.toString()) }
        }
        runCatching { autoStreakFile().writeText(root.toString()) }
        return computeAutoStreakFromJson(root, epochDay)
    }

    fun getAutoStreakSnapshot(epochDay: Long = currentLocalEpochDay()): AutoStreakSnapshot {
        val root = runCatching {
            val f = autoStreakFile()
            if (f.exists()) JSONObject(f.readText()) else JSONObject()
        }.getOrDefault(JSONObject())
        return computeAutoStreakFromJson(root, epochDay)
    }

    private fun computeAutoStreakFromJson(root: JSONObject, todayEpochDay: Long): AutoStreakSnapshot {
        val todayArr = root.optJSONArray(todayEpochDay.toString()) ?: JSONArray()
        val todayPillars = buildSet {
            for (i in 0 until todayArr.length()) {
                val p = todayArr.optString(i).trim().uppercase()
                if (p.isNotBlank()) add(p)
            }
        }
        val activeDays = root.keys().asSequence()
            .mapNotNull { key ->
                val day = key.toLongOrNull() ?: return@mapNotNull null
                val arr = root.optJSONArray(key)
                if (arr != null && arr.length() > 0) day else null
            }
            .toSet()

        // Streak stays alive if today OR yesterday had activity
        var consecutive = 0
        var cursor = if (todayEpochDay in activeDays) todayEpochDay else todayEpochDay - 1L
        while (cursor in activeDays) {
            consecutive++
            cursor--
        }

        // 5 distinct study activities/subjects in a day = 100% automatic daily streak score
        val todayPct = (todayPillars.size * 20).coerceIn(0, 100)
        return AutoStreakSnapshot(
            consecutiveDays = consecutive,
            todayPercent = todayPct,
            visitedPillarsToday = todayPillars,
            totalActiveDays = activeDays.size
        )
    }

    // --- Customizable Study Focus Timer Schedule ---
    private fun focusScheduleFile(): File = File(storeDir, "focus_schedule_$safeUid.json")

    fun getFocusTimerSchedule(): FocusTimerSchedule = runCatching {
        val f = focusScheduleFile()
        if (!f.exists()) return FocusTimerSchedule()
        val obj = JSONObject(f.readText())
        FocusTimerSchedule(
            focusMinutes = obj.optInt("focusMinutes", 50).coerceIn(1, 240),
            breakMinutes = obj.optInt("breakMinutes", 10).coerceIn(1, 60),
            startHour = obj.optInt("startHour", 19).coerceIn(0, 23),
            startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
            endHour = obj.optInt("endHour", 21).coerceIn(0, 23),
            endMinute = obj.optInt("endMinute", 0).coerceIn(0, 59),
            subjectKey = obj.optString("subjectKey", "ENGLISH").ifBlank { "ENGLISH" },
            autoStartBreak = obj.optBoolean("autoStartBreak", true)
        )
    }.getOrDefault(FocusTimerSchedule())

    fun saveFocusTimerSchedule(schedule: FocusTimerSchedule) {
        val obj = JSONObject()
            .put("focusMinutes", schedule.focusMinutes.coerceIn(1, 240))
            .put("breakMinutes", schedule.breakMinutes.coerceIn(1, 60))
            .put("startHour", schedule.startHour.coerceIn(0, 23))
            .put("startMinute", schedule.startMinute.coerceIn(0, 59))
            .put("endHour", schedule.endHour.coerceIn(0, 23))
            .put("endMinute", schedule.endMinute.coerceIn(0, 59))
            .put("subjectKey", schedule.subjectKey.ifBlank { "ENGLISH" })
            .put("autoStartBreak", schedule.autoStartBreak)
        runCatching { focusScheduleFile().writeText(obj.toString()) }
    }

    // --- 20-Day CU B & D Study Plan Progress Persistence ---
    private fun studyPlanFile(): File = File(storeDir, "study_plan_progress_$safeUid.json")

    fun getStudyPlanProgress(): StudyPlanProgressSnapshot = synchronized(this) {
        runCatching {
            val f = studyPlanFile()
            if (!f.exists()) return@runCatching StudyPlanProgressSnapshot()
            val obj = JSONObject(f.readText())
            val completedArr = obj.optJSONArray("completed") ?: JSONArray()
            val inProgressArr = obj.optJSONArray("inProgress") ?: JSONArray()
            StudyPlanProgressSnapshot(
                completedTaskKeys = buildSet {
                    for (i in 0 until completedArr.length()) {
                        val v = completedArr.optString(i).trim()
                        if (v.isNotBlank()) add(v)
                    }
                },
                inProgressTaskKeys = buildSet {
                    for (i in 0 until inProgressArr.length()) {
                        val v = inProgressArr.optString(i).trim()
                        if (v.isNotBlank()) add(v)
                    }
                }
            )
        }.getOrDefault(StudyPlanProgressSnapshot())
    }

    fun markStudyPlanTaskStarted(taskKey: String): StudyPlanProgressSnapshot = synchronized(this) {
        val clean = taskKey.trim()
        if (clean.isBlank()) return@synchronized getStudyPlanProgress()
        val cur = getStudyPlanProgress()
        val updated = cur.copy(inProgressTaskKeys = cur.inProgressTaskKeys + clean)
        saveStudyPlanProgressLocked(updated)
        updated
    }

    fun setStudyPlanTaskCompleted(taskKey: String, completed: Boolean): StudyPlanProgressSnapshot = synchronized(this) {
        val clean = taskKey.trim()
        if (clean.isBlank()) return@synchronized getStudyPlanProgress()
        val cur = getStudyPlanProgress()
        val updatedCompleted = if (completed) cur.completedTaskKeys + clean else cur.completedTaskKeys - clean
        val updatedInProgress = if (completed) cur.inProgressTaskKeys - clean else cur.inProgressTaskKeys
        val updated = StudyPlanProgressSnapshot(
            completedTaskKeys = updatedCompleted,
            inProgressTaskKeys = updatedInProgress
        )
        saveStudyPlanProgressLocked(updated)
        updated
    }

    private fun saveStudyPlanProgressLocked(snapshot: StudyPlanProgressSnapshot) {
        val completedArr = JSONArray().apply {
            snapshot.completedTaskKeys.sorted().forEach { put(it) }
        }
        val inProgressArr = JSONArray().apply {
            snapshot.inProgressTaskKeys.sorted().forEach { put(it) }
        }
        val obj = JSONObject()
            .put("completed", completedArr)
            .put("inProgress", inProgressArr)
        runCatching { studyPlanFile().writeText(obj.toString()) }
    }

    private fun currentLocalEpochDay(): Long {
        val cal = java.util.Calendar.getInstance()
        val localOffsetMs = cal.get(java.util.Calendar.ZONE_OFFSET) + cal.get(java.util.Calendar.DST_OFFSET)
        return (System.currentTimeMillis() + localOffsetMs) / 86_400_000L
    }

    // --- Vocabulary Scroll-Based Exam Progress Persistence ---
    private fun vocabExamFile(): File = File(storeDir, "vocab_exam_progress_$safeUid.json")

    fun getVocabExamProgress(): Map<String, Boolean> = synchronized(this) {
        runCatching {
            val f = vocabExamFile()
            if (!f.exists()) return@runCatching emptyMap()
            val obj = JSONObject(f.readText())
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optBoolean(k, false))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun setVocabExamPassed(blockKey: String, passed: Boolean) = synchronized(this) {
        val clean = blockKey.trim()
        if (clean.isBlank()) return@synchronized
        val cur = getVocabExamProgress().toMutableMap()
        cur[clean] = passed
        val obj = JSONObject()
        cur.forEach { (k, v) -> obj.put(k, v) }
        runCatching { vocabExamFile().writeText(obj.toString()) }
    }
}

data class AutoStreakSnapshot(
    val consecutiveDays: Int = 0,
    val todayPercent: Int = 0,
    val visitedPillarsToday: Set<String> = emptySet(),
    val totalActiveDays: Int = 0
)

data class FocusTimerSchedule(
    val focusMinutes: Int = 50,
    val breakMinutes: Int = 10,
    val startHour: Int = 19,
    val startMinute: Int = 0,
    val endHour: Int = 21,
    val endMinute: Int = 0,
    val subjectKey: String = "ENGLISH",
    val autoStartBreak: Boolean = true
) {
    fun formattedStart(): String = String.format(java.util.Locale.US, "%02d:%02d", startHour, startMinute)
    fun formattedEnd(): String = String.format(java.util.Locale.US, "%02d:%02d", endHour, endMinute)
    fun scheduledTotalMinutes(): Int {
        val start = startHour * 60 + startMinute
        val end = endHour * 60 + endMinute
        return if (end > start) end - start else (24 * 60 - start) + end
    }
}

