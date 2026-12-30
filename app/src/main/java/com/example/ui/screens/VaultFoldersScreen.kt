package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStudyConfig
import com.example.data.model.Chittagong20DayPlan
import com.example.data.model.PlanTaskKind
import com.example.data.model.PlanTaskSpec
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.data.model.SessionMode
import com.example.data.model.StudyPlanProgressSnapshot
import com.example.data.model.Subject
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.JsonAiPromptCard
import com.example.ui.components.JsonAiPromptDialog
import com.example.ui.components.PromptDistributionPreset
import com.example.ui.components.RichQuestionText
import com.example.ui.components.SubjectSectionHeader
import com.example.ui.components.computeSectionedPaperLayout
import com.example.ui.components.copyAiJsonPrompt
import com.example.ui.components.copyQuestionsFullJsonToClipboard
import com.example.ui.components.readFullClipboardText
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TOTAL_VAULT_DAYS = Chittagong20DayPlan.TOTAL_DAYS

private fun taskSlotPrefix(task: PlanTaskSpec): String =
    "slot_d${task.dayNumber}_${task.unitCode.lowercase()}_${task.slotCode}"

internal fun slotLabelForFile(file: VaultFile): String {
    val exact = Chittagong20DayPlan.findTaskByExactTitle(file.title)
    if (exact != null) return "${exact.unitCode}-${exact.shortBadge}"
    val unit = Chittagong20DayPlan.resolveFileUnitCode(file)
    val fn = file.fileName.lowercase()
    return when {
        fn.contains("qb1") -> "$unit-QB1"
        fn.contains("qb2") -> "$unit-QB2"
        fn.contains("mt1") -> "$unit-MT1"
        fn.contains("mt2") -> "$unit-MT2"
        file.category == VaultCategory.MODEL_TEST.name -> "$unit-MT"
        else -> "$unit-QB"
    }
}

private data class PickerFolderTarget(
    val title: String,
    val dayNumber: Int,
    val subjectFilter: Subject?,
    val specificVaultFileId: String? = null
)

@Composable
fun VaultFoldersTab(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    isAdmin: Boolean,
    currentUserId: String,
    onUploadToSlot: (
        slotPrefix: String,
        slotTitle: String,
        category: VaultCategory,
        dayNumber: Int,
        fileName: String,
        bytes: ByteArray,
        replaceExistingFileId: String?,
        publishOrg: Boolean
    ) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onLaunchFolderExam: (
        title: String,
        fixedQuestions: List<Question>,
        dayNumber: Int,
        subject: Subject,
        durationMin: Int,
        mode: SessionMode,
        shuffle: Boolean
    ) -> Unit,
    appConfig: AppStudyConfig = AppStudyConfig(),
    studyPlanProgress: StudyPlanProgressSnapshot = StudyPlanProgressSnapshot(),
    onToggleTaskCompleted: (taskKey: String, completed: Boolean) -> Unit = { _, _ -> }
) {
    val qbMtVaultFiles = remember(vaultFiles) {
        vaultFiles.filter { it.isQbOrMtOnly() }
    }

    var enteredRootFolder by remember { mutableStateOf(false) }
    var selectedPlanDay by remember { mutableStateOf<Int?>(null) }
    var pickerTarget by remember { mutableStateOf<PickerFolderTarget?>(null) }
    var showCrossRemix by remember { mutableStateOf(false) }

    val activePlanDay = selectedPlanDay
    val picker = pickerTarget

    when {
        showCrossRemix -> {
            BackHandler { showCrossRemix = false }
            QbMtCrossRemixView(
                allQuestions = questions,
                qbMtVaultFiles = qbMtVaultFiles,
                appConfig = appConfig,
                onBack = { showCrossRemix = false },
                onLaunchExam = { title, selectedQs, subject, durMin, shuffle ->
                    onLaunchFolderExam(
                        title,
                        selectedQs,
                        0,
                        subject,
                        durMin,
                        SessionMode.EXAM,
                        shuffle
                    )
                }
            )
        }
        picker != null -> {
            BackHandler { pickerTarget = null }
            FolderQuestionPickerView(
                target = picker,
                allQuestions = questions,
                vaultFiles = qbMtVaultFiles,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                appConfig = appConfig,
                onDeleteVaultFile = { fileId ->
                    onDeleteVaultFile(fileId)
                    pickerTarget = null
                },
                onBack = { pickerTarget = null },
                onLaunchExam = { title, selectedQs, durMin, shuffle ->
                    onLaunchFolderExam(
                        title,
                        selectedQs,
                        picker.dayNumber,
                        picker.subjectFilter ?: Subject.MIXED,
                        durMin,
                        SessionMode.EXAM,
                        shuffle
                    )
                }
            )
        }
        activePlanDay != null -> {
            BackHandler { selectedPlanDay = null }
            PlanDaySlotsDetailView(
                selectedDay = activePlanDay,
                onSelectDay = { selectedPlanDay = it },
                questions = questions,
                vaultFiles = qbMtVaultFiles,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                studyPlanProgress = studyPlanProgress,
                onToggleTaskCompleted = onToggleTaskCompleted,
                onBack = { selectedPlanDay = null },
                onUploadToSlot = onUploadToSlot,
                onDeleteVaultFile = onDeleteVaultFile,
                onOpenSlotQuestions = { task, file ->
                    pickerTarget = PickerFolderTarget(
                        title = task?.exactTitle ?: file.title,
                        dayNumber = activePlanDay,
                        subjectFilter = null,
                        specificVaultFileId = file.id
                    )
                },
                onOpenCombinedSubject = { sub ->
                    val label = if (sub == null) "সব বিষয় (মোট)" else "${sub.labelBn} (মোট)"
                    val daySpec = Chittagong20DayPlan.dayFor(activePlanDay)
                    pickerTarget = PickerFolderTarget(
                        title = "${daySpec?.dayLabel ?: "Day $activePlanDay"} • $label",
                        dayNumber = activePlanDay,
                        subjectFilter = sub,
                        specificVaultFileId = null
                    )
                },
                onLaunchExactTask = { task, file, mode ->
                    val exactPool = questions
                        .filter { it.vaultFileId == file.id }
                        .sortedWith(
                            compareBy<Question> { it.sequenceIndex() }
                                .thenBy { it.createdAt?.seconds ?: 0L }
                                .thenBy { it.id }
                        )
                    onLaunchFolderExam(
                        task.exactTitle,
                        exactPool,
                        task.dayNumber,
                        Subject.fromRaw(file.subject),
                        appConfig.examDurationMinutes(exactPool.size),
                        mode,
                        false
                    )
                }
            )
        }
        enteredRootFolder -> {
            BackHandler { enteredRootFolder = false }
            Sequential20DayHubView(
                questions = questions,
                vaultFiles = qbMtVaultFiles,
                studyPlanProgress = studyPlanProgress,
                onBack = { enteredRootFolder = false },
                onSelectDay = { day -> selectedPlanDay = day },
                onOpenCrossRemix = { showCrossRemix = true }
            )
        }
        else -> {
            QbMtRootFolderView(
                questions = questions,
                vaultFiles = qbMtVaultFiles,
                studyPlanProgress = studyPlanProgress,
                onEnterRootFolder = { enteredRootFolder = true },
                onOpenCrossRemix = { showCrossRemix = true }
            )
        }
    }
}

