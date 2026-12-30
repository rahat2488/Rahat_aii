package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Supported AI services across Firebase AI Logic (Gemini — 3 independent model pools)
 * and daily/periodic resetting free-tier / API services (Groq, OpenRouter, Mistral, ChatGPT).
 * Executed strictly sequentially — ONLY ONE active service runs until its limit ends,
 * then automatically hands off to the next service.
 */
enum class AiApiStyle {
    FIREBASE_AI,
    OPENAI_COMPAT,
    KEYLESS_OPENAI
}

enum class AiProviderEngine(
    val id: String,
    val labelBn: String,
    val shortLabel: String,
    val familyBn: String,
    val resetWindowBn: String,
    val defaultResetCycleHours: Int = 24,
    val secretName: String? = null,
    val endpoint: String? = null,
    val defaultModel: String = id,
    val fallbackModels: List<String> = emptyList(),
    val visionModels: List<String> = emptyList(),
    val apiStyle: AiApiStyle = AiApiStyle.OPENAI_COMPAT,
    val supportsJsonFormatParam: Boolean = true
) {
    AUTO(
        id = "auto",
        labelBn = "অটো ক্রম (একটার পর একটা)",
        shortLabel = "Auto",
        familyBn = "লিমিট শেষ হলেই অটো পরের AI",
        resetWindowBn = "৬/১২/২৪ঘ রিসেট",
        apiStyle = AiApiStyle.FIREBASE_AI
    ),
    // --- Keyless Firebase AI Logic Gemini Pools (No API Key Required) ---
    GEMINI_HYDROGEN(
        id = "gemini-4-hydrogen",
        labelBn = "Gemini Hydrogen",
        shortLabel = "Hydrogen",
        familyBn = "Firebase AI Logic (কী-লেস)",
        resetWindowBn = "২৪ ঘণ্টা রিসেট",
        apiStyle = AiApiStyle.FIREBASE_AI
    ),
    GEMINI_FLASH_LITE(
        id = "gemini-3.5-flash-lite",
        labelBn = "Gemini Flash-Lite",
        shortLabel = "Flash-Lite",
        familyBn = "Firebase AI Logic (দ্রুত কোটা)",
        resetWindowBn = "২৪ ঘণ্টা রিসেট",
        apiStyle = AiApiStyle.FIREBASE_AI
    ),
    GEMINI_FLASH_38(
        id = "gemini-3.8-flash",
        labelBn = "Gemini 3.8 Flash",
        shortLabel = "3.8 Flash",
        familyBn = "Firebase AI Logic (তৃতীয় পুল)",
        resetWindowBn = "২৪ ঘণ্টা রিসেট",
        apiStyle = AiApiStyle.FIREBASE_AI
    ),
    // --- User-Configured API-Key Providers (Exact 4 Active Keys) ---
    GROQ(
        id = "groq-llama-3.3-70b",
        labelBn = "Groq Cloud (GPT-OSS)",
        shortLabel = "Groq",
        familyBn = "ফ্রি দৈনিক RPD/TPD কোটা",
        resetWindowBn = "২৪ ঘণ্টা রিসেট",
        defaultResetCycleHours = 24,
        secretName = "GROQ_API_KEY",
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "openai/gpt-oss-120b",
        fallbackModels = listOf("openai/gpt-oss-20b", "qwen/qwen3.8-27b")
    ),
    OPENROUTER(
        id = "openrouter-free",
        labelBn = "OpenRouter Free Pool",
        shortLabel = "OpenRouter",
        familyBn = "ফ্রি দৈনিক RPD মডেল পুল",
        resetWindowBn = "২৪ ঘণ্টা রিসেট",
        defaultResetCycleHours = 24,
        secretName = "OPENROUTER_API_KEY",
        endpoint = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "openrouter/free",
        fallbackModels = listOf(
            "google/gemma-4-31b-it:free",
            "nvidia/nemotron-3-ultra-550b-a55b:free"
        ),
        visionModels = listOf(
            "openrouter/free",
            "nvidia/nemotron-3.5-super-vl:free",
            "google/gemma-4-31b-it:free"
        ),
        supportsJsonFormatParam = false
    ),
    MISTRAL(
        id = "mistral-small",
        labelBn = "Mistral AI (Small)",
        shortLabel = "Mistral",
        familyBn = "ফ্রি টিয়ার কোটা",
        resetWindowBn = "১২/২৪ ঘণ্টা রিসেট",
        defaultResetCycleHours = 12,
        secretName = "MISTRAL_API_KEY",
        endpoint = "https://api.mistral.ai/v1/chat/completions",
        defaultModel = "mistral-small-latest",
        fallbackModels = listOf("ministral-8b-latest"),
        visionModels = listOf("mistral-small-latest"),
        supportsJsonFormatParam = false
    ),
    CHATGPT(
        id = "gpt-4o-mini",
        labelBn = "ChatGPT (OpenAI)",
        shortLabel = "ChatGPT",
        familyBn = "OpenAI API",
        resetWindowBn = "ক্রেডিট/RPM রিসেট",
        defaultResetCycleHours = 24,
        secretName = "OPENAI_API_KEY",
        endpoint = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
        visionModels = listOf("gpt-4o-mini")
    ),
    // --- Keyless Free Backup (No API Key Required) ---
    POLLINATIONS(
        id = "pollinations-free",
        labelBn = "Pollinations AI (ফ্রি)",
        shortLabel = "Pollinations",
        familyBn = "কী-লেস ফ্রি ব্যাকআপ (API কী ছাড়া)",
        resetWindowBn = "অটো ফ্রি পুল",
        defaultResetCycleHours = 6,
        secretName = null,
        endpoint = "https://text.pollinations.ai/openai",
        defaultModel = "openai",
        fallbackModels = listOf("mistral", "llama"),
        apiStyle = AiApiStyle.KEYLESS_OPENAI,
        supportsJsonFormatParam = false
    );

    val isFirebaseGemini: Boolean get() = apiStyle == AiApiStyle.FIREBASE_AI && this != AUTO
    val isKeyless: Boolean get() = secretName == null
    val isExternal: Boolean get() = endpoint != null
    val supportsVision: Boolean get() = isFirebaseGemini || visionModels.isNotEmpty()

    companion object {
        fun concreteEngines(): List<AiProviderEngine> = entries.filter { it != AUTO }
    }
}

