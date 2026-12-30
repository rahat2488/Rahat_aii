package com.example.exam

import com.example.data.model.Question
import com.example.data.model.Subject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Marking scheme for an examination.
 * Mandatory default rule: +1.0 correct, -0.25 wrong, 0.0 unanswered.
 * Respects custom exam settings whenever an exam explicitly defines its own scheme.
 */
data class ExamMarkingScheme(
    val positiveMark: Double = DEFAULT_POSITIVE_MARK,
    val negativeMark: Double = DEFAULT_NEGATIVE_MARK,
    val skippedMark: Double = DEFAULT_SKIPPED_MARK
) {
    val safePositive: Double get() = positiveMark.coerceIn(0.1, 20.0)
    val safeNegative: Double get() = negativeMark.coerceIn(0.0, 10.0)
    val safeSkipped: Double get() = skippedMark

    fun totalMaxScore(questionCount: Int): Double =
        ExamScoringEngine.round2(questionCount.coerceAtLeast(0) * safePositive)

    fun summaryLabelBn(): String =
        "+${ExamScoringEngine.formatMark(safePositive)} / −${ExamScoringEngine.formatMark(safeNegative)} / ${ExamScoringEngine.formatMark(safeSkipped)}"

    companion object {
        const val DEFAULT_POSITIVE_MARK = 1.0
        const val DEFAULT_NEGATIVE_MARK = 0.25
        const val DEFAULT_SKIPPED_MARK = 0.0

        fun fromRaw(positive: Double, negative: Double): ExamMarkingScheme = ExamMarkingScheme(
            positiveMark = if (positive.isFinite() && positive > 0.0) positive else DEFAULT_POSITIVE_MARK,
            negativeMark = if (negative.isFinite() && negative >= 0.0) negative else DEFAULT_NEGATIVE_MARK,
            skippedMark = DEFAULT_SKIPPED_MARK
        )
    }
}

enum class ExamSubmitSyncStatus {
    NONE,
    SYNCING,
    SYNCED,
    SAVED_OFFLINE_RETRY
}

data class ExamScoreResult(
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val positiveMarksTotal: Double,
    val negativeDeductionTotal: Double,
    val score: Double,
    val maxScore: Double,
    val englishCorrect: Int,
    val englishTotal: Int,
    val banglaCorrect: Int,
    val banglaTotal: Int,
    val gkCorrect: Int,
    val gkTotal: Int,
    val wrongQuestions: List<Question>
)

/**
 * Pure, deterministic scoring and validation engine for OMR & MCQ examinations.
 */
object ExamScoringEngine {

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun formatMark(value: Double): String {
        val rounded = round2(value)
        return when {
            rounded % 1.0 == 0.0 -> rounded.toInt().toString()
            (rounded * 10.0) % 1.0 == 0.0 -> String.format(Locale.US, "%.1f", rounded)
            else -> String.format(Locale.US, "%.2f", rounded)
        }
    }

    fun isValidOptionIndex(optionIndex: Int): Boolean = optionIndex in 0..3

    fun isValidQuestionIndex(questionIndex: Int, totalQuestions: Int): Boolean =
        questionIndex in 0 until totalQuestions

    fun canAcceptAnswer(
        questionIndex: Int,
        totalQuestions: Int,
        optionIndex: Int,
        isSubmitted: Boolean,
        isSubmitting: Boolean
    ): Boolean {
        if (isSubmitted || isSubmitting) return false
        return isValidQuestionIndex(questionIndex, totalQuestions) && isValidOptionIndex(optionIndex)
    }

    /**
     * Computes exact exam score using the session's configured [scheme].
     * Guarantees single-choice evaluation (one answer entry per question index),
     * clean 2-decimal rounding, and zero floating-point drift.
     */
    fun computeScore(
        questions: List<Question>,
        answers: Map<Int, Int>,
        scheme: ExamMarkingScheme = ExamMarkingScheme()
    ): ExamScoreResult {
        var correct = 0
        var wrong = 0
        var skipped = 0
        var enC = 0
        var enT = 0
        var bnC = 0
        var bnT = 0
        var gkC = 0
        var gkT = 0
        val wrongQuestions = mutableListOf<Question>()

        questions.forEachIndexed { idx, q ->
            val sub = Subject.fromRaw(q.subject)
            when (sub) {
                Subject.ENGLISH -> enT++
                Subject.BANGLA -> bnT++
                Subject.GK -> gkT++
                Subject.MIXED -> Unit
            }

            val chosen = answers[idx]
            when {
                chosen == null || !isValidOptionIndex(chosen) -> skipped++
                chosen == q.safeCorrectIndex() -> {
                    correct++
                    when (sub) {
                        Subject.ENGLISH -> enC++
                        Subject.BANGLA -> bnC++
                        Subject.GK -> gkC++
                        Subject.MIXED -> Unit
                    }
                }
                else -> {
                    wrong++
                    wrongQuestions.add(q)
                }
            }
        }

        val positiveTotal = round2(correct * scheme.safePositive)
        val negativeTotal = round2(wrong * scheme.safeNegative)
        val finalScore = round2(positiveTotal - negativeTotal + (skipped * scheme.safeSkipped))
        val maxScore = scheme.totalMaxScore(questions.size)

        return ExamScoreResult(
            totalQuestions = questions.size,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            positiveMarksTotal = positiveTotal,
            negativeDeductionTotal = negativeTotal,
            score = finalScore,
            maxScore = maxScore,
            englishCorrect = enC,
            englishTotal = enT,
            banglaCorrect = bnC,
            banglaTotal = bnT,
            gkCorrect = gkC,
            gkTotal = gkT,
            wrongQuestions = wrongQuestions
        )
    }

    /**
     * Checks whether submitting [sessionId] is safe (prevents duplicate submissions).
     */
    fun canSubmitSession(
        sessionId: String,
        isSubmitted: Boolean,
        isSubmitting: Boolean,
        alreadySubmittedIds: Set<String>
    ): Boolean {
        if (sessionId.isBlank()) return false
        if (isSubmitted || isSubmitting) return false
        return sessionId !in alreadySubmittedIds
    }
}
