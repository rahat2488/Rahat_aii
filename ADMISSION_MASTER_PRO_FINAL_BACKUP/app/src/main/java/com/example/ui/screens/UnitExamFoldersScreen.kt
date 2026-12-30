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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.model.SessionMode
import com.example.data.model.Subject
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.JsonAiPromptDialog
import com.example.ui.components.LuxuryFolderCard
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
import com.example.ui.theme.MidnightNavy

private enum class ExamHubUnit(
    val code: String,
    val titleBn: String,
    val shortBn: String,
    val subtitleBn: String,
    val accentColor: Color,
    val preset: PromptDistributionPreset
) {
    UNIT_B(
        code = "B",
        titleBn = "প্রশ্নব্যাংক ও মডেল টেস্ট — বি ইউনিট",
        shortBn = "বি ইউনিট (B Unit)",
        subtitleBn = "মোট ১০০ প্রশ্ন • PDF অনুযায়ী বাংলা, English, GK",
        accentColor = MidnightNavy,
        preset = PromptDistributionPreset.PDF_EXACT
    ),
    UNIT_D(
        code = "D",
        titleBn = "প্রশ্নব্যাংক ও মডেল টেস্ট — ডি ইউনিট",
        shortBn = "ডি ইউনিট (D Unit)",
        subtitleBn = "বাংলা ৩০ • English ৩০ • বিশ্লেষণ ২০ • ঐচ্ছিক ২০",
        accentColor = BurgundyRoyal,
        preset = PromptDistributionPreset.UNIT_D_100
    )
}

private enum class UnitDaySlot(
    val code: String,
    val shortBadge: String,
    val titleBn: String,
    val category: VaultCategory,
    val accentColor: Color
) {
    QB_1("qb1", "QB-1", "প্রশ্নব্যাংক ১", VaultCategory.QUESTION_BANK, MidnightNavy),
    QB_2("qb2", "QB-2", "প্রশ্নব্যাংক ২", VaultCategory.QUESTION_BANK, Color(0xFF1E3A5F)),
    MT_1("mt1", "MT-1", "মডেল টেস্ট ১", VaultCategory.MODEL_TEST, BurgundyRoyal),
    MT_2("mt2", "MT-2", "মডেল টেস্ট ২", VaultCategory.MODEL_TEST, Color(0xFF9A3412))
}

