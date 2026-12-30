package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStudyConfig
import com.example.data.model.AppConstants
import com.example.data.model.DailyProgress
import com.example.data.model.DayPlan
import com.example.data.model.OrderMode
import com.example.data.model.Question
import com.example.data.model.SessionMode
import com.example.data.model.StudyCurriculum
import com.example.data.model.Subject
import com.example.data.model.TopicUnit
import com.example.data.model.VaultFile
import com.example.ui.theme.MonoFontFamily

@Composable
fun Routine22Screen(
    currentDay: Int,
    questions: List<Question>,
    dailyProgress: Map<Int, DailyProgress>,
    isGeneratingAi: Boolean,
    isAdmin: Boolean,
    aiProgressText: String? = null,
    generatingTopicKey: String? = null,
    vaultFiles: List<VaultFile> = emptyList(),
    onSelectCurrentDay: (Int) -> Unit,
    onLaunchAiTopic: (
        subject: Subject,
        topic: String,
        dayNumber: Int,
        mode: SessionMode,
        count: Int,
        durationMin: Int,
        posMark: Double,
        negMark: Double,
        saveToBank: Boolean,
        publishOrg: Boolean
    ) -> Unit,
    onLaunchSavedTopic: (
        title: String,
        pool: List<Question>,
        mode: SessionMode,
        orderMode: OrderMode,
        dayNumber: Int,
        subject: String,
        durationMin: Int,
        posMark: Double,
        negMark: Double,
        customCount: Int?
    ) -> Unit,
    onOpenDayVocabPractice: (dayNumber: Int) -> Unit,
    onLaunchDayVocabExam: (dayNumber: Int, count: Int) -> Unit,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onToggleDayRoutineDone: (dayNumber: Int, completed: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var expandedDay by remember { mutableIntStateOf(currentDay.coerceIn(1, 22)) }
    var activeTopicModal by remember { mutableStateOf<Pair<TopicUnit, SessionMode>?>(null) }
    // Uploaded QB & MT files stay strictly inside the QB/MT Folder Vault and NEVER appear in topic pools
    val qbMtFileIds = remember(vaultFiles) {
        vaultFiles.filter { it.isQbOrMtOnly() }.map { it.id }.toSet()
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "routine_header") {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "২২ দিনের টপিকভিত্তিক AI রুটিন",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "৬ দিনের সিরিয়াল ধাপে সাজানো রুটিন: প্র্যাকটিস সম্পূর্ণ আনলিমিটেড (কোনো প্রশ্ন সংখ্যা নেই), আর পরীক্ষায় ইচ্ছামতো ১০–৫০টি বা কাস্টম প্রশ্ন নিন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isGeneratingAi) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = aiProgressText ?: "AI টপিক বিশ্লেষণ করে খুঁটিনাটি প্রশ্ন তৈরি করছে...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        items(StudyCurriculum.routine22Days, key = { it.dayNumber }) { plan ->
            val isExpanded = expandedDay == plan.dayNumber
            val isToday = currentDay == plan.dayNumber
            val prog = dailyProgress[plan.dayNumber]
            val solved = (prog?.qbSolved ?: 0L) + (prog?.mtSolved ?: 0L)
            val subtopics = remember(plan.dayNumber) { StudyCurriculum.subtopicsForDay(plan) }
            val vocabMeta = remember(plan.dayNumber) {
                if (plan.dayNumber in 1..16) {
                    StudyCurriculum.vocab20Days.firstOrNull { it.dayNumber == plan.dayNumber }
                } else null
            }
            val revisionVocabLabel = remember(plan.dayNumber) {
                when (plan.dayNumber) {
                    20 -> "ভোকাবুলারি রিভিশন (Day 1–8)"
                    21 -> "ভোকাবুলারি রিভিশন (Day 9–16)"
                    22 -> "চূড়ান্ত ভোকাবুলারি রিভিশন (সব ১,০৯৪টি শব্দ)"
                    else -> null
                }
            }

            val phaseHeader = when (plan.dayNumber) {
                1 -> "ধাপ ১: দিন ১–৬ (প্রথম ৬ দিনের সিরিয়াল)" to "প্রাথমিক ভিত্তি ও মূল টপিকসমূহ"
                7 -> "ধাপ ২: দিন ৭–১২ (দ্বিতীয় ৬ দিনের সিরিয়াল)" to "মাঝারি থেকে কঠিন টপিক"
                13 -> "ধাপ ৩: দিন ১৩–১৯" to "বাকি সব নতুন টপিক সম্পূর্ণ করুন"
                20 -> "চূড়ান্ত রিভিশন: দিন ২০–২২" to "শুধুমাত্র শেষ ৩ দিনের পূর্ণ রিভিশন"
                else -> null
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (phaseHeader != null) {
                    Surface(
                        color = if (plan.dayNumber == 20) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (plan.dayNumber == 20) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (plan.dayNumber == 1) 0.dp else 6.dp)
                            .testTag("routine_phase_header_${plan.dayNumber}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = phaseHeader.first,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (plan.dayNumber == 20) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = phaseHeader.second,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isToday) 1.8.dp else 1.dp,
                        color = if (isToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                    // Header row (expand/collapse day)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                expandedDay = if (isExpanded) 0 else plan.dayNumber
                            }
                            .padding(vertical = 4.dp)
                            .testTag("routine_day_header_${plan.dayNumber}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    if (plan.isMilestone) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = "D${plan.dayNumber}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (plan.isMilestone) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = plan.titleBn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (plan.isMilestone) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "রিভিশন",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val dayPct = prog?.completionPercent ?: 0
                            Text(
                                text = "$dayPct% সম্পন্ন • সমাধান $solved/${AppConstants.DAILY_MCQ_TARGET}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dayPct >= 100) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (dayPct > 0) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rDone = prog?.isRoutineCleared == true
                                val vDone = prog?.isVocabCleared == true
                                val qmDone = prog?.isQbMtCleared == true
                                val allDone = prog?.isStreakDayCleared == true
                                DayPillarMiniChip("রুটিন", rDone)
                                DayPillarMiniChip("ভোকাব", vDone)
                                DayPillarMiniChip("QB+MT", qmDone)
                                if (allDone) {
                                    Surface(
                                        color = Color(0xFF16A34A),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "স্ট্রাইক",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!isToday) {
                            TextButton(
                                onClick = { onSelectCurrentDay(plan.dayNumber) },
                                modifier = Modifier.testTag("set_current_day_${plan.dayNumber}")
                            ) {
                                Text("আজ")
                            }
                        }
                        Icon(
                            if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isExpanded) "সঙ্কুচিত করুন" else "বিস্তারিত দেখুন"
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 3-Pillar Streak Toggle Bar for this Day
                            val routineCleared = prog?.isRoutineCleared == true
                            Surface(
                                color = if (routineCleared) Color(0xFF16A34A).copy(alpha = 0.1f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (routineCleared) Color(0xFF16A34A).copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            if (routineCleared) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (routineCleared) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "দিন ${plan.dayNumber} রুটিন পিলার (${prog?.clearedPillarsCount ?: 0}/3 সম্পন্ন)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    TextButton(
                                        onClick = { onToggleDayRoutineDone(plan.dayNumber, !routineCleared) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("toggle_routine_done_${plan.dayNumber}")
                                    ) {
                                        Text(
                                            text = if (routineCleared) "আনমার্ক" else "সম্পন্ন মার্ক",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Group subtopics by subject
                            listOf(Subject.ENGLISH, Subject.BANGLA, Subject.GK).forEach { subject ->
                                val group = subtopics.filter { it.subject == subject }
                                if (group.isNotEmpty()) {
                                    Text(
                                        text = when (subject) {
                                            Subject.ENGLISH -> "English (${group.size}টি টপিক)"
                                            Subject.BANGLA -> "বাংলা (${group.size}টি টপিক)"
                                            else -> "সাধারণ জ্ঞান (${group.size}টি টপিক)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    group.forEach { topicUnit ->
                                        val topicKey = "${topicUnit.dayNumber}_${topicUnit.subject.name}_${topicUnit.title.trim()}"
                                        val isThisTopicGenerating = isGeneratingAi && generatingTopicKey == topicKey
                                        val savedCount = questions.count {
                                            it.vaultFileId !in qbMtFileIds &&
                                                Subject.fromRaw(it.subject) == subject &&
                                                it.topic.trim().equals(topicUnit.title.trim(), ignoreCase = true) &&
                                                (it.dayNumber.toInt() == plan.dayNumber || it.dayNumber.toInt() == 0)
                                        }
                                        Surface(
                                            color = if (isThisTopicGenerating) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                width = if (isThisTopicGenerating) 1.5.dp else 1.dp,
                                                color = if (isThisTopicGenerating) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !isThisTopicGenerating) {
                                                    activeTopicModal = topicUnit to SessionMode.PRACTICE
                                                }
                                                .testTag("topic_card_${plan.dayNumber}_${subject.name}_${topicUnit.title.trim()}")
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = topicUnit.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "শুধু এই টপিক",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "আনলিমিটেড প্র্যাকটিস • সংরক্ষিত: $savedCount টি",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = {
                                                            // Practice mode launches immediately ONLY for this single topic;
                                                            // more AI questions auto-generate endlessly on scroll!
                                                            onLaunchAiTopic(
                                                                topicUnit.subject,
                                                                topicUnit.title,
                                                                topicUnit.dayNumber,
                                                                SessionMode.PRACTICE,
                                                                5,
                                                                60,
                                                                1.0,
                                                                0.0,
                                                                true,
                                                                false
                                                            )
                                                        },
                                                        enabled = !isThisTopicGenerating || savedCount > 0,
                                                        shape = RoundedCornerShape(10.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                                        modifier = Modifier
                                                            .weight(1.45f)
                                                            .height(48.dp)
                                                            .testTag("topic_practice_${plan.dayNumber}_${subject.name}")
                                                    ) {
                                                        if (isThisTopicGenerating && savedCount == 0) {
                                                            CircularProgressIndicator(
                                                                strokeWidth = 2.dp,
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        } else {
                                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        }
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(
                                                            text = if (isThisTopicGenerating && savedCount == 0) "তৈরি হচ্ছে..." else "আনলিমিটেড প্র্যাকটিস",
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = { activeTopicModal = topicUnit to SessionMode.EXAM },
                                                        enabled = !isThisTopicGenerating,
                                                        shape = RoundedCornerShape(10.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                                        modifier = Modifier
                                                            .weight(0.85f)
                                                            .height(48.dp)
                                                            .testTag("topic_exam_${plan.dayNumber}_${subject.name}")
                                                    ) {
                                                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text("পরীক্ষা", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Linked Vocabulary Day Plan Card (Days 1-16 new words, Days 20-22 revision only)
                            if (vocabMeta != null) {
                                Spacer(Modifier.height(2.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.AutoStories,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "ভোকাবুলারি Day ${vocabMeta.dayNumber}: ${vocabMeta.titleBn}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "মোট ${vocabMeta.expectedCount}টি শব্দ • প্র্যাকটিসে AI ছবি, পরীক্ষায় শুধু প্রশ্ন ও অপশন",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onOpenDayVocabPractice(vocabMeta.dayNumber) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("প্র্যাকটিস", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { onLaunchDayVocabExam(vocabMeta.dayNumber, 20) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ভোকাব পরীক্ষা", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            } else if (revisionVocabLabel != null) {
                                Spacer(Modifier.height(2.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.AutoStories,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = revisionVocabLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "প্র্যাকটিসে ছবি দেখে রিভিশন দিন • পরীক্ষায় কোনো ছবি থাকবে না",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val targetVocabDay = when (plan.dayNumber) {
                                                        20 -> 17
                                                        21 -> 19
                                                        else -> 0
                                                    }
                                                    onOpenDayVocabPractice(targetVocabDay)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("রিভিশন প্র্যাকটিস", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onLaunchDayVocabExam(plan.dayNumber, 30)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ভোকাব পরীক্ষা", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    val modalData = activeTopicModal
    if (modalData != null) {
        val (topicUnit, mode) = modalData
        val matchingSaved = remember(questions, topicUnit, qbMtFileIds) {
            questions.filter {
                it.vaultFileId !in qbMtFileIds &&
                    Subject.fromRaw(it.subject) == topicUnit.subject &&
                    it.topic.trim().equals(topicUnit.title.trim(), ignoreCase = true) &&
                    (it.dayNumber.toInt() == topicUnit.dayNumber || it.dayNumber.toInt() == 0)
            }
        }
        TopicLaunchDialog(
            topicUnit = topicUnit,
            mode = mode,
            savedPoolCount = matchingSaved.size,
            isAdmin = isAdmin,
            appConfig = appConfig,
            onDismiss = { activeTopicModal = null },
            onStartAi = { count, duration, pos, neg, saveToBank, publishOrg ->
                onLaunchAiTopic(
                    topicUnit.subject,
                    topicUnit.title,
                    topicUnit.dayNumber,
                    mode,
                    count,
                    duration,
                    pos,
                    neg,
                    saveToBank,
                    publishOrg
                )
                activeTopicModal = null
            },
            onStartSaved = { count, duration, pos, neg ->
                onLaunchSavedTopic(
                    "${topicUnit.subject.labelBn} • ${topicUnit.title}",
                    matchingSaved,
                    mode,
                    OrderMode.SHUFFLE,
                    topicUnit.dayNumber,
                    topicUnit.subject.name,
                    duration,
                    pos,
                    neg,
                    count
                )
                activeTopicModal = null
            }
        )
    }
}

@Composable
private fun TopicLaunchDialog(
    topicUnit: TopicUnit,
    mode: SessionMode,
    savedPoolCount: Int,
    isAdmin: Boolean,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onDismiss: () -> Unit,
    onStartAi: (count: Int, duration: Int, pos: Double, neg: Double, saveToBank: Boolean, publishOrg: Boolean) -> Unit,
    onStartSaved: (count: Int, duration: Int, pos: Double, neg: Double) -> Unit
) {
    var selectedCount by remember { mutableIntStateOf(if (mode == SessionMode.PRACTICE) 10 else 20) }
    var customCountText by remember { mutableStateOf("") }
    var durationText by remember {
        mutableStateOf(appConfig.examDurationMinutes(if (mode == SessionMode.PRACTICE) 10 else 20).toString())
    }
    var posMarkText by remember { mutableStateOf(appConfig.defaultPositiveMark.toString()) }
    var negMarkText by remember { mutableStateOf(appConfig.defaultNegativeMark.toString()) }
    var saveToBank by remember { mutableStateOf(true) }
    var publishOrg by remember { mutableStateOf(isAdmin) }

    val effectiveCount = customCountText.toIntOrNull()?.coerceIn(1, 100) ?: selectedCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (mode == SessionMode.PRACTICE) "প্র্যাকটিস মোড (AI আনলিমিটেড)" else "পরীক্ষা মোড (AI আনলিমিটেড)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "দিন ${topicUnit.dayNumber} • ${topicUnit.subject.labelBn}: ${topicUnit.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("কয়টি প্রশ্ন নিবেন নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(10, 20, 30, 40, 50).forEach { preset ->
                        FilterChip(
                            selected = customCountText.isBlank() && selectedCount == preset,
                            onClick = {
                                selectedCount = preset
                                customCountText = ""
                                durationText = appConfig.examDurationMinutes(preset).toString()
                            },
                            label = { Text("$preset") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("topic_count_$preset")
                        )
                    }
                }
                OutlinedTextField(
                    value = customCountText,
                    onValueChange = { customCountText = it.filter(Char::isDigit).take(3) },
                    label = { Text("অথবা নিজে লিখুন (1–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == SessionMode.EXAM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                            label = { Text("সময় (মিনিট)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = posMarkText,
                            onValueChange = { posMarkText = it },
                            label = { Text("+ মার্ক") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = negMarkText,
                            onValueChange = { negMarkText = it },
                            label = { Text("− মার্ক") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { saveToBank = !saveToBank }
                ) {
                    Checkbox(checked = saveToBank, onCheckedChange = { saveToBank = it })
                    Text("AI প্রশ্নগুলো আমার ভল্টে সংরক্ষণ করুন", style = MaterialTheme.typography.bodySmall)
                }
                if (isAdmin && saveToBank) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { publishOrg = !publishOrg }
                    ) {
                        Checkbox(checked = publishOrg, onCheckedChange = { publishOrg = it })
                        Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (savedPoolCount > 0) {
                    OutlinedButton(
                        onClick = {
                            onStartSaved(
                                effectiveCount,
                                durationText.toIntOrNull()?.coerceIn(1, 180) ?: 15,
                                posMarkText.toDoubleOrNull() ?: 1.0,
                                negMarkText.toDoubleOrNull() ?: 0.25
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("সংরক্ষিত ব্যাংক থেকে শুরু ($savedPoolCount টি)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartAi(
                        effectiveCount,
                        durationText.toIntOrNull()?.coerceIn(1, 180) ?: 15,
                        posMarkText.toDoubleOrNull() ?: 1.0,
                        negMarkText.toDoubleOrNull() ?: 0.25,
                        saveToBank,
                        publishOrg
                    )
                },
                modifier = Modifier.testTag("launch_ai_topic_confirm")
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("AI প্রশ্ন তৈরি ($effectiveCount টি)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun DayPillarMiniChip(label: String, done: Boolean) {
    Surface(
        color = if (done) Color(0xFF16A34A).copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = if (done) "✓ $label" else label,
            style = MaterialTheme.typography.labelSmall,
            color = if (done) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

