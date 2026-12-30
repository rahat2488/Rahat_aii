package com.example.ai

import android.content.Context
import com.example.data.local.CurrentAffairCard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight, non-destructive on-device cache for AI outputs.
 * Stored inside filesDir/ai_cache so no Room schema migration is required
 * and already-generated explanations, affairs, and study plans survive restarts
 * without spending Firebase AI quota again.
 */
class AiLocalCache(private val appContext: Context) {

    private val lock = Any()

    private val cacheDir: File
        get() = File(appContext.filesDir, "ai_cache").apply {
            if (!exists()) mkdirs()
        }

    private fun explainFile(): File = File(cacheDir, "explain_cache.json")
    private fun affairsFile(): File = File(cacheDir, "current_affairs_cache.json")
    private fun coachFile(): File = File(cacheDir, "study_coach_cache.json")

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    // --- Smart MCQ Explanations (bounded LRU, max 400 entries) ---

    fun getExplanation(key: String): String? = synchronized(lock) {
        if (key.isBlank()) return null
        val file = explainFile()
        if (!file.exists()) return null
        val root = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return null
        val entry = root.optJSONObject(key) ?: return null
        return entry.optString("text").takeIf { it.isNotBlank() }
    }

    fun putExplanation(key: String, text: String, nowMs: Long = System.currentTimeMillis()): Unit = synchronized(lock) {
        if (key.isBlank() || text.isBlank()) return
        val file = explainFile()
        val root = if (file.exists()) {
            runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
        } else {
            JSONObject()
        }
        root.put(
            key,
            JSONObject()
                .put("text", text)
                .put("ts", nowMs)
        )
        trimJsonObjectByTimestamp(root, maxEntries = MAX_EXPLAIN_ENTRIES)
        runCatching { file.writeText(root.toString()) }
        Unit
    }

    // --- Daily Current Affairs ---

    fun getCurrentAffairs(): List<CurrentAffairCard> = synchronized(lock) {
        val file = affairsFile()
        if (!file.exists()) return emptyList()
        val root = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                val fact = obj.optString("fact").trim()
                val question = obj.optString("question").trim()
                val optArr = obj.optJSONArray("options") ?: continue
                val opts = (0 until optArr.length()).map { idx -> optArr.optString(idx).trim() }
                if (id.isBlank() || title.isBlank() || fact.isBlank() || question.isBlank() || opts.size < 4) continue
                add(
                    CurrentAffairCard(
                        id = id,
                        subject = obj.optString("subject", "GK").uppercase(Locale.US),
                        title = title,
                        fact = fact,
                        question = question,
                        options = opts.take(4),
                        correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                        explanation = obj.optString("explanation").trim()
                    )
                )
            }
        }
    }

    fun getCurrentAffairsDateKey(): String? = synchronized(lock) {
        val file = affairsFile()
        if (!file.exists()) return null
        return runCatching { JSONObject(file.readText()).optString("dateKey") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun putCurrentAffairs(
        items: List<CurrentAffairCard>,
        dateKey: String = todayKey()
    ): Unit = synchronized(lock) {
        if (items.isEmpty()) return
        val arr = JSONArray()
        for (card in items) {
            val optArr = JSONArray()
            card.options.forEach { optArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", card.id)
                    .put("subject", card.subject)
                    .put("title", card.title)
                    .put("fact", card.fact)
                    .put("question", card.question)
                    .put("options", optArr)
                    .put("correctIndex", card.correctIndex)
                    .put("explanation", card.explanation)
            )
        }
        val root = JSONObject()
            .put("dateKey", dateKey)
            .put("items", arr)
        runCatching { affairsFile().writeText(root.toString()) }
        Unit
    }

    // --- AI Study Coach Plan ---

    fun getStudyCoachAdvice(expectedSignature: String? = null): String? = synchronized(lock) {
        val file = coachFile()
        if (!file.exists()) return null
        val root = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return null
        if (!expectedSignature.isNullOrBlank() && root.optString("signature") != expectedSignature) {
            return null
        }
        return root.optString("text").takeIf { it.isNotBlank() }
    }

    fun putStudyCoachAdvice(
        signature: String,
        text: String,
        nowMs: Long = System.currentTimeMillis()
    ): Unit = synchronized(lock) {
        if (text.isBlank()) return
        val root = JSONObject()
            .put("signature", signature)
            .put("text", text)
            .put("ts", nowMs)
        runCatching { coachFile().writeText(root.toString()) }
        Unit
    }

    private fun trimJsonObjectByTimestamp(root: JSONObject, maxEntries: Int) {
        val total = root.length()
        if (total <= maxEntries) return
        val entries = buildList {
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val ts = root.optJSONObject(k)?.optLong("ts", 0L) ?: 0L
                add(k to ts)
            }
        }.sortedBy { it.second }
        val toRemove = entries.size - maxEntries
        for (i in 0 until toRemove) {
            root.remove(entries[i].first)
        }
    }

    companion object {
        const val MAX_EXPLAIN_ENTRIES = 400
    }
}

/**
 * Tracks temporary cooldown windows per Gemini model so when one model hits
 * rate limits (HTTP 429 / quota) or transient overload (503 / timeout),
 * subsequent requests immediately route to a healthy fallback model first.
 */
class AiModelCooldownTracker {
    private val cooldownUntilMs = ConcurrentHashMap<String, Long>()

    fun markFailed(modelName: String, durationMs: Long, nowMs: Long = System.currentTimeMillis()) {
        cooldownUntilMs[modelName] = nowMs + durationMs.coerceAtLeast(1_000L)
    }

    fun clear(modelName: String) {
        cooldownUntilMs.remove(modelName)
    }

    fun isCoolingDown(modelName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = cooldownUntilMs[modelName] ?: return false
        if (nowMs >= until) {
            cooldownUntilMs.remove(modelName)
            return false
        }
        return true
    }

    fun <T> orderHealthyFirst(
        candidates: List<T>,
        nameSelector: (T) -> String,
        nowMs: Long = System.currentTimeMillis()
    ): List<T> {
        val healthy = mutableListOf<T>()
        val cooling = mutableListOf<Pair<T, Long>>()
        for (candidate in candidates) {
            val name = nameSelector(candidate)
            val until = cooldownUntilMs[name] ?: 0L
            if (nowMs >= until) {
                if (until > 0L) cooldownUntilMs.remove(name)
                healthy.add(candidate)
            } else {
                cooling.add(candidate to until)
            }
        }
        cooling.sortBy { it.second }
        return healthy + cooling.map { it.first }
    }
}
