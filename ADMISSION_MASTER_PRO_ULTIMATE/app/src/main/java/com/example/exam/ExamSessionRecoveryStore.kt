package com.example.exam

import android.content.Context
import com.example.data.model.ExamHistory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Snapshot of an in-progress exam/practice session persisted locally for crash,
 * page refresh, and offline recovery.
 */
data class LocalExamSessionSnapshot(
    val sessionId: String,
    val title: String,
    val mode: String,
    val orderMode: String,
    val dayNumber: Int,
    val subject: String,
    val questionIds: List<String>,
    val answers: Map<Int, Int>,
    val flagged: Set<Int>,
    val positiveMark: Double,
    val negativeMark: Double,
    val startedAtMillis: Long,
    val deadlineMillis: Long,
    val durationMinutes: Int,
    val currentIndex: Int,
    val requiresOmrGate: Boolean,
    val isOmrVerified: Boolean,
    val isPreExamConfirmed: Boolean,
    val isVocabExam: Boolean = false,
    val isAiTopicSession: Boolean = false,
    val topicLabel: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)

data class PendingCloudExamResult(
    val sessionId: String,
    val title: String,
    val mode: String,
    val orderMode: String,
    val subject: String,
    val dayNumber: Long,
    val totalQuestions: Long,
    val correctCount: Long,
    val wrongCount: Long,
    val skippedCount: Long,
    val score: Double,
    val maxScore: Double,
    val positiveMark: Double,
    val negativeMark: Double,
    val elapsedSeconds: Long,
    val englishCorrect: Long,
    val englishTotal: Long,
    val banglaCorrect: Long,
    val banglaTotal: Long,
    val gkCorrect: Long,
    val gkTotal: Long,
    val isVocabExam: Boolean,
    val displayName: String,
    val targetUnit: String,
    val photoUrl: String
) {
    fun toExamHistory(): ExamHistory = ExamHistory(
        id = sessionId,
        title = title,
        mode = mode,
        orderMode = orderMode,
        subject = subject,
        dayNumber = dayNumber,
        totalQuestions = totalQuestions,
        correctCount = correctCount,
        wrongCount = wrongCount,
        skippedCount = skippedCount,
        score = score,
        maxScore = maxScore,
        positiveMark = positiveMark,
        negativeMark = negativeMark,
        elapsedSeconds = elapsedSeconds,
        englishCorrect = englishCorrect,
        englishTotal = englishTotal,
        banglaCorrect = banglaCorrect,
        banglaTotal = banglaTotal,
        gkCorrect = gkCorrect,
        gkTotal = gkTotal
    )
}

/**
 * Atomic per-user local storage for:
 *  - Active exam recovery across refresh / restart / temporary network loss.
 *  - Submitted session IDs ledger to permanently prevent duplicate results.
 *  - Pending cloud submission retry queue so results are never lost offline.
 */
class ExamSessionRecoveryStore(private val appContext: Context, userId: String) {
    private val safeUid = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
    private val dir: File
        get() = File(appContext.filesDir, "exam_recovery").apply { if (!exists()) mkdirs() }

    private fun activeFile(): File = File(dir, "active_$safeUid.json")
    private fun submittedFile(): File = File(dir, "submitted_$safeUid.json")
    private fun pendingFile(): File = File(dir, "pending_results_$safeUid.json")

    @Synchronized
    fun saveActiveSession(snapshot: LocalExamSessionSnapshot) {
        val obj = JSONObject()
            .put("sessionId", snapshot.sessionId)
            .put("title", snapshot.title)
            .put("mode", snapshot.mode)
            .put("orderMode", snapshot.orderMode)
            .put("dayNumber", snapshot.dayNumber)
            .put("subject", snapshot.subject)
            .put("questionIds", JSONArray(snapshot.questionIds))
            .put("answers", JSONObject().apply {
                snapshot.answers.forEach { (idx, opt) ->
                    if (ExamScoringEngine.isValidOptionIndex(opt)) {
                        put(idx.toString(), opt)
                    }
                }
            })
            .put("flagged", JSONArray(snapshot.flagged.sorted()))
            .put("positiveMark", snapshot.positiveMark)
            .put("negativeMark", snapshot.negativeMark)
            .put("startedAtMillis", snapshot.startedAtMillis)
            .put("deadlineMillis", snapshot.deadlineMillis)
            .put("durationMinutes", snapshot.durationMinutes)
            .put("currentIndex", snapshot.currentIndex)
            .put("requiresOmrGate", snapshot.requiresOmrGate)
            .put("isOmrVerified", snapshot.isOmrVerified)
            .put("isPreExamConfirmed", snapshot.isPreExamConfirmed)
            .put("isVocabExam", snapshot.isVocabExam)
            .put("isAiTopicSession", snapshot.isAiTopicSession)
            .put("topicLabel", snapshot.topicLabel)
            .put("savedAtMillis", snapshot.savedAtMillis)

        writeAtomic(activeFile(), obj.toString())
    }

