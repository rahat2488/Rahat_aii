package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStudyConfig
import com.example.data.model.AppConstants
import com.example.data.model.CustomSet
import com.example.data.model.Difficulty
import com.example.data.model.OrderMode
import com.example.data.model.Question
import com.example.data.model.SessionMode
import com.example.data.model.StudyCurriculum
import com.example.data.model.StudyPlanProgressSnapshot
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.data.parser.ImportParseResult
import com.example.data.parser.ParsedQuestionDraft
import com.example.ui.components.AdminActivityLogStore
import com.example.ui.components.AdminInsightsAndLogsSection
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.JsonAiPromptCard
import com.example.ui.components.JsonAiPromptDialog
import com.example.ui.components.RichQuestionText
import com.example.ui.components.copyAiJsonPrompt
import com.example.ui.components.readFullClipboardText
import com.example.ui.components.RoleBadge
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StudioTab(val labelBn: String) {
    FOLDERS("ফোল্ডার"),
    VAULT("ভল্ট"),
    BANK("প্রশ্নব্যাংক"),
    MIX("রিমিক্স"),
    ADMIN("অ্যাডমিন")
}

@Composable
fun StudioVaultScreen(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    customSets: List<CustomSet>,
    pendingImport: ImportParseResult?,
    pendingFileName: String,
    userRole: UserRole,
    currentUserId: String,
    isSyncing: Boolean,
    onParseFile: (fileName: String, bytes: ByteArray, defaultSubject: Subject, defaultDay: Int) -> Unit,
    onParsePasted: (rawText: String, format: String, defaultSubject: Subject, defaultDay: Int) -> Unit,
    onUpdateDraft: (Int, ParsedQuestionDraft) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onClearPending: () -> Unit,
    onCommitImport: (title: String, category: VaultCategory, subject: Subject, day: Int, skipDupes: Boolean, publishOrg: Boolean) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onLaunchVaultFile: (VaultFile, SessionMode) -> Unit,
    onSaveSingleQuestion: (existingId: String?, draft: ParsedQuestionDraft, publishOrg: Boolean) -> Unit,
    onCloneQuestion: (Question) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onBulkUpdate: (ids: List<String>, day: Int?, subject: Subject?, tag: String?) -> Unit,
    onBuildCustomSet: (
        title: String,
        desc: String,
        subject: Subject,
        day: Int,
        questionIds: List<String>,
        examMode: OrderMode,
        durationMin: Int,
        posMark: Double,
        negMark: Double,
        publishOrg: Boolean,
        autoSort: Boolean
    ) -> Unit,
    onLaunchCustomSet: (CustomSet, SessionMode) -> Unit,
    onDeleteCustomSet: (String) -> Unit,
    allUsers: List<UserProfile> = emptyList(),
    isGeneratingAi: Boolean = false,
    aiProgressText: String? = null,
    initialTab: StudioTab = StudioTab.FOLDERS,
    onUploadToSlot: (
        slotPrefix: String,
        slotTitle: String,
        category: VaultCategory,
        dayNumber: Int,
        fileName: String,
        bytes: ByteArray,
        replaceExistingFileId: String?,
        publishOrg: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onLaunchFolderExam: (
        title: String,
        fixedQuestions: List<Question>,
        dayNumber: Int,
        subject: Subject,
        durationMin: Int,
        mode: SessionMode,
        shuffle: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onLaunchFixedPoolRemixExam: (
        title: String,
        fixedQuestions: List<Question>,
        durationMin: Int,
        posMark: Double,
        negMark: Double,
        shuffle: Boolean,
        autoSort: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onAdminBulkGenerate: (subject: Subject, topic: String, dayNumber: Int, count: Int, publishOrg: Boolean) -> Unit = { _, _, _, _, _ -> },
    onGrantAdmin: (uid: String, note: String) -> Unit = { _, _ -> },
    onRevokeAdmin: (uid: String) -> Unit = {},
    appConfig: AppStudyConfig = AppStudyConfig(),
    onSaveAppConfig: (AppStudyConfig) -> Unit = {},
    onResetAppConfig: () -> Unit = {},
    vocabCount: Int = 0,
    studyPlanProgress: StudyPlanProgressSnapshot = StudyPlanProgressSnapshot(),
    onToggleTaskCompleted: (taskKey: String, completed: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val isAdmin = userRole == UserRole.ADMIN || userRole == UserRole.SUPER_ADMIN
    val isSuperAdmin = userRole == UserRole.SUPER_ADMIN
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Sub-tabs
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "স্টুডিও ও ভল্ট",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val qbMtOnlyCount = remember(vaultFiles) { vaultFiles.count { it.isQbOrMtOnly() } }
                        Text(
                            text = "প্রশ্ন: ${questions.size} • QB/MT ফাইল: $qbMtOnlyCount • সেট: ${customSets.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RoleBadge(role = userRole)
                }

                if (isSyncing) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    StudioTab.entries.forEach { tab ->
                        val sel = tab == activeTab
                        Surface(
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeTab = tab }
                                .testTag("studio_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = tab.labelBn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            StudioTab.FOLDERS -> VaultFoldersTab(
                questions = questions,
                vaultFiles = vaultFiles,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                onUploadToSlot = onUploadToSlot,
                onDeleteVaultFile = onDeleteVaultFile,
                onLaunchFolderExam = onLaunchFolderExam,
                appConfig = appConfig,
                studyPlanProgress = studyPlanProgress,
                onToggleTaskCompleted = onToggleTaskCompleted
            )
            StudioTab.VAULT -> UploadVaultTab(
                vaultFiles = vaultFiles,
                pendingImport = pendingImport,
                pendingFileName = pendingFileName,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                customPdfPromptExtra = appConfig.customPdfPromptExtra,
                onParseFile = onParseFile,
                onParsePasted = onParsePasted,
                onUpdateDraft = onUpdateDraft,
                onRemoveDraft = onRemoveDraft,
                onClearPending = onClearPending,
                onCommitImport = onCommitImport,
                onDeleteVaultFile = onDeleteVaultFile,
                onLaunchVaultFile = onLaunchVaultFile
            )
            StudioTab.BANK -> QuestionBankTab(
                questions = questions,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                onSaveSingle = onSaveSingleQuestion,
                onClone = onCloneQuestion,
                onDelete = onDeleteQuestion,
                onBulkUpdate = onBulkUpdate
            )
            StudioTab.MIX -> MixStudioTab(
                questions = questions,
                vaultFiles = vaultFiles,
                customSets = customSets,
                isAdmin = isAdmin,
                currentUserId = currentUserId,
                appConfig = appConfig,
                onLaunchFixedPoolRemixExam = onLaunchFixedPoolRemixExam,
                onBuildSet = onBuildCustomSet,
                onLaunchSet = onLaunchCustomSet,
                onDeleteSet = onDeleteCustomSet
            )
            StudioTab.ADMIN -> AdminPanelTab(
                questions = questions,
                vaultFiles = vaultFiles,
                customSets = customSets,
                allUsers = allUsers,
                userRole = userRole,
                isAdmin = isAdmin,
                isSuperAdmin = isSuperAdmin,
                isGeneratingAi = isGeneratingAi,
                aiProgressText = aiProgressText,
                appConfig = appConfig,
                vocabCount = vocabCount,
                onSaveAppConfig = onSaveAppConfig,
                onResetAppConfig = onResetAppConfig,
                onAdminBulkGenerate = onAdminBulkGenerate,
                onGrantAdmin = onGrantAdmin,
                onRevokeAdmin = onRevokeAdmin
            )
        }
    }
}

@Composable
private fun UploadVaultTab(
    vaultFiles: List<VaultFile>,
    pendingImport: ImportParseResult?,
    pendingFileName: String,
    isAdmin: Boolean,
    currentUserId: String,
    customPdfPromptExtra: String = "",
    onParseFile: (String, ByteArray, Subject, Int) -> Unit,
    onParsePasted: (String, String, Subject, Int) -> Unit,
    onUpdateDraft: (Int, ParsedQuestionDraft) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onClearPending: () -> Unit,
    onCommitImport: (String, VaultCategory, Subject, Int, Boolean, Boolean) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onLaunchVaultFile: (VaultFile, SessionMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var defaultSubject by remember { mutableStateOf(Subject.MIXED) }
    var defaultDayText by remember { mutableStateOf("1") }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showPromptDialog by remember { mutableStateOf(false) }
    var confirmDeleteFile by remember { mutableStateOf<VaultFile?>(null) }

    var vaultTitle by remember(pendingFileName) { mutableStateOf(pendingFileName.substringBeforeLast(".")) }
    var vaultCategory by remember { mutableStateOf(VaultCategory.QUESTION_BANK) }
    var skipDuplicates by remember { mutableStateOf(true) }
    var publishOrg by remember { mutableStateOf(isAdmin) }
    var editingDraftIndex by remember { mutableStateOf<Int?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val (name, bytes) = withContext(Dispatchers.IO) {
                    var resolved = "upload.txt"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) resolved = c.getString(0) ?: resolved
                    }
                    val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    resolved to data
                }
                if (bytes.isNotEmpty()) {
                    val d = defaultDayText.toIntOrNull()?.coerceIn(0, 22) ?: 1
                    onParseFile(name, bytes, defaultSubject, d)
                }
            }
        }
    }

    val qbMtVaultFiles = remember(vaultFiles) { vaultFiles.filter { it.isQbOrMtOnly() } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Upload Dropzone Card
        item(key = "upload_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ফাইল আপলোড ও পার্সার",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "JSON, CSV, TXT বা PDF (বাংলা ও ইংরেজি ইউনিকোড)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Subject.entries.forEach { s ->
                            FilterChip(
                                selected = defaultSubject == s,
                                onClick = { defaultSubject = s },
                                label = { Text(s.labelBn) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = defaultDayText,
                        onValueChange = { defaultDayText = it.filter(Char::isDigit).take(2) },
                        label = { Text("ডিফল্ট দিন (0 = সব, 1–22 = রুটিন দিন)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/json",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "text/plain",
                                        "application/pdf",
                                        "*/*"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_vault_file_button")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ফাইল নির্বাচন", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("paste_text_import_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("টেক্সট পেস্ট", maxLines = 1)
                        }
                    }
                }
            }
        }

        // PDF-to-JSON AI Command Card
        item(key = "studio_ai_json_prompt_card") {
            JsonAiPromptCard(
                onOpenGuide = { showPromptDialog = true },
                customExtraRules = customPdfPromptExtra
            )
        }

        // Pending Import Review & Commit Panel
        if (pendingImport != null) {
            item(key = "pending_review_header") {
                val dupeCount = pendingImport.drafts.count { it.isDuplicate }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "রিভিউ ও সম্পাদনা (${pendingImport.drafts.size}টি)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = onClearPending) {
                                Icon(Icons.Outlined.Close, contentDescription = "বাতিল করুন")
                            }
                        }
                        Text(
                            text = "ফাইল: $pendingFileName (${pendingImport.fileType}) • ডুপ্লিকেট: $dupeCount • ত্রুটি: ${pendingImport.errorsBn.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (pendingImport.errorsBn.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "ত্রুটি রিপোর্ট",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    pendingImport.errorsBn.take(8).forEach { err ->
                                        Text(
                                            text = "• $err",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = vaultTitle,
                            onValueChange = { vaultTitle = it },
                            label = { Text("ভল্ট শিরোনাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            VaultCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = vaultCategory == cat,
                                    onClick = { vaultCategory = cat },
                                    label = { Text(cat.labelBn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ডুপ্লিকেট প্রশ্ন বাদ দিন ($dupeCount)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = skipDuplicates, onCheckedChange = { skipDuplicates = it })
                        }
                        if (isAdmin) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন (Shared)", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = publishOrg, onCheckedChange = { publishOrg = it })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val d = defaultDayText.toIntOrNull()?.coerceIn(0, 22) ?: 1
                                onCommitImport(vaultTitle, vaultCategory, defaultSubject, d, skipDuplicates, publishOrg)
                            },
                            enabled = pendingImport.drafts.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("commit_import_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ভল্টে সংরক্ষণ করুন")
                        }
                    }
                }
            }

            itemsIndexed(pendingImport.drafts.take(50)) { idx, draft ->
                Surface(
                    color = if (draft.isDuplicate) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            RichQuestionText(
                                text = "${idx + 1}. ${draft.text}",
                                style = MaterialTheme.typography.bodyMedium,
                                underlineColor = MaterialTheme.colorScheme.primary
                            )
                            val meta = buildList {
                                add("সঠিক: ${listOf("A", "B", "C", "D").getOrElse(draft.correctIndex) { "A" }}")
                                add(draft.section.ifBlank { draft.subject.labelBn })
                                if (draft.electiveGroup) add("ঐচ্ছিক")
                                draft.sectionNumber?.let { add("#$it") }
                                if (draft.passage.isNotBlank()) {
                                    add(if (draft.passagePosition == "after") "প্যাসেজ (পরে)" else "প্যাসেজ")
                                }
                                if (draft.isDuplicate) add("ডুপ্লিকেট")
                            }.joinToString(" • ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draft.isDuplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingDraftIndex = idx }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা")
                        }
                        IconButton(onClick = { onRemoveDraft(idx) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "মুছে ফেলুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Persistent QB & MT Vault Files Section (Topic tests are strictly excluded)
        item(key = "vault_section_title") {
            Text(
                text = "সংরক্ষিত প্রশ্নব্যাংক ও মডেল টেস্ট (${qbMtVaultFiles.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (qbMtVaultFiles.isEmpty()) {
            item(key = "vault_empty") {
                BengaliEmptyState(
                    icon = Icons.Outlined.FolderOpen,
                    title = "ভল্টে এখনো কোনো QB/MT ফাইল নেই",
                    subtitle = "উপরের আপলোড প্যানেল থেকে প্রশ্নব্যাংক বা মডেল টেস্ট (JSON/CSV/TXT/PDF) আপলোড করুন। টপিকভিত্তিক AI পরীক্ষা এখানে যুক্ত হবে না।"
                )
            }
        } else {
            items(qbMtVaultFiles, key = { it.id }) { file ->
                val canDelete = isAdmin || file.createdBy == currentUserId
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${file.fileType} • ${VaultCategory.fromRaw(file.category).labelBn} • ${file.questionCount}টি প্রশ্ন • দিন ${file.dayNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (file.visibility == "org") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (file.visibility == "org") "ORG" else "PRIVATE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchVaultFile(file, SessionMode.PRACTICE) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্র্যাকটিস", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onLaunchVaultFile(file, SessionMode.EXAM) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("পরীক্ষা", maxLines = 1)
                            }
                            if (canDelete) {
                                OutlinedButton(
                                    onClick = { confirmDeleteFile = file },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(48.dp)
                                        .testTag("studio_delete_vault_file_${file.id}")
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "ফাইল ডিলিট করুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "ডিলিট",
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        PasteImportDialog(
            customPdfPromptExtra = customPdfPromptExtra,
            onDismiss = { showPasteDialog = false },
            onParse = { raw, fmt ->
                val d = defaultDayText.toIntOrNull()?.coerceIn(0, 22) ?: 1
                onParsePasted(raw, fmt, defaultSubject, d)
                showPasteDialog = false
            }
        )
    }

    if (showPromptDialog) {
        JsonAiPromptDialog(
            customExtraRules = customPdfPromptExtra,
            onDismiss = { showPromptDialog = false }
        )
    }

    val deleteTarget = confirmDeleteFile
    if (deleteTarget != null) {
        DeleteVaultFileConfirmDialog(
            fileTitle = deleteTarget.title,
            questionCount = deleteTarget.questionCount.toInt(),
            onDismiss = { confirmDeleteFile = null },
            onConfirmDelete = {
                onDeleteVaultFile(deleteTarget.id)
                confirmDeleteFile = null
            }
        )
    }

    val editIdx = editingDraftIndex
    if (editIdx != null && pendingImport != null && editIdx in pendingImport.drafts.indices) {
        QuestionEditorDialog(
            title = "ড্রাফট প্রশ্ন সম্পাদনা",
            initial = pendingImport.drafts[editIdx],
            showPublishToggle = false,
            initialPublishOrg = false,
            onDismiss = { editingDraftIndex = null },
            onSave = { updated, _ ->
                onUpdateDraft(editIdx, updated)
                editingDraftIndex = null
            }
        )
    }
}

@Composable
private fun QuestionBankTab(
    questions: List<Question>,
    isAdmin: Boolean,
    currentUserId: String,
    onSaveSingle: (String?, ParsedQuestionDraft, Boolean) -> Unit,
    onClone: (Question) -> Unit,
    onDelete: (String) -> Unit,
    onBulkUpdate: (List<String>, Int?, Subject?, String?) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterSubject by remember { mutableStateOf<Subject?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editingQuestion by remember { mutableStateOf<Question?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }

    val filtered = remember(questions, search, filterSubject) {
        val q = search.trim().lowercase()
        questions.filter { item ->
            val matchSub = filterSubject == null || Subject.fromRaw(item.subject) == filterSubject
            val matchQ = q.isBlank() ||
                item.text.lowercase().contains(q) ||
                item.topic.lowercase().contains(q) ||
                item.source.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            matchSub && matchQ
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("প্রশ্ন, টপিক বা ট্যাগ খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = filterSubject == null,
                        onClick = { filterSubject = null },
                        label = { Text("সব (${questions.size})") },
                        modifier = Modifier.height(48.dp)
                    )
                    Subject.entries.forEach { s ->
                        FilterChip(
                            selected = filterSubject == s,
                            onClick = { filterSubject = s },
                            label = { Text(s.labelBn) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                if (selectedIds.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("${selectedIds.size}টি নির্বাচিত", style = MaterialTheme.typography.labelLarge)
                            Row {
                                TextButton(onClick = { showBulkDialog = true }) { Text("বাল্ক আপডেট") }
                                TextButton(onClick = { selectedIds = emptySet() }) { Text("বাতিল") }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Quiz,
                        title = "প্রশ্নব্যাংক খালি",
                        subtitle = "নিচের '+' বাটন থেকে প্রশ্ন যোগ করুন অথবা ভল্ট ট্যাব থেকে ফাইল আপলোড করুন।"
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { q ->
                        val canEdit = isAdmin || q.createdBy == currentUserId
                        val checked = q.id in selectedIds
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { c ->
                                            selectedIds = if (c) selectedIds + q.id else selectedIds - q.id
                                        }
                                    )
                                    val parts = remember(q.text, q.explanation) { q.extractedParts() }
                                    Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                                        RichQuestionText(
                                            text = parts.stem,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            underlineColor = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        val meta = buildList {
                                            add(q.sectionTag().orEmpty().ifBlank { Subject.fromRaw(q.subject).labelBn })
                                            if (q.isElectiveTagged()) add("ঐচ্ছিক")
                                            q.explicitSectionNumber()?.let { add("#$it") }
                                            if (parts.passage.isNotBlank()) {
                                                val pPos = q.passagePositionTag() ?: parts.passagePosition
                                                add(if (pPos == "after") "প্যাসেজ (পরে)" else "প্যাসেজ")
                                            }
                                            add("দিন ${q.dayNumber}")
                                            add("সঠিক: ${listOf("A", "B", "C", "D").getOrElse(q.safeCorrectIndex()) { "A" }}")
                                            add(q.visibility.uppercase())
                                        }.joinToString(" • ")
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(onClick = { onClone(q) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "ক্লোন করুন", modifier = Modifier.size(18.dp))
                                    }
                                    if (canEdit) {
                                        IconButton(onClick = { editingQuestion = q }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDelete(q.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "মুছে ফেলুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_question_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "নতুন প্রশ্ন যোগ করুন")
        }
    }

    if (showCreateDialog) {
        QuestionEditorDialog(
            title = "নতুন প্রশ্ন তৈরি করুন",
            initial = ParsedQuestionDraft("", "", "", "", "", 0),
            showPublishToggle = isAdmin,
            initialPublishOrg = isAdmin,
            onDismiss = { showCreateDialog = false },
            onSave = { draft, org ->
                onSaveSingle(null, draft, org)
                showCreateDialog = false
            }
        )
    }

    val editing = editingQuestion
    if (editing != null) {
        val editParts = editing.extractedParts()
        QuestionEditorDialog(
            title = "প্রশ্ন সম্পাদনা",
            initial = ParsedQuestionDraft(
                text = editParts.stem,
                optionA = editing.optionA,
                optionB = editing.optionB,
                optionC = editing.optionC,
                optionD = editing.optionD,
                correctIndex = editing.safeCorrectIndex(),
                explanation = editing.visibleExplanation(),
                subject = Subject.fromRaw(editing.subject),
                topic = editing.topic,
                dayNumber = editing.dayNumber.toInt(),
                source = editing.source,
                difficulty = Difficulty.fromRaw(editing.difficulty),
                tags = editing.tags,
                passage = editParts.passage,
                passageTitle = editParts.passageTitle,
                passagePosition = editing.passagePositionTag() ?: editParts.passagePosition,
                section = editing.sectionTag().orEmpty(),
                sectionNumber = editing.explicitSectionNumber(),
                passageGroup = editing.passageGroupTag().orEmpty(),
                electiveGroup = editing.isElectiveTagged()
            ),
            showPublishToggle = isAdmin,
            initialPublishOrg = editing.visibility == "org",
            onDismiss = { editingQuestion = null },
            onSave = { draft, org ->
                onSaveSingle(editing.id, draft, org)
                editingQuestion = null
            }
        )
    }

    if (showBulkDialog) {
        BulkUpdateDialog(
            count = selectedIds.size,
            onDismiss = { showBulkDialog = false },
            onApply = { day, sub, tag ->
                onBulkUpdate(selectedIds.toList(), day, sub, tag)
                selectedIds = emptySet()
                showBulkDialog = false
            }
        )
    }
}

@Composable
private fun MixStudioTab(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    customSets: List<CustomSet>,
    isAdmin: Boolean,
    currentUserId: String,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onLaunchFixedPoolRemixExam: (String, List<Question>, Int, Double, Double, Boolean, Boolean) -> Unit,
    onBuildSet: (String, String, Subject, Int, List<String>, OrderMode, Int, Double, Double, Boolean, Boolean) -> Unit,
    onLaunchSet: (CustomSet, SessionMode) -> Unit,
    onDeleteSet: (String) -> Unit
) {
    // Fixed-pool Vault Remix Exam Builder state (EXAM ONLY, unchanged questions)
    var remixTitle by remember { mutableStateOf("মিক্সড প্রশ্নব্যাংক ও মডেল টেস্ট পরীক্ষা") }
    var selectedVaultIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var remixSubjectFilter by remember { mutableStateOf(Subject.MIXED) }
    var remixShuffle by remember { mutableStateOf(true) }
    var remixAutoSort by remember { mutableStateOf(true) }
    var remixDurationText by remember(appConfig.hundredMarkMinutes, appConfig.halfTimeForOthers) {
        mutableStateOf(appConfig.hundredMarkMinutes.toString())
    }
    var remixPosMarkText by remember(appConfig.defaultPositiveMark) {
        mutableStateOf(appConfig.defaultPositiveMark.toString())
    }
    var remixNegMarkText by remember(appConfig.defaultNegativeMark) {
        mutableStateOf(appConfig.defaultNegativeMark.toString())
    }

    val qbMtFiles = remember(vaultFiles) { vaultFiles.filter { it.isQbOrMtOnly() } }
    val qbMtFileIds = remember(qbMtFiles) { qbMtFiles.map { it.id }.toSet() }
    val remixFixedQuestions = remember(questions, selectedVaultIds, remixSubjectFilter, qbMtFileIds) {
        val validIds = selectedVaultIds.intersect(qbMtFileIds)
        val byFile = if (validIds.isEmpty()) emptyList()
        else questions.filter { it.vaultFileId in validIds }
        if (remixSubjectFilter == Subject.MIXED) byFile
        else byFile.filter { Subject.fromRaw(it.subject) == remixSubjectFilter }
    }

    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(Subject.MIXED) }
    var dayText by remember { mutableStateOf("0") }
    var countText by remember { mutableStateOf("25") }
    var durationText by remember(appConfig.hundredMarkMinutes, appConfig.halfTimeForOthers) {
        mutableStateOf(appConfig.examDurationMinutes(25).toString())
    }
    var posMarkText by remember(appConfig.defaultPositiveMark) {
        mutableStateOf(appConfig.defaultPositiveMark.toString())
    }
    var negMarkText by remember(appConfig.defaultNegativeMark) {
        mutableStateOf(appConfig.defaultNegativeMark.toString())
    }
    var orderMode by remember { mutableStateOf(OrderMode.ORIGINAL) }
    var autoSort by remember { mutableStateOf(true) }
    var publishOrg by remember { mutableStateOf(isAdmin) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pool = remember(questions, subject) {
        if (subject == Subject.MIXED) questions else questions.filter { Subject.fromRaw(it.subject) == subject }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 3rd Exam System: Fixed-Pool Question Bank & Model Test Remix (EXAM ONLY)
        item(key = "fixed_pool_remix_builder") {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "প্রশ্নব্যাংক ও মডেল টেস্ট রিমিক্স পরীক্ষা",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "শুধু পরীক্ষা মোড (EXAM ONLY) • কোনো প্রশ্ন পরিবর্তন হবে না",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = remixTitle,
                        onValueChange = { remixTitle = it },
                        label = { Text("রিমিক্স পরীক্ষার নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (qbMtFiles.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "প্রথমে 'ফোল্ডার' বা 'ভল্ট' ট্যাবে প্রশ্নব্যাংক বা মডেল টেস্ট ফাইল আপলোড করুন। টপিকভিত্তিক AI পরীক্ষা এখানে কখনোই মেশানো হবে না।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "যে প্রশ্নব্যাংক ও মডেল টেস্ট ফাইলগুলো থেকে এলোমেলো প্রশ্ন নিতে চান নির্বাচন করুন:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        qbMtFiles.forEach { vf ->
                            val isSelected = vf.id in selectedVaultIds
                            val exactCount = questions.count { it.vaultFileId == vf.id }
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedVaultIds = if (isSelected) selectedVaultIds - vf.id else selectedVaultIds + vf.id
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { c ->
                                            selectedVaultIds = if (c) selectedVaultIds + vf.id else selectedVaultIds - vf.id
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = vf.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${VaultCategory.fromRaw(vf.category).labelBn} • ${exactCount}টি প্রশ্ন • ${Subject.fromRaw(vf.subject).labelBn}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text("বিষয় ফিল্টার:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Subject.entries.forEach { s ->
                                val label = if (s == Subject.MIXED) "সব বিষয়" else s.labelBn
                                FilterChip(
                                    selected = remixSubjectFilter == s,
                                    onClick = { remixSubjectFilter = s },
                                    label = { Text(label) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = remixDurationText,
                                onValueChange = { remixDurationText = it.filter(Char::isDigit).take(3) },
                                label = { Text("সময় (মিনিট)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = remixPosMarkText,
                                onValueChange = { remixPosMarkText = it },
                                label = { Text("+ মার্ক") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = remixNegMarkText,
                                onValueChange = { remixNegMarkText = it },
                                label = { Text("− মার্ক") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("প্রশ্ন শাফল করুন", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = remixShuffle, onCheckedChange = { remixShuffle = it })
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("বিষয় অনুযায়ী সাজান (EN → বাংলা → GK)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = remixAutoSort, onCheckedChange = { remixAutoSort = it })
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val autoMin = appConfig.examDurationMinutes(remixFixedQuestions.size)
                            Text(
                                text = "মোট নির্বাচিত: ${remixFixedQuestions.size}টি প্রশ্ন • নিয়ম অনুযায়ী সময়: $autoMin মিনিট — কোনো প্রশ্ন পরিবর্তন হবে না",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (remixFixedQuestions.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Button(
                            onClick = {
                                val autoDur = appConfig.examDurationMinutes(remixFixedQuestions.size)
                                val chosenDur = remixDurationText.toIntOrNull()?.coerceIn(1, 300) ?: autoDur
                                onLaunchFixedPoolRemixExam(
                                    remixTitle.trim(),
                                    remixFixedQuestions,
                                    if (chosenDur == appConfig.hundredMarkMinutes && remixFixedQuestions.size != 100) autoDur else chosenDur,
                                    remixPosMarkText.toDoubleOrNull() ?: appConfig.defaultPositiveMark,
                                    remixNegMarkText.toDoubleOrNull() ?: appConfig.defaultNegativeMark,
                                    remixShuffle,
                                    remixAutoSort
                                )
                            },
                            enabled = remixFixedQuestions.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("launch_fixed_remix_exam_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("রিমিক্স পরীক্ষা শুরু করুন (EXAM ONLY)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item(key = "mix_builder") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("মিক্স ও বিল্ড স্টুডিও", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("কাস্টম সেটের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("বিবরণ (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Subject.entries.forEach { s ->
                            FilterChip(
                                selected = subject == s,
                                onClick = { subject = s },
                                label = { Text(s.labelBn) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = countText,
                            onValueChange = { countText = it.filter(Char::isDigit).take(4) },
                            label = { Text("র‍্যান্ডম N") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                            label = { Text("সময় (মিনিট)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dayText,
                            onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                            label = { Text("দিন") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = posMarkText,
                            onValueChange = { posMarkText = it },
                            label = { Text("+ মার্ক") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = negMarkText,
                            onValueChange = { negMarkText = it },
                            label = { Text("− মার্ক") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        OrderMode.entries.forEach { om ->
                            FilterChip(
                                selected = orderMode == om,
                                onClick = { orderMode = om },
                                label = { Text(om.labelBn) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("বিষয় অনুযায়ী সাজান (English → বাংলা → GK)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = autoSort, onCheckedChange = { autoSort = it })
                    }
                    if (isAdmin) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = publishOrg, onCheckedChange = { publishOrg = it })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val n = countText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                                selectedIds = pool.shuffled().take(n).map { it.id }.toSet()
                            },
                            enabled = pool.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("র‍্যান্ডম বাছাই", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val ids = if (selectedIds.isNotEmpty()) selectedIds.toList()
                                else {
                                    val n = countText.toIntOrNull()?.coerceAtLeast(1) ?: 25
                                    pool.shuffled().take(n).map { it.id }
                                }
                                onBuildSet(
                                    title,
                                    desc,
                                    subject,
                                    dayText.toIntOrNull()?.coerceIn(0, 22) ?: 0,
                                    ids,
                                    orderMode,
                                    durationText.toIntOrNull()?.coerceIn(1, 300) ?: appConfig.examDurationMinutes(ids.size),
                                    posMarkText.toDoubleOrNull() ?: appConfig.defaultPositiveMark,
                                    negMarkText.toDoubleOrNull() ?: appConfig.defaultNegativeMark,
                                    publishOrg,
                                    autoSort
                                )
                                title = ""
                                desc = ""
                                selectedIds = emptySet()
                            },
                            enabled = title.isNotBlank() && pool.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("build_custom_set_button")
                        ) {
                            Text("সেট তৈরি (${if (selectedIds.isNotEmpty()) selectedIds.size else countText})", maxLines = 1)
                        }
                    }
                }
            }
        }

        item(key = "sets_header") {
            Text(
                text = "সংরক্ষিত কাস্টম সেট (${customSets.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (customSets.isEmpty()) {
            item(key = "sets_empty") {
                BengaliEmptyState(
                    icon = Icons.Outlined.AutoAwesomeMosaic,
                    title = "কোনো কাস্টম সেট নেই",
                    subtitle = "উপরের ফর্ম ব্যবহার করে আপনার পছন্দের প্রশ্ন মিশিয়ে নতুন মডেল টেস্ট তৈরি করুন।"
                )
            }
        } else {
            items(customSets, key = { it.id }) { set ->
                val canDelete = isAdmin || set.createdBy == currentUserId
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(set.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${set.questionIds.size}টি প্রশ্ন • ${set.durationMinutes} মিনিট • +${set.positiveMark}/−${set.negativeMark} • ${OrderMode.fromRaw(set.examMode).labelBn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchSet(set, SessionMode.EXAM) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("পরীক্ষা শুরু")
                            }
                            OutlinedButton(
                                onClick = { onLaunchSet(set, SessionMode.PRACTICE) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("প্র্যাকটিস")
                            }
                            if (canDelete) {
                                IconButton(onClick = { onDeleteSet(set.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "সেট মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPanelTab(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    customSets: List<CustomSet>,
    allUsers: List<UserProfile>,
    userRole: UserRole,
    isAdmin: Boolean,
    isSuperAdmin: Boolean,
    isGeneratingAi: Boolean,
    aiProgressText: String? = null,
    appConfig: AppStudyConfig = AppStudyConfig(),
    vocabCount: Int = 0,
    onSaveAppConfig: (AppStudyConfig) -> Unit = {},
    onResetAppConfig: () -> Unit = {},
    onAdminBulkGenerate: (subject: Subject, topic: String, dayNumber: Int, count: Int, publishOrg: Boolean) -> Unit,
    onGrantAdmin: (uid: String, note: String) -> Unit,
    onRevokeAdmin: (uid: String) -> Unit
) {
    val context = LocalContext.current

    // Local editable draft synced with persisted AppStudyConfig
    var draftTitle by remember(appConfig.appTitle) { mutableStateOf(appConfig.appTitle) }
    var draftTagline by remember(appConfig.appTagline) { mutableStateOf(appConfig.appTagline) }
    var draftAnnouncementEnabled by remember(appConfig.announcementEnabled) { mutableStateOf(appConfig.announcementEnabled) }
    var draftAnnouncementText by remember(appConfig.announcementText) { mutableStateOf(appConfig.announcementText) }
    var draftDailyTarget by remember(appConfig.dailyMcqTarget) { mutableStateOf(appConfig.dailyMcqTarget.toString()) }
    var draftQuote by remember(appConfig.dailyQuote) { mutableStateOf(appConfig.dailyQuote) }

    var draftHundredMin by remember(appConfig.hundredMarkMinutes) { mutableStateOf(appConfig.hundredMarkMinutes.toString()) }
    var draftHalfTime by remember(appConfig.halfTimeForOthers) { mutableStateOf(appConfig.halfTimeForOthers) }
    var draftPosMark by remember(appConfig.defaultPositiveMark) { mutableStateOf(appConfig.defaultPositiveMark.toString()) }
    var draftNegMark by remember(appConfig.defaultNegativeMark) { mutableStateOf(appConfig.defaultNegativeMark.toString()) }
    var draftOmrGate by remember(appConfig.enableOmrGate) { mutableStateOf(appConfig.enableOmrGate) }

    var draftPdfPromptExtra by remember(appConfig.customPdfPromptExtra) { mutableStateOf(appConfig.customPdfPromptExtra) }
    var draftTopicPromptExtra by remember(appConfig.customTopicPromptExtra) { mutableStateOf(appConfig.customTopicPromptExtra) }

    var bulkDay by remember { mutableIntStateOf(1) }
    var bulkSubject by remember { mutableStateOf(Subject.ENGLISH) }
    var bulkTopic by remember { mutableStateOf("") }
    var bulkCount by remember { mutableIntStateOf(20) }
    var bulkPublishOrg by remember { mutableStateOf(true) }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminNote by remember { mutableStateOf("") }
    var studentQuery by remember { mutableStateOf("") }
    var logRefreshToken by remember { mutableIntStateOf(0) }

    val qbMtCount = remember(vaultFiles) { vaultFiles.count { it.isQbOrMtOnly() } }
    val filteredUsers = remember(allUsers, studentQuery) {
        val q = studentQuery.trim().lowercase()
        if (q.isBlank()) allUsers
        else allUsers.filter { u ->
            u.displayName.lowercase().contains(q) ||
                u.phone.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.hscRoll.lowercase().contains(q) ||
                u.hscReg.lowercase().contains(q) ||
                u.sscRoll.lowercase().contains(q)
        }
    }

    val dayPlan = StudyCurriculum.routine22Days.getOrNull((bulkDay - 1).coerceIn(0, 21))
    val quickTopics = remember(bulkDay, bulkSubject) {
        if (dayPlan == null) emptyList()
        else StudyCurriculum.subtopicsForDay(dayPlan)
            .filter { it.subject == bulkSubject }
            .map { it.title }
    }

    fun saveCurrentConfig() {
        val updated = appConfig.copy(
            appTitle = draftTitle.trim().ifBlank { AppConstants.APP_NAME },
            appTagline = draftTagline.trim().ifBlank { AppConstants.APP_SUBTITLE },
            announcementEnabled = draftAnnouncementEnabled,
            announcementText = draftAnnouncementText.trim(),
            dailyMcqTarget = draftDailyTarget.toIntOrNull()?.coerceIn(10, 500) ?: 100,
            dailyQuote = draftQuote.trim(),
            hundredMarkMinutes = draftHundredMin.toIntOrNull()?.coerceIn(10, 180) ?: 60,
            halfTimeForOthers = draftHalfTime,
            defaultPositiveMark = draftPosMark.toDoubleOrNull()?.coerceIn(0.25, 10.0) ?: 1.0,
            defaultNegativeMark = draftNegMark.toDoubleOrNull()?.coerceIn(0.0, 5.0) ?: 0.25,
            enableOmrGate = draftOmrGate,
            customPdfPromptExtra = draftPdfPromptExtra.trim(),
            customTopicPromptExtra = draftTopicPromptExtra.trim()
        )
        onSaveAppConfig(updated)
        AdminActivityLogStore.record(
            context,
            "সেটিংস সংরক্ষণ",
            "টার্গেট: ${updated.dailyMcqTarget}, সময়: ${updated.hundredMarkMinutes} মি., +${updated.defaultPositiveMark}/−${updated.defaultNegativeMark}"
        )
        logRefreshToken++
        Toast.makeText(context, "অ্যাডমিন সেটিংস সফলভাবে সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "admin_role_banner") {
            Surface(
                color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (isAdmin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isAdmin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "A-to-Z অ্যাডমিন কন্ট্রোল প্যানেল",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        RoleBadge(role = userRole)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminKpiBox(label = "মোট প্রশ্ন", value = "${questions.size}", modifier = Modifier.weight(1f))
                        AdminKpiBox(label = "QB/MT", value = "$qbMtCount", modifier = Modifier.weight(1f))
                        AdminKpiBox(label = "সেট", value = "${customSets.size}", modifier = Modifier.weight(1f))
                        AdminKpiBox(label = "ভোকাব", value = "$vocabCount", modifier = Modifier.weight(1f))
                        if (isSuperAdmin) {
                            AdminKpiBox(label = "শিক্ষার্থী", value = "${allUsers.size}", modifier = Modifier.weight(1f))
                        }
                    }

                    if (!isAdmin) {
                        Text(
                            text = "আপনি বর্তমানে সাধারণ শিক্ষার্থী হিসেবে যুক্ত আছেন। এই প্যানেল থেকে অ্যাপ কনফিগারেশন, পরীক্ষার নিয়ম, AI বাল্ক প্রশ্নব্যাংক ও ভূমিকা পরিচালনা শুধুমাত্র অ্যাডমিন ও সুপার অ্যাডমিনের জন্য সংরক্ষিত।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            // 1. Branding & Home Dashboard Controls
            item(key = "admin_branding_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("ব্র্যান্ডিং ও হোম ড্যাশবোর্ড কন্ট্রোল", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("অ্যাপের নাম, ট্যাগলাইন, ঘোষণা ব্যানার ও দৈনিক লক্ষ্য", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            label = { Text("অ্যাপের শিরোনাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_app_title_input")
                        )
                        OutlinedTextField(
                            value = draftTagline,
                            onValueChange = { draftTagline = it },
                            label = { Text("সাবটাইটেল / ট্যাগলাইন") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_app_tagline_input")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("হোম ঘোষণা ব্যানার দেখান", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = draftAnnouncementEnabled,
                                onCheckedChange = { draftAnnouncementEnabled = it }
                            )
                        }
                        if (draftAnnouncementEnabled) {
                            OutlinedTextField(
                                value = draftAnnouncementText,
                                onValueChange = { draftAnnouncementText = it },
                                label = { Text("ঘোষণা বার্তা") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = draftDailyTarget,
                            onValueChange = { draftDailyTarget = it.filter(Char::isDigit).take(3) },
                            label = { Text("দৈনিক MCQ টার্গেট") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftQuote,
                            onValueChange = { draftQuote = it },
                            label = { Text("হোম মোটিভেশনাল কোট / টিপস") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 2. Exam Timer, Marking & OMR Rules Engine
            item(key = "admin_timer_marking_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("পরীক্ষা, মার্কিং ও টাইমার ইঞ্জিন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("১০০ মার্ক = $draftHundredMin মি. • অন্য সব = ${if (draftHalfTime) "অর্ধেক (৫০→২৫, ৬০→৩০)" else "অনুপাত অনুযায়ী"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        OutlinedTextField(
                            value = draftHundredMin,
                            onValueChange = { draftHundredMin = it.filter(Char::isDigit).take(3) },
                            label = { Text("১০০ মার্কের পরীক্ষার সময় (মিনিট)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("admin_hundred_min_input")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("১০০ বাদে সব পরীক্ষায় অর্ধেক সময় নিয়ম", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = draftHalfTime, onCheckedChange = { draftHalfTime = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = draftPosMark,
                                onValueChange = { draftPosMark = it },
                                label = { Text("ডিফল্ট + মার্ক") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draftNegMark,
                                onValueChange = { draftNegMark = it },
                                label = { Text("ডিফল্ট − মার্ক") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("পরীক্ষার আগে OMR রোল/রেজি গেট চালু", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = draftOmrGate, onCheckedChange = { draftOmrGate = it })
                        }
                    }
                }
            }

            // 3. Custom AI Prompt Studio
            item(key = "admin_prompt_studio_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("কাস্টম AI প্রম্পট স্টুডিও", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("PDF→JSON ও টপিক AI প্রশ্নে স্থায়ী অতিরিক্ত নির্দেশনা যোগ করুন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        OutlinedTextField(
                            value = draftPdfPromptExtra,
                            onValueChange = { draftPdfPromptExtra = it },
                            label = { Text("PDF → JSON অতিরিক্ত নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: সব সময় ইউনিটের নাম source-এ উল্লেখ করবে...") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftTopicPromptExtra,
                            onValueChange = { draftTopicPromptExtra = it },
                            label = { Text("টপিক MCQ AI অতিরিক্ত নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: বিগত বছরের DU ও BCS স্ট্যান্ডার্ড বজায় রাখবে...") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { saveCurrentConfig() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("admin_save_config_btn")
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("সেটিংস সংরক্ষণ", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onResetAppConfig()
                                    AdminActivityLogStore.record(context, "সেটিংস রিসেট", "ডিফল্ট কনফিগারেশন ফিরিয়ে আনা হয়েছে।")
                                    logRefreshToken++
                                    Toast.makeText(context, "ডিফল্ট সেটিংস ফিরিয়ে আনা হয়েছে।", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("admin_reset_config_btn")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("রিসেট", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 4. Bulk AI Generator
            item(key = "admin_bulk_ai") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("AI বাল্ক প্রশ্ন জেনারেটর", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "দিন, বিষয় ও টপিক বেছে প্রশ্নব্যাংকে একসাথে নতুন AI প্রশ্ন যুক্ত করুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            (1..22).forEach { d ->
                                FilterChip(
                                    selected = bulkDay == d,
                                    onClick = { bulkDay = d; bulkTopic = "" },
                                    label = { Text("দিন $d") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Subject.ENGLISH, Subject.BANGLA, Subject.GK).forEach { s ->
                                FilterChip(
                                    selected = bulkSubject == s,
                                    onClick = { bulkSubject = s; bulkTopic = "" },
                                    label = { Text(s.labelBn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        if (quickTopics.isNotEmpty()) {
                            Text("দ্রুত টপিক নির্বাচন (দিন $bulkDay):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                quickTopics.forEach { t ->
                                    FilterChip(
                                        selected = bulkTopic == t,
                                        onClick = { bulkTopic = t },
                                        label = { Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = bulkTopic,
                            onValueChange = { bulkTopic = it },
                            label = { Text("টপিকের নাম (যেমন: বিলাসী, Noun, মুক্তিযুদ্ধ)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(10, 20, 30, 50, 100).forEach { c ->
                                FilterChip(
                                    selected = bulkCount == c,
                                    onClick = { bulkCount = c },
                                    label = { Text("${c}টি") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = bulkPublishOrg, onCheckedChange = { bulkPublishOrg = it })
                        }

                        Button(
                            onClick = {
                                onAdminBulkGenerate(
                                    bulkSubject,
                                    bulkTopic.trim(),
                                    bulkDay,
                                    bulkCount,
                                    bulkPublishOrg
                                )
                                AdminActivityLogStore.record(
                                    context,
                                    "AI বাল্ক প্রশ্ন তৈরি",
                                    "${bulkSubject.labelBn} • দিন $bulkDay • ${bulkTopic.trim()} (${bulkCount}টি)"
                                )
                                logRefreshToken++
                            },
                            enabled = bulkTopic.isNotBlank() && !isGeneratingAi,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_bulk_generate_button")
                        ) {
                            if (isGeneratingAi) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(aiProgressText ?: "AI প্রশ্ন তৈরি করছে...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("AI দিয়ে $bulkCount টি প্রশ্ন তৈরি করুন", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 5. Question Bank Verification Breakdown, Universities, Topics & Activity Logs
            item(key = "admin_part6_insights_logs") {
                AdminInsightsAndLogsSection(
                    questions = questions,
                    vaultFiles = vaultFiles,
                    allUsers = allUsers,
                    logRefreshToken = logRefreshToken,
                    onLogsCleared = {
                        logRefreshToken++
                        Toast.makeText(context, "অ্যাক্টিভিটি লগ মুছে ফেলা হয়েছে।", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        if (isSuperAdmin) {
            item(key = "admin_role_manager") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("সুপার অ্যাডমিন রোল ম্যানেজার", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "সংরক্ষিত সুপার অ্যাডমিন UID:\n${AppConstants.SUPER_ADMIN_UIDS.joinToString("\n")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = newAdminUid,
                            onValueChange = { newAdminUid = it.trim() },
                            label = { Text("নতুন অ্যাডমিন UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newAdminNote,
                            onValueChange = { newAdminNote = it },
                            label = { Text("নোট / পরিচয় (ঐচ্ছিক)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (newAdminUid.isNotBlank()) {
                                        onGrantAdmin(newAdminUid, newAdminNote)
                                        AdminActivityLogStore.record(context, "অ্যাডমিন নিয়োগ", "UID: $newAdminUid ${if (newAdminNote.isNotBlank()) "($newAdminNote)" else ""}")
                                        logRefreshToken++
                                        newAdminUid = ""
                                        newAdminNote = ""
                                    }
                                },
                                enabled = newAdminUid.length >= 6,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("অ্যাডমিন নিয়োগ")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (newAdminUid.isNotBlank()) {
                                        onRevokeAdmin(newAdminUid)
                                        AdminActivityLogStore.record(context, "অ্যাডমিন বাতিল", "UID: $newAdminUid")
                                        logRefreshToken++
                                        newAdminUid = ""
                                    }
                                },
                                enabled = newAdminUid.length >= 6,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("অ্যাডমিন বাতিল")
                            }
                        }
                    }
                }
            }

            item(key = "registered_students_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "নিবন্ধিত শিক্ষার্থী তালিকা (${filteredUsers.size}/${allUsers.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = studentQuery,
                            onValueChange = { studentQuery = it },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (studentQuery.isNotBlank()) {
                                    IconButton(onClick = { studentQuery = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "সার্চ মুছুন")
                                    }
                                }
                            },
                            label = { Text("নাম, ফোন, রোল, রেজি বা ইমেইল খুঁজুন") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_student_search_input")
                        )
                        if (filteredUsers.isEmpty()) {
                            Text(
                                text = if (allUsers.isEmpty()) "এখনো কোনো শিক্ষার্থীর তথ্য লোড হয়নি।" else "মিলে যাওয়া কোনো শিক্ষার্থী পাওয়া যায়নি।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredUsers.take(60).forEachIndexed { idx, u ->
                                if (idx > 0) HorizontalDivider()
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = u.displayName.ifBlank { "নামহীন শিক্ষার্থী" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "সমাধান: ${u.totalMcqSolved}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val meta = buildList {
                                        if (u.phone.isNotBlank()) add("ফোন: ${u.phone}")
                                        if (u.hscRoll.isNotBlank()) add("HSC রোল: ${u.hscRoll}")
                                        if (u.hscReg.isNotBlank()) add("HSC রেজি: ${u.hscReg}")
                                        if (u.hscRoll.isBlank() && u.sscRoll.isNotBlank()) add("SSC রোল: ${u.sscRoll}")
                                    }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (u.email.isNotBlank()) {
                                        Text(
                                            text = u.email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun AdminKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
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
private fun PasteImportDialog(
    customPdfPromptExtra: String = "",
    onDismiss: () -> Unit,
    onParse: (String, String) -> Unit
) {
    val context = LocalContext.current
    var raw by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("JSON") }
    val trimmed = raw.removePrefix("\uFEFF").trim()
    val looksLikeJson = trimmed.startsWith("[") || trimmed.startsWith("{") || trimmed.contains("```")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("টেক্সট / JSON পেস্ট করে ইম্পোর্ট") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("JSON", "TXT", "CSV").forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val pasted = readFullClipboardText(context)
                            if (pasted.isNotBlank()) {
                                raw = pasted
                                val pTrim = pasted.removePrefix("\uFEFF").trim()
                                if (pTrim.startsWith("[") || pTrim.startsWith("{") || pTrim.contains("```")) {
                                    format = "JSON"
                                }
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
                            .testTag("studio_paste_clipboard_btn")
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("পেস্ট করুন", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { copyAiJsonPrompt(context, customExtraRules = customPdfPromptExtra) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_copy_ai_prompt_btn")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI কমান্ড", maxLines = 1)
                    }
                }
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    label = { Text("প্রশ্নব্যাংক JSON / টেক্সট") },
                    placeholder = { Text("উপরের \"পেস্ট করুন\" বাটনে চাপ দিন") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                if (raw.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (format == "JSON" && !looksLikeJson) {
                                "সতর্কতা: JSON [ বা { দিয়ে শুরু হওয়া উচিত"
                            } else {
                                "ফরম্যাট: $format • ${raw.length} অক্ষর"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (format == "JSON" && !looksLikeJson) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { raw = "" },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("মুছুন")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onParse(raw, format) }, enabled = raw.isNotBlank()) {
                Text("পার্স করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun QuestionEditorDialog(
    title: String,
    initial: ParsedQuestionDraft,
    showPublishToggle: Boolean,
    initialPublishOrg: Boolean,
    onDismiss: () -> Unit,
    onSave: (ParsedQuestionDraft, Boolean) -> Unit
) {
    var text by remember { mutableStateOf(initial.text) }
    var passageTitle by remember { mutableStateOf(initial.passageTitle) }
    var passage by remember { mutableStateOf(initial.passage) }
    var passagePosition by remember { mutableStateOf(initial.passagePosition.ifBlank { "before" }) }
    var optA by remember { mutableStateOf(initial.optionA) }
    var optB by remember { mutableStateOf(initial.optionB) }
    var optC by remember { mutableStateOf(initial.optionC) }
    var optD by remember { mutableStateOf(initial.optionD) }
    var correctIdx by remember { mutableIntStateOf(initial.correctIndex) }
    var explanation by remember { mutableStateOf(initial.explanation) }
    var subject by remember { mutableStateOf(initial.subject) }
    var topic by remember { mutableStateOf(initial.topic) }
    var dayText by remember { mutableStateOf(initial.dayNumber.toString()) }
    var publishOrg by remember { mutableStateOf(initialPublishOrg) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = passageTitle,
                    onValueChange = { passageTitle = it },
                    label = { Text("প্যাসেজ শিরোনাম (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passage,
                    onValueChange = { passage = it },
                    label = { Text("প্যাসেজ / উদ্দীপক (ঐচ্ছিক, আন্ডারলাইন: <u>...</u>)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (passage.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = passagePosition != "after",
                            onClick = { passagePosition = "before" },
                            label = { Text("প্রশ্নের আগে") },
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = passagePosition == "after",
                            onClick = { passagePosition = "after" },
                            label = { Text("প্রশ্নের পরে") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("প্রশ্ন (আন্ডারলাইন: <u>শব্দ</u>)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("অপশন A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("অপশন B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("অপশন C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("অপশন D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("সঠিক উত্তর:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { i, lbl ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { correctIdx = i }) {
                            RadioButton(selected = correctIdx == i, onClick = { correctIdx = i })
                            Text(lbl)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Subject.entries.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.labelBn) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dayText, onValueChange = { dayText = it.filter(Char::isDigit).take(2) }, label = { Text("দিন") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("টপিক") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("ব্যাখ্যা (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
                if (showPublishToggle) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = publishOrg, onCheckedChange = { publishOrg = it })
                        Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            text = text.trim(),
                            passageTitle = passageTitle.trim(),
                            passage = passage.trim(),
                            passagePosition = if (passagePosition == "after") "after" else "before",
                            optionA = optA.trim(),
                            optionB = optB.trim(),
                            optionC = optC.trim(),
                            optionD = optD.trim(),
                            correctIndex = correctIdx,
                            explanation = explanation.trim(),
                            subject = subject,
                            topic = topic.trim(),
                            dayNumber = dayText.toIntOrNull()?.coerceIn(0, 22) ?: 0
                        ),
                        publishOrg
                    )
                },
                enabled = text.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank()
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun BulkUpdateDialog(
    count: Int,
    onDismiss: () -> Unit,
    onApply: (day: Int?, subject: Subject?, tag: String?) -> Unit
) {
    var dayText by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf<Subject?>(null) }
    var tag by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$count টি প্রশ্ন বাল্ক আপডেট") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                    label = { Text("নতুন দিন (খালি রাখলে পরিবর্তন হবে না)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Subject.entries.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = if (subject == s) null else s }, label = { Text(s.labelBn) })
                    }
                }
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("ট্যাগ যোগ করুন (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onApply(dayText.toIntOrNull()?.coerceIn(0, 22), subject, tag.ifBlank { null }) }) {
                Text("আপডেট করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
