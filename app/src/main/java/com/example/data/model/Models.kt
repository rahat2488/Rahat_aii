package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object AppConstants {
    const val APP_NAME = "রাহাত অ্যাডমিশন"
    const val APP_SUBTITLE = "বিশ্ববিদ্যালয় ভর্তি প্রস্তুতির স্মার্ট স্টাডি অ্যাপ"
    const val ORG_NAME = "রাহাত অ্যাডমিশন"
    const val ORG_TAGLINE = "স্মার্ট প্র্যাকটিস, OMR পরীক্ষা ও পূর্ণাঙ্গ প্রস্তুতি"
    const val DAILY_MCQ_TARGET = 400
    const val DAILY_QB_TARGET = 200
    const val DAILY_MT_TARGET = 200
    const val DAILY_VOCAB_TARGET = 10

    /**
     * Universal exam timer formula:
     * - Exactly 100 marks -> 60 minutes (configurable from Admin Panel)
     * - Any other mark total -> half of the marks (e.g., 50->25, 60->30, 40->20, 30->15, 20->10)
     */
    fun calculateExamDurationMinutes(
        questionCount: Int,
        positiveMark: Double = 1.0,
        hundredMarkMinutes: Int = 60,
        halfTimeForOthers: Boolean = true
    ): Int {
        val marks = kotlin.math.round(questionCount * positiveMark).toInt().coerceAtLeast(1)
        return when {
            marks == 100 -> hundredMarkMinutes.coerceIn(1, 300)
            halfTimeForOthers -> kotlin.math.round(marks / 2.0).toInt().coerceIn(1, 300)
            else -> marks.coerceIn(1, 300)
        }
    }

    // Preserved Super Admin UIDs from master specification
    val SUPER_ADMIN_UIDS = setOf(
        "pPuwa4ddeROXcGY4fcx2fssNed62",
        "mbcaBlboyrhgTgRKBB7YzvyOenj2"
    )
    const val SUPER_ADMIN_EMAIL = "rafidul900@gmail.com"
}

enum class UserRole(val key: String, val labelBn: String) {
    MEMBER("member", "সদস্য"),
    ADMIN("admin", "অ্যাডমিন"),
    SUPER_ADMIN("super_admin", "সুপার অ্যাডমিন")
}

