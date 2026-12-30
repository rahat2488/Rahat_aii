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
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Chittagong20DayPlan
import com.example.data.model.PlanDaySpec
import com.example.data.model.PlanTaskKind
import com.example.data.model.PlanTaskSpec
import com.example.data.model.Question
import com.example.data.model.SessionMode
import com.example.data.model.StudyPlanProgressSnapshot
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.ui.components.JsonAiPromptDialog
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.components.PromptDistributionPreset
import com.example.ui.components.UnitExamJsonGuideCard
import com.example.ui.components.UnitExamJsonPasteDialog
import com.example.ui.components.UnitExamQuestionsManageDialog
import com.example.ui.components.buildJsonTemplateOnly
import com.example.ui.components.copyAiJsonPrompt
import com.example.ui.components.copyQuestionsFullJsonToClipboard
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MonoFontFamily

@Composable
fun UnitExamFoldersScreen(
    vaultFiles: List<VaultFile>,
    questions: List<Question>,
    onLaunchSession: (title: String, pool: List<Question>, mode: SessionMode, dayNumber: Int, shuffled: Boolean) -> Unit,
    onOpenLegacyUploadVault: () -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isAdmin: Boolean = false,
    studyPlanProgress: StudyPlanProgressSnapshot = StudyPlanProgressSnapshot(),
    activeSessionTitles: Set<String> = emptySet(),
    onToggleTaskCompleted: (taskKey: String, completed: Boolean) -> Unit = { _, _ -> },
    onSavePastedJson: (
        unitCode: String,
        dayNumber: Int,
        slotCode: String,
        category: VaultCategory,
        title: String,
        rawJson: String,
        replaceFileId: String?,
        publishOrg: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, onDone -> onDone(false) },
    onDeleteVaultFile: (String) -> Unit = {},
    onDeleteMultipleVaultFiles: (List<String>) -> Unit = {},
    onDeleteQuestion: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedDayNumber by remember { mutableStateOf<Int?>(null) }
    var selectedDaysMulti by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedFileIdsMulti by remember { mutableStateOf<Set<String>>(emptySet()) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var questionLimit by remember { mutableIntStateOf(0) } // 0 = All
    var showPromptDialogPreset by remember { mutableStateOf<PromptDistributionPreset?>(null) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteDialogInitialUnit by remember { mutableStateOf("B") }
    var pasteDialogInitialDay by remember { mutableIntStateOf(1) }
    var pasteDialogInitialSlot by remember { mutableStateOf("qb1") }
    var pasteDialogReplaceFileId by remember { mutableStateOf<String?>(null) }
    var quickLaunchTask by remember { mutableStateOf<Pair<PlanTaskSpec, List<Question>>?>(null) }
    var manageQuestionsFile by remember { mutableStateOf<VaultFile?>(null) }
    var confirmDeleteFile by remember { mutableStateOf<VaultFile?>(null) }
    var confirmDeleteDayFiles by remember { mutableStateOf<List<VaultFile>?>(null) }

    BackHandler {
        if (selectedDayNumber != null) {
            selectedDayNumber = null
            selectedFileIdsMulti = emptySet()
        } else {
            onBack()
        }
    }

    val qbMtFiles = remember(vaultFiles) {
        vaultFiles.filter { it.isQbOrMtOnly() }
    }
    val questionsByVault = remember(questions) {
        questions.filter { it.vaultFileId.isNotBlank() }.groupBy { it.vaultFileId }
    }

    val dayMappedData = remember(qbMtFiles) {
        Chittagong20DayPlan.days.associate { daySpec ->
            daySpec.dayNumber to Chittagong20DayPlan.mapFilesToPlanDay(daySpec, qbMtFiles)
        }
    }

    val orphanLegacyFiles = remember(qbMtFiles) {
        qbMtFiles.filter { file ->
            Chittagong20DayPlan.days.none { daySpec ->
                Chittagong20DayPlan.fileBelongsToPlanDay(file, daySpec)
            }
        }
    }

    val allQbMtQuestions = remember(qbMtFiles, questionsByVault) {
        qbMtFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }
    }

    fun applyLimit(pool: List<Question>): List<Question> {
        val shuffled = pool.shuffled()
        return if (questionLimit > 0) shuffled.take(questionLimit) else shuffled
    }

    fun openPasteForSlot(unitCode: String, day: Int, slotCode: String = "qb1", replaceId: String? = null) {
        val safeDay = day.coerceIn(1, Chittagong20DayPlan.TOTAL_DAYS)
        pasteDialogInitialUnit = Chittagong20DayPlan.unitCodeForPlanDay(safeDay)
        pasteDialogInitialDay = safeDay
        pasteDialogInitialSlot = slotCode
        pasteDialogReplaceFileId = replaceId
        showPasteDialog = true
    }

    fun copyUnitCommand(unitCode: String, day: Int? = null, slotCode: String? = null) {
        val resolvedDay = day?.coerceIn(1, Chittagong20DayPlan.TOTAL_DAYS)
        val resolvedUnit = if (resolvedDay != null) Chittagong20DayPlan.unitCodeForPlanDay(resolvedDay) else unitCode
        val isD = resolvedUnit == "D"
        val unitLabel = if (isD) "D ইউনিট" else "B ইউনিট"
        val taskSpec = if (resolvedDay != null && !slotCode.isNullOrBlank()) {
            Chittagong20DayPlan.taskFor(resolvedDay, slotCode)
        } else null
        val slotLower = slotCode?.lowercase().orEmpty()
        val setTypeCode = if (slotLower.startsWith("mt")) "MT" else "QB"
        val extraRule = buildString {
            if (resolvedDay != null) {
                append("লক্ষ্য ফোল্ডার: Day ${resolvedDay.toString().padStart(2, '0')} ($unitLabel)")
                if (taskSpec != null) append(" → ${taskSpec.exactTitle}")
                append("।\n")
                append("- \"unit\": \"$resolvedUnit\", \"dayNumber\": $resolvedDay, \"setType\": \"$setTypeCode\", \"fileName\": \"slot_d${resolvedDay}_${resolvedUnit.lowercase()}_${slotLower.ifBlank { "qb1" }}__paper.json\" ব্যবহার করবে।\n")
            }
            append("- আউটপুটে মোট ঠিক ১০০টি প্রশ্ন থাকবে (PDF অনুযায়ী বাংলা/ইংরেজি/সাধারণ জ্ঞানের সংখ্যা কম-বেশি হতে পারে যেমন ৩০/৩০/৪০ বা ৩৫/৩৫/৩০ বা ২৫/৩৫/৪০; যেভাবেই থাকুক PDF-এর A-to-Z সবগুলো প্রশ্ন হুবহু রাখবে)।\n")
            append("- প্রশ্ন কখনোই এলোমেলো (shuffle) করবে না—PDF-এর ১ম থেকে শেষ প্রশ্ন পর্যন্ত হুবহু একই ক্রমে দেবে।\n")
            append("- ইংরেজি প্রশ্নগুলো আমার দেওয়া Rules PDF ও Memorizing Part PDF-এর সাথে মিলিয়ে কমন উৎস উল্লেখ করবে; কমন না পড়লে ও বাংলা/সাধারণ জ্ঞান নিজের মতো করে গভীর বাংলা ব্যাখ্যা দেবে।")
        }
        copyAiJsonPrompt(
            context = context,
            banglaCount = null,
            englishCount = null,
            gkCount = null,
            analyticalCount = null,
            mathCount = null,
            economicsCount = null,
            isUnitD = isD,
            multiPdfMode = true,
            customExtraRules = extraRule
        )
    }

    fun copyUnitTemplate(unitCode: String) {
        val isD = unitCode == "D"
        copyTextToClipboard(
            context = context,
            label = "JSON Template ($unitCode Unit)",
            text = buildJsonTemplateOnly(isUnitD = isD, multiPdfMode = false),
            toastMessage = "$unitCode ইউনিট JSON টেমপ্লেট কপি হয়েছে!"
        )
    }

    showPromptDialogPreset?.let { preset ->
        JsonAiPromptDialog(
            initialPreset = preset,
            onDismiss = { showPromptDialogPreset = null }
        )
    }

    if (showPasteDialog) {
        UnitExamJsonPasteDialog(
            initialUnitCode = pasteDialogInitialUnit,
            initialDay = pasteDialogInitialDay,
            initialSlotCode = pasteDialogInitialSlot,
            initialReplaceFileId = pasteDialogReplaceFileId,
            existingFilesInUnitDay = { _, day ->
                val daySpec = Chittagong20DayPlan.dayFor(day)
                if (daySpec != null) {
                    qbMtFiles.filter { Chittagong20DayPlan.fileBelongsToPlanDay(it, daySpec) }
                } else emptyList()
            },
            isAdmin = isAdmin,
            onCopyPromptCommand = { u, d, s -> copyUnitCommand(u, d, s) },
            onSave = onSavePastedJson,
            onDismiss = { showPasteDialog = false }
        )
    }

    quickLaunchTask?.let { (task, pool) ->
        val isDone = studyPlanProgress.isCompleted(task.taskKey)
        AlertDialog(
            onDismissRequest = { quickLaunchTask = null },
            title = {
                Text(
                    text = task.exactTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "মোট ${pool.size}টি প্রশ্ন প্রস্তুত আছে। কোন মোডে শুরু করতে চান?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            quickLaunchTask = null
                            onLaunchSession(task.exactTitle, pool, SessionMode.PRACTICE, task.dayNumber, false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_launch_practice_${task.taskKey}")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্র্যাকটিস শুরু করুন (মূল ক্রম)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            quickLaunchTask = null
                            onLaunchSession(task.exactTitle, pool, SessionMode.EXAM, task.dayNumber, false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_launch_exam_${task.taskKey}")
                    ) {
                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("OMR পরীক্ষা দিন", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            quickLaunchTask = null
                            onToggleTaskCompleted(task.taskKey, !isDone)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(
                            if (isDone) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isDone) "অসম্পন্ন হিসেবে চিহ্নিত করুন" else "সম্পন্ন (Completed ✓) চিহ্নিত করুন")
                    }
                    TextButton(
                        onClick = {
                            quickLaunchTask = null
                            selectedDayNumber = task.dayNumber
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("দিন ফোল্ডার ও JSON ম্যানেজ খুলুন →")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { quickLaunchTask = null }) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }

    manageQuestionsFile?.let { file ->
        val pool = questionsByVault[file.id].orEmpty()
        UnitExamQuestionsManageDialog(
            file = file,
            questions = pool,
            onCopyAllJson = {
                copyQuestionsFullJsonToClipboard(context, file.title.ifBlank { file.fileName }, pool)
            },
            onDeleteQuestion = onDeleteQuestion,
            onDeleteEntireFile = { onDeleteVaultFile(file.id) },
            onDismiss = { manageQuestionsFile = null }
        )
    }

    confirmDeleteFile?.let { file ->
        val count = questionsByVault[file.id]?.size ?: 0
        AlertDialog(
            onDismissRequest = { confirmDeleteFile = null },
            title = { Text("JSON ফাইল ডিলিট করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "\"${file.title.ifBlank { file.fileName }}\" এবং এর ভেতরের $count টি প্রশ্ন স্থায়ীভাবে মুছে যাবে।",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVaultFile(file.id)
                        selectedFileIdsMulti = selectedFileIdsMulti - file.id
                        confirmDeleteFile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal, contentColor = CleanWhite),
                    modifier = Modifier.testTag("confirm_delete_vault_file_btn")
                ) {
                    Text("হ্যাঁ, ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFile = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    confirmDeleteDayFiles?.let { filesToDelete ->
        val totalQs = filesToDelete.sumOf { questionsByVault[it.id]?.size ?: 0 }
        AlertDialog(
            onDismissRequest = { confirmDeleteDayFiles = null },
            title = { Text("এই দিনের সব JSON ডিলিট করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "মোট ${filesToDelete.size}টি JSON সেট এবং $totalQs টি প্রশ্ন স্থায়ীভাবে মুছে যাবে। এটি আর ফিরিয়ে আনা যাবে না।",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMultipleVaultFiles(filesToDelete.map { it.id })
                        selectedFileIdsMulti = emptySet()
                        confirmDeleteDayFiles = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal, contentColor = CleanWhite),
                    modifier = Modifier.testTag("confirm_delete_day_all_btn")
                ) {
                    Text("সব ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDayFiles = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    val activeDaySpec = selectedDayNumber?.let { Chittagong20DayPlan.dayFor(it) }
    val headerTitle = if (activeDaySpec != null) {
        "${activeDaySpec.dayLabel} • চট্টগ্রাম বিশ্ববিদ্যালয় (${activeDaySpec.unitLabelBn})"
    } else {
        "প্রশ্ন ব্যাংক ও মডেল টেস্ট"
    }
    val headerSubtitle = if (activeDaySpec != null) {
        "৪টি নির্ধারিত টাস্ক • প্রশ্নব্যাংক (২টি) ও মডেল টেস্ট (২টি)"
    } else {
        "Day 01 – Day 20 • চট্টগ্রাম বিশ্ববিদ্যালয় B ও D ইউনিট সূচি"
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Luxury Navigation Header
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
                    onClick = {
                        if (selectedDayNumber != null) {
                            selectedDayNumber = null
                            selectedFileIdsMulti = emptySet()
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("unit_exam_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        val targetDay = activeDaySpec?.dayNumber ?: 1
                        openPasteForSlot(Chittagong20DayPlan.unitCodeForPlanDay(targetDay), targetDay, "qb1", null)
                    },
                    modifier = Modifier.testTag("unit_exam_header_paste_btn")
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = "JSON পেস্ট ও সেভ", tint = ChampagneGold)
                }
                IconButton(
                    onClick = onOpenLegacyUploadVault,
                    modifier = Modifier.testTag("unit_exam_upload_btn")
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = "ফাইল আপলোড", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Question Limit Selector Bar
            item(key = "limit_selector") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "প্রশ্ন সংখ্যা:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(0 to "সব", 20 to "২০", 40 to "৪০", 60 to "৬০", 80 to "৮০", 100 to "১০০").forEach { (lim, lbl) ->
                        FilterChip(
                            selected = questionLimit == lim,
                            onClick = { questionLimit = lim },
                            label = { Text(lbl) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // LEVEL 0 — Sequential Day 01 to Day 20 Study Plan (Unified B + D without separate division)
            if (activeDaySpec == null) {
                item(key = "study_plan_dashboard") {
                    LuxuryHeroCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .testTag("study_plan_dashboard_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "২০ দিনের স্টাডি প্ল্যান ড্যাশবোর্ড",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CleanWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "চট্টগ্রাম বিশ্ববিদ্যালয় • B ও D ইউনিট • মোট প্রশ্ন: ${allQbMtQuestions.size}টি",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ChampagneGold
                                ) {
                                    Text(
                                        text = "${studyPlanProgress.overallPercent}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MidnightNavy,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (studyPlanProgress.overallPercent / 100f).coerceIn(0f, 1f) },
                                color = ChampagneGold,
                                trackColor = CleanWhite.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "সম্পন্ন দিন: ${studyPlanProgress.totalCompletedDays}/${Chittagong20DayPlan.TOTAL_DAYS}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CleanWhite.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "সম্পন্ন টাস্ক: ${studyPlanProgress.totalCompletedTasks}/${Chittagong20DayPlan.TOTAL_TASKS}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CleanWhite.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        val pool = applyLimit(allQbMtQuestions)
                                        onLaunchSession("B + D সমন্বিত এলোমেলো পরীক্ষা", pool, SessionMode.EXAM, 0, true)
                                    },
                                    enabled = allQbMtQuestions.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = MidnightNavy
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(48.dp)
                                        .testTag("launch_bd_combined_mix")
                                ) {
                                    Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("B+D এলোমেলো", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        multiSelectMode = !multiSelectMode
                                        if (!multiSelectMode) selectedDaysMulti = emptySet()
                                    },
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(48.dp)
                                        .testTag("toggle_multi_day_btn")
                                ) {
                                    Text(
                                        text = if (multiSelectMode) "বাছাই বন্ধ" else "দিন বাছাই",
                                        color = ChampagneGold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (multiSelectMode && selectedDaysMulti.isNotEmpty()) {
                                val mixPool = selectedDaysMulti
                                    .flatMap { d ->
                                        val daySpec = Chittagong20DayPlan.dayFor(d)
                                        if (daySpec != null) qbMtFiles.filter { Chittagong20DayPlan.fileBelongsToPlanDay(it, daySpec) }
                                        else emptyList()
                                    }
                                    .flatMap { questionsByVault[it.id].orEmpty() }
                                    .distinctBy { it.id }
                                Button(
                                    onClick = {
                                        val daysLabel = selectedDaysMulti.sorted().joinToString(",")
                                        onLaunchSession("দিন ($daysLabel) সমন্বিত এলোমেলো পরীক্ষা", applyLimit(mixPool), SessionMode.EXAM, 0, true)
                                    },
                                    enabled = mixPool.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("launch_multi_day_mix_btn")
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("বাছাইকৃত ${selectedDaysMulti.size} দিনের এলোমেলো (${mixPool.size} প্রশ্ন)", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // All 20 sequential Day cards (Day 01 -> Day 20)
                items(Chittagong20DayPlan.days, key = { "plan_day_${it.dayNumber}" }) { daySpec ->
                    val mapped = dayMappedData[daySpec.dayNumber] ?: (emptyMap<String, VaultFile>() to emptyList())
                    val slotMap = mapped.first
                    val extraDayFiles = mapped.second
                    val dayFilesAll = (slotMap.values + extraDayFiles).distinctBy { it.id }
                    val dayQuestionsCount = dayFilesAll.sumOf { questionsByVault[it.id]?.size ?: 0 }
                    val dayDoneCount = studyPlanProgress.dayCompletedCount(daySpec.dayNumber)
                    val dayPct = studyPlanProgress.dayProgressPercent(daySpec.dayNumber)
                    val isDayDone = studyPlanProgress.isDayCompleted(daySpec.dayNumber)
                    val isChecked = daySpec.dayNumber in selectedDaysMulti
                    val accentColor = if (daySpec.unitCode == "D") BurgundyRoyal else MidnightNavy

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isDayDone || isChecked) 1.6.dp else 1.1.dp,
                            color = when {
                                isDayDone -> EmeraldDeep.copy(alpha = 0.7f)
                                isChecked -> ChampagneGold
                                else -> accentColor.copy(alpha = 0.35f)
                            }
                        ),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plan_day_card_${daySpec.dayNumber}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            // Day Card Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (multiSelectMode) {
                                    IconButton(
                                        onClick = {
                                            selectedDaysMulti = if (isChecked) selectedDaysMulti - daySpec.dayNumber else selectedDaysMulti + daySpec.dayNumber
                                        },
                                        modifier = Modifier.testTag("multi_day_checkbox_${daySpec.dayNumber}")
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                            contentDescription = "${daySpec.dayLabel} নির্বাচন",
                                            tint = if (isChecked) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentColor
                                ) {
                                    Text(
                                        text = daySpec.dayLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = CleanWhite,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentColor.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = daySpec.unitLabelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Spacer(Modifier.weight(1f))

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDayDone) EmeraldDeep.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = if (isDayDone) "Day Completed ✓" else "$dayDoneCount/৪ • $dayPct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDayDone) EmeraldDeep else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (dayPct / 100f).coerceIn(0f, 1f) },
                                color = if (isDayDone) EmeraldDeep else ChampagneGold,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            // 4 Verbatim Tasks in Exact Sequence (1-2: প্রশ্নব্যাংক, 3-4: মডেল টেস্ট)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                daySpec.tasks.forEach { task ->
                                    val file = slotMap[task.slotCode]
                                    val pool = if (file != null) questionsByVault[file.id].orEmpty() else emptyList()
                                    val isCompleted = studyPlanProgress.isCompleted(task.taskKey)
                                    val isInProgress = !isCompleted && (
                                        studyPlanProgress.isInProgress(task.taskKey) ||
                                            task.exactTitle in activeSessionTitles
                                        )
                                    val isModelTest = task.kind == PlanTaskKind.MODEL_TEST
                                    val kindAccent = if (isModelTest) BurgundyRoyal else MidnightNavy

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCompleted) {
                                            EmeraldDeep.copy(alpha = 0.08f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = when {
                                                isCompleted -> EmeraldDeep.copy(alpha = 0.45f)
                                                pool.isNotEmpty() -> kindAccent.copy(alpha = 0.4f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("plan_task_row_${task.taskKey}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                        ) {
                                            IconButton(
                                                onClick = { onToggleTaskCompleted(task.taskKey, !isCompleted) },
                                                modifier = Modifier.testTag("task_toggle_${task.taskKey}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                    contentDescription = if (isCompleted) "${task.exactTitle} সম্পন্ন হয়েছে" else "${task.exactTitle} সম্পন্ন চিহ্নিত করুন",
                                                    tint = if (isCompleted) EmeraldDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isModelTest) Icons.Outlined.Quiz else Icons.AutoMirrored.Outlined.MenuBook,
                                                        contentDescription = task.kind.labelBn,
                                                        tint = kindAccent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "${task.orderInDay}. ${task.kind.labelBn}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = kindAccent
                                                    )
                                                    if (pool.isNotEmpty()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = ChampagneGold.copy(alpha = 0.25f)
                                                        ) {
                                                            Text(
                                                                text = "${pool.size} Q",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                                fontWeight = FontWeight.Bold,
                                                                color = MidnightNavy,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = task.exactTitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Spacer(Modifier.width(6.dp))

                                            val actionLabel = when {
                                                isCompleted -> "Completed"
                                                isInProgress -> "Continue"
                                                else -> "Start"
                                            }
                                            Button(
                                                onClick = {
                                                    if (pool.isNotEmpty()) {
                                                        quickLaunchTask = task to pool
                                                    } else {
                                                        openPasteForSlot(daySpec.unitCode, daySpec.dayNumber, task.slotCode, file?.id)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = when {
                                                        isCompleted -> EmeraldDeep
                                                        isInProgress -> ChampagneGold
                                                        pool.isNotEmpty() -> kindAccent
                                                        else -> MaterialTheme.colorScheme.secondaryContainer
                                                    },
                                                    contentColor = when {
                                                        isCompleted -> CleanWhite
                                                        isInProgress -> MidnightNavy
                                                        pool.isNotEmpty() -> CleanWhite
                                                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                                                    }
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("task_action_${task.taskKey}")
                                            ) {
                                                Text(
                                                    text = actionLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Footer row inside Day Card: stats + Open Day Management Button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "JSON পূর্ণ: ${slotMap.size}/৪ • মোট প্রশ্ন: ${dayQuestionsCount}টি",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { selectedDayNumber = daySpec.dayNumber },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("plan_day_open_${daySpec.dayNumber}")
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ম্যানেজ / JSON", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // JSON Paste / Command / Delete Guide Card below Day 20
                item(key = "root_json_guide_card") {
                    UnitExamJsonGuideCard(
                        defaultUnitCode = null,
                        onOpenPasteDialog = {
                            openPasteForSlot("B", 1, "qb1", null)
                        },
                        onOpenCustomPromptDialog = {
                            showPromptDialogPreset = PromptDistributionPreset.PDF_EXACT
                        },
                        onCopyPromptCommand = { copyUnitCommand(it) },
                        onCopyTemplate = { copyUnitTemplate(it) },
                        initiallyExpanded = false
                    )
                }

                // Preserve any extra/legacy files (e.g., old Day 21-22 files) so user data is never lost
                if (orphanLegacyFiles.isNotEmpty()) {
                    item(key = "orphan_legacy_header") {
                        Text(
                            text = "অতিরিক্ত / পুরোনো সংরক্ষিত ফাইল (${orphanLegacyFiles.size}টি)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(orphanLegacyFiles, key = { "orphan_${it.id}" }) { file ->
                        val pool = questionsByVault[file.id].orEmpty()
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.title.ifBlank { file.fileName },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${pool.size}টি প্রশ্ন",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { confirmDeleteFile = file }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "ডিলিট", tint = BurgundyRoyal)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onLaunchSession(file.title.ifBlank { file.fileName }, pool, SessionMode.PRACTICE, file.dayNumber.toInt(), false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("প্র্যাকটিস")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLaunchSession(file.title.ifBlank { file.fileName }, pool, SessionMode.EXAM, file.dayNumber.toInt(), false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("পরীক্ষা (OMR)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // LEVEL 1 — Inside Day X: Full Details & JSON Controls for the 4 Sequential Tasks
            else {
                val day = activeDaySpec.dayNumber
                val mapped = dayMappedData[day] ?: (emptyMap<String, VaultFile>() to emptyList())
                val slotMap = mapped.first
                val extraFiles = mapped.second
                val dayFiles = (slotMap.values + extraFiles).distinctBy { it.id }
                val dayAllQuestions = dayFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }
                val dayDoneCount = studyPlanProgress.dayCompletedCount(day)
                val dayPct = studyPlanProgress.dayProgressPercent(day)

                item(key = "day_hero") {
                    LuxuryHeroCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Text(
                                text = "${activeDaySpec.dayLabel} • চট্টগ্রাম বিশ্ববিদ্যালয় (${activeDaySpec.unitLabelBn})",
                                style = MaterialTheme.typography.titleMedium,
                                color = CleanWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ফোল্ডার পূর্ণ: ${slotMap.size}/৪ • সম্পন্ন টাস্ক: $dayDoneCount/৪ ($dayPct%) • মোট প্রশ্ন: ${dayAllQuestions.size}টি",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Button(
                                onClick = {
                                    onLaunchSession("${activeDaySpec.dayLabel} (সবগুলো এলোমেলো)", applyLimit(dayAllQuestions), SessionMode.EXAM, day, true)
                                },
                                enabled = dayAllQuestions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("day_shuffle_all_btn")
                            ) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${activeDaySpec.dayLabel}-এর সবগুলো এলোমেলো পরীক্ষা", fontWeight = FontWeight.Bold)
                            }
                            if (dayFiles.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { confirmDeleteDayFiles = dayFiles },
                                    border = BorderStroke(1.dp, Color(0xFFFF8A9D)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("day_delete_all_btn")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Color(0xFFFF8A9D), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("${activeDaySpec.dayLabel}-এর সব JSON ডিলিট (${dayFiles.size}টি)", color = Color(0xFFFF8A9D), maxLines = 1)
                                }
                            }
                            if (selectedFileIdsMulti.isNotEmpty()) {
                                val customMix = dayFiles
                                    .filter { it.id in selectedFileIdsMulti }
                                    .flatMap { questionsByVault[it.id].orEmpty() }
                                    .distinctBy { it.id }
                                OutlinedButton(
                                    onClick = {
                                        onLaunchSession("${activeDaySpec.dayLabel} বাছাইকৃত (${selectedFileIdsMulti.size} সেট)", customMix, SessionMode.PRACTICE, day, false)
                                    },
                                    enabled = customMix.isNotEmpty(),
                                    border = BorderStroke(1.dp, ChampagneGold),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("বাছাইকৃত ${selectedFileIdsMulti.size}টি সেট প্র্যাকটিস (${customMix.size} প্রশ্ন)", color = CleanWhite)
                                }
                            }
                        }
                    }
                }

                items(activeDaySpec.tasks, key = { "detail_task_${it.taskKey}" }) { task ->
                    val file = slotMap[task.slotCode]
                    val pool = if (file != null) questionsByVault[file.id].orEmpty() else emptyList()
                    val checked = file != null && file.id in selectedFileIdsMulti
                    val isFilled = file != null
                    val isCompleted = studyPlanProgress.isCompleted(task.taskKey)
                    val isInProgress = !isCompleted && (
                        studyPlanProgress.isInProgress(task.taskKey) ||
                            task.exactTitle in activeSessionTitles
                        )
                    val accentColor = if (task.kind == PlanTaskKind.MODEL_TEST) BurgundyRoyal else MidnightNavy

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (checked || isFilled || isCompleted) 1.3.dp else 1.dp,
                            color = when {
                                checked -> ChampagneGold
                                isCompleted -> EmeraldDeep.copy(alpha = 0.65f)
                                isFilled -> accentColor.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        tonalElevation = if (isFilled) 2.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slot_card_${task.taskKey}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (file != null) {
                                            Modifier.clickable {
                                                selectedFileIdsMulti = if (checked) selectedFileIdsMulti - file.id else selectedFileIdsMulti + file.id
                                            }
                                        } else Modifier
                                    )
                            ) {
                                if (file != null) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedFileIdsMulti = if (checked) selectedFileIdsMulti - file.id else selectedFileIdsMulti + file.id
                                        }
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (task.kind == PlanTaskKind.MODEL_TEST) Icons.Outlined.Quiz else Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = task.kind.labelBn,
                                        tint = accentColor,
                                        modifier = Modifier.padding(end = 10.dp).size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accentColor
                                        ) {
                                            Text(
                                                text = task.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CleanWhite,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when {
                                                isCompleted -> EmeraldDeep.copy(alpha = 0.16f)
                                                isInProgress -> ChampagneGold.copy(alpha = 0.28f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ) {
                                            Text(
                                                text = when {
                                                    isCompleted -> "Completed ✓"
                                                    isInProgress -> "Continue"
                                                    else -> "Start"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    isCompleted -> EmeraldDeep
                                                    isInProgress -> MidnightNavy
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = task.exactTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isFilled) {
                                            "${pool.size}টি প্রশ্ন প্রস্তুত"
                                        } else {
                                            "এখনো JSON পেস্ট করা হয়নি"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleTaskCompleted(task.taskKey, !isCompleted) },
                                    modifier = Modifier.testTag("detail_task_toggle_${task.taskKey}")
                                ) {
                                    Icon(
                                        imageVector = if (isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (isCompleted) "সম্পন্ন হয়েছে" else "সম্পন্ন চিহ্নিত করুন",
                                        tint = if (isCompleted) EmeraldDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Row 1: Slot-Specific AI Command Copy + JSON Paste / Replace
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { copyUnitCommand(activeDaySpec.unitCode, day, task.slotCode) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("slot_cmd_${task.taskKey}")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("কমান্ড কপি", maxLines = 1)
                                }
                                Button(
                                    onClick = { openPasteForSlot(activeDaySpec.unitCode, day, task.slotCode, file?.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFilled) accentColor else ChampagneGold,
                                        contentColor = if (isFilled) CleanWhite else MidnightNavy
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(48.dp)
                                        .testTag("slot_paste_${task.taskKey}")
                                ) {
                                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isFilled) "JSON বদল" else "JSON পেস্ট", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Row 2 & 3 when filled: Practice, OMR Exam, Manage Questions, Copy JSON & Delete
                            if (file != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            onLaunchSession(task.exactTitle, pool, SessionMode.PRACTICE, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("slot_practice_${task.taskKey}")
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("প্র্যাকটিস", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLaunchSession(task.exactTitle, pool, SessionMode.EXAM, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("slot_exam_${task.taskKey}")
                                    ) {
                                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("পরীক্ষা (OMR)", maxLines = 1)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { manageQuestionsFile = file },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("manage_set_qs_${file.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("প্রশ্ন দেখুন (${pool.size})", maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (pool.isNotEmpty()) {
                                                copyQuestionsFullJsonToClipboard(context, task.exactTitle, pool)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.DataObject, contentDescription = "JSON কপি করুন")
                                    }
                                    IconButton(
                                        onClick = { confirmDeleteFile = file },
                                        modifier = Modifier.testTag("delete_vault_file_${file.id}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "${task.exactTitle} ডিলিট করুন",
                                            tint = BurgundyRoyal
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "নির্দেশনা: 'কমান্ড কপি' করে AI থেকে JSON নিন, তারপর 'JSON পেস্ট' বাটনে চাপ দিয়ে এখানে সেভ করুন।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Collapsible full JSON guide below the 4 slot cards
                item(key = "day_json_guide_card") {
                    UnitExamJsonGuideCard(
                        defaultUnitCode = activeDaySpec.unitCode,
                        onOpenPasteDialog = { openPasteForSlot(activeDaySpec.unitCode, day, "qb1") },
                        onOpenCustomPromptDialog = {
                            showPromptDialogPreset = if (activeDaySpec.unitCode == "D") {
                                PromptDistributionPreset.UNIT_D_100
                            } else {
                                PromptDistributionPreset.PDF_EXACT
                            }
                        },
                        onCopyPromptCommand = { copyUnitCommand(it, day) },
                        onCopyTemplate = { copyUnitTemplate(it) },
                        initiallyExpanded = false
                    )
                }

                // Any extra overflow/legacy sets for this day so nothing is ever hidden
                if (extraFiles.isNotEmpty()) {
                    item(key = "extra_header") {
                        Text(
                            text = "অতিরিক্ত সংরক্ষিত সেট (${extraFiles.size}টি)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(extraFiles, key = { it.id }) { file ->
                        val pool = questionsByVault[file.id].orEmpty()
                        val checked = file.id in selectedFileIdsMulti
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (checked) ChampagneGold else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedFileIdsMulti = if (checked) selectedFileIdsMulti - file.id else selectedFileIdsMulti + file.id
                                    }
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedFileIdsMulti = if (checked) selectedFileIdsMulti - file.id else selectedFileIdsMulti + file.id
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.title.ifBlank { file.fileName },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${file.category} • ${pool.size}টি প্রশ্ন",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (pool.isNotEmpty()) {
                                                copyQuestionsFullJsonToClipboard(context, file.title.ifBlank { file.fileName }, pool)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.DataObject, contentDescription = "JSON কপি করুন")
                                    }
                                    IconButton(
                                        onClick = { confirmDeleteFile = file },
                                        modifier = Modifier.testTag("delete_vault_file_${file.id}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "সেট ডিলিট করুন",
                                            tint = BurgundyRoyal
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onLaunchSession(file.title.ifBlank { file.fileName }, pool, SessionMode.PRACTICE, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("প্র্যাকটিস", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLaunchSession(file.title.ifBlank { file.fileName }, pool, SessionMode.EXAM, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("পরীক্ষা (OMR)", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { manageQuestionsFile = file },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("manage_set_qs_${file.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("প্রশ্ন দেখুন ও আলাদা ডিলিট (${pool.size}টি)", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
