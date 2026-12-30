package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyProgress
import com.example.data.model.Question
import com.example.data.model.StudyCurriculum
import com.example.data.model.Subject
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite

private enum class HubCategory(
    val subject: Subject,
    val titleBn: String,
    val subtitleBn: String,
    val icon: ImageVector
) {
    BANGLA(Subject.BANGLA, "বাংলা", "সাহিত্য, ব্যাকরণ ও নির্মিতি", Icons.Outlined.AutoStories),
    ENGLISH(Subject.ENGLISH, "English", "Grammar, Vocab & Passage", Icons.Outlined.Translate),
    GK(Subject.GK, "সাধারণ জ্ঞান", "বাংলাদেশ, আন্তর্জাতিক ও সাম্প্রতিক", Icons.Outlined.Public),
    MIXED(Subject.MIXED, "Mixed Practice", "সমন্বিত সকল বিষয়ের অনুশীলন", Icons.Outlined.Shuffle)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectHubScreen(
    questions: List<Question>,
    dailyProgress: Map<Int, DailyProgress>,
    seenQuestionIds: Set<String>,
    onStartPractice: (title: String, pool: List<Question>, subject: Subject, dayNumber: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var selectedCategory by remember { mutableStateOf(HubCategory.BANGLA) }

    val subjectPoolMap = remember(questions) {
        mapOf(
            Subject.BANGLA to questions.filter { it.subject.equals("BANGLA", ignoreCase = true) },
            Subject.ENGLISH to questions.filter { it.subject.equals("ENGLISH", ignoreCase = true) },
            Subject.GK to questions.filter { it.subject.equals("GK", ignoreCase = true) },
            Subject.MIXED to questions
        )
    }

    val activePool = subjectPoolMap[selectedCategory.subject].orEmpty()
    val completedDays = remember(dailyProgress) {
        dailyProgress.values.count { it.isStreakDayCleared }
    }
    val seenInActive = remember(activePool, seenQuestionIds) {
        activePool.count { it.id in seenQuestionIds }
    }

    val chapters = remember(selectedCategory, activePool, dailyProgress) {
        StudyCurriculum.routine22Days.mapNotNull { plan ->
            val rawTopic = when (selectedCategory) {
                HubCategory.BANGLA -> plan.banglaTopic
                HubCategory.ENGLISH -> plan.englishTopic
                HubCategory.GK -> plan.gkTopic
                HubCategory.MIXED -> "দিন ${plan.dayNumber}: বাংলা + English + সাধারণ জ্ঞান"
            }
            val subtopics = when (selectedCategory) {
                HubCategory.MIXED -> listOf(plan.banglaTopic, plan.englishTopic, plan.gkTopic)
                else -> StudyCurriculum.splitTopicString(rawTopic)
            }
            val matchingQuestions = activePool.filter { q ->
                q.dayNumber.toInt() == plan.dayNumber ||
                    subtopics.any { st ->
                        st.length >= 3 && (
                            q.topic.contains(st, ignoreCase = true) ||
                                q.displayTags().any { tag -> tag.contains(st, ignoreCase = true) }
                            )
                    }
            }
            val dayDonePct = dailyProgress[plan.dayNumber]?.completionPercent ?: 0
            ChapterRowData(
                dayNumber = plan.dayNumber,
                title = rawTopic,
                subtopics = subtopics,
                questions = matchingQuestions,
                dayCompletionPct = dayDonePct,
                isMilestone = plan.isMilestone
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("subject_hub_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "বিষয়ভিত্তিক প্রস্তুতি হাব",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "বাংলা • English • সাধারণ জ্ঞান • Mixed Practice",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "category_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(HubCategory.BANGLA, HubCategory.ENGLISH).forEach { cat ->
                            SubjectCategoryCard(
                                category = cat,
                                count = subjectPoolMap[cat.subject]?.size ?: 0,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(HubCategory.GK, HubCategory.MIXED).forEach { cat ->
                            SubjectCategoryCard(
                                category = cat,
                                count = subjectPoolMap[cat.subject]?.size ?: 0,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "selected_hero") {
                LuxuryHeroCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedCategory.titleBn,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CleanWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = selectedCategory.subtitleBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold.copy(alpha = 0.9f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ChampagneGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "${activePool.size} প্রশ্ন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        val seenPct = if (activePool.isNotEmpty()) {
                            (seenInActive.toFloat() / activePool.size).coerceIn(0f, 1f)
                        } else 0f
                        Text(
                            text = "দেখা হয়েছে: $seenInActive / ${activePool.size} • সম্পন্ন দিন: $completedDays / ২২",
                            style = MaterialTheme.typography.labelSmall,
                            color = CleanWhite.copy(alpha = 0.85f)
                        )
                        LinearProgressIndicator(
                            progress = { seenPct },
                            color = ChampagneGold,
                            trackColor = CleanWhite.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        if (activePool.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onStartPractice(
                                        "${selectedCategory.titleBn} প্র্যাকটিস",
                                        activePool.shuffled().take(30),
                                        selectedCategory.subject,
                                        0
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = Color(0xFF0D1B35)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("subject_hub_start_all_btn")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${selectedCategory.titleBn} অনুশীলন শুরু করুন (সর্বোচ্চ ৩০টি)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (activePool.isEmpty()) {
                item(key = "empty_subject") {
                    BengaliEmptyState(
                        icon = selectedCategory.icon,
                        title = "${selectedCategory.titleBn}-এ এখনো প্রশ্ন যুক্ত হয়নি",
                        subtitle = "ফোল্ডার ও ভল্ট থেকে প্রশ্নব্যাংক আপলোড করলে অধ্যায়ভিত্তিক অনুশীলন স্বয়ংক্রিয়ভাবে চালু হবে।"
                    )
                }
            }

            items(chapters, key = { "${selectedCategory.name}_${it.dayNumber}" }) { ch ->
                val seenChapter = ch.questions.count { it.id in seenQuestionIds }
                val progressRatio = when {
                    ch.questions.isNotEmpty() -> (seenChapter.toFloat() / ch.questions.size).coerceIn(0f, 1f)
                    else -> (ch.dayCompletionPct / 100f).coerceIn(0f, 1f)
                }
                val isDone = (ch.dayCompletionPct >= 100) || (ch.questions.isNotEmpty() && seenChapter == ch.questions.size)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (ch.isMilestone) BurgundyRoyal.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isDone) ChampagneGold.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.primaryContainer
                                    )
                            ) {
                                if (isDone) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = "সম্পন্ন", tint = ChampagneGold)
                                } else {
                                    Text(
                                        text = "${ch.dayNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "অধ্যায় / দিন ${ch.dayNumber}: ${ch.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "প্রশ্ন: ${ch.questions.size}টি • দেখা হয়েছে: $seenChapter টি • দিন সম্পন্ন: ${ch.dayCompletionPct}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (ch.subtopics.size > 1) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ch.subtopics.forEach { st ->
                                    val subPool = ch.questions.filter { q ->
                                        q.topic.trim().equals(st.trim(), ignoreCase = true) ||
                                            (q.topic.isBlank() && (
                                                q.displayTags().any { tag -> tag.trim().equals(st.trim(), ignoreCase = true) }
                                                ))
                                    }
                                    FilterChip(
                                        selected = false,
                                        enabled = subPool.isNotEmpty(),
                                        onClick = {
                                            onStartPractice(st, subPool, selectedCategory.subject, ch.dayNumber)
                                        },
                                        label = {
                                            Text(
                                                text = if (subPool.isNotEmpty()) "$st (${subPool.size})" else st,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progressRatio },
                            color = if (isDone) ChampagneGold else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Button(
                            onClick = {
                                onStartPractice(
                                    "দিন ${ch.dayNumber} • ${ch.title}",
                                    ch.questions,
                                    selectedCategory.subject,
                                    ch.dayNumber
                                )
                            },
                            enabled = ch.questions.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (ch.questions.isNotEmpty()) "অধ্যায় অনুশীলন (${ch.questions.size} প্রশ্ন)"
                                else "এই অধ্যায়ে এখনো প্রশ্ন নেই",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private data class ChapterRowData(
    val dayNumber: Int,
    val title: String,
    val subtopics: List<String>,
    val questions: List<Question>,
    val dayCompletionPct: Int,
    val isMilestone: Boolean
)

@Composable
private fun SubjectCategoryCard(
    category: HubCategory,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChampagneGold else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("subject_cat_${category.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = category.titleBn,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.titleBn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count প্রশ্ন",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
