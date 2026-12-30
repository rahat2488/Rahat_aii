package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActiveSession
import com.example.data.model.AdminRecord
import com.example.data.model.AppConstants
import com.example.data.model.ChatMessage
import com.example.data.model.CustomSet
import com.example.data.model.DailyProgress
import com.example.data.model.Difficulty
import com.example.data.model.ExamHistory
import com.example.data.model.Friendship
import com.example.data.model.ModelTestAttempt
import com.example.data.model.OrderMode
import com.example.data.model.PublicProfile
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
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
import com.example.data.model.VocabDeck
import com.example.data.model.VocabProgress
import com.example.data.model.WeakTopic
import com.example.data.model.normalizeMeritTestKey
import com.example.data.model.deterministicFriendshipId
import com.example.data.model.makeQuestionFingerprint
import com.example.data.parser.ParsedQuestionDraft
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RahatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("অনুগ্রহ করে প্রথমে Google দিয়ে সাইন ইন করুন।")

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Role Resolution ---
    suspend fun resolveCurrentUserRole(): UserRole {
        val user = auth.currentUser ?: return UserRole.MEMBER
        if (user.uid in AppConstants.SUPER_ADMIN_UIDS) return UserRole.SUPER_ADMIN
        if (user.email.equals(AppConstants.SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return UserRole.SUPER_ADMIN
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            if (doc.exists()) {
                when (doc.getString("role")) {
                    UserRole.SUPER_ADMIN.key -> UserRole.SUPER_ADMIN
                    UserRole.ADMIN.key -> UserRole.ADMIN
                    else -> UserRole.MEMBER
                }
            } else {
                UserRole.MEMBER
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            UserRole.MEMBER
        }
    }

    // --- User Profile ---
    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val today = todayDateKey()
            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to (user.displayName?.ifBlank { "Rahat Learner" } ?: "Rahat Learner"),
                    "email" to user.email.orEmpty(),
                    "photoUrl" to (user.photoUrl?.toString().orEmpty()),
                    "streakDays" to 0L,
                    "lastActiveDate" to today,
                    "themeMode" to ThemeMode.LIGHT.name,
                    "totalMcqSolved" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val prevDate = snap.getString("lastActiveDate").orEmpty()
                if (prevDate != today) {
                    docRef.update(
                        mapOf(
                            "lastActiveDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            // Ensure non-PII public profile exists for friend search & chat
            val pubRef = db.collection("publicProfiles").document(uid)
            val pubSnap = pubRef.get().await()
            val latestSnap = docRef.get().await()
            if (!pubSnap.exists()) {
                pubRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to (latestSnap.getString("displayName")?.ifBlank { "রাহাত শিক্ষার্থী" } ?: "রাহাত শিক্ষার্থী"),
                        "bio" to latestSnap.getString("bio").orEmpty().take(240),
                        "targetUnit" to latestSnap.getString("targetUnit").orEmpty().take(80),
                        "batch" to latestSnap.getString("batch").orEmpty().take(40),
                        "photoUrl" to latestSnap.getString("photoUrl").orEmpty().take(500),
                        "photoData" to latestSnap.getString("photoData").orEmpty().take(140000),
                        "streakDays" to (latestSnap.getLong("streakDays") ?: 0L).coerceAtLeast(0L),
                        "completedRoutineDays" to 0L,
                        "totalMcqSolved" to (latestSnap.getLong("totalMcqSolved") ?: 0L).coerceAtLeast(0L),
                        "isPublic" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun isYesterday(prev: String, today: String): Boolean = try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val p = fmt.parse(prev)?.time ?: return false
        val t = fmt.parse(today)?.time ?: return false
        val diffDays = (t - p) / 86_400_000L
        diffDays == 1L
    } catch (_: Exception) {
        false
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, path, OperationType.GET)
        )
    }

    suspend fun syncThemePreference(theme: ThemeMode): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "themeMode" to theme.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRegistrationDetails(
        fullName: String,
        phone: String,
        hscRoll: String,
        hscReg: String,
        bio: String? = null,
        targetUnit: String? = null,
        batch: String? = null,
        photoData: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val pubUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (fullName.isNotBlank()) {
                val v = fullName.trim().take(120)
                updates["displayName"] = v
                pubUpdates["displayName"] = v
            }
            if (phone.isNotBlank()) updates["phone"] = phone.trim().take(30)
            if (hscRoll.isNotBlank()) updates["hscRoll"] = hscRoll.trim().take(30)
            if (hscReg.isNotBlank()) updates["hscReg"] = hscReg.trim().take(40)
            if (bio != null) {
                val v = bio.trim().take(240)
                updates["bio"] = v
                pubUpdates["bio"] = v
            }
            if (targetUnit != null) {
                val v = targetUnit.trim().take(80)
                updates["targetUnit"] = v
                pubUpdates["targetUnit"] = v
            }
            if (batch != null) {
                val v = batch.trim().take(40)
                updates["batch"] = v
                pubUpdates["batch"] = v
            }
            if (photoData != null) {
                val v = photoData.take(139_000)
                updates["photoData"] = v
                pubUpdates["photoData"] = v
            }
            db.collection("users").document(uid).update(updates).await()
            // Keep non-PII public profile synced
            if (pubUpdates.size > 1) {
                runCatching {
                    val pubRef = db.collection("publicProfiles").document(uid)
                    if (pubRef.get().await().exists()) {
                        pubRef.update(pubUpdates).await()
                    } else {
                        val userSnap = db.collection("users").document(uid).get().await()
                        pubRef.set(
                            mapOf(
                                "uid" to uid,
                                "displayName" to (userSnap.getString("displayName")?.ifBlank { "রাহাত শিক্ষার্থী" } ?: "রাহাত শিক্ষার্থী"),
                                "bio" to userSnap.getString("bio").orEmpty().take(240),
                                "targetUnit" to userSnap.getString("targetUnit").orEmpty().take(80),
                                "batch" to userSnap.getString("batch").orEmpty().take(40),
                                "photoUrl" to userSnap.getString("photoUrl").orEmpty().take(500),
                                "photoData" to userSnap.getString("photoData").orEmpty().take(139_000),
                                "streakDays" to (userSnap.getLong("streakDays") ?: 0L).coerceAtLeast(0L),
                                "completedRoutineDays" to 0L,
                                "totalMcqSolved" to (userSnap.getLong("totalMcqSolved") ?: 0L).coerceAtLeast(0L),
                                "isPublic" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStreakStats(
        streakDays: Long,
        completedRoutineDays: Long,
        totalMcqSolved: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val safeStreak = streakDays.coerceIn(0L, 10_000L)
            val safeCompleted = completedRoutineDays.coerceIn(0L, 22L)
            val safeSolved = totalMcqSolved.coerceIn(0L, 10_000_000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "streakDays" to safeStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val pubRef = db.collection("publicProfiles").document(uid)
            if (pubRef.get().await().exists()) {
                pubRef.update(
                    mapOf(
                        "streakDays" to safeStreak,
                        "completedRoutineDays" to safeCompleted,
                        "totalMcqSolved" to safeSolved,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid+publicProfiles/$uid")
            Result.failure(e)
        }
    }

    // --- Public Profiles (Friends Search, Leaderboard & Chat Avatars) ---
    fun observePublicProfiles(userId: String): Flow<List<PublicProfile>> = flow {
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .whereEqualTo("isPublic", true)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<PublicProfile> { it.streakDays }
                                .thenByDescending { it.totalMcqSolved }
                                .thenBy { it.displayName.lowercase() }
                        )
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    // --- Friendships & Real-Time Chat ---
    fun observeFriendships(userId: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("userIds", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun sendFriendRequest(targetUid: String): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanTarget = targetUid.trim()
            if (cleanTarget.isBlank() || cleanTarget == uid) {
                return Result.failure(IllegalArgumentException("সঠিক বন্ধু নির্বাচন করুন।"))
            }
            val fid = deterministicFriendshipId(uid, cleanTarget)
            val ref = db.collection("friendships").document(fid)
            val snap = ref.get().await()
            if (snap.exists()) {
                return Result.success(fid)
            }
            val pair = listOf(uid, cleanTarget).sorted()
            ref.set(
                mapOf(
                    "userIds" to pair,
                    "requesterId" to uid,
                    "recipientId" to cleanTarget,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(fid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendships")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(friendship: Friendship): Result<Unit> {
        val path = "friendships/${friendship.id}"
        return try {
            requireUserId()
            db.collection("friendships").document(friendship.id).update(
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(friendshipId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val path = "friendships/$friendshipId/messages"
        emitAll(
            db.collection("friendships").document(friendshipId)
                .collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun sendChatMessage(friendship: Friendship, rawText: String): Result<Unit> {
        val text = rawText.trim()
        if (text.isBlank()) return Result.success(Unit)
        val path = "friendships/${friendship.id}/messages"
        return try {
            val uid = requireUserId()
            val members = friendship.userIds.sorted()
            val clippedText = text.take(1500)
            val msgRef = db.collection("friendships")
                .document(friendship.id)
                .collection("messages")
                .document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "memberUids" to members,
                    "senderId" to uid,
                    "text" to clippedText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("friendships").document(friendship.id),
                mapOf(
                    "lastMessageText" to clippedText.take(200),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(friendshipId: String, messageId: String): Result<Unit> {
        val path = "friendships/$friendshipId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("friendships")
                .document(friendshipId)
                .collection("messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .logFirestoreErrors(adminUid, path, OperationType.LIST)
        )
    }

    // --- Admin Records (super_admin only) ---
    fun observeAdmins(userId: String): Flow<List<AdminRecord>> = flow {
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap -> snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, "admins", OperationType.LIST)
        )
    }

    suspend fun grantAdminRole(targetUid: String, role: UserRole, note: String): Result<Unit> {
        val uid = requireUserId()
        val cleanTarget = targetUid.trim()
        if (cleanTarget.isBlank() || !cleanTarget.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("বৈধ Firebase UID লিখুন।"))
        }
        val path = "admins/$cleanTarget"
        return try {
            db.collection("admins").document(cleanTarget).set(
                mapOf(
                    "targetUid" to cleanTarget,
                    "role" to role.key,
                    "grantedBy" to uid,
                    "note" to note.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdminRole(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Questions (org + user's private merged cleanly, respecting security rules) ---
    fun observeQuestions(userId: String): Flow<List<Question>> {
        val orgFlow = db.collection("questions")
            .whereEqualTo("visibility", "org")
            .snapshots()
            .map { it.toObjects(Question::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "questions", OperationType.LIST)
        val privateFlow = db.collection("questions")
            .whereEqualTo("createdBy", userId)
            .snapshots()
            .map { it.toObjects(Question::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "questions", OperationType.LIST)
        return combine(orgFlow, privateFlow) { orgList, privList ->
            (orgList + privList)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<Question> { it.createdAt?.seconds ?: 0L }
                        .thenBy { it.sequenceIndex() }
                        .thenBy { it.id }
                )
        }
    }

    suspend fun createOrUpdateQuestion(
        existingId: String?,
        draft: ParsedQuestionDraft,
        visibility: String,
        vaultFileId: String = ""
    ): Result<String> {
        val path = if (existingId.isNullOrBlank()) "questions" else "questions/$existingId"
        return try {
            val uid = requireUserId()
            require(draft.text.isNotBlank()) { "প্রশ্নের লেখা খালি রাখা যাবে না।" }
            require(draft.optionA.isNotBlank() && draft.optionB.isNotBlank() && draft.optionC.isNotBlank() && draft.optionD.isNotBlank()) {
                "৪টি অপশনই পূরণ করুন।"
            }
            val safeVis = if (visibility == "org") "org" else "private"
            if (existingId.isNullOrBlank()) {
                val encoded = QuestionMarkup.encodeQuestionFields(
                    stem = draft.text,
                    passage = draft.passage,
                    passageTitle = draft.passageTitle,
                    explanation = draft.explanation,
                    baseTags = draft.tags,
                    seqIndex = null,
                    section = draft.section,
                    sectionNumber = draft.sectionNumber,
                    passageGroup = draft.passageGroup,
                    passagePosition = draft.passagePosition,
                    electiveGroup = draft.electiveGroup
                )
                val docRef = db.collection("questions").document()
                val payload = mapOf(
                    "text" to encoded.text,
                    "optionA" to QuestionMarkup.normalizeInlineMarkup(draft.optionA).take(500),
                    "optionB" to QuestionMarkup.normalizeInlineMarkup(draft.optionB).take(500),
                    "optionC" to QuestionMarkup.normalizeInlineMarkup(draft.optionC).take(500),
                    "optionD" to QuestionMarkup.normalizeInlineMarkup(draft.optionD).take(500),
                    "correctIndex" to draft.correctIndex.coerceIn(0, 3).toLong(),
                    "explanation" to encoded.explanation,
                    "subject" to draft.subject.name,
                    "topic" to draft.topic.trim().take(200),
                    "dayNumber" to draft.dayNumber.coerceIn(0, 22).toLong(),
                    "source" to draft.source.trim().take(200),
                    "difficulty" to draft.difficulty.name,
                    "vaultFileId" to vaultFileId.take(128),
                    "tags" to encoded.tags,
                    "visibility" to safeVis,
                    "createdBy" to uid,
                    "fingerprint" to makeQuestionFingerprint(draft.text),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val encoded = QuestionMarkup.encodeQuestionFields(
                    stem = draft.text,
                    passage = draft.passage,
                    passageTitle = draft.passageTitle,
                    explanation = draft.explanation,
                    baseTags = draft.tags,
                    seqIndex = draft.tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SEQ_PREFIX) }
                        ?.removePrefix(QuestionMarkup.TAG_SEQ_PREFIX)?.toIntOrNull(),
                    section = draft.section.ifBlank {
                        draft.tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SECTION_PREFIX) }
                            ?.removePrefix(QuestionMarkup.TAG_SECTION_PREFIX).orEmpty()
                    },
                    sectionNumber = draft.sectionNumber ?: draft.tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_SECTION_NUM_PREFIX) }
                        ?.removePrefix(QuestionMarkup.TAG_SECTION_NUM_PREFIX)?.toIntOrNull(),
                    passageGroup = draft.passageGroup.ifBlank {
                        draft.tags.firstOrNull { it.startsWith(QuestionMarkup.TAG_PASSAGE_GROUP_PREFIX) }
                            ?.removePrefix(QuestionMarkup.TAG_PASSAGE_GROUP_PREFIX).orEmpty()
                    },
                    passagePosition = draft.passagePosition,
                    electiveGroup = draft.electiveGroup || draft.tags.any { it.startsWith(QuestionMarkup.TAG_ELECTIVE_PREFIX) }
                )
                val docRef = db.collection("questions").document(existingId)
                val payload = mapOf(
                    "text" to encoded.text,
                    "optionA" to QuestionMarkup.normalizeInlineMarkup(draft.optionA).take(500),
                    "optionB" to QuestionMarkup.normalizeInlineMarkup(draft.optionB).take(500),
                    "optionC" to QuestionMarkup.normalizeInlineMarkup(draft.optionC).take(500),
                    "optionD" to QuestionMarkup.normalizeInlineMarkup(draft.optionD).take(500),
                    "correctIndex" to draft.correctIndex.coerceIn(0, 3).toLong(),
                    "explanation" to encoded.explanation,
                    "subject" to draft.subject.name,
                    "topic" to draft.topic.trim().take(200),
                    "dayNumber" to draft.dayNumber.coerceIn(0, 22).toLong(),
                    "source" to draft.source.trim().take(200),
                    "difficulty" to draft.difficulty.name,
                    "tags" to encoded.tags,
                    "fingerprint" to makeQuestionFingerprint(draft.text),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val path = "questions/$questionId"
        return try {
            requireUserId()
            db.collection("questions").document(questionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkSaveQuestionsWithVault(
        title: String,
        fileName: String,
        fileType: String,
        category: VaultCategory,
        subject: Subject,
        dayNumber: Int,
        drafts: List<ParsedQuestionDraft>,
        errorCount: Int,
        visibility: String
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            if (drafts.isEmpty()) return Result.failure(IllegalArgumentException("সংরক্ষণের জন্য কোনো প্রশ্ন নেই।"))
            val safeVis = if (visibility == "org") "org" else "private"
            val vaultRef = db.collection("vaultFiles").document()
            val vaultId = vaultRef.id

            vaultRef.set(
                mapOf(
                    "title" to title.trim().ifBlank { fileName }.take(200),
                    "fileName" to fileName.take(240),
                    "fileType" to fileType.uppercase().take(10),
                    "category" to category.name,
                    "subject" to subject.name,
                    "dayNumber" to dayNumber.coerceIn(0, 22).toLong(),
                    "questionCount" to drafts.size.toLong(),
                    "errorCount" to errorCount.toLong(),
                    "visibility" to safeVis,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Chunk writes into batches of 350 to stay safely within Firestore 500-op batch limit
            var savedCount = 0
            drafts.chunked(350).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { localIdx, d ->
                    val globalIdx = chunkIdx * 350 + localIdx
                    val encoded = QuestionMarkup.encodeQuestionFields(
                        stem = d.text,
                        passage = d.passage,
                        passageTitle = d.passageTitle,
                        explanation = d.explanation,
                        baseTags = d.tags,
                        seqIndex = globalIdx,
                        section = d.section,
                        sectionNumber = d.sectionNumber,
                        passageGroup = d.passageGroup,
                        passagePosition = d.passagePosition,
                        electiveGroup = d.electiveGroup
                    )
                    val qRef = db.collection("questions").document()
                    batch.set(
                        qRef,
                        mapOf(
                            "text" to encoded.text,
                            "optionA" to QuestionMarkup.normalizeInlineMarkup(d.optionA).take(500),
                            "optionB" to QuestionMarkup.normalizeInlineMarkup(d.optionB).take(500),
                            "optionC" to QuestionMarkup.normalizeInlineMarkup(d.optionC).take(500),
                            "optionD" to QuestionMarkup.normalizeInlineMarkup(d.optionD).take(500),
                            "correctIndex" to d.correctIndex.coerceIn(0, 3).toLong(),
                            "explanation" to encoded.explanation,
                            "subject" to d.subject.name,
                            "topic" to d.topic.trim().take(200),
                            "dayNumber" to d.dayNumber.coerceIn(0, 22).toLong(),
                            "source" to d.source.trim().ifBlank { title }.take(200),
                            "difficulty" to d.difficulty.name,
                            "vaultFileId" to vaultId,
                            "tags" to encoded.tags,
                            "visibility" to safeVis,
                            "createdBy" to uid,
                            "fingerprint" to makeQuestionFingerprint(d.text),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                savedCount += chunk.size
            }
            Result.success(savedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "vaultFiles+questions")
            Result.failure(e)
        }
    }

    suspend fun bulkUpdateQuestionsDayAndSubject(
        questionIds: List<String>,
        dayNumber: Int?,
        subject: Subject?,
        extraTag: String?
    ): Result<Unit> {
        return try {
            requireUserId()
            questionIds.chunked(350).forEach { chunk ->
                val batch = db.batch()
                for (qid in chunk) {
                    val ref = db.collection("questions").document(qid)
                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (dayNumber != null) updates["dayNumber"] = dayNumber.coerceIn(0, 22).toLong()
                    if (subject != null) updates["subject"] = subject.name
                    if (!extraTag.isNullOrBlank()) updates["tags"] = FieldValue.arrayUnion(extraTag.trim().take(30))
                    batch.update(ref, updates)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "questions/bulk")
            Result.failure(e)
        }
    }

    // --- Vault Files ---
    fun observeVaultFiles(userId: String): Flow<List<VaultFile>> {
        val orgFlow = db.collection("vaultFiles")
            .whereEqualTo("visibility", "org")
            .snapshots()
            .map { it.toObjects(VaultFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "vaultFiles", OperationType.LIST)
        val privFlow = db.collection("vaultFiles")
            .whereEqualTo("createdBy", userId)
            .snapshots()
            .map { it.toObjects(VaultFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "vaultFiles", OperationType.LIST)
        return combine(orgFlow, privFlow) { orgList, privList ->
            (orgList + privList).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun deleteVaultFile(fileId: String, isAdmin: Boolean = false): Result<Int> {
        return try {
            val uid = requireUserId()
            val fileRef = db.collection("vaultFiles").document(fileId)
            val fileSnap = fileRef.get().await()

            val questionRefs = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()

            // Always collect questions owned by this user (matches list rule: createdBy == uid)
            val ownQuestions = db.collection("questions")
                .whereEqualTo("vaultFileId", fileId)
                .whereEqualTo("createdBy", uid)
                .get()
                .await()
            ownQuestions.documents.forEach { doc -> questionRefs[doc.id] = doc.reference }

            // Admins can also delete org-visible questions tied to this vault file
            if (isAdmin) {
                val orgQuestions = db.collection("questions")
                    .whereEqualTo("vaultFileId", fileId)
                    .whereEqualTo("visibility", "org")
                    .get()
                    .await()
                orgQuestions.documents.forEach { doc -> questionRefs[doc.id] = doc.reference }
            }

            // Batch-delete linked questions in safe chunks (Firestore batch limit = 500)
            val refList = questionRefs.values.toList()
            refList.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            if (fileSnap.exists()) {
                fileRef.delete().await()
            }

            Result.success(refList.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "vaultFiles/$fileId")
            Result.failure(e)
        }
    }

    // --- Custom Sets (Mix & Build Studio) ---
    fun observeCustomSets(userId: String): Flow<List<CustomSet>> {
        val orgFlow = db.collection("customSets")
            .whereEqualTo("visibility", "org")
            .snapshots()
            .map { it.toObjects(CustomSet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "customSets", OperationType.LIST)
        val privFlow = db.collection("customSets")
            .whereEqualTo("createdBy", userId)
            .snapshots()
            .map { it.toObjects(CustomSet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "customSets", OperationType.LIST)
        return combine(orgFlow, privFlow) { orgList, privList ->
            (orgList + privList).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun createCustomSet(
        title: String,
        description: String,
        subject: Subject,
        dayNumber: Int,
        questionIds: List<String>,
        examMode: OrderMode,
        durationMinutes: Int,
        positiveMark: Double,
        negativeMark: Double,
        visibility: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("customSets").document()
            val safeVis = if (visibility == "org") "org" else "private"
            ref.set(
                mapOf(
                    "title" to title.trim().take(200),
                    "description" to description.trim().take(500),
                    "subject" to subject.name,
                    "dayNumber" to dayNumber.coerceIn(0, 22).toLong(),
                    "questionIds" to questionIds.distinct().take(500),
                    "examMode" to examMode.name,
                    "durationMinutes" to durationMinutes.coerceIn(1, 600).toLong(),
                    "positiveMark" to positiveMark.coerceIn(0.0, 10.0),
                    "negativeMark" to negativeMark.coerceIn(0.0, 5.0),
                    "visibility" to safeVis,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "customSets")
            Result.failure(e)
        }
    }

    suspend fun deleteCustomSet(setId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("customSets").document(setId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "customSets/$setId")
            Result.failure(e)
        }
    }

    // --- Vocab Decks Metadata ---
    fun observeVocabDecks(userId: String): Flow<List<VocabDeck>> {
        val orgFlow = db.collection("vocabDecks")
            .whereEqualTo("visibility", "org")
            .snapshots()
            .map { it.toObjects(VocabDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "vocabDecks", OperationType.LIST)
        val privFlow = db.collection("vocabDecks")
            .whereEqualTo("createdBy", userId)
            .snapshots()
            .map { it.toObjects(VocabDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(userId, "vocabDecks", OperationType.LIST)
        return combine(orgFlow, privFlow) { orgList, privList ->
            (orgList + privList).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun createVocabDeck(
        title: String,
        category: String,
        dayNumber: Int,
        description: String,
        entryCount: Int,
        visibility: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("vocabDecks").document()
            ref.set(
                mapOf(
                    "title" to title.trim().take(200),
                    "category" to category.trim().take(100),
                    "dayNumber" to dayNumber.coerceIn(0, 20).toLong(),
                    "description" to description.trim().take(500),
                    "entryCount" to entryCount.coerceAtLeast(0).toLong(),
                    "visibility" to if (visibility == "org") "org" else "private",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "vocabDecks")
            Result.failure(e)
        }
    }

    // --- Active Sessions (Resume Banner) ---
    fun observeActiveSessions(userId: String): Flow<List<ActiveSession>> = flow {
        val path = "users/$userId/activeSessions"
        emitAll(
            db.collection("users").document(userId).collection("activeSessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun saveActiveSession(sessionId: String, session: ActiveSession, isCreate: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/activeSessions/$sessionId"
        return try {
            val ref = db.collection("users").document(uid).collection("activeSessions").document(sessionId)
            val base = mutableMapOf<String, Any>(
                "title" to session.title.take(200),
                "mode" to session.mode,
                "orderMode" to session.orderMode,
                "dayNumber" to session.dayNumber.coerceIn(0, 22),
                "subject" to session.subject.take(50),
                "setId" to session.setId.take(128),
                "currentIndex" to session.currentIndex.coerceAtLeast(0),
                "totalQuestions" to session.totalQuestions.coerceAtLeast(0),
                "answeredCount" to session.answeredCount.coerceAtLeast(0),
                "positiveMark" to session.positiveMark.coerceIn(0.0, 10.0),
                "negativeMark" to session.negativeMark.coerceIn(0.0, 5.0),
                "startedAtMillis" to session.startedAtMillis,
                "deadlineMillis" to session.deadlineMillis,
                "questionIdsJson" to session.questionIdsJson.take(50000),
                "answersJson" to session.answersJson.take(30000),
                "flaggedJson" to session.flaggedJson.take(20000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                base["createdAt"] = FieldValue.serverTimestamp()
                ref.set(base).await()
            } else {
                ref.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteActiveSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/activeSessions/$sessionId"
        return try {
            db.collection("users").document(uid).collection("activeSessions").document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Exam History ---
    fun observeExamHistory(userId: String): Flow<List<ExamHistory>> = flow {
        val path = "users/$userId/examHistory"
        emitAll(
            db.collection("users").document(userId).collection("examHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun recordExamHistory(history: ExamHistory): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/examHistory"
        return try {
            val ref = db.collection("users").document(uid).collection("examHistory").document()
            ref.set(
                mapOf(
                    "title" to history.title.take(200),
                    "mode" to history.mode,
                    "orderMode" to history.orderMode,
                    "subject" to history.subject.take(50),
                    "dayNumber" to history.dayNumber.coerceIn(0, 22),
                    "totalQuestions" to history.totalQuestions,
                    "correctCount" to history.correctCount,
                    "wrongCount" to history.wrongCount,
                    "skippedCount" to history.skippedCount,
                    "score" to history.score,
                    "maxScore" to history.maxScore,
                    "positiveMark" to history.positiveMark,
                    "negativeMark" to history.negativeMark,
                    "elapsedSeconds" to history.elapsedSeconds,
                    "englishCorrect" to history.englishCorrect,
                    "englishTotal" to history.englishTotal,
                    "banglaCorrect" to history.banglaCorrect,
                    "banglaTotal" to history.banglaTotal,
                    "gkCorrect" to history.gkCorrect,
                    "gkTotal" to history.gkTotal,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Increment user totalMcqSolved
            db.collection("users").document(uid).update(
                mapOf(
                    "totalMcqSolved" to FieldValue.increment(history.correctCount + history.wrongCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Weak Topics (Spaced Repetition: 1, 3, 7, 15 days) ---
    fun observeWeakTopics(userId: String): Flow<List<WeakTopic>> = flow {
        val path = "users/$userId/weakTopics"
        emitAll(
            db.collection("users").document(userId).collection("weakTopics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeakTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.nextReviewMillis }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun upsertWeakTopicFromMistake(question: Question): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val qid = question.id.ifBlank { return Result.success(Unit) }
        val path = "users/$uid/weakTopics/$qid"
        return try {
            val ref = db.collection("users").document(uid).collection("weakTopics").document(qid)
            val snap = ref.get().await()
            val nextMillis = System.currentTimeMillis() + 86_400_000L // 1 day interval on mistake
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "questionId" to qid,
                        "questionText" to question.text.take(2000),
                        "subject" to question.subject,
                        "topic" to question.topic.take(200),
                        "dayNumber" to question.dayNumber.coerceIn(0, 22),
                        "intervalDays" to 1L,
                        "mistakeCount" to 1L,
                        "nextReviewMillis" to nextMillis,
                        "mastered" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val curMistakes = (snap.getLong("mistakeCount") ?: 0L) + 1L
                ref.update(
                    mapOf(
                        "intervalDays" to 1L,
                        "mistakeCount" to curMistakes,
                        "nextReviewMillis" to nextMillis,
                        "mastered" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceWeakTopicReview(topic: WeakTopic, gotItRight: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/weakTopics/${topic.questionId}"
        return try {
            val ref = db.collection("users").document(uid).collection("weakTopics").document(topic.questionId)
            val nextInterval = if (!gotItRight) 1L else when (topic.intervalDays) {
                1L -> 3L
                3L -> 7L
                7L -> 15L
                else -> 30L
            }
            val mastered = gotItRight && topic.intervalDays >= 15L
            val nextReview = System.currentTimeMillis() + nextInterval * 86_400_000L
            ref.update(
                mapOf(
                    "intervalDays" to nextInterval,
                    "mistakeCount" to if (gotItRight) topic.mistakeCount else topic.mistakeCount + 1L,
                    "nextReviewMillis" to nextReview,
                    "mastered" to mastered,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Question Bookmarks & Notes ---
    fun observeQuestionNotes(userId: String): Flow<Map<String, QuestionNote>> = flow {
        val path = "users/$userId/questionNotes"
        emitAll(
            db.collection("users").document(userId).collection("questionNotes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuestionNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.questionId }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun saveQuestionNote(questionId: String, bookmarked: Boolean, note: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/questionNotes/$questionId"
        return try {
            val ref = db.collection("users").document(uid).collection("questionNotes").document(questionId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "questionId" to questionId,
                        "bookmarked" to bookmarked,
                        "note" to note.take(2000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "bookmarked" to bookmarked,
                        "note" to note.take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Vocab Progress ---
    fun observeVocabProgress(userId: String): Flow<Map<String, VocabProgress>> = flow {
        val path = "users/$userId/vocabProgress"
        emitAll(
            db.collection("users").document(userId).collection("vocabProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VocabProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.entryId }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun upsertVocabProgress(
        entryId: String,
        dayNumber: Int,
        mastered: Boolean,
        bookmarked: Boolean,
        reviewCount: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/vocabProgress/$entryId"
        return try {
            db.collection("users").document(uid).collection("vocabProgress").document(entryId).set(
                mapOf(
                    "entryId" to entryId,
                    "dayNumber" to dayNumber.coerceIn(0, 20).toLong(),
                    "mastered" to mastered,
                    "bookmarked" to bookmarked,
                    "reviewCount" to reviewCount.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Daily Progress (Day 1..22 MCQ 200+200=400 tracker) ---
    fun observeDailyProgress(userId: String): Flow<Map<Int, DailyProgress>> = flow {
        val path = "users/$userId/dailyProgress"
        emitAll(
            db.collection("users").document(userId).collection("dailyProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.dayNumber.toInt() }
                }
                .logFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun incrementDailyProgress(
        dayNumber: Int,
        qbDelta: Long = 0L,
        mtDelta: Long = 0L,
        vocabDelta: Long = 0L,
        routineDelta: Long = 0L
    ): Result<Unit> {
        if (dayNumber !in 1..22) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val dayKey = "day_$dayNumber"
        val path = "users/$uid/dailyProgress/$dayKey"
        return try {
            val ref = db.collection("users").document(uid).collection("dailyProgress").document(dayKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "dayNumber" to dayNumber.toLong(),
                        "qbSolved" to qbDelta.coerceAtLeast(0L),
                        "mtSolved" to mtDelta.coerceAtLeast(0L),
                        "vocabReviewed" to vocabDelta.coerceAtLeast(0L),
                        "routineDone" to routineDelta.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "qbSolved" to FieldValue.increment(qbDelta),
                        "mtSolved" to FieldValue.increment(mtDelta),
                        "vocabReviewed" to FieldValue.increment(vocabDelta),
                        "routineDone" to FieldValue.increment(routineDelta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setDayRoutineCompleted(dayNumber: Int, completed: Boolean): Result<Unit> {
        if (dayNumber !in 1..22) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val dayKey = "day_$dayNumber"
        val path = "users/$uid/dailyProgress/$dayKey"
        return try {
            val ref = db.collection("users").document(uid).collection("dailyProgress").document(dayKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "dayNumber" to dayNumber.toLong(),
                        "qbSolved" to 0L,
                        "mtSolved" to 0L,
                        "vocabReviewed" to 0L,
                        "routineDone" to if (completed) 1L else 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "routineDone" to if (completed) 1L else 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Firebase Email Verification ---
    suspend fun markUserEmailVerifiedFlag(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "emailVerified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun sendFirebaseEmailVerificationLink(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reloadAndCheckFirebaseEmailVerified(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            user.reload().await()
            Result.success(auth.currentUser?.isEmailVerified == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Model Test Merit List & Percentile ---
    suspend fun submitModelTestAttempt(
        testTitle: String,
        displayName: String,
        targetUnit: String,
        photoUrl: String,
        score: Double,
        maxScore: Double,
        correctCount: Int,
        wrongCount: Int,
        skippedCount: Int,
        elapsedSeconds: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val testKey = normalizeMeritTestKey(testTitle)
        val docId = "${testKey.take(60)}_${uid}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return try {
            val payload = mapOf(
                "testKey" to testKey,
                "testTitle" to testTitle.trim().take(190).ifBlank { "Model Test" },
                "userId" to uid,
                "displayName" to displayName.trim().take(110).ifBlank { "শিক্ষার্থী" },
                "targetUnit" to targetUnit.trim().take(75),
                "photoUrl" to photoUrl.trim().take(480),
                "score" to score.coerceIn(-5000.0, 50000.0),
                "maxScore" to maxScore.coerceIn(0.0, 50000.0),
                "correctCount" to correctCount.coerceIn(0, 5000).toLong(),
                "wrongCount" to wrongCount.coerceIn(0, 5000).toLong(),
                "skippedCount" to skippedCount.coerceIn(0, 5000).toLong(),
                "elapsedSeconds" to elapsedSeconds.coerceIn(0L, 100000L),
                "submittedAt" to FieldValue.serverTimestamp()
            )
            db.collection("modelTestAttempts").document(docId).set(payload).await()
            Result.success(testKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "modelTestAttempts/$docId")
            Result.failure(e)
        }
    }

    fun observeMeritList(testKey: String): Flow<List<ModelTestAttempt>> {
        val uid = auth.currentUser?.uid ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("modelTestAttempts")
            .whereEqualTo("testKey", testKey)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(ModelTestAttempt::class.java) }.getOrNull()
                }.sortedWith(
                    compareByDescending<ModelTestAttempt> { it.score }
                        .thenBy { it.elapsedSeconds }
                        .thenBy { it.wrongCount }
                )
            }
            .logFirestoreErrors(uid, "modelTestAttempts", OperationType.LIST)
    }

    fun observeAllRecentMeritTests(): Flow<List<ModelTestAttempt>> {
        val uid = auth.currentUser?.uid ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("modelTestAttempts")
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(ModelTestAttempt::class.java) }.getOrNull()
                }.sortedByDescending { it.submittedAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(uid, "modelTestAttempts", OperationType.LIST)
    }

    // --- 1v1 Live Quiz Battles ---
    fun observeQuizBattles(uid: String): Flow<List<QuizBattle>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("quizBattles")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(QuizBattle::class.java) }.getOrNull()
                }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(uid, "quizBattles", OperationType.LIST)
    }

    suspend fun createQuizBattle(
        guestUid: String,
        hostName: String,
        guestName: String,
        title: String,
        subject: String,
        questionIdsJson: String
    ): Result<String> {
        val hostUid = requireUserId()
        if (guestUid.isBlank() || guestUid == hostUid) {
            return Result.failure(IllegalArgumentException("সঠিক বন্ধু নির্বাচন করুন।"))
        }
        val ref = db.collection("quizBattles").document()
        return try {
            val payload = mapOf(
                "memberUids" to listOf(hostUid, guestUid),
                "hostUid" to hostUid,
                "guestUid" to guestUid,
                "hostName" to hostName.trim().take(110).ifBlank { "শিক্ষার্থী" },
                "guestName" to guestName.trim().take(110).ifBlank { "বন্ধু" },
                "title" to title.trim().take(190).ifBlank { "১v১ কুইজ ব্যাটল" },
                "subject" to subject.take(40),
                "questionIdsJson" to questionIdsJson.take(19000),
                "status" to "waiting",
                "hostScore" to 0L,
                "guestScore" to 0L,
                "hostAnswered" to 0L,
                "guestAnswered" to 0L,
                "hostFinished" to false,
                "guestFinished" to false,
                "hostElapsedSec" to 0L,
                "guestElapsedSec" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "quizBattles/${ref.id}")
            Result.failure(e)
        }
    }

    suspend fun acceptQuizBattle(battleId: String): Result<Unit> {
        return try {
            db.collection("quizBattles").document(battleId).update(
                mapOf(
                    "status" to "active",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "quizBattles/$battleId")
            Result.failure(e)
        }
    }

    suspend fun updateQuizBattleProgress(
        battle: QuizBattle,
        isHost: Boolean,
        score: Int,
        answered: Int,
        finished: Boolean,
        elapsedSec: Long
    ): Result<Unit> {
        return try {
            val otherFinished = if (isHost) battle.guestFinished else battle.hostFinished
            val nextStatus = when {
                finished && otherFinished -> "finished"
                battle.status == "waiting" -> "active"
                else -> battle.status
            }
            val updates = if (isHost) {
                mapOf(
                    "hostScore" to score.coerceIn(0, 500).toLong(),
                    "hostAnswered" to answered.coerceIn(0, 500).toLong(),
                    "hostFinished" to finished,
                    "hostElapsedSec" to elapsedSec.coerceIn(0L, 7200L),
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestScore" to score.coerceIn(0, 500).toLong(),
                    "guestAnswered" to answered.coerceIn(0, 500).toLong(),
                    "guestFinished" to finished,
                    "guestElapsedSec" to elapsedSec.coerceIn(0L, 7200L),
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("quizBattles").document(battle.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "quizBattles/${battle.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteQuizBattle(battleId: String): Result<Unit> {
        return try {
            db.collection("quizBattles").document(battleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "quizBattles/$battleId")
            Result.failure(e)
        }
    }

    // --- Study Groups / Clans ---
    fun observeStudyGroups(uid: String): Flow<List<StudyGroup>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("studyGroups")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(StudyGroup::class.java) }.getOrNull()
                }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(uid, "studyGroups", OperationType.LIST)
    }

    suspend fun createStudyGroup(
        name: String,
        weeklyGoalHours: Int,
        myName: String,
        myFocusMinutes: Int,
        myMcqSolved: Int
    ): Result<StudyGroup> {
        val uid = requireUserId()
        val ref = db.collection("studyGroups").document()
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val joinCode = (1..6).map { alphabet.random() }.joinToString("")
        val statsObj = org.json.JSONObject().apply {
            put(
                uid,
                org.json.JSONObject().apply {
                    put("name", myName.trim().take(60).ifBlank { "শিক্ষার্থী" })
                    put("focusMin", myFocusMinutes.coerceAtLeast(0))
                    put("mcqSolved", myMcqSolved.coerceAtLeast(0))
                }
            )
        }.toString()
        val safeName = name.trim().take(80).ifBlank { "স্টাডি গ্রুপ" }
        val safeGoal = weeklyGoalHours.coerceIn(1, 300).toLong()
        return try {
            val payload = mapOf(
                "name" to safeName,
                "joinCode" to joinCode,
                "creatorUid" to uid,
                "memberUids" to listOf(uid),
                "memberStatsJson" to statsObj,
                "weeklyGoalHours" to safeGoal,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                StudyGroup(
                    id = ref.id,
                    name = safeName,
                    joinCode = joinCode,
                    creatorUid = uid,
                    memberUids = listOf(uid),
                    memberStatsJson = statsObj,
                    weeklyGoalHours = safeGoal
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "studyGroups/${ref.id}")
            Result.failure(e)
        }
    }

    suspend fun joinStudyGroupByCode(
        code: String,
        myName: String,
        myFocusMinutes: Int,
        myMcqSolved: Int
    ): Result<String> {
        val uid = requireUserId()
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length < 4) return Result.failure(IllegalArgumentException("সঠিক জয়েন কোড দিন।"))
        return try {
            val snap = db.collection("studyGroups")
                .whereEqualTo("joinCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("এই কোডের কোনো স্টাডি গ্রুপ পাওয়া যায়নি।"))
            val group = doc.toObject(StudyGroup::class.java)
                ?: return Result.failure(IllegalStateException("গ্রুপের তথ্য পড়া যায়নি।"))
            if (uid in group.memberUids) {
                return Result.success("আপনি ইতিমধ্যেই '${group.name}' গ্রুপে আছেন!")
            }
            if (group.memberUids.size >= 10) {
                return Result.failure(IllegalStateException("এই গ্রুপটি পূর্ণ (সর্বোচ্চ ১০ জন সদস্য)।"))
            }
            val statsObj = runCatching {
                org.json.JSONObject(group.memberStatsJson.ifBlank { "{}" })
            }.getOrDefault(org.json.JSONObject())
            statsObj.put(
                uid,
                org.json.JSONObject().apply {
                    put("name", myName.trim().take(60).ifBlank { "শিক্ষার্থী" })
                    put("focusMin", myFocusMinutes.coerceAtLeast(0))
                    put("mcqSolved", myMcqSolved.coerceAtLeast(0))
                }
            )
            doc.reference.update(
                mapOf(
                    "memberUids" to (group.memberUids + uid).distinct(),
                    "memberStatsJson" to statsObj.toString().take(14500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("'${group.name}' গ্রুপে সফলভাবে যুক্ত হয়েছেন!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "studyGroups/join")
            Result.failure(e)
        }
    }

    suspend fun syncMyGroupStats(
        group: StudyGroup,
        myName: String,
        myFocusMinutes: Int,
        myMcqSolved: Int
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val statsObj = runCatching {
                org.json.JSONObject(group.memberStatsJson.ifBlank { "{}" })
            }.getOrDefault(org.json.JSONObject())
            statsObj.put(
                uid,
                org.json.JSONObject().apply {
                    put("name", myName.trim().take(60).ifBlank { "শিক্ষার্থী" })
                    put("focusMin", myFocusMinutes.coerceAtLeast(0))
                    put("mcqSolved", myMcqSolved.coerceAtLeast(0))
                }
            )
            db.collection("studyGroups").document(group.id).update(
                mapOf(
                    "memberStatsJson" to statsObj.toString().take(14500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "studyGroups/${group.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteStudyGroup(groupId: String): Result<Unit> {
        return try {
            db.collection("studyGroups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "studyGroups/$groupId")
            Result.failure(e)
        }
    }
}
