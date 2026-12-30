package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiImageState
import com.example.ai.RahatAiEngine
import com.example.data.firebase.RahatRepository
import com.example.data.firebase.toFriendlyBnMessage
import com.example.ui.screens.PendingRegistrationInfo
import com.example.data.local.AdmissionPresets
import com.example.data.local.AppDatabase
import com.example.data.local.AppStudyConfig
import com.example.data.local.CountdownDefaults
import com.example.data.local.CurrentAffairCard
import com.example.data.local.DailyReminderSettings
import com.example.data.local.DefaultCurrentAffairs
import com.example.data.local.OfflineQuestionCache
import com.example.data.local.RememberedStudent
import com.example.data.local.ThemePreferences
import com.example.data.local.UniversityCountdownItem
import com.example.data.local.UniversityExamPreset
import com.example.data.local.VocabEntity
import com.example.data.local.VocabSeedLoader
import com.example.data.local.observeConnectivity
import com.example.notifications.DailyReminderScheduler
import com.example.widget.StudyProgressWidgetProvider
import com.example.data.model.ActiveSession
import com.example.data.model.AdminRecord
import com.example.data.model.ChatMessage
import com.example.data.model.CustomSet
import com.example.data.model.DailyProgress
import com.example.data.model.DayStreakSummary
import com.example.data.model.ExamHistory
import com.example.data.model.FontScaleMode
import com.example.data.model.Friendship
import com.example.data.model.ModelTestAttempt
import com.example.data.model.OrderMode
import com.example.data.model.PublicProfile
import com.example.data.model.Question
import com.example.data.model.QuestionNote
import com.example.data.model.QuizBattle
import com.example.data.model.SessionMode
import com.example.data.model.StudyGroup
import com.example.data.model.Subject
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.data.model.VocabAccent
import com.example.data.model.VocabDeck
import com.example.data.model.VocabEntry
import com.example.data.model.VocabProgress
import com.example.data.model.WeakTopic
import com.example.data.model.computeDayStreakSummary
import com.example.data.model.makeQuestionFingerprint
import com.example.data.model.normalizeMeritTestKey
import com.example.data.parser.ImportParseResult
import com.example.data.parser.ImportParsers
import com.example.data.parser.ParsedQuestionDraft
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ExamResultSummary(
    val title: String,
    val mode: SessionMode,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val score: Double,
    val maxScore: Double,
    val elapsedSeconds: Long,
    val englishCorrect: Int,
    val englishTotal: Int,
    val banglaCorrect: Int,
    val banglaTotal: Int,
    val gkCorrect: Int,
    val gkTotal: Int,
    val questionIds: List<String>,
    val userAnswers: Map<Int, Int>
)

data class LiveSessionState(
    val sessionId: String,
    val title: String,
    val mode: SessionMode,
    val orderMode: OrderMode,
    val dayNumber: Int,
    val subject: String,
    val questions: List<Question>,
    val currentIndex: Int = 0,
    val answers: Map<Int, Int> = emptyMap(),
    val flagged: Set<Int> = emptySet(),
    val positiveMark: Double = 1.0,
    val negativeMark: Double = 0.25,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val deadlineMillis: Long = System.currentTimeMillis() + 1_200_000L,
    val isSubmitted: Boolean = false,
    val resultSummary: ExamResultSummary? = null,
    val isCreatedInCloud: Boolean = false,
    val topicLabel: String = "",
    val isAiTopicSession: Boolean = false,
    val isVocabExam: Boolean = false,
    val requiresOmrGate: Boolean = false,
    val isOmrVerified: Boolean = true,
    val durationMinutes: Int = 20
)

data class VocabBatchProgress(
    val isRunning: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val currentWord: String = ""
)

data class EmailVerificationUiState(
    val isSending: Boolean = false,
    val isChecking: Boolean = false,
    val linkSent: Boolean = false,
    val cooldownSeconds: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val showModal: Boolean = false
)

