package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiChainSnapshot
import com.example.ai.AiChatMessage
import com.example.ai.AiProviderEngine
import com.example.ai.AiProviderHealth
import com.example.ai.MultiAiConfig
import com.example.ai.QuotaResetCycle
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.ui.components.LuxuryHeroCard
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EmeraldDeep

private enum class AssistantMode(val key: String, val labelBn: String, val hintBn: String) {
    DIFFICULT("DIFFICULT", "কঠিন প্রশ্ন", "কঠিন MCQ বা ধারণাটি এখানে লিখুন..."),
    GRAMMAR("GRAMMAR", "ব্যাকরণ", "বাংলা বা English grammar-এর নিয়ম/বাক্য লিখুন..."),
    PASSAGE("PASSAGE", "প্যাসেজ বিশ্লেষণ", "ইংরেজি প্যাসেজটি পেস্ট করুন..."),
    VOCAB("VOCAB", "ভোকাবুলারি", "যেকোনো শব্দ, phrase বা idiom লিখুন..."),
    EXPLAIN("EXPLAIN", "উত্তর ব্যাখ্যা", "প্রশ্ন ও অপশনসহ লিখুন কেন উত্তরটি সঠিক জানতে চান..."),
    AI_MCQ("AI_MCQ", "AI প্রশ্ন তৈরি", "কোন টপিকে প্রশ্ন চান লিখুন (যেমন: Right Form of Verbs)..."),
    SUGGESTION("SUGGESTION", "স্টাডি সাজেশন", "ঐচ্ছিক প্রশ্ন লিখুন — না লিখলেও আপনার আসল স্কোর বিশ্লেষণ করবে!")
}