private fun mapFilesToDaySlots(
    unit: ExamHubUnit,
    day: Int,
    dayFiles: List<VaultFile>
): Pair<Map<UnitDaySlot, VaultFile>, List<VaultFile>> {
    val assigned = mutableMapOf<UnitDaySlot, VaultFile>()
    val remaining = dayFiles.toMutableList()
    val uCode = unit.code.lowercase()

    // 1. Exact slot_d{day}_{unit}_{slot}__ match
    UnitDaySlot.entries.forEach { slot ->
        val hit = remaining.firstOrNull { f ->
            f.fileName.lowercase().startsWith("slot_d${day}_${uCode}_${slot.code}__")
        }
        if (hit != null) {
            assigned[slot] = hit
            remaining.remove(hit)
        }
    }

    // 2. Legacy alias match matching VaultFoldersScreen.kt (B: qb1/mt1, D: qb2/mt2)
    val legacyAliases: Map<UnitDaySlot, String> = if (unit == ExamHubUnit.UNIT_D) {
        mapOf(UnitDaySlot.QB_1 to "qb2", UnitDaySlot.MT_1 to "mt2")
    } else {
        mapOf(UnitDaySlot.QB_1 to "qb1", UnitDaySlot.MT_1 to "mt1")
    }
    legacyAliases.forEach { (slot, alias) ->
        if (slot !in assigned) {
            val hit = remaining.firstOrNull { f ->
                f.fileName.lowercase().startsWith("slot_d${day}_${alias}__")
            }
            if (hit != null) {
                assigned[slot] = hit
                remaining.remove(hit)
            }
        }
    }

    // 3. Title/filename pattern hints
    UnitDaySlot.entries.forEach { slot ->
        if (slot !in assigned) {
            val hit = remaining.firstOrNull { f ->
                val fn = f.fileName.lowercase()
                val t = f.title.lowercase()
                when (slot) {
                    UnitDaySlot.QB_1 -> fn.contains("_qb1") || t.contains("প্রশ্নব্যাংক ১") || t.contains("প্রশ্ন ব্যাংক ১") || t.contains("qb-1") || t.contains("qb1")
                    UnitDaySlot.QB_2 -> fn.contains("_qb2") || t.contains("প্রশ্নব্যাংক ২") || t.contains("প্রশ্ন ব্যাংক ২") || t.contains("qb-2") || t.contains("qb2")
                    UnitDaySlot.MT_1 -> fn.contains("_mt1") || t.contains("মডেল টেস্ট ১") || t.contains("mt-1") || t.contains("mt1")
                    UnitDaySlot.MT_2 -> fn.contains("_mt2") || t.contains("মডেল টেস্ট ২") || t.contains("mt-2") || t.contains("mt2")
                }
            }
            if (hit != null) {
                assigned[slot] = hit
                remaining.remove(hit)
            }
        }
    }

    // 4. Fill remaining empty slots by matching category so older untagged files appear cleanly
    val leftover = remaining.toList()
    remaining.clear()
    leftover.forEach { file ->
        val candidates = if (file.category == VaultCategory.MODEL_TEST.name) {
            listOf(UnitDaySlot.MT_1, UnitDaySlot.MT_2)
        } else {
            listOf(UnitDaySlot.QB_1, UnitDaySlot.QB_2)
        }
        val openSlot = candidates.firstOrNull { it !in assigned }
        if (openSlot != null) {
            assigned[openSlot] = file
        } else {
            remaining.add(file)
        }
    }

    return assigned to remaining
}

private fun fileBelongsToUnit(file: VaultFile, unit: ExamHubUnit): Boolean {
    val fn = file.fileName.lowercase()
    val title = file.title.lowercase()
    return when (unit) {
        ExamHubUnit.UNIT_D -> {
            Regex("_d_(qb|mt)").containsMatchIn(fn) ||
                Regex("_d\\d+_d_").containsMatchIn(fn) ||
                (Regex("slot_d\\d+_(qb2|mt2)__").containsMatchIn(fn) && !fn.contains("_b_")) ||
                fn.contains("d_unit") || fn.contains("unit_d") ||
                title.contains("ডি ইউনিট") || title.contains("d unit") || title.contains("d-unit")
        }
        ExamHubUnit.UNIT_B -> {
            if (fileBelongsToUnit(file, ExamHubUnit.UNIT_D)) return false
            true
        }
    }
}

