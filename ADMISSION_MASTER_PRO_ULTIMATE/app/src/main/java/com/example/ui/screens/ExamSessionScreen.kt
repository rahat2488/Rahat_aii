package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppConstants
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.data.model.QuestionNote
import com.example.data.model.SessionMode
import com.example.data.model.UserProfile
import com.example.ui.components.PassageCard
import com.example.ui.components.ReadOnlyPracticePaperView
import com.example.ui.components.RichQuestionText
import com.example.ui.components.SubjectProgressBar
import com.example.ui.components.computeSectionedPaperLayout
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.ExamResultSummary
import com.example.ui.viewmodel.LiveSessionState
import com.example.util.ResultCardData
import com.example.util.ResultCardExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ExamReviewFilter(val labelBn: String) {
    ALL("সব"),
    WRONG("ভুল"),
    CORRECT("সঠিক"),
    SKIPPED("দাগাইনি")
}

@Composable
fun ExamSessionScreen(
    session: LiveSessionState,
    notesMap: Map<String, QuestionNote>,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onJumpTo: (Int) -> Unit,
    onSaveNote: (String, Boolean, String) -> Unit,
    onSubmit: () -> Unit,
    onRetakeMistakes: () -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit,
    isGeneratingAi: Boolean = false,
    aiProgressText: String? = null,
    aiError: String? = null,
    onGenerateMoreAi: ((Int) -> Unit)? = null,
    studentName: String = "",
    expectedRoll: String = "",
    expectedReg: String = "",
    onOmrVerified: (() -> Unit)? = null,
    onUpdateRollReg: ((newRoll: String, newReg: String) -> Unit)? = null,
    userProfile: UserProfile? = null,
    onOpenMeritList: ((String) -> Unit)? = null,
    onAskAiExplain: ((Question) -> Unit)? = null,
    onConfirmStartExam: (() -> Unit)? = null,
    onAutoSubmit: (() -> Unit)? = null
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    var showJumpGrid by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var autoSubmitFired by remember(session.sessionId) { mutableStateOf(false) }

    // Pre-exam OMR Roll & Registration bubble-fill verification gate for Model Test & Question Bank exams
    if (session.requiresOmrGate && !session.isOmrVerified && onOmrVerified != null && !session.isSubmitted) {
        OmrVerificationScreen(
            examTitle = session.title,
            questionCount = session.questions.size,
            totalMarks = session.questions.size * session.positiveMark,
            durationMinutes = session.durationMinutes,
            studentName = studentName,
            expectedRoll = expectedRoll,
            expectedReg = expectedReg,
            onVerifiedStart = onOmrVerified,
            onClose = onClose,
            onUpdateRollReg = onUpdateRollReg,
            subjectLabel = session.subject,
            positiveMark = session.positiveMark,
            negativeMark = session.negativeMark
        )
        return
    }

    // Mandatory Pre-Exam Briefing screen for non-OMR-gated Exam mode sessions
    if (session.mode == SessionMode.EXAM && !session.isPreExamConfirmed && !session.isSubmitted && onConfirmStartExam != null) {
        ExamStartBriefingScreen(
            examTitle = session.title,
            subjectLabel = session.subject,
            questionCount = session.questions.size,
            durationMinutes = session.durationMinutes,
            scheme = com.example.exam.ExamMarkingScheme.fromRaw(session.positiveMark, session.negativeMark),
            onStartExam = onConfirmStartExam,
            onClose = onClose
        )
        return
    }

    // Date.now() drift-free countdown timer (starts only after pre-exam confirmation / OMR verification)
    var nowMillis by remember(session.sessionId, session.deadlineMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.sessionId, session.isSubmitted, session.mode, session.isOmrVerified, session.isPreExamConfirmed, session.deadlineMillis) {
        if (session.mode == SessionMode.EXAM && !session.isSubmitted && session.isOmrVerified && session.isPreExamConfirmed) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                if (nowMillis >= session.deadlineMillis) {
                    if (!autoSubmitFired) {
                        autoSubmitFired = true
                        showSubmitConfirm = false
                        if (onAutoSubmit != null) onAutoSubmit() else onSubmit()
                    }
                    break
                }
                delay(500L)
            }
        }
    }

    val remainingSec = ((session.deadlineMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    val timerText = "%02d:%02d".format(remainingSec / 60L, remainingSec % 60L)

    if (session.isSubmitted && session.resultSummary != null) {
        val cardData = remember(session.resultSummary, userProfile, session.negativeMark) {
            ResultCardData.fromSummary(session.resultSummary, userProfile, session.negativeMark)
        }
        ResultSummaryView(
            summary = session.resultSummary,
            questions = session.questions,
            isAutoSubmitted = session.isAutoSubmitted,
            submitSyncStatus = session.submitSyncStatus,
            onSavePng = {
                val ok = ResultCardExporter.savePng(context, cardData)
                onNotify(if (ok) "PNG রেজাল্ট কার্ড গ্যালারিতে (Pictures/RahatAI) সংরক্ষিত হয়েছে!" else "রেজাল্ট কার্ড সংরক্ষণ ব্যর্থ হয়েছে।")
            },
            onSharePng = { ResultCardExporter.sharePng(context, cardData) },
            onSavePdf = {
                val ok = ResultCardExporter.savePdf(context, cardData)
                onNotify(if (ok) "PDF রিপোর্ট ডাউনলোড ফোল্ডারে (RahatAI) সংরক্ষিত হয়েছে!" else "PDF সংরক্ষণ ব্যর্থ হয়েছে।")
            },
            onSharePdf = { ResultCardExporter.sharePdf(context, cardData) },
            onOpenMeritList = if (session.mode == SessionMode.EXAM && !session.isVocabExam && onOpenMeritList != null) {
                { onOpenMeritList(session.resultSummary.title) }
            } else null,
            onAskAiExplain = onAskAiExplain,
            onRetakeMistakes = onRetakeMistakes,
            onClose = onClose
        )
        return
    }

    // Unlimited auto-scrolling Practice feed for AI topic practice (NO question count limit!)
    if (session.mode == SessionMode.PRACTICE && session.isAiTopicSession && onGenerateMoreAi != null) {
        InfiniteAiPracticeFeedView(
            session = session,
            notesMap = notesMap,
            isGeneratingAi = isGeneratingAi,
            aiProgressText = aiProgressText,
            aiError = aiError,
            onSelectAnswer = onSelectAnswer,
            onToggleFlag = onToggleFlag,
            onSaveNote = onSaveNote,
            onSubmit = onSubmit,
            onGenerateMoreAi = onGenerateMoreAi,
            onClose = onClose
        )
        return
    }

    // Pure Read-Only Scrollable Study Paper for all standard Practice mode sessions
    // (all questions in original order, correct answers highlighted, detailed explanations always visible)
    if (session.mode == SessionMode.PRACTICE) {
        ReadOnlyPracticePaperView(
            session = session,
            notesMap = notesMap,
            onSaveNote = onSaveNote,
            onAskAiExplain = onAskAiExplain,
            onNotify = onNotify,
            onClose = onClose
        )
        return
    }

    // Continuous scrollable full-paper OMR view for ALL Model Test, Question Bank, and standard Exam sessions
    ScrollableOmrPaperView(
        session = session,
        notesMap = notesMap,
        remainingSec = remainingSec,
        timerText = timerText,
        onSelectAnswer = onSelectAnswer,
        onToggleFlag = onToggleFlag,
        onJumpTo = onJumpTo,
        onSaveNote = onSaveNote,
        onRequestSubmit = { if (!session.isSubmitted && !session.isSubmitting) showSubmitConfirm = true },
        onNotify = onNotify,
        onClose = onClose
    )
    if (showSubmitConfirm) {
        val unanswered = session.questions.size - session.answers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("পরীক্ষা সাবমিট করবেন?") },
            text = {
                Text("মোট ${session.questions.size}টি প্রশ্নের মধ্যে ${session.answers.size}টির উত্তর দেওয়া হয়েছে এবং $unanswered টি দাগানো হয়নি। এখনই সাবমিট করে ফলাফল ও সঠিক উত্তর দেখতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("exam_confirm_submit_btn")
                ) { Text("হ্যাঁ, সাবমিট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("ফিরে যান") }
            }
        )
    }
    return

    val qIndex = session.currentIndex.coerceIn(0, session.questions.lastIndex)
    val currentQ = session.questions[qIndex]
    val chosen = session.answers[qIndex]
    val isFlagged = qIndex in session.flagged
    val qNote = notesMap[currentQ.id]
    val isBookmarked = qNote?.bookmarked ?: false
    val labels = listOf("A", "B", "C", "D")

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with mode, timer, jump grid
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
                            text = "${session.mode.labelBn} • ${session.orderMode.labelBn} • ${session.answers.size}/${session.questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (session.mode == SessionMode.EXAM) {
                        Surface(
                            color = if (remainingSec < 60) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Outlined.Timer, null, Modifier.size(15.dp))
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

            // Question Body
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "প্রশ্ন ${qIndex + 1} / ${session.questions.size} • ${currentQ.subject}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { onToggleFlag(qIndex) },
                            modifier = Modifier.testTag("exam_flag_btn")
                        ) {
                            Icon(
                                imageVector = if (isFlagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                                contentDescription = "ফ্ল্যাগ করুন",
                                tint = if (isFlagged) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onSaveNote(currentQ.id, !isBookmarked, qNote?.note.orEmpty()) },
                            modifier = Modifier.testTag("exam_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "বুকমার্ক করুন",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showNoteDialog = true },
                            modifier = Modifier.testTag("exam_note_btn")
                        ) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "নোট লিখুন")
                        }
                    }
                }

                // Question Stem Card
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = currentQ.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (currentQ.topic.isNotBlank() || currentQ.source.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = listOf(currentQ.topic, currentQ.source).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val correctGreen = if (isDarkTheme) EmeraldBright else EmeraldDeep
                val wrongRed = MaterialTheme.colorScheme.error
                val isExamMode = session.mode == SessionMode.EXAM
                val isLocked = chosen != null
                val showPracticeFeedback = session.mode == SessionMode.PRACTICE && chosen != null

                // Two-column OMR Sheet Card: Options on LEFT, A/B/C/D OMR Bubble Strip on RIGHT
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isExamMode && isLocked) 1.5.dp else 1.dp,
                        color = if (isExamMode && isLocked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // OMR Header Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .height(IntrinsicSize.Min)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "অপশনসমূহ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isExamMode) {
                                    Surface(
                                        color = if (isLocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (isLocked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = if (isLocked) "লক হয়েছে (${labels.getOrElse(chosen) { "" }})" else "ট্যাপ করলেই লক",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLocked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(74.dp)
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "OMR",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Option Rows (Left: option text, Right: OMR circular bubble)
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
                                    .heightIn(min = 58.dp)
                                    .background(rowBgColor)
                                    .clickable {
                                        if (!isLocked) {
                                            onSelectAnswer(qIndex, optIdx)
                                        } else if (isExamMode && !isSelected) {
                                            onNotify("পরীক্ষা মোডে উত্তর একবার লক হলে আর পরিবর্তন করা যাবে না।")
                                        }
                                    }
                                    .testTag("exam_option_$optIdx")
                            ) {
                                // Left side: Option label + text
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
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
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected || isCorrectReveal) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCorrectReveal) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "সঠিক",
                                            tint = correctGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else if (isWrongPick) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.Cancel,
                                            contentDescription = "ভুল",
                                            tint = wrongRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Vertical divider between options and OMR column
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )

                                // Right side: OMR Bubble Zone
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f))
                                        .padding(vertical = 8.dp)
                                        .alpha(if (dimOtherLocked) 0.45f else 1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(bubbleFill)
                                            .border(
                                                width = if (isSelected || isCorrectReveal || isWrongPick) 2.dp else 1.8.dp,
                                                color = bubbleBorder,
                                                shape = CircleShape
                                            )
                                    ) {
                                        Text(
                                            text = labels.getOrElse(optIdx) { "?" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = bubbleLetterColor
                                        )
                                    }
                                }
                            }

                            if (optIdx < currentQ.options().lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                // Clear lock notice for Exam Mode once user fills an OMR bubble
                if (isExamMode && isLocked) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "আপনার উত্তর (${labels.getOrElse(chosen) { "" }}) OMR-এ লক করা হয়েছে। পরীক্ষা মোডে এটি আর পরিবর্তন করা যাবে না।",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Explanation Card in Practice Mode (instant feedback)
                if (showPracticeFeedback) {
                    val isRightPick = chosen == currentQ.safeCorrectIndex()
                    val bannerColor = if (isRightPick) correctGreen else wrongRed
                    Surface(
                        color = bannerColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, bannerColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isRightPick) "✓ সঠিক উত্তর!" else "✗ ভুল হয়েছে! সঠিক উত্তর: ${labels[currentQ.safeCorrectIndex()]}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = bannerColor
                            )
                            if (currentQ.explanation.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = currentQ.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Unlimited AI Append button inside Practice mode
                if (session.mode == SessionMode.PRACTICE && session.isAiTopicSession && onGenerateMoreAi != null) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { onGenerateMoreAi(10) },
                        enabled = !isGeneratingAi,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_more_ai_questions_btn")
                    ) {
                        if (isGeneratingAi) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("নতুন প্রশ্ন তৈরি হচ্ছে...")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("আরও ১০টি আনলিমিটেড প্রশ্ন (AI)")
                        }
                    }
                }
            }

            // Bottom Navigation Controls (Submit button ALWAYS visible from Question 1)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val submitGreen = if (isDark) EmeraldBright else EmeraldDeep
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onJumpTo(qIndex - 1) },
                        enabled = qIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("exam_prev_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("আগের", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { showSubmitConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = submitGreen,
                            contentColor = if (isDark) Color(0xFF00261E) else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("exam_submit_btn")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("সাবমিট", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { onJumpTo(qIndex + 1) },
                        enabled = qIndex < session.questions.lastIndex,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("exam_next_or_submit_btn")
                    ) {
                        Text("পরবর্তী", maxLines = 1, softWrap = false)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showJumpGrid) {
        AlertDialog(
            onDismissRequest = { showJumpGrid = false },
            title = { Text("OMR উত্তরপত্র ও জাম্প গ্রিড") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(session.questions.size) { idx ->
                        val pickedOpt = session.answers[idx]
                        val answered = pickedOpt != null
                        val flagged = idx in session.flagged
                        val bg = when {
                            idx == qIndex -> MaterialTheme.colorScheme.primary
                            flagged -> MaterialTheme.colorScheme.secondaryContainer
                            answered -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                        val fg = when {
                            idx == qIndex -> MaterialTheme.colorScheme.onPrimary
                            answered && !flagged -> MaterialTheme.colorScheme.surface
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    width = if (flagged) 2.dp else 1.dp,
                                    color = if (flagged) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onJumpTo(idx)
                                    showJumpGrid = false
                                }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = fg
                                )
                                if (pickedOpt != null) {
                                    Text(
                                        text = labels.getOrElse(pickedOpt) { "" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = fg.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showJumpGrid = false
                    showSubmitConfirm = true
                }) { Text("পরীক্ষা জমা দিন") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpGrid = false }) { Text("বন্ধ") }
            }
        )
    }

    if (showSubmitConfirm) {
        val unanswered = session.questions.size - session.answers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("পরীক্ষা সাবমিট করবেন?") },
            text = {
                Text("মোট ${session.questions.size}টি প্রশ্নের মধ্যে ${session.answers.size}টির উত্তর দেওয়া হয়েছে এবং $unanswered টি দাগানো হয়নি। এখনই সাবমিট করে ফলাফল ও সঠিক উত্তর দেখতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("exam_confirm_submit_btn")
                ) { Text("হ্যাঁ, সাবমিট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("ফিরে যান") }
            }
        )
    }

    if (showNoteDialog) {
        var noteText by remember(currentQ.id) { mutableStateOf(qNote?.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("ব্যক্তিগত নোট") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("মনে রাখার শর্টকাট বা নোট লিখুন") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNote(currentQ.id, true, noteText)
                    showNoteDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

private data class ReviewedQuestionItem(
    val index: Int,
    val question: Question,
    val userPick: Int?,
    val status: ExamReviewFilter,
    val sectionTitleBn: String = "",
    val numberInSection: Int = index + 1,
    val showSectionBadge: Boolean = false
)

@Composable
private fun InfiniteAiPracticeFeedView(
    session: LiveSessionState,
    notesMap: Map<String, QuestionNote>,
    isGeneratingAi: Boolean,
    aiProgressText: String?,
    aiError: String?,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onSaveNote: (String, Boolean, String) -> Unit,
    onSubmit: () -> Unit,
    onGenerateMoreAi: (Int) -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showJumpGrid by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var noteQuestion by remember { mutableStateOf<Question?>(null) }
    val labels = listOf("A", "B", "C", "D")

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val correctGreen = if (isDarkTheme) EmeraldBright else EmeraldDeep
    val wrongRed = MaterialTheme.colorScheme.error

    val correctCount = session.questions.indices.count { idx ->
        session.answers[idx] == session.questions[idx].safeCorrectIndex()
    }
    val wrongCount = session.questions.indices.count { idx ->
        val p = session.answers[idx]
        p != null && p != session.questions[idx].safeCorrectIndex()
    }

    // Auto-generate next batch seamlessly once per question batch as the student scrolls near the bottom
    var lastAutoTriggeredSize by remember(session.sessionId) { mutableStateOf(-1) }
    val nearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= (total - 3).coerceAtLeast(0)
        }
    }
    LaunchedEffect(nearBottom, session.questions.size, isGeneratingAi, aiError) {
        val currentSize = session.questions.size
        if (nearBottom &&
            currentSize > 0 &&
            !isGeneratingAi &&
            aiError.isNullOrBlank() &&
            lastAutoTriggeredSize != currentSize
        ) {
            lastAutoTriggeredSize = currentSize
            onGenerateMoreAi(5)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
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
                            text = "আনলিমিটেড প্র্যাকটিস • লোড হয়েছে: ${session.questions.size}টি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showJumpGrid = true },
                        modifier = Modifier.testTag("exam_grid_btn")
                    ) {
                        Icon(Icons.Outlined.GridView, contentDescription = "প্রশ্ন গ্রিড")
                    }
                }
            }

            // Infinite Scrollable Question Feed
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(
                    items = session.questions,
                    key = { idx, q -> "${idx}_${q.id}" }
                ) { qIdx, q ->
                    val chosen = session.answers[qIdx]
                    val isAnswered = chosen != null
                    val isFlagged = qIdx in session.flagged
                    val qNote = notesMap[q.id]
                    val isBookmarked = qNote?.bookmarked ?: false

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Question header row
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "প্রশ্ন ${qIdx + 1} • ${q.subject}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Row {
                                IconButton(onClick = { onToggleFlag(qIdx) }) {
                                    Icon(
                                        imageVector = if (isFlagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                                        contentDescription = "ফ্ল্যাগ করুন",
                                        tint = if (isFlagged) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onSaveNote(q.id, !isBookmarked, qNote?.note.orEmpty()) }) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "বুকমার্ক করুন",
                                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { noteQuestion = q }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "নোট লিখুন")
                                }
                            }
                        }

                        // Question passage + stem card (with real underlines and before/after placement)
                        val qParts = remember(q.text, q.explanation) { q.extractedParts() }
                        val isPassageAfter = remember(q.tags, qParts.passagePosition) {
                            (q.passagePositionTag() ?: qParts.passagePosition) == "after"
                        }
                        if (qParts.passage.isNotBlank() && !isPassageAfter) {
                            PassageCard(
                                passageTitle = qParts.passageTitle,
                                passage = qParts.passage,
                                initiallyExpanded = true
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                RichQuestionText(
                                    text = qParts.stem,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    underlineColor = MaterialTheme.colorScheme.primary
                                )
                                if (q.topic.isNotBlank() || q.source.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = listOf(q.topic, q.source).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (qParts.passage.isNotBlank() && isPassageAfter) {
                            PassageCard(
                                passageTitle = qParts.passageTitle,
                                passage = qParts.passage,
                                initiallyExpanded = true
                            )
                        }

                        // Two-column OMR card (Options on left, A-D bubbles on right)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Text(
                                        text = "অপশনসমূহ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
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
                                            .width(74.dp)
                                            .padding(vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "OMR",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                q.options().forEachIndexed { optIdx, optText ->
                                    val isSelected = chosen == optIdx
                                    val isCorrect = optIdx == q.safeCorrectIndex()
                                    val isWrongPick = isAnswered && isSelected && !isCorrect
                                    val isCorrectReveal = isAnswered && isCorrect

                                    val rowBg = when {
                                        isCorrectReveal -> correctGreen.copy(alpha = 0.13f)
                                        isWrongPick -> wrongRed.copy(alpha = 0.13f)
                                        else -> Color.Transparent
                                    }
                                    val bubbleFill = when {
                                        isCorrectReveal -> correctGreen
                                        isWrongPick -> wrongRed
                                        else -> Color.Transparent
                                    }
                                    val bubbleBorder = when {
                                        isCorrectReveal -> correctGreen
                                        isWrongPick -> wrongRed
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                    val bubbleLetterColor = when {
                                        isCorrectReveal -> if (isDarkTheme) Color(0xFF00261E) else Color.White
                                        isWrongPick -> MaterialTheme.colorScheme.onError
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .heightIn(min = 54.dp)
                                            .background(rowBg)
                                            .clickable(enabled = !isAnswered) {
                                                onSelectAnswer(qIdx, optIdx)
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "${labels.getOrElse(optIdx) { "?" }}.",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    isCorrectReveal -> correctGreen
                                                    isWrongPick -> wrongRed
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            RichQuestionText(
                                                text = optText,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isCorrectReveal || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isCorrectReveal) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Filled.CheckCircle, "সঠিক", tint = correctGreen, modifier = Modifier.size(18.dp))
                                            } else if (isWrongPick) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Filled.Cancel, "ভুল", tint = wrongRed, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(74.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f))
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(bubbleFill)
                                                    .border(
                                                        width = if (isCorrectReveal || isWrongPick) 2.dp else 1.8.dp,
                                                        color = bubbleBorder,
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                Text(
                                                    text = labels.getOrElse(optIdx) { "?" },
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = bubbleLetterColor
                                                )
                                            }
                                        }
                                    }
                                    if (optIdx < q.options().lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }

                        // Instant Explanation Card after tapping an option
                        if (isAnswered) {
                            val isRightPick = chosen == q.safeCorrectIndex()
                            val bannerColor = if (isRightPick) correctGreen else wrongRed
                            Surface(
                                color = bannerColor.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.1.dp, bannerColor.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (isRightPick) "✓ সঠিক উত্তর!" else "✗ ভুল হয়েছে! সঠিক উত্তর: ${labels.getOrElse(q.safeCorrectIndex()) { "?" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = bannerColor
                                    )
                                    val cleanExp = remember(q.explanation) { q.visibleExplanation() }
                                    if (cleanExp.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        RichQuestionText(
                                            text = cleanExp,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                // Infinite auto-load footer item
                item(key = "infinite_ai_footer") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            when {
                                isGeneratingAi -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = aiProgressText ?: "আরও নতুন প্রশ্ন অটোমেটিক তৈরি হচ্ছে...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                !aiError.isNullOrBlank() -> {
                                    Text(
                                        text = aiError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { onGenerateMoreAi(5) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("retry_more_ai_btn")
                                    ) {
                                        Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("পুনরায় আরও প্রশ্ন তৈরি করুন")
                                    }
                                }
                                else -> {
                                    Text(
                                        text = "নিচে স্ক্রল করলেই আনলিমিটেড নতুন প্রশ্ন অটোমেটিক তৈরি হতে থাকবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = { onGenerateMoreAi(5) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("generate_more_ai_questions_btn")
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("এখনই আরও প্রশ্ন লোড করুন")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom live-score + always-visible Submit bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সঠিক: $correctCount • ভুল: $wrongCount",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "উত্তর: ${session.answers.size} / ${session.questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showSubmitConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = correctGreen,
                            contentColor = if (isDarkTheme) Color(0xFF00261E) else Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("exam_submit_btn")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সাবমিট", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showJumpGrid) {
        AlertDialog(
            onDismissRequest = { showJumpGrid = false },
            title = { Text("প্রশ্ন গ্রিড (${session.questions.size}টি)") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(session.questions.size) { idx ->
                        val pick = session.answers[idx]
                        val q = session.questions[idx]
                        val bg = when {
                            pick == null -> MaterialTheme.colorScheme.surfaceContainer
                            pick == q.safeCorrectIndex() -> correctGreen
                            else -> wrongRed
                        }
                        val fg = when {
                            pick == null -> MaterialTheme.colorScheme.onSurface
                            pick == q.safeCorrectIndex() && isDarkTheme -> Color(0xFF00261E)
                            else -> Color.White
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable {
                                    showJumpGrid = false
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = fg
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showJumpGrid = false
                    showSubmitConfirm = true
                }) { Text("সাবমিট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpGrid = false }) { Text("বন্ধ") }
            }
        )
    }

    if (showSubmitConfirm) {
        val unanswered = (session.questions.size - session.answers.size).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("প্র্যাকটিস শেষ করে ফলাফল দেখবেন?") },
            text = {
                Text("মোট লোড হওয়া ${session.questions.size}টি প্রশ্নের মধ্যে সঠিক $correctCount টি, ভুল $wrongCount টি এবং দাগানো হয়নি $unanswered টি। এখনই সাবমিট করে বিস্তারিত উত্তরপত্র দেখতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("exam_confirm_submit_btn")
                ) { Text("হ্যাঁ, সাবমিট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("চালিয়ে যান") }
            }
        )
    }

    val editingNoteQ = noteQuestion
    if (editingNoteQ != null) {
        val existingNote = notesMap[editingNoteQ.id]
        var noteText by remember(editingNoteQ.id) { mutableStateOf(existingNote?.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { noteQuestion = null },
            title = { Text("ব্যক্তিগত নোট") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("মনে রাখার শর্টকাট বা নোট লিখুন") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNote(editingNoteQ.id, true, noteText)
                    noteQuestion = null
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { noteQuestion = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun ResultSummaryView(
    summary: ExamResultSummary,
    questions: List<Question>,
    isAutoSubmitted: Boolean = false,
    submitSyncStatus: com.example.exam.ExamSubmitSyncStatus = com.example.exam.ExamSubmitSyncStatus.NONE,
    onSavePng: () -> Unit,
    onSharePng: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onOpenMeritList: (() -> Unit)?,
    onAskAiExplain: ((Question) -> Unit)?,
    onRetakeMistakes: () -> Unit,
    onClose: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val correctColor = if (isDark) EmeraldBright else EmeraldDeep
    val wrongColor = MaterialTheme.colorScheme.error
    val skippedColor = MaterialTheme.colorScheme.secondary

    var activeFilter by remember(summary.title, summary.totalQuestions) {
        mutableStateOf(ExamReviewFilter.ALL)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val paperLayout = remember(questions) {
        computeSectionedPaperLayout(questions, preserveExplicitSectionNum = true)
    }

    val reviewedItems = remember(paperLayout, summary.userAnswers) {
        paperLayout.entries.map { entry ->
            val pick = summary.userAnswers[entry.globalIndex]
            val status = when {
                pick == null -> ExamReviewFilter.SKIPPED
                pick == entry.question.safeCorrectIndex() -> ExamReviewFilter.CORRECT
                else -> ExamReviewFilter.WRONG
            }
            ReviewedQuestionItem(
                index = entry.globalIndex,
                question = entry.question,
                userPick = pick,
                status = status,
                sectionTitleBn = entry.sectionTitleBn,
                numberInSection = entry.numberInSection,
                showSectionBadge = paperLayout.hasMultipleSections
            )
        }
    }

    val filteredItems = remember(reviewedItems, activeFilter) {
        if (activeFilter == ExamReviewFilter.ALL) reviewedItems
        else reviewedItems.filter { it.status == activeFilter }
    }

    fun selectFilterAndScroll(filter: ExamReviewFilter) {
        activeFilter = filter
        scope.launch {
            listState.animateScrollToItem(index = 2)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = "পরীক্ষার ফলাফল কার্ড",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(AppConstants.ORG_NAME, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(summary.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "%.2f / %.0f".format(summary.score, summary.maxScore),
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "সময়: %d মি. %02d সে.".format(summary.elapsedSeconds / 60L, summary.elapsedSeconds % 60L),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isAutoSubmitted || submitSyncStatus == com.example.exam.ExamSubmitSyncStatus.SAVED_OFFLINE_RETRY) {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isAutoSubmitted) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Auto Submit হয়েছে",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (submitSyncStatus == com.example.exam.ExamSubmitSyncStatus.SAVED_OFFLINE_RETRY) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "লোকালি সংরক্ষিত • সিঙ্ক বাকি",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatChip(
                                    label = "সঠিক",
                                    value = "${summary.correctCount}",
                                    color = correctColor,
                                    selected = activeFilter == ExamReviewFilter.CORRECT,
                                    onClick = { selectFilterAndScroll(ExamReviewFilter.CORRECT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("result_stat_correct")
                                )
                                StatChip(
                                    label = "ভুল",
                                    value = "${summary.wrongCount}",
                                    color = wrongColor,
                                    selected = activeFilter == ExamReviewFilter.WRONG,
                                    onClick = { selectFilterAndScroll(ExamReviewFilter.WRONG) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("result_stat_wrong")
                                )
                                StatChip(
                                    label = "দাগাইনি",
                                    value = "${summary.skippedCount}",
                                    color = skippedColor,
                                    selected = activeFilter == ExamReviewFilter.SKIPPED,
                                    onClick = { selectFilterAndScroll(ExamReviewFilter.SKIPPED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("result_stat_skipped")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "যেকোনো কার্ডে চাপ দিয়ে সেই প্রশ্নগুলোর উত্তর নিচে দেখুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            if (summary.englishTotal > 0) {
                                SubjectProgressBar("English", summary.englishCorrect.toLong(), summary.englishTotal.toLong(), MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                            }
                            if (summary.banglaTotal > 0) {
                                SubjectProgressBar("বাংলা", summary.banglaCorrect.toLong(), summary.banglaTotal.toLong(), MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.height(8.dp))
                            }
                            if (summary.gkTotal > 0) {
                                SubjectProgressBar("সাধারণ জ্ঞান", summary.gkCorrect.toLong(), summary.gkTotal.toLong(), MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onSavePng,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_png_result_btn")
                        ) {
                            Icon(Icons.Outlined.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PNG সেভ", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSharePng,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_png_result_btn")
                        ) {
                            Text("ছবি শেয়ার", maxLines = 1)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onSavePdf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_pdf_result_btn")
                        ) {
                            Text("PDF সেভ", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSharePdf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_pdf_result_btn")
                        ) {
                            Text("PDF শেয়ার", maxLines = 1)
                        }
                    }

                    if (onOpenMeritList != null) {
                        Button(
                            onClick = onOpenMeritList,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_merit_list_btn")
                        ) {
                            Text("মেরিট লিস্ট ও পার্সেন্টাইল দেখুন", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (summary.wrongCount > 0) {
                        OutlinedButton(
                            onClick = onRetakeMistakes,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("retake_mistakes_btn")
                        ) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ভুল ${summary.wrongCount}টি প্রশ্ন আবার অনুশীলন")
                        }
                    }

                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("ড্যাশবোর্ডে ফিরে যান")
                    }
                }
            }

            // Interactive Filter Chips Header for Answer Review
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = "উত্তরপত্র পর্যালোচনা",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        val chipSpecs = listOf(
                            Triple(ExamReviewFilter.ALL, "সব (${summary.totalQuestions})", MaterialTheme.colorScheme.primary),
                            Triple(ExamReviewFilter.WRONG, "ভুল (${summary.wrongCount})", wrongColor),
                            Triple(ExamReviewFilter.CORRECT, "সঠিক (${summary.correctCount})", correctColor),
                            Triple(ExamReviewFilter.SKIPPED, "দাগাইনি (${summary.skippedCount})", skippedColor)
                        )
                        chipSpecs.forEach { (filter, label, accent) ->
                            val selected = activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.18f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier.testTag("review_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (activeFilter) {
                                ExamReviewFilter.WRONG -> "দারুণ! এই পরীক্ষায় আপনার কোনো ভুল উত্তর নেই।"
                                ExamReviewFilter.CORRECT -> "এই পরীক্ষায় কোনো সঠিক উত্তর নেই।"
                                ExamReviewFilter.SKIPPED -> "সব প্রশ্নেরই উত্তর দেওয়া হয়েছে—কোনো প্রশ্ন ফাঁকা নেই!"
                                ExamReviewFilter.ALL -> "কোনো প্রশ্ন পাওয়া যায়নি।"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(
                    items = filteredItems,
                    key = { "${it.index}_${it.question.id}" }
                ) { item ->
                    ReviewedQuestionCard(
                        item = item,
                        correctColor = correctColor,
                        wrongColor = wrongColor,
                        skippedColor = skippedColor,
                        onAskAiExplain = onAskAiExplain
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ReviewedQuestionCard(
    item: ReviewedQuestionItem,
    correctColor: Color,
    wrongColor: Color,
    skippedColor: Color,
    onAskAiExplain: ((Question) -> Unit)? = null
) {
    val q = item.question
    val correctIdx = q.safeCorrectIndex()
    val labels = listOf("A", "B", "C", "D")

    val (badgeLabel, badgeColor) = when (item.status) {
        ExamReviewFilter.CORRECT -> "✓ সঠিক" to correctColor
        ExamReviewFilter.WRONG -> "✗ ভুল" to wrongColor
        else -> "দাগানো হয়নি" to skippedColor
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review_card_${item.index}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            val parts = remember(q.text, q.explanation) { q.extractedParts() }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (item.showSectionBadge) {
                        "${item.sectionTitleBn} প্রশ্ন ${item.numberInSection}"
                    } else {
                        "প্রশ্ন ${item.numberInSection} • ${QuestionMarkup.sectionDisplayTitleBn(q.subject)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val isPassageAfter = remember(q.tags, parts.passagePosition) {
                (q.passagePositionTag() ?: parts.passagePosition) == "after"
            }
            if (parts.passage.isNotBlank() && !isPassageAfter) {
                PassageCard(
                    passageTitle = parts.passageTitle,
                    passage = parts.passage,
                    initiallyExpanded = false,
                    compactLabel = "প্যাসেজ / উদ্দীপক দেখুন"
                )
            }

            RichQuestionText(
                text = parts.stem,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                underlineColor = MaterialTheme.colorScheme.primary
            )

            if (parts.passage.isNotBlank() && isPassageAfter) {
                PassageCard(
                    passageTitle = parts.passageTitle,
                    passage = parts.passage,
                    initiallyExpanded = false,
                    compactLabel = "প্যাসেজ / উদ্দীপক দেখুন"
                )
            }

            q.options().forEachIndexed { optIdx, optText ->
                val isCorrectOpt = optIdx == correctIdx
                val isWrongUserPick = item.userPick == optIdx && optIdx != correctIdx
                val bg = when {
                    isCorrectOpt -> correctColor.copy(alpha = 0.14f)
                    isWrongUserPick -> wrongColor.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val border = when {
                    isCorrectOpt -> correctColor
                    isWrongUserPick -> wrongColor
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val strokeWidth = if (isCorrectOpt || isWrongUserPick) 1.6.dp else 0.8.dp
                Surface(
                    color = bg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(strokeWidth, border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCorrectOpt -> correctColor
                                        isWrongUserPick -> wrongColor
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                        ) {
                            Text(
                                text = labels.getOrElse(optIdx) { "?" },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (isCorrectOpt || isWrongUserPick) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        RichQuestionText(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isCorrectOpt) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "সঠিক উত্তর",
                                tint = correctColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "সঠিক",
                                style = MaterialTheme.typography.labelSmall,
                                color = correctColor,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isWrongUserPick) {
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = "আপনার ভুল উত্তর",
                                tint = wrongColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "আপনার ভুল",
                                style = MaterialTheme.typography.labelSmall,
                                color = wrongColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val cleanExp = remember(q.explanation) { q.visibleExplanation() }
            if (cleanExp.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "ব্যাখ্যা:",
                            style = MaterialTheme.typography.labelSmall,
                            color = correctColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        RichQuestionText(
                            text = cleanExp,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (onAskAiExplain != null) {
                OutlinedButton(
                    onClick = { onAskAiExplain(q) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI সহজ ব্যাখ্যা ও শর্টকাট ট্রিক")
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    color: Color,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) color.copy(alpha = 0.22f) else color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = if (selected) BorderStroke(2.dp, color) else BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

private fun saveResultCardPng(context: Context, summary: ExamResultSummary): Boolean {
    return try {
        val w = 1080
        val h = 760
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF0A0D12.toInt(), 0xFF182233.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = 0xFFD4A23A.toInt()
        }
        canvas.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 36f, 36f, borderPaint)

        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
        if (logo != null) {
            val scaled = Bitmap.createScaledBitmap(logo, 120, 120, true)
            canvas.drawBitmap(scaled, 70f, 64f, null)
        }

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF2CB6B.toInt()
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
        }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF9F6EE.toInt()
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFADB6C6.toInt()
            textSize = 28f
        }

        canvas.drawText(AppConstants.APP_NAME, 220f, 114f, goldPaint)
        canvas.drawText(AppConstants.ORG_NAME, 220f, 158f, mutedPaint)
        canvas.drawText(summary.title.take(40), 70f, 255f, whitePaint)

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF2CB6B.toInt()
            textSize = 112f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
        canvas.drawText("%.2f / %.0f".format(summary.score, summary.maxScore), 70f, 405f, scorePaint)

        canvas.drawText("Correct: ${summary.correctCount}    Wrong: ${summary.wrongCount}    Skipped: ${summary.skippedCount}", 70f, 505f, whitePaint)
        canvas.drawText("English: ${summary.englishCorrect}/${summary.englishTotal}   Bangla: ${summary.banglaCorrect}/${summary.banglaTotal}   GK: ${summary.gkCorrect}/${summary.gkTotal}", 70f, 575f, mutedPaint)
        canvas.drawText(AppConstants.ORG_TAGLINE, 70f, 678f, goldPaint.apply { textSize = 30f })

        val filename = "RahatAI_Result_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RahatAI")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        true
    } catch (_: Exception) {
        false
    }
}
