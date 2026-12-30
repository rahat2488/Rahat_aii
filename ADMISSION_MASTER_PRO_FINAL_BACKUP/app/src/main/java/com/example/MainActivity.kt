package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.RahatAiEngine
import com.example.ai.configureAppCheck
import com.example.auth.signOutUser
import com.example.data.firebase.RahatRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ThemePreferences
import com.example.data.model.OrderMode
import com.example.data.model.Question
import com.example.data.model.SessionMode
import com.example.data.model.Subject
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.data.tts.VocabSpeaker
import com.example.ui.components.BrandWordmarkBadge
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.OrgLogoImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EnglishFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianBlack
import com.example.ui.screens.AiExplainDialog
import com.example.ui.screens.AiStudyAssistantScreen
import com.example.ui.screens.AiStudyCoachDialog
import com.example.ui.screens.AnalyticsMenuScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CountdownReminderScreen
import com.example.ui.screens.CurrentAffairsScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.ExamSessionScreen
import com.example.ui.screens.FriendsChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HscProfileCompletionScreen
import com.example.ui.screens.InsightsBadgesScreen
import com.example.ui.screens.LiveQuizBattleScreen
import com.example.ui.screens.MeritListScreen
import com.example.ui.screens.MistakeBookmarkScreen
import com.example.ui.screens.PdfLibraryScreen
import com.example.ui.screens.PendingRegistrationInfo
import com.example.ui.screens.PremiumSplashScreen
import com.example.ui.screens.RevisionNotesScreen
import com.example.ui.screens.Routine22Screen
import com.example.ui.screens.SmartPracticeScreen
import com.example.ui.screens.StudyFocusScreen
import com.example.ui.screens.StudyGroupScreen
import com.example.ui.screens.StudioTab
import com.example.ui.screens.StudioVaultScreen
import com.example.ui.screens.SubjectHubScreen
import com.example.ui.screens.UnitExamFoldersScreen
import com.example.ui.screens.UniversityBankScreen
import com.example.ui.screens.VocabScreen
import com.example.ui.screens.WrittenPracticeScreen
import com.example.ui.theme.RahatTheme
import com.example.ui.viewmodel.RahatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

