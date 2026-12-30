package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Friendship
import com.example.data.model.PublicProfile
import com.example.data.model.Question
import com.example.data.model.QuizBattle
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.RichQuestionText
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import org.json.JSONArray

@Composable
fun LiveQuizBattleScreen(
    currentUserId: String,
    currentUserName: String,
    acceptedFriends: List<Friendship>,
    publicProfiles: Map<String, PublicProfile>,
    questions: List<Question>,
    battles: List<QuizBattle>,
    onCreateBattle: (friendUid: String, friendName: String, title: String, subject: String, qIdsJson: String) -> Unit,
    onAcceptBattle: (QuizBattle) -> Unit,
    onUpdateProgress: (battle: QuizBattle, isHost: Boolean, score: Int, answered: Int, finished: Boolean, elapsedSec: Long) -> Unit,
    onDeleteBattle: (String) -> Unit,
    onOpenFriends: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeBattleId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val activeBattle = remember(battles, activeBattleId) {
        activeBattleId?.let { id -> battles.firstOrNull { it.id == id } }
    }

    if (activeBattle != null) {
        ActiveBattleDuelView(
            battle = activeBattle,
            currentUserId = currentUserId,
            allQuestions = questions,
            onUpdateProgress = onUpdateProgress,
            onExit = { activeBattleId = null },
            modifier = modifier
        )
        return
    }

    BackHandler(onBack = onBack)

    Column(modifier = modifier.fillMaxSize()) {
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
                    onClick = onBack,
                    modifier = Modifier.testTag("battle_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "১v১ লাইভ কুইজ ব্যাটল",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "বন্ধুদের সাথে একই প্রশ্নে রিয়েল-টাইম লড়াই",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    enabled = acceptedFriends.isNotEmpty() && questions.size >= 5,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("new_battle_btn")
                ) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("চ্যালেঞ্জ", maxLines = 1)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (acceptedFriends.isEmpty()) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Groups,
                        title = "আগে বন্ধু যুক্ত করুন",
                        subtitle = "১v১ লাইভ কুইজ ব্যাটল খেলতে কমপক্ষে একজন বন্ধুর সাথে কানেক্টেড থাকতে হবে।",
                        actionLabel = "বন্ধু খুঁজুন",
                        onAction = onOpenFriends
                    )
                }
            }

            if (battles.isEmpty() && acceptedFriends.isNotEmpty()) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Bolt,
                        title = "কোনো চলমান ব্যাটল নেই",
                        subtitle = "উপরের 'চ্যালেঞ্জ' বাটনে চাপ দিয়ে একজন বন্ধুকে ১০ প্রশ্নের লাইভ কুইজ ব্যাটলে আমন্ত্রণ জানান।"
                    )
                }
            } else {
                items(battles, key = { it.id }) { battle ->
                    val isHost = battle.hostUid == currentUserId
                    val opponentName = if (isHost) battle.guestName else battle.hostName
                    val myScore = if (isHost) battle.hostScore else battle.guestScore
                    val oppScore = if (isHost) battle.guestScore else battle.hostScore
                    val statusLabel = when (battle.status) {
                        "waiting" -> if (isHost) "বন্ধুর অপেক্ষায়" else "নতুন চ্যালেঞ্জ!"
                        "active" -> "লাইভ চলছে"
                        "finished" -> "সম্পন্ন"
                        else -> battle.status
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (battle.status == "active" || (battle.status == "waiting" && !isHost))
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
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
                                    Text(battle.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "প্রতিপক্ষ: $opponentName • $statusLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "$myScore : $oppScore",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (battle.status == "waiting" && !isHost) onAcceptBattle(battle)
                                        activeBattleId = battle.id
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when {
                                            battle.status == "waiting" && !isHost -> "গ্রহণ করুন ও খেলুন"
                                            battle.status == "finished" -> "ফলাফল দেখুন"
                                            else -> "প্রবেশ করুন"
                                        },
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = { onDeleteBattle(battle.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "মুছুন",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var selectedFriend by remember { mutableStateOf(acceptedFriends.firstOrNull()) }
        var selectedSubject by remember { mutableStateOf("MIXED") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("১v১ কুইজ চ্যালেঞ্জ পাঠান", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("বন্ধু নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                    acceptedFriends.take(5).forEach { f ->
                        val peerUid = f.userIds.firstOrNull { it != currentUserId }.orEmpty()
                        val peerName = publicProfiles[peerUid]?.displayName?.ifBlank { "বন্ধু" } ?: "বন্ধু"
                        FilterChip(
                            selected = selectedFriend?.id == f.id,
                            onClick = { selectedFriend = f },
                            label = { Text(peerName) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text("বিষয় নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MIXED" to "সমন্বিত", "BANGLA" to "বাংলা", "ENGLISH" to "Eng", "GK" to "GK").forEach { (k, l) ->
                            FilterChip(
                                selected = selectedSubject == k,
                                onClick = { selectedSubject = k },
                                label = { Text(l) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedFriend != null && questions.size >= 5,
                    onClick = {
                        val friend = selectedFriend ?: return@Button
                        val peerUid = friend.userIds.firstOrNull { it != currentUserId }.orEmpty()
                        val peerName = publicProfiles[peerUid]?.displayName?.ifBlank { "বন্ধু" } ?: "বন্ধু"
                        val pool = questions.filter {
                            selectedSubject == "MIXED" || it.subject.equals(selectedSubject, true)
                        }.ifEmpty { questions }.shuffled().take(10)
                        val arr = JSONArray()
                        pool.forEach { arr.put(it.id) }
                        val subjectLabel = when (selectedSubject) {
                            "BANGLA" -> "বাংলা"
                            "ENGLISH" -> "English"
                            "GK" -> "সাধারণ জ্ঞান"
                            else -> "সমন্বিত"
                        }
                        onCreateBattle(
                            peerUid,
                            peerName,
                            "$subjectLabel লাইভ ব্যাটল (${pool.size}টি)",
                            selectedSubject,
                            arr.toString()
                        )
                        showCreateDialog = false
                    }
                ) { Text("চ্যালেঞ্জ পাঠান") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun ActiveBattleDuelView(
    battle: QuizBattle,
    currentUserId: String,
    allQuestions: List<Question>,
    onUpdateProgress: (battle: QuizBattle, isHost: Boolean, score: Int, answered: Int, finished: Boolean, elapsedSec: Long) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)
    val isHost = battle.hostUid == currentUserId
    val myName = if (isHost) battle.hostName else battle.guestName
    val oppName = if (isHost) battle.guestName else battle.hostName
    val oppScore = if (isHost) battle.guestScore else battle.hostScore
    val oppAnswered = if (isHost) battle.guestAnswered else battle.hostAnswered
    val oppFinished = if (isHost) battle.guestFinished else battle.hostFinished

    val battleQuestions = remember(battle.id, battle.questionIdsJson, allQuestions) {
        val lookup = allQuestions.associateBy { it.id }
        val ids = runCatching {
            val arr = JSONArray(battle.questionIdsJson)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())
        ids.mapNotNull { lookup[it] }
    }

    val total = battleQuestions.size.coerceAtLeast(1)
    var qIndex by remember(battle.id) { mutableIntStateOf(0) }
    var myScore by remember(battle.id) { mutableIntStateOf((if (isHost) battle.hostScore else battle.guestScore).toInt()) }
    var myAnswered by remember(battle.id) { mutableIntStateOf((if (isHost) battle.hostAnswered else battle.guestAnswered).toInt()) }
    var myFinished by remember(battle.id) { mutableStateOf(if (isHost) battle.hostFinished else battle.guestFinished) }
    var elapsedSec by remember(battle.id) { mutableLongStateOf(0L) }
    var pickedOpt by remember(qIndex) { mutableStateOf<Int?>(null) }

    LaunchedEffect(battle.id, myFinished) {
        while (!myFinished) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Live Scoreboard
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("$myName: $myScore", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "%d:%02d".format(elapsedSec / 60L, elapsedSec % 60L),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                    )
                    Text("$oppName: $oppScore", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { (myAnswered.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50))
                    )
                    LinearProgressIndicator(
                        progress = { (oppAnswered.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        if (battleQuestions.isEmpty()) {
            BengaliEmptyState(
                icon = Icons.Outlined.Bolt,
                title = "প্রশ্নগুলো পাওয়া যাচ্ছে না",
                subtitle = "এই ব্যাটলের প্রশ্নগুলো অফলাইনে বা বর্তমান ব্যাংকে নেই।",
                actionLabel = "ফিরে যান",
                onAction = onExit
            )
            return
        }

        if (myFinished) {
            val winnerText = when {
                !oppFinished -> "আপনি শেষ করেছেন! $oppName-এর জন্য অপেক্ষা করা হচ্ছে..."
                myScore > oppScore -> "অভিনন্দন! আপনি জিতেছেন! 🏆"
                myScore < oppScore -> "$oppName জিতেছেন — আবার রিভ্যান্জ নিন!"
                else -> "ড্র হয়েছে! দারুণ লড়াই!"
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(52.dp))
                    Text(winnerText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(
                        text = "$myName: $myScore  VS  $oppName: $oppScore",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(onClick = onExit, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("ব্যাটল লবিতে ফিরুন")
                    }
                }
            }
        } else {
            val q = battleQuestions[qIndex.coerceIn(0, battleQuestions.lastIndex)]
            val correctIdx = q.safeCorrectIndex()
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "প্রশ্ন ${qIndex + 1} / $total",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    RichQuestionText(
                        text = q.extractedParts().stem,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    q.options().forEachIndexed { idx, opt ->
                        val isSelected = pickedOpt == idx
                        val isCorrect = idx == correctIdx
                        val border = when {
                            pickedOpt != null && isCorrect -> Color(0xFF16A34A)
                            isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        OutlinedButton(
                            onClick = {
                                if (pickedOpt != null) return@OutlinedButton
                                pickedOpt = idx
                                val newScore = if (idx == correctIdx) myScore + 1 else myScore
                                val newAns = myAnswered + 1
                                val done = newAns >= total
                                myScore = newScore
                                myAnswered = newAns
                                if (done) myFinished = true
                                onUpdateProgress(battle, isHost, newScore, newAns, done, elapsedSec)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RichQuestionText(
                                text = opt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (pickedOpt != null && !myFinished) {
                        Button(
                            onClick = {
                                qIndex += 1
                                pickedOpt = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("পরের প্রশ্ন")
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onExit, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("বের হন")
            }
        }
    }
}
