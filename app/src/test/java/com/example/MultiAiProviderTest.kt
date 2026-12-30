package com.example

import com.example.ai.AiProviderEngine
import com.example.ai.ExternalAiClient
import com.example.ai.MultiAiConfig
import com.example.ai.QuotaResetCycle
import com.example.ai.SequentialAiQuotaManager
import com.example.data.model.StudyCurriculum
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiAiProviderTest {

    @Test
    fun autoFallbackIncludesOnlyConfiguredResettingProviders() {
        val geminiOnly = MultiAiConfig.resolveFallbackOrder(
            preferred = AiProviderEngine.AUTO,
            openAiReady = false,
            groqReady = false,
            openRouterReady = false,
            mistralReady = false,
            pollinationsReady = false
        )
        assertEquals(
            listOf(
                AiProviderEngine.GEMINI_HYDROGEN,
                AiProviderEngine.GEMINI_FLASH_LITE,
                AiProviderEngine.GEMINI_FLASH_38
            ),
            geminiOnly
        )

        val allEightConfigured = MultiAiConfig.resolveFallbackOrder(
            preferred = AiProviderEngine.AUTO,
            openAiReady = true,
            groqReady = true,
            openRouterReady = true,
            mistralReady = true,
            pollinationsReady = true
        )
        assertEquals(
            listOf(
                AiProviderEngine.GEMINI_HYDROGEN,
                AiProviderEngine.GEMINI_FLASH_LITE,
                AiProviderEngine.GEMINI_FLASH_38,
                AiProviderEngine.GROQ,
                AiProviderEngine.OPENROUTER,
                AiProviderEngine.MISTRAL,
                AiProviderEngine.CHATGPT,
                AiProviderEngine.POLLINATIONS
            ),
            allEightConfigured
        )
    }

    @Test
    fun selectingChatGptPrioritizesChatGptThenRemainingChain() {
        val order = MultiAiConfig.resolveFallbackOrder(
            preferred = AiProviderEngine.CHATGPT,
            openAiReady = true,
            groqReady = true
        )
        assertEquals(AiProviderEngine.CHATGPT, order.first())
        assertTrue(order.contains(AiProviderEngine.GEMINI_HYDROGEN))
        assertTrue(order.contains(AiProviderEngine.GEMINI_FLASH_LITE))
        assertTrue(order.contains(AiProviderEngine.GEMINI_FLASH_38))
        assertTrue(order.contains(AiProviderEngine.GROQ))
    }

    @Test
    fun sequentialQuotaManagerRunsOneAtATimeAndAutoResetsAfterWindow() {
        val tempFile = File.createTempFile("ai_quota_test_", ".json").apply {
            deleteOnExit()
        }
        val configured = listOf(
            AiProviderEngine.GEMINI_HYDROGEN.id,
            AiProviderEngine.GROQ.id,
            AiProviderEngine.OPENROUTER.id,
            AiProviderEngine.MISTRAL.id
        )
        val mgr = SequentialAiQuotaManager(tempFile)
        mgr.setResetCycle(QuotaResetCycle.H12)

        val t0 = 1_700_000_000_000L
        assertEquals(AiProviderEngine.GEMINI_HYDROGEN.id, mgr.getActiveEngineId(configured, t0))

        // Hard daily quota exhaustion on #1 immediately activates #2 (Groq)
        val nextAfter1 = mgr.recordFailureAndAdvance(
            engineId = AiProviderEngine.GEMINI_HYDROGEN.id,
            configuredIds = configured,
            isQuotaLimit = true,
            isHardDailyQuota = true,
            reason = "Daily quota exceeded",
            nowMs = t0
        )
        assertEquals(AiProviderEngine.GROQ.id, nextAfter1)
        assertEquals(AiProviderEngine.GROQ.id, mgr.getActiveEngineId(configured, t0 + 5_000L))

        // Reload from disk in a fresh instance: must remember Groq is active and Hydrogen is parked
        val reloaded = SequentialAiQuotaManager(tempFile)
        assertEquals(QuotaResetCycle.H12, reloaded.getResetCycle())
        assertEquals(AiProviderEngine.GROQ.id, reloaded.getActiveEngineId(configured, t0 + 10_000L))
        val executionOrder = reloaded.getExecutionOrder(configured, nowMs = t0 + 10_000L)
        assertEquals(AiProviderEngine.GROQ.id, executionOrder.first())
        assertEquals(AiProviderEngine.GEMINI_HYDROGEN.id, executionOrder.last())

        // Once 12h reset window elapses, Hydrogen automatically clears its exhausted flag
        val afterReset = t0 + QuotaResetCycle.H12.durationMs + 1_000L
        assertFalse(reloaded.isCoolingDown(AiProviderEngine.GEMINI_HYDROGEN.id, afterReset))
    }

    @Test
    fun parsesOpenAiResponseAndResetHeaders() {
        val openAiJson = """
            {"choices":[{"message":{"role":"assistant","content":"{\"questions\":[{\"text\":\"সঠিক উত্তর কোনটি?\"}]}"}}]}
        """.trimIndent()
        val parsedOpenAi = ExternalAiClient.parseOpenAiResponseText(openAiJson)
        assertTrue(parsedOpenAi.contains("সঠিক উত্তর কোনটি?"))

        assertEquals(360_000L, ExternalAiClient.parseHumanDurationMs("6m0s"))
        assertEquals(5_400_000L, ExternalAiClient.parseHumanDurationMs("1h30m"))
        assertEquals(120_000L, ExternalAiClient.parseRetryAfterHeaderMs(retryAfter = "120"))
    }

    @Test
    fun routineSingleTopicSplittingAndSiblingIsolation() {
        val day18Gk = StudyCurriculum.splitTopicString("পুরস্কার, দিবস ও গুরুত্বপূর্ণ তথ্য")
        assertEquals(listOf("পুরস্কার", "দিবস", "গুরুত্বপূর্ণ তথ্য"), day18Gk)

        val siblingsOfNoun = StudyCurriculum.siblingTopicsOnSameDay(1, "Noun")
        assertFalse(siblingsOfNoun.contains("Noun"))
        assertTrue(siblingsOfNoun.contains("বিলাসী"))
        assertTrue(siblingsOfNoun.contains("ভাষা আন্দোলন"))
    }

    @Test
    fun missingExternalKeyReportsExactSecretName() = runTest {
        val client = ExternalAiClient(openAiKeyProvider = { "" }, keyResolver = { "" })
        assertEquals("OPENAI_API_KEY", AiProviderEngine.CHATGPT.secretName)
        assertEquals("GROQ_API_KEY", AiProviderEngine.GROQ.secretName)
        assertEquals("OPENROUTER_API_KEY", AiProviderEngine.OPENROUTER.secretName)
        assertEquals("MISTRAL_API_KEY", AiProviderEngine.MISTRAL.secretName)

        val openAiErr = runCatching { client.generateOpenAiText("test") }.exceptionOrNull()
        assertTrue(openAiErr?.message.orEmpty().contains("OPENAI_API_KEY"))

        val groqErr = runCatching { client.generateCompatibleText(AiProviderEngine.GROQ, "test") }.exceptionOrNull()
        assertTrue(groqErr?.message.orEmpty().contains("GROQ_API_KEY"))
    }

    @Test
    fun externalProvidersUseActiveNonDeprecatedModelsWithFallbacks() {
        assertEquals("openai/gpt-oss-120b", AiProviderEngine.GROQ.defaultModel)
        assertTrue(AiProviderEngine.GROQ.fallbackModels.contains("openai/gpt-oss-20b"))
        assertFalse(AiProviderEngine.GROQ.defaultModel.contains("llama-3.3-70b-versatile"))

        assertEquals("openrouter/free", AiProviderEngine.OPENROUTER.defaultModel)
        assertFalse(AiProviderEngine.OPENROUTER.defaultModel.contains("llama-3.3-70b-instruct:free"))
        assertTrue(AiProviderEngine.OPENROUTER.fallbackModels.isNotEmpty())
        assertTrue(AiProviderEngine.OPENROUTER.visionModels.contains("openrouter/free"))

        assertEquals("mistral-small-latest", AiProviderEngine.MISTRAL.defaultModel)
        assertTrue(AiProviderEngine.MISTRAL.fallbackModels.contains("ministral-8b-latest"))
    }

    @Test
    fun secretSanitizerRejectsPlaceholdersNullAndStripsQuotes() {
        assertEquals("", MultiAiConfig.readSecret(""))
        assertEquals("", MultiAiConfig.readSecret("   "))
        assertEquals("", MultiAiConfig.readSecret("null"))
        assertEquals("", MultiAiConfig.readSecret("OPENAI_API_KEY_DEFAULT_VALUE"))
        assertEquals("sk-test-123", MultiAiConfig.readSecret("  \"sk-test-123\"  "))
        assertEquals("gsk_abc", MultiAiConfig.readSecret("'gsk_abc'"))
    }

    @Test
    fun parseOpenAiResponseStripsThinkTagsAndSupportsPartArrays() {
        val withThink = """
            {"choices":[{"message":{"role":"assistant","content":"<think>reasoning here</think>\nসঠিক উত্তর হলো ক।"}}]}
        """.trimIndent()
        assertEquals("সঠিক উত্তর হলো ক।", ExternalAiClient.parseOpenAiResponseText(withThink))

        val arrayContent = """
            {"choices":[{"message":{"role":"assistant","content":[{"type":"text","text":"ব্যাখ্যা "},{"type":"text","text":"সম্পন্ন।"}]}}]}
        """.trimIndent()
        assertEquals("ব্যাখ্যা সম্পন্ন।", ExternalAiClient.parseOpenAiResponseText(arrayContent))
    }

    @Test
    fun multiProviderFailureSurfacesAllProvidersInsteadOfOnlyChatGpt() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val engine = com.example.ai.RahatAiEngine(context)
        val noCreditErr = com.example.ai.AiHttpException(
            statusCode = 429,
            providerLabel = "ChatGPT (OpenAI)",
            detail = "You have no credits remaining. Add credits to continue.",
            isDailyOrHardQuota = true
        )
        assertTrue(noCreditErr.isAccountWideBlock)
        assertTrue(noCreditErr.isRateOrQuotaError)

        val agg = com.example.ai.AllAiProvidersFailedException(
            failures = listOf(
                com.example.ai.AiProviderFailure(AiProviderEngine.GEMINI_HYDROGEN, "App Check/অনুমতি ব্যর্থ (403)", statusCode = 403),
                com.example.ai.AiProviderFailure(AiProviderEngine.GROQ, "মডেল পাওয়া যায়নি/বন্ধ (404)", statusCode = 404),
                com.example.ai.AiProviderFailure(AiProviderEngine.CHATGPT, "ক্রেডিট শেষ (429)", statusCode = 429)
            ),
            primaryCause = noCreditErr
        )
        val formatted = engine.formatAiErrorBn(agg)
        assertTrue(formatted.contains("Hydrogen"))
        assertTrue(formatted.contains("Groq"))
        assertTrue(formatted.contains("ChatGPT"))
        assertTrue(formatted.contains("403"))
        assertTrue(formatted.contains("404"))
        assertTrue(formatted.contains("ক্রেডিট শেষ"))
    }

    @Test
    fun onlyFourConfiguredApiKeyEnginesAndFourKeylessEnginesExist() {
        val concrete = AiProviderEngine.concreteEngines()
        assertEquals(8, concrete.size)

        val keyless = concrete.filter { it.isKeyless }
        assertEquals(
            listOf(
                AiProviderEngine.GEMINI_HYDROGEN,
                AiProviderEngine.GEMINI_FLASH_LITE,
                AiProviderEngine.GEMINI_FLASH_38,
                AiProviderEngine.POLLINATIONS
            ),
            keyless
        )
        assertFalse(AiProviderEngine.POLLINATIONS.isFirebaseGemini)
        assertTrue(AiProviderEngine.POLLINATIONS.isExternal)
        assertTrue(AiProviderEngine.POLLINATIONS.isKeyless)

        val apiKeyEngines = concrete.filter { !it.isKeyless }
        assertEquals(
            listOf("GROQ_API_KEY", "OPENROUTER_API_KEY", "MISTRAL_API_KEY", "OPENAI_API_KEY"),
            apiKeyEngines.map { it.secretName }
        )
        apiKeyEngines.forEach { engine ->
            assertFalse("${engine.name} endpoint blank", engine.endpoint.isNullOrBlank())
            assertTrue("${engine.name} defaultModel blank", engine.defaultModel.isNotBlank())
            assertTrue("${engine.name} must be external", engine.isExternal)
            assertFalse("${engine.name} must not be Firebase Gemini", engine.isFirebaseGemini)
        }
    }
}
