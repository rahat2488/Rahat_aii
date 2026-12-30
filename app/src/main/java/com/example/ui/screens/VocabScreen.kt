package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiImageState
import com.example.data.model.StudyCurriculum
import com.example.data.model.VocabAccent
import com.example.data.model.VocabDeck
import com.example.data.model.VocabEntry
import com.example.data.model.VocabProgress
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.ProgressRing
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.VocabBatchProgress

import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.animation.AnimatedVisibility
import com.example.data.model.VocabQuizQuestion
import com.example.data.model.VocabSmartQuizGenerator

private enum class VocabViewMode(val labelBn: String) {
    SMART_LEARNING("স্মার্ট"),
    LIST("তালিকা"),
    FLASHCARD("কার্ড"),
    QUIZ("কুইজ"),
    SPEED_DRILL("ড্রিল")
}

private enum class MiniQuizFilter {
    ALL, WRONG, CORRECT, SKIPPED
}

@Composable
fun VocabScreen(
    allVocab: List<VocabEntry>,
    vocabProgress: Map<String, VocabProgress>,
    vocabDecks: List<VocabDeck>,
    accent: VocabAccent,
    isAdmin: Boolean,
    onToggleAccent: (VocabAccent) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleMastered: (VocabEntry) -> Unit,
    onToggleBookmarked: (VocabEntry) -> Unit,
    onAddCustomVocab: (day: Int, category: String, word: String, meaning: String, errata: String) -> Unit,
    onDeleteCustomVocab: (String) -> Unit,
    onCreateDeck: (title: String, category: String, day: Int, description: String, publishOrg: Boolean) -> Unit,
    initialDay: Int = 1,
    vocabImages: Map<String, AiImageState> = emptyMap(),
    vocabBatchProgress: VocabBatchProgress = VocabBatchProgress(),
    onCheckCachedImage: (String) -> Unit = {},
    onGenerateVocabImage: (VocabEntry) -> Unit = {},
    onStartBatchDayImages: (List<VocabEntry>, Set<String>) -> Unit = { _, _ -> },
    onCancelBatchDayImages: () -> Unit = {},
    onStartVocabExam: (day: Int, pool: List<VocabEntry>, count: Int) -> Unit = { _, _, _ -> },
    vocabExamProgress: Map<String, Boolean> = emptyMap(),
    onSetVocabExamPassed: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedDay by remember(initialDay) { mutableIntStateOf(initialDay.coerceIn(0, 20)) } // 0 = All, 1..16 = Day, 17..20 = Revision
    var selectedCategory by remember { mutableStateOf("সব") }
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(VocabViewMode.SMART_LEARNING) }

    var showAddWordDialog by remember { mutableStateOf(false) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var showVocabExamDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showToolsPanel by remember { mutableStateOf(false) }
    var fullScreenReading by remember { mutableStateOf(false) }

    val totalMastered = remember(allVocab, vocabProgress) {
        allVocab.count { vocabProgress[it.id]?.mastered == true }
    }
    val totalBookmarked = remember(allVocab, vocabProgress) {
        allVocab.count { vocabProgress[it.id]?.bookmarked == true }
    }

    val selectedDayMeta = remember(selectedDay) {
        StudyCurriculum.vocab20Days.firstOrNull { it.dayNumber == selectedDay }
    }

    val filteredEntries = remember(allVocab, vocabProgress, selectedDay, selectedCategory, searchQuery, bookmarkedOnly) {
        val q = searchQuery.trim().lowercase()
        allVocab.filter { entry ->
            val matchDay = when {
                selectedDay == 0 -> true
                selectedDayMeta?.isRevision == true && selectedDayMeta.revisionDays != null ->
                    entry.dayNumber in selectedDayMeta.revisionDays
                else -> entry.dayNumber == selectedDay
            }
            val matchCat = selectedCategory == "সব" || entry.category.equals(selectedCategory, ignoreCase = true)
            val matchBm = !bookmarkedOnly || vocabProgress[entry.id]?.bookmarked == true
            val matchSearch = q.isBlank() ||
                entry.word.lowercase().contains(q) ||
                entry.meaning.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.errata.lowercase().contains(q)
            matchDay && matchCat && matchBm && matchSearch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek Compact Top Header (keeps ~75-80% of screen open for reading!)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (selectedDay == 0) "ভোকাবুলারি" else "ভোকাব D$selectedDay",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "$totalMastered/${allVocab.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { showVocabExamDialog = true },
                            enabled = filteredEntries.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .padding(vertical = 5.dp)
                                .testTag("vocab_start_exam_button")
                        ) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পরীক্ষা", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (showSearchBar) fullScreenReading = false
                            },
                            modifier = Modifier.testTag("vocab_toggle_search_btn")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar || searchQuery.isNotBlank()) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = "শব্দ খুঁজুন",
                                tint = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                showToolsPanel = !showToolsPanel
                                if (showToolsPanel) fullScreenReading = false
                            },
                            modifier = Modifier.testTag("vocab_toggle_tools_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "ফিল্টার ও শর্টকাট",
                                tint = if (showToolsPanel || selectedCategory != "সব" || bookmarkedOnly) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                fullScreenReading = !fullScreenReading
                                if (fullScreenReading) {
                                    showSearchBar = false
                                    showToolsPanel = false
                                }
                            },
                            modifier = Modifier.testTag("vocab_fullscreen_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (fullScreenReading) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                contentDescription = if (fullScreenReading) "মেনু দেখান" else "ফুল স্ক্রিন পড়া",
                                tint = if (fullScreenReading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Expandable Search Bar (hidden by default for maximum reading space)
                    AnimatedVisibility(visible = showSearchBar) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("শব্দ, অর্থ বা ক্যাটাগরি খুঁজুন...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "সার্চ মুছুন")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .testTag("vocab_search_input")
                        )
                    }

                    // Expandable Tools Panel (Accent, Deck, Batch Image, Bookmark, Categories)
                    AnimatedVisibility(visible = showToolsPanel) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(modifier = Modifier.padding(2.dp)) {
                                        VocabAccent.entries.forEach { opt ->
                                            val sel = opt == accent
                                            Surface(
                                                color = if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onToggleAccent(opt) }
                                                    .testTag("vocab_accent_${opt.name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    Text(
                                                        text = opt.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showCreateDeckDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("create_vocab_deck_button")
                                ) {
                                    Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ডেক", maxLines = 1)
                                }
                                if (vocabBatchProgress.isRunning) {
                                    TextButton(
                                        onClick = onCancelBatchDayImages,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("vocab_batch_cancel_btn")
                                    ) {
                                        Text("ছবি থামান", color = MaterialTheme.colorScheme.error)
                                    }
                                } else if (filteredEntries.isNotEmpty() && viewMode != VocabViewMode.QUIZ && viewMode != VocabViewMode.SPEED_DRILL) {
                                    OutlinedButton(
                                        onClick = { onStartBatchDayImages(filteredEntries, emptySet()) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("vocab_batch_generate_btn")
                                    ) {
                                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ছবি তৈরি", maxLines = 1)
                                    }
                                }
                                FilterChip(
                                    selected = bookmarkedOnly,
                                    onClick = { bookmarkedOnly = !bookmarkedOnly },
                                    leadingIcon = {
                                        Icon(
                                            if (bookmarkedOnly) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = { Text("বুকমার্ক ($totalBookmarked)", maxLines = 1) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("vocab_filter_bookmarked")
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                val cats = listOf("সব") + StudyCurriculum.vocabCategories
                                cats.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Mode + Day strips (auto-hidden during Full-Screen Reading mode)
                    AnimatedVisibility(visible = !fullScreenReading) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                VocabViewMode.entries.forEach { mode ->
                                    val selected = mode == viewMode
                                    val icon = when (mode) {
                                        VocabViewMode.SMART_LEARNING -> Icons.Outlined.CollectionsBookmark
                                        VocabViewMode.LIST -> Icons.Outlined.ViewList
                                        VocabViewMode.FLASHCARD -> Icons.Outlined.Style
                                        VocabViewMode.QUIZ -> Icons.Outlined.Quiz
                                        VocabViewMode.SPEED_DRILL -> Icons.Outlined.Bolt
                                    }
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { viewMode = mode }
                                            .testTag("vocab_mode_${mode.name.lowercase()}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = mode.labelBn,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedDay == 0,
                                        onClick = { selectedDay = 0 },
                                        label = { Text("সব (${allVocab.size})", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(vertical = 4.dp)
                                            .testTag("vocab_day_all")
                                    )
                                }
                                items(StudyCurriculum.vocab20Days, key = { it.dayNumber }) { meta ->
                                    val isSel = selectedDay == meta.dayNumber
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { selectedDay = meta.dayNumber },
                                        label = {
                                            Text(
                                                text = if (meta.isRevision) "রিভ D${meta.dayNumber}" else "D${meta.dayNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (meta.isRevision) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = if (meta.isRevision) {
                                            FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                            )
                                        } else {
                                            FilterChipDefaults.filterChipColors()
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(vertical = 4.dp)
                                            .testTag("vocab_day_${meta.dayNumber}")
                                    )
                                }
                            }
                        }
                    }

                    // Tiny 1-line inline context bar (or live image progress bar when active)
                    if (vocabBatchProgress.isRunning && vocabBatchProgress.total > 0) {
                        Column(modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)) {
                            LinearProgressIndicator(
                                progress = {
                                    (vocabBatchProgress.done.toFloat() / vocabBatchProgress.total.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "ছবি তৈরি (${vocabBatchProgress.done}/${vocabBatchProgress.total}): ${vocabBatchProgress.currentWord}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!fullScreenReading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = buildString {
                                    if (selectedDayMeta != null) append("D${selectedDayMeta.dayNumber}: ${selectedDayMeta.titleBn}")
                                    else append("সব দিন")
                                    if (selectedCategory != "সব") append(" • $selectedCategory")
                                    if (bookmarkedOnly) append(" • বুকমার্ক")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${filteredEntries.size} শব্দ",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Main View Content
            AnimatedContent(
                targetState = viewMode,
                label = "vocab_mode_content",
                modifier = Modifier.weight(1f)
            ) { mode ->
                when (mode) {
                    VocabViewMode.SMART_LEARNING -> VocabSmartLearningPane(
                        entries = filteredEntries,
                        allVocab = allVocab,
                        vocabProgress = vocabProgress,
                        vocabExamProgress = vocabExamProgress,
                        accent = accent,
                        vocabImages = vocabImages,
                        onCheckCachedImage = onCheckCachedImage,
                        onGenerateVocabImage = onGenerateVocabImage,
                        onSpeak = onSpeak,
                        onToggleMastered = onToggleMastered,
                        onToggleBookmarked = onToggleBookmarked,
                        onSetVocabExamPassed = onSetVocabExamPassed
                    )
                    VocabViewMode.LIST -> VocabListPane(
                        entries = filteredEntries,
                        vocabProgress = vocabProgress,
                        vocabDecks = vocabDecks,
                        accent = accent,
                        vocabImages = vocabImages,
                        onCheckCachedImage = onCheckCachedImage,
                        onGenerateVocabImage = onGenerateVocabImage,
                        onSpeak = onSpeak,
                        onToggleMastered = onToggleMastered,
                        onToggleBookmarked = onToggleBookmarked,
                        onDeleteCustom = onDeleteCustomVocab
                    )
                    VocabViewMode.FLASHCARD -> VocabFlashcardPane(
                        entries = filteredEntries,
                        vocabProgress = vocabProgress,
                        accent = accent,
                        vocabImages = vocabImages,
                        onCheckCachedImage = onCheckCachedImage,
                        onGenerateVocabImage = onGenerateVocabImage,
                        onSpeak = onSpeak,
                        onToggleMastered = onToggleMastered,
                        onToggleBookmarked = onToggleBookmarked
                    )
                    VocabViewMode.QUIZ -> VocabMiniQuizPane(
                        pool = filteredEntries,
                        allVocab = allVocab,
                        onSpeak = onSpeak,
                        onMarkMastered = { entry ->
                            if (vocabProgress[entry.id]?.mastered != true) onToggleMastered(entry)
                        }
                    )
                    VocabViewMode.SPEED_DRILL -> VocabSpeedDrillPane(
                        pool = filteredEntries.ifEmpty { allVocab },
                        onSpeak = onSpeak
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddWordDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_vocab_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "নতুন শব্দ যোগ করুন")
        }
    }

    if (showAddWordDialog) {
        AddVocabDialog(
            defaultDay = selectedDay.coerceIn(1, 16),
            onDismiss = { showAddWordDialog = false },
            onSave = { d, cat, w, m, e ->
                onAddCustomVocab(d, cat, w, m, e)
                showAddWordDialog = false
            }
        )
    }

    if (showCreateDeckDialog) {
        CreateVocabDeckDialog(
            defaultDay = selectedDay.coerceIn(1, 20),
            isAdmin = isAdmin,
            onDismiss = { showCreateDeckDialog = false },
            onCreate = { title, cat, day, desc, org ->
                onCreateDeck(title, cat, day, desc, org)
                showCreateDeckDialog = false
            }
        )
    }
    if (showVocabExamDialog) {
        VocabExamCountDialog(
            dayLabel = if (selectedDay == 0) "সব দিন" else "Day $selectedDay",
            maxCount = filteredEntries.size,
            onDismiss = { showVocabExamDialog = false },
            onStart = { count ->
                onStartVocabExam(selectedDay, filteredEntries, count)
                showVocabExamDialog = false
            }
        )
    }
}

@Composable
private fun VocabListPane(
    entries: List<VocabEntry>,
    vocabProgress: Map<String, VocabProgress>,
    vocabDecks: List<VocabDeck>,
    accent: VocabAccent,
    vocabImages: Map<String, AiImageState>,
    onCheckCachedImage: (String) -> Unit,
    onGenerateVocabImage: (VocabEntry) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleMastered: (VocabEntry) -> Unit,
    onToggleBookmarked: (VocabEntry) -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    if (entries.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            BengaliEmptyState(
                icon = Icons.Outlined.Search,
                title = "কোনো শব্দ পাওয়া যায়নি",
                subtitle = "ফিল্টার পরিবর্তন করুন অথবা নিচের '+' বাটন থেকে নতুন শব্দ যোগ করুন।"
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (vocabDecks.isNotEmpty()) {
            item(key = "custom_decks_strip") {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = "সংরক্ষিত ভোকাব ডেক (${vocabDecks.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(vocabDecks, key = { it.id }) { deck ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = deck.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "D${deck.dayNumber} • ${deck.category} (${deck.entryCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(entries, key = { it.id }) { entry ->
            val progress = vocabProgress[entry.id]
            val mastered = progress?.mastered == true
            val bookmarked = progress?.bookmarked == true

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (mastered) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "#${entry.serial}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onSpeak(entry.word) },
                            modifier = Modifier.testTag("vocab_speak_${entry.serial}")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "${accent.label} উচ্চারণ শুনুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onToggleBookmarked(entry) }) {
                            Icon(
                                if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (bookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                                tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleMastered(entry) }) {
                            Icon(
                                if (mastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = if (mastered) "আয়ত্ত হয়েছে" else "আয়ত্ত হিসেবে চিহ্নিত করুন",
                                tint = if (mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entry.meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 10.dp)
                    )

                    if (entry.errata.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "✎ ${entry.errata}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // AI Visual Memory Card (Practice Mode Only!)
                    Spacer(Modifier.height(8.dp))
                    VocabVisualCardSection(
                        entry = entry,
                        state = vocabImages[entry.id] ?: AiImageState.Idle,
                        onCheckCached = onCheckCachedImage,
                        onGenerate = { onGenerateVocabImage(entry) },
                        modifier = Modifier.padding(end = 10.dp)
                    )

                    if (entry.isCustom) {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            TextButton(onClick = { onDeleteCustom(entry.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("কাস্টম শব্দ মুছুন")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VocabVisualCardSection(
    entry: VocabEntry,
    state: AiImageState,
    onCheckCached: (String) -> Unit,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {

    LaunchedEffect(entry.id) {
        onCheckCached(entry.id)
    }
    when (state) {
        is AiImageState.Idle -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onGenerate)
                    .testTag("vocab_gen_img_${entry.serial}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ভিজ্যুয়াল মেমোরি ছবি তৈরি করুন",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "প্র্যাকটিস মোডে অর্থ অনুযায়ী AI ছবি • পরীক্ষায় ছবি থাকবে না",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        is AiImageState.Loading -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(14.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "AI অর্থ অনুযায়ী ছবি তৈরি করছে (৩০–৬০ সেকেন্ড)...",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        is AiImageState.Success -> {
            Image(
                bitmap = state.bitmap.asImageBitmap(),
                contentDescription = "${entry.word} অর্থের ভিজ্যুয়াল ছবি",
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
        is AiImageState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onGenerate) {
                        Text("পুনরায়")
                    }
                }
            }
        }
    }
}

@Composable
private fun VocabExamCountDialog(
    dayLabel: String,
    maxCount: Int,
    onDismiss: () -> Unit,
    onStart: (Int) -> Unit
) {
    var chosen by remember { mutableIntStateOf(minOf(20, maxCount.coerceAtLeast(1))) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ভোকাবুলারি পরীক্ষা ($dayLabel)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "পরীক্ষায় টপিক অনুযায়ী প্রশ্ন (প্রিপজিশন শূন্যস্থান, গ্রুপ ভার্ব, ওয়ান ওয়ার্ড, ইডিয়মস, Parts of Speech, সঠিক বানান) ও বাংলা অর্থ — দুটোই মিশিয়ে আসবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 30, 50, maxCount).distinct().filter { it in 1..maxCount }.take(5).forEach { n ->
                        FilterChip(
                            selected = chosen == n,
                            onClick = { chosen = n },
                            label = { Text(if (n == maxCount) "সব ($n)" else "$n") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onStart(chosen) }, enabled = maxCount >= 1) {
                Text("পরীক্ষা শুরু ($chosen টি)")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun VocabFlashcardPane(
    entries: List<VocabEntry>,
    vocabProgress: Map<String, VocabProgress>,
    accent: VocabAccent,
    vocabImages: Map<String, AiImageState>,
    onCheckCachedImage: (String) -> Unit,
    onGenerateVocabImage: (VocabEntry) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleMastered: (VocabEntry) -> Unit,
    onToggleBookmarked: (VocabEntry) -> Unit
) {
    if (entries.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            BengaliEmptyState(
                icon = Icons.Outlined.Style,
                title = "ফ্ল্যাশকার্ডের জন্য শব্দ নেই",
                subtitle = "ভিন্ন দিন বা ক্যাটাগরি নির্বাচন করুন।"
            )
        }
        return
    }
    var index by remember(entries) { mutableIntStateOf(0) }
    var flipped by remember(entries) { mutableStateOf(false) }

    val safeIndex = index.coerceIn(0, entries.lastIndex)
    val entry = entries[safeIndex]
    val progress = vocabProgress[entry.id]
    val mastered = progress?.mastered == true
    val bookmarked = progress?.bookmarked == true

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "flashcard_flip"
    )
    val density = LocalDensity.current.density

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "${safeIndex + 1} / ${entries.size} • কার্ডে ট্যাপ করে উল্টান",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(24.dp))
                .clickable { flipped = !flipped }
                .testTag("vocab_flashcard_surface")
        ) {
            if (rotation <= 90f) {
                // Front face
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "#${entry.serial} • Day ${entry.dayNumber} • ${entry.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = entry.word,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(14.dp))
                        VocabVisualCardSection(
                            entry = entry,
                            state = vocabImages[entry.id] ?: AiImageState.Idle,
                            onCheckCached = onCheckCachedImage,
                            onGenerate = { onGenerateVocabImage(entry) }
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { onSpeak(entry.word) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("${accent.label} উচ্চারণ")
                        }
                    }
                }
            } else {
                // Back face (counter-rotated so text is readable)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp)
                        .graphicsLayer { rotationY = 180f }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "বাংলা অর্থ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = entry.meaning,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (entry.errata.isNotBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "✎ ${entry.errata}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { onToggleBookmarked(entry) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Text(if (bookmarked) "সংরক্ষিত" else "বুকমার্ক")
            }
            Button(
                onClick = { onToggleMastered(entry) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mastered) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    if (mastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null
                )
                Spacer(Modifier.width(6.dp))
                Text(if (mastered) "আয়ত্ত!" else "আয়ত্ত করুন")
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    flipped = false
                    index = if (safeIndex > 0) safeIndex - 1 else entries.lastIndex
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "আগের কার্ড")
                Spacer(Modifier.width(6.dp))
                Text("আগেরটি")
            }
            OutlinedButton(
                onClick = {
                    flipped = false
                    index = (safeIndex + 1) % entries.size
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("পরেরটি")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "পরের কার্ড")
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}

@Composable
private fun VocabMiniQuizPane(
    pool: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    onSpeak: (String) -> Unit,
    onMarkMastered: (VocabEntry) -> Unit
) {
    if (pool.size < 4 && allVocab.size < 4) {
        Box(modifier = Modifier.padding(16.dp)) {
            BengaliEmptyState(
                icon = Icons.Outlined.Quiz,
                title = "কুইজের জন্য পর্যাপ্ত শব্দ নেই",
                subtitle = "মিনি কুইজের জন্য কমপক্ষে ৪টি শব্দ প্রয়োজন।"
            )
        }
        return
    }
    var seed by remember { mutableIntStateOf(0) }
    val questions = remember(pool, allVocab, seed) {
        VocabSmartQuizGenerator.generateQuestions(
            pool = pool,
            allVocab = allVocab,
            count = minOf(10, pool.size),
            mixMeanings = true
        )
    }
    var qIdx by remember(seed, pool) { mutableIntStateOf(0) }
    var answersMap by remember(seed, pool) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var finished by remember(seed, pool) { mutableStateOf(false) }
    var showSubmitConfirm by remember(seed, pool) { mutableStateOf(false) }
    var activeFilter by remember(seed, pool) { mutableStateOf(MiniQuizFilter.ALL) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val correctColor = if (isDark) EmeraldBright else EmeraldDeep
    val wrongColor = MaterialTheme.colorScheme.error
    val skippedColor = MaterialTheme.colorScheme.secondary

    val correctCount = questions.indices.count { idx ->
        answersMap[idx] == questions[idx].correctIndex
    }
    val wrongCount = questions.indices.count { idx ->
        val chosen = answersMap[idx]
        chosen != null && chosen != questions[idx].correctIndex
    }
    val skippedCount = (questions.size - correctCount - wrongCount).coerceAtLeast(0)
    val answeredCount = answersMap.size

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("কুইজ সাবমিট করবেন?") },
            text = {
                Text(
                    "উত্তর দেওয়া হয়েছে: $answeredCount / ${questions.size}\n" +
                        "ফাঁকা আছে: ${questions.size - answeredCount}টি\n\n" +
                        "এখনই জমা দিলে সঠিক, ভুল ও দাগানো হয়নি এমন সব শব্দের উত্তর দেখতে পারবেন।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        activeFilter = MiniQuizFilter.ALL
                        finished = true
                    },
                    modifier = Modifier.testTag("vocab_quiz_confirm_submit_btn")
                ) {
                    Text("হ্যাঁ, সাবমিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) {
                    Text("চালিয়ে যান")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (finished || questions.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    ProgressRing(
                        progress = if (questions.isEmpty()) 0f else correctCount.toFloat() / questions.size.toFloat(),
                        size = 92.dp,
                        strokeWidth = 9.dp,
                        centerTop = "$correctCount/${questions.size}",
                        centerBottom = "সঠিক"
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("মিনি রিকল কুইজ সম্পন্ন!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            correctCount >= 8 -> "অসাধারণ প্রস্তুতি! নিয়মিত রিভিশন চালিয়ে যান।"
                            answeredCount == 0 -> "কোনো প্রশ্নে উত্তর দেওয়া হয়নি। নিচে সঠিক অর্থগুলো দেখে নিন।"
                            else -> "ভুল ও ফাঁকা শব্দগুলো নিচে লাল ও সবুজ রঙে মিলিয়ে নিন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MiniQuizStatBox(
                            label = "সঠিক",
                            value = "$correctCount",
                            accent = correctColor,
                            selected = activeFilter == MiniQuizFilter.CORRECT,
                            onClick = { activeFilter = MiniQuizFilter.CORRECT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vocab_quiz_stat_correct")
                        )
                        MiniQuizStatBox(
                            label = "ভুল",
                            value = "$wrongCount",
                            accent = wrongColor,
                            selected = activeFilter == MiniQuizFilter.WRONG,
                            onClick = { activeFilter = MiniQuizFilter.WRONG },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vocab_quiz_stat_wrong")
                        )
                        MiniQuizStatBox(
                            label = "দাগাইনি",
                            value = "$skippedCount",
                            accent = skippedColor,
                            selected = activeFilter == MiniQuizFilter.SKIPPED,
                            onClick = { activeFilter = MiniQuizFilter.SKIPPED },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vocab_quiz_stat_skipped")
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { seed++ },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("vocab_quiz_restart")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("নতুন ১০টি শব্দের কুইজ")
                    }
                }
            }

            // Filter Chips
            Text(
                text = "উত্তরপত্র পর্যালোচনা",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                val chips = listOf(
                    Triple(MiniQuizFilter.ALL, "সব (${questions.size})", MaterialTheme.colorScheme.primary),
                    Triple(MiniQuizFilter.WRONG, "ভুল ($wrongCount)", wrongColor),
                    Triple(MiniQuizFilter.CORRECT, "সঠিক ($correctCount)", correctColor),
                    Triple(MiniQuizFilter.SKIPPED, "দাগাইনি ($skippedCount)", skippedColor)
                )
                chips.forEach { (filter, label, accent) ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.18f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("vocab_quiz_filter_${filter.name.lowercase()}")
                    )
                }
            }

            val filtered = questions.mapIndexed { idx, q -> idx to q }.filter { (idx, q) ->
                val chosen = answersMap[idx]
                when (activeFilter) {
                    MiniQuizFilter.ALL -> true
                    MiniQuizFilter.CORRECT -> chosen == q.correctIndex
                    MiniQuizFilter.WRONG -> chosen != null && chosen != q.correctIndex
                    MiniQuizFilter.SKIPPED -> chosen == null
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (activeFilter) {
                            MiniQuizFilter.WRONG -> "দারুণ! এই কুইজে কোনো ভুল উত্তর নেই।"
                            MiniQuizFilter.CORRECT -> "এই কুইজে কোনো সঠিক উত্তর নেই।"
                            MiniQuizFilter.SKIPPED -> "সব প্রশ্নেরই উত্তর দেওয়া হয়েছে!"
                            MiniQuizFilter.ALL -> "কোনো প্রশ্ন পাওয়া যায়নি।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                filtered.forEach { (idx, q) ->
                    val chosen = answersMap[idx]
                    val statusColor = when {
                        chosen == null -> skippedColor
                        chosen == q.correctIndex -> correctColor
                        else -> wrongColor
                    }
                    val statusText = when {
                        chosen == null -> "দাগানো হয়নি"
                        chosen == q.correctIndex -> "✓ সঠিক"
                        else -> "✗ ভুল"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.55f)),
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
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "প্রশ্ন ${idx + 1} • $statusText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(onClick = { onSpeak(q.entry.word) }) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.VolumeUp,
                                        contentDescription = "উচ্চারণ শুনুন",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${q.badgeBn} • ${q.promptText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = q.displayHead,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (q.hintText.isNotBlank()) {
                                Text(
                                    text = q.hintText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            q.options.forEachIndexed { optIdx, label ->
                                val isCorrectOpt = optIdx == q.correctIndex
                                val isWrongPick = chosen == optIdx && !isCorrectOpt
                                val optBg = when {
                                    isCorrectOpt -> correctColor.copy(alpha = 0.14f)
                                    isWrongPick -> wrongColor.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val optBorder = when {
                                    isCorrectOpt -> correctColor
                                    isWrongPick -> wrongColor
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                Surface(
                                    color = optBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(if (isCorrectOpt || isWrongPick) 1.4.dp else 0.8.dp, optBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" } + ".",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = when {
                                                isCorrectOpt -> correctColor
                                                isWrongPick -> wrongColor
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isCorrectOpt) {
                                            Icon(Icons.Filled.CheckCircle, null, tint = correctColor, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("সঠিক", style = MaterialTheme.typography.labelSmall, color = correctColor, fontWeight = FontWeight.Bold)
                                        } else if (isWrongPick) {
                                            Icon(Icons.Filled.Cancel, null, tint = wrongColor, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("আপনার ভুল", style = MaterialTheme.typography.labelSmall, color = wrongColor, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ব্যাখ্যা: ${q.explanationBn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(80.dp))
            return
        }

        val currentIdx = qIdx.coerceIn(0, questions.lastIndex)
        val current = questions[currentIdx]
        val chosenIdx = answersMap[currentIdx]

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "প্রশ্ন ${currentIdx + 1} / ${questions.size}",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "উত্তর: $answeredCount/${questions.size} • সঠিক: $correctCount",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = current.badgeBn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    IconButton(onClick = { onSpeak(current.entry.word) }) {
                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "উচ্চারণ শুনুন")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current.promptText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = current.displayHead,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (current.hintText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = current.hintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.height(14.dp))

                current.options.forEachIndexed { optIdx, label ->
                    val isAnswered = chosenIdx != null
                    val isCorrect = optIdx == current.correctIndex
                    val isSelected = optIdx == chosenIdx
                    val bg = when {
                        isAnswered && isCorrect -> correctColor.copy(alpha = 0.14f)
                        isAnswered && isSelected && !isCorrect -> wrongColor.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    }
                    val border = when {
                        isAnswered && isCorrect -> correctColor
                        isAnswered && isSelected && !isCorrect -> wrongColor
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isAnswered) {
                                answersMap = answersMap + (currentIdx to optIdx)
                                if (optIdx == current.correctIndex) {
                                    onMarkMastered(current.entry)
                                }
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                            ) {
                                Text(
                                    text = listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAnswered && isCorrect) {
                                Icon(Icons.Filled.CheckCircle, null, tint = correctColor, modifier = Modifier.size(18.dp))
                            } else if (isAnswered && isSelected && !isCorrect) {
                                Icon(Icons.Filled.Cancel, null, tint = wrongColor, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (chosenIdx != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✎ ${current.explanationBn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Always-visible navigation & Submit bar from Q1 (works even with 0 answers)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { if (currentIdx > 0) qIdx = currentIdx - 1 },
                enabled = currentIdx > 0,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("vocab_quiz_prev_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("আগের", maxLines = 1, softWrap = false)
            }
            Button(
                onClick = { showSubmitConfirm = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = correctColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("vocab_quiz_submit_btn")
            ) {
                Text("সাবমিট", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            Button(
                onClick = { if (currentIdx + 1 < questions.size) qIdx = currentIdx + 1 },
                enabled = currentIdx + 1 < questions.size,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("vocab_quiz_next_btn")
            ) {
                Text("পরবর্তী", maxLines = 1, softWrap = false)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun MiniQuizStatBox(
    label: String,
    value: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = if (selected) 0.22f else 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, accent.copy(alpha = if (selected) 1f else 0.35f)),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AddVocabDialog(
    defaultDay: Int,
    onDismiss: () -> Unit,
    onSave: (day: Int, category: String, word: String, meaning: String, errata: String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Preposition") }
    var dayText by remember { mutableStateOf(defaultDay.toString()) }
    var errata by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ভোকাবুলারি যোগ করুন") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Word / Phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("বাংলা অর্থ") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                        label = { Text("দিন (1–16)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("ক্যাটাগরি") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }
                OutlinedTextField(
                    value = errata,
                    onValueChange = { errata = it },
                    label = { Text("নোট / সংশোধনী (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = dayText.toIntOrNull()?.coerceIn(1, 16) ?: defaultDay
                    onSave(d, category, word, meaning, errata)
                },
                enabled = word.isNotBlank() && meaning.isNotBlank()
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun CreateVocabDeckDialog(
    defaultDay: Int,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, category: String, day: Int, description: String, publishOrg: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Preposition") }
    var dayText by remember { mutableStateOf(defaultDay.toString()) }
    var desc by remember { mutableStateOf("") }
    var publishOrg by remember { mutableStateOf(isAdmin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ভোকাবুলারি ডেক") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ডেকের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                        label = { Text("দিন (1–20)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("ক্যাটাগরি") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("বিবরণ (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isAdmin) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { publishOrg = !publishOrg }
                    ) {
                        Checkbox(checked = publishOrg, onCheckedChange = { publishOrg = it })
                        Text("সব শিক্ষার্থীর জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = dayText.toIntOrNull()?.coerceIn(1, 20) ?: defaultDay
                    onCreate(title, category, d, desc, publishOrg)
                },
                enabled = title.isNotBlank()
            ) {
                Text("তৈরি করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun VocabSmartLearningPane(
    entries: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    vocabProgress: Map<String, VocabProgress>,
    vocabExamProgress: Map<String, Boolean>,
    accent: VocabAccent,
    vocabImages: Map<String, AiImageState>,
    onCheckCachedImage: (String) -> Unit,
    onGenerateVocabImage: (VocabEntry) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleMastered: (VocabEntry) -> Unit,
    onToggleBookmarked: (VocabEntry) -> Unit,
    onSetVocabExamPassed: (String, Boolean) -> Unit
) {
    if (entries.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            BengaliEmptyState(
                icon = Icons.Outlined.CollectionsBookmark,
                title = "স্মার্ট লার্নিংয়ের জন্য কোনো শব্দ নেই",
                subtitle = "দয়া করে অন্য দিন বা ফিল্টার নির্বাচন করুন।"
            )
        }
        return
    }

    var activeExamChunk by remember { mutableStateOf<Pair<String, List<VocabEntry>>?>(null) }
    var showSuccessBannerKey by remember { mutableStateOf<String?>(null) }

    val chunks = remember(entries) { entries.chunked(10) }

    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        chunks.forEachIndexed { blockIdx, chunk ->
            val blockKey = "vocab_mini_$blockIdx"
            val isPassed = vocabExamProgress[blockKey] == true
            val isUnlocked = blockIdx == 0 || vocabExamProgress["vocab_mini_${blockIdx - 1}"] == true
            val isCheckpointBlock = (blockIdx + 1) % 4 == 0
            val chkKey = "vocab_chk_${blockIdx / 4}"
            val isChkPassed = !isCheckpointBlock || vocabExamProgress[chkKey] == true

            items(chunk, key = { it.id }) { entry ->
                val progress = vocabProgress[entry.id]
                val mastered = progress?.mastered == true
                val bookmarked = progress?.bookmarked == true

                Surface(
                    color = if (isUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (mastered) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "#${entry.serial}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.weight(1f))
                            if (isUnlocked) {
                                IconButton(onClick = { onSpeak(entry.word) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "উচ্চারণ শুনুন", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onToggleBookmarked(entry) }) {
                                    Icon(if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, contentDescription = "বুকমার্ক", tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onToggleMastered(entry) }) {
                                    Icon(if (mastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle, contentDescription = "আয়ত্ত", tint = if (mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Icon(Icons.Outlined.Close, contentDescription = "Locked", tint = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp).size(18.dp))
                            }
                        }

                        Text(
                            text = if (isUnlocked) entry.word else "🔒 লক করা শব্দ (আগের মিনি পরীক্ষা পাস করুন)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        if (isUnlocked) {
                            Text(
                                text = entry.meaning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp, end = 10.dp)
                            )
                            if (entry.errata.isNotBlank()) {
                                Text(
                                    text = "✎ ${entry.errata}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(top = 3.dp, end = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "smart_mini_exam_$blockIdx") {
                val startWord = chunk.first().serial
                val endWord = chunk.last().serial
                Surface(
                    color = if (isPassed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, if (isPassed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isPassed) Icons.Filled.CheckCircle else Icons.Outlined.Quiz,
                                    contentDescription = null,
                                    tint = if (isPassed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "মিনি পরীক্ষা #${blockIdx + 1} (শব্দ ক্রমিক $startWord–$endWord)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isPassed) "✓ পাস করেছেন! পরবর্তী অংশ আনলকড।" else "এই ১০টি শব্দের নিয়ম ও অর্থের পরীক্ষা দিয়ে পরবর্তী অংশ আনলক করুন।",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { activeExamChunk = blockKey to chunk },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPassed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vocab_mini_exam_btn_$blockIdx")
                        ) {
                            Text(if (isPassed) "পুনরায় মিনি পরীক্ষা দিন" else "মিনি পরীক্ষা শুরু করুন ($startWord–$endWord)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (isCheckpointBlock) {
                val chkIndex = blockIdx / 4
                item(key = "smart_chk_$chkIndex") {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "স্পেশাল চেকপয়েন্ট পরীক্ষা #${chkIndex + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (isChkPassed) "✓ চেকপয়েন্ট পাস হয়েছে!" else "৩৫টি শব্দ সম্পন্ন করার পর বড় চেকপয়েন্ট পরীক্ষা।",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    val pool = entries.take((blockIdx + 1) * 10).takeLast(35)
                                    activeExamChunk = chkKey to pool
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("vocab_checkpoint_btn_$chkIndex")
                            ) {
                                Text(if (isChkPassed) "চেকপয়েন্ট রিভিশন পরীক্ষা" else "চেকপয়েন্ট পরীক্ষা দিন (৩৫ শব্দ)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeExamChunk != null) {
        val (bKey, poolEntries) = activeExamChunk!!
        VocabInlineExamDialog(
            examKey = bKey,
            poolEntries = poolEntries,
            allVocab = allVocab,
            onDismiss = { activeExamChunk = null },
            onPass = { key ->
                onSetVocabExamPassed(key, true)
                activeExamChunk = null
                showSuccessBannerKey = key
            },
            onSpeak = onSpeak
        )
    }

    if (showSuccessBannerKey != null) {
        AlertDialog(
            onDismissRequest = { showSuccessBannerKey = null },
            title = { Text("অভিনন্দন! অসাধারণ ফলাফল 🎉") },
            text = { Text("আপনি পরীক্ষায় সফলভাবে পাস করেছেন! পরবর্তী ভোকাবুলারি অংশ এবং পরীক্ষা আনলক হয়ে গেছে।") },
            confirmButton = {
                Button(onClick = { showSuccessBannerKey = null }) {
                    Text("পড়া চালিয়ে যান")
                }
            }
        )
    }
}

@Composable
private fun VocabInlineExamDialog(
    examKey: String,
    poolEntries: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    onDismiss: () -> Unit,
    onPass: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    val questions = remember(poolEntries, allVocab) {
        VocabSmartQuizGenerator.generateQuestions(
            pool = poolEntries,
            allVocab = allVocab,
            count = minOf(10, poolEntries.size),
            mixMeanings = true
        )
    }

    var qIdx by remember { mutableIntStateOf(0) }
    var answersMap by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember { mutableStateOf(false) }

    val correctCount = questions.indices.count { answersMap[it] == questions[it].correctIndex }
    val isPassed = correctCount >= (questions.size * 0.7).toInt().coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("স্মার্ট ভোকাব পরীক্ষা (নিয়ম + অর্থ)") },
        text = {
            if (submitted) {
                val wrongOrSkipped = questions.mapIndexed { i, q -> i to q }.filter { (i, q) ->
                    answersMap[i] != q.correctIndex
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    ProgressRing(
                        progress = if (questions.isEmpty()) 0f else correctCount.toFloat() / questions.size.toFloat(),
                        size = 76.dp,
                        strokeWidth = 7.dp,
                        centerTop = "$correctCount/${questions.size}",
                        centerBottom = "সঠিক"
                    )
                    Text(
                        text = if (isPassed) "অভিনন্দন! পাস করেছেন (${(correctCount * 100) / maxOf(1, questions.size)}%)।" else "পাস করতে অন্তত ৭০% প্রয়োজন (${(correctCount * 100) / maxOf(1, questions.size)}%)।",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (isPassed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (wrongOrSkipped.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Text(
                                    text = "সঠিক উত্তর দেখে নিন (${wrongOrSkipped.size}টি):",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                wrongOrSkipped.forEach { (_, q) ->
                                    Text(
                                        text = "• ${q.displayHead} → ${q.options.getOrElse(q.correctIndex) { "" }} (${q.entry.meaning})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (questions.isEmpty()) {
                Text("এই অংশে কোনো প্রশ্ন তৈরি করা যায়নি।")
            } else {
                val q = questions[qIdx.coerceIn(0, questions.lastIndex)]
                val chosen = answersMap[qIdx]
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${qIdx + 1}/${questions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = q.badgeBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onSpeak(q.entry.word) }) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "উচ্চারণ শুনুন", modifier = Modifier.size(20.dp))
                        }
                    }
                    Text(
                        text = q.promptText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = q.displayHead,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (q.hintText.isNotBlank()) {
                        Text(
                            text = q.hintText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    q.options.forEachIndexed { optIdx, label ->
                        val isSel = chosen == optIdx
                        Surface(
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { answersMap = answersMap + (qIdx to optIdx) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(text = "${listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" }}. ", fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily)
                                Text(text = label, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submitted) {
                if (isPassed) {
                    Button(onClick = { onPass(examKey) }) {
                        Text("পরবর্তী অংশ আনলক করুন")
                    }
                } else {
                    Button(onClick = { submitted = false; answersMap = emptyMap(); qIdx = 0 }) {
                        Text("পুনরায় চেষ্টা করুন")
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (qIdx > 0) {
                        OutlinedButton(onClick = { qIdx-- }) { Text("আগের") }
                    }
                    if (qIdx + 1 < questions.size) {
                        Button(onClick = { qIdx++ }) { Text("পরবর্তী") }
                    } else {
                        Button(
                            onClick = { submitted = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("জমা দিন")
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!submitted) {
                TextButton(onClick = onDismiss) { Text("বাতিল") }
            }
        }
    )
}