@Composable
private fun QbMtRootFolderView(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    studyPlanProgress: StudyPlanProgressSnapshot,
    onEnterRootFolder: () -> Unit,
    onOpenCrossRemix: () -> Unit
) {
    var showPromptDialog by remember { mutableStateOf(false) }

    val allQbMtFileIds = remember(vaultFiles) { vaultFiles.map { it.id }.toSet() }
    val totalQbMtMcqs = remember(questions, allQbMtFileIds) {
        questions.count { it.vaultFileId in allQbMtFileIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "qb_mt_root_folder_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onEnterRootFolder() }
                    .testTag("vault_root_qb_mt_folder")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(58.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (vaultFiles.isNotEmpty()) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                                    contentDescription = "প্রশ্ন ব্যাংক ও মডেল টেস্ট",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "প্রশ্ন ব্যাংক ও মডেল টেস্ট",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Day 01 – Day 20 ধারাবাহিক সূচি (B ও D ইউনিট)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${vaultFiles.size}টি ফাইল • মোট $totalQbMtMcqs MCQ • ${studyPlanProgress.overallPercent}% সম্পন্ন",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "২০ দিনের সূচি",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Day 01–10: B ইউনিট • Day 11–20: D ইউনিট",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "প্রতিদিন ৪টি টাস্ক",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "প্রশ্নব্যাংক (২টি) + মডেল টেস্ট (২টি)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "২০ দিনের ফোল্ডার খুলুন →",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item(key = "qb_mt_remix_shortcut") {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenCrossRemix() }
                    .testTag("open_qb_mt_remix_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Shuffle,
                                contentDescription = "মিক্স পরীক্ষা",
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "এলোমেলো মিক্স পরীক্ষা (শুধু QB ও MT)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${vaultFiles.size}টি ফাইল • $totalQbMtMcqs MCQ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item(key = "qb_mt_prompt_guide") {
            JsonAiPromptCard(
                onOpenGuide = { showPromptDialog = true },
                defaultPreset = PromptDistributionPreset.PDF_EXACT
            )
        }
    }

    if (showPromptDialog) {
        JsonAiPromptDialog(
            initialPreset = PromptDistributionPreset.PDF_EXACT,
            onDismiss = { showPromptDialog = false }
        )
    }
}

@Composable
private fun Sequential20DayHubView(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    studyPlanProgress: StudyPlanProgressSnapshot,
    onBack: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onOpenCrossRemix: () -> Unit
) {
    val allQbMtFileIds = remember(vaultFiles) { vaultFiles.map { it.id }.toSet() }
    val totalQbMtMcqs = remember(questions, allQbMtFileIds) {
        questions.count { it.vaultFileId in allQbMtFileIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "seq_hub_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("vault_root_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "মূল ফোল্ডারে ফিরুন"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "প্রশ্ন ব্যাংক ও মডেল টেস্ট",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Day 01 – Day 20 • ${studyPlanProgress.totalCompletedTasks}/${Chittagong20DayPlan.TOTAL_TASKS} টাস্ক • $totalQbMtMcqs MCQ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(Chittagong20DayPlan.days, key = { "vault_plan_day_${it.dayNumber}" }) { daySpec ->
            val (slotMap, extraFiles) = remember(vaultFiles, daySpec.dayNumber) {
                Chittagong20DayPlan.mapFilesToPlanDay(daySpec, vaultFiles)
            }
            val dayIds = remember(slotMap, extraFiles) {
                (slotMap.values + extraFiles).map { it.id }.toSet()
            }
            val dayMcqs = remember(questions, dayIds) {
                questions.count { it.vaultFileId in dayIds }
            }
            val isUnitD = daySpec.unitCode == "D"
            val dayDoneCount = studyPlanProgress.dayCompletedCount(daySpec.dayNumber)
            val dayPct = studyPlanProgress.dayProgressPercent(daySpec.dayNumber)
            val isDayDone = studyPlanProgress.isDayCompleted(daySpec.dayNumber)

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.3.dp,
                    if (isDayDone) MaterialTheme.colorScheme.primary
                    else if (isUnitD) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectDay(daySpec.dayNumber) }
                    .testTag("vault_plan_day_${daySpec.dayNumber}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = if (isUnitD) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = daySpec.dayLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = daySpec.unitLabelBn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnitD) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isDayDone) "Day Completed ✓" else "$dayDoneCount/৪ ($dayPct%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDayDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (dayPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    daySpec.tasks.forEach { task ->
                        val hasFile = slotMap[task.slotCode] != null
                        val isTaskDone = studyPlanProgress.isCompleted(task.taskKey)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (task.kind == PlanTaskKind.MODEL_TEST) Icons.Outlined.Quiz else Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = task.kind.labelBn,
                                tint = if (task.kind == PlanTaskKind.MODEL_TEST) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = task.exactTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = when {
                                    isTaskDone -> "✓"
                                    hasFile -> "প্রস্তুত"
                                    else -> "খালি"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isTaskDone || hasFile) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${slotMap.size}/৪ সেট • $dayMcqs MCQ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "ফোল্ডার খুলুন →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnitD) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item(key = "units_hub_remix_btn") {
            OutlinedButton(
                onClick = onOpenCrossRemix,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("সব দিন থেকে এলোমেলো মিক্স পরীক্ষা")
            }
        }
    }
}

@Composable
private fun PlanDaySlotsDetailView(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    isAdmin: Boolean,
    currentUserId: String,
    studyPlanProgress: StudyPlanProgressSnapshot,
    onToggleTaskCompleted: (taskKey: String, completed: Boolean) -> Unit,
    onBack: () -> Unit,
    onUploadToSlot: (String, String, VaultCategory, Int, String, ByteArray, String?, Boolean) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onOpenSlotQuestions: (PlanTaskSpec?, VaultFile) -> Unit,
    onOpenCombinedSubject: (Subject?) -> Unit,
    onLaunchExactTask: (PlanTaskSpec, VaultFile, SessionMode) -> Unit
) {
    val dayNumber = selectedDay.coerceIn(1, TOTAL_VAULT_DAYS)
    val daySpec = Chittagong20DayPlan.dayFor(dayNumber) ?: Chittagong20DayPlan.days.first()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingSlotTarget by remember { mutableStateOf<Pair<PlanTaskSpec, String?>?>(null) }
    var pasteSlotTarget by remember { mutableStateOf<Pair<PlanTaskSpec, String?>?>(null) }
    var confirmDeleteFile by remember { mutableStateOf<VaultFile?>(null) }
    var showPromptDialog by remember { mutableStateOf(false) }
    var publishOrg by remember { mutableStateOf(isAdmin) }

    val isUnitD = daySpec.unitCode == "D"
    val (slotMap, extraFiles) = remember(vaultFiles, daySpec) {
        Chittagong20DayPlan.mapFilesToPlanDay(daySpec, vaultFiles)
    }
    val activeIds = remember(slotMap, extraFiles) {
        (slotMap.values + extraFiles).map { it.id }.toSet()
    }
    val dayQuestions = remember(questions, activeIds) {
        questions.filter { it.vaultFileId in activeIds }
    }

    val bnCount = remember(dayQuestions) { dayQuestions.count { Subject.fromRaw(it.subject) == Subject.BANGLA } }
    val enCount = remember(dayQuestions) { dayQuestions.count { Subject.fromRaw(it.subject) == Subject.ENGLISH } }
    val gkCount = remember(dayQuestions) { dayQuestions.count { Subject.fromRaw(it.subject) == Subject.GK } }
    val otherCount = remember(dayQuestions) { dayQuestions.count { Subject.fromRaw(it.subject) == Subject.MIXED } }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = pendingSlotTarget
        pendingSlotTarget = null
        if (uri != null && target != null) {
            scope.launch {
                val (name, bytes) = withContext(Dispatchers.IO) {
                    var resolved = "questions.json"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) resolved = c.getString(0) ?: resolved
                    }
                    val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    resolved to data
                }
                if (bytes.isNotEmpty()) {
                    onUploadToSlot(
                        taskSlotPrefix(target.first),
                        target.first.exactTitle,
                        target.first.vaultCategory,
                        dayNumber,
                        name,
                        bytes,
                        target.second,
                        publishOrg
                    )
                }
            }
        }
    }

    @Composable
    fun TaskSlotCard(task: PlanTaskSpec) {
        val file = slotMap[task.slotCode]
        val slotQuestions = if (file == null) emptyList() else questions.filter { it.vaultFileId == file.id }
        val canDelete = file != null && (isAdmin || (file.createdBy == currentUserId && file.visibility != "org"))
        val isCompleted = studyPlanProgress.isCompleted(task.taskKey)

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.2.dp,
                if (file != null || isCompleted) {
                    if (isUnitD) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                } else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { onToggleTaskCompleted(task.taskKey, !isCompleted) }) {
                            Icon(
                                if (isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isCompleted) "সম্পন্ন" else "সম্পন্ন চিহ্নিত করুন",
                                tint = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (task.kind == PlanTaskKind.MODEL_TEST) Icons.Outlined.Quiz else Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = task.kind.labelBn,
                            tint = if (task.kind == PlanTaskKind.MODEL_TEST) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = task.exactTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (file != null) {
                                    val sBn = slotQuestions.count { Subject.fromRaw(it.subject) == Subject.BANGLA }
                                    val sEn = slotQuestions.count { Subject.fromRaw(it.subject) == Subject.ENGLISH }
                                    val sGk = slotQuestions.count { Subject.fromRaw(it.subject) == Subject.GK }
                                    val sOther = slotQuestions.count { Subject.fromRaw(it.subject) == Subject.MIXED }
                                    buildString {
                                        append("${slotQuestions.size}টি প্রশ্ন • বাংলা $sBn • EN $sEn • GK $sGk")
                                        if (sOther > 0) append(" • অন্যান্য $sOther")
                                    }
                                } else "JSON / CSV / TXT / PDF আপলোড করুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = if (task.kind == PlanTaskKind.MODEL_TEST) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${task.unitCode}-${task.shortBadge}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (file == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingSlotTarget = task to null
                                filePicker.launch(arrayOf("application/json", "text/csv", "text/plain", "application/pdf", "*/*"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("slot_upload_file_${task.taskKey}")
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("JSON আপলোড", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { pasteSlotTarget = task to null },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("slot_paste_json_${task.taskKey}")
                        ) {
                            Icon(Icons.Outlined.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("JSON পেস্ট", maxLines = 1)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchExactTask(task, file, SessionMode.EXAM) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("slot_exam_${task.taskKey}")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("হুবহু পরীক্ষা", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onOpenSlotQuestions(task, file) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্রশ্ন দেখুন", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    copyQuestionsFullJsonToClipboard(context, task.exactTitle, slotQuestions)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("slot_copy_json_${task.taskKey}")
                            ) {
                                Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("পুরা JSON কপি", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (canDelete) {
                                OutlinedButton(
                                    onClick = { confirmDeleteFile = file },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .height(48.dp)
                                        .testTag("slot_delete_${task.taskKey}")
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "ডিলিট করুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "ডিলিট",
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    pendingSlotTarget = task to file.id
                                    filePicker.launch(arrayOf("application/json", "text/csv", "text/plain", "application/pdf", "*/*"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("slot_replace_file_${task.taskKey}")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ফাইল বদলান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { pasteSlotTarget = task to file.id },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("slot_replace_paste_${task.taskKey}")
                            ) {
                                Icon(Icons.Outlined.TextSnippet, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("নতুন পেস্ট", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "day_unit_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("vault_unit_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "২০ দিনের তালিকায় ফিরুন")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${daySpec.dayLabel} (${daySpec.unitLabelBn})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append("চট্টগ্রাম বিশ্ববিদ্যালয় • মোট: ${dayQuestions.size} • বাংলা: $bnCount • EN: $enCount • GK: $gkCount")
                            if (otherCount > 0) append(" • অন্যান্য: $otherCount")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "unit_day_selector_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "দিন নির্বাচন করুন (Day 01 – Day 20)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Chittagong20DayPlan.days.forEach { dSpec ->
                        val (dMap, _) = Chittagong20DayPlan.mapFilesToPlanDay(dSpec, vaultFiles)
                        val dFilled = dMap.size
                        FilterChip(
                            selected = dSpec.dayNumber == dayNumber,
                            onClick = { onSelectDay(dSpec.dayNumber) },
                            label = {
                                Text(
                                    text = if (dFilled > 0) "${dSpec.dayLabel} ($dFilled)" else dSpec.dayLabel,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("plan_day_chip_${dSpec.dayNumber}")
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            item(key = "day_admin_org_toggle") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = publishOrg, onCheckedChange = { publishOrg = it })
                    }
                }
            }
        }

        item(key = "unit_slots_section_title") {
            Text(
                text = "${daySpec.dayLabel} — ৪টি নির্ধারিত টাস্ক (${daySpec.unitLabelBn})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(daySpec.tasks, key = { it.taskKey }) { task ->
            TaskSlotCard(task)
        }

        item(key = "ai_json_prompt_card") {
            JsonAiPromptCard(
                onOpenGuide = { showPromptDialog = true },
                defaultPreset = if (isUnitD) PromptDistributionPreset.UNIT_D_100 else PromptDistributionPreset.UNIT_B_100
            )
        }

        item(key = "combined_title") {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "মোট বিষয়ভিত্তিক ফোল্ডার (${daySpec.dayLabel})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "combined_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CombinedSubjectCard(
                        title = "বাংলা (মোট)",
                        count = bnCount,
                        onClick = { onOpenCombinedSubject(Subject.BANGLA) },
                        modifier = Modifier.weight(1f).testTag("combined_bangla_day_$dayNumber")
                    )
                    CombinedSubjectCard(
                        title = "English (মোট)",
                        count = enCount,
                        onClick = { onOpenCombinedSubject(Subject.ENGLISH) },
                        modifier = Modifier.weight(1f).testTag("combined_english_day_$dayNumber")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CombinedSubjectCard(
                        title = "সাধারণ জ্ঞান (মোট)",
                        count = gkCount,
                        onClick = { onOpenCombinedSubject(Subject.GK) },
                        modifier = Modifier.weight(1f).testTag("combined_gk_day_$dayNumber")
                    )
                    CombinedSubjectCard(
                        title = "সব বিষয় একত্রে",
                        count = dayQuestions.size,
                        onClick = { onOpenCombinedSubject(null) },
                        isHighlight = true,
                        modifier = Modifier.weight(1f).testTag("combined_all_day_$dayNumber")
                    )
                }
            }
        }

        if (extraFiles.isNotEmpty()) {
            item(key = "extra_files_title") {
                Text(
                    text = "অতিরিক্ত / পুরোনো ফাইল (${extraFiles.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(extraFiles, key = { it.id }) { ef ->
                val efQs = questions.filter { it.vaultFileId == ef.id }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ef.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${efQs.size} টি প্রশ্ন • ${slotLabelForFile(ef)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onOpenSlotQuestions(null, ef) }, modifier = Modifier.height(48.dp)) {
                                Text("দেখুন")
                            }
                            TextButton(
                                onClick = { copyQuestionsFullJsonToClipboard(context, ef.title, efQs) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("JSON কপি")
                            }
                            if (isAdmin || (ef.createdBy == currentUserId && ef.visibility != "org")) {
                                TextButton(
                                    onClick = { confirmDeleteFile = ef },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("extra_delete_${ef.id}")
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "ডিলিট করুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("ডিলিট", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pasteTarget = pasteSlotTarget
    if (pasteTarget != null) {
        SlotJsonPasteDialog(
            title = pasteTarget.first.exactTitle,
            isUnitD = isUnitD,
            onDismiss = { pasteSlotTarget = null },
            onSaveJson = { rawJson ->
                onUploadToSlot(
                    taskSlotPrefix(pasteTarget.first),
                    pasteTarget.first.exactTitle,
                    pasteTarget.first.vaultCategory,
                    dayNumber,
                    "pasted.json",
                    rawJson.toByteArray(Charsets.UTF_8),
                    pasteTarget.second,
                    publishOrg
                )
                pasteSlotTarget = null
            }
        )
    }

    if (showPromptDialog) {
        JsonAiPromptDialog(
            initialPreset = if (isUnitD) PromptDistributionPreset.UNIT_D_100 else PromptDistributionPreset.UNIT_B_100,
            onDismiss = { showPromptDialog = false }
        )
    }

    val deleteTarget = confirmDeleteFile
    if (deleteTarget != null) {
        val deleteQCount = questions.count { it.vaultFileId == deleteTarget.id }
            .takeIf { it > 0 } ?: deleteTarget.questionCount.toInt()
        DeleteVaultFileConfirmDialog(
            fileTitle = deleteTarget.title,
            questionCount = deleteQCount,
            onDismiss = { confirmDeleteFile = null },
            onConfirmDelete = {
                onDeleteVaultFile(deleteTarget.id)
                confirmDeleteFile = null
            }
        )
    }
}

@Composable
private fun CombinedSubjectCard(
    title: String,
    count: Int,
    onClick: () -> Unit,
    isHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isHighlight) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isHighlight) MaterialTheme.colorScheme.secondary
            else if (count > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = count > 0) { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$count টি MCQ",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (count > 0) "সিলেক্ট ও পরীক্ষা →" else "ফাইল আপলোড করুন",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FolderQuestionPickerView(
    target: PickerFolderTarget,
    allQuestions: List<Question>,
    vaultFiles: List<VaultFile>,
    isAdmin: Boolean,
    currentUserId: String,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onDeleteVaultFile: (String) -> Unit,
    onBack: () -> Unit,
    onLaunchExam: (title: String, selectedQuestions: List<Question>, durationMin: Int, shuffle: Boolean) -> Unit
) {
    val fileMap = remember(vaultFiles) { vaultFiles.associateBy { it.id } }
    val specificFile = remember(target.specificVaultFileId, fileMap) {
        target.specificVaultFileId?.let { fileMap[it] }
    }
    val canDeleteSpecificFile = specificFile != null &&
        (isAdmin || (specificFile.createdBy == currentUserId && specificFile.visibility != "org"))
    var showConfirmDeleteSpecific by remember { mutableStateOf(false) }

    val dayActiveIds = remember(vaultFiles, target.dayNumber) {
        val daySpec = Chittagong20DayPlan.dayFor(target.dayNumber)
        vaultFiles
            .filter { vf ->
                if (daySpec != null) Chittagong20DayPlan.fileBelongsToPlanDay(vf, daySpec)
                else vf.dayNumber.toInt() == target.dayNumber
            }
            .map { it.id }
            .toSet()
    }

    val baseQuestions = remember(allQuestions, target, dayActiveIds) {
        val raw = if (target.specificVaultFileId != null) {
            allQuestions.filter { it.vaultFileId == target.specificVaultFileId }
        } else {
            val inDay = allQuestions.filter { it.vaultFileId in dayActiveIds }
            if (target.subjectFilter == null) inDay
            else inDay.filter { Subject.fromRaw(it.subject) == target.subjectFilter }
        }
        raw.sortedWith(
            compareBy<Question> { it.sequenceIndex() }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.id }
        )
    }

    val topics = remember(baseQuestions) {
        baseQuestions.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val sourceLabels = remember(baseQuestions, fileMap) {
        baseQuestions.mapNotNull { q -> fileMap[q.vaultFileId]?.let { slotLabelForFile(it) } }.distinct().sorted()
    }

    val baseLayout = remember(baseQuestions) {
        computeSectionedPaperLayout(baseQuestions, preserveExplicitSectionNum = true)
    }

    val sectionChips = remember(baseQuestions) {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        baseQuestions.forEach { q ->
            val rawSec = q.sectionTag().orEmpty().ifBlank { q.subject }
            val key = QuestionMarkup.canonicalSectionKey(rawSec, q.subject)
            val titleBn = QuestionMarkup.sectionDisplayTitleBn(rawSec.ifBlank { q.subject })
            val existing = counts[key]
            counts[key] = titleBn to ((existing?.second ?: 0) + 1)
        }
        counts
    }

    var activeSectionKey by remember { mutableStateOf<String?>(null) }
    var activeTopic by remember { mutableStateOf<String?>(null) }
    var activeSource by remember { mutableStateOf<String?>(null) }
    var selectedElectiveKey by remember(baseLayout.hasDUnitElectives) {
        mutableStateOf(baseLayout.electiveSections.firstOrNull()?.key)
    }
    var selectedIds by remember(baseQuestions, baseLayout.hasDUnitElectives) {
        mutableStateOf(
            if (baseLayout.hasDUnitElectives && baseLayout.electiveSections.size >= 2) {
                val firstElec = baseLayout.electiveSections.first().key
                baseLayout.entries
                    .filter { e ->
                        val secInfo = baseLayout.sections.getOrNull(e.sectionIndex)
                        secInfo?.isElective != true || e.sectionKey == firstElec
                    }
                    .map { it.question.id }
                    .toSet()
            } else {
                baseQuestions.map { it.id }.toSet()
            }
        )
    }
    var shuffle by remember { mutableStateOf(target.specificVaultFileId == null) }
    var durationText by remember(selectedIds.size, appConfig) {
        mutableStateOf(
            if (selectedIds.isEmpty()) "0"
            else appConfig.examDurationMinutes(selectedIds.size).toString()
        )
    }

    val visibleQuestions = remember(baseQuestions, activeSectionKey, activeTopic, activeSource, fileMap) {
        baseQuestions.filter { q ->
            val rawSec = q.sectionTag().orEmpty().ifBlank { q.subject }
            val key = QuestionMarkup.canonicalSectionKey(rawSec, q.subject)
            val okSubject = activeSectionKey == null || key == activeSectionKey
            val okTopic = activeTopic == null || q.topic.trim().equals(activeTopic, ignoreCase = true)
            val okSource = activeSource == null || fileMap[q.vaultFileId]?.let { slotLabelForFile(it) } == activeSource
            okSubject && okTopic && okSource
        }
    }
    val visibleLayout = remember(visibleQuestions) {
        computeSectionedPaperLayout(visibleQuestions, preserveExplicitSectionNum = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + filters
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("মোট: ${baseQuestions.size} • দেখাচ্ছে: ${visibleQuestions.size} • নির্বাচিত: ${selectedIds.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canDeleteSpecificFile) {
                        TextButton(
                            onClick = { showConfirmDeleteSpecific = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("picker_delete_file_btn")
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("ডিলিট", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // D-Unit Elective Selector ("ঐচ্ছিক বিষয় বাছুন — যেকোনো ১টি")
                if (baseLayout.hasDUnitElectives && baseLayout.electiveSections.size >= 2) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ডি-ইউনিট ঐচ্ছিক বিষয় বাছুন (যেকোনো ১টি):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                baseLayout.electiveSections.forEach { elec ->
                                    val isChosen = selectedElectiveKey == elec.key
                                    FilterChip(
                                        selected = isChosen,
                                        onClick = {
                                            selectedElectiveKey = elec.key
                                            activeSectionKey = null
                                            selectedIds = baseLayout.entries
                                                .filter { e ->
                                                    val secInfo = baseLayout.sections.getOrNull(e.sectionIndex)
                                                    secInfo?.isElective != true || e.sectionKey == elec.key
                                                }
                                                .map { it.question.id }
                                                .toSet()
                                        },
                                        label = { Text("${elec.titleBn} (${elec.count})") },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("dunit_elective_${elec.key.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic extensible section chips (বাংলা, ইংরেজি, বিশ্লেষণ দক্ষতা, গণিত, অর্থনীতি, সাধারণ জ্ঞান, custom...)
                if (sectionChips.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(
                            selected = activeSectionKey == null,
                            onClick = { activeSectionKey = null },
                            label = { Text("সব বিষয় (${baseQuestions.size})") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("picker_subject_all")
                        )
                        sectionChips.forEach { (key, info) ->
                            val (titleBn, cnt) = info
                            FilterChip(
                                selected = activeSectionKey == key,
                                onClick = {
                                    val next = if (activeSectionKey == key) null else key
                                    activeSectionKey = next
                                    if (next != null) {
                                        selectedIds = baseQuestions
                                            .filter { q ->
                                                val rs = q.sectionTag().orEmpty().ifBlank { q.subject }
                                                QuestionMarkup.canonicalSectionKey(rs, q.subject) == next
                                            }
                                            .map { it.id }
                                            .toSet()
                                    } else {
                                        selectedIds = baseQuestions.map { it.id }.toSet()
                                    }
                                },
                                label = { Text("$titleBn ($cnt)") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("picker_subject_${key.lowercase()}")
                            )
                        }
                    }
                }

                if (sourceLabels.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(
                            selected = activeSource == null,
                            onClick = { activeSource = null },
                            label = { Text("সব ফাইল") },
                            modifier = Modifier.height(48.dp)
                        )
                        sourceLabels.forEach { src ->
                            FilterChip(
                                selected = activeSource == src,
                                onClick = { activeSource = if (activeSource == src) null else src },
                                label = { Text(src) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                if (topics.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(
                            selected = activeTopic == null,
                            onClick = { activeTopic = null },
                            label = { Text("সব টপিক") },
                            modifier = Modifier.height(48.dp)
                        )
                        topics.forEach { t ->
                            FilterChip(
                                selected = activeTopic == t,
                                onClick = { activeTopic = if (activeTopic == t) null else t },
                                label = { Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = { selectedIds = selectedIds + visibleQuestions.map { it.id } },
                        modifier = Modifier.height(48.dp)
                    ) { Text("সব সিলেক্ট", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { selectedIds = emptySet() },
                        modifier = Modifier.height(48.dp)
                    ) { Text("বাতিল", style = MaterialTheme.typography.labelSmall) }
                    listOf(20, 30, 35, 40, 50).forEach { n ->
                        if (visibleQuestions.size >= n) {
                            TextButton(
                                onClick = {
                                    // Preserve original PDF order when picking a fixed slice from a single file
                                    val picked = if (target.specificVaultFileId != null) {
                                        visibleQuestions.take(n)
                                    } else {
                                        visibleQuestions.shuffled().take(n)
                                    }
                                    selectedIds = picked.map { it.id }.toSet()
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("picker_pick_$n")
                            ) { Text("${n}টি") }
                        }
                    }
                }
            }
        }

        if (visibleQuestions.isEmpty()) {
            Box(modifier = Modifier.weight(1f).padding(16.dp)) {
                BengaliEmptyState(
                    icon = Icons.Outlined.Quiz,
                    title = "এই ফোল্ডারে এখনো কোনো প্রশ্ন নেই",
                    subtitle = "আগের স্ক্রিনে প্রশ্নব্যাংক ১, ২ অথবা মডেল টেস্ট ১, ২ এ JSON আপলোড করুন। টপিকভিত্তিক AI পরীক্ষা এখানে যুক্ত হয় না।"
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(visibleLayout.entries, key = { it.question.id }) { entry ->
                    val q = entry.question
                    val checked = q.id in selectedIds
                    val srcLbl = fileMap[q.vaultFileId]?.let { slotLabelForFile(it) } ?: "FILE"
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (entry.isFirstInSection && (visibleLayout.hasMultipleSections || entry.sectionTitleBn != "সমন্বিত")) {
                            SubjectSectionHeader(
                                sectionTitleBn = entry.sectionTitleBn,
                                count = entry.sectionCount,
                                sectionNumber = entry.sectionIndex + 1,
                                totalSections = visibleLayout.sections.size
                            )
                        }
                        Surface(
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedIds = if (checked) selectedIds - q.id else selectedIds + q.id
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selectedIds = if (c) selectedIds + q.id else selectedIds - q.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                                    RichQuestionText(
                                        text = "${entry.numberInSection}. ${entry.stem}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        underlineColor = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = buildList {
                                            add(srcLbl)
                                            add(entry.sectionTitleBn)
                                            if (q.isElectiveTagged()) add("ঐচ্ছিক")
                                            if (entry.passage.isNotBlank()) {
                                                add(if (entry.passagePosition == "after") "প্যাসেজ (পরে)" else "প্যাসেজ")
                                            }
                                            if (q.topic.isNotBlank()) add(q.topic)
                                        }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Launch Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                    label = { Text("মিনিট") },
                    singleLine = true,
                    modifier = Modifier.width(86.dp)
                )
                Button(
                    onClick = {
                        val chosen = baseQuestions.filter { it.id in selectedIds }
                        onLaunchExam(
                            target.title,
                            chosen,
                            durationText.toIntOrNull()?.coerceIn(1, 300) ?: 30,
                            shuffle
                        )
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("folder_picker_start_exam_btn")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("পরীক্ষা শুরু (${selectedIds.size}টি)", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }

    if (showConfirmDeleteSpecific && specificFile != null) {
        DeleteVaultFileConfirmDialog(
            fileTitle = specificFile.title,
            questionCount = baseQuestions.size.takeIf { it > 0 } ?: specificFile.questionCount.toInt(),
            onDismiss = { showConfirmDeleteSpecific = false },
            onConfirmDelete = {
                showConfirmDeleteSpecific = false
                onDeleteVaultFile(specificFile.id)
            }
        )
    }
}

@Composable
private fun SlotJsonPasteDialog(
    title: String,
    isUnitD: Boolean = false,
    onDismiss: () -> Unit,
    onSaveJson: (String) -> Unit
) {
    val context = LocalContext.current
    var rawJson by remember { mutableStateOf("") }
    val trimmed = rawJson.removePrefix("\uFEFF").trim()
    val looksLikeJson = trimmed.startsWith("[") || trimmed.startsWith("{") || trimmed.contains("```")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title — JSON পেস্ট") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val pasted = readFullClipboardText(context)
                            if (pasted.isNotBlank()) {
                                rawJson = pasted
                                Toast.makeText(
                                    context,
                                    "পুরো টেক্সট পেস্ট হয়েছে (${pasted.length} অক্ষর)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "ক্লিপবোর্ডে কোনো টেক্সট পাওয়া যায়নি",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("slot_json_paste_clipboard_btn")
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("পেস্ট করুন", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { copyAiJsonPrompt(context, isUnitD = isUnitD, multiPdfMode = true) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("slot_json_copy_prompt_btn")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI কমান্ড", maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("প্রশ্নব্যাংক / মডেল টেস্ট JSON টেক্সট") },
                    placeholder = { Text("উপরের \"পেস্ট করুন\" বাটনে চাপ দিন") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slot_json_text_field")
                )

                if (rawJson.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (looksLikeJson) "JSON পাওয়া গেছে • ${rawJson.length} অক্ষর"
                            else "সতর্কতা: JSON [ বা { দিয়ে শুরু হওয়া উচিত",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (looksLikeJson) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { rawJson = "" },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("মুছুন")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveJson(rawJson) },
                enabled = rawJson.isNotBlank(),
                modifier = Modifier.testTag("slot_json_save_btn")
            ) {
                Text("আপলোড ও সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
internal fun DeleteVaultFileConfirmDialog(
    fileTitle: String,
    questionCount: Int,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ফাইল ডিলিট করবেন?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "\"$fileTitle\"",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "এই ফাইল এবং এর সাথে থাকা $questionCount টি প্রশ্ন স্থায়ীভাবে মুছে যাবে। এরপর আপনি চাইলে আবার নতুন সঠিক JSON আপলোড বা পেস্ট করে সেভ করতে পারবেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_vault_file_btn")
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("হ্যাঁ, ডিলিট করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