class RahatViewModel(
    private val appContext: Context,
    private val repository: RahatRepository,
    private val database: AppDatabase,
    private val prefs: ThemePreferences,
    private val aiEngine: RahatAiEngine,
    val currentUserId: String,
    initialRegistration: PendingRegistrationInfo? = null
) : ViewModel() {

    private val vocabDao = database.vocabDao()

    private val _userRole = MutableStateFlow(UserRole.MEMBER)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    val isAdmin: Boolean
        get() = _userRole.value == UserRole.ADMIN || _userRole.value == UserRole.SUPER_ADMIN

    val isSuperAdmin: Boolean
        get() = _userRole.value == UserRole.SUPER_ADMIN

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isProfileLoaded = MutableStateFlow(false)
    val isProfileLoaded: StateFlow<Boolean> = _isProfileLoaded.asStateFlow()

    private val _hasProfileSnapshot = MutableStateFlow(false)
    val hasProfileSnapshot: StateFlow<Boolean> = _hasProfileSnapshot.asStateFlow()

    private val _isGeneratingAi = MutableStateFlow(false)
    val isGeneratingAi: StateFlow<Boolean> = _isGeneratingAi.asStateFlow()

    private val _aiProgressText = MutableStateFlow<String?>(null)
    val aiProgressText: StateFlow<String?> = _aiProgressText.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _vocabImages = MutableStateFlow<Map<String, AiImageState>>(emptyMap())
    val vocabImages: StateFlow<Map<String, AiImageState>> = _vocabImages.asStateFlow()

    private val _vocabBatchProgress = MutableStateFlow(VocabBatchProgress())
    val vocabBatchProgress: StateFlow<VocabBatchProgress> = _vocabBatchProgress.asStateFlow()
    private var vocabBatchJob: Job? = null
    private var aiSessionJob: Job? = null
    private val sessionFlushedAnswered = mutableMapOf<String, Int>()
    private val sessionRoutineMarked = mutableSetOf<String>()

    // Preferences
    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.LIGHT)

    val fontScaleMode: StateFlow<FontScaleMode> = prefs.fontScaleMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FontScaleMode.NORMAL)

    val examCountdowns: StateFlow<List<UniversityCountdownItem>> = prefs.examCountdowns
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            CountdownDefaults.defaultUniversities()
        )

    val dailyReminderSettings: StateFlow<DailyReminderSettings> = prefs.dailyReminderSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DailyReminderSettings())

    val isOnline: StateFlow<Boolean> = observeConnectivity(appContext)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val vocabAccent: StateFlow<VocabAccent> = prefs.vocabAccent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VocabAccent.UK)

    val currentRoutineDay: StateFlow<Int> = prefs.currentRoutineDay
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 1)

    val selectedTopics: StateFlow<Set<String>> = prefs.selectedTopics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val rememberedStudent: StateFlow<RememberedStudent?> = prefs.rememberedStudent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val appConfig: StateFlow<AppStudyConfig> = prefs.appConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppStudyConfig())

    // AI Smart Explanation & Coach states
    private val _explainTarget = MutableStateFlow<Question?>(null)
    val explainTarget: StateFlow<Question?> = _explainTarget.asStateFlow()
    private val _explainLoading = MutableStateFlow(false)
    val explainLoading: StateFlow<Boolean> = _explainLoading.asStateFlow()
    private val _explainText = MutableStateFlow<String?>(null)
    val explainText: StateFlow<String?> = _explainText.asStateFlow()
    private val _explainError = MutableStateFlow<String?>(null)
    val explainError: StateFlow<String?> = _explainError.asStateFlow()

    private val _showCoachDialog = MutableStateFlow(false)
    val showCoachDialog: StateFlow<Boolean> = _showCoachDialog.asStateFlow()
    private val _coachLoading = MutableStateFlow(false)
    val coachLoading: StateFlow<Boolean> = _coachLoading.asStateFlow()
    private val _coachText = MutableStateFlow<String?>(null)
    val coachText: StateFlow<String?> = _coachText.asStateFlow()
    private val _coachError = MutableStateFlow<String?>(null)
    val coachError: StateFlow<String?> = _coachError.asStateFlow()

    // Merit List stream
    private val _activeMeritTestKey = MutableStateFlow<String?>(null)
    private val _activeMeritTestTitle = MutableStateFlow("")
    val activeMeritTestTitle: StateFlow<String> = _activeMeritTestTitle.asStateFlow()
    val showMeritScreen: StateFlow<Boolean> = _activeMeritTestKey.map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val meritEntries: StateFlow<List<ModelTestAttempt>> = _activeMeritTestKey
        .flatMapLatest { key ->
            if (key.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMeritList(key)
        }
        .safeState(emptyList(), "meritList")

    // Live 1v1 Quiz Battles stream
    val quizBattles: StateFlow<List<QuizBattle>> = repository.observeQuizBattles(currentUserId)
        .safeState(emptyList(), "quizBattles")

    // Study Groups / Clans stream
    val studyGroups: StateFlow<List<StudyGroup>> = repository.observeStudyGroups(currentUserId)
        .safeState(emptyList(), "studyGroups")

    // Written Practice AI Evaluator states
    private val _writtenLoading = MutableStateFlow(false)
    val writtenLoading: StateFlow<Boolean> = _writtenLoading.asStateFlow()
    private val _writtenResult = MutableStateFlow<String?>(null)
    val writtenResult: StateFlow<String?> = _writtenResult.asStateFlow()
    private val _writtenError = MutableStateFlow<String?>(null)
    val writtenError: StateFlow<String?> = _writtenError.asStateFlow()

    // Daily Current Affairs states
    private val _currentAffairs = MutableStateFlow<List<CurrentAffairCard>>(DefaultCurrentAffairs.ITEMS)
    val currentAffairs: StateFlow<List<CurrentAffairCard>> = _currentAffairs.asStateFlow()
    private val _affairsLoading = MutableStateFlow(false)
    val affairsLoading: StateFlow<Boolean> = _affairsLoading.asStateFlow()
    private val _affairsError = MutableStateFlow<String?>(null)
    val affairsError: StateFlow<String?> = _affairsError.asStateFlow()

    // Helper for two-tier CancellationException unwrapping on Firestore streams
    private fun <T> Flow<T>.safeState(initial: T, tag: String): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Stream error [$tag]", root)
            _lastError.value = root.toFriendlyBnMessage()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    // Firestore Real-time Streams
    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .onEach { profile ->
            _hasProfileSnapshot.value = true
            if (profile != null && (profile.hscRoll.isNotBlank() || profile.hscReg.isNotBlank())) {
                prefs.saveRememberedStudent(
                    RememberedStudent(
                        fullName = profile.displayName,
                        phone = profile.phone,
                        hscRoll = profile.hscRoll,
                        hscReg = profile.hscReg,
                        email = profile.email
                    )
                )
            }
        }
        .safeState(null, "profile")

    val questions: StateFlow<List<Question>> = repository.observeQuestions(currentUserId)
        .onEach { list ->
            if (list.isNotEmpty()) {
                viewModelScope.launch(Dispatchers.IO) {
                    OfflineQuestionCache.saveQuestions(appContext, list)
                }
            }
        }
        .safeState(emptyList(), "questions")

    val vaultFiles: StateFlow<List<VaultFile>> = repository.observeVaultFiles(currentUserId)
        .safeState(emptyList(), "vaultFiles")

    val customSets: StateFlow<List<CustomSet>> = repository.observeCustomSets(currentUserId)
        .safeState(emptyList(), "customSets")

    val vocabDecks: StateFlow<List<VocabDeck>> = repository.observeVocabDecks(currentUserId)
        .safeState(emptyList(), "vocabDecks")

    val activeSessions: StateFlow<List<ActiveSession>> = repository.observeActiveSessions(currentUserId)
        .safeState(emptyList(), "activeSessions")

    val examHistory: StateFlow<List<ExamHistory>> = repository.observeExamHistory(currentUserId)
        .safeState(emptyList(), "examHistory")

    val weakTopics: StateFlow<List<WeakTopic>> = repository.observeWeakTopics(currentUserId)
        .safeState(emptyList(), "weakTopics")

    val questionNotes: StateFlow<Map<String, QuestionNote>> = repository.observeQuestionNotes(currentUserId)
        .safeState(emptyMap(), "questionNotes")

    val vocabProgress: StateFlow<Map<String, VocabProgress>> = repository.observeVocabProgress(currentUserId)
        .safeState(emptyMap(), "vocabProgress")

    val dailyProgress: StateFlow<Map<Int, DailyProgress>> = repository.observeDailyProgress(currentUserId)
        .safeState(emptyMap(), "dailyProgress")

    val dayStreakSummary: StateFlow<DayStreakSummary> = dailyProgress
        .map { computeDayStreakSummary(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            computeDayStreakSummary(emptyMap())
        )

    val publicProfiles: StateFlow<List<PublicProfile>> = repository.observePublicProfiles(currentUserId)
        .safeState(emptyList(), "publicProfiles")

    val friendships: StateFlow<List<Friendship>> = repository.observeFriendships(currentUserId)
        .safeState(emptyList(), "friendships")

    private val _activeChatFriendshipId = MutableStateFlow<String?>(null)
    val activeChatFriendshipId: StateFlow<String?> = _activeChatFriendshipId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatFriendshipId
        .flatMapLatest { fid ->
            if (fid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeChatMessages(fid, currentUserId)
        }
        .safeState(emptyList(), "chatMessages")

    private var lastSyncedStreakTriple: Triple<Long, Long, Long>? = null

    private val _emailVerifyState = MutableStateFlow(EmailVerificationUiState())
    val emailVerifyState: StateFlow<EmailVerificationUiState> = _emailVerifyState.asStateFlow()
    private var emailCooldownJob: Job? = null

    private val _adminRecords = MutableStateFlow<List<AdminRecord>>(emptyList())
    val adminRecords: StateFlow<List<AdminRecord>> = _adminRecords.asStateFlow()

    private val _allUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val allUsers: StateFlow<List<UserProfile>> = _allUsers.asStateFlow()

    // Room Vocabulary Stream (1,094 PDF seed entries + custom user words)
    val allVocab: StateFlow<List<VocabEntry>> = vocabDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Active Live Exam / Practice Session
    private val _liveSession = MutableStateFlow<LiveSessionState?>(null)
    val liveSession: StateFlow<LiveSessionState?> = _liveSession.asStateFlow()

    // Upload & Review Drafts
    private val _pendingImport = MutableStateFlow<ImportParseResult?>(null)
    val pendingImport: StateFlow<ImportParseResult?> = _pendingImport.asStateFlow()

    private val _pendingFileName = MutableStateFlow("")
    val pendingFileName: StateFlow<String> = _pendingFileName.asStateFlow()

    init {
        viewModelScope.launch {
            _isSyncing.value = true
            // Seed exact 1,094 vocab entries from bundled PDF assets into Room cache
            runCatching { VocabSeedLoader.ensureSeeded(appContext, vocabDao) }
                .onFailure { Log.w(TAG, "Vocab seeding error", it) }

            // Ensure profile & resolve user role
            repository.ensureUserProfile()
            if (initialRegistration != null) {
                repository.saveRegistrationDetails(
                    fullName = initialRegistration.fullName,
                    phone = initialRegistration.phone,
                    hscRoll = initialRegistration.hscRoll,
                    hscReg = initialRegistration.hscReg
                )
            }
            _isProfileLoaded.value = true
            val role = repository.resolveCurrentUserRole()
            _userRole.value = role
            if (role == UserRole.SUPER_ADMIN) {
                launch {
                    repository.observeAdmins(currentUserId)
                        .catch { error ->
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            Log.w(TAG, "Admins stream error", error)
                        }
                        .collect { _adminRecords.value = it }
                }
                launch {
                    repository.observeAllUsers(currentUserId)
                        .catch { error ->
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            Log.w(TAG, "Users stream error", error)
                        }
                        .collect { _allUsers.value = it }
                }
            }
            _isSyncing.value = false
        }

        // Keep Firestore streak stats & public leaderboard profile synced with 3-pillar Day streaks
        viewModelScope.launch {
            combine(dayStreakSummary, userProfile) { summary, profile ->
                Triple(
                    summary.consecutiveDays.toLong(),
                    summary.totalCompletedDays.toLong(),
                    profile?.totalMcqSolved ?: 0L
                )
            }
                .distinctUntilChanged()
                .collect { triple ->
                    if (_isProfileLoaded.value && triple != lastSyncedStreakTriple) {
                        lastSyncedStreakTriple = triple
                        repository.syncStreakStats(
                            streakDays = triple.first,
                            completedRoutineDays = triple.second,
                            totalMcqSolved = triple.third
                        )
                    }
                }
        }
    }

    fun applyPendingRegistration(info: PendingRegistrationInfo) {
        viewModelScope.launch {
            repository.saveRegistrationDetails(info.fullName, info.phone, info.hscRoll, info.hscReg)
                .onSuccess {
                    prefs.saveRememberedStudent(
                        RememberedStudent(
                            fullName = info.fullName,
                            phone = info.phone,
                            hscRoll = info.hscRoll,
                            hscReg = info.hscReg,
                            email = userProfile.value?.email.orEmpty()
                        )
                    )
                    emitToast("শিক্ষার্থী তথ্য সংরক্ষিত হয়েছে!")
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun updateStudentProfile(
        fullName: String,
        phone: String,
        hscRoll: String,
        hscReg: String,
        bio: String? = null,
        targetUnit: String? = null,
        batch: String? = null,
        photoData: String? = null
    ) {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanRoll = com.example.ui.screens.normalizeDigitsToAscii(hscRoll)
        val cleanReg = com.example.ui.screens.normalizeDigitsToAscii(hscReg)
        if (cleanName.length < 2) {
            emitToast("অনুগ্রহ করে সঠিক নাম লিখুন।")
            return
        }
        if (cleanRoll.length < 4 || cleanReg.length < 4) {
            emitToast("অনুগ্রহ করে সঠিক HSC রোল ও রেজিস্ট্রেশন নম্বর লিখুন।")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            repository.saveRegistrationDetails(
                fullName = cleanName,
                phone = cleanPhone,
                hscRoll = cleanRoll,
                hscReg = cleanReg,
                bio = bio,
                targetUnit = targetUnit,
                batch = batch,
                photoData = photoData
            )
                .onSuccess {
                    prefs.saveRememberedStudent(
                        RememberedStudent(
                            fullName = cleanName,
                            phone = cleanPhone,
                            hscRoll = cleanRoll,
                            hscReg = cleanReg,
                            email = userProfile.value?.email.orEmpty()
                        )
                    )
                    emitToast("প্রোফাইল সফলভাবে আপডেট হয়েছে!")
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
            _isSyncing.value = false
        }
    }

    // --- 3-Pillar Routine Day Streak & Friends / Chat Actions ---
    fun toggleDayRoutineDone(dayNumber: Int, completed: Boolean) {
        viewModelScope.launch {
            repository.setDayRoutineCompleted(dayNumber, completed)
                .onSuccess {
                    emitToast(
                        if (completed) "দিন $dayNumber এর রুটিন সম্পন্ন হিসেবে মার্ক হয়েছে!"
                        else "দিন $dayNumber এর রুটিন আনমার্ক করা হয়েছে।"
                    )
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun sendFriendRequest(targetUid: String) {
        viewModelScope.launch {
            repository.sendFriendRequest(targetUid)
                .onSuccess { emitToast("ফ্রেন্ড রিকোয়েস্ট পাঠানো হয়েছে!") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun acceptFriendRequest(friendship: Friendship) {
        viewModelScope.launch {
            repository.acceptFriendRequest(friendship)
                .onSuccess { emitToast("এখন আপনারা বন্ধু! চ্যাট শুরু করতে পারেন।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun removeOrDeclineFriendship(friendshipId: String) {
        viewModelScope.launch {
            if (_activeChatFriendshipId.value == friendshipId) {
                _activeChatFriendshipId.value = null
            }
            repository.removeOrDeclineFriendship(friendshipId)
                .onSuccess { emitToast("সম্পর্ক/রিকোয়েস্ট মুছে ফেলা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun openChat(friendshipId: String) {
        _activeChatFriendshipId.value = friendshipId
    }

    fun closeChat() {
        _activeChatFriendshipId.value = null
    }

    fun sendChatMessage(friendship: Friendship, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendChatMessage(friendship, text)
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun deleteChatMessage(friendshipId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteChatMessage(friendshipId, messageId)
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- Firebase Email Link Verification (zero-config, no OTP codes) ---
    fun openEmailVerification() {
        _emailVerifyState.value = _emailVerifyState.value.copy(
            showModal = true,
            errorMessage = null,
            statusMessage = null
        )
    }

    fun dismissEmailVerification() {
        _emailVerifyState.value = _emailVerifyState.value.copy(
            showModal = false,
            errorMessage = null
        )
    }

    fun syncVerifiedEmailFromGoogle() {
        viewModelScope.launch {
            repository.markUserEmailVerifiedFlag()
        }
    }

    private fun startEmailCooldown(seconds: Int = 60) {
        emailCooldownJob?.cancel()
        emailCooldownJob = viewModelScope.launch {
            for (sec in seconds downTo 0) {
                _emailVerifyState.value = _emailVerifyState.value.copy(cooldownSeconds = sec)
                if (sec > 0) kotlinx.coroutines.delay(1_000L)
            }
        }
    }

    fun sendEmailVerificationLink() {
        val current = _emailVerifyState.value
        if (current.isSending || current.cooldownSeconds > 0) return
        viewModelScope.launch {
            _emailVerifyState.value = _emailVerifyState.value.copy(
                isSending = true,
                errorMessage = null,
                statusMessage = "আপনার ইমেইলে ভেরিফিকেশন মেসেজ পাঠানো হচ্ছে..."
            )
            repository.sendFirebaseEmailVerificationLink()
                .onSuccess {
                    _emailVerifyState.value = _emailVerifyState.value.copy(
                        isSending = false,
                        linkSent = true,
                        statusMessage = "আপনার ইমেইলে ভেরিফিকেশন মেসেজ পাঠানো হয়েছে। ইনবক্স বা স্প্যাম ফোল্ডার খুলে লিংকে ক্লিক করুন, তারপর ফিরে এসে 'ভেরিফাই চেক করুন' বাটনে ট্যাপ করুন।"
                    )
                    startEmailCooldown(60)
                    emitToast("ইমেইলে ভেরিফিকেশন মেসেজ পাঠানো হয়েছে!")
                }
                .onFailure { err ->
                    _emailVerifyState.value = _emailVerifyState.value.copy(
                        isSending = false,
                        statusMessage = null,
                        errorMessage = err.localizedMessage ?: "ভেরিফিকেশন মেসেজ পাঠানো যায়নি। কিছুক্ষণ পর আবার চেষ্টা করুন।"
                    )
                }
        }
    }

    fun checkEmailVerificationStatus() {
        viewModelScope.launch {
            _emailVerifyState.value = _emailVerifyState.value.copy(
                isChecking = true,
                errorMessage = null
            )
            repository.reloadAndCheckFirebaseEmailVerified()
                .onSuccess { verified ->
                    if (verified) {
                        repository.markUserEmailVerifiedFlag()
                            .onSuccess {
                                _emailVerifyState.value = _emailVerifyState.value.copy(
                                    isChecking = false,
                                    showModal = false,
                                    statusMessage = "আপনার ইমেইল সফলভাবে ভেরিফাই হয়েছে!",
                                    errorMessage = null
                                )
                                emitToast("অভিনন্দন! আপনার ইমেইল ভেরিফাই সম্পন্ন হয়েছে।")
                            }
                            .onFailure { err ->
                                _emailVerifyState.value = _emailVerifyState.value.copy(
                                    isChecking = false,
                                    errorMessage = err.toFriendlyBnMessage()
                                )
                            }
                    } else {
                        _emailVerifyState.value = _emailVerifyState.value.copy(
                            isChecking = false,
                            errorMessage = "এখনো ভেরিফাই হয়নি। আপনার ইমেইলের ইনবক্স বা স্প্যাম ফোল্ডারে পাঠানো লিংকে ক্লিক করে আবার চেক করুন।"
                        )
                    }
                }
                .onFailure { err ->
                    _emailVerifyState.value = _emailVerifyState.value.copy(
                        isChecking = false,
                        errorMessage = err.localizedMessage ?: "ভেরিফিকেশন স্ট্যাটাস যাচাই করতে সমস্যা হয়েছে।"
                    )
                }
        }
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun clearError() {
        _lastError.value = null
    }

    fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
            repository.syncThemePreference(mode)
        }
    }

    fun setFontScaleMode(mode: FontScaleMode) {
        viewModelScope.launch { prefs.setFontScaleMode(mode) }
    }

    fun saveExamCountdowns(items: List<UniversityCountdownItem>) {
        viewModelScope.launch { prefs.saveExamCountdowns(items) }
    }

    fun saveDailyReminderSettings(settings: DailyReminderSettings) {
        viewModelScope.launch { prefs.saveDailyReminderSettings(settings) }
    }

    fun setVocabAccent(accent: VocabAccent) {
        viewModelScope.launch { prefs.setVocabAccent(accent) }
    }

    fun setCurrentRoutineDay(day: Int) {
        viewModelScope.launch { prefs.setCurrentRoutineDay(day) }
    }

    fun toggleFocusTopic(topic: String) {
        viewModelScope.launch { prefs.toggleFocusTopic(topic) }
    }

    fun saveAppConfig(config: AppStudyConfig) {
        viewModelScope.launch {
            prefs.saveAppConfig(config)
            emitToast("অ্যাপ সেটিংস ও কনফিগারেশন সংরক্ষিত হয়েছে!")
        }
    }

    fun resetAppConfig() {
        viewModelScope.launch {
            prefs.resetAppConfig()
            emitToast("ডিফল্ট সেটিংস পুনরায় চালু হয়েছে।")
        }
    }

    fun addFocusMinutes(minutes: Int, subjectKey: String = "MIXED") {
        viewModelScope.launch {
            prefs.addFocusMinutes(minutes, subjectKey)
            prefs.mirrorFocusWidgetPrefs(
                streakDays = dayStreakSummary.value.consecutiveDays,
                todayPct = dailyProgress.value[currentRoutineDay.value]?.completionPercent ?: 0
            )
            StudyProgressWidgetProvider.updateAllWidgets(appContext)
            emitToast("দারুণ! আজকের ফোকাস স্টাডিতে +$minutes মিনিট যোগ হয়েছে।")
        }
    }

    fun setDailyFocusTargetHours(hours: Int) {
        viewModelScope.launch {
            prefs.setDailyFocusTargetHours(hours)
            StudyProgressWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun selectExamPreset(preset: UniversityExamPreset) {
        viewModelScope.launch {
            prefs.setExamPreset(preset.code, preset.positiveMark, preset.negativeMark)
            emitToast("${preset.nameBn} প্রিসেট চালু হয়েছে (+${preset.positiveMark} / -${preset.negativeMark})")
        }
    }

    fun saveNightRevisionSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefs.saveNightRevisionSettings(enabled, hour, minute)
            DailyReminderScheduler.scheduleNightRevision(appContext, enabled, hour, minute)
            emitToast(if (enabled) "রাতের রিভিশন রিমাইন্ডার চালু হয়েছে!" else "রাতের রিভিশন রিমাইন্ডার বন্ধ হয়েছে।")
        }
    }

    // --- Admin Management (super_admin only) ---
    fun grantAdmin(targetUid: String, note: String) {
        if (!isSuperAdmin) {
            emitToast("শুধুমাত্র সুপার অ্যাডমিন অ্যাডমিন নিয়োগ করতে পারেন।")
            return
        }
        viewModelScope.launch {
            repository.grantAdminRole(targetUid, UserRole.ADMIN, note)
                .onSuccess { emitToast("অ্যাডমিন ভূমিকা সফলভাবে যোগ করা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun revokeAdmin(targetUid: String) {
        if (!isSuperAdmin) {
            emitToast("অনুমতি নেই।")
            return
        }
        viewModelScope.launch {
            repository.revokeAdminRole(targetUid)
                .onSuccess { emitToast("অ্যাডমিন ভূমিকা বাতিল করা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- Question CRUD ---
    fun saveSingleQuestion(
        existingId: String?,
        draft: ParsedQuestionDraft,
        publishOrg: Boolean,
        onDone: () -> Unit = {}
    ) {
        val visibility = if (publishOrg && isAdmin) "org" else "private"
        viewModelScope.launch {
            val existingFp = questions.value
                .filter { it.id != existingId }
                .map { it.fingerprint }
                .toSet()
            val fp = makeQuestionFingerprint(draft.text)
            if (existingId == null && fp in existingFp) {
                emitToast("ডুপ্লিকেট প্রশ্ন! এই প্রশ্নটি ইতিমধ্যেই প্রশ্নব্যাংকে রয়েছে।")
                return@launch
            }
            _isSyncing.value = true
            repository.createOrUpdateQuestion(existingId, draft, visibility)
                .onSuccess {
                    emitToast(if (existingId == null) "প্রশ্নটি সফলভাবে সংরক্ষিত হয়েছে।" else "প্রশ্নটি আপডেট হয়েছে।")
                    onDone()
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
            _isSyncing.value = false
        }
    }

    fun cloneQuestion(question: Question) {
        val draft = ParsedQuestionDraft(
            text = "${question.text} (কপি)",
            optionA = question.optionA,
            optionB = question.optionB,
            optionC = question.optionC,
            optionD = question.optionD,
            correctIndex = question.safeCorrectIndex(),
            explanation = question.explanation,
            subject = Subject.fromRaw(question.subject),
            topic = question.topic,
            dayNumber = question.dayNumber.toInt(),
            source = question.source,
            tags = question.tags
        )
        viewModelScope.launch {
            val vis = if (isAdmin && question.visibility == "org") "org" else "private"
            repository.createOrUpdateQuestion(null, draft, vis)
                .onSuccess { emitToast("প্রশ্নটি ক্লোন করা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            repository.deleteQuestion(questionId)
                .onSuccess { emitToast("প্রশ্নটি মুছে ফেলা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun bulkUpdateQuestions(ids: List<String>, dayNumber: Int?, subject: Subject?, tag: String?) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.bulkUpdateQuestionsDayAndSubject(ids, dayNumber, subject, tag)
                .onSuccess { emitToast("${ids.size}টি প্রশ্ন বাল্ক আপডেট হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- File Import & Vault ---
    fun parseUploadedFile(
        fileName: String,
        bytes: ByteArray,
        defaultSubject: Subject,
        defaultDay: Int
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val existingFp = questions.value.map { it.fingerprint }.toSet()
            val result = withContext(Dispatchers.Default) {
                ImportParsers.parseByExtension(fileName, bytes, defaultSubject, defaultDay, existingFp)
            }
            _pendingFileName.value = fileName
            _pendingImport.value = result
            _isSyncing.value = false
            emitToast("পার্স সম্পন্ন: ${result.drafts.size}টি প্রশ্ন, ${result.errorsBn.size}টি ত্রুটি।")
        }
    }

    fun parsePastedText(
        rawText: String,
        format: String,
        defaultSubject: Subject,
        defaultDay: Int
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val existingFp = questions.value.map { it.fingerprint }.toSet()
            val result = withContext(Dispatchers.Default) {
                when (format) {
                    "JSON" -> ImportParsers.parseJson(rawText, defaultSubject, defaultDay, existingFp)
                    "CSV" -> ImportParsers.parseCsv(rawText, defaultSubject, defaultDay, existingFp)
                    else -> ImportParsers.parseTxt(rawText, defaultSubject, defaultDay, existingFp)
                }
            }
            _pendingFileName.value = "pasted_${format.lowercase()}_${System.currentTimeMillis()}.${format.lowercase()}"
            _pendingImport.value = result
            _isSyncing.value = false
        }
    }

    fun updatePendingDraft(index: Int, updated: ParsedQuestionDraft) {
        val current = _pendingImport.value ?: return
        val mutable = current.drafts.toMutableList()
        if (index in mutable.indices) {
            mutable[index] = updated
            _pendingImport.value = current.copy(drafts = mutable)
        }
    }

    fun removePendingDraft(index: Int) {
        val current = _pendingImport.value ?: return
        val mutable = current.drafts.toMutableList()
        if (index in mutable.indices) {
            mutable.removeAt(index)
            _pendingImport.value = current.copy(drafts = mutable)
        }
    }

    fun clearPendingImport() {
        _pendingImport.value = null
        _pendingFileName.value = ""
    }

    fun commitPendingImport(
        title: String,
        category: VaultCategory,
        subject: Subject,
        dayNumber: Int,
        skipDuplicates: Boolean,
        publishOrg: Boolean
    ) {
        val pending = _pendingImport.value ?: return
        val toSave = if (skipDuplicates) pending.drafts.filterNot { it.isDuplicate } else pending.drafts
        if (toSave.isEmpty()) {
            emitToast("সংরক্ষণের মতো নতুন প্রশ্ন নেই।")
            return
        }
        val visibility = if (publishOrg && isAdmin) "org" else "private"
        viewModelScope.launch {
            _isSyncing.value = true
            repository.bulkSaveQuestionsWithVault(
                title = title.ifBlank { _pendingFileName.value },
                fileName = _pendingFileName.value.ifBlank { "import.txt" },
                fileType = pending.fileType,
                category = category,
                subject = subject,
                dayNumber = dayNumber,
                drafts = toSave,
                errorCount = pending.errorsBn.size,
                visibility = visibility
            ).onSuccess { count ->
                emitToast("$count টি প্রশ্ন ভল্টে সফলভাবে সংরক্ষিত হয়েছে!")
                clearPendingImport()
            }.onFailure {
                emitToast(it.toFriendlyBnMessage())
            }
            _isSyncing.value = false
        }
    }

    /**
     * Direct 22-day folder slot upload (e.g., Day 1 -> QB-1 / QB-2 / MT-1 / MT-2).
     * Parses JSON/CSV/TXT/PDF and immediately saves the unchanged fixed questions into the slot.
     */
    fun uploadDirectlyToFolderSlot(
        slotPrefix: String,
        slotTitle: String,
        category: VaultCategory,
        dayNumber: Int,
        fileName: String,
        bytes: ByteArray,
        replaceExistingFileId: String? = null,
        publishOrg: Boolean = false
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = withContext(Dispatchers.Default) {
                ImportParsers.parseByExtension(fileName, bytes, Subject.MIXED, dayNumber, emptySet())
            }
            if (result.drafts.isEmpty()) {
                _isSyncing.value = false
                emitToast("ফাইলে কোনো বৈধ প্রশ্ন পাওয়া যায়নি। JSON/CSV/TXT/PDF ফরম্যাট যাচাই করুন।")
                return@launch
            }
            // If replacing a slot, remove the old vault file and its questions so only the latest file represents the slot
            if (!replaceExistingFileId.isNullOrBlank()) {
                repository.deleteVaultFile(replaceExistingFileId, isAdmin = isAdmin)
            }
            val encodedFileName = "${slotPrefix}__${fileName.take(160)}"
            val vis = if (publishOrg && isAdmin) "org" else "private"
            repository.bulkSaveQuestionsWithVault(
                title = slotTitle,
                fileName = encodedFileName,
                fileType = result.fileType,
                category = category,
                subject = Subject.MIXED,
                dayNumber = dayNumber,
                drafts = result.drafts,
                errorCount = result.errorsBn.size,
                visibility = vis
            ).onSuccess { count ->
                emitToast("$slotTitle ফোল্ডারে $count টি প্রশ্ন সফলভাবে আপলোড হয়েছে!")
            }.onFailure { err ->
                emitToast(err.toFriendlyBnMessage())
            }
            _isSyncing.value = false
        }
    }

    fun deleteVaultFile(fileId: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.deleteVaultFile(fileId, isAdmin = isAdmin)
                .onSuccess { deletedQs ->
                    if (deletedQs > 0) {
                        emitToast("ফাইল ও এর $deletedQs টি প্রশ্ন ডিলিট হয়েছে। এখন নতুন ফাইল সেভ করতে পারবেন।")
                    } else {
                        emitToast("ফাইলটি ডিলিট হয়েছে। এখন নতুন ফাইল সেভ করতে পারবেন।")
                    }
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
            _isSyncing.value = false
        }
    }

    // --- Custom Sets (Mix & Build Studio) ---
    fun buildCustomSet(
        title: String,
        description: String,
        subject: Subject,
        dayNumber: Int,
        questionIds: List<String>,
        examMode: OrderMode,
        durationMinutes: Int,
        positiveMark: Double,
        negativeMark: Double,
        publishOrg: Boolean,
        autoSortBySubject: Boolean
    ) {
        if (title.isBlank() || questionIds.isEmpty()) {
            emitToast("সেটের নাম ও কমপক্ষে ১টি প্রশ্ন নির্বাচন করুন।")
            return
        }
        val orderedIds = if (autoSortBySubject) {
            val lookup = questions.value.associateBy { it.id }
            val order = mapOf("ENGLISH" to 0, "BANGLA" to 1, "GK" to 2, "MIXED" to 3)
            questionIds.sortedBy { qid -> order[lookup[qid]?.subject] ?: 4 }
        } else questionIds

        val visibility = if (publishOrg && isAdmin) "org" else "private"
        viewModelScope.launch {
            repository.createCustomSet(
                title = title,
                description = description,
                subject = subject,
                dayNumber = dayNumber,
                questionIds = orderedIds,
                examMode = examMode,
                durationMinutes = durationMinutes,
                positiveMark = positiveMark,
                negativeMark = negativeMark,
                visibility = visibility
            ).onSuccess { emitToast("কাস্টম সেট '${title}' তৈরি হয়েছে!") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun deleteCustomSet(setId: String) {
        viewModelScope.launch {
            repository.deleteCustomSet(setId)
                .onSuccess { emitToast("সেট মুছে ফেলা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- Vocabulary CRUD & Progress ---
    fun addCustomVocab(dayNumber: Int, category: String, word: String, meaning: String, errata: String) {
        if (word.isBlank() || meaning.isBlank()) {
            emitToast("শব্দ ও বাংলা অর্থ লিখুন।")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val nextSerial = vocabDao.maxSerial() + 1
            val entity = VocabEntity(
                id = "v_custom_${UUID.randomUUID().toString().take(8)}",
                serial = nextSerial,
                dayNumber = dayNumber.coerceIn(1, 16),
                category = category.ifBlank { "Custom" },
                word = word.trim(),
                meaning = meaning.trim(),
                errata = errata.trim(),
                isCustom = true
            )
            vocabDao.upsert(entity)
            emitToast("নতুন ভোকাবুলারি যোগ হয়েছে।")
        }
    }

    fun deleteCustomVocab(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            vocabDao.deleteCustomById(entryId)
            emitToast("কাস্টম শব্দ মুছে ফেলা হয়েছে।")
        }
    }

    fun createVocabDeckMeta(title: String, category: String, dayNumber: Int, description: String, publishOrg: Boolean) {
        if (title.isBlank()) {
            emitToast("ডেকের নাম লিখুন।")
            return
        }
        viewModelScope.launch {
            val count = allVocab.value.count { it.dayNumber == dayNumber || it.category.equals(category, true) }
            repository.createVocabDeck(
                title = title,
                category = category,
                dayNumber = dayNumber,
                description = description,
                entryCount = count,
                visibility = if (publishOrg && isAdmin) "org" else "private"
            ).onSuccess { emitToast("ভোকাব ডেক সংরক্ষিত হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun toggleVocabMastered(entry: VocabEntry) {
        val current = vocabProgress.value[entry.id]
        val newMastered = !(current?.mastered ?: false)
        val count = (current?.reviewCount ?: 0L) + 1L
        viewModelScope.launch {
            repository.upsertVocabProgress(
                entryId = entry.id,
                dayNumber = entry.dayNumber,
                mastered = newMastered,
                bookmarked = current?.bookmarked ?: false,
                reviewCount = count
            )
            if (newMastered) {
                val targetDay = entry.dayNumber.takeIf { it in 1..22 } ?: currentRoutineDay.value.coerceIn(1, 22)
                repository.incrementDailyProgress(targetDay, vocabDelta = 1L)
            }
        }
    }

    fun toggleVocabBookmarked(entry: VocabEntry) {
        val current = vocabProgress.value[entry.id]
        val newBm = !(current?.bookmarked ?: false)
        viewModelScope.launch {
            repository.upsertVocabProgress(
                entryId = entry.id,
                dayNumber = entry.dayNumber,
                mastered = current?.mastered ?: false,
                bookmarked = newBm,
                reviewCount = current?.reviewCount ?: 0L
            )
        }
    }

    // --- Question Bookmarks & Notes ---
    fun saveQuestionNote(questionId: String, bookmarked: Boolean, note: String) {
        viewModelScope.launch {
            repository.saveQuestionNote(questionId, bookmarked, note)
                .onSuccess { emitToast("নোট ও বুকমার্ক সংরক্ষিত।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- Spaced Repetition Weak Topic Review ---
    fun reviewWeakTopic(topic: WeakTopic, gotItRight: Boolean) {
        viewModelScope.launch {
            repository.advanceWeakTopicReview(topic, gotItRight)
                .onSuccess {
                    emitToast(if (gotItRight) "অগ্রগতি আপডেট হয়েছে!" else "আগামীকালের রিভিউ কিউতে রাখা হয়েছে।")
                }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    // --- Backup & Export ---
    fun buildExportBackupJson(): String =
        ImportParsers.exportQuestionsToJson(questions.value)

    // --- Practice & Exam Engine ---
    fun startSession(
        title: String,
        pool: List<Question>,
        mode: SessionMode,
        orderMode: OrderMode,
        dayNumber: Int,
        subject: String,
        durationMinutes: Int,
        positiveMark: Double = 1.0,
        negativeMark: Double = 0.25,
        customCount: Int? = null,
        requiresOmrGate: Boolean = false
    ): Boolean {
        if (pool.isEmpty()) {
            emitToast("এই সেকশনে এখনো কোনো প্রশ্ন নেই। প্রথমে প্রশ্নব্যাংক আপলোড বা প্রশ্ন যোগ করুন।")
            return false
        }
        val ordered = when (orderMode) {
            OrderMode.ORIGINAL -> pool.sortedWith(
                compareBy<Question> { it.sequenceIndex() }
                    .thenBy { it.createdAt?.seconds ?: 0L }
                    .thenBy { it.id }
            )
            OrderMode.SHUFFLE -> pool.shuffled()
            OrderMode.SERIAL -> pool.sortedWith(
                compareBy<Question> { it.sequenceIndex() }
                    .thenBy { it.createdAt?.seconds ?: 0L }
                    .thenBy { it.id }
            )
        }
        val selected = if (customCount != null && customCount > 0) ordered.take(customCount) else ordered
        val now = System.currentTimeMillis()
        val safeDur = durationMinutes.coerceIn(1, 300)
        val durationMs = safeDur * 60_000L
        val needGate = requiresOmrGate && mode == SessionMode.EXAM
        val sessionId = "sess_${UUID.randomUUID().toString().take(10)}"
        val state = LiveSessionState(
            sessionId = sessionId,
            title = title,
            mode = mode,
            orderMode = orderMode,
            dayNumber = dayNumber,
            subject = subject,
            questions = selected,
            startedAtMillis = now,
            deadlineMillis = now + durationMs,
            positiveMark = positiveMark,
            negativeMark = negativeMark,
            isCreatedInCloud = false,
            requiresOmrGate = needGate,
            isOmrVerified = !needGate,
            durationMinutes = safeDur
        )
        _liveSession.value = state
        if (!needGate) {
            persistSessionToCloud(state, isCreate = true)
        }
        return true
    }

    fun completeOmrVerification() {
        val s = _liveSession.value ?: return
        val now = System.currentTimeMillis()
        val durationMs = s.durationMinutes.coerceIn(1, 300) * 60_000L
        val updated = s.copy(
            isOmrVerified = true,
            startedAtMillis = now,
            deadlineMillis = now + durationMs
        )
        _liveSession.value = updated
        persistSessionToCloud(updated, isCreate = true)
    }

    fun resumeActiveSession(active: ActiveSession): Boolean {
        val lookup = questions.value.associateBy { it.id }
        val qIds = try {
            val arr = JSONArray(active.questionIdsJson)
            List(arr.length()) { arr.optString(it) }
        } catch (_: Exception) {
            emptyList()
        }
        val resolvedRaw = qIds.mapNotNull { lookup[it] }
        val isAiTopicFromMeta = active.setId.startsWith("ai_topic:")
        val isAiTopicFromLegacy = active.id.startsWith("ai_sess_") && SessionMode.fromRaw(active.mode) == SessionMode.PRACTICE
        val isAiTopic = isAiTopicFromMeta || isAiTopicFromLegacy
        val decodedTopic = when {
            isAiTopicFromMeta -> active.setId.removePrefix("ai_topic:").trim()
            isAiTopicFromLegacy && active.title.contains("•") -> active.title.substringAfter("•").trim()
            else -> ""
        }
        val resolved = if (resolvedRaw.isNotEmpty()) {
            resolvedRaw
        } else if (isAiTopic && decodedTopic.isNotBlank()) {
            questions.value.filter {
                it.topic.equals(decodedTopic, ignoreCase = true) ||
                    it.text.contains(decodedTopic, ignoreCase = true)
            }.take(20)
        } else {
            emptyList()
        }
        if (resolved.isEmpty()) {
            emitToast("সেশনের প্রশ্নগুলো পাওয়া যায়নি। সেশনটি বাতিল করা হচ্ছে।")
            viewModelScope.launch { repository.deleteActiveSession(active.id) }
            return false
        }
        val ansMap = mutableMapOf<Int, Int>()
        try {
            val obj = JSONObject(active.answersJson)
            obj.keys().forEach { k ->
                val idx = k.toIntOrNull()
                if (idx != null) ansMap[idx] = obj.optInt(k, 0)
            }
        } catch (_: Exception) {
        }
        val flagSet = mutableSetOf<Int>()
        try {
            val arr = JSONArray(active.flaggedJson)
            for (i in 0 until arr.length()) flagSet.add(arr.optInt(i))
        } catch (_: Exception) {
        }
        _aiError.value = null
        // Seed already-answered count so resuming doesn't double-credit previously flushed questions
        sessionFlushedAnswered[active.id] = ansMap.size
        _liveSession.value = LiveSessionState(
            sessionId = active.id,
            title = active.title,
            mode = SessionMode.fromRaw(active.mode),
            orderMode = OrderMode.fromRaw(active.orderMode),
            dayNumber = active.dayNumber.toInt(),
            subject = active.subject,
            questions = resolved,
            currentIndex = active.currentIndex.toInt().coerceIn(0, resolved.lastIndex),
            answers = ansMap,
            flagged = flagSet,
            positiveMark = active.positiveMark,
            negativeMark = active.negativeMark,
            startedAtMillis = active.startedAtMillis,
            deadlineMillis = active.deadlineMillis,
            isCreatedInCloud = true,
            topicLabel = decodedTopic,
            isAiTopicSession = isAiTopic && decodedTopic.isNotBlank()
        )
        return true
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val s = _liveSession.value ?: return
        if (s.isSubmitted) return
        // Lock answer on first tap in BOTH Exam mode (permanent OMR lock) and Practice mode (instant feedback)
        if (s.answers.containsKey(questionIndex)) return
        val newAnswers = s.answers.toMutableMap().apply { put(questionIndex, optionIndex) }
        val updated = s.copy(answers = newAnswers)
        _liveSession.value = updated
        persistSessionToCloud(updated, isCreate = false)

        // Auto-verify & sync progress in Practice mode as the student answers (first answer + every 5)
        if (updated.mode == SessionMode.PRACTICE) {
            val answeredNow = updated.answers.size
            val alreadyFlushed = sessionFlushedAnswered[updated.sessionId] ?: 0
            if ((updated.isAiTopicSession && answeredNow == 1) || (answeredNow - alreadyFlushed) >= 5) {
                viewModelScope.launch {
                    flushSessionDailyProgress(updated, markRoutineIfTopic = true)
                }
            }
        }
    }

    fun toggleFlagQuestion(questionIndex: Int) {
        val s = _liveSession.value ?: return
        val newFlags = s.flagged.toMutableSet().apply {
            if (!add(questionIndex)) remove(questionIndex)
        }
        val updated = s.copy(flagged = newFlags)
        _liveSession.value = updated
        persistSessionToCloud(updated, isCreate = false)
    }

    fun jumpToQuestion(index: Int) {
        val s = _liveSession.value ?: return
        if (index in s.questions.indices) {
            val updated = s.copy(currentIndex = index)
            _liveSession.value = updated
        }
    }

    fun submitLiveSession() {
        val s = _liveSession.value ?: return
        if (s.isSubmitted) return
        var correct = 0
        var wrong = 0
        var skipped = 0
        var enC = 0; var enT = 0
        var bnC = 0; var bnT = 0
        var gkC = 0; var gkT = 0
        val wrongQuestions = mutableListOf<Question>()

        s.questions.forEachIndexed { idx, q ->
            val sub = Subject.fromRaw(q.subject)
            when (sub) {
                Subject.ENGLISH -> enT++
                Subject.BANGLA -> bnT++
                Subject.GK -> gkT++
                Subject.MIXED -> Unit
            }
            val chosen = s.answers[idx]
            if (chosen == null) {
                skipped++
            } else if (chosen == q.safeCorrectIndex()) {
                correct++
                when (sub) {
                    Subject.ENGLISH -> enC++
                    Subject.BANGLA -> bnC++
                    Subject.GK -> gkC++
                    Subject.MIXED -> Unit
                }
            } else {
                wrong++
                wrongQuestions.add(q)
            }
        }
        val score = correct * s.positiveMark - wrong * s.negativeMark
        val maxScore = s.questions.size * s.positiveMark
        val elapsedSec = ((System.currentTimeMillis() - s.startedAtMillis) / 1000L).coerceAtLeast(1L)

        val summary = ExamResultSummary(
            title = s.title,
            mode = s.mode,
            totalQuestions = s.questions.size,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            score = score,
            maxScore = maxScore,
            elapsedSeconds = elapsedSec,
            englishCorrect = enC,
            englishTotal = enT,
            banglaCorrect = bnC,
            banglaTotal = bnT,
            gkCorrect = gkC,
            gkTotal = gkT,
            questionIds = s.questions.map { it.id },
            userAnswers = s.answers
        )
        _liveSession.value = s.copy(isSubmitted = true, resultSummary = summary)

        viewModelScope.launch {
            repository.deleteActiveSession(s.sessionId)
            repository.recordExamHistory(
                ExamHistory(
                    title = s.title,
                    mode = s.mode.name,
                    orderMode = s.orderMode.name,
                    subject = s.subject,
                    dayNumber = s.dayNumber.toLong(),
                    totalQuestions = s.questions.size.toLong(),
                    correctCount = correct.toLong(),
                    wrongCount = wrong.toLong(),
                    skippedCount = skipped.toLong(),
                    score = score,
                    maxScore = maxScore,
                    positiveMark = s.positiveMark,
                    negativeMark = s.negativeMark,
                    elapsedSeconds = elapsedSec,
                    englishCorrect = enC.toLong(),
                    englishTotal = enT.toLong(),
                    banglaCorrect = bnC.toLong(),
                    banglaTotal = bnT.toLong(),
                    gkCorrect = gkC.toLong(),
                    gkTotal = gkT.toLong()
                )
            )
            flushSessionDailyProgress(s, markRoutineIfTopic = true)
            wrongQuestions.take(60).forEach { wq ->
                repository.upsertWeakTopicFromMistake(wq)
            }
            if (s.mode == SessionMode.EXAM && !s.isVocabExam) {
                val prof = userProfile.value
                repository.submitModelTestAttempt(
                    testTitle = s.title,
                    displayName = prof?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                    targetUnit = prof?.targetUnit.orEmpty(),
                    photoUrl = prof?.photoUrl.orEmpty(),
                    score = score,
                    maxScore = maxScore,
                    correctCount = correct,
                    wrongCount = wrong,
                    skippedCount = skipped,
                    elapsedSeconds = elapsedSec
                )
            }
        }
    }

    private suspend fun flushSessionDailyProgress(s: LiveSessionState, markRoutineIfTopic: Boolean) {
        val totalAnswered = s.answers.keys.count { it in s.questions.indices }
        if (totalAnswered <= 0) return
        val alreadyFlushed = sessionFlushedAnswered[s.sessionId] ?: 0
        val answeredDelta = (totalAnswered - alreadyFlushed).coerceAtLeast(0).toLong()
        val isRoutineTopic = s.isAiTopicSession || s.topicLabel.isNotBlank()
        val routineDelta = if (markRoutineIfTopic && isRoutineTopic && sessionRoutineMarked.add(s.sessionId)) 1L else 0L
        if (answeredDelta <= 0L && routineDelta <= 0L) return

        val effectiveDay = if (s.dayNumber in 1..22) s.dayNumber else currentRoutineDay.value.coerceIn(1, 22)
        if (effectiveDay !in 1..22) return

        // Reserve flushed count before awaiting to prevent concurrent double-counting
        sessionFlushedAnswered[s.sessionId] = totalAnswered

        val titleLower = s.title.lowercase()
        val isQbTitle = titleLower.contains("প্রশ্নব্যাংক") ||
            titleLower.contains("প্রশ্ন ব্যাংক") ||
            titleLower.contains("qb") ||
            titleLower.contains("question bank")
        val isMtTitle = titleLower.contains("মডেল") ||
            titleLower.contains("mt") ||
            titleLower.contains("model")

        when {
            s.isVocabExam -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    vocabDelta = answeredDelta
                )
            }
            isRoutineTopic -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    qbDelta = if (s.mode == SessionMode.PRACTICE) answeredDelta else 0L,
                    mtDelta = if (s.mode == SessionMode.EXAM) answeredDelta else 0L,
                    routineDelta = routineDelta
                )
            }
            isQbTitle && isMtTitle -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    qbDelta = answeredDelta,
                    mtDelta = answeredDelta
                )
            }
            isMtTitle -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    mtDelta = answeredDelta
                )
            }
            isQbTitle -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    qbDelta = answeredDelta
                )
            }
            else -> {
                repository.incrementDailyProgress(
                    dayNumber = effectiveDay,
                    qbDelta = if (s.mode == SessionMode.PRACTICE) answeredDelta else 0L,
                    mtDelta = if (s.mode == SessionMode.EXAM) answeredDelta else 0L
                )
            }
        }
    }

    fun closeLiveSession() {
        val current = _liveSession.value
        aiSessionJob?.cancel()
        aiSessionJob = null
        _aiError.value = null
        _aiProgressText.value = null
        _isGeneratingAi.value = false
        if (current != null && !current.isSubmitted && current.mode == SessionMode.PRACTICE && current.answers.isNotEmpty()) {
            viewModelScope.launch {
                flushSessionDailyProgress(current, markRoutineIfTopic = true)
            }
        }
        _liveSession.value = null
    }

    fun discardActiveSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteActiveSession(sessionId)
            sessionFlushedAnswered.remove(sessionId)
            sessionRoutineMarked.remove(sessionId)
            if (_liveSession.value?.sessionId == sessionId) {
                _liveSession.value = null
            }
            emitToast("অসমাপ্ত সেশন মুছে ফেলা হয়েছে।")
        }
    }

    private fun persistSessionToCloud(state: LiveSessionState, isCreate: Boolean) {
        val qIdsJson = JSONArray(state.questions.map { it.id }).toString()
        val ansObj = JSONObject()
        state.answers.forEach { (k, v) -> ansObj.put(k.toString(), v) }
        val flagJson = JSONArray(state.flagged.toList()).toString()
        val encodedSetId = if (state.isAiTopicSession && state.topicLabel.isNotBlank()) {
            "ai_topic:${state.topicLabel.trim()}".take(128)
        } else {
            ""
        }
        val active = ActiveSession(
            title = state.title,
            mode = state.mode.name,
            orderMode = state.orderMode.name,
            dayNumber = state.dayNumber.toLong(),
            subject = state.subject,
            setId = encodedSetId,
            currentIndex = state.currentIndex.toLong(),
            totalQuestions = state.questions.size.toLong(),
            answeredCount = state.answers.size.toLong(),
            positiveMark = state.positiveMark,
            negativeMark = state.negativeMark,
            startedAtMillis = state.startedAtMillis,
            deadlineMillis = state.deadlineMillis,
            questionIdsJson = qIdsJson,
            answersJson = ansObj.toString(),
            flaggedJson = flagJson
        )
        viewModelScope.launch {
            val res = repository.saveActiveSession(state.sessionId, active, isCreate = isCreate || !state.isCreatedInCloud)
            if (res.isSuccess && !state.isCreatedInCloud) {
                _liveSession.value = _liveSession.value?.let { cur ->
                    if (cur.sessionId == state.sessionId) cur.copy(isCreatedInCloud = true) else cur
                }
            }
        }
    }

    // --- AI Unlimited Topic Question Generator & Live Append ---
    fun generateAndLaunchTopicSession(
        subject: Subject,
        topic: String,
        dayNumber: Int,
        mode: SessionMode,
        count: Int,
        durationMinutes: Int,
        positiveMark: Double = 1.0,
        negativeMark: Double = 0.25,
        saveToBank: Boolean = true,
        publishOrg: Boolean = false
    ) {
        val qbMtIds = vaultFiles.value.filter { it.isQbOrMtOnly() }.map { it.id }.toSet()
        val existingTopicQuestions = questions.value.filter {
            it.vaultFileId !in qbMtIds &&
                Subject.fromRaw(it.subject) == subject &&
                (it.topic.equals(topic, ignoreCase = true) ||
                    it.text.contains(topic, ignoreCase = true))
        }

        // For Unlimited Practice Mode: if saved topic questions already exist, launch INSTANTLY
        // and silently top up with new AI questions in the background so it NEVER feels stuck!
        if (mode == SessionMode.PRACTICE && existingTopicQuestions.isNotEmpty()) {
            aiSessionJob?.cancel()
            _aiError.value = null
            _lastError.value = null
            val initialPool = existingTopicQuestions.shuffled().take(count.coerceAtLeast(5).coerceAtMost(10))
            val now = System.currentTimeMillis()
            val durationMs = durationMinutes.coerceIn(1, 300) * 60_000L
            val sessionId = "ai_sess_${UUID.randomUUID().toString().take(10)}"
            val state = LiveSessionState(
                sessionId = sessionId,
                title = "${subject.labelBn} • $topic",
                mode = SessionMode.PRACTICE,
                orderMode = OrderMode.SHUFFLE,
                dayNumber = dayNumber,
                subject = subject.name,
                questions = initialPool,
                positiveMark = positiveMark,
                negativeMark = negativeMark,
                startedAtMillis = now,
                deadlineMillis = now + durationMs,
                topicLabel = topic,
                isAiTopicSession = true
            )
            _liveSession.value = state
            persistSessionToCloud(state, isCreate = true)
            generateMoreAiQuestionsForLiveSession(count = 5, silent = true)
            return
        }

        if (_isGeneratingAi.value) {
            emitToast("আগের AI প্রশ্ন তৈরি এখনো চলছে, একটু অপেক্ষা করুন...")
            return
        }
        aiSessionJob?.cancel()
        aiSessionJob = viewModelScope.launch {
            _isGeneratingAi.value = true
            _aiError.value = null
            _lastError.value = null
            _aiProgressText.value = "AI '$topic' এর ওপর $count টি প্রশ্ন তৈরি করছে..."
            emitToast("AI '$topic' এর ওপর $count টি প্রশ্ন তৈরি করছে...")

            try {
                val result = aiEngine.generateTopicMcqs(
                    subject = subject,
                    topic = topic,
                    dayNumber = dayNumber,
                    count = count,
                    excludeStems = existingTopicQuestions.map { it.text },
                    customExtraRules = appConfig.value.customTopicPromptExtra,
                    onProgress = { _, _, status ->
                        _aiProgressText.value = status
                    }
                )
                result.onSuccess { drafts ->
                    val vis = if (publishOrg && isAdmin) "org" else "private"
                    val builtQuestions = drafts.mapIndexed { i, d ->
                        Question(
                            id = "ai_${UUID.randomUUID().toString().take(10)}_$i",
                            text = d.text,
                            optionA = d.optionA,
                            optionB = d.optionB,
                            optionC = d.optionC,
                            optionD = d.optionD,
                            correctIndex = d.correctIndex.toLong(),
                            explanation = d.explanation,
                            subject = d.subject.name,
                            topic = d.topic,
                            dayNumber = d.dayNumber.toLong(),
                            source = d.source,
                            difficulty = d.difficulty.name,
                            tags = d.tags,
                            visibility = vis,
                            createdBy = currentUserId,
                            fingerprint = d.fingerprint()
                        )
                    }
                    if (saveToBank) {
                        val safeTopic = topic.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(18).ifBlank { "t${topic.hashCode()}" }
                        launch {
                            repository.bulkSaveQuestionsWithVault(
                                title = "AI • ${subject.labelBn}: $topic (দিন $dayNumber)",
                                fileName = "ai_topic_d${dayNumber}_${safeTopic}.json",
                                fileType = "JSON",
                                category = VaultCategory.TOPIC_TEST,
                                subject = subject,
                                dayNumber = dayNumber,
                                drafts = drafts,
                                errorCount = 0,
                                visibility = vis
                            )
                        }
                    }
                    val now = System.currentTimeMillis()
                    val durationMs = durationMinutes.coerceIn(1, 300) * 60_000L
                    val sessionId = "ai_sess_${UUID.randomUUID().toString().take(10)}"
                    val state = LiveSessionState(
                        sessionId = sessionId,
                        title = "${subject.labelBn} • $topic",
                        mode = mode,
                        orderMode = OrderMode.ORIGINAL,
                        dayNumber = dayNumber,
                        subject = subject.name,
                        questions = builtQuestions,
                        positiveMark = positiveMark,
                        negativeMark = negativeMark,
                        startedAtMillis = now,
                        deadlineMillis = now + durationMs,
                        topicLabel = topic,
                        isAiTopicSession = true
                    )
                    _liveSession.value = state
                    persistSessionToCloud(state, isCreate = true)
                    if (drafts.size < count) {
                        emitToast("${drafts.size}টি প্রশ্ন সফলভাবে তৈরি হয়েছে (বাকিগুলো স্ক্রল করলেই তৈরি হবে)।")
                    }
                }.onFailure { err ->
                    val friendly = aiEngine.formatAiErrorBn(err, isImage = false)
                    _aiError.value = friendly
                    _lastError.value = friendly
                    emitToast(friendly)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _aiProgressText.value = null
                _isGeneratingAi.value = false
            }
        }
    }

    fun generateMoreAiQuestionsForLiveSession(count: Int = 5, silent: Boolean = true) {
        val current = _liveSession.value ?: return
        if (_isGeneratingAi.value || !current.isAiTopicSession || current.topicLabel.isBlank()) return
        val targetSessionId = current.sessionId
        aiSessionJob = viewModelScope.launch {
            _isGeneratingAi.value = true
            _aiError.value = null
            if (!silent) {
                _lastError.value = null
                emitToast("AI আরও $count টি নতুন প্রশ্ন তৈরি করছে...")
            }
            _aiProgressText.value = "আরও $count টি নতুন প্রশ্ন তৈরি হচ্ছে..."
            try {
                val sub = Subject.fromRaw(current.subject)
                val result = aiEngine.generateTopicMcqs(
                    subject = sub,
                    topic = current.topicLabel,
                    dayNumber = current.dayNumber,
                    count = count,
                    excludeStems = current.questions.map { it.text },
                    customExtraRules = appConfig.value.customTopicPromptExtra,
                    onProgress = { gen, target, _ ->
                        _aiProgressText.value = "আরও প্রশ্ন তৈরি হচ্ছে: $gen / $target টি..."
                    }
                )
                result.onSuccess { drafts ->
                    val latest = _liveSession.value
                    if (latest == null || latest.sessionId != targetSessionId) return@onSuccess
                    val extras = drafts.mapIndexed { i, d ->
                        Question(
                            id = "ai_${UUID.randomUUID().toString().take(10)}_$i",
                            text = d.text,
                            optionA = d.optionA,
                            optionB = d.optionB,
                            optionC = d.optionC,
                            optionD = d.optionD,
                            correctIndex = d.correctIndex.toLong(),
                            explanation = d.explanation,
                            subject = d.subject.name,
                            topic = d.topic,
                            dayNumber = d.dayNumber.toLong(),
                            source = d.source,
                            difficulty = d.difficulty.name,
                            tags = d.tags,
                            visibility = "private",
                            createdBy = currentUserId,
                            fingerprint = d.fingerprint()
                        )
                    }
                    val updated = latest.copy(
                        questions = latest.questions + extras,
                        deadlineMillis = latest.deadlineMillis + (extras.size * 60_000L)
                    )
                    _liveSession.value = updated
                    persistSessionToCloud(updated, isCreate = false)
                    if (!silent) {
                        emitToast("আরও ${extras.size}টি নতুন প্রশ্ন যুক্ত হয়েছে!")
                    }
                }.onFailure { err ->
                    val latest = _liveSession.value
                    if (latest == null || latest.sessionId != targetSessionId) return@onFailure
                    val friendly = aiEngine.formatAiErrorBn(err, isImage = false)
                    _aiError.value = friendly
                    if (!silent) {
                        _lastError.value = friendly
                        emitToast(friendly)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _aiProgressText.value = null
                _isGeneratingAi.value = false
            }
        }
    }

    fun adminBulkGenerateTopicQuestions(
        subject: Subject,
        topic: String,
        dayNumber: Int,
        count: Int,
        publishOrg: Boolean
    ) {
        if (!isAdmin) {
            emitToast("শুধুমাত্র অ্যাডমিনরা বাল্ক AI প্রশ্ন যোগ করতে পারেন।")
            return
        }
        if (_isGeneratingAi.value) return
        viewModelScope.launch {
            _isGeneratingAi.value = true
            _aiError.value = null
            _lastError.value = null
            _aiProgressText.value = "AI '$topic' এর জন্য $count টি প্রশ্ন তৈরি করছে..."
            emitToast("AI '$topic' এর জন্য $count টি প্রশ্ন তৈরি করছে...")
            val existingStems = questions.value
                .filter { it.topic.equals(topic, true) || it.dayNumber.toInt() == dayNumber }
                .map { it.text }
            val result = aiEngine.generateTopicMcqs(
                subject = subject,
                topic = topic,
                dayNumber = dayNumber,
                count = count,
                excludeStems = existingStems,
                customExtraRules = appConfig.value.customTopicPromptExtra,
                onProgress = { _, _, status ->
                    _aiProgressText.value = status
                }
            )
            result.onSuccess { drafts ->
                val vis = if (publishOrg) "org" else "private"
                val safeTopic = topic.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(18).ifBlank { "t${topic.hashCode()}" }
                repository.bulkSaveQuestionsWithVault(
                    title = "AI প্রশ্নব্যাংক • ${subject.labelBn}: $topic",
                    fileName = "admin_ai_d${dayNumber}_${safeTopic}.json",
                    fileType = "JSON",
                    category = VaultCategory.TOPIC_TEST,
                    subject = subject,
                    dayNumber = dayNumber,
                    drafts = drafts,
                    errorCount = 0,
                    visibility = vis
                ).onSuccess { saved ->
                    emitToast("$saved টি AI প্রশ্ন সফলভাবে প্রশ্নব্যাংকে যুক্ত হয়েছে!")
                }.onFailure { err ->
                    val friendly = err.toFriendlyBnMessage()
                    _lastError.value = friendly
                    emitToast(friendly)
                }
            }.onFailure { err ->
                val friendly = aiEngine.formatAiErrorBn(err, isImage = false)
                _aiError.value = friendly
                _lastError.value = friendly
                emitToast(friendly)
            }
            _aiProgressText.value = null
            _isGeneratingAi.value = false
        }
    }

    // --- Vocabulary AI Visual Memory Images (Practice Mode Only) ---
    fun checkCachedVocabImage(entryId: String) {
        if (_vocabImages.value[entryId] is AiImageState.Success) return
        viewModelScope.launch {
            val cached = aiEngine.getCachedVocabImage(entryId)
            if (cached != null) {
                _vocabImages.value = _vocabImages.value + (entryId to AiImageState.Success(cached))
            }
        }
    }

    fun generateVocabImage(entry: VocabEntry) {
        if (_vocabImages.value[entry.id] is AiImageState.Loading) return
        viewModelScope.launch {
            _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Loading)
            aiEngine.generateVocabVisual(entry)
                .onSuccess { bmp ->
                    _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Success(bmp))
                }
                .onFailure { err ->
                    val friendly = aiEngine.formatAiErrorBn(err, isImage = true)
                    _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Error(friendly))
                }
        }
    }

    fun generateDayVocabImagesBatch(entries: List<VocabEntry>, skipWords: Set<String> = emptySet()) {
        val targets = entries.filter { entry ->
            val norm = entry.word.trim().lowercase()
            skipWords.none { prefix -> norm.startsWith(prefix) } &&
                _vocabImages.value[entry.id] !is AiImageState.Success
        }
        if (targets.isEmpty()) {
            emitToast("এই দিনের সব শব্দের ছবি ইতোমধ্যেই তৈরি আছে!")
            return
        }
        vocabBatchJob?.cancel()
        vocabBatchJob = viewModelScope.launch {
            var completed = 0
            _vocabBatchProgress.value = VocabBatchProgress(
                isRunning = true,
                done = 0,
                total = targets.size,
                currentWord = targets.first().word
            )
            for (entry in targets) {
                val cached = aiEngine.getCachedVocabImage(entry.id)
                if (cached != null) {
                    _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Success(cached))
                    completed++
                    _vocabBatchProgress.value = _vocabBatchProgress.value.copy(done = completed)
                    continue
                }
                _vocabBatchProgress.value = _vocabBatchProgress.value.copy(
                    done = completed,
                    currentWord = entry.word
                )
                _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Loading)
                val result = aiEngine.generateVocabVisual(entry)
                val ok = result.getOrNull()
                if (ok != null) {
                    _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Success(ok))
                    completed++
                    _vocabBatchProgress.value = _vocabBatchProgress.value.copy(done = completed)
                    if (completed < targets.size) {
                        kotlinx.coroutines.delay(2_500L)
                    }
                } else {
                    val err = result.exceptionOrNull()
                    if (err is CancellationException) throw err
                    val friendly = err?.let { aiEngine.formatAiErrorBn(it, isImage = true) }
                        ?: "AI ছবি তৈরি করতে পারেনি।"
                    _vocabImages.value = _vocabImages.value + (entry.id to AiImageState.Error(friendly))
                    val raw = err?.localizedMessage.orEmpty().lowercase()
                    val stopForQuotaOrBilling = raw.contains("429") ||
                        raw.contains("quota") ||
                        raw.contains("resource_exhausted") ||
                        raw.contains("limit: 0") ||
                        raw.contains("limit=0") ||
                        raw.contains("billing") ||
                        raw.contains("blaze") ||
                        raw.contains("403")
                    if (stopForQuotaOrBilling) {
                        emitToast("ব্যাচ ছবি তৈরি থামানো হয়েছে: $friendly")
                        break
                    }
                    completed++
                    _vocabBatchProgress.value = _vocabBatchProgress.value.copy(done = completed)
                }
            }
            _vocabBatchProgress.value = VocabBatchProgress()
            if (completed > 0) {
                emitToast("$completed টি শব্দের ভিজ্যুয়াল ছবি তৈরি/লোড সম্পন্ন হয়েছে!")
            }
        }
    }

    fun cancelBatchVocabImages() {
        vocabBatchJob?.cancel()
        vocabBatchJob = null
        _vocabBatchProgress.value = VocabBatchProgress()
        emitToast("ছবি তৈরি স্থগিত করা হয়েছে।")
    }

    // --- Vocabulary Exam Mode (Strictly NO Images!) ---
    fun launchVocabExamSession(
        title: String,
        pool: List<VocabEntry>,
        dayNumber: Int,
        count: Int,
        durationMinutes: Int,
        positiveMark: Double = 1.0,
        negativeMark: Double = 0.25
    ): Boolean {
        val allPool = allVocab.value
        if (pool.size < 4 && allPool.size < 4) {
            emitToast("ভোকাব পরীক্ষার জন্য কমপক্ষে ৪টি শব্দ প্রয়োজন।")
            return false
        }
        val distractorsSource = if (allPool.size >= 8) allPool else pool
        val picked = pool.shuffled().take(count.coerceAtLeast(1).coerceAtMost(pool.size))
        val mcqs = picked.mapIndexed { idx, entry ->
            val distractors = distractorsSource
                .filter { it.id != entry.id && it.meaning != entry.meaning }
                .shuffled()
                .map { it.meaning }
                .distinct()
                .take(3)
            val options = (distractors + entry.meaning).shuffled()
            Question(
                id = "vocab_q_${entry.id}_$idx",
                text = "'${entry.word}' — শব্দ/ফ্রেজটির সঠিক বাংলা অর্থ কোনটি?",
                optionA = options.getOrElse(0) { "-" },
                optionB = options.getOrElse(1) { "-" },
                optionC = options.getOrElse(2) { "-" },
                optionD = options.getOrElse(3) { "-" },
                correctIndex = options.indexOf(entry.meaning).coerceAtLeast(0).toLong(),
                explanation = buildString {
                    append("${entry.word} = ${entry.meaning}")
                    if (entry.errata.isNotBlank()) append("\nসংশোধনী: ${entry.errata}")
                },
                subject = Subject.ENGLISH.name,
                topic = "Vocabulary Day $dayNumber (${entry.category})",
                dayNumber = dayNumber.toLong().coerceIn(0L, 22L),
                source = "Vocabulary Plan • #${entry.serial}",
                visibility = "private",
                createdBy = currentUserId,
                fingerprint = "vocab_${entry.id}"
            )
        }
        val now = System.currentTimeMillis()
        val state = LiveSessionState(
            sessionId = "vex_${UUID.randomUUID().toString().take(10)}",
            title = title,
            mode = SessionMode.EXAM,
            orderMode = OrderMode.SHUFFLE,
            dayNumber = dayNumber.coerceIn(0, 22),
            subject = Subject.ENGLISH.name,
            questions = mcqs,
            positiveMark = positiveMark,
            negativeMark = negativeMark,
            startedAtMillis = now,
            deadlineMillis = now + durationMinutes.coerceIn(1, 180) * 60_000L,
            isVocabExam = true
        )
        _liveSession.value = state
        return true
    }

    // --- Fixed-Pool Question Bank & Model Test Remix (EXAM ONLY, unchanged questions) ---
    fun launchFixedPoolRemixExam(
        title: String,
        fixedQuestions: List<Question>,
        durationMinutes: Int,
        positiveMark: Double = 1.0,
        negativeMark: Double = 0.25,
        shuffle: Boolean = true,
        autoSortBySubject: Boolean = false,
        requiresOmrGate: Boolean = true
    ): Boolean {
        if (fixedQuestions.isEmpty()) {
            emitToast("কমপক্ষে ১টি প্রশ্ন নির্বাচন করুন।")
            return false
        }
        val orderMap = mapOf("ENGLISH" to 0, "BANGLA" to 1, "GK" to 2, "MIXED" to 3)
        val seqSorted = fixedQuestions.sortedWith(
            compareBy<Question> { it.sequenceIndex() }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.id }
        )
        val finalList = when {
            autoSortBySubject && shuffle -> seqSorted.shuffled().sortedBy { orderMap[it.subject] ?: 4 }
            autoSortBySubject -> seqSorted.sortedBy { orderMap[it.subject] ?: 4 }
            shuffle -> seqSorted.shuffled()
            else -> seqSorted
        }
        val now = System.currentTimeMillis()
        val safeDur = durationMinutes.coerceIn(1, 300)
        val state = LiveSessionState(
            sessionId = "remix_${UUID.randomUUID().toString().take(10)}",
            title = title.ifBlank { "মিক্সড প্রশ্নব্যাংক ও মডেল টেস্ট পরীক্ষা" },
            mode = SessionMode.EXAM,
            orderMode = if (shuffle) OrderMode.SHUFFLE else OrderMode.ORIGINAL,
            dayNumber = 0,
            subject = Subject.MIXED.name,
            questions = finalList,
            positiveMark = positiveMark,
            negativeMark = negativeMark,
            startedAtMillis = now,
            deadlineMillis = now + safeDur * 60_000L,
            requiresOmrGate = requiresOmrGate,
            isOmrVerified = !requiresOmrGate,
            durationMinutes = safeDur
        )
        _liveSession.value = state
        if (!requiresOmrGate) {
            persistSessionToCloud(state, isCreate = true)
        }
        return true
    }

    // --- Merit List Controls ---
    fun openMeritList(testTitle: String) {
        _activeMeritTestTitle.value = testTitle
        _activeMeritTestKey.value = normalizeMeritTestKey(testTitle)
    }

    fun closeMeritList() {
        _activeMeritTestKey.value = null
    }

    // --- 1v1 Live Quiz Battle Controls ---
    fun createQuizBattle(
        friendUid: String,
        friendName: String,
        title: String,
        subject: String,
        questionIdsJson: String
    ) {
        viewModelScope.launch {
            val myName = userProfile.value?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী"
            val result = repository.createQuizBattle(
                guestUid = friendUid,
                hostName = myName,
                guestName = friendName,
                title = title,
                subject = subject,
                questionIdsJson = questionIdsJson
            )
            result.onSuccess {
                emitToast("$friendName-কে ১v১ ব্যাটল চ্যালেঞ্জ পাঠানো হয়েছে!")
            }.onFailure { err ->
                emitToast(err.toFriendlyBnMessage())
            }
        }
    }

    fun acceptQuizBattle(battle: QuizBattle) {
        viewModelScope.launch {
            repository.acceptQuizBattle(battle.id)
        }
    }

    fun updateQuizBattleProgress(
        battle: QuizBattle,
        isHost: Boolean,
        score: Int,
        answered: Int,
        finished: Boolean,
        elapsedSec: Long
    ) {
        viewModelScope.launch {
            repository.updateQuizBattleProgress(battle, isHost, score, answered, finished, elapsedSec)
        }
    }

    fun deleteQuizBattle(battleId: String) {
        viewModelScope.launch {
            repository.deleteQuizBattle(battleId)
        }
    }

    // --- AI Smart Explanation & Study Coach ---
    fun requestAiExplanation(question: Question) {
        _explainTarget.value = question
        _explainLoading.value = true
        _explainText.value = null
        _explainError.value = null
        viewModelScope.launch {
            val result = aiEngine.explainMcqSmartBn(question)
            result.onSuccess { text ->
                _explainText.value = text
            }.onFailure { err ->
                _explainError.value = aiEngine.formatAiErrorBn(err)
            }
            _explainLoading.value = false
        }
    }

    fun dismissAiExplanation() {
        _explainTarget.value = null
    }

    fun openAiStudyCoach(autoGenerate: Boolean = true) {
        _showCoachDialog.value = true
        if (autoGenerate && _coachText.value.isNullOrBlank() && !_coachLoading.value) {
            refreshAiStudyCoach()
        }
    }

    fun refreshAiStudyCoach() {
        _coachLoading.value = true
        _coachError.value = null
        viewModelScope.launch {
            val history = examHistory.value
            val enC = history.sumOf { it.englishCorrect }
            val enT = history.sumOf { it.englishTotal }
            val bnC = history.sumOf { it.banglaCorrect }
            val bnT = history.sumOf { it.banglaTotal }
            val gkC = history.sumOf { it.gkCorrect }
            val gkT = history.sumOf { it.gkTotal }
            val avgPct = if (history.isEmpty()) 0 else history.take(10).map {
                if (it.maxScore > 0) (it.score / it.maxScore * 100.0) else 0.0
            }.average().toInt().coerceIn(0, 100)
            val weakCount = weakTopics.value.count { !it.mastered }

            fun fmt(c: Long, t: Long) = if (t <= 0) "এখনো তথ্য নেই" else "$c/$t (${(c * 100 / t)}%)"

            val result = aiEngine.generateStudyCoachAdvice(
                currentDay = currentRoutineDay.value,
                streakDays = dayStreakSummary.value.consecutiveDays,
                englishSummary = fmt(enC, enT),
                banglaSummary = fmt(bnC, bnT),
                gkSummary = fmt(gkC, gkT),
                weakCount = weakCount,
                recentAveragePct = avgPct
            )
            result.onSuccess { text ->
                _coachText.value = text
            }.onFailure { err ->
                _coachError.value = aiEngine.formatAiErrorBn(err)
            }
            _coachLoading.value = false
        }
    }

    fun dismissAiStudyCoach() {
        _showCoachDialog.value = false
    }

    // --- Written Practice AI Evaluation ---
    fun evaluateWrittenAnswer(taskType: String, prompt: String, answer: String) {
        if (answer.isBlank()) return
        _writtenLoading.value = true
        _writtenError.value = null
        viewModelScope.launch {
            aiEngine.evaluateWrittenAnswerBn(taskType, prompt, answer)
                .onSuccess { _writtenResult.value = it }
                .onFailure { _writtenError.value = aiEngine.formatAiErrorBn(it) }
            _writtenLoading.value = false
        }
    }

    fun clearWrittenEvaluation() {
        _writtenResult.value = null
        _writtenError.value = null
    }

    // --- Daily Current Affairs AI Refresh ---
    fun refreshCurrentAffairsWithAi() {
        if (_affairsLoading.value) return
        _affairsLoading.value = true
        _affairsError.value = null
        viewModelScope.launch {
            aiEngine.generateDailyCurrentAffairsBn()
                .onSuccess { generated ->
                    _currentAffairs.value = generated.mapIndexed { i, g ->
                        CurrentAffairCard(
                            id = "ai_ca_${System.currentTimeMillis()}_$i",
                            subject = g.subject,
                            title = g.title,
                            fact = g.fact,
                            question = g.question,
                            options = g.options,
                            correctIndex = g.correctIndex,
                            explanation = g.explanation
                        )
                    }
                    emitToast("আজকের নতুন কারেন্ট অ্যাফেয়ার্স আপডেট হয়েছে!")
                }
                .onFailure { err ->
                    _affairsError.value = aiEngine.formatAiErrorBn(err)
                }
            _affairsLoading.value = false
        }
    }

    // --- Weekly Grand Model Test ---
    fun launchWeeklyGrandModelTest() {
        val allQ = questions.value
        if (allQ.isEmpty()) {
            emitToast("গ্র্যান্ড মডেল টেস্টের জন্য প্রশ্নব্যাংকে কমপক্ষে ১টি প্রশ্ন প্রয়োজন।")
            return
        }
        val preset = AdmissionPresets.byCode(appConfig.value.examPresetCode)
        val pool = allQ.shuffled().take(preset.defaultMcqCount.coerceAtMost(allQ.size))
        startSession(
            title = "সাপ্তাহিক গ্র্যান্ড মডেল টেস্ট (${preset.code})",
            pool = pool,
            mode = SessionMode.EXAM,
            orderMode = OrderMode.SHUFFLE,
            dayNumber = currentRoutineDay.value,
            subject = Subject.MIXED.name,
            durationMinutes = appConfig.value.examDurationMinutes(pool.size, preset.positiveMark),
            positiveMark = preset.positiveMark,
            negativeMark = preset.negativeMark,
            requiresOmrGate = appConfig.value.enableOmrGate
        )
    }

    // --- Study Group / Clan ---
    fun createStudyGroup(name: String, weeklyGoalHours: Int) {
        viewModelScope.launch {
            val myName = userProfile.value?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী"
            val myFocus = appConfig.value.focusMinutesToday
            val myMcq = (userProfile.value?.totalMcqSolved ?: 0L).toInt()
            repository.createStudyGroup(name, weeklyGoalHours, myName, myFocus, myMcq)
                .onSuccess { g -> emitToast("'${g.name}' গ্রুপ তৈরি হয়েছে! কোড: ${g.joinCode}") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun joinStudyGroup(joinCode: String) {
        viewModelScope.launch {
            val myName = userProfile.value?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী"
            val myFocus = appConfig.value.focusMinutesToday
            val myMcq = (userProfile.value?.totalMcqSolved ?: 0L).toInt()
            repository.joinStudyGroupByCode(joinCode, myName, myFocus, myMcq)
                .onSuccess { msg -> emitToast(msg) }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun syncMyGroupStats(group: StudyGroup) {
        viewModelScope.launch {
            val myName = userProfile.value?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী"
            val myFocus = appConfig.value.focusMinutesToday
            val myMcq = (userProfile.value?.totalMcqSolved ?: 0L).toInt()
            repository.syncMyGroupStats(group, myName, myFocus, myMcq)
                .onSuccess { emitToast("আপনার স্কোর ও পড়ার ঘণ্টা আপডেট হয়েছে!") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    fun deleteStudyGroup(groupId: String) {
        viewModelScope.launch {
            repository.deleteStudyGroup(groupId)
                .onSuccess { emitToast("স্টাডি গ্রুপ মুছে ফেলা হয়েছে।") }
                .onFailure { emitToast(it.toFriendlyBnMessage()) }
        }
    }

    companion object {
        private const val TAG = "RahatVM"
    }
}
