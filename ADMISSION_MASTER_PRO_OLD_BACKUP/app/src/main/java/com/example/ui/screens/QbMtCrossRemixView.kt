package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStudyConfig
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.data.model.Subject
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.PassageCard
import com.example.ui.components.RichQuestionText
import com.example.ui.components.SubjectSectionHeader
import com.example.ui.components.computeSectionedPaperLayout
import com.example.ui.theme.MonoFontFamily

private enum class RemixCategoryFilter(val labelBn: String) {
    ALL("সব (QB+MT)"),
    MODEL_TEST("মডেল টেস্ট (MT)"),
    QUESTION_BANK("প্রশ্নব্যাংক (QB)")
}

/**
 * Random Mix Sector (এলোমেলো সেক্টর):
 * - Lists every uploaded Question Bank & Model Test.
 * - Tapping any QB/MT opens a verbatim browse-and-select screen showing FULL questions
 *   WITH their 4 options (A, B, C, D), underlines, and passages before/after.
 * - Inside a file's browse screen there is NO exam/practice button — strictly selection checkboxes.
 * - Launches a unified shuffled OMR exam with automatic timer rule:
 *   100 marks -> 60 min (configurable), all other mark totals -> half (e.g. 50->25, 60->30).
 */
@Composable
internal fun QbMtCrossRemixView(
    allQuestions: List<Question>,
    qbMtVaultFiles: List<VaultFile>,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onBack: () -> Unit,
    onLaunchExam: (
        title: String,
        selectedQuestions: List<Question>,
        subject: Subject,
        durationMin: Int,
        shuffle: Boolean
    ) -> Unit
) {
    val strictFiles = remember(qbMtVaultFiles) {
        qbMtVaultFiles
            .filter { it.isQbOrMtOnly() }
            .sortedWith(
                compareBy<VaultFile>(
                    { it.dayNumber.toInt() },
                    { if (it.category == VaultCategory.MODEL_TEST.name) 0 else 1 },
                    { slotLabelForFile(it) },
                    { it.title.lowercase() }
                )
            )
    }

    val questionsByFile = remember(allQuestions, strictFiles) {
        val allowedIds = strictFiles.map { it.id }.toSet()
        allQuestions
            .filter { it.vaultFileId in allowedIds }
            .sortedWith(
                compareBy<Question> { it.sequenceIndex() }
                    .thenBy { it.createdAt?.seconds ?: 0L }
                    .thenBy { it.id }
            )
            .groupBy { it.vaultFileId }
    }

    var categoryFilter by remember { mutableStateOf(RemixCategoryFilter.ALL) }
    var shuffle by remember { mutableStateOf(true) }
    var selectedQuestionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var browsingFile by remember { mutableStateOf<VaultFile?>(null) }
    var customDuration by remember { mutableStateOf<String?>(null) }

    val openFile = browsingFile
    if (openFile != null) {
        BackHandler { browsingFile = null }
        RemixFileQuestionSelectView(
            file = openFile,
            fileQuestions = questionsByFile[openFile.id].orEmpty(),
            selectedIds = selectedQuestionIds,
            onToggleQuestion = { qId ->
                selectedQuestionIds = if (qId in selectedQuestionIds) selectedQuestionIds - qId
                else selectedQuestionIds + qId
            },
            onSelectMany = { ids -> selectedQuestionIds = selectedQuestionIds + ids },
            onDeselectMany = { ids -> selectedQuestionIds = selectedQuestionIds - ids },
            onDone = { browsingFile = null }
        )
        return
    }

    val visibleFiles = remember(strictFiles, categoryFilter) {
        strictFiles.filter { vf ->
            when (categoryFilter) {
                RemixCategoryFilter.ALL -> true
                RemixCategoryFilter.MODEL_TEST -> vf.category == VaultCategory.MODEL_TEST.name
                RemixCategoryFilter.QUESTION_BANK -> vf.category == VaultCategory.QUESTION_BANK.name
            }
        }
    }

    val chosenQuestions = remember(allQuestions, strictFiles, selectedQuestionIds) {
        val allowedIds = strictFiles.map { it.id }.toSet()
        allQuestions.filter { it.vaultFileId in allowedIds && it.id in selectedQuestionIds }
    }
    val totalPicked = chosenQuestions.size
    val selectedFileCount = remember(chosenQuestions) {
        chosenQuestions.map { it.vaultFileId }.toSet().size
    }
    val autoDuration = remember(totalPicked, appConfig) {
        if (totalPicked <= 0) 0 else appConfig.examDurationMinutes(totalPicked)
    }
    val displayDuration = customDuration ?: autoDuration.takeIf { it > 0 }?.toString().orEmpty()

    val timerRuleHint = remember(totalPicked, autoDuration, appConfig) {
        when {
            totalPicked <= 0 -> "টাইম নিয়ম: ১০০ মার্ক = ${appConfig.hundredMarkMinutes} মিনিট, বাকি সব = অর্ধেক"
            kotlin.math.round(totalPicked * appConfig.defaultPositiveMark).toInt() == 100 ->
                "১০০ মার্কের পরীক্ষা = ${appConfig.hundredMarkMinutes} মিনিট"
            appConfig.halfTimeForOthers ->
                "$totalPicked মার্কের অর্ধেক সময় = $autoDuration মিনিট"
            else -> "$totalPicked মার্ক = $autoDuration মিনিট"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + filters
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("qb_mt_remix_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফোল্ডার তালিকায় ফিরুন")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "এলোমেলো সেক্টর (প্রশ্ন বাছাই ও মিক্স)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "যেকোনো QB বা MT-তে ট্যাপ করলে অপশনসহ সব প্রশ্ন দেখাবে — সেখান থেকে শুধু সিলেক্ট করুন।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                // Category filter chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    RemixCategoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = categoryFilter == filter,
                            onClick = { categoryFilter = filter },
                            label = { Text(filter.labelBn) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("remix_cat_${filter.name.lowercase()}")
                        )
                    }
                }

                // Shuffle toggle + Clear all
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.Shuffle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "এলোমেলো ক্রমে (Shuffle)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = shuffle,
                            onCheckedChange = { shuffle = it },
                            modifier = Modifier.testTag("qb_mt_remix_shuffle_switch")
                        )
                    }
                    if (totalPicked > 0) {
                        TextButton(
                            onClick = {
                                selectedQuestionIds = emptySet()
                                customDuration = null
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("সব বাতিল", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Uploaded QB & MT File List
        if (visibleFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                BengaliEmptyState(
                    icon = Icons.Outlined.Shuffle,
                    title = "কোনো প্রশ্নব্যাংক বা মডেল টেস্ট ফাইল নেই",
                    subtitle = "আগে যেকোনো দিনের ফোল্ডারে প্রশ্নব্যাংক বা মডেল টেস্ট JSON আপলোড করুন।"
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(visibleFiles, key = { it.id }) { vf ->
                    val fileQs = questionsByFile[vf.id].orEmpty()
                    val pickedInFile = remember(fileQs, selectedQuestionIds) {
                        fileQs.count { it.id in selectedQuestionIds }
                    }
                    val slotLabel = slotLabelForFile(vf)
                    val isModelTest = vf.category == VaultCategory.MODEL_TEST.name
                    val hasSelections = pickedInFile > 0

                    Surface(
                        color = if (hasSelections) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (hasSelections) 1.5.dp else 1.dp,
                            color = if (hasSelections) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = fileQs.isNotEmpty()) {
                                browsingFile = vf
                            }
                            .testTag("remix_file_card_${vf.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Surface(
                                color = if (hasSelections) MaterialTheme.colorScheme.primary
                                else if (isModelTest) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (hasSelections) {
                                        Text(
                                            text = "$pickedInFile",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Checklist,
                                            contentDescription = null,
                                            tint = if (isModelTest) MaterialTheme.colorScheme.onTertiaryContainer
                                            else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = if (isModelTest) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = slotLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "দিন ${vf.dayNumber.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = vf.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hasSelections) {
                                        "নির্বাচিত: $pickedInFile / ${fileQs.size}টি প্রশ্ন • পরিবর্তন করতে ট্যাপ করুন"
                                    } else {
                                        "মোট ${fileQs.size}টি প্রশ্ন • অপশনসহ দেখে সিলেক্ট করতে ট্যাপ করুন"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasSelections) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = "প্রশ্ন দেখুন ও সিলেক্ট করুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Launch Bar (Universal Timer Rule applied!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ফাইল: $selectedFileCount টি • সিলেক্টেড: $totalPicked টি",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (totalPicked > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timerRuleHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = displayDuration,
                        onValueChange = { raw ->
                            customDuration = raw.filter(Char::isDigit).take(3).ifEmpty { null }
                        },
                        label = { Text("মিনিট") },
                        placeholder = { Text(autoDuration.takeIf { it > 0 }?.toString() ?: "0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(86.dp)
                    )
                    Button(
                        onClick = {
                            if (chosenQuestions.isNotEmpty()) {
                                val finalPool = if (shuffle) chosenQuestions.shuffled() else chosenQuestions
                                val title = if (selectedFileCount == 1) {
                                    "${strictFiles.firstOrNull { it.id == chosenQuestions.first().vaultFileId }?.title ?: "মিক্স"} (${finalPool.size}টি)"
                                } else {
                                    "সিলেক্টেড মিক্স পরীক্ষা ($selectedFileCount ফাইল • ${finalPool.size}টি)"
                                }
                                val durationMin = displayDuration.toIntOrNull()?.coerceIn(1, 300)
                                    ?: appConfig.examDurationMinutes(finalPool.size)
                                onLaunchExam(
                                    title,
                                    finalPool,
                                    Subject.MIXED,
                                    durationMin,
                                    shuffle
                                )
                            }
                        },
                        enabled = totalPicked > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("start_qb_mt_remix_exam_btn")
                    ) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "মিক্সড পরীক্ষা শুরু ($totalPicked টি)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Browse-and-Select view for a single Question Bank / Model Test inside Random Mix Sector.
 * Shows FULL questions WITH all 4 options (A, B, C, D), real underlines, and passages (before/after).
 * STRICTLY selection only — NO exam button, NO practice button inside this view.
 */
@Composable
private fun RemixFileQuestionSelectView(
    file: VaultFile,
    fileQuestions: List<Question>,
    selectedIds: Set<String>,
    onToggleQuestion: (String) -> Unit,
    onSelectMany: (Set<String>) -> Unit,
    onDeselectMany: (Set<String>) -> Unit,
    onDone: () -> Unit
) {
    val layout = remember(fileQuestions) {
        computeSectionedPaperLayout(fileQuestions, preserveExplicitSectionNum = true)
    }
    val labels = listOf("A", "B", "C", "D")
    val fileIds = remember(fileQuestions) { fileQuestions.map { it.id }.toSet() }
    val selectedInFileCount = remember(fileIds, selectedIds) { fileIds.count { it in selectedIds } }

    var activeSectionKey by remember { mutableStateOf<String?>(null) }
    val sectionChips = remember(fileQuestions) {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        fileQuestions.forEach { q ->
            val rawSec = q.sectionTag().orEmpty().ifBlank { q.subject }
            val key = QuestionMarkup.canonicalSectionKey(rawSec, q.subject)
            val titleBn = QuestionMarkup.sectionDisplayTitleBn(rawSec.ifBlank { q.subject })
            val existing = counts[key]
            counts[key] = titleBn to ((existing?.second ?: 0) + 1)
        }
        counts
    }
    val visibleEntries = remember(layout, activeSectionKey) {
        if (activeSectionKey == null) layout.entries
        else layout.entries.filter { it.sectionKey == activeSectionKey }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Selection controls (NO exam/practice button)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.testTag("remix_file_select_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "তালিকায় ফিরুন")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "শুধু সিলেক্ট মোড • নির্বাচিত: $selectedInFileCount / ${fileQuestions.size}টি প্রশ্ন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (sectionChips.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = activeSectionKey == null,
                            onClick = { activeSectionKey = null },
                            label = { Text("সব (${fileQuestions.size})") },
                            modifier = Modifier.height(48.dp)
                        )
                        sectionChips.forEach { (key, info) ->
                            FilterChip(
                                selected = activeSectionKey == key,
                                onClick = { activeSectionKey = if (activeSectionKey == key) null else key },
                                label = { Text("${info.first} (${info.second})") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = { onSelectMany(visibleEntries.map { it.question.id }.toSet()) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("remix_select_all_in_file_btn")
                    ) { Text("সব সিলেক্ট", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onDeselectMany(visibleEntries.map { it.question.id }.toSet()) },
                        modifier = Modifier.height(48.dp)
                    ) { Text("সিলেকশন বাতিল", style = MaterialTheme.typography.labelSmall) }
                    listOf(10, 20, 30, 40).forEach { n ->
                        if (visibleEntries.size >= n) {
                            TextButton(
                                onClick = {
                                    onDeselectMany(visibleEntries.map { it.question.id }.toSet())
                                    onSelectMany(visibleEntries.shuffled().take(n).map { it.question.id }.toSet())
                                },
                                modifier = Modifier.height(48.dp)
                            ) { Text("র‍্যান্ডম ${n}টি") }
                        }
                    }
                }
            }
        }

        // Full verbatim questions WITH all 4 options (A-D) — selection checkbox only!
        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(visibleEntries, key = { it.question.id }) { entry ->
                val q = entry.question
                val isSelected = q.id in selectedIds
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entry.isFirstInSection && (layout.hasMultipleSections || entry.sectionTitleBn != "সমন্বিত")) {
                        SubjectSectionHeader(
                            sectionTitleBn = entry.sectionTitleBn,
                            count = entry.sectionCount,
                            sectionNumber = entry.sectionIndex + 1,
                            totalSections = layout.sections.size
                        )
                    }

                    if (entry.passage.isNotBlank() && entry.passagePosition != "after") {
                        PassageCard(
                            passageTitle = entry.passageTitle,
                            passage = entry.passage,
                            initiallyExpanded = entry.isFirstOfPassage,
                            compactLabel = if (entry.isFirstOfPassage) null else "একই প্যাসেজ / উদ্দীপক দেখুন"
                        )
                    }

                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleQuestion(q.id) }
                            .testTag("remix_select_q_${q.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleQuestion(q.id) }
                                )
                                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                                    RichQuestionText(
                                        text = "${entry.numberInSection}. ${entry.stem}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        underlineColor = MaterialTheme.colorScheme.primary
                                    )
                                    val meta = buildList {
                                        add(entry.sectionTitleBn)
                                        if (q.isElectiveTagged()) add("ঐচ্ছিক")
                                        if (q.topic.isNotBlank()) add(q.topic)
                                    }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (entry.passage.isNotBlank() && entry.passagePosition == "after") {
                                PassageCard(
                                    passageTitle = entry.passageTitle,
                                    passage = entry.passage,
                                    initiallyExpanded = entry.isFirstOfPassage,
                                    compactLabel = if (entry.isFirstOfPassage) null else "একই প্যাসেজ / উদ্দীপক দেখুন"
                                )
                            }

                            // Full 4 Options (A, B, C, D) shown verbatim — no exam/practice reveal!
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, bottom = 4.dp)
                            ) {
                                q.options().forEachIndexed { optIdx, optText ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            ) {
                                                Text(
                                                    text = labels.getOrElse(optIdx) { "?" },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            RichQuestionText(
                                                text = optText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                underlineColor = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Done Selecting bar (NO exam/practice button inside this file view!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(50.dp)
                    .testTag("remix_done_selecting_btn")
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "সিলেকশন সম্পন্ন ($selectedInFileCount টি বাছাইকৃত)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