private enum class AppTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    ROUTINE("টপিক রুটিন", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_routine"),
    VOCAB("ভোকাবুলারি", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_vocab"),
    STUDIO("ফোল্ডার ও ভল্ট", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_studio"),
    FRIENDS("বন্ধু ও চ্যাট", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_friends"),
    MENU("প্রগ্রেস ও সেটিংস", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_menu")
}

private enum class OverlayScreen {
    NONE,
    COUNTDOWN,
    MISTAKES,
    REVISION_NOTES,
    LIVE_BATTLE,
    FOCUS_TIMER,
    WRITTEN_AI,
    CURRENT_AFFAIRS,
    STUDY_GROUPS,
    INSIGHTS_BADGES,
    SUBJECT_HUB,
    UNIVERSITY_BANK,
    SMART_PRACTICE,
    PDF_LIBRARY,
    AI_ASSISTANT,
    UNIT_EXAM_HUB
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_SECTION = "open_section"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run BEFORE setContent, ViewModels, or any Firebase API call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val authStateFlow = remember {
                callbackFlow<FirebaseUser?> {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        trySend(auth.currentUser)
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    awaitClose { Firebase.auth.removeAuthStateListener(listener) }
                }
            }
            val currentUser by authStateFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val rootAppContext = LocalContext.current.applicationContext
            val rememberedStudent by remember(rootAppContext) {
                ThemePreferences(rootAppContext).rememberedStudent
            }.collectAsStateWithLifecycle(initialValue = null)

            var pendingRegistration by remember { mutableStateOf<PendingRegistrationInfo?>(null) }
            var showSplash by remember { mutableStateOf(true) }

            Box(modifier = Modifier.fillMaxSize()) {
                if (showSplash) {
                    RahatTheme(themeMode = ThemeMode.DARK) {
                        PremiumSplashScreen(onFinished = { showSplash = false })
                    }
                } else {
                    val user = currentUser
                    if (user == null) {
                        RahatTheme(themeMode = ThemeMode.DARK) {
                            AuthScreen(
                                reasonMessage = null,
                                rememberedStudent = rememberedStudent,
                                onDismiss = null,
                                onAuthSuccess = { regInfo ->
                                    pendingRegistration = regInfo
                                }
                            )
                        }
                    } else {
                        key(user.uid) {
                            AuthenticatedRahatApp(
                                user = user,
                                pendingRegistration = pendingRegistration,
                                onRegistrationConsumed = { pendingRegistration = null }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedRahatApp(
    user: FirebaseUser,
    pendingRegistration: PendingRegistrationInfo?,
    onRegistrationConsumed: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) }
    }

    val vm: RahatViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = Firebase.firestore(dbId)
                RahatViewModel(
                    appContext = appContext,
                    repository = RahatRepository(db),
                    database = AppDatabase.getInstance(appContext),
                    prefs = ThemePreferences(appContext),
                    aiEngine = RahatAiEngine(appContext),
                    currentUserId = user.uid,
                    initialRegistration = pendingRegistration
                )
            }
        }
    )

    // Safety net in case AuthStateListener fired before onAuthSuccess returned PendingRegistrationInfo
    LaunchedEffect(pendingRegistration) {
        if (pendingRegistration != null) {
            vm.applyPendingRegistration(pendingRegistration)
            onRegistrationConsumed()
        }
    }

    val speaker = remember(appContext) { VocabSpeaker(appContext) }
    DisposableEffect(speaker) {
        onDispose { speaker.release() }
    }

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val fontScaleMode by vm.fontScaleMode.collectAsStateWithLifecycle()
    val examCountdowns by vm.examCountdowns.collectAsStateWithLifecycle()
    val reminderSettings by vm.dailyReminderSettings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    LaunchedEffect(isOnline) {
        if (isOnline) {
            vm.flushPendingCloudResults()
        }
    }
    val quizBattles by vm.quizBattles.collectAsStateWithLifecycle()
    val studyGroups by vm.studyGroups.collectAsStateWithLifecycle()
    val writtenLoading by vm.writtenLoading.collectAsStateWithLifecycle()
    val writtenResult by vm.writtenResult.collectAsStateWithLifecycle()
    val writtenError by vm.writtenError.collectAsStateWithLifecycle()
    val currentAffairs by vm.currentAffairs.collectAsStateWithLifecycle()
    val affairsLoading by vm.affairsLoading.collectAsStateWithLifecycle()
    val affairsError by vm.affairsError.collectAsStateWithLifecycle()
    val meritEntries by vm.meritEntries.collectAsStateWithLifecycle()
    val showMeritScreen by vm.showMeritScreen.collectAsStateWithLifecycle()
    val activeMeritTestTitle by vm.activeMeritTestTitle.collectAsStateWithLifecycle()
    val explainTarget by vm.explainTarget.collectAsStateWithLifecycle()
    val explainLoading by vm.explainLoading.collectAsStateWithLifecycle()
    val explainText by vm.explainText.collectAsStateWithLifecycle()
    val explainError by vm.explainError.collectAsStateWithLifecycle()
    val showCoachDialog by vm.showCoachDialog.collectAsStateWithLifecycle()
    val coachLoading by vm.coachLoading.collectAsStateWithLifecycle()
    val coachText by vm.coachText.collectAsStateWithLifecycle()
    val coachError by vm.coachError.collectAsStateWithLifecycle()
    val vocabAccent by vm.vocabAccent.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val selectedTopics by vm.selectedTopics.collectAsStateWithLifecycle()
    val currentDay by vm.currentRoutineDay.collectAsStateWithLifecycle()
    val userRole by vm.userRole.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val questions by vm.questions.collectAsStateWithLifecycle()
    LaunchedEffect(questions.size) {
        if (questions.isNotEmpty()) {
            vm.tryRestoreLocalSession()
        }
    }
    val vaultFiles by vm.vaultFiles.collectAsStateWithLifecycle()
    val customSets by vm.customSets.collectAsStateWithLifecycle()
    val vocabDecks by vm.vocabDecks.collectAsStateWithLifecycle()
    val activeSessions by vm.activeSessions.collectAsStateWithLifecycle()
    val examHistory by vm.examHistory.collectAsStateWithLifecycle()
    val weakTopics by vm.weakTopics.collectAsStateWithLifecycle()
    val questionNotes by vm.questionNotes.collectAsStateWithLifecycle()
    val vocabProgress by vm.vocabProgress.collectAsStateWithLifecycle()
    val dailyProgress by vm.dailyProgress.collectAsStateWithLifecycle()
    val dayStreakSummary by vm.dayStreakSummary.collectAsStateWithLifecycle()
    val publicProfiles by vm.publicProfiles.collectAsStateWithLifecycle()
    val friendships by vm.friendships.collectAsStateWithLifecycle()
    val activeChatFriendshipId by vm.activeChatFriendshipId.collectAsStateWithLifecycle()
    val activeChatMessages by vm.activeChatMessages.collectAsStateWithLifecycle()
    val adminRecords by vm.adminRecords.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val allVocab by vm.allVocab.collectAsStateWithLifecycle()
    val vocabImages by vm.vocabImages.collectAsStateWithLifecycle()
    val vocabBatchProgress by vm.vocabBatchProgress.collectAsStateWithLifecycle()
    val liveSession by vm.liveSession.collectAsStateWithLifecycle()
    val pendingImport by vm.pendingImport.collectAsStateWithLifecycle()
    val pendingFileName by vm.pendingFileName.collectAsStateWithLifecycle()
    val isSyncing by vm.isSyncing.collectAsStateWithLifecycle()
    val isProfileLoaded by vm.isProfileLoaded.collectAsStateWithLifecycle()
    val hasProfileSnapshot by vm.hasProfileSnapshot.collectAsStateWithLifecycle()
    val isGeneratingAi by vm.isGeneratingAi.collectAsStateWithLifecycle()
    val aiProgressText by vm.aiProgressText.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val lastError by vm.lastError.collectAsStateWithLifecycle()
    val emailVerifyState by vm.emailVerifyState.collectAsStateWithLifecycle()
    val seenQuestionIds by vm.seenQuestionIds.collectAsStateWithLifecycle()
    val notebookCollections by vm.notebookCollections.collectAsStateWithLifecycle()
    val bookmarkedPdfIds by vm.bookmarkedPdfIds.collectAsStateWithLifecycle()
    val privacyAndTargets by vm.privacyAndTargets.collectAsStateWithLifecycle()
    val assistantLoading by vm.assistantLoading.collectAsStateWithLifecycle()
    val assistantAnswer by vm.assistantAnswer.collectAsStateWithLifecycle()
    val assistantError by vm.assistantError.collectAsStateWithLifecycle()
    val assistantMcqs by vm.assistantMcqs.collectAsStateWithLifecycle()
    val autoStreak by vm.autoStreak.collectAsStateWithLifecycle()
    val focusSchedule by vm.focusSchedule.collectAsStateWithLifecycle()

    var registrationSatisfied by remember { mutableStateOf(pendingRegistration != null) }

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var vocabInitialDay by remember { mutableIntStateOf(1) }
    var studioInitialTab by remember { mutableStateOf(StudioTab.FOLDERS) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showNavMenu by remember { mutableStateOf(false) }
    var activeOverlay by remember { mutableStateOf(OverlayScreen.NONE) }

    LaunchedEffect(vm) {
        vm.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(currentTab) {
        if (currentTab != AppTab.FRIENDS) {
            vm.closeChat()
        }
    }

    val isAdmin = userRole == UserRole.ADMIN || userRole == UserRole.SUPER_ADMIN
    val vocabMasteredCount = remember(allVocab, vocabProgress) {
        allVocab.count { vocabProgress[it.id]?.mastered == true }
    }
    val friendsCount = remember(friendships) {
        friendships.count { it.isAccepted() }
    }
    val pendingFriendRequestCount = remember(friendships, user.uid) {
        friendships.count { it.isPending() && it.recipientId == user.uid }
    }

    val openAdminPanel = {
        studioInitialTab = StudioTab.ADMIN
        currentTab = AppTab.STUDIO
    }

    val launchWeakReview = {
        val lookup = questions.associateBy { it.id }
        val pool = weakTopics.filter { !it.mastered }.mapNotNull { lookup[it.questionId] }
        vm.startSession(
            title = "দুর্বল টপিক রিভিউ সেশন",
            pool = pool,
            mode = SessionMode.PRACTICE,
            orderMode = OrderMode.SHUFFLE,
            dayNumber = currentDay,
            subject = Subject.MIXED.name,
            durationMinutes = 20
        )
    }

    RahatTheme(themeMode = themeMode, fontScaleMode = fontScaleMode) {
        // Ensure mandatory HSC Roll & Registration details are completed before entering app
        val profileReady = isProfileLoaded && hasProfileSnapshot
        if (!profileReady && !registrationSatisfied) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@RahatTheme
        }

        val currentProfile = userProfile
        val missingHsc = currentProfile == null ||
            currentProfile.hscRoll.isBlank() ||
            currentProfile.hscReg.isBlank()
        if (missingHsc && !registrationSatisfied) {
            RahatTheme(themeMode = ThemeMode.DARK) {
                HscProfileCompletionScreen(
                    initialName = currentProfile?.displayName.orEmpty().ifBlank { user.displayName.orEmpty() },
                    initialPhone = currentProfile?.phone.orEmpty(),
                    initialHscRoll = currentProfile?.hscRoll.orEmpty(),
                    initialHscReg = currentProfile?.hscReg.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    onSubmit = { regInfo ->
                        vm.applyPendingRegistration(regInfo)
                        registrationSatisfied = true
                    },
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager.value,
                            scope = scope
                        )
                    }
                )
            }
            return@RahatTheme
        }

        val isEmailVerified = user.isEmailVerified || (currentProfile?.emailVerified == true)
        LaunchedEffect(user.uid, user.isEmailVerified, currentProfile?.emailVerified) {
            if (user.isEmailVerified && currentProfile != null && !currentProfile.emailVerified) {
                vm.syncVerifiedEmailFromGoogle()
            }
        }
        val mustVerifyEmailGate = !user.isEmailVerified
        if (mustVerifyEmailGate || emailVerifyState.showModal) {
            RahatTheme(themeMode = ThemeMode.DARK) {
                EmailVerificationScreen(
                    email = currentProfile?.email.orEmpty().ifBlank { user.email.orEmpty() },
                    isVerified = isEmailVerified,
                    state = emailVerifyState,
                    isMandatoryGate = mustVerifyEmailGate,
                    onSendVerificationEmail = vm::sendEmailVerificationLink,
                    onCheckVerified = vm::checkEmailVerificationStatus,
                    onDismiss = vm::dismissEmailVerification,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager.value,
                            scope = scope
                        )
                    }
                )
            }
            return@RahatTheme
        }

        // Full-screen Exam / Practice Session overlay
        val activeLive = liveSession
        if (activeLive != null) {
            ExamSessionScreen(
                session = activeLive,
                notesMap = questionNotes,
                studentName = userProfile?.displayName.orEmpty().ifBlank { user.displayName.orEmpty() },
                expectedRoll = userProfile?.hscRoll.orEmpty(),
                expectedReg = userProfile?.hscReg.orEmpty(),
                onOmrVerified = vm::completeOmrVerification,
                onUpdateRollReg = { newRoll, newReg ->
                    vm.updateStudentProfile(
                        fullName = userProfile?.displayName.orEmpty().ifBlank { user.displayName.orEmpty() },
                        phone = userProfile?.phone.orEmpty(),
                        hscRoll = newRoll,
                        hscReg = newReg
                    )
                },
                onSelectAnswer = vm::selectAnswer,
                onToggleFlag = vm::toggleFlagQuestion,
                onJumpTo = vm::jumpToQuestion,
                onSaveNote = vm::saveQuestionNote,
                onSubmit = vm::submitLiveSession,
                onRetakeMistakes = {
                    val wrongPool = activeLive.questions.filterIndexed { idx, q ->
                        val ans = activeLive.answers[idx]
                        ans != null && ans != q.safeCorrectIndex()
                    }
                    if (wrongPool.isEmpty()) {
                        vm.emitToast("কোনো ভুল প্রশ্ন নেই!")
                    } else {
                        vm.startSession(
                            title = "${activeLive.title} — ভুল রিটেক",
                            pool = wrongPool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.ORIGINAL,
                            dayNumber = activeLive.dayNumber,
                            subject = activeLive.subject,
                            durationMinutes = appConfig.examDurationMinutes(wrongPool.size)
                        )
                    }
                },
                onNotify = vm::emitToast,
                onClose = vm::closeLiveSession,
                isGeneratingAi = isGeneratingAi,
                aiProgressText = aiProgressText,
                aiError = aiError,
                onGenerateMoreAi = { count -> vm.generateMoreAiQuestionsForLiveSession(count, silent = true) },
                userProfile = userProfile,
                onOpenMeritList = { title -> vm.openMeritList(title) },
                onAskAiExplain = { q -> vm.requestAiExplanation(q) },
                onConfirmStartExam = vm::confirmStartExam,
                onAutoSubmit = { vm.submitLiveSession(isAutoSubmit = true) }
            )
            val expQ = explainTarget
            if (expQ != null) {
                AiExplainDialog(
                    question = expQ,
                    isLoading = explainLoading,
                    explanationText = explainText,
                    errorText = explainError,
                    onRetry = { vm.requestAiExplanation(expQ, forceRefresh = true) },
                    onDismiss = vm::dismissAiExplanation
                )
            }
            if (showMeritScreen) {
                MeritListScreen(
                    testTitle = activeMeritTestTitle,
                    entries = meritEntries,
                    currentUserId = user.uid,
                    onBack = vm::closeMeritList
                )
            }
            return@RahatTheme
        }

        if (showMeritScreen) {
            MeritListScreen(
                testTitle = activeMeritTestTitle,
                entries = meritEntries,
                currentUserId = user.uid,
                onBack = vm::closeMeritList,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
            return@RahatTheme
        }

        if (activeOverlay != OverlayScreen.NONE) {
            val overlayMod = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
            when (activeOverlay) {
                OverlayScreen.COUNTDOWN -> CountdownReminderScreen(
                    items = examCountdowns,
                    reminderSettings = reminderSettings,
                    onSaveItems = vm::saveExamCountdowns,
                    onSaveReminder = vm::saveDailyReminderSettings,
                    onToast = vm::emitToast,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.MISTAKES -> MistakeBookmarkScreen(
                    questions = questions,
                    weakTopics = weakTopics,
                    notesMap = questionNotes,
                    collections = notebookCollections,
                    onRetestQuestions = { title, pool ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.SHUFFLE,
                            dayNumber = currentDay,
                            subject = Subject.MIXED.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onToggleBookmark = { qId ->
                        val existing = questionNotes[qId]
                        vm.saveQuestionNote(qId, !(existing?.bookmarked ?: false), existing?.note.orEmpty())
                    },
                    onSaveNote = vm::saveQuestionNote,
                    onCreateCollection = vm::createNotebookCollection,
                    onDeleteCollection = vm::deleteNotebookCollection,
                    onToggleQuestionInCollection = vm::toggleQuestionInCollection,
                    onAskAiExplain = { q -> vm.requestAiExplanation(q) },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.REVISION_NOTES -> RevisionNotesScreen(
                    onToast = vm::emitToast,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.LIVE_BATTLE -> LiveQuizBattleScreen(
                    currentUserId = user.uid,
                    currentUserName = userProfile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                    acceptedFriends = remember(friendships) { friendships.filter { it.isAccepted() } },
                    publicProfiles = remember(publicProfiles) { publicProfiles.associateBy { it.uid.ifBlank { it.id } } },
                    questions = questions,
                    battles = quizBattles,
                    onCreateBattle = vm::createQuizBattle,
                    onAcceptBattle = vm::acceptQuizBattle,
                    onUpdateProgress = vm::updateQuizBattleProgress,
                    onDeleteBattle = vm::deleteQuizBattle,
                    onOpenFriends = {
                        activeOverlay = OverlayScreen.NONE
                        currentTab = AppTab.FRIENDS
                    },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.FOCUS_TIMER -> StudyFocusScreen(
                    config = appConfig,
                    onSetDailyTargetHours = vm::setDailyFocusTargetHours,
                    onLogFocusMinutes = { mins, subj ->
                        vm.addFocusMinutes(mins, subj)
                        vm.recordAutoStudyVisit("FOCUS")
                    },
                    onSaveNightRevision = vm::saveNightRevisionSettings,
                    onToast = vm::emitToast,
                    initialSchedule = focusSchedule,
                    onSaveSchedule = vm::saveFocusTimerSchedule,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.WRITTEN_AI -> WrittenPracticeScreen(
                    isEvaluating = writtenLoading,
                    evaluationText = writtenResult,
                    evaluationError = writtenError,
                    onEvaluate = vm::evaluateWrittenAnswer,
                    onClearResult = vm::clearWrittenEvaluation,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.CURRENT_AFFAIRS -> CurrentAffairsScreen(
                    items = currentAffairs,
                    isRefreshing = affairsLoading,
                    errorMessage = affairsError,
                    onRefreshWithAi = vm::refreshCurrentAffairsWithAi,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.STUDY_GROUPS -> StudyGroupScreen(
                    myUid = user.uid,
                    groups = studyGroups,
                    onCreateGroup = vm::createStudyGroup,
                    onJoinGroup = vm::joinStudyGroup,
                    onSyncMyStats = vm::syncMyGroupStats,
                    onDeleteGroup = vm::deleteStudyGroup,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.INSIGHTS_BADGES -> InsightsBadgesScreen(
                    totalMcqSolved = (userProfile?.totalMcqSolved ?: 0L).toInt(),
                    streakDays = dayStreakSummary.consecutiveDays,
                    focusMinutesToday = appConfig.focusMinutesToday,
                    masteredVocab = vocabMasteredCount,
                    examHistory = examHistory,
                    weakTopics = weakTopics,
                    onStartGrandTest = {
                        activeOverlay = OverlayScreen.NONE
                        vm.launchWeeklyGrandModelTest()
                    },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.SUBJECT_HUB -> SubjectHubScreen(
                    questions = questions,
                    dailyProgress = dailyProgress,
                    seenQuestionIds = seenQuestionIds,
                    onStartPractice = { title, pool, subject, dayNum ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.SHUFFLE,
                            dayNumber = dayNum,
                            subject = subject.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.UNIVERSITY_BANK -> UniversityBankScreen(
                    questions = questions,
                    vaultFiles = vaultFiles,
                    onStartPractice = { title, pool, isExam ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = if (isExam) SessionMode.EXAM else SessionMode.PRACTICE,
                            orderMode = OrderMode.ORIGINAL,
                            dayNumber = currentDay,
                            subject = Subject.MIXED.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onAskAiExplain = { q -> vm.requestAiExplanation(q) },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.SMART_PRACTICE -> SmartPracticeScreen(
                    questions = questions,
                    vaultFiles = vaultFiles,
                    weakTopics = weakTopics,
                    notesMap = questionNotes,
                    seenQuestionIds = seenQuestionIds,
                    onStartPractice = { title, pool, subject, dayNum ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.SHUFFLE,
                            dayNumber = dayNum,
                            subject = subject.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onResetSeenHistory = vm::resetSeenQuestions,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.PDF_LIBRARY -> PdfLibraryScreen(
                    vaultFiles = vaultFiles,
                    questions = questions,
                    bookmarkedPdfIds = bookmarkedPdfIds,
                    onToggleBookmark = vm::togglePdfBookmark,
                    onPracticeFile = { title, pool ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.ORIGINAL,
                            dayNumber = currentDay,
                            subject = Subject.MIXED.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onOpenRevisionNotes = { activeOverlay = OverlayScreen.REVISION_NOTES },
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.AI_ASSISTANT -> AiStudyAssistantScreen(
                    isLoading = assistantLoading,
                    answerText = assistantAnswer,
                    errorMessage = assistantError,
                    generatedMcqs = assistantMcqs,
                    onAsk = vm::askAiAssistant,
                    onGenerateMcqs = vm::generateAiAssistantMcqs,
                    onPracticeGeneratedMcqs = { title, pool ->
                        activeOverlay = OverlayScreen.NONE
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = SessionMode.PRACTICE,
                            orderMode = OrderMode.ORIGINAL,
                            dayNumber = 0,
                            subject = Subject.MIXED.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onClear = vm::clearAiAssistant,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod
                )
                OverlayScreen.UNIT_EXAM_HUB -> UnitExamFoldersScreen(
                    vaultFiles = vaultFiles,
                    questions = questions,
                    onLaunchSession = { title, pool, mode, dayNum, shuffled ->
                        activeOverlay = OverlayScreen.NONE
                        vm.recordAutoStudyVisit("QB_MT")
                        vm.startSession(
                            title = title,
                            pool = pool,
                            mode = mode,
                            orderMode = if (shuffled) OrderMode.SHUFFLE else OrderMode.ORIGINAL,
                            dayNumber = dayNum,
                            subject = Subject.MIXED.name,
                            durationMinutes = appConfig.examDurationMinutes(pool.size)
                        )
                    },
                    onOpenLegacyUploadVault = {
                        activeOverlay = OverlayScreen.NONE
                        studioInitialTab = StudioTab.FOLDERS
                        currentTab = AppTab.STUDIO
                    },
                    onToast = vm::emitToast,
                    onBack = { activeOverlay = OverlayScreen.NONE },
                    modifier = overlayMod,
                    isAdmin = isAdmin,
                    onSavePastedJson = { unitCode, dayNumber, slotCode, category, title, rawJson, replaceFileId, publishOrg, onDone ->
                        vm.savePastedJsonToUnitSlot(
                            unitCode = unitCode,
                            dayNumber = dayNumber,
                            category = category,
                            title = title,
                            rawJson = rawJson,
                            slotCode = slotCode,
                            replaceExistingFileId = replaceFileId,
                            publishOrg = publishOrg,
                            onDone = onDone
                        )
                    },
                    onDeleteVaultFile = vm::deleteVaultFile,
                    onDeleteMultipleVaultFiles = vm::deleteMultipleVaultFiles,
                    onDeleteQuestion = vm::deleteQuestion
                )
                OverlayScreen.NONE -> Unit
            }
            val expQ = explainTarget
            if (expQ != null) {
                AiExplainDialog(
                    question = expQ,
                    isLoading = explainLoading,
                    explanationText = explainText,
                    errorText = explainError,
                    onRetry = { vm.requestAiExplanation(expQ, forceRefresh = true) },
                    onDismiss = vm::dismissAiExplanation
                )
            }
            return@RahatTheme
        }

        if (currentTab != AppTab.HOME) {
            BackHandler { currentTab = AppTab.HOME }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isWideScreen = maxWidth >= 600.dp

            val mainPaneContent: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod.fillMaxSize()) {
                    AnimatedVisibility(visible = lastError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = lastError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = vm::clearError) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "ত্রুটি বন্ধ করুন",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                        ) {
                            when (currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    profile = userProfile,
                                    role = userRole,
                                    currentDay = currentDay,
                                    questions = questions,
                                    vocabCount = allVocab.size,
                                    vocabMasteredCount = vocabMasteredCount,
                                    activeSessions = activeSessions,
                                    examHistory = examHistory,
                                    weakTopics = weakTopics,
                                    dailyProgress = dailyProgress,
                                    onOpenSearch = { showSearchDialog = true },
                                    onNavigateRoutine = { currentTab = AppTab.ROUTINE },
                                    onNavigateVocab = { currentTab = AppTab.VOCAB },
                                    onNavigateStudio = {
                                        studioInitialTab = StudioTab.FOLDERS
                                        currentTab = AppTab.STUDIO
                                    },
                                    onNavigateVaultUpload = {
                                        studioInitialTab = StudioTab.VAULT
                                        currentTab = AppTab.STUDIO
                                    },
                                    onNavigateUnitFolders = {
                                        studioInitialTab = StudioTab.FOLDERS
                                        currentTab = AppTab.STUDIO
                                    },
                                    onNavigateAnalytics = { currentTab = AppTab.MENU },
                                    onResumeSession = { active -> vm.resumeActiveSession(active) },
                                    onDiscardSession = vm::discardActiveSession,
                                    onStartQuickWeakReview = { launchWeakReview() },
                                    onOpenAdminPanel = if (isAdmin) openAdminPanel else null,
                                    appConfig = appConfig,
                                    onAddFocusMinutes = vm::addFocusMinutes,
                                    dayStreakSummary = dayStreakSummary,
                                    pendingFriendRequestCount = pendingFriendRequestCount,
                                    onToggleDayRoutineDone = vm::toggleDayRoutineDone,
                                    onNavigateFriends = { currentTab = AppTab.FRIENDS },
                                    onNavigateProfile = { currentTab = AppTab.MENU },
                                    isEmailVerified = isEmailVerified,
                                    onOpenEmailVerification = vm::openEmailVerification,
                                    examCountdowns = examCountdowns,
                                    isOnline = isOnline,
                                    bookmarkedQuestionCount = questionNotes.values.count { it.bookmarked },
                                    activeBattlesCount = quizBattles.count { it.status == "waiting" && it.guestUid == user.uid },
                                    onNavigateCountdown = { activeOverlay = OverlayScreen.COUNTDOWN },
                                    onNavigateMistakeNotebook = { activeOverlay = OverlayScreen.MISTAKES },
                                    onNavigateRevisionNotes = { activeOverlay = OverlayScreen.REVISION_NOTES },
                                    onNavigateLiveBattle = { activeOverlay = OverlayScreen.LIVE_BATTLE },
                                    onOpenAiCoach = { vm.openAiStudyCoach(true) },
                                    onNavigateFocusTimer = { activeOverlay = OverlayScreen.FOCUS_TIMER },
                                    onNavigateWrittenAi = { activeOverlay = OverlayScreen.WRITTEN_AI },
                                    onNavigateCurrentAffairs = { activeOverlay = OverlayScreen.CURRENT_AFFAIRS },
                                    onNavigateStudyGroups = { activeOverlay = OverlayScreen.STUDY_GROUPS },
                                    onNavigateInsightsBadges = { activeOverlay = OverlayScreen.INSIGHTS_BADGES },
                                    onStartGrandTest = vm::launchWeeklyGrandModelTest,
                                    dailyQuestionTarget = privacyAndTargets.dailyQuestionTarget,
                                    onNavigateSubjectHub = {
                                        vm.recordAutoStudyVisit("SUBJECTS")
                                        activeOverlay = OverlayScreen.SUBJECT_HUB
                                    },
                                    onNavigateUniversityBank = {
                                        vm.recordAutoStudyVisit("PYQ_BANK")
                                        activeOverlay = OverlayScreen.UNIVERSITY_BANK
                                    },
                                    onNavigateSmartPractice = {
                                        vm.recordAutoStudyVisit("SMART")
                                        activeOverlay = OverlayScreen.SMART_PRACTICE
                                    },
                                    onNavigatePdfLibrary = {
                                        vm.recordAutoStudyVisit("LIBRARY")
                                        activeOverlay = OverlayScreen.PDF_LIBRARY
                                    },
                                    onNavigateAiAssistant = {
                                        vm.recordAutoStudyVisit("AI_TUTOR")
                                        activeOverlay = OverlayScreen.AI_ASSISTANT
                                    },
                                    autoStreak = autoStreak,
                                    onNavigateUnitExamHub = {
                                        vm.recordAutoStudyVisit("QB_MT")
                                        activeOverlay = OverlayScreen.UNIT_EXAM_HUB
                                    }
                                )

                                AppTab.ROUTINE -> Routine22Screen(
                                    currentDay = currentDay,
                                    questions = questions,
                                    dailyProgress = dailyProgress,
                                    isGeneratingAi = isGeneratingAi,
                                    isAdmin = isAdmin,
                                    aiProgressText = aiProgressText,
                                    vaultFiles = vaultFiles,
                                    onSelectCurrentDay = vm::setCurrentRoutineDay,
                                    onLaunchAiTopic = { subject, topic, dayNum, mode, count, durMin, pos, neg, saveToBank, pubOrg ->
                                        vm.generateAndLaunchTopicSession(
                                            subject = subject,
                                            topic = topic,
                                            dayNumber = dayNum,
                                            mode = mode,
                                            count = count,
                                            durationMinutes = durMin,
                                            positiveMark = pos,
                                            negativeMark = neg,
                                            saveToBank = saveToBank,
                                            publishOrg = pubOrg
                                        )
                                    },
                                    onLaunchSavedTopic = { title, pool, mode, orderMode, dayNumber, subject, durationMin, posMark, negMark, customCount ->
                                        vm.startSession(
                                            title = title,
                                            pool = pool,
                                            mode = mode,
                                            orderMode = orderMode,
                                            dayNumber = dayNumber,
                                            subject = subject,
                                            durationMinutes = durationMin,
                                            positiveMark = posMark,
                                            negativeMark = negMark,
                                            customCount = customCount
                                        )
                                    },
                                    onOpenDayVocabPractice = { dayNum ->
                                        vocabInitialDay = dayNum.coerceIn(0, 20)
                                        currentTab = AppTab.VOCAB
                                    },
                                    onLaunchDayVocabExam = { dayNum, count ->
                                        val vocabDayPool = when (dayNum) {
                                            20 -> allVocab.filter { it.dayNumber in 1..8 }
                                            21 -> allVocab.filter { it.dayNumber in 9..16 }
                                            22 -> allVocab
                                            else -> allVocab.filter { it.dayNumber == dayNum }
                                        }.ifEmpty { allVocab }
                                        vm.launchVocabExamSession(
                                            title = "ভোকাবুলারি পরীক্ষা — দিন $dayNum",
                                            pool = vocabDayPool,
                                            dayNumber = dayNum,
                                            count = count,
                                            durationMinutes = appConfig.examDurationMinutes(count)
                                        )
                                    },
                                    appConfig = appConfig,
                                    onToggleDayRoutineDone = vm::toggleDayRoutineDone
                                )

                                AppTab.VOCAB -> VocabScreen(
                                    allVocab = allVocab,
                                    vocabProgress = vocabProgress,
                                    vocabDecks = vocabDecks,
                                    accent = vocabAccent,
                                    isAdmin = isAdmin,
                                    onToggleAccent = vm::setVocabAccent,
                                    onSpeak = { phrase -> speaker.speak(phrase, vocabAccent) },
                                    onToggleMastered = vm::toggleVocabMastered,
                                    onToggleBookmarked = vm::toggleVocabBookmarked,
                                    onAddCustomVocab = vm::addCustomVocab,
                                    onDeleteCustomVocab = vm::deleteCustomVocab,
                                    onCreateDeck = vm::createVocabDeckMeta,
                                    initialDay = vocabInitialDay,
                                    vocabImages = vocabImages,
                                    vocabBatchProgress = vocabBatchProgress,
                                    onCheckCachedImage = vm::checkCachedVocabImage,
                                    onGenerateVocabImage = vm::generateVocabImage,
                                    onStartBatchDayImages = vm::generateDayVocabImagesBatch,
                                    onCancelBatchDayImages = vm::cancelBatchVocabImages,
                                    onStartVocabExam = { dayNum, pool, count ->
                                        vm.launchVocabExamSession(
                                            title = if (dayNum == 0) "ভোকাবুলারি পরীক্ষা (সব দিন)" else "ভোকাবুলারি পরীক্ষা — দিন $dayNum",
                                            pool = pool,
                                            dayNumber = dayNum,
                                            count = count,
                                            durationMinutes = appConfig.examDurationMinutes(count)
                                        )
                                    }
                                )

                                AppTab.STUDIO -> StudioVaultScreen(
                                    questions = questions,
                                    vaultFiles = vaultFiles,
                                    customSets = customSets,
                                    pendingImport = pendingImport,
                                    pendingFileName = pendingFileName,
                                    userRole = userRole,
                                    currentUserId = user.uid,
                                    isSyncing = isSyncing,
                                    onParseFile = vm::parseUploadedFile,
                                    onParsePasted = vm::parsePastedText,
                                    onUpdateDraft = vm::updatePendingDraft,
                                    onRemoveDraft = vm::removePendingDraft,
                                    onClearPending = vm::clearPendingImport,
                                    onCommitImport = vm::commitPendingImport,
                                    onDeleteVaultFile = vm::deleteVaultFile,
                                    onLaunchVaultFile = { file, mode ->
                                        val pool = questions
                                            .filter { it.vaultFileId == file.id }
                                            .sortedWith(
                                                compareBy<Question> { it.sequenceIndex() }
                                                    .thenBy { it.createdAt?.seconds ?: 0L }
                                                    .thenBy { it.id }
                                            )
                                        vm.startSession(
                                            title = file.title,
                                            pool = pool,
                                            mode = mode,
                                            orderMode = OrderMode.ORIGINAL,
                                            dayNumber = file.dayNumber.toInt(),
                                            subject = file.subject,
                                            durationMinutes = appConfig.examDurationMinutes(pool.size),
                                            positiveMark = appConfig.defaultPositiveMark,
                                            negativeMark = appConfig.defaultNegativeMark,
                                            requiresOmrGate = (mode == SessionMode.EXAM && appConfig.enableOmrGate)
                                        )
                                    },
                                    onSaveSingleQuestion = { id, draft, org ->
                                        vm.saveSingleQuestion(id, draft, org)
                                    },
                                    onCloneQuestion = vm::cloneQuestion,
                                    onDeleteQuestion = vm::deleteQuestion,
                                    onBulkUpdate = vm::bulkUpdateQuestions,
                                    onBuildCustomSet = vm::buildCustomSet,
                                    onLaunchCustomSet = { set, mode ->
                                        val lookup = questions.associateBy { it.id }
                                        val pool = set.questionIds.mapNotNull { lookup[it] }
                                        vm.startSession(
                                            title = set.title,
                                            pool = pool,
                                            mode = mode,
                                            orderMode = OrderMode.fromRaw(set.examMode),
                                            dayNumber = set.dayNumber.toInt(),
                                            subject = set.subject,
                                            durationMinutes = set.durationMinutes.toInt(),
                                            positiveMark = set.positiveMark,
                                            negativeMark = set.negativeMark,
                                            requiresOmrGate = (mode == SessionMode.EXAM && appConfig.enableOmrGate)
                                        )
                                    },
                                    onDeleteCustomSet = vm::deleteCustomSet,
                                    allUsers = allUsers,
                                    isGeneratingAi = isGeneratingAi,
                                    aiProgressText = aiProgressText,
                                    initialTab = studioInitialTab,
                                    onUploadToSlot = vm::uploadDirectlyToFolderSlot,
                                    onLaunchFolderExam = { title, fixedQuestions, dayNum, subject, durMin, mode, shuffle ->
                                        if (mode == SessionMode.EXAM) {
                                            vm.launchFixedPoolRemixExam(
                                                title = title,
                                                fixedQuestions = fixedQuestions,
                                                durationMinutes = durMin,
                                                positiveMark = appConfig.defaultPositiveMark,
                                                negativeMark = appConfig.defaultNegativeMark,
                                                shuffle = shuffle,
                                                autoSortBySubject = false,
                                                requiresOmrGate = appConfig.enableOmrGate
                                            )
                                        } else {
                                            vm.startSession(
                                                title = title,
                                                pool = fixedQuestions,
                                                mode = mode,
                                                orderMode = if (shuffle) OrderMode.SHUFFLE else OrderMode.ORIGINAL,
                                                dayNumber = dayNum,
                                                subject = subject.name,
                                                durationMinutes = durMin,
                                                requiresOmrGate = false
                                            )
                                        }
                                    },
                                    onLaunchFixedPoolRemixExam = { title, fixedQuestions, durMin, pos, neg, shuffle, autoSort ->
                                        vm.launchFixedPoolRemixExam(
                                            title = title,
                                            fixedQuestions = fixedQuestions,
                                            durationMinutes = durMin,
                                            positiveMark = pos,
                                            negativeMark = neg,
                                            shuffle = shuffle,
                                            autoSortBySubject = autoSort,
                                            requiresOmrGate = appConfig.enableOmrGate
                                        )
                                    },
                                    onAdminBulkGenerate = vm::adminBulkGenerateTopicQuestions,
                                    onGrantAdmin = vm::grantAdmin,
                                    onRevokeAdmin = vm::revokeAdmin,
                                    appConfig = appConfig,
                                    onSaveAppConfig = vm::saveAppConfig,
                                    onResetAppConfig = vm::resetAppConfig,
                                    vocabCount = allVocab.size
                                )

                                AppTab.FRIENDS -> FriendsChatScreen(
                                    currentUserId = user.uid,
                                    publicProfiles = publicProfiles,
                                    friendships = friendships,
                                    activeChatFriendshipId = activeChatFriendshipId,
                                    activeChatMessages = activeChatMessages,
                                    onSendFriendRequest = vm::sendFriendRequest,
                                    onAcceptFriendRequest = vm::acceptFriendRequest,
                                    onRemoveOrDecline = vm::removeOrDeclineFriendship,
                                    onOpenChat = vm::openChat,
                                    onCloseChat = vm::closeChat,
                                    onSendMessage = vm::sendChatMessage,
                                    onDeleteMessage = vm::deleteChatMessage
                                )

                                AppTab.MENU -> AnalyticsMenuScreen(
                                    userProfile = userProfile,
                                    userRole = userRole,
                                    currentUserId = user.uid,
                                    userEmail = user.email.orEmpty(),
                                    examHistory = examHistory,
                                    weakTopics = weakTopics,
                                    adminRecords = adminRecords,
                                    totalQuestions = questions.size,
                                    totalVocabMastered = vocabMasteredCount,
                                    totalVocabCount = allVocab.size,
                                    themeMode = themeMode,
                                    vocabAccent = vocabAccent,
                                    onSelectTheme = vm::setThemeMode,
                                    onSelectAccent = vm::setVocabAccent,
                                    onReviewWeakTopic = vm::reviewWeakTopic,
                                    onLaunchWeakTopicsSession = { launchWeakReview() },
                                    onBuildBackupJson = vm::buildExportBackupJson,
                                    onRestoreBackupFile = { name, bytes ->
                                        vm.parseUploadedFile(name, bytes, Subject.MIXED, 0)
                                        studioInitialTab = StudioTab.VAULT
                                        currentTab = AppTab.STUDIO
                                    },
                                    onGrantAdmin = vm::grantAdmin,
                                    onRevokeAdmin = vm::revokeAdmin,
                                    onToast = vm::emitToast,
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager.value,
                                            scope = scope
                                        )
                                    },
                                    selectedTopics = selectedTopics,
                                    onToggleFocusTopic = vm::toggleFocusTopic,
                                    dayStreakSummary = dayStreakSummary,
                                    friendsCount = friendsCount,
                                    pendingFriendRequestCount = pendingFriendRequestCount,
                                    onOpenFriendsChat = { currentTab = AppTab.FRIENDS },
                                    onUpdateProfile = vm::updateStudentProfile,
                                    isEmailVerified = isEmailVerified,
                                    onOpenEmailVerification = vm::openEmailVerification,
                                    allUsersCount = allUsers.size,
                                    onOpenAdminPanel = if (isAdmin) openAdminPanel else null,
                                    fontScaleMode = fontScaleMode,
                                    onSelectFontScale = vm::setFontScaleMode,
                                    isOnline = isOnline,
                                    onOpenMeritList = vm::openMeritList,
                                    onOpenAiCoach = { vm.openAiStudyCoach(true) },
                                    onOpenCountdown = { activeOverlay = OverlayScreen.COUNTDOWN },
                                    examPresetCode = appConfig.examPresetCode,
                                    onSelectExamPreset = vm::selectExamPreset,
                                    onOpenFocusTimer = { activeOverlay = OverlayScreen.FOCUS_TIMER },
                                    onOpenInsightsBadges = { activeOverlay = OverlayScreen.INSIGHTS_BADGES },
                                    privacyAndTargets = privacyAndTargets,
                                    onUpdatePrivacyAndTargets = vm::updatePrivacyAndTargets,
                                    autoStreak = autoStreak,
                                    onOpenUnitExamHub = { activeOverlay = OverlayScreen.UNIT_EXAM_HUB },
                                    savedQuestionsCount = questionNotes.values.count { it.bookmarked },
                                    onLaunchSavedReview = {
                                        val savedIds = questionNotes.values.filter { it.bookmarked }.map { it.questionId }.toSet()
                                        val savedPool = questions.filter { it.id in savedIds }
                                        if (savedPool.isEmpty()) {
                                            vm.emitToast("এখনো কোনো প্রশ্ন সেভ বা বুকমার্ক করা হয়নি।")
                                        } else {
                                            vm.startSession(
                                                title = "সেভড ও বুকমার্কড প্রশ্ন (${savedPool.size}টি)",
                                                pool = savedPool,
                                                mode = SessionMode.PRACTICE,
                                                orderMode = OrderMode.ORIGINAL,
                                                dayNumber = currentDay,
                                                subject = Subject.MIXED.name,
                                                durationMinutes = appConfig.examDurationMinutes(savedPool.size)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isWideScreen) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        NavigationRail(
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                                ) {
                                    OrgLogoImage(size = 40.dp)
                                    IconButton(
                                        onClick = { showSearchDialog = true },
                                        modifier = Modifier.testTag("rail_global_search")
                                    ) {
                                        Icon(Icons.Outlined.Search, contentDescription = "গ্লোবাল সার্চ")
                                    }
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelBn
                                        )
                                    },
                                    label = { Text(tab.labelBn, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                        mainPaneContent(
                            Modifier
                                .weight(1f)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }
                }
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                if (currentTab != AppTab.HOME) {
                                    IconButton(
                                        onClick = { currentTab = AppTab.HOME },
                                        modifier = Modifier.testTag("top_back_to_home_btn")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.ArrowBack,
                                            contentDescription = "হোমে ফিরুন"
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.width(4.dp))
                                    OrgLogoImage(size = 34.dp)
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (currentTab == AppTab.HOME) "ADMISSION MASTER PRO" else currentTab.labelBn,
                                            style = if (currentTab == AppTab.HOME) {
                                                MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = EnglishFontFamily,
                                                    letterSpacing = 0.6.sp
                                                )
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (currentTab == AppTab.HOME) {
                                            BrandWordmarkBadge(compact = true)
                                        }
                                    }
                                    if (currentTab == AppTab.HOME) {
                                        Text(
                                            text = appConfig.appTitle.ifBlank { appConfig.appTagline },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { showSearchDialog = true },
                                    modifier = Modifier.testTag("top_global_search_btn")
                                ) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "দ্রুত খুঁজুন",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { showNavMenu = true },
                                        modifier = Modifier.testTag("top_three_dot_menu_btn")
                                    ) {
                                        Icon(
                                            Icons.Filled.MoreVert,
                                            contentDescription = "নেভিগেশন মেনু",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showNavMenu,
                                        onDismissRequest = { showNavMenu = false }
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = tab == currentTab
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = tab.labelBn,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = null,
                                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                onClick = {
                                                    showNavMenu = false
                                                    if (tab == AppTab.STUDIO) {
                                                        studioInitialTab = StudioTab.FOLDERS
                                                    }
                                                    currentTab = tab
                                                },
                                                modifier = Modifier.testTag("menu_${tab.testTag}")
                                            )
                                        }
                                        if (isAdmin) {
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "অ্যাডমিন প্যানেল",
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Outlined.AdminPanelSettings,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                },
                                                onClick = {
                                                    showNavMenu = false
                                                    openAdminPanel()
                                                },
                                                modifier = Modifier.testTag("menu_admin_panel")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    mainPaneContent(
                        Modifier
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }

        if (showSearchDialog) {
            GlobalSearchDialog(
                questions = questions,
                vocab = allVocab,
                onDismiss = { showSearchDialog = false },
                onPracticeQuestion = { q ->
                    vm.startSession(
                        title = "দ্রুত প্র্যাকটিস",
                        pool = listOf(q),
                        mode = SessionMode.PRACTICE,
                        orderMode = OrderMode.ORIGINAL,
                        dayNumber = q.dayNumber.toInt(),
                        subject = q.subject,
                        durationMinutes = 5
                    )
                },
                onSpeakVocab = { word -> speaker.speak(word, vocabAccent) }
            )
        }
        if (showCoachDialog) {
            AiStudyCoachDialog(
                isLoading = coachLoading,
                adviceText = coachText,
                errorText = coachError,
                onRefresh = { vm.refreshAiStudyCoach(forceRefresh = true) },
                onDismiss = vm::dismissAiStudyCoach
            )
        }
    }
}