enum class ThemeMode(val labelBn: String) {
    LIGHT("লাইট"),
    DARK("ডার্ক"),
    AMOLED("AMOLED"),
    SEPIA("সেপিয়া");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class FontScaleMode(val labelBn: String, val multiplier: Float) {
    SMALL("ছোট", 0.90f),
    NORMAL("স্বাভাবিক", 1.00f),
    LARGE("বড়", 1.12f),
    XLARGE("আরও বড়", 1.24f);

    companion object {
        fun fromRaw(raw: String?): FontScaleMode =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class Subject(val labelBn: String) {
    ENGLISH("English"),
    BANGLA("বাংলা"),
    GK("সাধারণ জ্ঞান"),
    MIXED("সমন্বিত");

    companion object {
        fun fromRaw(raw: String?): Subject =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MIXED
    }
}

enum class OrderMode(val labelBn: String) {
    ORIGINAL("হুবহু"),
    SHUFFLE("এলোমেলো"),
    SERIAL("সিরিয়াল");

    companion object {
        fun fromRaw(raw: String?): OrderMode =
            entries.firstOrNull { it.name == raw } ?: ORIGINAL
    }
}

enum class SessionMode(val labelBn: String) {
    PRACTICE("প্র্যাকটিস"),
    EXAM("পরীক্ষা");

    companion object {
        fun fromRaw(raw: String?): SessionMode =
            entries.firstOrNull { it.name == raw } ?: PRACTICE
    }
}

enum class Difficulty(val labelBn: String) {
    EASY("সহজ"),
    MEDIUM("মাঝারি"),
    HARD("কঠিন");

    companion object {
        fun fromRaw(raw: String?): Difficulty =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class VaultCategory(val labelBn: String) {
    QUESTION_BANK("প্রশ্নব্যাংক"),
    MODEL_TEST("মডেল টেস্ট"),
    TOPIC_TEST("টপিক টেস্ট"),
    VOCABULARY("ভোকাবুলারি");

    companion object {
        fun fromRaw(raw: String?): VaultCategory =
            entries.firstOrNull { it.name == raw } ?: QUESTION_BANK
    }
}

enum class VocabAccent(val label: String) {
    UK("UK"),
    US("US")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val sscRoll: String = "",
    val hscRoll: String = "",
    val hscReg: String = "",
    val photoUrl: String = "",
    val photoData: String = "",
    val bio: String = "",
    val targetUnit: String = "",
    val batch: String = "",
    val streakDays: Long = 0L,
    val lastActiveDate: String = "",
    val themeMode: String = ThemeMode.LIGHT.name,
    val totalMcqSolved: Long = 0L,
    val emailVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val bio: String = "",
    val targetUnit: String = "",
    val batch: String = "",
    val photoUrl: String = "",
    val photoData: String = "",
    val streakDays: Long = 0L,
    val completedRoutineDays: Long = 0L,
    val totalMcqSolved: Long = 0L,
    val isPublic: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val userIds: List<String> = emptyList(),
    val requesterId: String = "",
    val recipientId: String = "",
    val status: String = "pending",
    val lastMessageText: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isAccepted(): Boolean = status == "accepted"
    fun isPending(): Boolean = status == "pending"
    fun peerUid(myUid: String): String = userIds.firstOrNull { it != myUid }.orEmpty()
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun deterministicFriendshipId(uidA: String, uidB: String): String =
    if (uidA <= uidB) "${uidA}_$uidB" else "${uidB}_$uidA"

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val role: String = UserRole.ADMIN.key,
    val grantedBy: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Question(
    @DocumentId val id: String = "",
    val text: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val subject: String = Subject.MIXED.name,
    val topic: String = "",
    val dayNumber: Long = 0L,
    val source: String = "",
    val difficulty: String = Difficulty.MEDIUM.name,
    val vaultFileId: String = "",
    val tags: List<String> = emptyList(),
    val visibility: String = "org",
    val createdBy: String = "",
    val fingerprint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun options(): List<String> = listOf(optionA, optionB, optionC, optionD)
    fun safeCorrectIndex(): Int = correctIndex.toInt().coerceIn(0, 3)

    /** Extracts the original JSON/upload sequence number stored via "seq:00000" tag, or Int.MAX_VALUE if legacy. */
    fun sequenceIndex(): Int {
        val tag = tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SEQ_PREFIX) } ?: return Int.MAX_VALUE
        return tag.removePrefix(QuestionMarkup.TAG_SEQ_PREFIX).toIntOrNull() ?: Int.MAX_VALUE
    }

    /** Extracts optional section title stored via "sec:..." tag. */
    fun sectionTag(): String? =
        tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SECTION_PREFIX) }
            ?.removePrefix(QuestionMarkup.TAG_SECTION_PREFIX)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    /** Extracts optional per-section question number stored via "secnum:..." tag. */
    fun explicitSectionNumber(): Int? =
        tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SECTION_NUM_PREFIX) }
            ?.removePrefix(QuestionMarkup.TAG_SECTION_NUM_PREFIX)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }

    /** Extracts optional passage group key stored via "pgrp:..." tag. */
    fun passageGroupTag(): String? =
        tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_PASSAGE_GROUP_PREFIX) }
            ?.removePrefix(QuestionMarkup.TAG_PASSAGE_GROUP_PREFIX)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    /** Extracts optional passage placement ("before" or "after") stored via "ppos:..." tag. */
    fun passagePositionTag(): String? =
        tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_PASSAGE_POS_PREFIX) }
            ?.removePrefix(QuestionMarkup.TAG_PASSAGE_POS_PREFIX)
            ?.trim()
            ?.takeIf { it == "before" || it == "after" }

    /** Returns true when this question belongs to an optional/elective group (e.g., Unit D GK/Math/Economics). */
    fun isElectiveTagged(): Boolean =
        tags.any { it.startsWith(QuestionMarkup.TAG_ELECTIVE_PREFIX) }

    /** Extracts passage title, passage body, placement, and clean stem from this question. */
    fun extractedParts(): ExtractedQuestionParts =
        QuestionMarkup.extractFromQuestionFields(text, explanation)

    /** Returns explanation text without any hidden overflow passage block. */
    fun visibleExplanation(): String = QuestionMarkup.cleanExplanation(explanation)

    /** Returns user-visible tags excluding internal ordering/section/passage tags. */
    fun displayTags(): List<String> = tags.filterNot { QuestionMarkup.isInternalTag(it) }
}

