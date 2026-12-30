package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderMode
import com.example.data.model.QuestionMarkup
import com.example.data.model.QuestionNote
import com.example.data.model.SessionMode
import com.example.ui.components.PassageCard
import com.example.ui.components.RichQuestionText
import com.example.ui.components.SubjectSectionHeader
import com.example.ui.components.computeSectionedPaperLayout
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.LiveSessionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScrollableOmrPaperView(
    session: LiveSessionState,
    notesMap: Map<String, QuestionNote>,
    remainingSec: Long,
    timerText: String,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onSaveNote: (String, Boolean, String) -> Unit,
    onRequestSubmit: () -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showJumpGrid by remember { mutableStateOf(false) }
    var noteQuestionId by remember { mutableStateOf<String?>(null) }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val correctGreen = if (isDarkTheme) EmeraldBright else EmeraldDeep
    val wrongRed = MaterialTheme.colorScheme.error
    val isExamMode = session.mode == SessionMode.EXAM
    val labels = listOf("A", "B", "C", "D")
    val totalMarks = session.questions.size * session.positiveMark
    val marksText = if (totalMarks % 1.0 == 0.0) "${totalMarks.toInt()}" else "%.1f".format(totalMarks)

    val layout = remember(session.questions, session.orderMode) {
        computeSectionedPaperLayout(
            questions = session.questions,
            preserveExplicitSectionNum = session.orderMode == OrderMode.ORIGINAL
        )
    }
    // LazyColumn starts with 1 banner item, then each entry item (headers live inside first entry of section).
    val entryIndexByGlobalIndex = remember(layout) {
        layout.entries.mapIndexed { listIdx, entry -> entry.globalIndex to (listIdx + 1) }.toMap()
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header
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
                    IconButton(onClick = onClose, modifier = Modifier.testTag("exam_close_btn")) {
                        Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন (সেশন সেভ থাকবে)")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${session.mode.labelBn} • মোট মার্ক: $marksText • উত্তর: ${session.answers.size}/${session.questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isExamMode) {
                        Surface(
                            color = if (remainingSec < 60) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = timerText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showJumpGrid = true },
                        modifier = Modifier.testTag("exam_grid_btn")
                    ) {
                        Icon(Icons.Outlined.GridView, contentDescription = "OMR গ্রিড")
                    }
                }
            }

            // Full Scrollable Question Paper with Subject Sections, Passages & Underlines
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("scrollable_omr_paper_list")
            ) {
                item(key = "paper_banner") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isExamMode) {
                                    "নিচে স্ক্রল করে সবগুলো প্রশ্নের উত্তর একসাথে দিন। প্রতিটি প্রশ্নের ডানপাশের OMR বৃত্তে ট্যাপ করলেই উত্তর স্থায়ীভাবে লক হয়ে যাবে।"
                                } else {
                                    "নিচে স্ক্রল করে সবগুলো প্রশ্ন প্র্যাকটিস করুন। যেকোনো অপশন বা OMR বৃত্তে ট্যাপ করলে সাথে সাথে সঠিক উত্তর ও ব্যাখ্যা দেখাবে।"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }

                        // Quick subject section jump pills when exam contains multiple subjects
                        if (layout.hasMultipleSections) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                layout.sections.forEach { sec ->
                                    val targetItem = entryIndexByGlobalIndex[sec.firstQuestionIndex] ?: 1
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                scope.launch { listState.animateScrollToItem(targetItem) }
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "${sec.titleBn}: ১-${sec.count}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = layout.entries,
                    key = { idx, entry -> "${idx}_${entry.question.id}" }
                ) { _, entry ->
                    val qIndex = entry.globalIndex
                    val currentQ = entry.question
                    val chosen = session.answers[qIndex]
                    val isLocked = chosen != null
                    val isFlagged = qIndex in session.flagged
                    val qNote = notesMap[currentQ.id]
                    val isBookmarked = qNote?.bookmarked ?: false
                    val showPracticeFeedback = !isExamMode && chosen != null
                    val visibleExplanation = remember(currentQ.explanation) {
                        QuestionMarkup.cleanExplanation(currentQ.explanation)
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Section divider header whenever a new subject section starts
                        if (entry.isFirstInSection && (layout.hasMultipleSections || entry.sectionTitleBn != "সমন্বিত")) {
                            SubjectSectionHeader(
                                sectionTitleBn = entry.sectionTitleBn,
                                count = entry.sectionCount,
                                sectionNumber = entry.sectionIndex + 1,
                                totalSections = layout.sections.size
                            )
                        }

                        // Reading Passage / উদ্দীপক block BEFORE the question when passagePosition != "after"
                        if (entry.passage.isNotBlank() && entry.passagePosition != "after") {
                            PassageCard(
                                passageTitle = entry.passageTitle,
                                passage = entry.passage,
                                initiallyExpanded = entry.isFirstOfPassage,
                                compactLabel = if (entry.isFirstOfPassage) null else "একই প্যাসেজ / উদ্দীপক দেখুন"
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                width = if (isExamMode && isLocked) 1.5.dp else 1.dp,
                                color = if (isExamMode && isLocked) MaterialTheme.colorScheme.outline
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paper_question_card_$qIndex")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Card header: Per-subject reset number (1..N) + Flag / Bookmark / Note
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            val numBadge = if (layout.hasMultipleSections) {
                                                "${entry.sectionTitleBn} ${entry.numberInSection}/${entry.sectionCount}"
                                            } else {
                                                "প্রশ্ন ${entry.numberInSection}/${entry.sectionCount}"
                                            }
                                            Text(
                                                text = numBadge,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (isExamMode && isLocked) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Lock,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "লক (${labels.getOrElse(chosen) { "" }})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onToggleFlag(qIndex) }) {
                                            Icon(
                                                imageVector = if (isFlagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                                                contentDescription = "ফ্ল্যাগ করুন",
                                                tint = if (isFlagged) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(onClick = { onSaveNote(currentQ.id, !isBookmarked, qNote?.note.orEmpty()) }) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "বুকমার্ক করুন",
                                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(onClick = { noteQuestionId = currentQ.id }) {
                                            Icon(
                                                Icons.Outlined.EditNote,
                                                contentDescription = "নোট লিখুন",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                // Question Stem (with real underlines, bold, italic)
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    RichQuestionText(
                                        text = entry.stem,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        underlineColor = MaterialTheme.colorScheme.primary
                                    )
                                    val meta = listOf(entry.sectionTitleBn, currentQ.topic, currentQ.source)
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                        .joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    // Reading Passage / উদ্দীপক placed AFTER stem when passagePosition == "after"
                                    if (entry.passage.isNotBlank() && entry.passagePosition == "after") {
                                        Spacer(Modifier.height(10.dp))
                                        PassageCard(
                                            passageTitle = entry.passageTitle,
                                            passage = entry.passage,
                                            initiallyExpanded = entry.isFirstOfPassage,
                                            compactLabel = if (entry.isFirstOfPassage) null else "একই প্যাসেজ / উদ্দীপক দেখুন"
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Options + Right-side OMR column
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Text(
                                        text = "অপশনসমূহ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .width(70.dp)
                                            .padding(vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "OMR",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                currentQ.options().forEachIndexed { optIdx, optText ->
                                    val isSelected = chosen == optIdx
                                    val isCorrect = optIdx == currentQ.safeCorrectIndex()
                                    val isWrongPick = showPracticeFeedback && isSelected && !isCorrect
                                    val isCorrectReveal = showPracticeFeedback && isCorrect

                                    val rowBgColor = when {
                                        isCorrectReveal -> correctGreen.copy(alpha = 0.13f)
                                        isWrongPick -> wrongRed.copy(alpha = 0.13f)
                                        isExamMode && isSelected -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    }
                                    val bubbleFill = when {
                                        isCorrectReveal -> correctGreen
                                        isWrongPick -> wrongRed
                                        isExamMode && isSelected -> MaterialTheme.colorScheme.onSurface
                                        else -> Color.Transparent
                                    }
                                    val bubbleBorder = when {
                                        isCorrectReveal -> correctGreen
                                        isWrongPick -> wrongRed
                                        isExamMode && isSelected -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                    val bubbleLetterColor = when {
                                        isCorrectReveal -> if (isDarkTheme) Color(0xFF00261E) else Color.White
                                        isWrongPick -> MaterialTheme.colorScheme.onError
                                        isExamMode && isSelected -> MaterialTheme.colorScheme.surface
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val dimOtherLocked = isExamMode && isLocked && !isSelected

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .heightIn(min = 52.dp)
                                            .background(rowBgColor)
                                            .clickable {
                                                if (!isLocked) {
                                                    onSelectAnswer(qIndex, optIdx)
                                                } else if (isExamMode && !isSelected) {
                                                    onNotify("পরীক্ষা মোডে উত্তর একবার লক হলে আর পরিবর্তন করা যাবে না।")
                                                }
                                            }
                                            .testTag("paper_q${qIndex}_opt${optIdx}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .alpha(if (dimOtherLocked) 0.55f else 1f)
                                        ) {
                                            Text(
                                                text = "${labels.getOrElse(optIdx) { "?" }}.",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    isCorrectReveal -> correctGreen
                                                    isWrongPick -> wrongRed
                                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            RichQuestionText(
                                                text = optText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = when {
                                                    isCorrectReveal -> correctGreen
                                                    isWrongPick -> wrongRed
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isCorrectReveal) {
                                                Icon(
                                                    Icons.Filled.CheckCircle,
                                                    contentDescription = "সঠিক",
                                                    tint = correctGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else if (isWrongPick) {
                                                Icon(
                                                    Icons.Filled.Cancel,
                                                    contentDescription = "ভুল",
                                                    tint = wrongRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )

                                        // Right-side OMR Bubble
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(70.dp)
                                                .fillMaxHeight()
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(bubbleFill)
                                                    .border(2.dp, bubbleBorder, CircleShape)
                                            ) {
                                                Text(
                                                    text = labels.getOrElse(optIdx) { "?" },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = bubbleLetterColor
                                                )
                                            }
                                        }
                                    }
                                    if (optIdx < 3) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                    }
                                }

                                // Instant explanation in Practice mode
                                if (showPracticeFeedback && visibleExplanation.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "ব্যাখ্যা:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            RichQuestionText(
                                                text = visibleExplanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Always-visible Bottom Submit Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "দাগানো হয়েছে: ${session.answers.size}/${session.questions.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "বাকি: ${session.questions.size - session.answers.size} টি প্রশ্ন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onRequestSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = correctGreen,
                            contentColor = if (isDarkTheme) Color(0xFF00261E) else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("exam_submit_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সাবমিট", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Section-grouped OMR Jump Grid Dialog (numbers reset 1..N per subject!)
    if (showJumpGrid) {
        AlertDialog(
            onDismissRequest = { showJumpGrid = false },
            title = { Text("OMR প্রশ্ন নেভিগেটর") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    layout.sections.forEach { sec ->
                        val secEntries = layout.entries.filter { it.sectionIndex == sec.sectionIndex }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (layout.hasMultipleSections) {
                                Text(
                                    text = "${sec.titleBn} (${sec.count}টি)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                secEntries.forEach { entry ->
                                    val idx = entry.globalIndex
                                    val answered = session.answers.containsKey(idx)
                                    val flagged = idx in session.flagged
                                    val targetItem = entryIndexByGlobalIndex[idx] ?: 1
                                    Surface(
                                        color = when {
                                            answered -> MaterialTheme.colorScheme.primary
                                            flagged -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                showJumpGrid = false
                                                scope.launch {
                                                    listState.animateScrollToItem(targetItem)
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${entry.numberInSection}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                                color = if (answered) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showJumpGrid = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Quick Note Dialog
    val activeNoteQid = noteQuestionId
    if (activeNoteQid != null) {
        val existing = notesMap[activeNoteQid]
        var text by remember(activeNoteQid) { mutableStateOf(existing?.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { noteQuestionId = null },
            title = { Text("প্রশ্নের নোট লিখুন") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("নিজের নোট বা মনে রাখার কৌশল") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNote(activeNoteQid, existing?.bookmarked ?: true, text)
                    noteQuestionId = null
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { noteQuestionId = null }) { Text("বাতিল") }
            }
        )
    }
}
