package com.example.data.local

import com.example.data.model.ExamHistory
import java.util.Calendar
import java.util.Locale

data class UniversityExamPreset(
    val code: String,
    val nameBn: String,
    val positiveMark: Double,
    val negativeMark: Double,
    val defaultMcqCount: Int,
    val durationMinutes: Int,
    val cutMarkPctHint: Int,
    val descBn: String
)

object AdmissionPresets {
    val ALL = listOf(
        UniversityExamPreset(
            code = "DU",
            nameBn = "ঢাকা বিশ্ববিদ্যালয় (DU)",
            positiveMark = 1.0,
            negativeMark = 0.25,
            defaultMcqCount = 60,
            durationMinutes = 45,
            cutMarkPctHint = 68,
            descBn = "৬০ MCQ • +1.0 / -0.25 • ৪৫ মিনিট"
        ),
        UniversityExamPreset(
            code = "JU",
            nameBn = "জাহাঙ্গীরনগর (JU)",
            positiveMark = 1.0,
            negativeMark = 0.20,
            defaultMcqCount = 80,
            durationMinutes = 55,
            cutMarkPctHint = 65,
            descBn = "৮০ MCQ • +1.0 / -0.20 • ৫৫ মিনিট"
        ),
        UniversityExamPreset(
            code = "RU",
            nameBn = "রাজশাহী (RU)",
            positiveMark = 1.25,
            negativeMark = 0.20,
            defaultMcqCount = 80,
            durationMinutes = 60,
            cutMarkPctHint = 62,
            descBn = "৮০ MCQ • +1.25 / -0.20 • ৬০ মিনিট"
        ),
        UniversityExamPreset(
            code = "CU",
            nameBn = "চট্টগ্রাম (CU)",
            positiveMark = 1.0,
            negativeMark = 0.25,
            defaultMcqCount = 100,
            durationMinutes = 60,
            cutMarkPctHint = 58,
            descBn = "১০০ MCQ • +1.0 / -0.25 • ৬০ মিনিট"
        ),
        UniversityExamPreset(
            code = "GST",
            nameBn = "গুচ্ছ (GST)",
            positiveMark = 1.0,
            negativeMark = 0.25,
            defaultMcqCount = 100,
            durationMinutes = 60,
            cutMarkPctHint = 55,
            descBn = "১০০ MCQ • +1.0 / -0.25 • ৬০ মিনিট"
        )
    )

    fun byCode(code: String): UniversityExamPreset =
        ALL.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL.first()
}

data class AchievementBadge(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val tier: String, // GOLD | SILVER | BRONZE
    val unlocked: Boolean,
    val progressLabel: String
)

data class LevelSummary(
    val level: Int,
    val titleBn: String,
    val totalXp: Int,
    val levelStartXp: Int,
    val nextLevelXp: Int
)

