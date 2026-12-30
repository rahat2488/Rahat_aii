package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.local.CurrentAffairCard
import com.example.data.model.Difficulty
import com.example.data.model.Question
import com.example.data.model.StudyCurriculum
import com.example.data.model.Subject
import com.example.data.model.VocabEntry
import com.example.data.parser.ParsedQuestionDraft
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

private const val TAG = "RahatAiEngine"
private const val HYDROGEN_TIMEOUT_MS = 22_000L
private const val FLASH_LITE_TIMEOUT_MS = 28_000L
private const val FLASH_38_TIMEOUT_MS = 30_000L
private const val COACH_LITE_TIMEOUT_MS = 18_000L
private const val COACH_FLASH_38_TIMEOUT_MS = 20_000L
private const val COACH_HYDROGEN_TIMEOUT_MS = 22_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val COOLDOWN_QUOTA_MS = 45_000L
private const val COOLDOWN_TRANSIENT_MS = 20_000L
private const val DEFAULT_MCQ_BATCH_SIZE = 5
private const val RETRY_MCQ_BATCH_SIZE = 3
private const val BATCH_PACING_MS = 650L
private const val RETRY_BACKOFF_MS = 1_200L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:408|429|500|502|503|504)\\b")
private val NON_FALLBACK_AUTH_REGEX = Regex("\\b(?:401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "internal",
    "try again",
)

sealed interface AiImageState {
    data object Idle : AiImageState
    data object Loading : AiImageState
    data class Success(val bitmap: Bitmap) : AiImageState
    data class Error(val message: String) : AiImageState
}

