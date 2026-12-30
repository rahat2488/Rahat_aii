package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionBankClassifier
import com.example.data.local.QuestionOrigin
import com.example.data.local.UniversityGroup
import com.example.data.model.ExamHistory
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.VaultFile
import com.example.data.model.WeakTopic
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MonoFontFamily
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminActivityLogEntry(
    val timestampMs: Long,
    val action: String,
    val detail: String
)

/**
 * Lightweight local persistent store for real Admin Activity Logs
 * (config saves, bulk AI runs, role changes, question management actions).
 */
object AdminActivityLogStore {
    private const val PREF_NAME = "rahat_admin_activity_logs"
    private const val KEY_LOGS = "logs_json"
    private const val MAX_LOGS = 80

    fun record(context: Context, action: String, detail: String) {
        val cleanAction = action.trim().take(80)
        val cleanDetail = detail.trim().take(240)
        if (cleanAction.isBlank()) return
        runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val existing = JSONArray(prefs.getString(KEY_LOGS, "[]") ?: "[]")
            val updated = JSONArray()
            updated.put(
                JSONObject()
                    .put("ts", System.currentTimeMillis())
                    .put("action", cleanAction)
                    .put("detail", cleanDetail)
            )
            for (i in 0 until minOf(existing.length(), MAX_LOGS - 1)) {
                updated.put(existing.getJSONObject(i))
            }
            prefs.edit().putString(KEY_LOGS, updated.toString()).apply()
        }
    }

    fun load(context: Context): List<AdminActivityLogEntry> = runCatching {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY_LOGS, "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    AdminActivityLogEntry(
                        timestampMs = obj.optLong("ts", 0L),
                        action = obj.optString("action"),
                        detail = obj.optString("detail")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun clear(context: Context) {
        runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LOGS)
                .apply()
        }
    }
}

/**
 * Per-student local persistence for the 24-day cumulative revision tracker
 * (strictly keyed by UID so one student never sees another student's data).
 * Leaves the existing 22-day routine topics completely untouched.
 */
object Revision24DayStore {
    private const val PREF_NAME = "rahat_revision_24day_tracker"

    private fun keyFor(userId: String): String {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return "completed_days_$safe"
    }

    fun loadCompletedDays(context: Context, userId: String): Set<Int> = runCatching {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(keyFor(userId), emptySet()).orEmpty()
        raw.mapNotNull { it.toIntOrNull() }.filter { it in 1..24 }.toSet()
    }.getOrDefault(emptySet())

    fun toggleDay(context: Context, userId: String, day: Int): Set<Int> {
        val current = loadCompletedDays(context, userId).toMutableSet()
        if (day in 1..24) {
            if (!current.add(day)) current.remove(day)
        }
        runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(keyFor(userId), current.map { it.toString() }.toSet()).apply()
        }
        return current
    }
}

/**
 * PART 06 — Result Comparison, Time Management & +1/-0.25/0 Verification Card
 * strictly driven by real ExamHistory data.
 */
