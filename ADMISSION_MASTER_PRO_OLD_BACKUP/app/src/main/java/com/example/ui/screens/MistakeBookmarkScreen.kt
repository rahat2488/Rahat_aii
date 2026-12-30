package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.example.util.QuestionSheetPdfExporter
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.model.QuestionNote
import com.example.data.model.Subject
import com.example.data.model.WeakTopic
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.RichQuestionText

@Composable
fun MistakeBookmarkScreen(
    questions: List<Question>,
    weakTopics: List<WeakTopic>,
    notesMap: Map<String, QuestionNote>,
    onRetestQuestions: (title: String, pool: List<Question>) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onAskAiExplain: (Question) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Mistakes, 1 = Bookmarks
    var selectedSubject by remember { mutableStateOf("ALL") }
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val questionById = remember(questions) { questions.associateBy { it.id } }

    val mistakeQuestions = remember(weakTopics, questionById) {
        weakTopics.filter { !it.mastered }
            .sortedByDescending { it.mistakeCount }
            .mapNotNull { wt ->
                questionById[wt.questionId]?.let { q -> q to wt }
            }
    }

    val bookmarkedQuestions = remember(notesMap, questionById) {
        notesMap.values
            .filter { it.bookmarked || it.note.isNotBlank() }
            .mapNotNull { n ->
                questionById[n.questionId]?.let { q -> q to n }
            }
    }

    val filteredMistakes = remember(mistakeQuestions, selectedSubject, query) {
        val qLower = query.trim().lowercase()
        mistakeQuestions.filter { (q, _) ->
            (selectedSubject == "ALL" || q.subject.equals(selectedSubject, true)) &&
                (qLower.isBlank() || q.text.lowercase().contains(qLower) || q.topic.lowercase().contains(qLower))
        }
    }

    val filteredBookmarks = remember(bookmarkedQuestions, selectedSubject, query) {
        val qLower = query.trim().lowercase()
        bookmarkedQuestions.filter { (q, n) ->
            (selectedSubject == "ALL" || q.subject.equals(selectedSubject, true)) &&
                (qLower.isBlank() || q.text.lowercase().contains(qLower) || n.note.lowercase().contains(qLower))
        }
    }

    val currentPool = if (tabIndex == 0) filteredMistakes.map { it.first } else filteredBookmarks.map { it.first }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("mistake_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "মিস্টেক নোটবুক ও বুকমার্ক",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ভুল ${mistakeQuestions.size}টি • বুকমার্ক ${bookmarkedQuestions.size}টি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (currentPool.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val title = if (tabIndex == 0) "মিস্টেক নোটবুক প্রশ্নপত্র" else "বুকমার্ক প্রশ্নপত্র"
                                QuestionSheetPdfExporter.exportAndSharePdf(context, title, currentPool)
                                    .onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "PDF তৈরি হয়নি", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            modifier = Modifier.testTag("mistake_export_pdf_btn")
                        ) {
                            Icon(
                                Icons.Outlined.PictureAsPdf,
                                contentDescription = "PDF প্রশ্নপত্র শেয়ার করুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = {
                                val title = if (tabIndex == 0) "মিস্টেক নোটবুক রি-টেস্ট" else "বুকমার্ক রি-টেস্ট"
                                onRetestQuestions(title, currentPool)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mistake_retest_btn")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("রি-টেস্ট", maxLines = 1)
                        }
                    }
                }
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("ভুল প্রশ্ন (${mistakeQuestions.size})") },
                        modifier = Modifier.testTag("tab_mistakes")
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("বুকমার্ক (${bookmarkedQuestions.size})") },
                        modifier = Modifier.testTag("tab_bookmarks")
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "filter_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("প্রশ্ন, টপিক বা নোট খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "ALL" to "সব বিষয়",
                            "BANGLA" to "বাংলা",
                            "ENGLISH" to "English",
                            "GK" to "সাধারণ জ্ঞান"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = selectedSubject == key,
                                onClick = { selectedSubject = key },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            if (tabIndex == 0) {
                if (filteredMistakes.isEmpty()) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.ErrorOutline,
                            title = "এখানে কোনো ভুল প্রশ্ন নেই",
                            subtitle = "মডেল টেস্ট বা প্র্যাকটিসে ভুল হওয়া প্রশ্নগুলো স্বয়ংক্রিয়ভাবে বিষয়ভিত্তিক এই নোটবুকে জমা হবে।"
                        )
                    }
                } else {
                    items(filteredMistakes, key = { it.first.id }) { (q, wt) ->
                        val note = notesMap[q.id]
                        NotebookQuestionCard(
                            question = q,
                            badgeText = "${Subject.fromRaw(q.subject).labelBn} • ভুল ${wt.mistakeCount} বার",
                            personalNote = note?.note.orEmpty(),
                            isBookmarked = note?.bookmarked == true,
                            onToggleBookmark = { onToggleBookmark(q.id) },
                            onPracticeSingle = { onRetestQuestions("একক প্রশ্ন রি-টেস্ট", listOf(q)) },
                            onAskAiExplain = { onAskAiExplain(q) }
                        )
                    }
                }
            } else {
                if (filteredBookmarks.isEmpty()) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Bookmark,
                            title = "কোনো বুকমার্ক করা প্রশ্ন নেই",
                            subtitle = "যেকোনো পরীক্ষার সময় কঠিন প্রশ্নগুলোতে বুকমার্ক বা নোট যুক্ত করলে এখানে সংরক্ষিত থাকবে।"
                        )
                    }
                } else {
                    items(filteredBookmarks, key = { it.first.id }) { (q, note) ->
                        NotebookQuestionCard(
                            question = q,
                            badgeText = Subject.fromRaw(q.subject).labelBn,
                            personalNote = note.note,
                            isBookmarked = note.bookmarked,
                            onToggleBookmark = { onToggleBookmark(q.id) },
                            onPracticeSingle = { onRetestQuestions("বুকমার্ক রি-টেস্ট", listOf(q)) },
                            onAskAiExplain = { onAskAiExplain(q) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun NotebookQuestionCard(
    question: Question,
    badgeText: String,
    personalNote: String,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onPracticeSingle: () -> Unit,
    onAskAiExplain: () -> Unit
) {
    val opts = question.options()
    val correctText = opts.getOrElse(question.safeCorrectIndex()) { "" }

    Surface(
        shape = RoundedCornerShape(16.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.Add,
                        contentDescription = if (isBookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RichQuestionText(
                text = question.extractedParts().stem,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (correctText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "সঠিক উত্তর: $correctText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (personalNote.isNotBlank()) {
                Text(
                    text = "নোট: $personalNote",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onAskAiExplain,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI ব্যাখ্যা", maxLines = 1)
                }
                Button(
                    onClick = onPracticeSingle,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(0.dp))
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("প্র্যাকটিস", maxLines = 1)
                }
            }
        }
    }
}