data class GeneratedCurrentAffair(
    val subject: String,
    val title: String,
    val fact: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class RahatAiEngine(private val appContext: Context) {

    val localCache: AiLocalCache = AiLocalCache(appContext)
    val quotaManager: SequentialAiQuotaManager = SequentialAiQuotaManager(localCache.quotaChainFile())
    private val externalAiClient: ExternalAiClient = ExternalAiClient()

    // Using Schema.string for difficulty avoids strict enum rejection across Gemini models.
    private val mcqBatchSchema: Schema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Question stem in authentic Bangladesh exam style (Bangla for Bangla/GK, English for English grammar/vocab)"),
                        "optionA" to Schema.string(description = "Option A"),
                        "optionB" to Schema.string(description = "Option B"),
                        "optionC" to Schema.string(description = "Option C"),
                        "optionD" to Schema.string(description = "Option D"),
                        "correctIndex" to Schema.integer(description = "0 for A, 1 for B, 2 for C, 3 for D"),
                        "explanation" to Schema.string(description = "Concise explanation in Bengali citing exact rule, line, character, or fact"),
                        "source" to Schema.string(description = "Realistic Bangladesh admission/job exam reference tag such as DU A 2022-23, CU B 2021-22, RU 2020-21, GST 2023-24, 44th BCS, or DU/BCS Standard"),
                        "difficulty" to Schema.string(description = "EASY, MEDIUM, or HARD")
                    )
                ),
                description = "List of unique, high-precision multiple choice questions strictly on the requested topic"
            )
        )
    )

    private fun mcqConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mcqBatchSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMcqModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL; use LOW for fast reliable JSON
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = mcqConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMcqModel: GenerativeModel by lazy {
        // Ultra-fast high-quota Gemini Flash-Lite fallback (supports MINIMAL)
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = mcqConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val tertiaryMcqModel: GenerativeModel by lazy {
        // Third independent supported Gemini 3.x pool (requires LOW, never MINIMAL)
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = mcqConfig(ThinkingLevel.LOW)
        )
    }

    private val currentAffairsSchema: Schema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "subject" to Schema.string(description = "GK, BANGLA, or ENGLISH"),
                        "title" to Schema.string(description = "Short Bengali headline"),
                        "fact" to Schema.string(description = "1-2 line high-yield fact or rule in Bengali"),
                        "question" to Schema.string(description = "Short admission-standard MCQ stem"),
                        "optionA" to Schema.string(description = "Option A"),
                        "optionB" to Schema.string(description = "Option B"),
                        "optionC" to Schema.string(description = "Option C"),
                        "optionD" to Schema.string(description = "Option D"),
                        "correctIndex" to Schema.integer(description = "0 for A, 1 for B, 2 for C, 3 for D"),
                        "explanation" to Schema.string(description = "Short explanation in Bengali")
                    )
                ),
                description = "Exactly 5 high-yield daily study cards"
            )
        )
    )

    private fun currentAffairsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = currentAffairsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val currentAffairsHydrogenModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = currentAffairsConfig(ThinkingLevel.LOW)
        )
    }

    private val currentAffairsLiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = currentAffairsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val currentAffairsFlash38Model: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = currentAffairsConfig(ThinkingLevel.LOW)
        )
    }

    private val vocabImageModel: GenerativeModel by lazy {
        // gemini-nano-banana-2.1 supports MINIMAL/MEDIUM/HIGH (never LOW)
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val vocabImageFallbackModel: GenerativeModel by lazy {
        // High-volume, low-latency Gemini Flash-Lite image model for transient 429/503/timeout failover
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val vocabImageProFallbackModel: GenerativeModel by lazy {
        // Third independent supported Nano Banana image model tier
        Firebase.ai.generativeModel(
            modelName = "gemini-3-pro-image",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val smartCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val smartCoachFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val smartCoachHydrogenModel: GenerativeModel by lazy {
        // Third independent supported model tier for explanations, coach, and written grading
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private fun isNonFallbackAuthError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "app check" in msg ||
            "unauthenticated" in msg ||
            "permission_denied" in msg ||
            NON_FALLBACK_AUTH_REGEX.containsMatchIn(msg)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is AiHttpException) {
            return e.isRateOrQuotaError || e.statusCode in setOf(408, 500, 502, 503, 504)
        }
        val simpleName = e::class.java.simpleName.lowercase()
        if ("responsestopped" in simpleName || "serialization" in simpleName || "timeout" in simpleName) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isNonFallbackAuthError(e)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun isQuotaOrRateLimitError(e: Throwable): Boolean {
        if (e is QuotaExceededException) return true
        if (e is AiHttpException && e.isRateOrQuotaError) return true
        val msg = e.message.orEmpty().lowercase()
        return "429" in msg || "quota" in msg || "resource_exhausted" in msg ||
            "resource exhausted" in msg || "rate limit" in msg || "too many requests" in msg ||
            "insufficient_quota" in msg || "credit" in msg
    }

    private fun isHardDailyQuotaError(e: Throwable): Boolean {
        if (e is AiHttpException && (e.isDailyOrHardQuota || e.isAccountWideBlock)) return true
        val msg = e.message.orEmpty().lowercase()
        return "insufficient_quota" in msg ||
            "exceeded your current quota" in msg ||
            "no credits" in msg ||
            "credit balance" in msg ||
            "credits remaining" in msg ||
            "daily" in msg ||
            "per day" in msg ||
            "rpd" in msg ||
            "tpd" in msg ||
            "billing" in msg ||
            "invalid api key" in msg ||
            "incorrect api key" in msg
    }

    private fun isAccountBlockOrAuthError(e: Throwable): Boolean {
        if (e is AiHttpException && e.isAccountWideBlock) return true
        return isNonFallbackAuthError(e as? Exception ?: return false)
    }

    private fun summarizeProviderFailure(engine: AiProviderEngine, e: Throwable): AiProviderFailure {
        val statusCode = (e as? AiHttpException)?.statusCode
        val raw = e.message.orEmpty().replace('\n', ' ').trim()
        val lower = raw.lowercase()
        val summaryBn = when {
            "unknownhost" in lower || "unable to resolve host" in lower || "failed to connect" in lower || "connection reset" in lower ->
                "নেটওয়ার্ক/DNS সংযোগ ব্যর্থ"
            e is TimeoutCancellationException || e is RequestTimeoutException || "sockettimeout" in lower ->
                "সময় শেষ (Timeout)"
            "no credits" in lower || "credit balance" in lower || "credits remaining" in lower || statusCode == 402 ->
                "ক্রেডিট শেষ (${statusCode ?: 429})"
            "insufficient_quota" in lower || "exceeded your current quota" in lower ->
                "কোটা/ব্যালেন্স শেষ (429)"
            statusCode == 401 || "invalid api key" in lower || "incorrect api key" in lower ->
                "API Key ভুল/মেয়াদোত্তীর্ণ (401)"
            "app check" in lower || statusCode == 403 || "403" in lower ->
                "App Check/অনুমতি ব্যর্থ (403)"
            statusCode == 404 || "not found" in lower || "does not exist" in lower || "decommissioned" in lower ->
                "মডেল পাওয়া যায়নি/বন্ধ (404)"
            e is QuotaExceededException || statusCode == 429 || "429" in lower || "rate limit" in lower || "resource_exhausted" in lower ->
                "রেট লিমিট/কোটা পূর্ণ (429)"
            raw.isNotBlank() -> raw.take(80)
            else -> "অজানা ত্রুটি"
        }
        return AiProviderFailure(
            engine = engine,
            summaryBn = summaryBn,
            rawDetail = raw.take(140),
            statusCode = statusCode
        )
    }

    private fun buildFinalFailure(
        failures: List<AiProviderFailure>,
        lastError: Throwable?,
        fallbackMessage: String
    ): Throwable = when {
        failures.size > 1 -> AllAiProvidersFailedException(failures = failures, primaryCause = lastError)
        lastError != null -> lastError
        else -> IllegalStateException(fallbackMessage)
    }

    fun getResetCycle(): QuotaResetCycle = quotaManager.getResetCycle()

    fun setResetCycle(cycle: QuotaResetCycle) {
        quotaManager.setResetCycle(cycle)
    }

    fun resetAllAiQuotas() {
        val firstId = MultiAiConfig.resolveFallbackOrder(AiProviderEngine.AUTO).firstOrNull()?.id
        quotaManager.resetAll(defaultFirstId = firstId)
    }

    private fun geminiMcqModelFor(engine: AiProviderEngine): Pair<GenerativeModel, Long>? = when (engine) {
        AiProviderEngine.GEMINI_HYDROGEN -> primaryMcqModel to HYDROGEN_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_LITE -> fallbackMcqModel to FLASH_LITE_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_38 -> tertiaryMcqModel to FLASH_38_TIMEOUT_MS
        else -> null
    }

    private fun geminiCoachModelFor(engine: AiProviderEngine): Pair<GenerativeModel, Long>? = when (engine) {
        AiProviderEngine.GEMINI_HYDROGEN -> smartCoachHydrogenModel to COACH_HYDROGEN_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_LITE -> smartCoachModel to COACH_LITE_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_38 -> smartCoachFallbackModel to COACH_FLASH_38_TIMEOUT_MS
        else -> null
    }

    private fun resolveSequentialCandidateEngines(
        preferredProvider: AiProviderEngine
    ): List<AiProviderEngine> {
        val configuredList = MultiAiConfig.resolveFallbackOrder(preferredProvider)
        val configuredIds = configuredList.map { it.id }
        val explicitStartId = if (preferredProvider == AiProviderEngine.AUTO) null else preferredProvider.id
        val orderedIds = quotaManager.getExecutionOrder(
            configuredIds = configuredIds,
            explicitStartId = explicitStartId
        )
        val byId = configuredList.associateBy { it.id }
        return orderedIds.mapNotNull { byId[it] }
    }

    private fun handleEngineFailure(
        engine: AiProviderEngine,
        configuredList: List<AiProviderEngine>,
        error: Exception,
        isTimeout: Boolean,
        updateStickyPointer: Boolean
    ): AiProviderEngine? {
        val configuredIds = configuredList.map { it.id }
        val isQuota = !isTimeout && isQuotaOrRateLimitError(error)
        val isHardDaily = !isTimeout && isHardDailyQuotaError(error)
        val retryAfterMs = (error as? AiHttpException)?.retryAfterMs
        val nextId = quotaManager.recordFailureAndAdvance(
            engineId = engine.id,
            configuredIds = configuredIds,
            isQuotaLimit = isQuota,
            isHardDailyQuota = isHardDaily,
            customDurationMs = retryAfterMs,
            reason = error.message.orEmpty(),
            updateStickyPointer = updateStickyPointer
        )
        return AiProviderEngine.concreteEngines().firstOrNull { it.id == nextId }
    }

    fun getAiChainSnapshot(lastHealthMap: Map<AiProviderEngine, AiProviderHealth> = emptyMap()): AiChainSnapshot {
        val now = System.currentTimeMillis()
        val configuredOrder = MultiAiConfig.resolveFallbackOrder(AiProviderEngine.AUTO)
        val activeId = quotaManager.getActiveEngineId(configuredOrder.map { it.id }, now)
        val activeEngine = AiProviderEngine.concreteEngines().firstOrNull { it.id == activeId }
            ?: AiProviderEngine.GEMINI_HYDROGEN
        val providers = AiProviderEngine.concreteEngines().map { engine ->
            val configured = MultiAiConfig.isEngineConfigured(engine)
            val rec = quotaManager.getLimitRecord(engine.id, now)
            val isCooling = rec != null && now < rec.resetAtMillis
            val isExhausted = isCooling && rec!!.isQuotaExhausted
            val remainingBn = if (isCooling) formatRemainingResetBn(rec!!.resetAtMillis, now) else ""
            val isActive = configured && engine.id == activeEngine.id && !isCooling
            val prevPing = lastHealthMap[engine]
            val statusText = when {
                !configured -> "নিষ্ক্রিয় • Secrets প্যানেলে ${engine.secretName} যোগ করলে চালু"
                isExhausted -> "লিমিট শেষ • রিসেট বাকি: $remainingBn (${engine.resetWindowBn})"
                isCooling -> "সাময়িক বিরতি ($remainingBn) • পরের AI চালু আছে"
                isActive -> "বর্তমানে চালু (Active) • ${engine.resetWindowBn}"
                engine.isKeyless -> "প্রস্তুত (Standby) • কী-লেস (${engine.resetWindowBn})"
                else -> "প্রস্তুত (Standby) • ${engine.resetWindowBn}"
            }
            AiProviderHealth(
                engine = engine,
                isConfigured = configured,
                isCurrentActive = isActive,
                isCoolingDown = isCooling,
                isQuotaExhausted = isExhausted,
                resetAtMillis = rec?.resetAtMillis ?: 0L,
                resetRemainingBn = remainingBn,
                statusTextBn = statusText,
                lastPingOk = prevPing?.lastPingOk,
                latencyMs = prevPing?.latencyMs,
                detailText = prevPing?.detailText ?: rec?.lastReason?.takeIf { it.isNotBlank() }
            )
        }
        return AiChainSnapshot(
            activeEngine = activeEngine,
            resetCycle = quotaManager.getResetCycle(),
            lastSwitchMessage = quotaManager.getLastSwitchMessage(),
            providers = providers
        )
    }

    fun getProviderStatuses(): List<AiProviderHealth> = getAiChainSnapshot().providers

    suspend fun runLiveHealthCheck(): List<AiProviderHealth> {
        val engines = AiProviderEngine.concreteEngines()
        val pingResults = mutableMapOf<AiProviderEngine, AiProviderHealth>()
        for (engine in engines) {
            if (!MultiAiConfig.isEngineConfigured(engine)) {
                pingResults[engine] = AiProviderHealth(
                    engine = engine,
                    isConfigured = false,
                    statusTextBn = "নিষ্ক্রিয় • Secrets প্যানেলে ${engine.secretName} যোগ করলে চালু",
                    lastPingOk = false
                )
                continue
            }
            val start = System.currentTimeMillis()
            val pingResult = runCatching {
                when {
                    engine.isFirebaseGemini -> {
                        val (model, _) = geminiCoachModelFor(engine)!!
                        withTimeout(15_000L) {
                            model.generateContent("Reply with OK").text.orEmpty().trim()
                        }
                    }
                    engine.isExternal -> withTimeout(12_000L) {
                        externalAiClient.generateCompatibleText(engine, "Reply with OK", maxTokens = 64)
                    }
                    else -> "OK"
                }
            }
            val elapsed = System.currentTimeMillis() - start
            pingResult.fold(
                onSuccess = { reply ->
                    quotaManager.clear(engine.id)
                    pingResults[engine] = AiProviderHealth(
                        engine = engine,
                        isConfigured = true,
                        statusTextBn = "সচল (${elapsed} ms)",
                        lastPingOk = reply.isNotBlank(),
                        latencyMs = elapsed
                    )
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    val configuredList = MultiAiConfig.resolveFallbackOrder(AiProviderEngine.AUTO)
                    val summary = summarizeProviderFailure(engine, err)
                    if (err is Exception && (isQuotaOrRateLimitError(err) || isTransientAiFailure(err) || isAccountBlockOrAuthError(err))) {
                        handleEngineFailure(
                            engine = engine,
                            configuredList = configuredList,
                            error = err,
                            isTimeout = err is TimeoutCancellationException,
                            updateStickyPointer = false
                        )
                    }
                    pingResults[engine] = AiProviderHealth(
                        engine = engine,
                        isConfigured = true,
                        isCoolingDown = quotaManager.isCoolingDown(engine.id),
                        statusTextBn = "ব্যর্থ: ${summary.summaryBn}",
                        lastPingOk = false,
                        latencyMs = elapsed,
                        detailText = summary.rawDetail.ifBlank { summary.summaryBn }
                    )
                }
            )
        }
        return getAiChainSnapshot(pingResults).providers
    }

    private suspend fun <T> runMcqCascade(
        preferFastLite: Boolean,
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO,
        prompt: String,
        parse: (String) -> T,
        onSwitchEngine: (from: AiProviderEngine, to: AiProviderEngine) -> Unit = { _, _ -> }
    ): Pair<T, AiProviderEngine> {
        val configuredList = MultiAiConfig.resolveFallbackOrder(preferredProvider)
        val ordered = if (preferredProvider == AiProviderEngine.AUTO) {
            val activeChain = resolveSequentialCandidateEngines(AiProviderEngine.AUTO)
            if (preferFastLite && activeChain.firstOrNull() == AiProviderEngine.GEMINI_HYDROGEN &&
                !quotaManager.isCoolingDown(AiProviderEngine.GEMINI_FLASH_LITE.id) &&
                AiProviderEngine.GEMINI_FLASH_LITE in activeChain
            ) {
                listOf(AiProviderEngine.GEMINI_FLASH_LITE) + activeChain.filter { it != AiProviderEngine.GEMINI_FLASH_LITE }
            } else {
                activeChain
            }
        } else {
            resolveSequentialCandidateEngines(preferredProvider)
        }.toList()

        val failures = mutableListOf<AiProviderFailure>()
        var lastError: Exception? = null
        var skipRemainingGemini = false
        for ((index, engine) in ordered.withIndex()) {
            if (skipRemainingGemini && engine.isFirebaseGemini) {
                continue
            }
            try {
                val result: T = when {
                    engine.isFirebaseGemini -> {
                        val (model, timeoutMs) = geminiMcqModelFor(engine)!!
                        withTimeout(timeoutMs) {
                            val rawStreamed = runCatching {
                                val buffer = StringBuilder()
                                model.generateContentStream(prompt).collect { chunk ->
                                    val delta = chunk.text
                                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                                }
                                buffer.toString()
                            }.getOrDefault("")
                            val firstTry = if (rawStreamed.isNotBlank()) {
                                runCatching { parse(rawStreamed) }.getOrNull()
                            } else null
                            firstTry ?: parse(model.generateContent(prompt).text.orEmpty())
                        }
                    }
                    engine.isExternal -> {
                        val raw = withTimeout(35_000L) {
                            externalAiClient.generateCompatibleText(
                                engine = engine,
                                prompt = prompt + "\n\nReturn ONLY a raw JSON object matching: {\"questions\":[{\"text\":\"\",\"optionA\":\"\",\"optionB\":\"\",\"optionC\":\"\",\"optionD\":\"\",\"correctIndex\":0,\"explanation\":\"\",\"source\":\"\",\"difficulty\":\"MEDIUM\"}]}",
                                expectJson = true,
                                maxTokens = 4096
                            )
                        }
                        parse(raw)
                    }
                    else -> continue
                }
                quotaManager.markSuccess(engine.id, makeStickyActive = (preferredProvider == AiProviderEngine.AUTO && !preferFastLite))
                return result to engine
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                val next = handleEngineFailure(
                    engine = engine,
                    configuredList = configuredList,
                    error = e,
                    isTimeout = true,
                    updateStickyPointer = (preferredProvider == AiProviderEngine.AUTO)
                )
                if (next != null) onSwitchEngine(engine, next)
                Log.w(TAG, "MCQ engine '${engine.id}' timed out (${index + 1}/${ordered.size})", e)
                failures.add(summarizeProviderFailure(engine, e))
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "MCQ engine '${engine.id}' failed: ${e::class.java.simpleName}: ${e.message}", e)
                failures.add(summarizeProviderFailure(engine, e))
                if (engine.isFirebaseGemini && isNonFallbackAuthError(e)) {
                    skipRemainingGemini = true
                }
                val next = handleEngineFailure(
                    engine = engine,
                    configuredList = configuredList,
                    error = e,
                    isTimeout = false,
                    updateStickyPointer = (preferredProvider == AiProviderEngine.AUTO)
                )
                if (next != null) onSwitchEngine(engine, next)
                lastError = e
                if (index < ordered.lastIndex) {
                    delay(300L)
                    currentCoroutineContext().ensureActive()
                }
            }
        }

        throw buildFinalFailure(
            failures = failures,
            lastError = lastError,
            fallbackMessage = "কোনো চালু AI ইঞ্জিন থেকে প্রশ্ন পাওয়া যায়নি।"
        )
    }

    private fun buildMcqPrompt(
        subject: Subject,
        topic: String,
        dayNumber: Int,
        batchSize: Int,
        avoidStems: List<String>,
        focusExamTag: String,
        customExtraRules: String = "",
        forbiddenSiblingTopics: List<String> = if (dayNumber in 1..22) {
            StudyCurriculum.siblingTopicsOnSameDay(dayNumber, topic)
        } else emptyList()
    ): String = buildString {
        appendLine("You are an expert Bangladesh University Admission (DU, CU, RU, JU, JnU, GST) & BCS/PSC MCQ setter.")
        appendLine("Generate EXACTLY $batchSize unique, accurate Multiple Choice Questions STRICTLY AND EXCLUSIVELY on this single selected topic:")
        appendLine("- Subject: ${subject.labelBn} (${subject.name})")
        appendLine("- Selected Single Topic (STRICT LOCK): $topic")
        if (forbiddenSiblingTopics.isNotEmpty()) {
            appendLine("- FORBIDDEN OTHER TOPICS (from the same day — DO NOT include ANY question from these): ${forbiddenSiblingTopics.joinToString(", ")}")
        }
        appendLine("- Standard: $focusExamTag")
        appendLine()
        appendLine("Rules:")
        appendLine("1. STRICT SINGLE-TOPIC LOCK: 100% of every single question MUST test ONLY '$topic' in ${subject.labelBn}. NEVER generate questions from the entire day's syllabus or any neighboring/other topic (${forbiddenSiblingTopics.joinToString(", ").ifBlank { "none" }}).")
        appendLine("2. Test high-yield exam details specific to '$topic' (rules, exceptions, characters, quotes, dates, articles, facts, usage).")
        appendLine("3. When a question asks about a specific underlined word, phrase, clause, or কারক, wrap ONLY that target span inside <u>...</u> (never wrap blank underscores '_____' with <u>). Preserve exact commas, semicolons, quotes, and দাঁড়ি (।).")
        appendLine("4. Keep 'explanation' short, clear, and accurate in Bengali (1-2 sentences).")
        appendLine("5. Set 'source' to a realistic exam tag (e.g., 'DU B 2021-22', 'GST 2023-24', '45th BCS', or 'DU/BCS Standard').")
        appendLine("6. Each item needs 4 distinct options (optionA..optionD) and correctIndex in 0..3.")
        appendLine("7. Set 'difficulty' to EASY, MEDIUM, or HARD.")
        if (subject == Subject.ENGLISH) {
            appendLine("8. Write question stem and options in English; write 'explanation' in Bengali.")
        } else {
            appendLine("8. Write question stem, options, and explanation in clean Unicode Bengali.")
        }
        val compactAvoid = avoidStems
            .takeLast(12)
            .map { it.replace('\n', ' ').trim().take(70) }
            .filter { it.isNotBlank() }
        if (compactAvoid.isNotEmpty()) {
            appendLine("9. Do NOT repeat these stems: ${compactAvoid.joinToString(" | ")}")
        }
        if (customExtraRules.isNotBlank()) {
            appendLine("10. Admin Extra Instructions: ${customExtraRules.trim()}")
        }
    }

    private fun parseCorrectIndex(obj: JSONObject): Int {
        val raw = obj.opt("correctIndex") ?: obj.opt("answerIndex") ?: obj.opt("correctAnswer") ?: obj.opt("answer")
        return when (raw) {
            is Number -> raw.toInt().coerceIn(0, 3)
            is String -> {
                val cleaned = raw.trim().uppercase()
                when {
                    cleaned == "A" || cleaned == "ক" -> 0
                    cleaned == "B" || cleaned == "খ" -> 1
                    cleaned == "C" || cleaned == "গ" -> 2
                    cleaned == "D" || cleaned == "ঘ" -> 3
                    cleaned.toIntOrNull() != null -> cleaned.toInt().coerceIn(0, 3)
                    else -> 0
                }
            }
            else -> 0
        }
    }

    private fun extractOptionObjectsFromJson(trimmed: String): List<JSONObject> {
        val primaryArray = runCatching {
            val root = try {
                JSONObject(trimmed)
            } catch (_: Exception) {
                val start = trimmed.indexOf('{')
                val end = trimmed.lastIndexOf('}')
                if (start >= 0 && end > start) JSONObject(trimmed.substring(start, end + 1)) else null
            }
            root?.optJSONArray("questions") ?: root?.optJSONArray("items")
        }.getOrNull()

        if (primaryArray != null && primaryArray.length() > 0) {
            return buildList {
                for (i in 0 until primaryArray.length()) {
                    primaryArray.optJSONObject(i)?.let(::add)
                }
            }
        }

        // Fallback recovery for truncated or prose-wrapped JSON: salvage balanced leaf MCQ objects
        val salvaged = mutableListOf<JSONObject>()
        var depth = 0
        var startIdx = -1
        var inString = false
        var escaped = false
        for (i in trimmed.indices) {
            val ch = trimmed[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) startIdx = i
                    else if (depth == 1) startIdx = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (startIdx >= 0 && depth >= 0) {
                        val candidate = trimmed.substring(startIdx, i + 1)
                        if (("\"optionA\"" in candidate || "\"options\"" in candidate) &&
                            ("\"text\"" in candidate || "\"question\"" in candidate || "\"stem\"" in candidate)
                        ) {
                            runCatching { JSONObject(candidate) }.getOrNull()?.let(salvaged::add)
                        }
                        if (depth == 0 || depth == 1) startIdx = -1
                    }
                }
            }
        }
        return salvaged
    }

    private fun parseMcqBatchJson(
        rawText: String,
        subject: Subject,
        topic: String,
        dayNumber: Int,
        focusExamTag: String,
        seenNorm: MutableSet<String>
    ): List<ParsedQuestionDraft> {
        val trimmed = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (trimmed.isBlank()) throw IllegalStateException("AI থেকে খালি উত্তর এসেছে।")

        val objects = extractOptionObjectsFromJson(trimmed)
        if (objects.isEmpty()) {
            throw IllegalStateException("AI উত্তরের ফরম্যাট সঠিক নয় (questions পাওয়া যায়নি)।")
        }

        val parsed = mutableListOf<ParsedQuestionDraft>()
        for (obj in objects) {
            val text = obj.optString("text")
                .ifBlank { obj.optString("question") }
                .ifBlank { obj.optString("stem") }
                .trim()
            val optArray = obj.optJSONArray("options")
            val optA = obj.optString("optionA").ifBlank { optArray?.optString(0).orEmpty() }.trim()
            val optB = obj.optString("optionB").ifBlank { optArray?.optString(1).orEmpty() }.trim()
            val optC = obj.optString("optionC").ifBlank { optArray?.optString(2).orEmpty() }.trim()
            val optD = obj.optString("optionD").ifBlank { optArray?.optString(3).orEmpty() }.trim()
            if (text.isBlank() || optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) continue

            val distinctCount = listOf(optA, optB, optC, optD).map { normalizeStem(it) }.toSet().size
            if (distinctCount < 3) continue

            val norm = normalizeStem(text)
            if (!seenNorm.add(norm)) continue

            val correctIdx = parseCorrectIndex(obj)
            val explanation = obj.optString("explanation").trim()
            val source = obj.optString("source").trim().ifBlank { "AI • ${focusExamTag.take(24)}" }
            val diff = Difficulty.fromRaw(obj.optString("difficulty"))

            parsed.add(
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
                    dayNumber = dayNumber.coerceIn(0, 22),
                    source = source,
                    difficulty = diff,
                    tags = listOf("ai_generated", "day_$dayNumber", topic.take(30))
                )
            )
        }
        if (parsed.isEmpty()) {
            throw IllegalStateException("AI থেকে কোনো বৈধ নতুন প্রশ্ন পাওয়া যায়নি।")
        }
        return parsed
    }

    private fun normalizeStem(text: String): String =
        text.lowercase().replace(Regex("\\s+"), " ").trim()

    suspend fun generateTopicMcqs(
        subject: Subject,
        topic: String,
        dayNumber: Int,
        count: Int,
        excludeStems: List<String> = emptyList(),
        focusExamTag: String = "DU, CU, RU, JU, JnU, GST & 10th–47th BCS/PSC",
        customExtraRules: String = "",
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO,
        onProgress: (generated: Int, target: Int, statusText: String) -> Unit = { _, _, _ -> }
    ): Result<List<ParsedQuestionDraft>> = runCatching {
        val targetCount = count.coerceIn(1, 100)
        val collected = mutableListOf<ParsedQuestionDraft>()
        val seenNorm = excludeStems.map { normalizeStem(it) }.toMutableSet()
        var consecutiveEmptyBatches = 0
        var preferFastLite = false
        var lastBatchError: Throwable? = null

        onProgress(0, targetCount, "AI প্রশ্ন তৈরি শুরু করছে: 0 / $targetCount...")

        while (collected.size < targetCount && consecutiveEmptyBatches < 3) {
            currentCoroutineContext().ensureActive()
            val remaining = targetCount - collected.size
            val initialBatchSize = remaining.coerceAtMost(DEFAULT_MCQ_BATCH_SIZE)

            var batchResult: List<ParsedQuestionDraft>? = null
            for (attempt in 0..2) {
                val requestSize = when (attempt) {
                    0 -> initialBatchSize
                    1 -> remaining.coerceAtMost(RETRY_MCQ_BATCH_SIZE)
                    else -> remaining.coerceAtMost(2).coerceAtLeast(1)
                }
                val useFastLite = preferFastLite || attempt > 0
                try {
                    val prompt = buildMcqPrompt(
                        subject = subject,
                        topic = topic,
                        dayNumber = dayNumber,
                        batchSize = requestSize,
                        avoidStems = seenNorm.toList(),
                        focusExamTag = focusExamTag,
                        customExtraRules = customExtraRules
                    )
                    val (parsedBatch, usedEngine) = runMcqCascade(
                        preferFastLite = useFastLite,
                        preferredProvider = preferredProvider,
                        prompt = prompt,
                        parse = { raw ->
                            parseMcqBatchJson(
                                rawText = raw,
                                subject = subject,
                                topic = topic,
                                dayNumber = dayNumber,
                                focusExamTag = focusExamTag,
                                seenNorm = seenNorm
                            )
                        },
                        onSwitchEngine = { from, to ->
                            onProgress(
                                collected.size,
                                targetCount,
                                "${from.shortLabel} লিমিট শেষ → অটো ${to.shortLabel} চালু..."
                            )
                        }
                    )
                    batchResult = parsedBatch
                    onProgress(
                        (collected.size + parsedBatch.size).coerceAtMost(targetCount),
                        targetCount,
                        "${usedEngine.shortLabel} • '$topic': ${(collected.size + parsedBatch.size).coerceAtMost(targetCount)} / $targetCount..."
                    )
                    if (attempt > 0) preferFastLite = true
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastBatchError = e
                    Log.w(TAG, "MCQ batch failed (attempt ${attempt + 1}/3, collected=${collected.size}/$targetCount): ${e.message}", e)
                    if (isNonFallbackAuthError(e)) {
                        if (collected.isNotEmpty()) break else throw e
                    }
                    if (attempt < 2) {
                        onProgress(
                            collected.size,
                            targetCount,
                            "পুনরায় চেষ্টা করা হচ্ছে (${collected.size}/$targetCount সম্পন্ন)..."
                        )
                        delay(RETRY_BACKOFF_MS)
                        currentCoroutineContext().ensureActive()
                    }
                }
            }

            if (batchResult.isNullOrEmpty()) {
                consecutiveEmptyBatches++
                // If we already have valid questions and a later batch hit a hard error, return what we collected!
                if (collected.isNotEmpty()) {
                    Log.w(TAG, "Returning ${collected.size} partial AI MCQs after batch failure.")
                    break
                }
            } else {
                consecutiveEmptyBatches = 0
                collected.addAll(batchResult)
                onProgress(
                    collected.size.coerceAtMost(targetCount),
                    targetCount,
                    "AI প্রশ্ন তৈরি হচ্ছে: ${collected.size.coerceAtMost(targetCount)} / $targetCount টি সম্পন্ন..."
                )
                if (collected.size < targetCount) {
                    delay(BATCH_PACING_MS)
                }
            }
        }

        if (collected.isEmpty()) {
            throw (lastBatchError ?: IllegalStateException("এই টপিকে নতুন প্রশ্ন তৈরি হয়নি। পুনরায় চেষ্টা করুন।"))
        }
        collected.take(targetCount)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "Failed to generate AI MCQs for $topic", e)
    }

    private fun imageCacheFile(entryId: String): File {
        val dir = File(appContext.cacheDir, "vocab_images")
        if (!dir.exists()) dir.mkdirs()
        val safe = entryId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$safe.jpg")
    }

    suspend fun getCachedVocabImage(entryId: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = imageCacheFile(entryId)
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun downscaleForFlashcard(source: Bitmap, maxWidthPx: Int = 600): Bitmap {
        if (source.width <= maxWidthPx || source.width <= 0 || source.height <= 0) return source
        val targetHeight = (source.height.toFloat() * maxWidthPx / source.width).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, maxWidthPx, targetHeight, true)
    }

    private suspend fun requestImageFromModel(model: GenerativeModel, prompt: String): Bitmap? =
        withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }

    private fun isZeroFreeTierQuotaError(e: Throwable): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "limit: 0" in msg || "limit=0" in msg || "free_tier" in msg || "billing" in msg || "blaze" in msg
    }

    suspend fun generateVocabVisual(entry: VocabEntry): Result<Bitmap> = runCatching {
        getCachedVocabImage(entry.id)?.let { return@runCatching it }

        val prompt = """
            Create a clear, memorable, educational flat-vector style illustration on a clean warm cream background that visually depicts the meaning of the English vocabulary word/phrase:
            Word/Phrase: "${entry.word}"
            Category: ${entry.category}
            Bengali Meaning: ${entry.meaning}
            Show a single unmistakable visual metaphor or real-life scene that helps a student immediately remember its meaning.
            Do NOT render any text, letters, numbers, watermarks, or captions inside the image.
        """.trimIndent()

        val imageCandidates = quotaManager.orderHealthyFirst(
            candidates = listOf(
                "img:gemini-nano-banana-2.1" to vocabImageModel,
                "img:gemini-3.1-flash-lite-image" to vocabImageFallbackModel,
                "img:gemini-3-pro-image" to vocabImageProFallbackModel
            ),
            nameSelector = { it.first }
        )

        var rawBitmap: Bitmap? = null
        var lastImageError: Exception? = null
        for ((index, pair) in imageCandidates.withIndex()) {
            val (name, model) = pair
            try {
                rawBitmap = requestImageFromModel(model, prompt)
                    ?: throw IllegalStateException("AI ছবি ফেরত পাঠায়নি।")
                quotaManager.markImageSuccess(name)
                break
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                quotaManager.markFailed(name, COOLDOWN_TRANSIENT_MS)
                Log.w(TAG, "Image model '$name' timed out for '${entry.word}' (attempt ${index + 1}/${imageCandidates.size})", e)
                lastImageError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Image model '$name' failed for '${entry.word}': ${e.message}", e)
                if (isNonFallbackAuthError(e) || isZeroFreeTierQuotaError(e)) throw e
                if (!isTransientAiFailure(e)) throw e
                quotaManager.markFailed(
                    name,
                    if (isQuotaOrRateLimitError(e)) quotaManager.getResetCycle().durationMs else COOLDOWN_TRANSIENT_MS
                )
                lastImageError = e
                if (index < imageCandidates.lastIndex) {
                    delay(900L)
                    currentCoroutineContext().ensureActive()
                }
            }
        }
        val finalBitmap = rawBitmap ?: throw (lastImageError ?: IllegalStateException("AI ছবি ফেরত পাঠায়নি।"))

        // Compress to crisp 600px progressive-sized JPEG (~25-45 KB) to keep device storage tiny
        val compactBitmap = downscaleForFlashcard(finalBitmap, maxWidthPx = 600)
        withContext(Dispatchers.IO) {
            runCatching {
                FileOutputStream(imageCacheFile(entry.id)).use { out ->
                    compactBitmap.compress(Bitmap.CompressFormat.JPEG, 62, out)
                }
            }
        }
        compactBitmap
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "Failed to generate vocab visual for ${entry.word}", e)
    }

    fun formatAiErrorBn(e: Throwable, isImage: Boolean = false): String {
        if (e is AllAiProvidersFailedException) {
            val header = if (isImage) {
                "এই মুহূর্তে কোনো চালু AI ছবি বিশ্লেষণ করতে পারেনি:"
            } else {
                "সব AI সার্ভিস চেষ্টা করা হয়েছে, কিন্তু কোনোটি থেকে উত্তর পাওয়া যায়নি:"
            }
            val lines = e.failures.joinToString("\n") { f ->
                "• ${f.engine.shortLabel}: ${f.summaryBn}"
            }
            val hint = if (e.failures.any { it.statusCode == 403 || "app check" in it.summaryBn.lowercase() }) {
                "\nটিপস: AI অ্যাসিস্ট্যান্ট > লাইভ টেস্ট চেপে প্রতিটি API Key যাচাই করুন।"
            } else {
                ""
            }
            return "$header\n$lines$hint"
        }
        val msg = e.localizedMessage.orEmpty()
        val lower = msg.lowercase()
        val shortDetail = msg.replace('\n', ' ').trim().take(120)
        val isNetwork = "unknownhost" in lower ||
            "unable to resolve host" in lower ||
            "failed to connect" in lower ||
            "network" in lower ||
            "sockettimeout" in lower ||
            "connection reset" in lower
        return when {
            isNetwork ->
                "ইন্টারনেট সংযোগে সমস্যা হচ্ছে। নেটওয়ার্ক চেক করে আবার চেষ্টা করুন।"
            e is TimeoutCancellationException || e is RequestTimeoutException ->
                "AI রেসপন্স সময় শেষ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
            isImage && ("limit: 0" in lower || "limit=0" in lower || "billing" in lower || "blaze" in lower || "free_tier" in lower) ->
                "Firebase প্রজেক্টে AI ছবি তৈরির জন্য Blaze (Pay-as-you-go) প্ল্যান চালু নেই অথবা ফ্রি কোটা সীমা ০।"
            "no credits" in lower || "credit balance" in lower || "credits remaining" in lower ->
                "সংশ্লিষ্ট AI অ্যাকাউন্টের ক্রেডিট শেষ হয়ে গেছে।" +
                    if (shortDetail.isNotBlank()) "\n($shortDetail)" else ""
            e is QuotaExceededException || "429" in lower || "resource_exhausted" in lower || "quota" in lower ->
                if (isImage) {
                    "এই মুহূর্তে AI ছবি তৈরির কোটা পূর্ণ হয়েছে বা অতিরিক্ত অনুরোধ পাঠানো হয়েছে। কিছুক্ষণ পরে আবার চেষ্টা করুন।" +
                        if (shortDetail.isNotBlank()) "\n($shortDetail)" else ""
                } else {
                    "এই মুহূর্তে AI অনুরোধের সাময়িক কোটা পূর্ণ হয়েছে। ৩০–৬০ সেকেন্ড অপেক্ষা করে আবার চেষ্টা করুন।" +
                        if (shortDetail.isNotBlank()) "\n($shortDetail)" else ""
                }
            "_api_key" in lower || "_token" in lower ->
                msg.take(180)
            "app check" in lower || "403" in lower ->
                "App Check যাচাইকরণ ব্যর্থ হয়েছে (HTTP 403)। ইন্টারনেট ও Google Play Services চালু আছে কিনা দেখুন অথবা অ্যাপটি পুনরায় চালু করুন।" +
                    if (shortDetail.isNotBlank()) "\n($shortDetail)" else ""
            "401" in lower ->
                "API Key সঠিক নয় বা মেয়াদোত্তীর্ণ (HTTP 401)। AI Studio Secrets প্যানেলে key যাচাই করুন।"
            "404" in lower || "not found" in lower ->
                "নির্বাচিত AI মডেলটি সাময়িকভাবে পাওয়া যাচ্ছে না। অনুগ্রহ করে পুনরায় চেষ্টা করুন।"
            msg.isNotBlank() -> "AI সার্ভিসে সাময়িক সমস্যা: $shortDetail"
            else -> "AI থেকে উত্তর পাওয়া যায়নি। আবার চেষ্টা করুন।"
        }
    }

    private suspend fun streamThenUnaryText(model: GenerativeModel, prompt: String): String {
        val streamed = runCatching {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString().trim()
        }.getOrDefault("")
        if (streamed.isNotBlank()) return streamed
        return model.generateContent(prompt).text.orEmpty().trim()
            .ifBlank { throw IllegalStateException("Empty response") }
    }

    private suspend fun generateTextWithEngineCascade(
        prompt: String,
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO,
        history: List<Pair<String, String>> = emptyList()
    ): Pair<String, AiProviderEngine> {
        val configuredList = MultiAiConfig.resolveFallbackOrder(preferredProvider)
        val ordered = resolveSequentialCandidateEngines(preferredProvider)

        val failures = mutableListOf<AiProviderFailure>()
        var lastError: Exception? = null
        var skipRemainingGemini = false
        for ((index, engine) in ordered.withIndex()) {
            if (skipRemainingGemini && engine.isFirebaseGemini) {
                continue
            }
            try {
                val text = when {
                    engine.isFirebaseGemini -> {
                        val (model, timeoutMs) = geminiCoachModelFor(engine)!!
                        withTimeout(timeoutMs) {
                            if (history.isEmpty()) {
                                streamThenUnaryText(model, prompt)
                            } else {
                                val chatHistory = history.takeLast(8).map { (role, msg) ->
                                    content(if (role == "assistant" || role == "model") "model" else "user") {
                                        text(msg)
                                    }
                                }
                                val chat = model.startChat(history = chatHistory)
                                val buffer = StringBuilder()
                                runCatching {
                                    chat.sendMessageStream(prompt).collect { chunk ->
                                        val delta = chunk.text
                                        if (!delta.isNullOrEmpty()) buffer.append(delta)
                                    }
                                }
                                buffer.toString().trim().ifBlank {
                                    chat.sendMessage(prompt).text.orEmpty().trim()
                                        .ifBlank { throw IllegalStateException("Empty response") }
                                }
                            }
                        }
                    }
                    engine.isExternal -> withTimeout(35_000L) {
                        externalAiClient.generateCompatibleText(
                            engine = engine,
                            prompt = prompt,
                            history = history
                        )
                    }
                    else -> continue
                }
                quotaManager.markSuccess(engine.id, makeStickyActive = (preferredProvider == AiProviderEngine.AUTO))
                return text to engine
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                handleEngineFailure(
                    engine = engine,
                    configuredList = configuredList,
                    error = e,
                    isTimeout = true,
                    updateStickyPointer = (preferredProvider == AiProviderEngine.AUTO)
                )
                failures.add(summarizeProviderFailure(engine, e))
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Coach/Assistant engine '${engine.id}' failed: ${e.message}", e)
                failures.add(summarizeProviderFailure(engine, e))
                if (engine.isFirebaseGemini && isNonFallbackAuthError(e)) {
                    skipRemainingGemini = true
                }
                handleEngineFailure(
                    engine = engine,
                    configuredList = configuredList,
                    error = e,
                    isTimeout = false,
                    updateStickyPointer = (preferredProvider == AiProviderEngine.AUTO)
                )
                lastError = e
            }
        }

        throw buildFinalFailure(
            failures = failures,
            lastError = lastError,
            fallbackMessage = "AI থেকে উত্তর পাওয়া যায়নি।"
        )
    }

    private suspend fun generateCoachText(prompt: String): String =
        generateTextWithEngineCascade(prompt = prompt, preferredProvider = AiProviderEngine.AUTO).first

    fun explainCacheKey(question: Question): String {
        val base = question.fingerprint.takeIf { it.isNotBlank() }
            ?: listOf(
                question.text,
                question.optionA,
                question.optionB,
                question.optionC,
                question.optionD
            ).joinToString("|")
        val normalized = normalizeStem(base)
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun getCachedExplanation(question: Question): String? =
        localCache.getExplanation(explainCacheKey(question))

    fun getCachedExplanationEntry(question: Question): Pair<String, String?>? =
        localCache.getExplanationEntry(explainCacheKey(question))

    fun getCachedStudyCoachAdvice(): String? =
        localCache.getStudyCoachAdvice(expectedSignature = null)

    fun getCachedCurrentAffairs(): List<CurrentAffairCard> =
        localCache.getCurrentAffairs()

    fun saveCachedCurrentAffairs(items: List<CurrentAffairCard>) {
        localCache.putCurrentAffairs(items)
    }

    suspend fun explainMcqSmartBn(
        question: Question,
        forceRefresh: Boolean = false
    ): Result<String> = explainMcqSmartBnWithProvider(
        question = question,
        forceRefresh = forceRefresh,
        preferredProvider = AiProviderEngine.AUTO
    ).map { it.first }

    suspend fun explainMcqSmartBnWithProvider(
        question: Question,
        forceRefresh: Boolean = false,
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO
    ): Result<Pair<String, String?>> = runCatching {
        val cacheKey = explainCacheKey(question)
        if (!forceRefresh) {
            localCache.getExplanationEntry(cacheKey)?.let { return@runCatching it }
        }
        val opts = question.options()
        val labels = listOf("A", "B", "C", "D")
        val correctIdx = question.safeCorrectIndex()
        val correctLabel = labels.getOrElse(correctIdx) { "A" }
        val correctOpt = opts.getOrElse(correctIdx) { "" }
        val prompt = """
            তুমি একজন অভিজ্ঞ বাংলাদেশি বিশ্ববিদ্যালয় ভর্তি (DU/RU/CU/JU/GST) কোচ।
            নিচের MCQ প্রশ্নটির একটি সমৃদ্ধ ও বিস্তারিত বাংলা ব্যাখ্যা দাও — সাধারণ PDF-এর সংক্ষিপ্ত ব্যাখ্যার চেয়ে অনেক বেশি স্পষ্ট, তথ্যবহুল এবং পড়ার উপযোগী হবে।

            প্রশ্ন: ${question.text}
            অপশনসমূহ:
            A) ${opts.getOrElse(0) { "" }}
            B) ${opts.getOrElse(1) { "" }}
            C) ${opts.getOrElse(2) { "" }}
            D) ${opts.getOrElse(3) { "" }}
            সঠিক উত্তর: $correctLabel) $correctOpt
            ${if (question.explanation.isNotBlank()) "প্রদত্ত PDF ব্যাখ্যা: ${question.explanation}" else ""}

            ফরম্যাট (সুন্দর ও বিস্তারিতভাবে লেখো):
            ১) মূল ব্যাখ্যা ও নিয়ম: ৩-৫ লাইনে গভীরভাবে ব্যাখ্যা করো কেন $correctLabel ($correctOpt) সঠিক — ব্যাকরণগত নিয়ম, সূত্র বা ঐতিহাসিক/প্রাসঙ্গিক তথ্যসহ।
            ২) বাকি অপশনগুলো কেন ভুল: সংক্ষেপে প্রতিটি গুরুত্বপূর্ণ ভুল অপশন কেন এখানে প্রযোজ্য নয় বা তাদের আসল অর্থ/তথ্য কী।
            ৩) শর্টকাট ট্রিক: মনে রাখার সহজ সূত্র বা কৌশল।
            ৪) পরীক্ষার ফাঁদ (Trap) ও অতিরিক্ত তথ্য: শিক্ষার্থীরা কোথায় ভুল করে এবং একই টপিক থেকে পরীক্ষায় কী ধরনের প্রশ্ন আসে।
            Markdown চিহ্ন (**, ##) ছাড়া পরিষ্কার ও প্রাঞ্জল বাংলায় লেখো।
        """.trimIndent()
        val (rawAnswer, usedEngine) = generateTextWithEngineCascade(
            prompt = prompt,
            preferredProvider = preferredProvider
        )
        val answer = rawAnswer.ifBlank {
            "সঠিক উত্তর: $correctLabel) $correctOpt। ${question.explanation}"
        }
        val providerTag = usedEngine.shortLabel
        localCache.putExplanation(cacheKey, answer, providerLabel = providerTag)
        answer to providerTag
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "explainMcqSmartBnWithProvider failed", e)
    }

    suspend fun generateStudyCoachAdvice(
        currentDay: Int,
        streakDays: Int,
        englishSummary: String,
        banglaSummary: String,
        gkSummary: String,
        weakCount: Int,
        recentAveragePct: Int,
        forceRefresh: Boolean = false
    ): Result<String> = runCatching {
        val signature = "${localCache.todayKey()}|$currentDay|$streakDays|$weakCount|$recentAveragePct"
        if (!forceRefresh) {
            localCache.getStudyCoachAdvice(expectedSignature = signature)?.let { return@runCatching it }
        }
        val prompt = """
            তুমি "রাহাত অ্যাডমিশন"-এর ব্যক্তিগত AI স্টাডি কোচ।
            শিক্ষার্থীর বর্তমান অগ্রগতি বিশ্লেষণ করে বাস্তবসম্মত ও অনুপ্রেরণামূলক বাংলায় আজকের স্টাডি প্ল্যান দাও।

            ডেটা:
            - বর্তমান রুটিন দিন: দিন $currentDay / ২২
            - স্ট্রাইক: $streakDays দিন
            - গড় পরীক্ষার স্কোর: $recentAveragePct%
            - অপেক্ষমান ভুল প্রশ্ন: $weakCount টি
            - English পারফরম্যান্স: $englishSummary
            - বাংলা পারফরম্যান্স: $banglaSummary
            - সাধারণ জ্ঞান পারফরম্যান্স: $gkSummary

            নির্দেশনা:
            - কোন বিষয়ে সবচেয়ে বেশি জোর দিতে হবে স্পষ্ট করে বলো।
            - আজকের জন্য ৩টি ছোট ও কার্যকর অ্যাকশন স্টেপ দাও।
            - ১টি উৎসাহমূলক লাইন দিয়ে শেষ করো।
            - সর্বোচ্চ ১২০–১৫০ শব্দ, Markdown ছাড়া পরিষ্কার বাংলায়।
        """.trimIndent()
        val advice = generateCoachText(prompt)
        localCache.putStudyCoachAdvice(signature, advice)
        advice
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "generateStudyCoachAdvice failed", e)
    }

    suspend fun evaluateWrittenAnswerBn(
        taskType: String,
        questionPrompt: String,
        studentAnswer: String
    ): Result<String> = runCatching {
        val prompt = """
            তুমি ঢাকা বিশ্ববিদ্যালয় (DU B/D ইউনিট) লিখিত পরীক্ষার অভিজ্ঞ পরীক্ষক।
            শিক্ষার্থীর নিচের লিখিত উত্তরটি নিরপেক্ষভাবে মূল্যায়ন করো।

            ধরন: $taskType
            প্রশ্ন/টাস্ক: $questionPrompt
            শিক্ষার্থীর উত্তর: $studentAnswer

            নিচের স্পষ্ট ফরম্যাটে বাংলায় মূল্যায়ন দাও (Markdown চিহ্ন ছাড়া):
            ১) সম্ভাব্য স্কোর: X / 10
            ২) ভালো দিক: ১-২ লাইনে কী ঠিক হয়েছে।
            ৩) ভুল ও ব্যাকরণ সংশোধন: বানান, টেন্স, শব্দচয়ন বা যুক্তির ত্রুটি সংক্ষেপে।
            ৪) উন্নতির পরামর্শ: কীভাবে পূর্ণ নম্বর পাওয়া যাবে।
            ৫) আদর্শ মডেল উত্তর: একটি সংক্ষিপ্ত ও নির্ভুল নমুনা উত্তর।
        """.trimIndent()
        generateCoachText(prompt)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "evaluateWrittenAnswerBn failed", e)
    }

    suspend fun askStudyAssistantBn(
        mode: String,
        userPrompt: String,
        history: List<Pair<String, String>> = emptyList(),
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO
    ): Result<String> = askStudyAssistantWithProviderBn(mode, userPrompt, history, preferredProvider).map { it.first }

    suspend fun askStudyAssistantWithProviderBn(
        mode: String,
        userPrompt: String,
        history: List<Pair<String, String>> = emptyList(),
        preferredProvider: AiProviderEngine = AiProviderEngine.AUTO
    ): Result<Pair<String, AiProviderEngine>> = runCatching {
        val rolePrompt = when (mode) {
            "DIFFICULT" -> "কঠিন MCQ বা ধারণা খুব সহজ বাংলায় ধাপে ধাপে বুঝিয়ে দাও। মূল সূত্র, শর্টকাট ও সাধারণ ভুল উল্লেখ করো।"
            "GRAMMAR" -> "বাংলা বা ইংরেজি ব্যাকরণ নিয়মটি সহজ বাংলায় উদাহরণসহ ব্যাখ্যা করো এবং ভর্তি পরীক্ষায় কীভাবে আসে তা উল্লেখ করো।"
            "PASSAGE" -> "ইংরেজি প্যাসেজটি বিশ্লেষণ করে বাংলায় মূলভাব, কঠিন শব্দার্থ, গ্রামার পয়েন্ট ও সম্ভাব্য ৩টি ভর্তি প্রশ্নোত্তর আইডিয়া দাও।"
            "VOCAB" -> "শব্দ/ইডিয়মটির বাংলা অর্থ, Parts of Speech, Synonym, Antonym ও ২টি ভর্তি-মানের উদাহরণ বাক্য দাও।"
            "EXPLAIN" -> "প্রশ্নটির সঠিক উত্তর কেন সঠিক এবং বাকি অপশনগুলো কেন ভুল তা স্পষ্ট বাংলায় ব্যাখ্যা করো।"
            "SUGGESTION" -> "শিক্ষার্থীর বাস্তব স্কোর ও দুর্বলতার তথ্যের ভিত্তিতে আজ ও আগামী ৭ দিনের জন্য কার্যকর বাংলায় স্টাডি সাজেশন দাও।"
            else -> "বিশ্ববিদ্যালয় ভর্তি প্রস্তুতির উপযোগী সহজ, নির্ভুল ও স্পষ্ট বাংলায় উত্তর দাও।"
        }
        val prompt = """
            তুমি "ADMISSION MASTER PRO ULTIMATE"-এর অভিজ্ঞ AI স্টাডি অ্যাসিস্ট্যান্ট (DU, CU, RU, JU, JnU, GST, BUP)।
            নির্দেশনা: $rolePrompt
            গুরুত্বপূর্ণ নিয়ম: কখনো কোনো কাল্পনিক বিশ্ববিদ্যালয়, সাল, ইউনিট বা অফিশিয়াল বিগত বছরের উৎস বানিয়ে বলবে না। Markdown চিহ্ন ছাড়া পরিষ্কার বাংলায় লেখো।

            শিক্ষার্থীর প্রশ্ন/তথ্য:
            $userPrompt
        """.trimIndent()
        generateTextWithEngineCascade(
            prompt = prompt,
            preferredProvider = preferredProvider,
            history = history
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "askStudyAssistantWithProviderBn failed", e)
    }

    suspend fun analyzeQuestionImageBn(
        bitmap: Bitmap,
        userPrompt: String
    ): Result<Pair<String, AiProviderEngine>> = runCatching {
        val scaled = downscaleForFlashcard(bitmap, maxWidthPx = 1024)
        val instruction = userPrompt.trim().ifBlank {
            "ছবিতে থাকা প্রশ্ন বা পড়াটি সম্পূর্ণ বাংলায় ধাপে ধাপে সমাধান করো। সঠিক উত্তর, মূল নিয়ম, শর্টকাট ট্রিক এবং বাকি অপশনগুলো কেন ভুল তা স্পষ্টভাবে বুঝিয়ে দাও।"
        }
        val fullInstruction = """
            তুমি একজন অভিজ্ঞ বাংলাদেশি বিশ্ববিদ্যালয় ভর্তি (DU/RU/CU/JU/GST) কোচ।
            নির্দেশনা: $instruction
            Markdown চিহ্ন (**, ##) ছাড়া পরিষ্কার বাংলায় উত্তর দাও।
        """.trimIndent()
        val visionContent = content {
            image(scaled)
            text(fullInstruction)
        }
        val visionSupported = AiProviderEngine.concreteEngines().filter {
            it.supportsVision && MultiAiConfig.isEngineConfigured(it)
        }
        val orderedIds = quotaManager.getExecutionOrder(visionSupported.map { it.id })
        val byId = visionSupported.associateBy { it.id }
        val candidates = orderedIds.mapNotNull { byId[it] }
        val failures = mutableListOf<AiProviderFailure>()
        var lastError: Exception? = null
        var skipRemainingGemini = false
        for ((index, engine) in candidates.withIndex()) {
            if (skipRemainingGemini && engine.isFirebaseGemini) continue
            try {
                val answer = when {
                    engine.isFirebaseGemini -> {
                        val (model, timeoutMs) = geminiCoachModelFor(engine)!!
                        withTimeout(timeoutMs) {
                            val buffer = StringBuilder()
                            runCatching {
                                model.generateContentStream(visionContent).collect { chunk ->
                                    val delta = chunk.text
                                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                                }
                            }
                            buffer.toString().trim().ifBlank {
                                model.generateContent(visionContent).text.orEmpty().trim()
                                    .ifBlank { throw IllegalStateException("Empty vision response") }
                            }
                        }
                    }
                    engine.isExternal -> {
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                        withTimeout(35_000L) {
                            externalAiClient.generateVisionText(engine, b64, fullInstruction)
                        }
                    }
                    else -> continue
                }
                quotaManager.markSuccess(engine.id, makeStickyActive = false)
                return@runCatching answer to engine
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                handleEngineFailure(engine, visionSupported, e, isTimeout = true, updateStickyPointer = true)
                failures.add(summarizeProviderFailure(engine, e))
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Vision engine '${engine.id}' failed: ${e.message}", e)
                failures.add(summarizeProviderFailure(engine, e))
                if (engine.isFirebaseGemini && isNonFallbackAuthError(e)) {
                    skipRemainingGemini = true
                }
                handleEngineFailure(engine, visionSupported, e, isTimeout = false, updateStickyPointer = true)
                lastError = e
                if (index < candidates.lastIndex) {
                    delay(300L)
                    currentCoroutineContext().ensureActive()
                }
            }
        }
        throw buildFinalFailure(
            failures = failures,
            lastError = lastError,
            fallbackMessage = "ছবি বিশ্লেষণ করে উত্তর পাওয়া যায়নি।"
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "analyzeQuestionImageBn failed", e)
    }

    private fun parseCurrentAffairsJson(rawText: String): List<GeneratedCurrentAffair> {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val obj = JSONObject(if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned)
        val arr = obj.optJSONArray("items") ?: error("Items missing")
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val fact = item.optString("fact").trim()
                val q = item.optString("question").trim()
                val optArr = item.optJSONArray("options")
                val opts = listOf(
                    item.optString("optionA").ifBlank { optArr?.optString(0).orEmpty() }.trim(),
                    item.optString("optionB").ifBlank { optArr?.optString(1).orEmpty() }.trim(),
                    item.optString("optionC").ifBlank { optArr?.optString(2).orEmpty() }.trim(),
                    item.optString("optionD").ifBlank { optArr?.optString(3).orEmpty() }.trim()
                )
                if (title.isBlank() || fact.isBlank() || q.isBlank() || opts.any { it.isBlank() }) continue
                add(
                    GeneratedCurrentAffair(
                        subject = item.optString("subject", "GK").uppercase(Locale.US),
                        title = title,
                        fact = fact,
                        question = q,
                        options = opts,
                        correctIndex = parseCorrectIndex(item),
                        explanation = item.optString("explanation").trim()
                    )
                )
            }
        }.ifEmpty { error("কোনো কারেন্ট অ্যাফেয়ার্স পাওয়া যায়নি।") }
    }

    private fun currentAffairsModelFor(engine: AiProviderEngine): Pair<GenerativeModel, Long>? = when (engine) {
        AiProviderEngine.GEMINI_HYDROGEN -> currentAffairsHydrogenModel to COACH_HYDROGEN_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_LITE -> currentAffairsLiteModel to COACH_LITE_TIMEOUT_MS
        AiProviderEngine.GEMINI_FLASH_38 -> currentAffairsFlash38Model to COACH_FLASH_38_TIMEOUT_MS
        else -> null
    }

    suspend fun generateDailyCurrentAffairsBn(): Result<List<GeneratedCurrentAffair>> = runCatching {
        val prompt = """
            বাংলাদেশ বিশ্ববিদ্যালয় ভর্তি (DU/RU/CU/JU/GST) পরীক্ষার জন্য আজকের সবচেয়ে গুরুত্বপূর্ণ ৫টি হাই-ইল্ড পড়া তৈরি করো:
            - ২টি সাধারণ জ্ঞান (বাংলাদেশ ও আন্তর্জাতিক সাম্প্রতিক/গুরুত্বপূর্ণ তথ্য)
            - ১টি বাংলা সাহিত্য/ব্যাকরণ শর্ট ফ্যাক্ট
            - ২টি English Grammar / Idiom / Vocabulary শর্ট ফ্যাক্ট
            প্রতিটি আইটেমে subject (GK/BANGLA/ENGLISH), title, fact, question, optionA..optionD, correctIndex (0..3) ও সংক্ষিপ্ত বাংলা explanation দাও।
        """.trimIndent()
        val configuredList = MultiAiConfig.resolveFallbackOrder(AiProviderEngine.AUTO)
        val ordered = resolveSequentialCandidateEngines(AiProviderEngine.AUTO)
        val failures = mutableListOf<AiProviderFailure>()
        var lastError: Exception? = null
        var skipRemainingGemini = false
        for (engine in ordered) {
            if (skipRemainingGemini && engine.isFirebaseGemini) continue
            try {
                val items = when {
                    engine.isFirebaseGemini -> {
                        val (model, timeoutMs) = currentAffairsModelFor(engine)!!
                        withTimeout(timeoutMs) {
                            parseCurrentAffairsJson(streamThenUnaryText(model, prompt))
                        }
                    }
                    engine.isExternal -> withTimeout(35_000L) {
                        val raw = externalAiClient.generateCompatibleText(
                            engine = engine,
                            prompt = prompt + "\n\nReturn ONLY valid JSON: {\"items\":[{\"subject\":\"GK\",\"title\":\"\",\"fact\":\"\",\"question\":\"\",\"optionA\":\"\",\"optionB\":\"\",\"optionC\":\"\",\"optionD\":\"\",\"correctIndex\":0,\"explanation\":\"\"}]}",
                            expectJson = true,
                            maxTokens = 3072
                        )
                        parseCurrentAffairsJson(raw)
                    }
                    else -> continue
                }
                quotaManager.markSuccess(engine.id, makeStickyActive = true)
                return@runCatching items
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                handleEngineFailure(engine, configuredList, e, isTimeout = true, updateStickyPointer = true)
                failures.add(summarizeProviderFailure(engine, e))
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "CurrentAffairs engine '${engine.id}' failed: ${e.message}", e)
                failures.add(summarizeProviderFailure(engine, e))
                if (engine.isFirebaseGemini && isNonFallbackAuthError(e)) {
                    skipRemainingGemini = true
                }
                handleEngineFailure(engine, configuredList, e, isTimeout = false, updateStickyPointer = true)
                lastError = e
            }
        }
        throw buildFinalFailure(
            failures = failures,
            lastError = lastError,
            fallbackMessage = "কারেন্ট অ্যাফেয়ার্স তৈরি করা যায়নি।"
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "generateDailyCurrentAffairsBn failed", e)
    }
}
