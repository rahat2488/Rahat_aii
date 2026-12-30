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

    fun quotaChainFile(): File = File(cacheDir, "ai_quota_chain.json")

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    // --- Smart MCQ Explanations (bounded LRU, max 400 entries) ---

    fun getExplanation(key: String): String? = getExplanationEntry(key)?.first

    fun getExplanationEntry(key: String): Pair<String, String?>? = synchronized(lock) {
        if (key.isBlank()) return null
        val file = explainFile()
        if (!file.exists()) return null
        val root = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return null
        val entry = root.optJSONObject(key) ?: return null
        val text = entry.optString("text").takeIf { it.isNotBlank() } ?: return null
        val provider = entry.optString("provider").takeIf { it.isNotBlank() }
        return text to provider
    }

    fun putExplanation(
        key: String,
        text: String,
        nowMs: Long = System.currentTimeMillis(),
        providerLabel: String? = null
    ): Unit = synchronized(lock) {
        if (key.isBlank() || text.isBlank()) return
        val file = explainFile()
        val root = if (file.exists()) {
            runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
        } else {
            JSONObject()
        }
        val entry = JSONObject()
            .put("text", text)
            .put("ts", nowMs)
        if (!providerLabel.isNullOrBlank()) {
            entry.put("provider", providerLabel)
        }
        root.put(key, entry)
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

enum class QuotaResetCycle(
    val hours: Int,
    val labelBn: String,
    val durationMs: Long
) {
    H6(6, "৬ ঘণ্টা", 6L * 3_600_000L),
    H12(12, "১২ ঘণ্টা", 12L * 3_600_000L),
    H24(24, "২৪ ঘণ্টা", 24L * 3_600_000L);

    companion object {
        fun fromHours(hours: Int): QuotaResetCycle =
            entries.firstOrNull { it.hours == hours } ?: H24
    }
}

data class EngineLimitRecord(
    val resetAtMillis: Long = 0L,
    val isQuotaExhausted: Boolean = false,
    val rateLimitHits: Int = 0,
    val lastReason: String = ""
)

/**
 * Persistent sequential AI service quota manager.
 * Guarantees ONLY ONE active service handles requests at a time across the entire app:
 * - Service #1 runs until its limit ends (HTTP 429 / quota / repeated errors).
 * - Once exhausted, Service #1 is parked until its 6h / 12h / 24h reset window expires
 *   and the active cursor advances strictly to Service #2 -> Service #3 -> ...
 * - State is persisted to disk so exhausted engines are NOT retried on restart until reset.
 */
class SequentialAiQuotaManager(
    private val stateFile: File? = null
) {
    private val lock = Any()
    private val records = ConcurrentHashMap<String, EngineLimitRecord>()
    @Volatile private var activeTextEngineId: String? = null
    @Volatile private var activeImageEngineId: String? = null
    @Volatile private var resetCycle: QuotaResetCycle = QuotaResetCycle.H24
    @Volatile private var lastSwitchMessage: String? = null

    init {
        loadFromDisk()
    }

    fun getResetCycle(): QuotaResetCycle = synchronized(lock) { resetCycle }

    fun setResetCycle(cycle: QuotaResetCycle) {
        synchronized(lock) {
            resetCycle = cycle
            saveToDisk()
        }
    }

    fun getLastSwitchMessage(): String? = synchronized(lock) { lastSwitchMessage }

    fun getActiveEngineId(configuredIds: List<String>, nowMs: Long = System.currentTimeMillis()): String? {
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            val current = activeTextEngineId
            if (current != null && current in configuredIds && !isBlockedLocked(current, nowMs)) {
                return current
            }
            val next = configuredIds.firstOrNull { !isBlockedLocked(it, nowMs) } ?: configuredIds.firstOrNull()
            activeTextEngineId = next
            saveToDisk()
            return next
        }
    }

    fun getExecutionOrder(
        configuredIds: List<String>,
        explicitStartId: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): List<String> {
        if (configuredIds.isEmpty()) return emptyList()
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            val startId = when {
                explicitStartId != null && explicitStartId in configuredIds -> explicitStartId
                activeTextEngineId != null && activeTextEngineId in configuredIds && !isBlockedLocked(activeTextEngineId!!, nowMs) -> activeTextEngineId!!
                else -> configuredIds.firstOrNull { !isBlockedLocked(it, nowMs) } ?: configuredIds.first()
            }
            val startIdx = configuredIds.indexOf(startId).coerceAtLeast(0)
            // Circular sequential rotation starting from the active cursor
            val rotated = configuredIds.drop(startIdx) + configuredIds.take(startIdx)
            val ready = mutableListOf<String>()
            val cooling = mutableListOf<Pair<String, Long>>()
            for (id in rotated) {
                val rec = records[id]
                if (rec == null || nowMs >= rec.resetAtMillis) {
                    ready.add(id)
                } else {
                    cooling.add(id to rec.resetAtMillis)
                }
            }
            cooling.sortBy { it.second }
            return ready + cooling.map { it.first }
        }
    }

    fun markSuccess(engineId: String, makeStickyActive: Boolean = true) {
        synchronized(lock) {
            records.remove(engineId)
            if (makeStickyActive) {
                activeTextEngineId = engineId
            }
            saveToDisk()
        }
    }

    /**
     * Records quota exhaustion or transient limit on [engineId], moves the sticky pointer to
     * the next healthy engine in [configuredIds], and returns the newly activated engine ID (if any).
     */
    fun recordFailureAndAdvance(
        engineId: String,
        configuredIds: List<String>,
        isQuotaLimit: Boolean,
        isHardDailyQuota: Boolean = false,
        customDurationMs: Long? = null,
        reason: String = "",
        nowMs: Long = System.currentTimeMillis(),
        updateStickyPointer: Boolean = true
    ): String? {
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            val prev = records[engineId]
            val hits = (prev?.rateLimitHits ?: 0) + if (isQuotaLimit) 1 else 0
            val durationMs = when {
                customDurationMs != null && customDurationMs > 0L -> customDurationMs
                isHardDailyQuota || hits >= 2 -> resetCycle.durationMs
                isQuotaLimit -> maxOf(SHORT_QUOTA_COOLDOWN_MS, resetCycle.durationMs.coerceAtMost(resetCycle.durationMs))
                else -> TRANSIENT_COOLDOWN_MS
            }
            val actualExhausted = isQuotaLimit && (isHardDailyQuota || hits >= 2 || durationMs >= 5L * 60_000L)
            records[engineId] = EngineLimitRecord(
                resetAtMillis = nowMs + durationMs,
                isQuotaExhausted = actualExhausted,
                rateLimitHits = hits,
                lastReason = reason.take(120)
            )
            val nextId = if (updateStickyPointer) {
                val idx = configuredIds.indexOf(engineId)
                val rotated = if (idx >= 0) configuredIds.drop(idx + 1) + configuredIds.take(idx) else configuredIds
                val healthyNext = rotated.firstOrNull { !isBlockedLocked(it, nowMs) }
                if (healthyNext != null) {
                    activeTextEngineId = healthyNext
                    lastSwitchMessage = "$engineId লিমিট শেষ → অটো $healthyNext চালু হয়েছে"
                }
                healthyNext
            } else {
                null
            }
            saveToDisk()
            return nextId
        }
    }

    fun getLimitRecord(engineId: String, nowMs: Long = System.currentTimeMillis()): EngineLimitRecord? {
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            return records[engineId]
        }
    }

    fun isCoolingDown(engineId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            return isBlockedLocked(engineId, nowMs)
        }
    }

    fun <T> orderHealthyFirst(
        candidates: List<T>,
        nameSelector: (T) -> String,
        nowMs: Long = System.currentTimeMillis()
    ): List<T> {
        synchronized(lock) {
            purgeExpiredLocked(nowMs)
            val activeImg = activeImageEngineId
            val orderedCandidates = if (activeImg != null) {
                val idx = candidates.indexOfFirst { nameSelector(it) == activeImg }
                if (idx > 0) candidates.drop(idx) + candidates.take(idx) else candidates
            } else candidates
            val healthy = mutableListOf<T>()
            val cooling = mutableListOf<Pair<T, Long>>()
            for (c in orderedCandidates) {
                val rec = records[nameSelector(c)]
                if (rec == null || nowMs >= rec.resetAtMillis) {
                    healthy.add(c)
                } else {
                    cooling.add(c to rec.resetAtMillis)
                }
            }
            cooling.sortBy { it.second }
            return healthy + cooling.map { it.first }
        }
    }

    fun markImageSuccess(slotKey: String) {
        synchronized(lock) {
            records.remove(slotKey)
            activeImageEngineId = slotKey
            saveToDisk()
        }
    }

    fun markFailed(slotKey: String, durationMs: Long, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val prev = records[slotKey]
            records[slotKey] = EngineLimitRecord(
                resetAtMillis = nowMs + durationMs.coerceAtLeast(1_000L),
                isQuotaExhausted = durationMs >= 5L * 60_000L,
                rateLimitHits = (prev?.rateLimitHits ?: 0) + 1
            )
            if (activeImageEngineId == slotKey) {
                activeImageEngineId = null
            }
            saveToDisk()
        }
    }

    fun clear(engineId: String) {
        synchronized(lock) {
            records.remove(engineId)
            saveToDisk()
        }
    }

    fun resetAll(defaultFirstId: String? = null) {
        synchronized(lock) {
            records.clear()
            activeTextEngineId = defaultFirstId
            activeImageEngineId = null
            lastSwitchMessage = null
            saveToDisk()
        }
    }

    private fun isBlockedLocked(engineId: String, nowMs: Long): Boolean {
        val rec = records[engineId] ?: return false
        return nowMs < rec.resetAtMillis
    }

    private fun purgeExpiredLocked(nowMs: Long) {
        val expired = records.entries.filter { nowMs >= it.value.resetAtMillis }.map { it.key }
        if (expired.isNotEmpty()) {
            expired.forEach { records.remove(it) }
            saveToDisk()
        }
    }

    private fun loadFromDisk() {
        val file = stateFile ?: return
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText())
            resetCycle = QuotaResetCycle.fromHours(root.optInt("resetHours", 24))
            activeTextEngineId = root.optString("activeTextEngineId").takeIf { it.isNotBlank() }
            activeImageEngineId = root.optString("activeImageEngineId").takeIf { it.isNotBlank() }
            lastSwitchMessage = root.optString("lastSwitchMessage").takeIf { it.isNotBlank() }
            val recObj = root.optJSONObject("records") ?: JSONObject()
            val now = System.currentTimeMillis()
            val keys = recObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = recObj.optJSONObject(id) ?: continue
                val resetAt = item.optLong("resetAtMillis", 0L)
                if (resetAt > now) {
                    records[id] = EngineLimitRecord(
                        resetAtMillis = resetAt,
                        isQuotaExhausted = item.optBoolean("isQuotaExhausted", false),
                        rateLimitHits = item.optInt("rateLimitHits", 0),
                        lastReason = item.optString("lastReason", "")
                    )
                }
            }
        }
    }

    private fun saveToDisk() {
        val file = stateFile ?: return
        runCatching {
            file.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val recObj = JSONObject()
            records.forEach { (id, rec) ->
                recObj.put(
                    id,
                    JSONObject()
                        .put("resetAtMillis", rec.resetAtMillis)
                        .put("isQuotaExhausted", rec.isQuotaExhausted)
                        .put("rateLimitHits", rec.rateLimitHits)
                        .put("lastReason", rec.lastReason)
                )
            }
            val root = JSONObject()
                .put("resetHours", resetCycle.hours)
                .put("activeTextEngineId", activeTextEngineId.orEmpty())
                .put("activeImageEngineId", activeImageEngineId.orEmpty())
                .put("lastSwitchMessage", lastSwitchMessage.orEmpty())
                .put("records", recObj)
            file.writeText(root.toString())
        }
    }

    companion object {
        const val SHORT_QUOTA_COOLDOWN_MS = 3L * 60_000L
        const val TRANSIENT_COOLDOWN_MS = 25_000L
    }
}

fun formatRemainingResetBn(resetAtMillis: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffSec = ((resetAtMillis - nowMs) / 1000L).coerceAtLeast(0L)
    if (diffSec <= 0L) return "প্রস্তুত"
    val hours = diffSec / 3600L
    val mins = (diffSec % 3600L) / 60L
    val secs = diffSec % 60L
    return when {
        hours > 0 -> "${hours}ঘ ${mins}মি"
        mins > 0 -> "${mins}মি ${secs}সে"
        else -> "${secs}সে"
    }
}
