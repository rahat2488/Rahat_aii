package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GrandTestSchedule
import com.example.data.local.computeCutMarkPredictions
import com.example.data.local.computeLevelAndBadges
import com.example.data.model.ExamHistory
import com.example.data.model.WeakTopic

@Composable
fun InsightsBadgesScreen(
    totalMcqSolved: Int,
    streakDays: Int,
    focusMinutesToday: Int,
    masteredVocab: Int,
    examHistory: List<ExamHistory>,
    weakTopics: List<WeakTopic>,
    onStartGrandTest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val bestPct = remember(examHistory) {
        examHistory.filter { it.maxScore > 0.0 }
            .maxOfOrNull { ((it.score / it.maxScore) * 100.0).toInt() } ?: 0
    }
    val (level, badges) = remember(totalMcqSolved, streakDays, examHistory.size, focusMinutesToday, bestPct, masteredVocab) {
        computeLevelAndBadges(totalMcqSolved, streakDays, examHistory.size, focusMinutesToday, bestPct, masteredVocab)
    }
    val predictions = remember(examHistory) { computeCutMarkPredictions(examHistory) }
    val grandStatus = remember { GrandTestSchedule.currentStatus() }

    val mistakeBySubject = remember(weakTopics) {
        val active = weakTopics.filter { !it.mastered }
        val total = active.size.coerceAtLeast(1)
        listOf(
            "বাংলা" to active.count { it.subject.equals("BANGLA", true) },
            "English" to active.count { it.subject.equals("ENGLISH", true) },
            "সাধারণ জ্ঞান" to active.count { it.subject.equals("GK", true) }
        ).map { (lbl, cnt) -> Triple(lbl, cnt, cnt.toFloat() / total) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("insights_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column {
                    Text("লেভেল, ব্যাজ ও কাট-মার্ক প্রেডিক্টর", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("ভুল বিশ্লেষণ ও বিশ্ববিদ্যালয়ভিত্তিক চান্স অনুমান", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Level & XP Hero
            item {
                val xpSpan = (level.nextLevelXp - level.levelStartXp).coerceAtLeast(1)
                val xpProgress = ((level.totalXp - level.levelStartXp).toFloat() / xpSpan).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0B2E74), Color(0xFF1E40AF), Color(0xFF0F766E))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Text("L${level.level}", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(level.titleBn, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("মোট XP: ${level.totalXp} • পরবর্তী লেভেলে ${level.nextLevelXp - level.totalXp} XP বাকি", color = Color(0xFFDBEAFE), style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(30.dp))
                        }
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            color = Color(0xFFFDE047),
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            // Weekly Grand Model Test Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(grandStatus.headlineBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(grandStatus.countdownBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onStartGrandTest,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.height(48.dp).testTag("grand_test_launch_btn")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("অংশ নিন")
                        }
                    }
                }
            }

            // Error Pattern Analytics
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Insights, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("ভুল প্রশ্নের ধরন (Error Pattern)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        mistakeBySubject.forEach { (label, cnt, frac) ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("$cnt টি ভুল", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { frac.coerceIn(0f, 1f) },
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }

            // University Cut-Mark Predictor
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.School, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("বিশ্ববিদ্যালয় কাট-মার্ক ও চান্স প্রেডিক্টর", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        predictions.forEach { pred ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pred.preset.nameBn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "টার্গেট কাট-মার্ক ~${pred.preset.cutMarkPctHint}% • ${pred.statusBn}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = if (pred.estimatedChancePct >= 65) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (examHistory.isEmpty()) "—" else "${pred.estimatedChancePct}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Achievement Badges Grid
            item {
                Text("অর্জনসমূহ (Badges)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    badges.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { badge ->
                                val tint = when {
                                    !badge.unlocked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    badge.tier == "GOLD" -> Color(0xFFD97706)
                                    badge.tier == "SILVER" -> Color(0xFF475569)
                                    else -> Color(0xFF9A3412)
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, if (badge.unlocked) tint.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Outlined.Verified, null, tint = tint, modifier = Modifier.size(20.dp))
                                            Text(badge.progressLabel, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
                                        }
                                        Text(badge.titleBn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(badge.subtitleBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