data class AiProviderHealth(
    val engine: AiProviderEngine,
    val isConfigured: Boolean,
    val isCurrentActive: Boolean = false,
    val isCoolingDown: Boolean = false,
    val isQuotaExhausted: Boolean = false,
    val resetAtMillis: Long = 0L,
    val resetRemainingBn: String = "",
    val statusTextBn: String,
    val lastPingOk: Boolean? = null,
    val latencyMs: Long? = null,
    val detailText: String? = null
)

data class AiChainSnapshot(
    val activeEngine: AiProviderEngine = AiProviderEngine.GEMINI_HYDROGEN,
    val resetCycle: QuotaResetCycle = QuotaResetCycle.H24,
    val lastSwitchMessage: String? = null,
    val providers: List<AiProviderHealth> = emptyList()
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val providerLabel: String = "",
    val hasImage: Boolean = false
)

data class AiProviderFailure(
    val engine: AiProviderEngine,
    val summaryBn: String,
    val rawDetail: String = "",
    val statusCode: Int? = null
)

class AllAiProvidersFailedException(
    val failures: List<AiProviderFailure>,
    val primaryCause: Throwable? = null
) : IllegalStateException(
    failures.joinToString("\n") { "• ${it.engine.shortLabel}: ${it.summaryBn}" }
        .ifBlank { "কোনো AI ইঞ্জিন থেকে উত্তর পাওয়া যায়নি।" },
    primaryCause
)

