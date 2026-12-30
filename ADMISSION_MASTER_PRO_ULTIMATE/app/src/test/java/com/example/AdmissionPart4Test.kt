package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuestionBankClassifier
import com.example.data.local.QuestionOrigin
import com.example.data.local.StudentExtrasStore
import com.example.data.local.StudentPrivacyAndTargets
import com.example.data.local.UniversityGroup
import com.example.data.local.computeDashboardMetrics
import com.example.data.model.ExamHistory
import com.example.data.model.Question
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdmissionPart4Test {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `classifier detects all nine university groups accurately`() {
        val cases = listOf(
            "DU B 2022-23" to UniversityGroup.DU,
            "CU A 2021-22" to UniversityGroup.CU,
            "RU C 2020-21" to UniversityGroup.RU,
            "JU D 2023-24" to UniversityGroup.JU,
            "JnU B 2019-20" to UniversityGroup.JNU,
            "GST 2023-24" to UniversityGroup.GST,
            "BUP FASS 2024" to UniversityGroup.BUP,
            "NU Honours 2021" to UniversityGroup.NU,
            "45th BCS" to UniversityGroup.OTHER
        )
        cases.forEachIndexed { idx, (source, expected) ->
            val q = Question(id = "u_$idx", source = source)
            assertEquals("Expected $expected for '$source'", expected, QuestionBankClassifier.detectUniversity(q, emptyMap()))
        }
    }

    @Test
    fun `classifier extracts year and unit and strictly separates AI from verified PYQ`() {
        val pyq = Question(id = "q_pyq", source = "DU B Unit 2022-23", vaultFileId = "vf_qb")
        val aiQ = Question(
            id = "q_ai",
            source = "AI • DU B 2022-23",
            tags = listOf("ai_generated"),
            vaultFileId = "vf_ai"
        )
        val modelQ = Question(id = "q_mt", source = "Model Test 03", vaultFileId = "vf_mt")
        val adminQ = Question(id = "q_adm", source = "রাহাত অ্যাডমিন স্পেশাল")

        val vaultMap = mapOf(
            "vf_qb" to VaultFile(id = "vf_qb", category = VaultCategory.QUESTION_BANK.name, title = "DU B 2022-23"),
            "vf_ai" to VaultFile(id = "vf_ai", category = VaultCategory.QUESTION_BANK.name, fileName = "ai_topic_du.json", title = "AI • DU"),
            "vf_mt" to VaultFile(id = "vf_mt", category = VaultCategory.MODEL_TEST.name, title = "Model Test 03")
        )

        assertEquals("2022-23", QuestionBankClassifier.extractYear(pyq, vaultMap))
        assertEquals("B", QuestionBankClassifier.extractUnit(pyq, vaultMap))
        assertEquals(QuestionOrigin.PREVIOUS_YEAR, QuestionBankClassifier.classifyOrigin(pyq, vaultMap))
        assertEquals(QuestionOrigin.AI_PRACTICE, QuestionBankClassifier.classifyOrigin(aiQ, vaultMap))
        assertEquals(QuestionOrigin.MODEL_TEST, QuestionBankClassifier.classifyOrigin(modelQ, vaultMap))
        assertEquals(QuestionOrigin.ADMIN_PRACTICE, QuestionBankClassifier.classifyOrigin(adminQ, vaultMap))
        assertTrue(QuestionBankClassifier.isImportantQuestion(Question(difficulty = "HARD")))
        assertFalse(QuestionBankClassifier.isImportantQuestion(Question(difficulty = "EASY")))
    }

    @Test
    fun `computeDashboardMetrics aggregates today weekly monthly average and best scores`() {
        val nowMs = 1_760_000_000_000L
        val oneDayMs = 24L * 60L * 60L * 1000L
        val todayTs = Timestamp(Date(nowMs - 1_000L))
        val fiveDaysAgoTs = Timestamp(Date(nowMs - 5L * oneDayMs))
        val twentyDaysAgoTs = Timestamp(Date(nowMs - 20L * oneDayMs))
        val fortyDaysAgoTs = Timestamp(Date(nowMs - 40L * oneDayMs))

        val history = listOf(
            ExamHistory(id = "1", totalQuestions = 20, score = 16.0, maxScore = 20.0, createdAt = todayTs),        // 80%
            ExamHistory(id = "2", totalQuestions = 30, score = 18.0, maxScore = 30.0, createdAt = fiveDaysAgoTs), // 60%
            ExamHistory(id = "3", totalQuestions = 50, score = 45.0, maxScore = 50.0, createdAt = twentyDaysAgoTs), // 90%
            ExamHistory(id = "4", totalQuestions = 40, score = 20.0, maxScore = 40.0, createdAt = fortyDaysAgoTs)   // 50%
        )

        val metrics = computeDashboardMetrics(history, nowMs = nowMs)
        assertEquals(140L, metrics.totalSolved)
        assertEquals(4, metrics.totalAttempts)
        assertEquals(70, metrics.averagePct)
        assertEquals(90, metrics.bestPct)
        assertEquals(20L, metrics.todaySolved)
        assertEquals(2, metrics.weeklyExams)
        assertEquals(70, metrics.weeklyAvgPct)
        assertEquals(3, metrics.monthlyExams)
        assertEquals(76, metrics.monthlyAvgPct)
    }

    @Test
    fun `student extras store persists seen questions collections pdf bookmarks and privacy settings`() {
        val uid = "test_part4_uid"
        val writer = StudentExtrasStore(context, uid)
        writer.clearSeenQuestions()

        writer.markQuestionsSeen(listOf("q1", "q2"))
        writer.markQuestionsSeen(listOf("q2", "q3"))
        writer.saveCollections(mapOf("DU Final" to setOf("q1", "q3")))
        writer.saveBookmarkedPdfIds(setOf("pdf_101"))
        writer.savePrivacyAndTargets(
            StudentPrivacyAndTargets(
                targetUniversities = setOf("DU", "JU"),
                dailyQuestionTarget = 75,
                showOnMeritList = false,
                allowFriendRequests = true,
                hideAcademicNumbers = true
            )
        )

        // Fresh instance simulates app restart
        val reader = StudentExtrasStore(context, uid)
        assertEquals(setOf("q1", "q2", "q3"), reader.getSeenQuestionIds())
        assertEquals(mapOf("DU Final" to setOf("q1", "q3")), reader.getCollections())
        assertEquals(setOf("pdf_101"), reader.getBookmarkedPdfIds())

        val prefs = reader.getPrivacyAndTargets()
        assertEquals(setOf("DU", "JU"), prefs.targetUniversities)
        assertEquals(75, prefs.dailyQuestionTarget)
        assertFalse(prefs.showOnMeritList)
        assertTrue(prefs.allowFriendRequests)
        assertTrue(prefs.hideAcademicNumbers)

        reader.clearSeenQuestions()
        assertTrue(reader.getSeenQuestionIds().isEmpty())
    }
}
