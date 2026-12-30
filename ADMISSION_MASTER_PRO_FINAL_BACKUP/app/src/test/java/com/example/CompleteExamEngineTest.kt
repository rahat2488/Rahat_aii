package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.exam.ExamMarkingScheme
import com.example.exam.ExamScoringEngine
import com.example.exam.ExamSessionRecoveryStore
import com.example.exam.LocalExamSessionSnapshot
import com.example.exam.PendingCloudExamResult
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
class CompleteExamEngineTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun sampleQuestions(): List<Question> = listOf(
        Question(id = "q1", subject = Subject.BANGLA.name, correctIndex = 0L),
        Question(id = "q2", subject = Subject.BANGLA.name, correctIndex = 1L),
        Question(id = "q3", subject = Subject.ENGLISH.name, correctIndex = 2L),
        Question(id = "q4", subject = Subject.GK.name, correctIndex = 3L),
        Question(id = "q5", subject = Subject.GK.name, correctIndex = 0L)
    )

    @Test
    fun `default marking scheme calculates plus 1 minus 0_25 and 0 accurately without drift`() {
        val questions = sampleQuestions()
        // q1 correct (+1), q2 correct (+1), q3 wrong (-0.25), q4 wrong (-0.25), q5 skipped (0)
        val answers = mapOf(0 to 0, 1 to 1, 2 to 0, 3 to 1)
        val result = ExamScoringEngine.computeScore(questions, answers)

        assertEquals(5, result.totalQuestions)
        assertEquals(2, result.correctCount)
        assertEquals(2, result.wrongCount)
        assertEquals(1, result.skippedCount)
        assertEquals(2.0, result.positiveMarksTotal, 0.0001)
        assertEquals(0.5, result.negativeDeductionTotal, 0.0001)
        assertEquals(1.5, result.score, 0.0001)
        assertEquals(5.0, result.maxScore, 0.0001)
        assertEquals(2, result.banglaCorrect)
        assertEquals(2, result.banglaTotal)
        assertEquals(0, result.englishCorrect)
        assertEquals(1, result.englishTotal)
        assertEquals(0, result.gkCorrect)
        assertEquals(2, result.gkTotal)
        assertEquals(listOf("q3", "q4"), result.wrongQuestions.map { it.id })
    }

    @Test
    fun `custom exam marking scheme is respected and never overridden`() {
        val questions = sampleQuestions().take(4)
        // 3 correct, 1 wrong under JU-style +1 / -0.20 scheme -> 3.0 - 0.20 = 2.80
        val juScheme = ExamMarkingScheme(positiveMark = 1.0, negativeMark = 0.20)
        val juResult = ExamScoringEngine.computeScore(
            questions = questions,
            answers = mapOf(0 to 0, 1 to 1, 2 to 2, 3 to 0),
            scheme = juScheme
        )
        assertEquals(2.8, juResult.score, 0.0001)
        assertEquals(4.0, juResult.maxScore, 0.0001)
        assertEquals("+1 / −0.2 / 0", juScheme.summaryLabelBn())

        // Zero-penalty custom scheme
        val noNeg = ExamMarkingScheme(positiveMark = 2.0, negativeMark = 0.0)
        val noNegResult = ExamScoringEngine.computeScore(
            questions = questions,
            answers = mapOf(0 to 0, 1 to 0, 2 to 2),
            scheme = noNeg
        )
        assertEquals(4.0, noNegResult.score, 0.0001)
        assertEquals(8.0, noNegResult.maxScore, 0.0001)
    }

    @Test
    fun `changing answer replaces previous single choice and blocks edits after submit`() {
        val questions = sampleQuestions()
        val mutableAnswers = mutableMapOf<Int, Int>()

        // First pick wrong on q1
        assertTrue(ExamScoringEngine.canAcceptAnswer(0, questions.size, 2, isSubmitted = false, isSubmitting = false))
        mutableAnswers[0] = 2
        // Change answer on q1 to correct (0) — single choice map replaces prior value
        assertTrue(ExamScoringEngine.canAcceptAnswer(0, questions.size, 0, isSubmitted = false, isSubmitting = false))
        mutableAnswers[0] = 0
        assertEquals(1, mutableAnswers.size)
        assertEquals(0, mutableAnswers[0])

        // Invalid option index or question index rejected
        assertFalse(ExamScoringEngine.canAcceptAnswer(0, questions.size, 4, isSubmitted = false, isSubmitting = false))
        assertFalse(ExamScoringEngine.canAcceptAnswer(-1, questions.size, 0, isSubmitted = false, isSubmitting = false))
        assertFalse(ExamScoringEngine.canAcceptAnswer(9, questions.size, 0, isSubmitted = false, isSubmitting = false))

        val scored = ExamScoringEngine.computeScore(questions, mutableAnswers)
        assertEquals(1, scored.correctCount)
        assertEquals(0, scored.wrongCount)
        assertEquals(4, scored.skippedCount)
        assertEquals(1.0, scored.score, 0.0001)

        // After submit, NO further changes allowed
        assertFalse(ExamScoringEngine.canAcceptAnswer(0, questions.size, 1, isSubmitted = true, isSubmitting = false))
        assertFalse(ExamScoringEngine.canAcceptAnswer(1, questions.size, 1, isSubmitted = false, isSubmitting = true))
    }

    @Test
    fun `local recovery store restores answers flagged review current index and deadline after restart`() {
        val uid = "exam_recovery_test_user"
        val writer = ExamSessionRecoveryStore(context, uid)
        writer.clearActiveSession()

        val now = 1_760_000_000_000L
        val snapshot = LocalExamSessionSnapshot(
            sessionId = "sess_recover_1",
            title = "DU B Model Test 01",
            mode = "EXAM",
            orderMode = "ORIGINAL",
            dayNumber = 3,
            subject = "UNIT_B",
            questionIds = listOf("q1", "q2", "q3", "q4", "q5"),
            answers = mapOf(0 to 0, 2 to 2, 4 to 1),
            flagged = setOf(1, 2),
            positiveMark = 1.0,
            negativeMark = 0.25,
            startedAtMillis = now,
            deadlineMillis = now + 600_000L,
            durationMinutes = 10,
            currentIndex = 2,
            requiresOmrGate = false,
            isOmrVerified = true,
            isPreExamConfirmed = true
        )
        writer.saveActiveSession(snapshot)

        // Simulate app refresh / restart via brand new store instance
        val reader = ExamSessionRecoveryStore(context, uid)
        val restored = reader.loadActiveSession()
        assertNotNull(restored)
        assertEquals("sess_recover_1", restored!!.sessionId)
        assertEquals(mapOf(0 to 0, 2 to 2, 4 to 1), restored.answers)
        assertEquals(setOf(1, 2), restored.flagged)
        assertEquals(2, restored.currentIndex)
        assertEquals(now + 600_000L, restored.deadlineMillis)
        assertEquals(0.25, restored.negativeMark, 0.0001)

        // Clearing removes snapshot cleanly
        reader.clearActiveSession()
        assertNull(ExamSessionRecoveryStore(context, uid).loadActiveSession())
    }

    @Test
    fun `duplicate submission prevention works across restart and offline queue persists safely`() {
        val uid = "exam_idempotency_test_user"
        val sid = "sess_unique_99"
        val writer = ExamSessionRecoveryStore(context, uid)

        assertTrue(ExamScoringEngine.canSubmitSession(sid, false, false, writer.getSubmittedSessionIds()))
        writer.markSubmitted(sid)

        // Fresh store instance simulates reload — duplicate submit MUST stay blocked
        val reader = ExamSessionRecoveryStore(context, uid)
        assertTrue(reader.hasSubmitted(sid))
        assertFalse(ExamScoringEngine.canSubmitSession(sid, false, false, reader.getSubmittedSessionIds()))
        assertFalse(ExamScoringEngine.canSubmitSession(sid, true, false, emptySet()))
        assertFalse(ExamScoringEngine.canSubmitSession(sid, false, true, emptySet()))

        // Offline pending cloud submission survives restart until explicitly removed on sync
        val pending = PendingCloudExamResult(
            sessionId = sid,
            title = "GST Practice Exam",
            mode = "EXAM",
            orderMode = "SHUFFLE",
            subject = "MIXED",
            dayNumber = 5L,
            totalQuestions = 5L,
            correctCount = 4L,
            wrongCount = 1L,
            skippedCount = 0L,
            score = 3.75,
            maxScore = 5.0,
            positiveMark = 1.0,
            negativeMark = 0.25,
            elapsedSeconds = 180L,
            englishCorrect = 1L,
            englishTotal = 1L,
            banglaCorrect = 2L,
            banglaTotal = 2L,
            gkCorrect = 1L,
            gkTotal = 2L,
            isVocabExam = false,
            displayName = "Test Student",
            targetUnit = "B",
            photoUrl = ""
        )
        writer.enqueuePendingCloudResult(pending)
        val reloadedQueue = ExamSessionRecoveryStore(context, uid).getPendingCloudResults()
        assertEquals(1, reloadedQueue.size)
        assertEquals(3.75, reloadedQueue.first().score, 0.0001)
        assertEquals(sid, reloadedQueue.first().toExamHistory().id)

        // After successful cloud sync, remove from queue
        reader.removePendingCloudResult(sid)
        assertTrue(ExamSessionRecoveryStore(context, uid).getPendingCloudResults().isEmpty())
    }
}