fun computeLevelAndBadges(
    totalMcqSolved: Int,
    streakDays: Int,
    examsTaken: Int,
    focusMinutesToday: Int,
    bestScorePct: Int,
    masteredVocab: Int
): Pair<LevelSummary, List<AchievementBadge>> {
    val totalXp = (totalMcqSolved * 2) + (examsTaken * 40) + (streakDays * 25) +
        (focusMinutesToday / 2) + (masteredVocab * 3)
    val level = (totalXp / 250) + 1
    val startXp = (level - 1) * 250
    val nextXp = level * 250
    val levelTitle = when {
        level >= 15 -> "ভর্তি চ্যাম্পিয়ন"
        level >= 10 -> "ঢাবি লিজেন্ড"
        level >= 6 -> "মাস্টার স্কলার"
        level >= 3 -> "নিয়মিত যোদ্ধা"
        else -> "নতুন অভিযাত্রী"
    }

    val badges = listOf(
        AchievementBadge(
            id = "mcq_100",
            titleBn = "সেঞ্চুরি সলভার",
            subtitleBn = "১০০টি MCQ সমাধান",
            tier = "BRONZE",
            unlocked = totalMcqSolved >= 100,
            progressLabel = "${totalMcqSolved.coerceAtMost(100)}/100"
        ),
        AchievementBadge(
            id = "mcq_500",
            titleBn = "প্রশ্নব্যাংক যোদ্ধা",
            subtitleBn = "৫০০টি MCQ সমাধান",
            tier = "SILVER",
            unlocked = totalMcqSolved >= 500,
            progressLabel = "${totalMcqSolved.coerceAtMost(500)}/500"
        ),
        AchievementBadge(
            id = "mcq_1500",
            titleBn = "অ্যাডমিশন গ্র্যান্ডমাস্টার",
            subtitleBn = "১৫০০টি MCQ সমাধান",
            tier = "GOLD",
            unlocked = totalMcqSolved >= 1500,
            progressLabel = "${totalMcqSolved.coerceAtMost(1500)}/1500"
        ),
        AchievementBadge(
            id = "streak_3",
            titleBn = "৩ দিনের ছন্দ",
            subtitleBn = "টানা ৩ দিন স্ট্রাইক",
            tier = "BRONZE",
            unlocked = streakDays >= 3,
            progressLabel = "${streakDays.coerceAtMost(3)}/3"
        ),
        AchievementBadge(
            id = "streak_7",
            titleBn = "সপ্তাহজুড়ে অদম্য",
            subtitleBn = "টানা ৭ দিন স্ট্রাইক",
            tier = "SILVER",
            unlocked = streakDays >= 7,
            progressLabel = "${streakDays.coerceAtMost(7)}/7"
        ),
        AchievementBadge(
            id = "exam_5",
            titleBn = "মডেল টেস্টার",
            subtitleBn = "৫টি পরীক্ষা সম্পন্ন",
            tier = "SILVER",
            unlocked = examsTaken >= 5,
            progressLabel = "${examsTaken.coerceAtMost(5)}/5"
        ),
        AchievementBadge(
            id = "top_80",
            titleBn = "টপ স্কোরার ৮০%+",
            subtitleBn = "যেকোনো পরীক্ষায় ৮০% স্কোর",
            tier = "GOLD",
            unlocked = bestScorePct >= 80,
            progressLabel = "$bestScorePct%"
        ),
        AchievementBadge(
            id = "focus_120",
            titleBn = "ডিপ ফোকাস মাস্টার",
            subtitleBn = "আজ ২+ ঘণ্টা ফোকাস",
            tier = "GOLD",
            unlocked = focusMinutesToday >= 120,
            progressLabel = "${focusMinutesToday.coerceAtMost(120)}/120 মি."
        )
    )
    return LevelSummary(level, levelTitle, totalXp, startXp, nextXp) to badges
}

data class CutMarkPrediction(
    val preset: UniversityExamPreset,
    val estimatedChancePct: Int,
    val statusBn: String
)

fun computeCutMarkPredictions(history: List<ExamHistory>): List<CutMarkPrediction> {
    val valid = history.filter { it.maxScore > 0.0 }
    val avgPct = if (valid.isEmpty()) 0.0 else {
        valid.take(10).map { (it.score / it.maxScore) * 100.0 }.average()
    }
    return AdmissionPresets.ALL.map { preset ->
        val chance = if (valid.isEmpty()) {
            0
        } else {
            val diff = avgPct - preset.cutMarkPctHint
            (55.0 + diff * 2.2).toInt().coerceIn(8, 98)
        }
        val status = when {
            valid.isEmpty() -> "কমপক্ষে ১টি পরীক্ষা দিন"
            chance >= 75 -> "শক্তিশালী অবস্থান"
            chance >= 55 -> "কাছাকাছি — আর একটু পুশ!"
            else -> "আরও অনুশীলন প্রয়োজন"
        }
        CutMarkPrediction(preset, chance, status)
    }
}

data class WrittenPromptItem(
    val id: String,
    val taskType: String,
    val titleBn: String,
    val promptText: String,
    val hintBn: String
)