@Composable
fun AiStudyAssistantScreen(
    isLoading: Boolean,
    answerText: String?,
    errorMessage: String?,
    generatedMcqs: List<Question>,
    chatHistory: List<AiChatMessage> = emptyList(),
    selectedProvider: AiProviderEngine = AiProviderEngine.AUTO,
    providerHealth: List<AiProviderHealth> = emptyList(),
    chainSnapshot: AiChainSnapshot = AiChainSnapshot(),
    isCheckingHealth: Boolean = false,
    onSelectProvider: (AiProviderEngine) -> Unit = {},
    onCheckHealth: () -> Unit = {},
    onRefreshStatuses: () -> Unit = {},
    onSetResetCycle: (QuotaResetCycle) -> Unit = {},
    onResetAllQuotas: () -> Unit = {},
    onAsk: (mode: String, input: String) -> Unit,
    onAskWithImage: (bitmap: Bitmap, prompt: String) -> Unit = { _, _ -> },
    onGenerateMcqs: (subject: Subject, topic: String, count: Int) -> Unit,
    onPracticeGeneratedMcqs: (title: String, pool: List<Question>) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(AssistantMode.DIFFICULT) }
    var inputText by remember { mutableStateOf("") }
    var mcqSubject by remember { mutableStateOf(Subject.ENGLISH) }
    var mcqCount by remember { mutableIntStateOf(5) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(Unit) {
        onRefreshStatuses()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                selectedBitmap = bmp
            }
        }
    }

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
                    modifier = Modifier.testTag("ai_assistant_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "মাল্টি-AI স্টাডি হাব",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "সক্রিয়: ${chainSnapshot.activeEngine.shortLabel} • রিসেট: ${chainSnapshot.resetCycle.labelBn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showDiagnostics = !showDiagnostics },
                    modifier = Modifier.testTag("ai_diagnostics_toggle_btn")
                ) {
                    Icon(
                        Icons.Outlined.HealthAndSafety,
                        contentDescription = "AI স্বাস্থ্য যাচাই",
                        tint = if (showDiagnostics) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (answerText != null || chatHistory.isNotEmpty() || generatedMcqs.isNotEmpty() || errorMessage != null || selectedBitmap != null) {
                    IconButton(
                        onClick = {
                            selectedBitmap = null
                            onClear()
                        },
                        modifier = Modifier.testTag("ai_assistant_clear_btn")
                    ) {
                        Icon(Icons.Outlined.Clear, contentDescription = "মুছে ফেলুন")
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hero") {
                LuxuryHeroCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ধারাবাহিক AI: ${chainSnapshot.activeEngine.labelBn} (চালু)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CleanWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "একবারে ১টি AI চলবে — লিমিট শেষ হলে অটোমেটিক পরের সার্ভিস চালু হবে (Gemini • Groq • OpenRouter • Mistral • ChatGPT)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CleanWhite.copy(alpha = 0.88f)
                                )
                            }
                        }
                        Text(
                            text = if (!chainSnapshot.lastSwitchMessage.isNullOrBlank()) {
                                "${chainSnapshot.lastSwitchMessage} • অটো রিসেট: ${chainSnapshot.resetCycle.labelBn}"
                            } else {
                                "অটো রিসেট উইন্ডো: ${chainSnapshot.resetCycle.labelBn} • সব সার্ভিসের কোটা আলাদাভাবে ট্র্যাক করা হচ্ছে।"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold.copy(alpha = 0.94f)
                        )
                        Surface(
                            onClick = { showDiagnostics = !showDiagnostics },
                            shape = RoundedCornerShape(10.dp),
                            color = CleanWhite.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_sequential_status_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "সার্ভিস ক্রম ও ${chainSnapshot.resetCycle.labelBn} রিসেট সেটিংস",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CleanWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (showDiagnostics) "বন্ধ করুন" else "দেখুন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (showDiagnostics) {
                item(key = "diagnostics_card") {
                    AiDiagnosticsCard(
                        providerHealth = providerHealth.ifEmpty { chainSnapshot.providers },
                        chainSnapshot = chainSnapshot,
                        isChecking = isCheckingHealth,
                        onCheckHealth = onCheckHealth,
                        onSetResetCycle = onSetResetCycle,
                        onResetAllQuotas = onResetAllQuotas
                    )
                }
            }

            item(key = "provider_selector") {
                val healthByEngine = remember(providerHealth, chainSnapshot) {
                    (providerHealth.ifEmpty { chainSnapshot.providers }).associateBy { it.engine }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "AI ইঞ্জিন ক্রম নির্বাচন করুন (Auto = একটির পর একটি)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val sortedEngines = remember {
                        AiProviderEngine.entries.sortedBy { engine ->
                            when {
                                engine == AiProviderEngine.AUTO -> 0
                                MultiAiConfig.isEngineConfigured(engine) -> 1
                                else -> 2
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        sortedEngines.forEach { engine ->
                            val configured = MultiAiConfig.isEngineConfigured(engine)
                            val health = healthByEngine[engine]
                            val label = when {
                                engine == AiProviderEngine.AUTO -> "Auto (${chainSnapshot.activeEngine.shortLabel})"
                                !configured -> "${engine.shortLabel} (Key)"
                                health?.isCoolingDown == true && health.resetRemainingBn.isNotBlank() ->
                                    "${engine.shortLabel} (${health.resetRemainingBn})"
                                health?.isCurrentActive == true -> "${engine.shortLabel} ★"
                                else -> engine.shortLabel
                            }
                            FilterChip(
                                selected = selectedProvider == engine,
                                onClick = { onSelectProvider(engine) },
                                label = {
                                    Text(text = label, maxLines = 1)
                                },
                                leadingIcon = {
                                    val dotColor = when {
                                        !configured -> Color(0xFFD97706)
                                        health?.isCoolingDown == true -> BurgundyRoyal
                                        else -> EmeraldDeep
                                    }
                                    Icon(
                                        imageVector = if (configured && health?.isCoolingDown != true) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.WarningAmber
                                        },
                                        contentDescription = null,
                                        tint = dotColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ai_provider_${engine.id}")
                            )
                        }
                    }
                    if (!MultiAiConfig.isEngineConfigured(selectedProvider)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${selectedProvider.labelBn} চালু করতে AI Studio-এর Secrets প্যানেলে ${selectedProvider.secretName} যোগ করুন। না থাকলে অটোমেটিক Firebase Gemini ব্যবহার হবে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            item(key = "mode_chips") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AssistantMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.labelBn, maxLines = 1) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_mode_${mode.key.lowercase()}")
                        )
                    }
                }
            }

            if (selectedMode == AssistantMode.AI_MCQ) {
                item(key = "ai_mcq_warning") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BurgundyRoyal.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = BurgundyRoyal, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "সতর্কতা: এগুলো AI অনুশীলন প্রশ্ন — অফিশিয়াল বিশ্ববিদ্যালয় প্রশ্ন নয়।",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(Subject.BANGLA, Subject.ENGLISH, Subject.GK).forEach { subj ->
                                FilterChip(
                                    selected = mcqSubject == subj,
                                    onClick = { mcqSubject = subj },
                                    label = { Text(subj.labelBn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "প্রশ্ন সংখ্যা:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf(5, 10, 15).forEach { count ->
                                FilterChip(
                                    selected = mcqCount == count,
                                    onClick = { mcqCount = count },
                                    label = { Text("$count টি") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (selectedBitmap != null) {
                item(key = "selected_image_preview") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Image(
                                bitmap = selectedBitmap!!.asImageBitmap(),
                                contentDescription = "বাছাই করা প্রশ্নের ছবি",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "প্রশ্নের ছবি সংযুক্ত হয়েছে",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Gemini Vision দিয়ে বাংলায় সমাধান ও ব্যাখ্যা হবে।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { selectedBitmap = null }) {
                                Icon(Icons.Outlined.Close, contentDescription = "ছবি সরান")
                            }
                        }
                    }
                }
            }

            item(key = "input_area") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (selectedBitmap != null) "ঐচ্ছিক নির্দেশনা লিখুন (যেমন: শুধু ৩ নম্বর প্রশ্নটা বুঝিয়ে দাও)..."
                                else selectedMode.hintBn
                            )
                        },
                        minLines = if (selectedMode == AssistantMode.PASSAGE) 4 else 2,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_assistant_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (selectedMode != AssistantMode.AI_MCQ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ai_pick_photo_btn")
                            ) {
                                Icon(Icons.Outlined.ImageSearch, contentDescription = "ছবি নির্বাচন", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ছবি")
                            }
                        }
                        Button(
                            onClick = {
                                when {
                                    selectedBitmap != null && selectedMode != AssistantMode.AI_MCQ -> {
                                        onAskWithImage(selectedBitmap!!, inputText)
                                        selectedBitmap = null
                                        inputText = ""
                                    }
                                    selectedMode == AssistantMode.AI_MCQ -> {
                                        onGenerateMcqs(mcqSubject, inputText, mcqCount)
                                    }
                                    else -> {
                                        onAsk(selectedMode.key, inputText)
                                        if (selectedMode != AssistantMode.SUGGESTION) inputText = ""
                                    }
                                }
                            },
                            enabled = !isLoading && (
                                selectedBitmap != null ||
                                    selectedMode == AssistantMode.SUGGESTION ||
                                    inputText.isNotBlank()
                                ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_assistant_send_btn")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("উত্তর তৈরি হচ্ছে...")
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        selectedBitmap != null && selectedMode != AssistantMode.AI_MCQ -> "ছবি সমাধান করুন"
                                        selectedMode == AssistantMode.AI_MCQ -> "${mcqCount}টি AI প্রশ্ন তৈরি করুন"
                                        selectedMode == AssistantMode.SUGGESTION -> "আমার ডেটা দেখে সাজেশন দাও"
                                        else -> "${selectedProvider.shortLabel}-এ জিজ্ঞাসা করুন"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item(key = "error_box") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = {
                                    if (selectedMode == AssistantMode.AI_MCQ) onGenerateMcqs(mcqSubject, inputText, mcqCount)
                                    else onAsk(selectedMode.key, inputText)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                        }
                    }
                }
            }

            if (chatHistory.isNotEmpty()) {
                items(chatHistory, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (msg.isUser) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else ChampagneGold.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!msg.isUser) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = when {
                                        msg.isUser && msg.hasImage -> "আপনি (ছবি সংযুক্ত)"
                                        msg.isUser -> "আপনি"
                                        msg.providerLabel.isNotBlank() -> "AI উত্তর • ${msg.providerLabel}"
                                        else -> "AI অ্যাসিস্ট্যান্টের উত্তর"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else if (!answerText.isNullOrBlank()) {
                item(key = "answer_box") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "AI অ্যাসিস্ট্যান্টের উত্তর",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = answerText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (generatedMcqs.isNotEmpty()) {
                item(key = "mcq_action_bar") {
                    Button(
                        onClick = {
                            onPracticeGeneratedMcqs("AI অনুশীলন • ${inputText.ifBlank { mcqSubject.labelBn }}", generatedMcqs)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("practice_ai_mcqs_btn")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("এই ${generatedMcqs.size}টি AI প্রশ্ন প্র্যাকটিস করুন")
                    }
                }
                items(generatedMcqs, key = { it.id }) { q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "AI অনুশীলন প্রশ্ন — অফিশিয়াল বিশ্ববিদ্যালয় প্রশ্ন নয়",
                                style = MaterialTheme.typography.labelSmall,
                                color = BurgundyRoyal,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = q.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            val opts = q.options()
                            val correct = opts.getOrElse(q.safeCorrectIndex()) { "" }
                            Text(
                                text = "সঠিক উত্তর: $correct",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AiDiagnosticsCard(
    providerHealth: List<AiProviderHealth>,
    chainSnapshot: AiChainSnapshot,
    isChecking: Boolean,
    onCheckHealth: () -> Unit,
    onSetResetCycle: (QuotaResetCycle) -> Unit,
    onResetAllQuotas: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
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
                val readyCount = remember(providerHealth) {
                    providerHealth.count { it.isConfigured }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ধারাবাহিক AI কোটা ও অটো-রিসেট ম্যানেজার",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "সক্রিয়/কী-লেস: $readyCount / ${providerHealth.size} টি • লিমিট শেষ হলে পরের AI চালু হয়।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "রিসেট সময় নির্বাচন করুন (কোটা পূর্ণ হলে এই সময় পর পুনরায় চালু হবে):",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    QuotaResetCycle.entries.forEach { cycle ->
                        FilterChip(
                            selected = chainSnapshot.resetCycle == cycle,
                            onClick = { onSetResetCycle(cycle) },
                            label = { Text(cycle.labelBn) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_reset_cycle_${cycle.hours}h")
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCheckHealth,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_health_check_btn")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (isChecking) "যাচাই..." else "লাইভ টেস্ট")
                }
                OutlinedButton(
                    onClick = onResetAllQuotas,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_reset_quotas_btn")
                ) {
                    Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("সব রিসেট")
                }
            }
            HorizontalDivider()
            val sortedHealth = remember(providerHealth) {
                providerHealth.sortedBy { status ->
                    when {
                        status.isCurrentActive -> 0
                        status.isConfigured && !status.isCoolingDown -> 1
                        status.isConfigured -> 2
                        else -> 3
                    }
                }
            }
            sortedHealth.forEachIndexed { index, status ->
                val tint = when {
                    status.isCurrentActive -> EmeraldDeep
                    status.isCoolingDown || (status.lastPingOk == false && status.isConfigured) -> BurgundyRoyal
                    status.isConfigured -> EmeraldDeep
                    else -> Color(0xFFD97706)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (status.isCurrentActive) {
                        EmeraldDeep.copy(alpha = 0.08f)
                    } else {
                        Color.Transparent
                    },
                    border = if (status.isCurrentActive) {
                        BorderStroke(1.dp, EmeraldDeep.copy(alpha = 0.45f))
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                status.isCurrentActive || (!status.isCoolingDown && status.isConfigured && status.lastPingOk != false) ->
                                    Icons.Outlined.CheckCircle
                                status.isCoolingDown || (status.lastPingOk == false && status.isConfigured) ->
                                    Icons.Outlined.ErrorOutline
                                else -> Icons.Outlined.WarningAmber
                            },
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${index + 1} ${status.engine.labelBn} • ${status.engine.familyBn}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (status.isCurrentActive) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                text = status.statusTextBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status.isCurrentActive) EmeraldDeep else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val detail = status.detailText?.trim()
                            if (!detail.isNullOrBlank() && (status.lastPingOk == false || status.isCoolingDown)) {
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurgundyRoyal.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
