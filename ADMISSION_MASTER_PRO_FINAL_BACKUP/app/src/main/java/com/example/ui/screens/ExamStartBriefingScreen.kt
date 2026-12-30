package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.exam.ExamMarkingScheme
import com.example.exam.ExamScoringEngine
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.MonoFontFamily

@Composable
fun ExamStartBriefingScreen(
    examTitle: String,
    subjectLabel: String,
    questionCount: Int,
    durationMinutes: Int,
    scheme: ExamMarkingScheme,
    onStartExam: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val totalMarks = scheme.totalMaxScore(questionCount)
    val posStr = ExamScoringEngine.formatMark(scheme.safePositive)
    val negStr = ExamScoringEngine.formatMark(scheme.safeNegative)
    val totalStr = ExamScoringEngine.formatMark(totalMarks)
    val friendlySubject = when (subjectLabel.uppercase()) {
        "BANGLA" -> "বাংলা"
        "ENGLISH" -> "ইংরেজি (English)"
        "GK" -> "সাধারণ জ্ঞান (GK)"
        "UNIT_B" -> "বি ইউনিট (B Unit)"
        "UNIT_D" -> "ডি ইউনিট (D Unit)"
        else -> if (subjectLabel.isBlank() || subjectLabel.equals("MIXED", ignoreCase = true)) {
            "সমন্বিত (বাংলা, ইংরেজি ও সাধারণ জ্ঞান)"
        } else {
            subjectLabel
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("exam_briefing_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "পরীক্ষা শুরুর নির্দেশিকা",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "শুরু করার আগে নিয়ম ও নম্বর বণ্টন দেখে নিন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                LuxuryHeroCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Surface(
                            color = ChampagneGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, ChampagneGold)
                        ) {
                            Text(
                                text = "ADMISSION MASTER PRO • OMR EXAM",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = examTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = CleanWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "বিষয় / বিভাগ: $friendlySubject",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanWhite.copy(alpha = 0.88f)
                        )
                    }
                }

                // Core Exam Facts Grid
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BriefingMetricCard(
                        label = "মোট প্রশ্ন",
                        value = "$questionCount",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    BriefingMetricCard(
                        label = "মোট নম্বর",
                        value = totalStr,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                    BriefingMetricCard(
                        label = "সময়",
                        value = "$durationMinutes মি.",
                        accent = BurgundyRoyal,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Mandatory Marking Scheme Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "নম্বর গণনার নিয়ম",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MarkRuleChip(
                                icon = Icons.Outlined.CheckCircle,
                                label = "সঠিক",
                                value = "+$posStr",
                                color = Color(0xFF16A34A),
                                modifier = Modifier.weight(1f)
                            )
                            MarkRuleChip(
                                icon = Icons.Outlined.RemoveCircleOutline,
                                label = "ভুল",
                                value = "−$negStr",
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            MarkRuleChip(
                                icon = Icons.Outlined.HelpOutline,
                                label = "দাগাননি",
                                value = "0",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Rules Checklist Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Rule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "পরীক্ষার নিয়মাবলি",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val rules = listOf(
                            "প্রতিটি প্রশ্নের ৪টি অপশন (A, B, C, D) থেকে একটিমাত্র OMR বৃত্ত নির্বাচন করা যাবে।",
                            "Submit করার আগে অন্য অপশনে ট্যাপ করে আগের উত্তর পরিবর্তন করতে পারবেন।",
                            "সন্দেহজনক প্রশ্ন ‘রিভিউ’ চিহ্ন দিয়ে রাখুন এবং গ্রিড থেকে সহজে ফিরে আসুন।",
                            "আপনার প্রতিটি উত্তর স্বয়ংক্রিয়ভাবে ডিভাইসে ও ক্লাউডে সংরক্ষিত হবে।",
                            "নির্ধারিত সময় শেষ হলে পরীক্ষা স্বয়ংক্রিয়ভাবে জমা (Auto Submit) হবে।",
                            "একবার Submit হলে উত্তর আর পরিবর্তন করা যাবে না এবং ডুপ্লিকেট ফলাফল তৈরি হবে না।"
                        )
                        rules.forEachIndexed { idx, line ->
                            Text(
                                text = "${idx + 1}. $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom Start Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onStartExam,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurgundyRoyal,
                        contentColor = CleanWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                        .testTag("exam_briefing_start_btn")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "পরীক্ষা শুরু করুন ($durationMinutes মিনিট)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BriefingMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MarkRuleChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