object WrittenPromptBank {
    val DEFAULT_PROMPTS = listOf(
        WrittenPromptItem(
            id = "w_tr_1",
            taskType = "বাংলা থেকে ইংরেজি অনুবাদ",
            titleBn = "DU B • অনুবাদ চর্চা ১",
            promptText = "Translate into English: \"শিক্ষা শুধু পরীক্ষায় ভালো ফলাফল করার মাধ্যম নয়; এটি একজন মানুষকে সৎ, যুক্তিবাদী ও মানবিক করে তোলে।\"",
            hintBn = "Passive বা 'not only... but also' গঠন ব্যবহার করলে বাক্য সুন্দর হবে।"
        ),
        WrittenPromptItem(
            id = "w_tr_2",
            taskType = "ইংরেজি থেকে বাংলা অনুবাদ",
            titleBn = "DU B • অনুবাদ চর্চা ২",
            promptText = "বাংলায় অনুবাদ করুন: \"Consistency beats intensity when preparing for competitive exams; small daily habits build unshakable confidence.\"",
            hintBn = "শাব্দিক নয়, সাবলীল ভাবানুবাদ লেখার চেষ্টা করুন।"
        ),
        WrittenPromptItem(
            id = "w_para_1",
            taskType = "সংক্ষিপ্ত অনুচ্ছেদ (Paragraph)",
            titleBn = "DU • সময় ব্যবস্থাপনা",
            promptText = "Write a concise paragraph (60–90 words) on: \"The Value of Time Management for Admission Candidates\".",
            hintBn = "Topic sentence, 2 supporting ideas, এবং একটি শক্তিশালী concluding sentence রাখুন।"
        ),
        WrittenPromptItem(
            id = "w_short_1",
            taskType = "সংক্ষিপ্ত বাংলা বিশ্লেষণ",
            titleBn = "DU • মুক্তিযুদ্ধ ও তারুণ্য",
            promptText = "সংক্ষেপে (৪–৬ বাক্যে) লেখো: ১৯৫২ সালের ভাষা আন্দোলনের চেতনা কীভাবে বাঙালির পরবর্তী গণআন্দোলনকে প্রভাবিত করেছিল?",
            hintBn = "সাল, মূল ত্যাগ ও ঐতিহাসিক ধারাবাহিকতা উল্লেখ করুন।"
        )
    )
}