@Keep
@IgnoreExtraProperties
data class VaultFile(
    @DocumentId val id: String = "",
    val title: String = "",
    val fileName: String = "",
    val fileType: String = "JSON",
    val category: String = VaultCategory.QUESTION_BANK.name,
    val subject: String = Subject.MIXED.name,
    val dayNumber: Long = 0L,
    val questionCount: Long = 0L,
    val errorCount: Long = 0L,
    val visibility: String = "org",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Strictly true ONLY for uploaded Question Bank & Model Test files.
     * Excludes AI/topic-based test records so topic tests never mix into QB/MT folders.
     */
    fun isQbOrMtOnly(): Boolean =
        (category == VaultCategory.QUESTION_BANK.name || category == VaultCategory.MODEL_TEST.name) &&
            !fileName.startsWith("ai_topic_") &&
            !fileName.startsWith("admin_ai_") &&
            !title.startsWith("AI •") &&
            !title.startsWith("AI প্রশ্নব্যাংক")
}

@Keep
@IgnoreExtraProperties
data class CustomSet(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = Subject.MIXED.name,
    val dayNumber: Long = 0L,
    val questionIds: List<String> = emptyList(),
    val examMode: String = OrderMode.ORIGINAL.name,
    val durationMinutes: Long = 20L,
    val positiveMark: Double = 1.0,
    val negativeMark: Double = 0.25,
    val visibility: String = "private",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabDeck(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Custom",
    val dayNumber: Long = 0L,
    val description: String = "",
    val entryCount: Long = 0L,
    val visibility: String = "private",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActiveSession(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = SessionMode.PRACTICE.name,
    val orderMode: String = OrderMode.ORIGINAL.name,
    val dayNumber: Long = 0L,
    val subject: String = Subject.MIXED.name,
    val setId: String = "",
    val currentIndex: Long = 0L,
    val totalQuestions: Long = 0L,
    val answeredCount: Long = 0L,
    val positiveMark: Double = 1.0,
    val negativeMark: Double = 0.25,
    val startedAtMillis: Long = 0L,
    val deadlineMillis: Long = 0L,
    val questionIdsJson: String = "[]",
    val answersJson: String = "{}",
    val flaggedJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamHistory(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = SessionMode.EXAM.name,
    val orderMode: String = OrderMode.ORIGINAL.name,
    val subject: String = Subject.MIXED.name,
    val dayNumber: Long = 0L,
    val totalQuestions: Long = 0L,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val skippedCount: Long = 0L,
    val score: Double = 0.0,
    val maxScore: Double = 0.0,
    val positiveMark: Double = 1.0,
    val negativeMark: Double = 0.25,
    val elapsedSeconds: Long = 0L,
    val englishCorrect: Long = 0L,
    val englishTotal: Long = 0L,
    val banglaCorrect: Long = 0L,
    val banglaTotal: Long = 0L,
    val gkCorrect: Long = 0L,
    val gkTotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeakTopic(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val questionText: String = "",
    val subject: String = Subject.MIXED.name,
    val topic: String = "",
    val dayNumber: Long = 0L,
    val intervalDays: Long = 1L,
    val mistakeCount: Long = 1L,
    val nextReviewMillis: Long = 0L,
    val mastered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionNote(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val bookmarked: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabProgress(
    @DocumentId val id: String = "",
    val entryId: String = "",
    val dayNumber: Long = 1L,
    val mastered: Boolean = false,
    val bookmarked: Boolean = false,
    val reviewCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyProgress(
    @DocumentId val id: String = "",
    val dayNumber: Long = 1L,
    val qbSolved: Long = 0L,
    val mtSolved: Long = 0L,
    val vocabReviewed: Long = 0L,
    val routineDone: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isRoutineCleared: Boolean get() = routineDone > 0L
    val isVocabCleared: Boolean get() = vocabReviewed >= AppConstants.DAILY_VOCAB_TARGET.toLong()
    val isQbCleared: Boolean get() = qbSolved >= AppConstants.DAILY_QB_TARGET.toLong()
    val isMtCleared: Boolean get() = mtSolved >= AppConstants.DAILY_MT_TARGET.toLong()
    val isQbMtCleared: Boolean get() = isQbCleared && isMtCleared

    val routinePercent: Int get() = if (isRoutineCleared) 25 else 0
    val vocabPercent: Int
        get() = ((vocabReviewed.toDouble() / AppConstants.DAILY_VOCAB_TARGET) * 25.0)
            .toInt().coerceIn(0, 25)
    val qbPercent: Int
        get() = ((qbSolved.toDouble() / AppConstants.DAILY_QB_TARGET) * 25.0)
            .toInt().coerceIn(0, 25)
    val mtPercent: Int
        get() = ((mtSolved.toDouble() / AppConstants.DAILY_MT_TARGET) * 25.0)
            .toInt().coerceIn(0, 25)

    val clearedPillarsCount: Int
        get() = (if (isRoutineCleared) 1 else 0) +
            (if (isVocabCleared) 1 else 0) +
            (if (isQbMtCleared) 1 else 0)

    val completionPercent: Int
        get() = (routinePercent + vocabPercent + qbPercent + mtPercent).coerceIn(0, 100)

    val isStreakDayCleared: Boolean
        get() = completionPercent >= 100 || (isRoutineCleared && isVocabCleared && isQbMtCleared)
}

data class DayStreakSummary(
    val consecutiveDays: Int,
    val totalCompletedDays: Int,
    val nextTargetDay: Int,
    val completedDayNumbers: Set<Int>
)

fun computeDayStreakSummary(dailyProgress: Map<Int, DailyProgress>): DayStreakSummary {
    val completed = (1..22).filter { day ->
        dailyProgress[day]?.isStreakDayCleared == true
    }.toSet()
    var consecutive = 0
    for (day in 1..22) {
        if (day in completed) consecutive++ else break
    }
    val nextDay = (1..22).firstOrNull { it !in completed } ?: 22
    return DayStreakSummary(
        consecutiveDays = consecutive,
        totalCompletedDays = completed.size,
        nextTargetDay = nextDay,
        completedDayNumbers = completed
    )
}

data class VocabEntry(
    val id: String,
    val serial: Int,
    val dayNumber: Int,
    val category: String,
    val word: String,
    val meaning: String,
    val errata: String = "",
    val isCustom: Boolean = false
)

data class DayPlan(
    val dayNumber: Int,
    val titleBn: String,
    val englishTopic: String,
    val banglaTopic: String,
    val gkTopic: String,
    val isMilestone: Boolean = false
)

data class TopicUnit(
    val dayNumber: Int,
    val subject: Subject,
    val title: String
)

data class VocabDayMeta(
    val dayNumber: Int,
    val titleBn: String,
    val rangeLabel: String,
    val expectedCount: Int,
    val isRevision: Boolean = false,
    val revisionDays: IntRange? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class ModelTestAttempt(
    @DocumentId val id: String = "",
    val testKey: String = "",
    val testTitle: String = "",
    val userId: String = "",
    val displayName: String = "",
    val targetUnit: String = "",
    val photoUrl: String = "",
    val score: Double = 0.0,
    val maxScore: Double = 0.0,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val skippedCount: Long = 0L,
    val elapsedSeconds: Long = 0L,
    @ServerTimestamp val submittedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizBattle(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val hostUid: String = "",
    val guestUid: String = "",
    val hostName: String = "",
    val guestName: String = "",
    val title: String = "",
    val subject: String = Subject.MIXED.name,
    val questionIdsJson: String = "[]",
    val status: String = "waiting", // waiting | active | finished | cancelled
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val hostAnswered: Long = 0L,
    val guestAnswered: Long = 0L,
    val hostFinished: Boolean = false,
    val guestFinished: Boolean = false,
    val hostElapsedSec: Long = 0L,
    val guestElapsedSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val joinCode: String = "",
    val creatorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberStatsJson: String = "{}", // JSON map of uid -> {"name","focusMin","mcqSolved"}
    val weeklyGoalHours: Long = 35L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun normalizeMeritTestKey(title: String): String {
    val clean = title.trim().lowercase()
        .replace(Regex("[^a-z0-9\\u0980-\\u09FF]+"), "_")
        .trim('_')
    return if (clean.isEmpty()) "test_${title.hashCode()}" else clean.take(100)
}

fun makeQuestionFingerprint(text: String): String {
    val plain = QuestionMarkup.stripMarkupForPlainText(text)
    val cleaned = plain.lowercase()
        .replace(Regex("[^a-z0-9\\u0980-\\u09FF]+"), "_")
        .trim('_')
    return if (cleaned.isEmpty()) "q_${plain.hashCode()}" else cleaned.take(120)
}