    @Synchronized
    fun loadActiveSession(): LocalExamSessionSnapshot? = runCatching {
        val f = activeFile()
        if (!f.exists()) return null
        val obj = JSONObject(f.readText())
        val sessionId = obj.optString("sessionId").trim()
        if (sessionId.isBlank()) return null

        val qArr = obj.optJSONArray("questionIds") ?: JSONArray()
        val qIds = buildList {
            for (i in 0 until qArr.length()) {
                val id = qArr.optString(i).trim()
                if (id.isNotBlank()) add(id)
            }
        }
        if (qIds.isEmpty()) return null

        val ansObj = obj.optJSONObject("answers") ?: JSONObject()
        val ansMap = buildMap {
            ansObj.keys().forEach { k ->
                val qIdx = k.toIntOrNull()
                val opt = ansObj.optInt(k, -1)
                if (qIdx != null && qIdx in qIds.indices && ExamScoringEngine.isValidOptionIndex(opt)) {
                    put(qIdx, opt)
                }
            }
        }

        val flagArr = obj.optJSONArray("flagged") ?: JSONArray()
        val flagSet = buildSet {
            for (i in 0 until flagArr.length()) {
                val idx = flagArr.optInt(i, -1)
                if (idx in qIds.indices) add(idx)
            }
        }

        LocalExamSessionSnapshot(
            sessionId = sessionId,
            title = obj.optString("title"),
            mode = obj.optString("mode", "EXAM"),
            orderMode = obj.optString("orderMode", "ORIGINAL"),
            dayNumber = obj.optInt("dayNumber", 1),
            subject = obj.optString("subject", "MIXED"),
            questionIds = qIds,
            answers = ansMap,
            flagged = flagSet,
            positiveMark = obj.optDouble("positiveMark", ExamMarkingScheme.DEFAULT_POSITIVE_MARK),
            negativeMark = obj.optDouble("negativeMark", ExamMarkingScheme.DEFAULT_NEGATIVE_MARK),
            startedAtMillis = obj.optLong("startedAtMillis", System.currentTimeMillis()),
            deadlineMillis = obj.optLong("deadlineMillis", System.currentTimeMillis() + 1_200_000L),
            durationMinutes = obj.optInt("durationMinutes", 20).coerceIn(1, 300),
            currentIndex = obj.optInt("currentIndex", 0).coerceIn(0, qIds.lastIndex),
            requiresOmrGate = obj.optBoolean("requiresOmrGate", false),
            isOmrVerified = obj.optBoolean("isOmrVerified", true),
            isPreExamConfirmed = obj.optBoolean("isPreExamConfirmed", true),
            isVocabExam = obj.optBoolean("isVocabExam", false),
            isAiTopicSession = obj.optBoolean("isAiTopicSession", false),
            topicLabel = obj.optString("topicLabel"),
            savedAtMillis = obj.optLong("savedAtMillis", System.currentTimeMillis())
        )
    }.getOrNull()

    @Synchronized
    fun clearActiveSession() {
        runCatching { activeFile().delete() }
    }

