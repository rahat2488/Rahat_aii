package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.local.GrandTestSchedule
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStudyConfig
import com.example.data.local.AutoStreakSnapshot
import com.example.data.local.UniversityCountdownItem
import com.example.data.local.computeDashboardMetrics
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shuffle
import com.example.data.model.ActiveSession
import com.example.data.model.DailyProgress
import com.example.data.model.DayStreakSummary
import com.example.data.model.ExamHistory
import com.example.data.model.Question
import com.example.data.model.StudyCurriculum
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WeakTopic
import com.example.data.model.computeDayStreakSummary
import com.example.ui.components.BrandWordmarkBadge
import com.example.ui.components.LuxuryFolderCard
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.RoleBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EnglishFontFamily
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    profile: UserProfile?,
    role: UserRole,
    currentDay: Int,
    questions: List<Question>,
    vocabCount: Int,
    vocabMasteredCount: Int,
    activeSessions: List<ActiveSession>,
    examHistory: List<ExamHistory>,
    weakTopics: List<WeakTopic>,
    dailyProgress: Map<Int, DailyProgress>,
    onOpenSearch: () -> Unit,
    onNavigateRoutine: () -> Unit,
    onNavigateVocab: () -> Unit,
    onNavigateStudio: () -> Unit,
    onNavigateAnalytics: () -> Unit,
    onResumeSession: (ActiveSession) -> Unit,
    onDiscardSession: (String) -> Unit,
    onStartQuickWeakReview: () -> Unit,
    isGuest: Boolean = false,
    onRequestLogin: () -> Unit = {},
    onOpenAdminPanel: (() -> Unit)? = null,
    onNavigateVaultUpload: () -> Unit = onNavigateStudio,
    onNavigateUnitFolders: () -> Unit = onNavigateStudio,
    appConfig: AppStudyConfig = AppStudyConfig(),
    onAddFocusMinutes: (Int) -> Unit = {},
    dayStreakSummary: DayStreakSummary = computeDayStreakSummary(dailyProgress),
    pendingFriendRequestCount: Int = 0,
    onToggleDayRoutineDone: (Int, Boolean) -> Unit = { _, _ -> },
    onNavigateFriends: () -> Unit = {},
    onNavigateProfile: () -> Unit = onNavigateAnalytics,
    isEmailVerified: Boolean = true,
    onOpenEmailVerification: () -> Unit = {},
    examCountdowns: List<UniversityCountdownItem> = emptyList(),
    isOnline: Boolean = true,
    bookmarkedQuestionCount: Int = 0,
    activeBattlesCount: Int = 0,
    onNavigateCountdown: () -> Unit = {},
    onNavigateMistakeNotebook: () -> Unit = onStartQuickWeakReview,
    onNavigateRevisionNotes: () -> Unit = {},
    onNavigateLiveBattle: () -> Unit = onNavigateFriends,
    onOpenAiCoach: () -> Unit = {},
    onNavigateFocusTimer: () -> Unit = {},
    onNavigateWrittenAi: () -> Unit = {},
    onNavigateCurrentAffairs: () -> Unit = {},
    onNavigateStudyGroups: () -> Unit = {},
    onNavigateInsightsBadges: () -> Unit = {},
    onStartGrandTest: () -> Unit = {},
    dailyQuestionTarget: Int = 50,
    onNavigateSubjectHub: () -> Unit = {},
    onNavigateUniversityBank: () -> Unit = {},
    onNavigateSmartPractice: () -> Unit = {},
    onNavigatePdfLibrary: () -> Unit = {},
    onNavigateAiAssistant: () -> Unit = {},
    autoStreak: AutoStreakSnapshot = AutoStreakSnapshot(),
    onNavigateUnitExamHub: () -> Unit = onNavigateUnitFolders,
    modifier: Modifier = Modifier
) {
    val todayProg = dailyProgress[currentDay]
    val todayPctInt = todayProg?.completionPercent ?: 0
    val todayPct = (todayPctInt / 100f).coerceIn(0f, 1f)
    val total22DaysPct = remember(dailyProgress) {
        val sumPct = (1..22).sumOf { day -> dailyProgress[day]?.completionPercent ?: 0 }
        (sumPct / 22).coerceIn(0, 100)
    }
    val latestExam = examHistory.firstOrNull()
    val now = System.currentTimeMillis()
    val dueWeakCount = weakTopics.count { !it.mastered && it.nextReviewMillis <= now }
    val dayPlan = StudyCurriculum.routine22Days.getOrNull(currentDay - 1)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Offline Study Indicator
        if (!isOnline) {
            item(key = "offline_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = "অফলাইন স্টাডি মোড চালু — সংরক্ষিত প্রশ্ন ও ভোকাব পড়তে পারবেন।",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Live University Exam Countdown Strip
        item(key = "home_countdown_strip") {
            val nearest = remember(examCountdowns) {
                examCountdowns
                    .filter { it.examDateMillis > 0L && (it.daysRemaining() ?: -1L) >= 0L }
                    .sortedBy { it.examDateMillis }
                    .firstOrNull()
            }
            val daysLeft = nearest?.daysRemaining()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigateCountdown() }
                    .testTag("home_countdown_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nearest != null) "${nearest.nameBn} (${nearest.shortCode})"
                            else "ভর্তি পরীক্ষার কাউন্টডাউন সেট করুন",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (nearest != null && daysLeft != null) {
                                when {
                                    daysLeft > 0 -> "বাকি আছে $daysLeft দিন • উইজেটে পিন করুন"
                                    else -> "আজই ভর্তি পরীক্ষা! শুভকামনা!"
                                }
                            } else "তারিখ বসিয়ে ফোনের হোম স্ক্রিনে পিন করুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (daysLeft != null) {
                        Surface(
                            color = BurgundyRoyal,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "${daysLeft}d",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = EnglishFontFamily),
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "উইজেট পিন করুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Admin Announcement (only when explicitly enabled)
        if (appConfig.announcementEnabled && appConfig.announcementText.isNotBlank()) {
            item(key = "admin_announcement_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = appConfig.announcementText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Sleek Compact Email Verification Strip (only when unverified)
        if (!isGuest && !isEmailVerified) {
            item(key = "email_verification_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_email_verify_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.MarkEmailUnread,
                            contentDescription = "ইমেইল ভেরিফিকেশন বাকি",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ইমেইল ভেরিফিকেশন বাকি — লিংক যাচাই করুন",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenEmailVerification,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_email_verify_btn")
                        ) {
                            Text("ভেরিফাই", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Premium Sleek Hero Card — Midnight Navy + Obsidian + Champagne Gold + Day Progress %
        item(key = "home_hero") {
            LuxuryHeroCard {
                Box(modifier = Modifier.padding(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onNavigateProfile() }
                                        .testTag("home_profile_avatar_btn")
                                ) {
                                    StudentAvatar(
                                        displayName = profile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                                        photoData = profile?.photoData.orEmpty(),
                                        photoUrl = profile?.photoUrl.orEmpty(),
                                        size = 46.dp,
                                        borderColor = ChampagneGold
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "স্বাগতম, ${profile?.displayName?.substringBefore(' ') ?: "শিক্ষার্থী"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CleanWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isGuest) {
                                            Surface(
                                                color = ChampagneGold.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "গেস্ট মোড",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGold,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                )
                                            }
                                        } else {
                                            RoleBadge(role = role)
                                        }
                                        Text(
                                            text = "দিন $currentDay / ২২",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = ChampagneGold.copy(alpha = 0.9f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            if (isGuest) {
                                Button(
                                    onClick = onRequestLogin,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = Color(0xFF1E1504)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_guest_login_chip")
                                ) {
                                    Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("লগইন", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            } else if ((role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN) && onOpenAdminPanel != null) {
                                OutlinedButton(
                                    onClick = onOpenAdminPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_admin_chip")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("অ্যাডমিন", maxLines = 1)
                                }
                            }
                        }

                        // Clean Percentage Progress Panel (Day-based study % + Streak + Overall %)
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                ProgressRing(
                                    progress = todayPct,
                                    size = 76.dp,
                                    centerTop = "$todayPctInt%",
                                    centerBottom = "দিন $currentDay"
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MiniStatPill(
                                            icon = Icons.Outlined.LocalFireDepartment,
                                            text = "${dayStreakSummary.consecutiveDays} দিন স্ট্রাইক",
                                            tint = if (todayPctInt == 100) Color(0xFF16A34A) else MaterialTheme.colorScheme.secondary
                                        )
                                        MiniStatPill(
                                            icon = Icons.Outlined.AutoAwesome,
                                            text = "মোট $total22DaysPct%",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "সম্পন্ন: ${dayStreakSummary.totalCompletedDays}/২২ দিন • সর্বশেষ স্কোর: " +
                                            if (latestExam != null) "%.1f/%.0f".format(latestExam.score, latestExam.maxScore)
                                            else "—",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Subtle 1..22 Day Streak Dot Strip right inside the hero!
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        for (day in 1..22) {
                                            val dayPct = dailyProgress[day]?.completionPercent ?: 0
                                            val isCur = day == currentDay
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(if (isCur) 7.dp else 5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(
                                                        when {
                                                            dayPct == 100 -> Color(0xFF16A34A)
                                                            dayPct > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                            isCur -> MaterialTheme.colorScheme.secondary
                                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                                        }
                                                    )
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

        // Daily Focus Hours Progress Strip (Customizable Hour Target!)
        item(key = "home_focus_hours_strip") {
            val targetHrs = appConfig.dailyFocusTargetHours.coerceIn(1, 16)
            val focusMin = appConfig.focusMinutesToday.coerceAtLeast(0)
            val focusFrac = (focusMin.toFloat() / (targetHrs * 60)).coerceIn(0f, 1f)
            val doneHrsLabel = String.format(Locale.US, "%.1f", focusMin / 60.0)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigateFocusTimer() }
                    .testTag("home_focus_hours_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("আজকের স্টাডি ফোকাস লক্ষ্য", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$doneHrsLabel / $targetHrs ঘণ্টা সম্পন্ন • ট্যাপ করে ঘণ্টা সেট/টাইমার চালু করুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${(focusFrac * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { focusFrac },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // Featured Weekly Live Grand Model Test Banner
        item(key = "home_grand_test_banner") {
            val grand = remember { GrandTestSchedule.currentStatus() }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onStartGrandTest() }
                    .testTag("home_grand_test_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0F172A),
                                    Color(0xFF1E3A8A),
                                    Color(0xFF0D9488)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = grand.headlineBn,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = grand.countdownBn,
                                color = Color(0xFFDBEAFE),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(color = Color(0xFFFDE047), shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "শুরু",
                                color = Color(0xFF0F172A),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // NEW PREMIUM MODEL — Clean Luxury Folder Grid (Zero Duplicates!)
        item(key = "home_luxury_folders_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    text = "প্রিমিয়াম স্টাডি ফোল্ডার",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "সব প্রস্তুতি এক জায়গায়",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
        }

        item(key = "luxury_folder_qb_mt_hub") {
            LuxuryFolderCard(
                title = "প্রশ্নব্যাংক ও মডেল টেস্ট",
                subtitle = "B ইউনিট • D ইউনিট • দিনভিত্তিক ও সমন্বিত এলোমেলো পরীক্ষা",
                tabLabel = "MAIN EXAM VAULT",
                badge = "${questions.size} Q",
                accentColor = Color(0xFF0D1B35),
                icon = Icons.Outlined.Folder,
                highlightBorder = true,
                onClick = onNavigateUnitExamHub,
                modifier = Modifier.fillMaxWidth().testTag("home_luxury_qb_mt_hub")
            )
        }

        item(key = "luxury_folder_routine_22") {
            LuxuryFolderCard(
                title = "২২ দিনের রুটিন ও এক্সাম",
                subtitle = "টপিকভিত্তিক সিরিয়াল পড়া • দিন ১–২২ প্রস্তুতি ও দৈনিক প্র্যাকটিস",
                tabLabel = "22-DAY ROUTINE",
                badge = "দিন $currentDay/২২",
                accentColor = Color(0xFF0D9488),
                icon = Icons.Outlined.CalendarMonth,
                progress = todayPct,
                highlightBorder = true,
                onClick = onNavigateRoutine,
                modifier = Modifier.fillMaxWidth().testTag("home_luxury_routine_22")
            )
        }

        item(key = "part4_tools_row_1") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LuxuryFolderCard(
                    title = "বিষয়ভিত্তিক হাব",
                    subtitle = "বাংলা, English, GK, Mixed",
                    tabLabel = "SUBJECTS",
                    badge = "4",
                    accentColor = Color(0xFF0D1B35),
                    icon = Icons.Outlined.School,
                    onClick = onNavigateSubjectHub,
                    modifier = Modifier.weight(1f).testTag("home_folder_subject_hub")
                )
                LuxuryFolderCard(
                    title = "বিশ্ববিদ্যালয় ব্যাংক",
                    subtitle = "DU, CU, RU, JU, GST, BUP",
                    tabLabel = "PYQ BANK",
                    badge = "9 UNI",
                    accentColor = BurgundyRoyal,
                    icon = Icons.Outlined.AccountBalance,
                    onClick = onNavigateUniversityBank,
                    modifier = Modifier.weight(1f).testTag("home_folder_university_bank")
                )
            }
        }

        item(key = "part4_tools_row_2") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LuxuryFolderCard(
                    title = "স্মার্ট প্র্যাকটিস",
                    subtitle = "৮ মোড ও অদেখা ট্র্যাকার",
                    tabLabel = "SMART",
                    badge = "8x",
                    accentColor = Color(0xFF0F766E),
                    icon = Icons.Outlined.Shuffle,
                    onClick = onNavigateSmartPractice,
                    modifier = Modifier.weight(1f).testTag("home_folder_smart_practice")
                )
                LuxuryFolderCard(
                    title = "PDF লাইব্রেরি",
                    subtitle = "নোটস, বুকমার্ক ও প্রিন্ট PDF",
                    tabLabel = "LIBRARY",
                    badge = "PDF",
                    accentColor = Color(0xFF936A1C),
                    icon = Icons.Outlined.PictureAsPdf,
                    onClick = onNavigatePdfLibrary,
                    modifier = Modifier.weight(1f).testTag("home_folder_pdf_library")
                )
            }
        }

        item(key = "part4_tools_row_3") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LuxuryFolderCard(
                    title = "AI স্টাডি অ্যাসিস্ট্যান্ট",
                    subtitle = "প্রশ্ন, ব্যাকরণ, প্যাসেজ ও সাজেশন",
                    tabLabel = "AI TUTOR",
                    badge = "3x AI",
                    accentColor = Color(0xFF4F46E5),
                    icon = Icons.Outlined.AutoAwesome,
                    onClick = onNavigateAiAssistant,
                    modifier = Modifier.weight(1f).testTag("home_folder_ai_assistant")
                )
                LuxuryFolderCard(
                    title = "কাস্টম ফোকাস টাইমার",
                    subtitle = "নিজের সময়, বিরতি ও শিডিউল",
                    tabLabel = "TIMER",
                    badge = "CUSTOM",
                    accentColor = Color(0xFF15803D),
                    icon = Icons.Outlined.Timer,
                    onClick = onNavigateFocusTimer,
                    modifier = Modifier.weight(1f).testTag("home_folder_custom_timer")
                )
            }
        }

        // Automatic Streak Percentage Card
        item(key = "auto_streak_live_card") {
            LuxuryHeroCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("home_auto_streak_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "অটোমেটিক স্ট্রাইক ও দৈনিক অগ্রগতি",
                                style = MaterialTheme.typography.titleSmall,
                                color = CleanWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "যেকোনো বিষয়ে ঢুকে পড়লেই স্বয়ংক্রিয়ভাবে স্ট্রাইক ও % কাউন্ট হবে",
                                style = MaterialTheme.typography.labelSmall,
                                color = CleanWhite.copy(alpha = 0.8f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ChampagneGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) {
                            Text(
                                text = "${autoStreak.consecutiveDays} দিন • ${autoStreak.todayPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (autoStreak.todayPercent / 100f).coerceIn(0f, 1f) },
                        color = ChampagneGold,
                        trackColor = CleanWhite.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                    )
                    val activeNames = if (autoStreak.visitedPillarsToday.isEmpty()) {
                        "আজ এখনো কোনো বিষয়ে প্রবেশ করা হয়নি — যেকোনো ফোল্ডারে ঢুকলেই শুরু হবে!"
                    } else {
                        "আজ সক্রিয়: ${autoStreak.visitedPillarsToday.sorted().joinToString(" • ")}"
                    }
                    Text(
                        text = activeNames,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold.copy(alpha = 0.92f)
                    )
                }
            }
        }

        // Personal Preparation Dashboard (Real Data)
        item(key = "part4_dashboard_metrics") {
            val metrics = remember(examHistory) { computeDashboardMetrics(examHistory) }
            val safeDailyTarget = dailyQuestionTarget.coerceAtLeast(10)
            val remainingToday = (safeDailyTarget - metrics.todaySolved.toInt()).coerceAtLeast(0)
            val dailyRatio = (metrics.todaySolved.toFloat() / safeDailyTarget).coerceIn(0f, 1f)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().testTag("home_personal_metrics_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ব্যক্তিগত প্রস্তুতি ড্যাশবোর্ড",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "আজ বাকি: $remainingToday টি",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurgundyRoyal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { dailyRatio },
                        color = ChampagneGold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "দৈনিক টার্গেট: ${metrics.todaySolved} / $safeDailyTarget • মোট সমাধান: ${metrics.totalSolved} টি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            "পরীক্ষা" to "${metrics.totalAttempts}",
                            "গড় স্কোর" to "${metrics.averagePct}%",
                            "সেরা স্কোর" to "${metrics.bestPct}%",
                            "স্ট্রাইক" to "${dayStreakSummary.consecutiveDays} দিন"
                        ).forEach { (lbl, value) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "সাপ্তাহিক: ${metrics.weeklyExams} পরীক্ষা (গড় ${metrics.weeklyAvgPct}%) • মাসিক: ${metrics.monthlyExams} পরীক্ষা (গড় ${metrics.monthlyAvgPct}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (examHistory.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "সাম্প্রতিক ফলাফল",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            examHistory.take(3).forEach { eh ->
                                val pct = if (eh.maxScore > 0) ((eh.score / eh.maxScore) * 100).toInt() else 0
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = eh.title.ifBlank { "পরীক্ষা" },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", eh.score)}/${String.format(Locale.US, "%.0f", eh.maxScore)} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Resume Active Session Banner (only when a live exam/session is paused)
        activeSessions.firstOrNull()?.let { session ->
            item(key = "resume_active_session") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${session.answeredCount}/${session.totalQuestions} উত্তর দেওয়া • অসমাপ্ত",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Button(
                                onClick = { onResumeSession(session) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("resume_session_btn")
                            ) {
                                Text("চালিয়ে যান", maxLines = 1)
                            }
                            Text(
                                text = "বাতিল",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier
                                    .padding(top = 4.dp, end = 6.dp)
                                    .clickable { onDiscardSession(session.id) }
                            )
                        }
                    }
                }
            }
        }

        // Today's Routine Focus Card
        if (dayPlan != null) {
            item(key = "today_routine_focus") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateRoutine() }
                        .testTag("today_routine_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                                    text = "আজকের টার্গেট • ${dayPlan.titleBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "সব ২২ দিন →",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        RoutineLine("English", dayPlan.englishTopic)
                        RoutineLine("বাংলা", dayPlan.banglaTopic)
                        RoutineLine("GK", dayPlan.gkTopic)
                    }
                }
            }
        }

        // Guest Prompt (only for guest users)
        if (isGuest) {
            item(key = "guest_prompt_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onRequestLogin() }
                        .testTag("home_guest_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ফ্রি রেজিস্ট্রেশন / লগইন করুন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "নাম, রোল ও রেজি দিয়ে OMR পরীক্ষাসহ সব সুবিধা চালু করুন।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onRequestLogin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("লগইন")
                        }
                    }
                }
            }
        }

        // Motivational Quote Footer
        if (appConfig.dailyQuote.isNotBlank()) {
            item(key = "home_quote_footer") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "“${appConfig.dailyQuote}”",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }

        // Quick Actions strip at bottom
        item(key = "home_quick_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onNavigateRoutine,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_start_routine_btn")
                ) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("অনুশীলন শুরু", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNavigateVaultUpload,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_upload_btn")
                ) {
                    Icon(Icons.Outlined.CloudUpload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ফাইল আপলোড", maxLines = 1)
                }
            }
        }

        item(key = "home_bottom_spacer") { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun CompactFolderTile(
    title: String,
    subtitle: String,
    badge: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.09f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StudyFocusTimerCard(
    totalMinutesToday: Int,
    onSessionCompleted: (Int) -> Unit
) {
    var presetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember(presetMinutes) { mutableIntStateOf(presetMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (isRunning && remainingSeconds == 0) {
            isRunning = false
            onSessionCompleted(presetMinutes)
            remainingSeconds = presetMinutes * 60
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = "%02d:%02d".format(mins, secs)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, Color(0xFF0D9488).copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF0D9488).copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp)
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
                    Icon(
                        Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = Color(0xFF0D9488),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "স্টাডি ফোকাস টাইমার",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "আজকের ফোকাস স্টাডি: $totalMinutesToday মিনিট",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0D9488)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(25, 45, 60).forEach { m ->
                    FilterChip(
                        selected = presetMinutes == m,
                        onClick = {
                            isRunning = false
                            presetMinutes = m
                            remainingSeconds = m * 60
                        },
                        label = { Text("${m}মি") },
                        modifier = Modifier.height(48.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        isRunning = false
                        remainingSeconds = presetMinutes * 60
                    },
                    modifier = Modifier.testTag("focus_timer_reset_btn")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "টাইমার রিসেট")
                }
                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("focus_timer_toggle_btn")
                ) {
                    Icon(
                        if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRunning) "থামান" else "শুরু", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun RoutineLine(subject: String, topic: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = "$subject:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(60.dp)
        )
        Text(
            text = topic,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DailyStreakPillarsCard(
    currentDay: Int,
    dayProgress: DailyProgress?,
    onToggleRoutine: () -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenVocab: () -> Unit,
    onOpenQbMt: () -> Unit
) {
    val routineOk = dayProgress?.isRoutineCleared == true
    val vocabOk = dayProgress?.isVocabCleared == true
    val qbOk = dayProgress?.isQbCleared == true
    val mtOk = dayProgress?.isMtCleared == true
    val routinePct = dayProgress?.routinePercent ?: 0
    val vocabPct = dayProgress?.vocabPercent ?: 0
    val qbPct = dayProgress?.qbPercent ?: 0
    val mtPct = dayProgress?.mtPercent ?: 0
    val pct = dayProgress?.completionPercent ?: 0
    val allDone = dayProgress?.isStreakDayCleared == true

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (allDone) Color(0xFF16A34A).copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_streak_pillars_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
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
                    Icon(
                        Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (allDone) Color(0xFF16A34A) else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "দিন $currentDay অটো টার্গেট ও স্ট্রাইক",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = (if (allDone) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$pct% সম্পন্ন",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = if (allDone) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CompactPillarChip(
                    label = "রুটিন ($routinePct%)",
                    checked = routineOk,
                    onClick = onToggleRoutine,
                    modifier = Modifier.weight(1f)
                )
                CompactPillarChip(
                    label = "ভোকাব ${dayProgress?.vocabReviewed ?: 0}/${com.example.data.model.AppConstants.DAILY_VOCAB_TARGET} ($vocabPct%)",
                    checked = vocabOk,
                    onClick = onOpenVocab,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CompactPillarChip(
                    label = "QB ${dayProgress?.qbSolved ?: 0}/${com.example.data.model.AppConstants.DAILY_QB_TARGET} ($qbPct%)",
                    checked = qbOk,
                    onClick = onOpenQbMt,
                    modifier = Modifier.weight(1f)
                )
                CompactPillarChip(
                    label = "MT ${dayProgress?.mtSolved ?: 0}/${com.example.data.model.AppConstants.DAILY_MT_TARGET} ($mtPct%)",
                    checked = mtOk,
                    onClick = onOpenQbMt,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactPillarChip(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (checked) Color(0xFF16A34A).copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (checked) Color(0xFF16A34A).copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (checked) "সম্পন্ন" else "বাকি",
                tint = if (checked) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
