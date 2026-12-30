package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite

private enum class AssistantMode(val key: String, val labelBn: String, val hintBn: String) {
    DIFFICULT("DIFFICULT", "কঠিন প্রশ্ন", "কঠিন MCQ বা ধারণাটি এখানে লিখুন..."),
    GRAMMAR("GRAMMAR", "ব্যাকরণ", "বাংলা বা English grammar-এর নিয়ম/বাক্য লিখুন..."),
    PASSAGE("PASSAGE", "প্যাসেজ বিশ্লেষণ", "ইংরেজি প্যাসেজটি পেস্ট করুন..."),
    VOCAB("VOCAB", "ভোকাবুলারি", "যেকোনো শব্দ, phrase বা idiom লিখুন..."),
    EXPLAIN("EXPLAIN", "উত্তর ব্যাখ্যা", "প্রশ্ন ও অপশনসহ লিখুন কেন উত্তরটি সঠিক জানতে চান..."),
    AI_MCQ("AI_MCQ", "AI অনুশীলন প্রশ্ন", "কোন টপিকে অনুশীলন প্রশ্ন চান লিখুন (যেমন: Right Form of Verbs)..."),
    SUGGESTION("SUGGESTION", "স্টাডি সাজেশন", "ঐচ্ছিক প্রশ্ন লিখুন — না লিখলেও আপনার আসল স্কোর বিশ্লেষণ করবে!")
}

@Composable
fun AiStudyAssistantScreen(
    isLoading: Boolean,
    answerText: String?,
    errorMessage: String?,
    generatedMcqs: List<Question>,
    onAsk: (mode: String, input: String) -> Unit,
    onGenerateMcqs: (subject: Subject, topic: String, count: Int) -> Unit,
    onPracticeGeneratedMcqs: (title: String, pool: List<Question>) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var selectedMode by remember { mutableStateOf(AssistantMode.DIFFICULT) }
    var inputText by remember { mutableStateOf("") }
    var mcqSubject by remember { mutableStateOf(Subject.ENGLISH) }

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
                    modifier = Modifier.testTag("ai_assistant_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI স্টাডি অ্যাসিস্ট্যান্ট",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "৩-মডেল ফলব্যাক • প্রশ্ন, ব্যাকরণ, প্যাসেজ ও সাজেশন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (answerText != null || generatedMcqs.isNotEmpty() || errorMessage != null) {
                    IconButton(onClick = onClear, modifier = Modifier.testTag("ai_assistant_clear_btn")) {
                        Icon(Icons.Outlined.Clear, contentDescription = "মুছে ফেলুন")
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hero") {
                LuxuryHeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "স্মার্ট ভর্তি সহায়ক (বাংলা)",
                                style = MaterialTheme.typography.titleSmall,
                                color = CleanWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "কখনো কাল্পনিক বিগত বছরের প্রশ্ন তৈরি করে না — AI প্রশ্ন সবসময় আলাদাভাবে চিহ্নিত থাকে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = CleanWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item(key = "mode_chips") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AssistantMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.labelBn, maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("ai_mode_${mode.key.lowercase()}")
                        )
                    }
                }
            }

            if (selectedMode == AssistantMode.AI_MCQ) {
                item(key = "ai_mcq_warning") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BurgundyRoyal.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = BurgundyRoyal, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "সতর্কতা: এগুলো AI অনুশীলন প্রশ্ন — অফিশিয়াল বিশ্ববিদ্যালয় প্রশ্ন নয়।",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Subject.BANGLA, Subject.ENGLISH, Subject.GK).forEach { subj ->
                                FilterChip(
                                    selected = mcqSubject == subj,
                                    onClick = { mcqSubject = subj },
                                    label = { Text(subj.labelBn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "input_area") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(selectedMode.hintBn) },
                        minLines = if (selectedMode == AssistantMode.PASSAGE) 4 else 2,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_assistant_input")
                    )
                    Button(
                        onClick = {
                            if (selectedMode == AssistantMode.AI_MCQ) {
                                onGenerateMcqs(mcqSubject, inputText, 5)
                            } else {
                                onAsk(selectedMode.key, inputText)
                            }
                        },
                        enabled = !isLoading && (selectedMode == AssistantMode.SUGGESTION || inputText.isNotBlank()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_assistant_send_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("AI উত্তর তৈরি করছে...")
                        } else {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (selectedMode == AssistantMode.AI_MCQ) "৫টি AI অনুশীলন প্রশ্ন তৈরি করুন"
                                else if (selectedMode == AssistantMode.SUGGESTION) "আমার ডেটা দেখে সাজেশন দাও"
                                else "AI-এর কাছে জিজ্ঞাসা করুন"
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item(key = "error_box") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = {
                                    if (selectedMode == AssistantMode.AI_MCQ) onGenerateMcqs(mcqSubject, inputText, 5)
                                    else onAsk(selectedMode.key, inputText)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                        }
                    }
                }
            }

            if (!answerText.isNullOrBlank()) {
                item(key = "answer_box") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "AI অ্যাসিস্ট্যান্টের উত্তর",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = answerText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (generatedMcqs.isNotEmpty()) {
                item(key = "mcq_action_bar") {
                    Button(
                        onClick = {
                            onPracticeGeneratedMcqs("AI অনুশীলন • ${inputText.ifBlank { mcqSubject.labelBn }}", generatedMcqs)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("practice_ai_mcqs_btn")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("এই ${generatedMcqs.size}টি AI প্রশ্ন প্র্যাকটিস করুন")
                    }
                }
                items(generatedMcqs, key = { it.id }) { q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "AI অনুশীলন প্রশ্ন — অফিশিয়াল বিশ্ববিদ্যালয় প্রশ্ন নয়",
                                style = MaterialTheme.typography.labelSmall,
                                color = BurgundyRoyal,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = q.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            val opts = q.options()
                            val correct = opts.getOrElse(q.safeCorrectIndex()) { "" }
                            Text(
                                text = "সঠিক উত্তর: $correct",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