    @Synchronized
    fun getSubmittedSessionIds(): Set<String> = runCatching {
        val f = submittedFile()
        if (!f.exists()) return emptySet()
        val arr = JSONArray(f.readText())
        buildSet {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotBlank()) add(id)
            }
        }
    }.getOrDefault(emptySet())

    @Synchronized
    fun hasSubmitted(sessionId: String): Boolean = sessionId in getSubmittedSessionIds()

    @Synchronized
    fun markSubmitted(sessionId: String) {
        if (sessionId.isBlank()) return
        val updated = (getSubmittedSessionIds() + sessionId).toList().takeLast(500)
        writeAtomic(submittedFile(), JSONArray(updated).toString())
    }

    @Synchronized
    fun enqueuePendingCloudResult(item: PendingCloudExamResult) {
        val current = getPendingCloudResults().filterNot { it.sessionId == item.sessionId } + item
        val arr = JSONArray()
        current.takeLast(100).forEach { r ->
            arr.put(
                JSONObject()
                    .put("sessionId", r.sessionId)
                    .put("title", r.title)
                    .put("mode", r.mode)
                    .put("orderMode", r.orderMode)
                    .put("subject", r.subject)
                    .put("dayNumber", r.dayNumber)
                    .put("totalQuestions", r.totalQuestions)
                    .put("correctCount", r.correctCount)
                    .put("wrongCount", r.wrongCount)
                    .put("skippedCount", r.skippedCount)
                    .put("score", r.score)
                    .put("maxScore", r.maxScore)
                    .put("positiveMark", r.positiveMark)
                    .put("negativeMark", r.negativeMark)
                    .put("elapsedSeconds", r.elapsedSeconds)
                    .put("englishCorrect", r.englishCorrect)
                    .put("englishTotal", r.englishTotal)
                    .put("banglaCorrect", r.banglaCorrect)
                    .put("banglaTotal", r.banglaTotal)
                    .put("gkCorrect", r.gkCorrect)
                    .put("gkTotal", r.gkTotal)
                    .put("isVocabExam", r.isVocabExam)
                    .put("displayName", r.displayName)
                    .put("targetUnit", r.targetUnit)
                    .put("photoUrl", r.photoUrl)
            )
        }
        writeAtomic(pendingFile(), arr.toString())
    }

    @Synchronized
    fun getPendingCloudResults(): List<PendingCloudExamResult> = runCatching {
        val f = pendingFile()
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sid = o.optString("sessionId").trim()
                if (sid.isBlank()) continue
                add(
                    PendingCloudExamResult(
                        sessionId = sid,
                        title = o.optString("title"),
                        mode = o.optString("mode", "EXAM"),
                        orderMode = o.optString("orderMode", "ORIGINAL"),
                        subject = o.optString("subject", "MIXED"),
                        dayNumber = o.optLong("dayNumber", 1L),
                        totalQuestions = o.optLong("totalQuestions", 0L),
                        correctCount = o.optLong("correctCount", 0L),
                        wrongCount = o.optLong("wrongCount", 0L),
                        skippedCount = o.optLong("skippedCount", 0L),
                        score = o.optDouble("score", 0.0),
                        maxScore = o.optDouble("maxScore", 0.0),
                        positiveMark = o.optDouble("positiveMark", ExamMarkingScheme.DEFAULT_POSITIVE_MARK),
                        negativeMark = o.optDouble("negativeMark", ExamMarkingScheme.DEFAULT_NEGATIVE_MARK),
                        elapsedSeconds = o.optLong("elapsedSeconds", 1L),
                        englishCorrect = o.optLong("englishCorrect", 0L),
                        englishTotal = o.optLong("englishTotal", 0L),
                        banglaCorrect = o.optLong("banglaCorrect", 0L),
                        banglaTotal = o.optLong("banglaTotal", 0L),
                        gkCorrect = o.optLong("gkCorrect", 0L),
                        gkTotal = o.optLong("gkTotal", 0L),
                        isVocabExam = o.optBoolean("isVocabExam", false),
                        displayName = o.optString("displayName"),
                        targetUnit = o.optString("targetUnit"),
                        photoUrl = o.optString("photoUrl")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun removePendingCloudResult(sessionId: String) {
        val remaining = getPendingCloudResults().filterNot { it.sessionId == sessionId }
        if (remaining.isEmpty()) {
            runCatching { pendingFile().delete() }
            return
        }
        val arr = JSONArray()
        remaining.forEach { r ->
            arr.put(
                JSONObject()
                    .put("sessionId", r.sessionId)
                    .put("title", r.title)
                    .put("mode", r.mode)
                    .put("orderMode", r.orderMode)
                    .put("subject", r.subject)
                    .put("dayNumber", r.dayNumber)
                    .put("totalQuestions", r.totalQuestions)
                    .put("correctCount", r.correctCount)
                    .put("wrongCount", r.wrongCount)
                    .put("skippedCount", r.skippedCount)
                    .put("score", r.score)
                    .put("maxScore", r.maxScore)
                    .put("positiveMark", r.positiveMark)
                    .put("negativeMark", r.negativeMark)
                    .put("elapsedSeconds", r.elapsedSeconds)
                    .put("englishCorrect", r.englishCorrect)
                    .put("englishTotal", r.englishTotal)
                    .put("banglaCorrect", r.banglaCorrect)
                    .put("banglaTotal", r.banglaTotal)
                    .put("gkCorrect", r.gkCorrect)
                    .put("gkTotal", r.gkTotal)
                    .put("isVocabExam", r.isVocabExam)
                    .put("displayName", r.displayName)
                    .put("targetUnit", r.targetUnit)
                    .put("photoUrl", r.photoUrl)
            )
        }
        writeAtomic(pendingFile(), arr.toString())
    }

    private fun writeAtomic(target: File, content: String) {
        runCatching {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content)
            if (!tmp.renameTo(target)) {
                target.writeText(content)
                tmp.delete()
            }
        }
    }
}