class AiHttpException(
    val statusCode: Int,
    val providerLabel: String,
    val detail: String,
    val retryAfterMs: Long? = null,
    val isDailyOrHardQuota: Boolean = false
) : IllegalStateException(
    "$providerLabel HTTP $statusCode${if (detail.isNotBlank()) ": $detail" else ""}"
) {
    val isRateOrQuotaError: Boolean
        get() = statusCode == 429 || statusCode == 402 || isDailyOrHardQuota

    val isAccountWideBlock: Boolean
        get() {
            val lower = detail.lowercase()
            return statusCode in setOf(401, 402) ||
                "no credits" in lower ||
                "credit balance" in lower ||
                "insufficient_quota" in lower ||
                "exceeded your current quota" in lower ||
                "billing" in lower ||
                "invalid api key" in lower ||
                "incorrect api key" in lower
        }
}

object MultiAiConfig {
    const val OPENAI_ENDPOINT = "https://api.openai.com/v1/chat/completions"
    const val OPENAI_MODEL = "gpt-4o-mini"

    fun readSecret(raw: String): String =
        raw.trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
            .takeUnless {
                it.isBlank() ||
                    it.equals("null", ignoreCase = true) ||
                    it.endsWith("_DEFAULT_VALUE")
            }
            .orEmpty()

    fun openAiApiKey(): String = runCatching { readSecret(BuildConfig.OPENAI_API_KEY) }.getOrDefault("")
    fun groqApiKey(): String = runCatching { readSecret(BuildConfig.GROQ_API_KEY) }.getOrDefault("")
    fun openRouterApiKey(): String = runCatching { readSecret(BuildConfig.OPENROUTER_API_KEY) }.getOrDefault("")
    fun mistralApiKey(): String = runCatching { readSecret(BuildConfig.MISTRAL_API_KEY) }.getOrDefault("")

    fun apiKeyFor(engine: AiProviderEngine): String = when (engine) {
        AiProviderEngine.CHATGPT -> openAiApiKey()
        AiProviderEngine.GROQ -> groqApiKey()
        AiProviderEngine.OPENROUTER -> openRouterApiKey()
        AiProviderEngine.MISTRAL -> mistralApiKey()
        else -> ""
    }

    fun isOpenAiConfigured(): Boolean = openAiApiKey().isNotBlank()
    fun isGroqConfigured(): Boolean = groqApiKey().isNotBlank()
    fun isOpenRouterConfigured(): Boolean = openRouterApiKey().isNotBlank()
    fun isMistralConfigured(): Boolean = mistralApiKey().isNotBlank()

    fun isEngineConfigured(engine: AiProviderEngine): Boolean = when {
        engine == AiProviderEngine.AUTO || engine.isKeyless -> true
        else -> apiKeyFor(engine).isNotBlank()
    }

    /**
     * Resolves an ordered, de-duplicated sequential execution list putting the user's selected
     * engine first, followed by keyless Gemini pools, the 4 configured API-key AI services,
     * and finally keyless Pollinations AI backup.
     */
    fun resolveFallbackOrder(
        preferred: AiProviderEngine,
        openAiReady: Boolean = isOpenAiConfigured(),
        groqReady: Boolean = isGroqConfigured(),
        openRouterReady: Boolean = isOpenRouterConfigured(),
        mistralReady: Boolean = isMistralConfigured(),
        pollinationsReady: Boolean = true
    ): List<AiProviderEngine> {
        val allSequential = buildList {
            add(AiProviderEngine.GEMINI_HYDROGEN)
            add(AiProviderEngine.GEMINI_FLASH_LITE)
            add(AiProviderEngine.GEMINI_FLASH_38)
            if (groqReady) add(AiProviderEngine.GROQ)
            if (openRouterReady) add(AiProviderEngine.OPENROUTER)
            if (mistralReady) add(AiProviderEngine.MISTRAL)
            if (openAiReady) add(AiProviderEngine.CHATGPT)
            if (pollinationsReady) add(AiProviderEngine.POLLINATIONS)
        }
        if (preferred == AiProviderEngine.AUTO) return allSequential
        val remaining = allSequential.filter { it != preferred }
        return listOf(preferred) + remaining
    }
}

