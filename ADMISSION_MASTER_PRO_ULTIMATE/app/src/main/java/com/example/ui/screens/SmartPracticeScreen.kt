package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionBankClassifier
import com.example.data.local.UniversityGroup
import com.example.data.model.Question
import com.example.data.model.QuestionNote
import com.example.data.model.Subject
import com.example.data.model.VaultFile
import com.example.data.model.WeakTopic
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite

private data class SmartModeItem(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val icon: ImageVector,
    val pool: List<Question>
)

@Composable
fun SmartPracticeScreen(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    weakTopics: List<WeakTopic>,
    notesMap: Map<String, QuestionNote>,
    seenQuestionIds: Set<String>,
    onStartPractice: (title: String, pool: List<Question>, subject: Subject, dayNumber: Int) -> Unit,
    onResetSeenHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val vaultMap = remember(vaultFiles) { vaultFiles.associateBy { it.id } }
    var sessionSize by remember { mutableIntStateOf(20) }
    var selectedTopic by remember { mutableStateOf<String?>(null) }
    var selectedChapterDay by remember { mutableStateOf<Int?>(null) }
    var selectedUniv by remember { mutableStateOf<UniversityGroup?>(null) }

    val availableTopics = remember(questions) {
        questions.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val availableDays = remember(questions) {
        questions.map { it.dayNumber.toInt() }.filter { it in 1..22 }.distinct().sorted()
    }

    val questionById = remember(questions) { questions.associateBy { it.id } }
    val unseenPool = remember(questions, seenQuestionIds) {
        questions.filter { it.id !in seenQuestionIds }.shuffled()
    }
    val importantPool = remember(questions) {
        questions.filter { QuestionBankClassifier.isImportantQuestion(it) }.shuffled()
    }
    val incorrectPool = remember(weakTopics, questionById) {
        weakTopics.filter { !it.mastered }.mapNotNull { questionById[it.questionId] }.distinctBy { it.id }
    }
    val bookmarkedPool = remember(notesMap, questionById) {
        notesMap.values.filter { it.bookmarked }.mapNotNull { questionById[it.questionId] }.distinctBy { it.id }
    }
    val topicPool = remember(questions, selectedTopic) {
        val t = selectedTopic
        if (t == null) questions.filter { it.topic.isNotBlank() }
        else questions.filter { it.topic.equals(t, ignoreCase = true) }
    }
    val chapterPool = remember(questions, selectedChapterDay) {
        val d = selectedChapterDay
        if (d == null) questions.filter { it.dayNumber in 1..22 }
        else questions.filter { it.dayNumber.toInt() == d }
    }
    val univPool = remember(questions, vaultMap, selectedUniv) {
        val u = selectedUniv
        if (u == null) questions.filter { QuestionBankClassifier.detectUniversity(it, vaultMap) != null }
        else questions.filter { QuestionBankClassifier.detectUniversity(it, vaultMap) == u }
    }

    val modes = listOf(
        SmartModeItem("random", "র‍্যান্ডম প্র্যাকটিস", "সম্পূর্ণ প্রশ্নব্যাংক থেকে এলোমেলো অনুশীলন", Icons.Outlined.Shuffle, questions.shuffled()),
        SmartModeItem("unseen", "অদেখা প্রশ্ন (Unseen)", "পুনরাবৃত্তি এড়াতে নতুন ও না-দেখা প্রশ্ন", Icons.Outlined.VisibilityOff, unseenPool),
        SmartModeItem("incorrect", "ভুল প্রশ্ন (Incorrect)", "পূর্বে ভুল করা প্রশ্নগুলোর দ্রুত রিভিশন", Icons.Outlined.ErrorOutline, incorrectPool),
        SmartModeItem("bookmarked", "বুকমার্ক প্রশ্ন", "আপনার সংরক্ষিত গুরুত্বপূর্ণ প্রশ্নসমূহ", Icons.Outlined.Bookmark, bookmarkedPool),
        SmartModeItem("important", "গুরুত্বপূর্ণ প্রশ্ন", "হাই-ইল্ড ও কঠিন মানের প্রশ্নসমূহ", Icons.Outlined.Star, importantPool),
        SmartModeItem("topic", "টপিকভিত্তিক প্র্যাকটিস", selectedTopic ?: "যেকোনো টপিক বেছে অনুশীলন করুন", Icons.Outlined.Label, topicPool),
        SmartModeItem("chapter", "অধ্যায়ভিত্তিক প্র্যাকটিস", selectedChapterDay?.let { "দিন / অধ্যায় $it" } ?: "রুটিনের যেকোনো অধ্যায় বেছে নিন", Icons.Outlined.AutoStories, chapterPool),
        SmartModeItem("university", "বিশ্ববিদ্যালয় প্র্যাকটিস", selectedUniv?.labelBn ?: "DU/CU/RU/JU/GST ট্যাগযুক্ত প্রশ্ন", Icons.Outlined.AccountBalance, univPool)
    )

    val seenCount = remember(questions, seenQuestionIds) {
        questions.count { it.id in seenQuestionIds }
    }
    val seenRatio = if (questions.isNotEmpty()) (seenCount.toFloat() / questions.size).coerceIn(0f, 1f) else 0f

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
                    modifier = Modifier.testTag("smart_practice_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "স্মার্ট প্রশ্ন প্র্যাকটিস",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "৮টি মোড • পুনরাবৃত্তি রোধক ট্র্যাকার",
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
            item(key = "seen_tracker_hero") {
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
                                    text = "দেখা প্রশ্নের ইতিহাস",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CleanWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "দেখা: $seenCount • বাকি অদেখা: ${unseenPool.size} / মোট ${questions.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                            OutlinedButton(
                                onClick = onResetSeenHistory,
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("reset_seen_btn")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("রিসেট", color = ChampagneGold)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { seenRatio },
                            color = ChampagneGold,
                            trackColor = CleanWhite.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "প্রশ্ন সংখ্যা:",
                                style = MaterialTheme.typography.labelMedium,
                                color = CleanWhite.copy(alpha = 0.9f)
                            )
                            listOf(10, 20, 30, 50).forEach { sz ->
                                FilterChip(
                                    selected = sessionSize == sz,
                                    onClick = { sessionSize = sz },
                                    label = { Text("$sz") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (availableTopics.isNotEmpty() || availableDays.isNotEmpty()) {
                item(key = "quick_selectors") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (availableTopics.isNotEmpty()) {
                            Text("টপিক বাছাই (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = selectedTopic == null,
                                    onClick = { selectedTopic = null },
                                    label = { Text("সব টপিক") },
                                    modifier = Modifier.height(48.dp)
                                )
                                availableTopics.take(25).forEach { topic ->
                                    FilterChip(
                                        selected = selectedTopic == topic,
                                        onClick = { selectedTopic = topic },
                                        label = { Text(topic, maxLines = 1) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                        if (availableDays.isNotEmpty()) {
                            Text("অধ্যায় / দিন বাছাই (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = selectedChapterDay == null,
                                    onClick = { selectedChapterDay = null },
                                    label = { Text("সব দিন") },
                                    modifier = Modifier.height(48.dp)
                                )
                                availableDays.forEach { d ->
                                    FilterChip(
                                        selected = selectedChapterDay == d,
                                        onClick = { selectedChapterDay = d },
                                        label = { Text("দিন $d") },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                        Text("বিশ্ববিদ্যালয় বাছাই (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedUniv == null,
                                onClick = { selectedUniv = null },
                                label = { Text("সব") },
                                modifier = Modifier.height(48.dp)
                            )
                            UniversityGroup.entries.forEach { u ->
                                FilterChip(
                                    selected = selectedUniv == u,
                                    onClick = { selectedUniv = u },
                                    label = { Text(u.code) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(modes, key = { it.id }) { mode ->
                val count = mode.pool.size
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (mode.id == "unseen" && count > 0) ChampagneGold.copy(alpha = 0.6f)
                        else if (mode.id == "incorrect" && count > 0) BurgundyRoyal.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = count > 0) {
                            onStartPractice(
                                mode.titleBn,
                                mode.pool.take(sessionSize),
                                Subject.MIXED,
                                selectedChapterDay ?: 0
                            )
                        }
                        .testTag("smart_mode_${mode.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(mode.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleBn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = mode.subtitleBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "প্রস্তুত প্রশ্ন: $count টি",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                onStartPractice(
                                    mode.titleBn,
                                    mode.pool.take(sessionSize),
                                    Subject.MIXED,
                                    selectedChapterDay ?: 0
                                )
                            },
                            enabled = count > 0,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("শুরু")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