@Composable
fun StudentResultComparisonAndTimeCard(
    examHistory: List<ExamHistory>,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val positiveColor = if (isDark) EmeraldBright else EmeraldDeep
    val negativeColor = if (isDark) Color(0xFFFF8A9D) else BurgundyRoyal

    val sorted = remember(examHistory) {
        examHistory.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val latest = sorted.firstOrNull()
    val previous = sorted.getOrNull(1)

    val totalCorrect = remember(sorted) { sorted.sumOf { it.correctCount } }
    val totalWrong = remember(sorted) { sorted.sumOf { it.wrongCount } }
    val totalSkipped = remember(sorted) { sorted.sumOf { it.skippedCount } }
    val totalQuestions = remember(sorted) { sorted.sumOf { it.totalQuestions } }
    val totalElapsedSec = remember(sorted) { sorted.sumOf { it.elapsedSeconds } }
    val avgSecPerQ = if (totalQuestions > 0 && totalElapsedSec > 0) {
        (totalElapsedSec.toDouble() / totalQuestions.toDouble())
    } else 0.0

    val weakestSubject = remember(sorted) {
        val subjects = listOf(
            "English" to (sorted.sumOf { it.englishCorrect } to sorted.sumOf { it.englishTotal }),
            "বাংলা" to (sorted.sumOf { it.banglaCorrect } to sorted.sumOf { it.banglaTotal }),
            "সাধারণ জ্ঞান" to (sorted.sumOf { it.gkCorrect } to sorted.sumOf { it.gkTotal })
        ).filter { it.second.second > 0 }
        subjects.minByOrNull { (_, pair) -> pair.first.toDouble() / pair.second.toDouble() }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("part6_result_comparison_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = ChampagneGold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ফলাফল তুলনা ও সময় ব্যবস্থাপনা",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "মার্কিং নিয়ম: সঠিক +1 • ভুল −0.25 • স্কিপ 0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (latest == null) {
                Text(
                    text = "এখনো কোনো পরীক্ষা দেওয়া হয়নি। পরীক্ষা সাবমিট করলে পূর্বের ফলাফলের সাথে তুলনা, গড় সময় ও দুর্বল বিষয় এখানে দেখা যাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Correct / Wrong / Skipped real totals
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactMetricTile("সঠিক (+1)", "$totalCorrect", positiveColor, Modifier.weight(1f))
                    CompactMetricTile("ভুল (−0.25)", "$totalWrong", negativeColor, Modifier.weight(1f))
                    CompactMetricTile("স্কিপ (0)", "$totalSkipped", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                }

                // Latest vs Previous Comparison
                val latestPct = if (latest.maxScore > 0) (latest.score / latest.maxScore) * 100.0 else 0.0
                if (previous != null) {
                    val prevPct = if (previous.maxScore > 0) (previous.score / previous.maxScore) * 100.0 else 0.0
                    val deltaPct = latestPct - prevPct
                    val isUp = deltaPct >= 0.0
                    val trendColor = if (isUp) positiveColor else negativeColor
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = trendColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, trendColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                                contentDescription = null,
                                tint = trendColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "সর্বশেষ বনাম আগের পরীক্ষা: ${if (isUp) "+" else ""}${"%.1f".format(deltaPct)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = trendColor
                                )
                                Text(
                                    text = "${latest.title}: ${"%.2f".format(latest.score)}/${"%.0f".format(latest.maxScore)}  |  আগেরটি: ${"%.2f".format(previous.score)}/${"%.0f".format(previous.maxScore)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "সর্বশেষ ফলাফল: ${latest.title} — ${"%.2f".format(latest.score)}/${"%.0f".format(latest.maxScore)} (${"%.1f".format(latestPct)}%)। আরও ১টি পরীক্ষা দিলে তুলনা দেখাবে।",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Time management summary & Weakest subject detection
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactMetricTile(
                        label = "গড় সময় / প্রশ্ন",
                        value = if (avgSecPerQ > 0) "${"%.1f".format(avgSecPerQ)} সে." else "—",
                        accent = if (isDark) ChampagneGold else MidnightNavy,
                        modifier = Modifier.weight(1f)
                    )
                    CompactMetricTile(
                        label = "মোট পরীক্ষার সময়",
                        value = "${totalElapsedSec / 60} মি.",
                        accent = if (isDark) ChampagneGold else MidnightNavy,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (weakestSubject != null) {
                    val (subjName, pair) = weakestSubject
                    val acc = ((pair.first.toDouble() / pair.second.toDouble()) * 100.0).toInt()
                    Text(
                        text = "সবচেয়ে দুর্বল বিষয়: $subjName ($acc% নির্ভুলতা, ${pair.first}/${pair.second}) — আগে এই বিষয়ে রিভিশন দিন।",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = negativeColor
                    )
                }
            }
        }
    }
}

/**
 * PART 06 — Smart Recommendations driven exclusively by real student data.
 */
@Composable
fun SmartRecommendationsCard(
    examHistory: List<ExamHistory>,
    weakTopics: List<WeakTopic>,
    savedQuestionsCount: Int,
    onLaunchWeakReview: () -> Unit,
    onLaunchSavedReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = remember { System.currentTimeMillis() }
    val dueWeak = remember(weakTopics, now) {
        weakTopics.count { !it.mastered && it.nextReviewMillis <= now }
    }
    val tips = remember(examHistory, weakTopics, savedQuestionsCount, dueWeak) {
        buildList {
            if (dueWeak > 0) {
                add("আজ $dueWeak টি ভুল প্রশ্নের রিভিশন বাকি আছে — এখনই রিভিউ করলে স্মৃতি দীর্ঘস্থায়ী হবে।")
            }
            if (savedQuestionsCount > 0) {
                add("আপনার $savedQuestionsCount টি সেভড প্রশ্ন রিভিশনের জন্য প্রস্তুত আছে।")
            }
            val latest = examHistory.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
            if (latest != null && latest.maxScore > 0) {
                val pct = (latest.score / latest.maxScore) * 100.0
                if (pct < 60.0) {
                    add("সর্বশেষ পরীক্ষায় স্কোর ${"%.0f".format(pct)}% — অনুমান করে ভুল দাগানো কমাতে −0.25 পেনাল্টি এড়িয়ে চলুন।")
                } else if (pct >= 80.0) {
                    add("চমৎকার ধারাবাহিকতা! সর্বশেষ পরীক্ষায় ${"%.0f".format(pct)}% — এখন পূর্ণ ১০০ প্রশ্নের মডেল টেস্ট দিয়ে সময় আয়ত্তে আনুন।")
                }
            } else {
                add("আপনার পারফরম্যান্স অনুযায়ী স্মার্ট পরামর্শ পেতে অন্তত ১টি মডেল টেস্ট বা প্র্যাকটিস শেষ করুন।")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("part6_smart_recommendations_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "স্মার্ট পরামর্শ (আপনার পারফরম্যান্স অনুযায়ী)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            tips.forEach { tip ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (dueWeak > 0 || savedQuestionsCount > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (dueWeak > 0) {
                        Button(
                            onClick = onLaunchWeakReview,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("ভুল রিভিশন ($dueWeak)", maxLines = 1)
                        }
                    }
                    if (savedQuestionsCount > 0) {
                        OutlinedButton(
                            onClick = onLaunchSavedReview,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("সেভড ($savedQuestionsCount)", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * PART 06 — 24-Day Cumulative Study Revision Tracker with Day 06 / 12 / 18 / 24 checkpoints
 * and 1, 3, 7, 15, 30-day spaced repetition reminder counters.
 * Preserves the original 22-day routine topics completely untouched.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cumulative24DayRevisionCard(
    userId: String,
    weakTopics: List<WeakTopic>,
    savedQuestionsCount: Int,
    onLaunchWeakReview: () -> Unit,
    onLaunchSavedReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var completedDays by remember(userId) {
        mutableStateOf(Revision24DayStore.loadCompletedDays(context, userId))
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = if (isDark) ChampagneGold else MidnightNavy
    val doneColor = if (isDark) EmeraldBright else EmeraldDeep

    val milestones = remember {
        listOf(
            6 to "Day 01–05 রিভিশন",
            12 to "Day 01–11 রিভিশন",
            18 to "Day 01–17 রিভিশন",
            24 to "Day 01–23 রিভিশন"
        )
    }
    val intervalBuckets = remember(weakTopics) {
        val active = weakTopics.filter { !it.mastered }
        listOf(1L, 3L, 7L, 15L, 30L).map { d ->
            d to active.count { it.intervalDays == d }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("part6_24day_revision_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = ChampagneGold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "২৪ দিনের কিউমুলেটিভ রিভিশন ট্র্যাকার",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "সম্পন্ন: ${completedDays.size}/২৪ দিন • মূল ২২ দিনের রুটিন অপরিবর্তিত",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (completedDays.size / 24f).coerceIn(0f, 1f) },
                color = doneColor,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            // Mandatory milestone checkpoints
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "কিউমুলেটিভ রিভিশন চেকপয়েন্ট",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    milestones.forEach { (dayNum, desc) ->
                        val isDone = dayNum in completedDays
                        FilterChip(
                            selected = isDone,
                            onClick = { completedDays = Revision24DayStore.toggleDay(context, userId, dayNum) },
                            label = {
                                Text(
                                    text = "Day ${dayNum.toString().padStart(2, '0')}: $desc",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("revision_milestone_day_$dayNum")
                        )
                    }
                }
            }

            // All 24 day toggle grid
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..24).forEach { d ->
                    val done = d in completedDays
                    val isMilestone = d == 6 || d == 12 || d == 18 || d == 24
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            done -> doneColor.copy(alpha = if (isDark) 0.28f else 0.16f)
                            isMilestone -> ChampagneGold.copy(alpha = 0.22f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isMilestone || done) 1.2.dp else 1.dp,
                            color = when {
                                done -> doneColor
                                isMilestone -> ChampagneGold
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                completedDays = Revision24DayStore.toggleDay(context, userId, d)
                            }
                            .testTag("revision_day_chip_$d")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = d.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                fontWeight = if (isMilestone || done) FontWeight.Bold else FontWeight.Medium,
                                color = if (done) doneColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Spaced repetition reminders: 1, 3, 7, 15, 30 days
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = "স্পেসড রিপিটিশন রিমাইন্ডার (১, ৩, ৭, ১৫ ও ৩০ দিন)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                intervalBuckets.forEach { (days, count) ->
                    CompactMetricTile(
                        label = "$days দিন",
                        value = "$count",
                        accent = if (count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onLaunchWeakReview,
                    enabled = weakTopics.any { !it.mastered },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("ভুল প্রশ্ন রিভিশন", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onLaunchSavedReview,
                    enabled = savedQuestionsCount > 0,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("সেভড ($savedQuestionsCount)", maxLines = 1)
                }
            }
        }
    }
}

/**
 * PART 06 — Real Password Change / Reset action inside Account Settings.
 * Sends a Firebase password reset email for email/password accounts; explains gracefully for Google-only sign-in.
 */
@Composable
fun AccountSecurityPasswordCard(
    userEmail: String,
    isOnline: Boolean,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isSending by remember { mutableStateOf(false) }
    val auth = remember { FirebaseAuth.getInstance() }
    val currentUser = auth.currentUser
    val hasPasswordProvider = remember(currentUser) {
        currentUser?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("part6_password_settings_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "পাসওয়ার্ড পরিবর্তন ও অ্যাকাউন্ট নিরাপত্তা",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasPasswordProvider) "ইমেইলে নিরাপদ পাসওয়ার্ড রিসেট লিংক পাঠানো হবে।"
                        else "আপনি Google অ্যাকাউন্ট দিয়ে যুক্ত আছেন — Google সেটিংস থেকে পাসওয়ার্ড পরিবর্তন করুন।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    when {
                        !isOnline -> onToast("ইন্টারনেট সংযোগ নেই। অনলাইনে এসে চেষ্টা করুন।")
                        userEmail.isBlank() -> onToast("অ্যাকাউন্টে ইমেইল পাওয়া যায়নি।")
                        !hasPasswordProvider -> onToast("এটি Google Sign-In অ্যাকাউন্ট। Google সিকিউরিটি সেটিংস থেকে পাসওয়ার্ড বদলান।")
                        else -> {
                            isSending = true
                            auth.sendPasswordResetEmail(userEmail)
                                .addOnCompleteListener { task ->
                                    isSending = false
                                    if (task.isSuccessful) {
                                        onToast("$userEmail ঠিকানায় পাসওয়ার্ড পরিবর্তনের লিংক পাঠানো হয়েছে।")
                                    } else {
                                        onToast(task.exception?.localizedMessage ?: "পাসওয়ার্ড লিংক পাঠানো যায়নি।")
                                    }
                                }
                        }
                    }
                },
                enabled = !isSending,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("send_password_reset_btn")
            ) {
                if (isSending) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (hasPasswordProvider) "পাসওয়ার্ড পরিবর্তন লিংক পাঠান" else "Google নিরাপত্তা তথ্য দেখুন",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * PART 06 — Admin Panel Question Origin Verification Breakdown, University/Subject/Topic Stats
 * and Persistent Admin Activity Log Viewer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminInsightsAndLogsSection(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    allUsers: List<UserProfile>,
    logRefreshToken: Int,
    onLogsCleared: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vaultMap = remember(vaultFiles) { vaultFiles.associateBy { it.id } }

    val originCounts = remember(questions, vaultMap) {
        val grouped = questions.groupBy { QuestionBankClassifier.classifyOrigin(it, vaultMap) }
        QuestionOrigin.entries.map { it to grouped[it].orEmpty().size }
    }
    val univCounts = remember(questions, vaultMap) {
        val grouped = questions.mapNotNull { QuestionBankClassifier.detectUniversity(it, vaultMap) }
            .groupingBy { it }
            .eachCount()
        UniversityGroup.entries.mapNotNull { g ->
            val c = grouped[g] ?: 0
            if (c > 0) g to c else null
        }
    }
    val subjectCounts = remember(questions) {
        Subject.entries.map { s ->
            s to questions.count { it.subject.equals(s.name, ignoreCase = true) }
        }
    }
    val topTopics = remember(questions) {
        questions.map { it.topic.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(10)
    }

    var logs by remember(logRefreshToken) {
        mutableStateOf(AdminActivityLogStore.load(context))
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Question Bank Origin & Verification Status
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = ChampagneGold)
                    Text(
                        text = "প্রশ্নব্যাংক যাচাই, বিশ্ববিদ্যালয় ও টপিক সারাংশ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Origin Status Breakdown
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    originCounts.forEach { (origin, count) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${origin.labelBn}: $count",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Subject Breakdown
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    subjectCounts.forEach { (subj, count) ->
                        CompactMetricTile(
                            label = subj.labelBn,
                            value = "$count",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (univCounts.isNotEmpty()) {
                    Text(
                        text = "বিশ্ববিদ্যালয়ভিত্তিক প্রশ্ন সংখ্যা",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        univCounts.forEach { (univ, count) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ChampagneGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${univ.code}: $count",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (topTopics.isNotEmpty()) {
                    Text(
                        text = "সর্বাধিক ব্যবহৃত টপিকসমূহ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topTopics.forEach { (topic, count) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "$topic ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (allUsers.isNotEmpty()) {
                    val totalSolvedAll = allUsers.sumOf { it.totalMcqSolved }
                    Text(
                        text = "মোট নিবন্ধিত শিক্ষার্থী: ${allUsers.size} জন • সম্মিলিত সমাধান: $totalSolvedAll টি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Persistent Admin Activity Logs
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_activity_log_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "অ্যাডমিন অ্যাক্টিভিটি লগ (${logs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (logs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                AdminActivityLogStore.clear(context)
                                logs = emptyList()
                                onLogsCleared()
                            },
                            modifier = Modifier.testTag("admin_clear_logs_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "লগ মুছুন",
                                tint = BurgundyRoyal
                            )
                        }
                    }
                }
                if (logs.isEmpty()) {
                    Text(
                        text = "এখনো কোনো অ্যাডমিন কার্যক্রমের লগ নেই। সেটিংস সেভ, AI জেনারেট বা রোল পরিবর্তন করলে এখানে রেকর্ড হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.take(15).forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = entry.action,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (entry.timestampMs > 0L) dateFmt.format(Date(entry.timestampMs)) else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.detail.isNotBlank()) {
                                Text(
                                    text = entry.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