class ExternalAiClient(
    private val openAiKeyProvider: () -> String = MultiAiConfig::openAiApiKey,
    private val keyResolver: (AiProviderEngine) -> String = { engine ->
        when (engine) {
            AiProviderEngine.CHATGPT -> openAiKeyProvider()
            else -> MultiAiConfig.apiKeyFor(engine)
        }
    }
) {
    private val connectTimeoutMs = 15_000
    private val readTimeoutMs = 35_000

    suspend fun generateOpenAiText(
        prompt: String,
        history: List<Pair<String, String>> = emptyList(),
        expectJson: Boolean = false,
        maxTokens: Int = 2048
    ): String = generateCompatibleText(
        engine = AiProviderEngine.CHATGPT,
        prompt = prompt,
        history = history,
        expectJson = expectJson,
        maxTokens = maxTokens
    )

    suspend fun generateCompatibleText(
        engine: AiProviderEngine,
        prompt: String,
        history: List<Pair<String, String>> = emptyList(),
        expectJson: Boolean = false,
        maxTokens: Int = 2048
    ): String = withContext(Dispatchers.IO) {
        val isKeyless = engine.apiStyle == AiApiStyle.KEYLESS_OPENAI || engine.isKeyless
        val apiKey = if (isKeyless) "" else keyResolver(engine).trim()
        val secretHint = engine.secretName ?: "API_KEY"
        if (!isKeyless && apiKey.isBlank()) {
            throw IllegalStateException("${engine.labelBn} চালু করতে AI Studio Secrets প্যানেলে $secretHint সেট করুন।")
        }
        val endpoint = engine.endpoint
            ?: throw IllegalStateException("${engine.labelBn} endpoint অনুপস্থিত।")

        val systemPrompt = if (expectJson) {
            "Return ONLY valid raw JSON matching the requested schema without markdown fences."
        } else {
            "You are an expert Bangladesh University Admission coach. Reply clearly in Unicode Bengali unless asked for English."
        }

        val headers = buildHeaders(engine, apiKey)
        val modelsToTry = (listOf(engine.defaultModel) + engine.fallbackModels).distinct()
        var lastError: Exception? = null

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(8).forEach { (role, text) ->
            val safeRole = if (role == "assistant" || role == "model") "assistant" else "user"
            if (text.isNotBlank()) {
                messages.put(JSONObject().put("role", safeRole).put("content", text))
            }
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        for (modelId in modelsToTry) {
            val tryJsonFormats = if (expectJson && engine.supportsJsonFormatParam) {
                listOf(true, false)
            } else {
                listOf(false)
            }

            var stopEngine = false
            for (useResponseFormat in tryJsonFormats) {
                val payload = buildChatPayload(
                    engine = engine,
                    modelId = modelId,
                    messages = messages,
                    maxTokens = maxTokens,
                    expectJson = expectJson,
                    useResponseFormat = useResponseFormat
                )
                try {
                    val rawResponse = postJson(
                        endpoint = endpoint,
                        body = payload.toString(),
                        headers = headers,
                        providerLabel = "${engine.labelBn} ($modelId)"
                    )
                    return@withContext parseOpenAiResponseText(rawResponse)
                } catch (e: AiHttpException) {
                    lastError = e
                    // Retry without response_format if the model rejected json_object mode with HTTP 400
                    if (useResponseFormat && e.statusCode == 400) {
                        continue
                    }
                    // Immediately abort this provider on account-level errors (invalid key, zero credits, billing)
                    if (e.isAccountWideBlock) {
                        stopEngine = true
                    }
                    break
                } catch (e: Exception) {
                    lastError = e
                    break
                }
            }
            if (stopEngine) break
        }
        throw lastError ?: IllegalStateException("${engine.labelBn} থেকে উত্তর পাওয়া যায়নি।")
    }

    suspend fun generateVisionText(
        engine: AiProviderEngine,
        base64Jpeg: String,
        prompt: String,
        maxTokens: Int = 1536
    ): String = withContext(Dispatchers.IO) {
        val isKeyless = engine.apiStyle == AiApiStyle.KEYLESS_OPENAI || engine.isKeyless
        val apiKey = if (isKeyless) "" else keyResolver(engine).trim()
        val secretHint = engine.secretName ?: "API_KEY"
        if (!isKeyless && apiKey.isBlank()) {
            throw IllegalStateException("${engine.labelBn} চালু করতে AI Studio Secrets প্যানেলে $secretHint সেট করুন।")
        }
        val endpoint = engine.endpoint
            ?: throw IllegalStateException("${engine.labelBn} endpoint অনুপস্থিত।")

        val headers = buildHeaders(engine, apiKey)
        val modelsToTry = engine.visionModels.ifEmpty { listOf(engine.defaultModel) }.distinct()
        var lastError: Exception? = null

        val contentArr = JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt))
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg"))
            )
        val messages = JSONArray()
            .put(JSONObject().put("role", "user").put("content", contentArr))

        for (modelId in modelsToTry) {
            val payload = JSONObject()
                .put("model", modelId)
                .put("messages", messages)
                .put("max_tokens", maxTokens)
                .put("temperature", 0.4)
            try {
                val rawResponse = postJson(
                    endpoint = endpoint,
                    body = payload.toString(),
                    headers = headers,
                    providerLabel = "${engine.labelBn} ($modelId)"
                )
                return@withContext parseOpenAiResponseText(rawResponse)
            } catch (e: AiHttpException) {
                lastError = e
                if (e.isAccountWideBlock) break
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("${engine.labelBn} ছবি বিশ্লেষণ করতে পারেনি।")
    }

    private fun buildHeaders(engine: AiProviderEngine, apiKey: String): Map<String, String> = buildMap {
        put("Content-Type", "application/json")
        put("Accept", "application/json")
        put("User-Agent", "AdmissionMasterPro/1.0 (Android)")
        when (engine.apiStyle) {
            AiApiStyle.KEYLESS_OPENAI -> {
                // Pollinations keyless endpoint accepts requests without Authorization header
            }
            else -> {
                if (apiKey.isNotBlank()) put("Authorization", "Bearer $apiKey")
            }
        }
        if (engine == AiProviderEngine.OPENROUTER) {
            put("HTTP-Referer", "https://rahat-admission.app")
            put("X-Title", "ADMISSION MASTER PRO ULTIMATE")
        }
    }

    private fun buildChatPayload(
        engine: AiProviderEngine,
        modelId: String,
        messages: JSONArray,
        maxTokens: Int,
        expectJson: Boolean,
        useResponseFormat: Boolean
    ): JSONObject {
        val isGptOssReasoning = modelId.contains("gpt-oss", ignoreCase = true)
        val payload = JSONObject()
            .put("model", modelId)
            .put("messages", messages)
            .put("temperature", if (expectJson) 0.4 else 0.6)
        if (isGptOssReasoning && engine == AiProviderEngine.GROQ) {
            // Groq GPT-OSS models include internal reasoning tokens in the budget; ensure enough room
            payload.put("max_completion_tokens", maxTokens.coerceAtLeast(256))
            payload.put("reasoning_effort", "low")
            if (!expectJson && !useResponseFormat) {
                payload.put("reasoning_format", "parsed")
            }
        } else {
            payload.put("max_tokens", maxTokens)
        }
        if (useResponseFormat) {
            payload.put("response_format", JSONObject().put("type", "json_object"))
        }
        return payload
    }

    private fun postJson(
        endpoint: String,
        body: String,
        headers: Map<String, String>,
        providerLabel: String
    ): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use(BufferedReader::readText)
            }.orEmpty()
            if (code !in 200..299) {
                val detail = extractErrorMessage(text)
                val retryAfterMs = parseRetryAfterHeaderMs(
                    retryAfter = connection.getHeaderField("Retry-After"),
                    resetRequests = connection.getHeaderField("x-ratelimit-reset-requests"),
                    resetTokens = connection.getHeaderField("x-ratelimit-reset-tokens")
                )
                val lower = detail.lowercase()
                val isDailyOrHard = code == 402 ||
                    "insufficient_quota" in lower ||
                    "exceeded your current quota" in lower ||
                    "no credits" in lower ||
                    "credit balance" in lower ||
                    "billing" in lower ||
                    "daily" in lower ||
                    "per day" in lower ||
                    "rpd" in lower ||
                    "tpd" in lower ||
                    "credits" in lower ||
                    (retryAfterMs != null && retryAfterMs >= 15L * 60_000L)
                throw AiHttpException(
                    statusCode = code,
                    providerLabel = providerLabel,
                    detail = detail,
                    retryAfterMs = retryAfterMs,
                    isDailyOrHardQuota = isDailyOrHard
                )
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun extractErrorMessage(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            val root = JSONObject(raw)
            root.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { root.optString("message") }
                .ifBlank { root.optString("detail") }
                .trim()
                .take(160)
        }.getOrDefault(raw.trim().take(140))
    }

    companion object {
        private val THINK_BLOCK_REGEX = Regex("<think>.*?</think>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        fun parseRetryAfterHeaderMs(
            retryAfter: String?,
            resetRequests: String? = null,
            resetTokens: String? = null
        ): Long? {
            val rawSec = retryAfter?.trim()?.toLongOrNull()
            if (rawSec != null && rawSec > 0L) return rawSec * 1000L
            for (raw in listOfNotNull(resetRequests, resetTokens)) {
                val parsed = parseHumanDurationMs(raw)
                if (parsed != null && parsed > 0L) return parsed
            }
            return null
        }

        fun parseHumanDurationMs(raw: String): Long? {
            val cleaned = raw.trim().lowercase()
            if (cleaned.isBlank()) return null
            var totalMs = 0L
            var matched = false
            Regex("(\\d+(?:\\.\\d+)?)(h|hr|m|min|s|sec|ms)").findAll(cleaned).forEach { m ->
                val value = m.groupValues[1].toDoubleOrNull() ?: return@forEach
                matched = true
                totalMs += when (m.groupValues[2]) {
                    "h", "hr" -> (value * 3_600_000.0).toLong()
                    "m", "min" -> (value * 60_000.0).toLong()
                    "s", "sec" -> (value * 1000.0).toLong()
                    "ms" -> value.toLong()
                    else -> 0L
                }
            }
            return if (matched) totalMs else null
        }

        fun parseOpenAiResponseText(rawJson: String): String {
            val root = JSONObject(rawJson)
            val choices = root.optJSONArray("choices") ?: error("AI response missing choices")
            val first = choices.optJSONObject(0) ?: error("AI choices empty")
            val msg = first.optJSONObject("message") ?: error("AI response missing message")
            val rawContent = when (val c = msg.opt("content")) {
                is String -> c
                is JSONArray -> buildString {
                    for (i in 0 until c.length()) {
                        val part = c.optJSONObject(i)
                        if (part != null && part.optString("type") == "text") {
                            append(part.optString("text"))
                        } else if (c.opt(i) is String) {
                            append(c.optString(i))
                        }
                    }
                }
                else -> ""
            }
            val cleaned = rawContent
                .replace(THINK_BLOCK_REGEX, "")
                .trim()
            return cleaned.ifBlank { error("AI returned empty content") }
        }
    }
}