private fun dayOfVaultFile(file: VaultFile): Int {
    if (file.dayNumber in 1..22) return file.dayNumber.toInt()
    val match = Regex("slot_d(\\d+)_").find(file.fileName.lowercase())
    return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 22) ?: 0
}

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
    var selectedUnit by remember { mutableStateOf<ExamHubUnit?>(null) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var selectedDaysMulti by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedFileIdsMulti by remember { mutableStateOf<Set<String>>(emptySet()) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var questionLimit by remember { mutableIntStateOf(0) } // 0 = All
    var showPromptDialogUnit by remember { mutableStateOf<ExamHubUnit?>(null) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteDialogInitialUnit by remember { mutableStateOf("B") }
    var pasteDialogInitialDay by remember { mutableIntStateOf(1) }
    var pasteDialogInitialSlot by remember { mutableStateOf("qb1") }
    var pasteDialogReplaceFileId by remember { mutableStateOf<String?>(null) }
    var manageQuestionsFile by remember { mutableStateOf<VaultFile?>(null) }
    var confirmDeleteFile by remember { mutableStateOf<VaultFile?>(null) }
    var confirmDeleteDayFiles by remember { mutableStateOf<List<VaultFile>?>(null) }

    BackHandler {
        when {
            selectedDay != null -> {
                selectedDay = null
                selectedFileIdsMulti = emptySet()
            }
            selectedUnit != null -> {
                selectedUnit = null
                selectedDaysMulti = emptySet()
                multiSelectMode = false
            }
            else -> onBack()
        }
    }

    val qbMtFiles = remember(vaultFiles) {
        vaultFiles.filter { it.isQbOrMtOnly() }
    }
    val questionsByVault = remember(questions) {
        questions.filter { it.vaultFileId.isNotBlank() }.groupBy { it.vaultFileId }
    }

    val unitBFiles = remember(qbMtFiles) { qbMtFiles.filter { fileBelongsToUnit(it, ExamHubUnit.UNIT_B) } }
    val unitDFiles = remember(qbMtFiles) { qbMtFiles.filter { fileBelongsToUnit(it, ExamHubUnit.UNIT_D) } }

    val unitBQuestions = remember(unitBFiles, questionsByVault) {
        unitBFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }
    }
    val unitDQuestions = remember(unitDFiles, questionsByVault) {
        unitDFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }
    }
    val combinedBdQuestions = remember(unitBQuestions, unitDQuestions) {
        (unitBQuestions + unitDQuestions).distinctBy { it.id }
    }

    fun applyLimit(pool: List<Question>): List<Question> {
        val shuffled = pool.shuffled()
        return if (questionLimit > 0) shuffled.take(questionLimit) else shuffled
    }

    fun openPasteForSlot(unitCode: String, day: Int, slotCode: String = "qb1", replaceId: String? = null) {
        pasteDialogInitialUnit = unitCode
        pasteDialogInitialDay = day.coerceIn(1, 22)
        pasteDialogInitialSlot = slotCode
        pasteDialogReplaceFileId = replaceId
        showPasteDialog = true
    }

    fun copyUnitCommand(unitCode: String, day: Int? = null, slotCode: String? = null) {
        val isD = unitCode == "D"
        val unitLabel = if (isD) "D ইউনিট" else "B ইউনিট"
        val slotLabel = when (slotCode?.lowercase()) {
            "qb1" -> "প্রশ্নব্যাংক ১ (QB-1)"
            "qb2" -> "প্রশ্নব্যাংক ২ (QB-2)"
            "mt1" -> "মডেল টেস্ট ১ (MT-1)"
            "mt2" -> "মডেল টেস্ট ২ (MT-2)"
            else -> null
        }
        val slotLower = slotCode?.lowercase().orEmpty()
        val setTypeCode = if (slotLower.startsWith("mt")) "MT" else "QB"
        val extraRule = buildString {
            if (day != null && day in 1..22) {
                append("লক্ষ্য ফোল্ডার: $unitLabel → দিন $day")
                if (slotLabel != null) append(" → $slotLabel")
                append("।\n")
                append("- \"unit\": \"$unitCode\", \"dayNumber\": $day, \"setType\": \"$setTypeCode\", \"fileName\": \"slot_d${day}_${unitCode.lowercase()}_${slotLower.ifBlank { "qb1" }}__paper.json\" ব্যবহার করবে।\n")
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

    showPromptDialogUnit?.let { unit ->
        JsonAiPromptDialog(
            initialPreset = unit.preset,
            onDismiss = { showPromptDialogUnit = null }
        )
    }

    if (showPasteDialog) {
        UnitExamJsonPasteDialog(
            initialUnitCode = pasteDialogInitialUnit,
            initialDay = pasteDialogInitialDay,
            initialSlotCode = pasteDialogInitialSlot,
            initialReplaceFileId = pasteDialogReplaceFileId,
            existingFilesInUnitDay = { unitCode, day ->
                val list = if (unitCode == "D") unitDFiles else unitBFiles
                list.filter { dayOfVaultFile(it) == day }
            },
            isAdmin = isAdmin,
            onCopyPromptCommand = { u, d, s -> copyUnitCommand(u, d, s) },
            onSave = onSavePastedJson,
            onDismiss = { showPasteDialog = false }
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

    val headerTitle = when {
        selectedDay != null && selectedUnit != null -> "${selectedUnit!!.shortBn} • দিন $selectedDay"
        selectedUnit != null -> selectedUnit!!.shortBn
        else -> "প্রশ্নব্যাংক ও মডেল টেস্ট"
    }
    val headerSubtitle = when {
        selectedDay != null -> "প্রতিটি ফোল্ডারে PDF-এর মূল ক্রমে প্র্যাকটিস ও OMR পরীক্ষা"
        selectedUnit != null -> "দিন ১–২২ ফোল্ডার • একাধিক দিন বাছাই করে এলোমেলো পরীক্ষা"
        else -> "বি ইউনিট ও ডি ইউনিট আলাদা ফোল্ডার + B+D সমন্বিত এলোমেলো পরীক্ষা"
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
                        when {
                            selectedDay != null -> {
                                selectedDay = null
                                selectedFileIdsMulti = emptySet()
                            }
                            selectedUnit != null -> {
                                selectedUnit = null
                                selectedDaysMulti = emptySet()
                                multiSelectMode = false
                            }
                            else -> onBack()
                        }
                    },
                    modifier = Modifier.testTag("unit_exam_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(headerTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(headerSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(
                    onClick = {
                        pasteDialogInitialUnit = selectedUnit?.code ?: "B"
                        pasteDialogInitialDay = selectedDay ?: 1
                        showPasteDialog = true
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
            // Limit Selector Bar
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

            // LEVEL 0 — Root: Two separate folders (B Unit & D Unit) + Combined B+D Random Mix
            if (selectedUnit == null) {
                item(key = "root_hero") {
                    LuxuryHeroCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Text(
                                text = "সমন্বিত এলোমেলো পরীক্ষা (B + D)",
                                style = MaterialTheme.typography.titleMedium,
                                color = CleanWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "B ইউনিট: ${unitBQuestions.size} প্রশ্ন • D ইউনিট: ${unitDQuestions.size} প্রশ্ন • মোট: ${combinedBdQuestions.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Button(
                                onClick = {
                                    val pool = applyLimit(combinedBdQuestions)
                                    onLaunchSession("B + D সমন্বিত এলোমেলো পরীক্ষা", pool, SessionMode.EXAM, 0, true)
                                },
                                enabled = combinedBdQuestions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = MidnightNavy
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("launch_bd_combined_mix")
                            ) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("B + D একসাথে এলোমেলো পরীক্ষা", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item(key = "folder_unit_b") {
                    LuxuryFolderCard(
                        title = ExamHubUnit.UNIT_B.titleBn,
                        subtitle = "${ExamHubUnit.UNIT_B.subtitleBn} • ${unitBFiles.size} ফাইল",
                        tabLabel = "UNIT B FOLDER",
                        badge = "${unitBQuestions.size} Q",
                        accentColor = ExamHubUnit.UNIT_B.accentColor,
                        icon = Icons.Outlined.AccountBalance,
                        progress = if (unitBFiles.isNotEmpty()) (unitBFiles.size / 88f).coerceIn(0f, 1f) else 0f,
                        highlightBorder = true,
                        onClick = { selectedUnit = ExamHubUnit.UNIT_B },
                        modifier = Modifier.fillMaxWidth().testTag("folder_unit_b")
                    )
                }

                item(key = "unit_b_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onLaunchSession("পুরো B ইউনিট এলোমেলো পরীক্ষা", applyLimit(unitBQuestions), SessionMode.EXAM, 0, true)
                            },
                            enabled = unitBQuestions.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পুরো B এলোমেলো", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showPromptDialogUnit = ExamHubUnit.UNIT_B },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("prompt_unit_b_btn")
                        ) {
                            Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("B JSON প্রম্পট", maxLines = 1)
                        }
                    }
                }

                item(key = "folder_unit_d") {
                    LuxuryFolderCard(
                        title = ExamHubUnit.UNIT_D.titleBn,
                        subtitle = "${ExamHubUnit.UNIT_D.subtitleBn} • ${unitDFiles.size} ফাইল",
                        tabLabel = "UNIT D FOLDER",
                        badge = "${unitDQuestions.size} Q",
                        accentColor = ExamHubUnit.UNIT_D.accentColor,
                        icon = Icons.Outlined.Folder,
                        progress = if (unitDFiles.isNotEmpty()) (unitDFiles.size / 88f).coerceIn(0f, 1f) else 0f,
                        highlightBorder = true,
                        onClick = { selectedUnit = ExamHubUnit.UNIT_D },
                        modifier = Modifier.fillMaxWidth().testTag("folder_unit_d")
                    )
                }

                item(key = "unit_d_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onLaunchSession("পুরো D ইউনিট এলোমেলো পরীক্ষা", applyLimit(unitDQuestions), SessionMode.EXAM, 0, true)
                            },
                            enabled = unitDQuestions.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পুরো D এলোমেলো", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showPromptDialogUnit = ExamHubUnit.UNIT_D },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("prompt_unit_d_btn")
                        ) {
                            Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("D JSON প্রম্পট", maxLines = 1)
                        }
                    }
                }

                item(key = "root_json_guide_card") {
                    UnitExamJsonGuideCard(
                        defaultUnitCode = null,
                        onOpenPasteDialog = {
                            pasteDialogInitialUnit = "B"
                            pasteDialogInitialDay = 1
                            showPasteDialog = true
                        },
                        onOpenCustomPromptDialog = { showPromptDialogUnit = ExamHubUnit.UNIT_B },
                        onCopyPromptCommand = { copyUnitCommand(it) },
                        onCopyTemplate = { copyUnitTemplate(it) },
                        initiallyExpanded = true
                    )
                }
            }
            // LEVEL 1 — Inside Unit B or Unit D: Day 1..22 tabbed folders + multi-select random mix
            else if (selectedDay == null) {
                val unit = selectedUnit!!
                val activeUnitFiles = if (unit == ExamHubUnit.UNIT_B) unitBFiles else unitDFiles
                val activeUnitPool = if (unit == ExamHubUnit.UNIT_B) unitBQuestions else unitDQuestions
                val filesByDay = activeUnitFiles.groupBy { dayOfVaultFile(it) }

                item(key = "unit_hero") {
                    LuxuryHeroCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Text(unit.titleBn, style = MaterialTheme.typography.titleMedium, color = CleanWhite, fontWeight = FontWeight.Bold)
                            Text(
                                text = "মোট ফাইল: ${activeUnitFiles.size} • মোট প্রশ্ন: ${activeUnitPool.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onLaunchSession("পুরো ${unit.shortBn} এলোমেলো", applyLimit(activeUnitPool), SessionMode.EXAM, 0, true)
                                    },
                                    enabled = activeUnitPool.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("পুরো ইউনিট", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        multiSelectMode = !multiSelectMode
                                        if (!multiSelectMode) selectedDaysMulti = emptySet()
                                    },
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_multi_day_btn")
                                ) {
                                    Text(if (multiSelectMode) "বাছাই বন্ধ" else "দিন বাছাই", color = ChampagneGold, maxLines = 1)
                                }
                            }
                            if (multiSelectMode && selectedDaysMulti.isNotEmpty()) {
                                val mixPool = selectedDaysMulti
                                    .flatMap { d -> filesByDay[d].orEmpty() }
                                    .flatMap { questionsByVault[it.id].orEmpty() }
                                    .distinctBy { it.id }
                                Button(
                                    onClick = {
                                        val daysLabel = selectedDaysMulti.sorted().joinToString(",")
                                        onLaunchSession("${unit.shortBn} দিন ($daysLabel) এলোমেলো", applyLimit(mixPool), SessionMode.EXAM, 0, true)
                                    },
                                    enabled = mixPool.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("বাছাইকৃত ${selectedDaysMulti.size} দিনের এলোমেলো পরীক্ষা (${mixPool.size} প্রশ্ন)")
                                }
                            }
                        }
                    }
                }

                item(key = "unit_json_guide_card") {
                    UnitExamJsonGuideCard(
                        defaultUnitCode = unit.code,
                        onOpenPasteDialog = {
                            pasteDialogInitialUnit = unit.code
                            pasteDialogInitialDay = 1
                            showPasteDialog = true
                        },
                        onOpenCustomPromptDialog = { showPromptDialogUnit = unit },
                        onCopyPromptCommand = { copyUnitCommand(it) },
                        onCopyTemplate = { copyUnitTemplate(it) },
                        initiallyExpanded = false
                    )
                }

                items((1..22).toList(), key = { "${unit.code}_day_$it" }) { day ->
                    val dFiles = filesByDay[day].orEmpty()
                    val (slotMap, _) = remember(unit, day, dFiles) { mapFilesToDaySlots(unit, day, dFiles) }
                    val filledCount = slotMap.size
                    val dPool = dFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }
                    val isChecked = day in selectedDaysMulti
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (multiSelectMode) {
                            IconButton(
                                onClick = {
                                    selectedDaysMulti = if (isChecked) selectedDaysMulti - day else selectedDaysMulti + day
                                }
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = "দিন $day নির্বাচন",
                                    tint = if (isChecked) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LuxuryFolderCard(
                            title = "দিন $day — ${unit.shortBn}",
                            subtitle = "প্রশ্নব্যাংক ১, ২ • মডেল টেস্ট ১, ২ ($filledCount/৪ পূর্ণ)",
                            tabLabel = "DAY $day • $filledCount/4",
                            badge = "${dPool.size} Q",
                            accentColor = unit.accentColor,
                            icon = if (filledCount > 0) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                            progress = (filledCount / 4f).coerceIn(0f, 1f),
                            highlightBorder = filledCount > 0,
                            onClick = {
                                if (multiSelectMode) {
                                    selectedDaysMulti = if (isChecked) selectedDaysMulti - day else selectedDaysMulti + day
                                } else {
                                    selectedDay = day
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("unit_${unit.code.lowercase()}_day_$day")
                        )
                    }
                }
            }
            // LEVEL 2 — Inside Day X: Fixed 4 Dedicated Folders (QB-1, QB-2, MT-1, MT-2) + Extra Legacy Sets
            else {
                val unit = selectedUnit!!
                val day = selectedDay!!
                val dayFiles = (if (unit == ExamHubUnit.UNIT_B) unitBFiles else unitDFiles)
                    .filter { dayOfVaultFile(it) == day }
                val (slotMap, extraFiles) = mapFilesToDaySlots(unit, day, dayFiles)
                val dayAllQuestions = dayFiles.flatMap { questionsByVault[it.id].orEmpty() }.distinctBy { it.id }

                item(key = "day_hero") {
                    LuxuryHeroCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Text("${unit.shortBn} • দিন $day", style = MaterialTheme.typography.titleMedium, color = CleanWhite, fontWeight = FontWeight.Bold)
                            Text(
                                text = "ফোল্ডার পূর্ণ: ${slotMap.size}/৪ • মোট প্রশ্ন: ${dayAllQuestions.size}টি",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Button(
                                onClick = {
                                    onLaunchSession("${unit.shortBn} দিন $day (সবগুলো এলোমেলো)", applyLimit(dayAllQuestions), SessionMode.EXAM, day, true)
                                },
                                enabled = dayAllQuestions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("day_shuffle_all_btn")
                            ) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("দিন $day-এর সবগুলো একসাথে এলোমেলো পরীক্ষা", fontWeight = FontWeight.Bold)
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
                                    Text("দিন $day-এর সব JSON ডিলিট (${dayFiles.size}টি)", color = Color(0xFFFF8A9D), maxLines = 1)
                                }
                            }
                            if (selectedFileIdsMulti.isNotEmpty()) {
                                val customMix = dayFiles
                                    .filter { it.id in selectedFileIdsMulti }
                                    .flatMap { questionsByVault[it.id].orEmpty() }
                                    .distinctBy { it.id }
                                OutlinedButton(
                                    onClick = {
                                        onLaunchSession("${unit.shortBn} দিন $day বাছাইকৃত (${selectedFileIdsMulti.size} সেট)", customMix, SessionMode.PRACTICE, day, false)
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

                // Always show ALL 4 dedicated slot folders: QB-1, QB-2, MT-1, MT-2
                items(UnitDaySlot.entries, key = { "${unit.code}_d${day}_${it.code}" }) { slot ->
                    val file = slotMap[slot]
                    val pool = if (file != null) questionsByVault[file.id].orEmpty() else emptyList()
                    val checked = file != null && file.id in selectedFileIdsMulti
                    val isFilled = file != null

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (checked || isFilled) 1.3.dp else 1.dp,
                            color = when {
                                checked -> ChampagneGold
                                isFilled -> slot.accentColor.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        tonalElevation = if (isFilled) 2.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slot_card_${unit.code.lowercase()}_d${day}_${slot.code}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            // Top header row: icon + slot title + status badge + optional checkbox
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
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = slot.accentColor,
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
                                            color = slot.accentColor
                                        ) {
                                            Text(
                                                text = slot.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CleanWhite,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.titleBn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isFilled) {
                                            "${file.title.ifBlank { file.fileName }} • ${pool.size}টি প্রশ্ন"
                                        } else {
                                            "${unit.shortBn} দিন $day • এখনো JSON পেস্ট করা হয়নি"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isFilled) ChampagneGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = if (isFilled) "${pool.size} Q" else "খালি",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFilled) MidnightNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Row 1: Slot-Specific AI Command Copy + JSON Paste / Replace (ALWAYS visible)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { copyUnitCommand(unit.code, day, slot.code) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, slot.accentColor.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("slot_cmd_${unit.code.lowercase()}_d${day}_${slot.code}")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("কমান্ড কপি", maxLines = 1)
                                }
                                Button(
                                    onClick = { openPasteForSlot(unit.code, day, slot.code, file?.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFilled) slot.accentColor else ChampagneGold,
                                        contentColor = if (isFilled) CleanWhite else MidnightNavy
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(48.dp)
                                        .testTag("slot_paste_${unit.code.lowercase()}_d${day}_${slot.code}")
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
                                            onLaunchSession("${unit.shortBn} দিন $day — ${slot.titleBn}", pool, SessionMode.PRACTICE, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("slot_practice_${unit.code.lowercase()}_d${day}_${slot.code}")
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("প্র্যাকটিস", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLaunchSession("${unit.shortBn} দিন $day — ${slot.titleBn}", pool, SessionMode.EXAM, day, false)
                                        },
                                        enabled = pool.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("slot_exam_${unit.code.lowercase()}_d${day}_${slot.code}")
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
                                                copyQuestionsFullJsonToClipboard(context, "${unit.shortBn} দিন $day — ${slot.titleBn}", pool)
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
                                            contentDescription = "${slot.titleBn} ডিলিট করুন",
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

                // Collapsible full JSON guide below the 4 slot folders
                item(key = "day_json_guide_card") {
                    UnitExamJsonGuideCard(
                        defaultUnitCode = unit.code,
                        onOpenPasteDialog = { openPasteForSlot(unit.code, day, "qb1") },
                        onOpenCustomPromptDialog = { showPromptDialogUnit = unit },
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
