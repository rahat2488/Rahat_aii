package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRecord
import com.example.data.model.AppConstants
import com.example.data.model.DayStreakSummary
import com.example.data.model.ExamHistory
import com.example.data.model.FontScaleMode
import com.example.data.model.Subject
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VocabAccent
import com.example.data.local.AdmissionPresets
import com.example.data.local.AutoStreakSnapshot
import com.example.data.local.StudentPrivacyAndTargets
import com.example.data.local.UniversityExamPreset
import com.example.data.local.UniversityGroup
import com.example.data.model.WeakTopic
import com.example.util.ResultCardData
import com.example.util.ResultCardExporter
import com.example.ui.components.AccountSecurityPasswordCard
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.BrandWordmarkBadge
import com.example.ui.components.Cumulative24DayRevisionCard
import com.example.ui.components.ExamTrendChart
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SmartRecommendationsCard
import com.example.ui.components.StudentAvatar
import com.example.ui.components.StudentResultComparisonAndTimeCard
import com.example.ui.components.SubjectDonutChart
import com.example.ui.components.SubjectProgressBar
import com.example.ui.components.ThemeSelectorRow
import com.example.ui.components.encodeAvatarUriToBase64
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsMenuScreen(
    userProfile: UserProfile?,
    userRole: UserRole,
    currentUserId: String,
    userEmail: String,
    examHistory: List<ExamHistory>,
    weakTopics: List<WeakTopic>,
    adminRecords: List<AdminRecord>,
    totalQuestions: Int,
    totalVocabMastered: Int,
    totalVocabCount: Int,
    themeMode: ThemeMode,
    vocabAccent: VocabAccent,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (VocabAccent) -> Unit,
    onReviewWeakTopic: (WeakTopic, Boolean) -> Unit,
    onLaunchWeakTopicsSession: () -> Unit,
    onBuildBackupJson: () -> String,
    onRestoreBackupFile: (fileName: String, bytes: ByteArray) -> Unit,
    onGrantAdmin: (uid: String, note: String) -> Unit,
    onRevokeAdmin: (uid: String) -> Unit,
    onToast: (String) -> Unit,
    onSignOut: () -> Unit,
    allUsersCount: Int = 0,
    onOpenAdminPanel: (() -> Unit)? = null,
    selectedTopics: Set<String> = emptySet(),
    onToggleFocusTopic: (String) -> Unit = {},
    dayStreakSummary: DayStreakSummary = DayStreakSummary(
        consecutiveDays = (userProfile?.streakDays ?: 0L).toInt(),
        totalCompletedDays = 0,
        nextTargetDay = 1,
        completedDayNumbers = emptySet()
    ),
    friendsCount: Int = 0,
    pendingFriendRequestCount: Int = 0,
    onOpenFriendsChat: () -> Unit = {},
    onUpdateProfile: (
        fullName: String,
        phone: String,
        hscRoll: String,
        hscReg: String,
        bio: String?,
        targetUnit: String?,
        batch: String?,
        photoData: String?
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    isEmailVerified: Boolean = false,
    onOpenEmailVerification: () -> Unit = {},
    fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    onSelectFontScale: (FontScaleMode) -> Unit = {},
    isOnline: Boolean = true,
    onOpenMeritList: (String) -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    onOpenCountdown: () -> Unit = {},
    examPresetCode: String = "DU",
    onSelectExamPreset: (UniversityExamPreset) -> Unit = {},
    onOpenFocusTimer: () -> Unit = {},
    onOpenInsightsBadges: () -> Unit = {},
    privacyAndTargets: StudentPrivacyAndTargets = StudentPrivacyAndTargets(),
    onUpdatePrivacyAndTargets: (StudentPrivacyAndTargets) -> Unit = {},
    autoStreak: AutoStreakSnapshot = AutoStreakSnapshot(),
    onOpenUnitExamHub: () -> Unit = {},
    savedQuestionsCount: Int = 0,
    onLaunchSavedReview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSuperAdmin = userRole == UserRole.SUPER_ADMIN
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var customTopicInput by remember { mutableStateOf("") }

    val now = remember { System.currentTimeMillis() }
    val dueWeakTopics = remember(weakTopics, now) {
        weakTopics.filter { !it.mastered && it.nextReviewMillis <= now }
            .sortedBy { it.nextReviewMillis }
    }
    val allActiveWeak = remember(weakTopics) {
        weakTopics.filter { !it.mastered }
    }

    val totalEnC = remember(examHistory) { examHistory.sumOf { it.englishCorrect } }
    val totalEnT = remember(examHistory) { examHistory.sumOf { it.englishTotal } }
    val totalBnC = remember(examHistory) { examHistory.sumOf { it.banglaCorrect } }
    val totalBnT = remember(examHistory) { examHistory.sumOf { it.banglaTotal } }
    val totalGkC = remember(examHistory) { examHistory.sumOf { it.gkCorrect } }
    val totalGkT = remember(examHistory) { examHistory.sumOf { it.gkTotal } }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminNote by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.Default) { onBuildBackupJson() }
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                onToast(if (ok) "ব্যাকআপ JSON সফলভাবে সংরক্ষিত হয়েছে!" else "ব্যাকআপ সংরক্ষণে সমস্যা হয়েছে।")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val (name, bytes) = withContext(Dispatchers.IO) {
                    var resolved = "restore.json"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) resolved = c.getString(0) ?: resolved
                    }
                    val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    resolved to data
                }
                if (bytes.isNotEmpty()) {
                    onRestoreBackupFile(name, bytes)
                    onToast("রিস্টোর ফাইল স্টুডিওর রিভিউ প্যানেলে লোড হয়েছে।")
                }
            }
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Executive Luxury Student Profile Header Card
        item(key = "profile_card") {
            LuxuryHeroCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Auto-Streak & Target Universities Executive Strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ChampagneGold.copy(alpha = 0.2f),
                            border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "অটো স্ট্রাইক: ${autoStreak.consecutiveDays} দিন (${autoStreak.todayPercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (privacyAndTargets.targetUniversities.isNotEmpty()) {
                            Text(
                                text = "লক্ষ্য: ${privacyAndTargets.targetUniversities.sorted().take(4).joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CleanWhite.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onOpenUnitExamHub,
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("B/D প্রশ্নব্যাংক ও মডেল টেস্ট", color = ChampagneGold, maxLines = 1)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showEditProfileDialog = true }
                                .testTag("profile_avatar_edit_btn")
                        ) {
                            StudentAvatar(
                                displayName = userProfile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                                photoData = userProfile?.photoData.orEmpty(),
                                photoUrl = userProfile?.photoUrl.orEmpty(),
                                size = 70.dp,
                                borderColor = ChampagneGold
                            )
                            Surface(
                                shape = CircleShape,
                                color = ChampagneGold,
                                border = BorderStroke(1.5.dp, Color(0xFF0D1B35)),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.CameraAlt,
                                        contentDescription = "ছবি পরিবর্তন করুন",
                                        tint = Color(0xFF1F1604),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { "রাহাত শিক্ষার্থী" } ?: "রাহাত শিক্ষার্থী",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CleanWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                BrandWordmarkBadge(compact = true)
                            }
                            if (userEmail.isNotBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CleanWhite.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = if (isEmailVerified) Color(0xFF1B5E20).copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isEmailVerified) Color(0xFF4CAF50).copy(alpha = 0.6f)
                                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isEmailVerified) Icons.Outlined.MarkEmailRead
                                                else Icons.Outlined.MarkEmailUnread,
                                                contentDescription = if (isEmailVerified) "ইমেইল ভেরিফাইড" else "ইমেইল আনভেরিফাইড",
                                                tint = if (isEmailVerified) Color(0xFF66BB6A)
                                                else MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (isEmailVerified) "ভেরিফাইড ✓" else "আনভেরিফাইড",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isEmailVerified) Color(0xFF81C784)
                                                else MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                            if (!userProfile?.bio.isNullOrBlank()) {
                                Text(
                                    text = userProfile.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CleanWhite.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                RoleBadge(role = userRole)
                                if (!userProfile?.targetUnit.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = userProfile.targetUnit,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (!userProfile?.batch.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = userProfile.batch,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_btn")
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "প্রোফাইল আপডেট করুন",
                                tint = ChampagneGold
                            )
                        }
                    }

                    val regMeta = buildList {
                        val p = userProfile?.phone.orEmpty()
                        val hRoll = userProfile?.hscRoll.orEmpty()
                        val hReg = userProfile?.hscReg.orEmpty()
                        val sRoll = userProfile?.sscRoll.orEmpty()
                        if (p.isNotBlank()) add("ফোন: $p")
                        if (hRoll.isNotBlank()) add("HSC রোল: $hRoll")
                        if (hReg.isNotBlank()) add("HSC রেজি.: $hReg")
                        if (hRoll.isBlank() && sRoll.isNotBlank()) add("SSC: $sRoll")
                    }.joinToString(" • ")
                    if (regMeta.isNotBlank()) {
                        Text(
                            text = regMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold.copy(alpha = 0.92f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showEditProfileDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CleanWhite),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = ChampagneGold)
                            Spacer(Modifier.width(6.dp))
                            Text("প্রোফাইল ও ছবি", maxLines = 1)
                        }
                        Button(
                            onClick = onOpenFriendsChat,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = Color(0xFF1F1604)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_open_friends_btn")
                        ) {
                            Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (pendingFriendRequestCount > 0) "বন্ধু ($pendingFriendRequestCount নতুন)"
                                else "বন্ধু ($friendsCount)",
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenEmailVerification,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isEmailVerified) Color(0xFF66BB6A).copy(alpha = 0.65f)
                            else ChampagneGold.copy(alpha = 0.55f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isEmailVerified) Color(0xFFA5D6A7) else CleanWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_email_verify_btn")
                    ) {
                        Icon(
                            imageVector = if (isEmailVerified) Icons.Outlined.MarkEmailRead
                            else Icons.Outlined.MarkEmailUnread,
                            contentDescription = null,
                            tint = if (isEmailVerified) Color(0xFF66BB6A)
                            else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEmailVerified) "ইমেইল ভেরিফিকেশন সম্পন্ন ✓"
                            else "ইমেইল ভেরিফিকেশন করুন",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = "UID: $currentUserId",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Prominent Admin Panel Shortcut for Admins & Super Admins
        if ((userRole == UserRole.ADMIN || userRole == UserRole.SUPER_ADMIN) && onOpenAdminPanel != null) {
            item(key = "admin_quick_entry") {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenAdminPanel() }
                        .testTag("menu_open_admin_panel")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "অ্যাডমিন প্যানেল খুলুন",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isSuperAdmin) "AI বাল্ক প্রশ্ন, রোল ম্যানেজার ও $allUsersCount জন শিক্ষার্থী"
                                    else "AI বাল্ক প্রশ্ন ও প্রশ্নব্যাংক পরিচালনা",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAdminPanel,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("প্রবেশ")
                        }
                    }
                }
            }
        }

        // Key Metrics Strip
        item(key = "metrics_strip") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    label = "স্ট্রাইক (${dayStreakSummary.totalCompletedDays}/২২)",
                    value = "${dayStreakSummary.consecutiveDays} দিন",
                    icon = Icons.Outlined.LocalFireDepartment
                )
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    label = "মোট সমাধান",
                    value = "${userProfile?.totalMcqSolved ?: 0}",
                    icon = Icons.Outlined.TaskAlt
                )
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    label = "ভোকাব আয়ত্ত",
                    value = "$totalVocabMastered/$totalVocabCount",
                    icon = Icons.Outlined.CheckCircle
                )
            }
        }

        // Exam Trend Chart
        item(key = "trend_chart") {
            ExamTrendChart(history = examHistory)
        }

        // Subject Practice Ratio Donut Chart
        item(key = "subject_donut_chart") {
            SubjectDonutChart(
                englishTotal = totalEnT,
                banglaTotal = totalBnT,
                gkTotal = totalGkT
            )
        }

        // Subject Accuracy Breakdown
        item(key = "subject_breakdown") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("বিষয়ভিত্তিক নির্ভুলতা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    SubjectProgressBar("English", totalEnC, totalEnT, MaterialTheme.colorScheme.primary)
                    SubjectProgressBar("বাংলা", totalBnC, totalBnT, MaterialTheme.colorScheme.secondary)
                    SubjectProgressBar("সাধারণ জ্ঞান (GK)", totalGkC, totalGkT, MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        // PART 06 — Result Comparison & Time Management (+1 / -0.25 / 0)
        item(key = "part6_result_comparison") {
            StudentResultComparisonAndTimeCard(examHistory = examHistory)
        }

        // PART 06 — Smart Recommendations (Real Data)
        item(key = "part6_smart_recommendations") {
            SmartRecommendationsCard(
                examHistory = examHistory,
                weakTopics = weakTopics,
                savedQuestionsCount = savedQuestionsCount,
                onLaunchWeakReview = onLaunchWeakTopicsSession,
                onLaunchSavedReview = onLaunchSavedReview
            )
        }

        // PART 06 — 24-Day Cumulative Revision Tracker (Day 06/12/18/24 + 1/3/7/15/30 Reminders)
        item(key = "part6_24day_revision") {
            Cumulative24DayRevisionCard(
                userId = currentUserId,
                weakTopics = weakTopics,
                savedQuestionsCount = savedQuestionsCount,
                onLaunchWeakReview = onLaunchWeakTopicsSession,
                onLaunchSavedReview = onLaunchSavedReview
            )
        }

        // Spaced Repetition Weak Topics Queue
        item(key = "weak_topics_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "দুর্বল টপিক রিভিউ কিউ (${dueWeakTopics.size}টি আজ প্রাপ্য)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "স্পেসড রিপিটিশন ব্যবধান: ১, ৩, ৭, ১৫ ও ৩০ দিন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (allActiveWeak.isNotEmpty()) {
                    Button(
                        onClick = onLaunchWeakTopicsSession,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("launch_weak_topics_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("রিভিউ", maxLines = 1)
                    }
                }
            }
        }

        if (allActiveWeak.isEmpty()) {
            item(key = "weak_empty") {
                BengaliEmptyState(
                    icon = Icons.Outlined.TaskAlt,
                    title = "কোনো দুর্বল টপিক বাকি নেই",
                    subtitle = "পরীক্ষায় ভুল হওয়া প্রশ্নগুলো স্বয়ংক্রিয়ভাবে এখানে ১/৩/৭/১৫/৩০ দিনের রিভিউ কিউতে যুক্ত হবে।"
                )
            }
        } else {
            items(allActiveWeak.take(15), key = { it.id }) { wt ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = wt.questionText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${Subject.fromRaw(wt.subject).labelBn} • ব্যবধান ${wt.intervalDays} দিন • ভুল ${wt.mistakeCount} বার",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onReviewWeakTopic(wt, true) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("মনে আছে", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onReviewWeakTopic(wt, false) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("আবার ভুল", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Recent Exam History
        if (examHistory.isNotEmpty()) {
            item(key = "history_title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("সাম্প্রতিক পরীক্ষার ইতিহাস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            items(examHistory.take(10), key = { it.id }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                val tsText = item.createdAt?.toDate()?.let { dateFmt.format(it) } ?: ""
                                Text(
                                    text = "সঠিক ${item.correctCount} • ভুল ${item.wrongCount} • স্কিপ ${item.skippedCount} ${if (tsText.isNotBlank()) "• $tsText" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "%.2f/%.0f".format(item.score, item.maxScore),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenMeritList(item.title) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("মেরিট লিস্ট", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val data = ResultCardData.fromHistory(item, userProfile)
                                    ResultCardExporter.sharePdf(context, data)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("PDF শেয়ার", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore
        item(key = "backup_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ব্যাকআপ ও রিস্টোর (JSON)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "বর্তমানে $totalQuestions টি প্রশ্ন প্রশ্নব্যাংকে আছে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("rahat_ai_backup_${System.currentTimeMillis()}.json") },
                            enabled = totalQuestions > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("এক্সপোর্ট", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("রিস্টোর", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Theme & Accent Settings
        item(key = "settings_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("থিম, ফন্ট সাইজ ও ভয়েস সেটিংস", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ThemeSelectorRow(selectedTheme = themeMode, onSelect = onSelectTheme)
                    Text("ফন্ট সাইজ (পড়ার সুবিধা অনুযায়ী)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FontScaleMode.entries.forEach { scale ->
                            FilterChip(
                                selected = scale == fontScaleMode,
                                onClick = { onSelectFontScale(scale) },
                                label = { Text(scale.labelBn) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("font_scale_${scale.name.lowercase()}")
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isOnline) "স্ট্যাটাস: অনলাইন • প্রশ্নব্যাংক স্বয়ংক্রিয়ভাবে অফলাইনে সংরক্ষিত হচ্ছে।"
                            else "স্ট্যাটাস: অফলাইন • সংরক্ষিত প্রশ্ন ও ভোকাব ব্যবহার করা হচ্ছে।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text("বিশ্ববিদ্যালয় পরীক্ষার নিয়ম প্রিসেট", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AdmissionPresets.ALL.forEach { preset ->
                            FilterChip(
                                selected = preset.code.equals(examPresetCode, ignoreCase = true),
                                onClick = { onSelectExamPreset(preset) },
                                label = { Text("${preset.code} (-${preset.negativeMark})") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("exam_preset_${preset.code.lowercase()}")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenAiCoach,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("AI স্টাডি কোচ", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCountdown,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("কাউন্টডাউন ও অ্যালার্ম", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenFocusTimer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("ফোকাস ও ঘণ্টার লক্ষ্য", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenInsightsBadges,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("ব্যাজ ও প্রেডিক্টর", maxLines = 1)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ভোকাব উচ্চারণ অ্যাক্সেন্ট", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VocabAccent.entries.forEach { opt ->
                                val sel = opt == vocabAccent
                                Surface(
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectAccent(opt) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // PART 04 — Target Universities, Daily Question Target & Privacy Controls
        item(key = "target_universities_privacy_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("profile_targets_privacy_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "লক্ষ্য বিশ্ববিদ্যালয় ও দৈনিক টার্গেট",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UniversityGroup.entries.forEach { univ ->
                            val selected = univ.code in privacyAndTargets.targetUniversities
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = privacyAndTargets.targetUniversities.toMutableSet()
                                    if (!updated.add(univ.code)) updated.remove(univ.code)
                                    onUpdatePrivacyAndTargets(privacyAndTargets.copy(targetUniversities = updated))
                                },
                                label = { Text(univ.code) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Text(
                        text = "দৈনিক প্রশ্ন সমাধানের লক্ষ্য: ${privacyAndTargets.dailyQuestionTarget}টি",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(25, 50, 75, 100, 150).forEach { target ->
                            FilterChip(
                                selected = privacyAndTargets.dailyQuestionTarget == target,
                                onClick = {
                                    onUpdatePrivacyAndTargets(privacyAndTargets.copy(dailyQuestionTarget = target))
                                },
                                label = { Text("$target") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Text(
                        text = "প্রাইভেসি নিয়ন্ত্রণ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("মেরিট লিস্টে নাম প্রদর্শন", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = privacyAndTargets.showOnMeritList,
                            onCheckedChange = {
                                onUpdatePrivacyAndTargets(privacyAndTargets.copy(showOnMeritList = it))
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("বন্ধু রিকোয়েস্ট গ্রহণ করুন", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = privacyAndTargets.allowFriendRequests,
                            onCheckedChange = {
                                onUpdatePrivacyAndTargets(privacyAndTargets.copy(allowFriendRequests = it))
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("রোল/রেজি নম্বর গোপন রাখুন", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = privacyAndTargets.hideAcademicNumbers,
                            onCheckedChange = {
                                onUpdatePrivacyAndTargets(privacyAndTargets.copy(hideAcademicNumbers = it))
                            }
                        )
                    }
                }
            }
        }

        // Student Focus Topics Selector (Settings)
        item(key = "focus_topics_card") {
            val defaultTopics = remember {
                listOf(
                    "সন্ধি", "সমাস", "কারক ও বিভক্তি", "পদ প্রকরণ", "বাক্য শুদ্ধি",
                    "বাগধারা", "Tense", "Right Form of Verbs", "Preposition",
                    "Narration", "Voice", "Synonym & Antonym", "মুক্তিযুদ্ধ",
                    "বাংলাদেশের সংবিধান", "আন্তর্জাতিক সংস্থা", "সাম্প্রতিক GK"
                )
            }
            val mergedTopics = remember(defaultTopics, selectedTopics) {
                (defaultTopics + selectedTopics.sorted()).distinct()
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("পছন্দের টপিক নির্বাচন (সেটিংস)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "আপনি যে টপিকগুলোতে বেশি ফোকাস করতে চান সেগুলো সিলেক্ট করে রাখুন (নির্বাচিত: ${selectedTopics.size}টি)।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        mergedTopics.forEach { topic ->
                            val isSelected = topic in selectedTopics
                            FilterChip(
                                selected = isSelected,
                                onClick = { onToggleFocusTopic(topic) },
                                label = { Text(topic, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customTopicInput,
                            onValueChange = { customTopicInput = it },
                            label = { Text("নিজের টপিক যোগ করুন") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val t = customTopicInput.trim()
                                if (t.isNotEmpty()) {
                                    if (t !in selectedTopics) onToggleFocusTopic(t)
                                    customTopicInput = ""
                                }
                            },
                            enabled = customTopicInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("যোগ")
                        }
                    }
                }
            }
        }

        // Super Admin Role Manager (visible ONLY for super_admin)
        if (isSuperAdmin) {
            item(key = "super_admin_panel") {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.72f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("সুপার অ্যাডমিন প্যানেল", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "নিবন্ধিত শিক্ষার্থী: $allUsersCount জন\nসংরক্ষিত সুপার অ্যাডমিন UID সমূহ:\n${AppConstants.SUPER_ADMIN_UIDS.joinToString("\n")}",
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
                        Button(
                            onClick = {
                                if (newAdminUid.isNotBlank()) {
                                    onGrantAdmin(newAdminUid, newAdminNote)
                                    newAdminUid = ""
                                    newAdminNote = ""
                                }
                            },
                            enabled = newAdminUid.length >= 6,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_admin_button")
                        ) {
                            Text("অ্যাডমিন ভূমিকা দিন")
                        }

                        if (adminRecords.isNotEmpty()) {
                            adminRecords.forEach { rec ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.targetUid.ifBlank { rec.id },
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (rec.note.isNotBlank()) {
                                            Text(rec.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onRevokeAdmin(rec.targetUid.ifBlank { rec.id }) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "অ্যাডমিন বাতিল", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // PART 06 — Password Change / Account Security
        item(key = "part6_password_security") {
            AccountSecurityPasswordCard(
                userEmail = userEmail,
                isOnline = isOnline,
                onToast = onToast
            )
        }

        // Sign Out Button
        item(key = "sign_out_card") {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("সাইন আউট", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEditProfileDialog) {
        EditStudentProfileDialog(
            initialName = userProfile?.displayName.orEmpty(),
            initialPhone = userProfile?.phone.orEmpty(),
            initialHscRoll = userProfile?.hscRoll.orEmpty(),
            initialHscReg = userProfile?.hscReg.orEmpty(),
            initialBio = userProfile?.bio.orEmpty(),
            initialTargetUnit = userProfile?.targetUnit.orEmpty(),
            initialBatch = userProfile?.batch.orEmpty(),
            initialPhotoData = userProfile?.photoData.orEmpty(),
            initialPhotoUrl = userProfile?.photoUrl.orEmpty(),
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, phone, roll, reg, bio, targetUnit, batch, photoData ->
                onUpdateProfile(name, phone, roll, reg, bio, targetUnit, batch, photoData)
                showEditProfileDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditStudentProfileDialog(
    initialName: String,
    initialPhone: String,
    initialHscRoll: String,
    initialHscReg: String,
    initialBio: String,
    initialTargetUnit: String,
    initialBatch: String,
    initialPhotoData: String,
    initialPhotoUrl: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        roll: String,
        reg: String,
        bio: String,
        targetUnit: String,
        batch: String,
        photoData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var hscRoll by remember(initialHscRoll) { mutableStateOf(initialHscRoll) }
    var hscReg by remember(initialHscReg) { mutableStateOf(initialHscReg) }
    var bio by remember(initialBio) { mutableStateOf(initialBio) }
    var targetUnit by remember(initialTargetUnit) { mutableStateOf(initialTargetUnit) }
    var batch by remember(initialBatch) { mutableStateOf(initialBatch) }
    var photoData by remember(initialPhotoData) { mutableStateOf(initialPhotoData) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val unitOptions = remember { listOf("DU B", "DU D", "RU", "JU", "CU", "GST", "BCS") }
    val batchOptions = remember { listOf("HSC 2025", "HSC 2026", "HSC 2027", "Second Timer") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            errorMsg = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeAvatarUriToBase64(context, uri, targetSizePx = 224)
                }
                if (encoded != null) {
                    photoData = encoded
                } else {
                    errorMsg = "ছবিটি প্রসেস করা যায়নি। ছোট আকারের ছবি বেছে নিন।"
                }
                isProcessingPhoto = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("প্রোফাইল আপডেট করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Zero-permission Photo Picker avatar header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        StudentAvatar(
                            displayName = fullName.ifBlank { "শিক্ষার্থী" },
                            photoData = photoData,
                            photoUrl = initialPhotoUrl,
                            size = 82.dp,
                            borderColor = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier.size(28.dp).align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.CameraAlt,
                                    contentDescription = "ছবি বাছাই করুন",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto,
                            modifier = Modifier.height(48.dp).testTag("pick_profile_photo_btn")
                        ) {
                            Text(if (isProcessingPhoto) "প্রসেস হচ্ছে..." else "ছবি পরিবর্তন করুন")
                        }
                        if (photoData.isNotBlank()) {
                            TextButton(
                                onClick = { photoData = "" },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("মুছুন", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("পূর্ণ নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_edit_name_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 240) bio = it },
                    label = { Text("নিজের সম্পর্কে (বায়ো)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("টার্গেট ইউনিট", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    unitOptions.forEach { unit ->
                        FilterChip(
                            selected = targetUnit == unit,
                            onClick = { targetUnit = if (targetUnit == unit) "" else unit },
                            label = { Text(unit) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text("ব্যাচ", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    batchOptions.forEach { b ->
                        FilterChip(
                            selected = batch == b,
                            onClick = { batch = if (batch == b) "" else b },
                            label = { Text(b) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                    label = { Text("মোবাইল নাম্বার") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hscRoll,
                    onValueChange = { hscRoll = it.filter(Char::isDigit).take(12); errorMsg = null },
                    label = { Text("HSC রোল নম্বর *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_edit_roll_input")
                )
                OutlinedTextField(
                    value = hscReg,
                    onValueChange = { hscReg = it.filter(Char::isDigit).take(15); errorMsg = null },
                    label = { Text("HSC রেজিস্ট্রেশন নম্বর *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_edit_reg_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> errorMsg = "অনুগ্রহ করে সঠিক নাম লিখুন।"
                        hscRoll.length < 4 -> errorMsg = "সঠিক HSC রোল নম্বর লিখুন।"
                        hscReg.length < 4 -> errorMsg = "সঠিক HSC রেজিস্ট্রেশন নম্বর লিখুন।"
                        else -> onSave(
                            fullName.trim(),
                            phone.trim(),
                            hscRoll.trim(),
                            hscReg.trim(),
                            bio.trim(),
                            targetUnit.trim(),
                            batch.trim(),
                            photoData
                        )
                    }
                },
                enabled = !isProcessingPhoto,
                modifier = Modifier.testTag("settings_save_profile_btn")
            ) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