data class CurrentAffairCard(
    val id: String,
    val subject: String,
    val title: String,
    val fact: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object DefaultCurrentAffairs {
    val ITEMS = listOf(
        CurrentAffairCard(
            id = "ca_1",
            subject = "GK",
            title = "বাংলাদেশের সংবিধান ও মূলনীতি",
            fact = "১৯৭২ সালের ৪ নভেম্বর গণপরিষদে বাংলাদেশের সংবিধান গৃহীত হয় এবং ১৬ ডিসেম্বর ১৯৭২ থেকে কার্যকর হয়।",
            question = "বাংলাদেশের সংবিধান কবে কার্যকর হয়?",
            options = listOf("৪ নভেম্বর ১৯৭২", "১৬ ডিসেম্বর ১৯৭২", "২৬ মার্চ ১৯৭২", "১০ এপ্রিল ১৯৭২"),
            correctIndex = 1,
            explanation = "গৃহীত হয় ৪ নভেম্বর ১৯৭২, কিন্তু কার্যকর হয় ১৬ ডিসেম্বর ১৯৭২ থেকে।"
        ),
        CurrentAffairCard(
            id = "ca_2",
            subject = "ENGLISH",
            title = "High-Yield Preposition Rule",
            fact = "'Abide by' অর্থ নিয়ম মেনে চলা, 'Abide in/at' অর্থ বসবাস করা এবং 'Abide with' অর্থ কারো সাথে থাকা।",
            question = "Every student must abide ___ the exam hall rules.",
            options = listOf("with", "in", "by", "at"),
            correctIndex = 2,
            explanation = "নিয়ম বা সিদ্ধান্ত মেনে চলা বোঝাতে 'abide by' বসে।"
        ),
        CurrentAffairCard(
            id = "ca_3",
            subject = "BANGLA",
            title = "বাংলা বানানের গুরুত্বপূর্ণ নিয়ম",
            fact = "রেফ-এর পর কখনো ব্যঞ্জনবর্ণের দ্বিত্ব হয় না। যেমন: সূর্য (সূর্য্য নয়), কর্ম (কর্ম্ম নয়), ধর্ম।",
            question = "নিচের কোন বানানটি শুদ্ধ?",
            options = listOf("সূর্য্য", "কার্য্যক্রম", "ধর্ম", "মর্ম্ম"),
            correctIndex = 2,
            explanation = "বাংলা একাডেমির নিয়ম অনুযায়ী রেফের পর ব্যঞ্জনবর্ণ দ্বিত্ব হয় না।"
        ),
        CurrentAffairCard(
            id = "ca_4",
            subject = "GK",
            title = "আন্তর্জাতিক সংস্থা — সদর দপ্তর",
            fact = "জাতিসংঘের সদর দপ্তর নিউইয়র্কে, UNESCO প্যারিসে, WHO জেনেভায় এবং আন্তর্জাতিক বিচার আদালত (ICJ) হেগ শহরে।",
            question = "UNESCO-এর সদর দপ্তর কোথায় অবস্থিত?",
            options = listOf("জেনেভা", "ভিয়েনা", "প্যারিস", "রোম"),
            correctIndex = 2,
            explanation = "UNESCO (United Nations Educational, Scientific and Cultural Organization)-এর সদর দপ্তর ফ্রান্সের প্যারিসে।"
        ),
        CurrentAffairCard(
            id = "ca_5",
            subject = "ENGLISH",
            title = "Subject-Verb Agreement Trap",
            fact = "'Neither...nor' বা 'Either...or' দিয়ে দুটি subject যুক্ত হলে verb তার সবচেয়ে কাছের subject অনুযায়ী হয়।",
            question = "Neither the teacher nor the students ___ present yesterday.",
            options = listOf("was", "were", "is", "has been"),
            correctIndex = 1,
            explanation = "নিকটতম subject 'the students' (plural) এবং গতকাল বোঝাচ্ছে তাই 'were' বসবে।"
        )
    )
}

object GrandTestSchedule {
    data class Status(
        val isLiveNow: Boolean,
        val headlineBn: String,
        val countdownBn: String
    )

    fun currentStatus(): Status {
        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val isFridayLive = dayOfWeek == Calendar.FRIDAY && hour in 20..22
        if (isFridayLive) {
            return Status(
                isLiveNow = true,
                headlineBn = "সাপ্তাহিক লাইভ গ্র্যান্ড মডেল টেস্ট চলছে!",
                countdownBn = "এখনই অংশ নিন • রাত ১১টা পর্যন্ত লাইভ"
            )
        }

        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            var daysAhead = Calendar.FRIDAY - get(Calendar.DAY_OF_WEEK)
            if (daysAhead < 0 || (daysAhead == 0 && timeInMillis <= now.timeInMillis)) {
                daysAhead += 7
            }
            add(Calendar.DAY_OF_YEAR, daysAhead)
        }
        val diffMs = (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        val days = diffMs / (24 * 60 * 60 * 1000L)
        val hours = (diffMs / (60 * 60 * 1000L)) % 24
        val mins = (diffMs / (60 * 1000L)) % 60
        return Status(
            isLiveNow = false,
            headlineBn = "সাপ্তাহিক গ্র্যান্ড মডেল টেস্ট (শুক্রবার রাত ৮টা)",
            countdownBn = String.format(Locale.US, "বাকি %d দিন %d ঘণ্টা %d মিনিট", days, hours, mins)
        )
    }
}
