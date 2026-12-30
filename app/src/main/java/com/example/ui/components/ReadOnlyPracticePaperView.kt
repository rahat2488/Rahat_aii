package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Question
import com.example.data.model.QuestionNote
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.LiveSessionState
import kotlinx.coroutines.launch

private val BN_OPTION_LETTERS = listOf("ক", "খ", "গ", "ঘ")
private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

private fun Int.toBengaliDigits(): String = toString().map { ch ->
    if (ch in '0'..'9') BN_DIGITS[ch - '0'] else ch
}.joinToString("")

private fun difficultyLabelBn(raw: String): Pair<String, Color> = when (raw.trim().uppercase()) {
    "EASY" -> "সহজ" to EmeraldDeep
    "HARD" -> "কঠিন" to Color(0xFF9F2A42)
    else -> "মাঝারি" to GoldDeep
}

/**
 * Pure Read-Only Scrollable Practice Study Paper.
 *
 * - Displays ALL questions in exact original order (e.g., all 100 questions: Bangla, English, GK).
 * - Zero option selection, zero marking, zero timer, zero submit button.
 * - Immediately highlights the correct option and renders a full, always-visible detailed explanation
 *   beneath every question, plus a direct button for deeper AI Bengali explanations.
 */
@Composable
fun ReadOnlyPracticePaperView(
    session: LiveSessionState,
    notesMap: Map<String, QuestionNote>,
    onSaveNote: (String, Boolean, String) -> Unit,
    onAskAiExplain: ((Question) -> Unit)?,
    onNotify: (String) -> Unit,
    onClose: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val correctAccent = if (isDark) EmeraldBright else EmeraldDeep
    val correctSurface = if (isDark) EmeraldBright.copy(alpha = 0.14f) else EmeraldDeep.copy(alpha = 0.08f)
    val explanationAccent = if (isDark) ChampagneGold else GoldDeep
    val explanationSurface = if (isDark) ChampagneGold.copy(alpha = 0.08f) else ChampagneGold.copy(alpha = 0.14f)

    val paperLayout = remember(session.questions) {
        computeSectionedPaperLayout(session.questions)
    }

    // Default null = show ALL questions in exact original sequence
    var selectedSectionIndex by remember(session.sessionId) { mutableStateOf<Int?>(null) }
    var editingNoteQuestion by remember { mutableStateOf<Question?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    val visibleEntries by remember(paperLayout, selectedSectionIndex) {
        derivedStateOf {
            val sec = selectedSectionIndex
            if (sec == null) paperLayout.entries
            else paperLayout.entries.filter { it.sectionIndex == sec }
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 3 }
    }
    val scrollProgress by remember(visibleEntries.size) {
        derivedStateOf {
            if (visibleEntries.isEmpty()) 0f
            else ((listState.firstVisibleItemIndex + 1).toFloat() / visibleEntries.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("practice_reader_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky top scholarly header (NO timer, NO submit button)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("practice_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "ফিরে যান"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title.ifBlank { "প্র্যাকটিস স্টাডি পেপার" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "রিড-অনলি প্র্যাকটিস • উত্তর ও বিস্তারিত ব্যাখ্যা সহ",
                                style = MaterialTheme.typography.labelSmall,
                                color = correctAccent,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = explanationAccent.copy(alpha = if (isDark) 0.22f else 0.16f),
                            border = BorderStroke(1.dp, explanationAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${session.questions.size.toBengaliDigits()} প্রশ্ন",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) ChampagneGold else MidnightNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    // Subject / Section filter bar
                    if (paperLayout.sections.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            FilterChip(
                                selected = selectedSectionIndex == null,
                                onClick = {
                                    selectedSectionIndex = null
                                    scope.launch { listState.scrollToItem(0) }
                                },
                                label = {
                                    Text(
                                        text = "সব (${session.questions.size.toBengaliDigits()})",
                                        fontWeight = if (selectedSectionIndex == null) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isDark) ChampagneGold.copy(alpha = 0.24f) else MidnightNavy,
                                    selectedLabelColor = if (isDark) ChampagneGold else Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("practice_subject_chip_all")
                            )
                            paperLayout.sections.forEach { sec ->
                                val isSel = selectedSectionIndex == sec.sectionIndex
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedSectionIndex = sec.sectionIndex
                                        scope.launch { listState.scrollToItem(0) }
                                    },
                                    label = {
                                        Text(
                                            text = "${sec.titleBn} (${sec.count.toBengaliDigits()})",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (isDark) ChampagneGold.copy(alpha = 0.24f) else MidnightNavy,
                                        selectedLabelColor = if (isDark) ChampagneGold else Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("practice_subject_chip_${sec.sectionIndex}_${sec.key.lowercase()}")
                                )
                            }
                        }
                    }

                    // Subtle reading progress bar
                    LinearProgressIndicator(
                        progress = { scrollProgress },
                        color = explanationAccent,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }
            }

            if (visibleEntries.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "এই সেটে এখনো কোনো প্রশ্ন যুক্ত করা হয়নি।",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 14.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .align(Alignment.CenterHorizontally)
                        .testTag("practice_reader_list")
                ) {
                    // Compact read-only notice banner at top of study paper
                    item(key = "practice_study_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = correctSurface,
                            border = BorderStroke(1.dp, correctAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = correctAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "স্টাডি মোড • কোনো দাগাদাগি ছাড়াই সব প্রশ্ন পড়ুন",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildString {
                                            append("মোট ${session.questions.size.toBengaliDigits()}টি প্রশ্ন হুবহু ক্রমানুসারে")
                                            if (paperLayout.sections.size > 1) {
                                                append(": ")
                                                append(
                                                    paperLayout.sections.joinToString(" • ") {
                                                        "${it.titleBn} ${it.count.toBengaliDigits()}"
                                                    }
                                                )
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = visibleEntries,
                        key = { "${it.globalIndex}_${it.question.id}" }
                    ) { entry ->
                        val q = entry.question
                        val note = notesMap[q.id]
                        val isBookmarked = note?.bookmarked == true
                        val savedNoteText = note?.note.orEmpty()
                        val showSectionBanner = entry.isFirstInSection ||
                            (selectedSectionIndex != null && entry == visibleEntries.firstOrNull())

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (showSectionBanner) {
                                val secSummary = paperLayout.sections.getOrNull(entry.sectionIndex)
                                PracticeSectionBanner(
                                    title = entry.sectionTitleBn,
                                    count = entry.sectionCount,
                                    isElective = secSummary?.isElective == true,
                                    isDark = isDark
                                )
                            }

                            if (entry.isFirstOfPassage && entry.passage.isNotBlank() && entry.passagePosition != "after") {
                                PassageCard(
                                    passageTitle = entry.passageTitle,
                                    passage = entry.passage,
                                    initiallyExpanded = true
                                )
                            }

                            ReadOnlyPracticeQuestionCard(
                                entry = entry,
                                isBookmarked = isBookmarked,
                                savedNote = savedNoteText,
                                isDark = isDark,
                                correctAccent = correctAccent,
                                correctSurface = correctSurface,
                                explanationAccent = explanationAccent,
                                explanationSurface = explanationSurface,
                                onToggleBookmark = {
                                    onSaveNote(q.id, !isBookmarked, savedNoteText)
                                    onNotify(if (!isBookmarked) "প্রশ্নটি বুকমার্ক করা হয়েছে।" else "বুকমার্ক সরানো হয়েছে।")
                                },
                                onEditNote = {
                                    noteDraft = savedNoteText
                                    editingNoteQuestion = q
                                },
                                onAskAiExplain = onAskAiExplain?.let { cb -> { cb(q) } }
                            )

                            if (entry.isFirstOfPassage && entry.passage.isNotBlank() && entry.passagePosition == "after") {
                                PassageCard(
                                    passageTitle = entry.passageTitle,
                                    passage = entry.passage,
                                    initiallyExpanded = true
                                )
                            }
                        }
                    }

                    // Gentle footer confirming the student reached the end of the study paper
                    item(key = "practice_end_footer") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = correctAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "মোট ${visibleEntries.size.toBengaliDigits()}টি প্রশ্ন পড়া সম্পন্ন!",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = onClose,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("ফোল্ডারে ফিরে যান")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scroll-to-top FAB when scrolling deep in a 100-question set
        AnimatedVisibility(
            visible = showScrollTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 18.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                containerColor = if (isDark) ChampagneGold else MidnightNavy,
                contentColor = if (isDark) MidnightNavy else Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("practice_scroll_top_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "উপরে যান"
                )
            }
        }
    }

    // Personal study note dialog
    val noteTarget = editingNoteQuestion
    if (noteTarget != null) {
        val currentBookmarked = notesMap[noteTarget.id]?.bookmarked == true
        AlertDialog(
            onDismissRequest = { editingNoteQuestion = null },
            title = { Text("ব্যক্তিগত নোট", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("এই প্রশ্নের গুরুত্বপূর্ণ পয়েন্ট লিখে রাখুন") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(noteTarget.id, currentBookmarked, noteDraft.trim())
                        editingNoteQuestion = null
                        onNotify("নোট সংরক্ষিত হয়েছে।")
                    }
                ) { Text("সেভ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteQuestion = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun PracticeSectionBanner(
    title: String,
    count: Int,
    isElective: Boolean,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF152542) else MidnightNavy,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ChampagneGold)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (isElective) {
                    Text(
                        text = "ঐচ্ছিক সেকশন",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ChampagneGold.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "${count.toBengaliDigits()}টি প্রশ্ন",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ChampagneGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ReadOnlyPracticeQuestionCard(
    entry: SectionedQuestionEntry,
    isBookmarked: Boolean,
    savedNote: String,
    isDark: Boolean,
    correctAccent: Color,
    correctSurface: Color,
    explanationAccent: Color,
    explanationSurface: Color,
    onToggleBookmark: () -> Unit,
    onEditNote: () -> Unit,
    onAskAiExplain: (() -> Unit)?
) {
    val q = entry.question
    val options = remember(q) { q.options() }
    val correctIdx = remember(q) { q.safeCorrectIndex() }
    val correctLetter = BN_OPTION_LETTERS.getOrElse(correctIdx) { "ক" }
    val correctOptionText = options.getOrElse(correctIdx) { "" }
    val visibleExplanation = remember(q) { q.visibleExplanation() }
    val (diffLabel, diffColor) = remember(q.difficulty) { difficultyLabelBn(q.difficulty) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_q_card_${entry.globalIndex}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            // Card Header: Number + Metadata Badges + Bookmark & Note actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) ChampagneGold.copy(alpha = 0.2f) else MidnightNavy
                ) {
                    Text(
                        text = "${entry.numberInSection.toBengaliDigits()}.",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) ChampagneGold else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = diffColor.copy(alpha = if (isDark) 0.24f else 0.12f)
                    ) {
                        Text(
                            text = diffLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color.White else diffColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (q.topic.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = q.topic.trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (q.source.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = q.source.trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onEditNote,
                    modifier = Modifier.testTag("practice_note_${q.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = "নোট যোগ করুন",
                        tint = if (savedNote.isNotBlank()) explanationAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("practice_bookmark_${q.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                        tint = if (isBookmarked) explanationAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Question Stem (Rich underline/bold/italic support)
            RichQuestionText(
                text = entry.stem,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 25.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                underlineColor = explanationAccent
            )

            // Options — PURELY READ-ONLY (no clickable modifier anywhere!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { idx, optText ->
                    val isCorrect = idx == correctIdx
                    val letter = BN_OPTION_LETTERS.getOrElse(idx) { ('A' + idx).toString() }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCorrect) correctSurface
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .border(
                                width = if (isCorrect) 1.3.dp else 1.dp,
                                color = if (isCorrect) correctAccent.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCorrect) correctAccent
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isCorrect) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RichQuestionText(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 21.sp
                            ),
                            fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            underlineColor = correctAccent,
                            modifier = Modifier.weight(1f)
                        )
                        if (isCorrect) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "সঠিক উত্তর",
                                    tint = correctAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "সঠিক",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = correctAccent
                                )
                            }
                        }
                    }
                }
            }

            // Always-visible detailed Bengali explanation panel
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = explanationSurface,
                border = BorderStroke(1.dp, explanationAccent.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = explanationAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "বিস্তারিত ব্যাখ্যা",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = correctAccent.copy(alpha = if (isDark) 0.25f else 0.14f)
                        ) {
                            Text(
                                text = "উত্তর: ($correctLetter)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = correctAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = explanationAccent.copy(alpha = 0.2f))

                    RichQuestionText(
                        text = "সঠিক উত্তর: ($correctLetter) $correctOptionText",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = correctAccent
                    )

                    if (visibleExplanation.isNotBlank()) {
                        RichQuestionText(
                            text = visibleExplanation,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 23.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            underlineColor = explanationAccent
                        )
                    } else {
                        Text(
                            text = "এই প্রশ্নের বিস্তারিত ব্যাখ্যা মূল PDF/JSON-এ যুক্ত করা নেই। নিচের বাটনে চাপ দিয়ে AI থেকে পূর্ণাঙ্গ ব্যাখ্যা ও নিয়ম জেনে নিন।",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (onAskAiExplain != null) {
                        Button(
                            onClick = onAskAiExplain,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) ChampagneGold else MidnightNavy,
                                contentColor = if (isDark) MidnightNavy else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("practice_ai_explain_${q.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "AI বিস্তারিত ব্যাখ্যা (আরও গভীরে পড়ুন)",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Display saved personal note if present
            if (savedNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "আমার নোট: $savedNote",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
