package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiLocalCache
import com.example.ai.RahatAiEngine
import com.example.ai.SequentialAiQuotaManager
import com.example.data.local.CurrentAffairCard
import com.example.data.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiReliabilityTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `ai local cache persists explanations current affairs and study coach across instances`() {
        val writer = AiLocalCache(context)
        writer.putExplanation("q_key_1", "মূল ব্যাখ্যা: সঠিক উত্তর B।", nowMs = 1_000L, providerLabel = "Groq")

        val affairs = listOf(
            CurrentAffairCard(
                id = "ca_ai_1",
                subject = "GK",
                title = "বাংলাদেশ সংবিধান",
                fact = "১৬ ডিসেম্বর ১৯৭২ থেকে কার্যকর।",
                question = "কবে কার্যকর হয়?",
                options = listOf("৪ নভেম্বর", "১৬ ডিসেম্বর", "২৬ মার্চ", "১০ এপ্রিল"),
                correctIndex = 1,
                explanation = "১৬ ডিসেম্বর ১৯৭২।"
            )
        )
        writer.putCurrentAffairs(affairs, dateKey = "2026-12-27")
        writer.putStudyCoachAdvice("2026-12-27|1|2|3|75", "আজ ইংরেজি ভোকাবুলারি বেশি পড়ুন।", nowMs = 2_000L)

        // Fresh instance simulates app cold restart
        val reader = AiLocalCache(context)
        assertEquals("মূল ব্যাখ্যা: সঠিক উত্তর B।", reader.getExplanation("q_key_1"))
        assertEquals("মূল ব্যাখ্যা: সঠিক উত্তর B।" to "Groq", reader.getExplanationEntry("q_key_1"))
        assertNull(reader.getExplanation("missing_key"))

        val loadedAffairs = reader.getCurrentAffairs()
        assertEquals(1, loadedAffairs.size)
        assertEquals("ca_ai_1", loadedAffairs.first().id)
        assertEquals("2026-12-27", reader.getCurrentAffairsDateKey())

        assertEquals(
            "আজ ইংরেজি ভোকাবুলারি বেশি পড়ুন।",
            reader.getStudyCoachAdvice("2026-12-27|1|2|3|75")
        )
        assertNull(reader.getStudyCoachAdvice("2026-12-27|2|3|0|90"))
        assertNotNull(reader.getStudyCoachAdvice(expectedSignature = null))
    }

    @Test
    fun `ai local cache enforces lru cap for explanations`() {
        val cache = AiLocalCache(context)
        val total = AiLocalCache.MAX_EXPLAIN_ENTRIES + 25
        for (i in 0 until total) {
            cache.putExplanation("lru_$i", "text_$i", nowMs = i.toLong() + 1L)
        }
        assertNull(cache.getExplanation("lru_0"))
        assertNull(cache.getExplanation("lru_24"))
        assertEquals("text_${total - 1}", cache.getExplanation("lru_${total - 1}"))
    }

    @Test
    fun `model cooldown tracker routes healthy models first and recovers after expiry`() {
        val tracker = SequentialAiQuotaManager()
        val models = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash")

        tracker.markFailed("gemini-4-hydrogen", durationMs = 45_000L, nowMs = 1_000L)
        assertTrue(tracker.isCoolingDown("gemini-4-hydrogen", nowMs = 10_000L))
        assertFalse(tracker.isCoolingDown("gemini-3.5-flash-lite", nowMs = 10_000L))

        val ordered = tracker.orderHealthyFirst(models, { it }, nowMs = 10_000L)
        assertEquals(
            listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-4-hydrogen"),
            ordered
        )

        // After cooldown expires, original priority order is restored
        val recovered = tracker.orderHealthyFirst(models, { it }, nowMs = 50_000L)
        assertEquals(models, recovered)
        assertFalse(tracker.isCoolingDown("gemini-4-hydrogen", nowMs = 50_000L))
    }

    @Test
    fun `explain cache key is deterministic and ignores extra whitespace`() {
        val engine = RahatAiEngine(context)
        val q1 = Question(
            id = "1",
            text = "What is   the synonym of Happy?",
            optionA = "Sad",
            optionB = "Joyful",
            optionC = "Angry",
            optionD = "Tired"
        )
        val q2 = Question(
            id = "2",
            text = "what is the synonym of happy?",
            optionA = "Sad",
            optionB = "Joyful",
            optionC = "Angry",
            optionD = "Tired"
        )
        assertEquals(engine.explainCacheKey(q1), engine.explainCacheKey(q2))
    }
}
